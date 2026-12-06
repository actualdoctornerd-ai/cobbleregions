"""Bridge audit (B-01, B-02): checks every route bridge's two ends and what it spans in a generated world.

    python tools/worldmap/bridgeaudit.py <world folder> <roads.csv> [--list N] [--road NAME]

<roads.csv> is the plan written by a server started with -Dcobbleregions.dumpRoads=<file> (see routeaudit.py); its B
flag marks the bridge spans. Pregenerate boxes round the bridges (the ends and their approaches); bridges whose
ends were not generated are skipped.

For each end of each span it walks the centre line from END_IN blocks on the deck to END_OUT blocks onto the road,
block by block, and reads the top surface (plants, snow layers, lanterns, fences and walls skipped; slabs count as
half steps):
  END    a step of more than 1 block within JOINT blocks of the deck's end (the deck doesn't join the road), with the
         deck's height at the end, the road's height 3 blocks past it and the largest step there (steps farther out on
         the road are only counted: they are the road's own, see routeaudit.py)
  NODECK no bridge block at the end (the deck is missing or buried)
For each span (B-02) it reads the ground under the deck at every sample:
  LOW    the deck never stands more than LOW_GAP blocks over the ground or water under it (a bridge over nothing)
  TRENCH at the span's deepest point the ground on both sides (SIDE blocks out from the centre line) stands at or
         above the deck: the bridge lies in a trench, not over a valley
"""
import sys, os, csv, math, collections
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from routeaudit import World, top

END_IN, END_OUT = 4, 10
JOINT = 2   # blocks either side of a deck's end that make the joint (END); steps farther out are the road's (routeaudit)
LOW_GAP = 4
DECK = {'stone_bricks', 'mossy_stone_bricks', 'cracked_stone_bricks', 'spruce_planks'}
SOLID_SKIP = {'air', 'cave_air', 'void_air', 'water', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'snow', 'vine', 'seagrass', 'tall_seagrass', 'kelp', 'kelp_plant'}


def ground_under(w, x, z, deck):
    """Height of the first solid block under a deck at y = deck (water and plants are not ground), or None."""
    for y in range(deck - 1, deck - 120, -1):
        b = w.block(x, y, z)
        if b is None:
            return None
        b = b.split('|')[0]
        if b in SOLID_SKIP or 'leaves' in b or b.endswith('_log') or b.endswith('_wall') or 'fence' in b or 'lantern' in b:
            continue
        if b in ('stone_bricks', 'stripped_spruce_wood'):   # piers and beams
            continue
        return y
    return None


