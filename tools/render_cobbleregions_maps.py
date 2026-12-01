#!/usr/bin/env python3
"""Render converted Cobble Regions region files to PNGs for review: biomes (atlas colours), towns, roads, caves, lakes, rivers, landmarks.
    python tools/render_cobbleregions_maps.py <cobbleregions-folder> <region-plans.json>"""
import json, os, sys
from PIL import Image, ImageDraw
out, atlas_path = sys.argv[1], sys.argv[2]
cfg = json.load(open(os.path.join(out, 'cobbleregions.json'), encoding='utf-8'))
atlas = json.load(open(atlas_path, encoding='utf-8'))
colour = {v[1]: v[2] for v in atlas['biomes'].values()}
def rgb(h): h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
S = 6
for lm in cfg['landmasses']:
    grid = [l.split() for l in open(os.path.join(out, lm['matrix']), encoding='utf-8') if l.strip() and not l.startswith('#')]
    feat = [l.split() for l in open(os.path.join(out, lm['features']), encoding='utf-8') if l.strip() and not l.startswith('#')]
    places = json.load(open(os.path.join(out, lm['places']), encoding='utf-8'))
    R, C = len(grid), len(grid[0])
    im = Image.new('RGB', (C * S, R * S), rgb('#245779')); d = ImageDraw.Draw(im)
    for r in range(R):
        for c in range(C):
            k = grid[r][c]
            if k == '.': continue
            bid = cfg['legend'].get(k); bid = bid['biome'] if isinstance(bid, dict) else bid
            col = rgb('#e3ce95') if k == '~' else rgb(colour.get(bid, '#888888'))
            d.rectangle([c * S, r * S, c * S + S - 1, r * S + S - 1], fill=col)
    for lk in places.get('lakes', []):
        for r, c in lk.get('cells', []): d.rectangle([(c - 1) * S, (r - 1) * S, (c - 1) * S + S - 1, (r - 1) * S + S - 1], fill=(70, 140, 200))
    for rv in places['rivers']:
        d.line([((p[1] - 0.5) * S, (p[0] - 0.5) * S) for p in rv['points']], fill=(90, 170, 230), width=3)
    for r in range(R):
        for c in range(C):
            f = feat[r][c]
            box = [c * S + 1, r * S + 1, c * S + S - 2, r * S + S - 2]
            if f == 'T': d.rectangle([c * S, r * S, c * S + S - 1, r * S + S - 1], fill=(140, 140, 140))
            elif f == 'R': d.rectangle(box, fill=(245, 220, 160))
            elif f in 'CE': d.rectangle(box, fill=(30, 30, 30) if f == 'C' else (200, 60, 60))
            elif f == 'L': d.ellipse([c * S - 3, r * S - 3, c * S + S + 2, r * S + S + 2], fill=(160, 50, 200))
    im.save(os.path.join(out, 'preview-' + lm['name'] + '.png'))
    print('wrote', 'preview-' + lm['name'] + '.png', im.size)
