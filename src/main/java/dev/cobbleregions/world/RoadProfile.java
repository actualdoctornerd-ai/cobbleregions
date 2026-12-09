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
public final class RoadProfile {
    private final Places host;

    RoadProfile(Places host) { this.host = host; }

    /** Road grade (surface height) at arc length s: the smoothed, grade-limited profile. */
    public double roadHeightAt(Road r, double s) {
        double[] p = profile(r);
        double f = Math.max(0, Math.min(p.length - 1, s / r.profileStep));
        int i = (int) Math.floor(f);
        if (i >= p.length - 1) return p[p.length - 1];
        double t = f - i;
        return p[i] * (1 - t) + p[i + 1] * t;
    }

    /** Distance along road r from arc length s to an end of it at a cave route's surface mouth (infinite if none). */
    double mouthDistance(Road r, double s) {
        double best = Double.POSITIVE_INFINITY;
        int last = r.nx.length - 1;
        for (int i : new int[]{0, last}) {
            if (!(r.nodeAnchor[i] instanceof Tunnel tu) || !tu.cave) continue;
            boolean atA = tu.nearerA(r.nx[i], r.nz[i]);
            if (!tu.surfaceEnd(atA)) continue;
            best = Math.min(best, Math.abs(s - (i == 0 ? 0 : r.length())));
        }
        return best;
    }

    /** Debugging: -Dcobbleregions.logBridges=true logs every bridge span as its road's profile is worked out. */
    static final boolean LOG_BRIDGES = Boolean.getBoolean("cobbleregions.logBridges");

    /** Debugging: works out every road's profile now (with logBridges, lists every bridge in the world). */
    public void profileAllRoads() { for (Road r : host.roads) profile(r); }

    /**
     * Debugging (-Dcobbleregions.dumpRoads=file, optional -Dcobbleregions.dumpBox=x0,z0,x1,z1): every road's centre line
     * every 2 blocks as CSV (road, s, x, z, grade, planned surface Y, flags: B bridge, T bore, S sea gap, W town), for the
     * route-continuity audit (R-01) that compares it with a generated world.
     */
    public void dumpRoads(java.io.Writer w, int[] box, java.util.function.BiFunction<Integer, Integer, Column> column) throws java.io.IOException {
        for (Road r : host.roads) {
            if (box != null && (r.maxX < box[0] || r.minX > box[2] || r.maxZ < box[1] || r.minZ > box[3])) continue;
            for (double s = 0; s <= r.length(); s += 2) {
                double[] q = r.at(s);
                int x = (int) Math.floor(q[0]), z = (int) Math.floor(q[1]);
                if (box != null && (x < box[0] || x > box[2] || z < box[1] || z > box[3])) continue;
                Column c = column.apply(x, z);
                String f = (r.spanAt(s) != null ? "B" : "") + (r.boreAt(s) >= 0 ? "T" : "") + (r.seaGapAt(s) ? "S" : "") + (townAt(r, s) != null ? "W" : "");
                w.write(String.format(java.util.Locale.ROOT, "%s,%.0f,%d,%d,%.2f,%d,%s,%s%n", r.name.replace(',', ';'), s, x, z, roadHeightAt(r, s),
                        c == null ? -999 : surfaceY(c.flatH()), f, c == null || c.road() == null ? "-" : c.road() == r ? "own" : c.road().name.replace(',', ';')));
            }
        }
    }

    /** Debugging (-Dcobbleregions.probe): a road's nodes with their anchors and pinned heights, and its grade every 5 blocks. */
    public String describeRoad(Road r) {
        StringBuilder sb = new StringBuilder(r.name).append(" L=").append((int) r.length()).append(" nodes:");
        for (int i = 0; i < r.nx.length; i++) {
            Object a = r.nodeAnchor[i];
            double si = i == 0 ? 0 : i == r.nx.length - 1 ? r.length() : nodeArc(r, i);
            sb.append(String.format(" [s%.0f %.0f,%.0f %s %s]", si, r.nx[i], r.nz[i],
                    a == null ? "-" : a instanceof Town t ? "town:" + t.name + "@" + String.format("%.1f", (double) host.townShape.townHeight(t)) : a instanceof Tunnel t ? "tunnel:" + t.name : a.getClass().getSimpleName(),
                    a == null || a instanceof String ? "" : String.format("%.1f", rawNode(r, i))));
        }
        sb.append(" grade:");
        for (double s = 0; s <= r.length() + 1e-6; s += 5) sb.append(String.format(" %.0f:%.1f", s, roadHeightAt(r, s)));
        double[] pg = r.plannedGround;
        if (pg != null && r.profileStep > 0) {
            sb.append(" planned ground:");
            for (int k = 0; k < pg.length; k++) sb.append(String.format(" %.0f:%.0f", k * r.profileStep, pg[k]));
        }
        sb.append(" spans:");
        for (double[] sp : r.spans) sb.append(String.format(" %.0f..%.0f(%s, drop %.0f)", sp[0], sp[1], sp[2] == 2 ? "stone" : "wood", sp[3]));
        return sb.toString();
    }

    /** Width of the slope beside the road at arc length s: about 1 in 2 for its cut or fill, at least MIN_BLEND. */
    double marginAt(Road r, double s) {
        double[] d = r.depth;
        // Near a town end the corridor blends wider, so the road's slopes and the town's ring meet as one surface.
        double near = Math.min(r.startTown() != null ? s : 1e9, r.endTown() != null ? r.length() - s : 1e9);
        double min = near < TOWN_EASE ? MIN_BLEND + (MAX_BLEND - MIN_BLEND) * (1 - near / TOWN_EASE) : MIN_BLEND;
        if (d == null) return min;
        int k = (int) Math.round(Math.max(0, Math.min(d.length - 1, s / r.profileStep)));
        return Math.max(min, Math.min(MAX_BLEND, d[k] * 2));
    }

    /** Corridor shaping `edge` blocks past a road edge whose grade is h: {shape weight, core weight, height}, or null beyond it. */
    double[] corridor(double x, double z, double edge, double h, double blend) { return corridor(x, z, edge, h, blend, false); }

