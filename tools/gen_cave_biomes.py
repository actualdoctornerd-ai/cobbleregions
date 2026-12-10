"""gen_cave_biomes.py VANILLA_DATA COBBLEMON_JAR : builds the cave biomes from docs/proposals/cave-biomes.md.
gen_cave_biomes.py --check COBBLEMON_JAR : checks every spawn table in the mod (caves, lakes, the city) against the rules.

Writes, under src/main/resources:
  data/cobbleregions/worldgen/biome/cave/<slug>.json   a copy of its base vanilla biome (features, carvers, mobs, effects),
                                                     so the cave keeps that biome's decoration (minus DROP)
  data/cobbleregions/spawn_pool_world/caves/<slug>.json the cave's spawn table, only in that biome
  data/cobbleregions/cave_biomes.json                place name (normalised) -> biome slug, read by gen/CaveBiomes

VANILLA_DATA: the 1.21.1 data generator's output root (java -DbundlerMainClass=net.minecraft.data.Main -jar server.jar
--server --output DIR; the biomes are in DIR/data/minecraft/worldgen/biome). COBBLEMON_JAR: Cobblemon's jar, for each
species' usual levels and its evolutions.

Rules. 2026-12-04: only these tables spawn in a cave biome; levels are Cobblemon's usual range raised to at least 20, and
55-65 for a last stage whose usual range reaches 55+. P-11 (2026-12-07): at least five common lines a cave. P-21
(2026-12-10): a whole evolution tree spawns in one bucket, each later stage lighter than the one before; ultra-rare only
for pseudo-legendary lines (PSEUDO) and the rarest Pokemon (RAREST); a species once per biome, since the Pokenav lists
every spawn entry (so water species have one entry in the water, not one under it and one on it, and one for the rod,
which the Pokenav lists apart). check() fails on anything else. Evolution trees and levels come from Cobblemon's data.

VANILLA_DATA may be '-' to rewrite the spawn tables, cave_biomes.json and the decoration (the biome copies keep their
base features)."""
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
    ('victory_road_unova', 'Victory Road (Unova)', 'stony_peaks', ['22–23 / Victory Road / Victory Road', '10 / Victory Road / Victory Road']),
] + [(f'grand_underground_{s}', f'Grand Underground · {s} sector', b, [f'Grand Underground · {s} sector'])
     for s, b in (('southwest', 'lush_caves'), ('southeast', 'lush_caves'), ('central', 'stony_peaks'),
                  ('northwest', 'stony_peaks'), ('northeast', 'dripstone_caves'), ('northern', 'frozen_peaks'))]

BUCKETS = ('common', 'uncommon', 'rare', 'ultra-rare')
# Base-biome features that would fill a cave route or chamber: large dripstone columns, dripstone clusters and stalactites
# (Mt. Moon's route came out full of them), and lush caves' clay pools (water on the path).
DROP = {'minecraft:large_dripstone', 'minecraft:dripstone_cluster', 'minecraft:pointed_dripstone', 'minecraft:lush_caves_clay'}

# Themed decoration and pools (maintainer 2026-12-07: "themed decor + pools"). Our own placed features, appended to the
# vegetal decoration step in DECOR_ORDER (a fixed order across every biome, so there is no feature order cycle), kept off
# the cave routes by RoadClearanceMixin. Each named cave gets its theme's set. (Pools are in the caverns' floors:
# Columns, SurfacePaintMixin.fillPool.)
LUSH = {'slowpoke_well', 'whirl_islands', 'seaside_cave', 'tohjo_falls', 'meteor_falls', 'union_cave', 'wellspring_cave',
        'grand_underground_southwest', 'grand_underground_southeast'}
CRYSTAL = {'mt_moon', 'chargestone_cave'}
DARK = {'dark_cave', 'turnback_cave'}
VOLCANIC = {'fiery_path', 'stark_mountain', 'scorched_slab'}
ICE = {'ice_path', 'seafoam_islands', 'shoal_cave', 'giant_chasm', 'grand_underground_northern'}
THEMES = {'lush': ['lush_floor', 'lush_ceiling', 'lush_vines', 'lush_spores'], 'crystal': ['crystal_floor', 'crystal_ceiling'],
          'dark': ['dark_floor', 'dark_veins'], 'volcanic': ['volcanic_floor'], 'ice': ['ice_floor'], 'stone': ['rubble']}
