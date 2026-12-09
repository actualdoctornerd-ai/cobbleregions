# Biome and topography review (November 2026)

**Update (2026-12-08):** Kanto–Johto, Hoenn and Sinnoh's biome fixes were redrawn in
[proposals/biomes-2026-12](../proposals/biomes-2026-12/README.md) (each proposal says which items below it kept or changed),
and beach kinds now follow the coast's climate (TASKS L-08).

A proposal only: nothing in `tools/convert_atlas.py`, `regions/` or the pack was changed.

**Status (2026-11-30): implemented** in `tools/convert_atlas.py` (BIOME_FIXES, ELEVATION_FIXES, LAND_EXTENSIONS, CAVE_BIOMES)
and the Java (cave biomes, warm water); both atlas folders regenerated. Departures from the copy-ready entries are noted in
the converter comments (e.g. Kanto's rock is `stony_peaks` at every mountain level, because Terralith's rocky mountains
carry snow from about Y 80; Seafoam is two ice-spike islets either side of the Route 20 channel; Fullmoon Island sits
east of the pack's `fullmoon_island` structure).

## What was checked

- **Generated data:** `regions/atlas/<landmass>.txt`, `.elevation.txt` and `.places.json`, plus `conversion-report.md`, at the current
  **normal scale: 480 blocks per atlas unit, 6 tiles per unit, 5-tile margin.**
  - Converting fix shapes, Johto/Hoenn/Sinnoh/Unova: `col = 5 + x·6`, `row = 5 + y·6`.
  - Kanto: `col = 5 + (x + 9)·6`.
- **Render and previews:** the Kanto–Johto render (`Pictures/Cobble Regions/kanto_johto_map.png`) and the previews.
- **Settled work:** `docs/research/biome-audit.md` and `docs/research/biome-smoothing.md`. Places those docs settled are not repeated here unless the
  current output has drifted away from them.
- **The pack:**
  - The Terralith datapack (`datapacks/extra/Terralith-DP.zip`), `COBBLEVERSE-DP-v32`, and the mod jars, scanned for
    `worldgen/biome`.
  - `config/biome_replacer.properties`.
- **Places:** footprints come from town cells, route paths, landmark, cavern and cave cells (with a ring of 1–3 tiles), or the
  atlas-unit shapes already used in `BIOME_FIXES`/`SMOOTHING['protect']`.
- **Biome counts:** these include the town tiles (`t:` codes).
- **Elevation levels:**
  - The upper ground-Y bounds are `LEVEL_Y = [66, 74, 84, 98, 116, 138, 165, 195, 235]`.
  - Levels 0–4 are lowland and hills. Levels 5–9 are mountains.

## Top findings

1. **The fixes were tuned at 12 tiles per unit, but the world is now built at 6.** Several small fix shapes now cover only a few
   tiles, or none:

   | Fix | Tiles now |
   |---|---|
   | Johto Safari desert | 0 |
   | Johto Safari savannah | 1 |
   | Icirrus winter fringe | 3 |
   | Route 1 | 3 |
   | Relic Castle sands | 4 |
   | Lostlorn | 5 |
   | Route 228 desert | 5 |
   | Hoenn Safari | 6 |
   | Kanto Safari | 9 |
   | Viridian | 9 |

   Some places the audit found right have also drifted back:
   - Eterna Forest is now 91% plain `forest` (the audit recorded 81% dark forest).
   - Twist Mountain is 39% forested highlands and only 19% rock (the audit recorded 89% rock).
   - Floaroma is ringed by `taiga`.
2. **The altitude rule (`HIGH_BIOMES`) undoes three low-lying fixes.**
   - `rocky_mountains` may sit at level 5 or higher only, and `frozen_peaks` at level 7 or higher only.
   - So the **Rusturf ridge** fix turned back into volcanic crater; the report shows "rocky_mountains → volcanic_crater 4".
   - **Iron Island** is no longer rock: it is coast plus 2 tiles of plains.
   - The **Seafoam** ice islet no longer exists. Seafoam's cavern now sits under open sea (93% water), and Kanto has no
     `frozen_peaks` at all.
3. **The climate breaks the user's rules in four places:**
   - `siberian_grove` (snowy) rings **Oreburgh** in warm southern Sinnoh.
   - `jungle`, `sparse_jungle` and `lush_valley` cover the **western Battle Zone**: Route 225, Survival Area and Fight Area.
     This is Sinnoh's cold north-east.
   - **Ash spills over Route 114.** `ashen_savanna` and `volcanic_crater` cover Hoenn's grassy Route 114 and Route 115, west
     and south-west of Fallarbor; in the games the ash falls only on Route 113.
   - **Desert climbs Mt. Chimney.** Route 111's `desert` reaches up the volcano's east flank at levels 5–6: Mt. Chimney is 42%
     desert.
4. **The Icirrus wetland didn't take at this scale.**
   - The marsh east of Icirrus lies at levels 2–7, not 0, with swamp on slopes up to level 7.
   - `add_wetland_pools` placed **0 pools**.
   - The Moor/Route 8 strip is 47% `old_growth_spruce_taiga`.
5. **Topography misses three game landmarks.**
   - **Mt. Pyre** is a flat forest islet at level 1. In the games it is a tall mountain.
   - The **Seafoam Islands** are missing altogether.
   - **Iron Island** is a 2-tile sandbar at level 0.

   Everything else is in line with "mountains as they are, other land lower and smoother": the median lowland is about Y 70 in
   every region.
6. **Coverage.**
   - **91** overworld land biomes are available in the pack.
   - **80** appear in at least one matrix; **11 are missing**.
   - Another 20 are present only as specks of 1 to 9 tiles, under the 16-tile minimum patch: a 1-tile biome is 80 × 80 blocks,
     dithered at the edges.
   - Every missing biome has a reasonable home (section B below). Only `mushroom_fields` and `deep_dark` have no game match;
     both get a compromise.
7. **Snow caps on Kanto's mountains.** The Kanto–Johto render shows white tops on Mt. Moon, Rock Tunnel and the Victory Road ridge.
   - These are `terralith:rocky_mountains` (temperature 0.3, no precipitation), getting Terralith's own snowy surface at
     height, at levels 7–8.
   - That follows the "cold only up high" rule. But none of these mountains is snowy in the games (proposal D3).

## Regional notes from the games

Ground truth is Bulbapedia and Serebii, with each region's real-world model as a sanity check for climate:
- **Kanto and Johto:** Japan's Kantō and Kansai regions, temperate.
- **Hoenn:** Kyushu and Okinawa: subtropical, volcanic.
- **Sinnoh:** Hokkaido: cold, snowy north.
- **Unova:** New York, with four seasons; the winter is snowy.

See [Pokémon world in relation to the real world](https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_world_in_relation_to_the_real_world).

**Kanto (temperate; the mountains run along the north and east):**
- Viridian Forest is a dense maze.
- Mt. Moon and Rock Tunnel are rocky mountains.
- Cerulean Cave is an island of rock in water.
- Routes 12–15 run along the coast: Silence Bridge is a fishing bridge over the sea
  ([Kanto Route 12](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_12)).
- Cycling Road (Routes 16–18) runs downhill along the west coast.
- The Safari Zone is grassland with ponds.
- The Seafoam Islands are a twin pair of icy islands on Route 20 between Fuchsia and Cinnabar
  ([Seafoam Islands](https://bulbapedia.bulbagarden.net/wiki/Seafoam_Islands)).
- Cinnabar is a volcanic island.

**Johto (temperate; the cold, high side is to the north and east):**
- Lowland: Ilex Forest (dark forest), the National Park lawns, and the Lake of Rage in wooded hills.
- Mountains: Mt. Mortar is a big mountain with waterfalls between Ecruteak and Mahogany. The Ice Path is a frozen pass.
  Mt. Silver has a snowy summit.
- The west: Cianwood's island carries Routes 47–48. Route 47 is a two-level sea cliff with Cliff Cave linking the levels, and
  Route 48 ends at the Safari Zone gate ([Johto Route 47](https://bulbapedia.bulbagarden.net/wiki/Johto_Route_47),
  [Cliff Cave](https://bulbapedia.bulbagarden.net/wiki/Cliff_Cave),
  [Cliff Edge Gate](https://bulbapedia.bulbagarden.net/wiki/Cliff_Edge_Gate)).
- The HGSS Safari Zone is a park of many habitat areas ([Johto Safari Zone](https://bulbapedia.bulbagarden.net/wiki/Johto_Safari_Zone)).

**Hoenn (subtropical, volcanic):**
- **Volcano and ash:** Mt. Chimney's ash falls on Route 113 and Fallarbor.
- **Route 111:** the desert lies between the route's north and south parts, with a constant sandstorm. The south part has the
  route's only pond, by the Winstrate house; the north part has a rest stop
  ([Hoenn Route 111](https://bulbapedia.bulbagarden.net/wiki/Hoenn_Route_111),
  [Serebii](https://serebii.net/pokearth/hoenn/3rd/route111.shtml)).
- **The north-east rainforest:**
  - Route 119 is tropical rainforest with extra-tall grass, frequent rain, and a river that turns north-east to Fortree
    ([Hoenn Route 119](https://bulbapedia.bulbagarden.net/wiki/Hoenn_Route_119)).
  - Routes 120–121 are rainy, with puddles and a long bridge over a canyon
    ([Hoenn Route 120](https://bulbapedia.bulbagarden.net/wiki/Hoenn_Route_120),
    [Puddle](https://bulbapedia.bulbagarden.net/wiki/Puddle)).
- **Hills:** Route 114 is grassy and rocky, with a river and Meteor Falls
  ([Hoenn Route 114](https://bulbapedia.bulbagarden.net/wiki/Hoenn_Route_114)).
- **Islands and the sea:**
  - Mt. Pyre is a tall, misty mountain on an island ([Mt. Pyre](https://bulbapedia.bulbagarden.net/wiki/Mt._Pyre)).
  - Sootopolis sits in a crater, and Pacifidlog floats on the sea.

**Sinnoh (Hokkaido; snow in the north, temperate in the south):**
- **The mountain spine:** Mt. Coronet splits the region.
- **The snowy north:** Routes 216–217, Snowpoint and Lake Acuity are deep snow.
- **The marshy south:** the Great Marsh sits by Pastoria.
- **The western forests and fields:**
  - Eterna Forest is dense and dark, with the Old Chateau, a haunted mansion
    ([Eterna Forest](https://bulbapedia.bulbagarden.net/wiki/Eterna_Forest),
    [Old Chateau](https://bulbapedia.bulbagarden.net/wiki/Old_Chateau)).
  - Floaroma is a town of flower fields.
  - Fuego Ironworks lies west of Route 205 and north of Floaroma, backed by Eterna Forest and reached by surfing up the
    stream ([Fuego Ironworks](https://bulbapedia.bulbagarden.net/wiki/Fuego_Ironworks)).
- **The Battle Zone (north-east):**
  - Route 225 is a rugged mountain path.
  - Route 227 is a steep path under falling volcanic ash
    ([Sinnoh Route 227](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_227),
    [Stark Mountain](https://bulbapedia.bulbagarden.net/wiki/Stark_Mountain)).
  - Route 228 is a desert with a constant sandstorm, "oasis pools and small patches of grass"
    ([Sinnoh Route 228](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_228),
    [Serebii](https://serebii.net/pokearth/sinnoh/route228.shtml),
    [Deserts](https://bulbapedia.bulbagarden.net/wiki/Deserts),
    [Sandstorm](https://bulbapedia.bulbagarden.net/wiki/Sandstorm_(weather_condition))).
  - Route 229 is a seaside path through "wildly growing trees and plants", with palm trees in Platinum
    ([Sinnoh Route 229](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_229)).
- **Islands:**
  - Iron Island is a rocky mine island ([Iron Island](https://bulbapedia.bulbagarden.net/wiki/Iron_Island)).
  - Fullmoon and Newmoon Islands are forested islets off Canalave.

**Unova (New York; four seasons):**
- **The desert:** the Desert Resort, with the Relic Castle half-buried in the sand.
- **The forests:** Pinwheel Forest and Lostlorn Forest.
- **The Icirrus marsh:**
  - The Moor of Icirrus and Route 8 are marshes with puddles. They freeze in winter (April, August and December in-game), and
    hail and blizzards are common there
    ([Moor of Icirrus](https://bulbapedia.bulbagarden.net/wiki/Moor_of_Icirrus),
    [Unova Route 8](https://bulbapedia.bulbagarden.net/wiki/Unova_Route_8),
    [Season](https://bulbapedia.bulbagarden.net/wiki/Season_(game_mechanic)),
    [Serebii](https://serebii.net/pokearth/unova/mooroficirrus.shtml)).
- **The mountains and the north:** Twist Mountain is a rocky mine mountain. Dragonspiral Tower stands in the cold north.
  Chargestone Cave is a crystal cave.
- **The north-east:**
  - Giant Chasm, between Routes 22 and 23, is a crater with a forest (Crater Forest), snowy in winter
    ([Giant Chasm](https://bulbapedia.bulbagarden.net/wiki/Giant_Chasm)).
  - Route 22 is hills and plateaus ([Unova Route 22](https://bulbapedia.bulbagarden.net/wiki/Unova_Route_22)).
- **The east coast:** Route 13, from Lacunosa to Undella, is Unova's longest route: a beach with sandbars and seaside
  cliffs ([Unova Route 13](https://bulbapedia.bulbagarden.net/wiki/Unova_Route_13)).

## Comparison tables

Legend:
- *Cobble Regions*: the dominant biomes in the footprint, with their elevation-level range and median.
- **✔**: matches. **~**: acceptable or a judgement call. **✘**: mismatch, with a proposal ID.

### Kanto

| Place | Games | Cobble Regions now | Match |
|---|---|---|---|
| Viridian Forest | dense leafy forest | forest 94% · lv 1–2 | ✔ |
| Route 1 / Pallet | open grass | plains · lv 0–1 | ✔ |
| Mt. Moon | rocky mountain | rocky_mountains 83% at its core, forest on the foot · lv 5–7 | ✔ (snow caps: D3) |
| Rock Tunnel | rocky mountain | rocky_mountains 54%, valley_clearing 24% · lv 1–8 | ✔ (snow caps: D3) |
| Lavender Town | quiet valley town, ghosts | lavender_forest, valley_clearing; `lavender_valley` only 6 tiles | ~ (D4) |
| Cerulean Cave | rock island in water | forested_highlands 46%, forest 23% | ~ |
| Routes 12–15 | sea bridge and coast | water 55%, forest 17% · lv 0 | ✔ |
| Cycling Road (16–18) | long coastal downhill road | plains 56%, forest 22% · lv 0–1 | ~ |
| Safari Zone | grass with ponds | savanna 88%, swamp 11% (9 tiles) | ✔ but small (C5) |
| Fuchsia | coastal town | plains town in swamp ring | ~ (judgement call) |
| Seafoam Islands | twin icy islands | **open sea**, no island | ✘ A1 |
| Cinnabar | volcanic island | volcanic peaks 4% of the ring; town fills it | ~ |
| Mt. Ember (Sevii) | volcano islet | volcanic_peaks 52% · lv 2–6 | ✔ |
| Victory Road / Indigo | rocky ridge, plateau | rocky_mountains 52%, meadow plateau · lv 4–8 | ✔ |

### Johto

| Place | Games | Cobble Regions now | Match |
|---|---|---|---|
| Route 29–31 / Cherrygrove | grass and woods by the sea | forest 78%, cherry grove | ✔ / ~ |
| Ilex Forest | dark forest | dark_forest 71% | ✔ |
| National Park | lawns, flowers | forest, blooming_plateau, birch | ✔ |
| Ruins of Alph | grassy field | shrubland 100% | ✔ |
| Mt. Mortar | big rock mountain, waterfalls | forested_highlands 54% with stony peaks · lv 5–6 | ~ (D5) |
| Lake of Rage | lake in wooded hills | forest 47%, forested_highlands, cold shrubland, taiga · lv 3–8 | ✔ |
| Ice Path | frozen pass | snowy_slopes on the crest, highlands below | ✔ |
| Mt. Silver | snowy peak | jagged_peaks 26%, snowy_slopes 27%, forested_highlands 33% · lv 8 median | ✔ (B1 adds grove below the snow) |
| Blackthorn / Dragon's Den | mountain town | rock all round · lv 3–9 | ✔ |
| Cianwood + Routes 47–48 | island, two-level sea cliffs | windswept_hills · lv 0–6 | ✔ |
| Johto Safari Zone | many habitats | orchid_swamp 100% (the savannah and desert fixes now fall on the sea and coast: 1 and 0 tiles) | ✘ A2 |
| North of Ecruteak | no game landmark | bryce_canyon, yosemite_cliffs, sakura_valley strip | ~ (kept judgement call) |

### Hoenn

| Place | Games | Cobble Regions now | Match |
|---|---|---|---|
| Petalburg Woods | dense dim woods | dark_forest 72% | ✔ |
| Routes 101–103 | grass, tropical | birch_forest 34% | ~ (D6) |
| Route 111 desert | desert, sandstorm | desert 96% | ✔ |
| Route 111 south (pond) | grass, rocks, the only pond | desert and desert canyon | ~ → B (lush desert) |
| Mt. Chimney east flank | volcano and ash | **desert 48%** at levels 5–9 | ✘ A3 |
| Route 113 / Fallarbor | ash on grass | ashen_savanna 52% | ✔ |
| Route 114–115 | grassy and rocky, river, beach | **ashen_savanna, volcanic_crater** (smoothing spill) | ✘ A4 |
| Rusturf ridge | plain rock | volcanic_crater (the fix was undone by the altitude rule) | ✘ A5 |
| Lavaridge | hot-spring town | volcanic_crater stand-in, volcanic peaks | ✔ |
| Route 118 | grassy coast, river mouth | jungle, savanna slopes, cloud forest | ~ (B: mangrove) |
| Route 119 / Weather Institute | rainforest, river | jungle, rocky jungle, amethyst rainforest | ✔ |
| Fortree / Route 120–121 | rainforest | rocky jungle, jungle | ✔ |
| Route 123 | grass, berry garden | cloud_forest 45% | ~ |
| Mt. Pyre | tall misty mountain | **forest islet at lv 1** | ✘ C2 |
| Safari Zone | grassland | savanna 44% (4 land tiles) | ~ (C5) |
| Sootopolis | crater city | caldera ring | ✔ |
| Mossdeep | tropical island | bamboo jungle 5% | ✔ |
| Ever Grande | island with waterfalls and cliffs | lush_valley · lv 0–3 | ~ (D7) |

### Sinnoh

| Place | Games | Cobble Regions now | Match |
|---|---|---|---|
| Snowpoint, Acuity, Routes 216–217 | deep snow | snowy plains, taiga, slopes, shield, glacial chasm · lv 1–8 | ✔ |
| Mt. Coronet | rock, snowy north | rocky_mountains, ice spikes and frozen peaks up north at lv 7–8 | ✔ |
| Spear Pillar | summit ruins | rocky_mountains 57%, windswept_gravelly_hills 28% · lv 9 | ✔ |
| Eterna Forest | dense dark forest | **forest 91%**, dark 8% | ✘ A6 |
| Old Chateau | haunted mansion in the forest | forest, spruce | → B (pale garden) |
| Floaroma | flower fields | **taiga 44%** round the town | ✘ A7 |
| Oreburgh | mining town, south | **siberian_grove** (snowy) 31% of the ring · lv 3–7 | ✘ A8 |
| Great Marsh, Route 212 south | marsh | swamp and orchid swamp at lv 0–1 | ✔ |
| Lake Valor / Verity | resort lake / woods | meadow and swamp / old-growth pine | ✔ |
| Route 213 | sandy beach | birch_taiga 43%, meadow | ~ (D8) |
| Iron Island | rocky mine island | **2 plains tiles and coast** | ✘ A5 / C3 |
| Battle Zone west (Routes 225, Survival Area, Fight Area) | rugged mountain path, woods | **sparse_jungle 29%, jungle 18%, lush_valley** | ✘ A9 |
| Route 227 / Stark Mountain | ash, volcano | ashen_savanna, volcanic_peaks | ✔ |
| Route 228 | sandstorm desert, oasis pools | desert (8 land tiles) | ✔ small → B (red oasis) |
| Route 229 / Resort Area | lush seaside, palms | forest, sparse jungle | ✔ |
| Fullmoon / Newmoon Islands | forested islets | Fullmoon: open sea (sea structure); Newmoon: forest islet | ~ → B (moonlight) |

### Unova

| Place | Games | Cobble Regions now | Match |
|---|---|---|---|
| Desert Resort / Relic Castle | desert | desert 57%, ancient_sands 35% | ✔ |
| Pinwheel Forest | dense forest | dark_forest 85% | ✔ |
| Lostlorn Forest | thick forest | dark_forest 100% (12 tiles) | ✔ |
| Icirrus / Route 8 / Moor | lowland marsh, frozen in winter | swamp 26–35% at **lv 2–7**, spruce taiga 47% on Route 8, **0 pools** | ✘ A10 / C1 |
| Twist Mountain | rocky mine mountain | **forested_highlands 39%**, rocky 19% | ✘ A11 |
| Dragonspiral Tower | cold grassland | taiga, ice marsh | ✔ |
| Chargestone Cave (Route 6) | crystal cave | old-growth spruce over it | ~ → B (amethyst canyon) |
| Giant Chasm | crater forest, snowy in winter | forest 64%, dappled 15% · lv 1–6 | ~ (D9) |
| Route 13 / Undella | beaches, sandbars, sea cliffs | **forest 50%, dappled_forest 35%**; Undella flower_forest | ✘ A12 |
| Village Bridge | river village | birch forest, plains | ✔ |
| Reversal Mountain / Lentimas | volcano | volcanic_peaks | ✔ |

## Coverage

### Available overworld land biomes (91)

- **Vanilla 1.21.1 (36):**
  - **Grass and forest:** plains, sunflower_plains, meadow, forest, flower_forest, birch_forest, old_growth_birch_forest,
    dark_forest, cherry_grove.
  - **Conifers:** taiga, old_growth_pine_taiga, old_growth_spruce_taiga.
  - **Warm:** savanna, savanna_plateau, windswept_savanna, jungle, sparse_jungle, bamboo_jungle, desert, badlands,
    wooded_badlands, eroded_badlands.
  - **Wet:** swamp, mangrove_swamp.
  - **Windswept:** windswept_hills, windswept_gravelly_hills, windswept_forest.
  - **Snow and peaks:** snowy_plains, snowy_taiga, ice_spikes, grove, snowy_slopes, frozen_peaks, jagged_peaks, stony_peaks.
  - **Islands:** mushroom_fields.
- **VanillaBackport (2):** pale_garden, dappled_forest.
- **Terralith, after COBBLEVERSE's replacements (53):** alpine_grove, alpine_highlands, amethyst_canyon, amethyst_rainforest,
  ancient_sands, arid_highlands, ashen_savanna, birch_taiga, blooming_plateau, blooming_valley, brushland, bryce_canyon,
  caldera, cloud_forest, cold_shrubland, desert_canyon, desert_oasis, forested_highlands, glacial_chasm, hot_shrubland,
  ice_marsh, lavender_forest, lavender_valley, lush_desert, lush_valley, mirage_isles, moonlight_grove, moonlight_valley,
  orchid_swamp, red_oasis, rocky_jungle, rocky_mountains, sakura_grove, sakura_valley, sandstone_valley, savanna_slopes,
  shield, shrubland, siberian_grove, siberian_taiga, snowy_badlands, snowy_cherry_grove, snowy_shield, steppe,
  temperate_highlands, valley_clearing, volcanic_crater, volcanic_peaks, white_cliffs, wintry_forest, wintry_lowlands,
  yosemite_cliffs, yosemite_lowlands.
- **Replaced by `biome_replacer`, so not available (24 land, plus the 4 skylands):**
  - Every key of `REPLACED` in the converter.
  - Some replacement targets are odd: alpha islands and yellowstone become `mushroom_fields`, gravel desert and rocky shrubland
    become `pale_garden`, snowy maple forest becomes `ice_spikes`.
- **Others:**
  - `cobbleregions:city` is placed by Java over the 13 city builds: Celadon, Saffron, Goldenrod, Rustboro, Slateport, Mauville,
    Lilycove, Jubilife, Hearthome, Veilstone, Castelia, Nimbasa and Opelucid.
  - `cobblemonraiddens:raid_den`, `lumymon:*` and `legendarymonuments:distortion_world_biome` belong to other dimensions or
    structures; they are not overworld surface biomes.
- **Not in the matrices by design:**
  - **Oceans:** the 9 vanilla oceans, chosen by `climateOcean`.
  - **Beaches:** beach, snowy_beach, stony_shore and terralith:gravel_beach stay natural (since 2026-12-08 the kind of
    beach follows the coast's climate: `StateBiomes.climateShore`, TASKS L-08).
  - **Rivers:** river and frozen_river are forced on Cobble Regions' own channels.
  - **Caves:** dripstone, lush, deep_dark, sulfur (backport) and the 6 surviving Terralith caves stay natural.
  - **Unused by Cobble Regions' own code:** `terralith:deep_warm_ocean` and `terralith:warm_river` (D10).

All 91 are already in the atlas legend (`region-plans.json` → `biomes`), so every proposal below is a valid `BIOME_FIXES` or
`LAND_EXTENSIONS` target. **No `LEGEND` change is needed.**

### Present: 80. Missing: 11

| Biome | Tiles (KJ / Hoenn / Sinnoh / Unova) | Status |
|---|---|---|
| minecraft:badlands | 0 | **missing** |
| minecraft:grove | 0 (the altitude rule removed Johto's 6 tiles: grove → shrubland) | **missing** |
| minecraft:mangrove_swamp | 0 (the Route 229 fix removed the last tile) | **missing** |
| minecraft:mushroom_fields | 0 (the Petalburg Woods fix removed it) | **missing** |
| minecraft:pale_garden | 0 | **missing** |
| terralith:amethyst_canyon | 0 (the Central Kanto routes fix removed it) | **missing** |
| terralith:hot_shrubland | 0 | **missing** |
| terralith:lush_desert | 0 (the Desert Resort fix removed it) | **missing** |
| terralith:moonlight_grove | 0 (the Central Kanto routes fix removed it) | **missing** |
| terralith:moonlight_valley | 0 (the Central Kanto routes fix removed it) | **missing** |
| terralith:red_oasis | 0 (the Route 111 fix removed it) | **missing** |

**Specks under 16 tiles** (present, but barely visible in the world):

| Tiles | Biomes |
|---|---|
| 1 | windswept_forest (KJ), dappled_forest (KJ; Unova has 16), arid_highlands (Unova), sandstone_valley (Unova), snowy_badlands (Sinnoh, next to Eterna), orchid_swamp (Hoenn) |
| 2–3 | eroded_badlands 2 (Nimbasa), desert_oasis 3 |
| 4–9 | stony_peaks 4 (KJ), alpine_highlands 5, alpine_grove 5, bamboo_jungle 5, snowy_taiga 5 (KJ), lavender_valley 6, snowy_shield 6, taiga 7 (KJ), savanna_plateau 7, windswept_savanna 7, caldera 8, mirage_isles 8, volcanic_crater 9, ashen_savanna 9 (Sinnoh) |

The full per-biome counts are reproducible with the matrix and legend (see "How the numbers were made" at the end).

## Proposal

Each item gives the change, why, and the exact mechanism. Shapes are in the region's atlas units, as in the existing
tables. Tile counts are measured without the edge jitter, so expect ±20%.

### Two general fixes (do these first)

- **G1. Re-scale the small fixes.** The tables were tuned at 12 tiles per unit.
  - Every fix that now hits fewer than 16 land tiles should be enlarged so that it covers its game place at 6 tiles per unit.
  - Small items need to be at least about 0.35 × 0.35 units, and their footprint must land on land rather than on coast.
  - The items are listed under A, B and C below.
  - A cheap safeguard: have `apply_biome_fixes` add a warning to the report when a fix changes fewer than
    `SMOOTHING['min_patch'] × (tpu/REF_TPU)²` tiles (16 at normal scale).
- **G2. Low-lying fixes must not target `HIGH_BIOMES`.**
  - The altitude rule runs after the fixes and resets anything below its band. That is how Iron Island, the Rusturf ridge and
    Seafoam were lost.
  - Either pick targets that are allowed low: `minecraft:windswept_gravelly_hills`, `minecraft:windswept_hills`,
    `terralith:shield`, `minecraft:ice_spikes`, `minecraft:snowy_plains`.
  - Or add an option, `'allow_low': True`, that `apply_altitude_rule` honours through `lm.fix_protect`. That is a small new
    feature. The proposals below use the first route.

### A. Clear mismatches with the games

| # | Change | Mechanism (copy-ready) |
|---|---|---|
| A1 | **Seafoam Islands:** two small icy islands on Route 20, between Fuchsia and Cinnabar. At present there is open sea over the cavern. | Two `LAND_EXTENSIONS`:<br>`('Kanto', 'Seafoam Islands west', ('ellipse', 2.55, 6.6, 0.22, 0.2), 'minecraft:ice_spikes', {'level': 2})`<br>`('Kanto', 'Seafoam Islands east', ('ellipse', 2.98, 6.62, 0.22, 0.2), 'minecraft:ice_spikes', {'level': 2})`<br>`ice_spikes` is cold but not in `HIGH_BIOMES`. This is a deliberate exception to "cold only up high", because the games make Seafoam icy.<br>The islets are small, so `climateOcean` keeps the sea round them lukewarm.<br>Use `frozen_peaks` only together with C3's step option, which lets the islet reach level 7. |
| A2 | **Johto Safari Zone:** HGSS has many habitat areas. Make the northern half savannah, keep the southern orchid swamp, and add a small desert corner. | Replace the two existing entries. Both now fall on the sea and coast.<br>`('Johto', 'Johto Safari Zone savannah', ('poly', [(-0.25, 3.8), (0.3, 3.8), (0.3, 4.3), (-0.25, 4.3)]), {'terralith:orchid_swamp': 'minecraft:savanna'}, {})`: rows 28–30, cols 4–6.<br>`('Johto', 'Johto Safari Zone desert', ('ellipse', 0.5, 4.1, 0.15, 0.15), 'minecraft:desert', {})`: rows 29–30, cols 7–8.<br>The swamp keeps row 31 and south. The Safari Zone has about 15 land tiles, so expect roughly 7 savanna, 3 desert and 5 swamp. |
| A3 | **Mt. Chimney's east flank:** the desert creeps up the volcano. In the games the slope down from Route 112 and Jagged Pass is ashy. | `('Hoenn', 'Mt. Chimney east flank', ('poly', [(2.9, 1.8), (3.6, 1.8), (3.6, 2.8), (2.9, 2.8)]), {'minecraft:desert': 'terralith:ashen_savanna'}, {'min_level': 5})`<br>About 12 tiles. The Route 111 desert keeps everything below level 5. |
| A4 | **Routes 114–115:** grassy, rocky routes with a river. Ash and volcanic crater spilled there during smoothing. | `('Hoenn', 'Route 114 grass', ('poly', [(0.3, 1.3), (1.55, 1.3), (1.55, 2.05), (2.2, 2.1), (2.2, 3.1), (0.3, 3.1)]), {'terralith:ashen_savanna': 'terralith:hot_shrubland', 'terralith:volcanic_crater': 'terralith:hot_shrubland'}, {})`<br>About 21 tiles. This also places a **missing biome** (B).<br>Add Route 114 to `SMOOTHING['protect']` so ash can't spill back. |
| A5 | **Dead rock fixes (Rusturf ridge, Iron Island):** both were undone by the altitude rule (G2). | Rusturf: change the targets of the existing entry to `'minecraft:windswept_hills'`.<br>Iron Island: `('Sinnoh', 'Iron Island rock', ('ellipse', 1.17, 4.1, 0.3, 0.3), {'*': 'minecraft:windswept_gravelly_hills'}, {'beach': True})`.<br>Then raise the island (C3). |
| A6 | **Eterna Forest:** dense and dark in the games; now 91% plain forest. | `('Sinnoh', 'Eterna Forest', ('ellipse', 2.2, 5.27, 0.55, 0.45), {'minecraft:forest': 'minecraft:dark_forest', 'minecraft:old_growth_spruce_taiga': 'minecraft:dark_forest', 'minecraft:birch_forest': 'minecraft:dark_forest'}, {'max_level': 5})`<br>About 28 tiles. Then B5 carves the Old Chateau corner out of it. |
| A7 | **Floaroma:** flower fields round the town; taiga now. | `('Sinnoh', 'Floaroma meadow', ('ellipse', 2.05, 6.1, 0.5, 0.4), {'minecraft:taiga': 'minecraft:flower_forest', 'terralith:valley_clearing': 'minecraft:flower_forest', 'minecraft:old_growth_spruce_taiga': 'minecraft:flower_forest'}, {})`<br>About 9 tiles, which join the existing sunflower plains.<br>Alternative target: `minecraft:sunflower_plains`, for open fields with no trees. |
| A8 | **Oreburgh rim:** a snowy grove in the warm south, below Mt. Coronet. Route 207 and the mine country are bare rock. | Two entries over the same shape, `('poly', [(3.4, 7.6), (4.2, 7.6), (4.2, 8.5), (3.4, 8.5)])`:<br>`{'terralith:siberian_grove': 'terralith:rocky_mountains'}` with `{'min_level': 5}`<br>`{'terralith:siberian_grove': 'terralith:shield'}` with `{'max_level': 4}`<br>About 14 tiles. |
| A9 | **Battle Zone west (Route 225, Survival Area, Fight Area):** jungle in Sinnoh's cold north-east. The games show a rugged, wooded mountain path. | `('Sinnoh', 'Route 225 woods', ('poly', [(6.1, 1.8), (7.2, 1.8), (7.2, 2.95), (6.1, 2.95)]), {'minecraft:jungle': 'minecraft:forest', 'minecraft:sparse_jungle': 'minecraft:old_growth_pine_taiga', 'terralith:lush_valley': 'terralith:valley_clearing'}, {})`<br>About 30 tiles. The y limit of 2.95 keeps it off the Route 229 forest fix, so the palms and lushness of Route 229 and the Resort Area stay. |
| A10 | **Icirrus marsh and the Moor:** a marsh on low ground. Now swamp lies on slopes up to level 7, Route 8 is spruce taiga, and there are no pools. | 1. Fix the elevation first (C1).<br>2. Then widen the existing `'Icirrus marsh and Route 8'` fix and add `'minecraft:old_growth_spruce_taiga': 'minecraft:swamp'` to it. Keep `{'max_level': 3}` so the swamp stays on flat ground.<br>3. Enlarge `'Icirrus winter fringe'` to `('ellipse', 3.4, 2.2, 0.5, 0.2)`. At 3 tiles it is invisible. |
| A11 | **Twist Mountain:** a rocky mine mountain; now it is mostly forested highlands. | `('Unova', 'Twist Mountain rock', ('ellipse', 3.1, 3.2, 0.6, 0.45), {'terralith:forested_highlands': 'terralith:rocky_mountains'}, {'min_level': 6})`<br>About 8 tiles flip, and the mountain ends at about 85% rock.<br>The protect entry already exists. |
| A12 | **Route 13 / Undella:** beaches, sandbars and sea cliffs; now forest and dappled forest run to the shore. | Needs a small new option, **F3 `coast_within`**:<br>`('Unova', 'Route 13 beaches', ('poly', [(8.2, 2.6), (10.2, 2.6), (10.2, 4.4), (8.2, 4.4)]), {'minecraft:forest': 'minecraft:beach', 'minecraft:dappled_forest': 'minecraft:beach', 'minecraft:flower_forest': 'minecraft:beach'}, {'max_level': 1, 'coast_within': 2})`<br>plus a second entry, the same but `{'min_level': 2, 'max_level': 4, 'coast_within': 3}` → `minecraft:windswept_hills` for the grassy sea cliffs.<br>`minecraft:beach` is in the atlas legend. |

### B. Missing biomes (11)

| # | Biome | Where (game place) | Why it fits | Mechanism |
|---|---|---|---|---|
| B1 | `minecraft:grove` | **Mt. Silver**, levels 6–7, under the snow line | Snowy conifers just below snowy slopes, on Johto's cold north-east side. Allowed at level 5 or higher by `HIGH_BIOMES`. | `('Johto', 'Mt. Silver groves', ('poly', [(7.3, 2.95), (8.0, 2.9), (8.8, 3.0), (8.8, 4.5), (7.3, 4.5)]), {'terralith:forested_highlands': 'minecraft:grove', 'terralith:rocky_mountains': 'minecraft:grove'}, {'min_level': 6, 'max_level': 7})`. About 17 tiles. |
| B2 | `terralith:hot_shrubland` | **Routes 114–115** | Warm, dry grass and rock, between ash and coast. | A4. |
| B3 | `terralith:lush_desert` | **Route 111 south**: the pond by the Winstrate house, between Mauville and the desert | Sand with grass and water: the green edge of the desert. | `('Hoenn', 'Route 111 south', ('poly', [(3.35, 2.85), (4.15, 2.85), (4.15, 3.35), (3.35, 3.35)]), {'minecraft:desert': 'terralith:lush_desert', 'terralith:desert_canyon': 'terralith:lush_desert', 'terralith:white_cliffs': 'terralith:lush_desert'}, {'max_level': 3})`. About 11 tiles; grows to 16 with smoothing's regrowth. |
| B4 | `terralith:red_oasis` | **Route 228**: sandstorm desert "with oasis pools and small patches of grass", under Stark Mountain | Oases in sand; the red tint reads as volcanic dust from Stark Mountain. | Change the existing `'Route 228 desert'` target to `'terralith:red_oasis'`. Enlarge its shape to `('poly', [(7.6, 2.0), (8.4, 1.95), (8.4, 3.0), (7.7, 3.05)])`.<br>Desert stays in Hoenn and Unova. If plain desert should stay here, make only the southern half red oasis instead. |
| B5 | `minecraft:pale_garden` | **Old Chateau**, the haunted mansion in Eterna Forest's east | Pale, ghostly wood round the ghost house. | `('Sinnoh', 'Old Chateau grounds', ('ellipse', 2.45, 5.4, 0.35, 0.3), 'minecraft:pale_garden', {'max_level': 5})`, listed after A6. About 12 tiles.<br>Note: the creaking spawns there at night (VanillaBackport). |
| B6 | `minecraft:mangrove_swamp` | **Route 118's west shore**, where Route 119's river reaches the sea | Tropical, rainy river mouth. | `('Hoenn', 'Route 118 mangroves', ('ellipse', 4.85, 3.55, 0.3, 0.4), {'*': 'minecraft:mangrove_swamp'}, {'max_level': 1})`. About 12 tiles.<br>Alternative: Route 229's seaside palms in the Battle Zone, where the atlas had mangrove. |
| B7 | `terralith:amethyst_canyon` | **Chargestone Cave crags**, Route 6, at the north end near Mistralton | The crystal cave's outcrops; amethyst for its glowing stones. | `('Unova', 'Chargestone crags', ('ellipse', 4.6, 2.15, 0.45, 0.35), {'minecraft:old_growth_spruce_taiga': 'terralith:amethyst_canyon'}, {})`. About 17 tiles. |
| B8 | `terralith:moonlight_grove` | **Fullmoon Island** off Canalave (Cresselia) | A moon-themed forest island. | A new islet: `LAND_EXTENSIONS ('Sinnoh', 'Fullmoon Island', ('ellipse', 0.3, 0.45, 0.35, 0.3), 'terralith:moonlight_grove', {'level': 3})`. That is open sea at rows 6–9, cols 5–8, clear of Newmoon. About 12 tiles.<br>The `cobbleverse:fullmoon_island` sea structure was placed 5 tiles from its atlas spot (0.25, 0.75). Check its final tile and shift the islet beside it, not on top of it. |
| B9 | `terralith:moonlight_valley` | **Newmoon Island** (Darkrai) | The dark islet's clearing; pairs with B8. | `('Sinnoh', 'Newmoon Island', ('ellipse', 0.8, 1.3, 0.4, 0.5), {'*': 'terralith:moonlight_valley'}, {'beach': True})`. About 10 tiles: a deliberate speck under the 16-tile tiny rule.<br>To keep Newmoon as dark forest instead, put moonlight_valley on Fullmoon's clearing. |
| B10 | `minecraft:badlands` | **Desert Resort rim**: the rocky outcrops round the resort, where it meets Route 4 | Hard, rocky desert edge round the sand. | Change the existing `'Desert Resort rim'` mapping to `{'minecraft:eroded_badlands': 'minecraft:badlands', 'terralith:brushland': 'minecraft:badlands', 'terralith:desert_canyon': 'minecraft:badlands'}`. About 15 tiles.<br>Alternative: Hoenn's Route 111 rock edges, now desert canyon. |
| B11 | `minecraft:mushroom_fields` | **No game location.** Compromise: a Sevii-style outlying islet in Kanto's southern sea, near Mt. Ember and Birth Island. Themed on Three Isle's Berry Forest. | Vanilla's own "remote island" biome. It suits an outlying islet and nowhere on the mainland. It has no hostile mobs. | `LAND_EXTENSIONS ('Kanto', 'Mushroom isle', ('ellipse', 2.4, 7.95, 0.35, 0.3), 'minecraft:mushroom_fields', {'level': 2})`. That is about row 53, col 73: south of Seafoam, well clear of Mt. Ember (row 51, col 65) and Birth Island (row 52, col 59). Check that it is open sea. About 12 tiles. |

**`deep_dark`** (a cave biome, the other genuine misfit): **Turnback Cave** under Mt. Coronet, the gate to the Distortion World. That
needs a new feature, **F5 `CAVE_BIOMES`**: (region, label, shape, biome, Y range). It would be honoured in
`CobbleRegionsState.overrideBiome`, which currently keeps `#c:is_cave` natural. Ancient Cities need the biome. See D11.

### C. Topography and elevation

| # | Change | Mechanism |
|---|---|---|
| C1 | **Icirrus wetland.** The marsh tiles sit at levels 2–7 and got 0 pools. | 1. Check why the lowered ground didn't survive: compare `lm.elev` after `apply_elevation_fixes` with the final file. The report says "37 lowered", yet the matrix shows levels 2–5 at the marsh core.<br>2. Then widen the shape to `('poly', [(2.85, 2.15), (4.45, 2.15), (4.5, 3.0), (2.85, 3.0)])`, keeping `keep_biomes: ['terralith:rocky_mountains']` for Twist Mountain, and set `'pools': (5, 20, 40)`.<br>3. Icirrus town goes to level 1, as Pastoria does. |
| C2 | **Mt. Pyre** should be a peak, not a level-1 islet. | New option, **F2 `'step'`**, for `LAND_EXTENSIONS`: levels gained per tile from the coast (default 1).<br>Then `('Hoenn', 'Mt. Pyre', ('ellipse', 4.92, 5.08, 0.4, 0.4), 'terralith:rocky_mountains', {'level': 7, 'step': 3})`. It peaks at about Y 180 within 3 tiles.<br>The existing `level` raise lifts the old islet to meet it, and the `crown_cemetery` structure stays at its landmark.<br>Alternative: keep the forest on the lower slopes and add a `BIOME_FIXES` with `{'min_level': 5}` for the rock. |
| C3 | **Iron Island** and, optionally, **Seafoam**: raise them as rocky or icy islets. | Iron Island: `LAND_EXTENSIONS ('Sinnoh', 'Iron Island', ('ellipse', 1.17, 4.1, 0.35, 0.3), 'minecraft:windswept_gravelly_hills', {'level': 4, 'step': 2})`.<br>With F2, Seafoam can use `{'level': 7, 'step': 3}` and `frozen_peaks`, which keeps cold strictly up high. |
| C4 | **Mt. Chimney east flank.** | No height change; A3 handles the biome. Listed here only to record that the volcano's shape stays as it is. |
| C5 | **The Safari Zones are small** (Kanto 9 tiles, Hoenn 4 land tiles). | Enlarge the shapes: Kanto `('ellipse', 3.75, 5.1, 0.45, 0.4)`, Hoenn `('ellipse', 5.75, 2.13, 0.5, 0.3)`. Biome only; no height change. |

### D. Nice to have

| # | Item | Mechanism |
|---|---|---|
| D1 | **Specks into patches:**<br>– grow `lavender_valley` round Lavender Town (6 tiles now);<br>– grow `arid_highlands` and `desert_oasis` on the Desert Resort rim (1 and 3 tiles);<br>– move `snowy_badlands` from its 1 tile by Eterna to Mt. Coronet's snowy north face. | Lavender: `BIOME_FIXES ('Kanto', 'Lavender valley', ('ellipse', 5.75, 3.0, 0.45, 0.35), {'terralith:valley_clearing': 'terralith:lavender_valley'}, {})`.<br>Desert Resort: split the B10 rim between badlands and arid_highlands.<br>Coronet north face: `{'min_level': 7}` over the Route 216 side. |
| D2 | **The Eterna snowy-badlands speck and the wintry lowlands at levels 3–4** just north of Eterna (rows 26–30). | Map `wintry_lowlands` to `terralith:birch_taiga` below level 5 in a poly at about x 2.6–3.6, y 3.4–4.2. That keeps the snow above level 5 (the "cold only up high" rule). |
| D3 | **Snow caps on Kanto's Mt. Moon, Rock Tunnel and Victory Road** (seen in the render). Not snowy in the games. | At levels 7 and above, in those three places, map `terralith:rocky_mountains` to `minecraft:stony_peaks` (temperature 1.0, no snow). Optional: "mountains as they are" is the user's call. |
| D4 | **Lavender Town's surroundings.** | D1 covers it. |
| D5 | **Mt. Mortar** is a moderate highland at levels 5–6; in the games it is a big mountain. | Leave the height ("mountains as they are"). Optionally put rock at levels 6 and above: `BIOME_FIXES ('Johto', 'Mt. Mortar', ('ellipse', 4.6, 2.2, 0.4, 0.35), {'terralith:forested_highlands': 'terralith:rocky_mountains'}, {'min_level': 6})`. |
| D6 | **Routes 101–103** have temperate birch in tropical Hoenn. | Map `minecraft:birch_forest` to `minecraft:forest` or `minecraft:plains` in a poly round Littleroot, Oldale and Route 102. |
| D7 | **Ever Grande / Hoenn Victory Road** is flat (levels 0–3); in the games it is cliffs and waterfalls. | F2 `step` on a `LAND_EXTENSIONS` covering the island's east half, `{'level': 5, 'step': 2}`. |
| D8 | **Route 213 is a sandy beach** in the games. | The F3 `coast_within` beach fix (as in A12) over Route 213 east of Pastoria, `{'max_level': 1, 'coast_within': 2}`. |
| D9 | **The Giant Chasm crater.** | A new ELEVATION_FIXES mode, `'bowl'` (a rim at level 5, the floor at level 2). Optionally `wintry_forest` on the floor, for Kyurem's cold. |
| D10 | **The two Terralith water biomes Cobble Regions never uses.** | Java: let `climateOcean` pick `terralith:deep_warm_ocean` for deep warm sea (Hoenn). Let the river channels use `terralith:warm_river` where the land temperature is 0.95 or more. |
| D11 | **Cave biomes under game caves.** | F5 `CAVE_BIOMES`: deep_dark under Turnback Cave, sulfur_caves under Fiery Path / Mt. Chimney, lush_caves under Route 119, ice under the Ice Path and Seafoam (Terralith frostfire is replaced, so use the natural stand-in). |

### New features this needs

| ID | Feature | Size |
|---|---|---|
| F2 | `LAND_EXTENSIONS` option `'step'` (levels per tile from the coast) | about 2 lines in `apply_land_extensions` (`min(raise_to, dist·step)`) |
| F3 | `BIOME_FIXES` option `'coast_within': n` (only tiles within n tiles of water) | a distance-to-water map in `apply_biome_fixes` |
| G1 | a warning in the report for fixes under 16 tiles | about 2 lines |
| G2 (optional) | `'allow_low'`, honoured by `apply_altitude_rule` | about 3 lines |
| F5 | `CAVE_BIOMES` (Java plus a converter table) | larger; D only |

### Suggested order

1. G1 and G2.
2. A1–A12.
3. B1–B11. Most of them reuse the A shapes.
4. C1–C3.
5. Re-run the converter and check `conversion-report.md`:
   - the biome list now has 91 of 91;
   - no fix is under 16 tiles;
   - the smoothing flags.
6. Then D, as wanted.

## How the numbers were made

The analysis scripts live in the session scratchpad, not in the repository.

1. Read the matrices with `cobbleregions.json` → `legend` (`t:` codes are towns, `~` coast, `.` water).
2. Pair them with `.elevation.txt` and `.places.json`.
3. Count tiles per biome.
4. Measure place footprints:
   - town cells plus a ring;
   - route paths ±1;
   - landmark, cave and cavern cells plus a ring;
   - the atlas-unit shapes of the existing tables, without jitter.

`docs/research/biome-audit.md` used 12 tiles per unit, so its percentages differ from these, which are at 6 tiles per unit.
