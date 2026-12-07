"""Elevation and line geometry for the atlas converter: route levels, switchbacks, noise, curves."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import (
    BIG_CITIES,
    CCS_TOWNS,
    GYMS,
    LEVEL_Y,
    REPLACED,
    SEA_Y,
    STORY_BUILDINGS,
    TILE,
    TOWN_GROWTH,
    build_tiles,
    has_big_building,
)

def in_fix_area(lm, r, c, xoff, shape, seed):
    """Is tile (r, c) inside a fix area (atlas units of its region)? The test point is jittered by two octaves of smooth
    noise, so area edges wander instead of following tile lines."""
    x, y = (c - lm.M + 0.5) / lm.tpu - xoff, (r - lm.M + 0.5) / lm.tpu
    x += (value_noise(x * 3.0, y * 3.0, seed) - 0.5) * 0.24 + (value_noise(x * 9.0, y * 9.0, seed + 5) - 0.5) * 0.08
    y += (value_noise(x * 3.0, y * 3.0, seed + 1) - 0.5) * 0.24 + (value_noise(x * 9.0, y * 9.0, seed + 6) - 0.5) * 0.08
    if shape[0] == 'ellipse':
        _, cx, cy, rx, ry = shape
        return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1
    return point_in_poly(x, y, shape[1])

# Wetlands lowered to just above sea level (elevation level 0, about Y 63-66) so the swamps hold water, as the games'
# marshes do. Each: (region, label, shape, options). The area (same units and jittered edges as BIOME_FIXES) drops to
# 'level'; the land around it steps down one level per tile ('ring' tiles at most), so there are no cliffs; tiles of
# 'keep_biomes' (mountains) and elevated lakes with two tiles round them keep their height. Town tiles go to level 1 so
# the town stays dry. 'pools': (count, min radius, max radius) round Cobble Regions lakes a couple of blocks below the ground,
# kept off roads and towns, for open water among the reeds. 'keep_min_level': ground at or above this level keeps its
# height too; 'max_step': levels per tile allowed against ground that keeps its height (default 1); 'rim': raise the ring
# round the area to this level (never lower), a crater wall. Applied before the places, so rivers and lakes follow.
ELEVATION_FIXES = [
    # Great Marsh: north of Pastoria and the lowland the atlas has south of it, draining to the sea; Lake Valor (Y 94) keeps
    # its height. Route 212 west of it stays on the plateau and ramps down.
    ('Sinnoh', 'Great Marsh wetland', ('poly', [(5.35, 7.6), (5.8, 7.45), (6.35, 7.48), (6.65, 7.65), (6.75, 8.0), (6.95, 8.35), (7.3, 8.8), (7.65, 8.95),
                                                (7.7, 9.4), (7.05, 9.5), (6.4, 9.6), (5.7, 9.5), (5.4, 8.9), (5.3, 8.3)]),
     {'level': 0, 'ring': 4, 'pools': (9, 28, 56)}),
    # Icirrus City and Route 8: the flooded marsh east of the city; Twist Mountain to the south keeps its height.
    # (C1: at 6 tiles per unit Twist Mountain's foot is only 3-5 tiles south; with one level per tile the marsh could not
    # get below level 2-5 there, so no pool was placed. Mountains (level 6+) keep their height, and the marsh may drop two
    # levels per tile at their foot.)
    ('Unova', 'Icirrus wetland', ('poly', [(2.85, 2.15), (4.45, 2.15), (4.5, 3.0), (2.85, 3.0)]),
     {'level': 0, 'ring': 4, 'keep_biomes': ['terralith:rocky_mountains'], 'keep_min_level': 6, 'max_step': 2, 'pools': (5, 20, 40)}),
    # Giant Chasm: a crater with a forest floor (D9): the floor lowered to level 2 inside a rim of level 5.
    ('Unova', 'Giant Chasm crater', ('ellipse', 8.94, 2.14, 0.3, 0.27), {'level': 2, 'ring': 1, 'rim': 5, 'max_step': 3, 'keep_min_level': 7}),
    # Rusturf Tunnel: the rock ridge it cuts through just west of Verdanturf, joining the high ground to its north. The
    # atlas left the tunnel under level 2-4 ground. ('raise': ground is only raised, and towns keep their height.)
    # Waiting for the maintainer's OK on the render (views/map-fidelity/rusturf_ridge_preview.png); uncomment to apply.
    # ('Hoenn', 'Rusturf ridge', ('ellipse', 1.92, 3.2, 0.16, 0.25), {'level': 5, 'ring': 2, 'raise': True}),
]

def level_mid_y(lvl):
    lo = LEVEL_Y[lvl - 1] if lvl > 0 else SEA_Y
    return (lo + (LEVEL_Y[lvl] if lvl < len(LEVEL_Y) else lo + 40)) / 2

# Stretches of land routes the games make caves (the atlas draws them as land): a route's `throughCave` names the cave
# system it passes through. The part of the route within ROUTE_CAVE_REACH atlas units of that cave's footprint becomes a
# cave route (a tunnel); a land stub shorter than ROUTE_CAVE_STUB left at either end joins the cave.
ROUTE_CAVE_REACH, ROUTE_CAVE_STUB = 0.12, 0.3

# Where the games put each cavern's way in comes from the Caves map: caveSystems[].access lists one entrance passage
# per target. Without it the passage surfaces by whatever road or town is nearest. A target is a route ('Route 42': that
# route and its numbered parts; '=Route 5–6': that part only; sea routes too, for island caves), a town ('town:Dewford')
# or 'island': the land over the cavern, for a cave island reached by boat. The mouth is the passage end nearest the
# target; a mouth by a sea route gets no road. A target with no land near enough falls back to the nearest road.
# caveSystems[].boatFrom names the town a boat leaves from for an 'island' cave: a sea route runs from the town's shore
# to the island's cave mouth. A route's `fromCave` (routes[]) starts the route inside that cavern instead of at a town.
CAVERN_ACCESS_REACH = 16   # tiles past the shortest passage searched for a mouth by a pinned target

# Land routes and the ground round them: along a route the elevation never steps more than one level from tile to tile
# (peaks under the line are lowered), and the tiles beside it (ROUTE_BAND tiles either side) rise at most one level per
# tile away from it, so routes run in gentle valleys instead of being cut through steep ground. Cave routes are left out
# (their mountains stay), and so is everything farther than ROUTE_BAND from a route.
ROUTE_BAND = 2

def smooth_route_elevation(lm):
    """Lower the ground along and beside every land route (after build_places)."""
    changed = {}
    def lv(r, c):
        v = lm.elev[r][c]
        return None if v == '.' else int(v)
    def put(r, c, v):
        if lv(r, c) is None or v >= lv(r, c):
            return
        changed[lm.routes_name] = changed.get(lm.routes_name, 0) + 1
        lm.elev[r][c] = str(v)
        lm.elevY[r][c] = level_mid_y(v)
    for rt in lm.routes:
        if rt.get('bridge'):
            continue
        path = [(r - 1, c - 1) for r, c in rt['path']]
        path = [(r, c) for r, c in path if 0 <= r < lm.rows and 0 <= c < lm.cols and lm.features[r][c] not in ('C', 'E') and lv(r, c) is not None]
        if len(path) < 2:
            continue
        lm.routes_name = rt['name']
        levels = [lv(r, c) for r, c in path]
        # a 1-level-per-tile grade along the line, lowering only (from both ends)
        for i in range(1, len(levels)):
            levels[i] = min(levels[i], levels[i - 1] + 1)
        for i in range(len(levels) - 2, -1, -1):
            levels[i] = min(levels[i], levels[i + 1] + 1)
        for (r, c), v in zip(path, levels):
            put(r, c, v)
        # the band beside it: at most one level more per tile away from the line
        for (r, c), v in zip(path, levels):
            for dr in range(-ROUTE_BAND, ROUTE_BAND + 1):
                for dc in range(-ROUTE_BAND, ROUTE_BAND + 1):
                    rr, cc = r + dr, c + dc
                    if not (0 <= rr < lm.rows and 0 <= cc < lm.cols) or lm.features[rr][cc] in ('C', 'E'):
                        continue
                    put(rr, cc, v + max(abs(dr), abs(dc)))
    if changed:
        lm.report['notes'].append('Route elevation smoothing (ROUTE_BAND): tiles lowered per route: ' +
                                  ', '.join(f'{k} {v}' for k, v in sorted(changed.items())))

# Switchbacks: where a land route still climbs more than SWITCHBACK_GRADE from one tile to the next (after the route
# elevation smoothing; the elevation levels' mid heights, steep in the mountains), the route gets 'switchbacks' entries
# {at: path index, rise: blocks}; Cobble Regions zig-zags the road between those two tiles at a gentle grade.
SWITCHBACK_GRADE = 0.25

def add_switchbacks(lm):
    got = []
    for rt in lm.routes:
        if rt.get('bridge'):
            continue
        sb = []
        path = rt['path']
        for i in range(len(path) - 1):
            (r0, c0), (r1, c1) = [(p[0] - 1, p[1] - 1) for p in (path[i], path[i + 1])]
            if not all(0 <= r < lm.rows and 0 <= c < lm.cols for r, c in ((r0, c0), (r1, c1))):
                continue
            if lm.features[r0][c0] in ('C', 'E') or lm.features[r1][c1] in ('C', 'E') or '.' in (lm.elev[r0][c0], lm.elev[r1][c1]):
                continue
            rise = abs(level_mid_y(int(lm.elev[r1][c1])) - level_mid_y(int(lm.elev[r0][c0])))
            if rise / (TILE * math.hypot(r1 - r0, c1 - c0)) > SWITCHBACK_GRADE:
                sb.append({'at': i, 'rise': round(rise)})
        # The links into a town at either end: the route's first or last tile against the town tile beside it (Route
        # 216-217 climbed ~110 blocks in ~60 out of Celestic, whose tile is level 3 under a level-9 summit tile).
        # 'at' -1 is the start town -> first tile; 'at' len(path) - 1 is the last tile -> end town.
        for i, end in ((-1, path[0]), (len(path) - 1, path[-1])):
            r0, c0 = end[0] - 1, end[1] - 1
            if not (0 <= r0 < lm.rows and 0 <= c0 < lm.cols) or lm.features[r0][c0] in ('C', 'E') or lm.elev[r0][c0] == '.':
                continue
            towns = [(r0 + dr, c0 + dc) for dr in (-1, 0, 1) for dc in (-1, 0, 1) if (dr or dc)
                     and 0 <= r0 + dr < lm.rows and 0 <= c0 + dc < lm.cols and lm.features[r0 + dr][c0 + dc] == 'T' and lm.elev[r0 + dr][c0 + dc] != '.']
            if not towns:
                continue
            rt_ = min(towns, key=lambda t: math.hypot(t[0] - r0, t[1] - c0))
            rise = abs(level_mid_y(int(lm.elev[r0][c0])) - level_mid_y(int(lm.elev[rt_[0]][rt_[1]])))
            # the road meets the town at its edge, half a tile from the route tile's centre
            if rise / (TILE * 0.5 * math.hypot(rt_[0] - r0, rt_[1] - c0)) > SWITCHBACK_GRADE:
                sb.append({'at': i, 'rise': round(rise), 'town': True})
        if sb:
            rt['switchbacks'] = sb
            got.append(f"{rt['name']} ({len(sb)})")
    if got:
        lm.report['notes'].append('Switchbacks (SWITCHBACK_GRADE): ' + ', '.join(got))

def apply_elevation_fixes(lm):
    """ELEVATION_FIXES on a landmass's grids (after build_grids, before build_places)."""
    for m, xoff in lm.regions:
        town_cells = {t for nm, plan in lm.town_plan.items() for t in plan[3]}   # same footprints as build_places
        lake_guard = {(r + dr, c + dc) for r, c, _ in lm.elevated_water for dr in range(-2, 3) for dc in range(-2, 3)}
        for region, label, shape, opt in ELEVATION_FIXES:
            if region != m['name']:
                continue
            keep = set(opt.get('keep_biomes', []))
            keep_lvl = opt.get('keep_min_level', 99)   # ground at or above this level keeps its height (mountains stay)
            def fixed(r, c):
                k = lm.codes[r][c]
                return (r, c) in lake_guard or (k in lm.B and REPLACED.get(lm.B[k][1], lm.B[k][1]) in keep)                     or (lm.elev[r][c] != '.' and int(lm.elev[r][c]) >= keep_lvl)
            seed = lm.seed + sum(map(ord, label))
            land = lambda r, c: 0 <= r < lm.rows and 0 <= c < lm.cols and lm.codes[r][c] != '.'
            core = [(r, c) for r in range(lm.rows) for c in range(lm.cols)
                    if land(r, c) and not fixed(r, c) and in_fix_area(lm, r, c, xoff, shape, seed)]
            dist = {t: 0 for t in core}   # 8-neighbour steps from the core, out to the ring width
            frontier = core
            for d in range(1, opt.get('ring', 4) + 1):
                nxt = []
                for r, c in frontier:
                    for dr in (-1, 0, 1):
                        for dc in (-1, 0, 1):
                            t = (r + dr, c + dc)
                            if t not in dist and land(*t):
                                dist[t] = d
                                nxt.append(t)
                frontier = nxt
            if opt.get('raise'):   # a ridge: up to the level inside, one level less per tile outward, never lowered
                raised = 0
                for (r, c), d in dist.items():
                    if (r, c) in town_cells or lm.elev[r][c] == '.':
                        continue
                    want = opt['level'] - d
                    if want > int(lm.elev[r][c]):
                        lm.elev[r][c] = str(want)
                        lm.elevY[r][c] = max(lm.elevY[r][c] or 0, level_mid_y(want))
                        raised += 1
                lm.report['notes'].append(f"{m['name']}: ridge '{label}': {raised} tiles raised (to level {opt['level']} inside, "
                                          f"one level less per tile around it) (ELEVATION_FIXES).")
                continue
            # target: the wetland level inside, one level more per tile outward, never above the old ground
            new = {}
            for (r, c), d in dist.items():
                if fixed(r, c) or lm.elev[r][c] == '.':
                    continue
                want = opt['level'] + d
                if (r, c) in town_cells:
                    want = max(want, 1)
                new[(r, c)] = min(want, int(lm.elev[r][c]))
                if opt.get('rim') and d >= 1 and (r, c) not in town_cells:   # a crater wall round the floor
                    new[(r, c)] = max(int(lm.elev[r][c]), opt['rim'])
            # no step of more than one level ('max_step' levels) to any neighbour that keeps its height (mountains, lake
            # rims, ground beyond the ring): raise the lowered tiles there just enough
            step = opt.get('max_step', 1)
            changed = True
            while changed:
                changed = False
                for (r, c), v in new.items():
                    hi = max((new.get((r + dr, c + dc), int(lm.elev[r + dr][c + dc]) if lm.elev[r + dr][c + dc] != '.' else 0)
                              for dr in (-1, 0, 1) for dc in (-1, 0, 1)
                              if (dr or dc) and 0 <= r + dr < lm.rows and 0 <= c + dc < lm.cols), default=0)
                    if hi - step > v:
                        new[(r, c)] = hi - step
                        changed = True
            lowered = 0
            for (r, c), v in new.items():
                if v < int(lm.elev[r][c]):
                    lm.elev[r][c] = str(v)
                    lm.elevY[r][c] = min(lm.elevY[r][c] if lm.elevY[r][c] is not None else 999, level_mid_y(v))
                    lowered += 1
                elif v > int(lm.elev[r][c]) and opt.get('rim'):
                    lm.elev[r][c] = str(v)
                    lm.elevY[r][c] = max(lm.elevY[r][c] or 0, level_mid_y(v))
            lm.wetland_core = getattr(lm, 'wetland_core', {})
            lm.wetland_core[label] = (opt, [t for t in core if lm.elev[t[0]][t[1]] == str(opt['level'])])
            lm.report['notes'].append(f"{m['name']}: wetland '{label}': {len(core)} tiles in the area, {lowered} tiles lowered "
                                      f"(to level {opt['level']} inside, stepping up one level per tile around it) (ELEVATION_FIXES).")

