package dev.cobbleregions.command;

import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.world.CobbleRegionsState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Generates every place CobbleRegions puts a structure, lists what was actually built there (with each village's
 * buildings), and renders a top-down map of each site (Minecraft map colours, shaded by height, structure
 * outlines on top) to {@code <world>/cobbleregions/structure-check/}.
 *
 * <p>Works through one site per server tick, so the chunks of finished sites can unload in between.
 * Default: sites with gyms/buildings swapped in, and landmarks. "all" also includes ordinary villages.
 */
public final class StructureCheck {

    private static final int SCALE = 3;
    /** -Dcobbleregions.checkNoMaps=true: no site maps or town blend-ring report (only what the grounding audit needs is generated). */
    private static final boolean NO_MAPS = Boolean.getBoolean("cobbleregions.checkNoMaps");
    private static volatile Job job;
    private static boolean registered;

    private record Site(ChunkPos pos, List<CobbleRegionsState.Request> requests) {}
    /** A CobbleRegions-built thing for the grounding audit: generate the chunks round (x, z), then measure. */
    private record Extra(String label, int x, int z, java.util.function.Function<ServerLevel, List<Grounding.Result>> measure) {}

    private static final class Job {
        final MinecraftServer server;
        final int radius;
        final Deque<Site> queue = new ArrayDeque<>();
        final StringBuilder report = new StringBuilder("# CobbleRegions structure check\n\n");
        final Consumer<String> done;
        final Path dir;
        final Deque<dev.cobbleregions.gen.Cities.Plan> cities = new ArrayDeque<>();
        final Deque<int[]> spots = new ArrayDeque<>(); // -Dcobbleregions.checkSpots=x,z;x,z: plain 160 x 160 maps (e.g. a reported seam)
        dev.cobbleregions.gen.Cities.Plan city;   // the city being generated, a strip of chunk rows per tick
        int cityStrip; long cityStart;
        final Map<StructureStart, ResourceLocation> cityStarts = new java.util.IdentityHashMap<>();
        BufferedImage cityImg; int[] cityPrev; BoundingBox cityArea; // the map, painted strip by strip
        final Map<String, Map<String, Integer>> cityEntities = new java.util.HashMap<>(); // "center" / "mart <i>" -> entity type counts
        int sites, ok, missing;
        final Grounding.Audit audit = new Grounding.Audit();
        /** After the sites: route Pokemon Centers, piers and lighthouses, set pieces (chunk-placed by CobbleRegions, not structure starts). */
        final Deque<Extra> extras = new ArrayDeque<>();
        boolean extrasQueued;
        dev.cobbleregions.world.Landmass landmass;
        java.util.function.Predicate<String> wantedLabel = l -> true;
        Job(MinecraftServer server, int radius, Consumer<String> done) {
            this.server = server; this.radius = radius; this.done = done;
            this.dir = ConfigLoader.worldDir(server).resolve("structure-check");
        }
    }

