"""Detail kit for the skyscraper prototypes: facade trim, frontage props,
roof access housing, roof clutter, and furniture.

Every function works on a gen_skyscrapers.Build `b` in template coordinates
(front = north, z = 0 is the street).  Furniture states and their facing
conventions were taken from COBBLEVERSE templates:
  * cobblefurnies sofas/cabinetry/fridges/sinks/plaques, handcrafted benches:
    `facing` = the side the front (seat, doors) looks at;
  * multi-piece sofas and benches run left -> right towards CCW(facing);
  * beds: `facing` points at the head; double-bed halves run left -> right
    towards CW(facing);
  * cobblemon's monitor, pc and healing machine are the odd ones out: their `facing` is the way their user looks, so the
    screen is on the opposite side (monitor, pc and healing_machine below take the side the screen is on).
Only ids that exist in the pack's mod jars are used (validate.py checks).
"""
import random

M = 'minecraft:'
CF = 'cobblefurnies:'
HC = 'handcrafted:'
CM = 'cobblemon:'
CZ = 'cozyhome:'

DIRS = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
CWD = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
CCWD = {v: k for k, v in CWD.items()}
OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
LEAF = {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'}
WALLPOST = {'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none', 'waterlogged': 'false'}


def stair(facing, half='bottom'):
    return {'facing': facing, 'half': half, 'shape': 'straight', 'waterlogged': 'false'}


def slab(kind='bottom'):
    return {'type': kind, 'waterlogged': 'false'}


def is_air(b, x, y, z):
    n = b.get(x, y, z)
    return n == M + 'air'


def free(b, x, y, z, h=1):
    """Furniture may stand here: air, not kept clear, and not the only way between two walls (or pieces of furniture)."""
    if (x, z) in b.noplace or (x, y, z) in b.keep:
        return False
    return all(is_air(b, x, y + k, z) for k in range(h)) and not narrow(b, x, y, z)


def narrow(b, x, y, z):
    """A one-wide passage: something on two opposite sides, open on the other two."""
    shut = lambda a, c: not walked(b.get(x + a, y, z + c))
    e, w, n, s = shut(1, 0), shut(-1, 0), shut(0, -1), shut(0, 1)
    return (e and w and not n and not s) or (n and s and not e and not w)


def walked(n):
    return n is None or n == M + 'air' or n.endswith(('_carpet', '_door'))


def keep_clear(b, xs, zs, y):
    """Nothing is ever put on these floor cells: a doorway and the step either side of it."""
    b.keep |= {(x, y, z) for x in xs for z in zs}


def doors(b, x, y, z, name, facing):
    """Double doors at (x, z) and the next cell east (or south, in an east or west wall); the way in is kept clear."""
    ns = facing in ('north', 'south')
    for i in (0, 1):
        xx, zz = (x + i, z) if ns else (x, z + i)
        hinge = 'left' if (i == 0) == (facing in ('north', 'east')) else 'right'
        for k, half in ((0, 'lower'), (1, 'upper')):
            b.set(xx, y + k, zz, name, {'facing': facing, 'half': half, 'hinge': hinge, 'open': 'false', 'powered': 'false'})
    if ns:
        keep_clear(b, (x, x + 1), range(z - 2, z + 3), y)
    else:
        keep_clear(b, range(x - 2, x + 3), (z, z + 1), y)


def way_through(b, cells, y, along_x):
    """An open doorway through a wall: `cells` (x, z) of it; along_x if one walks through it along x."""
    for (x, z) in cells:
        for k in (0, 1):
            b.set(x, y + k, z, 'air')
        keep_clear(b, range(x - 2, x + 3) if along_x else (x,), (z,) if along_x else range(z - 2, z + 3), y)


def area_free(b, cells, y, h=2, margin=1):
    """All cells (and a ring of `margin` around them) are air for h blocks."""
    xs = [c[0] for c in cells]; zs = [c[1] for c in cells]
    for x in range(min(xs) - margin, max(xs) + margin + 1):
        for z in range(min(zs) - margin, max(zs) + margin + 1):
            if not free(b, x, y, z, h):
                return False
    return True


# ===================================================================== furniture
def sofa(b, x, y, z, facing, color='gray', n=2):
    dx, dz = DIRS[CCWD[facing]]
    types = {1: ['single'], 2: ['left', 'right'], 3: ['left', 'middle', 'right']}[n]
    for i, t in enumerate(types):
        b.set(x + dx * i, y, z + dz * i, CF + color + '_sofa', {'facing': facing, 'type': t, 'waterlogged': 'false'})


def bench(b, x, y, z, facing, n=3):
    dx, dz = DIRS[CCWD[facing]]
    shapes = {1: ['single'], 2: ['left', 'right'], 3: ['left', 'middle', 'right']}[n]
    for i, s in enumerate(shapes):
        b.set(x + dx * i, y, z + dz * i, HC + 'bench', {'facing': facing, 'shape': s, 'waterlogged': 'false'})


def bed(b, x, y, z, facing, wood='birch', color='white', sheet='light_blue'):
    """Single fancy bed: head at (x,z), foot behind it (away from facing)."""
    dx, dz = DIRS[facing]
    b.set(x, y, z, HC + wood + '_fancy_bed', {'color': color, 'facing': facing, 'occupied': 'false', 'part': 'head', 'shape': 'single'})
    b.set(x - dx, y, z - dz, HC + wood + '_fancy_bed', {'color': sheet, 'facing': facing, 'occupied': 'false', 'part': 'foot', 'shape': 'single'})


def plant(b, x, y, z, kind='topiary'):
    if kind == 'topiary':
        b.set(x, y, z, CF + 'mini_topiary', {'half': 'lower'}); b.set(x, y + 1, z, CF + 'mini_topiary', {'half': 'upper'})
    elif kind == 'bonsai':
        b.set(x, y, z, CF + 'bonsai_plant', {'half': 'lower'}); b.set(x, y + 1, z, CF + 'bonsai_plant', {'half': 'upper'})
    else:
        b.set(x, y, z, CF + 'potted_pothos', {'facing': 'south'})


def cabinetry(b, x, y, z, facing, color='white'):
    b.set(x, y, z, CF + color + '_cabinetry', {'facing': facing, 'shape': 'default', 'waterlogged': 'false'})


def table(b, x, y, z, kind='white_dark'):
    b.set(x, y, z, CF + kind + '_table', {'east': 'false', 'north': 'false', 'south': 'false', 'west': 'false', 'waterlogged': 'false'})


def chair(b, x, y, z, facing, kind='white'):
    b.set(x, y, z, CF + kind + '_chair', {'facing': facing})


def floor_lamp(b, x, y, z, color='white'):
    b.set(x, y, z, CF + color + '_lamp', {'facing': 'north', 'lit': 'true', 'mount_type': 'floor', 'powered': 'false'})


def monitor(b, x, y, z, facing):
    """`facing`: the side its screen is on."""
    b.set(x, y, z, CM + 'monitor', {'facing': OPP[facing], 'screen': 'off'})


def pc(b, x, y, z, facing):
    """`facing`: the side its screen is on."""
    facing = OPP[facing]
    b.set(x, y, z, CM + 'pc', {'facing': facing, 'natural': 'false', 'on': 'false', 'part': 'bottom', 'waterlogged': 'false'})
    b.set(x, y + 1, z, CM + 'pc', {'facing': facing, 'natural': 'false', 'on': 'false', 'part': 'top', 'waterlogged': 'false'})


def desk(b, x, y, z, facing, wood='oak', color='gray'):
    b.set(x, y, z, HC + wood + '_desk', {'color': color, 'facing': facing, 'waterlogged': 'false'})


def tv(b, x, y, z, facing):
    b.set(x, y, z, CF + 'tv', {'facing': facing, 'channel': '1'})


def fridge(b, x, y, z, facing, tone='light'):
    b.set(x, y, z, CF + tone + '_fridge', {'facing': facing, 'open': 'false'})
    b.set(x, y + 1, z, CF + tone + '_freezer', {'facing': facing, 'open': 'false'})


def sink(b, x, y, z, facing, color='white'):
    b.set(x, y, z, CF + color + '_sink', {'connected_left': 'false', 'connected_right': 'false', 'facing': facing, 'waterlogged': 'false'})


def stove(b, x, y, z, facing, color='white'):
    b.set(x, y, z, CF + color + '_stove', {'connected_left': 'false', 'connected_right': 'false', 'cooking': 'false', 'facing': facing,
                                           'has_pot': 'false', 'lid': 'true', 'pot_color': 'red', 'waterlogged': 'false'})


def plaque(b, x, y, z, facing, color='gray'):
    b.set(x, y, z, CM + color + '_plaque', {'face': 'wall', 'facing': facing, 'waterlogged': 'false'})


def healing_machine(b, x, y, z, facing):
    b.set(x, y, z, CM + 'healing_machine', {'charge': '5', 'facing': OPP[facing], 'natural': 'false'})


def litter_bin(b, x, y, z):
    """A pot for litter: a cauldron would be a villager's job."""
    b.set(x, y, z, 'decorated_pot', {'cracked': 'false', 'facing': 'north', 'waterlogged': 'false'})


def display_case(b, x, y, z, facing):
    b.set(x, y, z, CM + 'display_case', {'facing': facing, 'item_facing': facing})


LOOT = {'bedroom': 'bca:general/bedroom', 'kitchen': 'bca:general/kitchen', 'sitting': 'bca:general/sittingroom',
        'attic': 'bca:general/attic', 'workshop': 'bca:general/workshop', 'garden': 'bca:general/gardening',
        'pokecenter': 'bca:general/pokecenter', 'potions': 'bca:general/potions'}


def loot(b, x, y, z, kind, facing='north', container='chest', seed=None):
    """A real chest / barrel with a BCA loot table (the ones COBBLEVERSE's BCA houses use)."""
    from nbt_io import Long
    if seed is None:
        seed = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (len(b.b) * 2654435761)
    nbt = {'id': 'minecraft:' + container, 'LootTable': LOOT[kind], 'LootTableSeed': Long(seed & 0x7fffffffffffffff)}
    if container == 'chest':
        b.set(x, y, z, 'chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'}, nbt=nbt)
    else:
        b.set(x, y, z, 'barrel', {'facing': facing, 'open': 'false'}, nbt=nbt)


