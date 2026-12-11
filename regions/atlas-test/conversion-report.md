# Atlas → Cobble Regions conversion report

Scale: **240 blocks per atlas unit**, 80-block tiles (3 tiles per unit; each atlas tile = 0.375 tiles).
Each landmass has a 4-tile margin; where the atlas land runs off its frame it continues into a ragged coast. Frames are 0 blocks apart. Towns, ports, roads, rivers, lakes, caverns and heights keep their size in blocks; only the wilderness changes with the scale.

## Landmasses

| Landmass | Tiles | Blocks | North-west corner | Towns | Roads | Cave tunnels | Caverns | Rivers | Lakes | Placed structures |
|---|---|---|---|---|---|---|---|---|---|---|
| Kanto + Johto | 56 × 32 | 4,480 × 2,560 | -3280, -1280 | 20 | 26 | 21 | 12 | 4 | 1 | 38 |
| Hoenn | 44 × 32 | 3,520 × 2,560 | -3280, 2400 | 16 | 19 | 10 | 8 | 3 | 1 | 32 |
| Sinnoh | 38 × 38 | 3,040 × 3,040 | -6000, 6320 | 17 | 18 | 15 | 12 | 4 | 4 | 36 |
| Unova | 41 × 38 | 3,280 × 3,040 | 2800, -80 | 19 | 21 | 14 | 8 | 2 | 1 | 17 |

## Ocean between landmasses (closest coasts)

- Kanto + Johto ↔ Hoenn: 2,019 blocks
- Kanto + Johto ↔ Sinnoh: 6,168 blocks
- Kanto + Johto ↔ Unova: 2,148 blocks
- Hoenn ↔ Sinnoh: 2,066 blocks
- Hoenn ↔ Unova: 3,569 blocks
- Sinnoh ↔ Unova: 8,066 blocks

World spawn: Pallet Town, x=-400, z=240.

## Towns, villages and gyms

