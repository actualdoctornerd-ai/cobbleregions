"""Render isometric + front-elevation previews of the prototype towers, plus a
lineup next to the COBBLEVERSE reference buildings (read straight from the
pack zips, read-only).

Needs Pillow:  python render_previews.py
"""
import glob
import hashlib
import os

from PIL import Image, ImageDraw, ImageFont

from nbt_io import read_file, read_zip_member, voxels

HERE = os.path.dirname(os.path.abspath(__file__))
COBBLEVERSE_SERVER = os.environ.get('COBBLEVERSE_SERVER', '')  # a COBBLEVERSE server folder (mods/, datapacks/, versions/); see docs/guides/structures.md
PACK = os.path.join(COBBLEVERSE_SERVER, 'datapacks')
REFS = [
    ('Radio Tower (COBBLEVERSE Johto)', 'extra/COBBLEVERSE-Johto-DP.zip', 'data/cobbleverse/structure/rocket_radio_tower.nbt', 'ref_radio_tower'),
    ('Team Galactic HQ (COBBLEVERSE Sinnoh)', 'extra/COBBLEVERSE-Sinnoh-DP.zip', 'data/cobbleverse/structure/team_galactic_hq.nbt', 'ref_galactic_hq'),
    ('Team Rocket Tower', 'COBBLEVERSE-DP-v32.zip', 'data/cobbleverse/structure/team_rocket_tower.nbt', 'ref_rocket_tower'),
    ('BCA Department Store', 'COBBLEVERSE-DP-v32.zip', 'data/bca/structure/default/centers/center_department_store.nbt', 'ref_department_store'),
]
TITLES = {
    'castelia_glass_office': 'A  Castelia Glass Office',
    'galactic_stepped_hq': 'B  Galactic Stepped HQ',
    'goldenrod_broadcast_tower': 'C  Broadcast Tower',
    'saffron_apartments': 'D  Saffron Apartments',
    'celadon_department_store': 'E  Department Store',
    'kit_shopflat': 'F  Shops + flats',
    'kit_cafe': 'G  Corner cafe',
    'kit_small_office': 'H  Small office',
    'kit_townhouses': 'I  Townhouse row',
    'kit_hotel': 'J  Small hotel',
    'kit_warehouse': 'K  Warehouse',
    'kit_civic': 'L  Civic block',
    'kit_plaza_lot': 'M  Plaza lot',
    'kit_park_lot': 'N  Park lot',
    'kit_promenade_lot': 'O  Promenade lot',
    'kit_gatehouse': 'P  Route gatehouse',
    'kit_house': 'Q  Detached house',
    'kit_barn': 'R  Barn',
    'kit_shed': 'S  Shed',
    'low_office_5f': 'A  Office, 5 floors',
    'low_galactic_3f': 'B  Galactic, 3 floors',
    'low_apartments_3f': 'D  Apartments, 3 floors',
    'low_dept_3f': 'E  Dept store, 3 floors',
}

