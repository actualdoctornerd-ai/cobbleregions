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

/** A big underground room under a set of cells: flat floor `depth` blocks below the ground, domed roof. */
public final class Cavern {
    public final String name, style;
    public final List<String> structure; // optional, placed on the floor
    final boolean[] member;
    public double cx, cz;   // final once the caves are parsed (PlaceParser.placeRound)
    public final double depth, height;
    /** C-24: a round cave of this radius (blocks): a squashed sphere, its lake bowl below and its dome above; 0 for none. */
    public double round;
    /** A round cave's passage in (its end in the cave), where the shore is; NaN for none. */
    public double inX = Double.NaN, inZ;
    /** The structure's bottom sits this many blocks below the floor (e.g. tunnels at its foot open onto the floor). */
    public int sink;
    /** An underground lake: the floor drops `pool` blocks and fills with water, except a dry island of radius `island`
     *  round the centre (the structure stands on it) and a ledge along the walls (where the cave routes come in). */
    public double pool, island = 18;
    /** Prototype (C-04): carved as natural chambers (see cavernHall) instead of one flat room. */
    boolean natural;
    /** One open cavern (places.json "open"): no side trails or grottos, no rock masses splitting it into chambers, and
     *  its floor dips under a valley instead of the roof pinching it off (C-16, Mt. Silver). */
    boolean open;
    /** The Cobblemon ruins this cavern's grottos get instead of its style's (places.json "ruin"), or null. */
    public String ruin;
    /** The dry floor's level (cavernFloor), once worked out; NaN before. */
    public double baseFloor() { Double f = floor; return f == null ? Double.NaN : f; }
    volatile Double floor;
    /** Its pools' line (Caves.poolLine), once worked out; null before. */
    volatile Double poolLine;
    /** P-11: its pillar sites by grid cell ({x, z, radius}, or an empty array for none), see Caves.pillarAt. */
    final Map<Long, double[]> pillars = new ConcurrentHashMap<>();
    /** The cave drawn as a map in this cavern's place (places.json "grid", C-31), whose passages run from its doors. */
    GridCave grid;
    GridCave.Door door;
    /** How many map tiles it covers. */
    int tiles;
    Cavern(String name, String style, List<String> structure, boolean[] member, double cx, double cz, double depth, double height) {
        this.name = name; this.style = style; this.structure = structure; this.member = member;
        this.cx = cx; this.cz = cz; this.depth = depth; this.height = height;
        for (boolean m : member) if (m) tiles++;
    }
}
