package dev.cobbleregions.gen;

import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * R-02: a route without a surface of its own takes its biome's road (Palettes.fromBiome), planned along the whole route
 * instead of column by column. The biome is read every STEP blocks on the centre line at the road's planned height; a
 * stretch shorter than MIN_RUN takes the surface of its longer neighbour. Painting the biome of each column swapped the
 * road to another surface for a few blocks wherever a small biome patch (or the snow line on a climb) touched it, then
 * back (playtest 09.18.42 north of Saffron). The plan depends only on the route, its planned grade and the biome source,
 * so every chunk and thread gets the same answer.
 */
public final class RoadSurfaces {
    private RoadSurfaces() {}

    /** Blocks between biome samples along a route. */
    static final double STEP = 8;
    /** Shortest stretch of one surface (blocks); shorter ones merge into a neighbour. */
    static final double MIN_RUN = 64;

    /** The biome at a block position (the generator's biome source, so every chunk sees the same). */
    public interface BiomeAt { Holder<Biome> at(int x, int y, int z); }

    private static final Map<Road, String[]> PLANS = Collections.synchronizedMap(new WeakHashMap<>());

    /** The planned surface words (as Palettes.road takes them) at arc length s of route r. */
    public static String at(Places pl, Road r, double s, BiomeAt biomes) {
        String[] p = PLANS.get(r);
        if (p == null) {
            p = plan(pl, r, biomes);
            PLANS.put(r, p);
        }
        int k = (int) Math.round(Math.max(0, Math.min(p.length - 1, s / STEP)));
        return p[k];
    }

    private static String[] plan(Places pl, Road r, BiomeAt biomes) {
        double L = r.length();
        int n = Math.max(1, (int) Math.ceil(L / STEP) + 1);
        String[] key = new String[n];
        for (int k = 0; k < n; k++) {
            double s = Math.min(L, k * STEP);
            double[] q = r.at(s);
            int x = (int) Math.floor(q[0]), z = (int) Math.floor(q[1]), y = Places.surfaceY(pl.roadHeightAt(r, s)) + 1;
            Holder<Biome> b = biomes.at(x, y, z);
            key[k] = Palettes.fromBiome(b, b.value().coldEnoughToSnow(new BlockPos(x, y, z)));
        }
        int minRun = (int) Math.ceil(MIN_RUN / STEP);
        // Merge the shortest too-short run into its longer neighbour, until every run is long enough (or one is left).
        while (true) {
            int bestA = -1, bestB = -1;
            for (int a = 0; a < n; ) {
                int b = a;
                while (b + 1 < n && key[b + 1].equals(key[a])) b++;
                if (b - a + 1 < minRun && !(a == 0 && b == n - 1) && (bestA < 0 || b - a < bestB - bestA)) { bestA = a; bestB = b; }
                a = b + 1;
            }
            if (bestA < 0) break;
            int left = 0, right = 0;
            for (int j = bestA - 1; j >= 0 && key[j].equals(key[bestA - 1]); j--) left++;
            for (int j = bestB + 1; j < n && key[j].equals(key[bestB + 1]); j++) right++;
            String into = bestA == 0 ? key[bestB + 1] : bestB == n - 1 ? key[bestA - 1] : right > left ? key[bestB + 1] : key[bestA - 1];
            for (int j = bestA; j <= bestB; j++) key[j] = into;
        }
        return key;
    }
}
