"""Copies the approved set-piece templates into the mod as data/cobbleregions/structure/setpieces/<name>.nbt.

  python package_setpieces.py

The rocket's template clears its whole 35 x 35 x 66 volume with explicit air (~80k entries). Placed on its levelled pad
only trees can stand there, so its air is kept up to AIR_CAP (taller than any tree) and dropped above: the same look,
a much smaller template. Every other template is copied unchanged.
"""
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'skyscrapers'))
from nbt_io import List, TAG_COMPOUND, read_typed_bytes, write_file  # noqa: E402

OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'data', 'cobbleregions', 'structure', 'setpieces')
PIECES = ['mossdeep_rocket_gantry', 'lavaridge_hot_spring', 'chimney_cable_base', 'chimney_cable_summit', 'chimney_cable_pylon',
          'chimney_cable_gondola', 'sunyshore_walk_straight', 'sunyshore_walk_corner', 'sunyshore_walk_stairs', 'olivine_glitter_lighthouse',
          'cinnabar_sulfur_spring']
AIR_CAP = {'mossdeep_rocket_gantry': 34}


def main():
    os.makedirs(OUT, exist_ok=True)
    for name in PIECES:
        src, dst = os.path.join(HERE, name + '.nbt'), os.path.join(OUT, name + '.nbt')
        if name not in AIR_CAP:
            shutil.copyfile(src, dst)
            print('%-28s copied' % name)
            continue
        with open(src, 'rb') as fh:
            root = read_typed_bytes(fh.read())
        pal = root['palette']
        air = {i for i, p in enumerate(pal) if p['Name'] == 'minecraft:air'}
        before = len(root['blocks'])
        root['blocks'] = List(TAG_COMPOUND, [b for b in root['blocks'] if not (b['state'] in air and b['pos'][1] > AIR_CAP[name])])
        write_file(dst, root)
        print('%-28s %d -> %d entries (air above y %d dropped)' % (name, before, len(root['blocks']), AIR_CAP[name]))


if __name__ == '__main__':
    main()
