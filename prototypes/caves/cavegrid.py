"""Grid caves: a 3D grid of 10 x 10 x 7 block spaces, drawn floor by floor, checked and rendered.

One character per space:
  #  rock            .  floor            o  open air over the space below
  ~  pool            f  pool under a waterfall (open air above it, up to the pool it falls from)
  =  bridge          H  ledge half a floor up        s  steps between floor and ledge
  ^ v < >  stairs climbing one floor that way        E  door to a cave route        *  item
  b  overlook: floor that looks out into the tall room beside it, over a rail

A floor space beside open air ('o') on its own floor has a rock wall between them, unless it is an overlook ('b').
"""
from collections import deque
D = {'^': (0, -1), 'v': (0, 1), '<': (-1, 0), '>': (1, 0)}
WALK = set('.H=sE*b'); WATER = set('~f')


RUINS = {'Overgrown trial ruins': 'cobblemon:ruins/overgrown_trial_ruins', 'Fossil skeleton': 'fossil'}


class Cave:
    offset = (0, 0)      # blocks the map is shifted from the middle of its cave route

    def __init__(self, key, title, w, h, floors):
        self.key, self.title, self.w, self.h = key, title, w, h
        self.floors = floors                      # bottom to top; None = only the air of the rooms under it
        self.g = [[['#'] * w for _ in range(h)] for _ in floors]
        self.ruins, self.falls, self.doors, self.notes = [], [], [], []

    def at(self, z, x, y):
        return self.g[z][y][x] if 0 <= z < len(self.g) and 0 <= x < self.w and 0 <= y < self.h else '#'

    def box(self, z, x0, y0, x1, y1, ch='.', tall=1):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.g[z][y][x] = ch
                for t in range(1, tall):
                    if self.g[z + t][y][x] == '#': self.g[z + t][y][x] = 'o'

    def path(self, z, *pts, ch='.'):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            assert x0 == x1 or y0 == y1, (pts, 'bend')
            self.box(z, min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1), ch)

    def stair(self, z, x, y, d):
        self.g[z][y][x] = d; self.g[z + 1][y][x] = 'o'

    def fall(self, lo, hi, cells):
        for x, y in cells:
            self.g[lo][y][x] = 'f'
            for z in range(lo + 1, hi + 1): self.g[z][y][x] = 'o'
            self.falls.append((lo, hi, x, y))

    def door(self, z, x, y, label):
        self.g[z][y][x] = 'E'; self.doors.append((z, x, y, label))

    def item(self, z, x, y): self.g[z][y][x] = '*'

    def ruin(self, z, x0, y0, x1, y1, name, blocks):
        """blocks = the ruin's width, depth and height; an inner margin of 4 blocks of wall is kept all round."""
        self.ruins.append((z, x0, y0, x1, y1, name, blocks))

    # ---------------------------------------------------------------- checks
    def edges(self, n, swim):
        z, x, y = n; c = self.at(z, x, y); out = []
        ok = lambda q: q in WALK or (swim and q in WATER)
        if c in D:
            dx, dy = D[c]
            for m in ((z, x - dx, y - dy), (z + 1, x + dx, y + dy)):
                if ok(self.at(*m)) or self.at(*m) in D: out.append(m)
            return out
        for dx, dy in D.values():
            q = self.at(z, x + dx, y + dy)
            if q in D:
                if D[q] == (dx, dy): out.append((z, x + dx, y + dy))           # step on at its foot
            elif ok(q) and {c, q} != {'.', 'H'}: out.append((z, x + dx, y + dy))
            below = self.at(z - 1, x + dx, y + dy)
            if below in D and D[below] == (-dx, -dy): out.append((z - 1, x + dx, y + dy))   # and at its head
        if swim and c in WATER:
            for lo, hi, fx, fy in self.falls:
                if c == 'f' and (z, x, y) == (lo, fx, fy):
                    out += [(hi, fx + dx, fy + dy) for dx, dy in D.values() if self.at(hi, fx + dx, fy + dy) == '~']
                if z == hi and abs(x - fx) + abs(y - fy) == 1: out.append((lo, fx, fy))
        return out

    def flood(self, start, swim):
        prev = {start: None}; q = deque([start])
        while q:
            n = q.popleft()
            for m in self.edges(n, swim):
                if m not in prev: prev[m] = n; q.append(m)
        return prev

    def settle(self):
        """Rock put down in a tall room stands to its ceiling."""
        for z in range(1, len(self.g)):
            for y in range(self.h):
                for x in range(self.w):
                    if self.g[z][y][x] == 'o' and self.g[z - 1][y][x] == '#': self.g[z][y][x] = '#'

    def check(self):
        self.settle()
        bad = []; cells = [(z, x, y, self.at(z, x, y)) for z in range(len(self.g)) for y in range(self.h) for x in range(self.w)]
        S = self.doors[0][:3]; dry, wet = self.flood(S, False), self.flood(S, True)
        for z, x, y, c in cells:
            w = (self.floors[z], x, y)
            if (c in WALK or c in D or c in WATER) and (z, x, y) not in wet: bad.append(f'{w} {c} can never be reached')
            if c in WATER and z and self.at(z - 1, x, y) != '#': bad.append(f'{w} pool has no rock under it')
            if c in 'o=' and z and self.at(z - 1, x, y) == '#': bad.append(f'{w} {c} has rock under it, not air')
            if c in D:
                dx, dy = D[c]
                if self.at(z, x - dx, y - dy) not in WALK: bad.append(f'{w} stairs have no foot')
                if self.at(z + 1, x + dx, y + dy) not in WALK: bad.append(f'{w} stairs have no head')
                if self.at(z + 1, x, y) != 'o': bad.append(f'{w} stairs have no headroom')
            if c == 'b' and not any(self.at(z, x + a, y + b) == 'o' for a, b in D.values()): bad.append(f'{w} overlook has nothing to look out on')
            if c in '~f' and any(self.at(z, x + a, y + b) == 'o' and (z, x + a, y + b) not in
                                 [(q, fx, fy) for lo, hi, fx, fy in self.falls for q in range(lo + 1, hi + 1)] for a, b in D.values()):
                bad.append(f'{w} pool would spill into open air')
            if c in WALK and c != 'E' and (x in (0, self.w - 1) or y in (0, self.h - 1)): bad.append(f'{w} breaks the outer wall')
        for lo, hi, x, y in self.falls:
            if not any(self.at(hi, x + a, y + b) == '~' for a, b in D.values()): bad.append(f'waterfall {x},{y} has no pool above')
            if self.at(lo, x, y) != 'f' or any(self.at(q, x, y) != 'o' for q in range(lo + 1, hi + 1)): bad.append(f'waterfall {x},{y} is blocked')
        for z, x, y, l in self.doors:
            if (z, x, y) not in dry: bad.append(f'door {l} needs swimming')
        for z, x0, y0, x1, y1, n, (bw, bd, bh) in self.ruins:
            room = ((x1 - x0 + 1) * 10 - 4, (y1 - y0 + 1) * 10 - 4)
            if min(room) < min(bw, bd) or max(room) < max(bw, bd): bad.append(f'{n}: {bw}x{bd} in a {room} room')
            need = 1 + max(0, -(-(bh - 5) // 7))
            for y in range(y0, y1 + 1):
                for x in range(x0, x1 + 1):
                    if self.at(z, x, y) not in '.Hb': bad.append(f'{n}: ({x},{y}) is {self.at(z, x, y)}')
                    for t in range(1, need):
                        if self.at(z + t, x, y) != 'o': bad.append(f'{n}: ({x},{y}) is not {need} floors tall'); break
        self.main = []
        n = self.doors[1][:3] if len(self.doors) > 1 else S
        while n in dry and n is not None: self.main.append(n); n = dry[n]
        walk = [(z, x, y) for z, x, y, c in cells if c in WALK or c in D]
        pub = [(z, x, y) for z, x, y, c in cells if c != '#']
        hidden = [n for n in walk if n not in dry]
        xs, ys = [p[1] for p in pub], [p[2] for p in pub]
        self.stats = dict(blocks=f'{(max(xs) - min(xs) + 1) * 10} x {(max(ys) - min(ys) + 1) * 10} x {len(self.floors) * 7}',
                          floor_spaces=len(walk), main_path=len(self.main) * 10, swim_only=len(hidden),
                          off_path=f'{100 * (1 - len(self.main) / len(walk)):.0f}%')
        return bad

    # ---------------------------------------------------------------- output
    def write(self, f):
        with open(f, 'w', encoding='utf8', newline='\n') as o:
            o.write(f'# {self.title}: {self.w} x {self.h} spaces of 10 x 10 x 7 blocks, top floor first\n')
            for z in reversed(range(len(self.g))):
                o.write(f'\n[{z}] {self.floors[z] or "open air"}\n' + '\n'.join(''.join(r) for r in self.g[z]) + '\n')
            X = self.doors
            o.write('\n' + ''.join(f'! door {z} {x} {y} {l}\n' for z, x, y, l in X) + f'! offset {self.offset[0]} {self.offset[1]}\n'
                    + ''.join(f'! ruin {r[0]} {r[1]} {r[2]} {r[3]} {r[4]} {RUINS.get(r[5], "none")}\n' for r in self.ruins)
                    + ''.join(f'! lamp {z} {x} {y}\n' for z, x, y in self.main[1::2]))
            o.write('\n# ruins\n' + ''.join(f'{i} [{r[0]}] {r[1]},{r[2]} {r[3]},{r[4]} {r[5]}\n' for i, r in enumerate(self.ruins, 1)))

    def render(self, f):
        from PIL import Image, ImageDraw, ImageFont
        fnt = lambda s, b='': ImageFont.truetype(f'C:/Windows/Fonts/arial{b}.ttf', s)
        P = 24 if self.w <= 24 else 20
        zs = [z for z in reversed(range(len(self.g))) if any(c not in '#o' for r in self.g[z] for c in r)]
        pw, ph = self.w * P + 30, self.h * P + 46; cols = 2 if self.w * P < 900 else 2
        rows = -(-len(zs) // cols); leg = 40 + 24 * len(self.ruins)
        W = cols * pw + 30; H = 64 + rows * ph + max(leg, 220) + 20
        im = Image.new('RGB', (W, H), '#f4f1ea'); d = ImageDraw.Draw(im)
        d.text((30, 16), self.title, fill='#222', font=fnt(28, 'bd'))
        col = {'#': '#4a443e', '.': '#cbb994', 'o': '#7d7364', '~': '#4d9bd6', 'f': '#a8dcf7', '=': '#a0683a', 'H': '#e6dab8', 's': '#d8c8a0', 'E': '#5bb85b', '*': '#cbb994', 'b': '#cbb994'}
        col.update({k: '#e2a03f' for k in D})
        for i, z in enumerate(zs):
            X, Y = 30 + i % cols * pw, 64 + i // cols * ph
            d.text((X, Y), f'{self.floors[z]}', fill='#222', font=fnt(18, 'bd'))
            Y += 28; on = {(x, y) for q, x, y in self.main if q == z}
            for y in range(self.h):
                for x in range(self.w):
                    c = self.at(z, x, y); a, b = X + x * P, Y + y * P
                    d.rectangle([a, b, a + P - 1, b + P - 1], fill=col[c])
                    if c in D:
                        dx, dy = D[c]; m = P // 2; k = P // 3; cx, cy = a + m, b + m
                        d.polygon([(cx + dx * k, cy + dy * k), (cx - dx * k + dy * k, cy - dy * k + dx * k), (cx - dx * k - dy * k, cy - dy * k - dx * k)], fill='#5a2d00')
                    if c == '*': d.ellipse([a + 5, b + 5, a + P - 6, b + P - 6], fill='#d8443c')
                    if c == '=': [d.line([a, b + t, a + P - 1, b + t], fill='#6d4422') for t in range(3, P, 5)]
                    if c == 'f': [d.line([a + t, b, a + t, b + P - 1], fill='white', width=2) for t in range(3, P, 6)]
                    if c == 'o':
                        [d.point((a + s, b + t), fill='#9a907f') for s in range(3, P, 6) for t in range(3, P, 6)]
                    if c == 's': [d.line([a + t, b + 2, a + t, b + P - 3], fill='#8a7444') for t in range(3, P, 4)]
                    if c == 'H': d.rectangle([a, b, a + P - 1, b + P - 1], outline='#cdbf98')
                    if (x, y) in on and c not in D: d.ellipse([a + P // 2 - 3, b + P // 2 - 3, a + P // 2 + 3, b + P // 2 + 3], fill='#c8217e')
            for y in range(self.h):      # walls between floors and open air, and the rails of overlooks
                for x in range(self.w):
                    c = self.at(z, x, y)
                    if c not in WALK: continue
                    for dx, dy in D.values():
                        if self.at(z, x + dx, y + dy) != 'o' or self.at(z - 1, x + dx, y + dy) in D: continue
                        a, b, e, g = X + x * P, Y + y * P, X + x * P + P - 1, Y + y * P + P - 1
                        ln = (e, b, e, g) if dx == 1 else (a, b, a, g) if dx == -1 else (a, g, e, g) if dy == 1 else (a, b, e, b)
                        if c == 'b':
                            for t in range(0, P, 6): d.ellipse([ln[0] + (t if dy else 0) - 2, ln[1] + (t if dx else 0) - 2, ln[0] + (t if dy else 0) + 2, ln[1] + (t if dx else 0) + 2], fill='#8a4b1c')
                        elif c != '=': d.line(ln, fill='#1e1a17', width=5)
            for n, r in enumerate(self.ruins, 1):
                if r[0] == z:
                    a, b, e, g = X + r[1] * P, Y + r[2] * P, X + (r[3] + 1) * P - 1, Y + (r[4] + 1) * P - 1
                    d.rectangle([a + 1, b + 1, e - 1, g - 1], outline='#6a3fa0', width=3); t = str(n)
                    d.text(((a + e) / 2, (b + g) / 2), t, fill='#6a3fa0', font=fnt(20, 'bd'), anchor='mm')
            for q, x, y, l in self.doors:
                if q == z:
                    tx = min(max(X + x * P + P // 2, X + 60), X + self.w * P - 60); ty = Y + y * P + (P // 2 if x in (0, self.w - 1) else (P + P // 2 if y == 0 else -P // 2))
                    if x == 0: tx = X + P + 4; an = 'lm'; ty -= P
                    elif x == self.w - 1: tx = X + x * P - 4; an = 'rm'; ty -= P
                    else: an = 'mm'; tx += P * 3 + 10 if tx < X + self.w * P - 170 else -P * 3 - 10; ty = Y + y * P + P // 2
                    d.text((tx, ty), l, fill='white', font=fnt(15, 'bd'), anchor=an, stroke_width=2, stroke_fill='#2b5a2b')
        y0 = 64 + rows * ph + 6
        key = [('.', 'Floor'), ('H', 'Raised ledge, with steps'), ('o', 'Upper part of a tall room'), ('~', 'Pool'), ('f', 'Waterfall'), ('=', 'Bridge'), ('^', 'Stairs, pointing up'), ('E', 'Way in or out'), ('*', 'Item'), ('b', 'Overlook, with a rail')]
        for i, (c, t) in enumerate(key):
            a, b = 30 + i // 6 * 230, y0 + i % 6 * 28
            d.rectangle([a, b, a + 20, b + 20], fill=col[c])
            if c == '*': d.ellipse([a + 4, b + 4, a + 16, b + 16], fill='#d8443c')
            if c == '^': d.polygon([(a + 10, b + 3), (a + 3, b + 17), (a + 17, b + 17)], fill='#5a2d00')
            d.text((a + 28, b + 1), t, fill='#222', font=fnt(16))
        d.line([262, y0 + 5 * 28 + 10, 280, y0 + 5 * 28 + 10], fill='#1e1a17', width=5); d.text((288, y0 + 5 * 28 + 1), 'Wall', fill='#222', font=fnt(16))
        d.ellipse([267, y0 + 4 * 28 + 6, 275, y0 + 4 * 28 + 14], fill='#c8217e'); d.text((288, y0 + 4 * 28 + 1), 'Main path, lit', fill='#222', font=fnt(16))
        d.text((500, y0), 'Ruins', fill='#222', font=fnt(16, 'bd'))
        for i, r in enumerate(self.ruins, 1): d.text((500, y0 + i * 24), f'{i}. {r[5]}', fill='#222', font=fnt(16))
        d.text((30, y0 + 6 * 28 + 6), f'{self.stats["blocks"]} blocks. Each square is 10 x 10 blocks, each floor 7 tall.', fill='#555', font=fnt(15))
        im.save(f)
