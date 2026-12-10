package dev.cobbleregions.world;

import static dev.cobbleregions.util.Noise.smoothstep;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.gen.HeightEstimator;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static dev.cobbleregions.world.Places.*;

/** Part of {@link Places}: see the class comment there. */
public final class TownShape {
    private final Places host;

    TownShape(Places host) { this.host = host; }

    /**
     * How much of the town's flat level applies here (0..1). A village's plate (a disc fixed from the map) or a city build's
     * mask is level, plus MASK_MARGIN, then blends into the terrain over maskBlend blocks. Both are known before anything
     * is laid out, so the ground never changes under a village after its layout (K-11 step 1).
     */
    public double townWeight(Town t, double x, double z) {
        return 1 - smoothstep(MASK_MARGIN, MASK_MARGIN + t.maskBlend, plateDistance(t, x, z));
    }

    /** Blocks from (x, z) to the town's level ground (0 inside): a village's plate, a city's mask, else its tiles. */
    public double plateDistance(Town t, double x, double z) {
        int[][] mk = t.mask;
        if (mk != null) return maskDistance(t, x, z);
        if (t.city == null) return Math.max(0, Math.hypot(x - t.cx, z - t.cz) - t.plateR);
        return townDistance(t, x, z);   // a city whose build isn't planned (its village fallback): its tiles
    }

    /** The nearest point {x, z} of the town's level ground (plateDistance's plate, mask or tiles) to (x, z). */
    double[] nearestPlatePoint(Town t, double x, double z) {
        if (t.mask == null && t.city == null) {
            double r = Math.hypot(x - t.cx, z - t.cz);
            return r <= t.plateR || r <= 0 ? new double[]{x, z} : new double[]{t.cx + (x - t.cx) / r * t.plateR, t.cz + (z - t.cz) / r * t.plateR};
        }
        double best = Double.MAX_VALUE;
        double[] at = {x, z};
        if (t.mask != null) for (int[] b : t.mask) {
            double nx = Math.max(b[0], Math.min(b[2] + 1, x)), nz = Math.max(b[1], Math.min(b[3] + 1, z)), d = Math.hypot(nx - x, nz - z);
            if (d < best) { best = d; at = new double[]{nx, nz}; }
        }
        else for (int[] c : t.cells) {
            double x0 = host.lm.originX + (double) c[1] * host.lm.cell, z0 = host.lm.originZ + (double) c[0] * host.lm.cell;
            double nx = Math.max(x0, Math.min(x0 + host.lm.cell, x)), nz = Math.max(z0, Math.min(z0 + host.lm.cell, z)), d = Math.hypot(nx - x, nz - z);
            if (d < best) { best = d; at = new double[]{nx, nz}; }
        }
        return at;
    }

    /** Whether a box (block coords) lies on the town's level ground: inside its plate (or a city's mask) plus the margin. */
    public boolean onPlate(Town t, int minX, int minZ, int maxX, int maxZ) {
        for (int[] q : new int[][]{{minX, minZ}, {maxX, minZ}, {minX, maxZ}, {maxX, maxZ}})
            if (townWeight(t, q[0], q[1]) < 0.999) return false;
        return true;
    }

