package dev.cobbleregions.gen;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ground a village's terrain-matching pieces (its streets) follow in a town (R-04). Vanilla sets each block of such a
 * piece on the WORLD_SURFACE_WG heightmap as the chunk is decorated, and that heightmap counts whatever already stands on
 * the ground: grass and flowers, leaves and logs a neighbouring chunk's decoration spilled over the border (chunks are
 * decorated in any order), and blocks of the village's own pieces placed earlier in the chunk. Each such column put its
 * street block one or more blocks up: single cobbles and grass blocks standing out of the street, most of them within a
 * few blocks of a chunk border (Viridian, Pewter, Fuchsia, Azalea; 12-15% of street columns at the border, none 7 in).
 * Big cities don't have it: their streets are part of the build, placed at the street level.
 * <p>
 * In a town the street is set on the real ground instead (those blocks skipped), and on the town's levelled ground at the
 * town level, which is where that ground is, as the cities do.
 */
public final class TownGround {
    private TownGround() {}

    /** -Dcobbleregions.townGround=false: the vanilla heightmap, for before/after test worlds. */
    private static final boolean ENABLED = !"false".equals(System.getProperty("cobbleregions.townGround"));
    /** Most blocks skipped looking for the ground under what stands on it (a tree's crown is 6-8). */
    private static final int MAX_SCAN = 16;
    /** On the levelled ground, a found ground this close to the town level is the level (a block left on the ground). */
    private static final int SNAP = 2;

    /** The heightmap value (first free y) a terrain-matching piece uses at (x, z); h is the WORLD_SURFACE heightmap's. */
    public static int streetHeight(LevelReader level, int x, int z, int h) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (!ENABLED || s == null || !(level instanceof WorldGenLevel wg) || wg.getLevel().dimension() != Level.OVERWORLD) return h;
        Places.Column c = s.column(x, z);
        Places.Town t = c.town();
        if (t == null || t.onWater || t.city != null) return h;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, h - 1, z);
        int ground = h;
        for (int k = 0; k < MAX_SCAN && m.getY() > level.getMinBuildHeight(); k++, m.move(0, -1, 0)) {
            if (!standsOnGround(level.getBlockState(m))) { ground = m.getY() + 1; break; }
        }
        Places pl = s.placesAt(x, z);
        if (pl == null) return ground;
        int lvl = pl.townHeight(t);
        // the town's levelled ground: full weight, at the town level (a road through it keeps the level there too)
        boolean core = c.flatW() >= 0.999 && Math.abs(c.flatH() - lvl) < 0.01;
        int y = ground;
        if (core && ground > lvl && ground - lvl <= SNAP) y = lvl;   // something left standing on the levelled ground
        else if (core && ground < lvl && lvl - ground <= SNAP) {
            // below the level: a heightmap behind the blocks (the ground is there) is lifted to it; a real hole in the ground
            // (a lake basin or a carver's cut, 2 deep in Pewter) keeps the street in it rather than over an air gap
            m.set(x, lvl - 1, z);
            BlockState top = level.getBlockState(m);
            if (top.getFluidState().isEmpty() && !standsOnGround(top)) y = lvl;
        }
        if (y != h) {
            int n = MOVED.computeIfAbsent(t.name, k -> new java.util.concurrent.atomic.AtomicInteger()).incrementAndGet();
            if (n == 1 || n % 2000 == 0)
                dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] {}: {} street block(s) set on the town's ground, not on what stood there (last at {} {}: {} -> {})",
                        t.name, n, x, z, h - 1, y - 1);
        }
        return y;
    }

    private static final java.util.Map<String, java.util.concurrent.atomic.AtomicInteger> MOVED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Something standing on the ground rather than the ground: air, plants, snow layers, leaves, logs. Never water. */
    private static boolean standsOnGround(BlockState b) {
        if (!b.getFluidState().isEmpty()) return false;
        return b.isAir() || b.canBeReplaced() || b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS);
    }
}
