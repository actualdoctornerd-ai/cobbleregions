package dev.cobbleregions.world;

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

/**
 * Towns, routes, cave routes and landmarks of one landmass, from its features overlay
 * ({@code <region>.features.txt}) and places file ({@code <region>.places.json}).
 *
 * <p>Geometry is in block coordinates and immutable. Heights (town level, road grade, tunnel floors)
 * come from the natural terrain and are estimated lazily the first time a chunk needs them, then cached.
 */
public final class Places {

    public static final double TOWN_BLEND = 24;   // blocks over which a town's flat ground blends out
    /** Around a laid-out village: flat this far past its pieces, then blended out over 24-48 blocks (more against steep ground). */
    public static final double MASK_MARGIN = 4, MASK_BLEND_MIN = 28, MASK_BLEND_MAX = 64;
    /**
     * A village's flattening fades to nothing between these distances from its start chunk: chunks within 8 chunks of it are
     * only shaped after the village is laid out, so nothing farther may depend on the layout (or on its absence).
     */
    public static final double MASK_REACH_FADE = 72, MASK_REACH = 127;   // a long fade: a short one left a straight N-S/E-W seam (ridge) round towns
    public static final double ROAD_MARGIN = 8;   // blocks of embankment beside a road
    public static final double DEFAULT_ROAD_WIDTH = 12, DEFAULT_TUNNEL_WIDTH = 9, ROAD_NARROWING = 4, MIN_ROAD_WIDTH = 4;
    /** Routes narrow to this half width (5 blocks wide) as they reach a town, over TOWN_TAPER blocks, to merge into its streets. */
    public static final double TOWN_HALF_WIDTH = 2.5, TOWN_TAPER = 80;

    public final Landmass lm;
    final String[] tokens; // features overlay, rows*cols
    final Object[] owner;  // cell -> Town / Road / Tunnel / Landmark that owns it (for allow lists)
    public final List<Town> towns = new ArrayList<>();
    public final List<Road> roads = new ArrayList<>();
    public final List<Tunnel> tunnels = new ArrayList<>();
    public final List<Landmark> landmarks = new ArrayList<>();
    public final List<Cavern> caverns = new ArrayList<>();
    public final List<River> rivers = new ArrayList<>();
    public final List<Lake> lakes = new ArrayList<>();
    public final List<Pad> pads = new ArrayList<>();
    public final List<Port> ports = new ArrayList<>();
    /** A Surf route's line in blocks (places.json routes with kind "sea"), for gen/SeaRoutes. */
    public record SeaRoute(String name, double[] x, double[] z) {}
    public final List<SeaRoute> seaRoutes = new ArrayList<>();
    /** Where a route splits into branches to several buildings (e.g. the two Leagues at Indigo Plateau): a signpost there. */
    public final List<Fork> forks = new ArrayList<>();
    /** x, z: the split; ux, uz: the direction of arrival; labels/dirs: each branch's name and direction (unit x, z). */
    public record Fork(String name, double x, double z, double ux, double uz, List<String> labels, List<double[]> dirs) {}
    private final List<int[]>[] index; // cell -> list of {kind, objectIndex, segmentIndex}
    private volatile HeightEstimator estimator;
    private final Map<Long, Integer> heightCache = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------------------------ model

    public static final class Town {
        public final String name;
        public final List<int[]> cells = new ArrayList<>(); // [row, col] 0-based
        public double cx, cz;
        public final List<String> village;
        public final List<List<String>> inserts; // gym first, then buildings; each a fallback list
        public final List<String> allow;
        public int maxBuildings; // 0 = no cap
        public List<String> require = List.of(); // piece-name patterns the village must contain
        public boolean big;       // a big city: paved approach roads
        /** A packaged city build placed instead of the village (gen/Cities), e.g. "saffron"; null for a village. */
        public String city;
        public boolean hasGym;    // inserts.get(0) is the town's gym
        /** A town on the open sea (a floating village): no land is raised or flattened under it. */
        public boolean onWater;
        /** Short narrow roads from each route's end to the nearest village street: {ax, az, bx, bz}, with the route. */
        volatile double[][] connectors;
        volatile Road[] connectorRoads;
        volatile int[][] waystoneSpots; // candidate {x, z, facing 0=N 1=E 2=S 3=W}, best first
        public int[][] waystoneSpots() { return waystoneSpots; }
        /** Spots right beside the Pokemon Center's entrance {x, z, facing, door y}, best first, when the Center has no waystone of its own. */
        public volatile int[][] centerSpots;
        public double radius;     // rough radius of its cells, in blocks
        volatile Integer height;
        /**
         * The ground actually built on (village pieces and inserted buildings, or a city build's box), as boxes
         * {minX, minZ, maxX, maxZ}: once known, only this (plus MASK_MARGIN, blended out over maskBlend blocks) is
         * flattened instead of the town's whole tile square. Null until the village is laid out.
         */
        public volatile int[][] mask;
        public volatile double maskBlend = MASK_BLEND_MIN;
        /** A city build's mask is fixed from the start (no reach limit around the village start chunk). */
        public volatile boolean fixedMask;
        /** A city build's own box {minX, minZ, maxX, maxZ} (its mask also covers the lane round it); null for a village. */
        public volatile int[] buildBox;
        Town(String name, List<String> village, List<List<String>> inserts, List<String> allow) {
            this.name = name; this.village = village; this.inserts = inserts; this.allow = allow;
        }
    }

    public static final class Road {
        public final String name;
        final double halfWidth;
        public final String surface;
        final double[] nx, nz;      // control nodes
        final Object[] nodeAnchor;  // Town (height = town level), Tunnel (entrance), or null
        final double[] px, pz, pt;  // smoothed polyline, pt = position along nodes (fractional index)
        final Double[] nodeHeight;
        Road(String name, double halfWidth, String surface, double[] nx, double[] nz, Object[] anchor, double[][] poly) {
            this.name = name; this.halfWidth = halfWidth; this.surface = surface;
            this.nx = nx; this.nz = nz; this.nodeAnchor = anchor;
            this.px = poly[0]; this.pz = poly[1]; this.pt = poly[2];
            this.nodeHeight = new Double[nx.length];
            this.ps = new double[px.length];
            double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (int i = 0; i < px.length; i++) {
                if (i > 0) ps[i] = ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
                minX = Math.min(minX, px[i]); maxX = Math.max(maxX, px[i]); minZ = Math.min(minZ, pz[i]); maxZ = Math.max(maxZ, pz[i]);
            }
            this.minX = minX; this.minZ = minZ; this.maxX = maxX; this.maxZ = maxZ;
        }
        final double[] ps;                          // arc length at each polyline point
        public volatile double padS = Double.NaN;   // arc length of the route's Pokemon Center pad, if any
        /** Road grade every {@link #profileStep} blocks along the route (smoothed, grade-limited), once estimated. */
        volatile double[] profile;
        double profileStep;
        double[] depth; // |grade - natural ground| per profile sample
        /** A bridge route by design (atlas "bridge": Route 12's boardwalk, Cycling Road, Nugget Bridge): crosses the sea on a deck. */
        public boolean bridgeRoute;
        /** A short road to a cave mouth (atlas "connector", tools/convert_atlas.py cave_connectors): it cuts through the
         *  hillside to the mouth instead of being lifted over the top (MAX_CUT) or bored through. */
        public boolean connector;
        /** Stretches over open sea on an ordinary route {start s, end s}: a Surf gap, no road is built there. */
        volatile double[][] seaGaps = new double[0][];
        public boolean seaGapAt(double s) {
            for (double[] g : seaGaps) { if (s < g[0]) return false; if (s <= g[1]) return true; }
            return false;
        }
        /** Bridge spans {start s, end s, style (1 wood, 2 stone), deepest drop}, sorted by start. */
        volatile double[][] spans = new double[0][];
        /** The ground the profile was planned over (one sample per profileStep), for the probe's report. */
        volatile double[] plannedGround;
        /** The bridge span at arc length s, or null. */
        public double[] spanAt(double s) {
            for (double[] sp : spans) { if (s < sp[0]) return null; if (s <= sp[1]) return sp; }
            return null;
        }
        public double[][] spans() { return spans; }
        /** Short tunnels through ridges {start s, end s} and their passages (profile() fills both). */
        volatile double[][] bores = new double[0][];
        volatile Tunnel[] boreTunnels = new Tunnel[0];
        int boreAt(double s) { double[][] b = bores; for (int i = 0; i < b.length; i++) if (s >= b[i][0] && s <= b[i][1]) return i; return -1; }
        final double minX, minZ, maxX, maxZ;        // bounding box of the centre line

        public double halfWidth() { return halfWidth; }
        /** What each end is anchored to (Town, Tunnel, LandPad, Junction or none), for audits. */
        public String endKinds() {
            Object a = nodeAnchor[0], b = nodeAnchor[nodeAnchor.length - 1];
            return (a == null ? "free" : a.getClass().getSimpleName()) + "/" + (b == null ? "free" : b.getClass().getSimpleName());
        }
        /** Half width at arc length s: narrows towards each end that runs into a town. */
        public double halfWidthAt(double s) {
            double min = Math.min(halfWidth, TOWN_HALF_WIDTH), f = 1;
            if (startTown() != null) f = Math.min(f, smoothstep(0, TOWN_TAPER, s));
            if (endTown() != null) f = Math.min(f, smoothstep(0, TOWN_TAPER, length() - s));
            double w = min + (halfWidth - min) * f;
            for (double t : turns()) w = Math.max(w, halfWidth + SWITCHBACK_WIDEN * (1 - smoothstep(SWITCHBACK_LANDING, SWITCHBACK_LANDING + 14, Math.abs(s - t))));
            return w;
        }
        private volatile double[] turnS;
        /** Arc lengths of the switchback turns (midway between each pinned entry/exit pair, or the single turn point). */
        double[] turns() {
            double[] t = turnS;
            if (t != null) return t;
            List<Double> out = new ArrayList<>();
            for (int i = 0; i < nodeAnchor.length; i++) {
                if (!isTurn(nodeAnchor[i])) continue;
                if (i + 1 < nodeAnchor.length && isTurn(nodeAnchor[i + 1])) { out.add((nodeArc(this, i) + nodeArc(this, i + 1)) / 2); i++; }
                else out.add(nodeArc(this, i));
            }
            t = out.stream().mapToDouble(Double::doubleValue).toArray();
            turnS = t;
            return t;
        }
        static boolean isTurn(Object a) { return "switchback".equals(a) || "descent".equals(a); }
        public double length() { return ps[ps.length - 1]; }
        public Town startTown() { return nodeAnchor.length > 0 && nodeAnchor[0] instanceof Town t ? t : null; }
        public Town endTown() { return nodeAnchor.length > 0 && nodeAnchor[nodeAnchor.length - 1] instanceof Town t ? t : null; }
        /** True if the centre line comes within `margin` blocks of the box. */
        public boolean near(double x0, double z0, double x1, double z1, double margin) {
            return maxX >= x0 - margin && minX <= x1 + margin && maxZ >= z0 - margin && minZ <= z1 + margin;
        }
        /** {x, z, tx, tz} at arc length s (tangent normalised). */
        public double[] at(double s) {
            s = Math.max(0, Math.min(length(), s));
            int lo = 0, hi = ps.length - 1;
            while (hi - lo > 1) { int mid = (lo + hi) >>> 1; if (ps[mid] <= s) lo = mid; else hi = mid; }
            double L = ps[hi] - ps[lo], t = L > 0 ? (s - ps[lo]) / L : 0;
            double dx = px[hi] - px[lo], dz = pz[hi] - pz[lo], d = Math.hypot(dx, dz);
            if (d < 1e-9) { dx = 1; dz = 0; d = 1; }
            return new double[]{px[lo] + (px[hi] - px[lo]) * t, pz[lo] + (pz[hi] - pz[lo]) * t, dx / d, dz / d};
        }
    }

