"""oblique.py tiles cx cz half out.png [title] [tilt] [vscale] : 2.5D view looking north from the south, from topmap tiles."""
import sys, os, glob
import numpy as np
from PIL import Image, ImageDraw, ImageFont
tiles, cx, cz, half, out = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]), sys.argv[5]
title = sys.argv[6] if len(sys.argv) > 6 else ''
tilt = float(sys.argv[7]) if len(sys.argv) > 7 else 0.55     # screen rows per block of depth
vs = float(sys.argv[8]) if len(sys.argv) > 8 else 1.0        # screen rows per block of height
x0, z0, x1, z1 = cx - half, cz - half, cx + half, cz + half
W, H = x1 - x0, z1 - z0
C = np.zeros((H, W), np.int32); Hh = np.full((H, W), 40, np.float32); D = np.zeros((H, W), np.float32)
for f in glob.glob(os.path.join(tiles, '*.npz')):
    rx, rz = map(int, os.path.basename(f)[:-4].split('.')); bx, bz = rx * 512, rz * 512
    ax0, az0, ax1, az1 = max(bx, x0), max(bz, z0), min(bx + 512, x1), min(bz + 512, z1)
    if ax0 >= ax1 or az0 >= az1: continue
    t = np.load(f); sl = (slice(az0 - bz, az1 - bz), slice(ax0 - bx, ax1 - bx)); dl = (slice(az0 - z0, az1 - z0), slice(ax0 - x0, ax1 - x0))
    h = t['h'][sl]; ok = h > -999
    C[dl] = np.where(ok, t['c'][sl], C[dl]); Hh[dl] = np.where(ok, h, Hh[dl]); D[dl] = np.where(ok, t['d'][sl], 0)
rgb = np.stack([(C >> 16) & 255, (C >> 8) & 255, C & 255], -1).astype(np.float32)
wet = D > 0
gz, gx = np.gradient(Hh)
shade = np.where(wet, 1.0, 1.0 + np.clip(-(gx * 0.6 + gz) * 0.10, -0.45, 0.3))
dep = np.clip(D / 25.0, 0, 1)[..., None]
water = rgb * 0.3 * (1 - dep) + (np.array([90, 170, 220]) * (1 - dep) + np.array([25, 65, 135]) * dep) * (1 - 0.3 * (1 - dep))
top = np.where(wet[..., None], water, rgb * shade[..., None])
side = top * 0.62
hmin = Hh.min()
S = 2   # output pixels per block horizontally
ys = (np.arange(H)[:, None] * tilt - (Hh - hmin) * vs)       # screen row of each column's top (in block units)
ymin, ymax = ys.min(), ys.max() + 40
OH = int((ymax - ymin) * S) + 4
img = np.zeros((OH, W * S, 3), np.float32); img[:] = (200, 225, 245)
TH = int(np.ceil(tilt * S)) + 1
for z in range(H):                                            # back (north) to front (south)
    yt = ((ys[z] - ymin) * S).astype(int)
    nxt = ((ys[z + 1] - ymin) * S).astype(int) if z + 1 < H else yt + int(tilt * S) + 1
    bot = np.maximum(yt + max(1, int(tilt * S)), (( (z + 1) * tilt - (Hh[z] - hmin) * vs + (Hh[z] - Hh[min(z+1,H-1)]).clip(0) * vs - ymin) * S).astype(int))
    for x in range(W):
        a, b = yt[x], max(bot[x], yt[x] + 1)
        img[a:a + TH, x * S:(x + 1) * S] = top[z, x]
        if b > a + TH: img[a + TH:b, x * S:(x + 1) * S] = side[z, x]
im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
if title:
    d = ImageDraw.Draw(im)
    f = ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', 30) if os.path.exists('C:/Windows/Fonts/segoeuib.ttf') else None
    d.text((16, 10), title, font=f, fill=(255, 255, 255), stroke_width=4, stroke_fill=(20, 20, 30))
im.save(out); print(out, im.size)
