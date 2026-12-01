#!/usr/bin/env python3
"""
Render biome crops of recognisable places from Cobble Regions biome matrices (docs/research/biome-audit.md).

    python tools/render_biome_audit.py <atlas json> <matrix folder> <out folder> [--prefix after] [--full]

Reads <matrix folder>/cobbleregions.json (legend) and <slug>.txt matrices and draws one PNG per place in AUDIT_CROPS
(a colour per biome, town tiles outlined, labels), plus a legend strip. --full also draws whole landmasses with
every town and landmark labelled. Needs Pillow.
"""
import argparse, json, math, os, colorsys, hashlib
from PIL import Image, ImageDraw, ImageFont

M, TPU = 5, 6                         # converter margin (tiles) and tiles per atlas unit (480 blocks per unit; --scale)
XOFF = {'Kanto': 9}                   # Kanto sits east of Johto on the joint landmass
SLUG = {'Kanto': 'kanto_johto', 'Johto': 'kanto_johto', 'Hoenn': 'hoenn', 'Sinnoh': 'sinnoh', 'Unova': 'unova'}

# Hand-picked colours so related biomes read as related; anything else gets a stable hashed colour.
COLOURS = {
    'water': '#2f5f86', 'beach': '#e6d39a',
    'minecraft:plains': '#b5cf86', 'minecraft:sunflower_plains': '#d6d27c', 'minecraft:meadow': '#a9d08e',
    'minecraft:forest': '#4f8a55', 'minecraft:birch_forest': '#86b06e', 'minecraft:old_growth_birch_forest': '#6f9f63',
    'minecraft:dark_forest': '#2f5a3a', 'minecraft:flower_forest': '#9ec36e', 'minecraft:taiga': '#4f7a66',
    'minecraft:old_growth_spruce_taiga': '#3c6556', 'minecraft:old_growth_pine_taiga': '#47705e', 'minecraft:windswept_forest': '#5c8a68',
    'minecraft:swamp': '#5f7f4a', 'minecraft:mangrove_swamp': '#3f6b45', 'terralith:orchid_swamp': '#6e9f86',
    'minecraft:jungle': '#2e8f3c', 'minecraft:sparse_jungle': '#6fae5c', 'minecraft:bamboo_jungle': '#7fb04a',
    'terralith:rocky_jungle': '#3c7d52', 'terralith:cloud_forest': '#4d7f73', 'terralith:amethyst_rainforest': '#8a72b0',
    'minecraft:desert': '#ecd08a', 'terralith:desert_oasis': '#d9c070', 'terralith:lush_desert': '#d5b874', 'terralith:ancient_sands': '#e5c28a',
    'terralith:sandstone_valley': '#dcb47a', 'terralith:desert_canyon': '#c99a63', 'terralith:arid_highlands': '#b8956e', 'terralith:red_oasis': '#cf9a62',
    'minecraft:badlands': '#c8773e', 'minecraft:wooded_badlands': '#b88a52', 'minecraft:eroded_badlands': '#c26a3a',
    'terralith:volcanic_peaks': '#4b4048', 'terralith:volcanic_crater': '#6b4d45', 'terralith:caldera': '#8e6e60', 'terralith:ashen_savanna': '#7d746e',
    'minecraft:snowy_plains': '#eef3f5', 'minecraft:snowy_taiga': '#c3d6d0', 'minecraft:snowy_slopes': '#dfe9ee', 'minecraft:frozen_peaks': '#cfe4f0',
    'minecraft:jagged_peaks': '#d8e2e8', 'minecraft:grove': '#b6cfc4', 'minecraft:ice_spikes': '#a9d8ef', 'terralith:wintry_forest': '#a9c6bb',
    'terralith:wintry_lowlands': '#dbe8e6', 'terralith:snowy_shield': '#d4e0dd', 'terralith:siberian_taiga': '#b5cbc4', 'terralith:ice_marsh': '#bcd7dc',
    'terralith:snowy_badlands': '#d9c6b8', 'terralith:glacial_chasm': '#b8e0ec', 'terralith:frozen_cliffs': '#e2eef0',
    'terralith:rocky_mountains': '#8f8f86', 'minecraft:stony_peaks': '#9c9a8e', 'terralith:alpine_highlands': '#9fae95',
    'terralith:forested_highlands': '#6d8a5f', 'terralith:temperate_highlands': '#8e9c7a', 'terralith:shield': '#8b9182',
    'minecraft:windswept_gravelly_hills': '#a0a592', 'minecraft:windswept_hills': '#b2c19a', 'terralith:yosemite_cliffs': '#a3a596',
    'terralith:white_cliffs': '#d9d8c8',
    'minecraft:savanna': '#c9c46a', 'minecraft:savanna_plateau': '#b8b060', 'minecraft:windswept_savanna': '#a8a45c', 'terralith:savanna_slopes': '#b0a85e',
    'terralith:steppe': '#cbbd7e', 'terralith:shrubland': '#a7b27a', 'terralith:hot_shrubland': '#b4b26c', 'terralith:brushland': '#bdb46a',
    'terralith:cold_shrubland': '#a9b4a0', 'terralith:valley_clearing': '#c3d79a', 'terralith:lush_valley': '#8fcf7e', 'terralith:yosemite_lowlands': '#9cbf84',
    'minecraft:cherry_grove': '#e8a8c8', 'terralith:sakura_grove': '#e0a0b8', 'terralith:sakura_valley': '#ecbfd0', 'terralith:snowy_cherry_grove': '#f0d6e2',
    'terralith:blooming_valley': '#c9d98a', 'terralith:blooming_plateau': '#bccb7e', 'terralith:lavender_forest': '#a68cc4', 'terralith:lavender_valley': '#bba8d2',
    'terralith:moonlight_grove': '#6f7fb0', 'terralith:moonlight_valley': '#8f9cc8', 'terralith:alpine_grove': '#a3bfa0', 'terralith:birch_taiga': '#7fa68e',
    'terralith:siberian_grove': '#c8dcd8', 'minecraft:dappled_forest': '#6f8f3e', 'minecraft:pale_garden': '#b8bdb4', 'minecraft:mushroom_fields': '#b07fa0',
    'terralith:mirage_isles': '#a7c39a', 'terralith:amethyst_canyon': '#9a7fb0',
}

