"""Room dressing for the city buildings: what makes a floor look lived in, on top of the furniture plans in details.py.

Everything here only fills cells that are still free air (details.free: never the stairwell, lift or doormats) and keeps
a clear step in front of whatever it places, so a dressed floor stays walkable (validate.py cities checks it).
Blocks: vanilla and the furniture mods COBBLEVERSE ships.
"""
import details as D

M = 'minecraft:'
BT = 'beautify:'
CZ = 'cozyhome:'
DIRS = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
WOODS = ['oak', 'spruce', 'birch', 'dark_oak']
NOT_WALL = ('glass', 'air', 'slab', 'stairs', 'door', 'carpet', 'ladder', 'bars', 'pane', 'fence', 'lantern', 'sign',
            'banner', 'leaves', 'water', 'potted', 'azalea', 'bookshelf', '_wall')
STATUES = ['statue_pikachu', 'statue_bulbasaur', 'statue_charmander', 'statue_squirtle']
POTS = ['potted_azalea_bush', 'potted_fern', 'potted_bamboo', 'potted_cactus', 'potted_red_tulip', 'potted_allium',
        'potted_oxeye_daisy', 'potted_blue_orchid']

DOORMATS = (M + 'gray_carpet', M + 'brown_carpet')


def wall(b, x, y, z):
    n = b.get(x, y, z)
    return n is not None and n.startswith(M) and not any(t in n[len(M):] for t in NOT_WALL)


def ceiling(b, x, y, z):
    """Free blocks above the floor cell (x, y, z), itself included."""
    k = 0
    while k < 7 and b.get(x, y + k, z) == M + 'air':
        k += 1
    return k


def wall_spots(b, x0, z0, x1, z1, y):
    """Free cells (x, z, facing) backed by a plain wall two high, looking into the room over two clear cells."""
    out = []
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not D.free(b, x, y, z, 2) or any(b.get(x + a, y, z + c) in DOORMATS for a, c in DIRS.values()):
                continue                                  # (the step beside a doorway stays clear)
            for f, (dx, dz) in DIRS.items():
                if wall(b, x - dx, y, z - dz) and wall(b, x - dx, y + 1, z - dz) \
                        and D.free(b, x + dx, y, z + dz, 2) and D.free(b, x + 2 * dx, y, z + 2 * dz, 2):
                    out.append((x, z, f))
                    break
    return out


# ------------------------------------------------------------------ things against a wall
def w_books(b, x, y, z, f, rng):
    b.set(x, y, z, 'bookshelf')
    b.set(x, y + 1, z, 'bookshelf')


def w_cupboard(b, x, y, z, f, rng):
    b.set(x, y, z, D.HC + rng.choice(WOODS) + '_cupboard', {'facing': f, 'type': rng.choice('12')})
    b.set(x, y + 1, z, rng.choice(POTS))


def w_drawer(b, x, y, z, f, rng):
    b.set(x, y, z, D.HC + rng.choice(WOODS) + '_drawer', {'facing': f, 'shape': 'single', 'type': rng.choice('1234')})
    r = rng.random()
    if r < 0.4:
        D.floor_lamp(b, x, y + 1, z)
    elif r < 0.7:
        b.set(x, y + 1, z, rng.choice(POTS))
    else:
        b.set(x, y + 1, z, BT + 'bookstack', {'facing': f, 'bookstack_model': rng.choice('0123456')})


def w_shelf(b, x, y, z, f, rng):
    D.cabinetry(b, x, y, z, f, rng.choice(['white', 'gray', 'brown']))
    b.set(x, y + 1, z, D.HC + rng.choice(WOODS) + '_shelf', {'facing': f, 'shape': 'single', 'type': rng.choice('12345')})


def w_picture(b, x, y, z, f, rng):                      # a picture frame stands on furniture: it does not hang
    b.set(x, y, z, D.HC + rng.choice(WOODS) + '_drawer', {'facing': f, 'shape': 'single', 'type': rng.choice('1234')})
    b.set(x, y + 1, z, BT + rng.choice(WOODS) + '_picture_frame',
          {'diagonal': 'false', 'facing': f, 'frame_motive': str(rng.randint(0, 12))})


