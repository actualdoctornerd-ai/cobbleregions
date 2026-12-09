# Biome audit: do our regions look like the games?

**Status (2026-12-08):** superseded for Kanto–Johto, Hoenn and Sinnoh by the redrawn maps in
[proposals/biomes-2026-12](../proposals/biomes-2026-12/README.md) (TASKS G-07); the tables below show the maps before that.

Rule: the games are the ground truth (Bulbapedia/Serebii descriptions and maps, the remakes where they exist), translated into
vanilla 1.21.1 + Terralith biomes that survive COBBLEVERSE's `config/biome_replacer.properties`.

How it was checked: each place's footprint was located from the atlas town, route and landmark coordinates through the
converter's tile mapping (12 tiles of 80 blocks per atlas unit, 10-tile margin, Kanto 9 units east of Johto), and the biomes
under it were counted from `regions/atlas/<region>.txt` and the legend. The percentages below are shares of the land and
water tiles in that footprint (a circle around a town or landmark, or a 5-tile band along a route).

How it is fixed: `BIOME_FIXES` in `tools/convert_atlas.py`, applied by `apply_biome_fixes()` after the places are built (one
call in `main`). Each fix is a named area in the region's atlas units (polygon or ellipse) with either one target biome or an
old → new mapping, optionally limited to elevation levels. Area edges are jittered with two octaves of smooth noise, so no
fix follows tile lines; with min/max levels the edge follows the elevation contours instead. Town tiles, water and coast
tiles are never touched, and every target is checked against the atlas legend and the REPLACED list. The atlas file itself
is unchanged; elevation, features and places output are byte-identical to before. `conversion-report.md` lists every fix
with its tile counts.

Crops: `docs/research/biome-audit/before-*.png` and `after-*.png` (8 px per 80-block tile, town tiles outlined, biome shares on the
right). Redraw with `python tools/render_biome_audit.py "<atlas json>" regions/atlas docs/biome-audit --prefix after`.

## Mismatches and fixes

