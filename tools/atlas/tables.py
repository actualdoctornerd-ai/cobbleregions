"""Data tables for the atlas converter: biome substitutions, town buildings, story structures, legends."""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))   # the repository (tools/atlas/ is two below)

TILE = 80                     # Cobble Regions tile: 5x5 chunks
# Cave connectors (cave_connectors): an entrance passage climbs from its cavern at about ACCESS_GRADE, and its mouth
# lies within CONNECTOR_MAX tiles of a route or town.
ACCESS_GRADE, ACCESS_REACH, CONNECTOR_MAX = 0.28, 8, 12   # ACCESS_REACH: tiles searched past the shortest passage
REF_TPU = 12                  # tiles per atlas unit the tile-based tables were tuned at (960 blocks per unit);
                              # wilderness sizes (margins, coast bends, sea areas, biome patches) scale by tpu / REF_TPU,
                              # while towns, ports, roads, rivers, lakes, caverns and heights keep their size in blocks
SEA_Y = 62
GAP = 2400                    # blocks of ocean between landmass frames (coasts end up further apart)

# ------------------------------------------------------------------------------------------------ tables

# COBBLEVERSE's config/biome_replacer.properties swaps these Terralith biomes for vanilla ones, some oddly.
# The converter substitutes a sensible stand-in that survives in the pack (switch off with --keep-replaced).
REPLACED = {
    'terralith:alpha_islands': 'minecraft:forest',
    'terralith:alpha_islands_winter': 'minecraft:snowy_taiga',
    'terralith:basalt_cliffs': 'terralith:volcanic_peaks',
    'terralith:desert_spires': 'terralith:desert_canyon',
    'terralith:emerald_peaks': 'terralith:rocky_mountains',
    'terralith:fractured_savanna': 'terralith:savanna_slopes',
    'terralith:frozen_cliffs': 'minecraft:snowy_slopes',
    'terralith:granite_cliffs': 'minecraft:stony_peaks',
    'terralith:gravel_desert': 'terralith:arid_highlands',
    'terralith:haze_mountain': 'terralith:alpine_highlands',
    'terralith:highlands': 'terralith:temperate_highlands',
    'terralith:jungle_mountains': 'terralith:rocky_jungle',
    'terralith:painted_mountains': 'terralith:bryce_canyon',
    'terralith:rocky_shrubland': 'terralith:shrubland',
    'terralith:savanna_badlands': 'minecraft:wooded_badlands',
    'terralith:scarlet_mountains': 'terralith:forested_highlands',
    'terralith:shield_clearing': 'terralith:shield',
    'terralith:snowy_maple_forest': 'terralith:wintry_forest',
    'terralith:stony_spires': 'minecraft:stony_peaks',
    'terralith:tropical_jungle': 'minecraft:jungle',
    'terralith:warped_mesa': 'minecraft:eroded_badlands',
    'terralith:white_mesa': 'terralith:white_cliffs',
    'terralith:windswept_spires': 'minecraft:windswept_gravelly_hills',
    'terralith:yellowstone': 'terralith:volcanic_crater',
}

# Ground Y -> Cobble Regions elevation level 0-9 (upper bounds). Approximate: Terralith adds its own relief.
LEVEL_Y = [66, 74, 84, 98, 116, 138, 165, 195, 235]

FLAT_TOWN_BIOMES = {'minecraft:plains', 'minecraft:meadow', 'minecraft:sunflower_plains', 'minecraft:desert', 'minecraft:savanna',
                    'minecraft:snowy_plains', 'minecraft:taiga', 'terralith:valley_clearing', 'terralith:lush_valley',
                    'terralith:blooming_valley', 'terralith:shrubland', 'terralith:steppe', 'terralith:sakura_valley',
                    'terralith:lavender_valley', 'terralith:moonlight_valley', 'terralith:wintry_lowlands', 'terralith:hot_shrubland',
                    'terralith:sandstone_valley', 'terralith:yosemite_lowlands', 'minecraft:cherry_grove', 'terralith:ashen_savanna'}

GYMS = {  # town -> COBBLEVERSE gym structure (Johto/Hoenn/Sinnoh need their optional datapacks enabled)
    'Pewter': 'cobbleverse:brock', 'Cerulean': 'cobbleverse:misty', 'Vermilion': 'cobbleverse:ltsurge', 'Celadon': 'cobbleverse:erika',
    'Fuchsia': 'cobbleverse:koga', 'Saffron': 'cobbleverse:sabrina', 'Cinnabar': 'cobbleverse:blaine', 'Viridian': 'cobbleverse:giovanni',
    'Violet': 'cobbleverse:valerio', 'Azalea': 'cobbleverse:raffaello', 'Goldenrod': 'cobbleverse:chiara', 'Ecruteak': 'cobbleverse:angelo',
    'Cianwood': 'cobbleverse:furio', 'Olivine': 'cobbleverse:jasmine', 'Mahogany': 'cobbleverse:alfredo', 'Blackthorn': 'cobbleverse:sandra',
    'Rustboro': 'cobbleverse:petra', 'Dewford': 'cobbleverse:rudi', 'Mauville': 'cobbleverse:walter', 'Lavaridge': 'cobbleverse:fiammetta',
    'Petalburg': 'cobbleverse:norman', 'Fortree': 'cobbleverse:alice', 'Mossdeep': 'cobbleverse:tell_pat', 'Sootopolis': 'cobbleverse:adriano',
    'Oreburgh': 'cobbleverse:pedro', 'Eterna': 'cobbleverse:gardenia', 'Veilstone': 'cobbleverse:marzia', 'Pastoria': 'cobbleverse:omar',
    'Hearthome': 'cobbleverse:fannie', 'Canalave': 'cobbleverse:ferruccio', 'Snowpoint': 'cobbleverse:bianca', 'Sunyshore': 'cobbleverse:corrado',
}

