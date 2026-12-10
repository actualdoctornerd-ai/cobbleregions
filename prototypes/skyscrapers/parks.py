"""Varied park kit for the city builds.

dress_region(c, cells, ctx) turns any region (a layout park, a plaza, a leftover
pocket) into a designed park: a lawn or paved base, winding paths, clusters of
mixed trees, flower borders, benches, lamps, bins and picnic tables, plus one to
three feature pieces chosen by seed and by the city's style, never repeating
the main feature of a park nearby.

Feature pieces: hedge maze (small / large, with a centrepiece), formal garden,
rose garden with pergola, tiered fountain, wall fountain, jet pool, Pokemon-statue
fountain, pond with lily pads / reeds / bridge, gazebo / bandstand, playground,
Pokemon battle court, stage with seats, Zen rock garden, community garden, dog run.
"""
import math

import details as D

M = 'minecraft:'
LEAF = D.LEAF
POST = D.WALLPOST

# feature -> (min w, min d)
SIZES = {'maze_small': (11, 11), 'maze_large': (19, 19), 'formal': (13, 13), 'rose': (11, 11),
         'fountain_tiered': (9, 9), 'fountain_wall': (7, 6), 'fountain_jets': (9, 7), 'fountain_statue': (7, 7),
         'pond': (11, 9), 'gazebo': (7, 7), 'playground': (11, 9), 'court': (11, 17), 'amphitheatre': (11, 9),
         'zen': (11, 11), 'community': (11, 9), 'dogrun': (11, 11), 'picnic': (6, 5)}
# city style -> feature weights (the style guides: Celadon lush and formal, Castelia compact plazas,
# Hearthome gentle and flowery, Opelucid / Veilstone / Rustboro stone and Zen, Nimbasa play, ...)
STYLE = {
    'celadon': {'formal': 6, 'rose': 6, 'maze_small': 4, 'maze_large': 4, 'fountain_tiered': 3, 'gazebo': 3, 'pond': 2},
    'castelia': {'fountain_jets': 5, 'fountain_wall': 4, 'fountain_statue': 3, 'picnic': 3, 'court': 2, 'amphitheatre': 2},
    'hearthome': {'rose': 6, 'gazebo': 5, 'pond': 4, 'fountain_statue': 3, 'formal': 2, 'community': 2},
    'saffron': {'formal': 4, 'fountain_tiered': 4, 'fountain_wall': 3, 'maze_small': 3, 'court': 2, 'picnic': 2},
    'goldenrod': {'fountain_tiered': 4, 'playground': 4, 'rose': 3, 'court': 3, 'picnic': 3, 'pond': 2},
    'jubilife': {'court': 4, 'playground': 4, 'fountain_jets': 4, 'amphitheatre': 3, 'picnic': 2, 'dogrun': 2},
    'lilycove': {'pond': 5, 'gazebo': 4, 'rose': 3, 'fountain_statue': 3, 'picnic': 3},
    'mauville': {'court': 5, 'amphitheatre': 4, 'playground': 3, 'fountain_jets': 3, 'dogrun': 2},
    'nimbasa': {'playground': 5, 'court': 5, 'amphitheatre': 4, 'fountain_jets': 3, 'picnic': 2},
    'opelucid': {'zen': 6, 'pond': 4, 'gazebo': 3, 'fountain_wall': 2, 'maze_small': 2},
    'rustboro': {'zen': 5, 'pond': 4, 'community': 3, 'fountain_tiered': 2, 'dogrun': 2},
    'slateport': {'dogrun': 4, 'picnic': 4, 'pond': 3, 'playground': 3, 'community': 2},
    'veilstone': {'zen': 6, 'maze_small': 3, 'fountain_wall': 3, 'court': 2, 'community': 2},
}
LAWN_FEATURES = ('maze_small', 'formal', 'rose', 'fountain_tiered', 'fountain_statue', 'fountain_wall', 'pond',
                 'gazebo', 'playground', 'court', 'zen', 'community', 'dogrun', 'amphitheatre')
TREES = [('oak_log', 'oak_leaves'), ('birch_log', 'birch_leaves'), ('cherry_log', 'cherry_leaves'),
         ('spruce_log', 'spruce_leaves'), ('oak_log', 'azalea_leaves'), ('dark_oak_log', 'dark_oak_leaves')]
FLOWERS = ['poppy', 'dandelion', 'oxeye_daisy', 'cornflower', 'allium', 'azure_bluet', 'red_tulip', 'pink_tulip',
           'white_tulip', 'blue_orchid', 'lily_of_the_valley']


# ------------------------------------------------------------------ small helpers
def put(c, x, y, z, blk, props=None):
    if c.inb(x, y, z):
        c.set(x, y, z, blk, props)


def clear_col(c, x, z, y1=1, y2=7):
    for y in range(y1, y2):
        c.b.pop((x, y, z), None)


TRUNKS = []          # (x, z) of every tree trunk placed, for the understory and ground passes
BRIDGE_ENDS = []     # the two lawn cells just past each end of a pond bridge, until a trail is joined to them
SOFT = set(FLOWERS) | {'short_grass', 'tall_grass', 'fern', 'large_fern', 'sugar_cane', 'big_dripleaf', 'azalea',
                       'flowering_azalea', 'rose_bush', 'peony', 'lilac', 'sunflower'}
BANK_ROCKS = (M + 'mossy_cobblestone', M + 'cobblestone', M + 'andesite')   # _pond_planting's bank stones


LAWN = tuple(M + n for n in ('grass_block', 'mud', 'dirt_path', 'coarse_dirt', 'rooted_dirt', 'podzol', 'moss_block'))


def _link_bridges(c, cells, taken):
    """Joins both ends of every pond bridge in `cells` to the nearest trail (a dirt path, the shortest way round over
    lawn and planting, never through water, trees or rocks), so a park bridge is part of the path network (B-03)."""
    def soft(x, y, z):
        n = c.get(x, y, z)
        return n is None or n[len(M):] in SOFT
    trail = lambda x, z: c.get(x, 0, z) == M + 'dirt_path'
    todo = list(BRIDGE_ENDS)
    BRIDGE_ENDS.clear()                                                  # the bridges just built, by this region's feature
    for ends in todo:
        ends = [p for p in ends if p in cells]
        if not ends:
            continue
        prev = {p: None for p in ends}
        queue, hit = list(ends), None
        for p in queue:
            if trail(*p):
                hit = p; break
            if len(prev) > 4000:
                break
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (p[0] + a, p[1] + b)
                if q in prev or q not in cells or c.get(q[0], 0, q[1]) not in LAWN \
                        or not soft(q[0], 1, q[1]) or not soft(q[0], 2, q[1]):
                    continue
                prev[q] = p
                queue.append(q)
        while hit is not None:
            if not trail(*hit):
                for y in (1, 2):
                    c.b.pop((hit[0], y, hit[1]), None)
                c.set(hit[0], 0, hit[1], 'dirt_path')
            taken.add(hit)
            hit = prev[hit]
        for p in ends:                                                   # both deck rows meet the path
            if c.get(p[0], 0, p[1]) in (M + 'grass_block', M + 'mud') and (soft(p[0], 1, p[1]) or c.get(p[0], 1, p[1]) in BANK_ROCKS):
                c.b.pop((p[0], 1, p[1]), None); c.b.pop((p[0], 2, p[1]), None)
                c.set(p[0], 0, p[1], 'dirt_path')
                taken.add(p)


def tree(c, x, z, rng, kind=None, y0=1):
    """A hand-shaped tree: trunk of 3-5, a round canopy (sparser underneath), sometimes a side branch
    with its own leaf tuft (the canopy leans that way) and a root flare of short sideways logs."""
    log, leaf = kind or rng.choice(TREES)
    hgt = rng.randint(3, 5)
    put(c, x, y0 - 1, z, 'grass_block')
    for y in range(y0, y0 + hgt):
        put(c, x, y, z, log, {'axis': 'y'})
    TRUNKS.append((x, z))
    lean = (0, 0)
    if hgt >= 4 and rng.random() < 0.45:                                   # a side branch
        lean = rng.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
        by = y0 + hgt - 2
        put(c, x + lean[0], by, z + lean[1], log, {'axis': 'x' if lean[0] else 'z'})
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                for y in (by, by + 1):
                    q = (x + 2 * lean[0] + dx, y, z + 2 * lean[1] + dz)
                    if (y == by + 1 or abs(dx) + abs(dz) < 2) and c.inb(*q) and c.get(*q) is None:
                        c.set(q[0], q[1], q[2], leaf, LEAF)
    if rng.random() < 0.35:                                                # root flare
        for (dx, dz) in rng.sample(((1, 0), (-1, 0), (0, 1), (0, -1)), 2):
            if c.inb(x + dx, y0, z + dz) and c.get(x + dx, y0, z + dz) is None:
                c.set(x + dx, y0, z + dz, log, {'axis': 'x' if dx else 'z'})
    r = 2 if hgt >= 4 else 1
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            for y in (y0 + hgt - 2, y0 + hgt - 1, y0 + hgt):
                if abs(dx) + abs(dz) + (1 if y == y0 + hgt else 0) <= r + 1 and (dx, dz) != (0, 0) or (y == y0 + hgt and (dx, dz) == (0, 0)):
                    if y == y0 + hgt - 2 and abs(dx) + abs(dz) == r + 1 and rng.random() < 0.5:
                        continue                                            # ragged underside
                    q = (x + dx + (lean[0] if y == y0 + hgt else 0), y, z + dz + (lean[1] if y == y0 + hgt else 0))
                    if c.inb(*q) and c.get(*q) is None:
                        c.set(q[0], q[1], q[2], leaf, LEAF)


