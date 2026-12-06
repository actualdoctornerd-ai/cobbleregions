# Scale: normal and test worlds

The converter builds the regions at one of three scales. Only the **wilderness** (the distances and wild terrain between
features) changes from one scale to another. Everything already built keeps its size in blocks:
- towns and cities;
- road and tunnel widths;
- harbours, piers and ships;
- rivers and lakes;
- caverns and landmarks;
- elevation heights.

| Scale | Blocks per atlas unit | Command | Folder | Sinnoh (land) |
|---|---|---|---|---|
| **normal** (default) | 480 | `python tools/convert_atlas.py "<atlas json>" regions/atlas` | `regions/atlas` | 4,800 × 4,800 |
| **test** (quick test worlds) | 240 | `python tools/convert_atlas.py "<atlas json>" regions/atlas-test --scale test` | `regions/atlas-test` | 2,400 × 2,400 |
| original (the atlas's first scale) | 960 | `--scale original` | (none kept) | 9,600 × 9,600 |

`--blocks-per-unit N` overrides `--scale`. Validate a folder with `./gradlew validateRegions` (normal) or
`./gradlew validateRegions -Pdir=regions/atlas-test` (test).

`REF_TPU` (12 tiles per unit, the original scale) is the reference in `tools/convert_atlas.py`. Wilderness settings that
were tuned in tiles scale by `tpu / REF_TPU`; everything else stays in blocks.

## Region sizes (blocks, including the ocean margin)

| Landmass | original 960 | normal 480 | test 240 |
|---|---|---|---|
| Kanto + Johto | 16,960 × 9,280 | 8,480 × 4,640 | 4,480 × 2,560 |
| Hoenn | 13,120 × 9,280 | 6,560 × 4,640 | 3,520 × 2,560 |
| Sinnoh | 11,200 × 11,200 | 5,600 × 5,600 | 3,040 × 3,040 |
| Unova | 12,160 × 11,200 | 6,080 × 5,600 | 3,280 × 3,040 |

- **Ocean margin:** 10 tiles at original, 5 at normal, 4 at test.
- **Ocean between regions:** at least 2,000 blocks between any two coasts at every scale. The frames start a scaled
  distance apart and the converter widens the gap until the rule holds. Frames end up 1,360 blocks apart (normal) and
  1,440 (test). The closest pair is Kanto-Johto ↔ Sinnoh at 2,001 blocks at both scales.
- **Layout:** Kanto is centred on x = 0 and joined to Johto at Route 27. World spawn is Pallet: x −960, z 560 (normal);
  x −400, z 320 (test).

## What scales and what stays

| Scales with the wilderness | Stays the same in blocks |
|---|---|
| atlas unit → blocks (route lengths, coast outlines, wild terrain) | tile size (80 blocks, 5×5 chunks) |
| ocean margin, coast bends past the frame, frame erosion band | town and city footprints: tile count and shape, worked out at the original scale and carried over (`ref_masks`), `TOWN_GROWTH` included; water under a footprint becomes low land |
| open-sea size for ports, "small island" size (by area) | harbour basins (2-3 tiles), 3-tile inlets, piers, ships, lighthouses |
| smoothing: minimum patch (64 tiles × scale², at least 9), filter windows, regrowth spacing | road width 12, tunnel width 9, river widths |
| speck size, marsh pool spacing, thin-water-strip minimum length | caverns: the original cell shape, centred where the cave now is; depths and roofs |
| | lakes: the original area (matched one to one from the original scale) as round lakes 3 blocks under their rim; marsh pools (24-56 blocks) |
| | elevation levels and heights (mountains keep their height, so slopes are steeper) |
| | landmark tiles, cluster radii (blocks), search radii |
| | `BIOME_FIXES`, `ELEVATION_FIXES`, `ATLAS_COAST_FIXES`, route `stretches` and `SMOOTHING['protect']`: they are in atlas units, so they land on the same places |

No Java assumes a scale. Cobble Regions reads tile size and positions from `cobbleregions.json`, and its 400-block rule for route
Pokémon Center pads is in blocks, so smaller scales give fewer pads.

## Crowded towns: spreading and nudges

Towns keep their size while the space between them shrinks.

- **How they are spread** (`plan_towns`): crowded pairs push each other apart a little at a time, along the axis they
  already lie on (west stays west, north stays north), so the games' layout holds. Then each town takes the nearest whole
  tile that is still clear.
- **Rules:**
  - every two towns keep at least one tile of open ground between their footprints (room for gatehouses and outskirts);
  - two towns a route links keep at least 2 tiles of road between their edges (at the normal and test scales);
  - a footprint grown to fit a city build (T-12) moves at most 2 tiles to keep off a lake's water; other towns over a lake
    stay put, with a warning.
- **Normal scale:** before T-12 no nudges were needed. With the city-build footprints (2026-12-05) 9 towns move by one
  tile: Celadon, Saffron, Oldale, Petalburg, Jubilife, Sandgem, Twinleaf, Hearthome and Solaceon.
- **Test scale:** 31 towns moved by 1-4 tiles (80-320 blocks). Each nudge is listed in `regions/atlas-test/conversion-report.md`.
  - The largest are Veilstone (+4 columns, from Solaceon), Canalave (−3 columns, from Jubilife), and Vermilion, Cerulean,
    Saffron, Lavender, Jubilife and Solaceon (2 tiles each).
  - Pewter, Lavender and Floaroma moved only because the towns around them spread.

## Routes

Measured as tiles of road between town edges:

| Region | Normal | Test | Shortest at test |
|---|---|---|---|
| Kanto + Johto | 301 tiles | 130 | 2 (Routes 1, 26-27, 29, 42) |
| Hoenn | 132 | 65 | 2 (Routes 112, 117) |
| Sinnoh | 203 | 104 | 2 (Routes 203, 218, 221) |
| Unova | 177 | 70 | 2 (Routes 3, 20, the ranch approach) |

- Every road keeps at least 2 tiles between town edges at the test scale.
- **Gone at the test scale:**
  - Unova Route 16, a short spur from Nimbasa toward Lostlorn, now lies inside Nimbasa's footprint.
  - Johto Route 27, which is all Surf at both scales.
- At the normal scale every road already has at least 2 tiles (shortest: Route 218 and Unova Route 16, 2 tiles each), so
  the 2-tile rule changed nothing there. Since T-12 (2026-12-05) the bigger city footprints can crowd their neighbours at
  the normal scale too, so the rule is on at the normal and test scales (off at the original scale).

## Other checks

- **Town footprints:** all 72 towns have identical tile counts and shapes at every scale. Pacifidlog stays on 4 sea tiles.
- **Caverns:** all 54 keep their original cell count.
- **Ports:** all 16 keep their harbour, pier and ship.
- **Lakes:**
  - Every original lake keeps its area. Each is assigned to one water group at the new scale; groups whose water already
    belongs to a placed lake are dropped.
  - This also slightly corrected the normal-scale lake radii from the earlier run (e.g. Lake at Y 118: 502 → 479 blocks).
    Nothing else at the normal scale changed.
- **Marsh pools:** the Great Marsh has 9 at normal and 1 at test; Icirrus has 1 at normal and 0 at test. The sea-level
  wetland cores shrink to 25 and 8 tiles at test, much of it under the towns.
- **validateRegions:** OK for both `regions/atlas` and `regions/atlas-test`.

## Biomes after smoothing

The minimum patch is 16 tiles (4×4) at normal and 9 tiles (3×3) at test.

| Region | Normal: patches / median / under min | Test: patches / median / under min |
|---|---|---|
| Kanto + Johto | 205 → 76 / 6 → 16.5 / 175 → 29 | 124 → 64 / 2 → 5 / 110 → 40 |
| Hoenn | 112 → 57 / 3 → 6 / 105 → 44 | 56 → 38 / 1 → 2 / 56 → 34 |
| Sinnoh | 199 → 82 / 5 → 17.5 / 164 → 24 | 136 → 58 / 2 → 4 / 123 → 36 |
| Unova | 168 → 83 / 8 → 24 / 107 → 21 | 110 → 48 / 3 → 10 / 88 → 15 |

- **Flagged:** at normal, Kanto-Johto `valley_clearing` went from 74 to 32 tiles. At test, nothing.
- **Lost:** no biome is missing at either scale.
- **Hoenn at test** is mostly towns, fixed places and coast, so its biome patches stay small.
- **Tables:** the per-biome tables are in each folder's `conversion-report.md` under "Biome smoothing".

## Maps

`docs/research/scale/<prefix>-full-<region>.png` at 6 px per tile, so the images show the real size differences:
- `original-960-full-<region>.png`: the original scale (960 blocks per unit);
- `normal-480-full-<region>.png`: the normal scale;
- `test-240-full-<region>.png`: the test scale.

Redraw with:

`python tools/render_biome_audit.py "<atlas json>" <folder> docs/scale --prefix <name> --full --only "Kanto,Johto,Hoenn,Sinnoh,Unova" --no-legend --blocks-per-unit <480|240|960>`

The crops in `docs/research/biome-audit/` and `docs/research/biome-smoothing/` were drawn at the original scale. They show the fixes, which
carry over in atlas units.
