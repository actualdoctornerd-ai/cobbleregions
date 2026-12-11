"""What the cave maps are drawn with (C-31). Squares are the game's own tiles; a cave is drawn floor by floor with boxes of
marks (# rock, . floor, ~ water, = a raised pool, 1-9 floor raised that many blocks, M a column of rock, r R boulders), and written to data/cobbleregions/caves. Boulders and lamps are strewn by rule: boulders
along the walls of wide rooms, a lamp on the floor by a wall every few squares."""
import os, random, zlib
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'data', 'cobbleregions', 'caves')
SMALL, BIG = 'template=minecraft:underwater_ruin/%s', 'template=minecraft:underwater_ruin/big_%s'


class Cave:
    def __init__(self, name, title, w, h, cell, heights):
        self.name, self.title, self.w, self.h, self.cell, self.heights = name, title, w, h, cell, heights
        self.g = [[['#'] * w for _ in range(h)] for _ in heights]
        self.doors, self.ramps, self.ruins, self.bridges, self.spirals = [], [], [], [], []

    def box(self, f, *boxes, ch='.'):
        """Each box (x0, y0, x1, y1), ends included."""
        for x0, y0, x1, y1 in boxes:
            for y in range(y0, y1 + 1):
                for x in range(x0, x1 + 1): self.g[f][y][x] = ch

    def door(self, f, x, y, what): self.doors.append((f, x, y, what))
    def ramp(self, *r): self.ramps.append(r)          # x, y, height, x, y, height
    def bridge(self, *b): self.bridges.append(b)      # x, y, x, y, the height walked at
    def ruin(self, f, x0, y0, x1, y1, what): self.ruins.append((f, x0, y0, x1, y1, what))

    def turned(self):
        """A quarter turn left: what was east is north."""
        c = Cave(self.name, self.title, self.h, self.w, self.cell, self.heights)
        t = lambda x, y: (y, self.w - 1 - x)
        for f, g in enumerate(self.g):
            for y in range(self.h):
                for x in range(self.w): a, b = t(x, y); c.g[f][b][a] = g[y][x]
        c.doors = [(f, *t(x, y), s) for f, x, y, s in self.doors]
        c.ramps = [(*t(x, y), h, *t(u, v), k) for x, y, h, u, v, k in self.ramps]
        c.bridges = [(*t(x, y), *t(u, v), h) for x, y, u, v, h in self.bridges]
        c.spirals = [(*t(x, y), h, k, dy, -dx) for x, y, h, k, dx, dy in self.spirals]
        for f, x0, y0, x1, y1, s in self.ruins: (a, b), (u, v) = t(x0, y1), t(x1, y0); c.ruins.append((f, min(a, u), min(b, v), max(a, u), max(b, v), s))
        return c

    def mirrored(self, f):
        self.g[f] = [r[::-1] for r in self.g[f]]

    def busy(self, f, x, y, m=1.5):
        for d in self.doors:
            if d[0] == f and max(abs(d[1] - x), abs(d[2] - y)) <= 3: return True
        for r in self.ruins:
            if r[0] == f and r[1] - m <= x <= r[3] + m and r[2] - m <= y <= r[4] + m: return True
        if any(abs(s[0] - x) <= 5 and abs(s[1] - y) <= 5 for s in self.spirals): return True
        for a, b, c, d in [(r[0], r[1], r[3], r[4]) for r in self.ramps] + [b[:4] for b in self.bridges]:
            dx, dy = c - a, d - b
            t = max(0, min(1, ((x - a) * dx + (y - b) * dy) / (dx * dx + dy * dy)))
            if abs(a + dx * t - x) + abs(b + dy * t - y) <= m + 1.5: return True
        return False

    def write(self, lamp_every=7):
        rnd = random.Random(zlib.crc32(self.name.encode()))
        at = lambda f, x, y: self.g[f][y][x] if 0 <= x < self.w and 0 <= y < self.h else '#'
        near = [(1, 0), (-1, 0), (0, 1), (0, -1)]
        lamps = []
        for f in range(len(self.heights)):
            for y in range(self.h):
                for x in range(self.w):
                    if at(f, x, y) not in '.123456789' or self.busy(f, x, y): continue
                    walls = sum(at(f, x + a, y + b) in '#M' for a, b in near)
                    wide = sum(at(f, x + a, y + b) not in '#M' for a in (-1, 0, 1) for b in (-1, 0, 1))
                    away = next(((-a, -b) for a, b in near if at(f, x + a, y + b) in '#M'), (0, 0))
                    if walls == 1 and wide >= 6 and all(at(f, x + away[0] * k, y + away[1] * k) in '.123456789' for k in (1, 2, 3)) and rnd.random() < 0.09: self.g[f][y][x] = 'r'
                    elif walls >= 1 and not any(l[0] == f and abs(l[1] - x) + abs(l[2] - y) < lamp_every for l in lamps): lamps.append((f, x, y))
        n = lambda v: '%g' % v
        with open(os.path.join(OUT, self.name + '.txt'), 'w', encoding='utf8', newline='\n') as o:
            o.write(f'# {self.title}, from prototypes/caves. Spaces of {self.cell} x {self.cell} blocks; [floor] its height over the bottom one.\ncell {self.cell}\n')
            for f, h in enumerate(self.heights): o.write(f'\n[{f}] {h} floor {f}\n' + '\n'.join(''.join(r) for r in self.g[f]) + '\n')
            o.write('\n')
            for d in self.doors: o.write('! door %d %d %d %s\n' % d)
            for r in self.ramps: o.write('! ramp ' + ' '.join(n(v) for v in r) + '\n')
            for b in self.bridges: o.write('! bridge ' + ' '.join(n(v) for v in b) + '\n')
            for r in self.spirals: o.write('! spiral ' + ' '.join(n(v) for v in r) + '\n')
            for r in self.ruins: o.write('! ruin %d %d %d %d %d %s\n' % r)
            for l in lamps: o.write('! lamp %d %d %d\n' % l)
