package dev.cobbleregions.gen;

import dev.cobbleregions.world.Cavern;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * C-28: a small ruin on each small island of a round cave's lake (Dragon's Den), in the mud brick of the dais on its
 * middle island: a broken ring of pillars, a gateway or a fire bowl, by turns. Each block is placed by the chunk it is in.
 */
final class IsleRuins {
    private IsleRuins() {}

    static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (Places pl : s.places) for (Cavern cv : pl.caverns) {
            if (cv.round <= 0 || cv.structure.isEmpty()) continue;
            if (Math.hypot(cp.getMiddleBlockX() - cv.cx, cp.getMiddleBlockZ() - cv.cz) > cv.round + 16) continue;
            for (int i = 0; i < Places.roundIsles(); i++) {
                double[] q = Places.roundIsle(cv, i);
                int x = (int) Math.floor(q[0]), z = (int) Math.floor(q[1]);
                if (Math.hypot(q[0] - cv.cx, q[1] - cv.cz) < cv.island + q[2] + 6) continue;   // run into the middle island
                if (!Double.isNaN(cv.inX) && Math.hypot(q[0] - cv.inX, q[1] - cv.inZ) < 28) continue;   // ...or the shore
                RandomSource r = RandomSource.create(cv.name.hashCode() * 31L + i);
                new Ruin(s, level, cp, (int) Math.floor(pl.cavernFloor(cv)), x, z, q[2], r).build(i % 3);
            }
        }
    }

    private record Ruin(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp, int floor, int x, int z, double radius, RandomSource r) {
        void build(int kind) {
            int reach = radius >= 7 ? 4 : 3;
            for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {   // worn paving
                float worn = r.nextFloat();
                if (Math.hypot(dx, dz) <= reach - 0.4 && worn < 0.6) set(dx, -1, dz, (worn < 0.2 ? Blocks.PACKED_MUD : Blocks.MUD_BRICKS).defaultBlockState());
            }
            boolean turned = r.nextBoolean();
            switch (kind) {
                case 0 -> {   // a broken ring of pillars
                    int d = reach - 1;
                    for (int[] c : new int[][]{{d, d}, {d, -d}, {-d, d}, {-d, -d}}) pillar(c[0], c[1], 1 + r.nextInt(4));
                    bowl(0, 0);
                }
                case 1 -> {   // a gateway, half its lintel gone
                    int w = reach - 1, h = 4;
                    for (int side : new int[]{-1, 1}) pillar(turned ? side * w : 0, turned ? 0 : side * w, side < 0 ? h : h - 1 - r.nextInt(2));
                    for (int k = -w + 1; k <= 0; k++) set(turned ? k : 0, h - 1, turned ? 0 : k, Blocks.MUD_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                    set(turned ? w - 1 : 1, 0, turned ? 1 : w - 1, Blocks.MUD_BRICK_SLAB.defaultBlockState());
                }
                default -> {   // a fallen column beside its stump
                    pillar(-reach + 1, 0, 2);
                    BlockState lying = Blocks.MUD_BRICKS.defaultBlockState();
                    for (int k = -reach + 3; k < reach; k++) if (k != 1) set(k, 0, turned ? 1 : -1, lying);
                    bowl(0, turned ? -2 : 2);
                }
            }
        }

        private void pillar(int dx, int dz, int h) {
            for (int y = 0; y < h; y++) set(dx, y, dz, Blocks.MUD_BRICKS.defaultBlockState());
            set(dx, h, dz, Blocks.MUD_BRICK_WALL.defaultBlockState());
        }

        /** A fire bowl on a block. */
        private void bowl(int dx, int dz) {
            set(dx, 0, dz, Blocks.MUD_BRICKS.defaultBlockState());
            for (Direction d : Direction.Plane.HORIZONTAL) if (r.nextInt(3) == 0)
                set(dx + d.getStepX(), 0, dz + d.getStepZ(), Blocks.MUD_BRICK_SLAB.defaultBlockState());
            set(dx, 1, dz, Blocks.CAMPFIRE.defaultBlockState());
        }

        /** Only on the island's dry ground, and only this chunk's blocks. y: 0 on the ground, -1 the ground itself. */
        private void set(int dx, int y, int dz, BlockState b) {
            BlockPos at = new BlockPos(x + dx, floor + y, z + dz);
            if (at.getX() >> 4 != cp.x || at.getZ() >> 4 != cp.z) return;
            if ((int) Math.floor(s.column(at.getX(), at.getZ()).cavernFloor()) != floor) return;
            if (y >= 0 && !level.getBlockState(at).isAir()) return;
            level.setBlock(at, b, 2);
        }
    }
}
