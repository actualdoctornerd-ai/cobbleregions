package dev.cobbleregions.world;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.CobbleRegionsConfig;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static dev.cobbleregions.world.CobbleRegionsState.*;

/** Part of {@link CobbleRegionsState}: see the class comment there. */
public final class StateBiomes {
    private final CobbleRegionsState host;

    StateBiomes(CobbleRegionsState host) { this.host = host; }

    Holder<Biome> townBiomeAt(int x, int z) {
        Places p = host.placesAt(x, z);
        if (p == null) return null;
        for (Town t : p.towns) {
            double dx = x - t.cx, dz = z - t.cz, d = Math.hypot(dx, dz);
            if (d > t.radius + 70) continue;
            double a = Math.atan2(dz, dx), ph = (t.name.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2;
            double reach = t.radius + 40 + 10 * Math.sin(3 * a + ph) + 6 * Math.sin(5 * a + ph * 2.3);
            if (d > reach) continue;
            var h = host.townBiomes.computeIfAbsent(t, k -> java.util.Optional.ofNullable(townBiome(p, k)));
            if (h.isPresent()) return h.get();
        }
        return null;
    }

    /** The most common land biome among a town's tiles. */
    Holder<Biome> townBiome(Places p, Town t) {
        Map<String, Integer> count = new HashMap<>();
        for (int[] rc : t.cells) {
            var cell = p.lm.cellAtRC(rc[0], rc[1]);
            if (cell == null || cell.base().kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME) continue;
            count.merge(cell.base().biome(), 1, Integer::sum);
        }
        String best = null;
        int n = -1;
        for (var e : count.entrySet()) if (e.getValue() > n || (e.getValue() == n && e.getKey().compareTo(best) < 0)) { best = e.getKey(); n = e.getValue(); }
        return best == null ? null : host.biomes.get(best);
    }

    /** A CAVE_BIOMES biome here: inside its circle, between its minY and maxY and deep under the shaped ground; else null. */
    Holder<Biome> caveBiomeAt(int x, int y, int z) {
        for (CaveArea a : host.caveAreas) {
            CobbleRegionsConfig.CaveBiome d = a.def();
            if (y < d.minY() || y > d.maxY()) continue;
            long dx = x - d.x(), dz = z - d.z();
            if (dx * dx + dz * dz > (long) d.radius() * d.radius()) continue;
            return deepUnderground(x, y, z) ? a.biome() : null;
        }
        return null;
    }

    /**
     * Every sea takes the climate of its nearest land: a warm sea off tropical Hoenn, a frozen one only next to genuinely
     * snowy land (Snowpoint's coast). Minecraft's own ocean temperature noise is random and can put icebergs and ice
     * beside a temperate or tropical coast, so it is replaced everywhere, between the regions too (blended between the
     * two nearest regions by distance). Temperatures are averaged over a wide radius so one cold tile can't flip a patch,
     * and change gradually: warm, lukewarm, ocean, cold; frozen only where most of the land nearby is snowy.
     */
    /** {temperature, share of snowy land} of the coast at (x, z), smooth (seaClimate on a 64-block grid), or null far out. */
    double[] coastClimate(int x, int z) {
        // Smooth: the sea climate on a 64-block grid, bilinear between grid points, read at a position moved by the same
        // warp and dither as land biome borders, so the borders between sea temperatures are natural curves.
        double[] w = host.mask.borderWarp(x, z);
        double gx = w[0] / 64 - 0.5, gz = w[1] / 64 - 0.5;
        int ix = (int) Math.floor(gx), iz = (int) Math.floor(gz);
        double fx = gx - ix, fz = gz - iz, t = 0, snowy = 0, wsum = 0;
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
            int nx = ix + a, nz = iz + b;
            long key = ((long) nx << 32) ^ (nz & 0xFFFFFFFFL);
            float[] tf = host.coastTemps.computeIfAbsent(key, k -> seaClimate(nx * 64 + 32, nz * 64 + 32));
            if (Float.isNaN(tf[0])) continue;
            double wt = (a == 0 ? 1 - fx : fx) * (b == 0 ? 1 - fz : fz);
            t += wt * tf[0]; snowy += wt * tf[1]; wsum += wt;
        }
        if (wsum <= 0) return null;
        return new double[]{t / wsum, snowy / wsum};
    }

