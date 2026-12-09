package dev.cobbleregions.mixin;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


/**
 * Chunk generation hooks: forced structures and the roadside bias (both in {@link dev.cobbleregions.gen.TownAssembly}),
 * route-side underground structures and the finishing passes after decoration.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {

    /** Explorer maps and /locate for a structure this mod places (a town's gym): where we put it (T-13). */
    @Inject(method = "findNearestMapStructure", at = @At("HEAD"), cancellable = true)
    private void cobbleregions$placedStructure(net.minecraft.server.level.ServerLevel level,
                                               net.minecraft.core.HolderSet<net.minecraft.world.level.levelgen.structure.Structure> structures,
                                               net.minecraft.core.BlockPos pos, int radius, boolean skipKnown,
                                               org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<com.mojang.datafixers.util.Pair<net.minecraft.core.BlockPos, net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure>>> cir) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || !CobbleRegionsState.isOverworld(this)) return;
        net.minecraft.core.BlockPos best = null;
        net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure> which = null;
        for (var h : structures) {
            var key = h.unwrapKey();
            if (key.isEmpty()) continue;
            net.minecraft.core.BlockPos at = s.placedNear(key.get().location(), pos);
            if (at != null && (best == null || at.distSqr(pos) < best.distSqr(pos))) { best = at; which = h; }
        }
        if (best != null) cir.setReturnValue(com.mojang.datafixers.util.Pair.of(best, which));
        // a search Minecraft does itself can hold the server up for minutes: say which one, so a freeze can be traced
        CobbleRegions.LOG.info("[Cobble Regions] Map search for {}: {}", structures.unwrapKey().map(k -> k.location().toString()).orElse(structures.size() + " structure(s)"),
                best != null ? "ours at " + best.getX() + " " + best.getZ() : "not one of ours; Minecraft searches " + radius + " chunks out");
    }

    /** Roadside bias: see {@link dev.cobbleregions.gen.TownAssembly#roadside}. */
    @Inject(method = "createStructures", at = @At("TAIL"))
    private void cobbleregions$roadside(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structureManager,
                                   ChunkAccess chunk, StructureTemplateManager templates, CallbackInfo ci) {
        dev.cobbleregions.gen.TownAssembly.roadside((ChunkGenerator) (Object) this, access, state, structureManager, chunk, templates);
    }

    /**
     * Underground counterpart of the roadside bias: chunks near a road, cave route or cavern get one extra roll per
     * dense structure set for its small underground members (buried ruins, cave dens, megaroids...), +25% of normal.
     * See UndergroundPois.
     */
    @Inject(method = "createStructures", at = @At("TAIL"))
    private void cobbleregions$routesideUnderground(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structureManager,
                                               ChunkAccess chunk, StructureTemplateManager templates, CallbackInfo ci) {
        if (CobbleRegionsState.get() == null || !CobbleRegionsState.isOverworld(this)) return;
        dev.cobbleregions.gen.UndergroundPois.boostStructures((ChunkGenerator) (Object) this, access, state, structureManager, chunk, templates);
    }

    /** After trees and plants: extra underground features near routes, then clear roads, add steps, bridge rails, signposts, lamps and rest stops. */
    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void cobbleregions$finishRoads(net.minecraft.world.level.WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager, CallbackInfo ci) {
        if (CobbleRegionsState.get() == null || !CobbleRegionsState.isOverworld(this)) return;
        try {
            dev.cobbleregions.gen.UndergroundPois.decorate(level, chunk, (ChunkGenerator) (Object) this);
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Route-side underground features failed in chunk {}", chunk.getPos(), e);
        }
        try { // big cities first: the Pokemon Center waystone and the routes' last stretch go on top of them
            dev.cobbleregions.gen.Cities.place(CobbleRegionsState.get(), level, chunk, structureManager);
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] City building failed in chunk {}", chunk.getPos(), e);
        }
        try { // a town's own tree wood (Lavender's pale oak)
            if (!CobbleRegionsState.get().places.isEmpty()) dev.cobbleregions.gen.TownWood.apply(level, chunk, CobbleRegionsState.get());
        } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Town wood failed in chunk {}", chunk.getPos(), e); }
        try {
            dev.cobbleregions.gen.RoadDecorator.decorate(level, chunk);
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Road finishing failed in chunk {}", chunk.getPos(), e);
        }
        try { dev.cobbleregions.gen.SeaRoutes.decorate(level, chunk); } catch (Exception e) { CobbleRegions.LOG.error("[Cobble Regions] Sea route markers failed in chunk {}", chunk.getPos(), e); }
    }

    @Inject(method = "createStructures", at = @At("TAIL"))
    private void cobbleregions$forced(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structureManager,
                                 ChunkAccess chunk, StructureTemplateManager templates, CallbackInfo ci) {
        dev.cobbleregions.gen.TownAssembly.forced((ChunkGenerator) (Object) this, access, state, structureManager, chunk, templates);
    }
}
