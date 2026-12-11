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
public final class Columns {
    private final Places host;

    Columns(Places host) { this.host = host; }

    /** Air a cavern pool leaves between its line and the chamber's roof; no pool where the roof is lower. */
    static final double POOL_HEADROOM = 4;

    /**
     * Whether (x, z) lies on the made slope of a levelled pad (a route Pokemon Center's or a landmark's blend ring, not its
     * level disc) or on the flank of a cave mouth's mound (not over its passage): ground whose steep parts should show
     * rock like a natural hillside, not grass laid over the cut (R-07). 0: neither, SLOPE_PAD: a pad's ring or a mouth's
     * mound in rolling land, SLOPE_MOUND: a mouth's mound (over its passage too) in rocky land (Caves.mouthRock), bare
     * rock all over (maintainer, 2026-12-08: grass suits some mounds, not ones in rocky terrain).
     */
    public int artificialSlope(int x, int z) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return 0;
        int kind = 0;
        for (int[] ref : host.index[r * host.lm.cols + c]) {
            switch (ref[0]) {
                case 6 -> {
                    Pad pd = host.pads.get(ref[1]);
                    double d = Math.hypot(x - pd.x, z - pd.z);
                    if (d > pd.radius + 1 && d < pd.radius + PAD_BLEND_MAX) kind = SLOPE_PAD;
                }
                case 7 -> {
                    LandPad lp = host.landPads.get(ref[1]);
                    double d = Double.MAX_VALUE;
                    for (double[] dc : lp.circles) d = Math.min(d, Math.hypot(x - dc[0], z - dc[1]) - dc[2]);
                    if (d > 1 && d < lp.blend) kind = SLOPE_PAD;
                }
                case 8 -> {
                    Tunnel t = host.tunnels.get(ref[1]);
                    int s = ref[2];
                    double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
                    if (p[0] < t.halfWidth + MOUND_SIDE) {
                        double sArc = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1];
                        if (host.caveWork.mouthMound(t, s, p, sArc, x, z) > host.townShape.naturalNear(x, z) + 1) {
                            boolean atA = t.endA == null && (t.endB != null || sArc < t.length() / 2);
                            // bare rock in rocky land; elsewhere grass, rock only on its steep parts (like a pad's ring)
                            if (host.caveWork.mouthRock(t, atA) >= 0.5) return SLOPE_MOUND;
                            kind = SLOPE_PAD;
                        }
                    }
                }
                default -> { }
            }
        }
        return kind;
    }

    /** How far past a bridge's end the road's fill slopes down to the ground under the deck (deckRoad). */
    static final double ABUTMENT = 12;

    /** Blocks along a road within which its segments compete for a column's height, and how fast a farther one's say falls
     *  (slower the further the column lies to the side: inside a bend every segment is about as far). */
    static final double SAY_REACH = 30, SAY_SPREAD = 4;

    /** How far out a round lake's bank stays level where the land beyond falls away (L-09). */
    static final double LAKE_BROW = 18;

    /** Weight of a ridge tunnel's grade in the height of the open road at its mouth: a road segment's own there. */
    static final double BORE_WEIGHT = 1 + 1e-4;

    public static final int SLOPE_PAD = 1, SLOPE_MOUND = 2;

    public Column column(int x, int z) { return column(x, z, false); }

    /**
     * The column, with or without its underground chambers. A route Center's site checks (RoutePads) read only the
     * surface (roads, towns, water, cave routes), and the chamber work under a natural cavern estimates the ground over
     * the whole cavern once (Caves.poolLine): most of the Center planning time on Kanto–Johto (2026-12-08).
     *
     * The work runs in named steps on a {@link Scan} (one per column): gather every place indexed in the cell, settle
     * the roads and decks, decide who shapes the ground, then the cave mouth's mound and apron, the chambers, the
     * summit cap, the shells and the pools. The order of the steps matters: each reads what the ones before it settled.
     */
    public Column column(int x, int z, boolean surfaceOnly) {
        int c = host.col(x), r = host.row(z);
        if (r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols) return Column.NONE;
        List<int[]> refs = host.index[r * host.lm.cols + c];
        if (refs.isEmpty()) return Column.NONE;
        Scan s = new Scan(x, z, surfaceOnly, host.lm.sdfBlocks(host.lm.gu(x), host.lm.gv(z)) < -6);
        deckRoad(s, refs, x, z);
        for (int[] ref : refs) s.gather(ref);
        s.settleRoads();
        s.keepWaterOutOfCities();
        s.shapeGround();
        s.holdBridgeEnds();
        s.coverCaverns();
        s.mound();
        s.apron();
        s.plunge();
        s.craterPool();
        s.halls();
        s.trails();
        s.summitCap();
        if (s.empty()) return Column.NONE;
        s.shells();
        s.pools();
        return s.build();
    }

    /**
     * B-02: under a bridge deck the ground stays natural. The road nearest this column, if its nearest point is on one
     * of its bridge spans, gives no corridor from its other segments here: their shaping (round each segment's end)
     * reached under short decks and filled the planned gap, so a quarter of all bridges stood 1-3 blocks over solid
     * ground. Past a deck's end the road's fill slopes down within ABUTMENT blocks (the bridge's abutment): it used to stop
     * in one face across the road, as wide as the fill, and on a deep valley that was a straight wall up to 20 blocks high
     * and 60 long either side of the bridge (playtest 2026-12-09, Route 5 south of Cerulean).
     */
    private void deckRoad(Scan scan, List<int[]> refs, int x, int z) {
        Road deckRoad = null;
        double nearest = SHOULDER + MAX_BLEND + OUTER_FADE;
        double[] span = null;
        double at = 0;
        for (int[] ref : refs) {
            if (ref[0] != 1) continue;
            Road rd = host.roads.get(ref[1]);
            int s = ref[2];
            double[] p = project(rd.px[s], rd.pz[s], rd.px[s + 1], rd.pz[s + 1], x, z);
            if (p[0] >= nearest) continue;
            double sArc = rd.ps[s] + (rd.ps[s + 1] - rd.ps[s]) * p[1];
            host.profileWork.profile(rd);
            nearest = p[0]; deckRoad = rd; span = rd.spanAt(sArc); at = sArc;
        }
        if (span == null) return;
        scan.deckRoad = deckRoad;
        scan.deckIn = Math.min(at - span[0], span[1] - at);
        scan.deckLen = span[1] - span[0];
    }

    /** One column's work in progress: what each place near it gives, then the ground those settle on. */
    private final class Scan {
        final int x, z;
        final boolean surfaceOnly, offshore;
        Road deckRoad;
        double townRaw = 0;
        double roadW = 0, townW = 0, townH = 0, riverW = 0, riverH = 0, water = Double.NaN;
        double roadEdge = Double.MAX_VALUE, riverEdge = Double.MAX_VALUE, tunnelD = Double.MAX_VALUE, tunnelFloor = 0, tunnelS = 0;
        double moundH = Double.NEGATIVE_INFINITY; // a cave mouth's mound (raises the ground only)
        double moundTop = Double.NEGATIVE_INFINITY;   // the ground a mound raised here (P-14)
        Tunnel moundT = null; boolean moundBehind = false;   // the mound's route, and whether this column is behind its mouth
        double apronW = 0, apronH = 0;             // the level approach in front of a cave mouth (cuts and fills)
        double cavernFloor = 0, cavernTop = 0, roadS = 0, deck = Double.NaN, deckEdge = Double.MAX_VALUE, edgeH = Double.NaN, padW = 0, padH = 0, padCore = 0, landW = 0, landH = 0, landRaw = 0;
        double roadCore = 0, roadAccW = 0, roadAccH = 0, roadGradeH = 0; // road corridors: strongest core weight, height blended over nearby roads; grade (same weights)
        double heldW = 0, heldCore = 0, heldAccW = 0, heldAccH = 0, heldGradeH = 0; // the deck road's own corridor, held back (settleRoads)
        double abutW = 0, abutCore = 0, abutAccW = 0, abutAccH = 0, abutGradeH = 0; // the fill's end slope at a bridge's ends
        double deckIn = 0, deckLen = 0;            // how far inside the deck road's span this column is, and the span's length
        double boreAccW = 0, boreAccH = 0;         // the road's grade in a ridge tunnel, for the open road at its mouth
        // each road segment's say in this column's road height (settleRoads): {road, arc length, distance, weight, height, grade, held}
        final List<double[]> says = new ArrayList<>();
        double boreD = Double.MAX_VALUE, otherD = Double.MAX_VALUE; // distance to a ridge tunnel's line / to the open road
        int bridge = 0;
        Road road = null; Town town = null; Tunnel tunnel = null; Cavern cavern = null; River river = null;
        Tunnel tunnel2 = null; double tunnel2D = Double.MAX_VALUE, tunnel2S = 0;   // a second cave route crossing near this one
        Tunnel bankT = null; double bankD = Double.MAX_VALUE, bankS = 0;   // the nearest cave route, for its banks
        Cavern natCavern = null; double natE = 0;
        Trail trail = null, grotto = null; double trailD = Double.MAX_VALUE, trailU = 0, grottoD = Double.MAX_VALUE;
        SideCavern side = null; double sideE = 0;
        // settled after gathering
        double roadH, roadGrade;          // the blended road corridor's height and grade
        double ringW;                     // how far into the town / pad ring this column is (0 outside, 1 flat)
        double flatW, flatH;              // the shaped ground: its weight and height
        double hallFloor = 0, hallTop = 0, hallOpen = 0, chasmClear = 0, hallClear;
        String hallStyle = null, hallOwner = null;   // hallOwner: the cave route or cavern the chamber belongs to
        double capY;
        double shellTop = Double.NaN;
        Waterfall fall = null;
        Crater crater = null;
        GridCave grid = null;
        double pillarD = Double.NaN, pillarR = Double.NaN, poolTop = Double.NaN;

        Scan(int x, int z, boolean surfaceOnly, boolean offshore) {
            this.x = x; this.z = z; this.surfaceOnly = surfaceOnly; this.offshore = offshore;
        }

        /** One indexed place: ref[0] is its kind (see Places' index), ref[1] its number, ref[2] the segment. */
        void gather(int[] ref) {
            switch (ref[0]) {
                case 0 -> town(ref);
                case 1 -> road(ref);
                case 2 -> tunnel(ref);
                case 13 -> bank(ref);
                case 12 -> sideCavern(ref);
                case 11 -> trail(ref);
                case 8 -> mouthMound(ref);
                case 9 -> mouthApron(ref);
                case 3 -> cavern(ref);
                case 7 -> landPad(ref);
                case 6 -> pad(ref);
                case 5 -> lake(ref);
                case 14 -> fall = host.waterfalls.get(ref[1]);
                case 16 -> {   // where two caves' areas overlap, the nearer
                    GridCave gc = host.grids.get(ref[1]);
                    if (!surfaceOnly && gc.known() && gc != grid && (grid == null || gc.nearness(x, z) > grid.nearness(x, z))) grid = gc;
                }
                case 15 -> crater = host.craters.get(ref[1]);
                default -> river(ref);
            }
        }

        private void town(int[] ref) {
            Town t = host.towns.get(ref[1]);
            double w = host.townShape.townWeight(t, x, z);
            if (w > 0 && w >= townRaw) {
                townRaw = w; town = t;
                int level = host.townShape.townHeight(t);
                if (w >= 0.999) { townW = 1; townH = level; }
                else {
                    // The blend ring is shaped as a height, not a density mix: the ground runs from the natural level to
                    // the town level as the weight rises (at most ~1.5 x relief / blend width per block), and the
                    // town takes full control of the shape a third of the way in, so the mix can't leave a wall.
                    double nat = host.townShape.naturalNear(x, z);
                    townW = Math.min(1, RING_CONTROL * w);
                    townH = nat + (level - nat) * w;
                }
                townH = host.townShape.seaSide(t, x, z, w, townH);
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
                double h = host.profileWork.roadHeightAt(cr, endS) + (host.townShape.townHeight(t) - host.profileWork.roadHeightAt(cr, endS)) * q[1];
                if (edge < roadEdge) { roadEdge = edge; road = cr; edgeH = h; }
                // slopes as wide as a route's for the depth of the cut or fill at the connector's centre line here
                double qx = cs[k][0] + (cs[k][2] - cs[k][0]) * q[1], qz = cs[k][1] + (cs[k][3] - cs[k][1]) * q[1];
                double blend = Math.max(CONNECTOR_BLEND, Math.min(MAX_BLEND, Math.abs(h - host.profileWork.smoothNatural(qx, qz)) * 2));
                double[] cor = edge >= SHOULDER + blend + OUTER_FADE ? null : host.profileWork.corridor(x, z, edge, h, blend);
                if (cor != null) {
                    double k4 = cor[0] * (Math.pow(cor[1], 4) + 1e-4) * reachW;
                    roadAccW += k4; roadAccH += k4 * cor[2]; roadGradeH += k4 * h;
                    roadW = Math.max(roadW, cor[0] * reachW); roadCore = Math.max(roadCore, cor[1] * reachW);
                }
            }
        }

        private void road(int[] ref) {
            Road rd = host.roads.get(ref[1]);
            int s = ref[2];
            double[] p = project(rd.px[s], rd.pz[s], rd.px[s + 1], rd.pz[s + 1], x, z);
            double sArc = rd.ps[s] + (rd.ps[s + 1] - rd.ps[s]) * p[1];
            double edge = p[0] - rd.halfWidthAt(sArc);
            if (edge > SHOULDER + MAX_BLEND + OUTER_FADE) { if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = Double.NaN; } return; }
            double h = host.profileWork.roadHeightAt(rd, sArc);   // first: it works out the profile (and the cut/fill depths marginAt reads)
            int bi = rd.boreAt(sArc);
            if (bi >= 0 && bi < rd.boreTunnels.length) {
                // In a ridge tunnel: no shaping (the hill stays), the passage is carved at the road's grade.
                Tunnel bt = rd.boreTunnels[bi];
                if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = h; }
                if (p[0] < tunnelD) { tunnelD = p[0]; tunnel = bt; tunnelS = sArc - rd.bores[bi][0]; tunnelFloor = surfaceY(h) + 1; }
                if (p[0] < bt.halfWidth + MAX_MARGIN) boreD = Math.min(boreD, p[0]); // the corridor width over the passage
                // The open road just outside takes its height from the segments round it: with the ones in here left out it
                // was the mean of the uphill (or downhill) side only, a 2-3 block step at the mouth of a sloping tunnel.
                if (edge <= SHOULDER) says.add(new double[]{ref[1], sArc, p[0], BORE_WEIGHT, h, h, 2});
                return;
            }
            otherD = Math.min(otherD, p[0]);
            double[] cor = host.profileWork.corridor(x, z, edge, h, host.profileWork.marginAt(rd, sArc), surfaceOnly);
            if (cor == null) { if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = Double.NaN; } return; }
            if (rd.seaGapAt(sArc)) return; // a Surf gap: no road over the open sea
            double[] span = rd.spanAt(sArc);
            if (span == null && offshore) {
                // Never raise land in the sea beside a road. The road itself runs on over the sea on a deck at its
                // grade until it reaches land: a sea bridge's span ends where the shallows come within BRIDGE_DROP
                // of its grade, and the road stopped there over the water, a 4-block drop off the deck's end into
                // the sea (Route 12-15, Skyarrow Bridge). The style is the nearest span's, or wood.
                if (edge <= 2 && surfaceY(h) >= host.seaLevel()) {
                    if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = h; }
                    if (edge < deckEdge) {
                        deckEdge = edge; deck = surfaceY(h); bridge = 1;
                        for (double[] sp : rd.spans) if (sArc - sp[1] < OFFSHORE_DECK_STYLE && sp[0] - sArc < OFFSHORE_DECK_STYLE) bridge = (int) sp[2];
                    }
                }
                return;
            }
            if (edge < roadEdge) { roadEdge = edge; road = rd; roadS = sArc; edgeH = h; }
            if (span != null) {
                // Bridge span: the ground below stays natural, the deck (and its rails) is built at the grade.
                if (edge <= 2 && edge < deckEdge) { deckEdge = edge; deck = surfaceY(h); bridge = (int) span[2]; }
            } else if (rd != deckRoad) {
                // Corridor height, blended over every road segment near here, weighted towards the one whose core is
                // nearest (two routes meeting at different grades slope into each other instead of meeting in a wall).
                double k4 = cor[0] * (Math.pow(cor[1], 4) + 1e-4);
                says.add(new double[]{ref[1], sArc, p[0], k4, cor[2], h, 0});
                roadW = Math.max(roadW, cor[0]); roadCore = Math.max(roadCore, cor[1]);
            } else {
                double k4 = cor[0] * (Math.pow(cor[1], 4) + 1e-4);
                says.add(new double[]{ref[1], sArc, p[0], k4, cor[2], h, 1});
                heldW = Math.max(heldW, cor[0]); heldCore = Math.max(heldCore, cor[1]);
                // the fill's end slope beside and under the deck's first blocks (the abutment)
                double run = Math.min(ABUTMENT, deckLen / 3), keep = 1 - smoothstep(0, run, deckIn);
                if (keep > 0 && !offshore && !surfaceOnly) {
                    double nat = host.estimate(x, z);
                    if (cor[2] > nat) {
                        abutAccW += k4; abutAccH += k4 * (nat + (cor[2] - nat) * keep); abutGradeH += k4 * h;
                        abutW = Math.max(abutW, cor[0]); abutCore = Math.max(abutCore, cor[1]);
                    }
                }
            }
        }

        private void tunnel(int[] ref) {
            Tunnel t = host.tunnels.get(ref[1]);
            int s = ref[2];
            double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
            double sArc = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1];
            if (t.grid != null && t.grid.standsIn(t, sArc)) return;   // C-31
            if (p[0] < tunnelD) {
                // the cave route this one displaces stays known as the second (where two routes cross)
                if (tunnel2 == t) { tunnel2 = null; tunnel2D = Double.MAX_VALUE; }
                if (tunnel != null && tunnel != t && tunnel.cave && tunnelD < tunnel2D) { tunnel2 = tunnel; tunnel2D = tunnelD; tunnel2S = tunnelS; }
                tunnelD = p[0]; tunnel = t;
                tunnelS = sArc;
                tunnelFloor = host.caveWork.tunnelFloor(t, tunnelS);
            } else if (t != tunnel && t.cave && p[0] < tunnel2D) { tunnel2 = t; tunnel2D = p[0]; tunnel2S = sArc; }
        }

        private void bank(int[] ref) {
            Tunnel t = host.tunnels.get(ref[1]);
            int s = ref[2];
            double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
            if (p[0] < bankD) { bankD = p[0]; bankT = t; bankS = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1]; }
        }

        private void sideCavern(int[] ref) {
            SideCavern sc = host.sideCaverns.get(ref[1]);
            double e = sc.radius - Math.hypot(x - sc.cx, z - sc.cz) + 18 * cheese(x * 0.9, 41000, z * 0.9);
            if (e > sideE) { sideE = e; side = sc; }
        }

        private void trail(int[] ref) {
            Trail tr = host.trails.get(ref[1]);
            int k = ref[2];
            if (k < 0) { double g = Math.hypot(x - tr.gx, z - tr.gz); if (g < grottoD) { grottoD = g; grotto = tr; } return; }
            double[] p = project(tr.px[k], tr.pz[k], tr.px[k + 1], tr.pz[k + 1], x, z);
            if (p[0] < trailD) { trailD = p[0]; trail = tr; trailU = (tr.ps[k] + (tr.ps[k + 1] - tr.ps[k]) * p[1]) / tr.ps[tr.ps.length - 1]; }
        }

        private void mouthMound(int[] ref) {
            Tunnel t = host.tunnels.get(ref[1]);
            int s = ref[2];
            double[] p = project(t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], x, z);
            double sArc = t.ps[s] + (t.ps[s + 1] - t.ps[s]) * p[1];
            double h = host.caveWork.mouthMound(t, s, p, sArc, x, z);
            if (h > moundH) {
                moundH = h; moundT = t;
                moundBehind = (t.endA == null && sArc > 0.5 && sArc < t.length() / 2) || (t.endB == null && t.length() - sArc > 0.5 && sArc >= t.length() / 2);
            }
        }

        private void mouthApron(int[] ref) {
            Tunnel t = host.tunnels.get(ref[1]);
            double[] a = host.caveWork.mouthApron(t, ref[2] == 0, x, z);
            if (a != null && a[0] > apronW) { apronW = a[0]; apronH = a[1]; }
        }

        private void cavern(int[] ref) {
            Cavern cv = host.caverns.get(ref[1]);
            double e = host.caveWork.insideCavern(cv, x, z);
            if (e > 0 && cv.natural) { if (e > natE) { natE = e; natCavern = cv; } return; }
            if (e > 0) {
                if (cv.round > 0) {
                    double[] rc = host.caveWork.roundCave(cv, x, z);
                    if (rc == null) return;
                    double top = Math.min(rc[1], host.townShape.naturalNear(x, z) - CAVERN_COVER);
                    if (top < rc[0] + 3) return;
                    cavern = cv; cavernFloor = rc[0]; cavernTop = top;
                    return;
                }
                double cf = host.caveWork.cavernFloor(cv);
                // Rock cover: the cavern's one floor level comes from the ground at its centre, so cells reaching under
                // lower ground would open to the sky (a stone sheet with lanterns over the land north of Saffron).
                // The roof stays CAVERN_COVER blocks under the natural ground; where that leaves no room, no cavern.
                double top = Math.min(cf + cv.height * Math.min(1, Math.sqrt(e / 16.0)), host.townShape.naturalNear(x, z) - CAVERN_COVER);
                if (top < cf + 4) return;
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

        private void landPad(int[] ref) {
            LandPad lp = host.landPads.get(ref[1]);
            double d = Double.MAX_VALUE;
            for (double[] dc : lp.circles) d = Math.min(d, Math.hypot(x - dc[0], z - dc[1]) - dc[2]);
            double w = d <= 0 ? 1 : 1 - smoothstep(0, lp.blend * padEdge(x, z), d);
            if (w > landRaw) {   // a height blend (like a town's ring), not a density mix: no wall at its edge
                landRaw = w;
                double lv = host.padWork.landPadHeight(lp);
                if (w >= 0.999) { landW = 1; landH = lv; }
                else { double nat = host.townShape.naturalNear(x, z); landW = Math.min(1, padControl() * w); landH = nat + (lv - nat) * w; }
            }
        }

        private void pad(int[] ref) {
            Pad pd = host.pads.get(ref[1]);
            double d = Math.hypot(x - pd.x, z - pd.z);
            if (d > pd.radius + PAD_BLEND_MAX || NO_PADS.get()) return;
            double lv = host.padWork.padLevel(pd);
            // the blend widens with the height difference (1 in 2), so a pad cut into a slope has no cliff ring
            double bl = d <= pd.radius ? PAD_BLEND : Math.max(PAD_BLEND, Math.min(PAD_BLEND_MAX, Math.abs(host.townShape.naturalNear(x, z) - lv) * 2));
            double w = d <= pd.radius ? 1 : 1 - smoothstep(pd.radius, pd.radius + bl * padEdge(x, z), d);
            if (w > padCore) {   // height blend from the pad level out to the natural ground
                padCore = w;
                if (w >= 0.999) { padW = 1; padH = lv; }
                else { double nat = host.townShape.naturalNear(x, z); padW = Math.min(1, padControl() * w); padH = nat + (lv - nat) * w; }
            }
        }

        private void lake(int[] ref) {
            if (offshore) return; // never shape lake banks out in the sea
            Lake lk = host.lakes.get(ref[1]);
            double e = lk.radius > 0 ? roundInside(lk, x, z) : host.waterWork.signedInside(lk.member, x, z); // + inside, - outside (blocks)
            if (lk.radius > 0 && e < 0) {
                // Round lake shore: from just above the water up (or down) to the natural ground here, at 1 in
                // LAKE_SLOPE, then fading into the terrain: no flat rim ring and no wall where the ground is high.
                // The slope runs to the natural ground at this very column (not one height per angle sampled at
                // the shore): where the land keeps rising behind the shore (a crater, a mountain flank) the bank
                // meets it at the bank's outer edge instead of leaving a wall at the fade (seed 1: 130 high).
                double level = host.waterWork.lakeLevel(lk), d = -e, nat = host.townShape.naturalNear(x, z);
                double bankW = Math.max(lk.bank, Math.min(LAKE_BANK_MAX, Math.abs(nat - level - 1) * LAKE_SLOPE));
                // L-09: where the land falls away below the water (a gully, a valley head by the shore) the bank stays level a
                // way out before it goes down, wide enough to walk round the lake and never a drop at the water's edge.
                boolean falls = nat < level;
                if (falls) bankW = Math.min(LAKE_BANK_MAX, Math.max(LAKE_BROW * 3, LAKE_BROW + (level - nat) * LAKE_SLOPE));
                double w = d <= bankW ? 1 : 1 - smoothstep(bankW, bankW + LAKE_FADE, d);
                if (w > 0 && w >= riverW) {
                    riverW = w;
                    riverH = level + 1 + (nat - level - 1) * smoothstep(falls ? LAKE_BROW * Math.min(1, (level - nat) / 8) : 0, bankW, d);
                    if (d < 4) riverH = Math.max(riverH, level + 1);   // a low lip holds the water where the ground falls away
                }
                return;
            }
            double w = e >= 0 ? 1 : 1 - smoothstep(0, lk.bank, -e);
            if (w > 0 && w >= riverW) {
                double level = host.waterWork.lakeLevel(lk);
                riverW = w;
                // Basin deepening away from the shore; low banks just above the water outside it.
                riverH = e >= 0 ? level + 1 - Water.basinDepth(lk, e, x, z) : level + 2;
                if (e >= 0) water = level;
            }
        }

        private void river(int[] ref) {
            if (offshore) return; // a river's banks never reach out into the sea (its mouth is open water anyway)
            River rv = host.rivers.get(ref[1]);
            int s = ref[2];
            double[] p = project(rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], x, z);
            double d = p[0];
            double hw = riverHalfWidth(rv, s, p[1]);
            double edge = d - hw;
            if (edge < riverEdge) {
                riverEdge = edge; river = rv;
                double level = host.waterWork.riverLevel(rv, rv.pt[s] + (rv.pt[s + 1] - rv.pt[s]) * p[1]);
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
                        riverH = Math.min(host.townShape.naturalNear(x, z), level - depth);
                        water = w >= 0.5 ? level : Double.NaN;
                    }
                }
            }
        }

        /**
         * The road heights here, each segment counting the less the further along the road it lies from this column's
         * nearest point on it (within SAY_REACH; the other leg of a bend keeps its full say, so no wall rises between two
         * legs). Counted alike, the segments within ~9 blocks gave the road's mean height there; at an end, where the road
         * has only one side, that mean lay 2-3 blocks under (or over) the end: a 2-block jump into every cave mouth and ridge
         * tunnel (C-20, C-23).
         */
        private void weighSays() {
            for (double[] a : says) {
                double near = a[2];
                for (double[] b : says) if (b[0] == a[0] && Math.abs(b[1] - a[1]) < SAY_REACH && b[2] < near) near = b[2];
                double w = a[3] * Math.exp(-Math.min(30, (a[2] * a[2] - near * near) / (SAY_SPREAD + near * near / 8)));
                if (a[6] == 2) { boreAccW += w; boreAccH += w * a[4]; }
                else if (a[6] == 1) { heldAccW += w; heldAccH += w * a[4]; heldGradeH += w * a[5]; }
                else { roadAccW += w; roadAccH += w * a[4]; roadGradeH += w * a[5]; }
            }
        }

        /** The road corridor's blended height and grade, and which of a pad, a deck or a water crossing holds the road. */
        void settleRoads() {
            weighSays();
            // A roadside Pokemon Center pad is flat at the road's grade by the pad; on the road itself the road's own grade wins.
            // Over a ridge tunnel the hill stays: no other segment of the road may shape the ground above the passage.
            // The deck road's held-back corridor still shapes a column on its road that gets no deck after all (another road
            // nearer at about the deck's height takes the column, below): left out, that column would have no ground at all.
            if (heldAccW > 0) {
                boolean deckGone = !Double.isNaN(deck) && roadEdge < deckEdge - 0.01 && (Double.isNaN(edgeH) || deck - surfaceY(edgeH) < 5);
                if (deckGone || (Double.isNaN(deck) && roadEdge <= 2)) {
                    roadAccW += heldAccW; roadAccH += heldAccH; roadGradeH += heldGradeH;
                    roadW = Math.max(roadW, heldW); roadCore = Math.max(roadCore, heldCore);
                    abutAccW = 0;
                }
            }
            if (abutAccW > 0) {
                roadAccW += abutAccW; roadAccH += abutAccH; roadGradeH += abutGradeH;
                roadW = Math.max(roadW, abutW); roadCore = Math.max(roadCore, abutCore);
            }
            if (boreAccW > 0 && roadAccW > 0 && boreD >= otherD) { roadAccW += boreAccW; roadAccH += boreAccH; roadGradeH += boreAccH; }
            if (boreD < otherD) { roadW = 0; roadCore = 0; roadAccW = 0; } // nearer the passage than any open stretch
            roadH = roadAccW > 0 ? roadAccH / roadAccW : 0;
            roadGrade = roadAccW > 0 ? roadGradeH / roadAccW : 0;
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
        }

        /**
         * Rivers and lakes keep out of big cities: no water within CITY_WATER_GAP of a city build's levelled ground, and
         * within CITY_WATER_CLAMP only below the city's level (a river beside Saffron stood above the build and poured down
         * a tower's face). There the river simply ends; its channel is left to the natural ground.
         */
        void keepWaterOutOfCities() {
            if (riverW > 0) {
                for (Town t : host.towns) {
                    if (t.city == null || !t.fixedMask || t.mask == null) continue;
                    double d = maskDistance(t, x, z);
                    if (d >= CITY_WATER_CLAMP) continue;
                    if (d < CITY_WATER_GAP || (!Double.isNaN(water) && water > host.townShape.townHeight(t) - 3)) { water = Double.NaN; riverW = 0; break; }
                }
            }
        }

        /**
         * Who shapes the ground. Each shaper holds its own level in its core: a town's built ground, then a river or lake
         * (its water and channel; roads bridge it), then a road's surface. Outside the cores the levels are blended,
         * weighted by weight^4 (the strongest dominates, but two shapers meeting at different heights slope into each
         * other across their blend rings instead of switching over in a wall).
         * A landmark pad shapes the ground like a town (they don't overlap): flat in its core, blending out around it.
         */
        void shapeGround() {
            boolean landWins = landW > townW;
            if (landWins) { townW = landW; townH = landH; town = null; if (landRaw >= 0.999) townRaw = 1; }
            ringW = landWins ? landRaw : townRaw;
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
                roadInRing();
            } else if (roadCore >= 0.999) {   // the road and its shoulder
                flatW = 1; flatH = roadH;
            } else {
                double a = Math.pow(townW, 4), b = Math.pow(riverW, 4), cw = Math.pow(roadW, 4), sum = a + b + cw;
                flatW = Math.max(townW, Math.max(riverW, roadW));
                flatH = sum <= 0 ? 0 : (a * townH + b * riverH + cw * roadH) / sum;
            }
        }

        /**
         * A route in a town's (or city's, or landmark pad's) blend ring. The road runs from its own grade (at the ring's
         * outer edge) down or up to the ring's surface (where the ring is flat), and its cut or fill slopes into the
         * ring's surface, not into the natural ground the ring is leaving. Blending the two as rivals left walls beside
         * the road at every city exit on a hillside: the road held its profile (Saffron's Route 7 ran 15 blocks above
         * the ring) while its corridor's sides stood at the natural height.
         */
        private void roadInRing() {
            // Towards a cave mouth the road's own grade wins over the ring: the ring blends into the natural ground, and
            // a mouth on the hillside beside a town (Hearthome's 207-208 entrance) had the road pulled 12 blocks above
            // its floor, up a ramp into the passage.
            double ringUse = ringW;
            // Towards a bridge likewise: the deck's ends are at the road's grade, and the ring pulled the road beside a
            // bridge leaving Hearthome (Route 209) 7 blocks under the deck's end, which stood as a wall off the road.
            // (Over a shorter reach: the ring still has to bring the road down to the town's core between the two, and over
            // 32 blocks the road stood 5 blocks above Hearthome's core at its edge.)
            if (road != null) {
                double dm = host.profileWork.mouthDistance(road, roadS), db = spanDistance(road, roadS);
                if (dm < MOUTH_RING_EASE) ringUse *= smoothstep(0, MOUTH_RING_EASE, dm);
                if (db < BRIDGE_RING_EASE) ringUse *= smoothstep(0, BRIDGE_RING_EASE, db);
            }
            double grade = roadGrade + (townH - roadGrade) * ringUse;
            // Never pulled below both the town's level and its own grade: in the ring's outer part its surface is the natural
            // ground, and where that dips (a dry valley between Veilstone and Turnback Cave's mouth) the road followed it
            // into a 14-block trench and climbed out again. It crosses such a dip at its grade, on a fill.
            if (town != null) grade = Math.max(grade, Math.min(roadGrade, host.townShape.townHeight(town)) - 1);
            // Never pulled under the water by a waterside town's shelf (2 under the water, seaSide): the road dropped to
            // the waterline and was painted as planks on the water, 2-3 blocks below the banks (Floaroma, Route 205).
            grade = Math.max(grade, host.seaLevel() + 1);
            flatW = Math.max(townW, roadW);
            flatH = townH + (grade - townH) * roadCore;
        }

        /**
         * Up to a bridge's end the road's core is at that road's own grade, which is where the deck's end is. Blended with
         * the roads round it (a switchback's lower leg, a town ring) it stayed 2-3 blocks under the deck's end (Route 209
         * leaving Hearthome), a step up onto the bridge.
         */
        void holdBridgeEnds() {
            if (road != null && Double.isNaN(deck) && Double.isNaN(water) && roadEdge < SHOULDER + 6 && townRaw < 0.999 && flatW > 0) {
                double ds = spanDistance(road, roadS);
                if (ds < BRIDGE_END_HOLD * 2) {
                    double hold = (1 - smoothstep(BRIDGE_END_HOLD, BRIDGE_END_HOLD * 2, ds)) * (1 - smoothstep(SHOULDER, SHOULDER + 6, roadEdge));
                    flatH += (host.profileWork.roadHeightAt(road, roadS) - flatH) * hold;
                }
            }
            if (!Double.isNaN(deck) && flatW <= 0) flatH = deck + 1;
        }

        /** A built cavern's roof under the shaped ground, and water that would stand above a town's ground. */
        void coverCaverns() {
            // The rock cover over a cavern counts from the shaped ground too: where a town, city or road lowers the land, the
            // cavern's roof stays CAVERN_COVER under it (the Routes 5-6 underground path opened a hole by Saffron's lane).
            if (cavern != null && flatW > 0.3) {
                cavernTop = Math.min(cavernTop, flatH - CAVERN_COVER);
                if (cavernTop < cavernFloor + 4) { cavern = null; cavernFloor = 0; cavernTop = 0; }
            }
            // A river or lake whose water stands above a town's level ground in the town's blend ring would hang there as a
            // wall of water: the town wins, the water stops short of it.
            if (!Double.isNaN(water) && townW > 0.3 && water > townH + 1) water = Double.NaN;
        }

        /** A cave mouth's mound over the shaped ground. */
        void mound() {
            if (moundH > Double.NEGATIVE_INFINITY && Double.isNaN(water)) {
                // A cave mouth's mound: only ever raises the ground (in mountains the mountainside is the mound), never over the
                // road's own surface, so the route runs straight in through the arch the tunnel carves in its front.
                double base = flatW > 0 ? flatH * flatW + host.townShape.naturalNear(x, z) * (1 - flatW) : host.townShape.naturalNear(x, z);
                double keep = roadEdge <= 0 ? 0 : 1 - roadCore * 0.85;
                // Behind the mouth, a road that ends there doesn't shape the hill: its corridor reached past its end over the
                // passage and lowered the mound, and Wayward Cave's first 15 blocks lay open to the sky.
                if (moundBehind && road != null && host.profileWork.mouthDistance(road, roadS) < 1 && endsAt(road, moundT)) keep = 1;
                // a town's levelled ground (its core) is never raised by a mound
                if (town != null && townRaw >= 0.999) keep = 0;
                if (moundH > base && keep > 0) { flatH = base + (moundH - base) * keep; flatW = 1; moundTop = flatH; }
            }
        }

        /** The level approach in front of a cave mouth. */
        void apron() {
            // The approach fades out into a town's ring instead of stopping at its core in a wall (9 blocks at Hearthome).
            if (town != null) apronW *= 1 - Math.max(0, Math.min(1, townRaw));
            apronW *= 1 - roadCore;   // nor does it ever cut into a route beside it
            if (apronW > 0 && Double.isNaN(water) && !(town != null && townRaw >= 0.999) && roadCore < 0.999) {
                // In front of a cave mouth the ground is levelled to the mouth's floor (cut through a bump, filled over a dip),
                // so the mouth always opens onto walkable ground (playtest 2026-12-01: mouths blocked by the slope in front).
                double base = flatW > 0 ? flatH * flatW + host.townShape.naturalNear(x, z) * (1 - flatW) : host.townShape.naturalNear(x, z);
                flatH = base + (apronH - base) * apronW; flatW = Math.max(flatW, apronW);
            }
        }

        /** A great waterfall's stream through its shelf, and the cove of the sea under its cliff (P-20). */
        void plunge() {
            if (fall == null) return;
            if (fall.stream(x, z)) {
                flatW = 1; flatH = fall.water() + 1 - Waterfall.DEEP; water = fall.water();
                return;
            }
            double w = fall.cove(x, z);
            if (w <= 0) return;
            double nat = host.townShape.naturalNear(x, z), base = flatW > 0 ? flatH * flatW + nat * (1 - flatW) : nat;
            flatH = base + (fall.bed(host.seaLevel()) - base) * w;
            flatW = Math.max(flatW, w);
            if (flatH < host.seaLevel() - 1) water = host.seaLevel() - 1;
        }

        /** The pool in a crater: its own ground, under the sea's water. */
        void craterPool() {
            if (crater == null || !crater.inPool(x, z)) return;
            flatW = 1; flatH = crater.ground(x, z); water = host.seaLevel() - 1;
        }

        /** The chamber of a natural cavern or side cavern here, and a cave route's banks in its floor. */
        void halls() {
            if (natCavern != null && !surfaceOnly) {
                double[] hv = host.caveWork.cavernHall(natCavern, natE, x, z, flatW > 0.3 ? flatH : Double.NaN);
                if (hv != null && (hallStyle == null || hv[2] > hallOpen)) { hallFloor = hv[0]; hallTop = hv[1]; hallOpen = hv[2]; hallStyle = natCavern.style; hallOwner = natCavern.name; chasmClear = hv[3]; }
            }
            if (side != null && !surfaceOnly) {
                double[] hv = host.trailWork.sideHall(side, sideE, x, z, flatW > 0.3 ? flatH : Double.NaN);
                if (hv != null && (hallStyle == null || hv[2] > hallOpen)) { hallFloor = hv[0]; hallTop = hv[1]; hallOpen = hv[2]; hallStyle = side.style; hallOwner = side.passage.tunnel.name; chasmClear = hv[3]; }
            }
            if (bankT != null && hallStyle != null && chasmClear <= 0) {
                // The cave route lies in the floor, not on a deck over it (maintainer: "they float above the cave floor, a
                // massive winding unsupported bridge ... They should be embedded into the floor of the caves, not floating
                // above, though bridges over uneven parts are great"). The floor comes up to the route's floor, or down to it,
                // sloping 1 in 1 away from the route's edge; where it lies more than ROUTE_BANK below, the route stays a bridge.
                double tf = Math.floor(host.caveWork.tunnelFloor(bankT, bankS)), out = Math.max(0, bankD - bankT.halfWidth);
                if (hallFloor < tf && tf - hallFloor <= ROUTE_BANK) hallFloor = Math.max(hallFloor, tf - out);
                else if (hallFloor > tf) hallFloor = Math.min(hallFloor, tf + out);
            }
            hallClear = chasmClear;
        }

        /** A side trail and its grotto open whatever rock stands in their way, at their own floor. */
        void trails() {
            if (trail != null && trailD < trail.half || grotto != null && grottoD < GROTTO_R) {
                // 4 more blocks of rock than a chamber keeps: Mt. Moon's first grotto came out 3 under the real ground
                double cap = host.trailWork.coverGround(x, z) - CAVERN_COVER - 4;
                if (flatW > 0.3) cap = Math.min(cap, flatH - CAVERN_COVER - 4);
                if (trail != null && trailD < trail.half) {
                    double tf = host.trailWork.trailFloor(trail, trailU);
                    double tr = trailD / trail.half;   // a side cavern's passage is arched like a small cave route
                    double head = trail.half > TRAIL_HALF ? 5 + 3 * Math.sqrt(1 - tr * tr) : 6 + 2 * cheese(x, 35000, z);
                    double top = Math.min(cap, Math.max(hallStyle != null ? hallTop : 0, tf + head));
                    if (top >= tf + 4) {
                        hallFloor = tf; hallTop = top; hallOpen = Math.max(hallStyle != null ? hallOpen : 0, 0.8);
                        hallClear = Math.min(trail.half > TRAIL_HALF ? head : 5, top - tf); hallStyle = trail.style; hallOwner = trail.owner();
                    }
                }
                if (grotto != null && grottoD < GROTTO_R) {
                    double gf = host.trailWork.trailFloor(grotto, 1), gr = grottoD / GROTTO_R;
                    double dome = Math.min(cap, gf + 6 + 14 * Math.sqrt(1 - gr * gr) + 2 * cheese(x, 33000, z));
                    if (dome >= gf + 5) {
                        hallTop = Math.max(hallStyle != null && hallFloor <= gf + 2 ? hallTop : 0, dome); hallFloor = gf;
                        hallOpen = Math.max(hallStyle != null ? hallOpen : 0, 1 - gr);
                        hallClear = Math.max(hallClear, gr < 0.75 ? dome - gf - 1 : 0); hallStyle = grotto.style; hallOwner = grotto.owner();
                    }
                }
            }
        }

        /** A summit's plateau cap. */
        void summitCap() {
            capY = host.trailWork.summitCap(x, z);
            // P-14: a summit's plateau cap never shaves a cave mouth's mound: cut flat at the cap, Mt. Coronet's north entrance
            // at Spear Pillar lost its roof and lay open as a straight-walled trench in the plateau. The mound stands over it.
            if (!Double.isNaN(capY) && moundTop > capY) capY = Math.ceil(moundTop) + 1;
        }

        /** Nothing here shapes, carves or caps the column. */
        boolean empty() {
            return flatW <= 0 && tunnel == null && road == null && cavern == null && hallStyle == null && Double.isNaN(capY) && grid == null;
        }

        /**
         * C-09: the shells round a cave (roof, floor deck) only keep rock that lies under the ground: under the lowest
         * ground nearby (coverGround) and under a road or town level here. Forced solid above it, the roof stood out of a
         * hillside as a lid of earth over a road beside it (Underground Path 5-6) and as a built roof with open sides
         * where Mt. Silver's entrance passage ran along a valley's flank.
         */
        void shells() {
            if (tunnel != null && tunnel.cave || cavern != null || hallStyle != null) {
                shellTop = host.trailWork.coverGround(x, z) - 1;
                if (flatW > 0.3) shellTop = Math.min(shellTop, flatH - 2);
            }
        }

        /** P-11: a pillar of the cavern's own, where its chamber (not a trail or grotto through it) is the hall here; and its pools. */
        void pools() {
            if (natCavern != null && !surfaceOnly && hallStyle != null && natCavern.name.equals(hallOwner) && hallClear <= 0) {
                double[] pl = host.caveWork.pillarAt(natCavern, x, z);
                if (pl != null) { pillarD = pl[0]; pillarR = pl[1]; }
                // Pools (maintainer 2026-12-07: "the low spots of the big cave floors fill with water"): where the chamber's
                // rolling floor dips below its pool line (Caves.poolLine), water (lava in a volcanic cave) stands at that
                // line. The rim is the floor round the dip; a route's floor is banked up beside it (ROUTE_BANK) or crosses on a
                // bridge, so no cave route runs through the water.
                double w = host.caveWork.poolLine(natCavern);
                // A side trail or cave route running at or under the line through a dip gets a shore: the floor beside it
                // comes up to just over the water and slopes back down 1 in 1, so the pool lies off the path (no straight
                // walls of rock holding the water back along it).
                double near = Double.MAX_VALUE;
                if (trail != null && host.trailWork.trailFloor(trail, trailU) <= w + 2) near = trailD - trail.half;
                if (bankT != null && host.caveWork.tunnelFloor(bankT, bankS) <= w + 2) near = Math.min(near, bankD - bankT.halfWidth);
                if (near < Caves.POOL_SHORE) hallFloor = Math.max(hallFloor, w + 1 - Math.max(0, near - 3));
                boolean routeLow = tunnel != null && tunnelD < tunnel.halfWidth + Caves.POOL_ROUTE_CLEAR && tunnelFloor <= w + 2;
                // and only under the roof: where an open cavern dips under a valley (Caves.cavernHall) its roof falls below the
                // line, and the painter filled the air over the ground up to it (an ice sheet 8 deep over Mt. Silver's valley)
                if (natCavern.tiles >= Caves.PILLAR_MIN_TILES && hallFloor <= w - 1 && w <= hallTop - POOL_HEADROOM && !routeLow) poolTop = w;
            }
        }

        Column build() {
            boolean crossing = tunnel2 != null && tunnel != null && tunnel.cave && tunnel2D < tunnel2.halfWidth + 8;
            return new Column(flatW, flatH, roadEdge, road, townW > 0 ? town : null, tunnelD, tunnelFloor, tunnelS, tunnel,
                    cavern, cavernFloor, cavernTop, river, water, roadS, deck, bridge, Double.isNaN(deck) ? Double.MAX_VALUE : Math.min(deckEdge, roadEdge),
                    hallStyle, hallFloor, hallTop, hallOpen, hallClear, capY, hallOwner,
                    crossing ? tunnel2 : null, tunnel2D,
                    crossing ? host.caveWork.tunnelFloor(tunnel2, tunnel2S) : Double.NaN,
                    shellTop, pillarD, pillarR, poolTop, grid);
        }
    }
}