def loot_in_corner(b, x0, z0, x1, z1, y, kind, container='barrel'):
    """Put one loot container in the first free room corner (facing into the room)."""
    for (x, z, f) in ((x0, z0, 'south'), (x1, z0, 'south'), (x0, z1, 'north'), (x1, z1, 'north')):
        if free(b, x, y, z, 2) and free(b, x, y, z + (1 if f == 'south' else -1)):
            loot(b, x, y, z, kind, f, container)
            return True
    return False


def rug(b, x0, z0, x1, z1, y, color):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if is_air(b, x, y, z):
                b.set(x, y, z, M + color + '_carpet')


# ===================================================================== interiors
def desk_cluster(b, x, y, z, rng, color='gray'):
    """2 desks facing south with chairs and monitors; needs a free 2x2 + margin."""
    cells = [(x, z), (x + 1, z), (x, z + 1), (x + 1, z + 1)]
    if not area_free(b, cells, y, 2, 1):
        return False
    for i in (0, 1):
        desk(b, x + i, y, z, 'south', color=color)
        monitor(b, x + i, y + 1, z, 'south')
        chair(b, x + i, y, z + 1, 'north', rng.choice(['white', 'gray', 'black']))
    return True


def office_floor(b, x0, z0, w, d, y, rng, rich):
    """Desk clusters on a 5-grid; rich floors add a meeting table, lounge and plants."""
    import interiors as IN
    if rich or rng.random() < 0.6:
        IN.glass_room(b, x0 + 1, z0 + 1, x0 + w - 2, z0 + d - 2, y, rng)
    placed = 0
    step = 5 if rich else 7
    for gx in range(x0 + 2, x0 + w - 3, step):
        for gz in range(z0 + 2, z0 + d - 3, step if rich else 6):
            if desk_cluster(b, gx, y, gz, rng):
                placed += 1
    if rich:
        loot_in_corner(b, x0 + 1, z0 + 1, x0 + w - 2, z0 + d - 2, y, 'sitting')        # supplies cupboard
    for (px, pz) in ((x0 + 1, z0 + 1), (x0 + w - 2, z0 + 1), (x0 + 1, z0 + d - 2), (x0 + w - 2, z0 + d - 2)):
        if free(b, px, y, pz, 2):
            plant(b, px, y, pz, 'topiary' if rich else 'pothos')
    if rich:
        # meeting table along the back wall, chairs on both sides
        tz = z0 + d - 4
        for tx in range(x0 + 3, x0 + w - 6, 3):
            cells = [(tx + i, tz + j) for i in range(3) for j in (-1, 0, 1)]
            if area_free(b, cells, y, 2, 0) and all(free(b, c[0], y, c[1] + 2, 2) for c in cells[:3]):
                for i in range(3):
                    table(b, tx + i, y, tz)
                    chair(b, tx + i, y, tz - 1, 'south', 'black'); chair(b, tx + i, y, tz + 1, 'north', 'black')
                break
        # lounge: sofa pair + floor lamp near a window
        lx, lz = x0 + w - 4, z0 + 2
        if area_free(b, [(lx - 1, lz), (lx, lz), (lx - 1, lz + 2), (lx, lz + 2)], y, 2, 0):
            sofa(b, lx, y, lz, 'south', 'gray', 2)
            table(b, lx - 1, y, lz + 1); table(b, lx, y, lz + 1)
            floor_lamp(b, lx + 1, y, lz) if free(b, lx + 1, y, lz) else None
    IN.office(b, x0, z0, x0 + w - 1, z0 + d - 1, y, rng)
    return placed


