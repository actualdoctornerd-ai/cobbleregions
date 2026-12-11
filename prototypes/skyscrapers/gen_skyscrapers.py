"""Generate prototype skyscraper structure templates for Cobble Regions cities.

Writes gzipped structure-block templates (DataVersion 3955, MC 1.21.1) into
this folder. Nothing loads them: they live outside src/ on purpose.

Conventions shared by every template
  * +x = east, +z = south.  The street / front is the NORTH edge (z = 0).
  * y = 0 is street level: sidewalk strip z = 0..2, ground-floor slab of the
    building at y = 0, entrance door at y = 1..2 on the north wall.
  * One minecraft:jigsaw at (centre x, 0, 0) facing north (orientation
    north_up), name cobbleregions:building_front, target cobbleregions:street, pool
    cobbleregions:city/streets (placeholders, nothing resolves them yet).
  * Interior volume is written as explicit air (clears terrain); everything
    outside the building mass is left out (= structure void).

Variation: every base design takes a Variant (footprint +-4, floor count,
roof feature, glass / cladding / accent palette swaps, mirroring);
sample_variant(base, seed, scheme=...) draws one reproducibly from a muted
colour scheme. Variant() defaults = the base design.

Detail pass (details.py): pilasters, ledges, cornices, sills, awnings, shop
fronts, fire escapes, AC units, banners, frontage props, a roof access housing
at the roof edge, rooftop clutter, and furnished lobbies / floors.

Run:  python gen_skyscrapers.py
"""
import json
import math
import os
import random

import interiors as IN
import details as D
import villagers as VW

import door_carpets
from nbt_io import Double, Float, Int, List, TAG_COMPOUND, write_file
COBBLEVERSE_SERVER = os.environ.get('COBBLEVERSE_SERVER', '')  # a COBBLEVERSE server folder (mods/, datapacks/, versions/); see docs/guides/structures.md

OUT = os.path.dirname(os.path.abspath(__file__))
DATA_VERSION = 3955

M = 'minecraft:'
CF = 'cobblefurnies:'   # already used by COBBLEVERSE structures (radio tower, HQ)

# blocks that get pane-style N/S/E/W connection properties computed
PANE_LIKE = ('_pane', 'iron_bars')
# blocks that panes do NOT connect to
NON_SOLID_HINT = ('air', 'stairs', 'slab', 'carpet', 'ladder', 'door', 'torch', 'lantern',
                  'end_rod', 'lightning_rod', 'potted_', 'button', 'lever', 'trapdoor', 'jigsaw',
                  'banner', 'sign', 'flower', 'leaves', 'grass', 'fern')


class Build:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.b = {}
        self.noplace = set()        # (x, z) cells furniture must never use (stair cores)
        self.keep = set()           # (x, y, z) cells nothing is put on (doorways: details.keep_clear)
        self.entities = []          # [((x, y, z) floats, typed nbt compound)]

    def set(self, x, y, z, name, props=None, nbt=None):
        sx, sy, sz = self.size
        if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz):
            raise ValueError('out of bounds %r in %r' % ((x, y, z), self.size))
        if ':' not in name:
            name = M + name
        self.b[(x, y, z)] = (name, dict(props or {}), nbt)

    def inb(self, x, y, z):
        sx, sy, sz = self.size
        return 0 <= x < sx and 0 <= y < sy and 0 <= z < sz

    def get(self, x, y, z):
        v = self.b.get((x, y, z))
        return v[0] if v else None

    def fill(self, x0, y0, z0, x1, y1, z1, name, props=None):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, name, props)

    # -------------------------------------------------------------- output
    def _fix_panes(self):
        dirs = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
        for (x, y, z), (n, p, nbt) in list(self.b.items()):
            if n.endswith(PANE_LIKE):
                for d, (dx, dz) in dirs.items():
                    nb = self.get(x + dx, y, z + dz)
                    ok = nb is not None and (nb.endswith(PANE_LIKE) or 'glass' in nb or
                                             not any(h in nb for h in NON_SOLID_HINT))
                    p[d] = 'true' if ok else 'false'
                p.setdefault('waterlogged', 'false')

    def save(self, fname):
        self._fix_panes()
        doors = [(*k, v[1]['facing']) for k, v in self.b.items() if v[0].endswith('_door') and v[1].get('half') == 'lower']
        for k in door_carpets.at_doors(doors):   # villagers lose their way over a carpet at a door
            if (self.get(*k) or '').endswith('_carpet'):
                self.set(*k, 'air')
        top = max(p[1] for p in self.b) + 1          # trim unused headroom
        self.size = (self.size[0], top, self.size[2])
        palette, index, blocks = [], {}, []
        for pos in sorted(self.b, key=lambda p: (p[1], p[2], p[0])):
            n, p, nbt = self.b[pos]
            key = (n, tuple(sorted(p.items())))
            if key not in index:
                index[key] = len(palette)
                e = {'Name': n}
                if p:
                    e['Properties'] = {k: str(v) for k, v in sorted(p.items())}
                palette.append(e)
            blk = {'state': Int(index[key]), 'pos': List(3, [Int(c) for c in pos])}
            if nbt is not None:
                blk['nbt'] = nbt
            blocks.append(blk)
        root = {
            'DataVersion': Int(DATA_VERSION),
            'size': List(3, [Int(c) for c in self.size]),
            'palette': List(TAG_COMPOUND, palette),
            'blocks': List(TAG_COMPOUND, blocks),
            'entities': List(TAG_COMPOUND, [entity_entry(p_, n_) for p_, n_ in self.entities]),
        }
        path = os.path.join(OUT, fname)
        write_file(path, root)
        return path, len(blocks), len(palette)


def entity_entry(pos, nbt):
    x, y, z = pos
    nbt = dict(nbt)
    nbt.pop('UUID', None)                     # vanilla drops it on placement anyway; avoid duplicates
    nbt['Pos'] = List(6, [Double(x), Double(y), Double(z)])
    return {'pos': List(6, [Double(x), Double(y), Double(z)]),
            'blockPos': List(3, [Int(int(math.floor(x))), Int(int(math.floor(y))), Int(int(math.floor(z)))]),
            'nbt': nbt}


# ------------------------------------------------------------------ helpers
def stair(facing, half='bottom'):
    return {'facing': facing, 'half': half, 'shape': 'straight', 'waterlogged': 'false'}


def slab(kind='bottom'):
    return {'type': kind, 'waterlogged': 'false'}


def door(b, x, y, z, name, facing, hinge):
    b.set(x, y, z, name, {'facing': facing, 'half': 'lower', 'hinge': hinge, 'open': 'false', 'powered': 'false'})
    b.set(x, y + 1, z, name, {'facing': facing, 'half': 'upper', 'hinge': hinge, 'open': 'false', 'powered': 'false'})


def jigsaw(b, x, z, final_state):
    b.set(x, 0, z, 'jigsaw', {'orientation': 'north_up'}, nbt={
        'id': 'minecraft:jigsaw',
        'name': 'cobbleregions:building_front',
        'target': 'cobbleregions:street',
        'pool': 'cobbleregions:city/streets',
        'joint': 'rollable',
        'final_state': final_state,
        'placement_priority': Int(0),
        'selection_priority': Int(0),
    })


def sidewalk(b, w, depth=3, main='polished_andesite', edge='smooth_stone'):
    for x in range(w):
        for z in range(depth):
            b.set(x, 0, z, edge if z == 0 else main)


def perimeter(x0, z0, w, d):
    """Yield (x, z, side, u, L, corner) around a w x d rectangle."""
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            on_n, on_s = z == z0, z == z0 + d - 1
            on_w, on_e = x == x0, x == x0 + w - 1
            if not (on_n or on_s or on_w or on_e):
                continue
            corner = (on_n or on_s) and (on_w or on_e)
            if on_n: side, u, L = 'N', x - x0, w
            elif on_s: side, u, L = 'S', x - x0, w
            elif on_w: side, u, L = 'W', z - z0, d
            else: side, u, L = 'E', z - z0, d
            yield x, z, side, u, L, corner


def section(b, x0, z0, w, d, f0, f1, h, facade, floor_blk, light_blk='sea_lantern',
            light_step=6, roof_blk=None, parapet=None, terrace_door=False):
    """Stack floors f0..f1-1 (floor-to-floor h) on footprint (x0,z0,w,d).

    facade(side, u, L, k, f, corner) -> block name (or (name, props)); k is the
    height inside the floor (0 = slab level).  The roof slab goes at y=f1*h and an
    optional 1-high parapet on top of it.  Above the ground floor, a window runs on up to the ceiling: the
    facade's top row is glass wherever the row under it is.
    """
    b.floors = getattr(b, 'floors', []) + [(x0, z0, w, d, f, h) for f in range(f0, f1)]
    for f in range(f0, f1):
        yf = f * h
        for k in range(h):
            y = yf + k
            # interior
            for x in range(x0 + 1, x0 + w - 1):
                for z in range(z0 + 1, z0 + d - 1):
                    if k == 0:
                        lx, lz = x - x0, z - z0
                        if light_blk and lx % light_step == 3 and lz % light_step == 3:
                            b.set(x, y, z, light_blk)
                        else:
                            b.set(x, y, z, floor_blk(x, z, f) if callable(floor_blk) else floor_blk)
                    else:
                        b.set(x, y, z, 'air')
            # facade
            for x, z, side, u, L, corner in perimeter(x0, z0, w, d):
                v = facade(side, u, L, k, f, corner)
                if f > 0 and k == h - 1 and h > 3:
                    under = facade(side, u, L, k - 1, f, corner)
                    if isinstance(under, str) and 'glass' in under:
                        v = under
                if isinstance(v, tuple):
                    b.set(x, y, z, v[0], v[1])
                else:
                    b.set(x, y, z, v)
        if terrace_door and f == f0 and f0 > 0:
            cx = x0 + w // 2
            for dx in (-1, 0):
                for k in (1, 2):
                    b.set(cx + dx, yf + k, z0, 'air')
    yr = f1 * h
    if roof_blk:
        b.fill(x0, yr, z0, x0 + w - 1, yr, z0 + d - 1, roof_blk)
    if parapet:
        for x, z, side, u, L, corner in perimeter(x0, z0, w, d):
            b.set(x, yr + 1, z, parapet(side, u, L, corner) if callable(parapet) else parapet)


def lift_x(bx0, cx0):
    """Where the ladder shaft goes in a corridor with a doorway every six blocks (at 3 and 4): clear of them."""
    return min((x for x in range(cx0, cx0 + 6) if (x - bx0) % 6 in (0, 1)), key=lambda x: abs(x - cx0 - 2))


def core(b, cx0, cz0, h, n_floors, wall, ladder_x=None, roof_hatch=False, hatch_blk=None):
    """Stairs two wide + ladder 'elevator' shaft serving floors 0..n_floors-1.

    Stairwell interior: x cx0-1..cx0+h+1, lanes z = cz0 and cz0+1.  Every flight runs up eastwards over both lanes, above
    the one below, from the two-deep landing at cx0-1 to the one at cx0+h+1; a two-wide doorway in the south wall at both
    ends of every floor, and the two rows south of it are kept clear to walk back for the next flight.
    Ladder shaft: cell (lx, cz0-2), ladder on its west wall, exit east, walls around; it runs up to a roof hatch.
    """
    top = n_floors - 1                      # last floor reached by stairs
    y_top = n_floors * h                    # roof slab y
    xa, xb = cx0 - 1, cx0 + h + 1           # the stairwell's inside
    xw0, xw1 = xa - 1, xb + 1
    lx = ladder_x if ladder_x is not None else cx0 + 2
    lz = cz0 - 2
    b.noplace |= {(x, z) for x in range(xw0, xw1 + 1) for z in range(cz0 - 1, cz0 + 3)}
    b.noplace |= {(x, z) for x in (lx - 1, lx, lx + 1) for z in (lz - 1, lz)}
    for f in range(n_floors):
        yf = f * h
        for k in range(h):
            y = yf + k
            # stairwell walls (on a slim tower's side, the facade is the wall)
            for x in range(xw0, xw1 + 1):
                for z in (cz0 - 1, cz0 + 2):
                    if x != xw0 or b.get(x, y, z) in (None, M + 'air'):
                        b.set(x, y, z, wall)
            for z in (cz0, cz0 + 1):
                for x in (xw0, xw1):
                    if x != xw0 or b.get(x, y, z) in (None, M + 'air'):
                        b.set(x, y, z, wall)
            # stairwell interior
            for x in range(xa, xb + 1):
                for z in (cz0, cz0 + 1):
                    b.set(x, y, z, wall if k == 0 and (f == 0 or x <= cx0 or x == xb) else 'air')
            # ladder shaft walls (west, north, east) and ladder
            b.set(lx - 1, y, lz, wall)
            b.set(lx + 1, y, lz, wall)
            b.set(lx - 1, y, lz - 1, wall); b.set(lx, y, lz - 1, wall); b.set(lx + 1, y, lz - 1, wall)
            b.set(lx, y, lz, 'ladder', {'facing': 'east', 'waterlogged': 'false'})
        D.way_through(b, [(xa, cz0 + 2), (cx0, cz0 + 2)] + ([(xb - 1, cz0 + 2), (xb, cz0 + 2)] if f else []), yf + 1, False)
        D.keep_clear(b, range(xa, xb + 1), (cz0 + 3, cz0 + 4), yf + 1)
        # ladder exit east at each floor: the east wall cell opens
        for k in (1, 2):
            b.set(lx + 1, yf + k, lz, 'air')
    # flights (after all floors, so the next floor's slab pass can't erase the top step)
    for f in range(top):
        for i in range(h):
            for z in (cz0, cz0 + 1):
                b.set(cx0 + 1 + i, f * h + 1 + i, z, 'stone_brick_stairs', stair('east'))
    for i in range(min(top, 1) * (h + 1)):                  # solid under the first flight: no sealed pocket there
        for k in range(1, min(i, h - 1) + 1):
            for z in (cz0, cz0 + 1):
                b.set(cx0 + 1 + i, k, z, wall)
    # doormats at the ladder exit (keeps furniture out)
    for f in range(n_floors):
        yf = f * h
        for cell in ((lx + 2, lz), (lx + 1, lz)):
            if b.get(cell[0], yf + 1, cell[1]) == M + 'air':
                b.set(cell[0], yf + 1, cell[1], 'gray_carpet')
    # cap the stairwell under the roof with a solid ceiling
    for x in range(xa, xb + 1):
        for z in (cz0, cz0 + 1):
            b.set(x, y_top, z, wall)
    if roof_hatch:
        hb = hatch_blk or wall
        # ladder continues through the roof slab and 1 above; hatch house 3x3x4
        b.set(lx, y_top, lz, 'ladder', {'facing': 'east', 'waterlogged': 'false'})
        for k in range(1, 4):
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    if dx == 0 and dz == 0:
                        b.set(lx, y_top + k, lz, 'ladder' if k < 3 else 'air',
                              {'facing': 'east', 'waterlogged': 'false'} if k < 3 else None)
                    else:
                        b.set(lx + dx, y_top + k, lz + dz, hb)
        for k in (1, 2):
            b.set(lx + 1, y_top + k, lz, 'air')       # door out east
        b.fill(lx - 1, y_top + 4, lz - 1, lx + 1, y_top + 4, lz + 1, hb)
        b.set(lx, y_top + 4, lz, 'sea_lantern')


def lobby_runner(b, x, z0, z1, carpet=CF + 'red_poke_wool_carpet'):
    for z in range(z0, z1 + 1):
        for dx in (-1, 0, 1):
            if b.get(x + dx, 1, z) == M + 'air':
                b.set(x + dx, 1, z, carpet)


