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

/** x, z: the split; ux, uz: the direction of arrival; labels/dirs: each branch's name and direction (unit x, z). */
public record Fork(String name, double x, double z, double ux, double uz, List<String> labels, List<double[]> dirs) {}
