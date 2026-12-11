# Config reference (`cobbleregions.json`)

The map format itself (matrix, features, places) is in [map-format.md](map-format.md).

Comments (`//`, `#`) and trailing commas are allowed.

| Key | Meaning |
|---|---|
| `ocean.shallowMin` / `shallowMax` | Continentalness band near land (default `-0.42…-0.20`, vanilla's shallow "ocean" range). Keep the max under `-0.19` (above that is coast). |
| `ocean.min` / `ocean.max` | Band for the open ocean (default `-0.85…-0.50`, deep ocean). Lower values also give mushroom islands: below about `-0.91` with Terralith (it remaps continentalness), or below `-1.05` in vanilla. |
| `ocean.shelfWidth` / `slopeWidth` | Blocks of shallow water out from each coast (default 256), then blocks over which it deepens to open ocean (default 768). |
| `ocean.continentalness` | Instead of the above: one flat value everywhere. |
| `ocean.exclusions` | List of `{shape:"rect", minX,minZ,maxX,maxZ, blend}` or `{shape:"circle", x,z,radius, blend}`. Vanilla generation inside, blended over `blend` blocks. |
| `coast.width` | Blocks over which land fades into sea (default 128). Wider coasts give more beach, and with it buried treasure and beached shipwrecks. |
| `coast.inlandDistance` | Blocks from the coast until full inland height. |
| `coast.coastContinentalness` / `inlandContinentalness` | Land targets at the shore and deep inland. Rough scale: −0.1 coast, 0.1 lowland, 0.4 hills, 0.8+ mountains. |
| `coast.variation` | How much natural continent noise rides on top. `0` gives smooth targets; higher gives more natural lakes and inlets. |
| `coast.noiseScale` / `noiseAmount` | Coastline wobble: feature size, and how far the coast is pushed (blocks). `noiseAmount: 0` follows the cell edges exactly. |
| `skyIslands` | `enabled`, `overLand` (default false: only over open ocean), `spacing` (one possible island per spacing² blocks), `chance`, `minRadius`/`maxRadius` (max ≤ 0.3 × spacing), `minY`/`maxY` (island base height), `biomes` (one is picked per island; each must be in the world's overworld biome list). |
| `elevationLevels` | Ten `[continentalness, erosion]` pairs for elevation-map digits 0–9. Defaults run from `[-0.10, 0.45]` (shore) to `[1.00, -0.92]` (highest summits). |
| `islets` | Small natural islands in the open ocean: `enabled`, `spacing` (one possible islet per spacing² blocks), `chance`, `minRadius`/`maxRadius` (mostly small; max under about spacing / 3.5), `minDistanceFromLand` (blocks from any region island), `minPeak`/`maxPeak` (continentalness at the centre: taller islets with higher values). Terrain and biomes are natural, with their own beaches and a ring of shallow water. They count as `land` for structure rules. |
| `blend` | How tiles blend so nothing looks square. `scale`/`amount` (default 300/70 blocks) bend biome borders into organic shapes. `detailScale`/`detailAmount` (36/12) make them ragged. `dither` (2 blocks; the converter writes 2) interleaves neighbouring biomes in a narrow fringe. `smoothing` (1.0 tile) rounds biome borders by a blurred vote of nearby tiles. `smoothHeights` (on) interpolates heights between tiles on smooth curves instead of straight lines. The coastline has its own wobble (`coast.noiseScale`/`noiseAmount`). |
| `keepNaturalBiomes` | Biome ids or `#tags` the matrix never replaces. |
| `caveBiomes` | Optional list of `{label, biome, x, z, radius, minY, maxY}` circles (block coordinates): deep underground (12+ blocks under the shaped ground) and between `minY` and `maxY` (default 30), the biome replaces the natural cave biome there, e.g. `minecraft:deep_dark` under Turnback Cave. Ids missing from the world's overworld biome list are skipped with a log line. The converter writes it from `CAVE_BIOMES`. |
| `landmasses` | `{name, matrix, originX, originZ, cellSize, spawn, features, places, elevation}`. `features`/`places` are optional; see [Towns, roads and cave routes](map-format.md#towns-roads-and-cave-routes). |
| `legend` | `"CODE": "namespace:biome"` or `"CODE": {"biome": id, "height": 0.8, "erosion": -0.7}` (erosion optional). The words `ocean`, `natural` and `vanilla` also work as values. |
| `structureCodes` | `"CODE": "namespace:structure"` or a fallback list. Placing accepts exact ids and `set:<structure_set>`. Deny lists may also use `#tags`, `namespace:*` and `set:`. |
| `structures.randomVillages` | Default `false`: the only villages are the ones the maps place. |
| `structures.legendaryPatterns` | Placed structures whose id matches one of these (`*` = anything) are legendary, and their random copies are banned. Default `*:legendary/*`, `*:mythical/*`, `legendarymonuments:*`. Every other structure, including gyms and legendaries not on a map, spawns normally. |
| `requireTerralith` | Default `true`: switch Terralith on for new worlds and load it last, if installed. It is not required. See [Terralith](compatibility.md#terralith). |
| `biomeFallbacks` | `"namespace:biome": ["minecraft:stand_in", ...]`: used when a map biome isn't in the world (its mod or datapack isn't installed). The first stand-in the world has wins; with none, the cells keep their natural biome. |
| `structureRules` | See below. |
| `enableDatapacks` | Datapack names (as in the world-creation pack list) to switch on for new worlds, if installed. The atlas lists COBBLEVERSE's Johto, Hoenn and Sinnoh datapacks, which are off by default in COBBLEVERSE. |
| `stopgaps` | Stand-ins until the hand-built buildings arrive, each on unless set to `false`: `raftHuts` (huts, barrels and boats on Pacifidlog's rafts, two rafts left empty), `treeHouses` (a house on every Fortree platform, in a few sizes and styles; off: every third platform is left empty), `townVillagers` (a villager in each of those houses). A world keeps the setting it was made with. |
| `vanillaBeyond` | `{radius, blend, keepAway}`: normal (vanilla) generation returns beyond `radius` blocks from spawn (0 = never), blended over `blend` blocks (default 1500), but never within `keepAway` blocks (default 2000) of a landmass frame or the league link's island. |
| `strongholds` | List of `{x, z}`: the nearest stronghold ring position moves to each spot, so a stronghold generates there and Eyes of Ender lead to it. |
| `leagueLink` | Two buildings joined by teleport buttons, one of them on a remote sealed sky island (the Kanto and Johto Leagues in the atlas). Built once per world on first start. See `gen/LeagueLink.java` for the fields. |
| `spawn` | Optional `{x, z}` that overrides the spawn landmass. |

## Structure rules

```json
"structureRules": [
  { "area": "ocean", "deny": ["minecraft:shipwreck"] },
  { "area": "landmass:main", "deny": ["#minecraft:village", "minecraft:pillager_outpost"] },
  { "area": { "shape": "circle", "x": 0, "z": 0, "radius": 300 }, "deny": ["*"], "allow": ["cobbleverse:*"] }
]
```

- `area` is `ocean`, `land`, `vanilla`, `everywhere`, `landmass:NAME`, or a region object.
- Rules run top to bottom and the last rule that matches decides. Within one rule, `allow` beats `deny`.
- Matrix `&!` denials apply after all rules.
- Patterns: an exact id, `#tag`, `namespace:*`, or `*`. In game, `/locate structure ` with tab-complete lists every structure id in your pack, including COBBLEVERSE's.

Denied structures disappear from both world generation and `/locate`. Forced structures are placed at the cell centre even if the biome there wouldn't normally allow them. `/locate` does not know about forced structures.

