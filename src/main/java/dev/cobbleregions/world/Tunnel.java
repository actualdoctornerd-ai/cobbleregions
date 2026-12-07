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
    final double halfWidth;
    final double[] px, pz, ps; // polyline and arc length
    final double ax, az, bx, bz; // entrances (first/last E cell centres)
    volatile Double floorA, floorB;
    Cavern endA, endB; // a tunnel may end inside a cavern instead of at a surface entrance
    Double[] ground;   // natural ground at each polyline point (lazy), to keep the tunnel underground
    /** A cave route (not a ridge bore under a road): its surface ends get a mound with an arched mouth (see column). */
    boolean cave;
    /** Per surface end (lazy): how far the floor ramps from the mouth down to its covered depth (see rampLength). */
    volatile Double rampA, rampB;
    /** A cave route's grade-limited floor every ~FLOOR_STEP blocks (lazy, see floorProfile). */
    volatile double[] profile;
    /** Prototype (C-04): natural chambers open round this cave route's middle stretch (see hall). */
    boolean natural;
    /** The Cobblemon ruins this cave's grottos get instead of its style's (places.json "ruin"), or null. */
    public String ruin;
    Tunnel(String name, String style, double halfWidth, double[][] poly, double ax, double az, double bx, double bz) {
        this.name = name; this.style = style; this.halfWidth = halfWidth;
        this.px = poly[0]; this.pz = poly[1]; this.ps = poly[2];
        this.ax = ax; this.az = az; this.bx = bx; this.bz = bz;
    }
    public double length() { return ps[ps.length - 1]; }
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
