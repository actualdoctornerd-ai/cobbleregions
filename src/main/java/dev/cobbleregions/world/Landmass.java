package dev.cobbleregions.world;

import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.config.CobbleRegionsConfig.LegendEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One matrix, placed in the world. Row 0 is the north edge (-Z), column 0 the west edge (-X).
 * Each cell covers {@code cell x cell} blocks starting at (originX, originZ).
 *
 * <p>Precomputes, on a grid padded with ocean around the matrix:
 * a signed distance to the coastline (in cells, positive on land), the target continentalness
 * per cell, and the "leave this to vanilla" weight. Sampling bilinearly interpolates these,
 * so the coastline is smooth instead of blocky. Everything is immutable after construction,
 * so it is safe to read from C2ME's worker threads.
 */
public final class Landmass {

    /**
     * force: one entry per {@code &CODE}; each entry is a fallback list, and the first option that exists
     * in the world is placed. An option is a structure id or {@code set:<structure_set id>} (let the
     * pack pick from that set, e.g. set:minecraft:villages).
     */
    public record Cell(String token, LegendEntry base, List<List<String>> force, List<String> deny) {
        public boolean isLand() { return base.kind() == LegendEntry.Kind.BIOME || base.kind() == LegendEntry.Kind.NATURAL; }
    }

    public final String name;
    public final int originX, originZ, cell, rows, cols, pad, w, h;
    public final boolean spawn;
    private final boolean smooth;
    /** Towns, routes, caves, landmarks (null if the landmass has no features/places files). */
    public Places places;
    private final double[] sdf, target, vanilla, erosion, erosionWeight;
    /** Plateau tiles (elevation token {@code 9p}): weight 1 on the tile, and peaks target x weight (see {@link #plateau}). */
    private final double[] plateau, plateauPeaks;
    private final boolean hasPlateau;
    private final Cell[] cells; // rows * cols, unpadded
    private final double minX, minZ, maxX, maxZ;

