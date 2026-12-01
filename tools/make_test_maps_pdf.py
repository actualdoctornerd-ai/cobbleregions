"""Collect the test-world terrain maps into one PDF: docs/test-world-maps.pdf"""
from pathlib import Path
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A3, landscape
from reportlab.lib.styles import ParagraphStyle
from reportlab.platypus import Paragraph
from reportlab.lib.utils import ImageReader
D = Path('run-preview/world/cobbleregions'); out = Path('docs/test-world-maps.pdf')
W, H = landscape(A3)
c = canvas.Canvas(str(out), pagesize=(W, H)); c.setTitle('Cobble Regions test world maps')
st = ParagraphStyle('p', fontName='Helvetica', fontSize=11, leading=14.5)
def para(t, x, top, w, size=11):
    p = Paragraph(t, ParagraphStyle('q', parent=st, fontSize=size, leading=size * 1.3)); _, h = p.wrap(w, 2000); p.drawOn(c, x, top - h); return top - h
key = ('<b>Key</b> (terrain view, real generated heights): blue = water, darker = deeper; green to brown to white = higher ground; '
       '<b>grey squares</b> towns; <b>white lines</b> roads; <b>black lines</b> cave-route tunnels; light specks in the sea = small natural islands and sky islands.')
pages = [
 ('Kanto + Johto', 'preview_terrain_0_0_r8800.png', 'Centred on the world origin; 17,600 blocks across, 40 blocks per pixel. Johto (west) and Kanto (east) joined at Route 27; Sinnoh\'s south coast is visible top right.',
  ['Mountain spine and Mt. Silver range generate as high ground; Rock Tunnel and Diglett\'s Cave tunnels are in place.',
   'Spot checks in the world: towns flattened (Pallet y=65, Pewter y=68) with plains villages; Lake of Rage holds water from y=110 to its level 118; Route 12-15 painted as dirt path at its graded height; Rock Tunnel floor y=93 under y=162 mountains, Ice Path floor y=64 under y=144.',
   'Small inland lakes: some low-lying land dips just below sea level (see open issues).']),
 ('Sinnoh', 'preview_terrain_6560_-12640_r6000.png', 'North of Kanto; 12,000 blocks across, 30 blocks per pixel.',
  ['Mt. Coronet forms the central north-south spine; the northern islands and the Battle Zone sit around it.',
   'Routes follow the atlas layout, including the Mt. Coronet passages.']),
 ('Hoenn', 'preview_terrain_-1920_11680_r7000.png', 'South of Johto; 14,000 blocks across, 34 blocks per pixel.',
  ['Main island with the Route 111 desert and volcanic interior, rivers, and the eastern island chain (Mossdeep, Sootopolis, Ever Grande).',
   'Pacifidlog (a town on the water) is not included.']),
 ('Unova', 'preview_terrain_18960_0_r6400.png', 'East of Kanto; 12,800 blocks across, 30 blocks per pixel.',
  ['The straight water channels in the atlas now generate as land with meandering rivers.',
   'Most noticeable inland-lake issue of the four (see open issues). No COBBLEVERSE gyms or legendary structures exist for Unova.']),
]
for name, img, sub, notes in pages:
    c.setFont('Helvetica-Bold', 26); c.drawString(36, H - 50, name)
    para(sub, 36, H - 62, W - 72, 12)
    im = ImageReader(str(D / img)); iw, ih = im.getSize(); size = H - 150
    c.drawImage(im, 36, H - 95 - size, width=size, height=size * ih / iw)
    x = 36 + size + 30; y = H - 100
    y = para(key, x, y, W - x - 36, 10.5) - 14
    c.setFont('Helvetica-Bold', 13); c.drawString(x, y, 'What this shows'); y -= 8
    for n in notes: y = para('&bull; ' + n, x, y, W - x - 36, 11) - 6
    y -= 10; c.setFont('Helvetica-Bold', 13); c.drawString(x, y, 'Open issues (all regions)'); y -= 8
    for n in ['Roads follow the atlas\'s schematic straight lines and right-angle turns, so they read as rectangles; they need more meander and rounded corners.',
              'Land at the lowest elevation level sits so close to sea level that natural variation dips it below, leaving many small inland lakes.',
              'This test server has no COBBLEVERSE: gyms, leagues and legendary structures were not placed (villages were). Checking them needs the real pack.']:
        y = para('&bull; ' + n, x, y, W - x - 36, 11) - 6
    c.setFont('Helvetica', 9); c.drawString(36, 22, 'Cobble Regions test world, generated from the converted Pokemon region atlas (960 blocks per atlas unit, 80-block tiles). Terralith + COBBLEVERSE terrain pack, C2ME.')
    c.showPage()
c.save(); print(out)
