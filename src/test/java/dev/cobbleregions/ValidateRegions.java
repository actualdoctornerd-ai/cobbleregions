package dev.cobbleregions;

import dev.cobbleregions.world.Landmark;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.world.Landmass;
import dev.cobbleregions.world.Places;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Parses a CobbleRegions config folder with CobbleRegions's own parsers (no Minecraft world). Usage: ValidateRegions <folder> */
public final class ValidateRegions {
    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        CobbleRegionsConfig cfg = CobbleRegionsConfig.parse(json(dir.resolve("cobbleregions.json")));
        int towns = 0, roads = 0, caves = 0, caverns = 0, rivers = 0, lakes = 0, marks = 0, dayCareLandmarks = 0;
        List<Landmass> all = new java.util.ArrayList<>();
        for (CobbleRegionsConfig.LandmassDef def : cfg.landmasses) {
            List<String> matrix = Files.readAllLines(dir.resolve(def.matrix()), StandardCharsets.UTF_8);
            List<String> elevation = def.elevation() == null ? null : Files.readAllLines(dir.resolve(def.elevation()), StandardCharsets.UTF_8);
            Landmass lm = Landmass.parse(def, matrix, cfg, elevation);
            Places p = new Places(lm, Files.readAllLines(dir.resolve(def.features()), StandardCharsets.UTF_8), json(dir.resolve(def.places())), def.features(), def.places());
            lm.places = p;
            all.add(lm);
            if (!p.riverValleysIndexed())
                throw new IllegalArgumentException(def.name() + ": a river segment is missing from the vanilla-valley noise mask");
            for (Landmark landmark : p.landmarks) if (landmark.structure().contains("cobbleregions:day_care")) {
                dayCareLandmarks++;
                if (!"entrance".equals(landmark.anchor()) || landmark.pad() == null || landmark.depth() != 0)
                    throw new IllegalArgumentException(def.name() + ": " + landmark.name()
                            + " must use anchor entrance, a levelled pad, and depth 0");
            }
            // T-44: a roadside building names a route that passes near its map spot (its site is picked beside that road).
            for (var rs : p.roadsides) {
                double bd = Double.MAX_VALUE;
                for (Road r : p.roads) if (r.name.equals(rs.route())) {
                    double[] q = r.at(dev.cobbleregions.world.RoutePads.nearestArc(r, rs.x(), rs.z()));
                    bd = Math.min(bd, Math.hypot(q[0] - rs.x(), q[1] - rs.z()));
                }
                if (bd > 400) throw new IllegalArgumentException(def.name() + ": roadside " + rs.name() + " names route " + rs.route()
                        + (bd == Double.MAX_VALUE ? ", which isn't there" : String.format(", %.0f blocks from its map spot", bd)));
                System.out.printf("  roadside %s beside %s (%.0f blocks from its map spot)%n", rs.name(), rs.route(), bd);
            }
            // C-32: a side mouth (on a route that runs on past it) opens beside the road, not on it or another road.
            for (var t : p.tunnels) for (boolean atA : new boolean[]{true, false}) {
                if (!t.isCave() || !t.surfaceEnd(atA) || !t.sideEnd(atA)) continue;
                double[] m = t.mouth(atA);
                for (Road r : p.roads) {
                    if (r.name.equals(t.name + " path")) continue;
                    double[] q = r.at(dev.cobbleregions.world.RoutePads.nearestArc(r, m[0], m[1]));
                    double d = Math.hypot(q[0] - m[0], q[1] - m[1]) - r.halfWidth();
                    if (d < 10) throw new IllegalArgumentException(String.format("%s: %s side mouth at %.0f, %.0f is %.0f blocks from %s's edge",
                            def.name(), t.name, m[0], m[1], d, r.name));
                }
            }
            // P-01: summit sites (Spear Pillar) stand on full-strength plateau at its crown, not among the top level's crags.
            for (Landmark landmark : p.landmarks) if (landmark.structure().contains("cobbleverse:spear_pillar")) {
                double[] at = lm.plateau(lm.gu(landmark.x()), lm.gv(landmark.z()));
                if (at == null || at[0] < 0.999)
                    throw new IllegalArgumentException(def.name() + ": " + landmark.name() + " is not on a plateau (elevation '9p' tiles)");
                for (int dx = -160; dx <= 160; dx += 80) for (int dz = -160; dz <= 160; dz += 80) {
                    double[] o = lm.plateau(lm.gu(landmark.x() + dx), lm.gv(landmark.z() + dz));
                    if (o != null && o[0] >= 0.999 && o[1] > at[1] + 1e-9)
                        throw new IllegalArgumentException(def.name() + ": " + landmark.name() + " is not at its plateau's crown");
                }
                System.out.printf("  summit %s at %.0f, %.0f on plateau (peaks %.2f)%n", landmark.name(), landmark.x(), landmark.z(), at[1]);
            }
            // L-03: routes go round lakes; only a bridge route by design (atlas "bridge") may cross one. A road whose edge
            // reaches a lake's water is one that would be bridged out into it.
            // An end pinned in the water (a town edge on the lake's shore line) is reported, not failed: the route
            // itself keeps to the shore up to it.
            for (Road r : p.roads) {
                if (r.bridgeRoute) continue;
                double[] e0 = r.at(0), e1 = r.at(r.length());
                boolean wet0 = p.lakeInside(e0[0], e0[1]) > -r.halfWidth(), wet1 = p.lakeInside(e1[0], e1[1]) > -r.halfWidth();
                for (double s = 0; s <= r.length(); s += 4) {
                    double[] q = r.at(s);
                    if (p.lakeInside(q[0], q[1]) <= -r.halfWidth()) continue;
                    if (wet0 && s < 60 || wet1 && s > r.length() - 60) {
                        System.out.printf("  warning: %s ends in a lake at %.0f, %.0f%n", r.name, q[0], q[1]);
                        break;
                    }
                    throw new IllegalArgumentException(String.format("%s: route %s runs into a lake at %.0f, %.0f (not a bridge route)", def.name(), r.name, q[0], q[1]));
                }
            }
            // T-12: a town footprint over a lake's water (Snowpoint over Lake Acuity) is reported, so it can't slip through.
            for (Town t : p.towns) {
                if (t.onWater) continue;
                int wet = 0;
                for (int[] rc : t.cells) for (double fx = 0.25; fx < 1; fx += 0.5) for (double fz = 0.25; fz < 1; fz += 0.5)
                    if (p.lakeInside(p.lm.originX + (rc[1] + fx) * p.lm.cell, p.lm.originZ + (rc[0] + fz) * p.lm.cell) > 0) wet++;
                if (wet > 0) System.out.printf("  warning: town %s has lake water under %d of its %d quarter-tiles%n", t.name, wet, 4 * t.cells.size());
            }
            System.out.printf("%s: %d x %d tiles, %d towns, %d roads, %d cave routes, %d caverns, %d rivers, %d lakes, %d landmarks%n",
                    def.name(), lm.cols, lm.rows, p.towns.size(), p.roads.size(), p.tunnels.size(), p.caverns.size(), p.rivers.size(), p.lakes.size(), p.landmarks.size());
            for (var c : dev.cobbleregions.gen.Cities.planAll(p)) { // city builds: fit, turn, exits and their routes
                System.out.printf("  city %-10s %s: %dx%d build turned %s, band %d, gym plot %s, exits %s%n", c.town.name, c.meta.city,
                        c.maxX - c.minX + 1, c.maxZ - c.minZ + 1, c.rotation, c.band, c.gymBox == null ? "none" : "yes",
                        c.exits.stream().map(x -> x.entry.route() + "->" + (x.road == null ? "-" : x.road.name)).toList());
            }
            if (Boolean.getBoolean("cobbleregions.straightness")) straightness(p);
            String jn = System.getProperty("cobbleregions.junctions", "");
            if (!jn.isBlank()) junctions(p, Path.of(jn).resolve(def.name() + "-junctions.csv"));
            String maps = System.getProperty("cobbleregions.roadMaps", "");
            if (!maps.isBlank()) roadMap(p, Path.of(maps).resolve(def.name() + "-roads.png"));
            towns += p.towns.size(); roads += p.roads.size(); caves += p.tunnels.size(); caverns += p.caverns.size(); rivers += p.rivers.size(); lakes += p.lakes.size(); marks += p.landmarks.size();
        }
        // S-01/S-02: every Surf route end comes ashore by a town, road or pier, or meets another route at sea (two seeds:
        // the coast's warp moves the landings).
        for (long seed : new long[]{1, 2}) {
            dev.cobbleregions.world.WorldMask mask = new dev.cobbleregions.world.WorldMask(cfg, all, seed);
            System.out.println("Sea routes, seed " + seed + ":");
            List<String> bad = new java.util.ArrayList<>();
            for (Landmass lm : all) bad.addAll(dev.cobbleregions.gen.SeaRoutes.audit(mask, lm));
            // G-15: no biome patch of a few chunks but the ones drawn on purpose and islets.
            for (Landmass lm : all) {
                List<String> left = new java.util.ArrayList<>();
                int[] n = mask.ground().audit(lm, left);
                System.out.printf("  %s: %d biome patches under %d chunks merged, %d kept (on purpose, or an islet)%n", lm.name, n[0] - n[1], dev.cobbleregions.world.GroundBiomes.MIN_PATCH, n[2]);
                if (n[1] > n[2]) bad.add(lm.name + ": biome patches of a few chunks: " + left);
                else if (Boolean.getBoolean("cobbleregions.patches")) System.out.println("    " + left);
            }
            if (!bad.isEmpty()) throw new IllegalArgumentException("sea routes and biome patches (seed " + seed + "):" + nl() + String.join(nl(), bad));
        }
        System.out.printf("OK: %d legend codes; totals %d towns, %d roads, %d cave routes, %d caverns, %d rivers, %d lakes, %d landmarks; %d Day Care landmarks entrance-anchored%n",
                cfg.legend.size(), towns, roads, caves, caverns, rivers, lakes, marks, dayCareLandmarks);
    }

    /**
     * Longest straight stretch of each route, sampled every 4 blocks: "within 2 deg" = longest run whose heading stays
     * within 2 degrees of the heading where it started; "per step" = longest run where each 4-block step turns less than 2 degrees.
     */
    static void straightness(Places p) {
        double worstA = 0, worstB = 0, sumA = 0;
        java.util.List<String> rulers = new java.util.ArrayList<>();
        for (Road r : p.roads) {
            double L = r.length();
            int n = (int) (L / 4);
            if (n < 3) continue;
            double[] h = new double[n];
            boolean[] town = new boolean[n];
            for (int i = 0; i < n; i++) {
                double[] q = r.at(i * 4.0); h[i] = Math.atan2(q[3], q[2]);
                for (Town t : new Town[]{r.startTown(), r.endTown()}) if (t != null && p.distanceToTown(t, q[0], q[1]) < 30) town[i] = true;
            }
            double tol = Math.toRadians(2);
            int bestA = 0, bestB = 0, runB = 0, st = 0, at = 0;
            boolean[] straight = new boolean[n];
            for (int i = 1; i < n; i++) {
                if (town[i]) { st = i; runB = 0; continue; } // town ends stay as they are: not counted
                while (Math.abs(wrap(h[i] - h[st])) > tol) st++;
                if (i - st > bestA) { bestA = i - st; at = st; }
                if (i - st >= 40) for (int k = st; k <= i; k++) straight[k] = true; // part of a 160+ block straight stretch
                runB = Math.abs(wrap(h[i] - h[i - 1])) < tol ? runB + 1 : 0;
                bestB = Math.max(bestB, runB);
            }
            // Deviation from the straight line between the route's ends outside its towns.
            int i0 = 0, i1 = n - 1;
            while (i0 < n - 1 && town[i0]) i0++;
            while (i1 > i0 && town[i1]) i1--;
            double[] qa = r.at(i0 * 4.0), qb = r.at(i1 * 4.0);
            double cx = qb[0] - qa[0], cz = qb[1] - qa[1], cl = Math.max(1e-6, Math.hypot(cx, cz)), dev = 0;
            int sc = 0, tot = 0;
            for (int i = i0; i <= i1; i++) {
                double[] q = r.at(i * 4.0);
                dev = Math.max(dev, Math.abs((q[0] - qa[0]) * cz - (q[1] - qa[1]) * cx) / cl);
                tot++; if (straight[i]) sc++;
            }
            double frac = tot == 0 ? 0 : (double) sc / tot;
            boolean ruler = (i1 - i0) * 4 > 200 && (dev < Math.max(16, 0.03 * cl) || frac > 0.6);
            if (ruler) rulers.add(r.name);
            System.out.printf("  %-30s ends %s%n", r.name, r.endKinds());
            System.out.printf("  %-30s %6.0f blocks: off its end-to-end line by %4.0f; %3.0f%% in straight stretches of 160+; longest straight %4d (s=%d)%s%n",
                    r.name, L, dev, frac * 100, bestA * 4, at * 4, ruler ? "  ** essentially straight" : "");
            worstA = Math.max(worstA, bestA * 4); worstB = Math.max(worstB, bestB * 4); sumA += bestA * 4;
        }
        System.out.printf("  routes essentially straight end to end: %d %s%n", rulers.size(), rulers);
    }

    /** Top-down sketch of every route (1 pixel = 4 blocks): centre lines with road width, towns, bridge spans unknown (no terrain). */
    static void roadMap(Places p, Path out) throws Exception {
        Landmass lm = p.lm;
        int w = lm.cols * lm.cell / 4, h = lm.rows * lm.cell / 4;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(30, 60, 120)); g.fillRect(0, 0, w, h);
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new java.awt.Color(200, 80, 80));
        for (Town t : p.towns) g.fillOval((int) ((t.cx - lm.originX) / 4) - 8, (int) ((t.cz - lm.originZ) / 4) - 8, 16, 16);
        java.awt.Color[] cols = {new java.awt.Color(240, 200, 120), new java.awt.Color(150, 230, 150), new java.awt.Color(230, 150, 230), new java.awt.Color(150, 220, 240)};
        int k = 0;
        for (Road r : p.roads) {
            g.setColor(cols[k++ % cols.length]);
            g.setStroke(new java.awt.BasicStroke((float) Math.max(1.5, r.halfWidth() / 2)));
            java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
            for (double s = 0; s <= r.length(); s += 2) {
                double[] q = r.at(s);
                double x = (q[0] - lm.originX) / 4, z = (q[1] - lm.originZ) / 4;
                if (s == 0) path.moveTo(x, z); else path.lineTo(x, z);
            }
            g.draw(path);
            double[] m = r.at(r.length() / 2);
            g.setColor(java.awt.Color.WHITE);
            g.drawString(r.name, (int) ((m[0] - lm.originX) / 4) + 4, (int) ((m[1] - lm.originZ) / 4));
        }
        g.dispose();
        javax.imageio.ImageIO.write(img, "png", out.toFile());
        System.out.println("  road map: " + out);
    }

    /**
     * Every place two routes meet, measured from the geometry: route ends on or near another route (continuation
     * or branch: heading change, lateral offset, stub past the other road's centre line), dead ends, and stretches
     * where two routes run side by side (double road). Writes a CSV and prints a summary; "rough" = heading change
     * over 20 degrees for a continuation, offset over 2 blocks, a stub over 2 blocks, or any side-by-side overlap.
     */
    static void junctions(Places p, Path out) throws Exception {
        StringBuilder csv = new StringBuilder("kind,route,end,other,x,z,heading_change_deg,offset,stub,overlap,rough%n".formatted());
        int total = 0, rough = 0;
        java.util.List<Road> rs = p.roads;
        for (Road a : rs) {
            for (int end = 0; end < 2; end++) {
                double sE = end == 0 ? 0 : a.length();
                if ((end == 0 ? a.startTown() : a.endTown()) != null) { // town ends: connectors are laid in game; listed for close-ups
                    double[] e = a.at(sE);
                    Town tw = end == 0 ? a.startTown() : a.endTown();
                    csv.append(String.format(java.util.Locale.ROOT, "town end,%s,%d,%s,%.0f,%.0f,,,,,%s%n", q(a.name), end, q(tw.name), e[0], e[1], "n/a"));
                    continue;
                }
                double[] e = a.at(sE);
                Road b = null; double bd = 1e9, bs = 0;
                for (Road o : rs) {
                    if (o == a || !o.near(e[0], e[1], e[0], e[1], 200)) continue;
                    double[] q = nearest(o, e[0], e[1]);
                    if (q[0] < bd) { bd = q[0]; b = o; bs = q[1]; }
                }
                total++;
                if (b == null || bd > a.halfWidth() + b.halfWidth() + 40) {
                    csv.append(String.format(java.util.Locale.ROOT, "dead end,%s,%d,,%.0f,%.0f,,,,,%s%n", q(a.name), end, e[0], e[1], "no"));
                    continue;
                }
                // Outward direction of a at this end.
                double ox = end == 0 ? -e[2] : e[2], oz = end == 0 ? -e[3] : e[3];
                double[] t = b.at(bs);
                boolean cont = bs < 25 || bs > b.length() - 25;
                double heading;
                if (cont) {
                    // b's outward direction at its end must equal the reverse of a's outward direction.
                    boolean bStart = bs < 25;
                    double bx = bStart ? -t[2] : t[2], bz = bStart ? -t[3] : t[3];
                    heading = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, -(ox * bx + oz * bz)))));
                } else heading = Math.toDegrees(Math.acos(Math.abs(ox * t[2] + oz * t[3]))); // angle to the trunk: info only
                // Stub: how far a's end lies past b's centre line (on the far side from where a approaches).
                double[] back = a.at(end == 0 ? Math.min(a.length(), 40) : Math.max(0, a.length() - 40));
                double sideBack = (back[0] - t[0]) * -t[3] + (back[1] - t[1]) * t[2];
                double sideEnd = (e[0] - t[0]) * -t[3] + (e[1] - t[1]) * t[2];
                double stub = cont ? 0 : (Math.signum(sideBack) != Math.signum(sideEnd) ? Math.abs(sideEnd) : 0);
                double over = overlap(a, b, 30);
                boolean bad = (cont && heading > 20) || bd > 2 || stub > 2 || over > 0;
                if (bad) rough++;
                csv.append(String.format(java.util.Locale.ROOT, "%s,%s,%d,%s,%.0f,%.0f,%.1f,%.1f,%.1f,%.0f,%s%n", cont ? "continuation" : "branch", q(a.name), end, q(b.name),
                        e[0], e[1], heading, bd, stub, over, bad ? "ROUGH" : "ok"));
            }
        }
        // Side-by-side stretches between any two routes away from their ends.
        for (int i = 0; i < rs.size(); i++) for (int j = i + 1; j < rs.size(); j++) {
            double over = overlap(rs.get(i), rs.get(j), 30);
            if (over > 0) {
                total++; rough++;
                csv.append(String.format(java.util.Locale.ROOT, "double road,%s,,%s,,,,,,%.0f,ROUGH%n", q(rs.get(i).name), q(rs.get(j).name), over));
            }
        }
        // Route centre lines over open sea (the matrix's coast distance, more than 10 blocks out).
        int seaRoutes = 0; double seaLen = 0;
        for (Road a : rs) {
            double len = 0, fx = 0, fz = 0;
            for (double s = 0; s <= a.length(); s += 8) {
                double[] q = a.at(s);
                if (p.lm.sdfBlocks(p.lm.gu(q[0]), p.lm.gv(q[1])) < -10) { if (len == 0) { fx = q[0]; fz = q[1]; } len += 8; }
            }
            if (len > 0) {
                seaRoutes++; seaLen += len;
                csv.append(String.format(java.util.Locale.ROOT, "over sea,%s,,%s,%.0f,%.0f,,,,%.0f,%s%n", q(a.name), a.bridgeRoute ? "bridge route" : "Surf gap", fx, fz, len, a.bridgeRoute ? "ok" : "SEA"));
            }
        }
        int lakeRoutes = 0; double lakeLen = 0;
        for (Road a : rs) {
            double len = 0, fx = 0, fz = 0;
            for (double s = 0; s <= a.length(); s += 8) {
                double[] q = a.at(s);
                if (p.lakeInside(q[0], q[1]) > 0) { if (len == 0) { fx = q[0]; fz = q[1]; } len += 8; }
            }
            if (len > 0) { lakeRoutes++; lakeLen += len; csv.append(String.format(java.util.Locale.ROOT, "in lake,%s,,,%.0f,%.0f,,,,%.0f,LAKE%n", q(a.name), fx, fz, len)); }
        }
        Files.writeString(out, csv.toString());
        System.out.printf("  junctions: %d checked, %d rough; %d routes cross open sea for %.0f blocks; %d routes in lakes for %.0f blocks -> %s%n", total, rough, seaRoutes, seaLen, lakeRoutes, lakeLen, out);
    }

    /** Blocks of a (sampled every 4, skipping `skip` blocks at each end) lying within both roads' half widths of b, running alongside it. */
    static double overlap(Road a, Road b, double skip) {
        double n = 0;
        for (double s = skip; s <= a.length() - skip; s += 4) {
            double[] q = a.at(s);
            if (!b.near(q[0], q[1], q[0], q[1], a.halfWidth() + b.halfWidth())) continue;
            double[] nb = nearest(b, q[0], q[1]);
            if (nb[0] > a.halfWidth() + b.halfWidth()) continue;
            if (nb[1] < skip || nb[1] > b.length() - skip) continue;
            double[] t = b.at(nb[1]);
            if (Math.abs(q[2] * t[2] + q[3] * t[3]) > Math.cos(Math.toRadians(35))) n += 4;
        }
        return n;
    }

    /** {distance, arc length} of the nearest point of r's centre line. */
    static double[] nearest(Road r, double x, double z) {
        double best = 1e18, bs = 0;
        for (double s = 0; s <= r.length(); s += 2) {
            double[] q = r.at(s);
            double d = Math.hypot(q[0] - x, q[1] - z);
            if (d < best) { best = d; bs = s; }
        }
        // refine
        for (double s = Math.max(0, bs - 2); s <= Math.min(r.length(), bs + 2); s += 0.25) {
            double[] q = r.at(s);
            double d = Math.hypot(q[0] - x, q[1] - z);
            if (d < best) { best = d; bs = s; }
        }
        return new double[]{best, bs};
    }

    private static String nl() { return System.lineSeparator(); }

    private static String q(String s) { return "\"" + s.replace("\"", "'") + "\""; }

    private static double wrap(double a) { while (a > Math.PI) a -= 2 * Math.PI; while (a < -Math.PI) a += 2 * Math.PI; return a; }

    private static JsonObject json(Path p) throws Exception {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            JsonReader jr = new JsonReader(r); jr.setLenient(true);
            return JsonParser.parseReader(jr).getAsJsonObject();
        }
    }
}
