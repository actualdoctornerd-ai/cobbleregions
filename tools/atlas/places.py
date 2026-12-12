"""Landmass: towns, routes, caves, rivers and landmarks for the places file (build_places)."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import (
    BIG_CITIES,
    CAVERN_AREA,
    CAVERN_DROPPED,
    ENTRANCE_ANCHORED,
    FACES,
    FRONT,
    FLAT_TOWN_BIOMES,
    FLOATING_TOWN_CENTER,
    GYMS,
    LAKE_TWEAKS,
    LANDMARK_PADS,
    LEAGUES,
    LEGENDARY,
    LEGENDARY_MOVES,
    PAD_Y,
    REF_TPU,
    RUINS,
    SEA_Y,
    SMALL_VILLAGE,
    STORY_BUILDINGS,
    STORY_LANDMARKS,
    SUMMIT_SITES,
    THEMED_VILLAGE,
    TILE,
    TURN,
    TOWN_BIOME,
    TOWN_BUILDINGS,
    TOWN_MAX_BUILDINGS,
    VILLAGE_STYLE,
    city_build,
)
from atlas.terrain import ROUTE_CAVE_REACH, ROUTE_CAVE_STUB, components, level_mid_y, meander, seek_valley, value_noise

class PlacesMixin:
    """Landmass methods: places. Mixed into Landmass (atlas/landmass.py)."""

    def build_places(self, legend):
        tpu = self.tpu
        self.towns, self.routes, self.caves, self.caverns, self.rivers, self.landmarks = [], [], [], [], [], []
        self.sea_routes = []   # Surf routes for gen/SeaRoutes: kind 'sea', pts = continuous [row, col] tile coordinates (0-based)
        town_tiles = {}
        used_structures = set()
        self.town_cells = {}
        self.story = []   # (region, structure, town, how) for the report
        for m, xoff in self.regions:
            region = m['name']
            self.place_towns(legend, m, region, town_tiles, used_structures)
            m = self.place_cave_stretches(m, region, xoff)
            tunnel_names = self.place_tunnels(m, region, town_tiles, xoff)
            self.place_caverns(m, region, tpu, tunnel_names, xoff)
            self.place_roads(m, region, town_tiles, tpu, xoff)
            self.place_rivers(m, region, xoff)
            self.place_lakes(region, town_tiles, xoff)
            self.place_legends(m, region, town_tiles, used_structures, xoff)
            # --- story locations: buildings inside their town, outposts just outside it
            region_towns = {t['name'] for t in self.towns if t['region'] == region}
            for tname in region_towns:
                for b in STORY_BUILDINGS.get(tname, []):
                    self.story.append((region, b, tname, 'on its city plot (or beside the city if too big)' if city_build(tname)
                                       else 'swapped into the village (or beside it if too big)'))
            for sid, (tname, name, hint, *flags) in STORY_LANDMARKS.items():
                if tname in region_towns and sid not in used_structures:
                    used_structures.add(sid)
                    self.place_near_town(name, tname, hint, sid, region, town_tiles, roadside='roadside' in flags)
            # --- ruins, cave dressing and other non-legendary landmarks
            self.place_ruins(m, region, xoff, town_tiles, used_structures)
        self.used_structures = used_structures
        self._route_end_pass = True   # destinations at the ends of routes laid after their region's ruins
        for m_, region_, xoff_, tt_, e_ in getattr(self, 'deferred_ruins', []):
            saved = RUINS[:]
            RUINS[:] = [e_]
            try:
                self.place_ruins(m_, region_, xoff_, tt_, used_structures)
            finally:
                RUINS[:] = saved
        self.level_landmarks()
        # waterfalls at the end of a Surf route (maps[].waterfalls): the middle of the cliff's edge, blocks from the origin
        self.waterfalls = [{'name': w['name'], 'x': round((self.M + (w['at'][0] + xoff) * tpu) * TILE), 'z': round((self.M + w['at'][1] * tpu) * TILE),
                            'height': w['height'], 'blend': w.get('blend', 32), 'shelf': w['shelf']}
                           for m, xoff in self.regions for w in m.get('waterfalls', [])]

        # drowned volcanoes (maps[].craters): the level floor's and the pool's middle and radius, in blocks from the origin
        blocks = lambda p, xoff: [round((self.M + (p[0] + xoff) * tpu) * TILE), round((self.M + p[1] * tpu) * TILE), p[2]]
        self.craters = [{'name': c['name'], 'floor': blocks(c['floor'], xoff), 'pool': blocks(c['pool'], xoff)}
                        for m, xoff in self.regions if tpu >= 6 for c in m.get('craters', [])]   # full-size maps only

    def place_towns(self, legend, m, region, town_tiles, used_structures):
        """Towns of one region."""
        # --- towns
        for t in m['towns']:
            on_water = t['kind'] == 'water town'   # a floating village (Pacifidlog): sea tiles, no land raised
            r0, c0, n, plan = self.town_plan[t['name']]   # plan_towns: the footprint, nudged if towns crowd
            cr, cc = r0 + (n - 1) // 2, c0 + (n - 1) // 2
            square = {(r, c) for r in range(r0, r0 + n) for c in range(c0, c0 + n)}
            cells = [(r, c) for r, c in plan if (r, c) in square and
                     ((0 <= r < self.rows and 0 <= c < self.cols and not self.is_land(r, c)) if on_water else self.is_land(r, c))]
            grown = [(r, c) for r, c in plan if (r, c) not in square and self.is_land(r, c)] if not on_water else []
            if grown:
                cells += [g for g in grown if g not in cells]
                self.report['notes'].append(f"{region}: {t['name']} grows by {len(grown)} tiles for its story building (TOWN_GROWTH).")
            if not cells:
                self.report['skipped'].append(f"{region}: {t['name']} has " + ('no open sea' if on_water else 'no land') + " under it at this scale.")
                continue
            if on_water:
                for r, c in cells:
                    self.features[r][c] = 'T'
                    town_tiles[(r, c)] = t['name']
                village = VILLAGE_STYLE.get(t['name']) or [FLOATING_TOWN_CENTER.get(t['name'], 'cobbleregions:pokecenter')]
                self.town_cells[t['name']] = cells
                # No floating village ships with COBBLEVERSE: until Pacifidlog is built by hand (docs/BUILDINGS.md) it is its
                # Pokemon Center alone on the water, with no mart.
                self.towns.append({'name': t['name'], 'kind': t['kind'], 'onWater': True, 'maxBuildings': 0,
                                   'require': [],
                                   'cells': [[r + 1, c + 1] for r, c in cells], 'village': village,
                                   'gym': [GYMS[t['name']]] if t['name'] in GYMS else None,
                                   'buildings': [], 'allow': [], 'region': region})
                self.report['notes'].append(f"{region}: {t['name']} is a floating town on {len(cells)} sea tiles ({', '.join(village)}); no land raised.")
                continue
            ground_key = t.get('biome') or self.codes[cr][cc]
            gid = self.biome_id(ground_key) if ground_key in self.B else 'minecraft:plains'
            if gid not in FLAT_TOWN_BIOMES:
                fam = self.family(ground_key) if ground_key in self.B else 'grass'
                gid = 'minecraft:snowy_plains' if fam == 'cold' else 'minecraft:desert' if fam == 'dry' else 'minecraft:meadow' if fam == 'floral' else 'minecraft:plains'
            gid = TOWN_BIOME.get(t['name'], gid)
            tcode = 't:' + gid.split(':')[1]
            legend[tcode] = {'biome': gid}
            lv = min(int(self.elev[r][c]) if self.elev[r][c] != '.' else 1 for r, c in cells)
            for r, c in cells:
                self.codes[r][c] = tcode
                self.elev[r][c] = str(3 if t.get('overSea') else min(lv, 3))
                self.features[r][c] = 'T'
                town_tiles[(r, c)] = t['name']
            # Mega Mart by city size: every big city gets the department-store village; themes only below that.
            village = []
            if t['name'] not in BIG_CITIES:   # the town's own look first (see VILLAGE_STYLE); BCA below as the fallback
                village += VILLAGE_STYLE.get(t['name'], [])
            if t['name'] in BIG_CITIES:
                village.append('bca:village/default_large')
            elif t['name'] in THEMED_VILLAGE:
                village.append(THEMED_VILLAGE[t['name']])
            elif t['kind'] == 'city':
                village.append('bca:village/default_mid')
            elif t['name'] in SMALL_VILLAGE:   # short of 10 houses, Cobble Regions adds copies of its own houses
                village.append('bca:village/default_small')
            else:   # BCA's mid village first: its small one rarely has 10 houses
                village += ['bca:village/default_mid', 'bca:village/default_small']
            village.append('set:minecraft:villages')
            gym = GYMS.get(t['name'])
            story = [b for b in STORY_BUILDINGS.get(t['name'], []) if b not in used_structures]
            buildings = [[b] for b in TOWN_BUILDINGS.get(t['name'], [])] + [[b] for b in story]
            buildings.sort(key=lambda b: b[0].startswith('cobbleregions:infill_'))   # last: they take the ground the others leave
            used_structures.update(b[0] for b in buildings)
            # Building caps (counting Pokemon Center, store and gym): towns 10-12, cities 12-15, big cities none.
            # Story buildings come on top, so they never take the place of the town's ordinary houses.
            hsh = sum(map(ord, t['name']))
            # Towns with their own look (VILLAGE_STYLE) aren't capped either: their streets are laid out for all their
            # houses (a cap left dead-end streets), and Cobble Regions cuts them at the town edge instead.
            cap = 0 if t['name'] in BIG_CITIES or t['name'] in VILLAGE_STYLE else (12 + hsh % 4) if t['kind'] in ('city', 'version site') else (10 + hsh % 3)

            if t['name'] in TOWN_MAX_BUILDINGS:
                cap = TOWN_MAX_BUILDINGS[t['name']]
            if cap and story:
                cap += len(story)
                self.report['notes'].append(f"{region}: {t['name']} building cap raised by {len(story)} for its story building(s) ({', '.join(story)}).")
            self.town_cells[t['name']] = cells
            # Every town has a Pokemon Center: the red one (BCA's), or its village style's where the games have none
            # ("noCenter" in the region maps). A mart only where the games have one (no "noMart"); big cities the
            # department store (Mega Mart).
            require = ['pokecenter'] + ([] if t.get('noMart') else ['pokemart|department_store']) + (['department_store'] if t['name'] in BIG_CITIES else [])
            self.towns.append({'name': t['name'], 'kind': 'big city' if t['name'] in BIG_CITIES else t['kind'], 'maxBuildings': cap, 'require': require,
                               **({'centre': [r0 + n / 2 + 1, c0 + n / 2 + 1]} if grown else {}),
                               'cells': [[r + 1, c + 1] for r, c in cells], 'village': village,
                               'gym': [gym] if gym else None, 'buildings': buildings, 'allow': [],
                               **({'city': city_build(t['name'])} if city_build(t['name']) else {}),
                               **({'noMart': True} if t.get('noMart') else {}),
                               **({'overSea': t['overSea']} if t.get('overSea') else {}),
                               **({'noCenter': True} if t.get('noCenter') else {}),
                               **({'treeWood': t['treeWood']} if t.get('treeWood') else {}),
                               **({'treehouses': True} if t.get('treehouses') else {}),
                               'region': region})
            if city_build(t['name']):
                self.report['notes'].append(f"{region}: {t['name']} uses the city build {city_build(t['name'])} instead of its village.")
            if t['name'] == self.atlas['world']['spawnTown']:
                self.spawn = ((c0 + n / 2) * TILE, (r0 + n / 2) * TILE)
        self.make_ports(region, town_tiles)   # PORT_TOWNS: shore on the sea side, pier, ship, lighthouse

    def place_cave_stretches(self, m, region, xoff):
        """Route stretches the games make caves (routes[].throughCave): the cave part becomes a tunnel route."""
        # --- route stretches the games make caves (routes[].throughCave): the cave part becomes a tunnel route
        routes_here = []
        for rt in m['routes']:
            cave_name = rt.get('throughCave')
            cs = next((c for c in m['caveSystems'] if c['name'] == cave_name), None) if cave_name else None
            if not cs or rt['mode'] != 'land':
                if cave_name and not cs:
                    self.report['notes'].append(f"{region}: throughCave '{cave_name}' not found for {rt['name']}.")
                routes_here.append(rt)
                continue
            oid = int(cs['id'][1:])
            foot = [((c + 0.5) / 8 - xoff, (r + 0.5) / 8) for r in range(len(self.aowner)) for c in range(len(self.aowner[0]))
                    if self.aowner[r][c] == (region, oid)]
            # the route as a dense polyline, each point marked if it is near the cave
            dense = []
            for p0, p1 in zip(rt['pts'], rt['pts'][1:]):
                n = max(1, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) / 0.02))
                for k in range(n):
                    dense.append((p0[0] + (p1[0] - p0[0]) * k / n, p0[1] + (p1[1] - p0[1]) * k / n))
            dense.append(tuple(rt['pts'][-1]))
            near = [any(math.hypot(x - fx, y - fy) < ROUTE_CAVE_REACH for fx, fy in foot) for x, y in dense]
            if not any(near):
                self.report['notes'].append(f"{region}: route {rt['name']} does not pass {cave_name}; left on the surface.")
                routes_here.append(rt)
                continue
            i0, i1 = near.index(True), len(near) - 1 - near[::-1].index(True)
            arc = [0.0]
            for q0, q1 in zip(dense, dense[1:]):
                arc.append(arc[-1] + math.hypot(q1[0] - q0[0], q1[1] - q0[1]))
            if arc[i0] < ROUTE_CAVE_STUB: i0 = 0
            if arc[-1] - arc[i1] < ROUTE_CAVE_STUB: i1 = len(dense) - 1
            def thin(seg):   # keep the corners of the original line, plus the ends
                out = [seg[0]]
                for q in seg[1:-1]:
                    if any(math.hypot(q[0] - c[0], q[1] - c[1]) < 1e-6 for c in rt['pts']): out.append(q)
                out.append(seg[-1])
                return [list(q) for q in out]
            if i0 > 0: routes_here.append({**rt, 'pts': thin(dense[:i0 + 1])})
            routes_here.append({**rt, 'name': rt['name'] + ' / ' + cave_name.split(' \u00b7')[0], 'mode': 'tunnel', 'pts': thin(dense[i0:i1 + 1])})
            if i1 < len(dense) - 1: routes_here.append({**rt, 'name': rt['name'] + ' (2)', 'pts': thin(dense[i1:])})
            self.report['notes'].append(f"{region}: the {cave_name} stretch of route {rt['name']} is a cave route (throughCave).")
        m = {**m, 'routes': routes_here}
        return m

    def place_tunnels(self, m, region, town_tiles, xoff):
        """Tunnels (cave routes) of one region."""
        # --- tunnels (cave routes)
        tunnel_names = []
        for rt in m['routes']:
            if rt['mode'] != 'tunnel':
                continue
            pts = [self.shift_pt(x + xoff, y) for x, y in rt['pts']]
            path = self.lt(pts)
            if len(path) < 2:
                continue
            name = rt['name']
            tunnel_names.append(name.lower())
            for i, (r, c) in enumerate(path):
                if (r, c) in town_tiles:
                    continue
                self.features[r][c] = 'E' if i in (0, len(path) - 1) else 'C'
            under = [int(self.elev[r][c]) for r, c in path[1:-1] if self.elev[r][c] != '.']
            high = sum(1 for v in under if v >= 5)
            if under and high < len(under) * 0.6:
                self.report['notes'].append(f"{region}: tunnel '{name}' mostly runs under low ground ({high}/{len(under)} tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.")
            style = self.cave_style(m, name)
            ruin = next((c.get('ruin') for c in m['caveSystems'] if c['name'] == rt.get('throughCave')), None)
            grid = m.get('caveMaps', {}).get(name) if self.tpu >= 6 else None   # a map-drawn cave: full-size maps only
            self.caves.append({'name': name, 'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                               'path': [[r + 1, c + 1] for r, c in path], 'width': 9, 'style': style,
                               **({'ruin': ruin} if ruin else {}), **({'grid': grid} if grid else {}), 'region': region})
        return tunnel_names

    def place_caverns(self, m, region, tpu, tunnel_names, xoff):
        """Caverns of one region: named caves that aren't route tunnels."""
        # --- caverns (named caves that aren't route tunnels)
        for cs in m['caveSystems']:
            key = ' '.join(cs['name'].lower().split(' ')[:2 if cs['name'].lower().split(' ')[0] in ('mt.', 'mt', 'mount') else 1])
            if any(key in tn or tn.split('/ ')[-1].strip() in cs['name'].lower() for tn in tunnel_names):
                continue
            if any(rg == region and cs['name'].startswith(pre) for rg, pre in CAVERN_DROPPED):
                continue
            oid = int(cs['id'][1:])
            # The cave's shape at REF_TPU (its size in blocks), centred on where the cave lies at this scale.
            F = REF_TPU
            full = []
            for fr in range(int(math.ceil(self.h * F))):
                for fc in range(int(math.ceil(self.w * F))):
                    ac, ar = int((fc + 0.5) / F * 8), int((fr + 0.5) / F * 8)
                    if 0 <= ar < len(self.aowner) and 0 <= ac < len(self.aowner[0]) and self.aowner[ar][ac] == (region, oid):
                        full.append((fr, fc))
            if not full:
                continue
            mr, mc = sum(r for r, _ in full) / len(full), sum(c for _, c in full) / len(full)
            rr0, cc0 = int(round(mr)), int(round(mc))
            nr, nc = int(round(mr * tpu / F)), int(round(mc * tpu / F))
            small = self.shrunk(full, mr, mc)
            place = lambda shape: sorted({(nr + r - rr0 + self.M, nc + c - cc0 + self.M) for r, c in shape
                                          if 0 <= nr + r - rr0 + self.M < self.rows and 0 <= nc + c - cc0 + self.M < self.cols})
            cells = place(small)
            floors, beds = [], []
            for fr, fc in full:
                ac, ar = int((fc + 0.5) / F * 8) - int(round(xoff * 8)), int((fr + 0.5) / F * 8)
                f = m['cavePlan']['floorY'][ar][ac] if 0 <= ar < m['rows'] and 0 <= ac < m['cols'] else None
                b = m['elevation']['bedY'][ar][ac] if 0 <= ar < m['rows'] and 0 <= ac < m['cols'] else None
                if f is not None and b is not None:
                    floors.append(f); beds.append(b)
            depth = int(statistics.median([b - f for b, f in zip(beds, floors)])) if floors else 30
            height = int(m['cavePlan'].get('chamberHeightBlocks') or 12)
            grid = m.get('caveMaps', {}).get(cs['name']) if self.tpu >= 6 else None   # a map-drawn cave: full-size maps only
            grid = {'map': grid} if isinstance(grid, str) else grid or {}
            self.caverns.append({'name': cs['name'], **({'grid': grid['map']} if grid else {}), **({'gridMove': grid['move']} if grid.get('move') else {}), 'cells': [[r + 1, c + 1] for r, c in cells], 'depth': max(12, min(120, depth)),
                                 'height': height, 'style': self.cave_style(m, cs['name']), 'structure': None, 'region': region,
                                 'kind': cs['kind'], **({'ruin': cs['ruin']} if cs.get('ruin') else {}),
                                 **({'open': True} if cs.get('open') else {}),   # one open cavern, no trails (C-16)
                                 '_full': [[r + 1, c + 1] for r, c in place(full)]})   # before shrinking (fromCave routes)

    @staticmethod
    def shrunk(full, mr, mc):
        """A cave's tiles shrunk about its centre (mr, mc) to CAVERN_AREA of their count: the shape scaled by
        sqrt(CAVERN_AREA), each tile scored by how much of it the scaled shape covers (4 x 4 samples), the best kept."""
        k, inside = math.sqrt(CAVERN_AREA), set(full)
        want = max(1, int(round(CAVERN_AREA * len(full))))
        score = {}
        for fr, fc in full:
            n = sum((int(round(mr + (fr + (a + 0.5) / 4 - 0.5 - mr) / k)), int(round(mc + (fc + (b + 0.5) / 4 - 0.5 - mc) / k))) in inside
                    for a in range(4) for b in range(4))
            if n:
                score[(fr, fc)] = (-n, math.hypot(fr - mr, fc - mc))
        return sorted(score, key=score.get)[:want] or full

    def place_roads(self, m, region, town_tiles, tpu, xoff):
        """Roads of one region."""
        # --- roads
        for rt in m['routes']:
            if rt['mode'] not in ('land', 'bridge'):
                if rt['mode'] in ('water', 'ferry'):
                    for r, c in self.lt([(x + xoff, y) for x, y in rt['pts']]):
                        if self.features[r][c] == '.' and self.codes[r][c] == '.':
                            self.features[r][c] = 'W'
                    # The route's own line from the atlas (between its towns), for the seabed waymarkers.
                    spts = [self.shift_pt(x + xoff, y) for x, y in rt['pts']]
                    self.sea_routes.append({'name': f"Route {rt['name']}", 'kind': 'sea', 'region': region,
                                            'pts': [[round(y * self.tpu + self.M, 3), round(x * self.tpu + self.M, 3)] for x, y in spts]})
                continue
            pts = [self.shift_pt(x + xoff, y) for x, y in rt['pts']]
            # The atlas line, resampled and bent through lower ground (valley seeking). Its curves come from the mod
            # (Places.wobble), not from here: one owner for a route's shape. Points inside towns stay pinned.
            def in_town(p):
                return self.tile_of(*p) in town_tiles
            def keep(px, py):
                r, c = self.tile_of(px, py)
                return 0 <= r < self.rows and 0 <= c < self.cols and self.codes[r][c] != '.'
            pieces, cur = [], [pts[0]]
            for p in pts[1:]:
                cur.append(p)
                if in_town(p):
                    pieces.append(cur); cur = [p]
            if len(cur) > 1:
                pieces.append(cur)
            smooth = []
            for k, piece in enumerate(pieces):
                curve = meander(piece, 0, amplitude=0)   # resampling only, for seek_valley
                if rt['mode'] == 'land' and not rt.get('straight'):   # straight: the line as drawn, no valley seeking, no switchbacks
                    curve, moved = seek_valley(curve, lambda x, y: self.bed_at(x, y), keep)
                    if moved * tpu * TILE >= 40:
                        self.report['notes'].append(f"{region}: Route {rt['name']} bent through lower ground (up to {moved * tpu * TILE:.0f} blocks, VALLEY_SEEK).")
                smooth.extend(curve if not smooth else curve[1:])
            path = self.lt(smooth)
            # Split at towns: each stretch between towns is its own road, joining the town edges.
            seg, part = [], 0
            def flush(seg, part):
                if not seg:
                    return part
                part += 1
                label = f"Route {rt['name']}" if part == 1 else f"Route {rt['name']} ({part})"
                for r, c in seg:
                    if self.features[r][c] == '.':
                        self.features[r][c] = 'R'
                self.routes.append({'name': label, 'kind': 'road', 'path': [[r + 1, c + 1] for r, c in seg],
                                    'width': 12, 'bridge': rt['mode'] == 'bridge', 'region': region, **({'straight': True} if rt.get('straight') else {}),
                                    **({'center': rt['center']} if rt.get('center') else {})})
                return part
            # No roads on the open sea: a land route that crosses 2+ ocean tiles in a row is cut there
            # (the crossing is a Surf stretch). Single ocean tiles are coastline jags and stay bridged.
            # Routes the atlas marks as bridges (e.g. Skyarrow Bridge) keep their crossing.
            sea_break = set()
            if rt['mode'] != 'bridge':
                i = 0
                while i < len(path):
                    j = i
                    while j < len(path) and self.codes[path[j][0]][path[j][1]] == '.' and path[j] not in town_tiles:
                        j += 1
                    if j - i >= 2:
                        sea_break.update(range(i, j))
                        self.report['notes'].append(f"{region}: Route {rt['name']} crosses {j - i} tiles of open sea; no road there.")
                    i = max(j, i + 1)
            # Each Surf stretch of a land route is a sea route too (from the coast tile before it to the one after).
            runs, cur = [], []
            for i in range(len(path)):
                if i in sea_break:
                    cur.append(i)
                elif cur:
                    runs.append(cur); cur = []
            if cur:
                runs.append(cur)
            for k, run in enumerate(runs):
                a, b = max(0, run[0] - 1), min(len(path) - 1, run[-1] + 1)
                self.sea_routes.append({'name': f"Route {rt['name']} (Surf{'' if k == 0 else ' ' + str(k + 1)})", 'kind': 'sea', 'region': region,
                                        'pts': [[path[j][0] + 0.5, path[j][1] + 0.5] for j in range(a, b + 1)]})
            for i, p in enumerate(path):
                if p in town_tiles or i in sea_break:
                    part = flush(seg if len(seg) >= 2 or p in town_tiles else [], part); seg = []
                    if i in sea_break:
                        r, c = p
                        if self.features[r][c] == '.':
                            self.features[r][c] = 'W'
                else:
                    seg.append(p)
            flush(seg, part)

    def place_rivers(self, m, region, xoff):
        """Lowland rivers of one region (Cobble Regions rivers carve down to sea level)."""
        # --- rivers (only lowland ones: Cobble Regions rivers carve down to sea level)
        for rv in m['rivers']:
            path = self.lt([(x + xoff, y) for x, y in rv['pts']])
            if len(path) < 2:
                continue
            def ground(t):
                r, c = t
                return SEA_Y - 2 if self.codes[r][c] == '.' else (self.elevY[r][c] if self.elevY[r][c] is not None else SEA_Y + 2)
            if ground(path[0]) < ground(path[-1]):
                path = path[::-1]   # flow from the higher end to the lower
            samples = path[::2] + ([path[-1]] if (len(path) - 1) % 2 else [])
            pts_out, level = [], None
            for r, c in samples:
                g = ground((r, c))
                want = SEA_Y - 1 if self.codes[r][c] == '.' else g - 2   # water surface ~2 below the banks
                level = want if level is None else min(level, want)       # never flows uphill
                level = max(SEA_Y - 1, level)
                pts_out.append([r + 1, c + 1, round(level, 1)])
            self.rivers.append({'name': rv['name'], 'points': pts_out, 'width': 8 if rv.get('estimated') else 10, 'region': region})

    def place_lakes(self, region, town_tiles, xoff):
        """Elevated lakes (water above sea level in the atlas) of one region."""
        # --- elevated lakes (water above sea level in the atlas), once per landmass
        if not getattr(self, '_lakes_done', False):
            self._lakes_done = True
            for i, ar in enumerate(self.auto_rivers):
                pts = ar['tiles']
                def g(t):
                    r, c = int(round(t[0])), int(round(t[1]))
                    r = min(self.rows - 1, max(0, r)); c = min(self.cols - 1, max(0, c))
                    return SEA_Y - 2 if self.codes[r][c] == '.' else (self.elevY[r][c] if self.elevY[r][c] is not None else SEA_Y + 2)
                if g(pts[0]) < g(pts[-1]):
                    pts = pts[::-1]
                pts = pts[::2] + ([pts[-1]] if (len(pts) - 1) % 2 else [])
                out_pts, level = [], None
                for r, c in pts:
                    want = g((r, c)) - 2
                    level = want if level is None else min(level, want)
                    level = max(SEA_Y - 1, level)
                    out_pts.append([round(r + 1, 2), round(c + 1, 2), round(level, 1)])
                self.rivers.append({'name': f'{self.name} river {i + 1}', 'points': out_pts, 'width': ar['width'], 'region': region})
            groups = components([(r, c) for r, c, _ in self.elevated_water])
            levels = {(r, c): wy for r, c, wy in self.elevated_water}
            self.lakes = []
            ref_area = Counter()   # each original-scale lake goes to the group nearest its centre
            for ry, rx, n_ in getattr(self, 'ref_lakes', []):
                if groups:
                    p_ = (ry * self.tpu + self.M, rx * self.tpu + self.M)
                    gap_ = lambda i: min(math.hypot(r + 0.5 - p_[0], c + 0.5 - p_[1]) for r, c in groups[i])
                    gi = min(range(len(groups)), key=gap_)
                    if gap_(gi) <= self.tpu:   # an original lake with no water near it here (over an atlas unit away) adds to no lake
                        ref_area[gi] += n_
            for gi, g in enumerate(groups):
                g_all = g
                g = [t for t in g if t not in town_tiles]
                if not g:   # the whole lake lies under town footprints (T-12): no lake, and say so
                    self.report['warnings'].append(
                        f"{self.name}: elevated lake at Y {int(statistics.median(levels[t] for t in g_all))} ({len(g_all)} tiles"
                        + (f", {ref_area[gi]} at the original scale" if ref_area[gi] else '') + ") lies entirely under "
                        + ', '.join(sorted({town_tiles[t] for t in g_all})) + "; it is left out.")
                    continue
                if len(g) < len(g_all):
                    self.report['warnings'].append(
                        f"{self.name}: town footprint over a lake: " + ', '.join(sorted({town_tiles[t] for t in g_all if t in town_tiles}))
                        + f" covers {len(g_all) - len(g)} of the {len(g_all)} tiles of the lake at Y {int(statistics.median(levels[t] for t in g_all))} (T-12).")
                if len(g) < 2 and self.S >= 1:   # at a smaller scale one tile stands for several
                    continue
                ys = [levels[t] for t in g]
                if max(ys) - min(ys) > 6:
                    self.report['notes'].append(f'{self.name}: sloping water course of {len(g)} tiles (Y {min(ys)}-{max(ys)}) left to the river lines, not made a lake.')
                    continue
                lvl = int(statistics.median(ys))
                depth = 6 if len(g) / self.S ** 2 < 12 else 9
                if self.S >= 1:
                    self.lakes.append({'name': f'Lake at Y {lvl}', 'cells': [[r + 1, c + 1] for r, c in g], 'level': lvl, 'depth': depth})
                elif getattr(self, 'ref_lakes', None) and not ref_area[gi]:
                    continue   # its water belongs to an original lake already placed with a neighbouring group
                else:   # a round lake 2 blocks under the ground round its rim (fits whatever ground is there)
                    # lakes are wilderness: the original lake's area scaled with the map (S²), so it keeps the games'
                    # proportion to its surroundings; water 2 blocks under the ground round it
                    rad = math.sqrt((ref_area[gi] or len(g) / self.S ** 2) * self.S ** 2 * TILE * TILE / math.pi)
                    cr_ = sum(r for r, _ in g) / len(g) + 1; cc_ = sum(c for _, c in g) / len(g) + 1
                    lake = {'name': f'Lake at Y {lvl}', 'circle': [round(cr_, 2), round(cc_, 2), int(rad)], 'below': 2, 'depth': depth}
                    ly, lx = (cr_ - 1 - self.M + 0.5) / self.tpu, (cc_ - 1 - self.M + 0.5) / self.tpu - xoff
                    for tw_region, (tx, ty), tw_name, tw_opt in LAKE_TWEAKS:
                        if tw_region == region and math.hypot(lx - tx, ly - ty) < 0.6:
                            lake['name'] = tw_name; lake.update(tw_opt)
                    if not self.keep_lake_off_towns(lake, town_tiles):
                        continue
                    self.lakes.append(lake)
                    # T-12: the round lake must not reach under a town (its centre is in tile units, 1-based)
                    cr_, cc_, rad = lake['circle']   # as keep_lake_off_towns left it
                    lr_, lc_, lt_ = cr_ - 0.5, cc_ - 0.5, rad / TILE   # centre in tile units from the grid corner
                    under = sorted({nm for (r, c), nm in town_tiles.items()
                                    if math.hypot(max(c - lc_, 0, lc_ - (c + 1)), max(r - lr_, 0, lr_ - (r + 1))) < lt_})
                    if under:
                        self.report['warnings'].append(f"{self.name}: town footprint over a lake: {', '.join(under)} reaches into "
                                                       f"{lake['name']} (round lake, {int(rad)} blocks across its radius) (T-12).")

    def place_legends(self, m, region, town_tiles, used_structures, xoff):
        """Legendary sites and league buildings of one region."""
        # --- legendary sites and leagues
        for p in m['legendary']['points']:
            sid = LEGENDARY.get((region, p['code']))
            if not sid:
                continue
            if sid in used_structures:
                continue
            used_structures.add(sid)
            mv = LEGENDARY_MOVES.get((region, p['code']))
            if mv:   # moved off its atlas spot: on a small island raised out at sea there
                mx, my, mname = mv[:3]
                mopt = mv[3] if len(mv) > 3 else {}
                r_, c_ = self.tile_of(mx + xoff, my)
                spot = self.make_islet(r_, c_, mname, region) or (r_, c_)
                if mopt.get('volcano'):   # a volcanic peak: wider island, rising to the summit where the shrine stands
                    for rr in range(spot[0] - 2, spot[0] + 3):
                        for cc in range(spot[1] - 2, spot[1] + 3):
                            d = max(abs(rr - spot[0]), abs(cc - spot[1]))
                            if not (0 <= rr < self.rows and 0 <= cc < self.cols) or (d == 2 and value_noise(rr * 0.9, cc * 0.9, self.seed + 7) < 0.45):
                                continue
                            lv = (6, 4, 2)[d]
                            if self.codes[rr][cc] in ('.', '~') or int(self.elev[rr][cc] if self.elev[rr][cc] != '.' else 0) < lv:
                                self.codes[rr][cc] = '~' if self.codes[rr][cc] == '.' else self.codes[rr][cc]
                                self.elev[rr][cc] = str(lv)
                                self.elevY[rr][cc] = level_mid_y(lv)
                self.features[spot[0]][spot[1]] = 'L'
                self.landmarks.append({'name': mname, 'cells': [[spot[0] + 1, spot[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})
                self.report['notes'].append(f"{region}: {p['name']} ({sid}) moved to {mname} (LEGENDARY_MOVES).")
                continue
            self.place_landmark(p['name'], p['x'] + xoff, p['y'], sid, region, town_tiles)
        for lm_ in m['landmarks']:
            sids = LEAGUES.get((region, lm_['name']))
            for k, sid in enumerate([sids] if isinstance(sids, str) else (sids or [])):
                if sid not in used_structures:
                    used_structures.add(sid)
                    self.place_landmark(lm_['name'] + ('' if k == 0 else f" ({sid.split(':')[1].replace('_', ' ').title()})"),
                                        lm_['x'] + xoff, lm_['y'], sid, region, town_tiles)

    # ---------------------------------------------------------------- levelled pads (LANDMARK_PADS) and Indigo Plateau
    def level_landmarks(self):
        if not hasattr(self, 'ruins'):
            self.ruins = []
        self.indigo_plateau()
        self.mouths_out_of_caverns()
        self.summit_sites()
        self.cave_connectors()
        for l in self.landmarks:
            sid = l['structure'][0]
            if l.get('roadside') is True and self.roadside_landmark(l, sid):
                continue
            if sid not in LANDMARK_PADS or 'pad' in l or l.get('anchor') in ('buried', 'seabed'):
                continue
            w, d, sink = LANDMARK_PADS[sid]
            r = round(math.hypot(w, d) / 2 + 2)
            l.update({'pad': {'radius': r, 'blend': 32 if r > 40 else 24}, 'anchor': 'pad', 'depth': sink, 'centre': True})
            if sid in FACES:
                l['rotation'] = TURN[(FRONT[sid], FACES[sid])]
            if sid in ENTRANCE_ANCHORED:
                l.update({'anchor': 'entrance', 'depth': 0})
            if sid in SUMMIT_SITES:
                r = max(r, SUMMIT_SITES[sid]['pad'])
                # its summit cave route comes out on the plateau just past the flat top (reaching out to its mouth made the
                # top 30% bigger than it should be, playtest 2026-12-09)
                l.pop('summit_cave_top', None)
                l['pad'] = {'radius': r, 'blend': SUMMIT_SITES[sid].get('blend', 32)}
            if sid in PAD_Y:
                l['pad']['y'] = PAD_Y[sid]
            self.ruins.append((l['region'], l['name'], sid, l['cells'][0], f'levelled pad r={r}, blend {l["pad"]["blend"]}, sunk {sink}'))

    def roadside_landmark(self, l, sid):
        """T-44: a landmark that stands right beside its route (a route's Day Care): the mod levels a pad for it beside the
        road, its front facing the road, near its map tile (RoutePads.planRoadside). Named here: the road route whose path
        passes nearest its tile, its footprint and its front side; no pad of its own."""
        r0, c0 = l['cells'][0][0], l['cells'][0][1]
        def numbers(name):   # the route numbers a route's name covers ('Route 5–6' -> 5, 6)
            out = set()
            for a, b in re.findall(r'(\d+)(?:\s*[\u2013-]\s*(\d+))?', name):
                out |= set(range(int(a), int(b or a) + 1)) if not b or int(b) - int(a) < 20 else {int(a), int(b)}
            return out
        own = re.search(r'Route (\d+)', l['name'])
        best, bd, mine, md = None, None, None, None
        for rt in self.routes:
            if rt.get('kind', 'road') != 'road' or rt.get('region', l['region']) != l['region']:
                continue
            for r, c in rt.get('path', []):
                d = math.hypot(r - r0, c - c0)
                if bd is None or d < bd:
                    best, bd = rt['name'], d
                if own and int(own.group(1)) in numbers(rt['name']) and (md is None or d < md):
                    mine, md = rt['name'], d
        if mine is not None and md <= 2:   # the route it is named after, if it passes close (a Day Care is that route's)
            best = mine
        w, d, sink = LANDMARK_PADS.get(sid, (16, 16, 1))
        l.pop('roadside')
        if best is None:
            self.report['notes'].append(f"{l['region']}: {l['name']} ({sid}) has no route near it; levelled on its tile.")
            return False
        l.update({'roadside': best, 'footprint': [w, d], 'front': FRONT.get(sid, 'N'), 'depth': sink})
        self.ruins.append((l['region'], l['name'], sid, l['cells'][0], f'beside {best} (the mod picks the site), footprint {w}x{d}'))
        return True

    def summit_sites(self):
        """SUMMIT_SITES: move each summit landmark onto the broadest high ground near its atlas spot, clear of towns, and
        raise that block of tiles so the mountain always has a big top."""
        towns = [(r, c) for cells in self.town_cells.values() for r, c in cells]
        self.plateau = set()   # tiles written as plateau ('9p') in the elevation map
        for l in self.landmarks:
            spec = SUMMIT_SITES.get(l['structure'][0])
            if not spec:
                continue
            r0, c0 = l['cells'][0][0] - 1, l['cells'][0][1] - 1
            k, n = spec['radius'], spec['search']
            lvl = lambda r, c: int(self.elev[r][c]) if 0 <= r < self.rows and 0 <= c < self.cols and self.elev[r][c] not in ('.', None) and self.is_land(r, c) else 0
            def free(r, c):
                if not (0 <= r < self.rows and 0 <= c < self.cols) or not self.is_land(r, c):
                    return False
                if (r, c) != (r0, c0) and self.features[r][c] != '.':
                    return False
                return all(max(abs(r - tr), abs(c - tc)) >= spec['town_clear'] for tr, tc in towns)
            cands = []
            for r in range(r0 - n, r0 + n + 1):
                for c in range(c0 - n, c0 + n + 1):
                    if not free(r, c):
                        continue
                    block = [lvl(a, b) for a in range(r - k, r + k + 1) for b in range(c - k, c + k + 1)]
                    cands.append((sum(block) / len(block), -math.hypot(r - r0, c - c0), r, c))
            if not cands:
                self.report['warnings'].append(f"{l['region']}: no summit tile for {l['name']} within {n} tiles; left at its atlas spot.")
                continue
            mean, _, r, c = max(cands)
            if (r, c) != (r0, c0):
                self.features[r0][c0] = '.'
                self.features[r][c] = 'L'
                l['cells'] = [[r + 1, c + 1]]
            raised = 0
            for a in range(r - k, r + k + 1):
                for b in range(c - k, c + k + 1):
                    if 0 <= a < self.rows and 0 <= b < self.cols and self.is_land(a, b) and self.features[a][b] in ('.', 'L', 'R', 'C', 'E') and lvl(a, b) < spec['level']:
                        self.elev[a][b] = str(spec['level'])
                        self.elevY[a][b] = max(self.elevY[a][b] or 0, level_mid_y(spec['level']))
                        raised += 1
                    if 0 <= a < self.rows and 0 <= b < self.cols and self.is_land(a, b) and self.features[a][b] in ('.', 'L', 'R', 'C', 'E'):
                        self.plateau.add((a, b))
            if spec.get('cave'):
                self.summit_cave(l, r, c, spec['cave'], towns)
            if spec.get('up'):
                self.summit_passage(l, r, c, spec['up'])
            d = min(max(abs(r - tr), abs(c - tc)) for tr, tc in towns) if towns else 99
            self.report['notes'].append(f"{l['region']}: {l['name']} on a summit at tile [{r + 1}, {c + 1}] "
                                        f"(moved {max(abs(r - r0), abs(c - c0))} tiles; mean level {mean:.1f} around it; "
                                        f"{raised} tiles raised to level {spec['level']}; {d} tiles from the nearest town; "
                                        f"{sum(1 for t in self.plateau if max(abs(t[0] - r), abs(t[1] - c)) <= k)} plateau tiles).")

    def summit_passage(self, l, r, c, up):
        """The way up to a summit site from a cavern drawn as a map (SUMMIT_SITES 'up')."""
        cvn = next((v for v in getattr(self, 'caverns', []) if v.get('region') == l['region'] and v['name'] == up['cavern'] and v.get('grid')), None)
        if not cvn:
            return
        dr, dc = {'N': (-1, 0), 'S': (1, 0), 'E': (0, 1), 'W': (0, -1)}[up['side']]
        path = [[r + dr * k + 1, c + dc * k + 1] for k in (1, 2)]
        cvn['cells'] = [x for x in cvn['cells'] if x != path[0]]   # its mouth
        if path[1] not in cvn['cells']:
            cvn['cells'].append(path[1])
        for k, (a, b) in enumerate(path):
            self.features[a - 1][b - 1] = 'CE'[k == 0]
        self.caves.append({'name': f"{cvn['name']} entrance", 'entrances': [path[0], path[1]], 'path': path, 'width': 9, 'style': 'stone',
                           'region': l['region'], 'noRoad': [0], 'climb': round(self.elevY[r][c] or level_mid_y(9)) - 100})   # (how far over the low ground by the cave it comes out)

    def summit_cave(self, l, r, c, cv, towns):
        """A cave route from beside a summit site down through its mountain (SUMMIT_SITES 'cave')."""
        dr, dc = {'N': (-1, 0), 'S': (1, 0), 'E': (0, 1), 'W': (0, -1)}[cv['side']]
        lvl = lambda a, b: int(self.elev[a][b]) if self.elev[a][b] not in ('.', None) else 0
        ok = lambda a, b: (0 <= a < self.rows and 0 <= b < self.cols and self.is_land(a, b) and self.features[a][b] == '.'
                           and (a, b) not in towns)
        starts = [(r + dr + (dc and o), c + dc + (dr and o)) for o in (0, -1, 1)]   # right beside the site, so its pad can reach the mouth
        starts = [t for t in starts if ok(*t)]
        if not starts:
            self.report['warnings'].append(f"{l['region']}: no room for {cv['name']} beside {l['name']}.")
            return
        path = [starts[0]]
        tset = set(towns)
        def at_exit(a, b):   # next to a town or a route (people arrive there), or down on low ground
            near = [(a + i, b + j) for i in (-1, 0, 1) for j in (-1, 0, 1) if (i or j) and 0 <= a + i < self.rows and 0 <= b + j < self.cols]
            return lvl(a, b) <= cv['exit_level'] or any(t in tset or self.features[t[0]][t[1]] == 'R' for t in near)
        while len(path) < cv['max_len'] and not (len(path) > 1 and at_exit(*path[-1])):
            a, b = path[-1]
            steps = [(a + dr + (dc and o), b + dc + (dr and o)) for o in (0, -1, 1)]   # ahead, then ahead-left/right
            steps = [t for t in steps if ok(*t) and t not in path]
            if not steps:
                break
            path.append(min(steps, key=lambda t: (lvl(*t), steps.index(t))))
        if len(path) < 2 or not at_exit(*path[-1]):
            self.report['warnings'].append(f"{l['region']}: {cv['name']} found no low exit within {cv['max_len']} tiles "
                                           f"(stopped at level {lvl(*path[-1])}); not added.")
            return
        for i, (a, b) in enumerate(path):
            self.features[a][b] = 'E' if i in (0, len(path) - 1) else 'C'
        # Both ends are surface mouths: a cave route ending on a cavern tile would lead down into that cavern instead
        # (Mt. Coronet's cavern and the Grand Underground cover most of the range), so its end tiles leave any cavern.
        ends = {(path[0][0] + 1, path[0][1] + 1), (path[-1][0] + 1, path[-1][1] + 1)}
        l['summit_cave_top'] = (path[0][0] - r, path[0][1] - c)   # tiles from the site (read by level_landmarks)
        for cvn in getattr(self, 'caverns', []):
            if cvn.get('region', l['region']) == l['region']:
                cvn['cells'] = [x for x in cvn['cells'] if tuple(x) not in ends]
        self.caves.append({'name': cv['name'], 'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                           'path': [[a + 1, b + 1] for a, b in path], 'width': 9, 'style': 'stone', 'region': l['region'],
                           'noRoad': [0]})   # its top mouth opens on the summit pad; no road climbs there
        self.report['notes'].append(f"{l['region']}: {cv['name']}: a {len(path)}-tile cave route from beside {l['name']} "
                                    f"to tile [{path[-1][0] + 1}, {path[-1][1] + 1}] (level {lvl(*path[-1])}).")
