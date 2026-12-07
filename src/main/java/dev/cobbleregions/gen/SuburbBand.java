package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Pad;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.CobbleRegions;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * The band around a big city (30-80 blocks by city size, from the city metadata), in the order the suburb mockups
 * (prototypes/skyscrapers/build_suburb.py) use, built from the kit pieces so no city needs its own mockup:
 * <ol>
 *   <li>a 5-wide perimeter lane (sidewalk, 3 road, sidewalk) with lamps, at street level;</li>
 *   <li>a row of townhouses and houses facing the lane, shops and cafes beside the route roads;</li>
 *   <li>the outer part: fenced fields (wheat, carrots, potatoes, beetroot) with irrigation rows and hedgerows, barns,
 *       sheds and the odd farmhouse, thinning out towards the edge so the band feathers into the wild;</li>
 *   <li>a gatehouse beside the road at each exit where the games have one.</li>
 * </ol>
 * Everything is planned once per city from the world seed's terrain (deterministic), then built clipped to each chunk
 * at the end of its features stage. Lots that would sit on a road, on water, in another town or on steep ground are left
 * out, which is also what makes the outer edge ragged.
 */
public final class SuburbBand {

    private SuburbBand() {}

    /**
     * The suburb band's homes, shops, farms and fields (parts 2 and 3). Off for now (user, 2026-11-29: too risky beside
     * cities that already look right); the perimeter lane and the gatehouses stay. Turn back on with -Dcobbleregions.suburbs=true
     * (or flip the default here).
     */
    public static final boolean SUBURBS = Boolean.parseBoolean(System.getProperty("cobbleregions.suburbs", "false"));
    /** How far round the build the city reaches with the suburbs off: the lane, the gatehouses and their lots. */
    public static final int BAND_WITHOUT_SUBURBS = 40;

    /** A kit piece: template, turn, origin (template 0,0,0 in the world) and world box {minX, minZ, maxX, maxZ}; floor y. */
    record Lot(String kit, Rotation rot, BlockPos origin, int[] box, int floor) {}
    /** A field: world box, crop (0 wheat 1 carrots 2 potatoes 3 beetroot 4 berries, PASTURE), rows along x?, hedge side (0-3, or -1), gate side, level (top ground y). */
    record Field(int[] box, int crop, boolean rowsAlongX, int hedge, int gate, int level) {}
    /** Field kinds besides the crops: fenced pasture (grass, a few hay bales). */
    static final int PASTURE = -1;

    static final class BandPlan {
        final List<Lot> lots = new ArrayList<>();
        final List<Field> fields = new ArrayList<>();
        int gates;
    }

    private static final String[] CROPS = {"wheat", "carrots", "potatoes", "beetroots", "sweet_berry_bush"};
    private static final int LANE = 5;

    static long hash(long a, long b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return h;
    }

    private static double rnd(long seed, long k) { return (hash(seed, k) >>> 11) * 0x1.0p-53; }

    /** Smooth 1-D value noise in 0..1. */
    static double noise1(long seed, double x) {
        long i = (long) Math.floor(x);
        double f = x - i;
        f = f * f * (3 - 2 * f);
        return rnd(seed, i) * (1 - f) + rnd(seed, i + 1) * f;
    }

