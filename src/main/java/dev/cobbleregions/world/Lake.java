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

/** A lake at any height: a basin under a set of cells, filled with water to `level` (top water block Y). */
public final class Lake {
    public final String name;
    final boolean[] member;
    public final double level, depth;
    /** Round lake (radius > 0): wobbly circle around (cx, cz); bank = width of the slope up to the natural ground. */
    double cx, cz, radius, bank = LAKE_BANK, below = Double.NaN, rimQuantile = 0.2;
    volatile Double rimLevel; // level from `below` (blocks under the natural ground around its rim), worked out lazily
    volatile double[] rimH;   // natural ground just outside the shore, every 30 degrees (round lakes), worked out lazily
    /** The lake-guardian structure standing in this lake (Legendary Monuments' Verity/Valor/Acuity), or null. Set
     *  once when the world's plan is built (CobbleRegionsState), so every chunk sees the same value. */
    public volatile String guardian;
    /** Whether the guardian's own lake surface is ice, so the whole lake freezes evenly; worked out lazily. */
    public volatile Boolean frozen;
    /** The lake's fluid: "water", or "lava" for a volcano's crater (Mt. Chimney). */
    public String fluid = "water";
    /** A volcano's crater lake (places.json "crater"): it holds a structure, so the lake clean-up leaves it alone. */
    public boolean crater;
    Lake(String name, boolean[] member, double level, double depth) { this.name = name; this.member = member; this.level = level; this.depth = depth; }
}
