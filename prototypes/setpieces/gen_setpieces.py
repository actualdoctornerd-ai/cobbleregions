"""Cobble Regions set pieces: design prototypes (structure templates) for review.

Writes one .nbt per piece into this folder.  Nothing here is wired into worldgen.

  python gen_setpieces.py            (any Python 3; no third-party modules)

Pieces (front = north, z = 0):
  mossdeep_rocket_gantry     Mossdeep Space Center launch pad: rocket, service tower with a walkable
                             spiral stair and three access arms, frame pillar, two red/white lattice masts
  lavaridge_hot_spring       Lavaridge Town: two rock-ringed pools split by a bamboo screen, sand bath,
                             bath house, boardwalk
  chimney_cable_base         Mt. Chimney cable car, Route 112 base station (cable leaves west)
  chimney_cable_summit       Mt. Chimney summit station (cable leaves east), volcanic plinth + terrace
  chimney_cable_pylon        lattice pylon carrying both cable lines (line runs along x)
  chimney_cable_gondola      one cabin with its grip, hung from the line at the top
  sunyshore_walk_straight    Sunyshore solar walkway, straight 12-block module (runs along x)
  sunyshore_walk_corner      7 x 7 corner (open east and south)
  sunyshore_walk_stairs      stair down to street level (deck at the west edge)
  olivine_glitter_lighthouse Glitter Lighthouse (HGSS look) for Olivine
Preview scenes (render only, not meant for worldgen):
  chimney_cable_demo         both stations + pylon + cables + cabins on a slope
  sunyshore_walk_demo        the three walkway modules joined into an L with a stair
"""
import math
import os
import random

from setpiece_kit import Build, HERE, disc, ring, slab, stair

M = 'minecraft:'


def out(name):
    return os.path.join(HERE, name + '.nbt')


