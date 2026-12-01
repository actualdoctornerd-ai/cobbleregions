# Biome smoothing (all regions)

Goal (the user's words): "larger individual biomes, not broken up", with every biome still represented. Implemented as
`SMOOTHING` / `smooth_biomes()` in `tools/convert_atlas.py`. It runs after `BIOME_FIXES` on all regions
(`SMOOTHING['regions']`); set that to `[]` to switch it off.

The converter also writes the in-game blend to match the large areas: `blend.smoothing` 1.0 and `dither` 2. The other blend
settings are unchanged.

## Patch statistics

Land tiles of 80 blocks, with towns and coast excluded. Each cell is before → after.

| Region | Patches | Median patch (tiles) | Largest patch | Patches under 8×8 |
|---|---|---|---|---|
| Kanto + Johto | 273 → 83 | 11 → 66 | 1476 → 1714 | 241 → 28 |
| Hoenn | 152 → 66 | 6.0 → 26.0 | 181 → 181 | 143 → 46 |
| Sinnoh | 242 → 81 | 13.0 → 70 | 564 → 772 | 210 → 23 |
| Unova | 199 → 85 | 17 → 104 | 700 → 945 | 137 → 21 |

Most of the remaining small patches are protected or isolated:
- single-biome fixes (e.g. Route 228 desert, Johto Safari Zone desert, Seafoam ice);
- volcanoes, small islands, and spots on coastal spits;
- audited places;
- deliberate specks, biomes with fewer than 16 tiles in the region (e.g. mangrove, pale garden, brushland).

Hoenn has the most of these (46), because it is small and dense with fixed places.

## Flags

- **Hoenn `forest`** went from 343 to 167 tiles (49%), split over 14 patches with the largest 51.
  - Hoenn's ordinary forest was scattered among many fixed and protected places: Petalburg Woods, the Route 111 desert,
    Route 113 ash, Route 119 and Fortree.
  - Regrowth found room for only 167 of its 172-tile target.
- **No other biome disappeared or shrank by more than half in any region.**
- These biomes ended without a single 8×8 area:
  - **Small by nature:** Stark Mountain's and Cinnabar's volcanoes, the Route 227 ash, Lavaridge's crater, Unova's small
    desert variants, and the specks under 16 tiles.
  - **Split into two or three areas of 35-62 tiles:** Kanto-Johto cold shrubland (36), savanna (61); Hoenn desert canyon,
    savanna, sparse jungle, rocky mountains, shrubland, bamboo jungle; Sinnoh flower forest (54), desert (42), sunflower
    plains (51).

## Steps

1. **Elevation bands.** Lowland woods and grass at levels 6-7 become `terralith:forested_highlands` or
   `terralith:alpine_highlands`. At levels 8-9 they become `terralith:rocky_mountains`, or `snowy_slopes` among snowy
   neighbours. The later steps then make these bands into coherent belts.
2. **Consolidate near-duplicates.** For jungle and rock the plain biome (`jungle`, `rocky_mountains`) wins when it holds a
   quarter of the area. Biomes fall into groups: broadleaf forests, conifers, grassland, highland, rock,
   snowy lowland, snowy forest, snowy peaks, marsh, jungle and desert. Inside each connected area of one group, the
   dominant biome takes over the rest, unless another member already forms an area of 64 tiles or more.
3. **Majority filter.** Four passes take each tile to the most common biome in its window: two passes over 7×7, then two
   over 5×5. Borders between big areas become broad curves. A tile only takes a biome its elevation allows: no marsh above
   level 4, no rock or snowy peaks below level 5, no lowland woods above level 5.
4. **Merge small patches.** Patches under 8×8 merge into the neighbour they share most border with. A 3×3 pass then removes
   one-tile slivers, and the merge runs again.
5. **Transition bands only where biomes truly clash.** Snow against desert or jungle gets cold shrubland; marsh against
   snowy peaks gets taiga. Each is one continuous band. None were needed in Sinnoh. The earlier broken, noisy strips are gone.
6. **Keep every biome.** A biome that disappeared, shrank by more than half, or lost its last 8×8 area is regrown as one
   coherent area at its densest original spot (where the atlas put most of it).
   - The area grows to at least 8×8, or half its original size if that is bigger, edge-connected so it is one patch. If
     the original spot has no room, it tries the nearest free spots that suit it. It takes tiles of its own group first
     and is lobed by noise rather than round.
   - Biomes under 16 tiles in the whole region are kept at their size; they are deliberate specks.
   - A final merge tidies fragments, but never takes a biome below its share or removes its largest area.

## What it protects

- **Fixed:** towns, single-biome `BIOME_FIXES` (e.g. Route 228 desert, Petalburg Woods), volcanoes, water and coast.
- **May change only within their own group:**
  - tiles of multi-biome fixes, so the Northern snowfield stays all snow and the Great Marsh stays all swamp or orchid swamp;
  - landmark and cave tiles;
  - the places the audit found already right (`SMOOTHING['protect']`), in every region: e.g. Eterna Forest, Floaroma,
    Route 119, Fortree, Sootopolis, Mt. Moon, Ilex Forest, National Park, Pinwheel Forest, Twist Mountain, Village Bridge.
    Each such place consolidates on its own, by its own dominant biome, and stays out of the regional filter. So Ilex
    Forest became dark forest, Pinwheel Forest old-growth birch, Fortree jungle, and Mt. Moon stayed rocky mountains.
    Rare biomes are never regrown inside these places.
- **Absorbing:** protected areas still vote, so they can absorb neighbouring fragments. The Great Marsh became one swamp
  of 721 tiles; Eterna Forest became 81% dark forest.

## Every biome, before and after

### Kanto + Johto

| Biome | Tiles before | Patches before | Tiles after | Patches after | Largest area after | Flag |
|---|---|---|---|---|---|---|
| terralith:forested_highlands | 2616 | 15 | 2776 | 5 | 1714 |  |
| forest | 1159 | 28 | 1182 | 6 | 423 |  |
| terralith:rocky_mountains | 1150 | 10 | 958 | 5 | 431 |  |
| birch_forest | 874 | 31 | 572 | 4 | 190 |  |
| sunflower_plains | 383 | 16 | 195 | 1 | 195 |  |
| meadow | 374 | 21 | 205 | 4 | 77 |  |
| terralith:shrubland | 358 | 8 | 862 | 4 | 608 |  |
| plains | 328 | 20 | 337 | 3 | 232 |  |
| terralith:valley_clearing | 296 | 11 | 150 | 2 | 118 |  |
| flower_forest | 207 | 19 | 120 | 1 | 120 |  |
| snowy_slopes | 197 | 4 | 292 | 3 | 221 |  |
| cherry_grove | 193 | 6 | 103 | 1 | 103 |  |
| terralith:blooming_valley | 188 | 6 | 102 | 1 | 102 |  |
| windswept_hills | 170 | 2 | 142 | 1 | 142 |  |
| terralith:steppe | 169 | 4 | 210 | 1 | 210 |  |
| terralith:lavender_forest | 154 | 6 | 78 | 5 | 69 |  |
| old_growth_birch_forest | 146 | 6 | 116 | 1 | 116 |  |
| jagged_peaks | 119 | 1 | 119 | 1 | 119 |  |
| terralith:cold_shrubland | 98 | 2 | 64 | 2 | 36 |  |
| terralith:lush_valley | 97 | 5 | 64 | 1 | 64 |  |
| terralith:sakura_grove | 95 | 1 | 84 | 1 | 84 |  |
| taiga | 91 | 2 | 81 | 1 | 81 |  |
| dark_forest | 85 | 11 | 87 | 1 | 87 |  |
| swamp | 64 | 5 | 133 | 1 | 133 |  |
| old_growth_spruce_taiga | 49 | 2 | 66 | 1 | 66 |  |
| savanna | 41 | 2 | 67 | 2 | 61 |  |
| terralith:orchid_swamp | 39 | 1 | 68 | 1 | 68 |  |
| terralith:bryce_canyon | 38 | 1 | 64 | 1 | 64 |  |
| grove | 38 | 1 | 65 | 1 | 65 |  |
| terralith:lavender_valley | 38 | 1 | 64 | 1 | 64 |  |
| terralith:white_cliffs | 37 | 1 | 64 | 1 | 64 |  |
| terralith:alpine_grove | 37 | 1 | 64 | 1 | 64 |  |
| stony_peaks | 37 | 1 | 64 | 1 | 64 |  |
| terralith:yosemite_cliffs | 34 | 1 | 64 | 1 | 64 |  |
| terralith:blooming_plateau | 34 | 1 | 66 | 1 | 66 |  |
| terralith:brushland | 34 | 1 | 123 | 1 | 123 |  |
| terralith:sakura_valley | 34 | 1 | 64 | 1 | 64 |  |
| windswept_gravelly_hills | 33 | 1 | 64 | 1 | 64 |  |
| terralith:yosemite_lowlands | 25 | 1 | 72 | 1 | 72 |  |
| snowy_taiga | 21 | 2 | 64 | 1 | 64 |  |
| terralith:alpine_highlands | 19 | 2 | 64 | 1 | 64 |  |
| terralith:volcanic_peaks | 17 | 2 | 17 | 2 | 13 |  |
| dappled_forest | 13 | 2 | 13 | 1 | 13 |  |
| frozen_peaks | 9 | 2 | 9 | 2 | 7 |  |
| windswept_forest | 9 | 3 | 9 | 1 | 9 |  |
| terralith:birch_taiga | 8 | 1 | 8 | 1 | 8 |  |
| desert | 4 | 1 | 4 | 1 | 4 |  |
| pale_garden | 2 | 1 | 2 | 1 | 2 |  |

### Hoenn

| Biome | Tiles before | Patches before | Tiles after | Patches after | Largest area after | Flag |
|---|---|---|---|---|---|---|
| forest | 343 | 18 | 167 | 14 | 51 | shrank >50% |
| jungle | 336 | 25 | 260 | 3 | 136 |  |
| terralith:forested_highlands | 226 | 7 | 130 | 6 | 87 |  |
| terralith:ashen_savanna | 181 | 1 | 181 | 1 | 181 |  |
| birch_forest | 165 | 11 | 83 | 1 | 83 |  |
| dark_forest | 125 | 1 | 127 | 1 | 127 |  |
| terralith:volcanic_peaks | 120 | 3 | 120 | 3 | 78 |  |
| desert | 111 | 3 | 118 | 3 | 115 |  |
| terralith:caldera | 81 | 1 | 81 | 1 | 81 |  |
| terralith:cloud_forest | 71 | 4 | 64 | 1 | 64 |  |
| flower_forest | 67 | 6 | 64 | 1 | 64 |  |
| terralith:desert_canyon | 61 | 10 | 65 | 2 | 62 |  |
| savanna | 52 | 2 | 64 | 2 | 41 |  |
| meadow | 51 | 3 | 64 | 1 | 64 |  |
| sparse_jungle | 45 | 6 | 65 | 2 | 62 |  |
| plains | 44 | 11 | 64 | 1 | 64 |  |
| terralith:volcanic_crater | 43 | 2 | 43 | 2 | 25 |  |
| terralith:rocky_jungle | 41 | 2 | 64 | 1 | 64 |  |
| terralith:rocky_mountains | 37 | 4 | 73 | 4 | 35 |  |
| terralith:shrubland | 36 | 6 | 64 | 3 | 60 |  |
| windswept_savanna | 36 | 3 | 75 | 1 | 75 |  |
| terralith:savanna_slopes | 34 | 3 | 64 | 1 | 64 |  |
| terralith:mirage_isles | 31 | 1 | 39 | 1 | 39 |  |
| terralith:amethyst_rainforest | 31 | 1 | 64 | 1 | 64 |  |
| sunflower_plains | 29 | 4 | 64 | 1 | 64 |  |
| bamboo_jungle | 27 | 4 | 64 | 2 | 42 |  |
| terralith:lush_valley | 26 | 1 | 32 | 1 | 32 |  |
| terralith:blooming_valley | 23 | 3 | 64 | 1 | 64 |  |
| savanna_plateau | 18 | 3 | 64 | 1 | 64 |  |
| terralith:orchid_swamp | 3 | 1 | 3 | 1 | 3 |  |
| terralith:hot_shrubland | 2 | 1 | 2 | 1 | 2 |  |
| terralith:brushland | 1 | 1 | 1 | 1 | 1 |  |

### Sinnoh

| Biome | Tiles before | Patches before | Tiles after | Patches after | Largest area after | Flag |
|---|---|---|---|---|---|---|
| forest | 944 | 21 | 888 | 7 | 323 |  |
| taiga | 677 | 12 | 653 | 5 | 175 |  |
| swamp | 603 | 3 | 793 | 2 | 772 |  |
| terralith:valley_clearing | 492 | 4 | 359 | 2 | 219 |  |
| birch_forest | 440 | 8 | 433 | 4 | 217 |  |
| terralith:steppe | 412 | 5 | 413 | 3 | 158 |  |
| terralith:forested_highlands | 387 | 14 | 218 | 5 | 78 |  |
| old_growth_birch_forest | 357 | 9 | 326 | 3 | 145 |  |
| terralith:rocky_mountains | 345 | 13 | 324 | 3 | 234 |  |
| terralith:birch_taiga | 302 | 8 | 152 | 1 | 152 |  |
| snowy_taiga | 276 | 11 | 193 | 2 | 126 |  |
| snowy_plains | 264 | 10 | 205 | 1 | 205 |  |
| old_growth_spruce_taiga | 258 | 3 | 199 | 1 | 199 |  |
| old_growth_pine_taiga | 252 | 4 | 264 | 2 | 149 |  |
| meadow | 219 | 6 | 175 | 1 | 175 |  |
| snowy_slopes | 215 | 10 | 108 | 2 | 107 |  |
| plains | 162 | 15 | 122 | 2 | 121 |  |
| terralith:shrubland | 145 | 2 | 146 | 1 | 146 |  |
| terralith:cold_shrubland | 129 | 5 | 95 | 1 | 95 |  |
| frozen_peaks | 106 | 10 | 108 | 1 | 108 |  |
| terralith:orchid_swamp | 103 | 6 | 64 | 1 | 64 |  |
| terralith:wintry_lowlands | 93 | 2 | 96 | 1 | 96 |  |
| terralith:wintry_forest | 91 | 7 | 64 | 1 | 64 |  |
| sparse_jungle | 89 | 8 | 120 | 1 | 120 |  |
| terralith:shield | 72 | 2 | 64 | 1 | 64 |  |
| jagged_peaks | 71 | 2 | 164 | 1 | 164 |  |
| stony_peaks | 69 | 2 | 67 | 1 | 67 |  |
| dark_forest | 55 | 3 | 127 | 1 | 127 |  |
| terralith:lush_valley | 52 | 7 | 68 | 1 | 68 |  |
| terralith:volcanic_peaks | 47 | 1 | 47 | 1 | 47 |  |
| terralith:temperate_highlands | 47 | 2 | 67 | 1 | 67 |  |
| flower_forest | 42 | 3 | 64 | 2 | 54 |  |
| ice_spikes | 38 | 1 | 94 | 1 | 94 |  |
| terralith:siberian_taiga | 38 | 1 | 66 | 1 | 66 |  |
| terralith:ice_marsh | 37 | 1 | 70 | 1 | 70 |  |
| terralith:snowy_cherry_grove | 37 | 1 | 64 | 1 | 64 |  |
| terralith:ashen_savanna | 37 | 1 | 37 | 1 | 37 |  |
| terralith:snowy_shield | 36 | 1 | 64 | 1 | 64 |  |
| terralith:glacial_chasm | 36 | 1 | 65 | 1 | 65 |  |
| terralith:siberian_grove | 35 | 1 | 64 | 1 | 64 |  |
| windswept_gravelly_hills | 35 | 1 | 64 | 1 | 64 |  |
| desert | 35 | 1 | 65 | 2 | 42 |  |
| terralith:alpine_highlands | 30 | 1 | 64 | 1 | 64 |  |
| jungle | 25 | 5 | 244 | 1 | 244 |  |
| sunflower_plains | 21 | 2 | 64 | 3 | 51 |  |
| terralith:blooming_valley | 19 | 3 | 64 | 1 | 64 |  |
| terralith:snowy_badlands | 3 | 2 | 3 | 1 | 3 |  |
| mangrove_swamp | 1 | 1 | 1 | 1 | 1 |  |

### Unova

| Biome | Tiles before | Patches before | Tiles after | Patches after | Largest area after | Flag |
|---|---|---|---|---|---|---|
| forest | 2529 | 30 | 2618 | 9 | 945 |  |
| birch_forest | 1233 | 16 | 1192 | 7 | 450 |  |
| old_growth_birch_forest | 1071 | 15 | 819 | 5 | 479 |  |
| meadow | 762 | 15 | 940 | 6 | 277 |  |
| terralith:valley_clearing | 758 | 8 | 702 | 6 | 264 |  |
| taiga | 665 | 9 | 767 | 6 | 322 |  |
| flower_forest | 662 | 13 | 469 | 5 | 137 |  |
| plains | 598 | 24 | 481 | 4 | 239 |  |
| old_growth_spruce_taiga | 438 | 3 | 372 | 1 | 372 |  |
| terralith:steppe | 431 | 4 | 354 | 3 | 206 |  |
| terralith:forested_highlands | 350 | 2 | 759 | 3 | 458 |  |
| terralith:birch_taiga | 292 | 7 | 250 | 1 | 250 |  |
| terralith:shrubland | 241 | 4 | 264 | 2 | 148 |  |
| terralith:lush_valley | 231 | 4 | 123 | 1 | 123 |  |
| old_growth_pine_taiga | 229 | 2 | 211 | 1 | 211 |  |
| desert | 209 | 2 | 267 | 1 | 267 |  |
| terralith:cold_shrubland | 170 | 5 | 147 | 2 | 144 |  |
| terralith:rocky_mountains | 164 | 2 | 174 | 2 | 91 |  |
| swamp | 152 | 1 | 161 | 2 | 159 |  |
| terralith:brushland | 102 | 5 | 64 | 1 | 64 |  |
| terralith:volcanic_peaks | 92 | 1 | 92 | 1 | 92 |  |
| dark_forest | 72 | 4 | 64 | 1 | 64 |  |
| terralith:lavender_forest | 67 | 2 | 64 | 1 | 64 |  |
| terralith:ancient_sands | 58 | 4 | 98 | 2 | 84 |  |
| wooded_badlands | 38 | 1 | 64 | 1 | 64 |  |
| dappled_forest | 38 | 1 | 64 | 1 | 64 |  |
| sunflower_plains | 34 | 4 | 64 | 1 | 64 |  |
| terralith:ice_marsh | 22 | 1 | 64 | 1 | 64 |  |
| terralith:desert_canyon | 15 | 2 | 15 | 2 | 10 |  |
| snowy_plains | 14 | 2 | 14 | 2 | 13 |  |
| terralith:arid_highlands | 13 | 2 | 13 | 1 | 13 |  |
| terralith:desert_oasis | 11 | 1 | 11 | 1 | 11 |  |
| eroded_badlands | 3 | 2 | 3 | 1 | 3 |  |
| terralith:sandstone_valley | 3 | 1 | 3 | 1 | 3 |  |


## Pictures

- Whole regions: `biome-smoothing/before-full-<region>.png` and `after-full-<region>.png`, for kanto_johto, hoenn, sinnoh and unova.
- Sinnoh close crops, `before-*` and `after-*`:
  - `smoothing-eterna-and-floaroma`
  - `smoothing-south-east-lowlands-and-great-marsh`
  - `smoothing-snow-line-south-of-snowpoint`
  - `smoothing-battle-zone`

Riverbank and marsh strips along rivers and lakes still need block-scale work in Java; one 80-block tile is too coarse.
