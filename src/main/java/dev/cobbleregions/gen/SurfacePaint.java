package dev.cobbleregions.gen;

import dev.cobbleregions.util.Noise;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Paints each chunk right after its surface is built, before trees and plants: the ground (grass back over dug stone,
 * rock on made slopes, volcanic ground and crater banks) and lake and river water here; roads in {@link RoadPaint} and
 * caves in {@link CavePaint}. Road blocks aren't ground trees or grass grow on, so vegetation stays off the road by
 * itself.
 */
public final class SurfacePaint {
    private SurfacePaint() {}

    /** Paints one chunk after its surface is built (from SurfacePaintMixin). sea: the generator's sea level; biomes: the
     *  generator's noise biomes, for the road's planned surface. */
    public static void paint(ChunkAccess chunk, int sea, RoadSurfaces.BiomeAt biomes) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return;
        ChunkPos cp = chunk.getPos();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        java.util.List<int[]> pools = new java.util.ArrayList<>();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            Column c = s.column(x, z);
            Places pl = s.placesAt(x, z);
            if (pl != null && c.hallStyle() == null && c.tunnel() == null) CavePaint.rockMass(chunk, m, pl, x, z);
            if (c == Column.NONE) continue;
            long h = Noise.hash(x, z, 0);
            double lava = pl == null ? Double.NaN : pl.lavaShore(x, z, CRATER_ROCK);
            if (c.hasWater()) fillWater(s, chunk, m, c, x, z, !Double.isNaN(lava));
            if (c.flatW() >= 0.3 && !c.hasWater()) resurface(chunk, m, c, x, z);
            if (!c.hasWater() && !(c.road() != null && c.roadEdge() <= 4) && pl != null) {
                int slope = pl.artificialSlope(x, z);
                if (slope != 0) padRock(chunk, m, x, z, h, slope == dev.cobbleregions.world.Columns.SLOPE_MOUND);
            }
            if (!c.hasWater()) volcanicGround(chunk, m, c, x, z);
            // after resurfacing (it laid grass back over the rock); bank columns carry the lake's level too, with their
            // ground above it, so the shore is painted wherever the top is still dry ground
            if (!Double.isNaN(lava) && !(c.road() != null && c.roadEdge() <= 3)) volcanicShore(chunk, m, x, z, lava, h);
            if (c.road() != null && c.onBridge()) { if (c.deckEdge() <= 1.0) Bridges.paint(chunk, m, c, x, z, h); }
            else if (c.road() != null && c.roadEdge() <= 2.5) RoadPaint.paint(chunk, m, c, x, z, lx, lz, h, sea, pl, biomes);
            if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel())) CavePaint.finishTunnel(chunk, m, c, x, z, h);
            if (c.grid() != null) GridCaves.paint(chunk, m, c.grid(), x, z, h);
            if (c.tunnel2() != null) CavePaint.crossingLip(chunk, m, c, x, z, h);
            if (c.cavern() != null) CavePaint.finishCavern(chunk, m, c, x, z, h);
            if (c.hallStyle() != null && (c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()))) CavePaint.finishHall(chunk, m, c, x, z, h, pl == null || !pl.openCavern(c.hallOwner()));
            if (!Double.isNaN(c.poolTop())) CavePaint.fillPool(s, chunk, m, c, x, z, pools);
            if (pl != null) CavePaint.mouthSnow(chunk, m, c, pl, x, z);
        }
        CavePaint.sealPools(s, chunk, m, pools);
        CavePaint.sealEdges(s, chunk, m);
    }

    /**
     * Where a town or road cut into a hill, Minecraft's surface rules can still see the new ground as underground and
     * leave bare stone. Put the biome's ground back: grass over dirt, sand in deserts and on beaches,
     * red sand in badlands, snow over dirt in snowy biomes. Since the first guess of the surface is shaped like the
     * final terrain (RandomStateMixin), this fixes about 57% fewer columns (8925 against 20525 in three test areas,
     * 2026-12-06); the rest still needs it.
     */
    static void resurface(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z) {
        int top = Ground.topBlock(chunk, m, x, z, (int) Math.min(chunk.getMaxBuildHeight() - 1, c.flatH() + 24));
        if (top < chunk.getMinBuildHeight()) return;
        m.set(x, top, z);
        if (!chunk.getBlockState(m).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) return;
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z));
        String id = biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        BlockState surface, under;
        if (id.contains("badlands") || id.contains("mesa") || id.contains("bryce")) { surface = Blocks.RED_SAND.defaultBlockState(); under = Blocks.RED_SANDSTONE.defaultBlockState(); }
        else if (id.contains("desert") || id.contains("beach") || id.contains("dune") || id.contains("sand")) { surface = Blocks.SAND.defaultBlockState(); under = Blocks.SANDSTONE.defaultBlockState(); }
        else if (rocky(id)) return;   // bare rock is this biome's ground (stony peaks: grass strips beside every route, R-13)
        else if (biome.value().coldEnoughToSnow(m)) { surface = Blocks.SNOW_BLOCK.defaultBlockState(); under = Blocks.DIRT.defaultBlockState(); }
        else { surface = Blocks.GRASS_BLOCK.defaultBlockState(); under = Blocks.DIRT.defaultBlockState(); }
        chunk.setBlockState(m, surface, false);
        for (int y = top - 1; y >= top - 3; y--) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) chunk.setBlockState(m, under, false);
        }
    }

    /** Whether a biome's own ground is bare rock. */
    static boolean rocky(String biome) {
        for (String k : new String[]{"stony", "rocky", "gravelly", "granite", "cliffs", "spires", "jagged", "volcanic", "caldera"}) if (biome.contains(k)) return true;
        return false;
    }

    /**
     * A volcanic biome's own ground (Terralith's volcanic peaks and crater): blackstone, smooth basalt and basalt in
     * broad bands, gravel between them, thin magma seams in the crater. Terralith paints these only above its first
     * guess of the surface, so ground a crater bank or a road dug below that came out as bare stone, and resurfacing
     * laid grass on it (Mt. Chimney's crater bowl; maintainer: "Mount chiminey should be volcanic all around the
     * crater, like the biome").
     */
    static void volcanicGround(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z) {
        int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        if (top < chunk.getMinBuildHeight()) return;
        m.set(x, top, z);
        BlockState old = chunk.getBlockState(m);
        if (!old.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) && !old.is(Blocks.GRASS_BLOCK) && !old.is(Blocks.DIRT)) return;
        String id = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z)).unwrapKey()
                .map(k -> k.location().getPath()).orElse("");
        if (!id.contains("volcanic")) return;
        boolean crater = id.contains("crater");
        double n = bandNoise(x, z);
        BlockState st = crater && Math.abs(n) < 0.025 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                : Math.abs(n) < 0.11 ? Blocks.BLACKSTONE.defaultBlockState()
                : Math.abs(n) < 0.25 ? Blocks.SMOOTH_BASALT.defaultBlockState()
                : Math.abs(n) < 0.75 ? Blocks.BASALT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
        for (int y = top; y >= top - 3; y--) {
            m.set(x, y, z);
            BlockState b = chunk.getBlockState(m);
            if (!b.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) && !b.is(Blocks.GRASS_BLOCK) && !b.is(Blocks.DIRT)) break;
            chunk.setBlockState(m, y == top || !st.is(Blocks.GRAVEL) ? st : Blocks.BASALT.defaultBlockState(), false);
        }
    }

    /** Smooth value noise in [-1, 1] (cells of 24 blocks, plus a finer octave), for broad bands of rock. */
    static double bandNoise(int x, int z) {
        return 0.7 * Noise.value2(x / 24.0, z / 24.0, 0x51ED) + 0.3 * Noise.value2(x / 8.0, z / 8.0, 0x7A3);
    }

    /**
     * R-07: on a pad's blend ring or a cave mouth's mound flank, the steep parts show rock
     * like a natural hillside instead of grass laid over the whole made slope: a 2+ block step to a neighbour is bare
     * stone, a 1-block step in broad patches. The slope is read from this chunk's own columns. A cave mouth's mound in
     * rocky land (Caves.mouthRock) is rock all over, with a few small patches of grass (maintainer, 2026-12-08).
     */
    static void padRock(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, long h, boolean mound) {
        int lx = x & 15, lz = z & 15;
        var hm = net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG;
        int top = chunk.getHeight(hm, lx, lz);
        if (top < chunk.getMinBuildHeight()) return;
        // bare rock all over only where the ground round it is rock too: on a grassy height it stood out grey (C-23)
        if (mound) mound = rocky(chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z)).unwrapKey()
                .map(k -> k.location().getPath()).orElse(""));
        int drop = 0;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = lx + d[0], nz = lz + d[1];
            if (nx < 0 || nx > 15 || nz < 0 || nz > 15) continue;
            drop = Math.max(drop, Math.abs(chunk.getHeight(hm, nx, nz) - top));
        }
        if (mound ? Noise.value2(x / 7.0, z / 7.0, 0x3B1) < -0.55 : drop < 1 || (drop < 2 && Noise.value2(x / 9.0, z / 9.0, 0x2A7) < 0.15)) return;
        BlockState rock = (h >>> 40) % 6 == 0 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        for (int y = top; y >= top - 2; y--) {
            m.set(x, y, z);
            BlockState b = chunk.getBlockState(m);
            if (!(b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.PODZOL) || b.is(Blocks.SNOW_BLOCK)
                    || b.is(Blocks.MYCELIUM))) break;
            chunk.setBlockState(m, rock, false);
        }
    }

    /** How far out from a lava crater's shore its banks are volcanic rock (blocks). */
    static final double CRATER_ROCK = 40;

    /**
     * A lava crater's banks (Mt. Chimney): the ground's top layers turn to volcanic rock, magma at the shore and
     * scattered further up, basalt and blackstone beyond, fading out into the mountain's own ground; plants and trees
     * on it are cleared (nothing grows by the lava, and it would set them alight).
     */
    static void volcanicShore(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, double e, long h) {
        double out = -e;   // blocks out from the shore
        double r = ((h >>> 20) & 0xFFFF) / 65535.0;
        if (out > CRATER_ROCK * (0.65 + 0.35 * r)) return;   // a ragged outer edge
        int top = Ground.topBlock(chunk, m, x, z, chunk.getMaxBuildHeight() - 1);
        if (top < chunk.getMinBuildHeight()) return;
        m.set(x, top, z);
        if (!chunk.getBlockState(m).getFluidState().isEmpty()) return;   // the lava itself (or water)
        for (int y = top + 1; y < top + 3; y++) { m.set(x, y, z); if (!chunk.getBlockState(m).isAir()) chunk.setBlockState(m, Blocks.AIR.defaultBlockState(), false); }
        double magma = out < 4 ? 0.6 : out < 12 ? 0.25 : 0.06;
        for (int k = 0; k < 4; k++) {
            m.set(x, top - k, z);
            BlockState old = chunk.getBlockState(m);
            if (old.isAir() || !old.getFluidState().isEmpty()) break;
            double v = ((Noise.hash(x, (top - k) * 131 + z, 0) >>> 11) & 0xFFFF) / 65535.0;
            BlockState st = k == 0 && v < magma ? Blocks.MAGMA_BLOCK.defaultBlockState()
                    : v < 0.45 ? Blocks.BASALT.defaultBlockState() : v < 0.8 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
            chunk.setBlockState(m, st, false);
        }
    }

    /** Fill a river channel or lake basin with water up to its level (the generator doesn't do this itself). */

    static void fillWater(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, boolean lava) {
        int level = (int) Math.floor(c.waterLevel());
        if (c.flatW() < 0.5 || c.flatH() > level + 1) return; // banks, or a town won here
        int top = Ground.topBlock(chunk, m, x, z, level + 8);
        // a lava lake fills down to the rock: the noise left sea water under Y 63 in Mt. Chimney's crater, and the lava
        // stood on it (lava over a water layer)
        if (lava) while (top > chunk.getMinBuildHeight() && chunk.getBlockState(m.set(x, top, z)).is(Blocks.WATER)) top--;
        if (top >= level) return;
        // Water only where the channel holds it: a dry neighbour (no water of its own) whose ground is below the water
        // would let it spill out and pour down whatever is beside it (a city tower's face south of Saffron).
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + d[0], nz = z + d[1];
            Column n = s.column(nx, nz);
            if (n.hasWater()) continue;
            int ng;
            if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) ng = Ground.topBlock(chunk, m, nx, nz, level + 8);
            else if (n.flatW() >= 0.5) ng = Places.surfaceY(n.flatH());
            else continue; // natural ground in the next chunk: the banks rise into it
            if (ng < level) return;
        }
        for (int y = top + 1; y <= level; y++) {
            m.set(x, y, z);
            BlockState was = chunk.getBlockState(m);
            if (was.isAir() || lava && was.is(Blocks.WATER)) chunk.setBlockState(m, (lava ? Blocks.LAVA : Blocks.WATER).defaultBlockState(), false);
        }
        if (lava) {   // the crater floor under the lava is volcanic rock too
            m.set(x, top, z);
            if (chunk.getBlockState(m).isSolid()) chunk.setBlockState(m, ((Noise.hash(x, z, 0) >>> 7) & 3) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState(), false);
        }
    }
}
