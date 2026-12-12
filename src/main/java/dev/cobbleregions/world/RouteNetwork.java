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
public final class RouteNetwork {
    private final Places host;

    RouteNetwork(Places host) { this.host = host; }

    /**
     * The village at this town has been laid out: join each route that ends here to the nearest street
     * piece (boxes {minX, minZ, maxX, maxZ}) with a short narrow road.
     */
    public void connectTown(Town t, List<int[]> streets) {
        List<double[]> cs = new ArrayList<>();
        List<Road> rs = new ArrayList<>();
        for (Road r : host.roads) {
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? r.startTown() : r.endTown()) != t) continue;
                double[] e = r.at(end == 0 ? 0 : r.length());
                double bx = 0, bz = 0, best = Double.MAX_VALUE;
                for (int[] b : streets) {
                    // Aim for the street's centre line (its long axis), not its very edge. R-03: a street piece's box is
                    // wider than its paving (11 wide for a 3-wide cobbled street at Viridian), and aiming anywhere 2 inside
                    // the box left the connector ending on the grass beside the street, 1-3 blocks short of it.
                    double mx = (b[0] + b[2]) / 2.0 + 0.5, mz = (b[1] + b[3]) / 2.0 + 0.5;
                    boolean alongZ = b[3] - b[1] >= b[2] - b[0];
                    double x0 = alongZ ? mx : Math.min(b[0] + 2, mx), x1 = alongZ ? mx : Math.max(b[2] - 2, mx);
                    double z0 = alongZ ? Math.min(b[1] + 2, mz) : mz, z1 = alongZ ? Math.max(b[3] - 2, mz) : mz;
                    double qx = Math.max(x0, Math.min(x1, e[0])), qz = Math.max(z0, Math.min(z1, e[1]));
                    double d = Math.hypot(qx - e[0], qz - e[1]);
                    if (d < best) { best = d; bx = qx; bz = qz; }
                }
                if (best < 1 || best > 4 * host.lm.cell) continue;
                cs.add(new double[]{e[0], e[1], bx, bz});
                rs.add(r);
            }
        }
        t.connectorRoads = rs.toArray(new Road[0]);
        t.connectors = cs.toArray(new double[0][]);
        // Waystone spots: just outside the streets nearest the town centre, facing the street.
        List<int[]> near = new ArrayList<>(streets);
        near.sort(java.util.Comparator.comparingDouble(b -> Math.hypot((b[0] + b[2]) / 2.0 - t.cx, (b[1] + b[3]) / 2.0 - t.cz)));
        List<int[]> spots = new ArrayList<>();
        for (int[] b : near.subList(0, Math.min(8, near.size()))) {
            int mx = (b[0] + b[2]) / 2, mz = (b[1] + b[3]) / 2;
            int[][] sides = {{mx, b[1] - 2, 2}, {b[2] + 2, mz, 3}, {mx, b[3] + 2, 0}, {b[0] - 2, mz, 1}};
            for (int[] sp : sides) {
                boolean inside = false;
                for (int[] o : streets) if (sp[0] >= o[0] - 1 && sp[0] <= o[2] + 1 && sp[1] >= o[1] - 1 && sp[1] <= o[3] + 1) { inside = true; break; }
                if (!inside) spots.add(sp);
            }
        }
        t.waystoneSpots = spots.toArray(new int[0][]);
    }

    /**
     * A city build is planned at this town: join each route that ends here to the exit `target` picks for it (a point
     * on the city's edge, or null to leave that route as it is) with a short narrow road.
     */
    public void connectCity(Town t, java.util.function.BiFunction<Road, double[], double[]> target) {
        List<double[]> cs = new ArrayList<>();
        List<Road> rs = new ArrayList<>();
        for (Road r : host.roads) {
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? r.startTown() : r.endTown()) != t) continue;
                double[] e = r.at(end == 0 ? 0 : r.length());
                double[] b = target.apply(r, e);
                if (b == null || Math.hypot(b[0] - e[0], b[1] - e[1]) < 1) continue;
                cs.add(new double[]{e[0], e[1], b[0], b[1]});
                rs.add(r);
            }
        }
        t.connectorRoads = rs.toArray(new Road[0]);
        t.connectors = cs.toArray(new double[0][]);
        t.waystoneSpots = new int[0][];
    }

    /** The nearest big city whose edge is within `dist` blocks, as {distance to its edge}, or NaN. */
    public double bigCityDistance(double x, double z, double dist) {
        double best = Double.NaN;
        for (Town t : host.towns) {
            if (!t.big) continue;
            double d = Math.max(0, Math.hypot(x - t.cx, z - t.cz) - t.radius);
            if (d <= dist && (Double.isNaN(best) || d < best)) best = d;
        }
        return best;
    }

    /** The route nearest to a block position (within `max` blocks of its edge), or null. */
    public Road nearestRoad(double x, double z, double max) {
        Road best = null;
        double bd = max;
        for (Road r : host.roads) {
            if (!r.near(x, z, x, z, bd + r.halfWidth)) continue;
            for (int i = 0; i < r.px.length - 1; i++) {
                double[] p = project(r.px[i], r.pz[i], r.px[i + 1], r.pz[i + 1], x, z);
                double d = p[0] - r.halfWidth;
                if (d < bd) { bd = d; best = r; }
            }
        }
        return best;
    }

    /** Distance from a block position to the nearest road edge (negative on the road), up to `max`. */
    public double roadDistance(double x, double z, double max) {
        double best = max;
        for (Road r : host.roads) {
            if (!r.near(x, z, x, z, max + r.halfWidth)) continue;
            for (int i = 0; i < r.px.length - 1; i++) {
                double ax = r.px[i], az = r.pz[i], bx = r.px[i + 1], bz = r.pz[i + 1];
                if (Math.min(ax, bx) > x + max + r.halfWidth || Math.max(ax, bx) < x - max - r.halfWidth
                        || Math.min(az, bz) > z + max + r.halfWidth || Math.max(az, bz) < z - max - r.halfWidth) continue;
                double[] p = project(ax, az, bx, bz, x, z);
                double sArc = r.ps[i] + (r.ps[i + 1] - r.ps[i]) * p[1];
                best = Math.min(best, p[0] - r.halfWidthAt(sArc));
            }
        }
        return best;
    }

    /** Whether a box (block coords) touches a road (plus `margin`) or a roadside pad. */
    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ, double margin, boolean pads) {
        if (pads) for (Pad p : host.pads) {
            double dx = Math.max(0, Math.max(minX - p.x, p.x - maxX)), dz = Math.max(0, Math.max(minZ - p.z, p.z - maxZ));
            if (Math.hypot(dx, dz) <= p.radius) return true;
        }
        for (Road r : host.roads) {
            double m = r.halfWidth + margin;
            if (!r.near(minX, minZ, maxX, maxZ, m)) continue;
            for (int i = 0; i < r.px.length - 1; i++) {
                double ax = r.px[i], az = r.pz[i], bx = r.px[i + 1], bz = r.pz[i + 1];
                if (Math.min(ax, bx) > maxX + m || Math.max(ax, bx) < minX - m || Math.min(az, bz) > maxZ + m || Math.max(az, bz) < minZ - m) continue;
                double len = Math.hypot(bx - ax, bz - az);
                int n = Math.max(1, (int) Math.ceil(len / 2));
                for (int k = 0; k <= n; k++) {
                    double t = (double) k / n, px = ax + (bx - ax) * t, pz = az + (bz - az) * t;
                    double dx = Math.max(0, Math.max(minX - px, px - maxX)), dz = Math.max(0, Math.max(minZ - pz, pz - maxZ));
                    double hw = r.halfWidthAt(r.ps[i] + (r.ps[i + 1] - r.ps[i]) * t);
                    if (Math.hypot(dx, dz) <= hw + margin) return true;
                }
            }
        }
        return false;
    }

    static final double SWITCHBACK_GRADE = 0.18, SWITCHBACK_MAX_SIDE = 56, SWITCHBACK_RADIUS = 12;

    /**
     * Switchbacks down into the town at the end of {@code nodes} (its edge, the last node). The plain route nodes within
     * the length the legs need are dropped and the zig-zag runs from the route node there to the edge; the turns are
     * anchored "descent" (shape only, like a switchback's) so the profile cuts the road down along them (profile()).
     */
    void townDescent(String route, List<double[]> nodes, List<Object> anchors, double rise) {
        int last = nodes.size() - 1;
        if (last < 1) return;
        List<double[]> keepN = new ArrayList<>(nodes);
        List<Object> keepA = new ArrayList<>(anchors);
        double[] e = nodes.get(last);
        Object edgeAnchor = anchors.get(last);
        double side = SWITCHBACK_MAX_SIDE, drop = DESCENT_GRADE * (2 * side - 2 * SWITCHBACK_LANDING);
        int turns = (int) Math.ceil(rise / drop);
        double want = (turns + 1) * (drop + DESCENT_GAP);
        int j = last - 1;
        while (j > 0 && anchors.get(j) == null && Math.hypot(nodes.get(j)[0] - e[0], nodes.get(j)[1] - e[1]) < want) j--;
        double[] top = nodes.get(j);
        double D = Math.hypot(top[0] - e[0], top[1] - e[1]);
        int legs = (int) Math.max(2, Math.min(turns + 1, Math.floor(D / (DESCENT_GAP + 2 * SWITCHBACK_RADIUS))));
        int added = 0;
        if (D >= 2 * (drop + DESCENT_GAP)) {
            for (int i = last; i > j; i--) { nodes.remove(i); anchors.remove(i); }
            added = layTurns(nodes, anchors, top[0], top[1], e[0], e[1], legs, side, "descent", new StringBuilder());
            nodes.add(e); anchors.add(edgeAnchor);
        }
        if (added == 0) {   // no room for the long legs (an anchored node close by, or turns off the land): the ordinary switchback
            nodes.clear(); nodes.addAll(keepN); anchors.clear(); anchors.addAll(keepA);
            double[] b = nodes.remove(last); Object ba = anchors.remove(last);
            double[] a0 = nodes.get(last - 1);
            CobbleRegions.LOG.info("[Cobble Regions] {}: no room for switchbacks down into the town at {} {} ({} blocks)", route, (int) e[0], (int) e[1], (int) D);
            addSwitchback(route, nodes, anchors, a0[0], a0[1], b[0], b[1], rise);
            nodes.add(b); anchors.add(ba);
            return;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: switchbacks down {} blocks into the town at {} {}: {} turns over {} blocks (wanted {})", route,
                (int) rise, (int) e[0], (int) e[1], added, (int) D, (int) want);
    }

    /**
     * Zig-zag legs between two route tiles where the climb is steep: 2-4 legs whose length gives about SWITCHBACK_GRADE,
     * the turns pinned (anchor "switchback") so the meander and corner rounding keep them; each turn is moved in toward the
     * line until it is clear of sea, towns and tunnels. Logged.
     */
    void addSwitchback(String route, List<double[]> nodes, List<Object> anchors, int[] a, int[] b, double rise) {
        addSwitchback(route, nodes, anchors, host.cx(a[1]), host.cz(a[0]), host.cx(b[1]), host.cz(b[0]), rise);
    }

    /** The same between two points (a town's edge and the route tile beside it). */
    void addSwitchback(String route, List<double[]> nodes, List<Object> anchors, double ax, double az, double bx, double bz, double rise) {
        double L = Math.hypot(bx - ax, bz - az);
        if (L < 1) return;
        double need = rise / SWITCHBACK_GRADE;
        int legs = (int) Math.max(2, Math.min(4, Math.ceil(need / L)));
        double leg = need / legs, along = L / legs;
        double side = Math.min(SWITCHBACK_MAX_SIDE, Math.sqrt(Math.max(0, leg * leg - along * along)) / 2);
        if (side < 8) return;
        StringBuilder turnsLog = new StringBuilder();
        int added = layTurns(nodes, anchors, ax, az, bx, bz, legs, side, "switchback", turnsLog);
        if (added > 0) CobbleRegions.LOG.info("[Cobble Regions] {}: switchback with {} turns near {} {} (climb {} blocks over {} blocks), turns at{}", route, added,
                (int) ((ax + bx) / 2), (int) ((az + bz) / 2), (int) rise, (int) L, turnsLog);
        else CobbleRegions.LOG.info("[Cobble Regions] {}: no room for switchbacks near {} {}", route, (int) ((ax + bx) / 2), (int) ((az + bz) / 2));
    }

    /** The turns of a zig-zag from a to b ({@code legs} legs, turns {@code side} blocks either side of the line), anchored {@code tag}. */
    int layTurns(List<double[]> nodes, List<Object> anchors, double ax, double az, double bx, double bz, int legs, double side, String tag, StringBuilder turnsLog) {
        double L = Math.hypot(bx - ax, bz - az), along = L / legs;
        double ux = (bx - ax) / L, uz = (bz - az) / L, px = -uz, pz = ux;
        int added = 0;
        // Each turn is a bend with a real radius: an entry and an exit point SWITCHBACK_RADIUS before and after the turn
        // along the line (both pinned), so the hairpin reads as a turn instead of collapsing to a point.
        double R = Math.min(along / 2 - 2, SWITCHBACK_RADIUS);
        for (int k = 1; k < legs; k++) {
            double f = (double) k / legs, o = (k % 2 == 1 ? side : -side);
            double x = ax + (bx - ax) * f, z = az + (bz - az) * f;
            double sc = 1;
            while (sc > 0.2 && !inCorridor(x + px * o * sc, z + pz * o * sc, x, z)) sc /= 2;
            if (sc <= 0.2) continue;
            double tx = x + px * o * sc, tz = z + pz * o * sc;
            turnsLog.append(' ').append((int) tx).append(',').append((int) tz);
            if (R >= 4) {
                nodes.add(new double[]{tx - ux * R, tz - uz * R}); anchors.add(tag);
                nodes.add(new double[]{tx + ux * R, tz + uz * R}); anchors.add(tag);
            } else { nodes.add(new double[]{tx, tz}); anchors.add(tag); }
            added++;
        }
        return added;
    }

    Town adjacentTown(int[] rc) { return adjacentTown(rc, null); }

    /** A town next to this route cell, other than `not` if there is one (a one-tile route between two towns, e.g. Route 102). */
    Town adjacentTown(int[] rc, Town not) {
        Town any = null;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int r = rc[0] + dr, c = rc[1] + dc;
            if ((dr != 0 || dc != 0) && r >= 0 && c >= 0 && r < host.lm.rows && c < host.lm.cols && host.owner[r * host.lm.cols + c] instanceof Town t) {
                if (t != not) return t;
                any = t;
            }
        }
        return any;
    }

    /** Point on the edge of the town cell next to this route cell (halfway between the two centres), pulled in to
     *  {@link #END_REACH} of a village's start chunk. */
    double[] edgePoint(int[] rc, Town t) {
        int[] best = t.cells.get(0);
        double bd = Double.MAX_VALUE;
        for (int[] c : t.cells) {
            double d = Math.hypot(c[0] - rc[0], c[1] - rc[1]);
            if (d < bd) { bd = d; best = c; }
        }
        double[] p = {(host.cx(rc[1]) + host.cx(best[1])) / 2, (host.cz(rc[0]) + host.cz(best[0])) / 2};
        // C-06: a route meets a village's streets through the short connector connectTown lays once the village is laid
        // out, and only chunks within 8 of the village's start chunk are sure to be shaped after that. On a town several
        // tiles wide the tile edge lay further out (Oreburgh's west edge, where Oreburgh Gate's road arrives, ~170 blocks
        // from its start chunk): when those chunks came first the connector wasn't known yet, leaving 16 blocks of bare
        // ground and a 2-block step between the road's end and the streets. The road itself runs on to END_REACH.
        if (t.city == null && !t.onWater) {
            double sx = Math.floor(t.cx / 16) * 16 + 8, sz = Math.floor(t.cz / 16) * 16 + 8;
            double d = Math.max(Math.abs(p[0] - sx), Math.abs(p[1] - sz));
            if (d > END_REACH) { double f = END_REACH / d; p = new double[]{sx + (p[0] - sx) * f, sz + (p[1] - sz) * f}; }
        }
        return p;
    }

    /** Chebyshev distance from a village's start chunk centre within which a route's end at that town lies (7 chunks, so
     *  the connector to its streets is shaped after the village exists, whichever chunk generates first). */
    static final double END_REACH = 104;

    /**
     * A cave route's surface mouth never sits inside a town: path cells at either end that are town tiles are dropped, so
     * the passage opens on the first tile past the town (as in the games: Mt. Coronet's west entrance is on Route 211, just
     * east of Eterna). A mouth inside a town put its mound (the arch top plus cover, from the natural ground at the mouth)
     * over the town's levelled ground: Eterna's west half was raised 30-40 blocks and its village and gym were laid out on
     * that hill. Ends in a cavern stay; a route that would keep fewer than two cells is left as it is.
     */
    /**
     * C-11: a cave route's surface mouth near a landmark's pad (within Caves.MOUTH_PLACE_REACH of its edge) already takes
     * the pad's height (P4), but it stayed where the map put it: Victory Road's north mouth, 30 blocks past the League's
     * pad and under the mountain beside it, came out 100 blocks under the ground, and its level step cut a square shaft
     * down to it with no way out to the League. The route now runs on underground to just inside the pad's edge and opens
     * there, onto the pad's level ground. Only plateau pads (a circle of PLATEAU_PAD or more: the Leagues), which a route
     * leads onto; a building's yard beside a mouth (the Pokémon Mansion by Seafoam, the Route 5 Day Care by the
     * Underground Path) is not where the cave comes out. Not where a route is anchored to that mouth (it brings its own
     * approach).
     */
    static final double PLATEAU_PAD = 48;
    void mouthsToLandPads(List<Places.RouteSpec> specs) {
        if (host.landPads.isEmpty()) return;
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            for (boolean atA : new boolean[]{true, false}) {
                if (!t.surfaceEnd(atA) || t.sideEnd(atA)) continue;
                double ex = atA ? t.ax : t.bx, ez = atA ? t.az : t.bz;
                boolean anchored = false;
                for (Places.RouteSpec sp : specs) for (int i = 0; i < sp.anchors.size(); i++)
                    if (sp.anchors.get(i) == t && Math.hypot(sp.nodes.get(i)[0] - ex, sp.nodes.get(i)[1] - ez) < host.lm.cell / 2.0) anchored = true;
                if (anchored) continue;
                double best = Double.MAX_VALUE;
                double[] hit = null;
                for (LandPad lp : host.landPads) {
                    double big = 0;
                    for (double[] c : lp.circles) big = Math.max(big, c[2]);
                    if (big < PLATEAU_PAD) continue;
                    for (double[] c : lp.circles) {
                        double d = Math.hypot(ex - c[0], ez - c[1]);
                        if (d - c[2] < best) { best = d - c[2]; hit = c; }
                    }
                }
                if (hit == null || best <= 0 || best > Caves.MOUTH_PLACE_REACH) continue;
                double d = Math.hypot(ex - hit[0], ez - hit[1]), in = Math.max(0, hit[2] - 2);
                double tx = hit[0] + (ex - hit[0]) / d * in, tz = hit[1] + (ez - hit[1]) / d * in;
                t.extendEnd(atA, tx, tz);
                CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} runs on {} blocks to the pad at {} {} (C-11)",
                        t.name, atA ? "A" : "B", (int) Math.round(best + 2), (int) tx, (int) tz);
            }
        }
    }

    List<int[]> mouthsOutOfTowns(List<int[]> path, String placesName, String name) {
        int a = 0, b = path.size() - 1;
        while (a < b && cavernAt(path.get(a)) == null && host.owner[path.get(a)[0] * host.lm.cols + path.get(a)[1]] instanceof Town) a++;
        while (b > a && cavernAt(path.get(b)) == null && host.owner[path.get(b)[0] * host.lm.cols + path.get(b)[1]] instanceof Town) b--;
        if (a == 0 && b == path.size() - 1) return path;
        if (b - a < 1) {
            CobbleRegions.LOG.warn("[Cobble Regions] {}: cave {} lies inside towns; its mouths stay where the map puts them", placesName, name);
            return path;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: cave {}: mouths moved out of the town ({} tile(s) at the start, {} at the end)", placesName, name, a, path.size() - 1 - b);
        return new ArrayList<>(path.subList(a, b + 1));
    }

    Cavern cavernAt(int[] rc) {
        for (Cavern c : host.caverns) if (c.member[rc[0] * host.lm.cols + rc[1]]) return c;
        return null;
    }

    Tunnel tunnelAt(int[] rc) {
        double x = host.cx(rc[1]), z = host.cz(rc[0]);
        for (Tunnel t : host.tunnels) if ((t.ax == x && t.az == z) || (t.bx == x && t.bz == z)) return t;
        return null;
    }

    /**
     * Turns a route's tile-centre nodes into broad natural curves. Returns the new nodes {x[], z[]}; `anchors` gets
     * null entries for the nodes inserted between the originals.
     * <ol>
     *   <li>Rounds the grid's corners (a few passes of a moving average over free nodes).</li>
     *   <li>Doubles the node density (a node every ~40 blocks) so the curves stay smooth.</li>
     *   <li>Between each pair of pinned nodes (town edges, tunnel mouths) lays a meander of whole bends, every
     *       BEND_MIN..BEND_MAX blocks, whose offset is exactly zero at the pinned nodes and fades in over the first
     *       ~70 blocks, so town ends and the narrowing into town streets stay put.</li>
     *   <li>Keeps the road in its corridor: a displaced node may not reach the sea, a town or a tunnel; such nodes get a
     *       smaller offset, and the per-node scale is smoothed so this never makes a kink.</li>
     * </ol>
     */
    double[][] wobble(double[] nx, double[] nz, List<Object> anchors, int seed) {
        int n = nx.length;
        if (n < 3) return new double[][]{nx, nz};
        boolean[] pinned = new boolean[n];
        pinned[0] = pinned[n - 1] = true;
        for (int i = 0; i < n; i++) if (anchors.get(i) != null) pinned[i] = true;
        // 1. Round the grid's right-angle corners.
        for (int pass = 0; pass < 3; pass++) {
            double[] ax = nx.clone(), az = nz.clone();
            for (int i = 1; i < n - 1; i++) {
                if (pinned[i]) continue;
                double sx = 0, sz = 0; int k = 0;
                // (a short route's nodes all average to one point in the full window, and its middle kinked back on itself:
                // Route 26-27 below Mt. Silver; there the window is the same either side)
                int w = n <= 4 ? Math.min(i, n - 1 - i) : 2;
                for (int j = Math.max(0, i - w); j <= Math.min(n - 1, i + w); j++) { sx += ax[j]; sz += az[j]; k++; }
                nx[i] = sx / k; nz[i] = sz / k;
            }
        }
        // 2. Densify: a Catmull-Rom midpoint between each pair of nodes.
        int m = 2 * n - 1;
        double[] x = new double[m], z = new double[m];
        boolean[] pin = new boolean[m];
        List<Object> anc = new ArrayList<>(m);
        for (int i = 0; i < n; i++) {
            x[2 * i] = nx[i]; z[2 * i] = nz[i]; pin[2 * i] = pinned[i]; anc.add(anchors.get(i));
            if (i == n - 1) break;
            double x0 = nx[Math.max(0, i - 1)], z0 = nz[Math.max(0, i - 1)], x3 = nx[Math.min(n - 1, i + 2)], z3 = nz[Math.min(n - 1, i + 2)];
            x[2 * i + 1] = (-x0 + 9 * nx[i] + 9 * nx[i + 1] - x3) / 16;
            z[2 * i + 1] = (-z0 + 9 * nz[i] + 9 * nz[i + 1] - z3) / 16;
            anc.add(null);
        }
        anchors.clear(); anchors.addAll(anc);
        // 3. Meander between pinned nodes, along the rounded line.
        double[] arc = new double[m];
        for (int i = 1; i < m; i++) arc[i] = arc[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
        java.util.Random rnd = new java.util.Random(seed * 31L + host.lm.name.hashCode());
        double[] off = new double[m];
        int a = 0;
        while (a < m - 1) {
            int b = a + 1;
            while (!pin[b]) b++;
            double D = arc[b] - arc[a];
            if (b - a >= 2 && D > 120) {
                double bend = BEND_MIN + rnd.nextDouble() * (BEND_MAX - BEND_MIN);
                int bends = Math.max(1, (int) Math.round(D / bend));
                double len = D / bends;
                double amp = Math.min(Math.max(16, 0.17 * len), 0.22 * D) * (rnd.nextBoolean() ? 1 : -1);
                double ph2 = rnd.nextDouble() * Math.PI * 2;
                for (int i = a + 1; i < b; i++) {
                    double u = (arc[i] - arc[a]) / D, d = Math.min(arc[i] - arc[a], arc[b] - arc[i]);
                    double main = Math.sin(Math.PI * bends * u);
                    double extra = 0.22 * Math.sin(Math.PI * u) * Math.sin(Math.PI * bends * 2.3 * u + ph2); // breaks up the regular rhythm
                    off[i] = amp * (main + extra) * smoothstep(0, 70, d);
                }
            }
            a = b;
        }
        // 4. Corridor: largest of 1, 1/2, 1/4, 0 of the offset that keeps the node clear of sea, towns and tunnels.
        double[] scale = new double[m];
        double[] tx = new double[m], tz = new double[m];
        for (int i = 0; i < m; i++) {
            double dx = x[Math.min(m - 1, i + 1)] - x[Math.max(0, i - 1)], dz = z[Math.min(m - 1, i + 1)] - z[Math.max(0, i - 1)], l = Math.hypot(dx, dz);
            if (l < 1e-6) { dx = 1; dz = 0; l = 1; }
            tx[i] = dx / l; tz[i] = dz / l;
        }
        // Per stretch between pins, the meander's sign (which side it bends to first) that fits the corridor best.
        a = 0;
        while (a < m - 1) {
            int b = a + 1;
            while (!pin[b]) b++;
            double best = -1;
            double[] bestScale = null;
            for (int sign = 1; sign >= -1; sign -= 2) {
                double[] sc = new double[b - a + 1];
                double total = 0;
                for (int i = a; i <= b; i++) {
                    double o = off[i] * sign, f = 1;
                    if (o != 0) while (f > 0.2 && !inCorridor(x[i] - tz[i] * o * f, z[i] + tx[i] * o * f, x[i], z[i])) f /= 2;
                    sc[i - a] = f > 0.2 ? f : 0;
                    total += sc[i - a] * Math.abs(off[i]);
                }
                if (total > best + 1e-9) { best = total; bestScale = sc; if (sign == -1) for (int i = a; i <= b; i++) off[i] = -off[i]; }
                else if (sign == -1) { /* keep the first sign */ }
            }
            for (int i = a; i <= b; i++) scale[i] = bestScale[i - a];
            a = b;
        }
        double[] lo = new double[m];
        for (int i = 0; i < m; i++) { double v = 1; for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) v = Math.min(v, scale[j]); lo[i] = v; }
        for (int i = 0; i < m; i++) {
            if (pin[i]) continue;
            double v = 0; int k = 0;
            for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) { v += lo[j]; k++; }
            double o = off[i] * Math.min(scale[i], v / k);
            x[i] -= tz[i] * o;
            z[i] += tx[i] * o;
        }
        return new double[][]{x, z};
    }

    /** A displaced route node may sit on land (not nearer the sea than it was or 32 blocks), and not in a town or tunnel cell. */
    boolean inCorridor(double x, double z, double ox, double oz) {
        if (host.waterWork.lakeInside(x, z) > -(LAKE_BANK * 0.5 + 8)) return false;
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return false;
        double coast = host.lm.sdfBlocks(host.lm.gu(x), host.lm.gv(z)), was = host.lm.sdfBlocks(host.lm.gu(ox), host.lm.gv(oz));
        if (coast < Math.min(32, was)) return false;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int rr = host.row(z + dr * 12.0), cc = host.col(x + dc * 12.0);
            if (rr < 0 || cc < 0 || rr >= host.lm.rows || cc >= host.lm.cols) return false;
            Object own = host.owner[rr * host.lm.cols + cc];
            if (own instanceof Town || own instanceof Tunnel || "E".equals(host.tokens[rr * host.lm.cols + cc])) return false;
        }
        return true;
    }

    static final double JOIN_REACH = 110, PIECE_REACH = 150, JOIN_LEAD = 40;

    /**
     * Routes that end on another route instead of at a town or cave: snap the free end onto that route so the two
     * meet cleanly. A route continuing another one (pieces of one route, ends within PIECE_REACH) starts exactly at
     * the other's end, heading the same way (a pinned lead node JOIN_LEAD blocks along its end tangent); a branch
     * ends on the other's centre line (no stub crossing it). Joined ends take the other route's grade.
     */
    void joinRoutes(List<Places.RouteSpec> specs) {
        int n = host.roads.size();
        // 1. Plan, from the first-pass geometry: which free end joins which route.
        int[][] target = new int[n][]; // per road: {start target, end target}, -1 = none
        double[][] merge = new double[n][2]; // arc length on the target where a shared town end merges in, or 0
        java.util.Set<Long> links = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) {
            target[i] = new int[]{-1, -1};
            Road r = host.roads.get(i);
            Places.RouteSpec sp = specs.get(i);
            for (int end = 0; end < 2; end++) {
                Object anchor = sp.anchors.get(end == 0 ? 0 : sp.nodes.size() - 1);
                double[] e = r.at(end == 0 ? 0 : r.length());
                if (anchor instanceof Town t) {
                    // Two routes leaving a town from the same spot: the later one merges into the earlier one
                    // before the town, in a smooth Y, instead of both running side by side to one point.
                    for (int j = 0; j < i; j++) {
                        Road o = host.roads.get(j);
                        for (int oe = 0; oe < 2; oe++) {
                            if ((oe == 0 ? o.startTown() : o.endTown()) != t) continue;
                            double[] f = o.at(oe == 0 ? 0 : o.length());
                            if (Math.hypot(e[0] - f[0], e[1] - f[1]) > SHARED_END || links.contains((long) j << 32 | i)) continue;
                            if (o.length() < 30) continue;
                            links.add((long) i << 32 | j);
                            target[i][end] = j;
                            double mo = Math.min(MERGE_OUT, o.length() / 3);
                            merge[i][end] = oe == 0 ? mo : o.length() - mo;
                        }
                    }
                    continue;
                }
                if (anchor != null) continue;
                // R-13: onto a route that passes by, sooner than end to end onto one that also stops here: Routes 28 and 26-27
                // both end by Route 22-23, each found the other first, and neither met the route they both lead to.
                int bj = passingRoute(e[0], e[1], i, PASSING_REACH, links);
                if (bj < 0) {
                    java.util.Set<Integer> not = new java.util.HashSet<>();
                    // no cycles: not a route that already joins this one
                    while ((bj = nearestRoute(e[0], e[1], i, JOIN_REACH, not)) >= 0 && links.contains((long) bj << 32 | i)) not.add(bj);
                }
                if (bj < 0) continue;
                links.add((long) i << 32 | bj);
                target[i][end] = bj;
            }
        }
        // A short route with both free ends near the same route joins it only once (at the nearer end).
        for (int i = 0; i < n; i++) if (target[i][0] >= 0 && target[i][0] == target[i][1] && merge[i][0] == 0 && merge[i][1] == 0) {
            Road r = host.roads.get(i), o = host.roads.get(target[i][0]);
            double[] e0 = r.at(0), e1 = r.at(r.length());
            if (distanceTo(o, e0[0], e0[1]) <= distanceTo(o, e1[0], e1[1])) target[i][1] = -1; else target[i][0] = -1;
        }
        // 2. Rebuild joined routes, each after the routes it joins, against their final geometry.
        int[] state = new int[n]; // 0 todo, 1 building, 2 done
        for (int i = 0; i < n; i++) rebuildJoined(i, specs, target, merge, state);
    }

    /** C-32: a side mouth's face stands SIDE_OFF blocks past its route's edge (its path is that long), its passage runs
     *  straight back from the road SIDE_LEAD blocks before it bends to the old one, and its site is looked for every
     *  SIDE_STEP blocks out to SIDE_REACH either way along the route. At least SIDE_KEEP blocks of the passage stay. */
    static final double SIDE_OFF = 18, SIDE_LEAD = 24, SIDE_STEP = 8, SIDE_REACH = 120, SIDE_KEEP = 80;

    /** Side mouths whose path is laid once the routes are joined: {tunnel, atA, route index}. */
    private final List<Object[]> sides = new ArrayList<>();

    /**
     * C-32, first half (right after the routes are parsed): a cave mouth on a node in the middle of a route, not its first
     * or last, is a mouth the route runs on past (Route 104 over the Meteor Falls entrance and on into Rustboro), and the
     * road ran straight over it. It no longer pins the route: the mouth opens beside the road, facing it, with a short path
     * to it (sideMouthPaths). A mouth at a route's end node (Mt. Moon from Routes 3 and 4, Union Cave) is the route's way
     * in and stays there. Only where a site fits beside the road (sideSite); otherwise the mouth stays on the road.
     */
    void sideMouths(List<Places.RouteSpec> specs) {
        for (int i = 0; i < specs.size(); i++) {
            Places.RouteSpec sp = specs.get(i);
            for (int k = 1; k < sp.nodes.size() - 1; k++) {
                if (!(sp.anchors.get(k) instanceof Tunnel t) || !t.cave) continue;
                double[] nd = sp.nodes.get(k);
                boolean atA = t.nearerA(nd[0], nd[1]);
                if (!t.surfaceEnd(atA) || t.sideEnd(atA) || endsAt(specs, t, atA)) continue;
                sp.anchors.set(k, null);
                Road nr = sp.build();
                int[] why = new int[4];
                if (sideSite(nr, t, atA, why) == null) {
                    int at = -1;
                    for (int j = 0; j < sp.nodes.size(); j++) if (sp.nodes.get(j) == nd) at = j;
                    if (at >= 0) sp.anchors.set(at, t);
                    CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} lies on {}, which runs on past it; no room beside the road, so it stays on it (C-32: sites wet or in a town {}, by another leg {}, by another road {}, passage {})",
                            t.name, atA ? "A" : "B", sp.name, why[0], why[1], why[2], why[3]);
                    continue;
                }
                Road old = host.roads.get(i);
                host.roads.set(i, nr);
                for (int c = 0; c < host.owner.length; c++) if (host.owner[c] == old) host.owner[c] = nr;
                if (atA) t.sideA = true; else t.sideB = true;
                sides.add(new Object[]{t, atA, i});
            }
        }
    }

    /** Whether a route's first or last node is pinned to this end of the cave route. */
    private static boolean endsAt(List<Places.RouteSpec> specs, Tunnel t, boolean atA) {
        for (Places.RouteSpec sp : specs) for (int k : new int[]{0, sp.nodes.size() - 1}) {
            double[] nd = sp.nodes.get(k);
            if (sp.anchors.get(k) == t && t.nearerA(nd[0], nd[1]) == atA) return true;
        }
        return false;
    }

    /**
     * C-32, second half (once the routes are joined, on their final line): each side mouth moves to its site beside the
     * road (sideSite), its passage running straight back from the road and on to where it ran before, and a short path
     * joins the road there. The mouth takes the road's height (Tunnel.besideA/B, Caves.mouthFloorAt).
     */
    void sideMouthPaths(List<Places.RouteSpec> specs) {
        for (Object[] e : sides) {
            Tunnel t = (Tunnel) e[0];
            boolean atA = (Boolean) e[1];
            Road r = host.roads.get((Integer) e[2]);
            double[] site = sideSite(r, t, atA);
            if (site == null) {   // the joins moved the road off every site: the mouth opens where it is, its path to the road
                double mx = atA ? t.ax : t.bx, mz = atA ? t.az : t.bz;
                CobbleRegions.LOG.warn("[Cobble Regions] {}: mouth {} found no room beside {} on its final line; it opens where the map has it (C-32)",
                        t.name, atA ? "A" : "B", r.name);
                double s = RoutePads.nearestArc(r, mx, mz);
                sidePath(specs, t, atA, r, s, mx, mz);
                continue;
            }
            double L = t.length(), cut = site[6];
            double was = Math.hypot((atA ? t.ax : t.bx) - site[2], (atA ? t.az : t.bz) - site[3]);
            if (cut >= 0) {
                t.trimEnd(atA, atA ? cut : L - cut);
                t.extendEnd(atA, site[4], site[5]);
                t.extendEnd(atA, site[2], site[3]);
                host.tunnelBounds.remove(t);
            }
            sidePath(specs, t, atA, r, site[0], site[2], site[3]);
            CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} opens beside {} at {} {} ({} blocks from where the map has it){}, with a {}-block path to the road (C-32)",
                    t.name, atA ? "A" : "B", r.name, (int) site[2], (int) site[3], (int) was, cut >= 0 ? ", facing the road" : " (the freed route runs clear of it)",
                    (int) Math.hypot(site[2] - r.at(site[0])[0], site[3] - r.at(site[0])[1]));
        }
        sides.clear();
    }

    /** The short path from a side mouth at (mx, mz) to its route at arc length s. */
    private void sidePath(List<Places.RouteSpec> specs, Tunnel t, boolean atA, Road r, double s, double mx, double mz) {
        double[] q = r.at(s);
        List<double[]> nodes = new ArrayList<>(List.of(new double[]{mx, mz}, new double[]{q[0], q[1]}));
        List<Object> anchors = new ArrayList<>(java.util.Arrays.asList(t, new Junction(r, s)));
        Places.RouteSpec sp = host.new RouteSpec(t.name + " path", Places.MIN_ROAD_WIDTH / 2 + 1, null, nodes, anchors);
        host.roads.add(sp.build());
        specs.add(sp);
        if (atA) t.besideA = r; else t.besideB = r;
    }

    /**
     * The site of a side mouth beside road r (C-32): {s, side, x, z, lead x, lead z, cut}, or null. The passage decides the
     * side: its first point (from the old mouth) at least SIDE_OFF + SIDE_LEAD past the road's edge (`cut` blocks in) is
     * where it goes in, and on that side the mouth stands SIDE_OFF past the road's edge (RoutePads.besideRoad, the roadside
     * site the Centers and Day Cares use), nearest the old mouth first: on dry land off towns, clear of other roads and of
     * its own road's other legs, its passage running SIDE_LEAD straight back from the road to a lead point and on to that
     * point, never back towards the road. A mouth the freed route no longer runs over (it was the corner the route was
     * pinned to) stays where it is ({s, side, x, z, NaN, NaN, -1}): it only needs its path.
     */
    double[] sideSite(Road r, Tunnel t, boolean atA) { return sideSite(r, t, atA, null); }

    /** sideSite, counting in `why` (may be null) the sites each test turned down: wet or town, road leg, other road, passage. */
    double[] sideSite(Road r, Tunnel t, boolean atA, int[] why) {
        if (why == null) why = new int[4];
        double L = t.length();
        double mx = atA ? t.ax : t.bx, mz = atA ? t.az : t.bz;
        double s0 = RoutePads.nearestArc(r, mx, mz);
        double[] q0 = r.at(s0);
        double hw0 = r.halfWidthAt(s0), d0 = Math.hypot(mx - q0[0], mz - q0[1]);
        int side0 = (mx - q0[0]) * -q0[3] + (mz - q0[1]) * q0[2] >= 0 ? 1 : -1;
        double[] out = Places.mouthDir(t, atA);
        boolean faces = ((q0[0] - mx) * out[2] + (q0[1] - mz) * out[3]) / Math.max(1e-6, d0) > 0.3;
        if (d0 >= hw0 + SIDE_OFF - 4 && (d0 <= SPUR_REACH && faces || d0 > SPUR_REACH)) {
            if (d0 > SPUR_REACH) { why[3]++; return null; }
            return new double[]{s0, side0, mx, mz, Double.NaN, Double.NaN, -1};
        }
        // a passage into a cavern may be short: it keeps only a little of itself
        boolean toCavern = (atA ? t.endB : t.endA) != null;
        double need = hw0 + SIDE_OFF + SIDE_LEAD, cut = -1;
        int side = 0;
        for (double d = 0; d <= L - (toCavern ? 16 : SIDE_KEEP); d += 4) {
            double[] pt = t.pointAt(atA ? d : L - d), pq = r.at(RoutePads.nearestArc(r, pt[0], pt[1]));
            if (Math.hypot(pt[0] - pq[0], pt[1] - pq[1]) >= need) {
                cut = d;
                side = (pt[0] - pq[0]) * -pq[3] + (pt[1] - pq[1]) * pq[2] >= 0 ? 1 : -1;
                break;
            }
        }
        if (cut < 0) { why[3]++; return null; }
        double[] pc = t.pointAt(atA ? cut : L - cut);
        for (double s : RoutePads.around(s0, SIDE_REACH, SIDE_STEP, r.length())) {
            double[] q = r.at(s), m = RoutePads.besideRoad(r, s, side, SIDE_OFF);
            double ux = -q[3] * side, uz = q[2] * side, hw = r.halfWidthAt(s);
            double[] lead = {m[0] + ux * SIDE_LEAD, m[1] + uz * SIDE_LEAD};
            if (!dryLand(m) || !dryLand(lead)) { why[0]++; continue; }
            if (distanceTo(r, m[0], m[1]) < hw + SIDE_OFF - 3 || distanceTo(r, lead[0], lead[1]) < hw + SIDE_OFF + SIDE_LEAD - 3) { why[1]++; continue; }
            boolean clear = true;
            // (not the route itself: while its mouths are freed, host.roads still holds its earlier build)
            for (Road o : host.roads) if (o != r && !o.name.equals(r.name) && (distanceTo(o, m[0], m[1]) < o.halfWidth + 12 || distanceTo(o, lead[0], lead[1]) < o.halfWidth + 12)) { clear = false; break; }
            if (!clear) { why[2]++; continue; }
            if (Math.hypot(pc[0] - lead[0], pc[1] - lead[1]) > SIDE_REACH * 1.5) { why[3]++; continue; }
            for (int k = 1; k < 8 && clear; k++) {
                double f = k / 8.0, x = lead[0] + (pc[0] - lead[0]) * f, z = lead[1] + (pc[1] - lead[1]) * f;
                if (distanceTo(r, x, z) < hw + SIDE_OFF + 4) clear = false;
            }
            if (!clear) { why[3]++; continue; }
            return new double[]{s, side, m[0], m[1], lead[0], lead[1], cut};
        }
        return null;
    }

    /**
     * C-14: the converter lays a cavern's entrance passage to surface beside the route it serves ("toward"), not on it,
     * and a road only meets a mouth whose tile it crosses, so Mt. Silver's entrance (and Dark Cave's, Mt. Mortar's...)
     * opened onto bare hillside next to its route. Each such surface mouth with no road gets a short side road from the
     * mouth to the nearest point of that route; joinRoutes then joins its free end onto the route. Appended after the
     * map's routes, so their indices (and saved Center picks) stay put.
     */
    void caveSpurs(List<Places.RouteSpec> specs) {
        for (Tunnel t : host.tunnels) {
            if (!t.cave) continue;
            if (t.toward == null) { townSpurs(t, specs); continue; }
            Road to = null;
            for (Road r : host.roads) if (r.name.equals(t.toward)) to = r;
            if (to == null) continue;   // a town, an island, a sea route: nothing to join
            for (boolean atA : new boolean[]{true, false}) {
                if (!t.surfaceEnd(atA) || t.sideEnd(atA)) continue;
                if (host.caveWork.roadAtEnd(t, atA)) continue;
                double mx = atA ? t.ax : t.bx, mz = atA ? t.az : t.bz;
                double bd = Double.MAX_VALUE; double[] near = null;
                for (int k = 0; k < to.px.length - 1; k++) {
                    double[] q = project(to.px[k], to.pz[k], to.px[k + 1], to.pz[k + 1], mx, mz);
                    if (q[0] < bd) { bd = q[0]; near = new double[]{to.px[k] + (to.px[k + 1] - to.px[k]) * q[1], to.pz[k] + (to.pz[k + 1] - to.pz[k]) * q[1]}; }
                }
                if (atA) t.besideA = to; else t.besideB = to;
                if (near == null || bd > SPUR_REACH) {
                    CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} is {} blocks from {}; no side road", t.name, atA ? "A" : "B", (int) bd, to.name);
                    continue;
                }
                List<double[]> nodes = new ArrayList<>(List.of(new double[]{mx, mz}, near));
                List<Object> anchors = new ArrayList<>(java.util.Arrays.asList(t, null));
                Places.RouteSpec sp = host.new RouteSpec(t.name + " path", Places.MIN_ROAD_WIDTH / 2 + 1, null, nodes, anchors);
                host.roads.add(sp.build());
                specs.add(sp);
                CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} gets a {}-block side road to {} (C-14)", t.name, atA ? "A" : "B", (int) bd, to.name);
            }
        }
    }

    /**
     * R-14: a surface mouth right beside a town, with no road to it, gets a short road to the town's edge, where the town's
     * streets join it. Where the games put a cave on the route between two towns the map has only the cave's tiles there:
     * Oreburgh Gate fills all of Route 203, so both its mouths stood alone between Jubilife and Oreburgh.
     */
    private void townSpurs(Tunnel t, List<Places.RouteSpec> specs) {
        for (boolean atA : new boolean[]{true, false}) {
            if (t.lone) padSpur(t, atA, specs);
            if (!t.surfaceEnd(atA) || t.lone || t.sideEnd(atA) || host.caveWork.roadAtEnd(t, atA)) continue;
            double mx = atA ? t.ax : t.bx, mz = atA ? t.az : t.bz;
            int[] rc = {host.row(mz), host.col(mx)};
            Town tn = adjacentTown(rc);
            if (tn == null || tn.onWater) continue;
            double[] e = edgePoint(rc, tn);
            List<double[]> nodes = new ArrayList<>(List.of(new double[]{mx, mz}, e));
            List<Object> anchors = new ArrayList<>(java.util.Arrays.asList(t, tn));
            Places.RouteSpec sp = host.new RouteSpec(t.name + " path", Places.MIN_ROAD_WIDTH / 2 + 1, null, nodes, anchors);
            host.roads.add(sp.build());
            specs.add(sp);
            CobbleRegions.LOG.info("[Cobble Regions] {}: mouth {} gets a {}-block road to {} (R-14)", t.name, atA ? "A" : "B", (int) Math.hypot(e[0] - mx, e[1] - mz), tn.name);
        }
    }

    /**
     * C-27: a path from a mouth at the rim of a summit site's pad (mouthsToLandPads) on towards the site. Where the mouth
     * then moves down its slope (Caves.slideMouth) the path runs on to it: Spear Pillar's way up came out 45 blocks short
     * of the site with nothing between.
     */
    private void padSpur(Tunnel t, boolean atA, List<Places.RouteSpec> specs) {
        if (!t.surfaceEnd(atA) || t.sideEnd(atA) || host.caveWork.roadAtEnd(t, atA)) return;
        double mx = atA ? t.ax : t.bx, mz = atA ? t.az : t.bz;
        for (LandPad lp : host.landPads) for (double[] c : lp.circles) {
            double d = Math.hypot(mx - c[0], mz - c[1]);
            if (c[2] < PLATEAU_PAD || d > c[2] + 4 || d < c[2] - 8) continue;
            double in = c[2] - 18;
            List<double[]> nodes = new ArrayList<>(List.of(new double[]{mx, mz}, new double[]{c[0] + (mx - c[0]) / d * in, c[1] + (mz - c[1]) / d * in}));
            Places.RouteSpec sp = host.new RouteSpec(t.name + " path", Places.MIN_ROAD_WIDTH / 2 + 1, null, nodes, new ArrayList<>(List.of(t, lp)));
            host.roads.add(sp.build());
            specs.add(sp);
            return;
        }
    }

    /** How far straight out of a mouth its road runs before it turns (mouthLeads). */
    static final double MOUTH_LEAD = 40;

    /**
     * C-23: a road meets a cave mouth from in front. The map joins a route to the mouth's tile from whichever side it comes,
     * so a route that came over the hill the mouth is in ended on top of the mouth (Route 28 at Mt. Silver). The road gets a
     * point MOUTH_LEAD blocks straight out from the mouth and, if it comes from behind, one out to that side of it first.
     */
    void mouthLeads(List<Places.RouteSpec> specs) {
        for (int i = 0; i < specs.size(); i++) {
            Places.RouteSpec sp = specs.get(i);
            boolean changed = false;
            for (boolean first : new boolean[]{true, false}) {
                int n = sp.nodes.size(), k = first ? 0 : n - 1;
                if (n < 2 || !(sp.anchors.get(k) instanceof Tunnel t) || !t.cave) continue;
                double[] m0 = sp.nodes.get(k);
                boolean atA = t.nearerA(m0[0], m0[1]);
                if (!t.surfaceEnd(atA)) continue;
                double[] m = Places.mouthDir(t, atA), lead = {m[0] + m[2] * MOUTH_LEAD, m[1] + m[3] * MOUTH_LEAD};
                if (!dryLand(lead)) continue;
                // tile centres right by the mouth give way to the lead
                while (sp.nodes.size() > 2) {
                    int j = first ? 1 : sp.nodes.size() - 2;
                    double[] nd = sp.nodes.get(j);
                    if (sp.anchors.get(j) != null || Math.hypot(nd[0] - m[0], nd[1] - m[1]) > MOUTH_LEAD * 1.4) break;
                    sp.nodes.remove(j); sp.anchors.remove(j);
                }
                double[] next = sp.nodes.get(first ? 1 : sp.nodes.size() - 2);
                double nx = next[0] - m[0], nz = next[1] - m[1], nl = Math.max(1e-6, Math.hypot(nx, nz)), ahead = (nx * m[2] + nz * m[3]) / nl;
                if (ahead > 0.9 || nl < MOUTH_LEAD * 1.2 && ahead > 0.4) continue;
                List<double[]> add = new ArrayList<>(List.of(lead));
                if (ahead < -0.2) {
                    double side = nx * -m[3] + nz * m[2] >= 0 ? 1 : -1, out = MOUTH_LEAD * 1.5;
                    double[] round = {m[0] + m[2] * 10 - m[3] * side * out, m[1] + m[3] * 10 + m[2] * side * out};
                    if (dryLand(round)) add.add(round);
                }
                for (double[] q : add) {
                    int at = first ? 1 + add.indexOf(q) : sp.nodes.size() - 1 - add.indexOf(q);
                    sp.nodes.add(at, q); sp.anchors.add(at, "mouth");
                }
                changed = true;
            }
            if (changed) {
                Road old = host.roads.get(i), nr = sp.build();
                host.roads.set(i, nr);
                for (int k = 0; k < host.owner.length; k++) if (host.owner[k] == old) host.owner[k] = nr;
            }
        }
    }

    /** Well inside the land, out of the map's lakes and off town tiles. */
    private boolean dryLand(double[] q) {
        int c = host.col(q[0]), r = host.row(q[1]);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols || host.owner[r * host.lm.cols + c] instanceof Town) return false;
        return host.lm.sdfBlocks(host.lm.gu(q[0]), host.lm.gv(q[1])) > 24 && host.waterWork.lakeInside(q[0], q[1]) < -LAKE_BANK;
    }

    /** How far a cave mouth may lie from the route it serves and still get a side road to it (caveSpurs). */
    static final double SPUR_REACH = 200;

    static final double SHARED_END = 40, MERGE_OUT = 70, PAD_REACH = 240;

    /** A road end this close to a Surf route's end is where that route lands (see snapToLandPads). */
    static final double SURF_END_REACH = 60;

    /**
     * A route whose free end comes within PAD_REACH of a landmark's levelled pad (e.g. Indigo Plateau's plaza) runs on
     * to the pad's edge and ends there, its grade pinned to the pad's height.
     */
    /**
     * places.json "forks": the nearest road end within FORK_REACH of the split runs on to it, then one branch road to
     * each "to" point (a building's door), so a route ends in a Y in front of the buildings, with a signpost at the split.
     */
    void buildForks(JsonObject places) {
        final double FORK_REACH = 320;
        for (JsonElement e : arr(places, "forks")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "fork" + host.forks.size());
            JsonArray at = o.getAsJsonArray("at");
            if (at == null || at.size() < 2) continue;
            double fx = host.lm.originX + at.get(0).getAsDouble(), fz = host.lm.originZ + at.get(1).getAsDouble();
            double[] from = null; double bd = FORK_REACH;
            for (Road r : host.roads) for (double s : new double[]{0, r.length()}) {
                double[] q = r.at(s);
                double d = Math.hypot(q[0] - fx, q[1] - fz);
                if (d < bd) { bd = d; from = new double[]{q[0], q[1]}; }
            }
            double ux, uz;
            if (from != null && bd > 1) { ux = (fx - from[0]) / bd; uz = (fz - from[1]) / bd; }
            else { from = null; ux = 0; uz = 1; }
            double hw = Math.max(2, num(o, "width", 7) / 2);
            List<String> labels = new ArrayList<>();
            List<double[]> dirs = new ArrayList<>();
            for (JsonElement be : arr(o, "branches")) {
                JsonObject b = be.getAsJsonObject();
                JsonArray to = b.getAsJsonArray("to");
                if (to == null || to.size() < 2) continue;
                double tx = host.lm.originX + to.get(0).getAsDouble(), tz = host.lm.originZ + to.get(1).getAsDouble();
                String label = str(b, "label", name);
                List<double[]> nodes = new ArrayList<>();
                List<Object> anchors = new ArrayList<>();
                if (from != null) { nodes.add(from); anchors.add(null); }
                nodes.add(new double[]{fx, fz}); anchors.add(null);
                nodes.add(new double[]{tx, tz}); anchors.add(null);
                Road road = host.new RouteSpec(label, hw, str(o, "surface", null), nodes, anchors).build();
                host.roads.add(road);
                double dl = Math.max(1e-6, Math.hypot(tx - fx, tz - fz));
                labels.add(label);
                dirs.add(new double[]{(tx - fx) / dl, (tz - fz) / dl});
            }
            if (!labels.isEmpty()) host.forks.add(new Fork(name, fx, fz, ux, uz, labels, dirs));
            CobbleRegions.LOG.info("[Cobble Regions] {}: fork at {}, {} with branches {}{}", name, (int) fx, (int) fz, labels,
                    from == null ? " (no road end nearby)" : String.format(" (road end %d blocks away)", (int) bd));
        }
    }

    void snapToLandPads(List<Places.RouteSpec> specs) {
        if (host.landPads.isEmpty()) return;
        for (int i = 0; i < specs.size(); i++) {
            Places.RouteSpec sp = specs.get(i);
            boolean changed = false;
            for (int end = 0; end < 2; end++) {
                int ei = end == 0 ? 0 : sp.nodes.size() - 1;
                if (sp.anchors.get(ei) != null) continue;
                double[] e = sp.nodes.get(ei);
                // An end where a Surf route lands (S-01) keeps to that shore: it never doubles back to a pad behind it (a
                // roadside landmark passed on the way), which would fold the road's curve up and leave the landing bare.
                double[] back = null;
                for (SeaRoute sr : host.seaRoutes) for (int k : new int[]{0, sr.x().length - 1})
                    if (Math.hypot(sr.x()[k] - e[0], sr.z()[k] - e[1]) <= SURF_END_REACH) back = e;
                if (back != null) // the way the route arrives here: from the first node 60+ blocks back (past switchback zigzags)
                    for (int k = 1; k < sp.nodes.size() && Math.hypot(back[0] - e[0], back[1] - e[1]) < 60; k++)
                        back = sp.nodes.get(end == 0 ? k : sp.nodes.size() - 1 - k);
                LandPad best = null; double[] bc = null; double bd = PAD_REACH;
                for (LandPad lp : host.landPads) for (double[] c : lp.circles) {
                    double d = Math.hypot(e[0] - c[0], e[1] - c[1]) - c[2];
                    if (back != null && d > 0 && (e[0] - back[0]) * (c[0] - e[0]) + (e[1] - back[1]) * (c[1] - e[1]) < 0) continue;
                    if (d < bd) { bd = d; best = lp; bc = c; }
                }
                if (best == null) continue;
                // C-08: an end on another route is a junction (joinRoutes joins it there), unless the pad is nearer. Route 28
                // and Route 26-27 both end where Route 22-23 passes; both were pulled 140 blocks on to the Tohjo Falls shrine's
                // pad instead, side by side through one ridge, and each bored its own tunnel.
                int on = nearestRoute(e[0], e[1], i, Math.min(SHARED_END, bd));
                if (on >= 0) {
                    CobbleRegions.LOG.info("[Cobble Regions] {}: end at {} {} joins {} rather than running {} blocks on to the {} pad (C-08)",
                            sp.name, (int) e[0], (int) e[1], host.roads.get(on).name, (int) bd, best.group);
                    continue;
                }
                double dx = e[0] - bc[0], dz = e[1] - bc[1], dl = Math.max(1e-6, Math.hypot(dx, dz));
                // The route ends at the pad's rim, not inside it, so a landmark that fits its pad never stands on the road.
                double[] at = {bc[0] + dx / dl * Math.max(4, bc[2]), bc[1] + dz / dl * Math.max(4, bc[2])};
                // Drop end nodes now inside the pad (or right at its edge), then end on the pad edge.
                while (sp.nodes.size() > 2) {
                    int k = end == 0 ? 0 : sp.nodes.size() - 1;
                    double[] nd = sp.nodes.get(k);
                    if (sp.anchors.get(k) != null || Math.hypot(nd[0] - bc[0], nd[1] - bc[1]) > bc[2] + 30) break;
                    sp.nodes.remove(k); sp.anchors.remove(k);
                }
                if (end == 0) { sp.nodes.add(0, at); sp.anchors.add(0, best); }
                else { sp.nodes.add(at); sp.anchors.add(best); }
                changed = true;
                CobbleRegions.LOG.debug("[Cobble Regions] {} runs on to the {} pad", sp.name, best.group);
            }
            if (changed) {
                Road old = host.roads.get(i), nr = sp.build();
                host.roads.set(i, nr);
                for (int k = 0; k < host.owner.length; k++) if (host.owner[k] == old) host.owner[k] = nr;
            }
        }
    }

    static double distanceTo(Road r, double x, double z) {
        double best = Double.MAX_VALUE;
        if (!r.near(x, z, x, z, 400)) return best;
        for (int k = 0; k < r.px.length - 1; k++) best = Math.min(best, project(r.px[k], r.pz[k], r.px[k + 1], r.pz[k + 1], x, z)[0]);
        return best;
    }

    /** Ends this route's `end` on `best` at arc length ms, coming in at a shallow angle (a Y), MERGE_OUT from best's end. */
    void mergeInto(Places.RouteSpec sp, int end, Road best, double ms) {
        boolean atStart = ms < best.length() / 2;
        double[] q = best.at(ms);
        double ax = atStart ? q[2] : -q[2], az = atStart ? q[3] : -q[3]; // along best, away from its near end
        List<double[]> nodes = new ArrayList<>(sp.nodes);
        List<Object> anc = new ArrayList<>(sp.anchors);
        // Drop this route's nodes that lie closer to best's end than the merge point, or alongside best.
        double[] te = best.at(atStart ? 0 : best.length());
        double reach = Math.hypot(q[0] - te[0], q[1] - te[1]) + 25, lim = sp.halfWidth + best.halfWidth + 12;
        while (nodes.size() > 2) {
            int k = end == 0 ? 0 : nodes.size() - 1;
            int nk = end == 0 ? 1 : nodes.size() - 2;
            double[] nd = nodes.get(nk);
            boolean near = Math.hypot(nd[0] - te[0], nd[1] - te[1]) <= reach || distanceTo(best, nd[0], nd[1]) <= lim;
            if (!near || (anc.get(nk) != null && !(anc.get(nk) instanceof Town))) break;
            nodes.remove(k); anc.remove(k);
        }
        double[] prev = nodes.get(end == 0 ? Math.min(1, nodes.size() - 1) : Math.max(0, nodes.size() - 2));
        double side = Math.signum((prev[0] - q[0]) * -az + (prev[1] - q[1]) * ax);
        if (side == 0) side = 1;
        double[] lead = {q[0] + ax * 35 - az * side * 14, q[1] + az * 35 + ax * side * 14};
        Junction jn = new Junction(best, ms);
        int ei = end == 0 ? 0 : nodes.size() - 1;
        nodes.set(ei, new double[]{q[0], q[1]}); anc.set(ei, jn);
        nodes.add(end == 0 ? 1 : nodes.size() - 1, lead); anc.add(end == 0 ? 1 : anc.size() - 1, jn);
        sp.nodes.clear(); sp.nodes.addAll(nodes);
        sp.anchors.clear(); sp.anchors.addAll(anc);
        CobbleRegions.LOG.debug("[Cobble Regions] {} branches off {} in a Y", sp.name, best.name);
    }

    /** How far inside a lake's water a point lies (blocks, + inside), over all lakes; very negative if none is near. */
    /** Blocks a landmark keeps between its footprint and a lake's shore when it is moved out of the lake. */
    static final double LANDMARK_SHORE_GAP = 8;

    /**
     * Where a land landmark at (x, z) stands if its spot (with `reach` blocks round it) falls in a lake: the nearest
     * point, searched in rings, with its footprint plus LANDMARK_SHORE_GAP clear of every lake's water; null when it
     * already is (or is no land landmark). The atlas scales lakes up to the games' proportions, so a lakeside landmark
     * (Hotel Grand Lake's garden by Lake Valor) can land in the water: as a pad it stood as a square island and Route
     * 213 bridged out to it. Lake guardians, sea, seabed and buried structures stay put, and so does anything in a
     * crater lake (which holds its structure by design).
     */
    double[] landmarkShore(String name, List<String> structures, String anchor, double x, double z, double reach) {
        if (host.lakes.isEmpty() || anchor != null && List.of("sea", "seabed", "underwater", "buried").contains(anchor)) return null;
        for (String id : structures) if (id.toLowerCase(java.util.Locale.ROOT).startsWith("legendarymonuments:lake_")) return null;
        double need = reach + LANDMARK_SHORE_GAP;
        if (host.waterWork.landLakeInside(x, z) < -need) return null;
        for (Lake lk : host.lakes) if (lk.crater && (lk.radius > 0 ? roundInside(lk, x, z) : host.waterWork.signedInside(lk.member, x, z)) > -need) return null;
        for (double rr = 8; rr <= 480; rr += 8)
            for (int a = 0; a < 48; a++) {
                double ang = a * Math.PI / 24, qx = x + Math.cos(ang) * rr, qz = z + Math.sin(ang) * rr;
                if (host.waterWork.landLakeInside(qx, qz) < -need && clearOfLandmarks(qx, qz, reach)) {
                    CobbleRegions.LOG.info("[Cobble Regions] {}: landmark {} stood in a lake; moved {} blocks to its shore ({}, {})",
                            host.lm.name, name, (int) rr, (int) qx, (int) qz);
                    return new double[]{qx, qz};
                }
            }
        CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} stands in a lake and no shore was found within 480 blocks", host.lm.name, name);
        return null;
    }

    /** Whether a footprint of `reach` blocks at (x, z) keeps LANDMARK_SHORE_GAP from every landmark placed so far. */
    boolean clearOfLandmarks(double x, double z, double reach) {
        for (Landmark o : host.landmarks) {
            double or = 16;
            if (o.pad() != null) for (double[] c : o.pad().circles) or = Math.max(or, Math.hypot(c[0] - o.x(), c[1] - o.z()) + c[2]);
            if (Math.hypot(x - o.x(), z - o.z()) < reach + or + LANDMARK_SHORE_GAP) return false;
        }
        return true;
    }

    /**
     * A route keeps out of lakes: a free end inside a lake is trimmed back to the shore (the route ends at the
     * lakeside), and free nodes in or right at a lake are pushed out to just past its bank, so the road skirts it.
     */
    void avoidLakes(String name, List<double[]> nodes, List<Object> anchors, double hw) { avoidLakes(name, nodes, anchors, hw, true); }

    /** As above; with trimEnds false a free end is kept where it is (it may be joined to another route by now). */
    void avoidLakes(String name, List<double[]> nodes, List<Object> anchors, double hw, boolean trimEnds) {
        if (host.lakes.isEmpty()) return;
        double clear = LAKE_BANK * 0.5 + hw + 2;
        for (int end = 0; end < 2 && trimEnds; end++) {
            while (nodes.size() > 2) {
                int k = end == 0 ? 0 : nodes.size() - 1;
                if (anchors.get(k) != null) break;
                double[] nd = nodes.get(k);
                if (host.waterWork.lakeInside(nd[0], nd[1]) < -clear) break;
                nodes.remove(k); anchors.remove(k);
                CobbleRegions.LOG.debug("[Cobble Regions] {}: trimmed a route end inside a lake", name);
            }
        }
        for (int k = 0; k < nodes.size(); k++) {
            if (anchors.get(k) != null || !trimEnds && (k == 0 || k == nodes.size() - 1)) continue;
            double[] nd = nodes.get(k);
            if (host.waterWork.lakeInside(nd[0], nd[1]) < -clear) continue;
            double[] best = null;
            for (double rr = 8; rr <= 240 && best == null; rr += 8)
                for (int a = 0; a < 24 && best == null; a++) {
                    double ang = a * Math.PI / 12, x = nd[0] + Math.cos(ang) * rr, z = nd[1] + Math.sin(ang) * rr;
                    if (host.waterWork.lakeInside(x, z) < -clear) best = new double[]{x, z};
                }
            if (best != null) nodes.set(k, best);
        }
        // The curve between two nodes on either side of a lake can still cut across it: add pushed-out nodes there.
        for (int pass = 0; pass < 3; pass++) {
            boolean added = false;
            for (int k = 0; k < nodes.size() - 1; k++) {
                double[] a = nodes.get(k), b = nodes.get(k + 1);
                double mx = (a[0] + b[0]) / 2, mz = (a[1] + b[1]) / 2;
                if (host.waterWork.lakeInside(mx, mz) < -clear) continue;
                double dx = b[0] - a[0], dz = b[1] - a[1], dl = Math.max(1e-6, Math.hypot(dx, dz));
                double[] best = null;
                for (double off = 16; off <= 320 && best == null; off += 16)
                    for (int sgn = -1; sgn <= 1 && best == null; sgn += 2) {
                        double x = mx - dz / dl * off * sgn, z = mz + dx / dl * off * sgn;
                        if (host.waterWork.lakeInside(x, z) < -clear) best = new double[]{x, z};
                    }
                if (best == null) continue;
                nodes.add(k + 1, best); anchors.add(k + 1, null);
                added = true; k++;
            }
            if (!added) break;
        }
    }

    int nearestRoute(double x, double z, int except, double reach) { return nearestRoute(x, z, except, reach, java.util.Set.of()); }

    /** The nearest route that runs past (x, z) rather than ending by it (its nearest point is PASSING or more from both its
     *  ends), or -1; not one that `links` says already joins route `except`. */
    int passingRoute(double x, double z, int except, double reach, java.util.Set<Long> links) {
        int bj = -1; double bd = reach;
        for (int j = 0; j < host.roads.size(); j++) {
            Road o = host.roads.get(j);
            if (j == except || links.contains((long) j << 32 | except) || !o.near(x, z, x, z, reach)) continue;
            double d = Double.MAX_VALUE, s = 0;
            for (int k = 0; k < o.px.length - 1; k++) {
                double[] q = project(o.px[k], o.pz[k], o.px[k + 1], o.pz[k + 1], x, z);
                if (q[0] < d) { d = q[0]; s = o.ps[k] + (o.ps[k + 1] - o.ps[k]) * q[1]; }
            }
            if (d < bd && s >= PASSING && s <= o.length() - PASSING) { bd = d; bj = j; }
        }
        return bj;
    }

    /** See passingRoute. */
    static final double PASSING = 100, PASSING_REACH = 80;

    int nearestRoute(double x, double z, int except, double reach, java.util.Set<Integer> not) {
        int bj = -1; double bd = reach;
        for (int j = 0; j < host.roads.size(); j++) {
            Road o = host.roads.get(j);
            if (j == except || not.contains(j) || !o.near(x, z, x, z, reach)) continue;
            for (int k = 0; k < o.px.length - 1; k++) {
                double[] q = project(o.px[k], o.pz[k], o.px[k + 1], o.pz[k + 1], x, z);
                if (q[0] < bd) { bd = q[0]; bj = j; }
            }
        }
        return bj;
    }

    void rebuildJoined(int i, List<Places.RouteSpec> specs, int[][] target, double[][] merge, int[] state) {
        if (state[i] != 0) return;
        state[i] = 1;
        for (int t : target[i]) if (t >= 0) rebuildJoined(t, specs, target, merge, state);
        Road r = host.roads.get(i);
        Places.RouteSpec sp = specs.get(i);
        boolean changed = false;
        for (int end = 0; end < 2; end++) {
            int bj = target[i][end];
            if (bj < 0 || state[bj] == 1) continue;
            Road best = host.roads.get(bj);
            double[] e = r.at(end == 0 ? 0 : r.length());
            if (merge[i][end] > 0) { mergeInto(sp, end, best, merge[i][end]); changed = true; continue; }
            // A route running along the other one near its end: drop those nodes, so the two never double up.
            {
                List<double[]> nodes = sp.nodes;
                double lim = sp.halfWidth + best.halfWidth + 12;
                while (nodes.size() > 2) {
                    int k = end == 0 ? 1 : nodes.size() - 2;
                    if (sp.anchors.get(k) != null) break;
                    double[] nd = nodes.get(k);
                    if (distanceTo(best, nd[0], nd[1]) > lim) break;
                    nodes.remove(end == 0 ? 0 : nodes.size() - 1); sp.anchors.remove(end == 0 ? 0 : sp.anchors.size() - 1);
                }
                double[] en = nodes.get(end == 0 ? 0 : nodes.size() - 1);
                e = new double[]{en[0], en[1]};
            }
            double bd = Double.MAX_VALUE, bs = 0;
            for (int k = 0; k < best.px.length - 1; k++) {
                double[] q = project(best.px[k], best.pz[k], best.px[k + 1], best.pz[k + 1], e[0], e[1]);
                if (q[0] < bd) { bd = q[0]; bs = best.ps[k] + (best.ps[k + 1] - best.ps[k]) * q[1]; }
            }
            List<double[]> nodes = new ArrayList<>(sp.nodes);
            List<Object> anc = new ArrayList<>(sp.anchors);
            double[] a0 = best.at(0), a1 = best.at(best.length());
            double d0 = Math.hypot(e[0] - a0[0], e[1] - a0[1]), d1 = Math.hypot(e[0] - a1[0], e[1] - a1[1]);
            boolean freeStart = best.nodeAnchor[0] == null || best.nodeAnchor[0] instanceof Junction;
            boolean freeEnd = best.nodeAnchor[best.nodeAnchor.length - 1] == null || best.nodeAnchor[best.nodeAnchor.length - 1] instanceof Junction;
            double atS; double[] lead = null;
            if (Math.min(d0, d1) <= PIECE_REACH && (d0 <= d1 ? freeStart : freeEnd)) {
                // Continuation: start where the other ends, leaving along its heading.
                atS = d0 <= d1 ? 0 : best.length();
                double[] q = best.at(atS);
                double sign = d0 <= d1 ? -1 : 1; // outward along the other route
                double[] nxt = nodes.get(end == 0 ? 1 : nodes.size() - 2);
                double dx = nxt[0] - q[0], dz = nxt[1] - q[1], dl = Math.max(1e-6, Math.hypot(dx, dz));
                if ((dx * q[2] + dz * q[3]) * sign / dl < 0.2 && best.length() > 30) {
                    // It would double back along the other route: branch off it in a Y instead.
                    double mo = Math.min(MERGE_OUT, best.length() / 3);
                    mergeInto(sp, end, best, d0 <= d1 ? mo : best.length() - mo);
                    changed = true;
                    continue;
                }
                // A lead node along the other's heading makes the join tangent; when this route turns away sharply
                // right at the join (over 60 degrees) it would make an S-kink instead, so it simply starts there.
                if ((dx * q[2] + dz * q[3]) * sign / dl >= 0.5) lead = new double[]{q[0] + q[2] * sign * JOIN_LEAD, q[1] + q[3] * sign * JOIN_LEAD};
            } else atS = bs;
            double[] q = best.at(atS);
            double[] at = {q[0], q[1]};
            // Drop raw nodes that now lie right by the join.
            while (nodes.size() > 2) {
                int k = end == 0 ? 1 : nodes.size() - 2;
                double[] nd = nodes.get(k);
                if (anc.get(k) != null || Math.hypot(nd[0] - at[0], nd[1] - at[1]) > JOIN_LEAD * 1.5) break;
                nodes.remove(k); anc.remove(k);
            }
            Junction jn = new Junction(best, atS);
            int ei = end == 0 ? 0 : nodes.size() - 1;
            nodes.set(ei, at); anc.set(ei, jn);
            if (lead != null) {
                int li = end == 0 ? 1 : nodes.size() - 1;
                nodes.add(li, lead); anc.add(li, jn);
            }
            sp.nodes.clear(); sp.nodes.addAll(nodes);
            sp.anchors.clear(); sp.anchors.addAll(anc);
            changed = true;
            CobbleRegions.LOG.debug("[Cobble Regions] {} joins {} ({})", sp.name, best.name, lead != null ? "continues it" : "branch");
        }
        if (changed) {
            Road nr = sp.build();
            host.roads.set(i, nr);
            for (int k = 0; k < host.owner.length; k++) if (host.owner[k] == r) host.owner[k] = nr;
        }
        state[i] = 2;
    }
}
