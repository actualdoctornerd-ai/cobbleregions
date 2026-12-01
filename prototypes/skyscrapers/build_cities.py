"""Build the 13 city layouts (prototypes/city-layouts/<city>.json) into full city
templates with the kit, run the style check, and write:

  cities/<city>.nbt              one structure template per city (DataVersion 3955),
                                 base layer y = 0, street level y = 1
  cities/<city>_placements.json  what went where (buildings, specials, parks, streets)
  ../../docs/research/city-style-check.md style-check results for every city

Rules
  * buildings: kit_mapping.json for the lots the layouts flagged `needs`, the
    layout's own variant otherwise; every building uses the city's style palette
  * special lots: Pokemon Centers / Marts use the pack's CCS templates, the four
    game department stores (Celadon, Goldenrod, Lilycove, Veilstone) use the mart
    variant, generic `lowrise` specials get a fitting kit design; every other
    landmark is a fenced placeholder plot with a plaque and a name sign
  * style check per building (exterior blocks): palette (main/accent + their
    stairs/slabs) or a short list of neutral fittings; bright blocks <= 10 % of the
    facade; roof height <= the guide's height for ordinary buildings.  Anything that
    fails is fixed (palette conformance / fewer floors) and checked again.

Run:  python build_cities.py [city ...]
"""
import glob
import json
import math
import os
import random
import re
import sys
import zipfile

import details as D
import gen_skyscrapers as g
from gen_skyscrapers import Build, M, slab, stair
from nbt_io import read_bytes
COBBLEVERSE_SERVER = os.environ.get('COBBLEVERSE_SERVER', '')  # a COBBLEVERSE server folder (mods/, datapacks/, versions/); see docs/guides/structures.md

HERE = os.path.dirname(os.path.abspath(__file__))
LAYOUTS = os.path.join(os.path.dirname(HERE), 'city-layouts')
OUTDIR = os.path.join(HERE, 'cities')
DOC = os.path.join(os.path.dirname(os.path.dirname(HERE)), 'docs', 'research', 'city-style-check.md')
CCS_JAR = os.path.join(COBBLEVERSE_SERVER, 'mods', 'Cobblemon Cities & Structures-1.0.19.jar')
MART_CITIES = {'celadon', 'goldenrod', 'lilycove', 'veilstone'}
DOWNSIZE = {'office': 'small_office', 'galactic': 'small_office', 'broadcast': 'small_office',
            'apartments': 'shopflat', 'dept': 'shopflat', 'hotel': 'shopflat', 'small_office': 'shopflat'}
ROOF_H = {'office': 5, 'galactic': 6, 'broadcast': 5, 'apartments': 4, 'dept': 6, 'dept_mart': 6, 'shopflat': 4,
          'cafe': 4, 'small_office': 4, 'townhouses': 4, 'hotel': 4, 'warehouse': 8, 'civic': 5}

# Fittings allowed on any facade whatever the palette: glass, lights, doors, rails,
# street and roof equipment, furniture, plants and soil, water.
NEUTRAL_WORDS = ('air', 'water', 'glass', 'lantern', 'end_rod', 'lightning_rod', 'redstone_lamp', 'daylight_detector',
                 'door', 'trapdoor', 'ladder', 'iron_bars', 'chain', 'fence', 'gate', 'wall_sign', '_sign', 'banner',
                 'button', 'cauldron', 'barrel', 'composter', 'hay_block', 'bookshelf', 'campfire', 'carpet', 'bed',
                 'leaves', 'log', 'azalea', 'grass', 'dirt', 'moss', 'flower', 'tulip', 'poppy', 'daisy', 'allium',
                 'orchid', 'cornflower', 'dandelion', 'bluet', 'peony', 'lily_pad', 'sand', 'potted_', 'cake',
                 'iron_block', 'iron_door', 'blast_furnace', 'andesite_wall', 'blackstone_wall', 'stone_brick_wall',
                 'jigsaw', 'light', 'polished_blackstone', 'gravel', 'coarse_dirt', 'farmland', 'berry',
                 'chiseled_bookshelf', 'chest')
MODDED_OK = ('cobblefurnies:', 'handcrafted:', 'cobblemon:', 'cozyhome:', 'beautify:')
BRIGHT = ('yellow_concrete', 'orange_concrete', 'red_concrete', 'lime_concrete', 'green_concrete', 'cyan_concrete',
          'light_blue_concrete', 'blue_concrete', 'purple_concrete', 'magenta_concrete', 'pink_concrete',
          '_wool', 'gold_block', 'glazed')
