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
            if (pl != null && pl.nearCaveRoute(origin, 16, 20, 30)) cir.setReturnValue(false);   // nor in a cave route (C-02)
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
            boolean deny = pl != null && (template ? pl.nearCaveRoute(origin, 26, 48, 24) : pl.nearCaveRoute(origin, 24, 28, 36));
            if (Boolean.getBoolean("cobbleregions.featureLog")) {   // dev: each geode/dungeon start and the cave route near it
                double[] r = pl == null ? null : pl.nearestCaveRoute(origin.getX(), origin.getZ(), 48);
                dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] feature {} at {}: places {}, route {}, denied {}", f.getClass().getSimpleName(),
                        origin.toShortString(), pl != null, r == null ? "-" : java.util.Arrays.toString(r), deny);
            }
            if (deny) cir.setReturnValue(false);
            return;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.VegetationPatchFeature) {
            // C-02: lush caves' clay pools (water over a clay bowl, radius up to 7) landed on Lake Acuity's entrance floor:
            // standing water in the corridor. None starts within its reach of a cave route's corridor; nor do the cave
            // decoration's floor patches (pools, rubble, crystal, sculk, magma, ice, moss: radius up to 8). Ceiling
            // patches start at the roof, above this band, and may hang over a route.
            if (!CobbleRegionsState.isOverworld(generator)) return;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveRoute(origin, 14, 6, 8)) cir.setReturnValue(false);
            return;
        }
        if (f instanceof net.minecraft.world.level.levelgen.feature.BlockColumnFeature) {
            // cave vines hang from the roof (up to ~25 long): none over a cave route's walkway
            if (!CobbleRegionsState.isOverworld(generator)) return;
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveRoute(origin, 3, 0, 40)) cir.setReturnValue(false);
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
            if (pl != null && pl.nearCaveRoute(origin, single ? 3 : 20, single ? 4 : 30, single ? 18 : 44)) cir.setReturnValue(false);
            return;
        }
        if (!(f instanceof TreeFeature || f instanceof AbstractHugeMushroomFeature || f instanceof BlockBlobFeature || f instanceof BambooFeature)) {
            String n = f.getClass().getSimpleName();
            // Mod trees and plant patches: Cobblemon berry trees and apricorns, mints, herbs...
            if (!n.contains("Tree") && !n.contains("Apricorn") && !n.contains("Berry") && !n.contains("Mint") && !n.contains("Herb")
                    && !n.contains("Plant") && !n.contains("Flower") && !n.contains("Bush")) return;
        }
        if (CobbleRegionsState.isOverworld(generator) && (s.noTreeZone(origin.getX(), origin.getZ()) || s.treeOnCaveRoute(origin))) cir.setReturnValue(false);
    }

    /** Whether a feature hollows rock or pastes a structure template, matched by behaviour in its class name and package
     *  (vanilla's and mods' fossils, Cobblemon's `world.feature.structure.CobblemonFeature`, modded geodes and dungeons). */
    private static boolean placesTemplate(Feature<?> f) {
        String n = f.getClass().getName().toLowerCase(java.util.Locale.ROOT);
        return f instanceof net.minecraft.world.level.levelgen.feature.FossilFeature || n.contains(".structure.") || n.contains("structure") && n.contains("feature") || n.contains("template")
                || n.contains("fossil") || n.contains("geode") || n.contains("dungeon") || n.contains("monsterroom");
    }
}