def add_wetland_pools(lm):
    """Round shallow lakes in each ELEVATION_FIXES wetland (after build_places: roads and towns are known)."""
    for label, (opt, core) in getattr(lm, 'wetland_core', {}).items():
        if not opt.get('pools'):
            continue
        count, rmin, rmax = opt['pools']
        seed = lm.seed + sum(map(ord, label))
        # off roads, landmarks and caves, and a tile clear of towns (a pool is at most ~100 blocks across)
        busy = {(r + dr, c + dc) for r in range(lm.rows) for c in range(lm.cols) if lm.features[r][c] == 'T'
                for dr in (-1, 0, 1) for dc in (-1, 0, 1)} |                {(r, c) for r in range(lm.rows) for c in range(lm.cols) if lm.features[r][c] in ('R', 'L', 'E', 'C')}
        cand = sorted((t for t in core if t not in busy and lm.codes[t[0]][t[1]] not in ('.', '~')), key=lambda t: _hash01(t[0], t[1], seed))
        picked = []
        for r, c in cand:
            if len(picked) >= count:
                break
            if all(max(abs(r - pr), abs(c - pc)) >= max(2, round(3 * lm.S)) for pr, pc in picked):
                picked.append((r, c))
        for i, (r, c) in enumerate(picked):
            rad = int(rmin + (rmax - rmin) * _hash01(r, c, seed + 9))
            jr, jc = _hash01(r, c, seed + 3) - 0.5, _hash01(r, c, seed + 4) - 0.5
            lm.lakes.append({'name': f'{label} pool {i + 1}', 'circle': [round(r + 1 + jr * 0.5, 2), round(c + 1 + jc * 0.5, 2), rad],
                             'below': 2, 'bank': 10, 'depth': 3})
        lm.report['notes'].append(f"{lm.name}: wetland '{label}': {len(picked)} shallow pools (ELEVATION_FIXES).")