# Crops of the places the audit covers: (region, title, centre x, centre y in atlas units, half-size in tiles).
AUDIT_CROPS = [
    ('Sinnoh', 'Great Marsh and Pastoria', 6.3, 8.3, 16),
    ('Sinnoh', 'Route 212 south', 5.4, 8.2, 16),
    ('Sinnoh', 'Snowpoint, Lake Acuity, Route 216-217', 3.6, 1.6, 22),
    ('Sinnoh', 'Mt. Coronet', 4.3, 4.6, 24),
    ('Sinnoh', 'Eterna Forest', 2.4, 5.1, 14),
    ('Sinnoh', 'Iron Island', 0.9, 4.2, 12),
    ('Sinnoh', 'Stark Mountain and Route 227-228', 7.7, 1.8, 18),
    ('Hoenn', 'Route 119 and Fortree', 5.0, 2.3, 20),
    ('Hoenn', 'Route 111 desert, Mt. Chimney, Route 113', 3.1, 2.1, 20),
    ('Hoenn', 'Petalburg Woods', 0.7, 3.9, 14),
    ('Hoenn', 'Sootopolis', 7.98, 4.11, 12),
    ('Kanto', 'Viridian Forest and Route 1', 1.4, 3.9, 20),
    ('Kanto', 'Cinnabar and Seafoam', 2.0, 6.4, 16),
    ('Kanto', 'Kanto Safari Zone and Fuchsia', 3.7, 5.4, 12),
    ('Johto', 'Ilex Forest and Azalea', 3.5, 6.0, 14),
    ('Johto', 'Mahogany, Ice Path, Lake of Rage', 5.8, 1.6, 20),
    ('Johto', 'Mt. Silver', 8.2, 3.6, 16),
    ('Johto', 'National Park and Johto Safari Zone', 1.8, 3.8, 26),
    ('Unova', 'Desert Resort', 5.67, 6.6, 14),
    ('Unova', 'Icirrus, Twist Mountain, Dragonspiral', 3.0, 2.6, 18),
    ('Unova', 'Pinwheel Forest', 8.4, 7.3, 14),
    ('Unova', 'Undella and Village Bridge', 8.4, 3.2, 22),
    ('Unova', 'Lostlorn Forest', 6.2, 5.2, 12),
]

