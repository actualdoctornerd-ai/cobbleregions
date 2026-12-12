"""Stand-in story buildings, until the hand-built ones (docs/BUILDINGS.md) arrive: the professors' labs, Pokemon Tower,
the Game Corners, the Day Cares and Devon Corporation. Each is drawn after the games' look (Bulbapedia's pictures):
the colours, roof and outline that make it recognisable, with a simple inside that works.

  python gen_landmarks.py            writes <name>.nbt here and into the mod (structure/landmarks), plus the structure
                                     and template pool files (worldgen/structure, worldgen/template_pool)

Template convention (as the city kits): x east, z south, front (door) north at z = 0, base layer y = 0 (the floor),
walking level y = 1. Cobblemon's blocks (pasture, PC, lab machines) are left out (air) where Cobblemon isn't installed.
"""
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'setpieces'))
sys.path.insert(0, os.path.join(HERE, '..', 'skyscrapers'))
from setpiece_kit import Build, stair, slab  # noqa: E402
from nbt_io import Byte, Int, List, TAG_STRING  # noqa: E402

RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'data', 'cobbleregions')
C = 'cobblemon:'


def sign(lines, glow=False, colour='black'):
    msgs = [json.dumps(t) for t in (list(lines) + [''] * 4)[:4]]
    side = {'has_glowing_text': Byte(1 if glow else 0), 'color': colour, 'messages': List(TAG_STRING, msgs)}
    return {'id': 'minecraft:sign', 'is_waxed': Byte(1), 'front_text': side, 'back_text': dict(side)}


def wall_sign(b, x, y, z, lines, wood='oak', facing='north', glow=False, colour='black'):
    b.set(x, y, z, '%s_wall_sign' % wood, {'facing': facing, 'waterlogged': 'false'}, sign(lines, glow, colour))


def door(b, x, z, facing, wood='oak', y=1, hinge='left'):
    for h, yy in (('lower', y), ('upper', y + 1)):
        b.set(x, yy, z, '%s_door' % wood, {'facing': facing, 'half': h, 'hinge': hinge, 'open': 'false', 'powered': 'false'})


def walls(b, x0, z0, x1, z1, y0, y1, block, corner=None):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                b.set(x, y, z, corner if corner and x in (x0, x1) else block)
        for z in range(z0 + 1, z1):
            for x in (x0, x1):
                b.set(x, y, z, block)


def fill(b, x0, y0, z0, x1, y1, z1, block, props=None):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                b.set(x, y, z, block, props)


def gable(b, x0, z0, x1, z1, y, mat, wall):
    """A roof over x0..x1, z0..z1 with its ridge along x, a block of overhang all round; the gable ends filled with wall."""
    mid = (z0 + z1) / 2.0
    for z in range(z0 - 1, z1 + 2):
        h = int(min(z - (z0 - 1), (z1 + 1) - z))
        top = y + h
        for x in range(x0 - 1, x1 + 2):
            if not (0 <= x < b.size[0] and 0 <= z < b.size[2]):
                continue
            if abs(z - mid) < 0.6:
                b.set(x, top, z, mat + '_slab', slab('bottom'))
            else:
                b.set(x, top, z, mat + '_stairs', stair('south' if z < mid else 'north'))
            if z0 <= z <= z1 and x in (x0, x1):
                for q in range(y, top):
                    b.set(x, q, z, wall)


def lamp_post(b, x, z, y=1, h=3, post='dark_oak_fence'):
    for q in range(y, y + h):
        b.set(x, q, z, post)
    b.set(x, y + h, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})


def pane_row(b, xs, y, z, glass='glass_pane'):
    for x in xs:
        b.set(x, y, z, glass)