DECOR_ORDER = ['rubble', 'crystal_floor', 'crystal_ceiling', 'dark_floor', 'dark_veins', 'volcanic_floor', 'ice_floor',
               'lush_floor', 'lush_ceiling', 'lush_vines', 'lush_spores']
DECOR_NS = 'cobbleregions:cave_decor/'


def theme(slug):
    for name, group in (('lush', LUSH), ('crystal', CRYSTAL), ('dark', DARK), ('volcanic', VOLCANIC), ('ice', ICE)):
        if slug in group: return name
    return 'stone'


def decorate(b, slug):
    """The biome's features with this cave's decoration (any earlier decoration replaced)."""
    steps = [[f for f in step if not f.startswith(DECOR_NS)] for step in b['features']]
    t = theme(slug)
    want = set(THEMES[t])
    steps[9] += [DECOR_NS + k for k in DECOR_ORDER if k in want]
    b['features'] = steps
    return b


def _w(*entries):
    return {'type': 'minecraft:weighted_state_provider', 'entries': [{'weight': w, 'data': st} for w, st in entries]}


def _b(name, **props):
    return {'Name': 'minecraft:' + name, **({'Properties': props} if props else {})}


def _patch(ground, veg, chance, radius, surface='floor', water=False, depth=1):
    return {'type': 'minecraft:waterlogged_vegetation_patch' if water else 'minecraft:vegetation_patch', 'config': {
        'replaceable': '#minecraft:moss_replaceable', 'ground_state': ground,
        'vegetation_feature': {'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': veg}}, 'placement': []},
        'surface': surface, 'depth': depth, 'extra_bottom_block_chance': 0.5 if water else 0.0, 'vertical_range': 5,
        'vegetation_chance': chance, 'xz_radius': {'type': 'minecraft:uniform', 'min_inclusive': radius[0], 'max_inclusive': radius[1]},
        'extra_edge_column_chance': 0.4}}


def _blob(patch, tries=7, spread=5):
    """Small patches scattered round one spot: an irregular blob (one vegetation patch is a square)."""
    return {'type': 'minecraft:random_patch', 'config': {'tries': tries, 'xz_spread': spread, 'y_spread': 2,
                                                         'feature': {'feature': patch, 'placement': []}}}


def _ref_veg(ground, veg_id, radius, surface='floor'):
    p = _patch(ground, AIR, 0.0, radius, surface)
    p['config']['vegetation_feature'] = {'feature': veg_id, 'placement': []}
    p['config']['vegetation_chance'] = 0.6 if surface == 'floor' else 0.1
    return p


def _place(feature, count, up=False):
    return {'feature': feature, 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'above_bottom': 0}, 'max_inclusive': {'absolute': 256}}},
        {'type': 'minecraft:environment_scan', 'direction_of_search': 'up' if up else 'down', 'max_steps': 12,
         'target_condition': {'type': 'minecraft:solid'},
         'allowed_search_condition': {'type': 'minecraft:matching_blocks', 'blocks': ['minecraft:air', 'minecraft:cave_air']}},
        {'type': 'minecraft:random_offset', 'xz_spread': 0, 'y_spread': -1 if up else 1}, {'type': 'minecraft:biome'}]}


AIR = {'type': 'minecraft:simple_state_provider', 'state': _b('air')}
UP = dict(waterlogged='false')
DECOR = {   # name: (configured feature, or a vanilla configured feature id; placements per chunk; on the ceiling)
    'rubble': (_blob(_patch(_w((3, _b('cobblestone')), (2, _b('mossy_cobblestone')), (2, _b('gravel'))),
                            _w((3, _b('brown_mushroom')), (1, _b('red_mushroom'))), 0.1, (1, 2))), 16, False),
    'crystal_floor': (_blob(_patch(_w((3, _b('calcite')), (2, _b('amethyst_block'))),
                                   _w((3, _b('amethyst_cluster', facing='up', **UP)), (2, _b('large_amethyst_bud', facing='up', **UP)),
                                      (2, _b('medium_amethyst_bud', facing='up', **UP))), 0.3, (1, 2))), 18, False),
    'crystal_ceiling': (_blob(_patch(_w((3, _b('calcite')), (2, _b('amethyst_block'))),
                                     _w((3, _b('amethyst_cluster', facing='down', **UP)), (2, _b('large_amethyst_bud', facing='down', **UP))),
                                     0.3, (1, 2), surface='ceiling')), 14, True),
    'dark_floor': (_blob(_patch(_w((4, _b('sculk')), (1, _b('tuff'))), AIR, 0.0, (1, 3))), 18, False),
    'dark_veins': ('minecraft:sculk_vein', 60, False),
    'volcanic_floor': (_blob(_patch(_w((2, _b('magma_block')), (2, _b('basalt', axis='y')), (2, _b('blackstone')), (1, _b('smooth_basalt'))), AIR, 0.0, (1, 3))), 18, False),
    'ice_floor': (_blob(_patch(_w((3, _b('packed_ice')), (1, _b('blue_ice')), (2, _b('snow_block'))), AIR, 0.0, (1, 3))), 18, False),
    'lush_floor': (_blob(_ref_veg({'type': 'minecraft:simple_state_provider', 'state': _b('moss_block')}, 'minecraft:moss_vegetation', (1, 3))), 20, False),
    'lush_ceiling': (_blob(_ref_veg({'type': 'minecraft:simple_state_provider', 'state': _b('moss_block')}, 'minecraft:cave_vine_in_moss', (1, 3), 'ceiling')), 14, True),
    'lush_vines': ('minecraft:cave_vine', 60, True),
    'lush_spores': ('minecraft:spore_blossom', 12, True),
}


