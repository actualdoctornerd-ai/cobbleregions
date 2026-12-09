package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.ScanWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * K-12: the top-ground scans in gen/ on the shared Ground.scanDown give what their old loops gave, over random columns of
 * the blocks they skip or keep (old copies kept here as the reference).
 */
class GroundScanCallersTest {
    static final int COLUMNS = 20000;

    @BeforeAll
    static void boot() { ScanWorld.init(); }

    // ------------------------------------------------------------------ reference copies (before K-12)

    static int oldRoadGround(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, double hint) {
        int max = level.getMaxBuildHeight() - 1, min = level.getMinBuildHeight();
        int from = Math.max((int) hint + 30, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 1);
        for (int y = Math.min(max, from); y > min; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || Ground.clutter(st) || isStep(st) || isDecor(st)) continue;
            return y;
        }
        return RoadDecorator.NONE;
    }

    private static boolean isDecor(BlockState st) {
        return st.is(BlockTags.LOGS) || st.is(BlockTags.FENCES) || st.is(BlockTags.WALLS) || st.is(BlockTags.STANDING_SIGNS)
                || st.is(Blocks.LANTERN) || st.is(Blocks.CAMPFIRE);
    }

    private static boolean isStep(BlockState st) {
        return st.is(BlockTags.SLABS) || (st.is(Blocks.SNOW) && st.getValue(SnowLayerBlock.LAYERS) >= 4);
    }

    static int oldPortGroundTop(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int from) {
        int min = level.getMinBuildHeight();
        for (int y = Math.min(from, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)); y > min; y--) {
            m.set(x, y, z);
            if (!oldSoft(level.getBlockState(m))) return y;
        }
        return min;
    }

    static boolean oldSoft(BlockState st) {
        return st.isAir() || !st.getFluidState().isEmpty() || st.canBeReplaced() || st.is(BlockTags.LEAVES) || Ground.clutter(st);
    }

    /** PortDecorator.ground's inline pier-foot loop. */
    static int oldLandFoot(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int deckY) {
        int g = Integer.MIN_VALUE;
        for (int y = deckY + 6; y > deckY - 12; y--) { m.set(x, y, z); BlockState st = level.getBlockState(m); if (st.blocksMotion() && !st.is(BlockTags.LEAVES)) { g = y; break; } }
        return g;
    }

    /** TownGround.streetHeight's scan off the plate. */
    static int oldStreet(LevelReader level, int x, int z, int h) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, h - 1, z);
        for (int k = 0; k < 16 && m.getY() > level.getMinBuildHeight(); k++, m.move(0, -1, 0))
            if (!standsOnGround(level.getBlockState(m))) return m.getY() + 1;
        return h;
    }

    private static boolean standsOnGround(BlockState b) {
        if (!b.getFluidState().isEmpty()) return false;
        return b.isAir() || b.canBeReplaced() || b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS);
    }

    // ------------------------------------------------------------------ checks

    private static int y(Random r) { return ScanWorld.MIN - 6 + r.nextInt(ScanWorld.HEIGHT + 12); }

    private static WorldGenLevel level(Random r, BlockState[] c) {
        // half with the true WORLD_SURFACE_WG, half with a stale one (it can be, in a chunk being decorated)
        return ScanWorld.level(c, r.nextBoolean() ? ScanWorld.surface(c) : ScanWorld.MIN - 2 + r.nextInt(ScanWorld.HEIGHT + 4));
    }

    @Test
    void roadGroundUnchanged() {
        List<BlockState> pal = ScanWorld.palette();
        Random r = new Random(0x12A1);
        for (int i = 0; i < COLUMNS; i++) {
            BlockState[] c = ScanWorld.column(r, pal);
            WorldGenLevel level = level(r, c);
            double hint = y(r) - 30 + r.nextDouble() * 2 - 1;
            BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos(), b = new BlockPos.MutableBlockPos();
            assertEquals(oldRoadGround(level, a, 1, 2, hint), RoadDecorator.ground(level, b, 1, 2, hint), "column " + i + " hint " + hint);
            assertEquals(a, b, "m after the scan, column " + i);
        }
    }

    @Test
    void portGroundTopUnchanged() {
        List<BlockState> pal = ScanWorld.palette();
        Random r = new Random(0x12A2);
        for (int i = 0; i < COLUMNS; i++) {
            BlockState[] c = ScanWorld.column(r, pal);
            WorldGenLevel level = level(r, c);
            int from = y(r);
            BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos(), b = new BlockPos.MutableBlockPos();
            assertEquals(oldPortGroundTop(level, a, 1, 2, from), PortDecorator.groundTop(level, b, 1, 2, from), "column " + i + " from " + from);
            assertEquals(a, b, "m after the scan, column " + i);
        }
    }

    @Test
    void portSoftAndLandFootUnchanged() {
        List<BlockState> pal = ScanWorld.palette();
        for (BlockState st : pal) assertEquals(oldSoft(st), Ground.Skip.WATER_AND_PLANTS.test(st), st.toString());
        Random r = new Random(0x12A3);
        for (int i = 0; i < COLUMNS; i++) {
            BlockState[] c = ScanWorld.column(r, pal);
            WorldGenLevel level = level(r, c);
            int deck = y(r);
            BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos(), b = new BlockPos.MutableBlockPos();
            assertEquals(oldLandFoot(level, a, 1, 2, deck), PortDecorator.landFoot(level, b, 1, 2, deck), "column " + i + " deck " + deck);
            assertEquals(a, b, "m after the scan, column " + i);
        }
    }

    /** m is local to TownGround (the old loop left it one further down when it ran out), so only the result is compared. */
    @Test
    void townStreetUnchanged() {
        List<BlockState> pal = ScanWorld.palette();
        Random r = new Random(0x12A4);
        for (int i = 0; i < COLUMNS; i++) {
            BlockState[] c = ScanWorld.column(r, pal);
            WorldGenLevel level = level(r, c);
            int h = r.nextBoolean() ? ScanWorld.surface(c) : y(r);
            assertEquals(oldStreet(level, 1, 2, h), TownGround.underStanding(level, new BlockPos.MutableBlockPos(), 1, 2, h), "column " + i + " h " + h);
        }
    }
}
