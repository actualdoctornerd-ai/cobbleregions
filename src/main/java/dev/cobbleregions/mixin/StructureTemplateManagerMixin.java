package dev.cobbleregions.mixin;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.gen.TemplateCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** CobbleRegions's own templates (cobbleregions:*) get vanilla stand-ins for blocks of mods that aren't installed (TemplateCompat). */
@Mixin(StructureTemplateManager.class)
public abstract class StructureTemplateManagerMixin {
    @Unique private static final ThreadLocal<ResourceLocation> cobbleregions$loading = new ThreadLocal<>();

    @Inject(method = "tryLoad", at = @At("HEAD"))
    private void cobbleregions$begin(ResourceLocation id, CallbackInfoReturnable<Optional<StructureTemplate>> cir) { cobbleregions$loading.set(id); }

    @Inject(method = "tryLoad", at = @At("RETURN"))
    private void cobbleregions$end(ResourceLocation id, CallbackInfoReturnable<Optional<StructureTemplate>> cir) {
        cobbleregions$loading.remove();
        cir.getReturnValue().ifPresent(t -> dev.cobbleregions.gen.CcsNpcs.remember(t, id)); // names the template in CcsNpcs' log
    }

    @Inject(method = "readStructure(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;", at = @At("HEAD"))
    private void cobbleregions$standIns(CompoundTag tag, CallbackInfoReturnable<StructureTemplate> cir) {
        ResourceLocation id = cobbleregions$loading.get();
        if (id != null && id.getNamespace().equals(CobbleRegions.MOD_ID)) TemplateCompat.prepare(tag, id.toString());
    }
}
