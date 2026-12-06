"""Re-read the generated templates and sanity-check them (format, jigsaw, walkability)."""
import glob, math, os, sys, zipfile
from collections import deque
from nbt_io import read_file, read_zip_member, voxels
COBBLEVERSE_SERVER = os.environ.get('COBBLEVERSE_SERVER', '')  # a COBBLEVERSE server folder (mods/, datapacks/, versions/); see docs/guides/structures.md

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(COBBLEVERSE_SERVER, 'datapacks')
REFS = [('COBBLEVERSE-DP-v32.zip', 'data/cobbleverse/structure/team_rocket_tower.nbt'),
        ('COBBLEVERSE-DP-v32.zip', 'data/bca/structure/default/centers/center_department_store.nbt'),
        ('extra/COBBLEVERSE-Johto-DP.zip', 'data/cobbleverse/structure/rocket_radio_tower.nbt'),
        ('extra/COBBLEVERSE-Sinnoh-DP.zip', 'data/cobbleverse/structure/team_galactic_hq.nbt')]
PASS = ['air', 'carpet', 'door', 'ladder', 'potted', 'torch', 'lantern', 'button', 'jigsaw']

MODS = os.path.join(COBBLEVERSE_SERVER, 'mods')
VANILLA_JAR = os.path.join(COBBLEVERSE_SERVER, 'versions', '1.21.1', 'server-1.21.1.jar')
ALWAYS = {'minecraft:air', 'minecraft:cave_air', 'minecraft:water', 'minecraft:lava', 'minecraft:light',
          'minecraft:jigsaw', 'minecraft:structure_void', 'minecraft:structure_block'}


def known_ids():
    """Block ids that really exist: vanilla 1.21.1 (block loot tables in the server
    jar) plus every blockstate shipped in the pack's mod jars.  Mod jars may also
    ship 'minecraft:' blockstates (backport mods); those are NOT counted as vanilla."""
    vanilla, modded = set(), set()
    with zipfile.ZipFile(VANILLA_JAR) as z:
        for n in z.namelist():
            if n.startswith('data/minecraft/loot_table/blocks/') and n.endswith('.json'):
                vanilla.add('minecraft:' + n.rsplit('/', 1)[1][:-5])
    for j in glob.glob(os.path.join(MODS, '*.jar')):
        try:
            z = zipfile.ZipFile(j)
        except zipfile.BadZipFile:
            continue
        for n in z.namelist():
            if n.startswith('assets/') and '/blockstates/' in n and n.endswith('.json'):
                ns = n.split('/')[1]
                if ns != 'minecraft':
                    modded.add(ns + ':' + n.rsplit('/', 1)[1][:-5])
    return vanilla | ALWAYS, modded


def id_ok(n, vanilla, modded):
    if n in vanilla or n in modded:
        return True
    for wall, base in (('_wall_banner', '_banner'), ('_wall_hanging_sign', '_hanging_sign'), ('_wall_sign', '_sign'),
                       ('_wall_torch', '_torch')):
        if n.endswith(wall) and n[:-len(wall)] + base in vanilla:
            return True
    return False


def ref_names():
    names = set()
    for z, m in REFS:
        r = read_zip_member(os.path.join(PACK, z), m)
        names |= {p['Name'] for p in r['palette']}
    return names

def passable(n):
    if n is not None and 'sea_lantern' in n:      # full block, despite the 'lantern' substring
        return False
    return n is None or any(t in n for t in PASS)

