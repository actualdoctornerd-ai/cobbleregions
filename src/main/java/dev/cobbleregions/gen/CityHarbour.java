package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A working port in a city's harbour basin (the build's water joined to the sea, {@link Cities#harbour}): wharves
 * (solid stone-faced platforms carrying a warehouse, cargo stacks and a crane), plank jetties with a boat moored
 * alongside ({@link PortDecorator.Boat}), bollards and lamp posts along the quays, and a breakwater with a lighthouse
 * reaching part way across the basin mouth. The open water stays open: piers take at most a third of the water's
 * width in front of them, and nothing is built within {@value #MOUTH_CLEAR} blocks of the mouth but the breakwater,
 * which closes at most a quarter of it.
 *
 * <p>Planned once per city in world coordinates from the build's harbour mask (so every chunk agrees); each chunk
 * places its own blocks right after the city's tiles and quays (Cities.placeCity).
 */
final class CityHarbour {

    private CityHarbour() {}

    static final int MOUTH_CLEAR = 18;
    static final int WHARF_HALF = 5, JETTY_HALF = 1;

    /** A pier from quay cell (qx, qz) out along (dx, dz) for t = 1..len; lateral l along (-dz, dx). */
    record Pier(boolean wharf, int qx, int qz, int dx, int dz, int len, int seed, boolean boat) {
        int x(int t, int l) { return qx + dx * t - dz * l; }
        int z(int t, int l) { return qz + dz * t + dx * l; }
        int t(int x, int z) { return (x - qx) * dx + (z - qz) * dz; }
        int l(int x, int z) { return -(x - qx) * dz + (z - qz) * dx; }
        int half() { return wharf ? WHARF_HALF : JETTY_HALF; }
        /** The boat: a PortDecorator pier frame whose -l side (its head edge at l = -4) is this jetty's -l edge. */
        PortDecorator.Plan boatFrame(int deckY) {
            int len = 14 + seed % 5;
            int end = 3 + len / 2 + PortDecorator.HEAD_LEN / 2;   // stern at t = 3
            return new PortDecorator.Plan(qx - dz * 3, qz + dx * 3, dx, dz, deckY, 0, 0, end, false, null, true, seed, java.util.Set.of());
        }
    }

    /** The breakwater: cells from the corner land along (ax, az) at rows 0..2 in from the mouth edge (inward (ix, iz)), a lighthouse at its tip. */
    record Mole(int cx, int cz, int ax, int az, int ix, int iz, int len) {
        int x(int i, int j) { return cx + ax * i + ix * j; }
        int z(int i, int j) { return cz + az * i + iz * j; }
        int[] light(int base) { return new int[]{x(len + 2, 3), z(len + 2, 3), base, -ax, -az}; }
    }

    static final class Dress {
        final List<Pier> piers = new ArrayList<>();
        Mole mole;
        boolean[][] water, quayEdge, keep;   // world (x - minX, z - minZ)
    }

    private static final Map<Cities.Plan, Dress> DRESS = new ConcurrentHashMap<>();
    private static final Dress NONE = new Dress();

    static Dress of(Cities.Plan p, boolean[][] harbour, int sea, int base) {
        Dress d = DRESS.get(p);
        if (d != null) return d == NONE ? null : d;
        synchronized (DRESS) {
            d = DRESS.get(p);
            if (d == null) {
                try { d = plan(p, harbour, sea, base); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] {}: harbour dressing could not be planned: {}", p.town.name, e.toString()); }
                DRESS.put(p, d == null ? NONE : d);
            }
            return d == NONE ? null : d;
        }
    }

    private static int hash(int x, int z) { int h = x * 73856093 ^ z * 19349663; h ^= h >>> 13; return (h * 0x5bd1e995) >>> 1; }

    private static Dress plan(Cities.Plan p, boolean[][] harbour, int sea, int base) {
        int W = p.maxX - p.minX + 1, D = p.maxZ - p.minZ + 1;
        boolean[][] h = new boolean[W][D];
        int n = 0;
        for (int i = 0; i < W; i++) for (int j = 0; j < D; j++) {
            int[] lt = p.local(p.minX + i, p.minZ + j);
            if (lt[0] >= 0 && lt[1] >= 0 && lt[0] < p.meta.sx && lt[1] < p.meta.sz && harbour[lt[0]][lt[1]]) { h[i][j] = true; n++; }
        }
        if (n < Cities.HARBOUR_MIN) return null;
        Dress d = new Dress();
        d.water = h;
        d.quayEdge = new boolean[W][D];
        d.keep = new boolean[W][D];
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        // the mouth: harbour cells on the build's edge; its biggest side
        int[] sideCount = new int[4];
        for (int i = 0; i < W; i++) for (int j = 0; j < D; j++) if (h[i][j]) {
            if (i == W - 1) sideCount[0]++; if (i == 0) sideCount[1]++; if (j == D - 1) sideCount[2]++; if (j == 0) sideCount[3]++;
        }
        int ms = 0;
        for (int k = 1; k < 4; k++) if (sideCount[k] > sideCount[ms]) ms = k;
        int[] out = dirs[ms];
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int a = 0; a < (out[0] != 0 ? D : W); a++) {
            int i = out[0] > 0 ? W - 1 : out[0] < 0 ? 0 : a, j = out[1] > 0 ? D - 1 : out[1] < 0 ? 0 : a;
            if (h[i][j]) { lo = Math.min(lo, a); hi = Math.max(hi, a); }
        }
        boolean[][] near = new boolean[W][D];   // within MOUTH_CLEAR of the mouth
        if (lo <= hi) for (int i = 0; i < W; i++) for (int j = 0; j < D; j++) {
            int depth = out[0] > 0 ? W - 1 - i : out[0] < 0 ? i : out[1] > 0 ? D - 1 - j : j;
            int a = out[0] != 0 ? j : i;
            if (depth < MOUTH_CLEAR && a >= lo - MOUTH_CLEAR / 2 && a <= hi + MOUTH_CLEAR / 2) near[i][j] = true;
        }
        java.util.function.BiPredicate<Integer, Integer> wet = (x, z) -> {
            int i = x - p.minX, j = z - p.minZ;
            return i >= 0 && j >= 0 && i < W && j < D && h[i][j];
        };
        boolean[][] used = new boolean[W][D];
        // quay edges and pier candidates
        record Cand(int x, int z, int dx, int dz, int run, int hash) {}
        List<Cand> cands = new ArrayList<>();
        for (int i = 0; i < W; i++) for (int j = 0; j < D; j++) {
            if (h[i][j]) continue;
            for (int[] dd : dirs) {
                int x = p.minX + i, z = p.minZ + j;
                if (!wet.test(x + dd[0], z + dd[1])) continue;
                d.quayEdge[i][j] = true;
                int run = 0;
                while (run < 400 && wet.test(x + dd[0] * (run + 1), z + dd[1] * (run + 1))) run++;
                if (x + dd[0] * (run + 1) < p.minX || x + dd[0] * (run + 1) > p.maxX || z + dd[1] * (run + 1) < p.minZ || z + dd[1] * (run + 1) > p.maxZ) run = 400; // open to the sea
                if (run >= 24) cands.add(new Cand(x, z, dd[0], dd[1], run, hash(x, z)));
            }
        }
        cands.sort((a, b) -> a.hash() != b.hash() ? Integer.compare(a.hash(), b.hash()) : Integer.compare(a.x() * 31 + a.z(), b.x() * 31 + b.z()));
        int wantWharves = n >= 12000 ? 3 : n >= 6000 ? 2 : 1, wantJetties = Math.min(10, 2 + n / 2000);
        int seedBase = p.town.name.hashCode() & 0x7fffffff;
        for (int pass = 0; pass < 2; pass++) {
            boolean wharf = pass == 0;
            int want = wharf ? wantWharves : wantJetties, got = 0;
            // wharves: the deepest water first (long open quays); jetties: spread by hash order
            List<Cand> order = new ArrayList<>(cands);
            if (wharf) order.sort((a, b) -> Integer.compare(Math.min(b.run(), 200), Math.min(a.run(), 200)) != 0 ? Integer.compare(Math.min(b.run(), 200), Math.min(a.run(), 200)) : Integer.compare(a.hash(), b.hash()));
            for (Cand c : order) {
                if (got >= want) break;
                int len = wharf ? Math.max(16, Math.min(22, Math.min(c.run(), 200) / 3)) : Math.max(10, Math.min(16, Math.min(c.run(), 200) / 4));
                if (len > Math.min(c.run(), 200) / 3 + (wharf ? 0 : 2)) continue;
                int half = wharf ? WHARF_HALF : JETTY_HALF;
                Pier pr = new Pier(wharf, c.x(), c.z(), c.dx(), c.dz(), len, (seedBase + got * 977 + (wharf ? 13 : 0)) & 0x7fffffff, !wharf);
                // footprint plus a margin of open water; a jetty also needs room for its boat on the -l side
                int lMin = wharf ? -half - 4 : -11, lMax = half + (wharf ? 10 : 4), tMax = wharf ? len + 4 : Math.max(len + 4, 22);
                boolean ok = true;
                for (int t = 1; t <= tMax && ok; t++) for (int l = lMin; l <= lMax && ok; l++) {
                    int x = pr.x(t, l), z = pr.z(t, l), i = x - p.minX, j = z - p.minZ;
                    if (!wet.test(x, z) || used[i][j] || near[i][j]) ok = false;
                }
                // its root: two quay cells either side free of other piers
                for (int l = -half - 2; l <= half + 2 && ok; l++) {
                    int x = pr.x(0, l), z = pr.z(0, l), i = x - p.minX, j = z - p.minZ;
                    if (i < 0 || j < 0 || i >= W || j >= D || used[i][j]) ok = false;
                }
                if (!ok) continue;
                for (int t = 0; t <= tMax + 4; t++) for (int l = lMin - 4; l <= lMax + 4; l++) {
                    int i = pr.x(t, l) - p.minX, j = pr.z(t, l) - p.minZ;
                    if (i >= 0 && j >= 0 && i < W && j < D) used[i][j] = true;
                }
                for (int l = -half - 1; l <= half + 1; l++) {   // no bollard in front of the pier
                    int i = pr.x(0, l) - p.minX, j = pr.z(0, l) - p.minZ;
                    if (i >= 0 && j >= 0 && i < W && j < D) d.keep[i][j] = true;
                }
                d.piers.add(pr);
                got++;
            }
        }
        // the breakwater: from one end of the mouth a quarter of the way across, a lighthouse on its tip
        int mw = hi - lo + 1;
        if (lo <= hi && mw >= 24) {
            int ml = Math.max(6, Math.min(40, mw / 4 - 5));
            // from the corner just outside the mouth span (the lo end, or the hi end if lo is the build's corner), along the
            // mouth into the span; inward = -out. A mouth that is a whole side starts at the build's corner.
            int sizeA = out[0] != 0 ? D : W;
            boolean fromHi = lo == 0 && hi + 1 < sizeA;
            int a0 = fromHi ? hi + 1 : lo - 1, sgn = fromHi ? -1 : 1;
            int ci = out[0] > 0 ? W - 1 : out[0] < 0 ? 0 : a0, cj = out[1] > 0 ? D - 1 : out[1] < 0 ? 0 : a0;
            int ax = out[0] != 0 ? 0 : sgn, az = out[0] != 0 ? sgn : 0;
            Mole mo = new Mole(p.minX + ci, p.minZ + cj, ax, az, -out[0], -out[1], ml);
            boolean ok = true;
            for (int i = 1; i <= ml + 5 && ok; i++) for (int j = 0; j <= 6 && ok; j++) ok = wet.test(mo.x(i, j), mo.z(i, j));
            if (ok) d.mole = mo;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: harbour dressing: {} water columns, mouth {} wide facing {}, {} wharves, {} jetties{}", p.town.name, n, Math.max(0, mw),
                Direction.fromDelta(out[0], 0, out[1]), d.piers.stream().filter(Pier::wharf).count(), d.piers.stream().filter(q -> !q.wharf()).count(),
                d.mole == null ? ", no breakwater" : ", breakwater " + d.mole.len() + " long with a lighthouse at " + d.mole.light(base)[0] + " " + d.mole.light(base)[1]);
        for (Pier q : d.piers) CobbleRegions.LOG.info("[Cobble Regions] {}:   {} from {} {} towards {}, {} long", p.town.name, q.wharf() ? "wharf" : "jetty", q.qx(), q.qz(), Direction.fromDelta(q.dx(), 0, q.dz()), q.len());
        return d;
    }

    // ------------------------------------------------------------------------------------ building

    static void place(WorldGenLevel level, ChunkPos cp, Cities.Plan p, boolean[][] harbour, int sea, int base) {
        Dress d = of(p, harbour, sea, base);
        if (d == null) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int S = base + 1;
        // bollards and lamp posts along the quays
        int x0 = Math.max(cp.getMinBlockX(), p.minX), x1 = Math.min(cp.getMaxBlockX(), p.maxX), z0 = Math.max(cp.getMinBlockZ(), p.minZ), z1 = Math.min(cp.getMaxBlockZ(), p.maxZ);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int i = x - p.minX, j = z - p.minZ;
            if (!d.quayEdge[i][j] || d.keep[i][j]) continue;
            int k = Math.floorMod(x + z, 12);
            if (k != 0 && k != 6) continue;
            m.set(x, base, z);
            if (!level.getBlockState(m).blocksMotion()) continue;
            boolean free = true;
            for (int y = S; y <= S + 3 && free; y++) { m.set(x, y, z); free = level.getBlockState(m).isAir(); }
            if (!free) continue;
            if (k == 0) lamp(level, m, x, S, z);
            else put(level, m, x, S, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        }
        for (Pier q : d.piers) {
            if (q.wharf()) wharf(level, m, cp, q, sea, base);
            else jetty(level, m, cp, q, sea, base);
        }
        if (d.mole != null) mole(level, m, cp, d.mole, base);
    }

    private static boolean in(ChunkPos cp, int x, int z) { return (x >> 4) == cp.x && (z >> 4) == cp.z; }

    private static void put(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        level.setBlock(m, st, 2);
    }

    /** From y down through water and air to the seabed. */
    private static void down(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        for (int yy = y; yy > level.getMinBuildHeight(); yy--) {
            m.set(x, yy, z);
            BlockState o = level.getBlockState(m);
            if (o.blocksMotion() && o.getFluidState().isEmpty()) return;
            level.setBlock(m, st, 2);
        }
    }

    private static void lamp(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z) {
        put(level, m, x, y, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        put(level, m, x, y + 1, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        put(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
    }

    private static Direction dir(int dx, int dz) { return Direction.fromDelta(dx, 0, dz); }

    /** A plank jetty: steps down from the quay to one above the water, log piles, lamp posts; a boat moored on its -l side. */
    private static void jetty(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Pier q, int sea, int base) {
        int deck = Math.min(base, sea + 1), steps = base - deck;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        Direction toLand = dir(-q.dx(), -q.dz());
        for (int t = 1; t <= q.len(); t++) for (int l = -JETTY_HALF; l <= JETTY_HALF; l++) {
            int x = q.x(t, l), z = q.z(t, l);
            if (!in(cp, x, z)) continue;
            int y = t <= steps ? base - t : deck;
            for (int yy = y + 1; yy <= base + 4; yy++) put(level, m, x, yy, z, Blocks.AIR.defaultBlockState());
            put(level, m, x, y, z, t <= steps && t < steps ? Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toLand) : planks);
            if (t <= steps) down(level, m, x, y - 1, z, planks);
            else if (Math.abs(l) == JETTY_HALF && (t % 3 == 0 || t == q.len())) down(level, m, x, y - 1, z, log);
            // lamp posts at the end and along the +l side (the boat's gangway comes aboard on the -l side)
            if ((t == q.len() && l != 0) || (t > steps && t < q.len() && t % 6 == 0 && l == JETTY_HALF)) lamp(level, m, x, y + 1, z);
        }
        if (q.boat()) PortDecorator.Boat.build(level, m, q.boatFrame(sea + 1), cp);
    }

    /**
     * A wharf: a solid stone-faced platform level with the quay, with a warehouse (gable roof, doors at both ends), cargo
     * stacks, a crane at the seaward corner swinging out over the water, bollards and lamp posts round its edge.
     */
    private static void wharf(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Pier q, int sea, int base) {
        int S = base + 1, L = q.len(), H = WHARF_HALF;
        BlockState air = Blocks.AIR.defaultBlockState();
        Block[][] styles = {   // wall, corner, roof stairs, roof slab, gable
                {Blocks.BRICKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB},
                {Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB},
                {Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.STRIPPED_SPRUCE_LOG, Blocks.CUT_COPPER_STAIRS, Blocks.CUT_COPPER_SLAB}};
        Block[] st = styles[q.seed() % styles.length];
        int w0 = 3, w1 = Math.min(13, L - 6);   // warehouse t range; |l| <= 3
        Direction lPlus = dir(-q.dz(), q.dx()), lMinus = lPlus.getOpposite();
        for (int t = 1; t <= L; t++) for (int l = -H; l <= H; l++) {
            int x = q.x(t, l), z = q.z(t, l);
            if (!in(cp, x, z)) continue;
            boolean edge = Math.abs(l) == H || t == L;
            for (int y = S; y <= S + 14; y++) put(level, m, x, y, z, air);
            down(level, m, x, base - 1, z, edge ? Cities.quay(x, 0, z) : Blocks.STONE.defaultBlockState());
            if (edge) for (int y = base - 1; y >= sea - 8; y--) { m.set(x, y, z); if (!level.getBlockState(m).is(Blocks.STONE)) level.setBlock(m, Cities.quay(x, y, z), 2); }
            put(level, m, x, base, z, (edge ? Blocks.POLISHED_ANDESITE : ((t + l) % 7 == 0 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE)).defaultBlockState());
            // bollards round the edge, lamp posts at the corners
            if (edge && (t == L && Math.abs(l) == H || t == 2 && Math.abs(l) == H)) lamp(level, m, x, S, z);
            else if (edge && ((Math.abs(l) == H && t % 5 == 0) || (t == L && l % 4 == 0)) && !(t >= L - 2 && l > 0)) put(level, m, x, S, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
            // the warehouse
            if (t >= w0 && t <= w1 && Math.abs(l) <= 3) {
                int a = Math.abs(l);
                boolean wall = a == 3 || t == w0 || t == w1, corner = a == 3 && (t == w0 || t == w1);
                boolean door = (t == w0 || t == w1) && a <= 1;
                for (int y = S; y <= S + 4; y++) {
                    if (!wall) break;
                    BlockState b;
                    if (corner) b = st[1].defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
                    else if (door && y <= S + 2) b = air;
                    else if (a == 3 && y == S + 2 && (t - w0) % 3 == 0) b = Blocks.GLASS_PANE.defaultBlockState();
                    else b = st[0].defaultBlockState();
                    put(level, m, x, y, z, b);
                }
                // gable roof along t
                for (int k = 0; k <= 3; k++) {
                    int y = S + 5 + k;
                    if (a == 3 - k && k < 3) put(level, m, x, y, z, st[2].defaultBlockState().setValue(StairBlock.FACING, l < 0 ? lPlus : lMinus));
                    else if (a == 0 && k == 3) put(level, m, x, y, z, st[3].defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    else if ((t == w0 || t == w1) && a < 3 - k) put(level, m, x, y, z, st[0].defaultBlockState());
                }
                // inside: barrels along the walls, a lantern
                if (!wall && a == 2 && (t - w0) % 2 == 0) { put(level, m, x, S, z, Blocks.BARREL.defaultBlockState()); if ((t - w0) % 4 == 0) put(level, m, x, S + 1, z, Blocks.BARREL.defaultBlockState()); }
                if (!wall && a == 0 && t == (w0 + w1) / 2) put(level, m, x, S, z, Blocks.LANTERN.defaultBlockState());
            }
            // cargo: crates and barrels stacked on the apron past the warehouse
            int u = t - (w1 + 2);
            if (u >= 0 && t <= L - 3 && l >= -4 && l <= -1) {
                int hgt = 1 + Math.floorMod(q.seed() + t * 3 + l * 5, 3);
                for (int y = 0; y < hgt; y++) {
                    BlockState c = ((t + l + y) & 1) == 0 ? Blocks.BARREL.defaultBlockState() : ((t + y) % 3 == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                    put(level, m, x, S + y, z, c);
                }
            }
        }
        // the crane: a yellow mast at the seaward +l corner, its jib out over the water along +l, a load on a chain
        int mt = L - 1, ml = H - 1, top = S + 11;
        BlockState yellow = Blocks.YELLOW_CONCRETE.defaultBlockState();
        for (int y = S; y <= top; y++) { int x = q.x(mt, ml), z = q.z(mt, ml); if (in(cp, x, z)) put(level, m, x, y, z, yellow); }
        for (int l = ml - 3; l <= ml + 9; l++) {
            int x = q.x(mt, l), z = q.z(mt, l);
            if (!in(cp, x, z)) continue;
            put(level, m, x, top + 1, z, yellow);
            if (l == ml - 3 || l == ml - 2) put(level, m, x, top, z, Blocks.BLACK_CONCRETE.defaultBlockState());   // counterweight
            if (l == ml + 1) { put(level, m, x, top, z, Blocks.YELLOW_STAINED_GLASS.defaultBlockState()); put(level, m, x, top - 1, z, Blocks.YELLOW_STAINED_GLASS.defaultBlockState()); }   // cab
            if (l == ml + 8) {
                for (int y = top; y >= top - 5; y--) put(level, m, x, y, z, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
                put(level, m, x, top - 6, z, Blocks.BARREL.defaultBlockState());
            }
        }
        { int x = q.x(mt, ml), z = q.z(mt, ml); if (in(cp, x, z)) put(level, m, x, top + 2, z, Blocks.LIGHTNING_ROD.defaultBlockState()); }
    }

    /** The breakwater: a stone-faced mole level with the quay, bollards along it, the harbour lighthouse on its tip. */
    private static void mole(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Mole mo, int base) {
        for (int i = 1; i <= mo.len(); i++) for (int j = 0; j <= 2; j++) {
            int x = mo.x(i, j), z = mo.z(i, j);
            if (!in(cp, x, z)) continue;
            for (int y = base + 1; y <= base + 6; y++) put(level, m, x, y, z, Blocks.AIR.defaultBlockState());
            down(level, m, x, base - 1, z, j == 1 ? Blocks.STONE.defaultBlockState() : Cities.quay(x, 0, z));
            put(level, m, x, base, z, (j == 1 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE).defaultBlockState());
            if (j != 1 && i % 5 == 0) put(level, m, x, base + 1, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        }
        PortDecorator.lighthouse(level, m, mo.light(base), cp);
    }
}