    Holder<Biome> climateOcean(WorldMask.Sample s, int x, int z, Holder<Biome> natural) {
        if (host.oceans.isEmpty() || host.places.isEmpty() || !natural.is(net.minecraft.tags.BiomeTags.IS_OCEAN)) return null;
        double[] cl = coastClimate(x, z);
        if (cl == null) return null;
        double t = cl[0], snowy = cl[1];
        boolean deep = natural.unwrapKey().map(kk -> kk.location().getPath().startsWith("deep_")).orElse(false);
        String id = t >= 0.95 ? (deep ? (host.oceans.containsKey("deep_warm_ocean") ? "deep_warm_ocean" : "deep_lukewarm_ocean") : "warm_ocean")
                : t >= 0.7 ? (deep ? "deep_lukewarm_ocean" : "lukewarm_ocean")
                : t >= 0.3 || snowy < 0.6 ? (deep ? "deep_ocean" : "ocean")
                : t >= 0.12 || snowy < 0.8 ? (deep ? "deep_cold_ocean" : "cold_ocean")
                : (deep ? "deep_frozen_ocean" : "frozen_ocean");
        return host.oceans.get(id);
    }

    /**
     * A natural beach takes its kind from the coast's climate, like the sea beside it (climateOcean): snowy beach on a
     * snowy coast, Terralith's gravel beach on a cool one (taiga, cold shrubland), sand elsewhere. Minecraft still decides
     * where the beach strip runs, and its stony shores on steep coasts stay; only the kind follows the map, since
     * Minecraft's own temperature noise doesn't know a region's north is cold (snowy beaches stood by warm forest).
     */
    Holder<Biome> climateShore(int x, int z, Holder<Biome> natural) {
        if (!natural.is(net.minecraft.tags.BiomeTags.IS_BEACH) || host.places.isEmpty()) return natural;
        double[] cl = coastClimate(x, z);
        if (cl == null) return natural;
        String id = cl[0] < 0.3 && cl[1] >= 0.6 ? "snowy_beach" : cl[0] < 0.45 && host.oceans.containsKey("gravel_beach") ? "gravel_beach" : "beach";
        Holder<Biome> h = host.oceans.get(id);
        return h != null ? h : natural;
    }

    /** {temperature, share of snowy land} of the sea at (x, z): every region's coastal land, weighted by distance. */
    float[] seaClimate(int x, int z) {
        double wsum = 0, tsum = 0, ssum = 0;
        for (Places p : host.places) {
            Landmass lm = p.lm;
            double x0 = lm.originX, z0 = lm.originZ, x1 = x0 + (double) lm.cols * lm.cell, z1 = z0 + (double) lm.rows * lm.cell;
            double cx = Math.max(x0, Math.min(x1 - 1, x)), cz = Math.max(z0, Math.min(z1 - 1, z));
            float[] c = landClimate(lm, cx, cz);
            if (Float.isNaN(c[0])) continue;
            double w = 1 / Math.pow(Math.hypot(x - cx, z - cz) + 400, 2);
            wsum += w; tsum += w * c[0]; ssum += w * c[1];
        }
        return wsum == 0 ? new float[]{Float.NaN, 0} : new float[]{(float) (tsum / wsum), (float) (ssum / wsum)};
    }

    /** Average temperature and snowy share of the land within ~14 tiles of (x, z) (nearer tiles count more). */
    float[] landClimate(Landmass lm, double x, double z) {
        int[] rc = lm.rowCol(x, z);
        double fr = (z - lm.originZ) / lm.cell - 0.5, fc = (x - lm.originX) / lm.cell - 0.5;   // exact position in tiles
        double sum = 0, snow = 0, n = 0;
        for (int R = 14, st = 1; R <= 56 && n == 0; R *= 2, st *= 2)   // widen until there is land (open sea far out)
        for (int dr = -R - st; dr <= R + st; dr += st) for (int dc = -R - st; dc <= R + st; dc += st) {
            int r = rc[0] + dr, c = rc[1] + dc;
            double dist = Math.hypot(r - fr, c - fc);
            if (dist > R) continue;
            Landmass.Cell cl = lm.cellAtRC(r, c);
            if (cl == null || cl.base().kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME) continue;
            Holder<Biome> b = host.biomes.get(cl.base().biome());
            if (b == null) continue;
            // nearer tiles count more, fading smoothly to nothing at the edge of the window (no jumps as it moves)
            double edge = 1 - dist / R, w = edge * edge / (1 + dist / 4);
            float bt = b.value().getBaseTemperature();
            sum += w * bt; snow += w * (bt <= 0.15f ? 1 : 0); n += w;
        }
        return n == 0 ? new float[]{Float.NaN, 0} : new float[]{(float) (sum / n), (float) (snow / n)};
    }