DYE = {
    'white': (233, 236, 236), 'orange': (240, 118, 19), 'magenta': (189, 68, 179), 'light_blue': (58, 175, 217),
    'yellow': (248, 197, 39), 'lime': (112, 185, 25), 'pink': (237, 141, 172), 'light_gray': (142, 142, 134),
    'gray': (62, 68, 71), 'cyan': (21, 137, 145), 'purple': (121, 42, 172), 'blue': (53, 57, 157),
    'brown': (114, 71, 40), 'green': (84, 109, 27), 'red': (160, 39, 34), 'black': (20, 21, 25),
}
TERRA = {
    'white': (209, 178, 161), 'orange': (161, 83, 37), 'yellow': (186, 133, 35), 'light_blue': (113, 108, 137),
    'cyan': (86, 91, 91), 'gray': (57, 42, 35), 'light_gray': (135, 106, 97), 'blue': (74, 59, 91),
    'red': (143, 61, 46), 'black': (37, 22, 16), 'green': (76, 83, 42), 'brown': (77, 51, 35),
    'lime': (103, 117, 52), 'pink': (161, 78, 78), 'purple': (118, 70, 86), 'magenta': (149, 88, 108),
}
MATERIAL = [  # (substring, colour) - first match wins
    ('leaves', (70, 120, 40)), ('moss', (89, 109, 45)), ('dirt_path', (148, 121, 65)),
    ('sea_lantern', (200, 230, 222)), ('glowstone', (250, 220, 140)), ('redstone_lamp', (180, 110, 70)),
    ('end_rod', (240, 235, 220)), ('lightning_rod', (200, 120, 90)), ('iron_bars', (150, 152, 158)),
    ('iron_block', (220, 220, 222)), ('iron_trapdoor', (200, 200, 200)), ('chain', (60, 65, 75)),
    ('quartz', (236, 230, 222)), ('calcite', (223, 224, 220)), ('diorite', (200, 200, 200)),
    ('dark_prismarine', (52, 92, 76)), ('prismarine', (99, 160, 140)), ('red_nether_brick', (69, 7, 9)),
    ('nether_brick', (44, 21, 26)), ('obsidian', (20, 18, 30)), ('deepslate', (72, 72, 78)),
    ('polished_tuff', (98, 104, 96)), ('tuff', (108, 109, 102)), ('andesite', (136, 136, 137)),
    ('granite', (154, 106, 89)), ('smooth_stone', (160, 160, 160)), ('stone_brick', (122, 121, 122)),
    ('cobblestone', (120, 120, 120)), ('stone', (125, 125, 125)), ('bricks', (150, 97, 83)),
    ('sandstone', (216, 203, 155)), ('copper', (80, 160, 130)), ('bookshelf', (117, 94, 59)),
    ('barrel', (120, 90, 55)), ('spruce', (115, 85, 50)), ('birch', (196, 179, 123)), ('oak', (162, 131, 79)),
    ('acacia', (168, 90, 50)), ('mangrove', (117, 54, 48)), ('bamboo', (194, 173, 80)), ('cherry', (226, 178, 172)),
    ('crimson', (101, 48, 70)), ('warped', (43, 104, 99)), ('jungle', (160, 115, 80)), ('dark_oak', (66, 43, 20)),
    ('grass_block', (95, 159, 53)), ('moss', (89, 109, 45)), ('leaves', (70, 120, 40)), ('azalea', (90, 125, 45)),
    ('dirt', (134, 96, 67)), ('gravel', (131, 127, 126)), ('sand', (219, 207, 163)), ('water', (63, 118, 228)),
    ('ladder', (150, 115, 70)), ('potted', (120, 80, 60)), ('lantern', (230, 180, 90)), ('coal', (30, 30, 30)),
    ('slime', (110, 190, 90)), ('mushroom', (150, 110, 80)), ('tinted_glass', (45, 40, 50)), ('glass', (200, 225, 230)),
]
TINY = ('torch', 'button', 'lever', 'redstone_wire', 'sign', 'banner', 'tripwire', 'rail', 'pressure_plate',
        'vine', 'short_grass', 'tall_grass', 'fern', 'flower', 'jigsaw', 'structure_block', 'barrier',
        'candle', 'item_frame', 'carpet')


def colour(name):
    n = name.split(':', 1)[1] if ':' in name else name
    for dye in sorted(DYE, key=len, reverse=True):
        if n.startswith(dye + '_') or ('_' + dye + '_') in n:
            if 'terracotta' in n:
                return TERRA.get(dye, DYE[dye])
            c = DYE[dye]
            if 'glass' in n:
                return tuple(int(v * 0.55 + 255 * 0.45) for v in c)
            if 'wool' in n or 'carpet' in n:
                return tuple(min(255, int(v * 1.05)) for v in c)
            return c
    if n == 'terracotta':
        return (152, 94, 67)
    for key, c in MATERIAL:
        if key in n:
            return c
    hsh = hashlib.md5(n.encode()).digest()
    g = 110 + hsh[0] % 60
    return (g, g, g + hsh[1] % 20)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def load_vox(src):
    if isinstance(src, tuple):
        root = read_zip_member(os.path.join(PACK, src[0]), src[1])
    else:
        root = read_file(src)
    v = voxels(root)
    v = {p: n for p, (n, _) in v.items()
         if n != 'minecraft:light' and not any(t in n.split(':')[-1] for t in TINY)}
    return tuple(root['size']), v