def write_decor():
    dd = os.path.join(RES, 'data', 'cobbleregions', 'worldgen')
    for sub in ('configured_feature', 'placed_feature'): os.makedirs(os.path.join(dd, sub, 'cave_decor'), exist_ok=True)
    for name, (feat, count, up) in DECOR.items():
        if isinstance(feat, dict):
            json.dump(feat, open(os.path.join(dd, 'configured_feature', 'cave_decor', name + '.json'), 'w', encoding='utf-8'), indent=1)
            feat = DECOR_NS + name
        json.dump(_place(feat, count, up), open(os.path.join(dd, 'placed_feature', 'cave_decor', name + '.json'), 'w', encoding='utf-8'), indent=1)


def norm(name):
    s = unicodedata.normalize('NFKD', name).encode('ascii', 'ignore').decode().lower()
    return re.sub(r'[^a-z0-9]+', '_', s).strip('_')


REGIONAL = ('alolan', 'galarian', 'hisuian', 'paldean')
PACK_IMPLEMENTED = {'frigibax', 'baxcalibur'}   # no model in Cobblemon, but the pack has one (Arctibax has none)


class Dex:
    """Cobblemon's species: `keys` those it implements, `usual` level range {key: (lo, hi)}, plain-form evolutions
    `pre` {key: key} and `nxt` {key: [keys]} (a regional form's own line, Hisuian Sneasel to Sneasler, isn't the cave's
    species' line), `at` {key: the level it evolves at, None for a stone, trade or friendship}, `kinds` {key: types}."""

    def __init__(self, jar):
        self.usual, self.keys, self.pre, self.nxt, self.at, self.kinds, self.legends = {}, set(), {}, {}, {}, {}, set()
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                try:
                    if n.startswith('data/cobblemon/species/') and n.endswith('.json'): self._species(n.rsplit('/', 1)[1][:-5], json.loads(z.read(n)))
                    elif n.startswith('data/cobblemon/spawn_pool_world/') and n.endswith('.json'): self._usual(json.loads(z.read(n)))
                except json.JSONDecodeError: continue
        for k, ns in self.nxt.items():
            for n in ns: self.pre[n] = k

    def _species(self, k, d):
        if d.get('implemented') or k in PACK_IMPLEMENTED: self.keys.add(k)
        self.kinds[k] = {d.get('primaryType'), d.get('secondaryType')}
        if set(d.get('labels', [])) & {'legendary', 'mythical', 'ultra_beast', 'paradox', 'restricted'}: self.legends.add(k)
        out = self.nxt.setdefault(k, [])
        for e in d.get('evolutions', []):
            name, _, aspect = e.get('result', '').strip().partition(' ')
            if not name or any(a in aspect for a in REGIONAL): continue
            if name not in out: out.append(name)
            lv = [r['minLevel'] for r in e.get('requirements', []) if r.get('variant') == 'level' and r.get('minLevel')]
            if name not in self.at or lv: self.at[name] = lv[0] if lv else None

    def _usual(self, d):
        for sp in d.get('spawns', []):
            p = (sp.get('pokemon') or '').split()
            m = re.match(r'(\d+)-(\d+)', str(sp.get('level', '')))
            if p and m:
                lo, hi = int(m.group(1)), int(m.group(2))
                o = self.usual.get(p[0]); self.usual[p[0]] = (min(lo, o[0]), max(hi, o[1])) if o else (lo, hi)

    def root(self, k):
        while k in self.pre: k = self.pre[k]
        return k

    def tree(self, k):
        """[(stage, how many evolutions from its root, how many branches it is one of)] of the species' whole tree."""
        out, todo = [], [(self.root(k), 0, 1)]
        while todo:
            n, d, b = todo.pop(0)
            if n in self.keys: out.append((n, d, b))
            ns = self.nxt.get(n, [])
            todo += [(e, d + 1, b * len(ns)) for e in ns]
        return out

    def earliest(self, k):
        """The lowest level the species can have evolved to; ten levels for an evolution by anything but level."""
        if k not in self.pre: return 1
        before = self.earliest(self.pre[k])
        return max(before, self.at.get(k) or before + 10)

    def levels(self, k):
        lo, hi = self.usual.get(k, (20, 30))
        out = [self.at[n] for n in self.nxt.get(k, []) if self.at.get(n)]   # not much past its own evolution
        if not self.nxt.get(k) and hi >= 55: lo, hi = 55, 65
        lo = max(lo, 20, self.earliest(k))
        if out: lo = max(20, self.earliest(k), min(lo, max(out) - 5))
        if out: hi = min(hi, max(out) + 4)
        return f'{lo}-{max(hi, lo + 5)}'


