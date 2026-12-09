#!/usr/bin/env python3
"""
Convert the Pokemon region atlas (region-plans.json) into a Cobble Regions config folder.

    python tools/convert_atlas.py <path/to/region-plans.json> <output-folder> [--scale normal|test|original] [--keep-replaced]

Scales (blocks per atlas unit): normal 480 (the default; regions/atlas), test 240 for quick test worlds (regions/atlas-test),
original 960. Only the wilderness changes with the scale: towns, ports, roads, rivers, lakes, caverns and heights keep their
size in blocks (REF_TPU, docs/research/scale.md).

Output (copy the whole folder's contents into config/cobbleregions/ before creating a new world):
    cobbleregions.json                       Cobble Regions config with all landmasses, legend and settings
    <landmass>.txt                      biome matrix (80-block tiles)
    <landmass>.elevation.txt            elevation levels 0-9 per tile
    <landmass>.features.txt             towns / roads / caves / landmarks overlay
    <landmass>.places.json              towns (villages + gyms), roads, cave tunnels, caverns, rivers, landmarks
    conversion-report.md                every decision, substitution, and anything that couldn't be converted

Only the Python standard library is used.
"""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict
from atlas.tables import (
    load_region_corrections,
    load_region_facts,
    ELEVATION_LEVELS,
    GAP,
    LEGENDARY_PATTERNS,
    OUTPOST_BANS,
    PACK_BANS,
    REF_TPU,
    REPLACED,
    STORY_IDS,
    TILE,
)
from atlas.terrain import (
    SCALES,
    add_switchbacks,
    apply_elevation_fixes,
    components,
    level_mid_y,
    smooth_route_elevation,
)
from atlas.biomes import (
    BIOME_FALLBACKS,
    LEAGUE_LINK,
    VANILLA_BIOMES,
    apply_altitude_rule,
    apply_biome_fixes,
    apply_land_extensions,
    cave_biome_areas,
    ensure_surf_water,
    fit_river_levels,
    smooth_biomes,
    stronghold_site,
)
from atlas.landmass import Landmass
# ------------------------------------------------------------------------------------------------ validation

def validate(lm, legend, report):
    ok_tokens = set(legend) | {'.', '~', '_'}
    for r, row in enumerate(lm.codes):
        assert len(row) == lm.cols, f'{lm.name}: row {r+1} has {len(row)} cells'
        for c, k in enumerate(row):
            assert k in ok_tokens, f'{lm.name}: unknown code {k!r} at {r+1},{c+1}'
            assert (k == '.') == (lm.elev[r][c] == '.'), f'{lm.name}: water/elevation mismatch at {r+1},{c+1}'
    for kind in ('routes', 'caves'):
        for p in getattr(lm, kind):
            path = p['path']
            for a, b in zip(path, path[1:]):
                assert max(abs(a[0] - b[0]), abs(a[1] - b[1])) <= 1, f"{lm.name}: {p['name']} path jumps {a}->{b}"
    for t in lm.towns:
        for r, c in t['cells']:
            assert lm.features[r - 1][c - 1] == 'T' and (lm.codes[r - 1][c - 1] != '.') != bool(t.get('onWater')), f"{lm.name}: town {t['name']} tile {r},{c} invalid"