    /** As above; with weightsOnly the height is left at the grade (no ground estimates: Columns.column's surfaceOnly). */
    double[] corridor(double x, double z, double edge, double h, double blend, boolean weightsOnly) {
        double inner = SHOULDER + blend, reach = inner + OUTER_FADE;
        if (edge >= reach) return null;
        if (edge <= SHOULDER) return new double[]{1, 1, h};
        double cw = 1 - smoothstep(SHOULDER, inner, edge);
        if (weightsOnly) return new double[]{edge <= inner ? 1 : 1 - smoothstep(inner, reach, edge), edge <= inner ? cw : 0, h};
        double lp = smoothNatural(x, z);
        if (edge <= inner) return new double[]{1, cw, lp + (h - lp) * cw};
        double f = smoothstep(inner, reach, edge);
        return new double[]{1 - f, 0, lp + (host.townShape.naturalNear(x, z) - lp) * f};
    }

    /**
     * A low-pass of the natural ground: on a 16-block grid, each node the mean of the estimates on the 8-block grid within
     * 16 blocks of it (5 x 5), interpolated smoothly between nodes. One-block noise and small knolls are gone; hills stay.
     */
    double smoothNatural(double x, double z) {
        int gx = (int) Math.floor(x / 16), gz = (int) Math.floor(z / 16);
        double fx = x / 16 - gx, fz = z / 16 - gz;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = smoothNode(gx, gz), b = smoothNode(gx + 1, gz), c = smoothNode(gx, gz + 1), d = smoothNode(gx + 1, gz + 1);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    double smoothNode(int gx, int gz) {
        long key = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
        Double v = host.smoothCache.get(key);
        if (v != null) return v;
        double sum = 0;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) sum += Math.max(host.seaLevel(), host.estimate(gx * 16 + i * 8, gz * 16 + j * 8));
        double m = sum / 25;
        if (host.estimator != null) host.smoothCache.put(key, m);
        return m;
    }

    static final double PROFILE_STEP = 8;     // blocks between profile samples

    static final double MAX_DRY_SPAN = 48;     // longest bridge over dry ground (a ravine); longer ones follow the valley

    static final double MAX_INLET_BRIDGE = 96; // widest sea inlet an ordinary route bridges; a wider one is crossed by Surf

    static final double MAX_CUT = 14;

    static final double MAX_ROAD_TUNNEL = 240;   // longest ridge tunnel on an ordinary route

    static final double MIN_ROAD_TUNNEL = 48;    // shorter deep stretches lift the grade instead (a stub tunnel looked like a floating slab)...
    /** ...unless the crest is a real mountain, at least SHORT_TUNNEL_ROCK of rock over the grade at its top (the arch
     *  still needs MAX_CUT + 6 all the way): then a tunnel down to SHORT_ROAD_TUNNEL long goes through it instead of the road climbing over (maintainer, 2026-12-06:
     *  "Allow short tunnels"; Routes 212 and 215 cross 23-block crests 30-51 blocks deep). */
    static final double SHORT_ROAD_TUNNEL = 16, SHORT_TUNNEL_ROCK = 30;

    static final double RIVER_BANK_REACH = 48; // how far either side of a river the road looks for the bank it holds across

    static final double BRIDGE_DROP = 9;      // ground this far below the grade makes a bridge span; shallower dips are filled

    static final double MIN_SPAN = 16;

    static final double SPAN_MERGE_GAP = 64;  // spans closer than this along the road are one crossing        // shorter dips are filled (an embankment) instead

    /**
     * The route's height profile, estimated once. Natural ground is sampled every PROFILE_STEP blocks; dips
     * narrower than ~32 blocks are filled and spikes narrower than ~32 cut through, the line is smoothed,
     * pinned to town levels and tunnel floors, and limited to MAX_GRADE. Where the ground then lies more than
     * BRIDGE_DROP below the grade, the road crosses on a bridge span instead of following it down.
     *
     * The work runs in named steps on a {@link Plan} (one per road). Their order matters: each later step may lift or
     * cut what the earlier ones set, and the last grade limit runs after all of them.
     */
    double[] profile(Road r) {
        double[] p = r.profile;
        if (p != null) return p;
        synchronized (r) {
            if (r.profile != null) return r.profile;
            Plan pl = new Plan(r);
            pl.sampleGround();
            pl.pinNodes();
            pl.levelMouthApproaches();
            pl.pinLandPads();
            pl.smooth();
            pl.limitGrade();
            pl.levelLandings();
            pl.keepAboveWater();
            pl.holdRiverBanks();
            pl.crossSea();
            pl.deepCuts();
            pl.regradeLifts();
            pl.downToPins();
            pl.townDescents();
            pl.findSpans();
            pl.mergeSpans();
            pl.straightDecks();
            pl.keepSpans();
            pl.easeDroppedValleys();
            pl.finalGradeLimit();
            return pl.commit();
        }
    }

    /** One road's profile in progress: the samples every ds blocks and what each step has decided about them. */
    private final class Plan {
        final Road r;
        final double L, ds, sea, step;
        final int n;
        double[] g;              // natural ground (at least sea + 1); lowered under water so a bridge spans it
        boolean[] seaK;          // open sea (natural ground under the water)
        Double[] pin;            // fixed heights: nodes, mouth approaches, landmark pads
        boolean[] pinMouth;      // pinned to a cave route's surface mouth
        double[] mouthApron;     // that mouth's level approach (blocks)
        boolean[] padK;          // on a landmark pad or the inner half of its ring: no span
        double[] a;              // the grade
        boolean lifted = false;  // some step raised the grade (it is limited again after)
        List<double[]> gaps = new ArrayList<>();      // Surf gaps over open sea
        List<double[]> bores = new ArrayList<>();     // ridge tunnels
        boolean[] crestK;        // lifted over a crest (the grade held MAX_CUT under its top)
        double[][] descents;
        boolean[] descK;         // on switchbacks down into a town (townDescent): cut down, never lifted
        List<double[]> spans = new ArrayList<>();     // bridge spans found, before the checks
        List<double[]> kept = new ArrayList<>();      // the spans built
        boolean dropped = false; // a dry span was dropped: the road follows the valley

        Plan(Road r) {
            this.r = r;
            L = r.length();
            n = Math.max(2, (int) Math.ceil(L / PROFILE_STEP) + 1);
            ds = L / (n - 1);
            sea = host.seaLevel() + 1;
            step = MAX_GRADE * ds;
        }

