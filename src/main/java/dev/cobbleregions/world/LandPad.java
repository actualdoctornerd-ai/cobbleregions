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
 * A levelled pad under a landmark: flat discs (x, z, radius in blocks) at one height, blending into the natural
 * ground over `blend` blocks. Pads with the same group share one height (e.g. both Indigo Plateau leagues).
 */
public final class LandPad {
    public final String group;
    final double[][] circles;
    final double blend;
    LandPad(String group, double[][] circles, double blend) { this.group = group; this.circles = circles; this.blend = blend; }
}
