"""Top-down plan and isometric view of city_demo.nbt (needs Pillow).

python render_city.py
"""
import json
import os

from PIL import Image, ImageDraw

from render_previews import HERE, colour, shade, font, iso, load_vox

BASE_COL = {'office': (70, 150, 210), 'galactic': (60, 70, 170), 'broadcast': (220, 120, 40),
            'apartments': (200, 140, 100), 'dept': (60, 120, 90)}


def plan(size, vox, layout, px=3):
    X, Y, Z = size
    top = {}
    for (x, y, z), n in vox.items():
        if (x, z) not in top or y > top[(x, z)][0]:
            top[(x, z)] = (y, n)
    img = Image.new('RGB', (X * px, Z * px + 70), (246, 244, 238))
    d = ImageDraw.Draw(img)
    for (x, z), (y, n) in top.items():
        f = 0.72 + 0.45 * min(1.0, y / 80.0)
        # simple hillshade: darker if the cell to the north-west is higher
        nw = top.get((x - 1, z - 1), (y, n))[0]
        if nw > y + 1:
            f *= 0.72
        d.rectangle([x * px, z * px, x * px + px - 1, z * px + px - 1], fill=shade(colour(n), f))
    for b in layout['buildings']:
        cx = (b['x'] + b['size'][0] / 2) * px
        cz = (b['z'] + b['size'][2] / 2) * px
        txt = '%s %s\nh%d' % (b['id'], b['base'][:4], b['size'][1])
        d.rectangle([cx - 30, cz - 15, cx + 30, cz + 15], fill=(255, 255, 255), outline=BASE_COL[b['base']], width=2)
        d.multiline_text((cx - 26, cz - 13), txt, fill=(20, 20, 20), font=font(11))
        # entrance arrow on the street side
        ex = cx
        ez = b['z'] * px - 4 if b['faces'] == 'north' else (b['z'] + b['size'][2]) * px + 4
        d.polygon([(ex - 5, ez), (ex + 5, ez), (ex, ez + (-7 if b['faces'] == 'north' else 7))], fill=(200, 30, 30))
    yb = Z * px + 8
    d.text((8, yb), 'city_demo.nbt - %d x %d blocks, %d buildings, plan view (north up). Red arrows = entrances.'
           % (X, Z, len(layout['buildings'])), fill=(30, 30, 30), font=font(15))
    x = 8
    for k, c in BASE_COL.items():
        d.rectangle([x, yb + 30, x + 14, yb + 44], fill=(255, 255, 255), outline=c, width=3)
        d.text((x + 20, yb + 30), k, fill=(30, 30, 30), font=font(13))
        x += 130
    return img


def main():
    size, vox = load_vox(os.path.join(HERE, 'city_demo.nbt'))
    layout = json.load(open(os.path.join(HERE, 'city_demo_layout.json')))
    plan(size, vox, layout).save(os.path.join(HERE, 'city_demo_plan.png'))
    print('plan done')
    iso(size, vox, hw=3).save(os.path.join(HERE, 'city_demo_iso.png'))
    print('iso done')


if __name__ == '__main__':
    main()
