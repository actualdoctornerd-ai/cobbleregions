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

import static dev.cobbleregions.command.StructureCheck.*;
import static dev.cobbleregions.command.CheckMaps.*;

/**
 * Part of {@link StructureCheck}: the road check ({@link #startRoads}). Walks every route's centre line block by block
 * for gaps (missing road, water, hollows, sunken stretches, steps, bridges), then renders close-ups of town exits, rest
 * stops, Pokemon Centers, bridges and the worst gaps to {@code <world>/cobbleregions/road-check/}, one spot per tick.
 */
final class RoadCheck {

    private RoadCheck() {}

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

    static final class RoadJob {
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
    static volatile RoadJob roadJob;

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
        for (var pad : p.pads) if (pad.center()) j.queue.add(new Spot(pad.road.name + " - Pokemon Center", (int) pad.x, (int) pad.z, 48));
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

    static void stepRoad(RoadJob j) {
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
                    if (onRoad && y <= g + 3 && (dev.cobbleregions.world.Ground.clutter(st) || st.is(net.minecraft.tags.BlockTags.LOGS))) { clutter++; break; }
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
}
