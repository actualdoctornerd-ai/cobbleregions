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

/** A levelled spot beside a route (for its Pokemon Center, or a roadside building such as a Day Care), at the road's height there. */
public final class Pad {
    public final Road road;
    public final double x, z, s, radius;
    public final int side;
    volatile Double level;       // padLevel, once the terrain is known
    /** A city gatehouse's pad (gen/SuburbBand), not a route Pokemon Center's. */
    public final boolean gate;
    /** The roadside building on it (places.json landmark with "roadside", T-44), or null for a Center or gatehouse. */
    public final String building;
    /** A short path {x0, z0, x1, z1} from the building's door to the road (gen/RoadDecorator), or null. */
    public volatile double[] walk;
    Pad(Road road, double x, double z, double s, double radius, int side) { this(road, x, z, s, radius, side, false, null); }
    Pad(Road road, double x, double z, double s, double radius, int side, boolean gate) { this(road, x, z, s, radius, side, gate, null); }
    Pad(Road road, double x, double z, double s, double radius, int side, boolean gate, String building) {
        this.road = road; this.x = x; this.z = z; this.s = s; this.radius = radius; this.side = side; this.gate = gate; this.building = building;
    }
    /** A route Pokemon Center's pad (not a gatehouse's or a roadside building's). */
    public boolean center() { return !gate && building == null; }
}
