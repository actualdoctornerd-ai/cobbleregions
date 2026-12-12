package dev.cobbleregions.world;

import static dev.cobbleregions.util.Noise.smoothstep;
import static dev.cobbleregions.util.Noise.value2;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * A cave drawn as a map (C-31), floor by floor, traced from the games' own: data/cobbleregions/caves/&lt;map&gt;.txt, written by
 * prototypes/caves. It stands in for the middle of a cave route (places.json "grid"), whose passages run from the route's
 * mouths to the map's doors.
 *
 * The map's squares only say where rock, floor and water lie. Each floor's outline is bent and rounded, and from how far a
 * column is from the wall come its floor and roof: floors roll, and curve up into the walls of a big cavern; roofs arch
 * over it. Boulders stand up out of the floor, and columns go all the way up to the roof. Floors join only by the map's ramps: a roof
 * never rises nearer than ROOF to the floor over it, anywhere, so nothing opens into anything else by accident. A
 * shell of rock round it all keeps natural caves out of it, and whole rock round that (solid) keeps them well away.
 *
 * Heights are relative to the bottom floor until the terrain is known ({@link #base}).
 */
public final class GridCave {
    /** What {@link #at} finds: the world's own, kept rock, air, water. */
    public static final int NATURAL = 0, ROCK = 1, AIR = 2, WATER = 3;

    /** How far the outline wanders, and over how many blocks: broad bends, and a finer wobble. */
    private static final double BEND = 4, BEND_OVER = 25, WOBBLE = 1.4, WOBBLE_OVER = 8;
    /** The rock over a room, under the next floor up. */
    private static final int ROOF = 3;
    private static final int SHELL = 3, COVER = 6;
    /** A ramp's half width, and how high its roof is where the rock lets it. */
    private static final double RAMP_HALF = 5;
    /** How high a high pool ('=') with no ground beside it stands over its floor: it falls into the pool beside it. */
    private static final int HIGH_POOL = 6;
    private static final int RAMP_HIGH = 9, RAMP_LOW = 5;

    /** An open stretch of a column: its first air (or water) Y, the first Y over it, the first air over its water (lo if dry),
     *  its floor on the map, whether half a block more of floor lies on it, whether it is a ramp's, and over a bridge
     *  1 for its planks or 2 for its rails. */
    public record Span(int lo, int hi, int water, int floor, boolean half, boolean ramp, boolean rock, int bridge) { }
    public record Door(int floor, int cx, int cz, String label) { }
    public record Ruin(int floor, double x, double z, int wide, int deep, String what) { }
    public record Spot(int floor, int x, int z) { }
    /** A way between two heights: from (x, z) at height y to (x2, z2) at y2 (block offsets in the map). */
    private record Ramp(double x, double z, double y, double x2, double z2, double y2) { }
    /** Stairs winding once round a pillar at (x, z), from height y down to y2, both ends on the side toward (dx, dz). */
    private record Spiral(double x, double z, double y, double y2, double dx, double dz) { }
    private static final double SPIRAL = 6.5, PILLAR = 1.5;
    private final List<Spiral> spirals = new ArrayList<>();

    public final String name, style;
    public final int w, h, cell, x0, z0;
    private final char[][][] g;
    /** Each floor's height over the bottom one. */
    private final int[] heights;
    public final List<Door> doors = new ArrayList<>();
    public final List<Ruin> ruins = new ArrayList<>();
    public final List<Spot> items = new ArrayList<>(), lamps = new ArrayList<>();
    private final List<Ramp> ramps = new ArrayList<>();
    /** Plank bridges, as ramps with one height: each crosses a room of floor `floor`, which goes on under it. */
    private final List<Ramp> bridges = new ArrayList<>();
    private static final double BRIDGE_HALF = 2.5;
    private final List<List<double[]>> boulders = new ArrayList<>();   // per floor: {x, z, radius, height}
    private final int[][][] pools;
    private final Span[][] spans;
    private final int[][] shell;
    private static final Span[] NONE = {};
    volatile Integer base;
    private final long seed;

    /** (atX, atZ): where the middle between the map's two doors goes, or the middle of the map (a cavern's). */
    public GridCave(String name, String style, String map, double atX, double atZ, boolean middle) {
        this.name = name; this.style = style; this.map = map; seed = map.lines().findFirst().orElse("").hashCode() * 31L;
        List<List<String>> all = new ArrayList<>();
        List<Integer> high = new ArrayList<>();
        List<String[]> facts = new ArrayList<>();
        List<String> rows = null;
        int size = 4;
        for (String line : map.lines().toList()) {
            if (line.startsWith("[")) {
                rows = new ArrayList<>(); all.add(rows);
                high.add(num(line.split("\\s+")[1]));
            } else if (line.startsWith("!")) { facts.add(line.substring(1).strip().split("\\s+")); rows = null; }
            else if (line.startsWith("cell ")) size = num(line.substring(5).strip());
            else if (rows != null && !line.isBlank()) rows.add(line);
        }
        cell = size;
        g = new char[all.size()][][];
        for (int i = 0; i < g.length; i++) g[i] = all.get(i).stream().map(String::toCharArray).toArray(char[][]::new);
        heights = high.stream().mapToInt(Integer::intValue).toArray();
        h = g[0].length; w = g[0][0].length;
        for (char[][] f : g) {
            if (f.length != h) throw new IllegalArgumentException(name + ": floors of different sizes");
            for (char[] r : f) {
                if (r.length != w) throw new IllegalArgumentException(name + ": rows of different lengths");
                for (char c : r) if ("#.~=MrRo123456789".indexOf(c) < 0) throw new IllegalArgumentException(name + ": no such mark as '" + c + "'");
            }
        }
        for (String[] f : facts) if (f[0].equals("door")) doors.add(new Door(num(f[1]), num(f[2]), num(f[3]), String.join(" ", java.util.Arrays.copyOfRange(f, 4, f.length))));
        if (doors.isEmpty() || !middle && doors.size() != 2) throw new IllegalArgumentException(name + ": needs " + (middle ? "a door" : "two doors"));
        Door a = doors.get(0), b = doors.get(doors.size() - 1);
        x0 = (int) Math.round(atX - (middle ? w / 2.0 : (a.cx + b.cx) / 2.0 + 0.5) * cell);
        z0 = (int) Math.round(atZ - (middle ? h / 2.0 : (a.cz + b.cz) / 2.0 + 0.5) * cell);
        for (String[] f : facts) switch (f[0]) {
            case "door" -> { }
            case "ruin" -> ruins.add(new Ruin(num(f[1]), x0 + (num(f[2]) + num(f[4]) + 1) * cell / 2.0, z0 + (num(f[3]) + num(f[5]) + 1) * cell / 2.0,
                    (num(f[4]) - num(f[2]) + 1) * cell, (num(f[5]) - num(f[3]) + 1) * cell, f[6]));
            case "lamp" -> lamps.add(spot(f));
            case "item" -> items.add(spot(f));
            case "ramp" -> ramps.add(new Ramp((dec(f[1]) + 0.5) * cell, (dec(f[2]) + 0.5) * cell, dec(f[3]), (dec(f[4]) + 0.5) * cell, (dec(f[5]) + 0.5) * cell, dec(f[6])));
            case "spiral" -> spirals.add(new Spiral((dec(f[1]) + 0.5) * cell, (dec(f[2]) + 0.5) * cell, dec(f[3]), dec(f[4]), dec(f[5]), dec(f[6])));
            case "bridge" -> bridges.add(new Ramp((dec(f[1]) + 0.5) * cell, (dec(f[2]) + 0.5) * cell, dec(f[5]), (dec(f[3]) + 0.5) * cell, (dec(f[4]) + 0.5) * cell, dec(f[5])));
            default -> throw new IllegalArgumentException(name + ": no such fact as '" + f[0] + "'");
        }
        for (int f = 0; f < g.length; f++) {   // the boulders, standing on the ground round them
            List<double[]> rocks = new ArrayList<>();
            boulders.add(rocks);
            for (int cz = 0; cz < h; cz++) for (int cx = 0; cx < w; cx++) if (g[f][cz][cx] == 'r' || g[f][cz][cx] == 'R' || g[f][cz][cx] == 'o') {
                if (g[f][cz][cx] == 'o') {   // a crater
                    rocks.add(new double[]{(cx + 0.5) * cell, (cz + 0.5) * cell, 4.5, -1});
                    g[f][cz][cx] = ground(f, cx, cz);
                    continue;
                }
                double n = noise(cx * 31, cz * 17, 1, 6), big = g[f][cz][cx] == 'R' ? 1 : 0;
                rocks.add(new double[]{(cx + 0.5) * cell + n, (cz + 0.5) * cell - n, 1.7 + 0.5 * n + 1.9 * big, 1.6 + 0.6 * n + 2 * big});
                g[f][cz][cx] = ground(f, cx, cz);
            }
        }
        pools = new int[g.length][][];
        for (int f = 0; f < g.length; f++) pools[f] = poolsOf(f);
        int W = width(), H = depth();
        List<List<Span>> cols = new ArrayList<>();
        for (int i = 0; i < W * H; i++) cols.add(new ArrayList<>());
        for (int f = 0; f < g.length; f++) carve(f, cols);
        for (Ramp r : ramps) carve(r, cols);
        for (Spiral r : spirals) carve(r, cols);
        for (int i = 0; i < bridges.size(); i++) {
            bridges.set(i, reaching(bridges.get(i), cols));
            bridge(bridges.get(i), cols);
        }
        spans = new Span[W * H][];
        for (int i = 0; i < W * H; i++) spans[i] = cols.get(i).isEmpty() ? NONE : cols.get(i).toArray(Span[]::new);
        shell = new int[W * H][];
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) shell[z * W + x] = shellOf(x, z);
    }

    private final String map;
    /** The same cave somewhere else. */
    GridCave moved(int dx, int dz) { return new GridCave(name, style, map, x0 + dx + width() / 2.0, z0 + dz + depth() / 2.0, true); }
    /** How far over a door's floor the cave's highest floor is. */
    int above(Door d) { return heights[heights.length - 1] - heights[d.floor]; }

    private static int num(String s) { return Integer.parseInt(s); }
    private static double dec(String s) { return Double.parseDouble(s); }
    private Spot spot(String[] f) { return new Spot(num(f[1]), x0 + num(f[2]) * cell + cell / 2, z0 + num(f[3]) * cell + cell / 2); }
    /** Its size in blocks, east-west and north-south. */
    public int width() { return w * cell; }
    public int depth() { return h * cell; }

    /** The map `map` as shipped in the mod. */
    public static GridCave load(String name, String style, String map, double atX, double atZ, boolean middle) {
        try (InputStream in = GridCave.class.getResourceAsStream("/data/cobbleregions/caves/" + map + ".txt")) {
            if (in == null) throw new IllegalArgumentException("no cave map " + map);
            return new GridCave(name, style, new String(in.readAllBytes(), StandardCharsets.UTF_8), atX, atZ, middle);
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    /** Where the bridges end: {x, height, z}. */
    List<int[]> bridgeEnds() {
        List<int[]> out = new ArrayList<>();
        for (Ramp r : bridges) { out.add(new int[]{(int) (x0 + r.x), (int) r.y, (int) (z0 + r.z)}); out.add(new int[]{(int) (x0 + r.x2), (int) r.y, (int) (z0 + r.z2)}); }
        return out;
    }

    int floors() { return g.length; }
    char square(int f, int cx, int cz) { return g[f][cz][cx]; }
    /** The middles of its open squares, on a floor and those over it: {x, z}. */
    List<double[]> squares(int from) {
        List<double[]> out = new ArrayList<>();
        for (int cz = 0; cz < h; cz++) for (int cx = 0; cx < w; cx++) for (int f = from; f < g.length; f++) if (g[f][cz][cx] != '#') {
            out.add(new double[]{x0 + (cx + 0.5) * cell, z0 + (cz + 0.5) * cell});
            break;
        }
        return out;
    }

    /** The map's mark under a point of a floor, in blocks ('#' outside it). */
    private char mark(int f, double x, double z) {
        int cx = (int) Math.floor(x / cell), cz = (int) Math.floor(z / cell);
        return cx < 0 || cz < 0 || cx >= w || cz >= h ? '#' : g[f][cz][cx];
    }

    // ------------------------------------------------------------------------------------ its shape

    private double noise(double x, double z, double over, int salt) { return value2(x / over, z / over, seed + salt); }   // the same wherever the cave lies, so that what the tests find holds
    private double bend(int x, int z, int salt) { return BEND * noise(x, z, BEND_OVER, salt) + WOBBLE * noise(x, z, WOBBLE_OVER, salt + 10); }

    /** How freely the cave's shape may stray here: not at a door, on a ramp or in a ruin's place, which stand where the map has them. */
    private double freedom(int x, int z) {
        double k = 1;
        for (Door d : doors) k = Math.min(k, smoothstep(3, 18, Math.hypot(x0 + x - doorX(d), z0 + z - doorZ(d))));
        for (Ramp r : ramps) k = Math.min(k, smoothstep(RAMP_HALF, 12, along(r, x, z)[0]));
        for (Spiral r : spirals) k = Math.min(k, smoothstep(SPIRAL + 2, SPIRAL + 10, Math.hypot(x - r.x, z - r.z)));
        for (Ramp r : bridges) k = Math.min(k, smoothstep(BRIDGE_HALF, 12, along(r, x, z)[0]));
        for (Ruin r : ruins) k = Math.min(k, smoothstep(0, 8, Math.max(Math.abs(x0 + x - r.x) - r.wide / 2.0, Math.abs(z0 + z - r.z) - r.deep / 2.0)));
        for (Spot i : items) k = Math.min(k, smoothstep(1, 8, Math.hypot(x0 + x - i.x, z0 + z - i.z)));
        return k;
    }
    /** How much the floor may roll and rise here: not at all by a door, where a passage comes in flat, nor under a ruin. */
    private double rough(int x, int z) {
        double k = 1;
        for (Door d : doors) k = Math.min(k, smoothstep(9, 28, Math.hypot(x0 + x - doorX(d), z0 + z - doorZ(d))));
        for (Ruin r : ruins) k = Math.min(k, smoothstep(0, 8, Math.max(Math.abs(x0 + x - r.x) - r.wide / 2.0, Math.abs(z0 + z - r.z) - r.deep / 2.0)));
        return k;
    }
    /** {distance from a ramp's line, how far along it (0 to 1)}. */
    private static double[] along(Ramp r, double x, double z) {
        double dx = r.x2 - r.x, dz = r.z2 - r.z, t = Math.max(0, Math.min(1, ((x - r.x) * dx + (z - r.z) * dz) / (dx * dx + dz * dz)));
        return new double[]{Math.hypot(x - r.x - dx * t, z - r.z - dz * t), t};
    }

    /** One floor's open stretches. */
    private void carve(int f, List<List<Span>> cols) {
        int W = width(), H = depth();
        double[] open = new double[W * H], round = new double[W * H], free = new double[W * H];
        char[] mark = new char[W * H];
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
            int i = z * W + x;
            free[i] = freedom(x, z);
            double u = x + 0.5 + free[i] * bend(x, z, 1), v = z + 0.5 + free[i] * bend(x, z, 2);
            mark[i] = mark(f, u, v);
            open[i] = mark[i] == '#' ? 0 : 1;
            round[i] = mark[i] == '#' || mark[i] == 'M' ? 0 : 1;   // and round the columns
        }
        for (int k = 0; k < 2; k++) { open = blur(open, W, H, 2); round = blur(round, W, H, 2); }   // the squares' corners rounded off
        boolean[] in = new boolean[W * H], wet = new boolean[W * H], clear = new boolean[W * H];
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
            int i = z * W + x;
            in[i] = open[i] + 0.1 * free[i] * noise(x, z, 4, 5) > 0.5;
            if (in[i] && (mark[i] == '#' || mark[i] == 'M')) mark[i] = nearMark(mark, x, z, W, H);
            wet[i] = in[i] && (mark[i] == '~' || mark[i] == '=');
            clear[i] = in[i] && round[i] + 0.1 * free[i] * noise(x, z, 4, 5) > 0.5;
        }
        double[] wall = inside(in, W, H), shore = inside(wet, W, H), rockNear = inside(clear, W, H), room = largest(wall, W, H, 9), lifts = new double[W * H];
        for (int i = 0; i < W * H; i++) lifts[i] = !in[i] ? 0 : mark[i] == '=' ? poolTop(f, i % W, i / W, '=') : mark[i] >= '1' && mark[i] <= '9' ? mark[i] - '0' : 0;
        lifts = largest(lifts, W, H, 12);   // a room with high ground in it has that much higher a roof
        double top = f + 1 < heights.length ? heights[f + 1] - heights[f] - ROOF : 40;
        List<double[]> rocks = boulders.get(f);
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
            int i = z * W + x;
            if (!clear[i]) continue;   // rock, or a column of it from floor to roof
            double e = wall[i], big = room[i], calm = free[i];
            char m = mark[i];
            int pool = wet[i] ? poolTop(f, x, z, m) : 0;
            int falls = m == '~' ? Math.max(pool, highPool(f, mark, x, z, W, H)) : pool;   // a waterfall from the high pool beside it
            double y = m >= '1' && m <= '9' ? m - '0' : 0, lift = y;
            // the floor rolls, and curves up into the walls: a little in a tunnel, high up them in a big cavern
            double reach = Math.max(2.5, Math.min(12, big * 0.8)), rise = Math.max(1, Math.min(8, (big - 3) * 0.8)), up = Math.max(0, 1 - e / reach);
            y += rise * up * up * (0.75 + 0.35 * noise(x, z, 7, 8)) * (0.5 + 0.5 * calm);
            double roll = 0.55 + 0.9 * noise(x, z, 13, 9) + 0.5 * noise(x, z, 5, 10);
            y += calm * Math.max(0, roll) * (big > 8 ? 1.8 : 1.0);
            // a column flares where it meets the floor, and more where it meets the roof
            double flare = rockNear[i] < e - 0.5 ? Math.max(0, 1 - rockNear[i] / 4.5) : 0;
            flare *= flare;
            y += 1.8 * flare * calm;
            boolean rock = flare > 0.2;
            double rough = rough(x, z);
            y = lift + (y - lift) * rough;
            for (double[] r : rocks) {
                if (rough < 0.4) break;
                double q = Math.hypot(x + 0.5 - r[0], z + 0.5 - r[1]) + 0.4 * noise(x, z, 2, 11);
                if (r[3] < 0) {
                    if (q < r[2]) y = Math.max(lift - 1, y - (q < 3 ? 1.6 * (1 - q * q / 9) : 0) + (q >= 3 ? 0.6 : 0));
                } else if (q < r[2]) { y = Math.max(y, lift + 0.5 + r[3] * Math.sqrt(1 - q * q / (r[2] * r[2]))); rock = true; }
            }
            int water = Integer.MIN_VALUE;
            if (wet[i]) {   // a lake's bed falls away from its shore, and rises again to the cave's wall
                y = Math.min(y, 4) + pool - Math.min(6, 0.8 + shore[i] * 0.55 + 0.8 * noise(x, z, 6, 12)) - (roll > 0 ? 0.4 * roll : 0);
                if (f > 0) y = Math.max(y, pool - 1.2);   // no pool sinks into the floor below
                water = falls;
            }
            // the roof arches up from the walls, hung with lumps
            double tall = Math.min(Math.min(top, 24), 5.5 + 0.75 * big + lifts[i]);
            double roof = Math.min(tall, 3.2 + rise * up + 1.15 * e + lifts[i] * Math.min(1, e / 5)) + Math.min(1, e / 4) * (1 + big / 14) * (1.6 * noise(x, z, 10, 13) + 1.1 * noise(x, z, 4, 14));
            roof -= (3 + 0.35 * big) * flare;
            if (e >= 2) roof = Math.max(roof, Math.max(y, lift) + 3.5);
            if (wet[i]) roof = Math.max(roof, falls + 3);
            roof = Math.min(roof, top);
            int lo = (int) Math.floor(y + 0.25), hi = (int) Math.round(roof);
            if (hi - Math.max(lo, Math.max(pool, 0)) < 2) continue;
            boolean half = y + 0.25 - lo >= 0.5 && !wet[i] && hi - lo >= 4;
            int b = heights[f];
            cols.get(i).add(new Span(b + lo, b + hi, wet[i] ? Math.max(b + lo, b + falls) : b + lo, f, half, false, rock, 0));
        }
    }

    /** The surface of the pool at a point: one for the whole pool, the lowest ground by it on the map. */
    private int poolTop(int f, int x, int z, char m) {
        for (int r = 0; r <= 2; r++) for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
            int cx = x / cell + dx, cz = z / cell + dz;
            if (cx >= 0 && cz >= 0 && cx < w && cz < h && g[f][cz][cx] == m) return pools[f][cz][cx];
        }
        return 0;
    }

    /** Each floor's pools: the height of their surface, by square. */
    private int[][] poolsOf(int f) {
        int[][] top = new int[h][w];
        boolean[][] seen = new boolean[h][w];
        for (int z = 0; z < h; z++) for (int x = 0; x < w; x++) {
            char m = g[f][z][x];
            if (seen[z][x] || m != '~' && m != '=') continue;
            List<int[]> pool = new ArrayList<>(List.of(new int[]{x, z}));
            seen[z][x] = true;
            int lowest = 99;
            for (int i = 0; i < pool.size(); i++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int cx = pool.get(i)[0] + dx, cz = pool.get(i)[1] + dz;
                if (cx < 0 || cz < 0 || cx >= w || cz >= h) continue;
                char o = g[f][cz][cx];
                if (o == '.' || o >= '1' && o <= '9') lowest = Math.min(lowest, o == '.' ? 0 : o - '0');
                else if (o == m && !seen[cz][cx]) { seen[cz][cx] = true; pool.add(new int[]{cx, cz}); }
            }
            if (lowest == 99) lowest = m == '=' ? HIGH_POOL : 0;
            for (int[] c : pool) top[c[1]][c[0]] = lowest;
        }
        return top;
    }

    /** The ground a boulder or crater at a square lies on: its neighbours'. */
    private char ground(int f, int cx, int cz) {
        for (int[] e : new int[][]{{0, 1}, {1, 0}, {-1, 0}, {0, -1}}) {
            char m = mark(f, (cx + e[0] + 0.5) * cell, (cz + e[1] + 0.5) * cell);
            if (m == '.' || m >= '1' && m <= '9') return m;
        }
        return '.';
    }

    /** The surface of the high pool beside a block of water, which falls into it there; 0 for none. */
    private int highPool(int f, char[] mark, int x, int z, int W, int H) {
        for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++)
            if (x + dx >= 0 && z + dz >= 0 && x + dx < W && z + dz < H && mark[(z + dz) * W + x + dx] == '=') return poolTop(f, x + dx, z + dz, '=');
        return 0;
    }

    private char nearMark(char[] mark, int x, int z, int W, int H) {
        for (int r = 1; r <= 4; r++) for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            int nx = x + e[0] * r, nz = z + e[1] * r;
            if (nx >= 0 && nz >= 0 && nx < W && nz < H && mark[nz * W + nx] != '#' && mark[nz * W + nx] != 'M') return mark[nz * W + nx];
        }
        return '.';
    }

    /** A ramp: steps down through the rock from one height to another. */
    private void carve(Ramp r, List<List<Span>> cols) {
        int W = width(), H = depth();
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
            double[] q = along(r, x + 0.5, z + 0.5);
            if (q[0] > RAMP_HALF + 0.5 * noise(x, z, 4, 15)) continue;
            steps((int) Math.round(r.y + (r.y2 - r.y) * q[1]), (int) Math.round(RAMP_HIGH - Math.max(0, q[0] - RAMP_HALF + 2.5) + noise(x, z, 5, 16)), cols.get(z * W + x));
        }
    }

    private void carve(Spiral r, List<List<Span>> cols) {
        int W = width(), H = depth();
        double from = Math.atan2(r.dz, r.dx);
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
            double dx = x + 0.5 - r.x, dz = z + 0.5 - r.z, q = Math.hypot(dx, dz);
            if (q > SPIRAL || q < PILLAR) continue;
            double turn = (Math.atan2(dz, dx) - from) / (2 * Math.PI);
            turn -= Math.floor(turn);
            // a landing at either end; more turns than one for a long way down
            int turns = Math.max(1, (int) Math.round(Math.abs(r.y - r.y2) / 18));
            for (int k = 0; k < turns; k++) {
                double down = Math.max(0, Math.min(1, (turn + k - 0.08) / (turns - 0.16)));
                steps((int) Math.round(r.y + (r.y2 - r.y) * down), 7, cols.get(z * W + x));
            }
        }
    }

    /** One column of a way down through the rock. */
    private void steps(int lo, int tall, List<Span> col) {
        int hi = lo + tall, floor = 0;
        for (int f = 0; f < heights.length; f++) if (heights[f] <= lo) floor = f;
        // the rock under the next floor up stays whole
        for (Span s : col) if (s.lo > lo + RAMP_LOW && s.lo - ROOF < hi) hi = Math.max(lo + RAMP_LOW, s.lo - ROOF);
        // a room just under the steps is filled too: they need rock to stand on
        for (Span s : List.copyOf(col)) if (s.lo <= hi && s.hi > lo - 2) { hi = Math.max(hi, s.hi); col.remove(s); }
        col.add(new Span(lo, hi, lo, floor, false, true, false, 0));
        col.sort((a, b) -> a.lo - b.lo);
    }

    /** A bridge run on at both ends to the ground it leads to (the outline bends, so the map can't say just where that is). */
    private Ramp reaching(Ramp r, List<List<Span>> cols) {
        double dx = r.x2 - r.x, dz = r.z2 - r.z, len = Math.hypot(dx, dz);
        double a = shore(r.x, r.z, -dx / len, -dz / len, r.y, cols), b = shore(r.x2, r.z2, dx / len, dz / len, r.y, cols);
        return new Ramp(r.x - dx / len * a, r.z - dz / len * a, r.y, r.x2 + dx / len * b, r.z2 + dz / len * b, r.y2);
    }
    private double shore(double x, double z, double ux, double uz, double y, List<List<Span>> cols) {
        for (int d = 0; d < 24; d++) {
            int px = (int) (x + ux * d), pz = (int) (z + uz * d);
            if (px < 0 || pz < 0 || px >= width() || pz >= depth()) return 0;
            Span in = null;
            for (Span s : cols.get(pz * width() + px)) if (s.hi > y) { in = s; break; }
            if (in == null) return 0;   // a wall: nothing to reach
            if (in.lo >= y - 1) return d + 1;
        }
        return 0;
    }

    /** A bridge: the room it crosses is open over it and under it. */
    private void bridge(Ramp r, List<List<Span>> cols) {
        int W = width(), H = depth(), y = (int) r.y;
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) {
            double q = along(r, x + 0.5, z + 0.5)[0];
            if (q > BRIDGE_HALF) continue;
            List<Span> col = cols.get(z * W + x);
            for (Span s : List.copyOf(col)) {
                if (s.hi < y - 1 || s.lo > y - 2) continue;   // not this room, or the ground it ends on
                int hi = Math.max(s.hi, y + 4);
                col.remove(s);
                if (y - 1 - Math.max(s.lo, s.water) >= 2) col.add(new Span(s.lo, y - 1, s.water, s.floor, s.half, s.ramp, s.rock, 0));
                col.add(new Span(y, hi, y, s.floor, false, false, false, q > BRIDGE_HALF - 1 ? 2 : 1));
            }
            col.sort((a, b) -> a.lo - b.lo);
        }
    }

    private static double[] blur(double[] a, int W, int H, int r) {
        double[] b = new double[a.length], c = new double[a.length];
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) { double s = 0; for (int k = -r; k <= r; k++) if (x + k >= 0 && x + k < W) s += a[z * W + x + k]; b[z * W + x] = s / (2 * r + 1); }
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) { double s = 0; for (int k = -r; k <= r; k++) if (z + k >= 0 && z + k < H) s += b[(z + k) * W + x]; c[z * W + x] = s / (2 * r + 1); }
        return c;
    }
    /** How far each column of an area is from its edge. */
    private static double[] inside(boolean[] in, int W, int H) {
        double[] d = new double[in.length];
        double diag = Math.sqrt(2);
        for (int i = 0; i < d.length; i++) d[i] = in[i] ? 1e9 : 0;
        for (int z = 1; z < H - 1; z++) for (int x = 1; x < W - 1; x++) { int i = z * W + x; d[i] = Math.min(d[i], Math.min(Math.min(d[i - 1], d[i - W]) + 1, Math.min(d[i - W - 1], d[i - W + 1]) + diag)); }
        for (int z = H - 2; z > 0; z--) for (int x = W - 2; x > 0; x--) { int i = z * W + x; d[i] = Math.min(d[i], Math.min(Math.min(d[i + 1], d[i + W]) + 1, Math.min(d[i + W + 1], d[i + W - 1]) + diag)); }
        return d;
    }
    /** The largest value within r columns, smoothed: how big the room round a column is. */
    private static double[] largest(double[] a, int W, int H, int r) {
        double[] b = new double[a.length], c = new double[a.length];
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) for (int k = Math.max(0, x - r); k <= Math.min(W - 1, x + r); k++) b[z * W + x] = Math.max(b[z * W + x], a[z * W + k]);
        for (int z = 0; z < H; z++) for (int x = 0; x < W; x++) for (int k = Math.max(0, z - r); k <= Math.min(H - 1, z + r); k++) c[z * W + x] = Math.max(c[z * W + x], b[k * W + x]);
        return blur(c, W, H, 4);
    }

    /** The height a floor has at a block of the world (relative to {@link #base}), or null where it isn't open and dry. */
    public Integer dryFloor(int f, int x, int z) {
        for (Span s : spans(x, z)) if (s.floor == f && s.water <= s.lo) return s.lo;
        return null;
    }
    /** The Y a ruin's ground has: its floor in the middle. */
    public int ruinY(Ruin r) {
        Integer y = dryFloor(r.floor, (int) Math.floor(r.x), (int) Math.floor(r.z));
        return base + (y == null ? heights[r.floor] : y);
    }

    /** The rock kept round the open stretches near a column, as {from, to (exclusive), ...}. */
    private int[] shellOf(int x, int z) {
        int W = width(), H = depth();
        List<int[]> near = new ArrayList<>();
        for (int dz = -SHELL; dz <= SHELL; dz++) for (int dx = -SHELL; dx <= SHELL; dx++) {
            if (x + dx < 0 || z + dz < 0 || x + dx >= W || z + dz >= H) continue;
            for (Span s : spans[(z + dz) * W + x + dx]) near.add(new int[]{s.lo - SHELL, s.hi + SHELL});
        }
        if (near.isEmpty()) return null;
        near.sort((a, b) -> a[0] - b[0]);
        List<int[]> merged = new ArrayList<>();
        for (int[] n : near) {
            int[] last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && n[0] <= last[1]) last[1] = Math.max(last[1], n[1]);
            else merged.add(n);
        }
        return merged.stream().flatMapToInt(java.util.Arrays::stream).toArray();
    }

    // ------------------------------------------------------------------------------------ in the world

    /** The open stretches of a column, bottom first, relative to {@link #base}. */
    public Span[] spans(int x, int z) {
        int dx = x - x0, dz = z - z0;
        return dx < 0 || dz < 0 || dx >= width() || dz >= depth() ? NONE : spans[dz * width() + dx];
    }

    /** What stands at a block: {@link #NATURAL}, {@link #ROCK}, {@link #AIR} or {@link #WATER}. */
    public int at(int x, int y, int z) {
        Integer b = base;
        int dx = x - x0, dz = z - z0;
        if (b == null || dx < 0 || dz < 0 || dx >= width() || dz >= depth()) return NATURAL;
        int i = dz * width() + dx;
        int[] sh = shell[i];
        if (sh == null) return NATURAL;
        y -= b;
        for (Span s : spans[i]) if (y >= s.lo && y < s.hi) return y < s.water ? WATER : AIR;
        for (int k = 0; k < sh.length; k += 2) if (y >= sh[k] && y < sh[k + 1]) return ROCK;
        return NATURAL;
    }

    public boolean known() { return base != null; }
    /** The Y of a floor's first air block (only once the terrain is known). */
    public int floorY(int f) { return base + heights[f]; }
    /** The height a door is walked through at, over {@link #base}: high ground may lead to it. */
    private int doorUp(Door d) { char m = g[d.floor][d.cz][d.cx]; return heights[d.floor] + (m >= '1' && m <= '9' ? m - '0' : 0); }
    public int doorY(Door d) { return base + doorUp(d); }
    public double doorX(Door d) { return x0 + (d.cx + 0.5) * cell; }
    public double doorZ(Door d) { return z0 + (d.cz + 0.5) * cell; }

    /** How far under the cave-free terrain the ground over the cave is taken to be at least: vanilla's preliminary surface
     *  can stand this much over the real one (its surface rules allow for 8). */
    private static final int TERRAIN_SLACK = 8;

    /**
     * The natural ground over a column, but never a cave's floor that opens to the sky (C-33): Mt. Moon's top floor lay
     * under a chasm 90 blocks deep, its floor taken for the ground, so the whole cave sank to the bottom of the world (Y -52)
     * and its entrance passage ran ~150 blocks down past the chasm; and with the ground that low, none of the rock that
     * keeps natural caves off its rooms and passages ({@link #solid}) held near the chasm, which crossed the passage.
     * There the terrain's own surface, less a margin, is the ground: the chasm is filled round the cave like any other
     * natural cave.
     */
    private static double ground(Places host, double x, double z) {
        double g = host.estimate(x, z);
        int t = host.estimator == null ? Integer.MIN_VALUE : host.estimator.terrainSurface((int) Math.floor(x), (int) Math.floor(z));
        return t == Integer.MIN_VALUE ? g : Math.max(g, t - TERRAIN_SLACK);
    }

    /** Deep enough that every room has COVER blocks of rock over it, and no door stands over the mouth it leads to. */
    synchronized void settle(Places host) {
        if (host.estimator == null || base != null) return;
        double b = Double.MAX_VALUE;
        for (int z = 0; z < depth(); z += 4) for (int x = 0; x < width(); x += 4) {
            Span[] s = spans[z * width() + x];
            if (s.length == 0) continue;
            double gr = ground(host, x0 + x, z0 + z), ground = Math.min(gr, host.caveWork.placeGround(x0 + x, z0 + z, gr));
            double wet = host.waterWork.waterTop(x0 + x, z0 + z);
            if (!Double.isNaN(wet)) ground = Math.min(ground, wet - 12);
            b = Math.min(b, ground - COVER - s[s.length - 1].hi);
        }
        List<Tunnel> in = new ArrayList<>();
        for (Tunnel t : host.tunnels) if (t.grid == this) in.add(t);
        for (Tunnel t : in) for (boolean atA : new boolean[]{true, false}) if (t.surfaceEnd(atA)) b = Math.min(b, host.caveWork.mouthFloor(t, atA) - 2 - doorUp(door(t, atA)));
        this.host = host; routes = in;
        base = (int) Math.floor(Math.max(b, host.estimator.minY() + 12));
        dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] {}: grid cave at {} {}, its bottom floor at Y {}", name, x0, z0, base);
    }

    // ------------------------------------------------------------------------------------ the solid rock round it

    /** How far from a room or passage the rock is whole, how far off natural caves are free again, the squares this is kept in. */
    private static final int SOLID = 10, FREE = 28, STEP = 8;
    /** From this much of {@link #solid} on, carvers keep out. */
    public static final double NO_CARVER = 0.35;
    /** How much rock there is, 0 to 1, every STEP blocks, from (ox, oy, oz); and the ground's Y over each square. */
    private record Rock(int ox, int oy, int oz, int nx, int ny, int nz, float[] v, float[] ground) { }
    private Places host;
    private List<Tunnel> routes;
    private volatile Rock rock;

    /** How solid the world is at a block because the cave is near: 1 by its rooms and passages, 0 where natural caves are
     *  free. With only its shell of rock, a drawn cave that met a big natural one hung in it as a bundle of tubes. Nothing
     *  within a few blocks of the surface, so the land keeps its shape. */
    public double solid(int x, int y, int z) {
        if (base == null) return 0;
        Rock r = rock;
        if (r == null) r = solidify();
        double fx = (x - r.ox) / (double) STEP, fy = (y - r.oy) / (double) STEP, fz = (z - r.oz) / (double) STEP;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy), iz = (int) Math.floor(fz);
        if (ix < 0 || iy < 0 || iz < 0 || ix >= r.nx - 1 || iy >= r.ny - 1 || iz >= r.nz - 1) return 0;
        double tx = fx - ix, ty = fy - iy, tz = fz - iz, v = 0, ground = 0;
        for (int c = 0; c < 8; c++) {
            int dx = c & 1, dy = c >> 1 & 1, dz = c >> 2;
            double k = (dx == 1 ? tx : 1 - tx) * (dz == 1 ? tz : 1 - tz);
            int at = (iz + dz) * r.nx + ix + dx;
            v += k * (dy == 1 ? ty : 1 - ty) * r.v[at * r.ny + iy + dy];
            if (dy == 0) ground += k * r.ground[at];
        }
        return v <= 0 ? 0 : v * smoothstep(2, 8, ground - y);
    }

    /** How near a column is to its rooms and passages: 2 in a room, down to 0 well off. */
    double nearness(double x, double z) {
        if (spans((int) Math.floor(x), (int) Math.floor(z)).length > 0) return 2;
        Rock r = rock;
        if (r == null) r = solidify();
        int ix = (int) Math.round((x - r.ox) / STEP), iz = (int) Math.round((z - r.oz) / STEP);
        if (ix < 0 || iz < 0 || ix >= r.nx || iz >= r.nz) return 0;
        double v = 0;
        for (int y = 0; y < r.ny; y++) v = Math.max(v, r.v[(iz * r.nx + ix) * r.ny + y]);
        return v;
    }

    private synchronized Rock solidify() {
        if (rock != null) return rock;
        List<double[]> open = new ArrayList<>();   // upright stretches of it: {x, z, lowest Y, highest Y}
        for (int z = 0; z < depth(); z += 3) for (int x = 0; x < width(); x += 3) for (Span s : spans[z * width() + x]) open.add(new double[]{x0 + x, z0 + z, base + s.lo, base + s.hi});
        for (Tunnel route : routes) { double[] arc = doorArcs(route); for (int i = 0; i + 1 < route.px.length; i++) for (int k = 0; k < 4; k++) {
            double q = k / 4.0, s = route.ps[i] + (route.ps[i + 1] - route.ps[i]) * q;
            if (s > arc[0] && s < arc[1]) continue;
            double px = route.px[i] + (route.px[i + 1] - route.px[i]) * q, pz = route.pz[i] + (route.pz[i + 1] - route.pz[i]) * q, y = host.tunnelFloor(route, s);
            for (int dx = -4; dx <= 4; dx += 4) for (int dz = -4; dz <= 4; dz += 4) open.add(new double[]{px + dx, pz + dz, y, y + 13});
        } }
        double[] lo = {1e9, 1e9, 1e9}, hi = {-1e9, -1e9, -1e9};
        for (double[] o : open) {
            double[] a = {o[0], o[2], o[1]}, b = {o[0], o[3], o[1]};
            for (int i = 0; i < 3; i++) { lo[i] = Math.min(lo[i], a[i]); hi[i] = Math.max(hi[i], b[i]); }
        }
        int[] o = new int[3], n = new int[3];
        for (int i = 0; i < 3; i++) { o[i] = (int) Math.floor(lo[i]) - FREE - STEP; n[i] = (int) Math.ceil((hi[i] - o[i] + FREE + STEP) / STEP) + 1; }
        float[] far = new float[n[0] * n[1] * n[2]], ground = new float[n[0] * n[2]];
        java.util.Arrays.fill(far, FREE);
        int reach = FREE / STEP + 1;
        for (double[] p : open) {
            int cx = (int) Math.round((p[0] - o[0]) / STEP), cz = (int) Math.round((p[1] - o[2]) / STEP);
            for (int z = Math.max(0, cz - reach); z <= Math.min(n[2] - 1, cz + reach); z++) for (int x = Math.max(0, cx - reach); x <= Math.min(n[0] - 1, cx + reach); x++) {
                double flat = Math.hypot(o[0] + x * STEP - p[0], o[2] + z * STEP - p[1]);
                if (flat >= FREE) continue;
                int y0 = Math.max(0, (int) Math.floor((p[2] - FREE - o[1]) / STEP)), y1 = Math.min(n[1] - 1, (int) Math.ceil((p[3] + FREE - o[1]) / STEP));
                for (int y = y0; y <= y1; y++) {
                    double wy = o[1] + y * STEP, up = Math.max(0, Math.max(p[2] - wy, wy - p[3]));
                    int at = (z * n[0] + x) * n[1] + y;
                    far[at] = (float) Math.min(far[at], Math.hypot(flat, up));
                }
            }
        }
        for (int i = 0; i < far.length; i++) far[i] = (float) (1 - smoothstep(SOLID, FREE, far[i]));
        float[] est = new float[ground.length];
        for (int z = 0; z < n[2]; z++) for (int x = 0; x < n[0]; x++) {
            double wx = o[0] + x * STEP, wz = o[2] + z * STEP, gr = ground(host, wx, wz), g = Math.min(gr, host.caveWork.placeGround(wx, wz, gr)), wet = host.waterWork.waterTop(wx, wz);
            est[z * n[0] + x] = (float) (Double.isNaN(wet) ? g : Math.min(g, wet - 12));
        }
        for (int z = 0; z < n[2]; z++) for (int x = 0; x < n[0]; x++) {   // the lowest by: a slope keeps its face
            float g = Float.MAX_VALUE;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) g = Math.min(g, est[Math.max(0, Math.min(n[2] - 1, z + dz)) * n[0] + Math.max(0, Math.min(n[0] - 1, x + dx))]);
            ground[z * n[0] + x] = g;
        }
        return rock = new Rock(o[0], o[1], o[2], n[0], n[1], n[2], far, ground);
    }

    /** The blocks from which the cave is near: {x, z, x, z} of the area {@link #solid} covers. */
    static int[] area(Tunnel t) {
        GridCave g = t.grid;
        double ax = g.x0, az = g.z0, bx = g.x0 + g.width(), bz = g.z0 + g.depth();
        for (int i = 0; i < t.px.length; i++) { ax = Math.min(ax, t.px[i]); az = Math.min(az, t.pz[i]); bx = Math.max(bx, t.px[i]); bz = Math.max(bz, t.pz[i]); }
        int m = FREE + 2 * STEP;
        return new int[]{(int) ax - m, (int) az - m, (int) bx + m, (int) bz + m};
    }

    /** The door a mouth's passage leads to. */
    Door door(Tunnel t, boolean atA) {
        if (t.door != null) return t.door;
        Door a = doors.get(0), b = doors.get(1);
        double mx = atA ? t.px[0] : t.px[t.px.length - 1], mz = atA ? t.pz[0] : t.pz[t.pz.length - 1];
        return Math.hypot(doorX(a) - mx, doorZ(a) - mz) <= Math.hypot(doorX(b) - mx, doorZ(b) - mz) ? a : b;
    }

    /** A cavern's passage, from its door to the mouth at (bx, bz) or the other way: {x[], z[], s[]}. */
    double[][] passageLine(Door d, double bx, double bz, boolean fromDoor) {
        double ax = doorX(d), az = doorZ(d);
        int k = Math.max(1, (int) Math.ceil(Math.hypot(bx - ax, bz - az) / 16));
        double[][] r = new double[3][k + 1];
        for (int i = 0; i <= k; i++) {
            double q = fromDoor ? (double) i / k : 1 - (double) i / k;
            r[0][i] = ax + (bx - ax) * q; r[1][i] = az + (bz - az) * q; r[2][i] = Math.hypot(bx - ax, bz - az) * i / k;
        }
        return r;
    }

    /** The route's line through the map: mouth, door, door, mouth, a point every ~16 blocks: {x[], z[], s[]}. */
    double[][] line(double ax, double az, double bx, double bz) {
        Door p = doors.get(0), q = doors.get(1);
        if (Math.hypot(doorX(p) - ax, doorZ(p) - az) > Math.hypot(doorX(q) - ax, doorZ(q) - az)) { Door o = p; p = q; q = o; }
        double[][] n = {{ax, az}, {doorX(p), doorZ(p)}, {doorX(q), doorZ(q)}, {bx, bz}};
        List<double[]> out = new ArrayList<>(List.of(n[0]));
        for (int i = 0; i < 3; i++) {
            int k = Math.max(1, (int) Math.ceil(Math.hypot(n[i + 1][0] - n[i][0], n[i + 1][1] - n[i][1]) / 16));
            for (int j = 1; j <= k; j++) out.add(new double[]{n[i][0] + (n[i + 1][0] - n[i][0]) * j / k, n[i][1] + (n[i + 1][1] - n[i][1]) * j / k});
        }
        double[][] r = new double[3][out.size()];
        for (int i = 0; i < out.size(); i++) {
            r[0][i] = out.get(i)[0]; r[1][i] = out.get(i)[1];
            if (i > 0) r[2][i] = r[2][i - 1] + Math.hypot(r[0][i] - r[0][i - 1], r[1][i] - r[1][i - 1]);
        }
        return r;
    }

    /** The arc lengths along the route between which the cave stands in for its passage: {first door, second}. */
    double[] doorArcs(Tunnel t) {
        if (t.door != null) return t.endA != null ? new double[2] : new double[]{t.length(), t.length()};
        double[] out = new double[2];
        for (int e = 0; e < 2; e++) {
            Door d = door(t, e == 0);
            double best = Double.MAX_VALUE;
            for (int i = 0; i < t.px.length; i++) {
                double q = Math.hypot(t.px[i] - doorX(d), t.pz[i] - doorZ(d));
                if (q < best) { best = q; out[e] = t.ps[i]; }
            }
        }
        return out;
    }

    /** Whether the cave stands in for the route's passage at arc length s. */
    boolean standsIn(Tunnel t, double s) {
        if (t.door != null) return t.endA != null ? s < 0.5 : s > t.length() - 0.5;   // past the door it ends at
        double[] d = doorArcs(t);
        return s > d[0] && s < d[1];
    }

    /** The passages' floor: from each mouth down (or up) to its door, as soon as a walkable slope can. */
    double floor(Tunnel t, double s, double a, double b) {
        if (t.door != null) return t.endA != null ? passage(b, doorY(t.door), t.length() - s, t.length()) : passage(a, doorY(t.door), s, t.length());
        double[] arc = doorArcs(t);
        double fa = doorY(door(t, true)), fb = doorY(door(t, false));
        if (s <= arc[0]) return passage(a, fa, s, arc[0]);
        if (s >= arc[1]) return passage(b, fb, t.length() - s, t.length() - arc[1]);
        return fa + (fb - fa) * (s - arc[0]) / Math.max(1, arc[1] - arc[0]);
    }
    private static double passage(double mouth, double door, double s, double len) {
        double slope = Math.max(Caves.CLIMB_GRADE, Math.abs(mouth - door) / Math.max(1, len - 12)), by = slope * Math.max(0, s - 6);
        return door <= mouth ? Math.max(door, mouth - by) : Math.min(door, mouth + by);
    }

    /** Whether a box reaches within `m` blocks of the cave's spaces. */
    public boolean touches(int ax, int ay, int az, int bx, int by, int bz, double m) {
        if (base == null || bx < x0 - m || bz < z0 - m || ax > x0 + width() + m || az > z0 + depth() + m) return false;
        for (int f = 0; f < g.length; f++) {
            int y = floorY(f);
            if (by < y - 8 - m || ay > y + (f + 1 < g.length ? heights[f + 1] - heights[f] : 14) + m) continue;
            for (int cz = 0; cz < h; cz++) for (int cx = 0; cx < w; cx++) if (g[f][cz][cx] != '#'
                    && bx >= x0 + cx * cell - m && ax <= x0 + cx * cell + cell + m && bz >= z0 + cz * cell - m && az <= z0 + cz * cell + cell + m) return true;
        }
        return false;
    }
}
