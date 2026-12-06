"""Structures on roads (B-04): lists every structure start in a generated world whose pieces stand on a road or bridge.

    python tools/worldmap/structroads.py <world folder> <roads.csv> [--margin N]

<roads.csv> is the plan from -Dcobbleregions.dumpRoads=<file> (see routeaudit.py). A piece counts when a road sample
(every 2 blocks along a centre line, outside the town-end stretches marked W) lies inside its box grown by `margin`
blocks (default 3: about a route's half width) and the piece reaches up to within 3 blocks under the planned surface
(so mineshafts deep under a road don't count). Structures Cobble Regions places on purpose (towns, landmarks) are
listed too, under their own id: read the list, don't just count it.
"""
import sys, os, csv, math, collections, zlib, struct
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from seamap_lib import nbt


def chunks(world):
    rd = os.path.join(world, 'region')
    for f in os.listdir(rd):
        if not f.endswith('.mca'):
            continue
        data = open(os.path.join(rd, f), 'rb').read()
        if len(data) < 8192:
            continue
        for i in range(1024):
            off = int.from_bytes(data[4 * i:4 * i + 3], 'big')
            if not off:
                continue
            o = off * 4096
            ln = struct.unpack('>I', data[o:o + 4])[0]
            try:
                yield nbt(zlib.decompress(data[o + 5:o + 4 + ln]))
            except Exception:
                continue


def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    opts = dict(a[2:].split('=', 1) if '=' in a else (a[2:], '1') for a in sys.argv[1:] if a.startswith('--'))
    margin = int(opts.get('margin', 3))
    grid = collections.defaultdict(list)   # 16-block cells -> road samples
    for r in csv.DictReader(open(args[1], encoding='utf-8')):
        if 'W' in r['flags'] or 'T' in r['flags'] or 'S' in r['flags']:
            continue
        x, z = int(r['x']), int(r['z'])
        plan = math.ceil(float(r['grade']) - 0.5) - 1
        grid[(x >> 4, z >> 4)].append((x, z, plan, r['road'], 'B' in r['flags']))
    hits = collections.Counter(); out = []
    nstarts = 0
    for c in chunks(args[0]):
        st = c.get('structures', {}).get('starts', {})
        for sid, v in st.items():
            if v.get('id') == 'INVALID' or not v.get('Children'):
                continue
            nstarts += 1
            found = None
            for p in v['Children']:
                bb = [int(a) for a in p.get('BB', [])]
                if len(bb) != 6:
                    continue
                x0, y0, z0, x1, y1, z1 = bb[0] - margin, bb[1], bb[2] - margin, bb[3] + margin, bb[4], bb[5] + margin
                for gx in range(x0 >> 4, (x1 >> 4) + 1):
                    for gz in range(z0 >> 4, (z1 >> 4) + 1):
                        for (x, z, plan, road, br) in grid.get((gx, gz), ()):
                            if x0 <= x <= x1 and z0 <= z <= z1 and y1 >= plan - 3 and y0 <= plan + 8:
                                found = (road, x, z, plan, br, bb, p.get('id', '?'))
                                break
                        if found: break
                    if found: break
                if found: break
            if found:
                hits[sid] += 1
                out.append('%s at chunk %s,%s: %s %s at %d,%d (plan y %d), piece %s %s' % (sid, c.get('xPos'), c.get('zPos'), 'bridge of' if found[4] else 'road',
                                                                                   found[0], found[1], found[2], found[3], found[5], found[6]))
    print('structure starts:', nstarts, ' on a road or bridge:', sum(hits.values()))
    for k, v in hits.most_common():
        print('  %-50s %d' % (k, v))
    for o in out:
        print('   ', o)


if __name__ == '__main__':
    main()