# --------------------------------------------------------------------------------------------------------- labs
LABS = {
    # Oak (Pallet): white walls, brown shingle roof, a round-topped window over the door (LGPE).
    'lab_oak': dict(wall='white_concrete', trim='stripped_birch_log', roof='dark_oak', floor='birch_planks', name='PROF. OAK', arch=True),
    # Elm (New Bark): pale walls and a teal roof (HGSS).
    'lab_elm': dict(wall='smooth_sandstone', trim='stripped_oak_log', roof='prismarine_brick', floor='oak_planks', name='PROF. ELM', arch=False),
    # Birch (Littleroot): white walls and an orange roof (ORAS).
    'lab_birch': dict(wall='white_terracotta', trim='stripped_acacia_log', roof='acacia', floor='oak_planks', name='PROF. BIRCH', arch=False),
    # Rowan (Sandgem): brick walls and a dark roof (DPPt).
    'lab_rowan': dict(wall='bricks', trim='stone_bricks', roof='deepslate_tile', floor='spruce_planks', name='PROF. ROWAN', arch=False),
    # Juniper (Nuvema): a modern white block with a glass roof (BW).
    'lab_juniper': dict(wall='white_concrete', trim='light_gray_concrete', roof=None, floor='smooth_quartz', name='PROF. JUNIPER', arch=False),
}


def lab(style):
    W, D = 19, 17
    b = Build(W, 16, D)
    s = LABS[style]
    z0, z1, x0, x1 = 2, D - 1, 0, W - 1
    fill(b, x0, 0, z0, x1, 0, z1, s['floor'])
    fill(b, 6, 0, 0, 12, 0, 1, 'smooth_stone')                      # the path to the door
    walls(b, x0, z0, x1, z1, 1, 5, s['wall'], s['trim'])
    for x in (5, 13):                                                # pillars either side of the entrance
        fill(b, x, 1, z0, x, 5, z0, s['trim'])
    # front windows: two wide ones, and over the door a round-topped one (Oak) or a plain one
    for xs in (range(2, 5), range(14, 17)):
        pane_row(b, xs, 2, z0); pane_row(b, xs, 3, z0)
    for z in range(5, 15, 4):                                        # side windows
        for x in (x0, x1):
            b.set(x, 2, z, 'glass_pane'); b.set(x, 3, z, 'glass_pane')
    door(b, 9, z0, 'south')
    if s['arch']:
        for x in (8, 10):
            b.set(x, 3, z0, 'glass_pane'); b.set(x, 4, z0, 'glass_pane')
        b.set(9, 3, z0, 'glass_pane'); b.set(9, 4, z0, 'glass_pane'); b.set(9, 5, z0, 'glass_pane')
    else:
        b.set(9, 3, z0, 'glass_pane'); b.set(9, 4, z0, 'glass_pane')
    wall_sign(b, 7, 3, z0 - 1, ['POKéMON LAB', s['name']])
    lamp_post(b, 5, 0); lamp_post(b, 13, 0)
    # ceiling and roof
    fill(b, x0 + 1, 6, z0 + 1, x1 - 1, 6, z1 - 1, s['floor'] if 'planks' in s['floor'] else 'birch_planks')
    if s['roof']:
        fill(b, x0, 6, z0, x1, 6, z1, s['wall'])
        fill(b, x0 + 1, 6, z0 + 1, x1 - 1, 6, z1 - 1, 'birch_planks')
        gable(b, x0, z0, x1, z1, 7, s['roof'], s['wall'])
    else:
        fill(b, x0, 6, z0, x1, 6, z1, s['trim'])
        fill(b, 4, 6, 5, 14, 6, 13, 'light_blue_stained_glass')
        walls(b, x0, z0, x1, z1, 7, 7, s['wall'])
    for x in range(3, 17, 4):                                        # ceiling lights
        for z in (6, 11):
            b.set(x, 6, z, 'sea_lantern')
    # inside: bookshelves down both sides, the machines on the back wall, the table with three Poke Balls' cases
    for z in range(z0 + 3, z1 - 1):
        if z in (5, 9, 13):
            continue
        for x in (x0 + 1, x1 - 1):
            fill(b, x, 1, z, x, 3, z, 'bookshelf')
    b.set(4, 1, z1 - 1, C + 'pc', {'facing': 'north', 'part': 'bottom', 'on': 'false'})
    b.set(4, 2, z1 - 1, C + 'pc', {'facing': 'north', 'part': 'top', 'on': 'false'})
    b.set(6, 1, z1 - 1, C + 'fossil_analyzer', {'facing': 'north', 'on': 'false'})
    b.set(7, 1, z1 - 1, C + 'restoration_tank', {'facing': 'north', 'part': 'bottom', 'on': 'false'})
    b.set(7, 2, z1 - 1, C + 'restoration_tank', {'facing': 'north', 'part': 'top', 'on': 'false'})
    for x in (10, 11, 12):
        b.set(x, 1, z1 - 1, 'white_concrete')
        b.set(x, 2, z1 - 1, C + 'monitor', {'facing': 'south', 'screen': 'porygon_grid' if x == 11 else 'blue_progress_9'})  # screen is on the model's back
    b.set(14, 1, z1 - 1, C + 'healing_machine', {'facing': 'north', 'natural': 'false', 'charge': '0'})
    for x in (8, 9, 10):                                             # the table: the three starters' Poke Balls
        b.set(x, 1, 9, C + 'display_case', {'facing': 'north'})
    b.set(9, 1, 12, 'cartography_table'); b.set(10, 1, 12, 'spruce_stairs', stair('east'))
    b.set(3, 1, 4, 'potted_fern'); b.set(15, 1, 4, 'potted_fern')
    return b


