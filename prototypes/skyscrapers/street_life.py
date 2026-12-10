"""The streets of a city, all for walking (there are hardly any cars in Pokemon), and the finishing pass that makes it
feel lived in (build_cities_dense.build_city): street furniture, flower beds down the middle of the wide streets, market
stalls, people, and the department store's shop front.

People are vanilla villagers with a trade set, so they stroll the pavements and open doors; nothing of COBBLEVERSE's is
copied. All seeded by the city, so a rebuild gives the same streets.
"""
import build_cities as BC
import details as D
import parks as PK
from nbt_io import Byte, Int, Float, List

M = 'minecraft:'

# What a city's streets are paved with, after its style guide (prototypes/city-layouts): two blocks in a check, and the
# band along both sides.
PAVING = {'castelia': ('smooth_stone', 'polished_andesite', 'polished_deepslate'),
          'celadon': ('polished_diorite', 'smooth_stone', 'polished_andesite'),
          'goldenrod': ('packed_mud', 'mud_bricks', 'bricks'),
          'hearthome': ('smooth_sandstone', 'cut_sandstone', 'bricks'),
          'jubilife': ('stone_bricks', 'polished_andesite', 'polished_deepslate'),
          'lilycove': ('polished_diorite', 'smooth_stone', 'smooth_sandstone'),
          'mauville': ('smooth_stone', 'polished_andesite', 'smooth_quartz'),
          'nimbasa': ('smooth_sandstone', 'cut_sandstone', 'brown_terracotta'),
          'opelucid': ('smooth_stone', 'light_gray_concrete', 'prismarine_bricks'),
          'rustboro': ('stone_bricks', 'cobblestone', 'smooth_stone'),
          'saffron': ('stone_bricks', 'andesite', 'smooth_stone'),
          'slateport': ('smooth_stone', 'andesite', 'spruce_planks'),
          'veilstone': ('smooth_stone', 'stone_bricks', 'mossy_stone_bricks')}


