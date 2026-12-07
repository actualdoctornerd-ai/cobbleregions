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
public final class CaveTrails {
    private final Places host;

    CaveTrails(Places host) { this.host = host; }

    static final double SIDE_MIN_ROUTE = 400, SIDE_R = 64, SIDE_PASSAGE = 110, SIDE_HALF = 3.5;

    static final int SIDE_RUINS = 4;

    /** A side cavern's floor (its passage's end, where its ruins stand). */
    public double sideFloor(SideCavern sc) { return trailFloor(sc.passage, 1); }

    /** Adds a side cavern off route t, on whichever side and near whichever middle point is clear of other caves. */
    void addSideCavern(Tunnel t) {
        int h = t.name.hashCode(), side0 = (h & 1) == 0 ? 1 : -1;
        for (double frac : new double[]{0.5, 0.4, 0.6}) for (int k = 0; k < 2; k++) {
            int side = k == 0 ? side0 : -side0;
            double s = t.length() * frac;
            double[] p = pointOn(t, s);
            double nx = -p[3] * side, nz = p[2] * side;   // across the route, to this side
            double out = t.halfWidth + SIDE_PASSAGE + SIDE_R * 0.8;
            double cx = p[0] + nx * out, cz = p[1] + nz * out;
            if (!clearForSideCavern(cx, cz, SIDE_R)) continue;
            int hh = h * 31 + k;
            double drop = -12 - Math.floorMod(hh >>> 5, 9);   // the passage winds down 12-20 blocks
            Trail tr = new Trail(t.name + " side passage", t.style, List.of(), wigglePath(p[0], p[1], cx, cz, 12, hh), t, s, null, drop, false);
            tr.half = SIDE_HALF;
            host.trails.add(tr);
            SideCavern sc = new SideCavern(t.name + " side cavern", t.style, cx, cz, SIDE_R, tr);
            double in = Math.atan2(-nz, -nx), a0 = (Math.floorMod(hh >>> 9, 360)) * Math.PI / 180;
            for (int i = 0; i < SIDE_RUINS + 2 && sc.ruins.size() < SIDE_RUINS; i++) {
                double a = a0 + i * 2 * Math.PI / (SIDE_RUINS + 1);
                double diff = Math.abs(Math.atan2(Math.sin(a - in), Math.cos(a - in)));
                if (diff < 0.7) continue;   // not across the way in
                sc.ruins.add(new double[]{cx + Math.cos(a) * SIDE_R * 0.55, cz + Math.sin(a) * SIDE_R * 0.55});
                sc.ruinIds.add(ruinFor(t.style, t.ruin, hh * 7 + i));
            }
            host.sideCaverns.add(sc);
            CobbleRegions.LOG.info("[Cobble Regions] {}: side cavern at {}, {} ({} ruins), passage from s {}", t.name, (int) cx, (int) cz, sc.ruins.size(), (int) s);
            return;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: no room for a side cavern (other caves nearby)", t.name);
    }

    /** Whether a side cavern of radius r at (x, z) stays clear of every cave route, cavern and other side cavern. */
    boolean clearForSideCavern(double x, double z, double r) {
        for (Tunnel o : host.tunnels) for (int i = 0; i < o.px.length; i++) if (Math.hypot(x - o.px[i], z - o.pz[i]) < r + o.halfWidth + 24) return false;
        for (Cavern cv : host.caverns) for (int i = 0; i < cv.member.length; i++)
            if (cv.member[i] && Math.hypot(x - host.cx(i % host.lm.cols), z - host.cz(i / host.lm.cols)) < r + host.lm.cell) return false;
        for (SideCavern o : host.sideCaverns) if (Math.hypot(x - o.cx, z - o.cz) < r + o.radius + 40) return false;
        return true;
    }

    /** A side cavern's chambers at a column `e` blocks inside its (wobbly) edge: {floor, roof, open} or null. */
    double[] sideHall(SideCavern sc, double e, double x, double z, double shapedTop) {
        if (host.estimator == null || cheese == null) return null;
        double sf = sideFloor(sc);
        double keep = smoothstep(10, 30, Math.hypot(x - sc.cx, z - sc.cz));   // level round its middle and each ruin
        for (double[] r : sc.ruins) keep = Math.min(keep, smoothstep(14, 30, Math.hypot(x - r[0], z - r[1])));
        double ew = Math.min(e - 10, (0.45 - cheese(x * 0.6, 47000, z * 0.6)) * 90 + (1 - keep) * 200);
        if (ew <= 0) return null;
        double floor = Math.round(sf + keep * 12 * smoothCheese(x, z, 0.6, 43000, 16));
        double open = smoothstep(0, 24, ew);
        double head = 12 + open * (12 + 18 * Math.max(0, Math.min(1, 0.5 + cheese(x * 0.6, 45000, z * 0.6))));
        double roof = Math.min(floor + head, coverGround(x, z) - CAVERN_COVER);
        if (!Double.isNaN(shapedTop)) roof = Math.min(roof, shapedTop - CAVERN_COVER);
        if (roof < floor + 5) return null;
        return new double[]{floor, roof, open, keep < 0.5 ? LEVEL_CLEAR : 0};
    }

    /** Grid points closer than this count in full in coverGround; farther ones count COVER_FADE higher per block. */
    static final double COVER_NEAR = 6, COVER_FADE = 1.5;

    /**
     * The ground chamber roofs keep their cover under: the lowest estimated ground on the 8-block grid round (x, z), a
     * point's estimate counting in full within COVER_NEAR blocks and rising COVER_FADE per block beyond (the interpolated
     * estimate missed a narrow valley over Mt. Moon, whose route then opened to the sky). A plain minimum over the grid
     * cut 20-block square drops into Dark Cave's chamber roofs wherever one point read low; this makes it a rounded bulge.
     */
    double coverGround(double x, double z) {
        int gx = (int) Math.floor(x / 8) * 8, gz = (int) Math.floor(z / 8) * 8;
        double m = host.townShape.naturalNear(x, z);
        for (int i = -2; i <= 3; i++) for (int j = -2; j <= 3; j++) {
            double nx = gx + i * 8, nz = gz + j * 8, d = Math.hypot(nx - x, nz - z);
            m = Math.min(m, host.estimate(nx, nz) + Math.max(0, d - COVER_NEAR) * COVER_FADE);
        }
        return m;
    }

    /** How far above a summit pad (a landmark's levelled pad on plateau tiles) the plateau round it may rise. */
    static final double SUMMIT_RISE = 6;

    /** The height nothing may rise above here (a summit's plateau: its pad + SUMMIT_RISE, lifting away over the tile
     *  where the plateau fades out), or NaN where no summit caps the ground. */
    double summitCap(double x, double z) {
        if (host.estimator == null) return Double.NaN;
        List<LandPad> sp = host.summitPads;
        if (sp == null) {
            sp = new ArrayList<>();
            for (LandPad lp : host.landPads) {
                double[] c = lp.circles[0];
                double[] w = host.lm.plateau(host.lm.gu(c[0]), host.lm.gv(c[1]));
                if (w != null && w[0] >= 0.99) sp.add(lp);
            }
            host.summitPads = sp;
        }
        if (sp.isEmpty()) return Double.NaN;
        double[] w = host.lm.plateau(host.lm.gu(x), host.lm.gv(z));
        if (w == null || w[0] <= 0) return Double.NaN;
        double best = Double.NaN;
        for (LandPad lp : sp) {
            double[] c = lp.circles[0];
            if (Math.hypot(x - c[0], z - c[1]) > 8 * host.lm.cell) continue;
            double cap = host.padWork.landPadHeight(lp) + SUMMIT_RISE + Math.pow(1 - w[0], 2) * 300;
            best = Double.isNaN(best) ? cap : Math.min(best, cap);
        }
        return best;
    }

    /** 0..1: how far a chasm opens across a natural route's chamber at arc length s (noise along s; none near the
     *  chamber's ends or where a side trail leaves the route). */
    double chasm(Tunnel t, double s, double fade) {
        if (fade < 0.95) return 0;
        for (Trail tr : host.trails) if (tr.tunnel == t && Math.abs(tr.s - s) < 30) return 0;
        double c = cheese(s * 1.2, 31000, (t.name.hashCode() % 1000) * 11.0);
        return smoothstep(0.25, 0.35, c);
    }

    /** A trail's floor at fraction u (0 at its start, 1 at its end). */
    double trailFloor(Trail tr, double u) {
        double a = tr.tunnel != null ? Math.floor(host.caveWork.tunnelFloor(tr.tunnel, tr.s)) : Math.floor(host.caveWork.cavernFloor(tr.cavern));
        return Math.round(a + tr.drop * smoothstep(0, 1, u));
    }

    /** Whether (x, z) is within `d` blocks of a grotto's middle. */
    public boolean nearGrotto(double x, double z, double d) {
        for (Trail tr : host.trails) if (tr.grotto && Math.hypot(x - tr.gx, z - tr.gz) < d) return true;
        for (SideCavern sc : host.sideCaverns) for (double[] r : sc.ruins) if (Math.hypot(x - r[0], z - r[1]) < d) return true;
        return false;
    }

    /** A grotto's floor (where its ruin stands). */
    public double grottoFloor(Trail tr) { return trailFloor(tr, 1); }

    /** A wiggling path from (ax, az) to (bx, bz): a point every 4 blocks, swinging up to `wiggle` blocks to the side
     *  (none at either end). {px, pz, arc length}. */
    static double[][] wigglePath(double ax, double az, double bx, double bz, double wiggle, int hash) {
        double len = Math.hypot(bx - ax, bz - az);
        int n = Math.max(2, (int) Math.ceil(len / 4));
        double nx = -(bz - az) / len, nz = (bx - ax) / len, k = 1.5 + (hash & 3) * 0.3, ph = ((hash >>> 2) & 7) * 0.7;
        double[] px = new double[n + 1], pz = new double[n + 1], ps = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double u = (double) i / n, w = wiggle * Math.sin(Math.PI * u) * Math.sin(Math.PI * u * k + ph);
            px[i] = ax + (bx - ax) * u + nx * w; pz[i] = az + (bz - az) * u + nz * w;
            if (i > 0) ps[i] = ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
        }
        return new double[][]{px, pz, ps};
    }

