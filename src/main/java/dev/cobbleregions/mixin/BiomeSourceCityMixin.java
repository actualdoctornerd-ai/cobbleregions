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
 * Adds cobbleregions:city to the overworld biome source's possible biomes while CobbleRegions is active (gen/CityBiome), so
 * feature decoration, structure checks and /locate accept the columns CobbleRegions gives that biome.
 */
@Mixin(BiomeSource.class)
public abstract class BiomeSourceCityMixin {
    @Unique private Set<Holder<Biome>> cobbleregions$base;
    @Unique private Set<Holder<Biome>> cobbleregions$withCity;

    @Inject(method = "possibleBiomes", at = @At("RETURN"), cancellable = true)
    private void cobbleregions$addCity(CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        Holder<Biome> city = CityBiome.holder();
        if (city == null || !CobbleRegionsState.isOverworld(this)) return;
        Set<Holder<Biome>> base = cir.getReturnValue();
        if (base.contains(city)) return;
        Set<Holder<Biome>> out = cobbleregions$withCity;
        if (base != cobbleregions$base || out == null) {
            Set<Holder<Biome>> u = new LinkedHashSet<>(base);
            u.add(city);
            out = Collections.unmodifiableSet(u);
            cobbleregions$withCity = out;
            cobbleregions$base = base;
        }
        cir.setReturnValue(out);
    }
}
