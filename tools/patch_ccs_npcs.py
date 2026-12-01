"""Bring the Cobblemon Cities & Structures (CCS) NPCs of an already generated Cobble Regions world in line with
gen/CcsNpcs.java (offline, server stopped).

Worlds generated before CcsNpcs have every CCS NPC its buildings carry. This rewrites the world's entity region
files (<world>/entities/*.mca, and the same in other dimensions) with the mod's rules:

  * townsfolk are removed: NPCClass "ccs:npc" with a generic name (Lass, Gentleman, Scientist...) whose dialogue only
    talks, and the chatter Pokemon (Chansey at the counter, Psyduck, Clefairy...);
  * Nurse Joy (her dialogue heals) becomes COBBLEVERSE's bca:stores/store_workers/nurse_joy villager;
  * shop clerks become the matching COBBLEVERSE merchant (pokemart_shopkeeper, shopkeeper_ds_*), whether they are
    still CCS NPCs or were already turned into a CobbleDollars merchant with the CCS shop by gen/MerchantSwap;
  * everything else is kept: trainers and gym leaders, trades, gifts, guides, named story NPCs, teleport pads, slot
    machines, item balls, the game center's coin seller.

Replacements get the CCS NPC's Pos and Rotation and a new UUID; their NBT is read from the COBBLEVERSE datapack zip
on disk (nothing of COBBLEVERSE is stored in Cobble Regions). The CCS jar is read for the dialogues. Each changed region
file is first copied to <file>.bak (an existing .bak, from an earlier run, is kept: it is the original).

    python tools/patch_ccs_npcs.py <world> [--pack COBBLEVERSE-DP-v32.zip] [--ccs "Cobblemon Cities & Structures.jar"]
                                           [--dry-run] [--count]

--pack and --ccs default to <world>/../datapacks/COBBLEVERSE-DP*.zip and <world>/../mods/Cobblemon Cities*.jar.
--dry-run prints what would change and writes nothing. --count only prints entity counts (by type and NPC class).
Run it with the server stopped.
"""
import argparse
import collections
import glob
import json
import os
import re
import shutil
import struct
import sys
import uuid
import zipfile
import zlib
import gzip
import io

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'prototypes', 'skyscrapers'))
import nbt_io  # noqa: E402

# Same tables as gen/CcsNpcs.java.
GENERIC = {"gentleman", "lass", "youngster", "breeder", "camper", "rich boy", "bug catcher", "hiker", "swimmer",
           "psychic", "scientist", "fishing guru", "fishing guru's brother", "guitarist", "chef", "sailor", "medium",
           "channeler", "black belt", "farmer", "employee", "cashier", "team rocket grunt"}
SHOP_RE = re.compile(r"cobblemerchant open shop ([a-z0-9_.-]+:[a-z0-9_./-]+)")
FOOD = {"cerulean/icecream", "cinnabar/lava_cookie", "fuchsia/ponigiri", "pewter/pewter_fries",
        "viridian/farmer_1", "viridian/farmer_2"}


def worker_for_shop(shop):
    p = shop.split(':', 1)[1]
    if p in ("pokemart_1", "pokemart_remote", "celadon/2f"): return "pokemart_shopkeeper"
    if p == "pokemart_2": return "shopkeeper_ds_special_balls"
    if p == "celadon/3f": return "shopkeeper_ds_general"
    if p == "celadon/4f": return "shopkeeper_ds_ev-stone"
    if p == "celadon/5f": return "shopkeeper_ds_battle_items"
    if p == "celadon/flower": return "shopkeeper_ds_mulch"
    if p in FOOD: return "shopkeeper_ds_food"
    return "shopkeeper_ds_special_balls" if p.endswith("/pokemart") else None


def display_name(s):
    m = re.search(r'"(?:translate|text)"\s*:\s*"([^"]*)"', s or '')
    return (m.group(1) if m else (s or '').replace('"', '')).strip().lower()


