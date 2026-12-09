"""gen_lake_biomes.py : builds the named lakes' own biomes (gen/CaveBiomes.forLake, set by StateBiomes.ownLakeBiome).

Writes, under src/main/resources:
  data/cobbleregions/worldgen/biome/lake/<slug>.json      the biome (no features: it only covers the lake's water)
  data/cobbleregions/spawn_pool_world/lakes/<slug>.json   its spawn table, only in that biome
  data/cobbleregions/lake_biomes.json                     lake name (normalised) -> biome slug
  data/cobblemon/tags/worldgen/biome/is_volcanic.json     the lava lakes, so Cobblemon's own lava spawns apply too

Lake of Rage (P-12, maintainer 2026-12-07; more Gyarados 2026-12-09): only Magikarp and Gyarados common, Gyarados most
of the uncommon bucket too; the rest ordinary lake spawns. Gyarados at 40-55 (ROADMAP). Mt. Chimney's crater: Slugma and
the like on the lava (maintainer 2026-12-07)."""
import json, os, re, unicodedata

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')

# slug, lake names, fluid, biome climate, {bucket: [(species, weight, levels)]}
LAKES = [
    ('lake_of_rage', ['Lake of Rage'], 'water', {'temperature': 0.6, 'downfall': 0.7, 'has_precipitation': True}, {
        'common': [('magikarp', 60, '15-30'), ('gyarados', 40, '40-55')],
        'uncommon': [('gyarados', 60, '40-55'), ('goldeen', 10, '20-30'), ('psyduck', 8, '20-30'), ('poliwag', 6, '20-30'),
                     ('wooper', 6, '20-30'), ('seaking', 12, '33-45'), ('golduck', 10, '33-45'), ('poliwhirl', 10, '25-40'),
                     ('quagsire', 8, '25-40')],
        'rare': [('marill', 4, '20-30'), ('azumarill', 2, '30-45'), ('poliwrath', 3, '40-50'), ('politoed', 3, '40-50')],
    }),
    ('mt_chimney_crater', ['Mt. Chimney (Groudon) crater lake'], 'lava', {'temperature': 2.0, 'downfall': 0.0, 'has_precipitation': False}, {
        'common': [('slugma', 70, '25-35'), ('magby', 30, '25-35')],
        'uncommon': [('magcargo', 60, '38-50'), ('magmar', 40, '30-45')],
        'rare': [('magmortar', 50, '50-60'), ('heatmor', 50, '30-45')],
    }),
]


def norm(name):
    s = unicodedata.normalize('NFKD', name).encode('ascii', 'ignore').decode().lower()
    return re.sub(r'[^a-z0-9]+', '_', s).strip('_')


def biome(climate, fluid):
    lava = fluid == 'lava'
    return {**climate,
            'effects': {'sky_color': 7907327, 'fog_color': 10518688 if lava else 12638463,
                        'water_color': 4159204, 'water_fog_color': 329011,
                        'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0}},
            'spawners': {k: [] for k in ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature',
                                          'water_creature', 'water_ambient', 'misc')},
            'spawn_costs': {}, 'carvers': {}, 'features': [[] for _ in range(11)]}


def spawns(slug, fluid, table):
    b = f'cobbleregions:lake/{slug}'
    out = []
    for bucket, rows in table.items():
        for k, w, lv in rows:
            tag = '' if not any(s['pokemon'] == k for s in out) else f'-{bucket}'   # a species in two buckets: ids of their own
            e = {'type': 'pokemon', 'pokemon': k, 'bucket': bucket, 'level': lv, 'weight': float(w)}
            if fluid == 'lava':   # on the lava, as Cobblemon's own Slugma (preset "lava": a lava surface)
                out.append({'id': f'{slug}-{k}', **e, 'presets': ['lava'], 'spawnablePositionType': 'surface',
                            'condition': {'biomes': [b]}})
            else:
                out.append({'id': f'{slug}-{k}{tag}-water', **e, 'spawnablePositionType': 'submerged', 'condition': {'biomes': [b]}})
                out.append({'id': f'{slug}-{k}{tag}-surface', **e, 'spawnablePositionType': 'surface', 'condition': {'biomes': [b]}})
                out.append({'id': f'{slug}-{k}{tag}-rod', **e, 'spawnablePositionType': 'fishing', 'condition': {'biomes': [b]}})
    return {'enabled': True, 'neededInstalledMods': [], 'neededUninstalledMods': [], 'spawns': out}


def main():
    dd = os.path.join(RES, 'data', 'cobbleregions')
    bdir, sdir = os.path.join(dd, 'worldgen', 'biome', 'lake'), os.path.join(dd, 'spawn_pool_world', 'lakes')
    os.makedirs(bdir, exist_ok=True); os.makedirs(sdir, exist_ok=True)
    mapping, volcanic = {}, []
    for slug, names, fluid, climate, table in LAKES:
        json.dump(biome(climate, fluid), open(os.path.join(bdir, slug + '.json'), 'w', encoding='utf-8'), indent=2)
        json.dump(spawns(slug, fluid, table), open(os.path.join(sdir, slug + '.json'), 'w', encoding='utf-8'), indent=1)
        for n in names: mapping[norm(n)] = slug
        if fluid == 'lava': volcanic.append(f'cobbleregions:lake/{slug}')
        print(slug, sum(len(r) for r in table.values()), 'species')
    json.dump(mapping, open(os.path.join(dd, 'lake_biomes.json'), 'w', encoding='utf-8'), indent=1, sort_keys=True)
    tdir = os.path.join(RES, 'data', 'cobblemon', 'tags', 'worldgen', 'biome')
    os.makedirs(tdir, exist_ok=True)
    json.dump({'replace': False, 'values': volcanic}, open(os.path.join(tdir, 'is_volcanic.json'), 'w', encoding='utf-8'), indent=1)


if __name__ == '__main__':
    main()
