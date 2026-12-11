"""gen_lake_biomes.py COBBLEMON_JAR : builds the named lakes' own biomes (gen/CaveBiomes.forLake, set by
StateBiomes.ownLakeBiome).

Writes, under src/main/resources:
  data/cobbleregions/worldgen/biome/lake/<slug>.json      the biome (no features: it only covers the lake's water)
  data/cobbleregions/spawn_pool_world/lakes/<slug>.json   its spawn table, only in that biome
  data/cobbleregions/lake_biomes.json                     lake name (normalised) -> biome slug

The spawn rules, and their check, are gen_cave_biomes' (P-21: a whole evolution line in one bucket, each species once).
Lake of Rage (P-12, maintainer 2026-12-07; more Gyarados 2026-12-09): only Magikarp and Gyarados common, near enough
half and half; the rest ordinary lake spawns. Gyarados at 40-55 (ROADMAP). Mt. Chimney's crater: Slugma and the like
on the lava (maintainer 2026-12-07); it is in no biome tag, or Cobblemon's own Slugma and Magcargo would be listed too."""
import json, os, sys

import gen_cave_biomes as G
from gen_cave_biomes import norm

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')

# slug, lake names, fluid, biome climate, lines [(bucket, a species of the line, the first stage's weight)]
LAKES = [
    ('lake_of_rage', ['Lake of Rage'], 'water', {'temperature': 0.6, 'downfall': 0.7, 'has_precipitation': True}, [
        ('common', 'magikarp', 100), ('uncommon', 'goldeen', 20), ('uncommon', 'psyduck', 18), ('uncommon', 'poliwag', 16),
        ('uncommon', 'wooper', 14), ('rare', 'slowpoke', 6), ('rare', 'lapras', 5), ('ultra-rare', 'dratini', 5)]),
    ('mt_chimney_crater', ['Mt. Chimney (Groudon) crater lake'], 'lava', {'temperature': 2.0, 'downfall': 0.0, 'has_precipitation': False}, [
        ('common', 'slugma', 70), ('uncommon', 'magby', 50), ('rare', 'heatmor', 50)]),
]
ALPHA = {'lake_of_rage': ('gyarados', '52-55')}   # in the boss bucket (maintainer 2026-12-10: "let there be alpha Gyarados")
WEIGHTS = {('lake_of_rage', 'gyarados'): 90}   # the lake's own Pokemon: near enough as many as Magikarp
G.LEVELS.update({('lake_of_rage', 'magikarp'): '15-30', ('lake_of_rage', 'gyarados'): '40-55'})


def biome(climate, fluid):
    lava = fluid == 'lava'
    return {**climate,
            'effects': {'sky_color': 7907327, 'fog_color': 10518688 if lava else 12638463,
                        'water_color': 4159204, 'water_fog_color': 329011,
                        'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0}},
            'spawners': {k: [] for k in ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature',
                                          'water_creature', 'water_ambient', 'misc')},
            'spawn_costs': {}, 'carvers': {}, 'features': [[] for _ in range(11)]}


def spawns(slug, fluid, table, dex):
    out = G.spawn_entries(slug, f'cobbleregions:lake/{slug}', [(b, k, float(w), fluid) for b, k, w in table], dex, sky=True)
    for e in out: e['weight'] = float(WEIGHTS.get((slug, e['pokemon']), e['weight']))
    if slug in ALPHA:
        k, lv = ALPHA[slug]
        out.append({'id': f'{slug}-{k}-alpha', 'type': 'pokemon', 'pokemon': f'{k} alpha=true', 'bucket': 'boss', 'level': lv, 'weight': 5.0,
                    'condition': {'biomes': [f'cobbleregions:lake/{slug}']}, 'spawnablePositionType': 'submerged'})
    return {'enabled': True, 'neededInstalledMods': [], 'neededUninstalledMods': [], 'spawns': out}


def main(jar):
    dex = G.Dex(jar)
    dd = os.path.join(RES, 'data', 'cobbleregions')
    bdir, sdir = os.path.join(dd, 'worldgen', 'biome', 'lake'), os.path.join(dd, 'spawn_pool_world', 'lakes')
    os.makedirs(bdir, exist_ok=True); os.makedirs(sdir, exist_ok=True)
    mapping = {}
    for slug, names, fluid, climate, table in LAKES:
        json.dump(biome(climate, fluid), open(os.path.join(bdir, slug + '.json'), 'w', encoding='utf-8'), indent=2)
        json.dump(spawns(slug, fluid, table, dex), open(os.path.join(sdir, slug + '.json'), 'w', encoding='utf-8'), indent=1)
        for n in names: mapping[norm(n)] = slug
        print(slug, len(table), 'lines')
    json.dump(mapping, open(os.path.join(dd, 'lake_biomes.json'), 'w', encoding='utf-8'), indent=1, sort_keys=True)
    if not G.checked(dex): raise SystemExit(1)


if __name__ == '__main__':
    main(sys.argv[1])
