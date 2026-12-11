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

import static dev.cobbleregions.world.Places.*;

/** Part of {@link Places}: see the class comment there. */
public final class PlaceIndex {
    private final Places host;

    PlaceIndex(Places host) { this.host = host; }

    @SuppressWarnings("unchecked")
    void buildIndex() {
        // Built into fresh lists and swapped in cell by cell at the end, so a rebuild (rivers moved once the terrain is
        // known) never shows a reader a half-built cell.
        List<int[]>[] fresh = new List[host.index.length];
        for (int i = 0; i < fresh.length; i++) fresh[i] = new ArrayList<>(0);
        host.building = fresh;
        try { buildInto(); } finally { host.building = null; }
        for (int i = 0; i < host.index.length; i++) host.index[i] = fresh[i];
    }

    void buildInto() {
        List<int[]>[] index = host.building;
        for (int ti = 0; ti < host.towns.size(); ti++) {
            Town t = host.towns.get(ti);
            if (t.onWater) continue; // floating village: the sea stays as it is
            // Far enough to cover the town's connectors (route end -> street, shaped like a corridor) too: a route ending a
            // tile out from the town has its connector's corridor reaching a tile and a half further. With one tile, the
            // corridor stopped dead at a tile edge north of Vermilion: a straight 10-block wall across Route 6.
            int reach = (int) Math.ceil(Math.max(Math.max(TOWN_BLEND, MASK_BLEND_MAX + MASK_MARGIN), 1.5 * host.lm.cell + MAX_MARGIN) / host.lm.cell);
            for (int[] c : t.cells) addArea(new int[]{0, ti, -1}, c[1] - reach, c[0] - reach, c[1] + reach, c[0] + reach);
        }
        for (int ri = 0; ri < host.roads.size(); ri++) {
            Road r = host.roads.get(ri);
            double m = r.halfWidth + MAX_MARGIN + 2;
            for (int s = 0; s < r.px.length - 1; s++) addSegment(new int[]{1, ri, s}, r.px[s], r.pz[s], r.px[s + 1], r.pz[s + 1], m);
        }
        for (int ti = 0; ti < host.tunnels.size(); ti++) {
            Tunnel t = host.tunnels.get(ti);
            for (int s = 0; s < t.px.length - 1; s++) addSegment(new int[]{2, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + 2);
            if (t.cave) for (int s = 0; s < t.px.length - 1; s++) { // the mouth mound over each surface end's ramp
                double reach = Math.max(MOUTH_REACH, Math.min(MAX_RAMP, t.length() * MAX_RAMP_SHARE) + 10);
                boolean nearA = t.endA == null && t.ps[s] < reach, nearB = t.endB == null && t.length() - t.ps[s + 1] < reach;
                if (nearA || nearB) addSegment(new int[]{8, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + MOUND_SIDE);
            }
            if (t.cave) for (int s = 0; s < t.px.length - 1; s++)   // the cave floor banked up to the route (ROUTE_BANK)
                addSegment(new int[]{13, ti, s}, t.px[s], t.pz[s], t.px[s + 1], t.pz[s + 1], t.halfWidth + ROUTE_BANK + 1);
            if (t.cave) for (int end = 0; end < 2; end++) {   // the level approach in front of each surface mouth
                if ((end == 0 ? t.endA : t.endB) != null) continue;
                double[] m = mouthDir(t, end == 0);
                addSegment(new int[]{9, ti, end}, m[0], m[1], m[0] + m[2] * (MAX_APRON + APRON_FADE), m[1] + m[3] * (MAX_APRON + APRON_FADE),
                        t.halfWidth + APRON_SIDE);
            }
        }
        for (int ri = 0; ri < host.trails.size(); ri++) {   // side trails off natural caves, and the grotto at each one's end
            Trail tr = host.trails.get(ri);
            for (int k = 0; k < tr.px.length - 1; k++) addSegment(new int[]{11, ri, k}, tr.px[k], tr.pz[k], tr.px[k + 1], tr.pz[k + 1], tr.half + 2);
            if (tr.grotto) addSegment(new int[]{11, ri, -1}, tr.gx, tr.gz, tr.gx, tr.gz, GROTTO_R + 2);
        }
        for (int si = 0; si < host.sideCaverns.size(); si++) {   // side caverns off long cave routes
            SideCavern sc = host.sideCaverns.get(si);
            addSegment(new int[]{12, si, 0}, sc.cx, sc.cz, sc.cx, sc.cz, sc.radius + 20);
        }
        for (int ci = 0; ci < host.caverns.size(); ci++) {
            Cavern cv = host.caverns.get(ci);
            for (int i = 0; i < cv.member.length; i++) if (cv.member[i]) index[i].add(new int[]{3, ci, -1});
        }
        for (int li = 0; li < host.lakes.size(); li++) {
            Lake lk = host.lakes.get(li);
            if (lk.radius > 0) {
                // a round lake's shaping reaches its whole wobbly circle (up to 1.25 x the radius) plus the widest bank and
                // fade: indexing only around its member cells cut the bank off at a tile edge (a straight wall on some seeds)
                double m = lk.radius * 1.25 + LAKE_BANK_MAX + LAKE_FADE + 2;
                addArea(new int[]{5, li, -1}, host.col(lk.cx - m), host.row(lk.cz - m), host.col(lk.cx + m), host.row(lk.cz + m));
                continue;
            }
            int reach = (int) Math.ceil(lk.bank / host.lm.cell);
            for (int i = 0; i < lk.member.length; i++) if (lk.member[i]) {
                int r = i / host.lm.cols, c = i % host.lm.cols;
                addArea(new int[]{5, li, -1}, c - reach, r - reach, c + reach, r + reach);
            }
        }
        for (int wi = 0; wi < host.waterfalls.size(); wi++) {
            Waterfall w = host.waterfalls.get(wi);
            double m = Waterfall.REACH;
            addArea(new int[]{14, wi, -1}, host.col(w.x() - m), host.row(w.z() - m), host.col(w.x() + m), host.row(w.z() + m));
        }
        for (int ci = 0; ci < host.craters.size(); ci++) {
            Crater c = host.craters.get(ci);
            double m = c.pool() + 8;
            addArea(new int[]{15, ci, -1}, host.col(c.px() - m), host.row(c.pz() - m), host.col(c.px() + m), host.row(c.pz() + m));
        }
        for (int gi = 0; gi < host.grids.size(); gi++) {
            GridCave c = host.grids.get(gi);
            for (Tunnel t : host.tunnels) if (t.grid == c) {   // and the ground round it and its passages
                int[] a = GridCave.area(t);
                addArea(new int[]{16, gi, -1}, host.col(a[0]), host.row(a[1]), host.col(a[2]), host.row(a[3]));
            }
        }
        for (int pi = 0; pi < host.landPads.size(); pi++) {
            LandPad lp = host.landPads.get(pi);
            for (double[] c : lp.circles) {
                double m = c[2] + lp.blend + 2;
                addArea(new int[]{7, pi, -1}, host.col(c[0] - m), host.row(c[1] - m), host.col(c[0] + m), host.row(c[1] + m));
            }
        }
        for (int ri = 0; ri < host.rivers.size(); ri++) {
            River rv = host.rivers.get(ri);
            double m = rv.halfWidth * RIVER_WIDTH_MAX + RIVER_BANK_MAX + RIVER_FADE + 2 + (host.estimator == null ? RIVER_SEEK : 0);
            for (int s = rv.first; s < rv.lastSeg(); s++) addSegment(new int[]{4, ri, s}, rv.px[s], rv.pz[s], rv.px[s + 1], rv.pz[s + 1], m);
        }
        for (int i = 0; i < host.pads.size(); i++) {   // route Pokemon Center pads (a rebuild kept losing them)
            Pad pd = host.pads.get(i);
            double m = PAD_RADIUS + PAD_BLEND_MAX + 2;
            addArea(new int[]{6, i, -1}, host.col(pd.x - m), host.row(pd.z - m), host.col(pd.x + m), host.row(pd.z + m));
        }
    }

    void addSegment(int[] ref, double ax, double az, double bx, double bz, double margin) {
        int c0 = host.col(Math.min(ax, bx) - margin), c1 = host.col(Math.max(ax, bx) + margin);
        int r0 = host.row(Math.min(az, bz) - margin), r1 = host.row(Math.max(az, bz) + margin);
        addArea(ref, c0, r0, c1, r1);
    }

    void addArea(int[] ref, int c0, int r0, int c1, int r1) {
        for (int r = Math.max(0, r0); r <= Math.min(host.lm.rows - 1, r1); r++)
            for (int c = Math.max(0, c0); c <= Math.min(host.lm.cols - 1, c1); c++) (host.building != null ? host.building : host.index)[r * host.lm.cols + c].add(ref);
    }

    public boolean covers(double x, double z) {
        return x >= host.lm.originX && z >= host.lm.originZ && x < host.lm.originX + (double) host.lm.cols * host.lm.cell && z < host.lm.originZ + (double) host.lm.rows * host.lm.cell;
    }

    /** Overlay token at a block position ("." outside). */
    public String token(double x, double z) {
        int c = host.col(x), r = host.row(z);
        return r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols ? "." : host.tokens[r * host.lm.cols + c];
    }

    public Object ownerAt(double x, double z) {
        int c = host.col(x), r = host.row(z);
        return r < 0 || c < 0 || r >= host.lm.rows || c >= host.lm.cols ? null : host.owner[r * host.lm.cols + c];
    }
}