def iso(size, vox, hw=4, scale_note=None):
    """Isometric view from the north-west (front = north face on the right)."""
    hh, vh = hw / 2.0, hw * 1.15
    X, Y, Z = size
    P = lambda x, y, z: ((x - z) * hw, -(x + z) * hh - y * vh)
    xs = [P(x, y, z)[0] for x in (0, X) for z in (0, Z) for y in (0, Y)]
    ys = [P(x, y, z)[1] for x in (0, X) for z in (0, Z) for y in (0, Y)]
    pad = 20
    ox, oy = -min(xs) + pad, -min(ys) + pad
    W, H = int(max(xs) - min(xs) + 2 * pad), int(max(ys) - min(ys) + 2 * pad)
    img = Image.new('RGB', (W, H), (246, 244, 238))
    d = ImageDraw.Draw(img)
    occ = set(vox)
    # painter's order: farthest (largest x+z-y) first
    for (x, y, z) in sorted(vox, key=lambda p: -(p[0] + p[2] - p[1])):
        top = (x, y + 1, z) not in occ
        north = (x, y, z - 1) not in occ
        west = (x - 1, y, z) not in occ
        if not (top or north or west):
            continue
        c = colour(vox[(x, y, z)])
        q = lambda pts: [(px + ox, py + oy) for px, py in (P(*p) for p in pts)]
        if top:
            d.polygon(q([(x, y + 1, z), (x + 1, y + 1, z), (x + 1, y + 1, z + 1), (x, y + 1, z + 1)]), fill=shade(c, 1.08))
        if north:
            d.polygon(q([(x, y, z), (x + 1, y, z), (x + 1, y + 1, z), (x, y + 1, z)]), fill=shade(c, 0.92))
        if west:
            d.polygon(q([(x, y, z), (x, y, z + 1), (x, y + 1, z + 1), (x, y + 1, z)]), fill=shade(c, 0.70))
    return img


def elevation(size, vox, px=4):
    """Front (north) elevation: nearest block along +z, darkened with depth."""
    X, Y, Z = size
    front = {}
    for (x, y, z), n in vox.items():
        if (x, y) not in front or z < front[(x, y)][0]:
            front[(x, y)] = (z, n)
    img = Image.new('RGB', (X * px, Y * px), (246, 244, 238))
    d = ImageDraw.Draw(img)
    for (x, y), (z, n) in front.items():
        f = 1.0 - min(0.45, z / max(1, Z) * 0.6)
        d.rectangle([x * px, (Y - 1 - y) * px, x * px + px - 1, (Y - y) * px - 1], fill=shade(colour(n), f))
    return img


def font(sz):
    try:
        return ImageFont.load_default(size=sz)
    except TypeError:
        return ImageFont.load_default()