    /** Starts the check; returns at once. {@code done} gets the summary when every site is finished. */
    public static String start(MinecraftServer server, int radius, boolean all, Consumer<String> done) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null) return "CobbleRegions is not active in this world.";
        if (job != null) return "A structure check is already running.";
        if (!registered) { registered = true; registerTick(); }
        Job j = new Job(server, radius, done);
        // -Dcobbleregions.checkOnly=Saffron,Celadon: only sites whose label contains one of these words
        String only = System.getProperty("cobbleregions.checkOnly", "");
        List<String> onlyWords = java.util.Arrays.stream(only.split(",")).map(String::trim).filter(w -> !w.isEmpty()).map(w -> w.toLowerCase(java.util.Locale.ROOT)).toList();
        // -Dcobbleregions.checkLandmass=kanto_johto: every site on that landmass, plus the checkOnly words anywhere else
        String lmName = System.getProperty("cobbleregions.checkLandmass", "");
        dev.cobbleregions.world.Landmass lmOnly = s.mask.landmasses.stream().filter(l -> !lmName.isEmpty() && l.name.toLowerCase(java.util.Locale.ROOT).contains(lmName.toLowerCase(java.util.Locale.ROOT))).findFirst().orElse(null);
        j.landmass = lmOnly;
        java.util.function.Predicate<String> wanted = label -> (onlyWords.isEmpty() && lmOnly == null) || onlyWords.stream().anyMatch(w -> label.toLowerCase(java.util.Locale.ROOT).contains(w));
        java.util.Set<String> cityTowns = new java.util.HashSet<>();
        for (var c : s.cities) { cityTowns.add(c.town.name); cityTowns.add(c.town.name + " Mart"); if (wanted.test(c.town.name) || inLandmass(lmOnly, c.town.cx, c.town.cz)) j.cities.add(c); }
        for (String sp : System.getProperty("cobbleregions.checkSpots", "").split(";")) {
            String[] xz = sp.trim().split(",");
            if (xz.length == 2) try { j.spots.add(new int[]{Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim())}); } catch (NumberFormatException ignored) {}
        }
        for (var e : s.allRequests().long2ObjectEntrySet()) {
            List<CobbleRegionsState.Request> reqs = e.getValue();
            if (reqs.stream().allMatch(r -> cityTowns.contains(r.label()))) continue; // a city's gym: reported with its city
            ChunkPos sp0 = new ChunkPos(e.getLongKey());
            if (!wanted.test(reqs.get(0).label()) && !inLandmass(lmOnly, sp0.getMiddleBlockX(), sp0.getMiddleBlockZ())) continue;
            boolean special = reqs.stream().anyMatch(r -> !r.inserts().isEmpty() || !r.require().isEmpty() || r.options().stream().noneMatch(o -> o.startsWith("set:"))); // towns too
            if (all || special) j.queue.add(new Site(new ChunkPos(e.getLongKey()), reqs));
        }
        j.wantedLabel = wanted;
        try { Files.createDirectories(j.dir); } catch (Exception ex) { return "Could not create " + j.dir + ": " + ex; }
        job = j;
        return "CobbleRegions structure check started: " + j.cities.size() + " cities and " + j.queue.size() + " other sites. Maps and report will be in " + j.dir;
    }

    private static void registerTick() {
        ServerTickEvents.END_SERVER_TICK.register(srv -> {
            Job j = job; if (j != null && j.server == srv) step(j);
            RoadJob rj = roadJob; if (rj != null && rj.server == srv) stepRoad(rj);
        });
    }

    // ------------------------------------------------------------------------------------ road check

    private record Spot(String label, int x, int z, int half) {
        Spot(String label, int x, int z) { this(label, x, z, 48); }
    }

    /** Gap counts for one route, from walking its centre line block by block. */
    private static final class RouteGaps {
        final String name;
        int cols, missing, water, hollow, sunk, high, steps, bridgeCols, gapRuns;
        final List<String> examples = new ArrayList<>();
        RouteGaps(String name) { this.name = name; }
        int gaps() { return missing + water + hollow + sunk; }
    }

    private static final class RoadJob {
        final MinecraftServer server;
        final Deque<Spot> queue = new ArrayDeque<>();
        // Gap walk: every route of the first landmass, block by block along its centre line.
        final List<dev.cobbleregions.world.Road> walk = new ArrayList<>();
        final List<RouteGaps> gaps = new ArrayList<>();
        final List<Spot> gapSpots = new ArrayList<>(), bridgeSpots = new ArrayList<>();
        boolean walking = true;
        int wi; double ws; int prevX = Integer.MIN_VALUE, prevZ, prevG = Integer.MIN_VALUE; boolean inGap; int bridgeRun; boolean bridgeShown;
        final StringBuilder report = new StringBuilder("# CobbleRegions road check\n\nCounts are inside each 96x96 map. Road = road surface columns; clutter = plants, leaves, logs or thin snow standing on the road.\n\n");
        final Consumer<String> done;
        final Path dir;
        int spots, roadCols, clutter, steps, fences, lanterns, signs, fires;
        String walkSummary = "no gap walk";
        RoadJob(MinecraftServer server, Consumer<String> done) {
            this.server = server; this.done = done;
            this.dir = ConfigLoader.worldDir(server).resolve("road-check");
        }
    }
    private static volatile RoadJob roadJob;

    /** Renders close-ups of road features (town exits with signposts, rest stops, river bridges) on the first landmass. */
    public static String startRoads(MinecraftServer server, Consumer<String> done) { return startRoads(server, true, done); }

    /** With {@code spots} false, only walks every route for gaps (and renders the worst gaps and some bridges). */
    public static String startRoads(MinecraftServer server, boolean spots, Consumer<String> done) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return "CobbleRegions has no roads in this world.";
        if (!registered) { registered = true; registerTick(); }
        RoadJob j = new RoadJob(server, done);
        var p = s.places.get(0);
        if (spots) j.walk.addAll(p.roads);
        else for (var pl : s.places) j.walk.addAll(pl.roads);   // the gap walk covers every landmass (water on roads, W-01)
        if (spots) addSpots(s, p, j);
        else for (int i = 0; i < p.roads.size(); i += 5) { // a few wide views of how routes curve
            var r = p.roads.get(i);
            double[] q = r.at(r.length() / 2);
            j.queue.add(new Spot(r.name + " - curve", (int) q[0], (int) q[1], 112));
        }
        try { Files.createDirectories(j.dir); } catch (Exception ex) { return "Could not create " + j.dir + ": " + ex; }
        roadJob = j;
        return "CobbleRegions road check started: " + j.queue.size() + " spots, " + j.walk.size() + " routes to walk. Maps and report will be in " + j.dir;
    }

    private static void addSpots(CobbleRegionsState s, dev.cobbleregions.world.Places p, RoadJob j) {
        for (var t : p.towns) j.queue.add(new Spot(t.name + " - town", (int) t.cx, (int) t.cz, 80));
        for (var pad : p.pads) if (!pad.gate) j.queue.add(new Spot(pad.road.name + " - Pokemon Center", (int) pad.x, (int) pad.z, 48));
        for (var r : p.roads) {
            double L = r.length();
            if (L < 40) continue;
            if (r.startTown() != null) { double[] q = r.at(10); j.queue.add(new Spot(r.name + " - town exit", (int) q[0], (int) q[1])); }
            double[][] stops = dev.cobbleregions.gen.RoadDecorator.restStops(r);
            if (stops.length > 0) { double[] q = r.at(stops[0][0]); j.queue.add(new Spot(r.name + " - rest stop", (int) q[0], (int) q[1])); }
            for (double d = 0; d < L; d += 6) {
                double[] q = r.at(d);
                if (s.column((int) q[0], (int) q[1]).hasWater()) { j.queue.add(new Spot(r.name + " - bridge", (int) q[0], (int) q[1])); break; }
            }
        }
    }

    /** Walks up to 64 blocks of the current route. Returns false once every route is done. */
    private static boolean walkStep(RoadJob j) {
        if (j.wi >= j.walk.size()) return false;
        var r = j.walk.get(j.wi);
        if (j.ws == 0) { j.gaps.add(new RouteGaps(r.name)); j.prevX = Integer.MIN_VALUE; j.prevG = Integer.MIN_VALUE; j.inGap = false; j.bridgeRun = 0; j.bridgeShown = false; }
        RouteGaps g = j.gaps.get(j.gaps.size() - 1);
        ServerLevel level = j.server.overworld();
        CobbleRegionsState s = CobbleRegionsState.get();
        var pl = s.places.stream().filter(q -> q.roads.contains(r)).findFirst().orElse(s.places.get(0));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double L = r.length(), end = Math.min(L, j.ws + 64);
        for (double d = j.ws; d <= end; d += 1) {
            double[] q = r.at(d);
            int x = (int) Math.floor(q[0]), z = (int) Math.floor(q[1]);
            if (x == j.prevX && z == j.prevZ) continue;
            j.prevX = x; j.prevZ = z;
            var c = s.column(x, z);
            boolean tunnel = c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 2;
            if (c.road() == null || tunnel || c.town() != null || r.seaGapAt(d)) { j.prevG = Integer.MIN_VALUE; j.inGap = false; j.bridgeRun = 0; continue; } // Surf gaps are open water by design
            level.getChunk(x >> 4, z >> 4);
            g.cols++;
            int exp = (int) Math.ceil(pl.roadHeightAt(r, d) - 0.5) - 1;
            int y = dev.cobbleregions.gen.RoadDecorator.ground(level, m, x, z, Math.max(c.flatH(), exp));
            String kind = null;
            boolean deck = false;
            if (y == dev.cobbleregions.gen.RoadDecorator.NONE) { g.missing++; kind = "missing"; }
            else {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                int open = 0;
                for (int k = 1; k <= 4; k++) { m.set(x, y - k, z); BlockState b = level.getBlockState(m); if (b.isAir() || !b.getFluidState().isEmpty() || !b.isSolid()) open++; else break; }
                deck = dev.cobbleregions.gen.Bridges.isDeck(st) && open > 0;
                if (!st.getFluidState().isEmpty()) { g.water++; kind = "water"; }
                else if (open > 2 && !deck) { g.hollow++; kind = "hollow (" + open + " open below)"; }
                else if (y < exp - 3) { g.sunk++; kind = "sunk " + (exp - y); }
                else if (y > exp + 3) g.high++;
                if (j.prevG != Integer.MIN_VALUE && Math.abs(y - j.prevG) > 1) {
                    g.steps++;
                    if (g.examples.size() < 12) g.examples.add("step " + j.prevG + "->" + y + " at " + x + " " + z);
                }
            }
            if (deck) {
                g.bridgeCols++;
                if (++j.bridgeRun == 8 && !j.bridgeShown && j.bridgeSpots.size() < 16) { j.bridgeShown = true; j.bridgeSpots.add(new Spot(r.name + " - bridge span", x, z)); }
            } else j.bridgeRun = 0;
            if (kind != null) {
                if (!j.inGap) {
                    g.gapRuns++;
                    if (g.examples.size() < 12) g.examples.add(kind + " at " + x + " " + y + " " + z + " (grade " + exp + String.format(java.util.Locale.ROOT,
                            "; column: flat %.2f@%.1f, edge %.1f, deck %s, water %s, cavern %s, tunnel %.0f)", c.flatW(), c.flatH(), c.roadEdge(),
                            c.onBridge() ? String.valueOf((int) c.deck()) : "-", c.hasWater() ? String.valueOf((int) c.waterLevel()) : "-",
                            c.cavern() != null ? "yes" : "-", c.tunnelD() > 1e6 ? -1 : c.tunnelD()));
                    if (j.gapSpots.size() < 12 && g.gapRuns == 1) j.gapSpots.add(new Spot(r.name + " - gap", x, z));
                }
                j.inGap = true;
            } else j.inGap = false;
            j.prevG = y == dev.cobbleregions.gen.RoadDecorator.NONE ? Integer.MIN_VALUE : y;
        }
        if (end >= L) {
            j.wi++; j.ws = 0;
            CobbleRegions.LOG.info("[Cobble Regions] Road gaps: {} walked: {} columns, {} gap columns in {} runs, {} steps, {} bridge columns ({} routes left)",
                    r.name, g.cols, g.gaps(), g.gapRuns, g.steps, g.bridgeCols, j.walk.size() - j.wi);
        } else j.ws = end + 1;
        return true;
    }

    private static void gapReport(RoadJob j) {
        StringBuilder b = j.report;
        b.append("\n## Gap walk\n\nEvery route of every landmass (the full road check: only the first), every block along its centre line (outside towns and tunnels). ")
                .append("Gap = no ground, open water, more than 2 open blocks under a non-bridge surface, or the surface more than 3 below the road grade. ")
                .append("Step = neighbouring centre columns more than 1 block apart. High = surface more than 3 above grade (not a gap).\n\n")
                .append("| Route | columns | gap columns | gap runs | missing | water | hollow | sunk | steps | high | bridge columns |\n|---|---|---|---|---|---|---|---|---|---|---|\n");
        int tc = 0, tg = 0, tr = 0, ts = 0, tb = 0;
        for (RouteGaps g : j.gaps) {
            b.append("| ").append(g.name).append(" | ").append(g.cols).append(" | ").append(g.gaps()).append(" | ").append(g.gapRuns).append(" | ")
                    .append(g.missing).append(" | ").append(g.water).append(" | ").append(g.hollow).append(" | ").append(g.sunk).append(" | ")
                    .append(g.steps).append(" | ").append(g.high).append(" | ").append(g.bridgeCols).append(" |\n");
            tc += g.cols; tg += g.gaps(); tr += g.gapRuns; ts += g.steps; tb += g.bridgeCols;
        }
        b.append("| **all** | ").append(tc).append(" | ").append(tg).append(" | ").append(tr).append(" | | | | | ").append(ts).append(" | | ").append(tb).append(" |\n\n");
        for (RouteGaps g : j.gaps) if (!g.examples.isEmpty()) b.append("- ").append(g.name).append(": ").append(String.join("; ", g.examples)).append('\n');
        j.walkSummary = "gap walk: " + tc + " centre columns, " + tg + " gap columns in " + tr + " runs, " + ts + " steps, " + tb + " bridge columns";
        CobbleRegions.LOG.info("[Cobble Regions] Road gaps total: {}", j.walkSummary);
        try { Files.writeString(j.dir.resolve("report.md"), j.report.toString()); } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Could not write road report", e); }
    }

    private static void stepRoad(RoadJob j) {
        Spot spot = j.queue.poll();
        if (spot == null && j.walking) {
            try {
                if (walkStep(j)) return;
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] Road gap walk failed", e);
                j.report.append("\n- **gap walk failed: ").append(e).append("**\n");
            }
            j.walking = false;
            gapReport(j);
            j.queue.addAll(j.bridgeSpots);
            j.queue.addAll(j.gapSpots);
            return;
        }
        if (spot == null) {
            roadJob = null;
            j.report.append("\n**Total:** ").append(j.spots).append(" spots, ").append(j.roadCols).append(" road columns, ")
                    .append(j.clutter).append(" with clutter, ").append(j.steps).append(" half steps, ").append(j.fences).append(" fences, ")
                    .append(j.lanterns).append(" lanterns, ").append(j.signs).append(" signs, ").append(j.fires).append(" campfires\n");
            try { Files.writeString(j.dir.resolve("report.md"), j.report.toString()); } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Could not write road report", e); }
            j.done.accept("CobbleRegions road check: " + j.spots + " spots, " + j.clutter + " of " + j.roadCols + " road columns with clutter; " + j.walkSummary + ". Maps and report in " + j.dir);
            return;
        }
        try {
            ServerLevel level = j.server.overworld();
            CobbleRegionsState s = CobbleRegionsState.get();
            int cx = spot.x() >> 4, cz = spot.z() >> 4;
            int rr = (spot.half() >> 4) + 2;
            for (int dx = -rr; dx <= rr; dx++) for (int dz = -rr; dz <= rr; dz++) level.getChunk(cx + dx, cz + dz);
            BoundingBox area = new BoundingBox(spot.x() - spot.half(), 0, spot.z() - spot.half(), spot.x() + spot.half() - 1, 0, spot.z() + spot.half() - 1);
            int road = 0, clutter = 0, steps = 0, fences = 0, lanterns = 0, signs = 0, fires = 0, waystones = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = area.minX(); x <= area.maxX(); x++) for (int z = area.minZ(); z <= area.maxZ(); z++) {
                var c = s.column(x, z);
                int g = dev.cobbleregions.gen.RoadDecorator.ground(level, m, x, z, c.flatH());
                if (g == dev.cobbleregions.gen.RoadDecorator.NONE) continue;
                boolean onRoad = c.road() != null && c.roadEdge() <= 0 && (c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()));
                if (onRoad) road++;
                for (int y = g + 1; y <= g + 4; y++) {
                    m.set(x, y, z);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir()) continue;
                    if (onRoad && y <= g + 3 && (dev.cobbleregions.gen.RoadDecorator.isClutter(st) || st.is(net.minecraft.tags.BlockTags.LOGS))) { clutter++; break; }
                    if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().equals("waystone")) waystones++;
                    else if (st.is(net.minecraft.tags.BlockTags.FENCES)) fences++;
                    else if (st.is(net.minecraft.world.level.block.Blocks.LANTERN)) lanterns++;
                    else if (st.is(net.minecraft.tags.BlockTags.STANDING_SIGNS)) signs++;
                    else if (st.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)) fires++;
                    else if (onRoad && (st.is(net.minecraft.tags.BlockTags.SLABS) || st.is(net.minecraft.world.level.block.Blocks.SNOW))) steps++;
                }
            }
            j.spots++; j.roadCols += road; j.clutter += clutter; j.steps += steps; j.fences += fences; j.lanterns += lanterns; j.signs += signs; j.fires += fires;
            String file = spot.label().replaceAll("[^A-Za-z0-9._ -]", "_") + ".png";
            render(level, area, List.of(), j.dir.resolve(file));
            j.report.append("- **").append(spot.label()).append("** at ").append(spot.x()).append(' ').append(spot.z()).append(": ")
                    .append(road).append(" road, ").append(clutter).append(" clutter, ").append(steps).append(" half steps, ")
                    .append(fences).append(" fences, ").append(lanterns).append(" lanterns, ").append(signs).append(" signs, ").append(fires).append(" campfires, ").append(waystones / 2).append(" waystones - ").append(file).append('\n');
            CobbleRegions.LOG.info("[Cobble Regions] Road check: {} done ({} left)", spot.label(), j.queue.size());
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Road check failed at {}", spot.label(), e);
            j.report.append("- **").append(spot.label()).append("**: check failed: ").append(e).append('\n');
        }
    }

    private static void step(Job j) {
        if (j.city == null && !j.cities.isEmpty()) { j.city = j.cities.poll(); j.cityStrip = Integer.MIN_VALUE; j.cityStarts.clear(); j.cityEntities.clear(); j.cityStart = System.currentTimeMillis(); }
        var city = j.city;
        if (city != null) {
            try {
                if (cityStrip(j, city)) return; // more strips to generate
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] Structure check failed at {}", city.town.name, e);
            }
            j.city = null;
            try {
                checkCity(j, city);
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] Structure check failed at {}", city.town.name, e);
                j.report.append("## ").append(city.town.name).append(" (city)\n\n- **check failed: ").append(e).append("**\n\n");
            }
            return;
        }
        if (site0(j)) return;
        Site site = j.queue.poll();
        if (site == null && !j.extrasQueued) { j.extrasQueued = true; queueExtras(j); }
        if (site == null) {
            Extra ex = j.extras.poll();
            if (ex != null) {
                try {
                    ServerLevel level = j.server.overworld();
                    for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) level.getChunk((ex.x() >> 4) + dx, (ex.z() >> 4) + dz);
                    for (Grounding.Result r : ex.measure().apply(level)) j.audit.add(r);
                    CobbleRegions.LOG.info("[Cobble Regions] Grounding: {} done ({} left)", ex.label(), j.extras.size());
                } catch (Exception e) {
                    CobbleRegions.LOG.error("[Cobble Regions] Grounding check failed at {}", ex.label(), e);
                }
                return;
            }
            job = null;
            try { Files.writeString(j.dir.resolve("report.md"), j.report.toString()); } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Could not write report", e); }
            try { Files.writeString(j.dir.resolve("grounding.md"), j.audit.report("CobbleRegions grounding audit")); } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Could not write grounding report", e); }
            CobbleRegions.LOG.info("[Cobble Regions] {}", j.audit.summary());
            j.done.accept("CobbleRegions structure check: " + j.sites + " sites, " + j.ok + " with everything requested, " + j.missing
                    + " missing something; " + j.audit.summary() + ". Maps and report in " + j.dir);
            return;
        }
        try {
            checkSite(j, site);
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Structure check failed at {}", site.requests().get(0).label(), e);
            j.report.append("## ").append(site.requests().get(0).label()).append("\n\n- **check failed: ").append(e).append("**\n\n");
        }
    }

    /** One requested spot map per tick; false when there are none left. */
    private static boolean site0(Job j) {
        int[] sp = j.spots.poll();
        if (sp == null) return false;
        try {
            ServerLevel level = j.server.overworld();
            BoundingBox area = new BoundingBox(sp[0] - 80, 0, sp[1] - 80, sp[0] + 79, 0, sp[1] + 79);
            for (int x = area.minX() >> 4; x <= area.maxX() >> 4; x++) for (int z = area.minZ() >> 4; z <= area.maxZ() >> 4; z++) level.getChunk(x, z);
            int worst = 0, steep = 0;
            for (int x = area.minX(); x < area.maxX(); x++) for (int z = area.minZ(); z < area.maxZ(); z++) {
                int h0 = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), h1 = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x + 1, z), h2 = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z + 1);
                int st = Math.max(Math.abs(h1 - h0), Math.abs(h2 - h0));
                worst = Math.max(worst, st);
                if (st >= 5) steep++;
            }
            String file = "spot " + sp[0] + " " + sp[1] + ".png";
            render(level, area, List.of(), j.dir.resolve(file));
            j.report.append("## Spot ").append(sp[0]).append(' ').append(sp[1]).append("\n\n- ground steps (ocean-floor heightmap, logs count): ")
                    .append(steep).append(" columns with a step of 5+, steepest ").append(worst).append("\n- map: ").append(file).append("\n\n");
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Spot check failed at {} {}", sp[0], sp[1], e);
        }
        return true;
    }

    private static void checkSite(Job j, Site site) throws Exception {
        ServerLevel level = j.server.overworld();
        var reg = j.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkPos cp = site.pos();
        List<CobbleRegionsState.Request> reqs = site.requests();
        j.sites++;
        for (int dx = -j.radius; dx <= j.radius; dx++) for (int dz = -j.radius; dz <= j.radius; dz++) level.getChunk(cp.x + dx, cp.z + dz);
        Map<Structure, StructureStart> starts = level.getChunk(cp.x, cp.z).getAllStarts();
        String label = reqs.get(0).label();
        StringBuilder r = j.report;
        r.append("## ").append(label).append(" (chunk ").append(cp.x).append(", ").append(cp.z).append(")\n\n");
        for (var q : reqs) {
            r.append("- requested: ").append(q.options());
            if (!q.inserts().isEmpty()) r.append(", swapped in: ").append(q.inserts());
            if (q.maxBuildings() > 0) r.append(", max ").append(q.maxBuildings()).append(" buildings");
            r.append('\n');
        }
        BoundingBox area = null;
        List<Object[]> boxes = new ArrayList<>();
        for (var e : starts.entrySet()) {
            ResourceLocation id = reg.getKey(e.getKey());
            StructureStart st = e.getValue();
            if (!st.isValid()) continue;
            BoundingBox b = BoundingBox.encapsulatingBoxes(st.getPieces().stream().map(pc -> pc.getBoundingBox()).toList()).orElse(st.getBoundingBox());
            r.append("- built: `").append(id).append("`, ").append(st.getPieces().size()).append(" pieces, ")
                    .append(b.getXSpan()).append('x').append(b.getYSpan()).append('x').append(b.getZSpan()).append(" at ")
                    .append(b.minX()).append(' ').append(b.minY()).append(' ').append(b.minZ()).append('\n');
            if (st.getPieces().size() > 1) {
                Map<String, Integer> names = new TreeMap<>();
                for (var p : st.getPieces()) {
                    String n = p instanceof PoolElementStructurePiece pe ? pieceName(pe) : p.getClass().getSimpleName();
                    names.merge(n, 1, Integer::sum);
                }
                r.append("  - pieces: ").append(names).append('\n');
            }
            boxes.add(new Object[]{id, b, st});
            area = area == null ? b : area.encapsulate(b);
        }
        try { groundSite(j, level, site, starts, reg); } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Grounding failed at {}", label, e); }
        if (j.sites % 5 == 0) try { Files.writeString(j.dir.resolve("grounding.md"), j.audit.report("CobbleRegions grounding audit (partial)")); } catch (Exception ignored) {}
        boolean allBuilt = reqs.stream().allMatch(q -> boxes.stream().anyMatch(o -> matches(q.options(), (ResourceLocation) o[0])));
        if (boxes.isEmpty() || !allBuilt) { j.missing++; r.append("- **nothing (or not the requested structure) was built here**\n"); }
        else j.ok++;
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        if (area == null) area = new BoundingBox(cx - 64, 0, cz - 64, cx + 64, 0, cz + 64);
        area = area.inflatedBy(12, 0, 12);
        for (var pl : CobbleRegionsState.get().places) { // a levelled landmark pad: show the whole pad group and its blend ring
            int[] pa = pl.landPadArea(label);
            if (pa != null) area = area.encapsulate(new BoundingBox(pa[0], 0, pa[1], pa[2], 0, pa[3]));
        }
        if (area.getXSpan() > 520 || area.getZSpan() > 520) area = new BoundingBox(cx - 260, 0, cz - 260, cx + 260, 0, cz + 260);
        if (!NO_MAPS) for (int x = area.minX() >> 4; x <= area.maxX() >> 4; x++) for (int z = area.minZ() >> 4; z <= area.maxZ() >> 4; z++) level.getChunk(x, z);
        String file = label.replaceAll("[^A-Za-z0-9._ -]", "_") + ".png";
        // Town ground: its level, what each structure's floor stands on, and how steep the blend ring around it got.
        Object[] tw = CobbleRegionsState.get().town(label);
        if (tw != null && !NO_MAPS) {
            var t = (dev.cobbleregions.world.Town) tw[0];
            var pl = (dev.cobbleregions.world.Places) tw[1];
            int S = pl.townHeight(t);
            r.append("- town level: street y ").append(S).append(t.mask != null ? ", flattened to its city build (" + t.mask.length + " boxes" : ", plate radius " + (int) t.plateR + " (").append(", blended over " + (int) t.maskBlend + " blocks)").append('\n');
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
            for (Object[] o : boxes) {
                BoundingBox b = (BoundingBox) o[1];
                int floor = o.length > 2 && o[2] instanceof StructureStart st
                        ? dev.cobbleregions.world.StructureReference.floor(st.getPieces(), level.getServer().getStructureManager()).y()
                        : b.minY();
                int floatCols = 0, cols = 0;
                for (int x = b.minX(); x <= b.maxX(); x += 2) for (int z = b.minZ(); z <= b.maxZ(); z += 2) {
                    cols++;
                    mp.set(x, floor - 1, z);
                    BlockState under = level.getBlockState(mp);
                    mp.set(x, floor, z);
                    BlockState in = level.getBlockState(mp);
                    if ((under.isAir() || !under.getFluidState().isEmpty()) && (in.isAir() || !in.getFluidState().isEmpty())) floatCols++;
                }
                r.append("  - `").append(o[0]).append("`: entrance floor y ").append(floor).append(floor == S - 1 ? " = street surface" : " (street surface " + (S - 1) + ")")
                        .append(", ").append(floatCols).append('/').append(cols).append(" sampled columns with nothing under them\n");
            }
            int steep = 0, worst = 0, n = 0;
            for (int x = area.minX(); x < area.maxX(); x++) for (int z = area.minZ(); z < area.maxZ(); z++) {
                double w = pl.townWeight(t, x, z);
                if (w <= 0.02 || w >= 0.98) continue; // only the blend ring
                int h0 = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), h1 = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 1, z),
                        h2 = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z + 1);
                int step = Math.max(Math.abs(h1 - h0), Math.abs(h2 - h0));
                n++;
                worst = Math.max(worst, step);
                if (step >= 4) steep++;
            }
            r.append("- blend ring: ").append(n).append(" columns, ").append(steep).append(" with a step of 4+ blocks, steepest step ").append(worst).append('\n');
            // Streets (R-04): the village's terrain-matching pieces on the town's levelled ground lie at the street surface.
            // A street column 1-2 above all four street neighbours (a spike) or below them (a pit) is the defect.
            java.util.Map<Long, Integer> top = new java.util.HashMap<>();
            for (Object[] o : boxes) {
                if (!(o.length > 2 && o[2] instanceof StructureStart st)) continue;
                for (var p : st.getPieces()) {
                    if (!(p instanceof PoolElementStructurePiece pe) || pe.getElement().getProjection()
                            != net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.TERRAIN_MATCHING) continue;
                    BoundingBox b = p.getBoundingBox();
                    for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) {
                        if (pl.townWeight(t, x, z) < 0.999) continue;
                        top.put(((long) x << 32) ^ (z & 0xFFFFFFFFL), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
                    }
                }
            }
            int off = 0, spikes = 0, pits = 0;
            for (var e : top.entrySet()) {
                int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey(), y = e.getValue();
                if (Math.abs(y - (S - 1)) == 1 || Math.abs(y - (S - 1)) == 2) off++;
                int hi = Integer.MIN_VALUE, lo = Integer.MAX_VALUE;
                boolean all = true;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    Integer v = top.get(((long) (x + d[0]) << 32) ^ ((z + d[1]) & 0xFFFFFFFFL));
                    if (v == null) { all = false; break; }
                    hi = Math.max(hi, v); lo = Math.min(lo, v);
                }
                if (!all) continue;
                if (y > hi && y - hi <= 2) spikes++;
                if (y < lo && lo - y <= 2) pits++;
            }
            r.append("- streets on the levelled ground: ").append(top.size()).append(" columns, ").append(off)
                    .append(" 1-2 blocks off the street surface, ").append(spikes).append(" spikes, ").append(pits).append(" pits\n");
        }
        // Landmark on a levelled pad: the pad's height, the structure's floor, and floor columns with nothing under them.
        for (var q : reqs) {
            var pl = CobbleRegionsState.get().placementOf(q);
            if (pl == null || pl.padY() == null) continue;
            int P = pl.padY().getAsInt();
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
            for (Object[] o : boxes) {
                if (!matches(q.options(), (ResourceLocation) o[0])) continue;
                BoundingBox b = (BoundingBox) o[1];
                int floor = o.length > 2 && o[2] instanceof StructureStart st
                        ? dev.cobbleregions.world.StructureReference.floor(st.getPieces(), level.getServer().getStructureManager()).y()
                        : b.minY();
                int floatCols = 0, cols = 0;
                for (int x = b.minX(); x <= b.maxX(); x += 2) for (int z = b.minZ(); z <= b.maxZ(); z += 2) {
                    mp.set(x, floor, z);
                    if (level.getBlockState(mp).isAir()) continue; // not part of its floor
                    cols++;
                    mp.set(x, floor - 1, z);
                    BlockState under = level.getBlockState(mp);
                    if (under.isAir() || !under.getFluidState().isEmpty()) floatCols++;
                }
                r.append("  - `").append(o[0]).append("` on a levelled pad: pad y ").append(P).append(" (top block ").append(P - 1)
                        .append("), floor layer y ").append(floor).append(floor == P - 1 ? " = pad top" : " (pad top " + (P - 1) + ")")
                        .append(", ").append(floatCols).append('/').append(cols).append(" sampled floor columns with nothing under them")
                        .append(pl.rotation() >= 0 ? ", turned " + net.minecraft.world.level.block.Rotation.values()[pl.rotation()] : "").append('\n');
            }
        }
        if (!NO_MAPS) render(level, area, boxes, j.dir.resolve(file));
        r.append("- map: ").append(file).append("\n\n");
        CobbleRegions.LOG.info("[Cobble Regions] Structure check: {} done ({} structures, {} left)", label, boxes.size(), j.queue.size());
    }

    /**
     * A city build: generates the whole city and its suburb band, then reports its gym(s), the Pokemon Center waystone
     * and its name, the shopkeepers in each Mart, the gatehouses, the band and whether each route reaches its exit.
     */
    /** Generates the next three chunk rows of a city (tickets released afterwards, so memory stays bounded); false when done. */
    private static boolean cityStrip(Job j, dev.cobbleregions.gen.Cities.Plan p) {
        ServerLevel level = j.server.overworld();
        var reg = j.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        int m = p.band + 8;
        int x0 = (p.minX - m) >> 4, x1 = (p.maxX + m) >> 4, zMin = (p.minZ - m) >> 4, zMax = (p.maxZ + m) >> 4;
        if (j.cityStrip == Integer.MIN_VALUE) j.cityStrip = zMin;
        if (j.cityStrip > zMax) return false;
        int z0 = j.cityStrip, z1 = Math.min(zMax, z0 + 2);
        for (int cx = x0; cx <= x1; cx++) for (int cz = z0; cz <= z1; cz++)
            level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.FORCED, new ChunkPos(cx, cz), 0, new ChunkPos(cx, cz));
        for (int cx = x0; cx <= x1; cx++) for (int cz = z0; cz <= z1; cz++) {
            var ch = level.getChunk(cx, cz);
            for (var e : ch.getAllStarts().entrySet()) if (e.getValue().isValid()) j.cityStarts.put(e.getValue(), reg.getKey(e.getKey()));
        }
        if (j.cityImg == null) {
            j.cityArea = new BoundingBox(p.minX - m, 0, p.minZ - m, p.maxX + m, 0, p.maxZ + m);
            j.cityImg = new BufferedImage(j.cityArea.getXSpan() * SCALE, j.cityArea.getZSpan() * SCALE, BufferedImage.TYPE_INT_RGB);
            j.cityPrev = null;
        }
        // entities are only there while their chunks are loaded: count them per strip
        {
            int bz0 = z0 << 4, bz1 = (z1 << 4) + 15, S0 = p.streetY();
            java.util.List<int[]> boxesE = new ArrayList<>();
            java.util.List<String> keys = new ArrayList<>();
            if (p.centerBox != null) { boxesE.add(p.centerBox); keys.add("center"); }
            for (int i = 0; i < p.martBoxes.size(); i++) { boxesE.add(p.martBoxes.get(i)); keys.add("mart " + i); }
            for (int i = 0; i < boxesE.size(); i++) {
                int[] b = boxesE.get(i);
                int za = Math.max(b[1], bz0), zb = Math.min(b[3], bz1);
                if (za > zb) continue;
                var aabb = new net.minecraft.world.phys.AABB(b[0], S0 - 2, za, b[2] + 1, S0 + 60, zb + 1);
                var counts = j.cityEntities.computeIfAbsent(keys.get(i), k -> new TreeMap<>());
                for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, aabb, x -> true))
                    counts.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
            }
        }
        j.cityPrev = paintRows(level, j.cityArea, j.cityImg, Math.max(j.cityArea.minZ(), z0 << 4), Math.min(j.cityArea.maxZ(), (z1 << 4) + 15), j.cityPrev);
        for (int cx = x0; cx <= x1; cx++) for (int cz = z0; cz <= z1; cz++)
            level.getChunkSource().removeRegionTicket(net.minecraft.server.level.TicketType.FORCED, new ChunkPos(cx, cz), 0, new ChunkPos(cx, cz));
        j.cityStrip = z1 + 1;
        CobbleRegions.LOG.info("[Cobble Regions] Structure check: {} rows {}..{} of {}..{} generated", p.town.name, z0, z1, zMin, zMax);
        return true;
    }

    private static void checkCity(Job j, dev.cobbleregions.gen.Cities.Plan p) throws Exception {
        ServerLevel level = j.server.overworld();
        CobbleRegionsState s = CobbleRegionsState.get();
        j.sites++;
        int m = p.band + 8;
        BoundingBox area = new BoundingBox(p.minX - m, 0, p.minZ - m, p.maxX + m, 0, p.maxZ + m);
        Map<StructureStart, ResourceLocation> starts = j.cityStarts;
        long t0 = j.cityStart;
        StringBuilder r = j.report;
        int S = p.streetY();
        r.append("## ").append(p.town.name).append(" (city `").append(p.meta.city).append("`)\n\n");
        r.append("- city box ").append(p.minX).append(' ').append(p.minZ).append(" .. ").append(p.maxX).append(' ').append(p.maxZ)
                .append(", turned ").append(p.rotation).append(", street level y ").append(S).append(", band ").append(p.band)
                .append(" blocks; generated in ").append((System.currentTimeMillis() - t0) / 1000).append(" s\n");
        List<Object[]> boxes = new ArrayList<>();
        boxes.add(new Object[]{p.meta.city, new BoundingBox(p.minX, 0, p.minZ, p.maxX, 0, p.maxZ)});
        // gyms
        java.util.Set<String> gymIds = new java.util.HashSet<>();
        if (p.town.hasGym) gymIds.addAll(p.town.inserts.get(0));
        int gyms = 0;
        for (var e : starts.entrySet()) {
            ResourceLocation id = e.getValue();
            if (id == null) continue;
            // the pieces themselves (a start's own box grows by 12 for terrain adaptation)
            BoundingBox b = BoundingBox.encapsulatingBoxes(e.getKey().getPieces().stream().map(pc -> pc.getBoundingBox()).toList()).orElse(e.getKey().getBoundingBox());
            r.append("- structure: `").append(id).append("` ").append(b.getXSpan()).append('x').append(b.getYSpan()).append('x').append(b.getZSpan())
                    .append(" at ").append(b.minX()).append(' ').append(b.minY()).append(' ').append(b.minZ());
            if (gymIds.contains(id.toString())) {
                gyms++;
                var p0 = e.getKey().getPieces().get(0);
                int entranceFloor = dev.cobbleregions.world.StructureReference.floor(e.getKey().getPieces(), level.getServer().getStructureManager()).y();
                r.append(" (the gym, turned ").append(p0 instanceof PoolElementStructurePiece pe ? pe.getRotation().toString() : "?");
                if (p.gymBox != null) r.append(", plot ").append(p.gymBox[0]).append(' ').append(p.gymBox[1]).append(" .. ").append(p.gymBox[2]).append(' ').append(p.gymBox[3]);
                r.append(entranceFloor == S - 1 ? ", entrance floor flush with the street" : ", entrance floor at y " + entranceFloor + " (street surface " + (S - 1) + ")");
                r.append(')');
            }
            r.append('\n');
            boxes.add(new Object[]{id, b});
        }
        int wantGyms = p.town.hasGym ? 1 : 0;
        r.append(gyms == wantGyms ? "- **gym: " + gyms + "**" + (wantGyms == 0 ? " (the town has no gym in the atlas)" : "") + " (" : "- **gym: " + gyms + " (expected " + wantGyms + ")** (").append(gymIds).append(")\n");
        // Pokemon Center and its waystone
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        if (p.centerBox != null) {
            int[] c = p.centerBox;
            boxes.add(new Object[]{"Pokemon Center", new BoundingBox(c[0], 0, c[1], c[2], 0, c[3])});
            List<String> found = new ArrayList<>();
            for (int x = c[0] - 8; x <= c[2] + 8; x++) for (int z = c[1] - 8; z <= c[3] + 8; z++) for (int y = S - 2; y <= S + 8; y++) {
                mp.set(x, y, z);
                BlockState st = level.getBlockState(mp);
                var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock());
                if (!key.getNamespace().equals("waystones") || !key.getPath().endsWith("waystone")) continue;
                boolean upper = st.getValues().entrySet().stream().anyMatch(v -> v.getKey().getName().equals("half") && v.getValue().toString().equals("upper"));
                if (!upper) found.add(x + " " + y + " " + z + " named \"" + dev.cobbleregions.gen.Waystones.nameFor(mp.immutable()) + "\"");
            }
            r.append("- Pokemon Center at ").append(c[0]).append(' ').append(c[1]).append(" .. ").append(c[2]).append(' ').append(c[3])
                    .append(found.isEmpty() ? ": **no waystone beside it**" : ": waystone " + String.join("; ", found)).append('\n');
            Map<String, Integer> kinds = j.cityEntities.getOrDefault("center", Map.of());
            r.append("  - entities in the Center: ").append(kinds).append('\n');
        } else r.append("- **no Pokemon Center plot**\n");
        // Marts and their shopkeepers
        for (int mi = 0; mi < p.martBoxes.size(); mi++) {
            int[] mb = p.martBoxes.get(mi);
            Map<String, Integer> kinds = j.cityEntities.getOrDefault("mart " + mi, Map.of());
            int merchants = kinds.getOrDefault("cobbledollars:cobble_merchant", 0);
            r.append("- ").append(mb[4] == 1 ? "department store" : "Poke Mart").append(" at ").append(mb[0]).append(' ').append(mb[1])
                    .append(": ").append(merchants > 0 ? merchants + " COBBLEVERSE merchant(s)" : "**no COBBLEVERSE merchant**").append(", entities ").append(kinds).append('\n');
            boxes.add(new Object[]{mb[4] == 1 ? "dept store" : "Mart", new BoundingBox(mb[0], 0, mb[1], mb[2], 0, mb[3])});
        }
        if (p.martBoxes.isEmpty()) r.append(starts.values().stream().anyMatch(id -> id != null && id.toString().equals("cobbleregions:pokemart"))
                ? "- Poke Mart: none in the build; `cobbleregions:pokemart` stands beside the city\n" : "- **no Mart**\n");
        // exits and routes
        for (var e : p.exits) {
            int paved = 0, cols = 0;
            for (int k = -6; k <= 24; k++) {
                int x = (int) Math.floor(e.mouthX + e.out.getStepX() * (k + 0.5)), z = (int) Math.floor(e.mouthZ + e.out.getStepZ() * (k + 0.5));
                int g = dev.cobbleregions.gen.RoadDecorator.ground(level, mp, x, z, S);
                if (g == dev.cobbleregions.gen.RoadDecorator.NONE) continue;
                cols++;
                mp.set(x, g, z);
                BlockState st = level.getBlockState(mp);
                if (st.is(net.minecraft.world.level.block.Blocks.GRAY_CONCRETE) || st.is(net.minecraft.world.level.block.Blocks.GRAY_CONCRETE_POWDER)
                        || st.is(net.minecraft.world.level.block.Blocks.SMOOTH_STONE) || st.is(net.minecraft.world.level.block.Blocks.STONE_BRICKS)
                        || st.is(net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE) || st.is(net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE)
                        || st.is(net.minecraft.world.level.block.Blocks.WHITE_CONCRETE)) paved++;
            }
            r.append("- exit ").append(e.entry.route()).append(" (").append(e.out.getName()).append(") at ").append((int) e.mouthX).append(' ').append((int) e.mouthZ)
                    .append(": route ").append(e.road == null ? "**none joined**" : e.road.name).append(", paved ").append(paved).append('/').append(cols)
                    .append(" columns across the city edge").append(e.entry.gate() ? ", gatehouse in the games" : "").append('\n');
        }
        // the band
        var gates = dev.cobbleregions.gen.SuburbBand.gateBoxes(p);
        for (int[] g : gates) boxes.add(new Object[]{"gatehouse", new BoundingBox(g[0], 0, g[1], g[2], 0, g[3])});
        r.append("- suburb band: ").append(dev.cobbleregions.gen.SuburbBand.lots(p)).append(" buildings, ").append(dev.cobbleregions.gen.SuburbBand.fields(p))
                .append(" fields, ").append(gates.size()).append(" gatehouse(s)").append('\n');
        List<String> plots = p.meta.placeholders.stream() // without the plots a building now stands on, and the gym's
                .filter(n -> p.buildings.stream().noneMatch(bd -> bd.onPlot && bd.label.equals(p.town.name + ": " + n))
                        && !n.toLowerCase(java.util.Locale.ROOT).contains("gym")).toList();
        if (!plots.isEmpty()) r.append("- landmark plots left as plots: ").append(plots).append('\n');
        try {
            for (var e : starts.entrySet()) {
                if (e.getValue() == null) continue;
                BoundingBox b = BoundingBox.encapsulatingBoxes(e.getKey().getPieces().stream().map(pc -> pc.getBoundingBox()).toList()).orElse(e.getKey().getBoundingBox());
                String id = e.getValue().toString();
                if (!p.inArea((b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2, 16)) continue;
                String und = Grounding.underground(id);
                if (und != null) continue;   // a random mineshaft under the city
                j.audit.add(Grounding.measure(level, p.town.name + ": " + id, "city structure", e.getKey().getPieces(),
                        level.getServer().getStructureManager(), null));
            }
            // measured from its own base (template y 0, a block under its floor): from the street level down it found the lot's
            // ground under the gatehouse instead
            for (int[] g : gates) j.audit.add(Grounding.measure(level, p.town.name + ": gatehouse", "gatehouse",
                    new BoundingBox(g[0], g[4] - 1, g[1], g[2], g[4] + 14, g[3]), null, g[4] - 1, g[4] + 1));
        } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Grounding failed at {}", p.town.name, e); }
        boolean good = gyms == (p.town.hasGym ? 1 : 0) && p.centerBox != null;
        if (good) j.ok++; else j.missing++;
        String file = p.town.name.replaceAll("[^A-Za-z0-9._ -]", "_") + " city.png";
        drawBoxes(j.cityImg, j.cityArea, boxes); ImageIO.write(j.cityImg, "png", j.dir.resolve(file).toFile()); j.cityImg = null;
        r.append("- map: ").append(file).append("\n\n");
        try { Files.writeString(j.dir.resolve("report.md"), j.report.toString()); } catch (Exception ignored) {}
        CobbleRegions.LOG.info("[Cobble Regions] Structure check: city {} done ({} cities, {} sites left)", p.town.name, j.cities.size(), j.queue.size());
    }

    private static boolean inLandmass(dev.cobbleregions.world.Landmass lm, double x, double z) {
        return lm != null && x >= lm.originX && z >= lm.originZ && x < lm.originX + (double) lm.cols * lm.cell && z < lm.originZ + (double) lm.rows * lm.cell;
    }


    /** Grounding of every structure built at a site: a town's village buildings one by one, everything else whole. */
    private static void groundSite(Job j, ServerLevel level, Site site, Map<Structure, StructureStart> starts, net.minecraft.core.Registry<Structure> reg) {
        CobbleRegionsState s = CobbleRegionsState.get();
        String label = site.requests().get(0).label();
        Object[] tw = s.town(label);
        dev.cobbleregions.world.Town town = tw != null ? (dev.cobbleregions.world.Town) tw[0] : null;
        for (var e : starts.entrySet()) {
            StructureStart st = e.getValue();
            if (!st.isValid()) continue;
            ResourceLocation rid = reg.getKey(e.getKey());
            String id = String.valueOf(rid);
            CobbleRegionsState.Request rq = rid == null ? null : site.requests().stream().filter(q -> matches(q.options(), rid)).findFirst().orElse(null);
            boolean requested = rq != null || site.requests().stream().anyMatch(q -> q.inserts().stream().anyMatch(o -> o.contains(id)));
            String intent = Grounding.underground(id);
            if (!requested && intent != null) continue; // a random mineshaft under the site
            if (rq != null) {
                var pl = s.placementOf(rq);
                if (pl != null && pl.anchor() != null && List.of("seabed", "underwater", "buried", "sea", "lake").contains(pl.anchor())) intent = "anchored " + pl.anchor();
                if (rq.floorY() != null) intent = "on a cavern floor";
            }
            if (town != null && town.onWater) intent = "floating town";
            boolean village = town != null && st.getPieces().size() > 3;
            if (village) {
                for (var pc : st.getPieces()) {
                    BoundingBox b = pc.getBoundingBox();
                    if (b.getXSpan() * b.getZSpan() < 36) continue;
                    String n = pc instanceof PoolElementStructurePiece pe ? pieceName(pe) : pc.getClass().getSimpleName();
                    boolean street = dev.cobbleregions.world.PieceKinds.isGroundDetail(n);
                    if (street || n.contains("foundations/")) continue; // CCS foundation pieces lie under the ground by design
                    String pieceIntent = intent;
                    if (pieceIntent == null && n.contains("/swamp/")) pieceIntent = "swamp stilt house";
                    if (pc instanceof PoolElementStructurePiece pe && pe.getElement().getProjection() == net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.TERRAIN_MATCHING) continue;
                    j.audit.add(Grounding.measure(level, label + ": " + n, "town building", List.of(pc),
                            level.getServer().getStructureManager(), pieceIntent));
                }
            } else {
                BoundingBox b = BoundingBox.encapsulatingBoxes(st.getPieces().stream().map(pc -> pc.getBoundingBox()).toList()).orElse(st.getBoundingBox());
                String kind = town != null ? "inserted building" : id.contains("legendary") || id.contains("mythical") ? "legendary" : "landmark / POI";
                j.audit.add(Grounding.measure(level, label + ": " + id, kind, st.getPieces(),
                        level.getServer().getStructureManager(), intent));
            }
        }
    }

    /** CobbleRegions-built things on the checked landmass (or matching checkOnly): route Pokemon Centers, piers and lighthouses, set pieces. */
    private static void queueExtras(Job j) {
        CobbleRegionsState s = CobbleRegionsState.get();
        for (var pl : s.places) {
            for (var pad : pl.pads) {
                if (pad.gate) continue;
                String lab = pad.road.name + " Pokemon Center";
                if (!(inLandmass(j.landmass, pad.x, pad.z) || (j.landmass == null && j.wantedLabel.test(lab)))) continue;
                j.extras.add(new Extra(lab, (int) pad.x, (int) pad.z, level -> {
                    // the Center is a structure start in the pad's chunk (gen/Centers)
                    var reg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                    var st = level.getChunk((int) Math.floor(pad.x) >> 4, (int) Math.floor(pad.z) >> 4).getStartForStructure(reg.get(dev.cobbleregions.gen.Centers.STRUCTURE));
                    if (st == null || !st.isValid()) return List.of();
                    BoundingBox b = BoundingBox.encapsulatingBoxes(st.getPieces().stream().map(p -> p.getBoundingBox()).toList()).orElse(null);
                    return b == null ? List.of() : List.of(Grounding.measure(level, lab, "route Pokemon Center", b, null));
                }));
            }
            for (var port : pl.ports) {
                if (!port.pier) continue;
                String lab = port.name;
                if (!(inLandmass(j.landmass, port.x, port.z) || j.wantedLabel.test(port.town == null ? lab : port.town))) continue;
                j.extras.add(new Extra(lab + " pier", (int) port.x, (int) port.z, level -> dev.cobbleregions.gen.PortDecorator.ground(level, port)));
            }
        }
        for (var sp : dev.cobbleregions.gen.SetPieces.checkSites(s)) {
            if (!(inLandmass(j.landmass, sp.x(), sp.z()) || j.wantedLabel.test(sp.label()))) continue;
            j.extras.add(new Extra(sp.label(), sp.x(), sp.z(), level -> dev.cobbleregions.gen.SetPieces.ground(level, sp)));
        }
        CobbleRegions.LOG.info("[Cobble Regions] Grounding: {} CobbleRegions-built sites queued", j.extras.size());
    }

    /** "Single[Left[cobblemon:villages/oak/pokecenter]]" -> "cobblemon:villages/oak/pokecenter" */
    private static String pieceName(PoolElementStructurePiece pe) {
        String s = dev.cobbleregions.world.PieceNames.of(pe.getElement());
        int a = s.lastIndexOf('['), b = s.indexOf(']', a);
        return a >= 0 && b > a ? s.substring(a + 1, b) : s;
    }

    private static boolean matches(List<String> options, ResourceLocation id) {
        for (String o : options) if (o.startsWith("set:") || o.equals(id.toString())) return true;
        return false;
    }

    private static void render(ServerLevel level, BoundingBox area, List<Object[]> boxes, Path out) throws Exception {
        int w = area.getXSpan(), h = area.getZSpan();
        BufferedImage img = new BufferedImage(w * SCALE, h * SCALE, BufferedImage.TYPE_INT_RGB);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] prev = new int[w];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int x = area.minX() + i, z = area.minZ() + j;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                int col = st.getMapColor(level, m).col;
                if (col == 0) col = 0x7f7f7f;
                double shade = j == 0 ? 1 : y > prev[i] ? 1.12 : y < prev[i] ? 0.82 : 1.0;
                prev[i] = y;
                int rgb = (clamp(((col >> 16) & 255) * shade) << 16) | (clamp(((col >> 8) & 255) * shade) << 8) | clamp((col & 255) * shade);
                for (int a = 0; a < SCALE; a++) for (int b = 0; b < SCALE; b++) img.setRGB(i * SCALE + a, j * SCALE + b, rgb);
            }
        }
        Graphics2D g = img.createGraphics();
        g.setStroke(new BasicStroke(2));
        Color[] palette = {Color.RED, Color.WHITE, Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.ORANGE};
        int k = 0;
        for (Object[] o : boxes) {
            BoundingBox b = (BoundingBox) o[1];
            g.setColor(palette[k++ % palette.length]);
            g.drawRect((b.minX() - area.minX()) * SCALE, (b.minZ() - area.minZ()) * SCALE, b.getXSpan() * SCALE, b.getZSpan() * SCALE);
            g.drawString(o[0].toString(), (b.minX() - area.minX()) * SCALE + 4, (b.minZ() - area.minZ()) * SCALE + 14 + 14 * (k - 1));
        }
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    /** Paints map rows zFrom..zTo of the area (shaded against the row before, passed in as prev); returns the last row's heights. */
    private static int[] paintRows(ServerLevel level, BoundingBox area, BufferedImage img, int zFrom, int zTo, int[] prev) {
        int w = area.getXSpan();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] row = prev == null ? new int[w] : prev.clone();
        boolean first = prev == null;
        for (int z = zFrom; z <= zTo; z++) {
            int jj = z - area.minZ();
            for (int i = 0; i < w; i++) {
                int x = area.minX() + i;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                int col = st.getMapColor(level, m).col;
                if (col == 0) col = 0x7f7f7f;
                double shade = first ? 1 : y > row[i] ? 1.12 : y < row[i] ? 0.82 : 1.0;
                row[i] = y;
                int rgb = (clamp(((col >> 16) & 255) * shade) << 16) | (clamp(((col >> 8) & 255) * shade) << 8) | clamp((col & 255) * shade);
                for (int a = 0; a < SCALE; a++) for (int b = 0; b < SCALE; b++) img.setRGB(i * SCALE + a, jj * SCALE + b, rgb);
            }
            first = false;
        }
        return row;
    }

    private static void drawBoxes(BufferedImage img, BoundingBox area, List<Object[]> boxes) {
        Graphics2D g = img.createGraphics();
        g.setStroke(new BasicStroke(2));
        Color[] palette = {Color.RED, Color.WHITE, Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.ORANGE};
        int k = 0;
        for (Object[] o : boxes) {
            BoundingBox b = (BoundingBox) o[1];
            g.setColor(palette[k++ % palette.length]);
            g.drawRect((b.minX() - area.minX()) * SCALE, (b.minZ() - area.minZ()) * SCALE, b.getXSpan() * SCALE, b.getZSpan() * SCALE);
            g.drawString(o[0].toString(), (b.minX() - area.minX()) * SCALE + 4, (b.minZ() - area.minZ()) * SCALE + 14);
        }
        g.dispose();
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
