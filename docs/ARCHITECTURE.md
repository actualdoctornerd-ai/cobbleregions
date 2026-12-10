# Architecture

How Cobble Regions turns a region map into a Minecraft world, and where each part of that lives in the code.
Read this first, then the guide for the area you're working on:

- [../README.md](../README.md): what the mod does, from a player's point of view.
- [guides/map-format.md](guides/map-format.md): the matrix, features and places files.
- [guides/config-reference.md](guides/config-reference.md): every key in `cobbleregions.json`.
- [guides/converter.md](guides/converter.md): `tools/convert_atlas.py`, from the atlas to `regions/atlas`.
- [guides/testing.md](guides/testing.md): building, test worlds, audits.
- [guides/structures.md](guides/structures.md): the city builds, kits and set pieces (prototypes to resources).
- [ROADMAP.md](ROADMAP.md) and [TASKS.md](TASKS.md): what's left to do and who's on it.
- [research/](research/): older proposals and audits. Background only; the code and these guides are current.

## 1. The big picture

Cobble Regions doesn't generate terrain itself. Minecraft's normal generator (vanilla, COBBLEVERSE's terrain
datapack, or Terralith) still builds every hill, cave, ore and tree. Cobble Regions changes a few of the inputs to
that generator, so oceans, coasts, mountains and biomes land where the map says. Then it adds its own things on top:
towns, roads, tunnels, cities and landmarks.

The map starts life as an atlas: `region-plans.json`, a hand-made plan of each region traced from the games (a copy
lives at `regions/source/region-plans.json`). The converter turns it into a Cobble Regions config folder. The build
packs that folder into the jar. When a new world starts, the mod copies it into the world, and that copy is what the
world uses for the rest of its life.

```
regions/source/region-plans.json            the atlas (biome tiles, elevation, towns, routes, caves, sites)
        |
        |  python tools/convert_atlas.py <atlas> regions/atlas [--scale normal|test]
        v
regions/atlas/                              the Cobble Regions config (checked in)
  cobbleregions.json                        legend, structure codes, rules, landmass list, fallbacks
  <region>.txt                              biome matrix, one code per 80-block cell
  <region>.elevation.txt                    height level 0-9 per cell
  <region>.features.txt                     T town, R road, C cave route, E entrance, W sea route, L landmark
  <region>.places.json                      towns, routes, caves, caverns, lakes, rivers, ports, landmarks
  conversion-report.md                      every decision the converter made (not shipped)
        |
        |  ./gradlew build   (processResources + atlasIndex)
        v
jar: cobbleregions_defaults/ + index.txt    the built-in map
        |
        |  first start of a NEW world (config/ConfigLoader)
        |  (a config/cobbleregions/cobbleregions.json on the server wins over the built-in map)
        v
<world>/cobbleregions/                      the world's own frozen copy
        |
        |  SERVER_STARTING: CobbleRegions.setup()
        v
Landmass (per matrix) + Places (per features/places) -> WorldMask -> CobbleRegionsState (one per world)
        |
        |  density-function wraps, mixins and end-of-features hooks
        v
the generated chunks
```

`CobbleRegions.setup()` (in `CobbleRegions.java`) runs on `SERVER_STARTING`, before the overworld's `RandomState`
exists. It:

1. loads the config (`ConfigLoader`) and parses each landmass (`Landmass.parse`) and its places (`new Places`);
2. checks for Terralith and indexes what's installed (`Availability.init`);
3. builds the `WorldMask` and the `CobbleRegionsState`, and stores the state in a static (`CobbleRegionsState.get()`);
4. swaps the values behind the registry entries `overworld/continents`, `overworld/erosion` (only if any cell sets
   erosion or elevation) and `overworld/ridges` (only if there are rivers) for wrapped versions.

A bad config throws on purpose: generating a plain vanilla world quietly would be worse than not starting.

## 2. The worldgen pipeline, stage by stage

The stages follow Minecraft's chunk status order. "Hook" is where Cobble Regions gets in.

### World creation and server start