# A town of our low-rise city buildings: four take village lots, the rest the ground its cottages leave.
KIT_TOWN = ['cobbleregions:kit_shopflat', 'cobbleregions:kit_cafe', 'cobbleregions:kit_shopflat_b', 'cobbleregions:kit_cafe_b'] + \
    ['cobbleregions:infill_' + k for k in ('townhouses_a', 'shopflat_a', 'cafe_a', 'townhouses_b', 'shopflat_b', 'townhouses_c',
                                           'cafe_b', 'shopflat_c')]

TOWN_BUILDINGS = {  # special buildings that stand inside a town in the games
    'Cinnabar': ['cobbleregions:sulfur_spring'],   # P-10
    'Pallet': ['cobbleverse:ash', 'cobbleregions:lab_oak'],   # Ash's house (with Ash and Delia), main COBBLEVERSE datapack
    # Stand-ins until the hand-built ones arrive (prototypes/landmarks/gen_landmarks.py, docs/BUILDINGS.md): the professors'
    # labs, Solaceon's Day Care, and on their city plots (tools/package_cities.py PLOT_STRUCTURES) the Game Corners and Devon.
    'New Bark': ['cobbleregions:lab_elm'], 'Littleroot': ['cobbleregions:lab_birch'], 'Sandgem': ['cobbleregions:lab_rowan'],
    'Nuvema': ['cobbleregions:lab_juniper'], 'Solaceon': ['cobbleregions:daycare_solaceon'],
    'Celadon': ['cobbleregions:game_corner_celadon'], 'Goldenrod': ['cobbleregions:game_corner_goldenrod'],
    'Veilstone': ['cobbleregions:game_corner_veilstone'], 'Mauville': ['cobbleregions:game_corner_mauville'], 'Rustboro': ['cobbleregions:devon'],
    # infill_*: stand on free ground between the village's own buildings (gen/TownAssembly.infillSpot). Ecruteak gets ten more
    # houses of its own cherry village (T-06).
    'Ecruteak': ['cobbleverse:bell_tower', 'cobbleverse:burned_tower'] + ['cobbleregions:infill_cherry_%d' % i for i in range(1, 11)],
    # Eterna: a small city of low-rise kit buildings round the Galactic building (T-07).
    'Eterna': KIT_TOWN,
    'Resort Area': ['terralith:valley_lodge'],   # the Villa
    # Sunyshore (user, 2026-12-01): modern buildings to match its solar walkways, Center, Mart and gym, in place of the
    # village's cottages: flat-roofed shops and cafes from Cobble Regions' city-build kits (structure/kits, wrapped as
    # cobbleregions:kit_*; the _b copies are separate ids so two of each can stand in one town).
    'Sunyshore': KIT_TOWN[:7],   # fewer, so its solar walkways keep their ground
}
# Buildings that fit a village house lot: a town with only these keeps its size and village size (town_size, VILLAGE_STYLE).
SMALL_TOWN_BUILDINGS = ('cobbleregions:', 'terralith:valley_lodge')


def has_big_building(name):
    return any(not b.startswith(SMALL_TOWN_BUILDINGS) for b in TOWN_BUILDINGS.get(name, []))


# Story locations (villain-team bases) the pack has, tied to their town in the games. STORY_BUILDINGS stand in the
# town (swapped into its village after the gym and other buildings, like a gym); STORY_LANDMARKS stand outside
# it, on free land a couple of tiles from the town edge in the given direction (dx = east, dy = south).
# Every one is placed once and random copies are banned (they're added to LEGENDARY_PATTERNS below).
STORY_BUILDINGS = {
    'Saffron': ['cobbleverse:team_rocket_tower'],      # Rocket-occupied tower (Silph Co.), 30x22, 60 tall
    'Goldenrod': ['cobbleverse:rocket_radio_tower'],   # Rocket takeover of the Radio Tower
    'Veilstone': ['cobbleverse:team_galactic_hq'],     # Galactic HQ (112x80; on the city's S1 plot, which is that size)
    'Eterna': ['cobbleverse:eterna_building'],         # Galactic Eterna Building
    'Lavender': ['cobbleregions:pokemon_tower'],       # stand-in (prototypes/landmarks), 21x24, 43 tall
}
STORY_LANDMARKS = {  # structure -> (town, name, (dx, dy))
    'cobbleverse:wind_plant': ('Floaroma', 'Valley Windworks', (1, 0)),   # Route 205, just east of Floaroma
    # The route Day Cares (stand-ins, prototypes/landmarks): Route 5 north of Saffron, Route 34 south of Goldenrod, Route 117
    # west of Mauville.
    # 'roadside': beside the route first.
    'cobbleregions:daycare_route5': ('Saffron', 'Route 5 Day Care', (0, -1), 'roadside'),
    'cobbleregions:daycare_route34': ('Goldenrod', 'Route 34 Day Care', (0, 1), 'roadside'),
    'cobbleregions:daycare_route117': ('Mauville', 'Route 117 Day Care', (-1, 0), 'roadside'),
}
STORY_IDS = sorted({b for v in STORY_BUILDINGS.values() for b in v} | set(STORY_LANDMARKS))

