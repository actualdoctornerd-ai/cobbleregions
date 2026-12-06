"""gen_cave_biomes.py VANILLA_DATA COBBLEMON_JAR : builds the cave biomes from docs/proposals/cave-biomes.md.

Writes, under src/main/resources:
  data/cobbleregions/worldgen/biome/cave/<slug>.json   a copy of its base vanilla biome (features, carvers, mobs, effects),
                                                     so the cave keeps that biome's decoration (minus DROP)
  data/cobbleregions/spawn_pool_world/caves/<slug>.json the cave's spawn table, only in that biome
  data/cobbleregions/cave_biomes.json                place name (normalised) -> biome slug, read by gen/CaveBiomes

VANILLA_DATA: the 1.21.1 data generator's output root (java -DbundlerMainClass=net.minecraft.data.Main -jar server.jar
--server --output DIR; the biomes are in DIR/data/minecraft/worldgen/biome). COBBLEMON_JAR: Cobblemon's jar, for each
species' usual levels and its evolutions.

Rules (decided 2026-12-04): only these tables spawn in a cave biome; levels are Cobblemon's usual range raised to at
least 20, and 55-65 for anything whose usual range reaches 55+; water species spawn in the cave's water and on a rod."""
import json, os, re, sys, unicodedata, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')

# slug, proposal section, base vanilla biome, place names (caverns, cave routes; "X entrance" passages follow X)
CAVES = [
    ('dark_cave', 'Dark Cave', 'stony_peaks', ['Dark Cave']),
    ('slowpoke_well', 'Slowpoke Well', 'stony_peaks', ['Slowpoke Well']),
    ('mt_mortar', 'Mt. Mortar', 'dripstone_caves', ['Mt. Mortar']),
    ('dragons_den', "Dragon's Den", 'stony_peaks', ['Dragon’s Den']),
    ('mt_silver', 'Mt. Silver', 'stony_peaks', ['Mt. Silver']),
    ('whirl_islands', 'Whirl Islands', 'stony_peaks', ['Whirl Islands']),
    ('ruins_of_alph', 'Ruins of Alph', 'stony_peaks', ['Ruins of Alph · chambers']),
    ('cerulean_cave', 'Cerulean Cave', 'stony_peaks', ['Cerulean Cave']),
    ('seafoam_islands', 'Seafoam Islands', 'frozen_peaks', ['Seafoam Islands']),
    ('tohjo_falls', 'Tohjo Falls', 'stony_peaks', ['Tohjo Falls']),
    ('union_cave', 'Union Cave', 'stony_peaks', ['32–33 / Union Cave']),
    ('ice_path', 'Ice Path', 'frozen_peaks', ['44 / Ice Path']),
    ('mt_moon', 'Mt. Moon', 'dripstone_caves', ['3–4 / Mt. Moon']),
    ('rock_tunnel', 'Rock Tunnel', 'stony_peaks', ['10 / Rock Tunnel']),
    ('victory_road_kanto', 'Victory Road (Kanto / Johto)', 'stony_peaks', ['22–23 / Victory Road']),
    ('digletts_cave', "Diglett's Cave", 'stony_peaks', ['Diglett’s Cave']),
    ('granite_cave', 'Granite Cave', 'stony_peaks', ['Granite Cave']),
    ('meteor_falls', 'Meteor Falls', 'stony_peaks', ['Meteor Falls']),
    ('fiery_path', 'Fiery Path / Mt. Chimney depths', 'dripstone_caves', ['Fiery Path / Mt. Chimney depths']),
    ('shoal_cave', 'Shoal Cave', 'frozen_peaks', ['Shoal Cave']),
    ('seafloor_cavern', 'Seafloor Cavern', 'stony_peaks', ['Seafloor Cavern']),
    ('cave_of_origin', 'Cave of Origin', 'stony_peaks', ['Cave of Origin']),
    ('new_mauville', 'New Mauville', 'stony_peaks', ['New Mauville']),
    ('scorched_slab', 'Scorched Slab', 'dripstone_caves', ['Scorched Slab']),
    ('rusturf_tunnel', 'Rusturf Tunnel', 'stony_peaks', ['116 / Rusturf']),
    ('victory_road_hoenn', 'Victory Road (Hoenn)', 'stony_peaks', ['Victory Road']),
    ('mt_coronet', 'Mt. Coronet', 'stony_peaks', ['Mt. Coronet', 'Mt. Coronet / Spear Pillar path']),
    ('coronet_south', 'Route 207-208 (Mt. Coronet south passage)', 'stony_peaks', ['207–208']),
    ('coronet_north', 'Route 211 (Mt. Coronet north passage)', 'stony_peaks', ['211']),
    ('wayward_cave', 'Wayward Cave', 'stony_peaks', ['Wayward Cave']),
    ('maniac_tunnel', 'Ruin Maniac Cave / Maniac Tunnel', 'stony_peaks', ['Ruin Maniac Cave / Maniac Tunnel']),
    ('turnback_cave', 'Turnback Cave', 'deep_dark', ['Turnback Cave']),
    ('victory_road_sinnoh', 'Pokémon League · Victory Road', 'stony_peaks', ['Pokémon League · Victory Road']),
    ('stark_mountain', 'Stark Mountain', 'dripstone_caves', ['Stark Mountain']),
    ('iron_island', 'Iron Island', 'stony_peaks', ['Iron Island']),
    ('oreburgh_gate', 'Oreburgh Gate', 'stony_peaks', ['203 / Oreburgh Gate']),
    ('ravaged_path', 'Ravaged Path', 'stony_peaks', ['204–205 / Ravaged Path']),
    ('wellspring_cave', 'Wellspring Cave', 'lush_caves', ['Wellspring Cave']),
    ('mistralton_cave', 'Mistralton Cave', 'stony_peaks', ['Mistralton Cave']),
    ('giant_chasm', 'Giant Chasm', 'lush_caves', ['Giant Chasm']),
    ('seaside_cave', 'Seaside Cave', 'stony_peaks', ['Seaside Cave']),
    ('clay_tunnel', 'Clay Tunnel', 'stony_peaks', ['Clay Tunnel']),
    ('relic_passage', 'Relic Passage', 'stony_peaks', ['Relic Passage']),
    ('relic_castle', 'Relic Castle', 'stony_peaks', ['Relic Castle']),
    ('challengers_cave', "Challenger's Cave", 'stony_peaks', ['Challenger’s Cave']),
    ('chargestone_cave', 'Chargestone Cave', 'dripstone_caves', ['6 / Chargestone Cave']),
    ('twist_mountain', 'Twist Mountain', 'stony_peaks', ['7 / Twist Mountain']),
    ('victory_road_unova', 'Victory Road (Unova)', 'stony_peaks', ['22–23 / Victory Road / Victory Road']),
] + [(f'grand_underground_{s}', f'Grand Underground · {s} sector', b, [f'Grand Underground · {s} sector'])
     for s, b in (('southwest', 'lush_caves'), ('southeast', 'lush_caves'), ('central', 'stony_peaks'),
                  ('northwest', 'stony_peaks'), ('northeast', 'dripstone_caves'), ('northern', 'frozen_peaks'))]

