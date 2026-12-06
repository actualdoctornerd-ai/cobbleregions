package dev.cobbleregions.mixin;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.SkyIslands;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Every structure start (world generation and /locate) asks findValidGenerationPoint first,
 * so denying here removes the structure everywhere consistently.
 */
@Mixin(Structure.class)
public abstract class StructureMixin {
    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void cobbleregions$rules(Structure.GenerationContext ctx, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || CobbleRegionsState.FORCING.get()) return;
        var reg = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure self = (Structure) (Object) this;
        ResourceLocation id = reg.getKey(self);
        if (id == null) return;
        Holder<Structure> holder = reg.wrapAsHolder(self);
        if (!CobbleRegionsState.isOverworld(ctx.chunkGenerator())) {
            // Other dimensions: only the copy ban applies (e.g. the Kanto/Johto leagues that spawn in the End).
            if (s.isPlacedOnMap(id)) cir.setReturnValue(Optional.empty());
            return;
        }
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        if (s.bannedOnFeature(holder, id, x, z, dev.cobbleregions.gen.UndergroundPois.isUnderground(self, ctx.chunkGenerator(), ctx.heightAccessor()))) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        WorldMask.Sample sample = s.mask.sample(x, z);
        if (!s.structureRules.allowed(holder, id, x, z, sample, s.randomAllowed(holder, id))) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        // Open ocean is most of the world. Vanilla lays out a whole jigsaw structure before it checks the
        // biome, which makes /locate crawl. If no plausible height here has a biome the structure accepts,
        // skip it early. (Several heights so cave-biome structures like ancient cities still work.)
        if (sample.land() <= 0 && sample.vanilla() <= 0) {
            int qx = QuartPos.fromBlock(x), qz = QuartPos.fromBlock(z);
            int sea = ctx.chunkGenerator().getSeaLevel(), min = ctx.heightAccessor().getMinBuildHeight();
            SkyIslands.Island island = s.sky == null ? null : s.sky.at(x, z);
            int top = island == null ? sea : (int) island.topY();
            for (int y : new int[]{sea, top, 0, min + 24, min + 8}) {
                if (ctx.validBiome().test(ctx.biomeSource().getNoiseBiome(qx, QuartPos.fromBlock(y), qz, ctx.randomState().sampler()))) return;
            }
            cir.setReturnValue(Optional.empty());
        }
    }

    /**
     * Random structures keep off the routes. Surface structures whose pieces touch a road (or its Pokemon Center
     * pad) are dropped; underground ones only if a piece over the road reaches up to the surface there. Any random
     * structure whose pieces would cut into a cave-route tunnel or a cavern is dropped too. CobbleRegions's own
     * placements (towns, landmarks, cavern structures) are exempt.
     */
    private static final double BEARD_CLEARANCE = 16;

    /** How far above the seabed a sea structure's base may stand before it is moved down onto it. */
    private static final int SEABED_GAP = 4;

    /**
     * Sea structures onto the real seabed. The world's ocean is far deeper than vanilla's, and a structure with a fixed
     * height for a vanilla-depth sea stood high over it: the ocean monument at y 39 over 40-60 blocks of water (its
     * floor a platform in open water, vanilla's fill-down under its walls a row of pillars to the seabed), Mega Showdown's
     * sites on beard mounds (maintainer: "structures in the depths are still spawning at their normal heights, on floating
     * platforms or with pillars beneath them"). A random start in open sea whose base lies under sea level and more than
     * SEABED_GAP above the seabed under it (median of its footprint) is moved down onto it. Structures that find the floor
     * themselves (shipwrecks, ocean ruins: their start still sits above sea level here) and anything on land are left be.
     */
    private static net.minecraft.world.level.levelgen.structure.StructureStart toSeabed(Structure self, net.minecraft.world.level.levelgen.structure.StructureStart start,
            CobbleRegionsState s, net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.world.level.levelgen.RandomState rs,
            net.minecraft.world.level.ChunkPos pos, net.minecraft.world.level.LevelHeightAccessor height) {
        // Only buildings on the seabed (monuments, ruins, spires: the surface step). Mineshafts and other underground
        // structures belong in the rock; one moved up onto the seabed stood in the water and its mound cleared its box.
        if (self.step() != net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES) return start;
        var b = start.getBoundingBox();
        int sea = gen.getSeaLevel();
        if (b.minY() >= sea - SEABED_GAP) return start;
        int mx = (b.minX() + b.maxX()) / 2, mz = (b.minZ() + b.maxZ()) / 2;
        if (s.mask.sample(mx, mz).land() > 0) return start;
        int[][] pts = {{mx, mz}, {b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()},
                {mx, b.minZ()}, {mx, b.maxZ()}, {b.minX(), mz}, {b.maxX(), mz}};
        int[] hs = new int[pts.length];
        for (int i = 0; i < pts.length; i++) hs[i] = gen.getBaseHeight(pts[i][0], pts[i][1], net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, height, rs);
        java.util.Arrays.sort(hs);
        // The middle of the floor: the seabed mound (gen/SeabedMounds) builds up the lower side. Set lower, a monument
        // buried its high side, and its own water box cut a square pit with a sheer wall into the seabed there.
        int floor = hs[hs.length / 2];
        if (b.minY() - floor <= SEABED_GAP || floor >= sea || floor < height.getMinBuildHeight() + 8) return start;
        int dy = floor - b.minY();
        var pieces = new java.util.ArrayList<>(start.getPieces());
        for (var p : pieces) dev.cobbleregions.gen.SeabedMounds.moveWithRooms(p, dy);   // a monument's rooms live inside its building piece
        dev.cobbleregions.gen.SeabedMounds.add(self, pos);
        dev.cobbleregions.CobbleRegions.LOG.debug("[Cobble Regions] {} at {} {} moved {} blocks down onto the seabed (y {})",
                net.minecraft.core.registries.BuiltInRegistries.STRUCTURE_TYPE.getKey(self.type()), mx, mz, -dy, floor);
        return new net.minecraft.world.level.levelgen.structure.StructureStart(self, pos, start.getReferences(),
                new net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer(pieces));
    }

    @Inject(method = "generate", at = @At("RETURN"), cancellable = true)
    private void cobbleregions$offRoads(net.minecraft.core.RegistryAccess access, net.minecraft.world.level.chunk.ChunkGenerator generator,
                                   net.minecraft.world.level.biome.BiomeSource biomes, net.minecraft.world.level.levelgen.RandomState randomState,
                                   net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates, long seed,
                                   net.minecraft.world.level.ChunkPos pos, int references, net.minecraft.world.level.LevelHeightAccessor height,
                                   java.util.function.Predicate<Holder<net.minecraft.world.level.biome.Biome>> validBiome,
                                   CallbackInfoReturnable<net.minecraft.world.level.levelgen.structure.StructureStart> cir) {
        var start = cir.getReturnValue();
        if (start == null || !start.isValid()) return;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || CobbleRegionsState.FORCING.get() || !CobbleRegionsState.isOverworld(generator)) return;
        Structure self = (Structure) (Object) this;
        start = toSeabed(self, start, s, generator, randomState, pos, height);
        if (start != cir.getReturnValue()) cir.setReturnValue(start);
        var b = start.getBoundingBox();
        // A structure with terrain adaptation (beard) fills ground up to ~12 blocks round its pieces: near a cave route that
        // sealed the tunnel's open mouth under a ruin's plinth, so those keep a beard's width (plus 4) clear of it.
        double margin = self.terrainAdaptation() == net.minecraft.world.level.levelgen.structure.TerrainAdjustment.NONE
                ? dev.cobbleregions.gen.UndergroundPois.TUNNEL_MARGIN : BEARD_CLEARANCE;
        if (!s.cities.isEmpty() && dev.cobbleregions.gen.Cities.touches(s, b.minX(), b.minZ(), b.maxX(), b.maxZ())
                && self.step() == net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES) {
            cir.setReturnValue(net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START); // nothing random in a city or its band
            return;
        }
        // L-02: nothing random on the surface in a map lake. A taiga pyramid stood as a square island in Lake Verity and a
        // witch hut sank in the Lake of Rage: a planned lake is one body of water out to its shore.
        if (self.step() == net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES
                && !dev.cobbleregions.gen.UndergroundPois.isUnderground(self, generator, height)) {
            int[][] pts = {{(b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2}, {b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()}};
            for (int[] q : pts) {
                dev.cobbleregions.world.Places pl = s.placesAt(q[0], q[1]);
                if (pl != null && !pl.lakes.isEmpty() && pl.lakeInside(q[0], q[1]) > -4) {
                    cir.setReturnValue(net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START);
                    return;
                }
            }
        }
        boolean nearRoad = s.touchesRoad(b.minX(), b.minZ(), b.maxX(), b.maxZ());
        boolean nearTunnel = s.touchesTunnel(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ(), margin);
        if (!nearRoad && !nearTunnel) return;
        boolean surface = self.step() == net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES
                && !dev.cobbleregions.gen.UndergroundPois.isUnderground(self, generator, height);
        for (var piece : start.getPieces()) {
            var pb = piece.getBoundingBox();
            boolean cut = nearTunnel && s.touchesTunnel(pb.minX(), pb.minY(), pb.minZ(), pb.maxX(), pb.maxY(), pb.maxZ(), margin);
            if (!cut && nearRoad && s.touchesRoad(pb.minX(), pb.minZ(), pb.maxX(), pb.maxZ())) {
                if (surface) cut = true;
                else {
                    int top = generator.getBaseHeight((pb.minX() + pb.maxX()) / 2, (pb.minZ() + pb.maxZ()) / 2,
                            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, height, randomState);
                    cut = pb.maxY() >= top - 3;
                }
            }
            if (cut) {
                cir.setReturnValue(net.minecraft.world.level.levelgen.structure.StructureStart.INVALID_START);
                return;
            }
        }
    }
}
