package dev.cobbleregions.gen;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** A road's surface block (dirt path, sandstone, gravel, paving...) and its ragged edges, and plank decks over water at
 *  the waterline. Called from {@link SurfacePaint}. */
public final class RoadPaint {
    private RoadPaint() {}

    /** Blocks below the road's level past which the top block found is not the road's ground (a cave floor). */
    static final int ROAD_GROUND_GAP = 6;

    static void paint(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, int lx, int lz, long h, int sea,
                                  Places here, dev.cobbleregions.gen.RoadSurfaces.BiomeAt biomes) {
        double e = c.roadEdge() + ((h & 0xFF) / 255.0 - 0.5) * 1.4; // ragged edges
        boolean core = e <= 0;
        boolean edge = !core && e <= 2 && ((h >>> 8) & 0xFF) < 110;
        if (!core && !edge && c.roadEdge() > 0) return;
        // Scan for the real top block (don't trust the WG heightmap here; chunk-system mods may not have primed it).
        int top = Ground.topBlock(chunk, m, x, z, (int) Math.min(chunk.getMaxBuildHeight() - 1, c.flatH() + 24));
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
}