TRIMLIKE = ('quartz', 'calcite', 'diorite', 'chiseled', 'pillar', 'smooth_stone', 'tuff')


# ------------------------------------------------------------------ palette helpers
def palette_sets(city):
    """All blocks named by the city's style palette (main + accent) and their shapes."""
    with open(os.path.join(LAYOUTS, city + '.json'), encoding='utf-8') as fh:
        pal = json.load(fh)['style']['palette']
    names = set()
    for group in pal['main'] + pal['accent']:
        for blk in group['blocks']:
            names.add(blk)
            if blk.endswith('_pane'):
                names.add(blk[:-5])
            full = g.REV_FAMILY.get(blk, blk)
            names.add(full)
            fam = g.FAMILY.get(full)
            if fam:
                names |= {f for f in fam if f}
            for suffix in ('_wall',):
                names.add(full.rstrip('s') + suffix)
    return {M + n for n in names}


def is_neutral(n):
    if n.startswith(MODDED_OK):
        return True
    short = n.split(':', 1)[-1]
    return any(w in short for w in NEUTRAL_WORDS)


def exterior_cells(b):
    """Cells of b with a face towards the void (outside the building mass)."""
    out = []
    W, H, D_ = b.size
    for (x, y, z), (n, p, nbt) in b.b.items():
        if n == M + 'air':
            continue
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0)):
            q = (x + dx, y + dy, z + dz)
            if q not in b.b:
                out.append((x, y, z))
                break
    return out


def check_building(b, pal):
    ext = exterior_cells(b)
    bad, bright = {}, 0
    for c in ext:
        n = b.b[c][0]
        if any(w in n for w in BRIGHT):
            bright += 1
        if n in pal or is_neutral(n):
            continue
        bad[n] = bad.get(n, 0) + 1
    return {'exterior': len(ext), 'violations': bad, 'bright_pct': round(100.0 * bright / max(1, len(ext)), 1)}


def conform(b, roles, pal, rng):
    """Replace every off-palette exterior material (whole building) with a palette role."""
    res = check_building(b, pal)
    if not res['violations']:
        return {}
    pick = {r: (c[0] if c else None) for r, c in roles.items()}
    mapping = {}
    for n in res['violations']:
        short = n.split(':', 1)[1]
        shape = 'stairs' if short.endswith('_stairs') else 'slab' if short.endswith('_slab') else 'full'
        if 'glass' in short:
            role = 'glass'
        elif short == 'white_wool':
            role = 'trim'
        elif any(w in short for w in BRIGHT) or short.endswith(('_terracotta', '_concrete')) and any(
                c in short for c in ('red', 'blue', 'cyan', 'green', 'yellow', 'orange', 'magenta', 'purple', 'pink', 'lime')):
            role = 'accent'
        elif any(w in short for w in TRIMLIKE):
            role = 'trim'
        elif 'deepslate' in short or 'tile' in short:
            role = 'roof'
        else:
            role = 'wall'
        target = pick.get(role) or pick.get('wall') or pick.get('trim')
        if role == 'accent' and not target:
            target = pick.get('trim') or pick.get('wall')
        if not target:
            continue
        if shape != 'full':
            idx = 0 if shape == 'stairs' else 1
            withshape = [t for t in roles.get(role, []) if g.FAMILY.get(t) and g.FAMILY[t][idx]]
            if withshape:
                target = withshape[0]
            fam = g.FAMILY.get(target)
            if not fam or not fam[idx]:
                # no such shape in the palette block: fall back to a palette block that has one
                alt = [r for r in (pick.get('trim'), pick.get('wall'), pick.get('roof'), pick.get('paving'))
                       if r and g.FAMILY.get(r) and g.FAMILY[r][idx]]
                if not alt:
                    continue
                target = alt[0]
                fam = g.FAMILY[target]
            target = fam[idx]
        mapping[n] = M + target
    for pos, (n, p, nbt) in list(b.b.items()):
        if n in mapping:
            b.b[pos] = (mapping[n], p if mapping[n].endswith(('_stairs', '_slab')) or not p else {}, nbt)
    return mapping


def guide_limits(style):
    """(ordinary-building max height, {landmark: height}) from the style 'heights' text."""
    regular, marks = 0, {}
    for seg in re.split(r'[;.]', style.get('heights', '')):
        seg = seg.strip()
        nums = [int(n) for n in re.findall(r'\d+', seg)]
        if not nums:
            continue
        if seg[:1].isupper() and not seg.lower().startswith(('a few', 'others', 'everything')):
            marks[seg] = max(nums)
        else:
            regular = max(regular, max(nums))
    if not regular:
        regular = max(marks.values()) if marks else 80
    return regular, marks


