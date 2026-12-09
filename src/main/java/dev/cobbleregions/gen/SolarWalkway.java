package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Landmark;
import dev.cobbleregions.world.Port;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.command.Grounding;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static dev.cobbleregions.gen.SetPieces.*;

/**
 * Part of {@link SetPieces}: Sunyshore's solar walkway. Straight runs of raised deck through the town, solar houses
 * reached only from the deck, the market terrace, and stairs down to the street at the other ends; every pillar and
 * stair carried down to the ground. Planned once the village is laid out ({@link #walk}).
 */
final class SolarWalkway {

    private SolarWalkway() {}

    // ------------------------------------------------------------------------------------ Sunyshore solar walkway

    static final String SUNYSHORE = "Sunyshore";
    record Module(ResourceLocation id, Rotation rot, BoundingBox box) {}

    /**
     * A raised terrace at the end of a walkway run, its top level with the deck: the market, reached only along the deck
     * (no stair or ramp from the street). box: its footprint at the deck's walking surface (minY = top block); dx, dz:
     * from the deck into the terrace.
     */
    record Terrace(BoundingBox box, int dx, int dz) {}

    /** A straight run of deck: along x (cross = its z) or z (cross = its x), deck cells a0..a1, |w| <= 2 (rails at 2). */
    record Run(boolean alongX, int cross, int a0, int a1) {
        int len() { return a1 - a0 + 1; }
        int x(int a, int w) { return alongX ? a : cross + w; }
        int z(int a, int w) { return alongX ? cross + w : a; }
        int a(int x, int z) { return alongX ? x : z; }
        int w(int x, int z) { return alongX ? z - cross : x - cross; }
        boolean band(int x, int z, int half) { int a = a(x, z), w = w(x, z); return a >= a0 && a <= a1 && Math.abs(w) <= half; }
    }

    /**
     * A two-storey solar house beside a run: 7 along it (a0..a0+6) by 7 deep, its deck-side wall at |w| = 3 on side s.
     * The ground floor is a shop with its door to the street under the deck; the upper floor, level with the deck, has its
     * only door onto the walkway and no stair inside, so it is reached from the deck alone.
     */
    record House(Run run, int side, int a0) {
        static final int SIZE = 7;
        /** e: depth from the deck-side wall (0..6); u: along (0..6); -1 outside. */
        int e(int x, int z) { int w = run.w(x, z) * side - 3; return w >= 0 && w < SIZE ? w : -1; }
        int u(int x, int z) { int u = run.a(x, z) - a0; return u >= 0 && u < SIZE ? u : -1; }
        int doorA() { return a0 + 3; }
        BoundingBox box(int lvl) {
            int c0 = run.cross() + side * 3, c1 = run.cross() + side * 9;
            int x0 = run.alongX() ? a0 : Math.min(c0, c1), x1 = run.alongX() ? a0 + SIZE - 1 : Math.max(c0, c1);
            int z0 = run.alongX() ? Math.min(c0, c1) : a0, z1 = run.alongX() ? Math.max(c0, c1) : a0 + SIZE - 1;
            return new BoundingBox(x0, lvl, z0, x1, lvl + WALK_UP + 5, z1);
        }
    }

    /** A stair down from a run end: s = +1 past a1, -1 before a0; steps k = 1..STAIR_LEN. */
    record Stair(Run run, int s) {
        int a(int k) { return s > 0 ? run.a1() + k : run.a0() - k; }
    }

    static final int WALK_UP = 5;          // deck block this far over the street's top block: 4 blocks of headroom
    static final int STAIR_LEN = 5;        // 4 steps and a landing on the street
    static final int RUN_MIN = 24, RUN_MAX = 72, TERRACE = 13;

    static final class Walk {
        final List<Run> runs = new ArrayList<>();
        final List<Stair> stairs = new ArrayList<>();
        final List<House> houses = new ArrayList<>();
        final List<Terrace> terraces = new ArrayList<>();
        final List<Module> modules = new ArrayList<>();    // deck sections (for the audit)
        int lvl;                                           // the street's top block

        int deck() { return lvl + WALK_UP; }

        boolean onDeck(int x, int z, Run skip) {
            for (Run r : runs) if (r != skip && r.band(x, z, 2)) return true;
            return false;
        }

