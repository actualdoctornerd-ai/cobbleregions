package dev.cobbleregions.gen;

import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Steers vanilla's ridge/weirdness noise toward a valley along atlas rivers. A ridge value of zero is vanilla's
 * valley/river band, so the world's own terrain splines and biome sampler make the valley instead of Cobble Regions
 * cutting a wide, regular trench after terrain generation.
 */
public record MaskedRidges(DensityFunction argument, WorldMask mask) implements DensityFunction {

    public static final MapCodec<MaskedRidges> MAP_CODEC = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument")
            .xmap(arg -> new MaskedRidges(arg, currentMask()), MaskedRidges::argument);
    public static final KeyDispatchDataCodec<MaskedRidges> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static WorldMask currentMask() {
        dev.cobbleregions.world.CobbleRegionsState s = dev.cobbleregions.world.CobbleRegionsState.get();
        return s == null ? null : s.mask;
    }

    @Override
    public double compute(FunctionContext ctx) {
        double natural = argument.compute(ctx);
        return mask == null ? natural : mask.ridges(ctx.blockX(), ctx.blockZ(), natural);
    }

    @Override public void fillArray(double[] array, ContextProvider provider) { provider.fillAllDirectly(array, this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new MaskedRidges(argument.mapAll(visitor), mask)); }
    @Override public double minValue() { return Math.min(argument.minValue(), 0); }
    @Override public double maxValue() { return Math.max(argument.maxValue(), 0); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
