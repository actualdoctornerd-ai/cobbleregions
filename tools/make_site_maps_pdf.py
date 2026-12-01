"""Collect structure-check site maps into a PDF.  python make_site_maps_pdf.py <world/cobbleregions/structure-check> <server log> <out.pdf>"""
import re, sys
from pathlib import Path
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A3, landscape
from reportlab.lib.utils import ImageReader
D, LOG, OUT = Path(sys.argv[1]), Path(sys.argv[2]).read_text(encoding='utf-8', errors='replace'), sys.argv[3]
report = (D / 'report.md').read_text(encoding='utf-8')
placement = {}
for m in re.finditer(r'\[Cobble Regions\] ([^:]+): (cobbleverse:[a-z_/]+) placed (in place of a village house|beside the village[^(]*)', LOG):
    placement.setdefault(m.group(1), []).append(f"{m.group(2).split(':')[1]} {'replaces a house' if 'in place' in m.group(3) else 'beside the village'}")
sites = []
for s in report.split('\n## ')[1:]:
    name = s.split(' (chunk')[0]
    built = re.findall(r'- built: `([^`]+)`', s)
    vm = re.search(r'built: `((?:bca:village/|minecraft:village_)[a-z_]+)`[^\n]*\n  - pieces: \{([^}]*)\}', s)
    cap = re.search(r'max (\d+) buildings', s)
    line2 = ''
    if vm:
        body = vm.group(2)
        d = {k.strip(): int(v) for k, v in (p.rsplit('=', 1) for p in body.split(', '))}
        n = sum(v for k, v in d.items() if re.search(r'/(structures|one_off|centers|houses|town_centers)/', k)) + len(placement.get(name, []))
        pc = 'Pokemon Center' if ('pokecenter' in body or 'nurse_joy' in body) else 'NO Pokemon Center'
        mart = 'Mega Mart' if 'department_store' in body else 'Pokemart' if 'pokemart' in body else 'NO Pokemart'
        line2 = f"{vm.group(1).split('/')[-1]} · {n} buildings{' (cap ' + cap.group(1) + ')' if cap else ''} · {pc} · {mart}"
    line3 = '; '.join(placement.get(name, [])) or ', '.join(b.split(':')[1] for b in built if 'village' not in b)
    kind = 0 if vm else 1
    sites.append((kind, name, line2, line3, D / s.split('- map: ')[1].split('\n')[0]))
sites.sort(key=lambda t: (t[0], t[1]))
W, H = landscape(A3); c = canvas.Canvas(OUT, pagesize=(W, H)); c.setTitle('Cobble Regions structure check: COBBLEVERSE site maps')
cols, rows = 3, 2; cw, ch = (W - 72) / cols, (H - 90) / rows
c.setFont('Helvetica-Bold', 22); c.drawString(36, H - 44, 'COBBLEVERSE structure check: site maps')
c.setFont('Helvetica', 11)
c.drawString(36, H - 62, f'{len(sites)} sites generated headless with the full COBBLEVERSE pack + Cobble Regions. Outlines: red = first structure, white = second, magenta = third (labels in each map).')
c.showPage()
for i, (kind, name, l2, l3, img) in enumerate(sites):
    if i % (cols * rows) == 0 and i: c.showPage()
    k = i % (cols * rows); x = 36 + (k % cols) * cw; ytop = H - 36 - (k // cols) * ch
    c.setFont('Helvetica-Bold', 13); c.drawString(x, ytop - 12, name)
    c.setFont('Helvetica', 8.5); c.drawString(x, ytop - 25, l2[:110]); c.drawString(x, ytop - 36, l3[:110])
    if img.exists():
        im = ImageReader(str(img)); iw, ih = im.getSize(); s = min((cw - 14) / iw, (ch - 50) / ih)
        c.drawImage(im, x, ytop - 42 - ih * s, width=iw * s, height=ih * s)
c.save(); print(OUT, len(sites))
