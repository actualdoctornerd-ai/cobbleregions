package dev.cobbleregions.world;

import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Floating islands over the ocean, independent of Terralith (which COBBLEVERSE leaves disabled by default,
 * and whose sky-island terrain COBBLEVERSE's own noise settings don't include anyway).
 *
 * <p>The world is split into {@code spacing}-sized cells; each cell may hold one island, placed and sized
 * from a hash of the world seed and cell, so the layout is deterministic. An island is a flattish grassy top
 * with a tapering rock underside and noisy edges. Thread-safe: all state is immutable except a cache.
 */
public final class SkyIslands {

    public record Island(double cx, double cz, double radius, double baseY, double depth, int biome) {
        public double topY() { return baseY + 10; }
        public double lowestY() { return baseY - depth; }
    }

    private final CobbleRegionsConfig.SkyIslandsDef cfg;
    private final WorldMask mask;
    private final long seed;
    private final SimplexNoise edge, surface;
    private final ConcurrentHashMap<Long, Optional<Island>> cache = new ConcurrentHashMap<>();

    public SkyIslands(CobbleRegionsConfig.SkyIslandsDef cfg, WorldMask mask, long seed) {
        this.cfg = cfg;
        this.mask = mask;
        this.seed = seed ^ 0x5C1E5L;
        RandomSource r = RandomSource.create(this.seed);
        this.edge = new SimplexNoise(r);
        this.surface = new SimplexNoise(r);
    }

    public double minY() { return cfg.minY - cfg.maxRadius * 0.7 - 8; }
    public double maxY() { return cfg.maxY + 20; }

    private Island islandForCell(int gx, int gz) {
        long key = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
        Optional<Island> o = cache.get(key);
        if (o == null) {
            o = Optional.ofNullable(build(gx, gz));
            if (cache.size() > 200_000) cache.clear();
            cache.put(key, o);
        }
        return o.orElse(null);
    }

    private Island build(int gx, int gz) {
        RandomSource r = RandomSource.create(seed + gx * 341873128712L + gz * 132897987541L);
        if (r.nextDouble() >= cfg.chance) return null;
        double s = cfg.spacing;
        double radius = cfg.minRadius + r.nextDouble() * (cfg.maxRadius - cfg.minRadius);
        // Keep the whole island inside its cell so only this cell can contain a given column.
        double margin = radius * 1.3 + 4;
        double cx = gx * s + margin + r.nextDouble() * Math.max(0, s - 2 * margin);
        double cz = gz * s + margin + r.nextDouble() * Math.max(0, s - 2 * margin);
        double baseY = cfg.minY + r.nextDouble() * (cfg.maxY - cfg.minY);
        double depth = radius * (0.45 + 0.25 * r.nextDouble());
        int biome = r.nextInt(Math.max(1, cfg.biomes.size()));
        // Never over or beside the league link's remote island (its building sits in the sky islands' height range).
        if (mask.leagueRemoteDistance(cx, cz) < radius * (1 + WOBBLE) + 250) return null;
        if (!cfg.overLand) {
            // Only over open ocean: every point of a 16-block grid over the island and a wide ring around it must be
            // ocean (no landmass, no islet or its shelf, nothing excluded), so a small islet can't hide between samples.
            double reach = radius * (1 + WOBBLE) + 48;
            for (double px = cx - reach; px <= cx + reach; px += 16) for (double pz = cz - reach; pz <= cz + reach; pz += 16) {
                if (Math.hypot(px - cx, pz - cz) > reach) continue;
                WorldMask.Sample m = mask.sample(px, pz);
                if (m.land() > 0 || m.vanilla() > 0 || m.shelf() > 0.5) return null;
            }
        }
        return new Island(cx, cz, radius, baseY, depth, biome);
    }

