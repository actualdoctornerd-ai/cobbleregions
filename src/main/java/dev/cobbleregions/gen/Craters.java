package dev.cobbleregions.gen;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Crater;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;

/** Lights a {@link Crater}'s underwater passage: sea lanterns in its floor, from the pool to the open sea. */
final class Craters {
    private Craters() {}

    private static final int EVERY = 10, SIDE = 3;

    static void place(WorldGenLevel level, ChunkPos cp, java.util.List<Crater> craters) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Crater c : craters) for (int z = c.boreFrom(); z <= c.boreTo(); z += EVERY) for (int side = -SIDE; side <= SIDE; side += 2 * SIDE) {
            int x = (int) Math.floor(c.px()) + side;
            if (x < cp.getMinBlockX() || x > cp.getMaxBlockX() || z < cp.getMinBlockZ() || z > cp.getMaxBlockZ()) continue;
            int y = c.boreFloor() + 4;
            while (y > c.boreFloor() - 8 && !level.getBlockState(m.set(x, y, z)).getFluidState().isEmpty()) y--;
            if (y > c.boreFloor() - 8) level.setBlock(m.set(x, y, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        }
    }
}