# ------------------------------------------------------------------ CCS data (dialogues, shops)
def load_ccs(jar):
    dialogues, shops = {}, {}
    with zipfile.ZipFile(jar) as z:
        for m in z.namelist():
            if m.startswith('data/ccs/dialogues/') and m.endswith('.json'):
                t = z.read(m).decode('utf-8', 'replace')
                sm = SHOP_RE.search(t)
                dialogues['ccs:' + m.rsplit('/', 1)[1][:-5]] = {
                    'heals': 'can_heal_at_healer' in t, 'shop': sm.group(1) if sm else None,
                    'acts': 'run_script(' in t or 'run_command(' in t}
            elif m.startswith('data/ccs/cobbledollars/shop/') and m.endswith('.json'):
                sid = 'ccs:' + m[len('data/ccs/cobbledollars/shop/'):-5]
                try:
                    shops[sid] = shop_signature(json.loads(z.read(m)))
                except ValueError:
                    pass
    return dialogues, shops


def shop_signature(cats):
    """CCS shop json -> ((category, (item ids...)), ...) as gen/MerchantSwap writes it into CobbleMerchantShop."""
    out = []
    for c in cats if isinstance(cats, list) else []:
        if not isinstance(c, dict) or 'offers' not in c: continue
        items = tuple(o['item'] for o in c['offers']
                      if isinstance(o, dict) and isinstance(o.get('item'), str) and 'price' in o)
        if items: out.append((c.get('name', 'Shop'), items))
    return tuple(out)


def merchant_signature(nbt):
    shop = nbt.get('CobbleMerchantShop')
    if not isinstance(shop, list): return None
    out = []
    for c in shop:
        if not isinstance(c, dict): return None
        items = tuple(str(o.get('Item', {}).get('id')) for o in c.get('Offers', []) if isinstance(o, dict))
        out.append((str(c.get('Category')), items))
    return tuple(out)


def load_workers(pack, names):
    out = {}
    with zipfile.ZipFile(pack) as z:
        for name in names:
            m = 'data/bca/structure/stores/store_workers/%s.nbt' % name
            if m not in z.namelist(): continue
            for e in nbt_io.read_typed_bytes(z.read(m)).get('entities', []):
                eid = str(e['nbt'].get('id'))
                if eid == 'cobbledollars:cobble_merchant' or (name == 'nurse_joy' and eid == 'minecraft:villager'):
                    out[name] = e['nbt']
                    break
    return out


# ------------------------------------------------------------------ rules
class Rules:
    def __init__(self, dialogues, shops, workers):
        self.dialogues, self.workers = dialogues, workers
        self.shop_by_sig = {sig: sid for sid, sig in shops.items() if sig}

    def decide(self, e):
        """('keep'|'drop'|'swap', label, worker)"""
        eid = str(e.get('id'))
        if eid == 'cobbledollars:cobble_merchant':   # a CCS clerk gen/MerchantSwap already turned into a merchant
            if 'translate' not in str(e.get('CustomName', '')): return 'keep', None, None
            sid = self.shop_by_sig.get(merchant_signature(e))
            if sid is None: return 'keep', None, None
            w = worker_for_shop(sid)
            return ('swap', 'clerk (merchant) -> ' + w, w) if w else ('keep', 'clerk kept', None)
        if eid != 'cobblemon:npc': return 'keep', None, None
        cls = str(e.get('NPCClass', ''))
        if not cls.startswith('ccs:'): return 'keep', None, None
        if cls != 'ccs:npc': return 'keep', 'kept ' + cls[4:], None
        inter = e.get('Interaction', {})
        if not isinstance(inter, dict) or inter.get('Type') != 'dialogue': return 'drop', 'chatter left out', None
        d = self.dialogues.get(str(inter.get('Dialogue')))
        if d is None: return 'keep', 'kept (unknown dialogue)', None
        w = 'nurse_joy' if d['heals'] else worker_for_shop(d['shop']) if d['shop'] else None
        if w: return 'swap', ('nurse -> ' if d['heals'] else 'clerk -> ') + w, w
        if d['heals'] or d['shop'] or d['acts']: return 'keep', 'kept', None
        if display_name(str(e.get('CustomName', ''))) not in GENERIC: return 'keep', 'kept story NPC', None
        return 'drop', 'townsfolk left out', None

    def replacement(self, e, worker):
        src = self.workers.get(worker)
        if src is None: return None
        m = {k: v for k, v in src.items() if k not in ('UUID', 'AABB')}
        m = copy_tag(m)
        for k in ('Pos', 'Rotation'):
            if k in e: m[k] = e[k]
        m['UUID'] = nbt_io.IntArray(list(struct.unpack('>4i', uuid.uuid4().bytes)))
        return m