    /** Point and unit direction {x, z, dx, dz} on a route's centre line at arc length s. */
    static double[] pointOn(Tunnel t, double s) {
        int k = 0;
        while (k < t.ps.length - 2 && t.ps[k + 1] < s) k++;
        double seg = Math.max(1e-6, t.ps[k + 1] - t.ps[k]), f = Math.max(0, Math.min(1, (s - t.ps[k]) / seg));
        double dx = (t.px[k + 1] - t.px[k]) / seg, dz = (t.pz[k + 1] - t.pz[k]) / seg;
        return new double[]{t.px[k] + (t.px[k + 1] - t.px[k]) * f, t.pz[k] + (t.pz[k + 1] - t.pz[k]) * f, dx, dz};
    }

    /** Cobblemon ruins for a grotto, by the cave's style, or the cave's own (`ruin`: Mt. Moon's moon-stone henge). */
    static List<String> ruinFor(String style, String ruin, int hash) {
        String k = style == null ? "" : style.toLowerCase(java.util.Locale.ROOT);
        String r;
        if (k.contains("ice") || k.contains("frozen") || k.contains("snow")) r = "frozen_altar_ruins";
        else if (k.contains("dark") || k.contains("deep")) r = "decaying_crypt_ruins";
        else if (k.contains("volcan") || k.contains("lava") || k.contains("magma")) r = "sunscorched_shaded_ruins";
        else if (ruin != null) return List.of(ruin);
        else r = new String[]{"toppled_pillars_ruins", "fallen_statue_ruins", "unstable_cave_ruins"}[Math.floorMod(hash, 3)];
        return List.of("cobblemon:ruins/" + r);
    }

