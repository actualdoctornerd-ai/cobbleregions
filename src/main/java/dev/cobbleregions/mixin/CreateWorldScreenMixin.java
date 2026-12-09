package dev.cobbleregions.mixin;

import com.mojang.datafixers.util.Pair;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.CobbleRegions.NewWorldPacks;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Consumer;

/**
 * The client's Create World screen loads its datapacks before World Type is chosen. When World Type changes to
 * "Cobble Regions", this switches on the config's datapacks (COBBLEVERSE's region packs) and Terralith, loaded last;
 * when it changes away, it switches off the packs it added. Both go through vanilla's own data-pack reload (the one the
 * Data Packs button uses), so the screen's pack list and the world made from it agree. A Default world stays plain,
 * and packs the player picks by hand in Data Packs are kept.
 */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Shadow @Final WorldCreationUiState uiState;

    @Shadow
    private Pair<Path, PackRepository> getDataPackSelectionSettings(WorldDataConfiguration config) { throw new AssertionError(); }

    @Shadow
    private void tryApplyNewDataPacks(PackRepository repo, boolean confirmExperimental, Consumer<WorldDataConfiguration> onFail) { throw new AssertionError(); }

    /** Whether the screen's packs are set up for a Cobble Regions world. */
    @Unique private boolean cobbleregions$packsOn;
    /** The packs this screen switched on for Cobble Regions, switched off again if World Type changes away. */
    @Unique private List<String> cobbleregions$added = List.of();
    @Unique private boolean cobbleregions$queued;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void cobbleregions$watchWorldType(Minecraft mc, Screen last, WorldCreationContext context, Optional<ResourceKey<WorldPreset>> preset,
                                              OptionalLong seed, CallbackInfo ci) {
        // A fresh screen starts on Default. Re-Create of a Cobble Regions world starts with its own packs already on.
        cobbleregions$packsOn = cobbleregions$isRegions();
        if (cobbleregions$packsOn) {
            CobbleRegionsConfig t = ConfigLoader.template();
            cobbleregions$added = NewWorldPacks.ours(context.dataConfiguration().dataPacks().getEnabled(), t.enableDatapacks, t.requireTerralith);
        }
        uiState.addListener(state -> cobbleregions$onChanged());
    }

    @Unique
    private boolean cobbleregions$isRegions() {
        Holder<WorldPreset> preset = uiState.getWorldType().preset();
        return preset != null && preset.is(ResourceLocation.parse(NewWorldPacks.PRESET));
    }

    @Unique
    private void cobbleregions$onChanged() {
        if (cobbleregions$queued || cobbleregions$isRegions() == cobbleregions$packsOn) return;
        // Run after the World Type button's click has finished: the reload swaps screens.
        cobbleregions$queued = true;
        Minecraft.getInstance().tell(() -> {
            cobbleregions$queued = false;
            cobbleregions$swapPacks();
        });
    }

    @Unique
    private void cobbleregions$swapPacks() {
        boolean want = cobbleregions$isRegions();
        if (want == cobbleregions$packsOn) return;
        WorldDataConfiguration current = uiState.getSettings().dataConfiguration();
        Pair<Path, PackRepository> selection = getDataPackSelectionSettings(current);
        if (selection == null) return;
        PackRepository repo = selection.getSecond();
        List<String> before = List.copyOf(current.dataPacks().getEnabled());
        List<String> after;
        if (want) {
            CobbleRegionsConfig t = ConfigLoader.template();
            after = t.enabled ? NewWorldPacks.withRegions(before, repo.getAvailableIds(), t.enableDatapacks, t.requireTerralith) : before;
            cobbleregions$added = NewWorldPacks.added(before, after);
        } else {
            after = NewWorldPacks.withoutRegions(before, cobbleregions$added);
            cobbleregions$added = List.of();
        }
        cobbleregions$packsOn = want;
        if (after.equals(before)) return;
        repo.setSelected(after);
        CobbleRegions.LOG.info("[Cobble Regions] World type {}: datapacks {}", want ? "Cobble Regions" : "changed away from Cobble Regions", repo.getSelectedIds());
        Screen self = (Screen) (Object) this;
        tryApplyNewDataPacks(repo, false, config -> Minecraft.getInstance().setScreen(self));
    }
}
