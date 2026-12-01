"""Checks for the set-piece templates: block ids exist in 1.21.1 / the pack, height cap, water stays
put (every water cell's side and bottom neighbours are water or solid), and every waterlogged
block has real water next to it.

  python validate_setpieces.py
"""
import glob
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'skyscrapers'))
from nbt_io import read_file  # noqa: E402
from validate import known_ids, id_ok  # noqa: E402

CAP = 80
PREVIEW_ONLY = ('chimney_cable_demo', 'sunyshore_walk_demo')
NOT_SOLID = ('air', 'water', 'fence', 'pane', 'bars', 'chain', 'lantern', 'torch', 'carpet', 'ladder', 'trapdoor',
             'door', 'rod', 'detector', 'leaves', 'campfire', 'wall')


def main():
    vanilla, modded = known_ids()
    bad = 0
    for path in sorted(glob.glob(os.path.join(HERE, '*.nbt'))):
        name = os.path.basename(path)[:-4]
        root = read_file(path)
        pal = root['palette']
        cells = {}
        for blk in root['blocks']:
            p = pal[blk['state']]
            cells[tuple(blk['pos'])] = (p['Name'], p.get('Properties', {}))
        X, Y, Z = root['size']
        msgs = []
        ids = {n for n, _ in cells.values()}
        unknown = sorted(i for i in ids if not id_ok(i, vanilla, modded))
        if unknown:
            msgs.append('unknown ids: %s' % unknown)
        if Y > CAP and name not in PREVIEW_ONLY:
            msgs.append('height %d over cap %d' % (Y, CAP))

        def wet(c):
            v = cells.get(c)
            return v is not None and (v[0] == 'minecraft:water' or v[1].get('waterlogged') == 'true')

        def holds(c):
            v = cells.get(c)
            if v is None:
                return False          # outside the template or not set: the world decides -> treat as a leak
            n = v[0].split(':')[1]
            if wet(c):
                return True
            if n.endswith('_slab') and v[1].get('type') in ('double',):
                return True
            if n.endswith('_stairs') or n.endswith('_slab'):
                return False          # partial blocks do not stop flowing water from the side? they do; be strict
            return not any(t in n for t in NOT_SOLID)

        water = [c for c, v in cells.items() if v[0] == 'minecraft:water']
        leaks = []
        for (x, y, z) in water:
            for d in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, -1, 0)):
                n = (x + d[0], y + d[1], z + d[2])
                if not holds(n):
                    leaks.append(((x, y, z), n, cells.get(n, ('unset',))[0]))
        if leaks:
            msgs.append('%d water leaks, e.g. %s' % (len(leaks), leaks[:4]))
        dry = []
        for c, (n, p) in cells.items():
            if p.get('waterlogged') == 'true':
                x, y, z = c
                if not any(cells.get(m, ('',))[0] == 'minecraft:water'
                           for m in ((x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1), (x, y + 1, z))):
                    dry.append(c)
        if dry:
            msgs.append('%d waterlogged blocks without water beside/above, e.g. %s' % (len(dry), dry[:4]))
        print('%-28s %3dx%3dx%3d  water %4d  %s' % (name, X, Z, Y, len(water), 'OK' if not msgs else '; '.join(msgs)))
        bad += bool(msgs)
    return bad


if __name__ == '__main__':
    sys.exit(main())