def copy_tag(v):
    if isinstance(v, dict): return {k: copy_tag(x) for k, x in v.items()}
    if isinstance(v, nbt_io.List): return nbt_io.List(v.tag, [copy_tag(x) for x in v])
    if isinstance(v, nbt_io.IntArray): return nbt_io.IntArray(v)
    if isinstance(v, nbt_io.LongArray): return nbt_io.LongArray(v)
    if isinstance(v, list): return [copy_tag(x) for x in v]
    return v


# ------------------------------------------------------------------ region files
def read_region(path):
    with open(path, 'rb') as f:
        data = f.read()
    chunks = {}
    if len(data) < 8192: return chunks
    for i in range(1024):
        off = int.from_bytes(data[i * 4:i * 4 + 3], 'big')
        cnt = data[i * 4 + 3]
        if off == 0 or cnt == 0: continue
        ts = data[4096 + i * 4:4096 + i * 4 + 4]
        s = off * 4096
        length = int.from_bytes(data[s:s + 4], 'big')
        ctype = data[s + 4]
        chunks[i] = [ts, ctype, data[s + 5:s + 4 + length], None]   # [timestamp, compression, payload, new payload]
    return chunks


def decode(ctype, payload):
    if ctype == 1: return gzip.decompress(payload)
    if ctype == 2: return zlib.decompress(payload)
    if ctype == 3: return payload
    return None   # lz4 or external (.mcc): left alone


def encode_root(root):
    buf = io.BytesIO()
    buf.write(struct.pack('>b', 10))
    nbt_io._w_payload(buf, 8, '')
    nbt_io._w_payload(buf, 10, root)
    return buf.getvalue()


def write_region(path, chunks):
    header, ts_table, body = bytearray(4096), bytearray(4096), bytearray()
    sector = 2
    for i in sorted(chunks):
        ts, ctype, payload, new = chunks[i]
        if new is not None:
            ctype, payload = 2, zlib.compress(new)
        blob = struct.pack('>I', len(payload) + 1) + bytes([ctype]) + payload
        blob += b'\0' * (-len(blob) % 4096)
        n = len(blob) // 4096
        if n > 255: raise ValueError('%s: chunk %d is too big for the region file' % (path, i))
        header[i * 4:i * 4 + 4] = sector.to_bytes(3, 'big') + bytes([n])
        ts_table[i * 4:i * 4 + 4] = ts
        body += blob
        sector += n
    tmp = path + '.tmp'
    with open(tmp, 'wb') as f:
        f.write(bytes(header) + bytes(ts_table) + bytes(body))
    os.replace(tmp, path)


def entity_dirs(world):
    out = []
    for dp, dirs, _ in os.walk(world):
        if os.path.basename(dp) == 'entities': out.append(dp)
    return sorted(out)


def server_running(world):
    lock = os.path.join(world, 'session.lock')
    if not os.path.exists(lock): return False
    try:
        with open(lock, 'r+b') as f:
            f.read(1)
        return False
    except OSError:
        return True


