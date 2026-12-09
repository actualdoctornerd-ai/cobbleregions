package dev.cobbleregions.mixin;

import com.mojang.serialization.Dynamic;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.CobbleRegions.NewWorldPacks;
import net.minecraft.server.Main;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A dedicated server knows server.properties' level-type before it picks the datapacks: Main.loadOrCreateConfig runs
 * just before the packs are configured. For a new world (no level.dat yet) of the Cobble Regions type, this tells
 * PackOrderMixin to switch the region datapacks and Terralith on.
 */
@Mixin(Main.class)
public abstract class ServerMainMixin {
    @Inject(method = "loadOrCreateConfig", at = @At("HEAD"))
    private static void cobbleregions$noteWorldType(DedicatedServerProperties props, Dynamic<?> levelData, boolean safeMode,
                                                    PackRepository repo, CallbackInfoReturnable<WorldLoader.InitConfig> cir) {
        String levelType = ((SettingsAccessor) props).cobbleregions$properties().getProperty("level-type");
        boolean regions = levelData == null && NewWorldPacks.isRegionsLevelType(levelType);
        NewWorldPacks.setServerRegionsWorld(regions);
        if (regions) CobbleRegions.LOG.info("[Cobble Regions] New world with level-type {}: switching on its datapacks", levelType);
    }
}
