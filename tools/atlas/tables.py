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
