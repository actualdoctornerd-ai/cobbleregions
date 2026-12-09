package dev.cobbleregions.gen;

import dev.cobbleregions.util.Noise;
import dev.cobbleregions.world.Landmark;
import dev.cobbleregions.world.Port;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.SeaRoute;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.world.Tunnel;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.world.Landmass;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Subtle waymarkers along the Surf (sea) routes, which are otherwise open water:
 * <ul>
 *   <li>an underwater path 3-5 blocks wide on the seabed along the route's centre line, in a seabed material that
 *       contrasts with the natural one (clay, calcite, prismarine and coral bits in warm seas; sand or gravel in temperate
 *       seas; gravel or stone in cold seas), so it reads on a minimap and from above in clear water;</li>
 *   <li>every 40-80 blocks (varied) a small natural rock beside the path, rising from the seabed to 1-3 blocks above the
 *       water, never on the centre line;</li>
 *   <li>now and then sea pickles or a lily pad (warm seas) or a short kelp stalk (other seas) at the path's edge.</li>
 * </ul>
 * The routes come from the {@code W} (water route) tiles of each landmass's features overlay: the tiles are joined into
 * chains, simplified back to the atlas's straight legs, rounded and given broad meanders (like the land roads, see
 * Places.wobble) and turned into a smooth Catmull-Rom curve. With a places file (the converter's own Surf routes) two
 * routes meeting out at sea are one chain, a route ending on another's line is snapped onto it, an end at sea that
 * meets nothing is led to the nearest place, and a route ending in a town with a pier comes in along the pier's line
 * (see planned). Rocks and edge life keep away from land, towns, harbours and roads (they fade out over 30-60 blocks);
 * the path itself runs on to the shore at each landing (S-01). The water is never filled: only seabed blocks are swapped and the rocks are
 * the only blocks above the surface. Everything follows from the route geometry and block-coordinate hashes, and each
 * chunk only touches its own columns, so neighbouring chunks agree.
 */
public final class SeaRoutes {
    private SeaRoutes() {}

    static final double JOIN_TILES = 4.0;       // W tile gaps (across a small island or coast jag) bridged up to this many tiles
    static final double SIMPLIFY_TILES = 0.75;  // Douglas-Peucker tolerance that recovers the atlas's straight legs
    static final double BEND_MIN = 170, BEND_MAX = 330;
    static final double HALF_WIDTH = 8.0, HALF_WIDTH_VAR = 2.0; // a broad band 12-20 blocks wide: the suggestion of a route, not a road
    static final double STONE_GAP_MIN = 28, STONE_GAP_MAX = 55;
    /** Along the path the seabed is raised (sloping sides) to at most this many blocks under the surface, so it shows from above. */
    static final int MAX_DEPTH = 9;
    static final int MARGIN = 26; // blocks around a chunk a chain must come within to matter
    private static final boolean DEBUG = Boolean.getBoolean("cobbleregions.seaRoutesDebug");

    /** A smoothed sea route chain. */
    static final class Chain {
        final String name;
        final long seed;
        final double[] px, pz, ps;
        final double minX, minZ, maxX, maxZ;
        final double[] strength; // per polyline point, lazily (NaN = not yet)
        final List<double[]> stones = new ArrayList<>(); // {s, x, z, nx, nz, h, shape}
        /** Arc length where the chain leaves the land at its start / reaches it at its end (NaN: that end is out at sea). */
        double shoreA = Double.NaN, shoreB = Double.NaN;
        Chain(String name, long seed, double[] px, double[] pz) {
            this.name = name; this.seed = seed; this.px = px; this.pz = pz;
            ps = new double[px.length];
            double a = Double.MAX_VALUE, b = Double.MAX_VALUE, c = -Double.MAX_VALUE, d = -Double.MAX_VALUE;
            for (int i = 0; i < px.length; i++) {
                if (i > 0) ps[i] = ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
                a = Math.min(a, px[i]); c = Math.max(c, px[i]); b = Math.min(b, pz[i]); d = Math.max(d, pz[i]);
            }
            minX = a; minZ = b; maxX = c; maxZ = d;
            strength = new double[px.length];
            java.util.Arrays.fill(strength, Double.NaN);
        }
        double length() { return ps[ps.length - 1]; }
        /** {x, z, tx, tz, index} at arc length s. */
        double[] at(double s) {
            s = Math.max(0, Math.min(length(), s));
            int lo = 0, hi = ps.length - 1;
            while (hi - lo > 1) { int mid = (lo + hi) >>> 1; if (ps[mid] <= s) lo = mid; else hi = mid; }
            double L = ps[hi] - ps[lo], t = L > 0 ? (s - ps[lo]) / L : 0;
            double dx = px[hi] - px[lo], dz = pz[hi] - pz[lo], dd = Math.hypot(dx, dz);
            if (dd < 1e-9) { dx = 1; dz = 0; dd = 1; }
            return new double[]{px[lo] + dx * t, pz[lo] + dz * t, dx / dd, dz / dd, t < 0.5 ? lo : hi};
        }
        double halfWidth(double s) { return HALF_WIDTH + HALF_WIDTH_VAR * Noise.value1(seed, s / 18.0); }
    }

    private record Data(CobbleRegionsState state, List<Chain> chains, Map<Long, List<double[]>> roadGrid) {}
    private static volatile Data data;

    private static Data data(CobbleRegionsState s) {
        Data d = data;
        if (d != null && d.state == s) return d;
        synchronized (SeaRoutes.class) {
            d = data;
            if (d != null && d.state == s) return d;
            d = build(s);
            data = d;
            return d;
        }
    }

    // ------------------------------------------------------------------------------------ building the routes

    private static Data build(CobbleRegionsState s) {
        List<Chain> chains = new ArrayList<>();
        List<CobbleRegionsConfig.LandmassDef> defs = s.mask.cfg.landmasses;
        for (int i = 0; i < s.mask.landmasses.size() && i < defs.size(); i++) {
            Landmass lm = s.mask.landmasses.get(i);
            String features = defs.get(i).features();
            try {
                List<Chain> mine;
                if (lm.places != null && !lm.places.seaRoutes.isEmpty()) {
                    mine = SeaRoutePlanner.planned(s.mask, lm); // the converter's own Surf routes (places.json, kind "sea")
                } else {
                    if (features == null || CobbleRegionsState.dataDir == null) continue;
                    mine = SeaRoutePlanner.chainsOf(s, lm, ConfigLoader.readMatrix(CobbleRegionsState.dataDir, features)); // older atlases: from W tiles
                }
                chains.addAll(mine);
                double total = 0; for (Chain c : mine) total += c.length();
                CobbleRegions.LOG.info("[Cobble Regions] Sea routes on {}: {} stretches, {} blocks, {} rocks", lm.name, mine.size(), (int) total,
                        mine.stream().mapToInt(c -> c.stones.size()).sum());
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] Sea routes on {} failed", lm.name, e);
            }
        }
        // Road centre lines (where they are built: bridges, or on and near land), for keeping the sea markers away.
        Map<Long, List<double[]>> grid = new HashMap<>();
        for (Places p : s.places) for (Road r : p.roads) {
            double L = r.length();
            for (double t = 0; t <= L; t += 8) {
                double[] q = r.at(t);
                if (!r.bridgeRoute && s.mask.sample(q[0], q[1]).land() < 0.15) continue; // a Surf gap: open water
                grid.computeIfAbsent(cellKey(q[0], q[1]), k -> new ArrayList<>()).add(new double[]{q[0], q[1]});
            }
        }
        Data out = new Data(s, chains, grid);
        if (DEBUG) for (Chain c : chains) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < c.px.length; i += 6) sb.append(String.format(" %d,%d:%.2f", (int) c.px[i], (int) c.pz[i], strength(s, out, c, i)));
            CobbleRegions.LOG.info("[Cobble Regions] {} ({} blocks):{}", c.name, (int) c.length(), sb);
        }
        return out;
    }

    /** The 64-block cell of the road grid (Data.roadGrid) holding (x, z). */
    private static long cellKey(double x, double z) { return ((long) Math.floorDiv((long) Math.floor(x), 64) << 32) ^ (Math.floorDiv((long) Math.floor(z), 64) & 0xFFFFFFFFL); }

    /** S-01/S-02 landing audit for validateRegions ({@link SeaRoutePlanner#audit}): the failures, one line per chain printed. */
    public static List<String> audit(WorldMask mask, Landmass lm) { return SeaRoutePlanner.audit(mask, lm); }

    // ------------------------------------------------------------------------------------ where markers may go

    /** 0 (none) .. 1 (full markers) at a point on a route: fades out near land, towns, harbours and built roads. */
    private static double strength(CobbleRegionsState s, Data d, Chain ch, int i) {
        double v = ch.strength[i];
        if (!Double.isNaN(v)) return v;
        double x = ch.px[i], z = ch.pz[i];
        // Coast: land = Noise.smoothstep(-64, 64, blocks from the shore), so 0.23 is ~24 blocks out to sea and 0.09 ~40.
        double land = s.mask.sample(x, z).land();
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2;
            land = Math.max(land, s.mask.sample(x + Math.cos(a) * 8, z + Math.sin(a) * 8).land());
        }
        double f = 1 - Noise.smoothstep(0.12, 0.30, land);   // ~33 blocks out to sea at full strength, none within ~18
        for (Places p : s.places) {
            for (Town t : p.towns) {
                if (Math.abs(x - t.cx) > t.radius + 300 || Math.abs(z - t.cz) > t.radius + 300) continue;
                f = Math.min(f, Noise.smoothstep(32, 72, p.distanceToTown(t, x, z)));
            }
            for (Port pt : p.ports) f = Math.min(f, Noise.smoothstep(60, 100, Math.hypot(x - pt.x, z - pt.z)));
        }
        double road = Double.MAX_VALUE;
        long cx = Math.floorDiv((long) Math.floor(x), 64), cz = Math.floorDiv((long) Math.floor(z), 64);
        for (long a = cx - 2; a <= cx + 2; a++) for (long b = cz - 2; b <= cz + 2; b++) {
            List<double[]> l = d.roadGrid.get((a << 32) ^ (b & 0xFFFFFFFFL));
            if (l != null) for (double[] q : l) road = Math.min(road, Math.hypot(x - q[0], z - q[1]));
        }
        f = Math.min(f, Noise.smoothstep(20, 44, road));
        ch.strength[i] = f;
        return f;
    }

    // ------------------------------------------------------------------------------------ decoration

    private enum Climate { WARM, TEMPERATE, COLD }

    public static void decorate(WorldGenLevel level, ChunkAccess chunk) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null) return;
        Data d = data(s);
        if (d.chains.isEmpty()) return;
        ChunkPos cp = chunk.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        List<Chain> near = new ArrayList<>();
        for (Chain c : d.chains) if (c.maxX >= x0 - MARGIN && c.minX <= x1 + MARGIN && c.maxZ >= z0 - MARGIN && c.minZ <= z1 + MARGIN) near.add(c);
        if (near.isEmpty()) return;
        // Segments that come close to this chunk: {chain index, segment index}.
        List<int[]> segs = new ArrayList<>();
        for (int ci = 0; ci < near.size(); ci++) {
            Chain c = near.get(ci);
            for (int i = 0; i + 1 < c.px.length; i++) {
                double sx0 = Math.min(c.px[i], c.px[i + 1]), sx1 = Math.max(c.px[i], c.px[i + 1]);
                double sz0 = Math.min(c.pz[i], c.pz[i + 1]), sz1 = Math.max(c.pz[i], c.pz[i + 1]);
                if (sx1 >= x0 - MARGIN && sx0 <= x1 + MARGIN && sz1 >= z0 - MARGIN && sz0 <= z1 + MARGIN) segs.add(new int[]{ci, i});
            }
        }
        int sea = level.getSeaLevel() - 1; // top water block
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        if (!segs.isEmpty()) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            double best = Double.MAX_VALUE, bestS = 0; Chain bc = null; int bi = 0;
            for (int[] sg : segs) {
                Chain c = near.get(sg[0]);
                int i = sg[1];
                double ax = c.px[i], az = c.pz[i], dx = c.px[i + 1] - ax, dz = c.pz[i + 1] - az, l2 = dx * dx + dz * dz;
                double t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((x + 0.5 - ax) * dx + (z + 0.5 - az) * dz) / l2));
                double dd = Math.hypot(x + 0.5 - ax - dx * t, z + 0.5 - az - dz * t);
                if (dd < best) { best = dd; bc = c; bestS = c.ps[i] + (c.ps[i + 1] - c.ps[i]) * t; bi = t < 0.5 ? i : i + 1; }
            }
            if (bc == null || best > 24) continue;
            double base = strength(s, d, bc, bi);
            // Toward a landing the path runs on to the shore (its town, pier or road; S-01) whatever the land, town,
            // harbour and road fades say: they only keep the rocks and the edge life away. Not into a river or lake.
            double land = SeaRoutePlanner.landing(bc, bestS), f = Math.max(base, land);
            if (f <= 0.02) continue;
            if (land > base && s.column(x, z).hasWater()) continue;
            double hw = bc.halfWidth(bestS) * (0.55 + 0.45 * f);
            int yb = seabed(chunk, m, x, z, sea);
            if (yb == Integer.MIN_VALUE || sea - yb < 2) continue;
            if (f >= 0.3 && sea - yb > MAX_DEPTH) {
                // A path 12+ blocks down hardly shows: the seabed rises under it to MAX_DEPTH, its sides sloping back down.
                int target = (int) Math.floor(sea - MAX_DEPTH - Math.max(0, best - hw) * 1.3);
                m.set(x, yb, z);
                if (target > yb && natural(chunk.getBlockState(m))) {
                    Climate c0 = climate(level, m.set(x, sea, z));
                    BlockState fill = c0 == Climate.COLD ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
                    for (int y = yb + 1; y <= target; y++) {
                        m.set(x, y, z);
                        BlockState st = chunk.getBlockState(m);
                        if (!(st.is(Blocks.WATER) || st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT) || st.is(Blocks.SEAGRASS) || st.is(Blocks.TALL_SEAGRASS))) break;
                        level.setBlock(m, y < target ? Blocks.STONE.defaultBlockState() : fill, 2);
                        yb = y;
                    }
                }
            }
            if (best > 13) continue;
            m.set(x, yb, z);
            BlockState bed = chunk.getBlockState(m);
            if (!natural(bed)) continue;
            Climate cl = climate(level, m.set(x, sea, z));
            long h = Noise.hash(x, z, 0x5EA);
            double u = Noise.unit(h);
            // Soft, dithered edges: densest along the centre, thinning out over the outer half of the band and a little
            // past it, so the band fades into the natural seabed.
            double edge = best > hw + 3 ? 0 : (best < 0.25 * hw ? 0.97 : 0.85) * (1 - Noise.smoothstep(0.3 * hw, hw + 3, best));
            if (edge > 0 && Noise.unit(Noise.mix(h + 1)) < edge && Noise.unit(Noise.mix(h + 2)) < Math.min(1, f * 1.6)) {
                m.set(x, yb - 1, z);
                BlockState below = chunk.getBlockState(m);
                boolean firm = !below.isAir() && below.getFluidState().isEmpty();
                BlockState mat = pathBlock(cl, bed, u, firm);
                set(level, m, x, yb, z, mat);
                for (int y = yb + 1; y <= sea; y++) { // clear plants over the path so it shows from above
                    m.set(x, y, z);
                    BlockState st = chunk.getBlockState(m);
                    if (st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT) || st.is(Blocks.SEAGRASS) || st.is(Blocks.TALL_SEAGRASS) || st.is(Blocks.SEA_PICKLE))
                        level.setBlock(m, Blocks.WATER.defaultBlockState(), 2);
                }
            } else if (best > hw + 0.8 && best <= hw + 3 && base >= 0.9) {
                // A little life along the path's edge.
                double r = Noise.unit(Noise.mix(h + 3));
                m.set(x, yb + 1, z);
                boolean water = chunk.getBlockState(m).is(Blocks.WATER);
                if (cl == Climate.WARM && r < 0.03 && water && bed.isFaceSturdy(chunk, m.set(x, yb, z), net.minecraft.core.Direction.UP)) {
                    set(level, m, x, yb + 1, z, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + (int) (Noise.unit(Noise.mix(h + 4)) * 3)).setValue(SeaPickleBlock.WATERLOGGED, true));
                } else if (cl == Climate.WARM && r > 0.992 && sea - yb <= 8) {
                    m.set(x, sea + 1, z);
                    if (chunk.getBlockState(m).isAir() && chunk.getBlockState(m.set(x, sea, z)).is(Blocks.WATER)) set(level, m, x, sea + 1, z, Blocks.LILY_PAD.defaultBlockState());
                } else if (cl == Climate.TEMPERATE && r < 0.035 && water && sea - yb >= 6) {
                    int top = Math.min(yb + 2 + (int) (Noise.unit(Noise.mix(h + 5)) * 5), sea - 3);
                    for (int y = yb + 1; y <= top; y++) {
                        m.set(x, y, z);
                        if (!chunk.getBlockState(m).is(Blocks.WATER)) break;
                        level.setBlock(m, y == top ? Blocks.KELP.defaultBlockState() : Blocks.KELP_PLANT.defaultBlockState(), 2);
                    }
                }
            }
        }
        // Rocks breaking the surface beside the path.
        for (Chain c : near) for (double[] st : c.stones) {
            if (st[1] < x0 - 3 || st[1] > x1 + 3 || st[2] < z0 - 3 || st[2] > z1 + 3) continue;
            double[] q = c.at(st[0]);
            double f = strength(s, d, c, (int) q[4]);
            if (f < 0.6) continue;
            rock(level, chunk, m, c, st, x0, z0, x1, z1, sea);
        }
    }

    private static void rock(WorldGenLevel level, ChunkAccess chunk, BlockPos.MutableBlockPos m, Chain c, double[] st,
                             int x0, int z0, int x1, int z1, int sea) {
        int cx = (int) Math.floor(st[1]), cz = (int) Math.floor(st[2]);
        double nx = st[3], nz = st[4];
        int h = (int) st[5];
        long shape = Noise.mix(c.seed ^ (long) st[6] * 0x9E3779B97F4A7C15L);
        Climate cl = climate(level, m.set(cx, sea, cz));
        // The rock's columns: its peak, plus up to three lower ones along the path or outward (never toward the centre line).
        int tx = (int) Math.round(nz), tz = (int) Math.round(-nx), ox = (int) Math.round(nx), oz = (int) Math.round(nz);
        int[][] extra = {{tx, tz}, {-tx, -tz}, {ox, oz}, {ox + tx, oz + tz}};
        List<int[]> cols = new ArrayList<>();
        cols.add(new int[]{cx, cz, sea + h});
        int count = (int) (Noise.unit(shape) * 4); // 0..3 extra columns
        for (int k = 0; k < extra.length && count > 0; k++) {
            if (Noise.unit(Noise.mix(shape + k + 1)) < 0.35) continue;
            if (extra[k][0] == 0 && extra[k][1] == 0) continue;
            int top = sea + h - 1 - (Noise.unit(Noise.mix(shape + 11 + k)) < 0.5 ? 1 : 0);
            cols.add(new int[]{cx + extra[k][0], cz + extra[k][1], Math.max(sea - 1, top)});
            count--;
        }
        for (int[] col : cols) {
            int x = col[0], z = col[1], top = col[2];
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            int yb = seabed(chunk, m, x, z, sea);
            if (yb == Integer.MIN_VALUE || sea - yb > 45) continue;
            for (int y = yb; y <= top; y++) {
                m.set(x, y, z);
                BlockState old = chunk.getBlockState(m);
                if (y == yb && !natural(old)) break;
                if (y > yb && !(old.isAir() || old.is(Blocks.ICE) || !old.getFluidState().isEmpty())) continue;
                level.setBlock(m, rockBlock(cl, Noise.unit(Noise.hash(x, z, y * 31 + 7)), y > sea), 2);
            }
        }
    }

    /** Y of the seabed block under open water reaching the surface at `sea`, or MIN_VALUE if this is not open sea. */
    private static int seabed(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int z, int sea) {
        m.set(x, sea + 1, z);
        if (!chunk.getBlockState(m).isAir() && !chunk.getBlockState(m).is(Blocks.LILY_PAD)) return Integer.MIN_VALUE; // land or something built
        int min = Math.max(chunk.getMinBuildHeight(), sea - 64);
        for (int y = sea; y > min; y--) {
            m.set(x, y, z);
            BlockState st = chunk.getBlockState(m);
            if (!st.getFluidState().isEmpty() || (y == sea && st.is(Blocks.ICE))) continue;
            return y == sea ? Integer.MIN_VALUE : y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean natural(BlockState st) {
        return st.is(dev.cobbleregions.world.Ground.NATURAL);
    }

    private static Climate climate(WorldGenLevel level, BlockPos pos) {
        String k = level.getBiome(pos).unwrapKey().map(e -> e.location().getPath()).orElse("");
        if (k.contains("frozen") || k.contains("cold") || k.contains("snowy") || k.contains("ice")) return Climate.COLD;
        if (k.contains("warm") || k.contains("tropic") || k.contains("mangrove")) return Climate.WARM;
        return Climate.TEMPERATE;
    }

    /** The path's seabed block: contrasts with the natural bed (u: per-column random 0..1; firm: solid ground under it). */
    private static BlockState pathBlock(Climate cl, BlockState bed, double u, boolean firm) {
        Block b;
        boolean sandy = bed.is(BlockTags.SAND) || bed.is(Blocks.SANDSTONE);
        boolean gravelly = bed.is(Blocks.GRAVEL);
        switch (cl) {
            case WARM -> b = u < 0.55 ? Blocks.CLAY : u < 0.75 ? Blocks.CALCITE : u < 0.87 ? Blocks.PRISMARINE
                    : u < 0.91 ? Blocks.BRAIN_CORAL_BLOCK : u < 0.95 ? Blocks.TUBE_CORAL_BLOCK : u < 0.98 ? Blocks.HORN_CORAL_BLOCK : Blocks.FIRE_CORAL_BLOCK;
            case COLD -> b = gravelly ? (u < 0.55 ? Blocks.STONE : u < 0.85 ? Blocks.ANDESITE : Blocks.COBBLESTONE)
                    : (u < 0.75 ? Blocks.GRAVEL : u < 0.92 ? Blocks.STONE : Blocks.ANDESITE);
            default -> b = sandy ? (u < 0.72 ? Blocks.GRAVEL : u < 0.92 ? Blocks.CLAY : Blocks.ANDESITE)
                    : (u < 0.8 ? Blocks.SAND : u < 0.95 ? Blocks.CLAY : Blocks.SMOOTH_SANDSTONE);
        }
        if (!firm && (b == Blocks.SAND || b == Blocks.GRAVEL)) b = Blocks.CLAY; // nothing to fall through
        return b.defaultBlockState();
    }

    private static BlockState rockBlock(Climate cl, double u, boolean aboveWater) {
        Block b = switch (cl) {
            case WARM -> u < 0.4 ? Blocks.CALCITE : u < 0.65 ? Blocks.STONE : u < 0.85 ? Blocks.MOSSY_COBBLESTONE : Blocks.DIORITE;
            case COLD -> u < 0.4 ? Blocks.TUFF : u < 0.7 ? Blocks.ANDESITE : Blocks.STONE;
            default -> aboveWater ? (u < 0.4 ? Blocks.MOSSY_COBBLESTONE : u < 0.75 ? Blocks.STONE : Blocks.ANDESITE)
                    : (u < 0.45 ? Blocks.STONE : u < 0.75 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE);
        };
        return b.defaultBlockState();
    }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        level.setBlock(m, st, 2);
    }

}
