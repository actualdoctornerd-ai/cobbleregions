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

/** Part of {@link Places}: see the class comment there. */
public final class Pads {
    private final Places host;

    Pads(Places host) { this.host = host; }

    /** Block box {minX, minZ, maxX, maxZ} of a landmark pad's whole group, blend ring included, or null. */
    /** Whether (x, z) is on a landmark pad's level disc or within `extra` blocks of it (no trees start there). */
    public boolean nearLandPad(double x, double z, double extra) {
        for (LandPad o : host.landPads) for (double[] c : o.circles) if (Math.hypot(x - c[0], z - c[1]) <= c[2] + extra) return true;
        return false;
    }

    public int[] landPadArea(String landmarkName) {
        LandPad lp = null;
        for (Landmark l : host.landmarks) if (l.name().equals(landmarkName)) lp = l.pad();
        if (lp == null) return null;
        double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        for (LandPad o : host.landPads) if (o.group.equals(lp.group)) for (double[] c : o.circles) {
            double r = c[2] + o.blend;
            x0 = Math.min(x0, c[0] - r); z0 = Math.min(z0, c[1] - r); x1 = Math.max(x1, c[0] + r); z1 = Math.max(z1, c[1] + r);
        }
        return new int[]{(int) x0, (int) z0, (int) x1, (int) z1};
    }

    /**
     * A pad's level: the shaped road surface at the road point beside it (the final ground there: profile, lifting, ridge
     * cuts, corridors of other roads and towns), not the bare profile, so the pad never sits blocks below or above its road.
     */
    public double padLevel(Pad pd) {
        Double v = pd.level;
        if (v != null) return v;
        double[] q = pd.road.at(pd.s);
        double prof = host.roadHeightAt(pd.road, pd.s), lv = prof;
        NO_PADS.set(true);
        try {
            Column c = host.column((int) Math.floor(q[0]), (int) Math.floor(q[1]));
            // not where the road dives into a tunnel (Route 5's Underground Path by Saffron): the shaped ground there is the
            // cutting down to the passage, 13 blocks under the land the gatehouse beside it stands on
            boolean bore = c.tunnel() != null && c.tunnelD() < 12;
            if (c.flatW() >= 0.999 && !c.onBridge() && !c.hasWater() && !bore) lv = c.flatH();
        } finally { NO_PADS.set(false); }
        if (host.estimator != null) {
            pd.level = lv;
            CobbleRegions.LOG.info("[Cobble Regions] {}: Pokemon Center pad at road level {} (profile {}, {} apart)", pd.road.name,
                    String.format("%.1f", lv), String.format("%.1f", prof), String.format("%.1f", Math.abs(lv - prof)));
        }
        return lv;
    }

    /**
     * A city gatehouse's levelled lot beside its route (centre `off` blocks from the road's centre line): shaped like a
     * Pokemon Center pad, at the shaped road surface beside it, so the gatehouse stands at the road's level with the
     * ground blended round it instead of on the natural slope (gatehouses floated on dirt plinths beside city exits).
     */
    public Pad addGatePad(Road r, double s, int side, double off, double radius) {
        double[] q = r.at(s);
        Pad p = new Pad(r, q[0] - q[3] * side * off, q[1] + q[2] * side * off, s, radius, side, true);
        host.pads.add(p);
        int i = host.pads.size() - 1;
        double m = radius + PAD_BLEND_MAX + 2;
        host.addArea(new int[]{6, i, -1}, host.col(p.x - m), host.row(p.z - m), host.col(p.x + m), host.row(p.z + m));
        return p;
    }

    /** Adds a pad on `side` of the road at arc length s, its centre PAD_OFFSET blocks beyond the road edge. */
    public Pad addPad(Road r, double s, int side) { return addPad(r, s, side, PAD_OFFSET, PAD_RADIUS, null); }

    /**
     * Adds a pad of `radius` on `side` of the road at arc length s, its centre `off` blocks beyond the road edge
     * (RoutePads.besideRoad), for the roadside building `building` (null: a route Pokemon Center).
     */
    public Pad addPad(Road r, double s, int side, double off, double radius, String building) {
        double[] c = RoutePads.besideRoad(r, s, side, off);
        Pad p = new Pad(r, c[0], c[1], s, radius, side, false, building);
        host.pads.add(p);
        int i = host.pads.size() - 1;
        double m = radius + PAD_BLEND_MAX + 2;
        host.addArea(new int[]{6, i, -1}, host.col(p.x - m), host.row(p.z - m), host.col(p.x + m), host.row(p.z + m));
        return p;
    }

    /**
     * How much a roadside pad on `side` at arc length s would have to move the natural ground (R-05): the largest
     * difference between the ground at the road there (about the pad's level) and the natural ground over the pad's disc (centre,
     * half radius and rim, 8 directions). NaN while the terrain isn't known.
     */
    public double padRelief(Road r, double s, int side) { return padRelief(r, s, side, false); }