# Packaged city builds (tools/package_cities.py -> src/main/resources/data/cobbleregions/cities/<city>.json): a town with one
# gets "city": "<city>" and Cobble Regions places the build instead of its village (the village stays as the fallback).
CITY_BUILDS = os.path.join(REPO, 'src', 'main', 'resources', 'data', 'cobbleregions', 'cities')


def city_build(name):
    slug = name.lower().replace(' ', '_')
    return slug if os.path.exists(os.path.join(CITY_BUILDS, slug + '.json')) else None


def city_build_meta(name):
    """The packaged city build's metadata (size [x, y, z] in blocks, band), or None for a place without a build."""
    slug = city_build(name)
    return json.load(open(os.path.join(CITY_BUILDS, slug + '.json'), encoding='utf-8')) if slug else None


_HARBOUR_SIDE = {}


def build_harbour_side(name):
    """The side (N/S/E/W, build unturned) where the city build's own harbour opens, or None. The harbour is read as
    gen/Cities.harbour reads it: base-layer (y 0) water joined to the build's edge through water, at least HARBOUR_MIN
    (400) columns of it; the side is the edge with the most of it. Read from the build's prototype
    (prototypes/skyscrapers/cities/<city>.nbt, the file tools/package_cities.py packages); None if that isn't there."""
    slug = city_build(name)
    if not slug:
        return None
    if slug not in _HARBOUR_SIDE:
        proto = os.path.join(REPO, 'prototypes', 'skyscrapers')
        side = None
        try:
            sys.path.insert(0, proto)
            import nbt_io
            root = nbt_io.read_file(os.path.join(proto, 'cities', slug + '.nbt'))
            X, _, Z = root['size']
            water = {(b['pos'][0], b['pos'][2]) for b in root['blocks']
                     if b['pos'][1] == 0 and root['palette'][b['state']]['Name'] == 'minecraft:water'}
            harbour = {p for p in water if p[0] in (0, X - 1) or p[1] in (0, Z - 1)}
            todo = list(harbour)
            while todo:
                x, z = todo.pop()
                for q in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)):
                    if q in water and q not in harbour:
                        harbour.add(q)
                        todo.append(q)
            if len(harbour) >= 400:   # gen/Cities.HARBOUR_MIN
                edge = {'N': sum((x, 0) in harbour for x in range(X)), 'S': sum((x, Z - 1) in harbour for x in range(X)),
                        'W': sum((0, z) in harbour for z in range(Z)), 'E': sum((X - 1, z) in harbour for z in range(Z))}
                side = max(edge, key=edge.get)
        except (OSError, ImportError, KeyError):
            side = None
        finally:
            if sys.path and sys.path[0] == proto:
                sys.path.pop(0)
        _HARBOUR_SIDE[slug] = side
    return _HARBOUR_SIDE[slug]


def build_tiles(name):
    """Tiles across the square footprint of a place with a city build: the build plus its band (the suburb ring round it,
    gen/SuburbBand) on every side, ceil((max(size x, size z) + 2 * band) / TILE). The builds keep their size; the footprint
    is fitted to them (maintainer, 2026-12-05: cities "significantly larger than places not labeled as cities"; T-12)."""
    meta = city_build_meta(name)
    if not meta:
        return None
    return int(math.ceil((max(meta['size'][0], meta['size'][2]) + 2 * meta.get('band', 60)) / TILE))



# Random copies of the new packs' towns, gyms, Pokemon Centers and floating villages are banned everywhere: Cobble Regions
# places the ones it wants itself (its own placements bypass structure rules).
PACK_BANS = ['repurposed_structures:village_*', 'bca:village/*']   # random villages from other packs (towns place their own)
# Pillager outposts are off on the map (user, 2026-12-01: one generated with floating buildings): vanilla and
# Repurposed Structures' biome variants and Terralith's desert outpost (it spawns pillagers). Other illager structures stay.
# (terralith:underground/mining_outpost is a mine, not an outpost: Oreburgh Mine uses it.)
OUTPOST_BANS = ['minecraft:pillager_outpost',
                'repurposed_structures:outpost_*', 'terralith:desert_outpost']

