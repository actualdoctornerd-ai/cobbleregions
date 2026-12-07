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
 * A natural cavern off a long cave route: a smaller arched passage branches off the route's middle and winds down
 * to it. Chambers split by rock masses (like a natural tile cavern), level round its middle and round each of its
 * ruins, which stand on its floor (SIDE_RUINS of them: far more than a vanilla cave ever gets).
 */
public final class SideCavern {
    public final String label, style;
    public final double cx, cz, radius;
    final Trail passage;
    /** Ruin sites {x, z} and the ruin placed at each. */
    public final List<double[]> ruins = new ArrayList<>();
    public final List<List<String>> ruinIds = new ArrayList<>();
    SideCavern(String label, String style, double cx, double cz, double radius, Trail passage) {
        this.label = label; this.style = style; this.cx = cx; this.cz = cz; this.radius = radius; this.passage = passage;
    }
}
