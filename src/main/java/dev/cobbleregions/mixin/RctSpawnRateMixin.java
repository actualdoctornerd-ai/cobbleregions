package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.TownSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Radical Cobblemon Trainers (optional): its random spawner picks a spot with nextPos(player) and skips the attempt when
 * that is null. In open wilderness CobbleRegions returns null for part of the spots (TownSpawns.refuseTrainerSpot), so fewer
 * trainers spawn there; nothing is ever despawned. Does nothing if RCT isn't installed.
 */
@Pseudo
@Mixin(targets = "com.gitlab.srcmc.rctmod.api.service.TrainerSpawner", remap = false)
public abstract class RctSpawnRateMixin {
    @Inject(method = "nextPos", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void cobbleregions$fewerInWilderness(Player player, CallbackInfoReturnable<BlockPos> cir) {
        if (TownSpawns.refuseTrainerSpot(cir.getReturnValue())) cir.setReturnValue(null);
    }
}
