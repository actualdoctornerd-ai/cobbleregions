package dev.cobbleregions.gen;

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

/**
 * CobbleRegions-built set pieces placed chunk by chunk (docs/poi-audit-2026-11.md, M5; templates from prototypes/setpieces,
 * packaged under data/cobbleregions/structure/setpieces/). The Mossdeep rocket and the Lavaridge hot spring are ordinary
 * landmarks on levelled pads (cobbleregions:rocket_gantry, cobbleregions:hot_spring); the pieces here need more than one template:
 * <ul>
 * <li>the Mt. Chimney cable car: base station beside Route 112, summit station on the crater rim (both on pads added once
 * the terrain is known, {@link #planPads}), lattice pylons where the line would come within {@link #CLEAR} blocks of
 * the ground, two chain cables between the station bays and the pylon tops, and two gondolas;</li>
 * <li>Sunyshore's solar walkway: straight modules beside the route into town, a stair down at each end, every pillar
 * and stair carried down to the ground;</li>
 * <li>Olivine's Glitter Lighthouse in place of the harbour's generic lighthouse (gen/PortDecorator).</li>
 * </ul>
 * Every plan is worked out from the places and the natural-terrain estimate only, so each chunk agrees.
 */
public final class SetPieces {

    private SetPieces() {}

    static ResourceLocation id(String n) { return ResourceLocation.fromNamespaceAndPath("cobbleregions", "setpieces/" + n); }
    static final ResourceLocation BASE = id("chimney_cable_base"), SUMMIT = id("chimney_cable_summit"), PYLON = id("chimney_cable_pylon"),
            GONDOLA = id("chimney_cable_gondola"), WALK = id("sunyshore_walk_straight"), STAIRS = id("sunyshore_walk_stairs"),
            GLITTER = id("olivine_glitter_lighthouse");

    /** Something to measure in the grounding audit (command/StructureCheck). */
    public record CheckSite(String label, int x, int z, String kind, BoundingBox box) {}

    // ------------------------------------------------------------------------------------ shared

    private static StructureTemplate template(WorldGenLevel level, ResourceLocation id) {
        return level.getServer().getStructureManager().get(id).orElse(null);
    }

    /** Template size (x, y, z) without a level (for planning): read once from the jar. */
    private static final Map<ResourceLocation, int[]> SIZES = new ConcurrentHashMap<>();
    static final Map<ResourceLocation, int[]> KNOWN = Map.of(BASE, new int[]{19, 14, 20}, SUMMIT, new int[]{19, 14, 20}, PYLON, new int[]{7, 26, 7},
            GONDOLA, new int[]{3, 8, 3}, WALK, new int[]{12, 10, 7}, STAIRS, new int[]{9, 7, 7}, GLITTER, new int[]{23, 58, 23});

    /** World box of a template turned by rot whose min corner is (x, y, z). */
    static BoundingBox boxAt(ResourceLocation id, Rotation rot, int x, int y, int z) {
        int[] s = KNOWN.get(id);
        boolean swap = rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90;
        int sx = swap ? s[2] : s[0], sz = swap ? s[0] : s[2];
        return new BoundingBox(x, y, z, x + sx - 1, y + s[1] - 1, z + sz - 1);
    }

    /** Places a template turned by rot so its box's min corner is at box.min, clipped to the chunk. */
    static void place(WorldGenLevel level, ResourceLocation id, Rotation rot, BoundingBox box, BoundingBox chunkBox) {
        if (!box.intersects(chunkBox)) return;
        StructureTemplate t = template(level, id);
        if (t == null) { CobbleRegions.LOG.warn("[Cobble Regions] set piece template {} is missing", id); return; }
        StructurePlaceSettings st = new StructurePlaceSettings().setRotation(rot).setMirror(Mirror.NONE).setBoundingBox(chunkBox);
        BoundingBox b0 = t.getBoundingBox(st, BlockPos.ZERO);
        BlockPos origin = new BlockPos(box.minX() - b0.minX(), box.minY() - b0.minY(), box.minZ() - b0.minZ());
        t.placeInWorld(level, origin, origin, st, RandomSource.create(origin.asLong()), 2);
    }

