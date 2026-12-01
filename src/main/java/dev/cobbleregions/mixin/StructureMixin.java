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