# ------------------------------------------------------------------------------------------------ Pokemon Tower
def tower_stairs(k, N, oz):
    """Floor k's flight up to floor k+1 as [(x, z, step, facing)]: five steps, two wide, against the north wall going east
    on even floors and the south wall going west on odd ones, so no flight runs over the one below it."""
    a, c = k, N - 1 - k
    if k % 2 == 0:
        return [(a + 3 + i, a + 3 + oz + dz, i, 'east') for i in range(5) for dz in (0, 1)]
    return [(c - 3 - i, c - 3 + oz - dz, i, 'west') for i in range(5) for dz in (0, 1)]


def pokemon_tower():
    """Lavender's tower: a stepped grey tower of seven floors, each a block in from the one below with a light ledge
    (FRLG), dark stone and purple windows (LGPE); graves on every floor, stairs up one side, Mr. Fuji's altar on top."""
    N, F, H = 21, 7, 5            # base width, floors, floor height
    oz = 3                        # the tower stands behind a short forecourt
    b = Build(N, F * H + 12, N + oz)
    wall, corner, band = 'deepslate_tiles', 'polished_deepslate', 'smooth_stone_slab'
    for k in range(F):
        a, c = k, N - 1 - k                        # this floor's walls, x and z (z offset by oz)
        y = k * H
        fill(b, a, y, a + oz, c, y, c + oz, 'polished_blackstone_bricks' if k == 0 else 'deepslate_bricks')
        walls(b, a, a + oz, c, c + oz, y + 1, y + H - 1, wall, corner)
        if k > 0:                                  # the ledge on top of the floor below
            for x in range(a - 1, c + 2):
                for z in (a - 1 + oz, c + 1 + oz):
                    b.set(x, y, z, band, slab('bottom'))
            for z in range(a + oz, c + oz + 1):
                for x in (a - 1, c + 1):
                    b.set(x, y, z, band, slab('bottom'))
        m = N // 2
        for side in range(4):                      # purple windows in each face
            for d in (-3, 0, 3) if c - a >= 10 else (0,):
                for yy in (y + 2, y + 3):
                    if side == 0 and k == 0 and d == 0:
                        continue
                    pos = [(m + d, yy, a + oz), (m + d, yy, c + oz), (a, yy, m + d + oz), (c, yy, m + d + oz)][side]
                    b.set(*pos, 'purple_stained_glass_pane')
        b.set(a + 1, y + H - 1, a + oz + 1, 'soul_lantern', {'hanging': 'true', 'waterlogged': 'false'})
        b.set(c - 1, y + H - 1, c + oz - 1, 'soul_lantern', {'hanging': 'true', 'waterlogged': 'false'})
        # stairs up to the next floor, and the hole they come up through
        if k < F - 1:
            for x, z, i, face in tower_stairs(k, N, oz):
                b.set(x, y + 1 + i, z, 'deepslate_tile_stairs', stair(face))
                for q in range(y + 1, y + 1 + i):
                    b.set(x, q, z, 'deepslate_tiles')
        # graves: rows of headstones with a candle, clear of this floor's stairs, the stairs arriving from below, the walls
        # and the way in
        near = [(x, z) for x, z, _, _ in tower_stairs(k, N, oz) + (tower_stairs(k - 1, N, oz) if k > 0 else [])]
        for x in range(a + 2, c - 1, 3):
            for z in range(a + oz + 2, c + oz - 1, 3):
                if any(abs(x - sx) <= 1 and abs(z - sz) <= 1 for sx, sz in near):
                    continue
                if k == 0 and abs(x - m) <= 1 and z < oz + 10:
                    continue
                if k == F - 1:
                    continue
                b.set(x, y + 1, z, 'mossy_stone_brick_wall' if (x + z + k) % 3 == 0 else 'stone_brick_wall')
                if (x * 7 + z * 3 + k) % 4 == 0:
                    b.set(x, y + 2, z, 'candle', {'candles': '2', 'lit': 'true', 'waterlogged': 'false'})
    # holes: each floor's slab is opened over the stairs from the floor below (all but the top step, which lands on it)
    for k in range(F - 1):
        for x, z, i, _ in tower_stairs(k, N, oz):
            if i < 4:
                b.set(x, (k + 1) * H, z, 'air')
    # the top floor: Mr. Fuji's altar
    yt, m = (F - 1) * H, N // 2
    fill(b, m - 1, yt + 1, m + oz + 1, m + 1, yt + 1, m + oz + 1, 'polished_blackstone_bricks')
    for x in (m - 1, m + 1):
        b.set(x, yt + 2, m + oz + 1, 'candle', {'candles': '4', 'lit': 'true', 'waterlogged': 'false'})
    b.set(m, yt + 2, m + oz + 1, 'soul_lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # roof: a stepped cap and a spire
    a, c, y = F, N - 1 - F, F * H
    for i in range(0, (c - a) // 2 + 1):
        for x in range(a + i - 1, c - i + 2):
            for z in range(a + i - 1 + oz, c - i + 2 + oz):
                edge = x in (a + i - 1, c - i + 1) or z in (a + i - 1 + oz, c - i + 1 + oz)
                if edge or i == (c - a) // 2:
                    b.set(x, y + i, z, 'deepslate_tiles')
    top = y + (c - a) // 2 + 1
    for q in range(top, top + 4):
        b.set(m, q, m + oz, 'polished_deepslate_wall' if q < top + 3 else 'end_rod', {'facing': 'up'} if q == top + 3 else None)
    # the way in: an arched door, steps and two lamps
    door(b, m, oz, 'south', 'dark_oak'); b.set(m, 3, oz, 'purple_stained_glass_pane')
    for x in (m - 1, m + 1):
        b.set(x, 3, oz, 'polished_deepslate_stairs', stair('east' if x < m else 'west', 'top'))
    for z in range(0, oz):
        for x in range(m - 2, m + 3):
            b.set(x, 0, z, 'polished_deepslate')
    lamp_post(b, m - 4, 1, h=3, post='blackstone_wall'); lamp_post(b, m + 4, 1, h=3, post='blackstone_wall')
    wall_sign(b, m + 2, 2, oz - 1, ['POKéMON TOWER', 'Rest in peace,', 'beloved Pokémon'], 'dark_oak')
    return b


# --------------------------------------------------------------------------------------------------- Game Corner
CORNERS = {
    # Celadon (LGPE): white front, purple-and-white striped awning, big neon sign.
    'game_corner_celadon': dict(wall='white_concrete', stripe=('purpur', 'quartz'), sign='magenta', glass='glass', name=['ROCKET', 'GAME CORNER']),
    # Goldenrod (HGSS): a purple building with big blue windows and a gold coin over the door.
    'game_corner_goldenrod': dict(wall='purple_terracotta', stripe=('purpur', 'purpur'), sign='yellow', glass='light_blue_stained_glass', name=['GOLDENROD', 'GAME CORNER']),
    # Veilstone (DPPt): sandy walls and a pink sign.
    'game_corner_veilstone': dict(wall='smooth_sandstone', stripe=('cut_sandstone', 'cut_sandstone'), sign='pink', glass='glass', name=['VEILSTONE', 'GAME CORNER']),
    # Mauville (RSE): white walls under a pink-and-white striped roof.
    'game_corner_mauville': dict(wall='white_concrete', stripe=('pink_terracotta', 'white_terracotta'), sign='magenta', glass='glass', name=['MAUVILLE', 'GAME CORNER']),
}
STAIRS_OF = {'purpur': 'purpur', 'quartz': 'quartz', 'cut_sandstone': 'smooth_sandstone'}


def game_corner(style):
    s = CORNERS[style]
    W, D = 31, 25
    b = Build(W, 14, D)
    x0, x1, z0, z1 = 0, W - 1, 2, D - 1
    fill(b, x0, 0, z0, x1, 0, z1, 'red_concrete')
    fill(b, 10, 0, 0, 20, 0, 1, 'smooth_stone')
    walls(b, x0, z0, x1, z1, 1, 8, s['wall'], 'quartz_pillar' if 'sandstone' not in s['wall'] else 'cut_sandstone')
    fill(b, x0, 9, z0, x1, 9, z1, s['wall'])                      # flat roof with a parapet
    walls(b, x0, z0, x1, z1, 10, 10, s['wall'])
    # glass front, doors in the middle
    for x in range(2, W - 2):
        if 13 <= x <= 17:
            continue
        for y in (2, 3, 4):
            b.set(x, y, z0, s['glass'] + '_pane')
    for x in (14, 16):
        door(b, x, z0, 'south', 'birch', hinge='left' if x == 14 else 'right')
    b.set(15, 1, z0, 'air'); b.set(15, 2, z0, 'air')
    # striped awning over the front
    for x in range(x0, x1 + 1):
        mat = s['stripe'][(x // 2) % 2]
        st = STAIRS_OF.get(mat)
        if st:
            b.set(x, 6, z0 - 1, st + '_stairs', stair('south'))
        else:
            b.set(x, 6, z0 - 1, mat)
    # the sign band: coloured glass lit from behind, and the name in glowing letters
    for x in range(6, W - 6):
        b.set(x, 8, z0 - 1, '%s_stained_glass' % s['sign'])
        b.set(x, 7, z0, 'glowstone'); b.set(x, 8, z0, 'glowstone')
    for i, x in enumerate((13, 14, 16, 17)):
        b.set(x, 7, z0 - 1, 'oak_wall_sign', {'facing': 'north', 'waterlogged': 'false'},
              sign(['', s['name'][0] if i < 2 else s['name'][1], ''], glow=True, colour='yellow'))
    if style == 'game_corner_goldenrod':                          # the gold coin over the door
        for x, y in ((15, 9), (14, 10), (16, 10), (15, 11), (15, 10)):
            b.set(x, y, z0 - 1, 'yellow_concrete' if (x, y) != (15, 10) else 'gold_block')
    # inside: rows of slot machines back to back, a stool at each; the prize counter at the back
    for row in (4, 10, 19, 25):
        for z in range(z0 + 5, z1 - 4):
            for x, face, out in ((row, 'west', row - 1), (row + 1, 'east', row + 2)):
                b.set(x, 1, z, 'red_terracotta')
                b.set(x, 2, z, 'glowstone')
                b.set(x, 3, z, 'yellow_concrete')
                b.set(out, 2, z, 'stone_button', {'face': 'wall', 'facing': face, 'powered': 'false'})
    for x in range(8, W - 8):                                    # the coin and prize counter
        b.set(x, 1, z1 - 2, 'quartz_block' if x in (8, W - 9) else 'smooth_quartz_slab', slab('top') if 8 < x < W - 9 else None)
    wall_sign(b, 15, 3, z1 - 1, ['COIN', 'EXCHANGE'], facing='north')
    for x in range(3, W - 3, 5):
        for z in range(z0 + 3, z1, 5):
            b.set(x, 8, z, 'sea_lantern')
    if style == 'game_corner_celadon':                            # the poster that hides Team Rocket's switch
        b.set(x1 - 1, 2, z1 - 3, 'red_wall_banner', {'facing': 'west'})
    return b


# ------------------------------------------------------------------------------------------------------ Day Care
def day_care():
    """The Day Care (LGPE): a white cottage with a red roof and round windows, and behind it a fenced yard where the
    Pokemon stay, with two of Cobblemon's pastures."""
    W, D = 23, 33
    b = Build(W, 14, D)
    hx0, hx1, hz0, hz1 = 5, 17, 2, 12
    fill(b, 0, 0, 0, W - 1, 0, D - 1, 'grass_block')
    fill(b, 10, 0, 0, 12, 0, hz0 - 1, 'dirt_path')
    fill(b, hx0, 0, hz0, hx1, 0, hz1, 'oak_planks')
    walls(b, hx0, hz0, hx1, hz1, 1, 4, 'white_terracotta', 'stripped_oak_log')
    gable(b, hx0, hz0, hx1, hz1, 5, 'mangrove', 'white_terracotta')
    fill(b, hx0 + 1, 5, hz0 + 1, hx1 - 1, 5, hz1 - 1, 'oak_planks')
    for x in (8, 14):                                             # round windows
        b.set(x, 2, hz0, 'glass_pane'); b.set(x, 3, hz0, 'glass_pane')
    for z in (5, 9):
        for x in (hx0, hx1):
            b.set(x, 2, z, 'glass_pane'); b.set(x, 3, z, 'glass_pane')
    door(b, 11, hz0, 'south')
    door(b, 11, hz1, 'north')                                      # out to the yard
    wall_sign(b, 13, 2, hz0 - 1, ['POKéMON', 'DAY CARE'])
    for x in (9, 13):
        b.set(x, 1, 0, 'poppy')
    # inside: the counter, a sofa, a table, and a bed each for the old couple, who live here
    for x in range(7, 16):
        if x != 11:
            b.set(x, 1, 6, 'oak_slab', slab('top'))
    b.set(7, 1, 10, 'red_bed', {'facing': 'south', 'part': 'head', 'occupied': 'false'})
    b.set(7, 1, 9, 'red_bed', {'facing': 'south', 'part': 'foot', 'occupied': 'false'})
    b.set(9, 1, 10, 'blue_bed', {'facing': 'south', 'part': 'head', 'occupied': 'false'})
    b.set(9, 1, 9, 'blue_bed', {'facing': 'south', 'part': 'foot', 'occupied': 'false'})
    for x in (8, 12):   # the Day Care couple: villagers that stay (their beds are the only ones near)
        b.entity(x, 1, 8, {'id': 'minecraft:villager', 'PersistenceRequired': Byte(1),
                           'VillagerData': {'type': 'minecraft:plains', 'profession': 'minecraft:none', 'level': Int(1)}})
    for z in (9, 10):
        b.set(15, 1, z, 'oak_stairs', stair('east'))
    b.set(13, 1, 10, 'oak_fence'); b.set(13, 2, 10, 'oak_pressure_plate', {'powered': 'false'})
    b.set(9, 4, 8, 'lantern', {'hanging': 'true', 'waterlogged': 'false'}); b.set(13, 4, 4, 'lantern', {'hanging': 'true', 'waterlogged': 'false'})
    b.set(16, 1, 3, 'potted_red_tulip'); b.set(6, 1, 3, 'potted_blue_orchid')
    # the yard: a white picket fence, two pastures, a pond, hay and flowers
    yz0, yz1, yx0, yx1 = hz1 + 1, D - 1, 1, W - 2
    for x in range(yx0, yx1 + 1):
        for z in (yz0, yz1):
            if not (z == yz0 and hx0 <= x <= hx1):
                b.set(x, 1, z, 'birch_fence')
    for z in range(yz0, yz1 + 1):
        for x in (yx0, yx1):
            b.set(x, 1, z, 'birch_fence')
    b.set(yx0, 1, yz0 + 6, 'birch_fence_gate', {'facing': 'west', 'in_wall': 'false', 'open': 'false', 'powered': 'false'})
    for x, z in ((6, 22), (16, 22)):
        b.set(x, 1, z, C + 'pasture', {'facing': 'north', 'part': 'bottom', 'on': 'false', 'waterlogged': 'false'})
        b.set(x, 2, z, C + 'pasture', {'facing': 'north', 'part': 'top', 'on': 'false', 'waterlogged': 'false'})
    fill(b, 9, 0, 25, 13, 0, 28, 'water')
    for x, z in ((8, 25), (14, 28)):
        b.set(x, 0, z, 'moss_block')
    for x, z in ((3, 29), (4, 29), (3, 28)):
        b.set(x, 1, z, 'hay_block', {'axis': 'y'})
    for i, (x, z) in enumerate(((4, 17), (18, 18), (12, 20), (5, 26), (18, 27), (10, 31), (15, 15))):
        b.set(x, 1, z, ('dandelion', 'poppy', 'oxeye_daisy', 'cornflower', 'allium')[i % 5])
    b.set(19, 1, 30, 'composter', {'level': '0'}); b.set(20, 1, 30, 'water_cauldron', {'level': '3'})
    lamp_post(b, 9, 0); lamp_post(b, 13, 0)
    return b


# ----------------------------------------------------------------------------------------------- Devon Corporation
def devon():
    """Devon's head office in Rustboro (RSE): a big pale stone block of six floors, columns between rows of windows,
    a columned entrance and DEVON over it. The lobby has a reception desk; ladders in the back corner go up."""
    W, D, FL, H = 33, 29, 6, 5
    b = Build(W, FL * H + 6, D)
    x0, x1, z0, z1 = 0, W - 1, 3, D - 1
    fill(b, 8, 0, 0, 24, 0, z0 - 1, 'smooth_stone')
    for k in range(FL):
        y = k * H
        fill(b, x0, y, z0, x1, y, z1, 'polished_andesite' if k == 0 else 'smooth_stone')
        walls(b, x0, z0, x1, z1, y + 1, y + H - 1, 'smooth_sandstone', 'stone_bricks')
        for x in range(x0 + 2, x1 - 1, 3):          # windows between columns, all round
            for yy in range(y + 2, y + H - 1):
                for z in (z0, z1):
                    b.set(x, yy, z, 'glass_pane'); b.set(x + 1, yy, z, 'glass_pane')
        for z in range(z0 + 2, z1 - 1, 3):
            for yy in range(y + 2, y + H - 1):
                for x in (x0, x1):
                    b.set(x, yy, z, 'glass_pane'); b.set(x, yy, z + 1, 'glass_pane')
        for x in range(x0, x1 + 1):                   # a stone band at each floor
            for z in (z0, z1):
                b.set(x, y + H - 1, z, 'stone_bricks')
        for x in range(4, W - 4, 6):
            for z in range(z0 + 4, z1 - 2, 6):
                b.set(x, y + H - 1, z, 'sea_lantern')
        for q in range(y + 1, y + H + (0 if k == FL - 1 else 1)):   # ladders in the back corner, through each floor
            b.set(x1 - 2, q, z1 - 1, 'ladder', {'facing': 'north', 'waterlogged': 'false'})
    yt = FL * H
    fill(b, x0, yt, z0, x1, yt, z1, 'smooth_stone')
    walls(b, x0, z0, x1, z1, yt + 1, yt + 1, 'stone_brick_wall')
    b.set(x1 - 2, yt, z1 - 1, 'ladder', {'facing': 'north', 'waterlogged': 'false'})
    # the entrance: four columns under a canopy, glass doors, DEVON in lit letters
    m = W // 2
    for x in (m - 5, m - 2, m + 2, m + 5):
        fill(b, x, 1, 0, x, 6, 0, 'quartz_pillar', {'axis': 'y'})
    fill(b, m - 6, 7, 0, m + 6, 7, z0 - 1, 'smooth_quartz_slab', slab('bottom'))
    for x in (m - 1, m + 1):
        door(b, x, z0, 'south', 'birch', hinge='left' if x < m else 'right')
    b.set(m, 1, z0, 'air'); b.set(m, 2, z0, 'air')
    for x in range(m - 4, m + 5):
        b.set(x, 8, z0 - 1, 'blue_concrete')
    wall_sign(b, m, 9, z0 - 1, ['', 'DEVON', 'CORPORATION', ''], glow=True, colour='white')
    # lobby: the reception desk and plants
    for x in range(m - 4, m + 5):
        b.set(x, 1, z0 + 8, 'polished_diorite_slab', slab('top'))
    for x in (2, W - 3):
        b.set(x, 1, z0 + 2, 'potted_bamboo')
    return b


BUILDINGS = {**{k: (lambda k=k: lab(k)) for k in LABS},
             'pokemon_tower': pokemon_tower,
             **{k: (lambda k=k: game_corner(k)) for k in CORNERS},
             'daycare': day_care, 'devon': devon}
# Structure ids -> template; several day cares share one template (STORY_LANDMARKS is keyed by structure id).
IDS = {**{k: k for k in LABS}, 'pokemon_tower': 'pokemon_tower', **{k: k for k in CORNERS}, 'devon': 'devon',
       'daycare_route5': 'daycare', 'daycare_route34': 'daycare', 'daycare_route117': 'daycare', 'daycare_solaceon': 'daycare'}


def main():
    out = os.path.join(RES, 'structure', 'landmarks')
    os.makedirs(out, exist_ok=True)
    for name, make in BUILDINGS.items():
        b = make()
        b.fill_air(1)  # saved air clears grass, flowers and saplings already standing where the building goes
        path, n, p = b.save(os.path.join(HERE, name + '.nbt'), keep_air=True)
        shutil.copyfile(path, os.path.join(out, name + '.nbt'))
        print('%-24s %3d x %3d x %3d  %6d blocks' % (name, b.size[0], b.size[1], b.size[2], n))
    for sid, tpl in IDS.items():
        with open(os.path.join(RES, 'worldgen', 'structure', sid + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
            json.dump({'type': 'minecraft:jigsaw', 'biomes': '#minecraft:is_overworld', 'step': 'surface_structures', 'spawn_overrides': {},
                       'terrain_adaptation': 'beard_thin', 'start_pool': 'cobbleregions:' + sid, 'size': 1, 'start_height': {'absolute': 0},
                       'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 64, 'use_expansion_hack': False}, fh, indent=2)
            fh.write('\n')
        with open(os.path.join(RES, 'worldgen', 'template_pool', sid + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
            json.dump({'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {
                'element_type': 'minecraft:single_pool_element', 'location': 'cobbleregions:landmarks/' + tpl,
                'processors': 'minecraft:empty', 'projection': 'rigid',
                'override_liquid_settings': 'ignore_waterlogging'}}]}, fh, indent=2)
            fh.write('\n')


if __name__ == '__main__':
    main()
