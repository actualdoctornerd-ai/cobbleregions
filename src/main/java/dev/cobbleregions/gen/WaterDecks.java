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
 * on the water, joined by walkways. The middle one carries the Pokemon Center; the others are house lots, left empty
 * for houses built by hand. Only water, air and plants are replaced, so a building on a raft is never touched.
 */
public final class WaterDecks {
    private WaterDecks() {}

    private static final int MARGIN = 2;

    /** The rafts round the town's centre: {x, z, half-width along x, along z}. The first is the Center's. */
    private static final int[][] RAFTS = {{0, 0, 13, 13},
            {-38, -38, 8, 6}, {0, -37, 9, 7}, {38, -35, 7, 8}, {-38, 0, 7, 9}, {40, 2, 9, 7}, {-35, 38, 8, 7}, {2, 38, 7, 8}, {37, 37, 8, 8}};
    /** The walkways between them: {from x, from z, to x, to z} along their middle line. */
    private static final int[][] WALKS = {{0, -30, 0, -13}, {2, 13, 2, 30}, {-31, 0, -13, 0}, {13, 2, 31, 2},
            {-30, -37, -9, -37}, {9, -36, 31, -36}, {-27, 38, -5, 38}, {9, 37, 29, 37}, {-38, -32, -38, -9}, {40, 9, 40, 29}};
    private static final int EXTENT = 60;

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
            if (corner) {
                set(level, m, x, y + 1, z, Blocks.BAMBOO_FENCE.defaultBlockState());
                set(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    /** A walkway three wide: planks between two bamboo beams, afloat like the rafts (T-34: no posts under either). */
    private static void walk(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, int minX, int minZ, int maxX, int maxZ, int y, boolean alongX) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        for (int x = Math.max(minX, x0); x <= Math.min(maxX, x1); x++) for (int z = Math.max(minZ, z0); z <= Math.min(maxZ, z1); z++) {
            boolean side = alongX ? z == minZ || z == maxZ : x == minX || x == maxX;
            m.set(x, y, z);
            if (!open(level.getBlockState(m))) continue;   // the raft it runs onto
            level.setBlock(m, side ? log(alongX ? Direction.Axis.X : Direction.Axis.Z) : Blocks.BAMBOO_PLANKS.defaultBlockState(), 2);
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
