# Lakes, rivers, lower ground and seas

This round of fixes came from in-game reports on the test-scale Kanto–Johto world.

## Lakes

- **Size.** Lakes are wilderness, so they scale with the map: the original lake's area × scale². The Lake of Rage is
  now 239 blocks across at the normal scale (radius) and 119 at the test scale; it was 479 at both. Marsh pools are
  features and keep their block size (24–56).
- **Water level.** A lake's water is 2 blocks under the lowest natural ground just outside its shore, measured every
  30° (Java `Places.lakeLevel`). Its banks therefore only ever cut down; a lake no longer sits at sea level in a
  highland.
- **Banks.** Outside the shore, the ground rises from just above the water to the natural ground in that direction, at a
  1-in-3 slope. Each bank is 14 to 120 blocks wide, set by the height to climb, and then fades into the terrain over 12
  blocks. This replaces the old flat ring at water + 2 and the cliff behind it.
- **Floating cave clutter** (was `LakeCleanupMixin`; since 2026-12-06 lake water goes in at the aquifer stage, `RoadAquiferMixin`):
  - any short run of solid cave material with water or air under it, inside a lake, becomes water (dripstone, moss,
    clay pools, lichen, vines, stone…);
  - air and lava in the water become water;
  - dripstone poking out of the surface is removed;
  - crater lakes, which hold a structure, are left alone.

## Rivers

- **Never above the land.** At each point a river's water is at most 2 blocks under the lowest natural ground across
  its channel and banks, and it never rises toward the mouth (Java `Places.fittedLevels`). So its banks only cut down;
  there are no aqueducts.
- **Converter levels follow the final ground.** The converter also caps every river point under its tile's final
  elevation band, after lowering, wetlands, towns and ports, at every scale (`fit_river_levels`).
- **Biome.** The channel of a Cobble Regions river is `minecraft:river` (`frozen_river` where its land is snowy), and the land
  biome runs right up to it.

## Lower ground, mountains kept

- **The change.** Atlas ground below Y 138 is brought down (`ground_remap`). Up to Y 115 it is squeezed toward sea
  level (× 0.4), then ramps smoothly back up into the mountain foot. Mountains (levels 6–9) keep their heights.
- **Foothills.** Next to a mountain, the ground steps down at most one level per tile and never rises above its old
  level, so the lowered land ramps into the mountains.
- **Height distribution** (approximate ground Y of land below the mountain bands, old → new; also in each folder's
  `conversion-report.md`):

| Region | normal p25 / median / p75 / p90 | test p25 / median / p75 / p90 |
|---|---|---|
| Kanto + Johto | 79→70 / 91→70 / 107→91 / 127→127 | 79→70 / 91→79 / 107→107 / 127→127 |
| Hoenn | 70→64 / 79→70 / 107→91 / 127→107 | 70→64 / 79→70 / 91→91 / 107→107 |
| Sinnoh | 79→70 / 91→70 / 91→79 / 107→107 | 79→70 / 91→70 / 91→79 / 107→107 |
| Unova | 79→70 / 91→70 / 91→79 / 107→107 | 79→70 / 91→70 / 91→79 / 107→107 |

  The p90 stays because the land nearest the mountains is the foothill ramp.

## Cold biomes only up high

- **The rule** (`HIGH_BIOMES`). Peaks, slopes, groves, glaciers, alpine and rocky-mountain biomes are allowed only at or
  above their elevation band. Below it they take the lowland biome of their neighbours.
- **Snowy-by-design places.** Inside the snowy `BIOME_FIXES` areas (Snowpoint, Routes 216–217, Ice Path, Icirrus,
  Seafoam) they take lowland snow instead: snowy taiga for groves, snowy plains otherwise.
- **Tiles changed:**

| Region | normal | test |
|---|---|---|
| Kanto + Johto | 44 | 17 |
| Hoenn | 10 | 0 |
| Sinnoh | 18 | 8 |
| Unova | 7 | 3 |

  The grove by Goldenrod became shrubland at normal and plains at test.

## Seas

- **Coverage.** Every sea takes the climate of its nearest land, between the regions too. Every region's coastal land
  counts, weighted by distance, so Minecraft's own random cold and frozen oceans no longer appear.
- **Smoothing.**
  - The land is averaged over a 14-tile radius (wider far out at sea), with weights that fade smoothly to the edge of the
    window.
  - The result is interpolated between points 64 blocks apart, and read through the same warp and dither as land biome
    borders, so temperature borders are natural curves, not tile steps.
