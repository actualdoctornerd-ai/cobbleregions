package dev.cobbleregions.world;

import dev.cobbleregions.config.Region;
import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small natural islands scattered over the open ocean. Like the big landmasses, they only raise the
 * continentalness; the natural generator builds their terrain and picks their biomes, beaches included.
 * One possible islet per spacing x spacing cell, placed from a hash of the seed, so the layout is fixed.
 */
public final class Islets {

    public record Islet(double cx, double cz, double radius, double peak) {}

    private final CobbleRegionsConfig.IsletsDef cfg;
    private final List<Landmass> landmasses;
    private final List<Region> exclusions;
    private final long seed;
    private final SimplexNoise edge;
    private final ConcurrentHashMap<Long, Optional<Islet>> cache = new ConcurrentHashMap<>();

    public Islets(CobbleRegionsConfig.IsletsDef cfg, List<Landmass> landmasses, List<Region> exclusions, long seed) {
        this.cfg = cfg;
        this.landmasses = landmasses;
        this.exclusions = exclusions;
        this.seed = seed ^ 0x15_1E75L;
        this.edge = new SimplexNoise(RandomSource.create(this.seed));
    }

    /** The islet whose cell contains this (warped) position, or null. */
    public Islet at(double x, double z) {
        int gx = (int) Math.floor(x / cfg.spacing), gz = (int) Math.floor(z / cfg.spacing);
        long key = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
        Optional<Islet> o = cache.get(key);
        if (o == null) {
            o = Optional.ofNullable(build(gx, gz));
            if (cache.size() > 200_000) cache.clear();
            cache.put(key, o);
        }
        return o.orElse(null);
    }

    private Islet build(int gx, int gz) {
        RandomSource r = RandomSource.create(seed + gx * 73856093L + gz * 19349663L);
        if (r.nextDouble() >= cfg.chance) return null;
        double radius = cfg.minRadius + Math.pow(r.nextDouble(), 1.6) * (cfg.maxRadius - cfg.minRadius); // mostly small
        double margin = radius * 1.6 + 16;
        double room = Math.max(0, cfg.spacing - 2 * margin);
        double cx = gx * cfg.spacing + margin + r.nextDouble() * room;
        double cz = gz * cfg.spacing + margin + r.nextDouble() * room;
        // Keep clear of the region islands and of vanilla (excluded) areas.
        for (Landmass lm : landmasses) {
            double x0 = lm.originX, z0 = lm.originZ, x1 = x0 + (double) lm.cols * lm.cell, z1 = z0 + (double) lm.rows * lm.cell;
            double dx = Math.max(Math.max(x0 - cx, 0), cx - x1), dz = Math.max(Math.max(z0 - cz, 0), cz - z1);
            if (Math.hypot(dx, dz) < cfg.minDistanceFromLand + radius) return null;
        }
        for (Region ex : exclusions) if (ex.outsideDistance(cx, cz) < radius + ex.blend() + 64) return null;
        double size = (radius - cfg.minRadius) / Math.max(1, cfg.maxRadius - cfg.minRadius);
        double peak = cfg.minPeak + (cfg.maxPeak - cfg.minPeak) * (0.6 * size + 0.4 * r.nextDouble());
        return new Islet(cx, cz, radius, peak);
    }

    /**
     * Signed distance (blocks) inside the islet's wobbly coastline: positive on land, negative at sea.
     * Returns -infinity when there is no islet here.
     */
    public double inside(Islet is, double x, double z) {
        double dx = x - is.cx, dz = z - is.cz;
        double wobble = 1 + 0.3 * edge.getValue(x / (is.radius * 0.9), z / (is.radius * 0.9)) + 0.1 * edge.getValue(x / 17.0 + 40, z / 17.0);
        return is.radius * wobble - Math.sqrt(dx * dx + dz * dz);
    }
}