def bush(c, x, z, rng, leaf=None, y0=1):
    """A leaf-block shrub: one to three leaves, sometimes a second layer."""
    leaf = leaf or rng.choice(['oak_leaves', 'azalea_leaves', 'flowering_azalea_leaves', 'spruce_leaves'])
    put(c, x, y0, z, leaf, LEAF)
    for (dx, dz) in rng.sample(((1, 0), (-1, 0), (0, 1), (0, -1)), rng.randint(0, 2)):
        if c.inb(x + dx, y0, z + dz) and c.get(x + dx, y0, z + dz) is None and c.get(x + dx, y0 - 1, z + dz) not in (None, M + 'water', M + 'dirt_path'):
            c.set(x + dx, y0, z + dz, leaf, LEAF)
    if rng.random() < 0.35 and c.inb(x, y0 + 1, z):
        put(c, x, y0 + 1, z, leaf, LEAF)


def rock(c, x, z, rng):
    """A small rock: one or two stone blocks, a stone button chip beside it."""
    stones = ['mossy_cobblestone', 'cobblestone', 'andesite', 'tuff']
    put(c, x, 1, z, rng.choice(stones))
    d = rng.choice(((1, 0), (0, 1)))
    if rng.random() < 0.5 and c.get(x + d[0], 1, z + d[1]) is None and c.inb(x + d[0], 1, z + d[1]):
        put(c, x + d[0], 1, z + d[1], rng.choice(['mossy_cobblestone_slab', 'cobblestone_slab', 'andesite_slab']),
            {'type': 'bottom', 'waterlogged': 'false'})
    e = (-d[1], d[0])
    if c.inb(x + e[0], 1, z + e[1]) and c.get(x + e[0], 1, z + e[1]) is None and c.get(x + e[0], 0, z + e[1]) not in (None, M + 'water'):
        put(c, x + e[0], 1, z + e[1], 'stone_button', {'face': 'floor', 'facing': 'north', 'powered': 'false'})


def garden_lamp(c, x, z, y0=1):
    """Low park light: a lantern on two fence posts."""
    if c.inb(x, y0 + 2, z):
        c.set(x, y0, z, 'spruce_fence'); c.set(x, y0 + 1, z, 'spruce_fence')
        c.set(x, y0 + 2, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})


def lamp(c, x, z, y0=1):
    if c.inb(x, y0 + 3, z):
        for y in (y0, y0 + 1, y0 + 2):
            c.set(x, y, z, 'polished_blackstone_wall', POST)
        c.set(x, y0 + 3, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})


def bench(c, x, z, facing, n=3, y=1):
    D.bench(c, x, y, z, facing, n)


