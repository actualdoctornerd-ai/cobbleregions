package dev.cobbleregions.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Shared ground facts: what counts as natural ground, and the ground under a footprint. */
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
}
