"""Dense city builds: the 13 layouts packed into Pokemon downtowns.

Same inputs and checks as build_cities.py, with a densifying pass:
  * tighter grid: long side streets narrowed to 5 wide (3 wide between its borders), avenues and
    boulevards to 11 (7); the removed columns / rows are cut out of the
    city, so blocks, parks, water and landmarks keep their order and relative position
  * every block is packed with kit buildings in rows along its street fronts
    (back to back where the block is deep, terraces and shop rows sharing party walls)
  * landmark placeholders shrink to the landmark's real footprint (COBBLEVERSE
    template sizes, the layout's template hint, or 3/4 of the plot for custom ones)
  * every cell left over becomes a designed pocket (paving, planters, trees, benches,
    lamps); no bare grass
  * heights vary along each block inside the city's guide range (a slow wave plus
    jitter, taller on the main avenues)

Writes cities/<city>.nbt, cities/<city>_placements.json and refreshes
docs/research/city-style-check.md.  Run:  python build_cities_dense.py [city ...]
"""
import bisect
import glob
import json
import math
import os
import random
import re
import sys
import zipfile

import build_cities as BC
import details as D
import gen_skyscrapers as g
import parks as PK
import street_life as SL
from gen_skyscrapers import Build, M
from nbt_io import read_bytes
COBBLEVERSE_SERVER = os.environ.get('COBBLEVERSE_SERVER', '')  # a COBBLEVERSE server folder (mods/, datapacks/, versions/); see docs/guides/structures.md

LAYOUTS, OUTDIR = BC.LAYOUTS, BC.OUTDIR
MAIN_KINDS = ('boulevard', 'avenue')
MAIN_W, SIDE_W = 11, 5            # corridor widths: avenue = 2 + 7 + 2, side street = 1 + 3 + 1
COMPRESS_MIN_LEN = 60             # only long streets are cut out of the grid
ZIPS = glob.glob(os.path.join(COBBLEVERSE_SERVER, 'datapacks', '*.zip')) + \
    glob.glob(os.path.join(COBBLEVERSE_SERVER, 'datapacks', 'extra', '*.zip'))
COURTS = 3                        # Pokemon battle courts in a city, its parks' own included
TERRACED = ('townhouses', 'shopflat')
_SIZES = {}


def cobbleverse_size(name):
    if name not in _SIZES:
        _SIZES[name] = None
        for zp in ZIPS:
            with zipfile.ZipFile(zp) as z:
                m = 'data/cobbleverse/structure/%s.nbt' % name
                if m in z.namelist():
                    r = read_bytes(z.read(m))
                    _SIZES[name] = (r['size'][0], r['size'][2])
                    break
    return _SIZES[name]


# ------------------------------------------------------------------ grid compression
class Squeeze:
    """Column / row deletion map: x -> x minus the deleted columns before it."""
    def __init__(self, deleted, size):
        self.d = sorted(deleted)
        self.size = size

    def __call__(self, v):
        return v - bisect.bisect_left(self.d, v)

    def span(self, a, w):
        a2, b2 = self(a), self(a + w)
        return a2, max(1, b2 - a2)

    @property
    def new_size(self):
        return self(self.size)


def street_dir(s):
    return 'ns' if s['w'] < s['d'] else 'ew'


def squeezes(lay):
    X, _, Z = lay['footprint']['size']
    dx, dz = set(), set()
    for s in lay['streets']:
        ns = street_dir(s) == 'ns'
        across, length = (s['w'], s['d']) if ns else (s['d'], s['w'])
        new = MAIN_W if s['kind'] in MAIN_KINDS else SIDE_W
        r = across - new
        if r <= 0 or length < COMPRESS_MIN_LEN:
            continue
        a = (s['x'] if ns else s['z']) + (across - r) // 2
        (dx if ns else dz).update(range(a, a + r))
    return Squeeze(dx, X), Squeeze(dz, Z)


def mrect(r, sx, sz):
    x, w = sx.span(r['x'], r['w'])
    z, d = sz.span(r['z'], r['d'])
    return x, z, w, d


