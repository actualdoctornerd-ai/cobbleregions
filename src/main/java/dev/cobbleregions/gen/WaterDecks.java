package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Raft decks under the buildings CobbleRegions sets on the sea in a floating town (Pacifidlog's Pokemon Center and mart),
 * in the floating village's style: a spruce plank deck reaching {@link #MARGIN} blocks past the walls, framed with
 * stripped spruce logs, floating on log pontoons, with a lantern post at each corner. Only water, air and plants are
 * replaced, so the building itself is never touched.
 */
public final class WaterDecks {
    private WaterDecks() {}

    private static final int MARGIN = 3;

    public static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int[] d : s.decks()) {
            int minX = d[0] - MARGIN, minZ = d[1] - MARGIN, maxX = d[2] + MARGIN, maxZ = d[3] + MARGIN, y = d[4];
            if (maxX < x0 || minX > x1 || maxZ < z0 || minZ > z1) continue;
            for (int x = Math.max(minX, x0); x <= Math.min(maxX, x1); x++) for (int z = Math.max(minZ, z0); z <= Math.min(maxZ, z1); z++) {
                boolean edgeX = x == minX || x == maxX, edgeZ = z == minZ || z == maxZ;
                BlockState deck;
                if (edgeX && edgeZ) deck = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
                else if (edgeX) deck = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
                else if (edgeZ) deck = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
                else deck = Blocks.SPRUCE_PLANKS.defaultBlockState();
                set(level, m, x, y, z, deck);
                // Pontoons: log posts down into the water at the corners and every 5 blocks along the frame.
                boolean post = (edgeX && edgeZ) || ((edgeX || edgeZ) && Math.floorMod(edgeX ? z - minZ : x - minX, 5) == 0);
                if (post) for (int k = 1; k <= 3; k++) set(level, m, x, y - k, z, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                if (edgeX && edgeZ) {
                    set(level, m, x, y + 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                    set(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
                }
            }
        }
    }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        BlockState old = level.getBlockState(m);
        if (old.isAir() || !old.getFluidState().isEmpty() && old.canBeReplaced() || Ground.clutter(old)) level.setBlock(m, st, 2);
    }
}
