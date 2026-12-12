package dev.cobbleregions.gen;

import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Finds the natural ground level of a column from the world's final density (before CobbleRegions's
 * town/road/tunnel shaping), without generating chunks. Used to pick town levels and road grades.
 */
public final class HeightEstimator {
    private final DensityFunction density;
    /** The terrain without its caves (vanilla's initial density without jaggedness), or null. */
    private final DensityFunction terrain;
    private final int seaLevel, minY, maxY;

    public HeightEstimator(DensityFunction density, int seaLevel, int minY, int maxY) { this(density, null, seaLevel, minY, maxY); }

    public HeightEstimator(DensityFunction density, DensityFunction terrain, int seaLevel, int minY, int maxY) {
        this.density = density;
        this.terrain = terrain;
        this.seaLevel = seaLevel;
        this.minY = minY;
        this.maxY = maxY;
    }

    /** Vanilla's threshold on the initial density for its preliminary surface (NoiseChunk): it errs low. */
    private static final double TERRAIN_SOLID = 0.390625;

    /**
     * The terrain's surface with no caves cut into it, as vanilla's preliminary surface level finds it (the initial density
     * without jaggedness). {@link #surface} takes a cave that opens to the sky (a chasm, a cave entrance) as the ground:
     * its floor, 90 blocks down at Mt. Moon (C-33). Not cached: for the few things that must not take a chasm's floor
     * for the ground. {@link Integer#MIN_VALUE} without the terrain density.
     */
    public int terrainSurface(int x, int z) {
        if (terrain == null) return Integer.MIN_VALUE;
        int top = Math.min(maxY - 1, 256), y = top;
        for (; y > minY; y -= 8) if (terrain.compute(new DensityFunction.SinglePointContext(x, y, z)) > TERRAIN_SOLID) break;
        if (y <= minY) return seaLevel;
        for (int yy = Math.min(top, y + 8); yy > y; yy--) if (terrain.compute(new DensityFunction.SinglePointContext(x, yy, z)) > TERRAIN_SOLID) return yy + 1;
        return y + 1;
    }

    private volatile HeightStore store;

    /** Keeps the heights with the world (HeightStore); without it every one is worked out. */
    public void keepIn(HeightStore s) { s.load(this); store = s; }

    public void save() { HeightStore s = store; if (s != null) s.save(); }

    public int seaLevel() { return seaLevel; }
    public int minY() { return minY; }

    /** First air block above the highest solid block, scanning down from y=256 (or the world top). */
    public int surface(int x, int z) {
        HeightStore s = store;
        long key = s == null ? -1 : HeightStore.key(x, z, 0);
        if (key < 0) return scan(x, z);
        int h = s.get(key);
        if (h == Integer.MIN_VALUE) s.put(key, h = scan(x, z));
        return h;
    }

    int scan(int x, int z) {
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
        HeightStore s = store;
        long key = s == null ? -1 : HeightStore.key(x, z, hint + 128);
        if (key < 0) return scan(x, z, hint);
        int h = s.get(key);
        if (h == Integer.MIN_VALUE) s.put(key, h = scan(x, z, hint));
        return h;
    }

    private int scan(int x, int z, int hint) {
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