def town_size(t):
    """Tiles across a town's square. A place with a city build (the big cities, Mauville, Rustboro, Slateport) is sized
    from its build and band (build_tiles: 5 or 6). Otherwise 4 for big cities, 3 for cities and pack-village towns, 2 for
    the hand-made CCS towns; one more for a town or city with a gym
    or a big story/landmark building (Ecruteak's towers, Eterna's Galactic building), so at least 10 houses fit beside
    it. Floating towns and towns grown by TOWN_GROWTH keep their size."""
    if t['kind'] != 'water town' and build_tiles(t['name']):
        return build_tiles(t['name'])
    n = 4 if t['name'] in BIG_CITIES else 3 if t['kind'] in ('city', 'version site') else 2
    if t['kind'] != 'water town' and t['name'] not in BIG_CITIES and t['name'] not in TOWN_GROWTH and (
            t['name'] in GYMS or has_big_building(t['name']) or t['name'] in STORY_BUILDINGS):
        n += 1
    # Small towns on a pack village (BCA, CTOV, Repurposed Structures) need 3 tiles for 10 houses; the hand-made CCS
    # towns are laid out for their own size.
    if t['kind'] == 'town' and t['name'] not in CCS_TOWNS and t['name'] not in TOWN_GROWTH:
        n = max(n, 3)
    return n