COMMON_LINES = 5
# The lines the ultra-rare bucket is for. On its cave's own game table a pseudo-legendary line is rare instead.
PSEUDO = {'dratini', 'larvitar', 'bagon', 'beldum', 'gible', 'deino', 'goomy', 'jangmoo', 'dreepy', 'frigibax'}
RAREST = {'larvesta', 'gimmighoul', 'rotom'}
# Lines whose bucket the maintainer set: {(biome, root): bucket}.
DECIDED = {('wayward_cave', 'gible'): 'uncommon'}
# (biome, species) allowed in two buckets: Dragon's Den's Dratini, "common and uncommon" (P-19).
TWICE = {('dragons_den', 'dratini')}
STAGE = 0.45   # a stage's weight of the one before it (shared among the branches)

# Caves with a table of their own, as the maintainer set it: [(bucket, a species of the line, weight, 'land' or 'water')].
# Dragon's Den (P-19, 2026-12-09): "common and uncommon for dratini, rare+very rare for the rest of the dragons ... Dreepy
# and bagon should be able to spawn there. Dragonites ... in the uncommon bucket, at level 50-70".
EXACT = {'dragons_den': [('common', 'magikarp', 20.0, 'water'), ('uncommon', 'dratini', 60.0, 'water'),
                         ('rare', 'bagon', 5.0, 'land'), ('rare', 'dreepy', 5.0, 'land'), ('rare', 'axew', 5.0, 'land'),
                         ('ultra-rare', 'goomy', 5.0, 'land'), ('ultra-rare', 'jangmoo', 5.0, 'land')]}
EXTRA = {'dragons_den': [('common', 'dratini', 100.0, 'water')]}   # single entries besides
LEVELS = {('dragons_den', 'dragonite'): '50-70'}


def lines(slug, rows, dex):
    """P-21: the proposal's rows [(habitat, bucket, species, weight or None, marks)] as whole evolution lines
    [[bucket, root, weight, habitat]]: one bucket a line, the commonest of its game rows (of its additions, if it only
    has those), at their top weight."""
    groups, out = {}, []
    for r in rows: groups.setdefault(dex.root(r[2]), []).append(r)
    for root, rs in groups.items():
        src = [r for r in rs if r[4] == ''] or [r for r in rs if '↑' not in r[4]] or rs
        # in the water only if it's a water (or dragon) species the cave has there; the games' Zubat over the water fly
        wet = {'water', 'dragon'} & set().union(*(dex.kinds[r[2]] for r in rs))
        hab = 'water' if wet and any(r[0] == 'water' for r in rs) else 'land'
        src = [r for r in src if r[0] == hab] or src
        bucket = min((r[1] for r in src), key=BUCKETS.index)
        if bucket == 'ultra-rare': bucket = 'rare'
        own = any(r[4] == '' and r[3] is not None for r in rs) and not slug.startswith('grand_underground')
        if root in RAREST: bucket = 'ultra-rare'
        if root in PSEUDO: bucket = 'rare' if own else 'ultra-rare'
        weight = max(r[3] or 5.0 for r in src)
        bucket = DECIDED.get((slug, root), bucket)
        out.append([bucket, root, weight, hab, not any(r[4] == '' for r in rs)])
    widen_common(slug, out)
    return [tuple(l[:4]) for l in out]


