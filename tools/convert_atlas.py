#!/usr/bin/env python3
"""
Convert the Pokemon region atlas (region-plans.json) into a Cobble Regions config folder.

    python tools/convert_atlas.py <path/to/region-plans.json> <output-folder> [--scale normal|test|original] [--keep-replaced]

Scales (blocks per atlas unit): normal 480 (the default; regions/atlas), test 240 for quick test worlds (regions/atlas-test),
original 960. Only the wilderness changes with the scale: towns, ports, roads, rivers, lakes, caverns and heights keep their
size in blocks (REF_TPU, docs/scale.md).

Output (copy the whole folder's contents into config/cobbleregions/ before creating a new world):
    cobbleregions.json                       Cobble Regions config with all landmasses, legend and settings
    <landmass>.txt                      biome matrix (80-block tiles)
    <landmass>.elevation.txt            elevation levels 0-9 per tile
    <landmass>.features.txt             towns / roads / caves / landmarks overlay
    <landmass>.places.json              towns (villages + gyms), roads, cave tunnels, caverns, rivers, landmarks
    conversion-report.md                every decision, substitution, and anything that couldn't be converted

Only the Python standard library is used.
"""
import argparse, heapq, json, math, os, re, statistics, sys
from collections import Counter, defaultdict

TILE = 80                     # Cobble Regions tile: 5x5 chunks
# Cave connectors (cave_connectors): an entrance passage climbs from its cavern at about ACCESS_GRADE; roads to cave
# mouths are CONNECTOR_WIDTH wide (before Cobble Regions' ROAD_NARROWING) and reach at most CONNECTOR_MAX tiles.
ACCESS_GRADE, ACCESS_REACH, CONNECTOR_WIDTH, CONNECTOR_MAX = 0.28, 8, 8, 12   # ACCESS_REACH: tiles searched past the shortest passage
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

# Towns whose own biome the games make part of the town's character, used instead of the flat stand-in.
# Pastoria sits in the Great Marsh (playtest 2026-12-01: "should be in the same biome as the surrounding marsh").
TOWN_BIOME = {'Pastoria': 'minecraft:swamp'}
FLAT_TOWN_BIOMES = {'minecraft:plains', 'minecraft:meadow', 'minecraft:sunflower_plains', 'minecraft:desert', 'minecraft:savanna',
                    'minecraft:snowy_plains', 'minecraft:taiga', 'terralith:valley_clearing', 'terralith:lush_valley',
                    'terralith:blooming_valley', 'terralith:shrubland', 'terralith:steppe', 'terralith:sakura_valley',
                    'terralith:lavender_valley', 'terralith:moonlight_valley', 'terralith:wintry_lowlands', 'terralith:hot_shrubland',
                    'terralith:sandstone_valley', 'terralith:yosemite_lowlands', 'minecraft:cherry_grove'}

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

TOWN_BUILDINGS = {  # special buildings that stand inside a town in the games
    'Pallet': ['cobbleverse:ash'],   # Ash's house (with Ash and Delia), main COBBLEVERSE datapack
    'Ecruteak': ['cobbleverse:bell_tower', 'cobbleverse:burned_tower'],
    # Single Cobblemon Cities & Structures buildings wrapped as cobbleregions:* (docs/poi-audit-2026-11.md, M2; Kanto-only NPCs
    # such as Professor Oak and Team Rocket are left out outside Kanto, gen/NpcFilter). In a city build each goes on the
    # special plot naming it (tools/package_cities.py PLOT_STRUCTURES), else beside the city (gen/Cities.planBuildings).
    'Pewter': ['cobbleregions:museum'],           # Pewter Museum of Science (CCS only allows it in its pool; now forced)
    'Vermilion': ['cobbleregions:fan_club'],      # Pokemon Fan Club
    'Celadon': ['cobbleregions:game_corner'],     # Game Corner (city plot S4)
    'Saffron': ['cobbleregions:dojo'],            # Fighting Dojo (city plot S3)
    'New Bark': ['cobbleregions:lab'],            # Professor Elm's lab
    'Goldenrod': ['cobbleregions:game_corner'],   # Game Corner (city plot S8)
    'Littleroot': ['cobbleregions:lab'],          # Professor Birch's lab
    'Slateport': ['cobbleregions:museum', 'cobbleregions:containers'],   # Oceanic Museum (S7), Stern's Shipyard stand-in (S8)
    'Mauville': ['cobbleregions:game_corner'],    # Game Corner (in the Mauville City complex plot, S1)
    'Lilycove': ['cobbleregions:museum'],         # Lilycove Museum (S1)
    'Sandgem': ['cobbleregions:lab'],             # Professor Rowan's lab
    'Oreburgh': ['cobbleregions:museum'],         # Oreburgh Mining Museum
    'Solaceon': ['cobbleregions:day_care'],       # Sinnoh Day Care
    'Veilstone': ['cobbleregions:game_corner', 'cobbleregions:containers'],   # Game Corner (S6), Galactic Warehouse stand-in (S2)
    'Canalave': ['cobbleregions:museum'],         # Canalave Library
    'Resort Area': ['terralith:valley_lodge'],   # the Villa
    # Sunyshore (user, 2026-12-01): modern buildings to match its solar walkways, Center, Mart and gym, in place of the
    # village's cottages: flat-roofed shops and cafes from Cobble Regions' city-build kits (structure/kits, wrapped as
    # cobbleregions:kit_*; the _b copies are separate ids so two of each can stand in one town).
    'Sunyshore': ['cobbleregions:kit_shopflat', 'cobbleregions:kit_cafe', 'cobbleregions:kit_shopflat_b', 'cobbleregions:kit_cafe_b'],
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
}
STORY_LANDMARKS = {  # structure -> (town, name, (dx, dy))
    'cobbleverse:wind_plant': ('Floaroma', 'Valley Windworks', (1, 0)),   # Route 205, just east of Floaroma
}
STORY_IDS = sorted({b for v in STORY_BUILDINGS.values() for b in v} | set(STORY_LANDMARKS))

BIG_CITIES = {'Celadon', 'Saffron', 'Goldenrod', 'Lilycove', 'Slateport', 'Jubilife', 'Veilstone', 'Hearthome', 'Castelia', 'Nimbasa', 'Opelucid'}
# Packaged city builds (tools/package_cities.py -> src/main/resources/data/cobbleregions/cities/<city>.json): a town with one
# gets "city": "<city>" and Cobble Regions places the build instead of its village (the village stays as the fallback).
CITY_BUILDS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'data', 'cobbleregions', 'cities')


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
        proto = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'prototypes', 'skyscrapers')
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


THEMED_VILLAGE = {'Saffron': 'bca:village/fighting_large', 'Veilstone': 'bca:village/fighting_large', 'Cianwood': 'bca:village/fighting_mid',
                  'Dewford': 'bca:village/fighting_small', 'Lavender': 'bca:village/dark_small', 'Ecruteak': 'bca:village/dark_mid'}

# Town look (docs/city-styles-proposal.md): village ids tried before the BCA village, first that exists and places wins.
# {S} = ChoiceTheorem's Overhauled Village (CTOV) size: small for towns, large for cities. Big cities keep their BCA
# department-store village for now. Packs: Cobblemon Cities & Structures (ccs:, Kanto), CTOV (ctov:), Tidal Towns
# (joshie:, floating), plus Repurposed Structures and Terralith already in the pack. A missing pack falls back to BCA.
CCS_TOWNS = {'Pallet', 'Viridian', 'Pewter', 'Cerulean', 'Vermilion', 'Lavender', 'Fuchsia', 'Cinnabar'}   # hand-made Kanto towns
BEACH, RS_CHERRY, RS_BAMBOO, RS_MOUNTAINS, FORTIFIED = (['ctov:{S}/village_beach'], ['repurposed_structures:village_cherry'],
    ['repurposed_structures:village_bamboo'], ['repurposed_structures:village_mountains'], ['terralith:fortified_village'])
VILLAGE_STYLE = {
    **{t: ['ccs:' + t.lower()] for t in CCS_TOWNS},
    # Johto
    # Cherrygrove and Azalea (user, 2026-12-01): standard-looking towns, so no style of their own: the BCA default village
    # like New Bark and the other ordinary towns (Cherrygrove's cap 12 keeps it just a bit bigger than New Bark's 10).
    'Violet': RS_CHERRY, 'Ecruteak': RS_CHERRY, 'Olivine': BEACH,
    'Cianwood': BEACH, 'Mahogany': RS_BAMBOO, 'Blackthorn': RS_MOUNTAINS,
    # Hoenn
    'Rustboro': RS_MOUNTAINS, 'Dewford': BEACH, 'Verdanturf': RS_CHERRY, 'Lavaridge': ['ctov:{S}/village_mesa'],
    'Fallarbor': ['ctov:{S}/village_desert'], 'Fortree': ['ctov:{S}/village_jungle_tree'], 'Mossdeep': BEACH,
    'Sootopolis': FORTIFIED, 'Pacifidlog': ['joshie:village_ocean'],
    # Sinnoh
    'Sandgem': BEACH, 'Oreburgh': ['ctov:{S}/village_mountain'], 'Floaroma': RS_CHERRY, 'Eterna': RS_CHERRY,
    'Celestic': FORTIFIED, 'Pastoria': ['ctov:{S}/village_swamp'], 'Canalave': BEACH,
    'Snowpoint': ['ctov:{S}/village_mountain_alpine'], 'Fight Area': BEACH, 'Survival Area': RS_MOUNTAINS, 'Resort Area': BEACH,
    # Unova
    'Driftveil': BEACH, 'Virbank': BEACH, 'Icirrus': ['ctov:{S}/village_swamp'], 'Lacunosa': FORTIFIED, 'Undella': BEACH,
    'Lentimas': ['ctov:{S}/village_desert_oasis'], 'Humilau': ['ctov:{S}/village_swamp'],
}
# Random copies of the new packs' towns, gyms, Pokemon Centers and floating villages are banned everywhere: Cobble Regions
# places the ones it wants itself (its own placements bypass structure rules).
PACK_BANS = ['ccs:*', 'joshie:*', '#ctov:village', '#ccs:cities',
             'repurposed_structures:village_*', 'bca:village/*']   # random villages from other packs (towns place their own)
# Pillager outposts are off on the map (user, 2026-12-01: one generated with floating buildings): vanilla, CTOV's and
# Repurposed Structures' biome variants and Terralith's desert outpost (it spawns pillagers). Other illager structures stay.
# (terralith:underground/mining_outpost is a mine, not an outpost: Oreburgh Mine uses it.)
OUTPOST_BANS = ['minecraft:pillager_outpost', '#ctov:pillager_outpost', 'ctov:pillager_outpost_*',
                'repurposed_structures:outpost_*', 'terralith:desert_outpost']
# Building caps set by hand (counting Center, Mart, gym and buildings swapped in), over the default by town kind.
# Sunyshore: low, so its kit buildings take the place of most of the village's cottages (10 is the floor anyway).
TOWN_MAX_BUILDINGS = {'Sunyshore': 10}
# Towns that use BCA's small village (a small battle-pad centre, never the mid village's big manor or academy).
# New Bark (playtest 2026-12-01): "should not have the huge structure in the middle. It should be the smallest one
# in that region."
SMALL_VILLAGE = {'New Bark'}
# Floating towns' own Pokemon Center instead of the default one (playtest 2026-12-01, Pacifidlog: "use one of the
# other village centers, a very wooden one"). cobbleregions:pokecenter_wooden places Cobblemon's jungle-village
# Center by id; nothing is copied.
FLOATING_TOWN_CENTER = {'Pacifidlog': 'cobbleregions:pokecenter_wooden'}

# Legendary sites moved away from their atlas spot: (region, code) -> (x, y in the region's atlas units, new name). The
# structure stands on a small island raised there. (Articuno is no longer here: it stands at the end of the Mt. Silver
# route, see RUINS / LEGENDARY.)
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
    # K1 Articuno: placed at the summit end of Johto's Mt. Silver route instead (RUINS, user 2026-11-29).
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
# Non-legendary stand-ins from the pack for ruins, caves and other sites (docs/ruins-and-landmarks-proposal.md).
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
    ('Johto', 'Dragon'): {'id': 'cobblemon:ruins/ancient_dais_ruins', 'pool': 6, 'island': 20},   # Dragon's Den: shrine on an island in an underground lake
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
# Caverns replaced by a buried structure at their centre (the cavern itself is dropped).
CAVERN_REPLACED = {
    ('Sinnoh', 'Solaceon Ruins'): {'id': 'minecraft:stronghold', 'anchor': 'buried', 'depth': 6, 'without': ['minecraft:shpr']},
}

GROUND = lambda sid, depth=1: {'id': sid, 'anchor': 'ground', 'depth': depth}   # fixed-height templates (Terralith towers)
BURIED = lambda sid, depth=8: {'id': sid, 'anchor': 'buried', 'depth': depth}
HABITATS = ['cobblemon:habitats/freshwater_pond', 'cobblemon:habitats/berry_patch', 'cobblemon:habitats/lush_peat_bog', 'minecraft:abandoned_camp_swamp']
# Surface sites. at: ('legendary', code) | ('landmark', code) | ('point', x, y) atlas units | ('town', name, (dx, dy)) beside a
# town | ('structure', id) the tile of an already placed landmark. mode: 'land' (default), 'island', 'water' (k tiles of
# open sea). cluster: (radius in blocks, [structures]) placed on free land within the radius around the site.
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
SUMMIT_SITES = {'cobbleverse:spear_pillar': {'search': 10, 'radius': 2, 'level': 9, 'town_clear': 4, 'pad': 64,
                                             'cave': {'name': 'Mt. Coronet / Spear Pillar path', 'side': 'S',
                                                      'exit_level': 6, 'max_len': 16}}}

# Padded landmarks whose template has a basement or a raised floor: set by the floor at their front door
# (`anchor: entrance`, found from the installed template by world/StructureReference), not by the template bottom.
ENTRANCE_ANCHORED = {'cobbleregions:day_care'}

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
    # Points of interest (docs/poi-audit-2026-11.md): CCS buildings wrapped by Cobble Regions (ground layer at template y 0) and
    # other pack buildings set beside towns.
    'cobbleregions:day_care': (22, 22, 1), 'cobbleregions:pokemon_tower': (22, 22, 1), 'terralith:valley_lodge': (29, 19, 1),
    # Cobble Regions set pieces (prototypes/setpieces, M5): the rocket's apron is template y 1 (y 0 a stone footing), the hot
    # spring's ground top is template y 2 (its pools sink into the two layers under it).
    'cobbleregions:rocket_gantry': (35, 35, 2), 'cobbleregions:hot_spring': (30, 27, 3),
    'cobblemon:ruins/meteor_battleground_ruins': (33, 34, 1), 'repurposed_structures:mansion_oak': (64, 64, 1),
    'terralith:underground/mining_outpost': (12, 9, 1),
}
# Fixed pad heights (first air block) instead of the ground's median: the Sea Temple's seabed hollow, 19 under the surface.
PAD_Y = {'cobbleverse:mythical/manaphy': 44}
# Template front (the side its entrance faces with no rotation) of structures that are turned to face their approach.
FRONT = {'cobbleverse:kanto_league': 'E', 'cobbleverse:johto_league': 'E'}
TURN = {('E', 'E'): 'none', ('E', 'S'): 'clockwise_90', ('E', 'W'): 'clockwise_180', ('E', 'N'): 'counterclockwise_90'}

RUINS = [
    # Kanto
    # (The Power Plant ruin cluster beside Zapdos is gone: its only spots were on the steep mountain, where its pad dug a pit.)
    {'region': 'Kanto', 'name': 'Safari Zone', 'at': ('landmark', 'F'), 'structure': HABITATS[0], 'cluster': (160, HABITATS[1:])},
    {'region': 'Kanto', 'name': 'Pokémon Mansion', 'at': ('town', 'Cinnabar', (1, 0)), 'structure': 'cobblemon:ruins/deserted_town_center_ruins'},   # the burnt-out Pokémon Mansion: a 27x27 ruin fits the island (the 64x64 mansion's pad made a terrace ring in the sea)
    {'region': 'Kanto', 'name': 'Pokémon Tower', 'at': ('town', 'Lavender', (0, -1)), 'structure': 'cobbleverse:crown_cemetery',
     'cluster': (80, ['cobblemon:ruins/temperate_gimmi_tower'])},
    # Johto
    {'region': 'Johto', 'name': 'Ruins of Alph', 'at': ('landmark', 'C'), 'structure': 'minecraft:trail_ruins',
     'cluster': (120, ['cobblemon:ruins/stonjourner_henge_ruins', 'cobblemon:ruins/sol_henge_ruins', 'cobblemon:ruins/luna_henge_ruins',
                       'cobblemon:ruins/toppled_pillars_ruins'])},
    {'region': 'Johto', 'name': 'Sprout Tower', 'at': ('town', 'Violet', (0, -1)), 'structure': GROUND('terralith:mage_tower_autumn')},
    {'region': 'Johto', 'name': 'Team Rocket Hideout', 'at': ('town', 'Mahogany', (0, 1)), 'structure': 'cobblemon:ruins/hidden_bunker_ruins'},
    {'region': 'Johto', 'name': 'Embedded Tower', 'at': ('legendary', 'J6'), 'structure': GROUND('terralith:mage_tower_winter')},
    {'region': 'Johto', 'name': 'Safari Zone', 'at': ('landmark', 'H'), 'structure': HABITATS[0], 'cluster': (160, HABITATS[1:])},
    {'region': 'Johto', 'name': 'National Park', 'at': ('landmark', 'B'), 'structure': 'cobblemon:habitats/flowerbed_clearing',
     'cluster': (80, ['cobblemon:habitats/pinkflowerbed_clearing', 'cobblemon:habitats/sunflowerbed_clearing', 'cobblemon:habitats/freshwater_pond'])},
    # Hoenn
    {'region': 'Hoenn', 'name': 'Desert Ruins surroundings', 'at': ('structure', 'cobbleverse:legendary/regirock'), 'structure': None,
     'cluster': (100, ['cobblemon:ruins/deserted_monument_ruins', 'cobblemon:ruins/deserted_gimmi_tower'])},
    # Groudon's volcano (93x64x95 deepslate cone, lava crater on top, chamber inside) is Mt. Chimney's summit: a round
    # crater lake is sunk into the mountain top and the cone rises out of it, centred on the summit.
    {'region': 'Hoenn', 'name': 'Mt. Chimney (Groudon)', 'at': ('landmark', 'A'), 'legendary': True,
     'structure': {'id': 'cobbleverse:legendary/groudon', 'anchor': 'seabed', 'depth': 2, 'centre': True},
     'crater': {'radius': 78, 'below': 34, 'bank': 64, 'depth': 24, 'fluid': 'lava'}},   # M-02: a lava crater
    {'region': 'Hoenn', 'name': 'Sealed Chamber', 'at': ('legendary', 'H3'), 'mode': ('water', 1),
     'structure': {'id': 'repurposed_structures:temple_ocean', 'anchor': 'seabed', 'depth': 1}},
    {'region': 'Hoenn', 'name': 'Mt. Pyre', 'at': ('landmark', 'E'), 'structure': 'cobbleverse:crown_cemetery'},
    {'region': 'Hoenn', 'name': 'Weather Institute', 'at': ('landmark', 'D'), 'structure': 'mega_showdown:observatory'},
    # Not in the atlas: Southern Island south of Route 131, the Abandoned Ship on Route 108.
    # Mythicals (user, 2026-11-29): each once on the map; random copies stay banned (*:mythical/*).
    {'region': 'Kanto', 'name': 'Birth Island (Deoxys)', 'at': ('point', 0.0, 7.7), 'mode': ('island',), 'islet': True, 'legendary': True,
     'structure': 'cobbleverse:mythical/deoxys'},   # FRLG/Emerald: a lone islet in the southern sea, here SW of Cinnabar
    {'region': 'Hoenn', 'name': 'Faraway Island (Mew)', 'at': ('point', 4.5, 7.7), 'mode': ('island',), 'legendary': True,
     'structure': 'cobbleverse:mythical/mew'},      # Emerald: a jungle island far out in Hoenn's warm southern sea
    {'region': 'Hoenn', 'name': 'Meteor Falls (Jirachi)', 'at': ('point', 1.2, 1.75), 'legendary': True,
     'structure': 'cobbleverse:mythical/jirachi'},  # no main-series site; beside Meteor Falls, west of Fallarbor
    {'region': 'Sinnoh', 'name': 'Sea Temple (Manaphy)', 'at': ('point', 6.5, 9.6), 'mode': ('water', 5), 'legendary': True,
     'structure': 'cobbleverse:mythical/manaphy'},   # on a seabed hollowed to PAD_Y (the sea there is only ~6 deep)  # Pokemon Ranger's Sea Temple, out at sea south of Pastoria
    {'region': 'Hoenn', 'name': 'Southern Island', 'at': ('point', 7.4, 7.35), 'mode': ('water', 4),
     'structure': {'id': 'cobbleverse:secret_garden', 'anchor': 'sea', 'depth': 35}},   # a sky island (start 100 up): its ground layer (template y 36) set just above the sea
    {'region': 'Hoenn', 'name': 'Abandoned Ship', 'at': ('route', '107'), 'mode': ('water', 1), 'structure': 'minecraft:shipwreck'},
    # Sinnoh
    {'region': 'Sinnoh', 'name': 'Old Chateau', 'at': ('landmark', 'E'), 'structure': 'minecraft:mansion'},
    {'region': 'Sinnoh', 'name': 'Rock Peak Ruins', 'at': ('legendary', 'S13'), 'structure': 'cobbleverse:split_decision_temple'},
    {'region': 'Sinnoh', 'name': 'Iceberg Ruins', 'at': ('legendary', 'S14'), 'structure': 'cobblemon:ruins/frozen_altar_ruins'},
    {'region': 'Sinnoh', 'name': 'Ramanas Park', 'at': ('landmark', 'I'), 'structure': 'cobblemon:ruins/old_garden_ruins',
     'cluster': (120, ['cobbleregions:dyna_tree'])},   # COBBLEVERSE's Dynamax tree without its snow (processor at placement)
    {'region': 'Sinnoh', 'name': 'Newmoon Island', 'at': ('point', 1.6, 0.55), 'mode': ('island',), 'structure': 'cobblemon:ruins/old_garden_ruins'},
    {'region': 'Sinnoh', 'name': 'Eterna dragon statue', 'at': ('town', 'Eterna', (1, 0)), 'structure': 'cobblemon:ruins/fallen_statue_ruins'},
    {'region': 'Sinnoh', 'name': 'Celestic shrine', 'at': ('town', 'Celestic', (0, -1)), 'structure': 'cobblemon:ruins/ancient_dais_ruins'},
    {'region': 'Sinnoh', 'name': 'Great Marsh', 'at': ('landmark', 'F'), 'structure': HABITATS[0], 'cluster': (160, HABITATS[1:])},
    # ---- Dead ends (user, 2026-11-29): every land route ends at a town, cave, league, another route or a destination.
    # ('route_end', route label, 0 | -1): beside that end of the route (its first / last path tile); the route runs on to
    # the destination's levelled pad (Places.snapToLandPads). Game sites where the games have one.
    # Mt. Silver: the route climbs the frozen mountain to Articuno's tower on the summit (Red's summit in the games).
    {'region': 'Johto', 'name': 'Mt. Silver summit (Articuno)', 'at': ('route_end', 'Route 28 / Mt. Silver', 0), 'legendary': True,
     'structure': 'cobbleverse:legendary/articuno'},
    # Routes 26-27 run to Tohjo Falls (here a cavern under the falls): a small shrine by the falls.
    {'region': 'Johto', 'name': 'Tohjo Falls shrine', 'at': ('route_end', 'Route 26–27 / Johto', 0), 'structure': 'cobblemon:ruins/ancient_dais_ruins'},
    {'region': 'Johto', 'name': 'Route 26 lookout', 'at': ('route_end', 'Route 26–27 / Johto (2)', 0), 'structure': 'mega_showdown:observatory'},
    {'region': 'Johto', 'name': 'Lake of Rage lookout', 'at': ('route_end', 'Route 43', -1), 'structure': 'mega_showdown:observatory'},
    {'region': 'Johto', 'name': 'Safari Zone gate', 'at': ('route_end', 'Route 47–48', -1), 'structure': 'cobblemon:ruins/old_garden_ruins'},
    {'region': 'Kanto', 'name': "Bill's Sea Cottage", 'at': ('route_end', 'Route 24–25', -1), 'structure': 'terralith:witch_hut'},   # Route 25 ends at Bill's
    {'region': 'Hoenn', 'name': 'Route 103 lookout', 'at': ('route_end', 'Route 103 west', -1), 'structure': 'mega_showdown:observatory'},
    {'region': 'Hoenn', 'name': 'Route 113 ash ruins', 'at': ('route_end', 'Route 113', 0), 'structure': 'cobblemon:ruins/toppled_pillars_ruins'},
    {'region': 'Hoenn', 'name': 'Route 118 garden', 'at': ('route_end', 'Route 118', 0), 'structure': 'cobblemon:ruins/old_garden_ruins'},
    {'region': 'Hoenn', 'name': 'Route 119 lookout', 'at': ('route_end', 'Route 119', 0), 'structure': 'mega_showdown:observatory'},
    {'region': 'Hoenn', 'name': "Berry Master's garden", 'at': ('route_end', 'Route 123', -1), 'structure': 'cobblemon:ruins/old_garden_ruins'},   # on Route 123 in the games
    {'region': 'Sinnoh', 'name': 'Hotel Grand Lake garden', 'at': ('route_end', 'Route 213', -1), 'structure': 'cobblemon:ruins/old_garden_ruins',
     'cluster': (60, ['terralith:valley_lodge'])},   # the hotel itself
    {'region': 'Sinnoh', 'name': 'Route 218 lookout', 'at': ('route_end', 'Route 218', -1), 'structure': 'mega_showdown:observatory'},
    {'region': 'Sinnoh', 'name': 'Route 222 ruins', 'at': ('route_end', 'Route 222', 0), 'structure': 'cobblemon:ruins/toppled_pillars_ruins'},
    {'region': 'Sinnoh', 'name': 'Route 229 shrine', 'at': ('route_end', 'Route 226–229 (2)', 0), 'structure': 'cobblemon:ruins/ancient_dais_ruins'},
    # ---- Points of interest (docs/poi-audit-2026-11.md; Unova and the custom set pieces, M5, left for later)
    {'region': 'Kanto', 'name': 'Day Care (Route 5)', 'at': ('town', 'Cerulean', (0, 1)), 'structure': 'cobbleregions:day_care'},
    {'region': 'Johto', 'name': "Mr. Pokémon's house", 'at': ('town', 'Cherrygrove', (0, -1)), 'structure': 'terralith:valley_lodge'},   # Route 30
    {'region': 'Johto', 'name': 'Day Care (Route 34)', 'at': ('town', 'Goldenrod', (0, 1)), 'structure': 'cobbleregions:day_care'},
    {'region': 'Johto', 'name': 'Moomoo Farm', 'at': ('town', 'Olivine', (0, -1)), 'structure': 'terralith:valley_lodge',   # Route 39
     'cluster': (60, ['cobblemon:habitats/berry_patch'])},
    {'region': 'Hoenn', 'name': 'Lavaridge hot springs', 'at': ('town', 'Lavaridge', (0, 1)), 'structure': 'cobbleregions:hot_spring',   # set piece (M5): pools, sand bath, bath house
     'cluster': (40, ['cobblemon:habitats/thermal_crevices'])},   # steaming ground beside the pools
    # Space Center (ORAS): the rocket on its launch pad at the island's north-east tip, the observatory beside it as the
    # Space Center building.
    {'region': 'Hoenn', 'name': 'Mossdeep Space Center', 'at': ('town', 'Mossdeep', (1, -1)), 'structure': 'cobbleregions:rocket_gantry',
     'cluster': (60, ['mega_showdown:observatory'])},
    {'region': 'Hoenn', 'name': 'Battle Frontier', 'at': ('point', 8.6, 6.3), 'mode': ('island',), 'structure': 'cobblemon:ruins/meteor_battleground_ruins'},   # off Routes 129-131, by ferry
    {'region': 'Hoenn', 'name': 'Day Care (Route 117)', 'at': ('town', 'Verdanturf', (-1, 0)), 'structure': 'cobbleregions:day_care'},
    {'region': 'Hoenn', 'name': 'Magma Hideout', 'at': ('structure', 'cobbleverse:legendary/groudon'), 'structure': None,
     'cluster': (200, ['cobblemon:ruins/hidden_bunker_ruins'])},   # in Mt. Chimney's flank, clear of the crater lake
    {'region': 'Hoenn', 'name': 'Team Aqua Hideout', 'at': ('town', 'Lilycove', (0, -1)), 'structure': 'cobblemon:ruins/hidden_bunker_ruins'},
    {'region': 'Hoenn', 'name': 'Safari Zone', 'at': ('town', 'Lilycove', (-1, 0)), 'structure': HABITATS[0], 'cluster': (160, HABITATS[1:])},   # Route 121
    {'region': 'Hoenn', 'name': 'Mirage Tower', 'at': ('structure', 'cobbleverse:legendary/regirock'), 'structure': None,
     'cluster': (160, ['cobblemon:ruins/sunscorched_gimmi_tower'])},
    {'region': 'Sinnoh', 'name': 'Oreburgh Mine', 'at': ('town', 'Oreburgh', (0, 1)), 'structure': GROUND('terralith:underground/mining_outpost'),
     'cluster': (60, [BURIED('repurposed_structures:mineshaft_stone', 8)])},
    {'region': 'Sinnoh', 'name': 'Battle Frontier', 'at': ('town', 'Fight Area', (0, 1)), 'structure': 'cobblemon:ruins/meteor_battleground_ruins'},
    {'region': 'Sinnoh', 'name': 'Floaroma Meadow', 'at': ('town', 'Floaroma', (0, -1)), 'structure': 'cobblemon:habitats/pinkflowerbed_clearing',
     'cluster': (60, ['cobblemon:habitats/sunflowerbed_clearing', 'cobblemon:habitats/flowerbed_clearing'])},
    {'region': 'Sinnoh', 'name': 'Fuego Ironworks', 'at': ('town', 'Floaroma', (1, 1)), 'structure': GROUND('terralith:underground/old_refinery')},
    {'region': 'Sinnoh', 'name': 'Lost Tower', 'at': ('town', 'Hearthome', (1, 0)), 'structure': 'cobbleregions:pokemon_tower'},   # Route 209
    {'region': 'Sinnoh', 'name': 'Pokémon Mansion', 'at': ('route', '212'), 'structure': 'repurposed_structures:mansion_oak',
     'cluster': (100, ['cobblemon:habitats/flowerbed_clearing'])},   # Trophy Garden behind it
    {'region': 'Sinnoh', 'name': 'Great Marsh observatory', 'at': ('town', 'Pastoria', (0, 1)), 'structure': 'mega_showdown:observatory'},
    {'region': 'Unova', 'name': 'Floccesy Ranch', 'at': ('route_end', 'Route Ranch approach', -1), 'structure': 'cobblemon:ruins/old_garden_ruins'},
    # Unova
    {'region': 'Unova', 'name': 'Relic Castle ruins', 'at': ('landmark', 'E'), 'structure': 'cobblemon:ruins/deserted_town_center_ruins',
     'cluster': (120, ['cobblemon:ruins/deserted_monument_ruins', 'cobblemon:ruins/sunscorched_shaded_ruins', 'cobblemon:ruins/deserted_tower_ruins'])},
    {'region': 'Unova', 'name': 'Dragonspiral Tower', 'at': ('legendary', 'U8'), 'structure': GROUND('terralith:mage_tower_summer')},
    {'region': 'Unova', 'name': 'Celestial Tower', 'at': ('legendary', 'U13'), 'structure': 'cobblemon:ruins/temperate_gimmi_tower'},
    {'region': 'Unova', 'name': 'Abundant Shrine', 'at': ('legendary', 'U6'), 'structure': 'cobblemon:ruins/ancient_dais_ruins',
     'cluster': (40, ['cobblemon:habitats/freshwater_pond'])},
    {'region': 'Unova', 'name': 'Entralink', 'at': ('landmark', 'D'), 'structure': 'mega_showdown:wishing_weald'},
    {'region': 'Unova', 'name': 'Strange House', 'at': ('legendary', 'U17'), 'structure': 'terralith:witch_hut'},
    {'region': 'Unova', 'name': 'P2 Laboratory', 'at': ('landmark', 'I'), 'mode': ('island',), 'structure': 'mega_showdown:observatory'},
    {'region': 'Unova', 'name': 'Rumination Field', 'at': ('legendary', 'U5'), 'structure': 'cobblemon:ruins/toppled_pillars_ruins'},  # rooted_arch_ruins: empty pool
    {'region': 'Unova', 'name': 'Victory Road Trial Chamber', 'at': ('legendary', 'U4'), 'structure': BURIED('minecraft:trial_chambers', 10)},
    {'region': 'Unova', 'name': 'Twist Mountain mine', 'at': ('landmark', 'B'), 'structure': BURIED('repurposed_structures:mineshaft_icy', 8)},
    {'region': 'Unova', 'name': "N's Castle", 'at': ('legendary', 'U7'), 'structure': 'repurposed_structures:mansion_snowy'},
    {'region': 'Unova', 'name': 'Dreamyard', 'at': ('legendary', 'U10'), 'structure': GROUND('terralith:underground/old_refinery')},
]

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

# ------------------------------------------------------------------------------------------------ ports (docs/ports-and-coastal-towns.md)
# Towns that are ports (or sit on the shore) in the games. side: which edge of the town faces the sea (N/S/E/W). The
# converter makes sure the town's tiles on that side border open ocean (a small harbour basin in front of the town, plus
# a natural inlet to the nearest open sea when the atlas has land there), then writes a port entry (places.json "ports")
# that Cobble Regions builds as a plank pier out into water at least 5 deep (gen/PortDecorator), with a lighthouse at the pier
# head (lighthouse True) or on the shore at one end of the town's sea edge (lighthouse 'N'/'S'/'E'/'W'), as in the
# games. ship: a structure placed on the water beside the pier (the pack only has the S.S. Anne);
# boat: Cobble Regions builds a small ferry boat moored beside the pier head instead (the other ferry ports).
# pier False: a beach town that only has to be on the shore.
PORT_TOWNS = {
    # Kanto / Johto
    'Vermilion': {'side': 'S', 'pier': True, 'ship': 'ccs:ss_anne', 'what': 'Vermilion Harbor, S.S. Anne (and S.S. Aqua in Gen 2)'},
    'Cinnabar':  {'side': 'S', 'pier': True, 'boat': True, 'what': 'Seagallop Ferry dock (FRLG)'},
    'Olivine':   {'side': 'S', 'pier': True, 'boat': True, 'lighthouse': 'W', 'what': 'Olivine Harbor, S.S. Aqua, Glitter Lighthouse'},   # the lighthouse is the Glitter Lighthouse set piece (gen/SetPieces)
    'Cianwood':  {'side': 'E', 'pier': True, 'what': 'seaside city across the strait from Olivine (beach, no ferry)'},
    # Hoenn
    'Slateport': {'side': 'E', 'pier': True, 'boat': True, 'what': "Slateport Harbor, S.S. Tidal, Stern's Shipyard, beach"},
    'Lilycove':  {'side': 'E', 'pier': True, 'boat': True, 'what': 'Lilycove Harbor, S.S. Tidal / ferry to the Battle Frontier, beach'},
    'Dewford':   {'side': 'S', 'pier': True, 'boat': True, 'what': "island town, Mr. Briney's boat dock, fishing pier"},
    'Mossdeep':  {'side': 'S', 'pier': True, 'what': 'island city, Space Center, shoreline'},
    # Sinnoh
    'Canalave':  {'side': 'W', 'pier': True, 'boat': True, 'what': 'harbour city with canal and drawbridge, boat to Iron Island'},
    'Snowpoint': {'side': 'E', 'pier': True, 'boat': True, 'what': 'Snowpoint Harbor, S.S. Spiral to the Fight Area'},
    'Sunyshore': {'side': 'E', 'pier': True, 'lighthouse': 'N', 'what': 'Vista Lighthouse, solar-panel walkways, seaside market'},
    'Fight Area': {'side': 'W', 'pier': True, 'boat': True, 'what': 'Battle Zone harbour, S.S. Spiral from Snowpoint'},
    # Unova
    'Castelia':  {'side': 'S', 'pier': True, 'boat': True, 'what': 'Castelia piers, Liberty Pier ferry, Royal Unova cruise ship'},
    'Driftveil': {'side': 'E', 'pier': True, 'what': 'port city, cold storage docks, Driftveil Drawbridge'},
    'Virbank':   {'side': 'E', 'pier': True, 'boat': True, 'what': 'industrial port, Virbank Complex, ferry to Castelia'},
    'Humilau':   {'side': 'S', 'pier': True, 'what': 'city of wooden decks over the sea, beach'},
    'Undella':   {'side': 'E', 'pier': False, 'what': 'beach resort on Undella Bay'},
}
# Coast corrections to the atlas, so the port towns sit on the sea the way they do in the games (see
# docs/ports-and-coastal-towns.md for the game layouts). Each is (region, polygon in atlas tiles (x = column, y = row,
# the atlas grid is 8 tiles per unit); atlas cells inside become sea (minecraft:ocean, seabed Y 48). Edges are jittered
# by smooth noise so the new shores are natural; a town's own footprint is never turned to sea.
ATLAS_COAST_FIXES = [
    # Castelia: at the southern tip of mainland Unova, its piers facing south; the atlas ran a peninsula 14 rows south.
    ('Unova', 'Castelia south shore', [(37.4, 64.3), (43.5, 64.4), (44.2, 64.1), (47.0, 64.1), (48.2, 64.5), (52.0, 64.5), (52.0, 79.5), (37.4, 79.5)]),
    # Driftveil: on the west shore of the bay the Driftveil Drawbridge crosses; the atlas drew the bay as a 1-2 tile channel.
    ('Unova', 'Driftveil bay', [(30.0, 39.4), (28.6, 41.2), (27.1, 42.0), (27.1, 44.8), (27.7, 47.0), (28.4, 50.0), (29.0, 52.5), (30.0, 53.6),
                                (33.0, 53.6), (32.9, 50.0), (32.8, 46.0), (33.0, 42.0), (32.4, 39.4)]),
    # Virbank: port city whose ferry leaves eastward to Castelia; two atlas rows of land kept it off the sea.
    ('Unova', 'Virbank waterfront', [(24.0, 56.8), (26.6, 56.4), (26.6, 61.2), (24.4, 60.6), (24.0, 59.8)]),
    # Humilau (built over the sea, Route 21's water to the south) and Undella (on Undella Bay): the atlas had a band of
    # land between them and the east coast where Route 21 is sea in the games.
    ('Unova', 'Route 21 sea and Undella Bay', [(81.9, 13.8), (88.5, 13.8), (88.5, 40.5), (83.0, 40.5), (80.5, 37.0), (78.6, 34.5), (78.3, 32.2),
                                               (78.8, 30.0), (79.6, 26.0), (79.2, 22.0), (78.9, 18.7), (80.3, 18.7), (81.9, 18.6)]),
    # Cycling Road (Route 17) follows HeartGold/SoulSilver (maintainer, 2026-12-05): a raised road over the sea, with the
    # sea under it baked into Kanto's map (grid and elevation.bedY). The FireRed/LeafGreen 'Route 17 coast' land fill is gone.
    # Sinnoh's coast fixes (Canalave west coast, Sunyshore seafront, Route 218 strait, Route 219-220 sea south of Sandgem,
    # Route 230 sea) are baked into Sinnoh's map, with its coast redrawn from the game's town map (K-10, 2026-12-05).
    # Kanto, Johto and Hoenn's coasts are redrawn from the games' town maps and baked into their maps (K-10, 2026-12-06),
    # with Vermilion's harbour bay, Dewford's trimmed island and the Route 103 and Route 118 Surf water in `grid` and
    # `elevation.bedY`; their coast fixes are gone. Kanto's Cycling Road sea (G-09) stays as the map had it.
]
# Towns whose big story building stands beside the village grow by a few tiles on the side the games put it, so the
# building stays inside the town's flattened ground. Offsets (row, column) from the town's top-left tile; land only. The
# village stays at the centre of the original square ("centre" in places.json).
TOWN_GROWTH = {
    'Pallet': [(-1, -1), (-1, 0), (0, -1)],                       # Ash's house: the player's house, north-west
    'Cinnabar': [(-1, 1), (-1, 2), (0, 2)],                       # Blaine's gym, north-east of the island town
    # (Veilstone's growth for Team Galactic HQ is gone: the HQ stands on its city build's own S1 plot, 112 x 80, and the
    # footprint now holds the whole build and its band; T-12.)
}
# Biome corrections so places a player knows by their environment look the way the games have them (docs/biome-audit.md).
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
_CORONET_ROCK = {b: 'terralith:rocky_mountains' for b in (
    'minecraft:birch_forest', 'minecraft:forest', 'minecraft:plains', 'minecraft:taiga', 'minecraft:old_growth_birch_forest',
    'terralith:valley_clearing', 'terralith:forested_highlands', 'terralith:temperate_highlands', 'minecraft:old_growth_spruce_taiga')}
BIOME_FIXES = [
    # --- Sinnoh
    # Great Marsh: the Safari Zone of mud and reeds directly north of Pastoria; the atlas had patchy swamp among meadow,
    # forest and valley clearing.
    ('Sinnoh', 'Great Marsh', ('poly', [(5.3, 7.55), (5.8, 7.4), (6.4, 7.42), (6.95, 7.6), (7.0, 8.0), (6.85, 8.35), (6.55, 8.42),
                                        (6.2, 8.5), (5.7, 8.45), (5.35, 8.15)]),
     {'terralith:orchid_swamp': None, '*': 'minecraft:swamp'}, {'max_level': 4}),
    # Route 212 south of Hearthome: constant rain, mud and marsh pools down to Pastoria (atlas: birch and old-growth
    # spruce forest). The land the atlas has south of Pastoria joins the same lowland.
    ('Sinnoh', 'Route 212 south marsh', ('poly', [(4.45, 7.5), (5.0, 7.45), (5.35, 7.7), (5.4, 8.3), (6.0, 8.5), (6.9, 8.5), (7.15, 8.75),
                                                  (7.1, 9.2), (6.4, 9.3), (5.6, 9.3), (5.0, 9.1), (4.55, 8.8), (4.4, 8.2)]),
     {'terralith:orchid_swamp': None, '*': 'minecraft:swamp'}, {'max_level': 4}),
    # The rest of the sea-level wetland (ELEVATION_FIXES 'Great Marsh wetland') draining east to the coast by Route 213.
    ('Sinnoh', 'Great Marsh lowland', ('poly', [(5.3, 7.45), (7.0, 7.45), (7.1, 8.6), (7.75, 8.85), (7.8, 9.5), (5.3, 9.65)]),
     {'terralith:orchid_swamp': None, '*': 'minecraft:swamp'}, {'max_level': 0}),
    # Snowpoint, Lake Acuity and Routes 216-217: all deep snow in the games; the atlas left bare rock, forested highlands
    # and shrubland between the snow biomes.
    ('Sinnoh', 'Northern snowfield (Routes 216-217, Acuity, Snowpoint)',
     ('poly', [(1.8, -0.5), (5.3, -0.5), (5.3, 2.2), (5.0, 2.9), (4.6, 3.05), (3.9, 3.0), (3.3, 3.05), (2.6, 2.95), (1.8, 2.8)]),
     {'terralith:rocky_mountains': 'minecraft:snowy_slopes', 'terralith:forested_highlands': 'minecraft:snowy_taiga',
      'terralith:cold_shrubland': 'minecraft:snowy_plains', 'minecraft:taiga': 'minecraft:snowy_taiga', 'minecraft:forest': 'minecraft:snowy_taiga',
      'terralith:birch_taiga': 'minecraft:snowy_taiga', 'minecraft:plains': 'minecraft:snowy_plains', 'minecraft:old_growth_spruce_taiga': 'minecraft:snowy_taiga'}, {}),
    # Mt. Coronet: bare rock up high with a snowy summit (Spear Pillar); the atlas had snowy badlands at the summit and
    # birch/plain forest on the upper slopes.
    ('Sinnoh', 'Mt. Coronet high ground', ('poly', [(3.7, 3.0), (5.3, 3.0), (5.4, 5.0), (5.2, 7.3), (3.8, 7.3), (3.6, 5.0)]),
     dict(_CORONET_ROCK, **{'terralith:snowy_badlands': 'minecraft:jagged_peaks', 'terralith:wintry_forest': 'minecraft:snowy_slopes'}),
     {'min_level': 8}),
    # --- Unova
    # P2 Laboratory's islet off the south-east coast: its coast tiles took a natural biome, which came out as packed ice
    # and snow in Unova's warm south. A plain grassy island, as in the games.
    ('Unova', 'P2 Laboratory island', ('ellipse', 8.58, 9.75, 0.4, 0.4), {'*': 'minecraft:plains'}, {'beach': True, 'small': True}),
    # Battle Zone (Platinum): Route 227 under Stark Mountain's ash fall, Route 228 a sandstorm desert, Route 229 forest.
    ('Sinnoh', 'Route 227 ash fall', ('poly', [(7.35, 1.5), (8.25, 1.45), (8.3, 2.05), (7.75, 2.1), (7.4, 2.0)]),
     {'terralith:volcanic_peaks': None, '*': 'terralith:ashen_savanna'}, {'small': True}),
    # Route 228: a sandstorm desert "with oasis pools and small patches of grass"; red sand for Stark Mountain's dust (B4).
    ('Sinnoh', 'Route 228 desert', ('poly', [(7.6, 2.0), (8.4, 1.95), (8.4, 3.0), (7.7, 3.05)]), 'terralith:red_oasis', {'small': True}),
    ('Sinnoh', 'Route 229 forest', ('poly', [(7.0, 2.95), (8.4, 2.95), (8.45, 3.5), (7.0, 3.5)]),
     {'minecraft:mangrove_swamp': 'minecraft:forest', 'minecraft:jungle': 'minecraft:forest'}, {'small': True}),   # small since Sinnoh's coast redraw (K-10): Route 229 is a strip of land
    # Route 225, Survival Area and Fight Area: a rugged, wooded mountain path in the cold north-east, not jungle (A9).
    ('Sinnoh', 'Route 225 woods', ('poly', [(6.1, 1.8), (7.2, 1.8), (7.2, 2.95), (6.1, 2.95)]),
     {'minecraft:jungle': 'minecraft:forest', 'minecraft:sparse_jungle': 'minecraft:old_growth_pine_taiga', 'terralith:lush_valley': 'terralith:valley_clearing'}, {}),
    # Iron Island: a rocky mine island (A5; raised by LAND_EXTENSIONS 'Iron Island'). Gravelly hills are allowed low.
    ('Sinnoh', 'Iron Island rock', ('ellipse', 1.17, 4.1, 0.4, 0.35), {'*': 'minecraft:windswept_gravelly_hills'}, {'beach': True, 'small': True}),
    # Eterna Forest: dense and dark in the games (A6), with pale wood round the Old Chateau, the haunted mansion (B5).
    ('Sinnoh', 'Eterna Forest', ('ellipse', 2.2, 5.27, 0.55, 0.45),
     {'minecraft:forest': 'minecraft:dark_forest', 'minecraft:old_growth_spruce_taiga': 'minecraft:dark_forest', 'minecraft:birch_forest': 'minecraft:dark_forest'}, {'max_level': 5}),
    ('Sinnoh', 'Old Chateau grounds', ('ellipse', 2.45, 5.4, 0.45, 0.38), 'minecraft:pale_garden', {'max_level': 5}),
    # Floaroma: flower fields round the town, not taiga (A7).
    ('Sinnoh', 'Floaroma meadow', ('ellipse', 2.05, 6.1, 0.5, 0.4),
     {'minecraft:taiga': 'minecraft:flower_forest', 'terralith:valley_clearing': 'minecraft:flower_forest', 'minecraft:old_growth_spruce_taiga': 'minecraft:flower_forest'}, {'small': True}),
    # Oreburgh's rim: Route 207 and the mine country are bare rock in the warm south, not a snowy grove (A8). Stony
    # peaks, not Terralith's rocky mountains, which carry snow from about Y 80 up (seen on Mt. Moon); allowed at level 5
    # here (G2 'allow_low').
    ('Sinnoh', 'Oreburgh rim rock', ('poly', [(3.4, 7.6), (4.2, 7.6), (4.2, 8.5), (3.4, 8.5)]), {'terralith:siberian_grove': 'minecraft:stony_peaks'}, {'min_level': 5, 'allow_low': True}),
    ('Sinnoh', 'Oreburgh rim shield', ('poly', [(3.4, 7.6), (4.2, 7.6), (4.2, 8.5), (3.4, 8.5)]), {'terralith:siberian_grove': 'terralith:shield'}, {'max_level': 4, 'small': True}),
    # North of Eterna: no snow below level 5 (D2); the snowy-badlands speck by Eterna joins the rock of Mt. Coronet.
    ('Sinnoh', 'North of Eterna lowland', ('poly', [(2.6, 3.4), (3.6, 3.4), (3.6, 4.2), (2.6, 4.2)]),
     {'terralith:wintry_lowlands': 'terralith:birch_taiga'}, {'max_level': 4}),
    ('Sinnoh', 'Eterna snowy-badlands speck', ('ellipse', 3.75, 4.75, 0.25, 0.25), {'terralith:snowy_badlands': 'terralith:rocky_mountains'}, {'small': True}),
    # Mt. Coronet's snowy north face above Route 216 (D1): frozen peaks on the summit ridge, snowy badlands below them.
    ('Sinnoh', 'Coronet north summit', ('ellipse', 3.85, 3.05, 0.5, 0.45),
     {'terralith:rocky_mountains': 'minecraft:frozen_peaks', 'minecraft:snowy_slopes': 'minecraft:frozen_peaks', 'minecraft:jagged_peaks': 'minecraft:frozen_peaks'}, {'min_level': 7}),
    ('Sinnoh', 'Coronet north face', ('poly', [(3.45, 3.5), (4.25, 3.5), (4.25, 4.15), (3.45, 4.15)]), {'*': 'terralith:snowy_badlands'}, {'min_level': 6}),
    ('Sinnoh', 'Coronet Siberian taiga', ('ellipse', 4.6, 3.35, 0.3, 0.32), {'*': 'terralith:siberian_taiga'}, {'small': True}),
    # Snowpoint's surroundings, deep snow in the games: a glacial chasm in the Route 216 mountains, Siberian groves on
    # the east slopes above Lake Acuity, wintry lowland round the bay west of Snowpoint.
    ('Sinnoh', 'Route 216 glacial chasm', ('ellipse', 3.62, 2.4, 0.32, 0.38), {'*': 'terralith:glacial_chasm'}, {'min_level': 6, 'small': True}),
    ('Sinnoh', 'Acuity Siberian grove', ('ellipse', 4.42, 2.05, 0.32, 0.45), {'*': 'terralith:siberian_grove'}, {'min_level': 5, 'small': True}),
    ('Sinnoh', 'Route 216 snowy cherry grove', ('ellipse', 2.95, 2.7, 0.4, 0.35), {'*': 'terralith:snowy_cherry_grove'}, {}),
    ('Sinnoh', 'Snowpoint wintry lowland', ('ellipse', 2.5, 0.45, 0.42, 0.38), {'*': 'terralith:wintry_lowlands'}, {'max_level': 6}),
    # Snowpoint's rocky snow (snowy shield) on the hills west of Route 217.
    ('Sinnoh', 'Route 217 snowy shield', ('ellipse', 3.3, 1.1, 0.4, 0.35),
     {'minecraft:snowy_plains': 'terralith:snowy_shield', 'minecraft:snowy_taiga': 'terralith:snowy_shield'}, {'min_level': 5}),
    # Fullmoon and Newmoon Islands off Canalave (B8, B9): the moonlit forest islet (LAND_EXTENSIONS) and Darkrai's clearing.
    ('Sinnoh', 'Fullmoon Island', ('ellipse', 1.1, 0.3, 0.4, 0.35), {'*': 'terralith:moonlight_grove'}, {'beach': True, 'small': True, 'min_tpu': 6}),
    ('Sinnoh', 'Newmoon Island', ('ellipse', 0.8, 1.3, 0.4, 0.5), {'*': 'terralith:moonlight_valley'}, {'beach': True, 'small': True}),
    # Route 213: a sandy beach east of Pastoria (D8).
    ('Sinnoh', 'Route 213 beach', ('poly', [(6.95, 7.7), (8.1, 7.7), (8.1, 9.0), (6.95, 9.0)]),
     {'*': 'minecraft:beach'}, {'max_level': 1, 'coast_within': 2, 'small': True}),
    # --- Hoenn
    # Route 111: a sand desert with sandstorms north of Mauville (atlas: red oasis, badlands, bamboo jungle, canyon, a
    # little desert). Rocky canyon edges stay; leftover mesa east of it becomes canyon.
    ('Hoenn', 'Route 111 desert', ('ellipse', 3.68, 2.45, 0.55, 0.5),
     {'terralith:desert_canyon': None, 'terralith:volcanic_peaks': None, 'terralith:volcanic_crater': None, '*': 'minecraft:desert'}, {}),
    ('Hoenn', 'Route 111 rock edges', ('poly', [(3.3, 1.7), (4.6, 1.7), (4.6, 3.1), (3.3, 3.1)]),
     {b: 'terralith:desert_canyon' for b in ('minecraft:badlands', 'minecraft:wooded_badlands', 'terralith:bryce_canyon', 'terralith:white_cliffs')}, {}),
    # Route 113 and Fallarbor: volcanic ash from Mt. Chimney falls on the grass all year.
    ('Hoenn', 'Route 113 and Fallarbor ash', ('poly', [(1.6, 1.35), (2.6, 1.4), (3.3, 1.38), (3.8, 1.45), (3.85, 1.9), (3.2, 1.95), (2.5, 1.92),
                                                       (2.3, 2.0), (1.65, 2.0)]),
     {'terralith:volcanic_peaks': None, 'terralith:volcanic_crater': None, 'minecraft:desert': None, '*': 'terralith:ashen_savanna'}, {}),
    # Petalburg Woods: dense, dim woods on Route 104 between Petalburg and Rustboro (atlas: mushroom fields, rocky jungle).
    ('Hoenn', 'Petalburg Woods', ('poly', [(0.55, 3.35), (0.95, 3.22), (1.45, 3.25), (1.85, 3.5), (1.65, 3.8), (1.35, 4.05), (0.95, 4.15), (0.6, 4.0)]),
     'minecraft:dark_forest', {}),
    # The ridge Rusturf Tunnel cuts through east of Rustboro is plain rock in the games, not part of Mt. Chimney's volcano.
    # (Windswept hills, not rocky mountains: the altitude rule turned low rocky mountains back into crater, A5/G2.)
    ('Hoenn', 'Rusturf ridge', ('poly', [(0.35, 2.3), (1.3, 2.3), (1.35, 3.0), (0.35, 3.0)]),
     {'terralith:volcanic_crater': 'minecraft:windswept_hills', 'terralith:volcanic_peaks': 'minecraft:windswept_hills'}, {'small': True}),
    # Safari Zone north of Route 121, west of Lilycove (grassland of Girafarig, Doduo, Phanpy, Rhyhorn); not in the atlas.
    ('Hoenn', 'Hoenn Safari Zone', ('ellipse', 5.75, 2.13, 0.6, 0.4), 'minecraft:savanna', {'small': True}),
    # Mt. Chimney's east flank: ash down the slope from Route 112 and Jagged Pass, not Route 111's desert (A3).
    ('Hoenn', 'Mt. Chimney east flank', ('poly', [(2.9, 1.8), (3.6, 1.8), (3.6, 2.8), (2.9, 2.8)]), {'minecraft:desert': 'terralith:ashen_savanna'}, {'min_level': 5}),
    # Mt. Chimney's summit: the crater round Groudon's volcano (the volcanic crater biome's home since the Rusturf fix).
    ('Hoenn', 'Mt. Chimney crater', ('ellipse', 2.95, 2.0, 0.5, 0.45), {'terralith:volcanic_peaks': 'terralith:volcanic_crater'}, {'min_level': 7}),
    # Routes 114-115: grassy, rocky routes with a river; smoothing had spilled Route 113's ash over them (A4, B2), with
    # rocky windswept savanna on the hills by Fallarbor.
    ('Hoenn', 'Route 114 grass', ('poly', [(0.3, 1.3), (1.55, 1.3), (1.55, 2.05), (2.2, 2.1), (2.2, 3.1), (0.3, 3.1)]),
     {'terralith:ashen_savanna': 'terralith:hot_shrubland', 'terralith:volcanic_crater': 'terralith:hot_shrubland'}, {}),
    ('Hoenn', 'Route 114 rocky hills', ('ellipse', 1.95, 2.25, 0.4, 0.35),
     {'terralith:hot_shrubland': 'minecraft:windswept_savanna', 'terralith:ashen_savanna': 'minecraft:windswept_savanna', 'terralith:shrubland': 'minecraft:windswept_savanna'}, {'min_level': 4}),
    # Route 111 south: the green edge of the desert with the route's only pond, by the Winstrate house (B3).
    ('Hoenn', 'Route 111 south', ('poly', [(3.15, 2.72), (4.3, 2.72), (4.3, 3.42), (3.15, 3.42)]),
     {'minecraft:desert': 'terralith:lush_desert', 'terralith:desert_canyon': 'terralith:lush_desert', 'terralith:white_cliffs': 'terralith:lush_desert'}, {'max_level': 3}),
    # Route 118's west shore, where Route 119's river reaches the sea: a tropical river mouth (B6).
    ('Hoenn', 'Route 118 mangroves', ('ellipse', 4.72, 3.5, 0.38, 0.4), {'terralith:amethyst_rainforest': None, 'terralith:savanna_slopes': None, '*': 'minecraft:mangrove_swamp'}, {'max_level': 1, 'small': True}),
    # Mt. Pyre: a tall misty mountain on its island (C2; raised by LAND_EXTENSIONS 'Mt. Pyre'): rock up high, woods below.
    ('Hoenn', 'Mt. Pyre woods', ('ellipse', 4.67, 4.5, 0.65, 0.65), {'*': 'terralith:cloud_forest'}, {'max_level': 4, 'beach': True, 'small': True}),
    ('Hoenn', 'Mt. Pyre rock', ('ellipse', 4.67, 4.5, 0.65, 0.65), {'*': 'minecraft:stony_peaks'}, {'min_level': 5, 'beach': True, 'small': True, 'allow_low': True}),
    # Routes 101-103: tropical Hoenn, no temperate birch (D6).
    ('Hoenn', 'Routes 101-103', ('poly', [(1.4, 3.9), (3.3, 3.9), (3.3, 5.8), (1.4, 5.8)]), {'minecraft:birch_forest': 'minecraft:forest'}, {}),
    # Route 110 north of Slateport: the coastal savanna as one plateau patch.
    ('Hoenn', 'Route 110 plateau', ('ellipse', 3.55, 4.7, 0.45, 0.55), {'minecraft:savanna': 'minecraft:savanna_plateau'}, {}),
    # Route 120 east of Fortree: bamboo in the rainforest.
    ('Hoenn', 'Route 120 bamboo', ('ellipse', 4.3, 2.35, 0.4, 0.38), {'minecraft:desert': None, '*': 'minecraft:bamboo_jungle'}, {'max_level': 5, 'small': True}),
    # Fortree and Route 120: the rocky rainforest the atlas has there (kept against the bamboo and mangrove fixes).
    ('Hoenn', 'Fortree rocky jungle', ('ellipse', 5.0, 2.1, 0.42, 0.38), {'*': 'terralith:rocky_jungle'}, {'max_level': 6, 'small': True}),
    # Route 119's lower valley toward Route 118: the amethyst rainforest stays where the atlas had it.
    ('Hoenn', 'Route 118 savanna slopes', ('ellipse', 5.2, 3.92, 0.32, 0.27), {'*': 'terralith:savanna_slopes'}, {'small': True}),
    ('Hoenn', 'Route 119 amethyst rainforest', ('ellipse', 4.8, 2.88, 0.4, 0.28), {'*': 'terralith:amethyst_rainforest'}, {'max_level': 3, 'small': True}),
    # Mirage Island (Route 130, west of Pacifidlog; LAND_EXTENSIONS): the mirage isles' own islet.
    ('Hoenn', 'Mirage Island', ('ellipse', 5.7, 6.1, 0.47, 0.42), {'*': 'terralith:mirage_isles'}, {'beach': True, 'min_tpu': 6}),
    # --- Kanto
    ('Kanto', 'Viridian Forest', ('ellipse', 1.39, 2.75, 0.45, 0.62),
     {'minecraft:windswept_forest': 'minecraft:forest', 'terralith:shrubland': 'minecraft:forest'}, {}),
    ('Kanto', 'Route 1', ('poly', [(1.0, 3.9), (1.8, 3.9), (1.82, 5.05), (0.98, 5.05)]), {'minecraft:birch_forest': 'minecraft:plains'}, {}),
    # Mt. Ember (Moltres, LEGENDARY_MOVES): a volcanic island in the southern sea.
    ('Kanto', 'Mt. Ember', ('ellipse', 0.9, 7.55, 0.42, 0.42), 'terralith:volcanic_peaks', {'beach': True}),
    # Indigo Plateau: one grassy plateau under both Leagues (it straddled a snow/grass border).
    ('Kanto', 'Indigo Plateau', ('ellipse', 0.0, 0.95, 0.5, 0.4), 'minecraft:meadow', {}),
    ('Kanto', 'Kanto Safari Zone', ('ellipse', 3.75, 5.1, 0.45, 0.4), {'minecraft:swamp': None, '*': 'minecraft:savanna'}, {}),
    # Seafoam Islands: twin icy islets on Route 20 over the Seafoam cavern (A1; raised by LAND_EXTENSIONS). A named
    # exception to "cold only up high": ice spikes are allowed low (not a HIGH_BIOMES biome).
    ('Kanto', 'Seafoam Islands west', ('ellipse', 2.4, 6.58, 0.42, 0.37), {'*': 'minecraft:ice_spikes'}, {'beach': True, 'small': True}),
    ('Kanto', 'Seafoam Islands east', ('ellipse', 3.12, 6.64, 0.42, 0.37), {'*': 'minecraft:ice_spikes'}, {'beach': True, 'small': True}),
    # A Sevii-style outlying islet in Kanto's southern sea (no game location; Three Isle's Berry Forest as the theme): the
    # only home of the mushroom fields (B11), clear of Mt. Ember and Birth Island.
    ('Kanto', 'Mushroom isle', ('ellipse', 2.4, 7.95, 0.45, 0.4), {'*': 'minecraft:mushroom_fields'}, {'beach': True}),
    # Lavender Town and Pokémon Tower (user, 2026-11-30): a spooky pale garden round the town, not the lavender fields
    # (D1). Pale garden is in Cobblemon's spooky tag, so ghost types spawn there. The valley floor only; Rock Tunnel's
    # rock above stays (max_level).
    ('Kanto', 'Lavender pale garden', ('ellipse', 5.75, 3.0, 0.75, 0.6), {'*': 'minecraft:pale_garden'}, {'max_level': 4}),
    # Kanto's mountains are rock, not snow, in the games (Mt. Moon, Rock Tunnel, Victory Road; D3, user): bare stony peaks
    # instead of Terralith's rocky mountains (snow layers from about Y 80 up) and gravelly hills (snow above ~Y 120), at
    # every mountain level. 'late': after smoothing and the altitude rule, which would put rocky mountains back.
    ('Kanto', 'Kanto rock summits', ('poly', [(-0.05, -1.0), (11.0, -1.0), (11.0, 9.0), (-0.05, 9.0)]),
     {'terralith:rocky_mountains': 'minecraft:stony_peaks', 'minecraft:snowy_slopes': 'minecraft:stony_peaks', 'minecraft:jagged_peaks': 'minecraft:stony_peaks',
      'minecraft:frozen_peaks': 'minecraft:stony_peaks', 'minecraft:grove': 'terralith:forested_highlands',
      'minecraft:windswept_gravelly_hills': 'minecraft:stony_peaks'}, {'min_level': 5, 'late': True}),
    # Routes 4-9 around Celadon, Saffron and Cerulean are ordinary grass and woods; no crystal canyons or moonlit groves.
    ('Kanto', 'Central Kanto routes', ('poly', [(1.5, 1.0), (5.5, 1.0), (5.5, 3.6), (1.5, 3.6)]),
     {'terralith:amethyst_canyon': 'minecraft:plains', 'terralith:moonlight_valley': 'terralith:shrubland',
      'terralith:moonlight_grove': 'minecraft:forest'}, {}),
    # --- Johto
    # Mt. Silver: snow from the upper slopes to the summit where Red waits. The area is generous so the snow line
    # follows the elevation contours (levels 8-9), not the shape; it ends across the ridge north of the massif.
    ('Johto', 'Mt. Silver upper slopes', ('poly', [(7.3, 2.95), (8.0, 2.9), (8.8, 3.0), (8.8, 4.5), (7.3, 4.5)]), 'minecraft:snowy_slopes', {'min_level': 8}),
    ('Johto', 'Mt. Silver summit', ('poly', [(7.3, 2.95), (8.0, 2.9), (8.8, 3.0), (8.8, 4.5), (7.3, 4.5)]), 'minecraft:jagged_peaks', {'min_level': 9}),
    # Ice Path: the frozen cave lies under the ridge between Mahogany's Route 44 and Blackthorn; its crest gets snow.
    ('Johto', 'Ice Path crest', ('poly', [(5.95, 1.75), (6.75, 1.7), (6.8, 2.5), (6.0, 2.55)]),
     {'terralith:rocky_mountains': 'minecraft:snowy_slopes', 'terralith:alpine_highlands': 'minecraft:snowy_slopes',
      'terralith:forested_highlands': 'minecraft:snowy_taiga'}, {'min_level': 8}),
    ('Johto', 'Lake of Rage shores', ('poly', [(4.1, -0.5), (5.6, -0.5), (5.6, 1.1), (4.1, 1.1)]), {'terralith:sakura_grove': 'minecraft:forest'}, {}),
    # Johto Safari Zone (HGSS): areas of different habitats; add a savannah and a desert beside the atlas swamp.
    # (A2: the northern half savannah, a small desert corner, the orchid swamp keeps the south.)
    ('Johto', 'Johto Safari Zone savannah', ('poly', [(-0.25, 3.8), (0.3, 3.8), (0.3, 4.33), (-0.25, 4.33)]), {'terralith:orchid_swamp': 'minecraft:savanna'}, {'small': True}),
    ('Johto', 'Johto Safari Zone marsh', ('poly', [(-0.25, 4.33), (0.35, 4.33), (0.35, 4.55), (-0.25, 4.55)]), {'*': 'terralith:orchid_swamp'}, {'max_level': 3, 'small': True}),
    ('Johto', 'Johto Safari Zone desert', ('ellipse', 0.5, 4.1, 0.2, 0.18), 'minecraft:desert', {'small': True}),
    # Routes 47-48 and Cianwood: sea cliffs and grassy hills, not cherry groves.
    ('Johto', 'Routes 47-48 cliffs', ('poly', [(-0.6, 4.45), (1.4, 4.45), (1.4, 5.45), (-0.6, 5.45)]),
     {'terralith:sakura_grove': 'minecraft:windswept_hills'}, {}),
    # Mt. Silver: snowy conifers on the slopes just under the snow line (B1), off the summit route and Articuno's pad.
    ('Johto', 'Mt. Silver groves', ('poly', [(6.9, 2.95), (8.0, 2.9), (8.8, 3.0), (8.8, 4.6), (6.9, 4.6)]),
     {'terralith:forested_highlands': 'minecraft:grove', 'terralith:rocky_mountains': 'minecraft:grove'}, {'min_level': 6, 'max_level': 7, 'off_places': True}),
    # Mt. Mortar: a big rock mountain between Ecruteak and Mahogany (D5): rock up high, alpine meadows below.
    ('Johto', 'Mt. Mortar rock', ('ellipse', 4.6, 2.15, 0.6, 0.55), {'terralith:forested_highlands': 'minecraft:stony_peaks', 'terralith:rocky_mountains': 'minecraft:stony_peaks'}, {'min_level': 6}),
    # its lower slopes: wind-bent woods (the only home of windswept forest)
    ('Johto', 'Mt. Mortar slopes', ('ellipse', 4.6, 2.15, 0.65, 0.6), {'terralith:forested_highlands': 'minecraft:windswept_forest', 'minecraft:forest': 'minecraft:windswept_forest'}, {'min_level': 3, 'max_level': 5, 'small': True}),
    # The Ice Path ridge's west shoulder: alpine meadows above the woods.
    ('Johto', 'Ice Path alpine meadows', ('ellipse', 6.15, 1.45, 0.45, 0.32), {'terralith:forested_highlands': 'terralith:alpine_highlands'}, {'min_level': 7, 'small': True}),
    # The highland north of Olivine: an alpine grove patch.
    ('Johto', 'Route 39 alpine grove', ('ellipse', 1.5, 1.45, 0.5, 0.45),
     {'terralith:forested_highlands': 'terralith:alpine_grove', 'minecraft:taiga': 'terralith:alpine_grove', 'minecraft:old_growth_spruce_taiga': 'terralith:alpine_grove'}, {'min_level': 5}),
    # --- Unova
    # Desert Resort and Route 4: sand and sandstorms between Castelia and Nimbasa; Relic Castle half-buried in it.
    ('Unova', 'Desert Resort', ('ellipse', 5.45, 6.7, 0.5, 0.48), {'terralith:ancient_sands': None, '*': 'minecraft:desert'}, {}),
    ('Unova', 'Route 4', ('poly', [(5.5, 5.62), (5.85, 5.62), (5.88, 7.55), (5.48, 7.55)]), {'terralith:ancient_sands': None, '*': 'minecraft:desert'}, {}),
    ('Unova', 'Relic Castle sands', ('ellipse', 5.42, 6.66, 0.3, 0.26), 'terralith:ancient_sands', {'small': True}),
    # The rocky rim round the resort (B10, D1), the sand keeping the middle: badlands to the west, eroded badlands to the
    # north by Nimbasa, desert oasis pools to the east, arid highlands to the south-east, a sandy valley at Route 4's
    # south end toward Castelia.
    ('Unova', 'Desert Resort west rim', ('poly', [(4.5, 5.85), (5.02, 5.85), (5.02, 7.15), (4.5, 7.15)]),
     {'minecraft:desert': None, 'terralith:ancient_sands': None, 'minecraft:birch_forest': None, '*': 'minecraft:badlands'}, {'small': True}),
    ('Unova', 'Desert Resort north rim', ('ellipse', 5.85, 5.95, 0.45, 0.17), {'terralith:ancient_sands': None, '*': 'minecraft:eroded_badlands'}, {'small': True}),
    ('Unova', 'Desert Resort oasis', ('ellipse', 6.12, 6.62, 0.26, 0.3), {'terralith:ancient_sands': None, '*': 'terralith:desert_oasis'}, {'small': True}),
    ('Unova', 'Desert Resort east rim', ('ellipse', 6.1, 7.15, 0.36, 0.3), {'terralith:ancient_sands': None, '*': 'terralith:arid_highlands'}, {'small': True}),
    ('Unova', 'Route 4 sandy valley', ('ellipse', 5.15, 7.48, 0.42, 0.22), {'minecraft:desert': 'terralith:sandstone_valley', 'minecraft:birch_forest': 'terralith:sandstone_valley'}, {'small': True}),
    # Icirrus City and Route 8: a marsh (flooded three seasons of four); a frozen fringe north of the city for its winter.
    # (A10/C1: on the lowered wetland only, max level 3, so no swamp climbs Twist Mountain.)
    ('Unova', 'Icirrus marsh and Route 8', ('poly', [(2.85, 2.15), (4.45, 2.15), (4.5, 3.0), (2.85, 3.0)]),
     {'terralith:rocky_mountains': None, 'minecraft:swamp': None, '*': 'minecraft:swamp'}, {'max_level': 3}),
    ('Unova', 'Icirrus winter fringe', ('ellipse', 3.4, 2.15, 0.6, 0.25), {'terralith:rocky_mountains': None, '*': 'terralith:ice_marsh'}, {'max_level': 3, 'small': True}),
    # Twist Mountain: a rocky mine mountain, not forested highlands (A11).
    ('Unova', 'Twist Mountain rock', ('ellipse', 3.1, 3.2, 0.6, 0.45), {'terralith:forested_highlands': 'terralith:rocky_mountains', 'minecraft:swamp': 'terralith:rocky_mountains'}, {'min_level': 6}),
    # (no marsh on its north slope: the atlas swamp there sat at levels 4-7, A10)
    ('Unova', 'Twist Mountain north slope', ('poly', [(2.7, 2.6), (4.3, 2.6), (4.3, 3.15), (2.7, 3.15)]), {'terralith:rocky_mountains': None, 'terralith:steppe': None, '*': 'terralith:forested_highlands'}, {'min_level': 4, 'max_level': 5, 'small': True}),
    # Route 13 from Lacunosa to Undella: beaches and sandbars, grassy sea cliffs above them (A12).
    ('Unova', 'Route 13 beaches', ('poly', [(8.2, 2.6), (10.2, 2.6), (10.2, 4.4), (8.2, 4.4)]),
     {'minecraft:forest': 'minecraft:beach', 'minecraft:flower_forest': 'minecraft:beach', 'minecraft:windswept_hills': 'minecraft:beach',
      'minecraft:plains': 'minecraft:beach'}, {'max_level': 2, 'coast_within': 1, 'small': True}),
    ('Unova', 'Route 13 sea cliffs', ('poly', [(8.2, 2.6), (10.2, 2.6), (10.2, 4.4), (8.2, 4.4)]),
     {'minecraft:forest': 'minecraft:windswept_hills', 'minecraft:dappled_forest': 'minecraft:windswept_hills', 'minecraft:flower_forest': 'minecraft:windswept_hills'},
     {'min_level': 2, 'max_level': 5, 'coast_within': 3}),
    # Chargestone Cave's crags at Route 6's north end, near Mistralton: crystal outcrops (B7).
    ('Unova', 'Chargestone crags', ('ellipse', 4.6, 2.15, 0.45, 0.35), {'minecraft:old_growth_spruce_taiga': 'terralith:amethyst_canyon'}, {}),
    # Lostlorn Forest: thick forest north of Route 16 (atlas: lush valley and flower forest).
    ('Unova', 'Lostlorn Forest', ('ellipse', 6.17, 4.67, 0.45, 0.42), 'minecraft:dark_forest', {}),
]

def water_distance(lm):
    """Tiles (8-neighbour steps) from each tile to the nearest water tile ('.'); water itself is 0."""
    INF = 10 ** 6
    dist = [[0 if lm.codes[r][c] == '.' else INF for c in range(lm.cols)] for r in range(lm.rows)]
    frontier = [(r, c) for r in range(lm.rows) for c in range(lm.cols) if dist[r][c] == 0]
    d = 0
    while frontier:
        d += 1
        nxt = []
        for r, c in frontier:
            for dr in (-1, 0, 1):
                for dc in (-1, 0, 1):
                    a, b = r + dr, c + dc
                    if 0 <= a < lm.rows and 0 <= b < lm.cols and dist[a][b] > d:
                        dist[a][b] = d
                        nxt.append((a, b))
        frontier = nxt
    return dist

def fix_min_tiles(lm):
    """G1: a fix covering fewer land tiles than this is a speck in the world (16 at the normal scale)."""
    return max(4, int(round(SMOOTHING['min_patch'] * (lm.tpu / REF_TPU) ** 2)))

def apply_biome_fixes(lm, late=False):
    """BIOME_FIXES on a built landmass (after build_places, so raised islets exist and towns are known). Fixes with
    'late': True run again after smoothing and the altitude rule (apply_biome_fixes(lm, late=True)), so nothing
    after them can change their tiles (e.g. Kanto's rock summits)."""
    by_biome = {}
    for k, v in lm.B.items():
        if v[3] == 'surface' and v[1] not in REPLACED:
            by_biome.setdefault(v[1], k)
    actual = lambda k: REPLACED.get(lm.B[k][1], lm.B[k][1]) if k in lm.B else None
    if not late:
        lm.fix_protect = {}   # tile -> biomes its fix allows there (smoothing may only choose among these)
        lm.fix_low = set()    # tiles whose fix may keep a HIGH_BIOMES biome below its band ('allow_low')
    coast = None
    small = fix_min_tiles(lm)
    for m, xoff in lm.regions:
        for region, label, shape, to, opt in BIOME_FIXES:
            if region != m['name'] or bool(opt.get('late')) != late or lm.tpu < opt.get('min_tpu', 0):
                continue
            if opt.get('coast_within') and coast is None:
                coast = water_distance(lm)
            area = 0   # land tiles inside the shape and level band (whatever their biome)
            targets = [to] if isinstance(to, str) else [v for v in to.values() if v]
            for t in targets:
                assert t in by_biome, f'BIOME_FIXES {label}: {t} is not in the atlas legend or is replaced by COBBLEVERSE'
            seed = lm.seed + sum(map(ord, label))
            changed = Counter()
            for r in range(lm.rows):
                for c in range(lm.cols):
                    k = lm.codes[r][c]
                    if k == '.' or k.startswith('t:') or lm.features[r][c] == 'T' or (k == '~' and not opt.get('beach')):
                        continue
                    lvl = int(lm.elev[r][c]) if lm.elev[r][c] != '.' else 0
                    if lvl < opt.get('min_level', 0) or lvl > opt.get('max_level', 9):
                        continue
                    if opt.get('coast_within') and coast[r][c] > opt['coast_within']:
                        continue
                    if opt.get('off_places') and (lm.features[r][c] in ('R', 'L', 'E', 'C', 'W') or any(
                            lm.features[a][b] == 'L' for a in range(max(0, r - 1), min(lm.rows, r + 2)) for b in range(max(0, c - 1), min(lm.cols, c + 2)))):
                        continue   # off routes, caves and landmarks (and a tile round each landmark's pad)
                    if not in_fix_area(lm, r, c, xoff, shape, seed):
                        continue
                    area += 1
                    old = actual(k) if k != '~' else 'beach'
                    new = to if isinstance(to, str) else to.get(old, to.get('*')) if old not in to or to[old] else None
                    if (isinstance(to, str) or old in to or '*' in to or new) and not late:
                        lm.fix_protect[(r, c)] = {to} if isinstance(to, str) else                             {v for v in to.values() if v} | {o for o, v in to.items() if v is None and o != '*'} | {new or old}
                        if opt.get('allow_low'):
                            lm.fix_low.add((r, c))
                    if not new or new == old:
                        continue
                    lm.codes[r][c] = by_biome[new]
                    changed[(old, new)] += 1
            n = sum(changed.values())
            lm.report['notes'].append(f"{m['name']}: biome fix '{label}': {n} tiles changed of {area} in its area (BIOME_FIXES"
                                      + (', late' if late else '') + ')' + (': ' + ', '.join(
                f"{o.split(':')[-1]} → {nw.split(':')[-1]} {cnt}" for (o, nw), cnt in changed.most_common()) if n else '') + '.')
            if area < small and not opt.get('small'):
                lm.report['warnings'].append(f"{m['name']}: biome fix '{label}' covers only {area} land tiles (under {small}, "
                                             f"a speck at this scale): enlarge its shape or mark it 'small' (G1).")
            lm.report.setdefault('biome_fixes', []).append((m['name'], label, dict(changed)))
    if not late:
        add_wetland_pools(lm)

# Biome smoothing (docs/biome-smoothing.md): large, simple biome areas instead of the atlas's tile mosaic. Runs after
# BIOME_FIXES and never changes a tile a fix decided, towns, landmarks, caves, volcanoes, water or coast (those still vote,
# so a protected place can absorb fragments around it, e.g. the Great Marsh grows into one swamp).
#   1. elevation bands: lowland woods and grass at levels 6-7 become highland, at 8-9 rock (snow among snowy neighbours);
#   2. near-duplicates consolidate: inside each connected area of one biome group (forests, conifers, grassland,
#      highland, rock, snow…) the dominant biome takes over, unless another member forms its own area of 'keep_area' tiles;
#   3. majority (mode) filter over 7x7 then 5x5 windows: borders become broad curves; a tile only takes a biome its
#      elevation allows (no swamp on peaks, no rock in valleys);
#   4. patches under 'min_patch' tiles (8x8) merge into the neighbour they share most border with; then a 3x3 pass
#      removes one-tile slivers and the merge repeats;
#   5. a continuous transition band only where biomes truly clash (snow against desert or jungle: cold shrubland;
#      marsh against snowy peaks: taiga).
# Only the regions listed are smoothed (a trial on Sinnoh first).
SMOOTHING = {
    'regions': ['Kanto', 'Johto', 'Hoenn', 'Sinnoh', 'Unova'],
    'min_patch': 64,
    'keep_area': 64,
    'tiny': 16,   # a biome with fewer tiles than this in the whole region is a deliberate speck: kept, not grown to 8x8
    # places checked right in docs/biome-audit.md (no BIOME_FIXES entry): their tiles may only change within their own
    # biome group (Eterna Forest may become one forest, but not plains). (region, label, shape) as in BIOME_FIXES.
    'protect': [
        ('Sinnoh', 'Eterna Forest', ('ellipse', 2.2, 5.27, 0.5, 0.42)),
        ('Sinnoh', 'Floaroma meadows', ('ellipse', 1.85, 6.04, 0.3, 0.25)),
        ('Sinnoh', 'Lake Verity woods', ('ellipse', 0.8, 8.74, 0.25, 0.22)),
        ('Sinnoh', 'Lake Valor shore', ('ellipse', 7.1, 7.67, 0.3, 0.28)),
        ('Sinnoh', 'Iron Island', ('ellipse', 1.17, 4.1, 0.2, 0.2)),
        ('Sinnoh', 'Route 212 north woods', ('poly', [(4.6, 6.95), (5.25, 6.95), (5.3, 7.5), (4.55, 7.5)])),
        ('Hoenn', 'Route 119 rainforest', ('poly', [(5.35, 2.3), (5.95, 2.3), (5.95, 3.45), (5.35, 3.45)])),
        ('Hoenn', 'Fortree and Route 120', ('poly', [(4.15, 1.45), (5.3, 1.45), (5.3, 2.6), (4.15, 2.6)])),
        ('Hoenn', 'Lavaridge', ('ellipse', 2.65, 2.46, 0.25, 0.22)),
        ('Hoenn', 'Route 114', ('poly', [(0.3, 1.3), (1.55, 1.3), (1.55, 2.05), (2.2, 2.1), (2.2, 3.1), (0.3, 3.1)])),
        ('Hoenn', 'Sootopolis crater', ('ellipse', 7.98, 4.11, 0.4, 0.35)),
        ('Kanto', 'Mt. Moon', ('ellipse', 2.75, 1.47, 0.35, 0.3)),
        ('Kanto', 'Cinnabar', ('ellipse', 1.39, 6.48, 0.3, 0.3)),
        ('Johto', 'Ilex Forest', ('ellipse', 3.3, 6.16, 0.35, 0.35)),
        ('Johto', 'National Park', ('ellipse', 3.3, 3.36, 0.3, 0.3)),
        ('Johto', 'Mahogany', ('ellipse', 5.3, 2.13, 0.25, 0.25)),
        ('Johto', 'Ecruteak cherry', ('ellipse', 3.93, 2.13, 0.3, 0.3)),
        ('Unova', 'Pinwheel Forest', ('ellipse', 8.34, 7.38, 0.4, 0.35)),
        ('Unova', 'Twist Mountain', ('ellipse', 3.09, 3.27, 0.35, 0.3)),
        ('Unova', 'Dragonspiral grounds', ('ellipse', 2.84, 1.79, 0.3, 0.3)),
        ('Unova', 'Village Bridge', ('ellipse', 6.9, 2.56, 0.3, 0.25)),
        ('Unova', 'White Forest', ('ellipse', 8.08, 5.42, 0.35, 0.3)),
        ('Unova', 'Giant Chasm', ('ellipse', 8.94, 2.14, 0.35, 0.3)),
    ],
    'mode_passes': [3, 3, 2, 2],   # window radius per pass (3 = 7x7, 2 = 5x5)
    'upland': {   # levels 6-7
        'minecraft:forest': 'terralith:forested_highlands', 'minecraft:birch_forest': 'terralith:forested_highlands',
        'minecraft:old_growth_birch_forest': 'terralith:forested_highlands', 'minecraft:dark_forest': 'terralith:forested_highlands',
        'minecraft:flower_forest': 'terralith:forested_highlands', 'minecraft:plains': 'terralith:alpine_highlands',
        'minecraft:meadow': 'terralith:alpine_highlands', 'terralith:valley_clearing': 'terralith:alpine_highlands',
        'terralith:steppe': 'terralith:alpine_highlands', 'minecraft:sunflower_plains': 'terralith:alpine_highlands',
        'minecraft:swamp': 'terralith:alpine_highlands', 'minecraft:sparse_jungle': 'terralith:forested_highlands',
        'minecraft:jungle': 'terralith:forested_highlands', 'terralith:shrubland': 'terralith:alpine_highlands',
        'terralith:lush_valley': 'terralith:alpine_highlands', 'terralith:blooming_valley': 'terralith:alpine_highlands'},
    'alpine': {'warm': 'terralith:rocky_mountains', 'cold': 'minecraft:snowy_slopes'},   # levels 8-9
}
# Biome groups: near-duplicates that consolidate, and what elevation levels each group may spread to.
_SMOOTH_GROUPS = {
    'broadleaf': ({'minecraft:forest', 'minecraft:birch_forest', 'minecraft:old_growth_birch_forest', 'minecraft:dark_forest',
                   'minecraft:flower_forest', 'minecraft:dappled_forest', 'minecraft:windswept_forest'}, 0, 5),
    'conifer': ({'minecraft:taiga', 'minecraft:old_growth_spruce_taiga', 'minecraft:old_growth_pine_taiga', 'terralith:birch_taiga'}, 0, 7),
    'grass': ({'minecraft:plains', 'minecraft:meadow', 'minecraft:sunflower_plains', 'terralith:valley_clearing', 'terralith:steppe',
               'terralith:shrubland', 'terralith:brushland', 'terralith:lush_valley', 'terralith:blooming_valley', 'terralith:hot_shrubland',
               'terralith:yosemite_lowlands', 'minecraft:savanna'}, 0, 5),
    'highland': ({'terralith:forested_highlands', 'terralith:temperate_highlands', 'terralith:alpine_highlands', 'terralith:cold_shrubland',
                  'terralith:alpine_grove'}, 3, 8),
    'rock': ({'terralith:rocky_mountains', 'minecraft:stony_peaks', 'minecraft:windswept_gravelly_hills', 'terralith:shield',
              'minecraft:windswept_hills', 'terralith:yosemite_cliffs'}, 5, 9),
    'snow_low': ({'minecraft:snowy_plains', 'terralith:wintry_lowlands', 'terralith:snowy_shield', 'terralith:ice_marsh'}, 0, 7),
    'snow_forest': ({'minecraft:snowy_taiga', 'terralith:wintry_forest', 'terralith:siberian_taiga', 'terralith:siberian_grove',
                     'terralith:snowy_cherry_grove', 'minecraft:grove'}, 0, 8),
    'snow_peak': ({'minecraft:snowy_slopes', 'minecraft:frozen_peaks', 'minecraft:jagged_peaks', 'terralith:glacial_chasm',
                   'minecraft:ice_spikes', 'terralith:snowy_badlands'}, 5, 9),
    'wet': ({'minecraft:swamp', 'terralith:orchid_swamp'}, 0, 4),
    'jungle': ({'minecraft:jungle', 'minecraft:sparse_jungle', 'minecraft:bamboo_jungle', 'terralith:rocky_jungle', 'terralith:cloud_forest',
                'terralith:amethyst_rainforest'}, 0, 6),
    'hot': ({'minecraft:desert', 'terralith:desert_canyon', 'terralith:desert_oasis', 'terralith:lush_desert', 'terralith:ancient_sands',
             'terralith:sandstone_valley', 'terralith:arid_highlands', 'minecraft:badlands', 'minecraft:wooded_badlands',
             'minecraft:eroded_badlands', 'terralith:red_oasis', 'terralith:bryce_canyon', 'terralith:white_cliffs'}, 0, 7),
}
_GROUP_OF = {b: g for g, (ids, _, _) in _SMOOTH_GROUPS.items() for b in ids}
_COLD_GROUPS = {'snow_low', 'snow_forest', 'snow_peak'}
# When consolidating, these win if they hold at least a quarter of the area: the plain, game-like member of the group
# (rainforest is 'jungle', mountains bare rock) over its showier variants.
_GROUP_PREFER = {'jungle': 'minecraft:jungle', 'rock': 'terralith:rocky_mountains'}

def biome_patches(lm, codes=None):
    """4-connected patches of one biome code on land (coast, water and towns excluded): list of tile lists."""
    codes = codes or lm.codes
    R, C = len(codes), len(codes[0])
    seen, out = set(), []
    for r in range(R):
        for c in range(C):
            k = codes[r][c]
            if (r, c) in seen or k in ('.', '~') or k.startswith('t:'):
                continue
            grp, st = [], [(r, c)]
            seen.add((r, c))
            while st:
                t = st.pop()
                grp.append(t)
                for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    u = (t[0] + dr, t[1] + dc)
                    if 0 <= u[0] < R and 0 <= u[1] < C and u not in seen and codes[u[0]][u[1]] == k:
                        seen.add(u)
                        st.append(u)
            out.append(grp)
    return out

def patch_stats(lm, codes=None, small=64):
    sizes = sorted(len(g) for g in biome_patches(lm, codes))
    return {'patches': len(sizes), 'median': statistics.median(sizes) if sizes else 0, 'largest': sizes[-1] if sizes else 0,
            'under_min': sum(1 for s in sizes if s < small), 'tiles_in_small': sum(s for s in sizes if s < small)}

def smooth_biomes(lm):
    """SMOOTHING on a built landmass (after BIOME_FIXES)."""
    names = {m['name'] for m, _ in lm.regions}
    if not names & set(SMOOTHING['regions']):
        return
    by_biome = {}
    for k, v in lm.B.items():
        if v[3] == 'surface' and v[1] not in REPLACED:
            by_biome.setdefault(v[1], k)
    bid = lambda k: REPLACED.get(lm.B[k][1], lm.B[k][1]) if k in lm.B else None
    group = lambda k: _GROUP_OF.get(bid(k), bid(k))
    R, C = lm.rows, lm.cols
    inside = lambda r, c: 0 <= r < R and 0 <= c < C
    N8 = [(dr, dc) for dr in (-1, 0, 1) for dc in (-1, 0, 1) if dr or dc]
    lvl = [[int(e) if e != '.' else 0 for e in row] for row in lm.elev]
    sa = lm.S ** 2   # patch areas (tiles) scale with the wilderness; windows and spacings with its length
    MINP, KEEPA, TINY = (max(9, int(round(SMOOTHING[k] * sa))) for k in ('min_patch', 'keep_area', 'tiny'))
    TINY = max(3, int(round(SMOOTHING['tiny'] * lm.S)))   # a speck is a speck at any scale: shrink it with the length, not the area
    PASSES = [max(1, int(round(rad * lm.S))) for rad in SMOOTHING['mode_passes']]
    fix_ok = getattr(lm, 'fix_protect', {})   # fixed tiles may only change among the biomes their fix allows
    locked = {t for t, ok in fix_ok.items() if len(ok) < 2}
    locked |= {(r, c) for r in range(R) for c in range(C) if lm.features[r][c] == 'T'}
    locked |= {(r, c) for r in range(R) for c in range(C) if lm.codes[r][c] in lm.B and lm.B[lm.codes[r][c]][4] == 'volcanic'}
    land = lambda r, c: inside(r, c) and lm.codes[r][c] in lm.B
    free = lambda r, c: land(r, c) and (r, c) not in locked
    # a fix that maps several biomes (e.g. the snowfield) allows its whole groups there (any snow biome in the snowfield)
    fix_ok = {t: ok | {b for o in ok for b in _SMOOTH_GROUPS.get(_GROUP_OF.get(o), (set(),))[0]} if len(ok) > 1 else ok
              for t, ok in fix_ok.items()}
    places = []   # audited places that were already right: (label, tiles)
    for m, xoff in lm.regions:
        for region, label, shape in SMOOTHING.get('protect', []):
            if region != m['name']:
                continue
            seed = lm.seed + sum(map(ord, label))
            places.append((label, [(r, c) for r in range(R) for c in range(C) if land(r, c) and (r, c) not in fix_ok
                                   and in_fix_area(lm, r, c, xoff, shape, seed)]))
            for r in range(R):
                for c in range(C):
                    if land(r, c) and (r, c) not in fix_ok and in_fix_area(lm, r, c, xoff, shape, seed):
                        b = bid(lm.codes[r][c])
                        fix_ok[(r, c)] = _SMOOTH_GROUPS[_GROUP_OF[b]][0] if b in _GROUP_OF else {b}
                        if len(fix_ok[(r, c)]) < 2:
                            locked.add((r, c))
    for r in range(R):   # landmark and cave tiles may only change within their biome's group (swamp spot in a marsh…)
        for c in range(C):
            if lm.features[r][c] in ('L', 'E', 'C') and (r, c) not in fix_ok and lm.codes[r][c] in lm.B:
                b = bid(lm.codes[r][c])
                fix_ok[(r, c)] = _SMOOTH_GROUPS[_GROUP_OF[b]][0] if b in _GROUP_OF else {b}
                if len(fix_ok[(r, c)]) < 2:
                    locked.add((r, c))
    def allowed(k, r, c, strict=True):
        g = _SMOOTH_GROUPS.get(group(k))
        return lm.B[k][4] != 'volcanic' and (not strict or g is None or g[1] <= lvl[r][c] <= g[2])             and ((r, c) not in fix_ok or bid(k) in fix_ok[(r, c)])
    before = patch_stats(lm, small=MINP)
    stats = Counter()
    def census():
        tiles, patches = Counter(), Counter()
        for p in biome_patches(lm):
            b = bid(lm.codes[p[0][0]][p[0][1]])
            tiles[b] += len(p)
            patches[b] += 1
        return tiles, patches
    orig_codes = [row[:] for row in lm.codes]
    census_before = census()

    # 1. elevation bands
    for r in range(R):
        for c in range(C):
            if not free(r, c):
                continue
            b, l = bid(lm.codes[r][c]), lvl[r][c]
            if b not in SMOOTHING['upland'] or l < 6:
                continue
            if l >= 8:
                cold = sum(1 for dr, dc in N8 if land(r + dr, c + dc) and group(lm.codes[r + dr][c + dc]) in _COLD_GROUPS)
                new = SMOOTHING['alpine']['cold' if cold >= 3 else 'warm']
            else:
                new = SMOOTHING['upland'][b]
            if not allowed(by_biome[new], r, c) and (r, c) in fix_ok:
                continue
            lm.codes[r][c] = by_biome[new]
            stats['elevation band'] += 1

    # 2. consolidate near-duplicates. An audited place does it on its own, by its own dominant biome (Ilex Forest stays
    #    dark forest, Mt. Moon rocky mountain, Fortree jungle) and is then left out of the regional steps 2-3.
    place_tiles = {t for _, ts in places for t in ts}
    def prefer(g, members):   # members: Counter of codes (two codes can be one biome, e.g. tropical jungle → jungle)
        by_id = Counter()
        for k, n in members.items():
            by_id[bid(k)] += n
        want = _GROUP_PREFER.get(g)
        if want in by_id and by_id[want] * 4 >= sum(by_id.values()):
            return by_biome[want]
        return by_biome.get(by_id.most_common(1)[0][0], members.most_common(1)[0][0])
    for label, ts in places:
        for g in {group(lm.codes[r][c]) for r, c in ts} & set(_SMOOTH_GROUPS):
            mine = [t for t in ts if group(lm.codes[t[0]][t[1]]) == g]
            dom = prefer(g, Counter(lm.codes[r][c] for r, c in mine))
            for r, c in mine:
                if lm.codes[r][c] != dom and free(r, c) and allowed(dom, r, c):
                    lm.codes[r][c] = dom
                    stats['near-duplicates consolidated'] += 1
    seen = set(place_tiles)
    for r0 in range(R):
        for c0 in range(C):
            if (r0, c0) in seen or not land(r0, c0) or group(lm.codes[r0][c0]) not in _SMOOTH_GROUPS:
                continue
            g = group(lm.codes[r0][c0])
            area, st = [], [(r0, c0)]
            seen.add((r0, c0))
            while st:
                t = st.pop()
                area.append(t)
                for dr, dc in N8:
                    u = (t[0] + dr, t[1] + dc)
                    if u not in seen and land(*u) and group(lm.codes[u[0]][u[1]]) == g:
                        seen.add(u)
                        st.append(u)
            members = Counter(lm.codes[r][c] for r, c in area)
            if len(members) < 2:
                continue
            dom = prefer(g, members)
            area_set = set(area)
            masked = [[lm.codes[r][c] if (r, c) in area_set else '.' for c in range(C)] for r in range(R)]
            for p in biome_patches(lm, masked):
                k = lm.codes[p[0][0]][p[0][1]]
                if k == dom or len(p) >= KEEPA:
                    continue
                for r, c in p:
                    if free(r, c) and allowed(dom, r, c) and (r, c) not in place_tiles:
                        lm.codes[r][c] = dom
                        stats['near-duplicates consolidated'] += 1

    # 3. majority filter
    for rad in PASSES:
        snap = [row[:] for row in lm.codes]
        for r in range(R):
            for c in range(C):
                if not free(r, c) or (r, c) in place_tiles:
                    continue
                votes = Counter(snap[rr][cc] for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1)
                                if inside(rr, cc) and snap[rr][cc] in lm.B)
                cur = snap[r][c]
                best = next((k for k, n in votes.most_common() if allowed(k, r, c)), cur)
                if best != cur and votes[best] > votes[cur]:
                    lm.codes[r][c] = best
                    stats['majority filter'] += 1

    # 4. merge small patches, remove slivers, merge again
    def merge_small():
        for _ in range(10):
            merged = 0
            for p in sorted(biome_patches(lm), key=len):
                if len(p) >= MINP or any(not free(*t) for t in p) or (len(p) >= 9 and any(t in place_tiles for t in p)):
                    continue
                k = lm.codes[p[0][0]][p[0][1]]
                border = Counter()
                for r, c in p:
                    for dr, dc in N8:
                        u = (r + dr, c + dc)
                        if land(*u) and lm.codes[u[0]][u[1]] != k:
                            border[lm.codes[u[0]][u[1]]] += 1
                # a neighbour the elevation suits; failing that any neighbour (a lone tile is worse than a near miss)
                for into, _n in border.most_common() + [(k2, 0) for k2, _ in border.most_common()]:
                    if all(allowed(into, r, c, strict=_n > 0) for r, c in p):
                        for r, c in p:
                            lm.codes[r][c] = into
                        merged += len(p)
                        break
            stats['small patches merged'] += merged
            if not merged:
                break
    merge_small()
    snap = [row[:] for row in lm.codes]
    for r in range(R):
        for c in range(C):
            if not free(r, c):
                continue
            votes = Counter(snap[r + dr][c + dc] for dr, dc in N8 if land(r + dr, c + dc))
            if votes[snap[r][c]] <= 2:
                best = next((k for k, n in votes.most_common() if allowed(k, r, c)), None)
                if best and best != snap[r][c]:
                    lm.codes[r][c] = best
                    stats['slivers'] += 1
    merge_small()

    # 5. continuous transition bands only where biomes clash
    snap = [row[:] for row in lm.codes]
    for r in range(R):
        for c in range(C):
            if not free(r, c):
                continue
            g = group(snap[r][c])
            ng = {group(snap[r + dr][c + dc]) for dr, dc in N8 if land(r + dr, c + dc)}
            new = None
            if g in ('hot', 'jungle') and ng & _COLD_GROUPS:
                new = 'terralith:cold_shrubland'
            elif g == 'wet' and 'snow_peak' in ng:
                new = 'minecraft:taiga'
            if new and allowed(by_biome[new], r, c):
                lm.codes[r][c] = by_biome[new]
                stats['clash band'] += 1
    # 6. keep every biome: one that vanished, shrank by more than half or lost its last 8x8 area is regrown as one
    #    coherent area at its densest original spot (where the atlas put most of it), taking free tiles nearest first
    #    (same group before others), never tiles of an area already regrown
    # Every biome's share: half its original tiles (at least one minimum patch); specks keep their size. Regrowth never
    # takes a tile from a biome that would drop below its own share, so rare biomes grow out of the big ones' surplus.
    targets = {b: (n0 if n0 < TINY else max(MINP, n0 // 2 + 1)) for b, n0 in census_before[0].items()}
    cur = Counter(bid(lm.codes[r][c]) for r in range(R) for c in range(C) if land(r, c))
    regrown = set()
    for b, n0 in sorted(census_before[0].items(), key=lambda t: t[1]):   # rarest first
        k = by_biome.get(b)
        if not k:
            continue
        target = targets[b]
        now = [p for p in biome_patches(lm) if bid(lm.codes[p[0][0]][p[0][1]]) == b]
        if sum(map(len, now)) >= target and max(map(len, now), default=0) >= min(target, MINP):
            continue
        orig = [(r, c) for r in range(R) for c in range(C) if orig_codes[r][c] in lm.B and bid(orig_codes[r][c]) == b]
        cands = [t for t in orig if free(*t) and t not in regrown and allowed(k, *t)]
        oset = set(orig)
        have = {t for p in now for t in p}
        g = group(k)
        density = lambda t: sum(1 for dr in range(-4, 5) for dc in range(-4, 5) if (t[0] + dr, t[1] + dc) in oset)
        seeds = []
        for t in sorted((t for t in cands if free(*t) and t not in regrown and t not in place_tiles), key=density, reverse=True):
            if all(max(abs(t[0] - s0[0]), abs(t[1] - s0[1])) >= max(3, 6 * lm.S) for s0 in seeds):
                seeds.append(t)
            if len(seeds) >= 4:
                break
        # no room left where the atlas had it: the nearest free spots that suit it (elevation, fixes) instead
        home = max(orig, key=density)
        W = int(round(24 * lm.S))
        near = sorted((t for t in ((r, c) for r in range(max(0, home[0] - W), min(R, home[0] + W + 1))
                                   for c in range(max(0, home[1] - W), min(C, home[1] + W + 1)))
                       if free(*t) and t not in regrown and t not in place_tiles and allowed(k, *t)),
                      key=lambda t: (t[0] - home[0]) ** 2 + (t[1] - home[1]) ** 2)
        for t in near:
            if len(seeds) >= 16:
                break
            if all(max(abs(t[0] - s0[0]), abs(t[1] - s0[1])) >= max(3, 5 * lm.S) for s0 in seeds):
                seeds.append(t)
        # densest original spot first; more spots (each a coherent area) until the biome has its share again
        taken, fallback = set(), set()
        for seed in seeds:
            if seed in taken:
                continue
            base = len(have | taken)
            heap, seen_t, area, added, lost = [(0.0, seed)], {seed}, set(), 0, Counter()
            while heap and base + added < target and len(area) < target:
                _, t = heapq.heappop(heap)
                x = bid(lm.codes[t[0]][t[1]])
                if x != b and cur[x] - lost[x] - 1 < targets.get(x, 0):
                    continue   # that biome can't spare the tile
                area.add(t)
                if x != b:
                    lost[x] += 1
                added += t not in have and t not in taken
                for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):   # edge-connected, so the area is one patch
                    u = (t[0] + dr, t[1] + dc)
                    if u in seen_t or not free(*u) or u in regrown or u in taken or u in place_tiles or not allowed(k, *u):
                        continue
                    seen_t.add(u)
                    d = math.hypot(u[0] - seed[0], u[1] - seed[1])
                    wob = 0.45 + 1.1 * value_noise(u[0] / 4.0, u[1] / 4.0, lm.seed + 41 + len(regrown) % 97)   # lobed, not round
                    heapq.heappush(heap, (d * wob + (0 if group(lm.codes[u[0]][u[1]]) == g else 2.5), u))
            if len(area) >= min(target, MINP) or (taken and len(area) >= TINY):
                taken |= area
            elif len(area) > len(fallback):
                fallback = area
            if taken and len(have | taken) >= target:
                break
        best = taken or fallback
        for r, c in best:
            if lm.codes[r][c] != k:
                cur[bid(lm.codes[r][c])] -= 1
                cur[b] += 1
                lm.codes[r][c] = k
                stats['regrown to keep every biome'] += 1
        regrown |= best | have
    # tidy the fragments regrowing cut off: a small patch merges away only if its biome keeps its share and its largest area
    for _ in range(6):
        merged = 0
        groups_now = biome_patches(lm)
        total, largest = Counter(), {}
        for p in groups_now:
            b = bid(lm.codes[p[0][0]][p[0][1]])
            total[b] += len(p)
            largest[b] = max(largest.get(b, 0), len(p))
        for p in sorted(groups_now, key=len):
            k = lm.codes[p[0][0]][p[0][1]]
            b = bid(k)
            if len(p) >= MINP or any(t in locked or not land(*t) for t in p) or (len(p) >= 9 and any(t in place_tiles for t in p)):
                continue
            if len(p) == largest.get(b) or total[b] - len(p) < targets.get(b, 0):
                continue
            border = Counter(lm.codes[r + dr][c + dc] for r, c in p for dr, dc in N8
                             if land(r + dr, c + dc) and lm.codes[r + dr][c + dc] != k)
            for into, _n in border.most_common() + [(k2, 0) for k2, _ in border.most_common()]:
                if all(allowed(into, r, c, strict=_n > 0) for r, c in p):
                    for r, c in p:
                        lm.codes[r][c] = into
                    total[b] -= len(p)
                    merged += len(p)
                    break
        stats['small patches merged'] += merged
        if not merged:
            break
    census_after = census()
    lm.smoothing_table = (census_before, census_after)
    after = patch_stats(lm, small=MINP)
    lm.smoothing_stats = (before, after)
    fmt = lambda s: f"{s['patches']} patches, median {s['median']} tiles, largest {s['largest']}, {s['under_min']} under the {MINP}-tile minimum patch"
    lm.report['notes'].append(f'{lm.name}: biome smoothing (SMOOTHING): ' + ', '.join(f'{k} {v} tiles' for k, v in stats.items())
                              + f'. Before: {fmt(before)}; after: {fmt(after)}.')

# Cold and high-mountain biomes belong high up: below their elevation band (the lowered ground counts) they take the
# lowland biome of their neighbours. Where the games are snowy down low (BIOME_FIXES snow areas: Snowpoint, Routes
# 216-217, Ice Path, Icirrus, Seafoam) they become lowland snow instead (snowy taiga for groves, snowy plains otherwise).
HIGH_BIOMES = {   # biome -> lowest elevation level it may sit at
    'minecraft:jagged_peaks': 7, 'minecraft:frozen_peaks': 7, 'minecraft:stony_peaks': 6, 'minecraft:snowy_slopes': 6,
    'terralith:glacial_chasm': 6, 'terralith:frozen_cliffs': 6, 'minecraft:grove': 5, 'terralith:alpine_grove': 5,
    'terralith:alpine_highlands': 4, 'terralith:rocky_mountains': 5,
}
_LOW_SNOW = {'minecraft:grove': 'minecraft:snowy_taiga', 'terralith:alpine_grove': 'minecraft:snowy_taiga'}

def apply_altitude_rule(lm):
    by_biome = {}
    for k, v in lm.B.items():
        if v[3] == 'surface' and v[1] not in REPLACED:
            by_biome.setdefault(v[1], k)
    bid = lambda k: REPLACED.get(lm.B[k][1], lm.B[k][1]) if k in lm.B else None
    fixed = getattr(lm, 'fix_protect', {})
    low_ok = getattr(lm, 'fix_low', set())   # BIOME_FIXES 'allow_low': named low spots keep their rock or ice (G2)
    cold_ids = {'minecraft:snowy_plains', 'minecraft:snowy_taiga', 'terralith:wintry_forest', 'terralith:wintry_lowlands',
                'terralith:snowy_shield', 'terralith:siberian_taiga', 'terralith:siberian_grove', 'terralith:ice_marsh', 'minecraft:ice_spikes',
                'terralith:snowy_cherry_grove'}
    snap = [row[:] for row in lm.codes]
    changed = Counter()
    for r in range(lm.rows):
        for c in range(lm.cols):
            k = snap[r][c]
            b = bid(k)
            if b not in HIGH_BIOMES or lm.elev[r][c] == '.' or int(lm.elev[r][c]) >= HIGH_BIOMES[b] or (r, c) in low_ok:
                continue
            ok = fixed.get((r, c))
            snowy_place = ok and any(x in cold_ids or x in HIGH_BIOMES and 'snow' in x or 'frozen' in str(x) for x in ok)
            if snowy_place:
                new = _LOW_SNOW.get(b, 'minecraft:snowy_plains')
            else:
                near = Counter(snap[a][d] for a in range(r - 2, r + 3) for d in range(c - 2, c + 3)
                               if 0 <= a < lm.rows and 0 <= d < lm.cols and snap[a][d] in lm.B and bid(snap[a][d]) not in HIGH_BIOMES)
                cold = sum(n for kk, n in near.items() if bid(kk) in cold_ids)
                if near:
                    new = bid(near.most_common(1)[0][0])
                else:
                    new = 'minecraft:snowy_taiga' if b in ('minecraft:grove', 'terralith:alpine_grove') or cold else 'minecraft:plains'
            if new not in by_biome:
                continue
            lm.codes[r][c] = by_biome[new]
            changed[(b, new)] += 1
            lm.altitude_changes = getattr(lm, 'altitude_changes', []) + [(r, c, b, new)]
    n = sum(changed.values())
    lm.report['notes'].append(f'{lm.name}: altitude rule (HIGH_BIOMES): {n} tiles of cold/high-mountain biome below its band changed'
                              + (': ' + ', '.join(f"{o.split(':')[-1]} → {w.split(':')[-1]} {cnt}" for (o, w), cnt in changed.most_common()) if n else '') + '.')

def ensure_surf_water(lm):
    """Water routes (W tiles) must be water in the world. At small scales a Surf strait can shrink to a one-tile channel
    between high ground, which the terrain's smooth heights then fill in. Each W tile gets open water on its four sides
    (never over a town, road, landmark or cave tile) and the land along it slopes down: level 1 next to the water, 3 one
    tile further (only ever lowered), so the channel stays open."""
    R, C = lm.rows, lm.cols
    inside = lambda r, c: 0 <= r < R and 0 <= c < C
    surf = [(r, c) for r in range(R) for c in range(C) if lm.features[r][c] == 'W']
    widened = 0
    for r, c in surf:
        for a, b in ((r, c), (r + 1, c), (r - 1, c), (r, c + 1), (r, c - 1)):
            if inside(a, b) and lm.codes[a][b] != '.' and lm.features[a][b] == '.':
                lm.codes[a][b], lm.elev[a][b], lm.elevY[a][b] = '.', '.', None
                widened += 1
    water = {(r, c) for r, c in surf} | {(a, b) for r, c in surf for a, b in ((r + 1, c), (r - 1, c), (r, c + 1), (r, c - 1))
                                          if inside(a, b) and lm.codes[a][b] == '.'}
    lowered = 0
    for (r, c) in water:
        for a in range(r - 2, r + 3):
            for b in range(c - 2, c + 3):
                if not inside(a, b) or lm.elev[a][b] == '.' or lm.features[a][b] == 'T':
                    continue
                cap = 1 if max(abs(a - r), abs(b - c)) == 1 else 3
                if int(lm.elev[a][b]) > cap:
                    lm.elev[a][b] = str(cap)
                    lm.elevY[a][b] = level_mid_y(cap)
                    lowered += 1
    if widened or lowered:
        lm.report['notes'].append(f'{lm.name}: Surf routes kept open: {widened} tiles turned to water beside {len(surf)} W tiles, '
                                  f'{lowered} shore tiles lowered (ensure_surf_water).')

def fit_river_levels(lm):
    """A river's water never sits above the land it runs through: each point at most 1 block under the bottom of its
    tile's final elevation band (after lowering, wetlands, towns and ports), and never rising toward the mouth.
    (Cobble Regions fits the levels to the real ground again in game.)"""
    fixed = worst = trimmed = 0
    for rv in lm.rivers:
        pts = rv['points']   # source -> mouth; nothing beyond the first point out at sea
        for i, p in enumerate(pts):
            r, c = int(round(p[0])) - 1, int(round(p[1])) - 1
            if 0 <= r < lm.rows and 0 <= c < lm.cols and lm.codes[r][c] == '.' and i >= 1:
                trimmed += len(pts) - i - 1
                del pts[i + 1:]
                break
        prev = None
        for p in rv['points']:
            r, c = int(round(p[0])) - 1, int(round(p[1])) - 1
            if 0 <= r < lm.rows and 0 <= c < lm.cols and lm.elev[r][c] != '.':
                lvl = int(lm.elev[r][c])
                cap = max(SEA_Y - 1, (LEVEL_Y[lvl - 1] if lvl > 0 else SEA_Y) - 1)
                if p[2] > cap:
                    worst = max(worst, p[2] - cap)
                    p[2] = round(cap, 1)
                    fixed += 1
            if prev is not None and p[2] > prev:
                p[2] = prev
            prev = p[2]
    if fixed:
        lm.report['notes'].append(f'{lm.name}: {fixed} river points lowered to their ground (at most {worst:.0f} blocks).')
    if trimmed:
        lm.report['notes'].append(f'{lm.name}: {trimmed} river points out at sea past a mouth dropped.')

def in_fix_area(lm, r, c, xoff, shape, seed):
    """Is tile (r, c) inside a fix area (atlas units of its region)? The test point is jittered by two octaves of smooth
    noise, so area edges wander instead of following tile lines."""
    x, y = (c - lm.M + 0.5) / lm.tpu - xoff, (r - lm.M + 0.5) / lm.tpu
    x += (value_noise(x * 3.0, y * 3.0, seed) - 0.5) * 0.24 + (value_noise(x * 9.0, y * 9.0, seed + 5) - 0.5) * 0.08
    y += (value_noise(x * 3.0, y * 3.0, seed + 1) - 0.5) * 0.24 + (value_noise(x * 9.0, y * 9.0, seed + 6) - 0.5) * 0.08
    if shape[0] == 'ellipse':
        _, cx, cy, rx, ry = shape
        return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1
    return point_in_poly(x, y, shape[1])

# Wetlands lowered to just above sea level (elevation level 0, about Y 63-66) so the swamps hold water, as the games'
# marshes do. Each: (region, label, shape, options). The area (same units and jittered edges as BIOME_FIXES) drops to
# 'level'; the land around it steps down one level per tile ('ring' tiles at most), so there are no cliffs; tiles of
# 'keep_biomes' (mountains) and elevated lakes with two tiles round them keep their height. Town tiles go to level 1 so
# the town stays dry. 'pools': (count, min radius, max radius) round Cobble Regions lakes a couple of blocks below the ground,
# kept off roads and towns, for open water among the reeds. 'keep_min_level': ground at or above this level keeps its
# height too; 'max_step': levels per tile allowed against ground that keeps its height (default 1); 'rim': raise the ring
# round the area to this level (never lower), a crater wall. Applied before the places, so rivers and lakes follow.
ELEVATION_FIXES = [
    # Great Marsh: north of Pastoria and the lowland the atlas has south of it, draining to the sea; Lake Valor (Y 94) keeps
    # its height. Route 212 west of it stays on the plateau and ramps down.
    ('Sinnoh', 'Great Marsh wetland', ('poly', [(5.35, 7.6), (5.8, 7.45), (6.35, 7.48), (6.65, 7.65), (6.75, 8.0), (6.95, 8.35), (7.3, 8.8), (7.65, 8.95),
                                                (7.7, 9.4), (7.05, 9.5), (6.4, 9.6), (5.7, 9.5), (5.4, 8.9), (5.3, 8.3)]),
     {'level': 0, 'ring': 4, 'pools': (9, 28, 56)}),
    # Icirrus City and Route 8: the flooded marsh east of the city; Twist Mountain to the south keeps its height.
    # (C1: at 6 tiles per unit Twist Mountain's foot is only 3-5 tiles south; with one level per tile the marsh could not
    # get below level 2-5 there, so no pool was placed. Mountains (level 6+) keep their height, and the marsh may drop two
    # levels per tile at their foot.)
    ('Unova', 'Icirrus wetland', ('poly', [(2.85, 2.15), (4.45, 2.15), (4.5, 3.0), (2.85, 3.0)]),
     {'level': 0, 'ring': 4, 'keep_biomes': ['terralith:rocky_mountains'], 'keep_min_level': 6, 'max_step': 2, 'pools': (5, 20, 40)}),
    # Giant Chasm: a crater with a forest floor (D9): the floor lowered to level 2 inside a rim of level 5.
    ('Unova', 'Giant Chasm crater', ('ellipse', 8.94, 2.14, 0.3, 0.27), {'level': 2, 'ring': 1, 'rim': 5, 'max_step': 3, 'keep_min_level': 7}),
    # Rusturf Tunnel: the rock ridge it cuts through just west of Verdanturf, joining the high ground to its north. The
    # atlas left the tunnel under level 2-4 ground. ('raise': ground is only raised, and towns keep their height.)
    # Waiting for the maintainer's OK on the render (views/map-fidelity/rusturf_ridge_preview.png); uncomment to apply.
    # ('Hoenn', 'Rusturf ridge', ('ellipse', 1.92, 3.2, 0.16, 0.25), {'level': 5, 'ring': 2, 'raise': True}),
]

# Land the atlas frame cut off, added back on a landmass's grid (after build_grids, before the elevation fixes), e.g.
# where a lake sat right at the frame edge and became a bowl beside the ocean. Each: (region, label, shape in the
# region's atlas units (may reach past the frame), biome id, options). New tiles take the elevation level of the nearest
# original land, stepping down one level per tile toward the new coast so the shore has no cliff. 'level': instead rise
# to that level one level per tile from the coast ('step' levels per tile: 2-3 for a peak), and raise (never lower) the
# land already inside the shape to match. 'min_tpu': only at this many tiles per unit or more (6 = the normal scale): an
# islet that would crowd the small seas of the test scale (and push sea structures off their spots) is left out there.
# Extension tiles are their own place: island searches for other sites (small_island, near_town) never claim them.
LAND_EXTENSIONS = [
    # Lake of Rage (north of Mahogany via Route 43): in the games it sits inland, wooded hills round it. The atlas frame
    # ended just north of its shore; add ~200 blocks of forested land north of it before the coast.
    ('Johto', 'Lake of Rage north woods', ('poly', [(3.7, 0.35), (3.8, -0.2), (4.2, -0.62), (5.0, -0.68), (5.8, -0.62), (6.2, -0.2), (6.2, 0.35)]),
     'minecraft:forest', {'level': 5}),
    # Seafoam Islands: twin icy islets on Route 20 between Fuchsia and Cinnabar, over the Seafoam cavern (A1, C3).
    ('Kanto', 'Seafoam Islands west', ('ellipse', 2.4, 6.58, 0.38, 0.33), 'minecraft:ice_spikes', {'level': 4, 'step': 2}),
    ('Kanto', 'Seafoam Islands east', ('ellipse', 3.12, 6.64, 0.38, 0.33), 'minecraft:ice_spikes', {'level': 4, 'step': 2}),
    # The mushroom islet in Kanto's southern sea (B11), clear of Mt. Ember and Birth Island.
    ('Kanto', 'Mushroom isle', ('ellipse', 2.4, 7.95, 0.42, 0.37), 'minecraft:mushroom_fields', {'level': 2}),
    # Mt. Pyre: a tall misty mountain on its island (C2), peaking at about Y 180 within three tiles of the shore.
    # (Mt. Pyre and the Ever Grande cliffs are fitted to the islands of Hoenn's coast redraw, K-10 2026-12-06.)
    ('Hoenn', 'Mt. Pyre', ('ellipse', 4.67, 4.5, 0.6, 0.6), 'minecraft:forest', {'level': 7, 'step': 3}),
    # Ever Grande: the island's east half rises in cliffs (D7), away from the town and the League.
    ('Hoenn', 'Ever Grande cliffs', ('ellipse', 11.37, 5.52, 0.24, 0.2), 'terralith:lush_valley', {'level': 4, 'step': 2, 'min_tpu': 6}),
    # Mirage Island on Route 130, west of Pacifidlog: a low islet for the mirage isles biome.
    ('Hoenn', 'Mirage Island', ('ellipse', 5.7, 6.1, 0.45, 0.4), 'terralith:mirage_isles', {'level': 2, 'min_tpu': 6}),
    # Iron Island: a rocky mine island off Canalave (A5, C3).
    # (Iron Island and Fullmoon Island are sized to the islets of Sinnoh's coast redraw, K-10 2026-12-05; Iron Island keeps
    # two tiles more on its west side so the mine's entrance passage surfaces outside the cavern, where the boat lands.)
    ('Sinnoh', 'Iron Island', ('ellipse', 1.1, 4.26, 0.3, 0.16), 'minecraft:windswept_gravelly_hills', {'level': 4, 'step': 2, 'min_tpu': 6}),
    # Fullmoon Island off Canalave (Cresselia; B8), beside the pack's own fullmoon_island structure.
    ('Sinnoh', 'Fullmoon Island', ('ellipse', 1.1, 0.14, 0.34, 0.1), 'terralith:moonlight_grove', {'level': 3, 'min_tpu': 6}),
]
# Named lakes and per-lake options: (region, (x, y) atlas units near the lake centre, name, options). 'rimQuantile' sets
# which share of the ground round the shore the water sits under (default 0.2, the low ground): 0.5 raises a lake whose
# rim is low on one side only, so the high side doesn't become a steep bank.
LAKE_TWEAKS = [
    ('Johto', (4.8, 0.55), 'Lake of Rage', {'rimQuantile': 0.5}),
]

def apply_land_extensions(lm):
    for m, xoff in lm.regions:
        for region, label, shape, biome, opt in LAND_EXTENSIONS:
            if region != m['name'] or lm.tpu < opt.get('min_tpu', 0):   # 'min_tpu': only on grids this fine (crowded test seas)
                continue
            key = next((k for k, v in lm.B.items() if v[1] == biome), None)
            if key is None:
                lm.report['warnings'].append(f'{region}: land extension {label}: biome {biome} not in the atlas legend; skipped.')
                continue
            seed = lm.seed + sum(map(ord, label))
            inside = [(r, c) for r in range(1, lm.rows - 1) for c in range(1, lm.cols - 1) if in_fix_area(lm, r, c, xoff, shape, seed)]
            new = [t for t in inside if lm.codes[t[0]][t[1]] == '.']
            raise_to = opt.get('level')
            step = opt.get('step', 1)   # levels gained per tile from the coast: 2-3 make a peak (Mt. Pyre, Seafoam)
            if not new:
                continue
            newset = set(new)
            land = lambda r, c: lm.codes[r][c] not in ('.', None) and (r, c) not in newset
            def nearest_level(r, c):
                for rad in range(1, 20):
                    for rr in range(r - rad, r + rad + 1):
                        for cc in range(c - rad, c + rad + 1):
                            if max(abs(rr - r), abs(cc - c)) == rad and 0 <= rr < lm.rows and 0 <= cc < lm.cols and land(rr, cc) and lm.elev[rr][cc] != '.':
                                return int(lm.elev[rr][cc])
                return 2
            # distance (tiles) from the sea after adding the land
            dist = {}
            frontier = [t for t in new if any(lm.codes[t[0] + dr][t[1] + dc] == '.' and (t[0] + dr, t[1] + dc) not in newset
                                               for dr in (-1, 0, 1) for dc in (-1, 0, 1))]
            for t in frontier: dist[t] = 1
            d = 1
            while frontier:
                d += 1; nxt = []
                for r, c in frontier:
                    for dr in (-1, 0, 1):
                        for dc in (-1, 0, 1):
                            t = (r + dr, c + dc)
                            if t in newset and t not in dist:
                                dist[t] = d; nxt.append(t)
                frontier = nxt
            if raise_to:   # distance from the sea for the old land inside too (BFS over all land)
                frontier = [t for t in dist if dist[t] == 1]
                seen = dict(dist)
                d = 1
                while frontier:
                    d += 1; nxt = []
                    for r, c in frontier:
                        for dr in (-1, 0, 1):
                            for dc in (-1, 0, 1):
                                t = (r + dr, c + dc)
                                if t not in seen and 0 <= t[0] < lm.rows and 0 <= t[1] < lm.cols and lm.codes[t[0]][t[1]] not in ('.', None):
                                    seen[t] = d; nxt.append(t)
                    frontier = nxt
                raised = 0
                town_cells = {t for nm, plan in getattr(lm, 'town_plan', {}).items() for t in plan[3]}
                for r, c in inside:
                    if (r, c) in newset or lm.elev[r][c] == '.' or (r, c) not in seen or (r, c) in town_cells:
                        continue
                    want = min(raise_to, seen[(r, c)] * step)
                    if want > int(lm.elev[r][c]):
                        lm.elev[r][c] = str(want); lm.elevY[r][c] = max(lm.elevY[r][c] or 0, level_mid_y(want)); raised += 1
                lm.report['notes'].append(f'{region}: land extension {label}: {raised} tiles raised to meet it.')
            lm.ext_tiles = getattr(lm, 'ext_tiles', set()) | newset   # purpose-built land: no other site claims it
            for r, c in new:
                lv = max(1, min(raise_to, dist.get((r, c), 9) * step)) if raise_to else max(1, min(nearest_level(r, c), dist.get((r, c), 9)))
                lm.codes[r][c] = key
                lm.elev[r][c] = str(lv)
                lm.elevY[r][c] = level_mid_y(lv)
            lm.report['notes'].append(f'{region}: land extension {label}: {len(new)} tiles of {biome} added (LAND_EXTENSIONS).')

# Cave biomes under game caves (D11): (region, label, at, biome, options). at: ('cavern', name prefix) covers that
# cavern's cells plus 'ring' tiles (default 1); ('point', x, y, radius) in the region's atlas units. Cobble Regions uses the
# biome only deep underground (12+ blocks under the shaped ground, CobbleRegionsState.deepUnderground) and between 'minY' and
# 'maxY' (default -64 / 30; the deep dark stays below Y 0, so no sculk reaches a valley floor or cave mouth), so
# the surface keeps its own biome; ids missing from the world are skipped with a log line. Ice caves have no biome in
# the pack (Terralith's frostfire caves are replaced), so the Ice Path and Seafoam keep their natural caves.
CAVE_BIOMES = [
    # Turnback Cave, the gate to the Distortion World under Mt. Coronet: the deep dark (sculk, the warden's home).
    ('Sinnoh', 'Turnback Cave', ('cavern', 'Turnback Cave'), 'minecraft:deep_dark', {'ring': 2, 'maxY': 0}),
    # Fiery Path / Mt. Chimney's depths: hot sulfur caves (VanillaBackport).
    ('Hoenn', 'Fiery Path', ('cavern', 'Fiery Path'), 'minecraft:sulfur_caves', {'ring': 1}),
    # Under Route 119's rainforest: lush caves.
    ('Hoenn', 'Route 119 lush caves', ('point', 5.65, 2.85, 0.45), 'minecraft:lush_caves', {}),
    # Mt. Moon and Mt. Mortar: dripstone caves.
    ('Kanto', 'Mt. Moon dripstone', ('point', 2.75, 1.45, 0.4), 'minecraft:dripstone_caves', {}),
    ('Johto', 'Mt. Mortar dripstone', ('cavern', 'Mt. Mortar'), 'minecraft:dripstone_caves', {'ring': 1}),
    # Chargestone Cave (Route 6): a crystal cave; dripstone stands in for its glowing stones.
    ('Unova', 'Chargestone dripstone', ('point', 4.6, 2.2, 0.35), 'minecraft:dripstone_caves', {}),
]

def cave_biome_areas(lm):
    """CAVE_BIOMES as world circles {label, biome, x, z, radius, minY, maxY} (after the landmass's origin is set)."""
    out = []
    for m, xoff in lm.regions:
        for region, label, at, biome, opt in CAVE_BIOMES:
            if region != m['name']:
                continue
            if at[0] == 'cavern':
                cv = next((cv for cv in lm.caverns if cv['name'].startswith(at[1])), None)
                if cv is None:
                    lm.report['warnings'].append(f'{region}: cave biome {label}: no cavern named {at[1]}; skipped (CAVE_BIOMES).')
                    continue
                cells = [(r - 1, c - 1) for r, c in cv['cells']]
                mr, mc = sum(r for r, _ in cells) / len(cells), sum(c for _, c in cells) / len(cells)
                rad = (max(math.hypot(r - mr, c - mc) for r, c in cells) + 0.7 + opt.get('ring', 1)) * TILE
            else:
                _, x, y, ru = at
                mr, mc = y * lm.tpu + lm.M - 0.5, (x + xoff) * lm.tpu + lm.M - 0.5
                rad = ru * lm.tpu * TILE
            out.append({'label': label, 'biome': biome, 'x': int(round(lm.originX + (mc + 0.5) * TILE)),
                        'z': int(round(lm.originZ + (mr + 0.5) * TILE)), 'radius': int(round(rad)), 'minY': opt.get('minY', -64), 'maxY': opt.get('maxY', 30)})
            lm.report['notes'].append(f'{region}: cave biome {label}: {biome} under a {int(round(rad))}-block circle (CAVE_BIOMES).')
    return out

# Structures that fail their own placement checks when Cobble Regions places them (Cobblemon 1.8.4: the dais and henge ruins
# never place, not even with /place structure), each with stand-ins tried in order after it.
# Vanilla stand-ins for biomes from optional sources (Terralith, Vanilla Backport, other biome mods). Cobble Regions
# resolves them at world load: a biome the world can't produce uses the first stand-in it can (world/BiomeFallbacks).
# Every non-vanilla biome the map uses needs an entry here (the converter warns otherwise).
BIOME_FALLBACKS = {
    'minecraft:pale_garden': ['minecraft:dark_forest'],          # Vanilla Backport
    'minecraft:sulfur_caves': ['minecraft:dripstone_caves'],
    'minecraft:dappled_forest': ['minecraft:forest'],
    'terralith:alpine_grove': ['minecraft:grove'],
    'terralith:alpine_highlands': ['minecraft:meadow'],
    'terralith:amethyst_canyon': ['minecraft:stony_peaks'],
    'terralith:amethyst_rainforest': ['minecraft:jungle'],
    'terralith:ancient_sands': ['minecraft:desert'],
    'terralith:arid_highlands': ['minecraft:savanna_plateau'],
    'terralith:ashen_savanna': ['minecraft:savanna'],
    'terralith:birch_taiga': ['minecraft:taiga'],
    'terralith:blooming_plateau': ['minecraft:meadow'],
    'terralith:blooming_valley': ['minecraft:flower_forest'],
    'terralith:brushland': ['minecraft:savanna'],
    'terralith:bryce_canyon': ['minecraft:eroded_badlands'],
    'terralith:caldera': ['minecraft:stony_peaks'],
    'terralith:cloud_forest': ['minecraft:windswept_forest'],
    'terralith:cold_shrubland': ['minecraft:snowy_plains'],
    'terralith:desert_canyon': ['minecraft:badlands'],
    'terralith:desert_oasis': ['minecraft:desert'],
    'terralith:forested_highlands': ['minecraft:windswept_forest'],
    'terralith:glacial_chasm': ['minecraft:frozen_peaks'],
    'terralith:hot_shrubland': ['minecraft:savanna'],
    'terralith:ice_marsh': ['minecraft:snowy_plains'],
    'terralith:lavender_forest': ['minecraft:flower_forest'],
    'terralith:lavender_valley': ['minecraft:meadow'],
    'terralith:lush_desert': ['minecraft:desert'],
    'terralith:lush_valley': ['minecraft:meadow'],
    'terralith:mirage_isles': ['minecraft:plains'],
    'terralith:moonlight_grove': ['minecraft:forest'],
    'terralith:moonlight_valley': ['minecraft:meadow'],
    'terralith:orchid_swamp': ['minecraft:swamp'],
    'terralith:red_oasis': ['minecraft:badlands'],
    'terralith:rocky_jungle': ['minecraft:jungle'],
    'terralith:rocky_mountains': ['minecraft:stony_peaks'],
    'terralith:sakura_grove': ['minecraft:cherry_grove'],
    'terralith:sakura_valley': ['minecraft:cherry_grove'],
    'terralith:sandstone_valley': ['minecraft:desert'],
    'terralith:savanna_slopes': ['minecraft:savanna_plateau'],
    'terralith:shield': ['minecraft:taiga'],
    'terralith:shrubland': ['minecraft:plains'],
    'terralith:siberian_grove': ['minecraft:taiga'],
    'terralith:siberian_taiga': ['minecraft:taiga'],
    'terralith:snowy_badlands': ['minecraft:badlands'],
    'terralith:snowy_cherry_grove': ['minecraft:cherry_grove'],
    'terralith:snowy_shield': ['minecraft:snowy_taiga'],
    'terralith:steppe': ['minecraft:plains'],
    'terralith:temperate_highlands': ['minecraft:windswept_hills'],
    'terralith:valley_clearing': ['minecraft:meadow'],
    'terralith:volcanic_crater': ['minecraft:stony_peaks'],
    'terralith:volcanic_peaks': ['minecraft:stony_peaks'],
    'terralith:white_cliffs': ['minecraft:windswept_hills'],
    'terralith:wintry_forest': ['minecraft:snowy_taiga'],
    'terralith:wintry_lowlands': ['minecraft:snowy_plains'],
    'terralith:yosemite_cliffs': ['minecraft:windswept_hills'],
    'terralith:yosemite_lowlands': ['minecraft:forest'],
}
# Biomes vanilla 1.21.1 has (anything else in the map needs a BIOME_FALLBACKS entry).
VANILLA_BIOMES = set('''badlands bamboo_jungle basalt_deltas beach birch_forest cherry_grove cold_ocean crimson_forest dark_forest
deep_cold_ocean deep_dark deep_frozen_ocean deep_lukewarm_ocean deep_ocean desert dripstone_caves end_barrens end_highlands
end_midlands eroded_badlands flower_forest forest frozen_ocean frozen_peaks frozen_river grove ice_spikes jagged_peaks jungle
lukewarm_ocean lush_caves mangrove_swamp meadow mushroom_fields nether_wastes ocean old_growth_birch_forest
old_growth_pine_taiga old_growth_spruce_taiga plains river savanna savanna_plateau small_end_islands snowy_beach
snowy_plains snowy_slopes snowy_taiga soul_sand_valley sparse_jungle stony_peaks stony_shore sunflower_plains swamp taiga
the_end the_void warm_ocean warped_forest windswept_forest windswept_gravelly_hills windswept_hills windswept_savanna
wooded_badlands'''.split())

STRUCTURE_FALLBACKS = {
    'cobblemon:ruins/ancient_dais_ruins': ['cobblemon:ruins/toppled_pillars_ruins', 'cobblemon:ruins/temperate_gimmi_tower'],
    'cobblemon:ruins/stonjourner_henge_ruins': ['cobblemon:ruins/toppled_pillars_ruins'],
    'cobblemon:ruins/sol_henge_ruins': ['cobblemon:ruins/toppled_pillars_ruins'],
    'cobblemon:ruins/luna_henge_ruins': ['cobblemon:ruins/toppled_pillars_ruins'],
}

def stronghold_site(lm):
    """A land tile under which a stronghold always generates (Cobble Regions moves the nearest stronghold ring position there):
    inland (land for 3 tiles round), as far as possible from towns, roads, cave routes, landmarks, caverns and lakes,
    preferring the middle of the landmass."""
    busy = [(r, c) for r in range(lm.rows) for c in range(lm.cols) if lm.features[r][c] != '.']
    for cv in getattr(lm, 'caverns', []):
        busy += [(r - 1, c - 1) for r, c in cv.get('cells', [])]
    for lk in getattr(lm, 'lakes', []):
        if 'circle' in lk: busy.append((lk['circle'][0] - 1, lk['circle'][1] - 1))
        busy += [(r - 1, c - 1) for r, c in lk.get('cells', [])]
    if not busy:
        return None
    best, best_score = None, -1e9
    for r in range(3, lm.rows - 3):
        for c in range(3, lm.cols - 3):
            if any(lm.codes[rr][cc] in ('.', '~', None) for rr in range(r - 3, r + 4) for cc in range(c - 3, c + 4)):
                continue
            d = min(math.hypot(r - br, c - bc) for br, bc in busy)
            score = min(d, 4) * 10 - math.hypot(r - lm.rows / 2, c - lm.cols / 2) * 0.3
            if score > best_score:
                best, best_score = (r, c), score
    return best

# The Kanto and Johto Leagues act as one building (gen/LeagueLink): the Kanto League at Indigo Plateau, the Johto League
# on a sky island sealed in barrier blocks ~1,000,000 blocks east (only that small area is ever generated). Template
# coordinates (x, y, z) of each one's teleporter button and arrival spot, just inside its front entrance (the gap in the
# east wall; y 1 is the floor).
LEAGUE_LINK = {
    'local': {'structure': 'cobbleverse:kanto_league', 'button': [90, 2, 55], 'arrive': [88, 2, 59], 'label': 'Johto League'},
    'remote': {'template': 'cobbleverse:johto_league', 'x': 1000000, 'y': 150, 'z': 0,
               'button': [91, 2, 56], 'arrive': [89, 2, 60], 'label': 'Kanto League'},
}

# The user's world map (2026-11-29): each region's box centre (x, y) and width, in that map's pixels. Unbuilt regions
# (Kalos, Orre, Fiore, Sevii, Orange Islands...) are open ocean for now.
WORLD_MAP = {
    'Kanto + Johto': (380, 368, 340),
    'Hoenn': (360, 517, 245),
    'Unova': (795, 480, 240),
    'Sinnoh': (222, 727, 285),
}

def level_mid_y(lvl):
    lo = LEVEL_Y[lvl - 1] if lvl > 0 else SEA_Y
    return (lo + (LEVEL_Y[lvl] if lvl < len(LEVEL_Y) else lo + 40)) / 2

# Stretches of land routes the games make caves (the atlas draws them as land): a route's `throughCave` names the cave
# system it passes through. The part of the route within ROUTE_CAVE_REACH atlas units of that cave's footprint becomes a
# cave route (a tunnel); a land stub shorter than ROUTE_CAVE_STUB left at either end joins the cave.
ROUTE_CAVE_REACH, ROUTE_CAVE_STUB = 0.12, 0.3

# Where the games put each cavern's way in comes from the Caves map: caveSystems[].access lists one entrance passage
# per target. Without it the passage surfaces by whatever road or town is nearest. A target is a route ('Route 42': that
# route and its numbered parts; '=Route 5–6': that part only; sea routes too, for island caves), a town ('town:Dewford')
# or 'island': the land over the cavern, for a cave island reached by boat. The mouth is the passage end nearest the
# target; a mouth by a sea route gets no road. A target with no land near enough falls back to the nearest road.
# caveSystems[].boatFrom names the town a boat leaves from for an 'island' cave: a sea route runs from the town's shore
# to the island's cave mouth. A route's `fromCave` (routes[]) starts the route inside that cavern instead of at a town.
CAVERN_ACCESS_REACH = 16   # tiles past the shortest passage searched for a mouth by a pinned target

# Land routes and the ground round them: along a route the elevation never steps more than one level from tile to tile
# (peaks under the line are lowered), and the tiles beside it (ROUTE_BAND tiles either side) rise at most one level per
# tile away from it, so routes run in gentle valleys instead of being cut through steep ground. Cave routes are left out
# (their mountains stay), and so is everything farther than ROUTE_BAND from a route.
ROUTE_BAND = 2

def smooth_route_elevation(lm):
    """Lower the ground along and beside every land route (after build_places)."""
    changed = {}
    def lv(r, c):
        v = lm.elev[r][c]
        return None if v == '.' else int(v)
    def put(r, c, v):
        if lv(r, c) is None or v >= lv(r, c):
            return
        changed[lm.routes_name] = changed.get(lm.routes_name, 0) + 1
        lm.elev[r][c] = str(v)
        lm.elevY[r][c] = level_mid_y(v)
    for rt in lm.routes:
        if rt.get('bridge'):
            continue
        path = [(r - 1, c - 1) for r, c in rt['path']]
        path = [(r, c) for r, c in path if 0 <= r < lm.rows and 0 <= c < lm.cols and lm.features[r][c] not in ('C', 'E') and lv(r, c) is not None]
        if len(path) < 2:
            continue
        lm.routes_name = rt['name']
        levels = [lv(r, c) for r, c in path]
        # a 1-level-per-tile grade along the line, lowering only (from both ends)
        for i in range(1, len(levels)):
            levels[i] = min(levels[i], levels[i - 1] + 1)
        for i in range(len(levels) - 2, -1, -1):
            levels[i] = min(levels[i], levels[i + 1] + 1)
        for (r, c), v in zip(path, levels):
            put(r, c, v)
        # the band beside it: at most one level more per tile away from the line
        for (r, c), v in zip(path, levels):
            for dr in range(-ROUTE_BAND, ROUTE_BAND + 1):
                for dc in range(-ROUTE_BAND, ROUTE_BAND + 1):
                    rr, cc = r + dr, c + dc
                    if not (0 <= rr < lm.rows and 0 <= cc < lm.cols) or lm.features[rr][cc] in ('C', 'E'):
                        continue
                    put(rr, cc, v + max(abs(dr), abs(dc)))
    if changed:
        lm.report['notes'].append('Route elevation smoothing (ROUTE_BAND): tiles lowered per route: ' +
                                  ', '.join(f'{k} {v}' for k, v in sorted(changed.items())))

# Switchbacks: where a land route still climbs more than SWITCHBACK_GRADE from one tile to the next (after the route
# elevation smoothing; the elevation levels' mid heights, steep in the mountains), the route gets 'switchbacks' entries
# {at: path index, rise: blocks}; Cobble Regions zig-zags the road between those two tiles at a gentle grade.
SWITCHBACK_GRADE = 0.25

def add_switchbacks(lm):
    got = []
    for rt in lm.routes:
        if rt.get('bridge'):
            continue
        sb = []
        path = rt['path']
        for i in range(len(path) - 1):
            (r0, c0), (r1, c1) = [(p[0] - 1, p[1] - 1) for p in (path[i], path[i + 1])]
            if not all(0 <= r < lm.rows and 0 <= c < lm.cols for r, c in ((r0, c0), (r1, c1))):
                continue
            if lm.features[r0][c0] in ('C', 'E') or lm.features[r1][c1] in ('C', 'E') or '.' in (lm.elev[r0][c0], lm.elev[r1][c1]):
                continue
            rise = abs(level_mid_y(int(lm.elev[r1][c1])) - level_mid_y(int(lm.elev[r0][c0])))
            if rise / (TILE * math.hypot(r1 - r0, c1 - c0)) > SWITCHBACK_GRADE:
                sb.append({'at': i, 'rise': round(rise)})
        # The links into a town at either end: the route's first or last tile against the town tile beside it (Route
        # 216-217 climbed ~110 blocks in ~60 out of Celestic, whose tile is level 3 under a level-9 summit tile).
        # 'at' -1 is the start town -> first tile; 'at' len(path) - 1 is the last tile -> end town.
        for i, end in ((-1, path[0]), (len(path) - 1, path[-1])):
            r0, c0 = end[0] - 1, end[1] - 1
            if not (0 <= r0 < lm.rows and 0 <= c0 < lm.cols) or lm.features[r0][c0] in ('C', 'E') or lm.elev[r0][c0] == '.':
                continue
            towns = [(r0 + dr, c0 + dc) for dr in (-1, 0, 1) for dc in (-1, 0, 1) if (dr or dc)
                     and 0 <= r0 + dr < lm.rows and 0 <= c0 + dc < lm.cols and lm.features[r0 + dr][c0 + dc] == 'T' and lm.elev[r0 + dr][c0 + dc] != '.']
            if not towns:
                continue
            rt_ = min(towns, key=lambda t: math.hypot(t[0] - r0, t[1] - c0))
            rise = abs(level_mid_y(int(lm.elev[r0][c0])) - level_mid_y(int(lm.elev[rt_[0]][rt_[1]])))
            # the road meets the town at its edge, half a tile from the route tile's centre
            if rise / (TILE * 0.5 * math.hypot(rt_[0] - r0, rt_[1] - c0)) > SWITCHBACK_GRADE:
                sb.append({'at': i, 'rise': round(rise), 'town': True})
        if sb:
            rt['switchbacks'] = sb
            got.append(f"{rt['name']} ({len(sb)})")
    if got:
        lm.report['notes'].append('Switchbacks (SWITCHBACK_GRADE): ' + ', '.join(got))

def apply_elevation_fixes(lm):
    """ELEVATION_FIXES on a landmass's grids (after build_grids, before build_places)."""
    for m, xoff in lm.regions:
        town_cells = {t for nm, plan in lm.town_plan.items() for t in plan[3]}   # same footprints as build_places
        lake_guard = {(r + dr, c + dc) for r, c, _ in lm.elevated_water for dr in range(-2, 3) for dc in range(-2, 3)}
        for region, label, shape, opt in ELEVATION_FIXES:
            if region != m['name']:
                continue
            keep = set(opt.get('keep_biomes', []))
            keep_lvl = opt.get('keep_min_level', 99)   # ground at or above this level keeps its height (mountains stay)
            def fixed(r, c):
                k = lm.codes[r][c]
                return (r, c) in lake_guard or (k in lm.B and REPLACED.get(lm.B[k][1], lm.B[k][1]) in keep)                     or (lm.elev[r][c] != '.' and int(lm.elev[r][c]) >= keep_lvl)
            seed = lm.seed + sum(map(ord, label))
            land = lambda r, c: 0 <= r < lm.rows and 0 <= c < lm.cols and lm.codes[r][c] != '.'
            core = [(r, c) for r in range(lm.rows) for c in range(lm.cols)
                    if land(r, c) and not fixed(r, c) and in_fix_area(lm, r, c, xoff, shape, seed)]
            dist = {t: 0 for t in core}   # 8-neighbour steps from the core, out to the ring width
            frontier = core
            for d in range(1, opt.get('ring', 4) + 1):
                nxt = []
                for r, c in frontier:
                    for dr in (-1, 0, 1):
                        for dc in (-1, 0, 1):
                            t = (r + dr, c + dc)
                            if t not in dist and land(*t):
                                dist[t] = d
                                nxt.append(t)
                frontier = nxt
            if opt.get('raise'):   # a ridge: up to the level inside, one level less per tile outward, never lowered
                raised = 0
                for (r, c), d in dist.items():
                    if (r, c) in town_cells or lm.elev[r][c] == '.':
                        continue
                    want = opt['level'] - d
                    if want > int(lm.elev[r][c]):
                        lm.elev[r][c] = str(want)
                        lm.elevY[r][c] = max(lm.elevY[r][c] or 0, level_mid_y(want))
                        raised += 1
                lm.report['notes'].append(f"{m['name']}: ridge '{label}': {raised} tiles raised (to level {opt['level']} inside, "
                                          f"one level less per tile around it) (ELEVATION_FIXES).")
                continue
            # target: the wetland level inside, one level more per tile outward, never above the old ground
            new = {}
            for (r, c), d in dist.items():
                if fixed(r, c) or lm.elev[r][c] == '.':
                    continue
                want = opt['level'] + d
                if (r, c) in town_cells:
                    want = max(want, 1)
                new[(r, c)] = min(want, int(lm.elev[r][c]))
                if opt.get('rim') and d >= 1 and (r, c) not in town_cells:   # a crater wall round the floor
                    new[(r, c)] = max(int(lm.elev[r][c]), opt['rim'])
            # no step of more than one level ('max_step' levels) to any neighbour that keeps its height (mountains, lake
            # rims, ground beyond the ring): raise the lowered tiles there just enough
            step = opt.get('max_step', 1)
            changed = True
            while changed:
                changed = False
                for (r, c), v in new.items():
                    hi = max((new.get((r + dr, c + dc), int(lm.elev[r + dr][c + dc]) if lm.elev[r + dr][c + dc] != '.' else 0)
                              for dr in (-1, 0, 1) for dc in (-1, 0, 1)
                              if (dr or dc) and 0 <= r + dr < lm.rows and 0 <= c + dc < lm.cols), default=0)
                    if hi - step > v:
                        new[(r, c)] = hi - step
                        changed = True
            lowered = 0
            for (r, c), v in new.items():
                if v < int(lm.elev[r][c]):
                    lm.elev[r][c] = str(v)
                    lm.elevY[r][c] = min(lm.elevY[r][c] if lm.elevY[r][c] is not None else 999, level_mid_y(v))
                    lowered += 1
                elif v > int(lm.elev[r][c]) and opt.get('rim'):
                    lm.elev[r][c] = str(v)
                    lm.elevY[r][c] = max(lm.elevY[r][c] or 0, level_mid_y(v))
            lm.wetland_core = getattr(lm, 'wetland_core', {})
            lm.wetland_core[label] = (opt, [t for t in core if lm.elev[t[0]][t[1]] == str(opt['level'])])
            lm.report['notes'].append(f"{m['name']}: wetland '{label}': {len(core)} tiles in the area, {lowered} tiles lowered "
                                      f"(to level {opt['level']} inside, stepping up one level per tile around it) (ELEVATION_FIXES).")

def add_wetland_pools(lm):
    """Round shallow lakes in each ELEVATION_FIXES wetland (after build_places: roads and towns are known)."""
    for label, (opt, core) in getattr(lm, 'wetland_core', {}).items():
        if not opt.get('pools'):
            continue
        count, rmin, rmax = opt['pools']
        seed = lm.seed + sum(map(ord, label))
        # off roads, landmarks and caves, and a tile clear of towns (a pool is at most ~100 blocks across)
        busy = {(r + dr, c + dc) for r in range(lm.rows) for c in range(lm.cols) if lm.features[r][c] == 'T'
                for dr in (-1, 0, 1) for dc in (-1, 0, 1)} |                {(r, c) for r in range(lm.rows) for c in range(lm.cols) if lm.features[r][c] in ('R', 'L', 'E', 'C')}
        cand = sorted((t for t in core if t not in busy and lm.codes[t[0]][t[1]] not in ('.', '~')), key=lambda t: _hash01(t[0], t[1], seed))
        picked = []
        for r, c in cand:
            if len(picked) >= count:
                break
            if all(max(abs(r - pr), abs(c - pc)) >= max(2, round(3 * lm.S)) for pr, pc in picked):
                picked.append((r, c))
        for i, (r, c) in enumerate(picked):
            rad = int(rmin + (rmax - rmin) * _hash01(r, c, seed + 9))
            jr, jc = _hash01(r, c, seed + 3) - 0.5, _hash01(r, c, seed + 4) - 0.5
            lm.lakes.append({'name': f'{label} pool {i + 1}', 'circle': [round(r + 1 + jr * 0.5, 2), round(c + 1 + jc * 0.5, 2), rad],
                             'below': 2, 'bank': 10, 'depth': 3})
        lm.report['notes'].append(f"{lm.name}: wetland '{label}': {len(picked)} shallow pools (ELEVATION_FIXES).")

def town_size(t):
    """Tiles across a town's square. A place with a city build (the big cities, Mauville, Rustboro, Slateport) is sized
    from its build and band (build_tiles: 5 or 6). Otherwise 4 for big cities, 3 for cities and pack-village towns, 2 for
    the hand-made CCS towns; one more for a town or city with a gym
    or a big story/landmark building (Ecruteak's towers, Eterna's Galactic building), so at least 10 houses fit beside
    it. Floating towns and towns grown by TOWN_GROWTH keep their size."""
    if t['kind'] != 'water town' and build_tiles(t['name']):
        return build_tiles(t['name'])
    n = 4 if t['name'] in BIG_CITIES else 3 if t['kind'] in ('city', 'version site') else 2
    if t['kind'] != 'water town' and t['name'] not in BIG_CITIES and t['name'] not in TOWN_GROWTH and (
            t['name'] in GYMS or has_big_building(t['name']) or t['name'] in STORY_BUILDINGS):
        n += 1
    # Small towns on a pack village (BCA, CTOV, Repurposed Structures) need 3 tiles for 10 houses; the hand-made CCS
    # towns are laid out for their own size.
    if t['kind'] == 'town' and t['name'] not in CCS_TOWNS and t['name'] not in TOWN_GROWTH:
        n = max(n, 3)
    return n


LAKE_TOWN_GAP = 24     # blocks of shore a round lake keeps from a town footprint (keep_lake_off_towns, T-12)
LAKE_TOWN_MOVE = 240   # blocks a round lake moves at most to clear the towns
LAKE_TOWN_MIN_R = 0.6  # smallest share of its radius a round lake shrinks to when moving it can't clear the towns
LAKE_NUDGE = 2         # tiles: farthest a city-build footprint is moved to keep it off a lake's water (plan_towns, T-12)
PORT_SIDES = {'N': (-1, 0), 'S': (1, 0), 'E': (0, 1), 'W': (0, -1)}
PORT_OPEN_SEA = 400     # tiles: an ocean area at least this big counts as open sea
PORT_MAX_INLET = 3      # tiles: longest inlet the converter cuts to reach open sea (longer means the coast is wrong: fix it in ATLAS_COAST_FIXES)

# ------------------------------------------------------------------------------------------------ helpers

# Lower ground: the atlas's lowlands, hills and uplands sat high (land round the Lake of Rage at Y ~115). Ground below
# MOUNTAIN_Y is brought down (lowland near Y 64-75, uplands a little above), ramping back up into the mountains, which keep
# their heights (levels 6-9). Tiles near a mountain step down at most one level per tile (see build_grids).
MOUNTAIN_Y = 138       # atlas ground at or above this is mountain: unchanged
LOW_TOP = 115          # ground up to here is squeezed toward sea level by LOW_FACTOR
LOW_FACTOR = 0.4

def ground_remap(y):
    if y is None or y >= MOUNTAIN_Y or y <= SEA_Y:
        return y
    low = lambda v: SEA_Y + (v - SEA_Y) * LOW_FACTOR
    if y <= LOW_TOP:
        return low(y)
    f = (y - LOW_TOP) / (MOUNTAIN_Y - LOW_TOP)   # a smooth ramp from the squeezed uplands into the mountain foot
    f = f * f * (3 - 2 * f)
    return low(LOW_TOP) + (MOUNTAIN_Y - low(LOW_TOP)) * f

def level_for(y):
    for i, top in enumerate(LEVEL_Y):
        if y < top:
            return i
    return 9

def bilinear(grid, fx, fy):
    """grid[row][col] of numbers (None allowed); fx/fy in fractional atlas-tile coords (cell centres at .5)."""
    rows, cols = len(grid), len(grid[0])
    x, y = fx - 0.5, fy - 0.5
    x0, y0 = max(0, min(cols - 1, int(math.floor(x)))), max(0, min(rows - 1, int(math.floor(y))))
    x1, y1 = min(cols - 1, x0 + 1), min(rows - 1, y0 + 1)
    tx, ty = max(0.0, min(1.0, x - x0)), max(0.0, min(1.0, y - y0))
    vals = [(grid[y0][x0], (1 - tx) * (1 - ty)), (grid[y0][x1], tx * (1 - ty)), (grid[y1][x0], (1 - tx) * ty), (grid[y1][x1], tx * ty)]
    vals = [(v, w) for v, w in vals if v is not None]
    tw = sum(w for _, w in vals)
    return sum(v * w for v, w in vals) / tw if tw > 0 else None

def line_tiles(pts, tpu):
    """Rasterise a polyline (units) into an ordered, 8-connected list of (row, col) tiles."""
    out = []
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(2, int(math.hypot(x1 - x0, y1 - y0) * tpu * 4))
        for i in range(n + 1):
            t = i / n
            c, r = int(math.floor((x0 + (x1 - x0) * t) * tpu)), int(math.floor((y0 + (y1 - y0) * t) * tpu))
            if not out or out[-1] != (r, c):
                if out:  # keep 8-connectivity
                    pr, pc = out[-1]
                    while abs(r - pr) > 1 or abs(c - pc) > 1:
                        pr += (r > pr) - (r < pr); pc += (c > pc) - (c < pc)
                        out.append((pr, pc))
                    if out[-1] == (r, c):
                        continue
                out.append((r, c))
    # drop immediate back-and-forth duplicates
    clean = []
    for t in out:
        if t not in clean[-2:]:
            if clean and max(abs(t[0] - clean[-1][0]), abs(t[1] - clean[-1][1])) > 1:
                clean.append(clean[-2])   # dropping a back-and-forth left a gap (coarse scales): step back instead
            clean.append(t)
    return clean

def _hash01(i, j, seed):
    h = (i * 374761393 + j * 668265263 + seed * 982451653) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0

def value_noise(x, y, seed):
    """Smooth 2D value noise in [0, 1]."""
    i, j = math.floor(x), math.floor(y)
    fx, fy = x - i, y - j
    sx, sy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = _hash01(i, j, seed), _hash01(i + 1, j, seed)
    c, d = _hash01(i, j + 1, seed), _hash01(i + 1, j + 1, seed)
    return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy

def components(cells):
    """8-connected groups of (r, c)."""
    left, out = set(cells), []
    while left:
        stack = [left.pop()]; grp = []
        while stack:
            r, c = stack.pop(); grp.append((r, c))
            for dr in (-1, 0, 1):
                for dc in (-1, 0, 1):
                    n = (r + dr, c + dc)
                    if n in left:
                        left.remove(n); stack.append(n)
        out.append(grp)
    return out

def point_in_poly(x, y, poly):
    inside = False
    for (x1, y1), (x2, y2) in zip(poly, poly[1:] + poly[:1]):
        if (y1 > y) != (y2 > y) and x < x1 + (y - y1) * (x2 - x1) / (y2 - y1):
            inside = not inside
    return inside

def chaikin(pts, iterations=3):
    """Round corners (corner cutting); keeps both end points."""
    for _ in range(iterations):
        if len(pts) < 3:
            return pts
        out = [pts[0]]
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            out.append((0.75 * x0 + 0.25 * x1, 0.75 * y0 + 0.25 * y1))
            out.append((0.25 * x0 + 0.75 * x1, 0.25 * y0 + 0.75 * y1))
        out.append(pts[-1])
        pts = out
    return pts

def meander(pts, seed, amplitude=0.07, wavelength=0.55, step=0.03, keep=None):
    """Resample a polyline (units) and push it sideways by smooth noise, tapering to zero at both ends.
    keep(x, y) -> False rejects a displaced point (e.g. it would be in the sea)."""
    segs = list(zip(pts, pts[1:]))
    lengths = [math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in segs]
    total = sum(lengths)
    if total <= 0:
        return pts
    out, s, i, acc = [], 0.0, 0, 0.0
    while s <= total + 1e-9:
        while i < len(segs) - 1 and acc + lengths[i] < s:
            acc += lengths[i]; i += 1
        (x0, y0), (x1, y1) = segs[i]
        L = lengths[i] or 1e-9
        t = max(0.0, min(1.0, (s - acc) / L))
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        nx, ny = -(y1 - y0) / L, (x1 - x0) / L
        taper = max(0.0, min(1.0, s / 0.15, (total - s) / 0.15))
        off = (value_noise(s / wavelength, 0.37, seed) * 2 - 1) * amplitude * taper
        px, py = x + nx * off, y + ny * off
        out.append((px, py) if keep is None or keep(px, py) else (x, y))
        s += step
    out[-1] = pts[-1]
    return out

# Land routes bend through the low ground beside their line (valleys, hill spines rather than straight up and down
# slopes): each point of the meandered line moves up to VALLEY_SEEK units sideways to where the planned ground (bedY) is
# lowest, a sideways move costing VALLEY_COST blocks of height per unit; the offsets are smoothed and taper to zero at both
# ends, so the games' endpoints and the route's general course stay.
VALLEY_SEEK, VALLEY_COST, VALLEY_SMOOTH = 0.3, 45.0, 8

def seek_valley(pts, bed, keep=None):
    n = len(pts)
    if n < 8:
        return pts, 0.0
    offs, normals = [], []
    for i in range(n):
        (x0, y0), (x1, y1) = pts[max(0, i - 1)], pts[min(n - 1, i + 1)]
        L = math.hypot(x1 - x0, y1 - y0) or 1e-9
        nx, ny = -(y1 - y0) / L, (x1 - x0) / L
        normals.append((nx, ny))
        best, bo = None, 0.0
        k = -VALLEY_SEEK
        while k <= VALLEY_SEEK + 1e-9:
            x, y = pts[i][0] + nx * k, pts[i][1] + ny * k
            h = bed(x, y)
            if h is not None and (keep is None or keep(x, y)):
                cost = h + VALLEY_COST * abs(k)
                if best is None or cost < best:
                    best, bo = cost, k
            k += 0.05
        offs.append(bo)
    for _ in range(2):
        offs = [sum(offs[max(0, i - VALLEY_SMOOTH):i + VALLEY_SMOOTH + 1]) / len(offs[max(0, i - VALLEY_SMOOTH):i + VALLEY_SMOOTH + 1]) for i in range(n)]
    arc = [0.0]
    for a, b in zip(pts, pts[1:]):
        arc.append(arc[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
    out, moved = [], 0.0
    for i, (x, y) in enumerate(pts):
        taper = max(0.0, min(1.0, arc[i] / 0.2, (arc[-1] - arc[i]) / 0.2))
        o = offs[i] * taper
        q = (x + normals[i][0] * o, y + normals[i][1] * o)
        if keep is not None and not keep(*q):
            q, o = (x, y), 0.0
        out.append(q)
        moved = max(moved, abs(o))
    out[0], out[-1] = pts[0], pts[-1]
    return out, moved

# Scales (blocks per atlas unit). Only the wilderness differs: towns, roads, ports, lakes, caverns and heights are the same.
SCALES = {'normal': 480, 'test': 240, 'original': 960}
MARGIN = 10   # tiles of extra space around each landmass at REF_TPU (scaled with the wilderness), for coasts past the frame

# ------------------------------------------------------------------------------------------------ build one landmass

class Landmass:
    def __init__(self, name, frame_w, frame_h, regions, atlas, tpu, keep_replaced, report, ref_masks=None, min_road=0):
        """regions: list of (region map dict, x offset in units)."""
        self.name, self.w, self.h, self.tpu = name, frame_w, frame_h, tpu
        self.fcols, self.frows = int(math.ceil(frame_w * tpu)), int(math.ceil(frame_h * tpu))
        self.S = tpu / REF_TPU                          # wilderness scale (1 = the original 960 blocks per unit)
        self.M = max(4, int(round(MARGIN * self.S)))
        self.cols, self.rows = self.fcols + 2 * self.M, self.frows + 2 * self.M
        self.seed = sum(map(ord, name))
        self.atlas, self.report = atlas, report
        self.B = atlas['biomes']
        self.keep_replaced = keep_replaced
        self.ref_masks = ref_masks   # town -> footprint tiles (offsets) at REF_TPU, when converting at another scale
        self.min_road = min_road     # tiles of road kept between the edges of two towns a route links (test scale)
        # Combined atlas-resolution layers (8 atlas tiles per unit).
        A = 8
        acols, arows = frame_w * A, frame_h * A
        ocean_key = 'O'
        self.agrid = [[ocean_key] * acols for _ in range(arows)]
        self.abed = [[None] * acols for _ in range(arows)]
        self.awater = [[None] * acols for _ in range(arows)]
        self.aowner = [[None] * acols for _ in range(arows)]   # (region, cave id) or None
        self.regions = regions
        for m, xoff in regions:   # route stretches (routes[].stretches: each route travelled as in the games)
            if m.get('_route_fixes_done'):
                continue
            m['_route_fixes_done'] = True
            out = []
            for rt in m['routes']:
                fix = rt.get('stretches')
                if not fix:
                    out.append(rt)
                    continue
                rest = {k: v for k, v in rt.items() if k != 'stretches'}
                for s in fix:   # a stretch keeps the route's other fields; no pts = the route's own line
                    out.append(dict(rest, **{k: v for k, v in s.items() if k != 'pts'},
                                    pts=rt['pts'] if s.get('pts') is None else [tuple(q) for q in s['pts']]))
                report['notes'].append(f"{m['name']}: route {rt['name']} ({rt['mode']}) → " + ', '.join(f"{s['name']} ({s['mode']})" for s in fix) + ' (stretches).')
            m['routes'] = out
        for m, xoff in regions:
            ox = int(round(xoff * A))
            for r in range(m['rows']):
                for c in range(m['cols']):
                    self.agrid[r][ox + c] = m['grid'][r][c]
                    self.abed[r][ox + c] = m['elevation']['bedY'][r][c]
                    self.awater[r][ox + c] = m['elevation']['waterY'][r][c]
                    oid = m['cavePlan']['ownerGrid'][r][c]
                    self.aowner[r][ox + c] = (m['name'], oid) if oid else None
        self.apply_coast_fixes()   # ATLAS_COAST_FIXES (port towns on the sea as in the games)
        for r in range(arows):  # fill gaps (e.g. under shorter regions) with plausible seabed
            for c in range(acols):
                if self.abed[r][c] is None:
                    self.abed[r][c] = 40

    def apply_coast_fixes(self):
        A = 8
        for m, xoff in self.regions:
            fixes = [f for f in ATLAS_COAST_FIXES if f[0] == m['name']]
            if not fixes:
                continue
            ox = int(round(xoff * A))
            keep = set()   # atlas cells under a town's tiles (same footprint as build_places)
            for t in m['towns']:
                n = town_size(t)
                cr, cc = int(math.floor(t['y'] * self.tpu)), int(math.floor(t['x'] * self.tpu))
                for tr in range(cr - (n - 1) // 2, cr - (n - 1) // 2 + n):
                    for tc in range(cc - (n - 1) // 2, cc - (n - 1) // 2 + n):
                        keep.add((int((tr + 0.5) / self.tpu * A), int((tc + 0.5) / self.tpu * A)))
            sea_key = next((k for k, v in self.B.items() if v[1] == 'minecraft:ocean'), 'O')
            for fix in fixes:
                label, poly = fix[1], fix[2]
                to_land = len(fix) > 3 and fix[3] == 'land'
                n = 0
                if to_land:
                    # Sea cells inside become land: the biome and ground height of the nearest original land cell
                    # (low coastal ground, at most 8 above the sea), no water.
                    land_key = next((k for k, v in self.B.items() if len(fix) > 4 and v[1] == fix[4]), None)
                    orig = [row[:] for row in self.agrid]
                    origbed = [row[:] for row in self.abed]
                    for r in range(m['rows']):
                        for c in range(m['cols']):
                            x, y = c + 0.5, r + 0.5
                            jx = (value_noise(x / 2.5, y / 2.5, self.seed + 303) - 0.5) * 1.4
                            jy = (value_noise(x / 2.5, y / 2.5, self.seed + 304) - 0.5) * 1.4
                            if not point_in_poly(x + jx, y + jy, poly) or self.family(orig[r][ox + c]) != 'ocean':
                                continue
                            best = None
                            for rad in range(1, 12):
                                for rr in range(r - rad, r + rad + 1):
                                    for cc in range(c - rad, c + rad + 1):
                                        if max(abs(rr - r), abs(cc - c)) != rad or not (0 <= rr < m['rows'] and 0 <= cc < m['cols']):
                                            continue
                                        if self.family(orig[rr][ox + cc]) != 'ocean' and self.family(orig[rr][ox + cc]) != 'river':
                                            best = (rr, cc); break
                                    if best: break
                                if best: break
                            if not best:
                                continue
                            self.agrid[r][ox + c] = land_key or orig[best[0]][ox + best[1]]
                            b = origbed[best[0]][ox + best[1]]
                            self.abed[r][ox + c] = max(SEA_Y + 3, min(b if b is not None else SEA_Y + 4, SEA_Y + 8))
                            self.awater[r][ox + c] = None
                            n += 1
                    self.report['notes'].append(f"{m['name']}: coast fix '{label}': {n} atlas cells turned to land (ATLAS_COAST_FIXES).")
                    continue
                for r in range(m['rows']):
                    for c in range(m['cols']):
                        x, y = c + 0.5, r + 0.5
                        if (r, c) in keep:
                            continue
                        jx = (value_noise(x / 2.5, y / 2.5, self.seed + 301) - 0.5) * 1.4
                        jy = (value_noise(x / 2.5, y / 2.5, self.seed + 302) - 0.5) * 1.4
                        if not point_in_poly(x + jx, y + jy, poly) or self.family(self.agrid[r][ox + c]) == 'ocean':
                            continue
                        self.agrid[r][ox + c] = sea_key
                        self.abed[r][ox + c] = min(self.abed[r][ox + c] if self.abed[r][ox + c] is not None else 48, 48)
                        self.awater[r][ox + c] = SEA_Y
                        n += 1
                self.report['notes'].append(f"{m['name']}: coast fix '{label}': {n} atlas cells turned to sea (ATLAS_COAST_FIXES).")

    def family(self, key):
        return self.B[key][4] if key in self.B else 'ocean'

    def thin_raised_water(self):
        """Atlas cells of raised water (river tiles above sea level + 4) in groups no more than two cells across at any
        cell, along a row or a column: streams and canals, not lakes."""
        ag = self.agrid
        raised = {(r, c) for r in range(len(ag)) for c in range(len(ag[0]))
                  if self.family(ag[r][c]) == 'river' and self.awater[r][c] is not None and self.awater[r][c] > SEA_Y + 4}
        out = set()
        for grp in components(raised):
            g = set(grp)
            def run(r, c, dr, dc):
                n = 1
                for sgn in (1, -1):
                    k = 1
                    while (r + sgn * dr * k, c + sgn * dc * k) in g:
                        n += 1; k += 1
                return n
            if len(g) >= 2 and all(min(run(r, c, 0, 1), run(r, c, 1, 0)) <= 2 for r, c in g):
                out |= g
        return out

    def biome_id(self, key):
        bid = self.B[key][1]
        if not self.keep_replaced and bid in REPLACED:
            self.report['substituted'][bid] += 1
            return REPLACED[bid]
        return bid

    # ---------------------------------------------------------------- grids
    def build_grids(self):
        A, tpu = 8, self.tpu
        rows, cols = self.frows, self.fcols
        codes = [[None] * cols for _ in range(rows)]
        elev = [['.'] * cols for _ in range(rows)]
        self.elevY = [[None] * cols for _ in range(rows)]
        self.elevated_water = []
        sea_river = []
        # Water at most two atlas tiles wide and at least 8 long (rivers drawn as tiles, sometimes as 'ocean'):
        # treat like a river strip rather than a ruler-straight canal.
        ag = self.agrid
        AR, AC = len(ag), len(ag[0])
        wet = lambda r, c: not (0 <= r < AR and 0 <= c < AC) or self.family(ag[r][c]) in ('ocean', 'river')  # beyond the frame counts as water
        line = set()
        for r in range(AR):
            for c in range(AC):
                if not wet(r, c):
                    continue
                h = 1 + sum(1 for k in (1, 2) if wet(r, c - k)) + sum(1 for k in (1, 2) if wet(r, c + k))
                v = 1 + sum(1 for k in (1, 2) if wet(r - k, c)) + sum(1 for k in (1, 2) if wet(r + k, c))
                # horizontal / vertical water run through this tile, capped at 3
                run_h = 1 + next((k - 1 for k in range(1, 4) if not wet(r, c - k)), 3) + next((k - 1 for k in range(1, 4) if not wet(r, c + k)), 3)
                run_v = 1 + next((k - 1 for k in range(1, 4) if not wet(r - k, c)), 3) + next((k - 1 for k in range(1, 4) if not wet(r + k, c)), 3)
                thin_h, thin_v = run_h <= 2, run_v <= 2
                if thin_h or thin_v:
                    line.add((r, c))
        self.line_water = set()
        for grp in components(line):
            if len(grp) >= 8:
                self.line_water.update(grp)
                rs = [t[0] for t in grp]; cs = [t[1] for t in grp]
                self.report['notes'].append(f'{self.name}: narrow (1-2 tile) water line of {len(grp)} atlas tiles (atlas rows {min(rs)}-{max(rs)}, cols {min(cs)}-{max(cs)}) converted to a river.')
        for r in range(rows):
            for c in range(cols):
                fx, fy = (c + 0.5) / tpu * A, (r + 0.5) / tpu * A   # atlas-tile coords
                ac, ar = min(len(self.agrid[0]) - 1, int(fx)), min(len(self.agrid) - 1, int(fy))
                key = self.agrid[ar][ac]
                fam = self.family(key)
                water_y = self.awater[ar][ac]
                y0 = bilinear(self.abed, fx, fy)
                y = ground_remap(y0)
                self.y_before = getattr(self, 'y_before', {})
                self.y_before[(r, c)] = y0
                if fam in ('ocean', 'river') and (ar, ac) in self.line_water:
                    codes[r][c] = '.'
                    sea_river.append((r, c))
                elif fam == 'ocean':
                    codes[r][c] = '.'
                elif fam == 'river':
                    if water_y is not None and water_y <= SEA_Y + 4:
                        codes[r][c] = '.'          # sea-level water; thin strips become rivers below
                        sea_river.append((r, c))
                    else:
                        codes[r][c] = None          # elevated lake/stream: land for now (filled below)
                        self.elevated_water.append((r, c, water_y))
                elif fam == 'beach':
                    codes[r][c] = '~'              # coasts make their own beaches
                else:
                    codes[r][c] = key
                if codes[r][c] != '.':
                    self.elevY[r][c] = y
        # Elevated water tiles take the most common neighbouring land biome.
        for r, c, _ in self.elevated_water:
            near = Counter(codes[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                           if 0 <= rr < rows and 0 <= cc < cols and codes[rr][cc] not in (None, '.', '~'))
            codes[r][c] = near.most_common(1)[0][0] if near else '~'
        # A strip of raised water at most two atlas tiles across (a stream or a town's canal drawn as river tiles, such as
        # Canalave's canal beside the sea) is no lake: as one it became a round lake scaled up to the games' area (Y 72
        # beside Canalave, Route 218's end and the city's edge in its water). Its tiles stay land; rivers are the map's lines.
        strip = self.thin_raised_water()
        if strip:
            fx_of = lambda r, c: (min(len(ag) - 1, int((r + 0.5) / tpu * A)), min(len(ag[0]) - 1, int((c + 0.5) / tpu * A)))
            gone = [(r, c, wy) for r, c, wy in self.elevated_water if fx_of(r, c) in strip]
            if gone:
                self.elevated_water = [w for w in self.elevated_water if fx_of(w[0], w[1]) not in strip]
                ys = [wy for _, _, wy in gone]
                self.report['notes'].append(f'{self.name}: narrow strip of raised water ({len(gone)} tiles, Y {min(ys)}-{max(ys)}) is a stream or canal, not made a lake.')
        # Thin strips of river water drawn as tiles become land plus a smooth river line (a 1-2 tile strip
        # would be a 80-160 block wide, ruler-straight canal). Wide water stays open water.
        self.auto_rivers = []
        for grp in components(sea_river):
            rs = [t[0] for t in grp]; cs = [t[1] for t in grp]
            span_r, span_c = max(rs) - min(rs) + 1, max(cs) - min(cs) + 1
            length = max(span_r, span_c)
            thickness = len(grp) / length
            if length < max(2, round(3 * self.S)) or thickness > 3.6:
                continue
            for r, c in grp:
                near = Counter(codes[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                               if 0 <= rr < rows and 0 <= cc < cols and codes[rr][cc] not in (None, '.', '~'))
                codes[r][c] = near.most_common(1)[0][0] if near else '~'
                ys = [self.elevY[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                      if 0 <= rr < rows and 0 <= cc < cols and self.elevY[rr][cc] is not None]
                self.elevY[r][c] = min(ys) if ys else SEA_Y + 2
            vertical = span_r >= span_c
            by = defaultdict(list)
            for r, c in grp:
                by[r if vertical else c].append(c if vertical else r)
            line = [((k, sum(v) / len(v)) if vertical else (sum(v) / len(v), k)) for k, v in sorted(by.items())]
            self.auto_rivers.append({'tiles': line, 'width': int(min(24, 10 + 6 * thickness))})
        self.report['notes'].append(f'{self.name}: {len(self.auto_rivers)} thin water strips turned into river lines.') if self.auto_rivers else None
        # Beach tiles that no longer touch water (e.g. along former channels) take their neighbours' biome.
        inland_beach = 0
        for r in range(rows):
            for c in range(cols):
                if codes[r][c] != '~':
                    continue
                if any(codes[rr][cc] == '.' for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3) if 0 <= rr < rows and 0 <= cc < cols):
                    continue
                near = Counter(codes[rr][cc] for rr in range(r - 2, r + 3) for cc in range(c - 2, c + 3)
                               if 0 <= rr < rows and 0 <= cc < cols and codes[rr][cc] not in (None, '.', '~'))
                if near:
                    codes[r][c] = near.most_common(1)[0][0]; inland_beach += 1
        if inland_beach:
            self.report['notes'].append(f'{self.name}: {inland_beach} inland beach tiles took their neighbouring biome.')
        # Blend: remove single-tile specks (a tile whose code appears nowhere else in its 3x3 and a clear majority exists).
        changed = 0
        out = [row[:] for row in codes]
        for r in range(rows):
            for c in range(cols):
                k = codes[r][c]
                if k in ('.',):
                    continue
                nb = Counter(codes[rr][cc] for rr in range(r - 1, r + 2) for cc in range(c - 1, c + 2)
                             if (rr, cc) != (r, c) and 0 <= rr < rows and 0 <= cc < cols)
                if nb.get(k, 0) == 0:
                    best, n = max(((kk, n) for kk, n in nb.items() if kk != '.'), key=lambda t: t[1], default=(None, 0))
                    if best and n >= 4:
                        out[r][c] = best
                        changed += 1
        codes = out
        self.report['notes'].append(f'{self.name}: smoothed {changed} single-tile biome specks.')
        for r in range(rows):
            for c in range(cols):
                if codes[r][c] != '.' and self.elevY[r][c] is not None:
                    elev[r][c] = str(level_for(self.elevY[r][c]))
        # Foothills: below a mountain the ground steps down at most one level per tile (never above its old level), so
        # the lowered land ramps up into the mountains instead of meeting them at a wall.
        old = {(r, c): level_for(self.y_before[(r, c)]) for r in range(rows) for c in range(cols)
               if elev[r][c] != '.' and (r, c) in self.y_before and self.y_before[(r, c)] is not None}
        changed = True
        while changed:
            changed = False
            for (r, c), ov in old.items():
                v = int(elev[r][c])
                hi = max((int(elev[a][b]) for a in range(r - 1, r + 2) for b in range(c - 1, c + 2)
                          if 0 <= a < rows and 0 <= b < cols and elev[a][b] != '.'), default=0)
                want = min(ov, hi - 1)
                if want > v:
                    elev[r][c] = str(want)
                    self.elevY[r][c] = max(self.elevY[r][c], level_mid_y(want))
                    changed = True
        self.height_stats = (old, {t: int(elev[t[0]][t[1]]) for t in old})
        # Pad with MARGIN tiles. Where the atlas has land on the frame edge (the land continues beyond the
        # planning frame), carry it outward for a noisy distance so it ends in a ragged natural coast instead
        # of a straight line along the frame.
        M = self.M
        P = [['.'] * self.cols for _ in range(self.rows)]
        PE = [['.'] * self.cols for _ in range(self.rows)]
        PY = [[None] * self.cols for _ in range(self.rows)]
        extended = eroded = 0
        # Where land runs off the frame, the coast follows a rounded rectangle (corner radius CR tiles) pushed in
        # and out by broad noise (bends every ~25-40 tiles) plus a little fine noise, so it reads as a natural
        # coastline in wide curves: never a straight line along the frame, never a square corner.
        CR = 14.0 * self.S
        hw, hh = (cols - 1) / 2.0, (rows - 1) / 2.0
        def frame_dist(fr, fc):   # signed distance (tiles) to the rounded frame: < 0 inside
            qx = abs(fc - hw) - (hw - CR)
            qy = abs(fr - hh) - (hh - CR)
            return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - CR
        def coast_at(r, c):       # allowed distance past the rounded frame at this tile
            S = self.S
            broad = value_noise(r / (31.0 * S), c / (31.0 * S), self.seed + 101) * 0.6 + value_noise(r / (17.0 * S), c / (17.0 * S), self.seed + 211) * 0.4
            fine = value_noise(r / 3.1, c / 3.1, self.seed + 7)
            return (-6.0 + 14.0 * broad) * S + 2.0 * (fine - 0.5)
        for r in range(self.rows):
            for c in range(self.cols):
                fr, fc = r - M, c - M
                inside = 0 <= fr < rows and 0 <= fc < cols
                er, ec = min(rows - 1, max(0, fr)), min(cols - 1, max(0, fc))
                if inside:
                    P[r][c], PE[r][c], PY[r][c] = codes[fr][fc], elev[fr][fc], self.elevY[fr][fc]
                    # Erode frame-cut land near the frame into the same curved coast (only where the nearest
                    # frame edge cell is land, i.e. the atlas coast was cut off by the frame, not drawn).
                    if codes[fr][fc] != '.' and min(fr, fc, rows - 1 - fr, cols - 1 - fc) < 8 * self.S:
                        edge_r = 0 if fr < rows - 1 - fr else rows - 1
                        edge_c = 0 if fc < cols - 1 - fc else cols - 1
                        near_row_edge = min(fr, rows - 1 - fr) <= min(fc, cols - 1 - fc)
                        er2, ec2 = (edge_r, fc) if near_row_edge else (fr, edge_c)
                        if codes[er2][ec2] != '.' and frame_dist(fr, fc) > coast_at(r, c):
                            P[r][c], PE[r][c], PY[r][c] = '.', '.', None
                            eroded += 1
                    continue
                if codes[er][ec] == '.':
                    continue
                d = max(abs(fr - er), abs(fc - ec))
                reach = d if frame_dist(fr, fc) <= coast_at(r, c) else -1
                if d <= reach:
                    lvl = int(elev[er][ec]) if elev[er][ec] != '.' else 1
                    keep = 1 - min(1.0, d / (10.0 * self.S))
                    P[r][c] = codes[er][ec]
                    PE[r][c] = str(max(0, int(round(lvl * keep))))
                    PY[r][c] = SEA_Y + (self.elevY[er][ec] - SEA_Y) * keep if self.elevY[er][ec] is not None else SEA_Y + 4
                    extended += 1
        if extended or eroded:
            self.report['notes'].append(f'{self.name}: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners ({extended} tiles added, {eroded} removed).')
        self.elevated_water = [(r + M, c + M, wy) for r, c, wy in self.elevated_water]
        for ar in self.auto_rivers:
            ar['tiles'] = [(r + M, c + M) for r, c in ar['tiles']]
        self.codes, self.elev, self.elevY = P, PE, PY
        self.features = [['.'] * self.cols for _ in range(self.rows)]
        self.plan_towns()

    def plan_towns(self):
        """Each town's footprint (tiles; the same at every scale). Where the shorter distances make towns crowd, they are
        spread apart: crowded pairs push each other apart along the axis they already lie along (west stays west, north
        stays north), a little at a time, until every pair has a tile of open ground between footprints and two towns a
        route links have min_road tiles of road between their edges. Footprint tiles over water become low land (the
        town stays whole); a water town keeps open sea. A place with a city build keeps its whole square even where the
        original-scale map has sea under it, except a port's harbour side (port_shape). No town footprint is placed over a
        lake's water while a spot nearby is free of it (T-12)."""
        self.town_plan, self.town_shift, self.town_masks = {}, {}, {}
        shapes = {}   # town -> footprint offsets other than the plain square (a port city's harbour side, port_shape)
        lake_tiles = {(r, c) for r, c, _ in self.elevated_water}
        def foot(r0, c0, n, name):
            if self.ref_masks and name in self.ref_masks:   # exactly the footprint the town has at REF_TPU
                return [(r0 + a, c0 + b) for a, b in self.ref_masks[name]]
            if name in shapes:
                return [(r0 + a, c0 + b) for a, b in shapes[name]]
            cells = [(r, c) for r in range(r0, r0 + n) for c in range(c0, c0 + n)]
            cells += [(r0 + dr, c0 + dc) for dr, dc in TOWN_GROWTH.get(name, []) if (r0 + dr, c0 + dc) not in cells]
            return cells
        links = set()   # pairs of towns a route runs between: consecutive towns along its line (within 0.12 units of it)
        for m, xoff in self.regions:
            for rt in m['routes']:
                pts, along, seq = rt['pts'], 0.0, []
                for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
                    L = math.hypot(x1 - x0, y1 - y0) or 1e-9
                    for t in m['towns']:
                        u = max(0.0, min(1.0, ((t['x'] - x0) * (x1 - x0) + (t['y'] - y0) * (y1 - y0)) / (L * L)))
                        if math.hypot(x0 + (x1 - x0) * u - t['x'], y0 + (y1 - y0) * u - t['y']) <= 0.12:
                            seq.append((along + u * L, t['name']))
                    along += L
                order = [nm for _, nm in sorted(seq)]
                order = [nm for i, nm in enumerate(order) if i == 0 or nm != order[i - 1]]
                links.update(frozenset(pr) for pr in zip(order, order[1:]) if pr[0] != pr[1])
        self.town_links = links
        towns = []   # (region, xoff, town, n, atlas anchor r0, c0, offsets)
        for m, xoff in self.regions:
            for t in m['towns']:
                n = town_size(t)
                cr, cc = self.tile_of(t['x'] + xoff, t['y'])
                r0, c0 = cr - (n - 1) // 2, cc - (n - 1) // 2
                shape = self.port_shape(t['name'], r0, c0, n)
                if shape:
                    shapes[t['name']] = shape
                offs = [(r - r0, c - c0) for r, c in foot(r0, c0, n, t['name'])]
                towns.append((m['name'], xoff, t, n, r0, c0, offs))
        need = lambda a, b: max(1, self.min_road) if frozenset((a, b)) in links else 1   # tiles of ground between edges
        box = {t['name']: (min(r for r, _ in o), max(r for r, _ in o), min(c for _, c in o), max(c for _, c in o)) for _, _, t, _, _, _, o in towns}
        def gaps(na, pa, nb, pb):   # tiles strictly between the two footprints' boxes along rows / columns (negative: overlap)
            ra, rb = box[na], box[nb]
            gr = max(pb[0] + rb[0] - (pa[0] + ra[1]), pa[0] + ra[0] - (pb[0] + rb[1])) - 1
            gc = max(pb[1] + rb[2] - (pa[1] + ra[3]), pa[1] + ra[2] - (pb[1] + rb[3])) - 1
            return gr, gc
        # Towns whose atlas spot is on a small island (at most 400 tiles at the original scale), read from the atlas grid so
        # it is the same island at every scale (at the test scale Dewford's coarse island touches the mainland): spreading
        # leaves them be
        size_of = {}
        for g in components([(r, c) for r in range(len(self.agrid)) for c in range(len(self.agrid[0])) if self.agrid[r][c] != 'O']):
            for x in g:
                size_of[x] = len(g)
        island = {t['name'] for _, xoff_, t, _, _, _, _ in towns
                  if t['kind'] != 'water town' and size_of.get((int(t['y'] * 8), int((t['x'] + xoff_) * 8)), 10 ** 9) <= 400 * (8 / REF_TPU) ** 2}
        if island:
            self.report['notes'].append(f"{self.name}: island towns kept on their islands when crowded towns spread: {', '.join(sorted(island))}.")
        # 1. spread crowded towns apart (floating positions), each step a quarter of the shortfall per town
        pos = {t['name']: [float(r0), float(c0)] for _, _, t, _, r0, c0, _ in towns}
        names = [t['name'] for _, _, t, _, _, _, _ in towns]
        for _ in range(400):
            moved = False
            for i in range(len(names)):
                for j in range(i + 1, len(names)):
                    na, nb = names[i], names[j]
                    gr, gc = gaps(na, pos[na], nb, pos[nb])
                    want = need(na, nb)
                    if max(gr, gc) >= want:
                        continue
                    ax = 0 if gr >= gc else 1          # push along the axis they are already apart on
                    d = (want - max(gr, gc)) / 4 + 0.05
                    sgn = 1 if pos[nb][ax] + (box[nb][0 if ax == 0 else 2] + box[nb][1 if ax == 0 else 3]) / 2 >= \
                        pos[na][ax] + (box[na][0 if ax == 0 else 2] + box[na][1 if ax == 0 else 3]) / 2 else -1
                    # An island town (Dewford, Cinnabar...) stays on its island: the mainland town takes the whole push.
                    # (T-12: the city builds' larger footprints rippled down Hoenn's south coast and pushed Dewford off its
                    # island at the test scale, 179 blocks from where Route 105-106 comes ashore.)
                    ia, ib = na in island, nb in island
                    pos[na][ax] -= sgn * d * (0 if ia and not ib else 2 if ib and not ia else 1)
                    pos[nb][ax] += sgn * d * (0 if ib and not ia else 2 if ia and not ib else 1)
                    moved = True
            if not moved:
                break
        # 2. whole tiles, island towns first (they keep their spot), then in atlas order; a small search fixes what rounding broke
        placed = []
        inside = lambda cells: all(1 <= r < self.rows - 1 and 1 <= c < self.cols - 1 for r, c in cells)
        for region, xoff, t, n, ar0, ac0, offs in sorted(towns, key=lambda e: e[2]['name'] not in island):
            name = t['name']
            def clash(cells):
                for nm in placed:
                    g = need(nm, name)
                    if min(max(abs(r - a), abs(c - b)) for r, c in cells for a, b in self.town_plan[nm][3]) <= g:
                        return nm
                return None
            base = (int(round(pos[name][0])), int(round(pos[name][1])))
            best = None
            atlas_cells = {nm: foot(r_, c_, n_, nm) for _, _, tt, n_, r_, c_, _ in towns for nm in [tt['name']]}
            mine = atlas_cells[name]
            short = [(min(max(abs(r - a), abs(c - b)) for r, c in mine for a, b in atlas_cells[nm]) - 1 - need(nm, name), nm)
                     for nm in atlas_cells if nm != name]
            why = min(short)[1] if short and min(short)[0] < 0 else None   # the town it crowds most at the atlas spots
            # Kept off lakes: the places whose footprint grew to fit their city build (T-12). Other towns over a lake keep their
            # spot and get a warning (build_places, the lakes).
            on_lake = lambda cells: bool(build_tiles(name)) and any(x in lake_tiles for x in cells)
            def search(avoid_lake):
                for k in range(0, 13):
                    shifts = sorted({(a, b) for a in range(-k, k + 1) for b in range(-k, k + 1) if max(abs(a), abs(b)) == k},
                                    key=lambda d: (math.hypot(base[0] + d[0] - ar0, base[1] + d[1] - ac0)
                                                   + 0.6 * sum(1 for r, c in foot(base[0] + d[0], base[1] + d[1], n, name)
                                                               if not self.is_land(r, c)) * (t['kind'] != 'water town'),   # stay on land
                                                   math.hypot(*d)))
                    for d in shifts:
                        cells = foot(base[0] + d[0], base[1] + d[1], n, name)
                        if inside(cells) and not clash(cells) and not (avoid_lake and on_lake(cells)):
                            return (base[0] + d[0] - ar0, base[1] + d[1] - ac0)
                return None
            best = search(True)
            plain = search(False)   # where it would stand if lakes didn't count
            # Off the lake by at most LAKE_NUDGE tiles: further (Hearthome went 4 rows south into the Great Marsh at the test
            # scale) it stays where it was, with a warning.
            if best is None or (plain is not None and max(abs(best[0] - plain[0]), abs(best[1] - plain[1])) > LAKE_NUDGE):
                best = plain
                if best is not None:
                    self.report['warnings'].append(f"{region}: {name}'s footprint covers a lake's water: no spot within {LAKE_NUDGE} tiles is clear of it (T-12).")
            best = best or (0, 0)
            off_lake = plain is not None and best != plain
            if best != (0, 0):
                near = why or '?'
                road = frozenset((near, name)) in links and self.min_road > 1
                self.report.setdefault('nudges', []).append((region, name, best, 'a lake' if off_lake else near, road and not off_lake))
                self.report['notes'].append(f"{region}: {name} nudged {best[0]:+d} rows, {best[1]:+d} columns (tiles) " + (
                    "to keep its footprint off a lake's water." if off_lake else
                    (f"to keep {self.min_road} tiles of road" if road else "to keep a tile of open ground") + f" from {near} at this scale."
                    if why else "along with the crowded towns spread around it at this scale."))
                self.town_shift[(round(t['x'] + xoff, 6), round(t['y'], 6))] = (best[1] / self.tpu, best[0] / self.tpu)
            r0, c0 = ar0 + best[0], ac0 + best[1]
            cells = foot(r0, c0, n, name)
            self.town_plan[name] = (r0, c0, n, cells)
            placed.append(name)
            water_town = t['kind'] == 'water town'
            # A city with a build keeps its whole footprint (its harbour side already cut back by port_shape): the sea under
            # it becomes low land at every scale, the original one included, so the build and its band fit (T-12).
            whole = not water_town and bool(build_tiles(name))
            self.town_masks[name] = sorted((r - r0, c - c0) for r, c in cells
                                           if 0 <= r < self.rows and 0 <= c < self.cols and (whole or self.is_land(r, c) != water_town))
            if water_town or (not self.ref_masks and not whole):
                continue
            for r, c in cells:   # a coastal town keeps its whole footprint: water under it becomes low land
                if self.codes[r][c] == '.':
                    near_c = Counter(self.codes[a][b] for a in range(r - 2, r + 3) for b in range(c - 2, c + 3)
                                     if 0 <= a < self.rows and 0 <= b < self.cols and self.codes[a][b] not in ('.', '~'))
                    self.codes[r][c] = near_c.most_common(1)[0][0] if near_c else '~'
                    self.elev[r][c], self.elevY[r][c] = '1', SEA_Y + 4
                    self.report.setdefault('town_land', Counter())[name] += 1

    def port_shape(self, name, r0, c0, n):
        """A coastal city with a build: its port comes first (maintainer, 2026-12-05: "it's okay if they get carved out a
        little bit in order to make space for their ports"). On a harbour side the footprint ends at the build's own edge,
        with no band there, so the harbour opens onto the sea and not onto a strip of filled land. Harbour sides: the
        PORT_TOWNS side (the converter's harbour basin and pier) and the side the build's own harbour water opens on
        (build_harbour_side). Cities.plan centres the build on the footprint, so across each such axis the footprint keeps
        ceil(build extent / TILE) of its n tiles: the band goes on both ends of that axis. Which strip of the square is kept is
        read from the original-scale coast: as much water just past the harbour edge, then as much land under the town, as
        possible (the square slides inland). Offsets from (r0, c0), or None for the plain square. Worked out at the original
        scale only; other scales carry the footprint over (ref_masks)."""
        meta = city_build_meta(name)
        if not meta or self.ref_masks:
            return None
        sides = []
        if name in PORT_TOWNS:
            sides.append(PORT_TOWNS[name]['side'])
        # The build's own harbour (Goldenrod's is on its west side, off any PORT_TOWNS entry), for a city on the coast: sea
        # under the square or in the tile ring round it at the original scale. Inland, a build's harbour water stays as built.
        ring = [(r, c) for r in range(r0 - 1, r0 + n + 1) for c in range(c0 - 1, c0 + n + 1)]
        hs = build_harbour_side(name) if name in PORT_TOWNS or any(not self.is_land(r, c) for r, c in ring) else None
        if hs and hs not in sides:
            sides.append(hs)
        keep = {0: range(n), 1: range(n)}   # rows, columns kept (offsets)
        for side in sides:
            dr, dc = PORT_SIDES[side]
            ax = 1 if dc else 0
            if len(keep[ax]) < n:
                continue   # this axis is already cut (the port and the build's harbour on opposite sides)
            extent = meta['size'][0] if ax else meta['size'][2]   # the build's width across this side (built unturned)
            k = min(n, int(math.ceil(extent / TILE)))
            if k >= n:
                continue
            best = None
            for o in range(n - k + 1):
                rows = range(o, o + k) if ax == 0 else keep[0]
                cols = range(o, o + k) if ax == 1 else keep[1]
                cells = {(r0 + a, c0 + b) for a in rows for b in cols}
                front = {(r + dr, c + dc) for r, c in cells} - cells
                score = (2 * sum(1 for f in front if not self.is_land(*f)) + sum(1 for x in cells if self.is_land(*x)), -abs(o - (n - k) / 2))
                if best is None or score > best[0]:
                    best = (score, range(o, o + k))
            keep[ax] = best[1]
            self.report['notes'].append(f"{name}: footprint cut back to its build on the {side} (harbour) side, "
                                        f"{len(keep[0])} x {len(keep[1])} of its {n} x {n} tiles (T-12).")
        if len(keep[0]) == n and len(keep[1]) == n:
            return None
        return [(a, b) for a in keep[0] for b in keep[1]]

    def bed_at(self, x, y):
        """Planned ground Y (bedY) at atlas point (x, y) of the combined frame, or None (sea / outside)."""
        r, c = int(y * 8), int(x * 8)
        if not (0 <= r < len(self.abed) and 0 <= c < len(self.abed[0])) or self.agrid[r][c] == 'O':
            return None
        return self.abed[r][c]

    def shift_pt(self, x, y):
        """A route point at a nudged town's atlas spot follows the town."""
        d = self.town_shift.get((round(x, 6), round(y, 6)))
        return (x + d[0], y + d[1]) if d else (x, y)

    # ---------------------------------------------------------------- places
    def tile_of(self, x, y):
        return int(math.floor(y * self.tpu)) + self.M, int(math.floor(x * self.tpu)) + self.M

    def lt(self, pts):
        """line_tiles in padded tile coordinates, clipped to the grid."""
        return [(r + self.M, c + self.M) for r, c in line_tiles(pts, self.tpu)
                if 0 <= r + self.M < self.rows and 0 <= c + self.M < self.cols]

    def is_land(self, r, c):
        return 0 <= r < self.rows and 0 <= c < self.cols and self.codes[r][c] != '.'

    def build_places(self, legend):
        tpu = self.tpu
        self.towns, self.routes, self.caves, self.caverns, self.rivers, self.landmarks = [], [], [], [], [], []
        self.sea_routes = []   # Surf routes for gen/SeaRoutes: kind 'sea', pts = continuous [row, col] tile coordinates (0-based)
        town_tiles = {}
        used_structures = set()
        self.town_cells = {}
        self.story = []   # (region, structure, town, how) for the report
        for m, xoff in self.regions:
            region = m['name']
            # --- towns
            for t in m['towns']:
                on_water = t['kind'] == 'water town'   # a floating village (Pacifidlog): sea tiles, no land raised
                r0, c0, n, plan = self.town_plan[t['name']]   # plan_towns: the footprint, nudged if towns crowd
                cr, cc = r0 + (n - 1) // 2, c0 + (n - 1) // 2
                square = {(r, c) for r in range(r0, r0 + n) for c in range(c0, c0 + n)}
                cells = [(r, c) for r, c in plan if (r, c) in square and
                         ((0 <= r < self.rows and 0 <= c < self.cols and not self.is_land(r, c)) if on_water else self.is_land(r, c))]
                grown = [(r, c) for r, c in plan if (r, c) not in square and self.is_land(r, c)] if not on_water else []
                if grown:
                    cells += [g for g in grown if g not in cells]
                    self.report['notes'].append(f"{region}: {t['name']} grows by {len(grown)} tiles for its story building (TOWN_GROWTH).")
                if not cells:
                    self.report['skipped'].append(f"{region}: {t['name']} has " + ('no open sea' if on_water else 'no land') + " under it at this scale.")
                    continue
                if on_water:
                    for r, c in cells:
                        self.features[r][c] = 'T'
                        town_tiles[(r, c)] = t['name']
                    village = [v.replace('{S}', 'small') for v in VILLAGE_STYLE.get(t['name'], ['joshie:village_ocean'])]
                    self.town_cells[t['name']] = cells
                    # No gym (Pacifidlog has none in the games); Cobble Regions adds a Pokemon Center and mart if the village has none.
                    own_center = FLOATING_TOWN_CENTER.get(t['name'])
                    self.towns.append({'name': t['name'], 'kind': t['kind'], 'onWater': True, 'maxBuildings': 0,
                                       'require': (['pokemart|department_store'] if own_center else ['pokecenter|nurse_joy', 'pokemart|department_store']),
                                       'cells': [[r + 1, c + 1] for r, c in cells], 'village': village,
                                       'gym': [GYMS[t['name']]] if t['name'] in GYMS else None,
                                       'buildings': [[own_center]] if own_center else [], 'allow': [], 'region': region})
                    self.report['notes'].append(f"{region}: {t['name']} is a floating town on {len(cells)} sea tiles ({', '.join(village)}); no land raised.")
                    continue
                ground_key = t.get('biome') or self.codes[cr][cc]
                gid = self.biome_id(ground_key) if ground_key in self.B else 'minecraft:plains'
                if gid not in FLAT_TOWN_BIOMES:
                    fam = self.family(ground_key) if ground_key in self.B else 'grass'
                    gid = 'minecraft:snowy_plains' if fam == 'cold' else 'minecraft:desert' if fam == 'dry' else 'minecraft:meadow' if fam == 'floral' else 'minecraft:plains'
                gid = TOWN_BIOME.get(t['name'], gid)
                tcode = 't:' + gid.split(':')[1]
                legend[tcode] = {'biome': gid}
                lv = min(int(self.elev[r][c]) if self.elev[r][c] != '.' else 1 for r, c in cells)
                for r, c in cells:
                    self.codes[r][c] = tcode
                    self.elev[r][c] = str(min(lv, 3))
                    self.features[r][c] = 'T'
                    town_tiles[(r, c)] = t['name']
                # Mega Mart by city size: every big city gets the department-store village; themes only below that.
                village = []
                if t['name'] not in BIG_CITIES:   # the town's own look first (see VILLAGE_STYLE); BCA below as the fallback
                    # CTOV's large villages for cities and for towns with a gym or big buildings (10+ houses beside them).
                    size = 'large' if t['kind'] in ('city', 'version site') or t['name'] in GYMS or has_big_building(t['name']) or t['name'] in STORY_BUILDINGS else 'small'
                    village += [v.replace('{S}', size) for v in VILLAGE_STYLE.get(t['name'], [])]
                if t['name'] in BIG_CITIES:
                    village.append('bca:village/default_large')
                elif t['name'] in THEMED_VILLAGE:
                    village.append(THEMED_VILLAGE[t['name']])
                elif t['kind'] == 'city':
                    village.append('bca:village/default_mid')
                elif t['name'] in SMALL_VILLAGE:   # short of 10 houses, Cobble Regions adds copies of its own houses
                    village.append('bca:village/default_small')
                else:   # BCA's mid village first: its small one rarely has 10 houses
                    village += ['bca:village/default_mid', 'bca:village/default_small']
                village.append('set:minecraft:villages')
                gym = GYMS.get(t['name'])
                story = [b for b in STORY_BUILDINGS.get(t['name'], []) if b not in used_structures]
                buildings = [[b] for b in TOWN_BUILDINGS.get(t['name'], [])] + [[b] for b in story]
                used_structures.update(b[0] for b in buildings)
                # Building caps (counting Pokemon Center, store and gym): towns 10-12, cities 12-15, big cities none.
                # Cobble Regions re-rolls each village until it has at least MIN_TOWN_BUILDINGS (10) inside the town.
                # Story buildings come on top, so they never take the place of the town's ordinary houses.
                hsh = sum(map(ord, t['name']))
                # Towns with their own look (VILLAGE_STYLE) aren't capped either: their streets are laid out for all their
                # houses (a cap left dead-end streets), and Cobble Regions cuts them at the town edge instead.
                cap = 0 if t['name'] in BIG_CITIES or t['name'] in VILLAGE_STYLE else (12 + hsh % 4) if t['kind'] in ('city', 'version site') else (10 + hsh % 3)

                if t['name'] in TOWN_MAX_BUILDINGS:
                    cap = TOWN_MAX_BUILDINGS[t['name']]
                if cap and story:
                    cap += len(story)
                    self.report['notes'].append(f"{region}: {t['name']} building cap raised by {len(story)} for its story building(s) ({', '.join(story)}).")
                self.town_cells[t['name']] = cells
                # Every town must have a Pokemon Center and a mart; big cities the department store (Mega Mart).
                require = ['pokecenter|nurse_joy', 'pokemart|department_store'] + (['department_store'] if t['name'] in BIG_CITIES else [])
                self.towns.append({'name': t['name'], 'kind': 'big city' if t['name'] in BIG_CITIES else t['kind'], 'maxBuildings': cap, 'require': require,
                                   **({'centre': [r0 + n / 2 + 1, c0 + n / 2 + 1]} if grown else {}),
                                   'cells': [[r + 1, c + 1] for r, c in cells], 'village': village,
                                   'gym': [gym] if gym else None, 'buildings': buildings, 'allow': [],
                                   **({'city': city_build(t['name'])} if city_build(t['name']) else {}),
                                   'region': region})
                if city_build(t['name']):
                    self.report['notes'].append(f"{region}: {t['name']} uses the city build {city_build(t['name'])} instead of its village.")
                if t['name'] == 'Pallet':
                    self.spawn = ((c0 + n / 2) * TILE, (r0 + n / 2) * TILE)
            self.make_ports(region, town_tiles)   # PORT_TOWNS: shore on the sea side, pier, ship, lighthouse
            # --- route stretches the games make caves (routes[].throughCave): the cave part becomes a tunnel route
            routes_here = []
            for rt in m['routes']:
                cave_name = rt.get('throughCave')
                cs = next((c for c in m['caveSystems'] if c['name'] == cave_name), None) if cave_name else None
                if not cs or rt['mode'] != 'land':
                    if cave_name and not cs:
                        self.report['notes'].append(f"{region}: throughCave '{cave_name}' not found for {rt['name']}.")
                    routes_here.append(rt)
                    continue
                oid = int(cs['id'][1:])
                foot = [((c + 0.5) / 8 - xoff, (r + 0.5) / 8) for r in range(len(self.aowner)) for c in range(len(self.aowner[0]))
                        if self.aowner[r][c] == (region, oid)]
                # the route as a dense polyline, each point marked if it is near the cave
                dense = []
                for p0, p1 in zip(rt['pts'], rt['pts'][1:]):
                    n = max(1, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) / 0.02))
                    for k in range(n):
                        dense.append((p0[0] + (p1[0] - p0[0]) * k / n, p0[1] + (p1[1] - p0[1]) * k / n))
                dense.append(tuple(rt['pts'][-1]))
                near = [any(math.hypot(x - fx, y - fy) < ROUTE_CAVE_REACH for fx, fy in foot) for x, y in dense]
                if not any(near):
                    self.report['notes'].append(f"{region}: route {rt['name']} does not pass {cave_name}; left on the surface.")
                    routes_here.append(rt)
                    continue
                i0, i1 = near.index(True), len(near) - 1 - near[::-1].index(True)
                arc = [0.0]
                for q0, q1 in zip(dense, dense[1:]):
                    arc.append(arc[-1] + math.hypot(q1[0] - q0[0], q1[1] - q0[1]))
                if arc[i0] < ROUTE_CAVE_STUB: i0 = 0
                if arc[-1] - arc[i1] < ROUTE_CAVE_STUB: i1 = len(dense) - 1
                def thin(seg):   # keep the corners of the original line, plus the ends
                    out = [seg[0]]
                    for q in seg[1:-1]:
                        if any(math.hypot(q[0] - c[0], q[1] - c[1]) < 1e-6 for c in rt['pts']): out.append(q)
                    out.append(seg[-1])
                    return [list(q) for q in out]
                if i0 > 0: routes_here.append({**rt, 'pts': thin(dense[:i0 + 1])})
                routes_here.append({**rt, 'name': rt['name'] + ' / ' + cave_name.split(' \u00b7')[0], 'mode': 'tunnel', 'pts': thin(dense[i0:i1 + 1])})
                if i1 < len(dense) - 1: routes_here.append({**rt, 'name': rt['name'] + ' (2)', 'pts': thin(dense[i1:])})
                self.report['notes'].append(f"{region}: the {cave_name} stretch of route {rt['name']} is a cave route (throughCave).")
            m = {**m, 'routes': routes_here}
            # --- tunnels (cave routes)
            tunnel_names = []
            for rt in m['routes']:
                if rt['mode'] != 'tunnel':
                    continue
                pts = [self.shift_pt(x + xoff, y) for x, y in rt['pts']]
                path = self.lt(pts)
                if len(path) < 2:
                    continue
                name = rt['name']
                tunnel_names.append(name.lower())
                for i, (r, c) in enumerate(path):
                    if (r, c) in town_tiles:
                        continue
                    self.features[r][c] = 'E' if i in (0, len(path) - 1) else 'C'
                under = [int(self.elev[r][c]) for r, c in path[1:-1] if self.elev[r][c] != '.']
                high = sum(1 for v in under if v >= 5)
                if under and high < len(under) * 0.6:
                    self.report['notes'].append(f"{region}: tunnel '{name}' mostly runs under low ground ({high}/{len(under)} tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.")
                style = self.cave_style(m, name)
                self.caves.append({'name': name, 'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                                   'path': [[r + 1, c + 1] for r, c in path], 'width': 9, 'style': style, 'region': region})
            # --- caverns (named caves that aren't route tunnels)
            for cs in m['caveSystems']:
                key = ' '.join(cs['name'].lower().split(' ')[:2 if cs['name'].lower().split(' ')[0] in ('mt.', 'mt', 'mount') else 1])
                if any(key in tn or tn.split('/ ')[-1].strip() in cs['name'].lower() for tn in tunnel_names):
                    continue
                oid = int(cs['id'][1:])
                # The cave's shape at REF_TPU (its size in blocks), centred on where the cave lies at this scale.
                F = REF_TPU
                full = []
                for fr in range(int(math.ceil(self.h * F))):
                    for fc in range(int(math.ceil(self.w * F))):
                        ac, ar = int((fc + 0.5) / F * 8), int((fr + 0.5) / F * 8)
                        if 0 <= ar < len(self.aowner) and 0 <= ac < len(self.aowner[0]) and self.aowner[ar][ac] == (region, oid):
                            full.append((fr, fc))
                if not full:
                    continue
                mr, mc = sum(r for r, _ in full) / len(full), sum(c for _, c in full) / len(full)
                rr0, cc0 = int(round(mr)), int(round(mc))
                nr, nc = int(round(mr * tpu / F)), int(round(mc * tpu / F))
                cells = sorted({(nr + r - rr0 + self.M, nc + c - cc0 + self.M) for r, c in full
                                if 0 <= nr + r - rr0 + self.M < self.rows and 0 <= nc + c - cc0 + self.M < self.cols})
                floors, beds = [], []
                for fr, fc in full:
                    ac, ar = int((fc + 0.5) / F * 8) - int(round(xoff * 8)), int((fr + 0.5) / F * 8)
                    f = m['cavePlan']['floorY'][ar][ac] if 0 <= ar < m['rows'] and 0 <= ac < m['cols'] else None
                    b = m['elevation']['bedY'][ar][ac] if 0 <= ar < m['rows'] and 0 <= ac < m['cols'] else None
                    if f is not None and b is not None:
                        floors.append(f); beds.append(b)
                depth = int(statistics.median([b - f for b, f in zip(beds, floors)])) if floors else 30
                height = int(m['cavePlan'].get('chamberHeightBlocks') or 12)
                self.caverns.append({'name': cs['name'], 'cells': [[r + 1, c + 1] for r, c in cells], 'depth': max(12, min(120, depth)),
                                     'height': height, 'style': self.cave_style(m, cs['name']), 'structure': None, 'region': region,
                                     'kind': cs['kind']})
            # --- roads
            for rt in m['routes']:
                if rt['mode'] not in ('land', 'bridge'):
                    if rt['mode'] in ('water', 'ferry'):
                        for r, c in self.lt([(x + xoff, y) for x, y in rt['pts']]):
                            if self.features[r][c] == '.' and self.codes[r][c] == '.':
                                self.features[r][c] = 'W'
                        # The route's own line from the atlas (between its towns), for the seabed waymarkers.
                        spts = [self.shift_pt(x + xoff, y) for x, y in rt['pts']]
                        self.sea_routes.append({'name': f"Route {rt['name']}", 'kind': 'sea', 'region': region,
                                                'pts': [[round(y * self.tpu + self.M, 3), round(x * self.tpu + self.M, 3)] for x, y in spts]})
                    continue
                pts = [self.shift_pt(x + xoff, y) for x, y in rt['pts']]
                # Natural roads: round the atlas's right-angle corners and let the road wander a little.
                # Points inside towns stay pinned so the road still runs into each town.
                def in_town(p):
                    return self.tile_of(*p) in town_tiles
                def keep(px, py):
                    r, c = self.tile_of(px, py)
                    return 0 <= r < self.rows and 0 <= c < self.cols and self.codes[r][c] != '.'
                pieces, cur = [], [pts[0]]
                for p in pts[1:]:
                    cur.append(p)
                    if in_town(p):
                        pieces.append(cur); cur = [p]
                if len(cur) > 1:
                    pieces.append(cur)
                smooth = []
                for k, piece in enumerate(pieces):
                    curve = meander(chaikin(piece), self.seed + sum(map(ord, rt['name'])) * 31 + k, keep=keep)
                    if rt['mode'] == 'land':
                        curve, moved = seek_valley(curve, lambda x, y: self.bed_at(x, y), keep)
                        if moved * tpu * TILE >= 40:
                            self.report['notes'].append(f"{region}: Route {rt['name']} bent through lower ground (up to {moved * tpu * TILE:.0f} blocks, VALLEY_SEEK).")
                    smooth.extend(curve if not smooth else curve[1:])
                path = self.lt(smooth)
                # Split at towns: each stretch between towns is its own road, joining the town edges.
                seg, part = [], 0
                def flush(seg, part):
                    if not seg:
                        return part
                    part += 1
                    label = f"Route {rt['name']}" if part == 1 else f"Route {rt['name']} ({part})"
                    for r, c in seg:
                        if self.features[r][c] == '.':
                            self.features[r][c] = 'R'
                    self.routes.append({'name': label, 'kind': 'road', 'path': [[r + 1, c + 1] for r, c in seg],
                                        'width': 12, 'bridge': rt['mode'] == 'bridge', 'region': region})
                    return part
                # No roads on the open sea: a land route that crosses 2+ ocean tiles in a row is cut there
                # (the crossing is a Surf stretch). Single ocean tiles are coastline jags and stay bridged.
                # Routes the atlas marks as bridges (e.g. Skyarrow Bridge) keep their crossing.
                sea_break = set()
                if rt['mode'] != 'bridge':
                    i = 0
                    while i < len(path):
                        j = i
                        while j < len(path) and self.codes[path[j][0]][path[j][1]] == '.' and path[j] not in town_tiles:
                            j += 1
                        if j - i >= 2:
                            sea_break.update(range(i, j))
                            self.report['notes'].append(f"{region}: Route {rt['name']} crosses {j - i} tiles of open sea; no road there.")
                        i = max(j, i + 1)
                # Each Surf stretch of a land route is a sea route too (from the coast tile before it to the one after).
                runs, cur = [], []
                for i in range(len(path)):
                    if i in sea_break:
                        cur.append(i)
                    elif cur:
                        runs.append(cur); cur = []
                if cur:
                    runs.append(cur)
                for k, run in enumerate(runs):
                    a, b = max(0, run[0] - 1), min(len(path) - 1, run[-1] + 1)
                    self.sea_routes.append({'name': f"Route {rt['name']} (Surf{'' if k == 0 else ' ' + str(k + 1)})", 'kind': 'sea', 'region': region,
                                            'pts': [[path[j][0] + 0.5, path[j][1] + 0.5] for j in range(a, b + 1)]})
                for i, p in enumerate(path):
                    if p in town_tiles or i in sea_break:
                        part = flush(seg if len(seg) >= 2 or p in town_tiles else [], part); seg = []
                        if i in sea_break:
                            r, c = p
                            if self.features[r][c] == '.':
                                self.features[r][c] = 'W'
                    else:
                        seg.append(p)
                flush(seg, part)
            # --- rivers (only lowland ones: Cobble Regions rivers carve down to sea level)
            for rv in m['rivers']:
                path = self.lt([(x + xoff, y) for x, y in rv['pts']])
                if len(path) < 2:
                    continue
                def ground(t):
                    r, c = t
                    return SEA_Y - 2 if self.codes[r][c] == '.' else (self.elevY[r][c] if self.elevY[r][c] is not None else SEA_Y + 2)
                if ground(path[0]) < ground(path[-1]):
                    path = path[::-1]   # flow from the higher end to the lower
                samples = path[::2] + ([path[-1]] if (len(path) - 1) % 2 else [])
                pts_out, level = [], None
                for r, c in samples:
                    g = ground((r, c))
                    want = SEA_Y - 1 if self.codes[r][c] == '.' else g - 2   # water surface ~2 below the banks
                    level = want if level is None else min(level, want)       # never flows uphill
                    level = max(SEA_Y - 1, level)
                    pts_out.append([r + 1, c + 1, round(level, 1)])
                self.rivers.append({'name': rv['name'], 'points': pts_out, 'width': 8 if rv.get('estimated') else 10, 'region': region})
            # --- elevated lakes (water above sea level in the atlas), once per landmass
            if not getattr(self, '_lakes_done', False):
                self._lakes_done = True
                for i, ar in enumerate(self.auto_rivers):
                    pts = ar['tiles']
                    def g(t):
                        r, c = int(round(t[0])), int(round(t[1]))
                        r = min(self.rows - 1, max(0, r)); c = min(self.cols - 1, max(0, c))
                        return SEA_Y - 2 if self.codes[r][c] == '.' else (self.elevY[r][c] if self.elevY[r][c] is not None else SEA_Y + 2)
                    if g(pts[0]) < g(pts[-1]):
                        pts = pts[::-1]
                    pts = pts[::2] + ([pts[-1]] if (len(pts) - 1) % 2 else [])
                    out_pts, level = [], None
                    for r, c in pts:
                        want = g((r, c)) - 2
                        level = want if level is None else min(level, want)
                        level = max(SEA_Y - 1, level)
                        out_pts.append([round(r + 1, 2), round(c + 1, 2), round(level, 1)])
                    self.rivers.append({'name': f'{self.name} river {i + 1}', 'points': out_pts, 'width': ar['width'], 'region': region})
                groups = components([(r, c) for r, c, _ in self.elevated_water])
                levels = {(r, c): wy for r, c, wy in self.elevated_water}
                self.lakes = []
                ref_area = Counter()   # each original-scale lake goes to the group nearest its centre
                for ry, rx, n_ in getattr(self, 'ref_lakes', []):
                    if groups:
                        p_ = (ry * self.tpu + self.M, rx * self.tpu + self.M)
                        gap_ = lambda i: min(math.hypot(r + 0.5 - p_[0], c + 0.5 - p_[1]) for r, c in groups[i])
                        gi = min(range(len(groups)), key=gap_)
                        if gap_(gi) <= self.tpu:   # an original lake with no water near it here (over an atlas unit away) adds to no lake
                            ref_area[gi] += n_
                for gi, g in enumerate(groups):
                    g_all = g
                    g = [t for t in g if t not in town_tiles]
                    if not g:   # the whole lake lies under town footprints (T-12): no lake, and say so
                        self.report['warnings'].append(
                            f"{self.name}: elevated lake at Y {int(statistics.median(levels[t] for t in g_all))} ({len(g_all)} tiles"
                            + (f", {ref_area[gi]} at the original scale" if ref_area[gi] else '') + ") lies entirely under "
                            + ', '.join(sorted({town_tiles[t] for t in g_all})) + "; it is left out.")
                        continue
                    if len(g) < len(g_all):
                        self.report['warnings'].append(
                            f"{self.name}: town footprint over a lake: " + ', '.join(sorted({town_tiles[t] for t in g_all if t in town_tiles}))
                            + f" covers {len(g_all) - len(g)} of the {len(g_all)} tiles of the lake at Y {int(statistics.median(levels[t] for t in g_all))} (T-12).")
                    if len(g) < 2 and self.S >= 1:   # at a smaller scale one tile stands for several
                        continue
                    ys = [levels[t] for t in g]
                    if max(ys) - min(ys) > 6:
                        self.report['notes'].append(f'{self.name}: sloping water course of {len(g)} tiles (Y {min(ys)}-{max(ys)}) left to the river lines, not made a lake.')
                        continue
                    lvl = int(statistics.median(ys))
                    depth = 6 if len(g) / self.S ** 2 < 12 else 9
                    if self.S >= 1:
                        self.lakes.append({'name': f'Lake at Y {lvl}', 'cells': [[r + 1, c + 1] for r, c in g], 'level': lvl, 'depth': depth})
                    elif getattr(self, 'ref_lakes', None) and not ref_area[gi]:
                        continue   # its water belongs to an original lake already placed with a neighbouring group
                    else:   # a round lake 2 blocks under the ground round its rim (fits whatever ground is there)
                        # lakes are wilderness: the original lake's area scaled with the map (S²), so it keeps the games'
                        # proportion to its surroundings; water 2 blocks under the ground round it
                        rad = math.sqrt((ref_area[gi] or len(g) / self.S ** 2) * self.S ** 2 * TILE * TILE / math.pi)
                        cr_ = sum(r for r, _ in g) / len(g) + 1; cc_ = sum(c for _, c in g) / len(g) + 1
                        lake = {'name': f'Lake at Y {lvl}', 'circle': [round(cr_, 2), round(cc_, 2), int(rad)], 'below': 2, 'depth': depth}
                        ly, lx = (cr_ - 1 - self.M + 0.5) / self.tpu, (cc_ - 1 - self.M + 0.5) / self.tpu - xoff
                        for tw_region, (tx, ty), tw_name, tw_opt in LAKE_TWEAKS:
                            if tw_region == region and math.hypot(lx - tx, ly - ty) < 0.6:
                                lake['name'] = tw_name; lake.update(tw_opt)
                        if not self.keep_lake_off_towns(lake, town_tiles):
                            continue
                        self.lakes.append(lake)
                        # T-12: the round lake must not reach under a town (its centre is in tile units, 1-based)
                        cr_, cc_, rad = lake['circle']   # as keep_lake_off_towns left it
                        lr_, lc_, lt_ = cr_ - 0.5, cc_ - 0.5, rad / TILE   # centre in tile units from the grid corner
                        under = sorted({nm for (r, c), nm in town_tiles.items()
                                        if math.hypot(max(c - lc_, 0, lc_ - (c + 1)), max(r - lr_, 0, lr_ - (r + 1))) < lt_})
                        if under:
                            self.report['warnings'].append(f"{self.name}: town footprint over a lake: {', '.join(under)} reaches into "
                                                           f"{lake['name']} (round lake, {int(rad)} blocks across its radius) (T-12).")
            # --- legendary sites and leagues
            for p in m['legendary']['points']:
                sid = LEGENDARY.get((region, p['code']))
                if not sid:
                    continue
                if sid in used_structures:
                    continue
                used_structures.add(sid)
                mv = LEGENDARY_MOVES.get((region, p['code']))
                if mv:   # moved off its atlas spot: on a small island raised out at sea there
                    mx, my, mname = mv[:3]
                    mopt = mv[3] if len(mv) > 3 else {}
                    r_, c_ = self.tile_of(mx + xoff, my)
                    spot = self.make_islet(r_, c_, mname, region) or (r_, c_)
                    if mopt.get('volcano'):   # a volcanic peak: wider island, rising to the summit where the shrine stands
                        for rr in range(spot[0] - 2, spot[0] + 3):
                            for cc in range(spot[1] - 2, spot[1] + 3):
                                d = max(abs(rr - spot[0]), abs(cc - spot[1]))
                                if not (0 <= rr < self.rows and 0 <= cc < self.cols) or (d == 2 and value_noise(rr * 0.9, cc * 0.9, self.seed + 7) < 0.45):
                                    continue
                                lv = (6, 4, 2)[d]
                                if self.codes[rr][cc] in ('.', '~') or int(self.elev[rr][cc] if self.elev[rr][cc] != '.' else 0) < lv:
                                    self.codes[rr][cc] = '~' if self.codes[rr][cc] == '.' else self.codes[rr][cc]
                                    self.elev[rr][cc] = str(lv)
                                    self.elevY[rr][cc] = level_mid_y(lv)
                    self.features[spot[0]][spot[1]] = 'L'
                    self.landmarks.append({'name': mname, 'cells': [[spot[0] + 1, spot[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})
                    self.report['notes'].append(f"{region}: {p['name']} ({sid}) moved to {mname} (LEGENDARY_MOVES).")
                    continue
                self.place_landmark(p['name'], p['x'] + xoff, p['y'], sid, region, town_tiles)
            for lm_ in m['landmarks']:
                sids = LEAGUES.get((region, lm_['name']))
                for k, sid in enumerate([sids] if isinstance(sids, str) else (sids or [])):
                    if sid not in used_structures:
                        used_structures.add(sid)
                        self.place_landmark(lm_['name'] + ('' if k == 0 else f" ({sid.split(':')[1].replace('_', ' ').title()})"),
                                            lm_['x'] + xoff, lm_['y'], sid, region, town_tiles)
            # --- story locations: buildings inside their town, outposts just outside it
            region_towns = {t['name'] for t in self.towns if t['region'] == region}
            for tname in region_towns:
                for b in STORY_BUILDINGS.get(tname, []):
                    self.story.append((region, b, tname, 'on its city plot (or beside the city if too big)' if city_build(tname)
                                       else 'swapped into the village (or beside it if too big)'))
            for sid, (tname, name, hint) in STORY_LANDMARKS.items():
                if tname in region_towns and sid not in used_structures:
                    used_structures.add(sid)
                    self.place_near_town(name, tname, hint, sid, region, town_tiles)
            # --- ruins, cave dressing and other non-legendary landmarks
            self.place_ruins(m, region, xoff, town_tiles, used_structures)
        self.used_structures = used_structures
        self._route_end_pass = True   # destinations at the ends of routes laid after their region's ruins
        for m_, region_, xoff_, tt_, e_ in getattr(self, 'deferred_ruins', []):
            saved = RUINS[:]
            RUINS[:] = [e_]
            try:
                self.place_ruins(m_, region_, xoff_, tt_, used_structures)
            finally:
                RUINS[:] = saved
        self.level_landmarks()

    # ---------------------------------------------------------------- levelled pads (LANDMARK_PADS) and Indigo Plateau
    def level_landmarks(self):
        if not hasattr(self, 'ruins'):
            self.ruins = []
        self.indigo_plateau()
        self.mouths_out_of_caverns()
        self.summit_sites()
        self.cave_connectors()
        for l in self.landmarks:
            sid = l['structure'][0]
            if sid not in LANDMARK_PADS or 'pad' in l or l.get('anchor') in ('buried', 'seabed'):
                continue
            w, d, sink = LANDMARK_PADS[sid]
            r = round(math.hypot(w, d) / 2 + 2)
            l.update({'pad': {'radius': r, 'blend': 32 if r > 40 else 24}, 'anchor': 'pad', 'depth': sink, 'centre': True})
            if sid in ENTRANCE_ANCHORED:
                l.update({'anchor': 'entrance', 'depth': 0})
            if sid in SUMMIT_SITES:
                r = max(r, SUMMIT_SITES[sid]['pad'])
                # its summit cave route's top entrance (a tile centre) lies on the flat top, so the route opens onto it
                top = l.pop('summit_cave_top', None)
                if top:
                    r = max(r, round(math.hypot(top[0], top[1]) * TILE + 12))
                l['pad'] = {'radius': r, 'blend': 32}
            if sid in PAD_Y:
                l['pad']['y'] = PAD_Y[sid]
            self.ruins.append((l['region'], l['name'], sid, l['cells'][0], f'levelled pad r={r}, blend {l["pad"]["blend"]}, sunk {sink}'))

    def summit_sites(self):
        """SUMMIT_SITES: move each summit landmark onto the broadest high ground near its atlas spot, clear of towns, and
        raise that block of tiles so the mountain always has a big top."""
        towns = [(r, c) for cells in self.town_cells.values() for r, c in cells]
        self.plateau = set()   # tiles written as plateau ('9p') in the elevation map
        for l in self.landmarks:
            spec = SUMMIT_SITES.get(l['structure'][0])
            if not spec:
                continue
            r0, c0 = l['cells'][0][0] - 1, l['cells'][0][1] - 1
            k, n = spec['radius'], spec['search']
            lvl = lambda r, c: int(self.elev[r][c]) if 0 <= r < self.rows and 0 <= c < self.cols and self.elev[r][c] not in ('.', None) and self.is_land(r, c) else 0
            def free(r, c):
                if not (0 <= r < self.rows and 0 <= c < self.cols) or not self.is_land(r, c):
                    return False
                if (r, c) != (r0, c0) and self.features[r][c] != '.':
                    return False
                return all(max(abs(r - tr), abs(c - tc)) >= spec['town_clear'] for tr, tc in towns)
            cands = []
            for r in range(r0 - n, r0 + n + 1):
                for c in range(c0 - n, c0 + n + 1):
                    if not free(r, c):
                        continue
                    block = [lvl(a, b) for a in range(r - k, r + k + 1) for b in range(c - k, c + k + 1)]
                    cands.append((sum(block) / len(block), -math.hypot(r - r0, c - c0), r, c))
            if not cands:
                self.report['warnings'].append(f"{l['region']}: no summit tile for {l['name']} within {n} tiles; left at its atlas spot.")
                continue
            mean, _, r, c = max(cands)
            if (r, c) != (r0, c0):
                self.features[r0][c0] = '.'
                self.features[r][c] = 'L'
                l['cells'] = [[r + 1, c + 1]]
            raised = 0
            for a in range(r - k, r + k + 1):
                for b in range(c - k, c + k + 1):
                    if 0 <= a < self.rows and 0 <= b < self.cols and self.is_land(a, b) and self.features[a][b] in ('.', 'L', 'R', 'C', 'E') and lvl(a, b) < spec['level']:
                        self.elev[a][b] = str(spec['level'])
                        self.elevY[a][b] = max(self.elevY[a][b] or 0, level_mid_y(spec['level']))
                        raised += 1
                    if 0 <= a < self.rows and 0 <= b < self.cols and self.is_land(a, b) and self.features[a][b] in ('.', 'L', 'R', 'C', 'E'):
                        self.plateau.add((a, b))
            if spec.get('cave'):
                self.summit_cave(l, r, c, spec['cave'], towns)
            d = min(max(abs(r - tr), abs(c - tc)) for tr, tc in towns) if towns else 99
            self.report['notes'].append(f"{l['region']}: {l['name']} on a summit at tile [{r + 1}, {c + 1}] "
                                        f"(moved {max(abs(r - r0), abs(c - c0))} tiles; mean level {mean:.1f} around it; "
                                        f"{raised} tiles raised to level {spec['level']}; {d} tiles from the nearest town; "
                                        f"{sum(1 for t in self.plateau if max(abs(t[0] - r), abs(t[1] - c)) <= k)} plateau tiles).")

    def summit_cave(self, l, r, c, cv, towns):
        """A cave route from beside a summit site down through its mountain (SUMMIT_SITES 'cave')."""
        dr, dc = {'N': (-1, 0), 'S': (1, 0), 'E': (0, 1), 'W': (0, -1)}[cv['side']]
        lvl = lambda a, b: int(self.elev[a][b]) if self.elev[a][b] not in ('.', None) else 0
        ok = lambda a, b: (0 <= a < self.rows and 0 <= b < self.cols and self.is_land(a, b) and self.features[a][b] == '.'
                           and (a, b) not in towns)
        starts = [(r + dr + (dc and o), c + dc + (dr and o)) for o in (0, -1, 1)]   # right beside the site, so its pad can reach the mouth
        starts = [t for t in starts if ok(*t)]
        if not starts:
            self.report['warnings'].append(f"{l['region']}: no room for {cv['name']} beside {l['name']}.")
            return
        path = [starts[0]]
        tset = set(towns)
        def at_exit(a, b):   # next to a town or a route (people arrive there), or down on low ground
            near = [(a + i, b + j) for i in (-1, 0, 1) for j in (-1, 0, 1) if (i or j) and 0 <= a + i < self.rows and 0 <= b + j < self.cols]
            return lvl(a, b) <= cv['exit_level'] or any(t in tset or self.features[t[0]][t[1]] == 'R' for t in near)
        while len(path) < cv['max_len'] and not (len(path) > 1 and at_exit(*path[-1])):
            a, b = path[-1]
            steps = [(a + dr + (dc and o), b + dc + (dr and o)) for o in (0, -1, 1)]   # ahead, then ahead-left/right
            steps = [t for t in steps if ok(*t) and t not in path]
            if not steps:
                break
            path.append(min(steps, key=lambda t: (lvl(*t), steps.index(t))))
        if len(path) < 2 or not at_exit(*path[-1]):
            self.report['warnings'].append(f"{l['region']}: {cv['name']} found no low exit within {cv['max_len']} tiles "
                                           f"(stopped at level {lvl(*path[-1])}); not added.")
            return
        for i, (a, b) in enumerate(path):
            self.features[a][b] = 'E' if i in (0, len(path) - 1) else 'C'
        # Both ends are surface mouths: a cave route ending on a cavern tile would lead down into that cavern instead
        # (Mt. Coronet's cavern and the Grand Underground cover most of the range), so its end tiles leave any cavern.
        ends = {(path[0][0] + 1, path[0][1] + 1), (path[-1][0] + 1, path[-1][1] + 1)}
        l['summit_cave_top'] = (path[0][0] - r, path[0][1] - c)   # tiles from the site (read by level_landmarks)
        for cvn in getattr(self, 'caverns', []):
            if cvn.get('region', l['region']) == l['region']:
                cvn['cells'] = [x for x in cvn['cells'] if tuple(x) not in ends]
        self.caves.append({'name': cv['name'], 'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                           'path': [[a + 1, b + 1] for a, b in path], 'width': 9, 'style': 'stone', 'region': l['region'],
                           'noRoad': [0]})   # its top mouth opens on the summit pad; no road climbs there
        self.report['notes'].append(f"{l['region']}: {cv['name']}: a {len(path)}-tile cave route from beside {l['name']} "
                                    f"to tile [{path[-1][0] + 1}, {path[-1][1] + 1}] (level {lvl(*path[-1])}).")

    def mouths_out_of_caverns(self):
        """Every cave route opens on the surface at both ends, as in the games: a route whose end tile lay on a cavern tile
        led down into that cavern and stopped (Mt. Moon ended in Cerulean Cave, Ice Path in Dragon's Den), and the road on
        that side was pinned to the cavern floor. Each mouth also moves out of a town to the first tile past it (a mouth
        inside a town raised its mound over the town's ground), and becomes that route's E tile, so a road crossing it is
        pinned to the mouth. The end tiles, and the town tiles cut off, leave any cavern; a route still crossing a cavern
        on its way passes through it."""
        town_tiles = {tuple(x) for t in self.towns for x in t['cells']}
        for cv in self.caves:
            p = [tuple(x) for x in cv['path']]
            i, j = 0, len(p) - 1
            while i < j and p[i] in town_tiles: i += 1
            while j > i and p[j] in town_tiles: j -= 1
            ends = set(p[:i + 1]) | set(p[j:])
            if j - i >= 1 and (i, j) != (0, len(p) - 1):
                cv['path'] = [list(x) for x in p[i:j + 1]]
                cv['entrances'] = [list(p[i]), list(p[j])]
                for k in (i, j):
                    self.features[p[k][0] - 1][p[k][1] - 1] = 'E'
            for cvn in self.caverns:
                if cvn.get('region', cv['region']) != cv['region']:
                    continue
                kept = [x for x in cvn['cells'] if tuple(x) not in ends]
                if len(kept) < len(cvn['cells']):
                    self.report['notes'].append(f"{cv['region']}: {cv['name']}: end tile left the {cvn['name']} cavern, so the route opens on the surface.")
                    cvn['cells'] = kept

    def island_boat(self, cvn, town, mouth, N8, inside):
        """caveSystems[].boatFrom: a sea route over open water from the town's shore to the sea beside the island's cave mouth."""
        sea = lambda q: inside(*q) and not self.is_land(*q)
        tcells = set(self.town_cells.get(town, []))
        goal = {(mouth[0] + a, mouth[1] + b) for a, b in N8 if sea((mouth[0] + a, mouth[1] + b))}
        start = [(r + a, c + b) for r, c in tcells for a, b in N8 if sea((r + a, c + b))]
        prev = {q: None for q in start}
        frontier, end = list(prev), None
        while frontier and end is None:
            nxt = []
            for q in frontier:
                if q in goal:
                    end = q
                    break
                for a, b in N8:
                    n = (q[0] + a, q[1] + b)
                    if n not in prev and sea(n):
                        prev[n] = q; nxt.append(n)
            frontier = nxt
        if end is None:
            self.report['warnings'].append(f"{cvn['region']}: no open water from {town} to {cvn['name']}'s mouth; no boat route (boatFrom).")
            return
        path, q = [], end
        while q is not None:
            path.append(q); q = prev[q]
        path.reverse()
        # keep the corners: a sea route is a polyline
        pts = [path[0]] + [q for i, q in enumerate(path[1:-1], 1)
                           if (q[0] - path[i - 1][0], q[1] - path[i - 1][1]) != (path[i + 1][0] - q[0], path[i + 1][1] - q[1])] + [path[-1]]
        self.sea_routes.append({'name': f"{town}–{cvn['name']} boat", 'kind': 'sea', 'region': cvn['region'],
                                'pts': [[r + 0.5, c + 0.5] for r, c in pts]})
        self.report['notes'].append(f"{cvn['region']}: boat route from {town} to {cvn['name']}: {len(path)} sea tiles (boatFrom).")

    def detour_passage(self, cells, tgt, need, passable, surface_ok, towns0, N8):
        """An entrance passage for a deep cavern under a small island (Sootopolis, Iron Island): no land on it lies a
        passage's length from the cavern, so the passage leaves the cavern, runs out under the sea to a turning tile and
        comes back up to a mouth beside the target. Returns the path (cavern tile first) or None."""
        def bfs(seeds, cap, avoid=()):
            dist, par = {}, {}
            frontier = []
            for q, p in seeds:
                if q not in dist:
                    dist[q], par[q] = 1, p
                    frontier.append(q)
            for d in range(2, cap + 1):
                nxt = []
                for q in frontier:
                    for a, b in N8:
                        n = (q[0] + a, q[1] + b)
                        if n not in dist and n not in cells and n not in avoid and passable(n):
                            dist[n], par[n] = d, q
                            nxt.append(n)
                frontier = nxt
            return dist, par
        cap = need + CAVERN_ACCESS_REACH
        dc, pc = bfs([((r + a, c + b), (r, c)) for r, c in cells for a, b in N8
                      if (r + a, c + b) not in cells and passable((r + a, c + b))], cap)
        mouths = sorted((q for q in dc if surface_ok(*q) and self.features[q[0]][q[1]] in ('.', 'R')
                         and (q in tgt or any((q[0] + a, q[1] + b) in tgt for a, b in N8))), key=lambda q: dc[q])
        for m in mouths:
            dm, pm = bfs([(m, None)], cap)
            best = None
            for v, k in dm.items():
                if v in dc and k + dc[v] - 1 >= need and v not in towns0:
                    leg_a = [v]
                    while leg_a[-1] not in cells:
                        leg_a.append(pc[leg_a[-1]])
                    leg_b, q = [], pm[v]
                    while q is not None:
                        leg_b.append(q); q = pm[q]
                    if set(leg_a) & set(leg_b):
                        continue
                    if best is None or len(leg_a) + len(leg_b) < len(best[0]) + len(best[1]):
                        best = (leg_a, leg_b)
            if best:
                return list(reversed(best[0])) + best[1]
        return None

    def cave_connectors(self):
        """Every cave mouth and every cavern can be reached from the routes. A cavern no cave route passes through gets an
        entrance passage: a short cave route from its edge up to a surface mouth, long enough to climb from the cavern
        floor at about ACCESS_GRADE. Then every surface mouth no road reaches gets a short road (CONNECTOR_WIDTH) to the
        nearest route or town. Both are ordinary cave routes and roads, so Cobble Regions builds them like the others."""
        towns0 = {(r, c) for cells in self.town_cells.values() for r, c in cells}
        lakes0 = {(r - 1, c - 1) for lk in getattr(self, 'lakes', []) for r, c in lk.get('cells', [])}
        lvl = lambda r, c: int(self.elev[r][c]) if self.elev[r][c] not in ('.', None) else 0
        N8 = [(-1, -1), (-1, 0), (-1, 1), (0, -1), (0, 1), (1, -1), (1, 0), (1, 1)]
        inside = lambda r, c: 0 <= r < self.rows and 0 <= c < self.cols
        def road_tiles():
            return {(r - 1, c - 1) for rt in self.routes if rt.get('kind', 'road') == 'road' for r, c in rt['path']}
        def by_town(r, c):
            return any((r + a, c + b) in towns0 for a, b in N8)
        def surface_ok(r, c):   # a tile a road or a mouth may use
            return inside(r, c) and self.is_land(r, c) and (r, c) not in towns0 and (r, c) not in lakes0 \
                and self.features[r][c] in ('.', 'R', 'E', 'C')
        def road_gap(r, c, roads, cap):
            """Tiles from (r, c) to the nearest road tile or town edge over surface tiles, or None past cap."""
            seen, frontier = {(r, c)}, [(r, c)]
            for d in range(cap + 1):
                nxt = []
                for a, b in frontier:
                    if (a, b) in roads or by_town(a, b):
                        return d
                    for da, db in N8:
                        q = (a + da, b + db)
                        if q not in seen and surface_ok(*q):
                            seen.add(q); nxt.append(q)
                frontier = nxt
            return None
        cavern_of = {}
        for cvn in self.caverns:
            for r, c in cvn['cells']:
                cavern_of[(r - 1, c - 1)] = cvn
        def target_tiles(spec):
            """caveSystems[].access target -> (tiles, has_road): the route's or town's tiles, 0-based."""
            if spec.startswith('town:'):
                return set(self.town_cells.get(spec[5:], [])), True
            exact = spec.startswith('=')
            name = spec.lstrip('=')
            hit = lambda n: n == name or (not exact and n.startswith(name + ' ('))
            tiles = {(r - 1, c - 1) for rt in self.routes if rt.get('kind', 'road') == 'road' and hit(rt['name']) for r, c in rt['path']}
            has_road = bool(tiles)
            for sr in getattr(self, 'sea_routes', []):
                if hit(sr['name']) and sr.get('pts'):
                    for p0, p1 in zip(sr['pts'], sr['pts'][1:] or sr['pts']):
                        n = max(1, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) * 2))
                        for k in range(n + 1):
                            tiles.add((int(p0[0] + (p1[0] - p0[0]) * k / n), int(p0[1] + (p1[1] - p0[1]) * k / n)))
            return tiles, has_road
        def target_gap(r, c, tiles, cap):
            """Tiles from (r, c) over surface tiles to one beside the target, or None past cap."""
            seen, frontier = {(r, c)}, [(r, c)]
            for d in range(cap + 1):
                nxt = []
                for a, b in frontier:
                    if (a, b) in tiles or any((a + x, b + y) in tiles for x, y in N8):
                        return d
                    for da, db in N8:
                        q = (a + da, b + db)
                        if q not in seen and surface_ok(*q):
                            seen.add(q); nxt.append(q)
                frontier = nxt
            return None
        passages = 0
        # 0. Routes that start inside a cavern (routes[].fromCave): the start of the route, up to its first tile clear of
        # towns, is cut off, and a passage runs back from that tile along the old line into the cavern.
        for region, rname, cname in [(m['name'], f"Route {rt['name']}", rt['fromCave']) for m, _ in self.regions for rt in m['routes'] if rt.get('fromCave')]:
            cvn = next((v for v in self.caverns if v['name'] == cname and v.get('region') == region), None)
            parts = [rt for rt in self.routes if rt.get('region') == region and rt.get('kind', 'road') == 'road'
                     and (rt['name'] == rname or rt['name'].startswith(rname + ' ('))]
            if not cvn or not parts:
                continue
            cells = {(r - 1, c - 1) for r, c in cvn['cells']}
            line = [(r - 1, c - 1, i) for i, rt in enumerate(parts) for r, c in rt['path']]
            near_town = lambda r, c: any((r + a, c + b) in towns0 for a in range(-3, 4) for b in range(-3, 4))
            need = max(2, math.ceil(cvn['depth'] / ACCESS_GRADE / TILE))
            # the mouth: the first tile past every town tile on the line, at least `need` tiles on
            first = min(self.town_cells.items(), key=lambda kv: min(max(abs(r - line[0][0]), abs(c - line[0][1])) for r, c in kv[1]))[1]
            near_town = lambda r, c: any(max(abs(r - a), abs(c - b)) <= 3 for a, b in first)
            last_town = max((k for k, (r, c, _) in enumerate(line[:len(line) // 2]) if near_town(r, c)), default=-1)
            k = last_town + 1
            j = None
            if k < len(line):
                p0 = next(i for i in range(len(line)) if line[i][2] == line[k][2])   # the passage stays on one part (no jumps)
                k = max(k, p0 + need)
                if k < len(line) and line[k][2] == line[p0][2]:
                    j = next((j for j in range(k - need, p0 - 1, -1) if (line[j][0], line[j][1]) in cells and (line[j][0], line[j][1]) not in towns0), None)
            if j is None or not surface_ok(line[k][0], line[k][1]):
                self.report['warnings'].append(f"{region}: {rname} does not run out of {cname} clear of towns; left as it is (fromCave).")
                continue
            path = [(r, c) for r, c, _ in line[j:k + 1]]
            dropped = {(r, c) for r, c, _ in line[:k]}
            for idx, rt in enumerate(parts):
                keep = [[r + 1, c + 1] for kk, (r, c, i) in enumerate(line) if i == idx and kk >= k]
                if keep:
                    rt['path'] = keep
                else:
                    self.routes.remove(rt)
            still = {(r - 1, c - 1) for rt in self.routes if rt.get('kind', 'road') == 'road' for r, c in rt['path']}
            for r, c in dropped - still:
                if self.features[r][c] == 'R':
                    self.features[r][c] = '.'
            for kk, (r, c) in enumerate(path[1:], 1):
                if kk == len(path) - 1:
                    self.features[r][c] = 'E'
                elif self.features[r][c] == '.':
                    self.features[r][c] = 'C'
            self.caves.append({'name': f"{rname[6:] if rname.startswith('Route ') else rname} / {cname}", 'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                               'path': [[r + 1, c + 1] for r, c in path], 'width': 9, 'style': cvn.get('style', 'stone'),
                               'region': region, 'access': cname})
            self.report['notes'].append(f"{region}: {rname} starts inside {cname}: a {len(path)}-tile passage up to its mouth; "
                                        f"{len(dropped)} road tiles nearer the town dropped (fromCave).")
            passages += 1
        # 1. Entrance passages for caverns no cave route reaches.
        cave_spec = {(m['name'], cs['name']): cs for m, _ in self.regions for cs in m['caveSystems']}   # caveSystems[].access, .boatFrom
        for cvn, spec in [(v, s) for v in list(self.caverns) for s in (cave_spec.get((v.get('region'), v['name']), {}).get('access') or [None])]:
            cells = {(r - 1, c - 1) for r, c in cvn['cells']}
            if not cells or (not spec and any((r - 1, c - 1) in cells for cv in self.caves if not cv.get('access') for r, c in cv['path'])):
                continue
            if spec == 'island':   # the cavern's own island, reached by boat: a mouth on it, no road
                tgt, tgt_road = {q for q in cells if self.is_land(*q)}, False
            else:
                tgt, tgt_road = target_tiles(spec) if spec else (None, True)
            if spec and not tgt:
                self.report['warnings'].append(f"{cvn['region']}: {cvn['name']}: access target '{spec}' not found; nearest road used.")
                tgt = None
            need = max(2, math.ceil(cvn['depth'] / ACCESS_GRADE / TILE))   # tiles from the cavern edge to the mouth
            # The passage may run under the sea (Granite Cave's islet, Seafloor Cavern): only its mouth needs land.
            # C-02: never along or across another cave route: Victory Road's and the Grand Underground's entrance passages
            # shared a tile 28 blocks apart in height, so each column carved only one of them and blocked the other.
            cave_tiles = {(r - 1, c - 1) for cv in self.caves for r, c in cv['path']}
            cross_tiles = cave_tiles - cells   # a passage's first tile in its own cavern doesn't count
            passable = lambda q: inside(*q) and q not in cavern_of and q not in towns0 and q not in lakes0 and q not in cave_tiles \
                and self.features[q[0]][q[1]] in ('.', 'R', 'W')
            roads = road_tiles()
            parent, dist = {}, {}
            frontier = []
            for r, c in cells:
                for a, b in N8:
                    q = (r + a, c + b)
                    if a and b and (r + a, c) in cross_tiles and (r, c + b) in cross_tiles:
                        continue   # out of the cavern diagonally across another cave route
                    if q not in cells and q not in dist and passable(q):
                        dist[q], parent[q] = 1, (r, c)
                        frontier.append(q)
            others = [(cv['path'][-1][0] - 1, cv['path'][-1][1] - 1) for cv in self.caves if cv.get('access') == cvn['name']]
            start = frontier
            def search(tgt):
                best, frontier = None, start
                for d in range(1, need + (CAVERN_ACCESS_REACH if tgt else ACCESS_REACH) + 1):
                    nxt = []
                    for q in frontier:
                        if d >= need and surface_ok(*q) and self.features[q[0]][q[1]] in ('.', 'R')                                 and all(max(abs(q[0] - o[0]), abs(q[1] - o[1])) > 3 for o in others):
                            g = target_gap(q[0], q[1], tgt, CONNECTOR_MAX) if tgt else road_gap(q[0], q[1], roads, CONNECTOR_MAX)
                            if g is not None:
                                key = (g, lvl(*q), d)
                                if best is None or key < best[0]:
                                    best = (key, q)
                        for a, b in N8:
                            n = (q[0] + a, q[1] + b)
                            if a and b and (q[0] + a, q[1]) in cross_tiles and (q[0], q[1] + b) in cross_tiles:
                                continue   # a diagonal step through another cave route's corner (an X crossing)
                            if n not in dist and n not in cells and passable(n):
                                dist[n], parent[n] = d + 1, q
                                nxt.append(n)
                    if best is not None and d >= need + 1:
                        break
                    frontier = nxt
                return best
            snap, start0 = (dict(dist), dict(parent)), start
            best = search(tgt)
            if tgt and (best is None or best[0][0] > 2):
                # The cavern may lie under the target itself (Granite Cave under Dewford's island): the passage climbs
                # through the cavern's own edge by the target instead.
                tdist = {q: min(max(abs(q[0] - a), abs(q[1] - b)) for a, b in tgt) for q in cells}
                reach = min(need, max(tdist.values()))   # keep the cells at least a passage's length from the target
                edge = {q for q in cells if tdist[q] < reach}
                if edge and edge != cells:
                    inner = cells - edge
                    dist.clear(); parent.clear(); start = []
                    for r, c in inner:
                        for a, b in N8:
                            q = (r + a, c + b)
                            if q not in inner and q not in dist and (q in edge or passable(q)) and q not in towns0:
                                dist[q], parent[q] = 1, (r, c)
                                start.append(q)
                    cells_saved, cells = cells, inner
                    passable0 = passable
                    passable = lambda q, e=edge, p0=passable0: (q in e and q not in towns0) or p0(q)
                    first, best = best, search(tgt)
                    if best is None or (first is not None and first[0][0] <= best[0][0]):
                        cells, passable, start, best = cells_saved, passable0, start0, None
                        dist.clear(); dist.update(snap[0]); parent.clear(); parent.update(snap[1])
                        if first is not None:
                            best = search(tgt)   # the first result again (dist and parent were reused)
            detour = None
            if best is None and tgt:
                detour = self.detour_passage(cells, tgt, need, passable, surface_ok, towns0, N8)
            if best is None and tgt and not detour:
                self.report['warnings'].append(f"{cvn['region']}: {cvn['name']}: no mouth within reach of '{spec}' (access); nearest road used.")
                dist.clear(); dist.update(snap[0]); parent.clear(); parent.update(snap[1])
                tgt, tgt_road = None, True
                best = search(None)
            if best is None and not detour:
                self.report['warnings'].append(f"{cvn.get('region', self.name)}: {cvn['name']}: no land within {need + ACCESS_REACH} tiles "
                                               f"of the cavern for an entrance passage near a route; it stays unreachable.")
                continue
            if detour:
                path = detour
                self.report['notes'].append(f"{cvn['region']}: {cvn['name']}: no room for a {need}-tile passage beside {spec}; "
                                            f"the passage loops out under the sea ({len(path)} tiles) and back to a mouth there.")
            else:
                q, path = best[1], []
                while q not in cells:
                    path.append(q); q = parent[q]
                path.append(q)
                path.reverse()   # cavern tile first: the passage starts in the cavern and climbs to its mouth
            for k, (r, c) in enumerate(path[1:], 1):
                if k == len(path) - 1:
                    self.features[r][c] = 'E'   # even on a road: a road crossing the mouth is pinned to it
                elif self.features[r][c] == '.':
                    self.features[r][c] = 'C'
            self.caves.append({'name': f"{cvn['name']} entrance" + (f" ({len(others) + 1})" if others else ''),
                               'entrances': [[path[0][0] + 1, path[0][1] + 1], [path[-1][0] + 1, path[-1][1] + 1]],
                               'path': [[r + 1, c + 1] for r, c in path], 'width': 9, 'style': cvn.get('style', 'stone'),
                               'region': cvn.get('region', self.name), 'access': cvn['name'],
                               **({'toward': spec} if tgt else {}), **({} if tgt_road else {'noRoad': [-1]})})
            if tgt:
                self.report['notes'].append(f"{cvn['region']}: {cvn['name']}: entrance passage surfaces by {spec} (access).")
            port = cave_spec.get((cvn.get('region'), cvn['name']), {}).get('boatFrom') if spec == 'island' and tgt else None
            if port:
                self.island_boat(cvn, port, path[-1], N8, inside)
            passages += 1
        # 2. A short road to every surface mouth no road reaches.
        spurs = 0
        for cv in list(self.caves):
            for k in (0, -1):
                if k in cv.get('noRoad', []):
                    continue
                m = (cv['path'][k][0] - 1, cv['path'][k][1] - 1)
                if m in cavern_of or (k == 0 and cv.get('access')):
                    continue
                roads = road_tiles()
                if m in roads:
                    continue
                prev, seen, frontier, goal = {m: None}, {m}, [m], None
                toward = target_tiles(cv['toward'])[0] if cv.get('toward') else None
                if toward and cv['toward'].startswith('town:'):
                    toward = {(r + a, c + b) for r, c in toward for a, b in N8}
                at_goal = (lambda q: q in toward) if toward else (lambda q: q in roads or by_town(*q))
                for d in range(CONNECTOR_MAX + 1):
                    # the gentlest way first: within one ring, step to the tile whose level differs least
                    for q in sorted(frontier, key=lambda t: abs(lvl(*t) - lvl(*m))):
                        if at_goal(q) and goal is None:
                            goal = q
                    if goal is not None:
                        break
                    nxt = []
                    for q in frontier:
                        for a, b in sorted(N8, key=lambda ab: abs(lvl(q[0] + ab[0], q[1] + ab[1]) - lvl(*q)) if inside(q[0] + ab[0], q[1] + ab[1]) else 99):
                            n = (q[0] + a, q[1] + b)
                            if n not in seen and surface_ok(*n):
                                seen.add(n); prev[n] = q; nxt.append(n)
                    frontier = nxt
                if goal is None:
                    self.report['warnings'].append(f"{cv['region']}: {cv['name']}: no route or town within {CONNECTOR_MAX} tiles of its mouth; no road to it.")
                    continue
                path, q = [], goal
                while q is not None:
                    path.append(q); q = prev[q]
                path.reverse()   # from the mouth to the route or town
                for r, c in path:
                    if self.features[r][c] == '.':
                        self.features[r][c] = 'R'
                base = cv['access'] if cv.get('access') else cv['name']
                self.routes.append({'name': f"{base} entrance road" + ('' if k == 0 or cv.get('access') else ' (2)'), 'kind': 'road',
                                    'path': [[r + 1, c + 1] for r, c in path], 'width': CONNECTOR_WIDTH, 'bridge': False, 'connector': True,
                                    'region': cv['region']})
                spurs += 1
        if passages or spurs:
            self.report['notes'].append(f"{self.name}: {passages} cavern entrance passage(s) and {spurs} road(s) to cave mouths (cave_connectors).")

    def indigo_plateau(self):
        """Both leagues at Indigo Plateau as one complex: side by side on one plateau, facing a shared plaza at the end of
        the route that arrives there, both turned to face it."""
        ls = [l for l in self.landmarks if l['structure'][0] in ('cobbleverse:kanto_league', 'cobbleverse:johto_league')]
        if len(ls) not in (1, 2):
            return
        ls.sort(key=lambda l: l['structure'][0] != 'cobbleverse:johto_league')   # Johto first (west / left)
        pos = [((l['cells'][0][1] - 0.5) * TILE, (l['cells'][0][0] - 0.5) * TILE) for l in ls]   # block offsets in the landmass
        cx, cz = sum(p[0] for p in pos) / len(pos), sum(p[1] for p in pos) / len(pos)
        # Arrival: the nearest end of a road or cave route within 4 tiles; else from the south.
        best, face = None, 'S'
        for rt in self.routes + self.caves:
            for r, c in (rt['path'][0], rt['path'][-1]):
                x, z = (c - 0.5) * TILE, (r - 0.5) * TILE
                dd = math.hypot(x - cx, z - cz)
                if dd <= 4 * TILE and (best is None or dd < best[0]):
                    best = (dd, x - cx, z - cz, rt['name'])
        if best and best[0] > 1:
            dx, dz = best[1], best[2]
            face = ('E' if dx > 0 else 'W') if abs(dx) > abs(dz) else ('S' if dz > 0 else 'N')
        fx, fz = {'E': (1, 0), 'W': (-1, 0), 'S': (0, 1), 'N': (0, -1)}[face]
        px, pz = -fz, fx      # to the right when facing the plaza... order Johto, Kanto along -p .. +p
        if face in ('S', 'W'):
            px, pz = -px, -pz  # keep Johto on the west (or north) side
        GAP, R, PLAZA = (66 if len(ls) == 2 else 0), 84, 50   # half the spacing of the two buildings (boxes 120 wide turned), pad disc, plaza disc
        group = 'Indigo Plateau'
        doors = []
        for k, l in enumerate(ls):
            side = (-1 if k == 0 else 1) if len(ls) == 2 else 0
            x, z = cx + px * GAP * side, cz + pz * GAP * side
            r, c = int(z // TILE), int(x // TILE)
            off = [round(x - (c + 0.5) * TILE), round(z - (r + 0.5) * TILE)]
            l['cells'] = [[r + 1, c + 1]]
            circles = [[0, 0, R]]
            if k == len(ls) - 1:   # the shared plaza in front (between the two)
                circles.append([round(cx + fx * (R + PLAZA * 0.4) - x), round(cz + fz * (R + PLAZA * 0.4) - z), PLAZA])
            turn = TURN[(FRONT[l['structure'][0]], face)]
            l.update({'offset': off, 'pad': {'group': group, 'blend': 32, 'circles': circles}, 'anchor': 'pad',
                      'depth': LANDMARK_PADS[l['structure'][0]][2], 'centre': True, 'rotation': turn})
            self.features[r][c] = 'L'
            # this building's front door: the middle of its front face (width along the facing axis, centred)
            half = LANDMARK_PADS[l['structure'][0]][0] / 2
            doors.append((round(x + fx * (half + 6)), round(z + fz * (half + 6)), 'Johto League' if 'johto' in l['structure'][0] else 'Kanto League'))
            self.ruins.append((l['region'], l['name'], l['structure'][0], l['cells'][0],
                               f"Indigo Plateau complex: facing {face} ({turn}), {'west/north' if k == 0 else 'east/south'} of the shared plaza, one pad height"))
        # The route ends at a fork in front of the two buildings: a branch to each front door, a signpost at the split.
        if len(doors) < 2:
            doors = []
        self.forks = getattr(self, 'forks', []) + ([] if not doors else [{
            'name': group, 'at': [round(cx + fx * (GAP + 50)), round(cz + fz * (GAP + 50))], 'width': 7, 'surface': 'paved',
            'branches': [{'label': lbl, 'to': [dx_, dz_]} for dx_, dz_, lbl in doors]}])
        # Other landmarks inside the plateau move to the nearest free land outside it.
        reach = R + 32 + 16
        def inside(r, c):
            x, z = (c + 0.5) * TILE, (r + 0.5) * TILE
            return any(math.hypot(x - (cx + px * GAP * sd), z - (cz + pz * GAP * sd)) < reach for sd in (-1, 1)) or \
                math.hypot(x - (cx + fx * (R + 20)), z - (cz + fz * (R + 20))) < PLAZA + 48
        for l in self.landmarks:
            if l in ls:
                continue
            r, c = l['cells'][0][0] - 1, l['cells'][0][1] - 1
            if not inside(r, c):
                continue
            spots = [(rr, cc) for rr in range(r - 6, r + 7) for cc in range(c - 6, c + 7)
                     if self.is_land(rr, cc) and self.features[rr][cc] == '.' and not inside(rr, cc)]
            if spots:
                nr, nc = min(spots, key=lambda t: math.hypot(t[0] - r, t[1] - c))
                self.features[r][c] = '.'
                self.features[nr][nc] = 'L'
                l['cells'] = [[nr + 1, nc + 1]]
                self.report['notes'].append(f"{l['region']}: {l['name']} moved off the Indigo Plateau complex to tile [{nr + 1}, {nc + 1}].")
        self.report['notes'].append(f"Indigo Plateau: both leagues face {face}" + (f" toward the end of {best[3]}" if best else '') + ', on one levelled plateau with a shared plaza.')

    # ---------------------------------------------------------------- ports (PORT_TOWNS)
    def sea_areas(self):
        """(tile -> id of its 4-connected ocean area, area sizes)."""
        area, sizes = {}, []
        for r in range(self.rows):
            for c in range(self.cols):
                if self.codes[r][c] != '.' or (r, c) in area:
                    continue
                stack, n = [(r, c)], 0
                area[(r, c)] = len(sizes)
                while stack:
                    a, b = stack.pop(); n += 1
                    for t in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                        if 0 <= t[0] < self.rows and 0 <= t[1] < self.cols and t not in area and self.codes[t[0]][t[1]] == '.':
                            area[t] = len(sizes); stack.append(t)
                sizes.append(n)
        return area, sizes

    def make_ports(self, region, town_tiles):
        """Every PORT_TOWNS town of this region gets open sea along its sea side: a harbour basin in front of the town
        (rounded, two tiles deep, three for a ship) and, if that water isn't part of the open sea, the cheapest natural
        inlet to it (around towns, landmarks, lakes and high ground; crossing a road one tile wide so it bridges it).
        Then the port entry (pier, lighthouse) and the ship landmark."""
        import heapq
        if not hasattr(self, 'ports'):
            self.ports, self.port_report = [], []
        names = [t['name'] for t in self.towns if t['region'] == region and t['name'] in PORT_TOWNS and not t.get('onWater')]
        if not names:
            return
        roads = set()   # land route lines of the whole landmass (roads are laid out later, from these lines)
        for m, xoff in self.regions:
            for rt in m['routes']:
                if rt['mode'] in ('land', 'bridge'):
                    roads.update(self.lt([self.shift_pt(x + xoff, y) for x, y in rt['pts']]))
        lakes = {(r, c) for r, c, _ in self.elevated_water}
        inside = lambda t: 0 <= t[0] < self.rows and 0 <= t[1] < self.cols
        for name in names:
            spec, cells = PORT_TOWNS[name], self.town_cells[name]
            dr, dc = PORT_SIDES[spec['side']]
            lr, lc = abs(dc), abs(dr)                       # along the edge
            along = lambda t: t[0] * lr + t[1] * lc
            out = lambda t: t[0] * dr + t[1] * dc           # how far toward the sea
            groups = defaultdict(list)
            for t in cells:
                groups[along(t)].append(t)
            edge = sorted((max(g, key=out) for g in groups.values()), key=along)
            protected = set(town_tiles) | lakes | {(r, c) for r in range(self.rows) for c in range(self.cols) if self.features[r][c] in ('L', 'C', 'E')}
            carved = []
            def carve(t):
                if inside(t) and t not in protected and self.codes[t[0]][t[1]] != '.':
                    self.codes[t[0]][t[1]] = '.'; self.elev[t[0]][t[1]] = '.'; self.elevY[t[0]][t[1]] = None
                    carved.append(t)
            area, sizes = self.sea_areas()
            open_sea = lambda t: t in area and sizes[area[t]] >= PORT_OPEN_SEA * self.S ** 2
            front = [(r + dr, c + dc) for r, c in edge]
            was_coastal = all(open_sea(t) for t in front)
            # Harbour basin: the row in front of the town, a second (third with a ship) row trimmed at its ends by noise,
            # and a noisy tile beyond each end, so the shore is rounded rather than a rectangle.
            deep = 3 if spec.get('ship') else 2
            for k in range(1, deep + 1):
                for i, (r, c) in enumerate(edge):
                    t = (r + dr * k, c + dc * k)
                    end = i in (0, len(edge) - 1)
                    if t in roads or (k > 1 and end and value_noise(t[0] * 0.8, t[1] * 0.8, self.seed + 91) < 0.45 + 0.15 * k):
                        continue
                    carve(t)
            for r, c in (edge[0], edge[-1]):
                sgn = -1 if (r, c) == edge[0] else 1
                t = (r + dr + lr * sgn, c + dc + lc * sgn)
                if t not in roads and value_noise(t[0] * 0.8, t[1] * 0.8, self.seed + 92) > 0.5:
                    carve(t)
            area, sizes = self.sea_areas()
            water = [t for t in front if inside(t) and self.codes[t[0]][t[1]] == '.']
            inlet = 0
            if water and not any(open_sea(t) for t in water):
                # Cheapest inlet from the basin to the open sea (8-connected; existing water is free).
                seen, prev, best, heap = {}, {}, {}, [(0.0, t) for t in water]
                goal = None
                while heap:
                    d, t = heapq.heappop(heap)
                    if t in seen:
                        continue
                    seen[t] = d
                    if open_sea(t):
                        goal = t; break
                    if d > PORT_MAX_INLET * 4:
                        break
                    for a in (-1, 0, 1):
                        for b in (-1, 0, 1):
                            n = (t[0] + a, t[1] + b)
                            if (a or b) and inside(n) and n not in seen and n not in protected:
                                land = self.codes[n[0]][n[1]] != '.'
                                lvl = int(self.elev[n[0]][n[1]]) if land and self.elev[n[0]][n[1]] != '.' else 0
                                step = (1 + 1.5 * lvl + (6 if n in roads else 0)) if land else 0.05
                                nd = d + step * (1.41 if a and b else 1)
                                if nd < best.get(n, 1e18):
                                    best[n], prev[n] = nd, t
                                    heapq.heappush(heap, (nd, n))
                path = []
                if goal:
                    t = goal
                    while t in prev:
                        path.append(t); t = prev[t]
                    path.append(t)
                    path.reverse()   # basin -> sea
                dug = sum(1 for t in path if self.codes[t[0]][t[1]] != '.')
                if goal and dug <= PORT_MAX_INLET:
                    inlet = dug
                    # Keep it 4-connected (diagonal steps get an orthogonal tile, off the road if possible).
                    full = [path[0]]
                    for a, b in zip(path, path[1:]):
                        if a[0] != b[0] and a[1] != b[1]:
                            o1, o2 = (a[0], b[1]), (b[0], a[1])
                            full.append(o2 if (o1 in roads or o1 in protected) and o2 not in protected else o1)
                        full.append(b)
                    pts = chaikin([(r + 0.0, c + 0.0) for r, c in full], 2)
                    for i, (pr, pc) in enumerate(pts):
                        f = i / max(1, len(pts) - 1)
                        near_road = any((int(round(pr)) + a, int(round(pc)) + b) in roads for a in (-1, 0, 1) for b in (-1, 0, 1))
                        rad = 0.5 if near_road else 0.6 + 1.1 * f + 0.5 * value_noise(pr * 0.5, pc * 0.5, self.seed + 93)
                        k = int(math.ceil(rad))
                        for a in range(-k, k + 1):
                            for b in range(-k, k + 1):
                                t = (int(round(pr)) + a, int(round(pc)) + b)
                                if math.hypot(t[0] - pr, t[1] - pc) <= rad and (not near_road or t in full):
                                    carve(t)
                    for t in full:
                        carve(t)
                else:
                    self.report['warnings'].append(f"{region}: {name} (port): no inlet of at most {PORT_MAX_INLET} tiles reaches the open sea; it stays off the coast.")
            area, sizes = self.sea_areas()
            coastal = any(open_sea(t) for t in front)
            # The pier leaves from the edge tile nearest the middle whose front tile is open sea (not a road or spit).
            mid = min(edge, key=lambda t: (not open_sea((t[0] + dr, t[1] + dc)), abs(edge.index(t) - len(edge) // 2)))
            port = {'name': f'{name} harbour', 'town': name, 'cell': [mid[0] + 1, mid[1] + 1], 'side': spec['side'],
                    'pier': bool(spec.get('pier')), 'lighthouse': spec.get('lighthouse') or False, 'boat': bool(spec.get('boat')), 'region': region}
            if spec.get('pier') and coastal:
                self.ports.append(port)
            ship_tile = None
            if spec.get('ship') and coastal:
                # On open water beside the pier line (a tile or more to the side), in front of the town, as much water around as possible.
                pf = (mid[0] + dr, mid[1] + dc)
                cands = [(r, c) for r in range(pf[0] - 5, pf[0] + 6) for c in range(pf[1] - 5, pf[1] + 6)
                         if open_sea((r, c)) and abs(along((r, c)) - along(pf)) >= 1 and out((r, c)) >= out(pf) and self.features[r][c] in ('.', 'W')]
                if cands:
                    wet = lambda t: sum(1 for a in range(-2, 3) for b in range(-2, 3) if inside((t[0] + a, t[1] + b)) and self.codes[t[0] + a][t[1] + b] == '.')
                    ship_tile = max(cands, key=lambda t: (min(wet(t), 20), -math.hypot(t[0] - pf[0], t[1] - pf[1])))
                    sid = spec['ship']
                    label = 'S.S. Anne' if sid == 'ccs:ss_anne' else sid.split(':')[1].replace('_', ' ').title()
                    self.features[ship_tile[0]][ship_tile[1]] = 'L'
                    self.landmarks.append({'name': label, 'cells': [[ship_tile[0] + 1, ship_tile[1] + 1]], 'structure': [sid], 'placement': 'map',
                                           'allow': [], 'region': region, 'centre': True})
                else:
                    self.report['warnings'].append(f"{region}: no open water beside {name}'s pier for {spec['ship']}.")
            self.port_report.append((region, name, spec, was_coastal, coastal, len(carved), inlet, port['cell'] if port in self.ports else None,
                                     [ship_tile[0] + 1, ship_tile[1] + 1] if ship_tile else None))

    # ---------------------------------------------------------------- ruins and landmarks (RUINS, CAVERN_STRUCTURES)
    def place_ruins(self, m, region, xoff, town_tiles, used):
        if not hasattr(self, 'ruins'):
            self.ruins = []   # (region, site, structure, tile, how) for the report
        sid_of = lambda st: st if isinstance(st, str) else st['id']
        # Cavern floors (once: not again in the final pass for route-end destinations).
        for cv in ([] if getattr(self, '_route_end_pass', False) else list(self.caverns)):
            if cv['region'] != region:
                continue
            rep = next((v for (rg, pre), v in CAVERN_REPLACED.items() if rg == region and cv['name'].startswith(pre)), None)
            if rep:
                rs = [r - 1 for r, _ in cv['cells']]; cs = [c - 1 for _, c in cv['cells']]
                mr, mc = sum(rs) / len(rs), sum(cs) / len(cs)
                spots = [(r - 1, c - 1) for r, c in cv['cells'] if self.features[r - 1][c - 1] != 'T'] or                         [t for t in [self.free_land(int(round(mr)), int(round(mc)), town_tiles)] if t]   # never on a town tile
                if not spots:
                    self.report['skipped'].append(f"{region}: {cv['name']}: no tile off the town for {rep['id']}.")
                    continue
                tile = min(spots, key=lambda t: math.hypot(t[0] - mr, t[1] - mc))
                self.caverns.remove(cv)
                self.add_landmark(cv['name'], tile, rep, region, f"replaces the {cv['name']} cavern")
                used.add(rep['id'])
                continue
            spec = next((v for (rg, pre), v in CAVERN_STRUCTURES.items() if rg == region and cv['name'].startswith(pre)), None)
            if not spec:
                continue
            sid = sid_of(spec)
            opts = spec if isinstance(spec, dict) else {}
            used.add(sid)
            cv['structure'] = [sid] + STRUCTURE_FALLBACKS.get(sid, [])
            if opts.get('sink'):
                cv['sink'] = opts['sink']
            if opts.get('pool'):   # an underground lake round an island (the structure) in the middle, dry ledges at the walls
                cv['pool'] = opts['pool']; cv['island'] = opts.get('island', 18)
            h = opts.get('roof') or max(cv['height'], STRUCTURE_HEIGHT.get(sid, 8) + 4)
            cv['height'] = h
            # Keep the roof (or the structure, where it rises above the roof) under the ground over every cavern cell.
            grounds = [self.elevY[r - 1][c - 1] if self.elevY[r - 1][c - 1] is not None else SEA_Y - 22 for r, c in cv['cells']]
            rs = [r for r, _ in cv['cells']]; cs = [c for _, c in cv['cells']]
            mr, mc = sum(rs) / len(rs), sum(cs) / len(cs)
            ci = min(range(len(cv['cells'])), key=lambda i: math.hypot(cv['cells'][i][0] - mr, cv['cells'][i][1] - mc))
            need = int(math.ceil(grounds[ci] - min(grounds) + h + 8))
            if opts.get('sink'):   # a structure taller than the roof: only its own top has to stay under the centre's ground
                need = max(need, STRUCTURE_HEIGHT.get(sid, 8) - opts['sink'] + 10)
            if need > cv['depth']:
                self.report['notes'].append(f"{region}: {cv['name']} cavern deepened from {cv['depth']} to {need} blocks for its {h}-block roof.")
                cv['depth'] = need
            self.ruins.append((region, cv['name'], sid, cv['cells'][ci], f"cavern floor, roof {h}, depth {cv['depth']}" + (f", sunk {opts['sink']}" if opts.get('sink') else '')))
        # Surface sites.
        for e in RUINS:
            if e['region'] != region:
                continue
            at, name = e['at'], e['name']
            site = None
            if at[0] == 'legendary':
                p = next((p for p in m['legendary']['points'] if p['code'] == at[1]), None)
                site = self.tile_of(p['x'] + xoff, p['y']) if p else None
            elif at[0] == 'landmark':
                p = next((p for p in m['landmarks'] if p['id'] == at[1]), None)
                site = self.tile_of(p['x'] + xoff, p['y']) if p else None
            elif at[0] == 'point':
                site = self.tile_of(at[1] + xoff, at[2])
            elif at[0] == 'route':
                rt = next((r for r in m['routes'] if r['name'].startswith(at[1])), None)
                if rt:
                    xs = [x for x, _ in rt['pts']]; ys = [y for _, y in rt['pts']]
                    site = self.tile_of(sum(xs) / len(xs) + xoff, sum(ys) / len(ys))
            elif at[0] == 'town':
                site = self.near_town(at[1], at[2], town_tiles) if at[1] in self.town_cells else None
            elif at[0] == 'route_end':
                rt = next((r for r in self.routes if r.get('region') == region and r['name'] == at[1]), None)                     or next((r for r in self.routes if r['name'] == at[1]), None)                     or next((r for r in self.routes if r['name'].startswith(at[1].split(' (')[0])), None)   # other scale's split
                if rt:
                    rc = rt['path'][at[2]]
                    site = (rc[0] - 1, rc[1] - 1)
            elif at[0] == 'structure':
                l = next((l for l in self.landmarks if l['region'] == region and l['structure'][0] == at[1]), None)
                site = (l['cells'][0][0] - 1, l['cells'][0][1] - 1) if l else None
            if site is None and at[0] == 'route_end' and not getattr(self, '_route_end_pass', False):
                # the route may be laid later (links between regions): try again once every region is done
                self.deferred_ruins = getattr(self, 'deferred_ruins', []) + [(m, region, xoff, town_tiles, e)]
                continue
            if site is None:
                self.report['skipped'].append(f"{region}: {name}: its site {at} isn't in the atlas or has no free land.")
                continue
            tile, how = site, 'at its atlas spot'
            if e.get('structure'):
                mode = e.get('mode', ('land',))
                if at[0] == 'town':
                    how = f'beside {at[1]}'
                elif mode[0] == 'water':
                    for k in range(mode[1], 0, -1):   # less clear water where the map is small (test scale)
                        tile, how = self.open_water(site[0], site[1], k), f'on open water ({k} tiles clear)'
                        if tile:
                            break
                elif mode[0] == 'island':
                    tile, how = (None if e.get('islet') else self.small_island(site[0], site[1], town_tiles)) or self.make_islet(site[0], site[1], name, region), 'on an island'
                elif e.get('crater'):   # a crater keeps its lava off towns and route junctions (M-02)
                    tile = self.crater_spot(site[0], site[1], e['crater'], town_tiles)
                    if tile != site:
                        how = 'moved off the roads and towns its lava would cover'
                else:
                    tile = self.free_land(site[0], site[1], town_tiles)
                if tile is None:
                    self.report['skipped'].append(f"{region}: no spot for {name} ({sid_of(e['structure'])}).")
                    continue
                d = max(abs(tile[0] - site[0]), abs(tile[1] - site[1]))
                self.add_landmark(name, tile, e['structure'], region, how + (f', {d} tile(s) from the atlas spot' if d and at[0] != 'town' else ''))
                used.add(sid_of(e['structure']))
            if e.get('crater'):
                cr = e['crater']
                self.lakes.append({'name': f'{name} crater lake', 'circle': [tile[0] + 1, tile[1] + 1, cr['radius']],
                                   'below': cr['below'], 'bank': cr['bank'], 'depth': cr['depth'],
                                   **({'fluid': cr['fluid']} if cr.get('fluid') else {})})
                self.ruins.append((region, name, '(crater lake)', [tile[0] + 1, tile[1] + 1],
                                   f"round lake r={cr['radius']}, water {cr['below']} below the rim, {cr['bank']}-block slopes, {cr['depth']} deep"))
            if e.get('cluster'):
                radius, members = e['cluster']
                spots = self.ring_spots(tile, len(members), radius / TILE, town_tiles)
                for k, (st, sp) in enumerate(zip(members, spots)):
                    self.add_landmark(f'{name} ({k + 2})' if e.get('structure') else f'{name} ({k + 1})', sp, st, region,
                                      f'cluster within {radius} blocks of {name}')
                if len(spots) < len(members):
                    self.report['skipped'].append(f"{region}: {name} cluster: free land for only {len(spots)} of {len(members)} pieces ({', '.join(sid_of(x) for x in members[len(spots):])}).")

    def add_landmark(self, name, tile, st, region, how):
        sid = st if isinstance(st, str) else st['id']
        lm = {'name': name, 'cells': [[tile[0] + 1, tile[1] + 1]], 'structure': [sid] + STRUCTURE_FALLBACKS.get(sid, []), 'placement': 'map', 'allow': [], 'region': region}
        if isinstance(st, dict):
            lm.update({k: st[k] for k in ('anchor', 'depth', 'without', 'centre') if k in st})
        self.features[tile[0]][tile[1]] = 'L'
        self.landmarks.append(lm)
        extra = ', '.join(f'{k} {st[k]}' for k in ('anchor', 'depth', 'without', 'centre') if isinstance(st, dict) and k in st)
        self.ruins.append((region, name, sid, lm['cells'][0], how + (f' ({extra})' if extra else '')))

    def crater_spot(self, r, c, cr, town_tiles, maxrad=4):
        """A crater lake's centre: the free land tile within maxrad of its atlas spot (r, c) whose lava disc (radius plus
        a 16-block margin) covers the fewest road and town tiles; the nearest, then the highest ground, among equals.
        Never a town or road tile itself. The atlas spot wins when its disc is clear."""
        keep = (cr['radius'] + 16) / TILE + 0.5
        k = int(math.ceil(keep))
        def covered(r0, c0):
            n = 0
            for rr in range(r0 - k, r0 + k + 1):
                for cc in range(c0 - k, c0 + k + 1):
                    if 0 <= rr < self.rows and 0 <= cc < self.cols and math.hypot(rr - r0, cc - c0) <= keep                             and (self.features[rr][cc] in ('R', 'T') or (rr, cc) in town_tiles):
                        n += 1
            return n
        def level(rr, cc):
            v = self.elev[rr][cc]
            return int(v[0]) if v and v[0].isdigit() else 0
        cands = [(rr, cc) for rr in range(r - maxrad, r + maxrad + 1) for cc in range(c - maxrad, c + maxrad + 1)
                 if 0 <= rr < self.rows and 0 <= cc < self.cols and self.is_land(rr, cc)
                 and self.features[rr][cc] == '.' and (rr, cc) not in town_tiles]
        if not cands:
            return self.free_land(r, c, town_tiles)
        best = min(cands, key=lambda t: (covered(*t), round(math.hypot(t[0] - r, t[1] - c)), -level(*t)))
        if covered(r, c) == 0 and (r, c) in cands:
            best = (r, c)
        n = covered(*best)
        if n:
            self.report['warnings'].append(f"{self.name}: crater at {(best[0] + 1, best[1] + 1)}: its lava still covers {n} road/town tile(s); "
                                           f"no spot within {maxrad} tiles of {(r + 1, c + 1)} is clear")
        return best

    def free_land(self, r, c, town_tiles, maxrad=6):
        for rad in range(0, maxrad):
            ring = [(rr, cc) for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1) if max(abs(rr - r), abs(cc - c)) == rad]
            ring.sort(key=lambda t: math.hypot(t[0] - r, t[1] - c))
            for rr, cc in ring:
                if self.is_land(rr, cc) and self.features[rr][cc] == '.' and (rr, cc) not in town_tiles:
                    return (rr, cc)
        return None

    def ring_spots(self, centre, n, radius_tiles, town_tiles):
        """Up to n free land tiles within radius_tiles (at least 1) of centre, spread apart (farthest-point picks)."""
        R = max(1.0, radius_tiles)
        r0, c0 = centre
        k = int(math.ceil(R)) + 1
        cands = [(r, c) for r in range(r0 - k, r0 + k + 1) for c in range(c0 - k, c0 + k + 1)
                 if (r, c) != centre and math.hypot(r - r0, c - c0) <= R + 0.5 and self.is_land(r, c)
                 and self.features[r][c] == '.' and (r, c) not in town_tiles]
        chosen = []
        for _ in range(n):
            if not cands:
                break
            best = max(cands, key=lambda t: (min(math.hypot(t[0] - a, t[1] - b) for a, b in chosen + [centre]),
                                             -abs(math.hypot(t[0] - r0, t[1] - c0) - R)))
            chosen.append(best); cands.remove(best)
        return chosen

    def keep_lake_off_towns(self, lake, town_tiles):
        """T-12: a round lake keeps LAKE_TOWN_GAP blocks of shore between its water and every town footprint. Lakes are
        wilderness and grow with the map (S^2) while towns keep their size, so at the normal scale Lake Verity's water
        reached 101 blocks into Twinleaf. The lake moves (at most LAKE_TOWN_MOVE) and if need be shrinks (to no less than
        LAKE_TOWN_MIN_R of its radius) by the least it takes to clear every town without putting more of it over the sea. The water shape is the mod's (Places.roundInside, the same wobble), so the check is exact."""
        r0, c0, rad = lake['circle']
        h = 0
        for ch in lake['name']:
            h = (31 * h + ord(ch)) & 0xFFFFFFFF
        h = h - (1 << 32) if h >= 1 << 31 else h
        wob = lambda a: 1 + 0.11 * math.sin(3 * a + (h & 7)) + 0.07 * math.sin(5 * a + ((h >> 3) & 7)) + 0.05 * math.sin(2 * a + ((h >> 6) & 7))
        # every town's planned footprint (plan_towns), not only those of the regions laid so far: the lakes are made in the
        # first region's pass (Kanto's Cerulean was missed beside Kanto's lake)
        tiles = set(town_tiles) | {tuple(x) for p_ in self.town_plan.values() for x in p_[3]}
        near = (rad * 1.25 + LAKE_TOWN_GAP + LAKE_TOWN_MOVE) / TILE + 1.5
        pts = [(r + fr, c + fc) for r, c in tiles if math.hypot(r + 0.5 - (r0 - 0.5), c + 0.5 - (c0 - 0.5)) < near
               for fr in (0, 0.25, 0.5, 0.75, 1) for fc in (0, 0.25, 0.5, 0.75, 1)]
        def reach(cr, cc, rd):   # blocks the water plus its gap reaches into the nearest town (<= 0: clear)
            lr, lc, w = cr - 0.5, cc - 0.5, -1e9
            for pr, pc in pts:
                dz, dx = (pr - lr) * TILE, (pc - lc) * TILE
                d = math.hypot(dx, dz)
                if d < rd * 1.25 + LAKE_TOWN_GAP:
                    w = max(w, rd * wob(math.atan2(dz, dx)) + LAKE_TOWN_GAP - d)
            return w
        def sea(cr, cc, rd):   # share of the water over sea tiles
            n = s = 0
            lr, lc, k = cr - 0.5, cc - 0.5, rd / TILE
            for i in range(-12, 13):
                for j in range(-12, 13):
                    pr, pc = lr + i / 12 * k, lc + j / 12 * k
                    if i * i + j * j > 144:
                        continue
                    r, c = int(math.floor(pr)), int(math.floor(pc))
                    n += 1
                    s += not (0 <= r < self.rows and 0 <= c < self.cols) or self.codes[r][c] == '.'
            return s / max(1, n)
        before = reach(r0, c0, rad)
        if before <= 0:
            return True
        if (int(math.floor(r0 - 0.5)), int(math.floor(c0 - 0.5))) in tiles:   # its middle is a town's ground: no lake
            self.report['warnings'].append(f"{self.name}: {lake['name']} (radius {int(rad)}) has its middle under a town footprint; it is left out (T-12).")
            return False
        sea0 = sea(r0, c0, rad)
        # Every spot within LAKE_TOWN_MOVE and radius down to LAKE_TOWN_MIN_R that clears the towns with no more of the
        # lake over the sea; the cheapest wins: a move costs its share of the radius, a shrink 1.5 times its share.
        best = None
        for f in range(20, int(LAKE_TOWN_MIN_R * 20) - 1, -1):
            rd = rad * f / 20
            for step in range(0, int(LAKE_TOWN_MOVE / TILE * 20) + 1):
                s = step / 20
                cost = s * TILE / rad + 1.5 * (1 - f / 20)
                if best and cost >= best[0]:
                    break
                for k in range(24 if step else 1):
                    a = k * math.pi / 12
                    cr, cc = r0 + s * math.sin(a), c0 + s * math.cos(a)
                    if reach(cr, cc, rd) > 0 or sea(cr, cc, rd) > sea0 + 0.01:
                        continue
                    best = (cost, cr, cc, rd, s)
                    break
        if best:
            _, cr, cc, rd, s = best
            lake['circle'] = [round(cr, 2), round(cc, 2), int(rd)]
            self.report['notes'].append(f"{self.name}: {lake['name']} moved {s * TILE:.0f} blocks" + (f", radius {int(rad)} to {int(rd)}," if rd < rad else '')
                                        + f" to keep {LAKE_TOWN_GAP} blocks of shore from the towns its water reached ({before - LAKE_TOWN_GAP:.0f} blocks in) (T-12).")
            return True
        self.report['warnings'].append(f"{self.name}: {lake['name']} reaches {before - LAKE_TOWN_GAP:.0f} blocks into a town and no move or shrink clears it (T-12).")
        return True

    def near_town(self, tname, hint, town_tiles):
        """Free land 2 tiles (else 1, 3, 4) from the town's edge, as far as possible toward hint (dx, dy)."""
        cells = self.town_cells[tname]
        cr = sum(r for r, _ in cells) / len(cells); cc = sum(c for _, c in cells) / len(cells)
        dist = lambda rr, c2: min(max(abs(rr - r), abs(c2 - c)) for r, c in cells)
        ext = getattr(self, 'ext_tiles', set())   # never on a LAND_EXTENSIONS islet across the water (Cinnabar / Seafoam)
        for want in (2, 1, 3, 4):
            cands = [(rr, c2) for rr in range(int(cr) - 8, int(cr) + 9) for c2 in range(int(cc) - 8, int(cc) + 9)
                     if self.is_land(rr, c2) and (rr, c2) not in town_tiles and self.features[rr][c2] == '.' and dist(rr, c2) == want
                     and (rr, c2) not in ext]
            if cands:
                return max(cands, key=lambda t: (t[1] - cc) * hint[0] + (t[0] - cr) * hint[1])
        return None

    def place_near_town(self, name, tname, hint, sid, region, town_tiles):
        """Free land tile 2 tiles (else 1, 3, 4) from the town's edge in the hinted direction (dx, dy): in the biome
        family of the land around the town where possible, then as straight along the hint as possible (playtest
        2026-12-01: Valley Windworks drifted north-east into another biome instead of standing due east of Floaroma)."""
        cells = self.town_cells[tname]
        cr = sum(r for r, _ in cells) / len(cells)
        cc = sum(c for _, c in cells) / len(cells)
        dist = lambda rr, cc_: min(max(abs(rr - r), abs(cc_ - c)) for r, c in cells)
        fam_at = lambda rr, cc_: self.family(self.codes[rr][cc_]) if self.codes[rr][cc_] in self.B else None
        ring = [fam_at(rr, c2) for rr in range(int(cr) - 8, int(cr) + 9) for c2 in range(int(cc) - 8, int(cc) + 9)
                if 0 <= rr < self.rows and 0 <= c2 < self.cols and dist(rr, c2) == 1 and fam_at(rr, c2) not in (None, 'ocean')]
        home = Counter(ring).most_common(1)[0][0] if ring else None
        norm = math.hypot(*hint) or 1
        along = lambda t: ((t[1] - cc) * hint[0] + (t[0] - cr) * hint[1]) / norm
        off = lambda t: abs((t[1] - cc) * hint[1] - (t[0] - cr) * hint[0]) / norm
        for want in (2, 1, 3, 4):
            cands = [(rr, c2) for rr in range(int(cr) - 8, int(cr) + 9) for c2 in range(int(cc) - 8, int(cc) + 9)
                     if 0 <= rr < self.rows and 0 <= c2 < self.cols and self.is_land(rr, c2)
                     and (rr, c2) not in town_tiles and self.features[rr][c2] == '.' and dist(rr, c2) == want
                     and (rr, c2) not in getattr(self, 'ext_tiles', set())]
            if cands:
                ahead = [t for t in cands if along(t) > 0] or cands
                best = max(ahead, key=lambda t: (fam_at(*t) == home, along(t) - 1.5 * off(t)))
                self.features[best[0]][best[1]] = 'L'
                self.landmarks.append({'name': name, 'cells': [[best[0] + 1, best[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})
                self.story.append((region, sid, tname, f'landmark at tile [{best[0] + 1}, {best[1] + 1}], {want} tile(s) from the town edge'
                                   + ('' if fam_at(*best) == home else f', outside the town surroundings ({home})')))
                return
        self.report['skipped'].append(f"{region}: no free land near {tname} for {name} ({sid}).")

    def place_landmark(self, name, x, y, sid, region, town_tiles):
        r, c = self.tile_of(x, y)
        if sid in SEA_STRUCTURES:
            best = self.open_water(r, c, SEA_STRUCTURES[sid], route_clear=SEA_ROUTE_CLEAR)
            if best:
                return self.put_landmark(name, best, (r, c), sid, region,
                                         f'on open water (a sea structure, {self.route_gap(*best)} tiles from the nearest sea route)')
        elif re.search(r'\bisl(and|e)', name.lower()):
            best = self.small_island(r, c, town_tiles) or self.make_islet(r, c, name, region)
            if best:
                return self.put_landmark(name, best, (r, c), sid, region, 'on an island')
        return self.place_on_land(name, r, c, sid, region, town_tiles)

    def put_landmark(self, name, best, orig, sid, region, how):
        d = max(abs(best[0] - orig[0]), abs(best[1] - orig[1]))
        self.report['notes'].append(f"{region}: {name} ({sid}) placed {how}" + (f", {d} tile(s) from its atlas spot." if d else "."))
        self.features[best[0]][best[1]] = 'L'
        self.landmarks.append({'name': name, 'cells': [[best[0] + 1, best[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})

    def route_gap(self, r, c, cap=40):
        """Tiles (Chebyshev) from (r, c) to the nearest Surf route tile ('W'), up to cap."""
        for d in range(cap + 1):
            for a in range(r - d, r + d + 1):
                for b in range(c - d, c + d + 1):
                    if max(abs(a - r), abs(b - c)) == d and 0 <= a < self.rows and 0 <= b < self.cols and self.features[a][b] == 'W':
                        return d
        return cap

    def open_water(self, r, c, k, route_clear=0):
        """Nearest ocean tile with k tiles of ocean all around it (and at least route_clear tiles from any sea route)."""
        def clear(rr, cc):
            return all(0 <= a < self.rows and 0 <= b < self.cols and self.codes[a][b] == '.'
                       for a in range(rr - k, rr + k + 1) for b in range(cc - k, cc + k + 1))                 and (not route_clear or self.route_gap(rr, cc, route_clear) >= route_clear)
        for rad in range(0, 40):
            ring = [(rr, cc) for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1) if max(abs(rr - r), abs(cc - c)) == rad]
            ring.sort(key=lambda t: math.hypot(t[0] - r, t[1] - c))
            for rr, cc in ring:
                if clear(rr, cc):
                    return (rr, cc)
        return None

    def small_island(self, r, c, town_tiles):
        """Nearest free land tile (within 8 tiles) on a small island rather than the mainland."""
        if not hasattr(self, '_island_of'):
            self._island_of = {}
            for grp in components(self.land_tiles()):
                for t in grp:
                    self._island_of[t] = len(grp)
        ext = getattr(self, 'ext_tiles', set())   # LAND_EXTENSIONS islets (Seafoam, Mirage Island...) belong to their own place
        cands = [(rr, cc) for rr in range(r - 8, r + 9) for cc in range(c - 8, c + 9)
                 if self._island_of.get((rr, cc), 10 ** 9) <= 400 * self.S ** 2 and (rr, cc) not in town_tiles and self.features[rr][cc] == '.'
                 and (rr, cc) not in ext]
        return min(cands, key=lambda t: math.hypot(t[0] - r, t[1] - c)) if cands else None

    def make_islet(self, r, c, name, region):
        """No island near an 'island' site: raise a small one (natural biomes) on open water and use its centre."""
        spot = self.open_water(r, c, 3)
        if not spot:
            return None
        sr, sc = spot
        for rr in range(sr - 1, sr + 2):
            for cc in range(sc - 1, sc + 2):
                if abs(rr - sr) + abs(cc - sc) <= 1 or value_noise(rr * 0.9, cc * 0.9, self.seed) > 0.4:
                    self.codes[rr][cc] = '~'
                    self.elev[rr][cc] = '1'
                    self.elevY[rr][cc] = SEA_Y + 4
        self.report['notes'].append(f"{region}: raised a small island for {name}.")
        return spot

    def place_on_land(self, name, r, c, sid, region, town_tiles):
        # Never on a town or road tile; walk outward to the nearest free land tile.
        best = None
        for rad in range(0, 6):
            for rr in range(r - rad, r + rad + 1):
                for cc in range(c - rad, c + rad + 1):
                    if max(abs(rr - r), abs(cc - c)) != rad:
                        continue
                    if self.is_land(rr, cc) and self.features[rr][cc] in ('.',):
                        best = (rr, cc); break
                if best: break
            if best: break
        if not best:
            if self.features[r][c] in ('.', 'W') and 0 <= r < self.rows and 0 <= c < self.cols:
                best = (r, c)   # a site out at sea: place it on the water tile
                self.report['warnings'].append(f"{region}: {name} ({sid}) is out at sea in the atlas, so it's placed on open water; check how that structure looks there.")
            else:
                self.report['skipped'].append(f"{region}: no free tile for {name} ({sid}).")
                return
        if best != (r, c):
            self.report['notes'].append(f"{region}: {name} moved {max(abs(best[0]-r), abs(best[1]-c))} tile(s) off a town/road/water tile.")
        self.features[best[0]][best[1]] = 'L'
        self.landmarks.append({'name': name, 'cells': [[best[0] + 1, best[1] + 1]], 'structure': [sid], 'placement': 'map', 'allow': [], 'region': region})

    def cave_style(self, m, name):
        cs = next((c for c in m['caveSystems'] if c['name'].split(' ')[0].lower() in name.lower() or name.lower().split('/ ')[-1].strip() in c['name'].lower()), None)
        ids = ' '.join(self.B[b][1] for b in (cs or {}).get('biomes', []) if b in self.B)
        if re.search(r'ice|frost|frozen|snow', ids + ' ' + name.lower()): return 'ice'
        if re.search(r'sulfur|thermal|volcan|magma|mantle', ids): return 'volcanic'
        if re.search(r'amethyst|crystal|geode', ids + ' ' + name.lower()): return 'crystal'
        if re.search(r'deep_dark|dark', ids + ' ' + name.lower()): return 'dark'
        if re.search(r'desert|sand', ids): return 'sand'
        return 'stone'

    # ---------------------------------------------------------------- output
    def land_tiles(self):
        return [(r, c) for r in range(self.rows) for c in range(self.cols) if self.codes[r][c] != '.']

    def clear_city_bands(self):
        """Landmarks (habitats, ruins, story sites) may not stand in a city build or its suburb band (one tile around the
        city's tiles): each such landmark moves to the nearest free land tile at least two tiles from every city."""
        cities = [[(r - 1, c - 1) for r, c in t['cells']] for t in self.towns if t.get('city')]
        if not cities:
            return
        def near_city(r, c, k):
            return any(max(abs(r - a), abs(c - b)) <= k for cells in cities for a, b in cells)
        town_cells = {(r - 1, c - 1) for t in self.towns for r, c in t['cells']}
        taken = {(l['cells'][0][0] - 1, l['cells'][0][1] - 1) for l in self.landmarks}
        for l in self.landmarks:
            r, c = l['cells'][0][0] - 1, l['cells'][0][1] - 1
            if not near_city(r, c, 1):
                continue
            best = None
            for rad in range(1, 8):
                ring = [(rr, cc) for rr in range(r - rad, r + rad + 1) for cc in range(c - rad, c + rad + 1) if max(abs(rr - r), abs(cc - c)) == rad]
                ring.sort(key=lambda t: math.hypot(t[0] - r, t[1] - c))
                for rr, cc in ring:
                    if 0 <= rr < self.rows and 0 <= cc < self.cols and self.is_land(rr, cc) and self.features[rr][cc] == '.' \
                            and (rr, cc) not in town_cells and (rr, cc) not in taken and not near_city(rr, cc, 1):
                        best = (rr, cc)
                        break
                if best:
                    break
            if not best:
                self.report['notes'].append(f"{l.get('region', '')}: {l['name']} stays inside a city band (no free land nearby).")
                continue
            if self.features[r][c] == 'L':
                self.features[r][c] = '.'
            self.features[best[0]][best[1]] = 'L'
            taken.discard((r, c)); taken.add(best)
            l['cells'] = [[best[0] + 1, best[1] + 1]] + [x for x in l['cells'][1:]]
            self.report['notes'].append(f"{l.get('region', '')}: {l['name']} moved out of a city's suburb band to tile [{best[0] + 1}, {best[1] + 1}].")

    def write(self, out, slug, legend):
        self.clear_city_bands()
        def grid_lines(g):
            return [' '.join(row) for row in g]
        head = [f'# {self.name}: {self.cols} x {self.rows} tiles of {TILE} blocks ({self.cols*TILE} x {self.rows*TILE} blocks). Row 1 is north.',
                '# Generated by tools/convert_atlas.py from the Pokemon region atlas. Do not edit by hand; edit the atlas and re-run.']
        with open(os.path.join(out, slug + '.txt'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(head + grid_lines(self.codes)) + '\n')
        with open(os.path.join(out, slug + '.elevation.txt'), 'w', encoding='utf-8') as f:
            plateau = getattr(self, 'plateau', set())
            elev = [[v + 'p' if (r, c) in plateau and v != '.' else v for c, v in enumerate(row)] for r, row in enumerate(self.elev)]
            f.write('\n'.join(head[:1] + ['# Elevation levels 0 (shore) .. 9 (highest summits); . = water; a trailing p = plateau (broad smooth top)']
                               + grid_lines(elev)) + '\n')
        with open(os.path.join(out, slug + '.features.txt'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(head[:1] + ['# . nothing  T town  R road  C cave route  E cave entrance  W water route  L landmark'] + grid_lines(self.features)) + '\n')
        strip = lambda d: {k: v for k, v in d.items() if k not in ('region',)}
        places = {'towns': [strip(t) for t in self.towns], 'routes': [strip(r) for r in self.routes] + [strip(r) for r in getattr(self, 'sea_routes', [])], 'caves': [strip(c) for c in self.caves],
                  'caverns': [strip(c) for c in self.caverns], 'rivers': [strip(r) for r in self.rivers], 'lakes': getattr(self, 'lakes', []),
                  'landmarks': [strip(l) for l in self.landmarks], 'ports': [strip(p) for p in getattr(self, 'ports', [])], 'forks': getattr(self, 'forks', [])}
        with open(os.path.join(out, slug + '.places.json'), 'w', encoding='utf-8') as f:
            json.dump(places, f, ensure_ascii=False, indent=1)

# ------------------------------------------------------------------------------------------------ validation

def validate(lm, legend, report):
    ok_tokens = set(legend) | {'.', '~', '_'}
    for r, row in enumerate(lm.codes):
        assert len(row) == lm.cols, f'{lm.name}: row {r+1} has {len(row)} cells'
        for c, k in enumerate(row):
            assert k in ok_tokens, f'{lm.name}: unknown code {k!r} at {r+1},{c+1}'
            assert (k == '.') == (lm.elev[r][c] == '.'), f'{lm.name}: water/elevation mismatch at {r+1},{c+1}'
    for kind in ('routes', 'caves'):
        for p in getattr(lm, kind):
            path = p['path']
            for a, b in zip(path, path[1:]):
                assert max(abs(a[0] - b[0]), abs(a[1] - b[1])) <= 1, f"{lm.name}: {p['name']} path jumps {a}->{b}"
    for t in lm.towns:
        for r, c in t['cells']:
            assert lm.features[r - 1][c - 1] == 'T' and (lm.codes[r - 1][c - 1] != '.') != bool(t.get('onWater')), f"{lm.name}: town {t['name']} tile {r},{c} invalid"

def min_gap(a, b):
    """Smallest block distance between land tiles of two placed landmasses (tile centres). Every coast tile is checked:
    a sample (every third coast tile in list order) changed with any coast edit elsewhere in a region and moved the
    other regions by a tile or two (Hoenn moved 80 blocks when Kanto's Cycling Road bay opened, 2026-12-05)."""
    def edge(lm):
        pts = []
        for r, c in lm.land_tiles():
            if any(not lm.is_land(r + dr, c + dc) for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                pts.append((lm.originX + (c + 0.5) * TILE, lm.originZ + (r + 0.5) * TILE))
        return pts
    pa, pb = edge(a), edge(b)
    return min(math.hypot(x1 - x2, z1 - z2) for x1, z1 in pa for x2, z2 in pb) - TILE

# ------------------------------------------------------------------------------------------------ main

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('atlas'); ap.add_argument('out')
    ap.add_argument('--scale', choices=sorted(SCALES), default='normal',
                    help='normal: 480 blocks per unit (regions/atlas); test: 240, for quick test worlds (regions/atlas-test); original: 960')
    ap.add_argument('--blocks-per-unit', type=int, default=None, help='overrides --scale')
    ap.add_argument('--keep-replaced', action='store_true', help="keep biomes COBBLEVERSE's biome_replacer swaps (if you've removed those lines from its config)")
    a = ap.parse_args()
    if a.blocks_per_unit is None:
        a.blocks_per_unit = SCALES[a.scale]
    # At least 2 tiles of road between two towns a route links, at every scale: first for the crowded test worlds, at the
    # normal scale too since the city builds' footprints grew (T-12: Routes 7-8 and 202 were down to one tile).
    min_road = 2 if a.blocks_per_unit <= SCALES['normal'] else 0
    atlas = json.load(open(a.atlas, encoding='utf-8'))
    tpu = a.blocks_per_unit / TILE
    if abs(tpu - round(tpu * 2) / 2) > 1e-9:
        print(f'note: {a.blocks_per_unit} blocks per unit = {tpu} tiles per unit (not a multiple of 0.5); matrices are rounded up.')
    maps = {m['name']: m for m in atlas['maps']}
    report = {'substituted': Counter(), 'skipped': [], 'warnings': [], 'notes': []}
    os.makedirs(a.out, exist_ok=True)

    joint_w = maps['Johto']['w'] + maps['Kanto']['w']
    joint_h = max(maps['Johto']['h'], maps['Kanto']['h'])
    defs = [('kanto_johto', 'Kanto + Johto', joint_w, joint_h, [(maps['Johto'], 0), (maps['Kanto'], maps['Johto']['w'])]),
            ('hoenn', 'Hoenn', maps['Hoenn']['w'], maps['Hoenn']['h'], [(maps['Hoenn'], 0)]),
            ('sinnoh', 'Sinnoh', maps['Sinnoh']['w'], maps['Sinnoh']['h'], [(maps['Sinnoh'], 0)]),
            ('unova', 'Unova', maps['Unova']['w'], maps['Unova']['h'], [(maps['Unova'], 0)])]
    ref_masks, ref_lakes = None, {}
    if abs(tpu - REF_TPU) > 1e-9:
        # Towns keep the footprint (tile count and shape) they have at the original scale: work it out there first.
        ref_masks = {}
        for slug, name, w, h, regs in defs:
            ref = Landmass(name, w, h, [(json.loads(json.dumps(mm)), x) for mm, x in regs], atlas, REF_TPU, a.keep_replaced,
                           {'substituted': Counter(), 'skipped': [], 'warnings': [], 'notes': []})
            ref.build_grids()
            ref_masks.update(ref.town_masks)
            # elevated lakes at the original scale: (row, col in atlas units, tiles), so lakes keep their real area
            ref_lakes[slug] = [((sum(r for r, _ in g) / len(g) - ref.M + 0.5) / REF_TPU, (sum(c for _, c in g) / len(g) - ref.M + 0.5) / REF_TPU, len(g))
                               for g in components([(r, c) for r, c, _ in ref.elevated_water]) if len(g) >= 2]
    landmasses = [(slug, Landmass(name, w, h, regs, atlas, tpu, a.keep_replaced, report, ref_masks, min_road)) for slug, name, w, h, regs in defs]
    for slug, lm in landmasses:
        lm.ref_lakes = ref_lakes.get(slug, [])
    legend = {}
    for slug, lm in landmasses:
        lm.spawn = None
        lm.build_grids()
        apply_land_extensions(lm)   # LAND_EXTENSIONS (land the atlas frame cut off)
        apply_elevation_fixes(lm)   # ELEVATION_FIXES (wetlands down to sea level)
        lm.build_places(legend)
        smooth_route_elevation(lm)   # ROUTE_BAND: gentle ground along land routes
        ensure_surf_water(lm)     # Surf (W) tiles: real, open water at every scale (its shore lowering comes before the
                                  # biome steps, so the altitude rule sees the final heights: no snowy slopes at level 1)
        add_switchbacks(lm)          # SWITCHBACK_GRADE: zig-zags where a route still climbs steeply
        apply_biome_fixes(lm)   # BIOME_FIXES (places that look as they do in the games)
        smooth_biomes(lm)   # SMOOTHING (calmer, more natural biome layout; trial regions only)
        apply_altitude_rule(lm)   # HIGH_BIOMES: no peaks, groves or glaciers in the lowlands
        apply_biome_fixes(lm, late=True)   # BIOME_FIXES with 'late': after everything that could change their tiles
        fit_river_levels(lm)      # rivers never above their final ground (and they end at their mouth)
        for row in lm.codes:
            for k in row:
                if k not in ('.', '~', '_') and k not in legend:
                    legend[k] = lm.biome_id(k)

    # World layout: Kanto at the centre of the world (Johto attached to its west). The others sit where the user's world
    # map has them (WORLD_MAP: region box centres in that map's pixels): Hoenn just south, Sinnoh far south-west, Unova
    # east and a little south. Each is placed along its direction from Kanto + Johto, at the map's scale (Kanto + Johto's
    # frame as wide as its map box), then pushed outward along that line until its coasts are 2,000+ blocks from the
    # landmasses already placed.
    kj, ho, si, un = (lm for _, lm in landmasses)
    johto_tiles, kanto_tiles = int(maps['Johto']['w'] * tpu), int(math.ceil(maps['Kanto']['w'] * tpu))
    M = kj.M
    kj.originX = -(M + johto_tiles + kanto_tiles // 2) * TILE
    kj.originZ = -(M + int(math.ceil(maps['Kanto']['h'] * tpu)) // 2) * TILE
    names = [lm for _, lm in landmasses]
    kjc = WORLD_MAP['Kanto + Johto']
    bpp = kj.cols * TILE / kjc[2]   # blocks per map pixel
    kcx, kcz = kj.originX + kj.cols * TILE / 2, kj.originZ + kj.rows * TILE / 2
    placed = [kj]
    for lm in (ho, un, si):
        mx, my, _ = WORLD_MAP[lm.name]
        dx, dz = (mx - kjc[0]) * bpp, (my - kjc[1]) * bpp
        f = 1.0
        while True:
            lm.originX = int(round((kcx + dx * f - lm.cols * TILE / 2) / TILE)) * TILE
            lm.originZ = int(round((kcz + dz * f - lm.rows * TILE / 2) / TILE)) * TILE
            if all(min_gap(lm, o) >= 2000 for o in placed) or f > 8:
                break
            f += 0.02
        placed.append(lm)
        report['notes'].append(f"{lm.name}: placed as on the world map, {f:.2f}x the map's distance from Kanto + Johto (2,000+ blocks of ocean).")
    gap = 0
    gaps = {}
    for i in range(len(names)):
        for j in range(i + 1, len(names)):
            gaps[(names[i].name, names[j].name)] = min_gap(names[i], names[j])
    report['frame_gap'] = gap
    for (x, y), g in gaps.items():
        if g < 2000:
            report['warnings'].append(f'{x} and {y}: only {int(g)} blocks of ocean between their coasts.')

    for slug, lm in landmasses:
        validate(lm, legend, report)
        lm.write(a.out, slug, legend)

    spawn = kj.spawn
    placed = sorted(set().union(*[lm.used_structures for lm in names]))
    cfg = {
        'enabled': True,
        'requireTerralith': True,
        # COBBLEVERSE ships the Johto/Hoenn/Sinnoh packs as optional; switch them on for the gyms and sites.
        'enableDatapacks': ['COBBLEVERSE-Johto-DP', 'COBBLEVERSE-Hoenn-DP', 'COBBLEVERSE-Sinnoh-DP'],
        'structures': {'randomVillages': False, 'legendaryPatterns': LEGENDARY_PATTERNS},
        'ocean': {'shallowMin': -0.42, 'shallowMax': -0.20, 'min': -0.85, 'max': -0.50, 'shelfWidth': 256, 'slopeWidth': 768, 'exclusions': []},
        'coast': {'width': 128, 'inlandDistance': 320, 'coastContinentalness': -0.12, 'inlandContinentalness': 0.45,
                  'variation': 0.1, 'noiseScale': 160, 'noiseAmount': 48},
        # smoothing 1.0 tile: the large smoothed biome areas meet in curves, not tile steps; little dither speckle
        'blend': {'scale': 300, 'amount': 70, 'detailScale': 36, 'detailAmount': 12, 'dither': 2, 'smoothing': 1.0, 'smoothHeights': True},
        'islets': {'enabled': True, 'spacing': 1024, 'chance': 0.15, 'minRadius': 35, 'maxRadius': 190, 'minDistanceFromLand': 600, 'minPeak': 0.0, 'maxPeak': 0.35},
        'skyIslands': {'enabled': True, 'overLand': False, 'spacing': 448, 'chance': 0.35, 'minRadius': 28, 'maxRadius': 80, 'minY': 150, 'maxY': 210,
                       'biomes': ['minecraft:meadow', 'minecraft:cherry_grove', 'minecraft:flower_forest', 'minecraft:birch_forest']},
        'keepNaturalBiomes': ['#minecraft:is_ocean', '#minecraft:is_beach', '#minecraft:is_river', '#c:is_cave'],
        'elevationLevels': ELEVATION_LEVELS,
        'landmasses': [{'name': slug, 'matrix': slug + '.txt', 'elevation': slug + '.elevation.txt', 'features': slug + '.features.txt',
                        'places': slug + '.places.json', 'originX': lm.originX, 'originZ': lm.originZ, 'cellSize': TILE, 'spawn': slug == 'kanto_johto'}
                       for slug, lm in landmasses],
        'legend': legend,
        'structureCodes': {},
        'structureRules': [{'area': 'everywhere', 'deny': PACK_BANS},
                           # on the map only (land and its seas); the vanilla world beyond keeps its outposts
                           {'area': 'land', 'deny': OUTPOST_BANS}, {'area': 'ocean', 'deny': OUTPOST_BANS}],
    }
    if spawn:
        cfg['spawn'] = {'x': int(kj.originX + spawn[0]), 'z': int(kj.originZ + spawn[1])}
    # Normal Minecraft generation returns beyond 15,000 blocks from spawn (user, 2026-11-29), never near a region or the
    # remote Johto League island.
    cfg['vanillaBeyond'] = {'radius': 15000, 'blend': 1500, 'keepAway': 2000}
    cfg['caveBiomes'] = [a for _, lm in landmasses for a in cave_biome_areas(lm)]
    kjl = next((lm for slug, lm in landmasses if slug == 'kanto_johto'), None)
    kl = next((l for l in (kjl.landmarks if kjl else []) if l['structure'][0] == 'cobbleverse:kanto_league'), None)
    if kl is not None:
        off = kl.get('offset', [0, 0])
        at = [int(kjl.originX + (kl['cells'][0][1] - 0.5) * TILE + off[0]), int(kjl.originZ + (kl['cells'][0][0] - 0.5) * TILE + off[1])]
        cfg['leagueLink'] = dict(LEAGUE_LINK, local=dict(LEAGUE_LINK['local'], at=at))
        report['notes'].append(f"League link: Kanto League at {at[0]}, {at[1]} <-> Johto League on a sky island at "
                               f"{LEAGUE_LINK['remote']['x']}, {LEAGUE_LINK['remote']['y']}, {LEAGUE_LINK['remote']['z']}.")
    if kjl is not None:
        st = stronghold_site(kjl)
        if st:
            cfg['strongholds'] = [{'x': int(kjl.originX + (st[1] + 0.5) * TILE), 'z': int(kjl.originZ + (st[0] + 0.5) * TILE)}]
            report['notes'].append(f"Stronghold: always under Kanto + Johto at x={cfg['strongholds'][0]['x']}, z={cfg['strongholds'][0]['z']} "
                                   f"(tile {st[0] + 1}, {st[1] + 1}: inland, away from towns, roads, caves and lakes).")
    used = {v['biome'] if isinstance(v, dict) else v for v in legend.values()} | {c['biome'] for c in cfg['caveBiomes']}         | set(cfg['skyIslands']['biomes'])
    modded = sorted(b for b in used if ':' in b and not (b.startswith('minecraft:') and b.split(':', 1)[1] in VANILLA_BIOMES))
    cfg['biomeFallbacks'] = {b: BIOME_FALLBACKS[b] for b in modded if b in BIOME_FALLBACKS}
    for b in modded:
        if b not in BIOME_FALLBACKS:
            report['warnings'].append(f'Biome {b} has no vanilla stand-in in BIOME_FALLBACKS: without its mod, its cells keep the natural biome.')
    with open(os.path.join(a.out, 'cobbleregions.json'), 'w', encoding='utf-8') as f:
        json.dump(cfg, f, ensure_ascii=False, indent=1)

    # ---------------------------------------------------------------- report
    L = ['# Atlas → Cobble Regions conversion report', '',
         f'Scale: **{a.blocks_per_unit} blocks per atlas unit**, {TILE}-block tiles ({tpu:g} tiles per unit; each atlas tile = {tpu/8:g} tiles).',
         f'Each landmass has a {kj.M}-tile margin; where the atlas land runs off its frame it continues into a ragged coast. '
         f'Frames are {report.get("frame_gap", GAP):,} blocks apart. Towns, ports, roads, rivers, lakes, caverns and heights keep their '
         f'size in blocks; only the wilderness changes with the scale.', '',
         '## Landmasses', '', '| Landmass | Tiles | Blocks | North-west corner | Towns | Roads | Cave tunnels | Caverns | Rivers | Lakes | Placed structures |', '|---|---|---|---|---|---|---|---|---|---|---|']
    for slug, lm in landmasses:
        L.append(f'| {lm.name} | {lm.cols} × {lm.rows} | {lm.cols*TILE:,} × {lm.rows*TILE:,} | {lm.originX}, {lm.originZ} | {len(lm.towns)} | {len(lm.routes)} | {len(lm.caves)} | {len(lm.caverns)} | {len(lm.rivers)} | {len(getattr(lm, 'lakes', []))} | {len(lm.landmarks)} |')
    L += ['', '## Ocean between landmasses (closest coasts)', '']
    L += [f'- {x} ↔ {y}: {int(g):,} blocks' for (x, y), g in gaps.items()]
    if spawn:
        L += ['', f"World spawn: Pallet Town, x={cfg['spawn']['x']}, z={cfg['spawn']['z']}."]
    L += ['', '## Towns, villages and gyms', '', '| Town | Size | Max buildings | Village (first that exists) | Gym | Buildings swapped in |', '|---|---|---|---|---|---|']
    for _, lm in landmasses:
        for t in lm.towns:
            L.append(f"| {t['name']} ({t['region']}) | {t['kind']}, {len(t['cells'])} tiles | {t['maxBuildings'] or 'no cap'} | {', '.join(t['village'])} | {t['gym'][0] if t['gym'] else '—'} | {', '.join(b[0] for b in t['buildings']) or '—'} |")
    L += ['', '## Story locations (villain-team bases)', '']
    placed_story = set()
    for _, lm in landmasses:
        for region, sid, tname, how in lm.story:
            placed_story.add(sid)
            L.append(f"- {region}: `{sid}` → {tname}, {how}")
    L += [f"- `{s}`: its town isn't in the atlas, so it isn't placed (random copies still banned)." for s in STORY_IDS if s not in placed_story]
    L += ['', 'Random copies of these are banned (structures.legendaryPatterns). The pack has no Team Aqua/Magma, Plasma, Flare, Skull or Yell buildings; '
          'stand-ins for the Aqua and Magma hideouts, the Game Corners and the Galactic Warehouse are in TOWN_BUILDINGS and RUINS.']
    L += ['', '## Ports (PORT_TOWNS)', '', 'Cobble Regions builds each pier (and lighthouse) from places.json "ports" (gen/PortDecorator).', '',
          '| Town | Sea side | Was on open sea | Now | Tiles turned to sea | Inlet length | Pier at tile | Ship | Lighthouse |', '|---|---|---|---|---|---|---|---|---|']
    for _, lm in landmasses:
        for region, name, spec, was, now, n, inlet, cell, ship in getattr(lm, 'port_report', []):
            L.append(f"| {name} ({region}) | {spec['side']} | {'yes' if was else 'no'} | {'yes' if now else '**no**'} | {n} | {inlet or '—'} | "
                     f"{cell or '—'} | {(spec['ship'] + ' at ' + str(ship)) if ship else 'moored boat (Cobble Regions)' if spec.get('boat') and cell else '—'} | {('pier head' if spec.get('lighthouse') is True else f"on the shore, {spec['lighthouse']} end") if spec.get('lighthouse') and cell else '—'} |")
    L += ['', '## Legendary sites and leagues placed', '']
    for _, lm in landmasses:
        for l in lm.landmarks:
            L.append(f"- {l['region']}: {l['name']} → `{l['structure'][0]}` at tile {l['cells'][0]}")
    L += ['', '## Ruins, cave dressing and other landmarks', '',
          'Stand-ins from the pack (docs/ruins-and-landmarks-proposal.md). Not banned unless legendary: their random copies still spawn, and one structure may stand in for several sites.', '',
          '| Region | Site | Structure | Tile | How |', '|---|---|---|---|---|']
    for _, lm in landmasses:
        for region, site, sid, tile, how in getattr(lm, 'ruins', []):
            L.append(f'| {region} | {site} | `{sid}` | {tile} | {how} |')
    L += ['', 'Random copies of these are banned (structures.legendaryPatterns). Anything not placed (other legendaries, Unova sites, Mew, Jirachi, Deoxys, Manaphy, Darkrai…) still spawns normally where the pack puts it.',
          '', '## Ground heights (lowlands lowered, mountains kept)', '',
          'Approximate ground Y (the middle of each tile elevation level) of land below the mountain bands (old level < 6), old → new.', '',
          '| Landmass | Tiles | p25 | Median | p75 | p90 |', '|---|---|---|---|---|---|']
    for lm in names:
        hs = getattr(lm, 'height_stats', None)
        if not hs:
            continue
        old, new = hs
        keys = [t for t, v in old.items() if v < 6]
        if not keys:
            continue
        def pct(vals, q):
            vals = sorted(vals)
            return vals[min(len(vals) - 1, int(q * len(vals)))]
        oy = [level_mid_y(old[t]) for t in keys]; ny = [level_mid_y(new[t]) for t in keys]
        L.append(f'| {lm.name} | {len(keys)} | ' + ' | '.join(f'{pct(oy, q):.0f} → {pct(ny, q):.0f}' for q in (0.25, 0.5, 0.75, 0.9)) + ' |')
    L += ['', '## Biome smoothing (SMOOTHING)', '']
    for lm in names:
        st = getattr(lm, 'smoothing_stats', None)
        if not st:
            continue
        (b0, a0), ((tb, pb), (ta, pa)) = st, lm.smoothing_table
        L += [f'### {lm.name}', '', f"Patches {b0['patches']} → {a0['patches']}, median {b0['median']} → {a0['median']} tiles, largest "
              f"{b0['largest']} → {a0['largest']}, under the minimum patch {b0['under_min']} → {a0['under_min']}.", '',
              '| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |', '|---|---|---|---|---|---|']
        for bm in sorted(set(tb) | set(ta), key=lambda x: -tb.get(x, 0)):
            flag = 'GONE' if not ta.get(bm) else 'shrank by more than half' if ta[bm] * 2 < tb.get(bm, 0) else ''
            L.append(f'| `{bm}` | {tb.get(bm, 0)} | {pb.get(bm, 0)} | {ta.get(bm, 0)} | {pa.get(bm, 0)} | {flag} |')
        L.append('')
    L += ['## Biome substitutions (COBBLEVERSE replaces these Terralith biomes)', '']
    if a.keep_replaced:
        L.append('Kept as-is (--keep-replaced).')
    else:
        L += [f'- `{k}` → `{REPLACED[k]}` ({n} tiles)' for k, n in sorted(report['substituted'].items())] or ['- none used']
    L += ['', '## Not converted', ''] + [f'- {s}' for s in report['skipped']]
    L += ['- Cave biomes (ice, sulfur, dripstone…) from the atlas underground layer: Cobble Regions leaves cave biomes natural.',
          '- Skylands layer: Cobble Regions scatters its own sky islands; COBBLEVERSE replaces the Terralith skylands biomes anyway.',
          '- Caverns have no connecting tunnel unless a tunnel route runs into them; reach them by digging until entrances are added.',
          '- Non-structure landmarks (Safari Zones, forests, deserts) are biome areas only.',
          '', '## Warnings', ''] + ([f'- {w}' for w in report['warnings']] or ['- none'])
    L += ['', '## Notes', ''] + [f'- {n}' for n in report['notes']]
    with open(os.path.join(a.out, 'conversion-report.md'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(L) + '\n')
    print(json.dumps({'out': a.out, 'landmasses': {lm.name: [lm.cols, lm.rows] for lm in names},
                      'gaps': {f'{x} / {y}': int(g) for (x, y), g in gaps.items()},
                      'warnings': len(report['warnings']), 'skipped': len(report['skipped'])}, ensure_ascii=False, indent=1))

if __name__ == '__main__':
    main()