LAKE_TOWN_GAP = 24     # blocks of shore a round lake keeps from a town footprint (keep_lake_off_towns, T-12)
LAKE_TOWN_MOVE = 240   # blocks a round lake moves at most to clear the towns
LAKE_TOWN_MIN_R = 0.6  # smallest share of its radius a round lake shrinks to when moving it can't clear the towns
LAKE_NUDGE = 2         # tiles: farthest a city-build footprint is moved to keep it off a lake's water (plan_towns, T-12)
PORT_SIDES = {'N': (-1, 0), 'S': (1, 0), 'E': (0, 1), 'W': (0, -1)}
PORT_OPEN_SEA = 400     # tiles: an ocean area at least this big counts as open sea
PORT_MAX_INLET = 3      # tiles: longest inlet the converter cuts to reach open sea (longer means the coast is wrong: fix it in ATLAS_COAST_FIXES)

# ------------------------------------------------------------------------------------------------ helpers

# Lower ground: the atlas's lowlands, hills and uplands sat high (land round the Lake of Rage at Y ~115). Ground below
# MOUNTAIN_Y is brought down (lowland near Y 64-75, uplands a little above), ramping back up into the mountains, which keep
# their heights (levels 6-9). Tiles near a mountain step down at most one level per tile (see build_grids).
MOUNTAIN_Y = 138       # atlas ground at or above this is mountain: unchanged
LOW_TOP = 115          # ground up to here is squeezed toward sea level by LOW_FACTOR
LOW_FACTOR = 0.4

