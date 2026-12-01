"""Packages the prototype city builds as Cobble Regions resources.

Copies the latest prototypes into the mod and writes the metadata Cobble Regions needs to place them:

  prototypes/skyscrapers/cities/<city>.nbt   -> src/main/resources/data/cobbleregions/structure/cities/<city>.nbt
  prototypes/skyscrapers/kit_<piece>.nbt     -> src/main/resources/data/cobbleregions/structure/kits/<piece>.nbt
  (analysis)                                 -> src/main/resources/data/cobbleregions/cities/<city>.json

The metadata (template coordinates, x east / z south, street level y = 1 over the base layer y = 0):
  size        template size [x, y, z]
  entries     route exits: side, across span [from, to) on that edge, depth (blocks from the edge to the first
              through street; Cobble Regions paves the corridor in between), gate (a gatehouse in the games)
  gym         the gym plot [x, z, w, d], its COBBLEVERSE structure and layout rotation (or null)
  center      the Pokemon Center plot, its door {x, y, z, side} and a Nurse Joy spot
  marts       Poke Mart plots with merchant spots (the template has no shopkeepers there), and department stores
              (their COBBLEVERSE merchants are in the template)
  reserved    plots Cobble Regions fills itself (the gym): only the base layer of the template is placed there
  specials    every special plot (landmark placeholders stay plots for now)
  band        width of the suburb band around the city (30-80 by city size)

Entry spans come from prototypes/city-layouts/<city>.json, mapped through the dense builder's street squeeze
(build_cities_dense.squeezes, read-only); if that import fails they are scaled by size instead.

Run:  python tools/package_cities.py [city ...]      (gradle: ./gradlew packageCities)
"""
import json
import os
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROTO = os.path.join(ROOT, 'prototypes', 'skyscrapers')
CITIES = os.path.join(PROTO, 'cities')
LAYOUTS = os.path.join(ROOT, 'prototypes', 'city-layouts')
RES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'cobbleregions')
KITS = ['gatehouse', 'townhouses', 'house', 'barn', 'shed', 'cafe', 'shopflat']

sys.path.insert(0, PROTO)
import nbt_io  # noqa: E402  (the prototypes' own reader; consumed, not edited)

STREET = 'minecraft:gray_concrete'

# Buildings Cobble Regions places on landmark plots the layouts leave as placeholders ('custom'): (city, special id) ->
# structure. The town's TOWN_BUILDINGS / STORY_BUILDINGS (tools/convert_atlas.py) go on the plot naming them
# (gen/Cities.planBuildings); cobbleregions:* are single Cobblemon Cities & Structures buildings (docs/research/poi-audit-2026-11.md, M2).
PLOT_STRUCTURES = {
    ('saffron', 'S1'): 'cobbleverse:team_rocket_tower',   # Silph Co. (Rocket-occupied)
    ('saffron', 'S3'): 'cobbleregions:dojo',                   # Fighting Dojo
    ('celadon', 'S4'): 'cobbleregions:game_corner',
    ('goldenrod', 'S8'): 'cobbleregions:game_corner',
    ('veilstone', 'S2'): 'cobbleregions:containers',           # Galactic Warehouse
    ('veilstone', 'S6'): 'cobbleregions:game_corner',
    ('slateport', 'S7'): 'cobbleregions:museum',               # Oceanic Museum
    ('slateport', 'S8'): 'cobbleregions:containers',           # Stern's Shipyard (dockside stand-in)
    ('lilycove', 'S1'): 'cobbleregions:museum',                # Lilycove Museum
    ('mauville', 'S1'): 'cobbleregions:game_corner',           # in the Mauville City complex park
}
COUNTER = ('cabinetry', 'counter', 'display_case', 'shelf', 'register', 'monitor', 'cash', 'drawer')


def squeezer(lay):
    """Layout -> template coordinate maps for x and z."""
    try:
        cwd = os.getcwd()
        os.chdir(PROTO)
        try:
            import build_cities_dense as dn
            sx, sz = dn.squeezes(lay)
        finally:
            os.chdir(cwd)
        return sx, sz, 'squeeze'
    except Exception as e:  # the builder changed: fall back to plain scaling
        print('  (squeeze unavailable: %s; scaling instead)' % e)
        return None, None, 'scale'


