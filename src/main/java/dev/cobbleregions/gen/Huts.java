package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Small stand-in houses for towns whose own houses are still to be built by hand (Fortree's platforms, Pacifidlog's rafts),
 * with a villager each. A house is 7 deep and 7, 9 or 11 wide, its door in a long side, a gabled roof a block wider all
 * round, a bed and a little furniture. Only air and plants are replaced.
 */
final class Huts {
    private Huts() {}

    record Style(Block wall, Block post, Block eave, Block ridge, Block door, Block bed, Block carpet) {}

    static final Style BAMBOO = new Style(Blocks.BAMBOO_PLANKS, Blocks.STRIPPED_BAMBOO_BLOCK, Blocks.BAMBOO_MOSAIC_STAIRS, Blocks.BAMBOO_MOSAIC_SLAB,
            Blocks.BAMBOO_DOOR, Blocks.YELLOW_BED, Blocks.LIME_CARPET);
    static final Style[] TREE = {
            new Style(Blocks.JUNGLE_PLANKS, Blocks.STRIPPED_JUNGLE_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.JUNGLE_DOOR, Blocks.GREEN_BED, Blocks.GREEN_CARPET),
            new Style(Blocks.OAK_PLANKS, Blocks.STRIPPED_JUNGLE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.OAK_DOOR, Blocks.BROWN_BED, Blocks.BROWN_CARPET),
            new Style(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_SLAB, Blocks.SPRUCE_DOOR, Blocks.RED_BED, Blocks.RED_CARPET),
            new Style(Blocks.STRIPPED_JUNGLE_WOOD, Blocks.JUNGLE_LOG, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.JUNGLE_DOOR, Blocks.LIME_BED, Blocks.LIME_CARPET)};

    /**
     * The house standing on the floor at y (its blocks start at y + 1), centred on cx, cz, its door facing f. hu: half its
     * width to the side walls (3 to 5). villager: also a villager inside, made in the chunk holding the house's middle.
     */
    static void house(WorldGenLevel level, ChunkPos cp, int cx, int cz, int y, Direction f, int hu, Style st, boolean villager) {
        if (cx + hu + 1 < cp.getMinBlockX() || cx - hu - 1 > cp.getMaxBlockX() || cz + hu + 1 < cp.getMinBlockZ() || cz - hu - 1 > cp.getMaxBlockZ()) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        Direction back = f.getOpposite(), r = f.getClockWise();
        BlockState wall = st.wall.defaultBlockState(), post = st.post.defaultBlockState();
        BlockState eave = st.eave.defaultBlockState(), ridge = st.ridge.defaultBlockState();
        for (int u = -hu - 1; u <= hu + 1; u++) for (int v = -4; v <= 4; v++) {
            int x = cx + r.getStepX() * u + f.getStepX() * v, z = cz + r.getStepZ() * u + f.getStepZ() * v;
            if (!in(cp, x, z)) continue;
            int a = Math.abs(u), b = Math.abs(v), roof = y + 7 - b;
            set(level, m, x, roof, z, b == 0 ? ridge : eave.setValue(StairBlock.FACING, v > 0 ? back : f));
            if (a == hu && b <= 3) for (int q = y + 4; q < roof; q++) set(level, m, x, q, z, wall);   // the gable
            if (a > hu || b > 3) continue;
            boolean side = a == hu, front = b == 3;
            for (int k = 1; k <= 3 && (side || front); k++) {
                BlockState s = wall;
                if (side && front) s = post;
                else if (v == 3 && u == 0 && k <= 2) s = st.door.defaultBlockState().setValue(DoorBlock.FACING, back)
                        .setValue(DoorBlock.HALF, k == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
                else if (k == 2 && (front && a == 2 || side && v == 0)) s = pane(front ? r : f);
                set(level, m, x, y + k, z, s);
            }
            if (side || front) continue;
            BlockState s = null;
            if (u == 1 - hu && v <= -1) s = st.bed.defaultBlockState().setValue(BedBlock.FACING, back).setValue(BedBlock.PART, v == -1 ? BedPart.FOOT : BedPart.HEAD);
            else if (u == hu - 1 && v == -2) s = Blocks.BARREL.defaultBlockState();
            else if (u == hu - 2 && v == -2 && hu > 3) s = Blocks.CRAFTING_TABLE.defaultBlockState();
            else if (a <= 1 && b <= 1) s = st.carpet.defaultBlockState();
            if (s != null) set(level, m, x, y + 1, z, s);
            if (u == hu - 1 && v == -2) set(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
        }
        if (villager && in(cp, cx, cz)) villager(level, cx + 0.5, y + 1, cz + 0.5);
    }

    static void villager(WorldGenLevel level, double x, double y, double z) {
        Villager v = EntityType.VILLAGER.create(level.getLevel());
        if (v == null) return;
        v.moveTo(x, y, z, level.getRandom().nextFloat() * 360, 0);
        v.finalizeSpawn(level, level.getCurrentDifficultyAt(v.blockPosition()), MobSpawnType.STRUCTURE, null);
        v.setPersistenceRequired();
        level.addFreshEntityWithPassengers(v);
    }

    /** A bamboo raft boat on the water at x, z, its top at y (the sea's top block). */
    static void boat(WorldGenLevel level, ChunkPos cp, int x, int y, int z, float yaw) {
        if (!in(cp, x, z)) return;
        Boat b = EntityType.BOAT.create(level.getLevel());
        if (b == null) return;
        b.setVariant(Boat.Type.BAMBOO);
        b.moveTo(x + 0.5, y + 0.9, z + 0.5, yaw, 0);
        level.addFreshEntity(b);
    }

    /** A glass pane in a wall running along d. */
    private static BlockState pane(Direction d) {
        boolean x = d.getAxis() == Direction.Axis.X;
        return Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, x).setValue(CrossCollisionBlock.WEST, x)
                .setValue(CrossCollisionBlock.NORTH, !x).setValue(CrossCollisionBlock.SOUTH, !x);
    }

    static boolean in(ChunkPos cp, int x, int z) { return x >> 4 == cp.x && z >> 4 == cp.z; }

    static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        BlockState old = level.getBlockState(m);
        if (old.isAir() || Ground.clutter(old)) level.setBlock(m, st, 2);
    }
}
