"""Isometric previews of the set-piece templates (needs Pillow).

Builds on prototypes/skyscrapers/render_previews.py (same colour table) but draws real partial
shapes (slabs, stairs, fences, bars, panes, chains, walls, carpets, detectors, lanterns, doors),
translucent glass and water, four view directions, close-ups and cutaways.

  python render_setpieces.py [outdir]
"""
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'skyscrapers'))
from nbt_io import read_file  # noqa: E402
from render_previews import colour as base_colour, font, shade  # noqa: E402

BG = (236, 240, 244)
OVERRIDE = {
    'water': (52, 110, 205), 'daylight_detector': (58, 72, 112), 'redstone_lamp': (196, 120, 70),
    'chain': (55, 60, 72), 'iron_bars': (120, 124, 132), 'polished_deepslate': (72, 72, 78),
    'yellow_terracotta': (186, 133, 35), 'smooth_sandstone': (222, 210, 160), 'calcite': (223, 224, 220),
    'lantern': (240, 190, 90), 'sea_lantern': (205, 232, 226), 'grass_block': (104, 160, 62),
    'coarse_dirt': (119, 85, 59), 'packed_mud': (142, 106, 79), 'bamboo': (150, 160, 60),
    'tuff': (108, 109, 102), 'basalt': (80, 80, 86), 'gold_block': (240, 200, 70), 'glowstone': (250, 220, 140),
}
GLASSY = ('glass', 'ice')
P = 1 / 16.0


def colour(n):
    s = n.split(':')[-1]
    if s.startswith('mossy_'):
        return (112, 122, 98)
    for k in sorted(OVERRIDE, key=len, reverse=True):
        if s == k or (k in ('water', 'daylight_detector', 'chain', 'iron_bars') and k in s):
            return OVERRIDE[k]
    return base_colour(n)


def boxes(name, p):
    """Unit-cell boxes (x0, y0, z0, x1, y1, z1) for a block state; [] = skip."""
    s = name.split(':')[-1]
    if s in ('air', 'cave_air', 'light', 'structure_void', 'jigsaw'):
        return []
    if any(t in s for t in ('torch', 'button', 'sign', 'banner', 'flower', 'tulip', 'short_grass', 'tall_grass',
                            'fern', 'vine', 'rail', 'pressure_plate', 'redstone_wire', 'tripwire')):
        return []
    if s == 'water':
        return [(0, 0, 0, 1, 14 * P, 1)]
    if s.endswith('_slab'):
        t = p.get('type', 'bottom')
        return [(0, 0, 0, 1, 1, 1)] if t == 'double' else [(0, 0.5, 0, 1, 1, 1)] if t == 'top' else [(0, 0, 0, 1, 0.5, 1)]
    if s.endswith('_stairs'):
        top = p.get('half') == 'top'
        f = p.get('facing', 'north')
        base = (0, 0.5, 0, 1, 1, 1) if top else (0, 0, 0, 1, 0.5, 1)
        y0, y1 = (0, 0.5) if top else (0.5, 1)
        back = {'north': (0, y0, 0, 1, y1, 0.5), 'south': (0, y0, 0.5, 1, y1, 1),
                'west': (0, y0, 0, 0.5, y1, 1), 'east': (0.5, y0, 0, 1, y1, 1)}[f]
        return [base, back]
    if s.endswith('carpet'):
        return [(0, 0, 0, 1, P, 1)]
    if s == 'daylight_detector':
        return [(0, 0, 0, 1, 6 * P, 1)]
    if s.endswith('trapdoor'):
        if p.get('open') == 'true':
            f = p.get('facing', 'north')
            return [{'north': (0, 0, 13 * P, 1, 1, 1), 'south': (0, 0, 0, 1, 1, 3 * P),
                     'west': (13 * P, 0, 0, 1, 1, 1), 'east': (0, 0, 0, 3 * P, 1, 1)}[f]]
        return [(0, 0, 0, 1, 3 * P, 1)] if p.get('half') != 'top' else [(0, 13 * P, 0, 1, 1, 1)]
    if s.endswith('_door'):
        f = p.get('facing', 'north')
        return [{'north': (0, 0, 13 * P, 1, 1, 1), 'south': (0, 0, 0, 1, 1, 3 * P),
                 'west': (13 * P, 0, 0, 1, 1, 1), 'east': (0, 0, 0, 3 * P, 1, 1)}[f]]
    if s == 'chain':
        a = p.get('axis', 'y')
        lo, hi = 6.5 * P, 9.5 * P
        return [{'x': (0, lo, lo, 1, hi, hi), 'y': (lo, 0, lo, hi, 1, hi), 'z': (lo, lo, 0, hi, hi, 1)}[a]]
    if s in ('lightning_rod', 'end_rod'):
        return [(6 * P, 0, 6 * P, 10 * P, 1, 10 * P)]
    if s == 'lantern':
        if p.get('hanging') == 'true':
            return [(5 * P, 7 * P, 5 * P, 11 * P, 1, 11 * P)]
        return [(5 * P, 0, 5 * P, 11 * P, 9 * P, 11 * P)]
    if s == 'ladder':
        f = p.get('facing', 'north')
        return [{'north': (0, 0, 14 * P, 1, 1, 1), 'south': (0, 0, 0, 1, 1, 2 * P),
                 'west': (14 * P, 0, 0, 1, 1, 1), 'east': (0, 0, 0, 2 * P, 1, 1)}[f]]
    conn = None
    if s.endswith('_fence'):
        post, arm, ay = (6 * P, 10 * P), (7 * P, 9 * P), (6 * P, 15 * P)
        conn = lambda d: p.get(d) == 'true'
    elif s.endswith('_pane') or s == 'iron_bars':
        post, arm, ay = (7 * P, 9 * P), (7 * P, 9 * P), (0, 1)
        conn = lambda d: p.get(d) == 'true'
    elif s.endswith('_wall'):
        post, arm, ay = (4 * P, 12 * P), (5 * P, 11 * P), (0, 14 * P)
        conn = lambda d: p.get(d) in ('low', 'tall')
    if conn:
        out = []
        if not (s.endswith('_wall') and p.get('up') == 'false'):
            out.append((post[0], 0, post[0], post[1], 1, post[1]))
        a0, a1 = arm
        if conn('north'): out.append((a0, ay[0], 0, a1, ay[1], 0.5))
        if conn('south'): out.append((a0, ay[0], 0.5, a1, ay[1], 1))
        if conn('west'): out.append((0, ay[0], a0, 0.5, ay[1], a1))
        if conn('east'): out.append((0.5, ay[0], a0, 1, ay[1], a1))
        if not out:
            out.append((post[0], 0, post[0], post[1], 1, post[1]))
        return out
    return [(0, 0, 0, 1, 1, 1)]


