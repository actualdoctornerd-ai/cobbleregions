"""One landmass of the atlas: grids, towns, places and output (Landmass)."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import (
    ATLAS_COAST_FIXES,
    PORT_TOWNS,
    REF_TPU,
    REPLACED,
    SEA_Y,
    TILE,
    TOWN_GROWTH,
    build_harbour_side,
    build_tiles,
    city_build_meta,
)
from atlas.terrain import (
    LAKE_NUDGE,
    MARGIN,
    PORT_SIDES,
    bilinear,
    components,
    ground_remap,
    level_for,
    level_mid_y,
    line_tiles,
    point_in_poly,
    town_size,
    value_noise,
)
from atlas.places import PlacesMixin
from atlas.caves import CavesMixin
from atlas.ports import PortsMixin

# ------------------------------------------------------------------------------------------------ build one landmass

class Landmass(PlacesMixin, CavesMixin, PortsMixin):
    def __init__(self, name, frame_w, frame_h, regions, atlas, tpu, keep_replaced, report, ref_masks=None, min_road=0):
        """regions: list of (region map dict, x offset in units)."""
        self.name, self.w, self.h, self.tpu = name, frame_w, frame_h, tpu
        self.fcols, self.frows = int(math.ceil(frame_w * tpu)), int(math.ceil(frame_h * tpu))
        self.S = tpu / REF_TPU                          # wilderness scale (1 = the original 960 blocks per unit)
        self.M = max(4, int(round(MARGIN * self.S)))
        self.cols, self.rows = self.fcols + 2 * self.M, self.frows + 2 * self.M
        self.seed = sum(map(ord, name))
        self.atlas, self.report = atlas, report
        self.B = atlas['biomes']
        self.keep_replaced = keep_replaced
        self.ref_masks = ref_masks   # town -> footprint tiles (offsets) at REF_TPU, when converting at another scale
        self.min_road = min_road     # tiles of road kept between the edges of two towns a route links (test scale)
        # Combined atlas-resolution layers (8 atlas tiles per unit).
        A = 8
        acols, arows = frame_w * A, frame_h * A
        ocean_key = 'O'
        self.agrid = [[ocean_key] * acols for _ in range(arows)]
        self.abed = [[None] * acols for _ in range(arows)]
        self.awater = [[None] * acols for _ in range(arows)]
        self.aowner = [[None] * acols for _ in range(arows)]   # (region, cave id) or None
        self.regions = regions
        for m, xoff in regions:   # route stretches (routes[].stretches: each route travelled as in the games)
            if m.get('_route_fixes_done'):
                continue
            m['_route_fixes_done'] = True
            out = []
            for rt in m['routes']:
                fix = rt.get('stretches')
                if not fix:
                    out.append(rt)
                    continue
                rest = {k: v for k, v in rt.items() if k != 'stretches'}
                for s in fix:   # a stretch keeps the route's other fields; no pts = the route's own line
                    out.append(dict(rest, **{k: v for k, v in s.items() if k != 'pts'},
                                    pts=rt['pts'] if s.get('pts') is None else [tuple(q) for q in s['pts']]))
                report['notes'].append(f"{m['name']}: route {rt['name']} ({rt['mode']}) → " + ', '.join(f"{s['name']} ({s['mode']})" for s in fix) + ' (stretches).')
            m['routes'] = out
        for m, xoff in regions:
            ox = int(round(xoff * A))
            for r in range(m['rows']):
                for c in range(m['cols']):
                    self.agrid[r][ox + c] = m['grid'][r][c]
                    self.abed[r][ox + c] = m['elevation']['bedY'][r][c]
                    self.awater[r][ox + c] = m['elevation']['waterY'][r][c]
                    oid = m['cavePlan']['ownerGrid'][r][c]
                    self.aowner[r][ox + c] = (m['name'], oid) if oid else None
        self.apply_coast_fixes()   # ATLAS_COAST_FIXES (port towns on the sea as in the games)
        for r in range(arows):  # fill gaps (e.g. under shorter regions) with plausible seabed
            for c in range(acols):
                if self.abed[r][c] is None:
                    self.abed[r][c] = 40

    def apply_coast_fixes(self):
        A = 8
        for m, xoff in self.regions:
            fixes = [f for f in ATLAS_COAST_FIXES if f[0] == m['name']]
            if not fixes:
                continue
            ox = int(round(xoff * A))
            keep = set()   # atlas cells under a town's tiles (same footprint as build_places)
            for t in m['towns']:
                n = town_size(t)
                cr, cc = int(math.floor(t['y'] * self.tpu)), int(math.floor(t['x'] * self.tpu))
                for tr in range(cr - (n - 1) // 2, cr - (n - 1) // 2 + n):
                    for tc in range(cc - (n - 1) // 2, cc - (n - 1) // 2 + n):
                        keep.add((int((tr + 0.5) / self.tpu * A), int((tc + 0.5) / self.tpu * A)))
            sea_key = next((k for k, v in self.B.items() if v[1] == 'minecraft:ocean'), 'O')
            for fix in fixes:
                label, poly = fix[1], fix[2]
                to_land = len(fix) > 3 and fix[3] == 'land'
                n = 0
                if to_land:
                    # Sea cells inside become land: the biome and ground height of the nearest original land cell
                    # (low coastal ground, at most 8 above the sea), no water.
                    land_key = next((k for k, v in self.B.items() if len(fix) > 4 and v[1] == fix[4]), None)
                    orig = [row[:] for row in self.agrid]
                    origbed = [row[:] for row in self.abed]
                    for r in range(m['rows']):
                        for c in range(m['cols']):
                            x, y = c + 0.5, r + 0.5
                            jx = (value_noise(x / 2.5, y / 2.5, self.seed + 303) - 0.5) * 1.4
                            jy = (value_noise(x / 2.5, y / 2.5, self.seed + 304) - 0.5) * 1.4
                            if not point_in_poly(x + jx, y + jy, poly) or self.family(orig[r][ox + c]) != 'ocean':
                                continue
                            best = None
                            for rad in range(1, 12):
                                for rr in range(r - rad, r + rad + 1):
                                    for cc in range(c - rad, c + rad + 1):
                                        if max(abs(rr - r), abs(cc - c)) != rad or not (0 <= rr < m['rows'] and 0 <= cc < m['cols']):
                                            continue
                                        if self.family(orig[rr][ox + cc]) != 'ocean' and self.family(orig[rr][ox + cc]) != 'river':
                                            best = (rr, cc); break
                                    if best: break
                                if best: break
                            if not best:
                                continue
                            self.agrid[r][ox + c] = land_key or orig[best[0]][ox + best[1]]
                            b = origbed[best[0]][ox + best[1]]
                            self.abed[r][ox + c] = max(SEA_Y + 3, min(b if b is not None else SEA_Y + 4, SEA_Y + 8))
                            self.awater[r][ox + c] = None
                            n += 1
                    self.report['notes'].append(f"{m['name']}: coast fix '{label}': {n} atlas cells turned to land (ATLAS_COAST_FIXES).")
                    continue
                for r in range(m['rows']):
                    for c in range(m['cols']):
                        x, y = c + 0.5, r + 0.5
                        if (r, c) in keep:
                            continue
                        jx = (value_noise(x / 2.5, y / 2.5, self.seed + 301) - 0.5) * 1.4
                        jy = (value_noise(x / 2.5, y / 2.5, self.seed + 302) - 0.5) * 1.4
                        if not point_in_poly(x + jx, y + jy, poly) or self.family(self.agrid[r][ox + c]) == 'ocean':
                            continue
                        self.agrid[r][ox + c] = sea_key
                        self.abed[r][ox + c] = min(self.abed[r][ox + c] if self.abed[r][ox + c] is not None else 48, 48)
                        self.awater[r][ox + c] = SEA_Y
                        n += 1
                self.report['notes'].append(f"{m['name']}: coast fix '{label}': {n} atlas cells turned to sea (ATLAS_COAST_FIXES).")

    def family(self, key):
        return self.B[key][4] if key in self.B else 'ocean'

    def thin_raised_water(self):
        """Atlas cells of raised water (river tiles above sea level + 4) in groups no more than two cells across at any
        cell, along a row or a column: streams and canals, not lakes."""
        ag = self.agrid
        raised = {(r, c) for r in range(len(ag)) for c in range(len(ag[0]))
                  if self.family(ag[r][c]) == 'river' and self.awater[r][c] is not None and self.awater[r][c] > SEA_Y + 4}
        out = set()
        for grp in components(raised):
            g = set(grp)
            def run(r, c, dr, dc):
                n = 1
                for sgn in (1, -1):
                    k = 1
                    while (r + sgn * dr * k, c + sgn * dc * k) in g:
                        n += 1; k += 1
                return n
            if len(g) >= 2 and all(min(run(r, c, 0, 1), run(r, c, 1, 0)) <= 2 for r, c in g):
                out |= g
        return out

    def biome_id(self, key):
        bid = self.B[key][1]
        if not self.keep_replaced and bid in REPLACED:
            self.report['substituted'][bid] += 1
            return REPLACED[bid]
        return bid

    # ---------------------------------------------------------------- grids
    def build_grids(self):
        A, tpu = 8, self.tpu
        rows, cols = self.frows, self.fcols
        codes = [[None] * cols for _ in range(rows)]
        elev = [['.'] * cols for _ in range(rows)]
        self.elevY = [[None] * cols for _ in range(rows)]
        self.elevated_water = []
        sea_river = []
        # Water at most two atlas tiles wide and at least 8 long (rivers drawn as tiles, sometimes as 'ocean'):
        # treat like a river strip rather than a ruler-straight canal.
        ag = self.agrid
        AR, AC = len(ag), len(ag[0])
        wet = lambda r, c: not (0 <= r < AR and 0 <= c < AC) or self.family(ag[r][c]) in ('ocean', 'river')  # beyond the frame counts as water
        line = set()
        for r in range(AR):
            for c in range(AC):
                if not wet(r, c):
                    continue
                h = 1 + sum(1 for k in (1, 2) if wet(r, c - k)) + sum(1 for k in (1, 2) if wet(r, c + k))
                v = 1 + sum(1 for k in (1, 2) if wet(r - k, c)) + sum(1 for k in (1, 2) if wet(r + k, c))
                # horizontal / vertical water run through this tile, capped at 3
                run_h = 1 + next((k - 1 for k in range(1, 4) if not wet(r, c - k)), 3) + next((k - 1 for k in range(1, 4) if not wet(r, c + k)), 3)
                run_v = 1 + next((k - 1 for k in range(1, 4) if not wet(r - k, c)), 3) + next((k - 1 for k in range(1, 4) if not wet(r + k, c)), 3)
                thin_h, thin_v = run_h <= 2, run_v <= 2
                if thin_h or thin_v:
                    line.add((r, c))
        self.line_water = set()
        for grp in components(line):
            if len(grp) >= 8:
                self.line_water.update(grp)
                rs = [t[0] for t in grp]; cs = [t[1] for t in grp]
                self.report['notes'].append(f'{self.name}: narrow (1-2 tile) water line of {len(grp)} atlas tiles (atlas rows {min(rs)}-{max(rs)}, cols {min(cs)}-{max(cs)}) converted to a river.')
        for r in range(rows):
            for c in range(cols):
                fx, fy = (c + 0.5) / tpu * A, (r + 0.5) / tpu * A   # atlas-tile coords
                ac, ar = min(len(self.agrid[0]) - 1, int(fx)), min(len(self.agrid) - 1, int(fy))
                key = self.agrid[ar][ac]
                fam = self.family(key)
                water_y = self.awater[ar][ac]
                y0 = bilinear(self.abed, fx, fy)
                y = ground_remap(y0)
                self.y_before = getattr(self, 'y_before', {})
                self.y_before[(r, c)] = y0
                if fam in ('ocean', 'river') and (ar, ac) in self.line_water:
                    codes[r][c] = '.'
                    sea_river.append((r, c))
                elif fam == 'ocean':
                    codes[r][c] = '.'
                elif fam == 'river':
                    if water_y is not None and water_y <= SEA_Y + 4:
                        codes[r][c] = '.'          # sea-level water; thin strips become rivers below
                        sea_river.append((r, c))
                    else:
                        codes[r][c] = None          # elevated lake/stream: land for now (filled below)
                        self.elevated_water.append((r, c, water_y))
                elif fam == 'beach':
                    codes[r][c] = '~'              # coasts make their own beaches
                else:
                    codes[r][c] = key
                if codes[r][c] != '.':
                    self.elevY[r][c] = y
        codes = self.tidy_water(A, ag, codes, cols, elev, rows, sea_river, tpu)
        self.pad_frame(codes, cols, elev, rows)

    def tidy_water(self, A, ag, codes, cols, elev, rows, sea_river, tpu):
        """Water clean-up: raised water, thin river strips, stranded beaches, specks, foothills."""
        # Elevated water tiles take the most common neighbouring land biome.
        for r, c, _ in self.elevated_water:
            near = Counter(codes[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                           if 0 <= rr < rows and 0 <= cc < cols and codes[rr][cc] not in (None, '.', '~'))
            codes[r][c] = near.most_common(1)[0][0] if near else '~'
        # A strip of raised water at most two atlas tiles across (a stream or a town's canal drawn as river tiles, such as
        # Canalave's canal beside the sea) is no lake: as one it became a round lake scaled up to the games' area (Y 72
        # beside Canalave, Route 218's end and the city's edge in its water). Its tiles stay land; rivers are the map's lines.
        strip = self.thin_raised_water()
        if strip:
            fx_of = lambda r, c: (min(len(ag) - 1, int((r + 0.5) / tpu * A)), min(len(ag[0]) - 1, int((c + 0.5) / tpu * A)))
            gone = [(r, c, wy) for r, c, wy in self.elevated_water if fx_of(r, c) in strip]
            if gone:
                self.elevated_water = [w for w in self.elevated_water if fx_of(w[0], w[1]) not in strip]
                ys = [wy for _, _, wy in gone]
                self.report['notes'].append(f'{self.name}: narrow strip of raised water ({len(gone)} tiles, Y {min(ys)}-{max(ys)}) is a stream or canal, not made a lake.')
        # Thin strips of river water drawn as tiles become land plus a smooth river line (a 1-2 tile strip
        # would be a 80-160 block wide, ruler-straight canal). Wide water stays open water.
        self.auto_rivers = []
        for grp in components(sea_river):
            rs = [t[0] for t in grp]; cs = [t[1] for t in grp]
            span_r, span_c = max(rs) - min(rs) + 1, max(cs) - min(cs) + 1
            length = max(span_r, span_c)
            thickness = len(grp) / length
            if length < max(2, round(3 * self.S)) or thickness > 3.6:
                continue
            for r, c in grp:
                near = Counter(codes[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                               if 0 <= rr < rows and 0 <= cc < cols and codes[rr][cc] not in (None, '.', '~'))
                codes[r][c] = near.most_common(1)[0][0] if near else '~'
                ys = [self.elevY[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                      if 0 <= rr < rows and 0 <= cc < cols and self.elevY[rr][cc] is not None]
                self.elevY[r][c] = min(ys) if ys else SEA_Y + 2
            vertical = span_r >= span_c
            by = defaultdict(list)
            for r, c in grp:
                by[r if vertical else c].append(c if vertical else r)
            line = [((k, sum(v) / len(v)) if vertical else (sum(v) / len(v), k)) for k, v in sorted(by.items())]
            self.auto_rivers.append({'tiles': line, 'width': int(min(24, 10 + 6 * thickness))})
        self.report['notes'].append(f'{self.name}: {len(self.auto_rivers)} thin water strips turned into river lines.') if self.auto_rivers else None
        # Beach tiles that no longer touch water (e.g. along former channels) take their neighbours' biome.
        inland_beach = 0
        for r in range(rows):
            for c in range(cols):
                if codes[r][c] != '~':
                    continue
                if any(codes[rr][cc] == '.' for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3) if 0 <= rr < rows and 0 <= cc < cols):
                    continue
                near = Counter(codes[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                               if 0 <= rr < rows and 0 <= cc < cols and codes[rr][cc] not in (None, '.', '~'))
                if near:
                    codes[r][c] = near.most_common(1)[0][0]; inland_beach += 1
        if inland_beach:
            self.report['notes'].append(f'{self.name}: {inland_beach} inland beach tiles took their neighbouring biome.')
        # Blend: remove single-tile specks (a tile whose code appears nowhere else in its 3x3 and a clear majority exists).
        changed = 0
        out = [row[:] for row in codes]
        for r in range(rows):
            for c in range(cols):
                k = codes[r][c]
                if k in ('.',):
                    continue
                nb = Counter(codes[rr][cc] for rr in range(r - 1, r + 2) for cc in range(c - 1, c + 2)
                             if (rr, cc) != (r, c) and 0 <= rr < rows and 0 <= cc < cols)
                if nb.get(k, 0) == 0:
                    best, n = max(((kk, n) for kk, n in nb.items() if kk != '.'), key=lambda t: t[1], default=(None, 0))
                    if best and n >= 4:
                        out[r][c] = best
                        changed += 1
        codes = out
        self.report['notes'].append(f'{self.name}: smoothed {changed} single-tile biome specks.')
        for r in range(rows):
            for c in range(cols):
                if codes[r][c] != '.' and self.elevY[r][c] is not None:
                    elev[r][c] = str(level_for(self.elevY[r][c]))
        # Foothills: below a mountain the ground steps down at most one level per tile (never above its old level), so
        # the lowered land ramps up into the mountains instead of meeting them at a wall.
        old = {(r, c): level_for(self.y_before[(r, c)]) for r in range(rows) for c in range(cols)
               if elev[r][c] != '.' and (r, c) in self.y_before and self.y_before[(r, c)] is not None}
        changed = True
        while changed:
            changed = False
            for (r, c), ov in old.items():
                v = int(elev[r][c])
                hi = max((int(elev[a][b]) for a in range(r - 1, r + 2) for b in range(c - 1, c + 2)
                          if 0 <= a < rows and 0 <= b < cols and elev[a][b] != '.'), default=0)
                want = min(ov, hi - 1)
                if want > v:
                    elev[r][c] = str(want)
                    self.elevY[r][c] = max(self.elevY[r][c], level_mid_y(want))
                    changed = True
        self.height_stats = (old, {t: int(elev[t[0]][t[1]]) for t in old})
        return codes

    def pad_frame(self, codes, cols, elev, rows):
        """Pad the grids with MARGIN tiles; land running off the frame ends in a natural coast."""
        # Pad with MARGIN tiles. Where the atlas has land on the frame edge (the land continues beyond the
        # planning frame), carry it outward for a noisy distance so it ends in a ragged natural coast instead
        # of a straight line along the frame.
        M = self.M
        P = [['.'] * self.cols for _ in range(self.rows)]
        PE = [['.'] * self.cols for _ in range(self.rows)]
        PY = [[None] * self.cols for _ in range(self.rows)]
        extended = eroded = 0
        # Where land runs off the frame, the coast follows a rounded rectangle (corner radius CR tiles) pushed in
        # and out by broad noise (bends every ~25-40 tiles) plus a little fine noise, so it reads as a natural
        # coastline in wide curves: never a straight line along the frame, never a square corner.
        CR = 14.0 * self.S
        hw, hh = (cols - 1) / 2.0, (rows - 1) / 2.0
        def frame_dist(fr, fc):   # signed distance (tiles) to the rounded frame: < 0 inside
            qx = abs(fc - hw) - (hw - CR)
            qy = abs(fr - hh) - (hh - CR)
            return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - CR
        def coast_at(r, c):       # allowed distance past the rounded frame at this tile
            S = self.S
            broad = value_noise(r / (31.0 * S), c / (31.0 * S), self.seed + 101) * 0.6 + value_noise(r / (17.0 * S), c / (17.0 * S), self.seed + 211) * 0.4
            fine = value_noise(r / 3.1, c / 3.1, self.seed + 7)
            return (-6.0 + 14.0 * broad) * S + 2.0 * (fine - 0.5)
        for r in range(self.rows):
            for c in range(self.cols):
                fr, fc = r - M, c - M
                inside = 0 <= fr < rows and 0 <= fc < cols
                er, ec = min(rows - 1, max(0, fr)), min(cols - 1, max(0, fc))
                if inside:
                    P[r][c], PE[r][c], PY[r][c] = codes[fr][fc], elev[fr][fc], self.elevY[fr][fc]
                    # Erode frame-cut land near the frame into the same curved coast (only where the nearest
                    # frame edge cell is land, i.e. the atlas coast was cut off by the frame, not drawn).
                    if codes[fr][fc] != '.' and min(fr, fc, rows - 1 - fr, cols - 1 - fc) < 8 * self.S:
                        edge_r = 0 if fr < rows - 1 - fr else rows - 1
                        edge_c = 0 if fc < cols - 1 - fc else cols - 1
                        near_row_edge = min(fr, rows - 1 - fr) <= min(fc, cols - 1 - fc)
                        er2, ec2 = (edge_r, fc) if near_row_edge else (fr, edge_c)
                        if codes[er2][ec2] != '.' and frame_dist(fr, fc) > coast_at(r, c):
                            P[r][c], PE[r][c], PY[r][c] = '.', '.', None
                            eroded += 1
                    continue
                if codes[er][ec] == '.':
                    continue
                d = max(abs(fr - er), abs(fc - ec))
                reach = d if frame_dist(fr, fc) <= coast_at(r, c) else -1
                if d <= reach:
                    lvl = int(elev[er][ec]) if elev[er][ec] != '.' else 1
                    keep = 1 - min(1.0, d / (10.0 * self.S))
                    P[r][c] = codes[er][ec]
                    PE[r][c] = str(max(0, int(round(lvl * keep))))
                    PY[r][c] = SEA_Y + (self.elevY[er][ec] - SEA_Y) * keep if self.elevY[er][ec] is not None else SEA_Y + 4
                    extended += 1
        if extended or eroded:
            self.report['notes'].append(f'{self.name}: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners ({extended} tiles added, {eroded} removed).')
        self.elevated_water = [(r + M, c + M, wy) for r, c, wy in self.elevated_water]
        for ar in self.auto_rivers:
            ar['tiles'] = [(r + M, c + M) for r, c in ar['tiles']]
        self.codes, self.elev, self.elevY = P, PE, PY
        self.features = [['.'] * self.cols for _ in range(self.rows)]
        self.plan_towns()

    def plan_towns(self):
        """Each town's footprint (tiles; the same at every scale). Where the shorter distances make towns crowd, they are
        spread apart: crowded pairs push each other apart along the axis they already lie along (west stays west, north
        stays north), a little at a time, until every pair has a tile of open ground between footprints and two towns a
        route links have min_road tiles of road between their edges. Footprint tiles over water become low land (the
        town stays whole); a water town keeps open sea. A place with a city build keeps its whole square even where the
        original-scale map has sea under it, except a port's harbour side (port_shape). No town footprint is placed over a
        lake's water while a spot nearby is free of it (T-12)."""
        self.town_plan, self.town_shift, self.town_masks = {}, {}, {}
        shapes = {}   # town -> footprint offsets other than the plain square (a port city's harbour side, port_shape)
        lake_tiles = {(r, c) for r, c, _ in self.elevated_water}
        def foot(r0, c0, n, name):
            if self.ref_masks and name in self.ref_masks:   # exactly the footprint the town has at REF_TPU
                return [(r0 + a, c0 + b) for a, b in self.ref_masks[name]]
            if name in shapes:
                return [(r0 + a, c0 + b) for a, b in shapes[name]]
            cells = [(r, c) for r in range(r0, r0 + n) for c in range(c0, c0 + n)]
            cells += [(r0 + dr, c0 + dc) for dr, dc in TOWN_GROWTH.get(name, []) if (r0 + dr, c0 + dc) not in cells]
            return cells
        links = set()   # pairs of towns a route runs between: consecutive towns along its line (within 0.12 units of it)
        for m, xoff in self.regions:
            for rt in m['routes']:
                pts, along, seq = rt['pts'], 0.0, []
                for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
                    L = math.hypot(x1 - x0, y1 - y0) or 1e-9
                    for t in m['towns']:
                        u = max(0.0, min(1.0, ((t['x'] - x0) * (x1 - x0) + (t['y'] - y0) * (y1 - y0)) / (L * L)))
                        if math.hypot(x0 + (x1 - x0) * u - t['x'], y0 + (y1 - y0) * u - t['y']) <= 0.12:
                            seq.append((along + u * L, t['name']))
                    along += L
                order = [nm for _, nm in sorted(seq)]
                order = [nm for i, nm in enumerate(order) if i == 0 or nm != order[i - 1]]
                links.update(frozenset(pr) for pr in zip(order, order[1:]) if pr[0] != pr[1])
        self.town_links = links
        towns = []   # (region, xoff, town, n, atlas anchor r0, c0, offsets)
        for m, xoff in self.regions:
            for t in m['towns']:
                n = town_size(t)
                cr, cc = self.tile_of(t['x'] + xoff, t['y'])
                r0, c0 = cr - (n - 1) // 2, cc - (n - 1) // 2
                shape = self.port_shape(t['name'], r0, c0, n)
                if shape:
                    shapes[t['name']] = shape
                offs = [(r - r0, c - c0) for r, c in foot(r0, c0, n, t['name'])]
                towns.append((m['name'], xoff, t, n, r0, c0, offs))
        need = lambda a, b: max(1, self.min_road) if frozenset((a, b)) in links else 1   # tiles of ground between edges
        box = {t['name']: (min(r for r, _ in o), max(r for r, _ in o), min(c for _, c in o), max(c for _, c in o)) for _, _, t, _, _, _, o in towns}
        def gaps(na, pa, nb, pb):   # tiles strictly between the two footprints' boxes along rows / columns (negative: overlap)
            ra, rb = box[na], box[nb]
            gr = max(pb[0] + rb[0] - (pa[0] + ra[1]), pa[0] + ra[0] - (pb[0] + rb[1])) - 1
            gc = max(pb[1] + rb[2] - (pa[1] + ra[3]), pa[1] + ra[2] - (pb[1] + rb[3])) - 1
            return gr, gc
        island, pos = self.spread_towns(box, gaps, need, towns)
        self.place_town_tiles(foot, island, lake_tiles, links, need, pos, towns)

    def spread_towns(self, box, gaps, need, towns):
        """Island towns stay put; 1. spread crowded towns apart."""
        # Towns whose atlas spot is on a small island (at most 400 tiles at the original scale), read from the atlas grid so
        # it is the same island at every scale (at the test scale Dewford's coarse island touches the mainland): spreading
        # leaves them be
        size_of = {}
        for g in components([(r, c) for r in range(len(self.agrid)) for c in range(len(self.agrid[0])) if self.agrid[r][c] != 'O']):
            for x in g:
                size_of[x] = len(g)
        island = {t['name'] for _, xoff_, t, _, _, _, _ in towns
                  if t['kind'] != 'water town' and size_of.get((int(t['y'] * 8), int((t['x'] + xoff_) * 8)), 10 ** 9) <= 400 * (8 / REF_TPU) ** 2}
        if island:
            self.report['notes'].append(f"{self.name}: island towns kept on their islands when crowded towns spread: {', '.join(sorted(island))}.")
        # 1. spread crowded towns apart (floating positions), each step a quarter of the shortfall per town
        pos = {t['name']: [float(r0), float(c0)] for _, _, t, _, r0, c0, _ in towns}
        names = [t['name'] for _, _, t, _, _, _, _ in towns]
        for _ in range(400):
            moved = False
            for i in range(len(names)):
                for j in range(i + 1, len(names)):
                    na, nb = names[i], names[j]
                    gr, gc = gaps(na, pos[na], nb, pos[nb])
                    want = need(na, nb)
                    if max(gr, gc) >= want:
                        continue
                    ax = 0 if gr >= gc else 1          # push along the axis they are already apart on
                    d = (want - max(gr, gc)) / 4 + 0.05
                    sgn = 1 if pos[nb][ax] + (box[nb][0 if ax == 0 else 2] + box[nb][1 if ax == 0 else 3]) / 2 >= \
                        pos[na][ax] + (box[na][0 if ax == 0 else 2] + box[na][1 if ax == 0 else 3]) / 2 else -1
                    # An island town (Dewford, Cinnabar...) stays on its island: the mainland town takes the whole push.
                    # (T-12: the city builds' larger footprints rippled down Hoenn's south coast and pushed Dewford off its
                    # island at the test scale, 179 blocks from where Route 105-106 comes ashore.)
                    ia, ib = na in island, nb in island
                    pos[na][ax] -= sgn * d * (0 if ia and not ib else 2 if ib and not ia else 1)
                    pos[nb][ax] += sgn * d * (0 if ib and not ia else 2 if ia and not ib else 1)
                    moved = True
            if not moved:
                break
        return island, pos

    def place_town_tiles(self, foot, island, lake_tiles, links, need, pos, towns):
        """2. Whole tiles for the towns, island towns first (see the comment inside)."""
        # 2. whole tiles, island towns first (they keep their spot), then in atlas order; a small search fixes what rounding broke
        placed = []
        inside = lambda cells: all(1 <= r < self.rows - 1 and 1 <= c < self.cols - 1 for r, c in cells)
        for region, xoff, t, n, ar0, ac0, offs in sorted(towns, key=lambda e: e[2]['name'] not in island):
            name = t['name']
            def clash(cells):
                for nm in placed:
                    g = need(nm, name)
                    if min(max(abs(r - a), abs(c - b)) for r, c in cells for a, b in self.town_plan[nm][3]) <= g:
                        return nm
                return None
            base = (int(round(pos[name][0])), int(round(pos[name][1])))
            best = None
            atlas_cells = {nm: foot(r_, c_, n_, nm) for _, _, tt, n_, r_, c_, _ in towns for nm in [tt['name']]}
            mine = atlas_cells[name]
            short = [(min(max(abs(r - a), abs(c - b)) for r, c in mine for a, b in atlas_cells[nm]) - 1 - need(nm, name), nm)
                     for nm in atlas_cells if nm != name]
            why = min(short)[1] if short and min(short)[0] < 0 else None   # the town it crowds most at the atlas spots
            # Kept off lakes: the places whose footprint grew to fit their city build (T-12). Other towns over a lake keep their
            # spot and get a warning (build_places, the lakes).
            on_lake = lambda cells: bool(build_tiles(name)) and any(x in lake_tiles for x in cells)
            def search(avoid_lake):
                for k in range(0, 13):
                    shifts = sorted({(a, b) for a in range(-k, k + 1) for b in range(-k, k + 1) if max(abs(a), abs(b)) == k},
                                    key=lambda d: (math.hypot(base[0] + d[0] - ar0, base[1] + d[1] - ac0)
                                                   + 0.6 * sum(1 for r, c in foot(base[0] + d[0], base[1] + d[1], n, name)
                                                               if not self.is_land(r, c)) * (t['kind'] != 'water town'),   # stay on land
                                                   math.hypot(*d)))
                    for d in shifts:
                        cells = foot(base[0] + d[0], base[1] + d[1], n, name)
                        if inside(cells) and not clash(cells) and not (avoid_lake and on_lake(cells)):
                            return (base[0] + d[0] - ar0, base[1] + d[1] - ac0)
                return None
            best = search(True)
            plain = search(False)   # where it would stand if lakes didn't count
            # Off the lake by at most LAKE_NUDGE tiles: further (Hearthome went 4 rows south into the Great Marsh at the test
            # scale) it stays where it was, with a warning.
            if best is None or (plain is not None and max(abs(best[0] - plain[0]), abs(best[1] - plain[1])) > LAKE_NUDGE):
                best = plain
                if best is not None:
                    self.report['warnings'].append(f"{region}: {name}'s footprint covers a lake's water: no spot within {LAKE_NUDGE} tiles is clear of it (T-12).")
            best = best or (0, 0)
            off_lake = plain is not None and best != plain
            if best != (0, 0):
                near = why or '?'
                road = frozenset((near, name)) in links and self.min_road > 1
                self.report.setdefault('nudges', []).append((region, name, best, 'a lake' if off_lake else near, road and not off_lake))
                self.report['notes'].append(f"{region}: {name} nudged {best[0]:+d} rows, {best[1]:+d} columns (tiles) " + (
                    "to keep its footprint off a lake's water." if off_lake else
                    (f"to keep {self.min_road} tiles of road" if road else "to keep a tile of open ground") + f" from {near} at this scale."
                    if why else "along with the crowded towns spread around it at this scale."))
                self.town_shift[(round(t['x'] + xoff, 6), round(t['y'], 6))] = (best[1] / self.tpu, best[0] / self.tpu)
            r0, c0 = ar0 + best[0], ac0 + best[1]
            cells = foot(r0, c0, n, name)
            self.town_plan[name] = (r0, c0, n, cells)
            placed.append(name)
            water_town = t['kind'] == 'water town'
            # A city with a build keeps its whole footprint (its harbour side already cut back by port_shape): the sea under
            # it becomes low land at every scale, the original one included, so the build and its band fit (T-12).
            whole = not water_town and bool(build_tiles(name))
            self.town_masks[name] = sorted((r - r0, c - c0) for r, c in cells
                                           if 0 <= r < self.rows and 0 <= c < self.cols and (whole or self.is_land(r, c) != water_town))
            if water_town or (not self.ref_masks and not whole):
                continue
            for r, c in cells:   # a coastal town keeps its whole footprint: water under it becomes low land
                if self.codes[r][c] == '.':
                    near_c = Counter(self.codes[a][b] for a in range(r - 2, r + 3) for b in range(c - 2, c + 3)
                                     if 0 <= a < self.rows and 0 <= b < self.cols and self.codes[a][b] not in ('.', '~'))
                    self.codes[r][c] = near_c.most_common(1)[0][0] if near_c else '~'
                    self.elev[r][c], self.elevY[r][c] = '1', SEA_Y + 4
                    self.report.setdefault('town_land', Counter())[name] += 1

    def port_shape(self, name, r0, c0, n):
        """A coastal city with a build: its port comes first (maintainer, 2026-12-05: "it's okay if they get carved out a
        little bit in order to make space for their ports"). On a harbour side the footprint ends at the build's own edge,
        with no band there, so the harbour opens onto the sea and not onto a strip of filled land. Harbour sides: the
        PORT_TOWNS side (the converter's harbour basin and pier) and the side the build's own harbour water opens on
        (build_harbour_side). Cities.plan centres the build on the footprint, so across each such axis the footprint keeps
        ceil(build extent / TILE) of its n tiles: the band goes on both ends of that axis. Which strip of the square is kept is
        read from the original-scale coast: as much water just past the harbour edge, then as much land under the town, as
        possible (the square slides inland). Offsets from (r0, c0), or None for the plain square. Worked out at the original
        scale only; other scales carry the footprint over (ref_masks)."""
        meta = city_build_meta(name)
        if not meta or self.ref_masks:
            return None
        sides = []
        if name in PORT_TOWNS:
            sides.append(PORT_TOWNS[name]['side'])
        # The build's own harbour (Goldenrod's is on its west side, off any PORT_TOWNS entry), for a city on the coast: sea
        # under the square or in the tile ring round it at the original scale. Inland, a build's harbour water stays as built.
        ring = [(r, c) for r in range(r0 - 1, r0 + n + 1) for c in range(c0 - 1, c0 + n + 1)]
        hs = build_harbour_side(name) if name in PORT_TOWNS or any(not self.is_land(r, c) for r, c in ring) else None
        if hs and hs not in sides:
            sides.append(hs)
        keep = {0: range(n), 1: range(n)}   # rows, columns kept (offsets)
        for side in sides:
            dr, dc = PORT_SIDES[side]
            ax = 1 if dc else 0
            if len(keep[ax]) < n:
                continue   # this axis is already cut (the port and the build's harbour on opposite sides)
            extent = meta['size'][0] if ax else meta['size'][2]   # the build's width across this side (built unturned)
            k = min(n, int(math.ceil(extent / TILE)))
            if k >= n:
                continue
            best = None
            for o in range(n - k + 1):
                rows = range(o, o + k) if ax == 0 else keep[0]
                cols = range(o, o + k) if ax == 1 else keep[1]
                cells = {(r0 + a, c0 + b) for a in rows for b in cols}
                front = {(r + dr, c + dc) for r, c in cells} - cells
                score = (2 * sum(1 for f in front if not self.is_land(*f)) + sum(1 for x in cells if self.is_land(*x)), -abs(o - (n - k) / 2))
                if best is None or score > best[0]:
                    best = (score, range(o, o + k))
            keep[ax] = best[1]
            self.report['notes'].append(f"{name}: footprint cut back to its build on the {side} (harbour) side, "
                                        f"{len(keep[0])} x {len(keep[1])} of its {n} x {n} tiles (T-12).")
        if len(keep[0]) == n and len(keep[1]) == n:
            return None
        return [(a, b) for a in keep[0] for b in keep[1]]

    def bed_at(self, x, y):
        """Planned ground Y (bedY) at atlas point (x, y) of the combined frame, or None (sea / outside)."""
        r, c = int(y * 8), int(x * 8)
        if not (0 <= r < len(self.abed) and 0 <= c < len(self.abed[0])) or self.agrid[r][c] == 'O':
            return None
        return self.abed[r][c]

    def shift_pt(self, x, y):
        """A route point at a nudged town's atlas spot follows the town."""
        d = self.town_shift.get((round(x, 6), round(y, 6)))
        return (x + d[0], y + d[1]) if d else (x, y)

    # ---------------------------------------------------------------- places
    def tile_of(self, x, y):
        return int(math.floor(y * self.tpu)) + self.M, int(math.floor(x * self.tpu)) + self.M

    def lt(self, pts):
        """line_tiles in padded tile coordinates, clipped to the grid."""
        return [(r + self.M, c + self.M) for r, c in line_tiles(pts, self.tpu)
                if 0 <= r + self.M < self.rows and 0 <= c + self.M < self.cols]

    def is_land(self, r, c):
        return 0 <= r < self.rows and 0 <= c < self.cols and self.codes[r][c] != '.'

    # ---------------------------------------------------------------- output
    def land_tiles(self):
        return [(r, c) for r in range(self.rows) for c in range(self.cols) if self.codes[r][c] != '.']

    def clear_city_bands(self):
        """Landmarks (habitats, ruins, story sites) may not stand in a city build or its suburb band (one tile around the
        city's tiles): each such landmark moves to the nearest free land tile at least two tiles from every city."""
        cities = [[(r - 1, c - 1) for r, c in t['cells']] for t in self.towns if t.get('city')]
        if not cities:
            return
        def near_city(r, c, k):
            return any(max(abs(r - a), abs(c - b)) <= k for cells in cities for a, b in cells)
        town_cells = {(r - 1, c - 1) for t in self.towns for r, c in t['cells']}
        taken = {(l['cells'][0][0] - 1, l['cells'][0][1] - 1) for l in self.landmarks}
        for l in self.landmarks:
            r, c = l['cells'][0][0] - 1, l['cells'][0][1] - 1
            if not near_city(r, c, 1):
                continue
            best = None
            for rad in range(1, 8):
                ring = [(rr, cc) for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1) if max(abs(rr - r), abs(cc - c)) == rad]
                ring.sort(key=lambda t: math.hypot(t[0] - r, t[1] - c))
                for rr, cc in ring:
                    if 0 <= rr < self.rows and 0 <= cc < self.cols and self.is_land(rr, cc) and self.features[rr][cc] == '.' \
                            and (rr, cc) not in town_cells and (rr, cc) not in taken and not near_city(rr, cc, 1):
                        best = (rr, cc)
                        break
                if best:
                    break
            if not best:
                self.report['notes'].append(f"{l.get('region', '')}: {l['name']} stays inside a city band (no free land nearby).")
                continue
            if self.features[r][c] == 'L':
                self.features[r][c] = '.'
            self.features[best[0]][best[1]] = 'L'
            taken.discard((r, c)); taken.add(best)
            l['cells'] = [[best[0] + 1, best[1] + 1]] + [x for x in l['cells'][1:]]
            self.report['notes'].append(f"{l.get('region', '')}: {l['name']} moved out of a city's suburb band to tile [{best[0] + 1}, {best[1] + 1}].")

    def write(self, out, slug, legend):
        self.clear_city_bands()
        def grid_lines(g):
            return [' '.join(row) for row in g]
        head = [f'# {self.name}: {self.cols} x {self.rows} tiles of {TILE} blocks ({self.cols*TILE} x {self.rows*TILE} blocks). Row 1 is north.',
                '# Generated by tools/convert_atlas.py from the Pokemon region atlas. Do not edit by hand; edit the atlas and re-run.']
        with open(os.path.join(out, slug + '.txt'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(head + grid_lines(self.codes)) + '\n')
        with open(os.path.join(out, slug + '.elevation.txt'), 'w', encoding='utf-8') as f:
            plateau = getattr(self, 'plateau', set())
            elev = [[v + 'p' if (r, c) in plateau and v != '.' else v for c, v in enumerate(row)] for r, row in enumerate(self.elev)]
            f.write('\n'.join(head[:1] + ['# Elevation levels 0 (shore) .. 9 (highest summits); . = water; a trailing p = plateau (broad smooth top)']
                               + grid_lines(elev)) + '\n')
        with open(os.path.join(out, slug + '.features.txt'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(head[:1] + ['# . nothing  T town  R road  C cave route  E cave entrance  W water route  L landmark'] + grid_lines(self.features)) + '\n')
        strip = lambda d: {k: v for k, v in d.items() if k not in ('region',) and not k.startswith('_')}
        places = {'towns': [strip(t) for t in self.towns], 'routes': [strip(r) for r in self.routes] + [strip(r) for r in getattr(self, 'sea_routes', [])], 'caves': [strip(c) for c in self.caves],
                  'caverns': [strip(c) for c in self.caverns], 'rivers': [strip(r) for r in self.rivers], 'lakes': getattr(self, 'lakes', []),
                  'landmarks': [strip(l) for l in self.landmarks], 'ports': [strip(p) for p in getattr(self, 'ports', [])], 'forks': getattr(self, 'forks', []),
                  **({'waterfalls': self.waterfalls} if getattr(self, 'waterfalls', None) else {}),
                  **({'craters': self.craters} if getattr(self, 'craters', None) else {})}
        with open(os.path.join(out, slug + '.places.json'), 'w', encoding='utf-8') as f:
            json.dump(places, f, ensure_ascii=False, indent=1)
