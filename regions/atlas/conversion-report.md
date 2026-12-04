# Atlas → Cobble Regions conversion report

Scale: **480 blocks per atlas unit**, 80-block tiles (6 tiles per unit; each atlas tile = 0.75 tiles).
Each landmass has a 5-tile margin; where the atlas land runs off its frame it continues into a ragged coast. Frames are 0 blocks apart. Towns, ports, roads, rivers, lakes, caverns and heights keep their size in blocks; only the wilderness changes with the scale.

## Landmasses

| Landmass | Tiles | Blocks | North-west corner | Towns | Roads | Cave tunnels | Caverns | Rivers | Lakes | Placed structures |
|---|---|---|---|---|---|---|---|---|---|---|
| Kanto + Johto | 106 × 58 | 8,480 × 4,640 | -6400, -2320 | 20 | 35 | 14 | 12 | 7 | 2 | 41 |
| Hoenn | 82 × 58 | 6,560 × 4,640 | -6080, 2720 | 16 | 24 | 10 | 8 | 7 | 1 | 35 |
| Sinnoh | 70 × 70 | 5,600 × 5,600 | -9760, 8160 | 17 | 38 | 18 | 16 | 7 | 13 | 40 |
| Unova | 76 × 70 | 6,080 × 5,600 | 5120, 0 | 19 | 27 | 10 | 8 | 10 | 7 | 17 |

## Ocean between landmasses (closest coasts)

- Kanto + Johto ↔ Hoenn: 2,054 blocks
- Kanto + Johto ↔ Sinnoh: 7,301 blocks
- Kanto + Johto ↔ Unova: 4,273 blocks
- Hoenn ↔ Sinnoh: 2,116 blocks
- Hoenn ↔ Unova: 5,656 blocks
- Sinnoh ↔ Unova: 10,839 blocks

World spawn: Pallet Town, x=-960, z=560.

## Towns, villages and gyms