def paving(city, x, z):
    a, b, _ = PAVING[city]
    return a if (x // 2 + z // 2) % 2 else b


# ------------------------------------------------------------------ streets that meet
def street_cells(rect, ns):
    """(x, z, across, along) of a street rect."""
    x0, z0, w, d = rect
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            yield x, z, (x - x0 if ns else z - z0), (z - z0 if ns else x - x0)


def walk_width(across):
    return 2 if across >= 9 else 1


def carriageway(rect, ns):
    across = rect[2] if ns else rect[3]
    sw = walk_width(across)
    return {(x, z) for x, z, o, t in street_cells(rect, ns) if sw <= o < across - sw}


def join_streets(c, occ, streets, city):
    """Crossings and T-junctions: the way runs through the other street's border, and a street that stops a few blocks
    short of the next one is carried on to it (T-09). Returns the rects [x, z, w, d] of the open middle of every street."""
    W, _, Z = c.size
    inb = lambda p: 0 <= p[0] < W and 0 <= p[1] < Z
    roads = [carriageway(r, ns) for r, ns, k in streets]
    everything = set().union(*roads) if roads else set()

    def pave(p):
        if not inb(p):
            return
        c.set(p[0], 0, p[1], paving(city, *p))
        PK.clear_col(c, p[0], p[1], 1, 6)
        occ[p] = 'street'

    for mine in roads:
        for p in mine:
            if inb(p) and c.get(p[0], 0, p[1]) != M + paving(city, *p):
                pave(p)
    walks = [(min(x for x, z in m), min(z for x, z in m), max(x for x, z in m), max(z for x, z in m)) for m in roads]
    for (rect, ns, kind), mine in zip(streets, roads):
        across = rect[2] if ns else rect[3]
        sw = walk_width(across)
        x0, z0, w, d = rect
        for end in (0, 1):
            step = -1 if end == 0 else 1
            lane = range(sw, across - sw)
            at = lambda o, k: (x0 + o, (z0 if end == 0 else z0 + d - 1) + step * k) if ns else \
                ((x0 if end == 0 else x0 + w - 1) + step * k, z0 + o)
            reach = None
            for k in range(1, 13):
                row = [at(o, k) for o in lane]
                if not all(inb(p) for p in row) or any(occ.get(p) not in (None, 'street', 'park', 'plaza') for p in row):
                    break
                if any(p in everything and p not in mine for p in row):
                    reach = k
                    break
            if reach:
                for k in range(1, reach):
                    for o in lane:
                        pave(at(o, k))
                run = [at(o, k) for k in range(1, reach) for o in lane]
                if run:
                    walks.append((min(p[0] for p in run), min(p[1] for p in run), max(p[0] for p in run), max(p[1] for p in run)))
    return [[x0, z0, x1 - x0 + 1, z1 - z0 + 1] for x0, z0, x1, z1 in walks]


def components(cells):
    cells = set(cells)
    out = []
    while cells:
        st = [cells.pop()]
        q = list(st)
        while q:
            a, b = q.pop()
            for p in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                if p in cells:
                    cells.remove(p)
                    q.append(p)
                    st.append(p)
        out.append(st)
    return sorted(out, key=len, reverse=True)


def connect_streets(c, occ, city):
    """Every street that meets no other gets a three-wide path to the nearest one, over ground nothing stands on; one that
    ends on a paved square is left, as that is where it leads.  Returns how many paths."""
    W, _, Z = c.size
    paths = 0
    done = set()                                                     # streets already seen to
    while True:
        comps = [k for k in components(p for p, tag in occ.items() if tag == 'street') if len(k) > 8]
        todo = [k for k in comps[1:] if done.isdisjoint(k)]
        if not todo:
            break
        yard = todo[-1]
        start = set(yard)
        main = set(comps[0]).union(*[k for k in comps[1:] if k is not yard])
        done.add(yard[0])
        if any(occ.get((x + a, z + b)) == 'plaza' for x, z in yard for a in (-1, 0, 1) for b in (-1, 0, 1)):
            continue

        def open_(p):
            x, z = p
            if not (0 <= x < W and 0 <= z < Z) or occ.get(p) in ('special', 'building', 'water'):
                return False
            if any(c.get(x, y, z) not in (None, M + 'air') for y in (1, 2)):
                return c.get(x, 1, z) is not None and any(t in c.get(x, 1, z) for t in ('fence', 'azalea', 'grass', 'tulip', 'poppy', 'daisy', 'allium')) \
                    and c.get(x, 2, z) in (None, M + 'air')
            return c.get(x, 0, z) not in (None, M + 'water') and all(c.get(x, y, z) != M + 'air' for y in (1, 2, 3))
        prev = {p: None for p in start}
        queue = list(start)
        hit = None
        for p in queue:
            if p in main:
                hit = p
                break
            if len(prev) > 60000:
                break
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (p[0] + a, p[1] + b)
                if q not in prev and (q in main or open_(q)):
                    prev[q] = p
                    queue.append(q)
        if hit is None:
            continue
        path = []
        p = hit
        while p is not None:
            path.append(p)
            p = prev[p]
        for (x, z) in path:
            for a in (-1, 0, 1):
                for b in (-1, 0, 1):
                    q = (x + a, z + b)
                    if q in start or q in main or not ((a, b) == (0, 0) or open_(q)):
                        continue
                    c.set(q[0], 0, q[1], paving(city, *q))
                    PK.clear_col(c, q[0], q[1], 1, 2)
                    occ[q] = 'street'
        paths += 1
    return paths


# ------------------------------------------------------------------ the streets themselves
def kerb_piece(c, cells, inward, rng, roles, flowers):
    """Street furniture on three kerb cells in a row; `inward` is the side they face."""
    (x0, z0), (x1, z1), (x2, z2) = cells
    kind = rng.choice(['bench', 'bench', 'planter', 'planter', 'bikes', 'post', 'statue', 'news'])
    along = 'ew' if z0 == z2 else 'ns'
    if kind == 'bench':
        names = ['left', 'middle', 'right']
        dx, dz = D.DIRS[D.CCWD[inward]]
        order = cells if (x2 - x0) * dx + (z2 - z0) * dz > 0 else cells[::-1]
        for (x, z), s in zip(order, names):
            c.set(x, 1, z, D.HC + 'bench', {'facing': inward, 'shape': s, 'waterlogged': 'false'})
    elif kind == 'planter':
        for k, (x, z) in enumerate(cells):
            c.set(x, 0, z, 'grass_block')
            c.set(x, 1, z, 'azalea' if k == 1 else rng.choice(flowers))
    elif kind == 'bikes':
        for (x, z) in cells:
            c.set(x, 1, z, 'iron_bars')
    elif kind == 'post':
        D.litter_bin(c, x0, 1, z0)
        c.set(x1, 1, z1, 'red_concrete')
        c.set(x1, 2, z1, 'polished_blackstone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    elif kind == 'statue':
        c.set(x1, 1, z1, 'polished_andesite')
        c.set(x1, 2, z1, D.CF + rng.choice(['statue_pikachu', 'statue_bulbasaur', 'statue_charmander', 'statue_squirtle']))
        for (x, z) in (cells[0], cells[2]):
            c.set(x, 0, z, 'grass_block')
            c.set(x, 1, z, rng.choice(flowers))
    else:                                                        # a newspaper stand
        c.set(x0, 1, z0, 'bookshelf')
        c.set(x1, 1, z1, 'spruce_slab', {'type': 'top', 'waterlogged': 'false'})
        c.set(x1, 2, z1, D.HC + 'stackable_book', {'books': '4', 'facing': inward})
        c.set(x2, 1, z2, 'bookshelf')


def island(c, cell, t, mid, ns, border, rng, flowers):
    """A bed of flowers down the middle of a wide street, seven long and three wide, with a tree or a statue in it, a lamp
    at each end and a bench either side."""
    for k in range(7):
        for o in (mid - 1, mid, mid + 1):
            x, z = cell(o, t + k)
            c.set(x, 0, z, border if o != mid or k in (0, 6) else 'grass_block')
    for k in (0, 6):
        PK.lamp(c, *cell(mid, t + k))
    for k in (1, 2, 4, 5):
        x, z = cell(mid, t + k)
        c.set(x, 1, z, 'azalea' if k in (2, 4) and rng.random() < 0.5 else rng.choice(flowers))
    x, z = cell(mid, t + 3)
    if rng.random() < 0.75:
        BC.tree(c, x, z, rng.choice(['oak', 'birch', 'cherry']))
    else:
        c.set(x, 0, z, border)
        c.set(x, 1, z, 'polished_andesite')
        c.set(x, 2, z, D.CF + rng.choice(['statue_pikachu', 'statue_bulbasaur', 'statue_charmander', 'statue_squirtle']))
    for o, face in ((mid - 1, 'west' if ns else 'north'), (mid + 1, 'east' if ns else 'south')):
        dx, dz = D.DIRS[D.CCWD[face]]
        ends = [cell(o, t + 2), cell(o, t + 4)]
        x, z = ends[0] if (ends[1][0] - ends[0][0]) * dx + (ends[1][1] - ends[0][1]) * dz > 0 else ends[1]
        D.bench(c, x, 1, z, face, 3)


def dress_streets(c, streets, rng, city, flowers):
    """The wide streets' furniture, along their sides between the lamps, and the flower beds down their middles."""
    W, _, Z = c.size
    n = {'kerb': 0, 'islands': 0}
    roads = [carriageway(r, ns) for r, ns, k in streets]
    for i, (rect, ns, kind) in enumerate(streets):
        x0, z0, w, d = rect
        across, length = (w, d) if ns else (d, w)
        if across < 9:
            continue
        cell = lambda o, t: (x0 + o, z0 + t) if ns else (x0 + t, z0 + o)
        others = set().union(*[r for j, r in enumerate(roads) if j != i])
        crossing = [any(cell(o, t) in others for o in range(-1, across + 1)) for t in range(length)]
        near = lambda t, m: any(crossing[max(0, t - m):t + m + 1])
        for t in range(2, length - 4, 4):
            if near(t + 1, 3):
                continue
            for o, inward in ((1, ('east' if ns else 'south')), (across - 2, ('west' if ns else 'north'))):
                cells = [cell(o, t + k) for k in range(3)]
                if all(0 <= x < W and 0 <= z < Z and all(c.get(x, y, z) is None for y in (1, 2)) for x, z in cells) \
                        and rng.random() < 0.45:
                    kerb_piece(c, cells, inward, rng, None, flowers)
                    n['kerb'] += 1
        mid, t = across // 2, rng.randint(10, 14)
        while t + 7 < length - 10:
            bed = [cell(o, t + k) for o in range(mid - 2, mid + 3) for k in range(-1, 8)]
            if not near(t + 3, 8) and all(0 <= x < W and 0 <= z < Z and all(c.get(x, y, z) is None for y in range(1, 6)) for x, z in bed):
                island(c, cell, t, mid, ns, PAVING[city][2], rng, flowers)
                n['islands'] += 1
                t += 32
            else:
                t += 1
    return n


# ------------------------------------------------------------------ market stalls
# The keeper's job block, built into the counter (the villager beside it takes it for work and mans the stall by day), and
# the small things that lie on the counter either side of it: never a whole block.
STALLS = {'farmer': (('composter', {'level': '0'}), [('potted_red_tulip', None), ('potted_allium', None), ('potted_azalea_bush', None)]),
          'fisherman': (('barrel', {'facing': 'up', 'open': 'false'}), [(D.HC + 'salmon_trophy', None), ('sea_pickle', {'pickles': '2', 'waterlogged': 'false'}), ('lantern', None)]),
          'butcher': (('smoker', {'facing': None, 'lit': 'false'}), [('cake', {'bites': '0'}), ('candle', None)]),
          'shepherd': (('loom', {'facing': None}), [('red_carpet', None), ('cyan_carpet', None), ('yellow_carpet', None)]),
          'librarian': (('lectern', {'facing': None, 'has_book': 'false', 'powered': 'false'}),
                        [('beautify:bookstack', None), ('candle', None)]),
          'cartographer': (('cartography_table', None), [('beautify:bookstack', None), ('lantern', None), ('potted_fern', None)]),
          'fletcher': (('fletching_table', None), [('potted_bamboo', None), ('candle', None)])}


def away_from_buildings(occ):
    """(x, z) -> the side that looks away from the nearest building (north where there is none near)."""
    built = {p for p, tag in occ.items() if tag in ('building', 'special')}

    def face(x, z):
        for r in range(1, 31):                                   # rings outward
            near = [(a, b) for a in range(-r, r + 1) for b in ((-r, r) if abs(a) < r else range(-r, r + 1)) if (x + a, z + b) in built]
            if near:
                a, b = min(near, key=lambda p: (p[0] ** 2 + p[1] ** 2, p))
                return ('west' if a > 0 else 'east') if abs(a) > abs(b) else ('north' if b > 0 else 'south')
        return 'north'
    return face


def stall_cell(x, z, face):
    """(i, j) -> (x, z) of a stall centred on (x + 2, z + 1): i along its counter, j from the counter (0) to the back (2)."""
    cx, cz = x + 2, z + 1
    fx, fz = D.DIRS[face]
    rx, rz = -fz, fx                                             # (north: east)
    return lambda i, j: (cx + rx * (i - 2) - fx * (j - 1), cz + rz * (i - 2) - fz * (j - 1))


def stall(c, cell, face, trade, rng, colour):
    """A 5 x 3 market stall: posts, a striped canopy, a counter with small wares round the keeper's job block, the keeper
    behind it.  `cell`: stall_cell."""
    for i in (0, 4):
        for j in (0, 2):
            x, z = cell(i, j)
            for y in (1, 2):
                c.set(x, y, z, 'spruce_fence')
    for i in range(5):
        for j in range(3):
            x, z = cell(i, j)
            c.set(x, 3, z, (colour if i % 2 == 0 else 'white') + '_wool')
    (job, props), wares = STALLS[trade]
    wares = rng.sample(wares, 2)
    for i in (1, 2, 3):
        x, z = cell(i, 0)
        if i == 2:
            c.set(x, 1, z, job, {k: (D.OPP[face] if v is None else v) for k, v in props.items()} if props else None)
            continue
        c.set(x, 1, z, 'spruce_planks')
        name, p = wares[i // 2]
        if name == 'beautify:bookstack':
            p = {'facing': face, 'bookstack_model': str(rng.randint(0, 6))}
        elif name == 'candle':
            p = {'candles': str(rng.randint(1, 4)), 'lit': 'false', 'waterlogged': 'false'}
        elif name == 'lantern':
            p = {'hanging': 'false', 'waterlogged': 'false'}
        elif name.endswith('_trophy'):
            p = {'facing': face, 'waterlogged': 'false'}
        c.set(x, 2, z, name, p)
    x, z = cell(2, 1)
    return x, z, face, trade


def battle_courts(c, occ, rng, want):
    """Pokemon battle courts (parks.f_court) on open ground, until the city has `want` more.  Returns their rects."""
    W, _, Z = c.size
    out = []
    ground = ('plaza', 'pocket', 'park')
    low = {None} | {M + n for n in PK.SOFT}
    ok = {p for p, tag in occ.items() if tag in ground and c.get(p[0], 0, p[1]) not in (M + 'water', None)
          and all(c.get(p[0], y, p[1]) in low for y in range(1, 6))}
    for (w, d) in ((17, 11), (11, 17), (15, 9), (9, 15)):
        spots = sorted(p for p in ok if p[0] < W - w - 1 and p[1] < Z - d - 1)
        rng.shuffle(spots)
        for (x, z) in spots:
            if len(out) >= want:
                return out
            if any(abs(x - a) < 50 and abs(z - b) < 50 for a, b, _, _ in out):
                continue
            cells = [(x + i, z + j) for i in range(-1, w + 1) for j in range(-1, d + 1)]
            if all(p in ok for p in cells):
                for p in cells:
                    PK.clear_col(c, p[0], p[1], 1, 6)
                PK.f_court(c, x, z, w, d, rng, {})
                for i in range(w):
                    for j in range(d):
                        occ[(x + i, z + j)] = 'court'
                out.append((x, z, w, d))
    return out


def market(c, occ, rng, want):
    """Stalls on open ground (squares and courtyards first, then lawns), well apart.  Returns their keepers' (x, z, face, trade)."""
    W, _, Z = c.size
    soft = (None,)
    spots = [(x, z) for x in range(2, W - 8) for z in range(2, Z - 6) if occ.get((x, z)) in ('plaza', 'pocket')]
    lawns = [(x, z) for x in range(2, W - 8) for z in range(2, Z - 6) if occ.get((x, z)) == 'park']
    rng.shuffle(spots)
    rng.shuffle(lawns)
    spots += lawns                                              # a city with no square holds its market in the park
    out, at, n = [], [], 0
    away = away_from_buildings(occ)
    kinds = sorted(STALLS)
    rng.shuffle(kinds)
    colours = ['red', 'blue', 'yellow', 'green', 'orange', 'cyan']
    for (x, z) in spots:
        if len(out) >= want:
            break
        if any(abs(x - a) < 12 and abs(z - b) < 9 for a, b in at):
            continue
        face = away(x + 2, z + 1)
        cell = stall_cell(x, z, face)
        if all(occ.get(p) in ('plaza', 'pocket', 'park') and c.get(p[0], 0, p[1]) not in (M + 'water', None)
               and all(c.get(p[0], y, p[1]) in soft for y in (1, 2, 3)) for p in (cell(i, j) for i in range(-1, 6) for j in range(-2, 5))):
            out.append(stall(c, cell, face, kinds[n % len(kinds)], rng, rng.choice(colours)))
            at.append((x, z))
            n += 1
    return out


# ------------------------------------------------------------------ people
LOOKS = ['plains', 'plains', 'savanna', 'taiga', 'snow', 'jungle', 'desert', 'swamp']
TRADES = ['none', 'none', 'nitwit', 'librarian', 'cartographer', 'farmer', 'fisherman', 'cleric', 'shepherd', 'butcher']


def person(x, y, z, rng, trades=TRADES, yaw=None):
    trade = rng.choice(trades)
    turn = rng.randint(-180, 179)
    return ((x + 0.5, float(y), z + 0.5),
            {'id': 'minecraft:villager', 'PersistenceRequired': Byte(1), 'Xp': Int(1), 'Health': Float(20.0),
             'Rotation': List(5, [Float(float(turn if yaw is None else yaw)), Float(0.0)]),
             'VillagerData': {'type': 'minecraft:' + rng.choice(LOOKS), 'profession': 'minecraft:' + trade, 'level': Int(2)}})


def people(c, occ, buildings, keepers, rng):
    """Stallkeepers, somebody on the ground floor of every building, and passers-by on the streets and squares."""
    W, _, Z = c.size
    for (x, z, face, trade) in keepers:
        c.entities.append(person(x, 1, z, rng, [trade], {'south': 0, 'west': 90, 'north': 180, 'east': -90}[face]))
    indoors = 0
    for b in buildings:
        cells = [(x, z) for x in range(b['x'] + 2, b['x'] + b['w'] - 2) for z in range(b['z'] + 2, b['z'] + b['d'] - 2)
                 if c.get(x, 1, z) == M + 'air' and c.get(x, 2, z) == M + 'air' and c.get(x, 3, z) is not None
                 and c.get(x, 0, z) not in (None, M + 'grass_block')]
        for _ in range(2 if b['w'] * b['d'] > 700 else 1):
            if cells:
                x, z = rng.choice(cells)
                c.entities.append(person(x, 1, z, rng))
                indoors += 1
    open_ = [(x, z) for x in range(3, W - 3) for z in range(3, Z - 3)
             if occ.get((x, z)) in ('street', 'plaza', 'path', 'pocket', 'park') and c.get(x, 1, z) is None and c.get(x, 2, z) is None
             and c.get(x, 0, z) not in (None, M + 'grass_block', M + 'water')]
    rng.shuffle(open_)
    want = max(12, min(45, W * Z // 2000))
    at = []
    for (x, z) in open_:
        if len(at) >= want:
            break
        if all(abs(x - a) + abs(z - b) >= 12 for a, b in at):
            at.append((x, z))
            c.entities.append(person(x, 1, z, rng))
    return {'outdoors': len(at), 'indoors': indoors, 'stalls': len(keepers)}


# ------------------------------------------------------------------ the department store's front
FONT = {'D': ['##.', '#.#', '#.#', '#.#', '##.'], 'E': ['###', '#..', '##.', '#..', '###'], 'P': ['##.', '#.#', '##.', '#..', '#..'],
        'T': ['###', '.#.', '.#.', '.#.', '.#.'], 'S': ['###', '#..', '###', '..#', '###'], 'O': ['###', '#.#', '#.#', '#.#', '###'],
        'R': ['##.', '#.#', '##.', '#.#', '#.#']}


def ball(x, y, r):
    """The block of a Poke Ball disc at offset (x, y) from its centre, or None outside it."""
    q = x * x + y * y
    if q > (r + 0.4) ** 2:
        return None
    if q <= 1.5:
        return 'sea_lantern'
    if q <= 5.5 or abs(y) == 0:
        return 'black_concrete'
    return 'red_concrete' if y > 0 else 'white_concrete'


def store_front(b, rect, top):
    """Signs on a department store that can't be missed: DEPT STORE in lit letters across the top two floors, a Poke Ball
    on the roof and on both side walls, and a red and white awning with a red carpet to the doors."""
    x0, z0, w, d = rect
    W, H, Z = b.size
    cx = x0 + w // 2
    # the lettered panel, one block proud of the wall; facing north, so a reader's right is west: letters run towards -x
    half, y1 = 11, top - 1
    y0 = y1 - 12
    for x in range(cx - half, cx + half + 1):
        for y in range(y0, y1 + 1):
            b.set(x, y, z0 - 1, 'red_concrete')
            edge = x in (cx - half, cx + half) or y in (y0, y1)
            b.set(x, y, z0 - 2, 'white_concrete' if edge else 'red_concrete')
    for text, yt in (('DEPT', y1 - 1), ('STORE', y1 - 7)):
        x = cx + (len(text) * 4 - 1) // 2
        for ch in text:
            for j, row in enumerate(FONT[ch]):
                for i, px in enumerate(row):
                    if px == '#':
                        b.set(x - i, yt - j, z0 - 2, 'sea_lantern')
            x -= 4
    # the roof ball, seen from the front and the back
    r, cy = 6, top + 8
    for dx in range(-r, r + 1):
        for dy in range(-r, r + 1):
            blk = ball(dx, dy, r)
            if blk and b.inb(cx + dx, cy + dy, z0 + 2):
                for dz in (1, 2):
                    b.set(cx + dx, cy + dy, z0 + dz, blk)
    for y in range(top + 1, cy - r + 1):
        for dx in (-1, 0, 1):
            b.set(cx + dx, y, z0 + 2, 'gray_concrete')
    # the side walls
    r, cy, cz = 5, top - 9, z0 + d // 2
    for sx in (x0 - 1, x0 + w):
        for dz in range(-r, r + 1):
            for dy in range(-r, r + 1):
                blk = ball(dz, dy, r)
                if blk and b.inb(sx, cy + dy, cz + dz):
                    b.set(sx, cy + dy, cz + dz, blk)
    # the street front: awning and carpet
    for x in range(x0, x0 + w):
        if b.inb(x, 5, z0 - 2):
            b.set(x, 5, z0 - 2, ('red' if (x - x0) % 4 < 2 else 'white') + '_wool')
    for z in range(0, z0 - 2):
        for x in (cx - 1, cx):
            if b.get(x, 1, z) is None:
                b.set(x, 1, z, 'red_carpet')
    for x in (cx - 4, cx + 3):                                   # a lit pillar either side of the doors
        for y in (1, 2, 3):
            b.set(x, y, 0, 'red_concrete')
        b.set(x, 4, 0, 'sea_lantern')


def forecourt(c, occ, rect, face, roles, reach=14):
    """Paves the ground from a store's front to the street it faces, with a carpet up the middle and lamps at the sides."""
    x0, z0, w, d = rect
    W, _, Z = c.size
    dx, dz = D.DIRS[face]
    ns = dz != 0
    line = range(x0, x0 + w) if ns else range(z0, z0 + d)
    edge = {'north': z0, 'south': z0 + d - 1, 'west': x0, 'east': x0 + w - 1}[face]
    cell = lambda a, k: (a, edge + dz * k) if ns else (edge + dx * k, a)
    inb = lambda p: 0 <= p[0] < W and 0 <= p[1] < Z
    depth = None
    for k in range(1, reach):
        p = cell(line[len(line) // 2], k)
        if not inb(p):
            break
        if occ.get(p) == 'street':
            depth = k
            break
    if depth is None:
        return
    pave = (roles.get('paving') or ['smooth_stone'])[0]
    mid = line[len(line) // 2]
    for k in range(1, depth):
        for a in line:
            p = cell(a, k)
            if not inb(p) or occ.get(p) in ('street', 'building', 'water'):
                continue
            PK.clear_col(c, p[0], p[1])
            c.set(p[0], 0, p[1], pave)
            if a in (mid - 1, mid):
                c.set(p[0], 1, p[1], 'red_carpet')
            occ[p] = 'plaza'
    for a in (line[2], line[-3]):
        p = cell(a, max(1, depth // 2))
        if inb(p) and occ.get(p) == 'plaza':
            PK.lamp(c, p[0], p[1])