BUCKETS = ('common', 'uncommon', 'rare', 'ultra-rare')
# Base-biome features that would fill a cave route or chamber: large dripstone columns, dripstone clusters and stalactites
# (Mt. Moon's route came out full of them), and lush caves' clay pools (water on the path).
DROP = {'minecraft:large_dripstone', 'minecraft:dripstone_cluster', 'minecraft:pointed_dripstone', 'minecraft:lush_caves_clay'}


def norm(name):
    s = unicodedata.normalize('NFKD', name).encode('ascii', 'ignore').decode().lower()
    return re.sub(r'[^a-z0-9]+', '_', s).strip('_')


def species_data(jar):
    """Cobblemon's usual level range per species {key: (lo, hi)} and every species key."""
    lv, keys = {}, set()
    with zipfile.ZipFile(jar) as z:
        for n in z.namelist():
            if n.startswith('data/cobblemon/species/') and n.endswith('.json'):
                keys.add(n.rsplit('/', 1)[1][:-5])
            if n.startswith('data/cobblemon/spawn_pool_world/') and n.endswith('.json'):
                try: d = json.loads(z.read(n))
                except Exception: continue
                for sp in d.get('spawns', []):
                    p = (sp.get('pokemon') or '').split()
                    m = re.match(r'(\d+)-(\d+)', str(sp.get('level', '')))
                    if p and m:
                        lo, hi = int(m.group(1)), int(m.group(2))
                        o = lv.get(p[0]); lv[p[0]] = (min(lo, o[0]), max(hi, o[1])) if o else (lo, hi)
    return lv, keys


