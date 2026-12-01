"""Layout specs for the big Pokemon cities, for the Cobble Regions skyscraper kit.

Each city below is written by hand from the game maps (version named per city) and scaled to its
Cobble Regions footprint (80-block tiles, regions/atlas/*.places.json). This script turns the specs into:

  <city>.json        layout in the style of prototypes/skyscrapers/city_demo_layout.json, plus
                     streets, entries, water, parks/plazas and "special" buildings
  <city>_plan.png    top-down plan (needs Pillow)
  schematics.txt     ASCII plans (one character = 8 x 16 blocks)

Coordinates: x east, z south, origin at the north-west corner of the city's footprint bounding box.
y = 0 is street level of the base layer, as in the demo city.
Rotation follows the kit convention (template front = north at rotation 0), clockwise:
  faces north = 0, east = 90, south = 180, west = 270.

Kit lots are 36 x 36 (the demo city's lot). The kit design for each lot is drawn from the city's
zones with a seeded RNG, so the files regenerate identically. Run:  python gen_city_layouts.py
"""
import json
import os
import random

OUT = os.path.dirname(os.path.abspath(__file__))
TILE = 80
LOT = 36
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}

# kit base -> template name (prototypes/skyscrapers)
KIT = {
    'office': 'castelia_glass_office',
    'galactic': 'galactic_stepped_hq',
    'broadcast': 'goldenrod_broadcast_tower',
    'apartments': 'saffron_apartments',
    'department_store': 'celadon_department_store',
    'lowrise': 'saffron_apartments',     # apartments variant cut to 2-4 floors, or a house from the town's village pool
}
STREET_KIND = {'boulevard': 19, 'avenue': 15, 'street': 11, 'lane': 7}
# layout base -> variant_settings.json base, and its floor range there
KIT_KEY = {'office': 'office', 'galactic': 'galactic', 'broadcast': 'broadcast', 'apartments': 'apartments',
           'department_store': 'dept', 'lowrise': 'apartments'}
KIT_FLOORS = {'office': (10, 14), 'galactic': (7, 9), 'broadcast': (9, 11), 'apartments': (6, 16), 'dept': (5, 10)}

from city_styles import STYLE  # noqa: E402


def R(x, z, w, d):
    return {'x': x, 'z': z, 'w': w, 'd': d}


def overlap(a, b):
    return a['x'] < b['x'] + b['w'] and b['x'] < a['x'] + a['w'] and a['z'] < b['z'] + b['d'] and b['z'] < a['z'] + a['d']


def inside(a, b):
    return a['x'] >= b['x'] and a['z'] >= b['z'] and a['x'] + a['w'] <= b['x'] + b['w'] and a['z'] + a['d'] <= b['z'] + b['d']


# ------------------------------------------------------------------ helpers used by the specs
def st(name, x, z, w, d, kind='street'):
    return {'name': name, 'kind': kind, **R(x, z, w, d)}


def sp(sid, name, game, structure, x, z, w, d, faces, notes='', template=None, height=None, offsite=False, kind='building'):
    s = {'id': sid, 'name': name, 'game_building': game, 'structure': structure, 'kind': kind,
         **R(x, z, w, d), 'rotation': ROT[faces], 'faces': faces}
    if template:
        s['template'] = template
    if height:
        s['height_hint'] = height
    if offsite:
        s['offsite'] = True
    if notes:
        s['notes'] = notes
    return s


def ent(route, side, a, b, tile, notes=''):
    """Entry on an edge: side N/S/E/W, a..b = the span along that edge (x for N/S, z for E/W)."""
    e = {'route': route, 'side': side, 'from': a, 'to': b, 'atlas_tile': tile}
    if notes:
        e['notes'] = notes
    return e


def blk(x, z, w, d, front='NS', fill='auto', name=None):
    b = {**R(x, z, w, d), 'front': front, 'fill': fill}
    if name:
        b['name'] = name
    return b


def zone(x, z, w, d, weights, floors, tier):
    return {**R(x, z, w, d), 'weights': weights, 'floors': floors, 'tier': tier}


PC = 'cobbleregions:pokecenter'
MART = 'cobbleregions:pokemart'

# =================================================================== city specs
CITIES = []

