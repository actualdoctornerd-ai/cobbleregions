# Region mock-ups: format for the surface, elevation and underground maps

Give this to the agent making the region mock-ups. If the files follow it, they convert straight into Cobble Regions (the Minecraft mod that builds the world) with a script, without hand-fixing.

---

## The three maps share one grid

- Per region, write **one JSON file**, `<region>-grid.json` (lowercase region name), plus any PNG/SVG renders you like for people to look at. The JSON is what gets converted; the pictures are not read.
- All three maps use the **same grid**: the same `cols` × `rows`, north at the top, column 1 at the west edge.
- Keep the existing fields: `name`, `w`, `h` (planning units), `cols`, `rows`, `cell_size_units`, `axis`.
- Each **map layer** is a list of `rows` strings, each exactly `cols` characters long, **one character per cell**.
- Positions of points (towns, landmarks, route bends) stay in planning units (`x` east, `y` south, origin at the north-west corner), as now.

Scale: one planning unit becomes **480 blocks** of wilderness at the normal scale (6 tiles of 80 blocks), so Sinnoh (10 × 10 units) is 4,800 × 4,800 blocks; the test scale is 240. Towns, road widths, ports, lakes, caverns and heights keep their built block sizes at every scale (see `docs/research/scale.md`). Each region becomes **its own island**, with at least 2,000 blocks of ocean around it, **except Kanto and Johto, which stay connected by land at Route 27** (one landmass).

## 1. Surface map (`grid` + `biomes`)

As you have it now, with these rules:

- `grid`: one biome code per cell. `biomes`: code → `[label, biome id, colour]`.
- **Water:** use `O` for sea and one code for inland lakes/bays (e.g. `R`). Lakes and bays as cells are fine.
- **Rivers:** don't paint rivers as cells (one cell is about 250 blocks of water at full scale). Draw them in `rivers` as centre lines, `pts` in units, with an optional `width` in blocks (default 8).
  - A river is carved down to sea level and filled with water, so run rivers through **low ground** (elevation 0–2) to the sea or a lake. A river drawn across hills or mountains cuts a gorge.
  - Roads crossing a river get a bridge automatically.
- **Beaches:** don't paint beach cells; the coast generates its own beaches. Put the land biome right up to the water.
- **Biomes:** use only biome ids that exist in COBBLEVERSE with Terralith. These Terralith biomes are **replaced** by the pack and must not be used: `tropical_jungle`, `yellowstone`, `highlands`, `jungle_mountains`, `painted_mountains`, `snowy_maple_forest`, `alpha_islands`, `basalt_cliffs`, `desert_spires`, `emerald_peaks`, `fractured_savanna`, `frozen_cliffs`, `granite_cliffs`, `gravel_desert`, `haze_mountain`, `rocky_shrubland`, `savanna_badlands`, `scarlet_mountains`, `shield_clearing`, `skylands_*`, `stony_spires`, `warped_mesa`, `white_mesa`, `windswept_spires`. For tropical forest use `minecraft:jungle`, `minecraft:sparse_jungle`, `terralith:rocky_jungle` or `terralith:amethyst_rainforest`.
- **Town ground:** a town's footprint should sit on a flat biome a village fits (plains, meadow, desert, savanna, snowy plains, taiga, or Terralith valley/clearing biomes), even inside a forest or mountains.

## 2. Elevation map (`elevation`)

One character per cell, describing **how high the land is**:

| Char | Meaning | Roughly (blocks above sea level) |
|---|---|---|
| `.` | water (sea, lake) | — |
| `0` | shore / very low land | 1–4 |
| `1` | lowland, plains | 4–10 |
| `2` | gentle rolling land | 8–18 |
| `3` | hills | 15–30 |
| `4` | high hills, plateaus | 25–45 |
| `5` | foothills, low mountains | 35–60 |
| `6` | mountains | 50–90 |
| `7` | high mountains | 70–120 |
| `8` | peaks | 100–160 |
| `9` | the region's highest summits (Mt. Silver, Mt. Coronet's top, Mt. Chimney) | 130–200 |