    /**
     * Cave biomes (lush caves, dripstone, deep dark) are chosen by depth below the ORIGINAL terrain. Where CobbleRegions
     * levels a town or cuts terrain down, the new surface can sit at a "cave" depth, so a cave biome would show on
     * the surface. They only count well below the actual (shaped) ground.
     */
    /**
     * The cave biome of the cave whose space this is (gen/CaveBiomes): in a chamber, side cavern, trail or grotto (by the
     * cave it belongs to), a cavern, or a cave route (and its entrance passage), from just under its floor to just over
     * its roof, and 6+ blocks under the ground so the surface keeps its own biome; else null.
     */
    Holder<Biome> ownCaveBiome(int x, int y, int z) {
        if (dev.cobbleregions.gen.CaveBiomes.all().isEmpty()) return null;
        Column c = host.column(x, z);
        if (c == Column.NONE) return null;
        String name = null;
        if (c.gridAt(x, y, z) != GridCave.NATURAL) name = c.grid().name;
        else if (c.hallOwner() != null && y >= c.hallFloor() - 6 && y <= c.hallTop() + 4) name = c.hallOwner();
        else if (c.cavern() != null && y >= c.cavernFloor() - 6 && y <= c.cavernTop() + 4) name = c.cavern().name;
        else if (c.tunnel() != null && c.tunnel().isCave() && c.tunnelD() < tunnelHalfWidth(c.tunnel()) + 4
                && y >= c.tunnelFloor() - 6 && y <= c.tunnelFloor() + 20) name = c.tunnel().name;
        Holder<Biome> h = dev.cobbleregions.gen.CaveBiomes.forPlace(name);
        return h != null && y < surfaceAt(x, z, c) - 6 ? h : null;
    }

    /**
     * A named lake's own biome (gen/CaveBiomes.forLake) in its water, from its bed up to LAKE_BIOME_ABOVE over the top
     * water block (a Pokémon on the surface, a rod's bobber); else null. The shore keeps its own biome.
     */
    Holder<Biome> ownLakeBiome(int x, int y, int z) {
        if (dev.cobbleregions.gen.CaveBiomes.all().isEmpty()) return null;
        Places p = host.placesAt(x, z);
        if (p == null) return null;
        Lake lk = p.lakeAt(x, z);
        if (lk == null) return null;
        Holder<Biome> h = dev.cobbleregions.gen.CaveBiomes.forLake(lk.name);
        if (h == null) return null;
        double top = p.waterWork.lakeLevel(lk);
        return y <= top + LAKE_BIOME_ABOVE && y >= top - lk.depth - 8 ? h : null;
    }

    static final int LAKE_BIOME_ABOVE = 4;

    /** Land biomes by column, per thread: a chunk asks for the same 16 columns at every height. */
    private static final class ColumnCache {
        GroundBiomes of;
        final long[] keys = new long[256];
        final String[] biomes = new String[256];
        final boolean[] set = new boolean[256];
    }
    private final ThreadLocal<ColumnCache> groundCache = ThreadLocal.withInitial(ColumnCache::new);

    /** WorldMask.ground at a column, cached. */
    private String groundBiomeAt(Landmass lm, int x, int z) {
        if (lm == null) return null;
        GroundBiomes g = host.mask.ground();
        ColumnCache c = groundCache.get();
        if (c.of != g) { c.of = g; java.util.Arrays.fill(c.set, false); }
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        int i = ((x >> 2) & 15) << 4 | ((z >> 2) & 15);
        if (!c.set[i] || c.keys[i] != key) { c.keys[i] = key; c.biomes[i] = g.at(lm, x, z); c.set[i] = true; }
        return c.biomes[i];
    }

    double surfaceAt(int x, int z, Column col) {
        if (col.flatW() >= 0.3) return col.flatH();
        Places p = host.placesAt(x, z);
        return p == null ? 63 : p.surfaceEstimate(x, z);
    }

    boolean deepUnderground(int x, int y, int z) {
        Column col = host.column(x, z);
        double surface;
        if (col.flatW() >= 0.3) surface = col.flatH();
        else {
            Places p = host.placesAt(x, z);
            surface = p == null ? 63 : p.surfaceEstimate(x, z);
        }
        return y < surface - 12;
    }

    /** The natural biome, except a natural sea takes its coast's climate (no stray cold or frozen ocean by the shore). */
    Holder<Biome> seaOr(WorldMask.Sample s, int x, int z, Holder<Biome> natural) {
        if (s.vanilla() >= 0.5) return natural;
        if (!natural.is(net.minecraft.tags.BiomeTags.IS_OCEAN)) return climateShore(x, z, natural);
        Holder<Biome> sea = climateOcean(s, x, z, natural);
        return sea != null ? sea : natural;
    }