# Extra crops for docs/research/biome-smoothing.md (drawn only when asked for with --only).
EXTRA_CROPS = [
    ('Sinnoh', 'Smoothing: Eterna and Floaroma', 2.2, 5.6, 24),
    ('Sinnoh', 'Smoothing: south-east lowlands and Great Marsh', 6.3, 7.6, 24),
    ('Sinnoh', 'Smoothing: snow line south of Snowpoint', 3.8, 3.2, 24),
    ('Sinnoh', 'Smoothing: Battle Zone', 7.4, 2.4, 20),
]

def colour(bid):
    if bid in COLOURS:
        return COLOURS[bid]
    h = int(hashlib.md5(bid.encode()).hexdigest()[:6], 16)
    r, g, b = colorsys.hls_to_rgb((h % 360) / 360, 0.55, 0.45)
    return '#%02x%02x%02x' % (int(r * 255), int(g * 255), int(b * 255))

def load(folder):
    cfg = json.load(open(os.path.join(folder, 'cobbleregions.json'), encoding='utf-8'))
    leg = {k: (v['biome'] if isinstance(v, dict) else v) for k, v in cfg['legend'].items()}
    leg['~'], leg['.'] = 'beach', 'water'
    grids = {}
    for slug in set(SLUG.values()):
        grids[slug] = [l.split() for l in open(os.path.join(folder, slug + '.txt'), encoding='utf-8') if not l.startswith('#')]
    return leg, grids

def tile(reg, x, y):
    return int(math.floor(y * TPU)) + M, int(math.floor((x + XOFF.get(reg, 0)) * TPU)) + M

def labels_for(maps, reg_names):
    out = []
    for reg in reg_names:
        m = maps[reg]
        for t in m['towns']:
            out.append((reg, t['name'], t['x'], t['y'], True))
        for l in m['landmarks']:
            out.append((reg, l['name'], l['x'], l['y'], False))
    return out

def draw(grid, leg, r0, c0, r1, c1, S, labels, title, path):
    font = ImageFont.load_default()
    w, h = (c1 - c0) * S, (r1 - r0) * S
    img = Image.new('RGB', (w, h + 16), '#ffffff')
    d = ImageDraw.Draw(img)
    used = set()
    for r in range(r0, r1):
        for c in range(c0, c1):
            k = grid[r][c] if 0 <= r < len(grid) and 0 <= c < len(grid[0]) else '.'
            bid = leg.get(k, k)
            used.add(bid)
            d.rectangle([(c - c0) * S, 16 + (r - r0) * S, (c - c0 + 1) * S - 1, 16 + (r - r0 + 1) * S - 1], fill=colour(bid))
            if k.startswith('t:'):
                d.rectangle([(c - c0) * S, 16 + (r - r0) * S, (c - c0 + 1) * S - 1, 16 + (r - r0 + 1) * S - 1], outline='#202020')
    for name, rr, cc, is_town in labels:
        if r0 <= rr < r1 and c0 <= cc < c1:
            x, y = (cc - c0) * S + S // 2, 16 + (rr - r0) * S + S // 2
            d.ellipse([x - 3, y - 3, x + 3, y + 3], fill='#d02020' if is_town else '#7030a0')
            d.text((x + 5, y - 6), name, fill='#000000', font=font, stroke_width=2, stroke_fill='#ffffff')
    d.text((4, 2), title, fill='#000000', font=font)
    # side legend: biomes in the crop by share
    from collections import Counter
    cnt = Counter(leg.get(grid[r][c], grid[r][c]) if 0 <= r < len(grid) and 0 <= c < len(grid[0]) else 'water'
                  for r in range(r0, r1) for c in range(c0, c1))
    tot = sum(cnt.values())
    items = [(b, n) for b, n in cnt.most_common() if n * 100 >= tot]
    out = Image.new('RGB', (w + 250, max(h + 16, 20 + 14 * len(items))), '#ffffff')
    out.paste(img, (0, 0))
    d = ImageDraw.Draw(out)
    for i, (bid, n) in enumerate(items):
        y = 18 + i * 14
        d.rectangle([w + 6, y, w + 16, y + 10], fill=colour(bid), outline='#000000')
        d.text((w + 22, y - 1), f"{bid.replace('minecraft:', '').replace('terralith:', 'T:')} {100 * n // tot}%", fill='#000000', font=font)
    out.save(path)
    return used