    /**
     * padRelief, from the natural height at the nearest 8-block grid node of each point (one height estimate each, not
     * four). `quick` looks only at the centre and four rim points: the cheap first pass over a route's sites, so only
     * the most promising few get the full 8-direction, two-ring look (R-05 startup cost).
     */
    public double padRelief(Road r, double s, int side, boolean quick) { return padRelief(r, s, side, quick, PAD_OFFSET, PAD_RADIUS); }

    /** padRelief for a pad of `radius` whose centre stands `padOff` blocks beyond the road edge (a roadside building, T-44). */
    public double padRelief(Road r, double s, int side, boolean quick, double padOff, double radius) {
        if (host.estimator == null) return Double.NaN;
        double[] q = r.at(s);
        double[] c = RoutePads.besideRoad(r, s, side, padOff);
        double cx = c[0], cz = c[1];
        // the natural ground at the road point stands in for the road's grade there (the profile of every route, computed at
        // startup for this, took minutes)
        int road = (int) naturalNode(q[0], q[1], Integer.MIN_VALUE);
        // The full look measures from the road's own grade, which is what the pad is levelled to (padLevel): on a
        // switchback climb the road stands ~30 blocks off the natural ground beside it, and a site scored "1 block of
        // relief" against the natural ground pushed a 30-block pillar out of the slope (R-10, Route 26-27). The quick
        // pass keeps the natural ground (no road profile needed for every site).
        double lv = Math.max(host.seaLevel(), quick ? road : host.roadHeightAt(r, s)), worst = Math.abs(Math.max(host.seaLevel(), naturalNode(cx, cz, road)) - lv);
        for (double rad : quick ? new double[]{radius} : new double[]{radius / 2, radius})
            for (int k = 0; k < 8; k += quick ? 2 : 1) {
                double a = k * Math.PI / 4;
                worst = Math.max(worst, Math.abs(Math.max(host.seaLevel(), naturalNode(cx + Math.cos(a) * rad, cz + Math.sin(a) * rad, road)) - lv));
            }
        return worst;
    }

    /**
     * The natural height at the 8-block grid node nearest (x, z), for scoring pad sites only: scanned from 40 blocks
     * above `hint` (the ground at the road) instead of from the world top, and kept in its own cache so it never stands
     * in for the full-scan heights the rest of the planning uses. MIN_VALUE: the full scan (shared cache).
     */
    double naturalNode(double x, double z, int hint) {
        long gx = Math.round(x / 8) * 8, gz = Math.round(z / 8) * 8;
        if (hint == Integer.MIN_VALUE) return host.estimate(gx, gz);
        HeightEstimator e = host.estimator;
        if (e == null) return 64;
        long key = (gx << 32) ^ (gz & 0xFFFFFFFFL);
        Integer h = host.padSiteHeights.get(key);
        if (h == null) { h = e.surface((int) gx, (int) gz, hint); host.padSiteHeights.put(key, h); }
        return h;
    }

    /** A levelled pad added once the terrain is known (gen/SetPieces); the caller has the index rebuilt (setEstimator does). */
    public LandPad addLandPad(String group, double x, double z, double radius, double blend) {
        LandPad lp = new LandPad(group, new double[][]{{x, z, radius}}, blend);
        host.landPads.add(lp);
        return lp;
    }

    /** A landmark pad's level set by its planner (instead of the natural ground's median under it). */
    public void setLandPadHeight(LandPad lp, int y) { host.padHeights.put(lp.group, y); }

    /**
     * A landmark pad's height (first air block, like a town's): the median natural ground over its discs (centre and a
     * ring at 60% of the radius), shared by its group, never below sea level + 2. By a round lake it is the lake's bank:
     * a lookout moved to the Lake of Rage's shore stood on the low natural ground, a pit in the bank over it (G-14).
     */
    public int landPadHeight(LandPad lp) {
        Integer h = host.padHeights.get(lp.group);
        if (h != null) return h;
        List<Integer> hs = new ArrayList<>();
        for (LandPad o : host.landPads) {
            if (!o.group.equals(lp.group)) continue;
            for (double[] c : o.circles) {
                hs.add(host.waterWork.banked(c[0], c[1], host.estimate(c[0], c[1])));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    double hx = c[0] + Math.cos(a) * c[2] * 0.6, hz = c[1] + Math.sin(a) * c[2] * 0.6;
                    hs.add(host.waterWork.banked(hx, hz, host.estimate(hx, hz)));
                }
            }
        }
        hs.sort(Integer::compare);
        int v = Math.max(host.seaLevel() + 2, hs.get(hs.size() / 2));
        if (host.estimator != null) host.padHeights.put(lp.group, v);
        return v;
    }
}
