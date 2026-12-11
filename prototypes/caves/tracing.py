"""Cave maps from the games' own floors (C-31): floors/*.txt hold them tile by tile, and each cave here says which of them
it is made of, how they lie beside and over each other, and where the games' ladders and doors join them.

A floor's marks: '#' rock, '.' floor, '~' water, 'X' a waterfall, 's' steps (the north end higher), '<' '>' steps to a side
(pointing up them), 'B' a bridge, 'r' a boulder. Rooms joined by steps stand at different heights; a cliff between two
of them is drawn open, the upper room's floor ending at its edge. Where the games have a ladder there are winding stairs,
dug where both floors have rock to spare, with a passage to the place the ladder has. What can't be reached is filled in."""
import heapq, math, os, random, sys, zlib
from kit import Cave
HERE = os.path.dirname(os.path.abspath(__file__))
OPEN = '.r'


def floor(name):
    with open(os.path.join(HERE, 'floors', name + '.txt'), encoding='utf8') as f: return [list(r) for r in f.read().split('\n') if r]


class Traced:
    def __init__(self, name, title, cell, levels, maps, links, doors, ruins=(), patch=(), boulders=False, turns=0, flip=False, stretch=1, step=4, rise=18):
        """maps: key -> (floor file, level, x, y); links: ((key, x, y), (key, x, y)); doors: (key, x, y, what);
        stretch: how many times as long the cave is north to south as the games have it; ruins: (key, wide, deep, what) anywhere there is room on that floor; patch: (key, mark, x0, y0, x1, y1)."""
        self.name, self.title, self.cell, self.turns, self.flip, self.stretch = name, title, cell, turns, flip, stretch
        t = {k: floor(m[0]) if isinstance(m[0], str) else [['#'] * m[0][0] for _ in range(m[0][1])] for k, m in maps.items()}
        for k, ch, x0, y0, x1, y1 in patch:
            for y in range(y0, y1 + 1):
                for x in range(x0, x1 + 1): t[k][y][x] = ch
        self.warn = []
        t = {k: [['.' if c == 'L' else c for c in r] for r in g] for k, g in t.items()}
        if boulders: t = {k: [['r' if c == 'B' else c for c in r] for r in g] for k, g in t.items()}   # (its bridges are boulders)
        keep = {d[:3] for d in doors} | {e for l in links for e in l[:2]}
        for k, g in t.items():
            for y, r in enumerate(g):
                for x, c in enumerate(r):
                    if c != 'X': continue
                    if self.near(g, x - 1, y) == 'X' and self.near(g, x + 1, y) == 'X' or any(self.near(g, x + s, y) == self.near(g, x + 2 * s, y) == 'X' for s in (-1, 1)): continue
                    # no fall, but a glint on the water, or a doorway's light
                    r[x] = '~' if any(self.near(g, x + a, y + b) == '~' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) else '.'
        for k, x, y, _ in doors:
            if self.near(t[k], x, y) not in OPEN: t[k][y][x] = '.'
        for l in links:
            for k, x, y in l[:2]:
                if t[k][y][x] not in OPEN: t[k][y][x] = '.'
        for g, k in ((g, k) for k, g in t.items()):
            seen = set()   # the rock's outside
            for y in range(len(g)):
                for x in range(len(g[0])):
                    if 0 < x < len(g[0]) - 1 and 0 < y < len(g) - 1 or g[y][x] not in OPEN or (x, y) in seen: continue
                    q, part = [(x, y)], {(x, y)}
                    while q:
                        a, b = q.pop()
                        for e in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                            if self.near(g, *e) in OPEN and e not in part: part.add(e); q.append(e)
                    seen |= part
                    if not any((k, *c) in keep for c in part):
                        for u, v in part: g[v][u] = '#'
        M = 9
        ox, oy = min(m[2] for m in maps.values()) - M, min(m[3] for m in maps.values()) - M
        w = max(m[2] + len(t[k][0]) for k, m in maps.items()) - ox + M
        h = max(m[3] + len(t[k]) for k, m in maps.items()) - oy + M
        self.sizes = {k: (len(g[0]), len(g)) for k, g in t.items()}
        at = {k: (m[1], m[2] - ox, m[3] - oy) for k, m in maps.items()}
        self.w, self.h, self.n = w, h, levels
        self.g = [[['#'] * w for _ in range(h)] for _ in range(levels)]
        self.home = [[[None] * w for _ in range(h)] for _ in range(levels)]
        for k, g in t.items():
            l, dx, dy = at[k]
            for y, r in enumerate(g):
                for x, c in enumerate(r):
                    if c != '#':
                        if self.g[l][y + dy][x + dx] != '#' and self.home[l][y + dy][x + dx] != k: self.warn.append(f'{k} overlaps at {x} {y}')
                        self.g[l][y + dy][x + dx] = c; self.home[l][y + dy][x + dx] = k
        spot = lambda p: (at[p[0]][0], p[1] + at[p[0]][1], p[2] + at[p[0]][2])
        self.doors = [(*spot(d), d[3]) for d in doors]
        self.links = [(spot(l[0]), spot(l[1])) for l in links]
        self.ramps, self.spirals, self.bridges = [], [], []
        self.rise = rise
        self.where = at
        self.rooms()
        self.reach()
        self.heights(step)
        self.cliffs()
        self.dig(step)
        self.widen()
        self.clear()
        self.ruins = self.ruin(ruins)

    @staticmethod
    def near(g, x, y): return g[y][x] if 0 <= y < len(g) and 0 <= x < len(g[0]) else '#'

    def rooms(self):
        """Numbers the rooms (floor) and pools (water): self.room[level][y][x], self.kind[number]."""
        self.room = [[[0] * self.w for _ in range(self.h)] for _ in range(self.n)]
        self.kind, self.level, self.cells = [None], [None], [[]]
        for l in range(self.n):
            for y in range(self.h):
                for x in range(self.w):
                    c = self.g[l][y][x]
                    if self.room[l][y][x] or c not in OPEN + '~XB': continue
                    same = OPEN if c in OPEN else c
                    i = len(self.kind); self.kind.append('floor' if c in OPEN else c); self.level.append(l); self.cells.append([])
                    q = [(x, y)]; self.room[l][y][x] = i
                    while q:
                        a, b = q.pop(); self.cells[i].append((a, b))
                        for u, v in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                            if self.near(self.g[l], u, v) in same and not self.room[l][v][u]: self.room[l][v][u] = i; q.append((u, v))

    def at(self, l, x, y): return self.room[l][y][x] if 0 <= x < self.w and 0 <= y < self.h else 0

    def joins(self):
        """(room, room, how much higher the first is or None, what)."""
        out = []
        for l in range(self.n):
            seen = set()
            for y in range(self.h):
                for x in range(self.w):
                    c = self.g[l][y][x]
                    if c == 's' and (x, y) not in seen:
                        a = b = y
                        while self.near(self.g[l], x, a - 1) == 's': a -= 1
                        while self.near(self.g[l], x, b + 1) == 's': b += 1
                        for d in (-1, 1):
                            e = a if d < 0 else b
                            k = next((k for k in range(1, 5) if self.near(self.g[l], x, e + d * k) != '#'), 0)
                            if k > 1 and self.near(self.g[l], x, e + d * k) in OPEN + '~':
                                if d < 0: a -= k - 1
                                else: b += k - 1
                        for k in range(a, b + 1): seen.add((x, k))
                        u, v = self.at(l, x, a - 1), self.at(l, x, b + 1)
                        if u and v and u != v and self.kind[u] == 'floor': out.append((u, v, 1, ('steps', l, x, b + (self.kind[v] == 'floor'), x, a - 1)))
                    elif c in '<>' and (x, y) not in seen:
                        a = b = x
                        while self.near(self.g[l], a - 1, y) == c: a -= 1
                        while self.near(self.g[l], b + 1, y) == c: b += 1
                        for k in range(a, b + 1): seen.add((k, y))
                        u, v = self.at(l, a - 1, y), self.at(l, b + 1, y)
                        if u and v and u != v:
                            out.append((u, v, 1, ('steps', l, b + 1, y, a - 1, y)) if c == '<' else (v, u, 1, ('steps', l, a - 1, y, b + 1, y)))
        for i in range(1, len(self.kind)):
            l = self.level[i]
            if self.kind[i] == 'B':
                xs, ys = [c[0] for c in self.cells[i]], [c[1] for c in self.cells[i]]
                a, b, c, d = min(xs), min(ys), max(xs), max(ys)
                wide = c - a >= d - b
                m = (b + d) // 2 if wide else (a + c) // 2
                rows = sorted(range(b, d + 1) if wide else range(a, c + 1), key=lambda k: abs(k - m))
                for m in rows:
                    ends = [(a - 1, m), (c + 1, m)] if wide else [(m, b - 1), (m, d + 1)]
                    if all(self.at(l, *e) and self.kind[self.at(l, *e)] == 'floor' for e in ends): break
                u, v = (self.at(l, *e) for e in ends)
                if u and v and self.kind[u] == self.kind[v] == 'floor':
                    out.append((u, v, 0, ('bridge', i, *ends[0], *ends[1])))
                    # the way on under it
                    under = sorted({self.at(l, x + p, y + q) for x, y in self.cells[i] for p, q in (((0, 1), (0, -1)) if wide else ((1, 0), (-1, 0)))} - {0, u, v})
                    under = [j for j in under if self.kind[j] in ('floor', '~')]
                    for j in under: out.append((u, j, 1, ('over', i)))
                    for j, k in zip(under, under[1:]): out.append((j, k, 0 if self.kind[j] == self.kind[k] else None, ('under' if self.kind[j] == self.kind[k] else 'shore', i)))
                continue
            for x, y in self.cells[i]:
                if self.kind[i] == '~':
                    for e in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                        j = self.at(l, *e)
                        if j and self.kind[j] == 'floor': out.append((j, i, None, ('shore',)))
                if self.kind[i] == 'X':
                    u, v = self.at(l, x, y - 1), self.at(l, x, y + 1)
                    if u and self.kind[u] == '~':
                        for k in range(y, self.h):
                            j = self.at(l, x, k)
                            if j and self.kind[j] == '~': out.append((u, j, 1, ('fall', i))); break
                            if j and self.kind[j] != 'X': break
        for p, q in self.links:
            u, v = self.at(*p), self.at(*q)
            out.append((u, v, 0 if p[0] == q[0] else None, ('link', p, q)))
        return list({(a, b, c, d[0] if d[0] == 'shore' else d): (a, b, c, d) for a, b, c, d in out}.values())

    def reach(self):
        """What can't be reached from a door becomes rock."""
        js = self.joins()
        seen, q = set(), [self.at(d[0], d[1], d[2]) for d in self.doors]
        while q:
            i = q.pop()
            if i in seen: continue
            seen.add(i)
            for a, b, _, w in js:
                if w[0] == 'over': continue
                if i == a: q.append(b)
                if i == b: q.append(a)
                if w[0] == 'fall' and i in (a, b): seen.add(w[1])
                if w[0] == 'bridge' and i in (a, b): seen.add(w[1])
        for p, q2 in self.links:
            for e in (p, q2):
                if self.at(*e) not in seen: self.warn.append(f'ladder out of reach at level {e[0]} {e[1]} {e[2]}')
        for i in range(1, len(self.kind)):
            if i not in seen:
                if len(self.cells[i]) > 25 and self.kind[i] == 'floor': self.warn.append(f'{len(self.cells[i])} squares out of reach on level {self.level[i]} by {self.local(self.level[i], *self.cells[i][0])}')
                for x, y in self.cells[i]: self.g[self.level[i]][y][x] = '#'; self.room[self.level[i]][y][x] = 0
        self.js = [j for j in js if j[0] in seen and j[1] in seen]
        self.live = seen

    def local(self, l, x, y):
        k = self.home[l][y][x]
        return (k, x - self.where[k][1], y - self.where[k][2]) if k else (x, y)

    def heights(self, step):
        """How high each room stands over its level, in steps: the games' stairs and falls say."""
        # the least heights that keep every stair and fall going the right way, and bridges and doors level
        self.step = step
        top = 9 // step
        up = {i: 0 for i in self.live}
        for _ in range(60):
            was = dict(up)
            for a, b, d, w in self.js:
                if w[0] in ('steps', 'fall', 'over'): up[a] = min(top, max(up[a], up[b] + 1))
                elif w[0] in ('bridge', 'under'): up[a] = up[b] = max(up[a], up[b])
                elif w[0] == 'shore': up[a] = max(up[a], up[b])
            if up == was: break
        # rooms that only water joins stand as high over it
        of = {i: i for i in up}
        def find(i):
            while of[i] != i: i = of[i]
            return i
        for a, b, d, w in self.js:
            if w[0] in ('steps', 'bridge', 'under', 'fall', 'over'): of[find(a)] = find(b)
        for i in up:
            if self.kind[i] != '~': continue
            touch = {}
            for x, y in self.cells[i]:
                for e in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    j = self.at(self.level[i], *e)
                    if j and self.kind[j] == 'floor': touch[j] = touch.get(j, 0) + 1
            if not touch: continue
            first = max(touch, key=touch.get)
            for j in touch:
                if find(j) == find(first): continue
                k = [m for m in up if find(m) == find(j)]
                s = up[first] - up[j]
                if all(0 <= up[m] + s <= top for m in k):
                    for m in k: up[m] += s
                    of[find(j)] = find(first)
            if any(up[j] != up[first] for j in touch): self.warn.append(f'a lake with shores of {sorted({up[j] for j in touch})} at {self.local(self.level[i], *self.cells[i][0])}')
        for i in up:   # a pool lies as high as its lowest shore
            ground = [up[a] for a, b, d, w in self.js if w[0] == 'shore' and b == i]
            if self.kind[i] == '~' and ground: up[i] = min(ground)
        self.up = up
        for a, b, d, w in self.js:
            if w[0] in ('fall',) and up[a] <= up[b]: self.warn.append(f'{w[0]} from {up[a]} to {up[b]} at level {self.level[a]}')

    def high(self, i): return self.up[i] * self.step
    def mark(self, i): h = self.high(i); return '.' if h == 0 else str(min(9, h))

    def cliffs(self):
        """Every room's marks for its height; bridges; and the cliffs between two rooms open over the lower one."""
        g = self.g
        for i in sorted(self.live):
            l = self.level[i]
            if self.kind[i] == 'floor':
                for x, y in self.cells[i]:
                    if g[l][y][x] == '.': g[l][y][x] = self.mark(i)
        for l in range(self.n):
            for y in range(self.h):
                for x in range(self.w):
                    if g[l][y][x] in 's<>': g[l][y][x] = '#'
            floor = lambda x, y: self.at(l, x, y) if self.at(l, x, y) and self.kind[self.at(l, x, y)] == 'floor' else 0
            opened = {}
            for y in range(self.h):
                for x in range(self.w):
                    if g[l][y][x] != '#' or self.room[l][y][x]: continue
                    for dx, dy, most in ((0, 1, 3), (1, 0, 2)):
                        a = b = 0
                        while a < most + 1 and self.near(g[l], x - dx * (a + 1), y - dy * (a + 1)) == '#' : a += 1
                        while b < most + 1 and self.near(g[l], x + dx * (b + 1), y + dy * (b + 1)) == '#': b += 1
                        if a + b + 1 > most: continue
                        u, v = floor(x - dx * (a + 1), y - dy * (a + 1)), floor(x + dx * (b + 1), y + dy * (b + 1))
                        if u and v and self.up[u] != self.up[v] and (dy == 0 or self.up[u] > self.up[v]): opened[x, y] = min(u, v, key=lambda i: self.up[i])
            for (x, y), i in opened.items(): g[l][y][x] = self.mark(i); self.room[l][y][x] = i; self.cells[i].append((x, y))
        for a, b, d, w in self.js:
            if w[0] == 'steps':
                l, x, y, x2, y2 = w[1:]
                if self.up[a] <= self.up[b]:
                    for v in range(min(y, y2), max(y, y2) + 1):
                        for u in range(min(x, x2), max(x, x2) + 1):
                            if g[l][v][u] == '#': g[l][v][u] = self.mark(b); self.room[l][v][u] = b; self.cells[b].append((u, v))
                    if self.up[a] == self.up[b]: continue
                    a, b, x, y, x2, y2 = b, a, x2, y2, x, y
                if self.kind[b] == '~':   # steps down into the water end on a square of floor
                    if g[l][y][x] == '#': g[l][y][x] = self.mark(b); self.room[l][y][x] = b
                base = l * self.rise
                self.ramps.append((x, y, base + self.high(b), x2, y2, base + self.high(a), l))
        merged = []   # steps two or three wide are one
        for r in sorted(self.ramps, key=lambda r: (r[6], r[1], r[4], r[0])):
            if merged and (m := merged[-1])[6] == r[6] and abs(m[1] - r[1]) <= 1 and abs(m[4] - r[4]) <= 1 and abs(m[0] - r[0]) <= 1.5 and m[2] == r[2]: merged[-1] = ((m[0] + r[0]) / 2, (m[1] + r[1]) / 2, m[2], (m[3] + r[3]) / 2, (m[4] + r[4]) / 2, m[5], m[6])
            else: merged.append(r)
        self.ramps = merged
        for i in sorted(self.live):
            l = self.level[i]
            if self.kind[i] == 'B':
                around = [self.at(l, x + a, y + b) for x, y in self.cells[i] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                around = [j for j in around if j and j != i and self.kind[j] in ('floor', '~')]
                if not around: continue
                low = min(around, key=lambda j: (self.up[j], self.kind[j] != '~'))
                for x, y in self.cells[i]: g[l][y][x] = '~' if self.kind[low] == '~' else self.mark(low); self.room[l][y][x] = low
                for a, b, d, w in self.js:
                    if w[0] == 'bridge' and w[1] == i and self.high(a) - self.high(low) >= 4:
                        self.bridges.append((*w[2:], l * self.rise + self.high(a), l))
            elif self.kind[i] == 'X':
                for x, y in self.cells[i]: g[l][y][x] = '~'
        upper = {a for a, b, d, w in self.js if w[0] == 'fall'}
        for i in upper:
            for x, y in self.cells[i]: g[self.level[i]][y][x] = '='

    def dig(self, step):
        """The ladders' stairs, and the passages to them."""
        taken = [(d[0], d[1], d[2], 4) for d in self.doors] + [(r[6], r[0], r[1], 3) for r in self.ramps] + [(r[6], r[3], r[4], 3) for r in self.ramps]
        for p, q in self.links:
            if p[0] != q[0] and p[0] < q[0]: p, q = q, p
            a, b = self.at(*p), self.at(*q)
            if p[0] == q[0]:
                d, how = self.spread(p[0], a, b)
                e = min((c for c in self.cells[b] if c in d), key=lambda c: d[c], default=None)
                if a != b and (e is None or d[e] > 25):   # straight through
                    self.warn.append(f'straight passage between {self.local(*p)} and {self.local(*q)}')
                    (x, y), (u, v), line = p[1:], q[1:], []
                    while (x, y) != (u, v):
                        if abs(u - x) > abs(v - y): x += 1 if u > x else -1
                        else: y += 1 if v > y else -1
                        line.append((x, y))
                    self.passage(p[0], line, a, b, p, q)
                elif a != b:
                    line = [e]
                    while line[-1] in how: line.append(how[line[-1]])
                    self.passage(p[0], line[::-1], a, b, p, q)
                continue
            da, ha = self.spread(p[0], a); db, hb = self.spread(q[0], b)
            R = math.ceil((6.5 + 0.9) / self.cell - 0.5)
            for tight in (0, 1.5):   # closer to other steps, where there is no room otherwise
                spots = []
                for y in range(R + 1, self.h - R - 1):
                    for x in range(R + 1, self.w - R - 1):
                        if not all(self.free(l, x, y, R, i) for l, i in ((p[0], a), (q[0], b))): continue
                        if any(not self.free(l, x, y, R, 0) for l in range(q[0] + 1, p[0])): continue
                        if any(q[0] <= t[0] <= p[0] and math.hypot(t[1] - x, t[2] - y) < R + t[3] - tight for t in taken): continue
                        for dx, dy in ((0, 1), (1, 0), (-1, 0), (0, -1)):
                            e = (x + dx * (R + 1), y + dy * (R + 1))
                            if e not in da or e not in db: continue
                            cost = da[e] + db[e] + 0.35 * (math.hypot(x - p[1], y - p[2]) + math.hypot(x - q[1], y - q[2]))
                            spots.append((cost, x, y, dx, dy, e, R))
                best = next((s for s in sorted(spots) if self.whole(p[0], a, *s[1:]) and self.whole(q[0], b, *s[1:])), None)
                if best: break
            if best is None: self.warn.append(f'no room for stairs from {self.local(*p)} to {self.local(*q)}'); continue
            _, x, y, dx, dy, e, R = best
            if best[0] > 45: self.warn.append(f'far stairs ({best[0]:.0f}) from {self.local(*p)} to {self.local(*q)}')
            for l, i, how in ((p[0], a, ha), (q[0], b, hb)):
                self.path(l, how, e, i)
                for k in range(1, R + 2):
                    for s in (-1, 0, 1):
                        u, v = x + dx * k + dy * s, y + dy * k + dx * s
                        if self.near(self.g[l], u, v) == '#' and (s == 0 or self.lonely(l, u, v, i)): self.set(l, u, v, i)
            for l in range(q[0], p[0] + 1): taken.append((l, x, y, R + 2))
            self.spirals.append((x, y, p[0] * self.rise + self.high(a), q[0] * self.rise + self.high(b), dx, dy))

    def set(self, l, x, y, i):
        self.g[l][y][x] = self.mark(i); self.room[l][y][x] = i; self.cells[i].append((x, y))

    def free(self, l, x, y, R, i):
        """Rock, or room i, all round."""
        for v in range(y - R, y + R + 1):
            for u in range(x - R, x + R + 1):
                if self.near(self.g[l], u, v) != '#' and (self.at(l, u, v) != i or self.near(self.g[l], u, v) not in '.r123456789'): return False
        return True

    def whole(self, l, i, x, y, dx, dy, e, R):
        """Whether a room still hangs together round stairs dug there."""
        dug = [(x, y)] + [s[:2] for s in self.spirals if s[3] < (l + 1) * self.rise and s[2] >= l * self.rise]
        left = {c for c in self.cells[i] if all(max(abs(c[0] - u), abs(c[1] - v)) > R for u, v in dug) and self.g[l][c[1]][c[0]] != '#'}
        if all(max(abs(c[0] - x), abs(c[1] - y)) > R for c in self.cells[i]): return True
        if not left: return False
        start = next(iter(left))
        q, seen = [start], {start}
        while q:
            a, b = q.pop()
            for c in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                if c in left and c not in seen: seen.add(c); q.append(c)
        return len(seen) > 0.98 * len(left) and (e in seen or e not in self.cells[i])

    def lonely(self, l, x, y, *mine):
        """Rock no other room than these is beside, away from the map's edge."""
        if not (2 <= x < self.w - 2 and 2 <= y < self.h - 2): return False
        for v in range(y - 1, y + 2):
            for u in range(x - 1, x + 2):
                if self.near(self.g[l], u, v) != '#' and self.at(l, u, v) not in mine: return False
        return all(not (s[0] - 3 <= x <= s[0] + 3 and s[1] - 3 <= y <= s[1] + 3 and s[3] < (l + 1) * self.rise and s[2] >= l * self.rise) for s in self.spirals)

    def spread(self, l, *rooms):
        """How far through rock each square is from a room ({square: distance}), and the way back."""
        a = rooms[0]
        d, back = {c: 0 for c in self.cells[a] if self.g[l][c[1]][c[0]] in '.r123456789'}, {}
        q = [(0, c) for c in d]; heapq.heapify(q)
        while q:
            k, (x, y) = heapq.heappop(q)
            if k > d[x, y]: continue
            if self.at(l, x, y) not in (0, a): continue
            for e in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if not (0 <= e[0] < self.w and 0 <= e[1] < self.h): continue
                r = self.at(l, *e)
                if self.g[l][e[1]][e[0]] == '#':
                    if not self.lonely(l, *e, *rooms): continue
                elif r not in rooms[1:]: continue
                if k + 1 < d.get(e, 1e9): d[e] = k + 1; back[e] = (x, y); heapq.heappush(q, (k + 1, e))
        return d, back

    def path(self, l, back, e, i, *why):
        if e is None: self.warn.append(f'no passage between {[self.local(*w) for w in why]}'); return
        while e in back:
            if self.g[l][e[1]][e[0]] == '#':
                self.set(l, *e, i)
                for u, v in ((e[0] + 1, e[1]), (e[0], e[1] + 1)):
                    if self.near(self.g[l], u, v) == '#' and self.lonely(l, u, v, i): self.set(l, u, v, i)
            e = back[e]

    def widen(self):
        """A passage one square wide gets a second, where there is rock for it: the caves' walls are rough."""
        for l, g in enumerate(self.g):
            was = [r[:] for r in g]
            for y in range(self.h):
                for x in range(self.w):
                    i = self.at(l, x, y)
                    if was[y][x] == '#': continue
                    if not i or g[y][x] not in '.r123456789' or self.kind[i] != 'floor': continue
                    for dx, dy in ((1, 0), (0, 1)):
                        if self.near(was, x - dx, y - dy) == '#' == self.near(was, x + dx, y + dy) and self.near(g, x - dx, y - dy) == '#' == self.near(g, x + dx, y + dy):
                            for s in (1, -1):
                                if self.lonely(l, x + s * dx, y + s * dy, i): self.set(l, x + s * dx, y + s * dy, i); break

    def simple(self, l, x, y, rock):
        """Whether what is open round a square would still hang together without it."""
        ring = [(x - 1, y - 1), (x, y - 1), (x + 1, y - 1), (x + 1, y), (x + 1, y + 1), (x, y + 1), (x - 1, y + 1), (x - 1, y)]
        free = [self.near(self.g[l], *c) not in rock for c in ring]
        runs = [free[i] and not free[i - 1] for i in range(8)]
        parts = sum(1 for i in range(8) if runs[i] and (i % 2 == 1 or free[(i + 1) % 8]))   # (a lone corner is no way through)
        return parts <= 1

    def clear(self):
        """Boulders that stop a way are gone; rooms that meet at a corner have a wall between."""
        for l, g in enumerate(self.g):
            for y in range(self.h):
                for x in range(self.w):
                    if g[y][x] == 'r' and not self.simple(l, x, y, '#r'): g[y][x] = self.mark(self.at(l, x, y))
            for q in self.ramps + [(*s[:2], 0, *s[:2], 0, l) for s in self.doors if False]:
                for v in range(int(min(q[1], q[4])) - 2, int(max(q[1], q[4])) + 3):
                    for u in range(int(min(q[0], q[3])) - 2, int(max(q[0], q[3])) + 3):
                        if q[6] == l and self.near(g, u, v) == 'r': g[v][u] = self.mark(self.at(l, u, v))
            part, n = {}, 0
            for y in range(self.h):
                for x in range(self.w):
                    if g[y][x] == '#' or (x, y) in part: continue
                    n += 1; q = [(x, y)]; part[x, y] = n
                    while q:
                        a, b = q.pop()
                        for e in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                            if self.near(g, *e) != '#' and e not in part: part[e] = n; q.append(e)
            for (x, y) in sorted(part):
                for dx in (-1, 1):
                    o = (x + dx, y + 1)
                    if g[y][x] == '#' or o not in part or g[y + 1][x + dx] == '#' or part[o] == part[x, y]: continue
                    for u, v in ((x, y), o):
                        if self.simple(l, u, v, '#') and not any(d[:3] == (l, u, v) for d in self.doors) and not any(abs(s[0] - u) <= 3 and abs(s[1] - v) <= 3 for s in self.spirals): g[v][u] = '#'; break
                    else: self.warn.append(f'rooms meet on level {l} at {self.local(l, x, y)}')

    def passage(self, l, line, a, b, p, q):
        """A passage between two rooms, along these squares; it climbs where one stands higher."""
        line = [c for c in line if self.g[l][c[1]][c[0]] == '#']
        ha, hb = self.high(a), self.high(b)
        need = math.ceil(abs(ha - hb) / self.cell) + 1
        ramp = range(0)
        if ha != hb:
            for k in range(1, len(line) - need):
                run = line[k - 1:k + need + 1]
                if len({c[0] for c in run}) == 1 or len({c[1] for c in run}) == 1: ramp = range(k, k + need); break
            else: self.warn.append(f'a passage of {len(line)} cannot climb from {ha} to {hb}, {self.local(*p)} to {self.local(*q)}')
        for n, c in enumerate(line):
            if n in ramp: continue
            i = b if ramp and n >= ramp.stop or not ramp and False else a
            self.set(l, *c, i)
            for u, v in ((c[0] + 1, c[1]), (c[0], c[1] + 1)):
                if self.near(self.g[l], u, v) == '#' and (u, v) not in line and self.lonely(l, u, v, i): self.set(l, u, v, i)
        if ramp:
            (x, y), (u, v) = line[ramp.start - 1], line[ramp.stop]
            self.ramps.append((x, y, l * self.rise + ha, u, v, l * self.rise + hb, l))

    def ruin(self, ruins):
        out, rnd = [], random.Random(zlib.crc32(self.name.encode()))
        for k, w, h, what in ruins:
            l, dx, dy = self.where[k]
            m = self.sizes[k]
            spots = []
            for y in range(dy, dy + m[1] - h):
                for x in range(dx, dx + m[0] - w):
                    box = {self.g[l][v][u] if 0 <= v < self.h and 0 <= u < self.w else '#' for u in range(x, x + w) for v in range(y, y + h)}
                    if len(box) != 1 or box & set('#~=') or 'r' in box: continue
                    if any(d[0] == l and math.hypot(d[1] - x, d[2] - y) < 8 for d in self.doors): continue
                    if any(r[0] == l and x < r[3] + 9 and x + w > r[1] - 9 and y < r[4] + 9 and y + h > r[2] - 9 for r in out): continue
                    if any(q[0] - 4 - w <= x <= q[0] + 4 and q[1] - 4 - h <= y <= q[1] + 4 and q[3] < (l + 1) * self.rise and q[2] >= l * self.rise for q in self.spirals): continue
                    if any(q[6] == l and min(q[0], q[3]) - 2 - w <= x <= max(q[0], q[3]) + 2 and min(q[1], q[4]) - 2 - h <= y <= max(q[1], q[4]) + 2 for q in self.ramps): continue
                    if any(q[5] == l and min(q[0], q[2]) - 2 - w <= x <= max(q[0], q[2]) + 2 and min(q[1], q[3]) - 2 - h <= y <= max(q[1], q[3]) + 2 for q in self.bridges): continue
                    walls = sum(self.near(self.g[l], u, v) == '#' for u in range(x - 1, x + w + 1) for v in range(y - 1, y + h + 1))
                    spots.append((walls + rnd.random() * 3 + min([9] + [0.1 * abs(d[1] - x) + 0.1 * abs(d[2] - y) for d in self.doors if d[0] == l]), x, y))
            if not spots:   # an alcove for it, off a room
                spots = self.alcoves(l, dx, dy, m, w, h, out)
                if not spots: self.warn.append(f'no room for {what} on {k}'); continue
                _, x, y, i = max(spots)
                for v in range(y, y + h):
                    for u in range(x, x + w): self.set(l, u, v, i)
            else: _, x, y = max(spots)
            out.append((l, x, y, x + w - 1, y + h - 1, what))
        return out

    def alcoves(self, l, dx, dy, m, w, h, out):
        """Where a ruin's own squares can be dug out of the rock, one whole side along a room."""
        spots = []
        for y in range(dy, dy + m[1] - h + 1):
            for x in range(dx, dx + m[0] - w + 1):
                beside = [[(u, y - 1) for u in range(x, x + w)], [(u, y + h) for u in range(x, x + w)],
                          [(x - 1, v) for v in range(y, y + h)], [(x + w, v) for v in range(y, y + h)]]
                open_ = [s for s in beside if any(self.near(self.g[l], *c) != '#' for c in s)]
                rooms = {self.at(l, *c) for s in open_ for c in s if self.near(self.g[l], *c) != '#'}
                if len(open_) != 1 or len(rooms) != 1 or sum(self.near(self.g[l], *c) in '.123456789' for c in open_[0]) < min(3, w): continue
                i = rooms.pop()
                if not i or self.kind[i] != 'floor': continue
                if not all(self.g[l][v][u] == '#' and self.lonely(l, u, v, i) for u in range(x, x + w) for v in range(y, y + h)): continue
                if any(d[0] == l and math.hypot(d[1] - x, d[2] - y) < 8 for d in self.doors): continue
                if any(r[0] == l and x < r[3] + 9 and x + w > r[1] - 9 and y < r[4] + 9 and y + h > r[2] - 9 for r in out): continue
                spots.append((sum(self.near(self.g[l], *c) != '#' for c in open_[0]) - 0.01 * (abs(x - dx - m[0] / 2) + abs(y - dy - m[1] / 2)), x, y, i))
        return spots

    def cave(self):
        used = [(x, y) for f in self.g for y, r in enumerate(f) for x, c in enumerate(r) if c != '#']
        x0, y0 = max(0, min(u[0] for u in used) - 3), max(0, min(u[1] for u in used) - 3)
        x1, y1 = min(self.w, max(u[0] for u in used) + 4), min(self.h, max(u[1] for u in used) + 4)
        c = Cave(self.name, self.title, x1 - x0, y1 - y0, self.cell, [i * self.rise for i in range(self.n)])
        c.g = [[r[x0:x1] for r in f[y0:y1]] for f in self.g]
        c.doors = [(l, x - x0, y - y0, s) for l, x, y, s in self.doors]
        c.ramps = [(a - x0, b - y0, h, u - x0, v - y0, k) for a, b, h, u, v, k, _ in self.ramps]
        c.bridges = [(a - x0, b - y0, u - x0, v - y0, h) for a, b, u, v, h, _ in self.bridges]
        c.spirals = [(x - x0, y - y0, *r) for x, y, *r in self.spirals]
        c.ruins = [(l, a - x0, b - y0, u - x0, v - y0, s) for l, a, b, u, v, s in self.ruins]
        if self.stretch != 1:   # longer north to south
            k = self.stretch
            rows = [min(c.h - 1, int((y + 0.5) / k)) for y in range(round(c.h * k))]
            c.g, c.h = [[list(f[y]) for y in rows] for f in c.g], len(rows)
            to = lambda y: (y + 0.5) * k - 0.5
            c.doors = [(l, x, round(to(y)), s) for l, x, y, s in c.doors]
            c.ramps = [(a, to(b), h, u, to(v), j) for a, b, h, u, v, j in c.ramps]
            c.bridges = [(a, to(b), u, to(v), h) for a, b, u, v, h in c.bridges]
            c.spirals = [(x, to(y), *r) for x, y, *r in c.spirals]
            c.ruins = [(l, a, (n := round(to((b + v) / 2) - (v - b) / 2)), u, n + v - b, s) for l, a, b, u, v, s in c.ruins]
        if self.flip:   # north for south
            m = c.h - 1
            c.g = [f[::-1] for f in c.g]
            c.doors = [(l, x, m - y, s) for l, x, y, s in c.doors]
            c.ramps = [(a, m - b, h, u, m - v, k) for a, b, h, u, v, k in c.ramps]
            c.bridges = [(a, m - b, u, m - v, h) for a, b, u, v, h in c.bridges]
            c.spirals = [(x, m - y, h, k, dx, -dy) for x, y, h, k, dx, dy in c.spirals]
            c.ruins = [(l, a, m - v, u, m - b, s) for l, a, b, u, v, s in c.ruins]
        for _ in range(self.turns): c = c.turned()
        return c


def main(caves):
    only = sys.argv[1:]
    for make in caves:
        if only and make['name'] not in only: continue
        t = Traced(**make)
        t.cave().write()
        print(make['name'], f'{t.w} x {t.h} x {t.n} levels, steps of {t.step}, {len(t.ramps)} steps {len(t.spirals)} stairs {len(t.bridges)} bridges')
        for w in t.warn: print('   ', w)