# ------------------------------------------------------------------ placement helpers
def ccs(member):
    with zipfile.ZipFile(CCS_JAR) as z:
        root = read_bytes(z.read(member))
    pal = root['palette'] if 'palette' in root else root['palettes'][0]
    b = Build(*root['size'])
    for blk in root['blocks']:
        p = pal[blk['state']]
        n, pr, nbt = p['Name'], dict(p.get('Properties', {})), blk.get('nbt')
        if n == 'minecraft:jigsaw':
            n, pr, nbt = nbt['final_state'].split('[')[0], {}, None
        if n == 'minecraft:structure_void':
            continue
        b.b[tuple(blk['pos'])] = (n, pr, nbt)
    return b


def place(c, b, rect, rotation_deg, faces=None):
    """Put template b into rect (x, z, w, d) rotated by rotation_deg (front = north at 0),
    front flush with the street side, centred otherwise.  Returns (x, z, w, d)."""
    rot = (rotation_deg // 90) % 4
    w, _, d = g.rotated_size(b, rot)
    rx, rz, rw, rd = rect
    f = faces or ['north', 'east', 'south', 'west'][rot]
    ox = rx + (rw - w) // 2
    oz = rz + (rd - d) // 2
    if f == 'north':
        oz = rz
    elif f == 'south':
        oz = rz + rd - d
    elif f == 'east':
        ox = rx + rw - w
    elif f == 'west':
        ox = rx
    W, H, Dz = c.size
    for (x, y, z), n, pr, nbt in g.transformed(b, rot, False):
        if n == M + 'jigsaw':
            n, pr, nbt = nbt['final_state'], {}, None
        if y == 0 and n == M + 'air':
            continue
        X, Z = ox + x, oz + z
        if 0 <= X < W and 0 <= Z < Dz and y < H:
            c.b[(X, y, Z)] = (n, pr, nbt)
    for (x, y, z), nbt in g.transformed_entities(b, rot, False):
        c.entities.append(((ox + x, y, oz + z), nbt))
    return ox, oz, w, d


def lamp(c, x, z, y0=1):
    if not c.inb(x, y0 + 3, z):
        return
    for y in (y0, y0 + 1, y0 + 2):
        c.set(x, y, z, 'polished_blackstone_wall', D.WALLPOST)
    c.set(x, y0 + 3, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})


