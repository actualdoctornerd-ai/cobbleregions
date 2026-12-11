package dev.cobbleregions.mixin;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Where a route, town, city or landmark pad is cut into a hillside, the open air of the cut can lie below the local
 * aquifer's water table, and the aquifer would flood it. Keep the air over shaped ground dry. CobbleRegions's own rivers and
 * lakes, the sea and cave routes are left alone. Priority above C2ME, which rewrites the aquifer.
 *
 * <p>Under a map lake's bed, any void (a vanilla cave below the basin) holds the lake's water from the start. Cave
 * features (dripstone, moss, clay pools) used to grow in that air, then the lake flowed in and left them floating, and
 * a clean-up pass after decoration cleared them. Now features and carvers see water there, as they do under the sea.
 */
@Mixin(value = Aquifer.NoiseBasedAquifer.class, priority = 1500)
public abstract class RoadAquiferMixin {

    @Inject(method = "computeSubstance", at = @At("HEAD"), cancellable = true)
    private void cobbleregions$dryRoads(DensityFunction.FunctionContext ctx, double substance, CallbackInfoReturnable<BlockState> cir) {
        if (substance > 0) return;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return;
        // a crater's pool, its underwater passage and the sea round it (Sootopolis)
        for (var pl : s.places) for (var cr : pl.craters)
            if (cr.flooded(ctx.blockX(), ctx.blockY(), ctx.blockZ())) { cir.setReturnValue(Blocks.WATER.defaultBlockState()); return; }
            else if (cr.near(ctx.blockX(), ctx.blockZ()) && cr.bore(ctx.blockX(), ctx.blockY(), ctx.blockZ()) == 2) { cir.setReturnValue(Blocks.CAVE_AIR.defaultBlockState()); return; }
        Column c = s.column(ctx.blockX(), ctx.blockZ());
        int grid = c.gridAt(ctx.blockX(), ctx.blockY(), ctx.blockZ());   // a map-drawn cave: its rooms dry, its pools full
        if (grid >= dev.cobbleregions.world.GridCave.AIR) {
            cir.setReturnValue((grid == dev.cobbleregions.world.GridCave.WATER ? Blocks.WATER : Blocks.CAVE_AIR).defaultBlockState());
            return;
        }
        // a natural chamber round a cave route stays dry (no aquifer water or lava pooled in it)
        if (c.hallStyle() != null && ctx.blockY() >= c.hallFloor() && ctx.blockY() < c.hallTop()) { cir.setReturnValue(Blocks.CAVE_AIR.defaultBlockState()); return; }
        // A cave route and the rock beside it stay dry from its floor up: the aquifer filled vanilla caves beside Mt. Moon's
        // east ramp at sea level, a lake hanging in the hillside where the route comes out (C-05, 09.14.41).
        if (c.tunnel() != null && c.tunnel().isCave() && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 8) {
            int f = (int) Math.floor(c.tunnelFloor()), y = ctx.blockY();
            if (y >= f - 1 && y <= f + 16) { cir.setReturnValue(Blocks.CAVE_AIR.defaultBlockState()); return; }
            // and a second cave route crossing near it (C-02: water stood in Underground Path 5-6's passage under Diglett's Cave)
            if (c.tunnel2() != null) {
                int f2 = (int) Math.floor(c.tunnel2Floor());
                if (y >= f2 - 1 && y <= f2 + 16) { cir.setReturnValue(Blocks.CAVE_AIR.defaultBlockState()); return; }
            }
        }
        // under a map lake's bed (not a river's, nor a lava crater's): water, at the lake's level and below
        if (c.hasWater() && c.river() == null && c.flatW() >= 0.5) {
            int y = ctx.blockY();
            if (y <= Math.floor(c.waterLevel()) && y <= Places.surfaceY(c.flatH())) {
                var pl = s.placesAt(ctx.blockX(), ctx.blockZ());
                var lk = pl == null ? null : pl.lakeAt(ctx.blockX(), ctx.blockZ());
                if (lk != null && !lk.crater) { cir.setReturnValue(Blocks.WATER.defaultBlockState()); return; }
            }
        }
        // Any ground CobbleRegions shapes: a route's cut, and a town's, city's or landmark pad's levelled ground and blend ring
        // (a city ring cut into a hill south of Saffron opened the hill's aquifer at y 95, which poured down a tower).
        boolean shaped = c.road() != null && c.roadEdge() <= Places.MAX_MARGIN + 1 || c.town() != null || c.flatW() >= 0.3;
        if (!shaped || c.flatW() <= 0 || c.hasWater()) return;
        if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 4) return;
        int top = c.onBridge() ? (int) c.deck() : Places.surfaceY(c.flatH());
        if (!c.onBridge() && top < 62) return; // ground below sea level (a coastal corridor's outer edge): the sea stays
        int y = ctx.blockY();
        if (y > top && y <= top + 48) cir.setReturnValue(Blocks.AIR.defaultBlockState());
    }
}