        void build(WorldGenLevel level, BoundingBox cb) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            int D = deck();
            BlockState air = Blocks.AIR.defaultBlockState();
            for (House h : houses) house(level, m, h, cb);
            for (Run r : runs) {
                for (int a = r.a0(); a <= r.a1(); a++) for (int w = -2; w <= 2; w++) {
                    int x = r.x(a, w), z = r.z(a, w);
                    if (x < cb.minX() || x > cb.maxX() || z < cb.minZ() || z > cb.maxZ()) continue;
                    int aw = Math.abs(w);
                    for (int y = D + 1; y <= D + 4; y++) { m.set(x, y, z); if (!level.getBlockState(m).isAir()) level.setBlock(m, air, 2); }
                    clearPlants(level, m, x, z, D - 1, D);
                    m.set(x, D, z);
                    level.setBlock(m, (aw == 2 ? Blocks.SMOOTH_QUARTZ : aw == 1 ? Blocks.QUARTZ_BRICKS : Blocks.LIGHT_BLUE_TERRACOTTA).defaultBlockState(), 2);
                    if (aw == 2 && !onDeck(x, z, r) && !door(x, z)) {
                        boolean post = Math.floorMod(a - r.a0(), 12) == 6;
                        m.set(x, D + 1, z);
                        if (post) {
                            level.setBlock(m, Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
                            m.set(x, D + 2, z); level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2);
                        } else {
                            level.setBlock(m, Blocks.IRON_BARS.defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, r.alongX()).setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, r.alongX())
                                    .setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, !r.alongX()).setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, !r.alongX()), 2);
                        }
                    }
                    // pillars under the deck's middle rows, every 6 blocks, down to the ground
                    if (aw == 1 && Math.floorMod(a - r.a0(), 6) == 3 && a < r.a1() - 1) fillDown(level, m, x, D - 1, z, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 30);
                }
            }
            for (Stair st : stairs) stair(level, m, st, cb);
            for (Terrace t : terraces) terrace(level, m, t, cb);
        }

        /** Whether (x, z) is the rail cell in front of a house's upper door (left open). */
        boolean door(int x, int z) {
            for (House h : houses) if (h.run().a(x, z) == h.doorA() && h.run().w(x, z) == 2 * h.side()) return true;
            return false;
        }

        private void stair(WorldGenLevel level, BlockPos.MutableBlockPos m, Stair st, BoundingBox cb) {
            Run r = st.run();
            int D = deck();
            Direction up = r.alongX() ? (st.s() > 0 ? Direction.WEST : Direction.EAST) : (st.s() > 0 ? Direction.NORTH : Direction.SOUTH);
            for (int k = 1; k <= STAIR_LEN; k++) for (int w = -2; w <= 2; w++) {
                int a = st.a(k), x = r.x(a, w), z = r.z(a, w);
                if (x < cb.minX() || x > cb.maxX() || z < cb.minZ() || z > cb.maxZ()) continue;
                int y = D - k;
                clearPlants(level, m, x, z, lvl + 1, D + 4);
                for (int yy = Math.max(lvl + 1, y + 1); yy <= D + 4; yy++) { m.set(x, yy, z); if (!level.getBlockState(m).isAir()) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2); }
                if (k == STAIR_LEN) continue;                      // the landing on the street
                if (Math.abs(w) == 2) {                            // side walls of the flight
                    if (k < STAIR_LEN - 1) { m.set(x, y, z); level.setBlock(m, Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2); fillDown(level, m, x, y - 1, z, Blocks.SMOOTH_QUARTZ.defaultBlockState(), 12); }
                    continue;
                }
                m.set(x, y, z);
                level.setBlock(m, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, up), 2);
                fillDown(level, m, x, y - 1, z, Blocks.POLISHED_ANDESITE.defaultBlockState(), 12);
            }
        }

        /** A two-storey solar house (see {@link House}). */
        private void house(WorldGenLevel level, BlockPos.MutableBlockPos m, House h, BoundingBox cb) {
            BoundingBox b = h.box(lvl);
            if (!b.intersects(cb)) return;
            int D = deck();
            BlockState wallB = Blocks.WHITE_CONCRETE.defaultBlockState(), corner = Blocks.SMOOTH_QUARTZ.defaultBlockState(),
                    band = Blocks.CYAN_TERRACOTTA.defaultBlockState(), glass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
            for (int x = Math.max(b.minX(), cb.minX()); x <= Math.min(b.maxX(), cb.maxX()); x++)
                for (int z = Math.max(b.minZ(), cb.minZ()); z <= Math.min(b.maxZ(), cb.maxZ()); z++) {
                    int e = h.e(x, z), u = h.u(x, z);
                    if (e < 0 || u < 0) continue;
                    boolean edge = e == 0 || e == 6 || u == 0 || u == 6, isCorner = (e == 0 || e == 6) && (u == 0 || u == 6);
                    clearPlants(level, m, x, z, lvl - 2, D + 8);
                    for (int y = lvl + 1; y <= D + 6; y++) { m.set(x, y, z); level.setBlock(m, air, 2); }
                    // foundation and ground floor
                    m.set(x, lvl, z); level.setBlock(m, edge ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                    fillDown(level, m, x, lvl - 1, z, Blocks.STONE.defaultBlockState(), 24);
                    for (int y = lvl + 1; y <= D + 4; y++) {
                        BlockState st = null;
                        if (y == D) st = edge ? band : Blocks.SPRUCE_PLANKS.defaultBlockState();          // the upper floor
                        else if (y == D + 4) st = edge ? corner : Blocks.SMOOTH_QUARTZ.defaultBlockState(); // roof
                        else if (edge) {
                            boolean groundDoor = e == 0 && u == 3 && y <= lvl + 2, upperDoor = e == 0 && u == 3 && (y == D + 1 || y == D + 2);
                            boolean window = !isCorner && (u == 1 || u == 5 || (e != 0 && u == 3)) && (y == lvl + 2 || y == D + 2) || (!isCorner && e != 0 && (u == 2 || u == 4) && y == D + 2);
                            if (e == 6 && (u == 2 || u == 4) && y == lvl + 2) window = true;
                            st = groundDoor || upperDoor ? air : isCorner ? corner : window ? glass : wallB;
                        }
                        if (st != null) { m.set(x, y, z); level.setBlock(m, st, 2); }
                    }
                    // solar panels on the roof
                    if (!edge) { m.set(x, D + 5, z); level.setBlock(m, Blocks.DAYLIGHT_DETECTOR.defaultBlockState(), 2); }
                    // furnishing: a shop counter and lantern below, a lantern, bookshelf and carpet above
                    BlockState in = null, up = null;
                    if (e == 5 && u >= 2 && u <= 4) in = Blocks.BARREL.defaultBlockState();
                    if (e == 3 && u == 1) in = Blocks.LANTERN.defaultBlockState();
                    if (e == 5 && (u == 1 || u == 5)) up = Blocks.BOOKSHELF.defaultBlockState();
                    if (e == 3 && u == 5) up = Blocks.LANTERN.defaultBlockState();
                    if (e >= 2 && e <= 4 && u >= 2 && u <= 4 && !(e == 3 && u == 5)) up = Blocks.LIGHT_BLUE_CARPET.defaultBlockState();
                    if (in != null) { m.set(x, lvl + 1, z); level.setBlock(m, in, 2); }
                    if (up != null) { m.set(x, D + 1, z); level.setBlock(m, up, 2); }
                }
        }

        /** The market terrace: a stone retaining wall round solid fill, paved on top at the deck's level, rails, stalls. */
        private static void terrace(WorldGenLevel level, BlockPos.MutableBlockPos m, Terrace t, BoundingBox cb) {
            BoundingBox b = t.box();
            if (!b.inflatedBy(1).intersects(cb)) return;
            int top = b.minY();
            int cx = (b.minX() + b.maxX()) / 2, cz = (b.minZ() + b.maxZ()) / 2;
            for (int x = Math.max(b.minX(), cb.minX()); x <= Math.min(b.maxX(), cb.maxX()); x++)
                for (int z = Math.max(b.minZ(), cb.minZ()); z <= Math.min(b.maxZ(), cb.maxZ()); z++) {
                    boolean edge = x == b.minX() || x == b.maxX() || z == b.minZ() || z == b.maxZ();
                    // the side the deck comes in on: the 5 middle blocks stay open
                    boolean entry = t.dx() != 0 ? (x == (t.dx() > 0 ? b.minX() : b.maxX()) && Math.abs(z - cz) <= 2)
                            : (z == (t.dz() > 0 ? b.minZ() : b.maxZ()) && Math.abs(x - cx) <= 2);
                    clearPlants(level, m, x, z, top - 8, top + 12);
                    for (int y = top + 1; y <= top + 12; y++) { m.set(x, y, z); if (!level.getBlockState(m).isAir()) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2); }
                    for (int y = top - 1; y >= top - 40; y--) {
                        m.set(x, y, z);
                        BlockState st = level.getBlockState(m);
                        if (Ground.solid(st)) break;
                        level.setBlock(m, edge ? (((x + y + z) & 3) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState()
                                : Blocks.STONE.defaultBlockState(), 2);
                    }
                    m.set(x, top, z);
                    level.setBlock(m, (edge ? Blocks.SMOOTH_STONE : ((x + z) & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_QUARTZ).defaultBlockState(), 2);
                    if (edge && !entry) { m.set(x, top + 1, z); level.setBlock(m, Blocks.ANDESITE_WALL.defaultBlockState(), 2); }
                }
            int[][] stalls = {{b.minX() + 2, b.minZ() + 2}, {b.maxX() - 4, b.minZ() + 2}, {b.minX() + 2, b.maxZ() - 4}, {b.maxX() - 4, b.maxZ() - 4}};
            BlockState[] awn = {Blocks.ORANGE_WOOL.defaultBlockState(), Blocks.LIGHT_BLUE_WOOL.defaultBlockState(), Blocks.YELLOW_WOOL.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState()};
            for (int i = 0; i < stalls.length; i++) {
                int sx = stalls[i][0], sz = stalls[i][1];
                for (int x = sx; x <= sx + 2; x++) for (int z = sz; z <= sz + 2; z++) {
                    if (x < cb.minX() || x > cb.maxX() || z < cb.minZ() || z > cb.maxZ()) continue;
                    boolean post = (x == sx || x == sx + 2) && (z == sz || z == sz + 2);
                    if (post) for (int y = top + 1; y <= top + 2; y++) { m.set(x, y, z); level.setBlock(m, Blocks.SPRUCE_FENCE.defaultBlockState(), 2); }
                    else if (x == sx + 1 && z == sz + 1) { m.set(x, top + 1, z); level.setBlock(m, (i % 2 == 0 ? Blocks.BARREL : Blocks.COMPOSTER).defaultBlockState(), 2); }
                    m.set(x, top + 3, z);
                    level.setBlock(m, awn[i], 2);
                }
            }
            if (cx >= cb.minX() && cx <= cb.maxX() && cz >= cb.minZ() && cz <= cb.maxZ()) {
                for (int y = top + 1; y <= top + 2; y++) { m.set(cx, y, cz); level.setBlock(m, Blocks.ANDESITE_WALL.defaultBlockState(), 2); }
                m.set(cx, top + 3, cz); level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2);
            }
        }
    }
    private static final Map<Places, Walk> WALKS = new ConcurrentHashMap<>();
    private static final Walk NO_WALK = new Walk();

    static Walk walk(Places p) {
        Walk w = WALKS.get(p);
        if (w != null) return w == NO_WALK ? null : w;
        synchronized (WALKS) {
            w = WALKS.get(p);
            if (w == null) {
                Town town = p.towns.stream().filter(t -> t.name.equals(SUNYSHORE)).findFirst().orElse(null);
                if (town == null) { WALKS.put(p, NO_WALK); return null; }
                CobbleRegionsState s = CobbleRegionsState.get();
                // the network threads between the village's buildings: wait until the village is laid out (not cached)
                if (s == null || s.townBoxes(town.name) == null) return null;
                try { w = planWalk(p, town, s); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] Sunyshore walkway could not be planned: {}", e.toString()); }
                WALKS.put(p, w == null ? NO_WALK : w);
            }
            return w == NO_WALK ? null : w;
        }
    }

    static final int WALK_REACH = 104;   // blocks from the village's start chunk (its pieces are all known by then)

    /**
     * Sunyshore's solar walkways, as in Diamond/Pearl/Platinum: a raised deck through the town, over its streets and
     * among its houses, linking its parts. Two straight runs of deck (3 wide between iron rails, 5 over the street, on
     * pillars) cross near the middle of the village, preferring runs over the village's streets. Beside them stand
     * two-storey solar houses whose upper floors open only onto the deck (their ground-floor shops open onto the street
     * under it), and the run end nearest the sea ends on the market terrace, a raised square only the deck reaches; the
     * other ends come down to the street by stairs. The deck, its stairs, the houses and the terrace keep clear of every
     * building of the village (pillars never stand in a house); the gym, Center and Mart keep their street doors.
     */
    private static Walk planWalk(Places p, Town town, CobbleRegionsState s) {
        List<int[]> streets = s.townStreets(town.name), obstacles = new ArrayList<>();
        for (int[] b : s.townBoxes(town.name)) {
            boolean street = false;
            for (int[] st : streets) if (java.util.Arrays.equals(st, b)) { street = true; break; }
            // buildings (6 x 6 and up); lamps, benches and flower beds stand low under the deck
            if (!street && (b[2] - b[0] + 1) * (b[3] - b[1] + 1) >= 36) obstacles.add(b);
        }
        int lvl = p.townHeight(town) - 1;   // the street's top block
        int sx = (int) (Math.floor(town.cx / 16) * 16 + 8), sz = (int) (Math.floor(town.cz / 16) * 16 + 8);
        int x0 = sx - WALK_REACH, z0 = sz - WALK_REACH, n = 2 * WALK_REACH + 1;
        // free: level open ground clear of every building (by a block); street: on one of the village's streets
        // band: the deck's own cells may run right along a building's box (the deck is 5 up, beside its wall)
        boolean[][] free = new boolean[n][n], street = new boolean[n][n], flat = new boolean[n][n], band = new boolean[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            int x = x0 + i, z = z0 + j;
            boolean ok = true, inBox = false;
            for (int[] b : obstacles) {
                if (x >= b[0] - 1 && x <= b[2] + 1 && z >= b[1] - 1 && z <= b[3] + 1) ok = false;
                if (x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3]) { inBox = true; break; }
            }
            var c = s.column(x, z);
            flat[i][j] = !c.hasWater() && c.flatW() >= 0.999 && Math.abs(((int) Math.ceil(c.flatH()) - 1) - lvl) <= 0;
            free[i][j] = ok && flat[i][j];
            band[i][j] = !inBox && flat[i][j];
            for (int[] st : streets) if (x >= st[0] && x <= st[2] && z >= st[1] && z <= st[3]) { street[i][j] = true; break; }
        }
        java.util.function.BiPredicate<Integer, Integer> open = (x, z) -> {
            int i = x - x0, j = z - z0;
            return i >= 0 && j >= 0 && i < n && j < n && free[i][j];
        };
        java.util.function.BiPredicate<Integer, Integer> onStreet = (x, z) -> {
            int i = x - x0, j = z - z0;
            return i >= 0 && j >= 0 && i < n && j < n && street[i][j];
        };
        // every run that fits: its band (5 wide: deck and rails) free along it, and STAIR_LEN at each end for a stair
        List<Run> runs = new ArrayList<>();
        for (boolean alongX : new boolean[]{true, false}) for (int c = 2; c < n - 2; c++) {
            int start = -1;
            for (int a = 0; a <= n; a++) {
                boolean ok = a < n;
                if (ok) for (int w = -2; w <= 2 && ok; w++) ok = alongX ? band[a][c + w] : band[c + w][a];
                if (ok) { if (start < 0) start = a; continue; }
                if (start >= 0) {
                    int lo = start + STAIR_LEN, hi = a - 1 - STAIR_LEN;   // deck between the two stairs
                    for (int len = Math.min(RUN_MAX, hi - lo + 1); len >= RUN_MIN; len -= 6)
                        for (int a0 = lo; a0 + len - 1 <= hi; a0 += 4) {
                            int b0 = (alongX ? x0 : z0) + a0;
                            runs.add(new Run(alongX, (alongX ? z0 : x0) + c, b0, b0 + len - 1));
                        }
                }
                start = -1;
            }
        }
        // the town's key spots: the biggest building (the gym), the harbour
        double mcx = town.cx, mcz = town.cz;
        if (!obstacles.isEmpty()) {   // the middle of the village's buildings, where the network should run
            double ax = 0, az = 0;
            for (int[] b : obstacles) { ax += (b[0] + b[2]) / 2.0; az += (b[1] + b[3]) / 2.0; }
            mcx = ax / obstacles.size(); mcz = az / obstacles.size();
        }
        final double tcx = mcx, tcz = mcz;
        int[] sea = null;
        for (Port port : p.ports) if (SUNYSHORE.equals(port.town)) sea = new int[]{(int) port.x, (int) port.z};
        // houses that fit beside a run: 7 x 7 of open ground off the streets, its deck-side wall at |w| = 3
        java.util.function.Function<Run, List<House>> sites = r -> {
            List<House> out = new ArrayList<>();
            for (int side : new int[]{1, -1}) for (int a0 = r.a0() + 2; a0 + House.SIZE - 1 <= r.a1() - 2; a0++) {
                House h = new House(r, side, a0);
                boolean ok = true;
                for (int u = -1; u <= House.SIZE && ok; u++) for (int e = 0; e <= House.SIZE && ok; e++) {
                    int a = a0 + u, w = side * (3 + e), x = r.x(a, w), z = r.z(a, w);
                    boolean inside = u >= 0 && u < House.SIZE && e < House.SIZE;
                    ok = open.test(x, z) && (!inside || !onStreet.test(x, z));
                }
                if (ok) { out.add(h); a0 += House.SIZE + 3; }
            }
            return out;
        };
        Map<Run, Integer> siteCount = new java.util.HashMap<>();
        java.util.function.ToIntFunction<Run> sitesOf = r -> siteCount.computeIfAbsent(r, k -> Math.min(2, sites.apply(k).size()));
        java.util.function.ToDoubleFunction<Run> streetShare = r -> {
            int on = 0;
            for (int a = r.a0(); a <= r.a1(); a++) if (onStreet.test(r.x(a, 0), r.z(a, 0))) on++;
            return on / (double) r.len();
        };
        Run bestA = null, bestB = null; double best = -1e9;
        // prune: the most promising runs of each direction by their own score
        java.util.function.ToDoubleFunction<Run> own = r -> {
            double mid = (r.a0() + r.a1()) / 2.0;
            double d = r.alongX() ? Math.hypot(mid - tcx, r.cross() - tcz) : Math.hypot(r.cross() - tcx, mid - tcz);
            return r.len() + 60 * streetShare.applyAsDouble(r) - 1.5 * d;
        };
        List<Run> xs = runs.stream().filter(Run::alongX).sorted((a, b) -> Double.compare(own.applyAsDouble(b), own.applyAsDouble(a))).limit(400).toList();
        List<Run> zs = runs.stream().filter(r -> !r.alongX()).sorted((a, b) -> Double.compare(own.applyAsDouble(b), own.applyAsDouble(a))).limit(400).toList();
        for (Run ra : xs) for (Run rb : zs) {
            int jx = rb.cross(), jz = ra.cross();
            // the crossing inside both runs, at least 8 from either run's ends
            if (jx - 8 < ra.a0() || jx + 8 > ra.a1() || jz - 8 < rb.a0() || jz + 8 > rb.a1()) continue;
            // through the middle of the village and over its streets first; room for two walkway-only houses counts too
            double score = ra.len() + rb.len() + 60 * (streetShare.applyAsDouble(ra) + streetShare.applyAsDouble(rb)) - 2.0 * Math.hypot(jx - tcx, jz - tcz);
            if (score + 80 <= best) continue;
            score += 40 * Math.min(2, sitesOf.applyAsInt(ra) + sitesOf.applyAsInt(rb));
            if (score > best) { best = score; bestA = ra; bestB = rb; }
        }
        Walk w = new Walk();
        w.lvl = lvl;
        if (bestA == null) {   // no crossing fits: the best single run, with room for houses
            Run one = null; double sc = -1e9;
            for (Run r : runs) { double v = own.applyAsDouble(r) + 60 * sitesOf.applyAsInt(r); if (v > sc) { sc = v; one = r; } }
            if (one == null) { CobbleRegions.LOG.warn("[Cobble Regions] Sunyshore solar walkway: no run fits among the village's buildings"); return null; }
            w.runs.add(one);
        } else { w.runs.add(bestA); w.runs.add(bestB); }
        int D = lvl + WALK_UP;
        // houses: up to 3, off the crossing and clear of each other and the other run
        for (Run r : w.runs) for (House h : sites.apply(r)) {
            if (w.houses.size() >= 3) break;
            BoundingBox hb = h.box(lvl).inflatedBy(1);
            boolean ok = true;
            for (Run o : w.runs) if (o != r) for (int x = hb.minX(); x <= hb.maxX() && ok; x++) for (int z = hb.minZ(); z <= hb.maxZ() && ok; z++) ok = !o.band(x, z, 2 + STAIR_LEN);
            for (House o : w.houses) if (o.box(lvl).inflatedBy(2).intersects(hb)) ok = false;
            if (ok) w.houses.add(h);
        }
        // the market terrace: on the run end nearest the sea (or the town's far side), if a 13 x 13 square is open there
        int tRun = -1, tEnd = 0; double tBest = Double.MAX_VALUE;
        int[] goal = sea != null ? sea : new int[]{(int) tcx, (int) tcz};
        for (int r = 0; r < w.runs.size(); r++) {
            Run run = w.runs.get(r);
            for (int e : new int[]{-1, 1}) {
                int a = e > 0 ? run.a1() + 1 : run.a0() - TERRACE;
                boolean ok = true;
                for (int u = a - 1; u < a + TERRACE + 1 && ok; u++) for (int v = run.cross() - TERRACE / 2 - 1; v <= run.cross() + TERRACE / 2 + 1 && ok; v++)
                    ok = run.alongX() ? open.test(u, v) : open.test(v, u);
                for (House h : w.houses) {
                    BoundingBox tb = run.alongX() ? new BoundingBox(a, 0, run.cross() - 7, a + TERRACE - 1, 0, run.cross() + 7) : new BoundingBox(run.cross() - 7, 0, a, run.cross() + 7, 0, a + TERRACE - 1);
                    BoundingBox hb = h.box(lvl);
                    if (new BoundingBox(hb.minX(), 0, hb.minZ(), hb.maxX(), 0, hb.maxZ()).intersects(tb)) ok = false;
                }
                if (!ok) continue;
                int ex = run.alongX() ? a + TERRACE / 2 : run.cross(), ez = run.alongX() ? run.cross() : a + TERRACE / 2;
                double d = Math.hypot(ex - goal[0], ez - goal[1]) * (sea != null ? 1 : -1);
                if (d < tBest) { tBest = d; tRun = r; tEnd = e; }
            }
        }
        for (int r = 0; r < w.runs.size(); r++) {
            Run run = w.runs.get(r);
            int c = run.cross(), h = TERRACE / 2;
            for (int e : new int[]{1, -1}) {
                if (r == tRun && e == tEnd) {
                    int a = e > 0 ? run.a1() + 1 : run.a0() - TERRACE;
                    BoundingBox tb = run.alongX() ? new BoundingBox(a, D, c - h, a + TERRACE - 1, D, c + h) : new BoundingBox(c - h, D, a, c + h, D, a + TERRACE - 1);
                    w.terraces.add(new Terrace(tb, run.alongX() ? e : 0, run.alongX() ? 0 : e));
                } else w.stairs.add(new Stair(run, e));
            }
            for (int a = run.a0(); a <= run.a1(); a += 12) {   // audit sections of the deck
                int a1 = Math.min(run.a1(), a + 11);
                w.modules.add(new Module(WALK, Rotation.NONE, run.alongX() ? new BoundingBox(a, lvl + 1, c - 2, a1, D + 1, c + 2) : new BoundingBox(c - 2, lvl + 1, a, c + 2, D + 1, a1)));
            }
        }
        List<String> desc = new ArrayList<>();
        for (Run r : w.runs) desc.add(r.alongX() ? "x " + r.a0() + ".." + r.a1() + " at z " + r.cross() : "z " + r.a0() + ".." + r.a1() + " at x " + r.cross());
        List<String> hs = new ArrayList<>();
        for (House h : w.houses) {
            int a = h.doorA(), wv = 2 * h.side();
            hs.add("upper door at " + h.run().x(a, h.side() * 3) + " " + (D + 1) + " " + h.run().z(a, h.side() * 3) + " (deck " + h.run().x(a, wv) + " " + h.run().z(a, wv) + ")");
        }
        CobbleRegions.LOG.info("[Cobble Regions] Sunyshore solar walkway network: runs {} (deck y {}, walk at {}, street top {}); junction at {} {}; {} solar houses {}; {}; {} obstacles, {} candidate runs",
                desc, D, D + 1, lvl, w.runs.size() > 1 ? w.runs.get(1).cross() : "-", w.runs.size() > 1 ? w.runs.get(0).cross() : "-", w.houses.size(), hs,
                w.terraces.isEmpty() ? "no room for the market terrace" : "market terrace " + w.terraces.get(0).box(), obstacles.size(), runs.size());
        if (w.houses.size() + w.terraces.size() < 2) CobbleRegions.LOG.warn("[Cobble Regions] Sunyshore solar walkway: only {} walkway-only places fit", w.houses.size() + w.terraces.size());
        return w;
    }
}