def ground_remap(y):
    if y is None or y >= MOUNTAIN_Y or y <= SEA_Y:
        return y
    low = lambda v: SEA_Y + (v - SEA_Y) * LOW_FACTOR
    if y <= LOW_TOP:
        return low(y)
    f = (y - LOW_TOP) / (MOUNTAIN_Y - LOW_TOP)   # a smooth ramp from the squeezed uplands into the mountain foot
    f = f * f * (3 - 2 * f)
    return low(LOW_TOP) + (MOUNTAIN_Y - low(LOW_TOP)) * f

def level_for(y):
    for i, top in enumerate(LEVEL_Y):
        if y < top:
            return i
    return 9

def bilinear(grid, fx, fy):
    """grid[row][col] of numbers (None allowed); fx/fy in fractional atlas-tile coords (cell centres at .5)."""
    rows, cols = len(grid), len(grid[0])
    x, y = fx - 0.5, fy - 0.5
    x0, y0 = max(0, min(cols - 1, int(math.floor(x)))), max(0, min(rows - 1, int(math.floor(y))))
    x1, y1 = min(cols - 1, x0 + 1), min(rows - 1, y0 + 1)
    tx, ty = max(0.0, min(1.0, x - x0)), max(0.0, min(1.0, y - y0))
    vals = [(grid[y0][x0], (1 - tx) * (1 - ty)), (grid[y0][x1], tx * (1 - ty)), (grid[y1][x0], (1 - tx) * ty), (grid[y1][x1], tx * ty)]
    vals = [(v, w) for v, w in vals if v is not None]
    tw = sum(w for _, w in vals)
    return sum(v * w for v, w in vals) / tw if tw > 0 else None

