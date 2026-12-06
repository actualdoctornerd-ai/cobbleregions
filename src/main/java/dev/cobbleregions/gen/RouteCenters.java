package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;

/**
 * A Pokemon Center beside the middle of every land route, in the style of the biome it stands in
 * (Cobblemon's village Pokemon Center templates), turned so its front faces the road, on a levelled pad
 * at the road's height, with a waystone named "Route N Pokemon Center" between the door and the road.
 *
 * <p>The template is placed clipped to each chunk as that chunk finishes its features, the way vanilla places
 * structure pieces, so a building spanning chunks comes out whole. Its position and turn are worked out once
 * per route from the world seed and terrain noise, so every chunk agrees.
 */
public final class RouteCenters {

    private RouteCenters() {}

    record Plan(ResourceLocation id, Rotation rotation, BlockPos origin, BoundingBox box, int[][] spots, String facing) {}
    private static final Plan NONE = new Plan(null, Rotation.NONE, BlockPos.ZERO, new BoundingBox(0, 0, 0, 0, 0, 0), new int[0][], "north");

    public static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        BoundingBox chunkBox = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(),
                cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        for (Places p : s.places) for (Places.Pad pad : p.pads) {
            if (pad.gate) continue;
            if (Math.abs(pad.x - cp.getMiddleBlockX()) > 64 || Math.abs(pad.z - cp.getMiddleBlockZ()) > 64) continue;
            Plan plan = plan(s, level, p, pad);
            if (plan == NONE) continue;
            if (plan.box().intersects(chunkBox)) build(level, plan, chunkBox);
            // Waystone: first candidate spot with open natural ground (spots are tried in the same order everywhere).
            for (int[] sp : plan.spots()) {
                if (s.hasWaystone("route:" + pad.road.name)) break;
                if ((sp[0] >> 4) == cp.x && (sp[1] >> 4) == cp.z && Waystones.placeAt(s, level, sp[0], sp[1], plan.facing(), "route:" + pad.road.name)) break;
            }
        }
    }

    /** The Center's world box once planned (grounding audit), or null. */
    public static BoundingBox boxOf(Places.Pad pad) { return pad.plan instanceof Plan p && p != NONE ? p.box() : null; }

    private static void build(WorldGenLevel level, Plan plan, BoundingBox chunkBox) {
        StructureTemplate t = level.getServer().getStructureManager().get(plan.id()).orElse(null);
        if (t == null) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BoundingBox b = plan.box();
        int floor = plan.origin().getY();
        int x0 = Math.max(b.minX(), chunkBox.minX()), x1 = Math.min(b.maxX(), chunkBox.maxX());
        int z0 = Math.max(b.minZ(), chunkBox.minZ()), z1 = Math.min(b.maxZ(), chunkBox.maxZ());
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            // Clear trees and plants out of the way, then give the building a foundation down to the ground.
            for (int y = floor; y <= b.maxY() + 6; y++) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || RoadDecorator.isClutter(st)) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
            }
            for (int y = floor - 1; y >= floor - 12; y--) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (!st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced()) break;
                level.setBlock(m, (y == floor - 1 ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState(), 2);
            }
        }
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(plan.rotation()).setBoundingBox(chunkBox)
                .addProcessor(JigsawReplacementProcessor.INSTANCE);
        t.placeInWorld(level, plan.origin(), plan.origin(), settings, RandomSource.create(plan.origin().asLong()), 2);
    }

    private static Plan plan(CobbleRegionsState s, WorldGenLevel level, Places places, Places.Pad pad) {
        Object o = pad.plan;
        if (o instanceof Plan p) return p;
        synchronized (pad) {
            if (pad.plan instanceof Plan p) return p;
            Plan p;
            try {
                p = makePlan(level, places, pad);
            } catch (Exception e) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: could not plan the route Pokemon Center: {}", pad.road.name, e.toString());
                p = NONE;
            }
            pad.plan = p;
            return p;
        }
    }

    private static Plan makePlan(WorldGenLevel level, Places places, Places.Pad pad) {
        ServerLevel sl = level.getLevel();
        var gen = sl.getChunkSource().getGenerator();
        var rs = sl.getChunkSource().randomState();
        int cx = (int) Math.floor(pad.x), cz = (int) Math.floor(pad.z);
        int top = gen.getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1;
        Holder<Biome> biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(cx), QuartPos.fromBlock(top), QuartPos.fromBlock(cz), rs.sampler());
        var mgr = level.getServer().getStructureManager();
        ResourceLocation id = null;
        StructureTemplate t = null;
        for (ResourceLocation cand : new ResourceLocation[]{templateFor(biome), ResourceLocation.fromNamespaceAndPath("cobblemon", "village_plains/village_plains_pokecenter"),
                ResourceLocation.fromNamespaceAndPath("bca", "default/one_off/pokecenter")}) {
            Optional<StructureTemplate> ot = mgr.get(cand);
            if (ot.isPresent() && ot.get().getSize().getX() > 0) { id = cand; t = ot.get(); break; }
        }
        if (t == null) return NONE;

        // The template's front: its jigsaw connector (where a village street would attach), else north.
        Direction front = Direction.NORTH;
        BlockPos jig = null;
        var size = t.getSize();
        for (var info : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW)) {
            Direction f = info.state().getValue(JigsawBlock.ORIENTATION).front();
            if (f.getAxis().isVertical()) continue;
            BlockPos q = info.pos();
            boolean onEdge = (f == Direction.NORTH && q.getZ() == 0) || (f == Direction.SOUTH && q.getZ() == size.getZ() - 1)
                    || (f == Direction.WEST && q.getX() == 0) || (f == Direction.EAST && q.getX() == size.getX() - 1);
            if (onEdge || jig == null) { front = f; jig = q; if (onEdge) break; }
        }
        double[] q = pad.road.at(pad.s);
        double tx = q[3] * pad.side, tz = -q[2] * pad.side; // from the pad towards the road
        Direction toward = Direction.getNearest(tx, 0, tz);
        Rotation rot = Rotation.NONE;
        for (Rotation r : Rotation.values()) if (r.rotate(front) == toward) { rot = r; break; }

        StructurePlaceSettings st = new StructurePlaceSettings().setRotation(rot);
        BoundingBox b0 = t.getBoundingBox(st, BlockPos.ZERO);
        int jy = jig == null ? 0 : jig.getY();
        // The Center's floor one block above the pad's top grass (the door, standing on the floor, two above). Templates differ
        // (some have a dirt layer under the floor, some not), so the jigsaw's level alone sank some Centers by a block.
        int doorY = Integer.MAX_VALUE;
        for (net.minecraft.world.level.block.Block d : net.minecraft.core.registries.BuiltInRegistries.BLOCK)
            if (d instanceof net.minecraft.world.level.block.DoorBlock)
                for (var info : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), d)) doorY = Math.min(doorY, info.pos().getY());
        int baseY = doorY != Integer.MAX_VALUE ? top + 2 - doorY : top + 1 - jy; // floor block at top + 1, the door standing on it
        // The entrance floor, not the lowest door: a Center with a basement (COBBLEVERSE's, doors on both levels) stood by
        // its cellar door and so its real floor 4 blocks high (H-01).
        dev.cobbleregions.world.StructureReference.Floor entrance = dev.cobbleregions.world.StructureReference.templateFloor(id, mgr);
        if (entrance != null) { baseY = top + 1 - entrance.y(); doorY = entrance.y() + 1; }
        BlockPos origin = new BlockPos(cx - (b0.minX() + b0.maxX()) / 2, baseY, cz - (b0.minZ() + b0.maxZ()) / 2);
        BoundingBox box = t.getBoundingBox(st, origin);

        // Waystone: two blocks out from the door towards the road, three to the side.
        BlockPos door = jig == null ? new BlockPos((box.minX() + box.maxX()) / 2, top, (box.minZ() + box.maxZ()) / 2).relative(toward, Math.max(box.getXSpan(), box.getZSpan()) / 2)
                : StructureTemplate.calculateRelativePosition(st, jig).offset(origin);
        Direction sideways = toward.getClockWise();
        java.util.List<int[]> spots = new java.util.ArrayList<>();
        for (int out : new int[]{2, 3, 1, 4}) for (int side : new int[]{3, -3, 4, -4, 2, -2, 5, -5}) {
            BlockPos w = door.relative(toward, out).relative(sideways, side);
            if (!box.isInside(new BlockPos(w.getX(), box.minY(), w.getZ()))) spots.add(new int[]{w.getX(), w.getZ()});
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: Pokemon Center {} at {} {} {} facing {} (pad top {}, door sill y {} in the template)", pad.road.name, id, origin.getX(), origin.getY(), origin.getZ(), toward.getName(), top, doorY);
        return new Plan(id, rot, origin, box, spots.toArray(new int[0][]), toward.getName());
    }

    /** Cobblemon's village Pokemon Center that suits the biome. */
    static ResourceLocation templateFor(Holder<Biome> biome) {
        String b = biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        String v;
        if (has(b, "badlands", "mesa", "bryce")) v = "villages/badlands/pokecenter";
        else if (has(b, "bamboo")) v = "villages/bamboo/pokecenter";
        else if (has(b, "cherry", "sakura", "blossom")) v = "villages/cherry/pokecenter";
        else if (has(b, "dark_forest", "dark")) v = "villages/dark_forest/pokecenter";
        else if (has(b, "mushroom")) v = "villages/mushroom/pokecenter";
        else if (has(b, "swamp", "mangrove", "marsh", "bog")) v = "villages/swamp/pokecenter";
        else if (has(b, "jungle", "rainforest", "tropic")) v = "villages/jungle/pokecenter";
        else if (has(b, "desert", "dune", "sand", "oasis")) v = "village_desert/village_desert_pokecenter";
        else if (has(b, "savanna", "shrub", "steppe")) v = "village_savanna/village_savanna_pokecenter";
        else if (has(b, "snow", "frozen", "ice", "glacial", "tundra", "wintry")) v = "village_snowy/village_snowy_pokecenter";
        else if (has(b, "old_growth", "giant", "redwood")) v = "villages/giant_taiga/pokecenter";
        else if (has(b, "taiga", "spruce", "pine", "boreal")) v = "village_taiga/village_taiga_pokecenter";
        else if (has(b, "peak", "mountain", "slope", "alpine", "highland", "stony", "crag", "cliff")) v = "villages/mountains/pokecenter";
        else if (has(b, "birch")) v = "villages/birch/pokecenter";
        else if (has(b, "forest", "wood", "grove", "orchard")) v = "villages/oak/pokecenter";
        else v = "village_plains/village_plains_pokecenter";
        return ResourceLocation.fromNamespaceAndPath("cobblemon", v);
    }

    private static boolean has(String s, String... w) { for (String x : w) if (s.contains(x)) return true; return false; }
}
