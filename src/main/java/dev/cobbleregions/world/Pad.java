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

/** A levelled spot beside a route (for its Pokemon Center), at the road's height there. */
public final class Pad {
    public final Road road;
    public final double x, z, s, radius;
    public final int side;
    volatile Double level;       // padLevel, once the terrain is known
    /** A city gatehouse's pad (gen/SuburbBand), not a route Pokemon Center's. */
    public final boolean gate;
    Pad(Road road, double x, double z, double s, double radius, int side) { this(road, x, z, s, radius, side, false); }
    Pad(Road road, double x, double z, double s, double radius, int side, boolean gate) {
        this.road = road; this.x = x; this.z = z; this.s = s; this.radius = radius; this.side = side; this.gate = gate;
    }
}
