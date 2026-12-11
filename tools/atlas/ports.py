"""Landmass: sea areas, ports, ruins and landmark placement."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import (
    CAVERN_REPLACED,
    CAVERN_STRUCTURES,
    PORT_TOWNS,
    RUINS,
    SEA_ROUTE_CLEAR,
    SEA_STRUCTURES,
    SEA_Y,
    STRUCTURE_HEIGHT,
    TILE,
)
from atlas.terrain import (
    LAKE_TOWN_GAP,
    LAKE_TOWN_MIN_R,
    LAKE_TOWN_MOVE,
    PORT_MAX_INLET,
    PORT_OPEN_SEA,
    PORT_SIDES,
    chaikin,
    components,
    value_noise,
)
from atlas.biomes import STRUCTURE_FALLBACKS

class PortsMixin:
    """Landmass methods: ports. Mixed into Landmass (atlas/landmass.py)."""

    # ---------------------------------------------------------------- ports (PORT_TOWNS)
    def sea_areas(self):
        """(tile -> id of its 4-connected ocean area, area sizes)."""
        area, sizes = {}, []
        for r in range(self.rows):
            for c in range(self.cols):
                if self.codes[r][c] != '.' or (r, c) in area:
                    continue
                stack, n = [(r, c)], 0
                area[(r, c)] = len(sizes)
                while stack:
                    a, b = stack.pop(); n += 1
                    for t in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                        if 0 <= t[0] < self.rows and 0 <= t[1] < self.cols and t not in area and self.codes[t[0]][t[1]] == '.':
                            area[t] = len(sizes); stack.append(t)
                sizes.append(n)
        return area, sizes

    def make_ports(self, region, town_tiles):
        """Every PORT_TOWNS town of this region gets open sea along its sea side: a harbour basin in front of the town
        (rounded, two tiles deep, three for a ship) and, if that water isn't part of the open sea, the cheapest natural
        inlet to it (around towns, landmarks, lakes and high ground; crossing a road one tile wide so it bridges it).
        Then the port entry (pier, lighthouse) and the ship landmark."""
        import heapq
        if not hasattr(self, 'ports'):
            self.ports, self.port_report = [], []
        names = [t['name'] for t in self.towns if t['region'] == region and t['name'] in PORT_TOWNS and not t.get('onWater')]
        if not names:
            return
        roads = set()   # land route lines of the whole landmass (roads are laid out later, from these lines)
        for m, xoff in self.regions:
            for rt in m['routes']:
                if rt['mode'] in ('land', 'bridge'):
                    roads.update(self.lt([self.shift_pt(x + xoff, y) for x, y in rt['pts']]))
        lakes = {(r, c) for r, c, _ in self.elevated_water}
        inside = lambda t: 0 <= t[0] < self.rows and 0 <= t[1] < self.cols
        for name in names:
            spec, cells = PORT_TOWNS[name], self.town_cells[name]
            dr, dc = PORT_SIDES[spec['side']]
            lr, lc = abs(dc), abs(dr)                       # along the edge
            along = lambda t: t[0] * lr + t[1] * lc
            out = lambda t: t[0] * dr + t[1] * dc           # how far toward the sea
            groups = defaultdict(list)
            for t in cells:
                groups[along(t)].append(t)
            edge = sorted((max(g, key=out) for g in groups.values()), key=along)
            protected = set(town_tiles) | lakes | {(r, c) for r in range(self.rows) for c in range(self.cols) if self.features[r][c] in ('L', 'C', 'E')}
            carved = []
            def carve(t):
                if inside(t) and t not in protected and self.codes[t[0]][t[1]] != '.':
                    self.codes[t[0]][t[1]] = '.'; self.elev[t[0]][t[1]] = '.'; self.elevY[t[0]][t[1]] = None
                    carved.append(t)
            area, sizes = self.sea_areas()
            open_sea = lambda t: t in area and sizes[area[t]] >= PORT_OPEN_SEA * self.S ** 2
            front = [(r + dr, c + dc) for r, c in edge]
            was_coastal = all(open_sea(t) for t in front)
            # Harbour basin: the row in front of the town, a second (third with a ship) row trimmed at its ends by noise,
            # and a noisy tile beyond each end, so the shore is rounded rather than a rectangle.
            deep = 3 if spec.get('ship') else 2
            for k in range(1, deep + 1):
                for i, (r, c) in enumerate(edge):
                    t = (r + dr * k, c + dc * k)
                    end = i in (0, len(edge) - 1)
                    if t in roads or (k > 1 and end and value_noise(t[0] * 0.8, t[1] * 0.8, self.seed + 91) < 0.45 + 0.15 * k):
                        continue
                    carve(t)
            for r, c in (edge[0], edge[-1]):
                sgn = -1 if (r, c) == edge[0] else 1
                t = (r + dr + lr * sgn, c + dc + lc * sgn)
                if t not in roads and value_noise(t[0] * 0.8, t[1] * 0.8, self.seed + 92) > 0.5:
                    carve(t)
            area, sizes = self.sea_areas()
            water = [t for t in front if inside(t) and self.codes[t[0]][t[1]] == '.']
            inlet = 0
            if water and not any(open_sea(t) for t in water):
                # Cheapest inlet from the basin to the open sea (8-connected; existing water is free).
                seen, prev, best, heap = {}, {}, {}, [(0.0, t) for t in water]
                goal = None
                while heap:
                    d, t = heapq.heappop(heap)
                    if t in seen:
                        continue
                    seen[t] = d
                    if open_sea(t):
                        goal = t; break
                    if d > PORT_MAX_INLET * 4:
                        break
                    for a in (-1, 0, 1):
                        for b in (-1, 0, 1):
                            n = (t[0] + a, t[1] + b)
                            if (a or b) and inside(n) and n not in seen and n not in protected:
                                land = self.codes[n[0]][n[1]] != '.'
                                lvl = int(self.elev[n[0]][n[1]]) if land and self.elev[n[0]][n[1]] != '.' else 0
                                step = (1 + 1.5 * lvl + (6 if n in roads else 0)) if land else 0.05
                                nd = d + step * (1.41 if a and b else 1)
                                if nd < best.get(n, 1e18):
                                    best[n], prev[n] = nd, t
                                    heapq.heappush(heap, (nd, n))
                path = []
                if goal:
                    t = goal
                    while t in prev:
                        path.append(t); t = prev[t]
                    path.append(t)
                    path.reverse()   # basin -> sea
                dug = sum(1 for t in path if self.codes[t[0]][t[1]] != '.')
                if goal and dug <= PORT_MAX_INLET:
                    inlet = dug
                    # Keep it 4-connected (diagonal steps get an orthogonal tile, off the road if possible).
                    full = [path[0]]
                    for a, b in zip(path, path[1:]):
                        if a[0] != b[0] and a[1] != b[1]:
                            o1, o2 = (a[0], b[1]), (b[0], a[1])
                            full.append(o2 if (o1 in roads or o1 in protected) and o2 not in protected else o1)
                        full.append(b)
                    pts = chaikin([(r + 0.0, c + 0.0) for r, c in full], 2)
                    for i, (pr, pc) in enumerate(pts):
                        f = i / max(1, len(pts) - 1)
                        near_road = any((int(round(pr)) + a, int(round(pc)) + b) in roads for a in (-1, 0, 1) for b in (-1, 0, 1))
                        rad = 0.5 if near_road else 0.6 + 1.1 * f + 0.5 * value_noise(pr * 0.5, pc * 0.5, self.seed + 93)
                        k = int(math.ceil(rad))
                        for a in range(-k, k + 1):
                            for b in range(-k, k + 1):
                                t = (int(round(pr)) + a, int(round(pc)) + b)
                                if math.hypot(t[0] - pr, t[1] - pc) <= rad and (not near_road or t in full):
                                    carve(t)
                    for t in full:
                        carve(t)
                else:
                    self.report['warnings'].append(f"{region}: {name} (port): no inlet of at most {PORT_MAX_INLET} tiles reaches the open sea; it stays off the coast.")
            area, sizes = self.sea_areas()
            coastal = any(open_sea(t) for t in front)
            # The pier leaves from the edge tile nearest the middle whose front tile is open sea (not a road or spit).
            mid = min(edge, key=lambda t: (not open_sea((t[0] + dr, t[1] + dc)), abs(edge.index(t) - len(edge) // 2)))
            port = {'name': f'{name} harbour', 'town': name, 'cell': [mid[0] + 1, mid[1] + 1], 'side': spec['side'],
                    'pier': bool(spec.get('pier')), 'lighthouse': spec.get('lighthouse') or False, 'boat': bool(spec.get('boat')), 'region': region}
            if spec.get('pier') and coastal:
                self.ports.append(port)
            ship_tile = None
            if spec.get('ship') and coastal:
                # On open water beside the pier line (a tile or more to the side), in front of the town, as much water around as possible.
                pf = (mid[0] + dr, mid[1] + dc)
                cands = [(r, c) for r in range(pf[0] - 5, pf[0] + 6) for c in range(pf[1] - 5, pf[1] + 6)
                         if open_sea((r, c)) and abs(along((r, c)) - along(pf)) >= 1 and out((r, c)) >= out(pf) and self.features[r][c] in ('.', 'W')]
                if cands:
                    wet = lambda t: sum(1 for a in range(-2, 3) for b in range(-2, 3) if inside((t[0] + a, t[1] + b)) and self.codes[t[0] + a][t[1] + b] == '.')
                    ship_tile = max(cands, key=lambda t: (min(wet(t), 20), -math.hypot(t[0] - pf[0], t[1] - pf[1])))
                    sid = spec['ship']
                    label = sid.split(':')[1].replace('_', ' ').title()
                    self.features[ship_tile[0]][ship_tile[1]] = 'L'
                    self.landmarks.append({'name': label, 'cells': [[ship_tile[0] + 1, ship_tile[1] + 1]], 'structure': [sid], 'placement': 'map',
                                           'allow': [], 'region': region, 'centre': True})
                else:
                    self.report['warnings'].append(f"{region}: no open water beside {name}'s pier for {spec['ship']}.")
            self.port_report.append((region, name, spec, was_coastal, coastal, len(carved), inlet, port['cell'] if port in self.ports else None,
                                     [ship_tile[0] + 1, ship_tile[1] + 1] if ship_tile else None))

    # ---------------------------------------------------------------- ruins and landmarks (RUINS, CAVERN_STRUCTURES)
    def place_ruins(self, m, region, xoff, town_tiles, used):
        if not hasattr(self, 'ruins'):
            self.ruins = []   # (region, site, structure, tile, how) for the report
        sid_of = lambda st: st if isinstance(st, str) else st['id']
        # Cavern floors (once: not again in the final pass for route-end destinations).
        for cv in ([] if getattr(self, '_route_end_pass', False) else list(self.caverns)):
            if cv['region'] != region:
                continue
            rep = next((v for (rg, pre), v in CAVERN_REPLACED.items() if rg == region and cv['name'].startswith(pre)), None)
            if rep:
                rs = [r - 1 for r, _ in cv['cells']]; cs = [c - 1 for _, c in cv['cells']]
                mr, mc = sum(rs) / len(rs), sum(cs) / len(cs)
                spots = [(r - 1, c - 1) for r, c in cv['cells'] if self.features[r - 1][c - 1] != 'T'] or                         [t for t in [self.free_land(int(round(mr)), int(round(mc)), town_tiles)] if t]   # never on a town tile
                if not spots:
                    self.report['skipped'].append(f"{region}: {cv['name']}: no tile off the town for {rep['id']}.")
                    continue
                tile = min(spots, key=lambda t: math.hypot(t[0] - mr, t[1] - mc))
                self.caverns.remove(cv)
                self.add_landmark(cv['name'], tile, rep, region, f"replaces the {cv['name']} cavern")
                used.add(rep['id'])
                continue
            spec = next((v for (rg, pre), v in CAVERN_STRUCTURES.items() if rg == region and cv['name'].startswith(pre)), None)
            if not spec:
                continue
            sid = sid_of(spec)
            opts = spec if isinstance(spec, dict) else {}
            used.add(sid)
            cv['structure'] = [sid] + STRUCTURE_FALLBACKS.get(sid, [])
            if opts.get('sink'):
                cv['sink'] = opts['sink']
            if opts.get('pool'):   # an underground lake round an island (the structure) in the middle, dry ledges at the walls
                cv['pool'] = opts['pool']; cv['island'] = opts.get('island', 18)
                if opts.get('round'): cv['round'] = opts['round']   # a round cave this many blocks in radius
            h = opts.get('roof') or max(cv['height'], STRUCTURE_HEIGHT.get(sid, 8) + 4)
            cv['height'] = h
            # Keep the roof (or the structure, where it rises above the roof) under the ground over every cavern cell.
            grounds = [self.elevY[r - 1][c - 1] if self.elevY[r - 1][c - 1] is not None else SEA_Y - 22 for r, c in cv['cells']]
            rs = [r for r, _ in cv['cells']]; cs = [c for _, c in cv['cells']]
            mr, mc = sum(rs) / len(rs), sum(cs) / len(cs)
            ci = min(range(len(cv['cells'])), key=lambda i: math.hypot(cv['cells'][i][0] - mr, cv['cells'][i][1] - mc))
            need = int(math.ceil(grounds[ci] - min(grounds) + h + 8))
            if opts.get('sink'):   # a structure taller than the roof: only its own top has to stay under the centre's ground
                need = max(need, STRUCTURE_HEIGHT.get(sid, 8) - opts['sink'] + 10)
            if need > cv['depth']:
                self.report['notes'].append(f"{region}: {cv['name']} cavern deepened from {cv['depth']} to {need} blocks for its {h}-block roof.")
                cv['depth'] = need
            self.ruins.append((region, cv['name'], sid, cv['cells'][ci], f"cavern floor, roof {h}, depth {cv['depth']}" + (f", sunk {opts['sink']}" if opts.get('sink') else '')))
        # Surface sites.
        for e in RUINS:
            if e['region'] != region:
                continue
            at, name = e['at'], e['name']
            site = None
            if at[0] == 'legendary':
                p = next((p for p in m['legendary']['points'] if p['code'] == at[1]), None)
                site = self.tile_of(p['x'] + xoff, p['y']) if p else None
            elif at[0] == 'landmark':
                p = next((p for p in m['landmarks'] if p['id'] == at[1]), None)
                site = self.tile_of(p['x'] + xoff, p['y']) if p else None
            elif at[0] == 'point':
                site = self.tile_of(at[1] + xoff, at[2])
            elif at[0] == 'route':
                rt = next((r for r in m['routes'] if r['name'].startswith(at[1])), None)
                if rt:
                    xs = [x for x, _ in rt['pts']]; ys = [y for _, y in rt['pts']]
                    site = self.tile_of(sum(xs) / len(xs) + xoff, sum(ys) / len(ys))
            elif at[0] == 'town':
                site = self.near_town(at[1], at[2], town_tiles) if at[1] in self.town_cells else None
            elif at[0] == 'route_end':
                rt = next((r for r in self.routes if r.get('region') == region and r['name'] == at[1]), None)                     or next((r for r in self.routes if r['name'] == at[1]), None)                     or next((r for r in self.routes if r['name'].startswith(at[1].split(' (')[0])), None)   # other scale's split
                if rt:
                    rc = rt['path'][at[2]]
                    site = (rc[0] - 1, rc[1] - 1)
            elif at[0] == 'structure':
                l = next((l for l in self.landmarks if l['region'] == region and l['structure'][0] == at[1]), None)
                site = (l['cells'][0][0] - 1, l['cells'][0][1] - 1) if l else None
            if site is None and at[0] == 'route_end' and not getattr(self, '_route_end_pass', False):
                # the route may be laid later (links between regions): try again once every region is done
                self.deferred_ruins = getattr(self, 'deferred_ruins', []) + [(m, region, xoff, town_tiles, e)]
                continue
            if site is None:
                self.report['skipped'].append(f"{region}: {name}: its site {at} isn't in the atlas or has no free land.")
                continue
            tile, how = site, 'at its atlas spot'
            if e.get('structure'):
                mode = e.get('mode', ('land',))
                if at[0] == 'town':
                    how = f'beside {at[1]}'
                elif mode[0] == 'water':
                    for k in range(mode[1], 0, -1):   # less clear water where the map is small (test scale)
                        tile, how = self.open_water(site[0], site[1], k), f'on open water ({k} tiles clear)'
                        if tile:
                            break
                elif mode[0] == 'island':
                    tile, how = (None if e.get('islet') else self.small_island(site[0], site[1], town_tiles)) or self.make_islet(site[0], site[1], name, region), 'on an island'
                elif e.get('crater'):   # a crater keeps its lava off towns and route junctions (M-02)
                    tile = self.crater_spot(site[0], site[1], e['crater'], town_tiles)
                    if tile != site:
                        how = 'moved off the roads and towns its lava would cover'
                else:
                    tile = self.free_land(site[0], site[1], town_tiles)
                if tile is None:
                    self.report['skipped'].append(f"{region}: no spot for {name} ({sid_of(e['structure'])}).")
                    continue
                d = max(abs(tile[0] - site[0]), abs(tile[1] - site[1]))
                self.add_landmark(name, tile, e['structure'], region, how + (f', {d} tile(s) from the atlas spot' if d and at[0] != 'town' else ''))
                used.add(sid_of(e['structure']))
            if e.get('crater'):
                cr = e['crater']
                self.lakes.append({'name': f'{name} crater lake', 'crater': True, 'circle': [tile[0] + 1, tile[1] + 1, cr['radius']],
                                   'below': cr['below'], 'bank': cr['bank'], 'depth': cr['depth'],
                                   **({'fluid': cr['fluid']} if cr.get('fluid') else {})})
                self.ruins.append((region, name, '(crater lake)', [tile[0] + 1, tile[1] + 1],
                                   f"round lake r={cr['radius']}, water {cr['below']} below the rim, {cr['bank']}-block slopes, {cr['depth']} deep"))
            if e.get('cluster'):
                radius, members = e['cluster']
                spots = self.ring_spots(tile, len(members), radius / TILE, town_tiles)
                for k, (st, sp) in enumerate(zip(members, spots)):
                    self.add_landmark(f'{name} ({k + 2})' if e.get('structure') else f'{name} ({k + 1})', sp, st, region,
                                      f'cluster within {radius} blocks of {name}')
                if len(spots) < len(members):
                    self.report['skipped'].append(f"{region}: {name} cluster: free land for only {len(spots)} of {len(members)} pieces ({', '.join(sid_of(x) for x in members[len(spots):])}).")

    def add_landmark(self, name, tile, st, region, how):
        sid = st if isinstance(st, str) else st['id']
        lm = {'name': name, 'cells': [[tile[0] + 1, tile[1] + 1]], 'structure': [sid] + STRUCTURE_FALLBACKS.get(sid, []), 'placement': 'map', 'allow': [], 'region': region}
        if isinstance(st, dict):
            lm.update({k: st[k] for k in ('anchor', 'depth', 'without', 'centre') if k in st})
        self.features[tile[0]][tile[1]] = 'L'
        self.landmarks.append(lm)
        extra = ', '.join(f'{k} {st[k]}' for k in ('anchor', 'depth', 'without', 'centre') if isinstance(st, dict) and k in st)
        self.ruins.append((region, name, sid, lm['cells'][0], how + (f' ({extra})' if extra else '')))

    def crater_spot(self, r, c, cr, town_tiles, maxrad=4):
        """A crater lake's centre: the free land tile within maxrad of its atlas spot (r, c) whose lava disc (radius plus
        a 16-block margin) covers the fewest road and town tiles; the nearest, then the highest ground, among equals.
        Never a town or road tile itself. The atlas spot wins when its disc is clear."""
        keep = (cr['radius'] + 16) / TILE + 0.5
        k = int(math.ceil(keep))
        def covered(r0, c0):
            n = 0
            for rr in range(r0 - k, r0 + k + 1):
                for cc in range(c0 - k, c0 + k + 1):
                    if 0 <= rr < self.rows and 0 <= cc < self.cols and math.hypot(rr - r0, cc - c0) <= keep                             and (self.features[rr][cc] in ('R', 'T') or (rr, cc) in town_tiles):
                        n += 1
            return n
        def level(rr, cc):
            v = self.elev[rr][cc]
            return int(v[0]) if v and v[0].isdigit() else 0
        cands = [(rr, cc) for rr in range(r - maxrad, r + maxrad + 1) for cc in range(c - maxrad, c + maxrad + 1)
                 if 0 <= rr < self.rows and 0 <= cc < self.cols and self.is_land(rr, cc)
                 and self.features[rr][cc] == '.' and (rr, cc) not in town_tiles]
        if not cands:
            return self.free_land(r, c, town_tiles)
        best = min(cands, key=lambda t: (covered(*t), round(math.hypot(t[0] - r, t[1] - c)), -level(*t)))
        if covered(r, c) == 0 and (r, c) in cands:
            best = (r, c)
        n = covered(*best)
        if n:
            self.report['warnings'].append(f"{self.name}: crater at {(best[0] + 1, best[1] + 1)}: its lava still covers {n} road/town tile(s); "
                                           f"no spot within {maxrad} tiles of {(r + 1, c + 1)} is clear")
        return best

    def free_land(self, r, c, town_tiles, maxrad=6):
        for rad in range(0, maxrad):
            ring = [(rr, cc) for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1) if max(abs(rr - r), abs(cc - c)) == rad]
            ring.sort(key=lambda t: math.hypot(t[0] - r, t[1] - c))
            for rr, cc in ring:
                if self.is_land(rr, cc) and self.features[rr][cc] == '.' and (rr, cc) not in town_tiles:
                    return (rr, cc)
        return None

    def ring_spots(self, centre, n, radius_tiles, town_tiles):
        """Up to n free land tiles within radius_tiles (at least 1) of centre, spread apart (farthest-point picks)."""
        R = max(1.0, radius_tiles)
        r0, c0 = centre
        k = int(math.ceil(R)) + 1
        cands = [(r, c) for r in range(r0 - k, r0 + k + 1) for c in range(c0 - k, c0 + k + 1)
                 if (r, c) != centre and math.hypot(r - r0, c - c0) <= R + 0.5 and self.is_land(r, c)
                 and self.features[r][c] == '.' and (r, c) not in town_tiles]
        chosen = []
        for _ in range(n):
            if not cands:
                break
            best = max(cands, key=lambda t: (min(math.hypot(t[0] - a, t[1] - b) for a, b in chosen + [centre]),
                                             -abs(math.hypot(t[0] - r0, t[1] - c0) - R)))
            chosen.append(best); cands.remove(best)
        return chosen

    def keep_lake_off_towns(self, lake, town_tiles):
        """T-12: a round lake keeps LAKE_TOWN_GAP blocks of shore between its water and every town footprint. Lakes are
        wilderness and grow with the map (S^2) while towns keep their size, so at the normal scale Lake Verity's water
        reached 101 blocks into Twinleaf. The lake moves (at most LAKE_TOWN_MOVE) and if need be shrinks (to no less than
        LAKE_TOWN_MIN_R of its radius) by the least it takes to clear every town without putting more of it over the sea. The water shape is the mod's (Places.roundInside, the same wobble), so the check is exact."""
        r0, c0, rad = lake['circle']
        h = 0
        for ch in lake['name']:
            h = (31 * h + ord(ch)) & 0xFFFFFFFF
        h = h - (1 << 32) if h >= 1 << 31 else h
        wob = lambda a: 1 + 0.11 * math.sin(3 * a + (h & 7)) + 0.07 * math.sin(5 * a + ((h >> 3) & 7)) + 0.05 * math.sin(2 * a + ((h >> 6) & 7))
        # every town's planned footprint (plan_towns), not only those of the regions laid so far: the lakes are made in the
        # first region's pass (Kanto's Cerulean was missed beside Kanto's lake)
        tiles = set(town_tiles) | {tuple(x) for p_ in self.town_plan.values() for x in p_[3]}
        near = (rad * 1.25 + LAKE_TOWN_GAP + LAKE_TOWN_MOVE) / TILE + 1.5
        pts = [(r + fr, c + fc) for r, c in tiles if math.hypot(r + 0.5 - (r0 - 0.5), c + 0.5 - (c0 - 0.5)) < near
               for fr in (0, 0.25, 0.5, 0.75, 1) for fc in (0, 0.25, 0.5, 0.75, 1)]
        def reach(cr, cc, rd):   # blocks the water plus its gap reaches into the nearest town (<= 0: clear)
            lr, lc, w = cr - 0.5, cc - 0.5, -1e9
            for pr, pc in pts:
                dz, dx = (pr - lr) * TILE, (pc - lc) * TILE
                d = math.hypot(dx, dz)
                if d < rd * 1.25 + LAKE_TOWN_GAP:
                    w = max(w, rd * wob(math.atan2(dz, dx)) + LAKE_TOWN_GAP - d)
            return w
        def sea(cr, cc, rd):   # share of the water over sea tiles
            n = s = 0
            lr, lc, k = cr - 0.5, cc - 0.5, rd / TILE
            for i in range(-12, 13):
                for j in range(-12, 13):
                    pr, pc = lr + i / 12 * k, lc + j / 12 * k
                    if i * i + j * j > 144:
                        continue
                    r, c = int(math.floor(pr)), int(math.floor(pc))
                    n += 1
                    s += not (0 <= r < self.rows and 0 <= c < self.cols) or self.codes[r][c] == '.'
            return s / max(1, n)
        before = reach(r0, c0, rad)
        if before <= 0:
            return True
        if (int(math.floor(r0 - 0.5)), int(math.floor(c0 - 0.5))) in tiles:   # its middle is a town's ground: no lake
            self.report['warnings'].append(f"{self.name}: {lake['name']} (radius {int(rad)}) has its middle under a town footprint; it is left out (T-12).")
            return False
        sea0 = sea(r0, c0, rad)
        # Every spot within LAKE_TOWN_MOVE and radius down to LAKE_TOWN_MIN_R that clears the towns with no more of the
        # lake over the sea; the cheapest wins: a move costs its share of the radius, a shrink 1.5 times its share.
        best = None
        for f in range(20, int(LAKE_TOWN_MIN_R * 20) - 1, -1):
            rd = rad * f / 20
            for step in range(0, int(LAKE_TOWN_MOVE / TILE * 20) + 1):
                s = step / 20
                cost = s * TILE / rad + 1.5 * (1 - f / 20)
                if best and cost >= best[0]:
                    break
                for k in range(24 if step else 1):
                    a = k * math.pi / 12
                    cr, cc = r0 + s * math.sin(a), c0 + s * math.cos(a)
                    if reach(cr, cc, rd) > 0 or sea(cr, cc, rd) > sea0 + 0.01:
                        continue
                    best = (cost, cr, cc, rd, s)
                    break
        if best:
            _, cr, cc, rd, s = best
            lake['circle'] = [round(cr, 2), round(cc, 2), int(rd)]
            self.report['notes'].append(f"{self.name}: {lake['name']} moved {s * TILE:.0f} blocks" + (f", radius {int(rad)} to {int(rd)}," if rd < rad else '')
                                        + f" to keep {LAKE_TOWN_GAP} blocks of shore from the towns its water reached ({before - LAKE_TOWN_GAP:.0f} blocks in) (T-12).")
            return True
        self.report['warnings'].append(f"{self.name}: {lake['name']} reaches {before - LAKE_TOWN_GAP:.0f} blocks into a town and no move or shrink clears it (T-12).")
        return True

    def near_town(self, tname, hint, town_tiles):
        """Free land 2 tiles (else 1, 3, 4) from the town's edge, as far as possible toward hint (dx, dy)."""
        cells = self.town_cells[tname]
        cr = sum(r for r, _ in cells) / len(cells); cc = sum(c for _, c in cells) / len(cells)
        dist = lambda rr, c2: min(max(abs(rr - r), abs(c2 - c)) for r, c in cells)
        ext = getattr(self, 'ext_tiles', set())   # never on a LAND_EXTENSIONS islet across the water (Cinnabar / Seafoam)
        for want in (2, 1, 3, 4):
            cands = [(rr, c2) for rr in range(int(cr) - 8, int(cr) + 9) for c2 in range(int(cc) - 8, int(cc) + 9)
                     if self.is_land(rr, c2) and (rr, c2) not in town_tiles and self.features[rr][c2] == '.' and dist(rr, c2) == want
                     and (rr, c2) not in ext]
            if cands:
                return max(cands, key=lambda t: (t[1] - cc) * hint[0] + (t[0] - cr) * hint[1])
        return None

    def place_near_town(self, name, tname, hint, sid, region, town_tiles, roadside=False):
        """Free land tile 2 tiles (else 1, 3, 4) from the town's edge in the hinted direction (dx, dy): in the biome
        family of the land around the town where possible, then as straight along the hint as possible (playtest
        2026-12-01: Valley Windworks drifted north-east into another biome instead of standing due east of Floaroma).
        roadside: beside a road first (a route's Day Care stands on its route), before the biome."""
        cells = self.town_cells[tname]
        cr = sum(r for r, _ in cells) / len(cells)
        cc = sum(c for _, c in cells) / len(cells)
        dist = lambda rr, cc_: min(max(abs(rr - r), abs(cc_ - c)) for r, c in cells)
        fam_at = lambda rr, cc_: self.family(self.codes[rr][cc_]) if self.codes[rr][cc_] in self.B else None
        ring = [fam_at(rr, c2) for rr in range(int(cr) - 8, int(cr) + 9) for c2 in range(int(cc) - 8, int(cc) + 9)
                if 0 <= rr < self.rows and 0 <= c2 < self.cols and dist(rr, c2) == 1 and fam_at(rr, c2) not in (None, 'ocean')]
        home = Counter(ring).most_common(1)[0][0] if ring else None
        norm = math.hypot(*hint) or 1
        along = lambda t: ((t[1] - cc) * hint[0] + (t[0] - cr) * hint[1]) / norm
        off = lambda t: abs((t[1] - cc) * hint[1] - (t[0] - cr) * hint[0]) / norm
        for want in (2, 1, 3, 4):
            cands = [(rr, c2) for rr in range(int(cr) - 8, int(cr) + 9) for c2 in range(int(cc) - 8, int(cc) + 9)
                     if 0 <= rr < self.rows and 0 <= c2 < self.cols and self.is_land(rr, c2)
                     and (rr, c2) not in town_tiles and self.features[rr][c2] == '.' and dist(rr, c2) == want
                     and (rr, c2) not in getattr(self, 'ext_tiles', set())]
            if cands:
                ahead = [t for t in cands if along(t) > 0] or cands
                by_road = lambda t: roadside and any(0 <= t[0] + a < self.rows and 0 <= t[1] + b < self.cols and self.features[t[0] + a][t[1] + b] == 'R'
                                                     for a in (-1, 0, 1) for b in (-1, 0, 1))
                best = max(ahead, key=lambda t: (by_road(t) and off(t) <= 1.5, fam_at(*t) == home, along(t) - 1.5 * off(t)))
                self.features[best[0]][best[1]] = 'L'
                self.landmarks.append({'name': name, 'cells': [[best[0] + 1, best[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})
                if roadside:   # the door (the template's north side) turned to face the road beside it
                    for (a, b_), turn in (((-1, 0), None), ((0, 1), 'clockwise_90'), ((1, 0), 'clockwise_180'), ((0, -1), 'counterclockwise_90')):
                        rr, c2 = best[0] + a, best[1] + b_
                        if 0 <= rr < self.rows and 0 <= c2 < self.cols and self.features[rr][c2] == 'R':
                            if turn:
                                self.landmarks[-1]['rotation'] = turn
                            break
                self.story.append((region, sid, tname, f'landmark at tile [{best[0] + 1}, {best[1] + 1}], {want} tile(s) from the town edge'
                                   + ('' if fam_at(*best) == home else f', outside the town surroundings ({home})')))
                return
        self.report['skipped'].append(f"{region}: no free land near {tname} for {name} ({sid}).")

    def place_landmark(self, name, x, y, sid, region, town_tiles):
        r, c = self.tile_of(x, y)
        if sid in SEA_STRUCTURES:
            best = self.open_water(r, c, SEA_STRUCTURES[sid], route_clear=SEA_ROUTE_CLEAR)
            if best:
                return self.put_landmark(name, best, (r, c), sid, region,
                                         f'on open water (a sea structure, {self.route_gap(*best)} tiles from the nearest sea route)')
        elif re.search(r'\bisl(and|e)', name.lower()):
            best = self.small_island(r, c, town_tiles) or self.make_islet(r, c, name, region)
            if best:
                return self.put_landmark(name, best, (r, c), sid, region, 'on an island')
        return self.place_on_land(name, r, c, sid, region, town_tiles)

    def put_landmark(self, name, best, orig, sid, region, how):
        d = max(abs(best[0] - orig[0]), abs(best[1] - orig[1]))
        self.report['notes'].append(f"{region}: {name} ({sid}) placed {how}" + (f", {d} tile(s) from its atlas spot." if d else "."))
        self.features[best[0]][best[1]] = 'L'
        self.landmarks.append({'name': name, 'cells': [[best[0] + 1, best[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})

    def route_gap(self, r, c, cap=40):
        """Tiles (Chebyshev) from (r, c) to the nearest Surf route tile ('W'), up to cap."""
        for d in range(cap + 1):
            for a in range(r - d, r + d + 1):
                for b in range(c - d, c + d + 1):
                    if max(abs(a - r), abs(b - c)) == d and 0 <= a < self.rows and 0 <= b < self.cols and self.features[a][b] == 'W':
                        return d
        return cap

    def open_water(self, r, c, k, route_clear=0):
        """Nearest ocean tile with k tiles of ocean all around it (and at least route_clear tiles from any sea route)."""
        def clear(rr, cc):
            return all(0 <= a < self.rows and 0 <= b < self.cols and self.codes[a][b] == '.'
                       for a in range(rr - k, rr + k + 1) for b in range(cc - k, cc + k + 1))                 and (not route_clear or self.route_gap(rr, cc, route_clear) >= route_clear)
        for rad in range(0, 40):
            ring = [(rr, cc) for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1) if max(abs(rr - r), abs(cc - c)) == rad]
            ring.sort(key=lambda t: math.hypot(t[0] - r, t[1] - c))
            for rr, cc in ring:
                if clear(rr, cc):
                    return (rr, cc)
        return None

    def small_island(self, r, c, town_tiles):
        """Nearest free land tile (within 8 tiles) on a small island rather than the mainland."""
        if not hasattr(self, '_island_of'):
            self._island_of = {}
            for grp in components(self.land_tiles()):
                for t in grp:
                    self._island_of[t] = len(grp)
        ext = getattr(self, 'ext_tiles', set())   # LAND_EXTENSIONS islets (Seafoam, Mirage Island...) belong to their own place
        cands = [(rr, cc) for rr in range(r - 8, r + 9) for cc in range(c - 8, c + 9)
                 if self._island_of.get((rr, cc), 10 ** 9) <= 400 * self.S ** 2 and (rr, cc) not in town_tiles and self.features[rr][cc] == '.'
                 and (rr, cc) not in ext]
        return min(cands, key=lambda t: math.hypot(t[0] - r, t[1] - c)) if cands else None

    def make_islet(self, r, c, name, region):
        """No island near an 'island' site: raise a small one (natural biomes) on open water and use its centre."""
        spot = self.open_water(r, c, 3)
        if not spot:
            return None
        sr, sc = spot
        for rr in range(sr - 1, sr + 2):
            for cc in range(sc - 1, sc + 2):
                if abs(rr - sr) + abs(cc - sc) <= 1 or value_noise(rr * 0.9, cc * 0.9, self.seed) > 0.4:
                    self.codes[rr][cc] = '~'
                    self.elev[rr][cc] = '1'
                    self.elevY[rr][cc] = SEA_Y + 4
        self.report['notes'].append(f"{region}: raised a small island for {name}.")
        return spot

    def place_on_land(self, name, r, c, sid, region, town_tiles):
        # Never on a town or road tile; walk outward to the nearest free land tile.
        best = None
        for rad in range(0, 6):
            for rr in range(r - rad, r + rad + 1):
                for cc in range(c - rad, c + rad + 1):
                    if max(abs(rr - r), abs(cc - c)) != rad:
                        continue
                    if self.is_land(rr, cc) and self.features[rr][cc] in ('.',):
                        best = (rr, cc); break
                if best: break
            if best: break
        if not best:
            if self.features[r][c] in ('.', 'W') and 0 <= r < self.rows and 0 <= c < self.cols:
                best = (r, c)   # a site out at sea: place it on the water tile
                self.report['warnings'].append(f"{region}: {name} ({sid}) is out at sea in the atlas, so it's placed on open water; check how that structure looks there.")
            else:
                self.report['skipped'].append(f"{region}: no free tile for {name} ({sid}).")
                return
        if best != (r, c):
            self.report['notes'].append(f"{region}: {name} moved {max(abs(best[0]-r), abs(best[1]-c))} tile(s) off a town/road/water tile.")
        self.features[best[0]][best[1]] = 'L'
        self.landmarks.append({'name': name, 'cells': [[best[0] + 1, best[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})

    def cave_style(self, m, name):
        cs = next((c for c in m['caveSystems'] if c['name'].split(' ')[0].lower() in name.lower() or name.lower().split('/ ')[-1].strip() in c['name'].lower()), None)
        ids = ' '.join(self.B[b][1] for b in (cs or {}).get('biomes', []) if b in self.B)
        if re.search(r'ice|frost|frozen|snow', ids + ' ' + name.lower()): return 'ice'
        if re.search(r'sulfur|thermal|volcan|magma|mantle', ids): return 'volcanic'
        if re.search(r'amethyst|crystal|geode', ids + ' ' + name.lower()): return 'crystal'
        if re.search(r'deep_dark|dark', ids + ' ' + name.lower()): return 'dark'
        if re.search(r'desert|sand', ids): return 'sand'
        return 'stone'
