package dev.cobbleregions.mixin;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** New worlds spawn on the landmass marked "spawn": true instead of in the middle of the ocean. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "setInitialSpawn", at = @At("TAIL"))
    private static void cobbleregions$spawn(ServerLevel level, ServerLevelData data, boolean bonusChest, boolean debug, CallbackInfo ci) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.spawn == null || debug) return;
        int x = s.spawn.getX(), z = s.spawn.getZ();
        // getChunk forces the chunk to generate fully, so the heightmap is real (Level#getHeight would return the floor).
        int y = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
        data.setSpawn(new BlockPos(x, y, z), 0f);
        CobbleRegions.LOG.info("[Cobble Regions] World spawn set to {} {} {}", x, y, z);
    }
}