def is_full(name, p):
    b = boxes(name, p)
    s = name.split(':')[-1]
    return b == [(0, 0, 0, 1, 1, 1)] and not any(g in s for g in GLASSY) and s != 'water'


def alpha_of(name):
    s = name.split(':')[-1]
    if s == 'water':
        return 150
    if 'glass' in s:
        return 120 if 'pane' not in s else 150
    return 255


def load(path):
    root = read_file(path)
    pal = root['palette']
    cells = {}
    for blk in root['blocks']:
        e = pal[blk['state']]
        if e['Name'] in ('minecraft:air', 'minecraft:cave_air'):
            continue
        cells[tuple(blk['pos'])] = (e['Name'], e.get('Properties', {}))
    return tuple(root['size']), cells


def rotate(size, cells, k):
    """Quarter turns of the scene about y (k = 0..3): changes which corner faces the viewer."""
    X, Y, Z = size
    for _ in range(k):
        new = {}
        for (x, y, z), v in cells.items():
            new[(Z - 1 - z, y, x)] = v
        cells = new
        X, Z = Z, X
    return (X, Y, Z), cells


def rot_box(bx, k):
    x0, y0, z0, x1, y1, z1 = bx
    for _ in range(k):
        x0, z0, x1, z1 = 1 - z1, x0, 1 - z0, x1
    return (min(x0, x1), y0, min(z0, z1), max(x0, x1), y1, max(z0, z1))


