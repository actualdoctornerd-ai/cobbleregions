package dev.cobbleregions.world;

import static dev.cobbleregions.util.Noise.smoothstep;
import dev.cobbleregions.config.Region;
import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.List;

/**
 * The 2D map that decides, for any block column, how much of it is ocean, matrix land, or
 * untouched vanilla. It only ever reshapes the continentalness value; the natural generator
 * (vanilla, COBBLEVERSE, Terralith, ...) still builds terrain, caves, ores and features from it.
 */
public final class WorldMask {

    public final CobbleRegionsConfig cfg;
    public final List<Landmass> landmasses;
    public final long seed;
    private final SimplexNoise warpA, warpB, blendA, blendB, detailA, detailB;
    public final Islets islets; // null when off

    public WorldMask(CobbleRegionsConfig cfg, List<Landmass> landmasses, long seed) {
        this.cfg = cfg;
        this.landmasses = List.copyOf(landmasses);
        this.seed = seed;
        RandomSource r = RandomSource.create(seed ^ 0x71D3_4A2EL);
        this.warpA = new SimplexNoise(r);
        this.warpB = new SimplexNoise(r);
        this.blendA = new SimplexNoise(r);
        this.blendB = new SimplexNoise(r);
        this.detailA = new SimplexNoise(r);
        this.detailB = new SimplexNoise(r);
        this.islets = cfg.islets.enabled ? new Islets(cfg.islets, this.landmasses, cfg.exclusions, seed) : null;
    }

    /** Snapshot of the mask at one column. */
    /** shelf: 1 on the shallow shelf next to land, falling to 0 in the open ocean. */
    public record Sample(double land, double vanilla, double target, double shelf, Landmass landmass, Landmass.Cell cell) {
        public boolean isLand() { return land >= 0.5 && vanilla < 0.5; }
        public boolean isOcean() { return land < 0.5 && vanilla < 0.5; }
        public boolean isVanilla() { return vanilla >= 0.5; }
    }

    /** (x, z) moved by the same border warp, detail and dither as land biome borders (for other borders, e.g. sea climate). */
    public double[] borderWarp(double x, double z) {
        double bx = x, bz = z;
        if (cfg.coastNoiseAmount > 0) { bx += warpX(x, z); bz += warpZ(x, z); }
        if (cfg.blendAmount > 0) {
            bx += blendA.getValue(x / cfg.blendScale, z / cfg.blendScale) * cfg.blendAmount;
            bz += blendB.getValue(x / cfg.blendScale + 13.7, z / cfg.blendScale - 41.1) * cfg.blendAmount;
        }
        if (cfg.blendDetailAmount > 0) {
            bx += detailA.getValue(x / cfg.blendDetailScale, z / cfg.blendDetailScale) * cfg.blendDetailAmount;
            bz += detailB.getValue(x / cfg.blendDetailScale - 7.3, z / cfg.blendDetailScale + 3.9) * cfg.blendDetailAmount;
        }
        if (cfg.blendDither > 0) {
            long h = (long) Math.floor(x / 4) * 0x9E3779B97F4A7C15L ^ (long) Math.floor(z / 4) * 0xC2B2AE3D27D4EB4FL;
            h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
            bx += ((h & 0xFFFF) / 65535.0 * 2 - 1) * cfg.blendDither;
            bz += (((h >>> 16) & 0xFFFF) / 65535.0 * 2 - 1) * cfg.blendDither;
        }
        return new double[]{bx, bz};
    }

    private double warpX(double x, double z) { return warpA.getValue(x / cfg.coastNoiseScale, z / cfg.coastNoiseScale) * cfg.coastNoiseAmount; }
    private double warpZ(double x, double z) { return warpB.getValue(x / cfg.coastNoiseScale + 71.3, z / cfg.coastNoiseScale - 19.7) * cfg.coastNoiseAmount; }

    /** Weight of normal generation far from spawn (config "vanillaBeyond"): 0 near spawn, the landmasses and the remote
     *  league island, rising to 1 past the radius. */
    private double beyond(double x, double z) {
        double sx = cfg.spawnX == null ? 0 : cfg.spawnX, sz = cfg.spawnZ == null ? 0 : cfg.spawnZ;
        double w = smoothstep(cfg.vanillaBeyond, cfg.vanillaBeyond + cfg.vanillaBlend, Math.hypot(x - sx, z - sz));
        if (w <= 0) return 0;
        for (Landmass lm : landmasses)
            w = Math.min(w, smoothstep(cfg.vanillaKeepAway, cfg.vanillaKeepAway + cfg.vanillaBlend, lm.frameDistance(x, z)));
        if (cfg.leagueLink != null && cfg.leagueLink.has("remote")) {
            var r = cfg.leagueLink.getAsJsonObject("remote");
            double rx = r.get("x").getAsDouble() + 56, rz = r.get("z").getAsDouble() + 60;
            w = Math.min(w, smoothstep(600, 600 + cfg.vanillaBlend, Math.hypot(x - rx, z - rz)));
        }
        return w;
    }