def band_for(size):
    return max(30, min(80, int(round(min(size[0], size[2]) * 0.27))))


def analyse(city):
    with open(os.path.join(CITIES, city + '_placements.json'), encoding='utf-8') as fh:
        pl = json.load(fh)
    lay_path = os.path.join(LAYOUTS, city + '.json')
    lay = json.load(open(lay_path, encoding='utf-8')) if os.path.exists(lay_path) else None
    root = nbt_io.read_file(os.path.join(CITIES, city + '.nbt'))
    X, Y, Z = root['size']
    pal = [p['Name'] for p in root['palette']]
    props = [p.get('Properties', {}) for p in root['palette']]
    ground = {}
    plots = [s['plot'] for s in pl['specials']]
    vox = {}  # blocks inside special plots
    for b in root['blocks']:
        x, y, z = b['pos']
        if y == 0:
            ground[(x, z)] = pal[b['state']]
        for (px, pz, pw, pd) in plots:
            if px <= x < px + pw and pz <= z < pz + pd:
                vox[(x, y, z)] = b['state']
                break

    def name(p):
        s = vox.get(p)
        return 'minecraft:air' if s is None else pal[s]

    def solid(p):
        n = name(p)
        return n not in ('minecraft:air', 'minecraft:cave_air') and 'carpet' not in n and 'button' not in n \
            and 'pressure_plate' not in n and 'torch' not in n and 'flower' not in n and 'sign' not in n

    def street(x, z):
        return ground.get((x, z)) == STREET

    # ---- entries
    entries = []
    if lay:
        sx, sz, how = squeezer(lay)
        ox, oz = lay['footprint']['size'][0], lay['footprint']['size'][2]
        gates = set()
        for e in lay['entries']:
            if 'gatehouse' in e.get('notes', '').lower():
                gates.add(e['route'])
        for e in lay['entries']:
            side = e['side']
            if side not in 'NSEW':
                continue
            along_x = side in 'NS'
            if how == 'squeeze':
                f = (sx if along_x else sz)(e['from'])
                t = (sx if along_x else sz)(e['to'])
            else:
                k = (X / ox) if along_x else (Z / oz)
                f, t = int(round(e['from'] * k)), int(round(e['to'] * k))
            t = max(t, f + 3)
            mid = (f + t) // 2
            n = X if along_x else Z
            depth_lim = (Z if along_x else X) // 3

            def at(d, a):  # template (x, z) at depth d from this side's edge, position a along it
                if side == 'N': return a, d
                if side == 'S': return a, Z - 1 - d
                if side == 'W': return d, a
                return X - 1 - d, a

            # Snap the span onto the street it meets: slide up to 8 blocks along the edge to the centre of the
            # nearest through street in the first rows.
            depth = None
            for d in range(0, depth_lim):
                best = None
                for off in range(0, 9):
                    for a in (mid + off, mid - off):
                        if 0 <= a < n and street(*at(d, a)):
                            best = a
                            break
                    if best is not None:
                        break
                if best is None:
                    continue
                run_along = 1
                for a in range(best + 1, n):
                    if not street(*at(d, a)): break
                    run_along += 1
                for a in range(best - 1, -1, -1):
                    if not street(*at(d, a)): break
                    run_along += 1
                run_in = 0
                for dd in range(d, min(d + 40, Z if along_x else X)):
                    if not street(*at(dd, best)): break
                    run_in += 1
                if run_along >= 12 or run_in >= 12:
                    depth = d
                    if run_in >= 12 and run_along < 12:  # a street running into the edge: centre on it
                        lo = best
                        while lo - 1 >= 0 and street(*at(d, lo - 1)): lo -= 1
                        hi = best
                        while hi + 1 < n and street(*at(d, hi + 1)): hi += 1
                        w = max(t - f, hi - lo + 3)
                        f = (lo + hi) // 2 - w // 2
                        t = f + w
                    break
            if depth is None:
                depth = 0
            entries.append({'route': e['route'], 'side': side, 'from': int(f), 'to': int(t), 'depth': int(depth),
                            'gate': e['route'] in gates})

    # ---- special plots
    gym, center, marts, reserved, specials = None, None, [], [], []
    for s in pl['specials']:
        px, pz, pw, pd = s['plot']
        srot = 0   # layout turn (degrees; the building's front faces north at 0)
        if lay:
            for ls in lay.get('special', []):
                if ls.get('id') == s['id'] or ls.get('name') == s['name']:
                    srot = int(ls.get('rotation', 0)) % 360
        rec = {'id': s['id'], 'name': s['name'], 'structure': PLOT_STRUCTURES.get((city, s['id']), s.get('structure')), 'as': s.get('as'),
               'plot': [px, pz, pw, pd], 'rotation': srot}
        specials.append(rec)
        st = s.get('structure') or ''
        lname = s['name'].lower()
        if 'gym' in lname and st.startswith('cobbleverse:') and gym is None:
            rot = 0
            if lay:
                for ls in lay.get('special', []):
                    if ls.get('id') == s['id'] or ls.get('name') == s['name']:
                        rot = int(ls.get('rotation', 0)) % 360
            gym = {'plot': [px, pz, pw, pd], 'structure': st, 'rotation': rot}
            reserved.append([px, pz, pw, pd])
        elif 'pokecenter' in (s.get('as') or '') or 'pokemon center' in lname:
            door = find_door(vox, pal, props, px, pz, pw, pd)
            nurse = find_spot(vox, pal, px, pz, pw, pd, near=('healing_machine',), avoid=door)
            center = {'plot': [px, pz, pw, pd], 'door': door, 'nurse': nurse}
        elif 'pokemart' in (s.get('as') or ''):
            door = find_door(vox, pal, props, px, pz, pw, pd)
            spot = find_spot(vox, pal, px, pz, pw, pd, near=COUNTER, avoid=door)
            marts.append({'kind': 'pokemart', 'name': s['name'], 'plot': [px, pz, pw, pd], 'merchants': [spot] if spot else []})
        elif 'dept_mart' in (s.get('as') or ''):
            marts.append({'kind': 'dept_mart', 'name': s['name'], 'plot': [px, pz, pw, pd], 'merchants': []})
    return {
        'city': city, 'name': pl.get('city', city.title()), 'template': 'cobbleregions:cities/' + city,
        'size': [X, Y, Z], 'band': band_for([X, Y, Z]), 'entries': entries, 'gym': gym, 'center': center,
        'marts': marts, 'reserved': reserved, 'specials': specials,
        'entities': len(root.get('entities', [])),
    }


