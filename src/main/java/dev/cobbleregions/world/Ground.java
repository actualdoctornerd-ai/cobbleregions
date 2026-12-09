package dev.cobbleregions.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import java.util.function.Predicate;

/** Shared ground facts: what counts as natural ground, solid ground or plants, and the ground under a footprint. */
public final class Ground {
    private Ground() {}

    /** Natural ground (dirt, sand, stone, ...): data/cobbleregions/tags/block/natural_ground.json. */
    public static final TagKey<Block> NATURAL = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("cobbleregions", "natural_ground"));

    /**
     * First free block over the ground under a footprint: the median of its centre, corners and edge midpoints (the centre
     * alone set a structure on a slope by one spot: one side floated, the other was buried).
     */
    public static int footprint(BoundingBox b, ChunkGenerator gen, RandomState rs, LevelHeightAccessor chunk) {
        int mx = (b.minX() + b.maxX()) / 2, mz = (b.minZ() + b.maxZ()) / 2;
        int[][] pts = {{mx, mz}, {b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()},
                {mx, b.minZ()}, {mx, b.maxZ()}, {b.minX(), mz}, {b.maxX(), mz}};
        int[] hs = new int[pts.length];
        for (int i = 0; i < pts.length; i++) hs[i] = gen.getBaseHeight(pts[i][0], pts[i][1], Heightmap.Types.OCEAN_FLOOR_WG, chunk, rs);
        java.util.Arrays.sort(hs);
        return hs[hs.length / 2];
    }

    /** Solid ground a structure stands on: blocks movement and is not leaves or logs. */
    public static boolean solid(BlockState st) {
        return st.blocksMotion() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS);
    }

    /** Trees and plants, never terrain: logs, leaves and {@link #clutter}. */
    public static boolean vegetation(BlockState st) {
        return st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || clutter(st);
    }

    /** Things that shouldn't stand on a road: plants, leaves, thin snow, mushrooms, cacti. */
    public static boolean clutter(BlockState st) {
        if (st.isAir() || !st.getFluidState().isEmpty()) return false;
        if (st.is(Blocks.SNOW)) return st.getValue(SnowLayerBlock.LAYERS) < 4;
        return st.is(BlockTags.LEAVES) || st.canBeReplaced() || st.is(BlockTags.FLOWERS) || st.is(BlockTags.SAPLINGS)
                || st.is(Blocks.CACTUS) || st.is(Blocks.SUGAR_CANE) || st.is(Blocks.BAMBOO) || st.is(Blocks.SWEET_BERRY_BUSH)
                || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK) || st.is(Blocks.MUSHROOM_STEM)
                || st.is(Blocks.MOSS_CARPET) || st.is(Blocks.PINK_PETALS) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)
                || st.getBlock() instanceof BushBlock || modPlant(st);
    }

    private static final java.util.Map<Block, Boolean> MOD_PLANTS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Cobblemon berry trees, apricorns, mints and other mods' plants (by block id): clutter on a road like any plant. */
    private static boolean modPlant(BlockState st) {
        return MOD_PLANTS.computeIfAbsent(st.getBlock(), b -> {
            var id = BuiltInRegistries.BLOCK.getKey(b);
            if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("waystones")) return false;
            String n = id.getPath();
            return n.endsWith("_berry") || n.endsWith("_berries") || n.contains("berry_bush") || n.contains("apricorn") || n.endsWith("_mint")
                    || n.contains("flower") || n.contains("mushroom") && !n.contains("block") || n.endsWith("_sapling") || n.contains("revival_herb")
                    || n.contains("medicinal_leek") || n.contains("big_root") || n.contains("energy_root") || n.contains("vivichoke") || n.contains("pep_up");
        });
    }

    /** The top block that isn't air at or below from, scanning the chunk itself (the WG heightmaps may not be primed). */
    public static int topBlock(BlockGetter chunk, BlockPos.MutableBlockPos m, int x, int z, int from) {
        int y = scanDown(chunk, m, x, z, from, chunk.getMinBuildHeight(), Skip.AIR);
        return y == NONE ? chunk.getMinBuildHeight() - 1 : y;
    }

    /** {@link #scanDown} found no block it keeps. */
    public static final int NONE = Integer.MIN_VALUE;

    /**
     * The one top-ground scan: walks a column down from top to bottom (both inclusive) and returns the first y whose block
     * skip doesn't skip, or {@link #NONE}. m is left at the last block read. What to skip depends on what the caller
     * builds on, so each caller names one of the {@link Skip} presets; the window (top, bottom) and what to do on NONE
     * stay with the caller.
     */
    public static int scanDown(BlockGetter level, BlockPos.MutableBlockPos m, int x, int z, int top, int bottom, Predicate<BlockState> skip) {
        for (int y = top; y >= bottom; y--) {
            m.set(x, y, z);
            if (!skip.test(level.getBlockState(m))) return y;
        }
        return NONE;
    }

    /**
     * What a {@link #scanDown} skips. They differ on purpose (K-12): each caller looks for a different "ground", and
     * merging them would move blocks in the world. The scan itself is shared; only these differ.
     */
    public static final class Skip {
        private Skip() {}

        /**
         * Air only: the top block of any kind (water, plants, leaves count). Surface, road and cave paint
         * ({@link #topBlock}) run on the raw chunk before decoration, where what sits on top is what they paint over.
         */
        public static final Predicate<BlockState> AIR = BlockState::isAir;

        /**
         * Water, plants and leaves (anything replaceable or {@link Ground#clutter}): the solid ground or seabed a pier stands
         * on and its land walk is laid on (PortDecorator). Water is skipped because the pier's posts go down to the seabed.
         */
        public static final Predicate<BlockState> WATER_AND_PLANTS = st -> st.isAir() || !st.getFluidState().isEmpty()
                || st.canBeReplaced() || st.is(BlockTags.LEAVES) || clutter(st);

        /**
         * Plants and road dressing (RoadDecorator.ground): {@link Ground#clutter}, the half steps roads use (slabs, snow of 4+
         * layers) and the logs, posts, signs, lanterns and fires put beside roads, so the road's own surface is found under
         * them. Water is kept: a flooded road reads as its water level.
         */
        public static final Predicate<BlockState> ROAD_DRESSING = st -> st.isAir() || clutter(st) || roadStep(st) || roadDecor(st);

        /**
         * What stands on the ground (TownGround): air, replaceable plants and snow layers, leaves and logs (a tree a
         * neighbouring chunk spilled over), never water, so a village street lies on the ground under them but on a pond's
         * surface, not its bed.
         */
        public static final Predicate<BlockState> STANDING = st -> st.getFluidState().isEmpty()
                && (st.isAir() || st.canBeReplaced() || st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS));

        /**
         * Anything a player falls through, and leaves (Grounding.hollow, the pier audit): the audits measure what a player
         * would stand on, so logs and built blocks count, unlike {@link #NOT_SOLID}.
         */
        public static final Predicate<BlockState> HOLLOW = st -> !st.blocksMotion() || st.is(BlockTags.LEAVES);

        /** Anything not {@link Ground#solid} (Grounding's door step): ground a door opens onto, logs and leaves aren't. */
        public static final Predicate<BlockState> NOT_SOLID = st -> !solid(st);

        /**
         * Anything not natural terrain (Grounding.natural): dirt, sand, stone, gravel, snow blocks and clay are kept, so
         * a neighbouring building, wall or street doesn't count as the ground round a structure.
         */
        public static final Predicate<BlockState> NOT_TERRAIN = st -> !(st.is(BlockTags.DIRT) || st.is(BlockTags.SAND)
                || st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(Blocks.GRAVEL) || st.is(Blocks.SNOW_BLOCK) || st.is(Blocks.CLAY));

        /** Logs and the posts, signs, lanterns and fires CobbleRegions puts beside roads: never "ground". */
        private static boolean roadDecor(BlockState st) {
            return st.is(BlockTags.LOGS) || st.is(BlockTags.FENCES) || st.is(BlockTags.WALLS) || st.is(BlockTags.STANDING_SIGNS)
                    || st.is(Blocks.LANTERN) || st.is(Blocks.CAMPFIRE);
        }

        /** Half steps CobbleRegions places on roads. */
        private static boolean roadStep(BlockState st) {
            return st.is(BlockTags.SLABS) || (st.is(Blocks.SNOW) && st.getValue(SnowLayerBlock.LAYERS) >= 4);
        }
    }
}