    private Landmass(String name, int originX, int originZ, int cell, boolean spawn, Cell[][] grid, CobbleRegionsConfig cfg, int[][] elevationLevel, boolean[][] plateauTiles) {
        this.name = name;
        this.originX = originX;
        this.originZ = originZ;
        this.cell = cell;
        this.spawn = spawn;
        this.smooth = cfg.smoothHeights;
        this.rows = grid.length;
        this.cols = rows == 0 ? 0 : grid[0].length;
        // Pad far enough to cover the coast blend and the continental shelf + slope around the land.
        double reach = Math.max(cfg.coastWidth / 2, cfg.shelfWidth + cfg.slopeWidth) + cfg.coastNoiseAmount;
        this.pad = (int) Math.ceil(reach / cell) + 2;
        this.w = cols + 2 * pad;
        this.h = rows + 2 * pad;

        cells = new Cell[rows * cols];
        boolean[] land = new boolean[w * h];
        vanilla = new double[w * h];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Cell cl = grid[r][c];
                cells[r * cols + c] = cl;
                int i = (r + pad) * w + (c + pad);
                land[i] = cl.isLand();
                vanilla[i] = cl.base().kind() == LegendEntry.Kind.VANILLA ? 1 : 0;
            }
        }

        double[] toSea = chamfer(land, true);
        double[] toLand = chamfer(land, false);
        sdf = new double[w * h];
        target = new double[w * h];
        erosion = new double[w * h];
        erosionWeight = new double[w * h];
        plateau = new double[w * h];
        plateauPeaks = new double[w * h];
        boolean[] flat = new boolean[w * h];
        boolean anyPlateau = false;
        if (plateauTiles != null) {
            for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
                int i = (r + pad) * w + (c + pad);
                if (plateauTiles[r][c] && land[i]) { flat[i] = true; anyPlateau = true; }
            }
        }
        hasPlateau = anyPlateau;
        // Tiles from the plateau's edge (1 on its edge tiles), so its middle can rise a little above its rim.
        double[] inPlateau = anyPlateau ? chamfer(flat, true) : null;
        for (int i = 0; i < w * h; i++) {
            sdf[i] = land[i] ? toSea[i] - 0.5 : -(Math.min(toLand[i], 1e6) - 0.5);
            target[i] = cfg.coastContinentalness;
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = (r + pad) * w + (c + pad);
                if (!land[i]) continue;
                double ero = cells[r * cols + c].base().erosion();
                double hgt = cells[r * cols + c].base().height();
                int lvl = elevationLevel == null ? -1 : elevationLevel[r][c];
                if (lvl >= 0) { // the elevation map wins over the legend
                    hgt = cfg.elevationLevels[lvl][0];
                    ero = cfg.elevationLevels[lvl][1];
                }
                if (flat[i]) {
                    ero = cfg.plateauErosion;
                    double rise = clamp01((inPlateau[i] - 1) / cfg.plateauRiseTiles);
                    plateau[i] = 1;
                    plateauPeaks[i] = cfg.plateauPeaksRim + (cfg.plateauPeaksCrown - cfg.plateauPeaksRim) * rise;
                }
                if (!Double.isNaN(ero)) { erosion[i] = ero; erosionWeight[i] = 1; }
                if (!Double.isNaN(hgt)) {
                    target[i] = hgt;
                } else {
                    double t = dev.cobbleregions.util.Noise.smoothstep(0, 1, sdf[i] * cell / Math.max(1, cfg.inlandDistance));
                    target[i] = cfg.coastContinentalness + (cfg.inlandContinentalness - cfg.coastContinentalness) * t;
                }
            }
        }

        minX = originX - (double) pad * cell;
        minZ = originZ - (double) pad * cell;
        maxX = originX + (double) (cols + pad) * cell;
        maxZ = originZ + (double) (rows + pad) * cell;
    }

    /** Distance (in cells, 8-neighbour chamfer) from every cell to the nearest cell where land == !fromLand... */
    private double[] chamfer(boolean[] land, boolean measureToSea) {
        final double INF = 1e9, D = 1, DD = Math.sqrt(2);
        double[] d = new double[w * h];
        for (int i = 0; i < d.length; i++) {
            boolean isTarget = measureToSea ? !land[i] : land[i];
            d[i] = isTarget ? 0 : INF;
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = y * w + x;
            double v = d[i];
            if (x > 0) v = Math.min(v, d[i - 1] + D);
            if (y > 0) {
                v = Math.min(v, d[i - w] + D);
                if (x > 0) v = Math.min(v, d[i - w - 1] + DD);
                if (x < w - 1) v = Math.min(v, d[i - w + 1] + DD);
            }
            d[i] = v;
        }
        for (int y = h - 1; y >= 0; y--) for (int x = w - 1; x >= 0; x--) {
            int i = y * w + x;
            double v = d[i];
            if (x < w - 1) v = Math.min(v, d[i + 1] + D);
            if (y < h - 1) {
                v = Math.min(v, d[i + w] + D);
                if (x < w - 1) v = Math.min(v, d[i + w + 1] + DD);
                if (x > 0) v = Math.min(v, d[i + w - 1] + DD);
            }
            d[i] = v;
        }
        return d;
    }

    public boolean near(double x, double z) { return x >= minX && x < maxX && z >= minZ && z < maxZ; }
    /** Blocks from (x, z) to this landmass's padded frame (0 inside). */
    public double frameDistance(double x, double z) { double dx = Math.max(Math.max(minX - x, 0), x - maxX), dz = Math.max(Math.max(minZ - z, 0), z - maxZ); return Math.sqrt(dx * dx + dz * dz); }

    /** Fractional padded-grid column for block x (cell centres sit on integers). */
    public double gu(double x) { return (x - originX) / cell - 0.5 + pad; }
    public double gv(double z) { return (z - originZ) / cell - 0.5 + pad; }

    public double sdfBlocks(double gu, double gv) { return bilinear(sdf, gu, gv, -pad) * cell; }
    public double target(double gu, double gv, double fallback) { return smooth ? bicubic(target, gu, gv, fallback) : bilinear(target, gu, gv, fallback); }
    public double vanilla(double gu, double gv) { return bilinear(vanilla, gu, gv, 0); }

    /** {erosion target, weight}: weight 0 where no cell sets erosion. */
    public double[] erosion(double gu, double gv) {
        double wgt = smooth ? bicubic(erosionWeight, gu, gv, 0) : bilinear(erosionWeight, gu, gv, 0);
        if (wgt <= 0.02) return null; // same interpolation for weight and sum, so their ratio stays a true average
        // Weighted average of targets over the cells that set one.
        double sum = smooth ? bicubic(erosion, gu, gv, 0) : bilinear(erosion, gu, gv, 0);
        return new double[]{sum / wgt, wgt};
    }

    public boolean hasPlateau() { return hasPlateau; }

    /**
     * {plateau weight, peaks-and-valleys target} at a padded-grid point, or null away from plateau tiles. Bilinear (no
     * bicubic overshoot): full strength between the centres of the plateau's edge tiles, fading out over one tile.
     */
    public double[] plateau(double gu, double gv) {
        if (!hasPlateau) return null;
        double wgt = bilinear(plateau, gu, gv, 0);
        if (wgt <= 0.001) return null;
        return new double[]{Math.min(1, wgt), bilinear(plateauPeaks, gu, gv, 0) / wgt};
    }

    /** Catmull-Rom bicubic: smooth slopes with no creases along tile lines, still passing through each tile's value. */
    private double bicubic(double[] a, double gu, double gv, double outside) {
        // Needs one extra sample on each side: x1-1 .. x1+2 must stay inside the grid.
        if (gu < 1 || gv < 1 || gu >= w - 2 || gv >= h - 2) return bilinear(a, gu, gv, outside);
        int x1 = (int) gu, y1 = (int) gv;
        double fx = gu - x1, fy = gv - y1;
        double[] col = new double[4];
        for (int j = 0; j < 4; j++) {
            int row = (y1 - 1 + j) * w;
            col[j] = cr(a[row + x1 - 1], a[row + x1], a[row + x1 + 1], a[row + x1 + 2], fx);
        }
        return cr(col[0], col[1], col[2], col[3], fy);
    }

    private static double cr(double p0, double p1, double p2, double p3, double t) {
        return p1 + 0.5 * t * (p2 - p0 + t * (2 * p0 - 5 * p1 + 4 * p2 - p3 + t * (3 * (p1 - p2) + p3 - p0)));
    }

    private double bilinear(double[] a, double gu, double gv, double outside) {
        if (gu < 0 || gv < 0 || gu > w - 1 || gv > h - 1) return outside;
        int x0 = Math.min((int) gu, w - 2), y0 = Math.min((int) gv, h - 2);
        double fx = gu - x0, fy = gv - y0;
        int i = y0 * w + x0;
        double top = a[i] + (a[i + 1] - a[i]) * fx;
        double bot = a[i + w] + (a[i + w + 1] - a[i + w]) * fx;
        return top + (bot - top) * fy;
    }

    /** The matrix cell under a (possibly warped) block position, or null outside the matrix. */
    public Cell cellAt(double x, double z) {
        int c = (int) Math.floor((x - originX) / cell);
        int r = (int) Math.floor((z - originZ) / cell);
        if (r < 0 || c < 0 || r >= rows || c >= cols) return null;
        return cells[r * cols + c];
    }

    /**
     * The tile whose biome wins a smooth, distance-weighted vote of the tiles within `radius` blocks.
     * Straight borders stay put, convex corners round off, and a tile poking into its neighbours becomes a
     * tapering spur instead of a square. Returns the winning tile nearest the point (null outside the matrix).
     */
    public Cell cellSmoothed(double x, double z, double radius) {
        if (radius < 1) return cellAt(x, z);
        int c0 = (int) Math.floor((x - radius - originX) / cell), c1 = (int) Math.floor((x + radius - originX) / cell);
        int r0 = (int) Math.floor((z - radius - originZ) / cell), r1 = (int) Math.floor((z + radius - originZ) / cell);
        java.util.Map<String, double[]> votes = new java.util.HashMap<>(8); // token -> {total weight, best single weight, index}
        for (int r = Math.max(0, r0); r <= Math.min(rows - 1, r1); r++) {
            double wz = kernel((originZ + (double) (r + 1) * cell - z) / radius) - kernel((originZ + (double) r * cell - z) / radius);
            if (wz <= 0) continue;
            for (int c = Math.max(0, c0); c <= Math.min(cols - 1, c1); c++) {
                double wx = kernel((originX + (double) (c + 1) * cell - x) / radius) - kernel((originX + (double) c * cell - x) / radius);
                double w = wx * wz;
                if (w <= 0) continue;
                Cell k = cells[r * cols + c];
                double[] v = votes.computeIfAbsent(k.token(), t -> new double[]{0, -1, -1});
                v[0] += w;
                if (w > v[1]) { v[1] = w; v[2] = r * cols + c; }
            }
        }
        double best = -1; int idx = -1;
        for (double[] v : votes.values()) if (v[0] > best + 1e-12) { best = v[0]; idx = (int) v[2]; }
        return idx < 0 ? cellAt(x, z) : cells[idx];
    }

    /**
     * The land biome that wins the same vote ({@link #cellSmoothed}) among the land tiles alone, by biome: sea and beach
     * ("~") tiles have no biome and don't vote. With no land tile within `radius`, the nearest within twelve tiles; else null.
     */
    public String landBiome(double x, double z, double radius) {
        double rad = Math.max(1, radius);
        int c0 = (int) Math.floor((x - rad - originX) / cell), c1 = (int) Math.floor((x + rad - originX) / cell);
        int r0 = (int) Math.floor((z - rad - originZ) / cell), r1 = (int) Math.floor((z + rad - originZ) / cell);
        java.util.Map<String, Double> votes = new java.util.LinkedHashMap<>(8);
        for (int r = Math.max(0, r0); r <= Math.min(rows - 1, r1); r++) {
            double wz = kernel((originZ + (double) (r + 1) * cell - z) / rad) - kernel((originZ + (double) r * cell - z) / rad);
            if (wz <= 0) continue;
            for (int c = Math.max(0, c0); c <= Math.min(cols - 1, c1); c++) {
                LegendEntry base = cells[r * cols + c].base();
                if (base.kind() != LegendEntry.Kind.BIOME) continue;
                double wx = kernel((originX + (double) (c + 1) * cell - x) / rad) - kernel((originX + (double) c * cell - x) / rad);
                if (wx > 0) votes.merge(base.biome(), wx * wz, Double::sum);
            }
        }
        String won = null;
        double best = -1;
        for (var e : votes.entrySet()) if (e.getValue() > best + 1e-12) { best = e.getValue(); won = e.getKey(); }
        if (won != null) return won;
        int[] rc = rowCol(x, z);
        best = Double.MAX_VALUE;
        for (int r = Math.max(0, rc[0] - 12); r <= Math.min(rows - 1, rc[0] + 12); r++)
            for (int c = Math.max(0, rc[1] - 12); c <= Math.min(cols - 1, rc[1] + 12); c++) {
                LegendEntry base = cells[r * cols + c].base();
                if (base.kind() != LegendEntry.Kind.BIOME) continue;
                double d = Math.hypot(originX + (c + 0.5) * cell - x, originZ + (r + 0.5) * cell - z);
                if (d < best) { best = d; won = base.biome(); }
            }
        return won;
    }

    /** Smooth cumulative weight of a bump kernel on [-1, 1]. */
    private static double kernel(double t) {
        if (t <= -1) return 0;
        if (t >= 1) return 1;
        double u = (t + 1) / 2;
        return u * u * u * (u * (u * 6 - 15) + 10);
    }

    /** The matrix cell at a 0-based row and column, or null. */
    public Cell cellAtRC(int r, int c) {
        return r < 0 || c < 0 || r >= rows || c >= cols ? null : cells[r * cols + c];
    }

    public int[] rowCol(double x, double z) {
        return new int[]{(int) Math.floor((z - originZ) / cell), (int) Math.floor((x - originX) / cell)};
    }

    /** Block (x, z) at the centre of each cell that forces a structure, with the structure codes. */
    public Map<long[], List<List<String>>> forcedCells() {
        Map<long[], List<List<String>>> out = new LinkedHashMap<>();
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            Cell cl = cells[r * cols + c];
            if (cl.force().isEmpty()) continue;
            long bx = originX + (long) c * cell + cell / 2;
            long bz = originZ + (long) r * cell + cell / 2;
            out.put(new long[]{bx, bz}, cl.force());
        }
        return out;
    }

    /** Centre of the most-inland land cell, for the world spawn. */
    public long[] spawnPoint() {
        double best = Double.NEGATIVE_INFINITY;
        long[] p = null;
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            int i = (r + pad) * w + (c + pad);
            if (cells[r * cols + c].isLand() && sdf[i] > best) {
                best = sdf[i];
                p = new long[]{originX + (long) c * cell + cell / 2, originZ + (long) r * cell + cell / 2};
            }
        }
        return p;
    }

    // ---------------------------------------------------------------- parsing

    /**
     * Matrix text: one row per line, cells separated by whitespace. A line with no whitespace is
     * read one character per cell (compact form, no '&' combos). Lines starting with '#' and
     * blank lines are ignored. Short rows are padded with ocean.
     * Cell syntax: {@code CODE} or {@code CODE&S1&S2&!S3} where S are structure codes to force,
     * and !S denies a structure code in that cell.
     */
    public static Landmass parse(CobbleRegionsConfig.LandmassDef def, List<String> lines, CobbleRegionsConfig cfg) {
        return parse(def, lines, cfg, null);
    }

    /**
     * elevationLines: optional elevation map, same size as the matrix, one token per cell: a digit 0-9
     * (see CobbleRegionsConfig.elevationLevels) or "." (no override). Whitespace-separated, or one char per
     * cell if a line has no spaces. A digit followed by {@code p} (e.g. {@code 9p}, whitespace form only) also marks a
     * plateau tile: broad smooth high ground instead of crags (CobbleRegionsConfig.plateauErosion).
     */
    public static Landmass parse(CobbleRegionsConfig.LandmassDef def, List<String> lines, CobbleRegionsConfig cfg, List<String> elevationLines) {
        List<List<String>> tokens = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            List<String> row = new ArrayList<>();
            if (line.chars().noneMatch(Character::isWhitespace)) {
                for (int i = 0; i < line.length(); ) {
                    int cp = line.codePointAt(i);
                    row.add(new String(Character.toChars(cp)));
                    i += Character.charCount(cp);
                }
            } else {
                for (String t : line.split("\\s+")) row.add(t);
            }
            tokens.add(row);
        }
        if (tokens.isEmpty()) throw new IllegalArgumentException("matrix '" + def.matrix() + "' is empty");
        int cols = tokens.stream().mapToInt(List::size).max().orElse(0);

        Map<String, Cell> palette = new HashMap<>();
        Cell[][] grid = new Cell[tokens.size()][cols];
        for (int r = 0; r < tokens.size(); r++) {
            List<String> row = tokens.get(r);
            for (int c = 0; c < cols; c++) {
                String tok = c < row.size() ? row.get(c) : ".";
                final int rr = r, cc = c;
                grid[r][c] = palette.computeIfAbsent(tok, t -> parseCell(t, cfg, def, rr, cc));
            }
        }
        int[][] elev = null;
        boolean[][] plateau = null;
        if (elevationLines != null) {
            elev = new int[grid.length][cols];
            plateau = new boolean[grid.length][cols];
            for (int[] row : elev) java.util.Arrays.fill(row, -1);
            int r = 0;
            for (String raw : elevationLines) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (r >= grid.length) break;
                String[] t = line.chars().noneMatch(Character::isWhitespace) ? line.split("") : line.split("\\s+");
                for (int c = 0; c < Math.min(cols, t.length); c++) {
                    String tok = t[c];
                    if (tok.equals(".")) continue;
                    if (!tok.matches("[0-9]p?")) throw new IllegalArgumentException(def.elevation() + " row " + (r + 1) + " col " + (c + 1) + ": '" + tok + "' is not 0-9, 0p-9p or '.'");
                    elev[r][c] = tok.charAt(0) - '0';
                    plateau[r][c] = tok.length() == 2;
                }
                r++;
            }
            if (r != grid.length) dev.cobbleregions.CobbleRegions.LOG.warn("[Cobble Regions] {} has {} rows, the matrix has {}", def.elevation(), r, grid.length);
        }
        return new Landmass(def.name(), def.originX(), def.originZ(), def.cellSize(), def.spawn(), grid, cfg, elev, plateau);
    }

    private static Cell parseCell(String tok, CobbleRegionsConfig cfg, CobbleRegionsConfig.LandmassDef def, int r, int c) {
        String[] parts = tok.split("&");
        String code = parts[0];
        LegendEntry base = switch (code) {
            case "." -> cfg.legend.getOrDefault(".", LegendEntry.OCEAN);
            case "~" -> cfg.legend.getOrDefault("~", LegendEntry.NATURAL);
            case "_" -> cfg.legend.getOrDefault("_", LegendEntry.VANILLA);
            default -> cfg.legend.get(code);
        };
        if (base == null) throw new IllegalArgumentException(where(def, r, c) + "unknown code '" + code + "' (add it to \"legend\")");
        List<List<String>> force = new ArrayList<>();
        List<String> deny = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i];
            boolean neg = p.startsWith("!");
            String sc = neg ? p.substring(1) : p;
            List<String> ids = cfg.structureCodes.get(sc);
            if (ids == null) throw new IllegalArgumentException(where(def, r, c) + "unknown structure code '" + sc + "' (add it to \"structureCodes\")");
            if (neg) deny.addAll(ids);
            else {
                for (String id : ids) {
                    if (id.startsWith("#") || id.endsWith(":*"))
                        throw new IllegalArgumentException(where(def, r, c) + "structure code '" + sc + "' is a tag/wildcard; placing needs exact ids or set:<structure_set>");
                }
                force.add(List.copyOf(ids));
            }
        }
        return new Cell(tok, base, List.copyOf(force), List.copyOf(deny));
    }

    private static String where(CobbleRegionsConfig.LandmassDef def, int r, int c) {
        return def.matrix() + " row " + (r + 1) + " col " + (c + 1) + ": ";
    }

    static double clamp01(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
}
