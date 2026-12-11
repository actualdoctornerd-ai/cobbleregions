# Atlas → Cobble Regions conversion report

Scale: **480 blocks per atlas unit**, 80-block tiles (6 tiles per unit; each atlas tile = 0.75 tiles).
Each landmass has a 5-tile margin; where the atlas land runs off its frame it continues into a ragged coast. Frames are 0 blocks apart. Towns, ports, roads, rivers, lakes, caverns and heights keep their size in blocks; only the wilderness changes with the scale.

## Landmasses

| Landmass | Tiles | Blocks | North-west corner | Towns | Roads | Cave tunnels | Caverns | Rivers | Lakes | Placed structures |
|---|---|---|---|---|---|---|---|---|---|---|
| Kanto + Johto | 106 × 58 | 8,480 × 4,640 | -6400, -2320 | 20 | 29 | 22 | 12 | 5 | 2 | 39 |
| Hoenn | 82 × 58 | 6,560 × 4,640 | -6080, 2720 | 16 | 17 | 10 | 8 | 9 | 3 | 35 |
| Sinnoh | 70 × 70 | 5,600 × 5,600 | -9760, 8160 | 17 | 21 | 19 | 12 | 7 | 12 | 39 |
| Unova | 76 × 70 | 6,080 × 5,600 | 5120, 0 | 19 | 30 | 14 | 8 | 2 | 3 | 17 |

## Ocean between landmasses (closest coasts)

- Kanto + Johto ↔ Hoenn: 2,038 blocks
- Kanto + Johto ↔ Sinnoh: 7,307 blocks
- Kanto + Johto ↔ Unova: 4,240 blocks
- Hoenn ↔ Sinnoh: 2,006 blocks
- Hoenn ↔ Unova: 5,412 blocks
- Sinnoh ↔ Unova: 10,884 blocks

World spawn: Pallet Town, x=-960, z=560.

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
- Johto: `cobbleregions:daycare_route34` → Goldenrod, landmark at tile [39, 26], 2 tile(s) from the town edge, outside the town surroundings (forest)
- Kanto: `cobbleverse:team_rocket_tower` → Saffron, on its city plot (or beside the city if too big)
- Kanto: `cobbleregions:pokemon_tower` → Lavender, swapped into the village (or beside it if too big)
- Kanto: `cobbleregions:daycare_route5` → Saffron, landmark at tile [18, 84], 2 tile(s) from the town edge, outside the town surroundings (grass)
- Hoenn: `cobbleregions:daycare_route117` → Mauville, landmark at tile [25, 23], 2 tile(s) from the town edge, outside the town surroundings (dry)
- Sinnoh: `cobbleverse:team_galactic_hq` → Veilstone, on its city plot (or beside the city if too big)
- Sinnoh: `cobbleverse:eterna_building` → Eterna, swapped into the village (or beside it if too big)
- Sinnoh: `cobbleverse:wind_plant` → Floaroma, landmark at tile [43, 20], 2 tile(s) from the town edge, outside the town surroundings (floral)

Random copies of these are banned (structures.legendaryPatterns). The pack has no Team Aqua/Magma, Plasma, Flare, Skull or Yell buildings; stand-ins for the Aqua and Magma hideouts, the Game Corners and the Galactic Warehouse are in TOWN_BUILDINGS and RUINS.

## Ports (PORT_TOWNS)

Cobble Regions builds each pier (and lighthouse) from places.json "ports" (gen/PortDecorator).

| Town | Sea side | Was on open sea | Now | Tiles turned to sea | Inlet length | Pier at tile | Ship | Lighthouse |
|---|---|---|---|---|---|---|---|---|
| Olivine (Johto) | S | yes | yes | 0 | — | [27, 20] | moored boat (Cobble Regions) | on the shore, W end |
| Cianwood (Johto) | E | no | yes | 5 | — | [35, 14] | — | — |
| Vermilion (Kanto) | S | yes | yes | 0 | — | [31, 84] | — | — |
| Cinnabar (Kanto) | S | yes | yes | 0 | — | [45, 69] | moored boat (Cobble Regions) | — |
| Dewford (Hoenn) | S | yes | yes | 0 | — | [48, 15] | moored boat (Cobble Regions) | — |
| Slateport (Hoenn) | E | yes | yes | 0 | — | [38, 29] | moored boat (Cobble Regions) | — |
| Lilycove (Hoenn) | E | no | yes | 2 | — | [21, 45] | moored boat (Cobble Regions) | — |
| Mossdeep (Hoenn) | S | yes | yes | 0 | — | [26, 62] | — | — |
| Sunyshore (Sinnoh) | E | yes | yes | 0 | — | [53, 60] | — | on the shore, N end |
| Canalave (Sinnoh) | W | yes | yes | 0 | — | [50, 8] | moored boat (Cobble Regions) | — |
| Snowpoint (Sinnoh) | E | yes | yes | 0 | — | [10, 30] | moored boat (Cobble Regions) | — |
| Fight Area (Sinnoh) | W | no | yes | 2 | — | [26, 44] | moored boat (Cobble Regions) | — |
| Castelia (Unova) | S | yes | yes | 0 | — | [55, 41] | moored boat (Cobble Regions) | — |
| Driftveil (Unova) | E | yes | yes | 0 | — | [39, 27] | — | — |
| Undella (Unova) | E | yes | yes | 0 | — | — | — | — |
| Virbank (Unova) | E | yes | yes | 0 | — | [50, 25] | moored boat (Cobble Regions) | — |
| Humilau (Unova) | S | yes | yes | 1 | — | [19, 66] | — | — |

## Legendary sites and leagues placed

- Johto: Whirl Islands inner chamber → `cobbleverse:whirl_island` at tile [40, 18]
- Johto: Ilex Forest shrine → `cobbleverse:celebi_shrine` at tile [41, 24]
- Johto: Route 34 Day Care → `cobbleregions:daycare_route34` at tile [39, 26]
- Johto: Ruins of Alph → `minecraft:trail_ruins` at tile [30, 31]
- Johto: Ruins of Alph (2) → `cobblemon:ruins/stonjourner_henge_ruins` at tile [28, 31]
- Johto: Ruins of Alph (3) → `cobblemon:ruins/sol_henge_ruins` at tile [30, 29]
- Johto: Ruins of Alph (4) → `cobblemon:ruins/luna_henge_ruins` at tile [30, 33]
- Johto: Ruins of Alph (5) → `cobblemon:ruins/toppled_pillars_ruins` at tile [32, 31]
- Johto: Sprout Tower → `cobbleregions:sprout_tower` at tile [23, 34]
- Johto: Team Rocket Hideout → `cobblemon:ruins/hidden_bunker_ruins` at tile [21, 34]
- Johto: Embedded Tower → `terralith:mage_tower_winter` at tile [35, 8]
- Johto: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [29, 7]
- Johto: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [28, 5]
- Johto: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [30, 9]
- Johto: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [31, 6]
- Johto: National Park → `cobblemon:habitats/flowerbed_clearing` at tile [25, 25]
- Johto: National Park (2) → `cobblemon:habitats/pinkflowerbed_clearing` at tile [24, 24]
- Johto: National Park (3) → `cobblemon:habitats/sunflowerbed_clearing` at tile [24, 26]
- Johto: National Park (4) → `cobblemon:habitats/freshwater_pond` at tile [26, 24]
- Johto: Lake of Rage lookout → `mega_showdown:observatory` at tile [9, 38]
- Johto: Safari Zone gate → `cobblemon:ruins/old_garden_ruins` at tile [30, 6]
- Johto: Mr. Pokémon's house → `terralith:valley_lodge` at tile [33, 37]
- Johto: Moomoo Farm → `terralith:valley_lodge` at tile [24, 16]
- Johto: Moomoo Farm (2) → `cobblemon:habitats/berry_patch` at tile [23, 15]
- Kanto: Power Plant → `cobbleverse:legendary/zapdos` at tile [17, 95]
- Kanto: Mt. Ember → `cobbleverse:legendary/moltres` at tile [51, 61]
- Kanto: Indigo Plateau → `cobbleverse:kanto_league` at tile [11, 59]
- Kanto: Route 5 Day Care → `cobbleregions:daycare_route5` at tile [18, 84]
- Kanto: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [36, 82]
- Kanto: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [38, 81]
- Kanto: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [38, 83]
- Kanto: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [35, 81]
- Kanto: Pokémon Mansion → `cobblemon:ruins/deserted_town_center_ruins` at tile [43, 66]
- Kanto: Lavender cemetery → `cobbleverse:crown_cemetery` at tile [19, 90]
- Kanto: Birth Island (Deoxys) → `cobbleverse:mythical/deoxys` at tile [52, 55]
- Kanto: Bill's Sea Cottage → `terralith:witch_hut` at tile [7, 90]
- Kanto: Seafoam Islands (Articuno) → `cobbleverse:legendary/articuno` at tile [47, 78]
- Johto: Tohjo Falls shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [30, 59]
- Johto: Route 26 lookout → `mega_showdown:observatory` at tile [30, 61]
- Hoenn: Sky Pillar → `cobbleverse:sky_pillar` at tile [48, 44]
- Hoenn: Desert Ruins Route 111 → `cobbleverse:legendary/regirock` at tile [21, 29]
- Hoenn: Island Cave → `cobbleverse:legendary/regice` at tile [40, 7]
- Hoenn: Ancient Tomb Route 120 → `cobbleverse:legendary/registeel` at tile [18, 35]
- Hoenn: Seafloor Cavern awakening chamber → `cobbleverse:legendary/kyogre` at tile [20, 75]
- Hoenn: Crescent Isle → `cobbleverse:crescent_isle` at tile [40, 64]
- Hoenn: League / Victory Road → `cobbleverse:hoenn_league` at tile [26, 68]
- Hoenn: Route 117 Day Care → `cobbleregions:daycare_route117` at tile [25, 23]
- Hoenn: Desert Ruins surroundings (1) → `cobblemon:ruins/deserted_monument_ruins` at tile [20, 30]
- Hoenn: Desert Ruins surroundings (2) → `cobblemon:ruins/deserted_gimmi_tower` at tile [22, 30]
- Hoenn: Mt. Chimney (Groudon) → `cobbleverse:legendary/groudon` at tile [17, 23]
- Hoenn: Sealed Chamber → `repurposed_structures:temple_ocean` at tile [38, 35]
- Hoenn: Mt. Pyre → `cobbleverse:crown_cemetery` at tile [35, 35]
- Hoenn: Weather Institute → `mega_showdown:observatory` at tile [19, 39]
- Hoenn: Faraway Island (Mew) → `cobbleverse:mythical/mew` at tile [52, 33]
- Hoenn: Meteor Falls (Jirachi) → `cobbleverse:mythical/jirachi` at tile [16, 12]
- Hoenn: Southern Island → `cobbleverse:secret_garden` at tile [52, 50]
- Hoenn: Abandoned Ship → `minecraft:shipwreck` at tile [44, 24]
- Hoenn: Route 103 lookout → `mega_showdown:observatory` at tile [29, 23]
- Hoenn: Route 113 ash ruins → `cobblemon:ruins/toppled_pillars_ruins` at tile [16, 26]
- Hoenn: Route 118 garden → `cobblemon:ruins/old_garden_ruins` at tile [25, 34]
- Hoenn: Route 119 lookout → `mega_showdown:observatory` at tile [27, 39]
- Hoenn: Berry Master's garden → `cobblemon:ruins/old_garden_ruins` at tile [28, 35]
- Hoenn: Lavaridge hot springs → `cobbleregions:hot_spring` at tile [19, 18]
- Hoenn: Lavaridge hot springs (2) → `cobblemon:habitats/thermal_crevices` at tile [18, 17]
- Hoenn: Mossdeep Space Center → `cobbleregions:rocket_gantry` at tile [21, 62]
- Hoenn: Mossdeep Space Center (2) → `mega_showdown:observatory` at tile [20, 61]
- Hoenn: Battle Frontier → `cobblemon:ruins/meteor_battleground_ruins` at tile [43, 58]
- Hoenn: Magma Hideout (1) → `cobblemon:ruins/hidden_bunker_ruins` at tile [17, 20]
- Hoenn: Team Aqua Hideout → `cobblemon:ruins/hidden_bunker_ruins` at tile [17, 40]
- Hoenn: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [18, 40]
- Hoenn: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [16, 39]
- Hoenn: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [19, 38]
- Hoenn: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [17, 38]
- Hoenn: Mirage Tower (1) → `cobblemon:ruins/sunscorched_gimmi_tower` at tile [19, 30]
- Sinnoh: Spear Pillar → `cobbleverse:spear_pillar` at tile [38, 32]
- Sinnoh: Turnback Cave → `legendarymonuments:turnback_cave` at tile [45, 51]
- Sinnoh: Verity Cavern → `legendarymonuments:lake_verity` at tile [58, 11]
- Sinnoh: Valor Cavern → `legendarymonuments:lake_valor` at tile [51, 47]
- Sinnoh: Acuity Cavern → `legendarymonuments:lake_acuity` at tile [9, 24]
- Sinnoh: Fullmoon Island → `cobbleverse:fullmoon_island` at tile [13, 5]
- Sinnoh: Route 224 white rock and Seabreak Path access → `cobbleverse:flower_paradise` at tile [24, 62]
- Sinnoh: Snowpoint Temple → `cobbleverse:snowpoint_temple` at tile [7, 28]
- Sinnoh: Pokémon League → `cobbleverse:sinnoh_league` at tile [34, 59]
- Sinnoh: Valley Windworks → `cobbleverse:wind_plant` at tile [43, 20]
- Sinnoh: Solaceon Ruins → `minecraft:stronghold` at tile [44, 44]
- Sinnoh: Sea Temple (Manaphy) → `cobbleverse:mythical/manaphy` at tile [63, 54]
- Sinnoh: Old Chateau → `minecraft:mansion` at tile [37, 19]
- Sinnoh: Rock Peak Ruins → `cobbleverse:split_decision_temple` at tile [19, 53]
- Sinnoh: Iceberg Ruins → `cobblemon:ruins/frozen_altar_ruins` at tile [25, 30]
- Sinnoh: Ramanas Park → `cobblemon:ruins/old_garden_ruins` at tile [62, 24]
- Sinnoh: Ramanas Park (2) → `cobbleregions:dyna_tree` at tile [60, 24]
- Sinnoh: Newmoon Island → `cobblemon:ruins/old_garden_ruins` at tile [12, 15]
- Sinnoh: Eterna dragon statue → `cobblemon:ruins/fallen_statue_ruins` at tile [30, 29]
- Sinnoh: Celestic shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [30, 31]
- Sinnoh: Great Marsh → `cobblemon:habitats/freshwater_pond` at tile [54, 43]
- Sinnoh: Great Marsh (2) → `cobblemon:habitats/berry_patch` at tile [52, 42]
- Sinnoh: Great Marsh (3) → `cobblemon:habitats/lush_peat_bog` at tile [53, 45]
- Sinnoh: Great Marsh (4) → `minecraft:abandoned_camp_swamp` at tile [55, 41]
- Sinnoh: Hotel Grand Lake garden → `cobblemon:ruins/old_garden_ruins` at tile [51, 48]
- Sinnoh: Hotel Grand Lake garden (2) → `terralith:valley_lodge` at tile [50, 47]
- Sinnoh: Route 218 lookout → `mega_showdown:observatory` at tile [52, 7]
- Sinnoh: Route 222 ruins → `cobblemon:ruins/toppled_pillars_ruins` at tile [51, 51]
- Sinnoh: Route 229 shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [25, 54]
- Sinnoh: Oreburgh Mine → `terralith:underground/mining_outpost` at tile [56, 23]
- Sinnoh: Oreburgh Mine (2) → `repurposed_structures:mineshaft_stone` at tile [55, 22]
- Sinnoh: Battle Frontier → `cobblemon:ruins/meteor_battleground_ruins` at tile [29, 45]
- Sinnoh: Floaroma Meadow → `cobblemon:habitats/pinkflowerbed_clearing` at tile [39, 14]
- Sinnoh: Floaroma Meadow (2) → `cobblemon:habitats/sunflowerbed_clearing` at tile [38, 15]
- Sinnoh: Floaroma Meadow (3) → `cobblemon:habitats/flowerbed_clearing` at tile [40, 15]
- Sinnoh: Fuego Ironworks → `terralith:underground/old_refinery` at tile [45, 20]
- Sinnoh: Pokémon Mansion → `repurposed_structures:mansion_oak` at tile [53, 38]
- Sinnoh: Pokémon Mansion (2) → `cobblemon:habitats/flowerbed_clearing` at tile [52, 37]
- Sinnoh: Great Marsh observatory → `mega_showdown:observatory` at tile [61, 42]
- Unova: Floccesy Ranch → `cobblemon:ruins/old_garden_ruins` at tile [45, 17]
- Unova: Relic Castle ruins → `cobblemon:ruins/deserted_town_center_ruins` at tile [46, 39]
- Unova: Relic Castle ruins (2) → `cobblemon:ruins/deserted_monument_ruins` at tile [46, 37]
- Unova: Relic Castle ruins (3) → `cobblemon:ruins/sunscorched_shaded_ruins` at tile [46, 41]
- Unova: Relic Castle ruins (4) → `cobblemon:ruins/deserted_tower_ruins` at tile [48, 39]
- Unova: Dragonspiral Tower → `terralith:mage_tower_summer` at tile [15, 23]
- Unova: Celestial Tower → `cobblemon:ruins/temperate_gimmi_tower` at tile [23, 17]
- Unova: Abundant Shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [34, 57]
- Unova: Abundant Shrine (2) → `cobblemon:habitats/freshwater_pond` at tile [33, 56]
- Unova: Entralink → `mega_showdown:wishing_weald` at tile [29, 40]
- Unova: Strange House → `terralith:witch_hut` at tile [31, 55]
- Unova: P2 Laboratory → `mega_showdown:observatory` at tile [64, 57]
- Unova: Rumination Field → `cobblemon:ruins/toppled_pillars_ruins` at tile [47, 56]
- Unova: Victory Road Trial Chamber → `minecraft:trial_chambers` at tile [15, 49]
- Unova: Twist Mountain mine → `repurposed_structures:mineshaft_icy` at tile [25, 24]
- Unova: N's Castle → `repurposed_structures:mansion_snowy` at tile [10, 51]
- Unova: Dreamyard → `terralith:underground/old_refinery` at tile [46, 66]