| Class | Hook | What it does |
|---|---|---|
| `mixin/ServerMainMixin` + `mixin/SettingsAccessor` | `net.minecraft.server.Main.loadOrCreateConfig` HEAD | Dedicated server: reads server.properties' `level-type` before the datapacks are picked, and marks a new world (no level.dat yet) of the Cobble Regions type for `PackOrderMixin`. |
| `mixin/PackOrderMixin` | `MinecraftServer.configurePackRepository` RETURN | Dedicated server, new Cobble Regions worlds only (the mark above): switches on the config's `enableDatapacks` (COBBLEVERSE's Johto, Hoenn and Sinnoh packs) and Terralith if installed, loaded last so it beats COBBLEVERSE's trimmed copy. The list logic is `CobbleRegions.NewWorldPacks` (unit-tested). |
| `mixin/CreateWorldScreenMixin` (client) | `CreateWorldScreen.<init>` TAIL: a `WorldCreationUiState` listener | The Create World screen loads its datapacks before World Type is chosen. When World Type changes to Cobble Regions, it switches the same packs on (Terralith last) through vanilla's Data Packs reload (`tryApplyNewDataPacks`); when it changes away, it switches off only the packs it added. A Default world stays plain; packs picked by hand in Data Packs stay. |
| `world/RegionsChunkGenerator` | world preset `cobbleregions:cobble_regions` | The "Cobble Regions" world type: its overworld generator is vanilla's noise generator under its own type (`cobbleregions:regions`, made extendable by `cobbleregions.accesswidener`), which marks the world in level.dat. |
| `mixin/WorldDimensionsMixin` | `WorldDimensions.bake` RETURN | A datapack's `dimension/overworld.json` (Terralith ships one) wins over the world type's overworld when they are merged, at creation and on every load. For a Cobble Regions world this puts the datapack's biomes and noise settings back on our generator type. |
| `CobbleRegions.setup` | `SERVER_STARTING` | Only for a world of that type, or one that already has its `cobbleregions/` folder (made before the world type): builds the state and wraps the density functions (above). Any other world gets no state, and every hook checks for it. |
| `gen/CityBiome.init` | `SERVER_STARTING` | Finds the `cobbleregions:city` biome holder for the big cities. |
| `gen/Waystones.init` | `SERVER_STARTING` | Subscribes to Waystones' naming event by reflection. |
| `mixin/MinecraftServerMixin` | `setInitialSpawn` | New worlds spawn on the landmass marked `"spawn": true` (Pallet Town). |
| `mixin/StrongholdRingMixin` | `ChunkGeneratorStructureState.generateRingPositions` | Moves the nearest stronghold ring position under a landmass the map asks for. |
| `command/CobbleRegionsCommand.onServerStarted` | `SERVER_STARTED` | Checks that the wrap reached the noise router, builds the League link once (`gen/LeagueLink`), runs dev hooks (preview, pregen, structure check). |

### 1. Noise and density (shape of the land)

| Class | What it does |
|---|---|
| `gen/MaskedContinents` | Wraps continentalness. Every terrain spline and the biome climate read it, so land, coast and ocean follow the matrix. Formula in the README. |
| `gen/MaskedErosion` | Wraps erosion: low for peaks, high for flat land, from legend `erosion` and elevation levels. |
| `gen/MaskedRidges` | Wraps ridges (weirdness) toward zero along atlas rivers, so vanilla's own valley and river band makes the river. |
| `mixin/RandomStateMixin` | After the noise router is built: hands a `HeightEstimator` to every `Places`, applies pending masks, and rebuilds `finalDensity` with sky islands and the shaping functions. Only the world's real seed sets heights. |
| `gen/ShapeFunctions` | `final' = min(final * Keep + Target, Carve)`: flattens towns, pads and road beds to their planned level, and carves cave routes and caverns. Kept as vanilla nodes so C2ME's compiler still works. |
| `gen/SkyIslandDensity` | `max(final, islands)` for the floating islands (`world/SkyIslands`). |
| `gen/HeightEstimator` | Finds the natural ground of a column from the final density without generating chunks. It's used to pick town levels, road grades and pad heights. |
| `gen/HeightStore` | Keeps those heights in the world folder (`cobbleregions/ground-heights.bin`) for the next start; thrown away when the seed, the jar or the maps change. |

