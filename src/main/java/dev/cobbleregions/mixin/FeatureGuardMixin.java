package dev.cobbleregions.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cobbleregions.gen.FeatureGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;

/** Marks while a feature is placing, so {@link FeatureWriteMixin} can refuse its blocks in a road's headroom. */
@Mixin(ConfiguredFeature.class)
public abstract class FeatureGuardMixin {
    @WrapMethod(method = "place")
    private boolean cobbleregions$placing(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                          Operation<Boolean> original) {
        FeatureGuard.enter();
        try { return original.call(level, generator, random, origin); }
        finally { FeatureGuard.exit(); }
    }
}
