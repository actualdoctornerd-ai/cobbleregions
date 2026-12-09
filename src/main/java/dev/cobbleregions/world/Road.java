package dev.cobbleregions.world;

import static dev.cobbleregions.util.Noise.smoothstep;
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

public final class Road {
    public final String name;
    final double halfWidth;
    public final String surface;
    double[] nx, nz;            // control nodes (these and the line are final once the mouths are placed; see extendEnd)
    Object[] nodeAnchor;  // Town (height = town level), Tunnel (entrance), or null
    double[] px, pz, pt;  // smoothed polyline, pt = position along nodes (fractional index)
    Double[] nodeHeight;
    Road(String name, double halfWidth, String surface, double[] nx, double[] nz, Object[] anchor, double[][] poly) {
        this.name = name; this.halfWidth = halfWidth; this.surface = surface;
        this.nx = nx; this.nz = nz; this.nodeAnchor = anchor;
        this.px = poly[0]; this.pz = poly[1]; this.pt = poly[2];
        this.nodeHeight = new Double[nx.length];
        this.ps = new double[px.length];
        double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < px.length; i++) {
            if (i > 0) ps[i] = ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
            minX = Math.min(minX, px[i]); maxX = Math.max(maxX, px[i]); minZ = Math.min(minZ, pz[i]); maxZ = Math.max(maxZ, pz[i]);
        }
        this.minX = minX; this.minZ = minZ; this.maxX = maxX; this.maxZ = maxZ;
    }
    double[] ps;                          // arc length at each polyline point
    public volatile double padS = Double.NaN;   // arc length of the route's Pokemon Center pad, if any
    /** Road grade every {@link #profileStep} blocks along the route (smoothed, grade-limited), once estimated. */
    volatile double[] profile;
    double profileStep;
    double[] depth; // |grade - natural ground| per profile sample
    /** A bridge route by design (atlas "bridge": Route 12's boardwalk, Cycling Road, Nugget Bridge): crosses the sea on a deck. */
    public boolean bridgeRoute;
    /** Stretches over open sea on an ordinary route {start s, end s}: a Surf gap, no road is built there. */
    volatile double[][] seaGaps = new double[0][];
    public boolean seaGapAt(double s) {
        for (double[] g : seaGaps) { if (s < g[0]) return false; if (s <= g[1]) return true; }
        return false;
    }
    /** Bridge spans {start s, end s, style (1 wood, 2 stone), deepest drop}, sorted by start. */
    volatile double[][] spans = new double[0][];
    /** The ground the profile was planned over (one sample per profileStep), for the probe's report. */
    volatile double[] plannedGround;
    /** The bridge span at arc length s, or null. */
    public double[] spanAt(double s) {
        for (double[] sp : spans) { if (s < sp[0]) return null; if (s <= sp[1]) return sp; }
        return null;
    }
    public double[][] spans() { return spans; }
    /** Short tunnels through ridges {start s, end s} and their passages (profile() fills both). */
    volatile double[][] bores = new double[0][];
    volatile Tunnel[] boreTunnels = new Tunnel[0];
    int boreAt(double s) { double[][] b = bores; for (int i = 0; i < b.length; i++) if (s >= b[i][0] && s <= b[i][1]) return i; return -1; }
    double minX, minZ, maxX, maxZ;        // bounding box of the centre line

    /**
     * Run the road on from one end along `path` ({x, z} points, the nearest first) and end it there, the end's anchor with
     * it. Only before anything has used its profile (Caves.slideMouths). Returns the blocks added; with atStart every arc
     * length on the road grows by that much.
     */
    double extendEnd(boolean atStart, List<double[]> path) {
        int n = px.length, k = path.size(), m = nx.length;
        double[] x = new double[n + k], z = new double[n + k], t = new double[n + k];
        for (int i = 0; i < n; i++) { int j = atStart ? i + k : i; x[j] = px[i]; z[j] = pz[i]; t[j] = pt[i] + (atStart ? 1 : 0); }
        for (int i = 0; i < k; i++) {
            int j = atStart ? k - 1 - i : n + i;
            double f = (i + 1.0) / k;
            x[j] = path.get(i)[0]; z[j] = path.get(i)[1]; t[j] = atStart ? 1 - f : m - 1 + f;
        }
        double[] ax = new double[m + 1], az = new double[m + 1];
        Object[] an = new Object[m + 1];
        System.arraycopy(nx, 0, ax, atStart ? 1 : 0, m);
        System.arraycopy(nz, 0, az, atStart ? 1 : 0, m);
        System.arraycopy(nodeAnchor, 0, an, atStart ? 1 : 0, m);
        int end = atStart ? 0 : m, was = atStart ? 1 : m - 1;
        ax[end] = path.get(k - 1)[0]; az[end] = path.get(k - 1)[1];
        an[end] = an[was]; an[was] = null;
        px = x; pz = z; pt = t; nx = ax; nz = az; nodeAnchor = an;
        nodeHeight = new Double[m + 1];
        double before = length();
        ps = new double[n + k];
        for (int i = 0; i < n + k; i++) {
            if (i > 0) ps[i] = ps[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
            minX = Math.min(minX, x[i]); maxX = Math.max(maxX, x[i]); minZ = Math.min(minZ, z[i]); maxZ = Math.max(maxZ, z[i]);
        }
        turnS = null; profile = null;
        return length() - before;
    }

    public double halfWidth() { return halfWidth; }
    /** What each end is anchored to (Town, Tunnel, LandPad, Junction or none), for audits. */
    public String endKinds() {
        Object a = nodeAnchor[0], b = nodeAnchor[nodeAnchor.length - 1];
        return (a == null ? "free" : a.getClass().getSimpleName()) + "/" + (b == null ? "free" : b.getClass().getSimpleName());
    }
    /** Half width at arc length s: narrows towards each end that runs into a town. */
    public double halfWidthAt(double s) {
        double min = Math.min(halfWidth, TOWN_HALF_WIDTH), f = 1;
        if (startTown() != null) f = Math.min(f, smoothstep(0, TOWN_TAPER, s));
        if (endTown() != null) f = Math.min(f, smoothstep(0, TOWN_TAPER, length() - s));
        double w = min + (halfWidth - min) * f;
        for (double t : turns()) w = Math.max(w, halfWidth + SWITCHBACK_WIDEN * (1 - smoothstep(SWITCHBACK_LANDING, SWITCHBACK_LANDING + 14, Math.abs(s - t))));
        return w;
    }
    volatile double[] turnS;
    /** Arc lengths of the switchback turns (midway between each pinned entry/exit pair, or the single turn point). */
    double[] turns() {
        double[] t = turnS;
        if (t != null) return t;
        List<Double> out = new ArrayList<>();
        for (int i = 0; i < nodeAnchor.length; i++) {
            if (!isTurn(nodeAnchor[i])) continue;
            if (i + 1 < nodeAnchor.length && isTurn(nodeAnchor[i + 1])) { out.add((nodeArc(this, i) + nodeArc(this, i + 1)) / 2); i++; }
            else out.add(nodeArc(this, i));
        }
        t = out.stream().mapToDouble(Double::doubleValue).toArray();
        turnS = t;
        return t;
    }
    static boolean isTurn(Object a) { return "switchback".equals(a) || "descent".equals(a); }
    public double length() { return ps[ps.length - 1]; }
    public Town startTown() { return nodeAnchor.length > 0 && nodeAnchor[0] instanceof Town t ? t : null; }
    public Town endTown() { return nodeAnchor.length > 0 && nodeAnchor[nodeAnchor.length - 1] instanceof Town t ? t : null; }
    /** True if the centre line comes within `margin` blocks of the box. */
    public boolean near(double x0, double z0, double x1, double z1, double margin) {
        return maxX >= x0 - margin && minX <= x1 + margin && maxZ >= z0 - margin && minZ <= z1 + margin;
    }
    /** {x, z, tx, tz} at arc length s (tangent normalised). */
    public double[] at(double s) {
        s = Math.max(0, Math.min(length(), s));
        int lo = 0, hi = ps.length - 1;
        while (hi - lo > 1) { int mid = (lo + hi) >>> 1; if (ps[mid] <= s) lo = mid; else hi = mid; }
        double L = ps[hi] - ps[lo], t = L > 0 ? (s - ps[lo]) / L : 0;
        double dx = px[hi] - px[lo], dz = pz[hi] - pz[lo], d = Math.hypot(dx, dz);
        if (d < 1e-9) { dx = 1; dz = 0; d = 1; }
        return new double[]{px[lo] + (px[hi] - px[lo]) * t, pz[lo] + (pz[hi] - pz[lo]) * t, dx / d, dz / d};
    }
}