    static BandPlan plan(Cities.Plan p, WorldGenLevel level) {
        Object o = p.bandPlan;
        if (o instanceof BandPlan b) return b;
        synchronized (p) {
            if (p.bandPlan instanceof BandPlan b) return b;
            BandPlan b;
            try {
                b = makePlan(p, level);
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] {}: could not plan the suburb band", p.town.name, e);
                b = new BandPlan();
            }
            p.bandPlan = b;
            return b;
        }
    }

    /** Chebyshev distance outside the city's box (0 inside). */
    static int ring(Cities.Plan p, int x, int z) {
        int dx = Math.max(0, Math.max(p.minX - x, x - p.maxX)), dz = Math.max(0, Math.max(p.minZ - z, z - p.maxZ));
        return Math.max(dx, dz);
    }

    /** Gatehouse kit: 15 x 13 (front on a 15-wide side), so 13 deep from the road whichever way it faces. */
    static final int GATE_DEPTH = 13, GATE_RADIUS = 11;

    /**
     * Where a gated exit's gatehouse goes, planned with the city (before any ground is shaped): beside its route, LANE + 14
     * out from the city edge, on a pad levelled at the road's shaped surface there (Places.addGatePad). Null: no gate here.
     */
    static Pad planGate(Cities.Plan p, Cities.Exit e) {
        if (!e.entry.gate() || e.road == null) return null; // a gatehouse only where a route really leaves the city
        Road r = e.road;
        boolean fromStart = r.startTown() == p.town && (r.endTown() != p.town
                || Math.hypot(r.at(0)[0] - e.mouthX, r.at(0)[1] - e.mouthZ) < Math.hypot(r.at(r.length())[0] - e.mouthX, r.at(r.length())[1] - e.mouthZ));
        double sAt = fromStart ? 0 : r.length();
        for (double d = 0; d < Math.min(200, r.length()); d += 2) {
            double ss = fromStart ? d : r.length() - d;
            double[] qq = r.at(ss);
            if (ring(p, (int) qq[0], (int) qq[1]) >= LANE + 14) { sAt = ss; break; }
        }
        // the right-hand side going out or the left, by route (the same in every world)
        int side = (e.entry.route().hashCode() & 1) == 0 ? 1 : -1;
        double off = r.halfWidthAt(sAt) + 2 + GATE_DEPTH / 2.0;
        return p.places.addGatePad(r, sAt, side, off, GATE_RADIUS);
    }

    private static BandPlan makePlan(Cities.Plan p, WorldGenLevel level) {
        BandPlan bp = new BandPlan();
        java.util.Arrays.fill(REJECT.get(), 0);
        ServerLevel sl = level.getLevel();
        var gen = sl.getChunkSource().getGenerator();
        var rs = sl.getChunkSource().randomState();
        var mgr = level.getServer().getStructureManager();
        CobbleRegionsState s = CobbleRegionsState.get();
        int S = p.streetY();
        long seed = sl.getSeed() ^ p.town.name.hashCode() * 0x632BE59BD9B4E019L;
        java.util.function.BiFunction<Integer, Integer, int[]> height = (x, z) -> new int[]{
                gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs), gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs)};
        List<int[]> taken = new ArrayList<>(p.bandReserved); // boxes already used (a gym or Mart beside the city, gatehouses first)

        // 1. Gatehouses beside the road at the exits where the games have a gate, on the lots planned with the city.
        for (Cities.Exit e : p.exits) {
            Pad gp = p.gatePads.get(e);
            if (gp == null) continue;
            StructureTemplate t = mgr.get(kit("gatehouse")).orElse(null);
            if (t == null) break;
            // its floor (template y 1) on the lot, which is shaped at the road's own surface beside it
            int floor = Places.surfaceY(p.places.padLevel(gp)) + 1;
            double[] q = gp.road.at(gp.s);
            double nx = -q[3], nz = q[2];
            Direction toward = Direction.getNearest(-nx * gp.side, 0, -nz * gp.side); // from the gatehouse to the road
            Rotation rot = Rotation.NONE;
            for (Rotation rr : Rotation.values()) if (rr.rotate(Direction.NORTH) == toward) { rot = rr; break; }
            int cx = (int) Math.floor(gp.x), cz = (int) Math.floor(gp.z);
            Lot lot = lotAt(t, "gatehouse", rot, cx, cz, floor);
            bp.lots.add(lot);
            taken.add(grow(lot.box(), 2));
            bp.gates++;
            CobbleRegions.LOG.info("[Cobble Regions] {}: gatehouse on {} at {} {} {} facing {}", p.town.name, e.entry.route(), cx, floor, cz, toward.getName());
        }

        int B = p.band;
        int rowStart = LANE + 2;
        if (!SUBURBS) { // the lane and the gatehouses only
            CobbleRegions.LOG.info("[Cobble Regions] {}: suburbs off; {} gatehouse(s) beside the lane", p.town.name, bp.gates);
            return bp;
        }
        // 2. Homes facing the lane, side by side; shops and cafes where a route road passes.
        for (Direction side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            Rotation rot = facingCity(side);
            boolean ns = side.getAxis() == Direction.Axis.Z;
            int u0 = ns ? p.minX - Math.min(30, B / 2) : p.minZ, u1 = ns ? p.maxX + Math.min(30, B / 2) : p.maxZ; // N/S rows run on into the corners
            int u = u0 + 2;
            int k = 0;
            while (u < u1 - 8) {
                k++;
                double rr = rnd(seed, side.ordinal() * 1000L + k);
                // what fronts the lane here: near a road a shop or cafe, otherwise townhouses or a house
                int[] probe = strip(p, side, u, u + 14, rowStart, rowStart + 20);
                boolean nearRoad = s.touchesRoad(probe[0] - 12, probe[1] - 12, probe[2] + 12, probe[3] + 12);
                String kit = nearRoad ? (rr < 0.5 ? "shopflat" : "cafe") : rr < 0.62 ? "townhouses" : rr < 0.92 ? "house" : null;
                if (kit == null) { u += 6 + (int) (rr * 10); continue; } // a garden gap
                StructureTemplate t = mgr.get(kit(kit)).orElse(null);
                if (t == null) { u += 16; continue; }
                var size = t.getSize(rot);
                int along = ns ? size.getX() : size.getZ(), depth = ns ? size.getZ() : size.getX();
                if (u + along > u1) break;
                int[] box = strip(p, side, u, u + along - 1, rowStart, rowStart + depth - 1);
                if (ok(p, s, level, box, taken, height, Integer.MIN_VALUE, 6)) { // each lot on its own levelled pad
                    Lot lot = lotIn(t, kit, rot, box, Math.abs(medianGround(box, height) - S) <= 2 ? S : medianGround(box, height) - 1);
                    bp.lots.add(lot);
                    taken.add(grow(box, 1));
                    u += along + 2 + (int) (rnd(seed, k * 7L + 3) * 3);
                } else {
                    u += 6;
                }
            }
        }

        // 3. Farms, barns, sheds and farmhouses in the outer band, thinning out towards the edge.
        int f0 = rowStart + 30;
        if (B - f0 < 12) f0 = Math.max(rowStart + 2, B - 30); // narrow band: the farm part follows the homes directly
        int n = 0;
        for (Direction side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            boolean ns = side.getAxis() == Direction.Axis.Z;
            int u0 = ns ? p.minX - B : p.minZ, u1 = ns ? p.maxX + B : p.maxZ;
            int v = f0;
            int row = 0;
            while (v < B - 8) {
                int depth = 12 + (int) (rnd(seed, side.ordinal() * 77L + row * 13L) * 9);
                if (v + depth > B) depth = B - v;
                if (depth < 9) break;
                int u = u0 + (int) (rnd(seed, row * 31L + side.ordinal()) * 8);
                while (u < u1 - 10) {
                    n++;
                    int w = 14 + (int) (rnd(seed, n * 3L) * 15);
                    if (u + w > u1) w = u1 - u;
                    if (w < 10) break;
                    // Organic outer edge: the band's reach wanders along each side (smooth noise, 55-100% of the band),
                    // reaches its full width where a route leaves the city, and lots thin out towards that edge.
                    int[] probe = strip(p, side, u, u + w - 1, v, v + depth - 1);
                    double reach = s.touchesRoad(probe[0] - 30, probe[1] - 30, probe[2] + 30, probe[3] + 30) ? B
                            : B * (0.55 + 0.45 * noise1(seed + side.ordinal() * 7919L, (u + w / 2.0) / 70.0));
                    if (v + depth > reach) { u += w + 3; continue; }
                    double out = (v + depth / 2.0 - f0) / Math.max(1.0, reach - f0);
                    double keep = 1 - 0.85 * Math.pow(Math.max(0, Math.min(1, out)), 1.3);
                    int jv = (int) (rnd(seed, n * 17L + 9) * 5) - 2, ju = (int) (rnd(seed, n * 19L + 4) * 5) - 2; // off the grid a little
                    int[] box = strip(p, side, u + ju, u + ju + w - 1, Math.max(f0, v + jv), Math.max(f0, v + jv) + depth - 1);
                    double r = rnd(seed, n * 5L + 1);
                    if (rnd(seed, n * 11L + 7) < keep && ok(p, s, level, box, taken, height, Integer.MIN_VALUE, 8)) {
                        String kit = r < 0.10 ? "barn" : r < 0.18 ? "shed" : r < 0.28 && out < 0.7 ? "house" : null;
                        if (kit != null) {
                            StructureTemplate t = mgr.get(kit(kit)).orElse(null);
                            Rotation rot = facingCity(side);
                            if (t != null) {
                                var size = t.getSize(rot);
                                int sxw = size.getX(), szd = size.getZ();
                                int cx = (box[0] + box[2]) / 2, cz = (box[1] + box[3]) / 2;
                                int[] kb = {cx - sxw / 2, cz - szd / 2, cx - sxw / 2 + sxw - 1, cz - szd / 2 + szd - 1};
                                int floor = medianGround(kb, height);
                                if (floor != Integer.MIN_VALUE && ok(p, s, level, kb, taken, height, Integer.MIN_VALUE, 4)) {
                                    Lot lot = lotIn(t, kit, rot, kb, floor);
                                    bp.lots.add(lot);
                                    taken.add(grow(kb, 2));
                                }
                            }
                            // a barn or shed comes with a small field beside it
                            if (!"house".equals(kit) && w >= 22) {
                                int[] fb = ns ? new int[]{box[0], box[1], box[0] + w / 2 - 3, box[3]} : new int[]{box[0], box[1], box[2], box[1] + w / 2 - 3};
                                if (ok(p, s, level, fb, taken, height, Integer.MIN_VALUE, 8)) addField(bp, fb, seed, n, side, taken, medianGround(fb, height) - 1);
                            }
                        } else {
                            addField(bp, box, seed, n, side, taken, medianGround(box, height) - 1);
                        }
                    }
                    u += w + 2 + (int) (rnd(seed, n * 17L) * 3);
                }
                v += depth + 2;
                row++;
            }
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: suburb band of {} blocks: {} buildings ({} gatehouses), {} fields; lots refused (taken, road, city, sea, water, town, verge, flooded, slope, level) {}",
                p.town.name, B, bp.lots.size(), bp.gates, bp.fields.size(), java.util.Arrays.toString(REJECT.get()));
        java.util.Arrays.fill(REJECT.get(), 0);
        for (Field f : bp.fields) CobbleRegions.LOG.info("[Cobble Regions] {}: field {} at {} {} .. {} {}, level {}", p.town.name,
                f.crop() == PASTURE ? "pasture" : CROPS[f.crop()], f.box()[0], f.box()[1], f.box()[2], f.box()[3], f.level());
        return bp;
    }

    private static void addField(BandPlan bp, int[] box, long seed, int n, Direction side, List<int[]> taken, int levelY) {
        double c = rnd(seed, n * 19L + 5);
        int crop = c < 0.36 ? 0 : c < 0.58 ? 1 : c < 0.8 ? 2 : c < 0.95 ? 3 : 4;
        if (rnd(seed, n * 37L + 3) < 0.6) crop = PASTURE; // fewer crop plots: most fields are fenced grass
        boolean alongX = rnd(seed, n * 23L) < 0.5;
        int hedge = rnd(seed, n * 29L) < 0.6 ? (int) (rnd(seed, n * 31L) * 4) : -1;
        int gate = side.getOpposite() == Direction.NORTH ? 0 : side.getOpposite() == Direction.EAST ? 1 : side.getOpposite() == Direction.SOUTH ? 2 : 3;
        bp.fields.add(new Field(box, crop, alongX, hedge, gate, levelY));
        taken.add(grow(box, 1));
    }

    /** The turn that makes a kit's front (north, unturned) face the city from this side. */
    private static Rotation facingCity(Direction side) {
        return switch (side) {
            case NORTH -> Rotation.CLOCKWISE_180;   // north of the city: front faces south
            case EAST -> Rotation.COUNTERCLOCKWISE_90; // front faces west
            case WEST -> Rotation.CLOCKWISE_90;     // front faces east
            default -> Rotation.NONE;
        };
    }

    /** World box of the band rectangle at along [u0, u1], out [v0, v1] (v = 0 is the row next to the city) on a side. */
    static int[] strip(Cities.Plan p, Direction side, int u0, int u1, int v0, int v1) {
        return switch (side) {
            case NORTH -> new int[]{u0, p.minZ - 1 - v1, u1, p.minZ - 1 - v0};
            case SOUTH -> new int[]{u0, p.maxZ + 1 + v0, u1, p.maxZ + 1 + v1};
            case WEST -> new int[]{p.minX - 1 - v1, u0, p.minX - 1 - v0, u1};
            default -> new int[]{p.maxX + 1 + v0, u0, p.maxX + 1 + v1, u1};
        };
    }

    private static int[] grow(int[] b, int m) { return new int[]{b[0] - m, b[1] - m, b[2] + m, b[3] + m}; }

    private static boolean overlaps(int[] a, int[] b) { return a[0] <= b[2] && a[2] >= b[0] && a[1] <= b[3] && a[3] >= b[1]; }

    /**
     * A lot may go here: not on a road (or a road's verge), not on water, not in another town, a cavern mouth or tunnel,
     * not over anything already planned, and on ground within `slope` blocks of level (and of `level` if given).
     */
    private static boolean ok(Cities.Plan p, CobbleRegionsState s, WorldGenLevel lvl, int[] box, List<int[]> taken,
                              java.util.function.BiFunction<Integer, Integer, int[]> height, int level, int slope) {
        int[] rj = REJECT.get();
        for (int[] t : taken) if (overlaps(t, box)) { rj[0]++; return false; }
        if (s.touchesRoad(box[0], box[1], box[2], box[3])) { rj[1]++; return false; }
        for (Cities.Plan o : s.cities) if (o != p && o.inArea(box[0], box[1], 0)) { rj[2]++; return false; }
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        int mx = (box[0] + box[2]) / 2, mz = (box[1] + box[3]) / 2;
        for (int[] q : new int[][]{{box[0], box[1]}, {box[2], box[1]}, {box[0], box[3]}, {box[2], box[3]}, {mx, mz}, {mx, box[1]}, {mx, box[3]}, {box[0], mz}, {box[2], mz}}) {
            if (!s.mask.sample(q[0], q[1]).isLand()) { rj[3]++; return false; }
            Column c = s.column(q[0], q[1]);
            if (c.hasWater() || c.tunnel() != null && c.tunnelD() < 12 || c.cavern() != null) { rj[4]++; return false; }
            if (c.town() != null && c.town() != p.town) { rj[5]++; return false; }
            if (c.road() != null && c.roadEdge() < 3) { rj[6]++; return false; }
            int[] h = height.apply(q[0], q[1]);
            if (h[1] > h[0]) { rj[7]++; return false; } // water over the ground
            lo = Math.min(lo, h[0]); hi = Math.max(hi, h[0]);
        }
        if (hi - lo > slope) { rj[8]++; return false; }
        boolean okLevel = level == Integer.MIN_VALUE || (Math.abs(lo - level) <= slope && Math.abs(hi - level) <= slope);
        if (!okLevel) rj[9]++;
        return okLevel;
    }

    /** Why lots were refused (taken, road, other city, sea, water/tunnel, other town, road verge, flooded, slope, level), for the log. */
    private static final ThreadLocal<int[]> REJECT = ThreadLocal.withInitial(() -> new int[10]);

    private static int medianGround(int[] box, java.util.function.BiFunction<Integer, Integer, int[]> height) {
        int mx = (box[0] + box[2]) / 2, mz = (box[1] + box[3]) / 2;
        List<Integer> hs = new ArrayList<>();
        for (int[] q : new int[][]{{box[0], box[1]}, {box[2], box[1]}, {box[0], box[3]}, {box[2], box[3]}, {mx, mz}}) hs.add(height.apply(q[0], q[1])[0]);
        hs.sort(Integer::compare);
        return hs.get(2);
    }

    private static ResourceLocation kit(String name) { return ResourceLocation.fromNamespaceAndPath("cobbleregions", "kits/" + name); }

    /** A kit turned `rot`, its box filling `box` (min corner), its floor (template y 1) at `floor`. */
    private static Lot lotIn(StructureTemplate t, String kit, Rotation rot, int[] box, int floor) {
        BoundingBox b0 = t.getBoundingBox(new StructurePlaceSettings().setRotation(rot), BlockPos.ZERO);
        BlockPos origin = new BlockPos(box[0] - b0.minX(), floor - 1, box[1] - b0.minZ());
        BoundingBox b = t.getBoundingBox(new StructurePlaceSettings().setRotation(rot), origin);
        return new Lot(kit, rot, origin, new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ()}, floor);
    }

    private static Lot lotAt(StructureTemplate t, String kit, Rotation rot, int cx, int cz, int floor) {
        BoundingBox b0 = t.getBoundingBox(new StructurePlaceSettings().setRotation(rot), BlockPos.ZERO);
        int w = b0.getXSpan(), d = b0.getZSpan();
        return lotIn(t, kit, rot, new int[]{cx - w / 2, cz - d / 2, cx - w / 2 + w - 1, cz - d / 2 + d - 1}, floor);
    }

    /** No trees on the lane, the lots or the fields. */
    static boolean blocksTree(Cities.Plan p, int x, int z) {
        int k = ring(p, x, z);
        if (k == 0 || k > p.band) return false;
        if (k <= LANE + 2) return true;
        if (!(p.bandPlan instanceof BandPlan b)) return false;
        for (Lot l : b.lots) if (x >= l.box()[0] - 3 && x <= l.box()[2] + 3 && z >= l.box()[1] - 3 && z <= l.box()[3] + 3) return true;
        for (Field f : b.fields) if (x >= f.box()[0] - 1 && x <= f.box()[2] + 1 && z >= f.box()[1] - 1 && z <= f.box()[3] + 1) return true;
        return false;
    }

    // ------------------------------------------------------------------------------------ building

    static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp, Cities.Plan p) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        if (x1 < p.minX - p.band || x0 > p.maxX + p.band || z1 < p.minZ - p.band || z0 > p.maxZ + p.band) return;
        if (x0 >= p.minX && x1 <= p.maxX && z0 >= p.minZ && z1 <= p.maxZ) return; // wholly inside the city
        BandPlan bp = plan(p, level);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int base = p.streetY() - 1;
        lane(s, level, m, p, x0, z0, x1, z1, base);
        for (Field f : bp.fields) if (overlaps(f.box(), new int[]{x0, z0, x1, z1})) field(s, level, m, p, f, x0, z0, x1, z1);
        BoundingBox chunkBox = new BoundingBox(x0, level.getMinBuildHeight(), z0, x1, level.getMaxBuildHeight() - 1, z1);
        var mgr = level.getServer().getStructureManager();
        for (Lot l : bp.lots) {
            if (!overlaps(l.box(), new int[]{x0, z0, x1, z1})) continue;
            StructureTemplate t = mgr.get(kit(l.kit())).orElse(null);
            if (t == null) continue;
            pad(level, m, l, x0, z0, x1, z1);
            StructurePlaceSettings st = new StructurePlaceSettings().setRotation(l.rot()).setBoundingBox(chunkBox)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
                    .addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor.INSTANCE); // a kit's jigsaw blocks become their final state (one stood in front of a lot)
            t.placeInWorld(level, l.origin(), l.origin(), st, RandomSource.create(l.origin().asLong()), 2);
        }
    }

    /** Level a kit's lot: ground filled up to just under its floor, everything above the floor cleared. */
    private static void pad(WorldGenLevel level, BlockPos.MutableBlockPos m, Lot l, int x0, int z0, int x1, int z1) {
        int[] b = l.box();
        int floor = l.floor();
        for (int x = Math.max(x0, b[0] - 1); x <= Math.min(x1, b[2] + 1); x++) for (int z = Math.max(z0, b[1] - 1); z <= Math.min(z1, b[3] + 1); z++) {
            boolean rim = x < b[0] || x > b[2] || z < b[1] || z > b[3];
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            for (int y = floor; y <= Math.max(top, floor + 4) && y < floor + 40; y++) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (st.isAir()) continue;
                if (rim && !Cities.isVegetation(st) && y > floor + 1) continue; // the verge: only plants go
                level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
            }
            for (int y = floor - 1; y >= floor - 10; y--) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (!st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced() && !st.is(BlockTags.LEAVES)) {
                    if (y == floor - 1 && rim && st.is(Blocks.DIRT)) level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    break;
                }
                level.setBlock(m, (y == floor - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
            }
        }
    }

    /** The perimeter lane (rings 1-5 around the city) at street level, lamps on its outer sidewalk. */
    private static void lane(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, Cities.Plan p, int x0, int z0, int x1, int z1, int base) {
        BlockState road = Blocks.GRAY_CONCRETE.defaultBlockState(), walk = Blocks.SMOOTH_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int k = ring(p, x, z);
            if (k < 1 || k > LANE + 1) continue;
            Column c = s.column(x, z);
            if (c.hasWater() || c.town() != null && c.town() != p.town) continue;
            int g = RoadDecorator.ground(level, m, x, z, base);
            if (g == RoadDecorator.NONE || Math.abs(g - base) > 6) continue;
            // never out over the sea: the lane stops at the waterline (it used to run on fill across Goldenrod's harbour mouth).
            // Water at the top, not at sea level anywhere in the column: a city raised over low ground can have a pool at sea
            // level far under its own ground, and Saffron's whole north and east lane was left out over it (W-02).
            m.set(x, g, z);
            if (!level.getBlockState(m).getFluidState().isEmpty()) continue;
            for (int y = base + 1; y <= Math.max(g, base) + 8; y++) { m.set(x, y, z); if (!level.getBlockState(m).isAir()) level.setBlock(m, air, 2); }
            for (int y = base - 1; y >= base - 8; y--) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (!st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced()) break;
                level.setBlock(m, Blocks.DIRT.defaultBlockState(), 2);
            }
            m.set(x, base, z);
            if (k == LANE + 1) { level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2); continue; } // a grass verge
            boolean onRoute = c.road() != null && c.roadEdge() <= 0.5;
            level.setBlock(m, k == 1 || k == LANE ? walk : road, 2);
            // a lamp every 14 blocks on the outer sidewalk (not where a route crosses)
            if (k == LANE && !onRoute && Math.floorMod(x + z, 14) == 0 && ring(p, x + 1, z) <= LANE && ring(p, x - 1, z) <= LANE + 1) {
                m.set(x, base + 1, z); level.setBlock(m, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
                m.set(x, base + 2, z); level.setBlock(m, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
                m.set(x, base + 3, z); level.setBlock(m, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false), 2);
            }
        }
    }

    /** Width of the 1-in-2 slope between a levelled field and the ground round it. */
    private static final int FIELD_APRON = 12;

    /**
     * A fenced field, levelled first: the plot is cut/filled to one level (its median ground) with a 1-in-2 slope to the ground
     * round it, then a closed fence (every post joined, a gate, maybe a hedge side) and, inside, either farmland with one
     * crop at one height and contained irrigation rows (every farmland block within 4 of water), or pasture.
     */
    private static void field(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, Cities.Plan p, Field f, int x0, int z0, int x1, int z1) {
        int[] b = f.box();
        int L = f.level();
        if (L == Integer.MIN_VALUE) return;
        // 1. Level: the plot at L, the apron sloping 1 in 2 back to the natural ground.
        for (int x = Math.max(x0, b[0] - FIELD_APRON); x <= Math.min(x1, b[2] + FIELD_APRON); x++)
            for (int z = Math.max(z0, b[1] - FIELD_APRON); z <= Math.min(z1, b[3] + FIELD_APRON); z++) {
                int d = Math.max(0, Math.max(Math.max(b[0] - x, x - b[2]), Math.max(b[1] - z, z - b[3])));
                Column c = s.column(x, z);
                if (c.hasWater() || (c.road() != null && c.roadEdge() < 2)) continue;
                if (d > 0 && (insideOther(p, f, x, z) || ring(p, x, z) <= LANE + 1)) continue;
                int g = groundBelowPlants(level, m, x, z, L);
                if (g == RoadDecorator.NONE) continue;
                m.set(x, g, z);
                if (!level.getBlockState(m).getFluidState().isEmpty()) continue;
                int target;
                if (d == 0) target = L;
                else {
                    int allow = d / 2;
                    if (Math.abs(g - L) <= allow) continue;
                    target = g > L ? L + allow : L - allow;
                }
                setGround(level, m, x, z, g, target);
            }
        // 2. Lay it out at L.
        Block crop = f.crop() >= 0 ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(CROPS[f.crop()])) : null;
        int along = f.rowsAlongX() ? b[3] - b[1] - 1 : b[2] - b[0] - 1; // interior rows
        int wr0 = Math.min(5, Math.max(1, (along + 1) / 2));
        for (int x = Math.max(x0, b[0]); x <= Math.min(x1, b[2]); x++) for (int z = Math.max(z0, b[1]); z <= Math.min(z1, b[3]); z++) {
            Column c = s.column(x, z);
            if (c.hasWater() || (c.road() != null && c.roadEdge() < 2)) continue;
            boolean edgeW = x == b[0], edgeE = x == b[2], edgeN = z == b[1], edgeS = z == b[3];
            if (edgeW || edgeE || edgeN || edgeS) {
                int sideIdx = edgeN ? 0 : edgeE ? 1 : edgeS ? 2 : 3;
                m.set(x, L + 1, z);
                if (sideIdx == f.hedge() && !((edgeW || edgeE) && (edgeN || edgeS))) {
                    BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                    level.setBlock(m, leaf, 2);
                    if ((hash(x, z) & 3) != 0) { m.set(x, L + 2, z); level.setBlock(m, leaf, 2); }
                } else if (isGate(f, x, z)) {
                    Direction facing = sideIdx == 0 || sideIdx == 2 ? Direction.NORTH : Direction.EAST;
                    level.setBlock(m, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, facing), 2);
                } else {
                    level.setBlock(m, Blocks.OAK_FENCE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.CrossCollisionBlock.NORTH, fenceAt(f, x, z - 1))
                            .setValue(net.minecraft.world.level.block.CrossCollisionBlock.SOUTH, fenceAt(f, x, z + 1))
                            .setValue(net.minecraft.world.level.block.CrossCollisionBlock.EAST, fenceAt(f, x + 1, z))
                            .setValue(net.minecraft.world.level.block.CrossCollisionBlock.WEST, fenceAt(f, x - 1, z)), 2);
                }
                continue;
            }
            m.set(x, L, z);
            if (crop == null) {   // pasture
                level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                if (Long.remainderUnsigned(hash(x * 7L, z * 13L), 61) == 0) { m.set(x, L + 1, z); level.setBlock(m, Blocks.HAY_BLOCK.defaultBlockState(), 2); }
                continue;
            }
            if (f.crop() == 4) { // sweet berries grow on grass
                level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                if ((hash(x, z) % 3) != 0) { m.set(x, L + 1, z); level.setBlock(m, crop.defaultBlockState().setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 2), 2); }
                continue;
            }
            int row = f.rowsAlongX() ? z - b[1] : x - b[0];
            // irrigation rows: inside the fence ring, so the water is held by farmland and the ring's ground on every side
            if (row >= wr0 && (row - wr0) % 9 == 0) { level.setBlock(m, Blocks.WATER.defaultBlockState(), 2); continue; }
            level.setBlock(m, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), 2);
            m.set(x, L + 1, z);
            BlockState cs = crop.defaultBlockState();
            if (crop instanceof CropBlock cb) cs = cb.getStateForAge(cb.getMaxAge() - 1);
            level.setBlock(m, cs, 2);
        }
    }

    private static boolean isGate(Field f, int x, int z) {
        int[] b = f.box();
        if ((x == b[0] || x == b[2]) && (z == b[1] || z == b[3])) return false;
        return switch (f.gate()) {
            case 0 -> z == b[1] && x == (b[0] + b[2]) / 2;
            case 1 -> x == b[2] && z == (b[1] + b[3]) / 2;
            case 2 -> z == b[3] && x == (b[0] + b[2]) / 2;
            default -> x == b[0] && z == (b[1] + b[3]) / 2;
        };
    }

    /** A fence post or gate of this field's ring at x, z (not its hedge). */
    private static boolean fenceAt(Field f, int x, int z) {
        int[] b = f.box();
        if (x < b[0] || x > b[2] || z < b[1] || z > b[3]) return false;
        boolean edgeW = x == b[0], edgeE = x == b[2], edgeN = z == b[1], edgeS = z == b[3];
        if (!(edgeW || edgeE || edgeN || edgeS)) return false;
        boolean corner = (edgeW || edgeE) && (edgeN || edgeS);
        int sideIdx = edgeN ? 0 : edgeE ? 1 : edgeS ? 2 : 3;
        return corner || sideIdx != f.hedge();
    }

    /** Inside another field or lot of the band (an apron must not dig into a neighbour). */
    private static boolean insideOther(Cities.Plan p, Field self, int x, int z) {
        if (!(p.bandPlan instanceof BandPlan bp)) return false;
        for (Field o : bp.fields) if (o != self && x >= o.box()[0] - 1 && x <= o.box()[2] + 1 && z >= o.box()[1] - 1 && z <= o.box()[3] + 1) return true;
        for (Lot l : bp.lots) if (x >= l.box()[0] - 1 && x <= l.box()[2] + 1 && z >= l.box()[1] - 1 && z <= l.box()[3] + 1) return true;
        return false;
    }

    /** Top solid ground, skipping plants, leaves and logs (a tree from the wild is no ground). */
    private static int groundBelowPlants(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int hint) {
        int from = Math.max(hint + 20, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 1);
        for (int y = Math.min(level.getMaxBuildHeight() - 1, from); y > level.getMinBuildHeight(); y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || Cities.isVegetation(st) || st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || RoadDecorator.isClutter(st)) continue;
            return y;
        }
        return RoadDecorator.NONE;
    }

    /** Ground at x, z made to top out at `target`: cut (everything above cleared) or filled with dirt, grass on top. */
    private static void setGround(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int g, int target) {
        for (int y = target + 1; y <= Math.max(g, target) + 14; y++) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (!st.isAir() && st.getFluidState().isEmpty()) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
        }
        for (int y = Math.min(g, target); y <= target; y++) {
            m.set(x, y, z);
            level.setBlock(m, (y == target ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
        }
    }

    public static int lots(Cities.Plan p) { return p.bandPlan instanceof BandPlan b ? b.lots.size() : 0; }
    public static int fields(Cities.Plan p) { return p.bandPlan instanceof BandPlan b ? b.fields.size() : 0; }
    public static int gatehouses(Cities.Plan p) { return p.bandPlan instanceof BandPlan b ? b.gates : 0; }
    /** World boxes of the gatehouses (for the structure check): {minX, minZ, maxX, maxZ, floor (template y 1)}. */
    public static List<int[]> gateBoxes(Cities.Plan p) {
        List<int[]> out = new ArrayList<>();
        if (p.bandPlan instanceof BandPlan b) for (Lot l : b.lots) if (l.kit().equals("gatehouse")) out.add(new int[]{l.box()[0], l.box()[1], l.box()[2], l.box()[3], l.floor()});
        return out;
    }
}
