"""Side cut: a vertical slice of a generated world's blocks along a line, as a PNG (one pixel per block, scaled up).

    python tools/worldmap/sidecut.py <world folder> x0 z0 x1 z1 ext y0 y1 out.png [scale] [title]

The slice runs from (x0, z0) to (x1, z1), `ext` blocks further at each end, from y0 to y1. Air is pale blue, water
blue; the two given points are marked with red ticks under the cut. Use it for bridge ends, road cuts, cave mouths and
shores: what the blocks are, not what the plan says.
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image, ImageDraw
from routeaudit import World
from seamap_lib import colour, AIR, WATERY


def main():
    a = sys.argv[1:]
    w = World(a[0]); x0, z0, x1, z1, ext, y0, y1 = map(int, a[1:8]); out = a[8]
    scale = int(a[9]) if len(a) > 9 else 4
    title = a[10] if len(a) > 10 else ''
    L = math.hypot(x1 - x0, z1 - z0) or 1
    ux, uz = (x1 - x0) / L, (z1 - z0) / L
    ts = list(range(-ext, int(round(L)) + ext + 1))
    H = y1 - y0 + 1
    img = np.zeros((H + 3, len(ts), 3), np.uint8)
    for i, t in enumerate(ts):
        x, z = round(x0 + ux * t), round(z0 + uz * t)
        for y in range(y0, y1 + 1):
            b = w.block(x, y, z)
            r = H - 1 - (y - y0)
            if b is None:
                img[r, i] = (40, 40, 40); continue
            n = b.split('|')[0]
            if n in AIR:
                img[r, i] = (205, 225, 245)
            elif n in WATERY:
                img[r, i] = (64, 96, 220)
            else:
                c = colour(n)
                img[r, i] = ((c >> 16) & 255, (c >> 8) & 255, c & 255)
        img[H:, i] = (255, 255, 255)
        if t in (0, int(round(L))):
            img[H:, i] = (220, 0, 0)
        elif t % 10 == 0:
            img[H + 1:, i] = (90, 90, 90)
    im = Image.fromarray(img).resize((len(ts) * scale, (H + 3) * scale), Image.NEAREST)
    if title:
        d = ImageDraw.Draw(im)
        d.text((4, 2), '%s  (%d,%d)->(%d,%d), y %d-%d' % (title, x0, z0, x1, z1, y0, y1), fill=(0, 0, 0))
    im.save(out)


if __name__ == '__main__':
    main()