    static boolean solid(BlockState st) { return st.blocksMotion() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS); }

    /** Fills from y down (air, water, plants, foliage) until solid ground, at most depth blocks. */
    static void fillDown(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState with, int depth) {
        for (int yy = y; yy > y - depth; yy--) {
            m.set(x, yy, z);
            if (solid(level.getBlockState(m))) return;
            level.setBlock(m, with, 2);
        }
    }

    /** Clears trees and plants (not terrain) from y0 to y1 in a column. */
    static void clearPlants(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS) || (st.canBeReplaced() && st.getFluidState().isEmpty() && !st.isAir()))
                level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Called at the end of each chunk's features (after the roads). */
    public static void decorate(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        BoundingBox chunkBox = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(),
                cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        for (Places p : s.places) {
            Cable c = CABLES.get(p);
            if (c != null) try { c.build(level, chunkBox); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] cable car failed in chunk {}: {}", cp, e.toString()); }
            Walk w = walk(p);
            if (w != null) try { w.build(level, chunkBox); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] walkway failed in chunk {}: {}", cp, e.toString()); }
        }
    }

    public static List<CheckSite> checkSites(CobbleRegionsState s) {
        List<CheckSite> out = new ArrayList<>();
        for (Places p : s.places) {
            Cable c = CABLES.get(p);
            if (c != null) {
                out.add(site("Mt. Chimney cable car base station", "set piece", c.baseBox));
                out.add(site("Mt. Chimney cable car summit station", "set piece", c.summitBox));
                for (int i = 0; i < c.pylons.size(); i++) out.add(site("Mt. Chimney cable car pylon " + (i + 1), "set piece", c.pylons.get(i)));
            }
            Walk w = walk(p);
            if (w != null) for (int i = 0; i < w.modules.size(); i++) out.add(site("Sunyshore solar walkway module " + (i + 1), "set piece", w.modules.get(i).box()));
            if (w != null) for (int i = 0; i < w.houses.size(); i++) out.add(site("Sunyshore solar house " + (i + 1), "set piece", w.houses.get(i).box(w.lvl)));
            if (w != null) for (Terrace t : w.terraces) {   // judged from its base on the street: the body is solid down to the ground
                BoundingBox b = t.box();
                out.add(site("Sunyshore market terrace", "set piece", new BoundingBox(b.minX(), b.minY() - 4, b.minZ(), b.maxX(), b.maxY() + 4, b.maxZ())));
            }
            // the Glitter Lighthouse is measured with Olivine's pier (PortDecorator.ground)
        }
        return out;
    }

    private static CheckSite site(String label, String kind, BoundingBox b) {
        return new CheckSite(label, (b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2, kind, b);
    }

    public static List<Grounding.Result> ground(ServerLevel level, CheckSite sp) {
        BoundingBox b = sp.box();
        for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) level.getChunk(x, z);
        return List.of(Grounding.measure(level, sp.label(), sp.kind(), b, null));
    }

    // ------------------------------------------------------------------------------------ Mt. Chimney cable car

    static final String GROUDON = "Mt. Chimney (Groudon)", ROUTE = "Route 112";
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
     * Once the terrain is known (Places.setEstimator): the cable car's two station pads. The base station stands beside
     * Route 112 where it passes closest to Mt. Chimney; the summit station on the same line (north-south or east-west, so
     * the chains run straight) just past where the crater lake's banks end, on the natural mountain top. Returns true if
     * pads were added (the caller rebuilds the lookup index).
     */
    public static boolean planPads(Places p) {
        if (CABLES.containsKey(p)) return false;
        Landmark g = p.landmarks.stream().filter(l -> l.name().equals(GROUDON)).findFirst().orElse(null);
        Road r = p.roads.stream().filter(x -> x.name.startsWith(ROUTE)).findFirst().orElse(null);
        if (g == null || r == null) return false;
        try {
            Cable c = planCable(p, g, r);
            if (c == null) return false;
            CABLES.put(p, c);
            return true;
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Mt. Chimney cable car could not be planned: {}", e.toString());
            return false;
        }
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
        Cable c = new Cable();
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
        c.alongX = alongX;
        c.cross = (int) Math.floor(alongX ? bz : bx);
        int dirToSummit = (int) Math.signum(alongX ? sx - bx : sz - bz);   // +1: the summit is at larger x / z
        Direction toSummit = alongX ? (dirToSummit > 0 ? Direction.EAST : Direction.WEST) : (dirToSummit > 0 ? Direction.SOUTH : Direction.NORTH);
        c.rot = Rotation.NONE;
        for (Rotation ro : Rotation.values()) if (ro.rotate(Direction.WEST) == toSummit) { c.rot = ro; break; }
        // pads under the stations (centred on the footprint), then their heights
        double padR = 16, blend = 28;
        var basePad = p.addLandPad("Mt. Chimney Cable Car base", bx, bz, padR, blend);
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
                (int) bx, yb, (int) bz, r.name, (int) sx, ys, (int) sz, alongX ? "x" : "z", alongX ? "z" : "x", c.cross, c.pylons.size(),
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
                        if (solid(st)) break;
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

    // ------------------------------------------------------------------------------------ Olivine Glitter Lighthouse

    /** Port -> {minX, y, minZ, rotation ordinal, causeway length} of the Glitter Lighthouse standing in for its generic lighthouse. */
    static final Map<Port, int[]> GLITTERS = new ConcurrentHashMap<>();

    /** True for the ports whose lighthouse is the Glitter Lighthouse (Olivine). */
    public static boolean glitter(Port port) { return "Olivine".equals(port.town); }

    static final int GLITTER_OUT = 12;      // plinth centre: blocks seaward of the first water at the shore spot
    static final int CAUSEWAY_HALF = 2;     // causeway: 5 wide
    static final int CAUSEWAY_MAX = 40;

    /**
     * Plans the Glitter Lighthouse from PortDecorator's shore spot (light = {x, z, base y, toward-town dx, dz}): out in the
     * harbour mouth on its own stone-brick breakwater, the 23 x 23 plinth wholly over the water with its floor one block
     * above the sea, door toward the town, and a stone causeway at the plinth's level back to the shore, where the bank is
     * cut down to it in steps. It used to be pulled inland onto the shore, which left it with sea on one side and the
     * rising bank 5 blocks up its landward wall.
     */
    public static synchronized int[] planGlitter(WorldGenLevel level, Port port, int[] light) {
        int[] g = GLITTERS.get(port);
        if (g != null) return g;
        ServerLevel sl = level.getLevel();
        var gen = sl.getChunkSource().getGenerator();
        var rs = sl.getChunkSource().randomState();
        int ix = light[3], iz = light[4];
        int cx = light[0] - ix * GLITTER_OUT, cz = light[1] - iz * GLITTER_OUT;
        int y = gen.getSeaLevel() + 1;
        // the causeway: from the plinth's landward edge to the first ground at its level
        int len = CAUSEWAY_MAX;
        for (int t = 1; t <= CAUSEWAY_MAX; t++) {
            int x = cx + ix * (11 + t), z = cz + iz * (11 + t);
            if (gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1 >= y) { len = t; break; }
        }
        Direction toTown = Direction.getNearest(ix, 0, iz);
        Rotation rot = Rotation.NONE;
        for (Rotation r : Rotation.values()) if (r.rotate(Direction.NORTH) == toTown) { rot = r; break; }
        g = new int[]{cx - 11, y, cz - 11, rot.ordinal(), len, ix, iz};
        GLITTERS.put(port, g);
        CobbleRegions.LOG.info("[Cobble Regions] {}: Glitter Lighthouse at {} {} {} on a breakwater, door {}, causeway {} blocks", port.name, cx, y, cz, toTown.getName(), len);
        return g;
    }

    /**
     * Builds the Glitter Lighthouse's part in this chunk: a stone-brick foundation down to the seabed under the plinth, the
     * template, any bank within 6 blocks of the plinth cut down to a 1-in-1 slope from its floor (nothing rises against its
     * walls), and the causeway.
     */
    public static void buildGlitter(WorldGenLevel level, Port port, int[] light, ChunkPos cp) {
        int[] g = planGlitter(level, port, light);
        Rotation rot = Rotation.values()[g[3]];
        BoundingBox b = boxAt(GLITTER, rot, g[0], g[1], g[2]);
        BoundingBox cb = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        if (!b.inflatedBy(CAUSEWAY_MAX + 16).intersects(cb)) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int floor = b.minY();
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = Math.max(b.minX(), cb.minX()); x <= Math.min(b.maxX(), cb.maxX()); x++)
            for (int z = Math.max(b.minZ(), cb.minZ()); z <= Math.min(b.maxZ(), cb.maxZ()); z++) {
                clearPlants(level, m, x, z, b.minY(), b.maxY());
                fillDown(level, m, x, floor - 1, z, brick, 48);
            }
        // the bank round the plinth: never above floor + (distance - 1)
        for (int x = Math.max(b.minX() - 6, cb.minX()); x <= Math.min(b.maxX() + 6, cb.maxX()); x++)
            for (int z = Math.max(b.minZ() - 6, cb.minZ()); z <= Math.min(b.maxZ() + 6, cb.maxZ()); z++) {
                int d = Math.max(Math.max(b.minX() - x, x - b.maxX()), Math.max(b.minZ() - z, z - b.maxZ()));
                if (d <= 0) continue;
                cutTo(level, m, x, z, floor + d - 1);
            }
        // the causeway, centred on the plinth's door axis
        int ix = g[5], iz = g[6], cx = g[0] + 11, cz = g[2] + 11, len = g[4];
        for (int t = 1; t <= len + 12; t++) for (int l = -CAUSEWAY_HALF - 1; l <= CAUSEWAY_HALF + 1; l++) {
            int x = cx + ix * (11 + t) - iz * l, z = cz + iz * (11 + t) + ix * l;
            if (x < cb.minX() || x > cb.maxX() || z < cb.minZ() || z > cb.maxZ()) continue;
            boolean edge = Math.abs(l) > CAUSEWAY_HALF;
            if (t < len) {   // over the water: a stone-brick causeway, walls along its sides
                if (edge) continue;
                clearPlants(level, m, x, z, floor, floor + 6);
                for (int y = floor + 1; y <= floor + 4; y++) { m.set(x, y, z); if (solid(level.getBlockState(m))) level.setBlock(m, air, 2); }
                m.set(x, floor, z);
                level.setBlock(m, brick, 2);
                if (Math.abs(l) == CAUSEWAY_HALF && t % 6 == 3) { m.set(x, floor + 1, z); level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2); }
                fillDown(level, m, x, floor - 1, z, brick, 48);
            } else {         // on land: the bank cut down in steps to the causeway
                int allowed = floor + (t - len) + (edge ? 1 : 0);
                cutTo(level, m, x, z, allowed);
            }
        }
        place(level, GLITTER, rot, b, cb);
    }

    /** Lowers the ground in a column so its top solid block is at most `top` (dirt left on top becomes grass). */
    private static void cutTo(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int top) {
        boolean cut = false;
        for (int y = top + 24; y > top; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || !st.getFluidState().isEmpty() && !st.blocksMotion()) continue;
            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
            cut = true;
        }
        if (!cut) return;
        m.set(x, top, z);
        BlockState st = level.getBlockState(m);
        if (st.is(Blocks.DIRT) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.STONE)) level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
    }
}