def line_tiles(pts, tpu):
    """Rasterise a polyline (units) into an ordered, 8-connected list of (row, col) tiles."""
    out = []
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(2, int(math.hypot(x1 - x0, y1 - y0) * tpu * 4))
        for i in range(n + 1):
            t = i / n
            c, r = int(math.floor((x0 + (x1 - x0) * t) * tpu)), int(math.floor((y0 + (y1 - y0) * t) * tpu))
            if not out or out[-1] != (r, c):
                if out:  # keep 8-connectivity
                    pr, pc = out[-1]
                    while abs(r - pr) > 1 or abs(c - pc) > 1:
                        pr += (r > pr) - (r < pr); pc += (c > pc) - (c < pc)
                        out.append((pr, pc))
                    if out[-1] == (r, c):
                        continue
                out.append((r, c))
    # drop immediate back-and-forth duplicates
    clean = []
    for t in out:
        if t not in clean[-2:]:
            if clean and max(abs(t[0] - clean[-1][0]), abs(t[1] - clean[-1][1])) > 1:
                clean.append(clean[-2])   # dropping a back-and-forth left a gap (coarse scales): step back instead
            clean.append(t)
    return clean

def _hash01(i, j, seed):
    h = (i * 374761393 + j * 668265263 + seed * 982451653) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0

def value_noise(x, y, seed):
    """Smooth 2D value noise in [0, 1]."""
    i, j = math.floor(x), math.floor(y)
    fx, fy = x - i, y - j
    sx, sy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = _hash01(i, j, seed), _hash01(i + 1, j, seed)
    c, d = _hash01(i, j + 1, seed), _hash01(i + 1, j + 1, seed)
    return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy

def components(cells):
    """8-connected groups of (r, c)."""
    left, out = set(cells), []
    while left:
        stack = [left.pop()]; grp = []
        while stack:
            r, c = stack.pop(); grp.append((r, c))
            for dr in (-1, 0, 1):
                for dc in (-1, 0, 1):
                    n = (r + dr, c + dc)
                    if n in left:
                        left.remove(n); stack.append(n)
        out.append(grp)
    return out

def point_in_poly(x, y, poly):
    inside = False
    for (x1, y1), (x2, y2) in zip(poly, poly[1:] + poly[:1]):
        if (y1 > y) != (y2 > y) and x < x1 + (y - y1) * (x2 - x1) / (y2 - y1):
            inside = not inside
    return inside