def walk(root, ladders=True, start=None):
    """Flood-fill player positions from just outside the front door."""
    sx, sy, sz = root['size']
    pal = root['palette']
    grid = {tuple(b['pos']): pal[b['state']]['Name'] for b in root['blocks']}
    g = lambda x, y, z: grid.get((x, y, z))
    def solid_below(x, y, z):
        n = g(x, y - 1, z)
        return n is not None and not passable(n) or (n is not None and 'ladder' in n)
    def ok(x, y, z):
        f, hd = g(x, y, z), g(x, y + 1, z)
        if not ladders and f and 'ladder' in f:
            return False
        if not (0 <= x < sx and 0 <= y < sy - 1 and 0 <= z < sz):
            return False
        if f is None and y > 1:   # outside the building mass (void) - stop there
            return False
        feet_ok = passable(f) or 'stairs' in f
        return feet_ok and passable(hd) and (solid_below(x, y, z) or (f and 'ladder' in f) or (f and 'stairs' in f))
    for b in root['blocks']:
        if start is None and pal[b['state']]['Name'] == 'minecraft:jigsaw':
            start = (b['pos'][0], 1, b['pos'][2] + 1)
    seen = {start}; q = deque([start])
    while q:
        x, y, z = q.popleft()
        f = g(x, y, z) or ''
        cand = []
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1, -2):
                if dy == 1 and not ('stairs' in f or 'stairs' in (g(x + dx, y + 1, z + dz) or '') or 'ladder' in f):
                    continue
                cand.append((x + dx, y + dy, z + dz))
        if ladders and ('ladder' in f or 'ladder' in (g(x, y + 1, z) or '')):
            cand.append((x, y + 1, z))
        cand.append((x, y - 1, z))
        for c in cand:
            if c not in seen and ok(*c):
                seen.add(c); q.append(c)
    return seen

def main():
    if len(sys.argv) > 1 and sys.argv[1] == 'parks':
        out = sys.argv[2] if len(sys.argv) > 2 else os.path.join(HERE, 'park_checks.json')
        park_report(sorted(glob.glob(os.path.join(HERE, 'cities', '*.nbt'))), out)
        return
    if len(sys.argv) > 1 and sys.argv[1] == 'details':
        out = sys.argv[2] if len(sys.argv) > 2 else os.path.join(HERE, 'detail_checks.json')
        paths = sorted(glob.glob(os.path.join(HERE, '*.nbt'))) + sorted(glob.glob(os.path.join(HERE, 'cities', '*.nbt')))
        detail_report(paths, out)
        return
    allowed = known_ids()
    if len(sys.argv) > 1 and sys.argv[1] == 'cities':
        for path in sorted(glob.glob(os.path.join(HERE, 'cities', '*.nbt'))):
            if os.path.basename(path).startswith('suburb_'):
                continue                      # checked by build_suburb.py (walk) and the palette check
            if len(sys.argv) > 2 and os.path.basename(path)[:-4] not in sys.argv[2:]:
                continue
            check_city_layout(path, allowed)
        return
    for path in sorted(glob.glob(os.path.join(HERE, '*.nbt'))):
        if os.path.basename(path).startswith('city'):
            check_city(path, allowed)
            continue
        r = read_file(path)
        sx, sy, sz = r['size']
        pal = r['palette']
        errs = []
        if r['DataVersion'] != 3955: errs.append('DataVersion')
        for b in r['blocks']:
            x, y, z = b['pos']
            if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz): errs.append('oob %r' % b['pos'])
            if not 0 <= b['state'] < len(pal): errs.append('state')
        jig = [b for b in r['blocks'] if pal[b['state']]['Name'] == 'minecraft:jigsaw']
        jinfo = [(j['pos'], pal[j['state']]['Properties']['orientation'], j['nbt']['name'], j['nbt']['target'], j['nbt']['pool']) for j in jig]
        modded = sorted({p['Name'] for p in pal if not p['Name'].startswith('minecraft:')})
        bad = sorted({p['Name'] for p in pal if not id_ok(p['Name'], *allowed)})
        reach = walk(r)
        stairs_top = max(y for (_, y, _) in walk(r, ladders=False))
        ys = sorted({y for (_, y, _) in reach})
        doors = sum(1 for p in pal if p['Name'].endswith('_door'))
        print(os.path.basename(path))
        print('  size', r['size'], 'blocks', len(r['blocks']), 'palette', len(pal), 'errors', errs[:3] or 'none')
        print('  jigsaw', jinfo)
        print('  non-vanilla ids: %d (%s); unknown ids: %s' % (len(modded), ', '.join(sorted({m.split(':')[0] for m in modded})), bad or 'none'))
        print('  walkable from street: %d cells, highest standing y=%d (stairs only: y=%d)' % (len(reach), ys[-1], stairs_top))

