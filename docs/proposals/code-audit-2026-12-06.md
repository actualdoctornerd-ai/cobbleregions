# Code audit, 2026-12-06

Read-only audit of `src/main/java/dev/cobbleregions` and `tools/` against the AGENTS.md principles. Line numbers are
from the working tree on 2026-12-06 (with other agents' uncommitted changes in it).

## Summary

1. **Towns are the hot spot.** A village is laid out on ground that changes afterwards (two-phase town mask), and about ten later passes level, cut, fill, move, re-roll or add to it. Fix the order and most of them can go.
2. **Ground lookups are written about ten times**, each with its own idea of what counts as ground, plant or natural block. There are also 4 "natural ground" block lists and 3 copies of the footprint-median height.
3. **Vanilla already does much of this:** structure beards (terrain_adaptation) instead of hand-made foundations, aprons and cuts; real structure pieces instead of templates placed by hand per chunk; biome tags instead of matching words in biome names.
4. **Files have grown past the split plans:** Places 4,738 lines (K-02 says 2,967), CobbleRegionsState 1,379 (K-03: 1,087), ChunkGeneratorMixin 976 (K-04: 821), convert_atlas.py 4,762 (K-05: 3,896). `Places.column` alone is 492 lines.
5. **Region facts are still in code:** the K-10 tables, plus `SMOOTHING['protect']` (24 named places, not in K-10's list), the Kanto town list in NpcFilter, and lakes recognised by "crater" in their name. There are 6 unused members and about 8 old before/after switches.

## 1. Duplication

Areas: TH = towns/buildings, RBS = routes/roads, LMW = terrain/water, C = caves, P = POI, GK = maps/converter.

| Finding | Where | Suggested consolidation | Size | Risk |
|---|---|---|---|---|
| Pokémon Centers placed by six paths, each with its own height rule (already reported) | ChunkGeneratorMixin BASICS:576, insertBuildings:606, fillTown:845; RouteCenters; Cities centerSpots; FLOATING_TOWN_CENTER | One `CenterPlacer` (pick spot, entrance floor via StructureReference, one foundation rule), used by town, route and city | M | med (TH) |
| Footprint median ground (same 9 points, OCEAN_FLOOR_WG) | Anchoring.java:111 and ChunkGeneratorMixin.java:763 (identical), StructureMixin.java:93-99 (inline), SuburbBand.java:347 (5-point) | `world/Ground.footprint(box, gen, rs, heightmap)` | S | low |
| Top-ground scan of placed blocks, each skipping a different set | RoadDecorator.ground:364, PortDecorator.groundTop:491, SuburbBand.groundBelowPlants:580, SurfacePaintMixin.topBlock:249, HoleCover.topSolid:87, TownGround.streetHeight:45-49, Waystones.placeOnBase:203-205, CobbleRegionsState.buildAprons:639 | One `GroundScan.top(level, x, z, from)` plus `isGround`/`isPlant` | M | med (±1 block at some spots) |
| "Not ground / plant" predicates | RoadDecorator.isClutter:377, Cities.isVegetation:998, TownGround.standsOnGround:72, SetPieces.solid:86, Grounding.ground/hollow:126-131 | Fold into the same GroundScan | S | low |
| "Natural ground" block lists (4 different) | CobbleRegionsState.natural:546, buildAprons inline:646, SeaRoutes.natural:908, Waystones.placeAt:592 | One block tag `#cobbleregions:natural_ground` | S | low |
| Levelling a footprint (clear above, fill below) | CobbleRegionsState.buildFoundations:417, RouteCenters.build:66-84, SuburbBand.pad:408, Cities.placeCity:838-856, SetPieces.fillDown:89, PortDecorator.fill:505, CityHarbour.down:239 | One `Foundation.level(box, floor, depth)` helper; longer term vanilla beard (table 4) | M | med |
| Template placed by hand, clipped to the chunk | RouteCenters.build:85-89, SetPieces.place:76-83, SuburbBand.place:397-403, Cities.placeCity:861-873 and :971 | One `ChunkTemplates.place(...)`; longer term real structure pieces (table 4) | S | low |
| Village piece kinds from name lists | ChunkGeneratorMixin NOT_BUILDINGS:54, NOT_COUNTED:390, PROTECTED:459, KEEP_WHOLE:467, isVillageGym:593, isFarm:913, isBuilding:936, "mountain":299; CobbleRegionsState NOT_FOUNDATIONS:372, foundationWorthy:380, "mountain":358; Waystones.isCenterName:363 | `world/PieceKinds` (building, street, decoration, farm, Center, gym, protected, terraced) | S | low (TH) |
| Biome or cave-style words matched in names | Palettes.fromBiome:128, Palettes.trail:100, Palettes.caveWall:111, SurfacePaintMixin.resurface:191, SurfacePaintMixin.deckLip:369, SeaRoutes.climate:913, RouteCenters.templateFor:175, Places.ruinFor:4326 | Resolve once: a `CaveStyle` enum for styles, biome tags for biomes (table 4) | M | low |
| Distance to a polyline, nine copies in Places plus two in SeaRoutes | Places nearestRoad:1315, roadDistance:1330, touchesRoad:1347, distanceTo:3558, nearestRoute:3711, nearRouteLine:4392, nearestCaveRoute:4658, caveRouteDistance:4678, touchesTunnel:4709; SeaRoutes lineDist:290, segDist:707 | One `Polyline` type (project, distance, box test, grid index) for Road, Tunnel, River and SeaRoute | M | low (RBS) |
| Routes shaped in two languages | Converter meander, chaikin and seek_valley (convert_atlas.py:3060-3062, add_switchbacks:1880), then Java wobble on the same roads (Places:3392), townDescent:1721 switchbacks, seekValley for rivers (:2148) | Pick one owner for route shape. The converter fits region-maps.md (the map holds the shape), and Java only grades it | L | high (RBS, GK) |
| Box-in-lake 5-point test | ChunkGeneratorMixin.inLake:553, StructureMixin.java:138-146 | `Places.boxInLake` | S | low |
| Noise and hash helpers | valueNoise in Places:625, SurfacePaintMixin:237, SeaRoutes:962; smoothstep in Places:4632, WorldMask:226, SeaRoutes:969; hash in SurfacePaintMixin:495, SeaRoutes:958, SuburbBand:75, CityHarbour:84 | One `util/Noise` (or vanilla `Mth`/`ImprovedNoise`) | S | low |
| 8-chunk reference reach clamp | ChunkGeneratorMixin:684-688, Anchoring:45-49 | One `Reach.clamp(box, chunk)` | S | low |
| Tree suppression in 3 blockers plus 2 clean-ups | RoadClearanceMixin:98-99 → Cities.blocksTree:986, SuburbBand.blocksTree:372, CobbleRegionsState.blocksTree:405; clearing again in RoadDecorator:60-71 and RouteCenters.build:73-77 | One "no-tree zone" query in the state | S | low |

## 2. Downstream repair passes

| Finding | Where | Fix this step instead | Size | Risk |
|---|---|---|---|---|
| Strays levelled, CCS pieces moved, street pits filled, street heightmap patched, aprons raised, banks cut, foundations filled | levelStrays:292, levelCcs:340 (ChunkGeneratorMixin); fillStreetPits:491, buildAprons:615, buildCuts:558, buildFoundations:417 (CobbleRegionsState); TownGround:36 via GravityProcessorMixin | **Town level and flat area.** Today the jigsaw is laid out under a provisional tile-wide flattening (Places.townWeight:3163, FORCING), and recordTownMask (CobbleRegionsState:341) then narrows the flattening to the built boxes. Fix the town's flat area and level from the map before the jigsaw runs, so the village is laid out on final ground, and let the village's own beard handle the edges | L | high (TH, LMW) |
| Village post-editing: clip, trim, farm cap, extra copied houses, 48 layout re-rolls | clipToTown:483, trimVillage:785, limitFarms:921, fillTown:845, generateWith:242 | **Choice of village and town size** (converter `VILLAGE_STYLE`, `TOWN_MAX_BUILDINGS`). Principle 3: take COBBLEVERSE's village as it comes, or give each town a pool of its own; don't edit the jigsaw's output | L | high (TH) |
| Landmarks moved off roads after anchoring | ChunkGeneratorMixin.offRoads:509 | **Pad and route end.** Places.snapToLandPads:3512 runs routes 3 blocks into the pad; size the pad from the structure's footprint and end the route at its rim | M | med (RBS, P) |
| Holes from features into our caves, covered twice; coverAround writes into 3x3 chunks | HoleCover.cover via SurfacePaintMixin:63, HoleCover.coverAround via ChunkGeneratorMixin:142 | **Cave roof in ShapeFunctions** (a minimum rock cover over routes and halls), or a feature guard like RoadCarverMixin | M | med (C) |
| Bare stone laid back to grass or sand | SurfacePaintMixin.resurface:183 | **Likely cause, to verify:** RandomStateMixin:88 passes `initialDensityWithoutJaggedness` through unchanged, so vanilla's preliminary surface (used by surface rules) still sees the old hill. Wrap it with the same shaping | M | med (LMW) |
| Cave features left floating in lakes are cleared | LakeCleanupMixin:51 onwards | **Lake water at the aquifer stage**, as RoadAquiferMixin does for roads, so features see water when they are placed | M | med (LMW) |
| Road cleared again after RoadClearanceMixin | RoadDecorator:60-71 (also writes an 8-block ring outside its chunk) | Fine for crowns from neighbouring chunks; keep, but limit it to this chunk | S | low |

## 3. Oversized files and methods

| Finding | Where | Natural pieces | Size | Risk |
|---|---|---|---|---|
| Places.java, 4,738 lines; column() 492, profile() 346, constructor 290 | world/Places.java:2448, :860, :1405 | Parser (ctor, rc/path/options); RouteNetwork (join, forks, snap, merge, wobble, avoidLakes, switchbacks) ~900; RoadProfile (profile, grades, spans) ~450; Caves (Tunnel, Cavern, SideCavern, Trail, hall, mouth, apron) ~900; Water (Lake, River) ~500; TownShape ~250; Pads ~200. Split column() into per-module `contribute(ColumnBuilder)`. **K-02 still fits**, but its line count is stale and it should name RouteNetwork, RoadProfile and the column() split | L | med |
| CobbleRegionsState.java, 1,379 lines; constructor 169 | world/CobbleRegionsState.java:86 | ForcedRequests (:55-340), Groundwork (:341-666), StreetStore with waystone claims and decks (:667-877), RoutePadPlanner (:878-1045), BiomeOverride (:1145-1379). **K-03 fits**; do the town-ground fix first, so Groundwork is deleted rather than moved | M | low |
| ChunkGeneratorMixin.java, 976 lines; insertBuildings 155 | mixin/ChunkGeneratorMixin.java:606 | Thin hooks (~150 lines); gen/TownAssembly (generate*, insert, trim, fill, clip, level); world/PieceKinds. **K-04 fits** (stale count) | M | low |
| convert_atlas.py, 4,762 lines | build_places 439 (:2832), smooth_biomes 315 (:1069), cave_connectors 283 (:3497), main 249, build_grids 212, plan_towns 159 | **K-05 fits** (tables, biome passes, places, writers); the tables shrink as K-10 goes on | L | med |
| Cities.java, 1,001 lines; plan 164, placeCity 151 | gen/Cities.java:354, :824 | CityMeta (parse :118-300), CityPlanner (:338-617), CityBuilder (:735-1000) | M | low |
| SeaRoutes.java, 973 lines | gen/SeaRoutes.java | Planner (:98-745), SeabedPath decorator (:749-970) | S | low |
| SetPieces.java, 909 lines; planWalk 172 | gen/SetPieces.java:630 | One class per set piece: CableCar, SolarWalkway, GlitterLighthouse | S | low |
| StructureCheck.java, 918 lines (dev audit) | command/StructureCheck.java:401 site0 | SiteCheck, CityCheck, RoadWalk, image output | S | low |

## 4. Hand-rolled code that vanilla or a mod already provides

| Finding | Where | Use instead | Size | Risk |
|---|---|---|---|---|
| Foundations, aprons and cuts round buildings (~240 lines) | CobbleRegionsState:417-660, addInsertFoundation:399, Anchoring addLandmarkFoundation:114 | `terrain_adaptation` (beard_thin / beard_box) on the `cobbleregions:*` wrapper structures and landmarks. Forced starts are real StructureStarts, so the Beardifier applies; BeardifierMixin already hooks it | M | med |
| Route Centers, set pieces, city tiles and suburb lots placed per chunk at the end of features | RouteCenters, SetPieces, Cities.placeCity, SuburbBand.place | Register them as structures with pieces through the existing forced-request path (CobbleRegionsState.Request). That gives beard, clipping, `/locate` and references | L | med |
| Biome kind from words in the id | see table 1 | Conventional biome tags (`#c:is_snowy`, `#c:is_desert`, `#minecraft:is_badlands`, `#c:is_swamp`, `#c:is_jungle`, `#minecraft:is_taiga`, `#minecraft:is_mountain`). Check that Terralith tags its biomes | M | low |
| Street heights patched inside GravityProcessor | GravityProcessorMixin, TownGround | Not needed once the town ground is final before the jigsaw (table 2) | S | low |
| Natural-ground and plant lists | see table 1 | Block tags (`#minecraft:dirt`, `#minecraft:replaceable`, own tag) | S | low |

## 5. Region facts in code that belong in the maps

| Finding | Where | Suggested consolidation | Size | Risk |
|---|---|---|---|---|
| K-10 tables still in the converter | convert_atlas.py TOWN_BIOME:70, BIG_CITIES:138, THEMED_VILLAGE:207, CCS_TOWNS:214, VILLAGE_STYLE:217, TOWN_MAX_BUILDINGS:247, SMALL_VILLAGE:251, FLOATING_TOWN_CENTER:255, RUINS:425, PORT_TOWNS:571, ATLAS_COAST_FIXES:598, TOWN_GROWTH:621, BIOME_FIXES:641, ELEVATION_FIXES:1516, LAND_EXTENSIONS:1544, LAKE_TWEAKS:1571, CAVE_BIOMES:1651 | Continue K-10 | L | med (GK) |
| **Not on K-10's list:** biome-smoothing protect zones (24 named places with coordinates), the region list, the world layout | convert_atlas.py SMOOTHING['protect'] :973-998, SMOOTHING['regions'] :968, WORLD_MAP :1804 | Bake the protected zones into `grid` (they are biome corrections), and put the layout in the source file. Add them to K-10's table | M | low (GK) |
| Kanto towns and Pallet hard-coded for NPC filtering | gen/NpcFilter.java:21-33 | Read the region and town from the map (landmass or town field) | S | low (TH) |
| Lakes recognised by "crater" in the name | LakeCleanupMixin.java:51, Places.java:3613, :3641 | A lake flag in the map (`lakes[].crater`) | S | low (LMW) |
| Mt. Moon henge chosen by `owner.contains("Moon")` | Places.java:4332 | A cave map field (`caveSystems[].ruin`), or a landmark spot entry | S | low (C) |

## 6. Dead code and old switches

| Finding | Where | Suggested action | Size | Risk |
|---|---|---|---|---|
| Unused members | CobbleRegionsState.addFoundation:391 (plus a doubled javadoc :392-393), Places.rimAt:3067, Places.cavernWater:3133, Places.ROAD_MARGIN:34, PortDecorator.lightOf:50, SetPieces.SIZES:63 | Delete | S | low |
| Suburbs off by default: homes, shops and fields only run with `-Dcobbleregions.suburbs=true` | SuburbBand.java:55, :175-280, field:476, addField:281 | Maintainer decides: delete, or make it a config key | S | low |
| Old cave designs kept behind properties | `routeChambers` Places:4030 ("replaced by side caverns"); `caveShape=carve` Places:1380 with branches in ShapeFunctions:145/171 and SurfacePaintMixin:123; `naturalCaves` Places:4021 | Delete the old paths | M | low (C) |
| Before/after toggles for accepted fixes | `townGround` TownGround:28, `padBlend` Places:611, `ccsNpcs` CcsNpcs:62, `caveBias` ShapeFunctions:143, `skyStats` ("old vs new rule") CobbleRegionsCommand:307, `oceanStats` :354 | Remove; keep the test harness properties (preview, pregen, testCommands, check*) | S | low |
| One-off migration script | tools/patch_ccs_npcs.py (for worlds made before CcsNpcs) | Remove if no such world is still in use | S | low |

## Top 5 to do first

1. **Town ground before the jigsaw** (table 2, row 1). Fixing the town's flat area and level from the map before the village is laid out removes the cause behind levelStrays, levelCcs, fillStreetPits, TownGround and most aprons, cuts and foundations. This is the source of most "simple" town bugs.
2. **Beards instead of hand-made foundations** (table 4, row 1). Once 1 is done, terrain_adaptation on the wrapper structures replaces ~240 lines and the Center height rules with one vanilla mechanism.
3. **One Center placer plus `PieceKinds`** (table 1, rows 1 and 8). Six Center paths and ten name lists today decide the same "what is this piece, where does it stand" question differently.
4. **One `GroundScan` and a natural-ground tag** (table 1, rows 3-5). These are small, low-risk changes, and they end the ±1-block disagreements between decorators, waystones, ports and audits.
5. **Update K-02, K-03 and K-04 before anyone starts them.** The files are 25-60% bigger than the plans say. Split along the pieces above, and do items 1-3 first, so code is deleted rather than moved into new files.