    /** Side trails: two off each natural route's middle (on opposite sides), and in each natural cavern one from every
     *  passage end to its middle (the structure) and two out to its farthest tiles. */
    void buildTrails() {
        for (Tunnel t : host.tunnels) {
            if (!t.natural && t.cave && t.endA == null && t.endB == null && t.length() >= SIDE_MIN_ROUTE && naturalCave(t.name)) addSideCavern(t);
            if (!t.natural || t.length() < 500) continue;
            int h = t.name.hashCode(), side = (h & 1) == 0 ? 1 : -1;
            for (int i = 0; i < 2; i++, side = -side) {
                double s = t.length() * (i == 0 ? 0.44 : 0.6);
                double[] p = pointOn(t, s);
                int hh = h * 31 + i;
                double out = t.halfWidth + 48 + Math.floorMod(hh, 9), along = Math.floorMod(hh >>> 4, 31) - 15;
                double bx = p[0] - p[3] * side * out + p[2] * along, bz = p[1] + p[2] * side * out + p[3] * along;
                double drop = Math.floorMod(hh >>> 9, 12) - 8;
                host.trails.add(new Trail(t.name + " grotto " + (i + 1), t.style, ruinFor(t.style, t.ruin, hh >>> 13),
                        wigglePath(p[0], p[1], bx, bz, 6, hh), t, s, null, drop, true));
            }
        }
        for (Cavern cv : host.caverns) {
            if (!cv.natural) continue;
            int h = cv.name.hashCode();
            for (Tunnel t : host.tunnels) for (int end = 0; end < 2; end++) {
                if ((end == 0 ? t.endA : t.endB) != cv) continue;
                int n = end == 0 ? 0 : t.px.length - 1;
                if (Math.hypot(t.px[n] - cv.cx, t.pz[n] - cv.cz) < 24) continue;
                host.trails.add(new Trail(cv.name + " trail", cv.style, List.of(),
                        wigglePath(t.px[n], t.pz[n], cv.cx, cv.cz, 8, h + n), null, 0, cv, 0, false));
            }
            List<double[]> tiles = new ArrayList<>();
            for (int i = 0; i < cv.member.length; i++) if (cv.member[i]) tiles.add(new double[]{host.cx(i % host.lm.cols), host.cz(i / host.lm.cols)});
            List<double[]> picked = new ArrayList<>();
            for (int k = 0; k < 2; k++) {
                double[] best = null; double bd = 100;   // at least 100 blocks from the middle and from the other grotto
                for (double[] c : tiles) {
                    // C-02: not on a cave route: the farthest tiles are often where an entrance passage comes in, and the
                    // grotto's ruin (a CobbleRegions placement, exempt from the tunnel check) stood in Tohjo Falls' and
                    // Seaside Cave's entrance passages, its sand and pits across the walkway
                    if (nearRouteLine(c[0], c[1], GROTTO_R + GROTTO_CLEAR)) continue;
                    double d = Math.hypot(c[0] - cv.cx, c[1] - cv.cz);
                    for (double[] q : picked) d = Math.min(d, Math.hypot(c[0] - q[0], c[1] - q[1]));
                    if (d > bd) { bd = d; best = c; }
                }
                if (best == null) break;
                picked.add(best);
                int hh = h * 31 + k;
                host.trails.add(new Trail(cv.name + " grotto " + (k + 1), cv.style, ruinFor(cv.style, cv.ruin, hh >>> 13),
                        wigglePath(cv.cx, cv.cz, best[0], best[1], 10, hh), null, 0, cv, Math.floorMod(hh >>> 9, 13) - 6, true));
            }
        }
    }

    /** Rock kept between a grotto's dome and a cave route's walkway (a ruin reaches ~12 past the dome's middle). */
    static final double GROTTO_CLEAR = 16;

    /** Whether a cave route's walkway (centre line plus half width) lies within `d` blocks of (x, z). */
    boolean nearRouteLine(double x, double z, double d) {
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            for (int i = 0; i < t.px.length - 1; i++)
                if (project(t.px[i], t.pz[i], t.px[i + 1], t.pz[i + 1], x, z)[0] < d + t.halfWidth) return true;
        }
        return false;
    }
}