def render(size, cells, k=0, hw=6, ground=True, margin=4, keep=None, title=None, sub=None):
    """Isometric view from the north-west of the scene rotated k quarter turns."""
    size_r, cells_r = rotate(size, cells, k)
    if keep is not None:
        cells_r = {c: v for c, v in cells_r.items() if keep(c)}
    X, Y, Z = size_r
    hh, vh = hw / 2.0, hw * 1.15
    Pj = lambda x, y, z: ((x - z) * hw, -(x + z) * hh - y * vh)
    if cells_r:
        xs = [c[0] for c in cells_r]; ys = [c[1] for c in cells_r]; zs = [c[2] for c in cells_r]
        bx0, bx1, by0, by1, bz0, bz1 = min(xs), max(xs) + 1, min(ys), max(ys) + 1, min(zs), max(zs) + 1
    else:
        bx0, bx1, by0, by1, bz0, bz1 = 0, X, 0, Y, 0, Z
    if ground:
        gx0, gx1, gz0, gz1 = bx0 - margin, bx1 + margin, bz0 - margin, bz1 + margin
    else:
        gx0, gx1, gz0, gz1 = bx0, bx1, bz0, bz1
    corners = [Pj(x, y, z) for x in (gx0, gx1) for z in (gz0, gz1) for y in (by0 - 1, by1)]
    pad = 24
    ox = -min(c[0] for c in corners) + pad
    oy = -min(c[1] for c in corners) + pad
    W = int(max(c[0] for c in corners) - min(c[0] for c in corners) + 2 * pad)
    H = int(max(c[1] for c in corners) - min(c[1] for c in corners) + 2 * pad)
    img = Image.new('RGB', (W, H), BG)
    d = ImageDraw.Draw(img, 'RGBA')
    q = lambda pts: [(px + ox, py + oy) for px, py in (Pj(*pt) for pt in pts)]
    if ground:
        gy = by0
        d.polygon(q([(gx0, gy, gz0), (gx1, gy, gz0), (gx1, gy, gz1), (gx0, gy, gz1)]), fill=(198, 206, 186))
    full = {c for c, (n, p) in cells_r.items() if is_full(n, p)}
    same = {c: v[0] for c, v in cells_r.items()}
    items = []
    for c, (n, p) in cells_r.items():
        x, y, z = c
        col = colour(n)
        a = alpha_of(n)
        for b in boxes(n, p):
            b = rot_box(b, k)
            items.append(((x + (b[0] + b[3]) / 2) + (z + (b[2] + b[5]) / 2) - (y + (b[1] + b[4]) / 2) * 1.0,
                          x, y, z, b, col, a, n))
    items.sort(key=lambda t: -t[0])
    for _, x, y, z, b, col, a, n in items:
        x0, y0, z0, x1, y1, z1 = x + b[0], y + b[1], z + b[2], x + b[3], y + b[4], z + b[5]
        unit = b == (0, 0, 0, 1, 1, 1) or b[:3] == (0, 0, 0)
        top_hidden = b[4] >= 1 and ((x, y + 1, z) in full or (a < 255 and same.get((x, y + 1, z)) == n))
        n_hidden = b[2] <= 0 and ((x, y, z - 1) in full or (a < 255 and same.get((x, y, z - 1)) == n))
        w_hidden = b[0] <= 0 and ((x - 1, y, z) in full or (a < 255 and same.get((x - 1, y, z)) == n))
        if not top_hidden:
            d.polygon(q([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]), fill=shade(col, 1.08) + (a,))
        if not n_hidden:
            d.polygon(q([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)]), fill=shade(col, 0.90) + (a,))
        if not w_hidden:
            d.polygon(q([(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)]), fill=shade(col, 0.68) + (a,))
    if title:
        out = Image.new('RGB', (max(img.width, 20 + 10 * len(title)), img.height + 50), BG)
        out.paste(img, ((out.width - img.width) // 2, 50))
        dd = ImageDraw.Draw(out)
        dd.text((10, 6), title, fill=(30, 30, 30), font=font(19))
        if sub:
            dd.text((10, 29), sub, fill=(90, 90, 90), font=font(13))
        img = out
    return img


VIEW = {0: 'from the north-west', 1: 'from the north-east', 2: 'from the south-east', 3: 'from the south-west'}


def _view_k(k):
    # rotate() turns the scene clockwise k times; the camera always sits NW of the rotated scene
    return {0: VIEW[0], 1: VIEW[3], 2: VIEW[2], 3: VIEW[1]}[k]


def shots(name, outdir, views=(0, 2), hw=6, close=None, cut=None, extra=()):
    path = os.path.join(HERE, name + '.nbt')
    size, cells = load(path)
    sub = '%d x %d footprint, %d tall (blocks)' % (size[0], size[2], size[1])
    made = []
    for k in views:
        im = render(size, cells, k=k, hw=hw, title='%s - %s' % (name, _view_k(k)), sub=sub)
        f = os.path.join(outdir, '%s_view%d.png' % (name, k)); im.save(f); made.append(f)
    if close:
        k, box, chw, label = close
        keep = _keep_box(size, k, box)
        im = render(size, cells, k=k, hw=chw, ground=False, keep=keep, title='%s - close-up: %s' % (name, label), sub=sub)
        f = os.path.join(outdir, '%s_closeup.png' % name); im.save(f); made.append(f)
    if cut:
        k, box, chw, label = cut
        keep = _keep_box(size, k, box)
        im = render(size, cells, k=k, hw=chw, ground=False, keep=keep, title='%s - cutaway: %s' % (name, label), sub=sub)
        f = os.path.join(outdir, '%s_cutaway.png' % name); im.save(f); made.append(f)
    for tag, k, box, chw, label in extra:
        keep = _keep_box(size, k, box)
        im = render(size, cells, k=k, hw=chw, ground=False, keep=keep, title='%s - %s' % (name, label), sub=sub)
        f = os.path.join(outdir, '%s_%s.png' % (name, tag)); im.save(f); made.append(f)
    return made


def _keep_box(size, k, box):
    """box in ORIGINAL template coords (x0, y0, z0, x1, y1, z1) inclusive, optionally followed by
    an exclusion box (6 more numbers); keep() works on rotated coords."""
    X, Y, Z = size
    x0, y0, z0, x1, y1, z1 = box[:6]
    ex = box[6:12] if len(box) >= 12 else None
    inside = set()

    def orig(c):
        x, y, z = c
        w, dd = (X, Z) if k % 2 == 0 else (Z, X)
        for _ in range((4 - k) % 4):          # undo k clockwise turns = (4-k) more turns
            x, z = dd - 1 - z, x
            w, dd = dd, w
        return x, y, z

    def keep(c):
        x, y, z = orig(c)
        if ex and ex[0] <= x <= ex[3] and ex[1] <= y <= ex[4] and ex[2] <= z <= ex[5]:
            return False
        return x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1
    return keep


def main():
    outdir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'renders')
    os.makedirs(outdir, exist_ok=True)
    made = []
    # rocket: tower cutaway shows the spiral + arms; close-up of capsule + crew arm
    made += shots('mossdeep_rocket_gantry', outdir, views=(0, 2), hw=6,
                  close=(0, (10, 36, 8, 33, 66, 26), 12, 'capsule, crew arm and tower top'),
                  cut=(2, (0, 0, 0, 34, 65, 17), 7, 'south half removed - arms and capsule'),
                  extra=[('tower', 1, (26, 0, 14, 31, 65, 19, 27, 2, 16, 29, 59, 18), 9,
                          'service tower: south + west walls and core hidden - spiral stair, arm doors'),
                         ('tower_low', 1, (26, 0, 14, 31, 24, 19, 27, 2, 16, 29, 59, 18), 16,
                          'tower foot: south + west walls and core hidden - entrance, first flights, booster arm')])
    made += shots('lavaridge_hot_spring', outdir, views=(0, 2), hw=10,
                  close=(0, (0, 0, 0, 15, 10, 16), 18, 'left pool, seats, partition'),
                  cut=(2, (0, 0, 0, 29, 10, 21), 12, 'cut through the bath house'))
    made += shots('chimney_cable_base', outdir, views=(0, 2), hw=12,
                  cut=(0, (0, 0, 5, 18, 10, 19), 14, 'roof and north wall removed - platform, docked cabin, bull wheel, hall'))
    made += shots('chimney_cable_summit', outdir, views=(0, 2), hw=12,
                  cut=(0, (0, 0, 5, 18, 10, 19), 14, 'roof and north wall removed'))
    made += shots('chimney_cable_pylon', outdir, views=(0,), hw=12)
    made += shots('chimney_cable_gondola', outdir, views=(0, 2), hw=22)
    made += shots('chimney_cable_demo', outdir, views=(0, 2), hw=5,
                  close=(0, (30, 0, 0, 70, 47, 21), 10, 'mid-span cabin and pylon'))
    made += shots('sunyshore_walk_straight', outdir, views=(0, 2), hw=16)
    made += shots('sunyshore_walk_corner', outdir, views=(0,), hw=16)
    made += shots('sunyshore_walk_stairs', outdir, views=(0, 3), hw=16)
    made += shots('sunyshore_walk_demo', outdir, views=(0, 2), hw=8,
                  close=(1, (0, 0, 0, 22, 12, 12), 16, 'stair head, lamp posts, panels'))
    made += shots('olivine_glitter_lighthouse', outdir, views=(0, 2), hw=7,
                  close=(0, (0, 44, 0, 22, 57, 22), 16, 'lantern room and cap'),
                  cut=(0, (0, 0, 11, 22, 57, 22), 7, 'north half removed - floors and ladder'))
    for f in made:
        print(f)


if __name__ == '__main__':
    main()
