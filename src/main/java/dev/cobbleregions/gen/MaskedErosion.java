package dev.cobbleregions.gen;

import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Wraps minecraft:overworld/erosion so matrix cells can ask for rugged peaks (low erosion) or flat land (high). */
public record MaskedErosion(DensityFunction argument, WorldMask mask) implements DensityFunction {

    public static final MapCodec<MaskedErosion> MAP_CODEC = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument")
            .xmap(arg -> new MaskedErosion(arg, CobbleRegionsState.get() == null ? null : CobbleRegionsState.get().mask), MaskedErosion::argument);
    public static final KeyDispatchDataCodec<MaskedErosion> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    @Override
    public double compute(FunctionContext ctx) {
        double natural = argument.compute(ctx);
        return mask == null ? natural : mask.erosion(ctx.blockX(), ctx.blockZ(), natural);
    }

    @Override public void fillArray(double[] array, ContextProvider provider) { provider.fillAllDirectly(array, this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new MaskedErosion(argument.mapAll(visitor), mask)); }
    @Override public double minValue() { return Math.min(argument.minValue(), -1.2); }
    @Override public double maxValue() { return Math.max(argument.maxValue(), 1.2); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
