package dev.cobbleregions.gen;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Waterfall;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pours a {@link Waterfall}: the stream's bed and water, a clean cliff face behind it, and the falling water down to the
 * sea. The water is laid as it would flow (sources in the stream, flowing water over the edge, falling water below), so
 * nothing changes when a player comes near and it starts to tick.
 */
final class Waterfalls {
    private Waterfalls() {}

    /** How far out from the edge the cliff is cleared, and how far back it is filled solid, so the water falls free. */
    private static final int CLEAR = 7, FILL = 8;

    static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (Places pl : s.places) for (Waterfall w : pl.waterfalls) {
            if (cp.getMaxBlockX() < w.x() - Waterfall.POOL - 2 || cp.getMinBlockX() > w.x() + Waterfall.POOL + 2
                    || cp.getMaxBlockZ() < w.z() - Waterfall.RUN - Waterfall.POOL - 2 || cp.getMinBlockZ() > w.z() + CLEAR) continue;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
                for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) column(level, m, w, x, z);
        }
    }

    private static void column(WorldGenLevel level, BlockPos.MutableBlockPos m, Waterfall w, int x, int z) {
        int sea = level.getSeaLevel() - 1, top = w.water(), off = Math.abs(x - w.x()), out = z - w.z();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        if (out <= 0) {
            boolean face = out > -FILL && off <= Waterfall.HALF + 2;
            if (w.stream(x, z)) {
                int bed = top - Waterfall.DEEP;
                for (int y = top + 8; y > top; y--) set(level, m, x, y, z, air);
                for (int y = top; y > bed; y--) set(level, m, x, y, z, water);
                set(level, m, x, bed, z, ((x * 31 + z * 17) & 7) < 3 ? Blocks.GRAVEL.defaultBlockState() : Blocks.STONE.defaultBlockState());
            } else if (nextToStream(w, x, z)) {
                // the bank: never lower than the water
                for (int y = top; y > top - Waterfall.DEEP; y--) if (open(level, m, x, y, z)) set(level, m, x, y, z, Blocks.STONE.defaultBlockState());
            }
            if (face) for (int y = top - Waterfall.DEEP - 1; y >= sea - 12; y--)
                if (open(level, m, x, y, z)) set(level, m, x, y, z, rock(x, y, z));
            return;
        }
        if (out > CLEAR || off > Waterfall.HALF + 2) return;
        for (int y = top + 8; y > sea - 6; y--) {
            m.set(x, y, z);
            if (!level.getBlockState(m).is(Blocks.BEDROCK)) set(level, m, x, y, z, y > sea ? air : water);
        }
        // over the edge: the first blocks beyond the stream's end, and what spills past its two corners
        if (out == 1 && off <= Waterfall.HALF) {
            set(level, m, x, top, z, water.setValue(LiquidBlock.LEVEL, 1));
            for (int y = top - 1; y > sea; y--) set(level, m, x, y, z, water.setValue(LiquidBlock.LEVEL, 8));
        }
    }

    private static boolean nextToStream(Waterfall w, int x, int z) {
        return w.stream(x + 1, z) || w.stream(x - 1, z) || w.stream(x, z + 1) || w.stream(x, z - 1);
    }

    private static boolean open(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z) {
        BlockState b = level.getBlockState(m.set(x, y, z));
        return b.isAir() || !b.getFluidState().isEmpty() || b.canBeReplaced();
    }

    private static BlockState rock(int x, int y, int z) {
        return ((x * 73 + y * 37 + z * 11) & 15) < 4 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        level.setBlock(m.set(x, y, z), st, 2);
    }
}