# Legendary sites moved away from their atlas spot: (region, code) -> (x, y in the region's atlas units, new name). The
# structure stands on a small island raised there. (Articuno is no longer here: a site in region-plans.json puts it on the
# Seafoam Islands.)
LEGENDARY_MOVES = {
    # Island Cave (Regice): mid-Route 105, between Petalburg and Dewford; the atlas spot is open sea, so the island search
    # had grabbed Dewford's own shore.
    ('Hoenn', 'H5'): (0.85, 5.75, 'Island Cave'),
    # Moltres: Mt. Ember (FRLG), a volcano on an island south-west of Kanto, here in Kanto's warm southern sea between
    # Cinnabar and Birth Island; it was inside the Victory Road cavern, underground. 'volcano' raises the islet into a peak.
    ('Kanto', 'K3'): (0.9, 7.55, 'Mt. Ember', {'volcano': True}),
}
# (region, atlas legendary code) -> COBBLEVERSE / Legendary Monuments structure. Each structure is placed once.
LEGENDARY = {
    # K1 Articuno: placed on the Seafoam Islands by a site in region-plans.json (Kanto, 2026-12-09).
    ('Kanto', 'K2'): 'cobbleverse:legendary/zapdos',
    ('Kanto', 'K3'): 'cobbleverse:legendary/moltres',
    ('Johto', 'J3'): 'cobbleverse:whirl_island', ('Johto', 'J4'): 'cobbleverse:celebi_shrine',
    ('Hoenn', 'H15'): 'cobbleverse:legendary/kyogre',   # over Seafloor Cavern (Route 128); H1 by Sootopolis had no clear water. H16 Groudon: stands in for Mt. Chimney itself (RUINS)
    ('Hoenn', 'H2'): 'cobbleverse:sky_pillar', ('Hoenn', 'H4'): 'cobbleverse:legendary/regirock',
    ('Hoenn', 'H5'): 'cobbleverse:legendary/regice', ('Hoenn', 'H6'): 'cobbleverse:legendary/registeel',
    ('Hoenn', 'H24'): 'cobbleverse:crescent_isle',
    ('Sinnoh', 'S1'): 'cobbleverse:spear_pillar', ('Sinnoh', 'S2'): 'legendarymonuments:turnback_cave',
    ('Sinnoh', 'S3'): 'legendarymonuments:lake_verity', ('Sinnoh', 'S4'): 'legendarymonuments:lake_valor',
    ('Sinnoh', 'S5'): 'legendarymonuments:lake_acuity', ('Sinnoh', 'S6'): 'cobbleverse:fullmoon_island',
    ('Sinnoh', 'S10'): 'cobbleverse:flower_paradise',   # Seabreak Path off Route 224 (S9 was at the far north edge)   # S11 Stark Mountain: set into its cavern (CAVERN_STRUCTURES)
    ('Sinnoh', 'S12'): 'cobbleverse:snowpoint_temple',
}
LEAGUES = {  # (region, atlas landmark name) -> league structure
    # Johto's Elite Four is at Indigo Plateau too: the Kanto League stands there, and a teleporter inside its entrance leads
    # to the Johto League on a sealed sky island far away (LEAGUE_LINK; gen/LeagueLink), so the two act as one building.
    ('Kanto', 'Indigo Plateau'): ['cobbleverse:kanto_league'],
    ('Hoenn', 'League / Victory Road'): 'cobbleverse:hoenn_league',
    ('Sinnoh', 'Pokémon League'): 'cobbleverse:sinnoh_league',
}
# Structures the pack designs for the sea (they build their own island, or sit on the seabed), with how many
# tiles of open water they need around them. They are placed on open ocean near their atlas position.
SEA_STRUCTURES = {'cobbleverse:legendary/kyogre': 5, 'cobbleverse:sky_pillar': 4,
                  'cobbleverse:whirl_island': 3, 'cobbleverse:crescent_isle': 3, 'cobbleverse:fullmoon_island': 3,
                  'cobbleverse:flower_paradise': 3, 'cobbleverse:mythical/manaphy': 5}
# ...and how far (in tiles, centre to centre) they keep from any Surf route tile, so a site never sits on a sea route
# (playtest 2026-12-01: Kyogre's site was right on Route 128). Applies to every sea structure on every seed.
SEA_ROUTE_CLEAR = 2

# ------------------------------------------------------------------------------------------------ ruins and landmarks
# Non-legendary stand-ins from the pack for ruins, caves and other sites (docs/research/ruins-and-landmarks-proposal.md).
# They may repeat and are never banned (not in LEGENDARY_PATTERNS), so their random copies still spawn.
# A structure is a string or a dict {'id', 'anchor', 'depth', 'without'}: anchor 'ground'/'seabed' sets the bottom on the
# ground (or seabed) at its centre, `depth` blocks down; 'buried' sets its top `depth` blocks below the ground;
# 'without' drops pieces (piece type id or template name), e.g. a stronghold's portal room (minecraft:shpr).

