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
 * Part of {@link SetPieces}: the Mt. Chimney cable car. Base station at Lavaridge's edge, summit station high by the crater
 * (both on pads added once the terrain is known, {@link #planPads}), lattice pylons where the line would come within
 * {@link #CLEAR} blocks of the ground, two chain cables between the station bays and the pylon tops, and two gondolas.
 */
final class CableCar {

    private CableCar() {}

    // ------------------------------------------------------------------------------------ Mt. Chimney cable car

    static final String GROUDON = "Mt. Chimney (Groudon)", ROUTE = "Route 112", TOWN = "Lavaridge";
    static final int CLEAR = 12;           // the line keeps this far over the ground (a gondola hangs 7 under it)
    static final int PYLON_LINE = 24;      // line height over the pylon's bottom (sheaves at template y 23)
    static final int MAX_SPAN = 130;
    static final int ZC = 11;              // station template: cable centre line z; bay wall x 0 (base) / 18 (summit); line y 9
    static final Map<Places, Cable> CABLES = new ConcurrentHashMap<>();

    static final class Cable {
        boolean alongX; int cross;          // the line runs along x (at z = cross) or along z (at x = cross)
        Rotation rot;
        BoundingBox baseBox, summitBox;
        int[] supA, supY;                   // supports along the axis (summit bay ... pylons ... base bay) and the line height there
        final List<BoundingBox> pylons = new ArrayList<>();
        final List<BoundingBox> gondolas = new ArrayList<>();
        int sagTotal;

        int lineY(int a) {
            for (int i = 0; i + 1 < supA.length; i++) {
                int a0 = supA[i], a1 = supA[i + 1];
                if ((a - a0) * (a - a1) > 0) continue;
                int n = Math.abs(a1 - a0);
                if (n == 0) return supY[i];
                double t = Math.abs(a - a0) / (double) n;
                double sag = Math.min(3.0, n / 40.0) * 4 * t * (1 - t);
                return (int) Math.round(supY[i] + (supY[i + 1] - supY[i]) * t - sag);
            }
            return Integer.MIN_VALUE;
        }

        void build(WorldGenLevel level, BoundingBox cb) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (BoundingBox b : new BoundingBox[]{baseBox, summitBox}) {
                if (!b.intersects(cb)) continue;
                for (int x = Math.max(b.minX(), cb.minX()); x <= Math.min(b.maxX(), cb.maxX()); x++)
                    for (int z = Math.max(b.minZ(), cb.minZ()); z <= Math.min(b.maxZ(), cb.maxZ()); z++) {
                        clearPlants(level, m, x, z, b.minY(), b.maxY() + 6);
                        fillDown(level, m, x, b.minY() - 1, z, Blocks.STONE.defaultBlockState(), 24);
                    }
                place(level, b == baseBox ? BASE : SUMMIT, rot, b, cb);
                lift(level, b, cb);
            }
            Rotation pr = alongX ? Rotation.NONE : Rotation.CLOCKWISE_90;
            for (BoundingBox b : pylons) {
                if (!b.intersects(cb)) continue;
                place(level, PYLON, pr, b, cb);
                for (int dx : new int[]{1, 5}) for (int dz : new int[]{1, 5}) {   // the four legs carried down to the ground
                    int x = b.minX() + dx, z = b.minZ() + dz;
                    if (!cb.isInside(new BlockPos(x, cb.minY(), z))) continue;
                    fillDown(level, m, x, b.minY() - 1, z, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 96);
                }
            }
            // the two chain lines (2 either side of the centre line), stepping vertically where the height changes
            int lo = Math.min(supA[0], supA[supA.length - 1]), hi = Math.max(supA[0], supA[supA.length - 1]);
            int amin = alongX ? cb.minX() : cb.minZ(), amax = alongX ? cb.maxX() : cb.maxZ();
            BlockState along = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
            BlockState up = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
            for (int off : new int[]{-2, 2}) {
                int c = cross + off;
                int cmin = alongX ? cb.minZ() : cb.minX(), cmax = alongX ? cb.maxZ() : cb.maxX();
                if (c < cmin || c > cmax) continue;
                for (int a = Math.max(lo, amin); a <= Math.min(hi, amax); a++) {
                    if (inside(a, c)) continue; // the stations and pylons carry their own line
                    int y = lineY(a), yp = lineY(a == lo ? a : a - 1);
                    if (y == Integer.MIN_VALUE) continue;
                    int x = alongX ? a : c, z = alongX ? c : a;
                    // a corridor clear of trees (the gondolas pass under the line)
                    for (int w = -1; w <= 1; w++) clearPlants(level, m, alongX ? x : x + w, alongX ? z + w : z, y - 8, y + 1);
                    if (yp != Integer.MIN_VALUE && yp != y) for (int yy = Math.min(y, yp); yy <= Math.max(y, yp); yy++) set(level, m, x, yy, z, up);
                    else set(level, m, x, y, z, along);
                }
            }
            for (BoundingBox g : gondolas) if (g.intersects(cb)) place(level, GONDOLA, alongX ? Rotation.CLOCKWISE_90 : Rotation.NONE, g, cb);
        }

        /**
         * P-07: the car standing in each station rides to the other one: a pressure plate on the car's floor, a command
         * block under it, which teleports whoever stands there to the platform in front of the other station's car (not
         * onto its plate, or they would ride back at once).
         */
        private void lift(WorldGenLevel level, BoundingBox b, BoundingBox cb) {
            boolean base = b == baseBox;
            BlockPos car = spot(b, base ? 3 : 15, 3, 13);
            if (!cb.isInside(car)) return;
            BlockPos to = spot(base ? summitBox : baseBox, base ? 15 : 3, 4, 10);
            level.setBlock(car, Blocks.COMMAND_BLOCK.defaultBlockState(), 2);
            if (level.getBlockEntity(car) instanceof net.minecraft.world.level.block.entity.CommandBlockEntity be)
                be.getCommandBlock().setCommand("tp @p[distance=..3] " + to.getX() + ".5 " + to.getY() + " " + to.getZ() + ".5");
            level.setBlock(car.above(), Blocks.STONE_PRESSURE_PLATE.defaultBlockState(), 2);
        }

        /** A station template's block (x, y, z) in the world. */
        private BlockPos spot(BoundingBox b, int x, int y, int z) {
            BlockPos far = StructureTemplate.transform(new BlockPos(18, 0, 19), Mirror.NONE, rot, BlockPos.ZERO);
            BlockPos o = StructureTemplate.transform(new BlockPos(x, 0, z), Mirror.NONE, rot, BlockPos.ZERO);
            return new BlockPos(b.minX() + o.getX() - Math.min(0, far.getX()), b.minY() + y, b.minZ() + o.getZ() - Math.min(0, far.getZ()));
        }

        boolean inside(int a, int c) {
            int x = alongX ? a : c, z = alongX ? c : a;
            for (BoundingBox b : pylons) if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ()) return true;
            for (BoundingBox b : new BoundingBox[]{baseBox, summitBox}) if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ()) return true;
            return false;
        }
    }

    private static void set(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState st) {
        m.set(x, y, z);
        BlockState old = level.getBlockState(m);
        if (old.is(Blocks.CHAIN) && st.is(Blocks.CHAIN)) return;
        level.setBlock(m, st, 2);
    }

    /**
     * Once the terrain is known (Places.setEstimator): the cable car's two station pads. See townCable; if it finds no
     * line, beside Route 112 as planCable has it. Returns true if
     * pads were added (the caller rebuilds the lookup index).
     */
    public static boolean planPads(Places p) {
        if (CABLES.containsKey(p)) return false;
        Landmark g = p.landmarks.stream().filter(l -> l.name().equals(GROUDON)).findFirst().orElse(null);
        Road r = p.roads.stream().filter(x -> x.name.startsWith(ROUTE)).findFirst().orElse(null);
        Town t = p.towns.stream().filter(x -> x.name.equals(TOWN)).findFirst().orElse(null);
        if (g == null) return false;
        try {
            Cable c = t == null ? null : townCable(p, g, t);
            if (c == null && r != null) c = planCable(p, g, r);
            if (c == null) return false;
            CABLES.put(p, c);
            return true;
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Mt. Chimney cable car could not be planned: {}", e.toString());
            return false;
        }
    }

    /** How far past the town's level ground the base station's middle stands. */
    private static final int OFF_TOWN = 22;
    /** The line's length and the steepest it may rise (blocks per block), and the least it must climb. */
    private static final int MIN_LINE = 110, MAX_LINE = 360, MIN_RISE = 24;
    private static final double MAX_STEEP = 0.8;
    /** The summit station keeps this far out from the crater's shore, and at most this far. */
    private static final int SHORE_MIN = 34, SHORE_MAX = 150;

    /**
     * P-07: the base station low down at Lavaridge's edge, level with its streets, and the summit station high on the
     * mountain round the crater. Every spot round the town is tried with every straight line (north-south or east-west)
     * from it to the crater's surroundings, and the one that climbs the most wins, less for a base cut deep into a hill, a
     * summit far from the crater and a long line. Null if none will do (Route 112's side of the mountain, as it used to be).
     */
    private static Cable townCable(Places p, Landmark g, Town t) {
        String lake = GROUDON + " crater lake";
        double[] crater = p.lakeReach(lake, t.cx, t.cz);
        if (crater == null) return null;
        double cx = crater[0], cz = crater[1], rad = crater[2], best = -1e9;
        int town = p.townHeight(t);
        double[] at = null;
        for (int deg = 0; deg < 360; deg += 4) {
            double ca = Math.cos(Math.toRadians(deg)), sa = Math.sin(Math.toRadians(deg)), bx = 0, bz = 0;
            boolean out = false;
            for (int d = 0; d < 400 && !out; d += 2) {
                bx = t.cx + ca * d; bz = t.cz + sa * d;
                out = p.plateDistance(t, bx, bz) >= OFF_TOWN;
            }
            if (!out || blocked(p, g, bx, bz)) continue;
            double cut = Math.abs(ground(p, lake, bx, bz) - town);
            for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int len = MIN_LINE; len <= MAX_LINE; len += 8) {
                double sx = bx + dir[0] * len, sz = bz + dir[1] * len, fromShore = Math.hypot(sx - cx, sz - cz) - rad;
                if (fromShore < SHORE_MIN || fromShore > SHORE_MAX) continue;
                double rise = ground(p, lake, sx, sz) - town;
                if (rise < MIN_RISE || rise > len * MAX_STEEP) continue;
                double score = rise - 0.5 * cut - 0.3 * Math.max(0, fromShore - 70) - 0.05 * len;
                if (score <= best || blocked(p, g, sx, sz)) continue;
                boolean clear = true;   // never over the town, nor the crater
                for (int k = 8; k < len && clear; k += 8) {
                    double x = bx + dir[0] * k, z = bz + dir[1] * k;
                    clear = p.plateDistance(t, x, z) >= 10 && Math.hypot(x - cx, z - cz) > rad + 10;
                }
                if (!clear) continue;
                best = score;
                at = new double[]{bx, bz, sx, sz, dir[0]};
            }
        }
        if (at == null) { CobbleRegions.LOG.info("[Cobble Regions] cable car: no line from {} up to the crater", t.name); return null; }
        return build(p, lake, at[4] != 0, at[0], at[1], at[2], at[3], town, t.name);
    }

    /** The ground at a station: the middle height of nine points under its pad (the crater's bank included). */
    private static double ground(Places p, String lake, double x, double z) {
        double[] hs = new double[9];
        for (int i = 0; i < 9; i++) {
            double px = x + (i % 3 - 1) * 10, pz = z + (i / 3 - 1) * 10, b = p.lakeBankHeight(lake, px, pz);
            hs[i] = Double.isNaN(b) ? p.naturalGround(px, pz) : b;
        }
        java.util.Arrays.sort(hs);
        return hs[4];
    }

    /** Whether a station can't stand here: on or beside a route, in a town, by another landmark, or in the sea. */
    private static boolean blocked(Places p, Landmark g, double x, double z) {
        if (p.roadDistance(x, z, 64) < 24 || p.naturalGround(x, z) < 66) return true;
        for (Town t : p.towns) if (p.plateDistance(t, x, z) < OFF_TOWN - 1) return true;
        for (Landmark l : p.landmarks) if (l != g && Math.hypot(l.x() - x, l.z() - z) < 56) return true;
        return false;
    }

    private static Cable planCable(Places p, Landmark g, Road r) {
        String lake = GROUDON + " crater lake";
        double gx = g.x(), gz = g.z();
        // Route 112's point nearest the mountain (outside any town), and the base station beside it toward the mountain.
        double best = Double.MAX_VALUE, qx = 0, qz = 0;
        for (double s = 0; s <= r.length(); s += 4) {
            double[] q = r.at(s);
            boolean town = false;
            for (Town t : p.towns) if (p.distanceToTown(t, q[0], q[1]) < 48) { town = true; break; }
            if (town) continue;
            double d = Math.hypot(q[0] - gx, q[1] - gz);
            if (d < best) { best = d; qx = q[0]; qz = q[1]; }
        }
        if (best == Double.MAX_VALUE) return null;
        double ux = (gx - qx) / best, uz = (gz - qz) / best;
        double off = r.halfWidth() + 22;
        double bx = qx + ux * off, bz = qz + uz * off;
        double[] reachInfo = p.lakeReach(lake, bx, bz);
        // Just past the crater's bank, on the natural ground it slopes up to (the bank meets the natural ground at its outer
        // edge: a pad partway up it stood as a spire over the lowered slope).
        double reach = reachInfo == null ? 110 : reachInfo[3] + 4;
        // where the route runs closer, the summit comes in onto the bank, its pad at the bank's own height there
        if (reachInfo != null && best - off < reach + 60) reach = Math.max(reachInfo[2] * 1.3 + 16, best - off - 60);
        if (best - off < reach + 60) { CobbleRegions.LOG.warn("[Cobble Regions] Route 112 runs too close to the crater for a cable car ({} blocks from its centre, summit at {})", (int) (best - off), (int) reach); return null; }
        // the line's axis: the base's dominant direction to the summit; the summit on the circle of `reach` round the crater
        boolean alongX = Math.abs(ux) >= Math.abs(uz);
        double crossOff = alongX ? bz - gz : bx - gx;
        if (Math.abs(crossOff) > reach * 0.85) { alongX = !alongX; crossOff = alongX ? bz - gz : bx - gx; }
        if (Math.abs(crossOff) > reach * 0.95) { CobbleRegions.LOG.warn("[Cobble Regions] cable car: no straight line to the crater rim"); return null; }
        double along = Math.sqrt(reach * reach - crossOff * crossOff);
        double sx, sz;
        if (alongX) { sx = gx + Math.signum(bx - gx) * along; sz = bz; } else { sx = bx; sz = gz + Math.signum(bz - gz) * along; }
        return build(p, lake, alongX, bx, bz, sx, sz, null, r.name);
    }

    /** The stations, pylons and gondolas between a base at (bx, bz) and a summit at (sx, sz); the base at height baseY if given. */
    private static Cable build(Places p, String lake, boolean alongX, double bx, double bz, double sx, double sz, Integer baseY, String beside) {
        Cable c = new Cable();
        c.alongX = alongX;
        c.cross = (int) Math.floor(alongX ? bz : bx);
        int dirToSummit = (int) Math.signum(alongX ? sx - bx : sz - bz);   // +1: the summit is at larger x / z
        Direction toSummit = alongX ? (dirToSummit > 0 ? Direction.EAST : Direction.WEST) : (dirToSummit > 0 ? Direction.SOUTH : Direction.NORTH);
        c.rot = Rotation.NONE;
        for (Rotation ro : Rotation.values()) if (ro.rotate(Direction.WEST) == toSummit) { c.rot = ro; break; }
        // pads under the stations (centred on the footprint), then their heights
        double padR = 16, blend = 28;
        var basePad = p.addLandPad("Mt. Chimney Cable Car base", bx, bz, padR, blend);
        if (baseY != null) p.setLandPadHeight(basePad, baseY);
        var summitPad = p.addLandPad("Mt. Chimney Cable Car summit", sx, sz, padR, blend);
        double bankY = p.lakeBankHeight(lake, sx, sz);
        if (!Double.isNaN(bankY) && bankY < p.naturalGround(sx, sz) - 2) p.setLandPadHeight(summitPad, (int) Math.round(bankY) + 1);
        int yb = p.landPadHeight(basePad) - 1, ys = p.landPadHeight(summitPad) - 1;   // template y 0 = the pad's top
        c.baseBox = stationBox(BASE, c.rot, bx, bz, yb);
        c.summitBox = stationBox(SUMMIT, c.rot, sx, sz, ys);
        // the station bays: base x 0, summit x 18 (template), at the line centre (z 11), line 9 up
        int aBase = bayAlong(c, c.baseBox, 0), aSummit = bayAlong(c, c.summitBox, 18);
        List<int[]> sup = new ArrayList<>(); // {along, lineY}
        sup.add(new int[]{aSummit, ys + 9});
        sup.add(new int[]{aBase, yb + 9});
        // ground along the line (natural estimate, widest of the cabin's sweep); pylons where the line comes too close
        int step = aBase > aSummit ? 1 : -1;
        java.util.function.IntUnaryOperator groundAt = a -> {
            int m = Integer.MIN_VALUE;
            for (int w = -4; w <= 4; w += 2) m = Math.max(m, c.alongX ? p.naturalGround(a, c.cross + w) : p.naturalGround(c.cross + w, a));
            return m;
        };
        int n = Math.abs(aBase - aSummit);
        int[] ground = new int[n + 1];
        for (int k = 0; k <= n; k++) ground[k] = groundAt.applyAsInt(aSummit + step * k);
        for (int k = 0; k <= 18 && k <= n; k++) ground[k] = Math.min(ground[k], ys);            // over the pads
        for (int k = 0; k <= 18 && k <= n; k++) ground[n - k] = Math.min(ground[n - k], yb);
        for (int iter = 0; iter < 16; iter++) {
            c.supA = sup.stream().mapToInt(v -> v[0]).toArray(); c.supY = sup.stream().mapToInt(v -> v[1]).toArray();
            int worstK = -1, worstV = 0;
            for (int k = 20; k <= n - 20; k++) {
                int v = ground[k] + CLEAR - c.lineY(aSummit + step * k);
                if (v > worstV) { worstV = v; worstK = k; }
            }
            int longK = -1;
            for (int i = 0; i + 1 < sup.size(); i++) if (Math.abs(sup.get(i + 1)[0] - sup.get(i)[0]) > MAX_SPAN) { longK = (Math.abs(sup.get(i)[0] - aSummit) + Math.abs(sup.get(i + 1)[0] - aSummit)) / 2; break; }
            int k = worstK >= 0 ? worstK : longK;
            if (k < 0) break;
            int a = aSummit + step * k;
            int gmax = Integer.MIN_VALUE;
            for (int d = -3; d <= 3; d++) gmax = Math.max(gmax, ground[Math.max(0, Math.min(n, k + d))]);
            int y = Math.max(gmax + PYLON_LINE, worstK >= 0 ? Integer.MIN_VALUE : c.lineY(a));
            int at = 0;
            while (at < sup.size() && Math.abs(sup.get(at)[0] - aSummit) < k) at++;
            sup.add(at, new int[]{a, y});
        }
        c.supA = sup.stream().mapToInt(v -> v[0]).toArray(); c.supY = sup.stream().mapToInt(v -> v[1]).toArray();
        for (int i = 1; i + 1 < sup.size(); i++) {
            int a = sup.get(i)[0], y = sup.get(i)[1] - PYLON_LINE;
            c.pylons.add(alongX ? boxAt(PYLON, Rotation.NONE, a - 3, y, c.cross - 3) : boxAt(PYLON, Rotation.CLOCKWISE_90, c.cross - 3, y, a - 3));
        }
        // two gondolas on the longest span: one on each line, a third and two thirds of the way
        int li = 0;
        for (int i = 0; i + 1 < sup.size(); i++) if (Math.abs(sup.get(i + 1)[0] - sup.get(i)[0]) > Math.abs(sup.get(li + 1)[0] - sup.get(li)[0])) li = i;
        int a0 = sup.get(li)[0], a1 = sup.get(li + 1)[0];
        for (int[] q : new int[][]{{1, -2}, {2, 2}}) {
            int a = a0 + (a1 - a0) * q[0] / 3, y = c.lineY(a) - 7, cr = c.cross + q[1];
            c.gondolas.add(alongX ? boxAt(GONDOLA, Rotation.CLOCKWISE_90, a - 1, y, cr - 1) : boxAt(GONDOLA, Rotation.NONE, cr - 1, y, a - 1));
        }
        CobbleRegions.LOG.info("[Cobble Regions] Mt. Chimney cable car: base station at {} {} {} (beside {}), summit station at {} {} {}, line along {} at {} {}, {} pylon(s) {}",
                (int) bx, yb, (int) bz, beside, (int) sx, ys, (int) sz, alongX ? "x" : "z", alongX ? "z" : "x", c.cross, c.pylons.size(),
                c.pylons.stream().map(b -> (b.minX() + 3) + " " + b.minY() + " " + (b.minZ() + 3)).toList());
        return c;
    }

    /** A station box (19 x 20, turned) with its line centre (template x 9, z 11) at (x, z) and its bottom at y. */
    private static BoundingBox stationBox(ResourceLocation id, Rotation rot, double x, double z, int y) {
        BlockPos o = StructureTemplate.transform(new BlockPos(9, 0, ZC), Mirror.NONE, rot, BlockPos.ZERO);
        BoundingBox b0 = boxAt(id, rot, 0, 0, 0);
        // the template turned about its own min corner: its (9, 11) lands at min + offset
        int minX0 = Math.min(0, Math.min(StructureTemplate.transform(new BlockPos(18, 0, 19), Mirror.NONE, rot, BlockPos.ZERO).getX(), 0));
        int minZ0 = Math.min(0, Math.min(StructureTemplate.transform(new BlockPos(18, 0, 19), Mirror.NONE, rot, BlockPos.ZERO).getZ(), 0));
        int ox = o.getX() - minX0, oz = o.getZ() - minZ0;
        int mx = (int) Math.floor(x) - ox, mz = (int) Math.floor(z) - oz;
        return new BoundingBox(mx, y, mz, mx + b0.getXSpan() - 1, y + b0.getYSpan() - 1, mz + b0.getZSpan() - 1);
    }

    /** Along-axis coordinate just outside a station's bay wall (template x = wallX). */
    private static int bayAlong(Cable c, BoundingBox b, int wallX) {
        BlockPos o = StructureTemplate.transform(new BlockPos(wallX, 0, ZC), Mirror.NONE, c.rot, BlockPos.ZERO);
        int minX0 = Math.min(0, StructureTemplate.transform(new BlockPos(18, 0, 19), Mirror.NONE, c.rot, BlockPos.ZERO).getX());
        int minZ0 = Math.min(0, StructureTemplate.transform(new BlockPos(18, 0, 19), Mirror.NONE, c.rot, BlockPos.ZERO).getZ());
        return c.alongX ? b.minX() + o.getX() - minX0 : b.minZ() + o.getZ() - minZ0;
    }
}
