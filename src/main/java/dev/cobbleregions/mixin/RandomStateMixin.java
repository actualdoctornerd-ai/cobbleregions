package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.HeightEstimator;
import dev.cobbleregions.gen.ShapeFunctions;
import dev.cobbleregions.gen.SkyIslandDensity;
import net.minecraft.world.level.levelgen.DensityFunction;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds sky islands to the overworld's final density. COBBLEVERSE writes final_density inline in its
 * noise settings (not as a registry entry), so it is wrapped here, after the router is built.
 */
@Mixin(RandomState.class)
public abstract class RandomStateMixin {
    @Shadow @Final @Mutable private NoiseRouter router;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void cobbleregions$skyIslands(NoiseGeneratorSettings settings, HolderGetter<NormalNoise.NoiseParameters> noises, long seed, CallbackInfo ci) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || settings != s.overworldNoiseSettings) return;
        NoiseRouter r = this.router;
        int minY = settings.noiseSettings().minY();
        // Only the world's real RandomState decides town levels and road grades; other mods sometimes build
        // throwaway RandomStates with other seeds, which would describe different terrain.
        if (seed == s.mask.seed) {
            // vanilla's cheese-cave noise, for the natural chambers round cave routes (prototype)
            dev.cobbleregions.world.Places.cheese = ((RandomState) (Object) this).getOrCreateNoise(net.minecraft.world.level.levelgen.Noises.CAVE_CHEESE);
            var estimator = new HeightEstimator(r.finalDensity(), settings.seaLevel(), minY, minY + settings.noiseSettings().height());
            for (var p : s.places) p.setEstimator(estimator);
            s.applyPendingMasks();
        } else {
            dev.cobbleregions.CobbleRegions.LOG.debug("[Cobble Regions] Ignoring a RandomState with seed {} for height estimates", seed);
        }
        DensityFunction withIslands = r.finalDensity();
        if (s.sky != null) withIslands = DensityFunctions.max(withIslands, DensityFunctions.interpolated(new SkyIslandDensity(s.sky)));
        if (!s.places.isEmpty()) {
            withIslands = DensityFunctions.add(DensityFunctions.mul(withIslands, new ShapeFunctions.Keep()), new ShapeFunctions.Target());
            withIslands = DensityFunctions.min(withIslands, new ShapeFunctions.Carve());
        }
        if (withIslands == r.finalDensity()) return;
        this.router = new NoiseRouter(r.barrierNoise(), r.fluidLevelFloodednessNoise(), r.fluidLevelSpreadNoise(), r.lavaNoise(),
                r.temperature(), r.vegetation(), r.continents(), r.erosion(), r.depth(), r.ridges(),
                r.initialDensityWithoutJaggedness(), withIslands, r.veinToggle(), r.veinRidged(), r.veinGap());
    }
}