`world/WorldMask` answers "how much ocean, map land or vanilla is this column?" from the landmasses
(`world/Landmass`), the islets (`world/Islets`) and the exclusion zones. `world/Places` answers "is this column in a
town, on a road, in a tunnel, under a pad?" and returns a `Places.Column`. Shaping, painting and decoration all read
these two.

### 2. Biomes

| Class | What it does |
|---|---|
| `mixin/MultiNoiseBiomeSourceMixin` | Replaces the natural biome with the matrix biome on land cells. Ocean, beach, river and cave biomes stay natural, except that oceans and beaches take the kind the coast's climate calls for (`StateBiomes.climateOcean`, `climateShore`: snowy, gravel or sand beach). Goes through `CobbleRegionsState.overrideBiome`. |
| `world/BiomeFallbacks` | Resolves map biome ids at load time. A missing Terralith or Vanilla Backport biome gets its stand-in from `biomeFallbacks`. |
| `gen/CityBiome` + `mixin/BiomeSourceCityMixin` | Gives big cities and the inner suburb band the `cobbleregions:city` biome (its own spawn pool, no features), and adds it to the biome source's possible biomes. |

### 3. Surface

| Class | Hook | What it does |
|---|---|---|
| `mixin/SurfacePaintMixin` | `NoiseBasedChunkGenerator.buildSurface` TAIL | Calls `gen/SurfacePaint`: ground and water there, road surfaces in `gen/RoadPaint` (`gen/Palettes`), bridge decks in `gen/Bridges`, cave floors, lanterns, rails and pools in `gen/CavePaint`. Runs before trees, so vegetation stays off roads by itself. |

### 4. Carvers and aquifers

| Class | Hook | What it does |
|---|---|---|
| `mixin/CarverGuardMixin` | `applyCarvers` HEAD | Marks the road corridor as already carved, so caves and ravines skip it. |
| `mixin/RoadAquiferMixin` | `NoiseBasedAquifer.computeSubstance` HEAD (priority 1500, above C2ME) | Keeps the air in road, town and pad cuts dry when it lies below the local water table. |

### 5. Structures

| Class | Hook | What it does |
|---|---|---|
| `mixin/StructureMixin` | `Structure.findValidGenerationPoint` HEAD, `generate` RETURN | Every structure start asks here first. Deny rules (`world/StructureRules`), bans on town, road and landmark cells, and the "one copy per legendary" rule apply to world generation and `/locate` alike. |
| `mixin/MapItemMixin` | `renderBiomePreviewMap`, its `getBiome` call | An explorer map's coastline comes from the region map. Its target comes from `ChunkGeneratorMixin` (`findNearestMapStructure`, `CobbleRegionsState.placedNear`). |
| `mixin/ChunkGeneratorMixin` | `createStructures` TAIL (three injections; (a) and (c) run in `gen/TownAssembly`) | (a) roadside: extra rolls of random structures beside routes; (b) underground points of interest near routes (`gen/UndergroundPois`); (c) forced placements, meaning the map's towns, gyms, buildings and landmarks. For a town, it generates the village, then swaps the gym and `buildings` in for the village's largest houses, removes overlapped houses, caps the building count (`-Dcobbleregions.minTownBuildings`), and records streets, masks and the Center waystone. |
| `world/Availability` | | Which structures, pools and templates the installed mods provide. Missing placements are skipped with one summary line. |
| `world/Anchoring` | | Applies a landmark's `Placement`: drops pieces (`without`), centres the start, and sets its height (`ground`, `seabed`, `buried`, `pad`). |
| `world/StructureReference` | | Finds where a building meets the ground: its entrance floor, not its box bottom (Centers and Game Corners have basements). The floor is the block under the building's street connector (jigsaw), as the pack's own villages place it; doors only when it has none. |
| `world/PieceNames` | | Readable names for jigsaw pieces, for logs and audits. |

### 6. Features (end of the decoration stage)

All of these run from `ChunkGeneratorMixin.cobbleregions$finishRoads` (`applyBiomeDecoration` TAIL), after Minecraft
has placed trees and plants, in this order:

1. `gen/UndergroundPois.decorate`: one more roll of the chunk's own underground features near routes.
2. `CobbleRegionsState.buildFoundations`: fills under town and landmark buildings down to the ground (never into a
   cave route).
