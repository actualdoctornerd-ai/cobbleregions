package dev.cobbleregions.gen;

import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Town/road flattening and cave-route carving, as three small density functions combined with the
 * world's own final density using vanilla operators:
 *
 * <pre>final' = min( final * keep + target, carve )</pre>
 *
 * keeping the world's density as a vanilla node means C2ME's density-function compiler still compiles it;
 * only these cheap column lookups run as plain Java.
 */
public final class ShapeFunctions {

    /** Below a flattened town or road, deeper than this, the natural terrain (and its caves) is untouched. */
    static final int FILL_DEPTH = 32;

    static Places.Column col(DensityFunction.FunctionContext ctx) {
        CobbleRegionsState s = CobbleRegionsState.get();
        return s == null ? Places.Column.NONE : s.column(ctx.blockX(), ctx.blockZ());
    }

    /** Rock kept over a cave route's arch: never broken by a vanilla cave from above (a skylight in Mt. Moon where the
     *  route ran 2-7 blocks under a valley and a cave opened through that), and over a natural chamber's roof. None
     *  near a surface mouth (its open cut). */
    public static final int ROOF_SHELL = 4;
    public static boolean roofShell(Places.Column c, int y) {
        // over a natural chamber (and its trails and grottos): the rock right above its roof
        if (c.hallStyle() != null && y >= Math.ceil(c.hallTop()) && y < c.hallTop() + ROOF_SHELL) return true;
        if (c.tunnel() == null || !c.tunnel().isCave()) return false;
        double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        if (c.tunnelD() >= hw + 2 || c.tunnel().nearSurfaceEnd(c.tunnelS(), 48)) return false;
        double r = Math.min(1, c.tunnelD() / hw);
        double top = Math.floor(c.tunnelFloor()) + 6 + 8 * Math.sqrt(1 - r * r);
        return y >= Math.ceil(top) && y < top + ROOF_SHELL;
    }

    /** How much of the natural density to keep: 1 away from towns/roads, 1 - weight on them. */
    public record Keep() implements DensityFunction.SimpleFunction {
        public static final MapCodec<Keep> MAP_CODEC = MapCodec.unit(Keep::new);
        @Override public double compute(DensityFunction.FunctionContext ctx) {
            Places.Column c = col(ctx);
            if (c.onBridge() && ctx.blockY() > c.deck()) return 0; // clear headroom over a bridge deck
            if (roofShell(c, ctx.blockY())) return 0;
            if (ctx.blockY() > c.capY()) return 0;   // over a summit's plateau cap (P-01); false where capY is NaN
            if (c.flatW() <= 0 || ctx.blockY() < c.flatH() - FILL_DEPTH) return 1;
            return 1 - c.flatW();
        }
        @Override public double minValue() { return 0; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
    }

    /** weight * (solid below the target level, air above), with a short soft transition. */
    public record Target() implements DensityFunction.SimpleFunction {
        public static final MapCodec<Target> MAP_CODEC = MapCodec.unit(Target::new);
        @Override public double compute(DensityFunction.FunctionContext ctx) {
            Places.Column c = col(ctx);
            if (c.onBridge() && ctx.blockY() > c.deck()) return -1;
            if (roofShell(c, ctx.blockY())) return 1;
            if (ctx.blockY() > c.capY()) return -1;
            if (c.flatW() <= 0 || ctx.blockY() < c.flatH() - FILL_DEPTH) return 0;
            double d = (c.flatH() - ctx.blockY() - 0.5) / 3;
            return c.flatW() * Math.max(-1, Math.min(1, d));
        }
        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
    }

    /** -1 inside a cave-route tunnel (flat floor, arched roof), a large value elsewhere. */
    public record Carve() implements DensityFunction.SimpleFunction {
        public static final MapCodec<Carve> MAP_CODEC = MapCodec.unit(Carve::new);
        static final double OUTSIDE = 64;
        @Override public double compute(DensityFunction.FunctionContext ctx) {
            Places.Column c = col(ctx);
            int yy = ctx.blockY();
            if (c.cavern() != null && yy >= Math.floor(c.cavernFloor()) && yy < c.cavernTop()
                    && !(c.road() != null && c.roadEdge() <= 4 && yy >= c.flatH() - 8)) return -1; // a cavern never opens under a road
            if (c.hallStyle() != null && !(c.road() != null && c.roadEdge() <= 4 && yy >= c.flatH() - 8) && !underDeck(c, yy)
                    && Places.hallOpen(c, ctx.blockX(), yy, ctx.blockZ())) return -1;   // a natural chamber round a cave route
            if (c.tunnel() == null) return OUTSIDE;
            double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
            if (c.tunnelD() >= hw) return OUTSIDE;
            double r = c.tunnelD() / hw;
            double floor = Math.floor(c.tunnelFloor());
            // a cave route is twice the headroom of a ridge bore under a road: walls 6 high, 14 at the crown
            double top = c.tunnel().isCave() ? floor + 6 + 8 * Math.sqrt(1 - r * r) : floor + 3 + 4 * Math.sqrt(1 - r * r);
            int y = ctx.blockY();
            return y >= floor && y < top ? -1 : OUTSIDE;
        }
        /** The two blocks under a cave route's floor stay rock where a chamber's chasm opens below it: the route's deck. */
        static boolean underDeck(Places.Column c, int yy) {
            if (c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel())) return false;
            double f = Math.floor(c.tunnelFloor());
            return yy < f && yy >= f - 2;
        }
        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return OUTSIDE; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
    }
}
