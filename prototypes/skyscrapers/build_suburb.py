"""Suburb-band mockups: a densified city plus a transition band to the wild.

  cities/suburb_mockup_saffron.nbt   Saffron + 80-block band (big city)
  cities/suburb_mockup_rustboro.nbt  Rustboro + 36-block band (small city)
  (+ _placements.json for each; plans via render_cities.py)

Band, from the city edge outwards:
  1. a 5-wide perimeter lane (1 + 3 + 1) with lamps
  2. low-density homes facing the lane: townhouse rows with fenced gardens and
     hedges; small shops and cafes along the route roads
  3. (big city) a park strip: lawn, paths, trees, benches, a fountain
  4. the outer half: farmland and scattered houses -- fields of different sizes
     and orientations (wheat, carrots, potatoes, beetroot, berry patches) with
     irrigation channels and fences, barns and sheds, the odd farmhouse, detached
     houses set back from the route roads with their own yards, hedgerows and tree
     lines; houses thin out and fields take over towards the edge, which feathers
     into natural grass, flowers, bushes and trees
Route roads run from each layout entry straight out through the band and step
down: asphalt with lines, plain asphalt, cobble / stone brick, gravel, dirt path,
narrowing to route width (3).  Lamps continue (sparser), street trees thin out, a
route signpost stands near the end, and a gatehouse sits beside the road where the
games have one (GATES).  Every building passes the same palette check as the city.

Run:  python build_suburb.py [saffron|rustboro ...]
"""
import json
import math
import os
import random
import sys

import build_cities as BC
import build_cities_dense as DN
import details as D
import gen_skyscrapers as g
import parks as PK
from gen_skyscrapers import Build, M

OUTDIR = BC.OUTDIR
BANDS = {'saffron': 80, 'rustboro': 54}
# gatehouses at city exits in the games (Kanto: Saffron's four gates on Routes 5-8).
# Rustboro (Routes 104, 115, 116) has none in R/S/E or OR/AS, so its band shows none.
GATES = {'saffron': {'Route 5', 'Route 6', 'Route 7', 'Route 8'}, 'rustboro': set()}
SIDE = {'N': (0, -1), 'S': (0, 1), 'W': (-1, 0), 'E': (1, 0)}


class SuburbPicker:
    """Low-rise only: shops and cafes near the route roads, townhouses elsewhere."""
    def __init__(self, near):
        self.near = near

    def target(self, t, main, rng, phase):
        return 100 if self.near(t) else 12

    def designs(self, H, rng):
        if H >= 100:
            return rng.sample(['shopflat', 'cafe', 'shopflat'], 3) + ['townhouses']
        return ['townhouses', 'townhouses', 'shopflat'] if rng.random() < 0.8 else ['shopflat', 'townhouses', 'cafe']


