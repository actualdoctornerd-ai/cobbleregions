package dev.cobbleregions.world;

import static dev.cobbleregions.world.Places.edgeNoise;
import static dev.cobbleregions.util.Noise.smoothstep;

/**
 * A drowned volcano with a town inside (places.json "craters"; Sootopolis): a level floor, a pool of the sea on its south
 * side, high walls all round both, open sea all round, and an underwater passage running south from the pool under the wall into the open sea.
 *
 * It is part of the natural terrain (gen/CraterDensity, under the height estimator), so the town, its roads and the cave
 * mouths in it are planned on the crater's own ground. (fx, fz) and floor are the level ground's middle and radius,
 * (px, pz) and pool the pool's; sea is the level of the first air over the sea.
 */
public record Crater(String name, double fx, double fz, double floor, double px, double pz, double pool, int sea) {
    /** The floor over the sea, and the rim's height over it. */
    private static final int GROUND = 4, RIM = 62;
    /** Blocks from the wall's foot: its crest's near and far side, its outer foot in the sea, the far side of
     *  the open sea round it (no land touches the crater), and where that has faded out. */
    private static final double CREST = 45, BACK = 75, FOOT = 130, MOAT = 200, GONE = 270;
    /** The wall's thickness over the passage, as a share of the wall's elsewhere: a shorter swim. */
    private static final double THIN = 0.65;
    /** The dry rim of the pool, inside the wall. */
    private static final double SHORE = 22;
    /** How deep the pool and the sea before the passage are, and the passage's middle, half width and half height. */
    private static final int DEEP = 22, BORE = 13, BORE_HALF = 6, BORE_TALL = 5;
    /** The radius of the pocket of air halfway along the passage. */
    private static final int POCKET = 9;
    /** Below this far under the sea the ground is the world's own (caves and all). */
    private static final int ROOT = 48;

    public boolean near(double x, double z) {
        double r = GONE + 20;
        return Math.abs(x - fx) < floor + r && z > fz - floor - r && z < outZ() + 130;
    }

    /** The wall's outer foot over the passage: where the passage comes out into the sea. */
    public int outZ() { return (int) Math.round(pz + pool + SHORE + FOOT * THIN); }
    /** The passage's ends: in the pool, and in the sea. */
    public int boreFrom() { return (int) Math.round(pz + pool * 0.4); }
    public int boreTo() { return outZ() + 10; }
    private double pocketZ() { return (pz + pool + outZ() - 16) / 2; }
    public int boreFloor() { return sea - BORE - BORE_TALL; }

    /** Blocks past the wall's foot (negative on the crater's floor). */
    private double wall(double x, double z) {
        double a = Math.hypot(x - fx, z - fz) - floor, b = Math.hypot(x - px, z - pz) - pool - SHORE;
        double k = 40, h = Math.max(0, Math.min(1, 0.5 + 0.5 * (b - a) / k));   // where the two circles meet: a round bay, no horn
        double d = b + (a - b) * h - k * h * (1 - h);
        if (z > pz) d /= 1 - (1 - THIN) * (1 - smoothstep(30, 120, Math.abs(x - px)));
        return d + 6 * edgeNoise(x, z, 41) * smoothstep(0, 20, d);
    }

    /** 1 in the sea before the passage's mouth, dug clear of the wall's foot and the seabed. */
    private double front(double x, double z) {
        return (1 - smoothstep(16, 50, Math.abs(x - px))) * smoothstep(outZ() - 24, outZ() - 4, z) * (1 - smoothstep(outZ() + 50, outZ() + 110, z));
    }

    /** How much of the ground here is the crater's (0 to 1). */
    public double weight(double x, double z) {
        if (!near(x, z)) return 0;
        return Math.max(1 - smoothstep(MOAT, GONE, wall(x, z)), front(x, z));
    }

    /** The crater's ground (its first air block's Y). */
    public double ground(double x, double z) {
        double d = wall(x, z), g = sea + GROUND, rim = sea + RIM + 7 * edgeNoise(x, z, 43);
        double h = d <= BACK ? g + (rim - g) * smoothstep(0, CREST, d) : rim + (sea - DEEP - rim) * smoothstep(BACK, FOOT, d);
        double p = Math.hypot(x - px, z - pz) + 3 * edgeNoise(x, z, 47);
        if (p < pool + 8) h = Math.min(h, p > pool ? sea - 1 + (g - sea + 1) * smoothstep(pool, pool + 8, p)
                : sea - 1 - (DEEP - 1) * (1 - smoothstep(pool * 0.45, pool, p)));
        return h + (sea - DEEP - h) * front(x, z);
    }

    /** In the pool's water. */
    public boolean inPool(double x, double z) { return Math.hypot(x - px, z - pz) <= pool + 4 && ground(x, z) < sea - 1; }

    /** Inside the passage: 1 its water, 2 the air in its pocket, 0 not in it. */
    public int bore(int x, int y, int z) {
        if (z < boreFrom() || z > boreTo() || Math.abs(x - px) > POCKET + 1) return 0;
        double u = (x + 0.5 - px) / (BORE_HALF + edgeNoise(x, z, 53)), v = (y + 0.5 - (sea - BORE)) / BORE_TALL;
        if (u * u + v * v <= 1) return 1;
        double r = Math.hypot(x + 0.5 - px, z + 0.5 - pocketZ());
        if (r > POCKET || y < sea - BORE) return 0;
        if (y >= sea + 7 * Math.sqrt(1 - r * r / (POCKET * POCKET))) return 0;
        return y < sea ? 1 : 2;
    }

    /** The sea stands here: the passage, the pool, and the water round the wall's foot. */
    public boolean flooded(int x, int y, int z) {
        if (y >= sea || !near(x, z)) return false;
        return bore(x, y, z) == 1 || y >= sea - DEEP - 2 && weight(x, z) > 0.9 && y >= ground(x, z) - 2;
    }

    /** The world's density here, the natural one given. */
    public double density(int x, int y, int z, double w, double natural) {
        w *= smoothstep(sea - ROOT, sea - ROOT + 14, y);
        if (w <= 0) return natural;
        if (bore(x, y, z) > 0) return -1;
        double d = Math.max(-1, Math.min(1, (ground(x, z) - y - 0.5) / 6));
        return natural + (d - natural) * w;
    }
}