def w_mirror(b, x, y, z, f, rng):
    b.set(x, y + 1, z, CZ + rng.choice(WOODS) + '_wall_mirror', {'facing': f, 'vertical_connection': 'single'})


def w_plant(b, x, y, z, f, rng):
    D.plant(b, x, y, z, rng.choice(['topiary', 'bonsai']))


def w_armchair(b, x, y, z, f, rng):
    b.set(x, y, z, D.CF + rng.choice(['gray', 'brown', 'white', 'blue', 'green']) + '_armchair', {'facing': f})


def w_pc(b, x, y, z, f, rng):
    D.pc(b, x, y, z, f)


def w_fridge(b, x, y, z, f, rng):
    D.fridge(b, x, y, z, f, rng.choice(['light', 'dark']))


def w_statue(b, x, y, z, f, rng):
    b.set(x, y, z, 'chiseled_quartz_block')
    b.set(x, y + 1, z, D.CF + rng.choice(STATUES))


def w_case(b, x, y, z, f, rng):
    D.cabinetry(b, x, y, z, f, rng.choice(['white', 'blue', 'red']))
    D.display_case(b, x, y + 1, z, f)


def w_jukebox(b, x, y, z, f, rng):
    b.set(x, y, z, 'jukebox')
    b.set(x, y + 1, z, rng.choice(POTS))


def w_bench(b, x, y, z, f, rng):
    D.bench(b, x, y, z, f, 1)


def w_cooker(b, x, y, z, f, rng):
    D.stove(b, x, y, z, f)


WALLS = {
    'home': [(w_books, 3), (w_cupboard, 3), (w_drawer, 4), (w_shelf, 2), (w_picture, 5), (w_mirror, 2), (w_plant, 2),
             (w_armchair, 2), (w_jukebox, 1)],
    'office': [(w_books, 4), (w_cupboard, 3), (w_drawer, 3), (w_picture, 4), (w_plant, 3), (w_pc, 2), (w_fridge, 1),
               (w_shelf, 2)],
    'lobby': [(w_picture, 4), (w_plant, 4), (w_armchair, 3), (w_statue, 2), (w_bench, 2), (w_fridge, 2), (w_books, 1)],
    'room': [(w_picture, 4), (w_mirror, 2), (w_drawer, 3), (w_armchair, 2)],
    'mart': [(w_case, 5), (w_shelf, 4), (w_fridge, 2), (w_picture, 1)],
    'cafe': [(w_shelf, 4), (w_picture, 3), (w_plant, 2), (w_jukebox, 1), (w_fridge, 1)],
    'bakery': [(w_shelf, 5), (w_cooker, 2), (w_picture, 2)],
    'florist': [(w_plant, 5), (w_cupboard, 3), (w_shelf, 2)],
    'boutique': [(w_mirror, 4), (w_case, 3), (w_drawer, 2), (w_armchair, 1)],
    'store': [(w_case, 4), (w_shelf, 3), (w_picture, 2), (w_plant, 1)],
}


