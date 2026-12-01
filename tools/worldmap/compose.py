"""compose.py tiles x0 z0 x1 z1 places.json originX originZ cell out.png [labels]"""
import sys, os, glob, json
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
tiles, x0, z0, x1, z1 = sys.argv[1], *map(int, sys.argv[2:6])
places, ox, oz, cell, out = sys.argv[6], int(sys.argv[7]), int(sys.argv[8]), int(sys.argv[9]), sys.argv[10]
W, H = x1 - x0, z1 - z0
C = np.zeros((H, W), np.int32); Hh = np.full((H, W), 62, np.float32); D = np.zeros((H, W), np.float32); have = np.zeros((H, W), bool)
for f in glob.glob(os.path.join(tiles, '*.npz')):
    rx, rz = map(int, os.path.basename(f)[:-4].split('.'))
    bx, bz = rx * 512, rz * 512
    ax0, az0, ax1, az1 = max(bx, x0), max(bz, z0), min(bx + 512, x1), min(bz + 512, z1)
    if ax0 >= ax1 or az0 >= az1: continue
    t = np.load(f)
    sl = (slice(az0 - bz, az1 - bz), slice(ax0 - bx, ax1 - bx)); dl = (slice(az0 - z0, az1 - z0), slice(ax0 - x0, ax1 - x0))
    h = t['h'][sl]; ok = h > -999
    C[dl] = np.where(ok, t['c'][sl], C[dl]); Hh[dl] = np.where(ok, h, Hh[dl]); D[dl] = np.where(ok, t['d'][sl], 0); have[dl] |= ok
rgb = np.stack([(C >> 16) & 255, (C >> 8) & 255, C & 255], -1).astype(np.float32)
wet = D > 0
# hillshade from the land surface (water flat at its surface), light from the north-west
hs = Hh.copy()
gz, gx = np.gradient(hs)
shade = 1.0 + np.clip(-(gx + gz) * 0.09, -0.45, 0.35)
shade = np.where(wet, 1.0, shade)
land = rgb * shade[..., None]
# slight altitude tint: higher land a touch lighter/cooler
alt = np.clip((Hh - 64) / 200.0, 0, 1)[..., None]
land = land * (1 - 0.18 * alt) + 235 * 0.18 * alt
# water: seabed seen through, deepening to navy
dep = np.clip(D / 30.0, 0, 1)[..., None]
shallow = np.array([96, 178, 222], np.float32); deep = np.array([24, 60, 128], np.float32)
wcol = shallow * (1 - dep) + deep * dep
water = rgb * 0.25 * (1 - dep) + wcol * (1 - 0.25 * (1 - dep))
img = np.where(wet[..., None], water, land)
img = np.where(have[..., None], img, np.array([24, 60, 128], np.float32))
im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
im.save(out.replace('.png', '_full.png'))
if len(sys.argv) > 11:
    d = json.load(open(places, encoding='utf-8'))
    scale = 2
    small = im.resize((W // scale, H // scale), Image.LANCZOS)
    dr = ImageDraw.Draw(small)
    def font(sz):
        for f in ('C:/Windows/Fonts/segoeuib.ttf', 'C:/Windows/Fonts/arialbd.ttf'):
            if os.path.exists(f): return ImageFont.truetype(f, sz)
        return ImageFont.load_default()
    for t in d['towns']:
        cs = t['cells']; r = sum(c[0] for c in cs) / len(cs) + 0.5; c = sum(c[1] for c in cs) / len(cs) + 0.5
        X, Z = (ox + c * cell - x0) / scale, (oz + r * cell - z0) / scale
        big = t.get('kind') == 'city' and t.get('maxBuildings', 1) == 0 and len(cs) > 9
        f = font(34 if len(cs) >= 9 else 26)
        name = t['name']
        w = dr.textlength(name, font=f)
        dr.text((X - w / 2, Z - 18), name, font=f, fill=(255, 255, 255), stroke_width=4, stroke_fill=(20, 20, 30))
    small.save(out)
print('ok', W, H)
