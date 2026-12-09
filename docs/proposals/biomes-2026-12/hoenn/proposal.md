# Hoenn biome map proposal (2026-12-08)

Rounds 1 and 2 of this proposal are applied in `regions/source/region-plans.json`. Round 2 added the maintainer's
three answers of 2026-12-08: more plain sand, plains on Routes 101–103 and 110, and a smaller Mirage Island. This
round adds two more requests:
- Lush desert comes back as one patch where the Route 111 desert meets Route 119's jungle.
- Plain jungle gets Route 119 back. The amethyst rainforest moves to the Weather Institute's north side, over Fortree's
  hillside, and rocky jungle moves to Route 116's hills (Q8).

 `fixes.json` holds the full Hoenn `biomeFixes`, `elevationFixes` and `landExtensions` lists, ready to replace
the current ones. The converted, validated folder is `build/biome-proposals/hoenn/out`. validateRegions passes, the
conversion report's warnings are the same as `regions/atlas`'s, and kanto_johto and sinnoh come out byte-identical
to `regions/atlas`. unova's matrix differs from `regions/atlas`, but only because of the newer Unova 'Desert Resort
lush edge' fix in `region-plans.json`. Converting the unchanged source gives the same `unova.txt`.

![Hoenn, proposed](proposed-full-hoenn.png)

