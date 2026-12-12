package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import com.mojang.serialization.MapCodec;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Caves;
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

    static Column col(DensityFunction.FunctionContext ctx) {
        CobbleRegionsState s = CobbleRegionsState.get();
        return s == null ? Column.NONE : s.column(ctx.blockX(), ctx.blockZ());
    }

    /** Rock kept over a cave route's arch: never broken by a vanilla cave from above (a skylight in Mt. Moon where the
     *  route ran 2-7 blocks under a valley and a cave opened through that), and over a natural chamber's or a cavern's
     *  roof. None near a surface mouth (its open cut). Carvers skip it (CarverGuardMixin) and features can't hollow it
     *  (FeatureGuard), so no later pass has to plug holes into our caves. */
    public static final int ROOF_SHELL = 4;
    /** A cavern's roof shell and floor shell. A round cave's walls are steep, so a thin shell over each column came apart
     *  into slabs hanging in the air where a vanilla cave or a carver ran by behind them (Dragon's Den, C-28). */
    public static int cavernRoof(Column c) { return c.cavern().round > 0 ? CAVERN_ROUND_ROOF : ROOF_SHELL; }
    public static int cavernBed(Column c) { return c.cavern().round > 0 ? 8 : FLOOR_SHELL; }
    private static final int CAVERN_ROUND_ROOF = 16;
    public static boolean roofShell(Column c, int y) {
        if (!(y <= c.shellTop())) return false;   // never above the ground (C-09; false where shellTop is NaN)
        // over a natural chamber (and its trails and grottos): the rock right above its roof
        if (c.hallStyle() != null && y >= Math.ceil(c.hallTop()) && y < c.hallTop() + ROOF_SHELL) return true;
        // over a cavern's roof (always CAVERN_COVER under the ground, so the shell stays under it)
        if (c.cavern() != null && y >= Math.ceil(c.cavernTop()) && y < c.cavernTop() + cavernRoof(c)) return true;
        if (c.tunnel() == null || !c.tunnel().isCave()) return false;
        // in a chamber the chamber's roof is the roof: the route's own stood there as a tube (Mt. Silver, C-23)
        if (inChamber(c)) return false;
        double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        if (c.tunnelD() >= hw + 2 || c.tunnel().nearSurfaceEnd(c.tunnelS(), 48)) return false;
        double r = Math.min(1, c.tunnelD() / hw);
        double top = Math.floor(c.tunnelFloor()) + 6 + 8 * Math.sqrt(1 - r * r);
        return y >= Math.ceil(top) && y < top + ROOF_SHELL;
    }

    /** How far past a cave route's side, and how high over its floor, it and the rock beside it are kept dry. */
    public static final int DRY_SIDE = 8, DRY_UP = 16;

    /**
     * Whether a block is in a cave route's dry band: its passage and the rock beside it, from just under its floor to
     * DRY_UP over it. No aquifer water there (RoadAquiferMixin), nor a feature's water or lava (FeatureGuard, C-33: a water
     * source left at Mt. Moon's mouth ran down the whole descending passage once a player came by).
     */
    public static boolean routeDry(Column c, int y) {
        if (c.tunnel() == null || !c.tunnel().isCave() || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + DRY_SIDE) return false;
        int f = (int) Math.floor(c.tunnelFloor());
        if (y >= f - 1 && y <= f + DRY_UP) return true;
        // and a second cave route crossing near it (C-02: water stood in Underground Path 5-6's passage under Diglett's Cave)
        if (c.tunnel2() == null) return false;
        int f2 = (int) Math.floor(c.tunnel2Floor());
        return y >= f2 - 1 && y <= f2 + DRY_UP;
    }

    /** Whether the cave route here runs through a chamber's room: the chamber reaches from near its floor to over its arch. */
    static boolean inChamber(Column c) {
        if (c.hallStyle() == null || c.tunnel() == null || !c.tunnel().isCave()) return false;
        double f = Math.floor(c.tunnelFloor());
        return c.hallFloor() <= f + 6 && c.hallTop() >= f + 8;
    }

    /**
     * Rock kept under a cave route's floor, across its whole width and all the way to both mouths (C-02): a vanilla cave
     * crossing under the route (cheese, spaghetti or noodle) left the floor as a lone row of blocks, or no floor at all
     * where the column wasn't roofed (Mt. Moon's route ran over a dripstone cave 28 blocks deep near x -470). Where the
     * route crosses a real void this is its deck; the void stays open beside and below it. FLOOR_SHELL matches the deck
     * a chamber's chasm keeps under the route (Carve.underDeck), so its railing (3 below the floor) still finds the drop.
     */
    public static final int FLOOR_SHELL = 2;
    public static boolean floorShell(Column c, int y) {
        if (!(y <= c.shellTop())) return false;   // a deck in the open air is a bridge, not a cave floor (C-09)
        if (deck2(c, y)) return true;
        if (c.tunnel() == null || !c.tunnel().isCave() || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel())) return false;
        double f = Math.floor(c.tunnelFloor());
        return y < f && y >= f - FLOOR_SHELL;
    }

    /**
     * Where two cave routes cross (C-02), the column knows the second one too (Column.tunnel2): its deck and corridor are
     * kept or carved as well as the nearest route's. Diglett's Cave crossed Underground Path 5-6's entrance passage 8
     * blocks above it: each column carved only its nearest route, so the lower passage's arch cut away the upper route's
     * floor (8-deep holes) and the aquifer filled the band of the route that wasn't nearest. The upper route keeps its deck
     * over the lower corridor where it stands at least CROSS_CLEAR above that floor; nearer in height, both are carved and
     * the two corridors meet.
     */
    public static final int CROSS_CLEAR = 5;
    static boolean deck2(Column c, int y) {
        if (c.tunnel2() == null || c.tunnel2D() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel2())) return false;
        double f = Math.floor(c.tunnel2Floor());
        return y < f && y >= f - FLOOR_SHELL;
    }
    static boolean carve2(Column c, int y) {
        if (c.tunnel2() == null) return false;
        double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel2());
        if (c.tunnel2D() >= hw) return false;
        double r = c.tunnel2D() / hw, f = Math.floor(c.tunnel2Floor());
        return y >= f && y < f + 6 + 8 * Math.sqrt(1 - r * r);
    }
    /** A deck block of the upper of two crossing routes, clear enough above the other corridor to stay. */
    static boolean crossingDeck(Column c, int y) {
        if (c.tunnel2() == null || c.tunnel() == null || !c.tunnel().isCave()) return false;
        double f1 = Math.floor(c.tunnelFloor()), f2 = Math.floor(c.tunnel2Floor());
        boolean in1 = c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        if (deck2(c, y)) return f2 >= f1 + CROSS_CLEAR || !in1;
        return in1 && y < f1 && y >= f1 - FLOOR_SHELL && f1 >= f2 + CROSS_CLEAR;
    }

    /**
     * The same rock under a cavern's floor (C-02): a cavern is carved only from its floor up, so a vanilla cave below it
     * left the floor as the one painted layer over a void, or none at all (Dragon's Den: 25 blocks of air under its dry
     * floor and its lake's bed, and its entrance passage stepping off into it). Natural (chamber) caverns keep their own
     * vanilla-shaped floors and are left alone.
     */
    public static boolean cavernShell(Column c, int y) {
        if (c.cavern() == null || !(y <= c.shellTop())) return false;
        double f = Math.floor(c.cavernFloor());
        return y < f && y >= f - cavernBed(c);
    }

    /** How much of the natural density to keep: 1 away from towns/roads, 1 - weight on them. */
    public record Keep() implements DensityFunction.SimpleFunction {
        public static final MapCodec<Keep> MAP_CODEC = MapCodec.unit(Keep::new);
        @Override public double compute(DensityFunction.FunctionContext ctx) {
            Column c = col(ctx);
            if (c.grid() != null && c.gridAt(ctx.blockX(), ctx.blockY(), ctx.blockZ()) == dev.cobbleregions.world.GridCave.ROCK) return 0;
            if (c.onBridge() && ctx.blockY() > c.deck()) return 0; // clear headroom over a bridge deck
            if (roofShell(c, ctx.blockY()) || floorShell(c, ctx.blockY()) || cavernShell(c, ctx.blockY())) return 0;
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
            Column c = col(ctx);
            if (c.grid() != null && c.gridAt(ctx.blockX(), ctx.blockY(), ctx.blockZ()) == dev.cobbleregions.world.GridCave.ROCK) return 1;
            if (c.onBridge() && ctx.blockY() > c.deck()) return -1;
            if (roofShell(c, ctx.blockY()) || floorShell(c, ctx.blockY()) || cavernShell(c, ctx.blockY())) return 1;
            if (ctx.blockY() > c.capY()) return -1;
            if (c.flatW() <= 0 || ctx.blockY() < c.flatH() - FILL_DEPTH) return 0;
            double d = (c.flatH() - ctx.blockY() - 0.5) / 3;
            return c.flatW() * Math.max(-1, Math.min(1, d));
        }
        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
    }

    /**
     * Natural caves shaped by Minecraft's own cave noise (C-04; maintainer: "They should look natural, in the sense that
     * they use the natural generation of actual minecraft caves ... less a massive open expanse underground"): inside a
     * cave's chambers the world's density is lowered by up to STRENGTH, so vanilla's cheese, spaghetti and noodle caves
     * there grow wider and join up, with their own lumpy walls and pillars, instead of being replaced by one smooth void.
     * Between the chamber's floor and roof only (the roof stays CAVERN_COVER under the ground, with its rock shell above),
     * fading in over the floor's first blocks and under the roof, and from the walls in. Never under a road.
     */
    public record Bias() implements DensityFunction.SimpleFunction {
        public static final MapCodec<Bias> MAP_CODEC = MapCodec.unit(Bias::new);
        static final double STRENGTH = 0.3, PILLAR = 2, ROCK = 2;
        /** Where a cave route runs through a chamber, the rock beside and over it opens this strongly, out to ROUTE_OPEN
         *  blocks past the passage's side: the route crosses the room instead of keeping walls and a roof of its own (C-23). */
        static final double ROUTE_STRENGTH = 3, ROUTE_OPEN = 14;
        @Override public double compute(DensityFunction.FunctionContext ctx) {
            Column c = col(ctx);
            // C-31: whole rock round a map-drawn cave, into which natural caves narrow and end
            double rock = c.grid() == null ? 0 : ROCK * c.grid().solid(ctx.blockX(), ctx.blockY(), ctx.blockZ());
            return rock > 0 ? rock + Math.max(0, shape(c, ctx)) : shape(c, ctx);
        }
        private static double shape(Column c, DensityFunction.FunctionContext ctx) {
            if (c.hallStyle() == null) return 0;
            int y = ctx.blockY();
            double f = c.hallFloor(), top = c.hallTop();
            if (y < f || y >= top) return 0;
            if (c.road() != null && c.roadEdge() <= 4 && y >= c.flatH() - 8) return 0;
            // P-11: a cavern pillar, flaring out where it meets the floor and the roof
            if (!Double.isNaN(c.pillarR())) {
                double flare = 1 + (Caves.PILLAR_FLARE - 1) * Math.max(1 - dev.cobbleregions.util.Noise.smoothstep(0, 1, (y - f) / 10.0), 1 - dev.cobbleregions.util.Noise.smoothstep(0, 1, (top - y) / 10.0));
                if (c.pillarD() < c.pillarR() * flare) return PILLAR;
            }
            double taper = Math.min(1, Math.min((y - f + 1) / 5.0, (top - y) / 8.0));
            double strength = STRENGTH * Math.min(1, c.hallOpen() * 2.5);
            if (inChamber(c)) {
                double out = c.tunnelD() - CobbleRegionsState.tunnelHalfWidth(c.tunnel());
                strength = Math.max(strength, ROUTE_STRENGTH * (1 - dev.cobbleregions.util.Noise.smoothstep(ROUTE_OPEN * 0.5, ROUTE_OPEN, out)));
            }
            return -strength * taper;
        }
        @Override public double minValue() { return -ROUTE_STRENGTH; }
        @Override public double maxValue() { return PILLAR + ROCK; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
    }

    /** -1 inside a cave-route tunnel (flat floor, arched roof), a large value elsewhere. */
    public record Carve() implements DensityFunction.SimpleFunction {
        public static final MapCodec<Carve> MAP_CODEC = MapCodec.unit(Carve::new);
        static final double OUTSIDE = 64;
        @Override public double compute(DensityFunction.FunctionContext ctx) {
            Column c = col(ctx);
            int yy = ctx.blockY();
            if (c.grid() != null && c.gridAt(ctx.blockX(), yy, ctx.blockZ()) >= dev.cobbleregions.world.GridCave.AIR) return -16;
            // a cave route entering or crossing a cavern keeps its deck (Carve.underDeck) through the cavern's room
            if (c.cavern() != null && yy >= Math.floor(c.cavernFloor()) && yy < c.cavernTop() && !underDeck(c, yy)
                    && !(c.road() != null && c.roadEdge() <= 4 && yy >= c.flatH() - 8))   // a cavern never opens under a road
                return c.cavern().round > 0 ? -16 : -1;   // far enough under 0 that no aquifer wall stands in its lake (C-24)
            if (c.hallStyle() != null && !(c.road() != null && c.roadEdge() <= 4 && yy >= c.flatH() - 8) && !underDeck(c, yy)
                    && yy >= Math.floor(c.hallFloor()) && yy < Math.min(c.hallTop(), c.hallFloor() + c.hallClear())) return -1;   // a natural chamber: its trails, grottos and level ground

            int y = ctx.blockY();
            boolean open2 = carve2(c, y);   // a second cave route crossing here (floorShell)
            if (c.tunnel() == null) return OUTSIDE;
            double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
            if (c.tunnelD() >= hw) return open2 && !crossingDeck(c, y) ? -1 : OUTSIDE;
            double r = c.tunnelD() / hw;
            double floor = Math.floor(c.tunnelFloor());
            // a cave route is twice the headroom of a ridge bore under a road: walls 6 high, 14 at the crown
            double top = c.tunnel().isCave() ? floor + 6 + 8 * Math.sqrt(1 - r * r) : floor + 3 + 4 * Math.sqrt(1 - r * r);
            return (y >= floor && y < top || open2) && !crossingDeck(c, y) ? -1 : OUTSIDE;
        }
        /** The two blocks under a cave route's floor stay rock where a chamber's chasm opens below it: the route's deck. */
        static boolean underDeck(Column c, int yy) {
            if (deck2(c, yy)) return true;
            if (c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel())) return false;
            double f = Math.floor(c.tunnelFloor());
            return yy < f && yy >= f - 2;
        }
        @Override public double minValue() { return -16; }
        @Override public double maxValue() { return OUTSIDE; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return KeyDispatchDataCodec.of(MAP_CODEC); }
    }
}
