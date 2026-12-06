"""Route-continuity audit (R-01, R-02): walks every route's centre line in a generated world and checks the blocks.

    python tools/worldmap/routeaudit.py <world folder> <roads.csv> [x0,z0,x1,z1;...] [--list N] [--road NAME]

<roads.csv> is the plan written by a server started with -Dcobbleregions.dumpRoads=<file> (every road's centre line
every 2 blocks with its planned surface Y and flags: B bridge, T ridge tunnel, S sea gap, W town end). The optional
boxes limit the walk (the pregenerated areas); chunks that were never generated are skipped.

At every block along the line (the 2-block samples, filled in between) it finds the top block of the road (plants,
snow layers, lanterns and fences skipped) and flags:
  GAP   the top is not road surface (grass, stone, dirt, water...) where the plan has open road
  STEP  the road surface rises or falls more than 1 block from one block to the next (slabs count as half steps)
  JUMP  a STEP of 4 blocks or more
  OFF   the surface lies more than 2 blocks from the planned surface Y
  SWAP  the road changes to another surface family for less than MIN_RUN blocks and back (R-02)
Bridge decks, ridge tunnels and sea gaps are not walked (they have their own audits). Flags in a town's end stretch
(W) are counted separately, so street joins (R-03) can be read on their own.
"""
import sys, os, csv, math, zlib, struct, collections, itertools
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from seamap_lib import nbt
import numpy as np

MIN_RUN = 24   # blocks: a surface run shorter than this between two runs of one other surface is a SWAP
SKIP = {'air', 'cave_air', 'void_air', 'snow', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'lantern', 'torch', 'dead_bush',
        'poppy', 'dandelion', 'bush', 'firefly_bush', 'sweet_berry_bush', 'vine', 'glow_lichen', 'sugar_cane', 'pink_petals', 'moss_carpet', 'leaf_litter'}
FAMILY = {
    'planks': {'spruce_planks', 'stripped_spruce_wood', 'spruce_slab', 'muddy_mangrove_roots'},
    'asphalt': {'gray_concrete', 'gray_concrete_powder', 'light_gray_concrete', 'smooth_stone', 'smooth_stone_slab'},
    'paved': {'stone_bricks', 'cracked_stone_bricks', 'mossy_stone_bricks', 'polished_andesite', 'stone_brick_slab', 'mossy_stone_brick_slab', 'polished_andesite_slab'},
    'brick': {'bricks', 'brick_slab'},
    'redsand': {'smooth_red_sandstone', 'red_sandstone', 'red_sand', 'cut_red_sandstone', 'terracotta', 'orange_terracotta', 'smooth_red_sandstone_slab', 'red_sandstone_slab', 'cut_red_sandstone_slab'},
    'sand': {'smooth_sandstone', 'sandstone', 'cut_sandstone', 'sand', 'smooth_sandstone_slab', 'sandstone_slab', 'cut_sandstone_slab'},
    'snow': {'snow_block', 'packed_ice'},
    'mud': {'mud_bricks', 'mud', 'mud_brick_slab'},
    'cobble': {'andesite', 'stone', 'tuff', 'mossy_cobblestone', 'cobblestone_slab', 'andesite_slab', 'stone_slab', 'tuff_slab', 'mossy_cobblestone_slab'},
    'moss': {'moss_block'},
    'dirt': {'dirt_path'},
}
SHARED = {'gravel', 'coarse_dirt', 'packed_mud', 'rooted_dirt', 'cobblestone', 'podzol'}   # in several palettes
ROAD = set(SHARED).union(*FAMILY.values()) | {'oak_planks', 'oak_slab', 'gray_concrete', 'calcite', 'smooth_basalt', 'basalt', 'blackstone',
                                              'magma_block', 'deepslate', 'cobbled_deepslate', 'amethyst_block'}
GROUND = {'grass_block', 'dirt', 'stone', 'sand', 'mycelium', 'water', 'lava', 'deepslate', 'granite', 'diorite', 'clay', 'mud', 'snow_block', 'powder_snow'}


