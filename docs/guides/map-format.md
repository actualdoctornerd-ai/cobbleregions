# Map format

How to describe a map for Cobble Regions: the matrix of biome codes, the features overlay, the places file (towns, routes, caves, landmarks, lakes, rivers, ports) and the elevation map. The Pokémon regions in `regions/atlas` are written by the converter ([converter.md](converter.md)), but every file is plain text you can edit or write by hand. Every key of `cobbleregions.json` is in [config-reference.md](config-reference.md).

## Which map a new world gets


- **Built in:** the jar carries the Pokémon regions map. `./gradlew build` packs the current `regions/atlas` into it (the atlas files only: `cobbleregions.json`, the `.txt` matrices and the `.places.json` files), so the jar always ships the latest converted atlas.
- **Your own map:** put a `cobbleregions.json` (and its matrix files) in `config/cobbleregions/` and new worlds use that instead. A small worked example is in [`docs/examples/example_island/`](../examples/example_island/). Cobble Regions no longer writes anything to `config/cobbleregions/`. If that folder still holds the unedited example an earlier version wrote there, it is ignored and the built-in map is used.
- The first time a new world starts, its map (yours or the built-in one) is copied to `<world>/cobbleregions/`, and that copy is what the world uses from then on. Neither editing `config/cobbleregions/` nor updating the mod changes existing worlds.
- Worlds that already have terrain but no `cobbleregions/` folder (made before the mod was installed) are left alone.
- To turn Cobble Regions off for one new world, set `"enabled": false` in that world's `cobbleregions/cobbleregions.json` before exploring. Changing the map of a world after chunks exist leaves hard seams at the old chunk borders.

## How the map shapes the terrain

