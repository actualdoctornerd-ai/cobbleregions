package dev.cobbleregions.gen;

import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.SkyIslands;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Density of CobbleRegions's sky islands; combined with the world's final density using max(). */
public record SkyIslandDensity(SkyIslands islands) implements DensityFunction.SimpleFunction {

    public static final MapCodec<SkyIslandDensity> MAP_CODEC = MapCodec.unit(() -> {
        CobbleRegionsState s = CobbleRegionsState.get();
        return new SkyIslandDensity(s == null ? null : s.sky);
    });
    public static final KeyDispatchDataCodec<SkyIslandDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    @Override
    public double compute(FunctionContext ctx) {
        return islands == null ? -1 : islands.density(ctx.blockX(), ctx.blockY(), ctx.blockZ());
    }

    @Override public double minValue() { return -1; }
    @Override public double maxValue() { return 1; }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
