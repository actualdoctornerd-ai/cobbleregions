package dev.cobbleregions.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** K-12: Ground.topBlock on the shared scan gives what the old loop gave (old copy kept here as the reference). */
class GroundScanTest {
    static final int COLUMNS = 20000;

    @BeforeAll
    static void boot() { ScanWorld.init(); }

    /** Ground.topBlock before K-12 (it took a ChunkAccess; it only read getBlockState and getMinBuildHeight). */
    static int oldTopBlock(BlockGetter chunk, BlockPos.MutableBlockPos m, int x, int z, int from) {
        for (int y = from; y >= chunk.getMinBuildHeight(); y--) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) return y;
        }
        return chunk.getMinBuildHeight() - 1;
    }

    @Test
    void topBlockUnchanged() {
        List<BlockState> pal = ScanWorld.palette();
        Random r = new Random(0x12AB);
        for (int i = 0; i < COLUMNS; i++) {
            BlockState[] c = ScanWorld.column(r, pal);
            var level = ScanWorld.level(c, ScanWorld.surface(c));
            int from = ScanWorld.MIN - 4 + r.nextInt(ScanWorld.HEIGHT + 8);
            BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos(7, 99, 7), b = new BlockPos.MutableBlockPos(7, 99, 7);
            assertEquals(oldTopBlock(level, a, 3, -5, from), Ground.topBlock(level, b, 3, -5, from), "column " + i + " from " + from);
            assertEquals(a, b, "m after the scan, column " + i);
        }
    }
}
