"""Shared kit for the Cobble Regions set-piece prototypes (design preview only; nothing here is wired
into worldgen).  A trimmed copy of prototypes/skyscrapers/gen_skyscrapers.Build that writes into
this folder and also fixes fence / wall / pane / bar connections, plus shape helpers.

Coordinates: x = east, y = up, z = south; template front = north (z = 0).
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'skyscrapers'))

from nbt_io import Byte, Double, Int, List, TAG_COMPOUND, TAG_DOUBLE, write_file  # noqa: E402

DATA_VERSION = 3955          # 1.21.1
M = 'minecraft:'

DIRS = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}

# blocks that never count as a solid neighbour for fence / wall / pane connections
NON_SOLID = ('air', 'stairs', 'slab', 'carpet', 'ladder', 'door', 'torch', 'lantern', 'end_rod', 'lightning_rod',
             'potted_', 'button', 'lever', 'trapdoor', 'banner', 'sign', 'flower', 'leaves', 'grass', 'fern',
             'chain', 'water', 'daylight_detector', 'campfire', 'bell', 'rail', 'scaffolding')


def stair(facing, half='bottom', water=False):
    return {'facing': facing, 'half': half, 'shape': 'straight', 'waterlogged': 'true' if water else 'false'}


def slab(kind='bottom', water=False):
    return {'type': kind, 'waterlogged': 'true' if water else 'false'}


def disc(r):
    """Integer offsets (dx, dz) inside a circle of radius r centred on a block."""
    n = int(math.ceil(r))
    return [(dx, dz) for dx in range(-n, n + 1) for dz in range(-n, n + 1) if dx * dx + dz * dz <= r * r + 1e-6]


def ring(r, t=1.0):
    inner = set(disc(r - t))
    return [c for c in disc(r) if c not in inner]


class Build:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.b = {}

    def set(self, x, y, z, name, props=None, nbt=None):
        sx, sy, sz = self.size
        if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz):
            raise ValueError('out of bounds %r in %r' % ((x, y, z), self.size))
        if ':' not in name:
            name = M + name
        self.b[(x, y, z)] = (name, dict(props or {}), nbt)

    def clear(self, x, y, z):
        self.b.pop((x, y, z), None)

    def entity(self, x, y, z, nbt):
        """An entity standing in block (x, y, z), e.g. {'id': 'minecraft:villager'}; saved with the template."""
        self.__dict__.setdefault('entities', []).append(((x, y, z), nbt))

    def air(self, x, y, z):
        self.set(x, y, z, 'air')

    def fill_air(self, y0=1, y1=None):
        """Explicit air in every unset cell of the box from y0 up, so a placed template clears
        trees / terrain inside its volume instead of leaving them in rooms and pools."""
        sx, sy, sz = self.size
        top = max(p[1] for p in self.b) if y1 is None else y1
        for x in range(sx):
            for z in range(sz):
                for y in range(y0, top + 1):
                    if (x, y, z) not in self.b:
                        self.b[(x, y, z)] = (M + 'air', {}, None)

    def get(self, x, y, z):
        v = self.b.get((x, y, z))
        return v[0] if v else None

    def fill(self, x0, y0, z0, x1, y1, z1, name, props=None):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, name, props)

    def paste(self, other, ox, oy, oz, rot=0):
        """Copy another Build in (rot = quarter turns clockwise seen from above)."""
        X, _, Z = other.size
        for (x, y, z), (n, p, nbt) in other.b.items():
            p = dict(p)
            w, d = X, Z
            for _ in range(rot):
                x, z = d - 1 - z, x
                w, d = d, w
                p = _rot_props(p)
            self.set(ox + x, oy + y, oz + z, n, p, nbt)

    # -------------------------------------------------------------- output
    def _solid(self, n):
        return n is not None and not any(h in n for h in NON_SOLID)

    def fix_connections(self):
        for (x, y, z), (n, p, nbt) in list(self.b.items()):
            pane = n.endswith('_pane') or n.endswith('iron_bars')
            fence = n.endswith('_fence')
            wall = n.endswith('_wall')
            if not (pane or fence or wall):
                continue
            for d, (dx, dz) in DIRS.items():
                nb = self.get(x + dx, y, z + dz)
                if pane:
                    ok = nb is not None and (nb.endswith('_pane') or nb.endswith('iron_bars') or 'glass' in nb
                                             or nb.endswith('_wall') or self._solid(nb))
                    p[d] = 'true' if ok else 'false'
                elif fence:
                    ok = nb is not None and (nb.endswith('_fence') or nb.endswith('_fence_gate') or self._solid(nb))
                    p[d] = 'true' if ok else 'false'
                else:
                    ok = nb is not None and (nb.endswith('_wall') or nb.endswith('_pane') or
                                             nb.endswith('iron_bars') or self._solid(nb))
                    p[d] = 'low' if ok else 'none'
            if wall:
                ab = self.get(x, y + 1, z)
                straight = (p['north'] != 'none' and p['south'] != 'none' and p['east'] == 'none' and p['west'] == 'none') or \
                           (p['east'] != 'none' and p['west'] != 'none' and p['north'] == 'none' and p['south'] == 'none')
                p['up'] = 'false' if straight and not (ab and ab != M + 'air') else 'true'
            p.setdefault('waterlogged', 'false')

    def save(self, path, keep_air=True):
        self.fix_connections()
        cells = [k for k, v in self.b.items() if keep_air or v[0] != M + 'air']
        top = max(p[1] for p in cells) + 1
        self.size = (self.size[0], top, self.size[2])
        palette, index, blocks = [], {}, []
        for pos in sorted(self.b, key=lambda p: (p[1], p[2], p[0])):
            n, p, nbt = self.b[pos]
            if pos[1] >= top:
                continue
            if n == M + 'air' and not keep_air:
                continue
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
            'entities': List(TAG_COMPOUND, [{'pos': List(TAG_DOUBLE, [Double(x + 0.5), Double(y), Double(z + 0.5)]),
                                             'blockPos': List(3, [Int(x), Int(y), Int(z)]), 'nbt': n}
                                            for (x, y, z), n in getattr(self, 'entities', [])]),
        }
        write_file(path, root)
        return path, len(blocks), len(palette)


_CW = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}


def _rot_props(p):
    """Rotate block-state properties a quarter turn clockwise."""
    q = dict(p)
    if 'facing' in p and p['facing'] in _CW:
        q['facing'] = _CW[p['facing']]
    if 'axis' in p and p['axis'] in ('x', 'z'):
        q['axis'] = 'z' if p['axis'] == 'x' else 'x'
    for d in ('north', 'east', 'south', 'west'):
        if d in p:
            q[_CW[d]] = p[d]
    return q
