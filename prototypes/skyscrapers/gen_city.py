"""Demo downtown built from seeded variants of the five skyscraper designs.

Writes, next to this file:
  city_demo.nbt          one structure template (DataVersion 3955), 260 x <=80 x 260,
                         base layer at y = 0, street level y = 1
  city_demo_layout.json  every building: id, base, scheme, variant seed + resolved knobs,
                         position, rotation, mirror, template size; plus plaza / parks / streets
  variant_settings.json  the variant parameter space and colour schemes (from gen_skyscrapers)

The central square uses the real Cobblemon Cities & Structures (MIT) Pokemon
Center and Poke Mart templates, read from the pack's CCS jar (NPC entities and
jigsaws are left out).  Nothing here loads into a world.  Run:  python gen_city.py
"""
import json
import math
import os
import random
import zipfile

import details as D
import gen_skyscrapers as g
from gen_skyscrapers import Build, M, CF, stair, slab
from nbt_io import Byte, List, TAG_STRING, read_bytes
COBBLEVERSE_SERVER = os.environ.get('COBBLEVERSE_SERVER', '')  # a COBBLEVERSE server folder (mods/, datapacks/, versions/); see docs/guides/structures.md

OUT = os.path.dirname(os.path.abspath(__file__))
CCS_JAR = os.path.join(COBBLEVERSE_SERVER, 'mods', 'Cobblemon Cities & Structures-1.0.19.jar')
CITY_SEED = 2026

N = 3                 # 3 x 3 city blocks, the middle one is the plaza
BLOCK = 72            # block edge (two 36-wide lots per side)
LOT = 36
CORR = 11             # sidewalk 2 + road 7 + sidewalk 2
ROAD = range(2, 9)    # road offsets inside a corridor
SIZE = N * BLOCK + (N + 1) * CORR          # 260

LEAF = D.LEAF
POST = D.WALLPOST
NS_NAMES = ['Sprout Ave', 'Prism Ave', 'Radio Ave', 'Liberty Ave']     # N-S streets, west -> east
EW_NAMES = ['Cherry St', 'Center St', 'Magnet St', 'Harbor St']        # E-W streets, north -> south


def corridor_off(v):
    """Offset inside a street corridor (0..10) or None if v lies inside a block."""
    o = v % (BLOCK + CORR)
    return o if o < CORR else None


def block_start(j):
    return CORR + j * (BLOCK + CORR)


def district(bi, bj):
    """Downtown blocks around the square use the cool scheme, corner quarters the warm one."""
    return 'cool' if (bi == 1 or bj == 1) else 'warm'


# --------------------------------------------------------------- ground + streets
def base_layer(c):
    for x in range(SIZE):
        ox = corridor_off(x)
        for z in range(SIZE):
            oz = corridor_off(z)
            if ox is None and oz is None:
                c.set(x, 0, z, 'grass_block')
                continue
            road = (ox is not None and ox in ROAD) or (oz is not None and oz in ROAD)
            if road:
                c.set(x, 0, z, 'gray_concrete')
            else:
                curb = (ox is not None and ox in (1, 9)) or (oz is not None and oz in (1, 9))
                c.set(x, 0, z, 'polished_andesite' if curb else 'smooth_stone')


def markings(c):
    for i in range(N + 1):
        a0 = i * (BLOCK + CORR)
        for j in range(N):
            s0, s1 = block_start(j), block_start(j) + BLOCK - 1
            for t in range(s0, s1 + 1):
                if (t - s0) % 6 < 3 and s0 + 5 <= t <= s1 - 5:
                    c.set(a0 + 5, 0, t, 'white_concrete')
                    c.set(t, 0, a0 + 5, 'white_concrete')
            for t in list(range(s0, s0 + 3)) + list(range(s1 - 2, s1 + 1)):
                for o in ROAD:
                    blk = 'white_concrete' if o % 2 == 0 else 'gray_concrete'
                    c.set(a0 + o, 0, t, blk)
                    c.set(t, 0, a0 + o, blk)
            # stop lines
            for o in ROAD:
                c.set(a0 + o, 0, s0 + 3, 'white_concrete') if o < 5 else None
                c.set(a0 + o, 0, s1 - 3, 'white_concrete') if o > 5 else None
                c.set(s0 + 3, 0, a0 + o, 'white_concrete') if o > 5 else None
                c.set(s1 - 3, 0, a0 + o, 'white_concrete') if o < 5 else None