| Place | In the games | Before (our biomes) | Fix | After |
|---|---|---|---|---|
| **Sinnoh: Great Marsh** (north of Pastoria) | Safari Zone of mud, reeds and pools | orchid swamp 45%, swamp 44%, patches of forest, meadow, valley clearing | `Great Marsh`: everything but orchid swamp → `swamp` (levels ≤ 4) | swamp 52%, orchid swamp 45% |
| **Sinnoh: Route 212 south** | constant rain, mud and marsh down to Pastoria | birch forest 40%, old-growth spruce taiga 17%, forest 15%, orchid swamp 13% | `Route 212 south marsh` → `swamp` (levels ≤ 4); includes the atlas land south of Pastoria | swamp 74%, orchid swamp 13% |
| **Sinnoh: Snowpoint, Lake Acuity, Routes 216-217** | deep snow everywhere, blizzards | snow biomes plus bare `rocky_mountains` (19% at Snowpoint, 42% at Acuity), forested highlands, cold shrubland | `Northern snowfield`: rocky mountains → `snowy_slopes`, forested highlands/forest/taiga → `snowy_taiga`, shrubland/plains → `snowy_plains` | Snowpoint and Acuity all snow; 216-217 snow except 10% rock in the Coronet spine south of the area |
| **Sinnoh: Mt. Coronet** | bare rock, snowy summit (Spear Pillar) | rock 26%, birch forest 22%, `snowy_badlands` 17% at the summit | `Mt. Coronet high ground` (levels ≥ 8): forests/clearings → `rocky_mountains`, snowy badlands → `jagged_peaks`, wintry forest → `snowy_slopes` | rock 67%, jagged peaks 17% |
| **Sinnoh: Route 227** | Stark Mountain's ash fall | forest, lush valley, shrubland, sparse jungle | `Route 227 ash fall` → `terralith:ashen_savanna` (volcano kept) | ashen savanna |
| **Sinnoh: Route 228** | sandstorm desert | brushland, shrubland, a little desert | `Route 228 desert` → `desert` | desert |
| **Sinnoh: Route 229 / Battle Zone south** | forest and tall grass | `mangrove_swamp`, jungle | `Route 229 forest` → `forest` | forest |
| **Hoenn: Route 111 desert** | sand desert with sandstorms, rock walls | red oasis 22%, wooded badlands 18%, bamboo jungle 16%, canyon 13%, desert 12% | `Route 111 desert` → `desert` (canyon edges kept); `Route 111 rock edges`: leftover badlands/bryce/white cliffs → `desert_canyon` | desert 85%, desert canyon 13% |
| **Hoenn: Route 113 and Fallarbor** | volcanic ash falling on grass all year | forested highlands 43% (Fallarbor 86%), volcanic peaks 21%, shrubland, badlands | `Route 113 and Fallarbor ash` → `terralith:ashen_savanna` (Mt. Chimney kept) | ashen savanna 71% (Fallarbor 86%), volcanic peaks 21% |
| **Hoenn: Petalburg Woods** | dense dim woods between Petalburg and Rustboro | `mushroom_fields` (38 tiles), rocky jungle, forested highlands | `Petalburg Woods` → `dark_forest` (its huge mushrooms keep the Shroomish nod) | dark forest |
| **Hoenn: Rusturf ridge** (east of Rustboro) | plain rock the tunnel cuts through | `volcanic_crater` | `Rusturf ridge` → `rocky_mountains` | rock |
| **Hoenn: Safari Zone** (north of Route 121) | grassland of Girafarig, Doduo, Phanpy, Rhyhorn; not in the atlas | jungle, forest, amethyst rainforest | `Hoenn Safari Zone` → `savanna` | savanna (23 tiles) |
| **Kanto: Viridian Forest** | dense leafy maze | `windswept_forest` 43%, forest 25%, dark forest 19% | `windswept_forest` → `forest` | forest 60%, dark forest 19% |
| **Kanto: Route 1 / Pallet** | open grass with ledges | birch forest 35% | birch forest on the route → `plains` | plains 34%, sunflower plains 14%, lush valley 12% |
| **Kanto: Seafoam Islands** | icy islands (ice caves) | the raised islet was beach only | `Seafoam Islands` → `frozen_peaks` (beach tiles included) | icy islet (9 tiles) |
| **Kanto: Safari Zone** | grassland with ponds (Tauros, Rhyhorn, Kangaskhan) | forest 34%, swamp 32%, meadow 32% | forest/meadow → `savanna`, swamp kept as the ponds | savanna 51%, swamp 32% |
| **Kanto: Routes 4-9** (around Celadon, Saffron, Cerulean) | ordinary grass and woods | `amethyst_canyon`, `moonlight_grove`, `moonlight_valley` (109 tiles) | → `plains`, `forest`, `terralith:shrubland` | ordinary |
| **Johto: Mt. Silver** | snow-covered peak | rocky mountains 98% | levels ≥ 8 → `snowy_slopes`, level 9 → `jagged_peaks` | jagged peaks 83%, snowy slopes 16% |
| **Johto: Ice Path** | frozen pass through the mountain | alpine highlands 75%, forested highlands 24% | `Ice Path crest` (levels ≥ 8) → `snowy_slopes` / `snowy_taiga`; the cave itself stays natural | snowy slopes 75%, snowy taiga 24% |
| **Johto: Lake of Rage** | grass and trees around the lake | taiga 76%, `sakura_grove` 18% | sakura → `forest` | taiga 76%, forest 18% |
| **Johto: Safari Zone** (HGSS) | many habitat areas (plains, savannah, desert, swamp, forest…) | orchid swamp 77%, flower forest 10% | small `savanna` and `desert` areas beside the swamp | orchid swamp 61%, savanna 8%, desert 8%, flower forest 10% |
| **Johto: Routes 47-48 / Cianwood** | sea cliffs and grassy hills | `sakura_grove` over the whole island | → `windswept_hills` | windswept hills |
| **Unova: Desert Resort and Route 4** | sand and sandstorms, Relic Castle buried in it | arid highlands 34%, lush desert 24%, oasis 19%, brushland, eroded badlands | → `desert`; `ancient_sands` round Relic Castle; leftover eroded badlands on the rim → `desert_canyon` | desert 65%, ancient sands 17% (Route 4: desert 60%) |
| **Unova: Icirrus and Route 8** | marsh (flooded 3 seasons of 4), snowy in winter | swamp 53%, taiga 28%; Route 8 was steppe | `Icirrus marsh and Route 8` → `swamp` (levels ≤ 5); `Icirrus winter fringe` → `terralith:ice_marsh` north of the city | swamp 67%, ice marsh 14% |
| **Unova: Lostlorn Forest** | thick forest north of Route 16 | lush valley, flower forest | `Lostlorn Forest` → `dark_forest` | dark forest (23 tiles) |

## Checked and already right

