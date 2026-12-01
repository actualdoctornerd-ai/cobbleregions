package dev.cobbleregions.config;

import com.google.gson.JsonObject;

/** A rectangle or circle in block coordinates, with a soft edge of {@code blend} blocks. */
public record Region(boolean circle, double minX, double minZ, double maxX, double maxZ,
                     double cx, double cz, double radius, double blend) {

    public static Region parse(JsonObject o) {
        String shape = CobbleRegionsConfig.str(o, "shape", o.has("radius") ? "circle" : "rect");
        double blend = Math.max(0, CobbleRegionsConfig.num(o, "blend", 32));
        if (shape.equals("circle")) {
            return new Region(true, 0, 0, 0, 0,
                    CobbleRegionsConfig.num(o, "x", 0), CobbleRegionsConfig.num(o, "z", 0), CobbleRegionsConfig.num(o, "radius", 0), blend);
        }
        double x1 = CobbleRegionsConfig.num(o, "minX", 0), x2 = CobbleRegionsConfig.num(o, "maxX", 0);
        double z1 = CobbleRegionsConfig.num(o, "minZ", 0), z2 = CobbleRegionsConfig.num(o, "maxZ", 0);
        return new Region(false, Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), 0, 0, 0, blend);
    }

    /** Distance outside the region in blocks (0 inside). */
    public double outsideDistance(double x, double z) {
        if (circle) {
            double dx = x - cx, dz = z - cz;
            return Math.max(0, Math.sqrt(dx * dx + dz * dz) - radius);
        }
        double dx = Math.max(Math.max(minX - x, 0), x - maxX);
        double dz = Math.max(Math.max(minZ - z, 0), z - maxZ);
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** 1 inside, fading to 0 over {@code blend} blocks outside. */
    public double weight(double x, double z) {
        double d = outsideDistance(x, z);
        if (d <= 0) return 1;
        if (d >= blend) return 0;
        return 1 - smooth(d / blend);
    }

    public boolean contains(double x, double z) { return outsideDistance(x, z) <= 0; }

    static double smooth(double t) { return t * t * (3 - 2 * t); }
}