def lamp(c, x, z, y0=1):
    for y in (y0, y0 + 1, y0 + 2):
        c.set(x, y, z, 'polished_blackstone_wall', POST)
    c.set(x, y0 + 3, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})


def street_tree(c, x, z, rng, planter='moss_block', y0=1):
    c.set(x, y0 - 1, z, planter)
    for y in (y0, y0 + 1, y0 + 2):
        c.set(x, y, z, 'oak_log', {'axis': 'y'})
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx, dz) != (0, 0):
                c.set(x + dx, y0 + 2, z + dz, 'oak_leaves', LEAF)
            c.set(x + dx, y0 + 3, z + dz, 'oak_leaves', LEAF)
    c.set(x, y0 + 4, z, 'oak_leaves', LEAF)


def sign_nbt(front, back):
    def side(text):
        return {'has_glowing_text': Byte(0), 'color': 'black',
                'messages': List(TAG_STRING, ['""', json.dumps(text), '""', '""'])}
    return {'id': 'minecraft:sign', 'is_waxed': Byte(1), 'front_text': side(front), 'back_text': side(back)}


def street_sign(c, x, z, ew, ns):
    """Post with a two-sided name sign (front faces south = the E-W street name)."""
    c.set(x, 1, z, 'polished_blackstone_wall', POST)
    c.set(x, 2, z, 'polished_blackstone_wall', POST)
    c.set(x, 3, z, 'dark_oak_sign', {'rotation': '0', 'waterlogged': 'false'}, nbt=sign_nbt(ew, ns))


def bus_stop(c, x, z, along_x, toward):
    """3-seat shelter on the sidewalk: bench facing the road, glass back and ends, slab roof, stop sign."""
    dx, dz = (1, 0) if along_x else (0, 1)
    cells = [(x + dx * i, z + dz * i) for i in range(-1, 4)]       # back row, 5 long
    run = D.DIRS[D.CCWD[toward]]                                     # bench pieces run left -> right this way
    start = (x, z) if run == (dx, dz) else (x + 2 * dx, z + 2 * dz)
    for i, s in enumerate(('left', 'middle', 'right')):
        c.set(start[0] + run[0] * i, 1, start[1] + run[1] * i, D.HC + 'bench',
              {'facing': toward, 'shape': s, 'waterlogged': 'false'})
    fwd = D.DIRS[toward]                                             # towards the road
    for (cx, cz) in cells:
        c.set(cx, 3, cz, 'smooth_stone_slab', slab('bottom'))
        c.set(cx + fwd[0], 3, cz + fwd[1], 'smooth_stone_slab', slab('bottom'))
    for (cx, cz) in (cells[0], cells[-1]):
        c.set(cx, 1, cz, 'light_gray_stained_glass_pane'); c.set(cx, 2, cz, 'light_gray_stained_glass_pane')
    for (cx, cz) in cells[1:-1]:
        c.set(cx, 2, cz, 'light_gray_stained_glass_pane')
    px, pz = cells[-1][0] + dx + fwd[0], cells[-1][1] + dz + fwd[1]
    c.set(px, 1, pz, 'polished_blackstone_wall', POST); c.set(px, 2, pz, 'polished_blackstone_wall', POST)
    c.set(px, 3, pz, D.CM + 'blue_plaque', {'face': 'floor', 'facing': toward, 'waterlogged': 'false'})


