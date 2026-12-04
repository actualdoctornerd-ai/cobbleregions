package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.Palettes;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Paints roads and finishes cave routes right after the surface is built, before trees and plants:
 * road blocks (dirt path, sandstone, gravel, planks...) aren't ground trees or grass can grow on, so
 * vegetation stays off the road by itself. Water crossings get plank bridges at the waterline.
 * Tunnels get any aquifer water drained, a styled floor and a lantern every ~20 blocks.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class SurfacePaintMixin {

    @Inject(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V",
            at = @At("TAIL"))
    private void cobbleregions$paint(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk, CallbackInfo ci) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !CobbleRegionsState.isOverworld(this)) return;
        ChunkPos cp = chunk.getPos();
        int sea = ((NoiseBasedChunkGenerator) (Object) this).getSeaLevel();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            Places.Column c = s.column(x, z);
            if (c == Places.Column.NONE) continue;
            long h = hash(x, z);
            if (c.hasWater()) fillWater(s, chunk, m, c, x, z);
            if (c.flatW() >= 0.3 && !c.hasWater()) resurface(chunk, m, c, x, z);
            if (c.road() != null && c.onBridge()) { if (c.deckEdge() <= 1.0) dev.cobbleregions.gen.Bridges.paint(chunk, m, c, x, z, h); }
            else if (c.road() != null && c.roadEdge() <= 2.5) paintRoad(chunk, m, c, x, z, lx, lz, h, sea);
            if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel())) finishTunnel(chunk, m, c, x, z, h);
            if (c.cavern() != null) finishCavern(chunk, m, c, x, z, h);
            if (c.hallStyle() != null && (c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()))) finishHall(chunk, m, c, x, z, h);
            dev.cobbleregions.gen.HoleCover.cover(chunk, m, c, x, z);
        }
    }

    /**
     * A natural chamber (prototype, C-04): in a cave of its own rock (ice, volcanic, dark...) the bare stone round the
     * open space turns into that rock; the floor gets the cave's own stone (a path on side trails and in grottos), and
     * the odd lantern (more along trails and in grottos).
     */
    private static void finishHall(ChunkAccess chunk, BlockPos.MutableBlockPos m, Places.Column c, int x, int z, long h) {
        int f = (int) Math.floor(c.hallFloor()), top = (int) Math.ceil(c.hallTop());
        BlockState[] wall = Palettes.caveWall(c.hallStyle());
        if (wall != null) {
            int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
            for (int y = f - 1; y <= top + 2; y++) {
                m.set(x, y, z);
                if (!chunk.getBlockState(m).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) continue;
                boolean exposed = false;
                for (int[] d : new int[][]{{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int nx = x + d[0], nz = z + d[2];
                    if (nx < x0 || nx >= x0 + 16 || nz < z0 || nz >= z0 + 16) continue;
                    m.set(nx, y + d[1], nz);
                    if (chunk.getBlockState(m).isAir()) { exposed = true; break; }
                }
                if (exposed) { m.set(x, y, z); chunk.setBlockState(m, wall[(int) Long.remainderUnsigned(hash(x, y * 31 + z), wall.length)], false); }
            }
        }
        boolean path = c.hallClear() > 0;
        for (int y = f; y < f + 4; y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) continue;
            m.set(x, y - 1, z);
            if (!chunk.getBlockState(m).isSolid()) return;   // over a natural cave below: leave it
            chunk.setBlockState(m, (path ? Palettes.trail(c.hallStyle()) : Palettes.tunnel(c.hallStyle())).core(h), false);
            if (Long.remainderUnsigned(h >>> 40, path ? 45 : 110) == 0) { m.set(x, y, z); chunk.setBlockState(m, Blocks.LANTERN.defaultBlockState(), false); }
            return;
        }
    }

    private static void paintRoad(ChunkAccess chunk, BlockPos.MutableBlockPos m, Places.Column c, int x, int z, int lx, int lz, long h, int sea) {
        double e = c.roadEdge() + ((h & 0xFF) / 255.0 - 0.5) * 1.4; // ragged edges
        boolean core = e <= 0;
        boolean edge = !core && e <= 2 && ((h >>> 8) & 0xFF) < 110;
        if (!core && !edge && c.roadEdge() > 0) return;
        // Scan for the real top block (don't trust the WG heightmap here; chunk-system mods may not have primed it).
        int top = topBlock(chunk, m, x, z, (int) Math.min(chunk.getMaxBuildHeight() - 1, c.flatH() + 24));
        if (top < chunk.getMinBuildHeight()) return;
        m.set(x, top, z);
        BlockState st = chunk.getBlockState(m);
        if (!st.getFluidState().isEmpty()) {
            // Bridge deck: straight-edged (no ragged noise) so it can carry rails.
            if (c.roadEdge() <= 0 && top >= sea - 3) chunk.setBlockState(m, Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
            return;
        }
        if (!core && !edge) return;
        if (st.isAir() || !st.isSolid()) return;
        if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) && top > c.tunnelFloor() + 2) return; // mountain above a tunnel
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z));
        boolean cold = biome.value().coldEnoughToSnow(m);
        String surface = c.road().surface;
        CobbleRegionsState s = CobbleRegionsState.get();
        dev.cobbleregions.gen.Cities.Plan city = surface == null && s != null ? dev.cobbleregions.gen.Cities.at(s, x, z, 8) : null;
        if (city != null) {
            // Out of a city build: asphalt, then stone, then gravel, then the biome's own road, across its suburb band.
            surface = dev.cobbleregions.gen.Cities.roadSurface(s, x, z, h);
        } else if (surface == null && !cold) {
            // Paved near big cities, fading out to the biome's own road over 120-220 blocks from the city edge.
            Places pl = s == null ? null : s.placesAt(x, z);
            double d = pl == null ? Double.NaN : pl.bigCityDistance(x, z, 220);
            if (!Double.isNaN(d) && (d < 120 || ((h >>> 44) & 0xFF) / 255.0 < (220 - d) / 100)) surface = "paved";
        }
        Palettes.Palette p = Palettes.road(surface, biome, cold);
        chunk.setBlockState(m, core ? p.core(h, x, z) : p.edge(h), false);
    }

    /**
     * Where a town or road cut into a hill, Minecraft's surface rules see the new ground as underground and
     * leave bare stone. Put the biome's ground back: grass over dirt, sand in deserts and on beaches,
     * red sand in badlands, snow over dirt in snowy biomes.
     */
    private static void resurface(ChunkAccess chunk, BlockPos.MutableBlockPos m, Places.Column c, int x, int z) {
        int top = topBlock(chunk, m, x, z, (int) Math.min(chunk.getMaxBuildHeight() - 1, c.flatH() + 24));
        if (top < chunk.getMinBuildHeight()) return;
        m.set(x, top, z);
        if (!chunk.getBlockState(m).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) return;
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z));
        String id = biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        BlockState surface, under;
        if (id.contains("badlands") || id.contains("mesa") || id.contains("bryce")) { surface = Blocks.RED_SAND.defaultBlockState(); under = Blocks.RED_SANDSTONE.defaultBlockState(); }
        else if (id.contains("desert") || id.contains("beach") || id.contains("dune") || id.contains("sand")) { surface = Blocks.SAND.defaultBlockState(); under = Blocks.SANDSTONE.defaultBlockState(); }
        else if (biome.value().coldEnoughToSnow(m)) { surface = Blocks.SNOW_BLOCK.defaultBlockState(); under = Blocks.DIRT.defaultBlockState(); }
        else { surface = Blocks.GRASS_BLOCK.defaultBlockState(); under = Blocks.DIRT.defaultBlockState(); }
        chunk.setBlockState(m, surface, false);
        for (int y = top - 1; y >= top - 3; y--) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) chunk.setBlockState(m, under, false);
        }
    }

    private static int topBlock(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, int from) {
        for (int y = from; y >= chunk.getMinBuildHeight(); y--) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) return y;
        }
        return chunk.getMinBuildHeight() - 1;
    }

    private static void finishTunnel(ChunkAccess chunk, BlockPos.MutableBlockPos m, Places.Column c, int x, int z, long h) {
        double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        double r = c.tunnelD() / hw;
        int floor = (int) Math.floor(c.tunnelFloor());
        int top = (int) Math.ceil(c.tunnel().isCave() ? floor + 6 + 8 * Math.sqrt(1 - r * r) : floor + 3 + 4 * Math.sqrt(1 - r * r));
        // Only where the tunnel really is underground (rock within a few blocks above the arch).
        boolean roofed = false;
        for (int y = top; y < top + 4 && !roofed; y++) { m.set(x, y, z); roofed = chunk.getBlockState(m).isSolid(); }
        if (!roofed && c.hallStyle() == null) return;   // (in a natural chamber the roof is far above)
        for (int y = floor; y < top; y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).getFluidState().isEmpty()) chunk.setBlockState(m, Blocks.CAVE_AIR.defaultBlockState(), false);
        }
        m.set(x, floor - 1, z);
        BlockState below = chunk.getBlockState(m);
        if (below.isSolid()) chunk.setBlockState(m, Palettes.tunnel(c.tunnel().style).core(h), false);
        else chunk.setBlockState(m, Palettes.tunnel(c.tunnel().style).edge(h), false); // bridge over a natural cave
        if (c.hallStyle() != null && c.tunnelD() >= hw - 1) {   // a railing along the deck where it crosses a chasm (C-04)
            m.set(x, floor - 3, z);
            if (chunk.getBlockState(m).isAir()) {
                String st = c.tunnel().style == null ? "" : c.tunnel().style.toLowerCase(java.util.Locale.ROOT);
                BlockState rail = st.contains("dark") ? Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState()
                        : st.contains("volcan") || st.contains("lava") ? Blocks.BLACKSTONE_WALL.defaultBlockState() : Blocks.COBBLESTONE_WALL.defaultBlockState();
                m.set(x, floor, z);
                chunk.setBlockState(m, rail, false);
                return;
            }
        }
        // A lantern every ~20 blocks, on alternating walls.
        int seg = (int) Math.floor(c.tunnelS() / 20);
        double along = c.tunnelS() - seg * 20;
        if (along < 1 && Math.abs(c.tunnelD() - (hw - 1.5)) < 0.6 && (seg & 1) == (h & 1)) {
            m.set(x, floor, z);
            chunk.setBlockState(m, Blocks.LANTERN.defaultBlockState(), false);
        }
    }

    /** Fill a river channel or lake basin with water up to its level (the generator doesn't do this itself). */
    private static void fillWater(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, Places.Column c, int x, int z) {
        int level = (int) Math.floor(c.waterLevel());
        if (c.flatW() < 0.5 || c.flatH() > level + 1) return; // banks, or a town won here
        int top = topBlock(chunk, m, x, z, level + 8);
        if (top >= level) return;
        // Water only where the channel holds it: a dry neighbour (no water of its own) whose ground is below the water
        // would let it spill out and pour down whatever is beside it (a city tower's face south of Saffron).
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + d[0], nz = z + d[1];
            Places.Column n = s.column(nx, nz);
            if (n.hasWater()) continue;
            int ng;
            if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) ng = topBlock(chunk, m, nx, nz, level + 8);
            else if (n.flatW() >= 0.5) ng = Places.surfaceY(n.flatH());
            else continue; // natural ground in the next chunk: the banks rise into it
            if (ng < level) return;
        }
        for (int y = top + 1; y <= level; y++) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, Blocks.WATER.defaultBlockState(), false);
        }
    }

    /** Drain the cavern, give it a styled floor, and scatter a few lanterns. */
    private static void finishCavern(ChunkAccess chunk, BlockPos.MutableBlockPos m, Places.Column c, int x, int z, long h) {
        int floor = (int) Math.floor(c.cavernFloor());
        // Only under rock: a column open to the sky (or with the roof missing) is not painted, flooded or lit.
        int roof = (int) Math.ceil(c.cavernTop());
        // The rock over it may hold aquifer water first (Granite Cave near the sea was flooded to the roof and the water
        // pocket above it): the roof is the first solid block within 40, and water up to it is drained too. Under open sea
        // the water runs on up to the surface and no solid block comes, so a sea cavern stays as it is.
        boolean roofed = false;
        int lid = roof;
        for (int y = roof; y < roof + 40 && !roofed; y++) {
            m.set(x, y, z);
            BlockState st = chunk.getBlockState(m);
            roofed = st.isSolid();
            lid = y;
            if (!roofed && y >= roof + 6 && st.getFluidState().isEmpty()) break; // open air over the cavern: no roof
        }
        if (!roofed || topBlock(chunk, m, x, z, chunk.getMaxBuildHeight() - 1) < roof) return;
        for (int y = floor; y < Math.max(c.cavernTop(), lid); y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).getFluidState().isEmpty()) chunk.setBlockState(m, Blocks.CAVE_AIR.defaultBlockState(), false);
        }
        m.set(x, floor - 1, z);
        Palettes.Palette p = Palettes.tunnel(c.cavern().style);
        chunk.setBlockState(m, chunk.getBlockState(m).isSolid() ? p.core(h) : p.edge(h), false);
        double base = c.cavern().baseFloor();
        if (c.cavern().pool > 0 && !Double.isNaN(base)) {   // underground lake: water up to one below the dry floor
            int top = (int) Math.floor(base) - 2;
            for (int y = floor; y <= top; y++) {
                m.set(x, y, z);
                if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, Blocks.WATER.defaultBlockState(), false);
            }
            if (floor <= top) return;   // no lanterns under water
        }
        if (Long.remainderUnsigned(h >>> 40, 140) == 0) {
            m.set(x, floor, z);
            chunk.setBlockState(m, Blocks.LANTERN.defaultBlockState(), false);
        }
    }

    private static long hash(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return h;
    }
}