def find_door(vox, pal, props, px, pz, pw, pd):
    """Lowest door in the plot nearest its edge: {x, y, z, side} (side = the plot edge it opens onto)."""
    best = None
    for (x, y, z), s in vox.items():
        if not pal[s].endswith('_door') or not (px <= x < px + pw and pz <= z < pz + pd):
            continue
        if props[s].get('half', 'lower') != 'lower':
            continue
        d = {'N': z - pz, 'S': pz + pd - 1 - z, 'W': x - px, 'E': px + pw - 1 - x}
        side = min(d, key=d.get)
        score = y * 4 + d[side]
        if best is None or score < best[0]:
            best = (score, {'x': x, 'y': y, 'z': z, 'side': side})
    return best[1] if best else find_opening(vox, pal, px, pz, pw, pd)


def find_opening(vox, pal, px, pz, pw, pd):
    """No door (CCS buildings have open entrances): a two-high gap in the building's outer wall, nearest the
    middle of its side."""
    def solid(p):
        s = vox.get(p)
        if s is None:
            return False
        n = pal[s]
        return n not in ('minecraft:air', 'minecraft:cave_air') and not any(w in n for w in ('flower', 'poppy', 'tulip', 'fern', 'grass', 'daisy', 'dandelion', 'allium', 'orchid', 'bluet', 'cornflower', 'lily', 'bush'))
    cells = [(x, z) for (x, y, z) in vox if y in (1, 2, 3) and px <= x < px + pw and pz <= z < pz + pd and solid((x, y, z))]
    if not cells:
        return None
    x0, x1 = min(c[0] for c in cells), max(c[0] for c in cells)
    z0, z1 = min(c[1] for c in cells), max(c[1] for c in cells)
    best = None
    for side in 'NSWE':
        line = [(x, z0) for x in range(x0, x1 + 1)] if side == 'N' else [(x, z1) for x in range(x0, x1 + 1)] if side == 'S' \
            else [(x0, z) for z in range(z0, z1 + 1)] if side == 'W' else [(x1, z) for z in range(z0, z1 + 1)]
        inward = {'N': (0, 1), 'S': (0, -1), 'W': (1, 0), 'E': (-1, 0)}[side]
        mid = len(line) / 2
        for i, (x, z) in enumerate(line):
            # the wall may be set back: walk inward to the first wall block of this row/column
            for k in range(0, 6):
                wx, wz = x + inward[0] * k, z + inward[1] * k
                if solid((wx, 1, wz)) or solid((wx + inward[1], 1, wz + inward[0])) or solid((wx - inward[1], 1, wz - inward[0])):
                    break
            else:
                continue
            if solid((wx, 1, wz)) or solid((wx, 2, wz)) or not any(solid((wx, yy, wz)) for yy in range(3, 10)):
                continue
            if not (solid((wx + inward[1], 1, wz + inward[0])) or solid((wx - inward[1], 1, wz - inward[0]))):
                continue  # a gap in a real wall has wall beside it
            score = abs(i - mid)
            if best is None or score < best[0]:
                best = (score, {'x': wx, 'y': 1, 'z': wz, 'side': side})
    return best[1] if best else None