def flat(b, fx0, fx1, zw, zc, y, facing_out, rng):
    """Furnish one apartment between party walls fx0..fx1 (exclusive walls),
    window wall at zw, corridor wall at zc (door at fx0+3).  facing_out is the
    direction of the window (north or south)."""
    s = -1 if facing_out == 'north' else 1          # +1 = towards the window when going zw-ward
    inn = OPP[facing_out]                            # looking into the flat, away from window
    v = lambda k: zw - s * k                         # k-th row in from the window (1 = by the window)
    u = lambda k: fx0 + k                            # k-th column
    width = fx1 - fx0 - 1
    if width < 5:
        return
    door_u = 3
    # kitchen along the west party wall
    if free(b, u(1), y, v(1), 2): fridge(b, u(1), y, v(1), 'east')
    if free(b, u(1), y, v(2)): cabinetry(b, u(1), y, v(2), 'east', 'white')
    if free(b, u(1), y, v(3)): sink(b, u(1), y, v(3), 'east')
    if free(b, u(1), y, v(4)): stove(b, u(1), y, v(4), 'east')
    # dining: small table + 2 chairs
    if free(b, u(2), y, v(3)) and free(b, u(2), y, v(4)):
        table(b, u(2), y, v(3), rng.choice(['oak', 'birch', 'white_dark']))
        chair(b, u(2), y, v(4), facing_out, rng.choice(['oak', 'birch', 'white']))
    # bed by the window on the east side, nightstand next to it
    if free(b, u(5), y, v(1)) and free(b, u(5), y, v(2)):
        bed(b, u(5), y, v(1), facing_out, wood=rng.choice(['birch', 'oak', 'spruce']),
            color='white', sheet=rng.choice(['light_blue', 'gray', 'white', 'brown', 'light_gray']))
    if free(b, u(4), y, v(1)):
        b.set(u(4), y, v(1), HC + 'oak_nightstand', {'color': 'white', 'facing': inn, 'waterlogged': 'false'})
    # living: sofa facing a TV
    if free(b, u(4), y, v(4)) and free(b, u(5), y, v(4)):
        sofa(b, u(5) if facing_out == 'north' else u(4), y, v(4), facing_out,
             rng.choice(['gray', 'white', 'brown', 'light_gray', 'black']), 2)
    if free(b, u(5), y, v(3)):
        tv(b, u(5), y, v(3), inn)
    rug(b, u(4), min(v(2), v(3)), u(4), max(v(2), v(3)), y, rng.choice(['light_gray', 'white', 'brown', 'gray']))
    if free(b, u(2), y, v(1), 2):
        plant(b, u(2), y, v(1), 'pothos')
    if rng.random() < 0.25 and free(b, u(4), y, v(5)) and free(b, u(4), y, v(4)):
        loot(b, u(4), y, v(5), 'bedroom', facing_out)
    import interiors as IN
    IN.walls(b, fx0 + 1, min(zw, zc) + 1, fx1 - 1, max(zw, zc) - 1, y, rng, 'home', 2)


