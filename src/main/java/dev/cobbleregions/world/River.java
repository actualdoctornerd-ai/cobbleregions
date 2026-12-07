package dev.cobbleregions.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.gen.HeightEstimator;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static dev.cobbleregions.world.Places.*;

/**
 * A river channel along a line. Each point may give a water level (top water block Y); levels are
 * interpolated along the river, so it can run downhill from the mountains to the sea. Without levels
 * the water is at sea level.
 */
public final class River {
    public final String name;
    final double halfWidth;
    final double[] px, pz, pt; // pt = fractional point index along the smoothed line
    final double[] levels;     // per original point, or null
    volatile double[] fitted;  // levels kept 2 blocks under the natural ground and falling toward the mouth (lazily)
    volatile double[] arc;     // arc length at each line point (lazily; reset when the line moves)
    /** The segments that carry water: first..last-1 (the ends are trimmed where they reach onto a cave mouth). */
    volatile int first = 0, last = Integer.MAX_VALUE;
    int lastSeg() { return Math.min(last, px.length - 1); }
    River(String name, double halfWidth, double[][] poly, double[] levels) {
        this.name = name; this.halfWidth = halfWidth; this.px = poly[0]; this.pz = poly[1]; this.pt = poly[2]; this.levels = levels;
    }
    double arcAt(int s, double f) {
        double[] a = arc;
        if (a == null) {
            a = new double[px.length];
            for (int i = 1; i < px.length; i++) a[i] = a[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
            arc = a;
        }
        int t = Math.min(s + 1, a.length - 1);
        return a[s] + (a[t] - a[s]) * f;
    }
}