def build(city, band):
    with open(os.path.join(BC.LAYOUTS, 'kit_mapping.json'), encoding='utf-8') as fh:
        mapping = json.load(fh)
    with open(os.path.join(BC.LAYOUTS, city + '.json'), encoding='utf-8') as fh:
        lay = json.load(fh)
    dc, crep = DN.build_city(city, mapping)
    CX, CH, CZ = dc.size
    Mg = band
    X, Z = CX + 2 * Mg, CZ + 2 * Mg
    c = Build(X, 80, Z)
    rng = random.Random('suburb/' + city)
    roles = g.city_roles(city)
    pal = BC.palette_sets(city)
    style = lay['style']
    scheme = style.get('kit', {}).get('scheme', 'neutral')
    scheme = scheme if scheme in g.SCHEMES else 'neutral'
    flowers = ['poppy', 'dandelion', 'oxeye_daisy', 'cornflower', 'azure_bluet', 'allium']
    # the city itself
    for (x, y, z), v in dc.b.items():
        c.b[(x + Mg, y, z + Mg)] = v
    for (x, y, z), nbt in dc.entities:
        c.entities.append(((x + Mg, y, z + Mg), nbt))
    occ = {}
    for x in range(Mg, Mg + CX):
        for z in range(Mg, Mg + CZ):
            occ[(x, z)] = 'city'

    def dist(x, z):
        dx = max(Mg - x, 0, x - (Mg + CX - 1))
        dz = max(Mg - z, 0, z - (Mg + CZ - 1))
        return max(dx, dz)

    report = {'city': lay['city'] + ' + suburb band', 'band': band, 'city_size': [CX, CH, CZ], 'size': [X, None, Z],
              'buildings': [], 'specials': [], 'routes': [], 'fixes': list(crep['fixes'])}
    # city buildings / specials keep their checks, shifted into the mockup frame
    for b in crep['buildings']:
        report['buildings'].append(dict(b, x=b['x'] + Mg, z=b['z'] + Mg))
    for s in crep['specials']:
        report['specials'].append(dict(s, x=s['x'] + Mg, z=s['z'] + Mg))
    lane0, lane1 = 1, 5                                  # perimeter lane distance range
    home0 = lane1 + 1
    home_d = 25 if band >= 60 else 24
    park0 = home0 + home_d + 1
    park1 = park0 + 14 if band >= 60 else park0
    # ---- 1. base: natural grass everywhere in the band, feather vegetation
    for x in range(X):
        for z in range(Z):
            if (x, z) in occ:
                continue
            c.set(x, 0, z, 'grass_block')
    # ---- 2. park strip (big city)
    pctx = {'rng': rng, 'city': city, 'roles': roles, 'placed': []}
    if park1 > park0:
        for side in 'NSWE':
            if side == 'N':
                r = (Mg - park1, Mg - park1, CX + 2 * park1, park1 - park0 + 1)
            elif side == 'S':
                r = (Mg - park1, Mg + CZ + park0 - 1, CX + 2 * park1, park1 - park0 + 1)
            elif side == 'W':
                r = (Mg - park1, Mg - park0 + 1, park1 - park0 + 1, CZ + 2 * park0 - 2)
            else:
                r = (Mg + CX + park0 - 1, Mg - park0 + 1, park1 - park0 + 1, CZ + 2 * park0 - 2)
            x0, z0, w, d = r
            cells = [(x, z) for x in range(x0, x0 + w) for z in range(z0, z0 + d)
                     if 0 <= x < X and 0 <= z < Z and (x, z) not in occ]
            # break the long strip into park lots of 40-70 blocks, each designed differently
            along = 'x' if side in 'NS' else 'z'
            cut, k0 = sorted({p[0] if along == 'x' else p[1] for p in cells}), 0
            while k0 < len(cut):
                k1 = min(len(cut), k0 + rng.randint(40, 70))
                lo_, hi_ = cut[k0], cut[k1 - 1]
                part = [p for p in cells if lo_ <= (p[0] if along == 'x' else p[1]) <= hi_]
                PK.dress_region(c, part, pctx)
                k0 = k1 + 3                     # 3-block lawn gaps between the lots
            DN.mark(occ, x0, z0, w, d, 'park')
    # ---- 3. route roads (computed first so homes keep clear of them)
    sx, sz = DN.squeezes(lay)
    roads = []
    for e in lay.get('entries', []):
        side = e['side']
        sq = sx if side in 'NS' else sz
        a, b_ = sq(e['from']), sq(e['to'])
        w0 = max(5, min(11, b_ - a))
        mid = Mg + (a + b_) // 2
        roads.append((e, side, mid, w0))
    road_cells = set()
    for (e, side, mid, w0) in roads:
        for k in range(0, band + 1):
            t = k / band
            w = int(round(w0 - (w0 - 3) * min(1.0, t / 0.8)))
            for o in range(-(w // 2), w - w // 2):
                for m_ in range(-3, 4):
                    if side in 'NS':
                        x = mid + o + (m_ if abs(o) == w // 2 else 0)
                        z = (Mg - 1 - k) if side == 'N' else (Mg + CZ + k)
                    else:
                        z = mid + o + (m_ if abs(o) == w // 2 else 0)
                        x = (Mg - 1 - k) if side == 'W' else (Mg + CX + k)
                    if 0 <= x < X and 0 <= z < Z:
                        road_cells.add((x, z))
    for cell in road_cells:
        occ.setdefault(cell, 'road_margin')
    gates = {}
    for (e, side, mid, w0) in roads:
        if e['route'] not in GATES.get(city, set()):
            continue
        v = g.Variant('gatehouse', seed=sum(map(ord, e['route'])) * 97, floors=2 if band >= 60 else 1,
                      palette='city:' + city)
        b, name = g.build_variant(v)
        gw, _, gd = b.size
        k0 = lane1 + 3
        if side in 'NS':
            gx = mid - w0 // 2 - 4 - gd                      # west of the road, door facing east
            gz = (Mg - 1 - k0 - gw) if side == 'N' else (Mg + CZ + k0)
            rect, face, rotd = (gx, gz, gd, gw), 'east', 90
        else:
            gz = mid - w0 // 2 - 4 - gd                      # north of the road, door facing south
            gx = (Mg - 1 - k0 - gw) if side == 'W' else (Mg + CX + k0)
            rect, face, rotd = (gx, gz, gw, gd), 'south', 180
        gates[e['route']] = (v, b, name, rect, face, rotd)
        DN.mark(occ, rect[0] - 1, rect[1] - 1, rect[2] + 2, rect[3] + 2, 'gate')
    # ---- 4. perimeter lane
    for x in range(X):
        for z in range(Z):
            d = dist(x, z)
            if lane0 <= d <= lane1 and (x, z) not in occ:
                c.set(x, 0, z, 'gray_concrete' if 2 <= d <= 4 else (roles.get('paving') or ['smooth_stone'])[0])
                for y in (1, 2, 3, 4):
                    c.b.pop((x, y, z), None)
                occ[(x, z)] = 'lane'
                if d == lane1 and (x + z) % 14 == 0:
                    BC.lamp(c, x, z)
    # ---- 5. homes facing the lane
    def near_road(t, sides):
        return any(abs(t - mid) < 28 for (_, sd, mid, _) in roads if sd in sides)

    def add(b, name, v, rect, rot, face):
        before = BC.check_building(b, pal)
        fixed = BC.conform(b, roles, pal, rng) if before['violations'] else {}
        after = BC.check_building(b, pal) if fixed else before
        ox, oz, w, d = BC.place(c, b, rect, rot * 90, face)
        for x in range(ox, ox + w):
            for z in range(oz, oz + d):
                occ[(x, z)] = 'building'
        report['buildings'].append({'id': 's%02d' % (len(report['buildings']) + 1), 'design': v.base, 'template': name,
                                    'floors': v.floors, 'roof_y': v.floors * BC.ROOF_H.get(v.base, 4),
                                    'height': max(p[1] for p in b.b) + 1, 'x': ox, 'z': oz, 'w': w, 'd': d,
                                    'faces': face, 'variant': v.as_dict(), 'zone': 'suburb',
                                    'check_before': before, 'check_after': after})
    # rows: N row faces south (towards the city), etc.
    hz0, hz1 = Mg - lane1 - home_d, Mg - lane1           # z range of the north row
    rows = [((Mg - lane1 - home_d, hz0, CX + 2 * (lane1 + home_d), home_d), 'south', 'x'),
            ((Mg - lane1 - home_d, Mg + CZ + lane1, CX + 2 * (lane1 + home_d), home_d), 'north', 'x'),
            ((Mg - lane1 - home_d, Mg - lane1, home_d, CZ + 2 * lane1), 'east', 'z'),
            ((Mg + CX + lane1, Mg - lane1, home_d, CZ + 2 * lane1), 'west', 'z')]
    for rect, face, axis in rows:
        ctx = {'rng': rng, 'regular_max': 80, 'scheme': scheme, 'city': city, 'add': add,
               'picker': SuburbPicker(lambda t, sides=('NS' if axis == 'x' else 'WE'): near_road(t, sides))}
        # the road positions are measured along the row axis
        DN.pack_row(c, occ, rect, face, False, ctx, report)
    # ---- 6. gardens and hedges for the rest of the home zone
    for x in range(X):
        for z in range(Z):
            d = dist(x, z)
            if home0 <= d < park0 and (x, z) not in occ:
                c.set(x, 0, z, 'grass_block')
                if (x % 9 == 0 or z % 9 == 0) and c.get(x, 1, z) is None and (x, z) not in road_cells:
                    c.set(x, 1, z, 'azalea_leaves', D.LEAF)                       # hedges
                elif (x % 9, z % 9) == (4, 4) and (x, z) not in road_cells:
                    BC.tree(c, x, z, rng.choice(['oak', 'birch', 'cherry']))
                elif rng.random() < 0.08 and c.get(x, 1, z) is None:
                    c.set(x, 1, z, rng.choice(flowers))
                occ[(x, z)] = 'garden'
    # ---- 6b. outer half: farms, barns, sheds, farmhouses and detached houses
    farm_zone(c, occ, road_cells, roads, dist, park1, band, X, Z, rng, report, city, scheme, roles, pal, flowers)
    # ---- 6c. natural feather on whatever is still free
    for x in range(X):
        for z in range(Z):
            if (x, z) in occ or (x, z) in road_cells:
                continue
            d = dist(x, z)
            if d <= park1:
                continue
            t = (d - park1) / max(1, band - park1)
            r = rng.random()
            if r < 0.006 + 0.03 * t and 2 < x < X - 3 and 2 < z < Z - 3 and c.get(x, 1, z) is None:
                BC.tree(c, x, z, rng.choice(['oak', 'oak', 'birch']))
            elif r < 0.03 + 0.03 * t and c.get(x, 1, z) is None:
                c.set(x, 1, z, 'oak_leaves', D.LEAF)
            elif r < 0.07 and c.get(x, 1, z) is None:
                c.set(x, 1, z, rng.choice(flowers))
            elif r < 0.25 + 0.2 * t and c.get(x, 1, z) is None:
                c.set(x, 1, z, 'short_grass')
    # ---- 7. draw the route roads, lamps, trees, signposts, gatehouses
    for (e, side, mid, w0) in roads:
        info = {'route': e['route'], 'side': side, 'gatehouse': None}
        dirx, dirz = SIDE[side]
        for k in range(0, band):
            t = k / band
            w = int(round(w0 - (w0 - 3) * min(1.0, t / 0.8)))
            for o in range(-(w // 2), w - w // 2):
                if side in 'NS':
                    x, z = mid + o, (Mg - 1 - k) if side == 'N' else (Mg + CZ + k)
                else:
                    x, z = (Mg - 1 - k) if side == 'W' else (Mg + CX + k), mid + o
                if not (0 <= x < X and 0 <= z < Z):
                    continue
                if t < 0.2:
                    blk = 'white_concrete' if (o == 0 and k % 6 < 3 and w >= 5) else 'gray_concrete'
                elif t < 0.4:
                    blk = 'gray_concrete'
                elif t < 0.6:
                    blk = 'stone_bricks' if rng.random() < 0.6 else 'cobblestone'
                elif t < 0.8:
                    blk = 'gravel'
                else:
                    blk = 'dirt_path' if rng.random() < 0.85 or abs(o) < w // 2 else 'coarse_dirt'
                    if t > 0.96 and rng.random() < 0.3:
                        blk = 'grass_block'                                  # fades out, no hard end
                c.set(x, 0, z, blk)
                for y in range(1, 6):
                    if (x, y, z) in c.b and 'leaves' not in c.b[(x, y, z)][0]:
                        c.b.pop((x, y, z))
                    elif (x, y, z) in c.b:
                        c.b.pop((x, y, z))
            # lamps (sparser outwards), thinning street trees
            step = 12 if t < 0.7 else 20
            off = w // 2 + 1
            if k % step == 6 and t < 0.95:
                lx, lz = (mid + off, (Mg - 1 - k) if side == 'N' else (Mg + CZ + k)) if side in 'NS' else \
                    ((Mg - 1 - k) if side == 'W' else (Mg + CX + k), mid + off)
                if 0 <= lx < X and 0 <= lz < Z and c.get(lx, 1, lz) is None:
                    BC.lamp(c, lx, lz)
            if k % 8 == 2 and rng.random() < max(0.0, 0.7 - t):
                tx, tz = (mid - off - 1, (Mg - 1 - k) if side == 'N' else (Mg + CZ + k)) if side in 'NS' else \
                    ((Mg - 1 - k) if side == 'W' else (Mg + CX + k), mid - off - 1)
                if 2 <= tx < X - 2 and 2 <= tz < Z - 2 and c.get(tx, 1, tz) is None and occ.get((tx, tz)) not in ('building',):
                    BC.tree(c, tx, tz)
        # signpost near the outer end
        k = int(band * 0.86)
        off = w0 // 2 + 2
        px, pz = (mid - 3, (Mg - 1 - k) if side == 'N' else (Mg + CZ + k)) if side in 'NS' else \
            ((Mg - 1 - k) if side == 'W' else (Mg + CX + k), mid - 3)
        if 0 <= px < X and 0 <= pz < Z:
            for y in (1, 2):
                c.set(px, y, pz, 'spruce_fence')
            rot = {'N': '8', 'S': '0', 'W': '4', 'E': '12'}[side]       # readable when walking into the city
            c.set(px, 3, pz, 'oak_sign', {'rotation': rot, 'waterlogged': 'false'},
                  nbt=BC.sign_nbt([e['route'], '', lay['city'] + ' City', '<- this way']))
        # gatehouse beside the road, door facing it
        if e['route'] in gates:
            v, b, name, rect, face, rotd = gates[e['route']]
            before = BC.check_building(b, pal)
            fixed = BC.conform(b, roles, pal, rng) if before['violations'] else {}
            after = BC.check_building(b, pal)
            for x in range(rect[0], rect[0] + rect[2]):
                for z in range(rect[1], rect[1] + rect[3]):
                    c.set(x, 0, z, 'grass_block')
                    for y in range(1, 8):
                        c.b.pop((x, y, z), None)
            ox, oz, w, d = BC.place(c, b, rect, rotd, face)
            for x in range(rect[0] - 1, rect[0] + rect[2] + 1):           # path from the door to the road
                pass
            info['gatehouse'] = [ox, oz, w, d]
            report['buildings'].append({'id': 'gate-' + e['route'].replace(' ', ''), 'design': 'gatehouse',
                                        'template': name, 'floors': v.floors, 'roof_y': v.floors * 4,
                                        'height': max(p[1] for p in b.b) + 1, 'x': ox, 'z': oz, 'w': w, 'd': d,
                                        'faces': face, 'variant': v.as_dict(), 'zone': 'gate',
                                        'check_before': before, 'check_after': after})
        report['routes'].append(info)
    return c, report


CROPS = [('wheat', {'age': '7'}), ('carrots', {'age': '7'}), ('potatoes', {'age': '7'}), ('beetroots', {'age': '3'})]


def field(c, rect, rng, along_x):
    """Fenced field: farmland rows with one crop (or a berry patch), irrigation
    channels every 5th row, a gate in the fence."""
    x0, z0, w, d = rect
    berry = rng.random() < 0.15
    crop, props = rng.choice(CROPS)
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            for y in range(1, 6):
                c.b.pop((x, y, z), None)
            if edge:
                c.set(x, 0, z, 'grass_block')
                c.set(x, 1, z, 'oak_fence')
                continue
            row = (z - z0) if along_x else (x - x0)
            if berry:
                c.set(x, 0, z, 'grass_block')
                if rng.random() < 0.7:
                    c.set(x, 1, z, 'sweet_berry_bush', {'age': '3'})
            elif row % 5 == 3:
                c.set(x, 0, z, 'water', {'level': '0'})              # irrigation channel
            else:
                c.set(x, 0, z, 'farmland', {'moisture': '7'})
                c.set(x, 1, z, crop, props)
    gx, gz = (x0 + w // 2, z0) if rng.random() < 0.5 else (x0, z0 + d // 2)
    c.set(gx, 1, gz, 'oak_fence_gate', {'facing': 'north' if gz == z0 else 'west', 'in_wall': 'false',
                                         'open': 'false', 'powered': 'false'})


def hedgerow(c, cells, rng):
    for k, (x, z) in enumerate(cells):
        if c.get(x, 1, z) is not None:
            continue
        if rng.random() < 0.12 and c.inb(x, 6, z):
            BC.tree(c, x, z, rng.choice(['oak', 'oak', 'birch']))
        elif rng.random() < 0.85:
            c.set(x, 1, z, rng.choice(['oak_leaves', 'azalea_leaves', 'oak_leaves']), D.LEAF)


def farm_zone(c, occ, road_cells, roads, dist, zone0, band, X, Z, rng, report, city, scheme, roles, pal, flowers):
    """Irregular farms and scattered houses in the outer half of the band: houses
    nearer the city and along the roads, fields taking over towards the edge."""
    def free(x0, z0, w, d, margin):
        if x0 - margin < 0 or z0 - margin < 0 or x0 + w + margin > X or z0 + d + margin > Z:
            return False
        for x in range(x0 - margin, x0 + w + margin):
            for z in range(z0 - margin, z0 + d + margin):
                if (x, z) in occ or (x, z) in road_cells or dist(x, z) <= zone0:
                    return False
        return True

    def add_building(design, x0, z0, rot, seed):
        v = g.sample_variant(design, seed, scheme=scheme, palette='city:' + city)
        b, name = g.build_variant(v)
        before = BC.check_building(b, pal)
        if before['violations']:
            BC.conform(b, roles, pal, rng)
        after = BC.check_building(b, pal)
        w, _, d = g.rotated_size(b, rot)
        if not free(x0, z0, w, d, 2):
            return None
        face = ['north', 'east', 'south', 'west'][rot]
        ox, oz, w, d = BC.place(c, b, (x0, z0, w, d), rot * 90, face)
        DN.mark(occ, ox, oz, w, d, 'building')
        report['buildings'].append({'id': 'r%03d' % (len(report['buildings']) + 1), 'design': design, 'template': name,
                                    'floors': v.floors, 'roof_y': v.floors * BC.ROOF_H.get(design, 4),
                                    'height': max(p[1] for p in b.b) + 1, 'x': ox, 'z': oz, 'w': w, 'd': d,
                                    'faces': face, 'variant': v.as_dict(), 'zone': 'rural',
                                    'check_before': before, 'check_after': after})
        return (ox, oz, w, d)

    def road_dist(x, z):
        best, face = 999, None
        for (_, side, mid, _) in roads:
            if side in 'NS':
                dd = abs(x - mid)
                if dd < best:
                    best, face = dd, ('west' if x > mid else 'east')
            else:
                dd = abs(z - mid)
                if dd < best:
                    best, face = dd, ('north' if z > mid else 'south')
        return best, face
    span = band - zone0
    fields = 0
    for attempt in range(2600):
        x, z = rng.randrange(X), rng.randrange(Z)
        d = dist(x, z)
        if d <= zone0 + 1:
            continue
        t = (d - zone0) / span                       # 0 inner .. 1 outer edge
        rd, rface = road_dist(x, z)
        r = rng.random()
        if r < 0.55 * (1 - t) + (0.25 if rd < 26 else 0):
            # detached house (farmhouse when far out), set back >= 6 from a route road and facing it
            if rd < 6:
                continue
            rot = {'north': 0, 'east': 1, 'south': 2, 'west': 3}[rface] if rd < 30 else rng.randrange(4)
            add_building('house', x, z, rot, rng.randrange(1, 10 ** 6))
        elif r < 0.9:
            w, dd = rng.randint(8, 22), rng.randint(7, 18)
            if t < 0.25:
                w, dd = w // 2 + 5, dd // 2 + 5             # small plots close to the houses
            if not free(x, z, w, dd, 2):
                continue
            field(c, (x, z, w, dd), rng, rng.random() < 0.5)
            DN.mark(occ, x, z, w, dd, 'field')
            fields += 1
            # hedgerow / tree line on one or two sides
            sides = rng.sample(['n', 's', 'w', 'e'], rng.randint(1, 2))
            cells = []
            for sd in sides:
                if sd == 'n':
                    cells += [(xx, z - 1) for xx in range(x - 1, x + w + 1)]
                elif sd == 's':
                    cells += [(xx, z + dd) for xx in range(x - 1, x + w + 1)]
                elif sd == 'w':
                    cells += [(x - 1, zz) for zz in range(z, z + dd)]
                else:
                    cells += [(x + w, zz) for zz in range(z, z + dd)]
            cells = [cl for cl in cells if 0 <= cl[0] < X and 0 <= cl[1] < Z and cl not in occ and cl not in road_cells]
            hedgerow(c, cells, rng)
            for cl in cells:
                occ[cl] = 'hedge'
            # a barn or a shed next to some fields
            if rng.random() < 0.35:
                design = 'barn' if (w * dd > 180 and rng.random() < 0.6) else 'shed'
                bx = x + w + 2 if rng.random() < 0.5 else x - (16 if design == 'barn' else 9)
                add_building(design, bx, z, rng.randrange(4), rng.randrange(1, 10 ** 6))
    report['fields'] = fields


def walk_check(path, rep):
    import validate
    from nbt_io import read_file
    r = read_file(path)
    names = [p['Name'] for p in r['palette']]
    grid = {tuple(b['pos']): names[b['state']] for b in r['blocks'] if b['pos'][1] <= 1}
    X, _, Z = r['size']
    start = None
    for x in range(X):
        z = Z // 2
        if grid.get((x, 0, z)) == 'minecraft:gray_concrete' and (x, 1, z) not in grid:
            start = (x, 1, z)
            break
    reach = validate.walk(r, start=start)
    top = {}
    for (x, y, z) in reach:
        top[(x, z)] = max(top.get((x, z), 0), y)
    ok, fails = 0, []
    for b in rep['buildings']:
        if b.get('zone') not in ('suburb', 'gate', 'rural'):
            continue
        need = b['roof_y'] + 1 if b['design'] not in ('townhouses', 'gatehouse', 'house', 'barn', 'shed') else 1
        best = max([top.get((x, z), 0) for x in range(b['x'], b['x'] + b['w']) for z in range(b['z'], b['z'] + b['d'])] or [0])
        ok += best >= need
        if best < need:
            fails.append(b['id'])
    return ok, fails


def main(cities=None):
    for city in (cities or list(BANDS)):
        c, rep = build(city, BANDS[city])
        name = 'suburb_mockup_%s' % city
        path, n, p = c.save(os.path.join(OUTDIR, name + '.nbt'))
        rep['size'][1] = c.size[1]
        rep['blocks'] = n
        with open(os.path.join(OUTDIR, name + '_placements.json'), 'w', encoding='utf-8') as fh:
            json.dump(rep, fh, indent=1)
        sub = [b for b in rep['buildings'] if b.get('zone') in ('suburb', 'gate', 'rural')]
        viol = sum(sum(b['check_after']['violations'].values()) for b in sub)
        ok, fails = walk_check(path, rep)
        rep['walk'] = {'reached': ok, 'of': len(sub), 'fails': fails}
        with open(os.path.join(OUTDIR, name + '_placements.json'), 'w', encoding='utf-8') as fh:
            json.dump(rep, fh, indent=1)
        print('%s: %dx%dx%d (city %dx%d, band %d) suburb buildings=%d rural buildings=%d fields=%d gatehouses=%d palette violations after=%d walk %d/%d %s' % (
            name, c.size[0], c.size[1], c.size[2], rep['city_size'][0], rep['city_size'][2], BANDS[city],
            sum(1 for b in sub if b['zone'] == 'suburb'), sum(1 for b in sub if b['zone'] == 'rural'), rep.get('fields', 0),
            sum(1 for b in sub if b['zone'] == 'gate'), viol, ok, len(sub), fails))


if __name__ == '__main__':
    main(sys.argv[1:] or None)