def label_of(e):
    eid = str(e.get('id'))
    if eid == 'cobblemon:npc': return '%s %s' % (eid, e.get('NPCClass', '?'))
    if eid in ('cobbledollars:cobble_merchant', 'minecraft:villager'):
        return '%s "%s"' % (eid, display_name(str(e.get('CustomName', ''))))
    return eid


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    ap.add_argument('world')
    ap.add_argument('--pack')
    ap.add_argument('--ccs')
    ap.add_argument('--dry-run', action='store_true')
    ap.add_argument('--count', action='store_true', help='only print entity counts')
    a = ap.parse_args()
    world = os.path.abspath(a.world)
    server = os.path.dirname(world)

    if a.count:
        c = collections.Counter()
        for d in entity_dirs(world):
            for path in glob.glob(os.path.join(d, 'r.*.mca')):
                for ts, ctype, payload, _ in read_region(path).values():
                    raw = decode(ctype, payload)
                    if raw is None: continue
                    for e in nbt_io.read_typed_bytes(raw).get('Entities', []):
                        if str(e.get('id')) in ('cobblemon:npc', 'cobbledollars:cobble_merchant', 'minecraft:villager'):
                            c[label_of(e)] += 1
        for k, v in sorted(c.items()): print('%5d  %s' % (v, k))
        return

    if server_running(world):
        sys.exit('The world is in use (session.lock is locked): stop the server first.')
    pack = a.pack or next(iter(sorted(glob.glob(os.path.join(server, 'datapacks', 'COBBLEVERSE-DP*.zip')))), None)
    ccs = a.ccs or next(iter(sorted(glob.glob(os.path.join(server, 'mods', 'Cobblemon Cities*.jar')))), None)
    if not ccs or not os.path.exists(ccs): sys.exit('Cobblemon Cities & Structures jar not found: pass --ccs')
    dialogues, shops = load_ccs(ccs)
    names = {'nurse_joy'} | {w for w in (worker_for_shop(s) for s in shops) if w}
    workers = load_workers(pack, names) if pack and os.path.exists(pack) else {}
    print('CCS: %d dialogues, %d shops (%s)' % (len(dialogues), len(shops), os.path.basename(ccs)))
    print('COBBLEVERSE workers: %s (%s)' % (sorted(workers) or 'none - nurses and clerks stay', pack and os.path.basename(pack)))
    rules = Rules(dialogues, shops, workers)

    counts, files = collections.Counter(), 0
    for d in entity_dirs(world):
        for path in sorted(glob.glob(os.path.join(d, 'r.*.mca'))):
            chunks = read_region(path)
            changed = False
            for ch in chunks.values():
                raw = decode(ch[1], ch[2])
                if raw is None: continue
                root = nbt_io.read_typed_bytes(raw)
                ents = root.get('Entities')
                if not ents: continue
                out, touched = nbt_io.List(10), False
                for e in ents:
                    act, label, worker = rules.decide(e)
                    if label: counts[label] += 1
                    if act == 'drop':
                        touched = True
                        continue
                    if act == 'swap':
                        r = rules.replacement(e, worker)
                        if r is None:
                            counts['  (%s missing: kept)' % worker] += 1
                        else:
                            e, touched = r, True
                    out.append(e)
                if touched:
                    root['Entities'] = out
                    ch[3] = encode_root(root)
                    changed = True
            if changed:
                files += 1
                if not a.dry_run:
                    if not os.path.exists(path + '.bak'): shutil.copy2(path, path + '.bak')
                    write_region(path, chunks)
                print(('would change ' if a.dry_run else 'changed ') + os.path.relpath(path, world))
    print()
    for k, v in sorted(counts.items()): print('%5d  %s' % (v, k))
    print('%d region file(s) %s' % (files, 'would change (dry run)' if a.dry_run else 'changed, originals in *.mca.bak'))


if __name__ == '__main__':
    main()