def find_spot(vox, pal, px, pz, pw, pd, near=(), avoid=None):
    """An indoor standing spot {x, y, z} (feet at y) in the plot: two free blocks over a solid floor, under a roof,
    preferably next to one of the `near` blocks and away from the door."""
    def n(p):
        s = vox.get(p)
        return 'minecraft:air' if s is None else pal[s]

    def free(p):
        nm = n(p)
        return nm in ('minecraft:air', 'minecraft:cave_air') or 'carpet' in nm

    best = None
    for x in range(px + 1, px + pw - 1):
        for z in range(pz + 1, pz + pd - 1):
            for y in range(1, 5):
                if not (free((x, y, z)) and free((x, y + 1, z))) or free((x, y - 1, z)):
                    continue
                if not any(not free((x, yy, z)) for yy in range(y + 2, y + 12)):
                    continue  # no roof: outdoors
                score = abs(x - (px + pw / 2)) + abs(z - (pz + pd / 2)) + y * 3
                if near and any(any(w in n((x + dx, y + dy, z + dz)) for w in near)
                                for dx in (-1, 0, 1) for dz in (-1, 0, 1) for dy in (0, 1) if dx or dz):
                    score -= 40
                if avoid and abs(x - avoid['x']) + abs(z - avoid['z']) < 5:
                    score += 30
                if best is None or score < best[0]:
                    best = (score, {'x': x, 'y': y, 'z': z})
                break
    return best[1] if best else None


