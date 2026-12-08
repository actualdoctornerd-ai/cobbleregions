package dev.cobbleregions.mixin;

import dev.cobbleregions.util.Noise;
import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Tunnel;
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
        java.util.List<int[]> pools = new java.util.ArrayList<>();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            Column c = s.column(x, z);
            if (c == Column.NONE) continue;
            long h = Noise.hash(x, z, 0);
            Places pl = s.placesAt(x, z);
            double lava = pl == null ? Double.NaN : pl.lavaShore(x, z, CRATER_ROCK);
            if (c.hasWater()) fillWater(s, chunk, m, c, x, z, !Double.isNaN(lava));
            if (c.flatW() >= 0.3 && !c.hasWater()) resurface(chunk, m, c, x, z);
            if (!c.hasWater() && !(c.road() != null && c.roadEdge() <= 4) && pl != null && pl.artificialSlope(x, z)) padRock(chunk, m, x, z, h);
            if (!c.hasWater()) volcanicGround(chunk, m, c, x, z);
            // after resurfacing (it laid grass back over the rock); bank columns carry the lake's level too, with their
            // ground above it, so the shore is painted wherever the top is still dry ground
            if (!Double.isNaN(lava) && !(c.road() != null && c.roadEdge() <= 3)) volcanicShore(chunk, m, x, z, lava, h);
            if (c.road() != null && c.onBridge()) { if (c.deckEdge() <= 1.0) dev.cobbleregions.gen.Bridges.paint(chunk, m, c, x, z, h); }
            else if (c.road() != null && c.roadEdge() <= 2.5) paintRoad(chunk, m, c, x, z, lx, lz, h, sea, pl,
                    (bx, by, bz) -> ((NoiseBasedChunkGenerator) (Object) this).getBiomeSource().getNoiseBiome(QuartPos.fromBlock(bx), QuartPos.fromBlock(by), QuartPos.fromBlock(bz), randomState.sampler()));
            if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel())) finishTunnel(chunk, m, c, x, z, h);
            if (c.tunnel2() != null) crossingLip(chunk, m, c, x, z, h);
            if (c.cavern() != null) finishCavern(chunk, m, c, x, z, h);
            if (c.hallStyle() != null && (c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()))) finishHall(chunk, m, c, x, z, h);
            if (!Double.isNaN(c.poolTop())) fillPool(s, chunk, m, c, x, z, pools);
            if (pl != null) mouthSnow(chunk, m, c, pl, x, z);
        }
        sealPools(s, chunk, m, pools);
        sealEdges(s, chunk, m);
    }

    /**
     * C-01: powder snow (snowy slopes and groves paint patches of it) on a cave mouth's level approach or in its open cut
     * becomes snow blocks: outside Ice Path's east mouth a player sank into it on the way in.
     */
    private static void mouthSnow(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, Places pl, int x, int z) {
        int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        Boolean near = null;
        for (int y = top + 1; y >= top - 3; y--) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).is(Blocks.POWDER_SNOW)) continue;
            if (near == null) {   // at a mouth, or on a cave route's floor where its cut lies open (C-02: powder snow on
                // Lake Acuity's walkway 45 blocks in, random seed)
                double[] r = pl.nearestCaveRoute(x, z, 12);
                near = pl.nearCaveMouth(x, z, 2) || r != null && r[0] < r[2] + 1 && y >= Math.floor(r[1]) - 3 && y <= Math.floor(r[1]) + 2;
            }
            if (!near) break;
            chunk.setBlockState(m, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        }
        // C-02: under a roofed corridor near the surface the surface rules still paint powder snow on the walkway and up
        // to ~5 under it (Lake Acuity's entrance, random seed: a 4-deep patch you sank through), so on a cave route's
        // own columns the band from 6 under its floor to 2 over it is checked whatever lies above
        if (c.tunnel() == null || !c.tunnel().isCave() || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 1 || Double.isNaN(c.tunnelFloor())) return;
        int f = (int) Math.floor(c.tunnelFloor());
        for (int y = Math.min(f + 2, top - 4); y >= f - 6; y--) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).is(Blocks.POWDER_SNOW)) chunk.setBlockState(m, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        }
    }

    /**
     * A natural chamber (C-04): in a cave of its own rock (ice, volcanic, dark...) the bare stone round the
     * open space turns into that rock; the floor gets the cave's own stone (a path on side trails and in grottos). No
     * lanterns here: they stand on the cave route itself only (finishTunnel; maintainer: "lets just remove the lanterns
     * not on the routes themselves").
     */
    private static void finishHall(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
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
                if (exposed) { m.set(x, y, z); chunk.setBlockState(m, wall[(int) Long.remainderUnsigned(Noise.hash(x, y * 31 + z, 0), wall.length)], false); }
            }
        }
        boolean path = c.hallClear() > 0;
        // Vanilla-shaped caves keep their own floors (stone, gravel, their biome's blocks); only trails, grottos and the
        // level ground round structures get a laid floor.
        if (!path) return;
        for (int y = f; y < f + 4; y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) continue;
            m.set(x, y - 1, z);
            if (!chunk.getBlockState(m).isSolid()) return;   // over a natural cave below: leave it
            chunk.setBlockState(m, (path ? Palettes.trail(c.hallStyle()) : Palettes.tunnel(c.hallStyle())).core(h), false);
            return;
        }
    }

    /**
     * A pool in a natural cavern's floor (Columns: its dips under the cavern's level): water, or lava in a volcanic cave,
     * from the floor up to the pool's line. Where a neighbouring column is open lower down and no pool (a side trail, a
     * corridor), the water here stops under that floor. Where nothing solid lies within POOL_HOLE under the line (a
     * natural cave under the dip), a bed of the cave's rock is laid there.
     */
    private static void fillPool(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, java.util.List<int[]> pools) {
        int w = poolSurface(s, c, x, z);
        BlockState rock = poolRock(c.hallStyle());
        int bottom = w - POOL_HOLE;
        for (int y = w; y > w - POOL_HOLE; y--) {
            m.set(x, y, z);
            BlockState st = chunk.getBlockState(m);
            if (!st.isAir() && st.getFluidState().isEmpty()) { bottom = y; break; }
        }
        m.set(x, bottom, z);
        if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, rock, false);
        BlockState fluid = "volcanic".equals(c.hallStyle()) ? Blocks.LAVA.defaultBlockState() : Blocks.WATER.defaultBlockState();
        boolean any = false;
        for (int y = bottom + 1; y <= w; y++) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).isAir()) { chunk.setBlockState(m, fluid, false); any = true; }
        }
        if (any) pools.add(new int[]{x, z, bottom + 1, w, "volcanic".equals(c.hallStyle()) ? 1 : 0, rockIndex(c.hallStyle())});
    }

    /** The top of a pool column's fluid: its line, or under the floor of a neighbour open lower down that is no pool
     *  (from the planned columns only, so the chunk on either side of an edge works it out alike). */
    private static int poolSurface(CobbleRegionsState s, Column c, int x, int z) {
        int w = (int) Math.floor(c.poolTop());
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            Column n = s.column(x + d[0], z + d[1]);
            if (!Double.isNaN(n.poolTop())) continue;
            double nf = Double.NaN;
            if (n.tunnel() != null && n.tunnelD() < CobbleRegionsState.tunnelHalfWidth(n.tunnel())) nf = n.tunnelFloor();
            else if (n.hallStyle() != null && !(n.pillarD() < n.pillarR())) nf = n.hallFloor();
            if (!Double.isNaN(nf) && nf <= w) w = Math.min(w, (int) Math.floor(nf) - 1);
        }
        return w;
    }

    /**
     * Across the chunk's edges: a column here beside a pool column in the next chunk gets the pool's rock in its air from
     * the pool's deepest bed (or, a pool column itself, from its own surface) up to that pool's surface: that chunk can't
     * seal this one, and faces of lava stood on air at chunk edges in Fiery Path. Never in a route's corridor.
     */
    private static void sealEdges(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            if (lx != 0 && lx != 15 && lz != 0 && lz != 15) continue;
            int x = x0 + lx, z = z0 + lz;
            Column c = null;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], nz = z + d[1];
                if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) continue;
                Column n = s.column(nx, nz);
                if (Double.isNaN(n.poolTop())) continue;
                if (c == null) c = s.column(x, z);
                if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 1) break;
                int w = poolSurface(s, n, nx, nz);
                // a pool column here stands lower than the neighbour's where it was lowered under a dry floor beside it
                // (poolSurface): the step between them is sealed (Fiery Path, -4432,-15,4025)
                int from = Double.isNaN(c.poolTop()) ? w - POOL_HOLE + 1 : poolSurface(s, c, x, z) + 1;
                BlockState rock = poolRock(n.hallStyle());
                for (int y = from; y <= w; y++) {
                    m.set(x, y, z);
                    if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, rock, false);
                }
            }
        }
    }

    /** Blocks under a pool's line within which it finds its bed; deeper, a bed is laid. */
    private static final int POOL_HOLE = 16;

    /**
     * After the chunk's pools are poured: air beside the pool's fluid in this chunk (a vanilla cave widened into the rim,
     * a pocket under an overhang) becomes the cave's rock, so no open face of water stands to spill once a block next to
     * it changes. Across the chunk's edge, sealEdges.
     */
    private static void sealPools(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, java.util.List<int[]> pools) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int[] p : pools) {
            BlockState rock = POOL_ROCKS[p[5]];
            for (int y = p[2]; y <= p[3]; y++) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = p[0] + d[0], nz = p[1] + d[1];
                if (nx < x0 || nx >= x0 + 16 || nz < z0 || nz >= z0 + 16) continue;
                Column n = s.column(nx, nz);
                if (n.tunnel() != null && n.tunnelD() < CobbleRegionsState.tunnelHalfWidth(n.tunnel()) + 1) continue;   // never in a route's corridor
                m.set(nx, y, nz);
                if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, rock, false);
            }
        }
    }

    private static final BlockState[] POOL_ROCKS = {Blocks.STONE.defaultBlockState(), Blocks.BASALT.defaultBlockState(),
            Blocks.DEEPSLATE.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState()};

    private static int rockIndex(String style) {
        return "volcanic".equals(style) ? 1 : "dark".equals(style) ? 2 : "ice".equals(style) ? 3 : 0;
    }

    private static BlockState poolRock(String style) { return POOL_ROCKS[rockIndex(style)]; }

    /** Blocks below the road's level past which the top block found is not the road's ground (a cave floor). */
    private static final int ROAD_GROUND_GAP = 6;

    private static void paintRoad(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, int lx, int lz, long h, int sea,
                                  Places here, dev.cobbleregions.gen.RoadSurfaces.BiomeAt biomes) {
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
        // P11: the road's own ground isn't here (a cavern opened under the route, Mt. Silver): the top found is the cave
        // floor far below the road's level, and painting it left a route-shaped strip on the cavern floor.
        if (top < Places.surfaceY(c.flatH()) - ROAD_GROUND_GAP) return;
        if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) && top > c.tunnelFloor() + 2
                && !(c.tunnel().isCave() && Math.abs(top - Places.surfaceY(c.flatH())) <= 3)) return; // mountain above a tunnel
        // (but not a cave route passing under the road with the road's own ground on top: R-01, Route 5-6 lost 30 blocks
        // of road over the Underground Path)
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z));
        String surface = c.road().surface;
        // R-02: the biome's road is planned along the whole route (gen/RoadSurfaces), so a small biome patch or the snow
        // line touching the road no longer swaps its surface for a few blocks and back.
        String planned = surface == null && here != null ? dev.cobbleregions.gen.RoadSurfaces.at(here, c.road(), c.roadS(), biomes) : null;
        boolean cold = planned != null ? planned.equals("snow") : biome.value().coldEnoughToSnow(m);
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
        if (surface == null) surface = planned;
        Palettes.Palette p = Palettes.road(surface, biome, cold);
        chunk.setBlockState(m, core ? p.core(h, x, z) : p.edge(h), false);
    }

    /**
     * Where a town or road cut into a hill, Minecraft's surface rules can still see the new ground as underground and
     * leave bare stone. Put the biome's ground back: grass over dirt, sand in deserts and on beaches,
     * red sand in badlands, snow over dirt in snowy biomes. Since the first guess of the surface is shaped like the
     * final terrain (RandomStateMixin), this fixes about 57% fewer columns (8925 against 20525 in three test areas,
     * 2026-12-06); the rest still needs it.
     */
    private static void resurface(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z) {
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

    /**
     * A volcanic biome's own ground (Terralith's volcanic peaks and crater): blackstone, smooth basalt and basalt in
     * broad bands, gravel between them, thin magma seams in the crater. Terralith paints these only above its first
     * guess of the surface, so ground a crater bank or a road dug below that came out as bare stone, and resurfacing
     * laid grass on it (Mt. Chimney's crater bowl; maintainer: "Mount chiminey should be volcanic all around the
     * crater, like the biome").
     */
    private static void volcanicGround(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z) {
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
    private static double bandNoise(int x, int z) {
        return 0.7 * Noise.value2(x / 24.0, z / 24.0, 0x51ED) + 0.3 * Noise.value2(x / 8.0, z / 8.0, 0x7A3);
    }

    private static int topBlock(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, int from) {
        for (int y = from; y >= chunk.getMinBuildHeight(); y--) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) return y;
        }
        return chunk.getMinBuildHeight() - 1;
    }

    /**
     * R-07: on a pad's blend ring or a cave mouth's mound flank, the steep parts show rock
     * like a natural hillside instead of grass laid over the whole made slope: a 2+ block step to a neighbour is bare
     * stone, a 1-block step in broad patches. The slope is read from this chunk's own columns.
     */
    private static void padRock(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, long h) {
        int lx = x & 15, lz = z & 15;
        var hm = net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG;
        int top = chunk.getHeight(hm, lx, lz);
        if (top < chunk.getMinBuildHeight()) return;
        int drop = 0;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = lx + d[0], nz = lz + d[1];
            if (nx < 0 || nx > 15 || nz < 0 || nz > 15) continue;
            drop = Math.max(drop, Math.abs(chunk.getHeight(hm, nx, nz) - top));
        }
        if (drop < 1 || (drop < 2 && Noise.value2(x / 9.0, z / 9.0, 0x2A7) < 0.15)) return;
        BlockState rock = (h >>> 40) % 6 == 0 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        for (int y = top; y >= top - 2; y--) {
            m.set(x, y, z);
            BlockState b = chunk.getBlockState(m);
            if (!(b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.PODZOL) || b.is(Blocks.SNOW_BLOCK)
                    || b.is(Blocks.MYCELIUM))) break;
            chunk.setBlockState(m, rock, false);
        }
    }

    private static void finishTunnel(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
        // C-10: past either end of the centre line every column projects onto the end point (tunnelS 0 or the length), so
        // the round cap there got the route's floor as a disc and a whole ring of lanterns: Mt. Silver's entrance passage
        // ended in its cavern in a big dirt circle full of lanterns. Inside a cavern the cap is the cavern's own floor.
        double len = c.tunnel().length();
        boolean cap = c.tunnelS() <= 0.5 || c.tunnelS() >= len - 0.5;
        if (cap && c.cavern() != null) return;
        double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        double r = c.tunnelD() / hw;
        int floor = (int) Math.floor(c.tunnelFloor());
        int top = (int) Math.ceil(c.tunnel().isCave() ? floor + 6 + 8 * Math.sqrt(1 - r * r) : floor + 3 + 4 * Math.sqrt(1 - r * r));
        // C-02/C-04: the walkway's outer column where the ground beside it falls away (a chamber, a cavern's room, a
        // crossing corridor below) gets a rock rail (deckLip), decided before the roof test: over a cavern's room or a
        // crossing the roof is far above too.
        boolean lip = c.tunnel().isCave() && c.tunnelD() >= hw - 1 && dropBeside(chunk, m, c.tunnel(), hw, floor, x, z);
        // Only where the tunnel really is underground (rock within a few blocks above the arch).
        boolean roofed = false;
        for (int y = top; y < top + 4 && !roofed; y++) { m.set(x, y, z); roofed = chunk.getBlockState(m).isSolid(); }
        if (!roofed && c.hallStyle() == null && !lip) return;   // (in a natural chamber the roof is far above)
        for (int y = floor; y < top; y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).getFluidState().isEmpty()) chunk.setBlockState(m, Blocks.CAVE_AIR.defaultBlockState(), false);
        }
        m.set(x, floor - 1, z);
        BlockState below = chunk.getBlockState(m);
        if (below.isSolid()) chunk.setBlockState(m, Palettes.tunnel(c.tunnel().style).core(h), false);
        else chunk.setBlockState(m, Palettes.tunnel(c.tunnel().style).edge(h), false); // bridge over a natural cave
        if (lip) { deckLip(chunk, m, c.tunnel().style, floor, x, z, h); return; }   // no lantern on the rail
        // A lantern every ~20 blocks, on alternating walls.
        int seg = (int) Math.floor(c.tunnelS() / 20);
        double along = c.tunnelS() - seg * 20;
        if (!cap && along < 1 && Math.abs(c.tunnelD() - (hw - 1.5)) < 0.6 && (seg & 1) == (h & 1)) {
            m.set(x, floor, z);
            chunk.setBlockState(m, Blocks.LANTERN.defaultBlockState(), false);
        }
    }

    /**
     * C-02/C-04 deck edges: where a cave route's walkway crosses open space on its 2-block deck (a natural chamber or
     * its chasm, a cavern's room, a second cave route's corridor below) the deck used to end at the corridor's half
     * width with a 5-45 block drop beside it and no railing. Generic rule: the walkway's outer column gets a rock rail
     * where the ground beside it falls more than 3 blocks: a neighbouring column in this chunk open from just under the
     * walkway's level to 4 below (the walkway itself and the corridor's rock walls are solid there; a vanilla cave under
     * an enclosed corridor gets no rail); a neighbour in another chunk is judged from its plan (a cavern room, chamber or
     * other corridor floor 4+ below the walkway).
     */
    private static boolean dropBeside(ChunkAccess chunk, BlockPos.MutableBlockPos m, Tunnel t, double hw, int floor, int x, int z) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        CobbleRegionsState s = null;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + d[0], nz = z + d[1];
            if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) {
                boolean drop = true;
                for (int y = floor - 1; y >= floor - 4 && drop; y--) drop = open(chunk, m, nx, y, nz);
                if (drop) return true;
                continue;
            }
            if (s == null && (s = CobbleRegionsState.get()) == null) return false;
            Column n = s.column(nx, nz);
            if (n.tunnel() == t && n.tunnelD() < hw || n.tunnel2() == t && n.tunnel2D() < hw) continue;   // more walkway
            if (n.cavern() != null && Math.floor(n.cavernFloor()) <= floor - 4 && n.cavernTop() > floor) return true;
            if (n.hallStyle() != null && n.hallFloor() <= floor - 4 && n.hallTop() > floor && (n.hallClear() > 0 || n.hallOpen() > 0.5)) return true;
            if (lowerCorridor(n.tunnel(), n.tunnelD(), n.tunnelFloor(), t, floor) || lowerCorridor(n.tunnel2(), n.tunnel2D(), n.tunnel2Floor(), t, floor)) return true;
        }
        return false;
    }

    /** Another cave route's corridor at this column whose floor lies 4+ below the walkway and whose room reaches up to it. */
    private static boolean lowerCorridor(Tunnel o, double d, double f, Tunnel t, int floor) {
        if (o == null || o == t || !o.isCave() || Double.isNaN(f) || d >= CobbleRegionsState.tunnelHalfWidth(o)) return false;
        return Math.floor(f) <= floor - 4 && Math.floor(f) + 6 >= floor;
    }

    private static boolean open(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int y, int z) {
        m.set(x, y, z);
        BlockState b = chunk.getBlockState(m);
        return b.isAir() || !b.getFluidState().isEmpty();
    }

    /**
     * The rail itself: a low wall of the cave's own stone on the walkway's outer column (walls can't be jumped, and
     * connect to each other once the chunk is finished), with every fourth or so block a rough lump of the same rock so
     * it reads as a natural rock lip, not a fence.
     */
    private static void deckLip(ChunkAccess chunk, BlockPos.MutableBlockPos m, String style, int floor, int x, int z, long h) {
        m.set(x, floor, z);
        if (!chunk.getBlockState(m).isAir()) return;
        String k = style == null ? "" : style.toLowerCase(java.util.Locale.ROOT);
        boolean lump = ((h >>> 24) & 3) == 0;
        boolean alt = ((h >>> 27) & 1) == 0;
        BlockState st;
        if (k.contains("ice") || k.contains("frozen") || k.contains("snow"))
            st = lump ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.DIORITE_WALL.defaultBlockState();
        else if (k.contains("dark") || k.contains("deep"))
            st = lump ? (alt ? Blocks.COBBLED_DEEPSLATE : Blocks.TUFF).defaultBlockState() : (alt ? Blocks.COBBLED_DEEPSLATE_WALL : Blocks.TUFF_WALL).defaultBlockState();
        else if (k.contains("lava") || k.contains("volcan") || k.contains("magma") || k.contains("fire"))
            st = lump ? (alt ? Blocks.BLACKSTONE : Blocks.BASALT).defaultBlockState() : Blocks.BLACKSTONE_WALL.defaultBlockState();
        else if (k.contains("crystal") || k.contains("amethyst") || k.contains("moon"))
            st = lump ? Blocks.CALCITE.defaultBlockState() : Blocks.DIORITE_WALL.defaultBlockState();
        else if (k.contains("sand") || k.contains("desert"))
            st = lump ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SANDSTONE_WALL.defaultBlockState();
        else
            st = lump ? (alt ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState() : (alt ? Blocks.COBBLESTONE_WALL : Blocks.MOSSY_COBBLESTONE_WALL).defaultBlockState();
        chunk.setBlockState(m, st, false);
        if (!lump) chunk.markPosForPostprocessing(m.immutable());
    }

    /**
     * The same rail for the second of two crossing cave routes (Column.tunnel2): where it is not the column's nearest
     * route finishTunnel never sees its walkway, so its outer column over the other corridor (the Diglett's Cave /
     * Underground Path 5-6 crossing) gets the rail here, where its deck is kept (ShapeFunctions.crossingDeck).
     */
    private static void crossingLip(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
        Tunnel t2 = c.tunnel2();
        if (t2 == null || !t2.isCave() || Double.isNaN(c.tunnel2Floor()) || c.tunnel() == null) return;
        double hw2 = CobbleRegionsState.tunnelHalfWidth(t2);
        if (c.tunnel2D() < hw2 - 1 || c.tunnel2D() >= hw2) return;
        int f2 = (int) Math.floor(c.tunnel2Floor()), f1 = (int) Math.floor(c.tunnelFloor());
        boolean in1 = c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        if (in1 && f2 < f1 + dev.cobbleregions.gen.ShapeFunctions.CROSS_CLEAR) return;   // no deck kept: the corridors meet
        if (dropBeside(chunk, m, t2, hw2, f2, x, z)) deckLip(chunk, m, t2.style, f2, x, z, h);
    }

    /** Fill a river channel or lake basin with water up to its level (the generator doesn't do this itself). */
    /** How far out from a lava crater's shore its banks are volcanic rock (blocks). */
    private static final double CRATER_ROCK = 40;

    /**
     * A lava crater's banks (Mt. Chimney): the ground's top layers turn to volcanic rock, magma at the shore and
     * scattered further up, basalt and blackstone beyond, fading out into the mountain's own ground; plants and trees
     * on it are cleared (nothing grows by the lava, and it would set them alight).
     */
    private static void volcanicShore(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, double e, long h) {
        double out = -e;   // blocks out from the shore
        double r = ((h >>> 20) & 0xFFFF) / 65535.0;
        if (out > CRATER_ROCK * (0.65 + 0.35 * r)) return;   // a ragged outer edge
        int top = topBlock(chunk, m, x, z, chunk.getMaxBuildHeight() - 1);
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

    private static void fillWater(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, boolean lava) {
        int level = (int) Math.floor(c.waterLevel());
        if (c.flatW() < 0.5 || c.flatH() > level + 1) return; // banks, or a town won here
        int top = topBlock(chunk, m, x, z, level + 8);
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
            if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) ng = topBlock(chunk, m, nx, nz, level + 8);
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

    /** Drain the cavern, give it a styled floor, and scatter a few lanterns. */
    private static void finishCavern(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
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
            if (floor <= top) return;
        }
    }

}