Every overworld terrain setup we checked (vanilla, COBBLEVERSE's `noise_settings`/`offset`/`factor`/`jaggedness` overrides, and Terralith) reads one density function, `minecraft:overworld/continents` (continentalness). It decides both how high the land is and which biome climate band applies.

When a world starts, Cobble Regions swaps the value behind that registry entry for a wrapper:

```
continents' = vanilla·natural + (1 − vanilla)·( land·(target + variation·natural) + (1 − land)·ocean )
```

- `land` comes from the matrix: a smoothed signed distance to the coast, with noise so coasts aren't blocky.
- `target` rises from `coastContinentalness` at the shore to `inlandContinentalness` inland, or uses a per-code `height`.
- `vanilla` is 1 inside exclusion zones and `_` cells, where the world generates as if Cobble Regions weren't installed.
- `ocean` squeezes the natural noise into a shallow band on the shelf around each landmass and a deep band out in the open ocean, blended across the slope between. Both bands cover every temperature.

**Sky islands** are added separately: Cobble Regions takes the max of the world's final density and its own island shapes, high above open ocean, and gives each island a land biome so it gets grass, trees and land spawns. This doesn't need Terralith. (Terralith is disabled in COBBLEVERSE worlds by default, and COBBLEVERSE's terrain settings don't include Terralith's sky-island terrain anyway.)

The datapacks are never overridden, so the natural generator still builds the actual terrain on top of the reshaped continentalness. Biomes on land cells are then set to the matrix biome, except where the natural generator chose ocean, beach, river or a cave biome (configurable). That keeps beaches, rivers and caves working. In a world with towns or routes, the kind of ocean and beach follows the map's climate along that coast (snowy beach on a snowy coast, gravel on a cool one, sand elsewhere).

## The matrix

```
# Row 1 is north (-Z), column 1 is west (-X). One cell = cellSize blocks.
. . . . . . . .
. . T T&VT T . .
. P P P&V F F .
. . W W ~ F&!V .
. . . . . . . .
```

- Cells are separated by spaces. A line with no spaces is read one character per cell (no `&` in that form).
- Built-in codes: `.` ocean, `~` land with whatever biome the natural generator picks, `_` leave this cell to vanilla generation.
- Any other code must be in `legend`.
- `CODE&V` places structure code `V` at the centre of that cell. `CODE&!V` forbids `V` in that cell. You can chain them: `P&V&!PO`.
- A placed code is a **fallback list**: the first option that exists in the world is used. `set:minecraft:villages` lets the pack pick from its own village set for the biome there: COBBLEVERSE villages in COBBLEVERSE, vanilla villages in vanilla. Example: `"CITY": ["bca:village/default_large", "set:minecraft:villages"]`.
- Lines starting with `#` are comments. Short rows are padded with ocean.

A cell is usually 80 blocks (5 × 5 chunks). Each landmass in `cobbleregions.json` names its matrix file (in the same folder), the block position of its north-west corner (`originX`, `originZ`) and `cellSize`. You can have several landmasses; mark one with `"spawn": true` and new players spawn on its most inland cell.

## Towns, roads and cave routes

Each landmass can have two more files next to its matrix, named in its config entry (`"features"` and `"places"`). The example in [`docs/examples/example_island/`](../examples/example_island/) uses both.

**`<region>.features.txt`:** same size as the matrix, one token per cell:
- `T` town
- `R` road
- `C` cave route (tunnel under this cell)
- `E` cave entrance
- `W` water route
- `L` landmark
- `.` nothing

**`<region>.places.json`:**
- `towns`: `name`, `cells`, `village` (fallback list, default `set:minecraft:villages`), `gym`, `buildings`, `allow`, and optionally `centre` (`[row, column]`, fractional: where the village goes when the town's cells reach further to one side), `onWater` (a floating town), `maxBuildings` (cap on the village's buildings).
- `routes`: `name`, ordered `path` of cells, `width` (blocks), `surface`, and optionally `bridge` (a bridge route over the sea) and `connector` (a short road to a cave mouth: it cuts through the hillside to the mouth instead of climbing over it).
- `caves`: `name`, ordered `path`, `width`, `style`, and optionally `access` (the cavern this passage leads into) and `noRoad` (path ends, `0` or `-1`, that no road should reach, e.g. a mouth on a summit pad).
- `landmarks`: `name`, `cells`, `structure`, `allow`, and optionally `anchor`, `depth`, `without`, `centre`, `pad`, `offset`, `rotation` (see Landmarks below).
- `ports`: `name`, `town`, `cell` (the town cell the pier leaves from), `side` (`N`/`S`/`E`/`W`, toward the sea), `pier` (default true), `lighthouse` (default false; `true` = at the pier head, `N`/`S`/`E`/`W` = on the shore at that end of the town's sea edge), `boat` (default false). Cobble Regions builds a plank pier from the shore in front of that cell out to water at least 5 deep (posts, rails, lanterns, a wider head, a ladder at the end), a lighthouse where asked, and with `boat` a small ferry boat (14-18 blocks, colours varying per town) moored on the other side of the head.
- `lakes`: `name`, `cells`, `level`, `depth`; or a round lake: `circle` `[row, column, radius]` (centre fractional, radius in blocks), `level` or `below`, `bank`, `depth` (see Lakes below).

Cells are `[row, column]`, 1-based. [`docs/research/region-maps-agent-prompt.md`](../research/region-maps-agent-prompt.md) has the full format.

What Cobble Regions does with them:
- **Towns:** flattened to the median natural height of their footprint, blending out over 24 blocks. Each gets one village at its centre, from the fallback list; `set:minecraft:villages` lets the pack choose for the biome.
  - The gym and any `buildings` are generated separately and **swapped in for the village's largest buildings**. Village buildings they would overlap are removed; streets stay.
  - If the village has no building to replace, the gym stands just outside it.
  - **Waystone:** one per town, at its Pokémon Center. COBBLEVERSE's (BCA) Center has its own waystone, which becomes the town's; a Center without one gets a Cobble Regions waystone right beside its entrance (a town with no Center at all gets one beside a street). Other waystones the village brings are left out. Each is named after the town when it is created.
  - **Floating towns:** buildings Cobble Regions sets on the water stand on a spruce raft deck.
- **Roads:** run along a smoothed, slightly wandering line through the path cells, joining the edge of the town at each end.
  - The terrain is graded under them (cut and fill, an 8-block embankment) along a grade smoothed from the natural ground.
  - The road is painted `width` blocks wide with ragged edges, before trees and plants grow, so vegetation stays off it.
  - The surface comes from the route's `surface` words (dirt path, gravel, sand/sandstone, red sand, snow, mud, boardwalk/planks, cobble/stone, brick, moss) or, without one, from the biome.
  - Water crossings get plank bridges at the waterline.
- **Cave routes:** a tunnel (default 9 wide, about 7 high, arched) runs between the two entrances, its floor sloping from one entrance's ground level to the other's. Inside, water is drained, the floor gets the `style`'s blocks (stone, ice, crystal, dark, sand, volcanic), and there's a lantern about every 20 blocks.
  - The floor never climbs or falls faster than 0.3 anywhere along the route, and stays under at least 21 blocks of rock under open land.
  - A surface mouth opens at the natural ground there (a landmark pad's height on a pad; no further from a town its road runs straight into than that road can climb), with a mound over the passage and level ground in front. A road crossing or ending at the mouth (`E` cell) comes down to its floor.
  - A mouth inside a town is moved to the first cell past it.
- **Landmarks:** placed at their cell's centre from the fallback list. Legendary ones lose their random copies.
  - `anchor` moves the structure up or down after it's generated: `"ground"` (or `"seabed"`) puts its bottom `depth` blocks below the solid ground or seabed at its centre; `"buried"` puts its top `depth` blocks below the ground. Without it the structure keeps its own height (some, like Terralith's mage towers, have a fixed Y and need `"ground"`).
  - `without` drops pieces by piece type id or template name, e.g. `["minecraft:shpr"]` leaves a stronghold's portal room out.
  - `centre: true` shifts the structure sideways so its middle, not its corner, is on the cell centre.
  - `pad` levels the ground under it: `{"radius": r, "blend": b}` (blocks) or `{"circles": [[dx, dz, r], ...], "blend": b, "group": name}`. Each disc is flat at one height (the median natural ground over the discs) and blends into the natural ground over `blend` blocks; pads with the same `group` share one height. A padded landmark defaults to `anchor: "pad"`: its bottom goes `depth` blocks below the pad's first air block, so with `depth` = floor layer + 1 its floor replaces the pad's top.
  - `offset: [dx, dz]` moves the landmark that many blocks from its cell centre; `rotation` (`none`, `clockwise_90`, `clockwise_180`, `counterclockwise_90`) re-rolls the layout until it is turned that way.
- **Bans:** random structures can't start on `T`, `R`, `C`, `E` or `L` cells, except what that place's `allow` lists. Random villages are off everywhere.

**Elevation map** (`"elevation": "<region>.elevation.txt"` on the landmass): same size as the matrix, a digit per cell.
- 0 shore, 1 lowland, 2 rolling, 3 hills, 4 high hills, 5 foothills, 6 mountains, 7 high mountains, 8 peaks, 9 highest summits; `.` means no override.
- Each level sets continentalness and erosion, which overrides the legend's `height`/`erosion` (tune them with `elevationLevels`: ten `[continentalness, erosion]` pairs).

**Caverns** (`caverns` in the places file: `name`, `cells`, `depth`, `height`, `style`, `structure`):
- A big underground room under those cells, with a flat floor `depth` blocks below the natural ground at its centre and a domed roof `height` blocks high.
- It's drained, gets a styled floor and a few lanterns.
- A cave route whose path ends on a cavern cell runs down to the cavern floor. The converter only does this for entrance passages: every game cave route opens on the surface at both ends, and its end cells leave any cavern.
- Every cavern can be reached: one a cave route passes through is reached that way; any other gets an entrance passage from its edge to a surface mouth (`access`), long enough to climb out at about 0.3, and every surface mouth no road reaches gets a short `connector` road to the nearest route or town (`cave_connectors` in the converter).
- An optional `structure` is placed on the cavern floor; `sink` sets its bottom that many blocks below the floor (a structure taller than the room then rises into the rock above).

**Lakes** (`lakes`): a basin filled with water to `level` (top water block Y), `depth` deep in the middle, under its `cells`. A round lake (`circle`) has a shore that wobbles smoothly around the circle instead of following the cells; `below` sets its level that many blocks under the median natural ground around its rim (instead of `level`), and `bank` (default 14) is how far the slope from the water up to the natural ground reaches, so a wide bank on a summit makes a crater.

**Rivers** (`rivers` in the places file: `name`, `points` as `[row, column]` cell coordinates (fractional allowed), `width`):
- A channel is carved along the smoothed line down to just below sea level, with low banks, and filled with water.
- Roads crossing a river get plank bridges. Towns win over rivers; rivers win over roads.

Mountains need low **erosion** as well as height to rise. Legend codes with `height` ≥ 0.75 get erosion -0.7 automatically; set `"erosion"` yourself to override it (low = peaks, high = flat).