# Template heights (blocks, largest variant) of structures set on cavern floors: the roof is raised to height + 4.
STRUCTURE_HEIGHT = {
    'cobblemon:habitats/meteorite_impact': 8, 'cobblemon:habitats/drifting_icebergs': 19, 'cobblemon:ruins/mossy_oubliette_ruins': 29,
    'mega_showdown:archaeological_site': 11, 'cobblemon:habitats/thermal_crevices': 6, 'cobblemon:ruins/ancient_dais_ruins': 15,
    'mega_showdown:mega_site': 14, 'mega_showdown:megaroid': 14, 'terralith:underground/old_refinery': 16,
    'cobblemon:habitats/snowy_grotto': 16, 'cobblemon:shipwreck_coves/submerged_shipwreck_cove': 40,
    'cobblemon:ruins/hidden_bunker_ruins': 19, 'cobblemon:habitats/lush_cenote': 21, 'cobbleverse:crown_spire': 38,
    'cobblemon:habitats/natural_lightningrod': 17, 'cobblemon:ruins/unstable_cave_ruins': 14,
    'cobblemon:ruins/deserted_monument_ruins': 8, 'repurposed_structures:mansion_desert': 32, 'legendarymonuments:stark_mountain': 90,
}

# (region, cavern name prefix) -> structure on its floor. 'sink': bottom this many blocks below the floor; 'roof': a
# fixed cavern height instead of structure height + 4.
CAVERN_STRUCTURES = {
    ('Kanto', 'Mt. Moon'): 'cobblemon:habitats/meteorite_impact',
    # (drifting_icebergs float at sea level by design: on a dry cavern floor their ice hung in mid-air; the snowy grotto sits.)
    ('Kanto', 'Seafoam Islands'): 'cobblemon:habitats/snowy_grotto',
    # The oubliette is a buried dungeon (start 24 under the ground, 'bury'): set into the cavern floor with only its iron
    # grate at floor level (standing on the floor, its pit and shaft hung in the middle of the cave).
    ('Kanto', 'Cerulean Cave'): {'id': 'cobblemon:ruins/mossy_oubliette_ruins', 'sink': 24},   # crumbling_arch_ruins has an empty pool in Cobblemon 1.8.4
    ('Johto', 'Ruins of Alph'): 'mega_showdown:archaeological_site',
    ('Johto', 'Mt. Silver'): 'cobblemon:habitats/thermal_crevices',
    ('Johto', 'Dragon'): {'id': 'cobblemon:ruins/ancient_dais_ruins', 'round': 120, 'pool': 22, 'island': 18, 'roof': 36},   # Dragon's Den: a round, low-domed cave over a deep lake, its shrine on an island in the middle (C-24)
    ('Hoenn', 'Granite Cave'): 'mega_showdown:mega_site',
    ('Hoenn', 'Meteor Falls'): 'mega_showdown:megaroid',
    ('Hoenn', 'New Mauville'): 'terralith:underground/old_refinery',
    ('Hoenn', 'Shoal Cave'): 'cobblemon:habitats/snowy_grotto',
    ('Hoenn', 'Seafloor Cavern'): 'cobblemon:shipwreck_coves/submerged_shipwreck_cove',
    ('Sinnoh', 'Iron Island'): 'cobblemon:ruins/hidden_bunker_ruins',          # Iron Ruins
    ('Sinnoh', 'Grand Underground · northeast'): 'cobblemon:habitats/thermal_crevices',
    ('Sinnoh', 'Grand Underground · northern'): 'cobblemon:habitats/snowy_grotto',
    ('Sinnoh', 'Grand Underground · southeast'): 'cobblemon:habitats/lush_cenote',
    # Heatran's volcano (120x90x137 basalt cone, chamber inside, tunnels out at its foot): its foot stands on the
    # Stark Mountain cavern floor and the cone rises into the rock of the mountain above.
    ('Sinnoh', 'Stark Mountain'): {'id': 'legendarymonuments:stark_mountain', 'sink': 4, 'roof': 14},
    ('Unova', 'Giant Chasm'): 'cobbleverse:crown_spire',
    ('Unova', 'Chargestone Cave'): 'cobblemon:habitats/natural_lightningrod',
    ('Unova', 'Mistralton Cave'): 'cobblemon:ruins/unstable_cave_ruins',      # Guidance Chamber
    ('Unova', 'Clay Tunnel'): 'cobblemon:ruins/deserted_monument_ruins',       # Underground Ruins
    ('Unova', 'Relic Castle'): 'repurposed_structures:mansion_desert',
}
# Caverns left out: the Sinnoh lake guardians' caverns (their sites are already built onto the lakes; maintainer,
# 2026-12-07: "the 3 lakes should not have caverns"). Matched by region and name prefix.
CAVERN_DROPPED = {('Sinnoh', 'Lake Verity'), ('Sinnoh', 'Lake Valor'), ('Sinnoh', 'Lake Acuity')}
# A cavern's footprint is the atlas cave's shape shrunk about its centre to this share of its area (maintainer,
# 2026-12-07: the caves are "a bit too large ... tone them all down by about 30%").
CAVERN_AREA = 0.7
# Caverns replaced by a buried structure at their centre (the cavern itself is dropped).
CAVERN_REPLACED = {
    ('Sinnoh', 'Solaceon Ruins'): {'id': 'minecraft:stronghold', 'anchor': 'buried', 'depth': 6, 'without': ['minecraft:shpr']},
}

