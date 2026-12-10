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

public final class Town {
    public final String name;
    public final List<int[]> cells = new ArrayList<>(); // [row, col] 0-based
    public double cx, cz;
    public final List<String> village;
    public final List<List<String>> inserts; // gym first, then buildings; each a fallback list
    public final List<String> allow;
    public int maxBuildings; // 0 = no cap
    public List<String> require = List.of(); // piece-name patterns the village must contain
    /** Its ground stands this many blocks over the sea (Ever Grande, level with the top of its waterfall); 0: where the land is. */
    public int overSea;
    public boolean big;       // a big city: paved approach roads
    /** A packaged city build placed instead of the village (gen/Cities), e.g. "saffron"; null for a village. */
    public String city;
    public boolean hasGym;    // inserts.get(0) is the town's gym
    /** A town on the open sea (a floating village): no land is raised or flattened under it. */
    public boolean onWater;
    /** The games give it no Poke Mart (Pallet): one its village rolls is left out. */
    public boolean noMart;
    /** The games give it no Pokemon Center (Pallet): it has its village style's Center instead of the red one (BCA's). */
    public boolean noCenter;
    /** The wood its trees are made of (places.json "treeWood", e.g. "pale_oak"), or null; see gen/TownWood. */
    public String treeWood;
    /** Its houses stand in the trees (Fortree): gen/TreeHouses builds the platforms. */
    public boolean treehouses;
    /** Short narrow roads from each route's end to the nearest village street: {ax, az, bx, bz}, with the route. */
    volatile double[][] connectors;
    volatile Road[] connectorRoads;
    volatile int[][] waystoneSpots; // candidate {x, z, facing 0=N 1=E 2=S 3=W}, best first
    public int[][] waystoneSpots() { return waystoneSpots; }
    /** Spots right beside the Pokemon Center's entrance {x, z, facing, door y}, best first, when the Center has no waystone of its own. */
    public volatile int[][] centerSpots;
    public double radius;     // rough radius of its cells, in blocks
    /**
     * A village's plate: the disc (radius plateR round cx, cz) that is level at the town height, fixed from the map
     * before the village is laid out, so the village is laid out on its final ground (K-11 step 1).
     */
    public double plateR;
    volatile Integer height;
    /** A city build's flattened ground (its box and the lane round it), {minX, minZ, maxX, maxZ}; null for a village. */
    public volatile int[][] mask;
    /** Blocks over which the plate (or a city's mask) blends into the terrain: wider against steep ground. */
    public volatile double maskBlend = MASK_BLEND_MIN;
    /** A city build's mask is set (cities only; villages use their plate). */
    public volatile boolean fixedMask;
    /** A city build's own box {minX, minZ, maxX, maxZ} (its mask also covers the lane round it); null for a village. */
    public volatile int[] buildBox;
    /** A city build's harbour for the ground shaping: 0 on its water, blocks sideways to its mouth outside (Cities.Plan). */
    public volatile java.util.function.IntBinaryOperator harbour;
    /** A city build with a harbour on the sea (CityPlanner): its streets stand at the waterline, whatever the land behind does. */
    public volatile boolean port;
    Town(String name, List<String> village, List<List<String>> inserts, List<String> allow) {
        this.name = name; this.village = village; this.inserts = inserts; this.allow = allow;
    }
}