# ------------------------------------------------------------------ drawing
def draw_street(c, rect, ns, kind, roles, rng, greenery, occ, city):
    """A walking street: the city's paving between two border bands, an apron of plain paving at the doors of a wide one."""
    x0, z0, w, d = rect
    across = w if ns else d
    sw = 2 if across >= 9 else 1
    pv = roles.get('paving') or ['smooth_stone']
    band = SL.PAVING[city][2]
    W, H, Z = c.size
    for x in range(x0, min(W, x0 + w)):
        for z in range(z0, min(Z, z0 + d)):
            o = (x - x0) if ns else (z - z0)
            t = (z - z0) if ns else (x - x0)
            if sw <= o < across - sw:
                blk = SL.paving(city, x, z)
            else:
                blk = band if sw == 1 or o in (1, across - 2) else pv[0]
            c.set(x, 0, z, blk)
            occ[(x, z)] = 'street'
    length = d if ns else w
    for t in range(6, length - 3, 12 if sw == 2 else 14):
        for o in ((0, across - 1) if sw == 1 else (1, across - 2)):
            x, z = (x0 + o, z0 + t) if ns else (x0 + t, z0 + o)
            if c.inb(x, 4, z) and c.get(x, 1, z) is None:
                BC.lamp(c, x, z)
        if greenery and sw == 2 and t % 24 == 18 and t + 6 < length - 1:
            for o in (1, across - 2):          # at the kerb between two lamps: a building cut off half the crown at the wall
                x, z = (x0 + o, z0 + t + 6) if ns else (x0 + t + 6, z0 + o)
                if c.inb(x, 5, z) and c.get(x, 1, z) is None:
                    BC.tree(c, x, z)