# ------------------------------------------------------------------ Saffron
CITIES.append({
    'city': 'Saffron', 'region': 'Kanto', 'seed': 101,
    'game_version': 'HeartGold/SoulSilver (FireRed/LeafGreen has the same plan; HGSS adds the Magnet Train station in the NW)',
    'character': 'Dense, uniform grid inside a ring road and a forest belt. Rows of 3-5 storey apartment blocks, Silph Co. '
                 'the one tower in the middle. Four gatehouses, one per side. Almost no greenery inside the ring.',
    'atlas': {'region': 'kanto_johto', 'rows': [43, 46], 'cols': [165, 168]},
    'size': [320, 320],
    'streets': [
        st('Ring Road N', 10, 10, 300, 15, 'avenue'), st('Ring Road S', 10, 295, 300, 15, 'avenue'),
        st('Ring Road W', 10, 25, 15, 270, 'avenue'), st('Ring Road E', 295, 25, 15, 270, 'avenue'),
        st('West Street', 97, 25, 11, 270), st('East Street', 212, 25, 11, 270),
        st('North Cross Street', 25, 97, 270, 11), st('South Cross Street', 25, 212, 270, 11),
        st('Route 5 gate road', 212, 0, 11, 10), st('Route 6 gate road', 97, 310, 11, 10),
        st('Route 7 gate road', 0, 97, 10, 11), st('Route 8 gate road', 310, 97, 10, 11),
    ],
    'blocks': [blk(x, z, w, d) for z, d in ((25, 72), (108, 104), (223, 72)) for x, w in ((25, 72), (108, 104), (223, 72))],
    'specials': [
        sp('S1', 'Silph Co.', 'Silph Co. Head Office', 'custom', 128, 128, 64, 64, 'south', height=80,
           template='ccs:houses/saffron/3x2/silph_co (33x22x44, fallback)',
           notes='Tallest building in Kanto. Today cobbleverse:team_rocket_tower is swapped in; kit B (galactic) in grey/tan is the nearest kit stand-in.'),
        sp('S2', 'Saffron Gym', "Sabrina's Gym", 'cobbleverse:sabrina', 258, 40, 27, 24, 'south'),
        sp('S3', 'Fighting Dojo', 'Fighting Dojo', 'custom', 228, 40, 24, 24, 'south',
           template='ccs:houses/saffron/2x2/dojo (22x22)'),
        sp('S4', 'Magnet Train Station', 'Magnet Train station (HGSS)', 'custom', 29, 30, 64, 34, 'south',
           notes='Platform runs E-W; a short elevated stub can leave toward the coast (Goldenrod line).'),
        sp('S5', "Copycat's house", "Copycat's house", 'lowrise', 34, 70, 22, 22, 'south'),
        sp('S6', 'Poke Mart', 'Poke Mart', MART, 227, 112, 23, 22, 'west'),
        sp('S7', 'Pokemon Center', 'Pokemon Center', PC, 40, 226, 22, 23, 'north'),
        sp('S8', "Mr. Psychic's house", "Mr. Psychic's house", 'lowrise', 262, 226, 22, 22, 'north'),
    ],
    'plazas': [{'name': 'Silph Co. forecourt', 'kind': 'plaza', **R(108, 108, 104, 104)}],
    'parks': [], 'water': [],
    'entries': [ent('Route 5', 'N', 212, 223, [42, 167], 'gatehouse'), ent('Route 6', 'S', 97, 108, [47, 166], 'gatehouse'),
                ent('Route 7', 'W', 97, 108, [44, 164], 'gatehouse'), ent('Route 8', 'E', 97, 108, [44, 169], 'gatehouse')],
    'zones': [zone(25, 108, 270, 104, {'office': 3, 'galactic': 1, 'apartments': 3}, [8, 14], 'core'),
              zone(108, 25, 104, 270, {'office': 3, 'galactic': 1, 'apartments': 3}, [8, 14], 'core')],
    'default_zone': {'weights': {'apartments': 6, 'office': 1}, 'floors': [5, 10], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Celadon
CITIES.append({
    'city': 'Celadon', 'region': 'Kanto', 'seed': 102,
    'game_version': 'HeartGold/SoulSilver, checked against FireRed/LeafGreen (same placement of every landmark)',
    'character': 'A wide, green city: one long avenue, a north row of big buildings (Department Store the tallest), '
                 'a fountain park, a pond and flower beds. Mid-rise, never a skyline. The game map is about 3:2 wide.',
    'atlas': {'region': 'kanto_johto', 'rows': [43, 46], 'cols': [151, 154]},
    'size': [320, 320],
    'recommended_footprint': '4 x 3 tiles (320 x 240) plus forest, or keep 4 x 4 and let the south quarter be the gardens (as here).',
    'streets': [
        st('Celadon Avenue', 10, 92, 310, 15, 'avenue'),
        st('Route 16 Road', 0, 148, 140, 11),
        st('Game Corner Street', 232, 107, 11, 93),
        st('Hotel Road', 140, 200, 170, 11),
        st('North Row Lane', 10, 14, 4, 78, 'lane'),
    ],
    'blocks': [
        blk(14, 14, 296, 78, front='south', name='North row'),
        blk(14, 107, 126, 41, fill='park', name='Fountain park'),
        blk(140, 107, 92, 93, name='Game Corner block'),
        blk(243, 107, 67, 93, front='west', name='East houses'),
        blk(14, 159, 86, 91, name='Gym block'),
        blk(140, 211, 170, 39, front='north', name='Hotel row'),
    ],
    'specials': [
        sp('S1', 'Celadon Department Store', 'Celadon Department Store', 'custom', 20, 20, 48, 66, 'south', height=56,
           template='ccs:houses/celadon/3x2/department_store (33x22x33); kit E (department_store) is the nearest kit piece',
           notes='Largest shop in Kanto, 6 floors + rooftop garden. Two entrances on the south face.'),
        sp('S2', 'Celadon Condominiums', 'Celadon Mansion / Condominiums', 'custom', 104, 26, 48, 60, 'south', height=40,
           notes='Kit D (apartments) at 8-9 floors with a roof garden works; back entrance on the north side in the games.'),
        sp('S3', 'Pokemon Center', 'Pokemon Center', PC, 278, 62, 22, 23, 'south'),
        sp('S4', 'Game Corner', 'Rocket Game Corner (Team Rocket Hideout below)', 'custom', 150, 110, 52, 40, 'south',
           template='ccs:houses/celadon/2x2/game_center (22x22x25)', notes='Hideout: 4 basement floors under it.'),
        sp('S5', 'Prize Exchange', 'Game Corner prize exchange', 'lowrise', 206, 116, 22, 22, 'south'),
        sp('S6', 'Celadon Gym', "Erika's Gym", 'cobbleverse:erika', 36, 170, 27, 23, 'north',
           notes='In the games the door is on the south side, into a flower garden; here it faces the Route 16 road.'),
        sp('S7', 'Celadon Hotel', 'Celadon Hotel', 'lowrise', 250, 214, 40, 30, 'north'),
        sp('S8', 'Restaurant', 'Celadon restaurant', 'lowrise', 200, 214, 26, 24, 'north'),
    ],
    'plazas': [{'name': 'Game Corner forecourt', 'kind': 'plaza', **R(140, 154, 92, 46)}],
    'parks': [{'name': 'Fountain park', 'kind': 'park', **R(14, 107, 126, 41)},
              {'name': 'Gym flower garden', 'kind': 'park', **R(14, 196, 86, 54)},
              {'name': 'Celadon gardens (south forest edge)', 'kind': 'park', **R(0, 250, 320, 70)}],
    'water': [{'name': 'Celadon pond (bridge on the Route 16 road)', **R(100, 159, 40, 80)}],
    'entries': [ent('Route 7', 'E', 92, 107, [44, 155]), ent('Route 16', 'W', 148, 159, [44, 150])],
    'zones': [zone(14, 14, 296, 78, {'apartments': 4, 'office': 1}, [6, 10], 'mid')],
    'default_zone': {'weights': {'apartments': 4, 'lowrise': 3}, 'floors': [3, 7], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Goldenrod
CITIES.append({
    'city': 'Goldenrod', 'region': 'Johto', 'seed': 103,
    'game_version': 'HeartGold/SoulSilver (Gold/Silver/Crystal has the same skeleton; HGSS adds the Global Terminal and the elevated Magnet Train line)',
    'character': 'Cross-shaped core: a broad N-S avenue and an E-W avenue that ends on a pier in the sea at the Radio Tower. '
                 'Dense blocks of 3-6 storey offices and flats; Department Store and Radio Tower are the tall ones. '
                 'The Magnet Train runs east on a viaduct from the station by the crossing.',
    'atlas': {'region': 'kanto_johto', 'rows': [67, 70], 'cols': [49, 52]},
    'size': [320, 320],
    'recommended_footprint': 'Keep 4 x 4, but the atlas column 48 should be coast: in the game the whole west edge is sea and the Radio Tower stands on a pier.',
    'streets': [
        st('Goldenrod Avenue', 166, 0, 19, 320, 'boulevard'),
        st('Radio Tower Road', 96, 140, 70, 19, 'boulevard'), st('Radio Tower Road (east)', 185, 140, 125, 19, 'boulevard'),
        st('North Street', 185, 92, 125, 11), st('South Street', 96, 290, 70, 11), st('South Street (east)', 185, 290, 125, 11),
        st('East Lane', 250, 159, 11, 131),
    ],
    'blocks': [
        blk(96, 10, 70, 130, front='east', name='Station block'),
        blk(185, 10, 125, 82, front='south', name='Gym block'),
        blk(185, 103, 125, 37, front='south', name='Viaduct row'),
        blk(96, 159, 70, 131, front='east', name='Game Corner block'),
        blk(185, 159, 65, 131, front='west', name='Department Store block'),
        blk(261, 159, 49, 131, front='west', name='East neighbourhood'),
    ],
    'specials': [
        sp('S1', 'Radio Tower', 'Goldenrod Radio Tower', 'cobbleverse:rocket_radio_tower', 40, 96, 41, 42, 'south', height=60,
           notes='On the pier at the west end of the E-W avenue; twin fountains in the plaza in front. Kit C (broadcast) is a taller alternative.'),
        sp('S2', 'Global Terminal', 'Global Terminal (HGSS)', 'custom', 98, 94, 32, 44, 'south',
           notes='Dark glass block with a dish on the roof.'),
        sp('S3', 'Magnet Train Station', 'Magnet Train station', 'custom', 132, 94, 32, 44, 'south'),
        sp('S4', 'Magnet Train viaduct', 'Magnet Train line', 'custom', 164, 110, 156, 6, 'east', kind='overhead',
           notes='Elevated track at y~12 from the station east across the avenue and off the edge.'),
        sp('S5', 'Goldenrod Gym', "Whitney's Gym", 'cobbleverse:chiara', 196, 20, 41, 32, 'south'),
        sp('S6', 'Flower Shop', 'Flower shop', 'lowrise', 250, 24, 22, 22, 'south'),
        sp('S7', 'Name Rater', 'Name Rater', 'lowrise', 136, 14, 22, 22, 'east'),
        sp('S8', 'Game Corner', 'Goldenrod Game Corner', 'custom', 124, 166, 40, 34, 'east',
           notes='Across the avenue from the Department Store.'),
        sp('S9', 'Pokemon Center', 'Pokemon Center', PC, 140, 208, 22, 23, 'east'),
        sp('S10', 'Department Store', 'Goldenrod Department Store', 'custom', 190, 166, 40, 44, 'west', height=56,
           notes='Kit E (department_store) at 8 floors is a good fit.'),
        sp('S11', 'Bike Shop', 'Miracle Cycle', 'lowrise', 270, 250, 24, 24, 'west'),
        sp('S12', "Bill's family house", "Bill's house", 'lowrise', 100, 262, 22, 22, 'east'),
        sp('S13', 'Underground entrance (north)', 'Goldenrod Tunnel', 'custom', 100, 60, 9, 9, 'east', kind='kiosk'),
        sp('S14', 'Underground entrance (south)', 'Goldenrod Tunnel', 'custom', 100, 240, 9, 9, 'east', kind='kiosk',
           notes='The tunnel links both kiosks and the Department Store basement.'),
    ],
    'plazas': [{'name': 'Radio Tower pier plaza (twin fountains)', 'kind': 'plaza', **R(30, 138, 66, 74)},
               {'name': 'Radio Tower pier', 'kind': 'pier', **R(30, 92, 66, 46)}],
    'parks': [],
    'water': [{'name': 'Sea', **R(0, 0, 30, 320)}, {'name': 'Sea inlet north', **R(30, 0, 66, 92)},
              {'name': 'Sea inlet south', **R(30, 212, 66, 108)}],
    'entries': [ent('Route 35', 'N', 166, 185, [66, 51]),
                ent('Route 34', 'S', 166, 185, [71, 50], 'Atlas road arrives in tile column 50 (x 80-159); run the connector 10-20 blocks east along the edge.')],
    'zones': [zone(96, 10, 214, 130, {'office': 3, 'apartments': 2, 'galactic': 1}, [6, 12], 'core'),
              zone(96, 159, 165, 131, {'office': 2, 'apartments': 3}, [5, 11], 'mid')],
    'default_zone': {'weights': {'apartments': 3, 'lowrise': 2}, 'floors': [3, 8], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Slateport
CITIES.append({
    'city': 'Slateport', 'region': 'Hoenn', 'seed': 104,
    'game_version': 'Omega Ruby/Alpha Sapphire (labelled ORAS guide map); Ruby/Sapphire/Emerald have the same plan, with the Battle Tent (E) in place of the Contest Hall',
    'character': 'Low-rise port town on a peninsula: one N-S main street from Route 110 to the beach, an open-air market, '
                 'a harbour, a shipyard and a museum on its own islet. Not a skyline city; 2-5 storeys.',
    'atlas': {'region': 'hoenn', 'rows': [75, 77], 'cols': [53, 56],
              'tiles': [[75, 53], [75, 54], [75, 55], [75, 56], [76, 53], [76, 54], [76, 55], [76, 56], [77, 54], [77, 55]]},
    'size': [320, 240],
    'recommended_footprint': 'The game city is tall and narrow (N-S); the atlas footprint is wide (4 x 2 + 2). It works with the harbour on the east as the atlas has it.',
    'streets': [
        st('Main Street', 110, 0, 15, 222, 'avenue'),
        st('North Road', 10, 42, 230, 11),
        st('Harbour Road', 125, 110, 185, 11),
        st('Market Road', 10, 148, 100, 11),
        st('Beach Promenade', 80, 222, 160, 7, 'lane'),
    ],
    'blocks': [
        blk(10, 0, 100, 42, front='south', name='Contest row'),
        blk(125, 0, 115, 42, front='south', name='North row'),
        blk(10, 53, 100, 95, front='north', name='Market block'),
        blk(125, 53, 115, 57, front='west', name='Centre block'),
        blk(240, 0, 70, 110, front='south', name='Museum islet'),
        blk(125, 121, 115, 101, front='north', name='Shipyard block'),
        blk(240, 121, 70, 39, front='north', name='Harbour'),
        blk(80, 159, 30, 63, fill='plaza', name='Market south'),
    ],
    'specials': [
        sp('S1', 'Contest Hall', 'Contest Hall (RS/ORAS) / Battle Tent (E)', 'custom', 30, 4, 56, 36, 'south'),
        sp('S2', 'Name Rater', 'Name Rater', 'lowrise', 14, 58, 22, 22, 'north'),
        sp('S3', 'Pokemon Fan Club', 'Pokemon Fan Club', 'lowrise', 42, 58, 30, 24, 'north'),
        sp('S4', 'Slateport Market', 'Slateport Market (open-air stalls, TM shop)', 'custom', 10, 86, 100, 62, 'east', kind='market'),
        sp('S5', 'Pokemon Center', 'Pokemon Center', PC, 130, 60, 22, 23, 'west'),
        sp('S6', 'Poke Mart', 'Poke Mart', MART, 130, 86, 23, 22, 'west'),
        sp('S7', 'Oceanic Museum', 'Oceanic Museum', 'custom', 252, 40, 50, 48, 'south',
           notes='Stands on its own islet; a short bridge from Harbour Road.'),
        sp('S8', "Stern's Shipyard", "Stern's Shipyard", 'custom', 180, 160, 56, 44, 'north',
           notes='Slipway out of its east side into the south-east basin.'),
        sp('S9', 'Harbour terminal', 'Slateport Harbor (S.S. Tidal)', 'custom', 248, 124, 52, 32, 'north'),
        sp('S10', 'Ferry pier', 'Harbor pier', 'custom', 300, 130, 50, 10, 'east', kind='pier', offsite=True),
        sp('S11', 'Statue pier', 'Pier statue (lighthouse spot)', 'custom', 214, 206, 20, 16, 'south', kind='kiosk'),
    ],
    'plazas': [{'name': 'Market south stalls', 'kind': 'plaza', **R(80, 159, 30, 63)}],
    'parks': [{'name': 'Slateport Beach', 'kind': 'beach', **R(80, 229, 160, 11)}],
    'water': [{'name': 'Sea (south-west)', **R(0, 160, 80, 80)}, {'name': 'Sea basin (south-east)', **R(240, 160, 80, 80)}],
    'entries': [ent('Route 110', 'N', 110, 125, [74, 54]),
                ent('Route 109 (sea)', 'S', 80, 160, [78, 54], 'Beach; surf route.'),
                ent('Route 134 (sea)', 'E', 130, 140, [76, 57], 'From the harbour pier.')],
    'zones': [zone(125, 0, 115, 110, {'apartments': 2, 'lowrise': 3, 'office': 1}, [3, 6], 'mid')],
    'default_zone': {'weights': {'lowrise': 4, 'apartments': 1}, 'floors': [2, 4], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Lilycove
CITIES.append({
    'city': 'Lilycove', 'region': 'Hoenn', 'seed': 105,
    'game_version': 'Omega Ruby/Alpha Sapphire (labelled guide map), Emerald for the terraces',
    'character': 'Seaside resort on terraces: an upper terrace with the Museum and the big Department Store, a middle terrace '
                 'with the Pokemon Center, a lower one with the Contest Hall and Motel, a beach and rocky cove to the east. '
                 'Mid-rise, white and sea-blue.',
    'atlas': {'region': 'hoenn', 'rows': [39, 42], 'cols': [87, 90],
              'tiles': [[39, 87], [39, 88], [39, 89], [40, 87], [40, 88], [40, 89], [41, 87], [41, 88], [41, 89], [41, 90],
                        [42, 87], [42, 88], [42, 89], [42, 90]]},
    'size': [320, 320],
    'recommended_footprint': 'Fine as is. In the game the harbour is south-west and the sea south; the atlas puts the sea north and east, '
                             'so the harbour sits on the atlas port tile (41, 90) in the south-east.',
    'streets': [
        st('Terrace Road', 10, 60, 220, 11),
        st('Centre Lane', 130, 71, 11, 101),
        st('Lilycove Road', 0, 172, 300, 15, 'avenue'),
        st('Harbour Lane', 230, 187, 11, 60),
        st('Cliff Lane', 10, 250, 230, 7, 'lane'),
    ],
    'blocks': [
        blk(10, 0, 230, 60, front='south', name='Upper terrace'),
        blk(10, 71, 120, 101, front='south', name='Middle terrace west'),
        blk(141, 71, 39, 101, front='south', name='Middle terrace east'),
        blk(10, 187, 220, 63, front='north', name='Lower terrace'),
        blk(241, 187, 69, 60, front='west', name='Harbour'),
        blk(10, 257, 300, 53, front='north', name='South cliff houses'),
    ],
    'specials': [
        sp('S1', 'Lilycove Museum', 'Lilycove Museum', 'custom', 16, 10, 44, 40, 'south'),
        sp('S2', 'Lilycove Department Store', 'Lilycove Department Store (largest in Hoenn)', 'custom', 70, 4, 48, 52, 'south', height=56,
           notes='Kit E (department_store) in white / sea-blue, with the rooftop square.'),
        sp('S3', "Move Deleter's house", "Move Deleter's house", 'lowrise', 130, 24, 22, 22, 'south'),
        sp('S4', 'Pokemon Center', 'Pokemon Center', PC, 90, 140, 22, 23, 'south'),
        sp('S5', 'Trainer Fan Club', 'Pokemon Trainer Fan Club (RSE) / Contest Spectacular Fan Club (ORAS)', 'lowrise', 146, 140, 26, 24, 'south'),
        sp('S6', 'Contest Hall', 'Contest Hall', 'custom', 80, 192, 52, 40, 'north', height=24),
        sp('S7', 'Cove Lily Motel', 'Cove Lily Motel', 'lowrise', 150, 192, 36, 30, 'north'),
        sp('S8', 'Harbour terminal', 'Lilycove Harbor (S.S. Tidal)', 'custom', 250, 190, 56, 40, 'west'),
        sp('S9', 'Ferry pier', 'Harbor pier', 'custom', 306, 200, 50, 10, 'east', kind='pier', offsite=True),
    ],
    'plazas': [],
    'parks': [{'name': 'Lilycove Beach', 'kind': 'beach', **R(180, 80, 60, 92)}],
    'water': [{'name': 'Sea (north-east cove)', **R(240, 0, 80, 160)}],
    'entries': [ent('Route 121', 'W', 172, 187, [41, 86]),
                ent('Route 124 (sea)', 'E', 200, 210, [40, 91], 'From the harbour pier; Team Aqua/Magma hideout cave lies in the east cove.')],
    'zones': [zone(10, 0, 230, 172, {'apartments': 3, 'lowrise': 2}, [4, 9], 'mid')],
    'default_zone': {'weights': {'lowrise': 3, 'apartments': 2}, 'floors': [2, 6], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Mauville
CITIES.append({
    'city': 'Mauville', 'region': 'Hoenn', 'seed': 106,
    'game_version': 'Omega Ruby/Alpha Sapphire (the redeveloped covered city); Ruby/Sapphire/Emerald is a small open grid',
    'character': 'ORAS Mauville is one big three-floor complex around an open atrium with a Poke Ball floor and a statue: '
                 'Pokemon Center and Mart on the atrium, shops, TV Mauville, Food Court, Rydel\'s Cycles, Mauville Hills flats on 3F. '
                 'Routes 111 and 110 run straight through it.',
    'atlas': {'region': 'hoenn', 'rows': [50, 52], 'cols': [53, 55]},
    'size': [240, 240],
    'recommended_footprint': 'Keep 3 x 3 but add Mauville to BIG_CITIES (largest city in Hoenn in ORAS); the complex is one custom structure.',
    'streets': [
        st('Route 111-110 Avenue', 112, 0, 15, 240, 'avenue'),
        st('Gym Lane', 0, 37, 112, 7, 'lane'),
        st('Cross Street', 0, 180, 240, 11),
    ],
    'blocks': [
        blk(0, 0, 112, 37, fill='none', name='Gym corner'),
        blk(127, 0, 113, 44, fill='park', name='North green'),
        blk(192, 44, 48, 136, front='west', name='East strip'),
        blk(0, 191, 112, 49, front='north', name='South-west'),
        blk(127, 191, 113, 49, front='north', name='South-east'),
    ],
    'specials': [
        sp('S1', 'Mauville City complex', 'Mauville (ORAS covered city)', 'custom', 48, 44, 144, 128, 'south', height=30,
           notes='3 floors. Open atrium (92..148, 76..132) with the Poke Ball floor and Wattson statue; the avenue passes through '
                 'gates on its N and S faces. Inside: PC and Mart (atrium north side), Rydel\'s Cycles (east), closed Game Corner (SW), '
                 'TV Mauville, Food Court, Mauville Hills apartments (3F).'),
        sp('S2', 'Mauville Gym', "Wattson's Gym", 'cobbleverse:walter', 4, 0, 39, 35, 'south'),
        sp('S3', 'Pokemon Center (in complex)', 'Pokemon Center', PC, 96, 52, 22, 23, 'south', notes='Inside the complex, on the atrium.'),
        sp('S4', 'Poke Mart (in complex)', 'Poke Mart', MART, 122, 52, 23, 22, 'south', notes='Inside the complex, on the atrium.'),
    ],
    'plazas': [{'name': 'Mauville atrium (inside the complex)', 'kind': 'plaza', **R(92, 76, 56, 56)}],
    'parks': [{'name': 'North green', 'kind': 'park', **R(127, 0, 113, 44)}],
    'water': [],
    'entries': [ent('Route 111', 'N', 112, 127, [49, 54]), ent('Route 110', 'S', 112, 127, [53, 54]),
                ent('Route 117', 'W', 180, 191, [52, 52]), ent('Route 118', 'E', 180, 191, [52, 56])],
    'zones': [],
    'default_zone': {'weights': {'apartments': 3, 'lowrise': 2, 'office': 1}, 'floors': [3, 7], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Jubilife
CITIES.append({
    'city': 'Jubilife', 'region': 'Sinnoh', 'seed': 107,
    'game_version': 'Platinum (Diamond/Pearl the same; BDSP keeps the plan). Mirrored east-west so the N and S routes hit the atlas tiles.',
    'character': 'Sinnoh\'s modern city: grey paving, a wide N-S avenue, Jubilife TV as a white cube with dishes, the Global Trade '
                 'Station tower with fountains, round glass apartment towers and office blocks. Tallest skyline in Sinnoh.',
    'atlas': {'region': 'sinnoh', 'rows': [102, 105], 'cols': [32, 35]},
    'size': [320, 320],
    'mirrored': 'east-west (game east = Cobble Regions west)',
    'streets': [
        st('Jubilife Avenue', 50, 0, 19, 320, 'boulevard'),
        st('Upper Street', 0, 100, 320, 15, 'avenue'),
        st('Lower Street', 69, 200, 238, 11),
        st('East Ring', 296, 115, 11, 195),
        st('South Lane', 69, 296, 227, 7, 'lane'),
    ],
    'blocks': [
        blk(0, 0, 50, 100, front='east', name='Condominiums'),
        blk(69, 0, 251, 100, front='south', name='North strip'),
        blk(0, 115, 50, 205, front='east', name='Avenue west'),
        blk(69, 115, 227, 85, front='south', name='Central block'),
        blk(69, 211, 227, 85, name='South block'),
    ],
    'specials': [
        sp('S1', 'Jubilife TV', 'Jubilife TV', 'custom', 150, 22, 56, 64, 'south', height=40,
           notes='White cube, dishes on the roof, big screen on the front. Kit C (broadcast) is an option but the game building is squat.'),
        sp('S2', 'Poketch Company', 'Poketch Company HQ', 'custom', 250, 30, 44, 40, 'south', notes='Kit A (office) at 6-8 floors with a sign band.'),
        sp('S3', 'Jubilife Condominiums', 'Jubilife Condominiums', 'lowrise', 6, 20, 40, 60, 'east'),
        sp('S4', 'Poke Mart', 'Poke Mart', MART, 14, 120, 23, 22, 'east'),
        sp('S5', 'Pokemon Center', 'Pokemon Center', PC, 14, 160, 22, 23, 'east'),
        sp('S6', "Trainers' School", "Trainers' School", 'lowrise', 140, 166, 44, 30, 'south'),
        sp('S7', 'Global Trade Station', 'Global Trade Station (DPPt) / Global Wonder Station (BDSP)', 'custom', 224, 118, 50, 52, 'south', height=78,
           notes='Glass tower with a spire: kit C (broadcast) in white/teal glass is the right stand-in.'),
    ],
    'plazas': [{'name': 'Fountain square', 'kind': 'plaza', **R(75, 119, 56, 40)},
               {'name': 'GTS fountain plaza', 'kind': 'plaza', **R(210, 170, 86, 30)}],
    'parks': [],
    'water': [],
    'entries': [ent('Route 204', 'N', 50, 69, [101, 32]), ent('Route 202', 'S', 50, 69, [106, 32]),
                ent('Route 218', 'W', 100, 115, [103, 31]), ent('Route 203', 'E', 100, 115, [103, 36])],
    'zones': [zone(69, 115, 227, 181, {'office': 4, 'galactic': 1, 'apartments': 2}, [9, 14], 'core'),
              zone(69, 0, 251, 100, {'office': 2, 'apartments': 2}, [6, 10], 'mid')],
    'default_zone': {'weights': {'apartments': 3, 'office': 1}, 'floors': [6, 10], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Hearthome
CITIES.append({
    'city': 'Hearthome', 'region': 'Sinnoh', 'seed': 108,
    'game_version': 'Platinum (Diamond/Pearl the same plan; the Gym interior differs)',
    'character': 'Warm brick and timber town of 2-5 storeys: the domed Super Contest Hall on the north side, Amity Square park '
                 'behind it, a church (Foreign Building), and a big fountain plaza at the south gate. Friendly, low, lots of planters.',
    'atlas': {'region': 'sinnoh', 'rows': [92, 95], 'cols': [68, 71]},
    'size': [320, 320],
    'streets': [
        st('Contest Road', 0, 124, 320, 15, 'avenue'),
        st('Market Street', 10, 215, 300, 11),
        st('West Street', 105, 139, 11, 76), st('East Street', 205, 139, 11, 76),
        st('Plaza Avenue', 160, 300, 15, 20, 'avenue'),
    ],
    'blocks': [
        blk(10, 64, 116, 60, front='south', name='North-west'),
        blk(194, 64, 116, 60, front='south', name='North-east'),
        blk(10, 139, 95, 76, name='Church block'),
        blk(116, 139, 89, 76, name='Mart block'),
        blk(216, 139, 94, 76, name='Hotel block'),
        blk(10, 226, 80, 84, front='north', name='South-west'),
        blk(230, 226, 80, 84, front='north', name='South-east'),
    ],
    'specials': [
        sp('S1', 'Amity Square', 'Amity Square', 'custom', 40, 0, 240, 64, 'south', kind='park',
           notes='Walled park with gatehouses at its west and east ends, as in the game (NW and NE corner gates).'),
        sp('S2', 'Super Contest Hall', 'Pokemon Super Contest Hall', 'custom', 126, 68, 68, 56, 'south', height=30,
           notes='Grey dome on a round base.'),
        sp('S3', 'Pokemon Center', 'Pokemon Center', PC, 24, 92, 22, 23, 'south'),
        sp('S4', "Bebe's house", "Bebe's house", 'lowrise', 54, 92, 22, 22, 'south'),
        sp('S5', 'Hearthome Gym', "Fantina's Gym", 'cobbleverse:fannie', 250, 82, 41, 33, 'south'),
        sp('S6', 'Foreign Building', 'Foreign Building (church)', 'custom', 14, 160, 34, 50, 'south', height=28),
        sp('S7', 'Poke Mart', 'Poke Mart', MART, 122, 146, 23, 22, 'north'),
        sp('S8', 'Poffin House', 'Poffin House', 'lowrise', 150, 146, 24, 24, 'north'),
        sp('S9', 'Pokemon Fan Club', 'Pokemon Fan Club', 'lowrise', 222, 146, 26, 24, 'north'),
        sp('S10', 'Pokemon Hotel', 'Pokemon Hotel', 'lowrise', 254, 146, 40, 40, 'north', notes='Kit D (apartments) at 5-6 floors.'),
    ],
    'plazas': [{'name': 'Fountain plaza', 'kind': 'plaza', **R(90, 226, 140, 74)}],
    'parks': [],
    'water': [],
    'entries': [ent('Route 208', 'W', 124, 139, [93, 67]), ent('Route 209', 'E', 124, 139, [93, 72]),
                ent('Route 212', 'S', 160, 175, [96, 70])],
    'zones': [],
    'default_zone': {'weights': {'apartments': 3, 'lowrise': 3}, 'floors': [3, 6], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Veilstone
CITIES.append({
    'city': 'Veilstone', 'region': 'Sinnoh', 'seed': 109,
    'game_version': 'Platinum (Diamond/Pearl the same; BDSP swaps the Game Corner for a clothes shop)',
    'character': 'A city cut into a rocky basin, on stepped terraces with stairs. Team Galactic HQ on a raised plateau to the north, '
                 'grey warehouses beside it, the Department Store as the tallest civic building, meteorites in a rock garden on the east side.',
    'atlas': {'region': 'sinnoh', 'rows': [77, 80], 'cols': [97, 100]},
    'size': [320, 320],
    'streets': [
        st('Veilstone Avenue', 0, 92, 320, 11),
        st('Centre Street', 112, 103, 11, 207),
        st('Game Corner Road', 10, 180, 300, 11),
        st('South Road', 10, 280, 250, 11),
    ],
    'blocks': [
        blk(10, 0, 165, 92, front='south', name='Warehouse yard'),
        blk(10, 103, 102, 77, name='Gym block'),
        blk(123, 103, 187, 77, name='Department Store block'),
        blk(10, 191, 102, 89, name='South-west'),
        blk(123, 191, 187, 89, name='Game Corner block'),
    ],
    'specials': [
        sp('S1', 'Team Galactic HQ', 'Galactic Veilstone Building', 'cobbleverse:team_galactic_hq', 192, 6, 112, 80, 'south', height=53,
           notes='On a raised plateau (+6..8) with a stair to Veilstone Avenue; kit B (galactic) towers can flank it as annexes.'),
        sp('S2', 'Galactic Warehouse', 'Galactic Warehouse', 'custom', 16, 10, 80, 48, 'south'),
        sp('S3', 'Veilstone Gym', "Maylene's Gym", 'cobbleverse:marzia', 30, 144, 41, 33, 'south'),
        sp('S4', 'Veilstone Department Store', 'Veilstone Department Store', 'custom', 130, 110, 37, 40, 'north', height=48,
           notes='Kit E (department_store) at 6-8 floors with the two balloons on the roof.'),
        sp('S5', 'Pokemon Center', 'Pokemon Center', PC, 230, 110, 22, 23, 'north'),
        sp('S6', 'Game Corner', 'Veilstone Game Corner', 'custom', 140, 196, 48, 32, 'north'),
        sp('S7', 'Prize Exchange', 'Prize Exchange', 'lowrise', 196, 196, 22, 22, 'north'),
        sp('S8', "Massage Girl's house", "Massage Girl's house", 'lowrise', 76, 196, 22, 22, 'north'),
        sp('S9', 'Meteorite garden', 'Veilstone meteorites', 'custom', 250, 196, 60, 80, 'north', kind='park',
           notes='Four boulders in rough ground.'),
    ],
    'plazas': [], 'parks': [], 'water': [],
    'entries': [ent('Route 215', 'W', 92, 103, [78, 96]),
                ent('Route 214', 'E', 92, 103, [78, 101], 'The game exit is at the south-east; the atlas road leaves east and then turns south.')],
    'zones': [zone(10, 0, 165, 92, {'galactic': 2, 'office': 1}, [6, 9], 'core')],
    'default_zone': {'weights': {'apartments': 3, 'galactic': 1, 'lowrise': 2}, 'floors': [3, 8], 'tier': 'edge'},
})

# ------------------------------------------------------------------ Castelia
CITIES.append({
    'city': 'Castelia', 'region': 'Unova', 'seed': 110,
    'game_version': 'Black/White (official guide map), Black 2/White 2 additions noted. Turned 90 degrees anticlockwise so the piers '
                    'face the atlas sea on the east.',
    'character': 'Manhattan. Four streets fan out from the round Central Plaza to a wharf road that wraps the city, with five piers. '
                 'Densest and tallest city in the series: glass towers 13-14 floors (kit cap), Battle Company the tallest.',
    'atlas': {'region': 'unova', 'rows': [103, 106], 'cols': [78, 81]},
    'size': [320, 320],
    'rotated': '90 degrees anticlockwise (game south = Cobble Regions east). In the game the streets fan out; here they run parallel E-W.',
    'recommended_footprint': 'Keep 4 x 4 but make atlas column 82 open sea and let the piers reach 40-60 blocks past the edge.',
    'streets': [
        st('Route 4 Street', 60, 0, 15, 100, 'avenue'),
        st('North Wharf Road', 75, 8, 245, 15, 'avenue'),
        st('Plaza Avenue', 105, 23, 15, 275, 'avenue'),
        st('Oceanfront Road', 250, 23, 15, 275, 'avenue'),
        st('South Wharf Road', 0, 283, 265, 15, 'avenue'),
        st('Castelia Street', 120, 59, 130, 15, 'avenue'),
        st('Mode Street', 120, 146, 130, 11),
        st('Narrow Street', 120, 193, 130, 7, 'lane'),
        st('Gym Street', 120, 236, 130, 11),
    ],
    'blocks': [
        blk(0, 0, 60, 100, front='east', name='North-west'),
        blk(120, 23, 130, 36, front='south', name='Block A (Castelia St north)'),
        blk(120, 74, 130, 72, name='Block B'),
        blk(120, 157, 130, 36, front='north', name='Block C'),
        blk(120, 200, 130, 36, front='south', name='Block D (Narrow / Gym St)'),
        blk(120, 247, 130, 36, front='north', name='Block E (Gym St south)'),
        blk(0, 100, 40, 183, front='east', name='West of the plaza'),
        blk(265, 23, 35, 260, fill='plaza', name='Wharf'),
    ],
    'specials': [
        sp('S1', 'Central Plaza', 'Castelia Central Plaza', 'custom', 40, 100, 65, 100, 'east', kind='plaza',
           notes='Round fountain plaza where every street meets; vending machines.'),
        sp('S2', 'Pokemon Center', 'Pokemon Center', PC, 226, 30, 22, 23, 'south', notes='At the wharf end of Castelia Street.'),
        sp('S3', 'Game Freak HQ', 'Game Freak building (22F)', 'custom', 180, 23, 36, 36, 'south', height=80,
           notes='Kit A (office) at 14 floors.'),
        sp('S4', 'Studio Castelia', 'Studio Castelia', 'lowrise', 200, 110, 30, 36, 'south'),
        sp('S5', 'Casteliacone stand', 'Casteliacone', 'custom', 130, 160, 8, 8, 'north', kind='kiosk'),
        sp('S6', 'Battle Company', 'Battle Company (55F)', 'custom', 214, 157, 34, 36, 'east', height=80,
           notes='The tallest tower; kit A (office) at the cap, or a custom 120+ block tower if the height cap is lifted.'),
        sp('S7', 'Cafe Sonata', 'Cafe Sonata', 'lowrise', 200, 200, 24, 24, 'north'),
        sp('S8', 'Medal Office', 'Medal Office (B2W2)', 'custom', 150, 200, 36, 36, 'south', notes='Kit A (office).'),
        sp('S9', 'Castelia Gym', "Burgh's Gym (art gallery)", 'custom', 150, 247, 44, 36, 'north', notes='No Unova gyms in the pack.'),
        sp('S10', 'Passerby Analytics HQ', 'Passerby Analytics HQ', 'custom', 214, 247, 34, 36, 'north', notes='Kit A (office).'),
        sp('S11', 'Thumb Pier', 'Thumb Pier', 'custom', 300, 26, 60, 10, 'east', kind='pier', offsite=True),
        sp('S12', 'Cruise Dock', 'Cruise Dock', 'custom', 300, 56, 60, 22, 'east', kind='pier', offsite=True),
        sp('S13', 'Royal Unova', 'Royal Unova (cruise ship)', 'custom', 322, 80, 80, 18, 'east', kind='ship', offsite=True,
           notes='Moored along the Cruise Dock, outside the footprint.'),
        sp('S14', 'Prime Pier', 'Prime Pier (Plasma ship B/W)', 'custom', 300, 140, 60, 18, 'east', kind='pier', offsite=True),
        sp('S15', 'Unity Pier', 'Unity Pier (ferry to Unity Tower)', 'custom', 300, 188, 60, 16, 'east', kind='pier', offsite=True),
        sp('S16', 'Liberty Pier', 'Liberty Pier (ferry to Liberty Garden)', 'custom', 300, 232, 60, 16, 'east', kind='pier', offsite=True),
        sp('S17', 'Skyarrow Bridge gate', 'Castelia Gate / Skyarrow Bridge', 'custom', 292, 0, 28, 8, 'east', kind='gate'),
    ],
    'plazas': [],
    'parks': [],
    'water': [{'name': 'Harbour (sea wall at x = 300)', **R(300, 23, 20, 297)}],
    'entries': [ent('Route 4', 'N', 60, 75, [102, 78]),
                ent('Skyarrow Bridge', 'E', 8, 23, [103, 82], 'The bridge lands on the North Wharf Road.')],
    'zones': [zone(120, 23, 130, 260, {'office': 6, 'galactic': 1, 'apartments': 1}, [11, 14], 'core')],
    'default_zone': {'weights': {'office': 3, 'apartments': 2}, 'floors': [8, 12], 'tier': 'mid'},
})

# ------------------------------------------------------------------ Nimbasa
CITIES.append({
    'city': 'Nimbasa', 'region': 'Unova', 'seed': 111,
    'game_version': 'Black/White (gym in the amusement park); Black 2/White 2 moves the Gym and adds the Pokestar-side changes',
    'character': 'Entertainment city in two halves joined by a bridge: the west core with the Big Stadium, Small Court and the '
                 'Musical Theater along the top, Gear Station (Battle Subway) in the middle and canals with fountains; '
                 'the east amusement park with the Gym, the Ferris wheel and coasters.',
    'atlas': {'region': 'unova', 'rows': [75, 78], 'cols': [78, 81]},
    'size': [320, 320],
    'recommended_footprint': '5 x 3 tiles (400 x 240): the game city is twice as wide as it is tall. 4 x 4 works with the park taking the east 40%.',
    'streets': [
        st('Nimbasa Promenade', 0, 84, 320, 15, 'avenue'),
        st('Route 4 Avenue', 40, 99, 15, 221, 'avenue'),
        st('Core South Street', 55, 240, 125, 11),
        st('Route 15 path', 196, 30, 124, 9, 'lane'),
        st('Park Path', 190, 150, 130, 9, 'lane'),
    ],
    'blocks': [
        blk(0, 99, 40, 201, front='east', name='West strip'),
        blk(55, 99, 125, 141, front='west', name='Core'),
        blk(55, 251, 125, 69, front='north', name='South core'),
    ],
    'specials': [
        sp('S1', 'Big Stadium', 'Big Stadium', 'custom', 8, 6, 64, 74, 'south', height=30),
        sp('S2', 'Small Court', 'Small Court', 'custom', 76, 14, 52, 62, 'south', height=24),
        sp('S3', 'Musical Theater', 'Pokemon Musical Theater', 'custom', 134, 8, 60, 72, 'south', height=36),
        sp('S4', 'Gear Station', 'Gear Station (Battle Subway hub)', 'custom', 70, 110, 64, 56, 'south', height=24,
           notes='Platforms below ground; the subway line can stand in for the Anville Town link.'),
        sp('S5', 'Pokemon Center', 'Pokemon Center', PC, 60, 200, 22, 23, 'west'),
        sp('S6', 'Battle Institute', 'Battle Institute (B2W2)', 'lowrise', 90, 200, 30, 30, 'south'),
        sp('S7', 'Nimbasa Gym', "Elesa's Gym (roller coasters)", 'custom', 200, 104, 44, 44, 'south', notes='No Unova gyms in the pack.'),
        sp('S8', 'Ferris Wheel', 'Rondez-View Ferris Wheel', 'custom', 262, 104, 44, 44, 'south', height=48),
        sp('S9', 'Coaster loop', 'Amusement park coasters', 'custom', 200, 170, 110, 60, 'north', kind='park'),
        sp('S10', 'Amusement park', 'Nimbasa amusement park', 'custom', 190, 99, 130, 221, 'west', kind='park',
           notes='Lawns, tree rows, food stands; the Gym, wheel and coasters stand inside it.'),
    ],
    'plazas': [{'name': 'Gear Station plaza', 'kind': 'plaza', **R(70, 166, 64, 40)},
               {'name': 'Stadium forecourt', 'kind': 'plaza', **R(0, 0, 196, 84)}],
    'parks': [],
    'water': [{'name': 'Canal between core and park (bridged by the promenade)', **R(180, 99, 10, 221)}],
    'entries': [ent('Route 5', 'W', 84, 99, [76, 77]), ent('Route 4', 'S', 40, 55, [79, 78]),
                ent('Route 16', 'E', 150, 159, [76, 82]), ent('Route 15 / Marvelous Bridge', 'E', 30, 39, [75, 82])],
    'zones': [],
    'default_zone': {'weights': {'apartments': 3, 'office': 2}, 'floors': [5, 10], 'tier': 'mid'},
})

# ------------------------------------------------------------------ Opelucid
CITIES.append({
    'city': 'Opelucid', 'region': 'Unova', 'seed': 112,
    'game_version': 'Black (futuristic glass city); White is a traditional old town with the same street plan',
    'character': 'Low and orderly: a grid of glass cubes and capsule halls with cyan trim (Black), or tiled-roof houses (White). '
                 '4-8 storeys, nothing tall. Dragon-headed Gym in the north-west.',
    'atlas': {'region': 'unova', 'rows': [40, 43], 'cols': [78, 81]},
    'size': [320, 320],
    'streets': [
        st('Main Road', 0, 140, 320, 15, 'avenue'),
        st('North Gate Street', 230, 0, 15, 140, 'avenue'),
        st('Inner Street', 40, 44, 190, 11),
        st('Centre Street', 120, 55, 11, 85),
        st('South Street', 10, 240, 300, 11),
        st('South Cross', 155, 155, 11, 85),
    ],
    'blocks': [
        blk(10, 0, 220, 44, front='south', name='Gym row'),
        blk(245, 0, 75, 140, front='west', name='North-east'),
        blk(10, 55, 110, 85, front='north', name='West-centre'),
        blk(131, 55, 99, 85, front='south', name='Centre'),
        blk(10, 155, 145, 85, name='South-west'),
        blk(166, 155, 144, 85, name='South-east'),
        blk(10, 251, 300, 59, front='north', name='South row'),
    ],
    'specials': [
        sp('S1', 'Opelucid Gym', "Drayden's / Iris's Gym", 'custom', 64, 4, 48, 38, 'south', height=30,
           notes='Dragon heads on the facade; no Unova gyms in the pack.'),
        sp('S2', "Drayden's house", "Drayden's house (city centre)", 'custom', 140, 100, 30, 36, 'south'),
        sp('S3', 'Pokemon Center', 'Pokemon Center', PC, 200, 112, 22, 23, 'south'),
        sp('S4', 'Battle House', 'Battle House', 'lowrise', 196, 6, 30, 30, 'east'),
        sp('S5', 'North gate', 'Opelucid Gate (Route 10 / sealed in B2W2)', 'custom', 230, 0, 15, 8, 'north', kind='gate',
           notes='No atlas road to the north; build the gate shut.'),
    ],
    'plazas': [], 'parks': [], 'water': [],
    'entries': [ent('Route 9', 'W', 140, 155, [41, 77]), ent('Route 11', 'E', 140, 155, [41, 82])],
    'zones': [],
    'default_zone': {'weights': {'office': 3, 'apartments': 2, 'lowrise': 1}, 'floors': [4, 8], 'tier': 'mid'},
})

# ------------------------------------------------------------------ Rustboro (extra)
CITIES.append({
    'city': 'Rustboro', 'region': 'Hoenn', 'seed': 113,
    'game_version': 'Omega Ruby/Alpha Sapphire (labelled guide map); RSE the same',
    'character': 'Stone-paved city of business: Devon Corporation\'s tall HQ at the head of the main street, a sea inlet to the '
                 'north-west, the Gym and Trainers\' School on the east side, a fountain square. Mid-rise, 4-9 storeys.',
    'atlas': {'region': 'hoenn', 'rows': [47, 49], 'cols': [17, 19]},
    'size': [240, 240],
    'recommended_footprint': 'Keep 3 x 3; consider adding Rustboro to BIG_CITIES (Devon tower + offices).',
    'streets': [
        st('Rustboro Main Street', 112, 84, 15, 156, 'avenue'),
        st('North Lane', 150, 0, 11, 84),
        st('Devon Avenue', 24, 84, 216, 11),
        st('South Street', 30, 165, 180, 11),
    ],
    'blocks': [
        blk(24, 0, 88, 84, front='east', name='North-west'),
        blk(161, 0, 79, 84, front='south', name='Gym block'),
        blk(24, 95, 88, 70, front='north', name='PC block'),
        blk(127, 95, 113, 70, front='north', name='School block'),
        blk(30, 176, 82, 64, front='north', name='South-west'),
        blk(127, 176, 113, 64, front='north', name='South-east'),
    ],
    'specials': [
        sp('S1', 'Devon Corporation', 'Devon Corporation HQ', 'custom', 92, 6, 56, 48, 'south', height=70,
           notes='Kit B (galactic stepped HQ) in stone/tan is the proposal\'s stand-in.'),
        sp('S2', 'Rustboro Gym', "Roxanne's Gym", 'cobbleverse:petra', 176, 44, 39, 35, 'south'),
        sp('S3', "Trainers' School", "Pokemon Trainers' School", 'lowrise', 180, 100, 40, 30, 'north'),
        sp('S4', 'Pokemon Center', 'Pokemon Center', PC, 84, 100, 22, 23, 'east'),
        sp('S5', "Cutter's house", "Cutter's house", 'lowrise', 40, 100, 22, 22, 'north'),
        sp('S6', 'Poke Mart', 'Poke Mart', MART, 130, 180, 23, 22, 'west'),
    ],
    'plazas': [{'name': 'Devon forecourt', 'kind': 'plaza', **R(92, 54, 56, 30)}],
    'parks': [{'name': 'Fountain square', 'kind': 'park', **R(176, 182, 50, 50)}],
    'water': [{'name': 'Sea inlet (north-west)', **R(0, 0, 24, 150)}],
    'entries': [ent('Route 115', 'N', 150, 161, [46, 18], 'Passes east of Devon; the game exit is beside the HQ.'), ent('Route 104', 'S', 112, 127, [50, 18]),
                ent('Route 116 / Rusturf Tunnel', 'E', 84, 95, [48, 20])],
    'zones': [],
    'default_zone': {'weights': {'office': 2, 'apartments': 3, 'lowrise': 1}, 'floors': [4, 9], 'tier': 'mid'},
})


# =================================================================== generation
def footprint_tiles(c):
    a = c['atlas']
    if 'tiles' in a:
        return [tuple(t) for t in a['tiles']]
    return [(r, col) for r in range(a['rows'][0], a['rows'][1] + 1) for col in range(a['cols'][0], a['cols'][1] + 1)]


def tile_rects(c):
    a = c['atlas']
    return [R((col - a['cols'][0]) * TILE, (r - a['rows'][0]) * TILE, TILE, TILE) for r, col in footprint_tiles(c)]


def in_footprint(rect, tiles):
    """Every corner cell of rect lies in some tile."""
    pts = [(rect['x'], rect['z']), (rect['x'] + rect['w'] - 1, rect['z']), (rect['x'], rect['z'] + rect['d'] - 1),
           (rect['x'] + rect['w'] - 1, rect['z'] + rect['d'] - 1)]
    return all(any(t['x'] <= px < t['x'] + TILE and t['z'] <= pz < t['z'] + TILE for t in tiles) for px, pz in pts)


def lots_for_block(b):
    out = []
    x, z, w, d, f = b['x'], b['z'], b['w'], b['d'], b['front']
    if f in ('NS', 'north', 'south'):
        rows = []
        if f == 'NS' and d >= 2 * LOT:
            rows = [(z, 'north'), (z + d - LOT, 'south')]
        elif d >= LOT:
            face = 'north' if f in ('NS', 'north') else 'south'
            rows = [(z if face == 'north' else z + d - LOT, face)]
        n = w // LOT
        gap = (w - n * LOT) // 2
        for rz, face in rows:
            for i in range(n):
                out.append({'x': x + gap + i * LOT, 'z': rz, 'w': LOT, 'd': LOT, 'faces': face})
    else:   # 'EW', 'east', 'west'
        cols = []
        if f == 'EW' and w >= 2 * LOT:
            cols = [(x, 'west'), (x + w - LOT, 'east')]
        elif w >= LOT:
            face = 'west' if f in ('EW', 'west') else 'east'
            cols = [(x if face == 'west' else x + w - LOT, face)]
        elif w >= 24:   # narrow strip: one 24-36 wide lot column
            face = 'west' if f in ('EW', 'west') else 'east'
            cols = [(x, face)]
        n = d // LOT
        gap = (d - n * LOT) // 2
        for cx, face in cols:
            for i in range(n):
                out.append({'x': cx, 'z': z + gap + i * LOT, 'w': min(LOT, w), 'd': LOT, 'faces': face})
    return out


def zone_of(c, lot):
    cx, cz = lot['x'] + lot['w'] / 2, lot['z'] + lot['d'] / 2
    for zn in c['zones']:
        if zn['x'] <= cx < zn['x'] + zn['w'] and zn['z'] <= cz < zn['z'] + zn['d']:
            return zn
    return c['default_zone']


def build(c):
    rng = random.Random(f"{c['city']}/{c['seed']}")
    style = STYLE[c['city']]
    tiles = tile_rects(c)
    W, D = c['size']
    warnings = []
    reserved = [s for s in c['specials'] if s['kind'] not in ('overhead',)] + c['plazas'] + c['parks'] + \
               [dict(w_, kind='water') for w_ in c['water']]
    buildings, n = [], 0
    for bi, b in enumerate(c['blocks']):
        if b['fill'] != 'auto':
            continue
        prev = None
        for lot in lots_for_block(b):
            if any(overlap(lot, r) for r in reserved) or not in_footprint(lot, tiles):
                continue
            if any(overlap(lot, s) for s in c['streets']):
                warnings.append(f"lot at {lot['x']},{lot['z']} overlaps a street")
                continue
            zn = zone_of(c, lot)
            names, wts = zip(*zn['weights'].items())
            base = rng.choices(names, wts)[0]
            if base == prev and len(names) > 1:
                base = rng.choices(names, wts)[0]
            prev = base
            fl = zn['floors']
            want = rng.randint(*fl) if base != 'lowrise' else rng.randint(2, 4)
            kb = KIT_KEY[base]
            lo, hi = KIT_FLOORS[kb]
            floors = max(lo, min(hi, want))
            kit = style['kit'].get(kb) or style['kit'].get('apartments')
            variant = {'base': kb, 'glass': rng.choice(kit['glass']), 'cladding': rng.choice(kit['cladding']),
                       'accent': rng.choice(kit['accent']), 'roof': rng.choice(kit['roofs']), 'floors': floors}
            n += 1
            bld = {
                'id': f'b{n:02d}', 'base': base, 'template': KIT[base], 'tier': zn['tier'],
                'seed': rng.randrange(1_000_000), 'floors': floors, 'variant': variant,
                'lot': {'x': lot['x'], 'z': lot['z'], 'w': lot['w'], 'd': lot['d'], 'block': bi},
                'rotation': ROT[lot['faces']], 'faces': lot['faces'],
            }
            if want < lo:
                bld['wanted_floors'] = want
                bld['needs'] = 'village house from the town pool' if base == 'lowrise' else f'short variant (kit minimum is {lo})'
            buildings.append(bld)
    # checks
    for s in c['specials']:
        if s.get('offsite') or s['kind'] == 'overhead':
            continue
        if not in_footprint(s, tiles):
            warnings.append(f"special {s['id']} {s['name']} leaves the footprint")
        for t in c['specials']:
            if t is not s and t['kind'] not in ('overhead', 'park', 'plaza') and s['kind'] not in ('park', 'plaza') \
                    and not t.get('offsite') and overlap(s, t) and s['id'] < t['id']:
                if not (s['id'] == 'S1' and c['city'] == 'Mauville'):
                    warnings.append(f"specials {s['id']} and {t['id']} overlap")
        for st_ in c['streets']:
            if s['kind'] in ('building', 'kiosk') and overlap(s, st_) and c['city'] != 'Mauville':
                warnings.append(f"special {s['id']} {s['name']} overlaps street {st_['name']}")
    for st_ in c['streets']:
        if st_['x'] < 0 or st_['z'] < 0 or st_['x'] + st_['w'] > W or st_['z'] + st_['d'] > D:
            warnings.append(f"street {st_['name']} leaves the bounding box")
    counts = {}
    for b in buildings:
        counts[b['base']] = counts.get(b['base'], 0) + 1
    a = c['atlas']
    layout = {
        'city': c['city'], 'region': c['region'], 'game_version': c['game_version'], 'character': c['character'],
        'city_seed': c['seed'],
        'footprint': {'atlas_region': a['region'], 'tile_rows': a['rows'], 'tile_cols': a['cols'],
                      'tiles': [list(t) for t in footprint_tiles(c)], 'tile_blocks': TILE,
                      'origin': 'north-west corner of tile (row %d, col %d)' % (a['rows'][0], a['cols'][0]),
                      'size': [W, 80, D]},
        'street_level_y': 1,
        'conventions': {'axes': 'x east, z south, from the footprint origin',
                        'rotation': 'clockwise degrees; template front is north at 0 (faces north 0, east 90, south 180, west 270)',
                        'lot': f'{LOT} x {LOT}; centre the variant in the lot with its front flush to the street side',
                        'street_widths': STREET_KIND},
        'grid': {'lot': LOT, 'sidewalk': 2, 'road': {'boulevard': 15, 'avenue': 11, 'street': 7, 'lane': 3}},
        'streets': c['streets'], 'entries': c['entries'], 'blocks': c['blocks'],
        'special': c['specials'], 'buildings': buildings, 'parks': c['parks'], 'plazas': c['plazas'], 'water': c['water'],
        'counts': counts,
        'style': {'mood': style['mood'], 'architecture': style['architecture'], 'heights': style['heights'],
                  'palette': style['palette'], 'street': style['street'], 'signature': style['signature'],
                  'kit': style['kit'], 'missing': style['missing']},
    }
    for k in ('mirrored', 'rotated', 'recommended_footprint'):
        if k in c:
            layout[k] = c[k]
    if 'recommended_footprint' not in c:
        layout['recommended_footprint'] = 'current footprint fits'
    return layout, warnings


# ------------------------------------------------------------------ ASCII
CH = {'office': 'o', 'galactic': 'g', 'apartments': 'a', 'department_store': 'd', 'lowrise': 'h', 'broadcast': 'b'}


def ascii_plan(layout, cw=8, ch=16):
    W, _, D = layout['footprint']['size']
    cols, rows = W // cw, D // ch
    tiles = [R((t[1] - layout['footprint']['tile_cols'][0]) * TILE, (t[0] - layout['footprint']['tile_rows'][0]) * TILE, TILE, TILE)
             for t in layout['footprint']['tiles']]
    sid = {s['id']: (s['id'][1:] if len(s['id']) == 2 else chr(ord('A') + int(s['id'][1:]) - 10)) for s in layout['special']}
    grid = []
    for r in range(rows):
        line = ''
        for col in range(cols):
            cell = R(col * cw, r * ch, cw, ch)

            def cov(rect):
                ox = max(0, min(cell['x'] + cw, rect['x'] + rect['w']) - max(cell['x'], rect['x']))
                oz = max(0, min(cell['z'] + ch, rect['z'] + rect['d']) - max(cell['z'], rect['z']))
                return ox * oz / (cw * ch)
            c = ' '
            if not in_footprint(cell, tiles):
                c = '~'
            else:
                best = None
                for s in layout['special']:
                    if s['kind'] in ('building', 'kiosk', 'gate') and cov(s) >= 0.3:
                        best = sid[s['id']]
                        break
                if best:
                    c = best
                elif any(cov(w_) >= 0.5 for w_ in layout['water']):
                    c = '~'
                elif any(cov(s) >= 0.3 for s in layout['streets']):
                    c = '='
                else:
                    for b in layout['buildings']:
                        if cov(b['lot']) >= 0.4:
                            c = CH[b['base']]
                            break
                    else:
                        if any(cov(s) >= 0.4 for s in layout['special'] if s['kind'] in ('pier',)):
                            c = '#'
                        elif any(cov(p) >= 0.4 for p in layout['plazas']) or any(
                                cov(s) >= 0.4 for s in layout['special'] if s['kind'] in ('plaza', 'market')):
                            c = ':'
                        elif any(cov(p) >= 0.4 for p in layout['parks']) or any(
                                cov(s) >= 0.4 for s in layout['special'] if s['kind'] == 'park'):
                            c = '"'
                        else:
                            c = '.'
            line += c
        grid.append(line)
    # entries on a frame
    top = [' '] * cols
    bot = [' '] * cols
    left = [' '] * rows
    right = [' '] * rows
    for e in layout['entries']:
        if e['side'] in 'NS':
            i = min(cols - 1, ((e['from'] + e['to']) // 2) // cw)
            (top if e['side'] == 'N' else bot)[i] = 'v' if e['side'] == 'N' else '^'
        else:
            i = min(rows - 1, ((e['from'] + e['to']) // 2) // ch)
            (left if e['side'] == 'W' else right)[i] = '>' if e['side'] == 'W' else '<'
    out = [' ' + ''.join(top) + ' ']
    for r in range(rows):
        out.append(left[r] + grid[r] + right[r])
    out.append(' ' + ''.join(bot) + ' ')
    legend = ', '.join(f"{sid[s['id']]} {s['name']}" for s in layout['special'] if s['kind'] in ('building', 'kiosk', 'gate'))
    return '\n'.join(out), legend


# ------------------------------------------------------------------ PNG
COL = {'ground': (150, 190, 120), 'street': (120, 120, 124), 'block': (222, 216, 200), 'water': (74, 144, 217),
       'park': (92, 160, 84), 'plaza': (236, 222, 176), 'beach': (238, 214, 150), 'pier': (160, 130, 100),
       'office': (111, 168, 220), 'galactic': (61, 90, 158), 'apartments': (230, 185, 138), 'department_store': (168, 68, 60),
       'lowrise': (201, 162, 107), 'broadcast': (240, 140, 40), 'special': (214, 40, 40), 'offmap': (40, 70, 120)}


def png_plan(layout, path, scale=2):
    try:
        from PIL import Image, ImageDraw, ImageFont
    except ImportError:
        return False
    W, _, D = layout['footprint']['size']
    pad = 50
    panel = 300
    ext = max([W] + [s['x'] + s['w'] for s in layout['special']])
    img = Image.new('RGB', (ext * scale + 2 * pad + panel, max(D * scale + 2 * pad, 420)), (245, 245, 240))
    dr = ImageDraw.Draw(img)
    try:
        font = ImageFont.load_default(size=12)
        big = ImageFont.load_default(size=16)
    except TypeError:
        font = big = ImageFont.load_default()

    def rect(r, fill, outline=None, width=1):
        x0, z0 = pad + r['x'] * scale, pad + r['z'] * scale
        dr.rectangle([x0, z0, x0 + r['w'] * scale - 1, z0 + r['d'] * scale - 1], fill=fill, outline=outline, width=width)

    rect(R(0, 0, W, D), COL['offmap'])
    for t in layout['footprint']['tiles']:
        rect(R((t[1] - layout['footprint']['tile_cols'][0]) * TILE, (t[0] - layout['footprint']['tile_rows'][0]) * TILE, TILE, TILE),
             COL['ground'])
    for b in layout['blocks']:
        rect(b, COL['block'])
    for p in layout['parks']:
        rect(p, COL.get(p['kind'], COL['park']))
    for p in layout['plazas']:
        rect(p, COL.get(p['kind'], COL['plaza']))
    for s in layout['special']:
        if s['kind'] in ('park',):
            rect(s, COL['park'], outline=COL['special'])
        elif s['kind'] in ('plaza', 'market'):
            rect(s, COL['plaza'], outline=COL['special'])
    for w_ in layout['water']:
        rect(w_, COL['water'])
    for s in layout['streets']:
        rect(s, COL['street'])
    for b in layout['buildings']:
        rect(b['lot'], COL[b['base']], outline=(60, 60, 60))
        # front tick
        l = b['lot']
        fx = {'north': (l['x'] + l['w'] / 2, l['z'] + 2), 'south': (l['x'] + l['w'] / 2, l['z'] + l['d'] - 2),
              'east': (l['x'] + l['w'] - 2, l['z'] + l['d'] / 2), 'west': (l['x'] + 2, l['z'] + l['d'] / 2)}[b['faces']]
        dr.ellipse([pad + fx[0] * scale - 2, pad + fx[1] * scale - 2, pad + fx[0] * scale + 2, pad + fx[1] * scale + 2], fill=(255, 255, 255))
    for s in layout['special']:
        if s['kind'] in ('building', 'kiosk', 'gate', 'pier', 'ship', 'overhead'):
            fill = COL['pier'] if s['kind'] in ('pier', 'ship') else (250, 170, 170) if s['kind'] != 'overhead' else None
            x0, z0 = pad + s['x'] * scale, pad + s['z'] * scale
            dr.rectangle([x0, z0, x0 + s['w'] * scale - 1, z0 + s['d'] * scale - 1], fill=fill, outline=COL['special'], width=2)
            dr.text((x0 + 3, z0 + 2), s['id'], fill=(120, 0, 0), font=font)
    for e in layout['entries']:
        m = (e['from'] + e['to']) / 2 * scale
        if e['side'] == 'N':
            p = [(pad + m, pad - 4), (pad + m - 8, pad - 22), (pad + m + 8, pad - 22)]; tp = (pad + m + 10, pad - 30)
        elif e['side'] == 'S':
            p = [(pad + m, pad + D * scale + 4), (pad + m - 8, pad + D * scale + 22), (pad + m + 8, pad + D * scale + 22)]
            tp = (pad + m + 10, pad + D * scale + 10)
        elif e['side'] == 'W':
            p = [(pad - 4, pad + m), (pad - 22, pad + m - 8), (pad - 22, pad + m + 8)]; tp = (2, pad + m + 10)
        else:
            p = [(pad + W * scale + 4, pad + m), (pad + W * scale + 22, pad + m - 8), (pad + W * scale + 22, pad + m + 8)]
            tp = (pad + W * scale + 4, pad + m + 10)
        dr.polygon(p, fill=(200, 0, 160))
        dr.text(tp, e['route'][:22], fill=(150, 0, 120), font=font)
    # panel
    px = ext * scale + 2 * pad + 10
    dr.text((px, 10), f"{layout['city']} ({layout['region']})", fill=(0, 0, 0), font=big)
    dr.text((px, 32), f"{W} x {D} blocks, 1 px = {1 / scale:g} block", fill=(60, 60, 60), font=font)
    y = 54
    for s in layout['special']:
        dr.text((px, y), f"{s['id']} {s['name'][:34]}", fill=(120, 0, 0), font=font)
        y += 15
    y += 8
    for k in ('office', 'galactic', 'apartments', 'department_store', 'lowrise', 'park', 'plaza', 'water', 'street'):
        dr.rectangle([px, y, px + 12, y + 10], fill=COL[k])
        dr.text((px + 18, y - 2), k, fill=(0, 0, 0), font=font)
        y += 15
    img.save(path)
    return True


def check_knobs(layout):
    vs = json.load(open(os.path.join(OUT, '..', 'skyscrapers', 'variant_settings.json'), encoding='utf-8'))
    bad = []
    for kb, k in layout['style']['kit'].items():
        if kb == 'scheme':
            continue
        pal = vs['palettes'][kb]
        for knob in ('glass', 'cladding', 'accent'):
            bad += [f'{kb}.{knob}={v}' for v in k[knob] if v not in pal[knob]]
        bad += [f'{kb}.roof={v}' for v in k['roofs'] if v not in vs['roofs'][kb]]
    return bad


# ------------------------------------------------------------------ doc
NOTES = {
    'Saffron': ['Ring road inside a 10-block forest belt; 3 x 3 blocks; Silph Co. alone in the centre block with a forecourt.',
                'Gates: N and S sit one street west/east of centre, as in HGSS; W and E on the north cross street.',
                'Footprint matches the game well (square, walled).'],
    'Celadon': ['One long avenue (Route 7 in the east) with the big buildings on its north side; Route 16 leaves west on a lower road.',
                'Game Corner in the middle facing a forecourt, the pond south-west of it, the Gym in the south-west, the Hotel south-east.',
                'The game city is about 3:2 wide. The south quarter of the square footprint is given over to gardens.'],
    'Goldenrod': ['Cross plan: a 19-wide N-S avenue and an E-W avenue from the Radio Tower pier.',
                  'The west fifth of the footprint is sea and inlets so the Radio Tower stands on a pier as in HGSS.',
                  'Route 34 arrives one tile west of the avenue in the atlas; the connector needs a short jog.'],
    'Slateport': ['Main Street runs from Route 110 to the beach; market on the west, harbour, museum islet and shipyard on the east.',
                  'The two missing south tiles of the footprint are sea; the beach faces Route 109.',
                  'Game Slateport is tall and narrow; here it is squeezed into a wide footprint, which still reads right because the harbour is east in both.'],
    'Lilycove': ['Three terraces: upper (Museum, Department Store), middle (PC, Fan Club, beach to the east), lower (Contest Hall, Motel, harbour).',
                 'Game: sea to the south and east, harbour south-west. Atlas: sea north and east, port tile south-east. The harbour follows the atlas.'],
    'Mauville': ['ORAS plan: one custom complex in the middle with the avenue passing through its atrium; Gym outside in the north-west.',
                 'Not in BIG_CITIES today (3 x 3, default_mid village). ORAS makes it the biggest city in Hoenn.'],
    'Jubilife': ['Mirrored east-west: the avenue and the N/S gates sit in the west third because the atlas routes 204 and 202 meet the west column.',
                 'Jubilife TV and Poketch Co. on the north strip, GTS tower with fountains in the centre-east, PC and Mart on the avenue.'],
    'Hearthome': ['Amity Square fills the north band, the Contest Hall in front of it, a cross street with W/E gates, the fountain plaza at the south gate.',
                  'In the game the W/E gates are near the south corners; the atlas puts both routes on the second tile row.'],
    'Veilstone': ['Galactic HQ (112 x 80 template) on a plateau in the north-east, warehouses north-west, then two terraces of blocks.',
                  'The game\'s south exit (Route 214) is on the east edge in the atlas. The game has sea north of the HQ; the atlas has taiga.'],
    'Castelia': ['Turned 90 degrees anticlockwise: the plaza is west, the four streets run east to the wharf road, the five piers point east.',
                 'Atlas Route 4 leaves from the north-west corner tile, which suits the turned plan. The Skyarrow Bridge lands in the north-east.',
                 'The game\'s streets fan out from a round plaza; the kit has 90-degree rotations only, so they are parallel here.'],
    'Nimbasa': ['West core (sports row, Gear Station, PC) and east amusement park (Gym, Ferris wheel, coasters), split by a canal.',
                'Game proportions are 2:1; recommended 5 x 3 tiles.'],
    'Opelucid': ['Main road kept on the atlas row (second tile row), so the city sits mostly north of it as in the game.',
                 'North gate (Route 10) built shut: there is no atlas road and B2W2 seals it.'],
    'Rustboro': ['Extra city. Devon HQ at the head of the main street with a forecourt; sea inlet north-west; Gym and school east.'],
}


def md_table(rows, head):
    out = ['| ' + ' | '.join(head) + ' |', '|' + '---|' * len(head)]
    out += ['| ' + ' | '.join(str(c) for c in r) + ' |' for r in rows]
    return '\n'.join(out)


def write_doc(items):
    L = []
    L.append('# Big-city layouts and style guides\n')
    L.append('Status: research prototype (Nov 2026). Nothing is wired into world generation. Generated by '
             '`prototypes/city-layouts/gen_city_layouts.py` (layout specs) and `city_styles.py` (style guides); '
             'edit those and re-run `python gen_city_layouts.py`.\n')
    L.append('For each big city this gives the game layout, translated to its Cobble Regions footprint, as a JSON in the style of '
             '`prototypes/skyscrapers/city_demo_layout.json` (`prototypes/city-layouts/<city>.json`), a plan PNG, an ASCII plan, '
             'and a style guide. The kit designs are the five in `docs/research/skyscrapers-proposal.md`.\n')
    L.append('## Conventions\n')
    L.append('- **Coordinates:** x east, z south, in blocks from the north-west corner of the footprint (the corner of tile '
             '`[tile_rows[0], tile_cols[0]]`). 1 tile = 80 blocks. Street level is y = 1 over a base layer at y = 0, as in the demo city.\n'
             '- **Rotation:** clockwise; the kit template front is north at 0. Faces north 0, east 90, south 180, west 270.\n'
             '- **Streets:** each is a rectangle including its sidewalks: boulevard 19 (road 15), avenue 15 (road 11), street 11 (road 7, the demo city\'s width), lane 7 (pedestrian).\n'
             '- **Lots:** 36 x 36, front flush to the street side. `buildings[]` lists every kit lot with its base design, '
             'the variant knobs drawn from the city\'s style (`variant`), floors clamped to the kit range, rotation and facing. '
             '`needs` marks lots that want something the kit cannot do yet (short buildings, village houses).\n'
             '- **special[]:** `structure` is a pack structure id when one exists (`cobbleverse:*`, `cobbleregions:pokecenter`, `cobbleregions:pokemart`), '
             '`lowrise` for a small house from the town pool, or `custom`. `template` names a CCS template that can stand in. '
             '`offsite: true` marks piers and ships that reach past the footprint.\n'
             '- **style:** the palette and kit mapping, machine-readable (see each guide below).\n'
             '- **ASCII plans:** one character = 8 blocks across x 16 blocks down. `=` street, `~` water or off-footprint, '
             '`:` plaza, `"` park, `#` pier, `.` open ground, lots `o` office, `g` galactic, `a` apartments, `d` department store, '
             '`h` low-rise; digits and capitals are specials (key below each plan). `v ^ > <` are route entries.\n')
    L.append('## Overview\n')
    rows = []
    for lay, _, _ in items:
        fp = lay['footprint']
        nt = len(fp['tiles'])
        rows.append([lay['city'], lay['region'], lay['game_version'].split(' (')[0].split(';')[0],
                     f"{nt} tiles, {fp['size'][0]} x {fp['size'][2]}",
                     len(lay['special']), len(lay['buildings']),
                     lay.get('recommended_footprint', 'fits').split('. ')[0][:90]])
    L.append(md_table(rows, ['City', 'Region', 'Game version followed', 'Cobble Regions footprint', 'Specials', 'Kit lots', 'Footprint advice']))
    L.append('\nSources: town maps on Bulbapedia (HGSS, FRLG, Pt, ORAS guide maps, B/W guide map and overworld renders) and Serebii Pokearth (FRLG, Emerald, HGSS).\n')
    for lay, art, legend in items:
        city = lay['city']
        st_ = lay['style']
        L.append(f'## {city}\n')
        L.append(f"**Game version:** {lay['game_version']}\n")
        L.append(f"**Layout character:** {lay['character']}\n")
        L.append(f"![{city} plan](../../prototypes/city-layouts/{city.lower()}_plan.png)\n")
        L.append('```\n' + art + '\n```\n')
        L.append(f'Key: {legend}\n')
        L.append('**Layout notes**\n')
        for n_ in NOTES.get(city, []):
            L.append(f'- {n_}')
        for k in ('mirrored', 'rotated'):
            if k in lay:
                L.append(f'- {k.capitalize()}: {lay[k]}')
        L.append(f"- Footprint: {lay.get('recommended_footprint')}\n")
        rows = [[s['id'], s['name'], s['structure'] + (f" (or {s['template']})" if 'template' in s else ''),
                 f"{s['x']},{s['z']}", f"{s['w']} x {s['d']}", s['faces'], s.get('height_hint', '')] for s in lay['special']]
        L.append(md_table(rows, ['Id', 'Building', 'Structure', 'x,z', 'Footprint', 'Faces', 'Height']))
        L.append('')
        rows = [[e['route'], e['side'], f"{e['from']}-{e['to']}", e['atlas_tile'], e.get('notes', '')] for e in lay['entries']]
        L.append(md_table(rows, ['Route', 'Edge', 'Span', 'Atlas tile', 'Notes']))
        L.append('')
        L.append(f"Kit lots: {', '.join(f'{k} {v}' for k, v in sorted(lay['counts'].items()))}.\n")
        L.append(f'### {city} style guide\n')
        L.append(f"**Mood and identity.** {st_['mood']}\n")
        L.append(f"**Architecture.** {st_['architecture']} Heights: {st_['heights']}\n")
        L.append('**Colour palette** (main colours muted; accents only on bands, signs, awnings and crowns):\n')
        rows = [['main', c['role'], c['colour'], ', '.join(f'`{b}`' for b in c['blocks'])] for c in st_['palette']['main']]
        rows += [['accent', c['role'], c['colour'], ', '.join(f'`{b}`' for b in c['blocks'])] for c in st_['palette']['accent']]
        L.append(md_table(rows, ['Use', 'Role', 'Colour', 'Blocks']))
        L.append('')
        s = st_['street']
        L.append('**Street character.**\n')
        for k in ('paving', 'greenery', 'edges', 'lighting', 'furniture', 'signage'):
            L.append(f'- {k.capitalize()}: {s[k]}')
        L.append('\n**Signature details.**\n')
        for x in st_['signature']:
            L.append(f'- {x}')
        L.append('\n**Kit mapping.** Base scheme `' + st_['kit']['scheme'] + '` from `variant_settings.json`, narrowed to:\n')
        for kb, k in st_['kit'].items():
            if kb == 'scheme':
                continue
            L.append(f"- `{kb}`: glass {'/'.join(k['glass'])}; cladding {'/'.join(k['cladding'])}; accent {'/'.join(k['accent'])}; roof {'/'.join(k['roofs'])}")
        L.append('\n**Missing from the kit:** ' + '; '.join(st_['missing']) + '.\n')
    L.append(EXTRA_DOC)
    path = os.path.join(OUT, '..', '..', 'docs', 'research', 'city-layouts.md')
    with open(path, 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(L) + '\n')


EXTRA_DOC = """## Game layout vs Cobble Regions footprint

| City | Mismatch | What the spec does |
|---|---|---|
| Castelia | Game: sea and piers on the south, Route 4 north from the centre. Atlas: sea on the east, land south, Route 4 leaves from the NW tile. | Turns the city 90 degrees anticlockwise; piers point east past the footprint. Suggest making atlas column 82 open sea. |
| Goldenrod | Game: whole west edge is sea, Radio Tower on a pier. Atlas: column 48 shallow, footprint all land. | Puts sea and two inlets inside the west fifth of the footprint. |
| Jubilife | Game N/S exits on the east third. Atlas routes 204/202 meet the west column. | Mirrors the city east-west. |
| Lilycove | Game: sea south and east, harbour SW. Atlas: sea north and east, port tile SE. | Keeps the game's terraces; harbour on the atlas port tile. |
| Veilstone | Game: sea north of the HQ, south exit. Atlas: taiga north, Route 214 leaves east. | HQ on a plateau without the sea; Route 214 on the east edge. |
| Nimbasa | Game is 2:1 wide. Atlas 4 x 4. | Park takes the east 40%; recommend 5 x 3 tiles. |
| Celadon | Game about 3:2 wide. Atlas 4 x 4. | South quarter is gardens; or shrink to 4 x 3. |
| Slateport | Game tall and narrow; atlas wide (4 x 2 + 2). | Harbour east in both, so it fits; the town is squeezed N-S. |
| Hearthome | Game W/E gates near the south corners; atlas routes on the second tile row. | Gates on Contest Road (second row). |
| Opelucid | Game main road near the south; atlas W/E routes on the second row; no Route 10 tile. | Main road on the second row; north gate built shut. |
| Mauville | Not in BIG_CITIES; ORAS makes it Hoenn's biggest city. | Laid out as ORAS on its 3 x 3 footprint. |
| Goldenrod / Rustboro | Route 34 and Route 115 land 10-20 blocks off the city's street. | Entry notes ask for a short jog in the connector. |

## Special buildings that need custom structures

Pack structures exist for: all Kanto/Johto/Hoenn/Sinnoh gyms used here (`cobbleverse:sabrina`, `erika`, `chiara`, `walter`, `fannie`, `marzia`, `petra`), the Radio Tower (`cobbleverse:rocket_radio_tower`), Team Galactic HQ (`cobbleverse:team_galactic_hq`), Pokemon Center and Mart (`cobbleregions:pokecenter`, `cobbleregions:pokemart`). Cobblemon Cities & Structures has usable templates (not structure ids): `ccs:houses/saffron/3x2/silph_co`, `ccs:houses/saffron/2x2/dojo`, `ccs:houses/celadon/3x2/department_store`, `ccs:houses/celadon/2x2/game_center`, and whole `ccs:saffron` / `ccs:celadon` towns (22-block grid, low-rise).

Custom, by priority:

1. **Landmarks that define a city:** Silph Co.; Celadon and Lilycove Department Stores (kit E can stand in); Jubilife TV; GTS (kit C restyled); Super Contest Hall; Mauville complex; Nimbasa Ferris wheel, Musical Theater, Big Stadium/Small Court, Gear Station; Castelia piers with gate arches and the Royal Unova; Devon HQ (kit B restyled).
2. **Unova gyms** (none in the pack): Castelia (Burgh), Nimbasa (Elesa), Opelucid (Drayden/Iris).
3. **Civic pieces used in several cities:** Game Corner (Celadon, Goldenrod, Veilstone), Contest Hall (Slateport, Lilycove), harbour terminal and pier (Slateport, Lilycove, Castelia), Magnet Train station (Saffron, Goldenrod) and viaduct, gatehouse (Saffron, Castelia, Opelucid), Global Terminal, museum (Slateport, Lilycove), church (Hearthome), warehouse (Veilstone).
4. **Kit gaps:** short buildings (2-5 floors) for every design; a pitched-roof townhouse (Celadon, Hearthome, Slateport, Lilycove); a cylindrical glass tower (Jubilife); a corner lot with two faces (Castelia); street pieces for canals, terraces with stairs, piers, market stalls and flower beds.

## Open questions

1. Footprints: change the atlas for Castelia (sea east and south), Goldenrod (sea west), Nimbasa (5 x 3) and Celadon (4 x 3), or keep the current tiles and use the turned/mirrored plans here?
2. Turning and mirroring: are a 90-degree Castelia and a mirrored Jubilife acceptable, or should the atlas routes move to fit the game plans?
3. Add Mauville and Rustboro to BIG_CITIES? Others worth considering: Driftveil, Sunyshore, Vermilion (ports, not skylines).
4. Version choices: Mauville as the ORAS covered city (not the RSE grid)? Opelucid as Black (glass) or White (traditional)? Nimbasa's Gym in the BW or B2W2 spot?
5. Gym template fronts: the COBBLEVERSE gym templates have no door blocks; their deeper forecourt is on the north side for the Johto and Sinnoh ones, so the specs assume front = north (rotation as listed). The Hoenn gyms are symmetric N/S; check one in game.
6. Height cap: Castelia's Battle Company and Silph Co. would read better above 80. Lift the cap for named landmarks only?
7. Palette: stay vanilla plus CobbleFurnies, or allow Rechiseled/Handcrafted garnish as the style guides suggest in places?
"""


def main():
    os.makedirs(OUT, exist_ok=True)
    txt = []
    items = []
    for c in CITIES:
        layout, warnings = build(c)
        warnings += [f'bad knob {b}' for b in check_knobs(layout)]
        name = c['city'].lower()
        with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8') as fh:
            json.dump(layout, fh, indent=1)
        png_plan(layout, os.path.join(OUT, name + '_plan.png'))
        art, legend = ascii_plan(layout)
        items.append((layout, art, legend))
        txt.append(f"== {c['city']} ==\n{art}\n{legend}\ncounts: {layout['counts']}\n")
        print(f"{c['city']:10s} {len(layout['buildings']):3d} lots {layout['counts']}  specials {len(layout['special'])}")
        for w_ in warnings:
            print('   WARN', w_)
    with open(os.path.join(OUT, 'schematics.txt'), 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(txt))
    write_doc(items)


if __name__ == '__main__':
    main()
