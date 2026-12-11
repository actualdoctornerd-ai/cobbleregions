"""No carpet stands at a door: villagers lose their way over one.

Takes it out of the packaged builds, as move_street_trees.py does for the trees (a rebuild shuffles every building); new
builds do it as they are saved (Build.save). Running it again does nothing.

    python prototypes/skyscrapers/door_carpets.py [build ...]      then: ./gradlew packageCities
"""
import glob
import os
import sys

import nbt_io
from nbt_io import Int

HERE = os.path.dirname(os.path.abspath(__file__))
FACING = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
REACH = 2


def at_doors(doors):
    """The cells by doors, [(x, y, z, facing)], either side of them and a little to the left and right."""
    cells = set()
    for x, y, z, facing in doors:
        dx, dz = FACING[facing]
        for k in range(-REACH, REACH + 1):
            for s in (-1, 0, 1):
                cells |= {(x + dx * k + dz * s, v, z + dz * k + dx * s) for v in (y - 1, y, y + 1)}
    return cells


def fix(path):
    with open(path, 'rb') as fh:
        root = nbt_io.read_typed_bytes(fh.read())
    pal = root['palette']
    name = lambda b: str(pal[int(b['state'])]['Name'])
    doors = [(*(int(v) for v in b['pos']), str(pal[int(b['state'])]['Properties']['facing'])) for b in root['blocks']
             if name(b).endswith('_door') and str(pal[int(b['state'])]['Properties']['half']) == 'lower']
    by = at_doors(doors)
    carpet = lambda b: name(b).endswith('_carpet') and tuple(int(v) for v in b['pos']) in by
    gone = [b for b in root['blocks'] if carpet(b)]
    if gone:
        air = next((i for i, p in enumerate(pal) if p['Name'] == 'minecraft:air'), len(pal))
        if air == len(pal):
            pal.append({'Name': 'minecraft:air'})
        for b in gone:
            b['state'] = Int(air)
        nbt_io.write_file(path, root)
    return len(doors), len(gone)


def main(argv):
    for p in sorted(glob.glob(os.path.join(HERE, 'cities', '*.nbt')) + glob.glob(os.path.join(HERE, 'kit_*.nbt'))):
        b = os.path.splitext(os.path.basename(p))[0]
        if not argv or b in argv:
            print('%-24s %d doors, %d carpets taken out' % (b, *fix(p)))


if __name__ == '__main__':
    main(sys.argv[1:])
