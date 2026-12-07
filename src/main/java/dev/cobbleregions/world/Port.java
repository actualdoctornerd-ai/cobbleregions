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
 * A town harbour: a pier from the shore in front of the town cell (x, z = its centre) out to sea in direction
 * (dx, dz), a lighthouse at the pier head and a small boat moored beside it if asked. plan is filled in by gen/PortDecorator.
 */
public final class Port {
    public final String name, town;
    public final double x, z;
    public final int dx, dz;
    public final boolean pier, boat;
    /** null: none; "head": at the pier head; "N"/"S"/"E"/"W": on the shore at that end of the town's sea edge. */
    public final String lighthouse;
    public volatile Object plan;
    public Port(String name, String town, double x, double z, int dx, int dz, boolean pier, String lighthouse, boolean boat) {
        this.name = name; this.town = town; this.x = x; this.z = z; this.dx = dx; this.dz = dz; this.pier = pier; this.lighthouse = lighthouse; this.boat = boat;
    }
}
