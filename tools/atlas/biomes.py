"""Biome passes of the atlas converter: fixes, patches, smoothing, land extensions, cave biomes."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import BIOME_FIXES, LEVEL_Y, REF_TPU, REPLACED, SEA_Y, TILE
from atlas.terrain import add_wetland_pools, in_fix_area, level_mid_y, value_noise

def water_distance(lm):
    """Tiles (8-neighbour steps) from each tile to the nearest water tile ('.'); water itself is 0."""
    INF = 10 ** 6
    dist = [[0 if lm.codes[r][c] == '.' else INF for c in range(lm.cols)] for r in range(lm.rows)]
    frontier = [(r, c) for r in range(lm.rows) for c in range(lm.cols) if dist[r][c] == 0]
    d = 0
    while frontier:
        d += 1
        nxt = []
        for r, c in frontier:
            for dr in (-1, 0, 1):
                for dc in (-1, 0, 1):
                    a, b = r + dr, c + dc
                    if 0 <= a < lm.rows and 0 <= b < lm.cols and dist[a][b] > d:
                        dist[a][b] = d
                        nxt.append((a, b))
        frontier = nxt
    return dist

def fix_min_tiles(lm):
    """G1: a fix covering fewer land tiles than this is a speck in the world (16 at the normal scale)."""
    return max(4, int(round(SMOOTHING['min_patch'] * (lm.tpu / REF_TPU) ** 2)))

def apply_biome_fixes(lm, late=False):
    """BIOME_FIXES on a built landmass (after build_places, so raised islets exist and towns are known). Fixes with
    'late': True run again after smoothing and the altitude rule (apply_biome_fixes(lm, late=True)), so nothing
    after them can change their tiles (e.g. Kanto's rock summits)."""
    by_biome = {}
    for k, v in lm.B.items():
        if v[3] == 'surface' and v[1] not in REPLACED:
            by_biome.setdefault(v[1], k)
    actual = lambda k: REPLACED.get(lm.B[k][1], lm.B[k][1]) if k in lm.B else None
    if not late:
        lm.fix_protect = {}   # tile -> biomes its fix allows there (smoothing may only choose among these)
        lm.fix_low = set()    # tiles whose fix may keep a HIGH_BIOMES biome below its band ('allow_low')
    coast = None
    small = fix_min_tiles(lm)
    for m, xoff in lm.regions:
        for region, label, shape, to, opt in BIOME_FIXES:
            if region != m['name'] or bool(opt.get('late')) != late or lm.tpu < opt.get('min_tpu', 0):
                continue
            if opt.get('coast_within') and coast is None:
                coast = water_distance(lm)
            area = 0   # land tiles inside the shape and level band (whatever their biome)
            targets = [to] if isinstance(to, str) else [v for v in to.values() if v]
            for t in targets:
                assert t in by_biome, f'BIOME_FIXES {label}: {t} is not in the atlas legend or is replaced by COBBLEVERSE'
            seed = lm.seed + sum(map(ord, label))
            changed = Counter()
            for r in range(lm.rows):
                for c in range(lm.cols):
                    k = lm.codes[r][c]
                    if k == '.' or k.startswith('t:') or lm.features[r][c] == 'T' or (k == '~' and not opt.get('beach')):
                        continue
                    lvl = int(lm.elev[r][c]) if lm.elev[r][c] != '.' else 0
                    if lvl < opt.get('min_level', 0) or lvl > opt.get('max_level', 9):
                        continue
                    if opt.get('coast_within') and coast[r][c] > opt['coast_within']:
                        continue
                    if opt.get('off_places') and (lm.features[r][c] in ('R', 'L', 'E', 'C', 'W') or any(
                            lm.features[a][b] == 'L' for a in range(max(0, r - 1), min(lm.rows, r + 2)) for b in range(max(0, c - 1), min(lm.cols, c + 2)))):
                        continue   # off routes, caves and landmarks (and a tile round each landmark's pad)
                    if not in_fix_area(lm, r, c, xoff, shape, seed):
                        continue
                    area += 1
                    old = actual(k) if k != '~' else 'beach'
                    new = to if isinstance(to, str) else to.get(old, to.get('*')) if old not in to or to[old] else None
                    if (isinstance(to, str) or old in to or '*' in to or new) and not late:
                        lm.fix_protect[(r, c)] = {to} if isinstance(to, str) else                             {v for v in to.values() if v} | {o for o, v in to.items() if v is None and o != '*'} | {new or old}
                        if opt.get('allow_low'):
                            lm.fix_low.add((r, c))
                    if not new or new == old:
                        continue
                    lm.codes[r][c] = by_biome[new]
                    changed[(old, new)] += 1
            n = sum(changed.values())
            lm.report['notes'].append(f"{m['name']}: biome fix '{label}': {n} tiles changed of {area} in its area (BIOME_FIXES"
                                      + (', late' if late else '') + ')' + (': ' + ', '.join(
                f"{o.split(':')[-1]} → {nw.split(':')[-1]} {cnt}" for (o, nw), cnt in changed.most_common()) if n else '') + '.')
            if area < small and not opt.get('small'):
                lm.report['warnings'].append(f"{m['name']}: biome fix '{label}' covers only {area} land tiles (under {small}, "
                                             f"a speck at this scale): enlarge its shape or mark it 'small' (G1).")
            lm.report.setdefault('biome_fixes', []).append((m['name'], label, dict(changed)))
    if not late:
        add_wetland_pools(lm)

# Biome smoothing (docs/biome-smoothing.md): large, simple biome areas instead of the atlas's tile mosaic. Runs after
# BIOME_FIXES and never changes a tile a fix decided, towns, landmarks, caves, volcanoes, water or coast (those still vote,
# so a protected place can absorb fragments around it, e.g. the Great Marsh grows into one swamp).
#   1. elevation bands: lowland woods and grass at levels 6-7 become highland, at 8-9 rock (snow among snowy neighbours);
#   2. near-duplicates consolidate: inside each connected area of one biome group (forests, conifers, grassland,
#      highland, rock, snow…) the dominant biome takes over, unless another member forms its own area of 'keep_area' tiles;
#   3. majority (mode) filter over 7x7 then 5x5 windows: borders become broad curves; a tile only takes a biome its
#      elevation allows (no swamp on peaks, no rock in valleys);
#   4. patches under 'min_patch' tiles (8x8) merge into the neighbour they share most border with; then a 3x3 pass
#      removes one-tile slivers and the merge repeats;
#   5. a continuous transition band only where biomes truly clash (snow against desert or jungle: cold shrubland;
#      marsh against snowy peaks: taiga).
# Only the regions listed are smoothed (a trial on Sinnoh first).
SMOOTHING = {
    'regions': ['Kanto', 'Johto', 'Hoenn', 'Sinnoh', 'Unova'],
    'min_patch': 64,
    'keep_area': 64,
    'tiny': 16,   # a biome with fewer tiles than this in the whole region is a deliberate speck: kept, not grown to 8x8
    # places checked right in docs/biome-audit.md (no BIOME_FIXES entry): their tiles may only change within their own
    # biome group (Eterna Forest may become one forest, but not plains). (region, label, shape) as in BIOME_FIXES.
    'protect': [
        ('Sinnoh', 'Eterna Forest', ('ellipse', 2.2, 5.27, 0.5, 0.42)),
        ('Sinnoh', 'Floaroma meadows', ('ellipse', 1.85, 6.04, 0.3, 0.25)),
        ('Sinnoh', 'Lake Verity woods', ('ellipse', 0.8, 8.74, 0.25, 0.22)),
        ('Sinnoh', 'Lake Valor shore', ('ellipse', 7.1, 7.67, 0.3, 0.28)),
        ('Sinnoh', 'Iron Island', ('ellipse', 1.17, 4.1, 0.2, 0.2)),
        ('Sinnoh', 'Route 212 north woods', ('poly', [(4.6, 6.95), (5.25, 6.95), (5.3, 7.5), (4.55, 7.5)])),
        ('Hoenn', 'Route 119 rainforest', ('poly', [(5.35, 2.3), (5.95, 2.3), (5.95, 3.45), (5.35, 3.45)])),
        ('Hoenn', 'Fortree and Route 120', ('poly', [(4.15, 1.45), (5.3, 1.45), (5.3, 2.6), (4.15, 2.6)])),
        ('Hoenn', 'Lavaridge', ('ellipse', 2.65, 2.46, 0.25, 0.22)),
        ('Hoenn', 'Route 114', ('poly', [(0.3, 1.3), (1.55, 1.3), (1.55, 2.05), (2.2, 2.1), (2.2, 3.1), (0.3, 3.1)])),
        ('Hoenn', 'Sootopolis crater', ('ellipse', 7.98, 4.11, 0.4, 0.35)),
        ('Kanto', 'Mt. Moon', ('ellipse', 2.75, 1.47, 0.35, 0.3)),
        ('Kanto', 'Cinnabar', ('ellipse', 1.39, 6.48, 0.3, 0.3)),
        ('Johto', 'Ilex Forest', ('ellipse', 3.3, 6.16, 0.35, 0.35)),
        ('Johto', 'National Park', ('ellipse', 3.3, 3.36, 0.3, 0.3)),
        ('Johto', 'Mahogany', ('ellipse', 5.3, 2.13, 0.25, 0.25)),
        ('Johto', 'Ecruteak cherry', ('ellipse', 3.93, 2.13, 0.3, 0.3)),
        ('Unova', 'Pinwheel Forest', ('ellipse', 8.34, 7.38, 0.4, 0.35)),
        ('Unova', 'Twist Mountain', ('ellipse', 3.09, 3.27, 0.35, 0.3)),
        ('Unova', 'Dragonspiral grounds', ('ellipse', 2.84, 1.79, 0.3, 0.3)),
        ('Unova', 'Village Bridge', ('ellipse', 6.9, 2.56, 0.3, 0.25)),
        ('Unova', 'White Forest', ('ellipse', 8.08, 5.42, 0.35, 0.3)),
        ('Unova', 'Giant Chasm', ('ellipse', 8.94, 2.14, 0.35, 0.3)),
    ],
    'mode_passes': [3, 3, 2, 2],   # window radius per pass (3 = 7x7, 2 = 5x5)
    'upland': {   # levels 6-7
        'minecraft:forest': 'terralith:forested_highlands', 'minecraft:birch_forest': 'terralith:forested_highlands',
        'minecraft:old_growth_birch_forest': 'terralith:forested_highlands', 'minecraft:dark_forest': 'terralith:forested_highlands',
        'minecraft:flower_forest': 'terralith:forested_highlands', 'minecraft:plains': 'terralith:alpine_highlands',
        'minecraft:meadow': 'terralith:alpine_highlands', 'terralith:valley_clearing': 'terralith:alpine_highlands',
        'terralith:steppe': 'terralith:alpine_highlands', 'minecraft:sunflower_plains': 'terralith:alpine_highlands',
        'minecraft:swamp': 'terralith:alpine_highlands', 'minecraft:sparse_jungle': 'terralith:forested_highlands',
        'minecraft:jungle': 'terralith:forested_highlands', 'terralith:shrubland': 'terralith:alpine_highlands',
        'terralith:lush_valley': 'terralith:alpine_highlands', 'terralith:blooming_valley': 'terralith:alpine_highlands'},
    'alpine': {'warm': 'terralith:rocky_mountains', 'cold': 'minecraft:snowy_slopes'},   # levels 8-9
}
# Biome groups: near-duplicates that consolidate, and what elevation levels each group may spread to.
_SMOOTH_GROUPS = {
    'broadleaf': ({'minecraft:forest', 'minecraft:birch_forest', 'minecraft:old_growth_birch_forest', 'minecraft:dark_forest',
                   'minecraft:flower_forest', 'minecraft:dappled_forest', 'minecraft:windswept_forest'}, 0, 5),
    'conifer': ({'minecraft:taiga', 'minecraft:old_growth_spruce_taiga', 'minecraft:old_growth_pine_taiga', 'terralith:birch_taiga'}, 0, 7),
    'grass': ({'minecraft:plains', 'minecraft:meadow', 'minecraft:sunflower_plains', 'terralith:valley_clearing', 'terralith:steppe',
               'terralith:shrubland', 'terralith:brushland', 'terralith:lush_valley', 'terralith:blooming_valley', 'terralith:hot_shrubland',
               'terralith:yosemite_lowlands', 'minecraft:savanna'}, 0, 5),
    'highland': ({'terralith:forested_highlands', 'terralith:temperate_highlands', 'terralith:alpine_highlands', 'terralith:cold_shrubland',
                  'terralith:alpine_grove'}, 3, 8),
    'rock': ({'terralith:rocky_mountains', 'minecraft:stony_peaks', 'minecraft:windswept_gravelly_hills', 'terralith:shield',
              'minecraft:windswept_hills', 'terralith:yosemite_cliffs'}, 5, 9),
    'snow_low': ({'minecraft:snowy_plains', 'terralith:wintry_lowlands', 'terralith:snowy_shield', 'terralith:ice_marsh'}, 0, 7),
    'snow_forest': ({'minecraft:snowy_taiga', 'terralith:wintry_forest', 'terralith:siberian_taiga', 'terralith:siberian_grove',
                     'terralith:snowy_cherry_grove', 'minecraft:grove'}, 0, 8),
    'snow_peak': ({'minecraft:snowy_slopes', 'minecraft:frozen_peaks', 'minecraft:jagged_peaks', 'terralith:glacial_chasm',
                   'minecraft:ice_spikes', 'terralith:snowy_badlands'}, 5, 9),
    'wet': ({'minecraft:swamp', 'terralith:orchid_swamp'}, 0, 4),
    'jungle': ({'minecraft:jungle', 'minecraft:sparse_jungle', 'minecraft:bamboo_jungle', 'terralith:rocky_jungle', 'terralith:cloud_forest',
                'terralith:amethyst_rainforest'}, 0, 6),
    'hot': ({'minecraft:desert', 'terralith:desert_canyon', 'terralith:desert_oasis', 'terralith:lush_desert', 'terralith:ancient_sands',
             'terralith:sandstone_valley', 'terralith:arid_highlands', 'minecraft:badlands', 'minecraft:wooded_badlands',
             'minecraft:eroded_badlands', 'terralith:red_oasis', 'terralith:bryce_canyon', 'terralith:white_cliffs'}, 0, 7),
}
_GROUP_OF = {b: g for g, (ids, _, _) in _SMOOTH_GROUPS.items() for b in ids}
_COLD_GROUPS = {'snow_low', 'snow_forest', 'snow_peak'}
# When consolidating, these win if they hold at least a quarter of the area: the plain, game-like member of the group
# (rainforest is 'jungle', mountains bare rock) over its showier variants.
_GROUP_PREFER = {'jungle': 'minecraft:jungle', 'rock': 'terralith:rocky_mountains'}

def biome_patches(lm, codes=None):
    """4-connected patches of one biome code on land (coast, water and towns excluded): list of tile lists."""
    codes = codes or lm.codes
    R, C = len(codes), len(codes[0])
    seen, out = set(), []
    for r in range(R):
        for c in range(C):
            k = codes[r][c]
            if (r, c) in seen or k in ('.', '~') or k.startswith('t:'):
                continue
            grp, st = [], [(r, c)]
            seen.add((r, c))
            while st:
                t = st.pop()
                grp.append(t)
                for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    u = (t[0] + dr, t[1] + dc)
                    if 0 <= u[0] < R and 0 <= u[1] < C and u not in seen and codes[u[0]][u[1]] == k:
                        seen.add(u)
                        st.append(u)
            out.append(grp)
    return out

def patch_stats(lm, codes=None, small=64):
    sizes = sorted(len(g) for g in biome_patches(lm, codes))
    return {'patches': len(sizes), 'median': statistics.median(sizes) if sizes else 0, 'largest': sizes[-1] if sizes else 0,
            'under_min': sum(1 for s in sizes if s < small), 'tiles_in_small': sum(s for s in sizes if s < small)}

def smooth_biomes(lm):
    """SMOOTHING on a built landmass (after BIOME_FIXES)."""
    names = {m['name'] for m, _ in lm.regions}
    if not names & set(SMOOTHING['regions']):
        return
    by_biome = {}
    for k, v in lm.B.items():
        if v[3] == 'surface' and v[1] not in REPLACED:
            by_biome.setdefault(v[1], k)
    bid = lambda k: REPLACED.get(lm.B[k][1], lm.B[k][1]) if k in lm.B else None
    group = lambda k: _GROUP_OF.get(bid(k), bid(k))
    R, C = lm.rows, lm.cols
    inside = lambda r, c: 0 <= r < R and 0 <= c < C
    N8 = [(dr, dc) for dr in (-1, 0, 1) for dc in (-1, 0, 1) if dr or dc]
    lvl = [[int(e) if e != '.' else 0 for e in row] for row in lm.elev]
    sa = lm.S ** 2   # patch areas (tiles) scale with the wilderness; windows and spacings with its length
    MINP, KEEPA, TINY = (max(9, int(round(SMOOTHING[k] * sa))) for k in ('min_patch', 'keep_area', 'tiny'))
    TINY = max(3, int(round(SMOOTHING['tiny'] * lm.S)))   # a speck is a speck at any scale: shrink it with the length, not the area
    PASSES = [max(1, int(round(rad * lm.S))) for rad in SMOOTHING['mode_passes']]
    fix_ok = getattr(lm, 'fix_protect', {})   # fixed tiles may only change among the biomes their fix allows
    locked = {t for t, ok in fix_ok.items() if len(ok) < 2}
    locked |= {(r, c) for r in range(R) for c in range(C) if lm.features[r][c] == 'T'}
    locked |= {(r, c) for r in range(R) for c in range(C) if lm.codes[r][c] in lm.B and lm.B[lm.codes[r][c]][4] == 'volcanic'}
    land = lambda r, c: inside(r, c) and lm.codes[r][c] in lm.B
    free = lambda r, c: land(r, c) and (r, c) not in locked
    # a fix that maps several biomes (e.g. the snowfield) allows its whole groups there (any snow biome in the snowfield)
    fix_ok = {t: ok | {b for o in ok for b in _SMOOTH_GROUPS.get(_GROUP_OF.get(o), (set(),))[0]} if len(ok) > 1 else ok
              for t, ok in fix_ok.items()}
    places = []   # audited places that were already right: (label, tiles)
    for m, xoff in lm.regions:
        for region, label, shape in SMOOTHING.get('protect', []):
            if region != m['name']:
                continue
            seed = lm.seed + sum(map(ord, label))
            places.append((label, [(r, c) for r in range(R) for c in range(C) if land(r, c) and (r, c) not in fix_ok
                                   and in_fix_area(lm, r, c, xoff, shape, seed)]))
            for r in range(R):
                for c in range(C):
                    if land(r, c) and (r, c) not in fix_ok and in_fix_area(lm, r, c, xoff, shape, seed):
                        b = bid(lm.codes[r][c])
                        fix_ok[(r, c)] = _SMOOTH_GROUPS[_GROUP_OF[b]][0] if b in _GROUP_OF else {b}
                        if len(fix_ok[(r, c)]) < 2:
                            locked.add((r, c))
    for r in range(R):   # landmark and cave tiles may only change within their biome's group (swamp spot in a marsh…)
        for c in range(C):
            if lm.features[r][c] in ('L', 'E', 'C') and (r, c) not in fix_ok and lm.codes[r][c] in lm.B:
                b = bid(lm.codes[r][c])
                fix_ok[(r, c)] = _SMOOTH_GROUPS[_GROUP_OF[b]][0] if b in _GROUP_OF else {b}
                if len(fix_ok[(r, c)]) < 2:
                    locked.add((r, c))
    def allowed(k, r, c, strict=True):
        g = _SMOOTH_GROUPS.get(group(k))
        return lm.B[k][4] != 'volcanic' and (not strict or g is None or g[1] <= lvl[r][c] <= g[2])             and ((r, c) not in fix_ok or bid(k) in fix_ok[(r, c)])
    before = patch_stats(lm, small=MINP)
    stats = Counter()
    def census():
        tiles, patches = Counter(), Counter()
        for p in biome_patches(lm):
            b = bid(lm.codes[p[0][0]][p[0][1]])
            tiles[b] += len(p)
            patches[b] += 1
        return tiles, patches
    orig_codes = [row[:] for row in lm.codes]
    census_before = census()

    elevation_bands(C, N8, R, allowed, bid, by_biome, fix_ok, free, group, land, lm, lvl, stats)

    place_tiles = consolidate_biomes(C, KEEPA, N8, R, allowed, bid, by_biome, free, group, land, lm, places, stats)

    majority_filter(C, PASSES, R, allowed, free, inside, lm, place_tiles, stats)

    merge_small_patches(C, MINP, N8, R, allowed, free, land, lm, place_tiles, stats)

    transition_bands(C, N8, R, allowed, by_biome, free, group, land, lm, stats)
    targets = regrow_lost_biomes(C, MINP, R, TINY, allowed, bid, by_biome, census_before, free, group, land, lm, orig_codes, place_tiles, stats)
    tidy_regrown(MINP, N8, allowed, before, bid, census, census_before, land, lm, locked, place_tiles, stats, targets)

def consolidate_biomes(C, KEEPA, N8, R, allowed, bid, by_biome, free, group, land, lm, places, stats):
    """Step 2: consolidate near-duplicate biomes."""
    # 2. consolidate near-duplicates. An audited place does it on its own, by its own dominant biome (Ilex Forest stays
    #    dark forest, Mt. Moon rocky mountain, Fortree jungle) and is then left out of the regional steps 2-3.
    place_tiles = {t for _, ts in places for t in ts}
    def prefer(g, members):   # members: Counter of codes (two codes can be one biome, e.g. tropical jungle → jungle)
        by_id = Counter()
        for k, n in members.items():
            by_id[bid(k)] += n
        want = _GROUP_PREFER.get(g)
        if want in by_id and by_id[want] * 4 >= sum(by_id.values()):
            return by_biome[want]
        return by_biome.get(by_id.most_common(1)[0][0], members.most_common(1)[0][0])
    for label, ts in places:
        for g in {group(lm.codes[r][c]) for r, c in ts} & set(_SMOOTH_GROUPS):
            mine = [t for t in ts if group(lm.codes[t[0]][t[1]]) == g]
            dom = prefer(g, Counter(lm.codes[r][c] for r, c in mine))
            for r, c in mine:
                if lm.codes[r][c] != dom and free(r, c) and allowed(dom, r, c):
                    lm.codes[r][c] = dom
                    stats['near-duplicates consolidated'] += 1
    seen = set(place_tiles)
    for r0 in range(R):
        for c0 in range(C):
            if (r0, c0) in seen or not land(r0, c0) or group(lm.codes[r0][c0]) not in _SMOOTH_GROUPS:
                continue
            g = group(lm.codes[r0][c0])
            area, st = [], [(r0, c0)]
            seen.add((r0, c0))
            while st:
                t = st.pop()
                area.append(t)
                for dr, dc in N8:
                    u = (t[0] + dr, t[1] + dc)
                    if u not in seen and land(*u) and group(lm.codes[u[0]][u[1]]) == g:
                        seen.add(u)
                        st.append(u)
            members = Counter(lm.codes[r][c] for r, c in area)
            if len(members) < 2:
                continue
            dom = prefer(g, members)
            area_set = set(area)
            masked = [[lm.codes[r][c] if (r, c) in area_set else '.' for c in range(C)] for r in range(R)]
            for p in biome_patches(lm, masked):
                k = lm.codes[p[0][0]][p[0][1]]
                if k == dom or len(p) >= KEEPA:
                    continue
                for r, c in p:
                    if free(r, c) and allowed(dom, r, c) and (r, c) not in place_tiles:
                        lm.codes[r][c] = dom
                        stats['near-duplicates consolidated'] += 1
    return place_tiles

def elevation_bands(C, N8, R, allowed, bid, by_biome, fix_ok, free, group, land, lm, lvl, stats):
    """Step 1: elevation bands."""
    # 1. elevation bands
    for r in range(R):
        for c in range(C):
            if not free(r, c):
                continue
            b, l = bid(lm.codes[r][c]), lvl[r][c]
            if b not in SMOOTHING['upland'] or l < 6:
                continue
            if l >= 8:
                cold = sum(1 for dr, dc in N8 if land(r + dr, c + dc) and group(lm.codes[r + dr][c + dc]) in _COLD_GROUPS)
                new = SMOOTHING['alpine']['cold' if cold >= 3 else 'warm']
            else:
                new = SMOOTHING['upland'][b]
            if not allowed(by_biome[new], r, c) and (r, c) in fix_ok:
                continue
            lm.codes[r][c] = by_biome[new]
            stats['elevation band'] += 1

def majority_filter(C, PASSES, R, allowed, free, inside, lm, place_tiles, stats):
    """Step 3: majority filter."""
    # 3. majority filter
    for rad in PASSES:
        snap = [row[:] for row in lm.codes]
        for r in range(R):
            for c in range(C):
                if not free(r, c) or (r, c) in place_tiles:
                    continue
                votes = Counter(snap[rr][cc] for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1)
                                if inside(rr, cc) and snap[rr][cc] in lm.B)
                cur = snap[r][c]
                best = next((k for k, n in votes.most_common() if allowed(k, r, c)), cur)
                if best != cur and votes[best] > votes[cur]:
                    lm.codes[r][c] = best
                    stats['majority filter'] += 1

