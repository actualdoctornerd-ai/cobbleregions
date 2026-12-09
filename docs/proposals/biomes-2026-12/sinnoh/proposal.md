# Sinnoh biome map proposal (2026-12-08)

Round 1 of this proposal is applied to `regions/source/region-plans.json`. This is **round 2**, with the maintainer's
answers to questions 1, 2 and 4 (2026-12-08). `fixes.json` holds the full `biomeFixes` and `elevationFixes` lists for the
Sinnoh map, ready to replace the current ones. Renders are in this folder:

- `proposed-full-sinnoh.png` and the standard crops (`proposed-*.png`);
- `proposed-elevation-sinnoh.png`, the elevation levels with town and landmark names;
- four extra crops with a `now-` partner (Veilstone, League and Route 224, Sunyshore, Valley Windworks). The `now-` crops
  show the map before round 1.

The renders from before round 1 are in `Pictures\Cobble Regions\views\biomes-2026-12-08\` (prefix `now`).

**Round 2 changes:**

- **Route 212 south is wooded slope again** ("Shrink Route 212 part"). Its marsh fix now covers only the lowland south of
  Pastoria (renamed `Pastoria south marsh`). A new `Route 212 woods` fix turns any swamp left west of the Great Marsh
  (x < 5.3) into old-growth spruce. Swamp: 148 → 130 tiles, all at levels 0–2. The Great Marsh, the lowland south of
  Pastoria and orchid swamp (16) are unchanged.
- **Veilstone rock rim** ("Add rock rim"): a new elevation `raise` ridge, `Veilstone rock rim`, at level 4 (about
  Y 100–115) with a one-tile ring at level 3, along Veilstone's north side and its north-west corner. It raises 19
  tiles: 7 to level 4, which become stony peaks (bare grey rock with no snow), and 12 to level 3, which stay shield and
  meadow. The town footprint stays at level 0, so the rim is a cliff about 30–40 blocks high behind the city. The rim
  doesn't go further down the west side:
  - Route 215 enters Veilstone from the west at the town's middle row. A ridge there lifted the road to level 3–4 right
    next to the level-0 town, a cliff at the entrance; route smoothing doesn't grade that last step.
  - Solaceon sits just south-west of Veilstone, so there is no room for a ridge below the road either.
  - Route 215's entrance (level 1) and Route 214's from the south (level 1) are unchanged.
- **Route 228 is plain desert** ("Plain desert"): 15 tiles of `minecraft:desert`.
- **Red oasis moves to Stark Mountain's north foot** (`Stark Mountain red dust`): red volcanic dust and scree at levels
  0–4 below the volcanic peaks, on the far side from Route 227's grey ash. 27 tiles: 26 in one patch plus 1 regrown
  tile on the east slope. Red oasis is used by no other region.
- Kanto–Johto, Hoenn and Unova come out byte-identical to `regions/atlas` (matrix, elevation, features, places).

## Round 1 (applied)

**Short version:** the existing Sinnoh map already had most of the game places right, so this keeps the approved fixes
and makes the following changes:

- The marsh stays at levels 0–2 only.
- Small biomes covering big areas go back to common ones: valley clearing, birch forest, Siberian grove, snowy cherry
  grove and the Old Chateau's pale garden.
- Four game places get their own look:
  - Veilstone's rock
  - the beach on Route 222 and at Sunyshore
  - Route 224's Gracidea meadow
  - Snowpoint's snowy shore
- The Route 228 desert grows a little.
- A few specks with no game source are removed: ice spikes, an inland moonlight valley and lush valley.

Round 1 made no elevation changes; round 2 adds the Veilstone rim. The Great Marsh wetland fix is unchanged.

## Places and their biomes (round 2 state)

The level is the elevation level (0 is the shore, 9 the summits). "Kept" means an existing, approved fix that is unchanged.
Coordinates are block X/Z at the middle of the place.

| Game place | Game look | Proposed biome | Level | Change and why | Source |
|---|---|---|---|---|---|
| Great Marsh (north of Pastoria) | mud and reeds, Safari Zone | swamp, orchid swamp at its core | 0–1 | Changed: the marsh fix now applies at levels 0–2 only (was ≤4), so it is always lowland. Swamp at levels 3–4 drops from 21 tiles to 1. (-6384, 12448) | [Great Marsh](https://bulbapedia.bulbagarden.net/wiki/Great_Marsh) |
| Route 212 south | constant rain, marsh pools | old-growth spruce and birch wood; the swamp starts at the Great Marsh | 1–4 | Round 2: wooded slope again (maintainer). Only the lowland south of Pastoria stays swamp. | [Route 212](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_212) |
| Route 213 | sandy beach | beach | 0–1 | Kept | [Route 213](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_213) |
| Route 222, Sunyshore | seaside path with a beach; city by the sea | beach along the shore, steppe and shrubland behind it | 0–1 | New: beach within 2 tiles of the sea, joining Route 213's beach. Was dry steppe to the waterline. (-5376, 12400) | [Route 222](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_222), [Sunyshore City](https://bulbapedia.bulbagarden.net/wiki/Sunyshore_City) |
| Lake Valor and its lakefront | resort lakefront | meadow | 1–2 | No change | [Lake Valor](https://bulbapedia.bulbagarden.net/wiki/Lake_Valor) |
| Veilstone City, Route 215 | city carved from rock, ringed by cliffs; rocky rainy path | terralith:shield (bare stone among grass and spruce); stony peaks on a rock rim | 0–4 | New: was steppe. Round 2: a rock rim at levels 3–4 along the north and north-west (maintainer). (-6254, 11056) | [Veilstone City](https://bulbapedia.bulbagarden.net/wiki/Veilstone_City), [Route 215](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_215) |
| Route 210 north, Route 211 east (Celestic) | foggy, grassy mountain path | temperate highlands (level 3+), meadow below | 1–7 | New: was about 30 tiles of valley clearing, a small biome (0.21%). (-6768, 10432) | [Route 210](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_210) |
| Mt. Coronet | grey rock spine, snowy north and summit (Spear Pillar) | rocky mountains, frozen and jagged peaks up high, snowy badlands on the north face | 5–9 | Kept, apart from a 3-tile ice-spikes speck on the summit, which joins the glacial chasm round it | [Mt. Coronet](https://bulbapedia.bulbagarden.net/wiki/Mt._Coronet) |
| Snowpoint, Lake Acuity, Route 217 | deep snow, blizzard, snowy conifers | snowy plains, wintry lowlands, snowy taiga, snowy slopes, a small snowy shield | 1–8 | Kept, except: the snowy shield shrinks to a small patch, and 7 tiles of moonlight valley that smoothing regrew on the plateau west of Snowpoint become wintry lowland | [Snowpoint City](https://bulbapedia.bulbagarden.net/wiki/Snowpoint_City), [Lake Acuity](https://bulbapedia.bulbagarden.net/wiki/Lake_Acuity), [Route 217](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_217) |
| Route 216 | snowy mountain path | snowy taiga, glacial chasm up high, a small snowy cherry grove; ice marsh and snowy beach on the low west shore | 0–8 | Changed: the ice marsh sat on slopes at levels 4–7. It moves to the flat shore at levels 0–3, behind a new snowy beach, so marsh stays lowland. The cherry grove shrinks from 22 to about 9 tiles (smoothing grows it back to 23). (-8112, 9712) | [Route 216](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_216) |
| Slopes above Lake Acuity | snowy | Siberian grove | 7–8 | Shrunk from 18 to 7 tiles: it is one of the rarest biomes (0.05%) | (no game place) |
| Eterna Forest | dense, dark forest | dark forest | 0–1 | Kept | [Eterna Forest](https://bulbapedia.bulbagarden.net/wiki/Eterna_Forest) |
| Old Chateau | haunted mansion in the forest | pale garden | 1–2 | Shrunk from 21 to 16 tiles, nearer the 12 tiles of review item B5. (-8184, 11162) | [Old Chateau](https://bulbapedia.bulbagarden.net/wiki/Old_Chateau) |
| Floaroma | flower fields | flower forest | 0–1 | Kept; a 2-tile sunflower speck joins it | [Floaroma Town](https://bulbapedia.bulbagarden.net/wiki/Floaroma_Town) |
| Valley Windworks (Route 205) | grassy valley with a river and wind turbines | valley clearing on the valley floor | 1–2 | Changed: valley clearing stays on the floor (24 tiles). The slopes east of it, up to Mt. Coronet (Route 206–207), become forested highlands. (-8050, 11651) | [Valley Windworks](https://bulbapedia.bulbagarden.net/wiki/Valley_Windworks) |
| Oreburgh rim, Route 207 | mining country, bare rock | stony peaks, shield | 2–9 | Kept; a 2-tile alpine-highlands speck becomes stony peaks | [Oreburgh City](https://bulbapedia.bulbagarden.net/wiki/Oreburgh_City) |
| Jubilife, Routes 201–204, Sandgem, Twinleaf, Lake Verity | grass and woods | plains, forest, old-growth pine by Verity | 0–2 | No change | — |
| Route 221, Ramanas Park (south) | grass and trees | steppe, taiga, old-growth pine | 1–2 | No change (see the questions) | — |
| Pokémon League, Victory Road | the League on its island | plains | 0–4 | New: was a strip of valley clearing. (-5256, 11104) | [Victory Road](https://bulbapedia.bulbagarden.net/wiki/Victory_Road_(Sinnoh)) |
| Route 224 | grass and trees by the sea, leading to the Seabreak Path and Flower Paradise | forest; blooming valley on the north tip | 0–2 | New: was 58 tiles of birch forest, a small biome (0.30%). The tip by the `flower_paradise` site becomes a flowery meadow for Shaymin's Gracidea field. (-4752, 10456) | [Route 224](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_224), [Flower Paradise](https://bulbapedia.bulbagarden.net/wiki/Flower_Paradise) |
| Iron Island | rocky mine island | windswept gravelly hills | 0–4 | Kept | [Iron Island](https://bulbapedia.bulbagarden.net/wiki/Iron_Island) |
| Fullmoon / Newmoon Islands | moonlit forest islets | moonlight grove / moonlight valley | 0–1 | Kept | [Fullmoon Island](https://bulbapedia.bulbagarden.net/wiki/Fullmoon_Island), [Newmoon Island](https://bulbapedia.bulbagarden.net/wiki/Newmoon_Island) |
| Battle Zone: Route 225, Survival Area, Fight Area | rugged wooded mountain path, cold north-east | taiga, old-growth pine, cold shrubland | 0–5 | Kept; 3 tiles of lush valley left by Survival Area become taiga | [Route 225](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_225) |
| Stark Mountain, Route 227 | volcano; ash falling on the path | volcanic peaks; ashen savanna; red oasis on the north foot | 0–7 | Changed: volcanic peaks now cover the upper cone from level 5 up (20 tiles; was 15, with cold shrubland on top). Round 2: red oasis on the north foot (27 tiles), so the biome stays in the world. (-5736, 9112) | [Stark Mountain](https://bulbapedia.bulbagarden.net/wiki/Stark_Mountain), [Route 227](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_227) |
| Route 228 | long sandstorm desert with oasis pools | desert | 1–4 | Round 2: plain desert (maintainer). Expanded from 7 to 15 tiles, west to the foot of Survival Area. The ash of Route 227 keeps its 7 tiles. (-5760, 9592) | [Route 228](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_228) |
| Route 229, Resort Area | lush seaside, palms | forest, sparse jungle | 0 | Kept | [Route 229](https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_229) |

Other sources:

- The region notes in `docs/research/biome-review-2026-11.md`.
- `docs/research/biome-climate-table.md` for each biome's share and its band.
- The regional guide in `region-plans.json`.

## Expanded beyond their game size

- **Route 228 desert** grows from 7 to 15 tiles. In Platinum it is one of the longest routes, all sandstorm. The Battle
  Zone island has no more room without eating Survival Area or Route 227's ash.
- **The Great Marsh lowland** is still bigger than the Safari Zone in the game: 146 tiles of swamp and orchid swamp,
  6.9% of Sinnoh. The Route 212 part is gone (round 2).
- **Route 224's Gracidea meadow** is 18 tiles. In the game, Flower Paradise is a small field reached by the Seabreak
  Path. Here it stands for that field on the mainland tip next to the sea structure.

## Biome shares, before and after

Shares of Sinnoh's 2,116 land tiles; town tiles count as their own biome, and coast is the converter's `~` shore.
"Before" is the map before round 1, "after" is round 2.

| Biome | Before | Share | After | Share |
|---|---|---|---|---|
| plains | 270 | 12.8% | 292 | 13.8% |
| forest | 152 | 7.2% | 202 | 9.5% |
| coast (`~`) | 147 | 6.9% | 147 | 6.9% |
| taiga | 160 | 7.6% | 135 | 6.4% |
| swamp | 168 | 7.9% | 130 | 6.1% |
| rocky mountains | 119 | 5.6% | 129 | 6.1% |
| meadow | 57 | 2.7% | 78 | 3.7% |
| old-growth pine taiga | 58 | 2.7% | 61 | 2.9% |
| steppe | 113 | 5.3% | 49 | 2.3% |
| snowy plains | 45 | 2.1% | 47 | 2.2% |

Biggest moves, from before to after:

- Steppe 113 → 49: to shield and beach.
- Valley clearing 68 → 24.
- Birch forest 58 → 27.
- Siberian grove 18 → 7.
- Shield 16 → 30.
- Stony peaks 16 → 17 (7 of them now on the Veilstone rim, the rest on the Oreburgh rim).
- Temperate highlands 16 → 31.
- Beach 18 → 38.
- New: blooming valley 18, snowy beach 9, desert 15 (round 2).
- Red oasis 7 → 27 (moved from Route 228 to Stark Mountain's foot in round 2).
- Gone: ice spikes 3, alpine highlands 2 (both specks).

Sinnoh uses 50 land biomes: 49 before; round 1 brought two in and took two out, and round 2 added desert.

**Small biomes (share under 0.5%) and where they are:**

| Biome | Tiles | Where |
|---|---|---|
| valley clearing (0.21%) | 24 | Valley Windworks floor |
| birch forest (0.30%) | 27 | Route 212 slope below Hearthome |
| snowy cherry grove (0.20%) | 23 | Route 216 |
| flower forest (0.23%) | 14 | Floaroma |
| volcanic peaks (0.46%) | 20 | Stark Mountain |
| snowy shield (0.10%) | 19 | hills west of Route 217 |
| red oasis (0.35%) | 27 | Stark Mountain's north foot |
| blooming valley (0.39%) | 18 | Route 224 tip |
| ashen savanna (0.14%) | 7 | Route 227 |
| stony peaks (0.40%) | 17 | Oreburgh rim, Veilstone rim |
| Siberian grove (0.05%) | 7 | above Lake Acuity |
| sparse jungle | 4 | Resort Area |
| moonlight grove | 4 | Fullmoon Island |
| lush valley | 1 | Resort Area |
| sunflower plains | 1 | Floaroma |
| pale garden (not in the climate table) | 16 | Old Chateau |
| snowy beach | 9 | Route 216 west shore |

Cold biomes on the mainland are all north of Eterna or above level 5, as before.

## Biomes Sinnoh doesn't use but could host

None of these are replaced. **Stony shore** and **gravel beach** are used by no region at all.

| Biome | Where it could go |
|---|---|
| stony shore | Iron Island's shore. I tried it: the island is so small that the shore ring is the whole island, and smoothing regrew the rest by Eterna Forest, so I dropped it. |
| gravel beach | Route 226's cliff coast, or Canalave |
| grove | Route 216's snowy conifer slopes at levels 5–6 (tried: only 4 tiles fit between the chasm and the peaks) |
| ice spikes | Coronet's frozen summit or Snowpoint's plateau (Kanto has 20) |
| alpine highlands, alpine grove | Coronet's middle slopes |
| caldera, volcanic crater | Stark Mountain's summit (Hoenn has both) |
| windswept hills, windswept forest | Route 215, Route 225 |
| yosemite cliffs, white cliffs | Route 226's sea cliffs (Veilstone's rim got stony peaks) |
| lavender forest, lavender valley | round the Lost Tower (Route 209) |
| sunflower plains (as a patch) | Floaroma Meadow, north of the town |

These don't suit Sinnoh: warm and dry biomes (badlands, savanna, jungles, mangrove, sandstone, the other deserts) and
cherry or sakura.

## Questions for the maintainer

1. ~~Veilstone's cliffs.~~ **Answered: "Add rock rim."** Done in round 2: a ridge along the north and north-west.
   Route 215's entrance and Solaceon keep the west side below the road low.
2. ~~Marsh size.~~ **Answered: "Shrink Route 212 part."** Done in round 2: Route 212 south is wooded slope. The Great Marsh and
   the lowland south of Pastoria stay swamp.
3. **Smoothing regrows mid-sized biomes elsewhere.** Any biome with 8–15 tiles before smoothing is regrown to 16 tiles,
   at the nearest free tiles if its own spot is full. This is why Newmoon's moonlight valley spilled onto the Snowpoint
   plateau, and why a stony shore on Iron Island would show up by Eterna Forest.
   - I cleaned up the first case with a `late` fix and dropped the second.
   - Should the regrowth stay inside the biome's own fix area? That would be a converter task (series G).
4. ~~Route 228's sand.~~ **Answered: "Plain desert."** Done in round 2. Red oasis moved to Stark Mountain's north foot
   (27 tiles), so every biome is still somewhere.
5. **The southern lowland** round Route 221 and Ramanas Park is steppe, taiga and old-growth pine. Steppe is dry
   grassland. Would you rather have plains and forest there? I left it.
6. **Route 216's west shore** gets ice marsh behind a snowy beach. The game has no marsh on Route 216; it is only the
   lowland home for the ice marsh, which used to sit on the slopes. Fine, or drop ice marsh from Sinnoh (Unova has 18)?

## How it was made

1. Copied `regions/source/region-plans.json` to `build/biome-proposals/sinnoh/plans.json` with the Sinnoh fixes changed.
   - Round 1 script: `build/biome-proposals/sinnoh/work/make_plans.py`.
   - Round 2 script: `build/biome-proposals/sinnoh/work/make_plans2.py`. It starts from the applied round 1.
2. Ran `tools/convert_atlas.py` and `tools/render_biome_audit.py --full`.
   - The Sinnoh entries in the conversion report have no new warnings. The only remaining one is the old Twinleaf T-12
     lake note.
   - The altitude rule changed 13 tiles; 3 of them are stony-peaks specks on the rim's lower edge, which became shield.
   - Kanto–Johto, Hoenn and Unova are byte-identical to `regions/atlas`.
3. `./gradlew.bat validateRegions -Pdir=build/biome-proposals/sinnoh/out` passed.
