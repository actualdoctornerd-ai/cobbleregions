package dev.cobbleregions.util;

/** The one set of hash and value-noise helpers: deterministic, seedable, no state. */
public final class Noise {
    private Noise() {}

    /** A 64-bit finaliser (Stafford's mix 13): every input bit reaches every output bit. */
    public static long mix(long h) {
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32;
        return h;
    }

    /** A hash of two coordinates and a salt. */
    public static long hash(long a, long b, long salt) {
        return mix(a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L);
    }

    /** A hash's top 53 bits as a number in [0, 1). */
    public static double unit(long h) { return (h >>> 11) * 0x1.0p-53; }

    /** Smooth 2-D value noise in [-1, 1] on unit cells; `salt` picks an independent field. */
    public static double value2(double fx, double fz, long salt) {
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx); tz = tz * tz * (3 - 2 * tz);
        double a = corner(ix, iz, salt), b = corner(ix + 1, iz, salt), c = corner(ix, iz + 1, salt), d = corner(ix + 1, iz + 1, salt);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    private static double corner(int ix, int iz, long salt) { return unit(hash(ix, iz, salt)) * 2 - 1; }

    /** Smooth 1-D value noise in [-1, 1] on unit cells. */
    public static double value1(long seed, double t) {
        long i = (long) Math.floor(t);
        double f = t - i, w = f * f * (3 - 2 * f);
        double a = unit(hash(i, 0, seed)) * 2 - 1, b = unit(hash(i + 1, 0, seed)) * 2 - 1;
        return a + (b - a) * w;
    }

    /** 0 below a, 1 above b, a smooth S-curve between. */
    public static double smoothstep(double a, double b, double x) {
        double t = (x - a) / (b - a);
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }
}
