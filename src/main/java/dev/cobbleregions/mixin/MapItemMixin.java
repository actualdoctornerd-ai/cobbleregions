package dev.cobbleregions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An explorer map's coastline comes straight from the region map (T-13). Minecraft draws it from the biome at 16,384
 * points, up to 16 blocks apart, on the server thread. Away from loaded chunks each one is worked out from scratch
 * (towns, roads, caves, climate), only to ask whether it is water.
 */
@Mixin(MapItem.class)
public abstract class MapItemMixin {
    @WrapOperation(method = "renderBiomePreviewMap", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private static Holder<Biome> cobbleregions$coastline(ServerLevel level, BlockPos pos, Operation<Holder<Biome>> original) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || !CobbleRegionsState.isOverworld(level.getChunkSource().getGenerator())) return original.call(level, pos);
        WorldMask.Sample m = s.mask.sample(pos.getX(), pos.getZ());
        if (m.isVanilla()) return original.call(level, pos);
        return level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(m.isLand() ? Biomes.PLAINS : Biomes.OCEAN);
    }
}