def walls(b, x0, z0, x1, z1, y, rng, theme, every=3):
    """Furniture and pictures along the walls: about one piece every `every` cells of free wall."""
    spots = wall_spots(b, x0, z0, x1, z1, y)
    n = max(1, len(spots) // every) if spots else 0
    rng.shuffle(spots)
    pool = [p for p, w in WALLS[theme] for _ in range(w)]
    fronts = set()                                    # the step in front of each piece stays clear
    for (x, z, f) in spots:
        if n <= 0:
            break
        dx, dz = DIRS[f]
        if not (D.free(b, x, y, z, 2) and D.free(b, x + dx, y, z + dz, 2)):
            continue
        if (x, z) in fronts:
            continue
        fronts.add((x + dx, z + dz))
        rng.choice(pool)(b, x, y, z, f, rng)
        n -= 1


# ------------------------------------------------------------------ groups standing on the floor
def _cells(x, z, w, d):
    return [(x + i, z + j) for i in range(w) for j in range(d)]


def g_seating(b, x, z, y, rng):                       # 5 x 5
    col = rng.choice(['gray', 'brown', 'white', 'blue', 'green', 'red'])
    D.sofa(b, x + 3, y, z + 4, 'north', col, 3) if D.CCWD['north'] == 'west' else D.sofa(b, x + 1, y, z + 4, 'north', col, 3)
    D.sofa(b, x + 1, y, z, 'south', col, 3) if D.CCWD['south'] == 'east' else D.sofa(b, x + 3, y, z, 'south', col, 3)
    for i in (1, 2, 3):
        D.table(b, x + i, y, z + 2)
    b.set(x, y, z, rng.choice(POTS))
    D.floor_lamp(b, x + 4, y, z + 4)
    D.rug(b, x, z, x + 4, z + 4, y, rng.choice(['light_gray', 'white', 'cyan', 'brown', 'red']))


def g_meeting(b, x, z, y, rng):                       # 5 x 3
    kind = rng.choice(['oak', 'birch', 'white_dark'])
    for i in range(1, 4):
        D.table(b, x + i, y, z + 1, kind)
        D.chair(b, x + i, y, z, 'south', 'black')
        D.chair(b, x + i, y, z + 2, 'north', 'black')
    D.rug(b, x, z, x + 4, z + 2, y, rng.choice(['gray', 'blue', 'cyan', 'green']))


def g_break(b, x, z, y, rng):                         # 5 x 5
    for (i, j) in ((1, 1), (3, 3)):
        D.table(b, x + i, y, z + j, 'oak')
        D.chair(b, x + i - 1, y, z + j, 'east', 'oak')
        D.chair(b, x + i + 1, y, z + j, 'west', 'oak')
    b.set(x + 4, y, z, rng.choice(POTS))
    D.rug(b, x, z, x + 4, z + 4, y, rng.choice(['orange', 'yellow', 'lime']))


def g_lab(b, x, z, y, rng):                           # 5 x 1
    for i in range(5):
        D.cabinetry(b, x + i, y, z, 'south', 'white')
    b.set(x, y + 1, z, 'brewing_stand')
    D.display_case(b, x + 1, y + 1, z, 'south')
    D.monitor(b, x + 2, y + 1, z, 'south')
    b.set(x + 4, y + 1, z, rng.choice(POTS))


def g_planter(b, x, z, y, rng):                       # 3 x 3
    for (cx, cz) in _cells(x, z, 3, 3):
        mid = cz == z + 1
        b.set(cx, y, cz, 'moss_block' if mid else 'polished_andesite')
        b.set(cx, y + 1, cz, rng.choice(['azalea', 'flowering_azalea', 'fern']) if mid else rng.choice(POTS))


def g_statue(b, x, z, y, rng):                        # 3 x 3
    b.set(x + 1, y, z + 1, 'chiseled_quartz_block')
    b.set(x + 1, y + 1, z + 1, D.CF + rng.choice(STATUES))
    D.rug(b, x, z, x + 2, z + 2, y, rng.choice(['red', 'blue', 'yellow']))


def g_books(b, x, z, y, rng):                         # 5 x 1
    for i in range(5):
        w_books(b, x + i, y, z, 'south', rng)


# shop displays, 3 x 1
def s_cases(b, x, z, y, rng):
    col = rng.choice(['white', 'blue', 'red'])
    for i in range(3):
        D.cabinetry(b, x + i, y, z, 'south', col)
        D.display_case(b, x + i, y + 1, z, 'south')


def s_toys(b, x, z, y, rng):
    for i, st in enumerate(rng.sample(STATUES, 3)):
        b.set(x + i, y, z, rng.choice(['yellow', 'red', 'light_blue', 'lime', 'pink']) + '_wool')
        b.set(x + i, y + 1, z, D.CF + st)


def s_books(b, x, z, y, rng):
    for i in range(3):
        b.set(x + i, y, z, 'bookshelf')
        b.set(x + i, y + 1, z, BT + 'bookstack', {'facing': 'south', 'bookstack_model': rng.choice('0123456')})


def s_flowers(b, x, z, y, rng):
    for i in range(3):
        b.set(x + i, y, z, 'moss_block')
        b.set(x + i, y + 1, z, rng.choice(POTS))


def s_food(b, x, z, y, rng):
    for i, n in enumerate(rng.sample(['pumpkin', 'melon', 'hay_block', 'dried_kelp_block', 'honeycomb_block'], 3)):
        b.set(x + i, y, z, n)
    b.set(x + 1, y + 1, z, 'cake', {'bites': '0'})


def s_home(b, x, z, y, rng):
    col = rng.choice(['gray', 'brown', 'white', 'blue'])
    b.set(x, y, z, D.CF + col + '_armchair', {'facing': 'south'})
    b.set(x + 1, y, z, D.HC + rng.choice(WOODS) + '_drawer', {'facing': 'south', 'shape': 'single', 'type': '1'})
    D.floor_lamp(b, x + 1, y + 1, z)
    b.set(x + 2, y, z, D.CF + col + '_armchair', {'facing': 'south'})


def s_kitchen(b, x, z, y, rng):
    D.fridge(b, x, y, z, 'south')
    D.sink(b, x + 1, y, z, 'south')
    D.stove(b, x + 2, y, z, 'south')


def s_clothes(b, x, z, y, rng):
    for i, col in enumerate(rng.sample(['red', 'blue', 'white', 'black', 'yellow', 'pink', 'cyan'], 3)):
        b.set(x + i, y, z, D.HC + rng.choice(WOODS) + '_drawer', {'facing': 'south', 'shape': 'single', 'type': '2'})
        b.set(x + i, y + 1, z, col + '_carpet')


def s_screens(b, x, z, y, rng):
    for i in range(3):
        D.cabinetry(b, x + i, y, z, 'south', 'gray')
        (D.tv if i % 2 == 0 else D.monitor)(b, x + i, y + 1, z, 'south')


# a department store's floors, bottom up: each has its own trade
DEPARTMENTS = [(s_flowers, s_cases), (s_food, s_cases), (s_books, s_screens), (s_clothes, s_cases), (s_toys, s_toys),
               (s_home, s_kitchen), (s_screens, s_cases), (s_food, s_flowers)]

GROUPS = {'seating': (g_seating, 5, 5), 'meeting': (g_meeting, 5, 3), 'break': (g_break, 5, 5), 'lab': (g_lab, 5, 1),
          'planter': (g_planter, 3, 3), 'statue': (g_statue, 3, 3), 'books': (g_books, 5, 1)}


def groups(b, x0, z0, x1, z1, y, rng, names, n):
    """Up to n furniture groups standing clear on the floor, a step from everything else."""
    for name in names * 2:
        if n <= 0:
            return
        fn, w, d = GROUPS[name]
        spots = [(x, z) for x in range(x0 + 1, x1 - w + 1) for z in range(z0 + 1, z1 - d + 1)
                 if D.free(b, x, y, z, 2) and D.area_free(b, _cells(x, z, w, d), y, 2, 1)]
        if spots:
            x, z = rng.choice(spots)
            fn(b, x, z, y, rng)
            n -= 1


def glass_room(b, x0, z0, x1, z1, y, rng):
    """A glazed office in a corner of an open floor (6 x 5 inside), with a doorway and its own furniture."""
    W, DD = 6, 5
    corners = [(x1 - W + 1, z0, -1, 1), (x1 - W + 1, z1 - DD + 1, -1, -1), (x0, z1 - DD + 1, 1, -1)]
    rng.shuffle(corners)
    for (rx, rz, sx, sz) in corners:
        wx = rx - 1 if sx < 0 else rx + W                 # the glass walls, on the sides towards the middle of the floor
        wz = rz + DD if sz > 0 else rz - 1
        box = _cells(min(rx, wx), min(rz, wz), W + 1, DD + 1)
        ahead = [(x, wz + sz) for x in range(rx, rx + W)] + [(wx + sx, z) for z in range(rz, rz + DD)]
        if not all(D.free(b, x, y, z, 2) for x, z in box + ahead):
            continue
        top = min(ceiling(b, x, y, z) for x, z in box)
        line = [(x, wz) for x in range(min(rx, wx), max(rx + W - 1, wx) + 1)] + [(wx, z) for z in range(rz, rz + DD)]
        for x, z in line:
            for k in range(top):
                b.set(x, y + k, z, 'glass')
        dx = rx + W // 2 - 1
        D.way_through(b, [(dx, wz), (dx + 1, wz)], y, False)
        kind = rng.choice(['meeting', 'boss', 'lounge', 'lab'])
        if kind == 'boss':
            D.desk(b, rx + 2, y, rz + 1, 'south', rng.choice(['oak', 'spruce', 'dark_oak']))
            D.monitor(b, rx + 2, y + 1, rz + 1, 'south')
            D.chair(b, rx + 2, y, rz + 2, 'north', 'black')
        elif kind == 'lounge':
            b.set(rx + 1, y, rz + 2, D.CF + 'blue_armchair', {'facing': 'east'})
            D.table(b, rx + 2, y, rz + 2)
            b.set(rx + 3, y, rz + 2, D.CF + 'blue_armchair', {'facing': 'west'})
        elif kind == 'meeting':
            g_meeting(b, rx, rz + 1, y, rng)
        else:
            g_lab(b, rx, rz + 2, y, rng)
        walls(b, rx, rz, rx + W - 1, rz + DD - 1, y, rng, 'office', 4)
        return True
    return False


# ------------------------------------------------------------------ whole floors
OFFICE_THEMES = [['seating', 'planter'], ['meeting', 'books'], ['break', 'planter'], ['lab', 'meeting'], ['books', 'seating'],
                 ['statue', 'seating']]
LOBBY_THEMES = [['planter', 'seating', 'statue'], ['statue', 'planter', 'seating'], ['seating', 'break', 'planter']]


def office(b, x0, z0, x1, z1, y, rng):
    groups(b, x0, z0, x1, z1, y, rng, rng.choice(OFFICE_THEMES), 3)
    walls(b, x0, z0, x1, z1, y, rng, 'office', 3)


def lobby(b, x0, z0, x1, z1, y, rng):
    groups(b, x0, z0, x1, z1, y, rng, rng.choice(LOBBY_THEMES), 3)
    walls(b, x0, z0, x1, z1, y, rng, 'lobby', 3)


def store(b, x0, z0, x1, z1, y, rng, floor):
    """A department-store floor: aisles of the floor's own trade between the counters."""
    kinds = DEPARTMENTS[floor % len(DEPARTMENTS)]
    n = 0
    for az in range(z0 + 2, z1 - 1, 3):
        for ax in range(x0 + 2, x1 - 3, 5):
            if D.area_free(b, _cells(ax, az, 3, 1), y, 2, 1):
                kinds[n % 2](b, ax, az, y, rng)
                n += 1
    walls(b, x0, z0, x1, z1, y, rng, 'store', 4)


SHOP_DISPLAYS = {'mart': (s_cases, s_food), 'bakery': (s_food,), 'florist': (s_flowers,), 'boutique': (s_clothes, s_cases)}


def shop(b, x0, z0, x1, z1, y, rng, kind):
    disp = SHOP_DISPLAYS.get(kind) or ()
    n = 0
    for az in range(z0 + 2, z1, 2):
        for ax in range(x0 + 1, x1 - 2, 4):
            if disp and n < 4 and D.area_free(b, _cells(ax, az, 3, 1), y, 2, 1):
                disp[n % len(disp)](b, ax, az, y, rng)
                n += 1
            elif kind == 'cafe' and D.area_free(b, _cells(ax, az, 3, 1), y, 2, 1):
                D.table(b, ax + 1, y, az, 'oak')
                D.chair(b, ax, y, az, 'east', 'oak')
                D.chair(b, ax + 2, y, az, 'west', 'oak')
    walls(b, x0, z0, x1, z1, y, rng, kind if kind in WALLS else 'boutique', 2)
