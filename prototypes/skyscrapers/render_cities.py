"""Top-down plans of cities/<city>.nbt (needs Pillow): cities/<city>_plan.png and
cities/overview.png (all cities side by side at the same scale).

python render_cities.py
"""
import glob
import json
import os

from PIL import Image, ImageDraw

from render_previews import HERE, colour, shade, font, load_vox

OUT = os.path.join(HERE, 'cities')


def plan(path, px=2):
    size, vox = load_vox(path)
    rep = json.load(open(path[:-4] + '_placements.json'))
    X, Y, Z = size
    top = {}
    for (x, y, z), n in vox.items():
        if (x, z) not in top or y > top[(x, z)][0]:
            top[(x, z)] = (y, n)
    img = Image.new('RGB', (X * px, Z * px + 40), (246, 244, 238))
    d = ImageDraw.Draw(img)
    for (x, z), (y, n) in top.items():
        f = 0.72 + 0.45 * min(1.0, y / 80.0)
        if top.get((x - 1, z - 1), (y, n))[0] > y + 1:
            f *= 0.72
        d.rectangle([x * px, z * px, x * px + px - 1, z * px + px - 1], fill=shade(colour(n), f))
    for b in rep['buildings']:
        d.rectangle([b['x'] * px, b['z'] * px, (b['x'] + b['w']) * px - 1, (b['z'] + b['d']) * px - 1],
                    outline=(40, 90, 170), width=1)
    for s in rep['specials']:
        col = (200, 40, 40) if s['as'].startswith('placeholder') else (30, 140, 60)
        d.rectangle([s['x'] * px, s['z'] * px, (s['x'] + s['w']) * px - 1, (s['z'] + s['d']) * px - 1], outline=col, width=2)
        d.text((s['x'] * px + 3, s['z'] * px + 2), s['id'], fill=col, font=font(11))
    d.text((6, Z * px + 6), '%s - %d x %d x %d; blue = kit buildings, green = specials built, red = placeholder plots'
           % (rep['city'], X, Y, Z), fill=(30, 30, 30), font=font(13))
    return img


def main():
    imgs = []
    for path in sorted(glob.glob(os.path.join(OUT, '*.nbt'))):
        im = plan(path)
        im.save(path[:-4] + '_plan.png')
        imgs.append(im)
        print('plan', os.path.basename(path))
    cols = 5
    cw = max(i.width for i in imgs); ch = max(i.height for i in imgs)
    sheet = Image.new('RGB', (cols * cw, ((len(imgs) + cols - 1) // cols) * ch), (246, 244, 238))
    for k, im in enumerate(imgs):
        sheet.paste(im, ((k % cols) * cw, (k // cols) * ch))
    sheet.thumbnail((3200, 3200))
    sheet.save(os.path.join(OUT, 'overview.png'))


if __name__ == '__main__':
    main()
