package dev.cobbleregions.mixin;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.BambooFeature;
import net.minecraft.world.level.levelgen.feature.BlockBlobFeature;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps trees, huge mushrooms, boulders and bamboo from starting on or right beside a road, or in or before a cave
 * mouth; and lakes and springs off roads, towns and cave mouths. (Plants, snow and overhanging leaves are cleared
 * afterwards by {@link dev.cobbleregions.gen.RoadDecorator}.) Mod trees, e.g. Cobblemon's apricorn trees, are matched
 * by class name.
 */
@Mixin(ConfiguredFeature.class)
public abstract class RoadClearanceMixin {

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void cobbleregions$keepRoadsClear(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                         CallbackInfoReturnable<Boolean> cir) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return;
        Feature<?> f = ((ConfiguredFeature<?, ?>) (Object) this).feature();
        if (f instanceof net.minecraft.world.level.levelgen.feature.LakeFeature || f instanceof SpringFeature) {
            // Water/lava lakes and surface springs are placed after the shaped ground. They used to sink a hole in a route
            // or pour across a city approach even though the terrain and road had already been made continuous.
            if (!CobbleRegionsState.isOverworld(generator)) return;
            Column c = s.column(origin.getX(), origin.getZ());
            boolean infrastructure = c.road() != null && c.roadEdge() <= 12.0 || c.town() != null || c.flatW() >= 0.3;
            if (infrastructure && (c.flatW() <= 0 || origin.getY() >= Places.surfaceY(c.flatH()) - 12)) { cir.setReturnValue(false); return; }
            // nor at a cave mouth: a floating lake stood where the route east of Pewter comes out (09.14.41). A lake
            // spreads ~8 blocks from its origin, so the mouth, its cut and its approach keep 16 clear.
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveMouth(origin.getX(), origin.getZ(), 16)) { cir.setReturnValue(false); return; }
            if (pl != null && nearCaveRoute(pl, origin, 16, 20, 30)) cir.setReturnValue(false);   // nor in a cave route (C-02)
            return;
        }
        boolean template = placesTemplate(f);
        if (template || f instanceof net.minecraft.world.level.levelgen.feature.GeodeFeature || f instanceof net.minecraft.world.level.levelgen.feature.MonsterRoomFeature) {
            // C-02: features that hollow out rock. A geode's shell points lie up to 16 blocks from its origin and its
            // layers ~5 beyond them, a dungeon reaches ~5. Features that paste a structure template (Cobblemon's
            // habitats, ruins and fossils, vanilla fossils) bring their own air: Cobblemon's "exposed geode" looks for a
            // cave floor (stone with air over it), sinks 3 blocks and pastes a cut-open geode up to 27 wide, so it picked
            // the route's own floor and left a 7-8 deep calcite and amethyst pit in Lake Acuity's entrance. Their
            // templates are centred on the origin, up to 33 across (half-diagonal ~24) and 44 high, built upwards.
            if (!CobbleRegionsState.isOverworld(generator)) return;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            boolean deny = pl != null && (template ? nearCaveRoute(pl, origin, 26, 48, 24) : nearCaveRoute(pl, origin, 24, 28, 36));
            if (Boolean.getBoolean("cobbleregions.featureLog")) {   // dev: each geode/dungeon start and the cave route near it
                double[] r = pl == null ? null : pl.nearestCaveRoute(origin.getX(), origin.getZ(), 48);
                dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] feature {} at {}: places {}, route {}, denied {}", f.getClass().getSimpleName(),
                        origin.toShortString(), pl != null, r == null ? "-" : java.util.Arrays.toString(r), deny);
            }
            if (deny) cir.setReturnValue(false);
            return;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.WaterloggedVegetationPatchFeature) {
            // C-02: lush caves' clay pools (water over a clay bowl, radius up to 7) landed on Lake Acuity's entrance floor:
            // standing water in the corridor. None starts within its reach (up to 7) of a cave route's corridor.
            if (!CobbleRegionsState.isOverworld(generator)) return;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && nearCaveRoute(pl, origin, 12, 6, 16)) cir.setReturnValue(false);
            return;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.PointedDripstoneFeature || f instanceof net.minecraft.world.level.levelgen.feature.DripstoneClusterFeature
                || f instanceof net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature) {
            // C-03: no stalagmites or stalactites on a cave route's walkway or in its headroom. Vanilla's dripstone caves
            // still crossed the corridors (Lake Acuity's entrance, the Grand Underground's northern one) after the cave
            // biomes dropped their own dripstone. A cluster or large dripstone reaches up to ~19 blocks from its origin
            // and searches ~12-30 blocks up and down for its floor and ceiling, so none starts that near the corridor.
            if (!CobbleRegionsState.isOverworld(generator)) return;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            boolean single = f instanceof net.minecraft.world.level.levelgen.feature.PointedDripstoneFeature;
            if (pl != null && nearCaveRoute(pl, origin, single ? 3 : 20, single ? 4 : 30, single ? 18 : 44)) cir.setReturnValue(false);
            return;
        }
        if (!(f instanceof TreeFeature || f instanceof AbstractHugeMushroomFeature || f instanceof BlockBlobFeature || f instanceof BambooFeature)) {
            String n = f.getClass().getSimpleName();
            // Mod trees and plant patches: Cobblemon berry trees and apricorns, mints, herbs...
            if (!n.contains("Tree") && !n.contains("Apricorn") && !n.contains("Berry") && !n.contains("Mint") && !n.contains("Herb")
                    && !n.contains("Plant") && !n.contains("Flower") && !n.contains("Bush")) return;
        }
        if (!CobbleRegionsState.isOverworld(generator)) return;
        Column c = s.column(origin.getX(), origin.getZ());
        if (c.road() != null && c.roadEdge() <= 3.0) { cir.setReturnValue(false); return; }
        if (!s.cities.isEmpty() && dev.cobbleregions.gen.Cities.blocksTree(s, origin.getX(), origin.getZ())) { cir.setReturnValue(false); return; }
        if (s.blocksTree(origin.getX(), origin.getZ())) { cir.setReturnValue(false); return; }
        // No tree (a pale oak with its creaking heart round Lavender, a cherry in Eterna) in a village's streets, plots or
        // houses, or close enough to push its trunk or leaves into them: the town's laid-out pieces plus 3 blocks.
        if (c.town() != null) {
            var boxes = s.townBoxes(c.town().name);
            if (boxes != null) for (int[] b : boxes)
                if (origin.getX() >= b[0] - 3 && origin.getX() <= b[2] + 3 && origin.getZ() >= b[1] - 3 && origin.getZ() <= b[3] + 3) { cir.setReturnValue(false); return; }
        }
        // Keep a clear yard (about 5 blocks) around each route Pokemon Center.
        var pl = s.placesAt(origin.getX(), origin.getZ());
        // and the level pad of a landmark (the Mossdeep rocket's, the Lavaridge hot spring's) with its inner blend ring
        if (pl != null && pl.nearLandPad(origin.getX(), origin.getZ(), 12)) { cir.setReturnValue(false); return; }
        // and every cave mouth's opening and the level approach in front of it (a tree's canopy reaches ~4 blocks)
        if (pl != null && pl.nearCaveMouth(origin.getX(), origin.getZ(), 4)) { cir.setReturnValue(false); return; }
        // nor anywhere on a cave route's floor that lies open to the sky: a spruce stood on the walkway 41 blocks into
        // Underground Path 5-6's open cut, past the mouth's cut (C-02)
        if (pl != null && nearCaveRoute(pl, origin, 4, 3, 12)) { cir.setReturnValue(false); return; }
        if (pl != null) for (var pad : pl.pads)
            if (Math.hypot(origin.getX() - pad.x, origin.getZ() - pad.z) <= (pad.gate ? pad.radius : 13)) { cir.setReturnValue(false); return; }
    }

    /** Whether a feature hollows rock or pastes a structure template, matched by behaviour in its class name and package
     *  (vanilla's and mods' fossils, Cobblemon's `world.feature.structure.CobblemonFeature`, modded geodes and dungeons). */
    private static boolean placesTemplate(Feature<?> f) {
        String n = f.getClass().getName().toLowerCase(java.util.Locale.ROOT);
        return f instanceof net.minecraft.world.level.levelgen.feature.FossilFeature || n.contains(".structure.") || n.contains("structure") && n.contains("feature") || n.contains("template")
                || n.contains("fossil") || n.contains("geode") || n.contains("dungeon") || n.contains("monsterroom");
    }

    /** Whether (origin) lies within `side` blocks beside a cave route's corridor and from `below` under its floor to
     *  `above` over it. */
    private static boolean nearCaveRoute(Places pl, BlockPos origin, double side, int below, int above) {
        double[] r = pl.nearestCaveRoute(origin.getX(), origin.getZ(), 48);
        if (r == null || r[0] >= r[2] + side) return false;
        double floor = Math.floor(r[1]);
        return origin.getY() >= floor - below && origin.getY() <= floor + above;
    }
}