CAR_COLOURS = ['white_concrete', 'white_concrete', 'light_gray_concrete', 'gray_concrete', 'black_concrete',
               'smooth_quartz', 'blue_terracotta', 'red_concrete', 'light_blue_concrete']


def car(c, x, z, along_x, colour):
    """4 x 2 parked car: body, glass cabin, carpet roof, black bumpers."""
    carpet = {'white_concrete': 'white', 'light_gray_concrete': 'light_gray', 'gray_concrete': 'gray',
              'black_concrete': 'black', 'smooth_quartz': 'white', 'blue_terracotta': 'blue',
              'red_concrete': 'red', 'light_blue_concrete': 'light_blue'}[colour]
    for i in range(4):
        for j in range(2):
            px, pz = (x + i, z + j) if along_x else (x + j, z + i)
            c.set(px, 1, pz, colour)
            if i in (1, 2):
                c.set(px, 2, pz, 'black_stained_glass' if i == 1 else 'gray_stained_glass')
                c.set(px, 3, pz, carpet + '_carpet')
            else:
                c.set(px, 2, pz, 'polished_blackstone_slab' if i == 0 else 'smooth_stone_slab', slab('bottom'))


def street_furniture(c, entrances, rng, layout):
    """Lamps, trees, bus stops, bollards, street signs and parked cars."""
    def near_entrance(x, z, r=3):
        return any(abs(x - ex) <= r and abs(z - ez) <= r for ex, ez in entrances)
    stops, cars = [], 0
    for i in range(N + 1):
        a0 = i * (BLOCK + CORR)
        for j in range(N):
            s0, s1 = block_start(j), block_start(j) + BLOCK - 1
            # bollards at the crossings
            for t in (s0 + 3, s1 - 3):
                for side in (1, 9):
                    for (x, z) in ((a0 + side, t), (t, a0 + side)):
                        if c.get(x, 1, z) is None:
                            c.set(x, 1, z, 'andesite_wall', POST)
            # one bus stop on every inner E-W street segment, alternating side
            if 0 < i < N:
                side = 0 if (i + j) % 2 else 10
                toward = 'south' if side == 0 else 'north'
                for t in range(s0 + 14, s1 - 14, 3):
                    z = a0 + side
                    if not near_entrance(t + 1, z, 6):
                        bus_stop(c, t, z, True, toward)
                        stops.append((t, z))
                        break
            for k, t in enumerate(range(s0 + 5, s0 + BLOCK - 4, 12)):
                for side in (1, 9):
                    for (x, z) in ((a0 + side, t), (t, a0 + side)):
                        if not near_entrance(x, z) and c.get(x, 1, z) is None and c.get(x, 3, z) is None:
                            lamp(c, x, z)
                    tt = t + 6
                    if tt < s0 + BLOCK - 5 and (k + side + i + j) % 2 == 0:
                        for (x, z) in ((a0 + side, tt), (tt, a0 + side)):
                            if not near_entrance(x, z) and c.get(x, 1, z) is None and c.get(x, 3, z) is None:
                                street_tree(c, x, z, rng)
            # parked cars in the kerb lanes (offsets 2-3 and 7-8)
            for lane in (2, 7):
                t = s0 + 7
                while t < s1 - 10:
                    if rng.random() < 0.15:
                        for (along_x, x, z) in ((False, a0 + lane, t), (True, t, a0 + lane)):
                            near_stop = any(abs(x - sx) < 8 and abs(z - sz) < 8 for sx, sz in stops)
                            if not near_stop:
                                car(c, x, z, along_x, rng.choice(CAR_COLOURS))
                                cars += 1
                        t += 6
                    else:
                        t += 3
    # street-name signs on one corner of every intersection
    for i in range(N + 1):
        for j in range(N + 1):
            x, z = i * (BLOCK + CORR) + 10, j * (BLOCK + CORR) + 10
            if x < SIZE and z < SIZE:
                street_sign(c, x, z, EW_NAMES[j], NS_NAMES[i])
    layout['streets'] = {'ns': NS_NAMES, 'ew': EW_NAMES, 'bus_stops': len(stops), 'parked_cars': cars}