# Levelled pads under big surface landmarks: structure -> (template width, depth (blocks, x/z), sink). The pad is a
# flat disc covering the template's whole box (half-diagonal + 2), blending into the ground over 24-32 blocks, and the
# structure is set on it (`anchor: pad`): its bottom `sink` blocks below the pad's first air block, so its floor layer
# replaces the pad's top. Without it a structure takes the height at its corner and overhangs or cuts into slopes.
# The sink is a property of the template, not of a world: the Dynamax tree's template (placed through
# cobbleregions:dyna_tree, which also turns its built-in snow into cherry leaves) clears its whole 48x50 box with
# explicit air from its trunk base up, so any sink beyond 1 digs a square pit around it (playtest 2026-12-01).
# Summit sites: landmarks that must crown a big mountain, whatever the seed (playtest 2026-12-01, Spear Pillar: "right
# next to a town. It should be at one of the highest parts of the mountain"). Each moves (within `search` tiles of
# its atlas spot) to the tile whose surrounding (2*radius+1)^2 block is highest on average, at least `town_clear`
# tiles from any town and off route, cave and landmark tiles; that block is then raised to at least elevation `level`
# so there is always a broad summit, and the site gets a levelled pad of `pad` blocks radius for a large flat top.
# The block's tiles are also written as plateau tiles (`9p` in the elevation map): the mod gives them low erosion and
# a pinned, middling ridge value, so they form one broad smooth top that climbs a little toward the site instead of
# the top level's crags (P-01: the flat top sat in a saddle below taller crags on a random seed).
# `cave` adds a cave route from the summit down through the mountain: it leaves from a free tile beside the site on
# the given side (N/S/E/W), keeps heading that way (stepping aside onto the lowest free tile), and comes out at the
# first tile that is next to a town or route, or at or below elevation `exit_level`, at most `max_len` tiles long (playtest 2026-12-01: "There should be a cave
# route that leads to this specific legendary location"; the maintainer: "coming in from the south").
# `up` adds the passage up to the site from the top door of a cavern drawn as a map, its mouth on the given side.
SUMMIT_SITES = {'cobbleverse:spear_pillar': {'search': 10, 'radius': 2, 'level': 9, 'town_clear': 4, 'pad': 64, 'blend': 24,
                                             'cave': {'name': 'Mt. Coronet / Spear Pillar path', 'side': 'S',
                                                      'exit_level': 6, 'max_len': 16},
                                             'up': {'cavern': 'Mt. Coronet', 'side': 'N'}}}

# Padded landmarks whose template has a basement or a raised floor: set by the floor at their front door
# (`anchor: entrance`, found from the installed template by world/StructureReference), not by the template bottom.
ENTRANCE_ANCHORED = set()