    /** Plate blend widths from the relief round each village's plate (the terrain is known now). */
    void setPlateBlends() {
        for (Town t : host.towns) {
            if (t.city != null || t.onWater) continue;
            int level = townHeight(t);
            double relief = 0, r = t.plateR + MASK_MARGIN + 12;
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                relief = Math.max(relief, Math.abs(host.estimate(t.cx + Math.cos(a) * r, t.cz + Math.sin(a) * r) - level));
            }
            t.maskBlend = Math.max(PLATE_BLEND_MIN, Math.min(PLATE_BLEND_MAX, PLATE_BLEND_MIN + 1.5 * relief));
        }
    }

    /** Blocks inside the landmass's coastline beyond which natural ground under sea level is an inland basin, not the sea
     *  (the same margin the road profile uses for open sea). */
    static final double INLAND_FROM_COAST = 8;

    /** Blocks beside a harbour mouth over which its channel through the ring rises back to the ring's ground. */
    static final int MOUTH_SIDE = 12;

    /** A city harbour's seabed (and the dredged ring round a coastal build): 5 to 9 under the sea's surface, rolling. */
    double harbourBed(double x, double z) {
        return host.seaLevel() - 7 + 2 * dev.cobbleregions.util.Noise.value2(x / 24, z / 24, 0x4A7B0B5EL);
    }

    /**
     * A town's levelling never builds land out into the sea. Where the natural ground is under water, the blend ring (and,
     * for a city build, the flat margin round its box) only shapes the seabed: a village's ring rises to a shelf two blocks
     * under the water, so its shore steps down at the edge of its built ground; a city's dredges the water beside its box
     * to at least 4 deep, so its quays drop straight into the sea and a harbour basin in the build opens onto it. The
     * ring used to raise the sea to the town level: a solid grass rim round Goldenrod that closed its basin into a pond.
     */
    double seaSide(Town t, double x, double z, double w, double h) {
        if (t.city == null && w >= 0.999) return h;      // a village's built ground and its margin stay land
        int[] bb = t.buildBox;
        var hb = t.harbour;
        boolean port = t.city != null && hb != null && townHeight(t) - 1 <= host.seaLevel() + 5;   // CityBuild.placeCity's coastal
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        // The build's own box (blocks minX..maxX: the old "<= max + 1" raised a 1-wide wall of land along a build's east and
        // south edges, across Lilycove's and Slateport's harbour mouths). Its harbour is the sea's: a seabed like the one
        // outside, not land the build digs out (that left a flat sand floor square to the basin: T-10's "big tile").
        if (bb != null ? x >= bb[0] && x < bb[2] + 1 && z >= bb[1] && z < bb[3] + 1
                : t.city != null && t.mask != null && maskDistance(t, x, z) <= 0) {
            return port && hb.applyAsInt(ix, iz) == 0 ? Math.min(h, Math.min(naturalNear(x, z), harbourBed(x, z))) : h;
        }
        double nat = naturalNear(x, z);
        double ground = shoreGround(t, x, z, w, h, nat);
        // In front of a port city's harbour mouth the ring is a channel at the basin's floor out to the ring's last quarter,
        // narrowing back to the ground over MOUTH_SIDE blocks either side: the ring kept the natural ground there (land
        // under the build reached it through naturalNear's 8-block grid, and spits of shore lay in front of the mouth), and
        // the lane ran on it, a 2-wide causeway across Goldenrod's harbour mouth (T-10).
        if (port) {
            int side = hb.applyAsInt(ix, iz);
            if (side < MOUTH_SIDE) {
                double cut = (1 - smoothstep(0, MOUTH_SIDE, side)) * Math.min(1, 4 * w);
                double floor = Math.min(nat, harbourBed(x, z));
                return Math.min(ground, ground + (floor - ground) * cut);
            }
        }
        return ground;
    }

    /**
     * seaSide's ground off a harbour mouth's channel. Every height goes through it, however deep: heights more than 2 under
     * the sea used to be left as the ring had them, so where the ring's own slope passed that depth the dredged seabed met it
     * in a wall, a lip 8 blocks high all round a port (T-35).
     */
    private double shoreGround(Town t, double x, double z, double w, double h, double nat) {
        // Only the open sea is sea. Low natural ground inside the island (an inland basin under sea level) is land the town
        // levels like any other: Saffron's lane and its Route 5 exit lay in such a basin, were dredged to sea level - 6
        // and the aquifer flooded them, so the lane had a 60-block gap of water and the road ran as planks on it (W-01/W-02).
        if (host.lm.sdfBlocks(host.lm.gu(x), host.lm.gv(z)) >= INLAND_FROM_COAST) return h;
        if (t.city != null) {
            if (nat >= host.seaLevel()) return h;              // land: the ring as before
            // the seabed runs level with a harbour basin's floor at the build's edge and blends back to the natural seabed
            // across the ring: one continuous floor through a basin's mouth. Dredged only: a deeper seabed stays as deep,
            // as the channel does (raised to the basin's floor, it stood as a wall along the channel's side)
            double bed = Math.min(nat, harbourBed(x, z));
            return Math.min(h, nat + (bed - nat) * Math.min(1, w));
        }
        if (nat >= host.seaLevel() - 2) return h;
        return Math.min(h, nat + (host.seaLevel() - 2 - nat) * w);
    }

    public void setTownMask(Town t, List<int[]> boxes, boolean fixed) {
        if (boxes.isEmpty()) return;
        int[][] mk = boxes.toArray(new int[0][]);
        double relief = 0;
        int level = host.estimator == null ? 0 : townHeight(t);
        if (host.estimator == null) relief = MASK_BLEND_MAX; // planned before the terrain is known (a city build): the widest blend
        else for (int[] b : mk) for (double[] q : new double[][]{{b[0] - 12, b[1] - 12}, {b[2] + 12, b[1] - 12}, {b[0] - 12, b[3] + 12}, {b[2] + 12, b[3] + 12},
                {(b[0] + b[2]) / 2.0, b[1] - 16}, {(b[0] + b[2]) / 2.0, b[3] + 16}, {b[0] - 16, (b[1] + b[3]) / 2.0}, {b[2] + 16, (b[1] + b[3]) / 2.0}})
            relief = Math.max(relief, Math.abs(host.estimate(q[0], q[1]) - level));
        t.maskBlend = Math.max(MASK_BLEND_MIN, Math.min(MASK_BLEND_MAX, MASK_BLEND_MIN + 1.5 * relief));
        t.fixedMask = fixed;
        t.mask = mk;
    }

    /** Natural ground height near (x, z): the estimate on an 8-block grid, interpolated (cheap enough for every column). */
    double naturalNear(double x, double z) {
        int gx = (int) Math.floor(x / 8) * 8, gz = (int) Math.floor(z / 8) * 8;
        double fx = (x - gx) / 8, fz = (z - gz) / 8;
        double a = host.estimate(gx, gz), b = host.estimate(gx + 8, gz), c = host.estimate(gx, gz + 8), d = host.estimate(gx + 8, gz + 8);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    /** Blocks from (x, z) to the town's tiles (0 inside them). */
    public double distanceToTown(Town t, double x, double z) { return townDistance(t, x, z); }

    /** How far a box (block coords) reaches beyond the town's plate: the largest distance of its corners and edge midpoints. */
    public double boxOutsideTown(Town t, int minX, int minZ, int maxX, int maxZ) {
        double mx = (minX + maxX) / 2.0, mz = (minZ + maxZ) / 2.0, worst = 0;
        double[][] pts = {{minX, minZ}, {maxX, minZ}, {minX, maxZ}, {maxX, maxZ}, {mx, minZ}, {mx, maxZ}, {minX, mz}, {maxX, mz}};
        for (double[] p : pts) worst = Math.max(worst, plateDistance(t, p[0], p[1]));
        return worst;
    }

    double townDistance(Town t, double x, double z) {
        double best = Double.MAX_VALUE;
        for (int[] c : t.cells) {
            double x0 = host.lm.originX + (double) c[1] * host.lm.cell, z0 = host.lm.originZ + (double) c[0] * host.lm.cell;
            double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + host.lm.cell));
            double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + host.lm.cell));
            best = Math.min(best, Math.hypot(dx, dz));
            if (best == 0) break;
        }
        return best;
    }

    /** A port's streets over the sea's surface: quays two to three blocks clear of the water. */
    static final int PORT_STREETS = 3;

    /** A village with a pier on its shore (the map's ports). */
    private boolean pierTown(Town t) {
        if (t.city != null || t.onWater) return false;
        for (Port q : host.ports) if (q.pier && t.name.equals(q.town)) return true;
        return false;
    }

    /** A town sits at the median natural height of its centre and footprint, never below sea level. */
    public int townHeight(Town t) {
        Integer h = t.height;
        if (h != null) return h;
        List<Integer> hs = new ArrayList<>();
        hs.add(host.estimate(t.cx, t.cz));
        for (int[] c : t.cells) hs.add(host.estimate(host.cx(c[1]), host.cz(c[0])));
        hs.sort(Integer::compare);
        int v = Math.max(host.seaLevel() + 2, hs.get(hs.size() / 2));
        // A port's quays stand just over the water: at the land's height its harbour was a pool walled in above the sea
        // (Goldenrod's, ten blocks up). A village with a pier likewise: at the land's height its plate ended in a sheer bank
        // over the pier (Cinnabar's, 15 blocks: T-27).
        if (t.port || pierTown(t)) v = Math.min(v, host.seaLevel() + PORT_STREETS);
        if (t.overSea > 0) v = host.seaLevel() + t.overSea + 1;
        if (host.estimator != null) t.height = v;   // before the terrain is known the estimate is a placeholder: don't keep it
        return v;
    }
}