## Ruins, cave dressing and other landmarks

Stand-ins from the pack (docs/research/ruins-and-landmarks-proposal.md). Not banned unless legendary: their random copies still spawn, and one structure may stand in for several sites.

| Region | Site | Structure | Tile | How |
|---|---|---|---|---|
| Johto | Dragon’s Den | `cobblemon:ruins/ancient_dais_ruins` | [16, 47] | cavern floor, roof 36, depth 123 |
| Johto | Mt. Silver | `cobblemon:habitats/thermal_crevices` | [26, 52] | cavern floor, roof 12, depth 122 |
| Johto | Ruins of Alph · chambers | `mega_showdown:archaeological_site` | [30, 30] | cavern floor, roof 15, depth 64 |
| Johto | Ruins of Alph | `minecraft:trail_ruins` | [30, 31] | at its atlas spot |
| Johto | Ruins of Alph (2) | `cobblemon:ruins/stonjourner_henge_ruins` | [28, 31] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (3) | `cobblemon:ruins/sol_henge_ruins` | [30, 29] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (4) | `cobblemon:ruins/luna_henge_ruins` | [30, 33] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (5) | `cobblemon:ruins/toppled_pillars_ruins` | [32, 31] | cluster within 120 blocks of Ruins of Alph |
| Johto | Sprout Tower | `cobbleregions:sprout_tower` | [23, 34] | at its atlas spot |
| Johto | Team Rocket Hideout | `cobblemon:ruins/hidden_bunker_ruins` | [21, 34] | beside Mahogany |
| Johto | Embedded Tower | `terralith:mage_tower_winter` | [35, 8] | at its atlas spot, 1 tile(s) from the atlas spot (anchor ground, depth 1) |
| Johto | Safari Zone | `cobblemon:habitats/freshwater_pond` | [29, 7] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [28, 5] | cluster within 160 blocks of Safari Zone |
| Johto | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [30, 9] | cluster within 160 blocks of Safari Zone |
| Johto | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [31, 6] | cluster within 160 blocks of Safari Zone |
| Johto | National Park | `cobblemon:habitats/flowerbed_clearing` | [25, 25] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | National Park (2) | `cobblemon:habitats/pinkflowerbed_clearing` | [24, 24] | cluster within 80 blocks of National Park |
| Johto | National Park (3) | `cobblemon:habitats/sunflowerbed_clearing` | [24, 26] | cluster within 80 blocks of National Park |
| Johto | National Park (4) | `cobblemon:habitats/freshwater_pond` | [26, 24] | cluster within 80 blocks of National Park |
| Johto | Lake of Rage lookout | `mega_showdown:observatory` | [9, 38] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Safari Zone gate | `cobblemon:ruins/old_garden_ruins` | [30, 6] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Mr. Pokémon's house | `terralith:valley_lodge` | [33, 37] | beside Cherrygrove |
| Johto | Moomoo Farm | `terralith:valley_lodge` | [24, 16] | beside Olivine |
| Johto | Moomoo Farm (2) | `cobblemon:habitats/berry_patch` | [23, 15] | cluster within 60 blocks of Moomoo Farm |
| Kanto | Cerulean Cave | `cobblemon:ruins/mossy_oubliette_ruins` | [12, 80] | cavern floor, roof 33, depth 120, sunk 24 |
| Kanto | Seafoam Islands | `cobblemon:habitats/snowy_grotto` | [44, 76] | cavern floor, roof 20, depth 66 |
| Kanto | Safari Zone | `cobblemon:habitats/freshwater_pond` | [36, 82] | at its atlas spot |
| Kanto | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [38, 81] | cluster within 160 blocks of Safari Zone |
| Kanto | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [38, 83] | cluster within 160 blocks of Safari Zone |
| Kanto | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [35, 81] | cluster within 160 blocks of Safari Zone |
| Kanto | Pokémon Mansion | `cobblemon:ruins/deserted_town_center_ruins` | [43, 66] | beside Cinnabar |
| Kanto | Lavender cemetery | `cobbleverse:crown_cemetery` | [19, 90] | beside Lavender |
| Kanto | Birth Island (Deoxys) | `cobbleverse:mythical/deoxys` | [52, 55] | on an island, 5 tile(s) from the atlas spot |
| Kanto | Bill's Sea Cottage | `terralith:witch_hut` | [7, 90] | at its atlas spot, 1 tile(s) from the atlas spot |
| Kanto | Seafoam Islands (Articuno) | `cobbleverse:legendary/articuno` | [47, 78] | at its atlas spot |
| Johto | Tohjo Falls shrine | `cobblemon:ruins/ancient_dais_ruins` | [30, 59] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Route 26 lookout | `mega_showdown:observatory` | [30, 61] | at its atlas spot, 1 tile(s) from the atlas spot |
| Kanto | Indigo Plateau | `cobbleverse:kanto_league` | [11, 59] | Indigo Plateau complex: facing S (clockwise_90), west/north of the shared plaza, one pad height |
| Johto | Ilex Forest shrine | `cobbleverse:celebi_shrine` | [41, 24] | levelled pad r=20, blend 24, sunk 1 |
| Johto | Route 34 Day Care | `cobbleregions:daycare_route34` | [39, 26] | levelled pad r=22, blend 24, sunk 1 |
| Johto | Ruins of Alph (5) | `cobblemon:ruins/toppled_pillars_ruins` | [32, 31] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Sprout Tower | `cobbleregions:sprout_tower` | [23, 34] | levelled pad r=18, blend 24, sunk 1 |
| Johto | Embedded Tower | `terralith:mage_tower_winter` | [35, 8] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Lake of Rage lookout | `mega_showdown:observatory` | [9, 38] | levelled pad r=13, blend 24, sunk 1 |
| Johto | Safari Zone gate | `cobblemon:ruins/old_garden_ruins` | [30, 6] | levelled pad r=17, blend 24, sunk 1 |
| Johto | Mr. Pokémon's house | `terralith:valley_lodge` | [33, 37] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Moomoo Farm | `terralith:valley_lodge` | [24, 16] | levelled pad r=19, blend 24, sunk 1 |
| Kanto | Power Plant | `cobbleverse:legendary/zapdos` | [17, 95] | levelled pad r=23, blend 24, sunk 1 |
| Kanto | Mt. Ember | `cobbleverse:legendary/moltres` | [51, 61] | levelled pad r=25, blend 24, sunk 1 |
| Kanto | Route 5 Day Care | `cobbleregions:daycare_route5` | [18, 84] | levelled pad r=22, blend 24, sunk 1 |
| Kanto | Pokémon Mansion | `cobblemon:ruins/deserted_town_center_ruins` | [43, 66] | levelled pad r=21, blend 24, sunk 1 |
| Kanto | Lavender cemetery | `cobbleverse:crown_cemetery` | [19, 90] | levelled pad r=35, blend 24, sunk 1 |
| Kanto | Birth Island (Deoxys) | `cobbleverse:mythical/deoxys` | [52, 55] | levelled pad r=41, blend 32, sunk 3 |
| Kanto | Bill's Sea Cottage | `terralith:witch_hut` | [7, 90] | levelled pad r=11, blend 24, sunk 1 |
| Kanto | Seafoam Islands (Articuno) | `cobbleverse:legendary/articuno` | [47, 78] | levelled pad r=17, blend 24, sunk 2 |
| Johto | Tohjo Falls shrine | `cobblemon:ruins/ancient_dais_ruins` | [30, 59] | levelled pad r=17, blend 24, sunk 1 |
| Johto | Route 26 lookout | `mega_showdown:observatory` | [30, 61] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Granite Cave | `mega_showdown:mega_site` | [46, 12] | cavern floor, roof 18, depth 50 |
| Hoenn | Meteor Falls | `mega_showdown:megaroid` | [17, 13] | cavern floor, roof 18, depth 169 |
| Hoenn | Shoal Cave | `cobblemon:habitats/snowy_grotto` | [20, 61] | cavern floor, roof 20, depth 62 |
| Hoenn | Seafloor Cavern | `cobblemon:shipwreck_coves/submerged_shipwreck_cove` | [34, 61] | cavern floor, roof 44, depth 73 |
| Hoenn | New Mauville | `terralith:underground/old_refinery` | [29, 28] | cavern floor, roof 20, depth 53 |
| Hoenn | Desert Ruins surroundings (1) | `cobblemon:ruins/deserted_monument_ruins` | [20, 30] | cluster within 100 blocks of Desert Ruins surroundings |
| Hoenn | Desert Ruins surroundings (2) | `cobblemon:ruins/deserted_gimmi_tower` | [22, 30] | cluster within 100 blocks of Desert Ruins surroundings |
| Hoenn | Mt. Chimney (Groudon) | `cobbleverse:legendary/groudon` | [17, 23] | at its atlas spot (anchor seabed, depth 2, centre True) |
| Hoenn | Mt. Chimney (Groudon) | `(crater lake)` | [17, 23] | round lake r=78, water 34 below the rim, 64-block slopes, 24 deep |
| Hoenn | Sealed Chamber | `repurposed_structures:temple_ocean` | [38, 35] | on open water (1 tiles clear) (anchor seabed, depth 1) |
| Hoenn | Mt. Pyre | `cobbleverse:crown_cemetery` | [35, 35] | at its atlas spot |
| Hoenn | Weather Institute | `mega_showdown:observatory` | [19, 39] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Faraway Island (Mew) | `cobbleverse:mythical/mew` | [52, 33] | on an island |
| Hoenn | Meteor Falls (Jirachi) | `cobbleverse:mythical/jirachi` | [16, 12] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Southern Island | `cobbleverse:secret_garden` | [52, 50] | on open water (4 tiles clear), 2 tile(s) from the atlas spot (anchor sea, depth 35) |
| Hoenn | Abandoned Ship | `minecraft:shipwreck` | [44, 24] | on open water (1 tiles clear), 1 tile(s) from the atlas spot |
| Hoenn | Route 103 lookout | `mega_showdown:observatory` | [29, 25] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 113 ash ruins | `cobblemon:ruins/toppled_pillars_ruins` | [16, 26] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 118 garden | `cobblemon:ruins/old_garden_ruins` | [25, 34] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 119 lookout | `mega_showdown:observatory` | [27, 39] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Berry Master's garden | `cobblemon:ruins/old_garden_ruins` | [28, 35] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` | [19, 18] | beside Lavaridge |
| Hoenn | Lavaridge hot springs (2) | `cobblemon:habitats/thermal_crevices` | [18, 17] | cluster within 40 blocks of Lavaridge hot springs |
| Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` | [21, 62] | beside Mossdeep |
| Hoenn | Mossdeep Space Center (2) | `mega_showdown:observatory` | [20, 61] | cluster within 60 blocks of Mossdeep Space Center |
| Hoenn | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [43, 58] | on an island, 1 tile(s) from the atlas spot |
| Hoenn | Magma Hideout (1) | `cobblemon:ruins/hidden_bunker_ruins` | [17, 20] | cluster within 200 blocks of Magma Hideout |
| Hoenn | Team Aqua Hideout | `cobblemon:ruins/hidden_bunker_ruins` | [17, 40] | beside Lilycove |
| Hoenn | Safari Zone | `cobblemon:habitats/freshwater_pond` | [18, 40] | beside Lilycove |
| Hoenn | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [16, 39] | cluster within 160 blocks of Safari Zone |
| Hoenn | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [19, 38] | cluster within 160 blocks of Safari Zone |
| Hoenn | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [17, 38] | cluster within 160 blocks of Safari Zone |
| Hoenn | Mirage Tower (1) | `cobblemon:ruins/sunscorched_gimmi_tower` | [19, 30] | cluster within 160 blocks of Mirage Tower |
| Hoenn | Desert Ruins Route 111 | `cobbleverse:legendary/regirock` | [21, 29] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Island Cave | `cobbleverse:legendary/regice` | [40, 7] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Ancient Tomb Route 120 | `cobbleverse:legendary/registeel` | [18, 35] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | League / Victory Road | `cobbleverse:hoenn_league` | [26, 68] | levelled pad r=82, blend 32, sunk 1 |
| Hoenn | Route 117 Day Care | `cobbleregions:daycare_route117` | [25, 23] | levelled pad r=22, blend 24, sunk 1 |
| Hoenn | Mt. Pyre | `cobbleverse:crown_cemetery` | [35, 35] | levelled pad r=35, blend 24, sunk 1 |
| Hoenn | Weather Institute | `mega_showdown:observatory` | [19, 39] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Faraway Island (Mew) | `cobbleverse:mythical/mew` | [52, 33] | levelled pad r=29, blend 24, sunk 2 |
| Hoenn | Meteor Falls (Jirachi) | `cobbleverse:mythical/jirachi` | [16, 12] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Route 103 lookout | `mega_showdown:observatory` | [29, 25] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Route 113 ash ruins | `cobblemon:ruins/toppled_pillars_ruins` | [16, 26] | levelled pad r=19, blend 24, sunk 1 |
| Hoenn | Route 118 garden | `cobblemon:ruins/old_garden_ruins` | [25, 34] | levelled pad r=17, blend 24, sunk 1 |
| Hoenn | Route 119 lookout | `mega_showdown:observatory` | [27, 39] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Berry Master's garden | `cobblemon:ruins/old_garden_ruins` | [28, 35] | levelled pad r=17, blend 24, sunk 1 |
| Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` | [19, 18] | levelled pad r=22, blend 24, sunk 3 |
| Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` | [21, 62] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Mossdeep Space Center (2) | `mega_showdown:observatory` | [20, 61] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [43, 58] | levelled pad r=26, blend 24, sunk 1 |
| Sinnoh | Solaceon Ruins | `minecraft:stronghold` | [44, 44] | replaces the Solaceon Ruins cavern (anchor buried, depth 6, without ['minecraft:shpr']) |
| Sinnoh | Stark Mountain | `legendarymonuments:stark_mountain` | [13, 51] | cavern floor, roof 14, depth 213, sunk 4 |
| Sinnoh | Iron Island | `cobblemon:ruins/hidden_bunker_ruins` | [30, 13] | cavern floor, roof 23, depth 31 |
| Sinnoh | Grand Underground · southeast sector | `cobblemon:habitats/lush_cenote` | [59, 44] | cavern floor, roof 25, depth 111 |
| Sinnoh | Grand Underground · northeast sector | `cobblemon:habitats/thermal_crevices` | [21, 48] | cavern floor, roof 12, depth 78 |
| Sinnoh | Grand Underground · northern sector | `cobblemon:habitats/snowy_grotto` | [15, 25] | cavern floor, roof 20, depth 120 |
| Sinnoh | Sea Temple (Manaphy) | `cobbleverse:mythical/manaphy` | [63, 54] | on open water (5 tiles clear), 9 tile(s) from the atlas spot |
| Sinnoh | Old Chateau | `minecraft:mansion` | [37, 19] | at its atlas spot |
| Sinnoh | Rock Peak Ruins | `cobbleverse:split_decision_temple` | [19, 53] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Iceberg Ruins | `cobblemon:ruins/frozen_altar_ruins` | [25, 30] | at its atlas spot |
| Sinnoh | Ramanas Park | `cobblemon:ruins/old_garden_ruins` | [62, 24] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Ramanas Park (2) | `cobbleregions:dyna_tree` | [60, 24] | cluster within 120 blocks of Ramanas Park |
| Sinnoh | Newmoon Island | `cobblemon:ruins/old_garden_ruins` | [12, 15] | on an island, 3 tile(s) from the atlas spot |
| Sinnoh | Eterna dragon statue | `cobblemon:ruins/fallen_statue_ruins` | [30, 29] | beside Eterna |
| Sinnoh | Celestic shrine | `cobblemon:ruins/ancient_dais_ruins` | [30, 31] | beside Celestic |
| Sinnoh | Great Marsh | `cobblemon:habitats/freshwater_pond` | [54, 43] | at its atlas spot |
| Sinnoh | Great Marsh (2) | `cobblemon:habitats/berry_patch` | [52, 42] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Great Marsh (3) | `cobblemon:habitats/lush_peat_bog` | [53, 45] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Great Marsh (4) | `minecraft:abandoned_camp_swamp` | [55, 41] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Hotel Grand Lake garden | `cobblemon:ruins/old_garden_ruins` | [51, 48] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Hotel Grand Lake garden (2) | `terralith:valley_lodge` | [50, 47] | cluster within 60 blocks of Hotel Grand Lake garden |
| Sinnoh | Route 218 lookout | `mega_showdown:observatory` | [52, 7] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Route 222 ruins | `cobblemon:ruins/toppled_pillars_ruins` | [51, 51] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Route 229 shrine | `cobblemon:ruins/ancient_dais_ruins` | [25, 54] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` | [56, 23] | beside Oreburgh (anchor ground, depth 1) |
| Sinnoh | Oreburgh Mine (2) | `repurposed_structures:mineshaft_stone` | [55, 22] | cluster within 60 blocks of Oreburgh Mine (anchor buried, depth 8) |
| Sinnoh | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [29, 45] | beside Fight Area |
| Sinnoh | Floaroma Meadow | `cobblemon:habitats/pinkflowerbed_clearing` | [39, 14] | beside Floaroma |
| Sinnoh | Floaroma Meadow (2) | `cobblemon:habitats/sunflowerbed_clearing` | [38, 15] | cluster within 60 blocks of Floaroma Meadow |
| Sinnoh | Floaroma Meadow (3) | `cobblemon:habitats/flowerbed_clearing` | [40, 15] | cluster within 60 blocks of Floaroma Meadow |
| Sinnoh | Fuego Ironworks | `terralith:underground/old_refinery` | [45, 20] | beside Floaroma (anchor ground, depth 1) |
| Sinnoh | Pokémon Mansion | `repurposed_structures:mansion_oak` | [53, 38] | at its atlas spot |
| Sinnoh | Pokémon Mansion (2) | `cobblemon:habitats/flowerbed_clearing` | [52, 37] | cluster within 100 blocks of Pokémon Mansion |
| Sinnoh | Great Marsh observatory | `mega_showdown:observatory` | [61, 42] | beside Pastoria |
| Sinnoh | Spear Pillar | `cobbleverse:spear_pillar` | [38, 32] | levelled pad r=64, blend 24, sunk 1 |
| Sinnoh | Snowpoint Temple | `cobbleverse:snowpoint_temple` | [7, 28] | levelled pad r=29, blend 24, sunk 2 |
| Sinnoh | Pokémon League | `cobbleverse:sinnoh_league` | [34, 59] | levelled pad r=52, blend 32, sunk 1 |
| Sinnoh | Valley Windworks | `cobbleverse:wind_plant` | [43, 20] | levelled pad r=40, blend 24, sunk 2 |
| Sinnoh | Sea Temple (Manaphy) | `cobbleverse:mythical/manaphy` | [63, 54] | levelled pad r=16, blend 24, sunk 2 |
| Sinnoh | Old Chateau | `minecraft:mansion` | [37, 19] | levelled pad r=53, blend 32, sunk 1 |
| Sinnoh | Rock Peak Ruins | `cobbleverse:split_decision_temple` | [19, 53] | levelled pad r=32, blend 24, sunk 2 |
| Sinnoh | Iceberg Ruins | `cobblemon:ruins/frozen_altar_ruins` | [25, 30] | levelled pad r=20, blend 24, sunk 1 |
| Sinnoh | Ramanas Park | `cobblemon:ruins/old_garden_ruins` | [62, 24] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Ramanas Park (2) | `cobbleregions:dyna_tree` | [60, 24] | levelled pad r=37, blend 24, sunk 1 |
| Sinnoh | Newmoon Island | `cobblemon:ruins/old_garden_ruins` | [12, 15] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Eterna dragon statue | `cobblemon:ruins/fallen_statue_ruins` | [30, 29] | levelled pad r=14, blend 24, sunk 11 |
| Sinnoh | Celestic shrine | `cobblemon:ruins/ancient_dais_ruins` | [30, 31] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Hotel Grand Lake garden | `cobblemon:ruins/old_garden_ruins` | [51, 48] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Hotel Grand Lake garden (2) | `terralith:valley_lodge` | [50, 47] | levelled pad r=19, blend 24, sunk 1 |
| Sinnoh | Route 218 lookout | `mega_showdown:observatory` | [52, 7] | levelled pad r=13, blend 24, sunk 1 |
| Sinnoh | Route 222 ruins | `cobblemon:ruins/toppled_pillars_ruins` | [51, 51] | levelled pad r=19, blend 24, sunk 1 |
| Sinnoh | Route 229 shrine | `cobblemon:ruins/ancient_dais_ruins` | [25, 54] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` | [56, 23] | levelled pad r=10, blend 24, sunk 1 |
| Sinnoh | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [29, 45] | levelled pad r=26, blend 24, sunk 1 |
| Sinnoh | Fuego Ironworks | `terralith:underground/old_refinery` | [45, 20] | levelled pad r=15, blend 24, sunk 2 |
| Sinnoh | Pokémon Mansion | `repurposed_structures:mansion_oak` | [53, 38] | levelled pad r=47, blend 32, sunk 1 |
| Sinnoh | Great Marsh observatory | `mega_showdown:observatory` | [61, 42] | levelled pad r=13, blend 24, sunk 1 |
| Unova | Mistralton Cave | `cobblemon:ruins/unstable_cave_ruins` | [32, 24] | cavern floor, roof 18, depth 67 |
| Unova | Giant Chasm | `cobbleverse:crown_spire` | [19, 60] | cavern floor, roof 42, depth 76 |
| Unova | Clay Tunnel | `cobblemon:ruins/deserted_monument_ruins` | [31, 26] | cavern floor, roof 12, depth 87 |
| Unova | Relic Castle | `repurposed_structures:mansion_desert` | [45, 37] | cavern floor, roof 36, depth 69 |
| Unova | Floccesy Ranch | `cobblemon:ruins/old_garden_ruins` | [45, 17] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Relic Castle ruins | `cobblemon:ruins/deserted_town_center_ruins` | [46, 39] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Relic Castle ruins (2) | `cobblemon:ruins/deserted_monument_ruins` | [46, 37] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Relic Castle ruins (3) | `cobblemon:ruins/sunscorched_shaded_ruins` | [46, 41] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Relic Castle ruins (4) | `cobblemon:ruins/deserted_tower_ruins` | [48, 39] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Dragonspiral Tower | `terralith:mage_tower_summer` | [15, 23] | at its atlas spot, 1 tile(s) from the atlas spot (anchor ground, depth 1) |
| Unova | Celestial Tower | `cobblemon:ruins/temperate_gimmi_tower` | [23, 17] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Abundant Shrine | `cobblemon:ruins/ancient_dais_ruins` | [34, 57] | at its atlas spot |
| Unova | Abundant Shrine (2) | `cobblemon:habitats/freshwater_pond` | [33, 56] | cluster within 40 blocks of Abundant Shrine |
| Unova | Entralink | `mega_showdown:wishing_weald` | [29, 40] | at its atlas spot |
| Unova | Strange House | `terralith:witch_hut` | [31, 55] | at its atlas spot |
| Unova | P2 Laboratory | `mega_showdown:observatory` | [64, 57] | on an island, 4 tile(s) from the atlas spot |
| Unova | Rumination Field | `cobblemon:ruins/toppled_pillars_ruins` | [47, 56] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Victory Road Trial Chamber | `minecraft:trial_chambers` | [15, 49] | at its atlas spot, 1 tile(s) from the atlas spot (anchor buried, depth 10) |
| Unova | Twist Mountain mine | `repurposed_structures:mineshaft_icy` | [25, 24] | at its atlas spot (anchor buried, depth 8) |
| Unova | N's Castle | `repurposed_structures:mansion_snowy` | [10, 51] | at its atlas spot |
| Unova | Dreamyard | `terralith:underground/old_refinery` | [46, 66] | at its atlas spot, 1 tile(s) from the atlas spot (anchor ground, depth 1) |
| Unova | Floccesy Ranch | `cobblemon:ruins/old_garden_ruins` | [45, 17] | levelled pad r=17, blend 24, sunk 1 |
| Unova | Relic Castle ruins | `cobblemon:ruins/deserted_town_center_ruins` | [46, 39] | levelled pad r=21, blend 24, sunk 1 |
| Unova | Relic Castle ruins (3) | `cobblemon:ruins/sunscorched_shaded_ruins` | [46, 41] | levelled pad r=18, blend 24, sunk 1 |
| Unova | Dragonspiral Tower | `terralith:mage_tower_summer` | [15, 23] | levelled pad r=19, blend 24, sunk 1 |
| Unova | Abundant Shrine | `cobblemon:ruins/ancient_dais_ruins` | [34, 57] | levelled pad r=17, blend 24, sunk 1 |
| Unova | Entralink | `mega_showdown:wishing_weald` | [29, 40] | levelled pad r=22, blend 24, sunk 1 |
| Unova | Strange House | `terralith:witch_hut` | [31, 55] | levelled pad r=11, blend 24, sunk 1 |
| Unova | P2 Laboratory | `mega_showdown:observatory` | [64, 57] | levelled pad r=13, blend 24, sunk 1 |
| Unova | Rumination Field | `cobblemon:ruins/toppled_pillars_ruins` | [47, 56] | levelled pad r=19, blend 24, sunk 1 |
| Unova | N's Castle | `repurposed_structures:mansion_snowy` | [10, 51] | levelled pad r=47, blend 32, sunk 1 |
| Unova | Dreamyard | `terralith:underground/old_refinery` | [46, 66] | levelled pad r=15, blend 24, sunk 2 |

Random copies of these are banned (structures.legendaryPatterns). Anything not placed (other legendaries, Unova sites, Mew, Jirachi, Deoxys, Manaphy, Darkrai…) still spawns normally where the pack puts it.

## Ground heights (lowlands lowered, mountains kept)

Approximate ground Y (the middle of each tile elevation level) of land below the mountain bands (old level < 6), old → new.

| Landmass | Tiles | p25 | Median | p75 | p90 |
|---|---|---|---|---|---|
| Kanto + Johto | 2242 | 79 → 70 | 91 → 70 | 107 → 91 | 127 → 127 |
| Hoenn | 771 | 70 → 64 | 79 → 70 | 91 → 79 | 107 → 107 |
| Sinnoh | 1612 | 79 → 70 | 91 → 70 | 91 → 79 | 107 → 107 |
| Unova | 2530 | 79 → 70 | 91 → 70 | 91 → 79 | 107 → 107 |

## Biome smoothing (SMOOTHING)

### Kanto + Johto

Patches 235 → 103, median 4 → 14 tiles, largest 99 → 127, under the minimum patch 192 → 54.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 264 | 24 | 321 | 5 |  |
| `terralith:rocky_mountains` | 257 | 8 | 236 | 5 |  |
| `terralith:forested_highlands` | 235 | 12 | 188 | 6 |  |
| `minecraft:birch_forest` | 158 | 18 | 80 | 2 |  |
| `minecraft:taiga` | 131 | 3 | 188 | 2 |  |
| `minecraft:plains` | 104 | 8 | 150 | 3 |  |
| `minecraft:meadow` | 101 | 18 | 48 | 7 | shrank by more than half |
| `terralith:valley_clearing` | 97 | 9 | 104 | 5 |  |
| `terralith:temperate_highlands` | 91 | 1 | 107 | 1 |  |
| `terralith:shrubland` | 84 | 6 | 58 | 1 |  |
| `minecraft:flower_forest` | 81 | 13 | 71 | 4 |  |
| `minecraft:snowy_slopes` | 61 | 7 | 82 | 5 |  |
| `minecraft:old_growth_pine_taiga` | 61 | 2 | 68 | 1 |  |
| `minecraft:sunflower_plains` | 51 | 16 | 38 | 1 |  |
| `terralith:blooming_valley` | 50 | 4 | 28 | 1 |  |
| `minecraft:old_growth_birch_forest` | 40 | 4 | 46 | 1 |  |
| `terralith:steppe` | 36 | 5 | 47 | 1 |  |
| `minecraft:dark_forest` | 33 | 5 | 22 | 1 |  |
| `minecraft:jagged_peaks` | 30 | 2 | 30 | 2 |  |
| `minecraft:windswept_hills` | 29 | 1 | 38 | 1 |  |
| `minecraft:grove` | 29 | 5 | 37 | 2 |  |
| `terralith:alpine_grove` | 27 | 2 | 21 | 2 |  |
| `minecraft:cherry_grove` | 27 | 5 | 17 | 2 |  |
| `terralith:birch_taiga` | 25 | 1 | 26 | 1 |  |
| `minecraft:snowy_taiga` | 24 | 3 | 17 | 1 |  |
| `terralith:lush_valley` | 23 | 2 | 23 | 2 |  |
| `minecraft:dappled_forest` | 22 | 1 | 16 | 2 |  |
| `terralith:sakura_grove` | 22 | 6 | 16 | 3 |  |
| `terralith:lavender_forest` | 20 | 5 | 16 | 2 |  |
| `minecraft:ice_spikes` | 20 | 1 | 20 | 1 |  |
| `minecraft:mushroom_fields` | 20 | 1 | 20 | 1 |  |
| `minecraft:pale_garden` | 19 | 2 | 25 | 1 |  |
| `minecraft:stony_peaks` | 18 | 3 | 17 | 2 |  |
| `terralith:cold_shrubland` | 14 | 3 | 16 | 2 |  |
| `terralith:blooming_plateau` | 10 | 1 | 18 | 1 |  |
| `minecraft:old_growth_spruce_taiga` | 10 | 2 | 17 | 1 |  |
| `terralith:brushland` | 8 | 1 | 35 | 1 |  |
| `terralith:sakura_valley` | 8 | 1 | 16 | 1 |  |
| `terralith:yosemite_cliffs` | 8 | 1 | 11 | 1 |  |
| `minecraft:windswept_forest` | 7 | 4 | 7 | 4 |  |
| `minecraft:swamp` | 7 | 4 | 10 | 1 |  |
| `minecraft:savanna` | 7 | 1 | 8 | 2 |  |
| `terralith:lavender_valley` | 6 | 1 | 6 | 1 |  |
| `terralith:volcanic_peaks` | 6 | 4 | 6 | 4 |  |
| `terralith:orchid_swamp` | 6 | 3 | 7 | 1 |  |
| `terralith:white_cliffs` | 6 | 1 | 13 | 1 |  |
| `terralith:bryce_canyon` | 4 | 1 | 4 | 1 |  |
| `minecraft:desert` | 3 | 1 | 5 | 1 |  |
| `terralith:alpine_highlands` | 2 | 2 | 2 | 2 |  |
| `minecraft:windswept_gravelly_hills` | 2 | 1 | 2 | 1 |  |

### Hoenn

Patches 71 → 49, median 3 → 4 tiles, largest 60 → 60, under the minimum patch 60 → 35.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 89 | 12 | 68 | 5 |  |
| `minecraft:desert` | 61 | 2 | 60 | 1 |  |
| `minecraft:windswept_savanna` | 53 | 11 | 51 | 9 |  |
| `minecraft:jungle` | 45 | 11 | 36 | 2 |  |
| `minecraft:plains` | 44 | 5 | 43 | 5 |  |
| `terralith:ashen_savanna` | 42 | 4 | 42 | 4 |  |
| `terralith:forested_highlands` | 32 | 2 | 34 | 2 |  |
| `minecraft:sparse_jungle` | 29 | 4 | 37 | 3 |  |
| `minecraft:dark_forest` | 27 | 1 | 32 | 2 |  |
| `terralith:cloud_forest` | 26 | 2 | 32 | 1 |  |
| `terralith:volcanic_crater` | 17 | 1 | 17 | 1 |  |
| `minecraft:mangrove_swamp` | 16 | 1 | 16 | 1 |  |
| `terralith:rocky_jungle` | 14 | 3 | 16 | 1 |  |
| `terralith:hot_shrubland` | 13 | 3 | 17 | 2 |  |
| `terralith:mirage_isles` | 9 | 1 | 16 | 2 |  |
| `terralith:lush_valley` | 8 | 4 | 8 | 4 |  |
| `terralith:volcanic_peaks` | 6 | 2 | 6 | 2 |  |
| `terralith:caldera` | 6 | 2 | 6 | 2 |  |

### Sinnoh

Patches 198 → 96, median 4.0 → 15.0 tiles, largest 92 → 127, under the minimum patch 163 → 50.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 194 | 14 | 189 | 8 |  |
| `minecraft:taiga` | 135 | 14 | 135 | 6 |  |
| `minecraft:swamp` | 100 | 2 | 114 | 2 |  |
| `terralith:forested_highlands` | 76 | 15 | 45 | 4 |  |
| `terralith:rocky_mountains` | 75 | 12 | 136 | 2 |  |
| `minecraft:old_growth_pine_taiga` | 66 | 6 | 61 | 3 |  |
| `minecraft:meadow` | 60 | 5 | 69 | 2 |  |
| `minecraft:snowy_taiga` | 59 | 9 | 31 | 2 |  |
| `minecraft:plains` | 59 | 4 | 67 | 4 |  |
| `minecraft:old_growth_birch_forest` | 53 | 7 | 43 | 2 |  |
| `minecraft:birch_forest` | 53 | 5 | 27 | 1 |  |
| `minecraft:snowy_plains` | 51 | 8 | 26 | 3 |  |
| `terralith:valley_clearing` | 46 | 5 | 24 | 1 |  |
| `terralith:steppe` | 46 | 4 | 50 | 1 |  |
| `minecraft:old_growth_spruce_taiga` | 44 | 3 | 37 | 3 |  |
| `terralith:shield` | 40 | 4 | 27 | 2 |  |
| `minecraft:beach` | 35 | 2 | 38 | 2 |  |
| `minecraft:stony_peaks` | 32 | 5 | 17 | 3 |  |
| `terralith:shrubland` | 29 | 1 | 31 | 1 |  |
| `terralith:temperate_highlands` | 29 | 3 | 31 | 2 |  |
| `terralith:birch_taiga` | 28 | 6 | 33 | 3 |  |
| `minecraft:snowy_slopes` | 27 | 5 | 17 | 1 |  |
| `minecraft:frozen_peaks` | 26 | 6 | 20 | 1 |  |
| `terralith:glacial_chasm` | 24 | 1 | 41 | 1 |  |
| `minecraft:dark_forest` | 22 | 2 | 34 | 3 |  |
| `terralith:volcanic_peaks` | 20 | 1 | 20 | 1 |  |
| `terralith:red_oasis` | 20 | 2 | 27 | 2 |  |
| `terralith:snowy_badlands` | 19 | 1 | 29 | 1 |  |
| `terralith:wintry_lowlands` | 18 | 2 | 30 | 1 |  |
| `terralith:cold_shrubland` | 18 | 5 | 16 | 2 |  |
| `minecraft:windswept_gravelly_hills` | 18 | 2 | 16 | 2 |  |
| `minecraft:flower_forest` | 16 | 4 | 14 | 2 |  |
| `terralith:orchid_swamp` | 15 | 3 | 16 | 1 |  |
| `terralith:ice_marsh` | 15 | 1 | 20 | 1 |  |
| `minecraft:jagged_peaks` | 15 | 2 | 16 | 1 |  |
| `terralith:siberian_taiga` | 14 | 1 | 17 | 1 |  |
| `terralith:wintry_forest` | 14 | 7 | 16 | 1 |  |
| `terralith:snowy_shield` | 14 | 1 | 19 | 1 |  |
| `terralith:snowy_cherry_grove` | 11 | 1 | 16 | 1 |  |
| `minecraft:desert` | 11 | 1 | 15 | 1 |  |
| `terralith:blooming_valley` | 10 | 1 | 16 | 2 |  |
| `terralith:moonlight_valley` | 9 | 1 | 16 | 2 |  |
| `minecraft:pale_garden` | 9 | 1 | 16 | 1 |  |
| `terralith:ashen_savanna` | 7 | 1 | 7 | 1 |  |
| `minecraft:sparse_jungle` | 7 | 4 | 4 | 1 |  |
| `terralith:siberian_grove` | 7 | 3 | 7 | 2 |  |
| `terralith:moonlight_grove` | 4 | 1 | 4 | 1 |  |
| `minecraft:ice_spikes` | 3 | 1 | 3 | 1 |  |
| `terralith:lush_valley` | 1 | 1 | 1 | 1 |  |
| `terralith:alpine_highlands` | 1 | 1 | 1 | 1 |  |
| `minecraft:sunflower_plains` | 1 | 1 | 1 | 1 |  |

### Unova

Patches 126 → 69, median 8.0 → 25 tiles, largest 180 → 220, under the minimum patch 81 → 20.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:taiga` | 352 | 6 | 397 | 2 |  |
| `minecraft:forest` | 345 | 38 | 258 | 10 |  |
| `minecraft:plains` | 260 | 14 | 211 | 7 |  |
| `terralith:rocky_mountains` | 175 | 3 | 181 | 3 |  |
| `minecraft:meadow` | 143 | 6 | 129 | 3 |  |
| `minecraft:old_growth_pine_taiga` | 136 | 8 | 130 | 4 |  |
| `terralith:forested_highlands` | 129 | 7 | 135 | 2 |  |
| `minecraft:flower_forest` | 91 | 1 | 103 | 1 |  |
| `minecraft:windswept_forest` | 79 | 2 | 81 | 2 |  |
| `minecraft:birch_forest` | 72 | 2 | 104 | 2 |  |
| `minecraft:old_growth_birch_forest` | 62 | 8 | 37 | 2 |  |
| `minecraft:old_growth_spruce_taiga` | 55 | 1 | 55 | 1 |  |
| `terralith:valley_clearing` | 47 | 1 | 39 | 1 |  |
| `terralith:lush_valley` | 43 | 1 | 64 | 1 |  |
| `terralith:brushland` | 42 | 1 | 60 | 1 |  |
| `minecraft:desert` | 41 | 2 | 24 | 3 |  |
| `minecraft:dark_forest` | 38 | 2 | 40 | 2 |  |
| `minecraft:dappled_forest` | 34 | 1 | 37 | 1 |  |
| `terralith:volcanic_peaks` | 28 | 1 | 28 | 1 |  |
| `minecraft:sunflower_plains` | 22 | 1 | 27 | 1 |  |
| `terralith:shrubland` | 21 | 1 | 27 | 1 |  |
| `minecraft:windswept_hills` | 19 | 1 | 25 | 1 |  |
| `minecraft:snowy_taiga` | 18 | 1 | 23 | 1 |  |
| `terralith:lavender_forest` | 16 | 1 | 16 | 1 |  |
| `terralith:sakura_grove` | 16 | 1 | 16 | 1 |  |
| `terralith:ice_marsh` | 15 | 1 | 17 | 1 |  |
| `minecraft:swamp` | 15 | 2 | 16 | 1 |  |
| `terralith:amethyst_canyon` | 13 | 1 | 16 | 1 |  |
| `terralith:arid_highlands` | 9 | 1 | 16 | 1 |  |
| `minecraft:wooded_badlands` | 9 | 1 | 16 | 1 |  |
| `terralith:ancient_sands` | 8 | 1 | 16 | 1 |  |
| `terralith:steppe` | 8 | 1 | 16 | 1 |  |
| `minecraft:snowy_slopes` | 7 | 1 | 7 | 1 |  |
| `terralith:desert_oasis` | 6 | 1 | 6 | 1 |  |
| `minecraft:eroded_badlands` | 5 | 1 | 6 | 1 |  |
| `minecraft:badlands` | 5 | 1 | 5 | 1 |  |
| `minecraft:beach` | 4 | 3 | 4 | 3 |  |

