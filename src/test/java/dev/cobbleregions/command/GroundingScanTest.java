package dev.cobbleregions.command;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.ScanWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** K-12: Grounding's ground scans on the shared Ground.scanDown give what their old loops gave (old copies kept here). */
class GroundingScanTest {
    static final int COLUMNS = 20000;

    @BeforeAll
    static void boot() { ScanWorld.init(); }

    static boolean oldHollow(BlockState st) { return !st.blocksMotion() || st.is(BlockTags.LEAVES); }

    static int oldDoorStep(BlockGetter level, BlockPos.MutableBlockPos m, int x, int z, int y) {
        m.set(x, y, z);
        if (Ground.solid(level.getBlockState(m))) {
            int k = 0;
            while (k < 4) { m.set(x, y + k + 1, z); if (!Ground.solid(level.getBlockState(m))) break; k++; }
            return k + 1;
        }
        for (int yy = y - 1; yy >= y - 16; yy--) {
            m.set(x, yy, z);
            if (Ground.solid(level.getBlockState(m))) return yy - (y - 1);
        }
        return -16;
    }

    static int oldNatural(BlockGetter level, BlockPos.MutableBlockPos m, int x, int z, int floor) {
        for (int y = floor + 12; y >= floor - 16; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(net.minecraft.world.level.block.Blocks.GRAVEL)
                    || st.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.CLAY)) return y - floor;
        }
        return -17;
    }

    @Test
    void hollowUnchanged() {
        for (BlockState st : ScanWorld.palette()) assertEquals(oldHollow(st), Grounding.hollow(st), st.toString());
    }

    @Test
    void doorStepAndNaturalUnchanged() {
        List<BlockState> pal = ScanWorld.palette();
        Random r = new Random(0x12B1);
        for (int i = 0; i < COLUMNS; i++) {
            BlockState[] c = ScanWorld.column(r, pal);
            var level = ScanWorld.level(c, ScanWorld.surface(c));
            int y = ScanWorld.MIN - 6 + r.nextInt(ScanWorld.HEIGHT + 12);
            BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos(), b = new BlockPos.MutableBlockPos();
            assertEquals(oldDoorStep(level, a, 1, 2, y), Grounding.doorStep(level, b, 1, 2, y), "door step, column " + i + " y " + y);
            assertEquals(a, b, "m after the door step, column " + i);
            assertEquals(oldNatural(level, a, 1, 2, y), Grounding.natural(level, b, 1, 2, y), "natural, column " + i + " floor " + y);
            assertEquals(a, b, "m after natural, column " + i);
        }
    }
}
