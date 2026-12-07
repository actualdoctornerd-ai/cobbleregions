package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Road bridges: where a route meets a ravine, gorge, river or deep dip, it keeps its grade and crosses on a deck
 * (see {@link Places} for the spans). The deck is the full road width, wood (spruce planks on spruce log piers) or
 * stone (stone bricks on stone brick piers), with piers down to the ground every {@link #PIER_SPACING} blocks on both
 * sides and a cross beam under the deck between them. Rails and lanterns are added later by {@link RoadDecorator}.
 */
public final class Bridges {
    private Bridges() {}

    public static final int WOOD = 1, STONE = 2;
    static final double PIER_SPACING = 8;
    private static final int MAX_PIER = 96;

    /** Blocks a CobbleRegions bridge deck is made of. */
    public static boolean isDeck(BlockState st) {
        return st.is(Blocks.SPRUCE_PLANKS) || st.is(Blocks.STONE_BRICKS) || st.is(Blocks.MOSSY_STONE_BRICKS) || st.is(Blocks.CRACKED_STONE_BRICKS);
    }

    public static BlockState deckBlock(int style, long h) {
        if (style != STONE) return Blocks.SPRUCE_PLANKS.defaultBlockState();
        int v = (int) Long.remainderUnsigned(h >>> 37, 12);
        return v == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : v == 1 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
    }

    private static BlockState pier(int style) {
        return style == STONE ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    }

    private static BlockState beam(int style) {
        return style == STONE ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
    }

    /** Surface stage, one column of a bridge deck (c.onBridge(), on the road). Chunk-local, so every chunk agrees. */
    public static void paint(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
        int y = (int) c.deck();
        if (y <= chunk.getMinBuildHeight() || y >= chunk.getMaxBuildHeight() - 6) return;
        int style = c.bridge();
        m.set(x, y, z);
        chunk.setBlockState(m, deckBlock(style, h), false);
        for (int k = 1; k <= 4; k++) {
            m.set(x, y + k, z);
            BlockState st = chunk.getBlockState(m);
            if (!st.isAir() && st.getFluidState().isEmpty()) chunk.setBlockState(m, Blocks.AIR.defaultBlockState(), false);
        }
        // Piers and cross beams every PIER_SPACING blocks along the road.
        double along = c.roadS() - Math.floor(c.roadS() / PIER_SPACING) * PIER_SPACING;
        if (along >= 1.2) return;
        if (open(chunk, m, x, y - 1, z)) { m.set(x, y - 1, z); chunk.setBlockState(m, beam(style), false); }
        if (c.deckEdge() > 0 || c.deckEdge() <= -1.5) return; // piers just inside each rail
        int bottom = y - 2;
        while (bottom > y - MAX_PIER && bottom > chunk.getMinBuildHeight() && open(chunk, m, x, bottom, z)) bottom--;
        if (bottom >= y - 2) return; // ground right under the deck: no pier needed
        if (bottom <= y - MAX_PIER || bottom <= chunk.getMinBuildHeight()) return; // bottomless: leave it
        for (int yy = bottom + 1; yy <= y - 2; yy++) { m.set(x, yy, z); chunk.setBlockState(m, pier(style), false); }
    }

    /** Air, water or something soft (plants, snow) a pier can replace. */
    private static boolean open(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int y, int z) {
        m.set(x, y, z);
        BlockState st = chunk.getBlockState(m);
        return st.isAir() || !st.getFluidState().isEmpty() || st.canBeReplaced();
    }
}
