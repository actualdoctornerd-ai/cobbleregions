package dev.cobbleregions.gen;

import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Crater;
import dev.cobbleregions.world.Places;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.util.ArrayList;
import java.util.List;

/** The natural terrain with the {@link Crater}s raised in it. */
public record CraterDensity(DensityFunction argument, List<Crater> craters) implements DensityFunction {
    public static final MapCodec<CraterDensity> MAP_CODEC = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument")
            .xmap(arg -> new CraterDensity(arg, all(CobbleRegionsState.get())), CraterDensity::argument);

    public static List<Crater> all(CobbleRegionsState s) {
        List<Crater> out = new ArrayList<>();
        if (s != null) for (Places p : s.places) out.addAll(p.craters);
        return out;
    }

    @Override
    public double compute(FunctionContext ctx) {
        int x = ctx.blockX(), z = ctx.blockZ();
        for (Crater c : craters) {
            double w = c.weight(x, z);
            if (w > 0) return c.density(x, ctx.blockY(), z, w, argument.compute(ctx));
        }
        return argument.compute(ctx);
    }

    @Override public void fillArray(double[] array, ContextProvider provider) { provider.fillAllDirectly(array, this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new CraterDensity(argument.mapAll(visitor), craters)); }
    @Override public double minValue() { return Math.min(argument.minValue(), -1); }
    @Override public double maxValue() { return Math.max(argument.maxValue(), 1); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
}