| Town | Size | Max buildings | Village (first that exists) | Gym | Buildings swapped in |
|---|---|---|---|---|---|
| New Bark (Johto) | town, 9 tiles | 10 | bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab_elm |
| Cherrygrove (Johto) | city, 9 tiles | 12 | bca:village/default_mid, set:minecraft:villages | — | — |
| Violet (Johto) | city, 16 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, set:minecraft:villages | cobbleverse:valerio | — |
| Azalea (Johto) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:raffaello | — |
| Goldenrod (Johto) | big city, 24 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:chiara | cobbleregions:game_corner_goldenrod, cobbleverse:rocket_radio_tower |
| Ecruteak (Johto) | city, 16 tiles | no cap | repurposed_structures:village_cherry, bca:village/dark_mid, set:minecraft:villages | cobbleverse:angelo | cobbleverse:bell_tower, cobbleverse:burned_tower, cobbleregions:infill_cherry_1, cobbleregions:infill_cherry_2, cobbleregions:infill_cherry_3, cobbleregions:infill_cherry_4, cobbleregions:infill_cherry_5, cobbleregions:infill_cherry_6, cobbleregions:infill_cherry_7, cobbleregions:infill_cherry_8, cobbleregions:infill_cherry_9, cobbleregions:infill_cherry_10 |
| Olivine (Johto) | city, 12 tiles | 14 | bca:village/default_large, set:minecraft:villages | cobbleverse:jasmine | — |
| Cianwood (Johto) | city, 16 tiles | 12 | bca:village/fighting_mid, set:minecraft:villages | cobbleverse:furio | — |
| Mahogany (Johto) | town, 9 tiles | no cap | repurposed_structures:village_bamboo, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:alfredo | — |
| Blackthorn (Johto) | city, 16 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, set:minecraft:villages | cobbleverse:sandra | — |
| Pallet (Kanto) | town, 7 tiles | 11 | bca:village/default_small, set:minecraft:villages | — | cobbleverse:ash, cobbleregions:lab_oak |
| Viridian (Kanto) | city, 16 tiles | 14 | bca:village/default_mid, set:minecraft:villages | cobbleverse:giovanni | — |
| Pewter (Kanto) | city, 16 tiles | 15 | bca:village/default_mid, set:minecraft:villages | cobbleverse:brock | — |
| Cerulean (Kanto) | city, 16 tiles | 15 | bca:village/default_large, set:minecraft:villages | cobbleverse:misty | — |
| Lavender (Kanto) | town, 9 tiles | 12 | bca:village/dark_small, set:minecraft:villages | — | cobbleregions:pokemon_tower |
| Vermilion (Kanto) | city, 16 tiles | 13 | bca:village/default_mid, set:minecraft:villages | cobbleverse:ltsurge | — |
| Celadon (Kanto) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:erika | cobbleregions:game_corner_celadon |
| Saffron (Kanto) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:sabrina | cobbleverse:team_rocket_tower |
| Fuchsia (Kanto) | city, 16 tiles | 15 | bca:village/default_large, set:minecraft:villages | cobbleverse:koga | — |
| Cinnabar (Kanto) | town, 7 tiles | 10 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:blaine | cobbleregions:sulfur_spring |
| Littleroot (Hoenn) | town, 9 tiles | 10 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab_birch |
| Oldale (Hoenn) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Petalburg (Hoenn) | city, 16 tiles | 14 | bca:village/default_large, set:minecraft:villages | cobbleverse:norman | — |
| Rustboro (Hoenn) | city, 25 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, set:minecraft:villages | cobbleverse:petra | cobbleregions:devon |
| Dewford (Hoenn) | town, 9 tiles | 11 | bca:village/fighting_small, set:minecraft:villages | cobbleverse:rudi | — |
| Slateport (Hoenn) | big city, 12 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Mauville (Hoenn) | city, 25 tiles | 15 | bca:village/default_mid, set:minecraft:villages | cobbleverse:walter | cobbleregions:game_corner_mauville |
| Verdanturf (Hoenn) | town, 9 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Lavaridge (Hoenn) | town, 9 tiles | no cap | repurposed_structures:village_badlands, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:fiammetta | — |
| Fallarbor (Hoenn) | town, 9 tiles | no cap | minecraft:village_desert, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Fortree (Hoenn) | city, 16 tiles | 3 | repurposed_structures:village_jungle, bca:village/default_mid, set:minecraft:villages | cobbleverse:alice | — |
| Lilycove (Hoenn) | big city, 24 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Mossdeep (Hoenn) | city, 16 tiles | 12 | bca:village/default_mid, set:minecraft:villages | cobbleverse:tell_pat | — |
| Sootopolis (Hoenn) | city, 16 tiles | no cap | terralith:fortified_village, bca:village/default_mid, set:minecraft:villages | cobbleverse:adriano | — |
| Pacifidlog (Hoenn) | water town, 4 tiles | no cap | cobbleregions:pokecenter | — | — |
| Ever Grande (Hoenn) | city, 9 tiles | 15 | bca:village/default_mid, set:minecraft:villages | — | — |
| Twinleaf (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Sandgem (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab_rowan |
| Jubilife (Sinnoh) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Oreburgh (Sinnoh) | city, 16 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, set:minecraft:villages | cobbleverse:pedro | — |
| Floaroma (Sinnoh) | town, 9 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Eterna (Sinnoh) | city, 16 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, set:minecraft:villages | cobbleverse:gardenia | cobbleregions:kit_shopflat, cobbleregions:kit_cafe, cobbleregions:kit_shopflat_b, cobbleregions:kit_cafe_b, cobbleverse:eterna_building, cobbleregions:infill_townhouses_a, cobbleregions:infill_shopflat_a, cobbleregions:infill_cafe_a, cobbleregions:infill_townhouses_b, cobbleregions:infill_shopflat_b, cobbleregions:infill_townhouses_c, cobbleregions:infill_cafe_b, cobbleregions:infill_shopflat_c |
| Hearthome (Sinnoh) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:fannie | — |
| Solaceon (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:daycare_solaceon |
| Celestic (Sinnoh) | town, 9 tiles | no cap | terralith:fortified_village, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Veilstone (Sinnoh) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:marzia | cobbleregions:game_corner_veilstone, cobbleverse:team_galactic_hq |
| Pastoria (Sinnoh) | city, 16 tiles | no cap | repurposed_structures:village_swamp, bca:village/default_mid, set:minecraft:villages | cobbleverse:omar | — |
| Sunyshore (Sinnoh) | city, 16 tiles | 10 | bca:village/default_mid, set:minecraft:villages | cobbleverse:corrado | cobbleregions:kit_shopflat, cobbleregions:kit_cafe, cobbleregions:kit_shopflat_b, cobbleregions:kit_cafe_b, cobbleregions:infill_townhouses_a, cobbleregions:infill_shopflat_a, cobbleregions:infill_cafe_a |
| Canalave (Sinnoh) | city, 16 tiles | 15 | bca:village/default_large, set:minecraft:villages | cobbleverse:ferruccio | — |
| Snowpoint (Sinnoh) | city, 16 tiles | no cap | minecraft:village_snowy, bca:village/default_mid, set:minecraft:villages | cobbleverse:bianca | — |
| Fight Area (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Survival Area (Sinnoh) | town, 9 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Resort Area (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | terralith:valley_lodge |
| Nuvema (Unova) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab_juniper |
| Accumula (Unova) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Striaton (Unova) | city, 16 tiles | 12 | bca:village/default_mid, set:minecraft:villages | — | — |
| Nacrene (Unova) | city, 16 tiles | 12 | bca:village/default_mid, set:minecraft:villages | — | — |
| Castelia (Unova) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Nimbasa (Unova) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Driftveil (Unova) | city, 16 tiles | 13 | bca:village/default_mid, set:minecraft:villages | — | — |
| Mistralton (Unova) | city, 16 tiles | 13 | bca:village/default_mid, set:minecraft:villages | — | — |
| Icirrus (Unova) | city, 16 tiles | no cap | repurposed_structures:village_swamp, bca:village/default_mid, set:minecraft:villages | — | — |
| Opelucid (Unova) | big city, 36 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Lacunosa (Unova) | town, 9 tiles | no cap | terralith:fortified_village, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Undella (Unova) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Black City / White Forest (Unova) | version site, 25 tiles | 13 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Anville (Unova) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Aspertia (Unova) | city, 16 tiles | 13 | bca:village/default_mid, set:minecraft:villages | — | — |
| Floccesy (Unova) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Virbank (Unova) | city, 16 tiles | 13 | bca:village/default_mid, set:minecraft:villages | — | — |
| Lentimas (Unova) | town, 9 tiles | no cap | minecraft:village_desert, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Humilau (Unova) | city, 9 tiles | no cap | repurposed_structures:village_swamp, bca:village/default_mid, set:minecraft:villages | — | — |

## Story locations (villain-team bases)

- Johto: `cobbleverse:rocket_radio_tower` → Goldenrod, on its city plot (or beside the city if too big)
- Johto: `cobbleregions:daycare_route34` → Goldenrod, landmark at tile [22, 16], 2 tile(s) from the town edge
- Kanto: `cobbleregions:pokemon_tower` → Lavender, swapped into the village (or beside it if too big)
- Kanto: `cobbleverse:team_rocket_tower` → Saffron, on its city plot (or beside the city if too big)
- Kanto: `cobbleregions:daycare_route5` → Saffron, landmark at tile [8, 47], 2 tile(s) from the town edge, outside the town surroundings (grass)
- Hoenn: `cobbleregions:daycare_route117` → Mauville, landmark at tile [14, 13], 2 tile(s) from the town edge, outside the town surroundings (forest)
- Sinnoh: `cobbleverse:team_galactic_hq` → Veilstone, on its city plot (or beside the city if too big)
- Sinnoh: `cobbleverse:eterna_building` → Eterna, swapped into the village (or beside it if too big)
- Sinnoh: `cobbleverse:wind_plant` → Floaroma, landmark at tile [20, 13], 2 tile(s) from the town edge

Random copies of these are banned (structures.legendaryPatterns). The pack has no Team Aqua/Magma, Plasma, Flare, Skull or Yell buildings; stand-ins for the Aqua and Magma hideouts, the Game Corners and the Galactic Warehouse are in TOWN_BUILDINGS and RUINS.

## Ports (PORT_TOWNS)

Cobble Regions builds each pier (and lighthouse) from places.json "ports" (gen/PortDecorator).

| Town | Sea side | Was on open sea | Now | Tiles turned to sea | Inlet length | Pier at tile | Ship | Lighthouse |
|---|---|---|---|---|---|---|---|---|
| Olivine (Johto) | S | no | yes | 5 | — | [14, 10] | moored boat (Cobble Regions) | on the shore, W end |
| Cianwood (Johto) | E | yes | yes | 1 | — | [21, 10] | — | — |
| Vermilion (Kanto) | S | no | yes | 5 | 1 | [21, 44] | — | — |
| Cinnabar (Kanto) | S | yes | yes | 0 | — | [25, 37] | moored boat (Cobble Regions) | — |
| Dewford (Hoenn) | S | yes | yes | 0 | — | [29, 9] | moored boat (Cobble Regions) | — |
| Slateport (Hoenn) | E | yes | yes | 0 | — | [23, 18] | moored boat (Cobble Regions) | — |
| Lilycove (Hoenn) | E | no | yes | 2 | — | [13, 24] | moored boat (Cobble Regions) | — |
| Mossdeep (Hoenn) | S | yes | yes | 0 | — | [16, 33] | — | — |
| Sunyshore (Sinnoh) | E | yes | yes | 0 | — | [29, 36] | — | on the shore, N end |
| Canalave (Sinnoh) | W | yes | yes | 0 | — | [20, 4] | moored boat (Cobble Regions) | — |
| Snowpoint (Sinnoh) | E | yes | yes | 0 | — | [7, 18] | moored boat (Cobble Regions) | — |
| Fight Area (Sinnoh) | W | no | yes | 2 | — | [15, 24] | moored boat (Cobble Regions) | — |
| Castelia (Unova) | S | yes | yes | 0 | — | [31, 23] | moored boat (Cobble Regions) | — |
| Driftveil (Unova) | E | yes | yes | 1 | — | [22, 16] | — | — |
| Undella (Unova) | E | yes | yes | 0 | — | — | — | — |
| Virbank (Unova) | E | yes | yes | 0 | — | [27, 15] | moored boat (Cobble Regions) | — |
| Humilau (Unova) | S | no | yes | 4 | — | [11, 35] | — | — |

## Legendary sites and leagues placed

- Johto: Whirl Islands inner chamber → `cobbleverse:whirl_island` at tile [26, 10]
- Johto: Ilex Forest shrine → `cobbleverse:celebi_shrine` at tile [22, 15]
- Johto: Route 34 Day Care → `cobbleregions:daycare_route34` at tile [22, 16]
- Johto: Ruins of Alph → `minecraft:trail_ruins` at tile [17, 18]
- Johto: Ruins of Alph (2) → `cobblemon:ruins/stonjourner_henge_ruins` at tile [15, 18]
- Johto: Ruins of Alph (3) → `cobblemon:ruins/sol_henge_ruins` at tile [19, 18]
- Johto: Ruins of Alph (4) → `cobblemon:ruins/luna_henge_ruins` at tile [16, 18]
- Johto: Ruins of Alph (5) → `cobblemon:ruins/toppled_pillars_ruins` at tile [18, 18]
- Johto: Sprout Tower → `cobbleregions:sprout_tower` at tile [13, 19]
- Johto: Team Rocket Hideout → `cobblemon:ruins/hidden_bunker_ruins` at tile [14, 18]
- Johto: Embedded Tower → `terralith:mage_tower_winter` at tile [19, 6]
- Johto: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [16, 5]
- Johto: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [14, 6]
- Johto: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [18, 4]
- Johto: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [18, 6]
- Johto: National Park → `cobblemon:habitats/flowerbed_clearing` at tile [12, 13]
- Johto: National Park (2) → `cobblemon:habitats/pinkflowerbed_clearing` at tile [13, 13]
- Johto: National Park (3) → `cobblemon:habitats/sunflowerbed_clearing` at tile [13, 15]
- Johto: National Park (4) → `cobblemon:habitats/freshwater_pond` at tile [13, 14]
- Johto: Lake of Rage lookout → `mega_showdown:observatory` at tile [6, 21]
- Johto: Safari Zone gate → `cobblemon:ruins/old_garden_ruins` at tile [17, 4]
- Johto: Mr. Pokémon's house → `terralith:valley_lodge` at tile [18, 20]
- Johto: Moomoo Farm → `terralith:valley_lodge` at tile [11, 6]
- Johto: Moomoo Farm (2) → `cobblemon:habitats/berry_patch` at tile [10, 5]
- Kanto: Power Plant → `cobbleverse:legendary/zapdos` at tile [8, 50]
- Kanto: Mt. Ember → `cobbleverse:legendary/moltres` at tile [29, 34]
- Kanto: Indigo Plateau → `cobbleverse:kanto_league` at tile [6, 30]
- Kanto: Route 5 Day Care → `cobbleregions:daycare_route5` at tile [8, 47]
- Kanto: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [21, 41]
- Kanto: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [23, 40]
- Kanto: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [21, 40]
- Kanto: Pokémon Mansion → `cobblemon:ruins/deserted_town_center_ruins` at tile [27, 35]
- Kanto: Lavender cemetery → `cobbleverse:crown_cemetery` at tile [10, 51]
- Kanto: Birth Island (Deoxys) → `cobbleverse:mythical/deoxys` at tile [28, 28]
- Kanto: Bill's Sea Cottage → `terralith:witch_hut` at tile [5, 47]
- Kanto: Seafoam Islands (Articuno) → `cobbleverse:legendary/articuno` at tile [25, 40]
- Johto: Tohjo Falls shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [16, 33]
- Johto: Route 26 lookout → `mega_showdown:observatory` at tile [17, 31]
- Hoenn: Sky Pillar → `cobbleverse:sky_pillar` at tile [10, 39]
- Hoenn: Desert Ruins Route 111 → `cobbleverse:legendary/regirock` at tile [11, 14]
- Hoenn: Island Cave → `cobbleverse:legendary/regice` at tile [29, 4]
- Hoenn: Ancient Tomb Route 120 → `cobbleverse:legendary/registeel` at tile [10, 19]
- Hoenn: Seafloor Cavern awakening chamber → `cobbleverse:legendary/kyogre` at tile [7, 38]
- Hoenn: Crescent Isle → `cobbleverse:crescent_isle` at tile [29, 34]
- Hoenn: League / Victory Road → `cobbleverse:hoenn_league` at tile [15, 37]
- Hoenn: Route 117 Day Care → `cobbleregions:daycare_route117` at tile [14, 13]
- Hoenn: Desert Ruins surroundings (1) → `cobblemon:ruins/deserted_monument_ruins` at tile [10, 14]
- Hoenn: Mt. Chimney (Groudon) → `cobbleverse:legendary/groudon` at tile [11, 9]
- Hoenn: Sealed Chamber → `repurposed_structures:temple_ocean` at tile [21, 20]
- Hoenn: Mt. Pyre → `cobbleverse:crown_cemetery` at tile [19, 19]
- Hoenn: Weather Institute → `mega_showdown:observatory` at tile [17, 25]
- Hoenn: Faraway Island (Mew) → `cobbleverse:mythical/mew` at tile [27, 17]
- Hoenn: Meteor Falls (Jirachi) → `cobbleverse:mythical/jirachi` at tile [10, 9]
- Hoenn: Southern Island → `cobbleverse:secret_garden` at tile [10, 39]
- Hoenn: Abandoned Ship → `minecraft:shipwreck` at tile [27, 13]
- Hoenn: Route 113 ash ruins → `cobblemon:ruins/toppled_pillars_ruins` at tile [9, 13]
- Hoenn: Route 118 garden → `cobblemon:ruins/old_garden_ruins` at tile [19, 14]
- Hoenn: Route 119 lookout → `mega_showdown:observatory` at tile [20, 15]
- Hoenn: Berry Master's garden → `cobblemon:ruins/old_garden_ruins` at tile [23, 26]
- Hoenn: Lavaridge hot springs → `cobbleregions:hot_spring` at tile [12, 9]
- Hoenn: Lavaridge hot springs (2) → `cobblemon:habitats/thermal_crevices` at tile [11, 10]
- Hoenn: Mossdeep Space Center → `cobbleregions:rocket_gantry` at tile [12, 32]
- Hoenn: Battle Frontier → `cobblemon:ruins/meteor_battleground_ruins` at tile [23, 31]
- Hoenn: Magma Hideout (1) → `cobblemon:ruins/hidden_bunker_ruins` at tile [9, 11]
- Hoenn: Team Aqua Hideout → `cobblemon:ruins/hidden_bunker_ruins` at tile [9, 19]
- Hoenn: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [17, 21]
- Hoenn: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [21, 13]
- Hoenn: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [22, 13]
- Hoenn: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [17, 22]
- Hoenn: Mirage Tower (1) → `cobblemon:ruins/sunscorched_gimmi_tower` at tile [13, 13]
- Sinnoh: Spear Pillar → `cobbleverse:spear_pillar` at tile [12, 16]
- Sinnoh: Turnback Cave → `legendarymonuments:turnback_cave` at tile [25, 27]
- Sinnoh: Verity Cavern → `legendarymonuments:lake_verity` at tile [31, 7]
- Sinnoh: Valor Cavern → `legendarymonuments:lake_valor` at tile [30, 27]
- Sinnoh: Acuity Cavern → `legendarymonuments:lake_acuity` at tile [7, 13]
- Sinnoh: Fullmoon Island → `cobbleverse:fullmoon_island` at tile [4, 7]
- Sinnoh: Route 224 white rock and Seabreak Path access → `cobbleverse:flower_paradise` at tile [12, 35]
- Sinnoh: Snowpoint Temple → `cobbleverse:snowpoint_temple` at tile [8, 13]
- Sinnoh: Pokémon League → `cobbleverse:sinnoh_league` at tile [18, 33]
- Sinnoh: Valley Windworks → `cobbleverse:wind_plant` at tile [20, 13]
- Sinnoh: Solaceon Ruins → `minecraft:stronghold` at tile [23, 24]
- Sinnoh: Sea Temple (Manaphy) → `cobbleverse:mythical/manaphy` at tile [9, 34]
- Sinnoh: Old Chateau → `minecraft:mansion` at tile [18, 11]
- Sinnoh: Rock Peak Ruins → `cobbleverse:split_decision_temple` at tile [10, 27]
- Sinnoh: Iceberg Ruins → `cobblemon:ruins/frozen_altar_ruins` at tile [14, 17]
- Sinnoh: Ramanas Park → `cobblemon:ruins/old_garden_ruins` at tile [32, 14]
- Sinnoh: Ramanas Park (2) → `cobbleregions:dyna_tree` at tile [32, 12]
- Sinnoh: Newmoon Island → `cobblemon:ruins/old_garden_ruins` at tile [8, 7]
- Sinnoh: Eterna dragon statue → `cobblemon:ruins/fallen_statue_ruins` at tile [15, 19]
- Sinnoh: Celestic shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [13, 19]
- Sinnoh: Great Marsh → `cobblemon:habitats/freshwater_pond` at tile [32, 23]
- Sinnoh: Great Marsh (2) → `cobblemon:habitats/berry_patch` at tile [32, 21]
- Sinnoh: Great Marsh (3) → `cobblemon:habitats/lush_peat_bog` at tile [32, 25]
- Sinnoh: Great Marsh (4) → `minecraft:abandoned_camp_swamp` at tile [33, 23]
- Sinnoh: Hotel Grand Lake garden → `cobblemon:ruins/old_garden_ruins` at tile [27, 27]
- Sinnoh: Hotel Grand Lake garden (2) → `terralith:valley_lodge` at tile [23, 23]
- Sinnoh: Route 222 ruins → `cobblemon:ruins/toppled_pillars_ruins` at tile [26, 29]
- Sinnoh: Route 229 shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [12, 25]
- Sinnoh: Oreburgh Mine → `terralith:underground/mining_outpost` at tile [32, 13]
- Sinnoh: Oreburgh Mine (2) → `repurposed_structures:mineshaft_stone` at tile [31, 12]
- Sinnoh: Battle Frontier → `cobblemon:ruins/meteor_battleground_ruins` at tile [18, 23]
- Sinnoh: Floaroma Meadow → `cobblemon:habitats/pinkflowerbed_clearing` at tile [17, 8]
- Sinnoh: Fuego Ironworks → `terralith:underground/old_refinery` at tile [23, 13]
- Sinnoh: Pokémon Mansion → `repurposed_structures:mansion_oak` at tile [28, 18]
- Sinnoh: Pokémon Mansion (2) → `cobblemon:habitats/flowerbed_clearing` at tile [27, 18]
- Sinnoh: Great Marsh observatory → `mega_showdown:observatory` at tile [26, 27]
- Unova: Floccesy Ranch → `cobblemon:ruins/old_garden_ruins` at tile [24, 10]
- Unova: Relic Castle ruins → `cobblemon:ruins/deserted_town_center_ruins` at tile [26, 21]
- Unova: Relic Castle ruins (2) → `cobblemon:ruins/deserted_monument_ruins` at tile [25, 18]
- Unova: Relic Castle ruins (3) → `cobblemon:ruins/sunscorched_shaded_ruins` at tile [26, 23]
- Unova: Relic Castle ruins (4) → `cobblemon:ruins/deserted_tower_ruins` at tile [26, 20]
- Unova: Dragonspiral Tower → `terralith:mage_tower_summer` at tile [9, 13]
- Unova: Celestial Tower → `cobblemon:ruins/temperate_gimmi_tower` at tile [13, 10]
- Unova: Abundant Shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [18, 30]
- Unova: Abundant Shrine (2) → `cobblemon:habitats/freshwater_pond` at tile [17, 31]
- Unova: Entralink → `mega_showdown:wishing_weald` at tile [17, 22]
- Unova: Strange House → `terralith:witch_hut` at tile [18, 29]
- Unova: P2 Laboratory → `mega_showdown:observatory` at tile [32, 28]
- Unova: Rumination Field → `cobblemon:ruins/toppled_pillars_ruins` at tile [24, 30]
- Unova: Victory Road Trial Chamber → `minecraft:trial_chambers` at tile [9, 28]
- Unova: Twist Mountain mine → `repurposed_structures:mineshaft_icy` at tile [15, 14]
- Unova: N's Castle → `repurposed_structures:mansion_snowy` at tile [6, 27]
- Unova: Dreamyard → `terralith:underground/old_refinery` at tile [25, 33]

## Ruins, cave dressing and other landmarks

Stand-ins from the pack (docs/research/ruins-and-landmarks-proposal.md). Not banned unless legendary: their random copies still spawn, and one structure may stand in for several sites.

| Region | Site | Structure | Tile | How |
|---|---|---|---|---|
| Johto | Dragon’s Den | `cobblemon:ruins/ancient_dais_ruins` | [10, 25] | cavern floor, roof 36, depth 155 |
| Johto | Mt. Silver | `cobblemon:habitats/thermal_crevices` | [15, 28] | cavern floor, roof 12, depth 253 |
| Johto | Ruins of Alph · chambers | `mega_showdown:archaeological_site` | [17, 17] | cavern floor, roof 15, depth 64 |
| Johto | Ruins of Alph | `minecraft:trail_ruins` | [17, 17] | at its atlas spot |
| Johto | Ruins of Alph (2) | `cobblemon:ruins/stonjourner_henge_ruins` | [15, 17] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (3) | `cobblemon:ruins/sol_henge_ruins` | [19, 17] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (4) | `cobblemon:ruins/luna_henge_ruins` | [16, 18] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (5) | `cobblemon:ruins/toppled_pillars_ruins` | [18, 18] | cluster within 120 blocks of Ruins of Alph |
| Johto | Sprout Tower | `cobbleregions:sprout_tower` | [13, 19] | at its atlas spot |
| Johto | Team Rocket Hideout | `cobblemon:ruins/hidden_bunker_ruins` | [14, 18] | beside Mahogany |
| Johto | Embedded Tower | `terralith:mage_tower_winter` | [19, 6] | at its atlas spot, 1 tile(s) from the atlas spot (anchor ground, depth 1) |
| Johto | Safari Zone | `cobblemon:habitats/freshwater_pond` | [16, 5] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [14, 6] | cluster within 160 blocks of Safari Zone |
| Johto | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [18, 4] | cluster within 160 blocks of Safari Zone |
| Johto | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [18, 6] | cluster within 160 blocks of Safari Zone |
| Johto | National Park | `cobblemon:habitats/flowerbed_clearing` | [14, 14] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | National Park (2) | `cobblemon:habitats/pinkflowerbed_clearing` | [13, 13] | cluster within 80 blocks of National Park |
| Johto | National Park (3) | `cobblemon:habitats/sunflowerbed_clearing` | [13, 15] | cluster within 80 blocks of National Park |
| Johto | National Park (4) | `cobblemon:habitats/freshwater_pond` | [13, 14] | cluster within 80 blocks of National Park |
| Johto | Lake of Rage lookout | `mega_showdown:observatory` | [6, 21] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Safari Zone gate | `cobblemon:ruins/old_garden_ruins` | [17, 4] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Mr. Pokémon's house | `terralith:valley_lodge` | [18, 20] | beside Cherrygrove |
| Johto | Moomoo Farm | `terralith:valley_lodge` | [11, 6] | beside Olivine |
| Johto | Moomoo Farm (2) | `cobblemon:habitats/berry_patch` | [10, 5] | cluster within 60 blocks of Moomoo Farm |
| Kanto | Cerulean Cave | `cobblemon:ruins/mossy_oubliette_ruins` | [8, 42] | cavern floor, roof 33, depth 128, sunk 24 |
| Kanto | Seafoam Islands | `cobblemon:habitats/snowy_grotto` | [24, 40] | cavern floor, roof 20, depth 67 |
| Kanto | Safari Zone | `cobblemon:habitats/freshwater_pond` | [21, 41] | at its atlas spot, 2 tile(s) from the atlas spot |
| Kanto | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [23, 40] | cluster within 160 blocks of Safari Zone |
| Kanto | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [21, 40] | cluster within 160 blocks of Safari Zone |
| Kanto | Pokémon Mansion | `cobblemon:ruins/deserted_town_center_ruins` | [27, 35] | beside Cinnabar |
| Kanto | Lavender cemetery | `cobbleverse:crown_cemetery` | [10, 51] | beside Lavender |
| Kanto | Birth Island (Deoxys) | `cobbleverse:mythical/deoxys` | [28, 28] | on an island, 4 tile(s) from the atlas spot |
| Kanto | Bill's Sea Cottage | `terralith:witch_hut` | [5, 47] | at its atlas spot, 1 tile(s) from the atlas spot |
| Kanto | Seafoam Islands (Articuno) | `cobbleverse:legendary/articuno` | [25, 40] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Tohjo Falls shrine | `cobblemon:ruins/ancient_dais_ruins` | [16, 33] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Route 26 lookout | `mega_showdown:observatory` | [17, 31] | at its atlas spot, 1 tile(s) from the atlas spot |
| Kanto | Indigo Plateau | `cobbleverse:kanto_league` | [6, 30] | Indigo Plateau complex: facing S (clockwise_90), west/north of the shared plaza, one pad height |
| Johto | Ilex Forest shrine | `cobbleverse:celebi_shrine` | [22, 15] | levelled pad r=20, blend 24, sunk 1 |
| Johto | Route 34 Day Care | `cobbleregions:daycare_route34` | [22, 16] | levelled pad r=22, blend 24, sunk 1 |
| Johto | Ruins of Alph (5) | `cobblemon:ruins/toppled_pillars_ruins` | [18, 18] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Sprout Tower | `cobbleregions:sprout_tower` | [13, 19] | levelled pad r=18, blend 24, sunk 1 |
| Johto | Embedded Tower | `terralith:mage_tower_winter` | [19, 6] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Lake of Rage lookout | `mega_showdown:observatory` | [6, 21] | levelled pad r=13, blend 24, sunk 1 |
| Johto | Safari Zone gate | `cobblemon:ruins/old_garden_ruins` | [17, 4] | levelled pad r=17, blend 24, sunk 1 |
| Johto | Mr. Pokémon's house | `terralith:valley_lodge` | [18, 20] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Moomoo Farm | `terralith:valley_lodge` | [11, 6] | levelled pad r=19, blend 24, sunk 1 |
| Kanto | Power Plant | `cobbleverse:legendary/zapdos` | [9, 50] | levelled pad r=23, blend 24, sunk 1 |
| Kanto | Mt. Ember | `cobbleverse:legendary/moltres` | [29, 34] | levelled pad r=25, blend 24, sunk 1 |
| Kanto | Route 5 Day Care | `cobbleregions:daycare_route5` | [8, 47] | levelled pad r=22, blend 24, sunk 1 |
| Kanto | Pokémon Mansion | `cobblemon:ruins/deserted_town_center_ruins` | [27, 35] | levelled pad r=21, blend 24, sunk 1 |
| Kanto | Lavender cemetery | `cobbleverse:crown_cemetery` | [10, 51] | levelled pad r=35, blend 24, sunk 1 |
| Kanto | Birth Island (Deoxys) | `cobbleverse:mythical/deoxys` | [28, 28] | levelled pad r=41, blend 32, sunk 3 |
| Kanto | Bill's Sea Cottage | `terralith:witch_hut` | [5, 47] | levelled pad r=11, blend 24, sunk 1 |
| Kanto | Seafoam Islands (Articuno) | `cobbleverse:legendary/articuno` | [25, 40] | levelled pad r=17, blend 24, sunk 2 |
| Johto | Tohjo Falls shrine | `cobblemon:ruins/ancient_dais_ruins` | [16, 33] | levelled pad r=17, blend 24, sunk 1 |
| Johto | Route 26 lookout | `mega_showdown:observatory` | [17, 31] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Granite Cave | `mega_showdown:mega_site` | [25, 8] | cavern floor, roof 18, depth 42 |
| Hoenn | Meteor Falls | `mega_showdown:megaroid` | [11, 9] | cavern floor, roof 18, depth 139 |
| Hoenn | Shoal Cave | `cobblemon:habitats/snowy_grotto` | [12, 33] | cavern floor, roof 20, depth 62 |
| Hoenn | Seafloor Cavern | `cobblemon:shipwreck_coves/submerged_shipwreck_cove` | [19, 32] | cavern floor, roof 44, depth 73 |
| Hoenn | New Mauville | `terralith:underground/old_refinery` | [16, 16] | cavern floor, roof 20, depth 58 |
| Hoenn | Desert Ruins surroundings (1) | `cobblemon:ruins/deserted_monument_ruins` | [10, 14] | cluster within 100 blocks of Desert Ruins surroundings |
| Hoenn | Mt. Chimney (Groudon) | `cobbleverse:legendary/groudon` | [11, 9] | moved off the roads and towns its lava would cover, 4 tile(s) from the atlas spot (anchor seabed, depth 2, centre True) |
| Hoenn | Mt. Chimney (Groudon) | `(crater lake)` | [11, 9] | round lake r=78, water 34 below the rim, 64-block slopes, 24 deep |
| Hoenn | Sealed Chamber | `repurposed_structures:temple_ocean` | [21, 20] | on open water (1 tiles clear), 1 tile(s) from the atlas spot (anchor seabed, depth 1) |
| Hoenn | Mt. Pyre | `cobbleverse:crown_cemetery` | [19, 19] | at its atlas spot |
| Hoenn | Weather Institute | `mega_showdown:observatory` | [11, 20] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Faraway Island (Mew) | `cobbleverse:mythical/mew` | [27, 17] | on an island, 1 tile(s) from the atlas spot |
| Hoenn | Meteor Falls (Jirachi) | `cobbleverse:mythical/jirachi` | [10, 9] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Southern Island | `cobbleverse:secret_garden` | [10, 39] | on open water (4 tiles clear), 17 tile(s) from the atlas spot (anchor sea, depth 35) |
| Hoenn | Abandoned Ship | `minecraft:shipwreck` | [27, 13] | on open water (1 tiles clear), 3 tile(s) from the atlas spot |
| Hoenn | Route 113 ash ruins | `cobblemon:ruins/toppled_pillars_ruins` | [9, 13] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 118 garden | `cobblemon:ruins/old_garden_ruins` | [14, 20] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 119 lookout | `mega_showdown:observatory` | [13, 20] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Berry Master's garden | `cobblemon:ruins/old_garden_ruins` | [17, 20] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` | [12, 9] | beside Lavaridge |
| Hoenn | Lavaridge hot springs (2) | `cobblemon:habitats/thermal_crevices` | [11, 10] | cluster within 40 blocks of Lavaridge hot springs |
| Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` | [12, 32] | beside Mossdeep |
| Hoenn | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [23, 31] | on an island, 1 tile(s) from the atlas spot |
| Hoenn | Magma Hideout (1) | `cobblemon:ruins/hidden_bunker_ruins` | [9, 11] | cluster within 200 blocks of Magma Hideout |
| Hoenn | Team Aqua Hideout | `cobblemon:ruins/hidden_bunker_ruins` | [9, 19] | beside Lilycove |
| Hoenn | Safari Zone | `cobblemon:habitats/freshwater_pond` | [17, 21] | beside Lilycove |
| Hoenn | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [18, 19] | cluster within 160 blocks of Safari Zone |
| Hoenn | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [18, 20] | cluster within 160 blocks of Safari Zone |
| Hoenn | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [17, 22] | cluster within 160 blocks of Safari Zone |
| Hoenn | Mirage Tower (1) | `cobblemon:ruins/sunscorched_gimmi_tower` | [13, 13] | cluster within 160 blocks of Mirage Tower |
| Hoenn | Desert Ruins Route 111 | `cobbleverse:legendary/regirock` | [11, 14] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Island Cave | `cobbleverse:legendary/regice` | [29, 4] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Ancient Tomb Route 120 | `cobbleverse:legendary/registeel` | [10, 19] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | League / Victory Road | `cobbleverse:hoenn_league` | [15, 37] | levelled pad r=82, blend 32, sunk 1 |
| Hoenn | Route 117 Day Care | `cobbleregions:daycare_route117` | [14, 13] | levelled pad r=22, blend 24, sunk 1 |
| Hoenn | Mt. Pyre | `cobbleverse:crown_cemetery` | [19, 19] | levelled pad r=35, blend 24, sunk 1 |
| Hoenn | Weather Institute | `mega_showdown:observatory` | [11, 20] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Faraway Island (Mew) | `cobbleverse:mythical/mew` | [27, 17] | levelled pad r=29, blend 24, sunk 2 |
| Hoenn | Meteor Falls (Jirachi) | `cobbleverse:mythical/jirachi` | [10, 9] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Route 113 ash ruins | `cobblemon:ruins/toppled_pillars_ruins` | [9, 13] | levelled pad r=19, blend 24, sunk 1 |
| Hoenn | Route 118 garden | `cobblemon:ruins/old_garden_ruins` | [14, 20] | levelled pad r=17, blend 24, sunk 1 |
| Hoenn | Route 119 lookout | `mega_showdown:observatory` | [13, 20] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Berry Master's garden | `cobblemon:ruins/old_garden_ruins` | [17, 20] | levelled pad r=17, blend 24, sunk 1 |
| Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` | [12, 9] | levelled pad r=22, blend 24, sunk 3 |
| Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` | [12, 32] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [23, 31] | levelled pad r=26, blend 24, sunk 1 |
| Sinnoh | Solaceon Ruins | `minecraft:stronghold` | [24, 24] | replaces the Solaceon Ruins cavern (anchor buried, depth 6, without ['minecraft:shpr']) |
| Sinnoh | Stark Mountain | `legendarymonuments:stark_mountain` | [8, 27] | cavern floor, roof 14, depth 238, sunk 4 |
| Sinnoh | Iron Island | `cobblemon:ruins/hidden_bunker_ruins` | [17, 8] | cavern floor, roof 23, depth 54 |
| Sinnoh | Grand Underground · southeast sector | `cobblemon:habitats/lush_cenote` | [31, 24] | cavern floor, roof 25, depth 111 |
| Sinnoh | Grand Underground · northeast sector | `cobblemon:habitats/thermal_crevices` | [12, 26] | cavern floor, roof 12, depth 78 |
| Sinnoh | Grand Underground · northern sector | `cobblemon:habitats/snowy_grotto` | [10, 15] | cavern floor, roof 20, depth 190 |
| Sinnoh | Sea Temple (Manaphy) | `cobbleverse:mythical/manaphy` | [9, 34] | on open water (4 tiles clear), 24 tile(s) from the atlas spot |
| Sinnoh | Old Chateau | `minecraft:mansion` | [18, 11] | at its atlas spot, 2 tile(s) from the atlas spot |
| Sinnoh | Rock Peak Ruins | `cobbleverse:split_decision_temple` | [10, 27] | at its atlas spot, 2 tile(s) from the atlas spot |
| Sinnoh | Iceberg Ruins | `cobblemon:ruins/frozen_altar_ruins` | [14, 17] | at its atlas spot |
| Sinnoh | Ramanas Park | `cobblemon:ruins/old_garden_ruins` | [32, 14] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Ramanas Park (2) | `cobbleregions:dyna_tree` | [32, 12] | cluster within 120 blocks of Ramanas Park |
| Sinnoh | Newmoon Island | `cobblemon:ruins/old_garden_ruins` | [8, 7] | on an island, 2 tile(s) from the atlas spot |
| Sinnoh | Eterna dragon statue | `cobblemon:ruins/fallen_statue_ruins` | [15, 19] | beside Eterna |
| Sinnoh | Celestic shrine | `cobblemon:ruins/ancient_dais_ruins` | [13, 19] | beside Celestic |
| Sinnoh | Great Marsh | `cobblemon:habitats/freshwater_pond` | [31, 23] | at its atlas spot, 2 tile(s) from the atlas spot |
| Sinnoh | Great Marsh (2) | `cobblemon:habitats/berry_patch` | [32, 21] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Great Marsh (3) | `cobblemon:habitats/lush_peat_bog` | [32, 25] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Great Marsh (4) | `minecraft:abandoned_camp_swamp` | [33, 23] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Hotel Grand Lake garden | `cobblemon:ruins/old_garden_ruins` | [27, 27] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Hotel Grand Lake garden (2) | `terralith:valley_lodge` | [26, 26] | cluster within 60 blocks of Hotel Grand Lake garden |
| Sinnoh | Route 222 ruins | `cobblemon:ruins/toppled_pillars_ruins` | [26, 29] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Route 229 shrine | `cobblemon:ruins/ancient_dais_ruins` | [12, 25] | at its atlas spot, 3 tile(s) from the atlas spot |
| Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` | [32, 13] | beside Oreburgh (anchor ground, depth 1) |
| Sinnoh | Oreburgh Mine (2) | `repurposed_structures:mineshaft_stone` | [31, 12] | cluster within 60 blocks of Oreburgh Mine (anchor buried, depth 8) |
| Sinnoh | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [18, 23] | beside Fight Area |
| Sinnoh | Floaroma Meadow | `cobblemon:habitats/pinkflowerbed_clearing` | [17, 8] | beside Floaroma |
| Sinnoh | Fuego Ironworks | `terralith:underground/old_refinery` | [23, 13] | beside Floaroma (anchor ground, depth 1) |
| Sinnoh | Pokémon Mansion | `repurposed_structures:mansion_oak` | [28, 19] | at its atlas spot, 2 tile(s) from the atlas spot |
| Sinnoh | Pokémon Mansion (2) | `cobblemon:habitats/flowerbed_clearing` | [27, 18] | cluster within 100 blocks of Pokémon Mansion |
| Sinnoh | Great Marsh observatory | `mega_showdown:observatory` | [26, 27] | beside Pastoria |
| Sinnoh | Spear Pillar | `cobbleverse:spear_pillar` | [12, 16] | levelled pad r=64, blend 24, sunk 1 |
| Sinnoh | Snowpoint Temple | `cobbleverse:snowpoint_temple` | [8, 13] | levelled pad r=29, blend 24, sunk 2 |
| Sinnoh | Pokémon League | `cobbleverse:sinnoh_league` | [18, 32] | levelled pad r=52, blend 32, sunk 1 |
| Sinnoh | Valley Windworks | `cobbleverse:wind_plant` | [20, 13] | levelled pad r=40, blend 24, sunk 2 |
| Sinnoh | Sea Temple (Manaphy) | `cobbleverse:mythical/manaphy` | [9, 34] | levelled pad r=16, blend 24, sunk 2 |
| Sinnoh | Old Chateau | `minecraft:mansion` | [18, 11] | levelled pad r=53, blend 32, sunk 1 |
| Sinnoh | Rock Peak Ruins | `cobbleverse:split_decision_temple` | [10, 27] | levelled pad r=32, blend 24, sunk 2 |
| Sinnoh | Iceberg Ruins | `cobblemon:ruins/frozen_altar_ruins` | [14, 17] | levelled pad r=20, blend 24, sunk 1 |
| Sinnoh | Ramanas Park | `cobblemon:ruins/old_garden_ruins` | [32, 14] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Ramanas Park (2) | `cobbleregions:dyna_tree` | [32, 12] | levelled pad r=37, blend 24, sunk 1 |
| Sinnoh | Newmoon Island | `cobblemon:ruins/old_garden_ruins` | [8, 7] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Eterna dragon statue | `cobblemon:ruins/fallen_statue_ruins` | [15, 19] | levelled pad r=14, blend 24, sunk 11 |
| Sinnoh | Celestic shrine | `cobblemon:ruins/ancient_dais_ruins` | [13, 19] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Hotel Grand Lake garden | `cobblemon:ruins/old_garden_ruins` | [27, 27] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Hotel Grand Lake garden (2) | `terralith:valley_lodge` | [26, 26] | levelled pad r=19, blend 24, sunk 1 |
| Sinnoh | Route 222 ruins | `cobblemon:ruins/toppled_pillars_ruins` | [26, 29] | levelled pad r=19, blend 24, sunk 1 |
| Sinnoh | Route 229 shrine | `cobblemon:ruins/ancient_dais_ruins` | [12, 25] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` | [32, 13] | levelled pad r=10, blend 24, sunk 1 |
| Sinnoh | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [18, 23] | levelled pad r=26, blend 24, sunk 1 |
| Sinnoh | Fuego Ironworks | `terralith:underground/old_refinery` | [23, 13] | levelled pad r=15, blend 24, sunk 2 |
| Sinnoh | Pokémon Mansion | `repurposed_structures:mansion_oak` | [28, 19] | levelled pad r=47, blend 32, sunk 1 |
| Sinnoh | Great Marsh observatory | `mega_showdown:observatory` | [26, 27] | levelled pad r=13, blend 24, sunk 1 |
| Unova | Mistralton Cave | `cobblemon:ruins/unstable_cave_ruins` | [18, 14] | cavern floor, roof 18, depth 77 |
| Unova | Giant Chasm | `cobbleverse:crown_spire` | [11, 32] | cavern floor, roof 42, depth 101 |
| Unova | Clay Tunnel | `cobblemon:ruins/deserted_monument_ruins` | [18, 15] | cavern floor, roof 12, depth 68 |
| Unova | Relic Castle | `repurposed_structures:mansion_desert` | [24, 21] | cavern floor, roof 36, depth 69 |
| Unova | Floccesy Ranch | `cobblemon:ruins/old_garden_ruins` | [24, 10] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Relic Castle ruins | `cobblemon:ruins/deserted_town_center_ruins` | [25, 21] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Relic Castle ruins (2) | `cobblemon:ruins/deserted_monument_ruins` | [25, 19] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Relic Castle ruins (3) | `cobblemon:ruins/sunscorched_shaded_ruins` | [25, 23] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Relic Castle ruins (4) | `cobblemon:ruins/deserted_tower_ruins` | [27, 21] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Dragonspiral Tower | `terralith:mage_tower_summer` | [9, 13] | at its atlas spot, 1 tile(s) from the atlas spot (anchor ground, depth 1) |
| Unova | Celestial Tower | `cobblemon:ruins/temperate_gimmi_tower` | [13, 10] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Abundant Shrine | `cobblemon:ruins/ancient_dais_ruins` | [18, 30] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Abundant Shrine (2) | `cobblemon:habitats/freshwater_pond` | [17, 31] | cluster within 40 blocks of Abundant Shrine |
| Unova | Entralink | `mega_showdown:wishing_weald` | [16, 22] | at its atlas spot |
| Unova | Strange House | `terralith:witch_hut` | [18, 29] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | P2 Laboratory | `mega_showdown:observatory` | [32, 28] | on an island, 4 tile(s) from the atlas spot |
| Unova | Rumination Field | `cobblemon:ruins/toppled_pillars_ruins` | [24, 30] | at its atlas spot, 2 tile(s) from the atlas spot |
| Unova | Victory Road Trial Chamber | `minecraft:trial_chambers` | [9, 28] | at its atlas spot, 1 tile(s) from the atlas spot (anchor buried, depth 10) |
| Unova | Twist Mountain mine | `repurposed_structures:mineshaft_icy` | [15, 14] | at its atlas spot, 1 tile(s) from the atlas spot (anchor buried, depth 8) |
| Unova | N's Castle | `repurposed_structures:mansion_snowy` | [6, 27] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Dreamyard | `terralith:underground/old_refinery` | [25, 33] | at its atlas spot, 2 tile(s) from the atlas spot (anchor ground, depth 1) |
| Unova | Floccesy Ranch | `cobblemon:ruins/old_garden_ruins` | [24, 10] | levelled pad r=17, blend 24, sunk 1 |
| Unova | Relic Castle ruins | `cobblemon:ruins/deserted_town_center_ruins` | [25, 21] | levelled pad r=21, blend 24, sunk 1 |
| Unova | Relic Castle ruins (3) | `cobblemon:ruins/sunscorched_shaded_ruins` | [25, 23] | levelled pad r=18, blend 24, sunk 1 |
| Unova | Dragonspiral Tower | `terralith:mage_tower_summer` | [9, 13] | levelled pad r=19, blend 24, sunk 1 |
| Unova | Abundant Shrine | `cobblemon:ruins/ancient_dais_ruins` | [18, 30] | levelled pad r=17, blend 24, sunk 1 |
| Unova | Entralink | `mega_showdown:wishing_weald` | [16, 22] | levelled pad r=22, blend 24, sunk 1 |
| Unova | Strange House | `terralith:witch_hut` | [18, 29] | levelled pad r=11, blend 24, sunk 1 |
| Unova | P2 Laboratory | `mega_showdown:observatory` | [32, 28] | levelled pad r=13, blend 24, sunk 1 |
| Unova | Rumination Field | `cobblemon:ruins/toppled_pillars_ruins` | [24, 30] | levelled pad r=19, blend 24, sunk 1 |
| Unova | N's Castle | `repurposed_structures:mansion_snowy` | [6, 27] | levelled pad r=47, blend 32, sunk 1 |
| Unova | Dreamyard | `terralith:underground/old_refinery` | [25, 33] | levelled pad r=15, blend 24, sunk 2 |

Random copies of these are banned (structures.legendaryPatterns). Anything not placed (other legendaries, Unova sites, Mew, Jirachi, Deoxys, Manaphy, Darkrai…) still spawns normally where the pack puts it.

## Ground heights (lowlands lowered, mountains kept)

Approximate ground Y (the middle of each tile elevation level) of land below the mountain bands (old level < 6), old → new.

| Landmass | Tiles | p25 | Median | p75 | p90 |
|---|---|---|---|---|---|
| Kanto + Johto | 566 | 79 → 70 | 91 → 79 | 107 → 107 | 127 → 127 |
| Hoenn | 193 | 70 → 64 | 79 → 70 | 91 → 91 | 107 → 107 |
| Sinnoh | 405 | 79 → 70 | 91 → 70 | 91 → 91 | 107 → 107 |
| Unova | 652 | 79 → 70 | 91 → 70 | 91 → 91 | 107 → 107 |

## Biome smoothing (SMOOTHING)

### Kanto + Johto

Patches 131 → 84, median 2 → 3.0 tiles, largest 25 → 26, under the minimum patch 119 → 67.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `terralith:forested_highlands` | 58 | 10 | 50 | 3 |  |
| `terralith:rocky_mountains` | 46 | 8 | 28 | 4 |  |
| `minecraft:taiga` | 34 | 4 | 41 | 2 |  |
| `minecraft:forest` | 34 | 13 | 25 | 7 |  |
| `minecraft:plains` | 23 | 5 | 19 | 4 |  |
| `minecraft:old_growth_pine_taiga` | 19 | 1 | 19 | 1 |  |
| `minecraft:birch_forest` | 19 | 9 | 10 | 5 |  |
| `terralith:valley_clearing` | 18 | 5 | 11 | 3 |  |
| `terralith:temperate_highlands` | 17 | 2 | 17 | 2 |  |
| `minecraft:flower_forest` | 13 | 6 | 16 | 5 |  |
| `terralith:shrubland` | 11 | 3 | 13 | 1 |  |
| `minecraft:sunflower_plains` | 10 | 8 | 7 | 3 |  |
| `terralith:steppe` | 9 | 3 | 9 | 1 |  |
| `minecraft:meadow` | 9 | 4 | 14 | 2 |  |
| `minecraft:snowy_slopes` | 7 | 2 | 9 | 2 |  |
| `minecraft:old_growth_birch_forest` | 7 | 1 | 9 | 1 |  |
| `terralith:lavender_forest` | 7 | 4 | 9 | 2 |  |
| `terralith:alpine_grove` | 6 | 1 | 9 | 1 |  |
| `minecraft:grove` | 6 | 2 | 9 | 2 |  |
| `terralith:blooming_valley` | 6 | 2 | 8 | 1 |  |
| `minecraft:windswept_hills` | 6 | 1 | 7 | 1 |  |
| `minecraft:dark_forest` | 6 | 2 | 5 | 1 |  |
| `terralith:lush_valley` | 5 | 2 | 6 | 1 |  |
| `minecraft:stony_peaks` | 5 | 4 | 9 | 4 |  |
| `terralith:volcanic_peaks` | 4 | 2 | 4 | 2 |  |
| `minecraft:cherry_grove` | 4 | 3 | 9 | 1 |  |
| `terralith:cold_shrubland` | 4 | 2 | 16 | 1 |  |
| `minecraft:mushroom_fields` | 4 | 1 | 9 | 2 |  |
| `terralith:yosemite_cliffs` | 4 | 1 | 5 | 1 |  |
| `minecraft:ice_spikes` | 4 | 1 | 4 | 1 |  |
| `minecraft:snowy_taiga` | 3 | 2 | 3 | 1 |  |
| `minecraft:dappled_forest` | 3 | 2 | 3 | 1 |  |
| `terralith:orchid_swamp` | 2 | 1 | 2 | 1 |  |
| `minecraft:windswept_forest` | 2 | 1 | 2 | 1 |  |
| `minecraft:jagged_peaks` | 2 | 1 | 2 | 1 |  |
| `terralith:sakura_valley` | 2 | 1 | 2 | 1 |  |
| `minecraft:savanna` | 2 | 1 | 2 | 1 |  |
| `terralith:brushland` | 2 | 1 | 1 | 1 |  |
| `terralith:bryce_canyon` | 1 | 1 | 1 | 1 |  |
| `minecraft:desert` | 1 | 1 | 1 | 1 |  |
| `terralith:birch_taiga` | 1 | 1 | 1 | 1 |  |
| `terralith:lavender_valley` | 1 | 1 | 1 | 1 |  |
| `terralith:blooming_plateau` | 1 | 1 | 1 | 1 |  |
| `terralith:white_cliffs` | 1 | 1 | 1 | 1 |  |
| `minecraft:old_growth_spruce_taiga` | 1 | 1 | 1 | 1 |  |
| `terralith:sakura_grove` | 1 | 1 | 1 | 1 |  |
| `minecraft:pale_garden` | 1 | 1 | 1 | 1 |  |

### Hoenn

Patches 31 → 27, median 2 → 2 tiles, largest 9 → 10, under the minimum patch 30 → 25.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 11 | 6 | 9 | 5 |  |
| `terralith:forested_highlands` | 9 | 1 | 10 | 1 |  |
| `minecraft:plains` | 8 | 4 | 7 | 3 |  |
| `minecraft:windswept_savanna` | 8 | 4 | 7 | 3 |  |
| `terralith:cloud_forest` | 6 | 1 | 6 | 1 |  |
| `minecraft:dark_forest` | 6 | 1 | 9 | 2 |  |
| `terralith:ashen_savanna` | 5 | 2 | 5 | 2 |  |
| `minecraft:desert` | 5 | 1 | 9 | 1 |  |
| `minecraft:jungle` | 5 | 4 | 2 | 2 | shrank by more than half |
| `terralith:rocky_jungle` | 3 | 1 | 2 | 1 |  |
| `minecraft:sparse_jungle` | 3 | 2 | 3 | 2 |  |
| `terralith:hot_shrubland` | 2 | 1 | 2 | 1 |  |
| `terralith:volcanic_peaks` | 1 | 1 | 1 | 1 |  |
| `terralith:lush_valley` | 1 | 1 | 1 | 1 |  |
| `minecraft:mangrove_swamp` | 1 | 1 | 1 | 1 |  |

### Sinnoh

Patches 111 → 77, median 2 → 3 tiles, largest 16 → 14, under the minimum patch 105 → 66.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 46 | 8 | 30 | 6 |  |
| `terralith:forested_highlands` | 18 | 8 | 12 | 4 |  |
| `terralith:rocky_mountains` | 17 | 8 | 9 | 4 |  |
| `minecraft:old_growth_birch_forest` | 16 | 4 | 8 | 2 |  |
| `minecraft:old_growth_pine_taiga` | 15 | 5 | 11 | 3 |  |
| `minecraft:taiga` | 14 | 6 | 9 | 1 |  |
| `minecraft:birch_forest` | 14 | 3 | 9 | 1 |  |
| `minecraft:swamp` | 13 | 2 | 13 | 2 |  |
| `minecraft:snowy_plains` | 12 | 6 | 6 | 2 |  |
| `minecraft:plains` | 11 | 3 | 11 | 1 |  |
| `minecraft:snowy_slopes` | 10 | 4 | 9 | 2 |  |
| `minecraft:old_growth_spruce_taiga` | 10 | 2 | 8 | 1 |  |
| `minecraft:meadow` | 8 | 2 | 9 | 2 |  |
| `terralith:steppe` | 7 | 1 | 9 | 1 |  |
| `terralith:birch_taiga` | 7 | 4 | 9 | 3 |  |
| `terralith:valley_clearing` | 7 | 2 | 9 | 3 |  |
| `terralith:red_oasis` | 7 | 2 | 12 | 2 |  |
| `minecraft:beach` | 6 | 2 | 9 | 2 |  |
| `minecraft:snowy_taiga` | 6 | 3 | 10 | 1 |  |
| `terralith:shield` | 6 | 3 | 9 | 2 |  |
| `terralith:shrubland` | 6 | 1 | 12 | 2 |  |
| `terralith:snowy_badlands` | 4 | 1 | 10 | 1 |  |
| `terralith:siberian_taiga` | 4 | 1 | 9 | 2 |  |
| `minecraft:windswept_gravelly_hills` | 4 | 2 | 9 | 2 |  |
| `terralith:temperate_highlands` | 4 | 3 | 9 | 3 |  |
| `terralith:ice_marsh` | 4 | 1 | 9 | 1 |  |
| `minecraft:desert` | 3 | 1 | 3 | 1 |  |
| `minecraft:flower_forest` | 3 | 3 | 6 | 1 |  |
| `terralith:moonlight_valley` | 3 | 1 | 3 | 1 |  |
| `terralith:snowy_cherry_grove` | 3 | 1 | 3 | 1 |  |
| `terralith:blooming_valley` | 3 | 2 | 4 | 2 |  |
| `terralith:wintry_forest` | 3 | 2 | 3 | 1 |  |
| `terralith:wintry_lowlands` | 3 | 1 | 6 | 1 |  |
| `terralith:ashen_savanna` | 3 | 2 | 3 | 2 |  |
| `minecraft:ice_spikes` | 3 | 1 | 3 | 1 |  |
| `minecraft:stony_peaks` | 3 | 2 | 3 | 2 |  |
| `minecraft:jagged_peaks` | 2 | 1 | 2 | 1 |  |
| `terralith:volcanic_peaks` | 2 | 1 | 2 | 1 |  |
| `minecraft:frozen_peaks` | 2 | 1 | 2 | 1 |  |
| `terralith:glacial_chasm` | 2 | 1 | 2 | 1 |  |
| `minecraft:pale_garden` | 2 | 1 | 2 | 1 |  |
| `minecraft:jungle` | 1 | 1 | 1 | 1 |  |
| `terralith:snowy_shield` | 1 | 1 | 1 | 1 |  |
| `minecraft:dark_forest` | 1 | 1 | 1 | 1 |  |

### Unova

Patches 84 → 49, median 3.0 → 6 tiles, largest 48 → 60, under the minimum patch 71 → 27.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:taiga` | 89 | 4 | 108 | 2 |  |
| `minecraft:forest` | 69 | 20 | 38 | 5 |  |
| `terralith:rocky_mountains` | 41 | 3 | 31 | 2 |  |
| `minecraft:plains` | 36 | 11 | 22 | 6 |  |
| `terralith:forested_highlands` | 33 | 3 | 33 | 2 |  |
| `minecraft:old_growth_pine_taiga` | 31 | 5 | 22 | 2 |  |
| `minecraft:meadow` | 19 | 3 | 13 | 1 |  |
| `minecraft:windswept_forest` | 18 | 3 | 22 | 2 |  |
| `minecraft:flower_forest` | 16 | 1 | 19 | 1 |  |
| `minecraft:old_growth_spruce_taiga` | 14 | 1 | 17 | 1 |  |
| `minecraft:birch_forest` | 10 | 2 | 19 | 1 |  |
| `terralith:valley_clearing` | 10 | 1 | 9 | 1 |  |
| `terralith:lush_valley` | 8 | 1 | 9 | 1 |  |
| `minecraft:desert` | 7 | 3 | 9 | 2 |  |
| `minecraft:dappled_forest` | 7 | 1 | 9 | 1 |  |
| `minecraft:old_growth_birch_forest` | 6 | 3 | 14 | 1 |  |
| `terralith:volcanic_peaks` | 6 | 1 | 6 | 1 |  |
| `minecraft:windswept_hills` | 5 | 1 | 13 | 2 |  |
| `terralith:brushland` | 5 | 2 | 10 | 1 |  |
| `terralith:amethyst_canyon` | 5 | 1 | 9 | 1 |  |
| `minecraft:snowy_taiga` | 3 | 1 | 6 | 1 |  |
| `minecraft:sunflower_plains` | 3 | 2 | 3 | 1 |  |
| `minecraft:dark_forest` | 3 | 1 | 3 | 1 |  |
| `terralith:arid_highlands` | 2 | 1 | 2 | 1 |  |
| `minecraft:badlands` | 1 | 1 | 1 | 1 |  |
| `minecraft:beach` | 1 | 1 | 1 | 1 |  |
| `terralith:shrubland` | 1 | 1 | 1 | 1 |  |
| `terralith:ancient_sands` | 1 | 1 | 1 | 1 |  |
| `terralith:desert_oasis` | 1 | 1 | 1 | 1 |  |
| `minecraft:swamp` | 1 | 1 | 1 | 1 |  |
| `terralith:ice_marsh` | 1 | 1 | 1 | 1 |  |
| `terralith:sakura_grove` | 1 | 1 | 1 | 1 |  |
| `minecraft:wooded_badlands` | 1 | 1 | 1 | 1 |  |

## Biome substitutions (COBBLEVERSE replaces these Terralith biomes)

- `terralith:haze_mountain` → `terralith:alpine_highlands` (1 tiles)
- `terralith:tropical_jungle` → `minecraft:jungle` (1 tiles)

## Not converted

- Kanto: Safari Zone cluster: free land for only 2 of 3 pieces (minecraft:abandoned_camp_swamp).
- Hoenn: Desert Ruins surroundings cluster: free land for only 1 of 2 pieces (cobblemon:ruins/deserted_gimmi_tower).
- Hoenn: Mossdeep Space Center cluster: free land for only 0 of 1 pieces (mega_showdown:observatory).
- Hoenn: Route 103 lookout: its site ('route_end', 'Route 103 west', -1) isn't in the atlas or has no free land.
- Sinnoh: Floaroma Meadow cluster: free land for only 0 of 2 pieces (cobblemon:habitats/sunflowerbed_clearing, cobblemon:habitats/flowerbed_clearing).
- Sinnoh: Route 218 lookout: its site ('route_end', 'Route 218', -1) isn't in the atlas or has no free land.
- Cave biomes (ice, sulfur, dripstone…) from the atlas underground layer: Cobble Regions leaves cave biomes natural.
- Skylands layer: Cobble Regions scatters its own sky islands; COBBLEVERSE replaces the Terralith skylands biomes anyway.
- Caverns have no connecting tunnel unless a tunnel route runs into them; reach them by digging until entrances are added.
- Non-structure landmarks (Safari Zones, forests, deserts) are biome areas only.

## Warnings

- Kanto + Johto: Lake at Y 82 (radius 78) has its middle under a town footprint; it is left out (T-12).
- Johto: Dragon’s Den: its entrance line doesn't run from the cavern to open land; mouth searched for instead.
- Johto: Mt. Silver: its entrance line doesn't run from the cavern to open land; mouth searched for instead.
- Johto: Ruins of Alph · chambers: no land within 11 tiles of the cavern for an entrance passage near a route; it stays unreachable.
- Kanto: Tohjo Falls: its entrance line doesn't run from the cavern to open land; mouth searched for instead.
- Kanto: Underground Path · Routes 5–6: access target '=Route 5–6 (2)' not found; nearest road used.
- Johto: biome fix 'Mt. Silver summit' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Johto: biome fix 'Mt. Silver groves' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Johto: biome fix 'Bellchime Trail autumn woods' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Route 1' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Mt. Ember' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Indigo Plateau' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Lavender pale garden' covers only 1 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Route 24-25 flowers' covers only 1 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Cerulean north birch taiga' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Kanto Safari Zone' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Kanto: biome fix 'Route 8 lavender fields' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Hoenn: crater at (11, 9): its lava still covers 2 road/town tile(s); no spot within 4 tiles of (10, 13) is clear
- Hoenn: Granite Cave: no mouth within reach of 'town:Dewford' (access); nearest road used.
- Hoenn: Fiery Path / Mt. Chimney depths: its entrance line doesn't run from the cavern to open land; mouth searched for instead.
- Hoenn: Cave of Origin: its entrance line doesn't run from the cavern to open land; mouth searched for instead.
- Hoenn: Scorched Slab: no mouth within reach of 'Route 120–121' (access); nearest road used.
- Hoenn: biome fix 'Routes 101-103 grass' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Hoenn: biome fix 'Route 110 grass' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Hoenn: biome fix 'Route 113 and Fallarbor ash' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Hoenn: biome fix 'Mt. Chimney east flank' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Hoenn: biome fix 'Mt. Chimney crater' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Hoenn: biome fix 'Route 114 rocky hills' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: no room for Mt. Coronet / Spear Pillar path beside Spear Pillar.
- Sinnoh: Iron Island: no mouth within reach of 'island' (access); nearest road used.
- Sinnoh: Grand Underground · central sector: no land within 14 tiles of the cavern for an entrance passage near a route; it stays unreachable.
- Sinnoh: Grand Underground · northwest sector: no land within 13 tiles of the cavern for an entrance passage near a route; it stays unreachable.
- Sinnoh: biome fix 'Great Marsh' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: biome fix 'Eterna Forest' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: biome fix 'Oreburgh rim rock' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: biome fix 'Coronet north summit' covers only 2 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: biome fix 'Snowpoint wintry lowland' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: biome fix 'Victory Road foot' covers only 0 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Unova: biome fix 'Icirrus marsh and Route 8' covers only 1 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Unova: biome fix 'Lostlorn Forest' covers only 3 land tiles (under 4, a speck at this scale): enlarge its shape or mark it 'small' (G1).

## Notes

- Johto: route 40–41 (water) → 40–41 (water) (stretches).
- Kanto: route 24–25 (land) → 24–25 (bridge) (stretches).
- Kanto: route 12–15 (bridge) → 12–15 (bridge) (stretches).
- Hoenn: route 104 (land) → 104 (land) (stretches).
- Hoenn: route 114–115 (land) → 114–115 (land) (stretches).
- Hoenn: route 116 / Rusturf (tunnel) → 116 (land), 116 / Rusturf (tunnel) (stretches).
- Hoenn: route 118 (bridge) → 118 (land) (stretches).
- Hoenn: route 122 (water) → 122 (water) (stretches).
- Hoenn: route 123 (land) → 123 (land) (stretches).
- Hoenn: route 127–128 (water) → 127–128 (water), 127–128 (2) (land) (stretches).
- Hoenn: route Victory Road (tunnel) → Victory Road (land), Victory Road (tunnel), Victory Road (2) (land) (stretches).
- Sinnoh: route 201 (land) → 201 (land) (stretches).
- Sinnoh: route 218 (bridge) → 218 (land) (stretches).
- Sinnoh: route 219–221 (water) → 219–220 (water), 221 (land) (stretches).
- Sinnoh: route 223 / Victory Road (water) → 223 (water), 223 (land), 223 / Victory Road (tunnel), 223 (2) (land) (stretches).
- Unova: route Skyarrow Bridge (bridge) → Pinwheel Forest (land), Skyarrow Bridge (bridge), Skyarrow Bridge / Castelia (land) (stretches).
- Unova: route 5 / Driftveil bridge (bridge) → 5 (land), Driftveil Drawbridge (bridge), 5 / Driftveil (land) (stretches).
- Unova: route 7 / Twist Mountain (tunnel) → 7 (land), 7 / Twist Mountain (tunnel) (stretches).
- Unova: route 8–9 / Tubeline (bridge) → 8 (land), Tubeline Bridge (bridge), 9 (land) (stretches).
- Unova: route 11 / Village Bridge (bridge) → 11 (land), Village Bridge (bridge), 12 (land) (stretches).
- Unova: route 15 / Marvelous Bridge (bridge) → 15 (land), Marvelous Bridge (bridge), 16 (land) (stretches).
- Unova: route 17–18 (water) → 17–18 (water) (stretches).
- Unova: route 10 (land) → 10 (land), 10 / bridge (bridge), 10 / Victory Road (land) (stretches).
- Unova: coast fix 'Castelia south shore': 188 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Driftveil bay': 7 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Virbank waterfront': 5 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Route 21 sea and Undella Bay': 131 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Kanto + Johto: narrow (1-2 tile) water line of 13 atlas tiles (atlas rows 12-23, cols 119-120) converted to a river.
- Kanto + Johto: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 36-39, cols 12-13) converted to a river.
- Kanto + Johto: 1 thin water strips turned into river lines.
- Kanto + Johto: smoothed 17 single-tile biome specks.
- Kanto + Johto: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (7 tiles added, 22 removed).
- Kanto + Johto: island towns kept on their islands when crowded towns spread: Cinnabar.
- Johto: New Bark nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Cherrygrove at this scale.
- Johto: Cherrygrove nudged +1 rows, -1 columns (tiles) to keep 2 tiles of road from New Bark at this scale.
- Johto: Violet nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Cherrygrove at this scale.
- Johto: Azalea nudged +1 rows, +0 columns (tiles) to keep 2 tiles of road from Goldenrod at this scale.
- Johto: Goldenrod nudged -2 rows, +0 columns (tiles) to keep 2 tiles of road from Azalea at this scale.
- Johto: Ecruteak nudged -1 rows, -1 columns (tiles) to keep 2 tiles of road from Mahogany at this scale.
- Johto: Olivine nudged -1 rows, -2 columns (tiles) to keep 2 tiles of road from Cianwood at this scale.
- Johto: Cianwood nudged +1 rows, +0 columns (tiles) to keep 2 tiles of road from Olivine at this scale.
- Johto: Mahogany nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Ecruteak at this scale.
- Johto: Blackthorn nudged +0 rows, +1 columns (tiles) along with the crowded towns spread around it at this scale.
- Kanto: Pallet nudged -1 rows, +0 columns (tiles) to keep 2 tiles of road from Viridian at this scale.
- Kanto: Viridian nudged -3 rows, -4 columns (tiles) to keep a tile of open ground from Celadon at this scale.
- Kanto: Pewter nudged -2 rows, -4 columns (tiles) to keep a tile of open ground from Celadon at this scale.
- Kanto: Cerulean nudged -4 rows, +0 columns (tiles) to keep 2 tiles of road from Saffron at this scale.
- Kanto: Lavender nudged +0 rows, +5 columns (tiles) to keep 2 tiles of road from Saffron at this scale.
- Kanto: Vermilion nudged +3 rows, +0 columns (tiles) to keep 2 tiles of road from Saffron at this scale.
- Kanto: Celadon nudged -1 rows, -2 columns (tiles) to keep 2 tiles of road from Saffron at this scale.
- Kanto: Saffron nudged -1 rows, +3 columns (tiles) to keep 2 tiles of road from Celadon at this scale.
- Kanto: Fuchsia nudged +2 rows, +0 columns (tiles) along with the crowded towns spread around it at this scale.
- Johto: land extension Lake of Rage north woods: 0 tiles raised to meet it.
- Johto: land extension Lake of Rage north woods: 17 tiles of minecraft:forest added (LAND_EXTENSIONS).
- Kanto: land extension Seafoam Islands west: 0 tiles raised to meet it.
- Kanto: land extension Seafoam Islands west: 2 tiles of minecraft:ice_spikes added (LAND_EXTENSIONS).
- Kanto: land extension Seafoam Islands east: 0 tiles raised to meet it.
- Kanto: land extension Seafoam Islands east: 2 tiles of minecraft:ice_spikes added (LAND_EXTENSIONS).
- Kanto: land extension Mushroom isle: 0 tiles raised to meet it.
- Kanto: land extension Mushroom isle: 4 tiles of minecraft:mushroom_fields added (LAND_EXTENSIONS).
- Johto: ridge 'Stony peaks by Victory Road': 11 tiles raised (to level 8 inside, one level less per tile around it) (ELEVATION_FIXES).
- Johto: Goldenrod uses the city build goldenrod instead of its village.
- Johto: the Union Cave stretch of route 32–33 is a cave route (throughCave).
- Johto: tunnel '32–33 / Union Cave' mostly runs under low ground (0/4 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Johto: tunnel '44 / Ice Path' mostly runs under low ground (2/4 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Johto: Route 38–39 bent through lower ground (up to 47 blocks, VALLEY_SEEK).
- Johto: Route 45–46 bent through lower ground (up to 57 blocks, VALLEY_SEEK).
- Johto: Route 27 / Kanto crosses 4 tiles of open sea; no road there.
- Johto: Whirl Islands inner chamber (cobbleverse:whirl_island) placed on open water (a sea structure, 5 tiles from the nearest sea route), 7 tile(s) from its atlas spot.
- Johto: Ilex Forest shrine moved 1 tile(s) off a town/road/water tile.
- Johto: Dragon’s Den cavern deepened from 120 to 155 blocks for its 36-block roof.
- Johto: Mt. Silver cavern deepened from 120 to 253 blocks for its 12-block roof.
- Kanto: Pallet grows by 3 tiles for its story building (TOWN_GROWTH).
- Kanto: Lavender building cap raised by 1 for its story building(s) (cobbleregions:pokemon_tower).
- Kanto: Celadon uses the city build celadon instead of its village.
- Kanto: Saffron uses the city build saffron instead of its village.
- Kanto: Cinnabar grows by 3 tiles for its story building (TOWN_GROWTH).
- Kanto: the Mt. Moon stretch of route 3–4 is a cave route (throughCave).
- Kanto: the Victory Road stretch of route 22–23 is a cave route (throughCave).
- Kanto: tunnel '10 / Rock Tunnel' mostly runs under low ground (4/7 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Kanto: tunnel '22–23 / Victory Road' mostly runs under low ground (1/2 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Kanto: tunnel 'Diglett’s Cave' mostly runs under low ground (0/12 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Kanto: Route 1 bent through lower ground (up to 53 blocks, VALLEY_SEEK).
- Kanto: Route 2 bent through lower ground (up to 48 blocks, VALLEY_SEEK).
- Kanto: Route 3–4 bent through lower ground (up to 61 blocks, VALLEY_SEEK).
- Kanto: Route 3–4 (2) bent through lower ground (up to 63 blocks, VALLEY_SEEK).
- Kanto: Route 7–8 bent through lower ground (up to 40 blocks, VALLEY_SEEK).
- Kanto: Route 9 crosses 2 tiles of open sea; no road there.
- Kanto: Route 22–23 bent through lower ground (up to 60 blocks, VALLEY_SEEK).
- Kanto: Route 26–27 / Johto crosses 4 tiles of open sea; no road there.
- Kanto: Power Plant moved 1 tile(s) off a town/road/water tile.
- Kanto: raised a small island for Mt. Ember.
- Kanto: Victory Road legendary chamber (cobbleverse:legendary/moltres) moved to Mt. Ember (LEGENDARY_MOVES).
- Kanto: Indigo Plateau moved 2 tile(s) off a town/road/water tile.
- Kanto: Cerulean Cave cavern deepened from 120 to 128 blocks for its 33-block roof.
- Kanto: Seafoam Islands cavern deepened from 66 to 67 blocks for its 20-block roof.
- Kanto: raised a small island for Birth Island (Deoxys).
- Indigo Plateau: both leagues face S toward the end of 22–23 / Victory Road, on one levelled plateau with a shared plaza.
- Johto: 32–33 / Union Cave: end tile left the Slowpoke Well cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Dark Cave cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Mt. Mortar cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Dragon’s Den cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Mt. Silver cavern, so the route opens on the surface.
- Kanto: 3–4 / Mt. Moon: end tile left the Cerulean Cave cavern, so the route opens on the surface.
- Kanto: Diglett’s Cave: end tile left the Underground Path · Routes 7–8 cavern, so the route opens on the surface.
- Johto: Dark Cave: entrance passage surfaces by Route 30–31 (access).
- Johto: Dark Cave: entrance passage surfaces by Route 45–46 (access).
- Johto: Slowpoke Well: entrance passage surfaces by town:Azalea (access).
- Johto: Mt. Mortar: entrance passage surfaces by Route 42 (access).
- Johto: Dragon’s Den: entrance passage surfaces by Route 45–46 (access).
- Johto: Mt. Silver: entrance passage surfaces by Route 28 / Mt. Silver (access).
- Johto: Whirl Islands: entrance passage surfaces by Route 40–41 (access).
- Kanto: Cerulean Cave: entrance passage surfaces by town:Cerulean (access).
- Kanto: Seafoam Islands: entrance passage surfaces by Route 19–20 (access).
- Kanto: Tohjo Falls: entrance passage surfaces by Route 26–27 / Johto (access).
- Kanto: Tohjo Falls: entrance passage surfaces by Route 27 / Kanto (access).
- Kanto: Underground Path · Routes 5–6: entrance passage surfaces by =Route 5–6 (access).
- Kanto: Underground Path · Routes 7–8: entrance passage surfaces by =Route 7–8 (access).
- Kanto: Underground Path · Routes 7–8: entrance passage surfaces by =Route 7–8 (2) (access).
- Kanto + Johto: 15 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 2 3, Route 28 / Mt. Silver 6, Route 29 2, Route 3–4 5, Route 3–4 (2) 3, Route 43 14, Route 45–46 21, Route 5–6 5
- Kanto + Johto: Surf routes kept open: 9 tiles turned to water beside 20 W tiles, 37 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 35–37 (2), Route 38–39 (2), Route 42 (1), Route 43 (1), Route 45–46 (2), Route 1 (1), Route 2 (2), Route 3–4 (2), Route 22–23 (1)
- Johto: biome fix 'Mt. Silver upper slopes': 5 tiles changed of 5 in its area (BIOME_FIXES): rocky_mountains → snowy_slopes 5.
- Johto: biome fix 'Mt. Silver summit': 2 tiles changed of 2 in its area (BIOME_FIXES): snowy_slopes → jagged_peaks 2.
- Johto: biome fix 'Ice Path range snow': 7 tiles changed of 8 in its area (BIOME_FIXES): forested_highlands → snowy_taiga 3, alpine_highlands → snowy_slopes 3, white_cliffs → snowy_slopes 1.
- Johto: biome fix 'Lake of Rage shores': 22 tiles changed of 28 in its area (BIOME_FIXES): forested_highlands → taiga 21, forest → taiga 1.
- Johto: biome fix 'Lake of Rage north woods': 19 tiles changed of 19 in its area (BIOME_FIXES): forest → old_growth_pine_taiga 16, sakura_grove → old_growth_pine_taiga 2, taiga → old_growth_pine_taiga 1.
- Johto: biome fix 'Johto Safari Zone savannah': 2 tiles changed of 2 in its area (BIOME_FIXES): orchid_swamp → savanna 2.
- Johto: biome fix 'Johto Safari Zone marsh': 2 tiles changed of 2 in its area (BIOME_FIXES): flower_forest → orchid_swamp 2.
- Johto: biome fix 'Johto Safari Zone desert': 1 tiles changed of 1 in its area (BIOME_FIXES): orchid_swamp → desert 1.
- Johto: biome fix 'Routes 47-48 cliffs': 6 tiles changed of 10 in its area (BIOME_FIXES): sakura_grove → windswept_hills 6.
- Johto: biome fix 'Mt. Silver groves': 2 tiles changed of 3 in its area (BIOME_FIXES): rocky_mountains → grove 2.
- Johto: biome fix 'Mt. Mortar rock': 3 tiles changed of 4 in its area (BIOME_FIXES): forested_highlands → stony_peaks 3.
- Johto: biome fix 'Mt. Mortar slopes': 2 tiles changed of 2 in its area (BIOME_FIXES): forested_highlands → windswept_forest 2.
- Johto: biome fix 'Ice Path alpine meadows': 0 tiles changed of 1 in its area (BIOME_FIXES).
- Johto: biome fix 'Route 39 alpine grove': 6 tiles changed of 6 in its area (BIOME_FIXES): forested_highlands → alpine_grove 6.
- Johto: biome fix 'Bellchime Trail autumn woods': 3 tiles changed of 3 in its area (BIOME_FIXES): taiga → dappled_forest 3.
- Johto: biome fix 'Johto north-west uplands': 17 tiles changed of 38 in its area (BIOME_FIXES): forested_highlands → temperate_highlands 16, bryce_canyon → temperate_highlands 1.
- Johto: biome fix 'Cherrygrove flower gardens': 6 tiles changed of 7 in its area (BIOME_FIXES): forest → flower_forest 3, cherry_grove → flower_forest 3.
- Johto: biome fix 'Route 38-39 farmland': 6 tiles changed of 10 in its area (BIOME_FIXES): forested_highlands → plains 5, forest → plains 1.
- Johto: biome fix 'Ilex Forest': 2 tiles changed of 5 in its area (BIOME_FIXES): plains → dark_forest 2.
- Johto: biome fix 'Johto lowland woods': 3 tiles changed of 115 in its area (BIOME_FIXES): forested_highlands → forest 3.
- Kanto: biome fix 'Viridian Forest': 1 tiles changed of 4 in its area (BIOME_FIXES): windswept_forest → forest 1.
- Kanto: biome fix 'Route 1': 1 tiles changed of 2 in its area (BIOME_FIXES): birch_forest → plains 1.
- Kanto: biome fix 'Mt. Ember': 3 tiles changed of 3 in its area (BIOME_FIXES): beach → volcanic_peaks 3.
- Kanto: biome fix 'Indigo Plateau': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Kanto: biome fix 'Seafoam Islands west': 0 tiles changed of 2 in its area (BIOME_FIXES).
- Kanto: biome fix 'Seafoam Islands east': 0 tiles changed of 2 in its area (BIOME_FIXES).
- Kanto: biome fix 'Mushroom isle': 0 tiles changed of 4 in its area (BIOME_FIXES).
- Kanto: biome fix 'Lavender pale garden': 1 tiles changed of 1 in its area (BIOME_FIXES): sunflower_plains → pale_garden 1.
- Kanto: biome fix 'Central Kanto routes': 3 tiles changed of 32 in its area (BIOME_FIXES): amethyst_canyon → plains 3.
- Kanto: biome fix 'Route 25 sea cape': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Kanto: biome fix 'Route 24-25 flowers': 1 tiles changed of 1 in its area (BIOME_FIXES): forested_highlands → flower_forest 1.
- Kanto: biome fix 'Kanto north conifers': 14 tiles changed of 14 in its area (BIOME_FIXES): forested_highlands → taiga 14.
- Kanto: biome fix 'Cerulean north birch taiga': 0 tiles changed of 2 in its area (BIOME_FIXES).
- Kanto + Johto: biome smoothing (SMOOTHING): elevation band 4 tiles, near-duplicates consolidated 55 tiles, majority filter 50 tiles, small patches merged 113 tiles, slivers 12 tiles, regrown to keep every biome 82 tiles. Before: 131 patches, median 2 tiles, largest 25, 119 under the 9-tile minimum patch; after: 84 patches, median 3.0 tiles, largest 26, 67 under the 9-tile minimum patch.
- Kanto + Johto: altitude rule (HIGH_BIOMES): 27 tiles of cold/high-mountain biome below its band changed: rocky_mountains → forested_highlands 7, grove → shrubland 5, rocky_mountains → forest 4, stony_peaks → taiga 2, rocky_mountains → sunflower_plains 2, rocky_mountains → flower_forest 2, alpine_grove → temperate_highlands 1, stony_peaks → temperate_highlands 1, grove → plains 1, rocky_mountains → plains 1, grove → flower_forest 1.
- Johto: biome fix 'Ice Path summit ice': 2 tiles changed of 2 in its area (BIOME_FIXES, late): snowy_slopes → frozen_peaks 2.
- Johto: biome fix 'Mt. Silver south foot': 0 tiles changed of 16 in its area (BIOME_FIXES, late).
- Johto: biome fix 'Johto bryce leftovers': 1 tiles changed of 62 in its area (BIOME_FIXES, late): bryce_canyon → temperate_highlands 1.
- Johto: biome fix 'Route 37-38 valley floor': 2 tiles changed of 6 in its area (BIOME_FIXES, late): temperate_highlands → yosemite_lowlands 2.
- Johto: biome fix 'Ice Path west shoulder': 5 tiles changed of 8 in its area (BIOME_FIXES, late): taiga → alpine_highlands 4, snowy_taiga → alpine_highlands 1.
- Johto: biome fix 'Mt. Silver alpine speck': 0 tiles changed of 22 in its area (BIOME_FIXES, late).
- Johto: biome fix 'Mt. Mortar windswept slopes': 2 tiles changed of 4 in its area (BIOME_FIXES, late): forest → windswept_forest 2.
- Kanto: biome fix 'Kanto rock summits': 12 tiles changed of 40 in its area (BIOME_FIXES, late): rocky_mountains → stony_peaks 12.
- Kanto: biome fix 'Route 9 grass': 0 tiles changed of 3 in its area (BIOME_FIXES, late).
- Kanto: biome fix 'Kanto Safari Zone': 0 tiles changed of 0 in its area (BIOME_FIXES, late).
- Kanto: biome fix 'Routes 11-14 grassland': 12 tiles changed of 14 in its area (BIOME_FIXES, late): lush_valley → plains 6, valley_clearing → plains 5, lavender_valley → plains 1.
- Kanto: biome fix 'Route 15 woods': 4 tiles changed of 12 in its area (BIOME_FIXES, late): valley_clearing → forest 4.
- Kanto: biome fix 'Kanto leftover specks': 9 tiles changed of 110 in its area (BIOME_FIXES, late): lavender_forest → forest 8, brushland → plains 1.
- Kanto: biome fix 'Kanto leftover specks (hills)': 1 tiles changed of 25 in its area (BIOME_FIXES, late): lavender_forest → forested_highlands 1.
- Kanto: biome fix 'Route 8 lavender fields': 0 tiles changed of 0 in its area (BIOME_FIXES, late).
- Kanto + Johto: 9 river points lowered to their ground (at most 29 blocks).
- Kanto + Johto: 6 river points out at sea past a mouth dropped.
- Hoenn: narrow (1-2 tile) water line of 21 atlas tiles (atlas rows 16-27, cols 36-45) converted to a river.
- Hoenn: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 28-31, cols 25-27) converted to a river.
- Hoenn: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 43-48, cols 23-24) converted to a river.
- Hoenn: 1 thin water strips turned into river lines.
- Hoenn: smoothed 10 single-tile biome specks.
- Hoenn: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (0 tiles added, 2 removed).
- Hoenn: island towns kept on their islands when crowded towns spread: Ever Grande, Mossdeep.
- Hoenn: Littleroot nudged +3 rows, +0 columns (tiles) to keep 2 tiles of road from Oldale at this scale.
- Hoenn: Oldale nudged +1 rows, +0 columns (tiles) to keep 2 tiles of road from Petalburg at this scale.
- Hoenn: Petalburg nudged +1 rows, -3 columns (tiles) to keep 2 tiles of road from Oldale at this scale.
- Hoenn: Rustboro nudged -1 rows, -1 columns (tiles) to keep 2 tiles of road from Petalburg at this scale.
- Hoenn: Dewford nudged +3 rows, +0 columns (tiles) along with the crowded towns spread around it at this scale.
- Hoenn: Slateport nudged +2 rows, +1 columns (tiles) to keep a tile of open ground from Littleroot at this scale.
- Hoenn: Mauville nudged +0 rows, +2 columns (tiles) to keep 2 tiles of road from Verdanturf at this scale.
- Hoenn: Verdanturf nudged +0 rows, -1 columns (tiles) to keep 2 tiles of road from Mauville at this scale.
- Hoenn: Lavaridge nudged -2 rows, +0 columns (tiles) to keep a tile of open ground from Mauville at this scale.
- Hoenn: Fallarbor nudged -3 rows, +0 columns (tiles) to keep a tile of open ground from Lavaridge at this scale.
- Hoenn: Fortree nudged -1 rows, -2 columns (tiles) to keep 2 tiles of road from Lilycove at this scale.
- Hoenn: Lilycove nudged +0 rows, -1 columns (tiles) to keep 2 tiles of road from Fortree at this scale.
- Hoenn: Sootopolis nudged +0 rows, -1 columns (tiles) to keep a tile of open ground from Mossdeep at this scale.
- Hoenn: land extension Mt. Pyre: 1 tiles raised to meet it.
- Hoenn: land extension Mt. Pyre: 5 tiles of minecraft:forest added (LAND_EXTENSIONS).
- Hoenn: land extension Hoenn League cliff: 1 tiles raised to meet it.
- Hoenn: land extension Hoenn League cliff: 4 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Hoenn: land extension Sootopolis volcano: 0 tiles raised to meet it.
- Hoenn: land extension Sootopolis volcano: 1 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Hoenn: land extension Ever Grande ridge: 1 tiles raised to meet it.
- Hoenn: land extension Ever Grande ridge: 1 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Hoenn: wetland 'Route 118 river mouth': 5 tiles in the area, 1 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Mt. Chimney crater rim': 14 tiles raised (to level 9 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Ever Grande ridge': 4 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Hoenn League cliff': 3 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Ever Grande landing': 2 tiles raised (to level 3 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: Rustboro uses the city build rustboro instead of its village.
- Hoenn: Slateport uses the city build slateport instead of its village.
- Hoenn: Mauville uses the city build mauville instead of its village.
- Hoenn: Lilycove uses the city build lilycove instead of its village.
- Hoenn: Pacifidlog is a floating town on 4 sea tiles (cobbleregions:pokecenter); no land raised.
- Hoenn: tunnel '116 / Rusturf' mostly runs under low ground (0/1 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Hoenn: Route 103 west bent through lower ground (up to 42 blocks, VALLEY_SEEK).
- Hoenn: Route 103 west crosses 2 tiles of open sea; no road there.
- Hoenn: Route 110 crosses 2 tiles of open sea; no road there.
- Hoenn: Route 111 bent through lower ground (up to 41 blocks, VALLEY_SEEK).
- Hoenn: Route 112 bent through lower ground (up to 61 blocks, VALLEY_SEEK).
- Hoenn: Route 114–115 bent through lower ground (up to 59 blocks, VALLEY_SEEK).
- Hoenn: Route 114–115 bent through lower ground (up to 56 blocks, VALLEY_SEEK).
- Hoenn: Route 119 bent through lower ground (up to 61 blocks, VALLEY_SEEK).
- Hoenn: Route 120–121 bent through lower ground (up to 61 blocks, VALLEY_SEEK).
- Hoenn: Sky Pillar (cobbleverse:sky_pillar) placed on open water (a sea structure, 7 tiles from the nearest sea route), 11 tile(s) from its atlas spot.
- Hoenn: Desert Ruins Route 111 moved 2 tile(s) off a town/road/water tile.
- Hoenn: raised a small island for Island Cave.
- Hoenn: Island Cave Route 105 (cobbleverse:legendary/regice) moved to Island Cave (LEGENDARY_MOVES).
- Hoenn: Ancient Tomb Route 120 moved 1 tile(s) off a town/road/water tile.
- Hoenn: Seafloor Cavern awakening chamber (cobbleverse:legendary/kyogre) placed on open water (a sea structure, 8 tiles from the nearest sea route), 12 tile(s) from its atlas spot.
- Hoenn: Crescent Isle (cobbleverse:crescent_isle) placed on open water (a sea structure, 8 tiles from the nearest sea route), 5 tile(s) from its atlas spot.
- Hoenn: League / Victory Road moved 1 tile(s) off a town/road/water tile.
- Hoenn: Meteor Falls cavern deepened from 120 to 139 blocks for its 18-block roof.
- Hoenn: New Mauville cavern deepened from 46 to 58 blocks for its 20-block roof.
- Hoenn: Meteor Falls: entrance passage surfaces by Route 114–115 (access).
- Hoenn: Fiery Path / Mt. Chimney depths: entrance passage surfaces by Route 112 (access).
- Hoenn: Shoal Cave: entrance passage surfaces by town:Mossdeep (access).
- Hoenn: Seafloor Cavern: entrance passage surfaces by Route 127–128 (access).
- Hoenn: Cave of Origin: entrance passage surfaces by town:Sootopolis (access).
- Hoenn: New Mauville: entrance passage surfaces by Route 110 (access).
- Hoenn: 8 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 110 3, Route 111 6, Route 114–115 12, Route 116 4, Route 123 1
- Hoenn: Surf routes kept open: 5 tiles turned to water beside 47 W tiles, 14 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 111 (2), Route 112 (3), Route 113 (1), Route 114–115 (2), Route 116 (1), Route 118 (2), Route 119 (2), Route 119 (2) (2), Route 120–121 (2), Route 120–121 (2) (2)
- Hoenn: biome fix 'Hoenn temperate specks': 11 tiles changed of 73 in its area (BIOME_FIXES): birch_forest → forest 4, flower_forest → forest 2, mushroom_fields → dark_forest 2, sunflower_plains → forest 1, savanna → plains 1, savanna_plateau → plains 1.
- Hoenn: biome fix 'Hoenn mesa specks': 3 tiles changed of 73 in its area (BIOME_FIXES): red_oasis → desert 1, wooded_badlands → desert 1, bryce_canyon → desert 1.
- Hoenn: biome fix 'Hoenn rainforest specks': 2 tiles changed of 73 in its area (BIOME_FIXES): cloud_forest → jungle 2.
- Hoenn: biome fix 'Hoenn rock specks': 9 tiles changed of 73 in its area (BIOME_FIXES): rocky_mountains → windswept_savanna 7, volcanic_crater → forested_highlands 2.
- Hoenn: biome fix 'Petalburg Woods': 3 tiles changed of 5 in its area (BIOME_FIXES): rocky_jungle → dark_forest 2, forest → dark_forest 1.
- Hoenn: biome fix 'Routes 101-103 grass': 2 tiles changed of 2 in its area (BIOME_FIXES): jungle → plains 2.
- Hoenn: biome fix 'Route 110 grass': 1 tiles changed of 3 in its area (BIOME_FIXES): forest → plains 1.
- Hoenn: biome fix 'Route 116 hills': 3 tiles changed of 7 in its area (BIOME_FIXES): volcanic_peaks → forested_highlands 3.
- Hoenn: biome fix 'Route 111 desert': 4 tiles changed of 7 in its area (BIOME_FIXES): volcanic_peaks → desert 1, ashen_savanna → desert 1, rocky_jungle → desert 1, sparse_jungle → desert 1.
- Hoenn: biome fix 'Route 113 and Fallarbor ash': 0 tiles changed of 2 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Lavaridge ash': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Mt. Chimney east flank': 2 tiles changed of 3 in its area (BIOME_FIXES): desert → ashen_savanna 2.
- Hoenn: biome fix 'Mt. Chimney crater': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Route 114 grass': 2 tiles changed of 9 in its area (BIOME_FIXES): ashen_savanna → hot_shrubland 2.
- Hoenn: biome fix 'Route 114 rocky hills': 0 tiles changed of 2 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Route 123 and Route 118 east': 4 tiles changed of 4 in its area (BIOME_FIXES): forest → sparse_jungle 4.
- Hoenn: biome fix 'Route 119 rainforest': 0 tiles changed of 6 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Fortree rocky jungle': 3 tiles changed of 3 in its area (BIOME_FIXES): jungle → rocky_jungle 3.
- Hoenn: biome fix 'Mt. Pyre woods': 6 tiles changed of 6 in its area (BIOME_FIXES): forest → cloud_forest 4, jungle → cloud_forest 1, beach → cloud_forest 1.
- Hoenn: biome fix 'Dewford island': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Route 118 mangroves': 1 tiles changed of 1 in its area (BIOME_FIXES): sparse_jungle → mangrove_swamp 1.
- Hoenn: wetland 'Route 118 river mouth': 0 shallow pools (ELEVATION_FIXES).
- Hoenn: biome smoothing (SMOOTHING): near-duplicates consolidated 7 tiles, majority filter 3 tiles, small patches merged 11 tiles, regrown to keep every biome 6 tiles. Before: 31 patches, median 2 tiles, largest 9, 30 under the 9-tile minimum patch; after: 27 patches, median 2 tiles, largest 10, 25 under the 9-tile minimum patch.
- Hoenn: altitude rule (HIGH_BIOMES): 0 tiles of cold/high-mountain biome below its band changed.
- Hoenn: biome fix 'Route 117 flower gardens': 2 tiles changed of 2 in its area (BIOME_FIXES, late): forest → flower_forest 2.
- Hoenn: biome fix 'Hoenn Safari Zone': 0 tiles changed of 0 in its area (BIOME_FIXES, late).
- Hoenn: biome fix 'Mt. Pyre rock': 0 tiles changed of 0 in its area (BIOME_FIXES, late).
- Hoenn: biome fix 'Weather Institute rainforest': 2 tiles changed of 3 in its area (BIOME_FIXES, late): rocky_jungle → amethyst_rainforest 2.
- Hoenn: biome fix 'Fortree jungle': 3 tiles changed of 4 in its area (BIOME_FIXES, late): desert → jungle 3.
- Hoenn: biome fix 'Fortree hillside leftovers': 0 tiles changed of 6 in its area (BIOME_FIXES, late).
- Hoenn: biome fix 'Route 116 rocky jungle': 8 tiles changed of 9 in its area (BIOME_FIXES, late): forested_highlands → rocky_jungle 8.
- Hoenn: biome fix 'Route 119 south foot': 3 tiles changed of 4 in its area (BIOME_FIXES, late): sparse_jungle → jungle 3.
- Hoenn: biome fix 'Jagged Pass west slopes': 3 tiles changed of 3 in its area (BIOME_FIXES, late): rocky_jungle → savanna_plateau 3.
- Hoenn: biome fix 'Route 112 slopes': 5 tiles changed of 5 in its area (BIOME_FIXES, late): ashen_savanna → savanna_slopes 2, forest → savanna_slopes 2, forested_highlands → savanna_slopes 1.
- Hoenn: biome fix 'Route 111 north rocks': 1 tiles changed of 2 in its area (BIOME_FIXES, late): ashen_savanna → desert_canyon 1.
- Hoenn: biome fix 'Mt. Chimney east cliffs': 3 tiles changed of 5 in its area (BIOME_FIXES, late): ashen_savanna → bryce_canyon 2, desert → bryce_canyon 1.
- Hoenn: biome fix 'Route 111 east lush edge': 1 tiles changed of 1 in its area (BIOME_FIXES, late): desert → lush_desert 1.
- Hoenn: biome fix 'Route 119 bamboo grove': 0 tiles changed of 0 in its area (BIOME_FIXES, late).
- Hoenn: biome fix 'Mt. Chimney ash ring': 4 tiles changed of 5 in its area (BIOME_FIXES, late): bryce_canyon → ashen_savanna 3, desert_canyon → ashen_savanna 1.
- Hoenn: 5 river points lowered to their ground (at most 24 blocks).
- Sinnoh: narrow (1-2 tile) water line of 12 atlas tiles (atlas rows 39-45, cols 65-68) converted to a river.
- Sinnoh: narrow (1-2 tile) water line of 20 atlas tiles (atlas rows 38-46, cols 12-25) converted to a river.
- Sinnoh: 1 thin water strips turned into river lines.
- Sinnoh: smoothed 7 single-tile biome specks.
- Sinnoh: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (9 tiles added, 12 removed).
- Sinnoh: Twinleaf nudged +1 rows, -2 columns (tiles) to keep 2 tiles of road from Sandgem at this scale.
- Sinnoh: Sandgem nudged +3 rows, +2 columns (tiles) to keep 2 tiles of road from Jubilife at this scale.
- Sinnoh: Jubilife nudged -2 rows, -2 columns (tiles) to keep its footprint off a lake's water.
- Sinnoh: Floaroma nudged -3 rows, +0 columns (tiles) to keep a tile of open ground from Canalave at this scale.
- Sinnoh: Eterna nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Celestic at this scale.
- Sinnoh: Hearthome nudged +2 rows, +3 columns (tiles) to keep 2 tiles of road from Oreburgh at this scale.
- Sinnoh: Solaceon nudged -2 rows, +0 columns (tiles) to keep 2 tiles of road from Hearthome at this scale.
- Sinnoh: Celestic nudged -2 rows, +2 columns (tiles) to keep 2 tiles of road from Eterna at this scale.
- Sinnoh: Veilstone nudged -1 rows, +2 columns (tiles) to keep 2 tiles of road from Solaceon at this scale.
- Sinnoh: Pastoria nudged -1 rows, +5 columns (tiles) to keep 2 tiles of road from Hearthome at this scale.
- Sinnoh: Sunyshore nudged +0 rows, +3 columns (tiles) along with the crowded towns spread around it at this scale.
- Sinnoh: Canalave nudged -7 rows, -1 columns (tiles) to keep 2 tiles of road from Jubilife at this scale.
- Sinnoh: Fight Area nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Survival Area at this scale.
- Sinnoh: Survival Area nudged -1 rows, +0 columns (tiles) to keep 2 tiles of road from Fight Area at this scale.
- Sinnoh: Resort Area nudged -1 rows, +1 columns (tiles) along with the crowded towns spread around it at this scale.
- Sinnoh: land extension Pokémon League cliff: 2 tiles raised to meet it.
- Sinnoh: land extension Pokémon League cliff: 1 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Sinnoh: wetland 'Great Marsh wetland': 22 tiles in the area, 15 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Veilstone rock rim': 7 tiles raised (to level 4 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Oreburgh Gate ridge': 11 tiles raised (to level 5 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Victory Road ridge': 2 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Pokémon League cliff': 3 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: Jubilife uses the city build jubilife instead of its village.
- Sinnoh: Hearthome uses the city build hearthome instead of its village.
- Sinnoh: Veilstone uses the city build veilstone instead of its village.
- Sinnoh: the Oreburgh Gate stretch of route 203 is a cave route (throughCave).
- Sinnoh: the Ravaged Path stretch of route 204–205 is a cave route (throughCave).
- Sinnoh: tunnel '203 / Oreburgh Gate' mostly runs under low ground (1/2 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: tunnel '204–205 / Ravaged Path' mostly runs under low ground (0/1 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: tunnel '207–208' mostly runs under low ground (5/11 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: tunnel '211' mostly runs under low ground (2/5 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: tunnel '223 / Victory Road' mostly runs under low ground (0/1 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: Route 210 bent through lower ground (up to 54 blocks, VALLEY_SEEK).
- Sinnoh: Route 213 bent through lower ground (up to 51 blocks, VALLEY_SEEK).
- Sinnoh: Route 214 bent through lower ground (up to 68 blocks, VALLEY_SEEK).
- Sinnoh: Route 216–217 bent through lower ground (up to 72 blocks, VALLEY_SEEK).
- Sinnoh: Route 218 crosses 3 tiles of open sea; no road there.
- Sinnoh: Route 222 crosses 2 tiles of open sea; no road there.
- Sinnoh: Route 225 bent through lower ground (up to 44 blocks, VALLEY_SEEK).
- Sinnoh: Route 226–229 bent through lower ground (up to 71 blocks, VALLEY_SEEK).
- Sinnoh: Route 226–229 crosses 2 tiles of open sea; no road there.
- Sinnoh: Lake at Y 80 moved 24 blocks, radius 67 to 56, to keep 24 blocks of shore from the towns its water reached (9 blocks in) (T-12).
- Sinnoh: Lake at Y 156 moved 56 blocks to keep 24 blocks of shore from the towns its water reached (31 blocks in) (T-12).
- Sinnoh: Lake at Y 94 moved 44 blocks, radius 71 to 53, to keep 24 blocks of shore from the towns its water reached (36 blocks in) (T-12).
- Sinnoh: Spear Pillar moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Turnback Cave moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Valor Cavern moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Acuity Cavern moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Fullmoon Island (cobbleverse:fullmoon_island) placed on open water (a sea structure, 18 tiles from the nearest sea route), 4 tile(s) from its atlas spot.
- Sinnoh: Route 224 white rock and Seabreak Path access (cobbleverse:flower_paradise) placed on open water (a sea structure, 6 tiles from the nearest sea route), 6 tile(s) from its atlas spot.
- Sinnoh: Snowpoint Temple moved 3 tile(s) off a town/road/water tile.
- Sinnoh: Pokémon League moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Stark Mountain cavern deepened from 120 to 238 blocks for its 14-block roof.
- Sinnoh: Iron Island cavern deepened from 30 to 54 blocks for its 23-block roof.
- Sinnoh: Grand Underground · northern sector cavern deepened from 120 to 190 blocks for its 20-block roof.
- Sinnoh: 203 / Oreburgh Gate: end tile left the Grand Underground · southwest sector cavern, so the route opens on the surface.
- Sinnoh: 207–208: end tile left the Mt. Coronet cavern, so the route opens on the surface.
- Sinnoh: 211: end tile left the Mt. Coronet cavern, so the route opens on the surface.
- Sinnoh: 211: end tile left the Wayward Cave cavern, so the route opens on the surface.
- Sinnoh: 211: end tile left the Grand Underground · northwest sector cavern, so the route opens on the surface.
- Sinnoh: Spear Pillar on a summit at tile [12, 16] (moved 7 tiles; mean level 7.1 around it; 19 tiles raised to level 9; 4 tiles from the nearest town; 25 plateau tiles).
- Sinnoh: Route 216–217 starts inside Mt. Coronet: a 7-tile passage up to its mouth; 7 road tiles nearer the town dropped (fromCave).
- Sinnoh: Wayward Cave: entrance passage surfaces by Route 206 / Cycling Road (access).
- Sinnoh: Ruin Maniac Cave / Maniac Tunnel: entrance passage surfaces by Route 214 (access).
- Sinnoh: Turnback Cave: entrance passage surfaces by Route 214 (access).
- Sinnoh: 10 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 201 2, Route 202 3, Route 204–205 (2) (2) 1, Route 209 2, Route 210 9, Route 215 4, Route 216–217 61, Route 226–229 31
- Sinnoh: Surf routes kept open: 0 tiles turned to water beside 13 W tiles, 1 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 209 (1), Route 210 (1), Route 212 (2), Route 216–217 (3)
- Sinnoh: biome fix 'Great Marsh': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Pastoria south marsh': 10 tiles changed of 10 in its area (BIOME_FIXES): old_growth_spruce_taiga → swamp 8, birch_forest → swamp 2.
- Sinnoh: biome fix 'Great Marsh lowland': 1 tiles changed of 4 in its area (BIOME_FIXES): birch_taiga → swamp 1.
- Sinnoh: biome fix 'Route 212 woods': 0 tiles changed of 14 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Northern snowfield (Routes 216-217, Acuity, Snowpoint)': 12 tiles changed of 41 in its area (BIOME_FIXES): rocky_mountains → snowy_slopes 8, cold_shrubland → snowy_plains 3, forested_highlands → snowy_taiga 1.
- Sinnoh: biome fix 'Snow belt: marsh off the slopes': 2 tiles changed of 34 in its area (BIOME_FIXES): ice_marsh → snowy_taiga 2.
- Sinnoh: biome fix 'Route 216 west shore ice marsh': 5 tiles changed of 5 in its area (BIOME_FIXES): snowy_taiga → ice_marsh 3, snowy_plains → ice_marsh 1, snowy_cherry_grove → ice_marsh 1.
- Sinnoh: biome fix 'Mt. Coronet high ground': 12 tiles changed of 23 in its area (BIOME_FIXES): forested_highlands → rocky_mountains 4, birch_forest → rocky_mountains 4, temperate_highlands → rocky_mountains 3, wintry_forest → snowy_slopes 1.
- Sinnoh: biome fix 'Route 227 ash fall': 3 tiles changed of 3 in its area (BIOME_FIXES): old_growth_pine_taiga → ashen_savanna 1, lush_valley → ashen_savanna 1, forest → ashen_savanna 1.
- Sinnoh: biome fix 'Route 228 desert': 2 tiles changed of 3 in its area (BIOME_FIXES): forest → desert 1, shrubland → desert 1.
- Sinnoh: biome fix 'Route 229 forest': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Route 225 woods': 0 tiles changed of 4 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Iron Island rock': 1 tiles changed of 1 in its area (BIOME_FIXES): rocky_mountains → windswept_gravelly_hills 1.
- Sinnoh: biome fix 'Eterna Forest': 1 tiles changed of 3 in its area (BIOME_FIXES): old_growth_spruce_taiga → dark_forest 1.
- Sinnoh: biome fix 'Old Chateau grounds': 2 tiles changed of 2 in its area (BIOME_FIXES): old_growth_birch_forest → pale_garden 1, dark_forest → pale_garden 1.
- Sinnoh: biome fix 'Floaroma meadow': 3 tiles changed of 5 in its area (BIOME_FIXES): sunflower_plains → flower_forest 2, valley_clearing → flower_forest 1.
- Sinnoh: biome fix 'Oreburgh rim rock': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Oreburgh rim shield': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'North of Eterna lowland': 2 tiles changed of 5 in its area (BIOME_FIXES): wintry_lowlands → birch_taiga 2.
- Sinnoh: biome fix 'Eterna snowy-badlands speck': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Coronet north summit': 1 tiles changed of 2 in its area (BIOME_FIXES): snowy_slopes → frozen_peaks 1.
- Sinnoh: biome fix 'Coronet ice-spikes speck': 0 tiles changed of 2 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Coronet north face': 4 tiles changed of 4 in its area (BIOME_FIXES): rocky_mountains → snowy_badlands 2, siberian_taiga → snowy_badlands 1, frozen_peaks → snowy_badlands 1.
- Sinnoh: biome fix 'Coronet Siberian taiga': 3 tiles changed of 4 in its area (BIOME_FIXES): snowy_plains → siberian_taiga 2, rocky_mountains → siberian_taiga 1.
- Sinnoh: biome fix 'Route 216 glacial chasm': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Acuity Siberian grove': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Route 216 snowy cherry grove': 1 tiles changed of 1 in its area (BIOME_FIXES): ice_marsh → snowy_cherry_grove 1.
- Sinnoh: biome fix 'Snowpoint wintry lowland': 2 tiles changed of 3 in its area (BIOME_FIXES): snowy_slopes → wintry_lowlands 2.
- Sinnoh: biome fix 'Route 217 snowy shield': 1 tiles changed of 1 in its area (BIOME_FIXES): snowy_plains → snowy_shield 1.
- Sinnoh: biome fix 'Newmoon Island': 3 tiles changed of 3 in its area (BIOME_FIXES): forest → moonlight_valley 2, beach → moonlight_valley 1.
- Sinnoh: biome fix 'Route 213 beach': 3 tiles changed of 3 in its area (BIOME_FIXES): birch_taiga → beach 3.
- Sinnoh: biome fix 'Route 222 and Sunyshore beach': 3 tiles changed of 3 in its area (BIOME_FIXES): steppe → beach 2, plains → beach 1.
- Sinnoh: biome fix 'Route 210 north highlands': 1 tiles changed of 11 in its area (BIOME_FIXES): valley_clearing → temperate_highlands 1.
- Sinnoh: biome fix 'Route 210 north foot': 1 tiles changed of 1 in its area (BIOME_FIXES): valley_clearing → meadow 1.
- Sinnoh: biome fix 'Victory Road foot': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Route 224': 9 tiles changed of 14 in its area (BIOME_FIXES): birch_forest → forest 9.
- Sinnoh: biome fix 'Route 224 Gracidea meadow': 2 tiles changed of 2 in its area (BIOME_FIXES): forest → blooming_valley 2.
- Sinnoh: biome fix 'Veilstone rock': 4 tiles changed of 8 in its area (BIOME_FIXES): steppe → shield 4.
- Sinnoh: biome fix 'Veilstone rim rock': 1 tiles changed of 1 in its area (BIOME_FIXES): forest → stony_peaks 1.
- Sinnoh: biome fix 'Stark Mountain cone': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Stark Mountain red dust': 7 tiles changed of 7 in its area (BIOME_FIXES): cold_shrubland → red_oasis 4, old_growth_birch_forest → red_oasis 3.
- Sinnoh: biome fix 'Battle Zone lush specks': 0 tiles changed of 27 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Route 205-206 slopes': 3 tiles changed of 8 in its area (BIOME_FIXES): valley_clearing → forested_highlands 3.
- Sinnoh: wetland 'Great Marsh wetland': 1 shallow pools (ELEVATION_FIXES).
- Sinnoh: biome smoothing (SMOOTHING): elevation band 4 tiles, near-duplicates consolidated 39 tiles, majority filter 38 tiles, small patches merged 66 tiles, slivers 11 tiles, regrown to keep every biome 99 tiles. Before: 111 patches, median 2 tiles, largest 16, 105 under the 9-tile minimum patch; after: 77 patches, median 3 tiles, largest 14, 66 under the 9-tile minimum patch.
- Sinnoh: altitude rule (HIGH_BIOMES): 5 tiles of cold/high-mountain biome below its band changed: snowy_slopes → snowy_plains 2, snowy_slopes → ice_marsh 1, snowy_slopes → snowy_taiga 1, snowy_slopes → siberian_taiga 1.
- Sinnoh: biome fix 'Snowpoint snowy shore': 3 tiles changed of 3 in its area (BIOME_FIXES, late): ice_marsh → snowy_beach 2, snowy_plains → snowy_beach 1.
- Sinnoh: biome fix 'Snow belt regrowth cleanup': 3 tiles changed of 41 in its area (BIOME_FIXES, late): ice_spikes → glacial_chasm 3.
- Sinnoh: 4 river points lowered to their ground (at most 5 blocks).
- Sinnoh: 5 river points out at sea past a mouth dropped.
- Unova: narrow (1-2 tile) water line of 14 atlas tiles (atlas rows 13-20, cols 79-84) converted to a river.
- Unova: narrow (1-2 tile) water line of 36 atlas tiles (atlas rows 64-70, cols 41-52) converted to a river.
- Unova: narrow (1-2 tile) water line of 12 atlas tiles (atlas rows 28-31, cols 43-49) converted to a river.
- Unova: 1 thin water strips turned into river lines.
- Unova: smoothed 2 single-tile biome specks.
- Unova: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (15 tiles added, 14 removed).
- Unova: Nuvema nudged +2 rows, +0 columns (tiles) to keep 2 tiles of road from Accumula at this scale.
- Unova: Accumula nudged +1 rows, +0 columns (tiles) to keep 2 tiles of road from Striaton at this scale.
- Unova: Striaton nudged -2 rows, +1 columns (tiles) to keep 2 tiles of road from Accumula at this scale.
- Unova: Nacrene nudged +0 rows, -2 columns (tiles) to keep 2 tiles of road from Striaton at this scale.
- Unova: Mistralton nudged -1 rows, -1 columns (tiles) to keep 2 tiles of road from Driftveil at this scale.
- Unova: Icirrus nudged +0 rows, +1 columns (tiles) to keep a tile of open ground from Mistralton at this scale.
- Unova: Undella nudged -1 rows, +1 columns (tiles) to keep 2 tiles of road from Black City / White Forest at this scale.
- Unova: Humilau nudged -1 rows, +0 columns (tiles) along with the crowded towns spread around it at this scale.
- Unova: wetland 'Icirrus wetland': 10 tiles in the area, 20 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Unova: wetland 'Giant Chasm crater': 2 tiles in the area, 4 tiles lowered (to level 2 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Unova: Castelia uses the city build castelia instead of its village.
- Unova: Nimbasa uses the city build nimbasa instead of its village.
- Unova: Opelucid uses the city build opelucid instead of its village.
- Unova: the Chargestone Cave stretch of route 6 is a cave route (throughCave).
- Unova: the Victory Road · Black 2/White 2 stretch of route 22–23 / Victory Road is a cave route (throughCave).
- Unova: route 10 does not pass Victory Road · Black/White; left on the surface.
- Unova: the Victory Road · Black/White stretch of route 10 / Victory Road is a cave route (throughCave).
- Unova: tunnel '6 / Chargestone Cave' mostly runs under low ground (0/6 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Unova: tunnel 'Reversal passage' mostly runs under low ground (2/5 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Unova: Route 7 bent through lower ground (up to 64 blocks, VALLEY_SEEK).
- Unova: Route 13 bent through lower ground (up to 56 blocks, VALLEY_SEEK).
- Unova: Route 14 bent through lower ground (up to 53 blocks, VALLEY_SEEK).
- Unova: Route Celestial Tower path bent through lower ground (up to 62 blocks, VALLEY_SEEK).
- Unova: Lake at Y 104 moved 20 blocks to keep 24 blocks of shore from the towns its water reached (-6 blocks in) (T-12).
- Unova: Mistralton Cave cavern deepened from 67 to 77 blocks for its 18-block roof.
- Unova: Giant Chasm cavern deepened from 76 to 101 blocks for its 42-block roof.
- Unova: raised a small island for P2 Laboratory.
- Unova: 6 / Chargestone Cave: end tile left the Mistralton Cave cavern, so the route opens on the surface.
- Unova: 6 / Chargestone Cave: end tile left the Relic Passage cavern, so the route opens on the surface.
- Unova: 7 / Twist Mountain: end tile left the Clay Tunnel cavern, so the route opens on the surface.
- Unova: Mistralton Cave: entrance passage surfaces by Route 6 (access).
- Unova: Giant Chasm: entrance passage surfaces by Route 13 (access).
- Unova: Clay Tunnel: entrance passage surfaces by town:Driftveil (access).
- Unova: Relic Passage: entrance passage surfaces by town:Castelia (access).
- Unova: Relic Passage: entrance passage surfaces by town:Driftveil (access).
- Unova: Relic Castle: entrance passage surfaces by Route 4 (access).
- Unova: 9 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 12 1, Route 13 3, Route 14 9, Route 22–23 / Victory Road 3, Route Dragonspiral path 6
- Unova: Surf routes kept open: 4 tiles turned to water beside 18 W tiles, 0 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 6 (1), Route 12 (2), Route 13 (1), Route 14 (2), Route 22–23 / Victory Road (1)
- Unova: biome fix 'P2 Laboratory island': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Unova: biome fix 'Desert Resort': 1 tiles changed of 13 in its area (BIOME_FIXES): plains → desert 1.
- Unova: biome fix 'Relic Castle sands': 1 tiles changed of 1 in its area (BIOME_FIXES): desert → ancient_sands 1.
- Unova: biome fix 'Desert Resort west rim': 1 tiles changed of 3 in its area (BIOME_FIXES): wooded_badlands → badlands 1.
- Unova: biome fix 'Desert Resort north rim': 0 tiles changed of 0 in its area (BIOME_FIXES).
- Unova: biome fix 'Desert Resort oasis': 1 tiles changed of 1 in its area (BIOME_FIXES): desert → desert_oasis 1.
- Unova: biome fix 'Desert Resort east rim': 2 tiles changed of 2 in its area (BIOME_FIXES): desert → arid_highlands 2.
- Unova: biome fix 'Route 4 sandy valley': 0 tiles changed of 3 in its area (BIOME_FIXES).
- Unova: biome fix 'Icirrus marsh and Route 8': 1 tiles changed of 1 in its area (BIOME_FIXES): forested_highlands → swamp 1.
- Unova: biome fix 'Icirrus winter fringe': 1 tiles changed of 1 in its area (BIOME_FIXES): forested_highlands → ice_marsh 1.
- Unova: biome fix 'Route 13 beaches': 1 tiles changed of 1 in its area (BIOME_FIXES): forest → beach 1.
- Unova: biome fix 'Route 13 sea cliffs': 5 tiles changed of 12 in its area (BIOME_FIXES): forest → windswept_hills 5.
- Unova: biome fix 'Chargestone crags': 5 tiles changed of 5 in its area (BIOME_FIXES): windswept_forest → amethyst_canyon 3, valley_clearing → amethyst_canyon 2.
- Unova: biome fix 'Lostlorn Forest': 3 tiles changed of 3 in its area (BIOME_FIXES): old_growth_birch_forest → dark_forest 2, flower_forest → dark_forest 1.
- Unova: wetland 'Icirrus wetland': 0 shallow pools (ELEVATION_FIXES).
- Unova: biome smoothing (SMOOTHING): near-duplicates consolidated 47 tiles, majority filter 28 tiles, small patches merged 76 tiles, slivers 6 tiles, regrown to keep every biome 51 tiles. Before: 84 patches, median 3.0 tiles, largest 48, 71 under the 9-tile minimum patch; after: 49 patches, median 6 tiles, largest 60, 27 under the 9-tile minimum patch.
- Unova: altitude rule (HIGH_BIOMES): 8 tiles of cold/high-mountain biome below its band changed: rocky_mountains → windswept_forest 4, rocky_mountains → forested_highlands 2, rocky_mountains → old_growth_birch_forest 1, rocky_mountains → forest 1.
- Unova: biome fix 'Desert Resort lush edge': 0 tiles changed of 0 in its area (BIOME_FIXES, late).
- Unova: 6 river points lowered to their ground (at most 7 blocks).
- Hoenn: placed as on the world map, 1.86x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Unova: placed as on the world map, 1.00x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Sinnoh: placed as on the world map, 1.66x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Johto: Ruins of Alph moved out of a city's suburb band to tile [17, 18].
- Johto: Ruins of Alph (2) moved out of a city's suburb band to tile [15, 18].
- Johto: Ruins of Alph (3) moved out of a city's suburb band to tile [19, 18].
- Johto: National Park moved out of a city's suburb band to tile [12, 13].
- Kanto: Power Plant moved out of a city's suburb band to tile [8, 50].
- Hoenn: Weather Institute moved out of a city's suburb band to tile [17, 25].
- Hoenn: Route 118 garden moved out of a city's suburb band to tile [19, 14].
- Hoenn: Route 119 lookout moved out of a city's suburb band to tile [20, 15].
- Hoenn: Berry Master's garden moved out of a city's suburb band to tile [23, 26].
- Hoenn: Safari Zone (2) moved out of a city's suburb band to tile [21, 13].
- Hoenn: Safari Zone (3) moved out of a city's suburb band to tile [22, 13].
- Sinnoh: Turnback Cave moved out of a city's suburb band to tile [25, 27].
- Sinnoh: Valor Cavern moved out of a city's suburb band to tile [30, 27].
- Sinnoh: Pokémon League moved out of a city's suburb band to tile [18, 33].
- Sinnoh: Solaceon Ruins moved out of a city's suburb band to tile [23, 24].
- Sinnoh: Great Marsh moved out of a city's suburb band to tile [32, 23].
- Sinnoh: Hotel Grand Lake garden (2) moved out of a city's suburb band to tile [23, 23].
- Sinnoh: Pokémon Mansion moved out of a city's suburb band to tile [28, 18].
- Unova: Relic Castle ruins moved out of a city's suburb band to tile [26, 21].
- Unova: Relic Castle ruins (2) moved out of a city's suburb band to tile [25, 18].
- Unova: Relic Castle ruins (3) moved out of a city's suburb band to tile [26, 23].
- Unova: Relic Castle ruins (4) moved out of a city's suburb band to tile [26, 20].
- Unova: Entralink moved out of a city's suburb band to tile [17, 22].
- Johto: cave biome Mt. Mortar dripstone: minecraft:dripstone_caves under a 548-block circle (CAVE_BIOMES).
- Kanto: cave biome Mt. Moon dripstone: minecraft:dripstone_caves under a 96-block circle (CAVE_BIOMES).
- Hoenn: cave biome Fiery Path: minecraft:sulfur_caves under a 487-block circle (CAVE_BIOMES).
- Hoenn: cave biome Route 119 lush caves: minecraft:lush_caves under a 108-block circle (CAVE_BIOMES).
- Sinnoh: cave biome Turnback Cave: minecraft:deep_dark under a 449-block circle (CAVE_BIOMES).
- Unova: cave biome Chargestone dripstone: minecraft:dripstone_caves under a 84-block circle (CAVE_BIOMES).
- League link: Kanto League at -920, -840 <-> Johto League on a sky island at 1000000, 150, 0.
- Stronghold: always under Kanto + Johto at x=-2360, z=-600 (tile 9, 12: inland, away from towns, roads, caves and lakes).