    /** Distance from (x, z) to the centre of the league link's remote sky island (gen/LeagueLink); infinite if none. */
    public double leagueRemoteDistance(double x, double z) {
        if (cfg.leagueLink == null || !cfg.leagueLink.has("remote")) return Double.POSITIVE_INFINITY;
        var r = cfg.leagueLink.getAsJsonObject("remote");
        return Math.hypot(x - (r.get("x").getAsDouble() + 56), z - (r.get("z").getAsDouble() + 60));
    }

    public Sample sample(double x, double z) {
        double wx = x, wz = z;
        if (cfg.coastNoiseAmount > 0) {
            wx = x + warpX(x, z);
            wz = z + warpZ(x, z);
        }
        double vanilla = 0;
        for (Region r : cfg.exclusions) vanilla = Math.max(vanilla, r.weight(x, z));
        if (cfg.vanillaBeyond > 0) vanilla = Math.max(vanilla, beyond(x, z));

        double land = 0, target = cfg.coastContinentalness, shelf = 0;
        Landmass best = null;
        double halfCoast = Math.max(1, cfg.coastWidth / 2);
        for (Landmass lm : landmasses) {
            if (!lm.near(wx, wz)) continue;
            double gu = lm.gu(wx), gv = lm.gv(wz);
            double d = lm.sdfBlocks(gu, gv);
            double l = smoothstep(-halfCoast, halfCoast, d);
            // d is negative in the sea: -d = blocks from the coast.
            shelf = Math.max(shelf, 1 - smoothstep(cfg.shelfWidth, cfg.shelfWidth + cfg.slopeWidth, -d));
            double v = smoothstep(0.3, 0.7, lm.vanilla(gu, gv));
            vanilla = Math.max(vanilla, v);
            // The landmass with the most land here wins; otherwise the one whose matrix we're inside.
            if (l > land || (best == null && lm.cellAt(wx, wz) != null)) {
                land = Math.max(land, l);
                target = lm.target(gu, gv, cfg.coastContinentalness);
                best = lm;
            }
        }
        if (islets != null && land < 1) {
            Islets.Islet is = islets.at(wx, wz);
            if (is != null) {
                double e = islets.inside(is, wx, wz);
                double coast = Math.max(4, Math.min(halfCoast, is.radius() * 0.35));
                double l = smoothstep(-coast, coast, e);
                // A small shallow shelf around each islet.
                shelf = Math.max(shelf, 1 - smoothstep(0, Math.min(cfg.shelfWidth, is.radius() * 1.5), -e));
                if (l > land) {
                    land = l;
                    target = cfg.coastContinentalness + (is.peak() - cfg.coastContinentalness) * smoothstep(0, is.radius() * 0.8, e);
                    best = null; // natural biomes
                }
            }
        }
        Landmass.Cell cell = null;
        if (best != null) {
            // Biome borders: two more octaves of warp plus a small per-4x4 dither, so tiles never show as squares.
            double bx = wx, bz = wz;
            if (cfg.blendAmount > 0) {
                bx += blendA.getValue(x / cfg.blendScale, z / cfg.blendScale) * cfg.blendAmount;
                bz += blendB.getValue(x / cfg.blendScale + 13.7, z / cfg.blendScale - 41.1) * cfg.blendAmount;
            }
            if (cfg.blendDetailAmount > 0) {
                bx += detailA.getValue(x / cfg.blendDetailScale, z / cfg.blendDetailScale) * cfg.blendDetailAmount;
                bz += detailB.getValue(x / cfg.blendDetailScale - 7.3, z / cfg.blendDetailScale + 3.9) * cfg.blendDetailAmount;
            }
            if (cfg.blendDither > 0) {
                long h = (long) Math.floor(x / 4) * 0x9E3779B97F4A7C15L ^ (long) Math.floor(z / 4) * 0xC2B2AE3D27D4EB4FL;
                h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
                bx += ((h & 0xFFFF) / 65535.0 * 2 - 1) * cfg.blendDither;
                bz += (((h >>> 16) & 0xFFFF) / 65535.0 * 2 - 1) * cfg.blendDither;
            }
            cell = best.cellSmoothed(bx, bz, cfg.blendSmoothing * best.cell);
            if (cell == null) cell = best.cellAt(wx, wz);
        }
        return new Sample(land, vanilla, target, shelf, best, cell);
    }