3. `gen/Cities.place`: the big cities, as 16x16 template tiles clipped to the chunk, plus quays. Inside it are
   `gen/SuburbBand.place` (the perimeter lane and gatehouses) and `gen/CityHarbour.place` (wharves, jetties, breakwater).
4. `gen/RoadDecorator.decorate`, which first calls, in order:
   `gen/WaterDecks.place` (bamboo rafts of floating towns), `gen/TreeHouses.place` (Fortree's platforms), `gen/Waystones.place` (town and route Center
   waystones), `gen/PortDecorator.place` (piers, lighthouses, ferry boats) and `gen/SetPieces.decorate`
   (cable car, Sunyshore walkway). Then it clears the road, adds half steps, bridge rails, signposts, lamps and rest
   stops.
5. `gen/SeaRoutes.decorate`: the seabed path and marker rocks along Surf routes.

These run in other hooks at the same stage:

| Class | Hook | What it does |
|---|---|---|
| `mixin/GuardianLakeMixin` | `applyBiomeDecoration` TAIL | Opens lake guardians' shores; freezes the top of frozen guardian lakes. |
| `mixin/GravityProcessorMixin` | `GravityProcessor.processBlock` heightmap read | Village street blocks in a town go at the town plate's level, or on the real ground under plants and leaves (`gen/TownGround`). |
| `mixin/FeatureStartMixin` / `FeatureGuard.denyStart` | `ConfiguredFeature.place` HEAD | Stops trees, mushrooms, boulders and bamboo from starting in the no-tree zone (`CobbleRegionsState.noTreeZone`). |
| `mixin/FeatureGuardMixin`, `mixin/FeatureWriteMixin` | `ConfiguredFeature.place` wrap, `WorldGenRegion.setBlock` HEAD | While any feature places, refuse its blocks in a road's headroom and holes in the rock shell over our caves (`gen/FeatureGuard`), whichever chunk it started in. |
| `mixin/WildWaystoneMixin` | `ConfiguredFeature.place` HEAD | Stops Waystones' random wild waystones. |

### 7. Template processing (whenever a structure template is placed)

| Class | Hook | What it does |
|---|---|---|
| `mixin/StructureTemplateManagerMixin` | `tryLoad`, `readStructure` | Before a `cobbleregions:*` template is read, `gen/TemplateCompat` swaps blocks from missing furniture mods for vanilla look-alikes. |
| `mixin/StructureTemplateMixin` | `placeEntities`, `placeInWorld` | `gen/PackWorkers` turns marker placeholders into the installed COBBLEVERSE merchant and `Waystones.filterTemplate` keeps one waystone per town. |

### 8. Runtime (after generation)

| Class | What it does |
|---|---|
| `gen/TownSpawns` | Cancels part of Cobblemon's wild spawns inside ordinary towns, by reflection. |
| `mixin/RctSpawnRateMixin` | Fewer Radical Cobblemon Trainers spawns in open wilderness (`@Pseudo`, only with RCT). |
| `gen/LeagueLink` | Kanto League at Indigo Plateau and Johto League on a sealed sky island, linked by teleport buttons. Built once per world. |

## 3. Package map

Source root: `src/main/java/dev/cobbleregions/`. Line counts are as of 2026-12-01.

`Places` and `CobbleRegionsState` were split by subject in K-11 step 5 (2026-12-06). `Places` keeps the data and the
public lookups; each helper holds one subject and reaches the data through its `host`. The place types (`Town`, `Road`,
`Tunnel`, `Cavern`, `Lake`, `River`, `Pad`, `Port`, `Column` and others) are top-level classes in `world/`. Two methods
are still long: `Columns.column` (~490 lines) and `RoadProfile.profile` (~350).

### Root

| Class | Purpose |
|---|---|
| `CobbleRegions` | Mod entrypoint: registers density-function types, lifecycle events and commands, and runs `setup`. |

### `config`: reading the map

| Class | Purpose |
|---|---|
| `CobbleRegionsConfig` (355) | Parsed `cobbleregions.json`. Hand-rolled, so errors name the bad field. |
| `ConfigLoader` (185) | Built-in map vs `config/cobbleregions/` vs `<world>/cobbleregions/`, and copying on first start. |
| `Region` | A rectangle or circle with a soft edge (exclusion zones, rule areas). |

