package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A floating town's ground (Pacifidlog): bamboo plank rafts level with the sea, framed with stripped bamboo and floating
 * on bamboo posts, joined by walkways. The middle one carries the Pokemon Center; the others are house lots, left empty
 * for houses built by hand. Only water, air and plants are replaced, so a building on a raft is never touched.
 */
public final class WaterDecks {
    private WaterDecks() {}

    private static final int MARGIN = 3;

    /** The rafts round the town's centre: {x, z, half-width along x, along z}. The first is the Center's. */
    private static final int[][] RAFTS = {{0, 0, 17, 17},
            {-50, -50, 10, 8}, {0, -48, 12, 9}, {50, -46, 9, 11}, {-50, 0, 9, 12}, {52, 2, 12, 9}, {-46, 50, 11, 9}, {2, 50, 9, 10}, {48, 48, 10, 10}};
    /** The walkways between them: {from x, from z, to x, to z} along their middle line. */
    private static final int[][] WALKS = {{0, -39, 0, -17}, {2, 17, 2, 40}, {-41, 0, -17, 0}, {17, 2, 40, 2},
            {-40, -48, -12, -48}, {12, -47, 41, -47}, {-35, 50, -7, 50}, {11, 49, 38, 49}, {-50, -42, -50, -12}, {50, 11, 50, 38}};
    private static final int EXTENT = 70;

    public static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Places p : s.places) for (Town t : p.towns) {
            if (!t.onWater || Math.abs(t.cx - cp.getMiddleBlockX()) > EXTENT || Math.abs(t.cz - cp.getMiddleBlockZ()) > EXTENT) continue;
            int cx = (int) t.cx, cz = (int) t.cz, y = level.getSeaLevel() - 1;   // the sea's top block
            for (int[] r : RAFTS) raft(level, m, cp, cx + r[0] - r[2], cz + r[1] - r[3], cx + r[0] + r[2], cz + r[1] + r[3], y);
            for (int[] w : WALKS) {
                boolean alongX = w[1] == w[3];
                walk(level, m, cp, cx + w[0] - (alongX ? 0 : 1), cz + w[1] - (alongX ? 1 : 0), cx + w[2] + (alongX ? 0 : 1), cz + w[3] + (alongX ? 1 : 0), y, alongX);
            }
        }
        for (int[] d : s.decks()) raft(level, m, cp, d[0] - MARGIN, d[1] - MARGIN, d[2] + MARGIN, d[3] + MARGIN, d[4]);
    }

    private static BlockState log(Direction.Axis a) { return Blocks.STRIPPED_BAMBOO_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }

    private static final BlockState POST = Blocks.BAMBOO_BLOCK.defaultBlockState();

    private static void raft(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, int minX, int minZ, int maxX, int maxZ, int y) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        for (int x = Math.max(minX, x0); x <= Math.min(maxX, x1); x++) for (int z = Math.max(minZ, z0); z <= Math.min(maxZ, z1); z++) {
            boolean edgeX = x == minX || x == maxX, edgeZ = z == minZ || z == maxZ, corner = edgeX && edgeZ;
            int in = Math.min(Math.min(x - minX, maxX - x), Math.min(z - minZ, maxZ - z));
            set(level, m, x, y, z, corner ? POST : edgeX ? log(Direction.Axis.Z) : edgeZ ? log(Direction.Axis.X)
                    : (in == 1 ? Blocks.BAMBOO_MOSAIC : Blocks.BAMBOO_PLANKS).defaultBlockState());
            // floats: posts down into the water at the corners and every 5 blocks along the frame
            if (corner || in == 0 && Math.floorMod(edgeX ? z - minZ : x - minX, 5) == 0)
                for (int k = 1; k <= 3; k++) set(level, m, x, y - k, z, POST);
            if (corner) {
                set(level, m, x, y + 1, z, Blocks.BAMBOO_FENCE.defaultBlockState());
                set(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    /** A walkway three wide: planks between two bamboo beams, on a pair of posts every 6 blocks. */
    private static void walk(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, int minX, int minZ, int maxX, int maxZ, int y, boolean alongX) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        for (int x = Math.max(minX, x0); x <= Math.min(maxX, x1); x++) for (int z = Math.max(minZ, z0); z <= Math.min(maxZ, z1); z++) {
            boolean side = alongX ? z == minZ || z == maxZ : x == minX || x == maxX;
            m.set(x, y, z);
            if (!open(level.getBlockState(m))) continue;   // the raft it runs onto
            level.setBlock(m, side ? log(alongX ? Direction.Axis.X : Direction.Axis.Z) : Blocks.BAMBOO_PLANKS.defaultBlockState(), 2);
            if (side && Math.floorMod(alongX ? x - minX : z - minZ, 6) == 3) for (int k = 1; k <= 3; k++) set(level, m, x, y - k, z, POST);
        }
    }

    private static boolean open(BlockState st) {
        return st.isAir() || !st.getFluidState().isEmpty() && st.canBeReplaced() || Ground.clutter(st)
                || st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT);
    }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        if (open(level.getBlockState(m))) level.setBlock(m, st, 2);
    }
}
