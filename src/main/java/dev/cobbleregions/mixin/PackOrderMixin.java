package dev.cobbleregions.mixin;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.CobbleRegions.NewWorldPacks;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * When a dedicated server makes a NEW Cobble Regions world (level-type cobbleregions:cobble_regions, seen by
 * ServerMainMixin before the packs are picked), or the Create World screen opens on that type (CreateWorldScreenMixin): switch on the config's datapacks (COBBLEVERSE's region packs) and
 * Terralith if installed, and load Terralith after every other datapack so its terrain wins. COBBLEVERSE's main
 * datapack carries a trimmed copy of Terralith's terrain files that would otherwise replace Terralith's. Worlds of any
 * other type, and existing worlds (their packs are in level.dat), are left alone. A later change of
 * World Type on that screen is CreateWorldScreenMixin's.
 */
@Mixin(MinecraftServer.class)
public abstract class PackOrderMixin {
    @Inject(method = "configurePackRepository", at = @At("RETURN"), cancellable = true)
    private static void cobbleregions$terralithLast(PackRepository repo, WorldDataConfiguration in, boolean initMode, boolean safeMode,
                                               CallbackInfoReturnable<WorldDataConfiguration> cir) {
        boolean regionsWorld = NewWorldPacks.takeNewRegionsWorld();
        if (!regionsWorld || !initMode || safeMode) return;
        CobbleRegionsConfig t = ConfigLoader.template();
        if (!t.enabled) return;
        List<String> before = List.copyOf(repo.getSelectedIds());
        List<String> order = NewWorldPacks.withRegions(before, repo.getAvailableIds(), t.enableDatapacks, t.requireTerralith);
        if (order.equals(before)) return; // a missing Terralith is reported when the world starts
        repo.setSelected(order);
        NewWorldPacks.setLastAdded(NewWorldPacks.added(before, order));
        WorldDataConfiguration out = cir.getReturnValue();
        List<String> disabled = new ArrayList<>(out.dataPacks().getDisabled());
        disabled.removeAll(order);
        cir.setReturnValue(new WorldDataConfiguration(new DataPackConfig(new ArrayList<>(repo.getSelectedIds()), disabled), out.enabledFeatures()));
        CobbleRegions.LOG.info("[Cobble Regions] New Cobble Regions world: datapacks {} (Terralith loaded last)", repo.getSelectedIds());
    }
}
