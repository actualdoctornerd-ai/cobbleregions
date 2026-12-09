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

/**
 * CobbleRegions-built set pieces placed chunk by chunk (docs/research/poi-audit-2026-11.md, M5; templates from
 * prototypes/setpieces, packaged under data/cobbleregions/structure/setpieces/). The Mossdeep rocket and the Lavaridge hot
 * spring are ordinary landmarks on levelled pads (cobbleregions:rocket_gantry, cobbleregions:hot_spring); the pieces here
 * need more than one template, one class each:
 * <ul>
 * <li>{@link CableCar}: the Mt. Chimney cable car: base station at Lavaridge's edge, summit station high by the crater (both on
 * pads added once the terrain is known, {@link #planPads}), lattice pylons where the line would come within
 * {@link CableCar#CLEAR} blocks of the ground, two chain cables between the station bays and the pylon tops, and two
 * gondolas;</li>
 * <li>{@link SolarWalkway}: Sunyshore's solar walkway: straight modules beside the route into town, a stair down at each
 * end, every pillar and stair carried down to the ground;</li>
 * <li>{@link GlitterLighthouse}: Olivine's Glitter Lighthouse in place of the harbour's generic lighthouse
 * (gen/PortDecorator).</li>
 * </ul>
 * This class keeps what they share (template boxes and placing, filling down, clearing plants), the per-chunk entry
 * point and the grounding audit's sites. Every plan is worked out from the places and the natural-terrain estimate
 * only, so each chunk agrees.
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

    /** Fills from y down (air, water, plants, foliage) until solid ground, at most depth blocks. */
    static void fillDown(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState with, int depth) {
        for (int yy = y; yy > y - depth; yy--) {
            m.set(x, yy, z);
            if (Ground.solid(level.getBlockState(m))) return;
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
            CableCar.Cable c = CableCar.CABLES.get(p);
            if (c != null) try { c.build(level, chunkBox); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] cable car failed in chunk {}: {}", cp, e.toString()); }
            SolarWalkway.Walk w = SolarWalkway.walk(p);
            if (w != null) try { w.build(level, chunkBox); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] walkway failed in chunk {}: {}", cp, e.toString()); }
        }
    }

    public static List<CheckSite> checkSites(CobbleRegionsState s) {
        List<CheckSite> out = new ArrayList<>();
        for (Places p : s.places) {
            CableCar.Cable c = CableCar.CABLES.get(p);
            if (c != null) {
                out.add(site("Mt. Chimney cable car base station", "set piece", c.baseBox));
                out.add(site("Mt. Chimney cable car summit station", "set piece", c.summitBox));
                for (int i = 0; i < c.pylons.size(); i++) out.add(site("Mt. Chimney cable car pylon " + (i + 1), "set piece", c.pylons.get(i)));
            }
            SolarWalkway.Walk w = SolarWalkway.walk(p);
            if (w != null) for (int i = 0; i < w.modules.size(); i++) out.add(site("Sunyshore solar walkway module " + (i + 1), "set piece", w.modules.get(i).box()));
            if (w != null) for (int i = 0; i < w.houses.size(); i++) out.add(site("Sunyshore solar house " + (i + 1), "set piece", w.houses.get(i).box(w.lvl)));
            if (w != null) for (SolarWalkway.Terrace t : w.terraces) {   // judged from its base on the street: the body is solid down to the ground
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

    // ------------------------------------------------------------------------------------ the pieces' entry points

    /** See {@link CableCar#planPads}. */
    public static boolean planPads(Places p) { return CableCar.planPads(p); }

    /** Port -> the Glitter Lighthouse's plan (see {@link GlitterLighthouse#GLITTERS}). */
    static final Map<Port, int[]> GLITTERS = GlitterLighthouse.GLITTERS;

    /** True for the ports whose lighthouse is the Glitter Lighthouse (Olivine). */
    public static boolean glitter(Port port) { return GlitterLighthouse.glitter(port); }

    /** See {@link GlitterLighthouse#planGlitter}. */
    public static int[] planGlitter(WorldGenLevel level, Port port, int[] light) { return GlitterLighthouse.planGlitter(level, port, light); }

    /** See {@link GlitterLighthouse#buildGlitter}. */
    public static void buildGlitter(WorldGenLevel level, Port port, int[] light, ChunkPos cp) { GlitterLighthouse.buildGlitter(level, port, light, cp); }
}