- **Frozen sea.** Frozen ocean only where at least 80% of the nearby land is snowy; cold ocean where at least 60% is.
  Otherwise the classes run warm → lukewarm → ocean.
- **Ice.** Ice ("freeze top layer") and icebergs follow the biome, so they now appear only in frozen seas.
- **Render.** `docs/research/lakes-rivers-oceans/sea-whirl-normal.png` and `sea-whirl-test.png` show the sea climate off Johto's
  west coast (Whirl Islands), the old rule on the left and the new on the right. Colours:
  - grey: natural ocean outside the region frame;
  - dark blue: ocean;
  - light blue: lukewarm;
  - teal: warm;
  - white: frozen;
  - green: land.

## In-game check (test scale, world `lakesworld`, port 25572)

The server was a separate copy of the test server (`minecraft-mods/lakes-test-server`), so the shared jar was never
swapped. The "before" world was built with the previous jar and regions; the "after" world with this build.

- **Lake of Rage, before** (`xsec-lake-of-rage-before.txt`, `lake-of-rage-before.png`):
  - the lake was 479 blocks across, its basin at Y 55 (water near sea level);
  - the ground beside it was at Y 110, a 55-block cliff;
  - a dry trench at Y 64 ran between the lake and Mahogany's town square (Y 110).
- **Lake of Rage, after** (`xsec-lake-of-rage-after.txt`, `lake-of-rage-after.png`):
  - the lake is 119 blocks across, with water at Y 87;
  - natural ground round its shore is Y 41 lowest / 110 median / 156 highest; the 20th percentile minus 2 sets the
    level;
  - the basin floor is at Y 79 and is filled with water; the banks climb 1 in 3;
  - the lake no longer reaches Mahogany, now at Y 97 after the lowering;
  - one step remains between Mahogany's square and the dip south of the lake (Y 64 → 97 within 25 blocks). That is the
    town's flattening edge, which the cities agent's blending change covers.
- **Other lakes and rivers:**
  - Lake at Y 82 (Kanto): water at Y 63 against ground 50 / 61 / 91 (the level is clamped to sea level).
  - Rivers lowered in game: Lake of Rage outlet (2 of 2 points, by up to 34 blocks), Power Plant / Route 10 river (3 of
    9, by up to 62).
- **The aqueduct at 649, −583:**
  - before, the channel ran along a ridge at Y 121–139 between valleys at Y 91;
  - after, the river (`minecraft:river` biome) runs in the valley at Y 83–91 (`xsec-river-*.txt`, `river-649-583-*.png`);
  - the flat area at Y 151 beside it is a landmark pad, not the river.
- **Cleanup:** the lake cleanup filled the basins and cleared floating cave blocks; about 4,000 blocks in the 256
  chunks round the Lake of Rage, most of them air in the basin.

## Follow-ups (offshore banks, Surf tiles, seas in game)

- **No banks in the sea.** River and lake bank shaping is skipped where the landmass outline says open sea (more than 6
  blocks offshore; `Places`). The converter also drops river points that continue out to sea past the mouth: 9 / 4 / 3 / 2
  points (normal, Kanto–Johto / Hoenn / Sinnoh / Unova) and 4 / 0 / 1 / 0 (test).
- **Surf (W) tiles are real water** (`ensure_surf_water`). At every scale, each W tile gets open water on its four sides
  (never over a town, road, landmark or cave tile). Land next to it is lowered to level 1, and one tile further to
  level 3, so the smooth terrain can't close the strait.

  | | Kanto + Johto | Hoenn | Sinnoh | Unova |
  |---|---|---|---|---|
  | normal: tiles made water | 14 | 14 | 9 | 6 |
  | normal: shore tiles lowered | 46 | 27 | 1 | 11 |
  | test: tiles made water | 8 | 11 | 4 | 4 |
  | test: shore tiles lowered | 19 | 5 | 7 | 0 |

  - At the Route 26–27 stub (−742, 28, test scale) the ground across the old mountain tiles is now Y 63–65 shore, down to
    water from x −700.
- **Seas in game** (test scale, 0.5 km grid over the whole map):
  - Cold and frozen ocean appear only north of Snowpoint: frozen just off the snowy coast, cold further out.
  - Nowhere else is cold or frozen; the rest is warm, lukewarm or ordinary ocean.
  - Off the Whirl Islands the sea runs ocean → lukewarm with no frozen strip.
  - One stray `cold_ocean` turned up on Route 12's sea-bridge tiles. Sea-cell and non-biome columns had kept the natural
    biome; now every natural sea there takes its coast's climate too (`seaOr`).
