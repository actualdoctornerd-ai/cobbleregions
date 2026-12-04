package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.CityBiome;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Adds cobbleregions:city and the cave biomes (gen/CaveBiomes) to the overworld biome source's possible biomes while CobbleRegions is active (gen/CityBiome), so
 * feature decoration, structure checks and /locate accept the columns CobbleRegions gives that biome.
 */
@Mixin(BiomeSource.class)
public abstract class BiomeSourceCityMixin {
    @Unique private Set<Holder<Biome>> cobbleregions$base;
    @Unique private Set<Holder<Biome>> cobbleregions$withCity;

    @Inject(method = "possibleBiomes", at = @At("RETURN"), cancellable = true)
    private void cobbleregions$addCity(CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        Holder<Biome> city = CityBiome.holder();
        var caves = dev.cobbleregions.gen.CaveBiomes.all();
        if (city == null && caves.isEmpty() || !CobbleRegionsState.isOverworld(this)) return;
        Set<Holder<Biome>> base = cir.getReturnValue();
        if ((city == null || base.contains(city)) && base.containsAll(caves)) return;
        Set<Holder<Biome>> out = cobbleregions$withCity;
        if (base != cobbleregions$base || out == null || out.size() < base.size() + caves.size()) {
            Set<Holder<Biome>> u = new LinkedHashSet<>(base);
            if (city != null) u.add(city);
            u.addAll(caves);
            out = Collections.unmodifiableSet(u);
            cobbleregions$withCity = out;
            cobbleregions$base = base;
        }
        cir.setReturnValue(out);
    }
}