# --------------------------------------------------------------- plaza
def ccs_template(member):
    """Read a CCS template into a Build (jigsaws resolved, entities dropped)."""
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


def paste(c, b, ox, oz, rot, oy=0):
    for (x, y, z), n, pr, nbt in g.transformed(b, rot, False):
        if y + oy == 0 and n == M + 'air':
            continue
        c.b[(ox + x, y + oy, oz + z)] = (n, pr, nbt)


def planter(c, x0, z0, w, d, y, rng, tree=False):
    """Raised stone-brick planter (rim at y) with grass, shrubs, flowers or a tree."""
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            rim = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            c.set(x, y, z, 'stone_bricks' if rim else 'grass_block')
            if not rim and not tree:
                c.set(x, y + 1, z, rng.choice(['azalea', 'flowering_azalea', 'poppy', 'oxeye_daisy', 'allium',
                                               'cornflower', 'short_grass']))
    if tree:
        street_tree(c, x0 + w // 2, z0 + d // 2, rng, planter='grass_block', y0=y + 1)
        c.set(x0 + w // 2, y + 4, z0 + d // 2, 'oak_log', {'axis': 'y'})
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if abs(dx) + abs(dz) <= 3 and c.get(x0 + w // 2 + dx, y + 4, z0 + d // 2 + dz) is None:
                    c.set(x0 + w // 2 + dx, y + 4, z0 + d // 2 + dz, 'oak_leaves', LEAF)


def plaza(c, rng):
    p0 = block_start(1)
    p1 = p0 + BLOCK - 1
    mid = p0 + BLOCK // 2
    # ---- paving: stone-brick border, banded andesite / smooth stone field
    for x in range(p0, p1 + 1):
        for z in range(p0, p1 + 1):
            ring = min(x - p0, p1 - x, z - p0, p1 - z)
            if ring < 2:
                c.set(x, 0, z, 'stone_bricks')
            elif ring == 2:
                c.set(x, 0, z, 'polished_andesite')
            else:
                c.set(x, 0, z, 'smooth_stone' if ((x - p0) // 4 + (z - p0) // 4) % 2 else 'polished_andesite')
    # ---- north frontage: CCS Pokemon Center + Poke Mart facing the square
    pc = ccs_template('data/ccs/structure/pokecenter.nbt')
    mart = ccs_template('data/ccs/structure/houses/2x2/pokemart.nbt')
    pcw, _, pcd = g.rotated_size(pc, 2)
    mw, _, md = g.rotated_size(mart, 2)
    pc_x, pc_z = p0 + 5, p0 + 4
    mart_x, mart_z = p1 - 4 - mw, p0 + 2
    paste(c, pc, pc_x, pc_z, 2)
    paste(c, mart, mart_x, mart_z, 2)
    # ---- raised square: outer platform (top y=1) with steps, inner terrace (top y=2)
    fx, fz = mid, mid + 10                       # fountain centre
    ox0, ox1, oz0, oz1 = fx - 18, fx + 17, fz - 15, fz + 17
    ix0, ix1, iz0, iz1 = fx - 9, fx + 9, fz - 9, fz + 9
    for x in range(ox0, ox1 + 1):
        for z in range(oz0, oz1 + 1):
            inner = ix0 <= x <= ix1 and iz0 <= z <= iz1
            r = math.hypot(x - fx, z - fz)
            pat = 'polished_diorite' if int(r) % 4 == 0 else ('smooth_stone' if int(r) % 2 else 'polished_andesite')
            edge = x in (ox0, ox1) or z in (oz0, oz1)
            c.set(x, 1, z, 'stone_bricks' if edge else pat)
            if inner:
                iedge = x in (ix0, ix1) or z in (iz0, iz1)
                c.set(x, 2, z, 'quartz_bricks' if iedge else pat)
    # steps: 9-wide runs on all four sides of both levels
    for k in range(-4, 5):
        c.set(fx + k, 1, oz0 - 1, 'stone_brick_stairs', stair('south')); c.set(fx + k, 1, oz1 + 1, 'stone_brick_stairs', stair('north'))
        c.set(ox0 - 1, 1, fz + k, 'stone_brick_stairs', stair('east')); c.set(ox1 + 1, 1, fz + k, 'stone_brick_stairs', stair('west'))
    for k in range(-2, 3):
        c.set(fx + k, 2, iz0 - 1, 'quartz_stairs', stair('south')); c.set(fx + k, 2, iz1 + 1, 'quartz_stairs', stair('north'))
        c.set(ix0 - 1, 2, fz + k, 'quartz_stairs', stair('east')); c.set(ix1 + 1, 2, fz + k, 'quartz_stairs', stair('west'))
    # ---- fountain: basin r6 on the terrace, two-tier centre, Pikachu on top
    for x in range(fx - 7, fx + 8):
        for z in range(fz - 7, fz + 8):
            r = math.hypot(x - fx, z - fz)
            if r < 5.5:
                c.set(x, 2, z, 'dark_prismarine')
                c.set(x, 3, z, 'water', {'level': '0'})
            elif r < 6.5:
                c.set(x, 3, z, 'quartz_bricks')
                c.set(x, 4, z, 'smooth_quartz_slab', slab('bottom'))
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            for y in (3, 4, 5):
                c.set(fx + dx, y, fz + dz, 'quartz_pillar', {'axis': 'y'})
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if abs(dx) == 2 or abs(dz) == 2:
                c.set(fx + dx, 6, fz + dz, 'smooth_quartz')
            elif (dx, dz) != (0, 0):
                c.set(fx + dx, 6, fz + dz, 'water', {'level': '0'})
    c.set(fx, 6, fz, 'quartz_pillar', {'axis': 'y'}); c.set(fx, 7, fz, 'chiseled_quartz_block')
    c.set(fx, 8, fz, CF + 'statue_pikachu')
    # starter statues on plinths at the terrace corners
    for (sx, sz), st in zip(((ix0 + 1, iz0 + 1), (ix1 - 1, iz0 + 1), (ix0 + 1, iz1 - 1), (ix1 - 1, iz1 - 1)),
                            ('statue_bulbasaur', 'statue_charmander', 'statue_squirtle', 'statue_pikachu')):
        c.set(sx, 3, sz, 'chiseled_quartz_block'); c.set(sx, 4, sz, CF + st)
    # benches around the fountain (facing it) on the terrace
    for (bx, bz, f) in ((fx - 1, iz0 + 2, 'south'), (fx + 1, iz1 - 2, 'north'),
                        (ix0 + 2, fz + 1, 'east'), (ix1 - 2, fz - 1, 'west')):
        D.bench(c, bx, 3, bz, f, 3)
    # planters with trees at the platform corners, flower planters between the steps
    for (px, pz) in ((ox0 + 1, oz0 + 1), (ox1 - 5, oz0 + 1), (ox0 + 1, oz1 - 5), (ox1 - 5, oz1 - 5)):
        planter(c, px, pz, 5, 5, 2, rng, tree=True)
    for (px, pz, w, d) in ((ox0 + 8, oz0 + 1, 4, 3), (ox1 - 11, oz0 + 1, 4, 3),
                           (ox0 + 8, oz1 - 3, 4, 3), (ox1 - 11, oz1 - 3, 4, 3),
                           (ox0 + 1, oz0 + 9, 3, 4), (ox1 - 3, oz0 + 9, 3, 4),
                           (ox0 + 1, oz1 - 12, 3, 4), (ox1 - 3, oz1 - 12, 3, 4)):
        planter(c, px, pz, w, d, 2, rng)
    # benches facing out from the flower planters, bins next to them
    for (bx, bz, f) in ((ox0 + 9, oz0 + 4, 'south'), (ox1 - 10, oz0 + 4, 'south'),
                        (ox0 + 9, oz1 - 4, 'north'), (ox1 - 10, oz1 - 4, 'north')):
        D.bench(c, bx, 2, bz, f, 2)
        c.set(bx + (3 if f == 'south' else -2), 2, bz, 'cauldron')
    for (lx, lz) in ((ox0 + 7, oz0 + 7), (ox1 - 7, oz0 + 7), (ox0 + 7, oz1 - 7), (ox1 - 7, oz1 - 7)):
        lamp(c, lx, lz, 2)
    # ---- ground level around the platform: tree ring, lamps, benches, vending
    for t in range(p0 + 4, p1 - 3, 8):
        for (x, z) in ((p0 + 1, t), (p1 - 1, t), (t, p1 - 1)):
            if abs(t - mid) > 5 and c.get(x, 1, z) is None:
                street_tree(c, x, z, rng, planter='grass_block')
    for (x, z) in ((p0 + 4, oz1 - 2), (p1 - 4, oz1 - 2), (p0 + 4, oz0 + 2), (p1 - 4, oz0 + 2)):
        lamp(c, x, z)
    for (x, z, f) in ((p0 + 5, mid + 2, 'east'), (p1 - 5, mid + 2, 'west')):
        D.bench(c, x, 1, z, f, 3)
    for x in (mid - 2, mid, mid + 2):                  # vending machines between Center and Mart
        D.fridge(c, x, 1, p0 + 3, 'south', 'light')
    D.plant(c, mid - 4, 1, p0 + 3, 'topiary'); D.plant(c, mid + 4, 1, p0 + 3, 'topiary')
    return {'id': 'plaza', 'kind': 'square', 'x': p0, 'z': p0, 'w': BLOCK, 'd': BLOCK,
            'pokemon_center': {'source': 'ccs:pokecenter (MIT)', 'x': pc_x, 'z': pc_z, 'w': pcw, 'd': pcd, 'rotation': 180},
            'poke_mart': {'source': 'ccs:houses/2x2/pokemart (MIT)', 'x': mart_x, 'z': mart_z, 'w': mw, 'd': md, 'rotation': 180},
            'platform': {'x0': ox0, 'z0': oz0, 'x1': ox1, 'z1': oz1, 'top_y': 1},
            'terrace': {'x0': ix0, 'z0': iz0, 'x1': ix1, 'z1': iz1, 'top_y': 2},
            'fountain': {'x': fx, 'z': fz, 'r': 6}}


def pocket_park(c, sx, sz, facing_south, rng):
    for x in range(sx, sx + LOT):
        for z in range(sz, sz + LOT):
            if abs(x - (sx + LOT // 2)) <= 1 or abs(z - (sz + LOT // 2)) <= 1:
                c.set(x, 0, z, 'dirt_path')
    street_side = sz + LOT - 1 if facing_south else sz
    for x in range(sx, sx + LOT):
        for z in (sz, sz + LOT - 1):
            if z != street_side and abs(x - (sx + LOT // 2)) > 1:
                c.set(x, 1, z, 'azalea_leaves', LEAF)
    for z in range(sz, sz + LOT):
        for x in (sx, sx + LOT - 1):
            if abs(z - (sz + LOT // 2)) > 1 and z != street_side:
                c.set(x, 1, z, 'azalea_leaves', LEAF)
    for qx in (sx + 9, sx + LOT - 10):
        for qz in (sz + 9, sz + LOT - 10):
            street_tree(c, qx, qz, rng, planter='grass_block')
            c.set(qx, 4, qz, 'oak_log', {'axis': 'y'})
    cx, cz = sx + LOT // 2, sz + LOT // 2
    for k in (-5, 3):
        D.bench(c, cx + k, 1, cz - 2, 'north', 3)
        D.bench(c, cx + k, 1, cz + 2, 'south', 3)
    c.set(cx - 6, 1, cz - 2, 'cauldron'); c.set(cx + 6, 1, cz + 2, 'cauldron')
    for (fx, fz) in ((cx - 8, cz - 8), (cx + 6, cz + 6)):
        for dx in range(3):
            for dz in range(3):
                c.set(fx + dx, 1, fz + dz, rng.choice(['poppy', 'dandelion', 'oxeye_daisy', 'cornflower', 'allium']))
    lamp(c, cx + 2, cz + 2)


# --------------------------------------------------------------- building assignment
TIER_BASES = {'core': [('office', 5), ('galactic', 3)],
              'mid': [('office', 3), ('galactic', 1), ('apartments', 2), ('dept', 1)],
              'edge': [('apartments', 3), ('dept', 2)]}
TIER_FLOORS = {('office', 'core'): (13, 14), ('office', 'mid'): (10, 12), ('office', 'edge'): (10, 11),
               ('galactic', 'core'): (8, 9), ('galactic', 'mid'): (7, 8), ('galactic', 'edge'): (7, 7),
               ('broadcast', 'core'): (11, 11),
               ('apartments', 'core'): (13, 16), ('apartments', 'mid'): (11, 14), ('apartments', 'edge'): (7, 10),
               ('dept', 'core'): (9, 10), ('dept', 'mid'): (8, 9), ('dept', 'edge'): (5, 7)}
PARK_BLOCKS = [(0, 0), (2, 0), (0, 2), (2, 2), (1, 0), (1, 2)]


def slots():
    out = []
    cc = SIZE / 2
    for bj in range(N):
        for bi in range(N):
            if (bi, bj) == (1, 1):
                continue
            x0, z0 = block_start(bi), block_start(bj)
            for row in (0, 1):                   # 0 = north row (faces north), 1 = south row
                for col in (0, 1):
                    sx, sz = x0 + col * LOT, z0 + row * LOT
                    dist = math.hypot(sx + LOT / 2 - cc, sz + LOT / 2 - cc)
                    out.append({'block': (bi, bj), 'row': row, 'col': col, 'x': sx, 'z': sz, 'dist': dist})
    return out


def assign(rng):
    sl = slots()
    parks = set()
    for blk in PARK_BLOCKS:                      # one park per listed block: its outermost lot
        cand = [s for s in sl if s['block'] == blk]
        far = max(cand, key=lambda s: s['dist'])
        parks.add(id(far))
    bld = sorted([s for s in sl if id(s) not in parks], key=lambda s: s['dist'])
    for i, s in enumerate(bld):
        s['tier'] = 'core' if i < 8 else 'mid' if i < 17 else 'edge'
    key = lambda s: (s['block'], s['row'], s['col'])
    placed = {}
    counts = {}

    def neighbours(s):
        b_, r, c_ = key(s)
        return [(b_, r, 1 - c_), (b_, 1 - r, c_)]

    for i, s in enumerate(bld):
        avoid = {placed[n]['base'] for n in neighbours(s) if n in placed}
        if i == 0:
            base = 'broadcast'                   # one broadcast tower, nearest the plaza
        else:
            opts = [(b_, w) for b_, w in TIER_BASES[s['tier']]
                    if b_ not in avoid and not (b_ == 'galactic' and counts.get('galactic', 0) >= 4)]
            if not opts:
                opts = [(b_, 1) for b_ in ('office', 'apartments', 'dept') if b_ not in avoid]
            tot = sum(w for _, w in opts)
            r = rng.uniform(0, tot)
            for base, w in opts:
                r -= w
                if r <= 0:
                    break
        counts[base] = counts.get(base, 0) + 1
        s['base'] = base
        s['seed'] = rng.randrange(1, 10 ** 6)
        s['scheme'] = district(*s['block'])
        placed[key(s)] = s
    park_slots = [s for s in sl if id(s) in parks]
    return bld, park_slots


# --------------------------------------------------------------- compose
ROOF_H = {'office': 5, 'galactic': 6, 'broadcast': 5, 'apartments': 4, 'dept': 6}


def compose():
    rng = random.Random(CITY_SEED)
    c = Build(SIZE, 80, SIZE)
    base_layer(c)
    markings(c)
    bld, park_slots = assign(rng)
    layout = {'city_seed': CITY_SEED, 'size': [SIZE, None, SIZE], 'street_level_y': 1,
              'grid': {'blocks': N, 'block': BLOCK, 'lot': LOT, 'street_corridor': CORR,
                       'sidewalk': 2, 'road': 7},
              'districts': {'cool': 'blocks next to the square', 'warm': 'corner quarters'},
              'buildings': [], 'parks': [], 'plaza': None}
    entrances = []
    for k, s in enumerate(bld):
        tier = s['tier']
        fl = TIER_FLOORS[(s['base'], tier)]
        v = g.sample_variant(s['base'], s['seed'], max_w=LOT, max_d=LOT, floors=fl, scheme=s['scheme'])
        b, name = g.build_variant(v)
        rot = 0 if s['row'] == 0 else 2
        w, hgt, d = g.rotated_size(b, rot)
        ox = s['x'] + (LOT - w) // 2
        oz = s['z'] if rot == 0 else s['z'] + LOT - d
        for (x, y, z), n, pr, nbt in g.transformed(b, rot, False):
            if n == M + 'jigsaw':                 # resolve like a jigsaw placement would
                n, pr, nbt = nbt['final_state'], {}, None
            if y == 0 and n == M + 'air':
                continue                          # keep the full base layer
            c.b[(ox + x, y, oz + z)] = (n, pr, nbt)
        entrances.append((ox + w // 2, s['z'] - 1 if rot == 0 else s['z'] + LOT))
        top = max(y for (_, y, _) in b.b)
        layout['buildings'].append({
            'id': 'b%02d' % (k + 1), 'base': s['base'], 'template': name, 'tier': tier,
            'scheme': s['scheme'], 'variant': v.as_dict(), 'seed': s['seed'],
            'x': ox, 'y': 0, 'z': oz, 'rotation': rot * 90, 'mirror': v.mirror,
            'size': [w, top + 1, d], 'lot': {'x': s['x'], 'z': s['z'], 'block': list(s['block']),
                                             'row': s['row'], 'col': s['col']},
            'faces': 'north' if rot == 0 else 'south',
            'roof_y': v.floors * ROOF_H[s['base']],
        })
    for s in park_slots:
        pocket_park(c, s['x'], s['z'], s['row'] == 1, rng)
        layout['parks'].append({'x': s['x'], 'z': s['z'], 'w': LOT, 'd': LOT, 'block': list(s['block'])})
    layout['plaza'] = plaza(c, rng)
    street_furniture(c, entrances, rng, layout)
    return c, layout


def main():
    c, layout = compose()
    path, n, p = c.save('city_demo.nbt')
    layout['size'][1] = c.size[1]
    with open(os.path.join(OUT, 'city_demo_layout.json'), 'w') as fh:
        json.dump(layout, fh, indent=1)
    with open(os.path.join(OUT, 'variant_settings.json'), 'w') as fh:
        json.dump(g.settings_dict(), fh, indent=1)
    print('city_demo.nbt size=%s blocks=%d palette=%d buildings=%d parks=%d streets=%s'
          % (c.size, n, p, len(layout['buildings']), len(layout['parks']), layout['streets']))
    for bd in layout['buildings']:
        v = bd['variant']
        print(' %s %-10s %-4s %-4s seed=%-6d at (%3d,%3d) %3d deg size=%s floors=%d roof=%s %s/%s/%s%s'
              % (bd['id'], bd['base'], bd['tier'], bd['scheme'], bd['seed'], bd['x'], bd['z'], bd['rotation'],
                 bd['size'], v['floors'], v['roof'], v['cladding'], v['accent'], v['glass'],
                 ' mirrored' if v['mirror'] else ''))


if __name__ == '__main__':
    main()
