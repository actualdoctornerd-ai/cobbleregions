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
public final class Water {
    private final Places host;

    Water(Places host) { this.host = host; }

    /** Lowest road grade that keeps a road above the water of a CobbleRegions lake (or its banks) or river here, or NaN. */
    double waterTop(double x, double z) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return Double.NaN;
        double best = Double.NaN;
        for (int[] ref : host.index[r * host.lm.cols + c]) {
            if (ref[0] == 5) {
                Lake lk = host.lakes.get(ref[1]);
                double e = lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z);
                if (e >= -2) { double v = lakeLevel(lk) + 3; if (Double.isNaN(best) || v > best) best = v; }
            } else if (ref[0] == 4) {
                River rv = host.rivers.get(ref[1]);
                int s = ref[2];
                double[] p = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
                if (p[0] - riverHalfWidth(rv, s, p[1]) <= 2) { double v = riverLevel(rv, rv.pt[s] + (rv.pt[s + 1] - rv.pt[s]) * p[1]) + 2; if (Double.isNaN(best) || v > best) best = v; }
            }
        }
        return best;
    }

    /** Whether a river's water (or its 2-block margin) is here. */
    boolean riverHere(double x, double z) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return false;
        for (int[] ref : host.index[r * host.lm.cols + c]) {
            if (ref[0] != 4) continue;
            River rv = host.rivers.get(ref[1]);
            int s = ref[2];
            double[] p = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            if (p[0] - riverHalfWidth(rv, s, p[1]) <= 2) return true;
        }
        return false;
    }

    /** Broad fade used only to steer vanilla ridge/weirdness into a natural river valley. */
    public static final double RIVER_VALLEY_FADE = 48;

    /** The shaped height of a round lake's bank at (x, z) (the water level inside it, the natural ground past it), or NaN. */
    public double lakeBankHeight(String name, double x, double z) {
        for (Lake lk : host.lakes) {
            if (lk.radius <= 0 || !lk.name.equals(name)) continue;
            double level = lakeLevel(lk), e = roundInside(lk, x, z);
            if (e >= 0) return level;
            double d = -e, nat = host.townShape.naturalNear(x, z);
            double bankW = Math.max(lk.bank, Math.min(LAKE_BANK_MAX, Math.abs(nat - level - 1) * LAKE_SLOPE));
            return d >= bankW ? nat : level + 1 + (nat - level - 1) * smoothstep(0, bankW, d);
        }
        return Double.NaN;
    }

    /**
     * A round lake (by name) seen from (x, z): {centre x, centre z, radius, distance from its centre at which its shaping ends
     * in that direction (shore + bank + fade)}, or null.
     */
    /**
     * How far inside a round lava lake's shore this point is (positive in the lava, negative out on its banks), for the
     * nearest such lake within `margin` blocks of its shore; NaN if there is none.
     */
    public double lavaShore(double x, double z, double margin) {
        double best = Double.NaN;
        for (Lake lk : host.lakes) {
            if (lk.radius <= 0 || !"lava".equals(lk.fluid)) continue;
            double e = roundInside(lk, x, z);
            if (e > -margin && (Double.isNaN(best) || e > best)) best = e;
        }
        return best;
    }

    public double[] lakeReach(String name, double x, double z) {
        for (Lake lk : host.lakes) {
            if (lk.radius <= 0 || !lk.name.equals(name)) continue;
            // the natural ground out on the bank in that direction (the bank slopes to the ground at each column)
            double dd = Math.max(1e-6, Math.hypot(x - lk.cx, z - lk.cz)), pr = lk.radius * 1.25 + LAKE_BANK_MAX * 0.5;
            double level = lakeLevel(lk), nat = host.townShape.naturalNear(lk.cx + (x - lk.cx) / dd * pr, lk.cz + (z - lk.cz) / dd * pr);
            double bankW = Math.max(lk.bank, Math.min(LAKE_BANK_MAX, Math.abs(nat - level - 1) * LAKE_SLOPE));
            return new double[]{lk.cx, lk.cz, lk.radius, lk.radius * 1.25 + bankW + LAKE_FADE};
        }
        return null;
    }

    /** Densify a river's atlas points (at most ~100 blocks apart, levels interpolated) and meander it ({x, z, levels or null}). */
    double[][] meanderRiver(double[] nx, double[] nz, double[] lv, int seed) {
        List<double[]> d = new ArrayList<>();
        for (int i = 0; i < nx.length; i++) {
            if (i > 0) {
                double len = Math.hypot(nx[i] - nx[i - 1], nz[i] - nz[i - 1]);
                int parts = Math.max(1, (int) Math.ceil(len / 100));
                for (int k = 1; k < parts; k++) {
                    double f = (double) k / parts;
                    d.add(new double[]{nx[i - 1] + (nx[i] - nx[i - 1]) * f, nz[i - 1] + (nz[i] - nz[i - 1]) * f,
                            lv == null ? Double.NaN : lv[i - 1] + (lv[i] - lv[i - 1]) * f});
                }
            }
            d.add(new double[]{nx[i], nz[i], lv == null ? Double.NaN : lv[i]});
        }
        int n = d.size();
        double[] x = new double[n], z = new double[n], l = new double[n];
        for (int i = 0; i < n; i++) { x[i] = d.get(i)[0]; z[i] = d.get(i)[1]; l[i] = d.get(i)[2]; }
        if (n < 3) return new double[][]{x, z, lv == null ? null : l};
        List<Object> anchors = new ArrayList<>();
        for (int i = 0; i < n; i++) anchors.add(null);
        double[][] w = host.wobble(x, z, anchors, seed);
        double[] l2 = null;
        if (lv != null) {
            l2 = new double[w[0].length];
            for (int j = 0; j < l2.length; j++) { int i = j / 2; l2[j] = (j % 2 == 0 || i + 1 >= n) ? l[i] : (l[i] + l[i + 1]) / 2; }
        }
        return new double[][]{w[0], w[1], l2};
    }

    /**
     * Move a river's line onto the low ground within RIVER_SEEK blocks to either side (smoothly, ends fixed), so it runs
     * down valleys instead of cutting a slot through high ground.
     */
    void seekValley(River rv) {
        int n = rv.px.length;
        if (n < 6) return;
        List<double[]> mouthKeep = mouthKeep();
        double[] off = new double[n], nxs = new double[n], nzs = new double[n];
        for (int k = 0; k < n; k++) {
            double dx = rv.px[Math.min(n - 1, k + 1)] - rv.px[Math.max(0, k - 1)], dz = rv.pz[Math.min(n - 1, k + 1)] - rv.pz[Math.max(0, k - 1)];
            double len = Math.hypot(dx, dz);
            if (len < 1e-6) continue;
            nxs[k] = -dz / len; nzs[k] = dx / len;
            if (k % 3 != 0 && k != n - 1) { off[k] = Double.NaN; continue; } // sampled every third point, interpolated below
            double best = Double.MAX_VALUE;
            for (double o = -RIVER_SEEK; o <= RIVER_SEEK; o += 24) {
                double qx = rv.px[k] + nxs[k] * o, qz = rv.pz[k] + nzs[k] * o;
                if (host.lm.sdfBlocks(host.lm.gu(qx), host.lm.gv(qz)) < 0 && Math.abs(o) > 0) continue; // never out to sea
                double cost = host.estimate(qx, qz) + 0.08 * Math.abs(o);
                if (overMouth(mouthKeep, qx, qz, rv.halfWidth * RIVER_WIDTH_MAX)) cost += 10000;
                if (cost < best) { best = cost; off[k] = o; }
            }
        }
        for (int k = 0; k < n; k++) if (Double.isNaN(off[k])) {
            int a = k - k % 3, b = Math.min(n - 1, a + 3);
            off[k] = off[a] + (off[b] - off[a]) * (k - a) / (double) Math.max(1, b - a);
        }
        // Smooth the offsets (a wide moving average, twice) and fade them in from both ends.
        for (int pass = 0; pass < 2; pass++) {
            double[] sm = new double[n];
            for (int k = 0; k < n; k++) {
                double sum = 0; int c = 0;
                for (int j = Math.max(0, k - 6); j <= Math.min(n - 1, k + 6); j++) { sum += off[j]; c++; }
                sm[k] = sum / c;
            }
            off = sm;
        }
        double moved = 0;
        for (int k = 0; k < n; k++) {
            double f = smoothstep(0, 8, Math.min(k, n - 1 - k));
            rv.px[k] += nxs[k] * off[k] * f;
            rv.pz[k] += nzs[k] * off[k] * f;
            moved = Math.max(moved, Math.abs(off[k] * f));
        }
        rv.arc = null;
        if (moved > 8) CobbleRegions.LOG.info("[Cobble Regions] River {}: moved onto the low ground nearby (up to {} blocks)", rv.name, (int) moved);
        // The smoothing can bring the line back over a mouth: push it clear there with a smooth sideways bend.
        for (int pass = 0; pass < 4; pass++) {
            double[] add = new double[n];
            boolean any = false;
            for (int k = 1; k < n - 1; k++) {
                if (!overMouth(mouthKeep, rv.px[k], rv.pz[k], rv.halfWidth * RIVER_WIDTH_MAX)) continue;
                double need = Double.NaN;
                for (double e = 4; e <= RIVER_SEEK + 48 && Double.isNaN(need); e += 4)
                    for (double sg : new double[]{1, -1}) {
                        double qx = rv.px[k] + nxs[k] * e * sg, qz = rv.pz[k] + nzs[k] * e * sg;
                        if (host.lm.sdfBlocks(host.lm.gu(qx), host.lm.gv(qz)) < 0 || overMouth(mouthKeep, qx, qz, rv.halfWidth * RIVER_WIDTH_MAX)) continue;
                        need = (e + 4) * sg; break;
                    }
                if (Double.isNaN(need)) continue;
                any = true;
                for (int j = Math.max(1, k - BEND_REACH); j <= Math.min(n - 2, k + BEND_REACH); j++) {
                    double v = need * 0.5 * (1 + Math.cos(Math.PI * (j - k) / (BEND_REACH + 1)));
                    if (Math.abs(v) > Math.abs(add[j])) add[j] = v;
                }
            }
            if (!any) break;
            for (int k = 0; k < n; k++) { rv.px[k] += nxs[k] * add[k]; rv.pz[k] += nzs[k] * add[k]; }
            rv.arc = null;
        }
        // A river whose planned end lies on a cave mouth (Hoenn river 5 rising at Fiery Path's entrance) can't be bent off
        // it: the end is fixed. It starts (or ends) just short of the mouth instead.
        double wmax = rv.halfWidth * RIVER_WIDTH_MAX;
        int a = 0, b = n - 1;
        while (a < n / 3 && (overMouth(mouthKeep, rv.px[a], rv.pz[a], wmax) || overMouth(mouthKeep, rv.px[a + 1], rv.pz[a + 1], wmax))) a++;
        while (b > n - 1 - n / 3 && (overMouth(mouthKeep, rv.px[b], rv.pz[b], wmax) || overMouth(mouthKeep, rv.px[b - 1], rv.pz[b - 1], wmax))) b--;
        if (a > 0 || b < n - 1) {
            rv.first = a; rv.last = b;
            CobbleRegions.LOG.info("[Cobble Regions] River {}: its {} kept short of a cave mouth", rv.name, a > 0 && b < n - 1 ? "ends are" : a > 0 ? "source is" : "end is");
        }
        for (int k = a; k <= b; k++) if (overMouth(mouthKeep, rv.px[k], rv.pz[k], wmax)) {
            String cave = "?";
            for (double[] m : mouthKeep) if (project(m[0], m[1], m[2], m[3], rv.px[k], rv.pz[k])[0] < rv.halfWidth + m[4] + 8) { cave = host.tunnels.get((int) m[5]).name; break; }
            CobbleRegions.LOG.warn("[Cobble Regions] River {} still runs over {}'s shallow passage at {} {} (point {} of {})", rv.name, cave, (int) rv.px[k], (int) rv.pz[k], k, n);
            break;
        }
    }

    /**
     * How far into a cave route from a surface mouth a river must keep off the passage. There the floor has only begun to
     * ramp down (RAMP_GRADE), so a river channel over it cuts its roof open: Wayward Cave's passage ran under the Route 205
     * river 2 blocks below the water, right behind its mouth, and the river poured into an open trench.
     */
    static final double MOUTH_KEEP = 72;

    /** How far in front of a surface mouth (its level approach) a river must keep off. */
    static final double MOUTH_FRONT = 24;

    /** Points either side of a river point pushed off a mouth that bend with it (the line has a point every ~6 blocks). */
    static final int BEND_REACH = 12;

    /** Line segments {x0, z0, x1, z1, half width} a river must keep off: each cave route's passage near its surface mouths
     *  and the approach in front of them. */
    List<double[]> mouthKeep() {
        List<double[]> out = new ArrayList<>();
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            double L = t.length();
            for (boolean atA : new boolean[]{true, false}) {
                if (!t.surfaceEnd(atA)) continue;
                double[] m = mouthDir(t, atA);
                out.add(new double[]{m[0], m[1], m[0] + m[2] * MOUTH_FRONT, m[1] + m[3] * MOUTH_FRONT, t.halfWidth, host.tunnels.indexOf(t)});
                double prev = atA ? 0 : L;
                for (double d = 16; d <= Math.min(MOUTH_KEEP, L) + 1e-6; d += 16) {
                    double s0 = prev, s1 = atA ? Math.min(L, d) : Math.max(0, L - d);
                    double[] p0 = t.pointAt(s0), p1 = t.pointAt(s1);
                    out.add(new double[]{p0[0], p0[1], p1[0], p1[1], t.halfWidth, host.tunnels.indexOf(t)});
                    prev = s1;
                }
            }
        }
        return out;
    }

    /** Whether a river of half width hw centred at (x, z) would lie over one of the keep-off segments (with 8 blocks of bank). */
    static boolean overMouth(List<double[]> keep, double x, double z, double hw) {
        for (double[] k : keep) if (project(k[0], k[1], k[2], k[3], x, z)[0] < hw + k[4] + 8) return true;
        return false;
    }

    /**
     * Geometry-only atlas river signal for the ridge/weirdness density function. This deliberately does not call
     * {@link #column(int, int)} or the terrain estimator: density evaluation itself calls this method.
     */
    public double riverValleyWeight(double x, double z) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return 0;
        double best = 0;
        for (int[] ref : host.index[r * host.lm.cols + c]) {
            if (ref[0] != 4) continue;
            River rv = host.rivers.get(ref[1]);
            int s = ref[2];
            double[] pr = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            double d = pr[0] - riverHalfWidth(rv, s, pr[1]);
            double w = d <= 0 ? 1 : 1 - smoothstep(0, RIVER_VALLEY_FADE, d);
            best = Math.max(best, w);
        }
        return best;
    }

    /**
     * Ridge/weirdness at (x, z) steered so vanilla makes an atlas river's valley there. Vanilla's rivers are where the
     * weirdness noise crosses zero: |w| below 0.05 is its river biome, and its terrain spline drops the ground below sea
     * level for a little beyond that (the aquifer fills it with sea-level water). Its own zero crossings are as wide as
     * the noise happens to make them; here |w| is held to a V across the river instead: 0.05 at the river's edge (so the
     * river biome is as wide as the river), then rising steeply up the banks until it meets the natural noise. Only ever
     * pulls |w| down, keeps its sign (which picks biome variants), and fades back to the natural value well out from the
     * river, inside the river's index margin, so it never steps. A broad blend toward zero (every |w| scaled down over
     * ~50 blocks) made lakes 60-150 blocks wide instead of rivers.
     */
    public double riverRidges(double x, double z, double natural) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return natural;
        double a = Math.abs(natural), best = a;
        for (int[] ref : host.index[r * host.lm.cols + c]) {
            if (ref[0] != 4) continue;
            River rv = host.rivers.get(ref[1]);
            int s = ref[2];
            double[] pr = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            double hw = riverHalfWidth(rv, s, pr[1]), dc = pr[0], edge = dc - hw;
            if (edge >= RIVER_RIDGE_OUT) continue;
            double bank = Math.max(4, hw * 0.5);
            double v = edge <= 0 ? RIVER_RIDGE_EDGE * dc / hw : RIVER_RIDGE_EDGE + RIVER_RIDGE_BANK * edge / bank;
            v = Math.min(a, v);
            v += (a - v) * smoothstep(RIVER_RIDGE_KEEP, RIVER_RIDGE_OUT, edge);
            best = Math.min(best, v);
        }
        return Math.copySign(best, natural);
    }

    /** riverRidges: |weirdness| at a river's edge, its rise per bank width beyond, and where it fades back to natural. */
    static final double RIVER_RIDGE_EDGE = 0.05, RIVER_RIDGE_BANK = 0.15, RIVER_RIDGE_KEEP = 40, RIVER_RIDGE_OUT = 70;

    /** Static validator invariant: every river segment centre must be indexed into the valley-noise mask. */
    public boolean riverValleysIndexed() {
        for (River rv : host.rivers) for (int s = rv.first; s < rv.lastSeg(); s++) {
            double x = (rv.px[s] + rv.px[s + 1]) * 0.5, z = (rv.pz[s] + rv.pz[s + 1]) * 0.5;
            if (riverValleyWeight(x, z) < 0.999) return false;
        }
        return true;
    }

    /** River water level at a position along it: interpolated between its points, or sea level. */
    double riverLevel(River rv, double t) {
        if (rv.levels == null) return host.seaLevel() - 1;
        double[] lv = fittedLevels(rv);
        int i = (int) Math.floor(t);
        if (i >= lv.length - 1) return lv[lv.length - 1];
        double f = t - i;
        return lv[i] * (1 - f) + lv[i + 1] * f;
    }

    /**
     * A river never runs above the land: at each point its water stays at least 2 blocks under the lowest natural ground
     * across the channel and its banks (so the banks only ever cut down), and it never rises toward the mouth. Without
     * this a planned level could sit above the real terrain and the banks would build an aqueduct.
     */
    double[] fittedLevels(River rv) {
        double[] lv = rv.fitted;
        if (lv != null) return lv;
        int n = rv.levels.length;
        lv = new double[n];
        for (int i = 0; i < n; i++) {
            int k = 0;   // the smoothed-line point at original point i
            while (k < rv.pt.length - 1 && rv.pt[k] < i) k++;
            int k0 = Math.max(0, k - 1), k1 = Math.min(rv.pt.length - 1, k + 1);
            double dx = rv.px[k1] - rv.px[k0], dz = rv.pz[k1] - rv.pz[k0], len = Math.hypot(dx, dz);
            double nx = len > 0 ? -dz / len : 0, nz = len > 0 ? dx / len : 0, off = rv.halfWidth + RIVER_BANK;
            double ground = Math.min(host.estimate(rv.px[k], rv.pz[k]),
                    Math.min(host.estimate(rv.px[k] + nx * off, rv.pz[k] + nz * off), host.estimate(rv.px[k] - nx * off, rv.pz[k] - nz * off)));
            lv[i] = Math.max(host.seaLevel() - 1, Math.min(rv.levels[i], ground - 2));
            if (i > 0) lv[i] = Math.min(lv[i], lv[i - 1]);   // downhill toward the mouth only
        }
        if (host.estimator != null) {
            rv.fitted = lv;
            double worst = 0; int low = 0;
            for (int i = 0; i < n; i++) if (rv.levels[i] - lv[i] > 0.5) { low++; worst = Math.max(worst, rv.levels[i] - lv[i]); }
            if (low > 0) CobbleRegions.LOG.info("[Cobble Regions] River {}: {} of {} points lowered to the ground (by up to {} blocks)", rv.name, low, n, (int) worst);
        }
        return lv;
    }

    /**
     * The deepest bed of a water lake over (x, z), out to its bank (its level + 1 - depth), or +infinity: what a cavern's
     * depth and a cave route's cover count from under a lake, not the natural ground the lake was cut into (C-02: Lake
     * Verity's cavern, 49 under the natural ground, lay in the lake itself). Lava craters keep their own plan.
     */
    double lakeBed(double x, double z) {
        double bed = Double.POSITIVE_INFINITY;
        if (host.estimator == null) return bed;
        for (Lake lk : host.lakes) {
            if (!"water".equals(lk.fluid) || lk.radius > 0 && Math.hypot(x - lk.cx, z - lk.cz) > lk.radius * 1.4 + 200) continue;
            double e = lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z);
            if (e >= -lk.bank) bed = Math.min(bed, lakeLevel(lk) + 1 - lk.depth * LAKE_BOWL_MAX - 2);   // the bowl's deepest (basinDepth)
        }
        return bed;
    }

    /** A lake's water level: fixed, or `below` blocks under the median natural ground around its rim. */
    /**
     * How far a lake's bed lies under its water at a point `e` blocks inside its shore: a shelf falling 1 in 3 to the map's
     * depth, then a bowl sinking LAKE_BOWL per block on towards the middle, at most LAKE_BOWL_MAX times the depth, with a
     * gentle roll. L-07: past the shelf the bed was one flat floor, and Lake of Rage (239 blocks across, depth 9) was
     * flat and shallow over nearly all of it.
     */
    public static double basinDepth(Lake lk, double e, double x, double z) {
        double shelf = 3 * (lk.depth - 1), d = Math.min(lk.depth, 1 + e / 3);
        if (e <= shelf) return d;
        double bowl = Math.min(lk.depth * (LAKE_BOWL_MAX - 1), (e - shelf) * LAKE_BOWL);
        return d + bowl + 1.5 * Places.edgeNoise(x, z, 41) * smoothstep(0, 24, e - shelf);
    }

    static final double LAKE_BOWL = 0.08, LAKE_BOWL_MAX = 3;

    double lakeLevel(Lake lk) {
        if (Double.isNaN(lk.below)) return lk.level;
        Double v = lk.rimLevel;
        if (v == null) {
            double[] hs = rimHeights(lk).clone();
            java.util.Arrays.sort(hs);
            // Under the low ground round the shore (the 20th percentile: one ravine or outlet valley mustn't drain a
            // highland lake to sea level), so its banks cut down nearly everywhere.
            // Never under the sea's top water block (sea level - 1, as for rivers): at sea level itself a lake by the
            // coast stood one block over the sea beside it, a step in the water held by a one-block rim (Lake Verity).
            v = Math.max(host.seaLevel() - 1, hs[Math.min(hs.length - 1, (int) (hs.length * lk.rimQuantile))] - lk.below);
            if (host.estimator != null) {   // don't cache the placeholder before the estimator exists
                lk.rimLevel = v;
                CobbleRegions.LOG.info("[Cobble Regions] Lake {}: water at Y {}, natural ground round the shore Y {} (lowest) / {} (median) / {} (highest)",
                        lk.name, (int) Math.floor(v), (int) hs[0], (int) hs[hs.length / 2], (int) hs[hs.length - 1]);
            }
        }
        return v;
    }

    /** The ground at a spot of natural height `nat` once round lakes have shaped their banks (Columns, lake): for pads by a shore. */
    int banked(double x, double z, int nat) {
        double h = nat, best = 0;
        for (Lake lk : host.lakes) {
            if (!(lk.radius > 0)) continue;
            double d = -roundInside(lk, x, z);
            if (d < 0 || d > Places.LAKE_BANK_MAX + Places.LAKE_FADE) continue;
            double w = bankWeight(lk, d, nat);
            if (w > best) { best = w; h = nat + (bankHeight(lk, d, nat) - nat) * w; }
        }
        return (int) Math.round(h);
    }

    private double bankWidth(Lake lk, double nat) {
        double level = lakeLevel(lk);
        // L-09: where the land falls away below the water (a gully, a valley head by the shore) the bank stays level a
        // way out before it goes down, wide enough to walk round the lake and never a drop at the water's edge.
        if (nat < level) return Math.min(Places.LAKE_BANK_MAX, Math.max(Columns.LAKE_BROW * 3, Columns.LAKE_BROW + (level - nat) * Places.LAKE_SLOPE));
        return Math.max(lk.bank, Math.min(Places.LAKE_BANK_MAX, Math.abs(nat - level - 1) * Places.LAKE_SLOPE));
    }

    /** How much a round lake shapes the ground `d` blocks outside its shore, where the natural ground is `nat`. */
    double bankWeight(Lake lk, double d, double nat) {
        double bankW = bankWidth(lk, nat);
        return d <= bankW ? 1 : 1 - smoothstep(bankW, bankW + Places.LAKE_FADE, d);
    }

    /** And the height it shapes it to. */
    double bankHeight(Lake lk, double d, double nat) {
        double level = lakeLevel(lk);
        double brow = nat < level ? Columns.LAKE_BROW * Math.min(1, (level - nat) / 8) : 0;
        return level + 1 + (nat - level - 1) * smoothstep(brow, bankWidth(lk, nat), d);
    }

    /** Natural ground just outside a round lake's shore, every 15 degrees (the shore wobbles with the angle). */
    double[] rimHeights(Lake lk) {
        double[] hs = lk.rimH;
        if (hs == null) {
            hs = new double[24];
            for (int i = 0; i < hs.length; i++) {
                double a = i * Math.PI * 2 / hs.length, ca = Math.cos(a), sa = Math.sin(a);
                double rr = lk.radius;   // find the wobbly shore along this ray, then sample 6 blocks beyond it
                for (int k = 0; k < 8; k++) rr += roundInside(lk, lk.cx + ca * rr, lk.cz + sa * rr);
                hs[i] = host.estimate(lk.cx + ca * (rr + 6), lk.cz + sa * (rr + 6));
            }
            if (host.estimator != null) lk.rimH = hs;
        }
        return hs;
    }

    /** The CobbleRegions lake whose water is at (x, z), or null. */
    public Lake lakeAt(double x, double z) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return null;
        for (int[] ref : host.index[r * host.lm.cols + c]) {
            if (ref[0] != 5) continue;
            Lake lk = host.lakes.get(ref[1]);
            if ((lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z)) >= 0) return lk;
        }
        return null;
    }

    /** Signed distance in blocks to the edge of a cell set: positive inside, negative outside (to ~2 cells). */
    double signedInside(boolean[] member, double x, double z) {
        int c0 = host.col(x), r0 = host.row(z);
        boolean in = r0 >= 0 && c0 >= 0 && r0 < host.lm.rows && c0 < host.lm.cols && member[r0 * host.lm.cols + c0];
        double best = 3.0 * host.lm.cell;
        for (int dr = -2; dr <= 2; dr++) for (int dc = -2; dc <= 2; dc++) {
            int r = r0 + dr, c = c0 + dc;
            boolean m = r >= 0 && c >= 0 && r < host.lm.rows && c < host.lm.cols && member[r * host.lm.cols + c];
            if (m == in) continue;
            double x0 = host.lm.originX + (double) c * host.lm.cell, z0 = host.lm.originZ + (double) r * host.lm.cell;
            double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + host.lm.cell));
            double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + host.lm.cell));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return in ? best : -best;
    }

    /** Top water/ice block of the planned lake containing this point, or {@link Integer#MIN_VALUE} outside a lake. */
    public int lakeSurfaceAt(double x, double z) {
        Lake lk = lakeAt(x, z);
        return lk == null ? Integer.MIN_VALUE : (int) Math.floor(lakeLevel(lk));
    }

    /** {@link #lakeInside} over every lake except crater lakes. */
    double landLakeInside(double x, double z) {
        double best = -1e9;
        for (Lake lk : host.lakes) {
            if (lk.crater) continue;
            if (lk.radius > 0 && Math.hypot(x - lk.cx, z - lk.cz) > lk.radius * 1.4 + 200) continue;
            best = Math.max(best, lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z));
        }
        return best;
    }

    public double lakeInside(double x, double z) {
        double best = -1e9;
        for (Lake lk : host.lakes) {
            if (lk.radius > 0 && Math.hypot(x - lk.cx, z - lk.cz) > lk.radius * 1.4 + 200) continue;
            best = Math.max(best, lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z));
        }
        return best;
    }
}
