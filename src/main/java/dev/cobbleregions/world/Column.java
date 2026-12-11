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

/** What the shaping/painting code needs to know about one block column. */
public record Column(double flatW, double flatH, double roadEdge, Road road, Town town,
                     double tunnelD, double tunnelFloor, double tunnelS, Tunnel tunnel,
                     Cavern cavern, double cavernFloor, double cavernTop, River river, double waterLevel,
                     double roadS, double deck, int bridge, double deckEdge,
                     String hallStyle, double hallFloor, double hallTop, double hallOpen, double hallClear, double capY,
                     String hallOwner,
                     Tunnel tunnel2, double tunnel2D, double tunnel2Floor,   // a second cave route within its half width + 8 (a crossing), or null
                     double shellTop,     // C-09: highest Y the rock shells round our caves may force solid (NaN where no cave is near)
                     double pillarD, double pillarR,   // P-11: distance from a cavern pillar's axis and its radius (NaN where none)
                     double poolTop,      // a natural cavern's pool: the water's (lava's) top Y here, NaN where none
                     GridCave grid) {     // C-31: the cave drawn as a map whose area this is, or null
    public static final Column NONE = new Column(0, 0, Double.MAX_VALUE, null, null, Double.MAX_VALUE, 0, 0, null, null, 0, 0, null, Double.NaN, 0, Double.NaN, 0, Double.MAX_VALUE,
            null, 0, 0, 0, 0, Double.NaN, null, null, Double.MAX_VALUE, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, null);
    /** What of a map-drawn cave stands at a height here (GridCave.at). */
    public int gridAt(int x, int y, int z) { return grid == null ? GridCave.NATURAL : grid.at(x, y, z); }
    /** A bridge deck block at Y {@link #deck()} here (style {@link #bridge()}: 1 wood, 2 stone). */
    public boolean onBridge() { return !Double.isNaN(deck); }
    /** Top water block Y of a river or lake here, or NaN. */
    public boolean hasWater() { return !Double.isNaN(waterLevel); }
    public boolean onRoad() { return roadEdge <= 0; }
}