def merge_small_patches(C, MINP, N8, R, allowed, free, land, lm, place_tiles, stats):
    """Step 4: merge small patches, remove slivers, merge again."""
    # 4. merge small patches, remove slivers, merge again
    def merge_small():
        for _ in range(10):
            merged = 0
            for p in sorted(biome_patches(lm), key=len):
                if len(p) >= MINP or any(not free(*t) for t in p) or (len(p) >= 9 and any(t in place_tiles for t in p)):
                    continue
                k = lm.codes[p[0][0]][p[0][1]]
                border = Counter()
                for r, c in p:
                    for dr, dc in N8:
                        u = (r + dr, c + dc)
                        if land(*u) and lm.codes[u[0]][u[1]] != k:
                            border[lm.codes[u[0]][u[1]]] += 1
                # a neighbour the elevation suits; failing that any neighbour (a lone tile is worse than a near miss)
                for into, _n in border.most_common() + [(k2, 0) for k2, _ in border.most_common()]:
                    if all(allowed(into, r, c, strict=_n > 0) for r, c in p):
                        for r, c in p:
                            lm.codes[r][c] = into
                        merged += len(p)
                        break
            stats['small patches merged'] += merged
            if not merged:
                break
    merge_small()
    snap = [row[:] for row in lm.codes]
    for r in range(R):
        for c in range(C):
            if not free(r, c):
                continue
            votes = Counter(snap[r + dr][c + dc] for dr, dc in N8 if land(r + dr, c + dc))
            if votes[snap[r][c]] <= 2:
                best = next((k for k, n in votes.most_common() if allowed(k, r, c)), None)
                if best and best != snap[r][c]:
                    lm.codes[r][c] = best
                    stats['slivers'] += 1
    merge_small()