def entrance(b, cx, z, w, frame, door_blk, canopy=None, canopy_depth=2):
    """Double door (2 wide) centred at cx on wall line z, glass transom above."""
    for dx in range(-(w // 2), w - w // 2):
        for k in (1, 2, 3):
            b.set(cx + dx, k, z, 'air')
    door(b, cx - 1, 1, z, door_blk, 'north', 'left')
    door(b, cx, 1, z, door_blk, 'north', 'right')
    b.set(cx - 1, 3, z, 'glass'); b.set(cx, 3, z, 'glass')
    for dx in range(-(w // 2), w - w // 2):
        if dx not in (-1, 0):
            for k in (1, 2, 3):
                b.set(cx + dx, k, z, 'glass')
    if canopy:
        for dx in range(-(w // 2) - 1, w - w // 2 + 1):
            for dz in range(1, canopy_depth + 1):
                b.set(cx + dx, 4, z - dz, canopy, slab('top') if 'slab' in canopy else None)





# =================================================================== variation
IN_LOBBY = ('office', 'galactic', 'broadcast', 'small_office', 'hotel', 'civic', 'apartments')   # dressed ground floors
IN_ALL = ('broadcast', 'civic')                 # upper floors with no furniture plan of their own, dressed here

MAX_Y = 79                     # 80-block cap: highest allowed block y

# base plot sizes (template x, z) at dw = dd = 0
BASE_PLOT = {'office': (29, 31), 'galactic': (35, 37), 'broadcast': (29, 31),
             'apartments': (29, 29), 'dept': (35, 37)}
# floor-count limits that keep each base under the cap (default first)
FLOORS = {'office': (14, 5, 14), 'galactic': (9, 3, 9), 'broadcast': (11, 9, 11),
          'apartments': (12, 3, 16), 'dept': (8, 3, 10)}
ROOFS = {'office': ['default', 'helipad', 'mast', 'antenna_cluster', 'roof_garden'],
         'galactic': ['default', 'default', 'default', 'mast', 'antenna_cluster'],
         'broadcast': ['default'],
         'apartments': ['default', 'roof_garden', 'antenna_cluster', 'water_tank'],
         'dept': ['default', 'default', 'helipad', 'roof_garden', 'antenna_cluster']}

# palette axes: option name -> exact-name substitutions (vanilla only).
# The first option of each axis is the base design's own look.
_SAND = {'light_gray_concrete': 'smooth_sandstone', 'smooth_quartz': 'cut_sandstone',
         'quartz_pillar': 'chiseled_sandstone', 'smooth_quartz_slab': 'smooth_sandstone_slab',
         'smooth_quartz_stairs': 'smooth_sandstone_stairs'}
PALETTES = {
    'office': {
        'glass': {'blue': {}, 'cyan': {'light_blue_stained_glass': 'cyan_stained_glass'},
                  'smoke': {'light_blue_stained_glass': 'light_gray_stained_glass'},
                  'navy': {'light_blue_stained_glass': 'blue_stained_glass'},
                  'clear': {'light_blue_stained_glass': 'glass'}},
        'cladding': {'grey': {}, 'white': {'light_gray_concrete': 'white_concrete'},
                     'sandstone': dict(_SAND),
                     'deepslate': {'light_gray_concrete': 'polished_deepslate', 'smooth_quartz': 'deepslate_tiles',
                                   'smooth_quartz_slab': 'deepslate_tile_slab', 'smooth_quartz_stairs': 'deepslate_tile_stairs'},
                     'quartz': {'light_gray_concrete': 'quartz_block'},
                     'brick': {'light_gray_concrete': 'bricks', 'smooth_quartz': 'smooth_stone',
                               'smooth_quartz_slab': 'smooth_stone_slab', 'smooth_quartz_stairs': 'stone_brick_stairs'}},
        'accent': {'cyan': {}, 'blue': {'cyan_terracotta': 'blue_terracotta'},
                   'sky': {'cyan_terracotta': 'light_blue_concrete'},
                   'orange': {'cyan_terracotta': 'orange_terracotta'},
                   'green': {'cyan_terracotta': 'lime_terracotta'},
                   'red': {'cyan_terracotta': 'red_terracotta'},
                   'grey': {'cyan_terracotta': 'light_gray_terracotta'},
                   'brown': {'cyan_terracotta': 'brown_terracotta'},
                   'terracotta': {'cyan_terracotta': 'terracotta'}},
    },
    'galactic': {
        'glass': {'blue': {}, 'cyan': {'light_blue_stained_glass': 'cyan_stained_glass'},
                  'smoke': {'light_blue_stained_glass': 'light_gray_stained_glass',
                            'blue_stained_glass': 'gray_stained_glass'},
                  'clear': {'light_blue_stained_glass': 'glass', 'blue_stained_glass': 'light_gray_stained_glass'}},
        'cladding': {'blue': {}, 'cyan': {'blue_concrete': 'cyan_concrete'},
                     'grey': {'blue_concrete': 'gray_concrete'},
                     'black': {'blue_concrete': 'black_concrete'},
                     'purple': {'blue_concrete': 'purple_concrete'},
                     'white': {'blue_concrete': 'light_gray_concrete'},
                     'navy': {'blue_concrete': 'blue_terracotta'},
                     'sand': {'blue_concrete': 'smooth_sandstone'}},
        'accent': {'yellow': {}, 'orange': {'yellow_concrete': 'orange_concrete'},
                   'lime': {'yellow_concrete': 'lime_concrete'},
                   'sky': {'yellow_concrete': 'light_blue_concrete'},
                   'red': {'yellow_concrete': 'red_concrete'}},
    },
    'broadcast': {
        'glass': {'blue': {}, 'cyan': {'light_blue_stained_glass': 'cyan_stained_glass'},
                  'smoke': {'light_blue_stained_glass': 'light_gray_stained_glass'}},
        'cladding': {'grey': {}, 'light': {'gray_concrete': 'light_gray_concrete'},
                     'deepslate': {'gray_concrete': 'polished_deepslate'},
                     'white': {'gray_concrete': 'white_concrete', 'cyan_terracotta': 'light_blue_terracotta'}},
        'accent': {'orange': {}, 'red': {'orange_terracotta': 'red_terracotta'},
                   'redwhite': {'orange_terracotta': 'white_terracotta', 'yellow_concrete': 'red_concrete'},
                   'cyan': {'orange_terracotta': 'cyan_terracotta'},
                   'white': {'orange_terracotta': 'white_terracotta'},
                   'grey': {'orange_terracotta': 'light_gray_terracotta'}},
    },
    'apartments': {
        'glass': {'clear': {}, 'blue': {'glass': 'light_blue_stained_glass'},
                  'smoke': {'glass': 'light_gray_stained_glass'}, 'cyan': {'glass': 'cyan_stained_glass'}},
        'cladding': {'cream': {}, 'sandstone': {'white_terracotta': 'smooth_sandstone'},
                     'brick': {'white_terracotta': 'bricks', 'bricks': 'stone_bricks'},
                     'grey': {'white_terracotta': 'light_gray_concrete'},
                     'white': {'white_terracotta': 'white_concrete'},
                     'quartz': {'white_terracotta': 'smooth_quartz'}},
        'accent': {'orange': {}, 'red': {'orange_terracotta': 'red_terracotta'},
                   'brown': {'orange_terracotta': 'brown_terracotta'},
                   'cyan': {'orange_terracotta': 'cyan_terracotta'},
                   'green': {'orange_terracotta': 'green_terracotta'},
                   'blue': {'orange_terracotta': 'blue_terracotta'},
                   'terracotta': {'orange_terracotta': 'terracotta'},
                   'grey': {'orange_terracotta': 'gray_terracotta'},
                   'stone': {'orange_terracotta': 'polished_andesite'}},
    },
    'dept': {
        'glass': {'clear': {}, 'blue': {'glass': 'light_blue_stained_glass'},
                  'smoke': {'glass': 'light_gray_stained_glass'}},
        'cladding': {'prismarine': {}, 'deepslate': {'dark_prismarine': 'polished_deepslate',
                                                     'dark_prismarine_stairs': 'polished_deepslate_stairs'},
                     'green': {'dark_prismarine': 'green_terracotta'},
                     'navy': {'dark_prismarine': 'blue_terracotta'},
                     'quartz': {'dark_prismarine': 'quartz_block', 'black_concrete': 'gray_concrete',
                                'dark_prismarine_stairs': 'quartz_stairs'}},
        'accent': {'red': {},
                   'blue': {'red_concrete': 'blue_concrete', 'red_nether_bricks': 'deepslate_tiles',
                            'red_nether_brick_stairs': 'deepslate_tile_stairs',
                            'red_nether_brick_slab': 'deepslate_tile_slab', 'red_wall_banner': 'blue_wall_banner'},
                   'orange': {'red_concrete': 'orange_concrete', 'red_nether_bricks': 'bricks',
                              'red_nether_brick_stairs': 'brick_stairs', 'red_nether_brick_slab': 'brick_slab',
                              'red_wall_banner': 'orange_wall_banner'},
                   'teal': {'red_concrete': 'cyan_concrete', 'red_nether_bricks': 'prismarine_bricks',
                            'red_nether_brick_stairs': 'prismarine_brick_stairs',
                            'red_nether_brick_slab': 'prismarine_brick_slab', 'red_wall_banner': 'cyan_wall_banner'}},
    },
}

# Muted colour schemes.  Sampling only ever draws from these lists, so no seed
# can produce a bright full-facade building: bright colours survive only in
# small accents (sign bands, trims, awnings, the Galactic gold, spire tips).
SCHEMES = {
    'cool': {   # downtown: grey / white / quartz with blue-grey glass
        'office': {'glass': ['blue', 'smoke', 'clear'], 'cladding': ['grey', 'white', 'quartz'],
                   'accent': ['cyan', 'grey', 'blue']},
        'galactic': {'glass': ['blue', 'smoke'], 'cladding': ['grey', 'white', 'navy'], 'accent': ['yellow']},
        'broadcast': {'glass': ['blue', 'smoke'], 'cladding': ['grey', 'light', 'white'], 'accent': ['red', 'white', 'grey']},
        'apartments': {'glass': ['clear', 'blue', 'smoke'], 'cladding': ['white', 'grey', 'quartz'],
                       'accent': ['grey', 'stone', 'terracotta']},
        'dept': {'glass': ['clear', 'blue', 'smoke'], 'cladding': ['prismarine', 'deepslate', 'quartz'],
                 'accent': ['red', 'blue']},
    },
    'warm': {   # older quarters: sandstone / cream / muted brick
        'office': {'glass': ['smoke', 'clear', 'blue'], 'cladding': ['sandstone', 'brick', 'quartz'],
                   'accent': ['brown', 'terracotta', 'grey']},
        'galactic': {'glass': ['smoke', 'clear'], 'cladding': ['white', 'sand', 'grey'], 'accent': ['yellow']},
        'broadcast': {'glass': ['smoke'], 'cladding': ['light', 'white'], 'accent': ['red', 'white']},
        'apartments': {'glass': ['clear', 'smoke'], 'cladding': ['cream', 'sandstone', 'brick'],
                       'accent': ['brown', 'terracotta', 'red']},
        'dept': {'glass': ['clear', 'smoke'], 'cladding': ['prismarine', 'green', 'navy'],
                 'accent': ['red', 'orange']},
    },
}
SCHEMES['neutral'] = {base: {ax: sorted(set(SCHEMES['cool'][base][ax]) | set(SCHEMES['warm'][base][ax]))
                             for ax in ('glass', 'cladding', 'accent')} for base in SCHEMES['cool']}

NAMES = {'office': 'castelia_glass_office', 'galactic': 'galactic_stepped_hq',
         'broadcast': 'goldenrod_broadcast_tower', 'apartments': 'saffron_apartments',
         'dept': 'celadon_department_store'}


class Variant:
    """All knobs of one building variant. Defaults reproduce the base design."""
    def __init__(self, base, seed=None, dw=0, dd=0, floors=None, roof='default',
                 glass=None, cladding=None, accent=None, mirror=False, scheme=None, palette=None):
        pal = PALETTES[base]
        self.base, self.seed = base, seed
        self.dw, self.dd = dw, dd
        self.floors = floors if floors is not None else FLOORS[base][0]
        self.roof = roof
        self.glass = glass or next(iter(pal['glass']))
        self.cladding = cladding or next(iter(pal['cladding']))
        self.accent = accent or next(iter(pal['accent']))
        self.mirror = mirror
        self.scheme = scheme
        self.palette = palette          # None, or 'city:<name>' to use a city layout's style palette
        self.palette_choice = None

    def swaps(self):
        if self.palette and self.palette.startswith('city:'):
            sw, self.palette_choice = city_swaps(self.base, self.palette[5:], self.rng('palette'))
            return sw
        pal = PALETTES[self.base]
        s = {}
        for axis, key in (('cladding', self.cladding), ('accent', self.accent), ('glass', self.glass)):
            for a, b in pal[axis][key].items():
                s.setdefault(M + a, M + b)
        return s

    def rng(self, tag=''):
        return random.Random('%s/%s/%s' % (self.base, self.seed, tag))

    def as_dict(self):
        d = {k: getattr(self, k) for k in ('base', 'seed', 'scheme', 'palette', 'dw', 'dd', 'floors', 'roof',
                                           'glass', 'cladding', 'accent', 'mirror')}
        if self.palette_choice:
            d['palette_blocks'] = self.palette_choice
        return d


def sample_variant(base, seed, max_w=None, max_d=None, floors=None, scheme='neutral', palette=None):
    """Reproducible variant from (base, seed, scheme); optional plot-size and floor limits."""
    rng = random.Random('%s/%s' % (base, seed))
    bw, bd = BASE_PLOT[base]
    hi_w = 4 if max_w is None else max(-4, min(4, max_w - bw))
    hi_d = 4 if max_d is None else max(-4, min(4, max_d - bd))
    lo, hi = (FLOORS[base][1], FLOORS[base][2]) if floors is None else floors
    lo, hi = max(lo, FLOORS[base][1]), min(hi, FLOORS[base][2])
    sc = SCHEMES[scheme][base]
    return Variant(base, seed,
                   dw=rng.randint(-4, hi_w), dd=rng.randint(-4, hi_d),
                   floors=rng.randint(lo, max(lo, hi)),
                   roof=rng.choice(ROOFS[base]),
                   glass=rng.choice(sc['glass']),
                   cladding=rng.choice(sc['cladding']),
                   accent=rng.choice(sc['accent']),
                   mirror=rng.random() < 0.5, scheme=scheme, palette=palette)


# --------------------------------------------------------------- transforms
CW = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
FLIP_X = {'east': 'west', 'west': 'east'}
LR = {'left': 'right', 'right': 'left', 'inner_left': 'inner_right', 'inner_right': 'inner_left',
      'outer_left': 'outer_right', 'outer_right': 'outer_left',
      'outer_corner_left': 'outer_corner_right', 'outer_corner_right': 'outer_corner_left'}


def _tprops(p, rot, mirror):
    p = dict(p)
    for key in ('facing', 'orientation'):
        if key in p:
            parts = p[key].split('_')
            d = parts[0]
            if d in CW:
                if mirror:
                    d = FLIP_X.get(d, d)
                for _ in range(rot):
                    d = CW[d]
                parts[0] = d
                p[key] = '_'.join(parts)
    if 'rotation' in p and p['rotation'].isdigit():           # standing signs / banners
        r = int(p['rotation'])
        if mirror:
            r = (16 - r) % 16
        p['rotation'] = str((r + 4 * rot) % 16)
    if mirror:
        for k in ('hinge', 'type', 'shape', 'horizontal_connection', 'horizontal_part'):
            if k in p and p[k] in LR:
                p[k] = LR[p[k]]
        if 'connected_left' in p and 'connected_right' in p:
            p['connected_left'], p['connected_right'] = p['connected_right'], p['connected_left']
    if rot % 2 and p.get('axis') in ('x', 'z'):
        p['axis'] = 'z' if p['axis'] == 'x' else 'x'
    for k in ('north', 'south', 'east', 'west'):   # pane / table links: recomputed or default
        if p.get(k) in ('true', 'false'):
            p.pop(k, None)
    return p


def transformed(b, rot=0, mirror=False):
    """Yield ((x,y,z), name, props, nbt) after mirroring in x, then rot x 90deg clockwise."""
    W, H, D_ = b.size
    for (x, y, z), (n, p, nbt) in b.b.items():
        if mirror:
            x = W - 1 - x
        w, d = W, D_
        for _ in range(rot):
            x, z = d - 1 - z, x
            w, d = d, w
        yield (x, y, z), n, _tprops(p, rot, mirror), nbt


def transformed_entities(b, rot=0, mirror=False):
    """Entities after the same mirror + rotation as transformed(); yaw adjusted."""
    W, H, D_ = b.size
    for (x, y, z), nbt in b.entities:
        nbt = dict(nbt)
        rotn = list(nbt.get('Rotation', [Float(0.0), Float(0.0)]))
        yaw = float(rotn[0]) if rotn else 0.0
        if mirror:
            x = W - x
            yaw = -yaw
        w, d = W, D_
        for _ in range(rot):
            x, z = d - z, x
            w, d = d, w
            yaw += 90.0
        yaw = (yaw + 180.0) % 360.0 - 180.0
        nbt['Rotation'] = List(5, [Float(yaw), Float(float(rotn[1]) if len(rotn) > 1 else 0.0)])
        yield (x, y, z), nbt


def rotated_size(b, rot):
    W, H, D_ = b.size
    return (D_, H, W) if rot % 2 else (W, H, D_)


# --------------------------------------------------------------- roof features
def _roof_free(b, meta, x, z):
    x0, z0, w, d = meta['rect']
    kx0, kz0, kx1, kz1 = meta['keep']
    if not (x0 + 1 <= x <= x0 + w - 2 and z0 + 1 <= z <= z0 + d - 2):
        return False
    if kx0 - 1 <= x <= kx1 + 1 and kz0 - 1 <= z <= kz1 + 1:
        return False
    if (x, z) in meta['reserved']:
        return False
    return b.get(x, meta['yr'] + 1, z) is None


def _corner_spot(b, meta, size):
    """Free size x size square in the roof corner farthest from the access housing."""
    x0, z0, w, d = meta['rect']
    kx = (meta['keep'][0] + meta['keep'][2]) / 2
    kz = (meta['keep'][1] + meta['keep'][3]) / 2
    cands = []
    for cx in (x0 + 2, x0 + w - 2 - size):
        for cz in (z0 + 2, z0 + d - 2 - size):
            if all(_roof_free(b, meta, cx + i, cz + j) for i in range(size) for j in range(size)):
                cands.append((-(abs(cx - kx) + abs(cz - kz)), cx, cz))
    return min(cands)[1:] if cands else None


def roof_feature(b, meta, kind, rng):
    yr = meta['yr']
    x0, z0, w, d = meta['rect']
    if kind == 'mast':
        s = _corner_spot(b, meta, 3)
        if not s:
            return
        mx, mz = s[0] + 1, s[1] + 1
        top = min(MAX_Y, yr + 16)
        b.fill(mx - 1, yr + 1, mz - 1, mx + 1, yr + 2, mz + 1, 'light_gray_concrete')
        for y in range(yr + 3, top - 1):
            b.set(mx, y, mz, 'iron_bars')
        b.set(mx, top - 1, mz, 'redstone_lamp')
        b.set(mx, top, mz, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        meta['reserved'] |= {(mx + i, mz + j) for i in (-1, 0, 1) for j in (-1, 0, 1)}
    elif kind == 'helipad':
        cells = D.helipad(b, meta['rect'], yr, meta['keep'])
        if cells is None:
            return roof_feature(b, meta, 'antenna_cluster', rng)
        meta['reserved'] |= cells
    elif kind == 'water_tank':
        if yr + 9 > MAX_Y:
            return
        s = _corner_spot(b, meta, 5)
        if not s:
            return
        water_tank(b, s[0], s[1], yr)
        meta['reserved'] |= {(s[0] + i, s[1] + j) for i in range(5) for j in range(5)}
    elif kind == 'roof_garden':
        leaf = D.LEAF
        for x in range(x0 + 1, x0 + w - 1):
            for z in range(z0 + 1, z0 + d - 1):
                edge = x in (x0 + 1, x0 + w - 2) or z in (z0 + 1, z0 + d - 2)
                if edge and _roof_free(b, meta, x, z):
                    b.set(x, yr + 1, z, 'moss_block')
                    b.set(x, yr + 2, z, 'azalea_leaves', leaf)
                    meta['reserved'].add((x, z))
        for _ in range(4):
            tx = rng.randint(x0 + 4, x0 + w - 5); tz = rng.randint(z0 + 4, z0 + d - 5)
            if all(_roof_free(b, meta, tx + i, tz + j) for i in (-1, 0, 1) for j in (-1, 0, 1)) and yr + 5 <= MAX_Y:
                b.set(tx, yr + 1, tz, 'moss_block')
                for y in (yr + 2, yr + 3):
                    b.set(tx, y, tz, 'oak_log', {'axis': 'y'})
                for i in (-1, 0, 1):
                    for j in (-1, 0, 1):
                        if (i, j) != (0, 0):
                            b.set(tx + i, yr + 3, tz + j, 'oak_leaves', leaf)
                        b.set(tx + i, yr + 4, tz + j, 'oak_leaves', leaf)
                b.set(tx, yr + 5, tz, 'oak_leaves', leaf)
                meta['reserved'] |= {(tx + i, tz + j) for i in (-1, 0, 1) for j in (-1, 0, 1)}
                for k in (-2, 2):                                   # benches by the trees
                    if _roof_free(b, meta, tx + k, tz):
                        D.bench(b, tx + k, yr + 1, tz, 'east' if k < 0 else 'west', 1)
    elif kind == 'antenna_cluster':
        placed, want = 0, rng.randint(3, 5)
        for _ in range(40):
            if placed >= want:
                break
            ax = rng.randint(x0 + 2, x0 + w - 3); az = rng.randint(z0 + 2, z0 + d - 3)
            if not all(_roof_free(b, meta, ax + i, az + j) for i in (-1, 0, 1) for j in (-1, 0, 1)):
                continue
            top = min(MAX_Y, yr + rng.randint(4, 10))
            b.set(ax, yr + 1, az, 'polished_andesite')
            for y in range(yr + 2, top):
                b.set(ax, y, az, 'iron_bars')
            b.set(ax, top, az, 'end_rod', {'facing': 'up'})
            meta['reserved'].add((ax, az))
            placed += 1


def water_tank(b, tx, tz, yr):
    for dx in (0, 4):
        for dz in (0, 4):
            b.fill(tx + dx, yr + 1, tz + dz, tx + dx, yr + 3, tz + dz, 'spruce_fence')
    b.fill(tx, yr + 4, tz, tx + 4, yr + 4, tz + 4, 'spruce_planks')
    for y in range(yr + 5, yr + 9):
        for dx in range(5):
            for dz in range(5):
                if (dx in (0, 4) or dz in (0, 4)) and not (dx in (0, 4) and dz in (0, 4)):
                    b.set(tx + dx, y, tz + dz, 'stripped_spruce_wood' if y % 2 else 'spruce_planks')
    b.fill(tx + 1, yr + 9, tz + 1, tx + 3, yr + 9, tz + 3, 'spruce_slab', slab())


def top_access(b, meta, wall, y_floor):
    """Stair / elevator housing at the NW corner of the top roof."""
    x0, z0, w, d = meta['rect']
    meta['keep'] = D.roof_access(b, x0, z0, y_floor, meta['yr'], wall)


def finish(b, v, name, meta, clutter=1.0, solar=True, skylights=False):
    """Shared tail: generic roof feature, rooftop clutter, palette swap, mirroring."""
    if v.base in IN_LOBBY:
        life = v.rng('lobby')
        x0, z0, w, d = b.floors[0][:4]
        IN.lobby(b, x0 + 1, z0 + 1, x0 + w - 2, z0 + d - 2, 1, life)
    if v.base in IN_ALL:
        life = v.rng('walls')
        for (x0, z0, w, d, f, h) in b.floors:
            if f > 0:
                IN.office(b, x0 + 1, z0 + 1, x0 + w - 2, z0 + d - 2, f * h + 1, life)
    VW.clear_ways(b, meta['yr'])
    rng = v.rng('roof')
    if v.roof != 'default':
        roof_feature(b, meta, v.roof, rng)
    D.roof_clutter(b, meta['rect'], meta['yr'], meta['keep'], rng, meta['reserved'],
                   level=clutter, solar=solar, skylights=skylights, roof_blk=meta.get('roof_blk'))
    sw = v.swaps()
    if sw:
        for pos, (n, p, nbt) in list(b.b.items()):
            if n in sw:
                b.b[pos] = (sw[n], p, nbt)
    if v.mirror:
        nb = Build(*b.size)
        for pos, n, p, nbt in transformed(b, 0, True):
            nb.b[pos] = (n, p, nbt)
        nb.entities = list(transformed_entities(b, 0, True))
        b = nb
    b.meta = meta
    b.variant = v
    return b, name


def floor_rects(sections):
    """(x0, z0, w, d, f) interior rect for every floor of a list of sections."""
    out = []
    for (x0, z0, w, d, f0, f1) in sections:
        for f in range(f0, f1):
            out.append((x0 + 1, z0 + 1, w - 2, d - 2, f))
    return out


# =================================================================== base designs
def office_tower(v=None):
    """A. Castelia-style glass office tower, 3 setbacks, helipad + mast."""
    v = v or Variant('office')
    rng = v.rng('office')
    h = 5
    Sx, Sz, F = 27 + v.dw, 27 + v.dd, v.floors
    W, D_ = Sx + 2, Sz + 4
    b = Build(W, 114, D_)
    sidewalk(b, W)
    bx0, bz0 = 1, 3

    def fac(side, u, L, k, f, corner, accent='cyan_terracotta'):
        if corner or u in (1, L - 2):
            return 'light_gray_concrete'
        if k == 0:
            return accent if f % 4 == 3 else 'smooth_quartz'
        if f == 0:                        # lobby: tall glass between quartz piers
            return 'quartz_pillar' if u % 4 == 1 else 'light_blue_stained_glass'
        if u % 3 == 1:
            return 'light_gray_concrete'  # mullion
        return 'light_blue_stained_glass'

    def crown(side, u, L, k, f, corner):
        if corner:
            return 'light_gray_concrete'
        if k == 0:
            return 'sea_lantern' if u % 2 == 0 else 'smooth_quartz'
        return 'light_blue_stained_glass' if k < 4 else 'cyan_terracotta'

    floor = lambda x, z, f: 'polished_andesite' if f else ('smooth_quartz' if (x + z) % 2 else 'polished_diorite')
    par = lambda side, u, L, c: 'light_gray_concrete' if c else 'smooth_quartz_slab'
    i2 = min(6, (min(Sx, Sz) - 15) // 2)
    i1 = i2 // 2
    n1, n2 = (F - 5, F - 2) if F >= 10 else (F - 2, F - 1)   # low offices: one setback floor + crown
    cw, cd = Sx - 2 * i2, Sz - 2 * i2
    secs = [(bx0, bz0, Sx, Sz, 0, n1), (bx0 + i1, bz0 + i1, Sx - 2 * i1, Sz - 2 * i1, n1, n2),
            (bx0 + i2, bz0 + i2, cw, cd, n2, F)]
    section(b, *secs[0][:4], 0, n1, h, fac, floor, roof_blk='smooth_stone', parapet=par)
    section(b, *secs[1][:4], n1, n2, h, fac, floor, roof_blk='smooth_stone', parapet=par, terrace_door=True)
    section(b, *secs[2][:4], n2, F, h, crown, floor, roof_blk='light_gray_concrete',
            parapet='light_blue_stained_glass', terrace_door=True)
    cx0, cz0 = bx0 + Sx // 2 - 3, bz0 + Sz // 2
    core(b, cx0, cz0, h, F, 'light_gray_concrete', ladder_x=cx0 + 2)
    yr = F * h
    cx = bx0 + Sx // 2
    # ---- interiors
    entrance(b, cx, bz0, 6, 'quartz_pillar', 'birch_door', canopy='smooth_quartz_slab', canopy_depth=2)
    lobby_runner(b, cx, bz0 + 1, cz0 - 4)
    dz_ = min(bz0 + 7, cz0 - 6)                                      # keep the desk clear of the core
    b.fill(cx - 4, 1, dz_, cx + 4, 1, dz_, 'smooth_quartz_slab', slab('top'))   # reception desk
    b.set(cx, 1, dz_, 'air')
    D.monitor(b, cx - 2, 2, dz_, 'south'); D.monitor(b, cx + 2, 2, dz_, 'south')   # face the receptionists
    D.chair(b, cx - 2, 1, dz_ + 1, 'north', 'black'); D.chair(b, cx + 2, 1, dz_ + 1, 'north', 'black')
    for x in (bx0 + 2, bx0 + Sx - 3):
        for z in (bz0 + 2, bz0 + Sz - 3):
            D.plant(b, x, 1, z, 'topiary')
    D.sofa(b, bx0 + 4, 1, bz0 + 3, 'east', 'white', 3)          # waiting area, west side
    D.table(b, bx0 + 5, 1, bz0 + 3); D.table(b, bx0 + 5, 1, bz0 + 4)
    D.sofa(b, bx0 + 6, 1, bz0 + 5, 'west', 'white', 3)
    D.floor_lamp(b, bx0 + 4, 1, bz0 + 6)
    D.pc(b, bx0 + Sx - 3, 1, bz0 + 5, 'west')
    for (x0, z0, w, d, f) in floor_rects(secs):
        if f > 0:
            D.office_floor(b, x0, z0, w, d, f * h + 1, rng, rich=(f % 3 == 1))
    # ---- exterior trim
    for (x0, z0, w, d, f0, f1) in secs[:2]:
        D.pilasters(b, x0, z0, w, d, f0 * h + 1, f1 * h, 'light_gray_concrete', 6)
        D.ledges(b, x0, z0, w, d, [f * h for f in range(max(1, f0), f1)], 'smooth_quartz_slab', slab('top'))
        D.cornice(b, x0, z0, w, d, f1 * h, 'smooth_quartz_stairs')
    D.vestibule(b, cx, bz0, glass='glass', roof='smooth_quartz_slab')
    D.wall_banner(b, cx - 4, 3, bz0 - 1, 'north', 'light_gray')
    D.wall_banner(b, cx + 3, 3, bz0 - 1, 'north', 'light_gray')
    D.frontage(b, W, bz0, cx, rng)
    for (a, bb) in ((secs[0], secs[1]), (secs[1], secs[2])):
        D.terrace_planters(b, a[0], a[1], a[2], a[3], a[5] * h, bb[:4], rng)
    # ---- roof
    meta = {'rect': secs[2][:4], 'yr': yr, 'reserved': set(), 'roof_blk': M + 'light_gray_concrete'}
    top_access(b, meta, 'light_gray_concrete', (F - 1) * h)
    if v.roof == 'default':
        meta['reserved'] |= D.helipad(b, meta['rect'], yr, meta['keep']) or set()
        x0, z0, w, d = meta['rect']
        mx, mz = x0 + w - 3, z0 + 2
        b.fill(mx - 1, yr + 1, mz - 1, mx + 1, yr + 2, mz + 1, 'light_gray_concrete')
        for y in range(yr + 3, yr + 8):
            b.set(mx, y, mz, 'iron_bars')
        b.set(mx, yr + 8, mz, 'end_rod', {'facing': 'up'})
        b.set(mx, yr + 5, mz, 'redstone_lamp'); b.set(mx, yr + 9, mz, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        meta['reserved'] |= {(mx + i, mz + j) for i in (-1, 0, 1) for j in (-1, 0, 1)}
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, 'castelia_glass_office', meta, clutter=0.5, solar=False)


def galactic_hq(v=None):
    """B. Galactic-style stepped HQ tower (ziggurat), yellow spire."""
    v = v or Variant('galactic')
    rng = v.rng('galactic')
    h = 6
    Sx, Sz, F = 33 + v.dw, 33 + v.dd, v.floors
    W, D_ = Sx + 2, Sz + 4
    b = Build(W, 92, D_)
    sidewalk(b, W, main='smooth_stone')
    bx0, bz0 = 1, 3

    def fac(side, u, L, k, f, corner):
        if corner:
            return 'smooth_quartz'
        if k == 0:
            return 'smooth_quartz'
        if k == 5:
            return 'blue_concrete'
        if f == 0:
            if u % 6 == 0:
                return 'quartz_pillar'
            return 'cyan_terracotta' if k == 1 else 'light_blue_stained_glass'
        if u % 4 == 0:
            return 'blue_concrete'
        if k in (1, 2, 3):
            return 'light_blue_stained_glass'
        return 'blue_stained_glass'

    par = lambda side, u, L, c: 'yellow_concrete'
    floor = lambda x, z, f: ('smooth_stone' if (x // 3 + z // 3) % 2 else 'light_gray_concrete') if f else CF + 'lab_floor'
    st = min(3, (min(Sx, Sz) - 15) // 6)
    f = 0
    secs = []
    k = min(4, max(2, F // 2))
    tiers = [F // k] * k
    tiers[0] += F - sum(tiers)                        # default 9 floors -> 3 + 2 + 2 + 2
    for i, n in enumerate(tiers):
        ins = i * st
        secs.append((bx0 + ins, bz0 + ins, Sx - 2 * ins, Sz - 2 * ins, f, f + n))
        section(b, *secs[-1][:4], f, f + n, h, fac, floor, roof_blk='smooth_quartz', parapet=par, terrace_door=True)
        f += n
    c = (bx0 + Sx // 2, bz0 + Sz // 2)
    cx0, cz0 = c[0] - 4, c[1] - 3
    core(b, cx0, cz0, h, F, 'smooth_quartz', ladder_x=cx0)
    yr = F * h
    cx = c[0]
    # ---- interiors
    entrance(b, cx, bz0, 6, 'quartz_pillar', 'birch_door', canopy='smooth_quartz_slab', canopy_depth=2)
    lobby_runner(b, cx, bz0 + 1, cz0 - 4, carpet=CF + 'blue_poke_wool_carpet')
    gz_ = min(bz0 + 9, cz0 - 6)                                      # security counter clear of the core
    b.fill(cx - 5, 1, gz_, cx + 5, 1, gz_, 'yellow_concrete')
    b.set(cx, 1, gz_, 'air'); b.set(cx - 1, 1, gz_, 'air'); b.set(cx + 1, 1, gz_, 'air')
    for x in (cx - 4, cx - 2, cx + 2, cx + 4):
        D.monitor(b, x, 2, gz_, 'south')
    for x in (bx0 + 3, bx0 + Sx - 4):
        D.plant(b, x, 1, bz0 + 3, 'bonsai')
    for z in range(bz0 + 5, bz0 + 10, 2):
        b.set(bx0 + 1, 1, z, D.CM + 'disc_shelf', {'facing': 'east'})
    D.sofa(b, bx0 + Sx - 3, 1, bz0 + 12, 'west', 'blue', 3)
    D.pc(b, bx0 + 2, 1, bz0 + 12, 'east')
    for (x0, z0, w, d, f) in floor_rects(secs):
        if f > 0:
            D.office_floor(b, x0, z0, w, d, f * h + 1, rng, rich=(f % 2 == 1))
    # ---- exterior trim
    for (x0, z0, w, d, f0, f1) in secs:
        D.cornice(b, x0, z0, w, d, f1 * h, 'smooth_quartz_stairs')
    D.vestibule(b, cx, bz0, glass='light_blue_stained_glass', roof='smooth_quartz_slab')
    for x in (cx - 5, cx + 4):
        D.wall_banner(b, x, 4, bz0 - 1, 'north', 'blue')
    D.frontage(b, W, bz0, cx, rng, keep=5)
    for i in range(len(secs) - 1):
        a, bb = secs[i], secs[i + 1]
        D.terrace_planters(b, a[0], a[1], a[2], a[3], a[5] * h, bb[:4], rng)
    # ---- roof
    meta = {'rect': secs[-1][:4], 'yr': yr, 'reserved': set(), 'roof_blk': M + 'smooth_quartz'}
    top_access(b, meta, 'blue_concrete', (F - 1) * h)
    if v.roof == 'default':
        for step, r in enumerate((3, 2, 1)):
            for y in range(yr + 1 + step * 4, yr + 5 + step * 4):
                for x in range(c[0] - r, c[0] + r + 1):
                    for z in range(c[1] - r, c[1] + r + 1):
                        if abs(x - c[0]) == r or abs(z - c[1]) == r:
                            b.set(x, y, z, 'yellow_concrete' if step % 2 == 0 else 'blue_concrete')
        for y in range(yr + 13, yr + 22):
            b.set(c[0], y, c[1], 'yellow_concrete' if y < yr + 20 else 'sea_lantern')
        b.set(c[0], yr + 22, c[1], 'end_rod', {'facing': 'up'})
        meta['reserved'] |= {(c[0] + i, c[1] + j) for i in range(-4, 5) for j in range(-4, 5)}
    jigsaw(b, cx, 0, 'minecraft:smooth_stone')
    return finish(b, v, 'galactic_stepped_hq', meta, clutter=0.4, solar=False)



def broadcast_tower(v=None):
    """C. Radio / TV tower: podium, slim shaft, glass observation deck, lattice mast."""
    v = v or Variant('broadcast')
    rng = v.rng('broadcast')
    h = 5
    Px, Pz, F = 27 + v.dw, 27 + v.dd, v.floors
    ns = F - 6                                  # shaft floors (default 5)
    W, D_ = Px + 2, Pz + 4
    b = Build(W, 118, D_)
    sidewalk(b, W)
    bx0, bz0 = 1, 3
    c = (bx0 + Px // 2, bz0 + Pz // 2)

    def podium(side, u, L, k, f, corner):
        if corner or u % 6 == 0:
            return 'polished_tuff'
        if k == 0:
            return 'yellow_concrete' if f == 2 else 'gray_concrete'
        if f == 0:
            return 'cyan_terracotta' if k == 4 else 'light_blue_stained_glass'
        return 'light_blue_stained_glass' if k in (1, 2, 3) else 'cyan_terracotta'

    def shaft(side, u, L, k, f, corner):
        if corner:
            return 'gray_concrete'
        if k == 0:
            return 'yellow_concrete' if f % 3 == 0 else 'orange_terracotta'
        if u in (L // 2 - 1, L // 2, L // 2 + 1) and k in (1, 2, 3):
            return 'light_blue_stained_glass'
        return 'orange_terracotta' if u in (1, L - 2) else 'gray_concrete'

    def deck(side, u, L, k, f, corner):
        if corner:
            return 'gray_concrete'
        if k == 0:
            return 'obsidian' if f == 3 + ns else 'gray_concrete'
        return 'light_blue_stained_glass'

    def cap(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'gray_concrete'
        return 'cyan_terracotta' if k != 2 else ('sea_lantern' if u % 2 else 'cyan_terracotta')

    floor = 'polished_andesite'
    secs = [(bx0, bz0, Px, Pz, 0, 3), (c[0] - 6, c[1] - 6, 13, 13, 3, 3 + ns),
            (c[0] - 9, c[1] - 9, 19, 19, 3 + ns, 5 + ns), (c[0] - 6, c[1] - 6, 13, 13, 5 + ns, 6 + ns)]
    section(b, *secs[0][:4], 0, 3, h, podium, floor, roof_blk='gray_concrete',
            parapet=lambda s, u, L, cc: 'yellow_concrete' if cc else 'polished_tuff')
    section(b, *secs[1][:4], 3, 3 + ns, h, shaft, floor, roof_blk=None, terrace_door=True)
    section(b, *secs[2][:4], 3 + ns, 5 + ns, h, deck, 'smooth_quartz', roof_blk='gray_concrete',
            parapet='yellow_concrete', terrace_door=True)
    section(b, *secs[3][:4], 5 + ns, 6 + ns, h, cap, floor, roof_blk='gray_concrete', parapet='polished_tuff')
    y_deck = (3 + ns) * h
    for x, z, s, u, L, cc in perimeter(c[0] - 10, c[1] - 10, 21, 21):
        b.set(x, y_deck, z, 'smooth_stone_slab', slab('top'))
    cx0, cz0 = c[0] - 4, c[1] + 1
    core(b, cx0, cz0, h, F, 'gray_concrete', ladder_x=cx0 + 3)
    yr = F * h
    cx = c[0]
    # ---- interiors: studio lobby, studio floors, observation cafe
    entrance(b, cx, bz0, 6, 'polished_tuff', 'acacia_door', canopy='yellow_concrete', canopy_depth=2)
    lobby_runner(b, cx, bz0 + 1, cz0 - 4)
    for x in range(bx0 + 2, bx0 + 8):
        b.set(x, 1, bz0 + 8, 'bookshelf')
    b.fill(bx0 + Px - 9, 1, bz0 + 6, bx0 + Px - 3, 1, bz0 + 6, 'cyan_terracotta')    # studio desk
    for x in range(bx0 + Px - 8, bx0 + Px - 3, 2):
        D.monitor(b, x, 2, bz0 + 6, 'south')
    for x in range(bx0 + 3, bx0 + 7):
        D.tv(b, x, 2, bz0 + Pz - 2, 'north')
    D.sofa(b, bx0 + 3, 1, bz0 + Pz - 5, 'south', 'gray', 3)
    for (x0, z0, w, d, f) in floor_rects(secs):
        if 0 < f < 3:
            D.office_floor(b, x0, z0, w, d, f * h + 1, rng, rich=True)
        elif f >= 3 + ns and f < 5 + ns:                # observation deck cafe
            y = f * h + 1
            for k, (tx, tz) in enumerate([(x0 + 2, z0 + 2), (x0 + w - 3, z0 + 2), (x0 + 2, z0 + d - 3), (x0 + w - 3, z0 + d - 3)]):
                if D.free(b, tx, y, tz) and D.free(b, tx + (1 if k % 2 == 0 else -1), y, tz):
                    D.table(b, tx, y, tz, 'white_dark')
                    D.chair(b, tx + (1 if k % 2 == 0 else -1), y, tz, 'west' if k % 2 == 0 else 'east', 'white')
        elif f > 0:
            x0_, z0_ = x0 + 1, z0 + 1
            if D.free(b, x0_, f * h + 1, z0_, 2):
                D.plant(b, x0_, f * h + 1, z0_, 'pothos')
    # ---- exterior trim
    D.cornice(b, bx0, bz0, Px, Pz, 3 * h, 'polished_tuff_stairs')
    D.frontage(b, W, bz0, cx, rng)
    for x in (cx - 4, cx + 3):
        D.wall_banner(b, x, 3, bz0 - 1, 'north', 'gray')
    # dishes + AC on the podium roof terrace
    pr = 3 * h
    for (dx, dz) in ((bx0 + 3, bz0 + Pz - 4), (bx0 + Px - 4, bz0 + Pz - 4), (bx0 + Px - 4, bz0 + 3)):
        if b.get(dx, pr + 1, dz) is None:
            b.set(dx, pr + 1, dz, 'iron_bars')
            for i in (-1, 0, 1):
                for j in (-1, 0, 1):
                    if (i, j) != (0, 0) and b.get(dx + i, pr + 2, dz + j) is None:
                        b.set(dx + i, pr + 2, dz + j, 'smooth_quartz_slab', slab('top' if abs(i) + abs(j) == 2 else 'bottom'))
            b.set(dx, pr + 2, dz, 'white_concrete'); b.set(dx, pr + 3, dz, 'end_rod', {'facing': 'up'})
    # ---- roof
    meta = {'rect': secs[3][:4], 'yr': yr, 'reserved': set(), 'roof_blk': M + 'gray_concrete'}
    top_access(b, meta, 'gray_concrete', (F - 1) * h)
    m = (c[0], c[1] + 3)
    if v.roof == 'default':
        y = yr + 5
        for seg, (r, n) in enumerate(((2, 7), (1, 6), (0, 5))):
            for i in range(n):
                for dx in range(-r, r + 1):
                    for dz in range(-r, r + 1):
                        if r and abs(dx) != r and abs(dz) != r:
                            continue
                        blk = 'orange_terracotta' if i == n - 1 and r else 'iron_bars'
                        if r == 0:
                            blk = 'iron_bars'
                        b.set(m[0] + dx, y, m[1] + dz, blk)
                y += 1
        b.set(m[0], y, m[1], 'redstone_lamp'); b.set(m[0], y + 1, m[1], 'lightning_rod',
                                                     {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if abs(dx) == 2 or abs(dz) == 2:
                    for yy in range(yr + 1, yr + 5):
                        b.set(m[0] + dx, yy, m[1] + dz, 'iron_bars')
        meta['reserved'] |= {(m[0] + i, m[1] + j) for i in range(-3, 4) for j in range(-3, 4)}
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, 'goldenrod_broadcast_tower', meta, clutter=0.3, solar=False)


def apartments(v=None):
    """D. Mid-rise apartment block: shops below, balconies, fire escape, water tank."""
    v = v or Variant('apartments')
    rng = v.rng('apartments')
    h = 4
    bx0, bz0, bw, bd = 1, 4, 25 + v.dw, 23 + v.dd
    F = v.floors
    W, D_ = bw + 4, bd + 6
    b = Build(W, 80, D_)
    sidewalk(b, W, depth=4)

    def fac(side, u, L, k, f, corner):
        if corner:
            return 'orange_terracotta'
        if k == 0:
            return 'orange_terracotta' if f % 2 == 0 else 'white_terracotta'
        if f == 0:
            if u % 4 == 0:
                return 'bricks'
            return 'glass' if k in (1, 2) else 'white_terracotta'
        bay = u % 6
        if bay in (1, 2, 3, 4) and k in (1, 2):
            return 'glass'
        return 'white_terracotta'

    floor = lambda x, z, f: 'spruce_planks' if f else 'polished_granite'
    section(b, bx0, bz0, bw, bd, 0, F, h, fac, floor, light_step=5, roof_blk='smooth_stone',
            parapet=lambda s, u, L, c: 'orange_terracotta')
    # balconies front + back, alternate bays, iron-bar railings
    for f in range(1, F):
        y = f * h
        for u in range(1, bw - 1):
            bay = u % 6
            if bay not in (1, 2, 3, 4) or (u // 6 + f) % 2:
                continue
            for zf, out in ((bz0, -1), (bz0 + bd - 1, 1)):
                b.set(bx0 + u, y, zf + out, 'smooth_quartz_slab', slab('top'))
                b.set(bx0 + u, y + 1, zf + out, 'iron_bars')
                if bay in (2, 3):
                    b.set(bx0 + u, y + 1, zf, 'air'); b.set(bx0 + u, y + 2, zf, 'air')
        # sills under the other windows, AC units on some
        for u in range(1, bw - 1):
            if u % 6 in (2, 3) and (u // 6 + f) % 2:
                for zf, out in ((bz0, -1), (bz0 + bd - 1, 1)):
                    if b.get(bx0 + u, y, zf + out) is None:
                        b.set(bx0 + u, y, zf + out, 'smooth_stone_slab', slab('top'))
                if u % 6 == 2 and rng.random() < 0.35 and b.get(bx0 + u - 1, y + 1, bz0 + bd) is None:
                    b.set(bx0 + u - 1, y + 1, bz0 + bd, 'blast_furnace', {'facing': 'south', 'lit': 'false'})
    # corridor walls + party walls, then furnish the flats
    zc = bz0 + bd // 2
    for f in range(1, F):
        y = f * h
        for x in range(bx0 + 1, bx0 + bw - 1):
            for k in (1, 2, 3):
                for z in (zc - 4, zc + 5):
                    b.set(x, y + k, z, 'air' if (x - bx0) % 6 in (3, 4) and k < 3 else 'white_concrete')
                    if k == 1 and (x - bx0) % 6 in (3, 4):
                        D.keep_clear(b, (x,), range(z - 2, z + 3), y + 1)
        for x in range(bx0 + 6, bx0 + bw - 4, 6):                  # (the last flat takes a strip too narrow for a door)
            for z in list(range(bz0 + 1, zc - 4)) + list(range(zc + 6, bz0 + bd - 1)):
                for k in (1, 2, 3):
                    b.set(x, y + k, z, 'white_concrete')
    cx0, cz0 = bx0 + bw // 2 - 3, zc
    core(b, cx0, cz0, h, F, 'white_concrete', ladder_x=lift_x(bx0, cx0))
    for f in range(1, F):
        y = f * h + 1
        for fx in range(bx0, bx0 + bw - 6, 6):
            fx1 = fx + 6 if fx + 6 < bx0 + bw - 4 else bx0 + bw - 1
            if zc - 4 - bz0 >= 6:
                D.flat(b, fx, fx1, bz0, zc - 4, y, 'north', rng)
            if bz0 + bd - 1 - (zc + 5) >= 6:
                D.flat(b, fx, fx1, bz0 + bd - 1, zc + 5, y, 'south', rng)
    yr = F * h
    cx = bx0 + bw // 2
    # ---- ground floor: lobby in the middle, shop units either side
    entrance(b, cx + 1, bz0, 4, 'bricks', 'oak_door', canopy='orange_terracotta', canopy_depth=2)
    lobby_runner(b, cx, bz0 + 1, cz0 - 4, carpet=CF + 'gray_poke_wool_carpet')
    for i in range(4):                                             # mailboxes
        b.set(cx - 2, 1, bz0 + 2 + i, 'chiseled_bookshelf', {'facing': 'east'})           # pigeonholes
    shops = [(bx0 + 1, cx - 4), (cx + 5, bx0 + bw - 2)]
    kinds = ['mart', 'cafe', 'florist', 'boutique']
    rng.shuffle(kinds)
    for (sx0, sx1), kind in zip(shops, kinds):
        if sx1 - sx0 < 4:
            continue
        band = {'mart': 'blue_terracotta', 'cafe': 'brown_terracotta', 'florist': 'green_terracotta',
                'boutique': 'gray_terracotta'}[kind]
        awn = {'mart': 'blue_wool', 'cafe': 'brown_wool', 'florist': 'green_wool', 'boutique': 'light_gray_wool'}[kind]
        # partition wall behind the shop
        for x in range(sx0, sx1 + 1):
            for k in (1, 2, 3):
                b.set(x, k, bz0 + 6, 'white_concrete')
        side = sx1 + 1 if sx1 < cx else sx0 - 1                      # wall towards the lobby
        for z in range(bz0 + 1, bz0 + 6):
            for k in (1, 2, 3):
                b.set(side, k, z, 'white_concrete')
        for x in range(sx0, sx1 + 1):
            b.set(x, 3, bz0, band)                                  # sign band
            b.set(x, 3, bz0 - 1, awn if (x - sx0) % 2 == 0 else 'white_wool')   # striped awning
            b.set(x, 1, bz0, 'glass'); b.set(x, 2, bz0, 'glass')    # display window
        dx = (sx0 + sx1) // 2
        D.doors(b, dx, 1, bz0, 'birch_door', 'north')
        D.keep_clear(b, (dx, dx + 1), range(bz0 + 1, bz0 + 5), 1)
        if kind == 'mart':
            D.plaque(b, dx, 4, bz0 - 1, 'north', 'blue')
            for x in range(sx0 + 1, sx1):
                if D.free(b, x, 1, bz0 + 4):
                    D.cabinetry(b, x, 1, bz0 + 4, 'north', 'blue'); D.display_case(b, x, 2, bz0 + 4, 'north')
        elif kind == 'cafe':
            for x in range(sx0 + 1, sx1, 2):
                if D.free(b, x, 1, bz0 + 2):
                    D.table(b, x, 1, bz0 + 2, 'oak'); D.chair(b, x, 1, bz0 + 3, 'north', 'oak')
            for x in range(sx0, sx1 + 1):
                if D.free(b, x, 1, bz0 + 5):
                    D.cabinetry(b, x, 1, bz0 + 5, 'north', 'brown')
        elif kind == 'florist':
            for x in range(sx0, sx1 + 1):
                if D.free(b, x, 1, bz0 + 5):
                    b.set(x, 1, bz0 + 5, rng.choice(['potted_azalea_bush', 'potted_red_tulip', 'potted_fern', 'potted_allium']))
                    D.plant(b, x, 1, bz0 + 3, 'pothos') if D.free(b, x, 1, bz0 + 3) and x % 2 else None
        else:
            for x in range(sx0 + 1, sx1):
                if D.free(b, x, 1, bz0 + 4, 2):
                    D.plant(b, x, 1, bz0 + 4, 'topiary') if x % 3 == 0 else D.cabinetry(b, x, 1, bz0 + 4, 'north', 'white')
    # ---- fire escape on the east wall: landings, railings, ladders
    ex = bx0 + bw
    ez0 = bz0 + 4
    for f in range(1, F):
        y = f * h
        for z in range(ez0, ez0 + 5):
            for xo in (0, 1):
                if not (xo == 0 and z == ez0 + (f % 2) * 4):          # ladder hole alternates
                    b.set(ex + xo, y, z, 'polished_blackstone_slab', slab('top'))
            b.set(ex + 1, y + 1, z, 'iron_bars')
        b.set(ex, y + 1, ez0 - 1, 'iron_bars'); b.set(ex + 1, y + 1, ez0 - 1, 'iron_bars')
        b.set(ex, y + 1, ez0 + 5, 'iron_bars'); b.set(ex + 1, y + 1, ez0 + 5, 'iron_bars')
        if f > 1:
            lz = ez0 + (f % 2) * 4                                  # through this landing's hole
            for k in range(1, h + 1):
                b.set(ex, y - h + k, lz, 'ladder', {'facing': 'east', 'waterlogged': 'false'})
    D.downpipe(b, bx0 - 1, bz0 + bd, 1, F * h)
    D.downpipe(b, bx0 + bw, bz0 + bd, 1, F * h)
    D.cornice(b, bx0, bz0, bw, bd, F * h, 'stone_brick_stairs')
    D.frontage(b, W, 4, cx, rng, keep=3)
    # ---- roof
    meta = {'rect': (bx0, bz0, bw, bd), 'yr': yr, 'reserved': set(), 'roof_blk': M + 'smooth_stone'}
    if v.roof == 'default':
        tx, tz = bx0 + bw - 7, bz0 + bd - 8
        water_tank(b, tx, tz, yr)
        meta['reserved'] |= {(tx + i, tz + j) for i in range(5) for j in range(5)}
    top_access(b, meta, 'orange_terracotta', (F - 1) * h)
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, 'saffron_apartments', meta, clutter=1.0, solar=True, skylights=False)


# the department-store merchants COBBLEVERSE spawns through bca:stores/store_workers, two per floor
MART_FLOORS = [('pokemart_shopkeeper', 'shopkeeper_potions'),
               ('shopkeeper_ds_special_balls', 'shopkeeper_ds_vitamins'),
               ('shopkeeper_ds_battle_items', 'shopkeeper_ds_held_items'),
               ('shopkeeper_ds_general', 'shopkeeper_ds_tech'),
               ('shopkeeper_ds_ev-stone', 'shopkeeper_ds_ev-stone_2')]
# Shop labels for the floor signs (our own wording; the merchants themselves are not copied).
MART_LABELS = {'pokemart_shopkeeper': 'Poke Mart', 'shopkeeper_potions': 'Potions',
               'shopkeeper_ds_special_balls': 'Special Balls', 'shopkeeper_ds_vitamins': 'Vitamins',
               'shopkeeper_ds_battle_items': 'Battle Items', 'shopkeeper_ds_held_items': 'Held Items',
               'shopkeeper_ds_general': 'General Goods', 'shopkeeper_ds_tech': 'TMs and Tech',
               'shopkeeper_ds_ev-stone': 'Evolution Stones', 'shopkeeper_ds_ev-stone_2': 'Evolution Items'}


def merchant(name):
    """A placeholder for the COBBLEVERSE merchant in bca:stores/store_workers/<name>.

    The COBBLEVERSE datapack is all rights reserved, so its merchant NBT is never copied into Cobble Regions' templates.
    Cobble Regions (gen/PackWorkers) swaps this marker for the merchant from the INSTALLED pack when the build is placed,
    and places nothing without COBBLEVERSE."""
    return {'id': 'minecraft:marker', 'data': {'cobbleregions_worker': name},
            'CustomName': '"%s"' % MART_LABELS.get(name, 'Shop')}


def text_sign_nbt(lines):
    from nbt_io import Byte as B_, List as L_, TAG_STRING
    msgs = (list(lines) + ['""'] * 4)[:4]
    side = {'has_glowing_text': B_(0), 'color': 'black', 'messages': L_(TAG_STRING, msgs)}
    return {'id': 'minecraft:sign', 'is_waxed': B_(1), 'front_text': side, 'back_text': dict(side)}


def mart_floors(b, bx0, bz0, bw, bd, h, rng):
    """Floors 1-5 of the mart: two merchant counters each, signs, escalators."""
    from nbt_io import Byte as B_
    counters = (bx0 + 3, bx0 + bw - 10)
    for f, pair in enumerate(MART_FLOORS):
        y = f * h + 1
        for x0, name in zip(counters, pair):
            nbt = dict(merchant(name))
            nbt['Rotation'] = List(5, [Float(180.0), Float(0.0)])          # facing north, over the counter
            mx, mz = x0 + 3, bz0 + bd - 9
            for x in range(x0 - 1, x0 + 8):
                for z in range(bz0 + bd - 12, bz0 + bd - 5):
                    b.noplace.add((x, z))
            b.set(mx, y - 1, mz, CF + 'red_poke_wool' if f % 2 == 0 else CF + 'blue_poke_wool')
            b.entities.append(((mx + 0.5, float(y), mz + 0.5), nbt))
            label = str(nbt.get('CustomName', '"Shop"'))
            b.set(mx, y + 1, bz0 + bd - 7, 'dark_oak_wall_sign', {'facing': 'north', 'waterlogged': 'false'},
                  nbt=text_sign_nbt(['""', label, '{"text":"Floor %d"}' % (f + 1), '""']))
            for px in (x0, x0 + 6):
                D.plaque(b, px, y + 1, bz0 + bd - 7, 'north', ('red', 'blue', 'green', 'purple', 'orange')[f])
            for dx in (1, 5):
                if b.get(x0 + dx, y + 1, bz0 + bd - 11) is None or D.is_air(b, x0 + dx, y + 1, bz0 + bd - 11):
                    D.display_case(b, x0 + dx, y + 1, bz0 + bd - 11, 'north')
    # escalators between floors 1-5: 2-wide stair runs with glass balustrades, alternating sides
    for f in range(len(MART_FLOORS) - 1):
        yf = f * h
        z = bz0 + 3
        if f % 2 == 0:
            xs, step, facing = bx0 + 3, 1, 'east'
        else:
            xs, step, facing = bx0 + bw - 4, -1, 'west'
        run = [xs + step * i for i in range(h)]
        for i, x in enumerate(run):
            for dz in (0, 1):
                b.set(x, yf + 1 + i, z + dz, 'smooth_quartz_stairs', stair(facing))
                for k in range(yf + 2 + i, yf + h + 1 if i < h - 1 else yf + h + 1):
                    if k != yf + 1 + i and b.get(x, k, z + dz) not in (None,):
                        b.set(x, k, z + dz, 'air')
            for side in (z - 1, z + 2):
                b.set(x, yf + 1 + i, side, 'light_gray_stained_glass_pane')
                if b.get(x, yf + h + 1, side) in (M + 'air',):
                    b.set(x, yf + h + 1, side, 'iron_bars')
            b.noplace |= {(x, z - 1), (x, z), (x, z + 1), (x, z + 2)}
        b.noplace |= {(xs - step, z), (xs - step, z + 1), (run[-1] + step, z), (run[-1] + step, z + 1)}
        b.set(xs - step, yf + 1, z, 'gray_carpet'); b.set(xs - step, yf + 1, z + 1, 'gray_carpet')


def department_store(v=None, mart=False):
    """E. Department-store tower: display windows, sign band, rooftop garden + pavilion.
    mart=True: the big-city mart variant with two COBBLEVERSE merchants on each of floors 1-5."""
    v = v or Variant('dept_mart' if mart else 'dept')
    rng = v.rng('dept')
    h = 6
    bx0, bz0, bw, bd = 1, 3, 33 + v.dw, 33 + v.dd
    nf = v.floors
    W, D_ = bw + 2, bd + 4
    b = Build(W, 80, D_)
    sidewalk(b, W)

    def fac(side, u, L, k, f, corner):
        if corner or u % 8 == 0:
            return 'dark_prismarine'
        if k == 0:
            return 'smooth_quartz'
        if f == 0:
            return 'glass' if k in (1, 2, 3) else 'black_concrete'
        if f == nf - 1:                                   # sign band floor
            if k in (2, 3):
                return 'red_concrete' if (u % 8) not in (3, 4, 5) else 'sea_lantern' if k == 2 else 'white_concrete'
            return 'smooth_quartz' if k == 1 else 'red_nether_bricks'
        if k in (1, 2, 3, 4):
            return 'glass'
        return 'black_concrete'

    floor = lambda x, z, f: 'black_concrete' if (x % 2 == 0 and z % 2 == 0 and f == 0) else 'smooth_quartz'
    section(b, bx0, bz0, bw, bd, 0, nf, h, fac, floor, roof_blk='smooth_stone',
            parapet=lambda s, u, L, c: 'dark_prismarine' if c or u % 8 == 0 else 'red_nether_brick_slab')
    for x in range(bx0, bx0 + bw):                       # awning over the display windows
        b.set(x, 5, bz0 - 1, 'red_nether_brick_stairs', stair('south'))
    for f in range(nf):                                  # shop counters on every sales floor
        y = f * h + 1
        for x0 in (bx0 + 3, bx0 + bw - 10):
            b.fill(x0, y, bz0 + bd - 11, x0 + 6, y, bz0 + bd - 11, 'smooth_quartz_slab', slab('top'))
            b.fill(x0, y, bz0 + bd - 6, x0 + 6, y + 1, bz0 + bd - 6, 'bookshelf' if f % 2 else 'chiseled_bookshelf',
                   None if f % 2 else {'facing': 'north'})
        for x in range(bx0 + 4, bx0 + bw - 4, 6):
            b.set(x, y, bz0 + 5, 'potted_azalea_bush')
    cx0, cz0 = bx0 + bw // 2 - 3, bz0 + bd // 2 - 1
    lx = cx0 + 2
    core(b, cx0, cz0, h, nf, 'dark_prismarine', ladder_x=lx)
    if mart:
        mart_floors(b, bx0, bz0, bw, bd, h, rng)
    for f in range(nf):
        D.store_floor(b, bx0 + 1, bz0 + 1, bw - 2, bd - 2, f * h + 1, rng, ground=(f == 0), floor=f)
    yr = nf * h
    cx = bx0 + bw // 2
    entrance(b, cx, bz0, 4, 'dark_prismarine', 'dark_oak_door')
    lobby_runner(b, cx, bz0 + 1, cz0 - 4, carpet=CF + 'red_poke_wool_carpet')
    # ---- exterior trim: projecting piers, cornice, banners, revolving-door vestibule
    D.pilasters(b, bx0, bz0, bw, bd, 6, nf * h, 'dark_prismarine', 8)
    D.cornice(b, bx0, bz0, bw, bd, nf * h, 'dark_prismarine_stairs')
    D.ledges(b, bx0, bz0, bw, bd, [f * h for f in range(2, nf)], 'smooth_quartz_slab', slab('top'))
    for x in range(bx0 + 8, bx0 + bw - 1, 8):
        D.wall_banner(b, x, 8, bz0 - 2, 'north', 'red')
    D.vestibule(b, cx, bz0, glass='glass', roof='smooth_quartz_slab')
    D.downpipe(b, bx0 - 1, bz0 + bd - 1, 1, nf * h)
    D.frontage(b, W, bz0, cx, rng)
    # ---- roof
    meta = {'rect': (bx0, bz0, bw, bd), 'yr': yr, 'reserved': set(), 'roof_blk': M + 'smooth_stone'}
    if v.roof == 'default':
        for x in range(bx0 + 2, bx0 + bw - 2):
            for z in (bz0 + 3, bz0 + bd - 3):
                b.set(x, yr + 1, z, 'moss_block'); b.set(x, yr + 2, z, 'azalea_leaves', D.LEAF)
                meta['reserved'].add((x, z))
        px0, pz0, pw, pd = max(bx0 + bw - 15, lx + 4), bz0 + 6, 11, 9
        for x in range(px0, px0 + pw):
            for z in range(pz0, pz0 + pd):
                edge = x in (px0, px0 + pw - 1) or z in (pz0, pz0 + pd - 1)
                for k in range(1, 5):
                    if edge:
                        corner = x in (px0, px0 + pw - 1) and z in (pz0, pz0 + pd - 1)
                        b.set(x, yr + k, z, 'dark_prismarine' if corner else 'glass')
                    else:
                        b.set(x, yr + k, z, 'air')
                meta['reserved'].add((x, z))
        D.way_through(b, [(px0 + pw // 2, pz0), (px0 + pw // 2 + 1, pz0)], yr + 1, False)
        for i in range(4):                               # hipped red roof
            for x in range(px0 - 1 + i, px0 + pw + 1 - i):
                for z in range(pz0 - 1 + i, pz0 + pd + 1 - i):
                    edge = x in (px0 - 1 + i, px0 + pw - i) or z in (pz0 - 1 + i, pz0 + pd - i)
                    if i == 3 or edge:
                        b.set(x, yr + 5 + i, z, 'red_nether_bricks')
        for x in range(px0 + 2, px0 + pw - 2, 2):        # a counter + cafe tables
            D.cabinetry(b, x, yr + 1, pz0 + pd - 2, 'north', 'white')
        for x in range(px0 + 2, px0 + pw - 2, 3):
            D.table(b, x, yr + 1, pz0 + 3, 'white_dark'); D.chair(b, x + 1, yr + 1, pz0 + 3, 'west', 'white')
        for x in range(bx0 + 5, cx0 + 2, 3):
            D.bench(b, x, yr + 1, cz0 + 2, 'north', 2)
            meta['reserved'] |= {(x, cz0 + 2), (x - 1, cz0 + 2)}
    top_access(b, meta, 'dark_prismarine', (nf - 1) * h)
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, 'celadon_department_mart' if mart else 'celadon_department_store', meta,
                  clutter=0.7, solar=True, skylights=True)


def dept_mart(v=None):
    return department_store(v or Variant('dept_mart'), mart=True)



# =================================================================== general-purpose low/mid-rise kit
# New designs share one set of placeholder blocks per role; schemes and city
# palettes swap those (plus their stairs / slab families).
NEW_ROLES = {'wall': 'white_terracotta', 'wall2': 'smooth_sandstone', 'trim': 'smooth_quartz',
             'roof': 'deepslate_tiles', 'glass': 'glass', 'accent': 'red_terracotta', 'awning': 'red_wool',
             'paving': 'polished_andesite'}
ROLE_DEFAULTS = {
    'office': {'wall': 'light_gray_concrete', 'trim': 'smooth_quartz', 'glass': 'light_blue_stained_glass',
               'accent': 'cyan_terracotta'},
    'galactic': {'wall': 'blue_concrete', 'trim': 'smooth_quartz', 'glass': 'light_blue_stained_glass'},
    'broadcast': {'wall': 'gray_concrete', 'wall2': 'orange_terracotta', 'trim': 'polished_tuff',
                  'glass': 'light_blue_stained_glass', 'accent': 'cyan_terracotta'},
    'apartments': {'wall': 'white_terracotta', 'trim': 'orange_terracotta', 'glass': 'glass'},
    'dept': {'trim': 'dark_prismarine', 'glass': 'glass', 'accent': 'red_concrete'},
}
# stairs / slab of a full block (vanilla 1.21.1); None = no such shape
FAMILY = {
    'smooth_quartz': ('smooth_quartz_stairs', 'smooth_quartz_slab'), 'quartz_block': ('quartz_stairs', 'quartz_slab'),
    'smooth_sandstone': ('smooth_sandstone_stairs', 'smooth_sandstone_slab'), 'cut_sandstone': (None, 'cut_sandstone_slab'),
    'sandstone': ('sandstone_stairs', 'sandstone_slab'), 'bricks': ('brick_stairs', 'brick_slab'),
    'stone_bricks': ('stone_brick_stairs', 'stone_brick_slab'), 'mud_bricks': ('mud_brick_stairs', 'mud_brick_slab'),
    'deepslate_tiles': ('deepslate_tile_stairs', 'deepslate_tile_slab'),
    'polished_deepslate': ('polished_deepslate_stairs', 'polished_deepslate_slab'),
    'cobbled_deepslate': ('cobbled_deepslate_stairs', 'cobbled_deepslate_slab'),
    'polished_andesite': ('polished_andesite_stairs', 'polished_andesite_slab'),
    'polished_diorite': ('polished_diorite_stairs', 'polished_diorite_slab'), 'andesite': ('andesite_stairs', 'andesite_slab'),
    'stone': ('stone_stairs', 'stone_slab'), 'smooth_stone': (None, 'smooth_stone_slab'),
    'cobblestone': ('cobblestone_stairs', 'cobblestone_slab'), 'tuff': ('tuff_stairs', 'tuff_slab'),
    'polished_tuff': ('polished_tuff_stairs', 'polished_tuff_slab'), 'tuff_bricks': ('tuff_brick_stairs', 'tuff_brick_slab'),
    'mossy_stone_bricks': ('mossy_stone_brick_stairs', 'mossy_stone_brick_slab'),
    'prismarine_bricks': ('prismarine_brick_stairs', 'prismarine_brick_slab'),
    'dark_prismarine': ('dark_prismarine_stairs', 'dark_prismarine_slab'),
    'end_stone_bricks': ('end_stone_brick_stairs', 'end_stone_brick_slab'),
    'red_nether_bricks': ('red_nether_brick_stairs', 'red_nether_brick_slab'),
    'cut_copper': ('cut_copper_stairs', 'cut_copper_slab'), 'oxidized_cut_copper': ('oxidized_cut_copper_stairs', 'oxidized_cut_copper_slab'),
    'spruce_planks': ('spruce_stairs', 'spruce_slab'), 'oak_planks': ('oak_stairs', 'oak_slab'),
    'birch_planks': ('birch_stairs', 'birch_slab'), 'dark_oak_planks': ('dark_oak_stairs', 'dark_oak_slab'),
    'warped_planks': ('warped_stairs', 'warped_slab'), 'mangrove_planks': ('mangrove_stairs', 'mangrove_slab'),
    'packed_mud': (None, None), 'calcite': (None, None), 'white_concrete': (None, None),
}
REV_FAMILY = {}
for _full, (_st, _sl) in FAMILY.items():
    for _x in (_st, _sl):
        if _x:
            REV_FAMILY[_x] = _full
REV_FAMILY.update({'polished_deepslate_slab': 'polished_deepslate', 'cobbled_deepslate_slab': 'cobbled_deepslate',
                   'mossy_stone_brick_slab': 'mossy_stone_bricks', 'polished_andesite_slab': 'polished_andesite',
                   'warped_slab': 'warped_planks', 'deepslate_tile_stairs': 'deepslate_tiles'})


def roles_to_swaps(defaults, chosen):
    """Placeholder -> chosen block for every role, plus matching stairs and slabs."""
    s = {}
    for role, blk in chosen.items():
        a = defaults.get(role)
        if not a or not blk or a == blk:
            continue
        s[M + a] = M + blk
        fa, fb = FAMILY.get(a), FAMILY.get(blk)
        if fa and fb:
            for i in (0, 1):
                if fa[i] and fb[i]:
                    s[M + fa[i]] = M + fb[i]
    return s


CLAD_SETS = {   # muted only
    'cream': dict(wall='white_terracotta', wall2='smooth_sandstone', trim='smooth_quartz', roof='deepslate_tiles'),
    'sandstone': dict(wall='smooth_sandstone', wall2='cut_sandstone', trim='quartz_block', roof='spruce_planks'),
    'brick': dict(wall='bricks', wall2='mud_bricks', trim='stone_bricks', roof='deepslate_tiles'),
    'grey': dict(wall='light_gray_concrete', wall2='polished_andesite', trim='smooth_quartz', roof='polished_deepslate'),
    'white': dict(wall='white_concrete', wall2='calcite', trim='smooth_quartz', roof='deepslate_tiles'),
    'stone': dict(wall='stone_bricks', wall2='polished_andesite', trim='smooth_stone', roof='deepslate_tiles'),
    'timber': dict(wall='white_terracotta', wall2='spruce_planks', trim='stripped_spruce_log', roof='dark_oak_planks'),
}
ACC_SETS = {'red': ('red_terracotta', 'red_wool'), 'blue': ('blue_terracotta', 'blue_wool'),
            'green': ('green_terracotta', 'green_wool'), 'brown': ('brown_terracotta', 'brown_wool'),
            'teal': ('cyan_terracotta', 'cyan_wool'), 'grey': ('gray_terracotta', 'light_gray_wool'),
            'gold': ('yellow_terracotta', 'yellow_wool')}
GLASS_SETS = {'clear': 'glass', 'blue': 'light_blue_stained_glass', 'smoke': 'light_gray_stained_glass'}
NEW_BASES = ['shopflat', 'cafe', 'small_office', 'townhouses', 'hotel', 'warehouse', 'civic',
             'plaza_lot', 'park_lot', 'promenade_lot']
for _b in NEW_BASES:
    PALETTES[_b] = {
        'glass': {k: roles_to_swaps(NEW_ROLES, {'glass': g}) for k, g in GLASS_SETS.items()},
        'cladding': {k: roles_to_swaps(NEW_ROLES, r) for k, r in CLAD_SETS.items()},
        'accent': {k: roles_to_swaps(NEW_ROLES, {'accent': a, 'awning': w}) for k, (a, w) in ACC_SETS.items()},
    }
    SCHEMES['cool'][_b] = {'glass': ['blue', 'smoke', 'clear'], 'cladding': ['grey', 'white', 'stone', 'cream'],
                           'accent': ['blue', 'teal', 'grey', 'red']}
    SCHEMES['warm'][_b] = {'glass': ['clear', 'smoke'], 'cladding': ['cream', 'sandstone', 'brick', 'timber'],
                           'accent': ['red', 'brown', 'green', 'gold']}
    SCHEMES['neutral'][_b] = {ax: sorted(set(SCHEMES['cool'][_b][ax]) | set(SCHEMES['warm'][_b][ax]))
                              for ax in ('glass', 'cladding', 'accent')}
    ROLE_DEFAULTS[_b] = dict(NEW_ROLES)
BASE_PLOT.update({'shopflat': (30, 29), 'cafe': (30, 27), 'small_office': (24, 29), 'townhouses': (34, 24),
                  'hotel': (26, 26), 'warehouse': (34, 27), 'civic': (30, 30),
                  'plaza_lot': (36, 36), 'park_lot': (36, 36), 'promenade_lot': (36, 36)})
FLOORS.update({'shopflat': (2, 2, 3), 'cafe': (2, 1, 3), 'small_office': (4, 3, 5), 'townhouses': (2, 2, 3),
               'hotel': (6, 4, 9), 'warehouse': (1, 1, 1), 'civic': (2, 2, 3),
               'plaza_lot': (1, 1, 1), 'park_lot': (1, 1, 1), 'promenade_lot': (1, 1, 1)})
ROOFS.update({'shopflat': ['default', 'roof_garden', 'water_tank', 'antenna_cluster'],
              'cafe': ['default', 'roof_garden'], 'small_office': ['default', 'roof_garden', 'antenna_cluster', 'helipad'],
              'townhouses': ['default'], 'hotel': ['default', 'default', 'roof_garden', 'helipad'],
              'warehouse': ['default'], 'civic': ['default', 'roof_garden'],
              'plaza_lot': ['default'], 'park_lot': ['default'], 'promenade_lot': ['default']})
NAMES.update({b: 'kit_' + b for b in NEW_BASES})

# ------------------------------------------------------------------ city palettes
CITY_DIR = os.path.join(os.path.dirname(OUT), 'city-layouts')
VANILLA_JAR = os.path.join(COBBLEVERSE_SERVER, 'versions', '1.21.1', 'server-1.21.1.jar')
BRIGHT_WORDS = ('yellow_concrete', 'orange_concrete', 'red_concrete', 'lime_concrete', 'green_concrete',
                'cyan_concrete', 'light_blue_concrete', 'blue_concrete', 'purple_concrete', 'magenta_concrete',
                'pink_concrete', '_wool', 'gold_block', 'glazed', 'froglight')
NOT_SOLID = ('_wall', 'fence', 'tulip', 'peony', 'azalea', 'petals', 'allium', 'leaves', 'water', 'lamp', 'banner',
             'carpet', 'lightning_rod', 'concrete_powder', 'glass_pane', 'log', 'moss_block')
_VANILLA = None


def vanilla_ids():
    global _VANILLA
    if _VANILLA is None:
        import zipfile
        with zipfile.ZipFile(VANILLA_JAR) as z:
            _VANILLA = {n.rsplit('/', 1)[1][:-5] for n in z.namelist()
                        if n.startswith('data/minecraft/loot_table/blocks/') and n.endswith('.json')}
    return _VANILLA


def _norm(blk, structural):
    ids = vanilla_ids()
    if blk.endswith('_pane'):
        blk = blk[:-5]
    if blk in REV_FAMILY:
        blk = REV_FAMILY[blk]
    if blk not in ids:
        return None
    if structural and (any(w in blk for w in BRIGHT_WORDS) or any(w in blk for w in NOT_SOLID)):
        return None
    if not structural and any(w in blk for w in NOT_SOLID):
        return None
    return blk


def city_roles(city):
    """Role -> candidate blocks from a city layout's style.palette."""
    with open(os.path.join(CITY_DIR, city.lower() + '.json'), encoding='utf-8') as fh:
        pal = json.load(fh)['style']['palette']
    roles = {}

    def add(role, blocks, structural=True):
        for b_ in blocks:
            n = _norm(b_, structural)
            if n and n not in roles.setdefault(role, []):
                roles[role].append(n)
    for e in pal['main']:
        r = e['role'].lower()
        if 'roof' in r:
            add('roof', e['blocks'])
        elif 'glass' in r or 'window' in r:
            add('glass', e['blocks'], False)
        elif 'trim' in r or 'timber' in r or 'frame' in r or 'band' in r:
            add('trim', e['blocks'])
        elif 'second' in r:
            add('wall2', e['blocks'])
        elif any(w in r for w in ('wall', 'tower', 'structure', 'cladding', 'rock')):
            add('wall' if 'wall' not in roles else 'wall2', e['blocks'])
            if 'paving' in r:
                add('paving', e['blocks'])
        elif any(w in r for w in ('paving', 'ground', 'street', 'quay')):
            add('paving', e['blocks'])
    for e in pal['accent']:
        r = e['role'].lower()
        if 'glass' in r or 'window' in r:
            add('glass', e['blocks'], False)
        else:
            add('accent', e['blocks'], False)
            for b_ in e['blocks']:
                if b_.endswith('_wool'):
                    roles.setdefault('awning', []).append(b_)
    roles['accent'] = [a for a in roles.get('accent', []) if any(k in a for k in ('terracotta', 'concrete', 'bricks', 'prismarine'))]
    if not roles.get('wall'):
        roles['wall'] = list(roles.get('wall2') or roles.get('paving') or [])
    for r in ('wall2', 'trim'):
        if not roles.get(r) and roles.get('wall'):
            roles[r] = roles['wall'][1:] or roles['wall']
    return roles


def city_swaps(base, city, rng):
    roles = city_roles(city)
    chosen = {r: rng.choice(c) for r, c in roles.items() if c}
    if 'accent' in chosen and 'awning' not in chosen:
        colour = chosen['accent'].replace('_terracotta', '').replace('_concrete', '')
        if colour + '_wool' in vanilla_ids():
            chosen['awning'] = colour + '_wool'
    if base == 'galactic':
        chosen.pop('accent', None)            # keep the Galactic gold
    if base in ('office', 'broadcast') and any(w in chosen.get('accent', '') for w in BRIGHT_WORDS):
        chosen.pop('accent', None)            # these use the accent for whole floor bands: muted only
    return roles_to_swaps(ROLE_DEFAULTS[base], chosen), chosen


# ------------------------------------------------------------------ shared bits for the kit
def reserve_access(b, x0, z0):
    """Keep the top-floor corner under the roof-access housing free of furniture."""
    b.noplace |= {(x, z) for x in range(x0 + 1, x0 + 6) for z in range(z0 + 1, z0 + 3)}


def kit_meta(rect, yr, roof_blk):
    return {'rect': rect, 'yr': yr, 'reserved': set(), 'roof_blk': M + roof_blk, 'keep': (0, 0, -9, -9)}


def finish_lot(b, v, name):
    VW.clear_ways(b, b.size[1])
    sw = v.swaps()
    if sw:
        for pos, (n, p, nbt) in list(b.b.items()):
            if n in sw:
                b.b[pos] = (sw[n], p, nbt)
    if v.mirror:
        nb = Build(*b.size)
        for pos, n, p, nbt in transformed(b, 0, True):
            nb.b[pos] = (n, p, nbt)
        b = nb
    b.meta = None
    b.variant = v
    return b, name


def yard(b, x0, z0, x1, z1, rng, gate_x=None, tree=True):
    """Fenced back yard: grass, a path, bins, barrels, maybe a tree."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b.set(x, 0, z, 'grass_block')
    D.fence_line(b, [(x, z1) for x in range(x0, x1 + 1)] + [(x0, z) for z in range(z0, z1 + 1)] +
                 [(x1, z) for z in range(z0, z1 + 1)], 1)
    gx = gate_x if gate_x is not None else (x0 + x1) // 2
    for z in range(z0, z1 + 1):
        for x in (gx, gx + 1):
            b.set(x, 0, z, 'dirt_path')
            b.keep.add((x, 1, z))
    for x in (gx, gx + 1):                                                   # the gate stands open: villagers can't work one
        b.set(x, 1, z1, 'spruce_fence_gate', {'facing': 'south', 'in_wall': 'false', 'open': 'true', 'powered': 'false'})
    D.litter_bin(b, x0 + 1, 1, z0); D.litter_bin(b, x0 + 2, 1, z0)
    D.loot(b, x1 - 1, 1, z0 + 1 if z1 - z0 > 2 else z0, 'garden', 'up', 'barrel')            # garden barrel
    if tree and x1 - x0 >= 6 and z1 - z0 >= 5:
        tx, tz = x1 - 3, z1 - 3
        b.set(tx, 0, tz, 'grass_block')
        for y in (1, 2, 3):
            b.set(tx, y, tz, 'oak_log', {'axis': 'y'})
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                for y in (3, 4):
                    if (dx, dz, y) != (0, 0, 3) and b.get(tx + dx, y, tz + dz) is None:
                        b.set(tx + dx, y, tz + dz, 'oak_leaves', D.LEAF)
        b.set(tx, 5, tz, 'oak_leaves', D.LEAF)


# =================================================================== F. shops with flats above
def shopflat(v=None):
    """Low-rise terrace: 2-3 shops at street level, a flat per floor above, back yard."""
    v = v or Variant('shopflat')
    rng = v.rng('shopflat')
    h, F = 4, v.floors
    bx0, bz0 = 1, 3
    bw, bd = 28 + v.dw, max(10, min(18, 14 + v.dd))
    W, D_ = bw + 2, bz0 + bd + 12
    b = Build(W, 40, D_)
    sidewalk(b, W)

    def fac(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'smooth_quartz'
        if f == 0 or (side in 'EW' and u % 5 not in (1, 2, 3)) or k == 3:
            return 'white_terracotta'
        if side in 'NS' and u % 4 in (1, 2, 3) and k in (1, 2):
            return 'glass'
        if side in 'EW' and k in (1, 2):
            return 'glass'
        return 'white_terracotta'

    section(b, bx0, bz0, bw, bd, 0, F, h, fac, lambda x, z, f: 'spruce_planks' if f else 'polished_diorite',
            light_step=5, roof_blk='smooth_stone', parapet=lambda s, u, L, c: 'smooth_quartz_slab' if not c else 'smooth_quartz')
    reserve_access(b, bx0, bz0)
    D.stair_z(b, bx0 + 1, bz0 + 1, h, F, wall='white_terracotta', land=2)
    D.doors(b, bx0 + 1, 1, bz0, 'spruce_door', 'north')                     # street door to the flats
    # shops
    x0, x1 = bx0 + 4, bx0 + bw - 2
    n = 3 if x1 - x0 >= 23 else 2
    cuts = [x0 + round(i * (x1 - x0 + 2) / n) for i in range(n + 1)]
    kinds = ['mart', 'cafe', 'florist', 'bakery', 'boutique']
    rng.shuffle(kinds)
    for i in range(n):
        sx0, sx1 = cuts[i], cuts[i + 1] - 2
        if i < n - 1:
            for z in range(bz0 + 1, bz0 + bd - 1):
                for k in (1, 2, 3):
                    b.set(sx1 + 1, k, z, 'white_terracotta')
        D.shopfront(b, sx0, sx1, bz0, kinds[i], rng, band='red_terracotta', awning='red_wool', depth=bd - 2)
    D.doors(b, x0 + 1, 1, bz0 + bd - 1, 'spruce_door', 'south')               # back door to the yard
    # flats
    for f in range(1, F):
        y = f * h + 1
        if x1 - x0 >= 16:
            xm = (x0 + x1) // 2
            for z in range(bz0 + 1, bz0 + bd - 1):
                for k in (1, 2, 3):
                    b.set(xm, f * h + k, z, 'white_terracotta')
            D.way_through(b, [(xm, bz0 + bd - 4), (xm, bz0 + bd - 3)], y, True)
            D.open_flat(b, x0, bz0 + 1, xm - 1, bz0 + bd - 2, y, rng)
            D.open_flat(b, xm + 1, bz0 + 1, x1, bz0 + bd - 2, y, rng)
        else:
            D.open_flat(b, x0, bz0 + 1, x1, bz0 + bd - 2, y, rng)
    # trim, frontage, yard
    D.cornice(b, bx0, bz0, bw, bd, F * h, 'smooth_quartz_stairs')
    D.ledges(b, bx0, bz0, bw, bd, [f * h for f in range(1, F)], 'smooth_quartz_slab', slab('top'))
    D.downpipe(b, bx0 - 1, bz0 + bd - 1, 1, F * h)
    D.frontage(b, W, bz0, W // 2, rng, keep=2)
    yard(b, bx0, bz0 + bd, bx0 + bw - 1, D_ - 1, rng, gate_x=x0 + 1)
    meta = kit_meta((bx0, bz0, bw, bd), F * h, 'smooth_stone')
    if v.roof == 'default':
        pass
    top_access(b, meta, 'white_terracotta', (F - 1) * h)
    jigsaw(b, W // 2, 0, 'minecraft:polished_andesite')
    return finish(b, v, NAMES['shopflat'], meta, clutter=0.8, solar=True)


# =================================================================== G. corner cafe with terrace
def cafe(v=None):
    """Corner cafe: small 1-3 storey building with wrap-around awnings and an outdoor terrace."""
    v = v or Variant('cafe')
    rng = v.rng('cafe')
    h, F = 4, v.floors
    bx0, bz0 = 1, 3
    bw, bd = 14 + v.dw // 2, 12 + v.dd // 2
    tw = 14 + min(0, v.dw)                       # narrow lots get a narrower terrace
    W, D_ = bw + tw + 2, bz0 + bd + 10
    b = Build(W, 30, D_)
    sidewalk(b, W)

    def fac(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'smooth_quartz'
        if f == 0 and side in 'NE':
            return 'smooth_quartz' if u % 4 == 0 else ('glass' if k in (1, 2) else 'red_terracotta')
        if k in (1, 2) and u % 3 in (1, 2):
            return 'glass'
        return 'white_terracotta'

    section(b, bx0, bz0, bw, bd, 0, F, h, fac, lambda x, z, f: 'spruce_planks' if f else 'polished_diorite',
            light_step=5, roof_blk='smooth_stone', parapet=lambda s, u, L, c: 'smooth_quartz_slab' if not c else 'smooth_quartz')
    ex = bx0 + bw - 1
    for x in range(bx0, ex + 1):                                   # awnings, north + east
        b.set(x, 3, bz0 - 1, 'red_wool' if (x - bx0) % 2 == 0 else 'white_wool')
    for z in range(bz0, bz0 + bd):
        b.set(ex + 1, 3, z, 'red_wool' if (z - bz0) % 2 == 0 else 'white_wool')
    D.doors(b, bx0 + 3, 1, bz0, 'birch_door', 'north')
    D.doors(b, ex, 1, bz0 + 2, 'birch_door', 'east')
    D.plaque(b, bx0 + 5, 4, bz0 - 1, 'north', 'brown') if F > 1 else None
    # counter, tables, plants
    for x in range(bx0 + 2, bx0 + bw - 3):
        if D.free(b, x, 1, bz0 + bd - 3, 2):
            D.cabinetry(b, x, 1, bz0 + bd - 3, 'north', 'brown')
    D.monitor(b, bx0 + bw - 4, 2, bz0 + bd - 3, 'south') if b.get(bx0 + bw - 4, 1, bz0 + bd - 3) else None
    land = 2 if bd >= 11 else 1
    sz0 = bz0 + bd - h - 3 - land
    reserve_access(b, bx0, bz0)
    if F > 1:
        D.stair_z(b, bx0 + 1, sz0 + 1, h, F, wall='white_terracotta', land=land)
        D.way_through(b, [(bx0 + 3, sz0 + 1 + i) for i in range(land)], 1, True)     # ground doorway
    for (tx, tz) in ((bx0 + 5, bz0 + 3), (bx0 + 9, bz0 + 3), (bx0 + 5, bz0 + 6), (bx0 + 9, bz0 + 6)):
        if D.area_free(b, [(tx, tz), (tx + 1, tz)], 1, 2, 1):
            D.table(b, tx, 1, tz, 'oak'); D.chair(b, tx + 1, 1, tz, 'west', 'oak')
    D.loot_in_corner(b, ex - 2, bz0 + bd - 3, ex - 1, bz0 + bd - 2, 1, 'kitchen')
    for f in range(1, F):
        D.open_flat(b, bx0 + 4, bz0 + 1, ex - 1, bz0 + bd - 2, f * h + 1, rng)
    # terrace with parasols, planters and a low fence
    tx0, tx1 = ex + 2, W - 2
    for x in range(tx0 - 1, tx1 + 1):
        for z in range(1, bz0 + bd):
            b.set(x, 0, z, 'polished_diorite' if (x + z) % 2 else 'smooth_stone')
    for z in range(1, bz0 + bd):
        b.set(tx1 + 1, 0, z, 'grass_block'); b.set(tx1 + 1, 1, z, 'azalea_leaves', D.LEAF) if z % 2 else None
    for x in range(tx0, tx1 + 1):
        if x % 3 != 0:
            b.set(x, 1, 0, 'spruce_fence')
    for x in range(tx0 + 1, tx1 - 1, 4):
        for z in range(2, bz0 + bd - 2, 4):
            D.cafe_table(b, x, 1, z, rng.choice(['red', 'white', 'light_gray']))
    yard(b, bx0, bz0 + bd, W - 2, D_ - 1, rng)
    meta = kit_meta((bx0, bz0, bw, bd), F * h, 'smooth_stone')
    if F > 1:
        top_access(b, meta, 'white_terracotta', (F - 1) * h)
    else:
        lx, lz = bx0 + bw - 3, bz0 + bd                             # single storey: exterior ladder on the back wall
        meta['keep'] = (lx - 1, lz - 3, lx + 1, lz - 1)
        for y in range(1, h + 2):
            b.set(lx, y, lz, 'ladder', {'facing': 'south', 'waterlogged': 'false'})
        b.set(lx, h + 1, lz - 1, 'air')
    jigsaw(b, W // 2, 0, 'minecraft:polished_andesite')
    return finish(b, v, NAMES['cafe'], meta, clutter=0.6, solar=False)


# =================================================================== H. small office
def small_office(v=None):
    """3-5 storey office block: ribbon windows, glass lobby, core, a garden at the back."""
    v = v or Variant('small_office')
    rng = v.rng('small_office')
    h, F = 4, v.floors
    bx0, bz0 = 1, 3
    bw, bd = 22 + v.dw, 18 + v.dd // 2
    W, D_ = bw + 2, bz0 + bd + 9
    b = Build(W, 40, D_)
    sidewalk(b, W)

    def fac(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'smooth_quartz'
        if f == 0:
            return 'smooth_quartz' if u % 4 == 0 else 'glass'
        if u % 4 == 0:
            return 'white_terracotta'
        return 'glass' if k in (1, 2) else 'smooth_sandstone'

    section(b, bx0, bz0, bw, bd, 0, F, h, fac, lambda x, z, f: 'polished_diorite' if f == 0 else 'spruce_planks',
            roof_blk='smooth_stone', parapet=lambda s, u, L, c: 'smooth_quartz')
    reserve_access(b, bx0, bz0)
    cx0, cz0 = bx0 + bw // 2 - 3, bz0 + bd // 2
    core(b, cx0, cz0, h, F, 'white_terracotta', ladder_x=cx0 + 2)
    cx = bx0 + bw // 2
    entrance(b, cx, bz0, 4, 'smooth_quartz', 'birch_door', canopy='smooth_quartz_slab', canopy_depth=2)
    lobby_runner(b, cx, bz0 + 1, cz0 - 4, carpet=CF + 'gray_poke_wool_carpet')
    for x in (cx - 3, cx - 2):
        D.cabinetry(b, x, 1, bz0 + 4, 'north', 'white')
    D.monitor(b, cx - 3, 2, bz0 + 4, 'south')
    D.sofa(b, bx0 + bw - 3, 1, bz0 + 2, 'west', 'gray', 2)
    D.plant(b, bx0 + 1, 1, bz0 + 1, 'topiary'); D.plant(b, bx0 + bw - 2, 1, bz0 + bd - 2, 'topiary')
    for f in range(1, F):
        D.office_floor(b, bx0 + 1, bz0 + 1, bw - 2, bd - 2, f * h + 1, rng, rich=(f % 2 == 1))
    D.pilasters(b, bx0, bz0, bw, bd, 1, F * h, 'smooth_quartz', 4, sides=('N',))
    D.cornice(b, bx0, bz0, bw, bd, F * h, 'smooth_quartz_stairs')
    D.wall_banner(b, cx - 3, 3, bz0 - 1, 'north', 'gray'); D.wall_banner(b, cx + 2, 3, bz0 - 1, 'north', 'gray')
    D.frontage(b, W, bz0, cx, rng, keep=3)
    # the staff's garden behind
    pz0 = bz0 + bd
    for x in range(1, W - 1):
        for z in range(pz0, D_):
            path = cx - 1 <= x <= cx + 1 or pz0 + 4 <= z <= pz0 + 5
            b.set(x, 0, z, 'polished_andesite' if path else 'grass_block')
            if not path and z > pz0 and x % 3 == 1 and z % 2 == 0:
                b.set(x, 1, z, rng.choice(['azalea', 'flowering_azalea', 'poppy', 'oxeye_daisy', 'allium']))
    for x in (cx - 6, cx + 4):
        D.bench(b, x + 2, 1, pz0 + 6, 'north', 3)
    D.doors(b, cx, 1, bz0 + bd - 1, 'birch_door', 'south')
    meta = kit_meta((bx0, bz0, bw, bd), F * h, 'smooth_stone')
    top_access(b, meta, 'white_terracotta', (F - 1) * h)
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, NAMES['small_office'], meta, clutter=1.0, solar=True)


# =================================================================== I. townhouse row
def townhouses(v=None):
    """Terraced row of 3-5 narrow houses: varied doors and colours, bay windows,
    pitched roof with chimneys, own stairs and fenced back gardens."""
    v = v or Variant('townhouses')
    rng = v.rng('townhouses')
    h, F = 4, v.floors
    bz0 = 3
    bd = max(9, min(12, 10 + v.dd // 2))
    target = 32 + min(2, v.dw)
    widths = []
    while sum(widths) + 7 <= target:
        widths.append(rng.choice([7, 8, 8, 9]) if sum(widths) + 9 <= target else 7)
    W = sum(widths) + 3
    D_ = bz0 + bd + 10
    b = Build(W, 40, D_)
    sidewalk(b, W)
    walls = ['white_terracotta', 'smooth_sandstone', 'white_terracotta', 'smooth_sandstone']
    rng.shuffle(walls)
    doors = ['oak_door', 'spruce_door', 'birch_door', 'dark_oak_door', 'mangrove_door', 'acacia_door', 'cherry_door']
    rng.shuffle(doors)
    xs = 1
    top = F * h
    houses = []
    for i, wk in enumerate(widths):
        wall = walls[i % len(walls)]

        def fac(side, u, L, k, f, corner, wall=wall):
            if corner or k == 0:
                return 'smooth_quartz'
            if side == 'N' and k in (1, 2) and u in (L - 4, L - 3, L - 2):
                return 'glass'
            if side == 'S' and k in (1, 2) and u in (2, 3, 4):
                return 'glass'
            return wall

        section(b, xs, bz0, wk + 1, bd, 0, F, h, fac, lambda x, z, f: 'oak_planks' if f else 'spruce_planks',
                light_step=5, roof_blk='spruce_planks')
        houses.append((xs, wk))
        xs += wk
    for i, (hx, wk) in enumerate(houses):
        # door, stoop, bay window, interior stairs and rooms
        D.doors(b, hx + 2, 1, bz0, doors[i % len(doors)], 'north')
        b.set(hx + 2, 1, bz0 - 1, 'air') if b.get(hx + 2, 1, bz0 - 1) else None
        b.set(hx + 1, 4, bz0 - 1, 'smooth_quartz_slab', slab('bottom'))
        b.set(hx + 2, 4, bz0 - 1, 'smooth_quartz_slab', slab('bottom')); b.set(hx + 3, 4, bz0 - 1, 'smooth_quartz_slab', slab('bottom'))
        if F >= 2:
            for x in (hx + wk - 3, hx + wk - 2):
                b.set(x, h, bz0 - 1, 'smooth_quartz_slab', slab('top'))
                b.set(x, h + 1, bz0 - 1, 'glass'); b.set(x, h + 2, bz0 - 1, 'glass')
                b.set(x, h + 3, bz0 - 1, 'smooth_quartz_slab', slab('bottom'))
                b.set(x, h + 1, bz0, 'air'); b.set(x, h + 2, bz0, 'air')
        D.stair_z(b, hx + 1, bz0 + bd - h - 3, h, F)
        D.doors(b, hx + 3, 1, bz0 + bd - 1, 'spruce_door', 'south')
        b.set(hx + 3, 1, bz0 + bd - 2, 'brown_carpet')                 # doormat keeps the back door clear
        b.set(hx + 3, 1, bz0 + 1, 'brown_carpet')
        for f in range(F):
            D.open_flat(b, hx + 3, bz0 + 1, hx + wk - 1, bz0 + bd - 2, f * h + 1, rng)
        yard(b, hx, bz0 + bd, hx + wk, D_ - 1, rng, gate_x=hx + 3, tree=(i % 2 == 0))
        # chimney on the party wall at the back slope
        for y in range(top + 1, top + bd // 2 + 3):
            b.set(hx, y, bz0 + bd - 3, 'bricks')
        b.set(hx, top + bd // 2 + 3, bz0 + bd - 3, 'campfire', {'facing': 'north', 'lit': 'false', 'signal_fire': 'false', 'waterlogged': 'false'})
    # pitched roof over the whole row (ridge along x), gable ends filled
    x0, x1 = 1, xs
    half = (bd + 2) // 2
    for i in range(half):
        y = top + i
        zf, zb = bz0 - 1 + i, bz0 + bd - i
        for x in range(x0, x1 + 1):
            if zf < zb:
                b.set(x, y, zf, 'deepslate_tile_stairs', stair('south'))
                b.set(x, y, zb, 'deepslate_tile_stairs', stair('north'))
            for z in range(zf + 1, zb):
                if x in (x0, x1):
                    b.set(x, y, z, walls[0])
                elif b.get(x, y, z) is None:
                    b.set(x, y, z, 'air')
        if zb - zf <= 2:
            for x in range(x0, x1 + 1):
                for z in range(zf + 1, zb):
                    b.set(x, y + 1, z, 'deepslate_tile_slab', slab('bottom'))
    jigsaw(b, W // 2, 0, 'minecraft:polished_andesite')
    return finish_lot(b, v, NAMES['townhouses'])


# =================================================================== J. small hotel
def hotel(v=None):
    """Small hotel: porte-cochere, flags, blade sign, lobby, double-loaded room floors, roof terrace."""
    v = v or Variant('hotel')
    rng = v.rng('hotel')
    h, F = 4, v.floors
    bx0, bz0 = 1, 4
    bw, bd = 24 + v.dw, 20 + v.dd // 2
    W, D_ = bw + 2, bz0 + bd + 2
    b = Build(W, 60, D_)
    sidewalk(b, W, depth=4)

    def fac(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'smooth_quartz'
        if f == 0:
            return 'smooth_quartz' if u % 4 == 0 else 'glass'
        if u % 6 in (1, 2, 3, 4) and k in (1, 2):
            return 'glass'
        return 'white_terracotta' if f % 2 else 'smooth_sandstone'

    section(b, bx0, bz0, bw, bd, 0, F, h, fac, lambda x, z, f: 'polished_diorite' if f == 0 else 'spruce_planks',
            light_step=5, roof_blk='smooth_stone', parapet=lambda s, u, L, c: 'smooth_quartz')
    reserve_access(b, bx0, bz0)
    zc = bz0 + bd // 2
    for f in range(1, F):
        y = f * h
        for x in range(bx0 + 1, bx0 + bw - 1):
            for k in (1, 2, 3):
                for z in (zc - 4, zc + 5):
                    b.set(x, y + k, z, 'air' if (x - bx0) % 6 in (3, 4) and k < 3 else 'white_concrete')
                    if k == 1 and (x - bx0) % 6 in (3, 4):
                        D.keep_clear(b, (x,), range(z - 2, z + 3), y + 1)
        for x in range(bx0 + 6, bx0 + bw - 4, 6):
            for z in list(range(bz0 + 1, zc - 4)) + list(range(zc + 6, bz0 + bd - 1)):
                for k in (1, 2, 3):
                    b.set(x, y + k, z, 'white_concrete')
    cx0, cz0 = bx0 + bw // 2 - 3, zc
    core(b, cx0, cz0, h, F, 'white_concrete', ladder_x=lift_x(bx0, cx0))
    for f in range(1, F):
        for rx in range(bx0, bx0 + bw - 6, 6):
            rx1 = rx + 5 if rx + 6 < bx0 + bw - 4 else bx0 + bw - 2
            D.hotel_room(b, rx + 1, rx1, bz0, f * h + 1, 'north', rng)
            D.hotel_room(b, rx + 1, rx1, bz0 + bd - 1, f * h + 1, 'south', rng)
    cx = bx0 + bw // 2
    entrance(b, cx, bz0, 4, 'smooth_quartz', 'birch_door')
    lobby_runner(b, cx, bz0 + 1, cz0 - 4, carpet=CF + 'red_poke_wool_carpet')
    for x in range(cx + 3, cx + 7):
        D.cabinetry(b, x, 1, bz0 + 5, 'north', 'white')
    D.monitor(b, cx + 4, 2, bz0 + 5, 'south'); D.monitor(b, cx + 6, 2, bz0 + 5, 'south')
    D.sofa(b, bx0 + 2, 1, bz0 + 3, 'east', 'brown', 3); D.sofa(b, bx0 + 5, 1, bz0 + 5, 'west', 'brown', 3)
    D.table(b, bx0 + 3, 1, bz0 + 4); D.table(b, bx0 + 4, 1, bz0 + 4)
    D.plant(b, bx0 + 1, 1, bz0 + 1, 'topiary'); D.plant(b, bx0 + bw - 2, 1, bz0 + 1, 'topiary')
    D.floor_lamp(b, bx0 + 1, 1, bz0 + 7)
    # porte-cochere: canopy on two columns, flags
    for x in range(cx - 4, cx + 4):
        for z in range(0, bz0):
            b.set(x, 4, z, 'smooth_quartz_slab', slab('bottom'))
    for x in (cx - 4, cx + 3):
        for y in (1, 2, 3):
            b.set(x, y, 0, 'smooth_quartz')
    for x in (bx0 + 1, bx0 + 3, bx0 + bw - 4, bx0 + bw - 2):
        for y in (1, 2, 3, 4):
            b.set(x, y, 1, 'polished_blackstone_wall', D.WALLPOST)
        b.set(x, 5, 1, 'red_banner', {'rotation': '0'})
    # blade sign on the front corner
    for y in range(h + 1, F * h - 1):
        b.set(bx0 + 1, y, bz0 - 1, 'sea_lantern' if y % 2 else 'red_terracotta')
    D.cornice(b, bx0, bz0, bw, bd, F * h, 'smooth_quartz_stairs')
    D.ledges(b, bx0, bz0, bw, bd, [f * h for f in range(1, F)], 'smooth_quartz_slab', slab('top'))
    meta = kit_meta((bx0, bz0, bw, bd), F * h, 'smooth_stone')
    top_access(b, meta, 'white_terracotta', (F - 1) * h)
    if v.roof == 'default':
        yr = F * h
        for x in range(bx0 + 6, bx0 + bw - 3, 4):
            for z in range(bz0 + 4, bz0 + bd - 3, 4):
                if all(_roof_free(b, meta, x + i, z + j) for i in (-1, 0, 1) for j in (-1, 0, 1)):
                    D.cafe_table(b, x, yr + 1, z, rng.choice(['white', 'light_gray', 'red']))
                    meta['reserved'] |= {(x + i, z + j) for i in (-1, 0, 1) for j in (-1, 0, 1)}
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, NAMES['hotel'], meta, clutter=0.5, solar=False)


# =================================================================== K. warehouse
def warehouse(v=None):
    """Port / industrial shed: loading docks, racks, mezzanine office, skylights,
    exterior roof ladder, container yard."""
    v = v or Variant('warehouse')
    rng = v.rng('warehouse')
    h = 8
    bx0, bz0 = 1, 3
    bw, bd = 28 + v.dw, 22 + v.dd // 2
    yw = max(0, 34 - bw - 1)
    W, D_ = bw + 2 + yw, bz0 + bd + 1
    b = Build(W, 20, D_)
    sidewalk(b, W)

    def fac(side, u, L, k, f, corner):
        if corner or u % 6 == 0:
            return 'smooth_sandstone'
        if k == 7:
            return 'smooth_quartz'
        if k == 6 and u % 3 != 0:
            return 'glass'
        return 'white_terracotta'

    section(b, bx0, bz0, bw, bd, 0, 1, h, fac, 'polished_andesite', light_step=6, roof_blk='smooth_stone',
            parapet=lambda s, u, L, c: 'smooth_quartz')
    # docks
    for dx0 in (bx0 + 3, bx0 + bw - 8):
        for x in range(dx0, dx0 + 4):
            for k in range(1, 5):
                b.set(x, k, bz0, 'air')
            b.set(x, 5, bz0, 'iron_bars')
        b.set(dx0 - 1, 1, bz0 - 1, 'black_concrete'); b.set(dx0 + 4, 1, bz0 - 1, 'black_concrete')
        for x in range(dx0, dx0 + 4):
            b.set(x, 0, 1, 'yellow_terracotta') if (x - dx0) % 2 == 0 else None
    D.doors(b, bx0 + bw // 2, 1, bz0, 'spruce_door', 'north')
    # racks
    for z in range(bz0 + 4, bz0 + bd - 9, 3):
        for x0 in (bx0 + 2, bx0 + bw // 2 + 2):
            if x0 + 7 < bx0 + bw - 1:
                D.rack(b, x0, z, 1, 7, rng)
    # mezzanine office at the back
    mz0 = bz0 + bd - 7
    for x in range(bx0 + 1, bx0 + bw - 1):
        for z in range(mz0, bz0 + bd - 1):
            b.set(x, 4, z, 'spruce_planks')
        b.set(x, 5, mz0, 'iron_bars')
    for i in range(4):
        for x in (bx0 + 1, bx0 + 2):
            b.set(x, 1 + i, mz0 - 4 + i, 'spruce_stairs', stair('south'))
    for x in (bx0 + 1, bx0 + 2):
        b.set(x, 5, mz0, 'air')
    for x in range(bx0 + 4, bx0 + bw - 4, 4):
        if D.free(b, x, 5, mz0 + 3) and D.free(b, x + 1, 5, mz0 + 3):
            D.desk(b, x, 5, mz0 + 3, 'south'); D.monitor(b, x, 6, mz0 + 3, 'south'); D.chair(b, x, 5, mz0 + 4, 'north', 'black')
    # skylight strips and roof ladder
    yr = h
    for x in range(bx0 + 3, bx0 + bw - 3, 6):
        for z in range(bz0 + 3, bz0 + bd - 3):
            b.set(x, yr, z, 'glass')
    lz = bz0 + bd // 2
    for y in range(1, yr + 2):
        b.set(bx0 + bw, y, lz, 'ladder', {'facing': 'east', 'waterlogged': 'false'})
    for y in range(3, yr + 2):
        b.set(bx0 + bw, y, lz - 1, 'iron_bars'); b.set(bx0 + bw, y, lz + 1, 'iron_bars')
    for (x, z) in ((bx0 + 1, bz0 + 2), (bx0 + bw - 2, bz0 + 2), (bx0 + bw - 2, mz0 - 2)):
        if D.free(b, x, 1, z) and D.free(b, x, 1, z + 1):
            D.loot(b, x, 1, z, 'workshop', 'south')
    # container yard on the east side
    if yw >= 3:
        ox = bx0 + bw + 1
        for z in range(bz0, D_):
            for x in range(ox, W):
                b.set(x, 0, z, 'gray_concrete')
        cols = ['blue_terracotta', 'red_terracotta', 'cyan_terracotta', 'brown_terracotta', 'light_gray_terracotta']
        for z in range(bz0 + 2, D_ - 6, 8):
            D.container(b, ox + 1 if ox + 1 < W - 1 else ox, 1, z, 6, rng.choice(cols), along_x=False) if W - ox >= 3 else None
    meta = kit_meta((bx0, bz0, bw, bd), yr, 'smooth_stone')
    meta['keep'] = (bx0 + bw - 3, lz - 1, bx0 + bw - 1, lz + 1)
    for x in range(bx0 + 3, bx0 + bw - 3, 6):
        meta['reserved'] |= {(x, z) for z in range(bz0 + 3, bz0 + bd - 3)}
    jigsaw(b, bx0 + bw // 2, 0, 'minecraft:polished_andesite')
    return finish(b, v, NAMES['warehouse'], meta, clutter=1.0, solar=True)


# =================================================================== L. civic block
CIVIC_KINDS = ['library', 'school', 'clinic']


def civic(v=None):
    """Generic civic block (library, school or clinic shell): portico, flagpoles, symmetric facade."""
    v = v or Variant('civic')
    rng = v.rng('civic')
    kind = CIVIC_KINDS[(v.seed or 0) % 3] if v.seed is not None else 'library'
    h, F = 5, v.floors
    bx0, bz0 = 1, 7
    bw, bd = 28 + v.dw, 18 + v.dd // 2
    W, D_ = bw + 2, bz0 + bd + 2
    b = Build(W, 40, D_)
    sidewalk(b, W)
    for x in range(W):
        for z in range(3, bz0):
            b.set(x, 0, z, 'smooth_stone' if (x + z) % 2 else 'polished_andesite')

    def fac(side, u, L, k, f, corner):
        if corner or k == 0 or u % 4 == 0:
            return 'smooth_quartz'
        if k == 4:
            return 'smooth_sandstone'
        if u % 4 in (1, 2, 3) and k in (1, 2, 3):
            return 'glass'
        return 'white_terracotta'

    section(b, bx0, bz0, bw, bd, 0, F, h, fac, lambda x, z, f: 'polished_diorite' if f == 0 else 'oak_planks',
            roof_blk='smooth_stone', parapet=lambda s, u, L, c: 'smooth_quartz')
    cx = bx0 + bw // 2
    entrance(b, cx, bz0, 4, 'smooth_quartz', 'dark_oak_door')
    # portico: 4 columns, entablature, stepped pediment
    for x in (cx - 4, cx - 2, cx + 1, cx + 3):
        for y in range(1, h + 1):
            b.set(x, y, bz0 - 3, 'smooth_quartz')
    for x in range(cx - 5, cx + 5):
        for z in range(bz0 - 3, bz0):
            b.set(x, h + 1, z, 'smooth_quartz')
    for i in range(4):
        for x in range(cx - 5 + i, cx + 5 - i):
            edge = x in (cx - 5 + i, cx + 4 - i)
            b.set(x, h + 2 + i, bz0 - 3, 'smooth_quartz_stairs' if edge else 'smooth_quartz',
                  stair('east' if x < cx else 'west') if edge else None)
    for x in range(cx - 5, cx + 5):
        b.set(x, 0, bz0 - 4, 'smooth_quartz_stairs', stair('south'))
    accent = {'library': 'blue', 'school': 'green', 'clinic': 'red'}[kind]
    for x in (bx0 + 2, bx0 + bw - 3):
        for y in range(1, 7):
            b.set(x, y, 4, 'polished_blackstone_wall', D.WALLPOST)
        b.set(x, 7, 4, accent + '_banner', {'rotation': '8'})
    D.plaque(b, cx, 4, bz0 - 1, 'north', 'gray') if b.get(cx, 4, bz0 - 1) is None else None
    for (px, pz) in ((bx0 + 5, 5), (bx0 + bw - 8, 5)):
        for dx in range(3):
            b.set(px + dx, 0, pz, 'grass_block'); b.set(px + dx, 1, pz, rng.choice(['azalea', 'flowering_azalea']))
    cx0, cz0 = bx0 + bw // 2 - 3, bz0 + bd // 2 + 1
    reserve_access(b, bx0, bz0)
    core(b, cx0, cz0, h, F, 'white_terracotta', ladder_x=cx0 + 2)
    lobby_runner(b, cx, bz0 + 1, cz0 - 4, carpet=CF + ('blue_poke_wool_carpet' if kind == 'library' else 'gray_poke_wool_carpet'))
    for f in range(F):
        y = f * h + 1
        x0, x1, z0, z1 = bx0 + 1, bx0 + bw - 2, bz0 + 1, bz0 + bd - 2
        if kind == 'library':
            for z in range(z0 + 2, z1 - 1, 3):
                for x in list(range(x0 + 1, cx - 3)) + list(range(cx + 4, x1)):
                    if D.free(b, x, y, z, 2):
                        b.set(x, y, z, 'bookshelf'); b.set(x, y + 1, z, 'bookshelf')
            for (tx, tz) in ((cx - 2, z1 - 1), (cx + 2, z1 - 1)):
                if D.free(b, tx, y, tz) and D.free(b, tx, y, tz - 1):
                    D.table(b, tx, y, tz, 'oak'); D.chair(b, tx, y, tz - 1, 'south', 'oak')
                    D.floor_lamp(b, tx + 1, y, tz) if D.free(b, tx + 1, y, tz) else None
        elif kind == 'school':
            for x in range(x0 + 1, x1):
                if D.free(b, x, y + 1, z1) and D.free(b, x, y, z1):
                    b.set(x, y + 1, z1, 'black_concrete')
            for z in range(z0 + 2, z1 - 2, 2):
                for x in list(range(x0 + 1, cx - 3, 2)) + list(range(cx + 4, x1, 2)):
                    if D.free(b, x, y, z) and D.free(b, x, y, z - 1):
                        D.desk(b, x, y, z, 'north', color='green'); D.chair(b, x, y, z - 1, 'south', 'oak')
        else:
            for x in list(range(x0 + 1, cx - 3, 2)) + list(range(cx + 4, x1, 2)):
                if D.free(b, x, y, z1) and D.free(b, x, y, z1 - 1):
                    D.bed(b, x, y, z1, 'south', wood='birch', color='white', sheet='white')
            if D.free(b, x0 + 1, y, z0 + 2):
                D.healing_machine(b, x0 + 1, y, z0 + 2, 'east')
            for z in range(z0 + 3, z0 + 6):
                if D.free(b, x0, y, z, 2):
                    D.cabinetry(b, x0, y, z, 'east', 'white')
        for (px, pz) in ((x0, z0), (x1, z0)):
            if D.free(b, px, y, pz, 2):
                D.plant(b, px, y, pz, 'topiary')
        D.loot_in_corner(b, x0, z0 + 1, x1, z1, y, {'library': 'attic', 'school': 'sitting', 'clinic': 'potions'}[kind], 'chest')
    D.cornice(b, bx0, bz0, bw, bd, F * h, 'smooth_quartz_stairs')
    meta = kit_meta((bx0, bz0, bw, bd), F * h, 'smooth_stone')
    top_access(b, meta, 'white_terracotta', (F - 1) * h)
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish(b, v, NAMES['civic'], meta, clutter=0.6, solar=True, skylights=True)


# =================================================================== M. lot fillers
def _lot(v):
    W = 36 + min(0, v.dw)
    D_ = 36 + min(0, v.dd)
    b = Build(W, 20, D_)
    for x in range(W):
        for z in range(D_):
            b.set(x, 0, z, 'polished_andesite')
    return b, W, D_


def _lamp(b, x, z, y0=1):
    for y in (y0, y0 + 1, y0 + 2):
        b.set(x, y, z, 'polished_blackstone_wall', D.WALLPOST)
    b.set(x, y0 + 3, z, 'lantern', {'hanging': 'false', 'waterlogged': 'false'})


def _tree(b, x, z, kind='oak', y0=1, planter='grass_block'):
    b.set(x, y0 - 1, z, planter)
    log = {'oak': 'oak_log', 'birch': 'birch_log', 'cherry': 'cherry_log'}[kind]
    leaf = {'oak': 'oak_leaves', 'birch': 'birch_leaves', 'cherry': 'cherry_leaves'}[kind]
    for y in range(y0, y0 + 3):
        b.set(x, y, z, log, {'axis': 'y'})
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for y in (y0 + 2, y0 + 3):
                if abs(dx) + abs(dz) <= (3 if y == y0 + 2 else 2) and (dx, dz, y) != (0, 0, y0 + 2):
                    if b.inb(x + dx, y, z + dz) and b.get(x + dx, y, z + dz) is None:
                        b.set(x + dx, y, z + dz, leaf, D.LEAF)
    b.set(x, y0 + 4, z, leaf, D.LEAF)


def plaza_lot(v=None):
    """Paved square: ring paving, small fountain, tree planters, benches, lamps, kiosk."""
    v = v or Variant('plaza_lot')
    rng = v.rng('plaza')
    b, W, D_ = _lot(v)
    cx, cz = W // 2, D_ // 2
    for x in range(W):
        for z in range(D_):
            r = int(math.hypot(x - cx, z - cz))
            b.set(x, 0, z, 'smooth_stone' if r % 3 == 0 else 'polished_andesite')
            if min(x, z, W - 1 - x, D_ - 1 - z) == 0:
                b.set(x, 0, z, 'smooth_quartz')
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            r = math.hypot(x - cx, z - cz)
            if r < 3.5:
                b.set(x, 0, z, 'dark_prismarine'); b.set(x, 1, z, 'water', {'level': '0'})
            elif r < 4.5:
                b.set(x, 1, z, 'smooth_quartz')
    for y in (1, 2, 3):
        b.set(cx, y, cz, 'smooth_quartz')
    b.set(cx, 4, cz, 'sea_lantern')
    for (tx, tz) in ((5, 5), (W - 6, 5), (5, D_ - 6), (W - 6, D_ - 6)):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                b.set(tx + dx, 1, tz + dz, 'stone_bricks') if (dx, dz) != (0, 0) else None
        _tree(b, tx, tz, rng.choice(['oak', 'birch', 'cherry']), y0=2, planter='grass_block')
        b.set(tx, 1, tz, 'grass_block')
    for (bx, bz, f) in ((cx - 1, cz - 7, 'north'), (cx + 1, cz + 7, 'south'), (cx - 7, cz + 1, 'west'), (cx + 7, cz - 1, 'east')):
        D.bench(b, bx, 1, bz, f, 3)
    for (lx, lz) in ((cx - 6, cz - 6), (cx + 6, cz - 6), (cx - 6, cz + 6), (cx + 6, cz + 6)):
        _lamp(b, lx, lz)
    for (bx, bz) in ((cx - 9, cz - 7), (cx + 9, cz + 7)):
        D.litter_bin(b, bx, 1, bz)
    # kiosk with awning
    kx, kz = W - 8, D_ - 9
    for x in range(kx, kx + 4):
        for z in range(kz, kz + 3):
            edge = x in (kx, kx + 3) or z in (kz, kz + 2)
            for y in (1, 2):
                b.set(x, y, z, 'white_terracotta' if edge else 'air')
            b.set(x, 3, z, 'smooth_quartz_slab', slab('bottom'))
    for x in range(kx, kx + 4):
        b.set(x, 2, kz - 1, 'red_wool' if x % 2 else 'white_wool')
        b.set(x, 1, kz, 'glass') if x in (kx + 1, kx + 2) else None
    for x in range(1, W - 1, 4):
        D.plant(b, x, 1, 1, 'pothos') if x % 8 == 1 else None
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish_lot(b, v, NAMES['plaza_lot'])


def park_lot(v=None):
    """Pocket park: loop path, pond, trees, flower beds, benches, lamps, sandpit."""
    v = v or Variant('park_lot')
    rng = v.rng('park')
    b, W, D_ = _lot(v)
    cx, cz = W // 2, D_ // 2
    for x in range(W):
        for z in range(D_):
            r = math.hypot((x - cx) / (W / 2 - 4), (z - cz) / (D_ / 2 - 4))
            b.set(x, 0, z, 'dirt_path' if 0.78 < r < 0.95 or (abs(x - cx) <= 1 and z < D_ // 3) else 'grass_block')
    for x in range(W):                                     # hedge border with a gate gap
        for z in (0, D_ - 1):
            if abs(x - cx) > 1:
                b.set(x, 1, z, 'azalea_leaves', D.LEAF)
    for z in range(D_):
        for x in (0, W - 1):
            b.set(x, 1, z, 'azalea_leaves', D.LEAF)
    px, pz = cx + 3, cz + 2                                # pond
    for x in range(px - 5, px + 6):
        for z in range(pz - 4, pz + 5):
            r = math.hypot((x - px) / 5, (z - pz) / 4)
            if r < 0.8:
                b.set(x, 0, z, 'water', {'level': '0'})
                if rng.random() < 0.1:
                    b.set(x, 1, z, 'lily_pad')
            elif r < 1.05:
                b.set(x, 0, z, 'stone_bricks' if rng.random() < 0.5 else 'mossy_stone_bricks')
    for (tx, tz, k) in ((5, 6, 'oak'), (W - 6, 6, 'birch'), (5, D_ - 7, 'cherry'), (W - 7, D_ - 6, 'oak'), (cx - 8, cz, 'birch')):
        _tree(b, tx, tz, k)
    for (fx, fz) in ((cx - 10, cz - 8), (cx + 7, cz - 9)):
        for dx in range(3):
            for dz in range(3):
                b.set(fx + dx, 1, fz + dz, rng.choice(['poppy', 'dandelion', 'oxeye_daisy', 'cornflower', 'allium', 'azure_bluet']))
    sx, sz = 4, cz + 4                                     # sandpit with a little slide
    for x in range(sx, sx + 5):
        for z in range(sz, sz + 5):
            b.set(x, 0, z, 'oak_planks' if x in (sx, sx + 4) or z in (sz, sz + 4) else 'sand')
    for i in range(3):
        b.set(sx + 1, 1 + i, sz + 1 + i, 'quartz_stairs', stair('south'))
    for (bx, bz, f) in ((cx - 2, 6, 'south'), (cx + 2, D_ - 7, 'north')):
        D.bench(b, bx, 1, bz, f, 3)
    for (lx, lz) in ((cx - 3, 4), (cx + 3, 4), (4, cz), (W - 5, cz)):
        _lamp(b, lx, lz)
    D.litter_bin(b, cx + 3, 1, 5)
    jigsaw(b, cx, 0, 'minecraft:dirt_path')
    return finish_lot(b, v, NAMES['park_lot'])


def promenade_lot(v=None):
    """Waterfront filler: street-side paving and trees, boardwalk and railing on the
    sea edge (south), benches facing the water, mooring posts, kiosk, viewer."""
    v = v or Variant('promenade_lot')
    rng = v.rng('promenade')
    b, W, D_ = _lot(v)
    bw0 = D_ - 9                                          # boardwalk starts here
    for x in range(W):
        for z in range(D_):
            if z >= bw0:
                b.set(x, 0, z, 'spruce_planks' if z < D_ - 1 else 'stone_bricks')
            else:
                b.set(x, 0, z, 'smooth_stone' if (x // 3 + z // 3) % 2 else 'polished_andesite')
    for x in range(W):                                    # railing on the sea edge
        b.set(x, 1, D_ - 1, 'spruce_fence')
    for x in range(2, W - 2, 6):
        _lamp(b, x, D_ - 2)
        if x + 3 < W - 1:
            b.set(x + 3, 1, D_ - 2, 'andesite_wall', D.WALLPOST)     # mooring post
    for x in range(4, W - 4, 6):
        D.bench(b, x, 1, D_ - 4, 'south', 2)
    for x in range(3, W - 3, 8):
        _tree(b, x, bw0 - 4, rng.choice(['oak', 'birch']))
        for z in range(bw0 - 2, bw0):
            b.set(x, 0, z, 'smooth_quartz')
    b.set(W - 4, 1, D_ - 3, 'iron_bars'); b.set(W - 4, 2, D_ - 3, 'iron_block')          # coin viewer
    b.set(6, 2, D_ - 1, 'red_wool'); b.set(7, 2, D_ - 1, 'white_wool')                  # life buoy on the rail
    kx, kz = W // 2 - 2, bw0 - 6                         # ice-cream kiosk
    for x in range(kx, kx + 4):
        for z in range(kz, kz + 3):
            edge = x in (kx, kx + 3) or z in (kz, kz + 2)
            for y in (1, 2):
                b.set(x, y, z, 'white_terracotta' if edge else 'air')
            b.set(x, 3, z, 'smooth_quartz_slab', slab('bottom'))
        b.set(x, 2, kz + 3, 'red_wool' if x % 2 else 'white_wool')
    b.set(kx + 1, 1, kz + 2, 'glass'); b.set(kx + 2, 1, kz + 2, 'glass')
    for x in range(W):
        if x % 5 == 0:
            b.set(x, 1, 1, 'andesite_wall', D.WALLPOST)
    jigsaw(b, W // 2, 0, 'minecraft:polished_andesite')
    return finish_lot(b, v, NAMES['promenade_lot'])


for _t in (PALETTES, ROLE_DEFAULTS, BASE_PLOT, ROOFS):
    _t['dept_mart'] = _t['dept']
for _sc in SCHEMES.values():
    _sc['dept_mart'] = _sc['dept']
FLOORS['dept_mart'] = (7, 6, 10)
NAMES['dept_mart'] = 'celadon_department_mart'


BUILDERS = {'office': office_tower, 'galactic': galactic_hq, 'broadcast': broadcast_tower,
            'apartments': apartments, 'dept': department_store, 'dept_mart': dept_mart,
            'shopflat': shopflat, 'cafe': cafe, 'small_office': small_office, 'townhouses': townhouses,
            'hotel': hotel, 'warehouse': warehouse, 'civic': civic,
            'plaza_lot': plaza_lot, 'park_lot': park_lot, 'promenade_lot': promenade_lot}
VARIANTS = list(BUILDERS.values())


# =================================================================== P. route gatehouse
def gatehouse(v=None):
    """Small route gatehouse (games' gate buildings), placed beside the road with its
    door facing it: 1-2 floors, hipped roof, guard counter, bench, plants."""
    v = v or Variant('gatehouse')
    rng = v.rng('gatehouse')
    h, F = 4, v.floors
    bx0, bz0 = 1, 3
    bw, bd = 13 + v.dw // 2, 9 + v.dd // 2
    W, D_ = bw + 2, bz0 + bd + 1
    b = Build(W, 24, D_)
    sidewalk(b, W)

    def fac(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'smooth_quartz'
        if side == 'N' and u in (1, L - 2):
            return 'smooth_quartz'
        if k == 3:
            return 'smooth_sandstone'
        if side == 'N' and k in (1, 2):
            return 'glass'
        if k in (1, 2) and u % 3 == 1:
            return 'glass'
        return 'white_terracotta'

    section(b, bx0, bz0, bw, bd, 0, F, h, fac, lambda x, z, f: 'polished_diorite' if f == 0 else 'spruce_planks',
            light_step=4, roof_blk='spruce_planks')
    cx = bx0 + bw // 2
    door(b, cx - 1, 1, bz0, 'birch_door', 'north', 'left')
    door(b, cx, 1, bz0, 'birch_door', 'north', 'right')
    for x in range(cx - 2, cx + 2):
        b.set(x, 4, bz0 - 1, 'smooth_quartz_slab', slab('bottom'))
    b.set(cx - 1, 3, bz0 - 1, 'red_terracotta'); b.set(cx, 3, bz0 - 1, 'red_terracotta')   # small sign band
    D.plaque(b, cx + 2, 3, bz0 - 1, 'north', 'gray')
    if F > 1:
        D.stair_z(b, bx0 + bw - 3, bz0 + 1, h, F)
    # guard counter with a monitor, chair behind it
    cz = bz0 + bd - 3
    for x in range(bx0 + 2, bx0 + 6):
        if D.free(b, x, 1, cz):
            D.cabinetry(b, x, 1, cz, 'north', 'white')
    D.monitor(b, bx0 + 3, 2, cz, 'south') if b.get(bx0 + 3, 1, cz) else None
    if D.free(b, bx0 + 3, 1, cz + 1):
        D.chair(b, bx0 + 3, 1, cz + 1, 'north', 'black')
    if D.free(b, bx0 + 1, 1, cz + 1) and D.free(b, bx0 + 2, 1, cz + 1):
        D.loot(b, bx0 + 1, 1, cz + 1, 'sitting', 'east')
    # bench along the west wall, plants in the front corners, a runner from the door
    if all(D.free(b, bx0 + 1, 1, bz0 + 2 + i) for i in range(3)):
        D.bench(b, bx0 + 1, 1, bz0 + 4, 'east', 3)
    for (px, pz) in ((bx0 + 1, bz0 + 1), (bx0 + bw - 2 if F == 1 else bx0 + bw - 4, bz0 + 1)):
        if D.free(b, px, 1, pz, 2):
            D.plant(b, px, 1, pz, 'topiary')
    for z in range(bz0 + 1, cz - 1):
        for x in (cx - 1, cx):
            if D.free(b, x, 1, z):
                b.set(x, 1, z, CF + 'red_poke_wool_carpet')
    if F > 1:
        y = h + 1
        if D.free(b, bx0 + 2, y, bz0 + 2) and D.free(b, bx0 + 3, y, bz0 + 2):
            D.sofa(b, bx0 + 3, y, bz0 + 2, 'south', 'gray', 2)
            D.table(b, bx0 + 2, y, bz0 + 4) if D.free(b, bx0 + 2, y, bz0 + 4) else None
        if D.free(b, bx0 + 2, y, bz0 + bd - 2, 2):
            D.plant(b, bx0 + 2, y, bz0 + bd - 2, 'pothos')
    # hipped roof
    top = F * h
    x0, z0, x1, z1 = bx0 - 1, bz0 - 1, bx0 + bw, bz0 + bd
    i = 0
    while x0 + i <= x1 - i and z0 + i <= z1 - i:
        y = top + i
        for x in range(x0 + i, x1 - i + 1):
            for z in range(z0 + i, z1 - i + 1):
                edge_n, edge_s = z == z0 + i, z == z1 - i
                edge_w, edge_e = x == x0 + i, x == x1 - i
                if not (edge_n or edge_s or edge_w or edge_e):
                    if b.get(x, y, z) is None:
                        b.set(x, y, z, 'air')
                    continue
                if (x1 - x0 - 2 * i) <= 1 or (z1 - z0 - 2 * i) <= 1:
                    b.set(x, y, z, 'deepslate_tile_slab', slab('bottom'))
                    continue
                f = 'south' if edge_n else 'north' if edge_s else 'east' if edge_w else 'west'
                b.set(x, y, z, 'deepslate_tile_stairs', stair(f))
        i += 1
    jigsaw(b, cx, 0, 'minecraft:polished_andesite')
    return finish_lot(b, v, NAMES['gatehouse'])


PALETTES['gatehouse'] = {
    'glass': {k: roles_to_swaps(NEW_ROLES, {'glass': g_}) for k, g_ in GLASS_SETS.items()},
    'cladding': {k: roles_to_swaps(NEW_ROLES, r) for k, r in CLAD_SETS.items()},
    'accent': {k: roles_to_swaps(NEW_ROLES, {'accent': a, 'awning': w}) for k, (a, w) in ACC_SETS.items()},
}
for _sc in ('cool', 'warm'):
    SCHEMES[_sc]['gatehouse'] = SCHEMES[_sc]['shopflat']
SCHEMES['neutral']['gatehouse'] = SCHEMES['neutral']['shopflat']
ROLE_DEFAULTS['gatehouse'] = dict(NEW_ROLES)
BASE_PLOT['gatehouse'] = (15, 13)
FLOORS['gatehouse'] = (1, 1, 2)
ROOFS['gatehouse'] = ['default']
NAMES['gatehouse'] = 'kit_gatehouse'
BUILDERS['gatehouse'] = gatehouse
VARIANTS = list(BUILDERS.values())


# =================================================================== Q-S. detached house, barn, shed (suburb / rural)
def gable(b, x0, x1, z0, z1, top, along='x', fill_ends=None):
    """Gable roof over x0..x1 / z0..z1 (inclusive, eaves included); ridge along `along`."""
    if along == 'x':
        lo, hi = z0, z1
    else:
        lo, hi = x0, x1
    i = 0
    while lo + i <= hi - i:
        y = top + i
        a, c_ = lo + i, hi - i
        rng_ = range(x0, x1 + 1) if along == 'x' else range(z0, z1 + 1)
        for t in rng_:
            for v_, f in ((a, 'south' if along == 'x' else 'east'), (c_, 'north' if along == 'x' else 'west')):
                x, z = (t, v_) if along == 'x' else (v_, t)
                if c_ - a <= 0:
                    b.set(x, y, z, 'deepslate_tile_slab', slab('bottom'))
                else:
                    b.set(x, y, z, 'deepslate_tile_stairs', stair(f))
            for v_ in range(a + 1, c_):
                x, z = (t, v_) if along == 'x' else (v_, t)
                end = (t in (rng_.start, rng_.stop - 1))
                if end and fill_ends:
                    b.set(x, y, z, fill_ends)
                elif b.get(x, y, z) is None:
                    b.set(x, y, z, 'air')
        i += 1
    return top + i


def house(v=None):
    """Detached family house: 1-2 floors, gable roof, chimney, front garden with a
    hedge and path, fenced back yard."""
    v = v or Variant('house')
    rng = v.rng('house')
    h = 4
    hw, hd = 9 + v.dw // 2, 8 + v.dd // 2
    F = v.floors if hd >= 8 else 1
    bx0, bz0 = 3, 5
    W, D_ = hw + 6, bz0 + hd + 7
    b = Build(W, 30, D_)
    for x in range(W):
        for z in range(bz0):
            b.set(x, 0, z, 'grass_block')

    def fac(side, u, L, k, f, corner):
        if corner or k == 0:
            return 'smooth_quartz'
        if k in (1, 2) and u % 3 == 1 and not (side == 'N' and u == L // 2):
            return 'glass'
        return 'white_terracotta'

    section(b, bx0, bz0, hw, hd, 0, F, h, fac, lambda x, z, f: 'oak_planks' if f else 'spruce_planks',
            light_step=4, roof_blk='spruce_planks')
    cx = bx0 + hw // 2
    D.doors(b, cx, 1, bz0, rng.choice(['oak_door', 'spruce_door', 'birch_door', 'dark_oak_door', 'cherry_door']), 'north')
    b.set(cx, 0, bz0 - 1, 'smooth_quartz_slab', slab('top'))
    for z in range(1, bz0 - 1):
        b.set(cx, 0, z, 'dirt_path')
    for x in range(W):                                       # front hedge with a gap at the path
        if abs(x - cx) > 1:
            b.set(x, 1, 1, 'azalea_leaves', D.LEAF)
    for x in range(bx0, bx0 + hw):
        if abs(x - cx) > 1 and rng.random() < 0.6:
            b.set(x, 1, bz0 - 2, rng.choice(['poppy', 'oxeye_daisy', 'allium', 'cornflower', 'azure_bluet']))
    b.set(cx + 1, 1, bz0 + 1, 'brown_carpet')
    if F > 1:
        D.stair_z(b, bx0 + 1, bz0 + 1, h, F)
    for f in range(F):
        D.open_flat(b, bx0 + (3 if F > 1 else 1), bz0 + 1, bx0 + hw - 2, bz0 + hd - 2, f * h + 1, rng)
    top = gable(b, bx0 - 1, bx0 + hw, bz0 - 1, bz0 + hd, F * h, 'x', fill_ends='white_terracotta')
    for y in range(F * h + 1, top + 2):
        b.set(bx0 + hw - 2, y, bz0 + hd - 2, 'bricks')
    yard(b, 0, bz0 + hd, W - 1, D_ - 1, rng, gate_x=cx)
    D.doors(b, cx, 1, bz0 + hd - 1, 'spruce_door', 'south')
    jigsaw(b, cx, 0, 'minecraft:dirt_path')
    return finish_lot(b, v, NAMES['house'])


def barn(v=None):
    """Timber barn: tall single storey, big front opening, hay, stalls, loft, gable roof."""
    v = v or Variant('barn')
    rng = v.rng('barn')
    hgt = 7
    bw, bd = 11 + v.dw // 2, 15 + v.dd // 2
    bx0, bz0 = 2, 3
    W, D_ = bw + 4, bz0 + bd + 2
    b = Build(W, 30, D_)
    for x in range(W):
        for z in range(bz0):
            b.set(x, 0, z, 'gravel' if (x + z) % 3 else 'coarse_dirt')

    def fac(side, u, L, k, f, corner):
        if corner or k == 0 or u % 4 == 0:
            return 'smooth_quartz'
        if k == 5 and u % 4 == 2:
            return 'glass'
        return 'smooth_sandstone'

    section(b, bx0, bz0, bw, bd, 0, 1, hgt, fac, 'coarse_dirt', light_step=5, roof_blk=None)
    cx = bx0 + bw // 2
    for x in range(cx - 1, cx + 2):                          # big doorway
        for k in range(1, 5):
            b.set(x, k, bz0, 'air')
    for z in range(bz0 + 3, bz0 + bd - 5, 3):                 # stalls
        for x in (bx0 + 1, bx0 + 2, bx0 + bw - 3, bx0 + bw - 2):
            b.set(x, 1, z, 'spruce_fence')
    for x in (bx0 + 1, bx0 + bw - 2):
        for z in range(bz0 + 4, bz0 + bd - 5, 3):
            b.set(x, 1, z, 'hay_block')
    lz = bz0 + bd - 5                                         # loft at the back with a ladder
    for x in range(bx0 + 1, bx0 + bw - 1):
        for z in range(lz, bz0 + bd - 1):
            b.set(x, 4, z, 'spruce_planks')
            if rng.random() < 0.3 and z > lz:
                b.set(x, 5, z, 'hay_block')
    for y in range(1, 6):
        b.set(bx0 + 1, y, bz0 + bd - 2, 'ladder', {'facing': 'north', 'waterlogged': 'false'})
    D.loot(b, cx - 2, 1, bz0 + bd - 2, 'garden', 'north', 'barrel')
    D.loot(b, cx + 2, 1, bz0 + bd - 2, 'garden', 'north', 'barrel')
    b.set(cx, 1, bz0 + bd - 3, 'composter')
    gable(b, bx0 - 1, bx0 + bw, bz0 - 1, bz0 + bd, hgt, 'z', fill_ends='smooth_sandstone')
    jigsaw(b, cx, 0, 'minecraft:gravel')
    return finish_lot(b, v, NAMES['barn'])


def shed(v=None):
    """Garden / farm shed: 5 x 5, lean-to roof, door, a loot barrel and a composter."""
    v = v or Variant('shed')
    b = Build(7, 10, 8)
    bx0, bz0 = 1, 2
    for x in range(7):
        for z in range(2):
            b.set(x, 0, z, 'coarse_dirt')

    def fac(side, u, L, k, f, corner):
        if corner:
            return 'smooth_quartz'
        if side == 'E' and k == 2 and u == 2:
            return 'glass'
        return 'smooth_sandstone'

    section(b, bx0, bz0, 5, 5, 0, 1, 4, fac, 'spruce_planks', light_blk='sea_lantern',
            light_step=9, roof_blk=None)
    b.set(bx0 + 2, 3, bz0 + 2, 'sea_lantern')
    for x in range(bx0 - 1, bx0 + 6):
        for i, z in enumerate(range(bz0 - 1, bz0 + 6)):
            b.set(x, 4 + (1 if i > 3 else 0), z, 'deepslate_tile_slab', slab('bottom'))
    door(b, bx0 + 2, 1, bz0, 'spruce_door', 'north', 'left')
    D.loot(b, bx0 + 1, 1, bz0 + 3, 'garden', 'east', 'barrel')
    b.set(bx0 + 3, 1, bz0 + 3, 'composter')
    jigsaw(b, bx0 + 2, 0, 'minecraft:coarse_dirt')
    return finish_lot(b, v, NAMES['shed'])


for _b, _plot, _fl in (('house', (15, 20), (2, 1, 2)), ('barn', (15, 20), (1, 1, 1)), ('shed', (7, 8), (1, 1, 1))):
    PALETTES[_b] = {
        'glass': {k: roles_to_swaps(NEW_ROLES, {'glass': g_}) for k, g_ in GLASS_SETS.items()},
        'cladding': {k: roles_to_swaps(NEW_ROLES, r) for k, r in CLAD_SETS.items()},
        'accent': {k: roles_to_swaps(NEW_ROLES, {'accent': a, 'awning': w}) for k, (a, w) in ACC_SETS.items()},
    }
    for _sc in ('cool', 'warm'):
        SCHEMES[_sc][_b] = SCHEMES[_sc]['townhouses']
    SCHEMES['neutral'][_b] = SCHEMES['neutral']['townhouses']
    ROLE_DEFAULTS[_b] = dict(NEW_ROLES)
    BASE_PLOT[_b] = _plot
    FLOORS[_b] = _fl
    ROOFS[_b] = ['default']
    NAMES[_b] = 'kit_' + _b
BUILDERS.update({'house': house, 'barn': barn, 'shed': shed})
VARIANTS = list(BUILDERS.values())


def build_variant(v):
    return BUILDERS[v.base](v)


def settings_dict():
    return {'max_y': MAX_Y, 'base_plot': BASE_PLOT,
            'floors': {k: {'default': a, 'min': lo, 'max': hi} for k, (a, lo, hi) in FLOORS.items()},
            'footprint_delta': [-4, 4], 'roofs': ROOFS,
            'palettes': PALETTES, 'schemes': SCHEMES, 'mirror': [False, True],
            'role_defaults': ROLE_DEFAULTS, 'city_palettes': 'Variant(palette="city:<name>") reads '
            'prototypes/city-layouts/<name>.json style.palette and maps its roles (wall, wall2, trim, roof, glass, '
            'accent, awning, paving) onto role_defaults; bright blocks are refused for structural roles',
            'templates': NAMES,
            'seeding': "random.Random('<base>/<seed>') draws dw, dd, floors, roof, glass, cladding, "
                       "accent, mirror in that order; palette choices come only from the given scheme"}


if __name__ == '__main__':
    import json
    for fn in VARIANTS:
        b, name = fn()
        path, n, p = b.save(name + '.nbt')
        if b.entities:
            print('   entities:', len(b.entities))
        print('%-28s size=%s blocks=%d palette=%d -> %s' % (name, b.size, n, p, path))
    # low variants of the original designs (for the lineup and in-game checks)
    for base, fl, name in (('office', 5, 'low_office_5f'), ('galactic', 3, 'low_galactic_3f'),
                           ('apartments', 3, 'low_apartments_3f'), ('dept', 3, 'low_dept_3f')):
        b, _ = BUILDERS[base](Variant(base, seed=1, floors=fl))
        path, n, p = b.save(name + '.nbt')
        print('%-28s size=%s blocks=%d palette=%d -> %s' % (name, b.size, n, p, path))
    with open(os.path.join(OUT, 'variant_settings.json'), 'w') as fh:
        json.dump(settings_dict(), fh, indent=1)