def widen_common(slug, out):
    """P-11 (maintainer 2026-12-07): Cobblemon picks the bucket first and common is ~90% of it, so a cave with one to
    three common species (Mt. Silver: Ursaring, Donphan, Quagsire; Ruins of Alph: Unown) met little else. Until the
    common bucket holds COMMON_LINES lines on the cave floor, the cave's most frequent uncommon game lines move up to it,
    then its fitting additions (+). (A cave still short gets more additions, written as common in the proposal.) A line
    moved up weighs at least half the lightest game common: at its old weight (5 for an addition) Ruins of Alph's
    common bucket was still 83% Unown."""
    land = [l for l in out if l[3] == 'land']
    common = [l for l in land if l[0] == 'common']
    least = min((l[2] for l in common if not l[4]), default=0) / 2
    free = [l for l in land if l[1] not in PSEUDO | RAREST and (slug, l[1]) not in DECIDED]
    order = sorted((l for l in free if l[0] == 'uncommon' and not l[4]), key=lambda l: -l[2]) + \
            sorted((l for l in free if l[0] != 'common' and l[4]), key=lambda l: (BUCKETS.index(l[0]), -l[2]))
    for l in order[:max(0, COMMON_LINES - len(common))]: l[0], l[2] = 'common', max(l[2], least)


def spawn_entries(slug, biome, table, dex, sky=False):
    """A biome's Cobblemon spawns: every stage of each line [(bucket, species, weight, habitat)]. habitat: 'land', 'water'
    (one entry in the water, one for the rod) or 'lava'. `sky`: under the open sky too (a lake)."""
    out = []

    def add(bucket, k, w, hab):
        e = {'type': 'pokemon', 'pokemon': k, 'bucket': bucket, 'level': LEVELS.get((slug, k)) or dex.levels(k), 'weight': round(w, 2)}
        cond = {'biomes': [biome]} if sky else {'biomes': [biome], 'canSeeSky': False}
        twice = any(s['pokemon'] == k and s['bucket'] != bucket for s in out)
        sid = f'{slug}-{k}' + (f'-{bucket}' if twice else '')
        if hab == 'land': out.append({'id': sid, **e, 'condition': cond, 'spawnablePositionType': 'grounded'})
        elif hab == 'lava': out.append({'id': sid, **e, 'presets': ['lava'], 'condition': cond, 'spawnablePositionType': 'surface'})
        else:
            out.append({'id': sid + '-water', **e, 'condition': cond, 'spawnablePositionType': 'submerged'})
            out.append({'id': sid + '-rod', **e, 'condition': {'biomes': [biome]}, 'spawnablePositionType': 'fishing'})

    for bucket, k, w, hab in table:
        for stage, depth, branches in dex.tree(k): add(bucket, stage, max(0.1, w * STAGE ** depth / branches), hab)
    for bucket, k, w, hab in EXTRA.get(slug, ()): add(bucket, k, w, hab)
    return out


def check(dex, sdir=None):
    """Every rule over every spawn file; the list of what breaks one."""
    sdir = sdir or os.path.join(RES, 'data', 'cobbleregions', 'spawn_pool_world')
    bad, n = [], 0
    for d, _, files in os.walk(sdir):
        for f in sorted(files):
            n += 1
            slug, spawns = f[:-5], [s for s in json.load(open(os.path.join(d, f), encoding='utf-8'))['spawns'] if s['type'] == 'pokemon']
            for rod in (False, True):
                es = [s for s in spawns if (s['spawnablePositionType'] == 'fishing') == rod]
                by = {}
                for s in es: by.setdefault(s['pokemon'], []).append(s)
                for k, ss in by.items():
                    if k not in dex.keys: bad.append(f'{slug}: {k} is not in Cobblemon')
                    if k in dex.legends: bad.append(f'{slug}: {k} is a legendary')
                    if len(ss) > 1 and not ((slug, k) in TWICE and len({s["bucket"] for s in ss}) == len(ss)):
                        bad.append(f'{slug}: {k} is listed {len(ss)} times')
                    for s in ss:
                        r = dex.root(k)
                        if s['bucket'] == 'ultra-rare' and r not in PSEUDO | RAREST: bad.append(f'{slug}: {k} may not be ultra-rare')
                        lo = int(str(s['level']).split('-')[0])
                        if f != 'city.json' and (slug, k) not in LEVELS and lo < dex.earliest(k): bad.append(f'{slug}: {k} at level {lo} is too young')
                for r in {dex.root(k) for k in by}:
                    tree = [t[0] for t in dex.tree(r)]
                    gone = [k for k in tree if k not in by]
                    if gone: bad.append(f'{slug}: {r} without {", ".join(gone)}')
                    tiers = {s['bucket'] for k in tree if (slug, k) not in TWICE for s in by.get(k, ())}
                    if len(tiers) > 1: bad.append(f'{slug}: the {r} line is in {", ".join(sorted(tiers))}')
                    for k in tree:
                        p = dex.pre.get(k)
                        if k in by and p in by and by[k][0]['weight'] >= max(s['weight'] for s in by[p]): bad.append(f'{slug}: {k} is not rarer than {p}')
            if os.path.basename(d) == 'caves' and slug not in EXACT:
                c = {dex.root(s['pokemon']) for s in spawns if s['bucket'] == 'common' and s['spawnablePositionType'] == 'grounded'}
                if len(c) < COMMON_LINES: bad.append(f'{slug}: only {len(c)} common lines ({", ".join(sorted(c))})')
    return n, bad


