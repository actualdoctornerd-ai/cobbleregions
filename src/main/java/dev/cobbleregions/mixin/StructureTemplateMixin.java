package dev.cobbleregions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cobbleregions.gen.MerchantSwap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** Structure templates: COBBLEVERSE shopkeeper placeholders (PackWorkers); CCS townsfolk and staff (CcsNpcs); CCS shopkeepers become CobbleDollars merchants (MerchantSwap); one waystone per town (Waystones). */
@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin {
    @WrapOperation(method = "placeEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;createEntityIgnoreException(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;"))
    private Optional<Entity> cobbleregions$swapMerchant(ServerLevelAccessor level, CompoundTag tag, Operation<Optional<Entity>> original) {
        if (dev.cobbleregions.gen.PackWorkers.isPlaceholder(tag)) { // a COBBLEVERSE shopkeeper, from the installed pack or none
            CompoundTag w = dev.cobbleregions.gen.PackWorkers.resolve(level, tag);
            return w == null ? Optional.empty() : original.call(level, w);
        }
        CompoundTag t = dev.cobbleregions.gen.CcsNpcs.rewrite(level, tag); // CCS townsfolk out, nurses and clerks -> COBBLEVERSE staff
        if (t == null) return Optional.empty();
        t = MerchantSwap.rewrite(level, t);
        if (dev.cobbleregions.gen.NpcFilter.drop(t)) return Optional.empty(); // a Kanto story NPC in a CCS building reused elsewhere
        return original.call(level, t);
    }

    @Inject(method = "placeEntities", at = @At("HEAD"))
    private void cobbleregions$ccsBegin(CallbackInfo ci) { dev.cobbleregions.gen.CcsNpcs.begin(); }

    @Inject(method = "placeEntities", at = @At("RETURN"))
    private void cobbleregions$ccsEnd(CallbackInfo ci) { dev.cobbleregions.gen.CcsNpcs.end((StructureTemplate) (Object) this); }

    /** Waystones a template would place in a town but outside its Pokemon Center are left out (see Waystones.filterTemplate). */
    @WrapOperation(method = "placeInWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;processBlockInfos(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;)Ljava/util/List;"))
    private List<StructureTemplate.StructureBlockInfo> cobbleregions$oneTownWaystone(ServerLevelAccessor level, BlockPos offset, BlockPos pos, StructurePlaceSettings settings,
                                                                             List<StructureTemplate.StructureBlockInfo> infos,
                                                                             Operation<List<StructureTemplate.StructureBlockInfo>> original) {
        List<StructureTemplate.StructureBlockInfo> out = dev.cobbleregions.gen.Waystones.filterTemplate(level, original.call(level, offset, pos, settings, infos));
        // In a natural cave's grotto (C-04) a ruin's own air would cut its whole box out of the rock, up through the
        // grotto's roof to the sky (a frozen altar in Ice Path): there the rock stays where the template has air.
        var s = dev.cobbleregions.world.CobbleRegionsState.get();
        var pl = s == null ? null : s.placesAt(offset.getX(), offset.getZ());
        if (pl != null && pl.nearGrotto(offset.getX(), offset.getZ(), 48)) {
            out = new java.util.ArrayList<>(out);
            out.removeIf(i -> i.state().isAir());
        }
        return out;
    }
}
