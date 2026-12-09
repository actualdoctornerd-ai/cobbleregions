"""Street trees stand at the kerb, clear of the buildings, so their crowns are whole.

The builds had them on the sidewalk's inner edge: the buildings behind cut off half of each crown, and the lamp post in front
a little more. Each is moved to the kerb, between two lamp posts; one with no room there is taken out. The generator
(build_cities_dense.draw_street) now puts them there itself; this brings the packaged builds in line without rebuilding
them (a rebuild shuffles every building). Running it again does nothing.

    python prototypes/skyscrapers/move_street_trees.py [city ...]      then: ./gradlew packageCities
"""
import glob
import os
import sys

import nbt_io
from nbt_io import Int, List, TAG_INT

HERE = os.path.dirname(os.path.abspath(__file__))
SHIFTS = (6, -6, 5, -5, 4, -4, 7, -7, 3, -3)
NEAR = [(a, b) for a in (-1, 0, 1) for b in (-1, 0, 1)]


def fix(path):
    with open(path, 'rb') as fh:
        root = nbt_io.read_typed_bytes(fh.read())
    X, Y, Z = (int(v) for v in root['size'])
    pal = root['palette']
    names = [str(p['Name']).split(':')[1] for p in pal]
    at = {tuple(int(v) for v in b['pos']): b for b in root['blocks']}

    def name(x, y, z):
        b = at.get((x, y, z))
        return None if b is None else names[int(b['state'])]

    def put(x, y, z, state):
        at[(x, y, z)] = {'pos': List(TAG_INT, [Int(x), Int(y), Int(z)]), 'state': Int(state)}

    def free(x, y, z):
        return name(x, y, z) in (None, 'air')

    moved = removed = 0
    trunks = [p for p, b in at.items() if p[1] == 1 and names[int(b['state'])].endswith('_log')]
    for x, _, z in sorted(trunks):
        if not all((name(x, y, z) or '').endswith('_log') for y in (2, 3)) or name(x, 0, z) != 'grass_block':
            continue
        if not (name(x, 4, z) or '').endswith('_leaves') or not (name(x, 5, z) or '').endswith('_leaves'):
            continue
        # a street tree: a lamp post right beside it, toward the road
        toward = next(((a, b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))
                       if name(x + a, 1, z + b) == 'polished_blackstone_wall' and name(x + 2 * a, 0, z + 2 * b) in ('gray_concrete', 'white_concrete')), None)
        if toward is None:
            continue
        a, b = toward
        log, leaf, grass = (int(at[(x, y, z)]['state']) for y in (1, 4, 0))
        pave = at.get((x + b, 0, z + a)) or at.get((x - b, 0, z - a))
        for dx, dz in NEAR:
            for y in (3, 4, 5):
                q = at.get((x + dx, y, z + dz))
                if q is not None and int(q['state']) == leaf:
                    del at[(x + dx, y, z + dz)]
        for y in (1, 2, 3):
            at.pop((x, y, z), None)
        put(x, 0, z, int(pave['state']))
        for s in SHIFTS:
            tx, tz = x + a + b * s, z + b + a * s
            if not (1 <= tx < X - 1 and 1 <= tz < Z - 1):
                continue
            if name(tx + a, 0, tz + b) not in ('gray_concrete', 'white_concrete') or name(tx, 0, tz) in ('gray_concrete', 'white_concrete', 'water', None):
                continue   # not at the kerb: a side street or a crossing here
            if all(free(tx, y, tz) for y in (1, 2)) and all(free(tx + dx, y, tz + dz) for dx, dz in NEAR for y in (3, 4, 5)):
                put(tx, 0, tz, grass)
                for y in (1, 2, 3):
                    put(tx, y, tz, log)
                for dx, dz in NEAR:
                    for y in (3, 4):
                        if (dx, dz, y) != (0, 0, 3):
                            put(tx + dx, y, tz + dz, leaf)
                put(tx, 5, tz, leaf)
                moved += 1
                break
        else:
            removed += 1
    if moved or removed:
        root['blocks'] = List(nbt_io.TAG_COMPOUND, list(at.values()))
        nbt_io.write_file(path, root)
    return moved, removed


def main(argv):
    cities = os.path.join(HERE, 'cities')
    for p in sorted(glob.glob(os.path.join(cities, '*.nbt'))):
        if not argv or os.path.basename(p)[:-4] in argv:
            print('%-24s moved %d, taken out %d' % ((os.path.basename(p),) + fix(p)))


if __name__ == '__main__':
    main(sys.argv[1:])
