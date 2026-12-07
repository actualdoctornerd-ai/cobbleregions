package dev.cobbleregions.gen;

import dev.cobbleregions.world.Landmark;
import dev.cobbleregions.world.Port;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.SeaRoute;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.world.Tunnel;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.world.Landmass;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Subtle waymarkers along the Surf (sea) routes, which are otherwise open water:
 * <ul>
 *   <li>an underwater path 3-5 blocks wide on the seabed along the route's centre line, in a seabed material that
 *       contrasts with the natural one (clay, calcite, prismarine and coral bits in warm seas; sand or gravel in temperate
 *       seas; gravel or stone in cold seas), so it reads on a minimap and from above in clear water;</li>
 *   <li>every 40-80 blocks (varied) a small natural rock beside the path, rising from the seabed to 1-3 blocks above the
 *       water, never on the centre line;</li>
 *   <li>now and then sea pickles or a lily pad (warm seas) or a short kelp stalk (other seas) at the path's edge.</li>
 * </ul>
 * The routes come from the {@code W} (water route) tiles of each landmass's features overlay: the tiles are joined into
 * chains, simplified back to the atlas's straight legs, rounded and given broad meanders (like the land roads, see
 * Places.wobble) and turned into a smooth Catmull-Rom curve. With a places file (the converter's own Surf routes) two
 * routes meeting out at sea are one chain, a route ending on another's line is snapped onto it, an end at sea that
 * meets nothing is led to the nearest place, and a route ending in a town with a pier comes in along the pier's line
 * (see planned). Rocks and edge life keep away from land, towns, harbours and roads (they fade out over 30-60 blocks);
 * the path itself runs on to the shore at each landing (S-01). The water is never filled: only seabed blocks are swapped and the rocks are
 * the only blocks above the surface. Everything follows from the route geometry and block-coordinate hashes, and each
 * chunk only touches its own columns, so neighbouring chunks agree.
 */
public final class SeaRoutes {
    private SeaRoutes() {}

    static final double JOIN_TILES = 4.0;       // W tile gaps (across a small island or coast jag) bridged up to this many tiles
    static final double SIMPLIFY_TILES = 0.75;  // Douglas-Peucker tolerance that recovers the atlas's straight legs
    static final double BEND_MIN = 170, BEND_MAX = 330;
    static final double HALF_WIDTH = 8.0, HALF_WIDTH_VAR = 2.0; // a broad band 12-20 blocks wide: the suggestion of a route, not a road
    static final double STONE_GAP_MIN = 28, STONE_GAP_MAX = 55;
    /** Along the path the seabed is raised (sloping sides) to at most this many blocks under the surface, so it shows from above. */
    static final int MAX_DEPTH = 9;
    static final int MARGIN = 26; // blocks around a chunk a chain must come within to matter
    private static final boolean DEBUG = Boolean.getBoolean("cobbleregions.seaRoutesDebug");

    /** A smoothed sea route chain. */
    static final class Chain {
        final String name;
        final long seed;
        final double[] px, pz, ps;
        final double minX, minZ, maxX, maxZ;
        final double[] strength; // per polyline point, lazily (NaN = not yet)
        final List<double[]> stones = new ArrayList<>(); // {s, x, z, nx, nz, h, shape}
        /** Arc length where the chain leaves the land at its start / reaches it at its end (NaN: that end is out at sea). */
        double shoreA = Double.NaN, shoreB = Double.NaN;
        Chain(String name, long seed, double[] px, double[] pz) {
            this.name = name; this.seed = seed; this.px = px; this.pz = pz;
            ps = new double[px.length];
            double a = Double.MAX_VALUE, b = Double.MAX_VALUE, c = -Double.MAX_VALUE, d = -Double.MAX_VALUE;
            for (int i = 0; i < px.length; i++) {
                if (i > 0) ps[i] = ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
                a = Math.min(a, px[i]); c = Math.max(c, px[i]); b = Math.min(b, pz[i]); d = Math.max(d, pz[i]);
            }
            minX = a; minZ = b; maxX = c; maxZ = d;
            strength = new double[px.length];
            java.util.Arrays.fill(strength, Double.NaN);
        }
        double length() { return ps[ps.length - 1]; }
        /** {x, z, tx, tz, index} at arc length s. */
        double[] at(double s) {
            s = Math.max(0, Math.min(length(), s));
            int lo = 0, hi = ps.length - 1;
            while (hi - lo > 1) { int mid = (lo + hi) >>> 1; if (ps[mid] <= s) lo = mid; else hi = mid; }
            double L = ps[hi] - ps[lo], t = L > 0 ? (s - ps[lo]) / L : 0;
            double dx = px[hi] - px[lo], dz = pz[hi] - pz[lo], dd = Math.hypot(dx, dz);
            if (dd < 1e-9) { dx = 1; dz = 0; dd = 1; }
            return new double[]{px[lo] + dx * t, pz[lo] + dz * t, dx / dd, dz / dd, t < 0.5 ? lo : hi};
        }
        double halfWidth(double s) { return HALF_WIDTH + HALF_WIDTH_VAR * valueNoise(seed, s / 18.0); }
    }

    private record Data(CobbleRegionsState state, List<Chain> chains, Map<Long, List<double[]>> roadGrid) {}
    private static volatile Data data;

    private static Data data(CobbleRegionsState s) {
        Data d = data;
        if (d != null && d.state == s) return d;
        synchronized (SeaRoutes.class) {
            d = data;
            if (d != null && d.state == s) return d;
            d = build(s);
            data = d;
            return d;
        }
    }

    // ------------------------------------------------------------------------------------ building the routes

    private static Data build(CobbleRegionsState s) {
        List<Chain> chains = new ArrayList<>();
        List<CobbleRegionsConfig.LandmassDef> defs = s.mask.cfg.landmasses;
        for (int i = 0; i < s.mask.landmasses.size() && i < defs.size(); i++) {
            Landmass lm = s.mask.landmasses.get(i);
            String features = defs.get(i).features();
            try {
                List<Chain> mine;
                if (lm.places != null && !lm.places.seaRoutes.isEmpty()) {
                    mine = planned(s.mask, lm); // the converter's own Surf routes (places.json, kind "sea")
                } else {
                    if (features == null || CobbleRegionsState.dataDir == null) continue;
                    mine = chainsOf(s, lm, ConfigLoader.readMatrix(CobbleRegionsState.dataDir, features)); // older atlases: from W tiles
                }
                chains.addAll(mine);
                double total = 0; for (Chain c : mine) total += c.length();
                CobbleRegions.LOG.info("[Cobble Regions] Sea routes on {}: {} stretches, {} blocks, {} rocks", lm.name, mine.size(), (int) total,
                        mine.stream().mapToInt(c -> c.stones.size()).sum());
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] Sea routes on {} failed", lm.name, e);
            }
        }
        // Road centre lines (where they are built: bridges, or on and near land), for keeping the sea markers away.
        Map<Long, List<double[]>> grid = new HashMap<>();
        for (Places p : s.places) for (Road r : p.roads) {
            double L = r.length();
            for (double t = 0; t <= L; t += 8) {
                double[] q = r.at(t);
                if (!r.bridgeRoute && s.mask.sample(q[0], q[1]).land() < 0.15) continue; // a Surf gap: open water
                grid.computeIfAbsent(cellKey(q[0], q[1]), k -> new ArrayList<>()).add(new double[]{q[0], q[1]});
            }
        }
        Data out = new Data(s, chains, grid);
        if (DEBUG) for (Chain c : chains) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < c.px.length; i += 6) sb.append(String.format(" %d,%d:%.2f", (int) c.px[i], (int) c.pz[i], strength(s, out, c, i)));
            CobbleRegions.LOG.info("[Cobble Regions] {} ({} blocks):{}", c.name, (int) c.length(), sb);
        }
        return out;
    }

    /** Points every ~8 blocks along a polyline. */
    private static List<double[]> densify(List<double[]> pts) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i + 1 < pts.size(); i++) {
            double[] a = pts.get(i), b = pts.get(i + 1);
            int n = Math.max(1, (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) / 8));
            for (int k = 0; k < n; k++) out.add(new double[]{a[0] + (b[0] - a[0]) * k / n, a[1] + (b[1] - a[1]) * k / n});
        }
        out.add(pts.get(pts.size() - 1));
        return out;
    }

    // ------------------------------------------------------------------------------------ routes from the places file

    /** Two Surf routes whose ends meet out at sea (no third route ending there) are one chain, so the corner is rounded. */
    static final double JOIN_BLOCKS = 3;
    /** A route ending in a town with a pier comes in along the pier's line from this far out (S-01). */
    static final double PIER_APPROACH = 110, PIER_INLAND = 24;
    /** Toward a landing (the shore where a route meets its town, pier or road) the path keeps full strength this far out from the shore, then fades to the usual rules. */
    static final double LANDING_FULL = 90, LANDING_FADE = 60;

    /**
     * The Surf routes of one landmass from its places file (each route's atlas line between its towns, or the Surf
     * stretch of a land route): joined where two meet out at sea, simplified back to straight legs, led in along the
     * pier's line where a route ends in a town with a pier, smoothed, and their landings found. Needs only the mask and
     * the places, so validateRegions can audit them without a world.
     */
    static List<Chain> planned(WorldMask mask, Landmass lm) {
        Places pl = lm.places;
        List<List<double[]>> lines = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (SeaRoute sr : pl.seaRoutes) {
            List<double[]> q = new ArrayList<>();
            for (int i = 0; i < sr.x().length; i++) q.add(new double[]{sr.x()[i], sr.z()[i]});
            lines.add(q); names.add(sr.name());
        }
        joinAtSea(mask, lines, names);
        int n = lines.size();
        for (int i = 0; i < n; i++) lines.set(i, simplify(densify(lines.get(i)), SIMPLIFY_TILES * lm.cell));
        // Each end out at sea either meets another route (end to end: joined above; or on its line: a T, snapped to that
        // route's smoothed curve below) or is led ashore to the nearest town, road, cave mouth or landmark (S-02).
        int[][] tee = new int[n][]; // per line: {start's route, end's route}, -1 for none
        for (int i = 0; i < n; i++) {
            tee[i] = new int[]{-1, -1};
            boolean[] free = new boolean[2];
            for (int e = 0; e < 2; e++) {
                double[] p = end(lines.get(i), e);
                if (mask.sample(p[0], p[1]).land() >= 0.5) continue;
                boolean meets = false;
                int on = -1;
                for (int j = 0; j < n; j++) {
                    if (j == i) continue;
                    if (Math.hypot(end(lines.get(j), 0)[0] - p[0], end(lines.get(j), 0)[1] - p[1]) <= JOIN_BLOCKS
                            || Math.hypot(end(lines.get(j), 1)[0] - p[0], end(lines.get(j), 1)[1] - p[1]) <= JOIN_BLOCKS) meets = true;
                    else if (lineDist(lines.get(j), p[0], p[1]) <= JOIN_BLOCKS) on = j;
                }
                if (meets) continue;
                if (on >= 0) tee[i][e] = on;
                else free[e] = true;
            }
            // A route named for its goal (Sky Pillar approach) goes to that landmark from its nearer free end (sea sites
            // keep clear of the routes, S-03, so the goal can lie a few tiles from the atlas end, even behind it).
            Landmark goal = null;
            int goalEnd = -1;
            double goalD = 2 * LEAD_REACH;
            for (Landmark m : pl.landmarks) {
                if (!names.get(i).toLowerCase(java.util.Locale.ROOT).contains(m.name().toLowerCase(java.util.Locale.ROOT))) continue;
                for (int e = 0; e < 2; e++) {
                    if (!free[e]) continue;
                    double dd = Math.hypot(m.x() - end(lines.get(i), e)[0], m.z() - end(lines.get(i), e)[1]);
                    if (dd <= goalD) { goalD = dd; goal = m; goalEnd = e; }
                }
            }
            for (int e = 0; e < 2; e++) {
                if (!free[e]) continue;
                List<double[]> l = lines.get(i);
                double[] p = end(l, e);
                boolean named = goal != null && e == goalEnd;
                double[] to = named ? new double[]{goal.x(), goal.z(), goalD} : nearestPlace(mask, pl, p[0], p[1], new String[1]);
                // P9: with no place near, the route still reaches land: it runs on to the nearest shore ahead of it.
                if (to == null || to[2] > (named ? 2 : 1) * LEAD_REACH) to = nearestShore(mask, l, e);
                if (to != null && to[2] <= (named ? 2 : 1) * LEAD_REACH) {
                    // Never double back: drop the line's last legs while the way to the goal turns back on them.
                    if (e == 0) java.util.Collections.reverse(l);
                    while (l.size() >= 2) {
                        double[] a = l.get(l.size() - 2), c = l.get(l.size() - 1);
                        if ((c[0] - a[0]) * (to[0] - c[0]) + (c[1] - a[1]) * (to[1] - c[1]) >= 0) break;
                        l.remove(l.size() - 1);
                    }
                    l.add(new double[]{to[0], to[1]});
                    if (e == 0) java.util.Collections.reverse(l);
                }
            }
        }
        for (int i = 0; i < n; i++) {
            List<double[]> q = toPier(mask, pl, lines.get(i));
            java.util.Collections.reverse(q);
            q = toPier(mask, pl, q);
            java.util.Collections.reverse(q);
            lines.set(i, q);
        }
        // Smooth the routes others meet first, so a T's end can sit on the curve it meets.
        Chain[] made = new Chain[n];
        boolean[] tried = new boolean[n];
        for (int round = 0; round < n; round++) {
            int pick = -1;
            for (int i = 0; i < n && pick < 0; i++)
                if (!tried[i] && (tee[i][0] < 0 || tried[tee[i][0]]) && (tee[i][1] < 0 || tried[tee[i][1]])) pick = i;
            for (int i = 0; i < n && pick < 0; i++) if (!tried[i]) pick = i; // a cycle of Ts: take them in order
            tried[pick] = true;
            List<double[]> q = new ArrayList<>(lines.get(pick));
            for (int e = 0; e < 2; e++) {
                Chain t = tee[pick][e] < 0 ? null : made[tee[pick][e]];
                if (t == null) continue;
                double[] p = end(q, e), best = null;
                double bd = Double.MAX_VALUE;
                for (int k = 0; k < t.px.length; k++) {
                    double dd = Math.hypot(t.px[k] - p[0], t.pz[k] - p[1]);
                    if (dd < bd) { bd = dd; best = new double[]{t.px[k], t.pz[k]}; }
                }
                q.set(e == 0 ? 0 : q.size() - 1, best);
            }
            List<double[]> d = densify(q);
            double[] x = new double[d.size()], z = new double[d.size()];
            for (int k = 0; k < x.length; k++) { x[k] = d.get(k)[0]; z[k] = d.get(k)[1]; }
            String name = names.get(pick);
            Chain ch = smooth(mask, name, mask.seed ^ name.hashCode() * 0x9E3779B97F4A7C15L, x, z, 1.0);
            if (ch == null) continue;
            landings(mask, ch);
            made[pick] = ch;
        }
        List<Chain> out = new ArrayList<>();
        for (Chain c : made) if (c != null) out.add(c);
        return out;
    }

    /**
     * The nearest land within LEAD_REACH of a line's end `e`, not behind it (at most 100 degrees off its heading), and
     * SHORE_IN blocks onto it so the seabed path runs up the beach: {x, z, distance}, or null.
     */
    private static double[] nearestShore(WorldMask mask, List<double[]> l, int e) {
        if (l.size() < 2) return null;
        double[] p = end(l, e), q = e == 0 ? l.get(1) : l.get(l.size() - 2);
        double hx = p[0] - q[0], hz = p[1] - q[1], hl = Math.hypot(hx, hz);
        if (hl < 1e-6) return null;
        hx /= hl; hz /= hl;
        for (double r = 8; r <= LEAD_REACH; r += 8)
            for (int a = 0; a < 64; a++) {
                double ang = a * Math.PI / 32, dx = Math.cos(ang), dz = Math.sin(ang);
                if (dx * hx + dz * hz < -0.17) continue;
                double x = p[0] + dx * r, z = p[1] + dz * r;
                if (mask.sample(x, z).land() >= 0.5) return new double[]{x + dx * SHORE_IN, z + dz * SHORE_IN, r + SHORE_IN};
            }
        return null;
    }
    static final double SHORE_IN = 6;

    /** A route end out at sea that meets nothing is led to the nearest place within this many blocks. */
    static final double LEAD_REACH = 320;

    private static double lineDist(List<double[]> l, double x, double z) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 1 < l.size(); i++) best = Math.min(best, segDist(l.get(i)[0], l.get(i)[1], l.get(i + 1)[0], l.get(i + 1)[1], x, z));
        return best;
    }

    private static void joinAtSea(WorldMask mask, List<List<double[]>> lines, List<String> names) {
        boolean merged = true;
        while (merged) {
            merged = false;
            search:
            for (int i = 0; i < lines.size(); i++) for (int ei = 0; ei < 2; ei++) {
                double[] p = end(lines.get(i), ei);
                if (mask.sample(p[0], p[1]).land() >= 0.5) continue; // meeting on land (a town): separate routes
                int other = -1, oe = -1, count = 0;
                for (int j = 0; j < lines.size(); j++) for (int ej = 0; ej < 2; ej++) {
                    if (j == i && ej == ei) continue;
                    double[] r = end(lines.get(j), ej);
                    if (Math.hypot(r[0] - p[0], r[1] - p[1]) <= JOIN_BLOCKS) { count++; other = j; oe = ej; }
                }
                if (count != 1 || other == i) continue;
                List<double[]> a = new ArrayList<>(lines.get(i)), b = new ArrayList<>(lines.get(other));
                if (ei == 0) java.util.Collections.reverse(a);   // a now ends at the meeting point
                if (oe == 1) java.util.Collections.reverse(b);   // b now starts there
                a.addAll(b.subList(1, b.size()));
                String name = names.get(i) + " + " + names.get(other);
                int hi = Math.max(i, other), lo = Math.min(i, other);
                lines.remove(hi); names.remove(hi);
                lines.set(lo, a); names.set(lo, name);
                merged = true;
                break search;
            }
        }
    }

    private static double[] end(List<double[]> l, int e) { return e == 0 ? l.get(0) : l.get(l.size() - 1); }

    /**
     * If the line starts in a town that has a pier, its first stretch is replaced by an approach along the pier's line:
     * from PIER_APPROACH blocks out at sea straight in over the pier to just inland of the shore, so the path ends at the
     * pier (gen/PortDecorator builds it on the same line, out from the town's shore). Unchanged if there is no pier, no
     * shore on the pier's line, or the way out to the approach point would cross land.
     */
    private static List<double[]> toPier(WorldMask mask, Places pl, List<double[]> line) {
        double[] e = line.get(0);
        Port port = null;
        for (Port p : pl.ports) {
            if (!p.pier || p.town == null) continue;
            for (Town t : pl.towns) if (t.name.equals(p.town) && pl.distanceToTown(t, e[0], e[1]) <= 40) port = p;
        }
        double[] sh = port == null ? null : pierShore(mask, port);
        if (sh == null) return line;
        double sx = sh[0], sz = sh[1];
        double ax = sx + port.dx * PIER_APPROACH, az = sz + port.dz * PIER_APPROACH;
        double reach = PIER_APPROACH + 40;
        // Join the old line at its first vertex (from this end) well beyond the approach point, by a leg over open sea.
        for (int k = 1; k < line.size(); k++) {
            double[] v = line.get(k);
            if (Math.hypot(v[0] - sx, v[1] - sz) < reach) continue;
            if (!overSea(mask, ax, az, v[0], v[1], k == line.size() - 1 ? 160 : 0)) return line;
            List<double[]> out = new ArrayList<>();
            out.add(new double[]{sx - port.dx * PIER_INLAND, sz - port.dz * PIER_INLAND});
            out.add(new double[]{sx, sz});
            out.add(new double[]{ax, az});
            out.addAll(line.subList(k, line.size()));
            return out;
        }
        return line;
    }

    /** Where the pier's line (from the port cell out to sea) leaves the town's shore, by the mask; null if it doesn't. */
    private static double[] pierShore(WorldMask mask, Port port) {
        boolean land = false;
        for (double t = 0; t <= 400; t += 2) {
            double x = port.x + port.dx * t, z = port.z + port.dz * t;
            if (mask.sample(x, z).land() >= 0.5) land = true;
            else if (land) return new double[]{x, z};
            else if (t > 160) break; // the port cell is out in the water: no shore of the town's on this line
        }
        return null;
    }

    /** Whether the straight line between two points stays off the land (all but the last `spare` blocks). */
    private static boolean overSea(WorldMask mask, double x0, double z0, double x1, double z1, double spare) {
        double l = Math.hypot(x1 - x0, z1 - z0);
        for (double t = 0; t <= l - spare; t += 8) if (mask.sample(x0 + (x1 - x0) * t / l, z0 + (z1 - z0) * t / l).land() >= 0.5) return false;
        return true;
    }

    /** Where each end of the chain meets the shore: the first point out at sea from an end that starts on land. */
    private static void landings(WorldMask mask, Chain ch) {
        int n = ch.px.length;
        if (mask.sample(ch.px[0], ch.pz[0]).land() >= 0.5) {
            int i = 0;
            while (i < n && mask.sample(ch.px[i], ch.pz[i]).land() >= 0.5) i++;
            if (i < n) ch.shoreA = ch.ps[i];
        }
        if (mask.sample(ch.px[n - 1], ch.pz[n - 1]).land() >= 0.5) {
            int i = n - 1;
            while (i >= 0 && mask.sample(ch.px[i], ch.pz[i]).land() >= 0.5) i--;
            if (i >= 0) ch.shoreB = ch.ps[i];
        }
    }

    /** A landing further than this from any town, road, pier, cave mouth or landmark fails validateRegions. */
    public static final double LANDING_REACH = 120;

    /**
     * S-01/S-02 audit for validateRegions: every end of every Surf chain either comes ashore within LANDING_REACH of a
     * town, road, pier, cave mouth or landmark, or meets another chain or a landmark out at sea. A landing far from all
     * of them, or an end at sea that meets nothing (an orphan segment), is returned as a failure. Prints one line per chain.
     */
    public static List<String> audit(WorldMask mask, Landmass lm) {
        List<String> bad = new ArrayList<>();
        Places pl = lm.places;
        if (pl == null || pl.seaRoutes.isEmpty()) return bad;
        List<Chain> chains = planned(mask, lm);
        for (Chain ch : chains) {
            StringBuilder line = new StringBuilder();
            for (int e = 0; e < 2; e++) {
                double shore = e == 0 ? ch.shoreA : ch.shoreB;
                double ex = e == 0 ? ch.px[0] : ch.px[ch.px.length - 1], ez = e == 0 ? ch.pz[0] : ch.pz[ch.pz.length - 1];
                if (!Double.isNaN(shore)) {
                    double[] q = ch.at(shore);
                    String[] what = {"nothing"};
                    double[] np = nearestPlace(mask, pl, q[0], q[1], what);
                    double near = np == null ? Double.MAX_VALUE : np[2];
                    line.append(String.format(" | ashore at %.0f, %.0f: %s %.0f blocks", q[0], q[1], what[0], near));
                    // A route whose atlas line comes ashore where nothing is built: a failure, fixed in the atlas
                    // (ROUTE_FIXES in tools/convert_atlas.py) or the road network, so every landing meets what the games join it to.
                    if (near > LANDING_REACH)
                        bad.add(String.format("%s: sea route %s comes ashore at %.0f, %.0f, %.0f blocks from any town, road, pier, cave mouth or landmark", lm.name, ch.name, q[0], q[1], near));
                } else if (mask.sample(ex, ez).land() >= 0.5) {
                    // on land from end to end at this scale (no water on its line, so no path either)
                    line.append(" | on land all the way");
                } else {
                    double join = Double.MAX_VALUE;
                    for (Chain o : chains) if (o != ch) for (int i = 0; i < o.px.length; i++) join = Math.min(join, Math.hypot(o.px[i] - ex, o.pz[i] - ez));
                    String[] what = {"nothing"};
                    double[] np = nearestPlace(mask, pl, ex, ez, what);
                    double near = np == null ? Double.MAX_VALUE : np[2];
                    line.append(String.format(" | at sea %.0f, %.0f: joins another route %.0f blocks off, %s %.0f", ex, ez, join, what[0], near));
                    if (join > 12 && near > 40)
                        bad.add(String.format("%s: sea route %s ends at sea at %.0f, %.0f and joins nothing (orphan segment)", lm.name, ch.name, ex, ez));
                }
            }
            System.out.printf("  sea route %s (%d blocks)%s%n", ch.name, (int) ch.length(), line);
        }
        return bad;
    }

    /**
     * The nearest town (its centre), built road, pier line, cave-route mouth or landmark to (x, z): {x, z, distance}, or
     * null; what[0] gets its kind and name. A pier counts by where its line leaves the shore.
     */
    private static double[] nearestPlace(WorldMask mask, Places pl, double x, double z, String[] what) {
        double best = Double.MAX_VALUE;
        double[] at = null;
        for (Town t : pl.towns) {
            double d = Math.max(0, pl.distanceToTown(t, x, z));
            if (d < best) { best = d; at = new double[]{t.cx, t.cz}; what[0] = "town " + t.name; }
        }
        for (Road r : pl.roads) for (double t = 0; t <= r.length(); t += 4) {
            double[] q = r.at(t);
            double d = Math.hypot(q[0] - x, q[1] - z);
            if (d < best) { best = d; at = new double[]{q[0], q[1]}; what[0] = "road " + r.name; }
        }
        for (Tunnel t : pl.tunnels) for (int e = 0; e < 2; e++) {
            if (!t.surfaceEnd(e == 0)) continue;
            double[] q = t.pointAt(e == 0 ? 0 : t.length());
            double d = Math.hypot(q[0] - x, q[1] - z);
            if (d < best) { best = d; at = new double[]{q[0], q[1]}; what[0] = "cave mouth " + t.name; }
        }
        for (Port p : pl.ports) if (p.pier) {
            double[] sh = pierShore(mask, p);
            if (sh == null) continue;
            double d = Math.hypot(sh[0] - x, sh[1] - z);
            if (d < best) { best = d; at = sh; what[0] = "pier " + p.name; }
        }
        for (Landmark m : pl.landmarks) {
            double d = Math.hypot(m.x() - x, m.z() - z);
            if (d < best) { best = d; at = new double[]{m.x(), m.z()}; what[0] = "landmark " + m.name(); }
        }
        return at == null ? null : new double[]{at[0], at[1], best};
    }

    /** 1 toward a landing (and on its landward side), fading out LANDING_FULL..+LANDING_FADE blocks out to sea. */
    static double landing(Chain ch, double s) {
        double v = 0;
        if (!Double.isNaN(ch.shoreA)) v = Math.max(v, 1 - smoothstep(LANDING_FULL, LANDING_FULL + LANDING_FADE, s - ch.shoreA));
        if (!Double.isNaN(ch.shoreB)) v = Math.max(v, 1 - smoothstep(LANDING_FULL, LANDING_FULL + LANDING_FADE, ch.shoreB - s));
        return v;
    }

    private static long cellKey(double x, double z) { return ((long) Math.floorDiv((long) Math.floor(x), 64) << 32) ^ (Math.floorDiv((long) Math.floor(z), 64) & 0xFFFFFFFFL); }

    private static List<Chain> chainsOf(CobbleRegionsState s, Landmass lm, List<String> lines) {
        int rows = lm.rows, cols = lm.cols;
        boolean[] w = new boolean[rows * cols];
        int r = 0;
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (r >= rows) break;
            String[] t = line.split("\\s+");
            for (int c = 0; c < Math.min(cols, t.length); c++) w[r * cols + c] = t[c].equals("W");
            r++;
        }
        boolean[] town = new boolean[rows * cols];
        if (lm.places != null) for (Town t : lm.places.towns) for (int[] rc : t.cells) town[rc[0] * cols + rc[1]] = true;

        List<Integer> nodes = new ArrayList<>();
        Map<Integer, Integer> idx = new HashMap<>();
        for (int i = 0; i < w.length; i++) if (w[i]) { idx.put(i, nodes.size()); nodes.add(i); }
        int n = nodes.size();
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        int[] uf = new int[n];
        for (int i = 0; i < n; i++) uf[i] = i;
        for (int i = 0; i < n; i++) {
            int rr = nodes.get(i) / cols, cc = nodes.get(i) % cols;
            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int r2 = rr + dr, c2 = cc + dc;
                if (r2 < 0 || c2 < 0 || r2 >= rows || c2 >= cols || !w[r2 * cols + c2]) continue;
                int j = idx.get(r2 * cols + c2);
                if (j <= i) continue;
                // A diagonal step only where the staircase has no orthogonal corner tile (keeps the graph a tree).
                if (dr != 0 && dc != 0 && (w[rr * cols + c2] || w[r2 * cols + cc])) continue;
                adj.get(i).add(j); adj.get(j).add(i);
                union(uf, i, j);
            }
        }
        // Bridge short gaps between separate pieces (the line crossing a small island, coast jag or other feature tile).
        List<int[]> cand = new ArrayList<>();
        List<Double> candD = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (adj.get(i).size() > 1) continue;
            int ri = nodes.get(i) / cols, ci = nodes.get(i) % cols;
            for (int j = 0; j < n; j++) {
                if (find(uf, i) == find(uf, j)) continue;
                int rj = nodes.get(j) / cols, cj = nodes.get(j) % cols;
                double dd = Math.hypot(ri - rj, ci - cj);
                if (dd > JOIN_TILES) continue;
                boolean crossesTown = false;
                for (int k = 1; k < 8; k++) {
                    int rk = (int) Math.round(ri + (rj - ri) * k / 8.0), ck = (int) Math.round(ci + (cj - ci) * k / 8.0);
                    if (town[rk * cols + ck]) crossesTown = true;
                }
                if (crossesTown) continue;
                cand.add(new int[]{i, j}); candD.add(dd);
            }
        }
        Integer[] order = new Integer[cand.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, Comparator.<Integer>comparingDouble(candD::get).thenComparingInt(k -> cand.get(k)[0]).thenComparingInt(k -> cand.get(k)[1]));
        for (int k : order) {
            int i = cand.get(k)[0], j = cand.get(k)[1];
            if (find(uf, i) == find(uf, j)) continue;
            adj.get(i).add(j); adj.get(j).add(i);
            union(uf, i, j);
        }
        // Chains between ends and junctions.
        java.util.Set<Long> used = new java.util.HashSet<>();
        List<List<Integer>> walks = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < n; i++) {
            if (pass == 0 && adj.get(i).size() == 2) continue; // first from ends and junctions, then leftover loops
            for (int j : adj.get(i)) {
                if (used.contains(edge(i, j))) continue;
                List<Integer> walk = new ArrayList<>();
                walk.add(i);
                int prev = i, cur = j;
                used.add(edge(i, j));
                while (true) {
                    walk.add(cur);
                    if (adj.get(cur).size() != 2) break;
                    int next = adj.get(cur).get(0) == prev ? adj.get(cur).get(1) : adj.get(cur).get(0);
                    if (used.contains(edge(cur, next))) break;
                    used.add(edge(cur, next));
                    prev = cur; cur = next;
                }
                walks.add(walk);
            }
        }
        List<Chain> out = new ArrayList<>();
        for (List<Integer> walk : walks) {
            double[] x = new double[walk.size()], z = new double[walk.size()];
            for (int k = 0; k < walk.size(); k++) {
                int t = nodes.get(walk.get(k));
                x[k] = lm.originX + (t % cols + 0.5) * lm.cell;
                z[k] = lm.originZ + (t / cols + 0.5) * lm.cell;
            }
            int a = nodes.get(walk.get(0)), b = nodes.get(walk.get(walk.size() - 1));
            String name = lm.name + " sea route [" + (a / cols + 1) + "," + (a % cols + 1) + "]-[" + (b / cols + 1) + "," + (b % cols + 1) + "]";
            long seed = mix(lm.name.hashCode() * 0x9E3779B97F4A7C15L ^ Math.min(a, b) * 0xC2B2AE3D27D4EB4FL ^ Math.max(a, b));
            Chain ch = smooth(s.mask, name, seed, x, z, SIMPLIFY_TILES * lm.cell);
            if (ch != null) out.add(ch);
        }
        return out;
    }

    private static long edge(int a, int b) { return ((long) Math.min(a, b) << 32) | Math.max(a, b); }
    private static int find(int[] uf, int i) { while (uf[i] != i) { uf[i] = uf[uf[i]]; i = uf[i]; } return i; }
    private static void union(int[] uf, int a, int b) { int ra = find(uf, a), rb = find(uf, b); if (ra != rb) uf[Math.max(ra, rb)] = Math.min(ra, rb); }

    /** Tile-centre chain to a smooth meandering curve, plus its rock positions. Null if too short. */
    private static Chain smooth(WorldMask mask, String name, long seed, double[] x0, double[] z0, double eps) {
        // 1. Straight legs back (the W tiles are a rasterised line).
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < x0.length; i++) pts.add(new double[]{x0[i], z0[i]});
        List<double[]> simple = simplify(pts, eps);
        double total = 0;
        for (int i = 1; i < simple.size(); i++) total += Math.hypot(simple.get(i)[0] - simple.get(i - 1)[0], simple.get(i)[1] - simple.get(i - 1)[1]);
        if (total < 60) return null;
        // 2. A node every ~40 blocks.
        int m = Math.max(2, (int) Math.ceil(total / 40)) + 1;
        double[] x = new double[m], z = new double[m];
        for (int k = 0; k < m; k++) { double[] q = along(simple, total * k / (m - 1)); x[k] = q[0]; z[k] = q[1]; }
        // 3. Round the corners (ends stay put so junctions stay joined).
        for (int pass = 0; pass < 3; pass++) {
            double[] ax = x.clone(), az = z.clone();
            for (int i = 1; i < m - 1; i++) {
                double sx = 0, sz = 0; int k = 0;
                for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) { sx += ax[j]; sz += az[j]; k++; }
                x[i] = sx / k; z[i] = sz / k;
            }
        }
        // 4. Broad meanders, zero at the ends, kept from drifting toward land.
        double[] arc = new double[m];
        for (int i = 1; i < m; i++) arc[i] = arc[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
        double D = arc[m - 1];
        java.util.Random rnd = new java.util.Random(seed);
        if (D > 120 && m > 3) {
            double bend = BEND_MIN + rnd.nextDouble() * (BEND_MAX - BEND_MIN);
            int bends = Math.max(1, (int) Math.round(D / bend));
            double len = D / bends;
            // Gentle: the path follows the route between its towns (a big single swing read as an odd curve in the sea).
            double amp = Math.min(Math.min(Math.max(10, 0.08 * len), 26), 0.1 * D) * (rnd.nextBoolean() ? 1 : -1);
            double ph2 = rnd.nextDouble() * Math.PI * 2;
            double[] off = new double[m], sc = new double[m], tx = new double[m], tz = new double[m];
            for (int i = 0; i < m; i++) {
                double dx = x[Math.min(m - 1, i + 1)] - x[Math.max(0, i - 1)], dz = z[Math.min(m - 1, i + 1)] - z[Math.max(0, i - 1)], l = Math.hypot(dx, dz);
                if (l < 1e-6) { dx = 1; dz = 0; l = 1; }
                tx[i] = dx / l; tz[i] = dz / l;
                double u = arc[i] / D, d = Math.min(arc[i], D - arc[i]);
                off[i] = amp * (Math.sin(Math.PI * bends * u) + 0.22 * Math.sin(Math.PI * u) * Math.sin(Math.PI * bends * 2.3 * u + ph2)) * smoothstep(0, 70, d);
                double f = 1, was = mask.sample(x[i], z[i]).land();
                if (off[i] != 0) while (f > 0.2 && mask.sample(x[i] - tz[i] * off[i] * f, z[i] + tx[i] * off[i] * f).land() > Math.max(0.02, was)) f /= 2;
                sc[i] = f > 0.2 ? f : 0;
            }
            double[] lo = new double[m];
            for (int i = 0; i < m; i++) { double v = 1; for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) v = Math.min(v, sc[j]); lo[i] = v; }
            for (int i = 1; i < m - 1; i++) {
                double v = 0; int k = 0;
                for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) { v += lo[j]; k++; }
                double o = off[i] * Math.min(sc[i], v / k);
                x[i] -= tz[i] * o; z[i] += tx[i] * o;
            }
        }
        // 5. Catmull-Rom curve through the nodes.
        List<double[]> curve = new ArrayList<>();
        int sub = 6;
        for (int i = 0; i < m - 1; i++) {
            double xa = x[Math.max(0, i - 1)], za = z[Math.max(0, i - 1)], x1 = x[i], z1 = z[i], x2 = x[i + 1], z2 = z[i + 1];
            double xb = x[Math.min(m - 1, i + 2)], zb = z[Math.min(m - 1, i + 2)];
            for (int k = 0; k < sub; k++) {
                double t = (double) k / sub, t2 = t * t, t3 = t2 * t;
                curve.add(new double[]{
                        0.5 * (2 * x1 + (-xa + x2) * t + (2 * xa - 5 * x1 + 4 * x2 - xb) * t2 + (-xa + 3 * x1 - 3 * x2 + xb) * t3),
                        0.5 * (2 * z1 + (-za + z2) * t + (2 * za - 5 * z1 + 4 * z2 - zb) * t2 + (-za + 3 * z1 - 3 * z2 + zb) * t3)});
            }
        }
        curve.add(new double[]{x[m - 1], z[m - 1]});
        double[] px = new double[curve.size()], pz = new double[curve.size()];
        for (int i = 0; i < px.length; i++) { px[i] = curve.get(i)[0]; pz[i] = curve.get(i)[1]; }
        Chain ch = new Chain(name, seed, px, pz);
        // Rocks: every 40-80 blocks, alternating sides more often than not, 4-7 blocks from the centre line.
        double L = ch.length();
        int side = rnd.nextBoolean() ? 1 : -1;
        for (double sAt = 15 + rnd.nextDouble() * 40; sAt < L - 15; sAt += STONE_GAP_MIN + rnd.nextDouble() * (STONE_GAP_MAX - STONE_GAP_MIN)) {
            if (rnd.nextDouble() < 0.7) side = -side;
            double[] q = ch.at(sAt);
            double lat = HALF_WIDTH + HALF_WIDTH_VAR + 1.5 + rnd.nextDouble() * 2.5;
            double nx = -q[3] * side, nz = q[2] * side;
            double hr = rnd.nextDouble();
            int h = hr < 0.35 ? 1 : hr < 0.75 ? 2 : 3;
            ch.stones.add(new double[]{sAt, q[0] + nx * lat, q[1] + nz * lat, nx, nz, h, rnd.nextInt(1 << 20)});
        }
        return ch;
    }

    private static double[] along(List<double[]> pts, double s) {
        for (int i = 1; i < pts.size(); i++) {
            double[] a = pts.get(i - 1), b = pts.get(i);
            double l = Math.hypot(b[0] - a[0], b[1] - a[1]);
            if (s <= l || i == pts.size() - 1) { double t = l > 0 ? Math.min(1, s / l) : 0; return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t}; }
            s -= l;
        }
        return pts.get(pts.size() - 1);
    }

    private static List<double[]> simplify(List<double[]> pts, double eps) {
        if (pts.size() < 3) return new ArrayList<>(pts);
        double[] a = pts.get(0), b = pts.get(pts.size() - 1);
        int best = -1; double far = -1;
        for (int i = 1; i < pts.size() - 1; i++) {
            double d = segDist(a[0], a[1], b[0], b[1], pts.get(i)[0], pts.get(i)[1]);
            if (d > far) { far = d; best = i; }
        }
        List<double[]> out = new ArrayList<>();
        if (far <= eps) { out.add(a); out.add(b); return out; }
        List<double[]> l = simplify(pts.subList(0, best + 1), eps), r = simplify(pts.subList(best, pts.size()), eps);
        out.addAll(l.subList(0, l.size() - 1));
        out.addAll(r);
        return out;
    }

    private static double segDist(double ax, double az, double bx, double bz, double x, double z) {
        double dx = bx - ax, dz = bz - az, l2 = dx * dx + dz * dz;
        double t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / l2));
        return Math.hypot(x - ax - dx * t, z - az - dz * t);
    }

    // ------------------------------------------------------------------------------------ where markers may go

    /** 0 (none) .. 1 (full markers) at a point on a route: fades out near land, towns, harbours and built roads. */
    private static double strength(CobbleRegionsState s, Data d, Chain ch, int i) {
        double v = ch.strength[i];
        if (!Double.isNaN(v)) return v;
        double x = ch.px[i], z = ch.pz[i];
        // Coast: land = smoothstep(-64, 64, blocks from the shore), so 0.23 is ~24 blocks out to sea and 0.09 ~40.
        double land = s.mask.sample(x, z).land();
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2;
            land = Math.max(land, s.mask.sample(x + Math.cos(a) * 8, z + Math.sin(a) * 8).land());
        }
        double f = 1 - smoothstep(0.12, 0.30, land);   // ~33 blocks out to sea at full strength, none within ~18
        for (Places p : s.places) {
            for (Town t : p.towns) {
                if (Math.abs(x - t.cx) > t.radius + 300 || Math.abs(z - t.cz) > t.radius + 300) continue;
                f = Math.min(f, smoothstep(32, 72, p.distanceToTown(t, x, z)));
            }
            for (Port pt : p.ports) f = Math.min(f, smoothstep(60, 100, Math.hypot(x - pt.x, z - pt.z)));
        }
        double road = Double.MAX_VALUE;
        long cx = Math.floorDiv((long) Math.floor(x), 64), cz = Math.floorDiv((long) Math.floor(z), 64);
        for (long a = cx - 2; a <= cx + 2; a++) for (long b = cz - 2; b <= cz + 2; b++) {
            List<double[]> l = d.roadGrid.get((a << 32) ^ (b & 0xFFFFFFFFL));
            if (l != null) for (double[] q : l) road = Math.min(road, Math.hypot(x - q[0], z - q[1]));
        }
        f = Math.min(f, smoothstep(20, 44, road));
        ch.strength[i] = f;
        return f;
    }

    // ------------------------------------------------------------------------------------ decoration

    private enum Climate { WARM, TEMPERATE, COLD }

    public static void decorate(WorldGenLevel level, ChunkAccess chunk) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null) return;
        Data d = data(s);
        if (d.chains.isEmpty()) return;
        ChunkPos cp = chunk.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        List<Chain> near = new ArrayList<>();
        for (Chain c : d.chains) if (c.maxX >= x0 - MARGIN && c.minX <= x1 + MARGIN && c.maxZ >= z0 - MARGIN && c.minZ <= z1 + MARGIN) near.add(c);
        if (near.isEmpty()) return;
        // Segments that come close to this chunk: {chain index, segment index}.
        List<int[]> segs = new ArrayList<>();
        for (int ci = 0; ci < near.size(); ci++) {
            Chain c = near.get(ci);
            for (int i = 0; i + 1 < c.px.length; i++) {
                double sx0 = Math.min(c.px[i], c.px[i + 1]), sx1 = Math.max(c.px[i], c.px[i + 1]);
                double sz0 = Math.min(c.pz[i], c.pz[i + 1]), sz1 = Math.max(c.pz[i], c.pz[i + 1]);
                if (sx1 >= x0 - MARGIN && sx0 <= x1 + MARGIN && sz1 >= z0 - MARGIN && sz0 <= z1 + MARGIN) segs.add(new int[]{ci, i});
            }
        }
        int sea = level.getSeaLevel() - 1; // top water block
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        if (!segs.isEmpty()) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            double best = Double.MAX_VALUE, bestS = 0; Chain bc = null; int bi = 0;
            for (int[] sg : segs) {
                Chain c = near.get(sg[0]);
                int i = sg[1];
                double ax = c.px[i], az = c.pz[i], dx = c.px[i + 1] - ax, dz = c.pz[i + 1] - az, l2 = dx * dx + dz * dz;
                double t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((x + 0.5 - ax) * dx + (z + 0.5 - az) * dz) / l2));
                double dd = Math.hypot(x + 0.5 - ax - dx * t, z + 0.5 - az - dz * t);
                if (dd < best) { best = dd; bc = c; bestS = c.ps[i] + (c.ps[i + 1] - c.ps[i]) * t; bi = t < 0.5 ? i : i + 1; }
            }
            if (bc == null || best > 24) continue;
            double base = strength(s, d, bc, bi);
            // Toward a landing the path runs on to the shore (its town, pier or road; S-01) whatever the land, town,
            // harbour and road fades say: they only keep the rocks and the edge life away. Not into a river or lake.
            double land = landing(bc, bestS), f = Math.max(base, land);
            if (f <= 0.02) continue;
            if (land > base && s.column(x, z).hasWater()) continue;
            double hw = bc.halfWidth(bestS) * (0.55 + 0.45 * f);
            int yb = seabed(chunk, m, x, z, sea);
            if (yb == Integer.MIN_VALUE || sea - yb < 2) continue;
            if (f >= 0.3 && sea - yb > MAX_DEPTH) {
                // A path 12+ blocks down hardly shows: the seabed rises under it to MAX_DEPTH, its sides sloping back down.
                int target = (int) Math.floor(sea - MAX_DEPTH - Math.max(0, best - hw) * 1.3);
                m.set(x, yb, z);
                if (target > yb && natural(chunk.getBlockState(m))) {
                    Climate c0 = climate(level, m.set(x, sea, z));
                    BlockState fill = c0 == Climate.COLD ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
                    for (int y = yb + 1; y <= target; y++) {
                        m.set(x, y, z);
                        BlockState st = chunk.getBlockState(m);
                        if (!(st.is(Blocks.WATER) || st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT) || st.is(Blocks.SEAGRASS) || st.is(Blocks.TALL_SEAGRASS))) break;
                        level.setBlock(m, y < target ? Blocks.STONE.defaultBlockState() : fill, 2);
                        yb = y;
                    }
                }
            }
            if (best > 13) continue;
            m.set(x, yb, z);
            BlockState bed = chunk.getBlockState(m);
            if (!natural(bed)) continue;
            Climate cl = climate(level, m.set(x, sea, z));
            long h = hash(x, z, 0x5EA);
            double u = unit(h);
            // Soft, dithered edges: densest along the centre, thinning out over the outer half of the band and a little
            // past it, so the band fades into the natural seabed.
            double edge = best > hw + 3 ? 0 : (best < 0.25 * hw ? 0.97 : 0.85) * (1 - smoothstep(0.3 * hw, hw + 3, best));
            if (edge > 0 && unit(mix(h + 1)) < edge && unit(mix(h + 2)) < Math.min(1, f * 1.6)) {
                m.set(x, yb - 1, z);
                BlockState below = chunk.getBlockState(m);
                boolean firm = !below.isAir() && below.getFluidState().isEmpty();
                BlockState mat = pathBlock(cl, bed, u, firm);
                set(level, m, x, yb, z, mat);
                for (int y = yb + 1; y <= sea; y++) { // clear plants over the path so it shows from above
                    m.set(x, y, z);
                    BlockState st = chunk.getBlockState(m);
                    if (st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT) || st.is(Blocks.SEAGRASS) || st.is(Blocks.TALL_SEAGRASS) || st.is(Blocks.SEA_PICKLE))
                        level.setBlock(m, Blocks.WATER.defaultBlockState(), 2);
                }
            } else if (best > hw + 0.8 && best <= hw + 3 && base >= 0.9) {
                // A little life along the path's edge.
                double r = unit(mix(h + 3));
                m.set(x, yb + 1, z);
                boolean water = chunk.getBlockState(m).is(Blocks.WATER);
                if (cl == Climate.WARM && r < 0.03 && water && bed.isFaceSturdy(chunk, m.set(x, yb, z), net.minecraft.core.Direction.UP)) {
                    set(level, m, x, yb + 1, z, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + (int) (unit(mix(h + 4)) * 3)).setValue(SeaPickleBlock.WATERLOGGED, true));
                } else if (cl == Climate.WARM && r > 0.992 && sea - yb <= 8) {
                    m.set(x, sea + 1, z);
                    if (chunk.getBlockState(m).isAir() && chunk.getBlockState(m.set(x, sea, z)).is(Blocks.WATER)) set(level, m, x, sea + 1, z, Blocks.LILY_PAD.defaultBlockState());
                } else if (cl == Climate.TEMPERATE && r < 0.035 && water && sea - yb >= 6) {
                    int top = Math.min(yb + 2 + (int) (unit(mix(h + 5)) * 5), sea - 3);
                    for (int y = yb + 1; y <= top; y++) {
                        m.set(x, y, z);
                        if (!chunk.getBlockState(m).is(Blocks.WATER)) break;
                        level.setBlock(m, y == top ? Blocks.KELP.defaultBlockState() : Blocks.KELP_PLANT.defaultBlockState(), 2);
                    }
                }
            }
        }
        // Rocks breaking the surface beside the path.
        for (Chain c : near) for (double[] st : c.stones) {
            if (st[1] < x0 - 3 || st[1] > x1 + 3 || st[2] < z0 - 3 || st[2] > z1 + 3) continue;
            double[] q = c.at(st[0]);
            double f = strength(s, d, c, (int) q[4]);
            if (f < 0.6) continue;
            rock(level, chunk, m, c, st, x0, z0, x1, z1, sea);
        }
    }

    private static void rock(WorldGenLevel level, ChunkAccess chunk, BlockPos.MutableBlockPos m, Chain c, double[] st,
                             int x0, int z0, int x1, int z1, int sea) {
        int cx = (int) Math.floor(st[1]), cz = (int) Math.floor(st[2]);
        double nx = st[3], nz = st[4];
        int h = (int) st[5];
        long shape = mix(c.seed ^ (long) st[6] * 0x9E3779B97F4A7C15L);
        Climate cl = climate(level, m.set(cx, sea, cz));
        // The rock's columns: its peak, plus up to three lower ones along the path or outward (never toward the centre line).
        int tx = (int) Math.round(nz), tz = (int) Math.round(-nx), ox = (int) Math.round(nx), oz = (int) Math.round(nz);
        int[][] extra = {{tx, tz}, {-tx, -tz}, {ox, oz}, {ox + tx, oz + tz}};
        List<int[]> cols = new ArrayList<>();
        cols.add(new int[]{cx, cz, sea + h});
        int count = (int) (unit(shape) * 4); // 0..3 extra columns
        for (int k = 0; k < extra.length && count > 0; k++) {
            if (unit(mix(shape + k + 1)) < 0.35) continue;
            if (extra[k][0] == 0 && extra[k][1] == 0) continue;
            int top = sea + h - 1 - (unit(mix(shape + 11 + k)) < 0.5 ? 1 : 0);
            cols.add(new int[]{cx + extra[k][0], cz + extra[k][1], Math.max(sea - 1, top)});
            count--;
        }
        for (int[] col : cols) {
            int x = col[0], z = col[1], top = col[2];
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            int yb = seabed(chunk, m, x, z, sea);
            if (yb == Integer.MIN_VALUE || sea - yb > 45) continue;
            for (int y = yb; y <= top; y++) {
                m.set(x, y, z);
                BlockState old = chunk.getBlockState(m);
                if (y == yb && !natural(old)) break;
                if (y > yb && !(old.isAir() || old.is(Blocks.ICE) || !old.getFluidState().isEmpty())) continue;
                level.setBlock(m, rockBlock(cl, unit(hash(x, z, y * 31 + 7)), y > sea), 2);
            }
        }
    }

    /** Y of the seabed block under open water reaching the surface at `sea`, or MIN_VALUE if this is not open sea. */
    private static int seabed(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, int sea) {
        m.set(x, sea + 1, z);
        if (!chunk.getBlockState(m).isAir() && !chunk.getBlockState(m).is(Blocks.LILY_PAD)) return Integer.MIN_VALUE; // land or something built
        int min = Math.max(chunk.getMinBuildHeight(), sea - 64);
        for (int y = sea; y > min; y--) {
            m.set(x, y, z);
            BlockState st = chunk.getBlockState(m);
            if (!st.getFluidState().isEmpty() || (y == sea && st.is(Blocks.ICE))) continue;
            return y == sea ? Integer.MIN_VALUE : y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean natural(BlockState st) {
        return st.is(dev.cobbleregions.world.Ground.NATURAL);
    }

    private static Climate climate(WorldGenLevel level, BlockPos pos) {
        String k = level.getBiome(pos).unwrapKey().map(e -> e.location().getPath()).orElse("");
        if (k.contains("frozen") || k.contains("cold") || k.contains("snowy") || k.contains("ice")) return Climate.COLD;
        if (k.contains("warm") || k.contains("tropic") || k.contains("mangrove")) return Climate.WARM;
        return Climate.TEMPERATE;
    }

    /** The path's seabed block: contrasts with the natural bed (u: per-column random 0..1; firm: solid ground under it). */
    private static BlockState pathBlock(Climate cl, BlockState bed, double u, boolean firm) {
        Block b;
        boolean sandy = bed.is(BlockTags.SAND) || bed.is(Blocks.SANDSTONE);
        boolean gravelly = bed.is(Blocks.GRAVEL);
        switch (cl) {
            case WARM -> b = u < 0.55 ? Blocks.CLAY : u < 0.75 ? Blocks.CALCITE : u < 0.87 ? Blocks.PRISMARINE
                    : u < 0.91 ? Blocks.BRAIN_CORAL_BLOCK : u < 0.95 ? Blocks.TUBE_CORAL_BLOCK : u < 0.98 ? Blocks.HORN_CORAL_BLOCK : Blocks.FIRE_CORAL_BLOCK;
            case COLD -> b = gravelly ? (u < 0.55 ? Blocks.STONE : u < 0.85 ? Blocks.ANDESITE : Blocks.COBBLESTONE)
                    : (u < 0.75 ? Blocks.GRAVEL : u < 0.92 ? Blocks.STONE : Blocks.ANDESITE);
            default -> b = sandy ? (u < 0.72 ? Blocks.GRAVEL : u < 0.92 ? Blocks.CLAY : Blocks.ANDESITE)
                    : (u < 0.8 ? Blocks.SAND : u < 0.95 ? Blocks.CLAY : Blocks.SMOOTH_SANDSTONE);
        }
        if (!firm && (b == Blocks.SAND || b == Blocks.GRAVEL)) b = Blocks.CLAY; // nothing to fall through
        return b.defaultBlockState();
    }

    private static BlockState rockBlock(Climate cl, double u, boolean aboveWater) {
        Block b = switch (cl) {
            case WARM -> u < 0.4 ? Blocks.CALCITE : u < 0.65 ? Blocks.STONE : u < 0.85 ? Blocks.MOSSY_COBBLESTONE : Blocks.DIORITE;
            case COLD -> u < 0.4 ? Blocks.TUFF : u < 0.7 ? Blocks.ANDESITE : Blocks.STONE;
            default -> aboveWater ? (u < 0.4 ? Blocks.MOSSY_COBBLESTONE : u < 0.75 ? Blocks.STONE : Blocks.ANDESITE)
                    : (u < 0.45 ? Blocks.STONE : u < 0.75 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE);
        };
        return b.defaultBlockState();
    }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        level.setBlock(m, st, 2);
    }

    // ------------------------------------------------------------------------------------ hashing

    static long mix(long h) {
        h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33; h *= 0xC4CEB9FE1A85EC53L; h ^= h >>> 33;
        return h;
    }
    static long hash(int x, int z, long salt) { return mix(x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L); }
    static double unit(long h) { return (h >>> 11) * 0x1.0p-53; }

    /** Smooth 1-D value noise in [-1, 1]. */
    static double valueNoise(long seed, double t) {
        long i = (long) Math.floor(t);
        double f = t - i, w = f * f * (3 - 2 * f);
        double a = unit(mix(seed ^ i * 0x9E3779B97F4A7C15L)) * 2 - 1, b = unit(mix(seed ^ (i + 1) * 0x9E3779B97F4A7C15L)) * 2 - 1;
        return a + (b - a) * w;
    }

    static double smoothstep(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
