# The region atlas (`regions/source/region-plans.json`)

The converter's input: one JSON file (about 3.4 MB) holding the researched plan of all five regions. It was built
by tracing the games' region maps and checking each place against Bulbapedia and Serebii (sources are listed
inside). It's written in abstract **planning units**, not blocks. The converter scales it to blocks
([converter.md](converter.md)): 480 blocks per unit at normal scale, 240 at test scale.

This file is where every per-region fact belongs: its four maps (biome, elevation, routes + cities + POI, caves).
See [region-maps.md](region-maps.md) for the process. Route stretches, cave routes and cave entrances already live
here. Some corrections still live in the converter's fix tables (`BIOME_FIXES`, `ELEVATION_FIXES`,
`ATLAS_COAST_FIXES`, the town tables…) until they are moved here (task K-10). New corrections go here, not into new
converter tables.

## Coordinates

- Positions (`x`, `y`, and `pts` lists) are in planning units from the map's north-west corner: `x` east, `y` south.
- Each unit has `subdivisions` (8) grid cells, so a cell is 0.125 units. At normal scale that's 60 blocks, which
  the converter resamples onto 80-block tiles.
- Grid rows are strings with one character per cell. Row 0 is north.

## Top level

| Key | What it holds |
|---|---|
| `revision`, `versions` | Atlas revision and the Minecraft/Terralith versions it was planned against. |
| `subdivisions`, `cell_size_units`, `units` | Grid resolution (8 cells per unit). |
| `biomes` | Biome code → `[display name, biome id, colour, layer, family]`. The single-character codes (letters, then accented characters) are the ones in the grids. `layer` is `surface`, `cave` or `sky`. |
| `catalog` | One entry per biome with where it's used and an example position; `coverage` summarises it (every biome placed at least once). |
| `maps` | One entry per region: Kanto, Johto, Hoenn, Sinnoh, Unova. Described below. |
| `elevation_scale` | Sea level (Y 62) and the colour ramp used for elevation previews. |
| `legendary_catalog` | Every legendary and mythical: games, structures, spawn rules, availability. Map positions are per region (`maps[].legendary`). |
| `cave_review`, `surface_diversity_review`, `regional_guide_review`, `coastline_review` | Notes from the review passes that shaped the atlas (dates, method, what changed). Informational; the converter doesn't read them. |

## The world (`world`)

