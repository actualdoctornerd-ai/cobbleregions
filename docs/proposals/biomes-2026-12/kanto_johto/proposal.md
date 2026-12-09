# Biome map proposal: Kanto and Johto (2026-12-08)

The proposal covers the shared `kanto_johto` landmass (maps "Kanto" and "Johto"). It is not applied yet.
- `fixes.json` holds the full `biomeFixes` lists for both maps, ready to replace the ones in `region-plans.json`.
  `elevationFixes` stays empty (see "Elevation").
- Output: `build/biome-proposals/kanto_johto/out`.
- `validateRegions` passes on it, and the conversion report has no new warnings. It has one fewer: the old Kanto Safari
  Zone speck warning is gone.

Pictures:
- `proposed-full-kanto_johto.png` and the crops (`proposed-*.png`). Their colours are listed in `proposed-legend.png`.
- `now-detail-*.png` and `proposed-detail-*.png`: big before and after renders, with each tile's elevation level printed on it.

## The short version

- **Forested highlands are no longer the default.** They covered 23% of the land; now 8%.
  - In the games Johto is lowland woods and farmland, with a few real mountains. Kanto is grass routes and woods with a
    rocky rim.
  - Forested highlands now stay on hills only (levels 3 and up). They sit at the feet of Mt. Silver, Victory Road, Route 45
    and Mt. Mortar.
- **The north is cold.**
  - Johto: taiga at the Lake of Rage and on Route 43. Old-growth pine taiga on the added land north of the lake.
  - Kanto: taiga north of Pewter and Mt. Moon, and birch taiga north of Cerulean. Neither has snow.
  - The Ice Path ridge has snow along its whole crest, not only over the cave. Its level-9 tops are frozen peaks.
  - Kanto's peaks stay bare stony peaks.
- **Kanto's routes became plains and forest.** The east coast, Routes 11-15, was 105 tiles of valley clearing, a small
  biome. Leftover brushland, lavender forest and cold shrubland also go.
- **The Kanto Safari Zone grew.** It now covers the whole block between Fuchsia and Route 14. It is savanna with its swamp
  ponds, where before it had 0 savanna tiles.
- **Game places got their look:**
  - Bellchime Trail's autumn woods (dappled forest, which was a 1-tile speck);
  - a bigger Ilex Forest;
  - Cherrygrove's flowers;
  - Moomoo Farm pasture;
  - Route 24-25 flowers with a white sea cliff at Bill's cape.
- **Snow came off the warm south coast.** Snowy taiga at levels 1-4 beside New Bark and Tohjo Falls (Routes 26-28) became
  taiga.