# =====================================================================================
# 1. Mossdeep Space Center rocket + launch gantry (ORAS)
# =====================================================================================
def rocket_gantry():
    X, Z = 35, 35
    b = Build(X, 80, Z)
    cx, cz = 16, 17
    rnd = random.Random(3)

    # ---- pad: foundation + concrete apron with a grid, yellow/black hazard edge round the launch table
    for x in range(X):
        for z in range(Z):
            b.set(x, 0, z, 'stone')
            edge = x in (0, X - 1) or z in (0, Z - 1)
            grid = (x - cx) % 6 == 0 or (z - cz) % 6 == 0
            b.set(x, 1, z, 'polished_andesite' if edge else ('light_gray_concrete' if grid else 'smooth_stone'))
    for x, z in ((1, 1), (X - 2, 1), (1, Z - 2), (X - 2, Z - 2), (cx, 1), (cx, Z - 2)):
        b.set(x, 1, z, 'sea_lantern')                        # flush floodlights

    # ---- launch table 13 x 13, top block y = 5, flame trench north-south under the core
    T = 6
    for x in range(cx - T, cx + T + 1):
        for z in range(cz - T, cz + T + 1):
            for y in range(2, 6):
                b.set(x, y, z, 'gray_concrete')
            rim = abs(x - cx) == T or abs(z - cz) == T
            if rim:
                b.set(x, 5, z, 'yellow_concrete' if (x + z) % 2 == 0 else 'black_concrete')
    for z in range(cz - T, cz + T + 1):                       # trench through the table
        for x in range(cx - 2, cx + 3):
            for y in range(2, 5):
                b.air(x, y, z)
            b.set(x, 1, z, 'blackstone')
    for z in range(0, cz - T):                                # trench continues north to the pad edge
        for x in range(cx - 2, cx + 3):
            b.set(x, 1, z, 'blackstone' if abs(x - cx) < 2 else 'polished_blackstone_bricks')
    for x in range(cx - 1, cx + 2):                           # access stair up the south face
        for k, y in enumerate((5, 4, 3, 2)):
            b.set(x, y, cz + T + 1 + k, 'polished_andesite_stairs', stair('north'))
            for yy in range(2, y):
                b.set(x, yy, cz + T + 1 + k, 'gray_concrete')
    # deck over the trench where the boosters stand (north + south boosters sit on it)
    for x in range(cx - 2, cx + 3):
        for z in list(range(cz - T, cz - 3)) + list(range(cz + 4, cz + T + 1)):
            b.set(x, 5, z, 'gray_concrete' if abs(z - cz) != T else 'yellow_concrete')

    # ---- rocket core: diameter 7, y 6..47, capsule y 42..46
    CORE_TOP = 47
    shell = set(disc(3.5))
    for y in range(6, CORE_TOP + 1):
        for dx, dz in shell:
            blk = 'white_concrete'
            if y in (11, 12, 31, 32):
                blk = 'blue_concrete'
            elif y in (13, 33):
                blk = 'light_blue_concrete'
            elif y % 8 == 0:
                blk = 'light_gray_concrete'                   # panel seams
            elif y == 6:
                blk = 'polished_deepslate'                    # engine skirt
            b.set(cx + dx, y, cz + dz, blk)
    # engine bells hanging into the trench
    for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1), (0, 0)):
        b.set(cx + dx, 5, cz + dz, 'polished_deepslate')
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        b.set(cx + dx, 4, cz + dz, 'polished_blackstone_wall')
        b.set(cx + dx, 3, cz + dz, 'polished_blackstone_wall')
    # name stencil band: vertical blue stripe on the north face (ORAS has a blue flag panel)
    for y in range(18, 28):
        b.set(cx, y, cz - 3, 'blue_concrete')
    # capsule: hollow r 2.5 at y 43..45, floor 42, ceiling 46, portholes y 44, door east
    inner = set(disc(2.5))
    for y in (43, 44, 45):
        for dx, dz in inner:
            b.air(cx + dx, y, cz + dz)
    for dx, dz in inner:
        b.set(cx + dx, 42, cz + dz, 'light_gray_concrete')
    for dx, dz in ((-3, 0), (0, -3), (0, 3), (-2, -2), (-2, 2)):
        b.set(cx + dx, 44, cz + dz, 'light_blue_stained_glass')
    b.air(cx + 3, 43, cz); b.air(cx + 3, 44, cz)            # hatch to the crew arm
    for dz in (-1, 0, 1):                                    # three crew seats facing the hatch's opposite wall
        b.set(cx - 1, 43, cz + dz, 'smooth_quartz_stairs', stair('west'))
    b.set(cx - 2, 43, cz, 'light_gray_concrete')            # console
    b.set(cx - 2, 44, cz, 'redstone_lamp', {'lit': 'true'})
    b.set(cx, 45, cz, 'sea_lantern')
    # nose cone
    for y, r, blk in ((48, 3.0, 'white_concrete'), (49, 3.0, 'white_concrete'), (50, 2.5, 'blue_concrete'),
                      (51, 2.5, 'white_concrete'), (52, 1.5, 'white_concrete'), (53, 1.5, 'light_gray_concrete'),
                      (54, 0.5, 'iron_block')):
        for dx, dz in disc(r):
            b.set(cx + dx, y, cz + dz, blk)
    b.set(cx, 55, cz, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})

    # ---- four boosters (N, S, W, E), diameter 3, y 6..23, cone to 26
    for bx, bz in ((cx - 5, cz), (cx + 5, cz), (cx, cz - 5), (cx, cz + 5)):
        for y in range(6, 24):
            for dx, dz in disc(1.5):
                blk = 'white_concrete'
                if y == 6:
                    blk = 'polished_deepslate'
                elif y in (20, 21):
                    blk = 'blue_concrete'
                elif y % 8 == 0:
                    blk = 'light_gray_concrete'
                b.set(bx + dx, y, bz + dz, blk)
        for dx, dz in disc(1.0):
            b.set(bx + dx, 24, bz + dz, 'white_concrete')
            b.set(bx + dx, 25, bz + dz, 'blue_concrete')
        b.set(bx, 26, bz, 'light_gray_concrete')

    # ---- service tower (east): 7 x 7, walls of iron bars between concrete corner posts, spiral stair
    tx0, tz0 = cx + 9, cz - 3
    ROOF = 60
    for y in range(2, ROOF + 1):
        for i in range(7):
            for j in range(7):
                if 0 < i < 6 and 0 < j < 6:
                    continue
                corner = i in (0, 6) and j in (0, 6)
                band = (y - 2) % 6 == 0
                blk = 'light_gray_concrete' if corner else ('gray_concrete' if band else 'iron_bars')
                b.set(tx0 + i, y, tz0 + j, blk)
        for i in range(2, 5):                                  # central 3 x 3 core column
            for j in range(2, 5):
                b.set(tx0 + i, y, tz0 + j, 'light_gray_concrete')
    # spiral round the core: 16 ring cells, corners are landings
    path = [(3, 4), (2, 4), (1, 4), (0, 4), (0, 3), (0, 2), (0, 1), (0, 0), (1, 0), (2, 0), (3, 0), (4, 0),
            (4, 1), (4, 2), (4, 3), (4, 4)]
    corners = {(0, 4), (0, 0), (4, 0), (4, 4)}
    travel = {}
    for k, c in enumerate(path):
        n = path[(k + 1) % 16]
        d = (n[0] - c[0], n[1] - c[1])
        travel[c] = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[d]
    # facing of a step = direction you walk *into* it from the previous cell
    come = {}
    for k, c in enumerate(path):
        p = path[k - 1]
        d = (c[0] - p[0], c[1] - p[1])
        come[c] = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[d]
    steps = []                      # (i, j, y, is_landing)
    y, k = 2, 0
    first = True
    while True:
        c = path[k % 16]
        if not first and c not in corners:
            y += 1
        first = False
        if y >= ROOF:
            steps.append((c[0], c[1], ROOF, True))
            break
        steps.append((c[0], c[1], y, c in corners))
        k += 1
    stair_cells = set()
    for i, j, yy, land in steps:
        x, z = tx0 + 1 + i, tz0 + 1 + j
        if land:
            b.set(x, yy, z, 'polished_andesite')
        else:
            b.set(x, yy, z, 'polished_andesite_stairs', stair(come[(i, j)]))
        stair_cells.add((x, yy, z))
        for h in (1, 2, 3):
            if (x, yy + h, z) not in stair_cells and yy + h < ROOF:
                b.air(x, yy + h, z)
    # ground entrance: south wall opening beside the bottom of the spiral
    for yy in (2, 3):
        b.air(tx0 + 5, yy, tz0 + 6)
    b.set(tx0 + 5, 4, tz0 + 6, 'gray_concrete')
    # roof deck with a stair hole over the last flight
    last = {(tx0 + 1 + i, tz0 + 1 + j): yy for i, j, yy, land in steps[-14:]}
    for i in range(7):
        for j in range(7):
            x, z = tx0 + i, tz0 + j
            if (x, z) in last and last[(x, z)] < ROOF and last[(x, z)] >= ROOF - 3:
                b.air(x, ROOF, z)
                continue
            b.set(x, ROOF, z, 'gray_concrete' if (x, ROOF, z) not in stair_cells else b.get(x, ROOF, z))
            if i in (0, 6) or j in (0, 6):
                b.set(x, ROOF + 1, z, 'iron_bars')
    # roof mast + beacon
    for yy in range(ROOF + 1, ROOF + 4):
        b.set(tx0 + 5, yy, tz0 + 1, 'iron_bars')
    b.set(tx0 + 5, ROOF + 4, tz0 + 1, 'redstone_lamp', {'lit': 'true'})
    b.set(tx0 + 5, ROOF + 5, tz0 + 1, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})

    # access arms from the spiral's west column (cell (0, 2), i.e. z = cz) towards the rocket
    arm_levels = [yy for i, j, yy, land in steps if (i, j) == (0, 2)]
    reach = {arm_levels[1]: cx + 7, arm_levels[2]: cx + 4, arm_levels[3]: cx + 4}   # booster / core / capsule
    for yy, x_end in reach.items():
        for x in range(x_end, tx0):
            for dz in (-1, 0, 1):
                b.set(x, yy, cz + dz, 'gray_concrete' if dz else 'polished_andesite')
            for dz in (-1, 1):
                b.set(x, yy + 1, cz + dz, 'iron_bars')
        b.air(tx0, yy + 1, cz); b.air(tx0, yy + 2, cz)         # doorway in the tower wall
        b.set(tx0, yy + 3, cz, 'gray_concrete')
        # under-bracing back to the tower
        b.set(tx0 - 1, yy - 1, cz, 'polished_andesite_stairs', stair('east', 'top'))
    capsule_arm = arm_levels[3]
    assert capsule_arm == 42, capsule_arm      # capsule floor is at 42

    # ---- frame pillar (west), crossbeam over the nose, as in the ORAS gantry frame
    for yy in range(2, ROOF - 1):                              # two 3 x 2 legs, beams every 12
        for x in range(cx - 10, cx - 7):
            for z in (cz - 3, cz - 2, cz + 2, cz + 3):
                b.set(x, yy, z, 'light_gray_concrete' if (yy - 2) % 6 else 'gray_concrete')
            if (yy - 2) % 12 == 0 and yy > 2:
                for z in range(cz - 1, cz + 2):
                    b.set(x, yy, z, 'gray_concrete')
        b.set(cx - 9, yy, cz, 'chain', {'axis': 'y', 'waterlogged': 'false'}) if yy > 2 else None   # umbilical
    for x in range(cx - 10, tx0):
        for z in range(cz - 2, cz + 3):
            b.set(x, ROOF - 1, z, 'gray_concrete')
            b.set(x, ROOF, z, 'light_gray_concrete')
    for x in range(cx - 10, tx0):
        b.set(x, ROOF + 1, cz - 2, 'iron_bars'); b.set(x, ROOF + 1, cz + 2, 'iron_bars')
    # crane hook over the nose
    for yy in range(56, ROOF - 1):
        b.set(cx, yy, cz, 'chain', {'axis': 'y', 'waterlogged': 'false'})

    # ---- red / white lattice masts at the west corners (ORAS)
    for mx, mz in ((1, 1), (1, Z - 4)):
        H = 34
        for yy in range(2, H):
            red = ((yy - 2) // 4) % 2 == 0
            for i in range(3):
                for j in range(3):
                    if i == 1 and j == 1:
                        continue
                    corner = i != 1 and j != 1
                    if corner:
                        b.set(mx + i, yy, mz + j, 'red_concrete' if red else 'white_concrete')
                    elif (yy - 2) % 4 == 0:
                        b.set(mx + i, yy, mz + j, 'iron_bars')
        for i in range(3):
            for j in range(3):
                b.set(mx + i, H, mz + j, 'smooth_stone_slab', slab())
        b.set(mx + 1, H + 1, mz + 1, 'redstone_lamp', {'lit': 'true'})
        b.set(mx + 1, H + 2, mz + 1, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
    return b


# =====================================================================================
# 2. Lavaridge hot spring (ORAS)
# =====================================================================================
def hot_spring():
    X, Z = 30, 27
    b = Build(X, 16, Z)
    rnd = random.Random(7)
    G = 2                                   # ground top block; walk level is 3
    ground = ['coarse_dirt', 'packed_mud', 'coarse_dirt', 'terracotta', 'dirt']
    for x in range(X):
        for z in range(Z):
            for y in range(0, G):
                b.set(x, y, z, 'dirt' if y else 'stone')
            b.set(x, G, z, rnd.choice(ground))

    # two pools: blobby rounded rectangles; x 2..12 and 15..25, z 3..13; partition at x 13..14
    def blob(x0, x1, z0, z1, seed):
        r = random.Random(seed)
        cells = set()
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                ex = (x - (x0 + x1) / 2) / ((x1 - x0) / 2 + 0.5)
                ez = (z - (z0 + z1) / 2) / ((z1 - z0) / 2 + 0.5)
                if ex ** 4 + ez ** 4 <= 1.0 - r.random() * 0.25:
                    cells.add((x, z))
        return cells
    left = blob(3, 12, 4, 13, 1)
    right = blob(16, 25, 4, 13, 2)
    pools = left | right

    def nb4(x, z):
        return [(x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)]

    for x, z in pools:
        edge = any(n not in pools for n in nb4(x, z))
        deep = not edge and all(n in pools for n in nb4(x, z) for n in nb4(*n))
        b.set(x, 0, z, 'stone')
        if deep:                                   # chest-deep: waterlogged slab floor, water above
            b.set(x, 1, z, 'smooth_stone_slab', slab(water=True))
        else:
            b.set(x, 1, z, 'smooth_stone')
        b.set(x, G, z, 'water', {'level': '0'})
    # submerged seats on the north rims (waterlogged stairs, water all round)
    for x, z in sorted(pools):
        if (x, z - 1) not in pools and (x, z + 1) in pools and x % 2 == 0 and b.get(x, 1, z) == M + 'smooth_stone':
            if all(n in pools for n in ((x - 1, z), (x + 1, z))):
                b.set(x, G, z, 'stone_brick_stairs', stair('north', water=True))

    # boulder rim: ring cells round each pool, 1-2 high, gaps for steps on the south side
    rocks = ['stone', 'mossy_cobblestone', 'andesite', 'tuff', 'cobblestone', 'mossy_stone_bricks', 'stone']
    rim = set()
    for x, z in pools:
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                n = (x + dx, z + dz)
                if n not in pools:
                    rim.add(n)
    gaps = {(7, 14), (8, 14), (20, 14), (21, 14), (7, 13), (8, 13), (20, 13), (21, 13)}
    for x, z in sorted(rim):
        if (x, z) in gaps or not (0 <= x < X and 0 <= z < Z):
            continue
        if 13 <= x <= 14:
            continue                                         # partition handled below
        b.set(x, G, z, 'stone')
        b.set(x, G + 1, z, rnd.choice(rocks))
        if rnd.random() < 0.35:
            b.set(x, G + 2, z, rnd.choice(rocks[:4]))
        elif rnd.random() < 0.3:
            b.set(x, G + 2, z, 'moss_carpet')
    # step stones at the gaps
    for x, z in gaps:
        if (x, z) not in pools:
            b.set(x, G, z, 'smooth_stone')

    # partition between the pools: stone sill + bamboo / spruce screen
    for z in range(2, 16):
        for x in (13, 14):
            b.set(x, G, z, 'stone_bricks')
        if z in (2, 15):
            b.set(13, G + 1, z, 'spruce_planks')
        else:
            b.set(13, G + 1, z, 'stripped_spruce_log', {'axis': 'y'})
        b.set(14, G + 1, z, 'mossy_stone_bricks')
        if 3 <= z <= 14:
            b.set(13, G + 2, z, 'bamboo_fence')
            b.set(13, G + 3, z, 'bamboo_fence')
            b.set(13, G + 4, z, 'bamboo_slab', slab())
    b.set(13, G + 2, 2, 'spruce_fence'); b.set(13, G + 3, 2, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    b.set(13, G + 2, 15, 'spruce_fence'); b.set(13, G + 3, 15, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})

    # back boardwalk along the north edge with a fence (ORAS wooden walkway)
    for x in range(1, X - 1):
        b.set(x, G, 1, 'spruce_planks')
        b.set(x, G, 2, 'spruce_planks') if b.get(x, G + 1, 2) is None else None
        b.set(x, G + 1, 0, 'spruce_fence')
    for x in range(1, X - 1, 6):
        b.set(x, G + 2, 0, 'spruce_fence')
        b.set(x, G + 3, 0, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # side fences (east / west)
    for z in range(0, Z):
        for x in (0, X - 1):
            if 18 <= z <= 20 and x == 0:
                continue                                       # west gate to the sand bath
            b.set(x, G + 1, z, 'spruce_fence')
    for z in range(4, 15, 5):
        for x in (0, X - 1):
            b.set(x, G + 2, z, 'spruce_fence')
            b.set(x, G + 3, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    for x in range(0, X):
        if not (11 <= x <= 13):
            b.set(x, G + 1, Z - 1, 'spruce_fence')           # south fence, gate in the middle
    b.set(10, G + 2, Z - 1, 'spruce_fence'); b.set(10, G + 3, Z - 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    b.set(14, G + 2, Z - 1, 'spruce_fence'); b.set(14, G + 3, Z - 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})

    # paths
    for z in range(15, Z - 1):
        for x in (11, 12, 13):
            b.set(x, G, z, 'dirt_path')
    for x in range(5, 23):
        b.set(x, G, 15, 'dirt_path'); b.set(x, G, 16, 'dirt_path')

    # sand bath (south-west): sunken sand pit with three "buried bathers" mounds and a shade
    for x in range(2, 10):
        for z in range(18, 25):
            b.set(x, G, z, 'sand')
            b.set(x, G - 1, z, 'sand')
    for x in range(1, 11):
        for z in (17, 25):
            b.set(x, G, z, 'smooth_sandstone')
    for z in range(17, 26):
        b.set(1, G, z, 'smooth_sandstone'); b.set(10, G, z, 'smooth_sandstone')
    for mx in (3, 5, 7):
        for z in (20, 21, 22):
            b.set(mx, G + 1, z, 'sand' if z < 22 else 'sandstone_slab', slab() if z == 22 else None)
        b.set(mx, G + 1, 19, 'spruce_trapdoor', {'facing': 'north', 'half': 'bottom', 'open': 'false',
                                                  'powered': 'false', 'waterlogged': 'false'})   # head rest
    for x in (2, 9):                                           # shade posts + awning
        for z in (18, 24):
            for yy in (G + 1, G + 2, G + 3):
                b.set(x, yy, z, 'spruce_fence')
    for x in range(2, 10):
        for z in range(18, 25):
            if z in (18, 24) or x in (2, 9):
                b.set(x, G + 4, z, 'spruce_slab', slab())
            else:
                b.set(x, G + 4, z, 'orange_terracotta' if x % 2 == 0 else 'white_wool')

    # bath house (south-east): stone base, spruce frame, dark tiled roof, red noren over the door
    hx0, hz0, hx1, hz1 = 17, 18, 27, 25
    for x in range(hx0, hx1 + 1):
        for z in range(hz0, hz1 + 1):
            b.set(x, G, z, 'polished_andesite')
            wall = x in (hx0, hx1) or z in (hz0, hz1)
            corner = x in (hx0, hx1) and z in (hz0, hz1)
            for yy in range(G + 1, G + 5):
                if corner or (wall and (x - hx0) % 5 == 0) or (wall and (z - hz0) % 7 == 0):
                    b.set(x, yy, z, 'stripped_dark_oak_log', {'axis': 'y'})
                elif wall:
                    if yy == G + 1:
                        b.set(x, yy, z, 'stone_bricks')
                    elif yy == G + 3 and (x + z) % 2 == 0:
                        b.set(x, yy, z, 'spruce_trapdoor', {'facing': 'north', 'half': 'bottom', 'open': 'true',
                                                            'powered': 'false', 'waterlogged': 'false'})
                    else:
                        b.set(x, yy, z, 'spruce_planks')
            b.set(x, G + 5, z, 'dark_oak_planks') if (x in (hx0, hx1) or z in (hz0, hz1)) else None
    # windows (paper screens) are the open trapdoors above; door on the north side
    for yy in (G + 1, G + 2):
        b.air(22, yy, hz0)
    b.set(22, G + 3, hz0, 'red_terracotta'); b.set(21, G + 3, hz0, 'red_terracotta'); b.set(23, G + 3, hz0, 'red_terracotta')
    # hipped roof of deepslate tile stairs
    for layer in range(4):
        y = G + 5 + layer
        x0, x1, z0, z1 = hx0 - 1 + layer, hx1 + 1 - layer, hz0 - 1 + layer, hz1 + 1 - layer
        if x0 > x1 or z0 > z1:
            break
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1):
                    f = 'north' if z == z1 else 'south' if z == z0 else 'west' if x == x1 else 'east'
                    if x in (x0, x1) and z in (z0, z1):
                        b.set(x, y, z, 'deepslate_tiles')
                    else:
                        b.set(x, y, z, 'deepslate_tile_stairs', stair(f))
                elif layer == 3 or x0 + 1 > x1 - 1 or z0 + 1 > z1 - 1:
                    b.set(x, y, z, 'deepslate_tile_slab', slab())
        if x1 - x0 <= 1 or z1 - z0 <= 1:
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    b.set(x, y, z, 'deepslate_tile_slab', slab())
            break
    # inside: benches, barrels (towels), a lantern
    for x in range(hx0 + 1, hx1):
        b.set(x, G + 1, hz1 - 1, 'spruce_stairs', stair('south'))
    b.set(hx0 + 1, G + 1, hz0 + 1, 'barrel', {'facing': 'up', 'open': 'false'})
    b.set(hx0 + 1, G + 2, hz0 + 1, 'barrel', {'facing': 'up', 'open': 'false'})
    b.set(hx1 - 1, G + 1, hz0 + 1, 'barrel', {'facing': 'up', 'open': 'false'})
    b.set(22, G + 4, 21, 'lantern', {'hanging': 'true', 'waterlogged': 'false'})
    # a few bushes
    for x, z in ((2, 15), (26, 15), (27, 3), (1, 3)):
        b.set(x, G + 1, z, 'azalea_leaves', {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'})
    return b


# =====================================================================================
# 3. Mt. Chimney cable car (RSE / ORAS)
# =====================================================================================
LINE_DZ = (-2, 2)          # the two cable lines run at z = centre -2 and +2


def gondola_cabin(b, x0, y0, z0, hanger=2):
    """3 x 3 cabin, floor at y0, door on the north side; grip on the line at y0 + 5 + hanger - 1."""
    for i in range(3):
        for j in range(3):
            b.set(x0 + i, y0, z0 + j, 'yellow_concrete')
            b.set(x0 + i, y0 + 4, z0 + j, 'yellow_concrete' if (i, j) != (1, 1) else 'iron_block')
            for yy in (y0 + 1, y0 + 2, y0 + 3):
                if i in (0, 2) and j in (0, 2):
                    b.set(x0 + i, yy, z0 + j, 'yellow_terracotta' if yy != y0 + 2 else 'yellow_concrete')
                elif i == 1 and j == 1:
                    continue
                else:
                    b.set(x0 + i, yy, z0 + j, 'light_blue_stained_glass_pane' if yy > y0 + 1 else 'white_concrete')
    b.air(x0 + 1, y0 + 1, z0); b.air(x0 + 1, y0 + 2, z0)        # doorway (north)
    b.set(x0 + 1, y0 + 1, z0 + 1, 'air')
    for h in range(hanger):
        b.set(x0 + 1, y0 + 5 + h, z0 + 1, 'chain', {'axis': 'y', 'waterlogged': 'false'})
    b.set(x0 + 1, y0 + 5 + hanger, z0 + 1, 'polished_deepslate_wall')      # grip on the line


def cable_station(summit=False):
    """Station hall. Base: cable leaves west (x = 0). Summit: mirrored afterwards."""
    X, Z = 19, 20
    b = Build(X, 20, Z)
    oz = 4                                   # building z 4..19, forecourt z 0..3
    x0, x1, z0, z1 = 0, X - 1, oz, Z - 1
    zc = (z0 + z1) // 2                      # 11: cable centre line
    wall, trim, plinth = 'yellow_terracotta', 'calcite', 'polished_andesite'
    if summit:
        plinth = 'polished_blackstone_bricks'
    # forecourt paving + floor slab
    for x in range(X):
        for z in range(Z):
            b.set(x, 0, z, 'polished_andesite' if z >= oz else ('smooth_stone' if (x + z) % 2 else 'stone_bricks'))
    # walls
    TOP = 10
    for y in range(1, TOP + 1):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if not (x in (x0, x1) or z in (z0, z1)):
                    continue
                corner = x in (x0, x1) and z in (z0, z1)
                if y == 1:
                    blk = plinth
                elif corner or y == TOP or (x - x0) % 6 == 0 and z in (z0, z1):
                    blk = trim
                elif y in (4, 5, 6) and not corner:
                    blk = 'light_blue_stained_glass_pane'
                else:
                    blk = wall
                b.set(x, y, z, blk)
    # roof: flat slab + ribbed yellow crest (ORAS)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b.set(x, TOP + 1, z, 'smooth_sandstone')
    for x in range(x0 + 1, x1):
        for z in range(z0 + 2, z1 - 1):
            b.set(x, TOP + 2, z, 'yellow_terracotta' if x % 2 == 0 else 'smooth_sandstone')
        for z in range(z0 + 5, z1 - 4):
            b.set(x, TOP + 3, z, 'yellow_concrete' if x % 2 == 0 else 'smooth_sandstone_slab',
                  None if x % 2 == 0 else slab())
    for x in (x0, x1):
        for z in range(z0, z1 + 1):
            b.set(x, TOP + 2, z, 'smooth_sandstone_slab', slab())
    # sign band over the door: "CABLE CAR" stand-in (white with orange bar)
    for x in range(10, 17):
        b.set(x, 8, z0 - 1, 'orange_terracotta' if x in (10, 16) else 'white_concrete')
    # entrance (north, east half) + canopy
    for y in (1, 2, 3):
        for x in (13, 14):
            b.air(x, y, z0)
    for x in (12, 15):
        for y in (1, 2, 3):
            b.set(x, y, z0, trim)
    for x in range(11, 17):
        for z in (z0 - 2, z0 - 1):
            b.set(x, 5, z, 'smooth_quartz_slab', slab())
    for x in (11, 16):
        for y in range(1, 5):
            b.set(x, y, z0 - 2, 'calcite' if y < 4 else 'smooth_quartz')
    # cable bay in the west wall: lines at zc-2 and zc+2, opening z zc-3..zc+3, y 1..9
    for z in range(zc - 3, zc + 4):
        for y in range(1, TOP):
            b.air(x0, y, z)
    for z in range(zc - 3, zc + 4):
        b.set(x0, TOP, z, 'gray_concrete')
    # platform (west half): deck block at y 3, filled below
    PX = 10
    for x in range(1, PX + 1):
        for z in range(z0 + 1, z1):
            for y in (1, 2):
                b.set(x, y, z, 'stone')
            b.set(x, 3, z, 'polished_andesite' if (x + z) % 2 else 'smooth_stone')
    # slot for the docked cabin under line B (zc+2): x 1..5, z zc+1..zc+3, open down to the floor slab
    for x in range(1, 6):
        for z in range(zc + 1, zc + 4):
            for y in (1, 2, 3):
                b.air(x, y, z)
    # line A passes over a gap too (outgoing car already left); keep the deck but paint the edge
    for x in range(1, 7):
        b.set(x, 3, zc, 'yellow_concrete')                     # safety line along the slot
    for z in range(zc + 1, zc + 4):
        b.set(6, 3, z, 'yellow_concrete')
    # platform railing towards the hall + stair down to the hall floor (east)
    for z in range(z0 + 1, z1):
        if zc + 2 <= z <= zc + 4:
            continue
        b.set(PX, 4, z, 'iron_bars')
    for k, y in enumerate((3, 2, 1)):
        for z in range(zc + 2, zc + 5):
            b.set(PX + 1 + k, y, z, 'polished_andesite_stairs', stair('west'))
    # docked cabin (floor flush with the deck at y 3) and its hanger to line B at y 9
    gondola_cabin(b, 2, 3, zc + 1, hanger=1)
    # cables: line A and line B at y 9 from the bay to the bull wheel
    LINE_Y = 9
    wx = 11
    for z in (zc - 2, zc + 2):
        for x in range(0, wx - 1):
            if b.get(x, LINE_Y, z) is None or b.get(x, LINE_Y, z) == M + 'air':
                b.set(x, LINE_Y, z, 'chain', {'axis': 'x', 'waterlogged': 'false'})
    # bull wheel (horizontal, radius 2) joining the two lines, on a hub hanging from the roof
    for dx, dz in ring(2.4, 1.0):
        b.set(wx + dx, LINE_Y, zc + dz, 'iron_block' if (dx + dz) % 2 else 'polished_deepslate')
    b.set(wx, LINE_Y, zc, 'polished_deepslate')
    b.set(wx, TOP, zc, 'polished_deepslate')
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        b.set(wx + dx, LINE_Y, zc + dz, 'chain', {'axis': 'x' if dx else 'z', 'waterlogged': 'false'})
    # hall: ticket counter, benches (green), lights
    for z in range(z0 + 2, z0 + 7):
        b.set(17, 1, z, 'polished_diorite')
        b.set(17, 2, z, 'light_blue_stained_glass_pane' if z != z0 + 4 else 'air')
    b.set(17, 1, z0 + 4, 'smooth_quartz_slab', slab('top'))
    for x in (13, 14, 15, 16):
        b.set(x, 1, z1 - 1, 'warped_stairs', stair('south'))
    for x in (15, 16):
        b.set(x, 1, z0 + 9, 'warped_stairs', stair('east'))
    for x, z in ((4, zc - 4), (8, zc - 4), (14, zc), (14, zc + 5), (4, zc + 5), (8, zc + 5)):
        b.set(x, TOP + 1, z, 'sea_lantern')
    b.set(1, 4, z0 + 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    if summit:
        # volcanic plinth + viewing terrace on the north side (looking out over Route 112)
        for x in range(X):
            for z in range(0, oz - 1):
                b.set(x, 0, z, 'polished_basalt', {'axis': 'y'} if (x + z) % 3 else {'axis': 'y'})
                if z == 0:
                    b.set(x, 1, z, 'blackstone_wall')
        for z in range(0, oz - 1):
            b.set(0, 1, z, 'blackstone_wall')
            b.set(X - 1, 1, z, 'blackstone_wall')
        for x in (12, 13, 14, 15):
            b.air(x, 1, 0)
        b.set(4, 1, 1, 'polished_blackstone_bricks'); b.set(4, 2, 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    return b


def mirror_x(b):
    """Mirror a Build east-west (fixes facings)."""
    X, Y, Z = b.size
    m = Build(X, Y, Z)
    flip = {'east': 'west', 'west': 'east'}
    for (x, y, z), (n, p, nbt) in b.b.items():
        q = dict(p)
        if q.get('facing') in flip:
            q['facing'] = flip[q['facing']]
        if 'east' in q and 'west' in q:
            q['east'], q['west'] = p['west'], p['east']
        if q.get('hinge') in ('left', 'right'):
            q['hinge'] = 'right' if q['hinge'] == 'left' else 'left'
        m.set(X - 1 - x, y, z, n, q, nbt)
    return m


def cable_pylon():
    """White lattice tower, 5 x 5 at the foot, 3 x 3 above y 12; crossarm along z carries both lines
    on sheaves at y 22 (lines at z = 1 and z = 5 of a 7-wide template)."""
    b = Build(7, 26, 7)
    c = 3
    H1, H2 = 12, 21
    for y in range(0, H2 + 1):
        r = 2 if y < H1 else 1
        for dx in (-r, r):
            for dz in (-r, r):
                b.set(c + dx, y, c + dz, 'white_concrete' if y % 6 else 'light_gray_concrete')
        if y % 4 == 0 and y:
            for k in range(-r + 1, r):
                for dx, dz in ((k, -r), (k, r), (-r, k), (r, k)):
                    b.set(c + dx, y, c + dz, 'iron_bars')
    for dx in (-2, -1, 0, 1, 2):                                 # waist where the lattice steps in
        for dz in (-2, 2):
            b.set(c + dx, H1, c + dz, 'light_gray_concrete')
            b.set(c + dz, H1, c + dx, 'light_gray_concrete')
    for y in range(0, 1):
        for dx in (-2, 2):
            for dz in (-2, 2):
                b.set(c + dx, 0, c + dz, 'polished_andesite')
    # crossarm (along z) at the top
    for z in range(0, 7):
        b.set(c, H2 + 1, z, 'light_gray_concrete')
        b.set(c - 1, H2 + 1, z, 'white_concrete') if z in (0, 6) else None
    for z in (1, 5):                                             # sheaves (line rests on them)
        b.set(c, H2 + 2, z, 'polished_deepslate_slab', slab())
    for y in range(H2 + 1, H2 + 4):
        b.set(c, y, c, 'white_concrete')
    b.set(c, H2 + 4, c, 'redstone_lamp', {'lit': 'true'})
    # ladder up the inside (north face of the inner core)
    return b


def cable_demo():
    """Preview scene: summit (west, high) -> pylon -> base (east, low); chains in a straight
    stepped line; one cabin on each line.  ~118 x 52 x 20."""
    X, Z = 118, 22
    b = Build(X, 80, Z)
    summit = mirror_x(cable_station(summit=True))
    base = cable_station(summit=False)
    SY = 34                     # summit floor level
    zc_off = 1                  # station placed at z 1..20 -> its zc 11 becomes 12
    # terrain: stepped volcanic slope from x 0..40 (y up to SY-1), down to y 0 at x >= 92
    for x in range(X):
        if x <= 22:
            h = SY - 1
        elif x >= 98:
            h = -1
        else:
            t = (x - 22) / (98 - 22)
            h = int(round((SY - 1) * (1 - t) ** 1.3))
        for z in range(Z):
            for y in range(0, h + 1):
                top = y == h
                if x < 60:
                    blk = 'basalt' if top and (x * 7 + z * 3) % 5 == 0 else ('tuff' if top else 'terracotta')
                    if top and (x + z) % 4 == 0:
                        blk = 'coarse_dirt'
                else:
                    blk = 'grass_block' if top else 'dirt'
                b.set(x, y, z, blk, {'axis': 'y'} if blk == 'basalt' else ({'snowy': 'false'} if blk == 'grass_block' else None))
    b.paste(summit, 0, SY, zc_off)
    bx0 = X - base.size[0]
    b.paste(base, bx0, 0, zc_off)
    zc = 11 + zc_off
    # pylon in the middle of the slope
    px = 58
    t = (px - 22) / (98 - 22)
    ph = int(round((SY - 1) * (1 - t) ** 1.3)) + 1
    pyl = cable_pylon()
    b.paste(pyl, px - 3, ph, zc - 3)
    top_y = ph + 24              # line rests on the sheave slabs (pylon y 23)
    # line endpoints: summit bay at x = 18 (mirrored station: bay is its east wall), y SY+9; base bay x = bx0, y 9
    pts = [(18, SY + 9), (px, top_y), (bx0, 9)]
    for dz in LINE_DZ:
        z = zc + dz
        for (xa, ya), (xb, yb) in zip(pts, pts[1:]):
            n = abs(xb - xa)
            prev = None
            for k in range(n + 1):
                x = xa + (xb - xa) * k // n if n else xa
                # slight sag: parabola, 2 blocks deep at mid-span
                s = 4 * (k / n) * (1 - k / n) if n else 0
                y = int(round(ya + (yb - ya) * k / n - 2.0 * s))
                if prev is not None and y != prev[1]:
                    # a step: vertical chain from the previous height to this one, at this x
                    for yy in range(min(y, prev[1]), max(y, prev[1]) + 1):
                        if b.get(x, yy, z) in (None, M + 'air'):
                            b.set(x, yy, z, 'chain', {'axis': 'y', 'waterlogged': 'false'})
                elif b.get(x, y, z) in (None, M + 'air'):
                    b.set(x, y, z, 'chain', {'axis': 'x', 'waterlogged': 'false'})
                prev = (x, y)
    # one cabin on each line, mid-span
    def line_y(x):
        for (xa, ya), (xb, yb) in zip(pts, pts[1:]):
            if xa <= x <= xb:
                k = x - xa; n = xb - xa
                s = 4 * (k / n) * (1 - k / n)
                return int(round(ya + (yb - ya) * k / n - 2.0 * s))
    for cxp, dz in ((38, LINE_DZ[0]), (78, LINE_DZ[1])):
        ly = line_y(cxp + 1)
        gondola_cabin(b, cxp, ly - 7, zc + dz - 1, hanger=2)
    return b


# =====================================================================================
# 4. Sunyshore solar walkways (DPPt / BDSP)
# =====================================================================================
DECK = 5        # deck block y; walk level 6


def _walk_cell(b, x, z, kind, pillar=False, lamp=False):
    """kind: parapet / panel / lane.  Column from footing (y 0) to deck (y 5) and above."""
    if kind == 'parapet':
        b.set(x, DECK - 1, z, 'smooth_quartz')              # white trim under the deck edge
        b.set(x, DECK, z, 'blue_concrete')                  # blue fascia band
        b.set(x, DECK + 1, z, 'orange_terracotta')          # orange parapet top
    elif kind == 'panel':
        b.set(x, DECK, z, 'light_gray_concrete')
        if lamp:
            b.set(x, DECK + 1, z, 'andesite_wall')
            b.set(x, DECK + 2, z, 'andesite_wall')
            b.set(x, DECK + 3, z, 'redstone_lamp', {'lit': 'false'})
            b.set(x, DECK + 4, z, 'daylight_detector', {'inverted': 'true', 'power': '0'})   # lights at night
        else:
            b.set(x, DECK + 1, z, 'daylight_detector', {'inverted': 'false', 'power': '0'})  # solar panels
    else:
        grid = (x % 3 == 0)
        b.set(x, DECK, z, 'smooth_quartz' if grid else 'light_blue_stained_glass')
    if pillar:
        for y in range(0, DECK):
            b.set(x, y, z, 'polished_andesite' if y == 0 else 'light_gray_concrete')
        b.set(x, DECK - 1, z, 'smooth_quartz')


def walk_straight(L=12):
    b = Build(L, 12, 7)
    prof = ['parapet', 'panel', 'lane', 'lane', 'lane', 'panel', 'parapet']
    for x in range(L):
        for z in range(7):
            pillar = z in (1, 5) and x % 6 == 3
            lamp = z in (1, 5) and x % 6 == 0 and ((x // 6) + (z == 5)) % 2 == 0
            _walk_cell(b, x, z, prof[z], pillar=pillar, lamp=lamp)
    return b


def walk_corner():
    b = Build(7, 12, 7)
    for x in range(7):
        for z in range(7):
            d, e = min(x, z), max(x, z)
            if d == 0:
                kind = 'parapet'
            elif d == 1:
                kind = 'panel'
            elif x == 6 and z == 6:
                kind = 'parapet'
            elif x >= 5 and z >= 5:
                kind = 'panel'
            else:
                kind = 'lane'
            _walk_cell(b, x, z, kind, pillar=(x, z) in ((1, 1), (5, 5)), lamp=(x, z) == (1, 1))
    return b


def walk_stairs():
    """Deck at x 0..1 (connects to a straight's east end), steps down eastward to street level."""
    L = 9
    b = Build(L, 12, 7)
    prof = ['parapet', 'panel', 'lane', 'lane', 'lane', 'panel', 'parapet']
    for x in range(2):
        for z in range(7):
            _walk_cell(b, x, z, prof[z], pillar=(z in (1, 5) and x == 1))
    for k, sy in enumerate((5, 4, 3, 2, 1)):          # stair block heights
        x = 2 + k
        for z in range(1, 6):
            b.set(x, sy, z, 'polished_andesite_stairs', stair('west'))
            for y in range(0, sy):
                b.set(x, y, z, 'polished_andesite' if y == 0 else 'light_gray_concrete')
        for z in (0, 6):                               # side walls: white with orange cap, stepping down
            for y in range(0, sy + 1):
                b.set(x, y, z, 'smooth_quartz' if y < sy else 'blue_concrete')
            b.set(x, sy + 1, z, 'orange_terracotta')
    for x in (7, 8):                                    # landing at street level
        for z in range(7):
            b.set(x, 0, z, 'polished_andesite' if z in (0, 6) else 'smooth_stone')
    b.set(7, 1, 0, 'smooth_quartz'); b.set(7, 2, 0, 'orange_terracotta')
    b.set(7, 1, 6, 'smooth_quartz'); b.set(7, 2, 6, 'orange_terracotta')
    return b


def walk_demo():
    """L-shaped run: straight x2 east, corner, straight x1 south, stair down at the west start."""
    X, Z = 50, 44
    b = Build(X, 14, Z)
    # street + sea edge for context
    for x in range(X):
        for z in range(Z):
            b.set(x, 0, z, 'smooth_stone' if (x // 4 + z // 4) % 2 else 'polished_andesite')
    st = walk_straight()
    co = walk_corner()
    stairs = walk_stairs()
    # stair at the west end, rotated so the deck faces east: rot 2 turns its deck side to the east
    b.paste(stairs, 0, 0, 2, rot=2)
    b.paste(st, 9, 0, 2)
    b.paste(st, 21, 0, 2)
    b.paste(co, 33, 0, 2, rot=1)                       # open west and south after rotation
    b.paste(st, 33, 0, 9, rot=1)
    b.paste(st, 33, 0, 21, rot=1)
    b.paste(stairs, 33, 0, 33, rot=1)                  # stair down at the south end
    return b


# =====================================================================================
# 5. Olivine Glitter Lighthouse (HGSS)
# =====================================================================================
def glitter_lighthouse():
    """Square two-storey stone base with blue trim, tapering octagonal tower, blue lantern cap."""
    X = Z = 23
    b = Build(X, 80, Z)
    c = 11
    # plinth + base building 19 x 19
    for x in range(X):
        for z in range(Z):
            b.set(x, 0, z, 'stone_bricks' if x in (0, X - 1) or z in (0, Z - 1) else 'polished_andesite')
    B0, B1 = 2, 20
    BH = 9
    for y in range(1, BH + 1):
        for x in range(B0, B1 + 1):
            for z in range(B0, B1 + 1):
                if not (x in (B0, B1) or z in (B0, B1)):
                    continue
                corner = x in (B0, B1) and z in (B0, B1)
                pil = (x - B0) % 6 == 0 and (z - B0) % 6 == 0 or ((x - B0) % 6 == 0 and z in (B0, B1)) or \
                      ((z - B0) % 6 == 0 and x in (B0, B1))
                if y == 1:
                    blk = 'polished_andesite'
                elif y in (5, BH):
                    blk = 'blue_concrete' if not corner else 'stone_bricks'
                elif corner or pil:
                    blk = 'stone_bricks'
                elif y in (3, 7):
                    blk = 'light_blue_stained_glass_pane'
                else:
                    blk = 'andesite'
                b.set(x, y, z, blk)
        if y in (5,):
            for x in range(B0 + 1, B1):
                for z in range(B0 + 1, B1):
                    b.set(x, y, z, 'smooth_stone')
    for x in range(B0, B1 + 1):                                  # flat roof with blue parapet
        for z in range(B0, B1 + 1):
            b.set(x, BH + 1, z, 'smooth_stone')
            if x in (B0, B1) or z in (B0, B1):
                b.set(x, BH + 2, z, 'stone_brick_wall')
    for x in range(B0 - 1, B1 + 2):                             # blue eave band
        for z in (B0 - 1, B1 + 1):
            b.set(x, BH, z, 'blue_concrete')
            b.set(z, BH, x, 'blue_concrete')
    # entrance (north) + lamps
    for y in (1, 2, 3):
        for x in (c - 1, c, c + 1):
            b.air(x, y, B0)
    for x in (c - 2, c + 2):
        b.set(x, 4, B0 - 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
        b.set(x, 1, B0 - 1, 'stone_bricks'); b.set(x, 2, B0 - 1, 'stone_brick_wall'); b.set(x, 3, B0 - 1, 'stone_brick_wall')
    # tower: octagon tapering r 6.5 -> 4.5, y BH+1 .. 46, window slits, inner spiral of ladders
    T0, T1 = BH + 1, 46
    for y in range(T0, T1 + 1):
        stage = min(2, (y - T0) * 3 // (T1 - T0 + 1))
        r = (6.5, 5.5, 4.5)[stage]
        sh = ring(r, 1.0)
        if y == T0 + stage * ((T1 - T0 + 1) // 3) and stage:      # set-back ledge
            for dx, dz in ring(r + 1.0, 1.0):
                b.set(c + dx, y, c + dz, 'polished_andesite')
        for dx, dz in sh:
            blk = 'stone_bricks' if y % 7 else 'polished_andesite'
            if y % 7 == 3 and (dx == 0 or dz == 0):
                blk = 'light_blue_stained_glass'
            b.set(c + dx, y, c + dz, blk)
        if y % 7 == 0:
            for dx, dz in disc(r - 1):
                b.set(c + dx, y, c + dz, 'smooth_stone')
    for y in range(T0, T1 + 1):                                  # ladder shaft column on the south wall
        b.set(c, y, c + 3, 'stone_bricks')
        b.set(c, y, c + 2, 'ladder', {'facing': 'north', 'waterlogged': 'false'})
    for y in range(1, T0):                                       # the same shaft down through the base's two floors (P-13)
        b.set(c, y, c + 3, 'stone_bricks')
        b.set(c, y, c + 2, 'ladder', {'facing': 'north', 'waterlogged': 'false'})
    # gallery + lantern room
    G = T1 + 1
    for dx, dz in disc(6.0):
        b.set(c + dx, G, c + dz, 'smooth_stone')
    for dx, dz in ring(6.0, 1.0):
        b.set(c + dx, G + 1, c + dz, 'iron_bars')
    b.air(c, G, c + 2); b.set(c, G, c + 2, 'ladder', {'facing': 'north', 'waterlogged': 'false'})
    for y in range(G + 1, G + 5):
        for dx, dz in ring(3.5, 1.0):
            b.set(c + dx, y, c + dz, 'light_blue_stained_glass' if (dx and dz) or y > G + 1 else 'blue_concrete')
    for dx, dz in disc(1.5):
        b.set(c + dx, G + 2, c + dz, 'glowstone' if (dx, dz) == (0, 0) else 'gold_block' if abs(dx) + abs(dz) == 1 else 'air')
    b.set(c, G + 3, c, 'sea_lantern')
    b.air(c, G + 1, c + 2)
    for y in (G + 1, G + 2):                                     # the lantern room's door onto the gallery
        for dx, dz in ring(3.5, 1.0):
            if dx == 0 and dz < 0:
                b.air(c, y, c + dz)
    # blue octagonal cap
    for k, r in enumerate((4.5, 3.5, 2.5, 1.5, 0.5)):
        for dx, dz in disc(r):
            b.set(c + dx, G + 5 + k, c + dz, 'blue_concrete' if k < 4 else 'gold_block')
    b.set(c, G + 10, c, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
    return b


def sulfur_spring():
    """Cinnabar's hot spring (P-10): two sulfur terraces of warm water, one over the other. Sulfur and cinnabar are
    VanillaBackport's blocks (gen/TemplateCompat names the stand-ins). y 0 is the ground, level with the street."""
    X, Z = 17, 15
    b = Build(X, 6, Z)
    rnd = random.Random(11)
    cx, cz = 8, 7

    def oval(rx, rz, ox=0, oz=0):
        return {(x, z) for x in range(X) for z in range(Z)
                if ((x - cx - ox) / rx) ** 2 + ((z - cz - oz) / rz) ** 2 <= 1.0}

    def rim(cells):
        return {(x, z) for x, z in cells if any(n not in cells for n in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)))}
    apron, low, high = oval(8.4, 7.4), oval(7.0, 6.0), oval(4.2, 3.3, 1, -1)
    for x, z in apron:
        b.set(x, 0, z, rnd.choice(['sulfur', 'sulfur', 'sulfur_bricks', 'polished_sulfur', 'cinnabar']))
    low_rim, high_rim = rim(low), rim(high)
    for x, z in low - high:
        b.set(x, 1, z, 'polished_sulfur' if (x, z) in low_rim else 'water', None if (x, z) in low_rim else {'level': '0'})
    for x, z in high:
        b.set(x, 1, z, 'sulfur')
        b.set(x, 2, z, 'sulfur' if (x, z) in high_rim else 'water', None if (x, z) in high_rim else {'level': '0'})
    # steps up the rim on the south and west sides
    zs = max(z for x, z in low if x == cx)
    for x in (cx - 1, cx, cx + 1):
        b.set(x, 1, zs + 1, 'sulfur_brick_stairs', stair('north'))
    # spikes and lumps along the upper rim, a lamp post each side of the steps
    for i, (x, z) in enumerate(sorted(high_rim)):
        if i % 4 == 0:
            b.set(x, 3, z, 'sulfur_spike', {'thickness': 'tip', 'vertical_direction': 'up', 'waterlogged': 'false'})
        elif i % 7 == 0:
            b.set(x, 3, z, 'sulfur_slab', slab())
    for x in (cx - 2, cx + 2):
        b.set(x, 1, zs + 1, 'sulfur_brick_wall')
        b.set(x, 2, zs + 1, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})
    return b


PIECES = {
    'cinnabar_sulfur_spring': sulfur_spring,
    'mossdeep_rocket_gantry': rocket_gantry,
    'lavaridge_hot_spring': hot_spring,
    'chimney_cable_base': lambda: cable_station(False),
    'chimney_cable_summit': lambda: mirror_x(cable_station(True)),
    'chimney_cable_pylon': cable_pylon,
    'chimney_cable_gondola': lambda: _gondola_only(),
    'sunyshore_walk_straight': walk_straight,
    'sunyshore_walk_corner': walk_corner,
    'sunyshore_walk_stairs': walk_stairs,
    'olivine_glitter_lighthouse': glitter_lighthouse,
    'chimney_cable_demo': cable_demo,
    'sunyshore_walk_demo': walk_demo,
}


# pieces whose whole volume (from this y up) should replace what is there when placed
CLEAR_ABOVE = {'mossdeep_rocket_gantry': 2, 'lavaridge_hot_spring': 3, 'chimney_cable_base': 1,
               'chimney_cable_summit': 1, 'olivine_glitter_lighthouse': 1, 'cinnabar_sulfur_spring': 1}


def _gondola_only():
    b = Build(3, 9, 3)
    gondola_cabin(b, 0, 0, 0, hanger=2)
    return b


def main():
    import sys
    want = sys.argv[1:] or list(PIECES)
    for name in want:
        b = PIECES[name]()
        if name in CLEAR_ABOVE:
            b.fill_air(CLEAR_ABOVE[name])
        path, n, p = b.save(out(name))
        print('%-28s %3d x %3d x %3d  %6d blocks  %3d states' % (name, b.size[0], b.size[2], b.size[1], n, p))


if __name__ == '__main__':
    main()
