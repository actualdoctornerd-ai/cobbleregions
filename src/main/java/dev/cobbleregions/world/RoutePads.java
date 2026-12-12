package dev.cobbleregions.world;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.CobbleRegionsConfig;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static dev.cobbleregions.world.CobbleRegionsState.*;

/** Part of {@link CobbleRegionsState}: see the class comment there. */
public final class RoutePads {
    private final CobbleRegionsState host;

    RoutePads(CobbleRegionsState host) { this.host = host; }

    /** Relief (blocks of cut or fill between the road's grade and the natural ground under the pad) that counts as flat. */
    public static final double PAD_FLAT = 3;

    /** A route gets no Center when its flattest site needs more relief than this: a Center never reshapes the land much. */
    public static final double PAD_RELIEF_MAX = 4;

    /** The saved picks' file; renamed whenever the scoring changes, so a world scores its sites again (R-10: v2 measures
     *  from the road's grade, v3 keeps pads clear of their road's other switchback legs). */
    static final String PICKS = "route-pads-v3.json";

    /**
     * A levelled pad (for a Pokemon Center) near the middle of each land route of 400+ blocks (or one the map asks for a
     * Center on: Places.centerRoutes), on dry land beside it.
     * Called once the terrain is known: the sites within 150 blocks of the middle (every 25 blocks, both sides) are scored
     * by how far the natural ground under the pad lies from the road's grade ({@link Places#padRelief}), and the flattest
     * is taken (the first one, from the middle outwards, within PAD_FLAT). A route whose flattest site needs more than
     * PAD_RELIEF_MAX gets no Center, so a Center never stands on a big mound or bends its route.
     */
    public synchronized void planRoutePads() {
        if (host.routePadsPlanned) return;
        host.routePadsPlanned = true;
        long t0 = System.nanoTime();
        int n = 0, steep = 0, fresh = 0;
        double worst = 0;
        // The picks are saved with the world (route-pads.json) the first time, so a restart reuses them instead of scoring
        // the sites again. A saved pick is used only while its route keeps the same length (the map unchanged).
        Map<String, double[]> saved = loadRoutePads();
        // every route's sites are scored in parallel (natural-height estimates are the cost), then the pads are added in
        // the routes' own order, so the result doesn't depend on the threads
        List<Object[]> jobs = new ArrayList<>();
        for (int pi = 0; pi < host.places.size(); pi++) {
            Places p = host.places.get(pi);
            for (int ri = 0; ri < p.roads.size(); ri++) {
                Road r = p.roads.get(ri);
                if (r.length() < 400 && !p.centerRoutes.contains(r.name)) continue;
                String key = pi + "/" + ri + "/" + r.name;
                double[] old = saved.get(key);
                boolean ok = old != null && old.length == 5 && Math.abs(old[4] - r.length()) < 0.5;
                jobs.add(new Object[]{p, r, ok ? java.util.Arrays.copyOf(old, 4) : null, key, ok});
            }
        }
        jobs.parallelStream().filter(j -> !(Boolean) j[4]).forEach(j -> j[2] = pickPadSite((Places) j[0], (Road) j[1]));
        Map<String, double[]> out = new java.util.LinkedHashMap<>();
        for (Object[] j : jobs) {
            Places p = (Places) j[0];
            Road r = (Road) j[1];
            double[] pick = (double[]) j[2];   // s, side, relief, unused (NaN)
            if (!(Boolean) j[4]) fresh++;
            if (pick == null) { out.put((String) j[3], new double[]{Double.NaN, 0, 0, 0, r.length()}); continue; }
            out.put((String) j[3], new double[]{pick[0], pick[1], pick[2], pick[3], r.length()});
            if (Double.isNaN(pick[0])) continue;   // saved: no valid site on this route
            double L = r.length();
            if (pick[2] > PAD_RELIEF_MAX && !p.centerRoutes.contains(r.name)) {
                steep++;
                worst = Math.max(worst, pick[2]);
                CobbleRegions.LOG.info("[Cobble Regions] {}: no Pokemon Center (flattest site needs {} blocks of relief, over {})", r.name,
                        String.format("%.0f", pick[2]), (int) PAD_RELIEF_MAX);
                continue;
            }
            Pad pad = p.addPad(r, pick[0], (int) pick[1]);
            r.padS = pick[0];
            // its Center: a structure like any town building (gen/Centers), its entrance facing the road
            double[] q = r.at(pad.s);
            Request crq = new Request(r.name + " Pokemon Center", List.of(dev.cobbleregions.gen.Centers.STRUCTURE.toString()), List.of());
            host.placements.put(crq, new Placement(null, 0, List.of(), true, (int) Math.floor(pad.x), (int) Math.floor(pad.z)));
            host.centerRequests.put(crq, new CenterRequest(net.minecraft.core.Direction.getNearest(q[3] * pad.side, 0, -q[2] * pad.side),
                    "route:" + r.name, (int) Math.floor(q[0]), (int) Math.floor(q[1]), p.redCenters.contains(r.name)));
            host.addRequest(crq, (long) Math.floor(pad.x), (long) Math.floor(pad.z), host.requestCfg, host.requestStructs, host.requestSets);
            double rel = pick[2];
            n++;
            worst = Math.max(worst, rel);
            CobbleRegions.LOG.info("[Cobble Regions] {}: Pokemon Center pad at {} {} (s {} of {}; {} blocks of relief)", r.name,
                    (int) pad.x, (int) pad.z, (int) pick[0], (int) L, String.format("%.0f", rel));
        }
        int built = planRoadside();
        epoch++;
        if (fresh > 0) saveRoutePads(out);
        if (fresh > 0) CobbleRegions.LOG.info("[Cobble Regions] Center site checks {} ms, quick scores {} ms (thread time)", host.padCheckNs.get() / 1_000_000, host.padScoreNs.get() / 1_000_000);
        CobbleRegions.LOG.info("[Cobble Regions] Route Pokemon Center pads: {} placed ({} routes scored, {} from route-pads.json) in {} ms, worst relief {} blocks, {} routes skipped (over {})",
                n, fresh, jobs.size() - fresh, (System.nanoTime() - t0) / 1_000_000, String.format("%.0f", worst), steep, (int) PAD_RELIEF_MAX);
        if (built > 0) CobbleRegions.LOG.info("[Cobble Regions] Roadside buildings: {} placed beside their routes", built);
    }