| Town | Size | Max buildings | Village (first that exists) | Gym | Buildings swapped in |
|---|---|---|---|---|---|
| New Bark (Johto) | town, 9 tiles | 10 | bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab |
| Cherrygrove (Johto) | city, 9 tiles | 12 | bca:village/default_mid, set:minecraft:villages | — | — |
| Violet (Johto) | city, 16 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, set:minecraft:villages | cobbleverse:valerio | — |
| Azalea (Johto) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:raffaello | — |
| Goldenrod (Johto) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:chiara | cobbleregions:game_corner, cobbleverse:rocket_radio_tower |
| Ecruteak (Johto) | city, 16 tiles | no cap | repurposed_structures:village_cherry, bca:village/dark_mid, set:minecraft:villages | cobbleverse:angelo | cobbleverse:bell_tower, cobbleverse:burned_tower |
| Olivine (Johto) | city, 12 tiles | no cap | ctov:large/village_beach, bca:village/default_mid, set:minecraft:villages | cobbleverse:jasmine | — |
| Cianwood (Johto) | city, 16 tiles | no cap | ctov:large/village_beach, bca:village/fighting_mid, set:minecraft:villages | cobbleverse:furio | — |
| Mahogany (Johto) | town, 9 tiles | no cap | repurposed_structures:village_bamboo, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:alfredo | — |
| Blackthorn (Johto) | city, 16 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, set:minecraft:villages | cobbleverse:sandra | — |
| Pallet (Kanto) | town, 7 tiles | no cap | ccs:pallet, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleverse:ash |
| Viridian (Kanto) | city, 16 tiles | no cap | ccs:viridian, bca:village/default_mid, set:minecraft:villages | cobbleverse:giovanni | — |
| Pewter (Kanto) | city, 16 tiles | no cap | ccs:pewter, bca:village/default_mid, set:minecraft:villages | cobbleverse:brock | cobbleregions:museum |
| Cerulean (Kanto) | city, 16 tiles | no cap | ccs:cerulean, bca:village/default_mid, set:minecraft:villages | cobbleverse:misty | — |
| Lavender (Kanto) | town, 4 tiles | no cap | ccs:lavender, bca:village/dark_small, set:minecraft:villages | — | — |
| Vermilion (Kanto) | city, 16 tiles | no cap | ccs:vermilion, bca:village/default_mid, set:minecraft:villages | cobbleverse:ltsurge | cobbleregions:fan_club |
| Celadon (Kanto) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:erika | cobbleregions:game_corner |
| Saffron (Kanto) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:sabrina | cobbleregions:dojo, cobbleverse:team_rocket_tower |
| Fuchsia (Kanto) | city, 16 tiles | no cap | ccs:fuchsia, bca:village/default_mid, set:minecraft:villages | cobbleverse:koga | — |
| Cinnabar (Kanto) | town, 7 tiles | no cap | ccs:cinnabar, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:blaine | — |
| Littleroot (Hoenn) | town, 9 tiles | 10 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab |
| Oldale (Hoenn) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Petalburg (Hoenn) | city, 16 tiles | 14 | bca:village/default_mid, set:minecraft:villages | cobbleverse:norman | — |
| Rustboro (Hoenn) | city, 16 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, set:minecraft:villages | cobbleverse:petra | — |
| Dewford (Hoenn) | town, 9 tiles | no cap | ctov:large/village_beach, bca:village/fighting_small, set:minecraft:villages | cobbleverse:rudi | — |
| Slateport (Hoenn) | big city, 10 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | cobbleregions:museum, cobbleregions:containers |
| Mauville (Hoenn) | city, 16 tiles | 15 | bca:village/default_mid, set:minecraft:villages | cobbleverse:walter | cobbleregions:game_corner |
| Verdanturf (Hoenn) | town, 9 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Lavaridge (Hoenn) | town, 9 tiles | no cap | ctov:large/village_mesa, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | cobbleverse:fiammetta | — |
| Fallarbor (Hoenn) | town, 9 tiles | no cap | ctov:small/village_desert, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Fortree (Hoenn) | city, 16 tiles | no cap | ctov:large/village_jungle_tree, bca:village/default_mid, set:minecraft:villages | cobbleverse:alice | — |
| Lilycove (Hoenn) | big city, 14 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | cobbleregions:museum |
| Mossdeep (Hoenn) | city, 16 tiles | no cap | ctov:large/village_beach, bca:village/default_mid, set:minecraft:villages | cobbleverse:tell_pat | — |
| Sootopolis (Hoenn) | city, 16 tiles | no cap | terralith:fortified_village, bca:village/default_mid, set:minecraft:villages | cobbleverse:adriano | — |
| Pacifidlog (Hoenn) | water town, 4 tiles | no cap | joshie:village_ocean | — | cobbleregions:pokecenter_wooden |
| Ever Grande (Hoenn) | city, 9 tiles | 15 | bca:village/default_mid, set:minecraft:villages | — | — |
| Twinleaf (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Sandgem (Sinnoh) | town, 9 tiles | no cap | ctov:small/village_beach, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:lab |
| Jubilife (Sinnoh) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Oreburgh (Sinnoh) | city, 16 tiles | no cap | ctov:large/village_mountain, bca:village/default_mid, set:minecraft:villages | cobbleverse:pedro | cobbleregions:museum |
| Floaroma (Sinnoh) | town, 9 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Eterna (Sinnoh) | city, 16 tiles | no cap | repurposed_structures:village_cherry, bca:village/default_mid, set:minecraft:villages | cobbleverse:gardenia | cobbleverse:eterna_building |
| Hearthome (Sinnoh) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:fannie | — |
| Solaceon (Sinnoh) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | cobbleregions:day_care |
| Celestic (Sinnoh) | town, 9 tiles | no cap | terralith:fortified_village, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Veilstone (Sinnoh) | big city, 21 tiles | no cap | bca:village/default_large, set:minecraft:villages | cobbleverse:marzia | cobbleregions:game_corner, cobbleregions:containers, cobbleverse:team_galactic_hq |
| Pastoria (Sinnoh) | city, 16 tiles | no cap | ctov:large/village_swamp, bca:village/default_mid, set:minecraft:villages | cobbleverse:omar | — |
| Sunyshore (Sinnoh) | city, 16 tiles | 10 | bca:village/default_mid, set:minecraft:villages | cobbleverse:corrado | cobbleregions:kit_shopflat, cobbleregions:kit_cafe, cobbleregions:kit_shopflat_b, cobbleregions:kit_cafe_b |
| Canalave (Sinnoh) | city, 16 tiles | no cap | ctov:large/village_beach, bca:village/default_mid, set:minecraft:villages | cobbleverse:ferruccio | cobbleregions:museum |
| Snowpoint (Sinnoh) | city, 16 tiles | no cap | ctov:large/village_mountain_alpine, bca:village/default_mid, set:minecraft:villages | cobbleverse:bianca | — |
| Fight Area (Sinnoh) | town, 9 tiles | no cap | ctov:small/village_beach, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Survival Area (Sinnoh) | town, 9 tiles | no cap | repurposed_structures:village_mountains, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Resort Area (Sinnoh) | town, 9 tiles | no cap | ctov:small/village_beach, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | terralith:valley_lodge |
| Nuvema (Unova) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Accumula (Unova) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Striaton (Unova) | city, 9 tiles | 12 | bca:village/default_mid, set:minecraft:villages | — | — |
| Nacrene (Unova) | city, 9 tiles | 12 | bca:village/default_mid, set:minecraft:villages | — | — |
| Castelia (Unova) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Nimbasa (Unova) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Driftveil (Unova) | city, 9 tiles | no cap | ctov:large/village_beach, bca:village/default_mid, set:minecraft:villages | — | — |
| Mistralton (Unova) | city, 9 tiles | 13 | bca:village/default_mid, set:minecraft:villages | — | — |
| Icirrus (Unova) | city, 9 tiles | no cap | ctov:large/village_swamp, bca:village/default_mid, set:minecraft:villages | — | — |
| Opelucid (Unova) | big city, 16 tiles | no cap | bca:village/default_large, set:minecraft:villages | — | — |
| Lacunosa (Unova) | town, 9 tiles | no cap | terralith:fortified_village, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Undella (Unova) | town, 9 tiles | no cap | ctov:small/village_beach, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Black City / White Forest (Unova) | version site, 9 tiles | 13 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Anville (Unova) | town, 9 tiles | 11 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Aspertia (Unova) | city, 9 tiles | 13 | bca:village/default_mid, set:minecraft:villages | — | — |
| Floccesy (Unova) | town, 9 tiles | 12 | bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Virbank (Unova) | city, 9 tiles | no cap | ctov:large/village_beach, bca:village/default_mid, set:minecraft:villages | — | — |
| Lentimas (Unova) | town, 9 tiles | no cap | ctov:small/village_desert_oasis, bca:village/default_mid, bca:village/default_small, set:minecraft:villages | — | — |
| Humilau (Unova) | city, 9 tiles | no cap | ctov:large/village_swamp, bca:village/default_mid, set:minecraft:villages | — | — |

## Story locations (villain-team bases)

- Johto: `cobbleverse:rocket_radio_tower` → Goldenrod, on its city plot (or beside the city if too big)
- Kanto: `cobbleverse:team_rocket_tower` → Saffron, on its city plot (or beside the city if too big)
- Sinnoh: `cobbleverse:team_galactic_hq` → Veilstone, on its city plot (or beside the city if too big)
- Sinnoh: `cobbleverse:eterna_building` → Eterna, swapped into the village (or beside it if too big)
- Sinnoh: `cobbleverse:wind_plant` → Floaroma, landmark at tile [42, 20], 2 tile(s) from the town edge, outside the town surroundings (floral)

Random copies of these are banned (structures.legendaryPatterns). The pack has no Team Aqua/Magma, Plasma, Flare, Skull or Yell buildings; stand-ins for the Aqua and Magma hideouts, the Game Corners and the Galactic Warehouse are in TOWN_BUILDINGS and RUINS.

## Ports (PORT_TOWNS)

Cobble Regions builds each pier (and lighthouse) from places.json "ports" (gen/PortDecorator).

| Town | Sea side | Was on open sea | Now | Tiles turned to sea | Inlet length | Pier at tile | Ship | Lighthouse |
|---|---|---|---|---|---|---|---|---|
| Olivine (Johto) | S | yes | yes | 0 | — | [27, 20] | moored boat (Cobble Regions) | on the shore, W end |
| Cianwood (Johto) | E | yes | yes | 2 | — | [35, 14] | — | — |
| Vermilion (Kanto) | S | no | yes | 8 | — | [31, 84] | ccs:ss_anne at [32, 88] | — |
| Cinnabar (Kanto) | S | yes | yes | 0 | — | [45, 69] | moored boat (Cobble Regions) | — |
| Dewford (Hoenn) | S | yes | yes | 0 | — | [48, 15] | moored boat (Cobble Regions) | — |
| Slateport (Hoenn) | E | yes | yes | 0 | — | [38, 29] | moored boat (Cobble Regions) | — |
| Lilycove (Hoenn) | E | yes | yes | 0 | — | [21, 46] | moored boat (Cobble Regions) | — |
| Mossdeep (Hoenn) | S | yes | yes | 0 | — | [26, 62] | — | — |
| Sunyshore (Sinnoh) | E | yes | yes | 0 | — | [53, 60] | — | on the shore, N end |
| Canalave (Sinnoh) | W | yes | yes | 0 | — | [50, 8] | moored boat (Cobble Regions) | — |
| Snowpoint (Sinnoh) | E | yes | yes | 0 | — | [10, 30] | moored boat (Cobble Regions) | — |
| Fight Area (Sinnoh) | W | no | yes | 2 | — | [26, 44] | moored boat (Cobble Regions) | — |
| Castelia (Unova) | S | yes | yes | 0 | — | [54, 41] | moored boat (Cobble Regions) | — |
| Driftveil (Unova) | E | yes | yes | 1 | — | [38, 26] | — | — |
| Undella (Unova) | E | yes | yes | 0 | — | — | — | — |
| Virbank (Unova) | E | no | yes | 3 | — | [49, 24] | moored boat (Cobble Regions) | — |
| Humilau (Unova) | S | yes | yes | 1 | — | [19, 66] | — | — |

## Legendary sites and leagues placed

- Johto: Whirl Islands inner chamber → `cobbleverse:whirl_island` at tile [40, 18]
- Johto: Ilex Forest shrine → `cobbleverse:celebi_shrine` at tile [42, 25]
- Johto: Ruins of Alph → `minecraft:trail_ruins` at tile [30, 31]
- Johto: Ruins of Alph (2) → `cobblemon:ruins/stonjourner_henge_ruins` at tile [28, 31]
- Johto: Ruins of Alph (3) → `cobblemon:ruins/sol_henge_ruins` at tile [30, 29]
- Johto: Ruins of Alph (4) → `cobblemon:ruins/luna_henge_ruins` at tile [30, 33]
- Johto: Ruins of Alph (5) → `cobblemon:ruins/toppled_pillars_ruins` at tile [32, 31]
- Johto: Sprout Tower → `terralith:mage_tower_autumn` at tile [23, 31]
- Johto: Team Rocket Hideout → `cobblemon:ruins/hidden_bunker_ruins` at tile [21, 34]
- Johto: Embedded Tower → `terralith:mage_tower_winter` at tile [36, 7]
- Johto: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [29, 7]
- Johto: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [28, 5]
- Johto: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [30, 9]
- Johto: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [31, 6]
- Johto: National Park → `cobblemon:habitats/flowerbed_clearing` at tile [26, 25]
- Johto: National Park (2) → `cobblemon:habitats/pinkflowerbed_clearing` at tile [25, 24]
- Johto: National Park (3) → `cobblemon:habitats/sunflowerbed_clearing` at tile [25, 26]
- Johto: National Park (4) → `cobblemon:habitats/freshwater_pond` at tile [27, 24]
- Johto: Mt. Silver summit (Articuno) → `cobbleverse:legendary/articuno` at tile [28, 52]
- Johto: Lake of Rage lookout → `mega_showdown:observatory` at tile [9, 38]
- Johto: Safari Zone gate → `cobblemon:ruins/old_garden_ruins` at tile [30, 6]
- Johto: Mr. Pokémon's house → `terralith:valley_lodge` at tile [33, 37]
- Johto: Day Care (Route 34) → `cobbleregions:day_care` at tile [38, 26]
- Johto: Moomoo Farm → `terralith:valley_lodge` at tile [24, 16]
- Johto: Moomoo Farm (2) → `cobblemon:habitats/berry_patch` at tile [23, 15]
- Kanto: S.S. Anne → `ccs:ss_anne` at tile [32, 88]
- Kanto: Power Plant → `cobbleverse:legendary/zapdos` at tile [17, 95]
- Kanto: Mt. Ember → `cobbleverse:legendary/moltres` at tile [51, 65]
- Kanto: Indigo Plateau → `cobbleverse:kanto_league` at tile [11, 59]
- Kanto: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [36, 82]
- Kanto: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [34, 81]
- Kanto: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [35, 84]
- Kanto: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [37, 80]
- Kanto: Pokémon Mansion → `cobblemon:ruins/deserted_town_center_ruins` at tile [43, 66]
- Kanto: Pokémon Tower → `cobbleverse:crown_cemetery` at tile [20, 91]
- Kanto: Pokémon Tower (2) → `cobblemon:ruins/temperate_gimmi_tower` at tile [19, 90]
- Kanto: Birth Island (Deoxys) → `cobbleverse:mythical/deoxys` at tile [52, 59]
- Kanto: Bill's Sea Cottage → `terralith:witch_hut` at tile [7, 90]
- Kanto: Day Care (Route 5) → `cobbleregions:day_care` at tile [18, 80]
- Johto: Tohjo Falls shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [33, 58]
- Johto: Route 26 lookout → `mega_showdown:observatory` at tile [30, 59]
- Hoenn: Sky Pillar → `cobbleverse:sky_pillar` at tile [41, 52]
- Hoenn: Desert Ruins Route 111 → `cobbleverse:legendary/regirock` at tile [21, 29]
- Hoenn: Island Cave → `cobbleverse:legendary/regice` at tile [40, 11]
- Hoenn: Ancient Tomb Route 120 → `cobbleverse:legendary/registeel` at tile [18, 35]
- Hoenn: Seafloor Cavern awakening chamber → `cobbleverse:legendary/kyogre` at tile [27, 69]
- Hoenn: Crescent Isle → `cobbleverse:crescent_isle` at tile [45, 69]
- Hoenn: League / Victory Road → `cobbleverse:hoenn_league` at tile [33, 68]
- Hoenn: Desert Ruins surroundings (1) → `cobblemon:ruins/deserted_monument_ruins` at tile [20, 30]
- Hoenn: Desert Ruins surroundings (2) → `cobblemon:ruins/deserted_gimmi_tower` at tile [22, 30]
- Hoenn: Mt. Chimney (Groudon) → `cobbleverse:legendary/groudon` at tile [18, 23]
- Hoenn: Sealed Chamber → `repurposed_structures:temple_ocean` at tile [39, 35]
- Hoenn: Mt. Pyre → `cobbleverse:crown_cemetery` at tile [35, 35]
- Hoenn: Weather Institute → `mega_showdown:observatory` at tile [19, 39]
- Hoenn: Faraway Island (Mew) → `cobbleverse:mythical/mew` at tile [52, 33]
- Hoenn: Meteor Falls (Jirachi) → `cobbleverse:mythical/jirachi` at tile [16, 13]
- Hoenn: Southern Island → `cobbleverse:secret_garden` at tile [50, 50]
- Hoenn: Abandoned Ship → `minecraft:shipwreck` at tile [44, 23]
- Hoenn: Route 103 lookout → `mega_showdown:observatory` at tile [29, 24]
- Hoenn: Route 113 ash ruins → `cobblemon:ruins/toppled_pillars_ruins` at tile [16, 26]
- Hoenn: Route 118 garden → `cobblemon:ruins/old_garden_ruins` at tile [27, 34]
- Hoenn: Route 119 lookout → `mega_showdown:observatory` at tile [25, 38]
- Hoenn: Berry Master's garden → `cobblemon:ruins/old_garden_ruins` at tile [28, 35]
- Hoenn: Lavaridge hot springs → `cobbleregions:hot_spring` at tile [23, 18]
- Hoenn: Lavaridge hot springs (2) → `cobblemon:habitats/thermal_crevices` at tile [22, 17]
- Hoenn: Mossdeep Space Center → `cobbleregions:rocket_gantry` at tile [21, 62]
- Hoenn: Mossdeep Space Center (2) → `mega_showdown:observatory` at tile [20, 61]
- Hoenn: Battle Frontier → `cobblemon:ruins/meteor_battleground_ruins` at tile [43, 58]
- Hoenn: Day Care (Route 117) → `cobbleregions:day_care` at tile [23, 17]
- Hoenn: Magma Hideout (1) → `cobblemon:ruins/hidden_bunker_ruins` at tile [15, 23]
- Hoenn: Team Aqua Hideout → `cobblemon:ruins/hidden_bunker_ruins` at tile [19, 41]
- Hoenn: Safari Zone → `cobblemon:habitats/freshwater_pond` at tile [21, 41]
- Hoenn: Safari Zone (2) → `cobblemon:habitats/berry_patch` at tile [19, 40]
- Hoenn: Safari Zone (3) → `cobblemon:habitats/lush_peat_bog` at tile [23, 40]
- Hoenn: Safari Zone (4) → `minecraft:abandoned_camp_swamp` at tile [18, 40]
- Hoenn: Mirage Tower (1) → `cobblemon:ruins/sunscorched_gimmi_tower` at tile [19, 30]
- Sinnoh: Spear Pillar → `cobbleverse:spear_pillar` at tile [38, 32]
- Sinnoh: Turnback Cave → `legendarymonuments:turnback_cave` at tile [45, 51]
- Sinnoh: Verity Cavern → `legendarymonuments:lake_verity` at tile [58, 11]
- Sinnoh: Valor Cavern → `legendarymonuments:lake_valor` at tile [51, 47]
- Sinnoh: Acuity Cavern → `legendarymonuments:lake_acuity` at tile [9, 24]
- Sinnoh: Fullmoon Island → `cobbleverse:fullmoon_island` at tile [9, 6]
- Sinnoh: Route 224 white rock and Seabreak Path access → `cobbleverse:flower_paradise` at tile [24, 67]
- Sinnoh: Snowpoint Temple → `cobbleverse:snowpoint_temple` at tile [7, 28]
- Sinnoh: Pokémon League → `cobbleverse:sinnoh_league` at tile [36, 58]
- Sinnoh: Valley Windworks → `cobbleverse:wind_plant` at tile [42, 20]
- Sinnoh: Solaceon Ruins → `minecraft:stronghold` at tile [44, 43]
- Sinnoh: Sea Temple (Manaphy) → `cobbleverse:mythical/manaphy` at tile [64, 60]
- Sinnoh: Old Chateau → `minecraft:mansion` at tile [37, 19]
- Sinnoh: Rock Peak Ruins → `cobbleverse:split_decision_temple` at tile [20, 53]
- Sinnoh: Iceberg Ruins → `cobblemon:ruins/frozen_altar_ruins` at tile [25, 30]
- Sinnoh: Ramanas Park → `cobblemon:ruins/old_garden_ruins` at tile [62, 24]
- Sinnoh: Ramanas Park (2) → `cobbleregions:dyna_tree` at tile [60, 24]
- Sinnoh: Newmoon Island → `cobblemon:ruins/old_garden_ruins` at tile [6, 7]
- Sinnoh: Eterna dragon statue → `cobblemon:ruins/fallen_statue_ruins` at tile [30, 29]
- Sinnoh: Celestic shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [30, 31]
- Sinnoh: Great Marsh → `cobblemon:habitats/freshwater_pond` at tile [54, 43]
- Sinnoh: Great Marsh (2) → `cobblemon:habitats/berry_patch` at tile [52, 42]
- Sinnoh: Great Marsh (3) → `cobblemon:habitats/lush_peat_bog` at tile [53, 45]
- Sinnoh: Great Marsh (4) → `minecraft:abandoned_camp_swamp` at tile [55, 41]
- Sinnoh: Hotel Grand Lake garden → `cobblemon:ruins/old_garden_ruins` at tile [51, 48]
- Sinnoh: Hotel Grand Lake garden (2) → `terralith:valley_lodge` at tile [50, 47]
- Sinnoh: Route 218 lookout → `mega_showdown:observatory` at tile [52, 8]
- Sinnoh: Route 222 ruins → `cobblemon:ruins/toppled_pillars_ruins` at tile [52, 53]
- Sinnoh: Route 229 shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [24, 52]
- Sinnoh: Oreburgh Mine → `terralith:underground/mining_outpost` at tile [56, 21]
- Sinnoh: Oreburgh Mine (2) → `repurposed_structures:mineshaft_stone` at tile [55, 21]
- Sinnoh: Battle Frontier → `cobblemon:ruins/meteor_battleground_ruins` at tile [26, 48]
- Sinnoh: Floaroma Meadow → `cobblemon:habitats/pinkflowerbed_clearing` at tile [39, 15]
- Sinnoh: Floaroma Meadow (2) → `cobblemon:habitats/sunflowerbed_clearing` at tile [38, 14]
- Sinnoh: Floaroma Meadow (3) → `cobblemon:habitats/flowerbed_clearing` at tile [38, 16]
- Sinnoh: Fuego Ironworks → `terralith:underground/old_refinery` at tile [45, 20]
- Sinnoh: Lost Tower → `cobbleregions:pokemon_tower` at tile [44, 39]
- Sinnoh: Pokémon Mansion → `repurposed_structures:mansion_oak` at tile [53, 38]
- Sinnoh: Pokémon Mansion (2) → `cobblemon:habitats/flowerbed_clearing` at tile [52, 37]
- Sinnoh: Great Marsh observatory → `mega_showdown:observatory` at tile [61, 42]
- Unova: Floccesy Ranch → `cobblemon:ruins/old_garden_ruins` at tile [45, 17]
- Unova: Relic Castle ruins → `cobblemon:ruins/deserted_town_center_ruins` at tile [46, 39]
- Unova: Relic Castle ruins (2) → `cobblemon:ruins/deserted_monument_ruins` at tile [44, 39]
- Unova: Relic Castle ruins (3) → `cobblemon:ruins/sunscorched_shaded_ruins` at tile [46, 37]
- Unova: Relic Castle ruins (4) → `cobblemon:ruins/deserted_tower_ruins` at tile [46, 41]
- Unova: Dragonspiral Tower → `terralith:mage_tower_summer` at tile [16, 23]
- Unova: Celestial Tower → `cobblemon:ruins/temperate_gimmi_tower` at tile [24, 17]
- Unova: Abundant Shrine → `cobblemon:ruins/ancient_dais_ruins` at tile [34, 57]
- Unova: Abundant Shrine (2) → `cobblemon:habitats/freshwater_pond` at tile [33, 56]
- Unova: Entralink → `mega_showdown:wishing_weald` at tile [29, 40]
- Unova: Strange House → `terralith:witch_hut` at tile [31, 55]
- Unova: P2 Laboratory → `mega_showdown:observatory` at tile [64, 57]
- Unova: Rumination Field → `cobblemon:ruins/toppled_pillars_ruins` at tile [47, 56]
- Unova: Victory Road Trial Chamber → `minecraft:trial_chambers` at tile [15, 50]
- Unova: Twist Mountain mine → `repurposed_structures:mineshaft_icy` at tile [25, 23]
- Unova: N's Castle → `repurposed_structures:mansion_snowy` at tile [10, 52]
- Unova: Dreamyard → `terralith:underground/old_refinery` at tile [47, 66]

## Ruins, cave dressing and other landmarks

Stand-ins from the pack (docs/ruins-and-landmarks-proposal.md). Not banned unless legendary: their random copies still spawn, and one structure may stand in for several sites.

| Region | Site | Structure | Tile | How |
|---|---|---|---|---|
| Johto | Dragon’s Den | `cobblemon:ruins/ancient_dais_ruins` | [16, 47] | cavern floor, roof 19, depth 120 |
| Johto | Mt. Silver | `cobblemon:habitats/thermal_crevices` | [26, 52] | cavern floor, roof 12, depth 151 |
| Johto | Ruins of Alph · chambers | `mega_showdown:archaeological_site` | [30, 31] | cavern floor, roof 15, depth 64 |
| Johto | Ruins of Alph | `minecraft:trail_ruins` | [30, 31] | at its atlas spot |
| Johto | Ruins of Alph (2) | `cobblemon:ruins/stonjourner_henge_ruins` | [28, 31] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (3) | `cobblemon:ruins/sol_henge_ruins` | [30, 29] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (4) | `cobblemon:ruins/luna_henge_ruins` | [30, 33] | cluster within 120 blocks of Ruins of Alph |
| Johto | Ruins of Alph (5) | `cobblemon:ruins/toppled_pillars_ruins` | [32, 31] | cluster within 120 blocks of Ruins of Alph |
| Johto | Sprout Tower | `terralith:mage_tower_autumn` | [23, 31] | beside Violet (anchor ground, depth 1) |
| Johto | Team Rocket Hideout | `cobblemon:ruins/hidden_bunker_ruins` | [21, 34] | beside Mahogany |
| Johto | Embedded Tower | `terralith:mage_tower_winter` | [36, 7] | at its atlas spot, 1 tile(s) from the atlas spot (anchor ground, depth 1) |
| Johto | Safari Zone | `cobblemon:habitats/freshwater_pond` | [29, 7] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [28, 5] | cluster within 160 blocks of Safari Zone |
| Johto | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [30, 9] | cluster within 160 blocks of Safari Zone |
| Johto | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [31, 6] | cluster within 160 blocks of Safari Zone |
| Johto | National Park | `cobblemon:habitats/flowerbed_clearing` | [26, 25] | at its atlas spot |
| Johto | National Park (2) | `cobblemon:habitats/pinkflowerbed_clearing` | [25, 24] | cluster within 80 blocks of National Park |
| Johto | National Park (3) | `cobblemon:habitats/sunflowerbed_clearing` | [25, 26] | cluster within 80 blocks of National Park |
| Johto | National Park (4) | `cobblemon:habitats/freshwater_pond` | [27, 24] | cluster within 80 blocks of National Park |
| Johto | Mt. Silver summit (Articuno) | `cobbleverse:legendary/articuno` | [28, 52] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Lake of Rage lookout | `mega_showdown:observatory` | [9, 38] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Safari Zone gate | `cobblemon:ruins/old_garden_ruins` | [30, 6] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Mr. Pokémon's house | `terralith:valley_lodge` | [33, 37] | beside Cherrygrove |
| Johto | Day Care (Route 34) | `cobbleregions:day_care` | [38, 26] | beside Goldenrod |
| Johto | Moomoo Farm | `terralith:valley_lodge` | [24, 16] | beside Olivine |
| Johto | Moomoo Farm (2) | `cobblemon:habitats/berry_patch` | [23, 15] | cluster within 60 blocks of Moomoo Farm |
| Kanto | Cerulean Cave | `cobblemon:ruins/mossy_oubliette_ruins` | [12, 80] | cavern floor, roof 33, depth 120, sunk 24 |
| Kanto | Seafoam Islands | `cobblemon:habitats/snowy_grotto` | [44, 75] | cavern floor, roof 20, depth 95 |
| Kanto | Safari Zone | `cobblemon:habitats/freshwater_pond` | [36, 82] | at its atlas spot |
| Kanto | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [34, 81] | cluster within 160 blocks of Safari Zone |
| Kanto | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [35, 84] | cluster within 160 blocks of Safari Zone |
| Kanto | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [37, 80] | cluster within 160 blocks of Safari Zone |
| Kanto | Pokémon Mansion | `cobblemon:ruins/deserted_town_center_ruins` | [43, 66] | beside Cinnabar |
| Kanto | Pokémon Tower | `cobbleverse:crown_cemetery` | [20, 91] | beside Lavender |
| Kanto | Pokémon Tower (2) | `cobblemon:ruins/temperate_gimmi_tower` | [19, 90] | cluster within 80 blocks of Pokémon Tower |
| Kanto | Birth Island (Deoxys) | `cobbleverse:mythical/deoxys` | [52, 59] | on an island, 1 tile(s) from the atlas spot |
| Kanto | Bill's Sea Cottage | `terralith:witch_hut` | [7, 90] | at its atlas spot, 1 tile(s) from the atlas spot |
| Kanto | Day Care (Route 5) | `cobbleregions:day_care` | [18, 80] | beside Cerulean |
| Johto | Tohjo Falls shrine | `cobblemon:ruins/ancient_dais_ruins` | [33, 58] | at its atlas spot, 1 tile(s) from the atlas spot |
| Johto | Route 26 lookout | `mega_showdown:observatory` | [30, 59] | at its atlas spot, 1 tile(s) from the atlas spot |
| Kanto | Indigo Plateau | `cobbleverse:kanto_league` | [11, 59] | Indigo Plateau complex: facing S (clockwise_90), west/north of the shared plaza, one pad height |
| Johto | Ilex Forest shrine | `cobbleverse:celebi_shrine` | [42, 25] | levelled pad r=20, blend 24, sunk 1 |
| Johto | Ruins of Alph (5) | `cobblemon:ruins/toppled_pillars_ruins` | [32, 31] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Sprout Tower | `terralith:mage_tower_autumn` | [23, 31] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Embedded Tower | `terralith:mage_tower_winter` | [36, 7] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Mt. Silver summit (Articuno) | `cobbleverse:legendary/articuno` | [28, 52] | levelled pad r=17, blend 24, sunk 2 |
| Johto | Lake of Rage lookout | `mega_showdown:observatory` | [9, 38] | levelled pad r=13, blend 24, sunk 1 |
| Johto | Safari Zone gate | `cobblemon:ruins/old_garden_ruins` | [30, 6] | levelled pad r=17, blend 24, sunk 1 |
| Johto | Mr. Pokémon's house | `terralith:valley_lodge` | [33, 37] | levelled pad r=19, blend 24, sunk 1 |
| Johto | Day Care (Route 34) | `cobbleregions:day_care` | [38, 26] | levelled pad r=18, blend 24, sunk 1 |
| Johto | Moomoo Farm | `terralith:valley_lodge` | [24, 16] | levelled pad r=19, blend 24, sunk 1 |
| Kanto | Power Plant | `cobbleverse:legendary/zapdos` | [17, 95] | levelled pad r=23, blend 24, sunk 1 |
| Kanto | Mt. Ember | `cobbleverse:legendary/moltres` | [51, 65] | levelled pad r=25, blend 24, sunk 1 |
| Kanto | Pokémon Mansion | `cobblemon:ruins/deserted_town_center_ruins` | [43, 66] | levelled pad r=21, blend 24, sunk 1 |
| Kanto | Pokémon Tower | `cobbleverse:crown_cemetery` | [20, 91] | levelled pad r=35, blend 24, sunk 1 |
| Kanto | Birth Island (Deoxys) | `cobbleverse:mythical/deoxys` | [52, 59] | levelled pad r=41, blend 32, sunk 3 |
| Kanto | Bill's Sea Cottage | `terralith:witch_hut` | [7, 90] | levelled pad r=11, blend 24, sunk 1 |
| Kanto | Day Care (Route 5) | `cobbleregions:day_care` | [18, 80] | levelled pad r=18, blend 24, sunk 1 |
| Johto | Tohjo Falls shrine | `cobblemon:ruins/ancient_dais_ruins` | [33, 58] | levelled pad r=17, blend 24, sunk 1 |
| Johto | Route 26 lookout | `mega_showdown:observatory` | [30, 59] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Granite Cave | `mega_showdown:mega_site` | [46, 12] | cavern floor, roof 18, depth 52 |
| Hoenn | Meteor Falls | `mega_showdown:megaroid` | [17, 13] | cavern floor, roof 18, depth 169 |
| Hoenn | Shoal Cave | `cobblemon:habitats/snowy_grotto` | [20, 61] | cavern floor, roof 20, depth 62 |
| Hoenn | Seafloor Cavern | `cobblemon:shipwreck_coves/submerged_shipwreck_cove` | [34, 61] | cavern floor, roof 44, depth 73 |
| Hoenn | New Mauville | `terralith:underground/old_refinery` | [29, 28] | cavern floor, roof 20, depth 53 |
| Hoenn | Desert Ruins surroundings (1) | `cobblemon:ruins/deserted_monument_ruins` | [20, 30] | cluster within 100 blocks of Desert Ruins surroundings |
| Hoenn | Desert Ruins surroundings (2) | `cobblemon:ruins/deserted_gimmi_tower` | [22, 30] | cluster within 100 blocks of Desert Ruins surroundings |
| Hoenn | Mt. Chimney (Groudon) | `cobbleverse:legendary/groudon` | [18, 23] | at its atlas spot (anchor seabed, depth 2, centre True) |
| Hoenn | Mt. Chimney (Groudon) | `(crater lake)` | [18, 23] | round lake r=78, water 34 below the rim, 64-block slopes, 24 deep |
| Hoenn | Sealed Chamber | `repurposed_structures:temple_ocean` | [39, 35] | on open water (1 tiles clear), 1 tile(s) from the atlas spot (anchor seabed, depth 1) |
| Hoenn | Mt. Pyre | `cobbleverse:crown_cemetery` | [35, 35] | at its atlas spot |
| Hoenn | Weather Institute | `mega_showdown:observatory` | [19, 39] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Faraway Island (Mew) | `cobbleverse:mythical/mew` | [52, 33] | on an island |
| Hoenn | Meteor Falls (Jirachi) | `cobbleverse:mythical/jirachi` | [16, 13] | at its atlas spot |
| Hoenn | Southern Island | `cobbleverse:secret_garden` | [50, 50] | on open water (4 tiles clear) (anchor sea, depth 35) |
| Hoenn | Abandoned Ship | `minecraft:shipwreck` | [44, 23] | on open water (1 tiles clear) |
| Hoenn | Route 103 lookout | `mega_showdown:observatory` | [29, 24] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 113 ash ruins | `cobblemon:ruins/toppled_pillars_ruins` | [16, 26] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 118 garden | `cobblemon:ruins/old_garden_ruins` | [27, 34] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Route 119 lookout | `mega_showdown:observatory` | [25, 38] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Berry Master's garden | `cobblemon:ruins/old_garden_ruins` | [28, 35] | at its atlas spot, 1 tile(s) from the atlas spot |
| Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` | [23, 18] | beside Lavaridge |
| Hoenn | Lavaridge hot springs (2) | `cobblemon:habitats/thermal_crevices` | [22, 17] | cluster within 40 blocks of Lavaridge hot springs |
| Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` | [21, 62] | beside Mossdeep |
| Hoenn | Mossdeep Space Center (2) | `mega_showdown:observatory` | [20, 61] | cluster within 60 blocks of Mossdeep Space Center |
| Hoenn | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [43, 58] | on an island, 1 tile(s) from the atlas spot |
| Hoenn | Day Care (Route 117) | `cobbleregions:day_care` | [23, 17] | beside Verdanturf |
| Hoenn | Magma Hideout (1) | `cobblemon:ruins/hidden_bunker_ruins` | [15, 23] | cluster within 200 blocks of Magma Hideout |
| Hoenn | Team Aqua Hideout | `cobblemon:ruins/hidden_bunker_ruins` | [19, 41] | beside Lilycove |
| Hoenn | Safari Zone | `cobblemon:habitats/freshwater_pond` | [21, 41] | beside Lilycove |
| Hoenn | Safari Zone (2) | `cobblemon:habitats/berry_patch` | [19, 40] | cluster within 160 blocks of Safari Zone |
| Hoenn | Safari Zone (3) | `cobblemon:habitats/lush_peat_bog` | [23, 40] | cluster within 160 blocks of Safari Zone |
| Hoenn | Safari Zone (4) | `minecraft:abandoned_camp_swamp` | [19, 42] | cluster within 160 blocks of Safari Zone |
| Hoenn | Mirage Tower (1) | `cobblemon:ruins/sunscorched_gimmi_tower` | [19, 30] | cluster within 160 blocks of Mirage Tower |
| Hoenn | Desert Ruins Route 111 | `cobbleverse:legendary/regirock` | [21, 29] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Island Cave | `cobbleverse:legendary/regice` | [40, 11] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Ancient Tomb Route 120 | `cobbleverse:legendary/registeel` | [18, 35] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | League / Victory Road | `cobbleverse:hoenn_league` | [33, 68] | levelled pad r=82, blend 32, sunk 1 |
| Hoenn | Mt. Pyre | `cobbleverse:crown_cemetery` | [35, 35] | levelled pad r=35, blend 24, sunk 1 |
| Hoenn | Weather Institute | `mega_showdown:observatory` | [19, 39] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Faraway Island (Mew) | `cobbleverse:mythical/mew` | [52, 33] | levelled pad r=29, blend 24, sunk 2 |
| Hoenn | Meteor Falls (Jirachi) | `cobbleverse:mythical/jirachi` | [16, 13] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Route 103 lookout | `mega_showdown:observatory` | [29, 24] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Route 113 ash ruins | `cobblemon:ruins/toppled_pillars_ruins` | [16, 26] | levelled pad r=19, blend 24, sunk 1 |
| Hoenn | Route 118 garden | `cobblemon:ruins/old_garden_ruins` | [27, 34] | levelled pad r=17, blend 24, sunk 1 |
| Hoenn | Route 119 lookout | `mega_showdown:observatory` | [25, 38] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Berry Master's garden | `cobblemon:ruins/old_garden_ruins` | [28, 35] | levelled pad r=17, blend 24, sunk 1 |
| Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` | [23, 18] | levelled pad r=22, blend 24, sunk 3 |
| Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` | [21, 62] | levelled pad r=27, blend 24, sunk 2 |
| Hoenn | Mossdeep Space Center (2) | `mega_showdown:observatory` | [20, 61] | levelled pad r=13, blend 24, sunk 1 |
| Hoenn | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [43, 58] | levelled pad r=26, blend 24, sunk 1 |
| Hoenn | Day Care (Route 117) | `cobbleregions:day_care` | [23, 17] | levelled pad r=18, blend 24, sunk 1 |
| Sinnoh | Solaceon Ruins | `minecraft:stronghold` | [44, 43] | replaces the Solaceon Ruins cavern (anchor buried, depth 6, without ['minecraft:shpr']) |
| Sinnoh | Stark Mountain | `legendarymonuments:stark_mountain` | [13, 51] | cavern floor, roof 14, depth 243, sunk 4 |
| Sinnoh | Iron Island | `cobblemon:ruins/hidden_bunker_ruins` | [30, 13] | cavern floor, roof 23, depth 98 |
| Sinnoh | Grand Underground · southeast sector | `cobblemon:habitats/lush_cenote` | [59, 44] | cavern floor, roof 25, depth 111 |
| Sinnoh | Grand Underground · northeast sector | `cobblemon:habitats/thermal_crevices` | [22, 48] | cavern floor, roof 12, depth 102 |
| Sinnoh | Grand Underground · northern sector | `cobblemon:habitats/snowy_grotto` | [15, 25] | cavern floor, roof 20, depth 120 |
| Sinnoh | Sea Temple (Manaphy) | `cobbleverse:mythical/manaphy` | [64, 60] | on open water (5 tiles clear), 15 tile(s) from the atlas spot |
| Sinnoh | Old Chateau | `minecraft:mansion` | [37, 19] | at its atlas spot |
| Sinnoh | Rock Peak Ruins | `cobbleverse:split_decision_temple` | [20, 53] | at its atlas spot |
| Sinnoh | Iceberg Ruins | `cobblemon:ruins/frozen_altar_ruins` | [25, 30] | at its atlas spot |
| Sinnoh | Ramanas Park | `cobblemon:ruins/old_garden_ruins` | [62, 24] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Ramanas Park (2) | `cobbleregions:dyna_tree` | [60, 24] | cluster within 120 blocks of Ramanas Park |
| Sinnoh | Newmoon Island | `cobblemon:ruins/old_garden_ruins` | [6, 7] | on an island, 8 tile(s) from the atlas spot |
| Sinnoh | Eterna dragon statue | `cobblemon:ruins/fallen_statue_ruins` | [30, 29] | beside Eterna |
| Sinnoh | Celestic shrine | `cobblemon:ruins/ancient_dais_ruins` | [30, 31] | beside Celestic |
| Sinnoh | Great Marsh | `cobblemon:habitats/freshwater_pond` | [54, 43] | at its atlas spot |
| Sinnoh | Great Marsh (2) | `cobblemon:habitats/berry_patch` | [52, 42] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Great Marsh (3) | `cobblemon:habitats/lush_peat_bog` | [53, 45] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Great Marsh (4) | `minecraft:abandoned_camp_swamp` | [55, 41] | cluster within 160 blocks of Great Marsh |
| Sinnoh | Hotel Grand Lake garden | `cobblemon:ruins/old_garden_ruins` | [51, 48] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Hotel Grand Lake garden (2) | `terralith:valley_lodge` | [50, 47] | cluster within 60 blocks of Hotel Grand Lake garden |
| Sinnoh | Route 218 lookout | `mega_showdown:observatory` | [52, 8] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Route 222 ruins | `cobblemon:ruins/toppled_pillars_ruins` | [52, 53] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Route 229 shrine | `cobblemon:ruins/ancient_dais_ruins` | [24, 52] | at its atlas spot, 1 tile(s) from the atlas spot |
| Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` | [56, 21] | beside Oreburgh (anchor ground, depth 1) |
| Sinnoh | Oreburgh Mine (2) | `repurposed_structures:mineshaft_stone` | [55, 20] | cluster within 60 blocks of Oreburgh Mine (anchor buried, depth 8) |
| Sinnoh | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [26, 48] | beside Fight Area |
| Sinnoh | Floaroma Meadow | `cobblemon:habitats/pinkflowerbed_clearing` | [39, 15] | beside Floaroma |
| Sinnoh | Floaroma Meadow (2) | `cobblemon:habitats/sunflowerbed_clearing` | [38, 14] | cluster within 60 blocks of Floaroma Meadow |
| Sinnoh | Floaroma Meadow (3) | `cobblemon:habitats/flowerbed_clearing` | [38, 16] | cluster within 60 blocks of Floaroma Meadow |
| Sinnoh | Fuego Ironworks | `terralith:underground/old_refinery` | [45, 20] | beside Floaroma (anchor ground, depth 1) |
| Sinnoh | Lost Tower | `cobbleregions:pokemon_tower` | [44, 39] | beside Hearthome |
| Sinnoh | Pokémon Mansion | `repurposed_structures:mansion_oak` | [53, 38] | at its atlas spot |
| Sinnoh | Pokémon Mansion (2) | `cobblemon:habitats/flowerbed_clearing` | [52, 37] | cluster within 100 blocks of Pokémon Mansion |
| Sinnoh | Great Marsh observatory | `mega_showdown:observatory` | [61, 42] | beside Pastoria |
| Sinnoh | Spear Pillar | `cobbleverse:spear_pillar` | [38, 32] | levelled pad r=92, blend 32, sunk 1 |
| Sinnoh | Snowpoint Temple | `cobbleverse:snowpoint_temple` | [7, 28] | levelled pad r=29, blend 24, sunk 2 |
| Sinnoh | Pokémon League | `cobbleverse:sinnoh_league` | [36, 58] | levelled pad r=52, blend 32, sunk 1 |
| Sinnoh | Valley Windworks | `cobbleverse:wind_plant` | [42, 20] | levelled pad r=40, blend 24, sunk 2 |
| Sinnoh | Sea Temple (Manaphy) | `cobbleverse:mythical/manaphy` | [64, 60] | levelled pad r=16, blend 24, sunk 2 |
| Sinnoh | Old Chateau | `minecraft:mansion` | [37, 19] | levelled pad r=53, blend 32, sunk 1 |
| Sinnoh | Rock Peak Ruins | `cobbleverse:split_decision_temple` | [20, 53] | levelled pad r=32, blend 24, sunk 2 |
| Sinnoh | Iceberg Ruins | `cobblemon:ruins/frozen_altar_ruins` | [25, 30] | levelled pad r=20, blend 24, sunk 1 |
| Sinnoh | Ramanas Park | `cobblemon:ruins/old_garden_ruins` | [62, 24] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Ramanas Park (2) | `cobbleregions:dyna_tree` | [60, 24] | levelled pad r=37, blend 24, sunk 1 |
| Sinnoh | Newmoon Island | `cobblemon:ruins/old_garden_ruins` | [6, 7] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Eterna dragon statue | `cobblemon:ruins/fallen_statue_ruins` | [30, 29] | levelled pad r=14, blend 24, sunk 11 |
| Sinnoh | Celestic shrine | `cobblemon:ruins/ancient_dais_ruins` | [30, 31] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Hotel Grand Lake garden | `cobblemon:ruins/old_garden_ruins` | [51, 48] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Hotel Grand Lake garden (2) | `terralith:valley_lodge` | [50, 47] | levelled pad r=19, blend 24, sunk 1 |
| Sinnoh | Route 218 lookout | `mega_showdown:observatory` | [52, 8] | levelled pad r=13, blend 24, sunk 1 |
| Sinnoh | Route 222 ruins | `cobblemon:ruins/toppled_pillars_ruins` | [52, 53] | levelled pad r=19, blend 24, sunk 1 |
| Sinnoh | Route 229 shrine | `cobblemon:ruins/ancient_dais_ruins` | [24, 52] | levelled pad r=17, blend 24, sunk 1 |
| Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` | [56, 21] | levelled pad r=10, blend 24, sunk 1 |
| Sinnoh | Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | [26, 48] | levelled pad r=26, blend 24, sunk 1 |
| Sinnoh | Fuego Ironworks | `terralith:underground/old_refinery` | [45, 20] | levelled pad r=15, blend 24, sunk 2 |
| Sinnoh | Lost Tower | `cobbleregions:pokemon_tower` | [44, 39] | levelled pad r=18, blend 24, sunk 1 |
| Sinnoh | Pokémon Mansion | `repurposed_structures:mansion_oak` | [53, 38] | levelled pad r=47, blend 32, sunk 1 |
| Sinnoh | Great Marsh observatory | `mega_showdown:observatory` | [61, 42] | levelled pad r=13, blend 24, sunk 1 |
| Unova | Mistralton Cave | `cobblemon:ruins/unstable_cave_ruins` | [32, 24] | cavern floor, roof 18, depth 67 |
| Unova | Giant Chasm | `cobbleverse:crown_spire` | [19, 60] | cavern floor, roof 42, depth 76 |
| Unova | Clay Tunnel | `cobblemon:ruins/deserted_monument_ruins` | [31, 26] | cavern floor, roof 12, depth 87 |
| Unova | Relic Castle | `repurposed_structures:mansion_desert` | [45, 37] | cavern floor, roof 36, depth 69 |
| Unova | Floccesy Ranch | `cobblemon:ruins/old_garden_ruins` | [45, 17] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Relic Castle ruins | `cobblemon:ruins/deserted_town_center_ruins` | [46, 39] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Relic Castle ruins (2) | `cobblemon:ruins/deserted_monument_ruins` | [44, 39] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Relic Castle ruins (3) | `cobblemon:ruins/sunscorched_shaded_ruins` | [46, 37] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Relic Castle ruins (4) | `cobblemon:ruins/deserted_tower_ruins` | [46, 41] | cluster within 120 blocks of Relic Castle ruins |
| Unova | Dragonspiral Tower | `terralith:mage_tower_summer` | [16, 23] | at its atlas spot (anchor ground, depth 1) |
| Unova | Celestial Tower | `cobblemon:ruins/temperate_gimmi_tower` | [24, 17] | at its atlas spot |
| Unova | Abundant Shrine | `cobblemon:ruins/ancient_dais_ruins` | [34, 57] | at its atlas spot |
| Unova | Abundant Shrine (2) | `cobblemon:habitats/freshwater_pond` | [33, 56] | cluster within 40 blocks of Abundant Shrine |
| Unova | Entralink | `mega_showdown:wishing_weald` | [29, 40] | at its atlas spot |
| Unova | Strange House | `terralith:witch_hut` | [31, 55] | at its atlas spot |
| Unova | P2 Laboratory | `mega_showdown:observatory` | [64, 57] | on an island, 4 tile(s) from the atlas spot |
| Unova | Rumination Field | `cobblemon:ruins/toppled_pillars_ruins` | [47, 56] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Victory Road Trial Chamber | `minecraft:trial_chambers` | [15, 50] | at its atlas spot (anchor buried, depth 10) |
| Unova | Twist Mountain mine | `repurposed_structures:mineshaft_icy` | [25, 23] | at its atlas spot, 1 tile(s) from the atlas spot (anchor buried, depth 8) |
| Unova | N's Castle | `repurposed_structures:mansion_snowy` | [10, 52] | at its atlas spot, 1 tile(s) from the atlas spot |
| Unova | Dreamyard | `terralith:underground/old_refinery` | [47, 66] | at its atlas spot (anchor ground, depth 1) |
| Unova | Floccesy Ranch | `cobblemon:ruins/old_garden_ruins` | [45, 17] | levelled pad r=17, blend 24, sunk 1 |
| Unova | Relic Castle ruins | `cobblemon:ruins/deserted_town_center_ruins` | [46, 39] | levelled pad r=21, blend 24, sunk 1 |
| Unova | Relic Castle ruins (3) | `cobblemon:ruins/sunscorched_shaded_ruins` | [46, 37] | levelled pad r=18, blend 24, sunk 1 |
| Unova | Dragonspiral Tower | `terralith:mage_tower_summer` | [16, 23] | levelled pad r=19, blend 24, sunk 1 |
| Unova | Abundant Shrine | `cobblemon:ruins/ancient_dais_ruins` | [34, 57] | levelled pad r=17, blend 24, sunk 1 |
| Unova | Entralink | `mega_showdown:wishing_weald` | [29, 40] | levelled pad r=22, blend 24, sunk 1 |
| Unova | Strange House | `terralith:witch_hut` | [31, 55] | levelled pad r=11, blend 24, sunk 1 |
| Unova | P2 Laboratory | `mega_showdown:observatory` | [64, 57] | levelled pad r=13, blend 24, sunk 1 |
| Unova | Rumination Field | `cobblemon:ruins/toppled_pillars_ruins` | [47, 56] | levelled pad r=19, blend 24, sunk 1 |
| Unova | N's Castle | `repurposed_structures:mansion_snowy` | [10, 52] | levelled pad r=47, blend 32, sunk 1 |
| Unova | Dreamyard | `terralith:underground/old_refinery` | [47, 66] | levelled pad r=15, blend 24, sunk 2 |

Random copies of these are banned (structures.legendaryPatterns). Anything not placed (other legendaries, Unova sites, Mew, Jirachi, Deoxys, Manaphy, Darkrai…) still spawns normally where the pack puts it.

## Ground heights (lowlands lowered, mountains kept)

Approximate ground Y (the middle of each tile elevation level) of land below the mountain bands (old level < 6), old → new.

| Landmass | Tiles | p25 | Median | p75 | p90 |
|---|---|---|---|---|---|
| Kanto + Johto | 2222 | 79 → 70 | 91 → 70 | 107 → 91 | 127 → 127 |
| Hoenn | 686 | 70 → 64 | 79 → 70 | 107 → 91 | 127 → 107 |
| Sinnoh | 1827 | 79 → 70 | 91 → 70 | 91 → 79 | 107 → 107 |
| Unova | 2787 | 79 → 70 | 91 → 70 | 91 → 79 | 107 → 107 |

## Biome smoothing (SMOOTHING)

### Kanto + Johto

Patches 226 → 94, median 5.0 → 16.0 tiles, largest 305 → 217, under the minimum patch 192 → 41.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `terralith:forested_highlands` | 568 | 14 | 544 | 6 |  |
| `minecraft:forest` | 338 | 23 | 432 | 6 |  |
| `terralith:rocky_mountains` | 264 | 8 | 243 | 6 |  |
| `minecraft:birch_forest` | 179 | 21 | 108 | 2 |  |
| `minecraft:meadow` | 110 | 12 | 72 | 4 |  |
| `minecraft:plains` | 108 | 9 | 164 | 2 |  |
| `terralith:shrubland` | 90 | 6 | 97 | 2 |  |
| `terralith:valley_clearing` | 73 | 8 | 30 | 3 | shrank by more than half |
| `minecraft:sunflower_plains` | 71 | 16 | 44 | 1 |  |
| `terralith:blooming_valley` | 53 | 4 | 27 | 1 |  |
| `minecraft:flower_forest` | 52 | 12 | 28 | 2 |  |
| `minecraft:old_growth_birch_forest` | 44 | 5 | 50 | 1 |  |
| `terralith:steppe` | 40 | 5 | 54 | 1 |  |
| `minecraft:snowy_slopes` | 40 | 5 | 45 | 5 |  |
| `minecraft:cherry_grove` | 36 | 3 | 42 | 2 |  |
| `minecraft:windswept_hills` | 31 | 2 | 25 | 1 |  |
| `minecraft:jagged_peaks` | 30 | 2 | 30 | 2 |  |
| `minecraft:grove` | 28 | 6 | 35 | 5 |  |
| `terralith:alpine_grove` | 27 | 2 | 20 | 2 |  |
| `terralith:lush_valley` | 25 | 4 | 16 | 1 |  |
| `terralith:cold_shrubland` | 22 | 2 | 31 | 3 |  |
| `minecraft:ice_spikes` | 21 | 1 | 21 | 1 |  |
| `terralith:lavender_forest` | 21 | 6 | 16 | 4 |  |
| `minecraft:pale_garden` | 21 | 1 | 23 | 1 |  |
| `minecraft:mushroom_fields` | 20 | 1 | 20 | 1 |  |
| `minecraft:dark_forest` | 20 | 5 | 26 | 1 |  |
| `terralith:volcanic_peaks` | 19 | 2 | 19 | 2 |  |
| `minecraft:savanna` | 19 | 3 | 16 | 2 |  |
| `minecraft:stony_peaks` | 18 | 3 | 19 | 1 |  |
| `terralith:sakura_grove` | 15 | 4 | 16 | 1 |  |
| `terralith:alpine_highlands` | 12 | 2 | 16 | 1 |  |
| `terralith:bryce_canyon` | 11 | 1 | 16 | 1 |  |
| `minecraft:swamp` | 11 | 5 | 16 | 1 |  |
| `minecraft:old_growth_spruce_taiga` | 10 | 2 | 16 | 1 |  |
| `minecraft:windswept_forest` | 10 | 5 | 16 | 4 |  |
| `terralith:blooming_plateau` | 10 | 1 | 16 | 1 |  |
| `terralith:white_cliffs` | 9 | 1 | 16 | 1 |  |
| `terralith:yosemite_cliffs` | 8 | 1 | 16 | 1 |  |
| `terralith:sakura_valley` | 8 | 1 | 24 | 1 |  |
| `terralith:brushland` | 8 | 1 | 31 | 1 |  |
| `minecraft:taiga` | 7 | 2 | 7 | 1 |  |
| `terralith:lavender_valley` | 6 | 1 | 6 | 1 |  |
| `terralith:orchid_swamp` | 5 | 2 | 5 | 2 |  |
| `minecraft:snowy_taiga` | 5 | 2 | 5 | 1 |  |
| `minecraft:desert` | 3 | 1 | 7 | 1 |  |
| `minecraft:windswept_gravelly_hills` | 2 | 1 | 2 | 1 |  |
| `minecraft:dappled_forest` | 1 | 1 | 1 | 1 |  |
| `terralith:yosemite_lowlands` | 1 | 1 | 1 | 1 |  |

### Hoenn

Patches 108 → 73, median 3.0 → 5 tiles, largest 31 → 43, under the minimum patch 100 → 60.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 79 | 13 | 49 | 3 |  |
| `minecraft:jungle` | 49 | 13 | 25 | 2 |  |
| `terralith:forested_highlands` | 44 | 7 | 24 | 6 |  |
| `terralith:ashen_savanna` | 34 | 2 | 34 | 2 |  |
| `terralith:mirage_isles` | 33 | 2 | 34 | 2 |  |
| `terralith:cloud_forest` | 29 | 5 | 21 | 2 |  |
| `minecraft:dark_forest` | 27 | 1 | 27 | 1 |  |
| `terralith:rocky_jungle` | 19 | 4 | 17 | 3 |  |
| `terralith:amethyst_rainforest` | 18 | 2 | 16 | 1 |  |
| `minecraft:desert` | 17 | 1 | 16 | 2 |  |
| `terralith:volcanic_crater` | 16 | 1 | 16 | 1 |  |
| `terralith:lush_valley` | 16 | 2 | 17 | 2 |  |
| `terralith:volcanic_peaks` | 14 | 3 | 14 | 3 |  |
| `terralith:hot_shrubland` | 13 | 2 | 16 | 3 |  |
| `minecraft:flower_forest` | 12 | 4 | 8 | 1 |  |
| `terralith:lush_desert` | 12 | 2 | 16 | 2 |  |
| `minecraft:savanna_plateau` | 11 | 2 | 17 | 1 |  |
| `minecraft:birch_forest` | 11 | 3 | 17 | 2 |  |
| `minecraft:savanna` | 10 | 2 | 27 | 3 |  |
| `terralith:savanna_slopes` | 10 | 5 | 16 | 4 |  |
| `minecraft:meadow` | 10 | 1 | 16 | 3 |  |
| `minecraft:bamboo_jungle` | 10 | 4 | 16 | 3 |  |
| `minecraft:mangrove_swamp` | 9 | 1 | 16 | 1 |  |
| `minecraft:stony_peaks` | 9 | 1 | 13 | 2 |  |
| `minecraft:windswept_savanna` | 9 | 3 | 18 | 4 |  |
| `minecraft:sparse_jungle` | 9 | 5 | 16 | 1 |  |
| `terralith:desert_canyon` | 8 | 3 | 16 | 1 |  |
| `terralith:caldera` | 8 | 3 | 8 | 3 |  |
| `terralith:shrubland` | 6 | 3 | 6 | 3 |  |
| `minecraft:windswept_hills` | 5 | 1 | 5 | 1 |  |
| `terralith:rocky_mountains` | 4 | 2 | 4 | 2 |  |
| `terralith:blooming_valley` | 4 | 2 | 4 | 1 |  |
| `minecraft:sunflower_plains` | 3 | 2 | 3 | 1 |  |
| `terralith:orchid_swamp` | 1 | 1 | 1 | 1 |  |

### Sinnoh

Patches 213 → 91, median 4 → 16 tiles, largest 139 → 172, under the minimum patch 175 → 40.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 195 | 17 | 185 | 6 |  |
| `minecraft:taiga` | 159 | 12 | 178 | 7 |  |
| `minecraft:swamp` | 147 | 2 | 173 | 2 |  |
| `terralith:valley_clearing` | 125 | 6 | 106 | 4 |  |
| `minecraft:birch_forest` | 91 | 8 | 63 | 2 |  |
| `terralith:steppe` | 91 | 8 | 101 | 3 |  |
| `minecraft:old_growth_birch_forest` | 77 | 9 | 40 | 2 |  |
| `terralith:rocky_mountains` | 76 | 10 | 119 | 2 |  |
| `minecraft:old_growth_pine_taiga` | 70 | 7 | 68 | 3 |  |
| `terralith:birch_taiga` | 67 | 11 | 60 | 3 |  |
| `minecraft:snowy_taiga` | 67 | 9 | 34 | 1 |  |
| `terralith:forested_highlands` | 56 | 18 | 29 | 5 |  |
| `minecraft:old_growth_spruce_taiga` | 54 | 3 | 43 | 1 |  |
| `minecraft:meadow` | 52 | 5 | 44 | 1 |  |
| `minecraft:snowy_plains` | 51 | 9 | 26 | 2 |  |
| `terralith:shrubland` | 36 | 1 | 42 | 1 |  |
| `minecraft:plains` | 29 | 1 | 37 | 1 |  |
| `minecraft:snowy_slopes` | 28 | 6 | 17 | 1 |  |
| `terralith:cold_shrubland` | 28 | 3 | 26 | 2 |  |
| `minecraft:stony_peaks` | 28 | 3 | 16 | 2 |  |
| `minecraft:frozen_peaks` | 25 | 6 | 27 | 1 |  |
| `terralith:glacial_chasm` | 22 | 1 | 35 | 1 |  |
| `minecraft:windswept_gravelly_hills` | 22 | 2 | 16 | 2 |  |
| `terralith:shield` | 22 | 3 | 23 | 2 |  |
| `terralith:snowy_cherry_grove` | 19 | 1 | 17 | 1 |  |
| `terralith:snowy_badlands` | 19 | 1 | 29 | 1 |  |
| `terralith:wintry_lowlands` | 19 | 2 | 44 | 1 |  |
| `minecraft:dark_forest` | 18 | 1 | 31 | 2 |  |
| `terralith:orchid_swamp` | 17 | 3 | 16 | 1 |  |
| `minecraft:flower_forest` | 17 | 4 | 17 | 1 |  |
| `terralith:snowy_shield` | 16 | 1 | 16 | 2 |  |
| `terralith:wintry_forest` | 16 | 7 | 16 | 1 |  |
| `minecraft:pale_garden` | 16 | 1 | 21 | 1 |  |
| `minecraft:jagged_peaks` | 15 | 2 | 16 | 1 |  |
| `terralith:volcanic_peaks` | 14 | 1 | 14 | 1 |  |
| `minecraft:sparse_jungle` | 14 | 5 | 16 | 2 |  |
| `terralith:moonlight_valley` | 14 | 1 | 17 | 2 |  |
| `terralith:siberian_taiga` | 13 | 1 | 17 | 1 |  |
| `terralith:red_oasis` | 12 | 1 | 23 | 1 |  |
| `terralith:siberian_grove` | 11 | 3 | 16 | 1 |  |
| `terralith:temperate_highlands` | 11 | 2 | 16 | 1 |  |
| `terralith:lush_valley` | 11 | 5 | 18 | 3 |  |
| `terralith:moonlight_grove` | 11 | 1 | 17 | 2 |  |
| `terralith:ice_marsh` | 9 | 1 | 16 | 1 |  |
| `terralith:ashen_savanna` | 7 | 1 | 7 | 1 |  |
| `minecraft:beach` | 7 | 3 | 16 | 2 |  |
| `minecraft:ice_spikes` | 3 | 1 | 3 | 1 |  |
| `minecraft:jungle` | 3 | 2 | 3 | 1 |  |
| `minecraft:sunflower_plains` | 2 | 1 | 2 | 1 |  |
| `terralith:alpine_highlands` | 2 | 1 | 2 | 1 |  |

### Unova

Patches 180 → 92, median 8.0 → 24.0 tiles, largest 146 → 214, under the minimum patch 120 → 28.

| Biome | Tiles before | Patches before | Tiles after | Patches after | Flag |
|---|---|---|---|---|---|
| `minecraft:forest` | 555 | 32 | 590 | 11 |  |
| `minecraft:birch_forest` | 274 | 16 | 250 | 4 |  |
| `minecraft:old_growth_birch_forest` | 243 | 12 | 128 | 4 |  |
| `terralith:valley_clearing` | 182 | 9 | 145 | 5 |  |
| `minecraft:meadow` | 173 | 10 | 212 | 7 |  |
| `minecraft:taiga` | 158 | 8 | 180 | 5 |  |
| `minecraft:flower_forest` | 147 | 9 | 122 | 2 |  |
| `minecraft:plains` | 141 | 7 | 153 | 4 |  |
| `terralith:steppe` | 117 | 3 | 120 | 4 |  |
| `terralith:forested_highlands` | 84 | 3 | 155 | 3 |  |
| `minecraft:old_growth_spruce_taiga` | 78 | 7 | 49 | 2 |  |
| `terralith:birch_taiga` | 66 | 8 | 39 | 3 |  |
| `terralith:shrubland` | 58 | 4 | 52 | 2 |  |
| `minecraft:old_growth_pine_taiga` | 56 | 2 | 58 | 1 |  |
| `terralith:lush_valley` | 47 | 5 | 24 | 1 |  |
| `terralith:rocky_mountains` | 46 | 3 | 38 | 5 |  |
| `terralith:cold_shrubland` | 42 | 3 | 39 | 1 |  |
| `minecraft:dark_forest` | 25 | 2 | 41 | 2 |  |
| `minecraft:swamp` | 25 | 3 | 23 | 1 |  |
| `minecraft:badlands` | 24 | 1 | 60 | 2 |  |
| `minecraft:desert` | 24 | 2 | 16 | 1 |  |
| `terralith:lavender_forest` | 23 | 3 | 18 | 1 |  |
| `terralith:volcanic_peaks` | 18 | 1 | 18 | 1 |  |
| `terralith:ancient_sands` | 18 | 2 | 17 | 2 |  |
| `minecraft:windswept_hills` | 18 | 4 | 38 | 4 |  |
| `terralith:brushland` | 17 | 4 | 16 | 1 |  |
| `terralith:amethyst_canyon` | 17 | 1 | 19 | 1 |  |
| `terralith:ice_marsh` | 15 | 1 | 17 | 1 |  |
| `terralith:arid_highlands` | 12 | 3 | 25 | 1 |  |
| `minecraft:dappled_forest` | 11 | 1 | 17 | 1 |  |
| `terralith:desert_oasis` | 10 | 1 | 16 | 1 |  |
| `minecraft:eroded_badlands` | 10 | 1 | 16 | 1 |  |
| `minecraft:wooded_badlands` | 10 | 1 | 19 | 1 |  |
| `terralith:sandstone_valley` | 9 | 1 | 23 | 1 |  |
| `minecraft:sunflower_plains` | 4 | 3 | 4 | 1 |  |
| `minecraft:snowy_plains` | 4 | 2 | 4 | 2 |  |
| `minecraft:beach` | 2 | 2 | 2 | 2 |  |

## Biome substitutions (COBBLEVERSE replaces these Terralith biomes)

- `terralith:basalt_cliffs` → `terralith:volcanic_peaks` (1 tiles)
- `terralith:fractured_savanna` → `terralith:savanna_slopes` (1 tiles)
- `terralith:haze_mountain` → `terralith:alpine_highlands` (1 tiles)
- `terralith:jungle_mountains` → `terralith:rocky_jungle` (1 tiles)
- `terralith:yellowstone` → `terralith:volcanic_crater` (1 tiles)

## Not converted

- Cave biomes (ice, sulfur, dripstone…) from the atlas underground layer: Cobble Regions leaves cave biomes natural.
- Skylands layer: Cobble Regions scatters its own sky islands; COBBLEVERSE replaces the Terralith skylands biomes anyway.
- Caverns have no connecting tunnel unless a tunnel route runs into them; reach them by digging until entrances are added.
- Non-structure landmarks (Safari Zones, forests, deserts) are biome areas only.

## Warnings

- none

## Notes

- Johto: route 40–41 (water) → 40–41 (water) (ROUTE_FIXES).
- Kanto: route 24–25 (land) → 24–25 (bridge) (ROUTE_FIXES).
- Kanto: route 12–15 (bridge) → 12–15 (bridge) (ROUTE_FIXES).
- Kanto: coast fix 'Vermilion harbour bay': 69 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Kanto: coast fix 'Route 17 coast': 68 atlas cells turned to land (ATLAS_COAST_FIXES).
- Hoenn: route 104 (land) → 104 (land) (ROUTE_FIXES).
- Hoenn: route 114–115 (land) → 114–115 (land) (ROUTE_FIXES).
- Hoenn: route 118 (bridge) → 118 (land) (ROUTE_FIXES).
- Hoenn: route 123 (land) → 123 (land) (ROUTE_FIXES).
- Hoenn: coast fix 'Dewford island trimmed': 57 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Hoenn: coast fix 'Route 118 water': 39 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Hoenn: coast fix 'Route 103 water': 18 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Sinnoh: route 201 (land) → 201 (land) (ROUTE_FIXES).
- Sinnoh: route 218 (bridge) → 218 (land) (ROUTE_FIXES).
- Sinnoh: route 219–221 (water) → 219–220 (water), 221 (land) (ROUTE_FIXES).
- Sinnoh: coast fix 'Canalave west coast': 36 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Sinnoh: coast fix 'Sunyshore seafront': 37 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Sinnoh: coast fix 'Route 218 strait': 53 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Sinnoh: coast fix 'Route 219-220 sea south of Sandgem': 44 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Sinnoh: coast fix 'Route 230 sea': 28 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Castelia south shore': 177 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Driftveil bay': 47 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Virbank waterfront': 4 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Unova: coast fix 'Route 21 sea and Undella Bay': 130 atlas cells turned to sea (ATLAS_COAST_FIXES).
- Kanto + Johto: narrow (1-2 tile) water line of 9 atlas tiles (atlas rows 7-10, cols 103-108) converted to a river.
- Kanto + Johto: narrow (1-2 tile) water line of 13 atlas tiles (atlas rows 12-23, cols 119-120) converted to a river.
- Kanto + Johto: narrow (1-2 tile) water line of 9 atlas tiles (atlas rows 33-36, cols 101-106) converted to a river.
- Kanto + Johto: 3 thin water strips turned into river lines.
- Kanto + Johto: 11 inland beach tiles took their neighbouring biome.
- Kanto + Johto: smoothed 9 single-tile biome specks.
- Kanto + Johto: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (25 tiles added, 51 removed).
- Johto: land extension Lake of Rage north woods: 10 tiles raised to meet it.
- Johto: land extension Lake of Rage north woods: 57 tiles of minecraft:forest added (LAND_EXTENSIONS).
- Kanto: land extension Seafoam Islands west: 5 tiles raised to meet it.
- Kanto: land extension Seafoam Islands west: 7 tiles of minecraft:ice_spikes added (LAND_EXTENSIONS).
- Kanto: land extension Seafoam Islands east: 0 tiles raised to meet it.
- Kanto: land extension Seafoam Islands east: 15 tiles of minecraft:ice_spikes added (LAND_EXTENSIONS).
- Kanto: land extension Mushroom isle: 0 tiles raised to meet it.
- Kanto: land extension Mushroom isle: 20 tiles of minecraft:mushroom_fields added (LAND_EXTENSIONS).
- Johto: Goldenrod uses the city build goldenrod instead of its village.
- Johto: the Union Cave stretch of route 32–33 is a cave route (ROUTE_CAVES).
- Johto: tunnel '32–33 / Union Cave' mostly runs under low ground (0/7 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Johto: Route 29 bent through lower ground (up to 55 blocks, VALLEY_SEEK).
- Johto: Route 34 / Ilex bent through lower ground (up to 71 blocks, VALLEY_SEEK).
- Johto: Route 35–37 bent through lower ground (up to 54 blocks, VALLEY_SEEK).
- Johto: Route 45–46 bent through lower ground (up to 111 blocks, VALLEY_SEEK).
- Johto: Route 27 / Kanto bent through lower ground (up to 76 blocks, VALLEY_SEEK).
- Johto: Route 27 / Kanto crosses 4 tiles of open sea; no road there.
- Johto: Route 28 / Mt. Silver bent through lower ground (up to 126 blocks, VALLEY_SEEK).
- Johto: Whirl Islands inner chamber (cobbleverse:whirl_island) placed on open water (a sea structure, 2 tiles from the nearest sea route), 6 tile(s) from its atlas spot.
- Johto: Mt. Silver cavern deepened from 120 to 151 blocks for its 12-block roof.
- Kanto: Pallet grows by 3 tiles for its story building (TOWN_GROWTH).
- Kanto: Celadon uses the city build celadon instead of its village.
- Kanto: Saffron uses the city build saffron instead of its village.
- Kanto: Cinnabar grows by 3 tiles for its story building (TOWN_GROWTH).
- Kanto: the Mt. Moon stretch of route 3–4 is a cave route (ROUTE_CAVES).
- Kanto: the Victory Road stretch of route 22–23 is a cave route (ROUTE_CAVES).
- Kanto: tunnel 'Diglett’s Cave' mostly runs under low ground (0/25 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Kanto: Route 1 bent through lower ground (up to 40 blocks, VALLEY_SEEK).
- Kanto: Route 3–4 bent through lower ground (up to 143 blocks, VALLEY_SEEK).
- Kanto: Route 3–4 (2) bent through lower ground (up to 46 blocks, VALLEY_SEEK).
- Kanto: Route 7–8 bent through lower ground (up to 63 blocks, VALLEY_SEEK).
- Kanto: Route 9 bent through lower ground (up to 98 blocks, VALLEY_SEEK).
- Kanto: Route 22–23 bent through lower ground (up to 120 blocks, VALLEY_SEEK).
- Kanto: Route 26–27 / Johto bent through lower ground (up to 50 blocks, VALLEY_SEEK).
- Kanto: Route 26–27 / Johto crosses 4 tiles of open sea; no road there.
- Kanto: Route 26–27 / Johto crosses 2 tiles of open sea; no road there.
- Kanto: raised a small island for Mt. Ember.
- Kanto: Victory Road legendary chamber (cobbleverse:legendary/moltres) moved to Mt. Ember (LEGENDARY_MOVES).
- Kanto: Indigo Plateau moved 1 tile(s) off a town/road/water tile.
- Kanto: Seafoam Islands cavern deepened from 80 to 95 blocks for its 20-block roof.
- Kanto: raised a small island for Birth Island (Deoxys).
- Indigo Plateau: both leagues face S toward the end of 22–23 / Victory Road, on one levelled plateau with a shared plaza.
- Johto: 32–33 / Union Cave: end tile left the Slowpoke Well cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Mt. Mortar cavern, so the route opens on the surface.
- Johto: 44 / Ice Path: end tile left the Dragon’s Den cavern, so the route opens on the surface.
- Kanto: 3–4 / Mt. Moon: end tile left the Cerulean Cave cavern, so the route opens on the surface.
- Kanto: 10 / Rock Tunnel: end tile left the Underground Path · Routes 7–8 cavern, so the route opens on the surface.
- Kanto + Johto: 8 cavern entrance passage(s) and 6 road(s) to cave mouths (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 22–23 46, Route 27 / Kanto 17, Route 28 / Mt. Silver 3, Route 35–37 1, Route 3–4 (2) 2, Route 43 6, Route 45–46 11, Route 7–8 (2) 3, Route 9 18
- Kanto + Johto: Surf routes kept open: 15 tiles turned to water beside 42 W tiles, 67 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 42 (2), Route 45–46 (4), Route 28 / Mt. Silver (3), Route 3–4 (1), Route 9 (1), Route 22–23 (4), Route 26–27 / Johto (2) (2)
- Johto: biome fix 'Mt. Silver upper slopes': 56 tiles changed of 56 in its area (BIOME_FIXES): rocky_mountains → snowy_slopes 52, forested_highlands → snowy_slopes 4.
- Johto: biome fix 'Mt. Silver summit': 30 tiles changed of 30 in its area (BIOME_FIXES): snowy_slopes → jagged_peaks 30.
- Johto: biome fix 'Ice Path crest': 19 tiles changed of 19 in its area (BIOME_FIXES): alpine_highlands → snowy_slopes 14, forested_highlands → snowy_taiga 5.
- Johto: biome fix 'Lake of Rage shores': 26 tiles changed of 89 in its area (BIOME_FIXES): sakura_grove → forest 26.
- Johto: biome fix 'Johto Safari Zone savannah': 8 tiles changed of 8 in its area (BIOME_FIXES): orchid_swamp → savanna 8.
- Johto: biome fix 'Johto Safari Zone marsh': 2 tiles changed of 3 in its area (BIOME_FIXES): flower_forest → orchid_swamp 2.
- Johto: biome fix 'Johto Safari Zone desert': 3 tiles changed of 3 in its area (BIOME_FIXES): orchid_swamp → desert 2, savanna → desert 1.
- Johto: biome fix 'Routes 47-48 cliffs': 23 tiles changed of 29 in its area (BIOME_FIXES): sakura_grove → windswept_hills 23.
- Johto: biome fix 'Mt. Silver groves': 22 tiles changed of 24 in its area (BIOME_FIXES): forested_highlands → grove 19, rocky_mountains → grove 3.
- Johto: biome fix 'Mt. Mortar rock': 12 tiles changed of 16 in its area (BIOME_FIXES): forested_highlands → stony_peaks 12.
- Johto: biome fix 'Mt. Mortar slopes': 10 tiles changed of 15 in its area (BIOME_FIXES): forested_highlands → windswept_forest 9, forest → windswept_forest 1.
- Johto: biome fix 'Ice Path alpine meadows': 9 tiles changed of 14 in its area (BIOME_FIXES): forested_highlands → alpine_highlands 9.
- Johto: biome fix 'Route 39 alpine grove': 18 tiles changed of 20 in its area (BIOME_FIXES): forested_highlands → alpine_grove 18.
- Kanto: biome fix 'Viridian Forest': 13 tiles changed of 34 in its area (BIOME_FIXES): windswept_forest → forest 10, shrubland → forest 3.
- Kanto: biome fix 'Route 1': 8 tiles changed of 21 in its area (BIOME_FIXES): birch_forest → plains 8.
- Kanto: biome fix 'Mt. Ember': 16 tiles changed of 16 in its area (BIOME_FIXES): beach → volcanic_peaks 16.
- Kanto: biome fix 'Indigo Plateau': 25 tiles changed of 25 in its area (BIOME_FIXES): rocky_mountains → meadow 14, forest → meadow 7, sunflower_plains → meadow 2, steppe → meadow 2.
- Kanto: biome fix 'Kanto Safari Zone': 12 tiles changed of 20 in its area (BIOME_FIXES): forest → savanna 8, meadow → savanna 4.
- Kanto: biome fix 'Seafoam Islands west': 5 tiles changed of 10 in its area (BIOME_FIXES): beach → ice_spikes 5.
- Kanto: biome fix 'Seafoam Islands east': 0 tiles changed of 11 in its area (BIOME_FIXES).
- Kanto: biome fix 'Mushroom isle': 0 tiles changed of 20 in its area (BIOME_FIXES).
- Kanto: biome fix 'Lavender pale garden': 21 tiles changed of 21 in its area (BIOME_FIXES): lavender_forest → pale_garden 12, sunflower_plains → pale_garden 6, birch_forest → pale_garden 3.
- Kanto: biome fix 'Central Kanto routes': 23 tiles changed of 296 in its area (BIOME_FIXES): amethyst_canyon → plains 9, moonlight_valley → shrubland 8, moonlight_grove → forest 6.
- Kanto + Johto: biome smoothing (SMOOTHING): elevation band 25 tiles, near-duplicates consolidated 384 tiles, majority filter 454 tiles, small patches merged 170 tiles, slivers 17 tiles, regrown to keep every biome 284 tiles. Before: 226 patches, median 5.0 tiles, largest 305, 192 under the 16-tile minimum patch; after: 94 patches, median 16.0 tiles, largest 217, 41 under the 16-tile minimum patch.
- Kanto + Johto: altitude rule (HIGH_BIOMES): 52 tiles of cold/high-mountain biome below its band changed: rocky_mountains → valley_clearing 7, rocky_mountains → old_growth_birch_forest 6, rocky_mountains → white_cliffs 6, rocky_mountains → forested_highlands 6, rocky_mountains → plains 6, grove → forested_highlands 5, rocky_mountains → steppe 3, rocky_mountains → sunflower_plains 3, rocky_mountains → forest 3, grove → snowy_taiga 2, rocky_mountains → cold_shrubland 1, stony_peaks → forested_highlands 1, stony_peaks → windswept_forest 1, stony_peaks → forest 1, alpine_grove → birch_forest 1.
- Kanto: biome fix 'Kanto rock summits': 139 tiles changed of 272 in its area (BIOME_FIXES, late): rocky_mountains → stony_peaks 137, windswept_gravelly_hills → stony_peaks 2.
- Kanto + Johto: 35 river points lowered to their ground (at most 23 blocks).
- Kanto + Johto: 9 river points out at sea past a mouth dropped.
- Hoenn: narrow (1-2 tile) water line of 20 atlas tiles (atlas rows 16-27, cols 36-45) converted to a river.
- Hoenn: 5 thin water strips turned into river lines.
- Hoenn: 20 inland beach tiles took their neighbouring biome.
- Hoenn: smoothed 8 single-tile biome specks.
- Hoenn: land extension Mt. Pyre: 2 tiles raised to meet it.
- Hoenn: land extension Mt. Pyre: 20 tiles of minecraft:forest added (LAND_EXTENSIONS).
- Hoenn: land extension Ever Grande cliffs: 11 tiles raised to meet it.
- Hoenn: land extension Ever Grande cliffs: 11 tiles of terralith:lush_valley added (LAND_EXTENSIONS).
- Hoenn: land extension Mirage Island: 0 tiles raised to meet it.
- Hoenn: land extension Mirage Island: 26 tiles of terralith:mirage_isles added (LAND_EXTENSIONS).
- Hoenn: Rustboro uses the city build rustboro instead of its village.
- Hoenn: Slateport uses the city build slateport instead of its village.
- Hoenn: Mauville uses the city build mauville instead of its village.
- Hoenn: Lilycove uses the city build lilycove instead of its village.
- Hoenn: Pacifidlog is a floating town on 4 sea tiles (joshie:village_ocean); no land raised.
- Hoenn: tunnel '116 / Rusturf' mostly runs under low ground (0/12 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Hoenn: tunnel 'Victory Road' mostly runs under low ground (1/2 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Hoenn: Route 102 bent through lower ground (up to 80 blocks, VALLEY_SEEK).
- Hoenn: Route 104 bent through lower ground (up to 72 blocks, VALLEY_SEEK).
- Hoenn: Route 110 bent through lower ground (up to 60 blocks, VALLEY_SEEK).
- Hoenn: Route 111 bent through lower ground (up to 113 blocks, VALLEY_SEEK).
- Hoenn: Route 112 bent through lower ground (up to 141 blocks, VALLEY_SEEK).
- Hoenn: Route 113 bent through lower ground (up to 144 blocks, VALLEY_SEEK).
- Hoenn: Route 114–115 bent through lower ground (up to 94 blocks, VALLEY_SEEK).
- Hoenn: Route 118 bent through lower ground (up to 45 blocks, VALLEY_SEEK).
- Hoenn: Route 118 crosses 3 tiles of open sea; no road there.
- Hoenn: Route 119 bent through lower ground (up to 53 blocks, VALLEY_SEEK).
- Hoenn: Route 120–121 bent through lower ground (up to 81 blocks, VALLEY_SEEK).
- Hoenn: Sky Pillar (cobbleverse:sky_pillar) placed on open water (a sea structure, 3 tiles from the nearest sea route), 5 tile(s) from its atlas spot.
- Hoenn: Desert Ruins Route 111 moved 1 tile(s) off a town/road/water tile.
- Hoenn: raised a small island for Island Cave.
- Hoenn: Island Cave Route 105 (cobbleverse:legendary/regice) moved to Island Cave (LEGENDARY_MOVES).
- Hoenn: Seafloor Cavern awakening chamber (cobbleverse:legendary/kyogre) placed on open water (a sea structure, 7 tiles from the nearest sea route), 8 tile(s) from its atlas spot.
- Hoenn: Crescent Isle (cobbleverse:crescent_isle) placed on open water (a sea structure, 7 tiles from the nearest sea route), 1 tile(s) from its atlas spot.
- Hoenn: League / Victory Road moved 1 tile(s) off a town/road/water tile.
- Hoenn: Granite Cave cavern deepened from 45 to 52 blocks for its 18-block roof.
- Hoenn: Meteor Falls cavern deepened from 120 to 169 blocks for its 18-block roof.
- Hoenn: New Mauville cavern deepened from 46 to 53 blocks for its 20-block roof.
- Hoenn: raised a small island for Faraway Island (Mew).
- Hoenn: 8 cavern entrance passage(s) and 10 road(s) to cave mouths (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 111 8, Route 112 10, Route 113 9, Route 114–115 7, Route 117 1
- Hoenn: Surf routes kept open: 17 tiles turned to water beside 114 W tiles, 23 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 111 (1), Route 112 (2), Route 113 (5), Route 114–115 (3)
- Hoenn: biome fix 'Route 111 desert': 21 tiles changed of 31 in its area (BIOME_FIXES): bamboo_jungle → desert 6, wooded_badlands → desert 5, red_oasis → desert 4, brushland → desert 2, white_cliffs → desert 2, rocky_jungle → desert 1, bryce_canyon → desert 1.
- Hoenn: biome fix 'Route 111 rock edges': 12 tiles changed of 58 in its area (BIOME_FIXES): badlands → desert_canyon 5, white_cliffs → desert_canyon 4, bryce_canyon → desert_canyon 3.
- Hoenn: biome fix 'Route 113 and Fallarbor ash': 25 tiles changed of 35 in its area (BIOME_FIXES): forested_highlands → ashen_savanna 16, shrubland → ashen_savanna 5, desert_canyon → ashen_savanna 3, sparse_jungle → ashen_savanna 1.
- Hoenn: biome fix 'Petalburg Woods': 23 tiles changed of 27 in its area (BIOME_FIXES): mushroom_fields → dark_forest 9, rocky_jungle → dark_forest 8, birch_forest → dark_forest 3, forest → dark_forest 2, sparse_jungle → dark_forest 1.
- Hoenn: biome fix 'Rusturf ridge': 5 tiles changed of 12 in its area (BIOME_FIXES): volcanic_crater → windswept_hills 5.
- Hoenn: biome fix 'Hoenn Safari Zone': 13 tiles changed of 13 in its area (BIOME_FIXES): jungle → savanna 6, amethyst_rainforest → savanna 6, forest → savanna 1.
- Hoenn: biome fix 'Mt. Chimney east flank': 6 tiles changed of 21 in its area (BIOME_FIXES): desert → ashen_savanna 6.
- Hoenn: biome fix 'Mt. Chimney crater': 16 tiles changed of 20 in its area (BIOME_FIXES): volcanic_peaks → volcanic_crater 16.
- Hoenn: biome fix 'Route 114 grass': 15 tiles changed of 49 in its area (BIOME_FIXES): ashen_savanna → hot_shrubland 10, volcanic_crater → hot_shrubland 5.
- Hoenn: biome fix 'Route 114 rocky hills': 2 tiles changed of 17 in its area (BIOME_FIXES): hot_shrubland → windswept_savanna 2.
- Hoenn: biome fix 'Route 111 south': 12 tiles changed of 16 in its area (BIOME_FIXES): desert_canyon → lush_desert 8, desert → lush_desert 3, white_cliffs → lush_desert 1.
- Hoenn: biome fix 'Route 118 mangroves': 10 tiles changed of 10 in its area (BIOME_FIXES): jungle → mangrove_swamp 4, flower_forest → mangrove_swamp 3, forest → mangrove_swamp 3.
- Hoenn: biome fix 'Mt. Pyre woods': 19 tiles changed of 19 in its area (BIOME_FIXES): forest → cloud_forest 16, beach → cloud_forest 3.
- Hoenn: biome fix 'Mt. Pyre rock': 9 tiles changed of 9 in its area (BIOME_FIXES): forest → stony_peaks 7, beach → stony_peaks 2.
- Hoenn: biome fix 'Routes 101-103': 18 tiles changed of 48 in its area (BIOME_FIXES): birch_forest → forest 18.
- Hoenn: biome fix 'Route 110 plateau': 5 tiles changed of 17 in its area (BIOME_FIXES): savanna → savanna_plateau 5.
- Hoenn: biome fix 'Route 120 bamboo': 6 tiles changed of 14 in its area (BIOME_FIXES): rocky_jungle → bamboo_jungle 4, desert_canyon → bamboo_jungle 2.
- Hoenn: biome fix 'Fortree rocky jungle': 14 tiles changed of 17 in its area (BIOME_FIXES): cloud_forest → rocky_jungle 7, savanna → rocky_jungle 3, jungle → rocky_jungle 2, bamboo_jungle → rocky_jungle 1, sparse_jungle → rocky_jungle 1.
- Hoenn: biome fix 'Route 118 savanna slopes': 5 tiles changed of 5 in its area (BIOME_FIXES): forest → savanna_slopes 4, mangrove_swamp → savanna_slopes 1.
- Hoenn: biome fix 'Route 119 amethyst rainforest': 13 tiles changed of 13 in its area (BIOME_FIXES): shrubland → amethyst_rainforest 4, jungle → amethyst_rainforest 4, savanna_slopes → amethyst_rainforest 3, rocky_jungle → amethyst_rainforest 1, sparse_jungle → amethyst_rainforest 1.
- Hoenn: biome fix 'Mirage Island': 0 tiles changed of 26 in its area (BIOME_FIXES).
- Hoenn: biome smoothing (SMOOTHING): elevation band 5 tiles, near-duplicates consolidated 80 tiles, majority filter 75 tiles, small patches merged 56 tiles, slivers 4 tiles, regrown to keep every biome 105 tiles. Before: 108 patches, median 3.0 tiles, largest 31, 100 under the 16-tile minimum patch; after: 73 patches, median 5 tiles, largest 43, 60 under the 16-tile minimum patch.
- Hoenn: altitude rule (HIGH_BIOMES): 1 tiles of cold/high-mountain biome below its band changed: rocky_mountains → hot_shrubland 1.
- Hoenn: 20 river points lowered to their ground (at most 6 blocks).
- Hoenn: 4 river points out at sea past a mouth dropped.
- Sinnoh: narrow (1-2 tile) water line of 9 atlas tiles (atlas rows 6-11, cols 14-16) converted to a river.
- Sinnoh: narrow (1-2 tile) water line of 20 atlas tiles (atlas rows 38-46, cols 12-25) converted to a river.
- Sinnoh: 4 thin water strips turned into river lines.
- Sinnoh: 2 inland beach tiles took their neighbouring biome.
- Sinnoh: smoothed 8 single-tile biome specks.
- Sinnoh: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (48 tiles added, 10 removed).
- Sinnoh: land extension Iron Island: 6 tiles raised to meet it.
- Sinnoh: land extension Iron Island: 4 tiles of minecraft:windswept_gravelly_hills added (LAND_EXTENSIONS).
- Sinnoh: land extension Fullmoon Island: 0 tiles raised to meet it.
- Sinnoh: land extension Fullmoon Island: 11 tiles of terralith:moonlight_grove added (LAND_EXTENSIONS).
- Sinnoh: wetland 'Great Marsh wetland': 121 tiles in the area, 104 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Sinnoh: Jubilife uses the city build jubilife instead of its village.
- Sinnoh: Hearthome uses the city build hearthome instead of its village.
- Sinnoh: Veilstone grows by 5 tiles for its story building (TOWN_GROWTH).
- Sinnoh: Veilstone uses the city build veilstone instead of its village.
- Sinnoh: the Oreburgh Gate stretch of route 203 is a cave route (ROUTE_CAVES).
- Sinnoh: the Ravaged Path stretch of route 204–205 is a cave route (ROUTE_CAVES).
- Sinnoh: tunnel '203 / Oreburgh Gate' mostly runs under low ground (0/4 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: tunnel '204–205 / Ravaged Path' mostly runs under low ground (0/3 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Sinnoh: Route 204–205 (2) bent through lower ground (up to 104 blocks, VALLEY_SEEK).
- Sinnoh: Route 210 bent through lower ground (up to 106 blocks, VALLEY_SEEK).
- Sinnoh: Route 212 bent through lower ground (up to 115 blocks, VALLEY_SEEK).
- Sinnoh: Route 214 bent through lower ground (up to 44 blocks, VALLEY_SEEK).
- Sinnoh: Route 216–217 bent through lower ground (up to 125 blocks, VALLEY_SEEK).
- Sinnoh: Route 218 crosses 4 tiles of open sea; no road there.
- Sinnoh: Route 226–229 bent through lower ground (up to 136 blocks, VALLEY_SEEK).
- Sinnoh: Route 226–229 crosses 2 tiles of open sea; no road there.
- Sinnoh: Spear Pillar moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Turnback Cave moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Valor Cavern moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Acuity Cavern moved 1 tile(s) off a town/road/water tile.
- Sinnoh: Fullmoon Island (cobbleverse:fullmoon_island) placed on open water (a sea structure, 39 tiles from the nearest sea route), 5 tile(s) from its atlas spot.
- Sinnoh: Route 224 white rock and Seabreak Path access (cobbleverse:flower_paradise) placed on open water (a sea structure, 13 tiles from the nearest sea route), 8 tile(s) from its atlas spot.
- Sinnoh: Stark Mountain cavern deepened from 120 to 243 blocks for its 14-block roof.
- Sinnoh: Iron Island cavern deepened from 42 to 98 blocks for its 23-block roof.
- Sinnoh: raised a small island for Newmoon Island.
- Sinnoh: 203 / Oreburgh Gate: end tile left the Grand Underground · southwest sector cavern, so the route opens on the surface.
- Sinnoh: 207–208: end tile left the Mt. Coronet cavern, so the route opens on the surface.
- Sinnoh: 211: end tile left the Mt. Coronet cavern, so the route opens on the surface.
- Sinnoh: 211: end tile left the Grand Underground · northwest sector cavern, so the route opens on the surface.
- Sinnoh: Mt. Coronet / Spear Pillar path: a 7-tile cave route from beside Spear Pillar to tile [45, 33] (level 7).
- Sinnoh: Spear Pillar on a summit at tile [38, 32] (moved 3 tiles; mean level 8.7 around it; 7 tiles raised to level 9; 4 tiles from the nearest town; 25 plateau tiles).
- Sinnoh: 13 cavern entrance passage(s) and 19 road(s) to cave mouths (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 210 4, Route 212 1, Route 216–217 (2) 5, Route 226–229 29
- Sinnoh: Surf routes kept open: 9 tiles turned to water beside 28 W tiles, 1 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 210 (1), Route 216–217 (2) (6), Route 226–229 (6)
- Sinnoh: biome fix 'Great Marsh': 19 tiles changed of 53 in its area (BIOME_FIXES): forest → swamp 9, meadow → swamp 5, valley_clearing → swamp 5.
- Sinnoh: biome fix 'Route 212 south marsh': 72 tiles changed of 75 in its area (BIOME_FIXES): birch_forest → swamp 27, old_growth_spruce_taiga → swamp 27, forest → swamp 17, forested_highlands → swamp 1.
- Sinnoh: biome fix 'Great Marsh lowland': 27 tiles changed of 94 in its area (BIOME_FIXES): birch_taiga → swamp 15, old_growth_spruce_taiga → swamp 9, plains → swamp 2, birch_forest → swamp 1.
- Sinnoh: biome fix 'Northern snowfield (Routes 216-217, Acuity, Snowpoint)': 62 tiles changed of 239 in its area (BIOME_FIXES): rocky_mountains → snowy_slopes 23, forested_highlands → snowy_taiga 17, forest → snowy_taiga 10, cold_shrubland → snowy_plains 10, taiga → snowy_taiga 2.
- Sinnoh: biome fix 'Mt. Coronet high ground': 43 tiles changed of 125 in its area (BIOME_FIXES): birch_forest → rocky_mountains 11, forested_highlands → rocky_mountains 10, wintry_forest → snowy_slopes 8, snowy_badlands → jagged_peaks 7, temperate_highlands → rocky_mountains 5, taiga → rocky_mountains 2.
- Sinnoh: biome fix 'Route 227 ash fall': 10 tiles changed of 12 in its area (BIOME_FIXES): forest → ashen_savanna 4, lush_valley → ashen_savanna 2, shrubland → ashen_savanna 2, old_growth_pine_taiga → ashen_savanna 1, desert → ashen_savanna 1.
- Sinnoh: biome fix 'Route 228 desert': 12 tiles changed of 12 in its area (BIOME_FIXES): desert → red_oasis 5, ashen_savanna → red_oasis 3, brushland → red_oasis 3, jungle → red_oasis 1.
- Sinnoh: biome fix 'Route 229 forest': 11 tiles changed of 17 in its area (BIOME_FIXES): mangrove_swamp → forest 6, jungle → forest 5.
- Sinnoh: biome fix 'Route 225 woods': 7 tiles changed of 35 in its area (BIOME_FIXES): sparse_jungle → old_growth_pine_taiga 4, lush_valley → valley_clearing 2, jungle → forest 1.
- Sinnoh: biome fix 'Iron Island rock': 7 tiles changed of 11 in its area (BIOME_FIXES): beach → windswept_gravelly_hills 5, rocky_mountains → windswept_gravelly_hills 2.
- Sinnoh: biome fix 'Eterna Forest': 10 tiles changed of 28 in its area (BIOME_FIXES): forest → dark_forest 9, old_growth_spruce_taiga → dark_forest 1.
- Sinnoh: biome fix 'Old Chateau grounds': 16 tiles changed of 16 in its area (BIOME_FIXES): dark_forest → pale_garden 7, old_growth_birch_forest → pale_garden 5, old_growth_spruce_taiga → pale_garden 3, sunflower_plains → pale_garden 1.
- Sinnoh: biome fix 'Floaroma meadow': 7 tiles changed of 11 in its area (BIOME_FIXES): taiga → flower_forest 5, old_growth_spruce_taiga → flower_forest 1, valley_clearing → flower_forest 1.
- Sinnoh: biome fix 'Oreburgh rim rock': 8 tiles changed of 23 in its area (BIOME_FIXES): siberian_grove → stony_peaks 8.
- Sinnoh: biome fix 'Oreburgh rim shield': 1 tiles changed of 2 in its area (BIOME_FIXES): siberian_grove → shield 1.
- Sinnoh: biome fix 'North of Eterna lowland': 5 tiles changed of 20 in its area (BIOME_FIXES): wintry_lowlands → birch_taiga 5.
- Sinnoh: biome fix 'Eterna snowy-badlands speck': 1 tiles changed of 6 in its area (BIOME_FIXES): snowy_badlands → rocky_mountains 1.
- Sinnoh: biome fix 'Coronet north summit': 9 tiles changed of 21 in its area (BIOME_FIXES): snowy_slopes → frozen_peaks 6, rocky_mountains → frozen_peaks 3.
- Sinnoh: biome fix 'Coronet north face': 19 tiles changed of 19 in its area (BIOME_FIXES): rocky_mountains → snowy_badlands 8, frozen_peaks → snowy_badlands 4, wintry_lowlands → snowy_badlands 3, siberian_taiga → snowy_badlands 2, forested_highlands → snowy_badlands 1, snowy_slopes → snowy_badlands 1.
- Sinnoh: biome fix 'Coronet Siberian taiga': 6 tiles changed of 10 in its area (BIOME_FIXES): snowy_plains → siberian_taiga 4, forested_highlands → siberian_taiga 2.
- Sinnoh: biome fix 'Route 216 glacial chasm': 14 tiles changed of 14 in its area (BIOME_FIXES): snowy_slopes → glacial_chasm 6, ice_spikes → glacial_chasm 4, snowy_plains → glacial_chasm 2, snowy_cherry_grove → glacial_chasm 1, frozen_peaks → glacial_chasm 1.
- Sinnoh: biome fix 'Acuity Siberian grove': 9 tiles changed of 9 in its area (BIOME_FIXES): snowy_taiga → siberian_grove 8, ice_spikes → siberian_grove 1.
- Sinnoh: biome fix 'Route 216 snowy cherry grove': 12 tiles changed of 17 in its area (BIOME_FIXES): snowy_taiga → snowy_cherry_grove 7, snowy_plains → snowy_cherry_grove 4, glacial_chasm → snowy_cherry_grove 1.
- Sinnoh: biome fix 'Snowpoint wintry lowland': 17 tiles changed of 17 in its area (BIOME_FIXES): snowy_plains → wintry_lowlands 9, snowy_slopes → wintry_lowlands 8.
- Sinnoh: biome fix 'Route 217 snowy shield': 10 tiles changed of 18 in its area (BIOME_FIXES): snowy_plains → snowy_shield 9, snowy_taiga → snowy_shield 1.
- Sinnoh: biome fix 'Fullmoon Island': 0 tiles changed of 11 in its area (BIOME_FIXES).
- Sinnoh: biome fix 'Newmoon Island': 14 tiles changed of 14 in its area (BIOME_FIXES): forest → moonlight_valley 10, beach → moonlight_valley 4.
- Sinnoh: biome fix 'Route 213 beach': 7 tiles changed of 7 in its area (BIOME_FIXES): birch_taiga → beach 6, swamp → beach 1.
- Sinnoh: wetland 'Great Marsh wetland': 9 shallow pools (ELEVATION_FIXES).
- Sinnoh: biome smoothing (SMOOTHING): elevation band 16 tiles, near-duplicates consolidated 224 tiles, majority filter 364 tiles, small patches merged 186 tiles, slivers 13 tiles, regrown to keep every biome 223 tiles. Before: 213 patches, median 4 tiles, largest 139, 175 under the 16-tile minimum patch; after: 91 patches, median 16 tiles, largest 172, 40 under the 16-tile minimum patch.
- Sinnoh: altitude rule (HIGH_BIOMES): 8 tiles of cold/high-mountain biome below its band changed: frozen_peaks → snowy_taiga 3, snowy_slopes → snowy_plains 1, snowy_slopes → plains 1, frozen_peaks → snowy_plains 1, frozen_peaks → siberian_taiga 1, frozen_peaks → birch_taiga 1.
- Sinnoh: 20 river points lowered to their ground (at most 16 blocks).
- Sinnoh: 3 river points out at sea past a mouth dropped.
- Unova: narrow (1-2 tile) water line of 12 atlas tiles (atlas rows 10-18, cols 33-35) converted to a river.
- Unova: narrow (1-2 tile) water line of 16 atlas tiles (atlas rows 29-38, cols 31-33) converted to a river.
- Unova: narrow (1-2 tile) water line of 53 atlas tiles (atlas rows 0-37, cols 49-54) converted to a river.
- Unova: narrow (1-2 tile) water line of 30 atlas tiles (atlas rows 35-59, cols 61-70) converted to a river.
- Unova: narrow (1-2 tile) water line of 9 atlas tiles (atlas rows 0-8, cols 33-34) converted to a river.
- Unova: narrow (1-2 tile) water line of 12 atlas tiles (atlas rows 28-31, cols 43-49) converted to a river.
- Unova: narrow (1-2 tile) water line of 8 atlas tiles (atlas rows 47-54, cols 34-35) converted to a river.
- Unova: 8 thin water strips turned into river lines.
- Unova: 66 inland beach tiles took their neighbouring biome.
- Unova: smoothed 14 single-tile biome specks.
- Unova: land runs off the atlas frame on some edges; reshaped it into a curved coast with rounded corners (91 tiles added, 53 removed).
- Unova: wetland 'Icirrus wetland': 44 tiles in the area, 90 tiles lowered (to level 0 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Unova: wetland 'Giant Chasm crater': 12 tiles in the area, 12 tiles lowered (to level 2 inside, stepping up one level per tile around it) (ELEVATION_FIXES).
- Unova: Castelia uses the city build castelia instead of its village.
- Unova: Nimbasa uses the city build nimbasa instead of its village.
- Unova: Opelucid uses the city build opelucid instead of its village.
- Unova: the Chargestone Cave stretch of route 6 is a cave route (ROUTE_CAVES).
- Unova: the Victory Road · Black/White stretch of route 22–23 / Victory Road is a cave route (ROUTE_CAVES).
- Unova: tunnel '6 / Chargestone Cave' mostly runs under low ground (0/9 tiles at elevation 5+); Cobble Regions keeps it at least 14 blocks underground, ramping down from each entrance.
- Unova: Route 12–13 bent through lower ground (up to 109 blocks, VALLEY_SEEK).
- Unova: Route 14 bent through lower ground (up to 124 blocks, VALLEY_SEEK).
- Unova: Route 22–23 / Victory Road bent through lower ground (up to 139 blocks, VALLEY_SEEK).
- Unova: Clay Tunnel cavern deepened from 68 to 87 blocks for its 12-block roof.
- Unova: raised a small island for P2 Laboratory.
- Unova: 6 / Chargestone Cave: end tile left the Mistralton Cave cavern, so the route opens on the surface.
- Unova: 6 / Chargestone Cave: end tile left the Relic Passage cavern, so the route opens on the surface.
- Unova: 6 cavern entrance passage(s) and 10 road(s) to cave mouths (cave_connectors).
- Route elevation smoothing (ROUTE_BAND): tiles lowered per route: Route 12–13 16, Route 14 16, Route 22–23 / Victory Road 34
- Unova: Surf routes kept open: 6 tiles turned to water beside 50 W tiles, 11 shore tiles lowered (ensure_surf_water).
- Switchbacks (SWITCHBACK_GRADE): Route 12–13 (1), Route 14 (1), Route 22–23 / Victory Road (2)
- Unova: biome fix 'P2 Laboratory island': 8 tiles changed of 8 in its area (BIOME_FIXES): beach → plains 8.
- Unova: biome fix 'Desert Resort': 26 tiles changed of 30 in its area (BIOME_FIXES): arid_highlands → desert 12, lush_desert → desert 5, sandstone_valley → desert 3, eroded_badlands → desert 2, brushland → desert 2, flower_forest → desert 1, desert_oasis → desert 1.
- Unova: biome fix 'Route 4': 8 tiles changed of 23 in its area (BIOME_FIXES): arid_highlands → desert 4, brushland → desert 2, eroded_badlands → desert 1, sandstone_valley → desert 1.
- Unova: biome fix 'Relic Castle sands': 7 tiles changed of 8 in its area (BIOME_FIXES): desert → ancient_sands 7.
- Unova: biome fix 'Desert Resort west rim': 24 tiles changed of 25 in its area (BIOME_FIXES): flower_forest → badlands 17, brushland → badlands 6, eroded_badlands → badlands 1.
- Unova: biome fix 'Desert Resort north rim': 5 tiles changed of 8 in its area (BIOME_FIXES): desert → eroded_badlands 4, forest → eroded_badlands 1.
- Unova: biome fix 'Desert Resort oasis': 10 tiles changed of 12 in its area (BIOME_FIXES): desert → desert_oasis 6, forest → desert_oasis 3, brushland → desert_oasis 1.
- Unova: biome fix 'Desert Resort east rim': 11 tiles changed of 12 in its area (BIOME_FIXES): desert → arid_highlands 5, desert_oasis → arid_highlands 3, brushland → arid_highlands 2, meadow → arid_highlands 1.
- Unova: biome fix 'Route 4 sandy valley': 8 tiles changed of 8 in its area (BIOME_FIXES): birch_forest → sandstone_valley 5, desert → sandstone_valley 3.
- Unova: biome fix 'Icirrus marsh and Route 8': 30 tiles changed of 31 in its area (BIOME_FIXES): steppe → swamp 12, taiga → swamp 10, old_growth_spruce_taiga → swamp 8.
- Unova: biome fix 'Icirrus winter fringe': 15 tiles changed of 15 in its area (BIOME_FIXES): swamp → ice_marsh 7, taiga → ice_marsh 6, old_growth_spruce_taiga → ice_marsh 2.
- Unova: biome fix 'Twist Mountain rock': 6 tiles changed of 28 in its area (BIOME_FIXES): swamp → rocky_mountains 6.
- Unova: biome fix 'Twist Mountain north slope': 1 tiles changed of 7 in its area (BIOME_FIXES): swamp → forested_highlands 1.
- Unova: biome fix 'Route 13 beaches': 2 tiles changed of 4 in its area (BIOME_FIXES): forest → beach 2.
- Unova: biome fix 'Route 13 sea cliffs': 18 tiles changed of 27 in its area (BIOME_FIXES): forest → windswept_hills 15, flower_forest → windswept_hills 3.
- Unova: biome fix 'Chargestone crags': 17 tiles changed of 20 in its area (BIOME_FIXES): old_growth_spruce_taiga → amethyst_canyon 17.
- Unova: biome fix 'Lostlorn Forest': 11 tiles changed of 17 in its area (BIOME_FIXES): forest → dark_forest 5, flower_forest → dark_forest 3, lush_valley → dark_forest 2, birch_forest → dark_forest 1.
- Unova: wetland 'Icirrus wetland': 5 shallow pools (ELEVATION_FIXES).
- Unova: biome smoothing (SMOOTHING): elevation band 83 tiles, near-duplicates consolidated 233 tiles, majority filter 437 tiles, small patches merged 222 tiles, slivers 14 tiles, regrown to keep every biome 148 tiles. Before: 180 patches, median 8.0 tiles, largest 146, 120 under the 16-tile minimum patch; after: 92 patches, median 24.0 tiles, largest 214, 28 under the 16-tile minimum patch.
- Unova: altitude rule (HIGH_BIOMES): 13 tiles of cold/high-mountain biome below its band changed: rocky_mountains → forest 8, rocky_mountains → forested_highlands 4, rocky_mountains → ice_marsh 1.
- Unova: 19 river points lowered to their ground (at most 34 blocks).
- Unova: 2 river points out at sea past a mouth dropped.
- Hoenn: placed as on the world map, 1.36x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Unova: placed as on the world map, 1.00x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Sinnoh: placed as on the world map, 1.22x the map's distance from Kanto + Johto (2,000+ blocks of ocean).
- Hoenn: Safari Zone (4) moved out of a city's suburb band to tile [18, 40].
- Sinnoh: Oreburgh Mine (2) moved out of a city's suburb band to tile [55, 21].
- Johto: cave biome Mt. Mortar dripstone: minecraft:dripstone_caves under a 625-block circle (CAVE_BIOMES).
- Kanto: cave biome Mt. Moon dripstone: minecraft:dripstone_caves under a 192-block circle (CAVE_BIOMES).
- Hoenn: cave biome Fiery Path: minecraft:sulfur_caves under a 598-block circle (CAVE_BIOMES).
- Hoenn: cave biome Route 119 lush caves: minecraft:lush_caves under a 216-block circle (CAVE_BIOMES).
- Sinnoh: cave biome Turnback Cave: minecraft:deep_dark under a 521-block circle (CAVE_BIOMES).
- Unova: cave biome Chargestone dripstone: minecraft:dripstone_caves under a 168-block circle (CAVE_BIOMES).
- League link: Kanto League at -1720, -1480 <-> Johto League on a sky island at 1000000, 150, 0.
- Stronghold: always under Kanto + Johto at x=-1400, z=-520 (tile 23, 63: inland, away from towns, roads, caves and lakes).
