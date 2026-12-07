# Region maps: the process and the target

Agreed with the maintainer on 2026-12-05. This is how regions are built, and where every per-region fact lives.

## The process

1. **Build the maps for each region** in `regions/source/region-plans.json`. A region is four maps, and together they
   should give a strong visual of what the world will look like:
   - **Biome:** the surface biome of every cell (`grid`), including coasts, islands and the biome corrections.
   - **Elevation:** the ground height of every cell (`elevation.bedY`), with peaks, ridges, valleys, wetlands and lakes.
   - **Routes + cities + POI:**
     - towns and cities, with their kind, size, style and port side;
     - every route, split into stretches with their travel mode (land, bridge, Surf, tunnel, boat);
     - landmarks and legendary sites.
   - **Caves (the underground map):** every cave system and its footprint (`cavesGrid`, `cavePlan`), its cave biomes,
     and where it opens: the route, town or island each entrance surfaces at.
2. **Apply the generic code.** `tools/convert_atlas.py` and the mod turn any region's maps into the world: scaling,
   road shaping and switchbacks, tunnels and cave passages, rivers, lakes, smoothing, structure placement. This code
   names no region, town, route or cave.
3. **Spot changes for significant structures:** legendary sites, Leagues, gyms, story buildings, set-piece
   landmarks (which structure, its pad, its facing). These are the only per-place tables left in code.

Adding a region is then: build its four maps, add its spot changes, regenerate.

## Rules

- **A per-region fact goes in the maps, not the converter.** Examples:
  - a cave that opens on Route 42;
  - a route that is a tunnel for one stretch;
  - a coast drawn wrong;
  - a ridge over a tunnel;
  - a town's port side.

  Don't add a new region-specific table to `convert_atlas.py`. If the map format can't express the fact yet, extend
  the format (and [region-plans.md](region-plans.md)) and teach the converter to read it.
- **Generic rules stay in code**, such as route grades, smoothing, biome fallbacks, pack bans and scale handling.
- **Review the four maps before generating a world.** `tools/render_region_maps.py` draws them for each region from
  the source file. The converter's own preview (`tools/render_cobbleregions_maps.py`) shows the converted result.
- **Generated files** (`regions/atlas*`) are still never edited by hand.

## Moving the converter's tables into the maps

When this was agreed, many per-region facts still lived in converter tables. Moving them is a refactor, so it is
checked by regenerating and comparing against the output from before the move:
- **Data moves** (routes, caves, towns) must give byte-identical output.
- **Grid bakes** (biome, elevation, coast) may differ where the converter's tile grid is finer than the source
  cells. These are checked with renders.

| Converter table | Map | Where it goes |
|---|---|---|
| `ROUTE_FIXES`, `ROUTE_CAVES`, `ROUTE_FROM_CAVERN` | Routes | **moved:** `routes[].stretches`, `routes[].throughCave`, `routes[].fromCave` |
| `ISLAND_BOATS` | Caves | **moved:** `caveSystems[].boatFrom` (the converter still finds the sea path) |
| `CAVERN_ACCESS` | Caves | **moved:** `caveSystems[].access` (`CAVERN_ACCESS_REACH` stays: a generic search distance) |
| `CAVE_BIOMES` | Caves | **moved:** `caveBiomes` (baking into `cavesGrid` is optional, checked with renders) |
| `PORT_TOWNS`, `TOWN_GROWTH`, `TOWN_BIOME`, `TOWN_MAX_BUILDINGS`, `SMALL_VILLAGE`, `VILLAGE_STYLE`, `THEMED_VILLAGE`, `CCS_TOWNS`, `BIG_CITIES`, `FLOATING_TOWN_CENTER` | Routes + cities + POI | **moved:** fields on `towns[]` (`port`, `growth`, `townBiome`, `maxBuildings`, `smallVillage`, `villageStyle`, `themedVillage`, `handMade`, `bigCity`, `center`) |
| `RUINS` | Routes + cities + POI | **moved:** `sites[]` (beside `landmarks[]`, which the games' atlas fills) |
| The landmass list, `WORLD_MAP`, `SMOOTHING['regions']`, the spawn town | — | **moved:** `world` (landmasses, world-map boxes, placement order, `spawnTown`); every region is smoothed |
| NpcFilter's Kanto towns and Pallet; crater lakes by name; Mt. Moon's henge by name (mod code) | Routes + cities + POI, Caves | **moved:** `npcs` on maps and towns; `"crater": true` on the lake; `caveSystems[].ruin` |
| `ATLAS_COAST_FIXES`, `LAND_EXTENSIONS` | Biome + elevation | **moved:** `coastFixes` (Unova; the other regions' coasts are baked), `landExtensions` (some reach past the frame) |
| `BIOME_FIXES`, `SMOOTHING['protect']` | Biome | **moved:** `biomeFixes`, `smoothingProtect` (some fixes depend on elevation or run after smoothing, so they stay rules) |
| `ELEVATION_FIXES`, `LAKE_TWEAKS` | Elevation | **moved:** `elevationFixes`, `lakeTweaks` |
| `LEGENDARY`, `LEGENDARY_MOVES`, `LEAGUES`, `LEAGUE_LINK`, `GYMS`, `TOWN_BUILDINGS`, `STORY_BUILDINGS`, `STORY_LANDMARKS`, `LANDMARK_PADS`, `CAVERN_STRUCTURES`, `SEA_STRUCTURES`, `SUMMIT_SITES`, `PAD_Y`, `FRONT` | — | stay: spot changes for significant structures |

Progress is tracked as task K-10 in [TASKS.md](../TASKS.md).
