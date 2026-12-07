#!/usr/bin/env python3
"""Draw each region's four maps from the region atlas (regions/source/region-plans.json), for review before a
world is generated (docs/guides/region-maps.md):

  1. Biome            surface biome of every cell
  2. Elevation        ground height (shaded relief, sea depth)
  3. Routes + cities + POI   routes by travel mode, towns, landmarks, legendary sites
  4. Caves            the underground map: cave systems, cave routes and where caves open

Usage:  python tools/render_region_maps.py regions/source/region-plans.json OUT_DIR [Region ...]
Writes OUT_DIR/<region>-maps.png (all four on one sheet) and OUT_DIR/<region>-<map>.png for each map.
"""
import json, os, sys

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import numpy as np
from matplotlib.colors import LightSource, LinearSegmentedColormap, to_rgb

MODE_STYLE = {   # route mode -> (colour, line style, width)
    'land': ('#7a4b1f', '-', 2.2), 'bridge': ('#c0392b', '-', 2.6), 'water': ('#1f6fb2', ':', 2.0),
    'tunnel': ('#222222', '--', 2.2), 'ferry': ('#1f6fb2', '-.', 1.6), 'flight': ('#8e44ad', ':', 1.2),
}


def load(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def regions(atlas):
    maps = atlas['maps']
    return maps if isinstance(maps, list) else list(maps.values())


def ramp(stops):
    lo, hi = stops[0][0], stops[-1][0]
    return LinearSegmentedColormap.from_list('r', [((y - lo) / (hi - lo), c) for y, c in stops]), lo, hi


def stretches(rt):
    """A route as travelled: its stretches (routes[].stretches, each with its own mode; no pts = the route's line),
    or the route itself."""
    out = []
    for s in rt.get('stretches') or [rt]:
        out.append(dict(rt, name=s['name'], mode=s['mode'], pts=s.get('pts') or rt['pts']))
    return out


def boat_routes(m):
    """Boats to cave islands (caveSystems[].boatFrom): town -> cave anchor, drawn as a straight ferry line."""
    towns = {t['name']: t for t in m['towns']}
    for cs in m['caveSystems']:
        t = towns.get(cs.get('boatFrom'))
        end = cs.get('anchor') or (cs.get('pts') or [None])[0]
        if t and end:
            yield cs, [[t['x'], t['y']], [end[0], end[1]]] if isinstance(end, (list, tuple)) else [[t['x'], t['y']], [end['x'], end['y']]]


def outline(ax, shape, label, color, ls='-', scale=1.0):
    """A correction's area (["ellipse", cx, cy, rx, ry] or ["poly", [[x, y], ...]], planning units) with its label."""
    from matplotlib.patches import Ellipse, Polygon
    if shape[0] == 'ellipse':
        _, cx, cy, rx, ry = shape
        ax.add_patch(Ellipse((cx, cy), 2 * rx, 2 * ry, fill=False, ec=color, ls=ls, lw=0.8))
        at = (cx, cy)
    else:
        pts = [(x / scale, y / scale) for x, y in shape[1]]
        ax.add_patch(Polygon(pts, closed=True, fill=False, ec=color, ls=ls, lw=0.8))
        at = (sum(x for x, _ in pts) / len(pts), sum(y for _, y in pts) / len(pts))
    ax.text(at[0], at[1], label, fontsize=4, ha='center', va='center', color=color,
            bbox=dict(boxstyle='round,pad=0.05', fc='white', ec='none', alpha=0.5))


def site_spot(m, s):
    """Where a site (maps[].sites) is drawn, or None: its atlas spot, a town, a landmark or a legendary point."""
    at = s['at']
    if at[0] == 'point':
        return at[1], at[2]
    if at[0] == 'town':
        t = next((t for t in m['towns'] if t['name'] == at[1]), None)
        return (t['x'] + 0.12 * at[2][0], t['y'] + 0.12 * at[2][1]) if t else None
    if at[0] in ('landmark', 'legendary'):
        pool = m.get('landmarks', []) if at[0] == 'landmark' else (m.get('legendary') or {}).get('points', [])
        p = next((p for p in pool if p.get('id', p.get('code')) == at[1] and 'x' in p), None)
        return (p['x'], p['y']) if p else None
    if at[0] == 'route':
        rt = next((r for r in m['routes'] if r['name'].startswith(at[1])), None)
        return (sum(x for x, _ in rt['pts']) / len(rt['pts']), sum(y for _, y in rt['pts']) / len(rt['pts'])) if rt else None
    return None


def land_mask(m, atlas):
    B = atlas['biomes']
    return np.array([[B.get(ch, ['', '', '', '', 'ocean'])[4] != 'ocean' for ch in row] for row in m['grid']])


def setup(ax, m, title):
    ax.set_xlim(0, m['w']); ax.set_ylim(m['h'], 0); ax.set_aspect('equal')
    ax.set_xticks([]); ax.set_yticks([]); ax.set_title(title, fontsize=12)


def extent(m):
    return (0, m['w'], m['h'], 0)


def base(ax, m, atlas, land='#ebe6d6', sea='#c9dcea'):
    mask = land_mask(m, atlas)
    img = np.zeros(mask.shape + (3,))
    img[mask] = to_rgb(land); img[~mask] = to_rgb(sea)
    ax.imshow(img, extent=extent(m), interpolation='nearest')


def biome_map(ax, m, atlas):
    B = atlas['biomes']
    img = np.array([[to_rgb(B[ch][2]) if ch in B else (1, 0, 1) for ch in row] for row in m['grid']])
    ax.imshow(img, extent=extent(m), interpolation='nearest')
    used = {}
    for row in m['grid']:
        for ch in row:
            used[ch] = used.get(ch, 0) + 1
    top = sorted(used, key=lambda k: -used[k])[:14]
    handles = [plt.Rectangle((0, 0), 1, 1, color=B[k][2]) for k in top if k in B]
    ax.legend(handles, [B[k][0] for k in top if k in B], loc='lower left', fontsize=6, ncol=2, framealpha=0.8)
    for e in m.get('biomeFixes', []):   # biome corrections (solid), smoothing-protected places (dotted), added land (dashed)
        outline(ax, e['shape'], e['label'], '#1a1a1a')
    for e in m.get('smoothingProtect', []):
        outline(ax, e['shape'], e['label'], '#6c3483', ':')
    for e in m.get('landExtensions', []):
        outline(ax, e['shape'], e['label'], '#7d4e24', '--')
    for e in m.get('coastFixes', []):   # in atlas tiles
        outline(ax, ['poly', e['polygon']], e['label'], '#1f6fb2', '--', m.get('subdivisions', 8))
    setup(ax, m, 'Biome')


def elevation_map(ax, m, atlas):
    e = m['elevation']
    bed = np.array([[v if v is not None else e.get('seaY', 62) for v in row] for row in e['bedY']], float)
    sea_y = e.get('seaY', 62)
    mask = land_mask(m, atlas)
    lc, llo, lhi = ramp(atlas['elevation_scale']['colors']['land'])
    wc, wlo, whi = ramp(atlas['elevation_scale']['colors']['water'])
    ls = LightSource(azdeg=315, altdeg=40)
    land_rgb = ls.shade(np.clip(bed, llo, lhi), cmap=lc, vmin=llo, vmax=lhi, vert_exag=0.03, blend_mode='soft')[..., :3]
    depth = np.clip(sea_y - bed, wlo, whi)
    water_rgb = wc((depth - wlo) / (whi - wlo))[..., :3]
    img = np.where(mask[..., None], land_rgb, water_rgb)
    ax.imshow(img, extent=extent(m), interpolation='nearest')
    cs = ax.contour(np.linspace(0, m['w'], bed.shape[1]), np.linspace(0, m['h'], bed.shape[0]), np.where(mask, bed, np.nan),
                    levels=[80, 100, 120, 140, 170, 200, 240], colors='k', linewidths=0.3, alpha=0.5)
    ax.clabel(cs, fontsize=5, fmt='%d')
    for p in e.get('peaks', []):
        if 'x' in p:
            ax.plot(p['x'], p['y'], '^', color='k', ms=4)
            ax.text(p['x'], p['y'] - 0.08, f"{p.get('name', '')} {p.get('target', '')}", fontsize=5, ha='center')
    for lk in e.get('lakes', []):
        ax.add_patch(plt.Circle((lk['x'], lk['y']), lk.get('radius', 0.2), fill=False, ec='#1f6fb2', lw=0.8))
    for e in m.get('elevationFixes', []):
        outline(ax, e['shape'], e['label'], '#0b5345')
    for e in m.get('landExtensions', []):
        outline(ax, e['shape'], e['label'], '#7d4e24', '--')
    setup(ax, m, 'Elevation (block Y)')


def places_map(ax, m, atlas):
    base(ax, m, atlas)
    for rv in m.get('rivers', []):
        ax.plot([p[0] for p in rv['pts']], [p[1] for p in rv['pts']], color='#4d97b4', lw=1.2, alpha=0.8)
    for rt in [s for r in m['routes'] for s in stretches(r)]:
        col, ls, lw = MODE_STYLE.get(rt['mode'], ('#555', '-', 1.5))
        xs, ys = [p[0] for p in rt['pts']], [p[1] for p in rt['pts']]
        ax.plot(xs, ys, color=col, ls=ls, lw=lw)
        mid = len(rt['pts']) // 2
        label = (rt['name'] + (f" (via {rt['throughCave']})" if rt.get('throughCave') else '')
                 + (f" (from {rt['fromCave']})" if rt.get('fromCave') else ''))
        ax.text(xs[mid], ys[mid], label, fontsize=5, color=col, ha='center', va='bottom',
                bbox=dict(boxstyle='round,pad=0.1', fc='white', ec='none', alpha=0.6))
        if rt.get('fromCave'):   # the route starts at a cave mouth
            ax.plot(xs[0], ys[0], 'o', color='#27ae60', mec='k', ms=5)
    for cs, pts in boat_routes(m):
        col, ls, lw = MODE_STYLE['ferry']
        ax.plot([p[0] for p in pts], [p[1] for p in pts], color=col, ls=ls, lw=lw)
        ax.text((pts[0][0] + pts[1][0]) / 2, (pts[0][1] + pts[1][1]) / 2, f"boat to {cs['name']}", fontsize=5, color=col,
                ha='center', va='bottom', bbox=dict(boxstyle='round,pad=0.1', fc='white', ec='none', alpha=0.6))
    for t in m['towns']:
        big = t.get('kind') == 'city'
        ax.plot(t['x'], t['y'], 's' if big else 'o', color='#d35400', mec='k', ms=9 if big else 7)
        ax.text(t['x'], t['y'] - 0.1, t['name'], fontsize=7, weight='bold', ha='center', va='bottom')
    for lm in m.get('landmarks', []):
        if 'x' in lm:
            ax.plot(lm['x'], lm['y'], 'D', color='#16a085', mec='k', ms=4)
            ax.text(lm['x'], lm['y'] + 0.06, lm['name'], fontsize=5, ha='center', va='top', color='#0e6655')
    for p in (m.get('legendary') or {}).get('points', []):
        if 'x' in p:
            ax.plot(p['x'], p['y'], '*', color='#f1c40f', mec='k', ms=10)
            ax.text(p['x'], p['y'] + 0.06, p.get('name', ''), fontsize=5, ha='center', va='top', color='#7d6608')
    for s in m.get('sites', []):   # stand-in structures (maps[].sites)
        spot = site_spot(m, s)
        if spot:
            ax.plot(spot[0], spot[1], 'v', color='#8e44ad', mec='k', ms=4)
            ax.text(spot[0], spot[1] + 0.05, s['name'], fontsize=4, ha='center', va='top', color='#5b2c6f')
    handles = [plt.Line2D([], [], color=c, ls=s, lw=w) for c, s, w in MODE_STYLE.values()]
    handles += [plt.Line2D([], [], marker=k, color=c, ls='', mec='k') for k, c in (('s', '#d35400'), ('D', '#16a085'), ('*', '#f1c40f'), ('v', '#8e44ad'))]
    ax.legend(handles, list(MODE_STYLE) + ['city / town', 'landmark', 'legendary site', 'site (stand-in)'], loc='lower left', fontsize=6, framealpha=0.8)
    setup(ax, m, 'Routes + cities + POI')


def caves_map(ax, m, atlas):
    base(ax, m, atlas, land='#e4e0d8', sea='#d7e3ec')
    own = np.array(m['cavePlan']['ownerGrid'])
    systems = {int(c['id'][1:]): c for c in m['caveSystems'] if str(c.get('id', '')).startswith('C')}
    cmap = plt.get_cmap('tab20')
    img = np.zeros(own.shape + (4,))
    for k, cs in systems.items():
        img[own == k] = (*cmap(k % 20)[:3], 0.75)
    ax.imshow(img, extent=extent(m), interpolation='nearest')
    sub = m.get('subdivisions', 8)
    for k, cs in systems.items():
        cells = np.argwhere(own == k)
        if len(cells):
            r, c = cells.mean(axis=0)
            ax.text((c + 0.5) / sub, (r + 0.5) / sub, cs['name'], fontsize=6, ha='center', weight='bold', color='#2c1a3a')
            if cs.get('access'):   # caveSystems[].access: where its entrance passages surface
                acc = [('boat from ' + cs['boatFrom'] if a == 'island' and cs.get('boatFrom') else a.replace('town:', '').lstrip('='))
                       for a in cs['access']]
                ax.text((c + 0.5) / sub, (r + 0.5) / sub + 0.12, 'opens: ' + ', '.join(acc), fontsize=5,
                        ha='center', color='#1e8449')
    for rt in [s for r in m['routes'] for s in stretches(r)]:
        if rt.get('throughCave') or rt.get('fromCave'):   # the converter makes the cave part of this route a tunnel
            ax.plot([p[0] for p in rt['pts']], [p[1] for p in rt['pts']], color='#555', ls=':', lw=1.4)
            ax.text(rt['pts'][0][0], rt['pts'][0][1], f"Route {rt['name']} via {rt.get('throughCave') or rt.get('fromCave')}",
                    fontsize=5, color='#333', ha='left', va='bottom')
        if rt['mode'] == 'tunnel':
            ax.plot([p[0] for p in rt['pts']], [p[1] for p in rt['pts']], color='k', ls='--', lw=2)
            for p in (rt['pts'][0], rt['pts'][-1]):
                ax.plot(p[0], p[1], 'o', color='#27ae60', mec='k', ms=5)
    for t in m['towns']:
        ax.plot(t['x'], t['y'], 's', color='none', mec='#7f8c8d', ms=6)
        ax.text(t['x'], t['y'] - 0.08, t['name'], fontsize=5, ha='center', color='#7f8c8d')
    for e in m.get('caveBiomes', []):   # cave biomes: a circle, or named on the cavern
        tg = e['target']
        if tg[0] == 'point':
            ax.add_patch(plt.Circle((tg[1], tg[2]), tg[3], fill=False, ec='#922b21', ls='--', lw=0.8))
            ax.text(tg[1], tg[2] + tg[3], f"{e['label']}: {e['biome']}", fontsize=4, ha='center', color='#922b21')
        else:
            cs = next((c for c in m['caveSystems'] if c['name'].startswith(tg[1]) and c.get('anchor')), None)
            if cs:
                ax.text(cs['anchor'][0], cs['anchor'][1] - 0.1, e['biome'], fontsize=4, ha='center', color='#922b21')
    setup(ax, m, 'Caves (underground)')


MAPS = [('biome', biome_map), ('elevation', elevation_map), ('places', places_map), ('caves', caves_map)]


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    atlas, out = load(sys.argv[1]), sys.argv[2]
    want = set(sys.argv[3:])
    os.makedirs(out, exist_ok=True)
    for m in regions(atlas):
        if want and m['name'] not in want:
            continue
        size = 9 * m['w'] / max(m['w'], m['h']), 9 * m['h'] / max(m['w'], m['h'])
        fig, axs = plt.subplots(2, 2, figsize=(size[0] * 2 + 1, size[1] * 2 + 1))
        for ax, (key, fn) in zip(axs.flat, MAPS):
            fn(ax, m, atlas)
        fig.suptitle(f"{m['name']}: the four region maps", fontsize=15)
        fig.tight_layout()
        fig.savefig(os.path.join(out, f"{m['name'].lower()}-maps.png"), dpi=110)
        plt.close(fig)
        for key, fn in MAPS:
            fig, ax = plt.subplots(figsize=(size[0] * 1.6, size[1] * 1.6))
            fn(ax, m, atlas)
            ax.set_title(f"{m['name']}: {ax.get_title()}")
            fig.tight_layout()
            fig.savefig(os.path.join(out, f"{m['name'].lower()}-{key}.png"), dpi=130)
            plt.close(fig)
        print('wrote', m['name'])


if __name__ == '__main__':
    main()
