"""Landmass: cave mouths, connectors and set cave routes (Indigo Plateau)."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import ACCESS_GRADE, ACCESS_REACH, CONNECTOR_MAX, FRONT, GAP, LANDMARK_PADS, TILE, TURN
from atlas.terrain import CAVERN_ACCESS_REACH

class CavesMixin:
    """Landmass methods: caves. Mixed into Landmass (atlas/landmass.py)."""

    def mouths_out_of_caverns(self):
        """Every cave route opens on the surface at both ends, as in the games: a route whose end tile lay on a cavern tile
        led down into that cavern and stopped (Mt. Moon ended in Cerulean Cave, Ice Path in Dragon's Den), and the road on
        that side was pinned to the cavern floor. Each mouth also moves out of a town to the first tile past it (a mouth
        inside a town raised its mound over the town's ground), and becomes that route's E tile, so a road crossing it is
        pinned to the mouth. The end tiles, and the town tiles cut off, leave any cavern; a route still crossing a cavern
        on its way passes through it."""
        town_tiles = {tuple(x) for t in self.towns for x in t['cells']}
        for cv in self.caves:
            p = [tuple(x) for x in cv['path']]
            i, j = 0, len(p) - 1
            while i < j and p[i] in town_tiles: i += 1
            while j > i and p[j] in town_tiles: j -= 1
            ends = set(p[:i + 1]) | set(p[j:])
            if j - i >= 1 and (i, j) != (0, len(p) - 1):
                cv['path'] = [list(x) for x in p[i:j + 1]]
                cv['entrances'] = [list(p[i]), list(p[j])]
                for k in (i, j):
                    self.features[p[k][0] - 1][p[k][1] - 1] = 'E'
            for cvn in self.caverns:
                if cvn.get('region', cv['region']) != cv['region']:
                    continue
                kept = [x for x in cvn['cells'] if tuple(x) not in ends]
                if len(kept) < len(cvn['cells']):
                    self.report['notes'].append(f"{cv['region']}: {cv['name']}: end tile left the {cvn['name']} cavern, so the route opens on the surface.")
                    cvn['cells'] = kept

    def island_boat(self, cvn, town, mouth, N8, inside):
        """caveSystems[].boatFrom: a sea route over open water from the town's shore to the sea beside the island's cave mouth."""
        sea = lambda q: inside(*q) and not self.is_land(*q)
        tcells = set(self.town_cells.get(town, []))
        goal = {(mouth[0] + a, mouth[1] + b) for a, b in N8 if sea((mouth[0] + a, mouth[1] + b))}
        start = [(r + a, c + b) for r, c in tcells for a, b in N8 if sea((r + a, c + b))]
        prev = {q: None for q in start}
        frontier, end = list(prev), None
        while frontier and end is None:
            nxt = []
            for q in frontier:
                if q in goal:
                    end = q
                    break
                for a, b in N8:
                    n = (q[0] + a, q[1] + b)
                    if n not in prev and sea(n):
                        prev[n] = q; nxt.append(n)
            frontier = nxt
        if end is None:
            self.report['warnings'].append(f"{cvn['region']}: no open water from {town} to {cvn['name']}'s mouth; no boat route (boatFrom).")
            return
        path, q = [], end
        while q is not None:
            path.append(q); q = prev[q]
        path.reverse()
        # keep the corners: a sea route is a polyline
        pts = [path[0]] + [q for i, q in enumerate(path[1:-1], 1)
                           if (q[0] - path[i - 1][0], q[1] - path[i - 1][1]) != (path[i + 1][0] - q[0], path[i + 1][1] - q[1])] + [path[-1]]
        self.sea_routes.append({'name': f"{town}–{cvn['name']} boat", 'kind': 'sea', 'region': cvn['region'],
                                'pts': [[r + 0.5, c + 0.5] for r, c in pts]})
        self.report['notes'].append(f"{cvn['region']}: boat route from {town} to {cvn['name']}: {len(path)} sea tiles (boatFrom).")

    def detour_passage(self, cells, tgt, need, passable, surface_ok, towns0, N8):
        """An entrance passage for a deep cavern under a small island (Sootopolis, Iron Island): no land on it lies a
        passage's length from the cavern, so the passage leaves the cavern, runs out under the sea to a turning tile and
        comes back up to a mouth beside the target. Returns the path (cavern tile first) or None."""
        def bfs(seeds, cap, avoid=()):
            dist, par = {}, {}
            frontier = []
            for q, p in seeds:
                if q not in dist:
                    dist[q], par[q] = 1, p
                    frontier.append(q)
            for d in range(2, cap + 1):
                nxt = []
                for q in frontier:
                    for a, b in N8:
                        n = (q[0] + a, q[1] + b)
                        if n not in dist and n not in cells and n not in avoid and passable(n):
                            dist[n], par[n] = d, q
                            nxt.append(n)
                frontier = nxt
            return dist, par
        cap = need + CAVERN_ACCESS_REACH
        dc, pc = bfs([((r + a, c + b), (r, c)) for r, c in cells for a, b in N8
                      if (r + a, c + b) not in cells and passable((r + a, c + b))], cap)
        mouths = sorted((q for q in dc if surface_ok(*q) and self.features[q[0]][q[1]] in ('.', 'R')
                         and (q in tgt or any((q[0] + a, q[1] + b) in tgt for a, b in N8))), key=lambda q: dc[q])
        for m in mouths:
            dm, pm = bfs([(m, None)], cap)
            best = None
            for v, k in dm.items():
                if v in dc and k + dc[v] - 1 >= need and v not in towns0:
                    leg_a = [v]
                    while leg_a[-1] not in cells:
                        leg_a.append(pc[leg_a[-1]])
                    leg_b, q = [], pm[v]
                    while q is not None:
                        leg_b.append(q); q = pm[q]
                    if set(leg_a) & set(leg_b):
                        continue
                    if best is None or len(leg_a) + len(leg_b) < len(best[0]) + len(best[1]):
                        best = (leg_a, leg_b)
            if best:
                return list(reversed(best[0])) + best[1]
        return None

    def cave_connectors(self):
        """Every cavern can be reached: a cavern no cave route passes through gets an entrance passage, a short cave route
        from its edge up to a surface mouth near a route or town, long enough to climb from the cavern floor at about
        ACCESS_GRADE. No road is added to a mouth (no branches off the routes)."""
        towns0 = {(r, c) for cells in self.town_cells.values() for r, c in cells}
        lakes0 = {(r - 1, c - 1) for lk in getattr(self, 'lakes', []) for r, c in lk.get('cells', [])}
        lvl = lambda r, c: int(self.elev[r][c]) if self.elev[r][c] not in ('.', None) else 0
        N8 = [(-1, -1), (-1, 0), (-1, 1), (0, -1), (0, 1), (1, -1), (1, 0), (1, 1)]
        inside = lambda r, c: 0 <= r < self.rows and 0 <= c < self.cols
        def road_tiles():
            return {(r - 1, c - 1) for rt in self.routes if rt.get('kind', 'road') == 'road' for r, c in rt['path']}
        def by_town(r, c):
            return any((r + a, c + b) in towns0 for a, b in N8)
        def surface_ok(r, c):   # a tile a road or a mouth may use
            return inside(r, c) and self.is_land(r, c) and (r, c) not in towns0 and (r, c) not in lakes0 \
                and self.features[r][c] in ('.', 'R', 'E', 'C')
        def road_gap(r, c, roads, cap):
            """Tiles from (r, c) to the nearest road tile or town edge over surface tiles, or None past cap."""
            seen, frontier = {(r, c)}, [(r, c)]
            for d in range(cap + 1):
                nxt = []
                for a, b in frontier:
                    if (a, b) in roads or by_town(a, b):
                        return d
                    for da, db in N8:
                        q = (a + da, b + db)
                        if q not in seen and surface_ok(*q):
                            seen.add(q); nxt.append(q)
                frontier = nxt
            return None
        cavern_of = {}
        for cvn in self.caverns:
            for r, c in cvn['cells']:
                cavern_of[(r - 1, c - 1)] = cvn
        def target_tiles(spec):
            """caveSystems[].access target -> (tiles, has_road): the route's or town's tiles, 0-based."""
            if spec.startswith('town:'):
                return set(self.town_cells.get(spec[5:], [])), True
            exact = spec.startswith('=')
            name = spec.lstrip('=')
            hit = lambda n: n == name or (not exact and n.startswith(name + ' ('))
            tiles = {(r - 1, c - 1) for rt in self.routes if rt.get('kind', 'road') == 'road' and hit(rt['name']) for r, c in rt['path']}
            has_road = bool(tiles)
            for sr in getattr(self, 'sea_routes', []):
                if hit(sr['name']) and sr.get('pts'):
                    for p0, p1 in zip(sr['pts'], sr['pts'][1:] or sr['pts']):
                        n = max(1, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) * 2))
                        for k in range(n + 1):
                            tiles.add((int(p0[0] + (p1[0] - p0[0]) * k / n), int(p0[1] + (p1[1] - p0[1]) * k / n)))
            return tiles, has_road
        def target_gap(r, c, tiles, cap):
            """Tiles from (r, c) over surface tiles to one beside the target, or None past cap."""
            seen, frontier = {(r, c)}, [(r, c)]
            for d in range(cap + 1):
                nxt = []
                for a, b in frontier:
                    if (a, b) in tiles or any((a + x, b + y) in tiles for x, y in N8):
                        return d
                    for da, db in N8:
                        q = (a + da, b + db)
                        if q not in seen and surface_ok(*q):
                            seen.add(q); nxt.append(q)
                frontier = nxt
            return None
        passages = 0
        passages = self.from_cave_routes(passages, surface_ok, towns0)
        passages = self.cavern_entrances(N8, cavern_of, inside, lakes0, lvl, passages, road_gap, road_tiles, surface_ok, target_gap, target_tiles, towns0)
        # No roads are added to cave mouths: a route goes where the map says, with no branches (maintainer, 2026-12-06:
        # "Routes go to where they are supposed to, no forks unless they go multiple places").
        if passages:
            self.report['notes'].append(f"{self.name}: {passages} cavern entrance passage(s) (cave_connectors).")

    def from_cave_routes(self, passages, surface_ok, towns0):
        """0. Routes that start inside a cavern (routes[].fromCave): see the comment inside."""
        # 0. Routes that start inside a cavern (routes[].fromCave): the start of the route, up to its first tile clear of
        # towns, is cut off, and a passage runs back from that tile along the old line into the cavern.
        for region, rname, cname in [(m['name'], f"Route {rt['name']}", rt['fromCave']) for m, _ in self.regions for rt in m['routes'] if rt.get('fromCave')]:
            cvn = next((v for v in self.caverns if v['name'] == cname and v.get('region') == region), None)
            parts = [rt for rt in self.routes if rt.get('region') == region and rt.get('kind', 'road') == 'road'
                     and (rt['name'] == rname or rt['name'].startswith(rname + ' ('))]
            if not cvn or not parts:
                continue
            cells = {(r - 1, c - 1) for r, c in cvn['cells']}
            line = [(r - 1, c - 1, i) for i, rt in enumerate(parts) for r, c in rt['path']]
            near_town = lambda r, c: any((r + a, c + b) in towns0 for a in range(-3, 4) for b in range(-3, 4))
            need = max(2, math.ceil(cvn['depth'] / ACCESS_GRADE / TILE))
            # the mouth: the first tile past every town tile on the line, at least `need` tiles on
            first = min(self.town_cells.items(), key=lambda kv: min(max(abs(r - line[0][0]), abs(c - line[0][1])) for r, c in kv[1]))[1]
            near_town = lambda r, c: any(max(abs(r - a), abs(c - b)) <= 3 for a, b in first)
            last_town = max((k for k, (r, c, _) in enumerate(line[:len(line) // 2]) if near_town(r, c)), default=-1)
            k = last_town + 1
            j = None
            if k < len(line):
                p0 = next(i for i in range(len(line)) if line[i][2] == line[k][2])   # the passage stays on one part (no jumps)
                k = max(k, p0 + need)
                if k < len(line) and line[k][2] == line[p0][2]:
                    j = next((j for j in range(k - need, p0 - 1, -1) if (line[j][0], line[j][1]) in cells and (line[j][0], line[j][1]) not in towns0), None)
                    # The cavern was shrunk (CAVERN_AREA) and may no longer reach this stretch of the line: the passage
                    # then leaves it where the unshrunk cave lay and runs on to the cavern's nearest tile (below).
                    full = {(r - 1, c - 1) for r, c in cvn.get('_full', [])}
                    if j is None:
                        j = next((j for j in range(k - need, p0 - 1, -1) if (line[j][0], line[j][1]) in full and (line[j][0], line[j][1]) not in towns0), None)
            if j is None or not surface_ok(line[k][0], line[k][1]):
                self.report['warnings'].append(f"{region}: {rname} does not run out of {cname} clear of towns; left as it is (fromCave).")
                continue
            path = [(r, c) for r, c, _ in line[j:k + 1]]
            own = {(r - 1, c - 1) for r, c in cvn['cells']}
            while path[0] not in own:   # on to the shrunk cavern, a tile at a time
                r0, c0 = path[0]
                tr, tc = min(own, key=lambda q: math.hypot(q[0] - r0, q[1] - c0))
                path.insert(0, (r0 + (tr > r0) - (tr < r0), c0 + (tc > c0) - (tc < c0)))
            dropped = {(r, c) for r, c, _ in line[:k]}
            for idx, rt in enumerate(parts):
                keep = [[r + 1, c + 1] for kk, (r, c, i) in enumerate(line) if i == idx and kk >= k]
                if keep:
                    rt['path'] = keep
                else:
                    self.routes.remove(rt)
            still = {(r - 1, c - 1) for rt in self.routes if rt.get('kind', 'road') == 'road' for r, c in rt['path']}
            for r, c in dropped - still:
                if self.features[r][c] == 'R':
                    self.features[r][c] = '.'
            for kk, (r, c) in enumerate(path[1:], 1):
                if kk == len(path) - 1:
                    self.features[r][c] = 'E'
                elif self.features[r][c] == '.':
                    self.features[r][c] = 'C'
            self.caves.append({'name': f"{rname[6:] if rname.startswith('Route ') else rname} / {cname}", 'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                               'path': [[r + 1, c + 1] for r, c in path], 'width': 9, 'style': cvn.get('style', 'stone'),
                               'region': region, 'access': cname})
            self.report['notes'].append(f"{region}: {rname} starts inside {cname}: a {len(path)}-tile passage up to its mouth; "
                                        f"{len(dropped)} road tiles nearer the town dropped (fromCave).")
            passages += 1
        return passages

    def cavern_entrances(self, N8, cavern_of, inside, lakes0, lvl, passages, road_gap, road_tiles, surface_ok, target_gap, target_tiles, towns0):
        """1. Entrance passages for caverns no cave route reaches."""
        # 1. Entrance passages for caverns no cave route reaches.
        cave_spec = {(m['name'], cs['name']): cs for m, _ in self.regions for cs in m['caveSystems']}   # caveSystems[].access, .boatFrom
        for cvn, spec in [(v, s) for v in list(self.caverns) for s in (cave_spec.get((v.get('region'), v['name']), {}).get('access') or [None])]:
            cells = {(r - 1, c - 1) for r, c in cvn['cells']}
            if not cells or (not spec and any((r - 1, c - 1) in cells for cv in self.caves if not cv.get('access') for r, c in cv['path'])):
                continue
            if spec == 'island':   # the cavern's own island, reached by boat: a mouth on it, no road
                tgt, tgt_road = {q for q in cells if self.is_land(*q)}, False
            else:
                tgt, tgt_road = target_tiles(spec) if spec else (None, True)
            if spec and not tgt:
                self.report['warnings'].append(f"{cvn['region']}: {cvn['name']}: access target '{spec}' not found; nearest road used.")
                tgt = None
            need = max(2, math.ceil(cvn['depth'] / ACCESS_GRADE / TILE))   # tiles from the cavern edge to the mouth
            # The passage may run under the sea (Granite Cave's islet, Seafloor Cavern): only its mouth needs land.
            # C-02: never along or across another cave route: Victory Road's and the Grand Underground's entrance passages
            # shared a tile 28 blocks apart in height, so each column carved only one of them and blocked the other.
            cave_tiles = {(r - 1, c - 1) for cv in self.caves for r, c in cv['path']}
            cross_tiles = cave_tiles - cells   # a passage's first tile in its own cavern doesn't count
            passable = lambda q: inside(*q) and q not in cavern_of and q not in towns0 and q not in lakes0 and q not in cave_tiles \
                and self.features[q[0]][q[1]] in ('.', 'R', 'W')
            roads = road_tiles()
            parent, dist = {}, {}
            frontier = []
            for r, c in cells:
                for a, b in N8:
                    q = (r + a, c + b)
                    if a and b and (r + a, c) in cross_tiles and (r, c + b) in cross_tiles:
                        continue   # out of the cavern diagonally across another cave route
                    if q not in cells and q not in dist and passable(q):
                        dist[q], parent[q] = 1, (r, c)
                        frontier.append(q)
            others = [(cv['path'][-1][0] - 1, cv['path'][-1][1] - 1) for cv in self.caves if cv.get('access') == cvn['name']]
            start = frontier
            def search(tgt):
                best, frontier = None, start
                for d in range(1, need + (CAVERN_ACCESS_REACH if tgt else ACCESS_REACH) + 1):
                    nxt = []
                    for q in frontier:
                        if d >= need and surface_ok(*q) and self.features[q[0]][q[1]] in ('.', 'R')                                 and all(max(abs(q[0] - o[0]), abs(q[1] - o[1])) > 3 for o in others):
                            g = target_gap(q[0], q[1], tgt, CONNECTOR_MAX) if tgt else road_gap(q[0], q[1], roads, CONNECTOR_MAX)
                            if g is not None:
                                key = (g, lvl(*q), d)
                                if best is None or key < best[0]:
                                    best = (key, q)
                        for a, b in N8:
                            n = (q[0] + a, q[1] + b)
                            if a and b and (q[0] + a, q[1]) in cross_tiles and (q[0], q[1] + b) in cross_tiles:
                                continue   # a diagonal step through another cave route's corner (an X crossing)
                            if n not in dist and n not in cells and passable(n):
                                dist[n], parent[n] = d + 1, q
                                nxt.append(n)
                    if best is not None and d >= need + 1:
                        break
                    frontier = nxt
                return best
            snap, start0 = (dict(dist), dict(parent)), start
            best = search(tgt)
            cs = cave_spec.get((cvn.get('region'), cvn['name']), {})
            fixed = cs.get('entrance') if spec == (cs.get('access') or [None])[0] else None   # caveSystems[].entrance: below
            if fixed:
                # the passage's own line, atlas points from a tile inside the cavern to the mouth (Mt. Silver: the search
                # ran it 1 km under another route to a mouth on the far side, 2026-12-09)
                xoff = next(x for m, x in self.regions if m['name'] == cvn['region'])
                line = []
                for x, y in fixed:
                    q = self.tile_of(x + xoff, y)
                    while line and max(abs(q[0] - line[-1][0]), abs(q[1] - line[-1][1])) > 1:   # a tile at a time
                        r0, c0 = line[-1]
                        line.append((r0 + (q[0] > r0) - (q[0] < r0), c0 + (q[1] > c0) - (q[1] < c0)))
                    if not line or q != line[-1]:
                        line.append(q)
                last = max((k for k, q in enumerate(line) if q in cells), default=None)
                if last is None or len(line) < 2 or not surface_ok(*line[-1]) or line[-1] in cells:
                    self.report['warnings'].append(f"{cvn['region']}: {cvn['name']}: its entrance line doesn't run from the cavern to open land; mouth searched for instead.")
                    fixed = None
                else:
                    best = ((0,), line[-1])
            if not fixed and tgt and (best is None or best[0][0] > 2):
                # The cavern may lie under the target itself (Granite Cave under Dewford's island): the passage climbs
                # through the cavern's own edge by the target instead.
                tdist = {q: min(max(abs(q[0] - a), abs(q[1] - b)) for a, b in tgt) for q in cells}
                reach = min(need, max(tdist.values()))   # keep the cells at least a passage's length from the target
                edge = {q for q in cells if tdist[q] < reach}
                if edge and edge != cells:
                    inner = cells - edge
                    dist.clear(); parent.clear(); start = []
                    for r, c in inner:
                        for a, b in N8:
                            q = (r + a, c + b)
                            if q not in inner and q not in dist and (q in edge or passable(q)) and q not in towns0:
                                dist[q], parent[q] = 1, (r, c)
                                start.append(q)
                    cells_saved, cells = cells, inner
                    passable0 = passable
                    passable = lambda q, e=edge, p0=passable0: (q in e and q not in towns0) or p0(q)
                    first, best = best, search(tgt)
                    if best is None or (first is not None and first[0][0] <= best[0][0]):
                        cells, passable, start, best = cells_saved, passable0, start0, None
                        dist.clear(); dist.update(snap[0]); parent.clear(); parent.update(snap[1])
                        if first is not None:
                            best = search(tgt)   # the first result again (dist and parent were reused)
            detour = None
            if best is None and tgt:
                detour = self.detour_passage(cells, tgt, need, passable, surface_ok, towns0, N8)
            if best is None and tgt and not detour:
                self.report['warnings'].append(f"{cvn['region']}: {cvn['name']}: no mouth within reach of '{spec}' (access); nearest road used.")
                dist.clear(); dist.update(snap[0]); parent.clear(); parent.update(snap[1])
                tgt, tgt_road = None, True
                best = search(None)
            if best is None and not detour:
                self.report['warnings'].append(f"{cvn.get('region', self.name)}: {cvn['name']}: no land within {need + ACCESS_REACH} tiles "
                                               f"of the cavern for an entrance passage near a route; it stays unreachable.")
                continue
            if detour:
                path = detour
                self.report['notes'].append(f"{cvn['region']}: {cvn['name']}: no room for a {need}-tile passage beside {spec}; "
                                            f"the passage loops out under the sea ({len(path)} tiles) and back to a mouth there.")
            else:
                q, path = best[1], []
                path = list(reversed(line)) if fixed else path
                while not fixed and q not in cells:
                    path.append(q); q = parent[q]
                if not fixed:
                    path.append(q)
                path.reverse()   # cavern tile first: the passage starts in the cavern and climbs to its mouth
            for k, (r, c) in enumerate(path[1:], 1):
                if k == len(path) - 1:
                    self.features[r][c] = 'E'   # even on a road: a road crossing the mouth is pinned to it
                elif self.features[r][c] == '.':
                    self.features[r][c] = 'C'
            self.caves.append({'name': f"{cvn['name']} entrance" + (f" ({len(others) + 1})" if others else ''),
                               'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                               'path': [[r + 1, c + 1] for r, c in path], 'width': 9, 'style': cvn.get('style', 'stone'),
                               'region': cvn.get('region', self.name), 'access': cvn['name'],
                               **({'toward': spec} if tgt else {}), **({} if tgt_road else {'noRoad': [-1]})})
            if tgt:
                self.report['notes'].append(f"{cvn['region']}: {cvn['name']}: entrance passage surfaces by {spec} (access).")
            port = cave_spec.get((cvn.get('region'), cvn['name']), {}).get('boatFrom') if spec == 'island' and tgt else None
            if port:
                self.island_boat(cvn, port, path[-1], N8, inside)
            passages += 1
        return passages

    def indigo_plateau(self):
        """Both leagues at Indigo Plateau as one complex: side by side on one plateau, facing a shared plaza at the end of
        the route that arrives there, both turned to face it."""
        ls = [l for l in self.landmarks if l['structure'][0] in ('cobbleverse:kanto_league', 'cobbleverse:johto_league')]
        if len(ls) not in (1, 2):
            return
        ls.sort(key=lambda l: l['structure'][0] != 'cobbleverse:johto_league')   # Johto first (west / left)
        pos = [((l['cells'][0][1] - 0.5) * TILE, (l['cells'][0][0] - 0.5) * TILE) for l in ls]   # block offsets in the landmass
        cx, cz = sum(p[0] for p in pos) / len(pos), sum(p[1] for p in pos) / len(pos)
        # Arrival: the nearest end of a road or cave route within 4 tiles; else from the south.
        best, face = None, 'S'
        for rt in self.routes + self.caves:
            for r, c in (rt['path'][0], rt['path'][-1]):
                x, z = (c - 0.5) * TILE, (r - 0.5) * TILE
                dd = math.hypot(x - cx, z - cz)
                if dd <= 4 * TILE and (best is None or dd < best[0]):
                    best = (dd, x - cx, z - cz, rt['name'])
        if best and best[0] > 1:
            dx, dz = best[1], best[2]
            face = ('E' if dx > 0 else 'W') if abs(dx) > abs(dz) else ('S' if dz > 0 else 'N')
        fx, fz = {'E': (1, 0), 'W': (-1, 0), 'S': (0, 1), 'N': (0, -1)}[face]
        px, pz = -fz, fx      # to the right when facing the plaza... order Johto, Kanto along -p .. +p
        if face in ('S', 'W'):
            px, pz = -px, -pz  # keep Johto on the west (or north) side
        GAP, R, PLAZA = (66 if len(ls) == 2 else 0), 84, 50   # half the spacing of the two buildings (boxes 120 wide turned), pad disc, plaza disc
        group = 'Indigo Plateau'
        doors = []
        for k, l in enumerate(ls):
            side = (-1 if k == 0 else 1) if len(ls) == 2 else 0
            x, z = cx + px * GAP * side, cz + pz * GAP * side
            r, c = int(z // TILE), int(x // TILE)
            off = [round(x - (c + 0.5) * TILE), round(z - (r + 0.5) * TILE)]
            l['cells'] = [[r + 1, c + 1]]
            circles = [[0, 0, R]]
            if k == len(ls) - 1:   # the shared plaza in front (between the two)
                circles.append([round(cx + fx * (R + PLAZA * 0.4) - x), round(cz + fz * (R + PLAZA * 0.4) - z), PLAZA])
            turn = TURN[(FRONT[l['structure'][0]], face)]
            l.update({'offset': off, 'pad': {'group': group, 'blend': 32, 'circles': circles}, 'anchor': 'pad',
                      'depth': LANDMARK_PADS[l['structure'][0]][2], 'centre': True, 'rotation': turn})
            self.features[r][c] = 'L'
            # this building's front door: the middle of its front face (width along the facing axis, centred)
            half = LANDMARK_PADS[l['structure'][0]][0] / 2
            doors.append((round(x + fx * (half + 6)), round(z + fz * (half + 6)), 'Johto League' if 'johto' in l['structure'][0] else 'Kanto League'))
            self.ruins.append((l['region'], l['name'], l['structure'][0], l['cells'][0],
                               f"Indigo Plateau complex: facing {face} ({turn}), {'west/north' if k == 0 else 'east/south'} of the shared plaza, one pad height"))
        # The route ends at a fork in front of the two buildings: a branch to each front door, a signpost at the split.
        if len(doors) < 2:
            doors = []
        self.forks = getattr(self, 'forks', []) + ([] if not doors else [{
            'name': group, 'at': [round(cx + fx * (GAP + 50)), round(cz + fz * (GAP + 50))], 'width': 7, 'surface': 'paved',
            'branches': [{'label': lbl, 'to': [dx_, dz_]} for dx_, dz_, lbl in doors]}])
        # Other landmarks inside the plateau move to the nearest free land outside it.
        reach = R + 32 + 16
        def inside(r, c):
            x, z = (c + 0.5) * TILE, (r + 0.5) * TILE
            return any(math.hypot(x - (cx + px * GAP * sd), z - (cz + pz * GAP * sd)) < reach for sd in (-1, 1)) or \
                math.hypot(x - (cx + fx * (R + 20)), z - (cz + fz * (R + 20))) < PLAZA + 48
        for l in self.landmarks:
            if l in ls:
                continue
            r, c = l['cells'][0][0] - 1, l['cells'][0][1] - 1
            if not inside(r, c):
                continue
            spots = [(rr, cc) for rr in range(r - 6, r + 7) for cc in range(c - 6, c + 7)
                     if self.is_land(rr, cc) and self.features[rr][cc] == '.' and not inside(rr, cc)]
            if spots:
                nr, nc = min(spots, key=lambda t: math.hypot(t[0] - r, t[1] - c))
                self.features[r][c] = '.'
                self.features[nr][nc] = 'L'
                l['cells'] = [[nr + 1, nc + 1]]
                self.report['notes'].append(f"{l['region']}: {l['name']} moved off the Indigo Plateau complex to tile [{nr + 1}, {nc + 1}].")
        self.report['notes'].append(f"Indigo Plateau: both leagues face {face}" + (f" toward the end of {best[3]}" if best else '') + ', on one levelled plateau with a shared plaza.')
