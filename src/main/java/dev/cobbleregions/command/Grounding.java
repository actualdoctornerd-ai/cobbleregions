package dev.cobbleregions.command;

import dev.cobbleregions.world.StructureReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Grounding audit (user, 2026-11-30: "nothing floating weirdly or embedded too far into the ground"). For one placed
 * structure (its box in the world) it measures, from the blocks:
 * <ul>
 * <li>floating: footprint columns whose lowest structure block (in the box's bottom three layers) has 2+ blocks of air or
 * water under it before the ground;</li>
 * <li>embedded / raised: the ground just outside the footprint (median of a ring 2 blocks out) against the floor
 * (the most common lowest structure block): ground 2+ above it covers the walls, 2+ below it leaves a plinth;</li>
 * <li>door step: for each ground-floor door, the ground just outside it against the floor inside.</li>
 * </ul>
 * Flags: floating when at least 3 columns and 4% of the base float by 2+; buried when the ring is 2+ above the floor
 * or a door is covered (ground 2+ above its sill); a door step of 2+ either way.
 */
public final class Grounding {

    private Grounding() {}

    /** A side of the ring whose median ground stands this far above the floor is a buried wall. */
    static final int SIDE_BURIED = 4;

    public record Result(String label, String kind, BoundingBox box, String intent, int floor, int cols, int floatCols, int maxHollow,
                         int ring, int landRing, int doors, int worstStep, String stepAt, int side, String sideName, int allow) {
        public Result(String label, String kind, BoundingBox box, String intent, int floor, int cols, int floatCols, int maxHollow,
                      int ring, int landRing, int doors, int worstStep, String stepAt) {
            this(label, kind, box, intent, floor, cols, floatCols, maxHollow, ring, landRing, doors, worstStep, stepAt, Integer.MIN_VALUE, null, 0);
        }
        boolean intentional() { return intent != null; }
        /** One wall buried: the median ground along one side SIDE_BURIED+ above the floor (a water ring elsewhere hides it from the whole-ring median). */
        boolean sideBuried() { return side != Integer.MIN_VALUE && side - allow >= SIDE_BURIED; }
        public boolean floating() { return !intentional() && floatCols >= 4 && (floatCols * 10 >= cols || (maxHollow >= 3 && floatCols * 16 >= cols)); }
        /** Built to stand clear of the ground (walkway decks, pylon lattices): only their feet are judged (floating). */
        boolean stilted() { return label.contains("walkway") || label.contains("pylon"); }
        public boolean buried() { return !intentional() && !stilted() && (ring - allow >= 2 || worstStep >= 2 || sideBuried()); }
        public boolean raised() { return !intentional() && !stilted() && (worstStep <= -2 || (doors == 0 && landRing != Integer.MIN_VALUE && landRing - allow <= -3 && floatCols * 25 < cols)); }
        public boolean flagged() { return floating() || buried() || raised(); }
        String flags() {
            if (intentional()) return "intentional (" + intent + ")";
            List<String> f = new ArrayList<>();
            if (allow != 0) f.add("sunk " + allow + " by design");
            if (floating()) f.add("**floating**");
            if (buried()) f.add(sideBuried() && ring - allow < 2 && worstStep < 2 ? "**buried (" + sideName + " side)**" : "**buried**");
            if (raised()) f.add("**raised**");
            return f.isEmpty() || f.size() == 1 && allow != 0 ? (allow != 0 ? "ok (" + f.get(0) + ")" : "ok") : String.join(", ", f);
        }
    }

    /** All results of one check run, written as a section of the report. */
    public static final class Audit {
        public final List<Result> results = Collections.synchronizedList(new ArrayList<>());
        public void add(Result r) { if (r != null) results.add(r); }

        public String report(String title) {
            StringBuilder b = new StringBuilder("# ").append(title).append("\n\n");
            b.append("Floor = the template's entrance floor when a door or street-facing jigsaw identifies it, otherwise the most common lowest structure block. Floating = footprint columns with 2+ blocks of air/water ")
                    .append("under that block (flag: 3+ columns and 4%+ of the base). Ring = median ground top 2 blocks outside the footprint minus the floor ")
                    .append("(+ covers the walls, - stands on a plinth; land = without water columns). Door step = ground outside a ground-floor door minus the floor ")
                    .append("inside (+ buried, - drop). Flags: floating (4+ columns and 10% of the base, or 6% with 3+ blocks under); buried (ring >= 2, a door step >= 2, or one side's median ground >= " + SIDE_BURIED + ": sea on one side no longer hides a bank against the other); raised (a door step <= -2, or no door and land ring <= -3). Walkway modules and pylons stand on legs by design: only floating counts for them. Sunken pieces (ponds, pools, sunken parks) are judged against their own ground layer (sunk N by design).\n\n");
            Map<String, int[]> byKind = new TreeMap<>(); // checked, floating, buried, raised, intentional
            List<Result> rs;
            synchronized (results) { rs = new ArrayList<>(results); }
            for (Result r : rs) {
                int[] c = byKind.computeIfAbsent(r.kind(), k -> new int[5]);
                c[0]++;
                if (r.intentional()) { c[4]++; continue; }
                if (r.floating()) c[1]++;
                if (r.buried()) c[2]++;
                if (r.raised()) c[3]++;
            }
            int[] tot = new int[5];
            b.append("| kind | checked | floating | buried | raised | intentional (not judged) |\n|---|---|---|---|---|---|\n");
            for (var e : byKind.entrySet()) {
                int[] c = e.getValue();
                b.append("| ").append(e.getKey()).append(" | ").append(c[0]).append(" | ").append(c[1]).append(" | ").append(c[2]).append(" | ").append(c[3]).append(" | ").append(c[4]).append(" |\n");
                for (int i = 0; i < 5; i++) tot[i] += c[i];
            }
            b.append("| **all** | ").append(tot[0]).append(" | ").append(tot[1]).append(" | ").append(tot[2]).append(" | ").append(tot[3]).append(" | ").append(tot[4]).append(" |\n\n");
            long flagged = rs.stream().filter(Result::flagged).count();
            b.append("**Flagged: ").append(flagged).append(" of ").append(tot[0]).append("**\n\n## Flagged\n\n");
            b.append("| label | kind | box | floor | floating cols | max hollow | ring (land) | doors | worst door step | flags |\n|---|---|---|---|---|---|---|---|---|---|\n");
            for (Result r : rs) if (r.flagged()) row(b, r);
            b.append("\n## Everything\n\n| label | kind | box | floor | floating cols | max hollow | ring (land) | doors | worst door step | flags |\n|---|---|---|---|---|---|---|---|---|---|\n");
            for (Result r : rs) row(b, r);
            return b.toString();
        }

        public String summary() {
            List<Result> rs;
            synchronized (results) { rs = new ArrayList<>(results); }
            long f = rs.stream().filter(Result::floating).count(), bu = rs.stream().filter(Result::buried).count(), ra = rs.stream().filter(Result::raised).count();
            return "grounding: " + rs.size() + " structures, " + rs.stream().filter(Result::flagged).count() + " flagged (" + f + " floating, " + bu + " buried, " + ra + " raised)";
        }

        private static void row(StringBuilder b, Result r) {
            BoundingBox x = r.box();
            b.append("| ").append(r.label().replace('|', '/')).append(" | ").append(r.kind()).append(" | ")
                    .append(x.minX()).append(' ').append(x.minY()).append(' ').append(x.minZ()).append(" (").append(x.getXSpan()).append('x').append(x.getZSpan()).append(") | ")
                    .append(r.floor()).append(" | ").append(r.floatCols()).append('/').append(r.cols()).append(" | ").append(r.maxHollow()).append(" | ")
                    .append(r.ring() == Integer.MIN_VALUE ? "-" : String.valueOf(r.ring())).append(" (").append(r.landRing() == Integer.MIN_VALUE ? "-" : String.valueOf(r.landRing())).append(") | ")
                    .append(r.side() == Integer.MIN_VALUE ? "-" : r.side() + " " + r.sideName()).append(" | ")
                    .append(r.doors()).append(" | ").append(r.doors() == 0 ? "-" : r.worstStep() + (r.stepAt() != null ? " at " + r.stepAt() : "")).append(" | ").append(r.flags()).append(" |\n");
        }
    }

    /** Something that stands on (and is judged against) the ground: solid, not foliage, logs or plants. */
    static boolean ground(BlockState st) {
        return st.blocksMotion() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS);
    }

    static boolean hollow(BlockState st) { return !st.blocksMotion() || st.is(BlockTags.LEAVES); }

    /** Measures a structure in its box (chunks must be generated). baseLo..baseHi: where to look for its lowest blocks (default the box's bottom 3 layers). */
    public static Result measure(ServerLevel level, String label, String kind, BoundingBox box, String intent) {
        return measure(level, label, kind, box, intent, box.minY(), box.minY() + 2);
    }

    /** Measures a jigsaw building against its entrance floor, so a basement cannot make a raised building look grounded. */
    public static Result measure(ServerLevel level, String label, String kind, List<? extends StructurePiece> pieces,
                                 StructureTemplateManager templates, String intent) {
        BoundingBox box = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElse(null);
        if (box == null) return null;
        StructureReference.Floor floor = StructureReference.floor(pieces, templates);
        return measure(level, label, kind, box, intent, floor.y(), floor.y());
    }

    public static Result measure(ServerLevel level, String label, String kind, BoundingBox box, String intent, int baseLo, int baseHi) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int step = box.getXSpan() * box.getZSpan() > 4000 ? 2 : 1;
        Map<Integer, Integer> lows = new TreeMap<>();
        List<int[]> colLows = new ArrayList<>();
        for (int x = box.minX(); x <= box.maxX(); x += step) for (int z = box.minZ(); z <= box.maxZ(); z += step) {
            int low = Integer.MIN_VALUE;
            for (int y = baseLo; y <= baseHi; y++) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (st.blocksMotion() && !st.is(BlockTags.LEAVES)) { low = y; break; }
            }
            if (low == Integer.MIN_VALUE) continue;
            lows.merge(low, 1, Integer::sum);
            colLows.add(new int[]{x, z, low});
        }
        int floor = lows.isEmpty() ? baseLo : lows.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
        int cols = 0, floatCols = 0, maxHollow = 0;
        for (int[] c : colLows) {
            cols++;
            int h = 0;
            for (int y = c[2] - 1; y >= c[2] - 32 && y > level.getMinBuildHeight(); y--) {
                m.set(c[0], y, c[1]);
                if (!hollow(level.getBlockState(m))) break;
                h++;
            }
            // Measured from an entrance floor above the box bottom, a hollow that ends on a block inside the box is the
            // building's own basement (its rooms under the ground floor), not air under the building (H-01).
            if (baseLo > box.minY() && c[2] - 1 - h >= box.minY()) h = 0;
            if (h >= 2) floatCols++;
            maxHollow = Math.max(maxHollow, h);
        }
        // ring of ground 2 blocks outside the footprint
        List<Integer> ring = new ArrayList<>(), land = new ArrayList<>();
        int rx0 = box.minX() - 2, rx1 = box.maxX() + 2, rz0 = box.minZ() - 2, rz1 = box.maxZ() + 2;
        int rstep = Math.max(1, (box.getXSpan() + box.getZSpan()) / 40);
        // each side on its own too (its ground, water columns at their bed): sea along one side hid a bank against another
        List<List<Integer>> sides = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>()); // N S W E
        for (int x = rx0; x <= rx1; x += rstep) { sampleRing(level, m, x, rz0, floor, ring, land); sides.get(0).add(natural(level, m, x, rz0, floor)); sampleRing(level, m, x, rz1, floor, ring, land); sides.get(1).add(natural(level, m, x, rz1, floor)); }
        for (int z = rz0 + 1; z < rz1; z += rstep) { sampleRing(level, m, rx0, z, floor, ring, land); sides.get(2).add(natural(level, m, rx0, z, floor)); sampleRing(level, m, rx1, z, floor, ring, land); sides.get(3).add(natural(level, m, rx1, z, floor)); }
        int ringMed = median(ring), landMed = median(land);
        int side = Integer.MIN_VALUE; String sideName = null;
        String[] names = {"N", "S", "W", "E"};
        for (int i = 0; i < 4; i++) { int md = median(sides.get(i)); if (md != Integer.MIN_VALUE && md > side) { side = md; sideName = names[i]; } }
        // ground-floor doors
        int doors = 0, worst = 0;
        String worstAt = null;
        for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++) for (int y = floor + 1; y <= floor + 3; y++) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (!(st.getBlock() instanceof DoorBlock) || st.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
            // an inside door (to a basement stair, between rooms) has no ground outside it: only doors near the walls count
            if (Math.min(Math.min(x - box.minX(), box.maxX() - x), Math.min(z - box.minZ(), box.maxZ() - z)) > 4) continue;
            Direction f = st.getValue(DoorBlock.FACING);
            int best = 0, open = 0;
            for (Direction d : new Direction[]{f, f.getOpposite()}) { // the outside is whichever open side differs most from the floor
                m.set(x + d.getStepX(), y + 1, z + d.getStepZ());
                if (ground(level.getBlockState(m))) continue; // a wall or a decorative door against one
                open++;
                int s = doorStep(level, m, x + d.getStepX(), z + d.getStepZ(), y);
                if (Math.abs(s) > Math.abs(best)) best = s;
            }
            if (open == 0) continue;
            doors++;
            if (Math.abs(best) > Math.abs(worst)) { worst = best; worstAt = x + " " + y + " " + z; }
        }
        Integer design = designedGround(label);
        int allow = design == null ? 0 : Math.max(0, box.minY() + design - floor);
        return new Result(label, kind, box, intent, floor, cols, floatCols, maxHollow, ringMed, landMed, doors, worst, worstAt, side, sideName, allow);
    }

    /** Ground outside a door at sill y (the door's lower block): its top minus the floor (y - 1); 2+ = the door is covered. */
    private static int doorStep(ServerLevel level, BlockPos.MutableBlockPos m, int x, int z, int y) {
        m.set(x, y, z);
        if (ground(level.getBlockState(m))) {
            int k = 0;
            while (k < 4) { m.set(x, y + k + 1, z); if (!ground(level.getBlockState(m))) break; k++; }
            return k + 1;
        }
        for (int yy = y - 1; yy >= y - 16; yy--) {
            m.set(x, yy, z);
            if (ground(level.getBlockState(m))) return yy - (y - 1);
        }
        return -16;
    }

    private static void sampleRing(ServerLevel level, BlockPos.MutableBlockPos m, int x, int z, int floor, List<Integer> ring, List<Integer> land) {
        boolean water = false;
        for (int y = floor + 12; y >= floor - 16; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (!st.getFluidState().isEmpty() && !st.blocksMotion()) water = true;
            if (ground(st)) {
                // an overhang with headroom under it (a walkway deck, a bridge, an eave) is not ground against the walls
                if (y > floor + 1) {   // (a thin slab of up to 4 blocks: a deck with its rail post and lamp)
                    int k = y - 1;
                    while (k > y - 5) { m.set(x, k, z); if (!ground(level.getBlockState(m))) break; k--; }
                    m.set(x, k, z); boolean a1 = level.getBlockState(m).isAir();
                    m.set(x, k - 1, z); boolean a2 = level.getBlockState(m).isAir();
                    if (a1 && a2) { y = k; continue; }
                }
                ring.add(y - floor); if (!water) land.add(y - floor); return;
            }
        }
        ring.add(-17);
    }

    /** The natural ground (terrain, not a neighbouring building, wall or street) 2 blocks out, minus the floor. */
    private static int natural(ServerLevel level, BlockPos.MutableBlockPos m, int x, int z, int floor) {
        for (int y = floor + 12; y >= floor - 16; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(net.minecraft.world.level.block.Blocks.GRAVEL)
                    || st.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.CLAY)) return y - floor;
        }
        return -17;
    }

    private static int median(List<Integer> v) {
        if (v.isEmpty()) return Integer.MIN_VALUE;
        List<Integer> s = new ArrayList<>(v);
        Collections.sort(s);
        return s.get(s.size() / 2);
    }

    /**
     * Pieces built to sit sunk in the ground (a pond, a pool, a sunken garden): the layer of their own ground surface above
     * their box's bottom, read from the templates. Their ring is judged against that surface, not their floor: a pool whose
     * rim is level with the lawn is right, one with the lawn over its rim is not.
     */
    static Integer designedGround(String label) {
        String s = label.toLowerCase(Locale.ROOT);
        if (s.contains("ccs:houses/1x1/lake")) return 2;
        if (s.contains("/2x2/pool")) return 3;
        if (s.contains("fuchsia/2x2/park") || s.contains("cinnabar/2x2/park")) return 6;
        if (s.contains("cerulean/3x2/cave")) return 27;
        if (s.contains("habitats/freshwater_pond")) return 5;
        if (s.contains("habitats/lush_peat_bog")) return 3;
        return null;
    }

    /** Structure ids that belong under the ground or the sea: not judged. */
    public static String underground(String id) {
        String s = id.toLowerCase(Locale.ROOT);
        for (String w : new String[]{"mineshaft", "stronghold", "trial_chambers", "ancient_city", "buried_treasure", "fossil", "geode", "dungeon",
                "ocean_ruin", "shipwreck", "temple_ocean", "monument", "ruined_portal", "bunker", "igloo"})
            if (s.contains(w)) return "underground or seabed structure";
        return null;
    }
}
