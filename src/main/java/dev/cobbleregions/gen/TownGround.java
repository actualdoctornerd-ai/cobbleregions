package dev.cobbleregions.gen;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.world.Ground;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;

/**
 * The ground a village's terrain-matching pieces (its streets) follow in a town (R-04, R-08). Vanilla sets each block of
 * such a piece on the WORLD_SURFACE_WG heightmap as the chunk is decorated, and that heightmap counts whatever already
 * stands on the ground: grass and flowers, leaves and logs a neighbouring chunk's decoration spilled over the border
 * (chunks are decorated in any order), and blocks of the village's own pieces placed earlier in the chunk. Each such
 * column put its street block a block or more up. The town plate (K-11 step 1) levels the ground but not what stands on
 * it, so Viridian's streets still came out broken up and jagged on the 2026-12-07 playtest.
 * <p>
 * On the town's plate the street is set at the plate's level, where that ground is; elsewhere in the town on the real
 * ground under whatever stands on it. Big cities don't need this: their streets are part of the build.
 */
public final class TownGround {
    private TownGround() {}

    /** Most blocks skipped looking for the ground under what stands on it (a tree's crown is 6-8). */
    private static final int MAX_SCAN = 16;

    /** The heightmap value (first free y) a terrain-matching piece uses at (x, z); h is the surface heightmap's. */
    public static int streetHeight(LevelReader level, int x, int z, int h) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || !(level instanceof WorldGenLevel wg) || wg.getLevel().dimension() != Level.OVERWORLD) return h;
        Column c = s.column(x, z);
        Town t = c.town();
        if (t == null || t.onWater || t.city != null) return h;
        Places pl = s.placesAt(x, z);
        if (pl == null) return h;
        int lvl = pl.townHeight(t);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, lvl - 1, z);
        // the plate: full weight at the town level. The street lies at the level unless the plate has water there.
        if (c.flatW() >= 0.999 && Math.abs(c.flatH() - lvl) < 0.01 && level.getBlockState(m).getFluidState().isEmpty()) return lvl;
        return underStanding(level, m, x, z, h);
    }

    /**
     * The first free y over the ground under what stands on it (air, plants, snow layers, leaves, logs; never water),
     * at most MAX_SCAN blocks under the heightmap's h, or h if the scan finds no ground.
     */
    static int underStanding(BlockGetter level, BlockPos.MutableBlockPos m, int x, int z, int h) {
        int y = Ground.scanDown(level, m, x, z, h - 1, Math.max(level.getMinBuildHeight() + 1, h - MAX_SCAN), Ground.Skip.STANDING);
        return y == Ground.NONE ? h : y + 1;
    }
}
