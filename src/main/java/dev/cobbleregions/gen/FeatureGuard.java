package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a feature (a tree, plant patch, lake, geode...) may not write, whichever chunk it starts in:
 * <ul>
 *   <li>leaves, logs or plants in a road's headroom. A neighbour's tree crown used to reach over a road after that
 *       road's chunk was finished, so the road was cleared again over an 8-block ring outside its own chunk;</li>
 *   <li>air or fluid in the rock shell over one of our caves ({@link ShapeFunctions#roofShell}). A feature opened
 *       Mt. Moon's route after the terrain had rock over it, so holes were plugged after the surface and again after
 *       each chunk's features, over the 3x3 chunks round it (the old HoleCover).</li>
 *   <li>anything in a road's own top block ({@link #roadTop}).</li>
 * </ul>
 */
public final class FeatureGuard {
    private FeatureGuard() {}

    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    public static void enter() { DEPTH.get()[0]++; }
    public static void exit() { DEPTH.get()[0]--; }

    /**
     * R-09: a road's own top block, as {@link dev.cobbleregions.mixin.SurfacePaintMixin} painted it. Features took it
     * away on Victory Road's mountain roads (a simple block of air, Terralith's powder snow), leaving bare dirt in
     * shattered patches. The road decorator runs after features and is not one, so it still sets its own blocks.
     */
    private static boolean roadTop(BlockPos p) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return false;
        Column c = s.column(p.getX(), p.getZ());
        if (c.road() == null || c.roadEdge() > 2.5 || c.onBridge() || c.town() != null) return false;
        if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel())) return false;
        return p.getY() == Places.surfaceY(c.flatH());
    }

    /** Whether a feature that is placing now may not set this block. */
    public static boolean deny(BlockPos p, BlockState st) {
        if (DEPTH.get()[0] <= 0) return false;
        if (roadTop(p)) return true;
        boolean hollow = st.isAir() || !st.getFluidState().isEmpty();
        if (!hollow && !st.is(BlockTags.LOGS) && !RoadDecorator.isClutter(st)) return false;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return false;
        Column c = s.column(p.getX(), p.getZ());
        if (hollow) return c != Column.NONE && ShapeFunctions.roofShell(c, p.getY());
        if (!RoadDecorator.roadHere(c, 1.0)) return false;
        int top = c.onBridge() ? (int) c.deck() : Places.surfaceY(c.flatH());
        return p.getY() > top && p.getY() <= top + RoadDecorator.HEADROOM;
    }
}