- `landmasses`, in output order: `slug` (file name), `name`, `regions` (the region maps side by side, west to east),
  `mapBox` (its box centre x, y and width in pixels on the user's world map). The first landmass has `centre`: the
  region at the centre of the world.
- `spawnTown`: the town new players start in.
- `placeOrder`: the order the other landmasses are placed in. Each goes along its direction from the first landmass on
  the world map, then out until 2,000+ blocks of ocean lie between it and those already placed.

## A region (`maps[]`)

**Layout**
- `name`, `w`, `h` (size in units), `cols`, `rows` (size in cells), `cellSize`, `subdivisions`.
- `grid`: surface biome codes, one string per row. `cavesGrid`, `skyGrid`: the same for the cave and sky layers
  (`.` = nothing). `biomeKeys`, `cavesKeys`, `skyKeys` list the codes each grid uses.
- `boundary_context`: what lies beyond each map edge (open sea, more land), which the converter uses when extending
  land past the frame.

**Places**
- `towns`: `name`, `x`, `y`, `kind` (`town`, `city`, `water town`), `biome`. Optional, for the town's look and
  layout:
  - `bigCity`: a big city (a bigger footprint and a department store; a packaged city build if there is one).
  - `villageStyle`: village ids tried before the BCA village; the first that exists and places wins. `{S}` is
    ChoiceTheorem's Overhauled Village size (`small` for towns, `large` for cities). Missing packs fall back to BCA.
  - `themedVillage`: the BCA village used as the fallback instead of the default one (e.g. `bca:village/dark_small`).
  - `handMade`: a hand-made town build (Cobblemon Cities & Structures); keeps its size.
  - `smallVillage`: BCA's small village (no big building in the middle).
  - `maxBuildings`: the building cap (Center, Mart, gym and swapped-in buildings count), instead of the default.
  - `center`: the Pokémon Center structure for a floating town, instead of the default one.
  - `townBiome`: the town's own biome when the games make it part of its character (instead of a flat stand-in).
  - `treeWood`: the wood of every tree in the town (e.g. `pale_oak`): its leaves and logs are swapped after
    decoration (`gen/TownWood`); nothing changes if that wood isn't installed.
  - `growth`: extra tiles `[row, col]` from the town's top-left tile, for a story building beside the village.
  - `port`: a port or shore town. `side` (N/S/E/W) faces the sea, which the converter opens up as a harbour basin.
    `pier` (false: only on the shore), `ship` (a structure moored beside the pier), `boat` (a small ferry boat),
    `lighthouse` (true: at the pier head; N/S/E/W: on the shore at that end), `what` (the games' harbour).
  - `npcs`: Cobblemon Cities & Structures NPC groups that belong in this town (`oak`: Professor Oak). A region map's
    own `npcs` (Kanto: `rocket`) count for all its towns. Elsewhere those NPCs are left out of reused CCS buildings.
  - `why`: the reason for any of these (a playtest note or a decision).
- `sites`: surface stand-ins from the pack for ruins, caves and other non-legendary sites
  ([ruins-and-landmarks-proposal.md](../research/ruins-and-landmarks-proposal.md)). They may repeat and are never
  banned. Each has `name`, `structure` and `at`:
  - `at`: `["legendary", code]`, `["landmark", id]`, `["point", x, y]` (planning units), `["town", name, [dx, dy]]`
    (beside a town), `["structure", id]` (the tile of a landmark already placed), `["route", name]` (the middle of
    the route whose name starts so) or `["route_end", route, index]` (a point of the laid route's path: -1 its end).
  - `structure`: an id, or `{id, anchor, depth, without}`: `anchor` `ground` or `seabed` sets the bottom `depth`
    blocks down at its centre; `buried` sets its top `depth` blocks below the ground; `without` drops pieces.
  - Optional: `mode` (`land`, `island`, `water`), `cluster` (`[radius in blocks, [structures]]` on free land round the
    site), `legendary`, `crater` (a round lake round the site, e.g. Mt. Chimney's lava; written with `"crater": true`,
    so the lake clean-up leaves it alone), `islet`, `note`.
- `landmarks`: named sites with a position and a short `description`.
- `routes`: `name`, `pts` (polyline), `mode`: `land`, `water` (Surf), `bridge`, `tunnel`, `ferry` or `flight`.
  Optional fields say how the route is travelled in the games:
  - `stretches`: the route as the games travel it, replacing the route's own line. A list of `{name, mode, pts}`:
    each stretch is its own route with its own mode (for example a land road, then a tunnel; or Surf, then a short
    walk ashore). `pts` is in planning units; leave it out to use the route's own `pts` (a route that only changes
    mode). A stretch keeps the route's other fields. `land` stretches are cut where they cross 2+ tiles of sea
    (Surf) and only bridge single-tile jags; `bridge` stretches keep their crossings; `water` stretches get no road.
  - `throughCave`: the name of a cave system (`caveSystems[].name`) the land route passes through. The part of the
    route near that cave's footprint becomes a tunnel route (`<route> / <cave>`); a short land stub at either end joins
    the cave.
  - `fromCave`: the route starts inside this cave system instead of at a town. The start of the route, up to its
    first tile clear of towns, becomes a passage climbing out of the cave, so the route begins at a cave mouth
    (Route 216 leaving Mt. Coronet).
- `rivers`: `name`, `pts`, `estimated` (true where the games don't show it exactly).
- `labels`: map labels (mostly empty).

**Terrain**
- `elevation`: `seaY`; `bedY` (a ground-height grid, one Y per cell); `waterY`; `peaks` (name, position, `target`
  Y, `radius`, `kind`); `valleys`, `cliffZones`, `lakes` (position, `level`, `radius`), `waterBodies`.
- `caveSystems`: named caves with a path (`pts`), cave biomes, `floorTargetY` and a note. Optional:
  - `access`: where the cave opens, one entrance passage per target. A target is a route (`"Route 42"`: that route
    and its numbered parts; `"=Route 5–6"`: that part only; sea routes too, for island caves), a town
    (`"town:Dewford"`) or `"island"`: the land over the cave, for a cave island reached by boat. The mouth is the
    passage end nearest the target; a mouth by a sea route gets no road. Without `access`, the passage surfaces by the
    nearest road or town; a target with no land near enough falls back to that too.
  - `ruin`: the Cobblemon ruins its grottos get instead of the cave style's (Mt. Moon:
    `cobblemon:ruins/luna_henge_ruins`). Its cave routes (`throughCave`) and caverns get it too.
  - `boatFrom`: for an `"island"` cave, the town a boat leaves from. The converter finds the sea path from the town's
    shore to the sea beside the cave's mouth and adds it as a sea route (`<town>–<cave> boat`).
- Corrections to the grids, each a list of entries with a `label`, a `shape` and an optional `note`. A shape is
  `["ellipse", cx, cy, rx, ry]` or `["poly", [[x, y], ...]]` in planning units; its edges are jittered by smooth noise.
  The options are described above each pass in `tools/atlas/` (where the entries used to be):
  - `biomeFixes`: `to` (a biome, or `{old: new, "*": default}`) and `options` (`min_level`, `max_level`, `beach`,
    `coast_within`, `allow_low`, `off_places`, `late`, `small`): biome corrections (`atlas/biomes.py`).
  - `smoothingProtect`: places whose tiles keep their biome group through smoothing (`atlas/biomes.py`).
  - `coastFixes`: `polygon` (`[[x, y], ...]` in atlas tiles): cells inside become sea (`atlas/landmass.py`).
  - `elevationFixes`: `options` (`level`, `ring`, `pools`, ...): wetlands lowered to sea level (`atlas/terrain.py`).
  - `landExtensions`: `biome` and `options` (`level`, `step`, `min_tpu`): land the frame cut off, added back; the
    shape may reach past the frame (`atlas/biomes.py`).
  - `lakeTweaks`: `at` (`[x, y]` near the lake), `name` and `options` (`rimQuantile`).
  - `caveBiomes`: `target` (`["cavern", name prefix]` or `["point", x, y, radius]`), `biome` and `options` (`ring`,
    `minY`, `maxY`): cave biomes deep under the ground.
- `cavePlan`: per-cell cave ownership (`ownerGrid`), floor and ceiling Y, rock cover, chamber heights.
- `coastline`, `surface_diversity`, `regional_guide`: what each review pass changed in this region and why.

**Research trail**
- `version`, `tagline`, `notes`, `sources` (URLs), `reference_fit` (which reference map the layout was fitted to,
  and how).
- `legendary`: `points` (position, name, `kind`, the Pokémon, catalog `record_ids`), `structure_ids`, and
  `unplaced` entries with the reason.

## What the converter reads

Mainly `world`, `grid`, `biomes`, `towns` (with their optional fields), `sites`, `landmarks`, `routes` (by `mode`, with `stretches`, `throughCave`, `fromCave`), `rivers`, `elevation` (`bedY`, `waterY`,
`lakes`), `caveSystems` (with `access`, `boatFrom`, `ruin`), the corrections (`biomeFixes`, `smoothingProtect`, `coastFixes`,
`elevationFixes`, `landExtensions`, `lakeTweaks`, `caveBiomes`), `cavePlan` (`ownerGrid`, `floorY`) and `legendary.points`. The review and research fields
are there to explain decisions; changing them has no effect on the world.
