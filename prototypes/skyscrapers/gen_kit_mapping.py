"""Map every `needs` lot in the city layouts (prototypes/city-layouts/<city>.json)
to a kit design + variant, build each one to check it fits its lot and the
80-block cap, and write prototypes/city-layouts/kit_mapping.json.

The layout files are only read.  Run:  python gen_kit_mapping.py
"""
import glob
import json
import os
import random

import gen_skyscrapers as g

HERE = os.path.dirname(os.path.abspath(__file__))
LAYOUTS = os.path.join(os.path.dirname(HERE), 'city-layouts')
OUT = os.path.join(LAYOUTS, 'kit_mapping.json')


def choose(base, wanted, rng, coastal):
    """(design, floors) for a lot the layout flagged as needing something lower."""
    w = max(1, wanted or 3)
    if base == 'lowrise':
        if w <= 2:
            return rng.choices(['townhouses', 'shopflat', 'cafe'], [5, 3, 2])[0], 2
        if w == 3:
            d = rng.choices(['shopflat', 'townhouses', 'civic', 'cafe'], [4, 4, 1, 1])[0]
            return d, 3
        return rng.choices(['apartments', 'small_office', 'hotel'], [3, 2, 1])[0], max(4, w)
    if base == 'apartments':
        if w <= 2:
            return rng.choice(['townhouses', 'shopflat']), 2
        if w == 3:
            return rng.choice(['shopflat', 'apartments']), 3
        return 'apartments', w
    if base == 'office':
        if w <= 4:
            return 'small_office', max(3, w)
        if w == 5:
            return rng.choice(['small_office', 'office']), 5
        return 'office', min(w, 9)
    if base == 'galactic':
        return 'galactic', max(3, w)
    return base, w


def main():
    mapping = {'about': 'Kit design + variant for every lot flagged `needs` in the city layouts. '
                        'Each entry was built and checked to fit its lot and the 80-block cap. '
                        'Variant(**variant) in gen_skyscrapers.py rebuilds it exactly.',
               'cities': {}, 'summary': {}}
    total = covered = 0
    by_design = {}
    for path in sorted(glob.glob(os.path.join(LAYOUTS, '*.json'))):
        if os.path.basename(path) == 'kit_mapping.json':
            continue
        with open(path, encoding='utf-8') as fh:
            lay = json.load(fh)
        city = os.path.splitext(os.path.basename(path))[0]
        scheme = lay.get('style', {}).get('kit', {}).get('scheme', 'neutral')
        if scheme not in g.SCHEMES:
            scheme = 'neutral'
        coastal = bool(lay.get('water'))
        out = []
        for b in lay['buildings']:
            if not b.get('needs'):
                continue
            total += 1
            rng = random.Random('%s/%s' % (city, b['id']))
            design, floors = choose(b['base'], b.get('wanted_floors'), rng, coastal)
            lo, hi = g.FLOORS[design][1], g.FLOORS[design][2]
            floors = max(lo, min(hi, floors))
            lw, ld = b['lot']['w'], b['lot']['d']
            v = g.sample_variant(design, b['seed'], max_w=lw, max_d=ld, floors=(floors, floors),
                                 scheme=scheme, palette='city:' + city)
            built, name = g.build_variant(v)
            w, hgt, d = built.size[0], max(p[1] for p in built.b) + 1, built.size[2]
            fits = w <= lw and d <= ld and hgt <= 80
            covered += fits
            by_design[design] = by_design.get(design, 0) + 1
            out.append({'id': b['id'], 'layout_base': b['base'], 'needs': b['needs'], 'wanted_floors': b.get('wanted_floors'),
                        'design': design, 'template': name, 'floors': v.floors, 'variant': v.as_dict(),
                        'lot': b['lot'], 'rotation': b.get('rotation'), 'faces': b.get('faces'),
                        'size': [w, hgt, d], 'fits_lot': fits})
        mapping['cities'][city] = {'scheme': scheme, 'palette': 'city:' + city, 'lots': out}
        if coastal:
            mapping['cities'][city]['waterfront_filler'] = 'promenade_lot (kit_promenade_lot) for wharf / quay lots'
    mapping['summary'] = {'needs_lots': total, 'covered': covered, 'by_design': by_design}
    with open(OUT, 'w', encoding='utf-8') as fh:
        json.dump(mapping, fh, indent=1)
    print('needs lots %d, covered %d' % (total, covered), by_design)


if __name__ == '__main__':
    main()
