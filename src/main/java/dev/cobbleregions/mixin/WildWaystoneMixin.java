package dev.cobbleregions.mixin;

import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops the Waystones mod from scattering random "wild" waystones over a CobbleRegions overworld. Those come from
 * Waystones' worldgen feature (every style is a {@code net.blay09.mods.waystones.worldgen.WaystoneFeature}),
 * which is matched by class name so CobbleRegions still loads without Waystones. CobbleRegions's own town and
 * Pokemon Center waystones are set as plain blocks and never go through that feature.
 */
@Mixin(ConfiguredFeature.class)
public abstract class WildWaystoneMixin {

    private static final String WAYSTONE_FEATURE = "net.blay09.mods.waystones.worldgen.WaystoneFeature";

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void cobbleregions$noWildWaystones(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                          CallbackInfoReturnable<Boolean> cir) {
        if (!CobbleRegionsState.isOverworld(generator)) return;
        for (Class<?> c = ((ConfiguredFeature<?, ?>) (Object) this).feature().getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().equals(WAYSTONE_FEATURE)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