def min_gap(a, b):
    """Smallest block distance between land tiles of two placed landmasses (tile centres). Every coast tile is checked:
    a sample (every third coast tile in list order) changed with any coast edit elsewhere in a region and moved the
    other regions by a tile or two (Hoenn moved 80 blocks when Kanto's Cycling Road bay opened, 2026-12-05)."""
    def edge(lm):
        pts = []
        for r, c in lm.land_tiles():
            if any(not lm.is_land(r + dr, c + dc) for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                pts.append((lm.originX + (c + 0.5) * TILE, lm.originZ + (r + 0.5) * TILE))
        return pts
    pa, pb = edge(a), edge(b)
    return min(math.hypot(x1 - x2, z1 - z2) for x1, z1 in pa for x2, z2 in pb) - TILE

# ------------------------------------------------------------------------------------------------ main

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('atlas'); ap.add_argument('out')
    ap.add_argument('--scale', choices=sorted(SCALES), default='normal',
                    help='normal: 480 blocks per unit (regions/atlas); test: 240, for quick test worlds (regions/atlas-test); original: 960')
    ap.add_argument('--blocks-per-unit', type=int, default=None, help='overrides --scale')
    ap.add_argument('--keep-replaced', action='store_true', help="keep biomes COBBLEVERSE's biome_replacer swaps (if you've removed those lines from its config)")
    a = ap.parse_args()
    if a.blocks_per_unit is None:
        a.blocks_per_unit = SCALES[a.scale]
    # At least 2 tiles of road between two towns a route links, at every scale: first for the crowded test worlds, at the
    # normal scale too since the city builds' footprints grew (T-12: Routes 7-8 and 202 were down to one tile).
    min_road = 2 if a.blocks_per_unit <= SCALES['normal'] else 0
    atlas = json.load(open(a.atlas, encoding='utf-8'))
    tpu = a.blocks_per_unit / TILE
    if abs(tpu - round(tpu * 2) / 2) > 1e-9:
        print(f'note: {a.blocks_per_unit} blocks per unit = {tpu} tiles per unit (not a multiple of 0.5); matrices are rounded up.')
    maps = {m['name']: m for m in atlas['maps']}
    report = {'substituted': Counter(), 'skipped': [], 'warnings': [], 'notes': []}
    os.makedirs(a.out, exist_ok=True)

    load_region_facts(atlas)   # towns[] fields and maps[].sites
    load_region_corrections(atlas)   # biome, coast, elevation, land, lake and cave-biome corrections
    defs = []   # the landmasses (world.landmasses): each region map side by side, west to east
    for lmd in atlas['world']['landmasses']:
        regs, x = [], 0
        for rn in lmd['regions']:
            regs.append((maps[rn], x))
            x += maps[rn]['w']
        defs.append((lmd['slug'], lmd['name'], x, max(maps[rn]['h'] for rn in lmd['regions']), regs))
    ref_masks, ref_lakes = None, {}
    if abs(tpu - REF_TPU) > 1e-9:
        # Towns keep the footprint (tile count and shape) they have at the original scale: work it out there first.
        ref_masks = {}
        for slug, name, w, h, regs in defs:
            ref = Landmass(name, w, h, [(json.loads(json.dumps(mm)), x) for mm, x in regs], atlas, REF_TPU, a.keep_replaced,
                           {'substituted': Counter(), 'skipped': [], 'warnings': [], 'notes': []})
            ref.build_grids()
            ref_masks.update(ref.town_masks)
            # elevated lakes at the original scale: (row, col in atlas units, tiles), so lakes keep their real area
            ref_lakes[slug] = [((sum(r for r, _ in g) / len(g) - ref.M + 0.5) / REF_TPU, (sum(c for _, c in g) / len(g) - ref.M + 0.5) / REF_TPU, len(g))
                               for g in components([(r, c) for r, c, _ in ref.elevated_water]) if len(g) >= 2]
    landmasses = [(slug, Landmass(name, w, h, regs, atlas, tpu, a.keep_replaced, report, ref_masks, min_road)) for slug, name, w, h, regs in defs]
    for slug, lm in landmasses:
        lm.ref_lakes = ref_lakes.get(slug, [])
    legend = {}
    for slug, lm in landmasses:
        lm.spawn = None
        lm.build_grids()
        apply_land_extensions(lm)   # LAND_EXTENSIONS (land the atlas frame cut off)
        apply_elevation_fixes(lm)   # ELEVATION_FIXES (wetlands down to sea level)
        lm.build_places(legend)
        smooth_route_elevation(lm)   # ROUTE_BAND: gentle ground along land routes
        ensure_surf_water(lm)     # Surf (W) tiles: real, open water at every scale (its shore lowering comes before the
                                  # biome steps, so the altitude rule sees the final heights: no snowy slopes at level 1)
        add_switchbacks(lm)          # SWITCHBACK_GRADE: zig-zags where a route still climbs steeply
        apply_biome_fixes(lm)   # BIOME_FIXES (places that look as they do in the games)
        smooth_biomes(lm)   # SMOOTHING (calmer, more natural biome layout; trial regions only)
        apply_altitude_rule(lm)   # HIGH_BIOMES: no peaks, groves or glaciers in the lowlands
        apply_biome_fixes(lm, late=True)   # BIOME_FIXES with 'late': after everything that could change their tiles
        fit_river_levels(lm)      # rivers never above their final ground (and they end at their mouth)
        for row in lm.codes:
            for k in row:
                if k not in ('.', '~', '_') and k not in legend:
                    legend[k] = lm.biome_id(k)

    cfg, gaps, kj, names, spawn = place_landmasses(a, atlas, landmasses, legend, maps, report, tpu)
    # Normal Minecraft generation returns beyond 15,000 blocks from spawn (user, 2026-11-29), never near a region or the
    # remote Johto League island.
    cfg['vanillaBeyond'] = {'radius': 15000, 'blend': 1500, 'keepAway': 2000}
    cfg['caveBiomes'] = [a for _, lm in landmasses for a in cave_biome_areas(lm)]
    kjl = next((lm for slug, lm in landmasses if slug == 'kanto_johto'), None)
    kl = next((l for l in (kjl.landmarks if kjl else []) if l['structure'][0] == 'cobbleverse:kanto_league'), None)
    if kl is not None:
        off = kl.get('offset', [0, 0])
        at = [int(kjl.originX + (kl['cells'][0][1] - 0.5) * TILE + off[0]), int(kjl.originZ + (kl['cells'][0][0] - 0.5) * TILE + off[1])]
        cfg['leagueLink'] = dict(LEAGUE_LINK, local=dict(LEAGUE_LINK['local'], at=at))
        report['notes'].append(f"League link: Kanto League at {at[0]}, {at[1]} <-> Johto League on a sky island at "
                               f"{LEAGUE_LINK['remote']['x']}, {LEAGUE_LINK['remote']['y']}, {LEAGUE_LINK['remote']['z']}.")
    if kjl is not None:
        st = stronghold_site(kjl)
        if st:
            cfg['strongholds'] = [{'x': int(kjl.originX + (st[1] + 0.5) * TILE), 'z': int(kjl.originZ + (st[0] + 0.5) * TILE)}]
            report['notes'].append(f"Stronghold: always under Kanto + Johto at x={cfg['strongholds'][0]['x']}, z={cfg['strongholds'][0]['z']} "
                                   f"(tile {st[0] + 1}, {st[1] + 1}: inland, away from towns, roads, caves and lakes).")
    used = {v['biome'] if isinstance(v, dict) else v for v in legend.values()} | {c['biome'] for c in cfg['caveBiomes']}         | set(cfg['skyIslands']['biomes'])
    modded = sorted(b for b in used if ':' in b and not (b.startswith('minecraft:') and b.split(':', 1)[1] in VANILLA_BIOMES))
    cfg['biomeFallbacks'] = {b: BIOME_FALLBACKS[b] for b in modded if b in BIOME_FALLBACKS}
    for b in modded:
        if b not in BIOME_FALLBACKS:
            report['warnings'].append(f'Biome {b} has no vanilla stand-in in BIOME_FALLBACKS: without its mod, its cells keep the natural biome.')
    with open(os.path.join(a.out, 'cobbleregions.json'), 'w', encoding='utf-8') as f:
        json.dump(cfg, f, ensure_ascii=False, indent=1)

    write_report(a, cfg, gaps, kj, landmasses, names, report, spawn, tpu)

def place_landmasses(a, atlas, landmasses, legend, maps, report, tpu):
    """World layout: where each landmass sits (see the comment inside)."""
    # World layout (world in the source file): the first landmass's centre region (Kanto) at the centre of the world.
    # The others sit where the user's world map has them (mapBox: box centres in that map's pixels). Each is placed, in
    # placeOrder, along its direction from the first landmass, at the map's scale (the first landmass's frame as wide as
    # its map box), then pushed outward along that line until its coasts are 2,000+ blocks from those already placed.
    world = atlas['world']
    box = {d['name']: d['mapBox'] for d in world['landmasses']}
    kj = landmasses[0][1]
    first = world['landmasses'][0]
    centre = first['centre']
    west = first['regions'][:first['regions'].index(centre)]   # regions before the centre one
    M = kj.M
    kj.originX = -(M + sum(int(maps[rn]['w'] * tpu) for rn in west) + int(math.ceil(maps[centre]['w'] * tpu)) // 2) * TILE
    kj.originZ = -(M + int(math.ceil(maps[centre]['h'] * tpu)) // 2) * TILE
    names = [lm for _, lm in landmasses]
    by_name = {lm.name: lm for lm in names}
    kjc = box[kj.name]
    bpp = kj.cols * TILE / kjc[2]   # blocks per map pixel
    kcx, kcz = kj.originX + kj.cols * TILE / 2, kj.originZ + kj.rows * TILE / 2
    placed = [kj]
    for lm in (by_name[n] for n in world['placeOrder']):
        mx, my, _ = box[lm.name]
        dx, dz = (mx - kjc[0]) * bpp, (my - kjc[1]) * bpp
        f = 1.0
        while True:
            lm.originX = int(round((kcx + dx * f - lm.cols * TILE / 2) / TILE)) * TILE
            lm.originZ = int(round((kcz + dz * f - lm.rows * TILE / 2) / TILE)) * TILE
            if all(min_gap(lm, o) >= 2000 for o in placed) or f > 8:
                break
            f += 0.02
        placed.append(lm)
        report['notes'].append(f"{lm.name}: placed as on the world map, {f:.2f}x the map's distance from Kanto + Johto (2,000+ blocks of ocean).")
    gap = 0
    gaps = {}
    for i in range(len(names)):
        for j in range(i + 1, len(names)):
            gaps[(names[i].name, names[j].name)] = min_gap(names[i], names[j])
    report['frame_gap'] = gap
    for (x, y), g in gaps.items():
        if g < 2000:
            report['warnings'].append(f'{x} and {y}: only {int(g)} blocks of ocean between their coasts.')

    for slug, lm in landmasses:
        validate(lm, legend, report)
        lm.write(a.out, slug, legend)

    spawn = kj.spawn
    placed = sorted(set().union(*[lm.used_structures for lm in names]))
    cfg = {
        'enabled': True,
        'requireTerralith': True,
        # COBBLEVERSE ships the Johto/Hoenn/Sinnoh packs as optional; switch them on for the gyms and sites.
        'enableDatapacks': ['COBBLEVERSE-Johto-DP', 'COBBLEVERSE-Hoenn-DP', 'COBBLEVERSE-Sinnoh-DP'],
        'structures': {'randomVillages': False, 'legendaryPatterns': LEGENDARY_PATTERNS},
        'ocean': {'shallowMin': -0.42, 'shallowMax': -0.20, 'min': -0.85, 'max': -0.50, 'shelfWidth': 256, 'slopeWidth': 768, 'exclusions': []},
        'coast': {'width': 128, 'inlandDistance': 320, 'coastContinentalness': -0.12, 'inlandContinentalness': 0.45,
                  'variation': 0.1, 'noiseScale': 160, 'noiseAmount': 48},
        # smoothing 1.0 tile: the large smoothed biome areas meet in curves, not tile steps; little dither speckle
        'blend': {'scale': 300, 'amount': 70, 'detailScale': 36, 'detailAmount': 12, 'dither': 2, 'smoothing': 1.0, 'smoothHeights': True},
        'islets': {'enabled': True, 'spacing': 1024, 'chance': 0.15, 'minRadius': 35, 'maxRadius': 190, 'minDistanceFromLand': 600, 'minPeak': 0.0, 'maxPeak': 0.35},
        'skyIslands': {'enabled': True, 'overLand': False, 'spacing': 448, 'chance': 0.35, 'minRadius': 28, 'maxRadius': 80, 'minY': 150, 'maxY': 210,
                       'biomes': ['minecraft:meadow', 'minecraft:cherry_grove', 'minecraft:flower_forest', 'minecraft:birch_forest']},
        'keepNaturalBiomes': ['#minecraft:is_ocean', '#minecraft:is_beach', '#minecraft:is_river', '#c:is_cave'],
        'elevationLevels': ELEVATION_LEVELS,
        'landmasses': [{'name': slug, 'matrix': slug + '.txt', 'elevation': slug + '.elevation.txt', 'features': slug + '.features.txt',
                        'places': slug + '.places.json', 'originX': lm.originX, 'originZ': lm.originZ, 'cellSize': TILE, 'spawn': slug == 'kanto_johto'}
                       for slug, lm in landmasses],
        'legend': legend,
        'structureCodes': {},
        'structureRules': [{'area': 'everywhere', 'deny': PACK_BANS},
                           # on the map only (land and its seas); the vanilla world beyond keeps its outposts
                           {'area': 'land', 'deny': OUTPOST_BANS}, {'area': 'ocean', 'deny': OUTPOST_BANS}],
    }
    if spawn:
        cfg['spawn'] = {'x': int(kj.originX + spawn[0]), 'z': int(kj.originZ + spawn[1])}
    return cfg, gaps, kj, names, spawn

def write_report(a, cfg, gaps, kj, landmasses, names, report, spawn, tpu):
    """The conversion report."""
    # ---------------------------------------------------------------- report
    L = ['# Atlas → Cobble Regions conversion report', '',
         f'Scale: **{a.blocks_per_unit} blocks per atlas unit**, {TILE}-block tiles ({tpu:g} tiles per unit; each atlas tile = {tpu/8:g} tiles).',
         f'Each landmass has a {kj.M}-tile margin; where the atlas land runs off its frame it continues into a ragged coast. '
         f'Frames are {report.get("frame_gap", GAP):,} blocks apart. Towns, ports, roads, rivers, lakes, caverns and heights keep their '
         f'size in blocks; only the wilderness changes with the scale.', '',
         '## Landmasses', '', '| Landmass | Tiles | Blocks | North-west corner | Towns | Roads | Cave tunnels | Caverns | Rivers | Lakes | Placed structures |', '|---|---|---|---|---|---|---|---|---|---|---|']
    for slug, lm in landmasses:
        L.append(f'| {lm.name} | {lm.cols} × {lm.rows} | {lm.cols*TILE:,} × {lm.rows*TILE:,} | {lm.originX}, {lm.originZ} | {len(lm.towns)} | {len(lm.routes)} | {len(lm.caves)} | {len(lm.caverns)} | {len(lm.rivers)} | {len(getattr(lm, 'lakes', []))} | {len(lm.landmarks)} |')
    L += ['', '## Ocean between landmasses (closest coasts)', '']
    L += [f'- {x} ↔ {y}: {int(g):,} blocks' for (x, y), g in gaps.items()]
    if spawn:
        L += ['', f"World spawn: Pallet Town, x={cfg['spawn']['x']}, z={cfg['spawn']['z']}."]
    L += ['', '## Towns, villages and gyms', '', '| Town | Size | Max buildings | Village (first that exists) | Gym | Buildings swapped in |', '|---|---|---|---|---|---|']
    for _, lm in landmasses:
        for t in lm.towns:
            L.append(f"| {t['name']} ({t['region']}) | {t['kind']}, {len(t['cells'])} tiles | {t['maxBuildings'] or 'no cap'} | {', '.join(t['village'])} | {t['gym'][0] if t['gym'] else '—'} | {', '.join(b[0] for b in t['buildings']) or '—'} |")
    L += ['', '## Story locations (villain-team bases)', '']
    placed_story = set()
    for _, lm in landmasses:
        for region, sid, tname, how in lm.story:
            placed_story.add(sid)
            L.append(f"- {region}: `{sid}` → {tname}, {how}")
    L += [f"- `{s}`: its town isn't in the atlas, so it isn't placed (random copies still banned)." for s in STORY_IDS if s not in placed_story]
    L += ['', 'Random copies of these are banned (structures.legendaryPatterns). The pack has no Team Aqua/Magma, Plasma, Flare, Skull or Yell buildings; '
          'stand-ins for the Aqua and Magma hideouts, the Game Corners and the Galactic Warehouse are in TOWN_BUILDINGS and RUINS.']
    L += ['', '## Ports (PORT_TOWNS)', '', 'Cobble Regions builds each pier (and lighthouse) from places.json "ports" (gen/PortDecorator).', '',
          '| Town | Sea side | Was on open sea | Now | Tiles turned to sea | Inlet length | Pier at tile | Ship | Lighthouse |', '|---|---|---|---|---|---|---|---|---|']
    for _, lm in landmasses:
        for region, name, spec, was, now, n, inlet, cell, ship in getattr(lm, 'port_report', []):
            L.append(f"| {name} ({region}) | {spec['side']} | {'yes' if was else 'no'} | {'yes' if now else '**no**'} | {n} | {inlet or '—'} | "
                     f"{cell or '—'} | {(spec['ship'] + ' at ' + str(ship)) if ship else 'moored boat (Cobble Regions)' if spec.get('boat') and cell else '—'} | {('pier head' if spec.get('lighthouse') is True else f"on the shore, {spec['lighthouse']} end") if spec.get('lighthouse') and cell else '—'} |")
    L += ['', '## Legendary sites and leagues placed', '']
    for _, lm in landmasses:
        for l in lm.landmarks:
            L.append(f"- {l['region']}: {l['name']} → `{l['structure'][0]}` at tile {l['cells'][0]}")
    L += ['', '## Ruins, cave dressing and other landmarks', '',
          'Stand-ins from the pack (docs/research/ruins-and-landmarks-proposal.md). Not banned unless legendary: their random copies still spawn, and one structure may stand in for several sites.', '',
          '| Region | Site | Structure | Tile | How |', '|---|---|---|---|---|']
    for _, lm in landmasses:
        for region, site, sid, tile, how in getattr(lm, 'ruins', []):
            L.append(f'| {region} | {site} | `{sid}` | {tile} | {how} |')
    L += ['', 'Random copies of these are banned (structures.legendaryPatterns). Anything not placed (other legendaries, Unova sites, Mew, Jirachi, Deoxys, Manaphy, Darkrai…) still spawns normally where the pack puts it.',
          '', '## Ground heights (lowlands lowered, mountains kept)', '',
          'Approximate ground Y (the middle of each tile elevation level) of land below the mountain bands (old level < 6), old → new.', '',
          '| Landmass | Tiles | p25 | Median | p75 | p90 |', '|---|---|---|---|---|---|']
    for lm in names:
        hs = getattr(lm, 'height_stats', None)
        if not hs:
            continue
        old, new = hs
        keys = [t for t, v in old.items() if v < 6]
        if not keys:
            continue
        def pct(vals, q):
            vals = sorted(vals)
            return vals[min(len(vals) - 1, int(q * len(vals)))]
        oy = [level_mid_y(old[t]) for t in keys]; ny = [level_mid_y(new[t]) for t in keys]
        L.append(f'| {lm.name} | {len(keys)} | ' + ' | '.join(f'{pct(oy, q):.0f} → {pct(ny, q):.0f}' for q in (0.25, 0.5, 0.75, 0.9)) + ' |')
    L += ['', '## Biome smoothing (SMOOTHING)', '']
    for lm in names:
        st = getattr(lm, 'smoothing_stats', None)
        if not st:
            continue
        (b0, a0), ((tb, pb), (ta, pa)) = st, lm.smoothing_table
        L += [f'### {lm.name}', '', f"Patches {b0['patches']} → {a0['patches']}, median {b0['median']} → {a0['median']} tiles, largest "
              f"{b0['largest']} → {a0['largest']}, under the minimum patch {b0['under_min']} → {a0['under_min']}.", '',
              '| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |', '|---|---|---|---|---|---|']
        for bm in sorted(set(tb) | set(ta), key=lambda x: -tb.get(x, 0)):
            flag = 'GONE' if not ta.get(bm) else 'shrank by more than half' if ta[bm] * 2 < tb.get(bm, 0) else ''
            L.append(f'| `{bm}` | {tb.get(bm, 0)} | {pb.get(bm, 0)} | {ta.get(bm, 0)} | {pa.get(bm, 0)} | {flag} |')
        L.append('')
    L += ['## Biome substitutions (COBBLEVERSE replaces these Terralith biomes)', '']
    if a.keep_replaced:
        L.append('Kept as-is (--keep-replaced).')
    else:
        L += [f'- `{k}` → `{REPLACED[k]}` ({n} tiles)' for k, n in sorted(report['substituted'].items())] or ['- none used']
    L += ['', '## Not converted', ''] + [f'- {s}' for s in report['skipped']]
    L += ['- Cave biomes (ice, sulfur, dripstone…) from the atlas underground layer: Cobble Regions leaves cave biomes natural.',
          '- Skylands layer: Cobble Regions scatters its own sky islands; COBBLEVERSE replaces the Terralith skylands biomes anyway.',
          '- Caverns have no connecting tunnel unless a tunnel route runs into them; reach them by digging until entrances are added.',
          '- Non-structure landmarks (Safari Zones, forests, deserts) are biome areas only.',
          '', '## Warnings', ''] + ([f'- {w}' for w in report['warnings']] or ['- none'])
    L += ['', '## Notes', ''] + [f'- {n}' for n in report['notes']]
    with open(os.path.join(a.out, 'conversion-report.md'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(L) + '\n')
    print(json.dumps({'out': a.out, 'landmasses': {lm.name: [lm.cols, lm.rows] for lm in names},
                      'gaps': {f'{x} / {y}': int(g) for (x, y), g in gaps.items()},
                      'warnings': len(report['warnings']), 'skipped': len(report['skipped'])}, ensure_ascii=False, indent=1))

if __name__ == '__main__':
    main()
