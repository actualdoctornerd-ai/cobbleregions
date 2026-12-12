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

/** Part of {@link Places}: see the class comment there. */
public final class Caves {
    private final Places host;

    Caves(Places host) { this.host = host; }

    /**
     * Whether (x, z) is on a cave mouth's level approach or within `extra` blocks of it (or of the mouth itself), so no
     * tree grows there: a mangrove rooted in the Whirl Islands entrance stood in the mouth like a step, and an oak grew
     * ten blocks into the open cut of the Dark Cave entrance.
     */
    static final double MOUTH_CUT = 32; // how far into a mouth the cut may still be open to the sky

    public boolean nearCaveMouth(double x, double z, double extra) {
        if (host.estimator == null) return false;
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? t.endA : t.endB) != null) continue;
                double[] m = mouthDir(t, end == 0);
                if (Math.hypot(x - m[0], z - m[1]) > MAX_APRON + APRON_FADE + t.halfWidth + APRON_SIDE + extra) continue;
                double ahead = (x - m[0]) * m[2] + (z - m[1]) * m[3];
                double lat = Math.abs((x - m[0]) * m[3] - (z - m[1]) * m[2]);
                if (ahead >= -MOUTH_CUT - extra && ahead <= apronLength(t, end == 0) + APRON_FADE + extra
                        && lat <= t.halfWidth + APRON_SIDE + extra) return true;
            }
        }
        return false;
    }

    /** Blocks from (x, z) to the nearest cell that isn't part of the cavern (0 outside it). */
    double insideCavern(Cavern cv, double x, double z) {
        int c0 = host.col(x), r0 = host.row(z);
        if (r0 < 0 || c0 < 0 || r0 >= host.lm.rows || c0 >= host.lm.cols || !cv.member[r0 * host.lm.cols + c0]) return 0;
        if (cv.round > 0) return Math.max(0, roundRadius(cv, x, z) - Math.hypot(x - cv.cx, z - cv.cz));
        double best = 3.0 * host.lm.cell;
        for (int dr = -2; dr <= 2; dr++) for (int dc = -2; dc <= 2; dc++) {
            int r = r0 + dr, c = c0 + dc;
            boolean in = r >= 0 && c >= 0 && r < host.lm.rows && c < host.lm.cols && cv.member[r * host.lm.cols + c];
            if (in) continue;
            double x0 = host.lm.originX + (double) c * host.lm.cell, z0 = host.lm.originZ + (double) r * host.lm.cell;
            double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + host.lm.cell));
            double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + host.lm.cell));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return best;
    }

    /** A round cave's radius in the direction of (x, z): its wall wanders a few blocks. */
    static double roundRadius(Cavern cv, double x, double z) {
        double a = Math.atan2(z - cv.cz, x - cv.cx);
        int h = cv.name.hashCode();
        return cv.round * (1 + 0.05 * Math.sin(3 * a + (h & 7)) + 0.03 * Math.sin(7 * a + ((h >> 3) & 7)));
    }

    /** How far inside a round cave's edge its passage comes out (C-24), and the radius of the dry shore there. */
    static final double ROUND_SHORE = 20, ROUND_LANDING = 22;
    /** The small islands round the middle one: how many, and their radii. */
    static final int ROUND_ISLANDS = 9;
    static final double ROUND_ISLE_MIN = 5, ROUND_ISLE_MAX = 10;

    /**
     * C-24: a round cave's {floor, roof} at (x, z), or null outside it: a squashed sphere, the dome `height` blocks high
     * over the dry level and the lake's bowl `pool` blocks deep under it. Dry: the middle island (`island` blocks in radius),
     * small islands scattered round it, and the shore where the passage comes in.
     */
    double[] roundCave(Cavern cv, double x, double z) {
        double d = Math.hypot(x - cv.cx, z - cv.cz), u = d / roundRadius(cv, x, z);
        if (u >= 1) return null;
        double base = Math.floor(cavernFloor(cv)), dome = Math.sqrt(1 - u * u);
        double roof = base + 2 + cv.height * dome + 1.5 * edgeNoise(x, z, 43) * smoothstep(0, 0.3, 1 - u);
        double up = Math.max(island(d, cv.island), 0);
        if (!Double.isNaN(cv.inX)) up = Math.max(up, island(Math.hypot(x - cv.inX, z - cv.inZ), ROUND_LANDING));
        for (int i = 0; i < ROUND_ISLANDS; i++) {
            double[] isle = roundIsle(cv, i);
            up = Math.max(up, island(Math.hypot(x - isle[0], z - isle[1]) + 2 * edgeNoise(x, z, 9), isle[2]));
        }
        double bowl = cv.pool * Math.min(1, dome * 1.1);
        double floor = Math.round(base - bowl * (1 - up) );
        return new double[]{Math.max(floor, host.estimator == null ? -54 : host.estimator.minY() + 8), roof};
    }

    /** A round cave's small island i: {x, z, radius}. */
    static double[] roundIsle(Cavern cv, int i) {
        long k = (cv.name.hashCode() * 31L + i) * 0x9E3779B97F4A7C15L;
        k ^= k >>> 31; k *= 0xBF58476D1CE4E5B9L; k ^= k >>> 29;
        double u1 = (k & 0xffff) / 65536.0, u2 = (k >>> 16 & 0xffff) / 65536.0, u3 = (k >>> 32 & 0xffff) / 65536.0;
        double a = (i + 0.2 + 0.6 * u1) * Math.PI * 2 / ROUND_ISLANDS, r = cv.round * (0.36 + 0.42 * u2);
        return new double[]{cv.cx + Math.cos(a) * r, cv.cz + Math.sin(a) * r, ROUND_ISLE_MIN + (ROUND_ISLE_MAX - ROUND_ISLE_MIN) * u3};
    }

    /** 1 on an island of radius r, sloping to 0 over the water beside it. */
    private static double island(double d, double r) { return 1 - smoothstep(r, r + 10 + r * 0.4, d); }

    /** Cavern floor: `depth` below the natural ground at its centre (never into the bottom 10 blocks of the world). */

    public double cavernFloor(Cavern cv) {
        if (cv.grid != null) {   // C-31: the floor of the door the passage comes in by
            cv.grid.settle(host);
            return cv.grid.known() ? cv.grid.doorY(cv.door) : 40;
        }
        Double f = cv.floor;
        if (f == null) {
            HeightEstimator e = host.estimator;
            int bottom = e == null ? -54 : e.minY() + 10;
            // under a lake: below its bed (C-02); under a road: below its grade (C-09, the Underground Path under Route 5–6),
            // but not a road whose grade rests on this floor (R-11, restingOn)
            double g = Math.min(host.estimate(cv.cx, cv.cz), host.waterWork.lakeBed(cv.cx, cv.cz));
            if (e != null) g = Math.min(g, roadsOver(0, cv.cx, cv.cz, restingOn(cv)));
            f = Math.max(bottom, g - cv.depth);
            if (e != null) cv.floor = f;   // before the terrain is known the estimate is a placeholder: don't keep it
        }
        return f;
    }

    /** Dev: each cave route's centre line every `step` blocks as "x,z,floor" (-Dcobbleregions.tunnelLog). */
    public List<String> describeTunnels(double step) {
        List<String> out = new ArrayList<>();
        for (Tunnel t : host.tunnels) {
            StringBuilder sb = new StringBuilder(t.name).append(" hw ").append(t.halfWidth).append(':');
            for (double s = 0; s <= t.length(); s += step) {
                int i = 0;
                while (i < t.ps.length - 2 && t.ps[i + 1] < s) i++;
                double f = t.ps[i + 1] - t.ps[i] <= 0 ? 0 : (s - t.ps[i]) / (t.ps[i + 1] - t.ps[i]);
                sb.append(String.format(" %d,%d,%d", (int) (t.px[i] + (t.px[i + 1] - t.px[i]) * f), (int) (t.pz[i] + (t.pz[i + 1] - t.pz[i]) * f), (int) Math.floor(tunnelFloor(t, s))));
            }
            out.add(sb.toString());
            // Thin cover: where the natural ground stands less than 7 blocks over the arch (a cut opens to the sky), with the
            // ground the floor was worked out from (sampled at the polyline points and interpolated) beside the exact one.
            if (t.cave) {
                StringBuilder thin = new StringBuilder();
                int runs = 0;
                for (double s = 0; s <= t.length() && runs < 12; s += step) {
                    int i = 0;
                    while (i < t.ps.length - 2 && t.ps[i + 1] < s) i++;
                    double f = t.ps[i + 1] - t.ps[i] <= 0 ? 0 : (s - t.ps[i]) / (t.ps[i + 1] - t.ps[i]);
                    double x = t.px[i] + (t.px[i + 1] - t.px[i]) * f, z = t.pz[i] + (t.pz[i + 1] - t.pz[i]) * f;
                    double fl = Math.floor(tunnelFloor(t, s)), g = host.estimate(x, z);
                    if (g - (fl + TUNNEL_ARCH) >= 7 || Math.min(s, t.length() - s) < 40) continue;
                    thin.append(String.format(" [s %.0f at %d,%d: floor %.0f, ground %.0f, sampled %.0f]", s, (int) x, (int) z, fl, g, tunnelGround(t, s)));
                    runs++;
                }
                if (thin.length() > 0) out.add(t.name + " thin cover (polyline " + t.px.length + " points):" + thin);
            }
            // Roads that meet this route: where each is pinned, and the height its grade actually has there.
            for (Road r : host.roads) for (int i = 0; i < r.nx.length; i++) {
                if (r.nodeAnchor[i] != t) continue;
                double s = i == 0 ? 0 : i == r.nx.length - 1 ? r.length() : nodeArc(r, i);
                out.add(String.format("%s mouth road %s node %d/%d at %d,%d: pinned %.1f, grade %.1f", t.name, r.name, i, r.nx.length - 1,
                        (int) r.nx[i], (int) r.nz[i], host.rawNode(r, i), host.roadHeightAt(r, s)));
                double[] q0 = r.at(s);
                double bestS = 0, bestD = Double.MAX_VALUE;
                for (double u = 0; u <= r.length(); u += 1) { double[] q = r.at(u); double dd = Math.hypot(q[0] - r.nx[i], q[1] - r.nz[i]); if (dd < bestD) { bestD = dd; bestS = u; } }
                out.add(String.format("   s %.0f lands at %d,%d; nearest point to the node s %.0f (%.1f away), grade there %.1f, span %s",
                        s, (int) q0[0], (int) q0[1], bestS, bestD, host.roadHeightAt(r, bestS), java.util.Arrays.toString(r.spanAt(bestS))));
                StringBuilder g = new StringBuilder("   grade around it (s-48..s+48 step 8):");
                for (double d = -48; d <= 48; d += 8) if (s + d >= 0 && s + d <= r.length()) g.append(String.format(" %.0f", host.roadHeightAt(r, s + d)));
                out.add(g.toString());
            }
        }
        for (Tunnel t : host.tunnels) if (t.cave) for (int end = 0; end < 2; end++) {
            if ((end == 0 ? t.endA : t.endB) != null) continue;
            // how the mouth's floor was set, and the natural ground round it (r 24 and 48: min / median / max)
            StringBuilder why = new StringBuilder();
            double floor = Math.floor(tunnelFloor(t, end == 0 ? 0 : t.length()));
            mouthFloor(t, end == 0, why);
            double mx = end == 0 ? t.ax : t.bx, mz = end == 0 ? t.az : t.bz;
            StringBuilder ring = new StringBuilder();
            for (double rr : new double[]{24, 48}) {
                double[] g = new double[16];
                for (int k = 0; k < 16; k++) g[k] = host.estimate(mx + rr * Math.cos(k * Math.PI / 8), mz + rr * Math.sin(k * Math.PI / 8));
                java.util.Arrays.sort(g);
                ring.append(String.format(" r%.0f %.0f/%.0f/%.0f", rr, g[0], g[8], g[15]));
            }
            double[] m = mouthDir(t, end == 0);
            ring.append("; ahead");
            for (double s = 0; s <= MAX_APRON + WAY_OUT; s += 6) ring.append(String.format(" %.0f", placeGround(mx + m[2] * s, mz + m[3] * s)));
            out.add(String.format("%s mouth %s at %d,%d: floor %.0f;%s; natural ring%s", t.name, end == 0 ? "A" : "B", (int) mx, (int) mz, floor, why, ring));
            boolean met = false;
            for (Road r : host.roads) for (Object a : r.nodeAnchor) met |= a == t;
            if (!met) out.add(String.format("%s mouth %s: no road anchored to this route", t.name, end == 0 ? "A" : "B"));
        }
        return out;
    }

    /**
     * Tunnel floor: at each entrance the ground there (a landmark's levelled pad if the entrance is on one, so a cave route
     * up a mountain opens onto the site on its summit; otherwise the natural ground), sloping evenly between them. A cave
     * route's floor is read off its grade-limited profile (floorProfile) once the terrain is known.
     */
    double tunnelFloor(Tunnel t, double s) {
        if (!t.cave || host.estimator == null) return rawTunnelFloor(t, s);
        double[] p = t.profile;
        if (p == null) { p = floorProfile(t); t.profile = p; }
        int n = p.length - 1;
        double u = Math.max(0, Math.min(n, s / t.length() * n));
        int i = Math.min((int) u, n - 1);
        return p[i] + (p[i + 1] - p[i]) * (u - i);
    }

    /**
     * A cave route's floor every ~FLOOR_STEP blocks, walkable end to end: the raw floor (rawTunnelFloor) with every
     * stretch steeper than RAMP_GRADE shaved down (only ever lowered, so the cover over the passage stays), then held
     * within RAMP_GRADE of each end's floor, so it climbs out of a mouth and into a cavern at that grade too.
     */
    double[] floorProfile(Tunnel t) {
        double L = t.length();
        int n = Math.max(1, (int) Math.ceil(L / FLOOR_STEP));
        double h = L / n, g = RAMP_GRADE * h;
        double[] f = new double[n + 1];
        if (t.grid != null) {
            t.grid.settle(host);
            for (int i = 0; i <= n; i++) f[i] = t.grid.floor(t, i * h, endFloor(t, true), endFloor(t, false));
            return f;
        }
        for (int i = 0; i <= n; i++) f[i] = rawTunnelFloor(t, i * h);
        for (int i = 1; i <= n; i++) f[i] = Math.min(f[i], f[i - 1] + g);       // lower envelope: no stretch climbs faster than
        for (int i = n - 1; i >= 0; i--) f[i] = Math.min(f[i], f[i + 1] + g);   // RAMP_GRADE either way
        double a = endFloor(t, true), b = endFloor(t, false);
        // C-09: the climb into an end is as steep as it must be (up to CLIMB_GRADE) to keep the covered floor on the way.
        // At RAMP_GRADE Mt. Silver's entrance passage, 360 blocks short of a mouth 120 blocks up the mountain, was held
        // at Y 119 where it crosses Route 22–23's valley at Y 101: its arch stood in the open over the road.
        double ga = RAMP_GRADE, gb = RAMP_GRADE;
        for (int i = 1; i < n; i++) {
            double s = i * h;
            ga = Math.max(ga, (a - f[i] - COVER_SLACK) / s);
            gb = Math.max(gb, (b - f[i] - COVER_SLACK) / (L - s));
        }
        ga = Math.min(ga, CLIMB_GRADE); gb = Math.min(gb, CLIMB_GRADE);
        // C-27: never so gentle that the passage can't reach both its ends. A short passage up from a deep cavern was held
        // under its own mouth, which opened as a pit 23-30 blocks deep (Mt. Silver, Dragon's Den, Spear Pillar's path).
        double cap = Math.max(RAMP_GRADE, Math.abs(a - b) / Math.max(1, L));
        for (int i = 0; i <= n; i++) {
            double s = i * h;
            f[i] = Math.max(f[i], Math.max(a - ga * s, b - gb * (L - s)));
            f[i] = Math.min(f[i], Math.min(a + cap * s, b + cap * (L - s)));
        }
        return f;
    }

    /** The steepest climb into a cave route's end (see floorProfile): a block up every two, walkable. */
    static final double CLIMB_GRADE = 0.5;
    /** How far the floor may stand over its covered depth before the climb steepens: 3 blocks of rock over the arch. */
    static final double COVER_SLACK = Caves.TUNNEL_COVER - Caves.TUNNEL_ARCH - 3;

    /** Floor sample spacing along a cave route (blocks). */
    static final double FLOOR_STEP = 4;

    /**
     * The floor at one end: the cavern's floor, or the surface mouth's (mouthFloor). The floor profile always meets it
     * exactly, and it doesn't depend on the ground along the route, so a road's height at the mouth can use it.
     */
    double endFloor(Tunnel t, boolean atA) {
        Double f = atA ? t.floorA : t.floorB;
        if (f != null) return f;
        // Kept only once the terrain is known: an earlier call (a road's node height while the map loads) got the
        // placeholder estimate, 64, and every mouth asked that early stayed at Y 64 whatever the ground (Diglett's west
        // mouth on a hillside at 97 was buried under it).
        Cavern c = atA ? t.endA : t.endB;
        double v = c != null ? cavernFloor(c) : mouthFloor(t, atA);
        if (host.estimator != null) { if (atA) t.floorA = v; else t.floorB = v; }
        return v;
    }

    /** The floor before the grade limit: the line between the ends, waved, kept TUNNEL_COVER under the ground. */
    double rawTunnelFloor(Tunnel t, double s) {
        double a = endFloor(t, true), b = endFloor(t, false);
        double f = t.length() <= 0 ? 0 : Math.max(0, Math.min(1, s / t.length()));
        double base = a + (b - a) * f;
        // A cave route doesn't run dead level: gentle rises and dips (about +-7 blocks over a few hundred
        // blocks), fading out towards entrances and caverns. Under mountains it keeps this line instead of
        // following the surface.
        double ph = (t.name.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2;
        double wave = 5 * Math.sin(s / 190 * Math.PI * 2 + ph) + 2.5 * Math.sin(s / 77 * Math.PI * 2 + ph * 1.7);
        base += wave * smoothstep(0, 60, Math.min(s, t.length() - s));
        // Under flat land the straight line between entrances would be an open trench: keep at least
        // TUNNEL_COVER blocks of ground over the arch, ramping down from each surface entrance.
        double ground = tunnelGround(t, s);
        double ramp = t.cave
                ? Math.min(t.endA != null ? 1 : smoothstep(0, MOUTH_DIVE, s), t.endB != null ? 1 : smoothstep(0, MOUTH_DIVE, t.length() - s))
                : smoothstep(0, 40, Math.min(t.endA != null ? 1e9 : s, t.endB != null ? 1e9 : t.length() - s));
        return base * (1 - ramp) + Math.min(base, ground - TUNNEL_COVER) * ramp;
    }

    /**
     * A surface mouth's floor: mouthFloor(x, z), but never further above or below a town its road runs straight into than
     * that road can climb (TOWN_GRADE near the town, MAX_GRADE beyond), and within a walkable grade of a town or landmark
     * pad close by. These only ever lower it into the ground: a mouth stands at most MOUTH_SLACK over its own ground (it
     * was raised onto a ledge: Diglett's Cave by Pewter, 11 over the flat land). A mouth they lower deep into a hillside
     * runs on to the foot of the slope instead (placeMouths).
     */
    double mouthFloor(Tunnel t, boolean atA) { return mouthFloor(t, atA, null); }

    /** mouthFloor, noting in `why` (dev log, may be null) each clamp that moved it. */
    double mouthFloor(Tunnel t, boolean atA, StringBuilder why) {
        return mouthFloorAt(t, atA, atA ? t.ax : t.bx, atA ? t.az : t.bz, why);
    }

    /** mouthFloor for the end `atA` of t if it lay at (x, z) (placeMouths tries points out along its direction). */
    double mouthFloorAt(Tunnel t, boolean atA, double x, double z, StringBuilder why) {
        double ground = mouthFloor(x, z), f = ground;
        if (why != null) why.append(String.format(" ground %.0f", f));
        for (Road r : host.roads) for (int i = 0; i < r.nx.length; i++) {
            if (r.nodeAnchor[i] != t || t.nearerA(r.nx[i], r.nz[i]) != atA) continue;
            double si = i == 0 ? 0 : i == r.nx.length - 1 ? r.length() : nodeArc(r, i);
            for (int e : new int[]{0, r.nx.length - 1}) {
                if (e == i || !(r.nodeAnchor[e] instanceof Town tn)) continue;
                double L = Math.abs(si - (e == 0 ? 0 : r.length()));
                double reach = 0.9 * (TOWN_GRADE * Math.min(L, TOWN_EASE) + MAX_GRADE * Math.max(0, L - TOWN_EASE));
                double th = host.townShape.townHeight(tn), was = f;
                f = Math.max(th - reach, Math.min(th + reach, f));
                if (why != null && f != was) why.append(String.format(" -> %.0f (road %s to %s at %.0f, %.0f away)", f, r.name, tn.name, th, L));
            }
        }
        // P4: a mouth that opens onto a town or a landmark's pad (Victory Road beside the League's plateau) takes its height,
        // within a walkable grade over the gap, even if the mouth then sits cut into the hill.
        for (Town tn : host.towns) {
            if (tn.onWater) continue;
            double d = host.townShape.plateDistance(tn, x, z);   // to its level ground (not its map tiles: a village levels a disc round its middle)
            if (d > MOUTH_PLACE_REACH) continue;
            double th = host.townShape.townHeight(tn), reach = 2 + TOWN_GRADE * d, was = f;
            f = Math.max(th - reach, Math.min(th + reach, f));
            if (why != null && f != was) why.append(String.format(" -> %.0f (town %s at %.0f, %.0f away)", f, tn.name, th, d));
        }
        for (LandPad lp : host.landPads) {
            double d = Double.MAX_VALUE;
            for (double[] c : lp.circles) d = Math.min(d, Math.max(0, Math.hypot(x - c[0], z - c[1]) - c[2]));
            if (d > MOUTH_PLACE_REACH) continue;
            double ph = host.padWork.landPadHeight(lp), reach = 2 + TOWN_GRADE * d, was = f;
            f = Math.max(ph - reach, Math.min(ph + reach, f));
            if (why != null && f != was) why.append(String.format(" -> %.0f (pad %s at %.0f, %.0f away)", f, lp.group, ph, d));
        }
        // A mouth right beside its route takes the route's height: opening lower, its approach dug a pit into the road
        // (Meteor Falls on Route 114, playtest 2026-12-10).
        Road by = atA ? t.besideA : t.besideB;
        java.util.Set<Road> busy = RoadProfile.PROFILING.get();
        if (by != null && !busy.contains(by)) {
            double[] at = nearestOn(by, x, z);
            if (at[0] < BESIDE_REACH) {
                busy.add(by);
                try {
                    double rh = host.profileWork.roadHeightAt(by, at[1]), reach = TOWN_GRADE * Math.max(0, at[0] - by.halfWidth - 4), was = f;
                    f = Math.max(rh - reach, Math.min(rh + reach, f));
                    if (why != null && f != was) why.append(String.format(" -> %.0f (beside %s at %.0f)", f, by.name, rh));
                } finally { busy.remove(by); }
            }
        }
        if (f > ground + MOUTH_SLACK) {
            if (why != null) why.append(String.format(" -> %.0f (no higher than its ground + %.0f)", ground + MOUTH_SLACK, MOUTH_SLACK));
            f = ground + MOUTH_SLACK;
        }
        // Never below a river or lake beside it: Wayward Cave's mouth sat on a river bank 3-4 blocks under the water, so
        // its level approach stood in the river with a wall of water hanging beside it.
        double wet = Double.NEGATIVE_INFINITY;
        for (int a = 0; a < 16; a++) for (double rr = 0; rr <= MOUTH_WATER_CLEAR; rr += 8) {
            double w = host.waterWork.waterTop(x + rr * Math.cos(a * Math.PI / 8), z + rr * Math.sin(a * Math.PI / 8));
            if (!Double.isNaN(w)) wet = Math.max(wet, w);
        }
        if (why != null && wet > f) why.append(String.format(" -> %.0f (water)", wet));
        f = Math.max(f, wet);   // waterTop already stands 2-3 above the water
        return f;
    }

    /** A mouth this near its route takes the route's height, within a walkable grade. */
    private static final double BESIDE_REACH = 40;
    /** {distance, arc length} of a road's nearest point. */
    private static double[] nearestOn(Road r, double x, double z) {
        double[] best = {Double.MAX_VALUE, 0};
        for (int k = 0; k + 1 < r.px.length; k++) {
            double[] q = project(r.px[k], r.pz[k], r.px[k + 1], r.pz[k + 1], x, z);
            if (q[0] < best[0]) best = new double[]{q[0], r.ps[k] + (r.ps[k + 1] - r.ps[k]) * q[1]};
        }
        return best;
    }

    /** How far a mouth's floor may stand off its own ground (over it, or under it before it is moved: placeMouths). */
    static final double MOUTH_SLACK = 4;

    /**
     * Once the terrain is known: a surface mouth whose floor a town or landmark pad nearby pulls more than MOUTH_SLACK under
     * its ground (mouthFloor) runs on underground towards that place, to the first point where the ground has come down to
     * the floor there (at the latest its level ground), so it opens at the foot of the slope facing it. It used to open where the
     * map put it, in a square pit up to 115 blocks deep in the hillside (Victory Road by Ever Grande, Route 211 by Eterna,
     * Cerulean Cave, Ice Path and Dragon's Den by Blackthorn). Ends a road is pinned to stay put (the road meets them
     * there). Returns whether any moved.
     */
    boolean placeMouths() {
        boolean moved = false;
        for (Tunnel t : host.tunnels) if (t.cave) for (boolean atA : new boolean[]{true, false}) for (int k = 0; k < 4 && openFirst(t, atA); k++) moved = true;
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            for (boolean atA : new boolean[]{true, false}) {
                if (!t.surfaceEnd(atA) || roadAtEnd(t, atA)) continue;
                double ex = atA ? t.ax : t.bx, ez = atA ? t.az : t.bz;
                double buried = placeGround(ex, ez) - mouthFloorAt(t, atA, ex, ez, null);
                if (buried <= MOUTH_SLACK) continue;
                double[] to = pullingPlace(ex, ez);
                double[] hit = null;
                if (to != null) {
                    double len = Math.hypot(to[0] - ex, to[1] - ez), ux = (to[0] - ex) / len, uz = (to[1] - ez) / len;
                    for (double d = Math.min(4, len); hit == null; d = Math.min(d + 4, len)) {
                        double qx = ex + ux * d, qz = ez + uz * d;
                        if (!Double.isNaN(host.waterWork.waterTop(qx, qz))) break;   // never on into a river or lake
                        double f = mouthFloorAt(t, atA, qx, qz, null);
                        if (placeGround(qx, qz) - f <= MOUTH_SLACK && wayOut(qx, qz, ux, uz) - f <= MOUTH_SLACK) hit = new double[]{qx, qz, d};
                        if (d >= len) break;
                    }
                }
                if (hit == null) {
                    CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} lies {} blocks under its ground; no lower ground on the way to the place that sets it",
                            t.name, atA ? "A" : "B", (int) buried);
                    continue;
                }
                t.extendEnd(atA, hit[0], hit[1]);
                moved = true;
                CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} ({} blocks under its ground) runs on {} blocks to {} {}",
                        t.name, atA ? "A" : "B", (int) buried, (int) hit[2], (int) hit[0], (int) hit[1]);
            }
        }
        boolean slid = false;
        for (Tunnel t : host.tunnels) if (t.cave) for (boolean atA : new boolean[]{true, false}) if (slideMouth(t, atA)) slid = true;
        // a cavern's floor reads the roads over it: grades worked out on the way, before the last mouth moved, are dropped
        if (slid) for (Road r : host.roads) { r.profile = null; r.nodeHeight = new Double[r.nx.length]; }
        return moved || slid;
    }

    /**
     * C-23: a surface mouth whose passage would stand out of the ground behind it opens further along the passage instead,
     * where the ground does cover it; the road that meets it runs on over land to there. The map can only say on which tile
     * a mouth lies: where that tile came out as a hilltop, the passage fell away behind the mouth slower than the land did,
     * and a ridge of rock up to 200 blocks long followed it down over the country (Victory Road's south mouth, Rock Tunnel,
     * Spear Pillar's path). Returns whether the mouth moved.
     */
    boolean slideMouth(Tunnel t, boolean atA) {
        if (!t.surfaceEnd(atA)) return false;
        double L = t.length(), far = Math.min(Math.min(L * SLIDE_SHARE, SLIDE_MAX), L - SLIDE_KEEP);
        Road road = null; boolean start = false;
        for (Road r : host.roads) for (int i = 0; i < r.nx.length; i++) {
            if (r.nodeAnchor[i] != t || t.nearerA(r.nx[i], r.nz[i]) != atA) continue;
            if (road != null || i != 0 && i != r.nx.length - 1) return false;   // a road that runs past it, or two roads: it stays
            road = r; start = i == 0;
        }
        if (t.grid != null) { double[] d = t.grid.doorArcs(t); far = Math.min(far, (atA ? d[0] : L - d[1]) - 40); }
        for (Trail tr : host.trails) if (tr.tunnel == t) far = Math.min(far, (atA ? tr.s : L - tr.s) - 40);
        if (far < 16) return false;
        double here = exposure(t, atA, 0);
        if (here < SLIDE_FROM) return false;
        Cavern in = atA ? t.endB : t.endA;
        double other = in != null ? cavernFloor(in) : mouthFloor(atA ? t.bx : t.ax, atA ? t.bz : t.az);
        double steepest = Math.max(RAMP_GRADE, Math.abs(mouthFloor(t, atA) - other) / L);
        double best = here, at = 0;
        for (double d = 16; d <= far; d += 8) {
            double[] q = t.pointAt(atA ? d : L - d);
            double g = host.estimate(q[0], q[1]);
            if (g <= host.seaLevel() + 1 || !Double.isNaN(host.waterWork.waterTop(q[0], q[1]))) continue;
            // C-27: not where the passage left could no longer climb to the mouth, nor where a place nearby pulls the mouth
            // deep under its ground (both opened it in a pit)
            double mf = mouthFloorAt(t, atA, q[0], q[1], null);
            if (Math.abs(mf - other) > steepest * (L - d) || placeGround(q[0], q[1]) - mf > MOUTH_SLACK) continue;
            double e = exposure(t, atA, d);
            if (e + d * 0.15 < best) { best = e + d * 0.15; at = d; }
        }
        if (at == 0 || exposure(t, atA, at) > here * 0.6) {
            CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} stands out of the ground behind it ({}); no better spot along the passage",
                    t.name, atA ? "A" : "B", (int) here);
            return false;
        }
        List<double[]> path = new ArrayList<>();
        int k = (int) Math.ceil(at / 8);
        for (int i = 1; i <= k; i++) { double d = at * i / k; path.add(t.pointAt(atA ? d : L - d)); }
        if (road != null) {
            double added = road.extendEnd(start, path);
            if (start) for (Road r : host.roads) for (int i = 0; i < r.nodeAnchor.length; i++)
                if (r.nodeAnchor[i] instanceof Junction j && j.road() == road) r.nodeAnchor[i] = new Junction(road, j.s() + added);
        }
        if (atA) for (Trail tr : host.trails) if (tr.tunnel == t) tr.s -= at;
        CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} at {} {} stood out of the ground behind it; it opens {} blocks further in, at {} {}{} (C-23)",
                t.name, atA ? "A" : "B", (int) (atA ? t.ax : t.bx), (int) (atA ? t.az : t.bz), (int) at,
                (int) path.get(k - 1)[0], (int) path.get(k - 1)[1], road == null ? "" : ", and " + road.name + " runs on to it");
        t.trimEnd(atA, atA ? at : L - at);
        host.tunnelBounds.remove(t);
        return true;
    }

    /**
     * How much of the passage would stand out of the ground behind a mouth opened `d` blocks in from the end: the height of
     * its arch over the land, past what a mouth's own short mound hides, summed along the passage (blocks x blocks) until
     * the land has covered it for a good stretch. The floor falls at most CLIMB_GRADE from the mouth.
     */
    double exposure(Tunnel t, boolean atA, double d) {
        double L = t.length();
        double[] m = t.pointAt(atA ? d : L - d);
        double f = mouthFloorAt(t, atA, m[0], m[1], null), sum = 0;
        Cavern to = atA ? t.endB : t.endA;
        double other = to != null ? cavernFloor(to) : mouthFloor(atA ? t.bx : t.ax, atA ? t.bz : t.az);
        int covered = 0;
        for (double e = 16; e <= Math.min(SLIDE_LOOK, L - d - 24) && covered < 8; e += 8) {
            double[] q = t.pointAt(atA ? d + e : L - d - e);
            double hw = t.halfWidth, g = host.estimate(q[0], q[1]);
            g = Math.min(g, Math.min(host.estimate(q[0] - q[3] * hw, q[1] + q[2] * hw), host.estimate(q[0] + q[3] * hw, q[1] - q[2] * hw)));
            double low = Math.max(f - CLIMB_GRADE * e, other - CLIMB_GRADE * (L - d - e));
            double out = low + TUNNEL_ARCH + 3 - g - Math.max(0, MOUND_HIDES - CLIMB_GRADE * e);
            if (out > 2) { sum += out * 8; covered = 0; } else covered++;
        }
        return sum;
    }

    /** A mouth is moved only if at least this much of its passage stands out of the ground (exposure). */
    static final double SLIDE_FROM = 240;
    /** How far along the passage a mouth may move: a share of it, in blocks, and the passage that must be left. */
    static final double SLIDE_SHARE = 0.6, SLIDE_MAX = 400, SLIDE_KEEP = 80;
    /** How far behind a mouth exposure looks, and the arch height a mouth's own mound accounts for at its face. */
    static final double SLIDE_LOOK = 260, MOUND_HIDES = Caves.TUNNEL_ARCH + 3;

    /**
     * A cavern's passage up to a surface mouth no road runs to, that can't help coming out of the ground on its way (its
     * floor falls at most CLIMB_GRADE from the mouth, and a valley lies lower): it opens at that first side of the valley
     * instead. Cerulean Cave's, up to a mouth 157 high, came out over Route 9's valley and left its rails in the air there.
     * Returns whether the mouth moved.
     */
    boolean openFirst(Tunnel t, boolean atA) {
        if (!t.surfaceEnd(atA) || t.surfaceEnd(!atA) || roadAtEnd(t, atA)) return false;
        double L = t.length(), f = mouthFloor(t, atA);
        boolean covered = false, out = false;
        for (double d = 0; d <= L - OPEN_MIN; d += FLOOR_STEP) {   // d: blocks from the mouth, inwards
            double s = atA ? d : L - d;
            double[] q = t.pointAt(s);
            double lowest = f - CLIMB_GRADE * d, g = host.estimate(q[0], q[1]);
            if (!covered) { covered = g >= lowest + TUNNEL_ARCH + 3; continue; }
            if (g < lowest + TUNNEL_ARCH - MOUTH_SLACK) { out = true; continue; }
            if (!out || d < OPEN_FAR || g < lowest + TUNNEL_ARCH) continue;
            // back under cover: the valley's near side, if it is dry
            if (!Double.isNaN(host.waterWork.waterTop(q[0], q[1])) || g <= host.seaLevel() + 1) { out = false; continue; }
            double floor = cavernFloor(atA ? t.endB : t.endA);
            s = atA ? d - FLOOR_STEP : L - d + FLOOR_STEP;
            q = t.pointAt(s);
            if (Math.abs(mouthFloor(q[0], q[1]) - floor) > CLIMB_GRADE * (L - d)) { out = false; continue; }
            CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} at {} {} drawn back {} blocks to {} {}, where the passage first comes out of the ground",
                    t.name, atA ? "A" : "B", (int) (atA ? t.ax : t.bx), (int) (atA ? t.az : t.bz), (int) d, (int) q[0], (int) q[1]);
            t.trimEnd(atA, s);
            return true;
        }
        return false;
    }

    /** The least a cavern's passage is drawn back to (openFirst). */
    static final double OPEN_MIN = 80;
    /** A dip nearer the mouth than this is its own hillside, not a valley on the way (openFirst). */
    static final double OPEN_FAR = 60;

    /** The nearest edge point {x, z} of the town or landmark pad within MOUTH_PLACE_REACH that holds a mouth at (x, z)
     *  lowest (mouthFloorAt: its height + 2 + TOWN_GRADE per block), or null. */
    double[] pullingPlace(double x, double z) {
        double best = Double.MAX_VALUE;
        double[] at = null;
        for (Town tn : host.towns) {
            if (tn.onWater) continue;
            double d = host.townShape.plateDistance(tn, x, z);
            if (d > MOUTH_PLACE_REACH) continue;
            double lim = host.townShape.townHeight(tn) + 2 + TOWN_GRADE * d;
            if (lim >= best) continue;
            at = host.townShape.nearestPlatePoint(tn, x, z);
            best = lim;
        }
        for (LandPad lp : host.landPads) for (double[] c : lp.circles) {
            double r = Math.hypot(x - c[0], z - c[1]), d = Math.max(0, r - c[2]);
            if (d > MOUTH_PLACE_REACH || r <= 0) continue;
            double lim = host.padWork.landPadHeight(lp) + 2 + TOWN_GRADE * d;
            if (lim >= best) continue;
            best = lim;
            at = new double[]{c[0] + (x - c[0]) / r * c[2], c[1] + (z - c[1]) / r * c[2]};
        }
        return at;
    }

    /** The ground a mouth would open onto at (x, z): a landmark pad's level on it, else the natural ground drawn towards a
     *  town's level across its plate's blend ring (TownShape.townWeight; the strongest town there). */
    double placeGround(double x, double z) { return placeGround(x, z, host.estimate(x, z)); }

    /** {@link #placeGround(double, double)} with `natural` for the natural ground (a drawn cave's, which is never a chasm's
     *  floor: GridCave.ground, C-33). */
    double placeGround(double x, double z, double natural) {
        double g = mouthFloor(x, z, natural), w = 0, th = g;
        for (Town tn : host.towns) {
            if (tn.onWater) continue;
            double tw = host.townShape.townWeight(tn, x, z);
            if (tw > w) { w = tw; th = host.townShape.townHeight(tn); }
        }
        return th * w + g * (1 - w);
    }

    /** The highest ground (placeGround) a mouth at (x, z) leads out over, past its level step, along (ux, uz): a mouth
     *  that only matched the ground at its own point opened 10 blocks under a hump just past its step (Rock Tunnel by
     *  Lavender), so it runs on under the hump instead. */
    double wayOut(double x, double z, double ux, double uz) {
        double top = Double.NEGATIVE_INFINITY;
        for (double s = MAX_APRON; s <= MAX_APRON + WAY_OUT; s += 4) top = Math.max(top, placeGround(x + ux * s, z + uz * s));
        return top;
    }

    /** How far past its level step a mouth's way out must not rise over its floor (wayOut). */
    static final double WAY_OUT = 24;

    /** Whether a road is pinned to this end of the route. */
    boolean roadAtEnd(Tunnel t, boolean atA) {
        for (Road r : host.roads) for (int i = 0; i < r.nx.length; i++) if (r.nodeAnchor[i] == t && t.nearerA(r.nx[i], r.nz[i]) == atA) return true;
        return false;
    }

    /** How far round a surface mouth river and lake water lifts its floor (its level approach, APRON_SIDE, plus 8). */
    static final double MOUTH_WATER_CLEAR = 24;

    /** A town or landmark pad this close to a surface mouth (blocks past its edge) sets the mouth's height (P4). */
    static final double MOUTH_PLACE_REACH = 96;

    double mouthFloor(double x, double z) { return mouthFloor(x, z, host.estimate(x, z)); }

    private double mouthFloor(double x, double z, double natural) {
        for (LandPad lp : host.landPads) for (double[] c : lp.circles)
            if (Math.hypot(x - c[0], z - c[1]) <= c[2]) return host.padWork.landPadHeight(lp);
        return Math.max(host.seaLevel() + 1, natural);
    }

    /**
     * A natural cavern's chambers at a column `e` blocks inside its tiles: {floor, roof, open} or null. The walls wander
     * inward from the tile edges (so no square outline shows) and rock masses split it into chambers, the floor rolls
     * ~10 blocks either way round the cavern's level (level where a passage comes in and under its structure), and
     * the roof rises from ~16 at the walls to ~35-80 over the middle, always CAVERN_COVER under the ground.
     */
    double[] cavernHall(Cavern cv, double e, double x, double z, double shapedTop) {
        if (host.estimator == null || cheese == null) return null;
        double cf = Math.floor(cavernFloor(cv));
        double keep = 1;   // distance-based: level ground where a passage ends and under the structure
        for (Tunnel t : host.tunnels) {
            if (t.endA == cv) keep = Math.min(keep, smoothstep(16, 48, Math.hypot(x - t.px[0], z - t.pz[0])));
            if (t.endB == cv) { int n = t.px.length - 1; keep = Math.min(keep, smoothstep(16, 48, Math.hypot(x - t.px[n], z - t.pz[n]))); }
        }
        if (!cv.structure.isEmpty()) keep = Math.min(keep, smoothstep(24, 56, Math.hypot(x - cv.cx, z - cv.cz)));
        // walls wander far in from the tile edges, and big rock masses stand inside, splitting it into chambers (none
        // where a passage comes in or round the structure)
        double ew = e - 26 + 34 * cheese(x * 0.9, 21000, z * 0.9);   // a bit smaller than before (maintainer, 2026-12-04)
        if (!cv.open) ew = Math.min(ew, (0.42 - cheese(x * 0.6, 27000, z * 0.6)) * 120 + (1 - keep) * 200);
        if (ew <= 0) return null;
        double floor = Math.round(cf + keep * 30 * smoothCheese(x, z, 0.6, 23000, 16));
        double open = smoothstep(0, 32, ew);
        double head = Math.max(16, cv.height) + open * (14 + 30 * Math.max(0, Math.min(1, 0.5 + cheese(x * 0.6, 25000, z * 0.6))));
        double roof = Math.min(floor + head, host.coverGround(x, z) - CAVERN_COVER);
        if (!Double.isNaN(shapedTop)) roof = Math.min(roof, shapedTop - CAVERN_COVER);
        // an open cavern stays one cave under a valley: its floor dips to keep OPEN_HEAD under the lowered roof
        if (cv.open && roof < floor + OPEN_HEAD) floor = Math.max(host.estimator.minY() + 10, roof - OPEN_HEAD);
        if (roof < floor + 5) return null;
        return new double[]{floor, roof, open, keep < 0.5 ? LEVEL_CLEAR : 0};
    }

    /** Headroom an open cavern keeps under a valley (cavernHall). */
    static final double OPEN_HEAD = 14;

    /**
     * P-11: big rock pillars in a large natural cavern (maintainer: "large pillars in all caves like this one", Mt.
     * Silver; "twice as many", 2026-12-07): one in some cells of a PILLAR_SPACING grid, jittered, PILLAR_MIN_R to PILLAR_MAX_R across, where the
     * chamber is open and tall, away from its walls, the passages in, the structure, and its trails and grottos. Returns
     * {distance from the nearest pillar's axis, its radius} (the outline wavers a block or two), or null.
     */
    double[] pillarAt(Cavern cv, double x, double z) {
        if (!cv.natural || cv.tiles < PILLAR_MIN_TILES) return null;
        int gx = (int) Math.floor(x / PILLAR_SPACING), gz = (int) Math.floor(z / PILLAR_SPACING);
        double[] best = null;
        double edge = Double.MAX_VALUE;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            double[] s = pillarSite(cv, gx + i, gz + j);
            if (s.length == 0) continue;
            double d = Math.hypot(x - s[0], z - s[1]);
            if (d - s[2] < edge) { edge = d - s[2]; best = new double[]{d, s[2]}; }
        }
        if (best == null || edge > PILLAR_MAX_R) return null;
        best[0] += 1.5 * cheese(x * 2, 37000, z * 2);
        return best;
    }

    double[] pillarSite(Cavern cv, int gx, int gz) {
        long k = ((long) gx << 32) ^ (gz & 0xffffffffL);
        double[] s = cv.pillars.get(k);
        if (s != null) return s;
        long h = (gx * 0x9E3779B97F4A7C15L) ^ (gz * 0xC2B2AE3D27D4EB4FL) ^ cv.name.hashCode() * 0x165667B19E3779F9L;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        double u1 = (h & 0xffff) / 65536.0, u2 = (h >>> 16 & 0xffff) / 65536.0, u3 = (h >>> 32 & 0xffff) / 65536.0, u4 = (h >>> 48) / 65536.0;
        s = new double[0];
        if (u1 < PILLAR_CHANCE) {
            double x = (gx + 0.25 + 0.5 * u2) * PILLAR_SPACING, z = (gz + 0.25 + 0.5 * u3) * PILLAR_SPACING;
            double r = PILLAR_MIN_R + (PILLAR_MAX_R - PILLAR_MIN_R) * u4, reach = r * PILLAR_FLARE + PILLAR_CLEAR;
            boolean ok = insideCavern(cv, x, z) >= PILLAR_WALL
                    && (cv.structure.isEmpty() || Math.hypot(x - cv.cx, z - cv.cz) >= 56 + reach)
                    && !host.trailWork.nearRouteLine(x, z, reach)
                    && !host.trailWork.nearGrotto(x, z, GROTTO_R + reach);
            for (Tunnel t : host.tunnels) {
                if (!ok) break;
                if (t.endA == cv && Math.hypot(x - t.px[0], z - t.pz[0]) < 48 + reach) ok = false;
                int n = t.px.length - 1;
                if (t.endB == cv && Math.hypot(x - t.px[n], z - t.pz[n]) < 48 + reach) ok = false;
            }
            for (Trail tr : host.trails) {
                if (!ok) break;
                if (tr.cavern != cv) continue;
                for (int i = 0; i < tr.px.length - 1 && ok; i++)
                    if (project(tr.px[i], tr.pz[i], tr.px[i + 1], tr.pz[i + 1], x, z)[0] < tr.half + reach) ok = false;
            }
            if (ok) {   // only where the chamber is open and tall enough to read as a hall
                double[] hv = cavernHall(cv, insideCavern(cv, x, z), x, z, Double.NaN);
                ok = hv != null && hv[2] >= 0.6 && hv[1] - hv[0] >= PILLAR_MIN_HEAD;
            }
            if (ok) s = new double[]{x, z, r};
        }
        if (host.estimator != null && cv.pillars.putIfAbsent(k, s) == null && s.length > 0 && Boolean.getBoolean("cobbleregions.tunnelLog"))
            CobbleRegions.LOG.info("[Cobble Regions] {}: pillar at {} {} r {} (P-11)", cv.name, (int) s[0], (int) s[1], (int) s[2]);
        return s;
    }

    static final double PILLAR_SPACING = 30, PILLAR_CHANCE = 0.6, PILLAR_MIN_R = 4, PILLAR_MAX_R = 8, PILLAR_WALL = 20;
    /** How much wider a pillar is where it meets the floor and the roof (ShapeFunctions.Bias). */
    public static final double PILLAR_FLARE = 1.7;
    /** Room kept round a pillar's widest part: a walkway past it. */
    static final double PILLAR_CLEAR = 6, PILLAR_MIN_HEAD = 22;
    /** A cavern this many map tiles or more gets pillars (not the lake guardians' chambers or Tohjo Falls). */
    static final int PILLAR_MIN_TILES = 20;
    /** A natural cavern's pools stand this far under its level, in the dips of its floor (Columns). */
    public static final int POOL_BELOW = 8;
    /** At least this share of a cavern's chamber floor lies under its pool line (poolLine). */
    static final double POOL_MIN_SHARE = 0.08;
    /** No pool within this many blocks of a cave route's edge where the route runs down at or under its line. */
    static final double POOL_ROUTE_CLEAR = 10;
    /** How far from a low trail or route its shore reaches (the floor at the line + 1 within 3, then down 1 in 1). */
    static final double POOL_SHORE = 16;

    /**
     * A natural cavern's pool line: POOL_BELOW under its level, or higher where its floor dips that deep too rarely, so
     * that at least POOL_MIN_SHARE of its chamber floor lies under it. Pools came from the floor noise's dips alone, and
     * on some seeds a cavern's floor never dipped that far (Fiery Path rolled from 10 under its level up: no lava). The
     * floor (cavernHall's, away from the passages) is sampled 4 x 4 per tile.
     */
    public double poolLine(Cavern cv) {
        Double v = cv.poolLine;
        if (v != null) return v;
        double cf = Math.floor(cavernFloor(cv)), line = cf - POOL_BELOW;
        List<Double> floors = new ArrayList<>();
        for (int i = 0; i < cv.member.length; i++) {
            if (!cv.member[i]) continue;
            double x0 = host.lm.originX + (double) (i % host.lm.cols) * host.lm.cell, z0 = host.lm.originZ + (double) (i / host.lm.cols) * host.lm.cell;
            for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) {
                double x = x0 + (a + 0.5) * host.lm.cell / 4, z = z0 + (b + 0.5) * host.lm.cell / 4;
                double[] hv = cavernHall(cv, insideCavern(cv, x, z), x, z, Double.NaN);
                if (hv != null && hv[3] <= 0) floors.add(hv[0]);
            }
        }
        if (!floors.isEmpty()) {
            java.util.Collections.sort(floors);
            line = Math.max(line, Math.floor(floors.get((int) (POOL_MIN_SHARE * (floors.size() - 1)))) + 1);
        }
        if (host.estimator != null) cv.poolLine = line;
        return line;
    }

    double rampLength(Tunnel t, boolean atA) {
        Double v = atA ? t.rampA : t.rampB;
        if (v != null) return v;
        // C-23: the passage goes under as soon as a walkable floor can (floorProfile's CLIMB_GRADE); the mound over it reaches
        // only as far as its arch stands out of the ground. It used to come down over 130-400 blocks, whatever the land did.
        double L = t.length(), end = Math.min(MAX_RAMP, L * MAX_RAMP_SHARE);
        v = MOUND_MIN;
        while (v < end) {
            double s = atA ? v : L - v;
            double[] q = t.pointAt(s);
            double hw = t.halfWidth, g = host.estimate(q[0], q[1]);
            g = Math.min(g, Math.min(host.estimate(q[0] - q[3] * hw, q[1] + q[2] * hw), host.estimate(q[0] + q[3] * hw, q[1] - q[2] * hw)));
            if (tunnelFloor(t, s) + TUNNEL_ARCH + 3 <= g) break;
            v += 4;
        }
        if (host.estimator != null) { if (atA) t.rampA = v; else t.rampB = v; }
        return v;
    }

    /** Over this many blocks from a mouth the floor asked for goes from the mouth's to its covered depth (as fast as it may:
     *  floorProfile holds it to CLIMB_GRADE), and the least a mouth's mound reaches behind its face. */
    static final double MOUTH_DIVE = 30, MOUND_MIN = 24;

    /**
     * The level approach in front of a surface mouth: {weight, height} at (x, z), or null. Out along the mouth's outward
     * direction the ground is held at the mouth's floor until the natural ground has come down to it (at most MAX_APRON
     * blocks), then blends back over APRON_FADE; across, full width over the passage, blending out over APRON_SIDE.
     */
    double[] mouthApron(Tunnel t, boolean atA, double x, double z) {
        double[] m = mouthDir(t, atA);
        double ahead = (x - m[0]) * m[2] + (z - m[1]) * m[3];
        if (ahead < -4) return null;
        double lat = Math.abs((x - m[0]) * m[3] - (z - m[1]) * m[2]);
        double len = apronLength(t, atA);
        double wAhead = 1 - smoothstep(len, len + APRON_FADE, ahead);
        double wSide = 1 - smoothstep(t.halfWidth + 1, t.halfWidth + APRON_SIDE, lat);
        double w = wAhead * wSide;
        if (w <= 0) return null;
        return new double[]{w, tunnelFloor(t, atA ? 0 : t.length())};
    }

    /**
     * How far the level step in front of a surface mouth reaches: MAX_APRON, a small step only (P7: the old approach,
     * levelled until the natural ground dropped below the floor, cut 96-block trenches into hills and raised blocks on
     * low ground). The road's own grade brings the route down to the step.
     */
    double apronLength(Tunnel t, boolean atA) { return MAX_APRON; }

    /** How fast a mouth's mound falls in front of its face (blocks per block out): at once. At 2.5 the corners of the face
     *  came down either side of the way in as a row of stepped pillars (Victory Road's League mouth, C-23). */
    static final double MOUND_AHEAD = 9;
    /** Blocks over which a mound's far end sinks into the land. */
    static final double MOUND_TAIL = 16;
    /** Extra fall of a mouth mound's flanks at its face (blocks per block), fading out over MOUND_NOSE_LEN blocks behind it. */
    static final double MOUND_NOSE = 1.6, MOUND_NOSE_LEN = 40;

    /** Rock over a cave route's floor under open land: the arch (TUNNEL_ARCH) plus 7. */
    static final double TUNNEL_COVER = 7 + 14;

    /**
     * The mound height at (x, z) for a cave route's surface mouth, from this polyline segment: over the passage the arch
     * top plus MOUND_COVER, falling MOUND_SLOPE per block beside it and steeply in front of the mouth, sinking away once the
     * ramp has reached its depth. -inf where it doesn't apply.
     */
    /**
     * How rocky the land round a surface mouth is, 0 (rolling) to 1 (crags): from the natural ground's relief on a ring
     * ROCK_RING blocks out, ROCK_RELIEF_LO to ROCK_RELIEF_HI blocks between its lowest and highest point. A rocky mouth's
     * mound is bare rock and rougher, letting the crags round it show (maintainer, 2026-12-08: grass and smooth mounds
     * suit some entrances, not rocky terrain).
     */
    public double mouthRock(Tunnel t, boolean atA) {
        Double v = atA ? t.rockA : t.rockB;
        if (v != null) return v;
        double mx = atA ? t.ax : t.bx, mz = atA ? t.az : t.bz, lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int k = 0; k < 16; k++) {
            double g = host.estimate(mx + ROCK_RING * Math.cos(k * Math.PI / 8), mz + ROCK_RING * Math.sin(k * Math.PI / 8));
            lo = Math.min(lo, g); hi = Math.max(hi, g);
        }
        double r = smoothstep(ROCK_RELIEF_LO, ROCK_RELIEF_HI, hi - lo);
        if (host.estimator != null) { if (atA) t.rockA = r; else t.rockB = r; }
        return r;
    }

    static final double ROCK_RING = 48, ROCK_RELIEF_LO = 35, ROCK_RELIEF_HI = 60;
    /** On a rocky mouth's mound: extra flank fall (blocks per block) and extra lump height. */
    static final double ROCK_SLOPE = 0.9, ROCK_LUMP = 6;

    double mouthMound(Tunnel t, int seg, double[] p, double sArc, double x, double z) {
        double fromA = t.endA == null ? sArc : Double.MAX_VALUE, fromB = t.endB == null ? t.length() - sArc : Double.MAX_VALUE;
        double e = Math.min(fromA, fromB);
        double reach = rampLength(t, fromA <= fromB) + MOUND_TAIL;
        if (e > reach) return Double.NEGATIVE_INFINITY;
        double top = tunnelFloor(t, sArc) + TUNNEL_ARCH + MOUND_COVER;
        double lat = p[0], ahead = 0;
        boolean atA = fromA <= fromB;
        int n = t.px.length - 1;
        // In front of the mouth: how far out along its outward direction, whichever segment this is. P-14: only the
        // mouth's own segment used to count it; the next one, clamped to its start, held the ground in front at nearly
        // the full mound, so the approach to Spear Pillar's north mouth ran in a walled cut over a rim.
        int m = atA ? 0 : n, m1 = atA ? 1 : n - 1;
        double ox = t.px[m] - t.px[m1], oz = t.pz[m] - t.pz[m1], ol = Math.hypot(ox, oz);
        if (ol > 0) ahead = ((x - t.px[m]) * ox + (z - t.pz[m]) * oz) / ol;
        if (ahead > 0) {
            double r = Math.hypot(x - t.px[m], z - t.pz[m]);
            lat = Math.sqrt(Math.max(0, r * r - ahead * ahead));
        }
        double side = Math.max(0, lat - t.halfWidth - 1), lump = 0;
        if (side > 0) {
            // R-07: a ragged flank instead of an even ridge: the side falls off sooner in places (never later, so
            // the mound stays inside its indexed reach) and carries lumps that grow away from the passage (none over it)
            side *= 1.15 + 0.15 * edgeNoise(x, z, 8);
            lump = ahead > 0 ? 0 : MOUND_LUMP * edgeNoise(x, z, 9) * smoothstep(2, 14, side);
        }
        // a rocky mouth: the flanks fall away sooner into the crags round it, in bigger lumps (no smooth hump)
        double rock = mouthRock(t, atA);
        if (rock > 0 && side > 0 && ahead <= 0) lump += rock * ROCK_LUMP * edgeNoise(x * 1.7, z * 1.7, 10) * smoothstep(1, 8, side);
        // C-15: near the face the flanks fall MOUND_NOSE more per block, so the mound ends in a rounded nose; at MOUND_SLOPE
        // alone its full-height face ran ~30 blocks out either side of the level step, as wedges ("wings") on the flat
        // ground there (Victory Road's League mouth). In front of the mouth it falls MOUND_AHEAD per block.
        double nose = MOUND_NOSE * (1 - smoothstep(0, MOUND_NOSE_LEN, -ahead));
        double h = top - side * (MOUND_SLOPE + nose + rock * ROCK_SLOPE) - Math.max(0, ahead) * MOUND_AHEAD + lump;
        // Past the ramp the passage is deep enough on its own: the mound sinks back into the land.
        double fade = 1 - smoothstep(reach - MOUND_TAIL, reach, e);
        return h - (1 - fade) * 40;
    }

    /**
     * Gentle meanders for a cave route (like the surface routes' wobble): each point moves sideways by up to about a fifth
     * of a tile, in two overlaid waves, fading to nothing at both ends so the entrances stay where the map puts them.
     */
    double[][] meander(double[][] poly, int seed) {
        double[] x = poly[0], z = poly[1], ps = poly[2];
        int n = x.length;
        if (n < 3) return poly;
        double L = ps[n - 1], amp = 0.22 * host.lm.cell, l1 = 2.3 * host.lm.cell, l2 = 0.95 * host.lm.cell;
        double ph = (seed & 0xFFFF) / 65535.0 * Math.PI * 2, ph2 = ((seed >>> 16) & 0xFFFF) / 65535.0 * Math.PI * 2;
        double[] nx = new double[n], nz = new double[n];
        for (int i = 0; i < n; i++) {
            double dx = x[Math.min(n - 1, i + 1)] - x[Math.max(0, i - 1)], dz = z[Math.min(n - 1, i + 1)] - z[Math.max(0, i - 1)];
            double len = Math.hypot(dx, dz);
            double off = len < 1e-6 ? 0 : amp * (Math.sin(ps[i] / l1 * Math.PI * 2 + ph) + 0.45 * Math.sin(ps[i] / l2 * Math.PI * 2 + ph2)) / 1.45
                    * smoothstep(0, Math.min(60, L / 3), Math.min(ps[i], L - ps[i]));
            nx[i] = x[i] + (len < 1e-6 ? 0 : -dz / len * off);
            nz[i] = z[i] + (len < 1e-6 ? 0 : dx / len * off);
        }
        double[] s2 = new double[n];
        for (int i = 1; i < n; i++) s2[i] = s2[i - 1] + Math.hypot(nx[i] - nx[i - 1], nz[i] - nz[i - 1]);
        return new double[][]{nx, nz, s2};
    }

    double tunnelGround(Tunnel t, double s) {
        if (t.ground == null) t.ground = new Double[t.px.length];
        int i = 0;
        while (i < t.ps.length - 2 && t.ps[i + 1] < s) i++;
        double g0 = groundAt(t, i), g1 = groundAt(t, i + 1);
        double span = t.ps[i + 1] - t.ps[i], f = span <= 0 ? 0 : Math.max(0, Math.min(1, (s - t.ps[i]) / span));
        return g0 + (g1 - g0) * f;
    }

    double groundAt(Tunnel t, int i) {
        Double g = t.ground[i];
        if (g == null) {
            // C-09: the lowest ground across the route's width and beside it, not the ground over its centre line: along a
            // valley's flank (Mt. Silver's entrance passage) the centre line had cover while the ground 10-20 blocks to one
            // side lay below the floor, so the passage's side and roof stood in the open air.
            g = host.coverGround(t.px[i], t.pz[i]);
            // C-02: the ground a town or city levels counts, not the hill it cut away: Diglett's Cave ran under Celadon's
            // city build with its arch above the city's level (natural ground ~80, city 66), and the build's foundations
            // filled ~90 blocks of the passage. A town's level reaches a tile out (its blend ring, a city build's box).
            for (Town tn : host.towns)
                if (!tn.onWater && host.townShape.townDistance(tn, t.px[i], t.pz[i]) <= host.lm.cell) g = Math.min(g, host.townShape.townHeight(tn));
            // and under a map lake its bed: Lake Verity's entrance passage ran just under the lake with its arch through
            // the bed, and the lake's water filled the corridor 15 deep (random seed)
            g = Math.min(g, host.waterWork.lakeBed(t.px[i], t.pz[i]));
            // C-09: and a road over it, at its grade, rising 1 in 2 up its cut beyond the corridor: Route 22–23's cut
            // (Y 96) sliced through Mt. Silver's entrance passage (floor Y 121), leaving it open to the sky on both sides.
            if (t.cave) g = Math.min(g, roadsOver(t.halfWidth, t.px[i], t.pz[i]));
            if (host.estimator != null) t.ground[i] = g;
        }
        return g;
    }

    /**
     * The lowest a road crossing near (x, z) holds the ground over a cave `side` blocks wide either side of (x, z) (+inf
     * if none): the road's grade, rising 1 in 2 up its cut past the corridor (see groundAt).
     */
    double roadsOver(double side, double x, double z) { return roadsOver(side, x, z, java.util.Set.of()); }

    /** roadsOver, leaving out the roads in `skip`. */
    double roadsOver(double side, double x, double z, java.util.Set<Road> skip) {
        double best = Double.POSITIVE_INFINITY;
        for (Road r : host.roads) {
            if (skip.contains(r)) continue;
            double[] near = overReach(r, side, x, z);
            if (near == null) continue;
            double bd = near[0], bs = near[1];
            if (r.spanAt(bs) != null || r.boreAt(bs) >= 0 || r.seaGapAt(bs)) continue;
            double out = Math.max(0, bd - r.halfWidthAt(bs) - SHOULDER - side);
            best = Math.min(best, host.profileWork.roadHeightAt(r, bs) + out * 0.5);
        }
        return best;
    }

    /** {distance, arc length} of road r's nearest centre-line point to (x, z) if its cut reaches there (roadsOver), else null. */
    private static double[] overReach(Road r, double side, double x, double z) {
        double reach = r.halfWidth + SHOULDER + side + ROAD_OVER_SLOPE_REACH;
        if (!r.near(x, z, x, z, reach)) return null;
        double bd = Double.MAX_VALUE, bs = 0;
        for (int k = 0; k < r.px.length - 1; k++) {
            double[] q = project(r.px[k], r.pz[k], r.px[k + 1], r.pz[k + 1], x, z);
            if (q[0] < bd) { bd = q[0]; bs = r.ps[k] + (r.ps[k + 1] - r.ps[k]) * q[1]; }
        }
        return bd > reach ? null : new double[]{bd, bs};
    }

    /**
     * R-11: the roads whose grade rests on a cavern's floor, which that floor therefore can't be held under. A road whose
     * cave route ends in the cavern is pinned to its floor there (RoadProfile.rawNode, via endFloor); so is a road joined
     * onto such a road, and one pinned to another cavern whose floor reads such a road, and so on. On the test atlas
     * Route 42 runs over Mt. Mortar, where its own cave route ends: the cavern's floor read Route 42's grade, which read
     * the cavern's floor (StackOverflowError). The floor is worked out first, from the ground, lakes and the other roads;
     * these roads then take their grade from it.
     *
     * Read off the map, not the profiles: a road counts where its cut could reach the cavern's centre at all, before its
     * spans, bores and sea gaps are known, so the set never depends on the order things are asked in.
     */
    java.util.Set<Road> restingOn(Cavern cv) {
        Map<Cavern, java.util.Set<Road>> m = resting;
        if (m == null) m = restingOnAll();
        return m.getOrDefault(cv, java.util.Set.of());
    }

    private volatile Map<Cavern, java.util.Set<Road>> resting;

    private synchronized Map<Cavern, java.util.Set<Road>> restingOnAll() {
        if (resting != null) return resting;
        // Who reads whose height, kept backwards (from what is read to its readers).
        Map<Cavern, List<Road>> pinned = new HashMap<>();   // a cavern -> the roads with a node on its floor
        Map<Road, List<Road>> joined = new HashMap<>();     // a road -> the roads with an end joined onto it
        Map<Road, List<Cavern>> under = new HashMap<>();    // a road -> the caverns whose floor reads its grade
        for (Road r : host.roads) for (int i = 0; i < r.nx.length; i++) {
            Object a = r.nodeAnchor[i];
            if (a instanceof Junction j) joined.computeIfAbsent(j.road(), k -> new ArrayList<>()).add(r);
            else if (a instanceof Tunnel tu && tu.cave) {
                Cavern c = tu.nearerA(r.nx[i], r.nz[i]) ? tu.endA : tu.endB;
                if (c != null) pinned.computeIfAbsent(c, k -> new ArrayList<>()).add(r);
            }
        }
        for (Cavern cv : host.caverns) for (Road r : host.roads)
            if (overReach(r, 0, cv.cx, cv.cz) != null) under.computeIfAbsent(r, k -> new ArrayList<>()).add(cv);
        Map<Cavern, java.util.Set<Road>> out = new HashMap<>();
        for (Cavern cv : host.caverns) {
            java.util.Set<Road> roads = new java.util.HashSet<>();
            java.util.Set<Cavern> seen = new java.util.HashSet<>(List.of(cv));
            java.util.ArrayDeque<Object> todo = new java.util.ArrayDeque<>(List.of(cv));
            while (!todo.isEmpty()) {
                Object o = todo.poll();
                if (o instanceof Cavern c) {
                    for (Road r : pinned.getOrDefault(c, List.of())) if (roads.add(r)) todo.add(r);
                } else if (o instanceof Road r) {
                    for (Road q : joined.getOrDefault(r, List.of())) if (roads.add(q)) todo.add(q);
                    for (Cavern c : under.getOrDefault(r, List.of())) if (seen.add(c)) todo.add(c);
                }
            }
            if (!roads.isEmpty()) out.put(cv, roads);
        }
        resting = out;
        return out;
    }

    /** How far past the road's shoulder and the passage's side a road's cut still holds the ground down (blocks). */
    static final double ROAD_OVER_SLOPE_REACH = 40;

    /** Tunnel arch height above its floor (see ShapeFunctions.Carve: floor + 3 + 4 at the centreline). */
    static final double TUNNEL_ARCH = 14;

    /** Horizontal bounds of a tunnel's centreline {minX, minZ, maxX, maxZ}. */
    double[] bounds(Tunnel t) {
        return host.tunnelBounds.computeIfAbsent(t, k -> {
            double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int i = 0; i < k.px.length; i++) {
                b[0] = Math.min(b[0], k.px[i]); b[1] = Math.min(b[1], k.pz[i]);
                b[2] = Math.max(b[2], k.px[i]); b[3] = Math.max(b[3], k.pz[i]);
            }
            return b;
        });
    }

    /** The nearest cave route within `max` blocks of (x, z): {horizontal distance to its centre line, its floor there, its
     *  half width}, or null. */
    public double[] nearestCaveRoute(double x, double z, double max) {
        double best = max;
        double[] out = null;
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            double[] b = bounds(t);
            if (x < b[0] - best || x > b[2] + best || z < b[1] - best || z > b[3] + best) continue;
            for (int i = 0; i < t.px.length - 1; i++) {
                double ax = t.px[i], az = t.pz[i], bx = t.px[i + 1], bz = t.pz[i + 1];
                if (Math.min(ax, bx) > x + best || Math.max(ax, bx) < x - best || Math.min(az, bz) > z + best || Math.max(az, bz) < z - best) continue;
                double[] p = project(ax, az, bx, bz, x, z);
                if (p[0] >= best) continue;
                best = p[0];
                out = new double[]{p[0], tunnelFloor(t, t.ps[i] + (t.ps[i + 1] - t.ps[i]) * p[1]), t.halfWidth};
            }
        }
        return out;
    }

    /** Horizontal distance from (x, z) to the nearest cave-route centreline or cavern cell (0 inside one), up to `max`. */
    public double caveRouteDistance(double x, double z, double max) {
        double best = max;
        for (Tunnel t : host.tunnels) {
            double[] b = bounds(t);
            if (x < b[0] - best || x > b[2] + best || z < b[1] - best || z > b[3] + best) continue;
            for (int i = 0; i < t.px.length - 1; i++) {
                double ax = t.px[i], az = t.pz[i], bx = t.px[i + 1], bz = t.pz[i + 1];
                if (Math.min(ax, bx) > x + best || Math.max(ax, bx) < x - best || Math.min(az, bz) > z + best || Math.max(az, bz) < z - best) continue;
                best = Math.min(best, project(ax, az, bx, bz, x, z)[0]);
            }
        }
        if (host.caverns.isEmpty()) return best;
        int reach = (int) Math.ceil(best / host.lm.cell) + 1, c0 = host.col(x), r0 = host.row(z);
        for (int r = Math.max(0, r0 - reach); r <= Math.min(host.lm.rows - 1, r0 + reach); r++)
            for (int c = Math.max(0, c0 - reach); c <= Math.min(host.lm.cols - 1, c0 + reach); c++) {
                int i = r * host.lm.cols + c;
                boolean member = false;
                for (Cavern cv : host.caverns) if (cv.member[i]) { member = true; break; }
                if (!member) continue;
                double x0 = host.lm.originX + (double) c * host.lm.cell, z0 = host.lm.originZ + (double) r * host.lm.cell;
                double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + host.lm.cell));
                double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + host.lm.cell));
                best = Math.min(best, Math.hypot(dx, dz));
            }
        return best;
    }

    /**
     * Whether a box (block coords, inclusive) cuts into a cave-route tunnel or a cavern, with `margin` blocks
     * of rock to spare around them (sideways, below the floor and above the roof).
     */
    public boolean touchesTunnel(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, double margin) {
        for (Tunnel t : host.tunnels) {
            double m = t.halfWidth + margin;
            double[] b = bounds(t);
            if (maxX < b[0] - m || minX > b[2] + m || maxZ < b[1] - m || minZ > b[3] + m) continue;
            for (int i = 0; i < t.px.length - 1; i++) {
                double ax = t.px[i], az = t.pz[i], bx = t.px[i + 1], bz = t.pz[i + 1];
                if (Math.min(ax, bx) > maxX + m || Math.max(ax, bx) < minX - m || Math.min(az, bz) > maxZ + m || Math.max(az, bz) < minZ - m) continue;
                double len = Math.hypot(bx - ax, bz - az);
                int n = Math.max(1, (int) Math.ceil(len / 2));
                for (int k = 0; k <= n; k++) {
                    double f = (double) k / n, px = ax + (bx - ax) * f, pz = az + (bz - az) * f;
                    double dx = Math.max(0, Math.max(minX - px, px - maxX)), dz = Math.max(0, Math.max(minZ - pz, pz - maxZ));
                    if (Math.hypot(dx, dz) > m) continue;
                    double floor = Math.floor(tunnelFloor(t, t.ps[i] + (t.ps[i + 1] - t.ps[i]) * f));
                    if (maxY >= floor - margin && minY <= floor + TUNNEL_ARCH + margin) return true;
                }
            }
        }
        for (GridCave gc : host.grids) if (gc.touches(minX, minY, minZ, maxX, maxY, maxZ, margin)) return true;
        for (Cavern cv : host.caverns) {
            double floor = Math.floor(cavernFloor(cv)), top = floor + cv.height;
            if (maxY < floor - margin || minY > top + margin) continue;
            int c0 = host.col(minX - margin), c1 = host.col(maxX + margin), r0 = host.row(minZ - margin), r1 = host.row(maxZ + margin);
            for (int r = Math.max(0, r0); r <= Math.min(host.lm.rows - 1, r1); r++)
                for (int c = Math.max(0, c0); c <= Math.min(host.lm.cols - 1, c1); c++)
                    if (cv.member[r * host.lm.cols + c]) return true;
        }
        return false;
    }
}
