package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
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
 * The band around a big city (up to {@link #BAND} blocks): a 5-wide perimeter lane (sidewalk, 3 road, sidewalk) with
 * lamps at street level, and a gatehouse beside the road at each exit where the games have one. Planned once per city,
 * then built clipped to each chunk at the end of its features stage. (The suburbs of homes, shops and fields that used
 * to fill the band were deleted on 2026-12-06.)
 */
public final class SuburbBand {

    private SuburbBand() {}

    /** How far round the build the city reaches: the lane, the gatehouses and their lots. */
    public static final int BAND = 40;

    /** A kit piece: template, turn, origin (template 0,0,0 in the world) and world box {minX, minZ, maxX, maxZ}; floor y. */
    record Lot(String kit, Rotation rot, BlockPos origin, int[] box, int floor) {}

    static final class BandPlan {
        final List<Lot> lots = new ArrayList<>();
        int gates;
    }

    private static final int LANE = 5;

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

        CobbleRegions.LOG.info("[Cobble Regions] {}: {} gatehouse(s) beside the lane", p.town.name, bp.gates);
        return bp;
    }

    private static int[] grow(int[] b, int m) { return new int[]{b[0] - m, b[1] - m, b[2] + m, b[3] + m}; }

    private static boolean overlaps(int[] a, int[] b) { return a[0] <= b[2] && a[2] >= b[0] && a[1] <= b[3] && a[3] >= b[1]; }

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

    /** No trees on the lane or the gatehouse lots. */
    static boolean blocksTree(Cities.Plan p, int x, int z) {
        int k = ring(p, x, z);
        if (k == 0 || k > p.band) return false;
        if (k <= LANE + 2) return true;
        if (!(p.bandPlan instanceof BandPlan b)) return false;
        for (Lot l : b.lots) if (x >= l.box()[0] - 3 && x <= l.box()[2] + 3 && z >= l.box()[1] - 3 && z <= l.box()[3] + 3) return true;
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
                if (rim && !Ground.vegetation(st) && y > floor + 1) continue; // the verge: only plants go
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

    public static int gatehouses(Cities.Plan p) { return p.bandPlan instanceof BandPlan b ? b.gates : 0; }
    /** World boxes of the gatehouses (for the structure check): {minX, minZ, maxX, maxZ, floor (template y 1)}. */
    public static List<int[]> gateBoxes(Cities.Plan p) {
        List<int[]> out = new ArrayList<>();
        if (p.bandPlan instanceof BandPlan b) for (Lot l : b.lots) if (l.kit().equals("gatehouse")) out.add(new int[]{l.box()[0], l.box()[1], l.box()[2], l.box()[3], l.floor()});
        return out;
    }
}
