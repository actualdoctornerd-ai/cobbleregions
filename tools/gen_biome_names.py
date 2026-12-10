"""gen_biome_names.py : writes every Cobble Regions biome's display name into assets/cobbleregions/lang/en_us.json.

The Pokenav (Cobblenav) shows "Unknown Biome" for a biome with no name under biome.<namespace>.<path>, path kept as it is
(slashes included); the minimap and other mods look under the same key with the slashes as dots. Both are written. Run it
after gen_cave_biomes.py or gen_lake_biomes.py adds a biome."""
import glob, json, os

from gen_cave_biomes import CAVES, RES

NAMES = {   # biome path -> name, where the cave table's section title isn't the name a player should read
    'city': 'City',
    'lake/lake_of_rage': 'Lake of Rage',
    'lake/mt_chimney_crater': 'Mt. Chimney Crater',
    'cave/victory_road_kanto': 'Victory Road',
    'cave/victory_road_hoenn': 'Victory Road',
    'cave/victory_road_sinnoh': 'Victory Road',
    'cave/victory_road_unova': 'Victory Road',
    'cave/coronet_south': 'Mt. Coronet',
    'cave/coronet_north': 'Mt. Coronet',
    'cave/maniac_tunnel': 'Maniac Tunnel',
    'cave/fiery_path': 'Fiery Path',
}


def name_of(path, titles):
    if path in NAMES:
        return NAMES[path]
    slug = path.split('/')[-1]
    if slug.startswith('grand_underground_'):
        return 'Grand Underground'
    return titles.get(slug) or slug.replace('_', ' ').title()


def main():
    titles = {slug: title for slug, title, _, _ in CAVES}
    base = os.path.join(RES, 'data', 'cobbleregions', 'worldgen', 'biome')
    lang = os.path.join(RES, 'assets', 'cobbleregions', 'lang', 'en_us.json')
    with open(lang, encoding='utf-8') as f:
        out = {k: v for k, v in json.load(f).items() if not k.startswith('biome.cobbleregions.')}
    for p in glob.glob(os.path.join(base, '**', '*.json'), recursive=True):
        path = os.path.relpath(p, base).replace(os.sep, '/')[:-5]
        for key in {path, path.replace('/', '.')}:
            out['biome.cobbleregions.' + key] = name_of(path, titles)
    with open(lang, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, indent=2, sort_keys=True, ensure_ascii=False)
        f.write('\n')
    print(len(out), 'names')


if __name__ == '__main__':
    main()
