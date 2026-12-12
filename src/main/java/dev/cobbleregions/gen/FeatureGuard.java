package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.BambooFeature;
import net.minecraft.world.level.levelgen.feature.BlockBlobFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;

/**
 * Where a feature (a tree, plant patch, lake, geode...) may not start ({@link #denyStart}), and what it may not write,
 * whichever chunk it starts in:
 * <ul>
 *   <li>leaves, logs or plants in a road's headroom. A neighbour's tree crown used to reach over a road after that
 *       road's chunk was finished, so the road was cleared again over an 8-block ring outside its own chunk;</li>
 *   <li>air or fluid in the rock shell over one of our caves ({@link ShapeFunctions#roofShell}). A feature opened
 *       Mt. Moon's route after the terrain had rock over it, so holes were plugged after the surface and again after
 *       each chunk's features, over the 3x3 chunks round it (the old HoleCover).</li>
 *   <li>water or lava in a cave route's dry band ({@link ShapeFunctions#routeDry}): it ran down the passage (C-33).</li>
 *   <li>anything in a road's own top block ({@link #roadTop}).</li>
 * </ul>
 */
public final class FeatureGuard {
    private FeatureGuard() {}

    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    public static void enter() { DEPTH.get()[0]++; }
    public static void exit() { DEPTH.get()[0]--; }