LANDMARK_PADS = {
    'cobbleverse:kanto_league': (111, 120, 1), 'cobbleverse:johto_league': (113, 121, 1), 'cobbleverse:hoenn_league': (115, 111, 1),
    'cobbleverse:sinnoh_league': (71, 71, 1), 'cobbleverse:wind_plant': (67, 35, 2), 'cobbleverse:legendary/zapdos': (31, 29, 1),
    'cobbleverse:legendary/regirock': (35, 37, 2), 'cobbleverse:legendary/regice': (35, 37, 2), 'cobbleverse:legendary/registeel': (35, 37, 2),
    'cobbleverse:legendary/articuno': (20, 22, 2), 'cobbleverse:celebi_shrine': (27, 25, 1), 'cobbleverse:spear_pillar': (35, 86, 1),
    'cobbleverse:snowpoint_temple': (39, 36, 2), 'cobbleverse:split_decision_temple': (48, 35, 2), 'cobbleverse:crown_cemetery': (45, 47, 1),
    'cobbleregions:dyna_tree': (48, 50, 1), 'cobblemon:ruins/frozen_altar_ruins': (30, 19, 1), 'cobblemon:ruins/old_garden_ruins': (21, 21, 1),
    'cobblemon:ruins/toppled_pillars_ruins': (21, 27, 1), 'cobblemon:ruins/deserted_town_center_ruins': (27, 27, 1),
    'cobblemon:ruins/sunscorched_shaded_ruins': (22, 22, 1), 'cobblemon:ruins/ancient_dais_ruins': (21, 21, 1),
    'cobblemon:ruins/fallen_statue_ruins': (19, 13, 11), 'mega_showdown:observatory': (16, 16, 1), 'mega_showdown:wishing_weald': (28, 28, 1),
    'terralith:witch_hut': (14, 11, 1), 'terralith:mage_tower_autumn': (24, 24, 1), 'terralith:mage_tower_summer': (24, 24, 1),
    'terralith:mage_tower_winter': (24, 24, 1), 'terralith:underground/old_refinery': (23, 11, 2),
    # Woodland-mansion style (no single template; their own foundation fill goes down from the first floor).
    'minecraft:mansion': (72, 72, 1), 'repurposed_structures:mansion_savanna': (64, 64, 1), 'repurposed_structures:mansion_snowy': (64, 64, 1),
    # Legendary / mythical sites whose own placement leaves them off the ground (start heights for other dimensions):
    # Moltres is a Nether tower (start y 32, no projection: it was buried in Mt. Ember with beard_box carving a shaft),
    # its netherrack floor is template y 0; Deoxys' meteorite was made for the End (start 150 above the surface, so it
    # hung in the sky over a beard slab): its sphere bottom is y 1-2, sunk 3 so it rests in the islet. Mew's island and
    # Jirachi's rock have their ground layer at template y 1 (y 0 is command blocks / air).
    'cobbleverse:legendary/moltres': (31, 34, 1), 'cobbleverse:mythical/deoxys': (55, 55, 3),
    'cobbleverse:mythical/mew': (37, 39, 2), 'cobbleverse:mythical/jirachi': (35, 36, 2),
    # Manaphy's Sea Temple (13x15x14, floor at template y 1): on a seabed pad hollowed to PAD_Y, so the whole temple is
    # under water (its own placement left it sticking out of the shallow shelf; sunk into the bed, its rooms filled with stone).
    'cobbleverse:mythical/manaphy': (20, 20, 2),
    # Points of interest (docs/research/poi-audit-2026-11.md): pack buildings set beside towns.
    'terralith:valley_lodge': (29, 19, 1),
    'cobbleregions:daycare_route5': (23, 33, 1), 'cobbleregions:daycare_route34': (23, 33, 1), 'cobbleregions:daycare_route117': (23, 33, 1),
    'cobbleregions:sprout_tower': (23, 23, 1),   # COBBLEVERSE's Bell Tower with its gold swapped out (its plinth is template y 1)
    # Cobble Regions set pieces (prototypes/setpieces, M5): the rocket's apron is template y 1 (y 0 a stone footing), the hot
    # spring's ground top is template y 2 (its pools sink into the two layers under it).
    'cobbleregions:rocket_gantry': (35, 35, 2), 'cobbleregions:hot_spring': (30, 27, 3),
    'cobblemon:ruins/meteor_battleground_ruins': (33, 34, 1), 'repurposed_structures:mansion_oak': (64, 64, 1),
    'terralith:underground/mining_outpost': (12, 9, 1),
}
# Fixed pad heights (first air block) instead of the ground's median: the Sea Temple's seabed hollow, 19 under the surface.
PAD_Y = {'cobbleverse:mythical/manaphy': 44}
# Template front (the side its entrance faces with no rotation) of structures that are turned to face their approach.
FRONT = {'cobbleverse:kanto_league': 'E', 'cobbleverse:johto_league': 'E', 'cobbleverse:sinnoh_league': 'E', 'cobbleregions:sprout_tower': 'N'}
# Landmarks turned to face a set side: the Sinnoh League's front faces Victory Road's exit (P-03), Sprout Tower's door Violet (P-04).
FACES = {'cobbleverse:sinnoh_league': 'S', 'cobbleregions:sprout_tower': 'S'}
TURN = {('E', 'E'): 'none', ('E', 'S'): 'clockwise_90', ('E', 'W'): 'clockwise_180', ('E', 'N'): 'counterclockwise_90',
        ('N', 'S'): 'clockwise_180'}


# Elevation levels written into the config: lowland sits clearly above sea level so natural variation
# doesn't dip it under the sea (which made many small inland lakes).
# Levels 0-4 (lowland and hills) use high erosion, so Minecraft's own terrain there is calm (no 140-block knolls on level-1
# plains such as Route 1); levels 5-9 (mountains) are as they were.
ELEVATION_LEVELS = [[0.02, 0.62], [0.10, 0.60], [0.17, 0.56], [0.28, 0.30], [0.40, 0.05],
                    [0.55, -0.40], [0.70, -0.55], [0.82, -0.70], [0.92, -0.82], [1.00, -0.92]]

LEGENDARY_PATTERNS = ['*:legendary/*', '*:mythical/*', 'legendarymonuments:*', 'cobbleverse:whirl_island', 'cobbleverse:celebi_shrine',
                      'cobbleverse:sky_pillar', 'cobbleverse:spear_pillar', 'cobbleverse:crescent_isle', 'cobbleverse:fullmoon_island',
                      'cobbleverse:flower_paradise', 'cobbleverse:snowpoint_temple', 'cobbleverse:bell_tower', 'cobbleverse:burned_tower'] + STORY_IDS
# Gyms are placed in their towns, so random copies elsewhere are banned too.
LEGENDARY_PATTERNS += sorted(set(GYMS.values()))
# Elite Four / leagues: placed on the map, so their random copies (Kanto's and Johto's spawn in the End) are banned everywhere.
LEGENDARY_PATTERNS += ['cobbleverse:kanto_league', 'cobbleverse:johto_league', 'cobbleverse:hoenn_league', 'cobbleverse:sinnoh_league']