| Place | In the games | Our biomes |
|---|---|---|
| Sinnoh: Eterna Forest | dense old forest | dark forest 33%, forest 27%, old-growth birch 24% |
| Sinnoh: Iron Island | rocky mine island | `rocky_mountains` islet |
| Sinnoh: Stark Mountain | volcano | volcanic peaks |
| Sinnoh: Floaroma | flower fields | flower forest, meadow, sunflower plains |
| Sinnoh: Lake Verity / Lake Valor | lake in woods / lakeside resort | old-growth pine taiga / meadow |
| Hoenn: Route 119 | rainforest, tall grass, river | jungle, rocky jungle, cloud forest, Terralith amethyst rainforest |
| Hoenn: Fortree | treehouse city in the rainforest | jungle around the (plains) town |
| Hoenn: Mt. Chimney / Lavaridge | volcano / hot-spring town at its foot | volcanic peaks 79% / volcanic crater 68% |
| Hoenn: Route 120 | rainy woods, tall grass | jungle, rocky jungle |
| Hoenn: Sootopolis | city inside a flooded crater | `terralith:caldera` ring |
| Kanto: Cinnabar | volcanic island | volcanic peaks |
| Kanto: Mt. Moon | rocky mountain | rocky mountains 83% |
| Johto: Ilex Forest | dark, dense forest | dark forest, forest, old-growth birch |
| Johto: National Park | park lawns, flowers, trees | forest, flower forest, meadow |
| Johto: Mahogany | mountain town | forested highlands |
| Unova: Pinwheel Forest | dense forest | old-growth birch, dark forest, forest |
| Unova: Twist Mountain | rocky mine mountain | rocky mountains 89% |
| Unova: Dragonspiral Tower | cold grassland north of Icirrus | taiga (cold, no snow: matches 3 seasons) |
| Unova: Village Bridge | river village in woods | birch forest, valley clearing |
| Unova: Reversal Mountain | volcano | volcanic peaks |
| Unova: White Forest | forest | forest |

## Could not be matched exactly

- **Seasons.** Minecraft has none. Icirrus and Dragonspiral use their 3-season look (marsh, cold grass); the only winter nod is
  the ice-marsh fringe north of Icirrus. A permanent-winter Dragonspiral (`snowy_taiga`) is an option if wanted.
- **Weather.** Route 119/120/212 rain, Route 111/228 sandstorms and Snowpoint blizzards are weather in the games; Minecraft
  weather is global. The biomes are chosen so the ground reads right (desert sand, swamp, snow).
- **Hot springs.** `terralith:yellowstone` (the natural pick for Lavaridge) is replaced by COBBLEVERSE; the converter's
  stand-in `terralith:volcanic_crater` stays.
- **Tropical jungle.** `terralith:tropical_jungle` and `terralith:jungle_mountains` are replaced; Route 119 uses `jungle`,
  `terralith:rocky_jungle`, `cloud_forest` and `amethyst_rainforest` instead.
- **Marsh water height (fixed later).** The Great Marsh and Route 8 sat on the atlas's level-3 to level-5 ground, too high
  for standing water. `ELEVATION_FIXES` now lowers both to level 0 (about Y 63-66), stepping back up one level per tile, and
  adds shallow round pools (Cobble Regions `circle` lakes, 2 blocks under the ground) away from roads and towns. Pastoria and
  Icirrus stay at level 1. Lake Valor (Y 94), Twist Mountain and the ground beyond the ramp keep their height; the slope
  never steps more than one level to a neighbour. The Great Marsh lowland reaches the coast by Route 213, so its drainage
  river runs at Y 62 all the way to the sea. Route 212 west of the marsh stays on the plateau and ramps down.
- **Beaches.** Undella's beach and Route 213 come from the coast, which the converter leaves to Cobble Regions; Route 213's inland
  `birch_taiga` east of Pastoria is unchanged.
- **Towns are flat biomes.** Towns take one flat biome (`FLAT_TOWN_BIOMES`), so Pastoria is `plains` inside its marsh and
  Fortree `plains` inside its jungle; the surroundings carry the look.
- **Kept as judgement calls (not game places, or harmless nods):** `lavender_forest` around Lavender Town, cherry and sakura
  groves at Ecruteak and Azalea, amethyst rainforest at the Weather Institute, `bryce_canyon` north of Ecruteak, wooded
  badlands in Unova's far north-east, 2 tiles of `pale_garden` on Kanto's Route 15 (VanillaBackport; creaking at night),
  swamp around Fuchsia, forested Mt. Pyre.