def chaikin(pts, iterations=3):
    """Round corners (corner cutting); keeps both end points."""
    for _ in range(iterations):
        if len(pts) < 3:
            return pts
        out = [pts[0]]
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            out.append((0.75 * x0 + 0.25 * x1, 0.75 * y0 + 0.25 * y1))
            out.append((0.25 * x0 + 0.75 * x1, 0.25 * y0 + 0.75 * y1))
        out.append(pts[-1])
        pts = out
    return pts

def meander(pts, seed, amplitude=0.07, wavelength=0.55, step=0.03, keep=None):
    """Resample a polyline (units) and push it sideways by smooth noise, tapering to zero at both ends.
    keep(x, y) -> False rejects a displaced point (e.g. it would be in the sea)."""
    segs = list(zip(pts, pts[1:]))
    lengths = [math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in segs]
    total = sum(lengths)
    if total <= 0:
        return pts
    out, s, i, acc = [], 0.0, 0, 0.0
    while s <= total + 1e-9:
        while i < len(segs) - 1 and acc + lengths[i] < s:
            acc += lengths[i]; i += 1
        (x0, y0), (x1, y1) = segs[i]
        L = lengths[i] or 1e-9
        t = max(0.0, min(1.0, (s - acc) / L))
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        nx, ny = -(y1 - y0) / L, (x1 - x0) / L
        taper = max(0.0, min(1.0, s / 0.15, (total - s) / 0.15))
        off = (value_noise(s / wavelength, 0.37, seed) * 2 - 1) * amplitude * taper
        px, py = x + nx * off, y + ny * off
        out.append((px, py) if keep is None or keep(px, py) else (x, y))
        s += step
    out[-1] = pts[-1]
    return out

# Land routes bend through the low ground beside their line (valleys, hill spines rather than straight up and down
# slopes): each point of the meandered line moves up to VALLEY_SEEK units sideways to where the planned ground (bedY) is
# lowest, a sideways move costing VALLEY_COST blocks of height per unit; the offsets are smoothed and taper to zero at both
# ends, so the games' endpoints and the route's general course stay.
VALLEY_SEEK, VALLEY_COST, VALLEY_SMOOTH = 0.3, 45.0, 8

def seek_valley(pts, bed, keep=None):
    n = len(pts)
    if n < 8:
        return pts, 0.0
    offs, normals = [], []
    for i in range(n):
        (x0, y0), (x1, y1) = pts[max(0, i - 1)], pts[min(n - 1, i + 1)]
        L = math.hypot(x1 - x0, y1 - y0) or 1e-9
        nx, ny = -(y1 - y0) / L, (x1 - x0) / L
        normals.append((nx, ny))
        best, bo = None, 0.0
        k = -VALLEY_SEEK
        while k <= VALLEY_SEEK + 1e-9:
            x, y = pts[i][0] + nx * k, pts[i][1] + ny * k
            h = bed(x, y)
            if h is not None and (keep is None or keep(x, y)):
                cost = h + VALLEY_COST * abs(k)
                if best is None or cost < best:
                    best, bo = cost, k
            k += 0.05
        offs.append(bo)
    for _ in range(2):
        offs = [sum(offs[max(0, i - VALLEY_SMOOTH):i + VALLEY_SMOOTH + 1]) / len(offs[max(0, i - VALLEY_SMOOTH):i + VALLEY_SMOOTH + 1]) for i in range(n)]
    arc = [0.0]
    for a, b in zip(pts, pts[1:]):
        arc.append(arc[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
    out, moved = [], 0.0
    for i, (x, y) in enumerate(pts):
        taper = max(0.0, min(1.0, arc[i] / 0.2, (arc[-1] - arc[i]) / 0.2))
        o = offs[i] * taper
        q = (x + normals[i][0] * o, y + normals[i][1] * o)
        if keep is not None and not keep(*q):
            q, o = (x, y), 0.0
        out.append(q)
        moved = max(moved, abs(o))
    out[0], out[-1] = pts[0], pts[-1]
    return out, moved

# Scales (blocks per atlas unit). Only the wilderness differs: towns, roads, ports, lakes, caverns and heights are the same.
SCALES = {'normal': 480, 'test': 240, 'original': 960}
MARGIN = 10   # tiles of extra space around each landmass at REF_TPU (scaled with the wilderness), for coasts past the frame