### `world`: what the map means

| Class | Purpose |
|---|---|
| `CobbleRegionsState` (631) | Everything known about the current world: places, forced requests, placements, town masks and streets, foundations, waystones, biome overrides, bans. One instance, immutable after build apart from thread-safe caches. Helpers: `RoutePads` (route Center pads), `StreetRecords` (streets and town layouts), `StateBiomes` (biome overrides). |
| `Places` (782) | Towns, roads, tunnels, caverns, lakes, rivers, ports, landmarks and pads of one landmass, plus `column(x, z)`. Heights are estimated lazily and cached. Helpers: `PlaceParser` (reading the places file), `PlaceIndex` (tile index), `RouteNetwork` (road routing, bridges, junctions), `RoadProfile` (grades), `Caves` and `CaveTrails` (tunnels, caverns, trails), `Water` (rivers and lakes), `TownShape`, `Pads`, `Columns` (`column(x, z)`). |
| `Landmass` (377) | One matrix in the world: signed coast distance, target continentalness, vanilla weight, cell lookup. |
| `WorldMask` (208) | Combines landmasses, islets and exclusions into the per-column `Sample`. |
| `Crater` | A drowned volcano with a town inside (Sootopolis): walls, a pool and an underwater passage, as part of the natural terrain (`gen/CraterDensity`). |
| `GroundBiomes` | The map's land biome at a block: land tiles only, micro-patches merged (G-15). |
| `SkyIslands` / `Islets` | Deterministic floating islands and small ocean islands. |
| `StructureRules` | Ordered allow and deny rules. |
| `Availability` | What the installed mods and datapacks provide. |
| `BiomeFallbacks` | Stand-ins for biomes that aren't installed. |
| `Anchoring` | Applies landmark placement (height, centring, dropped pieces). |
| `StructureReference` | The entrance floor of a building template. |
| `PieceNames` | Readable jigsaw piece names. |

### `gen`: things Cobble Regions builds

| Class | Purpose |
|---|---|
| `MaskedContinents`, `MaskedErosion`, `MaskedRidges` | Density-function wraps (section 2.1). |
| `ShapeFunctions`, `SkyIslandDensity`, `HeightEstimator` | Final-density shaping and ground estimation. |
| `Cities` (989), `SuburbBand` (611), `CityHarbour` (366), `CityBiome` | Big cities, their lane and gatehouses, harbour and biome. |
| `TownWood` | A town's own tree wood (`treeWood`, Lavender's pale oak): leaves and logs swapped after decoration. |
| `TownAssembly` (733) | Forced placements (towns, gyms, inserted buildings, landmarks) and the roadside bias, called from `ChunkGeneratorMixin`. |
| `RoadDecorator` (373), `Bridges`, `Palettes` | Road finishing, bridge decks, surface mixes. |
| `Centers` | The one Pokemon Center placer (towns without one, route pads): reused templates, a structure start with a beard. |
| `SeaRoutes` (654) | Surf route waymarkers. |
| `PortDecorator` (633), `WaterDecks` | Town piers, lighthouses, boats, floating decks. |
| `SetPieces` (909) | Multi-template set pieces: cable car, solar walkway, Glitter Lighthouse. |
| `Waystones` (541) | One named waystone per town. |
| `UndergroundPois` | Route-side underground extras. |
| `TemplateCompat`, `PackWorkers` | Template fix-ups (section 2.7). |
| `TownSpawns`, `LeagueLink` | Runtime spawn rates, League teleport link. |

### `mixin`: hooks into Minecraft and other mods

Listed in `src/main/resources/cobbleregions.mixins.json`. `CobbleRegionsMixinPlugin` only applies mixins into other
mods' classes when that mod is installed. Accessors (`HolderReferenceAccessor`, `JigsawStructureAccessor`,
`SinglePoolElementAccessor`, `StructurePlacementAccessor`, `StructureTemplateAccessor`) only expose private fields.
Every other mixin is listed in section 2 at its stage.

### `command`: commands, audits and dev tools