def picnic(c, x, z):
    """Picnic table: slab table top on a fence leg, stair seats either side."""
    for i in range(2):
        put(c, x + i, 1, z, 'spruce_slab', {'type': 'top', 'waterlogged': 'false'})
        put(c, x + i, 1, z - 1, 'spruce_stairs', {'facing': 'north', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
        put(c, x + i, 1, z + 1, 'spruce_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})


def bin_(c, x, z):
    if c.inb(x, 1, z):
        D.litter_bin(c, x, 1, z)


# ------------------------------------------------------------------ feature pieces (x0, z0 = NW corner)
def f_maze(c, x0, z0, w, d, rng, roles):
    """Hedge maze (recursive backtracker on a 2-grid), gravel walks, centrepiece."""
    cw, cd = (w - 1) // 2, (d - 1) // 2
    w, d = cw * 2 + 1, cd * 2 + 1
    hedge = rng.choice(['oak_leaves', 'azalea_leaves', 'spruce_leaves'])
    walls = {(x, z) for x in range(w) for z in range(d)}
    stack, seen = [(cw // 2, cd // 2)], {(cw // 2, cd // 2)}
    walls.discard((2 * (cw // 2) + 1, 2 * (cd // 2) + 1))
    while stack:
        cx, cz = stack[-1]
        nb = [(cx + dx, cz + dz, dx, dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
              if 0 <= cx + dx < cw and 0 <= cz + dz < cd and (cx + dx, cz + dz) not in seen]
        if not nb:
            stack.pop(); continue
        nx, nz, dx, dz = rng.choice(nb)
        walls.discard((2 * cx + 1 + dx, 2 * cz + 1 + dz))
        walls.discard((2 * nx + 1, 2 * nz + 1))
        seen.add((nx, nz)); stack.append((nx, nz))
    for (ex, ez) in ((w // 2 | 1, 0), (w // 2 | 1, d - 1)):                  # two entrances
        walls.discard((min(ex, w - 2), ez))
    mx, mz = 2 * (cw // 2) + 1, 2 * (cd // 2) + 1
    for x in range(w):
        for z in range(d):
            clear_col(c, x0 + x, z0 + z)
            put(c, x0 + x, 0, z0 + z, 'grass_block' if (x, z) in walls else 'gravel')
            if (x, z) in walls:
                put(c, x0 + x, 1, z0 + z, hedge, LEAF); put(c, x0 + x, 2, z0 + z, hedge, LEAF)
    for dx in (-1, 0, 1):                                                   # open the centre court
        for dz in (-1, 0, 1):
            clear_col(c, x0 + mx + dx, z0 + mz + dz)
            put(c, x0 + mx + dx, 0, z0 + mz + dz, 'gravel')
    centre = rng.choice(['statue', 'fountain', 'tree'])
    if centre == 'statue':
        put(c, x0 + mx, 1, z0 + mz, 'chiseled_quartz_block')
        put(c, x0 + mx, 2, z0 + mz, D.CF + rng.choice(['statue_pikachu', 'statue_bulbasaur', 'statue_charmander', 'statue_squirtle']))
    elif centre == 'fountain':
        put(c, x0 + mx, 0, z0 + mz, 'water', {'level': '0'})
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            put(c, x0 + mx + dx, 1, z0 + mz + dz, 'stone_brick_wall', POST)
    else:
        tree(c, x0 + mx, z0 + mz, rng, ('cherry_log', 'cherry_leaves'))
    return w, d


def f_formal(c, x0, z0, w, d, rng, roles):
    """Formal garden: gravel cross and diagonal walks, boxwood-edged beds, cone topiary, central basin."""
    cx, cz = x0 + w // 2, z0 + d // 2
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z)
            dx, dz = x - cx, z - cz
            walk = abs(dx) <= 0 or abs(dz) <= 0 or abs(abs(dx) - abs(dz)) <= 0 or x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            if walk:
                put(c, x, 0, z, 'gravel')
            else:
                put(c, x, 0, z, 'grass_block')
                near_walk = any(abs(x + a - cx) == 0 or abs(z + b - cz) == 0 or abs(abs(x + a - cx) - abs(z + b - cz)) == 0
                                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if near_walk:
                    put(c, x, 1, z, 'azalea_leaves', LEAF)                     # box edging
                else:
                    put(c, x, 1, z, rng.choice(FLOWERS[:6]))
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            r = abs(dx) + abs(dz)
            clear_col(c, cx + dx, cz + dz)
            put(c, cx + dx, 0, cz + dz, 'water' if r <= 2 and r != 0 else 'smooth_quartz', {'level': '0'} if r <= 2 and r else None)
            if r == 3 or (abs(dx) == 2 and abs(dz) == 2):
                put(c, cx + dx, 1, cz + dz, 'smooth_quartz_slab', {'type': 'bottom', 'waterlogged': 'false'})
    put(c, cx, 1, cz, 'quartz_pillar', {'axis': 'y'}); put(c, cx, 2, cz, 'sea_lantern')
    for (tx, tz) in ((x0 + 1, z0 + 1), (x0 + w - 2, z0 + 1), (x0 + 1, z0 + d - 2), (x0 + w - 2, z0 + d - 2)):
        clear_col(c, tx, tz)
        put(c, tx, 0, tz, 'grass_block')
        put(c, tx, 1, tz, 'spruce_leaves', LEAF); put(c, tx, 2, tz, 'spruce_leaves', LEAF); put(c, tx, 3, tz, 'spruce_leaves', LEAF)
    return w, d


def f_rose(c, x0, z0, w, d, rng, roles):
    """Rose / flower garden: bed rows, a pergola walk with leafy arches, benches."""
    cx = x0 + w // 2
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z)
            if abs(x - cx) <= 1:
                put(c, x, 0, z, 'dirt_path')
            elif (z - z0) % 3 == 2:
                put(c, x, 0, z, 'grass_block')
            else:
                put(c, x, 0, z, 'grass_block')
                put(c, x, 1, z, rng.choice(['rose_bush', 'peony', 'lilac', 'red_tulip', 'pink_tulip', 'poppy', 'allium']),
                    {'half': 'lower'} if None else None)
    for z in range(z0, z0 + d):
        if c.get(cx - 2, 1, z) in (M + 'rose_bush', M + 'peony', M + 'lilac'):
            pass
    for z in range(z0 + 1, z0 + d - 1, 3):                                     # pergola arches
        for x in (cx - 2, cx + 2):
            clear_col(c, x, z)
            put(c, x, 0, z, 'grass_block')
            for y in (1, 2, 3):
                put(c, x, y, z, 'dark_oak_fence')
        for x in range(cx - 2, cx + 3):
            put(c, x, 4, z, 'dark_oak_slab', {'type': 'bottom', 'waterlogged': 'false'})
            if x != cx and rng.random() < 0.7:
                put(c, x, 4, z + 1, 'azalea_leaves', LEAF) if c.inb(x, 4, z + 1) else None
    bench(c, cx - 3, z0 + d // 2, 'east', 1); bench(c, cx + 3, z0 + d // 2, 'west', 1)
    return w, d


def _double_flowers(c):
    """Tall flowers need their upper half."""
    for (x, y, z), (n, p, nbt) in list(c.b.items()):
        if n in (M + 'rose_bush', M + 'peony', M + 'lilac') and p.get('half', 'lower') == 'lower':
            c.b[(x, y, z)] = (n, {'half': 'lower'}, nbt)
            if c.inb(x, y + 1, z):
                c.b[(x, y + 1, z)] = (n, {'half': 'upper'}, None)


def f_fountain(c, x0, z0, w, d, rng, roles, kind):
    trim = (roles.get('trim') or ['smooth_quartz'])[0]
    cx, cz = x0 + w // 2, z0 + d // 2
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z)
            put(c, x, 0, z, (roles.get('paving') or ['smooth_stone'])[0])
    if kind == 'fountain_tiered':
        for x in range(x0, x0 + w):
            for z in range(z0, z0 + d):
                r = math.hypot(x - cx, z - cz)
                if r < 3.5:
                    put(c, x, 0, z, 'dark_prismarine'); put(c, x, 1, z, 'water', {'level': '0'})
                elif r < 4.5:
                    put(c, x, 1, z, trim)
        for y in (1, 2):
            put(c, cx, y, cz, 'quartz_pillar', {'axis': 'y'})
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if (dx, dz) != (0, 0):
                    put(c, cx + dx, 3, cz + dz, 'smooth_quartz_slab', {'type': 'bottom', 'waterlogged': 'false'})
        put(c, cx, 3, cz, 'water', {'level': '0'}); put(c, cx, 2, cz, 'quartz_pillar', {'axis': 'y'})
    elif kind == 'fountain_wall':
        for x in range(x0, x0 + w):                                         # back wall with spouts
            for y in (1, 2, 3):
                put(c, x, y, z0, trim)
            put(c, x, 4, z0, 'stone_brick_slab', {'type': 'bottom', 'waterlogged': 'false'})
        for x in range(x0 + 1, x0 + w - 1):
            for z in range(z0 + 1, z0 + 4):
                put(c, x, 0, z, 'dark_prismarine'); put(c, x, 1, z, 'water', {'level': '0'})
            put(c, x, 1, z0 + 4, trim)
        for x in (x0, x0 + w - 1):
            for z in range(z0 + 1, z0 + 5):
                put(c, x, 1, z, trim)
        for x in range(x0 + 2, x0 + w - 2, 2):
            put(c, x, 3, z0 + 1, 'water', {'level': '0'})                      # spouts pour into the basin
            put(c, x, 2, z0 + 1, 'stone_brick_wall', POST) if False else None
    elif kind == 'fountain_jets':
        for x in range(x0, x0 + w):
            for z in range(z0, z0 + d):
                edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
                put(c, x, 1, z, trim if edge else 'water', None if edge else {'level': '0'})
                put(c, x, 0, z, 'dark_prismarine')
        for x in range(x0 + 2, x0 + w - 2, 2):                              # lit jets under the surface
            for z in range(z0 + 2, z0 + d - 2, 2):
                put(c, x, 0, z, 'sea_lantern')
    else:  # Pokemon-statue fountain
        for x in range(x0, x0 + w):
            for z in range(z0, z0 + d):
                r = max(abs(x - cx), abs(z - cz))
                if r < 3:
                    put(c, x, 0, z, 'dark_prismarine'); put(c, x, 1, z, 'water', {'level': '0'})
                elif r == 3:
                    put(c, x, 1, z, trim)
        put(c, cx, 1, cz, 'chiseled_quartz_block'); put(c, cx, 2, cz, 'chiseled_quartz_block')
        put(c, cx, 3, cz, D.CF + rng.choice(['statue_pikachu', 'statue_bulbasaur', 'statue_charmander', 'statue_squirtle']))
    return w, d


def f_pond(c, x0, z0, w, d, rng, roles):
    cx, cz = x0 + w / 2.0, z0 + d / 2.0
    ph = rng.uniform(0, 6.28)
    water, ring = set(), []
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z)
            a = math.atan2(z - cz, x - cx)
            rr = 0.78 + 0.18 * math.sin(3 * a + ph)
            r = math.hypot((x - cx) / (w / 2.0), (z - cz) / (d / 2.0))
            if r < rr - 0.12:
                put(c, x, 0, z, 'water', {'level': '0'})
                water.add((x, z))
                if rng.random() < 0.08:
                    put(c, x, 1, z, 'lily_pad')
            elif r < rr + 0.05:
                put(c, x, 0, z, rng.choice(['grass_block', 'grass_block', 'mud']))
                ring.append((x, z))
            else:
                put(c, x, 0, z, 'grass_block')
    for (x, z) in ring:                                                  # reeds only where they touch the water
        if any((x + a, z + b) in water for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) and rng.random() < 0.2:
            put(c, x, 1, z, 'sugar_cane')
            if rng.random() < 0.5:
                put(c, x, 2, z, 'sugar_cane')
    # little bridge across the middle: a plain 2-wide plank deck, no rails or gates (B-03: a row of fences over the
    # water read as loose fence gates), reaching one block onto the bank at both ends; the park's trail is joined to
    # both ends afterwards (_link_bridges)
    zb = int(cz)
    wet = [x for x in range(x0, x0 + w) if (x, zb) in water or (x, zb + 1) in water]
    if wet:
        xa, xb = max(x0, wet[0] - 1), min(x0 + w - 1, wet[-1] + 1)
        for x in range(xa, xb + 1):
            for z in (zb, zb + 1):
                for y in (1, 2, 3):
                    c.b.pop((x, y, z), None)
                put(c, x, 1, z, 'spruce_slab', {'type': 'bottom', 'waterlogged': 'false'})
        BRIDGE_ENDS.append(((xa - 1, zb), (xa - 1, zb + 1)))
        BRIDGE_ENDS.append(((xb + 1, zb), (xb + 1, zb + 1)))
    return w, d


def f_gazebo(c, x0, z0, w, d, rng, roles):
    """Gazebo / bandstand: raised round-ish deck, fence posts, pyramid roof, benches inside."""
    w, d = 7, 7
    roof = rng.choice(['dark_oak', 'spruce', 'mangrove'])
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z, 1, 10)
            corner = x in (x0, x0 + w - 1) and z in (z0, z0 + d - 1)
            put(c, x, 0, z, 'grass_block' if corner else 'stone_bricks')
            if not corner:
                put(c, x, 1, z, roof + '_planks' if x not in (x0, x0 + w - 1) and z not in (z0, z0 + d - 1)
                    else roof + '_slab', None if x not in (x0, x0 + w - 1) and z not in (z0, z0 + d - 1) else {'type': 'bottom', 'waterlogged': 'false'})
    for (px, pz) in ((x0 + 1, z0 + 1), (x0 + w - 2, z0 + 1), (x0 + 1, z0 + d - 2), (x0 + w - 2, z0 + d - 2)):
        for y in (2, 3, 4):
            put(c, px, y, pz, roof + '_fence')
    for i in range(4):
        for x in range(x0 + i, x0 + w - i):
            for z in range(z0 + i, z0 + d - i):
                edge = x in (x0 + i, x0 + w - 1 - i) or z in (z0 + i, z0 + d - 1 - i)
                if i == 3:
                    put(c, x, 5 + i, z, roof + '_slab', {'type': 'bottom', 'waterlogged': 'false'})
                elif edge:
                    f = 'south' if z == z0 + i else 'north' if z == z0 + d - 1 - i else 'east' if x == x0 + i else 'west'
                    put(c, x, 5 + i, z, roof + '_stairs', {'facing': f, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    put(c, x0 + 3, 4, z0 + 3, 'lantern', {'hanging': 'true', 'waterlogged': 'false'})
    put(c, x0 + 3, 5, z0 + 3, roof + '_planks')
    bench(c, x0 + 2, z0 + 2, 'south', 1, 2); bench(c, x0 + 4, z0 + 4, 'north', 1, 2)
    return w, d


def f_playground(c, x0, z0, w, d, rng, roles):
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z, 1, 8)
            edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            put(c, x, 0, z, 'oak_planks' if edge else ('sand' if x < x0 + w // 2 else 'red_sand' if False else 'grass_block'))
    sx = x0 + 2                                                          # slide + platform
    for y in (1, 2, 3):
        put(c, sx, y, z0 + 2, 'scaffolding', {'bottom': 'false', 'distance': '0', 'waterlogged': 'false'})
    for i in range(3):
        put(c, sx + 1 + i, 3 - i, z0 + 2, 'smooth_quartz_stairs', {'facing': 'west', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    put(c, sx, 1, z0 + 3, 'ladder', {'facing': 'south', 'waterlogged': 'false'}) if False else None
    zz = z0 + d - 3                                                      # swings
    for x in (x0 + w - 6, x0 + w - 2):
        for y in (1, 2, 3):
            put(c, x, y, zz, 'spruce_fence')
    for x in range(x0 + w - 6, x0 + w - 1):
        put(c, x, 4, zz, 'spruce_slab', {'type': 'bottom', 'waterlogged': 'false'})
    for x in (x0 + w - 5, x0 + w - 3):
        put(c, x, 3, zz, 'chain', {'axis': 'y', 'waterlogged': 'false'})
        put(c, x, 2, zz, 'chain', {'axis': 'y', 'waterlogged': 'false'})
        put(c, x, 1, zz, 'spruce_slab', {'type': 'bottom', 'waterlogged': 'false'})
    put(c, x0 + w // 2, 1, z0 + d // 2, 'oak_log', {'axis': 'x'})                   # see-saw
    put(c, x0 + w // 2 - 1, 1, z0 + d // 2, 'oak_slab', {'type': 'top', 'waterlogged': 'false'})
    put(c, x0 + w // 2 + 1, 1, z0 + d // 2, 'oak_slab', {'type': 'bottom', 'waterlogged': 'false'})
    bench(c, x0 + 1, z0 + d - 2, 'north', 2)
    return w, d


def f_court(c, x0, z0, w, d, rng, roles):
    """A Pokemon battle court, flat and open all round, as the small towns' battle pads are: a field with a white outline,
    its halves either side of a Poke Ball on the middle line, a trainer's box at each end (one red, one blue), low lamps at
    the corners and benches along the sides."""
    surf = rng.choice(['green_terracotta', 'terracotta', 'cyan_terracotta'])
    long_x = w > d
    L, A = (w, d) if long_x else (d, w)                       # along the court, across it
    at = lambda t, o: (x0 + t, z0 + o) if long_x else (x0 + o, z0 + t)
    mt, mo = L // 2, A // 2
    for t in range(L):
        for o in range(A):
            x, z = at(t, o)
            clear_col(c, x, z, 1, 8)
            q = (t - mt) ** 2 + (o - mo) ** 2
            if t in (0, L - 1) or o in (0, A - 1):
                blk = 'smooth_stone'
            elif q <= 1:
                blk = 'white_concrete'                        # the Poke Ball: a button, a black band, red and white halves
            elif q <= 6 and (t == mt or q <= 2):
                blk = 'black_concrete'
            elif q <= 6:
                blk = 'red_concrete' if t < mt else 'white_concrete'
            elif t in (1, L - 2) or o in (1, A - 2) or t == mt:
                blk = 'white_concrete'
            elif t in (2, 3, L - 4, L - 3) and abs(o - mo) <= 1:
                blk = 'red_concrete' if t < mt else 'blue_concrete'      # where the trainers stand
            else:
                blk = surf
            c.set(x, 0, z, blk)
    for t, o in ((0, 0), (0, A - 1), (L - 1, 0), (L - 1, A - 1)):
        x, z = at(t, o)
        put(c, x, 1, z, 'stone_brick_wall', POST); put(c, x, 2, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    for t in (mt - 4, mt + 4):
        for o, f in ((0, 'south' if long_x else 'east'), (A - 1, 'north' if long_x else 'west')):
            x, z = at(t, o)
            bench(c, x, z, f, 1)
    return w, d


def f_amphi(c, x0, z0, w, d, rng, roles):
    """A stage with an open floor before it for the audience: the stage three deep with steps up at its front, a clear floor
    with a row of benches, and two rising rows of seats behind.  Stage to the north or the south, park by park."""
    flip = (x0 // 3 + z0 // 3) % 2
    row = lambda k: z0 + d - 1 - k if flip else z0 + k        # k-th row from the back of the stage
    up, seats = ('south', 'north') if flip else ('north', 'south')      # stairs climb towards the stage / away from it
    cx = x0 + w // 2
    for x in range(x0, x0 + w):
        for k in range(d):
            z = row(k)
            clear_col(c, x, z, 1, 8)
            put(c, x, 0, z, 'smooth_stone')
            if k < 2:
                put(c, x, 1, z, 'spruce_planks')                               # stage
            elif k == 2 and abs(x - cx) <= 1:
                put(c, x, 1, z, 'spruce_stairs', D.stair(up))
            elif k == d - 2:
                put(c, x, 1, z, 'stone_brick_stairs', D.stair(seats))
            elif k == d - 1:
                put(c, x, 1, z, 'stone_bricks')
                put(c, x, 2, z, 'stone_brick_stairs', D.stair(seats))
    for x in list(range(x0 + 1, cx - 1)) + list(range(cx + 2, x0 + w - 1)):    # benches either side of an aisle
        bench(c, x, row(5), up, 1)
    lamp(c, x0, row(0), 2); lamp(c, x0 + w - 1, row(0), 2)
    return w, d


def f_zen(c, x0, z0, w, d, rng, roles):
    """Zen / rock garden: raked gravel, rock islands, bonsai, bamboo, stone lantern, cherry tree."""
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z, 1, 9)
            edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            put(c, x, 0, z, 'mossy_stone_bricks' if edge else ('gravel' if (z - z0) % 2 else 'light_gray_concrete_powder'))
            if edge and rng.random() < 0.5:
                put(c, x, 1, z, 'bamboo', {'age': '0', 'leaves': 'small', 'stage': '0'}) if False else None
    for _ in range(3):                                                    # rock islands
        rx, rz = rng.randint(x0 + 2, x0 + w - 3), rng.randint(z0 + 2, z0 + d - 3)
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if rng.random() < 0.7:
                    put(c, rx + dx, 0, rz + dz, 'moss_block')
        put(c, rx, 1, rz, rng.choice(['andesite', 'cobblestone', 'mossy_cobblestone', 'tuff']))
    put(c, x0 + 1, 1, z0 + 1, 'stone_brick_wall', POST); put(c, x0 + 1, 2, z0 + 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    put(c, x0 + w - 2, 1, z0 + 1, D.CF + 'bonsai_plant', {'half': 'lower'}); put(c, x0 + w - 2, 2, z0 + 1, D.CF + 'bonsai_plant', {'half': 'upper'})
    tree(c, x0 + w - 3, z0 + d - 3, rng, ('cherry_log', 'cherry_leaves'))
    for x in range(x0 + 1, x0 + 4):
        put(c, x, 1, z0 + d - 2, 'bamboo', {'age': '0', 'leaves': 'large', 'stage': '0'})
        put(c, x, 2, z0 + d - 2, 'bamboo', {'age': '0', 'leaves': 'large', 'stage': '0'})
        put(c, x, 0, z0 + d - 2, 'moss_block')
    return w, d


def f_community(c, x0, z0, w, d, rng, roles):
    """Community garden: two or three raised beds, each a water channel with a farmland row either side
    (every farmland block is within one of water), a gravel walk, a composter and a pot."""
    crops = [('wheat', 7), ('carrots', 7), ('potatoes', 7), ('beetroots', 3)]
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z)
            put(c, x, 0, z, 'grass_block')
    nb = max(1, min(3, (d - 2) // 4))
    for i in range(nb):
        bz = z0 + 1 + i * 4                                                   # rows bz..bz+2: farmland / water / farmland
        crop, age = rng.choice(crops)
        for x in range(x0 + 1, x0 + w - 3):
            for k in range(3):
                z = bz + k
                if x in (x0 + 1, x0 + w - 4):
                    put(c, x, 0, z, 'spruce_planks')                                  # bed ends hold the channel
                elif k == 1:
                    put(c, x, 0, z, 'water', {'level': '0'})
                else:
                    put(c, x, 0, z, 'farmland', {'moisture': '7'})
                    put(c, x, 1, z, crop, {'age': str(max(1, age - rng.randint(0, 2)))})
        for x in range(x0 + 1, x0 + w - 3):
            put(c, x, 0, bz + 3, 'gravel') if bz + 3 < z0 + d - 1 else None
    put(c, x0 + w - 2, 1, z0 + 1, 'composter'); D.litter_bin(c, x0 + w - 2, 1, z0 + 2)
    put(c, x0 + w - 1, 1, z0 + 1, 'hay_block', {'axis': 'y'}); put(c, x0 + w - 1, 1, z0 + 2, 'barrel', {'facing': 'up', 'open': 'false'})
    for x in range(x0, x0 + w):
        if x % 3:
            put(c, x, 1, z0 + d - 1, 'spruce_fence')
    return w, d


def f_dogrun(c, x0, z0, w, d, rng, roles):
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            clear_col(c, x, z)
            edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            put(c, x, 0, z, 'coarse_dirt' if rng.random() < 0.3 else 'grass_block')
            if edge and not (x == x0 + w // 2 and z == z0):
                put(c, x, 1, z, 'oak_fence')
    put(c, x0 + w // 2, 1, z0, 'oak_fence_gate', {'facing': 'north', 'in_wall': 'false', 'open': 'false', 'powered': 'false'})
    for x in range(x0 + 2, x0 + w - 2, 3):                                 # hurdles
        put(c, x, 1, z0 + d // 2, 'oak_fence')
    bin_(c, x0 + 1, z0 + d - 2); bin_(c, x0 + w - 2, z0 + d - 2)
    bench(c, x0 + 2, z0 + 1, 'south', 2)
    return w, d


FEATURES = {'maze_small': lambda c, x, z, w, d, r, ro: f_maze(c, x, z, min(w, 15), min(d, 15), r, ro),
            'maze_large': lambda c, x, z, w, d, r, ro: f_maze(c, x, z, min(w, 25), min(d, 25), r, ro),
            'formal': lambda c, x, z, w, d, r, ro: f_formal(c, x, z, min(w, 21) | 1, min(d, 21) | 1, r, ro),
            'rose': lambda c, x, z, w, d, r, ro: f_rose(c, x, z, min(w, 15) | 1, min(d, 16), r, ro),
            'fountain_tiered': lambda c, x, z, w, d, r, ro: f_fountain(c, x, z, 9, 9, r, ro, 'fountain_tiered'),
            'fountain_wall': lambda c, x, z, w, d, r, ro: f_fountain(c, x, z, 7, 6, r, ro, 'fountain_wall'),
            'fountain_jets': lambda c, x, z, w, d, r, ro: f_fountain(c, x, z, 9, 7, r, ro, 'fountain_jets'),
            'fountain_statue': lambda c, x, z, w, d, r, ro: f_fountain(c, x, z, 7, 7, r, ro, 'fountain_statue'),
            'pond': lambda c, x, z, w, d, r, ro: f_pond(c, x, z, min(w, 19), min(d, 15), r, ro),
            'gazebo': f_gazebo, 'playground': lambda c, x, z, w, d, r, ro: f_playground(c, x, z, 11, 9, r, ro),
            'court': lambda c, x, z, w, d, r, ro: f_court(c, x, z, 11, 17, r, ro) if d >= 17 else f_court(c, x, z, 17, 11, r, ro),
            'amphitheatre': lambda c, x, z, w, d, r, ro: f_amphi(c, x, z, 11, 9, r, ro),
            'zen': lambda c, x, z, w, d, r, ro: f_zen(c, x, z, min(w, 15), min(d, 15), r, ro),
            'community': lambda c, x, z, w, d, r, ro: f_community(c, x, z, min(w, 13), min(d, 9), r, ro),
            'dogrun': lambda c, x, z, w, d, r, ro: f_dogrun(c, x, z, 11, 11, r, ro),
            'picnic': None}


# ------------------------------------------------------------------ region dressing
def _fits(cells, x0, z0, w, d):
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            if (x, z) not in cells:
                return False
    return True


def _find_spot(cells, w, d, rng, taken, tries=60):
    xs = [p[0] for p in cells]; zs = [p[1] for p in cells]
    if max(xs) - min(xs) + 1 < w or max(zs) - min(zs) + 1 < d:
        return None
    pts = list(cells)
    for _ in range(tries):
        x, z = rng.choice(pts)
        if all((xx, zz) not in taken for xx in range(x - 1, x + w + 1) for zz in range(z - 1, z + d + 1)) and _fits(cells, x, z, w, d):
            return x, z
    return None


def _winding_path(c, cells, rng, pathblk, taken, branch=True):
    """A meandering trail between two far points of the region (2 wide), plus an optional 1-wide branch."""
    pts = list(cells)
    a = min(pts, key=lambda p: p[0] + p[1] * 0.3)
    b = max(pts, key=lambda p: p[0] + p[1] * 0.3)
    path = set()
    legs = [(a, b)] + ([(min(pts, key=lambda p: p[1]), max(pts, key=lambda p: p[1]))] if branch else [])
    for li, (p, q) in enumerate(legs):
        n = max(abs(q[0] - p[0]), abs(q[1] - p[1]), 1)
        ph, amp = rng.uniform(0, 6.3), rng.uniform(2.0, 5.0)
        for i in range(n + 1):
            t = i / n
            x = p[0] + (q[0] - p[0]) * t
            z = p[1] + (q[1] - p[1]) * t
            # sideways wobble
            nx, nz = -(q[1] - p[1]) / n, (q[0] - p[0]) / n
            off = amp * math.sin(t * 6.28 * 1.5 + ph)
            for k in ((0, 1) if li == 0 else (0,)):
                cx, cz = int(round(x + nx * (off + k))), int(round(z + nz * (off + k)))
                if (cx, cz) in cells and (cx, cz) not in taken:
                    path.add((cx, cz))
    for (x, z) in path:
        clear_col(c, x, z)
        c.set(x, 0, z, pathblk)
    return path


def dress_region(c, cells, ctx, paved=False):
    """Design one park region.  Returns the list of features placed (main first)."""
    rng, city, roles = ctx['rng'], ctx['city'], ctx['roles']
    cells = set(cells)
    if not cells:
        return []
    xs = [p[0] for p in cells]; zs = [p[1] for p in cells]
    centre = ((min(xs) + max(xs)) / 2.0, (min(zs) + max(zs)) / 2.0)
    pv = roles.get('paving') or ['smooth_stone', 'polished_andesite']
    for (x, z) in cells:
        clear_col(c, x, z)
        c.set(x, 0, z, (pv[0] if (x // 3 + z // 3) % 2 else (pv[1] if len(pv) > 1 else 'smooth_stone')) if paved else 'grass_block')
    taken = set()
    # main feature: weighted by the city style, never the same as a park within 70 blocks.  Kept light: one
    # small structure per park (two in a very large one); a paved plaza only gets a fountain or a statue.
    near = {f for (px, pz, f) in ctx['placed'] if math.hypot(px - centre[0], pz - centre[1]) < 70}
    if paved:
        weights = {'fountain_tiered': 3, 'fountain_statue': 3, 'fountain_jets': 2, 'fountain_wall': 1}
    else:
        weights = dict(STYLE.get(city, {}))
        for k in LAWN_FEATURES:
            weights.setdefault(k, 1)
        weights = {k: v for k, v in weights.items() if k in LAWN_FEATURES}
    order = []
    pool = [(k, w_) for k, w_ in weights.items() if k not in near] or list(weights.items())
    while pool:
        tot = sum(w_ for _, w_ in pool)
        r = rng.uniform(0, tot)
        for i, (k, w_) in enumerate(pool):
            r -= w_
            if r <= 0:
                order.append(k); pool.pop(i); break
    placed, spots = [], []
    nfeat = 1 if len(cells) < 3000 else 2
    for k in order:
        if len(placed) >= nfeat:
            break
        mw, md = SIZES[k]
        cand_w = min(max(xs) - min(xs) - 1, {'formal': 15, 'pond': 15, 'zen': 13, 'rose': 13,
                                              'maze_small': 15, 'community': 13}.get(k, mw))
        cand_d = min(max(zs) - min(zs) - 1, {'formal': 15, 'pond': 11, 'zen': 13, 'rose': 13,
                                              'maze_small': 15, 'community': 9}.get(k, md))
        if cand_w < mw or cand_d < md:
            continue
        spot = None
        for (fw, fd) in ((cand_w, cand_d), (mw, md)):
            spot = _find_spot(cells, fw, fd, rng, taken)
            if spot:
                break
        if not spot:
            continue
        w2, d2 = FEATURES[k](c, spot[0], spot[1], fw, fd, rng, roles)
        for x in range(spot[0] - 1, spot[0] + w2 + 1):
            for z in range(spot[1] - 1, spot[1] + d2 + 1):
                taken.add((x, z))
        placed.append(k)
        spots.append((k, spot[0], spot[1], w2, d2))
    if paved:
        _plaza_dressing(c, cells, rng, taken, spots)
    else:
        _lawn_dressing(c, cells, rng, taken, spots)
    _double_flowers(c)
    _link_bridges(c, cells, taken)          # last, so the park's other dressing (and the city's rng) is unchanged
    if placed:
        ctx['placed'].append((centre[0], centre[1], placed[0]))
    return placed


# ------------------------------------------------------------------ ordered dressing: open areas + designed dense zones
def _lawn_free(c, cells, taken, x, z):
    return (x, z) in cells and (x, z) not in taken and c.get(x, 0, z) == M + 'grass_block' and c.get(x, 1, z) is None


def _rect_free(c, cells, taken, x0, z0, w, d):
    return all(_lawn_free(c, cells, taken, x, z) for x in range(x0, x0 + w) for z in range(z0, z0 + d))


def _find_lawn_rect(c, cells, taken, w, d, rng, tries=80):
    pts = sorted(cells)
    for _ in range(tries):
        x, z = rng.choice(pts)
        if _rect_free(c, cells, taken, x, z, w, d):
            return x, z
    return None


def _take(taken, x0, z0, w, d, m=1):
    taken |= {(x, z) for x in range(x0 - m, x0 + w + m) for z in range(z0 - m, z0 + d + m)}


def _ring(x0, z0, w, d, off):
    """Cells of the rectangle ring `off` blocks outside (x0, z0, w, d), clockwise from the NW corner."""
    a, b, e, f = x0 - off, z0 - off, x0 + w - 1 + off, z0 + d - 1 + off
    out = [(x, b) for x in range(a, e + 1)] + [(e, z) for z in range(b + 1, f + 1)]
    out += [(x, f) for x in range(e - 1, a - 1, -1)] + [(a, z) for z in range(f - 1, b, -1)]
    return out


def zone_grove(c, x0, z0, w, d, rng):
    """Tree grove / orchard: one or two species on a loose 4-grid (a block of jitter), shade grass under."""
    kinds = rng.sample(TREES[:5], 2)
    n = 0
    for i, x in enumerate(range(x0 + 1, x0 + w - 1, 4)):
        for j, z in enumerate(range(z0 + 1, z0 + d - 1, 4)):
            tx = min(x0 + w - 2, x + rng.randint(0, 1)); tz = min(z0 + d - 2, z + rng.randint(0, 1))
            tree(c, tx, tz, rng, kinds[(i + j) % 2] if rng.random() < 0.85 else kinds[0])
            n += 1
    if w >= 9 and rng.random() < 0.6:                                     # a fallen log, moss on top
        lz = z0 + d // 2 + rng.choice((-1, 1))
        lx = x0 + w // 2 - 1
        if all(c.get(lx + i, 1, lz) is None for i in range(3)):
            for i in range(3):
                c.set(lx + i, 1, lz, kinds[0][0], {'axis': 'x'})
                if c.inb(lx + i, 2, lz) and c.get(lx + i, 2, lz) is None and i != 2:
                    c.set(lx + i, 2, lz, 'moss_carpet')
    for x in range(x0, x0 + w, 2):                                        # stepping stones through the grove
        z = z0 + d // 2
        if c.get(x, 1, z) is None and c.get(x, 0, z) == M + 'grass_block':
            c.set(x, 0, z, rng.choice(['mossy_cobblestone', 'cobblestone', 'andesite']))
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            if c.get(x, 1, z) is None and c.get(x, 0, z) == M + 'grass_block' and (x + 2 * z) % 5 == 0:
                c.set(x, 1, z, 'fern')
    for _ in range(2):
        rx, rz = rng.randint(x0, x0 + w - 1), rng.randint(z0, z0 + d - 1)
        if c.get(rx, 1, rz) is None and c.get(rx, 0, rz) == M + 'grass_block':
            rock(c, rx, rz, rng)
    return n


def zone_seating(c, x0, z0, rng, size=9):
    """Shaded seating: a gravel square with a bench on each side facing in, a tree at each corner, a lamp."""
    m = size // 2
    cx, cz = x0 + m, z0 + m
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            c.set(x, 0, z, 'gravel')
    for (bx, bz, f) in ((cx, cz - 2, 'south'), (cx, cz + 2, 'north'), (cx - 2, cz, 'east'), (cx + 2, cz, 'west')):
        bench(c, bx, bz, f, 1)
    for (tx, tz) in ((x0 + 1, z0 + 1), (x0 + size - 2, z0 + 1), (x0 + 1, z0 + size - 2), (x0 + size - 2, z0 + size - 2)):
        tree(c, tx, tz, rng, ('oak_log', 'oak_leaves') if rng.random() < 0.6 else rng.choice(TREES[:3]))
    garden_lamp(c, cx - 2, cz - 2)
    for (x, z) in _ring(cx - 2, cz - 2, 5, 5, 1):
        if c.get(x, 1, z) is None and (x + z) % 2 == 0:
            c.set(x, 1, z, 'lily_of_the_valley')


def zone_beds(c, x0, z0, w, d, rng):
    """Raised formal beds: four beds a block high with stone edging, rows of two alternating flowers and a
    low shrub at each bed's outer corner, a gravel cross walk with a centre stone; a lantern post at the walk ends."""
    a, b = rng.sample(FLOWERS, 2)
    edge_blk = rng.choice(['stone_bricks', 'mossy_stone_bricks', 'polished_andesite'])
    cx, cz = x0 + w // 2, z0 + d // 2
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            walk = x == cx or z == cz
            if walk:
                c.set(x, 0, z, 'gravel')
                continue
            rim = x in (x0, x0 + w - 1, cx - 1, cx + 1) or z in (z0, z0 + d - 1, cz - 1, cz + 1)
            c.set(x, 0, z, 'dirt')
            if rim:
                c.set(x, 1, z, edge_blk)
            else:
                c.set(x, 1, z, 'grass_block')
                c.set(x, 2, z, a if (z - z0) % 2 else b)
    c.set(cx, 0, cz, 'chiseled_stone_bricks')
    for (tx, tz) in ((x0, z0), (x0 + w - 1, z0), (x0, z0 + d - 1), (x0 + w - 1, z0 + d - 1)):
        c.set(tx, 2, tz, 'azalea_leaves', LEAF)


def rng_choice(seq, i):
    return seq[i % len(seq)]


def _pond_planting(c, cells, taken, spot):
    """Planting round a pond: ferns and flowers in a ring on the lawn just outside the water."""
    _, x0, z0, w, d = spot
    mix = ['fern', 'blue_orchid', 'fern', 'azure_bluet']
    for off in (0, 1):
        for i, (x, z) in enumerate(_ring(x0, z0, w, d, off)):
            if (x, z) in cells and c.get(x, 0, z) == M + 'grass_block' and c.get(x, 1, z) is None and i % 3 != 2:
                c.set(x, 1, z, mix[(i + off) % 4])
    bank = []
    for x in range(x0, x0 + w):                                 # and inside the pond rect, on the grass rim
        for z in range(z0, z0 + d):
            if c.get(x, 0, z) in (M + 'grass_block', M + 'mud') and c.get(x, 1, z) is None:
                wet = any(c.get(x + a, 0, z + b) == M + 'water' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if wet:
                    bank.append((x, z))
                elif (x + z) % 3 == 0:
                    c.set(x, 1, z, 'fern')
    for i, (x, z) in enumerate(sorted(bank)):                   # bank: rocks and dripleaf in a rhythm
        if i % 7 == 0:
            c.set(x, 1, z, rng_choice(['mossy_cobblestone', 'cobblestone', 'andesite'], i))
        elif i % 7 == 3:
            c.set(x, 1, z, 'big_dripleaf', {'facing': ['north', 'east', 'south', 'west'][i % 4], 'tilt': 'none', 'waterlogged': 'false'})


def _entrances(c, cells, path, taken, rng):
    """Where a trail meets the park edge: a lamp, two planters and a bench grouped round the entrance."""
    ents, done = [], set()
    for (x, z) in sorted(path):
        if any((x + a, z + b) not in cells for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) \
                and all(abs(x - ex) + abs(z - ez) > 6 for ex, ez in done):
            done.add((x, z)); ents.append((x, z))
    for (x, z) in ents:
        roles = ['lamp', 'planter', 'planter', 'bench']
        for r in (1, 2):
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
                if not roles:
                    break
                q = (x + a * r, z + b * r)
                if not _lawn_free(c, cells, taken, *q) or q in path:
                    continue
                k = roles.pop(0)
                if k == 'lamp':
                    garden_lamp(c, *q)
                elif k == 'planter':
                    c.set(q[0], 1, q[1], 'flowering_azalea')
                else:
                    nb = [(q[0] + e, q[1] + f) for e, f in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (q[0] + e, q[1] + f) in path]
                    if nb:
                        e, f = nb[0][0] - q[0], nb[0][1] - q[1]
                        bench(c, q[0], q[1], {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[(e, f)], 1)
                    else:
                        roles.insert(0, k); continue
                taken.add(q)
    return len(ents)


def _trail_borders(c, cells, path, taken, rng):
    """Flower borders along stretches of the trail (every other 5-block stretch), two flowers alternating."""
    a, b = rng.sample(FLOWERS, 2)
    for (x, z) in path:
        for e, f in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + e, z + f)
            if q in path or not _lawn_free(c, cells, taken, *q):
                continue
            if ((q[0] // 5) + (q[1] // 5)) % 2 == 0:
                c.set(q[0], 1, q[1], a if (q[0] + q[1]) % 2 else b)


def _trail_trees(c, cells, path, taken, rng, n):
    """Medium zone: small clusters of 2-3 trees standing three blocks off the trail."""
    sp = sorted(path)
    for (x, z) in rng.sample(sp, min(len(sp), n * 3)):
        if n <= 0:
            break
        side = rng.choice(((3, 0), (-3, 0), (0, 3), (0, -3)))
        kind = rng.choice(TREES)
        got = 0
        for k in range(3):
            tx, tz = x + side[0] + (k * 4 if side[0] == 0 else 0), z + side[1] + (k * 4 if side[1] == 0 else 0)
            if all(_lawn_free(c, cells, taken, tx + a, tz + b) and (tx + a, tz + b) not in path
                   for a in (-1, 0, 1) for b in (-1, 0, 1)):
                tree(c, tx, tz, rng, kind)
                _take(taken, tx, tz, 1, 1, 2)
                got += 1
        n -= 1 if got else 0


def _lawn_dressing(c, cells, rng, taken, spots=()):
    """Park: open lawn (about half), a medium band of trail and trees, and a few dense designed zones
    (grove, shaded seating, flower beds, pond planting, entrance groups).  Density follows lines,
    rings and clusters, never random single blocks."""
    n = len(cells)
    t0 = len(TRUNKS)
    for sp in spots:
        if sp[0] == 'pond':
            _pond_planting(c, cells, taken, sp)
    path = _winding_path(c, cells, rng, 'dirt_path', taken, branch=n > 900)
    taken |= path
    _entrances(c, cells, path, taken, rng)
    _rim_hedges(c, cells, path, taken, rng)
    _mounds(c, cells, taken, rng, max(0, min(3, n // 700)))
    dense = rng.uniform(0.12, 0.24) * n                                    # cells for designed zones
    menu = ['grove', 'seating', 'beds', 'grove', 'seating']
    rng.shuffle(menu)
    used = 0
    for z_ in menu:
        if used >= dense:
            break
        if z_ == 'grove':
            gw, gd = rng.choice(((13, 9), (9, 13), (13, 13), (17, 9)))
            spot = _find_lawn_rect(c, cells, taken, gw, gd, rng)
            if spot:
                zone_grove(c, spot[0], spot[1], gw, gd, rng); _take(taken, spot[0], spot[1], gw, gd); used += gw * gd
        elif z_ == 'seating':
            spot = _find_lawn_rect(c, cells, taken, 9, 9, rng)
            if spot:
                zone_seating(c, spot[0], spot[1], rng); _take(taken, spot[0], spot[1], 9, 9); used += 81
        else:
            bw, bd = rng.choice(((11, 7), (7, 11), (9, 9), (13, 7)))
            spot = _find_lawn_rect(c, cells, taken, bw, bd, rng)
            if spot:
                zone_beds(c, spot[0], spot[1], bw, bd, rng); _take(taken, spot[0], spot[1], bw, bd); used += bw * bd
    _trail_borders(c, cells, path, taken, rng)
    _trail_trees(c, cells, path, taken, rng, max(1, n // 350))
    if n > 1200:
        spot = _find_spot(cells, 4, 5, rng, taken, 30)
        if spot and _rect_free(c, cells, taken, spot[0], spot[1], 4, 5):
            picnic(c, spot[0] + 1, spot[1] + 2)
            _take(taken, spot[0], spot[1], 4, 5, 0)
    for _ in range(max(1, n // 900)):                                     # a rock or two by the trail
        if path:
            px, pz = rng.choice(sorted(path))
            for e, f in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                if _lawn_free(c, cells, taken, px + e, pz + f):
                    rock(c, px + e, pz + f, rng); taken.add((px + e, pz + f)); break
    _understory(c, cells, taken, TRUNKS[t0:], rng)
    _ground_texture(c, cells, rng, TRUNKS[t0:])
    for (x, z) in cells:                                                  # a light sprinkle of grass tufts
        if _lawn_free(c, cells, taken, x, z) and rng.random() < 0.03:
            c.set(x, 1, z, 'short_grass')


def _understory(c, cells, taken, trunks, rng):
    """Layered planting under trees: shrubs and azaleas in the ring two out from the trunk, ferns and grass
    in the ring beyond, tall to short toward the open lawn and paths."""
    for (x, z) in trunks:
        if (x, z) not in cells or rng.random() < 0.25:
            continue
        for (a, b) in _ring(x, z, 1, 1, 1):
            if c.get(a, 1, b) is None and c.get(a, 0, b) == M + 'grass_block' and (a, b) in cells and rng.random() < 0.35:
                c.set(a, 1, b, rng.choice(['fern', 'fern', 'short_grass', 'lily_of_the_valley']))
        for (a, b) in _ring(x, z, 1, 1, 2):
            if (a, b) not in cells or c.get(a, 1, b) is not None or c.get(a, 0, b) != M + 'grass_block':
                continue
            r = rng.random()
            if r < 0.18:
                bush(c, a, b, rng)
            elif r < 0.30:
                c.set(a, 1, b, rng.choice(['azalea', 'flowering_azalea']))
            elif r < 0.50:
                c.set(a, 1, b, 'fern')
        for (a, b) in _ring(x, z, 1, 1, 3):
            if (a, b) in cells and c.get(a, 1, b) is None and c.get(a, 0, b) == M + 'grass_block' and rng.random() < 0.2:
                c.set(a, 1, b, 'short_grass')


def _ground_texture(c, cells, rng, trunks):
    """Ground mix: worn coarse-dirt edges where the trail meets the lawn, a few coarse and rooted patches in
    the trail itself, podzol / rooted dirt / moss under the trees.  Thin strips and canopy shade only, so the
    lawns stay lawn."""
    near_tree = set()
    for (x, z) in trunks:
        for a in range(-2, 3):
            for b in range(-2, 3):
                near_tree.add((x + a, z + b))
    for (x, z) in cells:
        g = c.get(x, 0, z)
        if any(c.get(x + a, 0, z + b) == M + 'water' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            continue                                                       # leave the banks alone (reeds)
        top = c.get(x, 1, z)
        if g == M + 'dirt_path':
            r = rng.random()
            if top is None and r < 0.10:
                c.set(x, 0, z, 'coarse_dirt')
            elif top is None and r < 0.14:
                c.set(x, 0, z, 'rooted_dirt')
            continue
        if g != M + 'grass_block':
            continue
        if top is not None and top not in (M + 'fern', M + 'short_grass', M + 'azalea', M + 'flowering_azalea'):
            continue
        by_path = any(c.get(x + a, 0, z + b) == M + 'dirt_path' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        r = rng.random()
        if by_path and top is None and r < 0.30:
            c.set(x, 0, z, 'coarse_dirt' if r < 0.22 else 'dirt_path')
        elif (x, z) in near_tree:
            if r < 0.30:
                c.set(x, 0, z, 'podzol')
            elif r < 0.40:
                c.set(x, 0, z, 'rooted_dirt')
            elif r < 0.50:
                c.set(x, 0, z, 'moss_block')


def _mounds(c, cells, taken, rng, n):
    """Gentle height: a low grassy mound (one block) with a tree or a flower crown, on open lawn."""
    for _ in range(n):
        mw, md = rng.choice(((9, 7), (7, 9), (11, 7), (7, 7)))
        spot = _find_lawn_rect(c, cells, taken, mw, md, rng, 60)
        if not spot:
            continue
        x0, z0 = spot
        cx, cz = x0 + (mw - 1) / 2.0, z0 + (md - 1) / 2.0
        top = []
        for x in range(x0, x0 + mw):
            for z in range(z0, z0 + md):
                e = ((x - cx) / (mw / 2.0)) ** 2 + ((z - cz) / (md / 2.0)) ** 2
                if e < 0.62:
                    c.set(x, 0, z, 'dirt'); c.set(x, 1, z, 'grass_block')
                    top.append((x, z))
        ix, iz = int(round(cx)), int(round(cz))
        if rng.random() < 0.6:
            tree(c, ix, iz, rng, rng.choice(TREES[:3] + TREES[4:5]), y0=2)
        else:
            mix = rng.sample(FLOWERS, 2)
            for (x, z) in top:
                if abs(x - ix) + abs(z - iz) <= 1:
                    c.set(x, 2, z, mix[(x + z) % 2])
        for (x, z) in top:
            if c.get(x, 2, z) is None and rng.random() < 0.15:
                c.set(x, 2, z, 'short_grass')
        _take(taken, x0, z0, mw, md, 1)


def _rim_hedges(c, cells, path, taken, rng):
    """Edges and enclosure: low hedge runs along part of the park's rim, with gaps; never across a trail."""
    rim, _ = _edge_cells(cells)
    leaf = rng.choice(['oak_leaves', 'azalea_leaves', 'spruce_leaves'])
    run_on, run_off = rng.choice(((10, 5), (8, 6), (12, 4)))
    near_path = {(x + a, z + b) for (x, z) in path for a in range(-3, 4) for b in range(-3, 4)}
    for i, (x, z) in enumerate(rim):
        if i % (run_on + run_off) >= run_on or (x, z) in near_path:
            continue
        if _lawn_free(c, cells, taken, x, z):
            c.set(x, 1, z, leaf, LEAF)
            taken.add((x, z))


def _edge_cells(cells):
    """Cells on the rim of a region, in walking order (sorted by angle around the centre)."""
    xs = [p[0] for p in cells]; zs = [p[1] for p in cells]
    cx, cz = sum(xs) / len(xs), sum(zs) / len(zs)
    rim = [p for p in cells if any((p[0] + a, p[1] + b) not in cells for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    return sorted(rim, key=lambda p: math.atan2(p[1] - cz, p[0] - cx)), (cx, cz)


def _paved_free(c, cells, taken, x, z):
    return (x, z) in cells and (x, z) not in taken and c.get(x, 1, z) is None and c.get(x, 0, z) not in (M + 'water', None)


def _fountain_ring(c, cells, taken, spot, rng):
    """A fountain ringed by benches (mid sides, facing in), shrub planters at the corners, four lamps."""
    _, x0, z0, w, d = spot
    ring = _ring(x0, z0, w, d, 2)
    a, b, e, f = x0 - 2, z0 - 2, x0 + w + 1, z0 + d + 1
    mids = {((a + e) // 2, b): 'south', ((a + e) // 2, f): 'north', (a, (b + f) // 2): 'east', (e, (b + f) // 2): 'west'}
    for (x, z) in ring:
        if not ((x, z) in cells and c.get(x, 1, z) is None):
            continue
        corner = x in (a, e) and z in (b, f)
        if (x, z) in mids:
            bench(c, x, z, mids[(x, z)], 1)
            for s in (-1, 1):                                            # planters either side of each bench
                q = (x + s, z) if z in (b, f) else (x, z + s)
                if q in cells and c.get(q[0], 1, q[1]) is None:
                    c.set(q[0], 0, q[1], 'grass_block'); c.set(q[0], 1, q[1], 'flowering_azalea')
        elif corner:
            c.set(x, 0, z, 'grass_block'); c.set(x, 1, z, 'azalea')
    for (x, z) in ((a - 1, b - 1), (e + 1, b - 1), (a - 1, f + 1), (e + 1, f + 1)):
        if _paved_free(c, cells, taken, x, z):
            lamp(c, x, z)
    _take(taken, x0, z0, w, d, 4)


def _tree_row(c, cells, taken, rng):
    """A row of street trees in pits with seating between, set a little in from one side of the plaza."""
    xs = [p[0] for p in cells]; zs = [p[1] for p in cells]
    opts = [('z', min(zs) + 3), ('z', max(zs) - 3), ('x', min(xs) + 3), ('x', max(xs) - 3)]
    rng.shuffle(opts)
    for ax, k in opts:
        line = sorted(p for p in cells if (p[1] if ax == 'z' else p[0]) == k)
        run = [p for p in line if all(_paved_free(c, cells, taken, p[0] + a, p[1] + b) for a in (-1, 0, 1) for b in (-1, 0, 1))]
        if len(run) < 12:
            continue
        mid = len(run) // 2
        seg = run[max(0, mid - 12): mid + 12]
        kind = rng.choice(TREES[:3])
        face = ('south' if k == min(zs) + 3 else 'north') if ax == 'z' else ('east' if k == min(xs) + 3 else 'west')
        for i, (x, z) in enumerate(seg):
            if i % 5 == 0:
                tree(c, x, z, rng, kind)
            elif i % 5 == 2:
                q = (x, z + (1 if face == 'south' else -1)) if ax == 'z' else (x + (1 if face == 'east' else -1), z)
                if q in cells and c.get(q[0], 1, q[1]) is None:
                    bench(c, q[0], q[1], face, 1)
        for (x, z) in seg:
            _take(taken, x, z, 1, 1, 1)
        return True
    return False


def _plaza_dressing(c, cells, rng, taken, spots=()):
    """Paved plaza: mostly clear paving with one or two focal groups (a fountain ringed by benches and
    planters, a row of street trees with seating) and a calm rhythm of lamps and planters on the rim."""
    pav = {c.get(x, 0, z) for (x, z) in list(cells)[:50]}
    inlay = next((b for b in ('polished_andesite', 'stone_bricks', 'polished_tuff', 'smooth_stone') if M + b not in pav), 'smooth_stone')
    for sp in spots:
        if sp[0].startswith('fountain'):
            _, fx, fz, fw, fd = sp
            for (x, z) in _ring(fx, fz, fw, fd, 3) + _ring(fx, fz, fw, fd, 4):
                if (x, z) in cells and c.get(x, 1, z) is None and c.get(x, 0, z) in pav:
                    c.set(x, 0, z, inlay)
            _fountain_ring(c, cells, taken, sp, rng)
    xs = [p[0] for p in cells]; zs = [p[1] for p in cells]
    band = [p for p in cells if all((p[0] + a, p[1] + b) in cells for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2))
            and not all((p[0] + a, p[1] + b) in cells for a in (-3, -2, -1, 0, 1, 2, 3) for b in (-3, -2, -1, 0, 1, 2, 3))]
    for (x, z) in band:
        if c.get(x, 1, z) is None and c.get(x, 0, z) in pav:
            c.set(x, 0, z, inlay)
    if len(cells) > 400:
        _tree_row(c, cells, taken, rng)
    rim, _ = _edge_cells(cells)
    step = 9
    for i, (x, z) in enumerate(rim):
        if i % step or (x, z) in taken or c.get(x, 1, z) is not None:
            continue
        slot = (i // step) % 4
        inner = [(x + a, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (x + a, z + b) in cells]
        if slot in (0, 2):                                               # shrub planter
            c.set(x, 0, z, 'grass_block'); c.set(x, 1, z, rng.choice(['azalea', 'flowering_azalea']))
        elif slot == 1 and inner:                                        # bench facing into the plaza
            a, b = inner[0][0] - x, inner[0][1] - z
            bench(c, x, z, {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[(a, b)], 1)
        else:
            lamp(c, x, z)
        taken.add((x, z))


# ------------------------------------------------------------------ landmark plots waiting for their building
PLOT_FEATURES = ['community', 'playground', 'court', 'fountain', 'meadow', 'pond', 'lawn']
PLOT_STYLE = {    # which plot features suit each city (first = most likely); every city still mixes them
    'celadon': ['meadow', 'fountain', 'pond', 'community', 'lawn', 'playground'],
    'saffron': ['fountain', 'court', 'meadow', 'playground', 'lawn', 'community'],
    'castelia': ['fountain', 'court', 'playground', 'lawn', 'meadow'],
    'goldenrod': ['playground', 'meadow', 'court', 'fountain', 'community', 'pond'],
    'hearthome': ['meadow', 'pond', 'community', 'fountain', 'lawn'],
    'jubilife': ['court', 'playground', 'fountain', 'lawn', 'meadow'],
    'lilycove': ['pond', 'meadow', 'lawn', 'fountain', 'playground'],
    'mauville': ['court', 'playground', 'fountain', 'lawn', 'community'],
    'nimbasa': ['playground', 'court', 'fountain', 'meadow', 'lawn'],
    'opelucid': ['pond', 'lawn', 'meadow', 'fountain', 'community'],
    'rustboro': ['community', 'pond', 'lawn', 'meadow', 'court'],
    'slateport': ['community', 'playground', 'pond', 'meadow', 'lawn'],
    'veilstone': ['lawn', 'court', 'pond', 'community', 'meadow'],
}


def _frame(c, cells, keep, x0, z0, w, d, rng, kind):
    """Finish round a plot feature, one block outside it: a flower border with shrubs (gardens, courts,
    playgrounds), a paved apron with benches and corner planters (fountains), reeds-and-fern planting (ponds)."""
    if kind == 'fountain':
        _fountain_ring(c, cells, set(keep), ('fountain', x0, z0, w, d), rng)
        for (x, z) in _ring(x0, z0, w, d, 1):
            if (x, z) in cells and (x, z) not in keep and c.get(x, 1, z) is None:
                c.set(x, 0, z, 'polished_andesite')
        return
    if kind == 'pond':
        _pond_planting(c, cells, set(keep), ('pond', x0, z0, w, d))
        return
    a, b = rng.sample(FLOWERS, 2)
    for i, (x, z) in enumerate(_ring(x0, z0, w, d, 1)):
        if (x, z) not in cells or (x, z) in keep or c.get(x, 0, z) != M + 'grass_block' or c.get(x, 1, z) is not None:
            continue
        k = i % 6
        if k in (0, 1, 3, 4):
            c.set(x, 1, z, a if k < 3 else b)
        elif k == 2:
            c.set(x, 1, z, 'azalea')


def dress_plot(c, x0, z0, w, d, ctx, gate=None, keep=()):
    """Fill the inside of a landmark plot (x0, z0, w, d = the lawn inside the plot's rim) with one finished
    piece: a community garden, a playground, a battle court, a fountain plaza, formal flower beds,
    a pond with planting and a path, or a tree grove with a shaded seat; each framed by a border, plus a
    trail from the gate and a few trees.  Big plots get the park treatment instead.  Returns the feature."""
    rng, city = ctx['rng'], ctx['city']
    roles = ctx['roles']
    cells = {(x, z) for x in range(x0, x0 + w) for z in range(z0, z0 + d)}
    for (x, z) in cells:
        clear_col(c, x, z)
        c.set(x, 0, z, 'grass_block')
    keep = set(keep)
    taken = set(keep)
    if w * d >= 1600:
        feats = dress_region(c, cells - keep, ctx)
        return 'park: ' + '+'.join(feats or ['lawn'])
    order = list(PLOT_STYLE.get(city, PLOT_FEATURES))
    n = ctx.setdefault('plot_n', 0)
    ctx['plot_n'] = n + 1
    pick = order[(n + rng.randint(0, 1)) % len(order)]
    sizes = {'community': (13, 9), 'playground': (11, 9), 'court': (17, 11) if w >= d else (11, 17),
             'fountain': (9, 9), 'pond': (min(15, w - 6), min(11, d - 6)),
             'meadow': (min(13, w - 4) | 1, min(9, d - 4) | 1), 'lawn': (min(13, w - 2), min(13, d - 2))}
    fw, fd = sizes[pick]
    if (fw + 4 > w or fd + 4 > d or (pick == 'pond' and (fw < 9 or fd < 7)) or fw < 5 or fd < 5):
        pick = 'fountain' if w >= 13 and d >= 13 else 'meadow'
        fw, fd = sizes[pick]
        if fw < 5 or fd < 5 or fw + 2 > w or fd + 2 > d:
            fw, fd = max(3, w - 2) | 1, max(3, d - 2) | 1
            fw, fd = min(fw, w), min(fd, d)
    fx, fz = x0 + (w - fw) // 2, z0 + (d - fd) // 2
    if keep and any(fx - 1 <= kx <= fx + fw and fz - 1 <= kz <= fz + fd for kx, kz in keep):   # clear of the plaque
        for dz in (2, -2, 3, -3):
            if z0 <= fz + dz and fz + dz + fd <= z0 + d and not any(fx - 1 <= kx <= fx + fw and fz + dz - 1 <= kz <= fz + dz + fd for kx, kz in keep):
                fz += dz; break
    if pick == 'community':
        f_community(c, fx, fz, fw, fd, rng, roles)
    elif pick == 'playground':
        f_playground(c, fx, fz, fw, fd, rng, roles)
    elif pick == 'court':
        f_court(c, fx, fz, fw, fd, rng, roles)
    elif pick == 'fountain':
        f_fountain(c, fx, fz, 9, 9, rng, roles, rng.choice(['fountain_tiered', 'fountain_statue']))
    elif pick == 'pond':
        f_pond(c, fx, fz, fw, fd, rng, roles)
    elif pick == 'meadow':
        zone_beds(c, fx, fz, fw, fd, rng)
    else:
        zone_grove(c, fx, fz, fw, fd, rng)
    _frame(c, cells, keep, fx, fz, fw, fd, rng, pick)
    _take(taken, fx, fz, fw, fd, 3 if pick == 'fountain' else 2)
    # a trail from the gate to the feature
    if gate:
        gx, gz = gate
        tx, tz = fx + fw // 2, fz + fd // 2
        x, z = gx, gz
        while (x, z) != (tx, tz):
            if (x, z) in cells and (x, z) not in keep and c.get(x, 1, z) is None and c.get(x, 0, z) == M + 'grass_block':
                c.set(x, 0, z, 'dirt_path')
            elif fx <= x < fx + fw and fz <= z < fz + fd:
                break
            if abs(tx - x) > abs(tz - z) or (abs(tx - x) == abs(tz - z) and rng.random() < 0.5):
                x += 1 if tx > x else -1
            else:
                z += 1 if tz > z else -1
    # trees: a pair in each of two corners, or a seat under trees where the plot is roomy
    corners = [(x0 + 2, z0 + 2), (x0 + w - 3, z0 + 2), (x0 + 2, z0 + d - 3), (x0 + w - 3, z0 + d - 3)]
    rng.shuffle(corners)
    kind = rng.choice(TREES[:3] + TREES[4:5])
    seat = pick != 'lawn' and w * d >= 500 and _find_lawn_rect(c, cells, taken, 9, 9, rng, 40)
    if seat:
        zone_seating(c, seat[0], seat[1], rng); _take(taken, seat[0], seat[1], 9, 9)
    for (cx, cz) in corners[:2]:
        for (tx, tz) in ((cx, cz), (cx + (4 if cx < x0 + w // 2 else -4), cz)):
            if all(_lawn_free(c, cells, taken, tx + a, tz + b) for a in (-1, 0, 1) for b in (-1, 0, 1)):
                tree(c, tx, tz, rng, kind)
                _take(taken, tx, tz, 1, 1, 2)
    t0 = len(TRUNKS)
    # a bench at the edge facing in, beside a lamp
    for _ in range(30):
        bx, bz = rng.choice(sorted(cells))
        if not _lawn_free(c, cells, taken, bx, bz) or min(bx - x0, x0 + w - 1 - bx, bz - z0, z0 + d - 1 - bz) != 0:
            continue
        f = 'east' if bx == x0 else 'west' if bx == x0 + w - 1 else 'south' if bz == z0 else 'north'
        bench(c, bx, bz, f, 1)
        lx, lz = (bx + 1, bz) if f in ('south', 'north') else (bx, bz + 1)
        if _lawn_free(c, cells, taken, lx, lz):
            garden_lamp(c, lx, lz)
        break
    trunks = [t for t in TRUNKS if t in cells]
    _understory(c, cells, taken, trunks, rng)
    _ground_texture(c, cells, rng, trunks)
    _double_flowers(c)
    _link_bridges(c, cells - keep, taken)   # last, so the plot's other dressing (and the city's rng) is unchanged
    return pick
