package dev.cobbleregions.gen;

import dev.cobbleregions.world.Pad;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.cobbleregions.gen.Cities.*;

/**
 * Part of {@link Cities}: planning a city from the map. Fits the build over the town's tiles, turns it so its exits face
 * the routes the atlas brings in, joins those routes to the exits, and places the story buildings on their plots or
 * beside the city. Runs once per places file, before any chunk.
 */
final class CityPlanner {

    private CityPlanner() {}

    /** Distance out from the city edge to the middle of a building standing beside an exit (past the lane and verge). */
    static final double LANE_AND_ROW = 10;

    static Rotation inverse(Rotation r) {
        return switch (r) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> r;
        };
    }

    private static Direction sideDir(char side) {
        return switch (side) { case 'N' -> Direction.NORTH; case 'S' -> Direction.SOUTH; case 'W' -> Direction.WEST; default -> Direction.EAST; };
    }

    private static final Pattern NUM = Pattern.compile("(\\d+)\\s*(?:[\\u2013\\-]\\s*(\\d+))?");

    /** Route numbers a name covers: "Route 5-6" -> 5, 6; "Route 34 / Ilex" -> 34. */
    static Set<Integer> routeNumbers(String name) {
        Set<Integer> out = new java.util.HashSet<>();
        Matcher m = NUM.matcher(name);
        while (m.find()) {
            int a = Integer.parseInt(m.group(1));
            int b = m.group(2) == null ? a : Integer.parseInt(m.group(2));
            for (int i = Math.min(a, b); i <= Math.max(a, b) && i - Math.min(a, b) < 20; i++) out.add(i);
        }
        return out;
    }

    /** Which side of the town footprint (N/E/S/W) a point lies on. */
    private static Direction sideOf(double cx, double cz, double x, double z) {
        double dx = x - cx, dz = z - cz;
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /**
     * Plans every city town of a places file and joins its routes to the city exits. Returns the plans; towns whose city
     * isn't packaged keep their village.
     */
    public static List<Plan> planAll(Places p) {
        List<Plan> out = new ArrayList<>();
        for (Town t : p.towns) {
            if (t.city == null || t.onWater) continue;
            Meta m = meta(t.city);
            if (m == null) { CobbleRegions.LOG.warn("[Cobble Regions] {}: no packaged city '{}'; it gets a village", t.name, t.city); continue; }
            try {
                Plan pl = plan(p, t, m);
                out.add(pl);
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] {}: could not plan the city {}; it gets a village", t.name, t.city, e);
            }
        }
        return out;
    }

    private static Plan plan(Places p, Town t, Meta m) {
        var lm = p.lm;
        int r0 = Integer.MAX_VALUE, r1 = Integer.MIN_VALUE, c0 = Integer.MAX_VALUE, c1 = Integer.MIN_VALUE;
        for (int[] rc : t.cells) { r0 = Math.min(r0, rc[0]); r1 = Math.max(r1, rc[0]); c0 = Math.min(c0, rc[1]); c1 = Math.max(c1, rc[1]); }
        double fx0 = lm.originX + (double) c0 * lm.cell, fx1 = lm.originX + (double) (c1 + 1) * lm.cell;
        double fz0 = lm.originZ + (double) r0 * lm.cell, fz1 = lm.originZ + (double) (r1 + 1) * lm.cell;
        double cx = (fx0 + fx1) / 2, cz = (fz0 + fz1) / 2;
        if (m.sx > fx1 - fx0 + 16 || m.sz > fz1 - fz0 + 16)
            CobbleRegions.LOG.warn("[Cobble Regions] {}: city {} ({}x{}) is larger than its tiles ({}x{})", t.name, m.city, m.sx, m.sz, (int) (fx1 - fx0), (int) (fz1 - fz0));

        // Route ends at this town and the side of the footprint each arrives on.
        List<Object[]> ends = new ArrayList<>(); // {road, end index, x, z, side}
        for (Road r : p.roads) for (int end = 0; end < 2; end++) {
            if ((end == 0 ? r.startTown() : r.endTown()) != t) continue;
            double[] e = r.at(end == 0 ? 0 : r.length());
            ends.add(new Object[]{r, end, e[0], e[1], sideOf(cx, cz, e[0], e[1])});
        }
        // The turn that puts the most exits on the sides the routes arrive on (route names break ties); unturned first.
        Rotation best = Rotation.NONE;
        double bestScore = -1;
        for (Rotation rot : new Rotation[]{Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90}) {
            double score = 0;
            for (Object[] e : ends) {
                Road r = (Road) e[0];
                double one = 0;
                for (Entry en : m.entries) {
                    if (en.route().contains("(sea)")) continue;
                    if (rot.rotate(sideDir(en.side())) != e[4]) continue;
                    double v = 2;
                    Set<Integer> a = routeNumbers(en.route()), b = routeNumbers(r.name);
                    a.retainAll(b);
                    if (!a.isEmpty()) v += 1;
                    one = Math.max(one, v);
                }
                score += one;
            }
            if (score > bestScore + 1e-9) { bestScore = score; best = rot; }
        }
        // Origin: the turned template centred on the footprint.
        int w = best == Rotation.CLOCKWISE_90 || best == Rotation.COUNTERCLOCKWISE_90 ? m.sz : m.sx;
        int d = best == Rotation.CLOCKWISE_90 || best == Rotation.COUNTERCLOCKWISE_90 ? m.sx : m.sz;
        int wantMinX = (int) Math.floor(cx - w / 2.0), wantMinZ = (int) Math.floor(cz - d / 2.0);
        BlockPos a = StructureTemplate.transform(BlockPos.ZERO, Mirror.NONE, best, BlockPos.ZERO);
        BlockPos b = StructureTemplate.transform(new BlockPos(m.sx - 1, 0, m.sz - 1), Mirror.NONE, best, BlockPos.ZERO);
        int ox = wantMinX - Math.min(a.getX(), b.getX()), oz = wantMinZ - Math.min(a.getZ(), b.getZ());
        Plan pl = new Plan(p, t, m, best, ox, oz);

        // Exits in world coordinates.
        for (Entry en : m.entries) {
            double mid = (en.from() + en.to()) / 2.0;
            double[] mouth, inner;
            int[] corridor;
            switch (en.side()) {
                case 'N' -> { mouth = pl.point(mid, 0); inner = pl.point(mid, en.depth()); corridor = en.depth() > 0 ? pl.box(en.from(), 0, en.to() - en.from(), en.depth()) : null; }
                case 'S' -> { mouth = pl.point(mid, m.sz); inner = pl.point(mid, m.sz - en.depth()); corridor = en.depth() > 0 ? pl.box(en.from(), m.sz - en.depth(), en.to() - en.from(), en.depth()) : null; }
                case 'W' -> { mouth = pl.point(0, mid); inner = pl.point(en.depth(), mid); corridor = en.depth() > 0 ? pl.box(0, en.from(), en.depth(), en.to() - en.from()) : null; }
                default -> { mouth = pl.point(m.sx, mid); inner = pl.point(m.sx - en.depth(), mid); corridor = en.depth() > 0 ? pl.box(m.sx - en.depth(), en.from(), en.depth(), en.to() - en.from()) : null; }
            }
            if (en.depth() > (en.side() == 'N' || en.side() == 'S' ? m.sz : m.sx) / 3) corridor = null; // a sea exit or a bad read
            pl.exits.add(new Exit(en, mouth[0], mouth[1], inner[0], inner[1], best.rotate(sideDir(en.side())), corridor));
        }
        // Join each route end to its exit: same side first, then the route number, then the nearest.
        p.connectCity(t, (r, e) -> {
            Exit bx = null;
            double bs = Double.MAX_VALUE;
            Direction side = sideOf(cx, cz, e[0], e[1]);
            for (Exit x : pl.exits) {
                if (x.entry.route().contains("(sea)")) continue;
                Set<Integer> na = routeNumbers(x.entry.route());
                na.retainAll(routeNumbers(r.name));
                double s = Math.hypot(x.mouthX - e[0], x.mouthZ - e[1]) + (x.out == side ? 0 : 400) + (na.isEmpty() ? 150 : 0);
                if (s < bs) { bs = s; bx = x; }
            }
            if (bx == null) return null;
            if (bx.road == null) bx.road = r;
            bx.roads.add(r);
            return new double[]{bx.mouthX, bx.mouthZ};
        });

        // The flat ground is the build's own box (rounded and blended into the terrain), not the town's whole tile square.
        p.setTownMask(t, List.of(new int[]{pl.minX, pl.minZ, pl.maxX, pl.maxZ}), true);
        t.buildBox = new int[]{pl.minX, pl.minZ, pl.maxX, pl.maxZ};
        t.harbour = pl::harbourDistance;
        // Gatehouse lots: known before any terrain is shaped, so the ground under them is levelled with the road.
        for (Exit x : pl.exits) {
            Pad gp = SuburbBand.planGate(pl, x);
            if (gp != null) pl.gatePads.put(x, gp);
        }
        // Gym plot, reserved plots, Pokemon Center and Mart spots.
        for (int[] rv : m.reserved) pl.reserved.add(pl.box(rv[0], rv[1], rv[2], rv[3]));
        if (m.gymPlot != null) {
            int[] g = m.gymPlot;
            double[] c = pl.point(g[0] + g[2] / 2.0, g[1] + g[3] / 2.0);
            pl.gymX = (int) Math.floor(c[0]); pl.gymZ = (int) Math.floor(c[1]);
            pl.gymBox = pl.box(g[0], g[1], g[2], g[3]);
            pl.gymRotation = Rotation.values()[((m.gymRotation % 360 + 360) % 360) / 90].getRotated(best);
        }
        if (m.centerPlot != null) pl.centerBox = pl.box(m.centerPlot[0], m.centerPlot[1], m.centerPlot[2], m.centerPlot[3]);
        if (m.door != null) {
            Direction out = best.rotate(sideDir(m.doorSide));
            Direction along = out.getClockWise();
            int[] dw = pl.block(m.door[0], m.door[2]);
            List<int[]> spots = new ArrayList<>();
            for (int o : new int[]{1, 2, 3}) for (int sd : new int[]{2, -2, 3, -3, 4, -4}) {
                int x = dw[0] + out.getStepX() * o + along.getStepX() * sd, z = dw[1] + out.getStepZ() * o + along.getStepZ() * sd;
                spots.add(new int[]{x, z, out.get2DDataValue() == 2 ? 0 : out == Direction.EAST ? 1 : out == Direction.SOUTH ? 2 : 3, m.door[1]});
            }
            pl.centerSpots = spots.toArray(new int[0][]);
            t.centerSpots = null; // set per world (the street level is needed): see centerSpots()
        }
        // No gym plot / no Mart in the build: they stand in the suburb band beside the first route exit, either side of the road.
        Exit first = null;
        for (Exit x : pl.exits) if (x.road != null) { first = x; break; }
        if (first == null && !pl.exits.isEmpty()) first = pl.exits.get(0);
        for (int k = 0; k < 2; k++) {
            boolean gym = k == 0;
            if (gym ? m.gymPlot != null || !t.hasGym : !m.martPlots.isEmpty()) continue;
            int side = gym ? 1 : -1, half = gym ? 28 : 14;
            int gx, gz;
            if (first != null) {
                Direction along = first.out.getClockWise();
                double out = LANE_AND_ROW + half;
                gx = (int) Math.floor(first.mouthX + first.out.getStepX() * out + along.getStepX() * side * (half + 10));
                gz = (int) Math.floor(first.mouthZ + first.out.getStepZ() * out + along.getStepZ() * side * (half + 10));
            } else { gx = pl.maxX + 40; gz = (pl.minZ + pl.maxZ) / 2 + side * 40; }
            if (gym) pl.outsideGym = new int[]{gx, gz}; else pl.outsideMart = new int[]{gx, gz};
            pl.bandReserved.add(new int[]{gx - half - 2, gz - half - 2, gx + half + 2, gz + half + 2});
        }
        planBuildings(pl, t, m, best, first);
        if (!pl.bandReserved.isEmpty()) { // their ground is levelled with the city's
            List<int[]> mk = new ArrayList<>();
            mk.add(new int[]{pl.minX, pl.minZ, pl.maxX, pl.maxZ});
            mk.addAll(pl.bandReserved);
            p.setTownMask(t, mk, true);
        }
        for (int[] mp : m.martPlots) { int[] bx = pl.box(mp[0], mp[1], mp[2], mp[3]); pl.martBoxes.add(new int[]{bx[0], bx[1], bx[2], bx[3], mp[4]}); }
        for (int[] s : m.merchants) { int[] wpos = pl.block(s[0], s[2]); pl.merchants.add(new int[]{wpos[0], wpos[1], s[1], 0}); }
        if (m.nurse != null) { int[] wpos = pl.block(m.nurse[0], m.nurse[2]); pl.merchants.add(new int[]{wpos[0], wpos[1], m.nurse[1], 1}); }
        // The flattening follows the city's outline: the tiles left out (droppedTiles) blend back into the land.
        {
            boolean[][] dr = CityBuild.droppedTiles(pl);
            if (dr.length > 0) {
                List<int[]> mk = new ArrayList<>(pl.bandReserved);
                int nx = dr.length, nz = dr[0].length;
                for (int j = 0; j < nz; j++) {
                    int i = 0;
                    while (i < nx) {
                        if (dr[i][j]) { i++; continue; }
                        int i0 = i;
                        while (i < nx && !dr[i][j]) i++;
                        int[] ta = pl.box(i0 * 16, j * 16, Math.min(16, m.sx - i0 * 16), Math.min(16, m.sz - j * 16));
                        int[] tb = pl.box((i - 1) * 16, j * 16, Math.min(16, m.sx - (i - 1) * 16), Math.min(16, m.sz - j * 16));
                        mk.add(new int[]{Math.min(ta[0], tb[0]), Math.min(ta[1], tb[1]), Math.max(ta[2], tb[2]), Math.max(ta[3], tb[3])});
                    }
                }
                // ... and the suburb band's perimeter lane round it (rings 1-6): the lane is always on the city's level
                // ground, so the land beside the build can never rise over it (Saffron's north-west lane had gaps).
                mk.add(new int[]{pl.minX - 7, pl.minZ - 7, pl.maxX + 7, pl.maxZ + 7});
                p.setTownMask(t, mk, true);
            }
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: city {} at {} {} .. {} {}, turned {}, exits {}", t.name, m.city, pl.minX, pl.minZ, pl.maxX, pl.maxZ, best,
                pl.exits.stream().map(x -> x.entry.route() + " " + x.out.getName() + " <- " + x.roads.stream().map(r -> r.name).toList()).toList());
        return pl;
    }

    /**
     * The town's buildings other than its gym (its story buildings and TOWN_BUILDINGS): each goes on the special plot whose
     * structure names it, turned with the plot's layout turn and the city (the CCS buildings face north unturned, like
     * the layout's own pieces). One too big for its plot, or with no plot of its own, stands in the suburb band beside a
     * route exit, on ground levelled with the city.
     */
    private static void planBuildings(Plan pl, Town t, Meta m, Rotation cityRot, Exit firstExit) {
        java.util.Set<Special> taken = new java.util.HashSet<>();
        int outside = 0;
        for (int idx = t.hasGym ? 1 : 0; idx < t.inserts.size(); idx++) {
            List<String> options = t.inserts.get(idx);
            int[] fp = null;
            for (String o : options) { fp = FOOTPRINTS.get(o); if (fp != null) break; }
            int fw = fp == null ? DEFAULT_FOOTPRINT : fp[0], fd = fp == null ? DEFAULT_FOOTPRINT : fp[1];
            Special sp = null;
            for (Special s : m.specials) if (!taken.contains(s) && options.contains(s.structure())) { sp = s; break; }
            String what = String.join("|", options);
            if (sp != null) {
                taken.add(sp);
                int[] g = sp.plot();
                int base = ((sp.rotation() % 360 + 360) % 360) / 90;
                int chosen = -1;
                for (int k : new int[]{0, 2, 1, 3}) { // the layout's turn, else half a turn, else a quarter
                    int r = (base + k) % 4;
                    int w = r % 2 == 0 ? fw : fd, d = r % 2 == 0 ? fd : fw;
                    if (w <= g[2] + 4 && d <= g[3] + 4) { chosen = r; break; }
                }
                if (chosen >= 0) {
                    double[] c = pl.point(g[0] + g[2] / 2.0, g[1] + g[3] / 2.0);
                    Rotation rot = Rotation.values()[chosen].getRotated(cityRot);
                    int[] box = pl.box(g[0] - 2, g[1] - 2, g[2] + 4, g[3] + 4);
                    pl.buildings.add(new Building(options, t.name + ": " + sp.name(), (int) Math.floor(c[0]), (int) Math.floor(c[1]), rot.ordinal(), true, box));
                    CobbleRegions.LOG.info("[Cobble Regions] {}: {} on the {} plot ({}), turned {}", t.name, what, sp.name(), sp.id(), rot);
                    continue;
                }
                CobbleRegions.LOG.info("[Cobble Regions] {}: {} ({}x{}) is too big for the {} plot ({}x{}); it stands beside the city", t.name, what, fw, fd, sp.name(), g[2], g[3]);
            }
            int[] spot = outsideSpot(pl, Math.max(fw, fd) / 2 + 1, outside++, firstExit);
            int half = Math.max(fw, fd) / 2 + 1;
            pl.bandReserved.add(new int[]{spot[0] - half - 2, spot[1] - half - 2, spot[0] + half + 2, spot[1] + half + 2});
            pl.buildings.add(new Building(options, t.name + ": " + what, spot[0], spot[1], -1, false,
                    new int[]{spot[0] - half, spot[1] - half, spot[0] + half, spot[1] + half}));
            CobbleRegions.LOG.info("[Cobble Regions] {}: {} stands beside the city at {} {}", t.name, what, spot[0], spot[1]);
        }
    }

    /** Free band ground beside a route exit (either side of the road, then further out) for a building half blocks across. */
    private static int[] outsideSpot(Plan pl, int half, int n, Exit firstExit) {
        List<Exit> exits = new ArrayList<>();
        for (Exit x : pl.exits) if (x.road != null && x != firstExit) exits.add(x);
        if (firstExit != null) exits.add(firstExit); // the gym's and Mart's exit last
        for (Exit x : pl.exits) if (!exits.contains(x) && !x.entry.route().contains("(sea)")) exits.add(x);
        int[] fallback = null;
        for (int ring = 0; ring < 4; ring++) {
            for (int e = 0; e < exits.size(); e++) {
                Exit x = exits.get((e + n) % exits.size());
                Direction along = x.out.getClockWise();
                for (int side : new int[]{1, -1}) {
                    double out = LANE_AND_ROW + half + ring * (2.0 * half + 12);
                    int gx = (int) Math.floor(x.mouthX + x.out.getStepX() * out + along.getStepX() * side * (half + 10));
                    int gz = (int) Math.floor(x.mouthZ + x.out.getStepZ() * out + along.getStepZ() * side * (half + 10));
                    if (fallback == null) fallback = new int[]{gx, gz};
                    int[] b = {gx - half - 3, gz - half - 3, gx + half + 3, gz + half + 3};
                    boolean clear = !(b[2] >= pl.minX && b[0] <= pl.maxX && b[3] >= pl.minZ && b[1] <= pl.maxZ);
                    for (int[] o : pl.bandReserved) if (clear && b[2] >= o[0] && b[0] <= o[2] && b[3] >= o[1] && b[1] <= o[3]) clear = false;
                    if (clear && pl.places.roadDistance(gx, gz, half * 2 + 8) < half * 1.42 + 3) clear = false;
                    if (clear) return new int[]{gx, gz};
                }
            }
        }
        return fallback != null ? fallback : new int[]{pl.maxX + 40 + half, (pl.minZ + pl.maxZ) / 2};
    }

    /** Waystone spots beside the Pokemon Center: {x, z, facing, door y in world}, once the street level is known. */
    public static void fillCenterSpots(Plan pl) {
        if (pl.centerSpots == null || pl.town.centerSpots != null) return;
        int y = pl.streetY() - 1;
        int[][] s = new int[pl.centerSpots.length][];
        for (int i = 0; i < s.length; i++) { int[] c = pl.centerSpots[i]; s[i] = new int[]{c[0], c[1], c[2], y + c[3]}; }
        pl.town.centerSpots = s;
    }
}