        void sampleGround() {
            g = new double[n];
            seaK = new boolean[n];
            HeightEstimator est = host.estimator;
            int hint = -1;
            for (int k = 0; k < n; k++) {
                double[] q = r.at(k * ds);
                int h = est == null ? 64 : k == 0 ? host.estimate(q[0], q[1]) : est.surface((int) Math.floor(q[0]), (int) Math.floor(q[1]), hint);
                hint = h;
                g[k] = Math.max(sea, h);
                seaK[k] = h < sea - 2 && host.lm.sdfBlocks(host.lm.gu(q[0]), host.lm.gv(q[1])) < 8; // open sea (natural ground under the water)
            }
        }

        void pinNodes() {
            pin = new Double[n];
            pinMouth = new boolean[n];
            mouthApron = new double[n];
            for (int i = 0; i < r.nx.length; i++) {
                if (r.nodeAnchor[i] == null || r.nodeAnchor[i] instanceof String) continue; // switchback turns: shape only, no height
                double si = i == 0 ? 0 : i == r.nx.length - 1 ? L : nodeArc(r, i);
                int k = (int) Math.round(si / ds);
                pin[k] = rawNode(r, i);
                if (r.nodeAnchor[i] instanceof Tunnel tu) {
                    boolean atA = tu.nearerA(r.nx[i], r.nz[i]);
                    pinMouth[k] = (atA ? tu.endA : tu.endB) == null;
                    if (pinMouth[k]) mouthApron[k] = host.caveWork.apronLength(tu, atA);
                }
            }
        }

        /**
         * Level across a cave mouth's approach: the approach in front of a mouth is levelled to its floor, so the road
         * runs level over it too, then grades away from its far end. As two height fields they met in walls: a trench
         * where the road dropped below the approach (beside Hearthome) and an embankment 6-8 blocks above it where
         * the road ran on high (Ravaged Path's south mouth). Never so far that the road can't still reach another pin
         * (a town beside the mouth) at its grade.
         */
        void levelMouthApproaches() {
            Double[] flatPin = new Double[n];
            for (int k = 0; k < n; k++) {
                if (!pinMouth[k] || mouthApron[k] <= 0) continue;
                int reach = (int) Math.floor(mouthApron[k] / ds);
                for (int dir = -1; dir <= 1; dir += 2)
                    for (int j = k + dir, d = 1; d <= reach && j >= 0 && j < n && pin[j] == null; j += dir, d++) {
                        boolean ok = true;
                        for (int q = 0; q < n && ok; q++)
                            if (pin[q] != null && q != k && Math.abs(pin[q] - pin[k]) > Math.abs(q - j) * ds * (townAt(r, q * ds) != null ? TOWN_GRADE : MAX_GRADE)) ok = false;
                        if (!ok) break;
                        flatPin[j] = pin[k];
                    }
            }
            for (int k = 0; k < n; k++) if (flatPin[k] != null && pin[k] == null) pin[k] = flatPin[k];
        }

        /**
         * Across a landmark's levelled pad (e.g. Indigo Plateau's plaza) the road runs at the pad's height.
         * No bridge span on a pad or the inner half of its blend ring (B-02, B-04): that ground is built up to the pad,
         * so a span planned over the natural dip under it lay on filled ground, lost its deck on the pad and ran
         * under the landmark's structure (Route 222 starting on a bridge under its ruins, Route 214 under a berry patch).
         */
        void pinLandPads() {
            padK = new boolean[n];
            if (!host.landPads.isEmpty()) for (int k = 0; k < n; k++) {
                double[] q = r.at(k * ds);
                boolean pinned = pin[k] != null;
                for (LandPad lp : host.landPads) for (double[] c : lp.circles) {
                    double d = Math.hypot(q[0] - c[0], q[1] - c[1]);
                    if (d < c[2] + 4 && !pinned) pin[k] = (double) host.padWork.landPadHeight(lp);
                    if (d < c[2] + lp.blend * 0.5) padK[k] = true;
                }
            }
        }

        /** Fill narrow dips, cut narrow spikes, average over five samples; pinned samples keep their pins. */
        void smooth() {
            double[] m = morph(morph(g, 2, true), 2, false);  // closing: fill dips narrower than ~32 blocks
            m = morph(morph(m, 2, false), 2, true);           // opening: cut through narrow spikes
            double[] sm = new double[n];
            for (int k = 0; k < n; k++) {
                double sum = 0; int c = 0;
                for (int j = Math.max(0, k - 2); j <= Math.min(n - 1, k + 2); j++) { sum += m[j]; c++; }
                sm[k] = sum / c;
            }
            a = sm;
            for (int k = 0; k < n; k++) if (pin[k] != null) a[k] = pin[k];
        }