def tree(c, x, z, kind='oak'):
    log, leaf = {'oak': ('oak_log', 'oak_leaves'), 'birch': ('birch_log', 'birch_leaves'),
                 'cherry': ('cherry_log', 'cherry_leaves'), 'acacia': ('acacia_log', 'acacia_leaves')}[kind]
    c.set(x, 0, z, 'grass_block')
    for y in (1, 2, 3):
        c.set(x, y, z, log, {'axis': 'y'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            for y in (3, 4):
                if (dx, dz, y) != (0, 0, 3) and c.inb(x + dx, y, z + dz) and c.get(x + dx, y, z + dz) is None:
                    c.set(x + dx, y, z + dz, leaf, D.LEAF)
    c.set(x, 5, z, leaf, D.LEAF)


def sign_nbt(lines):
    return g.text_sign_nbt([json.dumps(t) for t in lines])


WATER_PLOTS = ('pier', 'dock', 'viaduct', 'bridge')


def placeholder(c, s, colour, roles, ctx=None):
    """A landmark plot still waiting for its building.  Never bare ground: a pier / viaduct plot is a
    plank boardwalk, a gym plot (Cobble Regions only keeps its base layer) is lawn, any other plot is a small
    finished park (parks.dress_plot: one modest feature, a tree cluster, a trail, a bench).  Paved rim,
    fence with walk-through gaps, lanterns at the corners, a plaque post and a name sign at the front."""
    import parks as PK
    x0, z0, w, d = s['x'], s['z'], s['w'], s['d']
    W, H, Dz = c.size
    pave = (roles.get('paving') or ['smooth_stone'])[0]
    low = s['name'].lower()
    pier = any(k in low for k in WATER_PLOTS)
    gym = 'gym' in low and str(s.get('structure', '')).startswith('cobbleverse:')
    for x in range(x0, min(W, x0 + w)):
        for z in range(z0, min(Dz, z0 + d)):
            edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            for y in range(1, 8):
                c.b.pop((x, y, z), None)
            c.set(x, 0, z, pave if edge else ('spruce_planks' if pier else 'grass_block'))
            corner = x in (x0, x0 + w - 1) and z in (z0, z0 + d - 1)
            if edge and (corner or ((x - x0) + (z - z0)) % 6 not in (2, 3)):    # fence with walk-through gaps
                c.set(x, 1, z, 'spruce_fence')
    s['filled_as'] = 'boardwalk' if pier else 'lawn (gym base)' if gym else 'lawn'
    for (x, z) in ((x0, z0), (x0 + w - 1, z0), (x0, z0 + d - 1), (x0 + w - 1, z0 + d - 1)):
        if c.inb(x, 2, z):
            c.set(x, 2, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    f = s.get('faces') or ['north', 'east', 'south', 'west'][(s.get('rotation', 0) // 90) % 4]
    cx, cz = x0 + w // 2, z0 + d // 2
    px, pz = {'north': (cx, z0 + 2), 'south': (cx, z0 + d - 3), 'east': (x0 + w - 3, cz), 'west': (x0 + 2, cz)}[f]
    gx, gz = {'north': (cx, z0), 'south': (cx, z0 + d - 1), 'east': (x0 + w - 1, cz), 'west': (x0, cz)}[f]
    if not pier and not gym and min(W, x0 + w) - x0 >= 7 and min(Dz, z0 + d) - z0 >= 7:
        ctx = ctx or {'rng': random.Random('plot/' + s['id'] + s['name']), 'city': '', 'roles': roles, 'placed': []}
        ix0, iz0 = x0 + 1, z0 + 1
        iw, idd = min(W, x0 + w - 1) - ix0, min(Dz, z0 + d - 1) - iz0
        inner_gate = {'north': (gx, gz + 1), 'south': (gx, gz - 1), 'east': (gx - 1, gz), 'west': (gx + 1, gz)}[f]
        keep = {(px + a, pz + b) for a in (-1, 0, 1) for b in (-1, 0, 1)} | {inner_gate}
        s['filled_as'] = PK.dress_plot(c, ix0, iz0, iw, idd, ctx, gate=inner_gate, keep=keep)
    if c.inb(gx, 1, gz):
        c.set(gx, 1, gz, 'spruce_fence_gate', {'facing': f, 'in_wall': 'false', 'open': 'false', 'powered': 'false'})
    if c.inb(px, 4, pz):
        for y in (1, 2):
            c.set(px, y, pz, 'polished_blackstone_wall', D.WALLPOST)
        c.set(px, 3, pz, 'cobblemon:' + colour + '_plaque', {'face': 'floor', 'facing': f, 'waterlogged': 'false'})
        rot = {'south': '0', 'west': '4', 'north': '8', 'east': '12'}[f]
        c.set(px, 4, pz, 'dark_oak_sign', {'rotation': rot, 'waterlogged': 'false'},
              nbt=sign_nbt([s['name'][:15], s['name'][15:30], 'future site', s['id']]))


def park(c, r, rng, roles, flowers):
    x0, z0, w, d = r['x'], r['z'], r['w'], r['d']
    W, H, Dz = c.size
    for x in range(x0, min(W, x0 + w)):
        for z in range(z0, min(Dz, z0 + d)):
            path = (x - x0) % 16 in (7, 8) or (z - z0) % 16 in (7, 8)
            c.set(x, 0, z, 'dirt_path' if path else 'grass_block')
    for x in range(x0 + 3, min(W - 2, x0 + w - 2), 7):
        for z in range(z0 + 3, min(Dz - 2, z0 + d - 2), 7):
            k = rng.random()
            if (x - x0) % 16 in (6, 7, 8, 9) or (z - z0) % 16 in (6, 7, 8, 9):
                continue
            if k < 0.45:
                tree(c, x, z, rng.choice(['oak', 'oak', 'birch', 'cherry']))
            elif k < 0.75 and flowers:
                for dx in (0, 1):
                    for dz in (0, 1):
                        c.set(x + dx, 1, z + dz, rng.choice(flowers))
    for x in range(x0 + 7, min(W - 1, x0 + w - 1), 16):
        for z in range(z0 + 7, min(Dz - 1, z0 + d - 1), 16):
            lamp(c, x - 1, z - 1)
            if c.inb(x + 3, 1, z + 2) and c.inb(x + 5, 1, z + 2):
                D.bench(c, x + 3, 1, z + 2, 'south', 3) if all(c.get(x + 3 + i, 1, z + 2) is None for i in range(3)) else None


def plaza(c, r, rng, roles):
    x0, z0, w, d = r['x'], r['z'], r['w'], r['d']
    W, H, Dz = c.size
    pv = roles.get('paving') or ['smooth_stone', 'polished_andesite']
    a, b2 = pv[0], pv[1] if len(pv) > 1 else 'smooth_stone'
    cx, cz = x0 + w // 2, z0 + d // 2
    for x in range(x0, min(W, x0 + w)):
        for z in range(z0, min(Dz, z0 + d)):
            ring = int(math.hypot(x - cx, z - cz))
            c.set(x, 0, z, a if ring % 4 < 2 else b2)
    trim = (roles.get('trim') or ['smooth_quartz'])[0]
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            rr = math.hypot(x - cx, z - cz)
            if rr < 3.5:
                c.set(x, 0, z, 'dark_prismarine'); c.set(x, 1, z, 'water', {'level': '0'})
            elif rr < 4.5:
                c.set(x, 1, z, trim)
    for y in (1, 2, 3):
        c.set(cx, y, cz, trim)
    c.set(cx, 4, cz, 'sea_lantern')
    for (lx, lz) in ((cx - 7, cz - 7), (cx + 7, cz - 7), (cx - 7, cz + 7), (cx + 7, cz + 7)):
        if x0 < lx < x0 + w - 1 and z0 < lz < z0 + d - 1:
            lamp(c, lx, lz)
    for (bx, bz, f) in ((cx - 1, cz - 7, 'north'), (cx + 1, cz + 7, 'south')):
        if c.inb(bx + 2, 1, bz) and c.inb(bx - 2, 1, bz):
            D.bench(c, bx, 1, bz, f, 3)


def street(c, s, kinds, roles, rng, greenery):
    """Road + sidewalks for one street rectangle; lamps, dashes, a few trees."""
    x0, z0, w, d = s['x'], s['z'], s['w'], s['d']
    width = kinds.get(s['kind'], 11)
    ns = (w == width) or (w < d)                  # runs north-south
    pv = roles.get('paving') or ['smooth_stone']
    side_blk, curb = pv[0], (pv[1] if len(pv) > 1 else 'polished_andesite')
    W, H, Dz = c.size
    across = w if ns else d
    for x in range(x0, min(W, x0 + w)):
        for z in range(z0, min(Dz, z0 + d)):
            o = (x - x0) if ns else (z - z0)
            t = (z - z0) if ns else (x - x0)
            if 2 <= o < across - 2:
                blk = 'gray_concrete'
                if across >= 7 and o == across // 2 and t % 6 < 3:
                    blk = 'white_concrete'
                c.set(x, 0, z, blk)
            else:
                c.set(x, 0, z, curb if o in (1, across - 2) else side_blk)
    length = d if ns else w
    for t in range(6, length - 3, 12):
        for o in (1, across - 2):
            x, z = (x0 + o, z0 + t) if ns else (x0 + t, z0 + o)
            if c.inb(x, 4, z):
                lamp(c, x, z)
        if greenery and t % 24 == 18:
            for o in (0, across - 1):
                x, z = (x0 + o, z0 + t) if ns else (x0 + t, z0 + o)
                if c.inb(x, 5, z) and c.get(x, 1, z) is None:
                    tree(c, x, z)


# ------------------------------------------------------------------ one city
def build_city(city, mapping):
    with open(os.path.join(LAYOUTS, city + '.json'), encoding='utf-8') as fh:
        lay = json.load(fh)
    X, _, Z = lay['footprint']['size']
    c = Build(X, 80, Z)
    rng = random.Random('city/' + city)
    roles = g.city_roles(city)
    pal = palette_sets(city)
    style = lay['style']
    regular_max, marks = guide_limits(style)
    scheme = style.get('kit', {}).get('scheme', 'neutral')
    scheme = scheme if scheme in g.SCHEMES else 'neutral'
    flowers = [b_ for gr in style['palette']['accent'] + style['palette']['main'] for b_ in gr['blocks']
               if any(f in b_ for f in ('tulip', 'peony', 'azalea', 'allium', 'petals', 'poppy'))
               and b_ in g.vanilla_ids()] or ['poppy', 'oxeye_daisy', 'cornflower']
    kinds = dict(lay['conventions']['street_widths'])
    greenery = 'little' not in style['street'].get('greenery', '').lower()
    report = {'city': lay['city'], 'size': [X, None, Z], 'guide_regular_max': regular_max, 'landmarks': marks,
              'buildings': [], 'specials': [], 'fixes': []}
    # ground
    for x in range(X):
        for z in range(Z):
            c.set(x, 0, z, 'grass_block')
    for p in lay.get('parks', []):
        park(c, p, rng, roles, flowers)
    for p in lay.get('plazas', []):
        plaza(c, p, rng, roles)
    for wtr in lay.get('water', []):
        for x in range(wtr['x'], min(X, wtr['x'] + wtr['w'])):
            for z in range(wtr['z'], min(Z, wtr['z'] + wtr['d'])):
                c.set(x, 0, z, 'water', {'level': '0'})
    for s in lay['streets']:
        street(c, s, kinds, roles, rng, greenery)
    # buildings
    mapped = {l['id']: l for l in mapping['cities'].get(city, {}).get('lots', [])}
    for bld in lay['buildings']:
        lot = bld['lot']
        if bld['id'] in mapped:
            mv = dict(mapped[bld['id']]['variant'])
            mv.pop('palette_blocks', None)
            v = g.Variant(**mv)
        else:
            base = bld['base'] if bld['base'] in g.BUILDERS else 'apartments'
            v = g.sample_variant(base, bld['seed'], max_w=lot['w'], max_d=lot['d'], scheme=scheme,
                                 palette='city:' + city)
            v.floors = max(g.FLOORS[base][1], min(g.FLOORS[base][2], bld.get('floors') or v.floors))
            vv = bld.get('variant', {})
            if vv.get('roof') in g.ROOFS[base]:
                v.roof = vv['roof']
        # heights per the guide: ordinary buildings stay at or below the guide's height
        fh = ROOF_H.get(v.base, 5)
        while v.floors * fh + 1 > regular_max and v.floors > g.FLOORS[v.base][1]:
            report['fixes'].append('%s %s: %d -> %d floors (guide max %d)' % (bld['id'], v.base, v.floors, v.floors - 1, regular_max))
            v.floors -= 1
        if v.floors * fh + 1 > regular_max and v.base in DOWNSIZE:
            new = DOWNSIZE[v.base]
            fh2 = ROOF_H[new]
            fl = max(g.FLOORS[new][1], min(g.FLOORS[new][2], (regular_max - 1) // fh2))
            report['fixes'].append('%s %s at its minimum is above the guide (%d): use %s with %d floors' % (
                bld['id'], v.base, regular_max, new, fl))
            v = g.sample_variant(new, bld['seed'], max_w=lot['w'], max_d=lot['d'], floors=(fl, fl), scheme=scheme,
                                 palette='city:' + city)
            fh = fh2
        b, name = g.build_variant(v)
        before = check_building(b, pal)
        fixed = conform(b, roles, pal, rng) if before['violations'] else {}
        after = check_building(b, pal) if fixed else before
        while after['bright_pct'] > 10:
            # tone down: the most common bright block on the facade becomes the palette trim
            counts = {}
            for cc in exterior_cells(b):
                n = b.b[cc][0]
                if any(w in n for w in BRIGHT):
                    counts[n] = counts.get(n, 0) + 1
            if not counts:
                break
            top = max(counts, key=counts.get)
            trim = M + ((roles.get('trim') or roles.get('wall') or ['smooth_stone'])[0])
            for pos, (n, p, nbt) in list(b.b.items()):
                if n == top:
                    b.b[pos] = (trim, {}, nbt)
            fixed[top] = trim
            report['fixes'].append('%s %s: bright %.1f %% -> %s replaced by %s' % (
                bld['id'], v.base, after['bright_pct'], top.split(':')[1], trim.split(':')[1]))
            after = check_building(b, pal)
        if fixed:
            report['fixes'].append('%s %s: palette conformance %s' % (
                bld['id'], v.base, ', '.join('%s->%s' % (k.split(':')[1], fixed[k].split(':')[1]) for k in sorted(fixed))))
        ox, oz, w, d = place(c, b, (lot['x'], lot['z'], lot['w'], lot['d']), bld.get('rotation', 0), bld.get('faces'))
        report['buildings'].append({'id': bld['id'], 'design': v.base, 'template': name, 'floors': v.floors,
                                    'roof_y': v.floors * fh if v.base not in ('plaza_lot', 'park_lot', 'promenade_lot') else 0,
                                    'height': max(p[1] for p in b.b) + 1, 'x': ox, 'z': oz, 'w': w, 'd': d,
                                    'faces': bld.get('faces'), 'variant': v.as_dict(),
                                    'check_before': before, 'check_after': after})
    # specials
    for s in lay['special']:
        rect = (s['x'], s['z'], s['w'], s['d'])
        name = s['name']
        kind = 'placeholder'
        try:
            if s['structure'] == 'cobbleregions:pokecenter':
                place(c, ccs('data/ccs/structure/pokecenter.nbt'), rect, s.get('rotation', 0), s.get('faces'))
                kind = 'ccs:pokecenter'
            elif s['structure'] == 'cobbleregions:pokemart':
                place(c, ccs('data/ccs/structure/houses/2x2/pokemart.nbt'), rect, s.get('rotation', 0), s.get('faces'))
                kind = 'ccs:pokemart'
            elif 'Department Store' in name and city in MART_CITIES:
                floors = max(6, min(10, ((s.get('height_hint') or 56) - 9) // 6))
                v = g.Variant('dept_mart', seed=s['x'] * 1000 + s['z'], floors=floors, palette='city:' + city)
                b, _ = g.build_variant(v)
                conform(b, roles, pal, rng)
                rot = (s.get('rotation', 0) // 90) % 4
                bw_, _, bd_ = g.rotated_size(b, rot)
                if bw_ <= s['w'] and bd_ <= s['d']:
                    place(c, b, rect, s.get('rotation', 0), s.get('faces'))
                    kind = 'dept_mart (%d floors, %d merchants)' % (floors, len(b.entities))
            elif s['structure'] == 'lowrise':
                low = name.lower()
                order = (['hotel'] if ('hotel' in low or 'motel' in low) else
                         ['civic'] if ('school' in low or 'institute' in low or 'battle' in low) else
                         ['apartments'] if 'condo' in low else
                         ['cafe', 'shopflat'] if ('cafe' in low or 'restaurant' in low) else
                         ['shopflat', 'cafe'])
                for design in order:
                    for tries in range(12):
                        v = g.sample_variant(design, s['x'] * 31 + s['z'] + tries, max_w=min(36, s['w']),
                                             max_d=min(36, s['d']), scheme=scheme, palette='city:' + city)
                        if design in ('hotel', 'apartments'):
                            v.floors = max(g.FLOORS[design][1], min(v.floors, (regular_max - 1) // ROOF_H[design]))
                        b, _ = g.build_variant(v)
                        rot = (s.get('rotation', 0) // 90) % 4
                        bw_, _, bd_ = g.rotated_size(b, rot)
                        if bw_ <= s['w'] and bd_ <= s['d']:
                            conform(b, roles, pal, rng)
                            place(c, b, rect, s.get('rotation', 0), s.get('faces'))
                            kind = 'kit:%s (%d floors)' % (design, v.floors)
                            break
                    if kind != 'placeholder':
                        break
        except Exception as e:                       # never lose the whole city over one special
            kind = 'placeholder (error: %s)' % e
        if kind.startswith('placeholder'):
            placeholder(c, s, 'yellow' if s['kind'] == 'building' else 'light_blue', roles)
        report['specials'].append({'id': s['id'], 'name': name, 'structure': s['structure'], 'as': kind,
                                   'x': s['x'], 'z': s['z'], 'w': s['w'], 'd': s['d']})
    return c, report


def main(cities=None):
    os.makedirs(OUTDIR, exist_ok=True)
    with open(os.path.join(LAYOUTS, 'kit_mapping.json'), encoding='utf-8') as fh:
        mapping = json.load(fh)
    all_cities = sorted(os.path.splitext(os.path.basename(p))[0] for p in glob.glob(os.path.join(LAYOUTS, '*.json'))
                        if not p.endswith('kit_mapping.json'))
    reports = []
    for city in (cities or all_cities):
        c, rep = build_city(city, mapping)
        path, n, p = c.save(os.path.join(OUTDIR, city + '.nbt'))
        rep['size'][1] = c.size[1]
        rep['blocks'] = n
        rep['entities'] = len(c.entities)
        with open(os.path.join(OUTDIR, city + '_placements.json'), 'w', encoding='utf-8') as fh:
            json.dump(rep, fh, indent=1)
        reports.append(rep)
        print('%-10s size=%s blocks=%d buildings=%d specials=%d entities=%d fixes=%d' % (
            city, c.size, n, len(rep['buildings']), len(rep['specials']), len(c.entities), len(rep['fixes'])))
    write_doc(reports if not cities else None)


def write_doc(reports=None):
    if reports is None:
        reports = []
        for p in sorted(glob.glob(os.path.join(OUTDIR, '*_placements.json'))):
            if os.path.basename(p).startswith('suburb_'):
                continue
            with open(p, encoding='utf-8') as fh:
                reports.append(json.load(fh))
    L = ['# City style check', '',
         'Automated check of the city templates built by `prototypes/skyscrapers/build_cities.py` from '
         '`prototypes/city-layouts/<city>.json`. Regenerate with `python build_cities.py`.', '',
         'What is checked for every building (exterior blocks only, i.e. blocks with a face to the outside):',
         '- **Palette:** each block is in the city\'s `style.palette` (main + accent, including their stairs and slabs) '
         'or a neutral fitting (glass, lights, doors, ladders, rails, fences, signs and banners, furniture, plants, '
         'soil, water, street and roof equipment). Blocks outside both are violations; the builder replaces them '
         'with the matching palette role (wall, trim, roof, glass, accent) and checks again.',
         '- **Bright accents:** bright blocks (saturated concrete, wool, gold, glazed) are at most 10 % of the facade.',
         '- **Heights:** the roof of an ordinary building is at or below the highest height the guide gives for '
         'ordinary buildings (landmark heights excluded). Taller buildings lose floors until they fit.',
         '- **Specials:** Pokemon Centers and Marts use the pack\'s CCS templates, the game department stores use the '
         'mart variant, generic `lowrise` specials get a fitting kit design, every other landmark is a fenced, '
         'signed placeholder plot.', '',
         '## Summary', '',
         '| City | Size (x × y × z) | Buildings | Specials (placeholders) | Guide max | Tallest roof | '
         'Palette violations before → after | Max bright % | Result |',
         '|---|---|---|---|---|---|---|---|---|']
    bf_path = os.path.join(OUTDIR, 'before_fill.json')
    bf = json.load(open(bf_path)) if os.path.exists(bf_path) else {}
    for r in reports:
        before = sum(sum(b['check_before']['violations'].values()) for b in r['buildings'])
        after = sum(sum(b['check_after']['violations'].values()) for b in r['buildings'])
        bright = max([b['check_after']['bright_pct'] for b in r['buildings']] or [0])
        tallest = max([b['roof_y'] for b in r['buildings']] or [0])
        ph = sum(1 for s in r['specials'] if s['as'].startswith('placeholder'))
        ok = after == 0 and bright <= 10 and tallest + 1 <= r['guide_regular_max'] + 1
        L.append('| %s | %d × %d × %d | %d | %d (%d) | %d | %d | %d → %d | %.1f | %s |' % (
            r['city'], r['size'][0], r['size'][1], r['size'][2], len(r['buildings']), len(r['specials']), ph,
            r['guide_regular_max'], tallest, before, after, bright, 'pass' if ok else 'FAIL'))
    if any('fill' in r for r in reports):
        L += ['', '## Density (dense pass)', '',
              'Land = everything but streets and water. "Built" = kit buildings, built specials, parks and plazas; '
              'every other land cell is a designed pocket (paved courtyard or pocket park), so no land is bare.', '',
              '| City | Size before → after | Buildings before → after | Built share of land before → after | Placeholders | Pocket parks |',
              '|---|---|---|---|---|---|']
        for r in reports:
            k = r['city'].lower()
            b0 = bf.get(k, {})
            ph = sum(1 for s in r['specials'] if s['as'].startswith('placeholder'))
            L.append('| %s | %d × %d → %d × %d | %s → %d | %s %% → %.1f %% | %d | %d |' % (
                r['city'], *(b0.get('size') or r.get('original_size') or [0, 0]), r['size'][0], r['size'][2],
                b0.get('buildings', '?'), len(r['buildings']), b0.get('pct', '?'),
                r.get('fill', {}).get('pct_buildings_parks', 0), ph, r.get('pockets', 0)))
    for r in reports:
        L += ['', '## %s' % r['city'], '',
              'Guide heights: ordinary buildings up to %d; landmarks: %s.' % (
                  r['guide_regular_max'], ', '.join('%s' % k for k in r['landmarks']) or 'none'), '',
              '| Lot | Design | Floors | Roof y | Violations before → after | Bright % |', '|---|---|---|---|---|---|']
        for b in r['buildings']:
            vb = sum(b['check_before']['violations'].values()); va = sum(b['check_after']['violations'].values())
            L.append('| %s | %s | %d | %d | %d → %d | %.1f |' % (b['id'], b['design'], b['floors'], b['roof_y'], vb, va,
                                                                b['check_after']['bright_pct']))
        L += ['', 'Specials:', '']
        for s in r['specials']:
            L.append('- %s %s (%s): %s' % (s['id'], s['name'], s['structure'], s['as']))
        if r['fixes']:
            L += ['', 'Fixes applied:', '']
            L += ['- ' + f for f in r['fixes']]
    with open(DOC, 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(L) + '\n')


if __name__ == '__main__':
    main(sys.argv[1:] or None)