    /** Blocks between the road's edge and a roadside building's front, where its path to the door runs (T-44). */
    public static final double WALK = 4;
    /** How far along its route from its map spot a roadside building looks for a site, and the relief (blocks) past which it
     *  looks along the whole route for a flatter one. */
    static final double ROADSIDE_REACH = 240, ROADSIDE_RELIEF = 8;

    /**
     * T-44: each roadside building (places.json landmark with "roadside": a route's Day Care) stands right beside its route,
     * on a levelled pad at the road's height (the Centers' pads, sized to its footprint), its front facing the road and
     * WALK blocks from its edge, with a short path from the road to the door (Pad.walk, gen/RoadDecorator). The site is
     * the flattest dry one near where the map puts it (pickPadSite, as for a Center), else along the whole route; with no
     * dry site at all beside the route it stands on the ground at its map spot. Called after the Centers' pads, which it
     * keeps clear of. Returns how many stand beside their route.
     */
    int planRoadside() {
        int n = 0;
        for (Places p : host.places) for (Roadside rs : p.roadsides) {
            Road r = roadFor(p, rs);
            if (r == null) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: no route {} near it; it stands at its map spot", rs.name(), rs.route());
                placeAtMapSpot(p, rs);
                continue;
            }
            double s0 = nearestArc(r, rs.x(), rs.z());
            double off = WALK + rs.depth() / 2, radius = Math.ceil(Math.hypot(rs.width(), rs.depth()) / 2) + 1;
            double[] pick = pickPadSite(p, r, s0, ROADSIDE_REACH, off, radius, true);
            if (pick == null || pick[2] > ROADSIDE_RELIEF) {
                double[] wide = pickPadSite(p, r, s0, r.length(), off, radius, true);
                if (wide != null && (pick == null || wide[2] < pick[2])) pick = wide;
            }
            if (pick == null) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: no dry site beside {}; it stands at its map spot", rs.name(), r.name);
                placeAtMapSpot(p, rs);
                continue;
            }
            Pad pad = p.addPad(r, pick[0], (int) pick[1], off, radius, rs.name());
            double[] q = r.at(pad.s);
            net.minecraft.core.Direction face = net.minecraft.core.Direction.getNearest(q[3] * pad.side, 0, -q[2] * pad.side);
            double fx = pad.x + face.getStepX() * (rs.depth() / 2 + 1.5), fz = pad.z + face.getStepZ() * (rs.depth() / 2 + 1.5);   // just off its front
            pad.walk = new double[]{fx, fz, q[0], q[1]};
            Request rq = new Request(rs.name(), rs.structure(), List.of());
            host.placements.put(rq, new Placement("pad", rs.sink(), List.of(), true, (int) Math.floor(pad.x), (int) Math.floor(pad.z),
                    turn(rs.front(), face), () -> Places.surfaceY(p.padLevel(pad)) + 1));
            host.addRequest(rq, (long) Math.floor(pad.x), (long) Math.floor(pad.z), host.requestCfg, host.requestStructs, host.requestSets);
            n++;
            CobbleRegions.LOG.info("[Cobble Regions] {}: beside {} at {} {} (s {} of {}, {} blocks from its map spot; {} blocks of relief), facing {}",
                    rs.name(), r.name, (int) pad.x, (int) pad.z, (int) pick[0], (int) r.length(), (int) Math.hypot(pad.x - rs.x(), pad.z - rs.z()),
                    String.format("%.0f", pick[2]), face.getName());
        }
        return n;
    }

    /** A roadside building with no site beside a route: on the ground at its map spot, its front towards the nearest road. */
    private void placeAtMapSpot(Places p, Roadside rs) {
        net.minecraft.core.Direction face = net.minecraft.core.Direction.NORTH;
        double bd = Double.MAX_VALUE;
        for (Road o : p.roads) {
            double s = nearestArc(o, rs.x(), rs.z());
            double[] q = o.at(s);
            double d = Math.hypot(q[0] - rs.x(), q[1] - rs.z());
            if (d < bd && d > 1) { bd = d; face = net.minecraft.core.Direction.getNearest(q[0] - rs.x(), 0, q[1] - rs.z()); }
        }
        Request rq = new Request(rs.name(), rs.structure(), List.of());
        host.placements.put(rq, new Placement("ground", rs.sink(), List.of(), true, (int) Math.floor(rs.x()), (int) Math.floor(rs.z()), turn(rs.front(), face)));
        host.addRequest(rq, (long) Math.floor(rs.x()), (long) Math.floor(rs.z()), host.requestCfg, host.requestStructs, host.requestSets);
    }

    /** The Rotation ordinal that turns a template whose front is on side `front` (N, E, S or W) to face `face`. */
    static int turn(String front, net.minecraft.core.Direction face) {
        int f = Math.max(0, "NESW".indexOf(front == null || front.isEmpty() ? 'N' : Character.toUpperCase(front.charAt(0))));
        int to = switch (face) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; };
        return (to - f + 4) % 4;
    }

    /** The route a roadside building names (the one nearest it, if the name is on several), else the nearest map route. */
    static Road roadFor(Places p, Roadside rs) {
        Road best = null, any = null;
        double bd = Double.MAX_VALUE, ad = Double.MAX_VALUE;
        for (Road o : p.roads) {
            double[] q = o.at(nearestArc(o, rs.x(), rs.z()));
            double d = Math.hypot(q[0] - rs.x(), q[1] - rs.z());
            if (o.name.equals(rs.route()) && d < bd) { bd = d; best = o; }
            if (!o.name.endsWith(" path") && d < ad) { ad = d; any = o; }
        }
        return best != null ? best : any;
    }

    /** The arc length of road r's point nearest (x, z). */
    public static double nearestArc(Road r, double x, double z) {
        double bd = Double.MAX_VALUE, bs = 0;
        for (int k = 0; k + 1 < r.px.length; k++) {
            double[] q = Places.project(r.px[k], r.pz[k], r.px[k + 1], r.pz[k + 1], x, z);
            if (q[0] < bd) { bd = q[0]; bs = r.ps[k] + (r.ps[k + 1] - r.ps[k]) * q[1]; }
        }
        return bs;
    }

    /**
     * The shared roadside site geometry (route Centers, roadside buildings, side cave mouths, C-32): the point `off` blocks
     * beyond the edge of road r at arc length s, on `side` (+1 or -1 of its direction).
     */
    public static double[] besideRoad(Road r, double s, int side, double off) {
        double[] q = r.at(s);
        double d = r.halfWidthAt(s) + off;
        return new double[]{q[0] - q[3] * side * d, q[1] + q[2] * side * d};
    }

    /** Arc lengths to try for a site near s0 on a road of length L: s0, then every `step` either way out to `reach`, nearest first. */
    public static double[] around(double s0, double reach, double step, double L) {
        List<Double> out = new ArrayList<>();
        for (int i = 0; i * step <= reach + 1e-6; i++)
            for (int sg : i == 0 ? new int[]{1} : new int[]{1, -1}) {
                double s = s0 + sg * i * step;
                if (s >= 0 && s <= L) out.add(s);
            }
        double[] a = new double[out.size()];
        for (int i = 0; i < a.length; i++) a[i] = out.get(i);
        return a;
    }

    Map<String, double[]> loadRoutePads() {
        Map<String, double[]> m = new HashMap<>();
        if (dataDir == null) return m;
        java.nio.file.Path f = dataDir.resolve(PICKS);
        if (!java.nio.file.Files.exists(f)) return m;
        try {
            var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
            for (var e : o.entrySet()) {
                var a = e.getValue().getAsJsonArray();
                double[] v = new double[a.size()];
                for (int i = 0; i < v.length; i++) v[i] = a.get(i).isJsonNull() ? Double.NaN : a.get(i).getAsDouble();
                m.put(e.getKey(), v);
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read route-pads.json, scoring the Center sites again: {}", e.toString());
            m.clear();
        }
        return m;
    }

    void saveRoutePads(Map<String, double[]> picks) {
        if (dataDir == null) return;
        var o = new com.google.gson.JsonObject();
        for (var e : picks.entrySet()) {
            var a = new com.google.gson.JsonArray();
            for (double v : e.getValue()) { if (Double.isNaN(v)) a.add(com.google.gson.JsonNull.INSTANCE); else a.add(v); }
            o.add(e.getKey(), a);
        }
        try {
            java.nio.file.Files.createDirectories(dataDir);
            java.nio.file.Path f = dataDir.resolve(PICKS), tmp = dataDir.resolve(PICKS + ".tmp");
            java.nio.file.Files.writeString(tmp, o.toString());
            java.nio.file.Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not save route-pads.json: {}", e.toString());
        }
    }

    /**
     * The flattest valid pad site on route r (see planRoutePads): {s, side, relief, NaN}, or null. Sites run from the
     * middle outwards, both sides. Each gets the cheap tests (land, map token), then the full check (planned surface
     * columns: water, towns, caves, other roads) and a quick look (centre and four rim points); a site that looks flat
     * gets the full look, and a flat one wins at once. Otherwise the PAD_FULL best-looking of the rest get the full look.
     */
    double[] pickPadSite(Places p, Road r) { return pickPadSite(p, r, r.length() / 2, 150, Places.PAD_OFFSET, Places.PAD_RADIUS, false); }

    /**
     * The flattest valid site for a pad of `radius` whose centre stands `off` blocks beyond the road's edge, beside route r
     * near arc length s0 (every 25 blocks out to `reach` either way, both sides): {s, side, relief, NaN}, or null. A
     * Center asks round its route's middle; a roadside building (`building`: also clear of other pads, landmark pads and
     * cave mouths) round its map spot.
     */
    double[] pickPadSite(Places p, Road r, double s0, double reach, double off, double radius, boolean building) {
        double L = r.length();
        int first = (r.name.hashCode() & 1) == 0 ? 1 : -1;
        List<double[]> sites = new ArrayList<>();   // {s, side, quick score, ds}
        double bestS = Double.NaN, best = Double.MAX_VALUE;
        int bestSide = 0;
        java.util.Set<Integer> fullDone = new java.util.HashSet<>();
        done:
        for (double sAt : around(s0, reach, 25, L)) {
            double ds = sAt - s0;
            for (int side : new int[]{first, -first}) {
                long t1 = System.nanoTime();
                boolean okSite = padSiteCheap(p, r, sAt, side, off, radius) && padSiteOk(p, r, sAt, side, off, radius, building);
                host.padCheckNs.addAndGet(System.nanoTime() - t1);
                if (!okSite) continue;
                t1 = System.nanoTime();
                double q = p.padRelief(r, sAt, side, true, off, radius);
                host.padScoreNs.addAndGet(System.nanoTime() - t1);
                if (Double.isNaN(q)) return new double[]{sAt, side, 0, Double.NaN};   // terrain unknown: the first good site
                sites.add(new double[]{sAt, side, q + Math.abs(ds) / 100, ds});
                if (q <= PAD_FLAT) {
                    fullDone.add(sites.size() - 1);
                    double rel = p.padRelief(r, sAt, side, false, off, radius);
                    if (rel + Math.abs(ds) / 100 < best) { best = rel + Math.abs(ds) / 100; bestS = sAt; bestSide = side; }
                    if (rel <= PAD_FLAT) break done;
                }
            }
        }
        if (sites.isEmpty()) return null;
        if (best - Math.abs(bestS - s0) / 100 > PAD_FLAT || Double.isNaN(bestS)) {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < sites.size(); i++) if (!fullDone.contains(i)) order.add(i);
            order.sort(java.util.Comparator.comparingDouble(i -> sites.get(i)[2]));
            for (int k = 0; k < Math.min(PAD_FULL, order.size()); k++) {
                double[] v = sites.get(order.get(k));
                double score = p.padRelief(r, v[0], (int) v[1], false, off, radius) + Math.abs(v[3]) / 100;
                if (score < best) { best = score; bestS = v[0]; bestSide = (int) v[1]; }
            }
        }
        return new double[]{bestS, bestSide, best - Math.abs(bestS - s0) / 100, Double.NaN};
    }

    /** How many of a route's sites, best quick score first, get the full relief look. */
    static final int PAD_FULL = 4;

    /** Along-road distance (blocks) past which a pad's own road beside it is another leg of the road, not the pad's stretch. */
    static final double SAME_LEG = 50;

    /** The cheap tests of a pad site (land mask, map token at its centre and rim): no planned columns. */
    boolean padSiteCheap(Places p, Road r, double sAt, int side) { return padSiteCheap(p, r, sAt, side, Places.PAD_OFFSET, Places.PAD_RADIUS); }

    boolean padSiteCheap(Places p, Road r, double sAt, int side, double padOff, double radius) {
        double[] c0 = besideRoad(r, sAt, side, padOff);
        double cx = c0[0], cz = c0[1];
        for (int k = -1; k < 8; k++) {
            double a = k * Math.PI / 4, rad = k < 0 ? 0 : radius + 4;
            double x = cx + Math.cos(a) * rad, z = cz + Math.sin(a) * rad;
            if (!host.mask.sample(x, z).isLand()) return false;
            if (!".".equals(p.token(x, z)) && !"R".equals(p.token(x, z))) return false;
        }
        return true;
    }

    /** The full test of a site that passed padSiteCheap: planned columns (a column costs milliseconds). */
    boolean padSiteOk(Places p, Road r, double sAt, int side) { return padSiteOk(p, r, sAt, side, Places.PAD_OFFSET, Places.PAD_RADIUS, false); }

    /** padSiteOk for a pad of `radius`, `padOff` beyond the road edge; a `building`'s pad also keeps clear of other pads,
     *  landmark pads and cave mouths (a Center's sites are scored before any of those it could meet are added). */
    boolean padSiteOk(Places p, Road r, double sAt, int side, double padOff, double radius, boolean building) {
        double[] q = r.at(sAt);
        double[] c0 = besideRoad(r, sAt, side, padOff);
        double cx = c0[0], cz = c0[1];
        Column mid = p.surfaceColumn((int) q[0], (int) q[1]);
        if (mid.tunnel() != null || mid.hasWater()) return false;
        if (building) {
            for (Pad o : p.pads) if (Math.hypot(o.x - cx, o.z - cz) < o.radius + radius + 8) return false;
            if (p.nearLandPad(cx, cz, radius + 8) || p.nearCaveMouth(cx, cz, radius + 8)) return false;
        }
        for (int k = -1; k < 8; k++) {
            double a = k * Math.PI / 4, rad = k < 0 ? 0 : radius + 4;
            double x = cx + Math.cos(a) * rad, z = cz + Math.sin(a) * rad;
                Column c = p.surfaceColumn((int) x, (int) z);
            if (c.hasWater() || c.town() != null || c.tunnel() != null || c.cavern() != null) return false;
            if (c.road() != null && c.road() != r && c.roadEdge() < 4) return false;
            // another leg of its own road (a switchback): Route 28's Center was pushed off its pad by the leg beside it (R-10)
            if (c.road() == r && c.roadEdge() < 4 && Math.abs(c.roadS() - sAt) > SAME_LEG) return false;
        }
        return true;
    }
}
