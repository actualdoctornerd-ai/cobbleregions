package dev.cobbleregions.world;

import static dev.cobbleregions.util.Noise.smoothstep;
import dev.cobbleregions.util.Noise;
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
    final PlaceIndex indexWork = new PlaceIndex(this);
    final PlaceParser parseWork = new PlaceParser(this);
    final Columns columnWork = new Columns(this);
    final RouteNetwork routeWork = new RouteNetwork(this);
    final RoadProfile profileWork = new RoadProfile(this);
    final CaveTrails trailWork = new CaveTrails(this);
    final Caves caveWork = new Caves(this);
    final Water waterWork = new Water(this);
    final Pads padWork = new Pads(this);
    final TownShape townShape = new TownShape(this);

    public static final double TOWN_BLEND = 24;   // blocks over which a town's flat ground blends out
    /** Round a plate or a city's mask: flat this far past it, then blended out over 28-64 blocks (more against steep ground). */
    public static final double MASK_MARGIN = 4, MASK_BLEND_MIN = 28, MASK_BLEND_MAX = 64;
    /** A village's plate radius is PLATE_SCALE x sqrt(its tile count): 120 blocks for 16 tiles. */
    public static final double PLATE_SCALE = 30;
    /**
     * A small town (SMALL_TOWN_TILES or fewer) levels less: 72 blocks for 9 tiles, 84 with a gym to fit, and (like every
     * village) blends out over 16-48 blocks rather than a city's 28-64 (maintainer, 2026-12-09: "they're too much").
     */
    public static final double SMALL_PLATE_SCALE = 24, SMALL_PLATE_SCALE_GYM = 28, PLATE_BLEND_MIN = 16, PLATE_BLEND_MAX = 48;
    public static final int SMALL_TOWN_TILES = 9;
    /**
     * A village's flattening fades to nothing between these distances from its start chunk: chunks within 8 chunks of it are
     * only shaped after the village is laid out, so nothing farther may depend on the layout (or on its absence).
     */
    public static final double MASK_REACH_FADE = 72, MASK_REACH = 127;   // a long fade: a short one left a straight N-S/E-W seam (ridge) round towns
    public static final double DEFAULT_ROAD_WIDTH = 12, DEFAULT_TUNNEL_WIDTH = 9, ROAD_NARROWING = 4, MIN_ROAD_WIDTH = 4;
    /** Routes narrow to this half width (5 blocks wide) as they reach a town, over TOWN_TAPER blocks, to merge into its streets. */
    public static final double TOWN_HALF_WIDTH = 2.5, TOWN_TAPER = 80;

    public final Landmass lm;
    final String[] tokens; // features overlay, rows*cols
    final Object[] owner;  // cell -> Town / Road / Tunnel / Landmark that owns it (for allow lists)
    public final List<Town> towns = new ArrayList<>();
    public final List<Road> roads = new ArrayList<>();
    /** Routes the map gives a Pokemon Center however short or steep (places.json routes[].center: Route 223's landing, P-03). */
    public final java.util.Set<String> centerRoutes = new java.util.HashSet<>();
    /** Those of them whose Center is the red-roofed one (routes[].center: "red"). */
    public final java.util.Set<String> redCenters = new java.util.HashSet<>();
    public final List<Tunnel> tunnels = new ArrayList<>();
    public final List<Landmark> landmarks = new ArrayList<>();
    /** Waterfalls at the end of a Surf route (P-20). */
    public final List<Waterfall> waterfalls = new ArrayList<>();
    public final List<GridCave> grids = new ArrayList<>();
    /** The caverns drawn as maps (Cavern.grid), which aren't among {@link #caverns}. */
    final List<Cavern> drawn = new ArrayList<>();
    public final List<Crater> craters = new ArrayList<>();
    public final List<Cavern> caverns = new ArrayList<>();

    /** The natural cavern this column lies in, chamber or rock, or null. */
    public Cavern naturalCavern(int x, int z) {
        for (Cavern cv : caverns) if (cv.natural && caveWork.insideCavern(cv, x, z) > 0) return cv;
        return null;
    }

    /** The {lowest, highest} Y the walls of a natural cavern's chamber can stand at round (x, z) (Caves.cavernHall). */
    public int[] cavernWall(Cavern cv, int x, int z) {
        double f = caveWork.cavernFloor(cv);
        return new int[]{(int) Math.floor(f) - 30, (int) Math.ceil(Math.min(f + 30 + Math.max(16, cv.height) + 44, coverGround(x, z) - CAVERN_COVER))};
    }

    /** Whether the named natural cavern is an open one (one hall, no trails: Cavern.open, C-16). */
    public boolean openCavern(String name) {
        if (name == null) return false;
        for (Cavern cv : caverns) if (cv.open && cv.name.equals(name)) return true;
        return false;
    }
    public final List<River> rivers = new ArrayList<>();
    public final List<Lake> lakes = new ArrayList<>();
    public final List<Pad> pads = new ArrayList<>();
    /** Buildings placed beside their route once the terrain is known (T-44, RoutePads.planRoadside). */
    public final List<Roadside> roadsides = new ArrayList<>();
    public final List<Port> ports = new ArrayList<>();
    public final List<SeaRoute> seaRoutes = new ArrayList<>();
    /** Where a route splits into branches to several buildings (e.g. the two Leagues at Indigo Plateau): a signpost there. */
    public final List<Fork> forks = new ArrayList<>();
    final List<int[]>[] index; // cell -> list of {kind, objectIndex, segmentIndex}
    volatile HeightEstimator estimator;
    final Map<Long, Integer> heightCache = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------------------------ model

    public void connectTown(Town t, List<int[]> streets) { routeWork.connectTown(t, streets); }

    public void connectCity(Town t, java.util.function.BiFunction<Road, double[], double[]> target) { routeWork.connectCity(t, target); }

    public double bigCityDistance(double x, double z, double dist) { return routeWork.bigCityDistance(x, z, dist); }

    public final List<LandPad> landPads = new ArrayList<>();

    public boolean nearLandPad(double x, double z, double extra) { return padWork.nearLandPad(x, z, extra); }

    public boolean nearCaveMouth(double x, double z, double extra) { return caveWork.nearCaveMouth(x, z, extra); }

    public int[] landPadArea(String landmarkName) { return padWork.landPadArea(landmarkName); }
    final Map<String, Integer> padHeights = new ConcurrentHashMap<>();

    public static final double LAKE_BANK = 14;
    /** Round lakes: the shore slopes 1 in LAKE_SLOPE from just above the water to the natural ground (at least `bank`, at
     *  most LAKE_BANK_MAX blocks wide), then fades into the terrain over LAKE_FADE blocks: no rim ring, no cliff. */
    public static final double LAKE_SLOPE = 3, LAKE_BANK_MAX = 120, LAKE_FADE = 12;

    public static final double PAD_RADIUS = 15, PAD_BLEND = 10, PAD_BLEND_MAX = 36, PAD_OFFSET = 15;

    static final ThreadLocal<Boolean> NO_PADS = ThreadLocal.withInitial(() -> false);

    public double padLevel(Pad pd) { return padWork.padLevel(pd); }

    public Pad addGatePad(Road r, double s, int side, double off, double radius) { return padWork.addGatePad(r, s, side, off, radius); }

    public Pad addPad(Road r, double s, int side) { return padWork.addPad(r, s, side); }

    public double padRelief(Road r, double s, int side) { return padWork.padRelief(r, s, side); }

    public double padRelief(Road r, double s, int side, boolean quick) { return padWork.padRelief(r, s, side, quick); }

    public double padRelief(Road r, double s, int side, boolean quick, double off, double radius) { return padWork.padRelief(r, s, side, quick, off, radius); }

    public Pad addPad(Road r, double s, int side, double off, double radius, String building) { return padWork.addPad(r, s, side, off, radius, building); }

    final Map<Long, Integer> padSiteHeights = new ConcurrentHashMap<>();

    /**
     * R-07 ragged edges: route and landmark pads and
     * cave-mouth mounds blend like natural ground instead of reading as smooth round grassy mounds. Their blend rings get
     * ragged edges (edgeNoise), keep more of the natural ground's own shape (density mixed over the outer two thirds of
     * the ring, not the outer eighth), mounds get lumpy flanks, and their steep parts stay bare rock
     * (SurfacePaint, {@link #artificialSlope}).
     */
    static final double MOUND_LUMP = 3;   // blocks of lumps on a mouth mound's flank (R-07)

    /** A pad's blend width factor: between 0.6 and 1 along a ragged edge (R-07). */
    static double padEdge(double x, double z) { return 0.8 + 0.2 * edgeNoise(x, z, 6); }

    /** How soon a pad ring takes over the ground's shape from the natural density (see RING_CONTROL). */
    static double padControl() { return 3; }

    /** Smooth value noise in about [-1, 1]: two octaves with 28- and 11-block cells; `salt` picks an independent field. */
    static double edgeNoise(double x, double z, int salt) {
        return 0.65 * Noise.value2(x / 28, z / 28, salt) + 0.35 * Noise.value2(x / 11, z / 11, salt * 31 + 7);
    }



    public int artificialSlope(int x, int z) { return columnWork.artificialSlope(x, z); }

    /** Whether (origin) lies within `side` blocks beside a cave route's corridor and from `below` under its floor to
     *  `above` over it. */
    public boolean nearCaveRoute(net.minecraft.core.BlockPos origin, double side, int below, int above) {
        double[] r = nearestCaveRoute(origin.getX(), origin.getZ(), 48);
        if (r == null || r[0] >= r[2] + side) return false;
        double floor = Math.floor(r[1]);
        return origin.getY() >= floor - below && origin.getY() <= floor + above;
    }

    public double roadHeightAt(Road r, double s) { return profileWork.roadHeightAt(r, s); }

    /** How far along a town's blend ring a road's grade takes over from the ring's surface before a cave mouth (blocks). */
    static final double MOUTH_RING_EASE = 32;
    /** How far before a bridge's end the road's grade takes over from a town ring's surface (blocks). */
    static final double BRIDGE_RING_EASE = 12;
    /** Blocks before a bridge's end over which the road's core is held at its own grade. */
    static final double BRIDGE_END_HOLD = 8;
    /** A road's deck over the sea past a bridge span's end takes that span's style within this many blocks of it. */
    static final double OFFSHORE_DECK_STYLE = 48;

    /** Distance along road r from arc length s to its nearest bridge span (0 on the span, infinite if it has none). */
    static double spanDistance(Road r, double s) {
        double best = Double.POSITIVE_INFINITY;
        for (double[] sp : r.spans) best = Math.min(best, s < sp[0] ? sp[0] - s : s > sp[1] ? s - sp[1] : 0);
        return best;
    }

    /** Whether road r ends at one of tunnel t's surface mouths. */
    static boolean endsAt(Road r, Tunnel t) {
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

    public void profileAllRoads() { profileWork.profileAllRoads(); }

    public void dumpRoads(java.io.Writer w, int[] box, java.util.function.BiFunction<Integer, Integer, Column> column) throws java.io.IOException { profileWork.dumpRoads(w, box, column); }

    public String describeRoad(Road r) { return profileWork.describeRoad(r); }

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

    double[] corridor(double x, double z, double edge, double h, double blend) { return profileWork.corridor(x, z, edge, h, blend); }

    final Map<Long, Double> smoothCache = new ConcurrentHashMap<>();

    static final double MAX_GRADE = 0.6;
    static final double TOWN_GRADE = 0.25, TOWN_EASE = 120; // gentler grade within ~TOWN_EASE blocks of a town end      // blocks of rise per block along the road (paved roads get half steps)

    static double clamp01(double v) { return Double.isNaN(v) ? 0 : Math.max(0, Math.min(1, v)); }

    /** Arc length at control node i (where the smoothed polyline passes it). */
    static double nodeArc(Road r, int i) {
        for (int j = 0; j < r.pt.length; j++) if (r.pt[j] >= i - 1e-9) return r.ps[j];
        return r.length();
    }

    public Road nearestRoad(double x, double z, double max) { return routeWork.nearestRoad(x, z, max); }

    public double roadDistance(double x, double z, double max) { return routeWork.roadDistance(x, z, max); }

    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ, double margin) { return routeWork.touchesRoad(minX, minZ, maxX, maxZ, margin, true); }

    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ, double margin, boolean pads) { return routeWork.touchesRoad(minX, minZ, maxX, maxZ, margin, pads); }

    /** Rock left above a cavern's roof (blocks under the natural ground). */
    public static final double CAVERN_COVER = 8;
    /** How far below a cave route its cave's floor may lie and still be banked up to it; deeper, the route bridges it. */
    public static final double ROUTE_BANK = 12;
    /** Headroom kept open over the level floor round a cave's structure, its ruins and where its passages come in: the
     *  vanilla-shaped cave around them has no level floor of its own (ShapeFunctions.Bias). */
    public static final double LEVEL_CLEAR = 7;
    public static final double RIVER_BANK = 12, RIVER_BANK_MAX = 64, RIVER_FADE = 10;

    // ------------------------------------------------------------------------------------ parsing

    @SuppressWarnings("unchecked")
    public Places(Landmass lm, List<String> featureLines, JsonObject places, String featuresName, String placesName) {
        this.lm = lm;
        this.tokens = new String[lm.rows * lm.cols];
        this.owner = new Object[lm.rows * lm.cols];
        this.index = new List[lm.rows * lm.cols];
        java.util.Arrays.fill(tokens, ".");

        parseWork.parseFeatures(featureLines, featuresName);
        if (places == null) { indexWork.buildIndex(); return; }

        parseWork.parseTowns(places, placesName);

        parseWork.parseCaverns(places, placesName);

        parseWork.parseRivers(places, placesName);

        parseWork.parseLakes(places, placesName);

        parseWork.parseCaves(places, placesName);
        parseWork.placeRound();

        List<RouteSpec> specs = parseWork.parseRoutes(places, placesName);
        parseWork.parseLandmarks(places, placesName);
        parseWork.parseWaterfalls(places);
        parseWork.parseCraters(places);
        routeWork.sideMouths(specs);
        routeWork.mouthsToLandPads(specs);
        routeWork.snapToLandPads(specs);
        routeWork.mouthLeads(specs);
        routeWork.caveSpurs(specs);
        routeWork.joinRoutes(specs);
        routeWork.sideMouthPaths(specs);
        routeWork.buildForks(places);
        parseWork.parsePorts(places, placesName);
        trailWork.buildTrails();
        indexWork.buildIndex();
        CobbleRegions.LOG.info("[Cobble Regions] {}: {} towns, {} roads, {} cave routes, {} caverns, {}, {} landmarks",
                lm.name, towns.size(), roads.size(), tunnels.size(), caverns.size(), rivers.size() + " rivers, " + lakes.size() + " lakes", landmarks.size());
    }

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

    /** Nudge interior nodes so roads don't run in perfect grid lines. Ends and town/tunnel joins stay put. */
    static final double BEND_MIN = 170, BEND_MAX = 330; // blocks between bends (half a meander wavelength)

    double[][] wobble(double[] nx, double[] nz, List<Object> anchors, int seed) { return routeWork.wobble(nx, nz, anchors, seed); }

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

    volatile List<int[]>[] building;

    void addArea(int[] ref, int c0, int r0, int c1, int r1) { indexWork.addArea(ref, c0, r0, c1, r1); }

    // ------------------------------------------------------------------------------------ queries

    /** Set once, from the world's real RandomState. */
    public void setEstimator(HeightEstimator e) {
        if (this.estimator != null) return;
        this.estimator = e;
        townShape.setPlateBlends();
        // Now the terrain is known: mouths a town or pad pulls deep into a hillside run on to the foot of the slope (before
        // the rivers, which keep off the mouths)
        boolean mouthsMoved = caveWork.placeMouths();
        for (GridCave g : grids) g.settle(this);
        // rivers move onto the low ground nearby, then the lookup index follows them.
        for (River rv : rivers) waterWork.seekValley(rv);
        // Set pieces that need the terrain to be planned (the Mt. Chimney cable car's station pads): added now, before any chunk.
        boolean padsAdded = dev.cobbleregions.gen.SetPieces.planPads(this);
        if (!rivers.isEmpty() || padsAdded || mouthsMoved) indexWork.buildIndex();
    }

    public LandPad addLandPad(String group, double x, double z, double radius, double blend) { return padWork.addLandPad(group, x, z, radius, blend); }

    public void setLandPadHeight(LandPad lp, int y) { padWork.setLandPadHeight(lp, y); }

    public double lakeBankHeight(String name, double x, double z) { return waterWork.lakeBankHeight(name, x, z); }

    /** Natural ground (before CobbleRegions's shaping) at (x, z); 64 before the terrain is known. */
    public int naturalGround(double x, double z) { return estimate(x, z); }

    public double lavaShore(double x, double z, double margin) { return waterWork.lavaShore(x, z, margin); }

    public double[] lakeReach(String name, double x, double z) { return waterWork.lakeReach(name, x, z); }

    public static final double RIVER_WIDEN = 1.6, RIVER_MIN_WIDTH = 12, RIVER_SEEK = 72;

    public boolean covers(double x, double z) { return indexWork.covers(x, z); }

    public String token(double x, double z) { return indexWork.token(x, z); }

    public Object ownerAt(double x, double z) { return indexWork.ownerAt(x, z); }

    public double riverRidges(double x, double z, double natural) { return waterWork.riverRidges(x, z, natural); }

    public boolean riverValleysIndexed() { return waterWork.riverValleysIndexed(); }

    public Column column(int x, int z) { return columnWork.column(x, z); }

    /** The column without its underground chambers (Columns.column): for site checks that read only the surface. */
    public Column surfaceColumn(int x, int z) { return columnWork.column(x, z, true); }

    public int landPadHeight(LandPad lp) { return padWork.landPadHeight(lp); }

    /** Signed distance (blocks, + inside) to the shore of a round lake, whose radius wobbles smoothly with the angle. */
    static double roundInside(Lake lk, double x, double z) {
        double dx = x - lk.cx, dz = z - lk.cz, a = Math.atan2(dz, dx);
        int h = lk.name.hashCode();
        double wob = 1 + 0.11 * Math.sin(3 * a + (h & 7)) + 0.07 * Math.sin(5 * a + ((h >> 3) & 7)) + 0.05 * Math.sin(2 * a + ((h >> 6) & 7));
        return lk.radius * wob - Math.hypot(dx, dz);
    }

    public Lake lakeAt(double x, double z) { return waterWork.lakeAt(x, z); }

    double signedInside(boolean[] member, double x, double z) { return waterWork.signedInside(member, x, z); }

    public int lakeSurfaceAt(double x, double z) { return waterWork.lakeSurfaceAt(x, z); }

    /** How far past a round lake's shore a lake guardian's atlas point may lie and still belong to that lake. */
    static final double GUARDIAN_LAKE_REACH = 160;

    /**
     * The planned lake a lake-guardian structure at (x, z) belongs to: the lake there, else the nearest round lake whose
     * shore is within GUARDIAN_LAKE_REACH (L-02: Verity Cavern's atlas point lies ~65 blocks outside Lake Verity, so it
     * kept its own height, 2 under the lake, and its grass shore stood as a ring in the lake).
     */
    public Lake guardianLake(double x, double z) {
        Lake here = lakeAt(x, z);
        if (here != null) return here;
        Lake best = null; double bd = GUARDIAN_LAKE_REACH;
        for (Lake lk : lakes) {
            if (!(lk.radius > 0)) continue;
            double d = Math.hypot(x - lk.cx, z - lk.cz) - lk.radius;
            if (d < bd) { bd = d; best = lk; }
        }
        return best;
    }

    public double cavernFloor(Cavern cv) { return caveWork.cavernFloor(cv); }

    public double townWeight(Town t, double x, double z) { return townShape.townWeight(t, x, z); }

    public double plateDistance(Town t, double x, double z) { return townShape.plateDistance(t, x, z); }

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

    /** Blocks from (x, z) to a town's mask boxes (its built ground), 0 inside. */
    static double maskDistance(Town t, double x, double z) {
        double d = Double.MAX_VALUE;
        for (int[] b : t.mask) {
            double dx = Math.max(0, Math.max(b[0] - x, x - (b[2] + 1))), dz = Math.max(0, Math.max(b[1] - z, z - (b[3] + 1)));
            d = Math.min(d, Math.hypot(dx, dz));
        }
        return d;
    }

    public void setTownMask(Town t, List<int[]> boxes, boolean fixed) { townShape.setTownMask(t, boxes, fixed); }

    double naturalNear(double x, double z) { return townShape.naturalNear(x, z); }

    public double distanceToTown(Town t, double x, double z) { return townShape.distanceToTown(t, x, z); }

    public double boxOutsideTown(Town t, int minX, int minZ, int maxX, int maxZ) { return townShape.boxOutsideTown(t, minX, minZ, maxX, maxZ); }

    /** {distance, fraction along segment} */
    static double[] project(double ax, double az, double bx, double bz, double x, double z) {
        double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / len2));
        double px = ax + dx * t, pz = az + dz * t;
        return new double[]{Math.hypot(x - px, z - pz), t};
    }

    /** project, for the gen package: {distance from (x, z) to the segment, fraction along it}. */
    public static double[] projectOnto(double ax, double az, double bx, double bz, double x, double z) { return project(ax, az, bx, bz, x, z); }

    // ------------------------------------------------------------------------------------ heights

    /** Natural surface height estimate (before CobbleRegions's shaping), cached. */
    public int surfaceEstimate(double x, double z) { return estimate(x, z); }

    int estimate(double x, double z) {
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

    int seaLevel() { HeightEstimator e = estimator; return e == null ? 63 : e.seaLevel(); }

    public int townHeight(Town t) { return townShape.townHeight(t); }

    /** A route as parsed (tile-centre nodes, before curving), so it can be rebuilt once the routes it joins exist. */
    final class RouteSpec {
        final String name; final double halfWidth; final String surface;
        final List<double[]> nodes; final List<Object> anchors;
        RouteSpec(String name, double halfWidth, String surface, List<double[]> nodes, List<Object> anchors) {
            this.name = name; this.halfWidth = halfWidth; this.surface = surface; this.nodes = nodes; this.anchors = anchors;
        }
        boolean bridge;
        Road build() {
            // L-03: a route goes round a lake's shore, never across it (unless it is a bridge route by design). Its nodes
            // can change after the first avoidLakes (an end run on to a landmark pad across the lake, a join), and the
            // corner rounding and smoothing can pull the curve back into the water: checked on the finished curve.
            if (!bridge && !lakes.isEmpty()) routeWork.avoidLakes(name, nodes, anchors, halfWidth, false);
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
        int lakeEntry(Road r) {
            double clear = LAKE_BANK * 0.5 + halfWidth + 2;
            int n = nodes.size();
            for (int i0 = 0; i0 < r.px.length; i0++) {
                if (waterWork.lakeInside(r.px[i0], r.pz[i0]) <= -(halfWidth + 2)) continue;
                // The stretch in the water, and its deepest point: pushed out sideways from there, the road goes round.
                int i1 = i0, i = i0; double deep = -1e9;
                while (i1 + 1 < r.px.length && waterWork.lakeInside(r.px[i1 + 1], r.pz[i1 + 1]) > -(halfWidth + 2)) i1++;
                for (int j = i0; j <= i1; j++) { double d = waterWork.lakeInside(r.px[j], r.pz[j]); if (d > deep) { deep = d; i = j; } }
                i0 = i1;
                double c = r.pt[i];
                int k = n >= 3 ? (int) Math.floor(c / 2) : (int) Math.floor(c);   // wobble doubles the nodes (n >= 3)
                k = Math.max(0, Math.min(n - 2, k));
                // An end pinned in the lake (a structure in the water): nothing to route round there.
                if (anchors.get(k) != null && waterWork.lakeInside(nodes.get(k)[0], nodes.get(k)[1]) > -clear) continue;
                if (anchors.get(k + 1) != null && waterWork.lakeInside(nodes.get(k + 1)[0], nodes.get(k + 1)[1]) > -clear) continue;
                double tx = r.px[Math.min(r.px.length - 1, i + 1)] - r.px[Math.max(0, i - 1)], tz = r.pz[Math.min(r.px.length - 1, i + 1)] - r.pz[Math.max(0, i - 1)];
                double tl = Math.max(1e-6, Math.hypot(tx, tz));
                double[] best = null;
                for (double off = 8; off <= 480 && best == null; off += 8)
                    for (int sgn = -1; sgn <= 1 && best == null; sgn += 2) {
                        double x = r.px[i] - tz / tl * off * sgn, z = r.pz[i] + tx / tl * off * sgn;
                        if (waterWork.lakeInside(x, z) < -clear - 4) best = new double[]{x, z};
                    }
                if (best == null) return -1;
                nodes.add(k + 1, best); anchors.add(k + 1, LAKESHORE);   // pinned: corner rounding would pull it back in
                CobbleRegions.LOG.debug("[Cobble Regions] {}: curve ran into a lake at {} {}; node added on the shore", name, (int) r.px[i], (int) r.pz[i]);
                return k + 1;
            }
            return -1;
        }

        Road buildCurve() {
            double[] nx = new double[nodes.size()], nz = new double[nodes.size()];
            for (int i = 0; i < nodes.size(); i++) { nx[i] = nodes.get(i)[0]; nz[i] = nodes.get(i)[1]; }
            List<Object> anc = new ArrayList<>(anchors);
            double[][] curved = routeWork.wobble(nx, nz, anc, name.hashCode());
            Road r = new Road(name, halfWidth, surface, curved[0], curved[1], anc.toArray(), polyline(curved[0], curved[1], 6, true));
            r.bridgeRoute = bridge;
            return r;
        }
    }

    public double lakeInside(double x, double z) { return waterWork.lakeInside(x, z); }

    double rawNode(Road r, int i) { return profileWork.rawNode(r, i); }

    public List<String> describeTunnels(double step) { return caveWork.describeTunnels(step); }

    double tunnelFloor(Tunnel t, double s) { return caveWork.tunnelFloor(t, s); }

    /**
     * How far a cave route's floor ramps from a surface mouth down to its covered depth: TUNNEL_RAMP, or longer where the
     * floor has far to fall (a mouth on a summit pad above lower ground), so the grade stays near RAMP_GRADE; at most
     * MAX_RAMP and MAX_RAMP_SHARE of the route. Under the stretched ramp the mouth mound keeps the passage covered.
     */
    // ------------------------------------------------------------------------- natural chambers (C-04)

    /** Vanilla's cheese-cave noise for this world (set with the world's RandomState), or null before it exists. */
    public static volatile NormalNoise cheese;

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

    // ------------------------------------------------------------------------- side caverns (C-04)

    public final List<SideCavern> sideCaverns = new ArrayList<>();

    /** A round cave's small islands (Caves.roundCave): how many, and island i's {x, z, radius}. */
    public static int roundIsles() { return Caves.ROUND_ISLANDS; }
    public static double[] roundIsle(Cavern cv, int i) { return Caves.roundIsle(cv, i); }

    public double sideFloor(SideCavern sc) { return trailWork.sideFloor(sc); }

    double coverGround(double x, double z) { return trailWork.coverGround(x, z); }

    // ------------------------------------------------------------------------- summit cap (P-01)

    volatile List<LandPad> summitPads;

    /** How deep a chasm across a natural route's chamber drops below the route's floor. */
    static final double CHASM_DEPTH = 22;

    double chasm(Tunnel t, double s, double fade) { return trailWork.chasm(t, s, fade); }

    // ------------------------------------------------------------------------- side trails and grottos (C-04)

    public final List<Trail> trails = new ArrayList<>();
    static final double TRAIL_HALF = 2.5, GROTTO_R = 16;

    public boolean nearGrotto(double x, double z, double d) { return trailWork.nearGrotto(x, z, d); }

    public double grottoFloor(Trail tr) { return trailWork.grottoFloor(tr); }

    /** A surface mouth's position and outward direction {x, z, dx, dz} (unit), from its end of the polyline. */
    static double[] mouthDir(Tunnel t, boolean atA) {
        int n = t.px.length - 1;
        double mx = atA ? t.px[0] : t.px[n], mz = atA ? t.pz[0] : t.pz[n];
        double ox = atA ? t.px[0] - t.px[1] : t.px[n] - t.px[n - 1], oz = atA ? t.pz[0] - t.pz[1] : t.pz[n] - t.pz[n - 1];
        double ol = Math.hypot(ox, oz);
        return ol > 0 ? new double[]{mx, mz, ox / ol, oz / ol} : new double[]{mx, mz, 0, 0};
    }

    /** Longest ramp from a surface mouth, as a share of the route and in blocks, and its target grade. */
    static final double MAX_RAMP = 400, MAX_RAMP_SHARE = 0.6, RAMP_GRADE = 0.3;
    /** The level step in front of a cave mouth: reach, fade-out beyond it, and side blend (blocks). */
    static final double MAX_APRON = 12, APRON_FADE = 8, APRON_SIDE = 3;

    /** Cave routes are twice the width (and, see ShapeFunctions.Carve, twice the headroom) the maps give. */
    static final double CAVE_SCALE = 2;
    /** A cave route's floor ramps from the road's level at a surface mouth down to its depth over this many blocks (grade <= 0.25). */
    static final double TUNNEL_RAMP = 130;
    /**
     * The mound over a cave mouth: it covers the ramp (MOUTH_REACH blocks in) with MOUND_COVER blocks over the arch, its
     * sides falling MOUND_SLOPE per block up to MOUND_SIDE blocks beside the passage, its face 1.2 per block in front.
     */
    static final double MOUTH_REACH = TUNNEL_RAMP + 10, MOUND_COVER = 4, MOUND_SIDE = 46, MOUND_SLOPE = 0.6;

    // ------------------------------------------------------------------------------------ helpers

    double cx(int col) { return lm.originX + (double) col * lm.cell + lm.cell / 2.0; }
    double cz(int row) { return lm.originZ + (double) row * lm.cell + lm.cell / 2.0; }
    int col(double x) { return (int) Math.floor((x - lm.originX) / lm.cell); }
    int row(double z) { return (int) Math.floor((z - lm.originZ) / lm.cell); }

    int[] rc(JsonElement e, String where) {
        JsonArray a = e.getAsJsonArray();
        int r = a.get(0).getAsInt() - 1, c = a.get(1).getAsInt() - 1;
        if (r < 0 || c < 0 || r >= lm.rows || c >= lm.cols) throw new IllegalArgumentException(where + ": cell [" + (r + 1) + ", " + (c + 1) + "] is outside the matrix");
        return new int[]{r, c};
    }

    List<int[]> path(JsonObject o, String where) {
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

    static String show(int[] rc) { return "[" + (rc[0] + 1) + ", " + (rc[1] + 1) + "]"; }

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


    // ------------------------------------------------------------------------------------ underground points of interest

    final Map<Tunnel, double[]> tunnelBounds = new ConcurrentHashMap<>();

    public double[] nearestCaveRoute(double x, double z, double max) { return caveWork.nearestCaveRoute(x, z, max); }

    public double caveRouteDistance(double x, double z, double max) { return caveWork.caveRouteDistance(x, z, max); }

    public boolean touchesTunnel(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, double margin) { return caveWork.touchesTunnel(minX, minY, minZ, maxX, maxY, maxZ, margin); }
}
