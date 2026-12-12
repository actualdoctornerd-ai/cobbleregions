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
        // the craters (Sootopolis) are part of the natural ground: towns, roads and cave mouths are planned on them
        var craters = dev.cobbleregions.gen.CraterDensity.all(s);
        DensityFunction natural = craters.isEmpty() ? r.finalDensity() : new dev.cobbleregions.gen.CraterDensity(r.finalDensity(), craters);
        // Only the world's real RandomState decides town levels and road grades; other mods sometimes build
        // throwaway RandomStates with other seeds, which would describe different terrain.
        if (seed == s.mask.seed) {
            // vanilla's cheese-cave noise, for the natural chambers of the caves (C-04)
            dev.cobbleregions.world.Places.cheese = ((RandomState) (Object) this).getOrCreateNoise(net.minecraft.world.level.levelgen.Noises.CAVE_CHEESE);
            // and the terrain without its caves, for what must not take a chasm's floor for the ground (C-33)
            DensityFunction terrain = craters.isEmpty() ? r.initialDensityWithoutJaggedness() : new dev.cobbleregions.gen.CraterDensity(r.initialDensityWithoutJaggedness(), craters);
            var estimator = new HeightEstimator(natural, terrain, settings.seaLevel(), minY, minY + settings.noiseSettings().height());
            if (CobbleRegionsState.dataDir != null) estimator.keepIn(new dev.cobbleregions.gen.HeightStore(
                    CobbleRegionsState.dataDir.resolve(dev.cobbleregions.gen.HeightStore.FILE), dev.cobbleregions.gen.HeightStore.fingerprint(seed, CobbleRegionsState.dataDir)));
            long t0 = System.nanoTime();
            s.places.parallelStream().forEach(p -> p.setEstimator(estimator));   // each region plans its own
            s.planRoutePads();   // R-05: needs the terrain, to pick the flattest site
            dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] Regions planned in {} ms", (System.nanoTime() - t0) / 1_000_000);
            s.profileRoadsAhead(estimator);
            if (Boolean.getBoolean("cobbleregions.logBridges")) for (var p : s.places) p.profileAllRoads();
            // debugging: -Dcobbleregions.dumpRoads=file writes every road's centre line and planned height (R-01 audit)
            String dump = System.getProperty("cobbleregions.dumpRoads", "");
            if (!dump.isEmpty()) {
                int[] box = null;
                String[] b = System.getProperty("cobbleregions.dumpBox", "").split(",");
                if (b.length == 4) box = new int[]{Integer.parseInt(b[0].strip()), Integer.parseInt(b[1].strip()), Integer.parseInt(b[2].strip()), Integer.parseInt(b[3].strip())};
                try (var w = java.nio.file.Files.newBufferedWriter(java.nio.file.Path.of(dump))) {
                    w.write("road,s,x,z,grade,surfaceY,flags,columnRoad\n");
                    for (var p : s.places) p.dumpRoads(w, box, s::column);
                } catch (Exception e) {
                    dev.cobbleregions.CobbleRegions.LOG.warn("[Cobble Regions] road dump failed", e);
                }
            }
            // debugging: -Dcobbleregions.probe=x,z;x,z logs the planned column at each point (floors, water, road)
            for (String p : System.getProperty("cobbleregions.probe", "").split(";")) {
                String[] xz = p.strip().split(",");
                if (xz.length != 2) continue;
                try {
                    int px = Integer.parseInt(xz[0].strip()), pz = Integer.parseInt(xz[1].strip());
                    var col = s.column(px, pz);
                    dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] probe {} {}: road={} tunnel={} river={} {}", px, pz,
                            col.road() == null ? "-" : col.road().name, col.tunnel() == null ? "-" : col.tunnel().name,
                            col.river() == null ? "-" : col.river().name, col);
                    if (col.road() != null) { var pl = s.placesAt(px, pz); if (pl != null) dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] probe road {}", pl.describeRoad(col.road())); }
                } catch (RuntimeException e) {
                    dev.cobbleregions.CobbleRegions.LOG.warn("[Cobble Regions] probe {} failed", p, e);
                }
            }
        } else {
            dev.cobbleregions.CobbleRegions.LOG.debug("[Cobble Regions] Ignoring a RandomState with seed {} for height estimates", seed);
        }
        DensityFunction withIslands = natural, initial = r.initialDensityWithoutJaggedness();
        if (!craters.isEmpty()) initial = new dev.cobbleregions.gen.CraterDensity(initial, craters);
        if (s.sky != null) withIslands = DensityFunctions.max(withIslands, DensityFunctions.interpolated(new SkyIslandDensity(s.sky)));
        if (!s.places.isEmpty()) {
            // natural caves: vanilla's own caves widened inside them (ShapeFunctions.Bias), before the flattening's keep
            withIslands = DensityFunctions.add(withIslands, new ShapeFunctions.Bias());
            withIslands = DensityFunctions.add(DensityFunctions.mul(withIslands, new ShapeFunctions.Keep()), new ShapeFunctions.Target());
            withIslands = DensityFunctions.min(withIslands, new ShapeFunctions.Carve());
            // Vanilla's first guess of the surface (surface rules paint grass and dirt only above it) comes from this
            // density: shaped the same way, a town or road cut into a hill gets the biome's ground instead of bare stone.
            initial = DensityFunctions.add(DensityFunctions.mul(initial, new ShapeFunctions.Keep()), new ShapeFunctions.Target());
        }
        if (withIslands == r.finalDensity()) return;
        this.router = new NoiseRouter(r.barrierNoise(), r.fluidLevelFloodednessNoise(), r.fluidLevelSpreadNoise(), r.lavaNoise(),
                r.temperature(), r.vegetation(), r.continents(), r.erosion(), r.depth(), r.ridges(),
                initial, withIslands, r.veinToggle(), r.veinRidged(), r.veinGap());
    }
}