| Class | Purpose |
|---|---|
| `CobbleRegionsCommand` (392) | `/cobbleregions ...` and the start-up dev hooks driven by system properties. |
| `StructureCheck` (885) | Generates every placed site, lists what was built, renders a map per site, and runs the grounding audit. |
| `Grounding` (290) | Floating, buried and door-step audit for one placed structure. |
| `Pregen` | Chunky-style pre-generation of a rectangle. |

### Tests and resources

- `src/test/java/dev/cobbleregions/ValidateRegions.java`: not a unit test. A `main` that parses a config folder with
  the mod's own parsers and prints totals and audits (`./gradlew validateRegions`). There are no unit tests yet.
- `src/main/resources/data/cobbleregions/`:
  - `structure/cities/<city>/<i>_<j>.nbt`: the city builds, as 16x16 tiles.
  - `structure/kits/`: suburb kit pieces.
  - `structure/setpieces/`: set-piece templates.
  - `cities/<city>.json`: city metadata.
  - `worldgen/structure` and `worldgen/template_pool`: wrapper structures for single COBBLEVERSE and kit buildings.
  - `worldgen/biome/city.json` and `spawn_pool_world/city.json`.
  - tags.

## 4. Ideas you need before changing anything

**Determinism: plan once, place per chunk.** Chunks generate in any order, on many threads, and sometimes years
apart, so every chunk must agree with its neighbours without talking to them. Everything Cobble Regions builds is
first planned from the map, the seed and the terrain noise, never from blocks already in the world. Examples: a
road's line and grade, a city's position and turn, a pier's length, a Center's pad. Each chunk then places only the
blocks inside itself, "clipped to the chunk". Templates that span chunks are placed tile by tile the same way.
Randomness comes from hashes of the seed and the position, never from a shared `Random`. If a fix needs to look at
generated blocks, it can only look inside the current chunk (plus the decoration region's margin), and the result
must not depend on which neighbour generated first.

**Thread safety.** With C2ME, density functions and decoration run on several worker threads at once. The state
built at load is immutable; lazily computed values (heights, plans) go into concurrent caches and must compute the
same answer whichever thread gets there first. `CobbleRegionsState.FORCING` is a `ThreadLocal`.

**Heights come from the noise, not the world.** `HeightEstimator` reads the final density (before Cobble Regions'
shaping) to find natural ground. That's how a town level or a road grade is known before any chunk exists. Only the
`RandomState` with the world's real seed may set them (see `RandomStateMixin`).

**Optional mods.** Only Fabric API is required. Other mods are reached by:
- reflection (`TownSpawns`, `Waystones`);
- class-name matching (`FeatureStartMixin` / `FeatureGuard.denyStart`, `WildWaystoneMixin`);
- `@Pseudo` mixins applied only when the mod is present (`CobbleRegionsMixinPlugin`);
- ids looked up in registries (`Availability`).

Never import another mod's classes. A missing mod must mean "skip with one summary log line", not a crash or an
error per chunk.

**No shipped COBBLEVERSE content.** The COBBLEVERSE datapacks are all rights reserved. Cobble Regions refers to their
structures by id and copies merchants out of the *installed* pack at runtime (`PackWorkers`). Templates hold
`minecraft:marker` placeholders instead (`tools/strip_pack_entities.py` makes them). Don't commit anything extracted
from COBBLEVERSE: no templates, no renders of its builds, no copied JSON. A city's Center and Mart are
placed on its plots by id (`gen/CityPlanner.planBuildings`).

**Coordinates.**
- In the matrix, row 1 is north (-Z) and column 1 is west (-X).
- `places.json` cells are `[row, column]`, 1-based, and may be fractional.
- In Java, `Landmass` rows and columns are 0-based.
- A cell's block position is `x = originX + col * cellSize`, `z = originZ + row * cellSize` (cellSize is usually 80).
- Region origins are in `regions/atlas/cobbleregions.json`.

**Per-world copy.** Changing `regions/atlas` or the code never changes an existing world's map. Test map changes in a
fresh world.

**System properties** (`-Dcobbleregions.<name>`, mostly for dev runs):

| Property | Effect |
|---|---|
| `previewOnStart=<radius>` | Render a preview map on start (the `runPreviewServer` task sets 1536). |
| `exitAfterPreview=true` | Stop the server after the preview. |
| `generateForced=true` | Generate the forced placements in the preview area. |
| `testCommands="a;b"`, `testCommandsFile=<path>` | Run commands at start. |
| `pregen=x0,z0,x1,z1[;...]` | Pre-generate rectangles, save, stop (`Pregen`). |
| `checkStructures=...`, `checkOnly`, `checkLandmass`, `checkSpots`, `checkNoMaps` | Run and narrow the structure check at start. |
| `tunnelLog`, `columnLog=x0,z0,x1,z1,step;...`, `seaRoutesDebug` | Extra diagnostics. |
| `minTownBuildings=<n>` | Smallest village size wanted (none by default). |
| `swapMerchants=true/false` | Force the merchant fix-up on or off. |
| `straightness`, `junctions`, `roadMaps` | `validateRegions` outputs (set through `-P` flags). |

## 5. Where do I look for...

| Symptom | Start here |
|---|---|
| Land, coast or ocean in the wrong place | `regions/atlas/<region>.txt`, `world/Landmass`, `world/WorldMask`, `gen/MaskedContinents` |
| Mountain too low or flat ground too rough | `<region>.elevation.txt`, `elevationLevels`, `gen/MaskedErosion`; converter `ELEVATION_FIXES` |
| Wrong biome in an area | converter `BIOME_FIXES` / `SMOOTHING` (`tools/convert_atlas.py`), then `MultiNoiseBiomeSourceMixin` |
| Biome missing without Terralith | `biomeFallbacks` (converter `BIOME_FALLBACKS`), `world/BiomeFallbacks` |
| Road gap, jump or steep stretch | `Places` road routing and grade (`Road`, `RouteSpec`), `ShapeFunctions`, `gen/RoadPaint`, `CarverGuardMixin` |
| Road flooded or cut by water | `RoadAquiferMixin`, `Places` rivers and lakes (lake water also goes in there) |
| Bridge not joined or in the wrong place | `Places` bridge spans, `gen/Bridges`, `RoadDecorator` (rails) |
| Cave route mouth, floor or lanterns | `Places.Tunnel` and `Cavern`, `ShapeFunctions.Carve`, `gen/CavePaint` |
| Town ground jagged or at the wrong level | `Places` town level and blend, `ShapeFunctions`, `CobbleRegionsState.buildFoundations` |
| Building floating, raised or buried | `world/Anchoring`, `world/StructureReference`, `ChunkGeneratorMixin` swap-in; audit with `command/Grounding` |
| Wrong building in a town, or too few buildings | converter town tables (`TOWN_BUILDINGS`, `VILLAGE_STYLE`), `ChunkGeneratorMixin` (inserts, cap) |
| Big-city streets, gates or lane | `gen/Cities`, `gen/SuburbBand`; the build itself in `prototypes/` then `tools/package_cities.py` |
| Harbour or pier | `gen/CityHarbour`, `gen/PortDecorator`; region-plans `towns[].port` |
| Sea route path | `gen/SeaRoutes`, the `W` tiles in `<region>.features.txt` |
| Landmark position or height | `<region>.places.json` landmark (`anchor`, `pad`, `offset`), region-plans `maps[].sites` / converter `LANDMARK_PADS`, `world/Anchoring` |
| A structure appears where it shouldn't | `structureRules` in `cobbleregions.json`, `world/StructureRules`, `mixin/StructureMixin` |
| NPCs or merchants wrong | `gen/PackWorkers` |
| Missing-mod blocks in our builds | `gen/TemplateCompat` (`FALLBACKS`) |
| Waystones | `gen/Waystones`, `mixin/WildWaystoneMixin` |
| Spawn rates in towns | `gen/TownSpawns`, `gen/CityBiome`, `mixin/RctSpawnRateMixin` |

## 6. Tools and prototypes

### `tools/` (Python 3)

| Script | Purpose |
|---|---|
| `convert_atlas.py` | Atlas to config folder: the command line, world layout and report. The work is in `tools/atlas/`: `tables.py` (tuning tables such as `TOWN_BUILDINGS`, and the loaders that fill the per-region tables from the maps), `terrain.py` (elevation), `biomes.py` (biome passes, `SMOOTHING`), `landmass.py`, `places.py`, `caves.py`, `ports.py`. See [guides/converter.md](guides/converter.md). |
| `render_cobbleregions_maps.py` | PNG review maps of a converted folder (biomes, towns, roads, caves, water, landmarks). |
| `snapshot.py` | Before/after check for refactors: converter output, renders, `validateRegions` and fixed-seed previews, compared with the last run. See [guides/testing.md](guides/testing.md#before-and-after-snapshot). |
| `render_biome_audit.py` | Biome crops of known places, for biome reviews. |
| `package_cities.py` | Copies the prototype city builds and kits into `src/main/resources` as tiles and writes the city metadata (`./gradlew packageCities`). |
| `strip_pack_entities.py` | Replaces COBBLEVERSE merchants in templates with marker placeholders (licence cleanup). |
| `make_site_maps_pdf.py`, `make_test_maps_pdf.py` | Collect structure-check maps and test-world maps into PDFs (local review only). |

### `prototypes/`: where our own builds are designed

Nothing here loads in game until it's packaged. The scripts generate `.nbt` templates from code. They use the
standard library, plus Pillow for renders.

| Folder | Contents |
|---|---|
| `city-layouts/` | `gen_city_layouts.py` and `city_styles.py`: game-accurate layout and style specs per big city (`<city>.json`, plan PNGs). |
| `skyscrapers/` | The building kit (`gen_skyscrapers.py`, `details.py`, `parks.py`, `nbt_io.py`), the city builders (`build_cities.py`, `build_cities_dense.py`, `build_suburb.py`), kit pieces (`kit_*.nbt`), renders and `validate.py`. |
| `setpieces/` | `gen_setpieces.py` and `setpiece_kit.py`: cable car, Sunyshore walkway, hot spring, rocket gantry, Glitter Lighthouse; `validate_setpieces.py`, `render_setpieces.py`. |

From prototype to game:

```
prototypes/city-layouts/<city>.json --build_cities_dense.py--> prototypes/skyscrapers/cities/<city>.nbt
prototypes/skyscrapers/kit_*.nbt
        |  ./gradlew packageCities   (tools/package_cities.py)
        v
src/main/resources/data/cobbleregions/structure/cities/<city>/<i>_<j>.nbt + cities/<city>.json + structure/kits/

prototypes/setpieces/*.nbt --python prototypes/setpieces/package_setpieces.py--> structure/setpieces/<name>.nbt
```

Some prototype scripts read the vanilla server jar or the installed pack for sizes and block checks. They read only,
and never copy content. See [guides/structures.md](guides/structures.md).

## 7. Commands, audits and checks

**In game (op level 2):**
- `/cobbleregions here`: landmass, row and column, cell code, town, road or tunnel here, and the generator's surface
  height and biome.
- `/cobbleregions islands`: the nearest sky islands.
- `/cobbleregions preview [radius] [step]` and `preview terrain ...`: a biome or real-height map PNG in
  `<world>/cobbleregions/`.
- `/cobbleregions checkstructures [all]`: generates every placed site (`StructureCheck`). It writes a report, a map
  per site and grounding results to `<world>/cobbleregions/structure-check/`. `all` includes ordinary villages.
- `/cobbleregions placetemplate <id> <pos>`: places one template, for looking at a build.

**Grounding audit** (`command/Grounding`): run by the structure check for every site. It flags footprints that float
(2+ blocks of air or water under 4%+ of the base), buried walls or doors, and door steps of 2+.

**Pre-generation** (`command/Pregen`, `-Dcobbleregions.pregen=...`): generates rectangles of chunks for map renders
or Distant Horizons, then stops.

**Without Minecraft:** `./gradlew validateRegions -Pdir=regions/atlas` parses a config folder with the mod's own code
and prints counts and route diagnostics. It fails on a bad file. Extra flags:
- `-Pjunctions=<dir>`: route junction CSVs;
- `-ProadMaps=<dir>`: top-down route sketches;
- `-Pstraightness=true`: the longest straight stretch per route.

**Headless preview:** `./gradlew runPreviewServer` creates a world in `run-preview/`, renders a preview and exits
(`-PcobbleregionsTestCommands="cmd1;cmd2"` runs commands first). Jars in `libs-test/` are loaded into dev runs.

The full test loop, including a COBBLEVERSE test server, is in [guides/testing.md](guides/testing.md).
