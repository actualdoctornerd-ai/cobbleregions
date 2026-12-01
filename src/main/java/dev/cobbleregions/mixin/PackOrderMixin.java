package dev.cobbleregions.mixin;

import dev.cobbleregions.CobbleRegions;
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
import java.util.Locale;

/**
 * When a NEW world is created: switch Terralith on if it is installed (mod or datapack), and load it after
 * every other datapack so its terrain wins. COBBLEVERSE's main datapack carries a trimmed copy of Terralith's
 * terrain files that would otherwise replace Terralith's. Existing worlds keep their saved pack order.
 */
@Mixin(MinecraftServer.class)
public abstract class PackOrderMixin {
    @Inject(method = "configurePackRepository", at = @At("RETURN"), cancellable = true)
    private static void cobbleregions$terralithLast(PackRepository repo, WorldDataConfiguration in, boolean initMode, boolean safeMode,
                                               CallbackInfoReturnable<WorldDataConfiguration> cir) {
        if (!initMode || safeMode) return;
        CobbleRegionsConfig t = ConfigLoader.template();
        if (!t.enabled) return;
        // Datapacks the config asks for (e.g. COBBLEVERSE's optional region packs), matched by name.
        List<String> extra = repo.getAvailableIds().stream().filter(id -> t.enableDatapacks.stream()
                .anyMatch(w -> id.toLowerCase(Locale.ROOT).contains(w.toLowerCase(Locale.ROOT)))).toList();
        List<String> terralith = !t.requireTerralith ? List.of()
                : repo.getAvailableIds().stream().filter(id -> id.toLowerCase(Locale.ROOT).contains("terralith")).toList();
        if (extra.isEmpty() && terralith.isEmpty()) return; // a missing Terralith is reported when the world starts
        List<String> order = new ArrayList<>(repo.getSelectedIds());
        for (String id : extra) if (!order.contains(id)) order.add(id);
        order.removeAll(terralith);
        order.addAll(terralith);
        repo.setSelected(order);
        WorldDataConfiguration out = cir.getReturnValue();
        List<String> disabled = new ArrayList<>(out.dataPacks().getDisabled());
        disabled.removeAll(terralith);
        disabled.removeAll(extra);
        cir.setReturnValue(new WorldDataConfiguration(new DataPackConfig(new ArrayList<>(repo.getSelectedIds()), disabled), out.enabledFeatures()));
        if (!extra.isEmpty()) CobbleRegions.LOG.info("[Cobble Regions] New world: enabled datapacks {}", extra);
        if (!terralith.isEmpty()) CobbleRegions.LOG.info("[Cobble Regions] New world: Terralith pack(s) {} enabled and loaded last", terralith);
    }
}