def split_tiles(city):
    """Writes the city as 16 x 16 column tiles, structure/cities/<city>/<i>_<j>.nbt, each with its own palette, so the
    mod loads only the tiles a chunk needs (a whole city at once is close to a million blocks)."""
    root = nbt_io.read_typed_bytes(open(os.path.join(CITIES, city + '.nbt'), 'rb').read())
    X, Y, Z = [int(v) for v in root['size']]
    pal = root['palette']
    out = os.path.join(RES, 'structure', 'cities', city)
    if os.path.isdir(out):
        shutil.rmtree(out)
    os.makedirs(out)
    old = os.path.join(RES, 'structure', 'cities', city + '.nbt')
    if os.path.exists(old):
        os.remove(old)
    tiles = {}
    for b in root['blocks']:
        x, y, z = [int(v) for v in b['pos']]
        t = tiles.setdefault((x >> 4, z >> 4), {'blocks': [], 'entities': []})
        t['blocks'].append((x & 15, y, z & 15, b))
    for e in root.get('entities', []):
        # Licence guard: COBBLEVERSE (all rights reserved) entities must never be shipped; the builds hold placeholders
        # (tools/strip_pack_entities.py) that Cobble Regions fills from the installed pack.
        if str(e['nbt'].get('id')).startswith('cobbledollars:'):
            raise SystemExit('%s: contains a %s; run tools/strip_pack_entities.py on the build first' % (city, e['nbt'].get('id')))
        bp = [int(v) for v in e['blockPos']]
        i, j = bp[0] >> 4, bp[2] >> 4
        t = tiles.setdefault((i, j), {'blocks': [], 'entities': []})
        ne = dict(e)
        ne['blockPos'] = nbt_io.List(nbt_io.TAG_INT, [nbt_io.Int(bp[0] - i * 16), nbt_io.Int(bp[1]), nbt_io.Int(bp[2] - j * 16)])
        ne['pos'] = nbt_io.List(nbt_io.TAG_DOUBLE, [nbt_io.Double(float(e['pos'][0]) - i * 16), nbt_io.Double(float(e['pos'][1])), nbt_io.Double(float(e['pos'][2]) - j * 16)])
        t['entities'].append(ne)
    for (i, j), t in tiles.items():
        remap, tpal, blocks = {}, [], []
        for (x, y, z, b) in t['blocks']:
            st = int(b['state'])
            if st not in remap:
                remap[st] = len(tpal)
                tpal.append(pal[st])
            nb = dict(b)
            nb['pos'] = nbt_io.List(nbt_io.TAG_INT, [nbt_io.Int(x), nbt_io.Int(y), nbt_io.Int(z)])
            nb['state'] = nbt_io.Int(remap[st])
            blocks.append(nb)
        tag = {'DataVersion': root.get('DataVersion', nbt_io.Int(3955)),
               'size': nbt_io.List(nbt_io.TAG_INT, [nbt_io.Int(min(16, X - i * 16)), nbt_io.Int(Y), nbt_io.Int(min(16, Z - j * 16))]),
               'palette': nbt_io.List(nbt_io.TAG_COMPOUND, tpal),
               'blocks': nbt_io.List(nbt_io.TAG_COMPOUND, blocks),
               'entities': nbt_io.List(nbt_io.TAG_COMPOUND, t['entities'])}
        nbt_io.write_file(os.path.join(out, '%d_%d.nbt' % (i, j)), tag)
    return len(tiles)


def main(argv):
    names = argv or sorted(f[:-4] for f in os.listdir(CITIES) if f.endswith('.nbt') and not f.startswith('suburb_mockup'))
    os.makedirs(os.path.join(RES, 'structure', 'cities'), exist_ok=True)
    os.makedirs(os.path.join(RES, 'structure', 'kits'), exist_ok=True)
    os.makedirs(os.path.join(RES, 'cities'), exist_ok=True)
    for k in KITS:
        src = os.path.join(PROTO, 'kit_%s.nbt' % k)
        if os.path.exists(src):
            shutil.copyfile(src, os.path.join(RES, 'structure', 'kits', k + '.nbt'))
    index = []
    for city in names:
        if not os.path.exists(os.path.join(CITIES, city + '_placements.json')):
            print('%s: no placements json; skipped' % city)
            continue
        meta = analyse(city)
        split_tiles(city)
        with open(os.path.join(RES, 'cities', city + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(meta, fh, indent=1)
        index.append(city)
        print('%-10s %s band %d entries %s gym %s center door %s marts %s' % (
            city, meta['size'], meta['band'],
            ['%s %s %d-%d d%d%s' % (e['route'], e['side'], e['from'], e['to'], e['depth'], ' gate' if e['gate'] else '') for e in meta['entries']],
            meta['gym']['structure'] if meta['gym'] else None,
            (meta['center'] or {}).get('door'), [(m['kind'], len(m['merchants'])) for m in meta['marts']]))
    # keep the index of every packaged city (not only the ones refreshed now)
    allc = sorted(f[:-5] for f in os.listdir(os.path.join(RES, 'cities')) if f.endswith('.json') and f != 'index.json')
    with open(os.path.join(RES, 'cities', 'index.json'), 'w', encoding='utf-8') as fh:
        json.dump(allc, fh)


if __name__ == '__main__':
    main(sys.argv[1:])