def pocket(c, cells, roles, rng, flowers, away):
    """Designed filler for leftover cells.  Large pockets become small parks; smaller ones are paved
    courtyards kept mostly clear: a tree pit on a sparse 9-grid, a lamp on a 12-grid, an odd bench."""
    if len(cells) >= 300:
        return pocket_park(c, cells, roles, rng, flowers)
    pv = roles.get('paving') or ['smooth_stone', 'polished_andesite']
    a, b2 = pv[0], (pv[1] if len(pv) > 1 else 'smooth_stone')
    cs = set(cells)
    for (x, z) in cells:
        c.set(x, 0, z, a if ((x // 2 + z // 2) % 2) else b2)
    for (x, z) in cells:
        ix, iz = x % 9, z % 9
        block3 = all((x + dx, z + dz) in cs for dx in (-1, 0, 1) for dz in (-1, 0, 1))
        if ix == 4 and iz == 4 and block3 and rng.random() < 0.6:
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    c.set(x + dx, 0, z + dz, 'grass_block')
            if rng.random() < 0.7:
                BC.tree(c, x, z, rng.choice(['oak', 'oak', 'birch', 'cherry']))
            else:
                c.set(x, 1, z, 'azalea')
        elif x % 12 == 0 and z % 12 == 0 and c.get(x, 1, z) is None and (x + 1, z) in cs and (x, z + 1) in cs:
            BC.lamp(c, x, z)
        elif ix == 7 and iz == 4 and block3 and rng.random() < 0.4 and all(c.get(x, 1, z + k) is None for k in (-1, 0, 1)):
            for k, s in zip((-1, 0, 1), ('right', 'middle', 'left')):
                c.set(x, 1, z + k, D.HC + 'bench', {'facing': 'east', 'shape': s, 'waterlogged': 'false'})
            if away(x, z) in ('west', 'north'):                              # its back to the building
                D.bench(c, x, 1, z - 1, 'west', 3)


def pocket_park(c, cells, roles, rng, flowers):
    cs = set(cells)
    xs = [p[0] for p in cells]; zs = [p[1] for p in cells]
    cx, cz = (min(xs) + max(xs)) // 2, (min(zs) + max(zs)) // 2
    for (x, z) in cells:
        path = (x - cx) % 12 in (0, 1) or (z - cz) % 12 in (0, 1)
        c.set(x, 0, z, 'dirt_path' if path else 'grass_block')
    for (x, z) in cells:
        if (x - cx) % 12 in (0, 1) or (z - cz) % 12 in (0, 1):
            continue
        if all((x + dx, z + dz) in cs for dx in (-1, 0, 1) for dz in (-1, 0, 1)):
            k = (x - cx) % 6, (z - cz) % 6
            if k == (3, 3) and rng.random() < 0.8:
                BC.tree(c, x, z, rng.choice(['oak', 'oak', 'birch', 'cherry']))
            elif k == (5, 4) and rng.random() < 0.5:
                c.set(x, 1, z, rng.choice(flowers))
                c.set(x + 1, 1, z, rng.choice(flowers)) if (x + 1, z) in cs and c.get(x + 1, 1, z) is None else None
    for (x, z) in cells:
        if (x - cx) % 12 == 2 and (z - cz) % 12 == 2 and c.get(x, 1, z) is None:
            BC.lamp(c, x, z)
        elif (x - cx) % 12 == 2 and (z - cz) % 12 == 6 and all((x, z + k) in cs and c.get(x, 1, z + k) is None for k in (0, 1, 2)):
            for k, s in zip((0, 1, 2), ('right', 'middle', 'left')):
                c.set(x, 1, z + k, D.HC + 'bench', {'facing': 'west', 'shape': s, 'waterlogged': 'false'})
    if all((cx + dx, cz + dz) in cs for dx in range(-6, 7) for dz in range(-6, 7)):
        BC.plaza(c, {'x': cx - 6, 'z': cz - 6, 'w': 13, 'd': 13}, rng, roles)


def doorsteps(c, b):
    """The cells just outside a placed building's street doors."""
    dx, dz = D.DIRS[b['faces']]
    x0, z0, x1, z1 = b['x'], b['z'], b['x'] + b['w'] - 1, b['z'] + b['d'] - 1
    out = []
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            n, pr, _ = c.b.get((x, 1, z), ('', {}, None))
            if n.endswith('_door') and pr.get('facing') == b['faces']:
                p = (x, z)
                while x0 <= p[0] <= x1 and z0 <= p[1] <= z1:
                    p = (p[0] + dx, p[1] + dz)
                out.append(p)
    return sorted(set(out))


def seal_water(c):
    W, _, Z = c.size
    n = 0
    for (x, y, z), (nm, pr, nbt) in list(c.b.items()):
        if nm != M + 'water' or y < 1 or c.get(x, y - 1, z) is None:      # spouts pour down on purpose
            continue
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + a < W and 0 <= z + b < Z and c.get(x + a, y, z + b) is None:
                c.set(x + a, y, z + b, 'polished_andesite')
                n += 1
    return n


def dry_waterlogged(c):
    n = 0
    for (x, y, z), (nm, pr, nbt) in list(c.b.items()):
        if pr and pr.get('waterlogged') == 'true':
            wet = any(c.get(x + a, y + b, z + e) == M + 'water'
                      for a, b, e in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0)))
            if not wet:
                c.b[(x, y, z)] = (nm, dict(pr, waterlogged='false'), nbt)
                n += 1
    return n


# ------------------------------------------------------------------ packing
def free_rect(occ, x0, z0, w, d, W, Z):
    if x0 < 0 or z0 < 0 or x0 + w > W or z0 + d > Z:
        return False
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            if (x, z) in occ:
                return False
    return True


def mark(occ, x0, z0, w, d, tag):
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            occ[(x, z)] = tag


class Picker:
    """Chooses designs and floor counts so heights vary along a block inside the guide."""
    def __init__(self, lay, regular_max, lo):
        cnt = dict(lay.get('counts') or {})
        self.has_galactic = cnt.get('galactic', 0) > 0
        self.office = cnt.get('office', 0)
        self.apts = cnt.get('apartments', 0)
        self.low = cnt.get('lowrise', 0)
        self.hi = regular_max
        self.lo = lo

    def target(self, t, main, rng, phase):
        f = 0.5 + 0.5 * math.sin(t / 23.0 + phase) + rng.uniform(-0.2, 0.2) + (0.2 if main else -0.1)
        f = max(0.0, min(1.0, f))
        return self.lo + (self.hi - self.lo) * f

    def designs(self, H, rng):
        """Candidates for a target height H, most fitting first."""
        tall, mid, low = [], [], []
        if self.office:
            tall += [('office', 3 + self.office)]
            mid += [('small_office', 2 + self.office)]
        if self.apts:
            tall += [('apartments', 3 + self.apts)]
            mid += [('apartments', 2 + self.apts)]
        if self.has_galactic:
            tall += [('galactic', 2)]
        tall += [('hotel', 1)]
        mid += [('hotel', 1), ('civic', 1), ('shopflat', 2)]
        low += [('shopflat', 4 + self.low), ('townhouses', 4 + self.low), ('cafe', 2)]
        pool = tall if H >= 38 else mid if H >= 20 else low
        out = []
        while pool:
            tot = sum(w for _, w in pool)
            r = rng.uniform(0, tot)
            for i, (d_, w) in enumerate(pool):
                r -= w
                if r <= 0:
                    out.append(d_)
                    pool = pool[:i] + pool[i + 1:]
                    break
        for extra in ('shopflat', 'townhouses', 'cafe', 'small_office', 'apartments'):
            if extra not in out:
                out.append(extra)
        return out


def floors_for(design, H):
    fh = BC.ROOF_H.get(design, 4)
    lo, hi = g.FLOORS[design][1], g.FLOORS[design][2]
    return max(lo, min(hi, int((H - 1) // fh)))


def pack_row(c, occ, rowrect, face, main, ctx, report):
    """Fill one row (x0, z0, len, depth) facing `face` with buildings, front flush."""
    x0, z0, w, d = rowrect
    W, _, Z = c.size
    along_x = face in ('north', 'south')
    length, depth = (w, d) if along_x else (d, w)
    rng = ctx['rng']
    pos = 0
    prev_terraced = False
    prev_end = None                  # where the building before ended: only a neighbour's wall is shared
    phase = rng.uniform(0, 6.3)
    while pos < length - 11:
        rem = min(36, length - pos)
        H = ctx['picker'].target(pos + (x0 if along_x else z0), main, rng, phase)
        placed = False
        for design in ctx['picker'].designs(H, rng)[:6]:
            fl = floors_for(design, H)
            if fl * BC.ROOF_H.get(design, 4) + 1 > ctx['regular_max']:
                continue
            seed = rng.randrange(1, 10 ** 6)
            v = g.sample_variant(design, seed, max_w=rem, max_d=depth, floors=(fl, fl),
                                 scheme=ctx['scheme'], palette='city:' + ctx['city'])
            bw, bd = g.BASE_PLOT[design]
            if bw - 4 > rem or bd - 4 > depth:
                continue
            b, name = g.build_variant(v)
            rot = {'north': 0, 'east': 1, 'south': 2, 'west': 3}[face]
            tw, _, td = g.rotated_size(b, rot)
            along, deep = (tw, td) if along_x else (td, tw)
            if along > rem or deep > depth:
                continue
            ov = (2 if (prev_terraced and design in TERRACED) else 1) if pos == prev_end else 0
            p0 = max(0, pos - ov)
            if along_x:
                bx = x0 + p0
                bz = z0 if face == 'north' else z0 + d - deep
                rect = (bx, bz, along, deep)
            else:
                bz = z0 + p0
                bx = x0 if face == 'west' else x0 + w - deep
                rect = (bx, bz, deep, along)
            chk_x, chk_w = (rect[0] + ov, rect[2] - ov) if along_x else (rect[0], rect[2])
            chk_z, chk_d = (rect[1], rect[3]) if along_x else (rect[1] + ov, rect[3] - ov)
            if not free_rect(occ, chk_x, chk_z, chk_w, chk_d, W, Z):
                continue
            ctx['add'](b, name, v, rect, rot, face)
            mark(occ, *rect, tag='building')
            pos = prev_end = p0 + along
            prev_terraced = design in TERRACED
            placed = True
            break
        if not placed:
            pos += 1
            prev_terraced = False


def pack_block(c, occ, rect, front, ctx, report, main_sides):
    x0, z0, w, d = rect
    rows = []
    if front in ('NS',) or (front not in ('EW', 'east', 'west') and w >= d and d >= 44):
        dep = min(36, d // 2)
        rows += [((x0, z0, w, dep), 'north'), ((x0, z0 + d - dep, w, dep), 'south')]
    elif front in ('EW',) or (front in ('east', 'west') and w >= 44 and False):
        dep = min(36, w // 2)
        rows += [((x0, z0, dep, d), 'west'), ((x0 + w - dep, z0, dep, d), 'east')]
    elif front in ('north', 'south'):
        dep = min(36, d)
        rows += [((x0, z0, w, dep), 'north')] if front == 'north' else [((x0, z0 + d - dep, w, dep), 'south')]
        if d - dep >= 24:                                    # a second row facing the other way
            dep2 = min(36, d - dep)
            rows += [((x0, z0 + d - dep2, w, dep2), 'south')] if front == 'north' else [((x0, z0, w, dep2), 'north')]
    elif front in ('east', 'west'):
        dep = min(36, w)
        rows += [((x0 + w - dep, z0, dep, d), 'east')] if front == 'east' else [((x0, z0, dep, d), 'west')]
        if w - dep >= 24:
            dep2 = min(36, w - dep)
            rows += [((x0, z0, dep2, d), 'west')] if front == 'east' else [((x0 + w - dep2, z0, dep2, d), 'east')]
    else:
        rows += [((x0, z0, w, min(36, d)), 'north')]
    any_sides = ctx.get('street_sides', lambda r_: set())(rect)
    for r, face in rows:
        rx, rz, rw, rd = r
        if face not in any_sides:
            # no street on this side: keep a 3-wide footpath in front so the doors open onto it
            if face == 'north':
                path, r = (rx, rz, rw, 3), (rx, rz + 3, rw, rd - 3)
            elif face == 'south':
                path, r = (rx, rz + rd - 3, rw, 3), (rx, rz, rw, rd - 3)
            elif face == 'west':
                path, r = (rx, rz, 3, rd), (rx + 3, rz, rw - 3, rd)
            else:
                path, r = (rx + rw - 3, rz, 3, rd), (rx, rz, rw - 3, rd)
            footpath(c, occ, path, ctx)
        pack_row(c, occ, r, face, face in main_sides, ctx, report)


def footpath(c, occ, rect, ctx):
    x0, z0, w, d = rect
    W, _, Z = c.size
    pv = ctx.get('paving') or ['smooth_stone']
    for x in range(max(0, x0), min(W, x0 + w)):
        for z in range(max(0, z0), min(Z, z0 + d)):
            if (x, z) in occ:
                continue
            c.set(x, 0, z, pv[0])
            occ[(x, z)] = 'path'
            if (x + z) % 13 == 0 and (x - x0 in (0, w - 1) or z - z0 in (0, d - 1)) and c.get(x, 1, z) is None:
                BC.lamp(c, x, z)


def sides_any(rect, streets_m):
    """Sides of a block that touch any street (or a city edge that has one along it)."""
    x0, z0, w, d = rect
    sides = set()
    for (sx_, sz_, sw, sd), ns, kind in streets_m:
        if ns:
            if abs(sx_ + sw - x0) <= 2 and sz_ < z0 + d and sz_ + sd > z0:
                sides.add('west')
            if abs(sx_ - (x0 + w)) <= 2 and sz_ < z0 + d and sz_ + sd > z0:
                sides.add('east')
        else:
            if abs(sz_ + sd - z0) <= 2 and sx_ < x0 + w and sx_ + sw > x0:
                sides.add('north')
            if abs(sz_ - (z0 + d)) <= 2 and sx_ < x0 + w and sx_ + sw > x0:
                sides.add('south')
    return sides


def side_of(rect, streets_m):
    """Which sides of a block touch a main street (for taller fronts)."""
    x0, z0, w, d = rect
    sides = set()
    for (sx, sz, sw, sd), ns, kind in streets_m:
        if kind not in MAIN_KINDS:
            continue
        if ns:
            if abs(sx + sw - x0) <= 2 and sz < z0 + d and sz + sd > z0:
                sides.add('west')
            if abs(sx - (x0 + w)) <= 2 and sz < z0 + d and sz + sd > z0:
                sides.add('east')
        else:
            if abs(sz + sd - z0) <= 2 and sx < x0 + w and sx + sw > x0:
                sides.add('north')
            if abs(sz - (z0 + d)) <= 2 and sx < x0 + w and sx + sw > x0:
                sides.add('south')
    return sides


def real_footprint(s, rw, rd):
    """Landmark footprint from the template hint, the COBBLEVERSE structure, or 3/4 of the plot."""
    m = re.search(r'\((\d+)x(\d+)x(\d+)\)', s.get('template', '') or '')
    rot = (s.get('rotation', 0) // 90) % 2
    if m:
        a, b_ = int(m.group(1)), int(m.group(3))
    elif s['structure'].startswith('cobbleverse:') and cobbleverse_size(s['structure'].split(':')[1]):
        a, b_ = cobbleverse_size(s['structure'].split(':')[1])
    elif s['kind'] in ('pier', 'ship', 'gate', 'overhead', 'kiosk'):
        return rw, rd
    else:
        a, b_ = max(10, round(s['w'] * 0.75)), max(10, round(s['d'] * 0.75))
        rot = 0
    if rot:
        a, b_ = b_, a
    return min(rw, a + 2), min(rd, b_ + 2)


# ------------------------------------------------------------------ one city
def build_city(city, mapping):
    with open(os.path.join(LAYOUTS, city + '.json'), encoding='utf-8') as fh:
        lay = json.load(fh)
    sx, sz = squeezes(lay)
    X, Z = sx.new_size, sz.new_size
    c = Build(X, 80, Z)
    rng = random.Random('dense/' + city)
    roles = g.city_roles(city)
    pal = BC.palette_sets(city)
    style = lay['style']
    regular_max, marks = BC.guide_limits(style)
    lows = [int(a) for a, b_ in re.findall(r'(\d+)\s*-\s*(\d+)', style.get('heights', ''))]
    lo_h = max(8, min(lows) if lows else 10)
    scheme = style.get('kit', {}).get('scheme', 'neutral')
    scheme = scheme if scheme in g.SCHEMES else 'neutral'
    flowers = [b_ for gr in style['palette']['accent'] + style['palette']['main'] for b_ in gr['blocks']
               if any(f in b_ for f in ('tulip', 'peony', 'azalea', 'allium', 'poppy')) and b_ in g.vanilla_ids()] \
        or ['poppy', 'oxeye_daisy', 'cornflower', 'allium']
    greenery = 'little' not in style['street'].get('greenery', '').lower()
    occ = {}
    report = {'city': lay['city'], 'size': [X, None, Z], 'original_size': [lay['footprint']['size'][0], lay['footprint']['size'][2]],
              'guide_regular_max': regular_max, 'landmarks': marks, 'buildings': [], 'specials': [], 'fixes': [],
              'pockets': 0}
    for x in range(X):
        for z in range(Z):
            c.set(x, 0, z, 'grass_block')
    # water, parks, plazas (layout), streets
    for wtr in lay.get('water', []):
        x0, z0, w, d = mrect(wtr, sx, sz)
        for x in range(x0, min(X, x0 + w)):
            for z in range(z0, min(Z, z0 + d)):
                c.set(x, 0, z, 'water', {'level': '0'})
                occ[(x, z)] = 'water'
    pctx = {'rng': rng, 'city': city, 'roles': roles, 'placed': []}
    report['parks'] = []
    def park_rect(x0, z0, w, d, kind, paved=False):
        cells = [(x, z) for x in range(x0, min(X, x0 + w)) for z in range(z0, min(Z, z0 + d))
                 if occ.get((x, z)) not in ('water',)]
        feats = PK.dress_region(c, cells, pctx, paved=paved)
        report['parks'].append({'kind': kind, 'x': x0, 'z': z0, 'w': w, 'd': d, 'features': feats})
        for (x, z) in cells:
            occ[(x, z)] = 'park' if not paved else 'plaza'
    for p in lay.get('parks', []):
        x0, z0, w, d = mrect(p, sx, sz)
        park_rect(x0, z0, w, d, 'layout park')
    for p in lay.get('plazas', []):
        x0, z0, w, d = mrect(p, sx, sz)
        park_rect(x0, z0, w, d, 'layout plaza', paved=True)
    streets_m = []
    for s in lay['streets']:
        ns = street_dir(s) == 'ns'
        rect = mrect(s, sx, sz)
        new = MAIN_W if s['kind'] in MAIN_KINDS else SIDE_W
        x0, z0, w, d = rect
        if ns and w > new:                       # short streets were not cut: narrow them in place
            x0 += (w - new) // 2; w = new
        if not ns and d > new:
            z0 += (d - new) // 2; d = new
        rect = (x0, z0, w, d)
        streets_m.append((rect, ns, s['kind']))
        draw_street(c, rect, ns, s['kind'], roles, rng, greenery, occ, city)
    report['paving'] = SL.PAVING[city]
    report['walks'] = SL.join_streets(c, occ, streets_m, city)        # the open middle of every street

    def add_building(b, name, v, rect, rot, face, bid=None):
        before = BC.check_building(b, pal)
        fixed = BC.conform(b, roles, pal, rng) if before['violations'] else {}
        after = BC.check_building(b, pal) if fixed else before
        while after['bright_pct'] > 10:
            counts = {}
            for cc in BC.exterior_cells(b):
                n = b.b[cc][0]
                if any(w_ in n for w_ in BC.BRIGHT):
                    counts[n] = counts.get(n, 0) + 1
            if not counts:
                break
            top = max(counts, key=counts.get)
            trim = M + ((roles.get('trim') or roles.get('wall') or ['smooth_stone'])[0])
            for pos, (n, p, nbt) in list(b.b.items()):
                if n == top:
                    b.b[pos] = (trim, {}, nbt)
            fixed[top] = trim
            report['fixes'].append('%s: bright %.1f %% -> %s replaced by %s' % (name, after['bright_pct'], top.split(':')[1], trim.split(':')[1]))
            after = BC.check_building(b, pal)
        if fixed:
            report['fixes'].append('%s %s: palette conformance %s' % (bid or 'b%03d' % (len(report['buildings']) + 1), v.base,
                                   ', '.join('%s->%s' % (k.split(':')[1], fixed[k].split(':')[1]) for k in sorted(fixed))))
        ox, oz, w, d = BC.place(c, b, rect, rot * 90, face)
        fh = BC.ROOF_H.get(v.base, 5)
        report['buildings'].append({'id': bid or 'b%03d' % (len(report['buildings']) + 1), 'design': v.base, 'template': name,
                                    'floors': v.floors, 'roof_y': v.floors * fh, 'height': max(p[1] for p in b.b) + 1,
                                    'x': ox, 'z': oz, 'w': w, 'd': d, 'faces': face, 'variant': v.as_dict(),
                                    'check_before': before, 'check_after': after})

    # specials at their real footprint, centred where the layout put the plot
    for s in lay['special']:
        x0, z0, w, d = mrect(s, sx, sz)
        name = s['name']
        kind = 'placeholder'
        face = s.get('faces') or ['north', 'east', 'south', 'west'][(s.get('rotation', 0) // 90) % 4]
        try:
            built = None
            if s['structure'] in ('cobbleregions:pokecenter', 'cobbleregions:pokemart'):
                kind = 'lot'   # the mod puts COBBLEVERSE's Center or Mart here
            elif 'Department Store' in name and city in BC.MART_CITIES:
                floors = max(6, min(10, ((s.get('height_hint') or 56) - 9) // 6))
                v = g.Variant('dept_mart', seed=s['x'] * 1000 + s['z'], floors=floors, palette='city:' + city)
                built, _ = g.build_variant(v)
                BC.conform(built, roles, pal, rng)
                SL.store_front(built, built.floors[0][:4], floors * 6)
                kind = 'dept_mart (%d floors, %d merchants)' % (floors, len(built.entities))
            elif s['kind'] == 'park':
                park_rect(x0, z0, w, d, 'special park: ' + name)
                kind = 'designed park'
            elif s['structure'] == 'lowrise':
                low = name.lower()
                order = (['hotel'] if ('hotel' in low or 'motel' in low) else
                         ['civic'] if ('school' in low or 'institute' in low or 'battle' in low) else
                         ['apartments'] if 'condo' in low else
                         ['cafe', 'shopflat'] if ('cafe' in low or 'restaurant' in low) else
                         ['cafe', 'shopflat'])
                for design in order:
                    for tries in range(12):
                        v = g.sample_variant(design, s['x'] * 31 + s['z'] + tries, max_w=min(36, w), max_d=min(36, d),
                                             scheme=scheme, palette='city:' + city)
                        fh = BC.ROOF_H[design]
                        v.floors = max(g.FLOORS[design][1], min(v.floors, (regular_max - 1) // fh))
                        b, _ = g.build_variant(v)
                        bw_, _, bd_ = g.rotated_size(b, (s.get('rotation', 0) // 90) % 4)
                        if bw_ <= w and bd_ <= d:
                            built, kind = b, 'kit:%s (%d floors)' % (design, v.floors)
                            BC.conform(built, roles, pal, rng)
                            break
                    if built:
                        break
            if built is not None:
                ox, oz, bw_, bd_ = BC.place(c, built, (x0, z0, w, d), s.get('rotation', 0), s.get('faces'))
                mark(occ, max(0, ox - 1), max(0, oz - 1), min(bw_ + 2, X - max(0, ox - 1)), min(bd_ + 2, Z - max(0, oz - 1)), 'special')
                fp = (ox, oz, bw_, bd_)
                if kind.startswith('dept_mart'):
                    SL.forecourt(c, occ, fp, face, roles)
            elif kind in ('designed park', 'lot'):
                fp = (x0, z0, w, d)
                if kind == 'lot':
                    mark(occ, x0, z0, min(w, X - x0), min(d, Z - z0), 'special')
        except Exception as e:
            kind = 'placeholder (error: %s)' % e
        if kind.startswith('placeholder'):
            fw, fd = real_footprint(s, w, d)
            if 'gym' in name.lower() and s['structure'].startswith('cobbleverse:'):
                fw, fd = w, d                    # the gym's whole plot: the mod keeps only its ground (T-03)
            px0 = x0 + (w - fw) // 2
            pz0 = z0 + (d - fd) // 2
            if face == 'north':
                pz0 = z0
            elif face == 'south':
                pz0 = z0 + d - fd
            elif face == 'east':
                px0 = x0 + w - fw
            elif face == 'west':
                px0 = x0
            ss = dict(s, x=px0, z=pz0, w=fw, d=fd)
            BC.placeholder(c, ss, 'yellow' if s['kind'] == 'building' else 'light_blue', roles, pctx)
            kind = kind + ': ' + ss.get('filled_as', 'lawn')
            mark(occ, px0, pz0, min(fw, X - px0), min(fd, Z - pz0), 'special')
            fp = (px0, pz0, fw, fd)
        report['specials'].append({'id': s['id'], 'name': name, 'structure': s['structure'], 'as': kind,
                                   'x': fp[0], 'z': fp[1], 'w': fp[2], 'd': fp[3], 'plot': [x0, z0, w, d]})
    # pack every block
    ctx = {'rng': rng, 'picker': Picker(lay, regular_max, lo_h), 'regular_max': regular_max, 'scheme': scheme,
           'city': city, 'add': add_building, 'paving': roles.get('paving'),
           'street_sides': lambda r_: sides_any(r_, streets_m)}
    for blk in lay['blocks']:
        if blk.get('fill') in ('park', 'plaza', 'none'):
            continue
        rect = mrect(blk, sx, sz)
        pack_block(c, occ, rect, blk.get('front', 'NS'), ctx, report, side_of(rect, streets_m))
    report['street_paths'] = SL.connect_streets(c, occ, city)
    # every free cell becomes a designed pocket
    free = [(x, z) for x in range(X) for z in range(Z) if (x, z) not in occ]
    away = SL.away_from_buildings(occ)
    seen = set()
    for cell in free:
        if cell in seen:
            continue
        comp, stack = [], [cell]
        seen.add(cell)
        while stack:
            p = stack.pop()
            comp.append(p)
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (p[0] + dx, p[1] + dz)
                if 0 <= q[0] < X and 0 <= q[1] < Z and q not in occ and q not in seen:
                    seen.add(q); stack.append(q)
        if len(comp) >= 300:
            for b in report['buildings']:                           # its trails reach the doors that open onto it
                PK.BRIDGE_ENDS.append([p for p in doorsteps(c, b) if p in set(comp)])
            feats = PK.dress_region(c, comp, pctx)
            xs_ = [p[0] for p in comp]; zs_ = [p[1] for p in comp]
            report['parks'].append({'kind': 'pocket park', 'x': min(xs_), 'z': min(zs_), 'w': max(xs_) - min(xs_) + 1,
                                    'd': max(zs_) - min(zs_) + 1, 'cells': len(comp), 'features': feats})
            report['pockets'] += 1
        else:
            pocket(c, comp, roles, rng, flowers, away)
        for p in comp:
            occ[p] = 'park' if len(comp) >= 300 else 'pocket'
    life = random.Random('life/' + city)
    report['life'] = SL.dress_streets(c, streets_m, life, city, flowers)
    laid = sum('court' in p['features'] for p in report['parks']) + sum('court' in s['as'] for s in report['specials'])
    report['courts'] = [list(r) for r in SL.battle_courts(c, occ, random.Random('courts/' + city), COURTS - laid)]
    keepers = SL.market(c, occ, life, max(4, min(12, X * Z // 7000)))
    report['stalls'] = [list(k) for k in keepers]
    report['life'].update(SL.people(c, occ, report['buildings'], keepers, life))
    # no block leaves the generator waterlogged unless it stands beside water (a fountain rim, a pond edge)
    report['waterlogged_cleared'] = dry_waterlogged(c)
    # raised pools (fountain basins) whose rim a later piece cut open get the gap closed
    report['water_sealed'] = seal_water(c)
    # lot fill
    street_cells = sum(1 for v_ in occ.values() if v_ == 'street')
    water_cells = sum(1 for v_ in occ.values() if v_ == 'water')
    land = X * Z - street_cells - water_cells
    built_cells = sum(1 for v_ in occ.values() if v_ in ('building', 'special', 'park', 'plaza'))
    report['fill'] = {'land': land, 'built_or_designed_parks': built_cells, 'pockets': len(free),
                      'pct_buildings_parks': round(100.0 * built_cells / max(1, land), 1),
                      'pct_designed_total': 100.0}
    return c, report


def main(cities=None):
    os.makedirs(OUTDIR, exist_ok=True)
    with open(os.path.join(LAYOUTS, 'kit_mapping.json'), encoding='utf-8') as fh:
        mapping = json.load(fh)
    all_cities = sorted(os.path.splitext(os.path.basename(p))[0] for p in glob.glob(os.path.join(LAYOUTS, '*.json'))
                        if not p.endswith('kit_mapping.json'))
    for city in (cities or all_cities):
        c, rep = build_city(city, mapping)
        path, n, p = c.save(os.path.join(OUTDIR, city + '.nbt'))
        rep['size'][1] = c.size[1]
        rep['blocks'] = n
        rep['entities'] = len(c.entities)
        with open(os.path.join(OUTDIR, city + '_placements.json'), 'w', encoding='utf-8') as fh:
            json.dump(rep, fh, indent=1)
        ph = sum(1 for s in rep['specials'] if s['as'].startswith('placeholder'))
        print('%-10s %dx%dx%d (was %dx%d) buildings=%d specials=%d (placeholders %d) entities=%d fill=%s%% fixes=%d' % (
            city, c.size[0], c.size[1], c.size[2], rep['original_size'][0], rep['original_size'][1],
            len(rep['buildings']), len(rep['specials']), ph, len(c.entities), rep['fill']['pct_buildings_parks'], len(rep['fixes'])))
    BC.write_doc()


if __name__ == '__main__':
    main(sys.argv[1:] or None)