def key(name):
    s = name.replace('♀', 'f').replace('♂', 'm')
    s = unicodedata.normalize('NFKD', s).encode('ascii', 'ignore').decode()
    return re.sub(r'[^a-z0-9]', '', s.lower())


def levels(k, lv):
    lo, hi = lv.get(k, (20, 30))
    if hi >= 55: return '55-65'
    lo = max(lo, 20); hi = max(hi, lo + 5)
    return f'{lo}-{hi}'


def tables(md):
    """{section: {'land'|'water': [(bucket, species, weight)]}} from the proposal."""
    out, cur, hab = {}, None, None
    for line in open(md, encoding='utf-8'):
        if line.startswith('### '):
            cur = out.setdefault(line[4:].strip(), {'land': [], 'water': []}); hab = None; continue
        if cur is None: continue
        if line.startswith('- **Cave floor'): hab = 'land'; continue
        if line.startswith('- **Water'): hab = 'water'; continue
        if line.startswith('- ') or not line.strip(): hab = None if line.startswith('- ') else hab; continue
        m = re.match(r'\s+- (common|uncommon|rare|ultra-rare): (.*)', line)
        if not m or hab is None: continue
        for item in m.group(2).split(', '):
            item = item.strip()
            w = re.match(r'(.+?)([↑+]*)\s+(\d+(?:\.\d+)?|·)$', item)
            name, wt = (w.group(1), w.group(3)) if w else (re.sub(r'[↑+]+$', '', item), '10')
            cur[hab].append((m.group(1), name.strip(), 5.0 if wt == '·' else max(1.0, float(wt))))
    return out


def main(vanilla, jar):
    lv, keys = species_data(jar)
    tabs = tables(os.path.join(ROOT, 'docs', 'proposals', 'cave-biomes.md'))
    bdir = os.path.join(RES, 'data', 'cobbleregions', 'worldgen', 'biome', 'cave')
    sdir = os.path.join(RES, 'data', 'cobbleregions', 'spawn_pool_world', 'caves')
    os.makedirs(bdir, exist_ok=True); os.makedirs(sdir, exist_ok=True)
    mapping, missing = {}, []
    for slug, section, base, names in CAVES:
        b = json.load(open(os.path.join(vanilla, 'data', 'minecraft', 'worldgen', 'biome', base + '.json'), encoding='utf-8'))
        b['features'] = [[f for f in step if f not in DROP] for step in b['features']]
        json.dump(b, open(os.path.join(bdir, slug + '.json'), 'w', encoding='utf-8'), indent=2)
        for n in names: mapping[norm(n)] = slug
        t = tabs.get(section)
        if t is None: raise SystemExit(f'no table for {section}')
        spawns = []
        biome = f'cobbleregions:cave/{slug}'
        for hab in ('land', 'water'):
            seen = set()
            for bucket, name, w in t[hab]:
                k = key(name)
                if k not in keys: missing.append(f'{section}: {name}'); continue
                if k in seen: continue
                seen.add(k)
                base_entry = {'type': 'pokemon', 'pokemon': k, 'bucket': bucket, 'level': levels(k, lv), 'weight': w,
                              'condition': {'biomes': [biome], 'canSeeSky': False}}
                if hab == 'land':
                    spawns.append({'id': f'{slug}-{k}', **base_entry, 'spawnablePositionType': 'grounded'})
                else:
                    spawns.append({'id': f'{slug}-{k}-water', **base_entry, 'spawnablePositionType': 'submerged'})
                    spawns.append({'id': f'{slug}-{k}-rod', **base_entry, 'spawnablePositionType': 'fishing',
                                   'condition': {'biomes': [biome]}})
        json.dump({'enabled': True, 'neededInstalledMods': [], 'neededUninstalledMods': [], 'spawns': spawns},
                  open(os.path.join(sdir, slug + '.json'), 'w', encoding='utf-8'), indent=1)
        print(f'{slug:28s} {base:16s} {len(spawns):3d} spawns')
    dd = os.path.join(RES, 'data', 'cobbleregions')
    json.dump(mapping, open(os.path.join(dd, 'cave_biomes.json'), 'w', encoding='utf-8'), indent=1, sort_keys=True)
    if missing: print('not in Cobblemon (skipped):', '; '.join(missing))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