def check_city(path, allowed):
    import json
    r = read_file(path)
    sx, sy, sz = r['size']
    pal = r['palette']
    names = [p['Name'] for p in pal]
    errs = []
    if r['DataVersion'] != 3955: errs.append('DataVersion')
    base = {}
    for b in r['blocks']:
        x, y, z = b['pos']
        if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz): errs.append('oob %r' % b['pos'])
        if y == 0:
            base[(x, z)] = names[b['state']]
    holes = sx * sz - sum(1 for n in base.values() if n not in ('minecraft:air',))
    jig = sum(1 for b in r['blocks'] if names[b['state']] == 'minecraft:jigsaw')
    modded = sorted({n for n in names if not n.startswith('minecraft:')})
    bad = sorted({n for n in names if not id_ok(n, *allowed)})
    lay = json.load(open(os.path.join(HERE, 'city_demo_layout.json')))
    pl = lay['plaza']
    start = (pl['x'] + pl['w'] // 2, 1, pl['z'] + pl['d'] - 6)
    reach = walk(r, start=start)
    top = {}
    for (x, y, z) in reach:
        top[(x, z)] = max(top.get((x, z), 0), y)
    print(os.path.basename(path))
    print('  size', r['size'], 'blocks', len(r['blocks']), 'palette', len(pal), 'errors', errs[:3] or 'none')
    print('  base layer y=0: %d/%d cells filled, holes=%d; jigsaw blocks left: %d; max y=%d'
          % (len(base), sx * sz, holes, jig, sy - 1))
    print('  non-vanilla ids: %d (%s); unknown ids: %s' % (len(modded), ', '.join(sorted({m.split(':')[0] for m in modded})), bad or 'none'))
    ok = 0
    for b in lay['buildings']:
        x0, z0, (w, h, d) = b['x'], b['z'], b['size']
        best = max([top.get((x, z), 0) for x in range(x0, x0 + w) for z in range(z0, z0 + d)] or [0])
        good = best >= b['roof_y'] + 1
        ok += good
        if not good:
            print('  UNREACHED roof', b['id'], b['base'], 'best y', best, 'roof', b['roof_y'])
    print('  walking from the plaza: %d/%d buildings entered and climbed to the roof (%d cells)'
          % (ok, len(lay['buildings']), len(reach)))


def check_city_layout(path, allowed):
    """Check one cities/<city>.nbt against its placements file: format, ids, base layer,
    and that every kit building can be entered from a street and climbed to its roof."""
    import json
    r = read_file(path)
    sx, sy, sz = r['size']
    pal = r['palette']
    names = [p['Name'] for p in pal]
    rep = json.load(open(path[:-4] + '_placements.json'))
    lay = json.load(open(os.path.join(os.path.dirname(HERE), 'city-layouts', os.path.basename(path)[:-4] + '.json')))
    base = sum(1 for b in r['blocks'] if b['pos'][1] == 0 and names[b['state']] != 'minecraft:air')
    bad = sorted({n for n in names if not id_ok(n, *allowed)})
    jig = sum(1 for b in r['blocks'] if names[b['state']] == 'minecraft:jigsaw')
    lamps = sum(1 for b in r['blocks'] if names[b['state']] == 'minecraft:lantern')
    grid = {tuple(b['pos']): names[b['state']] for b in r['blocks'] if b['pos'][1] <= 1}
    start = None
    for st in sorted(lay['streets'], key=lambda s_: -(s_['w'] * s_['d'])):
        for t in range(0, max(st['w'], st['d'])):
            x = st['x'] + (st['w'] // 2 if st['w'] < st['d'] else t)
            z = st['z'] + (t if st['w'] < st['d'] else st['d'] // 2)
            if grid.get((x, 0, z)) == 'minecraft:gray_concrete' and (x, 1, z) not in grid:
                start = (x, 1, z)
                break
        if start:
            break
    reach = walk(r, start=start)
    top = {}
    for (x, y, z) in reach:
        top[(x, z)] = max(top.get((x, z), 0), y)
    ok = 0
    fails = []
    for b in rep['buildings']:
        need = b['roof_y'] + 1 if b['design'] != 'townhouses' else (b['floors'] - 1) * 4 + 1
        best = max([top.get((x, z), 0) for x in range(b['x'], b['x'] + b['w']) for z in range(b['z'], b['z'] + b['d'])] or [0])
        if best >= need:
            ok += 1
        else:
            fails.append('%s %s best %d need %d' % (b['id'], b['design'], best, need))
    print(os.path.basename(path))
    print('  size', r['size'], 'blocks', len(r['blocks']), 'entities', len(r.get('entities', [])),
          'DataVersion', r['DataVersion'], 'max y', sy - 1)
    print('  base layer %d/%d, jigsaws left %d, lanterns %d, unknown ids: %s' % (base, sx * sz, jig, lamps, bad or 'none'))
    print('  from the street: %d/%d buildings entered and climbed to the roof%s' % (
        ok, len(rep['buildings']), ('; ' + '; '.join(fails)) if fails else ''))


# =================================================================== detail correctness checks
DIRV = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
SOFT_NAMES = {'air', 'cave_air', 'light', 'short_grass', 'tall_grass', 'water', 'lava', 'cobweb', 'ladder', 'lever',
              'cake', 'jigsaw', 'campfire', 'end_rod', 'lightning_rod', 'chain', 'iron_bars', 'scaffolding', 'lily_pad',
              'wheat', 'carrots', 'potatoes', 'beetroots', 'sweet_berry_bush', 'azalea', 'flowering_azalea',
              'daylight_detector', 'fern', 'large_fern', 'poppy', 'dandelion', 'oxeye_daisy', 'cornflower', 'allium',
              'azure_bluet', 'blue_orchid', 'peony', 'red_tulip', 'pink_tulip', 'white_tulip', 'orange_tulip', 'lantern'}
SOFT_SUFFIX = ('_carpet', '_sign', '_banner', 'torch', '_button', '_door', '_fence', '_fence_gate', '_pane',
               '_plaque', '_leaves', '_trapdoor', '_slab', '_stairs', '_wall', '_sapling', '_pressure_plate')
FURNITURE_NS = ('cobblefurnies:', 'handcrafted:', 'cobblemon:', 'cozyhome:', 'beautify:')
FACING_FURNITURE = ('cabinetry', 'sofa', 'monitor', 'pc', 'healing_machine', 'display_case', 'fridge', 'freezer',
                    'sink', 'stove', 'tv', 'drawer', 'armchair', 'desk', 'chest', 'disc_shelf', 'nightstand')
TABLELIKE = ('table', 'desk', 'counter', 'cabinetry', 'slab', 'bench')
CONTAINERS = ('minecraft:chest', 'minecraft:barrel', 'minecraft:trapped_chest')
_LOOT = None


def loot_ids():
    global _LOOT
    if _LOOT is None:
        ids = set()
        srcs = glob.glob(os.path.join(MODS, '*.jar')) + glob.glob(os.path.join(os.path.dirname(MODS), 'datapacks', '*.zip')) + \
            glob.glob(os.path.join(os.path.dirname(MODS), 'datapacks', 'extra', '*.zip')) + [VANILLA_JAR]
        for j in srcs:
            try:
                z = zipfile.ZipFile(j)
            except zipfile.BadZipFile:
                continue
            for n in z.namelist():
                if n.startswith('data/') and '/loot_table/' in n and n.endswith('.json'):
                    ids.add(n.split('/')[1] + ':' + n.split('/loot_table/')[1][:-5])
        _LOOT = ids
    return _LOOT


def solid(n):
    if n is None:
        return False
    s = n.split(':', 1)[-1]
    if n.startswith(FURNITURE_NS):
        return False
    if s in SOFT_NAMES or s.endswith(SOFT_SUFFIX) or s.startswith('potted_'):
        return False
    return True


def detail_checks(root, skip=()):
    """Orientation / support / furniture / container checks.  Returns Counter of
    issue kinds and a few examples.  `skip` = [(x0, z0, w, d)] rectangles to ignore
    (pasted third-party templates)."""
    from collections import Counter
    pal = root['palette']
    vox = {}
    nbts = {}
    for b in root['blocks']:
        p = pal[b['state']]
        vox[tuple(b['pos'])] = (p['Name'], p.get('Properties', {}))
        if 'nbt' in b:
            nbts[tuple(b['pos'])] = b['nbt']
    name = lambda q: vox[q][0] if q in vox else None
    issues, ex = Counter(), {}

    def bad(kind, pos):
        issues[kind] += 1
        ex.setdefault(kind, pos)

    def skipped(x, z):
        return any(x0 <= x < x0 + w and z0 <= z < z0 + d for (x0, z0, w, d) in skip)
    loot = loot_ids()
    for (x, y, z), (n, p) in vox.items():
        if skipped(x, z):
            continue
        s = n.split(':', 1)[-1]
        f = p.get('facing')
        dv = DIRV.get(f)
        if s == 'ladder' and dv:
            if not solid(name((x - dv[0], y, z - dv[1]))):
                bad('ladder without a wall behind', (x, y, z))
        elif (s.endswith('_wall_sign') or s.endswith('_wall_banner') or (s.endswith('_plaque') and p.get('face') == 'wall')
              or s.endswith('wall_torch')) and dv:
            if not solid(name((x - dv[0], y, z - dv[1]))):
                bad('wall-mounted block without support', (x, y, z))
        elif s == 'lantern':
            if p.get('hanging') == 'true':
                if name((x, y + 1, z)) in (None, 'minecraft:air'):
                    bad('hanging lantern without support', (x, y, z))
            elif name((x, y - 1, z)) in (None, 'minecraft:air'):
                bad('standing lantern without support', (x, y, z))
        elif (s.endswith('_sign') and 'wall' not in s) or (s.endswith('_banner') and 'wall' not in s) or s.startswith('potted_'):
            if name((x, y - 1, z)) in (None, 'minecraft:air'):
                bad('sign / banner / pot without support', (x, y, z))
        elif s.endswith('_door') and p.get('half') == 'lower' and dv:
            side = (dv[1], dv[0])
            for sg in (1, -1):
                q = (x + side[0] * sg, y, z + side[1] * sg)
                qn = name(q)
                if not (solid(qn) or (qn and qn.endswith('_door')) or (qn and 'glass' in qn)):
                    bad('door without a frame', (x, y, z))
                    break
            if name((x, y + 1, z)) != n:
                bad('door without its upper half', (x, y, z))
        elif 'fancy_bed' in s or s.endswith('_bed'):
            if p.get('part') == 'head' and dv:
                if not solid(name((x + dv[0], y, z + dv[1]))) and 'nightstand' not in str(name((x + dv[0], y, z + dv[1]))):
                    bad('bed head not against a wall', (x, y, z))
            if p.get('part') == 'foot' and dv:
                if name((x, y - 1, z)) in (None, 'minecraft:air'):
                    bad('bed foot outside the room', (x, y, z))
        if n.startswith(FURNITURE_NS) or n in CONTAINERS:
            if dv and any(k in s for k in FACING_FURNITURE + ('chest',)):
                front = name((x + dv[0], y, z + dv[1]))
                if solid(front):
                    bad('furniture facing a wall', (x, y, z))
            if s == 'monitor' and dv:
                fb = name((x + dv[0], y - 1, z + dv[1]))
                if not (fb is None or 'chair' in str(fb) or not solid(fb)) or fb is None:
                    bad('monitor not facing a chair or open floor', (x, y, z))
            if s.endswith('_chair') and dv:
                fr = name((x + dv[0], y, z + dv[1])) or ''
                if not any(k in fr for k in TABLELIKE):
                    bad('chair not facing a desk or table', (x, y, z))
        if n in CONTAINERS:
            nb = nbts.get((x, y, z)) or {}
            lt = nb.get('LootTable')
            if not lt or lt not in loot:
                bad('container without a valid loot table', (x, y, z))
    for e in root.get('entities', []):
        nb = e['nbt']
        if 'merchant' not in str(nb.get('id')):
            continue
        x, y, z = [int(c) for c in e['blockPos']]
        yaw = float(nb.get('Rotation', [0.0])[0]) % 360
        d = {0: (0, 1), 90: (-1, 0), 180: (0, -1), 270: (1, 0)}[int(round(yaw / 90.0)) % 4 * 90]
        ahead = [name((x + d[0] * k, y, z + d[1] * k)) or '' for k in (1, 2, 3)]
        if not any(any(t in a for t in ('slab', 'cabinetry', 'counter')) for a in ahead):
            bad('merchant not facing a counter', (x, y, z))
    return issues, ex


def detail_report(paths, out):
    import json
    total = {}
    for path in paths:
        r = read_file(path)
        skip = []
        pl = path[:-4] + '_placements.json'
        if os.path.exists(pl):
            rep = json.load(open(pl))
            skip = [(s['x'], s['z'], s['w'], s['d']) for s in rep.get('specials', []) if s.get('as', '').startswith('ccs:')]
        if os.path.basename(path).startswith('city_demo'):
            lay = json.load(open(os.path.join(HERE, 'city_demo_layout.json')))
            pc = lay['plaza']
            skip = [(pc['pokemon_center']['x'], pc['pokemon_center']['z'], pc['pokemon_center']['w'], pc['pokemon_center']['d']),
                    (pc['poke_mart']['x'], pc['poke_mart']['z'], pc['poke_mart']['w'], pc['poke_mart']['d'])]
        iss, ex = detail_checks(r, skip)
        total[os.path.basename(path)] = {'issues': dict(iss), 'examples': {k: list(v) for k, v in ex.items()}}
        print('%-34s %s' % (os.path.basename(path), dict(iss) or 'clean'))
    with open(out, 'w') as fh:
        json.dump(total, fh, indent=1)
    return total


# =================================================================== park checks
ROAD_Y0 = ('minecraft:gray_concrete', 'minecraft:white_concrete')
PARK_MIN_AREA = 150
PARK_MIN_DENSITY = 0.55        # share of cells that are not bare lawn
REPEAT_SIM = 0.97              # cosine similarity of feature signatures that counts as "the same design"
REPEAT_DIST = 70


def park_regions(root, rep):
    """Open-ground regions (parks, plazas, pockets) of a city template: everything
    that is not road (+2 margin), water, a building or a special footprint, grouped
    into 4-connected components of at least PARK_MIN_AREA cells."""
    X, _, Z = root['size']
    pal = [p['Name'] for p in root['palette']]
    y0, above = {}, {}
    for b in root['blocks']:
        x, y, z = b['pos']
        n = pal[b['state']]
        if y == 0:
            y0[(x, z)] = n
        elif 1 <= y <= 6 and n != 'minecraft:air':
            above.setdefault((x, z), []).append(n)
    blocked = set()
    road = [p for p, n in y0.items() if n in ROAD_Y0]
    for (x, z) in road:
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                blocked.add((x + dx, z + dz))
    for p, n in y0.items():
        if n == 'minecraft:water':
            blocked.add(p)
    lim = None
    if rep.get('band'):
        bnd = rep['band']; cx, _, cz = rep['city_size']
        lim = (bnd, bnd, bnd + cx, bnd + cz)
    for b in rep.get('buildings', []):
        for x in range(b['x'] - 1, b['x'] + b['w'] + 1):
            for z in range(b['z'] - 1, b['z'] + b['d'] + 1):
                blocked.add((x, z))
    for s in rep.get('specials', []):
        if s.get('as') == 'designed park':
            continue
        for x in range(s['x'] - 1, s['x'] + s['w'] + 1):
            for z in range(s['z'] - 1, s['z'] + s['d'] + 1):
                blocked.add((x, z))
    cells = {p for p in y0 if p not in blocked and (lim is None or (lim[0] <= p[0] < lim[2] and lim[1] <= p[1] < lim[3]))}
    regions, seen = [], set()
    for p in cells:
        if p in seen:
            continue
        comp, stack = [], [p]
        seen.add(p)
        while stack:
            q = stack.pop(); comp.append(q)
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                r = (q[0] + dx, q[1] + dz)
                if r in cells and r not in seen:
                    seen.add(r); stack.append(r)
        if len(comp) >= PARK_MIN_AREA:
            regions.append(comp)
    return regions, y0, above


def park_checks(path):
    import json
    from collections import Counter
    root = read_file(path)
    pl = path[:-4] + '_placements.json'
    rep = json.load(open(pl)) if os.path.exists(pl) else {}
    regions, y0, above = park_regions(root, rep)
    sparse, sigs = 0, []
    for comp in regions:
        bare = sum(1 for p in comp if y0.get(p) == 'minecraft:grass_block' and p not in above)
        dens = 1 - bare / len(comp)
        if dens < PARK_MIN_DENSITY:
            sparse += 1
        sig = Counter()
        for p in comp:
            for n in above.get(p, []):
                sig[n.split(':')[-1]] += 1
            g0 = y0.get(p, '')
            if g0 != 'minecraft:grass_block':
                sig['ground:' + g0.split(':')[-1]] += 1
        xs = [p[0] for p in comp]; zs = [p[1] for p in comp]
        sigs.append(((sum(xs) / len(xs), sum(zs) / len(zs)), sig, len(comp)))
    repeats = 0
    for i in range(len(sigs)):
        for j in range(i + 1, len(sigs)):
            (ci, si, ni), (cj, sj, nj) = sigs[i], sigs[j]
            if math.hypot(ci[0] - cj[0], ci[1] - cj[1]) > REPEAT_DIST:
                continue
            keys = set(si) | set(sj)
            # compare shares, so a big and a small copy of the same layout still match
            a = [si[k] / max(1, ni) for k in keys]; b_ = [sj[k] / max(1, nj) for k in keys]
            num = sum(x * y for x, y in zip(a, b_))
            den = math.sqrt(sum(x * x for x in a)) * math.sqrt(sum(y * y for y in b_)) or 1
            if num / den >= REPEAT_SIM:
                repeats += 1
    br = park_bridges(root)
    return {'parks': len(regions), 'sparse': sparse, 'repeated_pairs': repeats, 'bridges': br[0],
            'bridge_gates': br[1], 'bridge_ends_unjoined': br[2]}


def park_bridges(root):
    """Park pond bridges (B-03): plank-slab decks at street level over water. Counts the bridges, fence gates and fences on or
    beside them (there should be none), and deck ends that don't meet a path (both ends should)."""
    pal = [p['Name'].split(':')[-1] for p in root['palette']]
    at = {tuple(b['pos']): pal[b['state']] for b in root['blocks']}
    deck = {(x, z) for (x, y, z), n in at.items() if y == 1 and n.endswith('_slab') and at.get((x, 0, z)) in ('water', 'grass_block', 'mud', 'dirt_path')}
    bridges, gates, unjoined, seen = 0, 0, 0, set()
    for p in deck:
        if p in seen:
            continue
        comp, stack = [], [p]
        seen.add(p)
        while stack:
            q = stack.pop(); comp.append(q)
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                r = (q[0] + dx, q[1] + dz)
                if r in deck and r not in seen:
                    seen.add(r); stack.append(r)
        if not any(at.get((x, 0, z)) == 'water' for x, z in comp) or len(comp) < 4:
            continue
        bridges += 1
        cs = set(comp)
        gates += sum(1 for x, z in comp for dx in (-1, 0, 1) for dz in (-1, 0, 1) for y in (1, 2, 3)
                     if at.get((x + dx, y, z + dz), '').endswith(('_fence_gate', '_fence')))   # a rail of loose fences read as gates
        # an end: a deck row's last cell on land; it must touch a path outside the deck
        xs = [x for x, z in comp]; zs = [z for x, z in comp]
        along_x = max(xs) - min(xs) >= max(zs) - min(zs)
        for e in ((min(xs), max(xs)) if along_x else (min(zs), max(zs))):
            cells = [c for c in comp if (c[0] if along_x else c[1]) == e]
            out = [((c[0] + (1 if e == max(xs) else -1), c[1]) if along_x else (c[0], c[1] + (1 if e == max(zs) else -1))) for c in cells]
            if not any(at.get((o[0], 0, o[1])) == 'dirt_path' and o not in cs for o in out):
                unjoined += 1
    return bridges, gates, unjoined


def park_report(paths, out=None):
    import json
    res = {}
    for p in paths:
        res[os.path.basename(p)] = park_checks(p)
        r = res[os.path.basename(p)]
        print('%-30s parks %3d  sparse %3d  repeated neighbour pairs %3d  pond bridges %2d (fences/gates %d, ends not on a path %d)' % (
            os.path.basename(p), r['parks'], r['sparse'], r['repeated_pairs'], r['bridges'], r['bridge_gates'], r['bridge_ends_unjoined']))
    if out:
        with open(out, 'w') as fh:
            json.dump(res, fh, indent=1)
    return res


if __name__ == '__main__':
    main()