    /**
     * The village at this town has been laid out: join each route that ends here to the nearest street
     * piece (boxes {minX, minZ, maxX, maxZ}) with a short narrow road.
     */
    public void connectTown(Town t, List<int[]> streets) {
        List<double[]> cs = new ArrayList<>();
        List<Road> rs = new ArrayList<>();
        for (Road r : roads) {
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? r.startTown() : r.endTown()) != t) continue;
                double[] e = r.at(end == 0 ? 0 : r.length());
                double bx = 0, bz = 0, best = Double.MAX_VALUE;
                for (int[] b : streets) {
                    // Aim for the street's centre line (its long axis), not its very edge. R-03: a street piece's box is
                    // wider than its paving (11 wide for a 3-wide cobbled street at Viridian), and aiming anywhere 2 inside
                    // the box left the connector ending on the grass beside the street, 1-3 blocks short of it.
                    double mx = (b[0] + b[2]) / 2.0 + 0.5, mz = (b[1] + b[3]) / 2.0 + 0.5;
                    boolean alongZ = b[3] - b[1] >= b[2] - b[0];
                    double x0 = alongZ ? mx : Math.min(b[0] + 2, mx), x1 = alongZ ? mx : Math.max(b[2] - 2, mx);
                    double z0 = alongZ ? Math.min(b[1] + 2, mz) : mz, z1 = alongZ ? Math.max(b[3] - 2, mz) : mz;
                    double qx = Math.max(x0, Math.min(x1, e[0])), qz = Math.max(z0, Math.min(z1, e[1]));
                    double d = Math.hypot(qx - e[0], qz - e[1]);
                    if (d < best) { best = d; bx = qx; bz = qz; }
                }
                if (best < 1 || best > 4 * lm.cell) continue;
                cs.add(new double[]{e[0], e[1], bx, bz});
                rs.add(r);
            }
        }
        t.connectorRoads = rs.toArray(new Road[0]);
        t.connectors = cs.toArray(new double[0][]);
        // Waystone spots: just outside the streets nearest the town centre, facing the street.
        List<int[]> near = new ArrayList<>(streets);
        near.sort(java.util.Comparator.comparingDouble(b -> Math.hypot((b[0] + b[2]) / 2.0 - t.cx, (b[1] + b[3]) / 2.0 - t.cz)));
        List<int[]> spots = new ArrayList<>();
        for (int[] b : near.subList(0, Math.min(8, near.size()))) {
            int mx = (b[0] + b[2]) / 2, mz = (b[1] + b[3]) / 2;
            int[][] sides = {{mx, b[1] - 2, 2}, {b[2] + 2, mz, 3}, {mx, b[3] + 2, 0}, {b[0] - 2, mz, 1}};
            for (int[] sp : sides) {
                boolean inside = false;
                for (int[] o : streets) if (sp[0] >= o[0] - 1 && sp[0] <= o[2] + 1 && sp[1] >= o[1] - 1 && sp[1] <= o[3] + 1) { inside = true; break; }
                if (!inside) spots.add(sp);
            }
        }
        t.waystoneSpots = spots.toArray(new int[0][]);
    }

    /**
     * A city build is planned at this town: join each route that ends here to the exit `target` picks for it (a point
     * on the city's edge, or null to leave that route as it is) with a short narrow road.
     */
    public void connectCity(Town t, java.util.function.BiFunction<Road, double[], double[]> target) {
        List<double[]> cs = new ArrayList<>();
        List<Road> rs = new ArrayList<>();
        for (Road r : roads) {
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? r.startTown() : r.endTown()) != t) continue;
                double[] e = r.at(end == 0 ? 0 : r.length());
                double[] b = target.apply(r, e);
                if (b == null || Math.hypot(b[0] - e[0], b[1] - e[1]) < 1) continue;
                cs.add(new double[]{e[0], e[1], b[0], b[1]});
                rs.add(r);
            }
        }
        t.connectorRoads = rs.toArray(new Road[0]);
        t.connectors = cs.toArray(new double[0][]);
        t.waystoneSpots = new int[0][];
    }

    /** The nearest big city whose edge is within `dist` blocks, as {distance to its edge}, or NaN. */
    public double bigCityDistance(double x, double z, double dist) {
        double best = Double.NaN;
        for (Town t : towns) {
            if (!t.big) continue;
            double d = Math.max(0, Math.hypot(x - t.cx, z - t.cz) - t.radius);
            if (d <= dist && (Double.isNaN(best) || d < best)) best = d;
        }
        return best;
    }

    public static final class Tunnel {
        public final String name, style;
        final double halfWidth;
        final double[] px, pz, ps; // polyline and arc length
        final double ax, az, bx, bz; // entrances (first/last E cell centres)
        volatile Double floorA, floorB;
        Cavern endA, endB; // a tunnel may end inside a cavern instead of at a surface entrance
        Double[] ground;   // natural ground at each polyline point (lazy), to keep the tunnel underground
        /** A cave route (not a ridge bore under a road): its surface ends get a mound with an arched mouth (see column). */
        boolean cave;
        /** Per surface end (lazy): how far the floor ramps from the mouth down to its covered depth, and how far the level
         *  approach in front of the mouth reaches (see rampLength, apronLength). */
        volatile Double rampA, rampB, apronA, apronB;
        /** A cave route's grade-limited floor every ~FLOOR_STEP blocks (lazy, see floorProfile). */
        volatile double[] profile;
        /** Prototype (C-04): natural chambers open round this cave route's middle stretch (see hall). */
        boolean natural;
        Tunnel(String name, String style, double halfWidth, double[][] poly, double ax, double az, double bx, double bz) {
            this.name = name; this.style = style; this.halfWidth = halfWidth;
            this.px = poly[0]; this.pz = poly[1]; this.ps = poly[2];
            this.ax = ax; this.az = az; this.bx = bx; this.bz = bz;
        }
        public double length() { return ps[ps.length - 1]; }
        public boolean isCave() { return cave; }
        /** Whether arc length s is within `d` blocks of a surface mouth (an end that isn't inside a cavern). */
        public boolean nearSurfaceEnd(double s, double d) { return endA == null && s < d || endB == null && length() - s < d; }
        public double halfWidth() { return halfWidth; }
        /** Whether the start (a) or the end of the route opens at the surface (not inside a cavern). */
        public boolean surfaceEnd(boolean a) { return a ? endA == null : endB == null; }
        /** The centreline point at arc length s and the unit direction there: {x, z, dx, dz}. */
        public double[] pointAt(double s) {
            int i = 0;
            while (i < ps.length - 2 && ps[i + 1] < s) i++;
            double seg = Math.max(1e-9, ps[i + 1] - ps[i]), f = Math.max(0, Math.min(1, (s - ps[i]) / seg));
            double dx = px[i + 1] - px[i], dz = pz[i + 1] - pz[i], len = Math.max(1e-9, Math.hypot(dx, dz));
            return new double[]{px[i] + dx * f, pz[i] + dz * f, dx / len, dz / len};
        }
    }

    /**
     * anchor: null (the structure's own height), "sea" (bottom `depth` blocks below sea level, e.g. a floating island
     * set down into the sea), "underwater" (as seabed, but sunk further where needed so its top stays
     * 3+ blocks under the sea surface), "ground"/"seabed" (bottom `depth` blocks below the solid ground or seabed
     * at its centre), "pad" (bottom on a levelled pad), "entrance" (detected entrance floor on a levelled pad),
     * or "buried" (top `depth` blocks below the ground); without: piece types or template names to drop;
     * centre: shift it sideways so its middle (not its corner) is on the landmark.
     */
    public record Landmark(String name, double x, double z, List<String> structure, List<String> allow,
                           String anchor, int depth, List<String> without, boolean centre, LandPad pad, int rotation) {}

    /**
     * A levelled pad under a landmark: flat discs (x, z, radius in blocks) at one height, blending into the natural
     * ground over `blend` blocks. Pads with the same group share one height (e.g. both Indigo Plateau leagues).
     */
    public static final class LandPad {
        public final String group;
        final double[][] circles;
        final double blend;
        LandPad(String group, double[][] circles, double blend) { this.group = group; this.circles = circles; this.blend = blend; }
    }
    public final List<LandPad> landPads = new ArrayList<>();

    /** Block box {minX, minZ, maxX, maxZ} of a landmark pad's whole group, blend ring included, or null. */
    /** Whether (x, z) is on a landmark pad's level disc or within `extra` blocks of it (no trees start there). */
    public boolean nearLandPad(double x, double z, double extra) {
        for (LandPad o : landPads) for (double[] c : o.circles) if (Math.hypot(x - c[0], z - c[1]) <= c[2] + extra) return true;
        return false;
    }

    /**
     * Whether (x, z) is on a cave mouth's level approach or within `extra` blocks of it (or of the mouth itself), so no
     * tree grows there: a mangrove rooted in the Whirl Islands entrance stood in the mouth like a step, and an oak grew
     * ten blocks into the open cut of the Dark Cave entrance.
     */
    static final double MOUTH_CUT = 32; // how far into a mouth the cut may still be open to the sky

    public boolean nearCaveMouth(double x, double z, double extra) {
        if (estimator == null) return false;
        for (Tunnel t : tunnels) {
            if (!t.cave) continue;
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? t.endA : t.endB) != null) continue;
                double[] m = mouthDir(t, end == 0);
                if (Math.hypot(x - m[0], z - m[1]) > MAX_APRON + APRON_FADE + t.halfWidth + APRON_SIDE + extra) continue;
                double ahead = (x - m[0]) * m[2] + (z - m[1]) * m[3];
                double lat = Math.abs((x - m[0]) * m[3] - (z - m[1]) * m[2]);
                if (ahead >= -MOUTH_CUT - extra && ahead <= apronLength(t, end == 0) + APRON_FADE + extra
                        && lat <= t.halfWidth + APRON_SIDE + extra) return true;
            }
        }
        return false;
    }

    public int[] landPadArea(String landmarkName) {
        LandPad lp = null;
        for (Landmark l : landmarks) if (l.name().equals(landmarkName)) lp = l.pad();
        if (lp == null) return null;
        double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        for (LandPad o : landPads) if (o.group.equals(lp.group)) for (double[] c : o.circles) {
            double r = c[2] + o.blend;
            x0 = Math.min(x0, c[0] - r); z0 = Math.min(z0, c[1] - r); x1 = Math.max(x1, c[0] + r); z1 = Math.max(z1, c[1] + r);
        }
        return new int[]{(int) x0, (int) z0, (int) x1, (int) z1};
    }
    private final Map<String, Integer> padHeights = new ConcurrentHashMap<>();

    /**
     * A town harbour: a pier from the shore in front of the town cell (x, z = its centre) out to sea in direction
     * (dx, dz), a lighthouse at the pier head and a small boat moored beside it if asked. plan is filled in by gen/PortDecorator.
     */
    public static final class Port {
        public final String name, town;
        public final double x, z;
        public final int dx, dz;
        public final boolean pier, boat;
        /** null: none; "head": at the pier head; "N"/"S"/"E"/"W": on the shore at that end of the town's sea edge. */
        public final String lighthouse;
        public volatile Object plan;
        public Port(String name, String town, double x, double z, int dx, int dz, boolean pier, String lighthouse, boolean boat) {
            this.name = name; this.town = town; this.x = x; this.z = z; this.dx = dx; this.dz = dz; this.pier = pier; this.lighthouse = lighthouse; this.boat = boat;
        }
    }

    /** A big underground room under a set of cells: flat floor `depth` blocks below the ground, domed roof. */
    public static final class Cavern {
        public final String name, style;
        public final List<String> structure; // optional, placed on the floor
        final boolean[] member;
        public final double cx, cz, depth, height;
        /** The structure's bottom sits this many blocks below the floor (e.g. tunnels at its foot open onto the floor). */
        public int sink;
        /** An underground lake: the floor drops `pool` blocks and fills with water, except a dry island of radius `island`
         *  round the centre (the structure stands on it) and a ledge along the walls (where the cave routes come in). */
        public double pool, island = 18;
        /** Prototype (C-04): carved as natural chambers (see cavernHall) instead of one flat room. */
        boolean natural;
        /** The dry floor's level (cavernFloor), once worked out; NaN before. */
        public double baseFloor() { Double f = floor; return f == null ? Double.NaN : f; }
        volatile Double floor;
        Cavern(String name, String style, List<String> structure, boolean[] member, double cx, double cz, double depth, double height) {
            this.name = name; this.style = style; this.structure = structure; this.member = member;
            this.cx = cx; this.cz = cz; this.depth = depth; this.height = height;
        }
    }

    /**
     * A river channel along a line. Each point may give a water level (top water block Y); levels are
     * interpolated along the river, so it can run downhill from the mountains to the sea. Without levels
     * the water is at sea level.
     */
    public static final class River {
        public final String name;
        final double halfWidth;
        final double[] px, pz, pt; // pt = fractional point index along the smoothed line
        final double[] levels;     // per original point, or null
        volatile double[] fitted;  // levels kept 2 blocks under the natural ground and falling toward the mouth (lazily)
        volatile double[] arc;     // arc length at each line point (lazily; reset when the line moves)
        /** The segments that carry water: first..last-1 (the ends are trimmed where they reach onto a cave mouth). */
        volatile int first = 0, last = Integer.MAX_VALUE;
        int lastSeg() { return Math.min(last, px.length - 1); }
        River(String name, double halfWidth, double[][] poly, double[] levels) {
            this.name = name; this.halfWidth = halfWidth; this.px = poly[0]; this.pz = poly[1]; this.pt = poly[2]; this.levels = levels;
        }
        double arcAt(int s, double f) {
            double[] a = arc;
            if (a == null) {
                a = new double[px.length];
                for (int i = 1; i < px.length; i++) a[i] = a[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
                arc = a;
            }
            int t = Math.min(s + 1, a.length - 1);
            return a[s] + (a[t] - a[s]) * f;
        }
    }

    /** A lake at any height: a basin under a set of cells, filled with water to `level` (top water block Y). */
    public static final class Lake {
        public final String name;
        final boolean[] member;
        public final double level, depth;
        /** Round lake (radius > 0): wobbly circle around (cx, cz); bank = width of the slope up to the natural ground. */
        double cx, cz, radius, bank = LAKE_BANK, below = Double.NaN, rimQuantile = 0.2;
        volatile Double rimLevel; // level from `below` (blocks under the natural ground around its rim), worked out lazily
        volatile double[] rimH;   // natural ground just outside the shore, every 30 degrees (round lakes), worked out lazily
        /** The lake-guardian structure standing in this lake (Legendary Monuments' Verity/Valor/Acuity), or null. Set
         *  once when the world's plan is built (CobbleRegionsState), so every chunk sees the same value. */
        public volatile String guardian;
        /** Whether the guardian's own lake surface is ice, so the whole lake freezes evenly; worked out lazily. */
        public volatile Boolean frozen;
        /** The lake's fluid: "water", or "lava" for a volcano's crater (Mt. Chimney). */
        public String fluid = "water";
        Lake(String name, boolean[] member, double level, double depth) { this.name = name; this.member = member; this.level = level; this.depth = depth; }
    }

    public static final double LAKE_BANK = 14;
    /** Round lakes: the shore slopes 1 in LAKE_SLOPE from just above the water to the natural ground (at least `bank`, at
     *  most LAKE_BANK_MAX blocks wide), then fades into the terrain over LAKE_FADE blocks: no rim ring, no cliff. */
    public static final double LAKE_SLOPE = 3, LAKE_BANK_MAX = 120, LAKE_FADE = 12;

    /** A levelled spot beside a route (for its Pokemon Center), at the road's height there. */
    public static final class Pad {
        public final Road road;
        public final double x, z, s, radius;
        public final int side;
        public volatile Object plan; // filled in by the placer (template, rotation, origin)
        volatile Double level;       // padLevel, once the terrain is known
        /** A city gatehouse's pad (gen/SuburbBand), not a route Pokemon Center's. */
        public final boolean gate;
        Pad(Road road, double x, double z, double s, double radius, int side) { this(road, x, z, s, radius, side, false); }
        Pad(Road road, double x, double z, double s, double radius, int side, boolean gate) {
            this.road = road; this.x = x; this.z = z; this.s = s; this.radius = radius; this.side = side; this.gate = gate;
        }
    }

    public static final double PAD_RADIUS = 15, PAD_BLEND = 10, PAD_BLEND_MAX = 36, PAD_OFFSET = 15;

    private static final ThreadLocal<Boolean> NO_PADS = ThreadLocal.withInitial(() -> false);

    /**
     * A pad's level: the shaped road surface at the road point beside it (the final ground there: profile, lifting, ridge
     * cuts, corridors of other roads and towns), not the bare profile, so the pad never sits blocks below or above its road.
     */
    public double padLevel(Pad pd) {
        Double v = pd.level;
        if (v != null) return v;
        double[] q = pd.road.at(pd.s);
        double prof = roadHeightAt(pd.road, pd.s), lv = prof;
        NO_PADS.set(true);
        try {
            Column c = column((int) Math.floor(q[0]), (int) Math.floor(q[1]));
            // not where the road dives into a tunnel (Route 5's Underground Path by Saffron): the shaped ground there is the
            // cutting down to the passage, 13 blocks under the land the gatehouse beside it stands on
            boolean bore = c.tunnel() != null && c.tunnelD() < 12;
            if (c.flatW() >= 0.999 && !c.onBridge() && !c.hasWater() && !bore) lv = c.flatH();
        } finally { NO_PADS.set(false); }
        if (estimator != null) {
            pd.level = lv;
            CobbleRegions.LOG.info("[Cobble Regions] {}: Pokemon Center pad at road level {} (profile {}, {} apart)", pd.road.name,
                    String.format("%.1f", lv), String.format("%.1f", prof), String.format("%.1f", Math.abs(lv - prof)));
        }
        return lv;
    }

    /**
     * A city gatehouse's levelled lot beside its route (centre `off` blocks from the road's centre line): shaped like a
     * Pokemon Center pad, at the shaped road surface beside it, so the gatehouse stands at the road's level with the
     * ground blended round it instead of on the natural slope (gatehouses floated on dirt plinths beside city exits).
     */
    public Pad addGatePad(Road r, double s, int side, double off, double radius) {
        double[] q = r.at(s);
        Pad p = new Pad(r, q[0] - q[3] * side * off, q[1] + q[2] * side * off, s, radius, side, true);
        pads.add(p);
        int i = pads.size() - 1;
        double m = radius + PAD_BLEND_MAX + 2;
        addArea(new int[]{6, i, -1}, col(p.x - m), row(p.z - m), col(p.x + m), row(p.z + m));
        return p;
    }

    /** Adds a pad on `side` of the road at arc length s, its centre PAD_OFFSET blocks beyond the road edge. */
    public Pad addPad(Road r, double s, int side) {
        double[] q = r.at(s);
        double off = r.halfWidthAt(s) + PAD_OFFSET;
        Pad p = new Pad(r, q[0] - q[3] * side * off, q[1] + q[2] * side * off, s, PAD_RADIUS, side);
        pads.add(p);
        int i = pads.size() - 1;
        double m = PAD_RADIUS + PAD_BLEND_MAX + 2;
        addArea(new int[]{6, i, -1}, col(p.x - m), row(p.z - m), col(p.x + m), row(p.z + m));
        return p;
    }

    /**
     * How much a roadside pad on `side` at arc length s would have to move the natural ground (R-05): the largest
     * difference between the ground at the road there (about the pad's level) and the natural ground over the pad's disc (centre,
     * half radius and rim, 8 directions). NaN while the terrain isn't known.
     */
    public double padRelief(Road r, double s, int side) { return padRelief(r, s, side, false); }

    /**
     * padRelief, from the natural height at the nearest 8-block grid node of each point (one height estimate each, not
     * four). `quick` looks only at the centre and four rim points: the cheap first pass over a route's sites, so only
     * the most promising few get the full 8-direction, two-ring look (R-05 startup cost).
     */
    public double padRelief(Road r, double s, int side, boolean quick) {
        if (estimator == null) return Double.NaN;
        double[] q = r.at(s);
        double off = r.halfWidthAt(s) + PAD_OFFSET;
        double cx = q[0] - q[3] * side * off, cz = q[1] + q[2] * side * off;
        // the natural ground at the road point stands in for the road's grade there (the profile of every route, computed at
        // startup for this, took minutes)
        int road = (int) naturalNode(q[0], q[1], Integer.MIN_VALUE);
        double lv = Math.max(seaLevel(), road), worst = Math.abs(Math.max(seaLevel(), naturalNode(cx, cz, road)) - lv);
        for (double rad : quick ? new double[]{PAD_RADIUS} : new double[]{PAD_RADIUS / 2, PAD_RADIUS})
            for (int k = 0; k < 8; k += quick ? 2 : 1) {
                double a = k * Math.PI / 4;
                worst = Math.max(worst, Math.abs(Math.max(seaLevel(), naturalNode(cx + Math.cos(a) * rad, cz + Math.sin(a) * rad, road)) - lv));
            }
        return worst;
    }

    /**
     * The natural height at the 8-block grid node nearest (x, z), for scoring pad sites only: scanned from 40 blocks
     * above `hint` (the ground at the road) instead of from the world top, and kept in its own cache so it never stands
     * in for the full-scan heights the rest of the planning uses. MIN_VALUE: the full scan (shared cache).
     */
    private double naturalNode(double x, double z, int hint) {
        long gx = Math.round(x / 8) * 8, gz = Math.round(z / 8) * 8;
        if (hint == Integer.MIN_VALUE) return estimate(gx, gz);
        HeightEstimator e = estimator;
        if (e == null) return 64;
        long key = (gx << 32) ^ (gz & 0xFFFFFFFFL);
        Integer h = padSiteHeights.get(key);
        if (h == null) { h = e.surface((int) gx, (int) gz, hint); padSiteHeights.put(key, h); }
        return h;
    }

    private final Map<Long, Integer> padSiteHeights = new ConcurrentHashMap<>();

    /**
     * R-07 ragged edges, on by default (-Dcobbleregions.padBlend=false turns them off): route and landmark pads and
     * cave-mouth mounds blend like natural ground instead of reading as smooth round grassy mounds. Their blend rings get
     * ragged edges (edgeNoise), keep more of the natural ground's own shape (density mixed over the outer two thirds of
     * the ring, not the outer eighth), mounds get lumpy flanks, and their steep parts stay bare rock
     * (SurfacePaintMixin, {@link #artificialSlope}).
     */
    public static final boolean PAD_NATURAL = !"false".equalsIgnoreCase(System.getProperty("cobbleregions.padBlend"));
    static final double MOUND_LUMP = 3;   // blocks of lumps on a mouth mound's flank (R-07)

    /** A pad's blend width factor: 1 (the round ring), or between 0.6 and 1 along a ragged edge (R-07). */
    private static double padEdge(double x, double z) { return PAD_NATURAL ? 0.8 + 0.2 * edgeNoise(x, z, 6) : 1; }

    /** How soon a pad ring takes over the ground's shape from the natural density (see RING_CONTROL). */
    private static double padControl() { return PAD_NATURAL ? 3 : RING_CONTROL; }

    /** Smooth value noise in about [-1, 1]: two octaves with 28- and 11-block cells; `salt` picks an independent field. */
    static double edgeNoise(double x, double z, int salt) {
        return 0.65 * valueNoise(x / 28, z / 28, salt) + 0.35 * valueNoise(x / 11, z / 11, salt * 31 + 7);
    }

    private static double valueNoise(double fx, double fz, int salt) {
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx); tz = tz * tz * (3 - 2 * tz);
        double a = lattice(ix, iz, salt), b = lattice(ix + 1, iz, salt), c = lattice(ix, iz + 1, salt), d = lattice(ix + 1, iz + 1, salt);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    private static double lattice(int ix, int iz, int salt) {
        long h = ix * 0x9E3779B97F4A7C15L ^ iz * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32;
        return (h >>> 11) * 0x1.0p-53 * 2 - 1;
    }

    /**
     * Whether (x, z) lies on the made slope of a levelled pad (a route Pokemon Center's or a landmark's blend ring, not its
     * level disc) or on the flank of a cave mouth's mound (not over its passage): ground whose steep parts should show
     * rock like a natural hillside, not grass laid over the cut (R-07; false when PAD_NATURAL is switched off).
     */
    public boolean artificialSlope(int x, int z) {
        if (!PAD_NATURAL) return false;
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return false;
        for (int[] ref : index[r * lm.cols + c]) {
            switch (ref[0]) {
                case 6 -> {
                    Pad pd = pads.get(ref[1]);
                    double d = Math.hypot(x - pd.x, z - pd.z);
                    if (d > pd.radius + 1 && d < pd.radius + PAD_BLEND_MAX) return true;
                }
                case 7 -> {
                    LandPad lp = landPads.get(ref[1]);
                    double d = Double.MAX_VALUE;
                    for (double[] dc : lp.circles) d = Math.min(d, Math.hypot(x - dc[0], z - dc[1]) - dc[2]);
                    if (d > 1 && d < lp.blend) return true;
                }
                case 8 -> {
                    Tunnel t = tunnels.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
                    if (p[0] > t.halfWidth + 3 && p[0] < t.halfWidth + MOUND_SIDE) {
                        double sArc = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1];
                        if (mouthMound(t, s, p, sArc, x, z) > naturalNear(x, z) + 1) return true;
                    }
                }
                default -> { }
            }
        }
        return false;
    }

    /** Road grade (surface height) at arc length s: the smoothed, grade-limited profile. */
    public double roadHeightAt(Road r, double s) {
        double[] p = profile(r);
        double f = Math.max(0, Math.min(p.length - 1, s / r.profileStep));
        int i = (int) Math.floor(f);
        if (i >= p.length - 1) return p[p.length - 1];
        double t = f - i;
        return p[i] * (1 - t) + p[i + 1] * t;
    }

    /** How far along a town's blend ring a road's grade takes over from the ring's surface before a cave mouth (blocks). */
    static final double MOUTH_RING_EASE = 32;
    /** How far before a bridge's end the road's grade takes over from a town ring's surface (blocks). */
    static final double BRIDGE_RING_EASE = 12;
    /** Blocks before a bridge's end over which the road's core is held at its own grade. */
    static final double BRIDGE_END_HOLD = 8;
    /** A road's deck over the sea past a bridge span's end takes that span's style within this many blocks of it. */
    static final double OFFSHORE_DECK_STYLE = 48;

    /** Distance along road r from arc length s to an end of it at a cave route's surface mouth (infinite if none). */
    private double mouthDistance(Road r, double s) {
        double best = Double.POSITIVE_INFINITY;
        int last = r.nx.length - 1;
        for (int i : new int[]{0, last}) {
            if (!(r.nodeAnchor[i] instanceof Tunnel tu) || !tu.cave) continue;
            boolean atA = Math.hypot(r.nx[i] - tu.ax, r.nz[i] - tu.az) < 1;
            if (!tu.surfaceEnd(atA)) continue;
            best = Math.min(best, Math.abs(s - (i == 0 ? 0 : r.length())));
        }
        return best;
    }

    /** Distance along road r from arc length s to its nearest bridge span (0 on the span, infinite if it has none). */
    private static double spanDistance(Road r, double s) {
        double best = Double.POSITIVE_INFINITY;
        for (double[] sp : r.spans) best = Math.min(best, s < sp[0] ? sp[0] - s : s > sp[1] ? s - sp[1] : 0);
        return best;
    }

    /** Whether road r ends at one of tunnel t's surface mouths. */
    private static boolean endsAt(Road r, Tunnel t) {
        return t != null && (r.nodeAnchor[0] == t || r.nodeAnchor[r.nx.length - 1] == t);
    }

    /** Widest a river gets against its planned half width (riverHalfWidth), and its deepest rounded bed (blocks). */
    static final double RIVER_WIDTH_MAX = 1.42, RIVER_MAX_DEPTH = 4;

    /**
     * A river's half width at fractional point s + f of its line: its planned half width, widening and narrowing along it
     * (0.58-1.42 times, over ~60 and ~170 blocks) like a natural river instead of one width all the way. Every use of
     * a river's width (the valley band, its bed, roads' clearance) reads this, so they agree.
     */
    static double riverHalfWidth(River rv, int s, double f) {
        double ph = (rv.name.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2;
        double a = rv.arcAt(s, f);
        return rv.halfWidth * (1 + 0.28 * Math.sin(a / 170 * Math.PI * 2 + ph) + 0.14 * Math.sin(a / 61 * Math.PI * 2 + ph * 1.9));
    }

    /** Debugging: -Dcobbleregions.logBridges=true logs every bridge span as its road's profile is worked out. */
    static final boolean LOG_BRIDGES = Boolean.getBoolean("cobbleregions.logBridges");

    /** Debugging: works out every road's profile now (with logBridges, lists every bridge in the world). */
    public void profileAllRoads() { for (Road r : roads) profile(r); }

    /**
     * Debugging (-Dcobbleregions.dumpRoads=file, optional -Dcobbleregions.dumpBox=x0,z0,x1,z1): every road's centre line
     * every 2 blocks as CSV (road, s, x, z, grade, planned surface Y, flags: B bridge, T bore, S sea gap, W town), for the
     * route-continuity audit (R-01) that compares it with a generated world.
     */
    public void dumpRoads(java.io.Writer w, int[] box, java.util.function.BiFunction<Integer, Integer, Column> column) throws java.io.IOException {
        for (Road r : roads) {
            if (box != null && (r.maxX < box[0] || r.minX > box[2] || r.maxZ < box[1] || r.minZ > box[3])) continue;
            for (double s = 0; s <= r.length(); s += 2) {
                double[] q = r.at(s);
                int x = (int) Math.floor(q[0]), z = (int) Math.floor(q[1]);
                if (box != null && (x < box[0] || x > box[2] || z < box[1] || z > box[3])) continue;
                Column c = column.apply(x, z);
                String f = (r.spanAt(s) != null ? "B" : "") + (r.boreAt(s) >= 0 ? "T" : "") + (r.seaGapAt(s) ? "S" : "") + (townAt(r, s) != null ? "W" : "");
                w.write(String.format(java.util.Locale.ROOT, "%s,%.0f,%d,%d,%.2f,%d,%s,%s%n", r.name.replace(',', ';'), s, x, z, roadHeightAt(r, s),
                        c == null ? -999 : surfaceY(c.flatH()), f, c == null || c.road() == null ? "-" : c.road() == r ? "own" : c.road().name.replace(',', ';')));
            }
        }
    }

    /** Debugging (-Dcobbleregions.probe): a road's nodes with their anchors and pinned heights, and its grade every 5 blocks. */
    public String describeRoad(Road r) {
        StringBuilder sb = new StringBuilder(r.name).append(" L=").append((int) r.length()).append(" nodes:");
        for (int i = 0; i < r.nx.length; i++) {
            Object a = r.nodeAnchor[i];
            double si = i == 0 ? 0 : i == r.nx.length - 1 ? r.length() : nodeArc(r, i);
            sb.append(String.format(" [s%.0f %.0f,%.0f %s %s]", si, r.nx[i], r.nz[i],
                    a == null ? "-" : a instanceof Town t ? "town:" + t.name + "@" + String.format("%.1f", (double) townHeight(t)) : a instanceof Tunnel t ? "tunnel:" + t.name : a.getClass().getSimpleName(),
                    a == null || a instanceof String ? "" : String.format("%.1f", rawNode(r, i))));
        }
        sb.append(" grade:");
        for (double s = 0; s <= r.length() + 1e-6; s += 5) sb.append(String.format(" %.0f:%.1f", s, roadHeightAt(r, s)));
        double[] pg = r.plannedGround;
        if (pg != null && r.profileStep > 0) {
            sb.append(" planned ground:");
            for (int k = 0; k < pg.length; k++) sb.append(String.format(" %.0f:%.0f", k * r.profileStep, pg[k]));
        }
        sb.append(" spans:");
        for (double[] sp : r.spans) sb.append(String.format(" %.0f..%.0f(%s, drop %.0f)", sp[0], sp[1], sp[2] == 2 ? "stone" : "wood", sp[3]));
        return sb.toString();
    }

    /** Top block Y of a road (or bridge deck) whose grade is h, matching the shaping in ShapeFunctions.Target. */
    public static int surfaceY(double h) { return (int) Math.ceil(h - 0.5) - 1; }

    /**
     * The road corridor. Across the road and SHOULDER blocks past its edge the ground is the road's own graded profile; over
     * the next marginAt blocks it slopes (as a height, never a density mix) to a low-pass of the natural ground
     * (smoothNatural), and over OUTER_FADE more it hands over to the raw terrain. So the road never inherits one-block
     * noise and its sides are smooth slopes, however deep the cut or fill.
     */
    public static final double SHOULDER = 3, MIN_BLEND = 16, MAX_BLEND = 48, OUTER_FADE = 8, CONNECTOR_BLEND = 16;
    public static final double MAX_MARGIN = SHOULDER + MAX_BLEND + OUTER_FADE;    // widest reach of a road's shaping past its edge

    /** Width of the slope beside the road at arc length s: about 1 in 2 for its cut or fill, at least MIN_BLEND. */
    double marginAt(Road r, double s) {
        double[] d = r.depth;
        // Near a town end the corridor blends wider, so the road's slopes and the town's ring meet as one surface.
        double near = Math.min(r.startTown() != null ? s : 1e9, r.endTown() != null ? r.length() - s : 1e9);
        double min = near < TOWN_EASE ? MIN_BLEND + (MAX_BLEND - MIN_BLEND) * (1 - near / TOWN_EASE) : MIN_BLEND;
        if (d == null) return min;
        int k = (int) Math.round(Math.max(0, Math.min(d.length - 1, s / r.profileStep)));
        return Math.max(min, Math.min(MAX_BLEND, d[k] * 2));
    }

    /** Corridor shaping `edge` blocks past a road edge whose grade is h: {shape weight, core weight, height}, or null beyond it. */
    double[] corridor(double x, double z, double edge, double h, double blend) {
        double inner = SHOULDER + blend, reach = inner + OUTER_FADE;
        if (edge >= reach) return null;
        if (edge <= SHOULDER) return new double[]{1, 1, h};
        double cw = 1 - smoothstep(SHOULDER, inner, edge);
        double lp = smoothNatural(x, z);
        if (edge <= inner) return new double[]{1, cw, lp + (h - lp) * cw};
        double f = smoothstep(inner, reach, edge);
        return new double[]{1 - f, 0, lp + (naturalNear(x, z) - lp) * f};
    }

    private final Map<Long, Double> smoothCache = new ConcurrentHashMap<>();

    /**
     * A low-pass of the natural ground: on a 16-block grid, each node the mean of the estimates on the 8-block grid within
     * 16 blocks of it (5 x 5), interpolated smoothly between nodes. One-block noise and small knolls are gone; hills stay.
     */
    double smoothNatural(double x, double z) {
        int gx = (int) Math.floor(x / 16), gz = (int) Math.floor(z / 16);
        double fx = x / 16 - gx, fz = z / 16 - gz;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = smoothNode(gx, gz), b = smoothNode(gx + 1, gz), c = smoothNode(gx, gz + 1), d = smoothNode(gx + 1, gz + 1);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    private double smoothNode(int gx, int gz) {
        long key = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
        Double v = smoothCache.get(key);
        if (v != null) return v;
        double sum = 0;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) sum += Math.max(seaLevel(), estimate(gx * 16 + i * 8, gz * 16 + j * 8));
        double m = sum / 25;
        if (estimator != null) smoothCache.put(key, m);
        return m;
    }

    static final double PROFILE_STEP = 8;     // blocks between profile samples
    static final double MAX_GRADE = 0.6;
    static final double TOWN_GRADE = 0.25, TOWN_EASE = 120; // gentler grade within ~TOWN_EASE blocks of a town end      // blocks of rise per block along the road (paved roads get half steps)
    static final double MAX_DRY_SPAN = 48;     // longest bridge over dry ground (a ravine); longer ones follow the valley
    static final double MAX_CUT = 14;
    static final double MAX_ROAD_TUNNEL = 240;   // longest ridge tunnel on an ordinary route
    static final double MIN_ROAD_TUNNEL = 48;    // shorter deep stretches (a thin crest) lift the grade instead: a stub tunnel looked like a floating slab          // deepest cut below the (lightly smoothed) ground before the grade is lifted
    static final double RIVER_BANK_REACH = 48; // how far either side of a river the road looks for the bank it holds across
    static final double BRIDGE_DROP = 9;      // ground this far below the grade makes a bridge span; shallower dips are filled
    static final double MIN_SPAN = 16;
    static final double SPAN_MERGE_GAP = 64;  // spans closer than this along the road are one crossing        // shorter dips are filled (an embankment) instead

    /**
     * The route's height profile, estimated once. Natural ground is sampled every PROFILE_STEP blocks; dips
     * narrower than ~32 blocks are filled and spikes narrower than ~32 cut through, the line is smoothed,
     * pinned to town levels and tunnel floors, and limited to MAX_GRADE. Where the ground then lies more than
     * BRIDGE_DROP below the grade, the road crosses on a bridge span instead of following it down.
     */
    double[] profile(Road r) {
        double[] p = r.profile;
        if (p != null) return p;
        synchronized (r) {
            if (r.profile != null) return r.profile;
            double L = r.length();
            int n = Math.max(2, (int) Math.ceil(L / PROFILE_STEP) + 1);
            double ds = L / (n - 1);
            double sea = seaLevel() + 1;
            double[] g = new double[n];
            boolean[] seaK = new boolean[n];
            HeightEstimator est = estimator;
            int hint = -1;
            for (int k = 0; k < n; k++) {
                double[] q = r.at(k * ds);
                int h = est == null ? 64 : k == 0 ? estimate(q[0], q[1]) : est.surface((int) Math.floor(q[0]), (int) Math.floor(q[1]), hint);
                hint = h;
                g[k] = Math.max(sea, h);
                seaK[k] = h < sea - 2 && lm.sdfBlocks(lm.gu(q[0]), lm.gv(q[1])) < 8; // open sea (natural ground under the water)
            }
            Double[] pin = new Double[n];
            boolean[] pinMouth = new boolean[n];   // pinned to a cave route's surface mouth
            double[] mouthApron = new double[n];   // that mouth's level approach (blocks)
            Double[] flatPin = new Double[n];
            for (int i = 0; i < r.nx.length; i++) {
                if (r.nodeAnchor[i] == null || r.nodeAnchor[i] instanceof String) continue; // switchback turns: shape only, no height
                double si = i == 0 ? 0 : i == r.nx.length - 1 ? L : nodeArc(r, i);
                int k = (int) Math.round(si / ds);
                pin[k] = rawNode(r, i);
                if (r.nodeAnchor[i] instanceof Tunnel tu) {
                    boolean atA = Math.hypot(r.nx[i] - tu.ax, r.nz[i] - tu.az) < 1;
                    pinMouth[k] = (atA ? tu.endA : tu.endB) == null;
                    if (pinMouth[k]) mouthApron[k] = apronLength(tu, atA);
                }
            }
            // Level across a cave mouth's approach: the approach in front of a mouth is levelled to its floor, so the road
            // runs level over it too, then grades away from its far end. As two height fields they met in walls: a trench
            // where the road dropped below the approach (beside Hearthome) and an embankment 6-8 blocks above it where
            // the road ran on high (Ravaged Path's south mouth). Never so far that the road can't still reach another pin
            // (a town beside the mouth) at its grade.
            for (int k = 0; k < n; k++) {
                if (!pinMouth[k] || mouthApron[k] <= 0) continue;
                int reach = (int) Math.floor(mouthApron[k] / ds);
                for (int dir = -1; dir <= 1; dir += 2)
                    for (int j = k + dir, d = 1; d <= reach && j >= 0 && j < n && pin[j] == null; j += dir, d++) {
                        boolean ok = true;
                        for (int q = 0; q < n && ok; q++)
                            if (pin[q] != null && q != k && Math.abs(pin[q] - pin[k]) > Math.abs(q - j) * ds * (townAt(r, q * ds) != null ? TOWN_GRADE : MAX_GRADE)) ok = false;
                        if (!ok) break;
                        flatPin[j] = pin[k];
                    }
            }
            for (int k = 0; k < n; k++) if (flatPin[k] != null && pin[k] == null) pin[k] = flatPin[k];
            // Across a landmark's levelled pad (e.g. Indigo Plateau's plaza) the road runs at the pad's height.
            // No bridge span on a pad or the inner half of its blend ring (B-02, B-04): that ground is built up to the pad,
            // so a span planned over the natural dip under it lay on filled ground, lost its deck on the pad and ran
            // under the landmark's structure (Route 222 starting on a bridge under its ruins, Route 214 under a berry patch).
            boolean[] padK = new boolean[n];
            if (!landPads.isEmpty()) for (int k = 0; k < n; k++) {
                double[] q = r.at(k * ds);
                boolean pinned = pin[k] != null;
                for (LandPad lp : landPads) for (double[] c : lp.circles) {
                    double d = Math.hypot(q[0] - c[0], q[1] - c[1]);
                    if (d < c[2] + 4 && !pinned) pin[k] = (double) landPadHeight(lp);
                    if (d < c[2] + lp.blend * 0.5) padK[k] = true;
                }
            }
            double[] a = morph(morph(g, 2, true), 2, false);  // closing: fill dips narrower than ~32 blocks
            a = morph(morph(a, 2, false), 2, true);           // opening: cut through narrow spikes
            double[] sm = new double[n];
            for (int k = 0; k < n; k++) {
                double sum = 0; int c = 0;
                for (int j = Math.max(0, k - 2); j <= Math.min(n - 1, k + 2); j++) { sum += a[j]; c++; }
                sm[k] = sum / c;
            }
            a = sm;
            for (int k = 0; k < n; k++) if (pin[k] != null) a[k] = pin[k];
            // Grade limit per step: gentler (TOWN_GRADE) on the approach into a town, so roads ease into its flat ground.
            double[] stp = new double[n];
            Town ta = r.startTown(), tb = r.endTown();
            for (int k = 0; k < n; k++) {
                double near = Math.min(ta != null ? k * ds : 1e9, tb != null ? L - k * ds : 1e9);
                double grade = MAX_GRADE + (TOWN_GRADE - MAX_GRADE) * (1 - smoothstep(TOWN_EASE * 0.5, TOWN_EASE, near));
                stp[k] = grade * ds;
            }
            for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - stp[k]);
            for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - stp[k]);
            for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.min(a[k], a[k - 1] + stp[k]);
            for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.min(a[k], a[k + 1] + stp[k]);
            // A level landing at each switchback turn.
            for (double t : r.turns()) {
                int k0 = Math.max(0, (int) Math.floor((t - SWITCHBACK_LANDING) / ds)), k1 = Math.min(n - 1, (int) Math.ceil((t + SWITCHBACK_LANDING) / ds));
                double sum = 0; int c = 0;
                for (int k = k0; k <= k1; k++) { sum += a[k]; c++; }
                for (int k = k0; k <= k1; k++) if (pin[k] == null) a[k] = sum / c;
            }
            double step = MAX_GRADE * ds;
            for (int k = 0; k < n; k++) if (pin[k] == null) a[k] = Math.max(sea, a[k]);
            // Never under a lake or river's water: where the route crosses one, it stays above the water (on a bridge).
            boolean lifted = false;
            for (int k = 0; k < n; k++) {
                if (pin[k] != null) continue;
                double[] q = r.at(k * ds);
                double lb = waterTop(q[0], q[1]);
                if (!Double.isNaN(lb) && a[k] < lb) { a[k] = lb; g[k] = Math.min(g[k], lb - BRIDGE_DROP - 1); lifted = true; }
            }
            // Across a river the road holds the height of its lower bank: the smoothing fills only dips narrower than ~32
            // blocks, so over a wider valley the grade came down to the water and the bridge lay on the waterline between
            // banks several blocks higher (playtest: "bridges on routes are at water level, even if the blocks on either
            // side are not"). The bank on each side is the highest grade within RIVER_BANK_REACH of the water.
            int bankR = (int) Math.round(RIVER_BANK_REACH / ds);
            double[] held = a.clone();
            for (int k = 0; k < n; k++) {
                if (seaK[k]) continue;
                double[] q = r.at(k * ds);
                if (!riverHere(q[0], q[1])) continue;
                int jl = k, jr = k;
                for (int j = Math.max(0, k - bankR); j <= k; j++) if (a[j] > a[jl]) jl = j;
                for (int j = k; j <= Math.min(n - 1, k + bankR); j++) if (a[j] > a[jr]) jr = j;
                double bank = Math.min(a[jl], a[jr]);
                for (int j = jl; j <= jr; j++) if (pin[j] == null && held[j] < bank) { held[j] = bank; lifted = true; }
            }
            a = held;
            // Over open sea: a bridge route stays well above the water on a deck; an ordinary route has a Surf gap there.
            List<double[]> gaps = new ArrayList<>();
            if (r.bridgeRoute) {
                for (int k = 0; k < n; k++) if (seaK[k] && pin[k] == null && a[k] < sea + 3) { a[k] = sea + 3; lifted = true; }
                for (int k = 0; k < n; k++) if (seaK[k]) g[k] = Math.min(g[k], a[k] - BRIDGE_DROP - 1);
            } else {
                for (int k = 0; k < n; k++) {
                    if (!seaK[k]) continue;
                    double s0 = Math.max(0, (k - 0.5) * ds), s1 = Math.min(L, (k + 0.5) * ds);
                    if (!gaps.isEmpty() && s0 - gaps.get(gaps.size() - 1)[1] < 1) gaps.get(gaps.size() - 1)[1] = s1;
                    else gaps.add(new double[]{s0, s1});
                }
            }
            // Never a deep cut: where the grade would lie more than MAX_CUT under the ground (morph-opened, so single knolls
            // still get cut), it is lifted, and the road climbs over the ridge instead of digging a slot through it.
            double[] ridge = morph(morph(g, 1, false), 1, true);
            // A short deep stretch (a ridge no wider than MAX_ROAD_TUNNEL) gets a tunnel instead: the grade stays and the road
            // goes through the hill in a lit passage; a longer one lifts the grade over the top.
            List<double[]> bores = new ArrayList<>();
            boolean[] crestK = new boolean[n];   // lifted over a crest (the grade held MAX_CUT under its top)
            double[][] descents = descents(r);
            boolean[] descK = new boolean[n];     // on switchbacks down into a town (townDescent): cut down, never lifted
            for (double[] dr : descents)
                for (int k = Math.max(0, (int) Math.floor(dr[0] / ds)); k <= Math.min(n - 1, (int) Math.ceil(dr[1] / ds)); k++) descK[k] = true;
            for (int k = 0; k < n; k++) {
                if (r.connector || pin[k] != null || descK[k] || a[k] >= ridge[k] - MAX_CUT) continue;
                int k1 = k;
                while (k1 + 1 < n && pin[k1 + 1] == null && !descK[k1 + 1] && a[k1 + 1] < ridge[k1 + 1] - MAX_CUT) k1++;
                boolean bore = (k1 - k + 1) * ds >= MIN_ROAD_TUNNEL && (k1 - k + 1) * ds <= MAX_ROAD_TUNNEL && !r.bridgeRoute && k > 1 && k1 < n - 2 && townAt(r, k * ds) == null && townAt(r, k1 * ds) == null;
                for (int j = k; j <= k1 && bore; j++) bore = g[j] - a[j] >= MAX_CUT + 6; // enough rock over the arch all the way
                if (bore) bores.add(new double[]{Math.max(0, (k - 0.5) * ds), Math.min(L, (k1 + 0.5) * ds)});
                else for (int j = k; j <= k1; j++) { a[j] = ridge[j] - MAX_CUT; lifted = true; crestK[j] = true; }
                k = k1;
            }
            if (lifted) {
                for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - step);
                for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - step);
            }
            // Down to each cave mouth: the lifts above (over water, out of deep cuts) can raise the grade right beside a
            // mouth's pin, so the road ran on past the mouth 15-100 blocks above its floor and buried it. The grade comes
            // back down to the mouth at MAX_GRADE, cutting into the hillside (the mouth's level approach meets it there),
            // but never under a lake or river's water.
            // R-01: the same for every pinned height (a town's level, a junction, a landmark pad): the lift out of a deep
            // cut raised the grade beside Viridian's west edge to 99 while the town end stayed pinned at 70, a 30-block
            // jump within 8 blocks (Route 22-23, seed 20261127). The pin wins and the road cuts down to it at MAX_GRADE.
            for (int k = 0; k < n; k++) {
                if (pin[k] == null) continue;
                for (int j = 0; j < n; j++) {
                    if (pin[j] != null) continue;
                    double cone = pin[k] + step * Math.abs(j - k);
                    if (cone >= a[j]) continue;
                    double[] q = r.at(j * ds);
                    double lb = waterTop(q[0], q[1]);
                    a[j] = Double.isNaN(lb) ? cone : Math.max(cone, lb);
                }
            }
            // Down the switchbacks into a town far below (townDescent): going out from the town the grade only climbs, at
            // most DESCENT_GRADE along each leg and level on each turn's landing (it cuts through the ridges and fills the
            // dips on the way: the first try followed a valley the legs crossed, so the road dropped 44 blocks in 38 into
            // it and climbed 26 back out). Past the top of the descent it rises at most MAX_GRADE on along the route.
            for (double[] dr : descents) {
                boolean atEnd = dr[1] >= L - 1;
                int kp = atEnd ? n - 1 : 0, dir = atEnd ? -1 : 1;
                double h = a[kp];
                double[] tt = r.turns();
                for (int j = kp + dir, c = 1; j >= 0 && j < n; j += dir, c++) {
                    double sj = j * ds;
                    boolean landing = false;
                    for (double t : tt) if (Math.abs(sj - t) < SWITCHBACK_LANDING) landing = true;
                    if (pin[j] != null) { h = a[j]; continue; }
                    double prev = a[j - dir];
                    double[] q = r.at(sj);
                    double lb = waterTop(q[0], q[1]);
                    if (descK[j]) a[j] = prev + Math.max(0, Math.min(a[j] - prev, landing ? 0 : DESCENT_GRADE * ds));
                    else {
                        h = Math.min(h, prev) + MAX_GRADE * ds;
                        if (a[j] > h) a[j] = h;
                    }
                    if (!Double.isNaN(lb)) a[j] = Math.max(a[j], lb);
                    h = Math.max(h, a[j]);
                }
            }
            // No span on a cave mouth's levelled approach: that ground is built up to the mouth's floor, so a deck planned
            // over the natural dip lay on filled ground and ended on the mouth (Turnback Cave, beside Veilstone). Water is
            // still bridged.
            boolean[] onApron = new boolean[n];
            for (int k = 0; k < n; k++) {
                if (!pinMouth[k]) continue;
                int reach = (int) Math.ceil((mouthApron[k] + 8) / ds);
                for (int j = Math.max(0, k - reach); j <= Math.min(n - 1, k + reach); j++) {
                    double[] q = r.at(j * ds);
                    onApron[j] = !seaK[j] && Double.isNaN(waterTop(q[0], q[1]));   // a river in front of a mouth is still bridged
                }
            }
            // Bridge spans: where the interpolated drop below the grade exceeds BRIDGE_DROP.
            List<double[]> spans = new ArrayList<>();
            double start = Double.NaN, deepest = 0;
            for (int k = 0; k < n; k++) {
                double d = a[k] - g[k];
                boolean in = d > BRIDGE_DROP && townAt(r, k * ds) == null && !onApron[k] && !descK[k] && !padK[k];
                if (in && Double.isNaN(start)) {
                    double dp = k > 0 ? a[k - 1] - g[k - 1] : d;
                    start = k == 0 ? 0 : (k - 1 + clamp01((BRIDGE_DROP - dp) / (d - dp))) * ds;
                    deepest = 0;
                }
                if (in) deepest = Math.max(deepest, d);
                if (!in && !Double.isNaN(start)) {
                    double dp = a[k - 1] - g[k - 1];
                    double end = (k - 1 + clamp01((dp - BRIDGE_DROP) / (dp - d))) * ds;
                    addSpan(spans, start, end, deepest);
                    start = Double.NaN;
                }
            }
            if (!Double.isNaN(start)) addSpan(spans, start, L, deepest);
            // Two spans down either side of one dip are one crossing: the road between them sat in the dip and each span's
            // end stood 4-5 blocks off it (Route 216-217 near Snowpoint). Merged, the crossing is one level bridge from rim
            // to rim (straight deck) or, over a long dry valley, none: the road follows the ground (MAX_DRY_SPAN below).
            for (int i = spans.size() - 2; i >= 0; i--) {
                double[] s0 = spans.get(i), s1 = spans.get(i + 1);
                if (s1[0] - s0[1] > SPAN_MERGE_GAP) continue;
                // ... but only across a dip. Over a thin crest the grade is lifted (MAX_CUT), its two flanks stood over
                // lower ground as two spans, and merged they made one stone bridge arching over the hilltop with its ends
                // 3 blocks above the road (Route 214 south of Veilstone).
                if (crestBetween(g, a, ds, n, s0[0], s1[1], s0[1], s1[0])) continue;
                s0[1] = s1[1]; s0[2] = Math.max(s0[2], s1[2]);
                spans.remove(i + 1);
            }
            for (double[] sp : spans) {   // the deck runs straight between its two ends
                int k0 = Math.max(0, (int) Math.floor(sp[0] / ds)), k1 = Math.min(n - 1, (int) Math.ceil(sp[1] / ds));
                if (k1 - k0 < 2) continue;
                for (int k = k0 + 1; k < k1; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k0] + (a[k1] - a[k0]) * (k - k0) / (double) (k1 - k0));
            }
            List<double[]> kept = new ArrayList<>();
            boolean dropped = false;
            for (double[] sp : spans) {
                if (sp[1] - sp[0] < MIN_SPAN) continue;
                // A span that runs up to a crest the grade was lifted over is only that crest's flank: the road there is a
                // fill up to the crest, not a bridge ending in its side. (A bridge landing in an ordinary hillside cut stays:
                // Route 209's over the dry channel east of Hearthome.)
                if (againstCrest(crestK, ds, n, sp)) continue;
                // Bridges only over real gaps: a long span with no water under it (a valley the grade sailed over) is not
                // built; the road goes down into the valley and up again on the ground instead.
                int k0 = (int) Math.ceil(sp[0] / ds), k1 = Math.min(n - 1, (int) Math.floor(sp[1] / ds));
                boolean wet = false;
                for (int k = Math.max(0, k0 - 1); k <= Math.min(n - 1, k1 + 1) && !wet; k++) {
                    double[] q = r.at(k * ds);
                    wet = seaK[k] || !Double.isNaN(waterTop(q[0], q[1]));
                }
                if (!wet && !r.bridgeRoute && sp[1] - sp[0] > MAX_DRY_SPAN) {
                    for (int k = Math.max(0, k0 - 2); k <= Math.min(n - 1, k1 + 2); k++) if (pin[k] == null) a[k] = Math.max(sea, Math.min(a[k], g[k] + 1));
                    dropped = true;
                    if (estimator != null) CobbleRegions.LOG.info("[Cobble Regions] {}: no {}-block bridge over dry ground at {}; the road follows the valley",
                            r.name, (int) (sp[1] - sp[0]), java.util.Arrays.toString(java.util.Arrays.stream(r.at((sp[0] + sp[1]) / 2)).limit(2).mapToLong(Math::round).toArray()));
                    continue;
                }
                double[] mid = r.at((sp[0] + sp[1]) / 2);
                String surf = r.surface == null ? "" : r.surface.toLowerCase(java.util.Locale.ROOT);
                boolean wood = surf.contains("board") || surf.contains("plank") || surf.contains("wood");
                boolean stone = surf.contains("paved") || surf.contains("city") || surf.contains("brick") || surf.contains("cobble") || surf.contains("stone") || surf.contains("rock")
                        || sp[1] - sp[0] > 40 || sp[2] > 12 || bigCityDistance(mid[0], mid[1], 220) < 220;
                kept.add(new double[]{sp[0], sp[1], stone && !wood ? 2 : 1, sp[2]});
            }
            if (dropped) { // ease the edges of the valley stretches back into the grade
                double[] sm2 = a.clone();
                for (int k = 1; k < n - 1; k++) if (pin[k] == null) sm2[k] = (a[k - 1] + 2 * a[k] + a[k + 1]) / 4;
                a = sm2;
                // R-01: down into the valley at most MAX_GRADE: following the ground's own samples, the road dropped down
                // a valley's steep side as a stair of several-block steps. Where the side is steeper, the road comes down
                // on a fill instead.
                for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - step);
                for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - step);
            }
            // R-01: every step above may break the grade limit once more (the cones down to pins and mouths over water, the
            // descent legs, the bridge decks; random seed 418877305 still had 7-13 block steps in 8 on three routes):
            // last of all, nothing falls more than MAX_GRADE from a neighbour. A lower sample is raised (a short fill),
            // never a higher one cut, so no mouth, deck or town is buried.
            for (int k = 1; k < n; k++) if (pin[k] == null) a[k] = Math.max(a[k], a[k - 1] - step);
            for (int k = n - 2; k >= 0; k--) if (pin[k] == null) a[k] = Math.max(a[k], a[k + 1] - step);
            r.profileStep = ds;
            if (estimator == null) return a; // terrain not known yet: don't keep this guess
            r.spans = kept.toArray(new double[0][]);
            r.plannedGround = g;
            if (LOG_BRIDGES) for (double[] sp : kept) {
                double[] p0 = r.at(sp[0]), p1 = r.at(sp[1]);
                CobbleRegions.LOG.info("[Cobble Regions] bridge {}: {} {} -> {} {} ({} blocks, {}, deck {}..{}, road beyond {}..{})", r.name,
                        Math.round(p0[0]), Math.round(p0[1]), Math.round(p1[0]), Math.round(p1[1]), (int) (sp[1] - sp[0]), sp[2] == 2 ? "stone" : "wood",
                        (int) a[Math.min(n - 1, (int) Math.round(sp[0] / ds))], (int) a[Math.min(n - 1, (int) Math.round(sp[1] / ds))],
                        (int) a[Math.max(0, (int) Math.floor(sp[0] / ds) - 2)], (int) a[Math.min(n - 1, (int) Math.ceil(sp[1] / ds) + 2)]);
            }
            Tunnel[] tl = new Tunnel[bores.size()];
            for (int i = 0; i < tl.length; i++) {
                double[] b = bores.get(i);
                List<double[]> pts = new ArrayList<>();
                for (double sx = b[0]; sx < b[1]; sx += 4) pts.add(r.at(sx));
                pts.add(r.at(b[1]));
                double[][] poly = new double[3][pts.size()];
                for (int j = 0; j < pts.size(); j++) {
                    poly[0][j] = pts.get(j)[0]; poly[1][j] = pts.get(j)[1];
                    poly[2][j] = j == 0 ? 0 : poly[2][j - 1] + Math.hypot(poly[0][j] - poly[0][j - 1], poly[1][j] - poly[1][j - 1]);
                }
                tl[i] = new Tunnel(r.name + " tunnel", "stone", Math.max(3.5, r.halfWidth + 1), poly, poly[0][0], poly[1][0], poly[0][pts.size() - 1], poly[1][pts.size() - 1]);
                CobbleRegions.LOG.info("[Cobble Regions] {}: a {}-block tunnel through the ridge at {} {} instead of a deep cut", r.name, (int) (b[1] - b[0]),
                        (int) poly[0][pts.size() / 2], (int) poly[1][pts.size() / 2]);
            }
            r.bores = bores.toArray(new double[0][]);
            r.boreTunnels = tl;
            r.seaGaps = gaps.toArray(new double[0][]);
            double[] dep = new double[n];
            for (int k = 0; k < n; k++) dep[k] = Math.abs(a[k] - g[k]);
            r.depth = morph(dep, 2, true); // the widest cut or fill nearby sets how far the slope reaches
            // R-01 audit: a grade step steeper than MAX_GRADE between two samples is a plan failure (two pins too close for
            // their heights); logged so the route-continuity audit can find it without a world.
            int wk = -1; double worst = 0;
            for (int k = 1; k < n; k++) if (Math.abs(a[k] - a[k - 1]) > worst) { worst = Math.abs(a[k] - a[k - 1]); wk = k; }
            if (worst > step + 1) {
                double[] q = r.at(wk * ds);
                CobbleRegions.LOG.info("[Cobble Regions] {}: grade steps {} blocks in {} at {} {} (s {})", r.name, Math.round(worst), Math.round(ds), Math.round(q[0]), Math.round(q[1]), Math.round(wk * ds));
            }
            r.profile = a;
            if (!kept.isEmpty()) CobbleRegions.LOG.debug("[Cobble Regions] {}: {} bridge spans", r.name, kept.size());
            return a;
        }
    }

    /** Lowest road grade that keeps a road above the water of a CobbleRegions lake (or its banks) or river here, or NaN. */
    private double waterTop(double x, double z) {
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return Double.NaN;
        double best = Double.NaN;
        for (int[] ref : index[r * lm.cols + c]) {
            if (ref[0] == 5) {
                Lake lk = lakes.get(ref[1]);
                double e = lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z);
                if (e >= -2) { double v = lakeLevel(lk) + 3; if (Double.isNaN(best) || v > best) best = v; }
            } else if (ref[0] == 4) {
                River rv = rivers.get(ref[1]);
                int s = ref[2];
                double[] p = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
                if (p[0] - riverHalfWidth(rv, s, p[1]) <= 2) { double v = riverLevel(rv, rv.pt[s] + (rv.pt[s + 1] - rv.pt[s]) * p[1]) + 2; if (Double.isNaN(best) || v > best) best = v; }
            }
        }
        return best;
    }

    /** Whether a river's water (or its 2-block margin) is here. */
    private boolean riverHere(double x, double z) {
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return false;
        for (int[] ref : index[r * lm.cols + c]) {
            if (ref[0] != 4) continue;
            River rv = rivers.get(ref[1]);
            int s = ref[2];
            double[] p = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            if (p[0] - riverHalfWidth(rv, s, p[1]) <= 2) return true;
        }
        return false;
    }

    private static double clamp01(double v) { return Double.isNaN(v) ? 0 : Math.max(0, Math.min(1, v)); }

    /** Whether the ground between two spans (from e0 to b1) rises to the straight deck from a0 to e1: a crest, not a dip. */
    private static boolean crestBetween(double[] g, double[] a, double ds, int n, double a0, double e1, double e0, double b1) {
        int k0 = Math.max(0, (int) Math.floor(a0 / ds)), k1 = Math.min(n - 1, (int) Math.ceil(e1 / ds));
        if (k1 <= k0) return false;
        for (int k = Math.max(0, (int) Math.floor(e0 / ds)); k <= Math.min(n - 1, (int) Math.ceil(b1 / ds)); k++) {
            double deck = a[k0] + (a[k1] - a[k0]) * (k - k0) / (double) (k1 - k0);
            if (g[k] > deck - 2) return true;
        }
        return false;
    }

    /** Whether the grade just past either end of a span was lifted over a crest (the span is that crest's flank). */
    /** The stretches of switchbacks down into a town {start s, end s}: from the route node before the first turn to the town edge. */
    private static double[][] descents(Road r) {
        List<double[]> out = new ArrayList<>();
        int first = -1, lastI = -1;
        for (int i = 0; i < r.nodeAnchor.length; i++) if ("descent".equals(r.nodeAnchor[i])) { if (first < 0) first = i; lastI = i; }
        if (first < 0) return new double[0][];
        // a route has at most one descent at each end; split the turns between the two ends by which they are nearer
        double L = r.length();
        int split = -1;
        if (r.startTown() == null) split = first;          // one town end: every turn is its descent's
        else if (r.endTown() != null)
            for (int i = first; i <= lastI; i++) if ("descent".equals(r.nodeAnchor[i]) && nodeArc(r, i) > L / 2) { split = i; break; }
        if (split != first) {   // turns in the first half: a descent from the start town
            int hi = split < 0 ? lastI : split - 1;
            while (hi > first && !"descent".equals(r.nodeAnchor[hi])) hi--;
            out.add(new double[]{0, nodeArc(r, Math.min(r.nodeAnchor.length - 1, hi + 1))});
        }
        if (split >= 0) out.add(new double[]{nodeArc(r, Math.max(0, split - 1)), L});
        return out.toArray(new double[0][]);
    }

    private static boolean againstCrest(boolean[] crestK, double ds, int n, double[] sp) {
        int e0 = (int) Math.floor(sp[0] / ds), e1 = (int) Math.ceil(sp[1] / ds);
        for (int k = Math.max(0, e0 - 2); k <= Math.min(n - 1, e0 + 1); k++) if (crestK[k]) return true;
        for (int k = Math.max(0, e1 - 1); k <= Math.min(n - 1, e1 + 2); k++) if (crestK[k]) return true;
        return false;
    }

    private static void addSpan(List<double[]> spans, double a, double b, double deepest) {
        if (!spans.isEmpty() && a - spans.get(spans.size() - 1)[1] < MIN_SPAN) {
            double[] last = spans.get(spans.size() - 1);
            last[1] = b; last[2] = Math.max(last[2], deepest);
        } else spans.add(new double[]{a, b, deepest});
    }

    /** Running max (dilate) or min (erode) over +-w samples. */
    private static double[] morph(double[] v, int w, boolean max) {
        double[] o = new double[v.length];
        for (int k = 0; k < v.length; k++) {
            double b = v[k];
            for (int j = Math.max(0, k - w); j <= Math.min(v.length - 1, k + w); j++) b = max ? Math.max(b, v[j]) : Math.min(b, v[j]);
            o[k] = b;
        }
        return o;
    }

    /** Arc length at control node i (where the smoothed polyline passes it). */
    private static double nodeArc(Road r, int i) {
        for (int j = 0; j < r.pt.length; j++) if (r.pt[j] >= i - 1e-9) return r.ps[j];
        return r.length();
    }

    /** The town whose flattened ground covers this point of the road, or null. */
    private Town townAt(Road r, double s) {
        double[] q = r.at(s);
        for (Town t : new Town[]{r.startTown(), r.endTown()}) if (t != null && !t.onWater && townDistance(t, q[0], q[1]) < TOWN_BLEND) return t;
        return null;
    }

    /** The route nearest to a block position (within `max` blocks of its edge), or null. */
    public Road nearestRoad(double x, double z, double max) {
        Road best = null;
        double bd = max;
        for (Road r : roads) {
            if (!r.near(x, z, x, z, bd + r.halfWidth)) continue;
            for (int i = 0; i < r.px.length - 1; i++) {
                double[] p = project(r.px[i], r.pz[i], r.px[i + 1], r.pz[i + 1], x, z);
                double d = p[0] - r.halfWidth;
                if (d < bd) { bd = d; best = r; }
            }
        }
        return best;
    }

    /** Distance from a block position to the nearest road edge (negative on the road), up to `max`. */
    public double roadDistance(double x, double z, double max) {
        double best = max;
        for (Road r : roads) {
            if (!r.near(x, z, x, z, max + r.halfWidth)) continue;
            for (int i = 0; i < r.px.length - 1; i++) {
                double ax = r.px[i], az = r.pz[i], bx = r.px[i + 1], bz = r.pz[i + 1];
                if (Math.min(ax, bx) > x + max + r.halfWidth || Math.max(ax, bx) < x - max - r.halfWidth
                        || Math.min(az, bz) > z + max + r.halfWidth || Math.max(az, bz) < z - max - r.halfWidth) continue;
                double[] p = project(ax, az, bx, bz, x, z);
                double sArc = r.ps[i] + (r.ps[i + 1] - r.ps[i]) * p[1];
                best = Math.min(best, p[0] - r.halfWidthAt(sArc));
            }
        }
        return best;
    }

    /** Whether a box (block coords) touches a road (plus `margin`) or a roadside pad. */
    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ, double margin) {
        for (Pad p : pads) {
            double dx = Math.max(0, Math.max(minX - p.x, p.x - maxX)), dz = Math.max(0, Math.max(minZ - p.z, p.z - maxZ));
            if (Math.hypot(dx, dz) <= p.radius) return true;
        }
        for (Road r : roads) {
            double m = r.halfWidth + margin;
            if (!r.near(minX, minZ, maxX, maxZ, m)) continue;
            for (int i = 0; i < r.px.length - 1; i++) {
                double ax = r.px[i], az = r.pz[i], bx = r.px[i + 1], bz = r.pz[i + 1];
                if (Math.min(ax, bx) > maxX + m || Math.max(ax, bx) < minX - m || Math.min(az, bz) > maxZ + m || Math.max(az, bz) < minZ - m) continue;
                double len = Math.hypot(bx - ax, bz - az);
                int n = Math.max(1, (int) Math.ceil(len / 2));
                for (int k = 0; k <= n; k++) {
                    double t = (double) k / n, px = ax + (bx - ax) * t, pz = az + (bz - az) * t;
                    double dx = Math.max(0, Math.max(minX - px, px - maxX)), dz = Math.max(0, Math.max(minZ - pz, pz - maxZ));
                    double hw = r.halfWidthAt(r.ps[i] + (r.ps[i + 1] - r.ps[i]) * t);
                    if (Math.hypot(dx, dz) <= hw + margin) return true;
                }
            }
        }
        return false;
    }

    /** Rock left above a cavern's roof (blocks under the natural ground). */
    public static final double CAVERN_COVER = 8;
    /** How far below a cave route its cave's floor may lie and still be banked up to it; deeper, the route bridges it. */
    public static final double ROUTE_BANK = 12;
    /** Headroom kept open over the level floor round a cave's structure, its ruins and where its passages come in: the
     *  vanilla-shaped cave around them has no level floor of its own (ShapeFunctions.Bias). */
    public static final double LEVEL_CLEAR = 7;
    /** How the inside of natural caves is shaped: "vanilla" (default) lets Minecraft's own cave noise open it, biased
     *  wider inside the cave (ShapeFunctions.Bias); "carve" is the earlier smooth carve (Places.hallOpen). */
    public static final boolean VANILLA_CAVES = !"carve".equals(System.getProperty("cobbleregions.caveShape", "vanilla"));
    public static final double RIVER_BANK = 12, RIVER_BANK_MAX = 64, RIVER_FADE = 10;
    /** Broad fade used only to steer vanilla ridge/weirdness into a natural river valley. */
    public static final double RIVER_VALLEY_FADE = 48;

    /** What the shaping/painting code needs to know about one block column. */
    public record Column(double flatW, double flatH, double roadEdge, Road road, Town town,
                         double tunnelD, double tunnelFloor, double tunnelS, Tunnel tunnel,
                         Cavern cavern, double cavernFloor, double cavernTop, River river, double waterLevel,
                         double roadS, double deck, int bridge, double deckEdge,
                         String hallStyle, double hallFloor, double hallTop, double hallOpen, double hallClear, double capY,
                         String hallOwner,
                         Tunnel tunnel2, double tunnel2D, double tunnel2Floor) {   // a second cave route within its half width + 8 (a crossing), or null
        public static final Column NONE = new Column(0, 0, Double.MAX_VALUE, null, null, Double.MAX_VALUE, 0, 0, null, null, 0, 0, null, Double.NaN, 0, Double.NaN, 0, Double.MAX_VALUE,
                null, 0, 0, 0, 0, Double.NaN, null, null, Double.MAX_VALUE, Double.NaN);
        /** A bridge deck block at Y {@link #deck()} here (style {@link #bridge()}: 1 wood, 2 stone). */
        public boolean onBridge() { return !Double.isNaN(deck); }
        /** Top water block Y of a river or lake here, or NaN. */
        public boolean hasWater() { return !Double.isNaN(waterLevel); }
        public boolean onRoad() { return roadEdge <= 0; }
    }

    // ------------------------------------------------------------------------------------ parsing

    @SuppressWarnings("unchecked")
    public Places(Landmass lm, List<String> featureLines, JsonObject places, String featuresName, String placesName) {
        this.lm = lm;
        this.tokens = new String[lm.rows * lm.cols];
        this.owner = new Object[lm.rows * lm.cols];
        this.index = new List[lm.rows * lm.cols];
        java.util.Arrays.fill(tokens, ".");

        if (featureLines != null) {
            int r = 0;
            for (String raw : featureLines) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] t = line.split("\\s+");
                if (r >= lm.rows) throw new IllegalArgumentException(featuresName + ": more rows than the matrix (" + lm.rows + ")");
                for (int c = 0; c < Math.min(t.length, lm.cols); c++) {
                    if (!t[c].matches("[.TRCEWL]")) throw new IllegalArgumentException(featuresName + " row " + (r + 1) + " col " + (c + 1) + ": unknown token '" + t[c] + "' (use . T R C E W L)");
                    tokens[r * lm.cols + c] = t[c];
                }
                if (t.length != lm.cols) CobbleRegions.LOG.warn("[Cobble Regions] {} row {} has {} cells, the matrix has {}", featuresName, r + 1, t.length, lm.cols);
                r++;
            }
            if (r != lm.rows) CobbleRegions.LOG.warn("[Cobble Regions] {} has {} rows, the matrix has {}", featuresName, r, lm.rows);
        }
        if (places == null) { buildIndex(); return; }

        Map<String, Town> townByName = new HashMap<>();
        for (JsonElement e : arr(places, "towns")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "town" + towns.size());
            List<List<String>> inserts = new ArrayList<>();
            if (o.has("gym") && !o.get("gym").isJsonNull()) inserts.add(options(o.get("gym")));
            for (JsonElement b : arr(o, "buildings")) inserts.add(options(b));
            List<String> village = o.has("village") && !o.get("village").isJsonNull() ? options(o.get("village")) : List.of("set:minecraft:villages");
            Town t = new Town(name, village, inserts, strings(o, "allow"));
            t.maxBuildings = (int) num(o, "maxBuildings", 0);
            t.require = strings(o, "require");
            t.big = "big city".equals(str(o, "kind", ""));
            t.city = str(o, "city", null);
            t.hasGym = o.has("gym") && !o.get("gym").isJsonNull();
            t.onWater = o.has("onWater") && o.get("onWater").getAsBoolean();
            double sx = 0, sz = 0;
            for (JsonElement c : arr(o, "cells")) {
                int[] rc = rc(c, placesName + " town " + name);
                t.cells.add(rc);
                sx += cx(rc[1]); sz += cz(rc[0]);
                owner[rc[0] * lm.cols + rc[1]] = t;
                if (!"T".equals(tokens[rc[0] * lm.cols + rc[1]])) CobbleRegions.LOG.warn("[Cobble Regions] {}: town {} cell {} is not marked T in the overlay", placesName, name, show(rc));
            }
            if (t.cells.isEmpty()) throw new IllegalArgumentException(placesName + ": town " + name + " has no cells");
            t.cx = sx / t.cells.size();
            t.cz = sz / t.cells.size();
            if (o.has("centre") && o.get("centre").isJsonArray()) { // the village's spot when the town has grown to one side
                JsonArray ce = o.getAsJsonArray("centre");
                t.cz = lm.originZ + (ce.get(0).getAsDouble() - 1) * lm.cell;
                t.cx = lm.originX + (ce.get(1).getAsDouble() - 1) * lm.cell;
            }
            t.radius = Math.sqrt(t.cells.size()) * lm.cell / 2.0;
            towns.add(t);
            townByName.put(name, t);
        }

        for (JsonElement e : arr(places, "caverns")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "cavern" + caverns.size());
            boolean[] member = new boolean[lm.rows * lm.cols];
            double sx = 0, sz = 0; int n = 0;
            for (JsonElement c : arr(o, "cells")) {
                int[] rc = rc(c, placesName + " cavern " + name);
                member[rc[0] * lm.cols + rc[1]] = true;
                sx += cx(rc[1]); sz += cz(rc[0]); n++;
            }
            if (n == 0) { CobbleRegions.LOG.warn("[Cobble Regions] {}: cavern {} has no cells; skipped", placesName, name); continue; }
            List<String> st = o.has("structure") && !o.get("structure").isJsonNull() ? options(o.get("structure")) : List.of();
            Cavern cav = new Cavern(name, str(o, "style", "stone"), st, member, sx / n, sz / n,
                    Math.max(6, num(o, "depth", 30)), Math.max(5, num(o, "height", 12)));
            cav.sink = (int) num(o, "sink", 0);
            cav.pool = Math.max(0, num(o, "pool", 0)); cav.island = Math.max(6, num(o, "island", 18));
            cav.natural = cav.pool <= 0 && naturalCave(name);   // never a lake cavern (Dragon's Den)
            caverns.add(cav);
        }

        for (JsonElement e : arr(places, "rivers")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "river" + rivers.size());
            List<double[]> pts = new ArrayList<>();
            boolean allLevels = true;
            for (JsonElement p : arr(o, "points")) {
                JsonArray a = p.getAsJsonArray();
                double r = a.get(0).getAsDouble() - 1, c = a.get(1).getAsDouble() - 1; // 1-based, fractional allowed
                double level = a.size() > 2 && !a.get(2).isJsonNull() ? a.get(2).getAsDouble() : Double.NaN;
                if (Double.isNaN(level)) allLevels = false;
                pts.add(new double[]{lm.originX + (c + 0.5) * lm.cell, lm.originZ + (r + 0.5) * lm.cell, level});
            }
            if (pts.size() < 2) { CobbleRegions.LOG.warn("[Cobble Regions] {}: river {} needs at least 2 points; skipped", placesName, name); continue; }
            double[] nx = new double[pts.size()], nz = new double[pts.size()], lv = allLevels ? new double[pts.size()] : null;
            for (int i = 0; i < pts.size(); i++) { nx[i] = pts.get(i)[0]; nz[i] = pts.get(i)[1]; if (lv != null) lv[i] = pts.get(i)[2]; }
            // Rivers meander like the routes (no ruler-straight runs between the atlas points) and are broad watercourses.
            double[][] mw = meanderRiver(nx, nz, lv, name.hashCode());
            rivers.add(new River(name, Math.max(RIVER_MIN_WIDTH, num(o, "width", 8) * RIVER_WIDEN) / 2, polyline(mw[0], mw[1], 6, true), mw[2]));
        }

        for (JsonElement e : arr(places, "lakes")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "lake" + lakes.size());
            boolean[] member = new boolean[lm.rows * lm.cols];
            int n = 0;
            if (o.has("circle")) { // [row, col, radius in blocks], row/col 1-based and fractional
                JsonArray ci = o.getAsJsonArray("circle");
                double lx = lm.originX + (ci.get(1).getAsDouble() - 0.5) * lm.cell, lz = lm.originZ + (ci.get(0).getAsDouble() - 0.5) * lm.cell;
                double rad = ci.get(2).getAsDouble();
                if (!o.has("level") && !o.has("below")) { CobbleRegions.LOG.warn("[Cobble Regions] {}: lake {} needs a level or below; skipped", placesName, name); continue; }
                Lake lk = new Lake(name, member, num(o, "level", Double.NaN), Math.max(2, num(o, "depth", 6)));
                lk.cx = lx; lk.cz = lz; lk.radius = rad; lk.bank = Math.max(4, num(o, "bank", LAKE_BANK)); lk.below = num(o, "below", Double.NaN); lk.rimQuantile = Math.max(0, Math.min(1, num(o, "rimQuantile", 0.2)));
                if (o.has("fluid")) lk.fluid = o.get("fluid").getAsString();
                for (int r = 0; r < lm.rows; r++) for (int c = 0; c < lm.cols; c++) {
                    double x0 = lm.originX + (double) c * lm.cell, z0 = lm.originZ + (double) r * lm.cell;
                    double dx = Math.max(Math.max(x0 - lx, 0), lx - (x0 + lm.cell)), dz = Math.max(Math.max(z0 - lz, 0), lz - (z0 + lm.cell));
                    if (Math.hypot(dx, dz) <= rad * 1.25) { member[r * lm.cols + c] = true; n++; }
                }
                if (n > 0) lakes.add(lk);
                continue;
            }
            for (JsonElement c : arr(o, "cells")) { int[] rc = rc(c, placesName + " lake " + name); member[rc[0] * lm.cols + rc[1]] = true; n++; }
            if (n == 0 || !o.has("level")) { CobbleRegions.LOG.warn("[Cobble Regions] {}: lake {} needs cells and a level; skipped", placesName, name); continue; }
            lakes.add(new Lake(name, member, o.get("level").getAsDouble(), Math.max(2, num(o, "depth", 6))));
        }

        for (JsonElement e : arr(places, "caves")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "cave" + tunnels.size());
            List<int[]> path = path(o, placesName + " cave " + name);
            if (path.size() < 2) { CobbleRegions.LOG.warn("[Cobble Regions] {}: cave {} needs at least 2 path cells; skipped", placesName, name); continue; }
            path = mouthsOutOfTowns(path, placesName, name);
            double[] nx = new double[path.size()], nz = new double[path.size()];
            for (int i = 0; i < path.size(); i++) { nx[i] = cx(path.get(i)[1]); nz[i] = cz(path.get(i)[0]); }
            double hw = num(o, "width", DEFAULT_TUNNEL_WIDTH) / 2 * CAVE_SCALE;
            Tunnel t = new Tunnel(name, str(o, "style", "stone"), hw, meander(polyline(nx, nz, 16, false), name.hashCode()),
                    nx[0], nz[0], nx[nx.length - 1], nz[nz.length - 1]);
            t.cave = true;
            t.endA = cavernAt(path.get(0));
            t.endB = cavernAt(path.get(path.size() - 1));
            t.natural = routeChambers(name) && t.endA == null && t.endB == null;
            tunnels.add(t);
            for (int[] rc : path) owner[rc[0] * lm.cols + rc[1]] = owner[rc[0] * lm.cols + rc[1]] == null ? t : owner[rc[0] * lm.cols + rc[1]];
        }

        List<RouteSpec> specs = new ArrayList<>();
        for (JsonElement e : arr(places, "routes")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "route" + roads.size());
            if (str(o, "kind", "road").equals("sea")) { // a Surf route: no road, only seabed waymarkers (gen/SeaRoutes)
                JsonArray pa = arr(o, "pts");
                if (pa.size() >= 2) {
                    double[][] q = new double[2][pa.size()];
                    for (int i = 0; i < pa.size(); i++) {
                        JsonArray rcq = pa.get(i).getAsJsonArray();
                        q[0][i] = lm.originX + rcq.get(1).getAsDouble() * lm.cell;
                        q[1][i] = lm.originZ + rcq.get(0).getAsDouble() * lm.cell;
                    }
                    seaRoutes.add(new SeaRoute(name, q[0], q[1]));
                }
                continue;
            }
            List<int[]> path = path(o, placesName + " route " + name);
            if (path.isEmpty()) continue;
            List<double[]> nodes = new ArrayList<>();
            List<Object> anchors = new ArrayList<>();
            // Lead into the town at each end, so the road meets its edge.
            Town startTown = adjacentTown(path.get(0));
            if (startTown != null) { nodes.add(edgePoint(path.get(0), startTown)); anchors.add(startTown); }
            Map<Integer, Double> sbs = new HashMap<>(), townSbs = new HashMap<>();
            for (JsonElement se : arr(o, "switchbacks")) {
                JsonObject so = se.getAsJsonObject();
                boolean toTown = so.has("town") && so.get("town").getAsBoolean();
                (toTown ? townSbs : sbs).put((int) num(so, "at", -1), num(so, "rise", 0));
            }
            // A steep climb out of the start town (the converter compares the town tile's level with the first tile's)
            Double startRise = townSbs.get(-1);
            boolean startDescent = false;
            if (startTown != null && startRise != null) {
                double[] e0 = nodes.get(nodes.size() - 1);
                startDescent = startRise > Math.hypot(cx(path.get(0)[1]) - e0[0], cz(path.get(0)[0]) - e0[1]) * DESCENT_STEEP;
                if (!startDescent) addSwitchback(name, nodes, anchors, e0[0], e0[1], cx(path.get(0)[1]), cz(path.get(0)[0]), startRise);
            }
            for (int pi = 0; pi < path.size(); pi++) {
                int[] rc = path.get(pi);
                nodes.add(new double[]{cx(rc[1]), cz(rc[0])});
                Object own = owner[rc[0] * lm.cols + rc[1]];
                anchors.add("E".equals(tokens[rc[0] * lm.cols + rc[1]]) ? tunnelAt(rc) : own instanceof Town ? own : null);
                if (owner[rc[0] * lm.cols + rc[1]] == null) owner[rc[0] * lm.cols + rc[1]] = name; // placeholder until Road exists
                Double rise = sbs.get(pi);
                if (rise != null && pi + 1 < path.size()) addSwitchback(name, nodes, anchors, rc, path.get(pi + 1), rise);
            }
            Town endTown = adjacentTown(path.get(path.size() - 1), startTown);
            if (endTown != null && !(path.size() == 1 && endTown == startTown)) {
                double[] e1 = edgePoint(path.get(path.size() - 1), endTown);
                Double endRise = townSbs.get(path.size() - 1);   // and a steep climb into the end town
                double lx = cx(path.get(path.size() - 1)[1]), lz = cz(path.get(path.size() - 1)[0]);
                boolean endDescent = endRise != null && endRise > Math.hypot(e1[0] - lx, e1[1] - lz) * DESCENT_STEEP;
                if (endRise != null && !endDescent) addSwitchback(name, nodes, anchors, lx, lz, e1[0], e1[1], endRise);
                nodes.add(e1); anchors.add(endTown);
                if (endDescent) townDescent(name, nodes, anchors, endRise);
            }
            if (startDescent) {
                java.util.Collections.reverse(nodes); java.util.Collections.reverse(anchors);
                townDescent(name, nodes, anchors, startRise);
                java.util.Collections.reverse(nodes); java.util.Collections.reverse(anchors);
            }
            // Routes are ROAD_NARROWING blocks narrower than the atlas widths (2 a side), never under MIN_ROAD_WIDTH.
            double width = Math.max(MIN_ROAD_WIDTH, num(o, "width", DEFAULT_ROAD_WIDTH) - ROAD_NARROWING);
            avoidLakes(name, nodes, anchors, width / 2);
            RouteSpec spec = new RouteSpec(name, width / 2, str(o, "surface", null), nodes, anchors);
            spec.bridge = o.has("bridge") && o.get("bridge").isJsonPrimitive() && o.get("bridge").getAsBoolean();
            spec.connector = o.has("connector") && o.get("connector").isJsonPrimitive() && o.get("connector").getAsBoolean();
            Road road = spec.build();
            roads.add(road);
            specs.add(spec);
            for (int[] rc : path) if (name.equals(owner[rc[0] * lm.cols + rc[1]])) owner[rc[0] * lm.cols + rc[1]] = road;
        }

        for (JsonElement e : arr(places, "landmarks")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "landmark" + landmarks.size());
            JsonArray cells = arr(o, "cells");
            if (cells.isEmpty() || !o.has("structure") || o.get("structure").isJsonNull()) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} needs cells and a structure; skipped", placesName, name);
                continue;
            }
            int[] rc = rc(cells.get(0), placesName + " landmark " + name);
            String anchor = str(o, "anchor", null);
            double ox = 0, oz = 0; // optional offset in blocks from the cell centre
            if (o.has("offset")) { JsonArray of = o.getAsJsonArray("offset"); ox = of.get(0).getAsDouble(); oz = of.get(1).getAsDouble(); }
            double lx = cx(rc[1]) + ox, lz = cz(rc[0]) + oz;
            {   // A land landmark whose spot falls in a lake stands on the nearest dry shore instead (L-03)
                double reach = o.has("pad") && o.get("pad").isJsonObject() ? num(o.getAsJsonObject("pad"), "radius", 24) : 16;
                double[] shore = landmarkShore(name, options(o.get("structure")), anchor, lx, lz, reach);
                if (shore != null) { lx = shore[0]; lz = shore[1]; }
            }
            LandPad pad = null;
            if (o.has("pad") && o.get("pad").isJsonObject()) {
                JsonObject po = o.getAsJsonObject("pad");
                List<double[]> cs = new ArrayList<>();
                if (po.has("circles")) for (JsonElement ce : po.getAsJsonArray("circles")) {
                    JsonArray ca = ce.getAsJsonArray();
                    cs.add(new double[]{lx + ca.get(0).getAsDouble(), lz + ca.get(1).getAsDouble(), ca.get(2).getAsDouble()});
                } else cs.add(new double[]{lx, lz, num(po, "radius", 24)});
                pad = new LandPad(str(po, "group", name), cs.toArray(new double[0][]), Math.max(4, num(po, "blend", 24)));
                landPads.add(pad);
                // A fixed pad height ("y": first air block), e.g. a seabed hollowed to a set depth under a sea structure.
                if (po.has("y")) padHeights.put(pad.group, (int) num(po, "y", seaLevel()));
                if (anchor == null) anchor = "pad";
            }
            int rotation = switch (str(o, "rotation", "").toLowerCase(java.util.Locale.ROOT)) {
                case "none" -> 0; case "clockwise_90" -> 1; case "clockwise_180" -> 2; case "counterclockwise_90" -> 3; default -> -1;
            };
            if (anchor != null && !List.of("ground", "seabed", "underwater", "sea", "buried", "pad", "entrance").contains(anchor)) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} has unknown anchor {}; using the structure's own height", placesName, name, anchor);
                anchor = null;
            }
            if ("pad".equals(anchor) && pad == null) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} has anchor pad but no pad; using ground", placesName, name);
                anchor = "ground";
            }
            Landmark l = new Landmark(name, lx, lz, options(o.get("structure")), strings(o, "allow"),
                    anchor, (int) num(o, "depth", 0), strings(o, "without"), o.has("centre") && o.get("centre").getAsBoolean(), pad, rotation);
            landmarks.add(l);
            for (JsonElement c : cells) { int[] x = rc(c, name); owner[x[0] * lm.cols + x[1]] = l; }
        }
        snapToLandPads(specs);
        joinRoutes(specs);
        buildForks(places);
        for (JsonElement e : arr(places, "ports")) {   // gen/PortDecorator builds these
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "port" + ports.size());
            String side = str(o, "side", "S").toUpperCase(java.util.Locale.ROOT);
            if (!o.has("cell") || !"NSEW".contains(side) || side.length() != 1) {
                CobbleRegions.LOG.warn("[Cobble Regions] {}: port {} needs a cell and a side (N, S, E or W); skipped", placesName, name);
                continue;
            }
            int[] rc = rc(o.get("cell"), placesName + " port " + name);
            int dx = side.equals("E") ? 1 : side.equals("W") ? -1 : 0, dz = side.equals("S") ? 1 : side.equals("N") ? -1 : 0;
            ports.add(new Port(name, str(o, "town", null), cx(rc[1]), cz(rc[0]), dx, dz,
                    !o.has("pier") || o.get("pier").getAsBoolean(), lighthouseOf(o),
                    o.has("boat") && o.get("boat").getAsBoolean()));
        }
        buildTrails();
        buildIndex();
        CobbleRegions.LOG.info("[Cobble Regions] {}: {} towns, {} roads, {} cave routes, {} caverns, {}, {} landmarks",
                lm.name, towns.size(), roads.size(), tunnels.size(), caverns.size(), rivers.size() + " rivers, " + lakes.size() + " lakes", landmarks.size());
    }

    private static String lighthouseOf(JsonObject o) {
        if (!o.has("lighthouse") || o.get("lighthouse").isJsonNull()) return null;
        var e = o.get("lighthouse").getAsJsonPrimitive();
        if (e.isBoolean()) return e.getAsBoolean() ? "head" : null;
        String v = e.getAsString().toUpperCase(java.util.Locale.ROOT);
        return v.length() == 1 && "NSEW".contains(v) ? v : "head";
    }

    static final double SWITCHBACK_GRADE = 0.18, SWITCHBACK_MAX_SIDE = 56, SWITCHBACK_RADIUS = 12;
    /** Through a switchback turn the road is this much wider (each side) and level for SWITCHBACK_LANDING blocks either side. */
    static final double SWITCHBACK_WIDEN = 1.5, SWITCHBACK_LANDING = 10;
    /**
     * A town far below the route at its edge (Celestic in its valley, under a summit ~130 blocks higher): the climb is
     * steeper than DESCENT_STEEP over the half tile into the town, too much for the switchback's legs on that stretch
     * (they lay side by side 10 blocks apart, the road stayed up on the mountain and dropped ~115 blocks in the last
     * few). The legs are laid out over a longer stretch instead, each dropping DESCENT_GRADE along its length, with
     * DESCENT_GAP blocks of wall between one leg and the next; the road cuts down through the mountain along them.
     */
    static final double DESCENT_STEEP = 2.5, DESCENT_GRADE = 0.3, DESCENT_GAP = 14;

    /**
     * Switchbacks down into the town at the end of {@code nodes} (its edge, the last node). The plain route nodes within
     * the length the legs need are dropped and the zig-zag runs from the route node there to the edge; the turns are
     * anchored "descent" (shape only, like a switchback's) so the profile cuts the road down along them (profile()).
     */
    private void townDescent(String route, List<double[]> nodes, List<Object> anchors, double rise) {
        int last = nodes.size() - 1;
        if (last < 1) return;
        List<double[]> keepN = new ArrayList<>(nodes);
        List<Object> keepA = new ArrayList<>(anchors);
        double[] e = nodes.get(last);
        Object edgeAnchor = anchors.get(last);
        double side = SWITCHBACK_MAX_SIDE, drop = DESCENT_GRADE * (2 * side - 2 * SWITCHBACK_LANDING);
        int turns = (int) Math.ceil(rise / drop);
        double want = (turns + 1) * (drop + DESCENT_GAP);
        int j = last - 1;
        while (j > 0 && anchors.get(j) == null && Math.hypot(nodes.get(j)[0] - e[0], nodes.get(j)[1] - e[1]) < want) j--;
        double[] top = nodes.get(j);
        double D = Math.hypot(top[0] - e[0], top[1] - e[1]);
        int legs = (int) Math.max(2, Math.min(turns + 1, Math.floor(D / (DESCENT_GAP + 2 * SWITCHBACK_RADIUS))));
        int added = 0;
        if (D >= 2 * (drop + DESCENT_GAP)) {
            for (int i = last; i > j; i--) { nodes.remove(i); anchors.remove(i); }
            added = layTurns(nodes, anchors, top[0], top[1], e[0], e[1], legs, side, "descent", new StringBuilder());
            nodes.add(e); anchors.add(edgeAnchor);
        }
        if (added == 0) {   // no room for the long legs (an anchored node close by, or turns off the land): the ordinary switchback
            nodes.clear(); nodes.addAll(keepN); anchors.clear(); anchors.addAll(keepA);
            double[] b = nodes.remove(last); Object ba = anchors.remove(last);
            double[] a0 = nodes.get(last - 1);
            CobbleRegions.LOG.info("[Cobble Regions] {}: no room for switchbacks down into the town at {} {} ({} blocks)", route, (int) e[0], (int) e[1], (int) D);
            addSwitchback(route, nodes, anchors, a0[0], a0[1], b[0], b[1], rise);
            nodes.add(b); anchors.add(ba);
            return;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: switchbacks down {} blocks into the town at {} {}: {} turns over {} blocks (wanted {})", route,
                (int) rise, (int) e[0], (int) e[1], added, (int) D, (int) want);
    }

    /**
     * Zig-zag legs between two route tiles where the climb is steep: 2-4 legs whose length gives about SWITCHBACK_GRADE,
     * the turns pinned (anchor "switchback") so the meander and corner rounding keep them; each turn is moved in toward the
     * line until it is clear of sea, towns and tunnels. Logged.
     */
    private void addSwitchback(String route, List<double[]> nodes, List<Object> anchors, int[] a, int[] b, double rise) {
        addSwitchback(route, nodes, anchors, cx(a[1]), cz(a[0]), cx(b[1]), cz(b[0]), rise);
    }

    /** The same between two points (a town's edge and the route tile beside it). */
    private void addSwitchback(String route, List<double[]> nodes, List<Object> anchors, double ax, double az, double bx, double bz, double rise) {
        double L = Math.hypot(bx - ax, bz - az);
        if (L < 1) return;
        double need = rise / SWITCHBACK_GRADE;
        int legs = (int) Math.max(2, Math.min(4, Math.ceil(need / L)));
        double leg = need / legs, along = L / legs;
        double side = Math.min(SWITCHBACK_MAX_SIDE, Math.sqrt(Math.max(0, leg * leg - along * along)) / 2);
        if (side < 8) return;
        StringBuilder turnsLog = new StringBuilder();
        int added = layTurns(nodes, anchors, ax, az, bx, bz, legs, side, "switchback", turnsLog);
        if (added > 0) CobbleRegions.LOG.info("[Cobble Regions] {}: switchback with {} turns near {} {} (climb {} blocks over {} blocks), turns at{}", route, added,
                (int) ((ax + bx) / 2), (int) ((az + bz) / 2), (int) rise, (int) L, turnsLog);
        else CobbleRegions.LOG.info("[Cobble Regions] {}: no room for switchbacks near {} {}", route, (int) ((ax + bx) / 2), (int) ((az + bz) / 2));
    }

    /** The turns of a zig-zag from a to b ({@code legs} legs, turns {@code side} blocks either side of the line), anchored {@code tag}. */
    private int layTurns(List<double[]> nodes, List<Object> anchors, double ax, double az, double bx, double bz, int legs, double side, String tag, StringBuilder turnsLog) {
        double L = Math.hypot(bx - ax, bz - az), along = L / legs;
        double ux = (bx - ax) / L, uz = (bz - az) / L, px = -uz, pz = ux;
        int added = 0;
        // Each turn is a bend with a real radius: an entry and an exit point SWITCHBACK_RADIUS before and after the turn
        // along the line (both pinned), so the hairpin reads as a turn instead of collapsing to a point.
        double R = Math.min(along / 2 - 2, SWITCHBACK_RADIUS);
        for (int k = 1; k < legs; k++) {
            double f = (double) k / legs, o = (k % 2 == 1 ? side : -side);
            double x = ax + (bx - ax) * f, z = az + (bz - az) * f;
            double sc = 1;
            while (sc > 0.2 && !inCorridor(x + px * o * sc, z + pz * o * sc, x, z)) sc /= 2;
            if (sc <= 0.2) continue;
            double tx = x + px * o * sc, tz = z + pz * o * sc;
            turnsLog.append(' ').append((int) tx).append(',').append((int) tz);
            if (R >= 4) {
                nodes.add(new double[]{tx - ux * R, tz - uz * R}); anchors.add(tag);
                nodes.add(new double[]{tx + ux * R, tz + uz * R}); anchors.add(tag);
            } else { nodes.add(new double[]{tx, tz}); anchors.add(tag); }
            added++;
        }
        return added;
    }

    private Town adjacentTown(int[] rc) { return adjacentTown(rc, null); }

    /** A town next to this route cell, other than `not` if there is one (a one-tile route between two towns, e.g. Route 102). */
    private Town adjacentTown(int[] rc, Town not) {
        Town any = null;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int r = rc[0] + dr, c = rc[1] + dc;
            if ((dr != 0 || dc != 0) && r >= 0 && c >= 0 && r < lm.rows && c < lm.cols && owner[r * lm.cols + c] instanceof Town t) {
                if (t != not) return t;
                any = t;
            }
        }
        return any;
    }

    /** Point on the edge of the town cell next to this route cell (halfway between the two centres), pulled in to
     *  {@link #END_REACH} of a village's start chunk. */
    private double[] edgePoint(int[] rc, Town t) {
        int[] best = t.cells.get(0);
        double bd = Double.MAX_VALUE;
        for (int[] c : t.cells) {
            double d = Math.hypot(c[0] - rc[0], c[1] - rc[1]);
            if (d < bd) { bd = d; best = c; }
        }
        double[] p = {(cx(rc[1]) + cx(best[1])) / 2, (cz(rc[0]) + cz(best[0])) / 2};
        // C-06: a route meets a village's streets through the short connector connectTown lays once the village is laid
        // out, and only chunks within 8 of the village's start chunk are sure to be shaped after that. On a town several
        // tiles wide the tile edge lay further out (Oreburgh's west edge, where Oreburgh Gate's road arrives, ~170 blocks
        // from its start chunk): when those chunks came first the connector wasn't known yet, leaving 16 blocks of bare
        // ground and a 2-block step between the road's end and the streets. The road itself runs on to END_REACH.
        if (t.city == null && !t.onWater) {
            double sx = Math.floor(t.cx / 16) * 16 + 8, sz = Math.floor(t.cz / 16) * 16 + 8;
            double d = Math.max(Math.abs(p[0] - sx), Math.abs(p[1] - sz));
            if (d > END_REACH) { double f = END_REACH / d; p = new double[]{sx + (p[0] - sx) * f, sz + (p[1] - sz) * f}; }
        }
        return p;
    }

    /** Chebyshev distance from a village's start chunk centre within which a route's end at that town lies (7 chunks, so
     *  the connector to its streets is shaped after the village exists, whichever chunk generates first). */
    static final double END_REACH = 104;

    /**
     * A cave route's surface mouth never sits inside a town: path cells at either end that are town tiles are dropped, so
     * the passage opens on the first tile past the town (as in the games: Mt. Coronet's west entrance is on Route 211, just
     * east of Eterna). A mouth inside a town put its mound (the arch top plus cover, from the natural ground at the mouth)
     * over the town's levelled ground: Eterna's west half was raised 30-40 blocks and its village and gym were laid out on
     * that hill. Ends in a cavern stay; a route that would keep fewer than two cells is left as it is.
     */
    private List<int[]> mouthsOutOfTowns(List<int[]> path, String placesName, String name) {
        int a = 0, b = path.size() - 1;
        while (a < b && cavernAt(path.get(a)) == null && owner[path.get(a)[0] * lm.cols + path.get(a)[1]] instanceof Town) a++;
        while (b > a && cavernAt(path.get(b)) == null && owner[path.get(b)[0] * lm.cols + path.get(b)[1]] instanceof Town) b--;
        if (a == 0 && b == path.size() - 1) return path;
        if (b - a < 1) {
            CobbleRegions.LOG.warn("[Cobble Regions] {}: cave {} lies inside towns; its mouths stay where the map puts them", placesName, name);
            return path;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: cave {}: mouths moved out of the town ({} tile(s) at the start, {} at the end)", placesName, name, a, path.size() - 1 - b);
        return new ArrayList<>(path.subList(a, b + 1));
    }

    private Cavern cavernAt(int[] rc) {
        for (Cavern c : caverns) if (c.member[rc[0] * lm.cols + rc[1]]) return c;
        return null;
    }

    private Tunnel tunnelAt(int[] rc) {
        double x = cx(rc[1]), z = cz(rc[0]);
        for (Tunnel t : tunnels) if ((t.ax == x && t.az == z) || (t.bx == x && t.bz == z)) return t;
        return null;
    }

    /** Nudge interior nodes so roads don't run in perfect grid lines. Ends and town/tunnel joins stay put. */
    static final double BEND_MIN = 170, BEND_MAX = 330; // blocks between bends (half a meander wavelength)

    /**
     * Turns a route's tile-centre nodes into broad natural curves. Returns the new nodes {x[], z[]}; `anchors` gets
     * null entries for the nodes inserted between the originals.
     * <ol>
     *   <li>Rounds the grid's corners (a few passes of a moving average over free nodes).</li>
     *   <li>Doubles the node density (a node every ~40 blocks) so the curves stay smooth.</li>
     *   <li>Between each pair of pinned nodes (town edges, tunnel mouths) lays a meander of whole bends, every
     *       BEND_MIN..BEND_MAX blocks, whose offset is exactly zero at the pinned nodes and fades in over the first
     *       ~70 blocks, so town ends and the narrowing into town streets stay put.</li>
     *   <li>Keeps the road in its corridor: a displaced node may not reach the sea, a town or a tunnel; such nodes get a
     *       smaller offset, and the per-node scale is smoothed so this never makes a kink.</li>
     * </ol>
     */
    private double[][] wobble(double[] nx, double[] nz, List<Object> anchors, int seed) {
        int n = nx.length;
        if (n < 3) return new double[][]{nx, nz};
        boolean[] pinned = new boolean[n];
        pinned[0] = pinned[n - 1] = true;
        for (int i = 0; i < n; i++) if (anchors.get(i) != null) pinned[i] = true;
        // 1. Round the grid's right-angle corners.
        for (int pass = 0; pass < 3; pass++) {
            double[] ax = nx.clone(), az = nz.clone();
            for (int i = 1; i < n - 1; i++) {
                if (pinned[i]) continue;
                double sx = 0, sz = 0; int k = 0;
                for (int j = Math.max(0, i - 2); j <= Math.min(n - 1, i + 2); j++) { sx += ax[j]; sz += az[j]; k++; }
                nx[i] = sx / k; nz[i] = sz / k;
            }
        }
        // 2. Densify: a Catmull-Rom midpoint between each pair of nodes.
        int m = 2 * n - 1;
        double[] x = new double[m], z = new double[m];
        boolean[] pin = new boolean[m];
        List<Object> anc = new ArrayList<>(m);
        for (int i = 0; i < n; i++) {
            x[2 * i] = nx[i]; z[2 * i] = nz[i]; pin[2 * i] = pinned[i]; anc.add(anchors.get(i));
            if (i == n - 1) break;
            double x0 = nx[Math.max(0, i - 1)], z0 = nz[Math.max(0, i - 1)], x3 = nx[Math.min(n - 1, i + 2)], z3 = nz[Math.min(n - 1, i + 2)];
            x[2 * i + 1] = (-x0 + 9 * nx[i] + 9 * nx[i + 1] - x3) / 16;
            z[2 * i + 1] = (-z0 + 9 * nz[i] + 9 * nz[i + 1] - z3) / 16;
            anc.add(null);
        }
        anchors.clear(); anchors.addAll(anc);
        // 3. Meander between pinned nodes, along the rounded line.
        double[] arc = new double[m];
        for (int i = 1; i < m; i++) arc[i] = arc[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
        java.util.Random rnd = new java.util.Random(seed * 31L + lm.name.hashCode());
        double[] off = new double[m];
        int a = 0;
        while (a < m - 1) {
            int b = a + 1;
            while (!pin[b]) b++;
            double D = arc[b] - arc[a];
            if (b - a >= 2 && D > 120) {
                double bend = BEND_MIN + rnd.nextDouble() * (BEND_MAX - BEND_MIN);
                int bends = Math.max(1, (int) Math.round(D / bend));
                double len = D / bends;
                double amp = Math.min(Math.max(16, 0.17 * len), 0.22 * D) * (rnd.nextBoolean() ? 1 : -1);
                double ph2 = rnd.nextDouble() * Math.PI * 2;
                for (int i = a + 1; i < b; i++) {
                    double u = (arc[i] - arc[a]) / D, d = Math.min(arc[i] - arc[a], arc[b] - arc[i]);
                    double main = Math.sin(Math.PI * bends * u);
                    double extra = 0.22 * Math.sin(Math.PI * u) * Math.sin(Math.PI * bends * 2.3 * u + ph2); // breaks up the regular rhythm
                    off[i] = amp * (main + extra) * smoothstep(0, 70, d);
                }
            }
            a = b;
        }
        // 4. Corridor: largest of 1, 1/2, 1/4, 0 of the offset that keeps the node clear of sea, towns and tunnels.
        double[] scale = new double[m];
        double[] tx = new double[m], tz = new double[m];
        for (int i = 0; i < m; i++) {
            double dx = x[Math.min(m - 1, i + 1)] - x[Math.max(0, i - 1)], dz = z[Math.min(m - 1, i + 1)] - z[Math.max(0, i - 1)], l = Math.hypot(dx, dz);
            if (l < 1e-6) { dx = 1; dz = 0; l = 1; }
            tx[i] = dx / l; tz[i] = dz / l;
        }
        // Per stretch between pins, the meander's sign (which side it bends to first) that fits the corridor best.
        a = 0;
        while (a < m - 1) {
            int b = a + 1;
            while (!pin[b]) b++;
            double best = -1;
            double[] bestScale = null;
            for (int sign = 1; sign >= -1; sign -= 2) {
                double[] sc = new double[b - a + 1];
                double total = 0;
                for (int i = a; i <= b; i++) {
                    double o = off[i] * sign, f = 1;
                    if (o != 0) while (f > 0.2 && !inCorridor(x[i] - tz[i] * o * f, z[i] + tx[i] * o * f, x[i], z[i])) f /= 2;
                    sc[i - a] = f > 0.2 ? f : 0;
                    total += sc[i - a] * Math.abs(off[i]);
                }
                if (total > best + 1e-9) { best = total; bestScale = sc; if (sign == -1) for (int i = a; i <= b; i++) off[i] = -off[i]; }
                else if (sign == -1) { /* keep the first sign */ }
            }
            for (int i = a; i <= b; i++) scale[i] = bestScale[i - a];
            a = b;
        }
        double[] lo = new double[m];
        for (int i = 0; i < m; i++) { double v = 1; for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) v = Math.min(v, scale[j]); lo[i] = v; }
        for (int i = 0; i < m; i++) {
            if (pin[i]) continue;
            double v = 0; int k = 0;
            for (int j = Math.max(0, i - 2); j <= Math.min(m - 1, i + 2); j++) { v += lo[j]; k++; }
            double o = off[i] * Math.min(scale[i], v / k);
            x[i] -= tz[i] * o;
            z[i] += tx[i] * o;
        }
        return new double[][]{x, z};
    }

    /** A displaced route node may sit on land (not nearer the sea than it was or 32 blocks), and not in a town or tunnel cell. */
    private boolean inCorridor(double x, double z, double ox, double oz) {
        if (lakeInside(x, z) > -(LAKE_BANK * 0.5 + 8)) return false;
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return false;
        double coast = lm.sdfBlocks(lm.gu(x), lm.gv(z)), was = lm.sdfBlocks(lm.gu(ox), lm.gv(oz));
        if (coast < Math.min(32, was)) return false;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int rr = row(z + dr * 12.0), cc = col(x + dc * 12.0);
            if (rr < 0 || cc < 0 || rr >= lm.rows || cc >= lm.cols) return false;
            Object own = owner[rr * lm.cols + cc];
            if (own instanceof Town || own instanceof Tunnel || "E".equals(tokens[rr * lm.cols + cc])) return false;
        }
        return true;
    }

    /** Catmull-Rom through the nodes. Returns {x[], z[], t[]} (t = fractional node index, or arc length if !nodeParam). */
    static double[][] polyline(double[] nx, double[] nz, int sub, boolean nodeParam) {
        int n = nx.length;
        if (n == 1) return new double[][]{{nx[0]}, {nz[0]}, {0}};
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < n - 1; i++) {
            double x0 = nx[Math.max(0, i - 1)], z0 = nz[Math.max(0, i - 1)];
            double x1 = nx[i], z1 = nz[i], x2 = nx[i + 1], z2 = nz[i + 1];
            double x3 = nx[Math.min(n - 1, i + 2)], z3 = nz[Math.min(n - 1, i + 2)];
            for (int k = 0; k < sub; k++) {
                double t = (double) k / sub, t2 = t * t, t3 = t2 * t;
                double x = 0.5 * (2 * x1 + (-x0 + x2) * t + (2 * x0 - 5 * x1 + 4 * x2 - x3) * t2 + (-x0 + 3 * x1 - 3 * x2 + x3) * t3);
                double z = 0.5 * (2 * z1 + (-z0 + z2) * t + (2 * z0 - 5 * z1 + 4 * z2 - z3) * t2 + (-z0 + 3 * z1 - 3 * z2 + z3) * t3);
                pts.add(new double[]{x, z, i + t});
            }
        }
        pts.add(new double[]{nx[n - 1], nz[n - 1], n - 1});
        double[] x = new double[pts.size()], z = new double[pts.size()], t = new double[pts.size()];
        double s = 0;
        for (int i = 0; i < pts.size(); i++) {
            x[i] = pts.get(i)[0]; z[i] = pts.get(i)[1];
            if (i > 0) s += Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
            t[i] = nodeParam ? pts.get(i)[2] : s;
        }
        return new double[][]{x, z, t};
    }

    @SuppressWarnings("unchecked")
    private void buildIndex() {
        // Built into fresh lists and swapped in cell by cell at the end, so a rebuild (rivers moved once the terrain is
        // known) never shows a reader a half-built cell.
        List<int[]>[] fresh = new List[index.length];
        for (int i = 0; i < fresh.length; i++) fresh[i] = new ArrayList<>(0);
        building = fresh;
        try { buildInto(); } finally { building = null; }
        for (int i = 0; i < index.length; i++) index[i] = fresh[i];
    }

    private volatile List<int[]>[] building;

    private void buildInto() {
        List<int[]>[] index = building;
        for (int ti = 0; ti < towns.size(); ti++) {
            Town t = towns.get(ti);
            if (t.onWater) continue; // floating village: the sea stays as it is
            // Far enough to cover the town's connectors (route end -> street, shaped like a corridor) too: a route ending a
            // tile out from the town has its connector's corridor reaching a tile and a half further. With one tile, the
            // corridor stopped dead at a tile edge north of Vermilion: a straight 10-block wall across Route 6.
            int reach = (int) Math.ceil(Math.max(Math.max(TOWN_BLEND, MASK_BLEND_MAX + MASK_MARGIN), 1.5 * lm.cell + MAX_MARGIN) / lm.cell);
            for (int[] c : t.cells) addArea(new int[]{0, ti, -1}, c[1] - reach, c[0] - reach, c[1] + reach, c[0] + reach);
        }
        for (int ri = 0; ri < roads.size(); ri++) {
            Road r = roads.get(ri);
            double m = r.halfWidth + MAX_MARGIN + 2;
            for (int s = 0; s < r.px.length - 1; s++) addSegment(new int[]{1, ri, s}, r.px[s], r.pz[s], r.px[s + 1], r.pz[s + 1], m);
        }
        for (int ti = 0; ti < tunnels.size(); ti++) {
            Tunnel t = tunnels.get(ti);
            for (int s = 0; s < t.px.length - 1; s++) addSegment(new int[]{2, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + 2);
            if (t.cave) for (int s = 0; s < t.px.length - 1; s++) { // the mouth mound over each surface end's ramp
                double reach = Math.max(MOUTH_REACH, Math.min(MAX_RAMP, t.length() * MAX_RAMP_SHARE) + 10);
                boolean nearA = t.endA == null && t.ps[s] < reach, nearB = t.endB == null && t.length() - t.ps[s + 1] < reach;
                if (nearA || nearB) addSegment(new int[]{8, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + MOUND_SIDE);
            }
            if (t.cave) for (int s = 0; s < t.px.length - 1; s++)   // the cave floor banked up to the route (ROUTE_BANK)
                addSegment(new int[]{13, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + ROUTE_BANK + 1);
            if (t.natural) for (int s = 0; s < t.px.length - 1; s++)   // the natural chambers round its middle stretch
                addSegment(new int[]{10, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + HALL_REACH);
            if (t.cave) for (int end = 0; end < 2; end++) {   // the level approach in front of each surface mouth
                if ((end == 0 ? t.endA : t.endB) != null) continue;
                double[] m = mouthDir(t, end == 0);
                addSegment(new int[]{9, ti, end}, m[0], m[1], m[0] + m[2] * (MAX_APRON + APRON_FADE), m[1] + m[3] * (MAX_APRON + APRON_FADE),
                        t.halfWidth + APRON_SIDE);
            }
        }
        for (int ri = 0; ri < trails.size(); ri++) {   // side trails off natural caves, and the grotto at each one's end
            Trail tr = trails.get(ri);
            for (int k = 0; k < tr.px.length - 1; k++) addSegment(new int[]{11, ri, k}, tr.px[k], tr.pz[k], tr.px[k + 1], tr.pz[k + 1], tr.half + 2);
            if (tr.grotto) addSegment(new int[]{11, ri, -1}, tr.gx, tr.gz, tr.gx, tr.gz, GROTTO_R + 2);
        }
        for (int si = 0; si < sideCaverns.size(); si++) {   // side caverns off long cave routes
            SideCavern sc = sideCaverns.get(si);
            addSegment(new int[]{12, si, 0}, sc.cx, sc.cz, sc.cx, sc.cz, sc.radius + 20);
        }
        for (int ci = 0; ci < caverns.size(); ci++) {
            Cavern cv = caverns.get(ci);
            for (int i = 0; i < cv.member.length; i++) if (cv.member[i]) index[i].add(new int[]{3, ci, -1});
        }
        for (int li = 0; li < lakes.size(); li++) {
            Lake lk = lakes.get(li);
            if (lk.radius > 0) {
                // a round lake's shaping reaches its whole wobbly circle (up to 1.25 x the radius) plus the widest bank and
                // fade: indexing only around its member cells cut the bank off at a tile edge (a straight wall on some seeds)
                double m = lk.radius * 1.25 + LAKE_BANK_MAX + LAKE_FADE + 2;
                addArea(new int[]{5, li, -1}, col(lk.cx - m), row(lk.cz - m), col(lk.cx + m), row(lk.cz + m));
                continue;
            }
            int reach = (int) Math.ceil(lk.bank / lm.cell);
            for (int i = 0; i < lk.member.length; i++) if (lk.member[i]) {
                int r = i / lm.cols, c = i % lm.cols;
                addArea(new int[]{5, li, -1}, c - reach, r - reach, c + reach, r + reach);
            }
        }
        for (int pi = 0; pi < landPads.size(); pi++) {
            LandPad lp = landPads.get(pi);
            for (double[] c : lp.circles) {
                double m = c[2] + lp.blend + 2;
                addArea(new int[]{7, pi, -1}, col(c[0] - m), row(c[1] - m), col(c[0] + m), row(c[1] + m));
            }
        }
        for (int ri = 0; ri < rivers.size(); ri++) {
            River rv = rivers.get(ri);
            double m = rv.halfWidth * RIVER_WIDTH_MAX + RIVER_BANK_MAX + RIVER_FADE + 2 + (estimator == null ? RIVER_SEEK : 0);
            for (int s = rv.first; s < rv.lastSeg(); s++) addSegment(new int[]{4, ri, s}, rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], m);
        }
        for (int i = 0; i < pads.size(); i++) {   // route Pokemon Center pads (a rebuild kept losing them)
            Pad pd = pads.get(i);
            double m = PAD_RADIUS + PAD_BLEND_MAX + 2;
            addArea(new int[]{6, i, -1}, col(pd.x - m), row(pd.z - m), col(pd.x + m), row(pd.z + m));
        }
    }

    private void addSegment(int[] ref, double ax, double az, double bx, double bz, double margin) {
        int c0 = col(Math.min(ax, bx) - margin), c1 = col(Math.max(ax, bx) + margin);
        int r0 = row(Math.min(az, bz) - margin), r1 = row(Math.max(az, bz) + margin);
        addArea(ref, c0, r0, c1, r1);
    }

    private void addArea(int[] ref, int c0, int r0, int c1, int r1) {
        for (int r = Math.max(0, r0); r <= Math.min(lm.rows - 1, r1); r++)
            for (int c = Math.max(0, c0); c <= Math.min(lm.cols - 1, c1); c++) (building != null ? building : index)[r * lm.cols + c].add(ref);
    }

    // ------------------------------------------------------------------------------------ queries

    /** Set once, from the world's real RandomState. */
    public void setEstimator(HeightEstimator e) {
        if (this.estimator != null) return;
        this.estimator = e;
        // Now the terrain is known: rivers move onto the low ground nearby, then the lookup index follows them.
        for (River rv : rivers) seekValley(rv);
        // Set pieces that need the terrain to be planned (the Mt. Chimney cable car's station pads): added now, before any chunk.
        boolean padsAdded = dev.cobbleregions.gen.SetPieces.planPads(this);
        if (!rivers.isEmpty() || padsAdded) buildIndex();
    }

    /** A levelled pad added once the terrain is known (gen/SetPieces); the caller has the index rebuilt (setEstimator does). */
    public LandPad addLandPad(String group, double x, double z, double radius, double blend) {
        LandPad lp = new LandPad(group, new double[][]{{x, z, radius}}, blend);
        landPads.add(lp);
        return lp;
    }

    /** A landmark pad's level set by its planner (instead of the natural ground's median under it). */
    public void setLandPadHeight(LandPad lp, int y) { padHeights.put(lp.group, y); }

    /** The shaped height of a round lake's bank at (x, z) (the water level inside it, the natural ground past it), or NaN. */
    public double lakeBankHeight(String name, double x, double z) {
        for (Lake lk : lakes) {
            if (lk.radius <= 0 || !lk.name.equals(name)) continue;
            double level = lakeLevel(lk), e = roundInside(lk, x, z);
            if (e >= 0) return level;
            double d = -e, nat = naturalNear(x, z);
            double bankW = Math.max(lk.bank, Math.min(LAKE_BANK_MAX, Math.abs(nat - level - 1) * LAKE_SLOPE));
            return d >= bankW ? nat : level + 1 + (nat - level - 1) * smoothstep(0, bankW, d);
        }
        return Double.NaN;
    }

    /** Natural ground (before CobbleRegions's shaping) at (x, z); 64 before the terrain is known. */
    public int naturalGround(double x, double z) { return estimate(x, z); }

    /**
     * A round lake (by name) seen from (x, z): {centre x, centre z, radius, distance from its centre at which its shaping ends
     * in that direction (shore + bank + fade)}, or null.
     */
    /**
     * How far inside a round lava lake's shore this point is (positive in the lava, negative out on its banks), for the
     * nearest such lake within `margin` blocks of its shore; NaN if there is none.
     */
    public double lavaShore(double x, double z, double margin) {
        double best = Double.NaN;
        for (Lake lk : lakes) {
            if (lk.radius <= 0 || !"lava".equals(lk.fluid)) continue;
            double e = roundInside(lk, x, z);
            if (e > -margin && (Double.isNaN(best) || e > best)) best = e;
        }
        return best;
    }

    public double[] lakeReach(String name, double x, double z) {
        for (Lake lk : lakes) {
            if (lk.radius <= 0 || !lk.name.equals(name)) continue;
            // the natural ground out on the bank in that direction (the bank slopes to the ground at each column)
            double dd = Math.max(1e-6, Math.hypot(x - lk.cx, z - lk.cz)), pr = lk.radius * 1.25 + LAKE_BANK_MAX * 0.5;
            double level = lakeLevel(lk), nat = naturalNear(lk.cx + (x - lk.cx) / dd * pr, lk.cz + (z - lk.cz) / dd * pr);
            double bankW = Math.max(lk.bank, Math.min(LAKE_BANK_MAX, Math.abs(nat - level - 1) * LAKE_SLOPE));
            return new double[]{lk.cx, lk.cz, lk.radius, lk.radius * 1.25 + bankW + LAKE_FADE};
        }
        return null;
    }

    public static final double RIVER_WIDEN = 1.6, RIVER_MIN_WIDTH = 12, RIVER_SEEK = 72;

    /** Densify a river's atlas points (at most ~100 blocks apart, levels interpolated) and meander it ({x, z, levels or null}). */
    private double[][] meanderRiver(double[] nx, double[] nz, double[] lv, int seed) {
        List<double[]> d = new ArrayList<>();
        for (int i = 0; i < nx.length; i++) {
            if (i > 0) {
                double len = Math.hypot(nx[i] - nx[i - 1], nz[i] - nz[i - 1]);
                int parts = Math.max(1, (int) Math.ceil(len / 100));
                for (int k = 1; k < parts; k++) {
                    double f = (double) k / parts;
                    d.add(new double[]{nx[i - 1] + (nx[i] - nx[i - 1]) * f, nz[i - 1] + (nz[i] - nz[i - 1]) * f,
                            lv == null ? Double.NaN : lv[i - 1] + (lv[i] - lv[i - 1]) * f});
                }
            }
            d.add(new double[]{nx[i], nz[i], lv == null ? Double.NaN : lv[i]});
        }
        int n = d.size();
        double[] x = new double[n], z = new double[n], l = new double[n];
        for (int i = 0; i < n; i++) { x[i] = d.get(i)[0]; z[i] = d.get(i)[1]; l[i] = d.get(i)[2]; }
        if (n < 3) return new double[][]{x, z, lv == null ? null : l};
        List<Object> anchors = new ArrayList<>();
        for (int i = 0; i < n; i++) anchors.add(null);
        double[][] w = wobble(x, z, anchors, seed);
        double[] l2 = null;
        if (lv != null) {
            l2 = new double[w[0].length];
            for (int j = 0; j < l2.length; j++) { int i = j / 2; l2[j] = (j % 2 == 0 || i + 1 >= n) ? l[i] : (l[i] + l[i + 1]) / 2; }
        }
        return new double[][]{w[0], w[1], l2};
    }

    /**
     * Move a river's line onto the low ground within RIVER_SEEK blocks to either side (smoothly, ends fixed), so it runs
     * down valleys instead of cutting a slot through high ground.
     */
    private void seekValley(River rv) {
        int n = rv.px.length;
        if (n < 6) return;
        List<double[]> mouthKeep = mouthKeep();
        double[] off = new double[n], nxs = new double[n], nzs = new double[n];
        for (int k = 0; k < n; k++) {
            double dx = rv.px[Math.min(n - 1, k + 1)] - rv.px[Math.max(0, k - 1)], dz = rv.pz[Math.min(n - 1, k + 1)] - rv.pz[Math.max(0, k - 1)];
            double len = Math.hypot(dx, dz);
            if (len < 1e-6) continue;
            nxs[k] = -dz / len; nzs[k] = dx / len;
            if (k % 3 != 0 && k != n - 1) { off[k] = Double.NaN; continue; } // sampled every third point, interpolated below
            double best = Double.MAX_VALUE;
            for (double o = -RIVER_SEEK; o <= RIVER_SEEK; o += 24) {
                double qx = rv.px[k] + nxs[k] * o, qz = rv.pz[k] + nzs[k] * o;
                if (lm.sdfBlocks(lm.gu(qx), lm.gv(qz)) < 0 && Math.abs(o) > 0) continue; // never out to sea
                double cost = estimate(qx, qz) + 0.08 * Math.abs(o);
                if (overMouth(mouthKeep, qx, qz, rv.halfWidth * RIVER_WIDTH_MAX)) cost += 10000;
                if (cost < best) { best = cost; off[k] = o; }
            }
        }
        for (int k = 0; k < n; k++) if (Double.isNaN(off[k])) {
            int a = k - k % 3, b = Math.min(n - 1, a + 3);
            off[k] = off[a] + (off[b] - off[a]) * (k - a) / (double) Math.max(1, b - a);
        }
        // Smooth the offsets (a wide moving average, twice) and fade them in from both ends.
        for (int pass = 0; pass < 2; pass++) {
            double[] sm = new double[n];
            for (int k = 0; k < n; k++) {
                double sum = 0; int c = 0;
                for (int j = Math.max(0, k - 6); j <= Math.min(n - 1, k + 6); j++) { sum += off[j]; c++; }
                sm[k] = sum / c;
            }
            off = sm;
        }
        double moved = 0;
        for (int k = 0; k < n; k++) {
            double f = smoothstep(0, 8, Math.min(k, n - 1 - k));
            rv.px[k] += nxs[k] * off[k] * f;
            rv.pz[k] += nzs[k] * off[k] * f;
            moved = Math.max(moved, Math.abs(off[k] * f));
        }
        rv.arc = null;
        if (moved > 8) CobbleRegions.LOG.info("[Cobble Regions] River {}: moved onto the low ground nearby (up to {} blocks)", rv.name, (int) moved);
        // The smoothing can bring the line back over a mouth: push it clear there with a smooth sideways bend.
        for (int pass = 0; pass < 4; pass++) {
            double[] add = new double[n];
            boolean any = false;
            for (int k = 1; k < n - 1; k++) {
                if (!overMouth(mouthKeep, rv.px[k], rv.pz[k], rv.halfWidth * RIVER_WIDTH_MAX)) continue;
                double need = Double.NaN;
                for (double e = 4; e <= RIVER_SEEK + 48 && Double.isNaN(need); e += 4)
                    for (double sg : new double[]{1, -1}) {
                        double qx = rv.px[k] + nxs[k] * e * sg, qz = rv.pz[k] + nzs[k] * e * sg;
                        if (lm.sdfBlocks(lm.gu(qx), lm.gv(qz)) < 0 || overMouth(mouthKeep, qx, qz, rv.halfWidth * RIVER_WIDTH_MAX)) continue;
                        need = (e + 4) * sg; break;
                    }
                if (Double.isNaN(need)) continue;
                any = true;
                for (int j = Math.max(1, k - BEND_REACH); j <= Math.min(n - 2, k + BEND_REACH); j++) {
                    double v = need * 0.5 * (1 + Math.cos(Math.PI * (j - k) / (BEND_REACH + 1)));
                    if (Math.abs(v) > Math.abs(add[j])) add[j] = v;
                }
            }
            if (!any) break;
            for (int k = 0; k < n; k++) { rv.px[k] += nxs[k] * add[k]; rv.pz[k] += nzs[k] * add[k]; }
            rv.arc = null;
        }
        // A river whose planned end lies on a cave mouth (Hoenn river 5 rising at Fiery Path's entrance) can't be bent off
        // it: the end is fixed. It starts (or ends) just short of the mouth instead.
        double wmax = rv.halfWidth * RIVER_WIDTH_MAX;
        int a = 0, b = n - 1;
        while (a < n / 3 && (overMouth(mouthKeep, rv.px[a], rv.pz[a], wmax) || overMouth(mouthKeep, rv.px[a + 1], rv.pz[a + 1], wmax))) a++;
        while (b > n - 1 - n / 3 && (overMouth(mouthKeep, rv.px[b], rv.pz[b], wmax) || overMouth(mouthKeep, rv.px[b - 1], rv.pz[b - 1], wmax))) b--;
        if (a > 0 || b < n - 1) {
            rv.first = a; rv.last = b;
            CobbleRegions.LOG.info("[Cobble Regions] River {}: its {} kept short of a cave mouth", rv.name, a > 0 && b < n - 1 ? "ends are" : a > 0 ? "source is" : "end is");
        }
        for (int k = a; k <= b; k++) if (overMouth(mouthKeep, rv.px[k], rv.pz[k], wmax)) {
            String cave = "?";
            for (double[] m : mouthKeep) if (project(m[0], m[1], m[2], m[3], rv.px[k], rv.pz[k])[0] < rv.halfWidth + m[4] + 8) { cave = tunnels.get((int) m[5]).name; break; }
            CobbleRegions.LOG.warn("[Cobble Regions] River {} still runs over {}'s shallow passage at {} {} (point {} of {})", rv.name, cave, (int) rv.px[k], (int) rv.pz[k], k, n);
            break;
        }
    }

    /**
     * How far into a cave route from a surface mouth a river must keep off the passage. There the floor has only begun to
     * ramp down (RAMP_GRADE), so a river channel over it cuts its roof open: Wayward Cave's passage ran under the Route 205
     * river 2 blocks below the water, right behind its mouth, and the river poured into an open trench.
     */
    static final double MOUTH_KEEP = 72;
    /** How far in front of a surface mouth (its level approach) a river must keep off. */
    static final double MOUTH_FRONT = 24;
    /** Points either side of a river point pushed off a mouth that bend with it (the line has a point every ~6 blocks). */
    static final int BEND_REACH = 12;

    /** Line segments {x0, z0, x1, z1, half width} a river must keep off: each cave route's passage near its surface mouths
     *  and the approach in front of them. */
    private List<double[]> mouthKeep() {
        List<double[]> out = new ArrayList<>();
        for (Tunnel t : tunnels) {
            if (!t.cave) continue;
            double L = t.length();
            for (boolean atA : new boolean[]{true, false}) {
                if (!t.surfaceEnd(atA)) continue;
                double[] m = mouthDir(t, atA);
                out.add(new double[]{m[0], m[1], m[0] + m[2] * MOUTH_FRONT, m[1] + m[3] * MOUTH_FRONT, t.halfWidth, tunnels.indexOf(t)});
                double prev = atA ? 0 : L;
                for (double d = 16; d <= Math.min(MOUTH_KEEP, L) + 1e-6; d += 16) {
                    double s0 = prev, s1 = atA ? Math.min(L, d) : Math.max(0, L - d);
                    double[] p0 = t.pointAt(s0), p1 = t.pointAt(s1);
                    out.add(new double[]{p0[0], p0[1], p1[0], p1[1], t.halfWidth, tunnels.indexOf(t)});
                    prev = s1;
                }
            }
        }
        return out;
    }

    /** Whether a river of half width hw centred at (x, z) would lie over one of the keep-off segments (with 8 blocks of bank). */
    private static boolean overMouth(List<double[]> keep, double x, double z, double hw) {
        for (double[] k : keep) if (project(k[0], k[1], k[2], k[3], x, z)[0] < hw + k[4] + 8) return true;
        return false;
    }

    public boolean covers(double x, double z) {
        return x >= lm.originX && z >= lm.originZ && x < lm.originX + (double) lm.cols * lm.cell && z < lm.originZ + (double) lm.rows * lm.cell;
    }

    /** Overlay token at a block position ("." outside). */
    public String token(double x, double z) {
        int c = col(x), r = row(z);
        return r < 0 || c < 0 || r >= lm.rows || c >= lm.cols ? "." : tokens[r * lm.cols + c];
    }

    public Object ownerAt(double x, double z) {
        int c = col(x), r = row(z);
        return r < 0 || c < 0 || r >= lm.rows || c >= lm.cols ? null : owner[r * lm.cols + c];
    }

    /**
     * Geometry-only atlas river signal for the ridge/weirdness density function. This deliberately does not call
     * {@link #column(int, int)} or the terrain estimator: density evaluation itself calls this method.
     */
    public double riverValleyWeight(double x, double z) {
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return 0;
        double best = 0;
        for (int[] ref : index[r * lm.cols + c]) {
            if (ref[0] != 4) continue;
            River rv = rivers.get(ref[1]);
            int s = ref[2];
            double[] pr = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            double d = pr[0] - riverHalfWidth(rv, s, pr[1]);
            double w = d <= 0 ? 1 : 1 - smoothstep(0, RIVER_VALLEY_FADE, d);
            best = Math.max(best, w);
        }
        return best;
    }

    /**
     * Ridge/weirdness at (x, z) steered so vanilla makes an atlas river's valley there. Vanilla's rivers are where the
     * weirdness noise crosses zero: |w| below 0.05 is its river biome, and its terrain spline drops the ground below sea
     * level for a little beyond that (the aquifer fills it with sea-level water). Its own zero crossings are as wide as
     * the noise happens to make them; here |w| is held to a V across the river instead: 0.05 at the river's edge (so the
     * river biome is as wide as the river), then rising steeply up the banks until it meets the natural noise. Only ever
     * pulls |w| down, keeps its sign (which picks biome variants), and fades back to the natural value well out from the
     * river, inside the river's index margin, so it never steps. A broad blend toward zero (every |w| scaled down over
     * ~50 blocks) made lakes 60-150 blocks wide instead of rivers.
     */
    public double riverRidges(double x, double z, double natural) {
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return natural;
        double a = Math.abs(natural), best = a;
        for (int[] ref : index[r * lm.cols + c]) {
            if (ref[0] != 4) continue;
            River rv = rivers.get(ref[1]);
            int s = ref[2];
            double[] pr = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            double hw = riverHalfWidth(rv, s, pr[1]), dc = pr[0], edge = dc - hw;
            if (edge >= RIVER_RIDGE_OUT) continue;
            double bank = Math.max(4, hw * 0.5);
            double v = edge <= 0 ? RIVER_RIDGE_EDGE * dc / hw : RIVER_RIDGE_EDGE + RIVER_RIDGE_BANK * edge / bank;
            v = Math.min(a, v);
            v += (a - v) * smoothstep(RIVER_RIDGE_KEEP, RIVER_RIDGE_OUT, edge);
            best = Math.min(best, v);
        }
        return Math.copySign(best, natural);
    }

    /** riverRidges: |weirdness| at a river's edge, its rise per bank width beyond, and where it fades back to natural. */
    static final double RIVER_RIDGE_EDGE = 0.05, RIVER_RIDGE_BANK = 0.15, RIVER_RIDGE_KEEP = 40, RIVER_RIDGE_OUT = 70;

    /** Static validator invariant: every river segment centre must be indexed into the valley-noise mask. */
    public boolean riverValleysIndexed() {
        for (River rv : rivers) for (int s = rv.first; s < rv.lastSeg(); s++) {
            double x = (rv.px[s] + rv.px[s + 1]) * 0.5, z = (rv.pz[s] + rv.pz[s + 1]) * 0.5;
            if (riverValleyWeight(x, z) < 0.999) return false;
        }
        return true;
    }

    public Column column(int x, int z) {
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return Column.NONE;
        List<int[]> refs = index[r * lm.cols + c];
        if (refs.isEmpty()) return Column.NONE;
        boolean offshore = lm.sdfBlocks(lm.gu(x), lm.gv(z)) < -6;
        double townRaw = 0;
        double roadW = 0, townW = 0, townH = 0, riverW = 0, riverH = 0, water = Double.NaN;
        double roadEdge = Double.MAX_VALUE, riverEdge = Double.MAX_VALUE, tunnelD = Double.MAX_VALUE, tunnelFloor = 0, tunnelS = 0;
        double moundH = Double.NEGATIVE_INFINITY; // a cave mouth's mound (raises the ground only)
        Tunnel moundT = null; boolean moundBehind = false;   // the mound's route, and whether this column is behind its mouth
        double apronW = 0, apronH = 0;             // the level approach in front of a cave mouth (cuts and fills)
        double cavernFloor = 0, cavernTop = 0, roadS = 0, deck = Double.NaN, deckEdge = Double.MAX_VALUE, edgeH = Double.NaN, padW = 0, padH = 0, padCore = 0, landW = 0, landH = 0, landRaw = 0;
        double roadCore = 0, roadAccW = 0, roadAccH = 0, roadGradeH = 0; // road corridors: strongest core weight, height blended over nearby roads; grade (same weights)
        double heldW = 0, heldCore = 0, heldAccW = 0, heldAccH = 0, heldGradeH = 0; // the deck road's own corridor, held back (below)
        double boreD = Double.MAX_VALUE, otherD = Double.MAX_VALUE; // distance to a ridge tunnel's line / to the open road
        int bridge = 0;
        Road road = null; Town town = null; Tunnel tunnel = null; Cavern cavern = null; River river = null;
        Tunnel hall = null; double hallD = Double.MAX_VALUE, hallS = 0;
        Tunnel tunnel2 = null; double tunnel2D = Double.MAX_VALUE, tunnel2S = 0;   // a second cave route crossing near this one
        Tunnel bankT = null; double bankD = Double.MAX_VALUE, bankS = 0;   // the nearest cave route, for its banks
        Cavern natCavern = null; double natE = 0;
        Trail trail = null, grotto = null; double trailD = Double.MAX_VALUE, trailU = 0, grottoD = Double.MAX_VALUE;
        SideCavern side = null; double sideE = 0;
        // B-02: under a bridge deck the ground stays natural. The road nearest this column, if its nearest point is on one
        // of its bridge spans, gives no corridor from its other segments here: their shaping (round each segment's end)
        // reached under short decks and filled the planned gap, so a quarter of all bridges stood 1-3 blocks over solid
        // ground. Past a deck's end the road's fill stops in a face across the road (the bridge's abutment).
        Road deckRoad = null;
        {
            double nearest = SHOULDER + MAX_BLEND + OUTER_FADE;
            boolean onSpan = false;
            for (int[] ref : refs) {
                if (ref[0] != 1) continue;
                Road rd = roads.get(ref[1]);
                int s = ref[2];
                double[] p = project(rd.px[s], rd.pz[s], rd.px[s + 1], rd.pz[s + 1], x, z);
                if (p[0] >= nearest) continue;
                double sArc = rd.ps[s] + (rd.ps[s + 1] - rd.ps[s]) * p[1];
                profile(rd);
                nearest = p[0]; deckRoad = rd; onSpan = rd.spanAt(sArc) != null;
            }
            if (!onSpan) deckRoad = null;
        }
        for (int[] ref : refs) {
            switch (ref[0]) {
                case 0 -> {
                    Town t = towns.get(ref[1]);
                    double w = townWeight(t, x, z);
                    if (w > 0 && w >= townRaw) {
                        townRaw = w; town = t;
                        int level = townHeight(t);
                        if (w >= 0.999) { townW = 1; townH = level; }
                        else {
                            // The blend ring is shaped as a height, not a density mix: the ground runs from the natural level to
                            // the town level as the weight rises (at most ~1.5 x relief / blend width per block), and the
                            // town takes full control of the shape a third of the way in, so the mix can't leave a wall.
                            double nat = naturalNear(x, z);
                            townW = Math.min(1, RING_CONTROL * w);
                            townH = nat + (level - nat) * w;
                        }
                        townH = seaSide(t, x, z, w, townH);
                    }
                    double[][] cs = t.connectors;
                    // R-01: a village's connectors exist only once it is laid out, and only chunks within 8 of its start
                    // chunk are sure to be shaped after that: past that the connector's slopes fade out like the town's
                    // ring (MASK_REACH). Its cut reached ~60 blocks past the route's end, and a chunk shaped before the
                    // village had none: a straight 27-block wall along a chunk border by Viridian's west edge.
                    double reachW = cs == null || t.fixedMask ? 1 : 1 - smoothstep(MASK_REACH_FADE, MASK_REACH,
                            Math.max(Math.abs(x - (Math.floor(t.cx / 16) * 16 + 8)), Math.abs(z - (Math.floor(t.cz / 16) * 16 + 8))));
                    if (cs != null && reachW > 0) for (int k = 0; k < cs.length; k++) {
                        double[] q = project(cs[k][0], cs[k][1], cs[k][2], cs[k][3], x, z);
                        double edge = q[0] - TOWN_HALF_WIDTH;
                        // The connector's grade runs evenly from the route's end to the town level at the street, and the
                        // ground along it is shaped like a route's corridor (not painted onto the natural bumps).
                        Road cr = t.connectorRoads[k];
                        double endS = Math.hypot(cr.px[0] - cs[k][0], cr.pz[0] - cs[k][1]) < 1 ? 0 : cr.length();
                        double h = roadHeightAt(cr, endS) + (townHeight(t) - roadHeightAt(cr, endS)) * q[1];
                        if (edge < roadEdge) { roadEdge = edge; road = cr; edgeH = h; }
                        // slopes as wide as a route's for the depth of the cut or fill at the connector's centre line here
                        double qx = cs[k][0] + (cs[k][2] - cs[k][0]) * q[1], qz = cs[k][1] + (cs[k][3] - cs[k][1]) * q[1];
                        double blend = Math.max(CONNECTOR_BLEND, Math.min(MAX_BLEND, Math.abs(h - smoothNatural(qx, qz)) * 2));
                        double[] cor = edge >= SHOULDER + blend + OUTER_FADE ? null : corridor(x, z, edge, h, blend);
                        if (cor != null) {
                            double k4 = cor[0] * (Math.pow(cor[1], 4) + 1e-4) * reachW;
                            roadAccW += k4; roadAccH += k4 * cor[2]; roadGradeH += k4 * h;
                            roadW = Math.max(roadW, cor[0] * reachW); roadCore = Math.max(roadCore, cor[1] * reachW);
                        }
                    }
                }
                case 1 -> {
                    Road rd = roads.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(rd.px[s], rd.pz[s], rd.px[s + 1], rd.pz[s + 1], x, z);
                    double sArc = rd.ps[s] + (rd.ps[s + 1] - rd.ps[s]) * p[1];
                    double edge = p[0] - rd.halfWidthAt(sArc);
                    if (edge > SHOULDER + MAX_BLEND + OUTER_FADE) { if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = Double.NaN; } break; }
                    double h = roadHeightAt(rd, sArc);   // first: it works out the profile (and the cut/fill depths marginAt reads)
                    int bi = rd.boreAt(sArc);
                    if (bi >= 0 && bi < rd.boreTunnels.length) {
                        // In a ridge tunnel: no shaping (the hill stays), the passage is carved at the road's grade.
                        Tunnel bt = rd.boreTunnels[bi];
                        if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = h; }
                        if (p[0] < tunnelD) { tunnelD = p[0]; tunnel = bt; tunnelS = sArc - rd.bores[bi][0]; tunnelFloor = surfaceY(h) + 1; }
                        if (p[0] < bt.halfWidth + MAX_MARGIN) boreD = Math.min(boreD, p[0]); // the corridor width over the passage
                        break;
                    }
                    otherD = Math.min(otherD, p[0]);
                    double[] cor = corridor(x, z, edge, h, marginAt(rd, sArc));
                    if (cor == null) { if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = Double.NaN; } break; }
                    if (rd.seaGapAt(sArc)) break; // a Surf gap: no road over the open sea
                    double[] span = rd.spanAt(sArc);
                    if (span == null && offshore) {
                        // Never raise land in the sea beside a road. The road itself runs on over the sea on a deck at its
                        // grade until it reaches land: a sea bridge's span ends where the shallows come within BRIDGE_DROP
                        // of its grade, and the road stopped there over the water, a 4-block drop off the deck's end into
                        // the sea (Route 12-15, Skyarrow Bridge). The style is the nearest span's, or wood.
                        if (edge <= 2 && surfaceY(h) >= seaLevel()) {
                            if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = h; }
                            if (edge < deckEdge) {
                                deckEdge = edge; deck = surfaceY(h); bridge = 1;
                                for (double[] sp : rd.spans) if (sArc - sp[1] < OFFSHORE_DECK_STYLE && sp[0] - sArc < OFFSHORE_DECK_STYLE) bridge = (int) sp[2];
                            }
                        }
                        break;
                    }
                    if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = h; }
                    if (span != null) {
                        // Bridge span: the ground below stays natural, the deck (and its rails) is built at the grade.
                        if (edge <= 2 && edge < deckEdge) { deckEdge = edge; deck = surfaceY(h); bridge = (int) span[2]; }
                    } else if (rd != deckRoad) {
                        // Corridor height, blended over every road segment near here, weighted towards the one whose core is
                        // nearest (two routes meeting at different grades slope into each other instead of meeting in a wall).
                        double k4 = cor[0] * (Math.pow(cor[1], 4) + 1e-4);
                        roadAccW += k4; roadAccH += k4 * cor[2]; roadGradeH += k4 * h;
                        roadW = Math.max(roadW, cor[0]); roadCore = Math.max(roadCore, cor[1]);
                    } else {
                        double k4 = cor[0] * (Math.pow(cor[1], 4) + 1e-4);
                        heldAccW += k4; heldAccH += k4 * cor[2]; heldGradeH += k4 * h;
                        heldW = Math.max(heldW, cor[0]); heldCore = Math.max(heldCore, cor[1]);
                    }
                }
                case 2 -> {
                    Tunnel t = tunnels.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
                    double sArc = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1];
                    if (p[0] < tunnelD) {
                        // the cave route this one displaces stays known as the second (where two routes cross)
                        if (tunnel2 == t) { tunnel2 = null; tunnel2D = Double.MAX_VALUE; }
                        if (tunnel != null && tunnel != t && tunnel.cave && tunnelD < tunnel2D) { tunnel2 = tunnel; tunnel2D = tunnelD; tunnel2S = tunnelS; }
                        tunnelD = p[0]; tunnel = t;
                        tunnelS = sArc;
                        tunnelFloor = tunnelFloor(t, tunnelS);
                    } else if (t != tunnel && t.cave && p[0] < tunnel2D) { tunnel2 = t; tunnel2D = p[0]; tunnel2S = sArc; }
                }
                case 10 -> {
                    Tunnel t = tunnels.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
                    if (p[0] < hallD) { hallD = p[0]; hall = t; hallS = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1]; }
                }
                case 13 -> {
                    Tunnel t = tunnels.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
                    if (p[0] < bankD) { bankD = p[0]; bankT = t; bankS = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1]; }
                }
                case 12 -> {
                    SideCavern sc = sideCaverns.get(ref[1]);
                    double e = sc.radius - Math.hypot(x - sc.cx, z - sc.cz) + 18 * cheese(x * 0.9, 41000, z * 0.9);
                    if (e > sideE) { sideE = e; side = sc; }
                }
                case 11 -> {
                    Trail tr = trails.get(ref[1]);
                    int k = ref[2];
                    if (k < 0) { double g = Math.hypot(x - tr.gx, z - tr.gz); if (g < grottoD) { grottoD = g; grotto = tr; } break; }
                    double[] p = project(tr.px[k], tr.pz[k], tr.px[k + 1], tr.pz[k + 1], x, z);
                    if (p[0] < trailD) { trailD = p[0]; trail = tr; trailU = (tr.ps[k] + (tr.ps[k + 1] - tr.ps[k]) * p[1]) / tr.ps[tr.ps.length - 1]; }
                }
                case 8 -> {
                    Tunnel t = tunnels.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
                    double sArc = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1];
                    double h = mouthMound(t, s, p, sArc, x, z);
                    if (h > moundH) {
                        moundH = h; moundT = t;
                        moundBehind = (t.endA == null && sArc > 0.5 && sArc < t.length() / 2) || (t.endB == null && t.length() - sArc > 0.5 && sArc >= t.length() / 2);
                    }
                }
                case 9 -> {
                    Tunnel t = tunnels.get(ref[1]);
                    double[] a = mouthApron(t, ref[2] == 0, x, z);
                    if (a != null && a[0] > apronW) { apronW = a[0]; apronH = a[1]; }
                }
                case 3 -> {
                    Cavern cv = caverns.get(ref[1]);
                    double e = insideCavern(cv, x, z);
                    if (e > 0 && cv.natural) { if (e > natE) { natE = e; natCavern = cv; } break; }
                    if (e > 0) {
                        double cf = cavernFloor(cv);
                        // Rock cover: the cavern's one floor level comes from the ground at its centre, so cells reaching under
                        // lower ground would open to the sky (a stone sheet with lanterns over the land north of Saffron).
                        // The roof stays CAVERN_COVER blocks under the natural ground; where that leaves no room, no cavern.
                        double top = Math.min(cf + cv.height * Math.min(1, Math.sqrt(e / 16.0)), naturalNear(x, z) - CAVERN_COVER);
                        if (top < cf + 4) break;
                        cavern = cv;
                        cavernFloor = cf;
                        cavernTop = top; // domed edges, and lowered under low ground
                        if (cv.pool > 0) {   // lake bed: down from the wall ledge and from the island's shore
                            double d = Math.hypot(x - cv.cx, z - cv.cz);
                            double dip = smoothstep(cv.island, cv.island + 8, d) * smoothstep(10, 18, e);
                            cavernFloor -= Math.round(cv.pool * dip);
                        }
                    }
                }
                case 7 -> {
                    LandPad lp = landPads.get(ref[1]);
                    double d = Double.MAX_VALUE;
                    for (double[] dc : lp.circles) d = Math.min(d, Math.hypot(x - dc[0], z - dc[1]) - dc[2]);
                    double w = d <= 0 ? 1 : 1 - smoothstep(0, lp.blend * padEdge(x, z), d);
                    if (w > landRaw) {   // a height blend (like a town's ring), not a density mix: no wall at its edge
                        landRaw = w;
                        double lv = landPadHeight(lp);
                        if (w >= 0.999) { landW = 1; landH = lv; }
                        else { double nat = naturalNear(x, z); landW = Math.min(1, padControl() * w); landH = nat + (lv - nat) * w; }
                    }
                }
                case 6 -> {
                    Pad pd = pads.get(ref[1]);
                    double d = Math.hypot(x - pd.x, z - pd.z);
                    if (d > pd.radius + PAD_BLEND_MAX || NO_PADS.get()) break;
                    double lv = padLevel(pd);
                    // the blend widens with the height difference (1 in 2), so a pad cut into a slope has no cliff ring
                    double bl = d <= pd.radius ? PAD_BLEND : Math.max(PAD_BLEND, Math.min(PAD_BLEND_MAX, Math.abs(naturalNear(x, z) - lv) * 2));
                    double w = d <= pd.radius ? 1 : 1 - smoothstep(pd.radius, pd.radius + bl * padEdge(x, z), d);
                    if (w > padCore) {   // height blend from the pad level out to the natural ground
                        padCore = w;
                        if (w >= 0.999) { padW = 1; padH = lv; }
                        else { double nat = naturalNear(x, z); padW = Math.min(1, padControl() * w); padH = nat + (lv - nat) * w; }
                    }
                }
                case 5 -> {
                    if (offshore) break; // never shape lake banks out in the sea
                    Lake lk = lakes.get(ref[1]);
                    double e = lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z); // + inside, - outside (blocks)
                    if (lk.radius > 0 && e < 0) {
                        // Round lake shore: from just above the water up (or down) to the natural ground here, at 1 in
                        // LAKE_SLOPE, then fading into the terrain: no flat rim ring and no wall where the ground is high.
                        // The slope runs to the natural ground at this very column (not one height per angle sampled at
                        // the shore): where the land keeps rising behind the shore (a crater, a mountain flank) the bank
                        // meets it at the bank's outer edge instead of leaving a wall at the fade (seed 1: 130 high).
                        double level = lakeLevel(lk), d = -e, nat = naturalNear(x, z);
                        double bankW = Math.max(lk.bank, Math.min(LAKE_BANK_MAX, Math.abs(nat - level - 1) * LAKE_SLOPE));
                        double w = d <= bankW ? 1 : 1 - smoothstep(bankW, bankW + LAKE_FADE, d);
                        if (w > 0 && w >= riverW) {
                            riverW = w;
                            riverH = level + 1 + (nat - level - 1) * smoothstep(0, bankW, d);
                            if (d < 4) riverH = Math.max(riverH, level + 1);   // a low lip holds the water where the ground falls away
                        }
                        break;
                    }
                    double w = e >= 0 ? 1 : 1 - smoothstep(0, lk.bank, -e);
                    if (w > 0 && w >= riverW) {
                        double level = lakeLevel(lk);
                        riverW = w;
                        // Basin deepening away from the shore; low banks just above the water outside it.
                        riverH = e >= 0 ? level + 1 - Math.min(lk.depth, 1 + e / 3) : level + 2;
                        if (e >= 0) water = level;
                    }
                }
                default -> {
                    if (offshore) break; // a river's banks never reach out into the sea (its mouth is open water anyway)
                    River rv = rivers.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
                    double d = p[0];
                    double hw = riverHalfWidth(rv, s, p[1]);
                    double edge = d - hw;
                    if (edge < riverEdge) {
                        riverEdge = edge; river = rv;
                        double level = riverLevel(rv, rv.pt[s] + (rv.pt[s + 1] - rv.pt[s]) * p[1]);
                        if (edge <= 0) {
                            // MaskedRidges gives the river vanilla's own valley (its ridge band, as wide as the river here).
                            // Only where that valley floor still stands above the river's bed is the bed cut: rounded,
                            // deepest mid-stream, and as wide as the river is at this point, so where vanilla's valley is
                            // deeper its own shape stays. A flat bed one block under the water at one width all along read as
                            // a carved channel.
                            double bedFade = Math.min(4, hw);
                            double w = 1 - smoothstep(Math.max(0, hw - bedFade), hw, d);
                            if (w > 0 && w >= riverW) {
                                riverW = w;
                                double u = Math.min(1, d / Math.max(1, hw));
                                double depth = 1 + Math.max(0, Math.min(RIVER_MAX_DEPTH, hw / 3) - 1) * (1 - u * u);
                                riverH = Math.min(naturalNear(x, z), level - depth);
                                water = w >= 0.5 ? level : Double.NaN;
                            }
                        }
                    }
                }
            }
        }
        // A roadside Pokemon Center pad is flat at the road's grade by the pad; on the road itself the road's own grade wins.
        // Over a ridge tunnel the hill stays: no other segment of the road may shape the ground above the passage.
        // The deck road's held-back corridor still shapes a column on its road that gets no deck after all (another road
        // nearer at about the deck's height takes the column, below): left out, that column would have no ground at all.
        if (heldAccW > 0) {
            boolean deckGone = !Double.isNaN(deck) && roadEdge < deckEdge - 0.01 && (Double.isNaN(edgeH) || deck - surfaceY(edgeH) < 5);
            if (deckGone || (Double.isNaN(deck) && roadEdge <= 2)) {
                roadAccW += heldAccW; roadAccH += heldAccH; roadGradeH += heldGradeH;
                roadW = Math.max(roadW, heldW); roadCore = Math.max(roadCore, heldCore);
            }
        }
        if (boreD < otherD) { roadW = 0; roadCore = 0; roadAccW = 0; } // nearer the passage than any open stretch
        double roadH = roadAccW > 0 ? roadAccH / roadAccW : 0;
        double roadGrade = roadAccW > 0 ? roadGradeH / roadAccW : 0;
        if (padCore > roadCore && roadEdge > 1.5) { roadW = padW; roadCore = padCore; roadH = padH; }
        // Where a route is nearer than any bridge deck (a junction, or two routes side by side), that route's own
        // surface wins: a deck never overrides another road at a different height.
        // A deck well above the nearer road (an overpass, 5+ blocks of headroom) stays whole, so the bridge has no gap.
        if (!Double.isNaN(deck) && roadEdge < deckEdge - 0.01 && (Double.isNaN(edgeH) || deck - surfaceY(edgeH) < 5)) { deck = Double.NaN; bridge = 0; }
        // A road crossing water above the waterline bridges it at its own grade. (Unless it is in a cave route's passage: a
        // cave entrance 80 blocks off counted, and Route 24-25 on seed 7302915546 crossed a river as planks on the water.)
        boolean inPassage = tunnel != null && tunnelD < tunnel.halfWidth + MAX_MARGIN;
        if (Double.isNaN(deck) && road != null && roadEdge <= 2 && !Double.isNaN(water) && !inPassage && !Double.isNaN(edgeH)) {
            int y = surfaceY(edgeH);
            if (y >= Math.floor(water) + 1) { deck = y; bridge = 1; }
        }
        // Who shapes the ground. Each shaper holds its own level in its core: a town's built ground, then a river or lake
        // (its water and channel; roads bridge it), then a road's surface. Outside the cores the levels are blended,
        // weighted by weight^4 (the strongest dominates, but two shapers meeting at different heights slope into each
        // other across their blend rings instead of switching over in a wall).
        // A landmark pad shapes the ground like a town (they don't overlap): flat in its core, blending out around it.
        // Rivers and lakes keep out of big cities: no water within CITY_WATER_GAP of a city build's levelled ground, and
        // within CITY_WATER_CLAMP only below the city's level (a river beside Saffron stood above the build and poured down
        // a tower's face). There the river simply ends; its channel is left to the natural ground.
        if (riverW > 0) {
            for (Town t : towns) {
                if (t.city == null || !t.fixedMask || t.mask == null) continue;
                double d = maskDistance(t, x, z);
                if (d >= CITY_WATER_CLAMP) continue;
                if (d < CITY_WATER_GAP || (!Double.isNaN(water) && water > townHeight(t) - 3)) { water = Double.NaN; riverW = 0; break; }
            }
        }
        boolean landWins = landW > townW;
        if (landWins) { townW = landW; townH = landH; town = null; if (landRaw >= 0.999) townRaw = 1; }
        double ringW = landWins ? landRaw : townRaw; // how far into the town / pad ring this column is (0 outside, 1 flat)
        double flatW, flatH;
        if (townRaw >= 0.999) {
            flatW = 1; flatH = townH; water = Double.NaN; deck = Double.NaN; bridge = 0;
        } else if (padCore >= 0.999 && roadEdge > 1.5) {
            // A pad's own disc (a route Pokemon Center's, a city gatehouse's in the city's blend ring) is level at its road's
            // height: the town ring around it doesn't tilt it, or the building on it floats on one side. A planned building
            // pad is dry infrastructure and wins over a river/lake crossing it; previously water won here and submerged
            // Saffron's gatehouse even though its pad and doors were at the road grade.
            flatW = 1; flatH = padH; water = Double.NaN; deck = Double.NaN; bridge = 0;
        } else if (!Double.isNaN(water) && riverW > 0) {
            flatW = riverW; flatH = riverH;
        } else if (townW > 0 && roadW > 0 && riverW <= 0) {
            // A route in a town's (or city's, or landmark pad's) blend ring. The road runs from its own grade (at the ring's
            // outer edge) down or up to the ring's surface (where the ring is flat), and its cut or fill slopes into the
            // ring's surface, not into the natural ground the ring is leaving. Blending the two as rivals left walls beside
            // the road at every city exit on a hillside: the road held its profile (Saffron's Route 7 ran 15 blocks above
            // the ring) while its corridor's sides stood at the natural height.
            // Towards a cave mouth the road's own grade wins over the ring: the ring blends into the natural ground, and
            // a mouth on the hillside beside a town (Hearthome's 207-208 entrance) had the road pulled 12 blocks above
            // its floor, up a ramp into the passage.
            double ringUse = ringW;
            // Towards a bridge likewise: the deck's ends are at the road's grade, and the ring pulled the road beside a
            // bridge leaving Hearthome (Route 209) 7 blocks under the deck's end, which stood as a wall off the road.
            // (Over a shorter reach: the ring still has to bring the road down to the town's core between the two, and over
            // 32 blocks the road stood 5 blocks above Hearthome's core at its edge.)
            if (road != null) {
                double dm = mouthDistance(road, roadS), db = spanDistance(road, roadS);
                if (dm < MOUTH_RING_EASE) ringUse *= smoothstep(0, MOUTH_RING_EASE, dm);
                if (db < BRIDGE_RING_EASE) ringUse *= smoothstep(0, BRIDGE_RING_EASE, db);
            }
            double grade = roadGrade + (townH - roadGrade) * ringUse;
            // Never pulled below both the town's level and its own grade: in the ring's outer part its surface is the natural
            // ground, and where that dips (a dry valley between Veilstone and Turnback Cave's mouth) the road followed it
            // into a 14-block trench and climbed out again. It crosses such a dip at its grade, on a fill.
            if (town != null) grade = Math.max(grade, Math.min(roadGrade, townHeight(town)) - 1);
            // Never pulled under the water by a waterside town's shelf (2 under the water, seaSide): the road dropped to
            // the waterline and was painted as planks on the water, 2-3 blocks below the banks (Floaroma, Route 205).
            grade = Math.max(grade, seaLevel() + 1);
            flatW = Math.max(townW, roadW);
            flatH = townH + (grade - townH) * roadCore;
        } else if (roadCore >= 0.999) {   // the road and its shoulder
            flatW = 1; flatH = roadH;
        } else {
            double a = Math.pow(townW, 4), b = Math.pow(riverW, 4), cw = Math.pow(roadW, 4), sum = a + b + cw;
            flatW = Math.max(townW, Math.max(riverW, roadW));
            flatH = sum <= 0 ? 0 : (a * townH + b * riverH + cw * roadH) / sum;
        }
        // Up to a bridge's end the road's core is at that road's own grade, which is where the deck's end is. Blended with
        // the roads round it (a switchback's lower leg, a town ring) it stayed 2-3 blocks under the deck's end (Route 209
        // leaving Hearthome), a step up onto the bridge.
        if (road != null && Double.isNaN(deck) && Double.isNaN(water) && roadEdge < SHOULDER + 6 && townRaw < 0.999 && flatW > 0) {
            double ds = spanDistance(road, roadS);
            if (ds < BRIDGE_END_HOLD * 2) {
                double hold = (1 - smoothstep(BRIDGE_END_HOLD, BRIDGE_END_HOLD * 2, ds)) * (1 - smoothstep(SHOULDER, SHOULDER + 6, roadEdge));
                flatH += (roadHeightAt(road, roadS) - flatH) * hold;
            }
        }
        if (!Double.isNaN(deck) && flatW <= 0) flatH = deck + 1;
        // The rock cover over a cavern counts from the shaped ground too: where a town, city or road lowers the land, the
        // cavern's roof stays CAVERN_COVER under it (the Routes 5-6 underground path opened a hole by Saffron's lane).
        if (cavern != null && flatW > 0.3) {
            cavernTop = Math.min(cavernTop, flatH - CAVERN_COVER);
            if (cavernTop < cavernFloor + 4) { cavern = null; cavernFloor = 0; cavernTop = 0; }
        }
        // A river or lake whose water stands above a town's level ground in the town's blend ring would hang there as a
        // wall of water: the town wins, the water stops short of it.
        if (!Double.isNaN(water) && townW > 0.3 && water > townH + 1) water = Double.NaN;
        if (moundH > Double.NEGATIVE_INFINITY && Double.isNaN(water)) {
            // A cave mouth's mound: only ever raises the ground (in mountains the mountainside is the mound), never over the
            // road's own surface, so the route runs straight in through the arch the tunnel carves in its front.
            double base = flatW > 0 ? flatH * flatW + naturalNear(x, z) * (1 - flatW) : naturalNear(x, z);
            double keep = roadEdge <= 0 ? 0 : 1 - roadCore * 0.85;
            // Behind the mouth, a road that ends there doesn't shape the hill: its corridor reached past its end over the
            // passage and lowered the mound, and Wayward Cave's first 15 blocks lay open to the sky.
            if (moundBehind && road != null && mouthDistance(road, roadS) < 1 && endsAt(road, moundT)) keep = 1;
            // a town's levelled ground (its core) is never raised by a mound
            if (town != null && townRaw >= 0.999) keep = 0;
            if (moundH > base && keep > 0) { flatH = base + (moundH - base) * keep; flatW = 1; }
        }
        // The approach fades out into a town's ring instead of stopping at its core in a wall (9 blocks at Hearthome).
        if (town != null) apronW *= 1 - Math.max(0, Math.min(1, townRaw));
        if (apronW > 0 && Double.isNaN(water) && !(town != null && townRaw >= 0.999) && roadCore < 0.999) {
            // In front of a cave mouth the ground is levelled to the mouth's floor (cut through a bump, filled over a dip),
            // so the mouth always opens onto walkable ground (playtest 2026-12-01: mouths blocked by the slope in front).
            double base = flatW > 0 ? flatH * flatW + naturalNear(x, z) * (1 - flatW) : naturalNear(x, z);
            flatH = base + (apronH - base) * apronW; flatW = Math.max(flatW, apronW);
        }
        double hallFloor = 0, hallTop = 0, hallOpen = 0, chasmClear = 0;
        String hallStyle = null, hallOwner = null;   // hallOwner: the cave route or cavern the chamber belongs to
        if (hall != null) {
            double[] hv = hall(hall, hallS, hallD, x, z, flatW > 0.3 ? flatH : Double.NaN);
            if (hv != null) { hallFloor = hv[0]; hallTop = hv[1]; hallOpen = hv[2]; hallStyle = hall.style; hallOwner = hall.name; chasmClear = hv[3]; }
        }
        if (natCavern != null) {
            double[] hv = cavernHall(natCavern, natE, x, z, flatW > 0.3 ? flatH : Double.NaN);
            if (hv != null && (hallStyle == null || hv[2] > hallOpen)) { hallFloor = hv[0]; hallTop = hv[1]; hallOpen = hv[2]; hallStyle = natCavern.style; hallOwner = natCavern.name; chasmClear = hv[3]; }
        }
        if (side != null) {
            double[] hv = sideHall(side, sideE, x, z, flatW > 0.3 ? flatH : Double.NaN);
            if (hv != null && (hallStyle == null || hv[2] > hallOpen)) { hallFloor = hv[0]; hallTop = hv[1]; hallOpen = hv[2]; hallStyle = side.style; hallOwner = side.passage.tunnel.name; chasmClear = hv[3]; }
        }
        if (bankT != null && hallStyle != null && chasmClear <= 0) {
            // The cave route lies in the floor, not on a deck over it (maintainer: "they float above the cave floor, a
            // massive winding unsupported bridge ... They should be embedded into the floor of the caves, not floating
            // above, though bridges over uneven parts are great"). The floor comes up to the route's floor, or down to it,
            // sloping 1 in 1 away from the route's edge; where it lies more than ROUTE_BANK below, the route stays a bridge.
            double tf = Math.floor(tunnelFloor(bankT, bankS)), out = Math.max(0, bankD - bankT.halfWidth);
            if (hallFloor < tf && tf - hallFloor <= ROUTE_BANK) hallFloor = Math.max(hallFloor, tf - out);
            else if (hallFloor > tf) hallFloor = Math.min(hallFloor, tf + out);
        }
        double hallClear = chasmClear;
        if (trail != null && trailD < trail.half || grotto != null && grottoD < GROTTO_R) {
            // a side trail and its grotto open whatever rock stands in their way, at their own floor
            // 4 more blocks of rock than a chamber keeps: Mt. Moon's first grotto came out 3 under the real ground
            double cap = coverGround(x, z) - CAVERN_COVER - 4;
            if (flatW > 0.3) cap = Math.min(cap, flatH - CAVERN_COVER - 4);
            if (trail != null && trailD < trail.half) {
                double tf = trailFloor(trail, trailU);
                double tr = trailD / trail.half;   // a side cavern's passage is arched like a small cave route
                double head = trail.half > TRAIL_HALF ? 5 + 3 * Math.sqrt(1 - tr * tr) : 6 + 2 * cheese(x, 35000, z);
                double top = Math.min(cap, Math.max(hallStyle != null ? hallTop : 0, tf + head));
                if (top >= tf + 4) {
                    hallFloor = tf; hallTop = top; hallOpen = Math.max(hallStyle != null ? hallOpen : 0, 0.8);
                    hallClear = Math.min(trail.half > TRAIL_HALF ? head : 5, top - tf); hallStyle = trail.style; hallOwner = trail.owner();
                }
            }
            if (grotto != null && grottoD < GROTTO_R) {
                double gf = trailFloor(grotto, 1), gr = grottoD / GROTTO_R;
                double dome = Math.min(cap, gf + 6 + 14 * Math.sqrt(1 - gr * gr) + 2 * cheese(x, 33000, z));
                if (dome >= gf + 5) {
                    hallTop = Math.max(hallStyle != null && hallFloor <= gf + 2 ? hallTop : 0, dome); hallFloor = gf;
                    hallOpen = Math.max(hallStyle != null ? hallOpen : 0, 1 - gr);
                    hallClear = Math.max(hallClear, gr < 0.75 ? dome - gf - 1 : 0); hallStyle = grotto.style; hallOwner = grotto.owner();
                }
            }
        }
        double capY = summitCap(x, z);
        if (flatW <= 0 && tunnel == null && road == null && cavern == null && hallStyle == null && Double.isNaN(capY)) return Column.NONE;
        return new Column(flatW, flatH, roadEdge, road, townW > 0 ? town : null, tunnelD, tunnelFloor, tunnelS, tunnel,
                cavern, cavernFloor, cavernTop, river, water, roadS, deck, bridge, Double.isNaN(deck) ? Double.MAX_VALUE : Math.min(deckEdge, roadEdge),
                hallStyle, hallFloor, hallTop, hallOpen, hallClear, capY, hallOwner,
                tunnel2 != null && tunnel != null && tunnel.cave && tunnel2D < tunnel2.halfWidth + 8 ? tunnel2 : null, tunnel2D,
                tunnel2 != null && tunnel != null && tunnel.cave && tunnel2D < tunnel2.halfWidth + 8 ? tunnelFloor(tunnel2, tunnel2S) : Double.NaN);
    }

    /**
     * A landmark pad's height (first air block, like a town's): the median natural ground over its discs (centre and a
     * ring at 60% of the radius), shared by its group, never below sea level + 2.
     */
    public int landPadHeight(LandPad lp) {
        Integer h = padHeights.get(lp.group);
        if (h != null) return h;
        List<Integer> hs = new ArrayList<>();
        for (LandPad o : landPads) {
            if (!o.group.equals(lp.group)) continue;
            for (double[] c : o.circles) {
                hs.add(estimate(c[0], c[1]));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    hs.add(estimate(c[0] + Math.cos(a) * c[2] * 0.6, c[1] + Math.sin(a) * c[2] * 0.6));
                }
            }
        }
        hs.sort(Integer::compare);
        int v = Math.max(seaLevel() + 2, hs.get(hs.size() / 2));
        if (estimator != null) padHeights.put(lp.group, v);
        return v;
    }

    /** River water level at a position along it: interpolated between its points, or sea level. */
    private double riverLevel(River rv, double t) {
        if (rv.levels == null) return seaLevel() - 1;
        double[] lv = fittedLevels(rv);
        int i = (int) Math.floor(t);
        if (i >= lv.length - 1) return lv[lv.length - 1];
        double f = t - i;
        return lv[i] * (1 - f) + lv[i + 1] * f;
    }

    /**
     * A river never runs above the land: at each point its water stays at least 2 blocks under the lowest natural ground
     * across the channel and its banks (so the banks only ever cut down), and it never rises toward the mouth. Without
     * this a planned level could sit above the real terrain and the banks would build an aqueduct.
     */
    private double[] fittedLevels(River rv) {
        double[] lv = rv.fitted;
        if (lv != null) return lv;
        int n = rv.levels.length;
        lv = new double[n];
        for (int i = 0; i < n; i++) {
            int k = 0;   // the smoothed-line point at original point i
            while (k < rv.pt.length - 1 && rv.pt[k] < i) k++;
            int k0 = Math.max(0, k - 1), k1 = Math.min(rv.pt.length - 1, k + 1);
            double dx = rv.px[k1] - rv.px[k0], dz = rv.pz[k1] - rv.pz[k0], len = Math.hypot(dx, dz);
            double nx = len > 0 ? -dz / len : 0, nz = len > 0 ? dx / len : 0, off = rv.halfWidth + RIVER_BANK;
            double ground = Math.min(estimate(rv.px[k], rv.pz[k]),
                    Math.min(estimate(rv.px[k] + nx * off, rv.pz[k] + nz * off), estimate(rv.px[k] - nx * off, rv.pz[k] - nz * off)));
            lv[i] = Math.max(seaLevel() - 1, Math.min(rv.levels[i], ground - 2));
            if (i > 0) lv[i] = Math.min(lv[i], lv[i - 1]);   // downhill toward the mouth only
        }
        if (estimator != null) {
            rv.fitted = lv;
            double worst = 0; int low = 0;
            for (int i = 0; i < n; i++) if (rv.levels[i] - lv[i] > 0.5) { low++; worst = Math.max(worst, rv.levels[i] - lv[i]); }
            if (low > 0) CobbleRegions.LOG.info("[Cobble Regions] River {}: {} of {} points lowered to the ground (by up to {} blocks)", rv.name, low, n, (int) worst);
        }
        return lv;
    }

    /** Signed distance (blocks, + inside) to the shore of a round lake, whose radius wobbles smoothly with the angle. */
    private static double roundInside(Lake lk, double x, double z) {
        double dx = x - lk.cx, dz = z - lk.cz, a = Math.atan2(dz, dx);
        int h = lk.name.hashCode();
        double wob = 1 + 0.11 * Math.sin(3 * a + (h & 7)) + 0.07 * Math.sin(5 * a + ((h >> 3) & 7)) + 0.05 * Math.sin(2 * a + ((h >> 6) & 7));
        return lk.radius * wob - Math.hypot(dx, dz);
    }

    /**
     * The deepest bed of a water lake over (x, z), out to its bank (its level + 1 - depth), or +infinity: what a cavern's
     * depth and a cave route's cover count from under a lake, not the natural ground the lake was cut into (C-02: Lake
     * Verity's cavern, 49 under the natural ground, lay in the lake itself). Lava craters keep their own plan.
     */
    double lakeBed(double x, double z) {
        double bed = Double.POSITIVE_INFINITY;
        if (estimator == null) return bed;
        for (Lake lk : lakes) {
            if (!"water".equals(lk.fluid) || lk.radius > 0 && Math.hypot(x - lk.cx, z - lk.cz) > lk.radius * 1.4 + 200) continue;
            double e = lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z);
            if (e >= -lk.bank) bed = Math.min(bed, lakeLevel(lk) + 1 - lk.depth);
        }
        return bed;
    }

    /** A lake's water level: fixed, or `below` blocks under the median natural ground around its rim. */
    private double lakeLevel(Lake lk) {
        if (Double.isNaN(lk.below)) return lk.level;
        Double v = lk.rimLevel;
        if (v == null) {
            double[] hs = rimHeights(lk).clone();
            java.util.Arrays.sort(hs);
            // Under the low ground round the shore (the 20th percentile: one ravine or outlet valley mustn't drain a
            // highland lake to sea level), so its banks cut down nearly everywhere.
            // Never under the sea's top water block (sea level - 1, as for rivers): at sea level itself a lake by the
            // coast stood one block over the sea beside it, a step in the water held by a one-block rim (Lake Verity).
            v = Math.max(seaLevel() - 1, hs[Math.min(hs.length - 1, (int) (hs.length * lk.rimQuantile))] - lk.below);
            if (estimator != null) {   // don't cache the placeholder before the estimator exists
                lk.rimLevel = v;
                CobbleRegions.LOG.info("[Cobble Regions] Lake {}: water at Y {}, natural ground round the shore Y {} (lowest) / {} (median) / {} (highest)",
                        lk.name, (int) Math.floor(v), (int) hs[0], (int) hs[hs.length / 2], (int) hs[hs.length - 1]);
            }
        }
        return v;
    }

    /** Natural ground just outside a round lake's shore, every 15 degrees (the shore wobbles with the angle). */
    private double[] rimHeights(Lake lk) {
        double[] hs = lk.rimH;
        if (hs == null) {
            hs = new double[24];
            for (int i = 0; i < hs.length; i++) {
                double a = i * Math.PI * 2 / hs.length, ca = Math.cos(a), sa = Math.sin(a);
                double rr = lk.radius;   // find the wobbly shore along this ray, then sample 6 blocks beyond it
                for (int k = 0; k < 8; k++) rr += roundInside(lk, lk.cx + ca * rr, lk.cz + sa * rr);
                hs[i] = estimate(lk.cx + ca * (rr + 6), lk.cz + sa * (rr + 6));
            }
            if (estimator != null) lk.rimH = hs;
        }
        return hs;
    }

    /** Natural ground just outside a round lake's shore in the direction of (x, z), interpolated between the samples. */
    private double rimAt(Lake lk, double x, double z) {
        double[] hs = rimHeights(lk);
        double a = Math.atan2(z - lk.cz, x - lk.cx);
        if (a < 0) a += Math.PI * 2;
        double f = a / (Math.PI * 2) * hs.length;
        int i = (int) Math.floor(f) % hs.length;
        double t = f - Math.floor(f);
        t = t * t * (3 - 2 * t);
        return hs[i] * (1 - t) + hs[(i + 1) % hs.length] * t;
    }

    /** The CobbleRegions lake whose water is at (x, z), or null. */
    public Lake lakeAt(double x, double z) {
        int c = col(x), r = row(z);
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) return null;
        for (int[] ref : index[r * lm.cols + c]) {
            if (ref[0] != 5) continue;
            Lake lk = lakes.get(ref[1]);
            if ((lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z)) >= 0) return lk;
        }
        return null;
    }

    /** Signed distance in blocks to the edge of a cell set: positive inside, negative outside (to ~2 cells). */
    private double signedInside(boolean[] member, double x, double z) {
        int c0 = col(x), r0 = row(z);
        boolean in = r0 >= 0 && c0 >= 0 && r0 < lm.rows && c0 < lm.cols && member[r0 * lm.cols + c0];
        double best = 3.0 * lm.cell;
        for (int dr = -2; dr <= 2; dr++) for (int dc = -2; dc <= 2; dc++) {
            int r = r0 + dr, c = c0 + dc;
            boolean m = r >= 0 && c >= 0 && r < lm.rows && c < lm.cols && member[r * lm.cols + c];
            if (m == in) continue;
            double x0 = lm.originX + (double) c * lm.cell, z0 = lm.originZ + (double) r * lm.cell;
            double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + lm.cell));
            double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + lm.cell));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return in ? best : -best;
    }

    /** Blocks from (x, z) to the nearest cell that isn't part of the cavern (0 outside it). */
    private double insideCavern(Cavern cv, double x, double z) {
        int c0 = col(x), r0 = row(z);
        if (r0 < 0 || c0 < 0 || r0 >= lm.rows || c0 >= lm.cols || !cv.member[r0 * lm.cols + c0]) return 0;
        double best = 3.0 * lm.cell;
        for (int dr = -2; dr <= 2; dr++) for (int dc = -2; dc <= 2; dc++) {
            int r = r0 + dr, c = c0 + dc;
            boolean in = r >= 0 && c >= 0 && r < lm.rows && c < lm.cols && cv.member[r * lm.cols + c];
            if (in) continue;
            double x0 = lm.originX + (double) c * lm.cell, z0 = lm.originZ + (double) r * lm.cell;
            double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + lm.cell));
            double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + lm.cell));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return best;
    }

    /** Top water/ice block of the planned lake containing this point, or {@link Integer#MIN_VALUE} outside a lake. */
    public int lakeSurfaceAt(double x, double z) {
        Lake lk = lakeAt(x, z);
        return lk == null ? Integer.MIN_VALUE : (int) Math.floor(lakeLevel(lk));
    }

    /** Cavern floor: `depth` below the natural ground at its centre (never into the bottom 10 blocks of the world). */
    /** Top water block of a cavern's underground lake (one below the dry floor), or NaN without one. */
    public double cavernWater(Cavern cv) { return cv.pool > 0 ? Math.floor(cavernFloor(cv)) - 2 : Double.NaN; }

    public double cavernFloor(Cavern cv) {
        Double f = cv.floor;
        if (f == null) {
            HeightEstimator e = estimator;
            int bottom = e == null ? -54 : e.minY() + 10;
            f = Math.max(bottom, Math.min(estimate(cv.cx, cv.cz), lakeBed(cv.cx, cv.cz)) - cv.depth);   // under a lake: below its bed (C-02)
            if (e != null) cv.floor = f;   // before the terrain is known the estimate is a placeholder: don't keep it
        }
        return f;
    }

    /**
     * How much of the town's flat level applies here (0..1). A laid-out village (or a city build) flattens its own ground
     * plus a few blocks, blended into the terrain around it; before the layout is known (while the village itself is
     * being laid out) the town's tiles are flat. Villages fade out by MASK_REACH from their start chunk either way.
     */
    private static final java.util.Set<String> EARLY = ConcurrentHashMap.newKeySet();

    public double townWeight(Town t, double x, double z) {
        int[][] mk = t.mask;
        double w;
        if (mk != null) {
            double d = Double.MAX_VALUE;
            for (int[] b : mk) {
                double dx = Math.max(0, Math.max(b[0] - x, x - (b[2] + 1))), dz = Math.max(0, Math.max(b[1] - z, z - (b[3] + 1)));
                d = Math.min(d, Math.hypot(dx, dz));
                if (d == 0) break;
            }
            w = 1 - smoothstep(MASK_MARGIN, MASK_MARGIN + t.maskBlend, d);
        } else if (t.fixedMask || CobbleRegionsState.FORCING.get()) {
            w = 1 - smoothstep(0, TOWN_BLEND, townDistance(t, x, z));
        } else {
            // The village isn't laid out yet and this isn't its layout: shape nothing here. Flattening the town's whole tiles
            // for whatever is shaped this early (and the mask afterwards) left tile-sized flat boxes, flooded below the
            // water table, with straight walls along the chunk borders (north-west of Pallet).
            w = 1 - smoothstep(0, TOWN_BLEND, townDistance(t, x, z));
            // only worth a warning where the village's flattening will reach (past MASK_REACH from its start chunk it never does)
            double sx0 = (Math.floor(t.cx / 16) * 16 + 8), sz0 = (Math.floor(t.cz / 16) * 16 + 8);
            if (Math.max(Math.abs(x - sx0), Math.abs(z - sz0)) >= MASK_REACH) return 0;
            if (w > 0 && EARLY.add(t.name))
                CobbleRegions.LOG.warn("[Cobble Regions] {}: ground at {} {} shaped before the village was laid out (thread {}); left natural",
                        t.name, (int) x, (int) z, Thread.currentThread().getName());
            return 0;
        }
        if (w <= 0 || t.fixedMask) return w;
        double sx = (Math.floor(t.cx / 16) * 16 + 8), sz = (Math.floor(t.cz / 16) * 16 + 8);
        // chunk-grid (Chebyshev) distance: everything within 8 chunks of the start chunk is shaped after its layout exists
        return w * (1 - smoothstep(MASK_REACH_FADE, MASK_REACH, Math.max(Math.abs(x - sx), Math.abs(z - sz))));
    }

    /**
     * The town's built ground is known: flatten only that from now on. The blend widens with the relief around it (how far
     * the natural ground there is from the town level), so a town against a hill gets a long slope, not a wall.
     */
    static final double CITY_WATER_GAP = 24, CITY_WATER_CLAMP = 72;
    /**
     * In a blend ring (town, city, landmark pad, roadside pad) the shaped height takes full control of the ground once its
     * weight reaches 1 / RING_CONTROL. It was 3: the outer third of the ring mixed densities with the natural hill, and on high
     * ground that mix held the hill up to a third of the way in and then let it go at once, a sheer wall at the city edge.
     */
    static final double RING_CONTROL = 8;

    /** Blocks inside the landmass's coastline beyond which natural ground under sea level is an inland basin, not the sea
     *  (the same margin the road profile uses for open sea). */
    static final double INLAND_FROM_COAST = 8;

    /**
     * A town's levelling never builds land out into the sea. Where the natural ground is under water, the blend ring (and,
     * for a city build, the flat margin round its box) only shapes the seabed: a village's ring rises to a shelf two blocks
     * under the water, so its shore steps down at the edge of its built ground; a city's dredges the water beside its box
     * to at least 4 deep, so its quays drop straight into the sea and a harbour basin in the build opens onto it. The
     * ring used to raise the sea to the town level: a solid grass rim round Goldenrod that closed its basin into a pond.
     */
    private double seaSide(Town t, double x, double z, double w, double h) {
        if (h < seaLevel() - 2) return h;
        if (t.city == null && w >= 0.999) return h;      // a village's built ground and its margin stay land
        int[] bb = t.buildBox;
        if (bb != null ? x >= bb[0] && x <= bb[2] + 1 && z >= bb[1] && z <= bb[3] + 1
                : t.city != null && t.mask != null && maskDistance(t, x, z) <= 0) return h;   // the build's own box
        double nat = naturalNear(x, z);
        // Only the open sea is sea. Low natural ground inside the island (an inland basin under sea level) is land the town
        // levels like any other: Saffron's lane and its Route 5 exit lay in such a basin, were dredged to sea level - 6
        // and the aquifer flooded them, so the lane had a 60-block gap of water and the road ran as planks on it (W-01/W-02).
        if (lm.sdfBlocks(lm.gu(x), lm.gv(z)) >= INLAND_FROM_COAST) return h;
        if (t.city != null) {
            if (nat >= seaLevel()) return h;              // land: the ring as before
            // the seabed runs level with a harbour basin's floor (sea level - 6, Cities.placeCity) at the build's edge and
            // blends back to the natural seabed across the ring: one continuous floor through a basin's mouth
            double bed = seaLevel() - 6;
            return Math.min(h, nat + (bed - nat) * Math.min(1, w));
        }
        if (nat >= seaLevel() - 2) return h;
        return Math.min(h, nat + (seaLevel() - 2 - nat) * w);
    }

    /** Blocks from (x, z) to a town's mask boxes (its built ground), 0 inside. */
    private static double maskDistance(Town t, double x, double z) {
        double d = Double.MAX_VALUE;
        for (int[] b : t.mask) {
            double dx = Math.max(0, Math.max(b[0] - x, x - (b[2] + 1))), dz = Math.max(0, Math.max(b[1] - z, z - (b[3] + 1)));
            d = Math.min(d, Math.hypot(dx, dz));
        }
        return d;
    }

    public void setTownMask(Town t, List<int[]> boxes, boolean fixed) {
        if (boxes.isEmpty()) return;
        int[][] mk = boxes.toArray(new int[0][]);
        double relief = 0;
        int level = estimator == null ? 0 : townHeight(t);
        if (estimator == null) relief = MASK_BLEND_MAX; // planned before the terrain is known (a city build): the widest blend
        else for (int[] b : mk) for (double[] q : new double[][]{{b[0] - 12, b[1] - 12}, {b[2] + 12, b[1] - 12}, {b[0] - 12, b[3] + 12}, {b[2] + 12, b[3] + 12},
                {(b[0] + b[2]) / 2.0, b[1] - 16}, {(b[0] + b[2]) / 2.0, b[3] + 16}, {b[0] - 16, (b[1] + b[3]) / 2.0}, {b[2] + 16, (b[1] + b[3]) / 2.0}})
            relief = Math.max(relief, Math.abs(estimate(q[0], q[1]) - level));
        t.maskBlend = Math.max(MASK_BLEND_MIN, Math.min(MASK_BLEND_MAX, MASK_BLEND_MIN + 1.5 * relief));
        t.fixedMask = fixed;
        t.mask = mk;
    }

    /** Natural ground height near (x, z): the estimate on an 8-block grid, interpolated (cheap enough for every column). */
    double naturalNear(double x, double z) {
        int gx = (int) Math.floor(x / 8) * 8, gz = (int) Math.floor(z / 8) * 8;
        double fx = (x - gx) / 8, fz = (z - gz) / 8;
        double a = estimate(gx, gz), b = estimate(gx + 8, gz), c = estimate(gx, gz + 8), d = estimate(gx + 8, gz + 8);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    /** Blocks from (x, z) to the town's tiles (0 inside them). */
    public double distanceToTown(Town t, double x, double z) { return townDistance(t, x, z); }

    /** How far a box (block coords) reaches beyond the town's tiles: the largest distance of its corners and edge midpoints. */
    public double boxOutsideTown(Town t, int minX, int minZ, int maxX, int maxZ) {
        double mx = (minX + maxX) / 2.0, mz = (minZ + maxZ) / 2.0, worst = 0;
        double[][] pts = {{minX, minZ}, {maxX, minZ}, {minX, maxZ}, {maxX, maxZ}, {mx, minZ}, {mx, maxZ}, {minX, mz}, {maxX, mz}};
        for (double[] p : pts) worst = Math.max(worst, townDistance(t, p[0], p[1]));
        return worst;
    }

    private double townDistance(Town t, double x, double z) {
        double best = Double.MAX_VALUE;
        for (int[] c : t.cells) {
            double x0 = lm.originX + (double) c[1] * lm.cell, z0 = lm.originZ + (double) c[0] * lm.cell;
            double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + lm.cell));
            double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + lm.cell));
            best = Math.min(best, Math.hypot(dx, dz));
            if (best == 0) break;
        }
        return best;
    }

    /** {distance, fraction along segment} */
    static double[] project(double ax, double az, double bx, double bz, double x, double z) {
        double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / len2));
        double px = ax + dx * t, pz = az + dz * t;
        return new double[]{Math.hypot(x - px, z - pz), t};
    }

    // ------------------------------------------------------------------------------------ heights

    /** Natural surface height estimate (before CobbleRegions's shaping), cached. */
    public int surfaceEstimate(double x, double z) { return estimate(x, z); }

    private int estimate(double x, double z) {
        HeightEstimator e = estimator;
        if (e == null) return 64;
        long key = ((long) (int) Math.floor(x) << 32) ^ ((int) Math.floor(z) & 0xFFFFFFFFL);
        Integer h = heightCache.get(key);
        if (h == null) {
            h = e.surface((int) Math.floor(x), (int) Math.floor(z));
            heightCache.put(key, h);
        }
        return h;
    }

    private int seaLevel() { HeightEstimator e = estimator; return e == null ? 63 : e.seaLevel(); }

    /** A town sits at the median natural height of its centre and footprint, never below sea level. */
    public int townHeight(Town t) {
        Integer h = t.height;
        if (h != null) return h;
        List<Integer> hs = new ArrayList<>();
        hs.add(estimate(t.cx, t.cz));
        for (int[] c : t.cells) hs.add(estimate(cx(c[1]), cz(c[0])));
        hs.sort(Integer::compare);
        int v = Math.max(seaLevel() + 2, hs.get(hs.size() / 2));
        if (estimator != null) t.height = v;   // before the terrain is known the estimate is a placeholder: don't keep it
        return v;
    }

    /** A route end joined onto another route: its height is that route's grade at arc length s. */
    record Junction(Road road, double s) {}

    private static final ThreadLocal<java.util.Set<Road>> PROFILING = ThreadLocal.withInitial(java.util.HashSet::new);

    /** A route as parsed (tile-centre nodes, before curving), so it can be rebuilt once the routes it joins exist. */
    final class RouteSpec {
        final String name; final double halfWidth; final String surface;
        final List<double[]> nodes; final List<Object> anchors;
        RouteSpec(String name, double halfWidth, String surface, List<double[]> nodes, List<Object> anchors) {
            this.name = name; this.halfWidth = halfWidth; this.surface = surface; this.nodes = nodes; this.anchors = anchors;
        }
        boolean bridge, connector;
        Road build() {
            // L-03: a route goes round a lake's shore, never across it (unless it is a bridge route by design). Its nodes
            // can change after the first avoidLakes (an end run on to a landmark pad across the lake, a join), and the
            // corner rounding and smoothing can pull the curve back into the water: checked on the finished curve.
            if (!bridge && !lakes.isEmpty()) avoidLakes(name, nodes, anchors, halfWidth, false);
            Road r = buildCurve();
            for (int pass = 0; pass < 12 && !bridge && !lakes.isEmpty(); pass++) {
                int at = lakeEntry(r);
                if (at < 0) break;
                r = buildCurve();
            }
            return r;
        }

        /** Shape-only pin (like a switchback turn) for a node added on a lake shore. */
        static final String LAKESHORE = "lakeshore";

        /** The finished curve's first point in a lake (road edge in the water): inserts a node pushed out to the shore
         *  between the control nodes around it and returns its index, or -1 if the curve keeps out of every lake. */
        private int lakeEntry(Road r) {
            double clear = LAKE_BANK * 0.5 + halfWidth + 2;
            int n = nodes.size();
            for (int i0 = 0; i0 < r.px.length; i0++) {
                if (lakeInside(r.px[i0], r.pz[i0]) <= -(halfWidth + 2)) continue;
                // The stretch in the water, and its deepest point: pushed out sideways from there, the road goes round.
                int i1 = i0, i = i0; double deep = -1e9;
                while (i1 + 1 < r.px.length && lakeInside(r.px[i1 + 1], r.pz[i1 + 1]) > -(halfWidth + 2)) i1++;
                for (int j = i0; j <= i1; j++) { double d = lakeInside(r.px[j], r.pz[j]); if (d > deep) { deep = d; i = j; } }
                i0 = i1;
                double c = r.pt[i];
                int k = n >= 3 ? (int) Math.floor(c / 2) : (int) Math.floor(c);   // wobble doubles the nodes (n >= 3)
                k = Math.max(0, Math.min(n - 2, k));
                // An end pinned in the lake (a structure in the water): nothing to route round there.
                if (anchors.get(k) != null && lakeInside(nodes.get(k)[0], nodes.get(k)[1]) > -clear) continue;
                if (anchors.get(k + 1) != null && lakeInside(nodes.get(k + 1)[0], nodes.get(k + 1)[1]) > -clear) continue;
                double tx = r.px[Math.min(r.px.length - 1, i + 1)] - r.px[Math.max(0, i - 1)], tz = r.pz[Math.min(r.px.length - 1, i + 1)] - r.pz[Math.max(0, i - 1)];
                double tl = Math.max(1e-6, Math.hypot(tx, tz));
                double[] best = null;
                for (double off = 8; off <= 480 && best == null; off += 8)
                    for (int sgn = -1; sgn <= 1 && best == null; sgn += 2) {
                        double x = r.px[i] - tz / tl * off * sgn, z = r.pz[i] + tx / tl * off * sgn;
                        if (lakeInside(x, z) < -clear - 4) best = new double[]{x, z};
                    }
                if (best == null) return -1;
                nodes.add(k + 1, best); anchors.add(k + 1, LAKESHORE);   // pinned: corner rounding would pull it back in
                CobbleRegions.LOG.debug("[Cobble Regions] {}: curve ran into a lake at {} {}; node added on the shore", name, (int) r.px[i], (int) r.pz[i]);
                return k + 1;
            }
            return -1;
        }

        private Road buildCurve() {
            double[] nx = new double[nodes.size()], nz = new double[nodes.size()];
            for (int i = 0; i < nodes.size(); i++) { nx[i] = nodes.get(i)[0]; nz[i] = nodes.get(i)[1]; }
            List<Object> anc = new ArrayList<>(anchors);
            double[][] curved = wobble(nx, nz, anc, name.hashCode());
            Road r = new Road(name, halfWidth, surface, curved[0], curved[1], anc.toArray(), polyline(curved[0], curved[1], 6, true));
            r.bridgeRoute = bridge;
            r.connector = connector;
            return r;
        }
    }

    static final double JOIN_REACH = 110, PIECE_REACH = 150, JOIN_LEAD = 40;

    /**
     * Routes that end on another route instead of at a town or cave: snap the free end onto that route so the two
     * meet cleanly. A route continuing another one (pieces of one route, ends within PIECE_REACH) starts exactly at
     * the other's end, heading the same way (a pinned lead node JOIN_LEAD blocks along its end tangent); a branch
     * ends on the other's centre line (no stub crossing it). Joined ends take the other route's grade.
     */
    private void joinRoutes(List<RouteSpec> specs) {
        int n = roads.size();
        // 1. Plan, from the first-pass geometry: which free end joins which route.
        int[][] target = new int[n][]; // per road: {start target, end target}, -1 = none
        double[][] merge = new double[n][2]; // arc length on the target where a shared town end merges in, or 0
        java.util.Set<Long> links = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) {
            target[i] = new int[]{-1, -1};
            Road r = roads.get(i);
            RouteSpec sp = specs.get(i);
            for (int end = 0; end < 2; end++) {
                Object anchor = sp.anchors.get(end == 0 ? 0 : sp.nodes.size() - 1);
                double[] e = r.at(end == 0 ? 0 : r.length());
                if (anchor instanceof Town t) {
                    // Two routes leaving a town from the same spot: the later one merges into the earlier one
                    // before the town, in a smooth Y, instead of both running side by side to one point.
                    for (int j = 0; j < i; j++) {
                        Road o = roads.get(j);
                        for (int oe = 0; oe < 2; oe++) {
                            if ((oe == 0 ? o.startTown() : o.endTown()) != t) continue;
                            double[] f = o.at(oe == 0 ? 0 : o.length());
                            if (Math.hypot(e[0] - f[0], e[1] - f[1]) > SHARED_END || links.contains((long) j << 32 | i)) continue;
                            if (o.length() < 30) continue;
                            links.add((long) i << 32 | j);
                            target[i][end] = j;
                            double mo = Math.min(MERGE_OUT, o.length() / 3);
                            merge[i][end] = oe == 0 ? mo : o.length() - mo;
                        }
                    }
                    continue;
                }
                if (anchor != null) continue;
                int bj = nearestRoute(e[0], e[1], i, JOIN_REACH);
                if (bj < 0 || links.contains((long) bj << 32 | i)) continue; // no cycles: the other route may not join this one
                links.add((long) i << 32 | bj);
                target[i][end] = bj;
            }
        }
        // A short route with both free ends near the same route joins it only once (at the nearer end).
        for (int i = 0; i < n; i++) if (target[i][0] >= 0 && target[i][0] == target[i][1] && merge[i][0] == 0 && merge[i][1] == 0) {
            Road r = roads.get(i), o = roads.get(target[i][0]);
            double[] e0 = r.at(0), e1 = r.at(r.length());
            if (distanceTo(o, e0[0], e0[1]) <= distanceTo(o, e1[0], e1[1])) target[i][1] = -1; else target[i][0] = -1;
        }
        // 2. Rebuild joined routes, each after the routes it joins, against their final geometry.
        int[] state = new int[n]; // 0 todo, 1 building, 2 done
        for (int i = 0; i < n; i++) rebuildJoined(i, specs, target, merge, state);
    }

    static final double SHARED_END = 40, MERGE_OUT = 70, PAD_REACH = 240;
    /** A road end this close to a Surf route's end is where that route lands (see snapToLandPads). */
    static final double SURF_END_REACH = 60;

    /**
     * A route whose free end comes within PAD_REACH of a landmark's levelled pad (e.g. Indigo Plateau's plaza) runs on
     * to the pad's edge and ends there, its grade pinned to the pad's height.
     */
    /**
     * places.json "forks": the nearest road end within FORK_REACH of the split runs on to it, then one branch road to
     * each "to" point (a building's door), so a route ends in a Y in front of the buildings, with a signpost at the split.
     */
    private void buildForks(JsonObject places) {
        final double FORK_REACH = 320;
        for (JsonElement e : arr(places, "forks")) {
            JsonObject o = e.getAsJsonObject();
            String name = str(o, "name", "fork" + forks.size());
            JsonArray at = o.getAsJsonArray("at");
            if (at == null || at.size() < 2) continue;
            double fx = lm.originX + at.get(0).getAsDouble(), fz = lm.originZ + at.get(1).getAsDouble();
            double[] from = null; double bd = FORK_REACH;
            for (Road r : roads) for (double s : new double[]{0, r.length()}) {
                double[] q = r.at(s);
                double d = Math.hypot(q[0] - fx, q[1] - fz);
                if (d < bd) { bd = d; from = new double[]{q[0], q[1]}; }
            }
            double ux, uz;
            if (from != null && bd > 1) { ux = (fx - from[0]) / bd; uz = (fz - from[1]) / bd; }
            else { from = null; ux = 0; uz = 1; }
            double hw = Math.max(2, num(o, "width", 7) / 2);
            List<String> labels = new ArrayList<>();
            List<double[]> dirs = new ArrayList<>();
            for (JsonElement be : arr(o, "branches")) {
                JsonObject b = be.getAsJsonObject();
                JsonArray to = b.getAsJsonArray("to");
                if (to == null || to.size() < 2) continue;
                double tx = lm.originX + to.get(0).getAsDouble(), tz = lm.originZ + to.get(1).getAsDouble();
                String label = str(b, "label", name);
                List<double[]> nodes = new ArrayList<>();
                List<Object> anchors = new ArrayList<>();
                if (from != null) { nodes.add(from); anchors.add(null); }
                nodes.add(new double[]{fx, fz}); anchors.add(null);
                nodes.add(new double[]{tx, tz}); anchors.add(null);
                Road road = new RouteSpec(label, hw, str(o, "surface", null), nodes, anchors).build();
                roads.add(road);
                double dl = Math.max(1e-6, Math.hypot(tx - fx, tz - fz));
                labels.add(label);
                dirs.add(new double[]{(tx - fx) / dl, (tz - fz) / dl});
            }
            if (!labels.isEmpty()) forks.add(new Fork(name, fx, fz, ux, uz, labels, dirs));
            CobbleRegions.LOG.info("[Cobble Regions] {}: fork at {}, {} with branches {}{}", name, (int) fx, (int) fz, labels,
                    from == null ? " (no road end nearby)" : String.format(" (road end %d blocks away)", (int) bd));
        }
    }

    private void snapToLandPads(List<RouteSpec> specs) {
        if (landPads.isEmpty()) return;
        for (int i = 0; i < specs.size(); i++) {
            RouteSpec sp = specs.get(i);
            boolean changed = false;
            for (int end = 0; end < 2; end++) {
                int ei = end == 0 ? 0 : sp.nodes.size() - 1;
                if (sp.anchors.get(ei) != null) continue;
                double[] e = sp.nodes.get(ei);
                // An end where a Surf route lands (S-01) keeps to that shore: it never doubles back to a pad behind it (a
                // roadside landmark passed on the way), which would fold the road's curve up and leave the landing bare.
                double[] back = null;
                for (SeaRoute sr : seaRoutes) for (int k : new int[]{0, sr.x().length - 1})
                    if (Math.hypot(sr.x()[k] - e[0], sr.z()[k] - e[1]) <= SURF_END_REACH) back = e;
                if (back != null) // the way the route arrives here: from the first node 60+ blocks back (past switchback zigzags)
                    for (int k = 1; k < sp.nodes.size() && Math.hypot(back[0] - e[0], back[1] - e[1]) < 60; k++)
                        back = sp.nodes.get(end == 0 ? k : sp.nodes.size() - 1 - k);
                LandPad best = null; double[] bc = null; double bd = PAD_REACH;
                for (LandPad lp : landPads) for (double[] c : lp.circles) {
                    double d = Math.hypot(e[0] - c[0], e[1] - c[1]) - c[2];
                    if (back != null && d > 0 && (e[0] - back[0]) * (c[0] - e[0]) + (e[1] - back[1]) * (c[1] - e[1]) < 0) continue;
                    if (d < bd) { bd = d; best = lp; bc = c; }
                }
                if (best == null) continue;
                double dx = e[0] - bc[0], dz = e[1] - bc[1], dl = Math.max(1e-6, Math.hypot(dx, dz));
                double[] at = {bc[0] + dx / dl * Math.max(4, bc[2] - 3), bc[1] + dz / dl * Math.max(4, bc[2] - 3)};
                // Drop end nodes now inside the pad (or right at its edge), then end on the pad edge.
                while (sp.nodes.size() > 2) {
                    int k = end == 0 ? 0 : sp.nodes.size() - 1;
                    double[] nd = sp.nodes.get(k);
                    if (sp.anchors.get(k) != null || Math.hypot(nd[0] - bc[0], nd[1] - bc[1]) > bc[2] + 30) break;
                    sp.nodes.remove(k); sp.anchors.remove(k);
                }
                if (end == 0) { sp.nodes.add(0, at); sp.anchors.add(0, best); }
                else { sp.nodes.add(at); sp.anchors.add(best); }
                changed = true;
                CobbleRegions.LOG.debug("[Cobble Regions] {} runs on to the {} pad", sp.name, best.group);
            }
            if (changed) {
                Road old = roads.get(i), nr = sp.build();
                roads.set(i, nr);
                for (int k = 0; k < owner.length; k++) if (owner[k] == old) owner[k] = nr;
            }
        }
    }

    private static double distanceTo(Road r, double x, double z) {
        double best = Double.MAX_VALUE;
        if (!r.near(x, z, x, z, 400)) return best;
        for (int k = 0; k < r.px.length - 1; k++) best = Math.min(best, project(r.px[k], r.pz[k], r.px[k + 1], r.pz[k + 1], x, z)[0]);
        return best;
    }

    /** Ends this route's `end` on `best` at arc length ms, coming in at a shallow angle (a Y), MERGE_OUT from best's end. */
    private void mergeInto(RouteSpec sp, int end, Road best, double ms) {
        boolean atStart = ms < best.length() / 2;
        double[] q = best.at(ms);
        double ax = atStart ? q[2] : -q[2], az = atStart ? q[3] : -q[3]; // along best, away from its near end
        List<double[]> nodes = new ArrayList<>(sp.nodes);
        List<Object> anc = new ArrayList<>(sp.anchors);
        // Drop this route's nodes that lie closer to best's end than the merge point, or alongside best.
        double[] te = best.at(atStart ? 0 : best.length());
        double reach = Math.hypot(q[0] - te[0], q[1] - te[1]) + 25, lim = sp.halfWidth + best.halfWidth + 12;
        while (nodes.size() > 2) {
            int k = end == 0 ? 0 : nodes.size() - 1;
            int nk = end == 0 ? 1 : nodes.size() - 2;
            double[] nd = nodes.get(nk);
            boolean near = Math.hypot(nd[0] - te[0], nd[1] - te[1]) <= reach || distanceTo(best, nd[0], nd[1]) <= lim;
            if (!near || (anc.get(nk) != null && !(anc.get(nk) instanceof Town))) break;
            nodes.remove(k); anc.remove(k);
        }
        double[] prev = nodes.get(end == 0 ? Math.min(1, nodes.size() - 1) : Math.max(0, nodes.size() - 2));
        double side = Math.signum((prev[0] - q[0]) * -az + (prev[1] - q[1]) * ax);
        if (side == 0) side = 1;
        double[] lead = {q[0] + ax * 35 - az * side * 14, q[1] + az * 35 + ax * side * 14};
        Junction jn = new Junction(best, ms);
        int ei = end == 0 ? 0 : nodes.size() - 1;
        nodes.set(ei, new double[]{q[0], q[1]}); anc.set(ei, jn);
        nodes.add(end == 0 ? 1 : nodes.size() - 1, lead); anc.add(end == 0 ? 1 : anc.size() - 1, jn);
        sp.nodes.clear(); sp.nodes.addAll(nodes);
        sp.anchors.clear(); sp.anchors.addAll(anc);
        CobbleRegions.LOG.debug("[Cobble Regions] {} branches off {} in a Y", sp.name, best.name);
    }

    /** How far inside a lake's water a point lies (blocks, + inside), over all lakes; very negative if none is near. */
    /** Blocks a landmark keeps between its footprint and a lake's shore when it is moved out of the lake. */
    static final double LANDMARK_SHORE_GAP = 8;

    /**
     * Where a land landmark at (x, z) stands if its spot (with `reach` blocks round it) falls in a lake: the nearest
     * point, searched in rings, with its footprint plus LANDMARK_SHORE_GAP clear of every lake's water; null when it
     * already is (or is no land landmark). The atlas scales lakes up to the games' proportions, so a lakeside landmark
     * (Hotel Grand Lake's garden by Lake Valor) can land in the water: as a pad it stood as a square island and Route
     * 213 bridged out to it. Lake guardians, sea, seabed and buried structures stay put, and so does anything in a
     * crater lake (which holds its structure by design).
     */
    private double[] landmarkShore(String name, List<String> structures, String anchor, double x, double z, double reach) {
        if (lakes.isEmpty() || anchor != null && List.of("sea", "seabed", "underwater", "buried").contains(anchor)) return null;
        for (String id : structures) if (id.toLowerCase(java.util.Locale.ROOT).startsWith("legendarymonuments:lake_")) return null;
        double need = reach + LANDMARK_SHORE_GAP;
        if (landLakeInside(x, z) < -need) return null;
        for (Lake lk : lakes) if (lk.name.contains("crater") && (lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z)) > -need) return null;
        for (double rr = 8; rr <= 480; rr += 8)
            for (int a = 0; a < 48; a++) {
                double ang = a * Math.PI / 24, qx = x + Math.cos(ang) * rr, qz = z + Math.sin(ang) * rr;
                if (landLakeInside(qx, qz) < -need && clearOfLandmarks(qx, qz, reach)) {
                    CobbleRegions.LOG.info("[Cobble Regions] {}: landmark {} stood in a lake; moved {} blocks to its shore ({}, {})",
                            lm.name, name, (int) rr, (int) qx, (int) qz);
                    return new double[]{qx, qz};
                }
            }
        CobbleRegions.LOG.warn("[Cobble Regions] {}: landmark {} stands in a lake and no shore was found within 480 blocks", lm.name, name);
        return null;
    }

    /** Whether a footprint of `reach` blocks at (x, z) keeps LANDMARK_SHORE_GAP from every landmark placed so far. */
    private boolean clearOfLandmarks(double x, double z, double reach) {
        for (Landmark o : landmarks) {
            double or = 16;
            if (o.pad() != null) for (double[] c : o.pad().circles) or = Math.max(or, Math.hypot(c[0] - o.x(), c[1] - o.z()) + c[2]);
            if (Math.hypot(x - o.x(), z - o.z()) < reach + or + LANDMARK_SHORE_GAP) return false;
        }
        return true;
    }

    /** {@link #lakeInside} over every lake except crater lakes. */
    private double landLakeInside(double x, double z) {
        double best = -1e9;
        for (Lake lk : lakes) {
            if (lk.name.contains("crater")) continue;
            if (lk.radius > 0 && Math.hypot(x - lk.cx, z - lk.cz) > lk.radius * 1.4 + 200) continue;
            best = Math.max(best, lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z));
        }
        return best;
    }

    public double lakeInside(double x, double z) {
        double best = -1e9;
        for (Lake lk : lakes) {
            if (lk.radius > 0 && Math.hypot(x - lk.cx, z - lk.cz) > lk.radius * 1.4 + 200) continue;
            best = Math.max(best, lk.radius > 0 ? roundInside(lk, x, z) : signedInside(lk.member, x, z));
        }
        return best;
    }

    /**
     * A route keeps out of lakes: a free end inside a lake is trimmed back to the shore (the route ends at the
     * lakeside), and free nodes in or right at a lake are pushed out to just past its bank, so the road skirts it.
     */
    private void avoidLakes(String name, List<double[]> nodes, List<Object> anchors, double hw) { avoidLakes(name, nodes, anchors, hw, true); }

    /** As above; with trimEnds false a free end is kept where it is (it may be joined to another route by now). */
    private void avoidLakes(String name, List<double[]> nodes, List<Object> anchors, double hw, boolean trimEnds) {
        if (lakes.isEmpty()) return;
        double clear = LAKE_BANK * 0.5 + hw + 2;
        for (int end = 0; end < 2 && trimEnds; end++) {
            while (nodes.size() > 2) {
                int k = end == 0 ? 0 : nodes.size() - 1;
                if (anchors.get(k) != null) break;
                double[] nd = nodes.get(k);
                if (lakeInside(nd[0], nd[1]) < -clear) break;
                nodes.remove(k); anchors.remove(k);
                CobbleRegions.LOG.debug("[Cobble Regions] {}: trimmed a route end inside a lake", name);
            }
        }
        for (int k = 0; k < nodes.size(); k++) {
            if (anchors.get(k) != null || !trimEnds && (k == 0 || k == nodes.size() - 1)) continue;
            double[] nd = nodes.get(k);
            if (lakeInside(nd[0], nd[1]) < -clear) continue;
            double[] best = null;
            for (double rr = 8; rr <= 240 && best == null; rr += 8)
                for (int a = 0; a < 24 && best == null; a++) {
                    double ang = a * Math.PI / 12, x = nd[0] + Math.cos(ang) * rr, z = nd[1] + Math.sin(ang) * rr;
                    if (lakeInside(x, z) < -clear) best = new double[]{x, z};
                }
            if (best != null) nodes.set(k, best);
        }
        // The curve between two nodes on either side of a lake can still cut across it: add pushed-out nodes there.
        for (int pass = 0; pass < 3; pass++) {
            boolean added = false;
            for (int k = 0; k < nodes.size() - 1; k++) {
                double[] a = nodes.get(k), b = nodes.get(k + 1);
                double mx = (a[0] + b[0]) / 2, mz = (a[1] + b[1]) / 2;
                if (lakeInside(mx, mz) < -clear) continue;
                double dx = b[0] - a[0], dz = b[1] - a[1], dl = Math.max(1e-6, Math.hypot(dx, dz));
                double[] best = null;
                for (double off = 16; off <= 320 && best == null; off += 16)
                    for (int sgn = -1; sgn <= 1 && best == null; sgn += 2) {
                        double x = mx - dz / dl * off * sgn, z = mz + dx / dl * off * sgn;
                        if (lakeInside(x, z) < -clear) best = new double[]{x, z};
                    }
                if (best == null) continue;
                nodes.add(k + 1, best); anchors.add(k + 1, null);
                added = true; k++;
            }
            if (!added) break;
        }
    }

    private int nearestRoute(double x, double z, int except, double reach) {
        int bj = -1; double bd = reach;
        for (int j = 0; j < roads.size(); j++) {
            Road o = roads.get(j);
            if (j == except || !o.near(x, z, x, z, reach)) continue;
            for (int k = 0; k < o.px.length - 1; k++) {
                double[] q = project(o.px[k], o.pz[k], o.px[k + 1], o.pz[k + 1], x, z);
                if (q[0] < bd) { bd = q[0]; bj = j; }
            }
        }
        return bj;
    }

    private void rebuildJoined(int i, List<RouteSpec> specs, int[][] target, double[][] merge, int[] state) {
        if (state[i] != 0) return;
        state[i] = 1;
        for (int t : target[i]) if (t >= 0) rebuildJoined(t, specs, target, merge, state);
        Road r = roads.get(i);
        RouteSpec sp = specs.get(i);
        boolean changed = false;
        for (int end = 0; end < 2; end++) {
            int bj = target[i][end];
            if (bj < 0 || state[bj] == 1) continue;
            Road best = roads.get(bj);
            double[] e = r.at(end == 0 ? 0 : r.length());
            if (merge[i][end] > 0) { mergeInto(sp, end, best, merge[i][end]); changed = true; continue; }
            // A route running along the other one near its end: drop those nodes, so the two never double up.
            {
                List<double[]> nodes = sp.nodes;
                double lim = sp.halfWidth + best.halfWidth + 12;
                while (nodes.size() > 2) {
                    int k = end == 0 ? 1 : nodes.size() - 2;
                    if (sp.anchors.get(k) != null) break;
                    double[] nd = nodes.get(k);
                    if (distanceTo(best, nd[0], nd[1]) > lim) break;
                    nodes.remove(end == 0 ? 0 : nodes.size() - 1); sp.anchors.remove(end == 0 ? 0 : sp.anchors.size() - 1);
                }
                double[] en = nodes.get(end == 0 ? 0 : nodes.size() - 1);
                e = new double[]{en[0], en[1]};
            }
            double bd = Double.MAX_VALUE, bs = 0;
            for (int k = 0; k < best.px.length - 1; k++) {
                double[] q = project(best.px[k], best.pz[k], best.px[k + 1], best.pz[k + 1], e[0], e[1]);
                if (q[0] < bd) { bd = q[0]; bs = best.ps[k] + (best.ps[k + 1] - best.ps[k]) * q[1]; }
            }
            List<double[]> nodes = new ArrayList<>(sp.nodes);
            List<Object> anc = new ArrayList<>(sp.anchors);
            double[] a0 = best.at(0), a1 = best.at(best.length());
            double d0 = Math.hypot(e[0] - a0[0], e[1] - a0[1]), d1 = Math.hypot(e[0] - a1[0], e[1] - a1[1]);
            boolean freeStart = best.nodeAnchor[0] == null || best.nodeAnchor[0] instanceof Junction;
            boolean freeEnd = best.nodeAnchor[best.nodeAnchor.length - 1] == null || best.nodeAnchor[best.nodeAnchor.length - 1] instanceof Junction;
            double atS; double[] lead = null;
            if (Math.min(d0, d1) <= PIECE_REACH && (d0 <= d1 ? freeStart : freeEnd)) {
                // Continuation: start where the other ends, leaving along its heading.
                atS = d0 <= d1 ? 0 : best.length();
                double[] q = best.at(atS);
                double sign = d0 <= d1 ? -1 : 1; // outward along the other route
                double[] nxt = nodes.get(end == 0 ? 1 : nodes.size() - 2);
                double dx = nxt[0] - q[0], dz = nxt[1] - q[1], dl = Math.max(1e-6, Math.hypot(dx, dz));
                if ((dx * q[2] + dz * q[3]) * sign / dl < 0.2 && best.length() > 30) {
                    // It would double back along the other route: branch off it in a Y instead.
                    double mo = Math.min(MERGE_OUT, best.length() / 3);
                    mergeInto(sp, end, best, d0 <= d1 ? mo : best.length() - mo);
                    changed = true;
                    continue;
                }
                // A lead node along the other's heading makes the join tangent; when this route turns away sharply
                // right at the join (over 60 degrees) it would make an S-kink instead, so it simply starts there.
                if ((dx * q[2] + dz * q[3]) * sign / dl >= 0.5) lead = new double[]{q[0] + q[2] * sign * JOIN_LEAD, q[1] + q[3] * sign * JOIN_LEAD};
            } else atS = bs;
            double[] q = best.at(atS);
            double[] at = {q[0], q[1]};
            // Drop raw nodes that now lie right by the join.
            while (nodes.size() > 2) {
                int k = end == 0 ? 1 : nodes.size() - 2;
                double[] nd = nodes.get(k);
                if (anc.get(k) != null || Math.hypot(nd[0] - at[0], nd[1] - at[1]) > JOIN_LEAD * 1.5) break;
                nodes.remove(k); anc.remove(k);
            }
            Junction jn = new Junction(best, atS);
            int ei = end == 0 ? 0 : nodes.size() - 1;
            nodes.set(ei, at); anc.set(ei, jn);
            if (lead != null) {
                int li = end == 0 ? 1 : nodes.size() - 1;
                nodes.add(li, lead); anc.add(li, jn);
            }
            sp.nodes.clear(); sp.nodes.addAll(nodes);
            sp.anchors.clear(); sp.anchors.addAll(anc);
            changed = true;
            CobbleRegions.LOG.debug("[Cobble Regions] {} joins {} ({})", sp.name, best.name, lead != null ? "continues it" : "branch");
        }
        if (changed) {
            Road nr = sp.build();
            roads.set(i, nr);
            for (int k = 0; k < owner.length; k++) if (owner[k] == r) owner[k] = nr;
        }
        state[i] = 2;
    }

    private double rawNode(Road r, int i) {
        Object a = r.nodeAnchor[i];
        if (a instanceof Junction j) {
            java.util.Set<Road> busy = PROFILING.get();
            if (!busy.contains(j.road())) {
                busy.add(r);
                try { return roadHeightAt(j.road(), Math.min(j.s(), j.road().length())); } finally { busy.remove(r); }
            }
        }
        if (a instanceof Town t) return townHeight(t);
        if (a instanceof LandPad lp) return landPadHeight(lp);
        if (a instanceof Tunnel tu) return tunnelFloor(tu, Math.hypot(r.nx[i] - tu.ax, r.nz[i] - tu.az) < 1 ? 0 : tu.length());
        return Math.max(seaLevel() + 1, estimate(r.nx[i], r.nz[i]));
    }

    private double nodeHeight(Road r, int i) {
        Double h = r.nodeHeight[i];
        if (h != null) return h;
        double v;
        if (r.nodeAnchor[i] != null && !(r.nodeAnchor[i] instanceof String)) v = rawNode(r, i);
        else {
            // Smooth the grade: average with neighbours.
            double sum = rawNode(r, i) * 2, n = 2;
            if (i > 0) { sum += rawNode(r, i - 1); n++; }
            if (i < r.nx.length - 1) { sum += rawNode(r, i + 1); n++; }
            v = Math.max(seaLevel() + 1, sum / n);
        }
        r.nodeHeight[i] = v;
        return v;
    }

    double roadHeight(Road r, double t) {
        int i = (int) Math.floor(t);
        if (i >= r.nx.length - 1) return nodeHeight(r, r.nx.length - 1);
        double f = t - i;
        return nodeHeight(r, i) * (1 - f) + nodeHeight(r, i + 1) * f;
    }

    /** Dev: each cave route's centre line every `step` blocks as "x,z,floor" (-Dcobbleregions.tunnelLog). */
    public List<String> describeTunnels(double step) {
        List<String> out = new ArrayList<>();
        for (Tunnel t : tunnels) {
            StringBuilder sb = new StringBuilder(t.name).append(" hw ").append(t.halfWidth).append(':');
            for (double s = 0; s <= t.length(); s += step) {
                int i = 0;
                while (i < t.ps.length - 2 && t.ps[i + 1] < s) i++;
                double f = t.ps[i + 1] - t.ps[i] <= 0 ? 0 : (s - t.ps[i]) / (t.ps[i + 1] - t.ps[i]);
                sb.append(String.format(" %d,%d,%d", (int) (t.px[i] + (t.px[i + 1] - t.px[i]) * f), (int) (t.pz[i] + (t.pz[i + 1] - t.pz[i]) * f), (int) Math.floor(tunnelFloor(t, s))));
            }
            out.add(sb.toString());
            // Thin cover: where the natural ground stands less than 7 blocks over the arch (a cut opens to the sky), with the
            // ground the floor was worked out from (sampled at the polyline points and interpolated) beside the exact one.
            if (t.cave) {
                StringBuilder thin = new StringBuilder();
                int runs = 0;
                for (double s = 0; s <= t.length() && runs < 12; s += step) {
                    int i = 0;
                    while (i < t.ps.length - 2 && t.ps[i + 1] < s) i++;
                    double f = t.ps[i + 1] - t.ps[i] <= 0 ? 0 : (s - t.ps[i]) / (t.ps[i + 1] - t.ps[i]);
                    double x = t.px[i] + (t.px[i + 1] - t.px[i]) * f, z = t.pz[i] + (t.pz[i + 1] - t.pz[i]) * f;
                    double fl = Math.floor(tunnelFloor(t, s)), g = estimate(x, z);
                    if (g - (fl + TUNNEL_ARCH) >= 7 || Math.min(s, t.length() - s) < 40) continue;
                    thin.append(String.format(" [s %.0f at %d,%d: floor %.0f, ground %.0f, sampled %.0f]", s, (int) x, (int) z, fl, g, tunnelGround(t, s)));
                    runs++;
                }
                if (thin.length() > 0) out.add(t.name + " thin cover (polyline " + t.px.length + " points):" + thin);
            }
            // Roads that meet this route: where each is pinned, and the height its grade actually has there.
            for (Road r : roads) for (int i = 0; i < r.nx.length; i++) {
                if (r.nodeAnchor[i] != t) continue;
                double s = i == 0 ? 0 : i == r.nx.length - 1 ? r.length() : nodeArc(r, i);
                out.add(String.format("%s mouth road %s node %d/%d at %d,%d: pinned %.1f, grade %.1f", t.name, r.name, i, r.nx.length - 1,
                        (int) r.nx[i], (int) r.nz[i], rawNode(r, i), roadHeightAt(r, s)));
                double[] q0 = r.at(s);
                double bestS = 0, bestD = Double.MAX_VALUE;
                for (double u = 0; u <= r.length(); u += 1) { double[] q = r.at(u); double dd = Math.hypot(q[0] - r.nx[i], q[1] - r.nz[i]); if (dd < bestD) { bestD = dd; bestS = u; } }
                out.add(String.format("   s %.0f lands at %d,%d; nearest point to the node s %.0f (%.1f away), grade there %.1f, span %s",
                        s, (int) q0[0], (int) q0[1], bestS, bestD, roadHeightAt(r, bestS), java.util.Arrays.toString(r.spanAt(bestS))));
                StringBuilder g = new StringBuilder("   grade around it (s-48..s+48 step 8):");
                for (double d = -48; d <= 48; d += 8) if (s + d >= 0 && s + d <= r.length()) g.append(String.format(" %.0f", roadHeightAt(r, s + d)));
                out.add(g.toString());
            }
        }
        for (Tunnel t : tunnels) if (t.cave) for (int end = 0; end < 2; end++) {
            if ((end == 0 ? t.endA : t.endB) != null) continue;
            boolean met = false;
            for (Road r : roads) for (Object a : r.nodeAnchor) met |= a == t;
            if (!met) out.add(String.format("%s mouth %s: no road anchored to this route", t.name, end == 0 ? "A" : "B"));
        }
        return out;
    }

    /**
     * Tunnel floor: at each entrance the ground there (a landmark's levelled pad if the entrance is on one, so a cave route
     * up a mountain opens onto the site on its summit; otherwise the natural ground), sloping evenly between them. A cave
     * route's floor is read off its grade-limited profile (floorProfile) once the terrain is known.
     */
    double tunnelFloor(Tunnel t, double s) {
        if (!t.cave || estimator == null) return rawTunnelFloor(t, s);
        double[] p = t.profile;
        if (p == null) { p = floorProfile(t); t.profile = p; }
        int n = p.length - 1;
        double u = Math.max(0, Math.min(n, s / t.length() * n));
        int i = Math.min((int) u, n - 1);
        return p[i] + (p[i + 1] - p[i]) * (u - i);
    }

    /**
     * A cave route's floor every ~FLOOR_STEP blocks, walkable end to end: the raw floor (rawTunnelFloor) with every
     * stretch steeper than RAMP_GRADE shaved down (only ever lowered, so the cover over the passage stays), then held
     * within RAMP_GRADE of each end's floor, so it climbs out of a mouth and into a cavern at that grade too.
     */
    private double[] floorProfile(Tunnel t) {
        double L = t.length();
        int n = Math.max(1, (int) Math.ceil(L / FLOOR_STEP));
        double h = L / n, g = RAMP_GRADE * h;
        double[] f = new double[n + 1];
        for (int i = 0; i <= n; i++) f[i] = rawTunnelFloor(t, i * h);
        for (int i = 1; i <= n; i++) f[i] = Math.min(f[i], f[i - 1] + g);       // lower envelope: no stretch climbs faster than
        for (int i = n - 1; i >= 0; i--) f[i] = Math.min(f[i], f[i + 1] + g);   // RAMP_GRADE either way
        double a = t.floorA, b = t.floorB;
        for (int i = 0; i <= n; i++) {
            double s = i * h;
            f[i] = Math.max(f[i], Math.max(a - RAMP_GRADE * s, b - RAMP_GRADE * (L - s)));
            f[i] = Math.min(f[i], Math.min(a + RAMP_GRADE * s, b + RAMP_GRADE * (L - s)));
        }
        return f;
    }

    /** Floor sample spacing along a cave route (blocks). */
    static final double FLOOR_STEP = 4;

    /** The floor before the grade limit: the line between the ends, waved, kept TUNNEL_COVER under the ground. */
    private double rawTunnelFloor(Tunnel t, double s) {
        Double a = t.floorA, b = t.floorB;
        // Kept only once the terrain is known: an earlier call (a road's node height while the map loads) got the
        // placeholder estimate, 64, and every mouth asked that early stayed at Y 64 whatever the ground (Diglett's west
        // mouth on a hillside at 97 was buried under it).
        if (a == null) { a = t.endA != null ? cavernFloor(t.endA) : mouthFloor(t, true); if (estimator != null) t.floorA = a; }
        if (b == null) { b = t.endB != null ? cavernFloor(t.endB) : mouthFloor(t, false); if (estimator != null) t.floorB = b; }
        double f = t.length() <= 0 ? 0 : Math.max(0, Math.min(1, s / t.length()));
        double base = a + (b - a) * f;
        // A cave route doesn't run dead level: gentle rises and dips (about +-7 blocks over a few hundred
        // blocks), fading out towards entrances and caverns. Under mountains it keeps this line instead of
        // following the surface.
        double ph = (t.name.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2;
        double wave = 5 * Math.sin(s / 190 * Math.PI * 2 + ph) + 2.5 * Math.sin(s / 77 * Math.PI * 2 + ph * 1.7);
        base += wave * smoothstep(0, 60, Math.min(s, t.length() - s));
        // Under flat land the straight line between entrances would be an open trench: keep at least
        // TUNNEL_COVER blocks of ground over the arch, ramping down from each surface entrance.
        double ground = tunnelGround(t, s);
        double ramp = t.cave
                ? Math.min(t.endA != null ? 1 : rampShape(s, rampLength(t, true)), t.endB != null ? 1 : rampShape(t.length() - s, rampLength(t, false)))
                : smoothstep(0, 40, Math.min(t.endA != null ? 1e9 : s, t.endB != null ? 1e9 : t.length() - s));
        return base * (1 - ramp) + Math.min(base, ground - TUNNEL_COVER) * ramp;
    }

    /** Floor height of a cave route's surface mouth at (x, z): a landmark pad's height there, else the natural ground. */
    /**
     * A surface mouth's floor: mouthFloor(x, z), but never further above or below a town its road runs straight into than
     * that road can climb (TOWN_GRADE near the town, MAX_GRADE beyond). A mouth on the hillside right beside a town
     * (Ice Path's east mouth, 40 blocks from Blackthorn and 22 above it) is cut into the slope instead, so the road
     * meets it at a walkable grade rather than climbing what it can and then stepping up to it.
     */
    private double mouthFloor(Tunnel t, boolean atA) {
        double x = atA ? t.ax : t.bx, z = atA ? t.az : t.bz;
        double f = mouthFloor(x, z);
        for (Road r : roads) for (int i = 0; i < r.nx.length; i++) {
            if (r.nodeAnchor[i] != t || Math.hypot(r.nx[i] - x, r.nz[i] - z) >= 1) continue;
            double si = i == 0 ? 0 : i == r.nx.length - 1 ? r.length() : nodeArc(r, i);
            for (int e : new int[]{0, r.nx.length - 1}) {
                if (e == i || !(r.nodeAnchor[e] instanceof Town tn)) continue;
                double L = Math.abs(si - (e == 0 ? 0 : r.length()));
                double reach = 0.9 * (TOWN_GRADE * Math.min(L, TOWN_EASE) + MAX_GRADE * Math.max(0, L - TOWN_EASE));
                double th = townHeight(tn);
                f = Math.max(th - reach, Math.min(th + reach, f));
            }
        }
        // Never below a river or lake beside it: Wayward Cave's mouth sat on a river bank 3-4 blocks under the water, so
        // its level approach stood in the river with a wall of water hanging beside it.
        double wet = Double.NEGATIVE_INFINITY;
        for (int a = 0; a < 16; a++) for (double rr = 0; rr <= MOUTH_WATER_CLEAR; rr += 8) {
            double w = waterTop(x + rr * Math.cos(a * Math.PI / 8), z + rr * Math.sin(a * Math.PI / 8));
            if (!Double.isNaN(w)) wet = Math.max(wet, w);
        }
        f = Math.max(f, wet);   // waterTop already stands 2-3 above the water
        return f;
    }
    /** How far round a surface mouth river and lake water lifts its floor (its level approach, APRON_SIDE, plus 8). */
    static final double MOUTH_WATER_CLEAR = 24;

    private double mouthFloor(double x, double z) {
        for (LandPad lp : landPads) for (double[] c : lp.circles)
            if (Math.hypot(x - c[0], z - c[1]) <= c[2]) return landPadHeight(lp);
        return Math.max(seaLevel() + 1, estimate(x, z));
    }

    /**
     * How far a cave route's floor ramps from a surface mouth down to its covered depth: TUNNEL_RAMP, or longer where the
     * floor has far to fall (a mouth on a summit pad above lower ground), so the grade stays near RAMP_GRADE; at most
     * MAX_RAMP and MAX_RAMP_SHARE of the route. Under the stretched ramp the mouth mound keeps the passage covered.
     */
    // ------------------------------------------------------------------------- natural chambers (C-04)

    /** Vanilla's cheese-cave noise for this world (set with the world's RandomState), or null before it exists. */
    public static volatile NormalNoise cheese;
    /** How far chambers may open beside a natural cave route's centre line, beyond its half width. */
    static final double HALL_REACH = 64;

    /** Natural caves (tile caverns, and a side cavern off each long cave route): on unless -Dcobbleregions.naturalCaves
     *  is "off"; a comma-separated list of names limits them to caves whose name contains one of them. */
    static boolean naturalCave(String name) {
        String v = System.getProperty("cobbleregions.naturalCaves", "all").strip();
        if (v.equals("all")) return true;
        for (String n : v.split(",")) if (!n.isBlank() && !n.strip().equals("off") && name.contains(n.strip())) return true;
        return false;
    }

    /** Chambers round a cave route's own middle stretch (the first design; replaced by side caverns): only for routes
     *  named in -Dcobbleregions.routeChambers (comma-separated). */
    static boolean routeChambers(String name) {
        for (String n : System.getProperty("cobbleregions.routeChambers", "").split(",")) if (!n.isBlank() && name.contains(n.strip())) return true;
        return false;
    }

    static double cheese(double x, double y, double z) {
        NormalNoise n = cheese;
        return n == null ? 0 : n.getValue(x, y, z);
    }

    /** The cheese noise on a layer, sampled every `grid` blocks and blended between: a floor made from it rolls without
     *  the block-to-block steps the noise's fine octaves give (2-block steps cut most of a cavern off from its passage). */
    static double smoothCheese(double x, double z, double scale, double layer, double grid) {
        double gx = Math.floor(x / grid) * grid, gz = Math.floor(z / grid) * grid, fx = (x - gx) / grid, fz = (z - gz) / grid;
        double a = cheese(gx * scale, layer, gz * scale), b = cheese((gx + grid) * scale, layer, gz * scale);
        double c = cheese(gx * scale, layer, (gz + grid) * scale), d = cheese((gx + grid) * scale, layer, (gz + grid) * scale);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    /**
     * A natural cave route's chambers at a column `d` blocks from its centre line at arc length s: {floor, roof, open}
     * or null where none opens. Along the middle stretch (clear of each surface mouth's ramp) the cave swells into
     * chambers and narrows between them (noise along s), with ragged walls; the floor beside the route rises and falls
     * a few blocks (the route's own floor is kept), and the roof domes over the middle, always CAVERN_COVER under the
     * ground. `open` (1 on the centre line, 0 at the wall) lets the carve leave more rock towards the walls and roof.
     */
    double[] hall(Tunnel t, double s, double d, double x, double z, double shapedTop) {
        if (estimator == null || cheese == null) return null;
        double L = t.length();
        double s0 = t.endA == null ? rampLength(t, true) + 24 : 0, s1 = t.endB == null ? L - rampLength(t, false) - 24 : L;
        if (s1 - s0 < 60) return null;
        double fade = smoothstep(s0, s0 + 40, s) * (1 - smoothstep(s1 - 40, s1, s));
        if (fade <= 0) return null;
        double seed = t.name.hashCode() % 1000;
        double swell = Math.max(0, Math.min(1, 0.5 + 0.9 * cheese(s * 2, 9000, seed * 7)));
        double reach = t.halfWidth + fade * (8 + 40 * swell + 10 * cheese(x * 2, 11000, z * 2));
        if (d >= reach) return null;
        double tf = Math.floor(tunnelFloor(t, s));
        double side = smoothstep(t.halfWidth, t.halfWidth + 12, d);
        double floor = Math.round(tf + fade * side * 6 * smoothCheese(x, z, 0.5, 7000, 8));
        double cw = chasm(t, s, fade);   // a chasm across the chamber: the route crosses it on a deck (see ShapeFunctions.Carve)
        if (cw > 0) floor = Math.min(floor, Math.round(tf - CHASM_DEPTH * cw));
        double r = d / reach;
        double roof = tf + 12 + fade * (reach - t.halfWidth) * 0.7 * Math.sqrt(Math.max(0, 1 - r * r)) + 5 * cheese(x, 13000, z);
        roof = Math.min(roof, coverGround(x, z) - CAVERN_COVER);
        if (!Double.isNaN(shapedTop)) roof = Math.min(roof, shapedTop - CAVERN_COVER);
        if (roof < floor + 5) return null;
        return new double[]{floor, roof, 1 - r, cw > 0.3 ? tf - floor : 0};   // a chasm stays open up to the route's level
    }

    /**
     * A natural cavern's chambers at a column `e` blocks inside its tiles: {floor, roof, open} or null. The walls wander
     * inward from the tile edges (so no square outline shows) and rock masses split it into chambers, the floor rolls
     * ~10 blocks either way round the cavern's level (level where a passage comes in and under its structure), and
     * the roof rises from ~16 at the walls to ~35-80 over the middle, always CAVERN_COVER under the ground.
     */
    double[] cavernHall(Cavern cv, double e, double x, double z, double shapedTop) {
        if (estimator == null || cheese == null) return null;
        double cf = Math.floor(cavernFloor(cv));
        double keep = 1;   // distance-based: level ground where a passage ends and under the structure
        for (Tunnel t : tunnels) {
            if (t.endA == cv) keep = Math.min(keep, smoothstep(16, 48, Math.hypot(x - t.px[0], z - t.pz[0])));
            if (t.endB == cv) { int n = t.px.length - 1; keep = Math.min(keep, smoothstep(16, 48, Math.hypot(x - t.px[n], z - t.pz[n]))); }
        }
        if (!cv.structure.isEmpty()) keep = Math.min(keep, smoothstep(24, 56, Math.hypot(x - cv.cx, z - cv.cz)));
        // walls wander far in from the tile edges, and big rock masses stand inside, splitting it into chambers (none
        // where a passage comes in or round the structure)
        double ew = e - 26 + 34 * cheese(x * 0.9, 21000, z * 0.9);   // a bit smaller than before (maintainer, 2026-12-04)
        ew = Math.min(ew, (0.42 - cheese(x * 0.6, 27000, z * 0.6)) * 120 + (1 - keep) * 200);
        if (ew <= 0) return null;
        double floor = Math.round(cf + keep * 30 * smoothCheese(x, z, 0.6, 23000, 16));
        double open = smoothstep(0, 32, ew);
        double head = Math.max(16, cv.height) + open * (14 + 30 * Math.max(0, Math.min(1, 0.5 + cheese(x * 0.6, 25000, z * 0.6))));
        double roof = Math.min(floor + head, coverGround(x, z) - CAVERN_COVER);
        if (!Double.isNaN(shapedTop)) roof = Math.min(roof, shapedTop - CAVERN_COVER);
        if (roof < floor + 5) return null;
        return new double[]{floor, roof, open, keep < 0.5 ? LEVEL_CLEAR : 0};
    }

    // ------------------------------------------------------------------------- side caverns (C-04)

    /**
     * A natural cavern off a long cave route: a smaller arched passage branches off the route's middle and winds down
     * to it. Chambers split by rock masses (like a natural tile cavern), level round its middle and round each of its
     * ruins, which stand on its floor (SIDE_RUINS of them: far more than a vanilla cave ever gets).
     */
    public static final class SideCavern {
        public final String label, style;
        public final double cx, cz, radius;
        final Trail passage;
        /** Ruin sites {x, z} and the ruin placed at each. */
        public final List<double[]> ruins = new ArrayList<>();
        public final List<List<String>> ruinIds = new ArrayList<>();
        SideCavern(String label, String style, double cx, double cz, double radius, Trail passage) {
            this.label = label; this.style = style; this.cx = cx; this.cz = cz; this.radius = radius; this.passage = passage;
        }
    }
    public final List<SideCavern> sideCaverns = new ArrayList<>();
    static final double SIDE_MIN_ROUTE = 400, SIDE_R = 64, SIDE_PASSAGE = 110, SIDE_HALF = 3.5;
    static final int SIDE_RUINS = 4;

    /** A side cavern's floor (its passage's end, where its ruins stand). */
    public double sideFloor(SideCavern sc) { return trailFloor(sc.passage, 1); }

    /** Adds a side cavern off route t, on whichever side and near whichever middle point is clear of other caves. */
    private void addSideCavern(Tunnel t) {
        int h = t.name.hashCode(), side0 = (h & 1) == 0 ? 1 : -1;
        for (double frac : new double[]{0.5, 0.4, 0.6}) for (int k = 0; k < 2; k++) {
            int side = k == 0 ? side0 : -side0;
            double s = t.length() * frac;
            double[] p = pointOn(t, s);
            double nx = -p[3] * side, nz = p[2] * side;   // across the route, to this side
            double out = t.halfWidth + SIDE_PASSAGE + SIDE_R * 0.8;
            double cx = p[0] + nx * out, cz = p[1] + nz * out;
            if (!clearForSideCavern(cx, cz, SIDE_R)) continue;
            int hh = h * 31 + k;
            double drop = -12 - Math.floorMod(hh >>> 5, 9);   // the passage winds down 12-20 blocks
            Trail tr = new Trail(t.name + " side passage", t.style, List.of(), wigglePath(p[0], p[1], cx, cz, 12, hh), t, s, null, drop, false);
            tr.half = SIDE_HALF;
            trails.add(tr);
            SideCavern sc = new SideCavern(t.name + " side cavern", t.style, cx, cz, SIDE_R, tr);
            double in = Math.atan2(-nz, -nx), a0 = (Math.floorMod(hh >>> 9, 360)) * Math.PI / 180;
            for (int i = 0; i < SIDE_RUINS + 2 && sc.ruins.size() < SIDE_RUINS; i++) {
                double a = a0 + i * 2 * Math.PI / (SIDE_RUINS + 1);
                double diff = Math.abs(Math.atan2(Math.sin(a - in), Math.cos(a - in)));
                if (diff < 0.7) continue;   // not across the way in
                sc.ruins.add(new double[]{cx + Math.cos(a) * SIDE_R * 0.55, cz + Math.sin(a) * SIDE_R * 0.55});
                sc.ruinIds.add(ruinFor(t.style, t.name, hh * 7 + i));
            }
            sideCaverns.add(sc);
            CobbleRegions.LOG.info("[Cobble Regions] {}: side cavern at {}, {} ({} ruins), passage from s {}", t.name, (int) cx, (int) cz, sc.ruins.size(), (int) s);
            return;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {}: no room for a side cavern (other caves nearby)", t.name);
    }

    /** Whether a side cavern of radius r at (x, z) stays clear of every cave route, cavern and other side cavern. */
    private boolean clearForSideCavern(double x, double z, double r) {
        for (Tunnel o : tunnels) for (int i = 0; i < o.px.length; i++) if (Math.hypot(x - o.px[i], z - o.pz[i]) < r + o.halfWidth + 24) return false;
        for (Cavern cv : caverns) for (int i = 0; i < cv.member.length; i++)
            if (cv.member[i] && Math.hypot(x - cx(i % lm.cols), z - cz(i / lm.cols)) < r + lm.cell) return false;
        for (SideCavern o : sideCaverns) if (Math.hypot(x - o.cx, z - o.cz) < r + o.radius + 40) return false;
        return true;
    }

    /** A side cavern's chambers at a column `e` blocks inside its (wobbly) edge: {floor, roof, open} or null. */
    double[] sideHall(SideCavern sc, double e, double x, double z, double shapedTop) {
        if (estimator == null || cheese == null) return null;
        double sf = sideFloor(sc);
        double keep = smoothstep(10, 30, Math.hypot(x - sc.cx, z - sc.cz));   // level round its middle and each ruin
        for (double[] r : sc.ruins) keep = Math.min(keep, smoothstep(14, 30, Math.hypot(x - r[0], z - r[1])));
        double ew = Math.min(e - 10, (0.45 - cheese(x * 0.6, 47000, z * 0.6)) * 90 + (1 - keep) * 200);
        if (ew <= 0) return null;
        double floor = Math.round(sf + keep * 12 * smoothCheese(x, z, 0.6, 43000, 16));
        double open = smoothstep(0, 24, ew);
        double head = 12 + open * (12 + 18 * Math.max(0, Math.min(1, 0.5 + cheese(x * 0.6, 45000, z * 0.6))));
        double roof = Math.min(floor + head, coverGround(x, z) - CAVERN_COVER);
        if (!Double.isNaN(shapedTop)) roof = Math.min(roof, shapedTop - CAVERN_COVER);
        if (roof < floor + 5) return null;
        return new double[]{floor, roof, open, keep < 0.5 ? LEVEL_CLEAR : 0};
    }

    /** Grid points closer than this count in full in coverGround; farther ones count COVER_FADE higher per block. */
    static final double COVER_NEAR = 6, COVER_FADE = 1.5;

    /**
     * The ground chamber roofs keep their cover under: the lowest estimated ground on the 8-block grid round (x, z), a
     * point's estimate counting in full within COVER_NEAR blocks and rising COVER_FADE per block beyond (the interpolated
     * estimate missed a narrow valley over Mt. Moon, whose route then opened to the sky). A plain minimum over the grid
     * cut 20-block square drops into Dark Cave's chamber roofs wherever one point read low; this makes it a rounded bulge.
     */
    double coverGround(double x, double z) {
        int gx = (int) Math.floor(x / 8) * 8, gz = (int) Math.floor(z / 8) * 8;
        double m = naturalNear(x, z);
        for (int i = -2; i <= 3; i++) for (int j = -2; j <= 3; j++) {
            double nx = gx + i * 8, nz = gz + j * 8, d = Math.hypot(nx - x, nz - z);
            m = Math.min(m, estimate(nx, nz) + Math.max(0, d - COVER_NEAR) * COVER_FADE);
        }
        return m;
    }

    // ------------------------------------------------------------------------- summit cap (P-01)

    /** How far above a summit pad (a landmark's levelled pad on plateau tiles) the plateau round it may rise. */
    static final double SUMMIT_RISE = 6;
    private volatile List<LandPad> summitPads;

    /** The height nothing may rise above here (a summit's plateau: its pad + SUMMIT_RISE, lifting away over the tile
     *  where the plateau fades out), or NaN where no summit caps the ground. */
    double summitCap(double x, double z) {
        if (estimator == null) return Double.NaN;
        List<LandPad> sp = summitPads;
        if (sp == null) {
            sp = new ArrayList<>();
            for (LandPad lp : landPads) {
                double[] c = lp.circles[0];
                double[] w = lm.plateau(lm.gu(c[0]), lm.gv(c[1]));
                if (w != null && w[0] >= 0.99) sp.add(lp);
            }
            summitPads = sp;
        }
        if (sp.isEmpty()) return Double.NaN;
        double[] w = lm.plateau(lm.gu(x), lm.gv(z));
        if (w == null || w[0] <= 0) return Double.NaN;
        double best = Double.NaN;
        for (LandPad lp : sp) {
            double[] c = lp.circles[0];
            if (Math.hypot(x - c[0], z - c[1]) > 8 * lm.cell) continue;
            double cap = landPadHeight(lp) + SUMMIT_RISE + Math.pow(1 - w[0], 2) * 300;
            best = Double.isNaN(best) ? cap : Math.min(best, cap);
        }
        return best;
    }

    /** How deep a chasm across a natural route's chamber drops below the route's floor. */
    static final double CHASM_DEPTH = 22;

    /** 0..1: how far a chasm opens across a natural route's chamber at arc length s (noise along s; none near the
     *  chamber's ends or where a side trail leaves the route). */
    double chasm(Tunnel t, double s, double fade) {
        if (fade < 0.95) return 0;
        for (Trail tr : trails) if (tr.tunnel == t && Math.abs(tr.s - s) < 30) return 0;
        double c = cheese(s * 1.2, 31000, (t.name.hashCode() % 1000) * 11.0);
        return smoothstep(0.25, 0.35, c);
    }

    // ------------------------------------------------------------------------- side trails and grottos (C-04)

    /**
     * A side trail off a natural cave: a winding path at its own floor from a point on the cave (a route's centre line,
     * or a cavern's passage end or middle) out to an end, cut through whatever rock stands in its way. With a grotto at
     * the end (a domed room holding a ruin), or none where it leads to the cavern's own structure.
     */
    public static final class Trail {
        public final String label, style;
        public final List<String> ruin;
        final double[] px, pz, ps;
        final Tunnel tunnel; final double s;   // starts on this route's centre line at arc length s, or
        final Cavern cavern;                   // at this cavern's floor level
        final double drop;                     // the end's floor sits this far above (+) or below (-) the start's
        public final double gx, gz;
        public final boolean grotto;
        double half = TRAIL_HALF;   // a side cavern's passage is wider (SIDE_HALF)
        Trail(String label, String style, List<String> ruin, double[][] poly, Tunnel tunnel, double s, Cavern cavern, double drop, boolean grotto) {
            this.label = label; this.style = style; this.ruin = ruin;
            this.px = poly[0]; this.pz = poly[1]; this.ps = poly[2];
            this.tunnel = tunnel; this.s = s; this.cavern = cavern; this.drop = drop; this.grotto = grotto;
            this.gx = px[px.length - 1]; this.gz = pz[pz.length - 1];
        }
        /** The cave route or cavern this trail leaves from. */
        String owner() { return tunnel != null ? tunnel.name : cavern != null ? cavern.name : null; }
    }
    public final List<Trail> trails = new ArrayList<>();
    static final double TRAIL_HALF = 2.5, GROTTO_R = 16;

    /** A trail's floor at fraction u (0 at its start, 1 at its end). */
    double trailFloor(Trail tr, double u) {
        double a = tr.tunnel != null ? Math.floor(tunnelFloor(tr.tunnel, tr.s)) : Math.floor(cavernFloor(tr.cavern));
        return Math.round(a + tr.drop * smoothstep(0, 1, u));
    }

    /** Whether (x, z) is within `d` blocks of a grotto's middle. */
    public boolean nearGrotto(double x, double z, double d) {
        for (Trail tr : trails) if (tr.grotto && Math.hypot(x - tr.gx, z - tr.gz) < d) return true;
        for (SideCavern sc : sideCaverns) for (double[] r : sc.ruins) if (Math.hypot(x - r[0], z - r[1]) < d) return true;
        return false;
    }

    /** A grotto's floor (where its ruin stands). */
    public double grottoFloor(Trail tr) { return trailFloor(tr, 1); }

    /** A wiggling path from (ax, az) to (bx, bz): a point every 4 blocks, swinging up to `wiggle` blocks to the side
     *  (none at either end). {px, pz, arc length}. */
    static double[][] wigglePath(double ax, double az, double bx, double bz, double wiggle, int hash) {
        double len = Math.hypot(bx - ax, bz - az);
        int n = Math.max(2, (int) Math.ceil(len / 4));
        double nx = -(bz - az) / len, nz = (bx - ax) / len, k = 1.5 + (hash & 3) * 0.3, ph = ((hash >>> 2) & 7) * 0.7;
        double[] px = new double[n + 1], pz = new double[n + 1], ps = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double u = (double) i / n, w = wiggle * Math.sin(Math.PI * u) * Math.sin(Math.PI * u * k + ph);
            px[i] = ax + (bx - ax) * u + nx * w; pz[i] = az + (bz - az) * u + nz * w;
            if (i > 0) ps[i] = ps[i - 1] + Math.hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]);
        }
        return new double[][]{px, pz, ps};
    }

    /** Point and unit direction {x, z, dx, dz} on a route's centre line at arc length s. */
    static double[] pointOn(Tunnel t, double s) {
        int k = 0;
        while (k < t.ps.length - 2 && t.ps[k + 1] < s) k++;
        double seg = Math.max(1e-6, t.ps[k + 1] - t.ps[k]), f = Math.max(0, Math.min(1, (s - t.ps[k]) / seg));
        double dx = (t.px[k + 1] - t.px[k]) / seg, dz = (t.pz[k + 1] - t.pz[k]) / seg;
        return new double[]{t.px[k] + (t.px[k + 1] - t.px[k]) * f, t.pz[k] + (t.pz[k + 1] - t.pz[k]) * f, dx, dz};
    }

    /** Cobblemon ruins for a grotto, by the cave's style (and Mt. Moon's moon-stone henge). */
    static List<String> ruinFor(String style, String owner, int hash) {
        String k = style == null ? "" : style.toLowerCase(java.util.Locale.ROOT);
        String r;
        if (k.contains("ice") || k.contains("frozen") || k.contains("snow")) r = "frozen_altar_ruins";
        else if (k.contains("dark") || k.contains("deep")) r = "decaying_crypt_ruins";
        else if (k.contains("volcan") || k.contains("lava") || k.contains("magma")) r = "sunscorched_shaded_ruins";
        else if (owner.contains("Moon")) r = "luna_henge_ruins";
        else r = new String[]{"toppled_pillars_ruins", "fallen_statue_ruins", "unstable_cave_ruins"}[Math.floorMod(hash, 3)];
        return List.of("cobblemon:ruins/" + r);
    }

    /** Side trails: two off each natural route's middle (on opposite sides), and in each natural cavern one from every
     *  passage end to its middle (the structure) and two out to its farthest tiles. */
    private void buildTrails() {
        for (Tunnel t : tunnels) {
            if (!t.natural && t.cave && t.endA == null && t.endB == null && t.length() >= SIDE_MIN_ROUTE && naturalCave(t.name)) addSideCavern(t);
            if (!t.natural || t.length() < 500) continue;
            int h = t.name.hashCode(), side = (h & 1) == 0 ? 1 : -1;
            for (int i = 0; i < 2; i++, side = -side) {
                double s = t.length() * (i == 0 ? 0.44 : 0.6);
                double[] p = pointOn(t, s);
                int hh = h * 31 + i;
                double out = t.halfWidth + 48 + Math.floorMod(hh, 9), along = Math.floorMod(hh >>> 4, 31) - 15;
                double bx = p[0] - p[3] * side * out + p[2] * along, bz = p[1] + p[2] * side * out + p[3] * along;
                double drop = Math.floorMod(hh >>> 9, 12) - 8;
                trails.add(new Trail(t.name + " grotto " + (i + 1), t.style, ruinFor(t.style, t.name, hh >>> 13),
                        wigglePath(p[0], p[1], bx, bz, 6, hh), t, s, null, drop, true));
            }
        }
        for (Cavern cv : caverns) {
            if (!cv.natural) continue;
            int h = cv.name.hashCode();
            for (Tunnel t : tunnels) for (int end = 0; end < 2; end++) {
                if ((end == 0 ? t.endA : t.endB) != cv) continue;
                int n = end == 0 ? 0 : t.px.length - 1;
                if (Math.hypot(t.px[n] - cv.cx, t.pz[n] - cv.cz) < 24) continue;
                trails.add(new Trail(cv.name + " trail", cv.style, List.of(),
                        wigglePath(t.px[n], t.pz[n], cv.cx, cv.cz, 8, h + n), null, 0, cv, 0, false));
            }
            List<double[]> tiles = new ArrayList<>();
            for (int i = 0; i < cv.member.length; i++) if (cv.member[i]) tiles.add(new double[]{cx(i % lm.cols), cz(i / lm.cols)});
            List<double[]> picked = new ArrayList<>();
            for (int k = 0; k < 2; k++) {
                double[] best = null; double bd = 100;   // at least 100 blocks from the middle and from the other grotto
                for (double[] c : tiles) {
                    // C-02: not on a cave route: the farthest tiles are often where an entrance passage comes in, and the
                    // grotto's ruin (a CobbleRegions placement, exempt from the tunnel check) stood in Tohjo Falls' and
                    // Seaside Cave's entrance passages, its sand and pits across the walkway
                    if (nearRouteLine(c[0], c[1], GROTTO_R + GROTTO_CLEAR)) continue;
                    double d = Math.hypot(c[0] - cv.cx, c[1] - cv.cz);
                    for (double[] q : picked) d = Math.min(d, Math.hypot(c[0] - q[0], c[1] - q[1]));
                    if (d > bd) { bd = d; best = c; }
                }
                if (best == null) break;
                picked.add(best);
                int hh = h * 31 + k;
                trails.add(new Trail(cv.name + " grotto " + (k + 1), cv.style, ruinFor(cv.style, cv.name, hh >>> 13),
                        wigglePath(cv.cx, cv.cz, best[0], best[1], 10, hh), null, 0, cv, Math.floorMod(hh >>> 9, 13) - 6, true));
            }
        }
    }

    /** Rock kept between a grotto's dome and a cave route's walkway (a ruin reaches ~12 past the dome's middle). */
    static final double GROTTO_CLEAR = 16;

    /** Whether a cave route's walkway (centre line plus half width) lies within `d` blocks of (x, z). */
    private boolean nearRouteLine(double x, double z, double d) {
        for (Tunnel t : tunnels) {
            if (!t.cave) continue;
            for (int i = 0; i < t.px.length - 1; i++)
                if (project(t.px[i], t.pz[i], t.px[i + 1], t.pz[i + 1], x, z)[0] < d + t.halfWidth) return true;
        }
        return false;
    }

    /** Whether the block at height y of a chamber column is open: vanilla's cheese noise against a threshold that opens
     *  the floor's walking band (save the odd pillar) and closes towards the walls and the roof. */
    public static boolean hallOpen(Column c, int x, int y, int z) {
        double f = c.hallFloor(), top = c.hallTop();
        if (y < f || y >= top) return false;
        if (y < f + c.hallClear()) return true;   // a side trail's path and the middle of a grotto
        double n = cheese(x, y * 0.6667, z);
        double t = (y - f) / (top - f);
        if (y < f + 4 && c.hallOpen() > 0.1) return n < 0.9;
        return n < 0.2 + 0.8 * c.hallOpen() - 1.1 * t * t;
    }

    double rampLength(Tunnel t, boolean atA) {
        Double v = atA ? t.rampA : t.rampB;
        if (v != null) return v;
        double floor = atA ? (t.floorA != null ? t.floorA : mouthFloor(t, true)) : (t.floorB != null ? t.floorB : mouthFloor(t, false));
        double low = Double.MAX_VALUE, L = t.length();
        for (double d = 0; d <= Math.min(L, MAX_RAMP); d += 16) low = Math.min(low, tunnelGround(t, atA ? d : L - d) - TUNNEL_COVER);
        double drop = Math.max(0, floor - low);
        v = Math.max(TUNNEL_RAMP, Math.min(Math.min(MAX_RAMP, L * MAX_RAMP_SHARE), drop * 1.2 / RAMP_GRADE));
        if (estimator != null) { if (atA) t.rampA = v; else t.rampB = v; }
        return v;
    }

    /** A mouth ramp's progress at distance d from the mouth: an S-curve for the usual ramp; for a stretched one, mostly
     *  straight (its steepest part only ~1.2x its average grade instead of 1.5x). */
    static double rampShape(double d, double len) {
        double u = Math.max(0, Math.min(1, d / len));
        return len <= TUNNEL_RAMP ? smoothstep(0, len, d) : (smoothstep(0, 1, u) + 2 * u) / 3;
    }

    /** A surface mouth's position and outward direction {x, z, dx, dz} (unit), from its end of the polyline. */
    static double[] mouthDir(Tunnel t, boolean atA) {
        int n = t.px.length - 1;
        double mx = atA ? t.px[0] : t.px[n], mz = atA ? t.pz[0] : t.pz[n];
        double ox = atA ? t.px[0] - t.px[1] : t.px[n] - t.px[n - 1], oz = atA ? t.pz[0] - t.pz[1] : t.pz[n] - t.pz[n - 1];
        double ol = Math.hypot(ox, oz);
        return ol > 0 ? new double[]{mx, mz, ox / ol, oz / ol} : new double[]{mx, mz, 0, 0};
    }

    /**
     * The level approach in front of a surface mouth: {weight, height} at (x, z), or null. Out along the mouth's outward
     * direction the ground is held at the mouth's floor until the natural ground has come down to it (at most MAX_APRON
     * blocks), then blends back over APRON_FADE; across, full width over the passage, blending out over APRON_SIDE.
     */
    private double[] mouthApron(Tunnel t, boolean atA, double x, double z) {
        double[] m = mouthDir(t, atA);
        double ahead = (x - m[0]) * m[2] + (z - m[1]) * m[3];
        if (ahead < -4) return null;
        double lat = Math.abs((x - m[0]) * m[3] - (z - m[1]) * m[2]);
        double len = apronLength(t, atA);
        double wAhead = 1 - smoothstep(len, len + APRON_FADE, ahead);
        double wSide = 1 - smoothstep(t.halfWidth + 1, t.halfWidth + APRON_SIDE, lat);
        double w = wAhead * wSide;
        if (w <= 0) return null;
        return new double[]{w, tunnelFloor(t, atA ? 0 : t.length())};
    }

    /** How far the level approach in front of a surface mouth reaches: until the natural ground stays at or below the floor (lazy). */
    double apronLength(Tunnel t, boolean atA) {
        Double v = atA ? t.apronA : t.apronB;
        if (v != null) return v;
        double[] m = mouthDir(t, atA);
        double floor = tunnelFloor(t, atA ? 0 : t.length());
        double len = MAX_APRON;
        search:
        for (double d = 8; d <= MAX_APRON; d += 4) {   // the first spot from which the ground stays at or below the floor
            for (double e = d; e <= d + 24; e += 4)
                if (estimate(m[0] + m[2] * e, m[1] + m[3] * e) > floor + 1) continue search;
            len = d; break;
        }
        // Never into the town the mouth's road runs to (C-06): the approach is gone by the road's end at the town's edge.
        // Oreburgh Gate's east mouth is 40 blocks from Oreburgh and 9 above it; its approach, levelled to the mouth's floor
        // for 96 blocks, filled the gap between the road's end and the village's streets with a 7-block wall (fixed seed)
        // or an 8-deep pit (a random seed) across the way into town.
        for (Road r : roads) for (int i = 0; i < r.nx.length; i++) {
            if (r.nodeAnchor[i] != t || Math.hypot(r.nx[i] - m[0], r.nz[i] - m[1]) >= 1) continue;
            for (int e : new int[]{0, r.nx.length - 1}) {
                if (e == i || !(r.nodeAnchor[e] instanceof Town)) continue;
                double ahead = (r.nx[e] - m[0]) * m[2] + (r.nz[e] - m[1]) * m[3];
                if (ahead > 0) len = Math.min(len, Math.max(0, ahead - APRON_FADE));
            }
        }
        if (estimator != null) { if (atA) t.apronA = len; else t.apronB = len; }
        return len;
    }

    /** Longest ramp from a surface mouth, as a share of the route and in blocks, and its target grade. */
    static final double MAX_RAMP = 400, MAX_RAMP_SHARE = 0.6, RAMP_GRADE = 0.3;
    /** The level approach in front of a cave mouth: longest reach, fade-out beyond it, and side blend (blocks). */
    static final double MAX_APRON = 96, APRON_FADE = 16, APRON_SIDE = 14;

    /** Rock over a cave route's floor under open land: the arch (TUNNEL_ARCH) plus 7. */
    static final double TUNNEL_COVER = 7 + 14;
    /** Cave routes are twice the width (and, see ShapeFunctions.Carve, twice the headroom) the maps give. */
    static final double CAVE_SCALE = 2;
    /** A cave route's floor ramps from the road's level at a surface mouth down to its depth over this many blocks (grade <= 0.25). */
    static final double TUNNEL_RAMP = 130;
    /**
     * The mound over a cave mouth: it covers the ramp (MOUTH_REACH blocks in) with MOUND_COVER blocks over the arch, its
     * sides falling MOUND_SLOPE per block up to MOUND_SIDE blocks beside the passage, its face 1.2 per block in front.
     */
    static final double MOUTH_REACH = TUNNEL_RAMP + 10, MOUND_COVER = 4, MOUND_SIDE = 46, MOUND_SLOPE = 0.6;

    /**
     * The mound height at (x, z) for a cave route's surface mouth, from this polyline segment: over the passage the arch
     * top plus MOUND_COVER, falling MOUND_SLOPE per block beside it and steeply in front of the mouth, sinking away once the
     * ramp has reached its depth. -inf where it doesn't apply.
     */
    private double mouthMound(Tunnel t, int seg, double[] p, double sArc, double x, double z) {
        double fromA = t.endA == null ? sArc : Double.MAX_VALUE, fromB = t.endB == null ? t.length() - sArc : Double.MAX_VALUE;
        double e = Math.min(fromA, fromB);
        double reach = rampLength(t, fromA <= fromB) + 10;
        if (e > reach) return Double.NEGATIVE_INFINITY;
        double top = tunnelFloor(t, sArc) + TUNNEL_ARCH + MOUND_COVER;
        double lat = p[0], ahead = 0;
        boolean atA = fromA <= fromB;
        int n = t.px.length - 1;
        if (atA && seg == 0 && p[1] <= 0) { // in front of mouth A: how far out along its outward direction
            double ox = t.px[0] - t.px[1], oz = t.pz[0] - t.pz[1], ol = Math.hypot(ox, oz);
            ahead = ol > 0 ? ((x - t.px[0]) * ox + (z - t.pz[0]) * oz) / ol : 0;
        } else if (!atA && seg == n - 1 && p[1] >= 1) {
            double ox = t.px[n] - t.px[n - 1], oz = t.pz[n] - t.pz[n - 1], ol = Math.hypot(ox, oz);
            ahead = ol > 0 ? ((x - t.px[n]) * ox + (z - t.pz[n]) * oz) / ol : 0;
        }
        if (ahead > 0) lat = Math.sqrt(Math.max(0, lat * lat - ahead * ahead));
        double side = Math.max(0, lat - t.halfWidth - 1), lump = 0;
        if (PAD_NATURAL && side > 0) {
            // R-07: a ragged flank instead of an even ridge: the side falls off sooner in places (never later, so
            // the mound stays inside its indexed reach) and carries lumps that grow away from the passage (none over it)
            side *= 1.15 + 0.15 * edgeNoise(x, z, 8);
            lump = MOUND_LUMP * edgeNoise(x, z, 9) * smoothstep(2, 14, side);
        }
        double h = top - side * MOUND_SLOPE - Math.max(0, ahead) * 1.2 + lump;
        // Past the ramp the passage is deep enough on its own: the mound sinks back into the land.
        double fade = 1 - smoothstep(reach - 30, reach, e);
        return h - (1 - fade) * 40;
    }

    /**
     * Gentle meanders for a cave route (like the surface routes' wobble): each point moves sideways by up to about a fifth
     * of a tile, in two overlaid waves, fading to nothing at both ends so the entrances stay where the map puts them.
     */
    private double[][] meander(double[][] poly, int seed) {
        double[] x = poly[0], z = poly[1], ps = poly[2];
        int n = x.length;
        if (n < 3) return poly;
        double L = ps[n - 1], amp = 0.22 * lm.cell, l1 = 2.3 * lm.cell, l2 = 0.95 * lm.cell;
        double ph = (seed & 0xFFFF) / 65535.0 * Math.PI * 2, ph2 = ((seed >>> 16) & 0xFFFF) / 65535.0 * Math.PI * 2;
        double[] nx = new double[n], nz = new double[n];
        for (int i = 0; i < n; i++) {
            double dx = x[Math.min(n - 1, i + 1)] - x[Math.max(0, i - 1)], dz = z[Math.min(n - 1, i + 1)] - z[Math.max(0, i - 1)];
            double len = Math.hypot(dx, dz);
            double off = len < 1e-6 ? 0 : amp * (Math.sin(ps[i] / l1 * Math.PI * 2 + ph) + 0.45 * Math.sin(ps[i] / l2 * Math.PI * 2 + ph2)) / 1.45
                    * smoothstep(0, Math.min(60, L / 3), Math.min(ps[i], L - ps[i]));
            nx[i] = x[i] + (len < 1e-6 ? 0 : -dz / len * off);
            nz[i] = z[i] + (len < 1e-6 ? 0 : dx / len * off);
        }
        double[] s2 = new double[n];
        for (int i = 1; i < n; i++) s2[i] = s2[i - 1] + Math.hypot(nx[i] - nx[i - 1], nz[i] - nz[i - 1]);
        return new double[][]{nx, nz, s2};
    }

    private double tunnelGround(Tunnel t, double s) {
        if (t.ground == null) t.ground = new Double[t.px.length];
        int i = 0;
        while (i < t.ps.length - 2 && t.ps[i + 1] < s) i++;
        double g0 = groundAt(t, i), g1 = groundAt(t, i + 1);
        double span = t.ps[i + 1] - t.ps[i], f = span <= 0 ? 0 : Math.max(0, Math.min(1, (s - t.ps[i]) / span));
        return g0 + (g1 - g0) * f;
    }

    private double groundAt(Tunnel t, int i) {
        Double g = t.ground[i];
        if (g == null) {
            g = (double) estimate(t.px[i], t.pz[i]);
            // C-02: the ground a town or city levels counts, not the hill it cut away: Diglett's Cave ran under Celadon's
            // city build with its arch above the city's level (natural ground ~80, city 66), and the build's foundations
            // filled ~90 blocks of the passage. A town's level reaches a tile out (its blend ring, a city build's box).
            for (Town tn : towns)
                if (!tn.onWater && townDistance(tn, t.px[i], t.pz[i]) <= lm.cell) g = Math.min(g, townHeight(tn));
            // and under a map lake its bed: Lake Verity's entrance passage ran just under the lake with its arch through
            // the bed, and the lake's water filled the corridor 15 deep (random seed)
            g = Math.min(g, lakeBed(t.px[i], t.pz[i]));
            if (estimator != null) t.ground[i] = g;
        }
        return g;
    }

    // ------------------------------------------------------------------------------------ helpers

    double cx(int col) { return lm.originX + (double) col * lm.cell + lm.cell / 2.0; }
    double cz(int row) { return lm.originZ + (double) row * lm.cell + lm.cell / 2.0; }
    int col(double x) { return (int) Math.floor((x - lm.originX) / lm.cell); }
    int row(double z) { return (int) Math.floor((z - lm.originZ) / lm.cell); }

    private int[] rc(JsonElement e, String where) {
        JsonArray a = e.getAsJsonArray();
        int r = a.get(0).getAsInt() - 1, c = a.get(1).getAsInt() - 1;
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) throw new IllegalArgumentException(where + ": cell [" + (r + 1) + ", " + (c + 1) + "] is outside the matrix");
        return new int[]{r, c};
    }

    private List<int[]> path(JsonObject o, String where) {
        List<int[]> out = new ArrayList<>();
        for (JsonElement e : arr(o, "path")) {
            int[] rc = rc(e, where);
            if (!out.isEmpty()) {
                int[] p = out.get(out.size() - 1);
                if (Math.abs(p[0] - rc[0]) > 1 || Math.abs(p[1] - rc[1]) > 1) CobbleRegions.LOG.warn("[Cobble Regions] {}: path jumps from {} to {}", where, show(p), show(rc));
            }
            out.add(rc);
        }
        return out;
    }

    private static String show(int[] rc) { return "[" + (rc[0] + 1) + ", " + (rc[1] + 1) + "]"; }

    static JsonArray arr(JsonObject o, String k) { return o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray(); }
    static String str(JsonObject o, String k, String d) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : d; }
    static double num(JsonObject o, String k, double d) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : d; }

    static List<String> options(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e.isJsonArray()) { for (JsonElement x : e.getAsJsonArray()) if (!x.isJsonNull()) out.add(x.getAsString()); }
        else out.add(e.getAsString());
        return List.copyOf(out);
    }

    static List<String> strings(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? options(o.get(k)) : List.of(); }

    static double smoothstep(double a, double b, double x) {
        double t = (x - a) / (b - a);
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------------------------ underground points of interest

    /** Tunnel arch height above its floor (see ShapeFunctions.Carve: floor + 3 + 4 at the centreline). */
    static final double TUNNEL_ARCH = 14;
    private final Map<Tunnel, double[]> tunnelBounds = new ConcurrentHashMap<>();

    /** Horizontal bounds of a tunnel's centreline {minX, minZ, maxX, maxZ}. */
    private double[] bounds(Tunnel t) {
        return tunnelBounds.computeIfAbsent(t, k -> {
            double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int i = 0; i < k.px.length; i++) {
                b[0] = Math.min(b[0], k.px[i]); b[1] = Math.min(b[1], k.pz[i]);
                b[2] = Math.max(b[2], k.px[i]); b[3] = Math.max(b[3], k.pz[i]);
            }
            return b;
        });
    }

    /** The nearest cave route within `max` blocks of (x, z): {horizontal distance to its centre line, its floor there, its
     *  half width}, or null. */
    public double[] nearestCaveRoute(double x, double z, double max) {
        double best = max;
        double[] out = null;
        for (Tunnel t : tunnels) {
            if (!t.cave) continue;
            double[] b = bounds(t);
            if (x < b[0] - best || x > b[2] + best || z < b[1] - best || z > b[3] + best) continue;
            for (int i = 0; i < t.px.length - 1; i++) {
                double ax = t.px[i], az = t.pz[i], bx = t.px[i + 1], bz = t.pz[i + 1];
                if (Math.min(ax, bx) > x + best || Math.max(ax, bx) < x - best || Math.min(az, bz) > z + best || Math.max(az, bz) < z - best) continue;
                double[] p = project(ax, az, bx, bz, x, z);
                if (p[0] >= best) continue;
                best = p[0];
                out = new double[]{p[0], tunnelFloor(t, t.ps[i] + (t.ps[i + 1] - t.ps[i]) * p[1]), t.halfWidth};
            }
        }
        return out;
    }

    /** Horizontal distance from (x, z) to the nearest cave-route centreline or cavern cell (0 inside one), up to `max`. */
    public double caveRouteDistance(double x, double z, double max) {
        double best = max;
        for (Tunnel t : tunnels) {
            double[] b = bounds(t);
            if (x < b[0] - best || x > b[2] + best || z < b[1] - best || z > b[3] + best) continue;
            for (int i = 0; i < t.px.length - 1; i++) {
                double ax = t.px[i], az = t.pz[i], bx = t.px[i + 1], bz = t.pz[i + 1];
                if (Math.min(ax, bx) > x + best || Math.max(ax, bx) < x - best || Math.min(az, bz) > z + best || Math.max(az, bz) < z - best) continue;
                best = Math.min(best, project(ax, az, bx, bz, x, z)[0]);
            }
        }
        if (caverns.isEmpty()) return best;
        int reach = (int) Math.ceil(best / lm.cell) + 1, c0 = col(x), r0 = row(z);
        for (int r = Math.max(0, r0 - reach); r <= Math.min(lm.rows - 1, r0 + reach); r++)
            for (int c = Math.max(0, c0 - reach); c <= Math.min(lm.cols - 1, c0 + reach); c++) {
                int i = r * lm.cols + c;
                boolean member = false;
                for (Cavern cv : caverns) if (cv.member[i]) { member = true; break; }
                if (!member) continue;
                double x0 = lm.originX + (double) c * lm.cell, z0 = lm.originZ + (double) r * lm.cell;
                double dx = Math.max(Math.max(x0 - x, 0), x - (x0 + lm.cell));
                double dz = Math.max(Math.max(z0 - z, 0), z - (z0 + lm.cell));
                best = Math.min(best, Math.hypot(dx, dz));
            }
        return best;
    }

    /**
     * Whether a box (block coords, inclusive) cuts into a cave-route tunnel or a cavern, with `margin` blocks
     * of rock to spare around them (sideways, below the floor and above the roof).
     */
    public boolean touchesTunnel(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, double margin) {
        for (Tunnel t : tunnels) {
            double m = t.halfWidth + margin;
            double[] b = bounds(t);
            if (maxX < b[0] - m || minX > b[2] + m || maxZ < b[1] - m || minZ > b[3] + m) continue;
            for (int i = 0; i < t.px.length - 1; i++) {
                double ax = t.px[i], az = t.pz[i], bx = t.px[i + 1], bz = t.pz[i + 1];
                if (Math.min(ax, bx) > maxX + m || Math.max(ax, bx) < minX - m || Math.min(az, bz) > maxZ + m || Math.max(az, bz) < minZ - m) continue;
                double len = Math.hypot(bx - ax, bz - az);
                int n = Math.max(1, (int) Math.ceil(len / 2));
                for (int k = 0; k <= n; k++) {
                    double f = (double) k / n, px = ax + (bx - ax) * f, pz = az + (bz - az) * f;
                    double dx = Math.max(0, Math.max(minX - px, px - maxX)), dz = Math.max(0, Math.max(minZ - pz, pz - maxZ));
                    if (Math.hypot(dx, dz) > m) continue;
                    double floor = Math.floor(tunnelFloor(t, t.ps[i] + (t.ps[i + 1] - t.ps[i]) * f));
                    if (maxY >= floor - margin && minY <= floor + TUNNEL_ARCH + margin) return true;
                }
            }
        }
        for (Cavern cv : caverns) {
            double floor = Math.floor(cavernFloor(cv)), top = floor + cv.height;
            if (maxY < floor - margin || minY > top + margin) continue;
            int c0 = col(minX - margin), c1 = col(maxX + margin), r0 = row(minZ - margin), r1 = row(maxZ + margin);
            for (int r = Math.max(0, r0); r <= Math.min(lm.rows - 1, r1); r++)
                for (int c = Math.max(0, c0); c <= Math.min(lm.cols - 1, c1); c++)
                    if (cv.member[r * lm.cols + c]) return true;
        }
        return false;
    }
}