- **Coverage round** (the coordinator's request: no biome should leave the world if it can stay):
  - **lavender valley** is back as Route 8's lavender fields, 28 tiles between Saffron and Lavender. It is in no other
    region.
  - **yosemite lowlands** is new: 27 tiles of valley floor under the yosemite cliffs north of Route 38. It is used nowhere
    else in the world.
  - Two former specks grew into real patches: **alpine highlands** (2 → 16 tiles, on the Ice Path ridge's west shoulder)
    and **windswept forest** (7 → 17 tiles, on Mt. Mortar's lower slopes).
  - Bryce canyon goes to Hoenn.

## Places

The levels are the elevation levels at that place (0 = shore, 9 = highest summits). Before and after are the main biomes
within a few tiles of the place.

| Game place | In the games | Before | Proposed | Elevation | Source |
|---|---|---|---|---|---|
| Lake of Rage, Route 43 | big lake in wooded hills, north of Mahogany | forest 69%, forested highlands | **taiga** (no snow) | 3-6 | [Lake of Rage](https://bulbapedia.bulbagarden.net/wiki/Lake_of_Rage), [Route 43](https://bulbapedia.bulbagarden.net/wiki/Johto_Route_43) |
| Land north of the lake (added land) | not in the games | forest | **old-growth pine taiga** | 1-5 | regional rule: the north is cold |
| Mahogany, Routes 42 and 44 | cold mountain town (Pryce's Ice gym), wooded routes | forested highlands 65% | forested highlands with taiga; Mt. Mortar's rock is unchanged | 3-6 | [Mahogany Town](https://bulbapedia.bulbagarden.net/wiki/Mahogany_Town) |
| West shoulder of the Ice Path ridge, above the Lake of Rage valley | not a named place | taiga, forested highlands, a 2-tile alpine highlands speck | **alpine highlands** (16 tiles) at levels 5-7, under the snow line | 5-7 | Minecraft: alpine meadows sit just below the peaks |
| Ice Path and its ridge | frozen cave pass to Blackthorn | snow over the cave only; rock, alpine highlands, white cliffs and cold shrubland on the rest of the ridge | **snowy slopes** at levels 8+ along the whole ridge, **frozen peaks** on the level-9 tops (13 tiles) | 6-9 | [Ice Path](https://bulbapedia.bulbagarden.net/wiki/Ice_Path) |
| Blackthorn, Route 45 | mountain city, steep mountain route | rock | unchanged | 4-9 | |
| Mt. Silver | rocky mountain, snowy summit | jagged peaks, snowy slopes, grove | unchanged | 3-9 | |
| Routes 26-28 and New Bark's back | green routes at Mt. Silver's foot | **snowy taiga down to level 1** | **taiga** at levels 4 and below; the snow stays above | 1-4 | [Route 28](https://bulbapedia.bulbagarden.net/wiki/Johto_Route_28), [New Bark](https://bulbapedia.bulbagarden.net/wiki/New_Bark_Town) |
| Cherrygrove, Route 30 | "city of cute, fragrant flowers", by the sea | forest, cherry grove | **flower forest** (21 tiles) round the town | 0-2 | [Cherrygrove City](https://bulbapedia.bulbagarden.net/wiki/Cherrygrove_City) |
| Violet, Routes 31, 32 and 36 | woods and grass | forest, shrubland | unchanged | 1-2 | |
| Ruins of Alph | grass field with ruins | shrubland | unchanged | 1 | |
| Routes 32-33, Azalea's south tip | grass, coast; cherry trees at Azalea | plains, cherry grove | unchanged | 0-1 | |
| Ilex Forest | big, dark, dense forest between Azalea and Route 34 | dark forest 16 tiles, plains | **dark forest** 22 tiles: it fills the strip from Goldenrod's south edge to Azalea | 0-1 | [Ilex Forest](https://bulbapedia.bulbagarden.net/wiki/Ilex_Forest) |
| National Park | park lawns and trees | forest, blooming plateau | unchanged | 0-2 | |
| Ecruteak, Bellchime Trail | autumn-coloured trees all year on the way to the Bell Tower | forested highlands, a 1-tile dappled forest | **dappled forest** (golden woods, 17 tiles) north of the town; sakura stays at the town | 2-5 | [Bellchime Trail](https://bulbapedia.bulbagarden.net/wiki/Bellchime_Trail) |
| Mt. Mortar | big rock mountain | stony peaks; 7 tiles of windswept forest | rock unchanged; **windswept forest** grown to 17 tiles on the lower slopes along Route 42 | 4-6 | [Mt. Mortar](https://bulbapedia.bulbagarden.net/wiki/Mt._Mortar) |
| Routes 38-39, Moomoo Farm | fenced pasture, Miltank and Tauros, little tall grass | meadow, forested highlands, birch | **plains** | 1-2 | [Route 39](https://bulbapedia.bulbagarden.net/wiki/Johto_Route_39), [Moomoo Farm](https://bulbapedia.bulbagarden.net/wiki/Moomoo_Farm) |
| North of Routes 38-39 (not in the games) | | forested highlands, bryce canyon | **temperate highlands** (grassy uplands); the alpine grove, yosemite cliffs and sakura valley stay | 2-6 | regional rule: no hot badlands in the cold north |
| Valley floor under the yosemite cliffs, north of Route 38 (not in the games) | | forest, forested highlands | **yosemite lowlands** (27 tiles), the valley biome that goes with the cliffs | 3-5 | coverage: used nowhere else in the world |
| Cianwood, Routes 47-48, Johto Safari Zone | sea cliffs; Safari Zone habitats | windswept hills; savanna, desert and orchid swamp | unchanged (see the questions) | 0-6 | |
| North-east of Mt. Silver (not in the games) | | steppe, old-growth birch, low forested highlands | steppe and old-growth birch stay; the low highlands become forest | 1-5 | |
| Pallet, Route 1, Route 22 | open grass | plains, lush valley | unchanged | 0-4 | |
| Viridian Forest | dense leafy maze | forest 97% | unchanged | 1-4 | |
| Pewter, Mt. Moon, Victory Road, Indigo | rocky mountains, bare | stony peaks, meadow plateau | unchanged | 3-8 | |
| North of Pewter and Mt. Moon (outside the games' map) | | forested highlands 85% | **taiga** at levels 4 and below; forested highlands above | 1-7 | regional rule: the north is cold; Kanto has no snow |
| Routes 24-25 (Nugget Bridge, Bill's house) | grassy, flowery routes to a cape | forested highlands 97% | **flower forest** (17) on the routes, **white cliffs** (13) on the cape, **birch taiga** behind | 1-6 | [Route 24](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_24), [Route 25](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_25) |
| Route 9 | rocky grass with ledges | sunflower plains | **plains** on the route band; sunflower plains (21 tiles) stay south of it, toward Route 10 | 0-3 | [Route 9](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_9) |
| Rock Tunnel, Power Plant | rock; river clearing | stony peaks, valley clearing | unchanged; the Power Plant's 20 tiles are Kanto's only valley clearing | 2-8 | |
| Lavender | spooky town | pale garden | pale garden round the town (24 tiles, was 28) | 2-7 | |
| Route 8 (Saffron to Lavender) | the road into Lavender Town | sunflower plains, plains, the western edge of the pale garden | **lavender valley** (28 tiles): lavender fields along Saffron's east side, on the way to Lavender | 1-2 | [Route 8](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_8); coverage: in no other region |
| Celadon, Saffron, Routes 5-8 | city grass and trees | forest 53%, **brushland 37%** | forest and **plains** | 1-4 | |
| Routes 11-13 (east coast) | grass, fences, ledges; Silence Bridge | flower forest, valley clearing, lavender valley | **plains** | 0-1 | [Route 13](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_13) |
| Kanto Safari Zone | reserve north of Fuchsia, grassland with ponds; its four areas are larger than Fuchsia | valley clearing 68%, swamp | **savanna** (11) with **swamp** ponds (10) | 0-1 | [Kanto Safari Zone](https://bulbapedia.bulbagarden.net/wiki/Kanto_Safari_Zone) |
| Routes 14-15, Route 18's end | tall grass among trees | valley clearing 100% | **forest** | 0 | [Route 15](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_15) |
| Cycling Road | coast road | shrubland, brushland | plains and forest | 0-1 | |
| Cinnabar, Mt. Ember, Seafoam, the mushroom isle | volcano, icy islets | volcanic peaks, ice spikes, mushroom fields | unchanged | 0-4 | |

### Changes to approved fixes

These fixes are in `docs/research/biome-review-2026-11.md` or in the audit. None of them is undone.

- **Lake of Rage shores.** The fix kept the lake free of sakura and turned it into forest. The target is now taiga, and
  the area now includes Route 43.
- **Ice Path crest** is now called **Ice Path range snow**. Its targets are the same; the shape covers the whole ridge.
- **Kanto Safari Zone** (C5) is larger again and is now `late`. Before, smoothing turned its savanna back into valley
  clearing.
- **D1 lavender valley.** The user had already replaced the lavender fields round the town with the pale garden (2026-11-30).
  - The 6-tile speck on Route 12 goes.
  - Lavender valley comes back as one 28-tile patch on Route 8, west of the town, so it stays in the world.
  - The pale garden round the town is kept. It gives up 4 tiles at its west edge (28 → 24).
- **Mt. Mortar slopes** (windswept forest) and **Ice Path alpine meadows** are unchanged. Smoothing had shrunk what
  they made to 7 and 2 tiles, so a `late` fix now grows each into a real patch.

## Places grown beyond their game size, and why

- **Kanto Safari Zone.** In the games it is a large reserve. Here the land north of Fuchsia is a small peninsula, so the
  zone now covers everything between Fuchsia and Route 14.
- **Ilex Forest** grew from 16 to 22 tiles of dark forest. In the games it is a whole map, about as big as Viridian Forest.
- **Bellchime Trail** in the games is one short path. It grew from 1 to 17 tiles, so the autumn woods read as a place.
- **The Ice Path's snow** now runs the whole ridge north of the cave. That follows the "north is cold" rule, not the games.

## Elevation

There are no `elevationFixes`. Kanto and Johto have no lowland marsh like the Great Marsh. Every other place sits at a
sensible height already, and the mountains keep their scale.

## Biome shares

Shares are of land tiles: towns and beach are not counted. Johto has 1,526 tiles, Kanto 883, both 2,409.

| Top 10, before | Share | Top 10, after | Share |
|---|---|---|---|
| forested highlands | 23.3% | forest | 15.7% |
| forest | 16.9% | plains | 10.7% |
| stony peaks | 6.5% | taiga | 8.0% |
| valley clearing | 4.4% | forested highlands | 8.0% |
| plains | 3.6% | stony peaks | 6.6% |
| birch forest | 3.5% | temperate highlands | 4.0% |
| shrubland | 3.1% | birch forest | 3.3% |
| steppe | 2.4% | snowy slopes | 2.9% |
| meadow | 2.4% | old-growth pine taiga | 2.8% |
| rocky mountains | 2.4% | shrubland | 2.4% |

By region:
- **Kanto:**
  - before: forested highlands 25%, stony peaks 16%, forest 14%, valley clearing 12%;
  - after: forest 22%, stony peaks 16%, plains 14%, taiga 11%, forested highlands 9%, lavender valley 3%.
- **Johto:**
  - before: forested highlands 22%, forest 18%, birch 6%;
  - after: forest 12%, plains 9%, forested highlands 8%, taiga 7%, temperate highlands 6%, birch 5%, snowy slopes 5%,
    old-growth pine taiga 5%.

The full counts per biome are in `build/biome-proposals/kanto_johto/stats.txt`.

The landmass now uses 48 biomes (46 before).
- **Gone** (3):
  - bryce canyon: hot badlands in the cold north (Hoenn takes it);
  - brushland: warm brush on central Kanto's routes (still in Unova);
  - lavender forest: leftover specks on Routes 3 and 6 (still in Unova).
- **New** (5): old-growth pine taiga, birch taiga, temperate highlands, frozen peaks and yosemite lowlands.
- Every biome on the landmass is one patch of at least 16 tiles, except these deliberately small ones: cold shrubland
  12, white cliffs 13, frozen peaks 13, yosemite cliffs 11, swamp 10, orchid swamp 7, volcanic peaks 6 and desert 5.

**Small biomes** (under 0.5% of a normal Minecraft world, or coast-only) and where they are now:

| Biome | Where | Tiles |
|---|---|---|
| flower forest | Cherrygrove 21, Routes 24-25 17 | 38 |
| blooming valley | Johto's west coast, north of Olivine | 29 |
| lavender valley | Route 8 | 28 |
| yosemite lowlands | the valley floor north of Route 38 | 27 |
| pale garden | Lavender | 24 |
| sunflower plains | south of Route 9, toward Route 10 | 21 |
| valley clearing | the Power Plant | 20 |
| alpine grove | above Route 39 | 20 |
| ice spikes | Seafoam | 20 |
| mushroom fields | the islet south of Seafoam | 20 |
| blooming plateau | National Park | 18 |
| dappled forest | Bellchime Trail | 17 |
| lush valley | Route 1 and Route 22 | 16 |
| white cliffs | Route 25 cape | 13 |
| yosemite cliffs | north-west Johto | 11 |
| windswept forest | Mt. Mortar's lower slopes | 17 |
| orchid swamp | Johto Safari Zone | 7 |
| volcanic peaks | Cinnabar and Mt. Ember | 6 |
| desert | Johto Safari Zone | 5 |

## Biomes this region doesn't use but could host

These are for the cross-region coverage check.

- **Cold biomes:**
  - `snowy_plains` and `terralith:glacial_chasm`: Mt. Silver's high flats, above the groves.
  - `terralith:wintry_forest`, `terralith:siberian_taiga` and `terralith:snowy_cherry_grove`: the snowy band of the Ice
    Path ridge, in place of some snowy taiga.
  - `terralith:shield` and `terralith:snowy_shield`: the plain north-east of Mt. Silver, in place of steppe.
- **Rock:**
  - `windswept_gravelly_hills`: the ridge north of Blackthorn, under the snow line.
  - Kanto turns it into stony peaks on purpose: gravelly hills get snow above about Y 120.
- **Volcanic:** `terralith:volcanic_crater` or `terralith:caldera`: Mt. Ember's top (Moltres) or Cinnabar's volcano.
  These are small.
- **Temperate:**
  - `terralith:moonlight_grove` and `terralith:moonlight_valley`: they have no game place here. They were taken off central
    Kanto on purpose.
- **Removed in this proposal; they could come back if wanted:**
  - `terralith:lavender_forest`: beside the Route 8 lavender fields.
  - `terralith:brushland`: the warm southern islets near Mt. Ember.
  - `terralith:bryce_canyon`: a hot biome. Hoenn is the better home.
- **Warm, hot and wet biomes:** none fit temperate Kanto and Johto; leave them to Hoenn and Unova. These are the jungles,
  mangrove, badlands, the desert variants, savanna plateau and windswept savanna, ashen savanna, amethyst canyon and
  rainforest, cloud forest, hot shrubland and ice marsh.

## Questions

1. **Lavender fields on Route 8.** You chose the pale garden "round the town, not the lavender fields". The lavender
   valley now sits on Route 8, west of the town, and the pale garden keeps the town itself (24 of its 28 tiles).
   - Is that split all right?
   - If not, the patch could move elsewhere, for example south of Saffron. It is the only lavender valley in the world.
2. **Snow along the whole Ice Path ridge** (69 tiles of snowy slopes in Johto, up from 46). Is that what you want for the
   cold north, or should the snow stay over the cave only?
3. **Kanto's north band.** It is now taiga and birch taiga, cold without snow. In the games Kanto has no conifer woods.
   Keep the cold-north rule here, or keep the forested highlands?
4. **Johto Safari Zone.** It stays small (about 20 land tiles of savanna, desert and orchid swamp). Its peninsula has no
   room, and land changes are outside this brief. Should a coast or land fix make room for more habitats?
5. **Kanto Safari Zone split.** It is half swamp ponds (10 tiles) and half savanna (11). Should more of the swamp become
   savanna?
6. **Smoothing fights fixes.** Without `late`, smoothing spread the Ice Path's frozen peaks over the whole ridge,
   regrew bryce canyon, turned the Safari savanna into valley clearing, and folded yosemite lowlands, windswept forest
   and alpine highlands into their neighbours. So 14 of the new or changed fixes use `late`, after smoothing; Kanto's
   rock summits fix was already `late`.
   - A converter change could fix the cause instead: no regrowth for biomes a fix removed, and no consolidation inside
     fix areas.
   - That belongs to the maps and converter area (G/K).
