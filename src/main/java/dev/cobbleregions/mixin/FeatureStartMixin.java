package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.FeatureGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Features that may not start where they are about to: the rules are {@link FeatureGuard#denyStart}. */
@Mixin(ConfiguredFeature.class)
public abstract class FeatureStartMixin {

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void cobbleregions$keepRoadsClear(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (FeatureGuard.denyStart(((ConfiguredFeature<?, ?>) (Object) this).feature(), generator, origin)) cir.setReturnValue(false);
    }
}