def transition_bands(C, N8, R, allowed, by_biome, free, group, land, lm, stats):
    """Step 5: continuous transition bands only where biomes clash."""
    # 5. continuous transition bands only where biomes clash
    snap = [row[:] for row in lm.codes]
    for r in range(R):
        for c in range(C):
            if not free(r, c):
                continue
            g = group(snap[r][c])
            ng = {group(snap[r + dr][c + dc]) for dr, dc in N8 if land(r + dr, c + dc)}
            new = None
            if g in ('hot', 'jungle') and ng & _COLD_GROUPS:
                new = 'terralith:cold_shrubland'
            elif g == 'wet' and 'snow_peak' in ng:
                new = 'minecraft:taiga'
            if new and allowed(by_biome[new], r, c):
                lm.codes[r][c] = by_biome[new]
                stats['clash band'] += 1

def regrow_lost_biomes(C, MINP, R, TINY, allowed, bid, by_biome, census_before, free, group, land, lm, orig_codes, place_tiles, stats):
    """Step 6: keep every biome; regrow one that vanished or shrank (see the comment inside)."""
    # 6. keep every biome: one that vanished, shrank by more than half or lost its last 8x8 area is regrown as one
    #    coherent area at its densest original spot (where the atlas put most of it), taking free tiles nearest first
    #    (same group before others), never tiles of an area already regrown
    # Every biome's share: half its original tiles (at least one minimum patch); specks keep their size. Regrowth never
    # takes a tile from a biome that would drop below its own share, so rare biomes grow out of the big ones' surplus.
    targets = {b: (n0 if n0 < TINY else max(MINP, n0 // 2 + 1)) for b, n0 in census_before[0].items()}
    cur = Counter(bid(lm.codes[r][c]) for r in range(R) for c in range(C) if land(r, c))
    regrown = set()
    for b, n0 in sorted(census_before[0].items(), key=lambda t: t[1]):   # rarest first
        k = by_biome.get(b)
        if not k:
            continue
        target = targets[b]
        now = [p for p in biome_patches(lm) if bid(lm.codes[p[0][0]][p[0][1]]) == b]
        if sum(map(len, now)) >= target and max(map(len, now), default=0) >= min(target, MINP):
            continue
        orig = [(r, c) for r in range(R) for c in range(C) if orig_codes[r][c] in lm.B and bid(orig_codes[r][c]) == b]
        cands = [t for t in orig if free(*t) and t not in regrown and allowed(k, *t)]
        oset = set(orig)
        have = {t for p in now for t in p}
        g = group(k)
        density = lambda t: sum(1 for dr in range(-4, 5) for dc in range(-4, 5) if (t[0] + dr, t[1] + dc) in oset)
        seeds = []
        for t in sorted((t for t in cands if free(*t) and t not in regrown and t not in place_tiles), key=density, reverse=True):
            if all(max(abs(t[0] - s0[0]), abs(t[1] - s0[1])) >= max(3, 6 * lm.S) for s0 in seeds):
                seeds.append(t)
            if len(seeds) >= 4:
                break
        # no room left where the atlas had it: the nearest free spots that suit it (elevation, fixes) instead
        home = max(orig, key=density)
        W = int(round(24 * lm.S))
        near = sorted((t for t in ((r, c) for r in range(max(0, home[0] - W), min(R, home[0] + W + 1))
                                   for c in range(max(0, home[1] - W), min(C, home[1] + W + 1)))
                       if free(*t) and t not in regrown and t not in place_tiles and allowed(k, *t)),
                      key=lambda t: (t[0] - home[0]) ** 2 + (t[1] - home[1]) ** 2)
        for t in near:
            if len(seeds) >= 16:
                break
            if all(max(abs(t[0] - s0[0]), abs(t[1] - s0[1])) >= max(3, 5 * lm.S) for s0 in seeds):
                seeds.append(t)
        # densest original spot first; more spots (each a coherent area) until the biome has its share again
        taken, fallback = set(), set()
        for seed in seeds:
            if seed in taken:
                continue
            base = len(have | taken)
            heap, seen_t, area, added, lost = [(0.0, seed)], {seed}, set(), 0, Counter()
            while heap and base + added < target and len(area) < target:
                _, t = heapq.heappop(heap)
                x = bid(lm.codes[t[0]][t[1]])
                if x != b and cur[x] - lost[x] - 1 < targets.get(x, 0):
                    continue   # that biome can't spare the tile
                area.add(t)
                if x != b:
                    lost[x] += 1
                added += t not in have and t not in taken
                for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):   # edge-connected, so the area is one patch
                    u = (t[0] + dr, t[1] + dc)
                    if u in seen_t or not free(*u) or u in regrown or u in taken or u in place_tiles or not allowed(k, *u):
                        continue
                    seen_t.add(u)
                    d = math.hypot(u[0] - seed[0], u[1] - seed[1])
                    wob = 0.45 + 1.1 * value_noise(u[0] / 4.0, u[1] / 4.0, lm.seed + 41 + len(regrown) % 97)   # lobed, not round
                    heapq.heappush(heap, (d * wob + (0 if group(lm.codes[u[0]][u[1]]) == g else 2.5), u))
            if len(area) >= min(target, MINP) or (taken and len(area) >= TINY):
                taken |= area
            elif len(area) > len(fallback):
                fallback = area
            if taken and len(have | taken) >= target:
                break
        best = taken or fallback
        for r, c in best:
            if lm.codes[r][c] != k:
                cur[bid(lm.codes[r][c])] -= 1
                cur[b] += 1
                lm.codes[r][c] = k
                stats['regrown to keep every biome'] += 1
        regrown |= best | have
    return targets

def tidy_regrown(MINP, N8, allowed, before, bid, census, census_before, land, lm, locked, place_tiles, stats, targets):
    """Tidy the fragments regrowing cut off (step 6, second half)."""
    # tidy the fragments regrowing cut off: a small patch merges away only if its biome keeps its share and its largest area
    for _ in range(6):
        merged = 0
        groups_now = biome_patches(lm)
        total, largest = Counter(), {}
        for p in groups_now:
            b = bid(lm.codes[p[0][0]][p[0][1]])
            total[b] += len(p)
            largest[b] = max(largest.get(b, 0), len(p))
        for p in sorted(groups_now, key=len):
            k = lm.codes[p[0][0]][p[0][1]]
            b = bid(k)
            if len(p) >= MINP or any(t in locked or not land(*t) for t in p) or (len(p) >= 9 and any(t in place_tiles for t in p)):
                continue
            if len(p) == largest.get(b) or total[b] - len(p) < targets.get(b, 0):
                continue
            border = Counter(lm.codes[r + dr][c + dc] for r, c in p for dr, dc in N8
                             if land(r + dr, c + dc) and lm.codes[r + dr][c + dc] != k)
            for into, _n in border.most_common() + [(k2, 0) for k2, _ in border.most_common()]:
                if all(allowed(into, r, c, strict=_n > 0) for r, c in p):
                    for r, c in p:
                        lm.codes[r][c] = into
                    total[b] -= len(p)
                    merged += len(p)
                    break
        stats['small patches merged'] += merged
        if not merged:
            break
    census_after = census()
    lm.smoothing_table = (census_before, census_after)
    after = patch_stats(lm, small=MINP)
    lm.smoothing_stats = (before, after)
    fmt = lambda s: f"{s['patches']} patches, median {s['median']} tiles, largest {s['largest']}, {s['under_min']} under the {MINP}-tile minimum patch"
    lm.report['notes'].append(f'{lm.name}: biome smoothing (SMOOTHING): ' + ', '.join(f'{k} {v} tiles' for k, v in stats.items())
                              + f'. Before: {fmt(before)}; after: {fmt(after)}.')

# Cold and high-mountain biomes belong high up: below their elevation band (the lowered ground counts) they take the
# lowland biome of their neighbours. Where the games are snowy down low (BIOME_FIXES snow areas: Snowpoint, Routes
# 216-217, Ice Path, Icirrus, Seafoam) they become lowland snow instead (snowy taiga for groves, snowy plains otherwise).
HIGH_BIOMES = {   # biome -> lowest elevation level it may sit at
    'minecraft:jagged_peaks': 7, 'minecraft:frozen_peaks': 7, 'minecraft:stony_peaks': 6, 'minecraft:snowy_slopes': 6,
    'terralith:glacial_chasm': 6, 'terralith:frozen_cliffs': 6, 'minecraft:grove': 5, 'terralith:alpine_grove': 5,
    'terralith:alpine_highlands': 4, 'terralith:rocky_mountains': 5,
}
_LOW_SNOW = {'minecraft:grove': 'minecraft:snowy_taiga', 'terralith:alpine_grove': 'minecraft:snowy_taiga'}

def apply_altitude_rule(lm):
    by_biome = {}
    for k, v in lm.B.items():
        if v[3] == 'surface' and v[1] not in REPLACED:
            by_biome.setdefault(v[1], k)
    bid = lambda k: REPLACED.get(lm.B[k][1], lm.B[k][1]) if k in lm.B else None
    fixed = getattr(lm, 'fix_protect', {})
    low_ok = getattr(lm, 'fix_low', set())   # BIOME_FIXES 'allow_low': named low spots keep their rock or ice (G2)
    cold_ids = {'minecraft:snowy_plains', 'minecraft:snowy_taiga', 'terralith:wintry_forest', 'terralith:wintry_lowlands',
                'terralith:snowy_shield', 'terralith:siberian_taiga', 'terralith:siberian_grove', 'terralith:ice_marsh', 'minecraft:ice_spikes',
                'terralith:snowy_cherry_grove'}
    snap = [row[:] for row in lm.codes]
    changed = Counter()
    for r in range(lm.rows):
        for c in range(lm.cols):
            k = snap[r][c]
            b = bid(k)
            if b not in HIGH_BIOMES or lm.elev[r][c] == '.' or int(lm.elev[r][c]) >= HIGH_BIOMES[b] or (r, c) in low_ok:
                continue
            ok = fixed.get((r, c))
            snowy_place = ok and any(x in cold_ids or x in HIGH_BIOMES and 'snow' in x or 'frozen' in str(x) for x in ok)
            if snowy_place:
                new = _LOW_SNOW.get(b, 'minecraft:snowy_plains')
            else:
                near = Counter(snap[a][d] for a in range(r - 2, r + 3) for d in range(c - 2, c + 3)
                               if 0 <= a < lm.rows and 0 <= d < lm.cols and snap[a][d] in lm.B and bid(snap[a][d]) not in HIGH_BIOMES)
                cold = sum(n for kk, n in near.items() if bid(kk) in cold_ids)
                if near:
                    new = bid(near.most_common(1)[0][0])
                else:
                    new = 'minecraft:snowy_taiga' if b in ('minecraft:grove', 'terralith:alpine_grove') or cold else 'minecraft:plains'
            if new not in by_biome:
                continue
            lm.codes[r][c] = by_biome[new]
            changed[(b, new)] += 1
            lm.altitude_changes = getattr(lm, 'altitude_changes', []) + [(r, c, b, new)]
    n = sum(changed.values())
    lm.report['notes'].append(f'{lm.name}: altitude rule (HIGH_BIOMES): {n} tiles of cold/high-mountain biome below its band changed'
                              + (': ' + ', '.join(f"{o.split(':')[-1]} → {w.split(':')[-1]} {cnt}" for (o, w), cnt in changed.most_common()) if n else '') + '.')

def ensure_surf_water(lm):
    """Water routes (W tiles) must be water in the world. At small scales a Surf strait can shrink to a one-tile channel
    between high ground, which the terrain's smooth heights then fill in. Each W tile gets open water on its four sides
    (never over a town, road, landmark or cave tile) and the land along it slopes down: level 1 next to the water, 3 one
    tile further (only ever lowered), so the channel stays open."""
    R, C = lm.rows, lm.cols
    inside = lambda r, c: 0 <= r < R and 0 <= c < C
    surf = [(r, c) for r in range(R) for c in range(C) if lm.features[r][c] == 'W']
    widened = 0
    for r, c in surf:
        for a, b in ((r, c), (r + 1, c), (r - 1, c), (r, c + 1), (r, c - 1)):
            if inside(a, b) and lm.codes[a][b] != '.' and lm.features[a][b] == '.':
                lm.codes[a][b], lm.elev[a][b], lm.elevY[a][b] = '.', '.', None
                widened += 1
    water = {(r, c) for r, c in surf} | {(a, b) for r, c in surf for a, b in ((r + 1, c), (r - 1, c), (r, c + 1), (r, c - 1))
                                          if inside(a, b) and lm.codes[a][b] == '.'}
    lowered = 0
    for (r, c) in water:
        for a in range(r - 2, r + 3):
            for b in range(c - 2, c + 3):
                if not inside(a, b) or lm.elev[a][b] == '.' or lm.features[a][b] == 'T':
                    continue
                cap = 1 if max(abs(a - r), abs(b - c)) == 1 else 3
                if int(lm.elev[a][b]) > cap:
                    lm.elev[a][b] = str(cap)
                    lm.elevY[a][b] = level_mid_y(cap)
                    lowered += 1
    if widened or lowered:
        lm.report['notes'].append(f'{lm.name}: Surf routes kept open: {widened} tiles turned to water beside {len(surf)} W tiles, '
                                  f'{lowered} shore tiles lowered (ensure_surf_water).')

def fit_river_levels(lm):
    """A river's water never sits above the land it runs through: each point at most 1 block under the bottom of its
    tile's final elevation band (after lowering, wetlands, towns and ports), and never rising toward the mouth.
    (Cobble Regions fits the levels to the real ground again in game.)"""
    fixed = worst = trimmed = 0
    for rv in lm.rivers:
        pts = rv['points']   # source -> mouth; nothing beyond the first point out at sea
        for i, p in enumerate(pts):
            r, c = int(round(p[0])) - 1, int(round(p[1])) - 1
            if 0 <= r < lm.rows and 0 <= c < lm.cols and lm.codes[r][c] == '.' and i >= 1:
                trimmed += len(pts) - i - 1
                del pts[i + 1:]
                break
        prev = None
        for p in rv['points']:
            r, c = int(round(p[0])) - 1, int(round(p[1])) - 1
            if 0 <= r < lm.rows and 0 <= c < lm.cols and lm.elev[r][c] != '.':
                lvl = int(lm.elev[r][c])
                cap = max(SEA_Y - 1, (LEVEL_Y[lvl - 1] if lvl > 0 else SEA_Y) - 1)
                if p[2] > cap:
                    worst = max(worst, p[2] - cap)
                    p[2] = round(cap, 1)
                    fixed += 1
            if prev is not None and p[2] > prev:
                p[2] = prev
            prev = p[2]
    if fixed:
        lm.report['notes'].append(f'{lm.name}: {fixed} river points lowered to their ground (at most {worst:.0f} blocks).')
    if trimmed:
        lm.report['notes'].append(f'{lm.name}: {trimmed} river points out at sea past a mouth dropped.')

# Land the atlas frame cut off, added back on a landmass's grid (after build_grids, before the elevation fixes), e.g.
# where a lake sat right at the frame edge and became a bowl beside the ocean. Each: (region, label, shape in the
# region's atlas units (may reach past the frame), biome id, options). New tiles take the elevation level of the nearest
# original land, stepping down one level per tile toward the new coast so the shore has no cliff. 'level': instead rise
# to that level one level per tile from the coast ('step' levels per tile: 2-3 for a peak), and raise (never lower) the
# land already inside the shape to match. 'min_tpu': only at this many tiles per unit or more (6 = the normal scale): an
# islet that would crowd the small seas of the test scale (and push sea structures off their spots) is left out there.
# Extension tiles are their own place: island searches for other sites (small_island, near_town) never claim them.
LAND_EXTENSIONS = [
    # Lake of Rage (north of Mahogany via Route 43): in the games it sits inland, wooded hills round it. The atlas frame
    # ended just north of its shore; add ~200 blocks of forested land north of it before the coast.
    ('Johto', 'Lake of Rage north woods', ('poly', [(3.7, 0.35), (3.8, -0.2), (4.2, -0.62), (5.0, -0.68), (5.8, -0.62), (6.2, -0.2), (6.2, 0.35)]),
     'minecraft:forest', {'level': 5}),
    # Seafoam Islands: twin icy islets on Route 20 between Fuchsia and Cinnabar, over the Seafoam cavern (A1, C3).
    ('Kanto', 'Seafoam Islands west', ('ellipse', 2.4, 6.58, 0.38, 0.33), 'minecraft:ice_spikes', {'level': 4, 'step': 2}),
    ('Kanto', 'Seafoam Islands east', ('ellipse', 3.12, 6.64, 0.38, 0.33), 'minecraft:ice_spikes', {'level': 4, 'step': 2}),
    # The mushroom islet in Kanto's southern sea (B11), clear of Mt. Ember and Birth Island.
    ('Kanto', 'Mushroom isle', ('ellipse', 2.4, 7.95, 0.42, 0.37), 'minecraft:mushroom_fields', {'level': 2}),
    # Mt. Pyre: a tall misty mountain on its island (C2), peaking at about Y 180 within three tiles of the shore.
    # (Mt. Pyre and the Ever Grande cliffs are fitted to the islands of Hoenn's coast redraw, K-10 2026-12-06.)
    ('Hoenn', 'Mt. Pyre', ('ellipse', 4.67, 4.5, 0.6, 0.6), 'minecraft:forest', {'level': 7, 'step': 3}),
    # Ever Grande: the island's east half rises in cliffs (D7), away from the town and the League.
    ('Hoenn', 'Ever Grande cliffs', ('ellipse', 11.37, 5.52, 0.24, 0.2), 'terralith:lush_valley', {'level': 4, 'step': 2, 'min_tpu': 6}),
    # Mirage Island on Route 130, west of Pacifidlog: a low islet for the mirage isles biome.
    ('Hoenn', 'Mirage Island', ('ellipse', 5.7, 6.1, 0.45, 0.4), 'terralith:mirage_isles', {'level': 2, 'min_tpu': 6}),
    # Iron Island: a rocky mine island off Canalave (A5, C3).
    # (Iron Island and Fullmoon Island are sized to the islets of Sinnoh's coast redraw, K-10 2026-12-05; Iron Island keeps
    # two tiles more on its west side so the mine's entrance passage surfaces outside the cavern, where the boat lands.)
    ('Sinnoh', 'Iron Island', ('ellipse', 1.1, 4.26, 0.3, 0.16), 'minecraft:windswept_gravelly_hills', {'level': 4, 'step': 2, 'min_tpu': 6}),
    # Fullmoon Island off Canalave (Cresselia; B8), beside the pack's own fullmoon_island structure.
    ('Sinnoh', 'Fullmoon Island', ('ellipse', 1.1, 0.14, 0.34, 0.1), 'terralith:moonlight_grove', {'level': 3, 'min_tpu': 6}),
]
# Named lakes and per-lake options: (region, (x, y) atlas units near the lake centre, name, options). 'rimQuantile' sets
# which share of the ground round the shore the water sits under (default 0.2, the low ground): 0.5 raises a lake whose
# rim is low on one side only, so the high side doesn't become a steep bank.
LAKE_TWEAKS = [
    ('Johto', (4.8, 0.55), 'Lake of Rage', {'rimQuantile': 0.5}),
]

def apply_land_extensions(lm):
    for m, xoff in lm.regions:
        for region, label, shape, biome, opt in LAND_EXTENSIONS:
            if region != m['name'] or lm.tpu < opt.get('min_tpu', 0):   # 'min_tpu': only on grids this fine (crowded test seas)
                continue
            key = next((k for k, v in lm.B.items() if v[1] == biome), None)
            if key is None:
                lm.report['warnings'].append(f'{region}: land extension {label}: biome {biome} not in the atlas legend; skipped.')
                continue
            seed = lm.seed + sum(map(ord, label))
            inside = [(r, c) for r in range(1, lm.rows - 1) for c in range(1, lm.cols - 1) if in_fix_area(lm, r, c, xoff, shape, seed)]
            new = [t for t in inside if lm.codes[t[0]][t[1]] == '.']
            raise_to = opt.get('level')
            step = opt.get('step', 1)   # levels gained per tile from the coast: 2-3 make a peak (Mt. Pyre, Seafoam)
            if not new:
                continue
            newset = set(new)
            land = lambda r, c: lm.codes[r][c] not in ('.', None) and (r, c) not in newset
            def nearest_level(r, c):
                for rad in range(1, 20):
                    for rr in range(r - rad, r + rad + 1):
                        for cc in range(c - rad, c + rad + 1):
                            if max(abs(rr - r), abs(cc - c)) == rad and 0 <= rr < lm.rows and 0 <= cc < lm.cols and land(rr, cc) and lm.elev[rr][cc] != '.':
                                return int(lm.elev[rr][cc])
                return 2
            # distance (tiles) from the sea after adding the land
            dist = {}
            frontier = [t for t in new if any(lm.codes[t[0] + dr][t[1] + dc] == '.' and (t[0] + dr, t[1] + dc) not in newset
                                               for dr in (-1, 0, 1) for dc in (-1, 0, 1))]
            for t in frontier: dist[t] = 1
            d = 1
            while frontier:
                d += 1; nxt = []
                for r, c in frontier:
                    for dr in (-1, 0, 1):
                        for dc in (-1, 0, 1):
                            t = (r + dr, c + dc)
                            if t in newset and t not in dist:
                                dist[t] = d; nxt.append(t)
                frontier = nxt
            if raise_to:   # distance from the sea for the old land inside too (BFS over all land)
                frontier = [t for t in dist if dist[t] == 1]
                seen = dict(dist)
                d = 1
                while frontier:
                    d += 1; nxt = []
                    for r, c in frontier:
                        for dr in (-1, 0, 1):
                            for dc in (-1, 0, 1):
                                t = (r + dr, c + dc)
                                if t not in seen and 0 <= t[0] < lm.rows and 0 <= t[1] < lm.cols and lm.codes[t[0]][t[1]] not in ('.', None):
                                    seen[t] = d; nxt.append(t)
                    frontier = nxt
                raised = 0
                town_cells = {t for nm, plan in getattr(lm, 'town_plan', {}).items() for t in plan[3]}
                for r, c in inside:
                    if (r, c) in newset or lm.elev[r][c] == '.' or (r, c) not in seen or (r, c) in town_cells:
                        continue
                    want = min(raise_to, seen[(r, c)] * step)
                    if want > int(lm.elev[r][c]):
                        lm.elev[r][c] = str(want); lm.elevY[r][c] = max(lm.elevY[r][c] or 0, level_mid_y(want)); raised += 1
                lm.report['notes'].append(f'{region}: land extension {label}: {raised} tiles raised to meet it.')
            lm.ext_tiles = getattr(lm, 'ext_tiles', set()) | newset   # purpose-built land: no other site claims it
            for r, c in new:
                lv = max(1, min(raise_to, dist.get((r, c), 9) * step)) if raise_to else max(1, min(nearest_level(r, c), dist.get((r, c), 9)))
                lm.codes[r][c] = key
                lm.elev[r][c] = str(lv)
                lm.elevY[r][c] = level_mid_y(lv)
            lm.report['notes'].append(f'{region}: land extension {label}: {len(new)} tiles of {biome} added (LAND_EXTENSIONS).')

# Cave biomes under game caves (D11): (region, label, at, biome, options). at: ('cavern', name prefix) covers that
# cavern's cells plus 'ring' tiles (default 1); ('point', x, y, radius) in the region's atlas units. Cobble Regions uses the
# biome only deep underground (12+ blocks under the shaped ground, CobbleRegionsState.deepUnderground) and between 'minY' and
# 'maxY' (default -64 / 30; the deep dark stays below Y 0, so no sculk reaches a valley floor or cave mouth), so
# the surface keeps its own biome; ids missing from the world are skipped with a log line. Ice caves have no biome in
# the pack (Terralith's frostfire caves are replaced), so the Ice Path and Seafoam keep their natural caves.
CAVE_BIOMES = [
    # Turnback Cave, the gate to the Distortion World under Mt. Coronet: the deep dark (sculk, the warden's home).
    ('Sinnoh', 'Turnback Cave', ('cavern', 'Turnback Cave'), 'minecraft:deep_dark', {'ring': 2, 'maxY': 0}),
    # Fiery Path / Mt. Chimney's depths: hot sulfur caves (VanillaBackport).
    ('Hoenn', 'Fiery Path', ('cavern', 'Fiery Path'), 'minecraft:sulfur_caves', {'ring': 1}),
    # Under Route 119's rainforest: lush caves.
    ('Hoenn', 'Route 119 lush caves', ('point', 5.65, 2.85, 0.45), 'minecraft:lush_caves', {}),
    # Mt. Moon and Mt. Mortar: dripstone caves.
    ('Kanto', 'Mt. Moon dripstone', ('point', 2.75, 1.45, 0.4), 'minecraft:dripstone_caves', {}),
    ('Johto', 'Mt. Mortar dripstone', ('cavern', 'Mt. Mortar'), 'minecraft:dripstone_caves', {'ring': 1}),
    # Chargestone Cave (Route 6): a crystal cave; dripstone stands in for its glowing stones.
    ('Unova', 'Chargestone dripstone', ('point', 4.6, 2.2, 0.35), 'minecraft:dripstone_caves', {}),
]

def cave_biome_areas(lm):
    """CAVE_BIOMES as world circles {label, biome, x, z, radius, minY, maxY} (after the landmass's origin is set)."""
    out = []
    for m, xoff in lm.regions:
        for region, label, at, biome, opt in CAVE_BIOMES:
            if region != m['name']:
                continue
            if at[0] == 'cavern':
                cv = next((cv for cv in lm.caverns if cv['name'].startswith(at[1])), None)
                if cv is None:
                    lm.report['warnings'].append(f'{region}: cave biome {label}: no cavern named {at[1]}; skipped (CAVE_BIOMES).')
                    continue
                cells = [(r - 1, c - 1) for r, c in cv['cells']]
                mr, mc = sum(r for r, _ in cells) / len(cells), sum(c for _, c in cells) / len(cells)
                rad = (max(math.hypot(r - mr, c - mc) for r, c in cells) + 0.7 + opt.get('ring', 1)) * TILE
            else:
                _, x, y, ru = at
                mr, mc = y * lm.tpu + lm.M - 0.5, (x + xoff) * lm.tpu + lm.M - 0.5
                rad = ru * lm.tpu * TILE
            out.append({'label': label, 'biome': biome, 'x': int(round(lm.originX + (mc + 0.5) * TILE)),
                        'z': int(round(lm.originZ + (mr + 0.5) * TILE)), 'radius': int(round(rad)), 'minY': opt.get('minY', -64), 'maxY': opt.get('maxY', 30)})
            lm.report['notes'].append(f'{region}: cave biome {label}: {biome} under a {int(round(rad))}-block circle (CAVE_BIOMES).')
    return out

# Structures that fail their own placement checks when Cobble Regions places them (Cobblemon 1.8.4: the dais and henge ruins
# never place, not even with /place structure), each with stand-ins tried in order after it.
# Vanilla stand-ins for biomes from optional sources (Terralith, Vanilla Backport, other biome mods). Cobble Regions
# resolves them at world load: a biome the world can't produce uses the first stand-in it can (world/BiomeFallbacks).
# Every non-vanilla biome the map uses needs an entry here (the converter warns otherwise).
BIOME_FALLBACKS = {
    'minecraft:pale_garden': ['minecraft:dark_forest'],          # Vanilla Backport
    'minecraft:sulfur_caves': ['minecraft:dripstone_caves'],
    'minecraft:dappled_forest': ['minecraft:forest'],
    'terralith:alpine_grove': ['minecraft:grove'],
    'terralith:alpine_highlands': ['minecraft:meadow'],
    'terralith:amethyst_canyon': ['minecraft:stony_peaks'],
    'terralith:amethyst_rainforest': ['minecraft:jungle'],
    'terralith:ancient_sands': ['minecraft:desert'],
    'terralith:arid_highlands': ['minecraft:savanna_plateau'],
    'terralith:ashen_savanna': ['minecraft:savanna'],
    'terralith:birch_taiga': ['minecraft:taiga'],
    'terralith:blooming_plateau': ['minecraft:meadow'],
    'terralith:blooming_valley': ['minecraft:flower_forest'],
    'terralith:brushland': ['minecraft:savanna'],
    'terralith:bryce_canyon': ['minecraft:eroded_badlands'],
    'terralith:caldera': ['minecraft:stony_peaks'],
    'terralith:cloud_forest': ['minecraft:windswept_forest'],
    'terralith:cold_shrubland': ['minecraft:snowy_plains'],
    'terralith:desert_canyon': ['minecraft:badlands'],
    'terralith:desert_oasis': ['minecraft:desert'],
    'terralith:forested_highlands': ['minecraft:windswept_forest'],
    'terralith:glacial_chasm': ['minecraft:frozen_peaks'],
    'terralith:hot_shrubland': ['minecraft:savanna'],
    'terralith:ice_marsh': ['minecraft:snowy_plains'],
    'terralith:lavender_forest': ['minecraft:flower_forest'],
    'terralith:lavender_valley': ['minecraft:meadow'],
    'terralith:lush_desert': ['minecraft:desert'],
    'terralith:lush_valley': ['minecraft:meadow'],
    'terralith:mirage_isles': ['minecraft:plains'],
    'terralith:moonlight_grove': ['minecraft:forest'],
    'terralith:moonlight_valley': ['minecraft:meadow'],
    'terralith:orchid_swamp': ['minecraft:swamp'],
    'terralith:red_oasis': ['minecraft:badlands'],
    'terralith:rocky_jungle': ['minecraft:jungle'],
    'terralith:rocky_mountains': ['minecraft:stony_peaks'],
    'terralith:sakura_grove': ['minecraft:cherry_grove'],
    'terralith:sakura_valley': ['minecraft:cherry_grove'],
    'terralith:sandstone_valley': ['minecraft:desert'],
    'terralith:savanna_slopes': ['minecraft:savanna_plateau'],
    'terralith:shield': ['minecraft:taiga'],
    'terralith:shrubland': ['minecraft:plains'],
    'terralith:siberian_grove': ['minecraft:taiga'],
    'terralith:siberian_taiga': ['minecraft:taiga'],
    'terralith:snowy_badlands': ['minecraft:badlands'],
    'terralith:snowy_cherry_grove': ['minecraft:cherry_grove'],
    'terralith:snowy_shield': ['minecraft:snowy_taiga'],
    'terralith:steppe': ['minecraft:plains'],
    'terralith:temperate_highlands': ['minecraft:windswept_hills'],
    'terralith:valley_clearing': ['minecraft:meadow'],
    'terralith:volcanic_crater': ['minecraft:stony_peaks'],
    'terralith:volcanic_peaks': ['minecraft:stony_peaks'],
    'terralith:white_cliffs': ['minecraft:windswept_hills'],
    'terralith:wintry_forest': ['minecraft:snowy_taiga'],
    'terralith:wintry_lowlands': ['minecraft:snowy_plains'],
    'terralith:yosemite_cliffs': ['minecraft:windswept_hills'],
    'terralith:yosemite_lowlands': ['minecraft:forest'],
}
# Biomes vanilla 1.21.1 has (anything else in the map needs a BIOME_FALLBACKS entry).
VANILLA_BIOMES = set('''badlands bamboo_jungle basalt_deltas beach birch_forest cherry_grove cold_ocean crimson_forest dark_forest
deep_cold_ocean deep_dark deep_frozen_ocean deep_lukewarm_ocean deep_ocean desert dripstone_caves end_barrens end_highlands
end_midlands eroded_badlands flower_forest forest frozen_ocean frozen_peaks frozen_river grove ice_spikes jagged_peaks jungle
lukewarm_ocean lush_caves mangrove_swamp meadow mushroom_fields nether_wastes ocean old_growth_birch_forest
old_growth_pine_taiga old_growth_spruce_taiga plains river savanna savanna_plateau small_end_islands snowy_beach
snowy_plains snowy_slopes snowy_taiga soul_sand_valley sparse_jungle stony_peaks stony_shore sunflower_plains swamp taiga
the_end the_void warm_ocean warped_forest windswept_forest windswept_gravelly_hills windswept_hills windswept_savanna
wooded_badlands'''.split())

STRUCTURE_FALLBACKS = {
    'cobblemon:ruins/ancient_dais_ruins': ['cobblemon:ruins/toppled_pillars_ruins', 'cobblemon:ruins/temperate_gimmi_tower'],
    'cobblemon:ruins/stonjourner_henge_ruins': ['cobblemon:ruins/toppled_pillars_ruins'],
    'cobblemon:ruins/sol_henge_ruins': ['cobblemon:ruins/toppled_pillars_ruins'],
    'cobblemon:ruins/luna_henge_ruins': ['cobblemon:ruins/toppled_pillars_ruins'],
}

def stronghold_site(lm):
    """A land tile under which a stronghold always generates (Cobble Regions moves the nearest stronghold ring position there):
    inland (land for 3 tiles round), as far as possible from towns, roads, cave routes, landmarks, caverns and lakes,
    preferring the middle of the landmass."""
    busy = [(r, c) for r in range(lm.rows) for c in range(lm.cols) if lm.features[r][c] != '.']
    for cv in getattr(lm, 'caverns', []):
        busy += [(r - 1, c - 1) for r, c in cv.get('cells', [])]
    for lk in getattr(lm, 'lakes', []):
        if 'circle' in lk: busy.append((lk['circle'][0] - 1, lk['circle'][1] - 1))
        busy += [(r - 1, c - 1) for r, c in lk.get('cells', [])]
    if not busy:
        return None
    best, best_score = None, -1e9
    for r in range(3, lm.rows - 3):
        for c in range(3, lm.cols - 3):
            if any(lm.codes[rr][cc] in ('.', '~', None) for rr in range(r - 3, r + 4) for cc in range(c - 3, c + 4)):
                continue
            d = min(math.hypot(r - br, c - bc) for br, bc in busy)
            score = min(d, 4) * 10 - math.hypot(r - lm.rows / 2, c - lm.cols / 2) * 0.3
            if score > best_score:
                best, best_score = (r, c), score
    return best

# The Kanto and Johto Leagues act as one building (gen/LeagueLink): the Kanto League at Indigo Plateau, the Johto League
# on a sky island sealed in barrier blocks ~1,000,000 blocks east (only that small area is ever generated). Template
# coordinates (x, y, z) of each one's teleporter button and arrival spot, just inside its front entrance (the gap in the
# east wall; y 1 is the floor).
LEAGUE_LINK = {
    'local': {'structure': 'cobbleverse:kanto_league', 'button': [90, 2, 55], 'arrive': [88, 2, 59], 'label': 'Johto League'},
    'remote': {'template': 'cobbleverse:johto_league', 'x': 1000000, 'y': 150, 'z': 0,
               'button': [91, 2, 56], 'arrive': [89, 2, 60], 'label': 'Kanto League'},
}

# The user's world map (2026-11-29): each region's box centre (x, y) and width, in that map's pixels. Unbuilt regions
# (Kalos, Orre, Fiore, Sevii, Orange Islands...) are open ocean for now.
WORLD_MAP = {
    'Kanto + Johto': (380, 368, 340),
    'Hoenn': (360, 517, 245),
    'Unova': (795, 480, 240),
    'Sinnoh': (222, 727, 285),
}