## Biome substitutions (COBBLEVERSE replaces these Terralith biomes)

- `terralith:haze_mountain` → `terralith:alpine_highlands` (1 tiles)

## Not converted

- Cave biomes (ice, sulfur, dripstone…) from the atlas underground layer: Cobble Regions leaves cave biomes natural.
- Skylands layer: Cobble Regions scatters its own sky islands; COBBLEVERSE replaces the Terralith skylands biomes anyway.
- Caverns have no connecting tunnel unless a tunnel route runs into them; reach them by digging until entrances are added.
- Non-structure landmarks (Safari Zones, forests, deserts) are biome areas only.

## Warnings

- Kanto: biome fix 'Mt. Ember' covers only 3 land tiles (under 16, a speck at this scale): enlarge its shape or mark it 'small' (G1).
- Sinnoh: town footprint over a lake: Twinleaf covers 1 of the 8 tiles of the lake at Y 80 (T-12).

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
- Unova: coast fix 'Castelia south shore': 194 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Driftveil bay': 1 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Virbank waterfront': 4 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Route 21 sea and Undella Bay': 130 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Kanto + Johto: narrow (1-2 tile) water line of 13 atlas tiles (atlas rows 12-23, cols 119-120) converted to a river.
- Kanto + Johto: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 36-39, cols 12-13) converted to a river.
- Kanto + Johto: 2 thin water strips turned into river lines.
- Kanto + Johto: 8 inland beach tiles took their neighbouring biome.
- Kanto + Johto: smoothed 14 single-tile biome specks.
- Kanto + Johto: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (25 tiles added, 51 removed).
- Kanto + Johto: island towns kept on their islands when crowded towns spread: Cinnabar.
- Kanto: Celadon nudged +0 rows, -1 columns (tiles) to keep 2 tiles of road from Saffron at this scale.
- Kanto: Saffron nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Celadon at this scale.
- Johto: land extension Lake of Rage north woods: 10 tiles raised to meet it.
- Johto: land extension Lake of Rage north woods: 57 tiles of minecraft:forest added (LAND_EXTENSIONS).
- Kanto: land extension Seafoam Islands west: 1 tiles raised to meet it.
- Kanto: land extension Seafoam Islands west: 11 tiles of minecraft:ice_spikes added (LAND_EXTENSIONS).
- Kanto: land extension Seafoam Islands east: 0 tiles raised to meet it.
- Kanto: land extension Seafoam Islands east: 15 tiles of minecraft:ice_spikes added (LAND_EXTENSIONS).
- Kanto: land extension Mushroom isle: 0 tiles raised to meet it.
- Kanto: land extension Mushroom isle: 20 tiles of minecraft:mushroom_fields added (LAND_EXTENSIONS).
- Johto: ridge 'Stony peaks by Victory Road': 21 tiles raised (to level 8 inside, one level less per tile around it) (ELEVATION_FIXES).
- Johto: Goldenrod uses the city build goldenrod instead of its village.
- Johto: the Union Cave stretch of route 32–33 is a cave route (throughCave).
- Johto: tunnel '32–33 / Union Cave' mostly runs under low ground (0/7 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Johto: Route 34 / Ilex bent through lower ground (up to 40 blocks, VALLEY_SEEK).
- Johto: Route 35–37 bent through lower ground (up to 66 blocks, VALLEY_SEEK).
- Johto: Route 45–46 bent through lower ground (up to 120 blocks, VALLEY_SEEK).
- Johto: Route 27 / Kanto bent through lower ground (up to 72 blocks, VALLEY_SEEK).
- Johto: Route 27 / Kanto crosses 4 tiles of open sea; no road there.
- Johto: Whirl Islands inner chamber (cobbleverse:whirl_island) placed on open water (a sea structure, 2 tiles from the nearest sea route), 6 tile(s) from its atlas spot.
- Johto: Ilex Forest shrine moved 1 tile(s) off a town/road/water tile.
- Johto: Dragon’s Den cavern deepened from 120 to 123 blocks for its 36-block roof.
- Johto: Mt. Silver cavern deepened from 120 to 122 blocks for its 12-block roof.
- Kanto: Pallet grows by 3 tiles for its story building (TOWN_GROWTH).
- Kanto: Lavender building cap raised by 1 for its story building(s) (cobbleregions:pokemon_tower).
- Kanto: Celadon uses the city build celadon instead of its village.
- Kanto: Saffron uses the city build saffron instead of its village.
- Kanto: Cinnabar grows by 3 tiles for its story building (TOWN_GROWTH).
- Kanto: the Mt. Moon stretch of route 3–4 is a cave route (throughCave).
- Kanto: the Victory Road stretch of route 22–23 is a cave route (throughCave).
- Kanto: tunnel 'Diglett’s Cave' mostly runs under low ground (0/25 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Kanto: Route 3–4 bent through lower ground (up to 144 blocks, VALLEY_SEEK).
- Kanto: Route 3–4 (2) bent through lower ground (up to 55 blocks, VALLEY_SEEK).
- Kanto: Route 7–8 bent through lower ground (up to 50 blocks, VALLEY_SEEK).
- Kanto: Route 9 bent through lower ground (up to 83 blocks, VALLEY_SEEK).
- Kanto: Route 22–23 bent through lower ground (up to 120 blocks, VALLEY_SEEK).
- Kanto: Route 26–27 / Johto crosses 6 tiles of open sea; no road there.
- Kanto: raised a small island for Mt. Ember.
- Kanto: Victory Road legendary chamber (cobbleverse:legendary/moltres) moved to Mt. Ember (LEGENDARY_MOVES).
- Kanto: Indigo Plateau moved 1 tile(s) off a town/road/water tile.
- Kanto: raised a small island for Birth Island (Deoxys).
- Indigo Plateau: both leagues face S toward the end of 22–23 / Victory Road, on one levelled plateau with a shared plaza.
- Johto: 32–33 / Union Cave: end tile left the Slowpoke Well cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Mt. Mortar cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Dragon’s Den cavern, so the route opens on the surface.
- Kanto: 3–4 / Mt. Moon: end tile left the Cerulean Cave cavern, so the route opens on the surface.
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
- Kanto: Underground Path · Routes 5–6: entrance passage surfaces by =Route 5–6 (2) (access).
- Kanto: Underground Path · Routes 7–8: entrance passage surfaces by =Route 7–8 (access).
- Kanto: Underground Path · Routes 7–8: entrance passage surfaces by =Route 7–8 (2) (access).
- Kanto + Johto: 16 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 22–23 23, Route 27 / Kanto 7, Route 28 / Mt. Silver 3, Route 3–4 (2) 2, Route 43 5, Route 45–46 13, Route 7–8 (2) 1, Route 9 8
- Kanto + Johto: Surf routes kept open: 15 tiles turned to water beside 42 W tiles, 52 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 35–37 (1), Route 42 (2), Route 43 (1), Route 45–46 (4), Route 27 / Kanto (1), Route 3–4 (2), Route 3–4 (2) (1), Route 7–8 (2) (1), Route 22–23 (8)
- Johto: biome fix 'Mt. Silver upper slopes': 56 tiles changed of 56 in its area (BIOME_FIXES): rocky_mountains → snowy_slopes 52, forested_highlands → snowy_slopes 4.
- Johto: biome fix 'Mt. Silver summit': 30 tiles changed of 30 in its area (BIOME_FIXES): snowy_slopes → jagged_peaks 30.
- Johto: biome fix 'Ice Path range snow': 59 tiles changed of 62 in its area (BIOME_FIXES): forested_highlands → snowy_taiga 24, alpine_highlands → snowy_slopes 16, white_cliffs → snowy_slopes 9, cold_shrubland → snowy_slopes 5, rocky_mountains → snowy_slopes 5.
- Johto: biome fix 'Lake of Rage shores': 85 tiles changed of 109 in its area (BIOME_FIXES): forested_highlands → taiga 63, sakura_grove → taiga 22.
- Johto: biome fix 'Lake of Rage north woods': 61 tiles changed of 66 in its area (BIOME_FIXES): forest → old_growth_pine_taiga 56, sakura_grove → old_growth_pine_taiga 4, taiga → old_growth_pine_taiga 1.
- Johto: biome fix 'Johto Safari Zone savannah': 8 tiles changed of 8 in its area (BIOME_FIXES): orchid_swamp → savanna 8.
- Johto: biome fix 'Johto Safari Zone marsh': 2 tiles changed of 3 in its area (BIOME_FIXES): flower_forest → orchid_swamp 2.
- Johto: biome fix 'Johto Safari Zone desert': 3 tiles changed of 3 in its area (BIOME_FIXES): orchid_swamp → desert 2, savanna → desert 1.
- Johto: biome fix 'Routes 47-48 cliffs': 29 tiles changed of 35 in its area (BIOME_FIXES): sakura_grove → windswept_hills 29.
- Johto: biome fix 'Mt. Silver groves': 23 tiles changed of 27 in its area (BIOME_FIXES): forested_highlands → grove 21, rocky_mountains → grove 2.
- Johto: biome fix 'Mt. Mortar rock': 12 tiles changed of 16 in its area (BIOME_FIXES): forested_highlands → stony_peaks 12.
- Johto: biome fix 'Mt. Mortar slopes': 7 tiles changed of 15 in its area (BIOME_FIXES): forested_highlands → windswept_forest 6, forest → windswept_forest 1.
- Johto: biome fix 'Ice Path alpine meadows': 1 tiles changed of 14 in its area (BIOME_FIXES): forested_highlands → alpine_highlands 1.
- Johto: biome fix 'Route 39 alpine grove': 18 tiles changed of 20 in its area (BIOME_FIXES): forested_highlands → alpine_grove 18.
- Johto: biome fix 'Bellchime Trail autumn woods': 21 tiles changed of 21 in its area (BIOME_FIXES): taiga → dappled_forest 15, forested_highlands → dappled_forest 5, forest → dappled_forest 1.
- Johto: biome fix 'Johto north-west uplands': 91 tiles changed of 166 in its area (BIOME_FIXES): forested_highlands → temperate_highlands 84, bryce_canyon → temperate_highlands 7.
- Johto: biome fix 'Cherrygrove flower gardens': 15 tiles changed of 20 in its area (BIOME_FIXES): forest → flower_forest 8, cherry_grove → flower_forest 7.
- Johto: biome fix 'Route 38-39 farmland': 36 tiles changed of 57 in its area (BIOME_FIXES): forested_highlands → plains 21, forest → plains 11, birch_forest → plains 4.
- Johto: biome fix 'Ilex Forest': 5 tiles changed of 19 in its area (BIOME_FIXES): plains → dark_forest 5.
- Johto: biome fix 'Johto lowland woods': 46 tiles changed of 708 in its area (BIOME_FIXES): forested_highlands → forest 46.
- Kanto: biome fix 'Viridian Forest': 13 tiles changed of 34 in its area (BIOME_FIXES): windswept_forest → forest 10, shrubland → forest 3.
- Kanto: biome fix 'Route 1': 9 tiles changed of 18 in its area (BIOME_FIXES): birch_forest → plains 9.
- Kanto: biome fix 'Mt. Ember': 3 tiles changed of 3 in its area (BIOME_FIXES): beach → volcanic_peaks 3.
- Kanto: biome fix 'Indigo Plateau': 25 tiles changed of 25 in its area (BIOME_FIXES): rocky_mountains → meadow 14, forest → meadow 7, sunflower_plains → meadow 2, steppe → meadow 2.
- Kanto: biome fix 'Seafoam Islands west': 0 tiles changed of 9 in its area (BIOME_FIXES).
- Kanto: biome fix 'Seafoam Islands east': 0 tiles changed of 11 in its area (BIOME_FIXES).
- Kanto: biome fix 'Mushroom isle': 0 tiles changed of 20 in its area (BIOME_FIXES).
- Kanto: biome fix 'Lavender pale garden': 18 tiles changed of 18 in its area (BIOME_FIXES): lavender_forest → pale_garden 9, sunflower_plains → pale_garden 6, birch_forest → pale_garden 3.
- Kanto: biome fix 'Central Kanto routes': 18 tiles changed of 250 in its area (BIOME_FIXES): moonlight_grove → forest 6, amethyst_canyon → plains 6, moonlight_valley → shrubland 6.
- Kanto: biome fix 'Route 25 sea cape': 6 tiles changed of 10 in its area (BIOME_FIXES): forested_highlands → white_cliffs 6.
- Kanto: biome fix 'Route 24-25 flowers': 17 tiles changed of 20 in its area (BIOME_FIXES): forested_highlands → flower_forest 17.
- Kanto: biome fix 'Kanto north conifers': 55 tiles changed of 66 in its area (BIOME_FIXES): forested_highlands → taiga 55.
- Kanto: biome fix 'Cerulean north birch taiga': 25 tiles changed of 52 in its area (BIOME_FIXES): forested_highlands → birch_taiga 25.
- Kanto + Johto: biome smoothing (SMOOTHING): elevation band 27 tiles, near-duplicates consolidated 253 tiles, majority filter 425 tiles, small patches merged 124 tiles, slivers 15 tiles, regrown to keep every biome 157 tiles. Before: 235 patches, median 4 tiles, largest 99, 192 under the 16-tile minimum patch; after: 103 patches, median 14 tiles, largest 127, 54 under the 16-tile minimum patch.
- Kanto + Johto: altitude rule (HIGH_BIOMES): 50 tiles of cold/high-mountain biome below its band changed: rocky_mountains → forest 15, rocky_mountains → valley_clearing 9, rocky_mountains → old_growth_birch_forest 6, grove → forested_highlands 5, rocky_mountains → snowy_taiga 3, rocky_mountains → plains 3, rocky_mountains → sunflower_plains 2, rocky_mountains → forested_highlands 2, grove → snowy_taiga 2, snowy_slopes → taiga 1, stony_peaks → dappled_forest 1, alpine_grove → plains 1.
- Johto: biome fix 'Ice Path summit ice': 13 tiles changed of 13 in its area (BIOME_FIXES, late): snowy_slopes → frozen_peaks 13.
- Johto: biome fix 'Mt. Silver south foot': 2 tiles changed of 45 in its area (BIOME_FIXES, late): snowy_taiga → taiga 2.
- Johto: biome fix 'Johto bryce leftovers': 4 tiles changed of 278 in its area (BIOME_FIXES, late): bryce_canyon → temperate_highlands 4.
- Johto: biome fix 'Route 37-38 valley floor': 27 tiles changed of 41 in its area (BIOME_FIXES, late): temperate_highlands → yosemite_lowlands 15, forest → yosemite_lowlands 12.
- Johto: biome fix 'Ice Path west shoulder': 15 tiles changed of 20 in its area (BIOME_FIXES, late): taiga → alpine_highlands 11, forested_highlands → alpine_highlands 4.
- Johto: biome fix 'Mt. Silver alpine speck': 0 tiles changed of 100 in its area (BIOME_FIXES, late).
- Johto: biome fix 'Mt. Mortar windswept slopes': 10 tiles changed of 19 in its area (BIOME_FIXES, late): forest → windswept_forest 7, forested_highlands → windswept_forest 3.
- Kanto: biome fix 'Kanto rock summits': 141 tiles changed of 278 in its area (BIOME_FIXES, late): rocky_mountains → stony_peaks 139, windswept_gravelly_hills → stony_peaks 2.
- Kanto: biome fix 'Route 9 grass': 8 tiles changed of 12 in its area (BIOME_FIXES, late): sunflower_plains → plains 8.
- Kanto: biome fix 'Kanto Safari Zone': 11 tiles changed of 19 in its area (BIOME_FIXES, late): valley_clearing → savanna 10, meadow → savanna 1.
- Kanto: biome fix 'Routes 11-14 grassland': 66 tiles changed of 86 in its area (BIOME_FIXES, late): flower_forest → plains 33, valley_clearing → plains 20, lush_valley → plains 7, lavender_valley → plains 6.
- Kanto: biome fix 'Route 15 woods': 50 tiles changed of 56 in its area (BIOME_FIXES, late): valley_clearing → forest 50.
- Kanto: biome fix 'Kanto leftover specks': 47 tiles changed of 673 in its area (BIOME_FIXES, late): brushland → plains 35, lavender_forest → forest 8, cold_shrubland → plains 4.
- Kanto: biome fix 'Kanto leftover specks (hills)': 8 tiles changed of 215 in its area (BIOME_FIXES, late): lavender_forest → forested_highlands 8.
- Kanto: biome fix 'Route 8 lavender fields': 28 tiles changed of 28 in its area (BIOME_FIXES, late): sunflower_plains → lavender_valley 11, plains → lavender_valley 11, pale_garden → lavender_valley 4, forest → lavender_valley 2.
- Kanto + Johto: 25 river points lowered to their ground (at most 6 blocks).
- Kanto + Johto: 10 river points out at sea past a mouth dropped.
- Hoenn: narrow (1-2 tile) water line of 21 atlas tiles (atlas rows 16-27, cols 36-45) converted to a river.
- Hoenn: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 28-31, cols 25-27) converted to a river.
- Hoenn: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 43-48, cols 23-24) converted to a river.
- Hoenn: 7 thin water strips turned into river lines.
- Hoenn: 17 inland beach tiles took their neighbouring biome.
- Hoenn: smoothed 5 single-tile biome specks.
- Hoenn: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (1 tiles added, 0 removed).
- Hoenn: island towns kept on their islands when crowded towns spread: Ever Grande, Mossdeep.
- Hoenn: Oldale nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Petalburg at this scale.
- Hoenn: Petalburg nudged +0 rows, -1 columns (tiles) to keep 2 tiles of road from Oldale at this scale.
- Hoenn: land extension Mt. Pyre: 8 tiles raised to meet it.
- Hoenn: land extension Mt. Pyre: 29 tiles of minecraft:forest added (LAND_EXTENSIONS).
- Hoenn: land extension Ever Grande cliffs: 3 tiles raised to meet it.
- Hoenn: land extension Ever Grande cliffs: 3 tiles of terralith:lush_valley added (LAND_EXTENSIONS).
- Hoenn: land extension Mirage Island: 0 tiles raised to meet it.
- Hoenn: land extension Mirage Island: 9 tiles of terralith:mirage_isles added (LAND_EXTENSIONS).
- Hoenn: land extension Ever Grande landing: 2 tiles raised to meet it.
- Hoenn: land extension Ever Grande landing: 2 tiles of minecraft:plains added (LAND_EXTENSIONS).
- Hoenn: land extension Hoenn League cliff: 1 tiles raised to meet it.
- Hoenn: land extension Hoenn League cliff: 22 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Hoenn: land extension Sootopolis volcano: 2 tiles raised to meet it.
- Hoenn: land extension Sootopolis volcano: 10 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Hoenn: land extension Ever Grande ridge: 12 tiles raised to meet it.
- Hoenn: land extension Ever Grande ridge: 4 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Hoenn: wetland 'Route 118 river mouth': 11 tiles in the area, 13 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Mt. Chimney crater rim': 27 tiles raised (to level 9 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Ever Grande ridge': 12 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Hoenn League cliff': 16 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: ridge 'Ever Grande landing': 5 tiles raised (to level 3 inside, one level less per tile around it) (ELEVATION_FIXES).
- Hoenn: Rustboro uses the city build rustboro instead of its village.
- Hoenn: Slateport uses the city build slateport instead of its village.
- Hoenn: Mauville uses the city build mauville instead of its village.
- Hoenn: Lilycove uses the city build lilycove instead of its village.
- Hoenn: Pacifidlog is a floating town on 4 sea tiles (cobbleregions:pokecenter); no land raised.
- Hoenn: tunnel '116 / Rusturf' mostly runs under low ground (0/4 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Hoenn: Route 103 west bent through lower ground (up to 52 blocks, VALLEY_SEEK).
- Hoenn: Route 104 bent through lower ground (up to 49 blocks, VALLEY_SEEK).
- Hoenn: Route 110 bent through lower ground (up to 93 blocks, VALLEY_SEEK).
- Hoenn: Route 111 bent through lower ground (up to 123 blocks, VALLEY_SEEK).
- Hoenn: Route 112 bent through lower ground (up to 130 blocks, VALLEY_SEEK).
- Hoenn: Route 113 bent through lower ground (up to 144 blocks, VALLEY_SEEK).
- Hoenn: Route 114–115 bent through lower ground (up to 94 blocks, VALLEY_SEEK).
- Hoenn: Route 118 crosses 4 tiles of open sea; no road there.
- Hoenn: Route 119 bent through lower ground (up to 126 blocks, VALLEY_SEEK).
- Hoenn: Route 120–121 bent through lower ground (up to 123 blocks, VALLEY_SEEK).
- Hoenn: Route 123 bent through lower ground (up to 50 blocks, VALLEY_SEEK).
- Hoenn: Sky Pillar (cobbleverse:sky_pillar) placed on open water (a sea structure, 10 tiles from the nearest sea route), 12 tile(s) from its atlas spot.
- Hoenn: Desert Ruins Route 111 moved 1 tile(s) off a town/road/water tile.
- Hoenn: raised a small island for Island Cave.
- Hoenn: Island Cave Route 105 (cobbleverse:legendary/regice) moved to Island Cave (LEGENDARY_MOVES).
- Hoenn: Seafloor Cavern awakening chamber (cobbleverse:legendary/kyogre) placed on open water (a sea structure, 13 tiles from the nearest sea route), 15 tile(s) from its atlas spot.
- Hoenn: Crescent Isle (cobbleverse:crescent_isle) placed on open water (a sea structure, 2 tiles from the nearest sea route), 6 tile(s) from its atlas spot.
- Hoenn: League / Victory Road moved 1 tile(s) off a town/road/water tile.
- Hoenn: Granite Cave cavern deepened from 42 to 50 blocks for its 18-block roof.
- Hoenn: Meteor Falls cavern deepened from 120 to 169 blocks for its 18-block roof.
- Hoenn: New Mauville cavern deepened from 46 to 53 blocks for its 20-block roof.
- Hoenn: Granite Cave: entrance passage surfaces by town:Dewford (access).
- Hoenn: Meteor Falls: entrance passage surfaces by Route 114–115 (access).
- Hoenn: Fiery Path / Mt. Chimney depths: entrance passage surfaces by Route 112 (access).
- Hoenn: Shoal Cave: entrance passage surfaces by town:Mossdeep (access).
- Hoenn: Seafloor Cavern: entrance passage surfaces by Route 127–128 (access).
- Hoenn: Cave of Origin: entrance passage surfaces by town:Sootopolis (access).
- Hoenn: New Mauville: entrance passage surfaces by Route 110 (access).
- Hoenn: Scorched Slab: entrance passage surfaces by Route 120–121 (access).
- Hoenn: 8 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 111 6, Route 112 5, Route 113 21, Route 114–115 42, Route 123 9
- Hoenn: Surf routes kept open: 16 tiles turned to water beside 126 W tiles, 10 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 111 (2), Route 112 (2), Route 113 (8), Route 114–115 (3), Route 117 (2), Route 120–121 (1)
- Hoenn: biome fix 'Hoenn temperate specks': 93 tiles changed of 534 in its area (BIOME_FIXES): birch_forest → forest 38, flower_forest → forest 13, shrubland → hot_shrubland 11, meadow → hot_shrubland 10, mushroom_fields → dark_forest 9, savanna → plains 4, savanna_plateau → plains 4, sunflower_plains → forest 2, blooming_valley → forest 2.
- Hoenn: biome fix 'Hoenn mesa specks': 33 tiles changed of 534 in its area (BIOME_FIXES): desert_canyon → desert 8, badlands → desert 5, wooded_badlands → desert 5, white_cliffs → desert 5, bryce_canyon → desert 4, red_oasis → desert 4, brushland → desert 2.
- Hoenn: biome fix 'Hoenn rainforest specks': 42 tiles changed of 534 in its area (BIOME_FIXES): cloud_forest → jungle 18, bamboo_jungle → jungle 9, amethyst_rainforest → jungle 8, savanna_slopes → sparse_jungle 6, orchid_swamp → jungle 1.
- Hoenn: biome fix 'Hoenn rock specks': 49 tiles changed of 534 in its area (BIOME_FIXES): rocky_mountains → windswept_savanna 40, volcanic_crater → forested_highlands 9.
- Hoenn: biome fix 'Petalburg Woods': 14 tiles changed of 27 in its area (BIOME_FIXES): rocky_jungle → dark_forest 8, forest → dark_forest 5, sparse_jungle → dark_forest 1.
- Hoenn: biome fix 'Routes 101-103 grass': 22 tiles changed of 22 in its area (BIOME_FIXES): forest → plains 16, jungle → plains 6.
- Hoenn: biome fix 'Route 110 grass': 12 tiles changed of 22 in its area (BIOME_FIXES): jungle → plains 7, forest → plains 5.
- Hoenn: biome fix 'Route 116 hills': 8 tiles changed of 38 in its area (BIOME_FIXES): volcanic_peaks → forested_highlands 8.
- Hoenn: biome fix 'Route 111 desert': 32 tiles changed of 65 in its area (BIOME_FIXES): jungle → desert 10, rocky_jungle → desert 8, sparse_jungle → desert 8, hot_shrubland → desert 5, ashen_savanna → desert 1.
- Hoenn: biome fix 'Route 113 and Fallarbor ash': 18 tiles changed of 35 in its area (BIOME_FIXES): forested_highlands → ashen_savanna 12, hot_shrubland → ashen_savanna 5, sparse_jungle → ashen_savanna 1.
- Hoenn: biome fix 'Lavaridge ash': 5 tiles changed of 5 in its area (BIOME_FIXES): hot_shrubland → ashen_savanna 3, forested_highlands → ashen_savanna 2.
- Hoenn: biome fix 'Mt. Chimney east flank': 9 tiles changed of 17 in its area (BIOME_FIXES): desert → ashen_savanna 9.
- Hoenn: biome fix 'Mt. Chimney crater': 17 tiles changed of 24 in its area (BIOME_FIXES): volcanic_peaks → volcanic_crater 17.
- Hoenn: biome fix 'Route 114 grass': 10 tiles changed of 48 in its area (BIOME_FIXES): ashen_savanna → hot_shrubland 10.
- Hoenn: biome fix 'Route 114 rocky hills': 3 tiles changed of 18 in its area (BIOME_FIXES): hot_shrubland → windswept_savanna 2, ashen_savanna → windswept_savanna 1.
- Hoenn: biome fix 'Route 123 and Route 118 east': 27 tiles changed of 28 in its area (BIOME_FIXES): forest → sparse_jungle 15, jungle → sparse_jungle 12.
- Hoenn: biome fix 'Route 119 rainforest': 3 tiles changed of 36 in its area (BIOME_FIXES): hot_shrubland → jungle 2, sparse_jungle → jungle 1.
- Hoenn: biome fix 'Fortree rocky jungle': 11 tiles changed of 17 in its area (BIOME_FIXES): jungle → rocky_jungle 11.
- Hoenn: biome fix 'Mt. Pyre woods': 29 tiles changed of 29 in its area (BIOME_FIXES): forest → cloud_forest 25, beach → cloud_forest 3, sparse_jungle → cloud_forest 1.
- Hoenn: biome fix 'Mirage Island': 0 tiles changed of 9 in its area (BIOME_FIXES).
- Hoenn: biome fix 'Dewford island': 9 tiles changed of 9 in its area (BIOME_FIXES): mirage_isles → sparse_jungle 7, jungle → sparse_jungle 1, hot_shrubland → sparse_jungle 1.
- Hoenn: biome fix 'Route 118 mangroves': 16 tiles changed of 16 in its area (BIOME_FIXES): sparse_jungle → mangrove_swamp 9, cloud_forest → mangrove_swamp 3, jungle → mangrove_swamp 2, forest → mangrove_swamp 2.
- Hoenn: wetland 'Route 118 river mouth': 2 shallow pools (ELEVATION_FIXES).
- Hoenn: biome smoothing (SMOOTHING): elevation band 9 tiles, near-duplicates consolidated 37 tiles, majority filter 48 tiles, small patches merged 5 tiles, slivers 2 tiles, regrown to keep every biome 31 tiles. Before: 71 patches, median 3 tiles, largest 60, 60 under the 16-tile minimum patch; after: 49 patches, median 4 tiles, largest 60, 35 under the 16-tile minimum patch.
- Hoenn: altitude rule (HIGH_BIOMES): 0 tiles of cold/high-mountain biome below its band changed.
- Hoenn: biome fix 'Route 117 flower gardens': 7 tiles changed of 7 in its area (BIOME_FIXES, late): hot_shrubland → flower_forest 5, forest → flower_forest 2.
- Hoenn: biome fix 'Hoenn Safari Zone': 8 tiles changed of 8 in its area (BIOME_FIXES, late): jungle → savanna 6, rocky_jungle → savanna 2.
- Hoenn: biome fix 'Mt. Pyre rock': 14 tiles changed of 14 in its area (BIOME_FIXES, late): mirage_isles → stony_peaks 7, cloud_forest → stony_peaks 5, beach → stony_peaks 2.
- Hoenn: biome fix 'Weather Institute rainforest': 18 tiles changed of 23 in its area (BIOME_FIXES, late): rocky_jungle → amethyst_rainforest 11, beach → amethyst_rainforest 7.
- Hoenn: biome fix 'Fortree jungle': 28 tiles changed of 31 in its area (BIOME_FIXES, late): desert → jungle 28.
- Hoenn: biome fix 'Fortree hillside leftovers': 3 tiles changed of 36 in its area (BIOME_FIXES, late): rocky_jungle → jungle 3.
- Hoenn: biome fix 'Route 116 rocky jungle': 32 tiles changed of 46 in its area (BIOME_FIXES, late): forested_highlands → rocky_jungle 32.
- Hoenn: biome fix 'Route 119 south foot': 16 tiles changed of 23 in its area (BIOME_FIXES, late): sparse_jungle → jungle 16.
- Hoenn: biome fix 'Jagged Pass west slopes': 15 tiles changed of 15 in its area (BIOME_FIXES, late): rocky_jungle → savanna_plateau 11, windswept_savanna → savanna_plateau 2, ashen_savanna → savanna_plateau 2.
- Hoenn: biome fix 'Route 112 slopes': 11 tiles changed of 15 in its area (BIOME_FIXES, late): ashen_savanna → savanna_slopes 5, hot_shrubland → savanna_slopes 4, volcanic_peaks → savanna_slopes 2.
- Hoenn: biome fix 'Route 111 north rocks': 12 tiles changed of 19 in its area (BIOME_FIXES, late): ashen_savanna → desert_canyon 12.
- Hoenn: biome fix 'Mt. Chimney east cliffs': 15 tiles changed of 27 in its area (BIOME_FIXES, late): desert → bryce_canyon 8, ashen_savanna → bryce_canyon 7.
- Hoenn: biome fix 'Route 111 east lush edge': 16 tiles changed of 16 in its area (BIOME_FIXES, late): jungle → lush_desert 9, desert → lush_desert 7.
- Hoenn: biome fix 'Route 119 bamboo grove': 16 tiles changed of 17 in its area (BIOME_FIXES, late): jungle → bamboo_jungle 16.
- Hoenn: biome fix 'Mt. Chimney ash ring': 22 tiles changed of 60 in its area (BIOME_FIXES, late): desert_canyon → ashen_savanna 11, bryce_canyon → ashen_savanna 11.
- Hoenn: 23 river points lowered to their ground (at most 6 blocks).
- Hoenn: 2 river points out at sea past a mouth dropped.
- Sinnoh: narrow (1-2 tile) water line of 12 atlas tiles (atlas rows 39-45, cols 65-68) converted to a river.
- Sinnoh: narrow (1-2 tile) water line of 20 atlas tiles (atlas rows 38-46, cols 12-25) converted to a river.
- Sinnoh: narrow strip of raised water (4 tiles, Y 68-73) is a stream or canal, not made a lake.
- Sinnoh: 4 thin water strips turned into river lines.
- Sinnoh: 2 inland beach tiles took their neighbouring biome.
- Sinnoh: smoothed 7 single-tile biome specks.
- Sinnoh: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (46 tiles added, 10 removed).
- Sinnoh: Twinleaf nudged +0 rows, -1 columns (tiles) to keep 2 tiles of road from Sandgem at this scale.
- Sinnoh: Sandgem nudged +1 rows, +1 columns (tiles) to keep 2 tiles of road from Jubilife at this scale.
- Sinnoh: Jubilife nudged -1 rows, +0 columns (tiles) to keep 2 tiles of road from Sandgem at this scale.
- Sinnoh: Hearthome nudged +0 rows, -1 columns (tiles) to keep 2 tiles of road from Solaceon at this scale.
- Sinnoh: Solaceon nudged +0 rows, +1 columns (tiles) to keep 2 tiles of road from Hearthome at this scale.
- Sinnoh: land extension Iron Island: 2 tiles raised to meet it.
- Sinnoh: land extension Iron Island: 3 tiles of minecraft:windswept_gravelly_hills added (LAND_EXTENSIONS).
- Sinnoh: land extension Fullmoon Island: 0 tiles raised to meet it.
- Sinnoh: land extension Fullmoon Island: 4 tiles of terralith:moonlight_grove added (LAND_EXTENSIONS).
- Sinnoh: land extension Victory Road landing: 4 tiles raised to meet it.
- Sinnoh: land extension Victory Road landing: 11 tiles of minecraft:plains added (LAND_EXTENSIONS).
- Sinnoh: land extension Pokémon League cliff: 12 tiles raised to meet it.
- Sinnoh: land extension Pokémon League cliff: 2 tiles of terralith:rocky_mountains added (LAND_EXTENSIONS).
- Sinnoh: wetland 'Great Marsh wetland': 110 tiles in the area, 79 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Veilstone rock rim': 19 tiles raised (to level 4 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Oreburgh Gate ridge': 35 tiles raised (to level 5 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Victory Road ridge': 19 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: ridge 'Pokémon League cliff': 5 tiles raised (to level 6 inside, one level less per tile around it) (ELEVATION_FIXES).
- Sinnoh: Jubilife uses the city build jubilife instead of its village.
- Sinnoh: Hearthome uses the city build hearthome instead of its village.
- Sinnoh: Veilstone uses the city build veilstone instead of its village.
- Sinnoh: the Oreburgh Gate stretch of route 203 is a cave route (throughCave).
- Sinnoh: the Ravaged Path stretch of route 204–205 is a cave route (throughCave).
- Sinnoh: tunnel '204–205 / Ravaged Path' mostly runs under low ground (0/3 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: Route 201 bent through lower ground (up to 44 blocks, VALLEY_SEEK).
- Sinnoh: Route 203 (2) bent through lower ground (up to 70 blocks, VALLEY_SEEK).
- Sinnoh: Route 204–205 (2) bent through lower ground (up to 140 blocks, VALLEY_SEEK).
- Sinnoh: Route 210 bent through lower ground (up to 134 blocks, VALLEY_SEEK).
- Sinnoh: Route 212 bent through lower ground (up to 112 blocks, VALLEY_SEEK).
- Sinnoh: Route 213 bent through lower ground (up to 43 blocks, VALLEY_SEEK).
- Sinnoh: Route 214 bent through lower ground (up to 57 blocks, VALLEY_SEEK).
- Sinnoh: Route 216–217 bent through lower ground (up to 144 blocks, VALLEY_SEEK).
- Sinnoh: Route 218 bent through lower ground (up to 64 blocks, VALLEY_SEEK).
- Sinnoh: Route 218 crosses 2 tiles of open sea; no road there.
- Sinnoh: Route 226–229 bent through lower ground (up to 143 blocks, VALLEY_SEEK).
- Sinnoh: Route 226–229 crosses 5 tiles of open sea; no road there.
- Sinnoh: Lake at Y 80 moved 68 blocks, radius 135 to 81, to keep 24 blocks of shore from the towns its water reached (101 blocks in) (T-12).
- Sinnoh: Lake at Y 156 moved 44 blocks to keep 24 blocks of shore from the towns its water reached (22 blocks in) (T-12).
- Sinnoh: Spear Pillar moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Turnback Cave moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Valor Cavern moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Acuity Cavern moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Fullmoon Island (cobbleverse:fullmoon_island) placed on open water (a sea structure, 38 tiles from the nearest sea route), 6 tile(s) from its atlas spot.
- Sinnoh: Route 224 white rock and Seabreak Path access (cobbleverse:flower_paradise) placed on open water (a sea structure, 8 tiles from the nearest sea route), 8 tile(s) from its atlas spot.
- Sinnoh: Stark Mountain cavern deepened from 120 to 213 blocks for its 14-block roof.
- Sinnoh: Iron Island cavern deepened from 30 to 31 blocks for its 23-block roof.
- Sinnoh: 207–208: end tile left the Mt. Coronet cavern, so the route opens on the surface.
- Sinnoh: 211: end tile left the Mt. Coronet cavern, so the route opens on the surface.
- Sinnoh: Mt. Coronet / Spear Pillar path: a 5-tile cave route from beside Spear Pillar to tile [43, 35] (level 6).
- Sinnoh: Spear Pillar on a summit at tile [38, 32] (moved 3 tiles; mean level 8.9 around it; 3 tiles raised to level 9; 4 tiles from the nearest town; 25 plateau tiles).
- Sinnoh: Route 216–217 starts inside Mt. Coronet: a 8-tile passage up to its mouth; 9 road tiles nearer the town dropped (fromCave).
- Sinnoh: Wayward Cave: entrance passage surfaces by Route 206 / Cycling Road (access).
- Sinnoh: Ruin Maniac Cave / Maniac Tunnel: entrance passage surfaces by Route 214 (access).
- Sinnoh: Turnback Cave: entrance passage surfaces by Route 214 (access).
- Sinnoh: Iron Island: entrance passage surfaces by island (access).
- Sinnoh: boat route from Canalave to Iron Island: 16 sea tiles (boatFrom).
- Sinnoh: 12 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 210 4, Route 212 8, Route 216–217 (2) 8, Route 226–229 78
- Sinnoh: Surf routes kept open: 8 tiles turned to water beside 27 W tiles, 3 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 209 (1), Route 210 (2), Route 216–217 (2) (6), Route 226–229 (1)
- Sinnoh: biome fix 'Great Marsh': 19 tiles changed of 53 in its area (BIOME_FIXES): forest → swamp 9, meadow → swamp 5, valley_clearing → swamp 5.
- Sinnoh: biome fix 'Pastoria south marsh': 39 tiles changed of 41 in its area (BIOME_FIXES): old_growth_spruce_taiga → swamp 25, birch_forest → swamp 13, forest → swamp 1.
- Sinnoh: biome fix 'Great Marsh lowland': 17 tiles changed of 76 in its area (BIOME_FIXES): old_growth_spruce_taiga → swamp 11, birch_taiga → swamp 4, plains → swamp 2.
- Sinnoh: biome fix 'Route 212 woods': 3 tiles changed of 72 in its area (BIOME_FIXES): swamp → old_growth_spruce_taiga 3.
- Sinnoh: biome fix 'Northern snowfield (Routes 216-217, Acuity, Snowpoint)': 52 tiles changed of 228 in its area (BIOME_FIXES): rocky_mountains → snowy_slopes 23, forested_highlands → snowy_taiga 17, cold_shrubland → snowy_plains 10, taiga → snowy_taiga 2.
- Sinnoh: biome fix 'Snow belt: marsh off the slopes': 9 tiles changed of 199 in its area (BIOME_FIXES): ice_marsh → snowy_taiga 9.
- Sinnoh: biome fix 'Route 216 west shore ice marsh': 20 tiles changed of 20 in its area (BIOME_FIXES): snowy_taiga → ice_marsh 8, snowy_plains → ice_marsh 7, snowy_cherry_grove → ice_marsh 3, wintry_forest → ice_marsh 2.
- Sinnoh: biome fix 'Mt. Coronet high ground': 43 tiles changed of 130 in its area (BIOME_FIXES): birch_forest → rocky_mountains 11, forested_highlands → rocky_mountains 10, wintry_forest → snowy_slopes 8, snowy_badlands → jagged_peaks 7, temperate_highlands → rocky_mountains 5, taiga → rocky_mountains 2.
- Sinnoh: biome fix 'Route 227 ash fall': 10 tiles changed of 12 in its area (BIOME_FIXES): forest → ashen_savanna 4, lush_valley → ashen_savanna 2, shrubland → ashen_savanna 2, old_growth_pine_taiga → ashen_savanna 1, desert → ashen_savanna 1.
- Sinnoh: biome fix 'Route 228 desert': 9 tiles changed of 11 in its area (BIOME_FIXES): forest → desert 4, ashen_savanna → desert 3, brushland → desert 2.
- Sinnoh: biome fix 'Route 229 forest': 2 tiles changed of 3 in its area (BIOME_FIXES): jungle → forest 2.
- Sinnoh: biome fix 'Route 225 woods': 3 tiles changed of 27 in its area (BIOME_FIXES): sparse_jungle → old_growth_pine_taiga 2, lush_valley → valley_clearing 1.
- Sinnoh: biome fix 'Iron Island rock': 4 tiles changed of 7 in its area (BIOME_FIXES): beach → windswept_gravelly_hills 4.
- Sinnoh: biome fix 'Eterna Forest': 10 tiles changed of 28 in its area (BIOME_FIXES): forest → dark_forest 9, old_growth_spruce_taiga → dark_forest 1.
- Sinnoh: biome fix 'Old Chateau grounds': 9 tiles changed of 9 in its area (BIOME_FIXES): old_growth_birch_forest → pale_garden 5, dark_forest → pale_garden 3, old_growth_spruce_taiga → pale_garden 1.
- Sinnoh: biome fix 'Floaroma meadow': 9 tiles changed of 11 in its area (BIOME_FIXES): taiga → flower_forest 5, sunflower_plains → flower_forest 2, old_growth_spruce_taiga → flower_forest 1, valley_clearing → flower_forest 1.
- Sinnoh: biome fix 'Oreburgh rim rock': 6 tiles changed of 17 in its area (BIOME_FIXES): siberian_grove → stony_peaks 6.
- Sinnoh: biome fix 'Oreburgh rim shield': 1 tiles changed of 2 in its area (BIOME_FIXES): siberian_grove → shield 1.
- Sinnoh: biome fix 'North of Eterna lowland': 5 tiles changed of 20 in its area (BIOME_FIXES): wintry_lowlands → birch_taiga 5.
- Sinnoh: biome fix 'Eterna snowy-badlands speck': 1 tiles changed of 6 in its area (BIOME_FIXES): snowy_badlands → rocky_mountains 1.
- Sinnoh: biome fix 'Coronet north summit': 10 tiles changed of 22 in its area (BIOME_FIXES): snowy_slopes → frozen_peaks 7, rocky_mountains → frozen_peaks 3.
- Sinnoh: biome fix 'Coronet ice-spikes speck': 1 tiles changed of 10 in its area (BIOME_FIXES): ice_spikes → glacial_chasm 1.
- Sinnoh: biome fix 'Coronet north face': 19 tiles changed of 19 in its area (BIOME_FIXES): rocky_mountains → snowy_badlands 8, frozen_peaks → snowy_badlands 4, wintry_lowlands → snowy_badlands 3, siberian_taiga → snowy_badlands 2, forested_highlands → snowy_badlands 1, snowy_slopes → snowy_badlands 1.
- Sinnoh: biome fix 'Coronet Siberian taiga': 7 tiles changed of 11 in its area (BIOME_FIXES): snowy_plains → siberian_taiga 5, forested_highlands → siberian_taiga 2.
- Sinnoh: biome fix 'Route 216 glacial chasm': 14 tiles changed of 14 in its area (BIOME_FIXES): snowy_slopes → glacial_chasm 6, ice_spikes → glacial_chasm 4, snowy_plains → glacial_chasm 2, snowy_cherry_grove → glacial_chasm 1, frozen_peaks → glacial_chasm 1.
- Sinnoh: biome fix 'Acuity Siberian grove': 5 tiles changed of 5 in its area (BIOME_FIXES): snowy_taiga → siberian_grove 5.
- Sinnoh: biome fix 'Route 216 snowy cherry grove': 7 tiles changed of 9 in its area (BIOME_FIXES): ice_marsh → snowy_cherry_grove 5, snowy_plains → snowy_cherry_grove 1, snowy_taiga → snowy_cherry_grove 1.
- Sinnoh: biome fix 'Snowpoint wintry lowland': 16 tiles changed of 16 in its area (BIOME_FIXES): snowy_plains → wintry_lowlands 9, snowy_slopes → wintry_lowlands 7.
- Sinnoh: biome fix 'Route 217 snowy shield': 8 tiles changed of 10 in its area (BIOME_FIXES): snowy_plains → snowy_shield 5, snowy_taiga → snowy_shield 3.
- Sinnoh: biome fix 'Fullmoon Island': 0 tiles changed of 4 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Newmoon Island': 9 tiles changed of 9 in its area (BIOME_FIXES): forest → moonlight_valley 6, beach → moonlight_valley 3.
- Sinnoh: biome fix 'Route 213 beach': 16 tiles changed of 16 in its area (BIOME_FIXES): birch_taiga → beach 12, orchid_swamp → beach 2, swamp → beach 2.
- Sinnoh: biome fix 'Route 222 and Sunyshore beach': 19 tiles changed of 26 in its area (BIOME_FIXES): steppe → beach 14, shrubland → beach 3, birch_taiga → beach 2.
- Sinnoh: biome fix 'Route 210 north highlands': 18 tiles changed of 49 in its area (BIOME_FIXES): valley_clearing → temperate_highlands 18.
- Sinnoh: biome fix 'Route 210 north foot': 11 tiles changed of 14 in its area (BIOME_FIXES): valley_clearing → meadow 11.
- Sinnoh: biome fix 'Victory Road foot': 18 tiles changed of 32 in its area (BIOME_FIXES): valley_clearing → plains 18.
- Sinnoh: biome fix 'Route 224': 31 tiles changed of 59 in its area (BIOME_FIXES): birch_forest → forest 31.
- Sinnoh: biome fix 'Route 224 Gracidea meadow': 10 tiles changed of 10 in its area (BIOME_FIXES): forest → blooming_valley 10.
- Sinnoh: biome fix 'Veilstone rock': 27 tiles changed of 51 in its area (BIOME_FIXES): steppe → shield 27.
- Sinnoh: biome fix 'Veilstone rim rock': 7 tiles changed of 7 in its area (BIOME_FIXES): forest → stony_peaks 3, taiga → stony_peaks 3, shield → stony_peaks 1.
- Sinnoh: biome fix 'Stark Mountain cone': 5 tiles changed of 15 in its area (BIOME_FIXES): cold_shrubland → volcanic_peaks 5.
- Sinnoh: biome fix 'Stark Mountain red dust': 20 tiles changed of 20 in its area (BIOME_FIXES): old_growth_birch_forest → red_oasis 12, cold_shrubland → red_oasis 8.
- Sinnoh: biome fix 'Battle Zone lush specks': 3 tiles changed of 127 in its area (BIOME_FIXES): lush_valley → taiga 3.
- Sinnoh: biome fix 'Route 205-206 slopes': 18 tiles changed of 29 in its area (BIOME_FIXES): valley_clearing → forested_highlands 18.
- Sinnoh: wetland 'Great Marsh wetland': 9 shallow pools (ELEVATION_FIXES).
- Sinnoh: biome smoothing (SMOOTHING): elevation band 16 tiles, near-duplicates consolidated 169 tiles, majority filter 313 tiles, small patches merged 78 tiles, slivers 13 tiles, regrown to keep every biome 117 tiles. Before: 198 patches, median 4.0 tiles, largest 92, 163 under the 16-tile minimum patch; after: 96 patches, median 15.0 tiles, largest 127, 50 under the 16-tile minimum patch.
- Sinnoh: altitude rule (HIGH_BIOMES): 17 tiles of cold/high-mountain biome below its band changed: frozen_peaks → snowy_cherry_grove 5, jagged_peaks → forested_highlands 5, stony_peaks → shield 3, snowy_slopes → snowy_plains 2, glacial_chasm → snowy_plains 1, glacial_chasm → snowy_cherry_grove 1.
- Sinnoh: biome fix 'Snowpoint snowy shore': 9 tiles changed of 9 in its area (BIOME_FIXES, late): ice_marsh → snowy_beach 6, snowy_taiga → snowy_beach 2, snowy_plains → snowy_beach 1.
- Sinnoh: biome fix 'Snow belt regrowth cleanup': 10 tiles changed of 232 in its area (BIOME_FIXES, late): moonlight_valley → wintry_lowlands 7, ice_spikes → glacial_chasm 3.
- Sinnoh: 13 river points lowered to their ground (at most 12 blocks).
- Sinnoh: 3 river points out at sea past a mouth dropped.
- Unova: narrow (1-2 tile) water line of 12 atlas tiles (atlas rows 28-31, cols 43-49) converted to a river.
- Unova: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 64-66, cols 43-49) converted to a river.
- Unova: 1 thin water strips turned into river lines.
- Unova: smoothed 3 single-tile biome specks.
- Unova: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (86 tiles added, 53 removed).
- Unova: wetland 'Icirrus wetland': 29 tiles in the area, 61 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Unova: wetland 'Giant Chasm crater': 12 tiles in the area, 12 tiles lowered (to level 2 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Unova: Castelia uses the city build castelia instead of its village.
- Unova: Nimbasa uses the city build nimbasa instead of its village.
- Unova: Opelucid uses the city build opelucid instead of its village.
- Unova: the Chargestone Cave stretch of route 6 is a cave route (throughCave).
- Unova: the Victory Road · Black 2/White 2 stretch of route 22–23 / Victory Road is a cave route (throughCave).
- Unova: route 10 does not pass Victory Road · Black/White; left on the surface.
- Unova: the Victory Road · Black/White stretch of route 10 / Victory Road is a cave route (throughCave).
- Unova: tunnel '6 / Chargestone Cave' mostly runs under low ground (0/9 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Unova: Route 7 bent through lower ground (up to 108 blocks, VALLEY_SEEK).
- Unova: Route 8 bent through lower ground (up to 53 blocks, VALLEY_SEEK).
- Unova: Route 9 bent through lower ground (up to 44 blocks, VALLEY_SEEK).
- Unova: Route 13 bent through lower ground (up to 107 blocks, VALLEY_SEEK).
- Unova: Route 14 bent through lower ground (up to 98 blocks, VALLEY_SEEK).
- Unova: Route Celestial Tower path bent through lower ground (up to 129 blocks, VALLEY_SEEK).
- Unova: Clay Tunnel cavern deepened from 68 to 87 blocks for its 12-block roof.
- Unova: raised a small island for P2 Laboratory.
- Unova: 7 / Twist Mountain: end tile left the Clay Tunnel cavern, so the route opens on the surface.
- Unova: Mistralton Cave: entrance passage surfaces by Route 6 (access).
- Unova: Giant Chasm: entrance passage surfaces by Route 13 (access).
- Unova: Clay Tunnel: entrance passage surfaces by town:Driftveil (access).
- Unova: Relic Passage: entrance passage surfaces by town:Castelia (access).
- Unova: Relic Passage: entrance passage surfaces by town:Driftveil (access).
- Unova: Relic Castle: entrance passage surfaces by Route 4 (access).
- Unova: 9 cavern entrance passage(s) (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 10 / Victory Road 11, Route 13 7, Route 14 15, Route 22–23 / Victory Road 10, Route 8 5, Route Dragonspiral path 2
- Unova: Surf routes kept open: 5 tiles turned to water beside 49 W tiles, 11 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 7 (1), Route 13 (2), Route 14 (3), Route Celestial Tower path (2)
- Unova: biome fix 'P2 Laboratory island': 7 tiles changed of 7 in its area (BIOME_FIXES): beach → plains 7.
- Unova: biome fix 'Desert Resort': 2 tiles changed of 79 in its area (BIOME_FIXES): plains → desert 2.
- Unova: biome fix 'Relic Castle sands': 8 tiles changed of 8 in its area (BIOME_FIXES): desert → ancient_sands 8.
- Unova: biome fix 'Desert Resort west rim': 5 tiles changed of 16 in its area (BIOME_FIXES): wooded_badlands → badlands 5.
- Unova: biome fix 'Desert Resort north rim': 5 tiles changed of 5 in its area (BIOME_FIXES): desert → eroded_badlands 5.
- Unova: biome fix 'Desert Resort oasis': 8 tiles changed of 8 in its area (BIOME_FIXES): desert → desert_oasis 8.
- Unova: biome fix 'Desert Resort east rim': 9 tiles changed of 9 in its area (BIOME_FIXES): desert → arid_highlands 6, desert_oasis → arid_highlands 2, plains → arid_highlands 1.
- Unova: biome fix 'Route 4 sandy valley': 0 tiles changed of 8 in its area (BIOME_FIXES).
- Unova: biome fix 'Icirrus marsh and Route 8': 22 tiles changed of 22 in its area (BIOME_FIXES): forest → swamp 16, forested_highlands → swamp 3, taiga → swamp 2, old_growth_spruce_taiga → swamp 1.
- Unova: biome fix 'Icirrus winter fringe': 15 tiles changed of 15 in its area (BIOME_FIXES): swamp → ice_marsh 7, old_growth_spruce_taiga → ice_marsh 4, forest → ice_marsh 4.
- Unova: biome fix 'Route 13 beaches': 4 tiles changed of 4 in its area (BIOME_FIXES): plains → beach 2, forest → beach 2.
- Unova: biome fix 'Route 13 sea cliffs': 19 tiles changed of 27 in its area (BIOME_FIXES): forest → windswept_hills 19.
- Unova: biome fix 'Chargestone crags': 13 tiles changed of 15 in its area (BIOME_FIXES): windswept_forest → amethyst_canyon 8, valley_clearing → amethyst_canyon 5.
- Unova: biome fix 'Lostlorn Forest': 18 tiles changed of 18 in its area (BIOME_FIXES): flower_forest → dark_forest 13, old_growth_birch_forest → dark_forest 2, plains → dark_forest 2, forest → dark_forest 1.
- Unova: wetland 'Icirrus wetland': 1 shallow pools (ELEVATION_FIXES).
- Unova: biome smoothing (SMOOTHING): elevation band 20 tiles, near-duplicates consolidated 157 tiles, majority filter 297 tiles, small patches merged 75 tiles, slivers 13 tiles, regrown to keep every biome 106 tiles. Before: 126 patches, median 8.0 tiles, largest 180, 81 under the 16-tile minimum patch; after: 69 patches, median 25 tiles, largest 220, 20 under the 16-tile minimum patch.
- Unova: altitude rule (HIGH_BIOMES): 29 tiles of cold/high-mountain biome below its band changed: rocky_mountains → windswept_forest 10, rocky_mountains → amethyst_canyon 5, rocky_mountains → forested_highlands 4, rocky_mountains → forest 4, rocky_mountains → swamp 3, rocky_mountains → taiga 1, rocky_mountains → valley_clearing 1, rocky_mountains → steppe 1.
- Unova: biome fix 'Desert Resort lush edge': 5 tiles changed of 7 in its area (BIOME_FIXES, late): desert → lush_desert 5.
- Unova: 8 river points lowered to their ground (at most 7 blocks).
- Hoenn: placed as on the world map, 1.36x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Unova: placed as on the world map, 1.00x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Sinnoh: placed as on the world map, 1.22x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Hoenn: Route 103 lookout moved out of a city's suburb band to tile [29, 23].
- Johto: cave biome Mt. Mortar dripstone: minecraft:dripstone_caves under a 536-block circle (CAVE_BIOMES).
- Kanto: cave biome Mt. Moon dripstone: minecraft:dripstone_caves under a 192-block circle (CAVE_BIOMES).
- Hoenn: cave biome Fiery Path: minecraft:sulfur_caves under a 487-block circle (CAVE_BIOMES).
- Hoenn: cave biome Route 119 lush caves: minecraft:lush_caves under a 216-block circle (CAVE_BIOMES).
- Sinnoh: cave biome Turnback Cave: minecraft:deep_dark under a 449-block circle (CAVE_BIOMES).
- Unova: cave biome Chargestone dripstone: minecraft:dripstone_caves under a 168-block circle (CAVE_BIOMES).
- League link: Kanto League at -1720, -1480 <-> Johto League on a sky island at 1000000, 150, 0.
- Stronghold: always under Kanto + Johto at x=-1400, z=-520 (tile 23, 63: inland, away from towns, roads, caves and lakes).
