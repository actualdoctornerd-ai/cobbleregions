package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Plugs holes from the surface into one of our caves (a route, chamber or cavern). Runs after the surface is painted
 * (before the carvers, which the carving mask keeps off) and again after each chunk's features, over the chunk and
 * the 16 blocks round it: on the fixed seed a feature opened Mt. Moon's route at x -432, z -1230 after both earlier
 * stages had rock over it, and a neighbouring chunk's feature can dig into a chunk already decorated.
 */
public final class HoleCover {
    private HoleCover() {}

    private static final int[][] AROUND = {{6, 0}, {-6, 0}, {0, 6}, {0, -6}, {4, 4}, {4, -4}, {-4, 4}, {-4, -4}};

    interface Setter { void set(BlockPos p, BlockState s); }

    /** After the surface: the chunk only (neighbours outside it aren't read). */
    public static void cover(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        cover(chunk, (p, s) -> chunk.setBlockState(p, s, false), chunk.getMinBuildHeight(), chunk.getMaxBuildHeight(),
                m, c, x, z, x0, z0, x0 + 16, z0 + 16);
    }

    /** After the features: the chunk and the 16 blocks round it, read and written through the decoration region. */
    public static void coverAround(WorldGenLevel level, ChunkAccess chunk, CobbleRegionsState s) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        int rx0 = bx - 16, rz0 = bz - 16, rx1 = bx + 32, rz1 = bz + 32;   // the 3x3 chunks the region can write
        for (int x = rx0; x < rx1; x++) for (int z = rz0; z < rz1; z++) {
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            Column c = s.column(x, z);
            if (c == Column.NONE) continue;
            cover(level, (p, st) -> level.setBlock(p, st, 2), chunk.getMinBuildHeight(), chunk.getMaxBuildHeight(),
                    m, c, x, z, rx0, rz0, rx1, rz1);
        }
    }

    /**
     * Where the column's top solid block is under the cave's roof line: a narrow shaft (the ground round it 4+ higher)
     * is filled from the roof line (or just under that ground) up to the lowest ground round it; a wider breach gets a
     * 2-block lid level with the highest ground round it, where that leaves 4+ blocks of head room over the floor. Open
     * valleys whose ground stays low are left: a skylight now and then is fine, a stray hole isn't. Neighbours are read
     * only inside [nx0, nx1) x [nz0, nz1).
     */
    private static void cover(BlockGetter level, Setter out, int minY, int maxY, BlockPos.MutableBlockPos m, Column c,
                              int x, int z, int nx0, int nz0, int nx1, int nz1) {
        double top;
        if (c.hallStyle() != null) top = c.hallTop();
        else if (c.cavern() != null) top = c.cavernTop();
        else if (c.tunnel() != null && c.tunnel().isCave() && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel())
                && !c.tunnel().nearSurfaceEnd(c.tunnelS(), 48)) top = Math.floor(c.tunnelFloor()) + 14;
        else return;
        int y0 = (int) Math.ceil(top);
        int t = topSolid(level, minY, maxY, m, x, z);
        if (t >= y0) return;   // rock (or anything solid) over the roof line: covered
        int g = Integer.MAX_VALUE, gHi = Integer.MIN_VALUE; BlockState cap = null, capHi = null;
        for (int[] d : AROUND) {
            int nx = x + d[0], nz = z + d[1];
            if (nx < nx0 || nx >= nx1 || nz < nz0 || nz >= nz1) continue;
            int nt = topSolid(level, minY, maxY, m, nx, nz);
            if (nt < g) { g = nt; m.set(nx, nt, nz); cap = level.getBlockState(m); }
            if (nt > gHi) { gHi = nt; m.set(nx, nt, nz); capHi = level.getBlockState(m); }
        }
        if (cap == null) return;
        int from;
        if (g - t >= 4 && cap.getFluidState().isEmpty()) from = Math.max(t + 1, Math.min(y0, g - 3));
        else {
            if (capHi == null || gHi < t + 6 || !capHi.getFluidState().isEmpty()) return;
            g = gHi; cap = capHi; from = Math.max(t + 1, Math.min(y0, gHi - 1));
        }
        for (int y = from; y <= g; y++) {
            m.set(x, y, z);
            out.set(m, y == g ? cap : y >= g - 2 && cap.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
        }
    }

    /** The top block that is ground: solid, not leaves or logs (trees and plants are skipped). */
    private static int topSolid(BlockGetter level, int minY, int maxY, BlockPos.MutableBlockPos m, int x, int z) {
        for (int y = maxY - 1; y >= minY; y--) {
            m.set(x, y, z);
            BlockState b = level.getBlockState(m);
            if (b.isAir()) continue;
            if (!b.getFluidState().isEmpty()) return y;
            if (b.blocksMotion() && !b.is(BlockTags.LEAVES) && !b.is(BlockTags.LOGS)) return y;
        }
        return minY - 1;
    }
}
