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
    public static int topBlock(net.minecraft.world.level.chunk.ChunkAccess chunk, net.minecraft.core.BlockPos.MutableBlockPos m, int x, int z, int from) {
        for (int y = from; y >= chunk.getMinBuildHeight(); y--) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) return y;
        }
        return chunk.getMinBuildHeight() - 1;
    }
}
