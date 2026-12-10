package dev.cobbleregions.world;

import dev.cobbleregions.config.CobbleRegionsConfig.LegendEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * The map's land biome at a block: the smoothed vote of the land tiles round it (Landmass.landBiome), less the
 * micro-patches (G-15). Two things made those:
 * <ul>
 * <li>At a coast the vote could go to a sea or beach ("~") tile, which has no biome of its own, so whatever the world's
 *   own noise had there showed on dry land: scraps of swamp, windswept hills or jungle all along the shore. Only land
 *   tiles vote here; natural seas, beaches, rivers and caves are kept by StateBiomes.overrideBiome.</li>
 * <li>The border warp pinches pieces off a biome's edge, and leaves a few chunks of a lone tile.</li>
 * </ul>
 * So each landmass' biomes are laid out once on a 16-block grid, patches under {@link #MIN_PATCH} chunks join the neighbour
 * they share most border with, and a block only takes a biome the grid has next to it. A biome with at most
 * {@link #DELIBERATE} tiles in the region was drawn that small on purpose (the converter's rule too) and keeps the patches
 * its tiles stand in, from {@link #MIN_KEPT} chunks up. Depends on the map and seed only.
 */
public final class GroundBiomes {
    /** Patches of fewer chunks than this join a neighbour. */
    public static final int MIN_PATCH = 25;
    static final int DELIBERATE = 16, MIN_KEPT = 6;
    static final int STEP = 16;
    /** Land weight (WorldMask.Sample.land) from which a grid point counts as land. */
    private static final double LAND = 0.3;

    private static final class Grid {
        int x0, z0, w, h;
        short[] label;   // 0: no land; else 1 + index into ids
    }

    private final WorldMask mask;
    private final Map<Landmass, Grid> grids = new HashMap<>();
    private final List<String> ids = new ArrayList<>();
    private final Map<String, Short> index = new HashMap<>();

    GroundBiomes(WorldMask mask) {
        this.mask = mask;
        for (Landmass lm : mask.landmasses) grids.put(lm, build(lm, true));
    }

    /** The land biome id at a block of this landmass (its sample's landmass), or null away from any land tile. */
    public String at(Landmass lm, double x, double z) {
        String raw = mask.landBiome(lm, x, z);
        if (raw == null) return null;
        Grid g = grids.get(lm);
        Short b = index.get(raw);
        if (g == null || b == null) return raw;
        // the four grid points round the block
        int c = (int) Math.floor((x - g.x0) / STEP - 0.5), r = (int) Math.floor((z - g.z0) / STEP - 0.5);
        short near = 0;
        double best = Double.MAX_VALUE;
        for (int dr = 0; dr <= 1; dr++) for (int dc = 0; dc <= 1; dc++) {
            if (r + dr < 0 || c + dc < 0 || r + dr >= g.h || c + dc >= g.w) continue;
            short l = g.label[(r + dr) * g.w + c + dc];
            if (l == b) return raw;
            if (l == 0) continue;
            double d = Math.hypot(g.x0 + (c + dc + 0.5) * STEP - x, g.z0 + (r + dr + 0.5) * STEP - z);
            if (d < best) { best = d; near = l; }
        }
        return near == 0 ? raw : ids.get(near - 1);
    }

    /** The landmass' biomes on the grid, with the small patches merged (or as they come, for the audit). */
    private Grid build(Landmass lm, boolean merge) {
        Grid g = new Grid();
        int margin = 2 * lm.cell;
        g.x0 = lm.originX - margin; g.z0 = lm.originZ - margin;
        g.w = (lm.cols * lm.cell + 2 * margin) / STEP; g.h = (lm.rows * lm.cell + 2 * margin) / STEP;
        String[] raw = new String[g.w * g.h];
        IntStream.range(0, g.h).parallel().forEach(r -> {
            for (int c = 0; c < g.w; c++) {
                double x = g.x0 + (c + 0.5) * STEP, z = g.z0 + (r + 0.5) * STEP;
                WorldMask.Sample s = mask.sample(x, z);
                if (s.landmass() == lm && s.land() >= LAND && s.vanilla() < 0.5) raw[r * g.w + c] = mask.landBiome(lm, x, z);
            }
        });
        g.label = new short[g.w * g.h];
        for (int i = 0; i < raw.length; i++) if (raw[i] != null)
            g.label[i] = index.computeIfAbsent(raw[i], k -> { ids.add(k); return (short) ids.size(); });
        if (merge) {
            Set<Integer> keep = deliberate(lm, g);
            for (int pass = 0; pass < 6 && mergeSmall(g, keep); pass++) ;
        }
        return g;
    }

    /** The grid points at the tiles of biomes too rare in this region to be anything but drawn on purpose. */
    private Set<Integer> deliberate(Landmass lm, Grid g) {
        Map<String, List<int[]>> tiles = new HashMap<>();
        for (int r = 0; r < lm.rows; r++) for (int c = 0; c < lm.cols; c++) {
            Landmass.Cell cl = lm.cellAtRC(r, c);
            if (cl.base().kind() == LegendEntry.Kind.BIOME) tiles.computeIfAbsent(cl.base().biome(), k -> new ArrayList<>()).add(new int[]{r, c});
        }
        Set<Integer> keep = new HashSet<>();
        tiles.forEach((id, list) -> {
            Short b = index.get(id);
            if (b == null || list.size() > DELIBERATE) return;
            // the warp moves a tile by a tile or so: every point of its biome within two tiles is its patch
            for (int[] rc : list) {
                int cx = (lm.originX + rc[1] * lm.cell + lm.cell / 2 - g.x0) / STEP, cz = (lm.originZ + rc[0] * lm.cell + lm.cell / 2 - g.z0) / STEP, R = 2 * lm.cell / STEP;
                for (int z = Math.max(0, cz - R); z <= Math.min(g.h - 1, cz + R); z++) for (int x = Math.max(0, cx - R); x <= Math.min(g.w - 1, cx + R); x++)
                    if (g.label[z * g.w + x] == b) keep.add(z * g.w + x);
            }
        });
        return keep;
    }

    /** Every patch (8-neighbour) of one biome, as grid indices. */
    private static List<int[]> patches(Grid g) {
        List<int[]> out = new ArrayList<>();
        boolean[] seen = new boolean[g.label.length];
        int[] q = new int[g.label.length];
        for (int i = 0; i < q.length; i++) {
            if (seen[i] || g.label[i] == 0) continue;
            int n = 0;
            q[n++] = i; seen[i] = true;
            for (int k = 0; k < n; k++) {
                int r = q[k] / g.w, c = q[k] % g.w;
                for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                    if (r + dr < 0 || c + dc < 0 || r + dr >= g.h || c + dc >= g.w) continue;
                    int j = (r + dr) * g.w + c + dc;
                    if (!seen[j] && g.label[j] == g.label[i]) { seen[j] = true; q[n++] = j; }
                }
            }
            out.add(Arrays.copyOf(q, n));
        }
        return out;
    }

    /** Gives each small patch, smallest first, the biome it borders most; true if any changed. */
    private static boolean mergeSmall(Grid g, Set<Integer> keep) {
        List<int[]> small = new ArrayList<>();
        for (int[] p : patches(g)) if (p.length < MIN_KEPT || p.length < MIN_PATCH && Arrays.stream(p).noneMatch(keep::contains)) small.add(p);
        small.sort(java.util.Comparator.comparingInt(p -> p.length));
        boolean changed = false;
        for (int[] p : small) {
            short own = g.label[p[0]];
            Map<Short, Integer> border = new java.util.TreeMap<>();
            for (int i : p) {
                int r = i / g.w, c = i % g.w;
                for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                    if (r + dr < 0 || c + dc < 0 || r + dr >= g.h || c + dc >= g.w) continue;
                    short l = g.label[(r + dr) * g.w + c + dc];
                    if (l != 0 && l != own) border.merge(l, 1, Integer::sum);
                }
            }
            short to = 0;
            int n = 0;
            for (var e : border.entrySet()) if (e.getValue() > n) { n = e.getValue(); to = e.getKey(); }
            if (to == 0) continue;   // an island of its own
            for (int i : p) g.label[i] = to;
            changed = true;
        }
        return changed;
    }

    /**
     * Counts the patches under MIN_PATCH chunks a map and seed give (validateRegions): {as the tiles and border warp give
     * them, after merging, of those on purpose or islands of their own}, with the biomes left in {@code left}.
     */
    public int[] audit(Landmass lm, List<String> left) {
        Grid before = build(lm, false), after = grids.get(lm);
        int[] n = new int[3];
        for (int[] p : patches(before)) if (p.length < MIN_PATCH) n[0]++;
        Set<Integer> keep = deliberate(lm, before);
        for (int[] p : patches(after)) {
            if (p.length >= MIN_PATCH) continue;
            n[1]++;
            boolean island = true;
            for (int i : p) for (int dr = -1; dr <= 1 && island; dr++) for (int dc = -1; dc <= 1; dc++) {
                int r = i / after.w + dr, c = i % after.w + dc;
                if (r < 0 || c < 0 || r >= after.h || c >= after.w) continue;
                short l = after.label[r * after.w + c];
                if (l != 0 && l != after.label[i]) { island = false; break; }
            }
            if (island || Arrays.stream(p).anyMatch(keep::contains)) n[2]++;
            left.add(ids.get(after.label[p[0]] - 1) + " x" + p.length + (island ? " (islet)" : "") + " at "
                    + (after.x0 + (p[0] % after.w) * STEP) + ", " + (after.z0 + (p[0] / after.w) * STEP));
        }
        return n;
    }
}