def label(img, text, sub=None):
    pad = 46 if sub else 30
    out = Image.new('RGB', (max(img.width, 260), img.height + pad), (246, 244, 238))
    out.paste(img, ((out.width - img.width) // 2, pad))
    d = ImageDraw.Draw(out)
    d.text((8, 6), text, fill=(30, 30, 30), font=font(18))
    if sub:
        d.text((8, 27), sub, fill=(90, 90, 90), font=font(13))
    return out


def lineup(items, px=3):
    """Front elevations side by side on a common ground line, with a height scale."""
    elev = [(t, elevation(s, v, px), s) for t, s, v in items]
    gap = 28
    maxh = max(e.height for _, e, _ in elev)
    W = sum(max(e.width, 120) for _, e, _ in elev) + gap * (len(elev) + 1) + 50
    H = maxh + 120
    img = Image.new('RGB', (W, H), (246, 244, 238))
    d = ImageDraw.Draw(img)
    ground = maxh + 40
    # height grid every 10 blocks
    for hgt in range(0, maxh // px + 1, 10):
        yy = ground - hgt * px
        d.line([(40, yy), (W - 10, yy)], fill=(225, 222, 214) if hgt % 50 else (200, 196, 186))
        d.text((4, yy - 7), str(hgt), fill=(120, 120, 120), font=font(12))
    x = 50 + gap
    for t, e, s in elev:
        w = max(e.width, 120)
        img.paste(e, (x + (w - e.width) // 2, ground - e.height))
        lines = t.split('\n')
        for i, ln in enumerate(lines):
            d.text((x, ground + 8 + i * 16), ln, fill=(30, 30, 30) if i == 0 else (100, 100, 100), font=font(13))
        x += w + gap
    d.line([(40, ground), (W - 10, ground)], fill=(60, 60, 60), width=2)
    d.text((50, 8), 'Front elevations, same scale (%d px per block); grid every 10 blocks' % px,
           fill=(60, 60, 60), font=font(15))
    return img


def main():
    ours = []
    for path in sorted(glob.glob(os.path.join(HERE, '*.nbt'))):
        key = os.path.splitext(os.path.basename(path))[0]
        if key.startswith('city'):
            continue                                  # see render_city.py
        size, vox = load_vox(path)
        sub = '%d x %d footprint, %d tall (blocks)' % (size[0], size[2], size[1])
        label(iso(size, vox), TITLES.get(key, key), sub).save(os.path.join(HERE, key + '_iso.png'))
        label(elevation(size, vox, 5), TITLES.get(key, key) + ' - front', sub).save(os.path.join(HERE, key + '_front.png'))
        ours.append((key, size, vox))
        print('rendered', key)
    refs = []
    for title, z, m, key in REFS:
        size, vox = load_vox((z, m))
        refs.append((title, size, vox))
        if key in ('ref_radio_tower', 'ref_galactic_hq'):
            label(iso(size, vox, hw=3), title, '%d x %d, %d tall' % (size[0], size[2], size[1])).save(
                os.path.join(HERE, key + '_iso.png'))
        print('rendered', key)
    order = ['castelia_glass_office', 'galactic_stepped_hq', 'goldenrod_broadcast_tower',
             'saffron_apartments', 'celadon_department_store']
    items = [(r[0].replace(' (', '\n('), r[1], r[2]) for r in refs[:2]]
    for k in order:
        for key, size, vox in ours:
            if key == k:
                items.append((TITLES[k] + '\n%dx%d, h%d' % (size[0], size[2], size[1]), size, vox))
    lineup(items).save(os.path.join(HERE, 'lineup_with_cobbleverse.png'))
    print('rendered lineup')
    # every design (old and new) plus the low variants of the old ones, same scale
    allk = order + ['low_office_5f', 'low_galactic_3f', 'low_apartments_3f', 'low_dept_3f',
                    'kit_hotel', 'kit_small_office', 'kit_civic', 'kit_shopflat', 'kit_cafe', 'kit_townhouses',
                    'kit_warehouse', 'kit_plaza_lot', 'kit_park_lot', 'kit_promenade_lot',
                    'kit_gatehouse', 'kit_house', 'kit_barn', 'kit_shed']
    have = {k: (s_, v_) for k, s_, v_ in ours}
    items = [(TITLES[k].split('  ', 1)[-1] + chr(10) + '%dx%d, h%d' % (have[k][0][0], have[k][0][2], have[k][0][1]),
              have[k][0], have[k][1])
             for k in allk if k in have]
    rows = [items[:9], items[9:18], items[18:]]
    imgs = [lineup(r, px=3) for r in rows if r]
    W = max(i.width for i in imgs); H = sum(i.height for i in imgs)
    sheet = Image.new('RGB', (W, H), (246, 244, 238))
    y = 0
    for i in imgs:
        sheet.paste(i, (0, y)); y += i.height
    sheet.save(os.path.join(HERE, 'lineup_all_designs.png'))
    print('rendered all-designs lineup')


if __name__ == '__main__':
    main()