Crops: [Route 111, Mt. Chimney, Route 113](proposed-route-111-desert-mt-chimney-route-113.png),
[Route 119 and Fortree](proposed-route-119-and-fortree.png), [Petalburg Woods](proposed-petalburg-woods.png),
[Sootopolis](proposed-sootopolis.png), [legend](proposed-legend.png). The current renders are the `now-*` files in
`C:\Users\theca\Pictures\Cobble Regions\views\biomes-2026-12-08\`.

## In short

- **Hoenn is warm all over.** The temperate leftovers go (birch, meadow, sunflower plains, shrubland, windswept hills).
- **Six warm biomes that only Hoenn can host get one patch each (15–18 tiles), placed where Minecraft puts them**
  (coverage round, 2026-12-08):
  - amethyst rainforest round the Weather Institute;
  - bamboo jungle as a grove inside Route 119's jungle (moved there for Q7);
  - savanna plateau on the hills west of Lavaridge and Jagged Pass;
  - savanna slopes on Route 112's south slope;
  - desert canyon on the Route 111 desert's north rim;
  - bryce canyon on its west rim, at Mt. Chimney's foot.
- **The Route 111 desert area is mostly plain sand:** 22 → 40 tiles of desert, with three edges:
  - a rock rim of desert canyon (15) on the north;
  - one of bryce canyon (16) on the west, at Mt. Chimney's foot;
  - a green rim of lush desert (16) on the east, where the sand meets Route 119's jungle.

  It runs from Mt. Chimney's foot to Route 119's woods and down to Mauville.
- **The open grass on Routes 101–103 and 110 is plains** (41 tiles), as the maintainer chose. Brushland leaves Hoenn;
  Unova still has it.
- **Mirage Island is a 9-tile islet** (was 26), all mirage isles.
- **Route 119 is jungle:** one 24-tile patch from the Weather Institute down to the river mouth and Route 118.
  - Amethyst rainforest (18) covers the Institute's north side: Fortree's hillside and the coast below it.
  - Rocky jungle (19) moves to Route 116's rocky hills.
  - A 16-tile bamboo grove sits inside the jungle, south of the Institute (Q7).
  - Routes 118 (east of the river) and 123 are sparse jungle.
- **Fewer small biomes, and no specks in odd places:**
  - Smoothing regrows every biome left after the fixes to at least 16 tiles. Stray atlas cells grew back far from home:
    mangroves on Route 101, mirage isles on Dewford, stony peaks by Lavaridge.
  - Four whole-region fixes now clear the stray cells first.
  - Ten small named patches are applied after smoothing (`late`), so they stay the size they're drawn: Route 117's
    flowers, the Safari Zone, Mt. Pyre's rock and the six coverage patches.
- Biomes in the region (town tiles and beaches excluded): **33 before → 28 after**, plus blooming valley on the Mauville and
  Verdanturf town tiles.

## Places

Levels are the elevation levels in the output: 0 is the shore and 9 the highest summits. The block coordinates are
patch centres, for checking in game.

| Game place | How it looks in the games | Proposed biome | Levels | Change and why | Source |
|---|---|---|---|---|---|
| Routes 101–103 (Littleroot, Oldale, Route 102 to Petalburg) | open tall grass with trees along the edges; a pond | **plains** on the routes, forest in the woods between (-4290, 5270) | 0–3 | Was forest, birch and savanna cells. **Plains**, as the maintainer chose (Q3): it matches the town tiles and the games' open starting routes. | Bulbapedia: Hoenn Route 101, 102, 103 |
| Petalburg Woods | dense, dim woods | dark forest (-5075, 4895) | 0–1 | unchanged | Bulbapedia: Petalburg Woods |
| Route 104 coast, Petalburg | beach, grass, a flower shop | forest | 0–1 | birch → forest | Bulbapedia: Hoenn Route 104 |
| Route 116 and the Rusturf ridge | wooded, rocky hills; the tunnel runs under them | **rocky jungle, 19 tiles** (-5055, 4480) | 1–4 | Volcanic peaks and crater there were Mt. Chimney spilling west, and the Rusturf ridge was a 4-tile speck of windswept hills. Both became forested highlands in round 1. Rocky jungle now takes these hills: it is a warm, humid hill biome in Minecraft (climate table: peaks to rolling), and it had to leave Fortree's hillside to the amethyst rainforest (Q8). Forested highlands is common in the other regions; two tiles remain on the islet north of Route 115, as before. | Bulbapedia: Hoenn Route 116, Rusturf Tunnel |
| Hills west of Lavaridge and Jagged Pass | dry, warm upland below the volcano, between Route 116's woods and the ash | **savanna plateau, 16 tiles** (-4715, 4415) | 3–6 | New (coverage round). Minecraft puts savanna plateau in warm, dry hills. Takes Route 116's east end (11 forested-highlands tiles) and a few windswept savanna, hot shrubland and ash cells. | Bulbapedia: Jagged Pass |
| Routes 114–115, Meteor Falls | grassy and rocky, a river, rock walls round the falls | hot shrubland; windswept savanna on the hills (-4770, 4190) | 2–7 | unchanged (A4). Low rocky-mountain cells at the falls become windswept savanna; the altitude rule removed them before. | Bulbapedia: Hoenn Route 114, Meteor Falls |
| Route 113 and Fallarbor | volcanic ash all year | **ashen savanna** (-4220, 3955) | 4–7 | Now runs north to the coast; the hills there were hot shrubland and forested highlands specks. | Bulbapedia: Hoenn Route 113, Fallarbor Town |
| Mt. Chimney | volcano, crater with lava | volcanic crater on the summit, volcanic peaks round it (-4265, 4065) | 6–9 | unchanged | Bulbapedia: Mt. Chimney |
| Lavaridge | hot-spring town at Mt. Chimney's foot | **ashen savanna** round the town (levels up to 6) | 3–6 | New ring, from the 2026-12-07 playtest ("Lavaridge should be in/surrounded by ashen savanna"). | playtest note in region-plans.json |
| Jagged Pass and Mt. Chimney's east flank | ash on the slope | ashen savanna from **level 6**; bryce canyon below it on the east side | 6–7 | A3 kept, but from level 6, not 5: the foot of the slope (level 5) is desert, the way Route 111's sand meets Mt. Chimney's cliffs. | Bulbapedia: Jagged Pass, Hoenn Route 111 |
| **Route 111 desert** | sand, constant sandstorm, Desert Ruins, Mirage Tower | **desert, 40 tiles**, one patch (-3725, 4310) | 1–5 | Expanded (see below); the main biome of the Route 111 area (Q4). Locked to one biome, so smoothing can't trade it away. | Bulbapedia: Hoenn Route 111 |
| Route 111 north, by the rest house and the Route 113 turning | rocky ledges and boulders above the sand | **desert canyon, 15 tiles** (-4040, 3910) | 5–7 | Coverage round: the desert's rocky north rim. Brings back the approved "Route 111 rock edges" idea as one patch. Now from level 5 only, so the low sand stays desert (Q4): 12 tiles from the south edge of the Route 113 ash, 3 from the desert. | Bulbapedia: Hoenn Route 111 |
| Route 111's west edge, at Mt. Chimney's foot | where the sand meets the volcano's slope | **bryce canyon, 16 tiles** (-4070, 4295) | 4–7 | Coverage round: eroded rock between the sand and the ash. Minecraft puts bryce canyon in hot hills. Takes the lower part of A3's ash flank (7 tiles) and the desert's upper west edge (9). | Bulbapedia: Hoenn Route 111 |
| Route 111 south | grass and the route's only pond, by the Winstrate house | desert, to Mauville's edge | 1–3 | The old lush-desert edge here (B3) is gone, so the sand reaches Mauville (Q4). Lush desert now sits on the east edge instead. | Bulbapedia: Hoenn Route 111 |
| Route 111's east edge, where the sand meets Route 119's rainforest | the desert gives way to the tall grass and trees of Route 119 | **lush desert, 16 tiles** (-3360, 4470) | 1–2 | Back, at the maintainer's request (2026-12-08), as one block, 4 tiles wide, on the desert-to-jungle edge. Applied after smoothing (`late`). Takes the desert's outer east tiles (8) and the jungle side's first tiles: jungle 5, rocky jungle 2, amethyst rainforest 1. | Bulbapedia: Hoenn Route 111, Route 119 |
| Route 112 south (cable car) | slope with trees and grass under Mt. Chimney | **savanna slopes, 16 tiles** (-4320, 4500); forest and hot shrubland at the edges | 4–7 | New (coverage round): warm mountain slopes below the ash, where Minecraft puts savanna slopes. Takes forest, hot shrubland and the lowest volcanic-peaks and ash cells. Meadow → hot shrubland or forest as before. | Bulbapedia: Hoenn Route 112 |
| Route 117 | flower beds and ponds round the Day Care | flower forest, 7 tiles (-4270, 4735) | 2–4 | small, applied after smoothing | Bulbapedia: Hoenn Route 117 |
| Mauville, Verdanturf | towns | blooming valley (town tiles) | — | unchanged | |
| Route 110, Slateport's hinterland | grass, ponds, the Seaside Cycling Road | **plains** | 0–1 | Savanna plateau → plains: the games show green, not dry, grass. Plains, not brushland, as the maintainer chose (Q3). | Bulbapedia: Hoenn Route 110 |
| Route 118, the river mouth | where Route 119's river reaches the sea | **mangrove swamp, 16 tiles** (-3305, 4855) | 0–1 | B6 kept, now with a single target: the old fix let smoothing replace the mangroves with jungle, and they regrew on Route 101. **Elevation fix** 'Route 118 river mouth': level 0 with 2 shallow pools, so the roots stand in water. | Bulbapedia: Hoenn Route 118 |
| Route 119, Weather Institute | tropical rainforest, extra-tall grass, rain, river and waterfalls | **jungle, 24 tiles**, one patch (-3020, 4720); **bamboo jungle, 16 tiles**, a grove inside it (-2995, 4525); **amethyst rainforest, 18 tiles**, on the Institute's north side (-3165, 4060) | 0–4 | Cloud forest and stray bamboo there → jungle. Amethyst rainforest (yes to Q2) first sat south of the Institute, on Route 119 itself. It moved north onto Fortree's hillside and the coast below it, so plain jungle has Route 119 back (Q8). It still touches the Institute. The bamboo grove sits south of the Institute, with jungle on its west side and most of its south and the coast to its east (Q7). Minecraft puts it in warm, wet country, and Hoenn is the only warm, wet region. | Bulbapedia: Hoenn Route 119; region guide RG3 |
| Fortree, Route 120 | treehouse city in rainy woods | amethyst rainforest on the hillside east of Fortree; jungle below it on Route 120 (-3275, 4120) | 2–3 | Fortree's rocky jungle gave way to the amethyst rainforest (Q8). Its last few tiles south of the rainforest joined the jungle. The Route 120 bamboo (3 tiles, a speck) is gone. | Bulbapedia: Fortree City, Hoenn Route 120 |
| Safari Zone (north of Route 121) | grassland | savanna, 8 tiles (-2960, 4220) | 3–5 | C5 kept. Applied after smoothing: it had regrown 8 tiles down Route 119 and onto Route 123. | Bulbapedia: Hoenn Safari Zone |
| Routes 118 (east of the river) and 123 | tall grass, berry trees, ledges down to the sea | **sparse jungle** (-2910, 4975) | 0–1 | Savanna slopes, bamboo, cloud forest and savanna there → sparse jungle, the rainforest's open edge. | Bulbapedia: Hoenn Route 118, 123 |
| Route 119's south foot, where it meets Route 118 | dense tall grass and trees by the river | **jungle**, part of the Route 119 patch | 0–1 | The bamboo patch here (coverage round) moved into the jungle as a grove (Q7). The jungle takes its ground back. | Bulbapedia: Hoenn Route 119 |
| Mt. Pyre | tall, misty mountain on an island | cloud forest below, stony peaks from level 5 (-3445, 5245) | 1–7 | Unchanged (C2). The rock is applied after smoothing, so stony peaks no longer regrow by Lavaridge. | Bulbapedia: Mt. Pyre |
| Lilycove | coastal city | city | — | unchanged | |
| Sootopolis | city inside a crater | caldera on the rim (-1840, 4920) | 1–6 | unchanged | Bulbapedia: Sootopolis City |
| Mossdeep | island city | town tiles; 1 jungle tile (was bamboo) | 0 | stray bamboo → jungle | |
| Ever Grande | island of flowers, cliffs and waterfalls | lush valley (-390, 5665) | 0–4 | unchanged (D7) | Bulbapedia: Ever Grande City |
| Dewford Island | sand, palm trees, Granite Cave's rocky hill | **sparse jungle** (-5200, 6460) | 0–1 | Mirage isles and meadow cells → sparse jungle. Mirage isles belong only to Mirage Island. | Bulbapedia: Dewford Town, Granite Cave |
| Mirage Island (Route 130) | a small island that rarely appears | **mirage isles, 9 tiles** (-2945, 6040) | 1 | Shrunk, as the maintainer chose (Q1): the `landExtensions` ellipse is now 0.27 × 0.24 atlas units (was 0.45 × 0.4), and its biome fix matches it. | Bulbapedia: Mirage Island |

## Expanded beyond the games

- **Route 111 desert, 22 → 40 tiles of plain desert**, plus the two rock rims and the lush edge: 87 tiles of desert
  biomes in all. That is as much ground as a 750 × 750-block square, 17% of Hoenn's land outside towns:
  - The maintainer's example: "small in game, moderate size here", and after review: "more plain sand".
  - In the games it lies between the Route 112 and Route 113 turnings.
  - Here it also runs east into Route 119's woods, south to Mauville, and west up Mt. Chimney's foot to level 5.
  - For more sand, the desert reaches further east (9 tiles of Route 119's western jungle), and desert canyon starts at
    level 5.
  - The lush desert edge then took the sand's outer east tiles (8) and the jungle's first column.
  - Plain desert is still the main biome, two and a half times any rim.
  - Mt. Chimney, Fortree and Mauville box it in; more sand would mean eating the rims, the ash or more of the jungle.
- **Route 113 ash** now reaches the north coast: the hills between the route and the sea. This is the only other
  expansion.

## Biome shares (land outside towns: 519 tiles before, 509 after: Mirage Island shrank, and 7 beach tiles became rainforest)

| Before | Tiles | % | | After | Tiles | % |
|---|---|---|---|---|---|---|
| forest | 49 | 9.4 | | forest | 65 | 12.8 |
| mirage isles | 34 | 6.6 | | plains | 41 | 8.1 |
| dark forest | 31 | 6.0 | | desert | 40 | 7.9 |
| cloud forest | 30 | 5.8 | | dark forest | 32 | 6.3 |
| ashen savanna | 29 | 5.6 | | cloud forest | 27 | 5.3 |
| jungle | 24 | 4.6 | | jungle | 25 | 4.9 |
| desert | 22 | 4.2 | | sparse jungle | 21 | 4.1 |
| hot shrubland | 20 | 3.9 | | rocky jungle | 19 | 3.7 |
| amethyst rainforest | 18 | 3.5 | | amethyst rainforest | 18 | 3.5 |
| forested highlands, rocky jungle, savanna slopes, birch forest | 17 each | 3.3 | | desert canyon | 15 | 2.9 |

- **The rest after:** volcanic crater, bryce canyon, savanna plateau, savanna slopes, mangrove swamp, lush desert and
  bamboo jungle 16 each, stony peaks 14, windswept savanna 13, ashen savanna 11 (plus 9 town tiles), hot shrubland 10,
  lush valley 9, mirage isles 9, savanna 8, flower forest 7, caldera 6, volcanic peaks 5, forested highlands 2.
- **Jungle's 25** is the 24-tile Route 119 patch plus one tile on Mossdeep, which was already in `regions/atlas`.
- **Towns:** plains 170, blooming valley 34 and ashen savanna 9 tiles, unchanged. Outside towns, plains is 41 tiles.
- **Before, 16 biomes sat at 14–17 tiles:** smoothing's regrowth floor, not the games.

### Small biomes (under 0.5% of a normal world) and where they are

| Biome | Tiles | Where |
|---|---|---|
| ashen savanna | 11 + 9 town tiles | Route 113, Fallarbor, Lavaridge, Mt. Chimney's upper flank. Down from 34: the canyon rims took its lower edges. |
| cloud forest | 27 | Mt. Pyre only |
| mirage isles | 9 | Mirage Island only |
| volcanic crater | 16 | Mt. Chimney's summit |
| stony peaks | 14 | Mt. Pyre's summit |
| lush valley | 9 | Ever Grande |
| volcanic peaks | 8 | Mt. Chimney's slopes |
| flower forest | 7 | Route 117 |
| caldera | 6 | Sootopolis's rim |
| savanna slopes | 16 | Route 112's south slope (coverage round) |
| desert canyon | 15 | Route 111's north rim (coverage round) |
| lush desert | 16 | Route 111's east edge, at Route 119's jungle |

**Removed from Hoenn:**
- birch forest, meadow, sunflower plains, shrubland, windswept hills;
- orchid swamp;
- brushland (maintainer's answer, 2026-12-08).
- Savanna plateau, savanna slopes, bamboo jungle, amethyst rainforest and desert canyon were removed in the first draft.
  The coverage round brought them back, one patch each, along with bryce canyon (none before).

## Biomes Hoenn doesn't use but could host

These are warm or hot, so Hoenn is the likeliest home for them:

- **desert oasis, ancient sands, sandstone valley, red oasis:** desert variants. Ancient sands would suit the Desert
  Ruins.
- **arid highlands:**
  - A large warm biome (2.2% of a normal world).
  - It could replace windswept savanna or hot shrubland on the Route 112 and 114 hills.
- **amethyst canyon:** a warm hill variant. Nothing in the games calls for it.
- **badlands, wooded badlands, eroded badlands:** hot. No mesa in Hoenn's games; bryce canyon now stands in for them.
- **mushroom fields:** a sea islet; Kanto already has one.
- **swamp, orchid swamp:** no swamp in Hoenn's games; the mangroves take that role.

Temperate, cold and snowy biomes don't belong in Hoenn. These were removed: birch forest, meadow, sunflower plains,
shrubland, windswept hills.

## Changes to earlier approved items (biome-review-2026-11)

- **A3 (Mt. Chimney east flank):** ash now starts at level 6 instead of 5, to give the desert room.
- **A5 (Rusturf ridge "plain rock"):**
  - Now part of Route 116's hills: forested highlands in round 1, rocky jungle since the Q8 change.
  - The rock was a 4-tile speck of windswept hills, a cold biome, at levels 2–3.
  - Stony peaks (the warm rock) would need level 6.
- **"Route 111 rock edges"** (the leftover mesa → desert canyon): back in the coverage round, as one 15-tile desert
  canyon rim on Route 111 north instead of scattered cells.
- **A3 again:** bryce canyon takes the flank's lower part, next to the desert; the ash stays above it.
- **B3 (lush desert):** moved from Route 111 south, by Mauville, to the desert's east edge at Route 119's jungle
  (maintainer, 2026-12-08). The sand now reaches Mauville.
- **B6 (mangroves), C5 (Safari Zone):** kept, but resized or reworked as described above.

## Questions for the maintainer

1. **Mirage Island:** answered "shrink it". It is now 9 land tiles, all mirage isles.
2. **Amethyst rainforest:** answered yes. It is one 18-tile patch on the Weather Institute's north side (moved there for Q8).
3. **Brushland or plains for Routes 101–103 and 110?** Answered "plains". Brushland leaves Hoenn.
4. **Desert size:** answered "more plain sand", then "lush desert back at the jungle edge". Desert is 40 tiles,
   desert canyon 15, bryce canyon 16 and lush desert 16.
5. **Sootopolis's crater:**
   - The town covers almost the whole island, so only a few rim tiles are caldera.
   - A 'rim' elevation fix can't raise town tiles.
   - Is a full crater wall wanted? That is a coast or town-size change, outside the biome map.
6. **The Route 118 river-mouth elevation fix:**
   - It lowers 13 tiles to sea level and adds 2 pools.
   - validateRegions passes, but please check Route 118's bridge landing in game, round (-3305, 4855).
7. **Bamboo's place:** answered "there should be bamboo in the Hoenn jungle". Bamboo jungle is now a 16-tile grove
   inside Route 119's jungle, south of the Weather Institute, at levels 1–4.
   - Jungle borders 10 of its 22 outer edges: all of the west side, most of the south and one tile on the north.
   - The other 12 are the coast and Lilycove to the east (beach, water, town), plus 3 Safari Zone tiles to the north.
   - The jungle took back the bamboo's old ground at the south foot, so it is still one 24-tile patch (plus the Mossdeep
     tile).
   - The extra 2 sparse-jungle tiles (21, was 19) are Route 123 tiles the old bamboo patch had taken.
8. **Plain jungle:** answered "restore it on Route 119". minecraft:jungle is one 24-tile patch on Route 119, from the
   Weather Institute down to the river mouth.
   - Its tiles: all 17 that were amethyst rainforest south of the Institute, the 6-tile remnant by the river mouth, and
     1 that was Fortree's rocky jungle.
   - The amethyst rainforest (18) moved onto Fortree's hillside and the coast below it: 10 rocky-jungle, 7 beach and 1
     jungle tile.
   - Rocky jungle (19) moved to Route 116's hills, all from forested highlands.
   - Desert, lush desert and the mangroves are unchanged. The bamboo moved into the jungle afterwards (Q7).
