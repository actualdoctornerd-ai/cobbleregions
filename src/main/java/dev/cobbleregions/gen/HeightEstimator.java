package dev.cobbleregions.gen;

import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Finds the natural ground level of a column from the world's final density (before CobbleRegions's
 * town/road/tunnel shaping), without generating chunks. Used to pick town levels and road grades.
 */
public final class HeightEstimator {
    private final DensityFunction density;
    private final int seaLevel, minY, maxY;

    public HeightEstimator(DensityFunction density, int seaLevel, int minY, int maxY) {
        this.density = density;
        this.seaLevel = seaLevel;
        this.minY = minY;
        this.maxY = maxY;
    }

    public int seaLevel() { return seaLevel; }
    public int minY() { return minY; }

    /** First air block above the highest solid block, scanning down from y=256 (or the world top). */
    public int surface(int x, int z) {
        int top = Math.min(maxY - 1, 256);
        int y = top;
        for (; y > minY; y -= 4) if (solid(x, y, z)) break;
        if (y <= minY) return seaLevel;
        int hi = Math.min(top, y + 4);
        for (int yy = hi; yy >= y; yy--) if (solid(x, yy, z)) return yy + 1;
        return y + 1;
    }

    /**
     * Like {@link #surface(int, int)}, starting the scan 40 blocks above a nearby column's height (falls back to the
     * full scan if that is already solid). For walking along a road, where the ground changes gradually.
     */
    public int surface(int x, int z, int hint) {
        int top = Math.min(maxY - 1, 256), from = Math.min(top, hint + 40);
        if (from >= top || solid(x, from, z)) return surface(x, z);
        int y = from;
        for (; y > minY; y -= 4) if (solid(x, y, z)) break;
        if (y <= minY) return seaLevel;
        for (int yy = Math.min(from, y + 4); yy >= y; yy--) if (solid(x, yy, z)) return yy + 1;
        return y + 1;
    }

    private boolean solid(int x, int y, int z) {
        return density.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0;
    }
}
