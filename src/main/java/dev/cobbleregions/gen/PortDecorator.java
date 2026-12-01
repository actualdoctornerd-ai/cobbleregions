package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.Set;

/**
 * Town harbours (places.json "ports", written by the converter from its PORT_TOWNS table): a plank pier from the
 * shore in front of the town out to water at least {@value #DEPTH} deep, with log posts down to the seabed, fence
 * rails with lanterns, a wider head and a ladder down into the water at its end; where the games have one, a
 * lighthouse on a stone-brick plinth beside the pier head, and at ferry ports a small boat moored on the other side
 * of the head ({@link Boat}).
 *
 * <p>Like {@link RouteCenters}, the layout is worked out once per port from the terrain noise (so every chunk
 * agrees), and each chunk places only its own blocks as it finishes its features.
 */
public final class PortDecorator {

    private PortDecorator() {}

    static final int DEPTH = 5;          // water depth the pier reaches
    static final int HALF = 2;           // walkway half-width (5 wide, rails on the outer planks)
    static final int HEAD = 4, HEAD_LEN = 6;   // pier head: 9 wide, 6 long
    static final int MIN_LEN = 14, MAX_LEN = 110, SEARCH = 280;
    static final int TOWER = 18;
    static final int OPEN_WATER = 32;    // a lighthouse's shore: at least this much water straight out from it         // lighthouse wall height above the deck

    /** Pier along t from the anchor in (dx, dz), lateral l along (lx, lz) = (-dz, dx). Deck from t = start to end. */
    /** lighthouse: one stands at the pier head; light: {x, z, base y, door step x, door step z} of the lighthouse, or null. */
    /** A planned port's lighthouse {x, z, base y, ...}, or null (not planned yet, or none). */
    static int[] lightOf(Places.Port port) { return port.plan instanceof Plan p ? p.light() : null; }

    record Plan(int ax, int az, int dx, int dz, int deckY, int start, int root, int end, boolean lighthouse, int[] light, boolean boat, int seed, Set<Long> rails) {
        int x(int t, int l) { return ax + dx * t - dz * l; }
        int z(int t, int l) { return az + dz * t + dx * l; }
        int width(int t) { return t > end - HEAD_LEN ? HEAD : HALF; }
        int towerT() { return end - HEAD_LEN / 2; }
        int towerL() { return HEAD + 4; }
        int t(int x, int z) { return (x - ax) * dx + (z - az) * dz; }
        int l(int x, int z) { return -(x - ax) * dz + (z - az) * dx; }
    }
    private static final Plan NONE = new Plan(0, 0, 0, 0, 0, 0, 0, -1, false, null, false, 0, Set.of());