class World:
    def __init__(self, path):
        self.path = path; self.regions = {}; self.chunks = {}

    def _region(self, rx, rz):
        k = (rx, rz)
        if k not in self.regions:
            p = os.path.join(self.path, 'region', f'r.{rx}.{rz}.mca')
            self.regions[k] = open(p, 'rb').read() if os.path.exists(p) else None
        return self.regions[k]

    def chunk(self, cx, cz):
        k = (cx, cz)
        if k in self.chunks:
            return self.chunks[k]
        data = self._region(cx >> 5, cz >> 5); out = None
        if data is not None:
            i = 4 * ((cx & 31) + (cz & 31) * 32)
            off = int.from_bytes(data[i:i + 3], 'big')
            if off:
                o = off * 4096
                ln = struct.unpack('>I', data[o:o + 4])[0]
                c = nbt(zlib.decompress(data[o + 5:o + 4 + ln]))
                if c.get('Status', 'minecraft:full').split(':')[-1] in ('full', 'features', 'initialize_light', 'light', 'spawn'):
                    out = {}
                    for s in c.get('sections', []):
                        if 'Y' not in s or 'block_states' not in s:
                            continue
                        bs = s['block_states']; pal = [p['Name'].split(':')[-1] + ('|top' if p.get('Properties', {}).get('type') == 'top' else '') for p in bs['palette']]
                        if 'data' not in bs:
                            out[s['Y']] = (pal, None); continue
                        bits = max(4, (len(pal) - 1).bit_length()); per = 64 // bits
                        words = np.array([int(v) & 0xFFFFFFFFFFFFFFFF for v in bs['data']], dtype=np.uint64)
                        idx = np.arange(4096)
                        vals = (words[idx // per] >> ((idx % per) * bits).astype(np.uint64)) & np.uint64((1 << bits) - 1)
                        out[s['Y']] = (pal, vals.astype(np.int32))
        self.chunks[k] = out
        return out

    def block(self, x, y, z):
        c = self.chunk(x >> 4, z >> 4)
        if c is None:
            return None
        s = c.get(y >> 4)
        if s is None:
            return 'air'
        pal, vals = s
        return pal[0] if vals is None else pal[vals[((y & 15) * 16 + (z & 15)) * 16 + (x & 15)]]


def top(w, x, z, plan):
    """(surface height, block) of the road column: slabs (bottom half) count as y + 0.5."""
    for y in range(plan + 14, plan - 40, -1):
        b = w.block(x, y, z)
        if b is None:
            return None, None
        if b in SKIP or 'leaves' in b or b.endswith('_log') or 'flower' in b or 'carpet' in b or 'fence' in b or 'sapling' in b or 'mushroom' in b or b.endswith('_wall') or 'sign' in b:
            continue
        if b.endswith('_slab'):
            return y + 0.5, b
        if b.endswith('_slab|top'):
            return y + 1, b[:-4]
        if b.endswith('_stairs'):
            return y + 0.5, b
        return y + 1, b
    return None, None


def family(b):
    for f, s in FAMILY.items():
        if b in s:
            return f
    return None


def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    opts = dict(a[2:].split('=', 1) if '=' in a else (a[2:], '1') for a in sys.argv[1:] if a.startswith('--'))
    w = World(args[0])
    boxes = [tuple(map(int, b.split(','))) for b in args[2].split(';')] if len(args) > 2 else None
    nlist = int(opts.get('list', 8))
    roads = collections.OrderedDict(); maxs = collections.Counter()
    for r in csv.DictReader(open(args[1], encoding='utf-8')):
        x, z = int(r['x']), int(r['z'])
        maxs[r['road']] = max(maxs[r['road']], int(r['s']))
        if boxes and not any(b[0] <= x <= b[2] and b[1] <= z <= b[3] for b in boxes):
            continue
        if 'road' in opts and opts['road'] not in r['road']:
            continue
        roads.setdefault(r['road'], []).append(r)
    tot = collections.Counter(); per = collections.defaultdict(collections.Counter); ex = collections.defaultdict(list)
    for name, rs in roads.items():
        prev = None; fams = []; last = None
        for a, b in zip(rs, rs[1:] + [None]):
            s0 = int(a['s'])
            if last is not None and s0 - last != 2:
                prev = None   # the walk left the boxes in between
            last = s0
            if b is not None and int(b['s']) - s0 != 2:
                b = None   # a gap in the dump (left the box): don't join across it
            skip = any(f in a['flags'] for f in 'BTS') or a['columnRoad'] != 'own'
            town = 'W' in a['flags']
            pts = [(int(a['x']), int(a['z']), int(a['surfaceY']))]
            if b is not None:
                pts.append(((int(a['x']) + int(b['x'])) // 2, (int(a['z']) + int(b['z'])) // 2, (int(a['surfaceY']) + int(b['surfaceY'])) // 2))
            for k, (x, z, plan) in enumerate(pts):
                if skip or plan < -100:
                    prev = None; fams.append(None); continue
                y, blk = top(w, x, z, plan)
                if y is None:
                    prev = None; fams.append(None); continue
                tag = 'town ' if town else ''
                tot[tag + 'columns'] += 1; per[name][tag + 'columns'] += 1
                where = (name, s0 + k, x, z)
                if blk not in ROAD:
                    tot[tag + 'GAP'] += 1; per[name][tag + 'GAP'] += 1; ex[tag + 'GAP'].append(where + (int(y) - 1, blk))
                if abs(y - 1 - plan) > 2:
                    tot[tag + 'OFF'] += 1; per[name][tag + 'OFF'] += 1; ex[tag + 'OFF'].append(where + ('top %d plan %d' % (y - 1, plan), blk))
                if prev is not None and abs(y - prev) > 1:
                    kind = 'JUMP' if abs(y - prev) >= 4 else 'STEP'
                    tot[tag + kind] += 1; per[name][tag + kind] += 1; ex[tag + kind].append(where + ('%+g' % (y - prev), blk))
                prev = y
                fams.append(family(blk))
        # R-02: short runs of another surface family
        sm = []
        for i in range(len(fams)):
            win = [f for f in fams[max(0, i - 3):i + 4] if f]
            sm.append(collections.Counter(win).most_common(1)[0][0] if win and fams[i] is not None else None)
        runs = [(k, len(list(g))) for k, g in itertools.groupby(sm)]
        pos = 0; starts = []
        for k, n in runs:
            starts.append(pos); pos += n
        for j in range(1, len(runs) - 1):
            (kp, npv), (k, n), (kn, nn) = runs[j - 1], runs[j], runs[j + 1]
            if k and kp and kp == kn and kp != k and n < MIN_RUN and npv >= MIN_RUN and nn >= MIN_RUN:
                tot['SWAP'] += 1; per[name]['SWAP'] += 1
                ex['SWAP'].append((name, starts[j], '%s -> %s for %d blocks' % (kp, k, n)))
    # R-03: each route end at a village joins the streets through a connector (Places.connectTown: a straight line from
    # the route's end to the nearest street box's centre line). Walk it and the first blocks of the street.
    sf = os.path.join(args[0], 'cobbleregions', 'streets.json')
    if os.path.exists(sf):
        import json
        streets = json.load(open(sf, encoding='utf-8'))
        for name, rs in roads.items():
            for end in ([rs[0]] if len(rs) == 1 else [rs[0], rs[-1]]):
                if 'W' not in end['flags'] or int(end['s']) not in (0, maxs[name]):
                    continue
                ex0, ez0 = int(end['x']) + 0.5, int(end['z']) + 0.5
                best = None
                for town, boxes in streets.items():
                    for b in boxes:
                        mx, mz = (b[0] + b[2]) / 2 + 0.5, (b[1] + b[3]) / 2 + 0.5
                        along_z = b[3] - b[1] >= b[2] - b[0]   # the street's centre line, as Places.connectTown aims
                        x0, x1 = (mx, mx) if along_z else (min(b[0] + 2, mx), max(b[2] - 2, mx))
                        z0, z1 = (min(b[1] + 2, mz), max(b[3] - 2, mz)) if along_z else (mz, mz)
                        qx, qz = max(x0, min(x1, ex0)), max(z0, min(z1, ez0))
                        d = math.hypot(qx - ex0, qz - ez0)
                        if best is None or d < best[0]:
                            best = (d, qx, qz, town)
                if best is None or best[0] < 1 or best[0] > 320:
                    continue
                d, qx, qz, town = best
                n = int(d); prev = None; bad = collections.Counter(); worst = 0; first = None
                for i in range(n + 1):
                    x, z = int(math.floor(ex0 + (qx - ex0) * i / max(1, n))), int(math.floor(ez0 + (qz - ez0) * i / max(1, n)))
                    y, blk = top(w, x, z, int(end['surfaceY']) + 20)
                    if y is None:
                        bad['unloaded'] += 1; prev = None; continue
                    if blk not in ROAD:
                        bad['GAP'] += 1; first = first or (x, z, int(y) - 1, blk)
                    if prev is not None and abs(y - prev) > 1:
                        bad['STEP'] += 1; worst = max(worst, abs(y - prev)); first = first or (x, z, '%+g' % (y - prev), blk)
                    prev = y
                tot['join ' + ('ok' if not bad.get('GAP') and not bad.get('STEP') else 'bad')] += 1
                print('JOIN %-30s -> %-10s %3d blocks %s%s' % (name[:30], town, n, dict(bad) or 'ok', ' worst step %g first %s' % (worst, first) if bad else ''))
    print('totals:', dict(tot))
    for name, c in per.items():
        bad = {k: v for k, v in c.items() if 'columns' not in k}
        if bad:
            print('  %-45s %s' % (name[:45], dict(c)))
    for k in ('GAP', 'JUMP', 'STEP', 'OFF', 'SWAP', 'town GAP', 'town JUMP', 'town STEP', 'town OFF'):
        if ex[k]:
            print(k, len(ex[k]))
            for e in ex[k][:nlist]:
                print('   ', e)


if __name__ == '__main__':
    main()
