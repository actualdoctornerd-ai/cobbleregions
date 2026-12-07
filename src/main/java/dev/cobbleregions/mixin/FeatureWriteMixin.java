package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.FeatureGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A feature's leaves, logs and plants never go in a road's headroom ({@link FeatureGuard}). */
@Mixin(WorldGenRegion.class)
public abstract class FeatureWriteMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void cobbleregions$guard(BlockPos pos, BlockState state, int flags, int recursion, CallbackInfoReturnable<Boolean> cir) {
        if (FeatureGuard.deny(pos, state)) cir.setReturnValue(false);
    }
}
