# The region atlas (`regions/source/region-plans.json`)

The converter's input: one JSON file (about 3.4 MB) holding the researched plan of all five regions. It was built
by tracing the games' region maps and checking each place against Bulbapedia and Serebii (sources are listed
inside). It's written in abstract **planning units**, not blocks. The converter scales it to blocks
([converter.md](converter.md)): 480 blocks per unit at normal scale, 240 at test scale.

You rarely edit this file. Most corrections belong in the converter's fix tables (`BIOME_FIXES`, `ROUTE_FIXES`,
`ELEVATION_FIXES`, `ATLAS_COAST_FIXES`, `TOWN_GROWTH`…), which are applied on top of it and documented in each
conversion's `conversion-report.md`. Edit the atlas itself only when the underlying research was wrong.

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

## A region (`maps[]`)

**Layout**
- `name`, `w`, `h` (size in units), `cols`, `rows` (size in cells), `cellSize`, `subdivisions`.
- `grid`: surface biome codes, one string per row. `cavesGrid`, `skyGrid`: the same for the cave and sky layers
  (`.` = nothing). `biomeKeys`, `cavesKeys`, `skyKeys` list the codes each grid uses.
- `boundary_context`: what lies beyond each map edge (open sea, more land), which the converter uses when extending
  land past the frame.

**Places**
- `towns`: `name`, `x`, `y`, `kind` (`town`, `city`, `water town`), `biome`.
- `landmarks`: named sites with a position and a short `description`.
- `routes`: `name`, `pts` (polyline), `mode`: `land`, `water` (Surf), `bridge`, `tunnel`, `ferry` or `flight`.
- `rivers`: `name`, `pts`, `estimated` (true where the games don't show it exactly).
- `labels`: map labels (mostly empty).

**Terrain**
- `elevation`: `seaY`; `bedY` (a ground-height grid, one Y per cell); `waterY`; `peaks` (name, position, `target`
  Y, `radius`, `kind`); `valleys`, `cliffZones`, `lakes` (position, `level`, `radius`), `waterBodies`.
- `caveSystems`: named caves with a path (`pts`), cave biomes, `floorTargetY` and a note.
- `cavePlan`: per-cell cave ownership (`ownerGrid`), floor and ceiling Y, rock cover, chamber heights.
- `coastline`, `surface_diversity`, `regional_guide`: what each review pass changed in this region and why.

**Research trail**
- `version`, `tagline`, `notes`, `sources` (URLs), `reference_fit` (which reference map the layout was fitted to,
  and how).
- `legendary`: `points` (position, name, `kind`, the Pokémon, catalog `record_ids`), `structure_ids`, and
  `unplaced` entries with the reason.

## What the converter reads

Mainly `grid`, `biomes`, `towns`, `landmarks`, `routes` (by `mode`), `rivers`, `elevation` (`bedY`, `waterY`,
`lakes`), `caveSystems`, `cavePlan` (`ownerGrid`, `floorY`) and `legendary.points`. The review and research fields
are there to explain decisions; changing them has no effect on the world.
