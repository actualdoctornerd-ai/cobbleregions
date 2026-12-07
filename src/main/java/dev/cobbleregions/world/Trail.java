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
 * A side trail off a natural cave: a winding path at its own floor from a point on the cave (a route's centre line,
 * or a cavern's passage end or middle) out to an end, cut through whatever rock stands in its way. With a grotto at
 * the end (a domed room holding a ruin), or none where it leads to the cavern's own structure.
 */
public final class Trail {
    public final String label, style;
    public final List<String> ruin;
    final double[] px, pz, ps;
    final Tunnel tunnel; final double s;   // starts on this route's centre line at arc length s, or
    final Cavern cavern;                   // at this cavern's floor level
    final double drop;                     // the end's floor sits this far above (+) or below (-) the start's
    public final double gx, gz;
    public final boolean grotto;
    double half = TRAIL_HALF;   // a side cavern's passage is wider (SIDE_HALF)
    Trail(String label, String style, List<String> ruin, double[][] poly, Tunnel tunnel, double s, Cavern cavern, double drop, boolean grotto) {
        this.label = label; this.style = style; this.ruin = ruin;
        this.px = poly[0]; this.pz = poly[1]; this.ps = poly[2];
        this.tunnel = tunnel; this.s = s; this.cavern = cavern; this.drop = drop; this.grotto = grotto;
        this.gx = px[px.length - 1]; this.gz = pz[pz.length - 1];
    }
    /** The cave route or cavern this trail leaves from. */
    String owner() { return tunnel != null ? tunnel.name : cavern != null ? cavern.name : null; }
}