def store_floor(b, x0, z0, w, d, y, rng, ground, floor=0):
    """Display-case aisles, a cashier counter with a monitor and some plants."""
    import interiors as IN
    for ax in range(x0 + 3, x0 + w - 4, 10):              # every other aisle; the floor's own trade fills the rest
        for az in range(z0 + 3, z0 + d - 8, 4):
            cells = [(ax + i, az) for i in range(3)]
            if area_free(b, cells, y, 2, 1):
                for i in range(3):
                    cabinetry(b, ax + i, y, az, 'south', 'white')
                    display_case(b, ax + i, y + 1, az, 'south')
    cx, cz = x0 + 2, z0 + 3
    if area_free(b, [(cx, cz), (cx, cz + 1), (cx, cz + 2)], y, 2, 0):
        for k in range(3):
            cabinetry(b, cx, y, cz + k, 'east', 'white')
        monitor(b, cx, y + 1, cz + 1, 'west')                       # towards the till's staff side
    loot_in_corner(b, x0 + 1, z0 + d - 3, x0 + w - 2, z0 + d - 2, y, 'pokecenter')      # stock room barrel
    for (px, pz) in ((x0 + 1, z0 + d - 2), (x0 + w - 2, z0 + d - 2)):
        if free(b, px, y, pz, 2):
            plant(b, px, y, pz, 'topiary')
    IN.store(b, x0, z0, x0 + w - 1, z0 + d - 1, y, rng, floor)


# ===================================================================== exterior trim
def ledges(b, x0, z0, w, d, ys, blk, props=None):
    """Projecting 1-block ledge ring around a footprint at each y (only into empty cells)."""
    for y in ys:
        for x in range(x0 - 1, x0 + w + 1):
            for z in range(z0 - 1, z0 + d + 1):
                if x0 <= x < x0 + w and z0 <= z < z0 + d:
                    continue
                if b.inb(x, y, z) and b.get(x, y, z) is None:
                    b.set(x, y, z, blk, props)


def cornice(b, x0, z0, w, d, y, stairs_blk):
    """Upside-down stairs ring, 1 block out, backs against the wall."""
    for x in range(x0 - 1, x0 + w + 1):
        for z in range(z0 - 1, z0 + d + 1):
            if x0 <= x < x0 + w and z0 <= z < z0 + d:
                continue
            if not b.inb(x, y, z) or b.get(x, y, z) is not None:
                continue
            if z < z0: f = 'south'
            elif z >= z0 + d: f = 'north'
            elif x < x0: f = 'east'
            else: f = 'west'
            b.set(x, y, z, stairs_blk, stair(f, 'top'))


def pilasters(b, x0, z0, w, d, y0, y1, blk, every, sides=('N', 'S', 'E', 'W')):
    """Projecting vertical piers every `every` blocks (and at corners)."""
    runs = []
    if 'N' in sides: runs += [(x, z0 - 1) for x in range(x0, x0 + w, every)] + [(x0 + w - 1, z0 - 1)]
    if 'S' in sides: runs += [(x, z0 + d) for x in range(x0, x0 + w, every)] + [(x0 + w - 1, z0 + d)]
    if 'W' in sides: runs += [(x0 - 1, z) for z in range(z0, z0 + d, every)] + [(x0 - 1, z0 + d - 1)]
    if 'E' in sides: runs += [(x0 + w, z) for z in range(z0, z0 + d, every)] + [(x0 + w, z0 + d - 1)]
    for (x, z) in runs:
        for y in range(y0, y1 + 1):
            if b.inb(x, y, z) and b.get(x, y, z) is None:
                b.set(x, y, z, blk)


def downpipe(b, x, z, y0, y1):
    """Retired: a chain column down a facade read in game as a thin stream of water running off the
    roof.  Kept as a no-op so the builders' calls stay put."""
    return


def wall_banner(b, x, y, z, facing, color):
    if b.inb(x, y, z) and b.get(x, y, z) in (None, M + 'air'):
        b.set(x, y, z, color + '_wall_banner', {'facing': facing})