    public static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (Places p : s.places) for (Places.Port port : p.ports) {
            if (!port.pier) continue;
            if (Math.abs(port.x - cp.getMiddleBlockX()) > SEARCH + 160 || Math.abs(port.z - cp.getMiddleBlockZ()) > SEARCH + 160) continue;
            Plan plan = plan(level, port, cp);
            if (plan == NONE) continue;
            try {
                landPath(s, level, port, plan, cp);
                build(level, plan, cp, port);
            } catch (Exception e) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: pier failed in chunk {}: {}", port.name, cp, e.toString());
            }
        }
    }

    // ------------------------------------------------------------------------------------ planning

    /**
     * The pier is planned on the town's real ground, so only once its village is laid out (its flattening mask is known):
     * before that the town's ground is the natural terrain, which on some seeds is sea where the town will stand (seed 1:
     * Vermilion's whole town is raised out of the bay), so the town's own shore can't be found and an islet passed for it.
     * A chunk decorated before then gets no pier blocks (the plan isn't cached); that can only happen more than 8 chunks
     * from the village's start chunk, since every chunk within 8 is generated after the village. Within 8 chunks with
     * still no mask, the village was never placed (or floats on the water): plan on the ground as it is.
     */
    private static Plan plan(WorldGenLevel level, Places.Port port, ChunkPos cp) {
        if (port.plan instanceof Plan p) return p;
        Object[] tw = port.town == null || CobbleRegionsState.get() == null ? null : CobbleRegionsState.get().town(port.town);
        if (tw != null) {
            Places.Town town = (Places.Town) tw[0];
            int scx = (int) Math.floor(town.cx) >> 4, scz = (int) Math.floor(town.cz) >> 4;
            if (town.mask == null && !town.fixedMask && Math.max(Math.abs(cp.x - scx), Math.abs(cp.z - scz)) > 8) return NONE;
        }
        synchronized (port) {
            if (port.plan instanceof Plan p) return p;
            Plan p;
            try {
                p = makePlan(level, port);
            } catch (Exception e) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: could not plan the pier: {}", port.name, e.toString());
                p = NONE;
            }
            port.plan = p;
            return p;
        }
    }

    private static Plan makePlan(WorldGenLevel level, Places.Port port) {
        ServerLevel sl = level.getLevel();
        var gen = sl.getChunkSource().getGenerator();
        var rs = sl.getChunkSource().randomState();
        int sea = gen.getSeaLevel(), water = sea - 1;   // top water block
        int cx = (int) Math.floor(port.x), cz = (int) Math.floor(port.z);
        // From the town centre cell straight out to sea; if that line finds no shore, try lines beside it.
        for (int off : new int[]{0, 10, -10, 20, -20, 30, -30}) {
            int ax = cx - port.dz * off, az = cz + port.dx * off;
            // The line starts on the town's own shore, whatever the seed: walk out from the town centre along the pier's
            // direction to the first open sea (SHORE_RUN blocks of water in a row that aren't one of CobbleRegions's rivers or
            // lakes), and start just before it. Starting at the port cell instead took whatever land was there: an islet in
            // the bay on some seeds (seed 1: Vermilion's pier ran from an islet 50 blocks off the town), and the walk back
            // from a sea port cell let the islet pass as long as it lay inside the town's tiles.
            Object[] tw = port.town == null || CobbleRegionsState.get() == null ? null : CobbleRegionsState.get().town(port.town);
            if (tw != null) {
                Places.Town town = (Places.Town) tw[0];
                int back = (int) Math.round((ax - town.cx) * port.dx + (az - town.cz) * port.dz);   // port cell ahead of the centre
                int sx = ax - port.dx * Math.max(0, back), sz = az - port.dz * Math.max(0, back);
                int shore = townShore(level, gen, rs, town, (Places) tw[1], sx, sz, port.dx, port.dz, Math.max(0, back), Math.max(0, back) + SHORE_REACH, water);
                if (shore < 1) continue;   // the centre line is in the sea, or no open sea ahead: try a line beside it
                ax = sx + port.dx * (shore - 1); az = sz + port.dz * (shore - 1);
                if (shore - 1 != Math.max(0, back))
                    CobbleRegions.LOG.info("[Cobble Regions] {}: the pier line starts on the town's shore, {} blocks from its centre line ({} from the port cell)",
                            port.name, shore - 1, shore - 1 - Math.max(0, back));
            }
            int root = -1, deep = -1, deepest = -1, deepestY = Integer.MAX_VALUE;
            boolean seenLand = false;
            int landAhead = 0;
            for (int t = 0; t <= SEARCH; t++) {
                int x = ax + port.dx * t, z = az + port.dz * t;
                int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1;
                if (root < 0) {
                    if (floor >= water) { seenLand = true; continue; }
                    if (!seenLand) break;          // the line starts in water: not this one
                    root = t - 1;
                    continue;
                }
                // land again before deep water (an islet, not a sandbar's speck): not this line
                // (the pier then ends short of it if there is room, at the deepest water before it)
                if (floor >= water) {
                    if (++landAhead >= 4) {
                        if (t - landAhead - 2 >= root + MIN_LEN && deepest >= 0) { deepest = Math.min(deepest, t - landAhead - 2); break; }
                        root = -2; break;
                    }
                    continue;
                }
                landAhead = 0;
                if (floor < deepestY) { deepestY = floor; deepest = t; }
                if (water - floor >= DEPTH) { deep = t; break; }
                if (t - root > MAX_LEN) break;
            }
            if (root < 0) continue;
            int end;
            if (deep >= 0) end = Math.max(root + MIN_LEN, deep + 3);
            else {
                end = Math.max(root + MIN_LEN, Math.min(root + MAX_LEN, deepest));
                CobbleRegions.LOG.info("[Cobble Regions] {}: water only {} deep within {} blocks of the shore; pier ends there", port.name, water - deepestY, MAX_LEN);
            }
            int deckY = sea + 1;
            int seed = port.name.hashCode() & 0x7FFFFFFF;
            boolean head = "head".equals(port.lighthouse);
            Plan p0 = new Plan(ax, az, port.dx, port.dz, deckY, Math.max(0, root - 3), root, end, head, null, port.boat, seed, Set.of());
            Set<Long> rails = new HashSet<>();
            for (int t = root; t <= end; t++) for (int l = -HEAD; l <= HEAD; l++) if (isRail(p0, t, l)) rails.add(BlockPos.asLong(p0.x(t, l), 0, p0.z(t, l)));
            int[] light = head ? new int[]{p0.x(p0.towerT(), p0.towerL()), p0.z(p0.towerT(), p0.towerL()), deckY, port.dz, -port.dx}
                    : port.lighthouse != null ? shoreLight(level, port, cx, cz, deckY) : null;
            Plan p = new Plan(ax, az, port.dx, port.dz, deckY, p0.start(), root, end, head, light, port.boat, seed, rails);
            CobbleRegions.LOG.info("[Cobble Regions] {}: pier from {} {} to {} {} ({} blocks over water){}{}", port.name, p.x(root, 0), p.z(root, 0),
                    p.x(end, 0), p.z(end, 0), end - root, light != null ? ", lighthouse at " + light[0] + " " + light[2] + " " + light[1] : "",
                    port.boat ? ", boat moored at the head" : "");
            return p;
        }
        CobbleRegions.LOG.warn("[Cobble Regions] {}: no shore found within {} blocks of the town; no pier", port.name, SEARCH);
        return NONE;
    }

    /** How far past the port cell the town's shore may lie; and how much open water in a row makes it the sea. */
    static final int SHORE_REACH = 100, SHORE_RUN = 12;

    /**
     * From (x, z) on the town's ground, along (dx, dz): the index of the first block of open sea (SHORE_RUN water columns
     * in a row, none of them a CobbleRegions river or lake), or -1 (none within `reach`, or the line starts in the sea). Ponds,
     * streams and canals inside the town don't count, and an islet beyond the shore is never reached.
     */
    private static int townShore(WorldGenLevel level, net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.world.level.levelgen.RandomState rs,
                                 Places.Town town, Places places, int x, int z, int dx, int dz, int lead, int reach, int water) {
        CobbleRegionsState s = CobbleRegionsState.get();
        int run = 0;
        boolean seenLand = false;
        for (int t = 0; t <= reach + SHORE_RUN; t++) {
            int bx = x + dx * t, bz = z + dz * t;
            boolean sea = gen.getBaseHeight(bx, bz, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1 < water
                    && (s == null || !s.column(bx, bz).hasWater());
            if (!sea) {
                // the first land on the line is the town's own ground (its village, or its tiles before it has one), not an islet
                if (!seenLand && !ownGround(town, places, bx, bz)) return -1;
                seenLand = true; run = 0; continue;
            }
            if (!seenLand) { if (t > lead) return -1; continue; }   // a line beside the village may start in the water
            if (++run >= SHORE_RUN) return t - SHORE_RUN + 1;
        }
        return -1;
    }

    /** Within 16 blocks of the town's built ground (its flattening mask), or inside its tiles while it has none. */
    private static boolean ownGround(Places.Town town, Places places, int x, int z) {
        int[][] mk = town.mask;
        if (mk == null) return places.distanceToTown(town, x, z) <= 0;
        for (int[] q : mk) if (x >= q[0] - 16 && x <= q[2] + 16 && z >= q[1] - 16 && z <= q[3] + 16) return true;
        return false;
    }

    /**
     * A lighthouse on the shore at one end of the town's sea edge (as in the games): from a point ~100 blocks along the
     * edge toward that end, straight out to sea; it stands on the waterline (half on land, a small headland), door
     * toward the town.
     */
    private static int[] shoreLight(WorldGenLevel level, Places.Port port, int cx, int cz, int deckY) {
        ServerLevel sl = level.getLevel();
        var gen = sl.getChunkSource().getGenerator();
        var rs = sl.getChunkSource().randomState();
        int water = gen.getSeaLevel() - 1;
        String e = port.lighthouse;
        int ex = e.equals("E") ? 1 : e.equals("W") ? -1 : 0, ez = e.equals("S") ? 1 : e.equals("N") ? -1 : 0;
        int sideX = ex * Math.abs(port.dz), sideZ = ez * Math.abs(port.dx);   // only the part across the pier direction
        for (int off : new int[]{100, 80, 60, 120, 40}) {
            int ax = cx + sideX * off, az = cz + sideZ * off;
            boolean seenLand = false;
            for (int t = 0; t <= SEARCH; t++) {
                int x = ax + port.dx * t, z = az + port.dz * t;
                int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1;
                if (floor >= water) { seenLand = true; continue; }
                if (!seenLand) break;
                // the open sea, not a pond or a stream: water on and on ahead (the Glitter Lighthouse's 23-block plinth stands
                // out in it; a pond in the middle of Olivine was taken for the shore)
                boolean open = true;
                for (int k = 1; k <= OPEN_WATER && open; k += 3)
                    if (gen.getBaseHeight(x + port.dx * k, z + port.dz * k, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1 >= water) open = false;
                if (!open) continue;
                int lx = x + port.dx, lz = z + port.dz;   // one block out: the plinth sits half in the water
                int g = gen.getBaseHeight(lx, lz, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1;
                return new int[]{lx, lz, Math.max(deckY, g), -port.dx, -port.dz};
            }
        }
        CobbleRegions.LOG.warn("[Cobble Regions] {}: no shore for the lighthouse at the town's {} end", port.name, e);
        return null;
    }

    /** Rail positions: the outer planks along both sides, the head's back corners and its front (gap for the ladder). */
    private static boolean isRail(Plan p, int t, int l) {
        if (t < p.root() || t > p.end()) return false;
        int w = p.width(t), a = Math.abs(l);
        if (a > w) return false;
        if (a == w) return !(p.lighthouse() && l == HEAD && t > p.end() - HEAD_LEN)   // the lighthouse side of the head stays open
                && !(p.boat() && l == -HEAD && Boat.gangway(p, t));                     // and the gangway to the boat
        if (t == p.end()) return l != 0;
        return t == p.end() - HEAD_LEN + 1 && a > HALF;
    }

    // ------------------------------------------------------------------------------------ building

    /**
     * The walk from the town to the pier: a 3-wide plank path on the ground along the pier's line, from the last of the
     * village's built ground (its flattening mask) to where the pier deck starts, so the pier joins the streets. It is laid
     * from the mask when the chunk is built (the village is always laid out by then near the town), whatever the order the
     * pier was planned in.
     */
    private static void landPath(CobbleRegionsState s, WorldGenLevel level, Places.Port port, Plan p, ChunkPos cp) {
        if (port.town == null) return;
        Object[] tw = s.town(port.town);
        if (tw == null) return;
        Places.Town town = (Places.Town) tw[0];
        int[][] mk = town.mask;
        // A straight path from the town centre to the pier's landward end (the same line whatever order chunks come in);
        // the village's own built ground along it is left as built. A chunk shaped before the village existed is far out.
        int sx = p.x(p.start(), 0), sz = p.z(p.start(), 0);
        int qx = (int) Math.floor(town.cx), qz = (int) Math.floor(town.cz);
        double best = Math.hypot(sx - qx, sz - qz);
        if (best < 2 || best > 400) return;
        if (mk == null) mk = new int[0][];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double len = best, ux = (sx - qx) / len, uz = (sz - qz) / len;
        for (double t = 0; t <= len; t += 0.5) for (int l = -1; l <= 1; l++) {
            int x = (int) Math.floor(qx + ux * t - uz * l + 0.5), z = (int) Math.floor(qz + uz * t + ux * l + 0.5);
            if ((x >> 4) != cp.x || (z >> 4) != cp.z) continue;
            boolean inTown = false;
            for (int[] b : mk) if (x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3]) { inTown = true; break; }
            if (inTown) continue; // the streets themselves stay as built
            int g = groundTop(level, m, x, z, p.deckY() + 40);
            m.set(x, g + 1, z);
            if (!level.getBlockState(m).getFluidState().isEmpty()) continue; // water here: the pier deck covers it
            m.set(x, g, z);
            BlockState st = level.getBlockState(m);
            if (!(st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(Blocks.GRAVEL) || st.is(BlockTags.BASE_STONE_OVERWORLD))) continue; // natural ground only
            level.setBlock(m, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
            clear(level, m, x, g + 1, z, 3);
        }
    }

    private static void build(WorldGenLevel level, Plan p, ChunkPos cp, Places.Port port) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int deck = p.deckY();
        for (int t = p.start(); t <= p.end() + 1; t++) for (int l = -HEAD; l <= HEAD; l++) {
            int x = p.x(t, l), z = p.z(t, l);
            if ((x >> 4) != cp.x || (z >> 4) != cp.z) continue;
            if (t == p.end() + 1) {                // ladder down into the water off the pier end
                if (l == 0) ladder(level, m, p, x, z);
                continue;
            }
            if (Math.abs(l) > p.width(t)) continue;
            int g = groundTop(level, m, x, z, deck + 8);
            if (g >= deck) continue;              // still on land above the deck: the shore itself is the path
            clear(level, m, x, deck + 1, z, 4);
            m.set(x, deck, z);
            level.setBlock(m, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
            if (t < p.root()) { fill(level, m, x, deck - 1, z, Blocks.SPRUCE_PLANKS.defaultBlockState()); continue; }
            boolean rail = p.rails().contains(BlockPos.asLong(x, 0, z));
            boolean post = rail && ((t - p.root()) % 4 == 0 || t == p.end() || t == p.end() - HEAD_LEN + 1) || (t == p.end() && l == 0);
            if (post) fill(level, m, x, deck - 1, z, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
            if (rail) {
                m.set(x, deck + 1, z);
                level.setBlock(m, fence(p, x, z), 2);
                boolean corner = t == p.end() || t == p.end() - HEAD_LEN + 1;
                if (post && ((t - p.root()) % 8 == 0 || corner)) {
                    m.set(x, deck + 2, z);
                    level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2);
                }
            }
        }
        landing(level, m, p, cp);
        if (p.light() != null && SetPieces.glitter(port) && !p.lighthouse()) SetPieces.buildGlitter(level, port, p.light(), cp);   // Olivine: the Glitter Lighthouse
        else if (p.light() != null) lighthouse(level, m, p.light(), cp);
        if (p.boat()) Boat.build(level, m, p, cp);
    }

    private static BlockState fence(Plan p, int x, int z) {
        BlockState f = Blocks.SPRUCE_FENCE.defaultBlockState();
        return f.setValue(CrossCollisionBlock.NORTH, p.rails().contains(BlockPos.asLong(x, 0, z - 1)))
                .setValue(CrossCollisionBlock.SOUTH, p.rails().contains(BlockPos.asLong(x, 0, z + 1)))
                .setValue(CrossCollisionBlock.EAST, p.rails().contains(BlockPos.asLong(x + 1, 0, z)))
                .setValue(CrossCollisionBlock.WEST, p.rails().contains(BlockPos.asLong(x - 1, 0, z)));
    }

    private static void ladder(WorldGenLevel level, BlockPos.MutableBlockPos m, Plan p, int x, int z) {
        Direction out = Direction.fromDelta(p.dx(), 0, p.dz());
        if (out == null) return;
        int bottom = Math.max(groundTop(level, m, x, z, p.deckY()) + 1, p.deckY() - 6);
        for (int y = p.deckY(); y >= bottom; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (!(st.isAir() || st.is(Blocks.WATER) || st.canBeReplaced())) break;
            BlockState lad = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out)
                    .setValue(LadderBlock.WATERLOGGED, st.is(Blocks.WATER));
            level.setBlock(m, lad, 2);
        }
    }

    /** A white lighthouse with red bands, lamp room and gallery, on a round stone-brick plinth (pier head or shore). */
    static void lighthouse(WorldGenLevel level, BlockPos.MutableBlockPos m, int[] light, ChunkPos cp) {
        int tx = light[0], tz = light[1];
        int deck = light[2], top = deck + TOWER;
        // Door faces the pier or the town, ladder on the opposite inner wall.
        int ix = light[3], iz = light[4];
        Direction toPier = Direction.fromDelta(ix, 0, iz);
        for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
            int x = tx + a, z = tz + b;
            if ((x >> 4) != cp.x || (z >> 4) != cp.z) continue;
            int ring = Math.max(Math.abs(a), Math.abs(b));
            boolean corner3 = Math.abs(a) == 3 && Math.abs(b) == 3, corner2 = Math.abs(a) == 2 && Math.abs(b) == 2;
            if (a * a + b * b <= 11) {               // plinth, seabed to deck
                fill(level, m, x, deck, z, Blocks.STONE_BRICKS.defaultBlockState());
                m.set(x, deck, z);
                level.setBlock(m, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                clear(level, m, x, deck + 1, z, TOWER + 8);
            }
            int along = a * ix + b * iz;             // + towards the pier
            int side = a * iz - b * ix;
            boolean wall = ring == 2 && !corner2, inside = ring <= 1;
            for (int y = deck + 1; y <= top + 6; y++) {
                BlockState st = null;
                if (y <= top) {
                    if (wall) {
                        boolean door = along == 2 && side == 0 && y <= deck + 2;
                        int k = y - deck;
                        st = door ? Blocks.AIR.defaultBlockState()
                                : (k >= 6 && k <= 7) || (k >= 13 && k <= 14) ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
                    } else if (inside && along == -1 && side == 0) {
                        st = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, toPier);
                    }
                } else if (y == top + 1) {           // gallery floor, ladder hole
                    if (ring <= 3 && !corner3) st = (along == -1 && side == 0) ? Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, toPier)
                            : Blocks.STONE_BRICKS.defaultBlockState();
                } else if (y == top + 2) {           // gallery rail, lamp room glass, lamp
                    if (ring == 3 && !corner3) st = Blocks.STONE_BRICK_WALL.defaultBlockState();
                    else if (wall) st = Blocks.GLASS.defaultBlockState();
                    else if (a == 0 && b == 0) st = Blocks.SEA_LANTERN.defaultBlockState();
                } else if (y <= top + 4) {
                    if (wall) st = Blocks.GLASS.defaultBlockState();
                    else if (a == 0 && b == 0) st = Blocks.GLOWSTONE.defaultBlockState();
                } else if (y == top + 5) {           // roof
                    if (wall || corner2) st = Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                    else if (inside) st = Blocks.STONE_BRICKS.defaultBlockState();
                } else if (a == 0 && b == 0) {
                    st = Blocks.LIGHTNING_ROD.defaultBlockState();
                }
                if (st != null) { m.set(x, y, z); level.setBlock(m, st, 2); }
            }
        }
    }

    /**
     * Where the shore stands higher than the deck (the deck is at sea level + 1), the bank before the pier's first plank is
     * cut down 1 in 1 to the deck's height across the walkway (and a block either side), so the pier doesn't run into a
     * bank wall that buried its landing by up to 6 blocks.
     */
    private static void landing(WorldGenLevel level, BlockPos.MutableBlockPos m, Plan p, ChunkPos cp) {
        for (int t = p.start() - 1; t >= p.start() - 12; t--) {
            int allowed = p.deckY() + (p.start() - 1 - t);   // top block allowed here
            for (int l = -HALF - 1; l <= HALF + 1; l++) {
                int x = p.x(t, l), z = p.z(t, l);
                if ((x >> 4) != cp.x || (z >> 4) != cp.z) continue;
                for (int y = allowed + 1; y <= allowed + 10; y++) {
                    m.set(x, y, z);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir()) continue;
                    if (!st.getFluidState().isEmpty()) break;
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                }
                m.set(x, allowed, z);
                BlockState top = level.getBlockState(m);
                if (top.is(Blocks.DIRT) || top.is(Blocks.STONE)) level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                // ... and where the shore lies lower than the deck (a beach), it is raised 1 in 1 up to the first plank, so
                // the landing has no drop beside or before it (Snowpoint's stood 2 over the sand)
                int want = p.deckY() - (p.start() - 1 - t);
                int g = allowed;
                for (; g > want - 8; g--) { m.set(x, g, z); BlockState st = level.getBlockState(m); if (!st.isAir() && !(st.canBeReplaced() && st.getFluidState().isEmpty())) break; }
                m.set(x, g, z);
                if (g < want && g > want - 8 && level.getBlockState(m).getFluidState().isEmpty()) {
                    for (int y = g; y <= want; y++) { m.set(x, y, z); level.setBlock(m, (y == want ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2); }
                }
            }
        }
    }

    /**
     * Grounding audit (command/StructureCheck): where the pier meets the land (the deck's first plank against the ground
     * just landward of it, as a door step) and the lighthouse (the Glitter Lighthouse at Olivine) on its plinth.
     */
    public static java.util.List<dev.cobbleregions.command.Grounding.Result> ground(ServerLevel level, Places.Port port) {
        java.util.List<dev.cobbleregions.command.Grounding.Result> out = new java.util.ArrayList<>();
        if (!(port.plan instanceof Plan p) || p == NONE) return out;
        for (int t = p.start() - 4; t <= p.end(); t += 8) level.getChunk(p.x(t, 0) >> 4, p.z(t, 0) >> 4);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int worst = 0; String at = null;
        for (int l = -HALF + 1; l <= HALF - 1; l++) {
            int x = p.x(p.start() - 1, l), z = p.z(p.start() - 1, l);
            int g = Integer.MIN_VALUE;
            for (int y = p.deckY() + 6; y > p.deckY() - 12; y--) { m.set(x, y, z); BlockState st = level.getBlockState(m); if (st.blocksMotion() && !st.is(BlockTags.LEAVES)) { g = y; break; } }
            int step = g == Integer.MIN_VALUE ? -12 : g - p.deckY();
            if (Math.abs(step) > Math.abs(worst)) { worst = step; at = x + " " + z; }
        }
        int x0 = Math.min(p.x(p.start(), -HALF), p.x(p.start() + 2, HALF)), x1 = Math.max(p.x(p.start(), -HALF), p.x(p.start() + 2, HALF));
        int z0 = Math.min(p.z(p.start(), -HALF), p.z(p.start() + 2, HALF)), z1 = Math.max(p.z(p.start(), -HALF), p.z(p.start() + 2, HALF));
        out.add(new dev.cobbleregions.command.Grounding.Result(port.name + ": pier landing", "pier", new net.minecraft.world.level.levelgen.structure.BoundingBox(x0, p.deckY(), z0, x1, p.deckY(), z1),
                null, p.deckY(), 0, 0, 0, Integer.MIN_VALUE, Integer.MIN_VALUE, 1, worst, at));
        int[] li = p.light();
        if (li != null && SetPieces.glitter(port) && !p.lighthouse()) {
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) level.getChunk((li[0] >> 4) + dx, (li[1] >> 4) + dz);
            int[] g = SetPieces.GLITTERS.get(port);
            if (g != null) out.add(dev.cobbleregions.command.Grounding.measure(level, "Olivine Glitter Lighthouse", "set piece",
                    SetPieces.boxAt(SetPieces.GLITTER, net.minecraft.world.level.block.Rotation.values()[g[3]], g[0], g[1], g[2]), null));
        } else if (li != null) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk((li[0] >> 4) + dx, (li[1] >> 4) + dz);
            out.add(dev.cobbleregions.command.Grounding.measure(level, port.name + ": lighthouse", "pier", new net.minecraft.world.level.levelgen.structure.BoundingBox(li[0] - 3, li[2], li[1] - 3, li[0] + 3, li[2] + TOWER, li[1] + 3), null));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------ helpers

    /** Top solid block (water, plants and kelp don't count) at or below from. */
    private static int groundTop(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int from) {
        int min = level.getMinBuildHeight();
        for (int y = Math.min(from, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)); y > min; y--) {
            m.set(x, y, z);
            if (!soft(level.getBlockState(m))) return y;
        }
        return min;
    }

    private static boolean soft(BlockState st) {
        return st.isAir() || !st.getFluidState().isEmpty() || st.canBeReplaced() || st.is(BlockTags.LEAVES) || RoadDecorator.isClutter(st);
    }

    /** Column of block from y down to the first solid block. */
    private static void fill(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState block) {
        int min = level.getMinBuildHeight();
        for (; y > min; y--) {
            m.set(x, y, z);
            if (!soft(level.getBlockState(m))) break;
            level.setBlock(m, block, 2);
        }
    }

    private static void clear(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y0, int z, int h) {
        for (int y = y0; y < y0 + h; y++) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || RoadDecorator.isClutter(st)) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------------------------ the moored boat

    /**
     * A small ferry boat (14-18 long, 7 wide) moored on the -l side of the pier head, bow out to sea: plank hull with a
     * trim stripe on the waterline, stripped-log sides, deck one block below the pier deck, rails, a cabin with windows,
     * and a funnel (with smoke) or a mast with a lantern. Wood, trim and cabin colours come from the port name.
     */
    static final class Boat {
        private Boat() {}

        static final int CENTRE_L = -(HEAD + 5);   // hull centre line; half-beam 3 leaves a one-block gap to the head

        static final Block[][] WOODS = {   // hull planks, stripped log, fence, slab
                {Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB},
                {Blocks.OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_SLAB},
                {Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB},
                {Blocks.BIRCH_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_FENCE, Blocks.OAK_SLAB},
                {Blocks.MANGROVE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB}};
        static final Block[] TRIMS = {Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.CYAN_TERRACOTTA,
                Blocks.GREEN_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.GRAY_TERRACOTTA};
        static final Block[] CABINS = {Blocks.WHITE_TERRACOTTA, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_TERRACOTTA,
                Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE};

        static int length(Plan p) { return 14 + p.seed() % 5; }
        static int centreT(Plan p) { return p.end() - HEAD_LEN / 2; }
        static int sternT(Plan p) { return centreT(p) - length(p) / 2; }
        static boolean gangway(Plan p, int t) { int c = centreT(p); return t == c || t == c - 1; }

        /** Half-beam at u (0 = stern): 3 amidships, narrowing to a point at the bow; -1 off the boat. */
        static int half(int u, int len) {
            if (u < 0 || u >= len) return -1;
            if (u == 0) return 2;
            if (u == len - 1) return 0;
            if (u == len - 2) return 1;
            return u >= len - 4 ? 2 : 3;
        }

        static boolean rail(Plan p, int t, int l) {
            int u = t - sternT(p), v = l - CENTRE_L, w = half(u, length(p));
            if (w < 0 || Math.abs(v) != w) return false;
            return !(v == w && gangway(p, t));   // gap where the gangway comes aboard
        }

        static void build(WorldGenLevel level, BlockPos.MutableBlockPos m, Plan p, ChunkPos cp) {
            int seed = p.seed(), len = length(p), sea = p.deckY() - 1, water = sea - 1;
            Block[] wood = WOODS[seed % WOODS.length];
            BlockState planks = wood[0].defaultBlockState();
            BlockState side = wood[1].defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            BlockState deckWood = WOODS[(seed / 7 + 1) % WOODS.length][0].defaultBlockState();
            BlockState trim = TRIMS[(seed / 5) % TRIMS.length].defaultBlockState();
            BlockState cabin = CABINS[(seed / 31) % CABINS.length].defaultBlockState();
            BlockState slab = wood[3].defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            BlockState air = Blocks.AIR.defaultBlockState();
            boolean funnel = (seed / 11) % 2 == 0;
            int c0 = 2, c1 = 5 + (seed >> 3) % 2, mastU = Math.min(len - 5, c1 + 3);
            for (int u = 0; u < len; u++) for (int v = -3; v <= 4; v++) {
                int t = sternT(p) + u, l = CENTRE_L + v;
                int x = p.x(t, l), z = p.z(t, l);
                if ((x >> 4) != cp.x || (z >> 4) != cp.z) continue;
                if (v == 4) {                          // gangway plank from the pier head onto the deck
                    if (gangway(p, t)) {
                        put(level, m, x, sea, z, deckWood);
                        for (int y = sea + 1; y <= sea + 3; y++) put(level, m, x, y, z, air);
                    }
                    continue;
                }
                int w = half(u, len), a = Math.abs(v);
                if (a > w) continue;
                if (a <= w - 2) put(level, m, x, water - 2, z, planks);                 // keel
                if (a <= w - 1) put(level, m, x, water - 1, z, planks);
                put(level, m, x, water, z, a == w ? trim : planks);                     // trim stripe on the waterline
                put(level, m, x, sea, z, a == w ? side : deckWood);                     // deck and sides
                for (int y = sea + 1; y <= sea + 9; y++) put(level, m, x, y, z, air);
                if (rail(p, t, l)) {
                    put(level, m, x, sea + 1, z, fence(p, wood[2].defaultBlockState(), x, z));
                    if (u == 0 || u == len - 1 || u == len - 4) put(level, m, x, sea + 2, z, Blocks.LANTERN.defaultBlockState());
                    continue;
                }
                if (u >= c0 && u <= c1 && a <= 2) {     // cabin / wheelhouse
                    boolean wall = u == c0 || u == c1 || a == 2, door = u == c1 && v == 0;
                    for (int y = sea + 1; y <= sea + 3; y++) {
                        if (!wall || (door && y <= sea + 2)) continue;
                        boolean window = y == sea + 2 && ((a == 2 && u > c0 && u < c1) || (u == c1 && a == 1));
                        put(level, m, x, y, z, window ? Blocks.GLASS_PANE.defaultBlockState() : cabin);
                    }
                    put(level, m, x, sea + 4, z, slab);                                  // roof
                    if (u == c0 + 1 && v == 1) put(level, m, x, sea + 1, z, Blocks.LANTERN.defaultBlockState());
                    if (u == c1 - 1 && v == 0) put(level, m, x, sea + 1, z, Blocks.BARREL.defaultBlockState());   // the helm
                    if (funnel && u == c0 + 1 && v == 0) {
                        for (int y = sea + 4; y <= sea + 6; y++) put(level, m, x, y, z, trim);
                        put(level, m, x, sea + 7, z, Blocks.CAMPFIRE.defaultBlockState());   // smoke from the funnel
                    }
                } else if (!funnel && u == mastU && v == 0) {
                    for (int y = sea + 1; y <= sea + 7; y++) put(level, m, x, y, z, wood[2].defaultBlockState());
                    put(level, m, x, sea + 8, z, Blocks.LANTERN.defaultBlockState());
                }
            }
        }

        private static BlockState fence(Plan p, BlockState f, int x, int z) {
            return f.setValue(CrossCollisionBlock.NORTH, rail(p, p.t(x, z - 1), p.l(x, z - 1)))
                    .setValue(CrossCollisionBlock.SOUTH, rail(p, p.t(x, z + 1), p.l(x, z + 1)))
                    .setValue(CrossCollisionBlock.EAST, rail(p, p.t(x + 1, z), p.l(x + 1, z)))
                    .setValue(CrossCollisionBlock.WEST, rail(p, p.t(x - 1, z), p.l(x - 1, z)));
        }

        private static void put(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
            m.set(x, y, z);
            level.setBlock(m, st, 2);
        }
    }
}
