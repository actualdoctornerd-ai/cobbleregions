package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.SurfacePaint;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paints roads, ground, water and caves right after the surface is built, before trees and plants ({@link SurfacePaint}). */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class SurfacePaintMixin {

    @Inject(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V",
            at = @At("TAIL"))
    private void cobbleregions$paint(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk, CallbackInfo ci) {
        if (!CobbleRegionsState.isOverworld(this)) return;
        NoiseBasedChunkGenerator gen = (NoiseBasedChunkGenerator) (Object) this;
        SurfacePaint.paint(chunk, gen.getSeaLevel(), (bx, by, bz) -> gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(bx), QuartPos.fromBlock(by), QuartPos.fromBlock(bz), randomState.sampler()));
    }
}