def line(samples):
    """Block-by-block points (x, z, plan, flag-B) between consecutive 2-block samples."""
    out = []
    for a, b in zip(samples, samples[1:]):
        out.append((a[0], a[1], a[2], a[3]))
        out.append(((a[0] + b[0]) // 2, (a[1] + b[1]) // 2, (a[2] + b[2]) // 2, a[3] and b[3]))
    out.append(tuple(samples[-1][:4]))
    return out


def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    opts = dict(a[2:].split('=', 1) if '=' in a else (a[2:], '1') for a in sys.argv[1:] if a.startswith('--'))
    w = World(args[0]); nlist = int(opts.get('list', 40))
    roads = collections.OrderedDict()
    for r in csv.DictReader(open(args[1], encoding='utf-8')):
        if 'road' in opts and opts['road'] not in r['road']:
            continue
        # the grade's top block (Places.surfaceY): where the deck is, and where the road is outside a town ring
        plan = math.ceil(float(r['grade']) - 0.5) - 1
        roads.setdefault(r['road'], []).append((int(r['x']), int(r['z']), plan, 'B' in r['flags'], int(r['s'])))
    tot = collections.Counter(); ex = collections.defaultdict(list); steps = []
    for name, rs in roads.items():
        pts = line(rs)
        n = len(pts)
        k = 0
        while k < n:
            if not pts[k][3]:
                k += 1; continue
            k1 = k
            while k1 + 1 < n and pts[k1 + 1][3]:
                k1 += 1
            span = (k, k1); k = k1 + 1
            if k1 - span[0] < 6:
                continue   # a stray sample, not a span
            sx = rs[min(len(rs) - 1, span[0] // 2)][4]
            label = '%s s%d %d,%d' % (name, sx, pts[span[0]][0], pts[span[0]][1])
            tot['spans'] += 1
            # ends
            for end, j0, d in (('start', span[0], -1), ('end', span[1], 1)):
                if (d < 0 and j0 == 0) or (d > 0 and j0 == n - 1):
                    continue   # the span runs to the road's end (a bridge route)
                idx = [j0 - d * i for i in range(END_IN, 0, -1)] + [j0] + [j0 + d * i for i in range(1, END_OUT + 1)]
                idx = [i for i in idx if 0 <= i < n]
                tops = []
                for i in idx:
                    x, z, plan, _ = pts[i]
                    y, b = top(w, x, z, plan)
                    tops.append((i, y, b))
                if any(t[1] is None for t in tops):
                    tot['ends not generated'] += 1; continue
                tot['ends'] += 1
                deckTop = next((t[1] for t in tops if t[0] == j0 and t[2] in DECK), None)
                if deckTop is None:
                    deckTop = next((t[1] for t in tops[:END_IN + 1][::-1] if t[2] in DECK), None)
                worst = 0   # the joint: JOINT blocks either side of the deck's end
                for a, b in zip(tops, tops[1:]):
                    if abs(a[0] - j0) <= JOINT and abs(b[0] - j0) <= JOINT and abs(b[1] - a[1]) > abs(worst):
                        worst = b[1] - a[1]
                farther = max((abs(b[1] - a[1]) for a, b in zip(tops, tops[1:])), default=0)
                if farther > 1 and abs(worst) <= 1:
                    tot['road steps past the joint'] += 1
                road3 = next((t[1] for t in tops if t[0] == j0 + 3 * d), None)
                x, z = pts[j0][0], pts[j0][1]
                steps.append(abs(worst))
                if deckTop is None:
                    tot['NODECK'] += 1; ex['NODECK'].append('%s %s at %d,%d: tops %s' % (label, end, x, z, [t[1] - 1 for t in tops]))
                if abs(worst) > 1:
                    tot['END'] += 1
                    ex['END'].append('%s %s at %d,%d: deck %s road+3 %s, worst step %+g, tops %s' % (label, end, x, z,
                                     None if deckTop is None else int(deckTop - 1), None if road3 is None else int(road3 - 1), worst,
                                     [t[1] - 1 for t in tops]))
            # what the span crosses
            best, deepest = -1, None
            for i in range(span[0], span[1] + 1, 2):
                x, z, plan, _ = pts[i]
                g = ground_under(w, x, z, plan)
                if g is None:
                    continue
                if plan - g > best:
                    best, deepest = plan - g, i
            if deepest is None:
                continue
            if best < LOW_GAP:
                tot['LOW'] += 1; ex['LOW'].append('%s: %d blocks long, at most %d blocks over the ground' % (label, span[1] - span[0], best))
            i = deepest
            if 0 < i < n - 1:
                x, z, plan, _ = pts[i]
                tx, tz = pts[i + 1][0] - pts[i - 1][0], pts[i + 1][1] - pts[i - 1][1]
                L = math.hypot(tx, tz) or 1
                side = []
                for sgn in (1, -1):
                    sx2, sz2 = round(x - tz / L * 8 * sgn), round(z + tx / L * 8 * sgn)
                    y, b = top(w, sx2, sz2, plan)
                    side.append(None if y is None else y - 1)
                if all(s is not None and s >= plan for s in side):
                    tot['TRENCH'] += 1; ex['TRENCH'].append('%s: deck %d, ground beside %s at %d,%d' % (label, plan, side, x, z))
    print('totals:', dict(tot))
    if steps:
        h = collections.Counter(min(int(s), 9) for s in steps)
        print('worst step per end (blocks, 9 = 9+):', dict(sorted(h.items())))
    for k in ('END', 'NODECK', 'LOW', 'TRENCH'):
        if ex[k]:
            print(k, len(ex[k]))
            for e in ex[k][:nlist]:
                print('   ', e)


if __name__ == '__main__':
    main()