    public Holder<Biome> overrideBiome(int blockX, int blockY, int blockZ, Holder<Biome> natural) {
        if (host.sky != null && blockY >= host.sky.minY()) {
            SkyIslands.Island is = host.sky.at(blockX, blockZ);
            if (is != null && blockY >= is.lowestY() - 4) return host.skyBiomes.get(is.biome() % host.skyBiomes.size());
        }
        Holder<Biome> cave = ownCaveBiome(blockX, blockY, blockZ);   // a major cave's own biome (gen/CaveBiomes)
        if (cave != null) return cave;
        Holder<Biome> lake = ownLakeBiome(blockX, blockY, blockZ);   // a named lake's own biome (P-12, Mt. Chimney's crater)
        if (lake != null) return lake;
        WorldMask.Sample s = host.mask.sample(blockX, blockZ);
        if (s.vanilla() < 0.5 && s.land() < 0.5) {
            Holder<Biome> sea = climateOcean(s, blockX, blockZ, natural);
            if (sea != null) return sea;
        }
        if (s.cell() == null || s.land() <= 0 || s.vanilla() >= 0.5) return seaOr(s, blockX, blockZ, natural);
        if (!host.caveAreas.isEmpty()) {   // cave biomes under game caves, deep underground only (the surface keeps its own)
            Holder<Biome> cb = caveBiomeAt(blockX, blockY, blockZ);
            if (cb != null) return cb;
        }
        // Around a town, one consistent biome (the town tiles' own), in a rounded, slightly wobbly area
        // reaching ~40 blocks past the town. The sea next to a town stays sea (handled above).
        Holder<Biome> cityB = dev.cobbleregions.gen.CityBiome.at(host, blockX, blockZ); // big cities: cobbleregions:city (gen/CityBiome)
        if (cityB != null) return natural.is(CAVE) && deepUnderground(blockX, blockY, blockZ) ? natural : cityB;
        Holder<Biome> tb = townBiomeAt(blockX, blockZ);
        if (tb != null) return natural.is(CAVE) && deepUnderground(blockX, blockY, blockZ) ? natural : tb;
        // The land biome the map gives here (GroundBiomes: land tiles only, no micro-patches, G-15). On a beach ("~") or sea
        // tile's dry land too: there only the natural sea, beach, stony shore, river and deep caves show through.
        String ground = groundBiomeAt(s.landmass(), blockX, blockZ);
        if (ground == null) return seaOr(s, blockX, blockZ, natural);
        if (s.cell().base().kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME && natural.is(net.minecraft.world.level.biome.Biomes.STONY_SHORE)) return natural;
        // Inside a town the town's own ground biome always wins (no river or beach running through it),
        // so its village matches the town; only cave biomes underneath stay natural.
        Column col = host.column(blockX, blockZ);
        boolean inTown = col.town() != null && col.flatW() >= 0.5;
        boolean deepCave = natural.is(CAVE) && deepUnderground(blockX, blockY, blockZ);
        if (inTown) {
            if (deepCave) return natural;
        } else if (col.river() != null && col.hasWater() && !deepCave) {
            // A CobbleRegions river's channel is river (frozen where its land is snowy); the land biome runs right up to it.
            Holder<Biome> land = host.biomes.get(ground);
            float lt = land != null ? land.value().getBaseTemperature() : 0.5f;
            boolean snowy = land != null && lt <= 0.15f;
            // a warm river through tropical land (Terralith's warm river, where the world has it): the land round it on
            // average, not one tile (a hot steppe in cold northern Unova is not tropical)
            boolean warm = false;
            if (!snowy && lt >= 0.95f && host.oceans.containsKey("warm_river")) {
                int nx = Math.floorDiv(blockX, 64), nz = Math.floorDiv(blockZ, 64);
                float[] tf = host.coastTemps.computeIfAbsent(((long) nx << 32) ^ (nz & 0xFFFFFFFFL), k -> seaClimate(nx * 64 + 32, nz * 64 + 32));
                warm = !Float.isNaN(tf[0]) && tf[0] >= 0.95f;
            }
            Holder<Biome> rb = host.oceans.get(snowy ? "frozen_river" : warm ? "warm_river" : "river");
            if (rb != null) return rb;
        } else {
            for (Predicate<Holder<Biome>> k : host.keepNatural)
                if (k.test(natural) && (!natural.is(CAVE) || deepCave)) {
                    // natural sea along the shore takes the coast's climate too (no stray cold or frozen ocean)
                    if (natural.is(net.minecraft.tags.BiomeTags.IS_OCEAN)) { Holder<Biome> sea = climateOcean(s, blockX, blockZ, natural); if (sea != null) return sea; }
                    // Minecraft's own river is frozen where its temperature noise is cold, which knows nothing of the map
                    // (a strip of ice and snow in the meadows below the Pokemon League): frozen only through snowy land
                    if (natural.is(net.minecraft.world.level.biome.Biomes.FROZEN_RIVER)) {
                        Holder<Biome> land = host.biomes.get(ground), river = host.oceans.get("river");
                        if (river != null && land != null && land.value().getBaseTemperature() > 0.15f) return river;
                    }
                    return climateShore(blockX, blockZ, natural);
                }
        }
        Holder<Biome> h = host.biomes.get(ground);
        return h == null ? natural : h;
    }
}