- Every land cell in `grid` must have a digit; every water cell must be `.`.
- Think in landscapes, not single cells: ranges rise and fall over several cells. Avoid a `1` cell right next to an `8` unless you mean a cliff.
- **Towns:** 0–2 (Cobble Regions flattens town ground anyway). **Routes:** whatever the land is; roads are graded to follow it.
- **Volcanoes / calderas:** a ring of high digits around a lower centre works (e.g. Mt. Chimney `8`s around a `6`).
- Heights are approximate; Minecraft terrain adds its own detail on top.

## 3. Underground map (`underground`)

One character per cell, describing **what is under the surface**:

| Char | Meaning |
|---|---|
| `.` | nothing special (natural caves only) |
| `t` | a cave-route tunnel runs under this cell |
| `e` | a tunnel entrance: the tunnel opens onto the surface here |
| `c` | a cavern: a big open underground room |

Plus two lists that say which cells belong together:

```json
"tunnels": [
  {
    "name": "Mt. Moon",
    "cells": [[11, 14], [11, 15], [11, 16], [11, 17], [11, 18]],
    "connects": ["Route 3", "Route 4"],
    "width": 9,
    "style": "stone"
  }
],
"caverns": [
  {
    "name": "Cerulean Cave",
    "cells": [[6, 20], [6, 21], [7, 20], [7, 21]],
    "depth": 30,
    "height": 14,
    "style": "crystal",
    "structure": null,
    "notes": "entered from the Route 24 tunnel"
  }
]
```

- **Cells** are `[row, column]`, 1-based, in the same grid.
- **Tunnels:** `cells` is the **ordered** path, from one entrance to the other. Each cell is next to the previous one (diagonals OK). Both ends are `e` cells, and the cells between are `t` (or `c` where it passes through a cavern).
  - A tunnel needs a mountain over it: most of its `t` cells should be elevation **5 or higher**, and its `e` ends should be at the foot of the slope, next to a route or town.
  - A tunnel may end inside a cavern instead of at an `e`: its last cell is then a `c` cell of that cavern.
- **Caverns:** `depth` is blocks from the ground surface down to the cavern floor (default 30). `height` is the room height in blocks (default 12). Put them under elevation **4+** unless they're meant to be shallow, and give them at least 2×2 cells.
  - `style`: stone, ice, crystal, dark, sand or volcanic.
  - `structure`: an optional structure id to place inside, e.g. a legendary's site; otherwise null.
  - Reach a cavern by a tunnel that ends in it.
- Sinnoh's Underground: a few large caverns joined by tunnels is fine; don't try to draw the whole network.

## Routes, towns, landmarks (overlays)

As now (`towns`, `routes`, `landmarks` with points in units), plus:

- **routes**:
  - `mode`: `land`, `bridge`, `water`, `tunnel`, `ferry` or `flight`. Only `land` and `bridge` become roads; `tunnel` routes must match a `tunnels` entry by `name`.
  - optional `width` in blocks (default 12; at least 10);
  - optional `surface` (dirt path, gravel, sand, snow, boardwalk, cobble, brick...).
- **towns**:
  - `kind`: `town`, `city` or `big city`;
  - `gymLeader`: English name, or null;
  - optional `village`, e.g. `"fighting"` or `"dark"` for themed towns.
- **landmarks**:
  - optional `legendary`: the Pokémon whose shrine/site this is, e.g. `"Articuno"`;
  - `placement`: `"map"` (exactly here) or `"near"` with `nearTown`.
  - Landmarks **inside** a town (Bell Tower, Radio Tower) go in that town's `buildings` list instead.

## Checks before you hand it over

- Every layer has exactly `rows` strings of exactly `cols` characters.
- Water in `grid` ⇔ `.` in `elevation`.
- No replaced biome ids.
- Every tunnel path is connected, starts and ends at `e` (or in a cavern), and mostly runs under elevation 5+.
- Every cavern has a tunnel reaching it.
- Town points sit on flat-biome cells with elevation 0–2.