    /**
     * Dev census over an area: island cells that roll an island, how many the old over-ocean test (centre and 8 rim
     * points) let through, and how many of those the full grid test rejects (land, an islet or its shelf underneath).
     */
    public String census(double x0, double z0, double x1, double z1) {
        int rolled = 0, oldOk = 0, newOk = 0, oldOverLand = 0;
        for (int gx = (int) Math.floor(x0 / cfg.spacing); gx <= (int) Math.floor(x1 / cfg.spacing); gx++)
            for (int gz = (int) Math.floor(z0 / cfg.spacing); gz <= (int) Math.floor(z1 / cfg.spacing); gz++) {
                RandomSource r = RandomSource.create(seed + gx * 341873128712L + gz * 132897987541L);
                if (r.nextDouble() >= cfg.chance) continue;
                rolled++;
                double s = cfg.spacing, radius = cfg.minRadius + r.nextDouble() * (cfg.maxRadius - cfg.minRadius), margin = radius * 1.3 + 4;
                double cx = gx * s + margin + r.nextDouble() * Math.max(0, s - 2 * margin), cz = gz * s + margin + r.nextDouble() * Math.max(0, s - 2 * margin);
                boolean old = true;
                for (int i = -1; i < 8 && old; i++) {
                    WorldMask.Sample m = mask.sample(i < 0 ? cx : cx + Math.cos(i * Math.PI / 4) * radius * 1.5, i < 0 ? cz : cz + Math.sin(i * Math.PI / 4) * radius * 1.5);
                    if (m.land() > 0 || m.vanilla() > 0) old = false;
                }
                boolean now = islandForCell(gx, gz) != null;
                if (old) oldOk++;
                if (now) newOk++;
                if (old && !now) {
                    // what the old test missed: anything with land (landmass or islet) under the island itself?
                    boolean land = false;
                    for (double px = cx - radius * 1.4; px <= cx + radius * 1.4 && !land; px += 8) for (double pz = cz - radius * 1.4; pz <= cz + radius * 1.4 && !land; pz += 8)
                        if (Math.hypot(px - cx, pz - cz) <= radius * 1.4 && mask.sample(px, pz).land() > 0.5) land = true;
                    if (land) oldOverLand++;
                }
            }
        return String.format("sky islands in %.0f..%.0f x %.0f..%.0f: %d cells rolled one; old rule placed %d (%d of them over land or an islet), new rule places %d",
                x0, x1, z0, z1, rolled, oldOk, oldOverLand, newOk);
    }

    /** The island whose footprint covers this column, if any. */
    public Island at(double x, double z) {
        Island is = islandForCell((int) Math.floor(x / cfg.spacing), (int) Math.floor(z / cfg.spacing));
        if (is == null) return null;
        return normalizedRadius(is, x, z) < 1 ? is : null;
    }

    /** Largest relative bulge of the coastline. */
    static final double WOBBLE = 0.22;
    /** Rock thinner than this (blocks) is left out, so the rim ends cleanly instead of in thin slivers. */
    static final double MIN_THICKNESS = 4;

    /**
     * Distance from the centre over the coastline radius in that direction. The wobble depends only on the angle
     * (noise sampled around a circle), so the island is star-shaped: one connected body, never detached bits.
     */
    private double normalizedRadius(Island is, double x, double z) {
        double dx = x - is.cx, dz = z - is.cz;
        double a = Math.atan2(dz, dx), ca = Math.cos(a), sa = Math.sin(a);
        double k = 1.6, o = is.cx * 0.001; // per-island offset into the noise
        double n = 0.7 * edge.getValue(ca * k + o, sa * k - o) + 0.3 * edge.getValue(ca * k * 2.7 + 31 + o, sa * k * 2.7 - 17);
        double wobble = 1 + WOBBLE * Math.max(-1, Math.min(1, n));
        return Math.sqrt(dx * dx + dz * dz) / (is.radius * wobble);
    }

    /** Positive inside island rock, negative in the air. Used as max(world density, this). */
    public double density(int x, int y, int z) {
        if (y < minY() || y > maxY()) return -1;
        Island is = islandForCell((int) Math.floor(x / cfg.spacing), (int) Math.floor(z / cfg.spacing));
        if (is == null) return -1;
        double r = normalizedRadius(is, x, z);
        if (r >= 1) return -1;
        double top = is.baseY + 3 + 7 * (1 - r * r) + 3 * surface.getValue(x / 48.0, z / 48.0);
        double bottom = is.baseY - is.depth * Math.pow(1 - r, 1.4) * (0.8 + 0.2 * surface.getValue(x / 21.0 + 9, z / 21.0));
        if (top - bottom < MIN_THICKNESS) return -1;
        double d = Math.min(top - y, y - bottom);
        return Math.max(-1, Math.min(1, d / 6));
    }

    public String biomeId(Island is) { return cfg.biomes.get(is.biome); }

    public List<Island> near(double x, double z, double radius) {
        List<Island> out = new ArrayList<>();
        int g0x = (int) Math.floor((x - radius) / cfg.spacing), g1x = (int) Math.floor((x + radius) / cfg.spacing);
        int g0z = (int) Math.floor((z - radius) / cfg.spacing), g1z = (int) Math.floor((z + radius) / cfg.spacing);
        for (int gx = g0x; gx <= g1x; gx++) for (int gz = g0z; gz <= g1z; gz++) {
            Island is = islandForCell(gx, gz);
            if (is != null) out.add(is);
        }
        out.sort((a, b) -> Double.compare(dist2(a, x, z), dist2(b, x, z)));
        return out;
    }

    private static double dist2(Island i, double x, double z) { return (i.cx - x) * (i.cx - x) + (i.cz - z) * (i.cz - z); }
}
