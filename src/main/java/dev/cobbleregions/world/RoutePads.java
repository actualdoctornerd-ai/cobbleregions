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
        epoch++;
        if (fresh > 0) saveRoutePads(out);
        if (fresh > 0) CobbleRegions.LOG.info("[Cobble Regions] Center site checks {} ms, quick scores {} ms (thread time)", host.padCheckNs.get() / 1_000_000, host.padScoreNs.get() / 1_000_000);
        CobbleRegions.LOG.info("[Cobble Regions] Route Pokemon Center pads: {} placed ({} routes scored, {} from route-pads.json) in {} ms, worst relief {} blocks, {} routes skipped (over {})",
                n, fresh, jobs.size() - fresh, (System.nanoTime() - t0) / 1_000_000, String.format("%.0f", worst), steep, (int) PAD_RELIEF_MAX);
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
    double[] pickPadSite(Places p, Road r) {
        double L = r.length();
        int first = (r.name.hashCode() & 1) == 0 ? 1 : -1;
        List<double[]> sites = new ArrayList<>();   // {s, side, quick score, ds}
        double bestS = Double.NaN, best = Double.MAX_VALUE;
        int bestSide = 0;
        java.util.Set<Integer> fullDone = new java.util.HashSet<>();
        done:
        for (double ds : new double[]{0, 25, -25, 50, -50, 75, -75, 100, -100, 125, -125, 150, -150}) {
            double sAt = L / 2 + ds;
            if (sAt < 0 || sAt > L) continue;
            for (int side : new int[]{first, -first}) {
                long t1 = System.nanoTime();
                boolean okSite = padSiteCheap(p, r, sAt, side) && padSiteOk(p, r, sAt, side);
                host.padCheckNs.addAndGet(System.nanoTime() - t1);
                if (!okSite) continue;
                t1 = System.nanoTime();
                double q = p.padRelief(r, sAt, side, true);
                host.padScoreNs.addAndGet(System.nanoTime() - t1);
                if (Double.isNaN(q)) return new double[]{sAt, side, 0, Double.NaN};   // terrain unknown: the first good site
                sites.add(new double[]{sAt, side, q + Math.abs(ds) / 100, ds});
                if (q <= PAD_FLAT) {
                    fullDone.add(sites.size() - 1);
                    double rel = p.padRelief(r, sAt, side, false);
                    if (rel + Math.abs(ds) / 100 < best) { best = rel + Math.abs(ds) / 100; bestS = sAt; bestSide = side; }
                    if (rel <= PAD_FLAT) break done;
                }
            }
        }
        if (sites.isEmpty()) return null;
        if (best - Math.abs(bestS - L / 2) / 100 > PAD_FLAT || Double.isNaN(bestS)) {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < sites.size(); i++) if (!fullDone.contains(i)) order.add(i);
            order.sort(java.util.Comparator.comparingDouble(i -> sites.get(i)[2]));
            for (int k = 0; k < Math.min(PAD_FULL, order.size()); k++) {
                double[] v = sites.get(order.get(k));
                double score = p.padRelief(r, v[0], (int) v[1], false) + Math.abs(v[3]) / 100;
                if (score < best) { best = score; bestS = v[0]; bestSide = (int) v[1]; }
            }
        }
        return new double[]{bestS, bestSide, best - Math.abs(bestS - L / 2) / 100, Double.NaN};
    }

    /** How many of a route's sites, best quick score first, get the full relief look. */
    static final int PAD_FULL = 4;

    /** Along-road distance (blocks) past which a pad's own road beside it is another leg of the road, not the pad's stretch. */
    static final double SAME_LEG = 50;

    /** The cheap tests of a pad site (land mask, map token at its centre and rim): no planned columns. */
    boolean padSiteCheap(Places p, Road r, double sAt, int side) {
        double[] q = r.at(sAt);
        double off = r.halfWidthAt(sAt) + Places.PAD_OFFSET;
        double cx = q[0] - q[3] * side * off, cz = q[1] + q[2] * side * off;
        for (int k = -1; k < 8; k++) {
            double a = k * Math.PI / 4, rad = k < 0 ? 0 : Places.PAD_RADIUS + 4;
            double x = cx + Math.cos(a) * rad, z = cz + Math.sin(a) * rad;
            if (!host.mask.sample(x, z).isLand()) return false;
            if (!".".equals(p.token(x, z)) && !"R".equals(p.token(x, z))) return false;
        }
        return true;
    }

    /** The full test of a site that passed padSiteCheap: planned columns (a column costs milliseconds). */
    boolean padSiteOk(Places p, Road r, double sAt, int side) {
        double[] q = r.at(sAt);
        double off = r.halfWidthAt(sAt) + Places.PAD_OFFSET;
        double cx = q[0] - q[3] * side * off, cz = q[1] + q[2] * side * off;
        Column mid = p.surfaceColumn((int) q[0], (int) q[1]);
        if (mid.tunnel() != null || mid.hasWater()) return false;
        for (int k = -1; k < 8; k++) {
            double a = k * Math.PI / 4, rad = k < 0 ? 0 : Places.PAD_RADIUS + 4;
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
