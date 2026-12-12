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

public final class Tunnel {
    public final String name, style;
    double halfWidth;
    double[] px, pz, ps; // polyline and arc length (final once the places are parsed; see extendEnd)
    double ax, az, bx, bz; // entrances (first/last E cell centres, or where extendEnd moved them)
    volatile Double floorA, floorB;
    Cavern endA, endB; // a tunnel may end inside a cavern instead of at a surface entrance
    Double[] ground;   // natural ground at each polyline point (lazy), to keep the tunnel underground
    /** A cave route (not a ridge bore under a road): its surface ends get a mound with an arched mouth (see column). */
    boolean cave;
    /** Per surface end (lazy): how far the floor ramps from the mouth down to its covered depth (see rampLength). */
    volatile Double rampA, rampB;
    /** Per surface end (lazy): how rocky the land round the mouth is, 0..1 (see Caves.mouthRock). */
    volatile Double rockA, rockB;
    /** A cave route's grade-limited floor every ~FLOOR_STEP blocks (lazy, see floorProfile). */
    volatile double[] profile;
    /** Prototype (C-04): natural chambers open round this cave route's middle stretch (see hall). */
    /** The Cobblemon ruins this cave's grottos get instead of its style's (places.json "ruin"), or null. */
    public String ruin;
    /** The route a cavern's entrance passage surfaces by (places.json "toward"), or null; see RouteNetwork.caveSpurs. */
    String toward;
    /** Per surface end: the route it opens beside (RouteNetwork.caveSpurs), whose height it takes (Caves.mouthFloorAt). */
    Road besideA, besideB;
    /** The map-drawn cave that stands in for this route's middle (places.json "grid", C-31), or null. */
    public GridCave grid;
    /** The door of the map-drawn cavern this passage ends at (endA or endB), or null: a route through the cave. */
    GridCave.Door door;
    /** How far over the low ground its mouth stands (places.json "climb"), for one high up a mountain. */
    double climb;
    /** No road leads to this cave's mouths (places.json "noRoad": a summit's pad, an island). */
    boolean lone;
    /** C-32: this surface end lay on a route that runs on past it, and opens beside that route instead (RouteNetwork.sideMouths). */
    boolean sideA, sideB;
    public boolean sideEnd(boolean atA) { return atA ? sideA : sideB; }
    /** A surface end's mouth {x, z}. */
    public double[] mouth(boolean atA) { return atA ? new double[]{ax, az} : new double[]{bx, bz}; }
    Tunnel(String name, String style, double halfWidth, double[][] poly, double ax, double az, double bx, double bz) {
        this.name = name; this.style = style; this.halfWidth = halfWidth;
        this.px = poly[0]; this.pz = poly[1]; this.ps = poly[2];
        this.ax = ax; this.az = az; this.bx = bx; this.bz = bz;
    }
    public double length() { return ps[ps.length - 1]; }

    /**
     * Run the route straight on from one end to (tx, tz), a point every ~16 blocks, and make that its entrance. Only while
     * the places are parsed, before anything has used the polyline (C-11: a mouth moved out to the landmark pad it opens
     * onto).
     */
    void extendEnd(boolean atA, double tx, double tz) {
        int n = px.length;
        double ex = atA ? px[0] : px[n - 1], ez = atA ? pz[0] : pz[n - 1];
        int k = Math.max(1, (int) Math.ceil(Math.hypot(tx - ex, tz - ez) / 16));
        double[] nx = new double[n + k], nz = new double[n + k];
        for (int i = 0; i < n; i++) { nx[atA ? i + k : i] = px[i]; nz[atA ? i + k : i] = pz[i]; }
        for (int j = 1; j <= k; j++) {
            double f = (double) j / k, x = ex + (tx - ex) * f, z = ez + (tz - ez) * f;
            int i = atA ? k - j : n - 1 + j;
            nx[i] = x; nz[i] = z;
        }
        double[] ns = new double[n + k];
        for (int i = 1; i < n + k; i++) ns[i] = ns[i - 1] + Math.hypot(nx[i] - nx[i - 1], nz[i] - nz[i - 1]);
        px = nx; pz = nz; ps = ns;
        if (atA) { ax = tx; az = tz; } else { bx = tx; bz = tz; }
    }
    /**
     * Run the route on from one end along a path {px, pz, ...} that starts at that end, and end it there. Only while the
     * places are parsed, before anything has used the polyline (P-11: on into its cavern's middle).
     */
    void extendAlong(boolean atA, double[][] path) {
        int n = px.length, k = path[0].length - 1;
        double[] nx = new double[n + k], nz = new double[n + k];
        for (int i = 0; i < n; i++) { nx[atA ? i + k : i] = px[i]; nz[atA ? i + k : i] = pz[i]; }
        for (int j = 1; j <= k; j++) {
            int i = atA ? k - j : n - 1 + j;
            nx[i] = path[0][j]; nz[i] = path[1][j];
        }
        double[] ns = new double[n + k];
        for (int i = 1; i < n + k; i++) ns[i] = ns[i - 1] + Math.hypot(nx[i] - nx[i - 1], nz[i] - nz[i - 1]);
        px = nx; pz = nz; ps = ns;
        if (atA) { ax = path[0][k]; az = path[1][k]; } else { bx = path[0][k]; bz = path[1][k]; }
    }
    /** Cut the route's end off at arc length s and make that its entrance (Caves.placeMouths), before its floor is worked out. */
    void trimEnd(boolean atA, double s) {
        double[] q = pointAt(s);
        List<double[]> keep = new ArrayList<>();
        if (atA) keep.add(q);
        for (int i = 0; i < px.length; i++) if (atA ? ps[i] > s + 0.5 : ps[i] < s - 0.5) keep.add(new double[]{px[i], pz[i]});
        if (!atA) keep.add(q);
        int n = keep.size();
        px = new double[n]; pz = new double[n]; ps = new double[n];
        for (int i = 0; i < n; i++) {
            px[i] = keep.get(i)[0]; pz[i] = keep.get(i)[1];
            ps[i] = i == 0 ? 0 : ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
        }
        if (atA) { ax = q[0]; az = q[1]; } else { bx = q[0]; bz = q[1]; }
        ground = null; profile = null; floorA = floorB = rampA = rampB = rockA = rockB = null;
    }
    /** Whether (x, z), a road node anchored to this route, belongs to mouth A (the nearer end) rather than B. */
    boolean nearerA(double x, double z) { return Math.hypot(x - ax, z - az) <= Math.hypot(x - bx, z - bz); }

    public boolean isCave() { return cave; }
    /** Whether arc length s is within `d` blocks of a surface mouth (an end that isn't inside a cavern). */
    public boolean nearSurfaceEnd(double s, double d) { return endA == null && s < d || endB == null && length() - s < d; }
    public double halfWidth() { return halfWidth; }
    /** Whether the start (a) or the end of the route opens at the surface (not inside a cavern). */
    public boolean surfaceEnd(boolean a) { return a ? endA == null : endB == null; }
    /** The centreline point at arc length s and the unit direction there: {x, z, dx, dz}. */
    public double[] pointAt(double s) {
        int i = 0;
        while (i < ps.length - 2 && ps[i + 1] < s) i++;
        double seg = Math.max(1e-9, ps[i + 1] - ps[i]), f = Math.max(0, Math.min(1, (s - ps[i]) / seg));
        double dx = px[i + 1] - px[i], dz = pz[i + 1] - pz[i], len = Math.max(1e-9, Math.hypot(dx, dz));
        return new double[]{px[i] + dx * f, pz[i] + dz * f, dx / len, dz / len};
    }
}
