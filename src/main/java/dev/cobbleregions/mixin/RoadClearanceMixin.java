package dev.cobbleregions.mixin;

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
            Places.Column c = s.column(origin.getX(), origin.getZ());
            boolean infrastructure = c.road() != null && c.roadEdge() <= 12.0 || c.town() != null || c.flatW() >= 0.3;
            if (infrastructure && (c.flatW() <= 0 || origin.getY() >= Places.surfaceY(c.flatH()) - 12)) { cir.setReturnValue(false); return; }
            // nor at a cave mouth: a floating lake stood where the route east of Pewter comes out (09.14.41). A lake
            // spreads ~8 blocks from its origin, so the mouth, its cut and its approach keep 16 clear.
            var pl = s.placesAt(origin.getX(), origin.getZ());
            if (pl != null && pl.nearCaveMouth(origin.getX(), origin.getZ(), 16)) cir.setReturnValue(false);
            return;
        }
        if (!(f instanceof TreeFeature || f instanceof AbstractHugeMushroomFeature || f instanceof BlockBlobFeature || f instanceof BambooFeature)) {
            String n = f.getClass().getSimpleName();
            // Mod trees and plant patches: Cobblemon berry trees and apricorns, mints, herbs...
            if (!n.contains("Tree") && !n.contains("Apricorn") && !n.contains("Berry") && !n.contains("Mint") && !n.contains("Herb")
                    && !n.contains("Plant") && !n.contains("Flower") && !n.contains("Bush")) return;
        }
        if (!CobbleRegionsState.isOverworld(generator)) return;
        Places.Column c = s.column(origin.getX(), origin.getZ());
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
        if (pl != null) for (var pad : pl.pads)
            if (Math.hypot(origin.getX() - pad.x, origin.getZ() - pad.z) <= (pad.gate ? pad.radius : 13)) { cir.setReturnValue(false); return; }
    }
}
