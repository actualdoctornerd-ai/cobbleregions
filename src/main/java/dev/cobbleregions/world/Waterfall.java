package dev.cobbleregions.world;

import static dev.cobbleregions.util.Noise.smoothstep;

/**
 * A great waterfall where a Surf route ends at a cliff (places.json "waterfalls"; Route 223 below the Sinnoh League, P-20):
 * a stream runs out of a spring pool on a levelled shelf (a landmark pad at a set height) and over the cliff's edge into a
 * cove of the sea. The player swims up the falling water. It faces south, over the edge at z; x is its middle.
 *
 * The shelf is an ordinary landmark pad, so routes and cave mouths on it meet its height. This cuts the stream into it and
 * the cove in front of it; gen/Waterfalls pours the water.
 */
public record Waterfall(String name, int x, int z, int top) {
    /** Half the stream's width, its length up to the pool's middle, the pool's radius, and how deep they are. */
    public static final int HALF = 6, RUN = 38, POOL = 9, DEEP = 3;
    /** The cove: how far out it is full depth, and where it has faded into the natural seabed (ahead and to the sides). */
    private static final double OUT = 70, OUT_END = 130, SIDE = 16, SIDE_END = 52;
    /** The sea over the cove's bed. */
    private static final int BED = 10;
    public static final int REACH = (int) OUT_END + 2;

    /** The top block of the stream's water: one under the shelf's ground. */
    public int water() { return top - 2; }

    public boolean stream(int px, int pz) {
        if (pz > z) return false;
        return Math.abs(px - x) <= HALF && pz >= z - RUN || Math.hypot(px - x, pz - (z - RUN)) <= POOL;
    }

    /** 1 in the cove under the cliff, fading to 0 over the seabed round it. */
    double cove(int px, int pz) {
        if (pz <= z) return 0;
        return (1 - smoothstep(OUT, OUT_END, pz - z)) * (1 - smoothstep(SIDE, SIDE_END, Math.abs(px - x)));
    }

    double bed(int sea) { return sea - BED; }
}