def checked(dex):
    n, bad = check(dex)
    print(f'{n} spawn files checked: ' + ('all rules hold' if not bad else f'{len(bad)} problems'))
    for b in bad: print('  ' + b)
    return not bad


def key(name):
    s = name.replace('♀', 'f').replace('♂', 'm')
    s = unicodedata.normalize('NFKD', s).encode('ascii', 'ignore').decode()
    return re.sub(r'[^a-z0-9]', '', s.lower())


def tables(md):
    """{section: {'land'|'water': [(bucket, species, weight, marks)]}} from the proposal (weight None: a special slot
    with no rate; marks: '' on the game's table, '+' an addition)."""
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
            marks = w.group(2) if w else re.search(r'[↑+]*$', item).group(0)
            cur[hab].append((m.group(1), name.strip(), None if wt == '·' else max(1.0, float(wt)), marks))
    return out


def main(vanilla, jar):
    dex = Dex(jar)
    write_decor()
    tabs = tables(os.path.join(ROOT, 'docs', 'proposals', 'cave-biomes.md'))
    bdir = os.path.join(RES, 'data', 'cobbleregions', 'worldgen', 'biome', 'cave')
    sdir = os.path.join(RES, 'data', 'cobbleregions', 'spawn_pool_world', 'caves')
    os.makedirs(bdir, exist_ok=True); os.makedirs(sdir, exist_ok=True)
    mapping, missing = {}, []
    for slug, section, base, names in CAVES:
        if vanilla != '-':
            b = json.load(open(os.path.join(vanilla, 'data', 'minecraft', 'worldgen', 'biome', base + '.json'), encoding='utf-8'))
            b['features'] = [[f for f in step if f not in DROP] for step in b['features']]
        else:
            b = json.load(open(os.path.join(bdir, slug + '.json'), encoding='utf-8'))
        json.dump(decorate(b, slug), open(os.path.join(bdir, slug + '.json'), 'w', encoding='utf-8'), indent=2)
        for n in names: mapping[norm(n)] = slug
        t = tabs.get(section)
        if t is None: raise SystemExit(f'no table for {section}')
        biome = f'cobbleregions:cave/{slug}'
        rows = []
        for hab in ('land', 'water'):
            for bucket, name, w, marks in t[hab]:
                k = key(name)
                if k in dex.keys: rows.append((hab, bucket, k, w, marks))
                else: missing.append(f'{section}: {name}')
        spawns = spawn_entries(slug, biome, EXACT.get(slug) or lines(slug, rows, dex), dex)
        json.dump({'enabled': True, 'neededInstalledMods': [], 'neededUninstalledMods': [], 'spawns': spawns},
                  open(os.path.join(sdir, slug + '.json'), 'w', encoding='utf-8'), indent=1)
        print(f'{slug:28s} {base:16s} {len(spawns):3d} spawns')
    dd = os.path.join(RES, 'data', 'cobbleregions')
    json.dump(mapping, open(os.path.join(dd, 'cave_biomes.json'), 'w', encoding='utf-8'), indent=1, sort_keys=True)
    if missing: print('not in Cobblemon (skipped):', '; '.join(missing))
    if not checked(dex): raise SystemExit(1)


if __name__ == '__main__':
    if sys.argv[1] == '--check': raise SystemExit(0 if checked(Dex(sys.argv[2])) else 1)
    main(sys.argv[1], sys.argv[2])
