package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A town whose houses stand in the trees (Town.treehouses: Fortree): plank platforms, each a house's lot, held up by four
 * giant jungle trees, with a ladder up one of them and bridges to their neighbours. Two in three carry a small house; the
 * rest are left empty for houses built by hand. They fill the ground the town's village, its Center, Mart and gym and the routes leave free.
 *
 * Planned once from the village's recorded layout, which every chunk within 8 of the town's start chunk already has, so
 * platforms keep within {@link #REACH} blocks of the town's centre; each chunk then builds its own blocks.
 */
public final class TreeHouses {
    private TreeHouses() {}

    /** Platform sizes (half-widths along x and z): lots for houses 11 to 17 blocks across. */
    private static final int[][] SIZES = {{8, 8}, {9, 7}, {7, 9}, {9, 9}, {8, 7}};
    private static final int MAX = 12, MIN = 6, GAP = 9, REACH = 104;
    /** The platforms over the street, the open height over a platform, and the longest bridge. */
    private static final int HEIGHT = 9, CLEAR = 10, BRIDGE = 46;

    private record Plat(int cx, int cz, int hx, int hz, int ladder) {
        int minX() { return cx - hx; } int maxX() { return cx + hx; } int minZ() { return cz - hz; } int maxZ() { return cz + hz; }
        int[] box() { return new int[]{minX(), minZ(), maxX(), maxZ()}; }
    }

    private static final class Plan {
        List<int[]> source;
        int deck;                                       // the platforms' block level
        final List<Plat> plats = new ArrayList<>();
        final Map<Long, BlockState> floor = new HashMap<>();
        final Set<Long> rails = new HashSet<>();
        final List<int[]> links = new ArrayList<>(), spans = new ArrayList<>();   // the bridges (link) and their boxes
        int tx, tz;                                     // the town's middle, which the houses face
    }

    private static final Map<Town, Plan> PLANS = new ConcurrentHashMap<>();

    private static long key(int x, int z) { return ChunkPos.asLong(x, z); }

    private static int hash(int x, int z, int salt) {
        int h = x * 0x2C1B3C6D ^ z * 0x297A2D39 ^ salt * 0x5BD1E995;
        h ^= h >>> 15; h *= 0x85EBCA6B; h ^= h >>> 13;
        return h & 0x7FFFFFFF;
    }

    private static boolean meets(int[] a, int[] b, int gap) {
        return a[0] <= b[2] + gap && a[2] >= b[0] - gap && a[1] <= b[3] + gap && a[3] >= b[1] - gap;
    }

    /** The town's village has just been laid out (TownAssembly): keep wild trees off the platforms. */
    public static void laidOut(CobbleRegionsState s, Places p, Town t) {
        if (!t.treehouses) return;
        Plan plan = plan(s, p, t);
        if (plan == null) return;
        for (Plat q : plan.plats) s.addTreeFree(q.minX() - 4, q.minZ() - 4, q.maxX() + 4, q.maxZ() + 4);
        CobbleRegions.LOG.info("[Cobble Regions] {}: {} tree platforms at y {}, {} bridges: {}", t.name, plan.plats.size(), plan.deck, plan.links.size(),
                plan.plats.stream().map(q -> q.cx + " " + q.cz + " (" + (2 * q.hx + 1) + "x" + (2 * q.hz + 1) + ")").toList());
    }

    private static Plan plan(CobbleRegionsState s, Places p, Town t) {
        List<int[]> boxes = s.townBoxes(t.name);
        if (boxes == null) return null;
        Plan old = PLANS.get(t);
        if (old != null && old.source == boxes) return old;
        Plan plan = new Plan();
        plan.source = boxes;
        plan.deck = p.townHeight(t) + HEIGHT;
        int tx = plan.tx = (int) t.cx, tz = plan.tz = (int) t.cz;
        double reach = Math.min(REACH, t.plateR - 8);
        List<int[]> spots = new ArrayList<>();
        for (int dx = -100; dx <= 100; dx += 4) for (int dz = -100; dz <= 100; dz += 4) spots.add(new int[]{dx, dz});
        spots.sort(Comparator.comparingDouble((int[] q) -> Math.hypot(q[0], q[1]) + hash(tx + q[0], tz + q[1], 1) % 8).thenComparingInt(q -> q[0]).thenComparingInt(q -> q[1]));
        // Each platform stands where a bridge can join it to the ones before; only if the town has no room for MIN like that
        // do the rest stand alone.
        for (boolean joined : new boolean[]{true, false}) {
            if (!joined && plan.plats.size() >= MIN) break;
            for (int[] q : spots) {
                if (plan.plats.size() >= MAX) break;
                int x = tx + q[0], z = tz + q[1];
                int[] size = SIZES[hash(x, z, 2) % SIZES.length];
                if (Math.hypot(Math.abs(q[0]) + size[0], Math.abs(q[1]) + size[1]) > reach) continue;
                Plat c = new Plat(x, z, size[0], size[1], (q[0] > 0 ? 0 : 1) + (q[1] > 0 ? 0 : 2)); // the ladder on the corner toward the centre
                int[] box = c.box();
                if (boxes.stream().anyMatch(b -> meets(box, b, 3)) || plan.plats.stream().anyMatch(o -> meets(box, o.box(), GAP))
                        || plan.spans.stream().anyMatch(b -> meets(box, b, 2))) continue;
                int[] link = null;
                if (joined && !plan.plats.isEmpty()) {
                    for (Plat o : plan.plats) {
                        int[] l = link(plan, o, c, boxes);
                        if (l != null && (link == null || l[0] < link[0])) link = l;
                    }
                    if (link == null) continue;
                }
                if (s.touchesRoad(box[0] - 3, box[1] - 3, box[2] + 3, box[3] + 3)) continue;
                // a route's own street into the village. (Column.road is the nearest road however far off: taken for "on a
                // street", it ruled out every spot in the town and no platform ever stood, T-33.)
                boolean street = false;
                for (int a = box[0] - 2; a <= box[2] + 2 && !street; a += 2) for (int b = box[1] - 2; b <= box[3] + 2 && !street; b += 2) {
                    var col = s.column(a, b);
                    street = col.road() != null && col.roadEdge() <= 2;
                }
                if (street) continue;
                plan.plats.add(c);
                if (link != null) { plan.links.add(link); plan.spans.add(span(link)); }
            }
        }
        for (Plat c : plan.plats) for (int x = c.minX(); x <= c.maxX(); x++) for (int z = c.minZ(); z <= c.maxZ(); z++) {
            boolean ex = x == c.minX() || x == c.maxX(), ez = z == c.minZ() || z == c.maxZ();
            plan.floor.put(key(x, z), ex ? beam(Direction.Axis.Z) : ez ? beam(Direction.Axis.X) : Blocks.JUNGLE_PLANKS.defaultBlockState());
            if (ex || ez) plan.rails.add(key(x, z));
        }
        plan.links.forEach(l -> bridge(plan, l));
        PLANS.put(t, plan);
        return plan;
    }

    private static BlockState beam(Direction.Axis a) { return Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }

    /** The straight bridge between two facing platforms, {length, along x 0/1, from, to, centre line}, or null: too far, or through something. */
    private static int[] link(Plan plan, Plat p, Plat q, List<int[]> boxes) {
        int[] l = null;
        for (int way = 0; way < 2 && l == null; way++) {
            Plat a = way == 0 ? p : q, b = way == 0 ? q : p;
            int x0 = Math.max(a.minX(), b.minX()) + 4, x1 = Math.min(a.maxX(), b.maxX()) - 4, z0 = Math.max(a.minZ(), b.minZ()) + 4, z1 = Math.min(a.maxZ(), b.maxZ()) - 4;
            if (b.minX() > a.maxX() && z0 <= z1) l = new int[]{b.minX() - a.maxX(), 1, a.maxX() + 1, b.minX() - 1, (z0 + z1) / 2};
            else if (b.minZ() > a.maxZ() && x0 <= x1) l = new int[]{b.minZ() - a.maxZ(), 0, a.maxZ() + 1, b.minZ() - 1, (x0 + x1) / 2};
        }
        if (l == null || l[0] > BRIDGE) return null;
        int[] box = span(l);
        for (Plat o : plan.plats) if (o != p && o != q && meets(box, o.box(), 1)) return null;
        // over streets, not through roofs
        if (plan.spans.stream().anyMatch(b -> meets(box, b, 1)) || boxes.stream().anyMatch(b -> Math.min(b[2] - b[0], b[3] - b[1]) >= 9 && meets(box, b, 1))) return null;
        return l;
    }

    private static int[] span(int[] l) { return l[1] == 1 ? new int[]{l[2], l[4] - 2, l[3], l[4] + 2} : new int[]{l[4] - 2, l[2], l[4] + 2, l[3]}; }

    private static void bridge(Plan plan, int[] l) {
        boolean ax = l[1] == 1;
        for (int t = l[2] - 1; t <= l[3] + 1; t++) for (int o = -2; o <= 2; o++) {
            long at = ax ? key(t, l[4] + o) : key(l[4] + o, t);
            if (t < l[2] || t > l[3]) { if (Math.abs(o) < 2) plan.rails.remove(at); continue; }   // the gap in the platform's rail
            plan.floor.put(at, Math.abs(o) == 2 ? beam(ax ? Direction.Axis.X : Direction.Axis.Z) : Blocks.JUNGLE_PLANKS.defaultBlockState());
            if (Math.abs(o) == 2) plan.rails.add(at);
        }
    }

    public static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (Places p : s.places) for (Town t : p.towns) {
            if (!t.treehouses || Math.abs(t.cx - cp.getMiddleBlockX()) > REACH + 24 || Math.abs(t.cz - cp.getMiddleBlockZ()) > REACH + 24) continue;
            Plan plan = plan(s, p, t);
            if (plan != null) place(plan, level, cp);
        }
    }

    private static void place(Plan plan, WorldGenLevel level, ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15, y = plan.deck;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            BlockState f = plan.floor.get(key(x, z));
            if (f == null) continue;
            for (int k = 1; k <= CLEAR; k++) { m.set(x, y + k, z); if (Ground.clutter(level.getBlockState(m))) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2); }
            set(level, m, x, y, z, f);
            if (!plan.rails.contains(key(x, z))) continue;
            set(level, m, x, y + 1, z, Blocks.JUNGLE_FENCE.defaultBlockState()
                    .setValue(FenceBlock.NORTH, plan.rails.contains(key(x, z - 1))).setValue(FenceBlock.SOUTH, plan.rails.contains(key(x, z + 1)))
                    .setValue(FenceBlock.WEST, plan.rails.contains(key(x - 1, z))).setValue(FenceBlock.EAST, plan.rails.contains(key(x + 1, z))));
            if (Math.floorMod(x + z, 8) == 0) set(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
        }
        for (Plat c : plan.plats) {
            if (c.maxX() + 8 < x0 || c.minX() - 8 > x1 || c.maxZ() + 8 < z0 || c.minZ() - 8 > z1) continue;
            for (int k = 0; k < 4; k++) tree(level, m, cp, c, (k & 1) == 0 ? -1 : 1, (k & 2) == 0 ? -1 : 1, y, k == c.ladder());
        }
        for (int i = 0; i < plan.plats.size(); i++) if (i % LOT != LOT - 1) house(plan, level, m, cp, plan.plats.get(i));
    }

    /** Every LOTth platform is left empty, a lot for a house built by hand. */
    private static final int LOT = 3;

    private static final Block[] WALLS = {Blocks.JUNGLE_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS};

    /**
     * A small wooden house in the middle of a platform: 9 x 7, its door in a long side facing the town's middle, a gabled
     * roof a block wider all round, a bed and a little furniture. u runs along the front, v out of it.
     */
    private static void house(Plan plan, WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Plat c) {
        if (c.cx + 6 < cp.getMinBlockX() || c.cx - 6 > cp.getMaxBlockX() || c.cz + 6 < cp.getMinBlockZ() || c.cz - 6 > cp.getMaxBlockZ()) return;
        Direction f = Direction.getNearest(plan.tx - c.cx, 0, plan.tz - c.cz), back = f.getOpposite(), r = f.getClockWise();
        BlockState wall = WALLS[hash(c.cx, c.cz, 6) % WALLS.length].defaultBlockState();
        BlockState post = Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState();
        BlockState eave = Blocks.DARK_OAK_STAIRS.defaultBlockState(), ridge = Blocks.DARK_OAK_SLAB.defaultBlockState();
        for (int u = -5; u <= 5; u++) for (int v = -4; v <= 4; v++) {
            int x = c.cx + r.getStepX() * u + f.getStepX() * v, z = c.cz + r.getStepZ() * u + f.getStepZ() * v, y = plan.deck;
            if (!in(cp, x, z)) continue;
            int a = Math.abs(u), b = Math.abs(v), roof = y + 7 - b;
            set(level, m, x, roof, z, b == 0 ? ridge : eave.setValue(StairBlock.FACING, v > 0 ? back : f));
            if (a == 4 && b <= 3) for (int q = y + 4; q < roof; q++) set(level, m, x, q, z, wall);   // the gable
            if (a > 4 || b > 3) continue;
            boolean side = a == 4, front = b == 3;
            for (int k = 1; k <= 3 && (side || front); k++) {
                BlockState st = wall;
                if (side && front) st = post;
                else if (v == 3 && u == 0 && k <= 2) st = Blocks.JUNGLE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, back)
                        .setValue(DoorBlock.HALF, k == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
                else if (k == 2 && (front && a == 2 || side && v == 0)) st = pane(front ? r : f);
                set(level, m, x, y + k, z, st);
            }
            if (side || front) continue;
            BlockState st = null;
            if (u == -3 && v <= -1) st = Blocks.GREEN_BED.defaultBlockState().setValue(BedBlock.FACING, back).setValue(BedBlock.PART, v == -1 ? BedPart.FOOT : BedPart.HEAD);
            else if (u == 3 && v == -2) st = Blocks.BOOKSHELF.defaultBlockState();
            else if (u == 2 && v == -2) st = Blocks.CRAFTING_TABLE.defaultBlockState();
            else if (a <= 1 && b <= 1) st = Blocks.GREEN_CARPET.defaultBlockState();
            if (st != null) set(level, m, x, y + 1, z, st);
            if (u == 3 && v == -2) set(level, m, x, y + 2, z, Blocks.LANTERN.defaultBlockState());
        }
    }

    /** A glass pane in a wall running along d. */
    private static BlockState pane(Direction d) {
        boolean x = d.getAxis() == Direction.Axis.X;
        return Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, x).setValue(CrossCollisionBlock.WEST, x)
                .setValue(CrossCollisionBlock.NORTH, !x).setValue(CrossCollisionBlock.SOUTH, !x);
    }

    /** One corner's giant jungle tree: a 2x2 trunk inside the platform's corner, its crown clear over the house's roof. */
    private static void tree(WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Plat c, int sx, int sz, int y, boolean ladder) {
        int ax = sx < 0 ? c.minX() : c.maxX() - 1, az = sz < 0 ? c.minZ() : c.maxZ() - 1;   // the trunk's low corner
        int top = y + CLEAR + 4 + hash(ax, az, 3) % 4;
        BlockState log = Blocks.JUNGLE_LOG.defaultBlockState(), wood = Blocks.JUNGLE_WOOD.defaultBlockState();
        for (int x = ax; x <= ax + 1; x++) for (int z = az; z <= az + 1; z++) if (in(cp, x, z))
            for (int q = top; q > level.getMinBuildHeight(); q--) {
                m.set(x, q, z);
                BlockState st = level.getBlockState(m);
                if (q < y && !st.isAir() && st.getFluidState().isEmpty() && !Ground.clutter(st)) break;   // the ground
                level.setBlock(m, q == top ? wood : log, 2);
            }
        // vines hanging down the trunk's outer side
        int vx = sx < 0 ? ax - 1 : ax + 2;
        for (int z = az; z <= az + 1; z++) if (in(cp, vx, z)) for (int q = y - 1; q > y - 2 - hash(vx, z, 4) % 6; q--)
            set(level, m, vx, q, z, Blocks.VINE.defaultBlockState().setValue(sx < 0 ? VineBlock.EAST : VineBlock.WEST, true));
        // the crown
        BlockState leaf = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int ox = ax + (sx < 0 ? -1 : 1), oz = az + (sz < 0 ? -1 : 1);
        double[] radius = {3.5, 5.5, 6.2, 5.4, 4.2, 2.4};
        for (int i = 0; i < radius.length; i++) for (int x = ox - 6; x <= ox + 7; x++) for (int z = oz - 6; z <= oz + 7; z++) {
            if (!in(cp, x, z) || Math.hypot(x - ox - 0.5, z - oz - 0.5) > radius[i] - (hash(x, z, 5 + i) % 3 == 0 ? 0.9 : 0)) continue;
            m.set(x, top - 3 + i, z);
            if (level.getBlockState(m).isAir()) level.setBlock(m, leaf, 2);
        }
        if (!ladder) return;
        // on the trunk's face along the platform's inside, up through the planks
        int lx = sx < 0 ? ax + 2 : ax - 1, lz = sz < 0 ? az + 1 : az;
        if (!in(cp, lx, lz)) return;
        BlockState rung = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, sx < 0 ? Direction.EAST : Direction.WEST);
        for (int q = y; q > level.getMinBuildHeight(); q--) {
            m.set(lx, q, lz);
            BlockState st = level.getBlockState(m);
            if (q < y && !st.isAir() && !Ground.clutter(st)) break;
            level.setBlock(m, rung, 2);
        }
    }

    private static boolean in(ChunkPos cp, int x, int z) { return x >> 4 == cp.x && z >> 4 == cp.z; }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        BlockState old = level.getBlockState(m);
        if (old.isAir() || Ground.clutter(old)) level.setBlock(m, st, 2);
    }
}
