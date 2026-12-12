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
public final class PlaceParser {
    private final Places host;

    PlaceParser(Places host) { this.host = host; }

    /** Part of the constructor: the features overlay (one token per cell). */
    void parseFeatures(List<String> featureLines, String featuresName) {
        if (featureLines != null) {
            int r = 0;
            for (String raw : featureLines) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] t = line.split("\\s+");
                if (r >= host.lm.rows) throw new IllegalArgumentException(featuresName + ": more rows than the matrix (" + host.lm.rows + ")");
                for (int c = 0; c < Math.min(t.length, host.lm.cols); c++) {
                    if (!t[c].matches("[.TRCEWL]")) throw new IllegalArgumentException(featuresName + " row " + (r + 1) + " col " + (c + 1) + ": unknown token '" + t[c] + "' (use . T R C E W L)");
                    host.tokens[r * host.lm.cols + c] = t[c];
                }
                if (t.length != host.lm.cols) CobbleRegions.LOG.warn("[Cobble Regions] {} row {} has {} cells, the matrix has {}", featuresName, r + 1, t.length, host.lm.cols);
                r++;
            }
            if (r != host.lm.rows) CobbleRegions.LOG.warn("[Cobble Regions] {} has {} rows, the matrix has {}", featuresName, r, host.lm.rows);
        }
    }

    /** Part of the constructor: the places file's "towns". */
    void parseTowns(JsonObject places, String placesName) {
        Map<String, Town> townByName = new HashMap<>();
        for (JsonElement e : arr(places, "towns")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "town" + host.towns.size());
            List<List<String>> inserts = new ArrayList<>();
            if (o.has("gym") && !o.get("gym").isJsonNull()) inserts.add(options(o.get("gym")));
            for (JsonElement b : arr(o, "buildings")) inserts.add(options(b));
            List<String> village = o.has("village") && !o.get("village").isJsonNull() ? options(o.get("village")) : List.of("set:minecraft:villages");
            Town t = new Town(name, village, inserts, strings(o, "allow"));
            t.maxBuildings = (int) num(o, "maxBuildings", 0);
            t.require = strings(o, "require");
            t.overSea = (int) num(o, "overSea", 0);
            t.big = "big city".equals(str(o, "kind", ""));
            t.city = str(o, "city", null);
            t.hasGym = o.has("gym") && !o.get("gym").isJsonNull();
            t.onWater = o.has("onWater") && o.get("onWater").getAsBoolean();
            t.noMart = o.has("noMart") && o.get("noMart").getAsBoolean();
            t.noCenter = o.has("noCenter") && o.get("noCenter").getAsBoolean();
            t.treeWood = str(o, "treeWood", null);
            t.treehouses = o.has("treehouses") && o.get("treehouses").getAsBoolean();
            double sx = 0, sz = 0;
            for (JsonElement c : arr(o, "cells")) {
                int[] rc = host.rc(c, placesName + " town " + name);
                t.cells.add(rc);
                sx += host.cx(rc[1]); sz += host.cz(rc[0]);
                host.owner[rc[0] * host.lm.cols + rc[1]] = t;
                if (!"T".equals(host.tokens[rc[0] * host.lm.cols + rc[1]])) CobbleRegions.LOG.warn("[Cobble Regions] {}: town {} cell {} is not marked T in the overlay", placesName, name, show(rc));
            }
            if (t.cells.isEmpty()) throw new IllegalArgumentException(placesName + ": town " + name + " has no cells");
            t.cx = sx / t.cells.size();
            t.cz = sz / t.cells.size();
            if (o.has("centre") && o.get("centre").isJsonArray()) { // the village's spot when the town has grown to one side
                JsonArray ce = o.getAsJsonArray("centre");
                t.cz = host.lm.originZ + (ce.get(0).getAsDouble() - 1) * host.lm.cell;
                t.cx = host.lm.originX + (ce.get(1).getAsDouble() - 1) * host.lm.cell;
            }
            t.radius = Math.sqrt(t.cells.size()) * host.lm.cell / 2.0;
            double scale = t.cells.size() > SMALL_TOWN_TILES ? PLATE_SCALE : t.hasGym ? SMALL_PLATE_SCALE_GYM : SMALL_PLATE_SCALE;
            t.plateR = scale * Math.sqrt(t.cells.size());
            host.towns.add(t);
            townByName.put(name, t);
        }
    }

    /** Part of the constructor: the places file's "caverns". */
    void parseCaverns(JsonObject places, String placesName) {
        for (JsonElement e : arr(places, "caverns")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "cavern" + host.caverns.size());
            boolean[] member = new boolean[host.lm.rows * host.lm.cols];
            double sx = 0, sz = 0; int n = 0;
            for (JsonElement c : arr(o, "cells")) {
                int[] rc = host.rc(c, placesName + " cavern " + name);
                member[rc[0] * host.lm.cols + rc[1]] = true;
                sx += host.cx(rc[1]); sz += host.cz(rc[0]); n++;
            }
            if (n == 0) { CobbleRegions.LOG.warn("[Cobble Regions] {}: cavern {} has no cells; skipped", placesName, name); continue; }
            List<String> st = o.has("structure") && !o.get("structure").isJsonNull() ? options(o.get("structure")) : List.of();
            Cavern cav = new Cavern(name, str(o, "style", "stone"), st, member, sx / n, sz / n,
                    Math.max(6, num(o, "depth", 30)), Math.max(5, num(o, "height", 12)));
            if (o.has("grid")) {   // C-31: drawn as a map
                JsonArray mv = arr(o, "gridMove");
                cav.grid = GridCave.load(name, cav.style, str(o, "grid", ""), cav.cx + (mv.size() > 0 ? mv.get(0).getAsDouble() : 0), cav.cz + (mv.size() > 1 ? mv.get(1).getAsDouble() : 0), true);
                host.grids.add(cav.grid);
                host.drawn.add(cav);
                continue;
            }
            cav.sink = (int) num(o, "sink", 0);
            cav.ruin = str(o, "ruin", null);
            cav.open = o.has("open") && o.get("open").getAsBoolean();
            cav.pool = Math.max(0, num(o, "pool", 0)); cav.island = Math.max(6, num(o, "island", 18));
            cav.round = num(o, "round", 0);
            cav.natural = cav.pool <= 0 && cav.round <= 0;   // never a lake cavern (Dragon's Den)
            host.caverns.add(cav);
        }
    }

    /** Part of the constructor: the places file's "rivers". */
    void parseRivers(JsonObject places, String placesName) {
        for (JsonElement e : arr(places, "rivers")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "river" + host.rivers.size());
            List<double[]> pts = new ArrayList<>();
            boolean allLevels = true;
            for (JsonElement p : arr(o, "points")) {
                JsonArray a = p.getAsJsonArray();
                double r = a.get(0).getAsDouble() - 1, c = a.get(1).getAsDouble() - 1; // 1-based, fractional allowed
                double level = a.size() > 2 && !a.get(2).isJsonNull() ? a.get(2).getAsDouble() : Double.NaN;
                if (Double.isNaN(level)) allLevels = false;
                pts.add(new double[]{host.lm.originX + (c + 0.5) * host.lm.cell, host.lm.originZ + (r + 0.5) * host.lm.cell, level});
            }
            if (pts.size() < 2) { CobbleRegions.LOG.warn("[Cobble Regions] {}: river {} needs at least 2 points; skipped", placesName, name); continue; }
            double[] nx = new double[pts.size()], nz = new double[pts.size()], lv = allLevels ? new double[pts.size()] : null;
            for (int i = 0; i < pts.size(); i++) { nx[i] = pts.get(i)[0]; nz[i] = pts.get(i)[1]; if (lv != null) lv[i] = pts.get(i)[2]; }
            // Rivers meander like the routes (no ruler-straight runs between the atlas points) and are broad watercourses.
            double[][] mw = host.waterWork.meanderRiver(nx, nz, lv, name.hashCode());
            host.rivers.add(new River(name, Math.max(RIVER_MIN_WIDTH, num(o, "width", 8) * RIVER_WIDEN) / 2, polyline(mw[0], mw[1], 6, true), mw[2]));
        }
    }

    /** Part of the constructor: the places file's "lakes". */
    void parseLakes(JsonObject places, String placesName) {
        for (JsonElement e : arr(places, "lakes")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "lake" + host.lakes.size());
            boolean[] member = new boolean[host.lm.rows * host.lm.cols];
            int n = 0;
            if (o.has("circle")) { // [row, col, radius in blocks], row/col 1-based and fractional
                JsonArray ci = o.getAsJsonArray("circle");
                double lx = host.lm.originX + (ci.get(1).getAsDouble() - 0.5) * host.lm.cell, lz = host.lm.originZ + (ci.get(0).getAsDouble() - 0.5) * host.lm.cell;
                double rad = ci.get(2).getAsDouble();
                if (!o.has("level") && !o.has("below")) { CobbleRegions.LOG.warn("[Cobble Regions] {}: lake {} needs a level or below; skipped", placesName, name); continue; }
                Lake lk = new Lake(name, member, num(o, "level", Double.NaN), Math.max(2, num(o, "depth", 6)));
                lk.cx = lx; lk.cz = lz; lk.radius = rad; lk.bank = Math.max(4, num(o, "bank", LAKE_BANK)); lk.below = num(o, "below", Double.NaN); lk.rimQuantile = Math.max(0, Math.min(1, num(o, "rimQuantile", 0.2)));
                if (o.has("fluid")) lk.fluid = o.get("fluid").getAsString();
                lk.crater = o.has("crater") && o.get("crater").getAsBoolean();
                for (int r = 0; r < host.lm.rows; r++) for (int c = 0; c < host.lm.cols; c++) {
                    double x0 = host.lm.originX + (double) c * host.lm.cell, z0 = host.lm.originZ + (double) r * host.lm.cell;
                    double dx = Math.max(Math.max(x0 - lx, 0), lx - (x0 + host.lm.cell)), dz = Math.max(Math.max(z0 - lz, 0), lz - (z0 + host.lm.cell));
                    if (Math.hypot(dx, dz) <= rad * 1.25) { member[r * host.lm.cols + c] = true; n++; }
                }
                if (n > 0) host.lakes.add(lk);
                continue;
            }
            for (JsonElement c : arr(o, "cells")) { int[] rc = host.rc(c, placesName + " lake " + name); member[rc[0] * host.lm.cols + rc[1]] = true; n++; }
            if (n == 0 || !o.has("level")) { CobbleRegions.LOG.warn("[Cobble Regions] {}: lake {} needs cells and a level; skipped", placesName, name); continue; }
            host.lakes.add(new Lake(name, member, o.get("level").getAsDouble(), Math.max(2, num(o, "depth", 6))));
        }
    }

    /** Half the width of the passages into a map-drawn cave, whose own tunnels are narrower than a cave route. */
    private static final double GRID_PASSAGE = 6;

    /** Part of the constructor: the places file's "caves". */
    void parseCaves(JsonObject places, String placesName) {
        for (JsonElement e : arr(places, "caves")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "cave" + host.tunnels.size());
            List<int[]> path = host.path(o, placesName + " cave " + name);
            if (path.size() < 2) { CobbleRegions.LOG.warn("[Cobble Regions] {}: cave {} needs at least 2 path cells; skipped", placesName, name); continue; }
            path = host.routeWork.mouthsOutOfTowns(path, placesName, name);
            double[] nx = new double[path.size()], nz = new double[path.size()];
            for (int i = 0; i < path.size(); i++) { nx[i] = host.cx(path.get(i)[1]); nz[i] = host.cz(path.get(i)[0]); }
            double hw = num(o, "width", DEFAULT_TUNNEL_WIDTH) / 2 * CAVE_SCALE;
            Tunnel t = new Tunnel(name, str(o, "style", "stone"), hw, host.caveWork.meander(polyline(nx, nz, 16, false), name.hashCode()),
                    nx[0], nz[0], nx[nx.length - 1], nz[nz.length - 1]);
            t.cave = true;
            t.ruin = str(o, "ruin", null);
            t.climb = num(o, "climb", 0);
            if (o.has("grid")) {   // C-31: a cave drawn as a map, between the route's mouths
                t.grid = GridCave.load(name, t.style, str(o, "grid", ""), (t.ax + t.bx) / 2, (t.az + t.bz) / 2, false);
                double[][] l = t.grid.line(t.ax, t.az, t.bx, t.bz);
                t.px = l[0]; t.pz = l[1]; t.ps = l[2];
                t.halfWidth = GRID_PASSAGE;
                host.grids.add(t.grid);
            }
            t.lone = o.has("noRoad");
            if (!o.has("noRoad")) t.toward = str(o, "toward", null);
            t.endA = host.routeWork.cavernAt(path.get(0));
            t.endB = host.routeWork.cavernAt(path.get(path.size() - 1));
            drawnPassage(t, path, t.endA == null, t.endB == null);
            host.tunnels.add(t);
            for (int[] rc : path) host.owner[rc[0] * host.lm.cols + rc[1]] = host.owner[rc[0] * host.lm.cols + rc[1]] == null ? t : host.owner[rc[0] * host.lm.cols + rc[1]];
        }
        for (Cavern c : host.drawn) placeDrawn(c);
    }

    /** A passage into a cavern drawn as a map (C-31) runs from that map's next door straight to its mouth. */
    private void drawnPassage(Tunnel t, List<int[]> path, boolean a, boolean b) {
        for (Cavern c : host.drawn) for (boolean atA : new boolean[]{true, false}) {
            int[] rc = path.get(atA ? 0 : path.size() - 1);
            int[] far = path.get(atA ? path.size() - 1 : 0);
            // the cave's end: on its tiles, or (its first tiles lay in a town, and were cut) the end of its own passage nearer its middle
            boolean here = c.member[rc[0] * host.lm.cols + rc[1]] || !c.member[far[0] * host.lm.cols + far[1]] && t.name.startsWith(c.name + " entrance")
                    && Math.hypot(host.cx(rc[1]) - c.cx, host.cz(rc[0]) - c.cz) < Math.hypot(host.cx(far[1]) - c.cx, host.cz(far[0]) - c.cz);
            if (t.grid != null || !here || !(atA ? a : b)) continue;
            int in = 0;
            for (Tunnel o : host.tunnels) if (o.grid == c.grid) in++;
            if (in >= c.grid.doors.size()) { CobbleRegions.LOG.warn("[Cobble Regions] {}: no door of {}'s map left for {}", host.lm.name, c.name, t.name); return; }
            t.grid = c.grid; t.door = c.grid.doors.get(in);
            passageTo(c, t, atA);
            t.halfWidth = GRID_PASSAGE;
        }
    }

    /** Its passage from the door of its map to its mouth, the door at its end A or B. */
    private void passageTo(Cavern c, Tunnel t, boolean atA) {
        Cavern end = new Cavern(c.name, c.style, List.of(), c.member, c.grid.doorX(t.door), c.grid.doorZ(t.door), c.depth, c.height);
        end.grid = c.grid; end.door = t.door;
        double[][] l = c.grid.passageLine(t.door, atA ? t.bx : t.ax, atA ? t.bz : t.az, atA);
        t.px = l[0]; t.pz = l[1]; t.ps = l[2];
        if (atA) { t.endA = end; t.ax = end.cx; t.az = end.cz; } else { t.endB = end; t.bx = end.cx; t.bz = end.cz; }
    }

    /** The way in to a drawn cave, in blocks: far enough to walk down to it, and no further. */
    private static final double WAY_IN = 100;
    /** Squares the size of which drawn caves are kept off each other by, in blocks, and how many lie between two. */
    private static final int LOT = 8, LOTS_APART = 3;
    private static long lot(double x, double z) { return (long) Math.floor(x / LOT) << 32 ^ ((long) Math.floor(z / LOT) & 0xFFFFFFFFL); }

    /**
     * A drawn cave lies by its mouths, wherever the map puts the cave (playtest 2026-12-10: "if its just to get to a
     * single entrance cave then it should not be too long", "its fine to move caves around if it makes the tunnels the
     * appropriate length"): the spot, clear of
     * other caves, with the door for each mouth that make its passages as long as they must be and no longer.
     */
    private void placeDrawn(Cavern c) {
        GridCave g = c.grid;
        List<Tunnel> in = new ArrayList<>();
        for (Tunnel t : host.tunnels) if (t.grid == g) in.add(t);
        if (in.isEmpty()) return;
        java.util.Set<Long> taken = new java.util.HashSet<>();
        for (GridCave o : host.grids) if (o != g) for (double[] q : o.squares(0)) take(taken, q[0], q[1], LOTS_APART);
        for (Tunnel o : host.tunnels) if (!in.contains(o)) for (int i = 0; i < o.px.length; i++) take(taken, o.px[i], o.pz[i], LOTS_APART);
        for (Cavern o : host.caverns) for (int i = 0; i < o.member.length; i++) if (o.member[i])
            for (int dx = 0; dx < host.lm.cell; dx += LOT) for (int dz = 0; dz < host.lm.cell; dz += LOT)
                take(taken, host.cx(i % host.lm.cols) - host.lm.cell / 2.0 + dx, host.cz(i / host.lm.cols) - host.lm.cell / 2.0 + dz, 1);
        List<double[]> room = g.squares(0);
        List<GridCave.Door> ds = g.doors;
        int n = in.size();
        double[][] mouth = new double[n][];
        for (int k = 0; k < n; k++) mouth[k] = in.get(k).endA != null ? new double[]{in.get(k).bx, in.get(k).bz} : new double[]{in.get(k).ax, in.get(k).az};
        record Spot(double cost, int dx, int dz, int[] doors) { }
        List<Spot> spots = new ArrayList<>();
        for (int d0 = 0; d0 < ds.size(); d0++) for (int d1 = 0; d1 < (n > 1 ? ds.size() : 1); d1++) {
            if (n > 1 && d0 == d1) continue;
            int[] use = n > 1 ? new int[]{d0, d1} : new int[]{d0};
            for (double far = 60; far < 900; far += 15) for (int a = 0; a < 48; a++) {
                int dx = (int) Math.round(mouth[0][0] + far * Math.cos(a * Math.PI / 24) - g.doorX(ds.get(d0)));
                int dz = (int) Math.round(mouth[0][1] + far * Math.sin(a * Math.PI / 24) - g.doorZ(ds.get(d0)));
                double cost = 0.02 * Math.hypot(dx, dz);
                for (int k = 0; k < n; k++) {
                    GridCave.Door d = ds.get(use[k]);
                    double need = WAY_IN + g.above(d) + 2 * in.get(k).climb, len = Math.hypot(g.doorX(d) + dx - mouth[k][0], g.doorZ(d) + dz - mouth[k][1]);
                    cost += len < need ? 5 * (need - len) : len - need;
                }
                spots.add(new Spot(cost, dx, dz, use));
            }
        }
        spots.sort(java.util.Comparator.comparingDouble(Spot::cost));
        search:
        for (Spot s : spots) {
            int wet = 0;
            for (double[] q : room) {
                if (taken.contains(lot(q[0] + s.dx, q[1] + s.dz))) continue search;
                int[] rc = host.lm.rowCol(q[0] + s.dx, q[1] + s.dz);
                if (rc == null || host.lm.cellAtRC(rc[0], rc[1]) == null || !host.lm.cellAtRC(rc[0], rc[1]).isLand()) wet++;
            }
            if (wet > room.size() / 4 && wet > wetNow(room)) continue;
            for (int k = 0; k < n; k++) {   // nor may its passages run into another cave
                GridCave.Door d = ds.get(s.doors[k]);
                double x = g.doorX(d) + s.dx, z = g.doorZ(d) + s.dz, len = Math.hypot(mouth[k][0] - x, mouth[k][1] - z);
                for (double q = 0; q < len - 60; q += LOT) if (taken.contains(lot(x + (mouth[k][0] - x) * q / len, z + (mouth[k][1] - z) * q / len))) continue search;
            }
            for (int k = 0; k < n; k++) if (cuts(g, ds.get(s.doors[k]), mouth[k][0] - s.dx, mouth[k][1] - s.dz)) continue search;
            GridCave at = g.moved(s.dx, s.dz);
            host.grids.set(host.grids.indexOf(g), at);
            c.grid = at; c.cx += s.dx; c.cz += s.dz;
            for (int k = 0; k < n; k++) {
                Tunnel t = in.get(k);
                t.grid = at; t.door = at.doors.get(s.doors[k]);
                passageTo(c, t, t.endA != null);
            }
            return;
        }
        CobbleRegions.LOG.warn("[Cobble Regions] {}: no room for {} by its mouths; left where the map has it", host.lm.name, c.name);
    }

    private static void take(java.util.Set<Long> taken, double x, double z, int by) {
        for (int dx = -by; dx <= by; dx++) for (int dz = -by; dz <= by; dz++) taken.add(lot(x + dx * LOT, z + dz * LOT));
    }

    /** How much of a cave, where the map has it, lies under water. */
    private int wetNow(List<double[]> room) {
        int wet = 0;
        for (double[] q : room) { int[] rc = host.lm.rowCol(q[0], q[1]); if (rc == null || host.lm.cellAtRC(rc[0], rc[1]) == null || !host.lm.cellAtRC(rc[0], rc[1]).isLand()) wet++; }
        return wet;
    }

    /** Whether a straight passage from a door to a mouth would run through the cave's own rooms, the door's floor or higher. */
    private static boolean cuts(GridCave g, GridCave.Door d, double mx, double mz) {
        double x = g.doorX(d), z = g.doorZ(d), len = Math.hypot(mx - x, mz - z);
        for (double[] q : g.squares(d.floor())) {
            double along = ((q[0] - x) * (mx - x) + (q[1] - z) * (mz - z)) / len, off = Math.abs((q[0] - x) * (mz - z) - (q[1] - z) * (mx - x)) / len;
            if (along > 20 && along < len && off < GRID_PASSAGE + 5) return true;
        }
        return false;
    }

    /**
     * C-24: a round cave's circle replaces its map tiles: round the middle of them, or as near to it as still has the
     * passage in come out on its shore.
     */
    void placeRound() {
        for (Cavern cv : host.caverns) {
            if (cv.round <= 0) continue;
            for (Tunnel t : host.tunnels) {
                int k = t.endA == cv ? 0 : t.endB == cv ? t.px.length - 1 : -1;
                if (k < 0) continue;
                cv.inX = t.px[k]; cv.inZ = t.pz[k];
                double dx = cv.cx - cv.inX, dz = cv.cz - cv.inZ, d = Math.hypot(dx, dz);
                if (d < 1) { dx = t.px[k] - t.px[k == 0 ? 1 : k - 1]; dz = t.pz[k] - t.pz[k == 0 ? 1 : k - 1]; d = Math.max(1e-6, Math.hypot(dx, dz)); }
                double in = cv.round - Caves.ROUND_SHORE;
                cv.cx = cv.inX + dx / d * in; cv.cz = cv.inZ + dz / d * in;
                break;
            }
            cv.tiles = 0;
            for (int r = 0; r < host.lm.rows; r++) for (int c = 0; c < host.lm.cols; c++) {
                double x0 = host.lm.originX + (double) c * host.lm.cell, z0 = host.lm.originZ + (double) r * host.lm.cell;
                double dx = Math.max(Math.max(x0 - cv.cx, 0), cv.cx - (x0 + host.lm.cell)), dz = Math.max(Math.max(z0 - cv.cz, 0), cv.cz - (z0 + host.lm.cell));
                boolean in = Math.hypot(dx, dz) < cv.round * 1.1;
                cv.member[r * host.lm.cols + c] = in;
                if (in) cv.tiles++;
            }
        }
    }

    /** Part of the constructor: the places file's "routes". */
    List<Places.RouteSpec> parseRoutes(JsonObject places, String placesName) {
        List<Places.RouteSpec> specs = new ArrayList<>();
        for (JsonElement e : arr(places, "routes")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "route" + host.roads.size());
            if (str(o, "kind", "road").equals("sea")) { // a Surf route: no road, only seabed waymarkers (gen/SeaRoutes)
                JsonArray pa = arr(o, "pts");
                if (pa.size() >= 2) {
                    double[][] q = new double[2][pa.size()];
                    for (int i = 0; i < pa.size(); i++) {
                        JsonArray rcq = pa.get(i).getAsJsonArray();
                        q[0][i] = host.lm.originX + rcq.get(1).getAsDouble() * host.lm.cell;
                        q[1][i] = host.lm.originZ + rcq.get(0).getAsDouble() * host.lm.cell;
                    }
                    host.seaRoutes.add(new SeaRoute(name, q[0], q[1]));
                }
                continue;
            }
            List<int[]> path = host.path(o, placesName + " route " + name);
            if (path.isEmpty()) continue;
            if (o.has("center")) {   // true, or "red" for the red-roofed Center
                host.centerRoutes.add(name);
                if ("red".equals(o.get("center").getAsString())) host.redCenters.add(name);
            }
            List<double[]> nodes = new ArrayList<>();
            List<Object> anchors = new ArrayList<>();
            // Lead into the town at each end, so the road meets its edge.
            Town startTown = host.routeWork.adjacentTown(path.get(0));
            if (startTown != null) { nodes.add(host.routeWork.edgePoint(path.get(0), startTown)); anchors.add(startTown); }
            Map<Integer, Double> sbs = new HashMap<>(), townSbs = new HashMap<>();
            for (JsonElement se : arr(o, "switchbacks")) {
                JsonObject so = se.getAsJsonObject();
                boolean toTown = so.has("town") && so.get("town").getAsBoolean();
                (toTown ? townSbs : sbs).put((int) num(so, "at", -1), num(so, "rise", 0));
            }
            // A steep climb out of the start town (the converter compares the town tile's level with the first tile's)
            Double startRise = townSbs.get(-1);
            boolean startDescent = false;
            if (startTown != null && startRise != null) {
                double[] e0 = nodes.get(nodes.size() - 1);
                startDescent = startRise > Math.hypot(host.cx(path.get(0)[1]) - e0[0], host.cz(path.get(0)[0]) - e0[1]) * DESCENT_STEEP;
                if (!startDescent) host.routeWork.addSwitchback(name, nodes, anchors, e0[0], e0[1], host.cx(path.get(0)[1]), host.cz(path.get(0)[0]), startRise);
            }
            for (int pi = 0; pi < path.size(); pi++) {
                int[] rc = path.get(pi);
                nodes.add(new double[]{host.cx(rc[1]), host.cz(rc[0])});
                Object own = host.owner[rc[0] * host.lm.cols + rc[1]];
                anchors.add("E".equals(host.tokens[rc[0] * host.lm.cols + rc[1]]) ? host.routeWork.tunnelAt(rc) : own instanceof Town ? own : null);
                if (host.owner[rc[0] * host.lm.cols + rc[1]] == null) host.owner[rc[0] * host.lm.cols + rc[1]] = name; // placeholder until Road exists
                Double rise = sbs.get(pi);
                if (rise != null && pi + 1 < path.size()) host.routeWork.addSwitchback(name, nodes, anchors, rc, path.get(pi + 1), rise);
            }
            Town endTown = host.routeWork.adjacentTown(path.get(path.size() - 1), startTown);
            if (endTown != null && !(path.size() == 1 && endTown == startTown)) {
                double[] e1 = host.routeWork.edgePoint(path.get(path.size() - 1), endTown);
                Double endRise = townSbs.get(path.size() - 1);   // and a steep climb into the end town
                double lx = host.cx(path.get(path.size() - 1)[1]), lz = host.cz(path.get(path.size() - 1)[0]);
                boolean endDescent = endRise != null && endRise > Math.hypot(e1[0] - lx, e1[1] - lz) * DESCENT_STEEP;
                if (endRise != null && !endDescent) host.routeWork.addSwitchback(name, nodes, anchors, lx, lz, e1[0], e1[1], endRise);
                nodes.add(e1); anchors.add(endTown);
                if (endDescent) host.routeWork.townDescent(name, nodes, anchors, endRise);
            }
            if (startDescent) {
                java.util.Collections.reverse(nodes); java.util.Collections.reverse(anchors);
                host.routeWork.townDescent(name, nodes, anchors, startRise);
                java.util.Collections.reverse(nodes); java.util.Collections.reverse(anchors);
            }
            // Routes are ROAD_NARROWING blocks narrower than the atlas widths (2 a side), never under MIN_ROAD_WIDTH.
            double width = Math.max(MIN_ROAD_WIDTH, num(o, "width", DEFAULT_ROAD_WIDTH) - ROAD_NARROWING);
            host.routeWork.avoidLakes(name, nodes, anchors, width / 2);
            Places.RouteSpec spec = host.new RouteSpec(name, width / 2, str(o, "surface", null), nodes, anchors);
            spec.bridge = o.has("bridge") && o.get("bridge").isJsonPrimitive() && o.get("bridge").getAsBoolean();
            Road road = spec.build();
            host.roads.add(road);
            specs.add(spec);
            for (int[] rc : path) if (name.equals(host.owner[rc[0] * host.lm.cols + rc[1]])) host.owner[rc[0] * host.lm.cols + rc[1]] = road;
        }
        return specs;
    }

    /** Part of the constructor: the places file's "waterfalls": each with the levelled shelf its stream runs off. */
    void parseWaterfalls(JsonObject places) {
        for (JsonElement e : arr(places, "waterfalls")) {
            JsonObject o = e.getAsJsonObject();
            Waterfall w = new Waterfall(str(o, "name", "Waterfall"), (int) Math.floor(host.lm.originX + num(o, "x", 0)),
                    (int) Math.floor(host.lm.originZ + num(o, "z", 0)), host.seaLevel() + (int) num(o, "height", 30) + 1);
            List<double[]> cs = new ArrayList<>();
            for (JsonElement ce : arr(o, "shelf")) {
                JsonArray ca = ce.getAsJsonArray();
                cs.add(new double[]{w.x() + ca.get(0).getAsDouble(), w.z() + ca.get(1).getAsDouble(), ca.get(2).getAsDouble()});
            }
            if (cs.isEmpty()) continue;
            LandPad pad = new LandPad(w.name(), cs.toArray(new double[0][]), num(o, "blend", 32));
            host.landPads.add(pad);
            host.padHeights.put(pad.group, w.top());
            host.waterfalls.add(w);
        }
    }

    /** Part of the constructor: the places file's "craters" ("floor" and "pool": [x, z, radius] in blocks). */
    void parseCraters(JsonObject places) {
        for (JsonElement e : arr(places, "craters")) {
            JsonObject o = e.getAsJsonObject();
            JsonArray f = o.getAsJsonArray("floor"), p = o.getAsJsonArray("pool");
            host.craters.add(new Crater(str(o, "name", "Crater"), host.lm.originX + f.get(0).getAsDouble(), host.lm.originZ + f.get(1).getAsDouble(), f.get(2).getAsDouble(),
                    host.lm.originX + p.get(0).getAsDouble(), host.lm.originZ + p.get(1).getAsDouble(), p.get(2).getAsDouble(), host.seaLevel()));
        }
    }

    /** Part of the constructor: the places file's "landmarks". */
    void parseLandmarks(JsonObject places, String placesName) {
        for (JsonElement e : arr(places, "landmarks")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "landmark" + host.landmarks.size());
            JsonArray cells = arr(o, "cells");
            if (cells.isEmpty() || !o.has("structure") || o.get("structure").isJsonNull()) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} needs cells and a structure; skipped", placesName, name);
                continue;
            }
            int[] rc = host.rc(cells.get(0), placesName + " landmark " + name);
            String anchor = str(o, "anchor", null);
            double ox = 0, oz = 0; // optional offset in blocks from the cell centre
            if (o.has("offset")) { JsonArray of = o.getAsJsonArray("offset"); ox = of.get(0).getAsDouble(); oz = of.get(1).getAsDouble(); }
            double lx = host.cx(rc[1]) + ox, lz = host.cz(rc[0]) + oz;
            if (o.has("roadside") && o.get("roadside").isJsonPrimitive()) {
                // T-44: it stands beside its route, where RoutePads.planRoadside finds a site once the terrain is known; its
                // map tile only says near where, so it is left free
                JsonArray fp = o.has("footprint") ? o.getAsJsonArray("footprint") : null;
                host.roadsides.add(new Roadside(name, options(o.get("structure")), o.get("roadside").getAsString(), lx, lz,
                        fp != null ? fp.get(0).getAsDouble() : 16, fp != null ? fp.get(1).getAsDouble() : 16, (int) num(o, "depth", 0), str(o, "front", "N")));
                for (JsonElement c : cells) { int[] x = host.rc(c, name); if ("L".equals(host.tokens[x[0] * host.lm.cols + x[1]])) host.tokens[x[0] * host.lm.cols + x[1]] = "."; }
                continue;
            }
            {   // A land landmark whose spot falls in a lake stands on the nearest dry shore instead (L-03)
                double reach = o.has("pad") && o.get("pad").isJsonObject() ? num(o.getAsJsonObject("pad"), "radius", 24) : 16;
                double[] shore = host.routeWork.landmarkShore(name, options(o.get("structure")), anchor, lx, lz, reach);
                if (shore != null) { lx = shore[0]; lz = shore[1]; }
            }
            LandPad pad = null;
            if (o.has("pad") && o.get("pad").isJsonObject()) {
                JsonObject po = o.getAsJsonObject("pad");
                List<double[]> cs = new ArrayList<>();
                if (po.has("circles")) for (JsonElement ce : po.getAsJsonArray("circles")) {
                    JsonArray ca = ce.getAsJsonArray();
                    cs.add(new double[]{lx + ca.get(0).getAsDouble(), lz + ca.get(1).getAsDouble(), ca.get(2).getAsDouble()});
                } else cs.add(new double[]{lx, lz, num(po, "radius", 24)});
                pad = new LandPad(str(po, "group", name), cs.toArray(new double[0][]), Math.max(4, num(po, "blend", 24)));
                host.landPads.add(pad);
                // A fixed pad height ("y": first air block), e.g. a seabed hollowed to a set depth under a sea structure.
                if (po.has("y")) host.padHeights.put(pad.group, (int) num(po, "y", host.seaLevel()));
                if (anchor == null) anchor = "pad";
            }
            int rotation = switch (str(o, "rotation", "").toLowerCase(java.util.Locale.ROOT)) {
                case "none" -> 0; case "clockwise_90" -> 1; case "clockwise_180" -> 2; case "counterclockwise_90" -> 3; default -> -1;
            };
            if (anchor != null && !List.of("ground", "seabed", "underwater", "sea", "buried", "pad", "entrance").contains(anchor)) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} has unknown anchor {}; using the structure's own height", placesName, name, anchor);
                anchor = null;
            }
            if ("pad".equals(anchor) && pad == null) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} has anchor pad but no pad; using ground", placesName, name);
                anchor = "ground";
            }
            Landmark l = new Landmark(name, lx, lz, options(o.get("structure")), strings(o, "allow"),
                    anchor, (int) num(o, "depth", 0), strings(o, "without"), o.has("centre") && o.get("centre").getAsBoolean(), pad, rotation);
            host.landmarks.add(l);
            for (JsonElement c : cells) { int[] x = host.rc(c, name); host.owner[x[0] * host.lm.cols + x[1]] = l; }
        }
    }

    /** Part of the constructor: the places file's "ports". */
    void parsePorts(JsonObject places, String placesName) {
        for (JsonElement e : arr(places, "ports")) {   // gen/PortDecorator builds these
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "port" + host.ports.size());
            String side = str(o, "side", "S").toUpperCase(java.util.Locale.ROOT);
            if (!o.has("cell") || !"NSEW".contains(side) || side.length() != 1) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: port {} needs a cell and a side (N, S, E or W); skipped", placesName, name);
                continue;
            }
            int[] rc = host.rc(o.get("cell"), placesName + " port " + name);
            int dx = side.equals("E") ? 1 : side.equals("W") ? -1 : 0, dz = side.equals("S") ? 1 : side.equals("N") ? -1 : 0;
            host.ports.add(new Port(name, str(o, "town", null), host.cx(rc[1]), host.cz(rc[0]), dx, dz,
                    !o.has("pier") || o.get("pier").getAsBoolean(), lighthouseOf(o),
                    o.has("boat") && o.get("boat").getAsBoolean()));
        }
    }

    static String lighthouseOf(JsonObject o) {
        if (!o.has("lighthouse") || o.get("lighthouse").isJsonNull()) return null;
        var e = o.get("lighthouse").getAsJsonPrimitive();
        if (e.isBoolean()) return e.getAsBoolean() ? "head" : null;
        String v = e.getAsString().toUpperCase(java.util.Locale.ROOT);
        return v.length() == 1 && "NSEW".contains(v) ? v : "head";
    }
}
