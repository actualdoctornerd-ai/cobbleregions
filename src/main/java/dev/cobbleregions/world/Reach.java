package dev.cobbleregions.world;

import net.minecraft.world.level.ChunkPos;

/**
 * A structure start's pieces are only built in the chunks within 8 of its start chunk (those look up the start's
 * references): anything reaching farther is silently missing. One rule for every place that moves or sets pieces.
 */
public final class Reach {
    private Reach() {}

    public static final int CHUNKS = 8;

    /** Whether a box lies wholly within the reach of a start in `start`. */
    public static boolean fits(ChunkPos start, int minX, int minZ, int maxX, int maxZ) {
        return Math.abs((minX >> 4) - start.x) <= CHUNKS && Math.abs((maxX >> 4) - start.x) <= CHUNKS
                && Math.abs((minZ >> 4) - start.z) <= CHUNKS && Math.abs((maxZ >> 4) - start.z) <= CHUNKS;
    }

    /** A shift along x (or z) for a box spanning [min, max] that keeps it within the reach of a start whose chunk spans
     *  [chunkMin, chunkMax] on that axis. */
    public static int clamp(int shift, int min, int max, int chunkMin, int chunkMax) {
        int reach = CHUNKS * 16;
        return Math.max(chunkMin - reach - min, Math.min(chunkMax + reach - max, shift));
    }
}
