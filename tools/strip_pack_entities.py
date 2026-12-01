"""Replace COBBLEVERSE merchants in Cobble Regions' templates with placeholders (licence cleanup).

The COBBLEVERSE datapack is all rights reserved, so Cobble Regions must not ship its merchant NBT. Every
cobbledollars:cobble_merchant entity in the given .nbt files is replaced with a minecraft:marker that only names
the COBBLEVERSE store worker it stands for:

    {id: "minecraft:marker", Pos, Rotation, data: {cobbleregions_worker: "shopkeeper_potions"}}

At world generation Cobble Regions (gen/PackWorkers) copies the real merchant from the INSTALLED datapack's
bca:stores/store_workers/<name> template; without COBBLEVERSE nothing is placed.

The worker is found by matching the merchant's shop (CobbleMerchantShop) and name against the installed pack's
store_workers templates, so this needs the pack zip once:

    python tools/strip_pack_entities.py <COBBLEVERSE-DP.zip> <file-or-folder> ...

Files without merchants are left untouched; running it again does nothing.
"""
import glob
import os
import sys
import zipfile

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'prototypes', 'skyscrapers'))
import nbt_io  # noqa: E402

PACK_ENTITY_IDS = ('cobbledollars:cobble_merchant',)
# Floor-sign wording for each worker (Cobble Regions' own; matches MART_LABELS in prototypes/skyscrapers/gen_skyscrapers.py).
LABELS = {'pokemart_shopkeeper': 'Poke Mart', 'shopkeeper_potions': 'Potions',
          'shopkeeper_ds_special_balls': 'Special Balls', 'shopkeeper_ds_vitamins': 'Vitamins',
          'shopkeeper_ds_battle_items': 'Battle Items', 'shopkeeper_ds_held_items': 'Held Items',
          'shopkeeper_ds_general': 'General Goods', 'shopkeeper_ds_tech': 'TMs and Tech',
          'shopkeeper_ds_ev-stone': 'Evolution Stones', 'shopkeeper_ds_ev-stone_2': 'Evolution Items'}


def key(nbt):
    shop = repr(nbt.get('CobbleMerchantShop'))
    return str(nbt.get('CustomName')), shop


def workers(zip_path):
    out = {}
    with zipfile.ZipFile(zip_path) as z:
        for m in z.namelist():
            if not m.startswith('data/bca/structure/stores/store_workers/') or not m.endswith('.nbt'):
                continue
            name = m.rsplit('/', 1)[1][:-4]
            root = nbt_io.read_typed_bytes(z.read(m))
            for e in root.get('entities', []):
                if str(e['nbt'].get('id')) in PACK_ENTITY_IDS:
                    out.setdefault(key(e['nbt']), name)
                    out.setdefault(('name', str(e['nbt'].get('CustomName'))), name)
    return out


def placeholder(nbt, worker):
    m = {'id': 'minecraft:marker', 'data': {'cobbleregions_worker': worker}}
    for k in ('Pos', 'Rotation'):
        if k in nbt:
            m[k] = nbt[k]
    return m


def strip(path, by_key):
    with open(path, 'rb') as fh:
        raw = fh.read()
    import gzip
    try:
        body = gzip.decompress(raw)
    except OSError:
        body = raw
    names = {k[1]: v for k, v in by_key.items() if k[0] == 'name'}
    if not any(i.encode() in body for i in PACK_ENTITY_IDS) and not any(nm.encode() in body for nm in names):
        return 0
    root = nbt_io.read_typed_bytes(raw)
    n = 0
    # floor signs that repeat a pack merchant's name get Cobble Regions' own label
    for b in root.get('blocks', []):
        be = b.get('nbt')
        if not be or 'sign' not in str(be.get('id')):
            continue
        for side in ('front_text', 'back_text'):
            msgs = be.get(side, {}).get('messages')
            if msgs is None:
                continue
            for i, m in enumerate(msgs):
                w = names.get(str(m))
                if w:
                    msgs[i] = '"%s"' % LABELS.get(w, 'Shop')
                    n += 1
    for e in root.get('entities', []):
        nbt = e['nbt']
        if str(nbt.get('id')) not in PACK_ENTITY_IDS:
            continue
        worker = by_key.get(key(nbt)) or by_key.get(('name', str(nbt.get('CustomName'))))
        if worker is None:
            raise SystemExit('%s: no store worker matches merchant %s' % (path, nbt.get('CustomName')))
        e['nbt'] = placeholder(nbt, worker)
        n += 1
    nbt_io.write_file(path, root)
    return n


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 1
    by_key = workers(argv[0])
    total = 0
    for target in argv[1:]:
        files = glob.glob(os.path.join(target, '**', '*.nbt'), recursive=True) if os.path.isdir(target) else [target]
        for f in files:
            n = strip(f, by_key)
            if n:
                print('%s: %d merchant(s)/sign line(s) replaced' % (f, n))
                total += n
    print('done: %d merchant(s) replaced' % total)
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