# ------------------------------------------------------------------------------------------------ ports (docs/research/ports-and-coastal-towns.md)
# Coast corrections to the atlas, so the port towns sit on the sea the way they do in the games (see
# docs/research/ports-and-coastal-towns.md for the game layouts). Each is (region, polygon in atlas tiles (x = column, y = row,
# the atlas grid is 8 tiles per unit); atlas cells inside become sea (minecraft:ocean, seabed Y 48). Edges are jittered
# by smooth noise so the new shores are natural; a town's own footprint is never turned to sea.
# Entries: maps[].coastFixes in regions/source/region-plans.json (atlas.tables.ATLAS_COAST_FIXES).
# Biome corrections so places a player knows by their environment look the way the games have them (docs/research/biome-audit.md).
# Each: (region, label, shape, to, options). shape: ('ellipse', cx, cy, rx, ry) or ('poly', [(x, y), ...]) in the
# region's atlas units (towns and landmarks use the same units). to: a biome for every land tile inside, or a dict
# {old biome: new biome, '*': default}; old biomes not listed (and no '*') stay, None keeps a biome under '*'.
# options: 'min_level' / 'max_level' (only tiles at those elevation levels, e.g. no marsh on hillsides), 'beach' (also '~' coast tiles, e.g. a raised
# islet), 'coast_within': n (only tiles within n tiles of the sea: beaches, sea cliffs), 'allow_low' (the altitude rule
# leaves its tiles alone: a named low spot of rock or ice), 'off_places' (not on route, cave or landmark tiles, nor next
# to a landmark), 'late' (applied after smoothing and the altitude rule), 'small' (no G1 speck warning: deliberately
# small). A fix covering fewer land tiles than SMOOTHING['min_patch'] scaled to the grid (16 at the normal scale) gets a
# warning in the report (G1). Edges are jittered by smooth noise so they never follow tile lines. Town tiles and water are never touched;
# targets must exist in the atlas legend and survive COBBLEVERSE's biome_replacer (REPLACED). Applied after the places.
# Entries: maps[].biomeFixes in regions/source/region-plans.json (atlas.tables.BIOME_FIXES).


# ------------------------------------------------------------------------------------------------ facts from the maps
# Per-town facts and the surface sites live in the region maps (regions/source/region-plans.json: towns[] fields and
# maps[].sites; docs/guides/region-plans.md). load_region_facts fills these lookups before any landmass is built.
BIG_CITIES, SMALL_VILLAGE = set(), set()
TOWN_BIOME, THEMED_VILLAGE, VILLAGE_STYLE, TOWN_MAX_BUILDINGS, FLOATING_TOWN_CENTER, PORT_TOWNS, TOWN_GROWTH = ({} for _ in range(7))
RUINS = []   # the surface sites: maps[].sites with their region


def load_region_facts(atlas):
    """Fill the town lookups and RUINS from the region maps."""
    for m in atlas['maps']:
        for t in m['towns']:
            n = t['name']
            for flag, s in (('bigCity', BIG_CITIES), ('smallVillage', SMALL_VILLAGE)):
                if t.get(flag):
                    s.add(n)
            for key, table in (('townBiome', TOWN_BIOME), ('themedVillage', THEMED_VILLAGE), ('villageStyle', VILLAGE_STYLE),
                               ('maxBuildings', TOWN_MAX_BUILDINGS), ('center', FLOATING_TOWN_CENTER), ('port', PORT_TOWNS),
                               ('growth', TOWN_GROWTH)):
                if key in t:
                    table[n] = t[key]
        for site in m.get('sites', []):
            e = {'region': m['name'], **{k: v for k, v in site.items() if k != 'note'}}
            e['at'] = tuple(tuple(x) if isinstance(x, list) else x for x in e['at'])   # as the report prints it
            RUINS.append(e)

# Per-region corrections, also from the maps (maps[].biomeFixes, coastFixes, elevationFixes, landExtensions, lakeTweaks,
# caveBiomes, smoothingProtect; docs/guides/region-plans.md), as the tuples the passes read: (region, ...).
BIOME_FIXES, ATLAS_COAST_FIXES, ELEVATION_FIXES, LAND_EXTENSIONS, LAKE_TWEAKS, CAVE_BIOMES, SMOOTHING_PROTECT = ([] for _ in range(7))


def _shape(s):
    """('ellipse', cx, cy, rx, ry) or ('poly', [(x, y), ...]), from its JSON list."""
    return (s[0], [tuple(p) for p in s[1]]) if s[0] == 'poly' else tuple(s)


def load_region_corrections(atlas):
    """Fill the per-region correction lists from the region maps."""
    for m in atlas['maps']:
        r = m['name']
        BIOME_FIXES.extend((r, e['label'], _shape(e['shape']), e['to'], e['options']) for e in m.get('biomeFixes', []))
        ATLAS_COAST_FIXES.extend((r, e['label'], [tuple(p) for p in e['polygon']]) for e in m.get('coastFixes', []))
        ELEVATION_FIXES.extend((r, e['label'], _shape(e['shape']), e['options']) for e in m.get('elevationFixes', []))
        LAND_EXTENSIONS.extend((r, e['label'], _shape(e['shape']), e['biome'], e['options']) for e in m.get('landExtensions', []))
        LAKE_TWEAKS.extend((r, tuple(e['at']), e['name'], e['options']) for e in m.get('lakeTweaks', []))
        CAVE_BIOMES.extend((r, e['label'], tuple(e['target']), e['biome'], e['options']) for e in m.get('caveBiomes', []))
        SMOOTHING_PROTECT.extend((r, e['label'], _shape(e['shape'])) for e in m.get('smoothingProtect', []))