def vestibule(b, cx, z, y=1, glass='glass', roof='smooth_quartz_slab', depth=2, width=4):
    """Glass airlock in front of a double door: reads as a revolving-door entrance."""
    x0 = cx - width // 2
    for dz in range(1, depth + 1):
        for x in range(x0 - 1, x0 + width + 1):
            zz = z - dz
            edge = x in (x0 - 1, x0 + width)
            for k in (1, 2, 3):
                if edge:
                    b.set(x, y - 1 + k, zz, glass)
                elif dz == depth:
                    b.set(x, y - 1 + k, zz, 'air' if (k < 3 and x in (cx - 1, cx)) else glass)
                else:
                    b.set(x, y - 1 + k, zz, 'air')
            b.set(x, y + 3, zz, roof, slab('bottom') if 'slab' in roof else None)
    # outer doors
    b.set(cx - 1, y, z - depth, 'birch_door', {'facing': 'north', 'half': 'lower', 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    b.set(cx - 1, y + 1, z - depth, 'birch_door', {'facing': 'north', 'half': 'upper', 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    b.set(cx, y, z - depth, 'birch_door', {'facing': 'north', 'half': 'lower', 'hinge': 'right', 'open': 'false', 'powered': 'false'})
    b.set(cx, y + 1, z - depth, 'birch_door', {'facing': 'north', 'half': 'upper', 'hinge': 'right', 'open': 'false', 'powered': 'false'})


def frontage(b, W, depth, cx, rng, keep=4, style='plaza'):
    """Street furniture in the template's own front strip (z 0..depth-1):
    planters, benches, a bin, a bike rack and bollards."""
    y = 1
    left = [x for x in range(1, cx - keep)]
    right = [x for x in range(cx + keep + 1, W - 1)]
    # bollards along the kerb in front of the entrance
    for x in (cx - keep, cx + keep):                 # bollards mark the entrance, the gap stays wide open
        if b.inb(x, y, 0) and b.get(x, y, 0) is None:
            b.set(x, y, 0, 'andesite_wall', WALLPOST)
    zb = max(1, depth - 2)   # one row out from the building: the row along the facade stays a clear walkway
    def put_run(xs):
        if len(xs) < 4:
            return
        x = xs[0]
        # planter (3 long) with shrubs and flowers
        for i in range(3):
            if x + i in xs:
                b.set(x + i, 0, zb, 'grass_block')
                b.set(x + i, y, zb, rng.choice(['azalea', 'flowering_azalea', 'poppy', 'oxeye_daisy', 'allium']) if i != 1 else 'azalea')
        x += 4
        if x + 2 in xs:
            bench(b, x, y, zb, 'north', 3); x += 3
        if x in xs:
            litter_bin(b, x, y, zb); x += 2
        if x + 2 in xs and rng.random() < 0.6:
            for i in range(3):
                b.set(x + i, y, zb, 'iron_bars')       # bike rack
    put_run(left)
    put_run(right)


# ===================================================================== roof access
def roof_access(b, x0, z0, y_floor, yr, wall, roof_blk='smooth_stone_slab'):
    """Stair/elevator housing in the NW corner of a roof (x0,z0 = roof corner on
    the parapet line).  A ladder rises from the top floor (standing y = y_floor+1)
    through the roof; the door opens east onto the roof.  Returns the keep-out box."""
    lx, lz = x0 + 1, z0 + 1
    # clear the approach on the top floor
    for k in (1, 2, 3):
        if b.get(lx + 1, y_floor + k, lz) not in (None,) and y_floor + k < yr:
            b.set(lx + 1, y_floor + k, lz, 'air')
    for y in range(y_floor + 1, yr + 3):
        b.set(lx, y, lz, 'ladder', {'facing': 'east', 'waterlogged': 'false'})
    b.set(x0, yr, lz, wall)                                  # full block behind the ladder at roof level
    # housing walls 4 x 3, interior = ladder cell + landing cell
    for x in range(x0, x0 + 4):
        for z in range(z0, z0 + 3):
            inner = z == z0 + 1 and x in (x0 + 1, x0 + 2)
            for k in (1, 2, 3):
                y = yr + k
                if inner:
                    if x == x0 + 2:
                        b.set(x, y, z, 'air')
                else:
                    b.set(x, y, z, wall)
            b.set(x, yr + 4, z, roof_blk, slab('bottom') if 'slab' in roof_blk else None)
    b.set(x0 + 2, yr, z0 + 1, b.get(x0 + 2, yr, z0 + 1) or 'smooth_stone')
    b.set(x0 + 3, yr + 1, z0 + 1, 'spruce_door', {'facing': 'east', 'half': 'lower', 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    b.set(x0 + 3, yr + 2, z0 + 1, 'spruce_door', {'facing': 'east', 'half': 'upper', 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    b.set(x0 + 2, yr + 3, z0 + 1, 'sea_lantern')
    b.set(x0 + 3, yr + 3, z0 + 2, 'lantern', {'hanging': 'false', 'waterlogged': 'false'}) if b.get(x0 + 3, yr + 3, z0 + 2) is None else None
    return (x0, z0, x0 + 5, z0 + 3)       # keep-out incl. the door apron


def helipad(b, rect, yr, keep):
    """9x9 pad in the corner diagonally opposite the access housing; H, white
    edge line, sea-lantern edge lights.  Returns the reserved cells or None."""
    x0, z0, w, d = rect
    if w < 15 or d < 15:
        return None
    px1, pz1 = x0 + w - 2, z0 + d - 2
    px0, pz0 = px1 - 8, pz1 - 8
    cx, cz = px0 + 4, pz0 + 4
    cells = set()
    for x in range(px0, px1 + 1):
        for z in range(pz0, pz1 + 1):
            edge = x in (px0, px1) or z in (pz0, pz1)
            blk = 'white_concrete' if edge else 'gray_concrete'
            if edge and ((x - px0) % 4 == 0) and ((z - pz0) % 4 == 0):
                blk = 'sea_lantern'
            if (x in (cx - 2, cx + 2) and abs(z - cz) <= 3) or (z == cz and abs(x - cx) <= 2):
                blk = 'yellow_concrete'
            b.set(x, yr, z, blk)
            cells.add((x, z))
    return cells


# ===================================================================== roof clutter
def roof_clutter(b, rect, yr, keep, rng, reserved=(), level=1.0, solar=True, skylights=False, roof_blk=None):
    """AC units, vents, a dish, solar rows and skylights in free roof cells."""
    x0, z0, w, d = rect
    kx0, kz0, kx1, kz1 = keep
    res = set(reserved)

    def ok(x, z, margin=1):
        for xx in range(x - margin, x + margin + 1):
            for zz in range(z - margin, z + margin + 1):
                if not (x0 + 1 <= xx <= x0 + w - 2 and z0 + 1 <= zz <= z0 + d - 2):
                    return False
                if kx0 - 1 <= xx <= kx1 + 1 and kz0 - 1 <= zz <= kz1 + 1:
                    return False
                if (xx, zz) in res or b.get(xx, yr + 1, zz) is not None:
                    return False
                rb = b.get(xx, yr, zz)
                if rb is None or any(t in rb for t in ('glass', 'ladder', 'lantern', 'concrete')) and rb != roof_blk:
                    return False
        return True

    def spot(sw, sd, tries=40):
        for _ in range(tries):
            x = rng.randint(x0 + 2, max(x0 + 2, x0 + w - 2 - sw))
            z = rng.randint(z0 + 2, max(z0 + 2, z0 + d - 2 - sd))
            if all(ok(x + i, z + j, 1 if (i in (0, sw - 1) or j in (0, sd - 1)) else 0) for i in range(sw) for j in range(sd)):
                return x, z
        return None

    area = (w - 2) * (d - 2)
    n_ac = max(1, int(area / 110 * level))
    for _ in range(n_ac):
        s = spot(2, 1)
        if s:
            for i in range(2):
                b.set(s[0] + i, yr + 1, s[1], 'smooth_stone')
                b.set(s[0] + i, yr + 2, s[1], 'iron_trapdoor', {'facing': 'north', 'half': 'bottom', 'open': 'false', 'powered': 'false', 'waterlogged': 'false'})
            res |= {(s[0] + i, s[1]) for i in range(2)}
    for _ in range(max(1, int(area / 160 * level))):
        s = spot(1, 1)
        if s:
            b.set(s[0], yr + 1, s[1], 'polished_andesite')
            b.set(s[0], yr + 2, s[1], 'stone_brick_wall', WALLPOST)
            res.add(s)
    if rng.random() < 0.7 * level:                    # satellite dish
        s = spot(3, 3)
        if s:
            x, z = s[0] + 1, s[1] + 1
            b.set(x, yr + 1, z, 'iron_bars')
            for i in (-1, 0, 1):
                for j in (-1, 0, 1):
                    if (i, j) != (0, 0):
                        b.set(x + i, yr + 2, z + j, 'smooth_quartz_slab', slab('top' if abs(i) + abs(j) == 2 else 'bottom'))
            b.set(x, yr + 2, z, 'white_concrete')
            b.set(x, yr + 3, z, 'end_rod', {'facing': 'up'})
            res |= {(x + i, z + j) for i in (-1, 0, 1) for j in (-1, 0, 1)}
    if solar and rng.random() < 0.8 * level:          # solar rows
        rows = 0
        for _ in range(3):
            s = spot(5, 1)
            if s:
                for i in range(5):
                    b.set(s[0] + i, yr + 1, s[1], 'daylight_detector', {'inverted': 'false', 'power': '0'})
                res |= {(s[0] + i, s[1]) for i in range(5)}
                rows += 1
    if skylights:
        for _ in range(2):
            s = spot(3, 2)
            if s:
                for i in range(3):
                    for j in range(2):
                        b.set(s[0] + i, yr, s[1] + j, 'glass')
                        res.add((s[0] + i, s[1] + j))
    return res


def terrace_planters(b, x0, z0, w, d, yr, inner, rng):
    """Planter boxes and benches on a setback terrace ring (outer rect minus inner)."""
    ix0, iz0, iw, idd = inner
    for (x, z) in ((x0 + 1, z0 + 1), (x0 + w - 2, z0 + 1), (x0 + 1, z0 + d - 2), (x0 + w - 2, z0 + d - 2)):
        if b.get(x, yr + 1, z) is None and not (ix0 <= x < ix0 + iw and iz0 <= z < iz0 + idd):
            b.set(x, yr + 1, z, 'moss_block')
            b.set(x, yr + 2, z, 'azalea_leaves', LEAF)


# ===================================================================== low-rise kit
def stair_z(b, x0, z0, h, n_floors, wall=None, door_side='east', land=1):
    """Stairs two wide (x0 and x0+1), every flight running up southwards above the one below: up from the start landing
    (`land` deep, from z0) to the row past the last step, then back through the rooms to the next flight.  With `wall` it
    is enclosed, with two-wide doorways (a landing one deep has a one-wide one) on `door_side` at both ends of every upper
    floor.  Returns the cells it occupies (x, z)."""
    xs = (x0, x0 + 1)
    s0 = z0 + land - 1                             # the last cell of the start landing
    end = s0 + h + 1                               # the arrival landing
    side = 1 if door_side == 'east' else -1
    dx = x0 + 2 if door_side == 'east' else x0 - 1
    for f in range(n_floors):
        yf = f * h
        for k in range(h):
            y = yf + k
            for x in xs:
                for z in range(z0, end + 1):
                    floor = k == 0 and (f == 0 or z <= s0 or z == end)
                    b.set(x, y, z, (wall or 'smooth_stone') if floor else 'air')
            if wall:
                for z in range(z0 - 1, end + 2):
                    b.set(x0 - 1, y, z, wall); b.set(x0 + 2, y, z, wall)
                for x in xs:
                    b.set(x, y, z0 - 1, wall); b.set(x, y, end + 1, wall)
        ends = list(range(z0, s0 + 1)) + ([end - 1, end] if f else [])
        if wall:
            if f > 0:
                way_through(b, [(dx, z) for z in ends], yf + 1, True)
        else:
            keep_clear(b, range(x0 - 2, x0 + 4), ends, yf + 1)
            keep_clear(b, xs, (z0 - 1, z0 - 2, end + 1), yf + 1)
    for f in range(n_floors - 1):
        for i in range(h):
            for x in xs:
                b.set(x, f * h + 1 + i, s0 + 1 + i, 'stone_brick_stairs', stair('south'))
    if wall and n_floors > 1:                      # solid under the first flight: no sealed pocket there
        for i in range(h + 1):
            for k in range(1, min(i, h - 1) + 1):
                for x in xs:
                    b.set(x, k, s0 + 1 + i, wall)
    top = n_floors * h
    for x in xs:                                   # ceiling over the top flight
        for z in range(z0, end + 1):
            b.set(x, top, z, wall or 'smooth_stone')
    cells = {(x, z) for x in range(x0 - 1, x0 + 3) for z in range(z0 - 1, end + 2)} if wall else \
        {(x, z) for x in xs for z in range(z0, end + 1)}
    b.noplace |= cells
    return cells


def shopfront(b, sx0, sx1, zf, kind, rng, band='red_terracotta', awning='red_wool', depth=6, door_blk='birch_door'):
    """Ground-floor shop between x sx0..sx1 behind the facade line zf (north):
    display windows, a door, sign band (k=3), striped awning, a fitted interior."""
    for x in range(sx0, sx1 + 1):
        b.set(x, 1, zf, 'glass'); b.set(x, 2, zf, 'glass')
        b.set(x, 3, zf, band)
        b.set(x, 3, zf - 1, awning if (x - sx0) % 2 == 0 else 'white_wool')
    dx = (sx0 + sx1) // 2
    doors(b, dx, 1, zf, door_blk, 'north')
    back = zf + depth - 1
    keep_clear(b, (dx, dx + 1), range(zf + 1, back), 1)             # the way through to the counter
    kind_loot = {'mart': 'pokecenter', 'cafe': 'kitchen', 'bakery': 'kitchen', 'florist': 'garden'}.get(kind, 'sitting')
    if free(b, sx0, 1, back, 2) and free(b, sx0, 1, back - 1):
        loot(b, sx0, 1, back, kind_loot, 'north', 'barrel')
    if kind == 'mart':
        if b.get(dx + 1, 4, zf - 1) is None:
            plaque(b, dx + 1, 4, zf - 1, 'north', 'blue')
        for x in range(sx0 + 1, sx1):
            if free(b, x, 1, zf + 3, 2):
                cabinetry(b, x, 1, zf + 3, 'north', 'blue'); display_case(b, x, 2, zf + 3, 'north')
        if free(b, sx1, 1, back, 2):
            cabinetry(b, sx1, 1, back, 'west', 'white'); monitor(b, sx1, 2, back, 'west')
    elif kind == 'cafe':
        for x in range(sx0 + 1, sx1, 2):
            if free(b, x, 1, zf + 2) and free(b, x, 1, zf + 3):
                table(b, x, 1, zf + 2, 'oak'); chair(b, x, 1, zf + 3, 'north', 'oak')
        for x in range(sx0, sx1 + 1):
            if free(b, x, 1, back):
                cabinetry(b, x, 1, back, 'north', 'brown')
    elif kind == 'florist':
        for x in range(sx0, sx1 + 1):
            if free(b, x, 1, back):
                b.set(x, 1, back, rng.choice(['potted_azalea_bush', 'potted_red_tulip', 'potted_fern', 'potted_allium',
                                              'potted_oxeye_daisy']))
            if x % 2 and free(b, x, 1, zf + 2, 2):
                plant(b, x, 1, zf + 2, 'pothos')
    elif kind == 'bakery':
        for x in range(sx0, sx1 + 1):
            if free(b, x, 1, back, 2):
                cabinetry(b, x, 1, back, 'north', 'white')
                if x % 3 == 0:
                    b.set(x, 2, back, 'cake', {'bites': '0'})
        for x in range(sx0 + 1, sx1, 3):
            if free(b, x, 1, zf + 3):
                table(b, x, 1, zf + 3, 'birch')
    else:  # boutique
        for x in range(sx0 + 1, sx1):
            if free(b, x, 1, zf + 3, 2):
                if x % 3 == 0:
                    plant(b, x, 1, zf + 3, 'topiary')
                else:
                    cabinetry(b, x, 1, zf + 3, 'north', 'white')
    import interiors as IN
    IN.shop(b, sx0, zf + 1, sx1, back, 1, rng, kind)


def open_flat(b, x0, z0, x1, z1, y, rng, front='north'):
    """Furnish an open-plan flat in the rectangle (inclusive), window side `front`."""
    if x1 - x0 < 3 or z1 - z0 < 3:
        return
    sgn = 1 if front == 'north' else -1           # +1 = moving away from the window
    back = z1 if front == 'north' else z0
    infront = z0 if front == 'north' else z1
    inward = OPP[front]
    k = 0
    for x in range(x0, min(x1 + 1, x0 + 5)):      # kitchen line along the back wall
        if not free(b, x, y, back, 2):
            continue
        if k == 0:
            fridge(b, x, y, back, front, 'light')
        elif k == 2:
            sink(b, x, y, back, front)
        elif k == 3:
            stove(b, x, y, back, front)
        else:
            cabinetry(b, x, y, back, front, 'white')
        k += 1
    hz, fz = infront, infront + sgn               # bed by the window on the far side, head on the wall
    if free(b, x1, y, hz) and free(b, x1, y, fz):
        bed(b, x1, y, hz, front, wood=rng.choice(['birch', 'oak', 'spruce']), color='white',
            sheet=rng.choice(['light_blue', 'gray', 'white', 'brown', 'light_gray']))
        if free(b, x1 - 1, y, hz):
            b.set(x1 - 1, y, hz, HC + 'oak_nightstand', {'color': 'white', 'facing': inward, 'waterlogged': 'false'})
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2        # sofa facing a TV
    if free(b, mx, y, mz) and free(b, mx + 1, y, mz) and free(b, mx, y, mz - 2 * sgn):
        sofa(b, mx + 1 if front == 'north' else mx, y, mz, front, rng.choice(['gray', 'white', 'brown', 'light_gray']), 2)
        tv(b, mx, y, mz - 2 * sgn, inward)
    tz = back - 2 * sgn                            # dining table near the kitchen
    if free(b, x0 + 1, y, tz) and free(b, x0 + 1, y, tz - sgn):
        table(b, x0 + 1, y, tz, rng.choice(['oak', 'birch', 'white_dark']))
        chair(b, x0 + 1, y, tz - sgn, inward, rng.choice(['oak', 'birch', 'white']))
    rug(b, mx - 1, min(mz, mz - sgn), mx + 1, max(mz, mz - sgn), y, rng.choice(['light_gray', 'white', 'brown', 'gray']))
    for (px, pz) in ((x0, infront), (x1, back)):
        if free(b, px, y, pz, 2):
            plant(b, px, y, pz, rng.choice(['pothos', 'topiary', 'bonsai']))
    if rng.random() < 0.4 and free(b, x1 - 1, y, back) and free(b, x1 - 1, y, back - sgn):
        loot(b, x1 - 1, y, back, 'bedroom', front)                    # wardrobe chest
    import interiors as IN
    IN.walls(b, x0, z0, x1, z1, y, rng, 'home', 2)


def hotel_room(b, x0, x1, zw, y, facing_out, rng):
    """Room between x0..x1 (inclusive interior), window wall zw."""
    s = 1 if facing_out == 'north' else -1
    v = lambda k: zw + s * k
    if x1 - x0 < 2:
        return
    if free(b, x0, y, v(1)) and free(b, x0, y, v(2)):
        bed(b, x0, y, v(1), facing_out, wood='oak', color='white', sheet=rng.choice(['white', 'light_gray', 'light_blue']))
    if free(b, x0 + 1, y, v(1)):
        b.set(x0 + 1, y, v(1), HC + 'oak_nightstand', {'color': 'white', 'facing': OPP[facing_out], 'waterlogged': 'false'})
    if free(b, x1, y, v(1)) and free(b, x1 - 1, y, v(1)):
        desk(b, x1, y, v(1), 'west', color='gray'); chair(b, x1 - 1, y, v(1), 'east', 'white')
    if free(b, x1, y, v(3)):
        tv(b, x1, y, v(3), 'west')
    if free(b, x1, y, v(4), 2):
        plant(b, x1, y, v(4), 'pothos')
    rug(b, x0 + 1, min(v(2), v(3)), x0 + 1, max(v(2), v(3)), y, 'red')
    if rng.random() < 0.2 and free(b, x0, y, v(3)) and free(b, x0 + 1, y, v(3)):
        loot(b, x0, y, v(3), 'bedroom', 'east')
    import interiors as IN
    IN.walls(b, x0, min(v(1), v(5)), x1, max(v(1), v(5)), y, rng, 'room', 2)


def cafe_table(b, x, y, z, colour='white'):
    """Outdoor table, two chairs and a parasol (fence pole + wool cross)."""
    table(b, x, y, z, 'white_dark')
    if free(b, x - 1, y, z):
        chair(b, x - 1, y, z, 'east', 'white')
    if free(b, x + 1, y, z):
        chair(b, x + 1, y, z, 'west', 'white')
    b.set(x, y + 1, z, 'spruce_fence')
    b.set(x, y + 2, z, colour + '_wool')
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if b.inb(x + dx, y + 2, z + dz) and b.get(x + dx, y + 2, z + dz) is None:
            b.set(x + dx, y + 2, z + dz, 'white_wool')


def rack(b, x0, z, y, n, rng):
    """Warehouse pallet rack: log uprights, slab shelves, goods on two levels."""
    for i in range(n):
        x = x0 + i
        if i in (0, n - 1):
            for k in range(4):
                b.set(x, y + k, z, 'stripped_spruce_log', {'axis': 'y'})
        else:
            b.set(x, y, z, rng.choice(['hay_block', 'composter', 'stripped_spruce_wood', 'oak_planks']))
            b.set(x, y + 1, z, 'spruce_slab', slab('top'))
            b.set(x, y + 2, z, rng.choice(['hay_block', 'stripped_oak_wood', 'composter']))
            b.set(x, y + 3, z, 'spruce_slab', slab('top'))


def container(b, x, y, z, length, colour, along_x=True):
    """Shipping container: 2 wide, 2 high, muted terracotta body, dark doors at one end."""
    for i in range(length):
        for j in range(2):
            px, pz = (x + i, z + j) if along_x else (x + j, z + i)
            for k in (0, 1):
                b.set(px, y + k, pz, 'polished_blackstone' if i == length - 1 else colour)


def fence_line(b, cells, y, blk='spruce_fence'):
    for (x, z) in cells:
        if b.inb(x, y, z) and b.get(x, y, z) in (None, M + 'air'):
            b.set(x, y, z, blk)