    /**
     * R-09: a road's own top block, as {@link RoadPaint} painted it. Features took it
     * away on Victory Road's mountain roads (a simple block of air, Terralith's powder snow), leaving bare dirt in
     * shattered patches. The road decorator runs after features and is not one, so it still sets its own blocks.
     */
    private static boolean roadTop(BlockPos p) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return false;
        Column c = s.column(p.getX(), p.getZ());
        if (c.road() == null || c.roadEdge() > 2.5 || c.onBridge() || c.town() != null) return false;
        if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel())) return false;
        return p.getY() == Places.surfaceY(c.flatH());
    }

    /** Whether a feature that is placing now may not set this block. */
    public static boolean deny(BlockPos p, BlockState st) {
        if (DEPTH.get()[0] <= 0) return false;
        if (roadTop(p)) return true;
        boolean hollow = st.isAir() || !st.getFluidState().isEmpty();
        if (!hollow && !st.is(BlockTags.LOGS) && !Ground.clutter(st)) return false;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return false;
        Column c = s.column(p.getX(), p.getZ());
        if (hollow) return c != Column.NONE && (ShapeFunctions.roofShell(c, p.getY()) || c.gridAt(p.getX(), p.getY(), p.getZ()) != dev.cobbleregions.world.GridCave.NATURAL
                || !st.getFluidState().isEmpty() && ShapeFunctions.routeDry(c, p.getY()));   // C-33: no water or lava to run down a passage
        if (!RoadDecorator.roadHere(c, 1.0)) return false;
        int top = c.onBridge() ? (int) c.deck() : Places.surfaceY(c.flatH());
        return p.getY() > top && p.getY() <= top + RoadDecorator.HEADROOM;
    }

    /**
     * Whether a feature may not start at origin: trees, huge mushrooms, boulders and bamboo on or right beside a road, or
     * in or before a cave mouth; lakes and springs on roads, towns and cave mouths; rock-hollowing and template features,
     * clay pools, cave vines and dripstone near a cave route. (Plants, snow and overhanging leaves are cleared afterwards
     * by {@link RoadDecorator}.) Mod trees, e.g. Cobblemon's apricorn trees, are matched by class name. Hooked in by
     * FeatureStartMixin.
     */
    public static boolean denyStart(Feature<?> f, ChunkGenerator generator, BlockPos origin) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return false;
        if (f instanceof net.minecraft.world.level.levelgen.feature.LakeFeature || f instanceof SpringFeature) {
            // Water/lava lakes and surface springs are placed after the shaped ground. They used to sink a hole in a route
            // or pour across a city approach even though the terrain and road had already been made continuous.
            if (!CobbleRegionsState.isOverworld(generator)) return false;
            Column c = s.column(origin.getX(), origin.getZ());
            boolean infrastructure = c.road() != null && c.roadEdge() <= 12.0 || c.town() != null || c.flatW() >= 0.3;
            if (infrastructure && (c.flatW() <= 0 || origin.getY() >= Places.surfaceY(c.flatH()) - 12)) return true;
            // nor at a cave mouth: a floating lake stood where the route east of Pewter comes out (09.14.41). A lake
            // spreads ~8 blocks from its origin, so the mouth, its cut and its approach keep 16 clear.
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveMouth(origin.getX(), origin.getZ(), 16)) return true;
            if (pl != null && pl.nearCaveRoute(origin, 16, 20, 30)) return true;   // nor in a cave route (C-02)
            return false;
        }
        if (inGrid(s, f, origin)) return true;
        boolean template = placesTemplate(f);
        if (template || f instanceof net.minecraft.world.level.levelgen.feature.GeodeFeature || f instanceof net.minecraft.world.level.levelgen.feature.MonsterRoomFeature) {
            // C-02: features that hollow out rock. A geode's shell points lie up to 16 blocks from its origin and its
            // layers ~5 beyond them, a dungeon reaches ~5. Features that paste a structure template (Cobblemon's
            // habitats, ruins and fossils, vanilla fossils) bring their own air: Cobblemon's "exposed geode" looks for a
            // cave floor (stone with air over it), sinks 3 blocks and pastes a cut-open geode up to 27 wide, so it picked
            // the route's own floor and left a 7-8 deep calcite and amethyst pit in Lake Acuity's entrance. Their
            // templates are centred on the origin, up to 33 across (half-diagonal ~24) and 44 high, built upwards.
            if (!CobbleRegionsState.isOverworld(generator)) return false;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            boolean deny = pl != null && (template ? pl.nearCaveRoute(origin, 26, 48, 24) : pl.nearCaveRoute(origin, 24, 28, 36));
            if (Boolean.getBoolean("cobbleregions.featureLog")) {   // dev: each geode/dungeon start and the cave route near it
                double[] r = pl == null ? null : pl.nearestCaveRoute(origin.getX(), origin.getZ(), 48);
                dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] feature {} at {}: places {}, route {}, denied {}", f.getClass().getSimpleName(),
                        origin.toShortString(), pl != null, r == null ? "-" : java.util.Arrays.toString(r), deny);
            }
            return deny;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.VegetationPatchFeature) {
            // C-02: lush caves' clay pools (water over a clay bowl, radius up to 7) landed on Lake Acuity's entrance floor:
            // standing water in the corridor. None starts within its reach of a cave route's corridor; nor do the cave
            // decoration's floor patches (pools, rubble, crystal, sculk, magma, ice, moss: radius up to 8). Ceiling
            // patches start at the roof, above this band, and may hang over a route.
            if (!CobbleRegionsState.isOverworld(generator)) return false;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveRoute(origin, 14, 6, 8)) return true;
            return false;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.BlockColumnFeature) {
            // cave vines hang from the roof (up to ~25 long): none over a cave route's walkway
            if (!CobbleRegionsState.isOverworld(generator)) return false;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveRoute(origin, 3, 0, 40)) return true;
            return false;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.PointedDripstoneFeature || f instanceof net.minecraft.world.level.levelgen.feature.DripstoneClusterFeature
                || f instanceof net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature) {
            // C-03: no stalagmites or stalactites on a cave route's walkway or in its headroom. Vanilla's dripstone caves
            // still crossed the corridors (Lake Acuity's entrance, the Grand Underground's northern one) after the cave
            // biomes dropped their own dripstone. A cluster or large dripstone reaches up to ~19 blocks from its origin
            // and searches ~12-30 blocks up and down for its floor and ceiling, so none starts that near the corridor.
            if (!CobbleRegionsState.isOverworld(generator)) return false;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            boolean single = f instanceof net.minecraft.world.level.levelgen.feature.PointedDripstoneFeature;
            if (pl != null && pl.nearCaveRoute(origin, single ? 3 : 20, single ? 4 : 30, single ? 18 : 44)) return true;
            return false;
        }
        if (!(f instanceof TreeFeature || f instanceof AbstractHugeMushroomFeature || f instanceof BlockBlobFeature || f instanceof BambooFeature)) {
            String n = f.getClass().getSimpleName();
            // Mod trees and plant patches: Cobblemon berry trees and apricorns, mints, herbs...
            if (!n.contains("Tree") && !n.contains("Apricorn") && !n.contains("Berry") && !n.contains("Mint") && !n.contains("Herb")
                    && !n.contains("Plant") && !n.contains("Flower") && !n.contains("Bush")) return false;
        }
        if (CobbleRegionsState.isOverworld(generator) && (s.noTreeZone(origin.getX(), origin.getZ()) || s.treeOnCaveRoute(origin))) return true;
        return false;
    }

    /** C-31: in or near a map-drawn cave, no feature that hollows rock, pastes a template, or clutters its floors and tunnels. */
    private static boolean inGrid(CobbleRegionsState s, Feature<?> f, BlockPos p) {
        boolean big = placesTemplate(f) || f instanceof net.minecraft.world.level.levelgen.feature.GeodeFeature || f instanceof net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
        boolean clutter = f instanceof net.minecraft.world.level.levelgen.feature.VegetationPatchFeature || f instanceof net.minecraft.world.level.levelgen.feature.BlockColumnFeature
                || f instanceof net.minecraft.world.level.levelgen.feature.PointedDripstoneFeature || f instanceof net.minecraft.world.level.levelgen.feature.DripstoneClusterFeature
                || f instanceof net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature;
        if (!big && !clutter) return false;
        var pl = s.placesAt(p.getX(), p.getZ());
        if (pl == null || pl.grids.isEmpty()) return false;
        int r = big ? 24 : 8;
        for (var g : pl.grids) {
            if (!g.known() || p.getX() < g.x0 - r || p.getZ() < g.z0 - r || p.getX() > g.x0 + g.width() + r || p.getZ() > g.z0 + g.depth() + r) continue;
            if (!big) { if (g.at(p.getX(), p.getY(), p.getZ()) != dev.cobbleregions.world.GridCave.NATURAL) return true; }
            else if (g.touches(p.getX() - r, p.getY() - r, p.getZ() - r, p.getX() + r, p.getY() + r, p.getZ() + r, 0)) return true;
        }
        return false;
    }

    /** Whether a feature hollows rock or pastes a structure template, matched by behaviour in its class name and package
     *  (vanilla's and mods' fossils, Cobblemon's `world.feature.structure.CobblemonFeature`, modded geodes and dungeons). */
    private static boolean placesTemplate(Feature<?> f) {
        String n = f.getClass().getName().toLowerCase(java.util.Locale.ROOT);
        return f instanceof net.minecraft.world.level.levelgen.feature.FossilFeature || n.contains(".structure.") || n.contains("structure") && n.contains("feature") || n.contains("template")
                || n.contains("fossil") || n.contains("geode") || n.contains("dungeon") || n.contains("monsterroom");
    }
}