    /** The land biome the tiles of `lm` give at a block (Landmass.landBiome behind the border warp), or null. */
    String landBiome(Landmass lm, double x, double z) {
        double[] b = borderWarp(x, z);
        return lm.landBiome(b[0], b[1], cfg.blendSmoothing * lm.cell);
    }

    private volatile GroundBiomes ground;

    /** The land biomes without micro-patches (G-15); laid out on first use (well under a second a region). */
    public GroundBiomes ground() {
        GroundBiomes g = ground;
        if (g == null) synchronized (this) {
            g = ground;
            if (g == null) ground = g = new GroundBiomes(this);
        }
        return g;
    }

    /** The heart of the mod: reshape the natural continentalness at (x, z). Hot path. */
    public double continents(int x, int z, double natural) {
        Sample s = sample(x, z);
        double landValue = s.target + cfg.variation * natural;
        double forced = s.land * landValue + (1 - s.land) * ocean(natural, s.shelf);
        return s.vanilla * natural + (1 - s.vanilla) * forced;
    }

    /** Pull erosion toward the matrix's erosion targets (mountain cells), keeping some natural variation. */
    public double erosion(int x, int z, double natural) {
        double wx = x, wz = z;
        if (cfg.coastNoiseAmount > 0) { wx = x + warpX(x, z); wz = z + warpZ(x, z); }
        for (Landmass lm : landmasses) {
            if (!lm.near(wx, wz)) continue;
            double[] e = lm.erosion(lm.gu(wx), lm.gv(wz));
            if (e == null) continue;
            double w = Math.max(0, Math.min(1, e[1]));
            // Plateau tiles keep almost none of the natural variation: dipping lower would wake vanilla's jaggedness.
            double[] p = lm.plateau(lm.gu(wx), lm.gv(wz));
            double vary = 0.15 * (p == null ? 1 : 1 - 0.8 * p[0]);
            return natural + (e[0] + vary * natural - natural) * w;
        }
        return natural;
    }

    /**
     * Vanilla ridge/weirdness is zero along its rivers. Around atlas rivers it is held to a narrow V (Places.riverRidges)
     * so vanilla's terrain splines, biome climate and aquifer make the river; the atlas only says where it runs.
     */
    public double ridges(int x, int z, double natural) {
        double r = natural;
        for (Landmass lm : landmasses) {
            if (lm.places == null || !lm.places.covers(x, z)) continue;
            double v = lm.places.riverRidges(x, z, natural);
            if (Math.abs(v) < Math.abs(r)) r = v;
        }
        return plateauRidges(x, z, r);
    }

    /**
     * Plateau tiles: pin the ridge noise to the weirdness whose peaks-and-valleys value is the tile's target, so the
     * ground there is uniformly high instead of alternating peaks and valleys. Keeps the natural sign (vanilla folds
     * |weirdness|, so both signs give the same height; the sign only picks biome variants). Same warp as erosion.
     */
    private double plateauRidges(int x, int z, double r) {
        double wx = x, wz = z;
        if (cfg.coastNoiseAmount > 0) { wx = x + warpX(x, z); wz = z + warpZ(x, z); }
        for (Landmass lm : landmasses) {
            if (!lm.hasPlateau() || !lm.near(wx, wz)) continue;
            double[] p = lm.plateau(lm.gu(wx), lm.gv(wz));
            if (p == null) continue;
            // vanilla: peaksAndValleys(w) = 1 - |3|w| - 2|; |w| = (1 + pv) / 3 gives pv on the valley side of the peak
            double target = Math.copySign((1 + p[1]) / 3, r);
            return r + (target - r) * p[0];
        }
        return r;
    }

    /** Natural continent noise (about -1..1) squeezed into the shallow band near land, the deep band far out. */
    public double ocean(double natural, double shelf) {
        double t = (Math.max(-1, Math.min(1, natural)) + 1) * 0.5;
        double deep = cfg.oceanMin + (cfg.oceanMax - cfg.oceanMin) * t;
        double shallow = cfg.shallowMin + (cfg.shallowMax - cfg.shallowMin) * t;
        return deep + (shallow - deep) * shelf;
    }

}
