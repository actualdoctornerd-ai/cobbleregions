package dev.cobbleregions.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The caves drawn as maps, block by block: no way through where the map has none, and everything on the map in reach. */
class GridCaveTest {
    private static final String[] MAPS = {"oreburgh_gate", "mt_moon", "rock_tunnel", "victory_road_kanto", "victory_road_hoenn", "rusturf", "union_cave", "ice_path", "ravaged_path", "coronet_211", "coronet_208", "victory_road_sinnoh",
            "granite_cave", "scorched_slab", "slowpoke_well", "meteor_falls", "fiery_path", "shoal_cave", "cerulean_cave", "seafoam_islands", "tohjo_falls", "dark_cave", "wayward_cave", "iron_island", "maniac_tunnel", "mt_mortar", "mt_silver", "whirl_islands", "mt_coronet"};

    static List<String> maps() { return List.of(MAPS); }

    private GridCave cave(String map) {
        GridCave g = GridCave.load(map, "stone", map, 0, 0, true);
        g.base = 0;
        return g;
    }

    private static boolean open(GridCave g, int x, int y, int z) { return g.at(x, y, z) >= GridCave.AIR; }

    /** Every block a player can stand, swim or climb to from the first door: steps of one block, drops of any height. */
    private Set<Long> reach(GridCave g, boolean swim) {
        GridCave.Door d = g.doors.get(0);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        int[] start = {(int) g.doorX(d), g.doorY(d), (int) g.doorZ(d)};
        q.add(start); seen.add(key(start));
        while (!q.isEmpty()) {
            int[] p = q.poll();
            if (swim && g.at(p[0], p[1], p[2]) == GridCave.WATER) for (int up : new int[]{1, -1}) {   // up a waterfall, or under water
                int[] n = {p[0], p[1] + up, p[2]};
                if (open(g, n[0], n[1], n[2]) && (up > 0 || g.at(n[0], n[1], n[2]) == GridCave.WATER) && seen.add(key(n))) q.add(n);
            }
            for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int up = 1; up >= -1; up--) {
                int x = p[0] + e[0], y = p[1] + up, z = p[2] + e[1];
                if (!open(g, x, y, z) || !open(g, x, y + 1, z) || up > 0 && !open(g, p[0], p[1] + 2, p[2])) continue;
                boolean wet = g.at(x, y, z) == GridCave.WATER;
                if (wet && !swim) continue;
                if (!wet && g.at(x, y - 1, z) >= GridCave.AIR && !(swim && g.at(x, y - 1, z) == GridCave.WATER)) continue;
                int[] n = {x, y, z};
                if (seen.add(key(n))) q.add(n);
            }
        }
        return seen;
    }
    private static long key(int[] p) { return ((long) (p[0] + 4096) << 40) | ((long) (p[1] + 512) << 24) | (p[2] + 4096); }

    @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.MethodSource("maps")
    void everythingIsInReach(String map) {
        {
            GridCave g = cave(map);
            Set<Long> wet = reach(g, true);
            for (GridCave.Door b : g.doors) assertTrue(wet.contains(key(new int[]{(int) g.doorX(b), g.doorY(b), (int) g.doorZ(b)})), map + ": no way from door to door");
            int floor = 0;
            List<String> lost = new ArrayList<>();
            for (int z = g.z0; z < g.z0 + g.depth(); z++) for (int x = g.x0; x < g.x0 + g.width(); x++) for (GridCave.Span s : g.spans(x, z)) {
                if (s.rock()) continue;   // the top of a boulder or rock mass
                floor++;
                if (s.hi() - Math.max(s.lo(), s.water()) >= 2 && !wet.contains(key(new int[]{x, s.lo(), z})) && !wet.contains(key(new int[]{x, s.water(), z}))) lost.add("floor " + s.floor() + " square " + (x - g.x0) / g.cell + " " + (z - g.z0) / g.cell);
            }
            assertTrue(lost.size() < floor * 0.03, map + ": out of reach: " + lost.size() + " of " + floor + " " + lost.stream().collect(java.util.stream.Collectors.groupingBy(q -> q, java.util.TreeMap::new, java.util.stream.Collectors.counting())));
            for (GridCave.Spot i : g.items) assertTrue(java.util.Arrays.stream(g.spans(i.x(), i.z())).anyMatch(s -> s.floor() == i.floor() && wet.contains(key(new int[]{i.x(), s.lo(), i.z()}))), map + ": chest at " + i);
        }
    }

    /** Floors join only by ramps: no opening of one floor stands within 2 blocks of another's. */
    @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.MethodSource("maps")
    void floorsStayApart(String map) {
        {
            GridCave g = cave(map);
            for (int z = g.z0; z < g.z0 + g.depth(); z++) for (int x = g.x0; x < g.x0 + g.width(); x++) for (GridCave.Span a : g.spans(x, z)) if (!a.ramp()) {
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (GridCave.Span b : g.spans(x + dx, z + dz))
                    assertTrue(b.ramp() || b.floor() <= a.floor() || b.lo() - a.hi() >= 2, map + ": floors " + a.floor() + " and " + b.floor() + " meet at " + x + " " + z);
            }
        }
    }

    /** Rooms the map keeps apart on a floor are apart in the cave: no wall worn through. */
    @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.MethodSource("maps")
    void roomsStayApart(String map) {
        {
            GridCave g = cave(map);
            for (int f = 0; f < g.floors(); f++) {
                int[][] room = new int[g.h][g.w];   // the map's rooms, numbered
                int rooms = 0;
                for (int cz = 0; cz < g.h; cz++) for (int cx = 0; cx < g.w; cx++) if (g.square(f, cx, cz) != '#' && room[cz][cx] == 0) {
                    rooms++;
                    ArrayDeque<int[]> q = new ArrayDeque<>(List.of(new int[]{cx, cz}));
                    room[cz][cx] = rooms;
                    while (!q.isEmpty()) {
                        int[] c = q.poll();
                        for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            int x = c[0] + e[0], z = c[1] + e[1];
                            if (x >= 0 && z >= 0 && x < g.w && z < g.h && g.square(f, x, z) != '#' && room[z][x] == 0) { room[z][x] = rooms; q.add(new int[]{x, z}); }
                        }
                    }
                }
                int W = g.width(), H = g.depth();
                boolean[] open = new boolean[W * H], seen = new boolean[W * H];
                for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) for (GridCave.Span s : g.spans(g.x0 + x, g.z0 + z)) if (s.floor() == f && !s.ramp()) open[z * W + x] = true;
                Set<Integer> found = new HashSet<>();
                for (int i = 0; i < W * H; i++) if (open[i] && !seen[i]) {
                    Set<Integer> in = new HashSet<>();
                    ArrayDeque<Integer> q = new ArrayDeque<>(List.of(i));
                    seen[i] = true;
                    while (!q.isEmpty()) {
                        int k = q.poll(), r = room[k / W / g.cell][k % W / g.cell];
                        if (r != 0) in.add(r);
                        for (int n : new int[]{k - 1, k + 1, k - W, k + W}) if (n >= 0 && n < W * H && open[n] && !seen[n]) { seen[n] = true; q.add(n); }
                    }
                    assertTrue(in.size() < 2, map + " floor " + f + ": rooms run together near " + i % W / g.cell + " " + i / W / g.cell + " " + in);
                    found.addAll(in);
                }
                assertEquals(rooms, found.size(), map + " floor " + f + ": rooms missing");
            }
        }
    }

    /** No pool stands over the ground beside it: its water meets rock, or ground as high, or falls into a pool. */
    @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.MethodSource("maps")
    void poolsHaveShores(String map) {
        GridCave g = cave(map);
        java.util.TreeMap<String, Integer> bare = new java.util.TreeMap<>();
        for (int z = g.z0; z < g.z0 + g.depth(); z++) for (int x = g.x0; x < g.x0 + g.width(); x++) for (GridCave.Span s : g.spans(x, z)) {
            if (s.water() <= s.lo()) continue;
            int low = s.water();
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (GridCave.Span n : g.spans(x + dx, z + dz)) if (n.floor() == s.floor() && n.water() > n.lo()) low = Math.min(low, n.water());
            if (low < s.water()) continue;   // a waterfall
            for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (g.at(x + e[0], s.water() - 1, z + e[1]) == GridCave.AIR)
                bare.merge("floor " + s.floor() + " square " + (x - g.x0) / g.cell + " " + (z - g.z0) / g.cell, 1, Integer::sum);
        }
        assertTrue(bare.values().stream().mapToInt(i -> i).sum() < 12, map + ": water without a shore at " + bare);
    }

    /** A bridge's ends meet ground: from it one can walk off both ways. */
    @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.MethodSource("maps")
    void bridgesReach(String map) {
        GridCave g = cave(map);
        for (int[] b : g.bridgeEnds()) {
            boolean off = false;
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (GridCave.Span s : g.spans(b[0] + dx, b[2] + dz))
                off |= s.bridge() == 0 && Math.abs(s.lo() - b[1]) <= 1;
            assertTrue(off, map + ": a bridge ends over nothing at square " + (b[0] - g.x0) / g.cell + " " + (b[2] - g.z0) / g.cell);
        }
    }

    /** The map's columns are rock from floor to roof. */
    @Test
    void columnsStand() {
        GridCave g = cave("oreburgh_gate");
        for (int[] c : new int[][]{{38, 15}, {46, 15}, {50, 15}}) {
            boolean rock = false;   // (the cave's bends shift one a little)
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                rock |= java.util.Arrays.stream(g.spans(g.x0 + c[0] * g.cell + 2 + dx, g.z0 + c[1] * g.cell + 2 + dz)).noneMatch(s -> s.floor() == 0);
            assertTrue(rock, "no column at " + c[0] + " " + c[1]);
        }
    }

    /** On the shipped map, over made-up hills: from one mouth to the other on foot, through the passages and the cave. */
    @Test
    void mouthToMouth() throws Exception {
        RoadProfileAtlasTest.bootstrap();
        int caves = 0;
        List<String> wrong = new ArrayList<>();
        Set<String> first = new HashSet<>();
        for (Places p : RoadProfileAtlasTest.load("regions/atlas")) for (Tunnel t : p.tunnels) if (t.grid != null) {
            caves++;
            assertTrue(t.grid.known(), t.name);
            int[] a = {(int) Math.floor(t.ax), (int) Math.floor(p.tunnelFloor(t, 0)), (int) Math.floor(t.az)}, b = {(int) Math.floor(t.bx), (int) Math.floor(p.tunnelFloor(t, t.length())), (int) Math.floor(t.bz)};
            if (t.door != null) {   // one way in: from its mouth to the cave's door
                if (t.endA != null) a = b;
                b = new int[]{(int) t.grid.doorX(t.door), 0, (int) t.grid.doorZ(t.door)};
                for (double s = 0; s < t.length(); s++) {
                    double q = s / t.length();
                    int x = (int) (t.ax + (t.bx - t.ax) * q), z = (int) (t.az + (t.bz - t.az) * q), y = (int) p.tunnelFloor(t, s);
                    if (Math.hypot(x - b[0], z - b[2]) < 24) continue;
                    for (GridCave.Span sp : t.grid.spans(x, z)) if (t.grid.base + sp.lo() < y + 8 && t.grid.base + sp.hi() > y - 3) { wrong.add(t.name + ": its passage cuts a room at " + x + " " + z); s = t.length(); break; }
                }
            }
            int[] goal = b;
            for (int s = 0; s < t.length(); s += 4) System.out.print((int) p.tunnelFloor(t, s) + " ");
            System.out.println(t.name + " mouths " + java.util.Arrays.toString(a) + " " + java.util.Arrays.toString(b) + ", cave at " + t.grid.x0 + " " + t.grid.z0 + " base " + t.grid.base);
            ArrayDeque<int[]> q = new ArrayDeque<>(List.of(a));
            Set<Long> seen = new HashSet<>();
            boolean there = false;
            java.util.Map<Long, Column> cols = new java.util.HashMap<>();
            java.util.function.Predicate<int[]> open = n -> {
                Column c = cols.computeIfAbsent(((long) n[0] << 32) ^ (n[2] & 0xFFFFFFFFL), k -> p.column(n[0], n[2]));
                return c.gridAt(n[0], n[1], n[2]) == GridCave.AIR || c.tunnel() == t && c.tunnelD() < t.halfWidth && n[1] >= Math.floor(c.tunnelFloor()) && n[1] < Math.floor(c.tunnelFloor()) + 6;
            };
            while (!q.isEmpty() && !there) {
                int[] n = q.poll();
                if (Math.hypot(n[0] - goal[0], n[2] - goal[2]) < 3) there = true;
                for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int up = 1; up >= -1; up--) {
                    int[] m = {n[0] + e[0], n[1] + up, n[2] + e[1]};
                    if (!open.test(m) || !open.test(new int[]{m[0], m[1] + 1, m[2]}) || open.test(new int[]{m[0], m[1] - 1, m[2]})) continue;
                    if (seen.add(m[0] * 73856093L ^ m[1] * 19349663L << 20 ^ (long) m[2] << 40)) q.add(m);
                }
            }
            if (!there) wrong.add(t.name + ": no way on foot from mouth to mouth (" + seen.size() + " reached)");
            // every room is under the ground
            for (int x = t.grid.x0; x < t.grid.x0 + t.grid.width(); x += 3) for (int z = t.grid.z0; z < t.grid.z0 + t.grid.depth(); z += 3) for (GridCave.Span sp : t.grid.spans(x, z))
                if (t.grid.base + sp.hi() + 2 >= p.estimate(x, z)) wrong.add(t.name + ": breaks the ground at " + x + " " + z + " by " + (t.grid.base + sp.hi() + 2 - (int) p.estimate(x, z)));
            // the passages can be walked: no steeper than a stair every block
            for (double s = 1; s < t.length(); s++) if (Math.abs(p.tunnelFloor(t, s) - p.tunnelFloor(t, s - 1)) > 1) { wrong.add(t.name + ": steep passage at " + s + " of " + t.length()); break; }
        }
        assertEquals(List.of(), wrong.stream().filter(w -> !w.contains("breaks") || first.add(w.split(":")[0])).limit(60).toList());
        assertTrue(caves > 0, "a cave on the map");
    }

    /** Natural caves keep clear: whole rock for 8 blocks round every room and passage under the ground, none of it at the
     *  surface, nor far off. */
    @Test
    void naturalCavesKeepClear() throws Exception {
        RoadProfileAtlasTest.bootstrap();
        for (Places p : RoadProfileAtlasTest.load("regions/atlas")) for (Tunnel t : p.tunnels) if (t.grid != null) {
            GridCave g = t.grid;
            int weak = 0, all = 0;
            for (int x = g.x0; x < g.x0 + g.width(); x += 2) for (int z = g.z0; z < g.z0 + g.depth(); z += 2) for (GridCave.Span s : g.spans(x, z))
                for (int[] e : new int[][]{{8, 0, 0}, {-8, 0, 0}, {0, 0, 8}, {0, 0, -8}, {0, -8, 0}}) {
                    all++;
                    Column c = p.column(x + e[0], z + e[2]);
                    if (c.grid() != g || g.solid(x + e[0], g.base + s.lo() + e[1], z + e[2]) < 0.6) weak++;
                }
            for (double s = 40; s < t.length() - 40; s += 4) {
                int i = 0;
                while (i + 2 < t.ps.length && t.ps[i + 1] < s) i++;
                double q = (s - t.ps[i]) / (t.ps[i + 1] - t.ps[i]);
                int x = (int) (t.px[i] + (t.px[i + 1] - t.px[i]) * q), z = (int) (t.pz[i] + (t.pz[i + 1] - t.pz[i]) * q), y = (int) p.tunnelFloor(t, s);
                if (t.grid.standsIn(t, s) || p.estimate(x, z) - y < 24) continue;
                all++;
                if (p.column(x, z).grid() != g || g.solid(x, y - 6, z) < 0.6) weak++;
            }
            assertTrue(weak < all * 0.01, t.name + ": thin rock at " + weak + " of " + all);
            int[] a = GridCave.area(t);
            for (int x = a[0]; x < a[2]; x += 8) for (int z = a[1]; z < a[3]; z += 8) {
                assertEquals(0, g.solid(x, (int) p.estimate(x, z), z), t.name + ": fills the air at " + x + " " + z);
                assertEquals(0, g.solid(x, g.base - 60, z), t.name + ": fills the deep at " + x + " " + z);
            }
        }
    }

    /** -Dcobbleregions.caveImages=dir draws each floor of each cave from above, shaded by height, and cuts through it. */
    @Test
    void draw() throws Exception {
        String dir = System.getProperty("cobbleregions.caveImages", "");
        if (dir.isEmpty()) return;
        for (String map : MAPS) {
            if (!java.util.Arrays.asList(System.getProperty("cobbleregions.caveOnly", map).split(",")).contains(map)) continue;
            GridCave g = cave(map);
            int W = g.width(), H = g.depth(), k = 5;
            for (int f = 0; f < g.floors(); f++) {
                var im = new java.awt.image.BufferedImage(W * k, H * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
                for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
                    int c = 0x2a2622;
                    Double y = top(g, f, x, z);
                    if (y != null) {
                        Double l = top(g, f, x - 1, z), n = top(g, f, x, z - 1);
                        double shade = Math.max(0.45, Math.min(1.3, 0.88 + 0.16 * ((l == null ? y + 2 : l) - y) * -1 + 0.16 * ((n == null ? y + 2 : n) - y) * -1));
                        boolean wet = false, ramp = false;
                        for (GridCave.Span s : g.spans(g.x0 + x, g.z0 + z)) if (s.floor() == f) { wet |= s.water() > s.lo(); ramp |= s.ramp(); }
                        double lift = Math.max(0, Math.min(1, (y - g.floorY(f)) / 9));
                        double[] lo = wet ? new double[]{70, 140, 190} : ramp ? new double[]{226, 160, 63} : new double[]{150 + 70 * lift, 132 + 70 * lift, 104 + 70 * lift};
                        c = 0;
                        for (double v : lo) c = c << 8 | (int) Math.max(0, Math.min(255, v * (wet ? 1 : shade)));
                    }
                    for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) im.setRGB(x * k + a, z * k + b, c);
                }
                javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, map + "_floor" + f + ".png"));
            }
            for (int z : new int[]{H * 44 / 100, H * 66 / 100, H * 84 / 100}) {   // cut east to west
                int lo = -8, hi = 60;
                var im = new java.awt.image.BufferedImage(W * k, (hi - lo) * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
                for (int y = lo; y < hi; y++) for (int x = 0; x < W; x++) {
                    int at = g.at(g.x0 + x, y, g.z0 + z), c = at == GridCave.AIR ? 0xefe7d6 : at == GridCave.WATER ? 0x4d9bd6 : at == GridCave.ROCK ? 0x6b6259 : 0x3a342f;
                    for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) im.setRGB(x * k + a, (hi - 1 - y) * k + b, c);
                }
                javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, map + "_cut" + z + ".png"));
            }
        }
    }
    private static Double top(GridCave g, int f, int x, int z) {
        for (GridCave.Span s : g.spans(g.x0 + x, g.z0 + z)) if (s.floor() == f) return Math.max(s.lo(), s.water()) + (s.half() ? 0.5 : 0);
        return null;
    }
}