        /** Grade limit per step: gentler (TOWN_GRADE) on the approach into a town, so roads ease into its flat ground. */
        void limitGrade() {
            double[] stp = new double[n];
            Town ta = r.startTown(), tb = r.endTown();
            for (int k = 0; k < n; k++) {
                double near = Math.min(ta != null ? k * ds : 1e9, tb != null ? L - k * ds : 1e9);
                double grade = MAX_GRADE + (TOWN_GRADE - MAX_GRADE) * (1 - smoothstep(TOWN_EASE * 0.5, TOWN_EASE, near));
                stp[k] = grade * ds;
            }
            for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - stp[k]);
            for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - stp[k]);
            for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.min(a[k], a[k - 1] + stp[k]);
            for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.min(a[k], a[k + 1] + stp[k]);
        }

        /** A level landing at each switchback turn; and never under the sea's surface. */
        void levelLandings() {
            for (double t : r.turns()) {
                int k0 = Math.max(0, (int) Math.floor((t - SWITCHBACK_LANDING) / ds)), k1 = Math.min(n - 1, (int) Math.ceil((t + SWITCHBACK_LANDING) / ds));
                double sum = 0; int c = 0;
                for (int k = k0; k <= k1; k++) { sum += a[k]; c++; }
                for (int k = k0; k <= k1; k++) if (pin[k] == null) a[k] = sum / c;
            }
            for (int k = 0; k < n; k++) if (pin[k] == null) a[k] = Math.max(sea, a[k]);
        }

        /** Never under a lake or river's water: where the route crosses one, it stays above the water (on a bridge). */
        void keepAboveWater() {
            for (int k = 0; k < n; k++) {
                if (pin[k] != null) continue;
                double[] q = r.at(k * ds);
                double lb = host.waterWork.waterTop(q[0], q[1]);
                if (!Double.isNaN(lb) && a[k] < lb) { a[k] = lb; g[k] = Math.min(g[k], lb - BRIDGE_DROP - 1); lifted = true; }
            }
        }

        /**
         * Across a river the road holds the height of its lower bank: the smoothing fills only dips narrower than ~32
         * blocks, so over a wider valley the grade came down to the water and the bridge lay on the waterline between
         * banks several blocks higher (playtest: "bridges on routes are at water level, even if the blocks on either
         * side are not"). The bank on each side is the highest grade within RIVER_BANK_REACH of the water.
         */
        void holdRiverBanks() {
            int bankR = (int) Math.round(RIVER_BANK_REACH / ds);
            double[] held = a.clone();
            for (int k = 0; k < n; k++) {
                if (seaK[k]) continue;
                double[] q = r.at(k * ds);
                if (!host.waterWork.riverHere(q[0], q[1])) continue;
                int jl = k, jr = k;
                for (int j = Math.max(0, k - bankR); j <= k; j++) if (a[j] > a[jl]) jl = j;
                for (int j = k; j <= Math.min(n - 1, k + bankR); j++) if (a[j] > a[jr]) jr = j;
                double bank = Math.min(a[jl], a[jr]);
                for (int j = jl; j <= jr; j++) if (pin[j] == null && held[j] < bank) { held[j] = bank; lifted = true; }
            }
            a = held;
        }

        /** Over open sea: a bridge route stays well above the water on a deck; an ordinary route has a Surf gap there. */
        void crossSea() {
            if (r.bridgeRoute) {
                for (int k = 0; k < n; k++) if (seaK[k] && pin[k] == null && a[k] < sea + 3) { a[k] = sea + 3; lifted = true; }
                for (int k = 0; k < n; k++) if (seaK[k]) g[k] = Math.min(g[k], a[k] - BRIDGE_DROP - 1);
            } else {
                for (int k = 0; k < n; k++) {
                    if (!seaK[k]) continue;
                    double s0 = Math.max(0, (k - 0.5) * ds), s1 = Math.min(L, (k + 0.5) * ds);
                    if (!gaps.isEmpty() && s0 - gaps.get(gaps.size() - 1)[1] < 1) gaps.get(gaps.size() - 1)[1] = s1;
                    else gaps.add(new double[]{s0, s1});
                }
                // A narrow inlet with the road's own land on both sides is bridged, not left to Surf: Route 27 stopped at a
                // 45-block inlet by Tohjo Falls, one half of it in the air at Y 110 (playtest 2026-12-09).
                for (java.util.Iterator<double[]> it = gaps.iterator(); it.hasNext(); ) {
                    double[] gap = it.next();
                    if (gap[1] - gap[0] > MAX_INLET_BRIDGE || gap[0] <= 0 || gap[1] >= L) continue;
                    for (int k = 0; k < n; k++) {
                        if (!seaK[k] || k * ds < gap[0] || k * ds > gap[1]) continue;
                        if (pin[k] == null && a[k] < sea + 3) { a[k] = sea + 3; lifted = true; }
                        g[k] = Math.min(g[k], a[k] - BRIDGE_DROP - 1);
                    }
                    it.remove();
                }
            }
        }

        /**
         * Never a deep cut: where the grade would lie more than MAX_CUT under the ground (morph-opened, so single knolls
         * still get cut), it is lifted, and the road climbs over the ridge instead of digging a slot through it.
         * A short deep stretch (a ridge no wider than MAX_ROAD_TUNNEL) gets a tunnel instead: the grade stays and the road
         * goes through the hill in a lit passage; a longer one lifts the grade over the top.
         */
        void deepCuts() {
            double[] ridge = morph(morph(g, 1, false), 1, true);
            crestK = new boolean[n];
            descents = descents(r);
            descK = new boolean[n];
            for (double[] dr : descents)
                for (int k = Math.max(0, (int) Math.floor(dr[0] / ds)); k <= Math.min(n - 1, (int) Math.ceil(dr[1] / ds)); k++) descK[k] = true;
            for (int k = 0; k < n; k++) {
                if (pin[k] != null || descK[k] || a[k] >= ridge[k] - MAX_CUT) continue;
                int k1 = k;
                while (k1 + 1 < n && pin[k1 + 1] == null && !descK[k1 + 1] && a[k1 + 1] < ridge[k1 + 1] - MAX_CUT) k1++;
                double blen = (k1 - k + 1) * ds, rockTop = 0;
                for (int j = k; j <= k1; j++) rockTop = Math.max(rockTop, g[j] - a[j]);
                boolean bore = blen >= (rockTop >= SHORT_TUNNEL_ROCK ? SHORT_ROAD_TUNNEL : MIN_ROAD_TUNNEL) && blen <= MAX_ROAD_TUNNEL && !r.bridgeRoute && k > 1 && k1 < n - 2 && townAt(r, k * ds) == null && townAt(r, k1 * ds) == null;
                for (int j = k; j <= k1 && bore; j++) bore = g[j] - a[j] >= MAX_CUT + 6; // enough rock over the arch all the way
                if (bore) bores.add(new double[]{Math.max(0, (k - 0.5) * ds), Math.min(L, (k1 + 0.5) * ds)});
                else if (liftBreaksPins(ridge, k, k1)) {
                    // R-15: over the top is too high for a pinned end close by (a town at the foot of the hill): lifted, the road
                    // was cut back down to the pin again and climbed a near wall beside it (Route 45-46 up out of Blackthorn
                    // went up 38 blocks, down 18 and up again within 60). It climbs only as fast as it can be walked from the
                    // pin, and goes through what then stands over it.
                    for (int j = k; j <= k1; j++) a[j] = Math.max(a[j], Math.min(ridge[j] - MAX_CUT, pinCone(j)));
                    lifted = true;
                    for (int j = k; j <= k1; j++) {
                        int e = j;
                        double rock = 0;
                        while (e <= k1 && ridge[e] - a[e] >= MAX_CUT + 6 && townAt(r, e * ds) == null) { rock = Math.max(rock, ridge[e] - a[e]); e++; }
                        double len = (e - j) * ds;
                        if (e > j && len >= (rock >= SHORT_TUNNEL_ROCK ? SHORT_ROAD_TUNNEL : MIN_ROAD_TUNNEL / 2) && len <= MAX_ROAD_TUNNEL && j > 1 && e < n - 1)
                            bores.add(new double[]{(j - 0.5) * ds, (e - 0.5) * ds});
                        j = Math.max(j, e);
                    }
                } else {
                    double[] part = partLift(a, ridge, k, k1, ds, n, r);   // R-06: climb part-way, tunnel the rest
                    for (int j = k; j <= k1; j++) {
                        double top = ridge[j] - MAX_CUT;
                        a[j] = part == null ? top : Math.max(a[j], Math.min(part[0], top));
                        lifted = true; crestK[j] = part == null || a[j] >= top;
                    }
                    if (part != null) {
                        bores.add(new double[]{part[1], part[2]});
                        double crestTop = Double.NEGATIVE_INFINITY;
                        for (int j = k; j <= k1; j++) crestTop = Math.max(crestTop, ridge[j] - MAX_CUT);
                        CobbleRegions.LOG.info("[Cobble Regions] {}: climbs to {} and tunnels the last {} blocks of a ridge (R-06), {} lower than over its top",
                                r.name, (int) part[0], (int) (part[2] - part[1]), (int) (crestTop - part[0]));
                    }
                }
                k = k1;
            }
        }

        /** The highest the road can be at sample j and still come down to every pinned height at MAX_GRADE. */
        private double pinCone(int j) {
            double c = Double.POSITIVE_INFINITY;
            for (int q = 0; q < n; q++) if (pin[q] != null) c = Math.min(c, pin[q] + step * Math.abs(j - q));
            return c;
        }

        /** Whether lifting the stretch [k, k1] over its ridge would take it too high to come down to a pin (downToPins). */
        private boolean liftBreaksPins(double[] ridge, int k, int k1) {
            if (r.bridgeRoute) return false;
            for (int j = k; j <= k1; j++) if (ridge[j] - MAX_CUT > pinCone(j) + 6) return true;
            return false;
        }

        /** After any lift, nothing falls more than MAX_GRADE from a neighbour (lower samples are raised). */
        void regradeLifts() {
            if (lifted) {
                for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - step);
                for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - step);
            }
        }

        /**
         * Down to each cave mouth: the lifts above (over water, out of deep cuts) can raise the grade right beside a
         * mouth's pin, so the road ran on past the mouth 15-100 blocks above its floor and buried it. The grade comes
         * back down to the mouth at MAX_GRADE, cutting into the hillside (the mouth's level approach meets it there),
         * but never under a lake or river's water.
         * R-01: the same for every pinned height (a town's level, a junction, a landmark pad): the lift out of a deep
         * cut raised the grade beside Viridian's west edge to 99 while the town end stayed pinned at 70, a 30-block
         * jump within 8 blocks (Route 22-23, seed 20261127). The pin wins and the road cuts down to it at MAX_GRADE.
         */
        void downToPins() {
            for (int k = 0; k < n; k++) {
                if (pin[k] == null) continue;
                for (int j = 0; j < n; j++) {
                    if (pin[j] != null) continue;
                    double cone = pin[k] + step * Math.abs(j - k);
                    if (cone >= a[j]) continue;
                    double[] q = r.at(j * ds);
                    double lb = host.waterWork.waterTop(q[0], q[1]);
                    a[j] = Double.isNaN(lb) ? cone : Math.max(cone, lb);
                }
            }
        }

        /**
         * Down the switchbacks into a town far below (townDescent): going out from the town the grade only climbs, at
         * most DESCENT_GRADE along each leg and level on each turn's landing (it cuts through the ridges and fills the
         * dips on the way: the first try followed a valley the legs crossed, so the road dropped 44 blocks in 38 into
         * it and climbed 26 back out). Past the top of the descent it rises at most MAX_GRADE on along the route.
         */
        void townDescents() {
            for (double[] dr : descents) {
                boolean atEnd = dr[1] >= L - 1;
                int kp = atEnd ? n - 1 : 0, dir = atEnd ? -1 : 1;
                double h = a[kp];
                double[] tt = r.turns();
                for (int j = kp + dir, c = 1; j >= 0 && j < n; j += dir, c++) {
                    double sj = j * ds;
                    boolean landing = false;
                    for (double t : tt) if (Math.abs(sj - t) < SWITCHBACK_LANDING) landing = true;
                    if (pin[j] != null) { h = a[j]; continue; }
                    double prev = a[j - dir];
                    double[] q = r.at(sj);
                    double lb = host.waterWork.waterTop(q[0], q[1]);
                    if (descK[j]) a[j] = prev + Math.max(0, Math.min(a[j] - prev, landing ? 0 : DESCENT_GRADE * ds));
                    else {
                        h = Math.min(h, prev) + MAX_GRADE * ds;
                        if (a[j] > h) a[j] = h;
                    }
                    if (!Double.isNaN(lb)) a[j] = Math.max(a[j], lb);
                    h = Math.max(h, a[j]);
                }
            }
        }

        /** Bridge spans: where the interpolated drop below the grade exceeds BRIDGE_DROP. */
        void findSpans() {
            // No span on a cave mouth's levelled approach: that ground is built up to the mouth's floor, so a deck planned
            // over the natural dip lay on filled ground and ended on the mouth (Turnback Cave, beside Veilstone). Water is
            // still bridged.
            boolean[] onApron = new boolean[n];
            for (int k = 0; k < n; k++) {
                if (!pinMouth[k]) continue;
                int reach = (int) Math.ceil((mouthApron[k] + 8) / ds);
                for (int j = Math.max(0, k - reach); j <= Math.min(n - 1, k + reach); j++) {
                    double[] q = r.at(j * ds);
                    onApron[j] = !seaK[j] && Double.isNaN(host.waterWork.waterTop(q[0], q[1]));   // a river in front of a mouth is still bridged
                }
            }
            double start = Double.NaN, deepest = 0;
            for (int k = 0; k < n; k++) {
                double d = a[k] - g[k];
                boolean in = d > BRIDGE_DROP && townAt(r, k * ds) == null && !onApron[k] && !descK[k] && !padK[k];
                if (in && Double.isNaN(start)) {
                    double dp = k > 0 ? a[k - 1] - g[k - 1] : d;
                    start = k == 0 ? 0 : (k - 1 + clamp01((BRIDGE_DROP - dp) / (d - dp))) * ds;
                    deepest = 0;
                }
                if (in) deepest = Math.max(deepest, d);
                if (!in && !Double.isNaN(start)) {
                    double dp = a[k - 1] - g[k - 1];
                    double end = (k - 1 + clamp01((dp - BRIDGE_DROP) / (dp - d))) * ds;
                    addSpan(spans, start, end, deepest);
                    start = Double.NaN;
                }
            }
            if (!Double.isNaN(start)) addSpan(spans, start, L, deepest);
        }

        /**
         * Two spans down either side of one dip are one crossing: the road between them sat in the dip and each span's
         * end stood 4-5 blocks off it (Route 216-217 near Snowpoint). Merged, the crossing is one level bridge from rim
         * to rim (straight deck) or, over a long dry valley, none: the road follows the ground (MAX_DRY_SPAN, keepSpans).
         */
        void mergeSpans() {
            for (int i = spans.size() - 2; i >= 0; i--) {
                double[] s0 = spans.get(i), s1 = spans.get(i + 1);
                if (s1[0] - s0[1] > SPAN_MERGE_GAP) continue;
                // ... but only across a dip. Over a thin crest the grade is lifted (MAX_CUT), its two flanks stood over
                // lower ground as two spans, and merged they made one stone bridge arching over the hilltop with its ends
                // 3 blocks above the road (Route 214 south of Veilstone).
                if (crestBetween(g, a, ds, n, s0[0], s1[1], s0[1], s1[0])) continue;
                s0[1] = s1[1]; s0[2] = Math.max(s0[2], s1[2]);
                spans.remove(i + 1);
            }
        }

        /** The deck runs straight between its two ends. */
        void straightDecks() {
            for (double[] sp : spans) {
                int k0 = Math.max(0, (int) Math.floor(sp[0] / ds)), k1 = Math.min(n - 1, (int) Math.ceil(sp[1] / ds));
                if (k1 - k0 < 2) continue;
                for (int k = k0 + 1; k < k1; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k0] + (a[k1] - a[k0]) * (k - k0) / (double) (k1 - k0));
            }
        }

        /** Which spans are built, and of what: {start s, end s, 1 wood or 2 stone, deepest drop}. */
        void keepSpans() {
            for (double[] sp : spans) {
                if (sp[1] - sp[0] < MIN_SPAN) continue;
                // A span that runs up to a crest the grade was lifted over is only that crest's flank: the road there is a
                // fill up to the crest, not a bridge ending in its side. (A bridge landing in an ordinary hillside cut stays:
                // Route 209's over the dry channel east of Hearthome.)
                if (againstCrest(crestK, ds, n, sp)) continue;
                // Bridges only over real gaps: a long span with no water under it (a valley the grade sailed over) is not
                // built; the road goes down into the valley and up again on the ground instead.
                int k0 = (int) Math.ceil(sp[0] / ds), k1 = Math.min(n - 1, (int) Math.floor(sp[1] / ds));
                boolean wet = false;
                for (int k = Math.max(0, k0 - 1); k <= Math.min(n - 1, k1 + 1) && !wet; k++) {
                    double[] q = r.at(k * ds);
                    wet = seaK[k] || !Double.isNaN(host.waterWork.waterTop(q[0], q[1]));
                }
                if (!wet && !r.bridgeRoute && sp[1] - sp[0] > MAX_DRY_SPAN) {
                    for (int k = Math.max(0, k0 - 2); k <= Math.min(n - 1, k1 + 2); k++) if (pin[k] == null) a[k] = Math.max(sea, Math.min(a[k], g[k] + 1));
                    dropped = true;
                    if (host.estimator != null) CobbleRegions.LOG.info("[Cobble Regions] {}: no {}-block bridge over dry ground at {}; the road follows the valley",
                            r.name, (int) (sp[1] - sp[0]), java.util.Arrays.toString(java.util.Arrays.stream(r.at((sp[0] + sp[1]) / 2)).limit(2).mapToLong(Math::round).toArray()));
                    continue;
                }
                double[] mid = r.at((sp[0] + sp[1]) / 2);
                String surf = r.surface == null ? "" : r.surface.toLowerCase(java.util.Locale.ROOT);
                boolean wood = surf.contains("board") || surf.contains("plank") || surf.contains("wood");
                boolean stone = surf.contains("paved") || surf.contains("city") || surf.contains("brick") || surf.contains("cobble") || surf.contains("stone") || surf.contains("rock")
                        || sp[1] - sp[0] > 40 || sp[2] > 12 || host.bigCityDistance(mid[0], mid[1], 220) < 220;
                kept.add(new double[]{sp[0], sp[1], stone && !wood ? 2 : 1, sp[2]});
            }
        }

        /** Ease the edges of the valley stretches (dropped dry spans) back into the grade. */
        void easeDroppedValleys() {
            if (dropped) {
                double[] sm2 = a.clone();
                for (int k = 1; k < n - 1; k++) if (pin[k] == null) sm2[k] = (a[k - 1] + 2 * a[k] + a[k + 1]) / 4;
                a = sm2;
                // R-01: down into the valley at most MAX_GRADE: following the ground's own samples, the road dropped down
                // a valley's steep side as a stair of several-block steps. Where the side is steeper, the road comes down
                // on a fill instead.
                for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - step);
                for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - step);
            }
        }

        /**
         * R-01: every step above may break the grade limit once more (the cones down to pins and mouths over water, the
         * descent legs, the bridge decks; random seed 418877305 still had 7-13 block steps in 8 on three routes):
         * last of all, nothing falls more than MAX_GRADE from a neighbour. A lower sample is raised (a short fill),
         * never a higher one cut, so no mouth, deck or town is buried.
         */
        void finalGradeLimit() {
            for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - step);
            for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - step);
        }

        /**
         * Stores the plan on the road (spans, ridge tunnels, Surf gaps, cut depths, the profile) and returns the grade.
         * While the terrain isn't known yet (no estimator) the grade is returned but not kept.
         */
        double[] commit() {
            r.profileStep = ds;
            if (host.estimator == null) return a; // terrain not known yet: don't keep this guess
            r.spans = kept.toArray(new double[0][]);
            r.plannedGround = g;
            if (LOG_BRIDGES) for (double[] sp : kept) {
                double[] p0 = r.at(sp[0]), p1 = r.at(sp[1]);
                CobbleRegions.LOG.info("[Cobble Regions] bridge {}: {} {} -> {} {} ({} blocks, {}, deck {}..{}, road beyond {}..{})", r.name,
                        Math.round(p0[0]), Math.round(p0[1]), Math.round(p1[0]), Math.round(p1[1]), (int) (sp[1] - sp[0]), sp[2] == 2 ? "stone" : "wood",
                        (int) a[Math.min(n - 1, (int) Math.round(sp[0] / ds))], (int) a[Math.min(n - 1, (int) Math.round(sp[1] / ds))],
                        (int) a[Math.max(0, (int) Math.floor(sp[0] / ds) - 2)], (int) a[Math.min(n - 1, (int) Math.ceil(sp[1] / ds) + 2)]);
            }
            r.bores = bores.toArray(new double[0][]);
            r.boreTunnels = boreTunnels();
            r.seaGaps = gaps.toArray(new double[0][]);
            double[] dep = new double[n];
            for (int k = 0; k < n; k++) dep[k] = Math.abs(a[k] - g[k]);
            r.depth = morph(dep, 2, true); // the widest cut or fill nearby sets how far the slope reaches
            // R-01 audit: a grade step steeper than MAX_GRADE between two samples is a plan failure (two pins too close for
            // their heights); logged so the route-continuity audit can find it without a world.
            int wk = -1; double worst = 0;
            for (int k = 1; k < n; k++) if (Math.abs(a[k] - a[k - 1]) > worst) { worst = Math.abs(a[k] - a[k - 1]); wk = k; }
            if (worst > step + 1) {
                double[] q = r.at(wk * ds);
                CobbleRegions.LOG.info("[Cobble Regions] {}: grade steps {} blocks in {} at {} {} (s {})", r.name, Math.round(worst), Math.round(ds), Math.round(q[0]), Math.round(q[1]), Math.round(wk * ds));
            }
            r.profile = a;
            if (!kept.isEmpty()) CobbleRegions.LOG.debug("[Cobble Regions] {}: {} bridge spans", r.name, kept.size());
            return a;
        }

        /** A lit stone passage along the road for each ridge tunnel. */
        private Tunnel[] boreTunnels() {
            Tunnel[] tl = new Tunnel[bores.size()];
            for (int i = 0; i < tl.length; i++) {
                double[] b = bores.get(i);
                List<double[]> pts = new ArrayList<>();
                for (double sx = b[0]; sx < b[1]; sx += 4) pts.add(r.at(sx));
                pts.add(r.at(b[1]));
                double[][] poly = new double[3][pts.size()];
                for (int j = 0; j < pts.size(); j++) {
                    poly[0][j] = pts.get(j)[0]; poly[1][j] = pts.get(j)[1];
                    poly[2][j] = j == 0 ? 0 : poly[2][j - 1] + Math.hypot(poly[0][j] - poly[0][j - 1], poly[1][j] - poly[1][j - 1]);
                }
                tl[i] = new Tunnel(r.name + " tunnel", "stone", Math.max(3.5, r.halfWidth + 1), poly, poly[0][0], poly[1][0], poly[0][pts.size() - 1], poly[1][pts.size() - 1]);
                CobbleRegions.LOG.info("[Cobble Regions] {}: a {}-block tunnel through the ridge at {} {} instead of a deep cut", r.name, (int) (b[1] - b[0]),
                        (int) poly[0][pts.size() / 2], (int) poly[1][pts.size() / 2]);
            }
            return tl;
        }
    }

    /** Whether the ground between two spans (from e0 to b1) rises to the straight deck from a0 to e1: a crest, not a dip. */
    static boolean crestBetween(double[] g, double[] a, double ds, int n, double a0, double e1, double e0, double b1) {
        int k0 = Math.max(0, (int) Math.floor(a0 / ds)), k1 = Math.min(n - 1, (int) Math.ceil(e1 / ds));
        if (k1 <= k0) return false;
        for (int k = Math.max(0, (int) Math.floor(e0 / ds)); k <= Math.min(n - 1, (int) Math.ceil(b1 / ds)); k++) {
            double deck = a[k0] + (a[k1] - a[k0]) * (k - k0) / (double) (k1 - k0);
            if (g[k] > deck - 2) return true;
        }
        return false;
    }

    /** Least climb saved by climbing part-way and tunnelling the rest of a ridge before that is worth a tunnel (R-06). */
    static final double TUNNEL_SAVES = 16;

    /**
     * R-06: a deep stretch [k, k1] too long for a ridge tunnel at the grade line would be lifted over the whole ridge, a
     * long steep climb. Instead the road may climb only to a level h, the lowest at which the rock deep enough for an
     * arch round the crest is no wider than MAX_ROAD_TUNNEL, and go through that in a tunnel, if this saves TUNNEL_SAVES
     * or more. Returns {h, tunnel start, tunnel end} (arc lengths), or null to lift over the top as before.
     */
    double[] partLift(double[] a, double[] ridge, int k, int k1, double ds, int n, Road r) {
        if (r.bridgeRoute) return null;
        double crest = Double.NEGATIVE_INFINITY, lo = Double.POSITIVE_INFINITY;
        int kc = k;
        for (int j = k; j <= k1; j++) {
            if (ridge[j] - MAX_CUT > crest) { crest = ridge[j] - MAX_CUT; kc = j; }
            lo = Math.min(lo, a[j]);
        }
        for (double h = lo; h <= crest - TUNNEL_SAVES; h += 2) {
            if (ridge[kc] - Math.max(a[kc], h) < MAX_CUT + 6) break;   // too little rock over the crest from here up
            int t0 = kc, t1 = kc;
            while (t0 - 1 >= k && ridge[t0 - 1] - Math.max(a[t0 - 1], h) >= MAX_CUT + 6) t0--;
            while (t1 + 1 <= k1 && ridge[t1 + 1] - Math.max(a[t1 + 1], h) >= MAX_CUT + 6) t1++;
            double len = (t1 - t0 + 1) * ds;
            if (len > MAX_ROAD_TUNNEL) continue;
            if (len < (ridge[kc] - Math.max(a[kc], h) >= SHORT_TUNNEL_ROCK ? SHORT_ROAD_TUNNEL : MIN_ROAD_TUNNEL)) return null;   // short only under a real mountain
            // the tunnel itself stays off the road's ends and out of towns (the climb beside it may run into either)
            if (t0 <= 1 || t1 >= n - 2 || townAt(r, t0 * ds) != null || townAt(r, t1 * ds) != null) return null;
            // outside the tunnel the road climbs to h along the lifted line: no deep stretch may be left there
            boolean ok = true;
            for (int j = k; j <= k1 && ok; j++)
                if ((j < t0 || j > t1) && ridge[j] - Math.max(a[j], Math.min(h, ridge[j] - MAX_CUT)) > MAX_CUT + 6) ok = false;
            if (ok) return new double[]{h, Math.max(0, (t0 - 0.5) * ds), Math.min(r.length(), (t1 + 0.5) * ds)};
        }
        return null;
    }

    /** The stretches of switchbacks down into a town {start s, end s}: from the route node before the first turn to the town edge. */
    static double[][] descents(Road r) {
        List<double[]> out = new ArrayList<>();
        int first = -1, lastI = -1;
        for (int i = 0; i < r.nodeAnchor.length; i++) if ("descent".equals(r.nodeAnchor[i])) { if (first < 0) first = i; lastI = i; }
        if (first < 0) return new double[0][];
        // a route has at most one descent at each end; split the turns between the two ends by which they are nearer
        double L = r.length();
        int split = -1;
        if (r.startTown() == null) split = first;          // one town end: every turn is its descent's
        else if (r.endTown() != null)
            for (int i = first; i <= lastI; i++) if ("descent".equals(r.nodeAnchor[i]) && nodeArc(r, i) > L / 2) { split = i; break; }
        if (split != first) {   // turns in the first half: a descent from the start town
            int hi = split < 0 ? lastI : split - 1;
            while (hi > first && !"descent".equals(r.nodeAnchor[hi])) hi--;
            out.add(new double[]{0, nodeArc(r, Math.min(r.nodeAnchor.length - 1, hi + 1))});
        }
        if (split >= 0) out.add(new double[]{nodeArc(r, Math.max(0, split - 1)), L});
        return out.toArray(new double[0][]);
    }

    /** Whether the grade just past either end of a span was lifted over a crest (the span is that crest's flank). */
    static boolean againstCrest(boolean[] crestK, double ds, int n, double[] sp) {
        int e0 = (int) Math.floor(sp[0] / ds), e1 = (int) Math.ceil(sp[1] / ds);
        for (int k = Math.max(0, e0 - 2); k <= Math.min(n - 1, e0 + 1); k++) if (crestK[k]) return true;
        for (int k = Math.max(0, e1 - 1); k <= Math.min(n - 1, e1 + 2); k++) if (crestK[k]) return true;
        return false;
    }

    static void addSpan(List<double[]> spans, double a, double b, double deepest) {
        if (!spans.isEmpty() && a - spans.get(spans.size() - 1)[1] < MIN_SPAN) {
            double[] last = spans.get(spans.size() - 1);
            last[1] = b; last[2] = Math.max(last[2], deepest);
        } else spans.add(new double[]{a, b, deepest});
    }

    /** Running max (dilate) or min (erode) over +-w samples. */
    static double[] morph(double[] v, int w, boolean max) {
        double[] o = new double[v.length];
        for (int k = 0; k < v.length; k++) {
            double b = v[k];
            for (int j = Math.max(0, k - w); j <= Math.min(v.length - 1, k + w); j++) b = max ? Math.max(b, v[j]) : Math.min(b, v[j]);
            o[k] = b;
        }
        return o;
    }

    /** The town whose flattened ground covers this point of the road, or null. */
    Town townAt(Road r, double s) {
        double[] q = r.at(s);
        for (Town t : new Town[]{r.startTown(), r.endTown()}) if (t != null && !t.onWater && host.townShape.townDistance(t, q[0], q[1]) < TOWN_BLEND) return t;
        return null;
    }

    static final ThreadLocal<java.util.Set<Road>> PROFILING = ThreadLocal.withInitial(java.util.HashSet::new);

    double rawNode(Road r, int i) {
        Object a = r.nodeAnchor[i];
        if (a instanceof Junction j) {
            java.util.Set<Road> busy = PROFILING.get();
            if (!busy.contains(j.road())) {
                busy.add(r);
                try { return roadHeightAt(j.road(), Math.min(j.s(), j.road().length())); } finally { busy.remove(r); }
            }
        }
        if (a instanceof Town t) return host.townShape.townHeight(t);
        if (a instanceof LandPad lp) return host.padWork.landPadHeight(lp);
        // a mouth's floor only (Caves.endFloor), not the floor profile: that reads the roads over the route (C-09)
        if (a instanceof Tunnel tu) return tu.cave ? host.caveWork.endFloor(tu, tu.nearerA(r.nx[i], r.nz[i]))
                : host.caveWork.tunnelFloor(tu, tu.nearerA(r.nx[i], r.nz[i]) ? 0 : tu.length());
        return Math.max(host.seaLevel() + 1, host.estimate(r.nx[i], r.nz[i]));
    }

    double nodeHeight(Road r, int i) {
        Double h = r.nodeHeight[i];
        if (h != null) return h;
        double v;
        if (r.nodeAnchor[i] != null && !(r.nodeAnchor[i] instanceof String)) v = rawNode(r, i);
        else {
            // Smooth the grade: average with neighbours.
            double sum = rawNode(r, i) * 2, n = 2;
            if (i > 0) { sum += rawNode(r, i - 1); n++; }
            if (i < r.nx.length - 1) { sum += rawNode(r, i + 1); n++; }
            v = Math.max(host.seaLevel() + 1, sum / n);
        }
        r.nodeHeight[i] = v;
        return v;
    }

    double roadHeight(Road r, double t) {
        int i = (int) Math.floor(t);
        if (i >= r.nx.length - 1) return nodeHeight(r, r.nx.length - 1);
        double f = t - i;
        return nodeHeight(r, i) * (1 - f) + nodeHeight(r, i + 1) * f;
    }
}
