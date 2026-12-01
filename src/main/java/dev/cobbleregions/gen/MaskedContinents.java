package dev.cobbleregions.gen;

import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Wraps the world's continentalness function. Every piece of terrain shaping that reads
 * {@code minecraft:overworld/continents} (vanilla's offset/factor/jaggedness splines, COBBLEVERSE's
 * overrides of those, Terralith's cliffs, dunes, craters...) and the biome climate sampler all see
 * the masked value, so the natural generator builds oceans and coasts where the matrix says.
 *
 * <p>Also usable from a datapack as {@code {"type": "cobbleregions:masked_continents", "argument": ...}}.
 */
public record MaskedContinents(DensityFunction argument, WorldMask mask) implements DensityFunction {

    public static final MapCodec<MaskedContinents> MAP_CODEC = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument")
            .xmap(arg -> new MaskedContinents(arg, currentMask()), MaskedContinents::argument);
    public static final KeyDispatchDataCodec<MaskedContinents> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static WorldMask currentMask() {
        CobbleRegionsState s = CobbleRegionsState.get();
        return s == null ? null : s.mask;
    }

    @Override
    public double compute(FunctionContext ctx) {
        double natural = argument.compute(ctx);
        return mask == null ? natural : mask.continents(ctx.blockX(), ctx.blockZ(), natural);
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new MaskedContinents(argument.mapAll(visitor), mask));
    }

    @Override
    public double minValue() { return Math.min(argument.minValue(), -1.5); }

    @Override
    public double maxValue() { return Math.max(argument.maxValue(), 1.5); }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