def legend_png(used, path):
    font = ImageFont.load_default()
    items = sorted(used)
    img = Image.new('RGB', (300, 14 * len(items) + 4), '#ffffff')
    d = ImageDraw.Draw(img)
    for i, bid in enumerate(items):
        d.rectangle([4, 4 + i * 14, 14, 14 + i * 14], fill=colour(bid), outline='#000000')
        d.text((20, 3 + i * 14), bid, fill='#000000', font=font)
    img.save(path)

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('atlas'); ap.add_argument('matrices'); ap.add_argument('out')
    ap.add_argument('--prefix', default='after'); ap.add_argument('--full', action='store_true')
    ap.add_argument('--only', help='comma-separated crop titles (or region names) to draw; whole maps only for their landmasses')
    ap.add_argument('--no-legend', action='store_true')
    ap.add_argument('--blocks-per-unit', type=int, default=480, help='the scale the matrices were converted at (960 = original)')
    a = ap.parse_args()
    global M, TPU
    TPU = a.blocks_per_unit // 80
    M = max(4, round(10 * TPU / 12))
    only = [o.strip() for o in a.only.split(',')] if a.only else None
    crops = [cr for cr in AUDIT_CROPS + EXTRA_CROPS if (cr in AUDIT_CROPS and not only) or (only and (cr[1] in only or cr[0] in only))]
    maps = {m['name']: m for m in json.load(open(a.atlas, encoding='utf-8'))['maps']}
    leg, grids = load(a.matrices)
    os.makedirs(a.out, exist_ok=True)
    used = set()
    for reg, title, x, y, half in crops:
        slug = SLUG[reg]
        regs = [r for r, s in SLUG.items() if s == slug]
        labs = [(n, *tile(rg, lx, ly), town) for rg, n, lx, ly, town in labels_for(maps, regs)]
        rc, cc = tile(reg, x, y)
        half = max(6, round(half * TPU / 12))
        fname = f"{a.prefix}-{re_slug(title)}.png"
        used |= draw(grids[slug], leg, rc - half, cc - half, rc + half, cc + half, 8, labs, f'{title} ({a.prefix})', os.path.join(a.out, fname))
    if not a.no_legend:
        legend_png(used, os.path.join(a.out, f'{a.prefix}-legend.png'))
    if a.full:
        for slug in sorted({SLUG[cr[0]] for cr in crops} if only else set(SLUG.values())):
            regs = [r for r, s in SLUG.items() if s == slug]
            labs = [(n, *tile(rg, lx, ly), town) for rg, n, lx, ly, town in labels_for(maps, regs)]
            g = grids[slug]
            draw(g, leg, 0, 0, len(g), len(g[0]), 6, labs, f'{slug} ({a.prefix})', os.path.join(a.out, f'{a.prefix}-full-{slug}.png'))

def re_slug(s):
    return ''.join(ch if ch.isalnum() else '-' for ch in s.lower()).strip('-').replace('--', '-')

if __name__ == '__main__':
    main()
