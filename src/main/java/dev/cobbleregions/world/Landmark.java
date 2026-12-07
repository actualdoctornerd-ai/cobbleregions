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
 * anchor: null (the structure's own height), "sea" (bottom `depth` blocks below sea level, e.g. a floating island
 * set down into the sea), "underwater" (as seabed, but sunk further where needed so its top stays
 * 3+ blocks under the sea surface), "ground"/"seabed" (bottom `depth` blocks below the solid ground or seabed
 * at its centre), "pad" (bottom on a levelled pad), "entrance" (detected entrance floor on a levelled pad),
 * or "buried" (top `depth` blocks below the ground); without: piece types or template names to drop;
 * centre: shift it sideways so its middle (not its corner) is on the landmark.
 */
public record Landmark(String name, double x, double z, List<String> structure, List<String> allow,
                       String anchor, int depth, List<String> without, boolean centre, LandPad pad, int rotation) {}
