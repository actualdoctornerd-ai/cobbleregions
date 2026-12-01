# City style check

Automated check of the city templates built by `prototypes/skyscrapers/build_cities.py` from `prototypes/city-layouts/<city>.json`. Regenerate with `python build_cities.py`.

What is checked for every building (exterior blocks only, i.e. blocks with a face to the outside):
- **Palette:** each block is in the city's `style.palette` (main + accent, including their stairs and slabs) or a neutral fitting (glass, lights, doors, ladders, rails, fences, signs and banners, furniture, plants, soil, water, street and roof equipment). Blocks outside both are violations; the builder replaces them with the matching palette role (wall, trim, roof, glass, accent) and checks again.
- **Bright accents:** bright blocks (saturated concrete, wool, gold, glazed) are at most 10 % of the facade.
- **Heights:** the roof of an ordinary building is at or below the highest height the guide gives for ordinary buildings (landmark heights excluded). Taller buildings lose floors until they fit.
- **Specials:** Pokemon Centers and Marts use the pack's CCS templates, the game department stores use the mart variant, generic `lowrise` specials get a fitting kit design, every other landmark is a fenced, signed placeholder plot.

## Summary

| City | Size (x × y × z) | Buildings | Specials (placeholders) | Guide max | Tallest roof | Palette violations before → after | Max bright % | Result |
|---|---|---|---|---|---|---|---|---|
| Castelia | 308 × 80 × 294 | 26 | 17 (14) | 80 | 70 | 3076 → 0 | 2.1 | pass |
| Celadon | 314 × 51 × 304 | 27 | 8 (4) | 40 | 36 | 3322 → 0 | 0.8 | pass |
| Goldenrod | 306 × 70 × 300 | 28 | 14 (11) | 65 | 64 | 12434 → 0 | 8.1 | pass |
| Hearthome | 308 × 35 × 310 | 30 | 10 (4) | 28 | 24 | 10351 → 0 | 0.8 | pass |
| Jubilife | 306 × 80 × 308 | 46 | 7 (3) | 70 | 65 | 4188 → 0 | 0.2 | pass |
| Lilycove | 308 × 51 × 308 | 46 | 9 (5) | 35 | 32 | 4088 → 0 | 0.2 | pass |
| Mauville | 236 × 30 × 232 | 12 | 4 (2) | 30 | 24 | 1189 → 0 | 1.1 | pass |
| Nimbasa | 316 × 46 × 302 | 20 | 10 (6) | 40 | 36 | 8290 → 0 | 0.2 | pass |
| Opelucid | 304 × 42 × 304 | 66 | 5 (3) | 35 | 32 | 4778 → 0 | 1.5 | pass |
| Rustboro | 230 × 67 × 228 | 25 | 6 (3) | 55 | 50 | 2681 → 0 | 0.2 | pass |
| Saffron | 300 × 71 × 300 | 31 | 8 (6) | 70 | 65 | 13882 → 0 | 8.0 | pass |
| Slateport | 316 × 22 × 220 | 22 | 11 (8) | 18 | 12 | 867 → 0 | 6.7 | pass |
| Veilstone | 314 × 45 × 302 | 33 | 9 (6) | 20 | 16 | 1045 → 0 | 1.6 | pass |

## Density (dense pass)

Land = everything but streets and water. "Built" = kit buildings, built specials, parks and plazas; every other land cell is a designed pocket (paved courtyard or pocket park), so no land is bare.

| City | Size before → after | Buildings before → after | Built share of land before → after | Placeholders | Pocket parks |
|---|---|---|---|---|---|
| Castelia | 320 × 320 → 308 × 294 | 13 → 26 | 18.4 % → 43.9 % | 14 | 8 |
| Celadon | 320 × 320 → 314 × 304 | 6 → 27 | 52.2 % → 71.3 % | 4 | 6 |
| Goldenrod | 320 × 320 → 306 × 300 | 11 → 28 | 32.1 % → 60.1 % | 11 | 7 |
| Hearthome | 320 × 320 → 308 × 310 | 10 → 30 | 23.7 % → 61.7 % | 4 | 4 |
| Jubilife | 320 × 320 → 306 × 308 | 17 → 46 | 29.5 % → 59.3 % | 3 | 8 |
| Lilycove | 320 × 320 → 308 × 308 | 14 → 46 | 26.7 % → 58.9 % | 5 | 4 |
| Mauville | 240 × 240 → 236 × 232 | 9 → 12 | 30.4 % → 51.3 % | 2 | 6 |
| Nimbasa | 320 × 320 → 316 × 302 | 8 → 20 | 30.7 % → 74.3 % | 6 | 5 |
| Opelucid | 320 × 320 → 304 × 304 | 33 → 66 | 31.8 % → 58.8 % | 3 | 4 |
| Rustboro | 240 × 240 → 230 × 228 | 3 → 25 | 18.5 % → 60.3 % | 3 | 6 |
| Saffron | 320 × 320 → 300 × 300 | 20 → 31 | 41.0 % → 53.5 % | 6 | 9 |
| Slateport | 320 × 240 → 316 × 220 | 6 → 22 | 18.9 % → 58.9 % | 8 | 3 |
| Veilstone | 320 × 320 → 314 × 302 | 13 → 33 | 15.5 % → 50.1 % | 6 | 2 |

## Castelia

Guide heights: ordinary buildings up to 80; landmarks: Battle Company and Game Freak 80.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 103 → 0 | 0.6 |
| b002 | small_office | 5 | 20 | 29 → 0 | 0.0 |
| b003 | office | 14 | 70 | 196 → 0 | 1.9 |
| b004 | apartments | 16 | 64 | 445 → 0 | 0.1 |
| b005 | office | 14 | 70 | 192 → 0 | 1.7 |
| b006 | office | 13 | 65 | 208 → 0 | 1.5 |
| b007 | shopflat | 3 | 12 | 25 → 0 | 0.6 |
| b008 | small_office | 5 | 20 | 44 → 0 | 0.0 |
| b009 | apartments | 16 | 64 | 373 → 0 | 0.1 |
| b010 | small_office | 5 | 20 | 28 → 0 | 0.0 |
| b011 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b012 | small_office | 5 | 20 | 45 → 0 | 0.0 |
| b013 | hotel | 9 | 36 | 62 → 0 | 0.2 |
| b014 | shopflat | 2 | 8 | 18 → 0 | 0.7 |
| b015 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b016 | office | 9 | 45 | 128 → 0 | 1.2 |
| b017 | shopflat | 3 | 12 | 18 → 0 | 0.5 |
| b018 | apartments | 16 | 64 | 262 → 0 | 0.1 |
| b019 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b020 | apartments | 14 | 56 | 326 → 0 | 0.1 |
| b021 | small_office | 5 | 20 | 67 → 0 | 0.7 |
| b022 | shopflat | 2 | 8 | 22 → 0 | 0.7 |
| b023 | townhouses | 2 | 8 | 48 → 0 | 0.0 |
| b024 | office | 11 | 55 | 112 → 0 | 0.3 |
| b025 | office | 11 | 55 | 200 → 0 | 2.1 |
| b026 | hotel | 9 | 36 | 64 → 0 | 0.6 |

Specials:

- S1 Central Plaza (custom): placeholder: park: rose+fountain_wall
- S2 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S3 Game Freak HQ (custom): placeholder: fountain
- S4 Studio Castelia (lowrise): kit:cafe (3 floors)
- S5 Casteliacone stand (custom): placeholder: meadow
- S6 Battle Company (custom): placeholder: playground
- S7 Cafe Sonata (lowrise): kit:cafe (1 floors)
- S8 Medal Office (custom): placeholder: meadow
- S9 Castelia Gym (custom): placeholder: fountain
- S10 Passerby Analytics HQ (custom): placeholder: court
- S11 Thumb Pier (custom): placeholder: boardwalk
- S12 Cruise Dock (custom): placeholder: boardwalk
- S13 Royal Unova (custom): placeholder: lawn
- S14 Prime Pier (custom): placeholder: boardwalk
- S15 Unity Pier (custom): placeholder: boardwalk
- S16 Liberty Pier (custom): placeholder: boardwalk
- S17 Skyarrow Bridge gate (custom): placeholder: boardwalk

Fixes applied:

- b001 shopflat: palette conformance orange_wool->yellow_concrete, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->polished_andesite
- b002 small_office: palette conformance black_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b003 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, white_concrete->light_gray_concrete
- b004 apartments: palette conformance bricks->light_gray_concrete, brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b005 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite
- b006 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite
- b007 shopflat: palette conformance red_wool->yellow_concrete, white_wool->polished_andesite
- b008 small_office: palette conformance black_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b009 apartments: palette conformance blue_wool->yellow_concrete, bricks->light_gray_concrete, smooth_quartz_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b010 small_office: palette conformance white_concrete->light_gray_concrete
- b011 townhouses: palette conformance bricks->light_gray_concrete
- b012 small_office: palette conformance black_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b013 hotel: palette conformance orange_wool->yellow_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b014 shopflat: palette conformance orange_wool->yellow_concrete, white_wool->polished_andesite
- b015 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->polished_andesite_slab
- b016 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite
- b017 shopflat: palette conformance white_wool->polished_andesite, yellow_wool->yellow_concrete
- b018 apartments: palette conformance bricks->light_gray_concrete, brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b019 townhouses: palette conformance bricks->light_gray_concrete
- b020 apartments: palette conformance bricks->light_gray_concrete, brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b021 small_office: palette conformance white_concrete->light_gray_concrete
- b022 shopflat: palette conformance orange_wool->yellow_concrete, white_wool->polished_andesite
- b023 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->polished_andesite_slab
- b024 office: palette conformance quartz_pillar->polished_andesite, white_concrete->light_gray_concrete
- b025 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, white_concrete->light_gray_concrete
- b026 hotel: palette conformance red_wool->yellow_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite

## Celadon

Guide heights: ordinary buildings up to 40; landmarks: Department Store 56.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 20 → 0 | 0.6 |
| b002 | shopflat | 2 | 8 | 18 → 0 | 0.8 |
| b003 | apartments | 5 | 20 | 224 → 0 | 0.3 |
| b004 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b005 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b006 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b007 | shopflat | 3 | 12 | 18 → 0 | 0.6 |
| b008 | apartments | 6 | 24 | 231 → 0 | 0.3 |
| b009 | apartments | 9 | 36 | 219 → 0 | 0.1 |
| b010 | small_office | 5 | 20 | 192 → 0 | 0.0 |
| b011 | apartments | 7 | 28 | 242 → 0 | 0.2 |
| b012 | office | 7 | 35 | 194 → 0 | 0.4 |
| b013 | apartments | 9 | 36 | 234 → 0 | 0.2 |
| b014 | shopflat | 3 | 12 | 19 → 0 | 0.6 |
| b015 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b016 | small_office | 5 | 20 | 184 → 0 | 0.0 |
| b017 | apartments | 7 | 28 | 129 → 0 | 0.2 |
| b018 | apartments | 8 | 32 | 136 → 0 | 0.2 |
| b019 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b020 | shopflat | 3 | 12 | 18 → 0 | 0.6 |
| b021 | apartments | 8 | 32 | 251 → 0 | 0.2 |
| b022 | small_office | 5 | 20 | 144 → 0 | 0.0 |
| b023 | shopflat | 3 | 12 | 22 → 0 | 0.6 |
| b024 | small_office | 5 | 20 | 152 → 0 | 0.0 |
| b025 | small_office | 5 | 20 | 273 → 0 | 0.6 |
| b026 | small_office | 5 | 20 | 217 → 0 | 0.8 |
| b027 | shopflat | 3 | 12 | 100 → 0 | 0.6 |

Specials:

- S1 Celadon Department Store (custom): dept_mart (7 floors, 10 merchants)
- S2 Celadon Condominiums (custom): placeholder: park: fountain_tiered
- S3 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S4 Game Corner (custom): placeholder: meadow
- S5 Prize Exchange (lowrise): placeholder: fountain
- S6 Celadon Gym (cobbleverse:erika): placeholder: lawn (gym base)
- S7 Celadon Hotel (lowrise): kit:hotel (6 floors)
- S8 Restaurant (lowrise): kit:cafe (2 floors)

Fixes applied:

- b001 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b002 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b003 apartments: palette conformance blue_wool->magenta_concrete, bricks->light_gray_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b004 townhouses: palette conformance bricks->light_gray_concrete
- b005 townhouses: palette conformance bricks->light_gray_concrete
- b006 townhouses: palette conformance bricks->light_gray_concrete
- b007 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b008 apartments: palette conformance blue_wool->magenta_concrete, bricks->light_gray_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b009 apartments: palette conformance bricks->light_gray_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b010 small_office: palette conformance gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b011 apartments: palette conformance blue_wool->magenta_concrete, bricks->light_gray_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b012 office: palette conformance gray_concrete->light_gray_concrete, polished_andesite->light_gray_concrete, quartz_pillar->smooth_quartz, white_concrete->light_gray_concrete, yellow_concrete->magenta_concrete
- b013 apartments: palette conformance bricks->light_gray_concrete, brown_wool->magenta_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b014 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b015 townhouses: palette conformance bricks->light_gray_concrete
- b016 small_office: palette conformance gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b017 apartments: palette conformance bricks->light_gray_concrete, brown_wool->magenta_concrete, polished_andesite->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b018 apartments: palette conformance blue_wool->magenta_concrete, bricks->light_gray_concrete, polished_andesite->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b019 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->oxidized_cut_copper_slab
- b020 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b021 apartments: palette conformance blue_wool->magenta_concrete, bricks->light_gray_concrete, brown_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b022 small_office: palette conformance black_concrete->light_gray_concrete, gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b023 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b024 small_office: palette conformance black_concrete->light_gray_concrete, gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete
- b025 small_office: palette conformance gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete, yellow_concrete->magenta_concrete
- b026 small_office: palette conformance gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete, yellow_concrete->magenta_concrete
- b027 shopflat: palette conformance magenta_wool->magenta_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_wool->smooth_quartz

## Goldenrod

Guide heights: ordinary buildings up to 65; landmarks: Radio Tower 60, Department Store 56.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | office | 12 | 60 | 393 → 0 | 2.0 |
| b002 | office | 10 | 50 | 460 → 0 | 2.1 |
| b003 | small_office | 5 | 20 | 498 → 0 | 0.7 |
| b004 | apartments | 6 | 24 | 479 → 0 | 0.2 |
| b005 | apartments | 11 | 44 | 854 → 0 | 0.2 |
| b006 | small_office | 5 | 20 | 490 → 0 | 0.0 |
| b007 | galactic | 8 | 48 | 232 → 0 | 8.1 |
| b008 | apartments | 11 | 44 | 704 → 0 | 0.2 |
| b009 | civic | 3 | 15 | 337 → 0 | 0.0 |
| b010 | apartments | 6 | 24 | 816 → 0 | 0.3 |
| b011 | townhouses | 3 | 12 | 63 → 0 | 0.0 |
| b012 | townhouses | 3 | 12 | 25 → 0 | 0.0 |
| b013 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b014 | apartments | 14 | 56 | 736 → 0 | 0.1 |
| b015 | office | 8 | 40 | 339 → 0 | 1.4 |
| b016 | small_office | 5 | 20 | 393 → 0 | 0.0 |
| b017 | apartments | 10 | 40 | 930 → 0 | 0.2 |
| b018 | office | 12 | 60 | 247 → 0 | 0.0 |
| b019 | office | 9 | 45 | 295 → 0 | 1.2 |
| b020 | office | 12 | 60 | 481 → 0 | 1.8 |
| b021 | apartments | 16 | 64 | 743 → 0 | 0.1 |
| b022 | townhouses | 3 | 12 | 53 → 0 | 0.0 |
| b023 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b024 | shopflat | 3 | 12 | 242 → 0 | 0.6 |
| b025 | apartments | 11 | 44 | 652 → 0 | 0.1 |
| b026 | office | 12 | 60 | 491 → 0 | 1.8 |
| b027 | apartments | 7 | 28 | 480 → 0 | 0.2 |
| b028 | apartments | 6 | 24 | 933 → 0 | 0.3 |

Specials:

- S1 Radio Tower (cobbleverse:rocket_radio_tower): placeholder: playground
- S2 Global Terminal (custom): placeholder: court
- S3 Magnet Train Station (custom): placeholder: fountain
- S4 Magnet Train viaduct (custom): placeholder: boardwalk
- S5 Goldenrod Gym (cobbleverse:chiara): placeholder: lawn (gym base)
- S6 Flower Shop (lowrise): placeholder: fountain
- S7 Name Rater (lowrise): placeholder: pond
- S8 Game Corner (custom): placeholder: pond
- S9 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S10 Department Store (custom): dept_mart (7 floors, 10 merchants)
- S11 Bike Shop (lowrise): kit:cafe (3 floors)
- S12 Bill's family house (lowrise): placeholder: fountain
- S13 Underground entrance (north) (custom): placeholder: meadow
- S14 Underground entrance (south) (custom): placeholder: meadow

Fixes applied:

- b001 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b002 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b003 small_office: palette conformance gray_concrete->light_gray_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b004 apartments: palette conformance green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b005 apartments: palette conformance blue_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b006 small_office: palette conformance black_concrete->light_gray_concrete, gray_concrete->light_gray_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b007 galactic: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b008 apartments: palette conformance brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b009 civic: palette conformance smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b010 apartments: palette conformance blue_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b011 townhouses: palette conformance deepslate_tile_slab->polished_deepslate_slab, smooth_stone->polished_andesite
- b012 townhouses: palette conformance smooth_stone->polished_andesite
- b013 townhouses: palette conformance smooth_stone->polished_andesite
- b014 apartments: palette conformance green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b015 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b016 small_office: palette conformance gray_concrete->light_gray_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b017 apartments: palette conformance brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b018 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b019 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b020 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b021 apartments: palette conformance blue_wool->yellow_concrete, brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b022 townhouses: palette conformance deepslate_tile_slab->polished_deepslate_slab, smooth_stone->polished_andesite
- b023 townhouses: palette conformance smooth_stone->polished_andesite
- b024 shopflat: palette conformance smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_wool->polished_andesite, yellow_wool->yellow_concrete
- b025 apartments: palette conformance blue_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b026 office: palette conformance cyan_terracotta->yellow_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b027 apartments: palette conformance brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b028 apartments: palette conformance blue_wool->yellow_concrete, brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite

## Hearthome

Guide heights: ordinary buildings up to 28; landmarks: Contest Hall 30.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 250 → 0 | 0.6 |
| b002 | apartments | 6 | 24 | 566 → 0 | 0.1 |
| b003 | shopflat | 3 | 12 | 291 → 0 | 0.6 |
| b004 | apartments | 3 | 12 | 399 → 0 | 0.0 |
| b005 | apartments | 6 | 24 | 720 → 0 | 0.0 |
| b006 | shopflat | 2 | 8 | 238 → 0 | 0.8 |
| b007 | townhouses | 3 | 12 | 32 → 0 | 0.0 |
| b008 | apartments | 6 | 24 | 778 → 0 | 0.1 |
| b009 | apartments | 5 | 20 | 753 → 0 | 0.0 |
| b010 | townhouses | 2 | 8 | 27 → 0 | 0.0 |
| b011 | shopflat | 2 | 8 | 265 → 0 | 0.8 |
| b012 | townhouses | 2 | 8 | 25 → 0 | 0.0 |
| b013 | shopflat | 3 | 12 | 431 → 0 | 0.5 |
| b014 | shopflat | 3 | 12 | 351 → 0 | 0.6 |
| b015 | townhouses | 2 | 8 | 34 → 0 | 0.0 |
| b016 | hotel | 5 | 20 | 341 → 0 | 0.2 |
| b017 | small_office | 3 | 12 | 374 → 0 | 0.0 |
| b018 | shopflat | 2 | 8 | 209 → 0 | 0.7 |
| b019 | townhouses | 2 | 8 | 32 → 0 | 0.0 |
| b020 | townhouses | 3 | 12 | 33 → 0 | 0.0 |
| b021 | apartments | 5 | 20 | 489 → 0 | 0.0 |
| b022 | townhouses | 3 | 12 | 35 → 0 | 0.0 |
| b023 | shopflat | 2 | 8 | 229 → 0 | 0.8 |
| b024 | apartments | 5 | 20 | 724 → 0 | 0.0 |
| b025 | hotel | 5 | 20 | 341 → 0 | 0.2 |
| b026 | shopflat | 3 | 12 | 442 → 0 | 0.6 |
| b027 | shopflat | 3 | 12 | 419 → 0 | 0.5 |
| b028 | apartments | 5 | 20 | 707 → 0 | 0.0 |
| b029 | shopflat | 3 | 12 | 281 → 0 | 0.6 |
| b030 | small_office | 3 | 12 | 535 → 0 | 0.0 |

Specials:

- S1 Amity Square (custom): designed park
- S2 Super Contest Hall (custom): placeholder: park: rose
- S3 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S4 Bebe's house (lowrise): placeholder: pond
- S5 Hearthome Gym (cobbleverse:fannie): placeholder: lawn (gym base)
- S6 Foreign Building (custom): placeholder: pond
- S7 Poke Mart (cobbleregions:pokemart): ccs:pokemart
- S8 Poffin House (lowrise): kit:cafe (2 floors)
- S9 Pokemon Fan Club (lowrise): kit:cafe (2 floors)
- S10 Pokemon Hotel (lowrise): kit:hotel (6 floors)

Fixes applied:

- b001 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b002 apartments: palette conformance green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_concrete->bricks, white_wool->spruce_planks
- b003 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b004 apartments: palette conformance blue_wool->light_gray_concrete, green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b005 apartments: palette conformance blue_wool->light_gray_concrete, brown_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b006 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b007 townhouses: palette conformance smooth_stone->spruce_planks
- b008 apartments: palette conformance brown_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_concrete->bricks, white_wool->spruce_planks
- b009 apartments: palette conformance blue_wool->light_gray_concrete, brown_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b010 townhouses: palette conformance smooth_stone->spruce_planks
- b011 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b012 townhouses: palette conformance smooth_stone->spruce_planks
- b013 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_wool->spruce_planks
- b014 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b015 townhouses: palette conformance smooth_stone->spruce_planks
- b016 hotel: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b017 small_office: palette conformance black_concrete->bricks, gray_concrete->bricks, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks
- b018 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b019 townhouses: palette conformance smooth_stone->spruce_planks
- b020 townhouses: palette conformance smooth_stone->spruce_planks
- b021 apartments: palette conformance blue_wool->light_gray_concrete, green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b022 townhouses: palette conformance smooth_stone->spruce_planks
- b023 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b024 apartments: palette conformance brown_wool->light_gray_concrete, green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b025 hotel: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b026 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b027 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b028 apartments: palette conformance brown_wool->light_gray_concrete, green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_concrete->bricks, white_wool->spruce_planks
- b029 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b030 small_office: palette conformance black_concrete->bricks, gray_concrete->bricks, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks

## Jubilife

Guide heights: ordinary buildings up to 70; landmarks: GTS 78, TV 40.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | apartments | 16 | 64 | 58 → 0 | 0.1 |
| b002 | office | 11 | 55 | 72 → 0 | 0.0 |
| b003 | hotel | 9 | 36 | 17 → 0 | 0.0 |
| b004 | office | 8 | 40 | 80 → 0 | 0.0 |
| b005 | apartments | 11 | 44 | 135 → 0 | 0.1 |
| b006 | apartments | 14 | 56 | 57 → 0 | 0.1 |
| b007 | office | 13 | 65 | 99 → 0 | 0.0 |
| b008 | apartments | 15 | 60 | 51 → 0 | 0.1 |
| b009 | hotel | 9 | 36 | 17 → 0 | 0.0 |
| b010 | office | 8 | 40 | 72 → 0 | 0.0 |
| b011 | office | 13 | 65 | 82 → 0 | 0.0 |
| b012 | apartments | 12 | 48 | 147 → 0 | 0.1 |
| b013 | office | 11 | 55 | 64 → 0 | 0.0 |
| b014 | apartments | 16 | 64 | 141 → 0 | 0.1 |
| b015 | apartments | 14 | 56 | 56 → 0 | 0.1 |
| b016 | office | 9 | 45 | 99 → 0 | 0.0 |
| b017 | hotel | 9 | 36 | 69 → 0 | 0.1 |
| b018 | apartments | 16 | 64 | 144 → 0 | 0.0 |
| b019 | apartments | 14 | 56 | 135 → 0 | 0.1 |
| b020 | apartments | 12 | 48 | 145 → 0 | 0.1 |
| b021 | office | 10 | 50 | 81 → 0 | 0.0 |
| b022 | office | 13 | 65 | 72 → 0 | 0.0 |
| b023 | office | 13 | 65 | 72 → 0 | 0.0 |
| b024 | apartments | 16 | 64 | 148 → 0 | 0.0 |
| b025 | apartments | 14 | 56 | 54 → 0 | 0.0 |
| b026 | hotel | 9 | 36 | 17 → 0 | 0.0 |
| b027 | office | 13 | 65 | 72 → 0 | 0.0 |
| b028 | office | 8 | 40 | 88 → 0 | 0.0 |
| b029 | office | 8 | 40 | 99 → 0 | 0.0 |
| b030 | galactic | 9 | 54 | 405 → 0 | 0.0 |
| b031 | office | 13 | 65 | 64 → 0 | 0.0 |
| b032 | office | 13 | 65 | 99 → 0 | 0.0 |
| b033 | office | 10 | 50 | 80 → 0 | 0.0 |
| b034 | office | 8 | 40 | 72 → 0 | 0.0 |
| b035 | office | 10 | 50 | 74 → 0 | 0.0 |
| b036 | office | 12 | 60 | 89 → 0 | 0.0 |
| b037 | office | 13 | 65 | 74 → 0 | 0.0 |
| b038 | office | 11 | 55 | 107 → 0 | 0.0 |
| b039 | apartments | 14 | 56 | 50 → 0 | 0.1 |
| b040 | office | 13 | 65 | 74 → 0 | 0.0 |
| b041 | office | 12 | 60 | 99 → 0 | 0.0 |
| b042 | office | 8 | 40 | 90 → 0 | 0.0 |
| b043 | hotel | 9 | 36 | 69 → 0 | 0.2 |
| b044 | apartments | 13 | 52 | 135 → 0 | 0.1 |
| b045 | office | 13 | 65 | 90 → 0 | 0.0 |
| b046 | office | 13 | 65 | 74 → 0 | 0.0 |

Specials:

- S1 Jubilife TV (custom): placeholder: park: playground
- S2 Poketch Company (custom): placeholder: playground
- S3 Jubilife Condominiums (lowrise): kit:apartments (14 floors)
- S4 Poke Mart (cobbleregions:pokemart): ccs:pokemart
- S5 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S6 Trainers' School (lowrise): kit:civic (3 floors)
- S7 Global Trade Station (custom): placeholder: playground

Fixes applied:

- b001 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, white_wool->white_concrete
- b002 office: palette conformance quartz_pillar->white_concrete
- b003 hotel: palette conformance yellow_concrete->orange_terracotta
- b004 office: palette conformance quartz_pillar->white_concrete
- b005 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b006 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, white_wool->white_concrete
- b007 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b008 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, white_wool->white_concrete
- b009 hotel: palette conformance yellow_concrete->orange_terracotta
- b010 office: palette conformance quartz_pillar->white_concrete
- b011 office: palette conformance quartz_pillar->white_concrete
- b012 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b013 office: palette conformance quartz_pillar->white_concrete
- b014 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b015 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, white_wool->white_concrete
- b016 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b017 hotel: palette conformance orange_wool->orange_terracotta, white_wool->white_concrete
- b018 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b019 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b020 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b021 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b022 office: palette conformance quartz_pillar->white_concrete
- b023 office: palette conformance quartz_pillar->white_concrete
- b024 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b025 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, brown_wool->orange_terracotta, white_wool->white_concrete
- b026 hotel: palette conformance yellow_concrete->orange_terracotta
- b027 office: palette conformance quartz_pillar->white_concrete
- b028 office: palette conformance quartz_pillar->white_concrete
- b029 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b030 galactic: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b031 office: palette conformance quartz_pillar->white_concrete
- b032 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b033 office: palette conformance quartz_pillar->white_concrete
- b034 office: palette conformance quartz_pillar->white_concrete
- b035 office: palette conformance quartz_pillar->white_concrete
- b036 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b037 office: palette conformance quartz_pillar->white_concrete
- b038 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b039 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, white_wool->white_concrete
- b040 office: palette conformance quartz_pillar->white_concrete
- b041 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b042 office: palette conformance quartz_pillar->white_concrete
- b043 hotel: palette conformance orange_wool->orange_terracotta, white_wool->white_concrete
- b044 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b045 office: palette conformance quartz_pillar->white_concrete
- b046 office: palette conformance quartz_pillar->white_concrete

## Lilycove

Guide heights: ordinary buildings up to 35; landmarks: Department Store 56, Museum 20, Contest Hall 24.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | townhouses | 2 | 8 | 36 → 0 | 0.0 |
| b002 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b003 | apartments | 7 | 28 | 152 → 0 | 0.1 |
| b004 | apartments | 7 | 28 | 140 → 0 | 0.0 |
| b005 | shopflat | 3 | 12 | 25 → 0 | 0.0 |
| b006 | apartments | 7 | 28 | 234 → 0 | 0.0 |
| b007 | townhouses | 3 | 12 | 15 → 0 | 0.0 |
| b008 | shopflat | 2 | 8 | 105 → 0 | 0.0 |
| b009 | apartments | 6 | 24 | 169 → 0 | 0.1 |
| b010 | apartments | 8 | 32 | 142 → 0 | 0.1 |
| b011 | hotel | 7 | 28 | 76 → 0 | 0.2 |
| b012 | shopflat | 3 | 12 | 106 → 0 | 0.0 |
| b013 | shopflat | 2 | 8 | 23 → 0 | 0.0 |
| b014 | apartments | 8 | 32 | 216 → 0 | 0.0 |
| b015 | apartments | 8 | 32 | 154 → 0 | 0.1 |
| b016 | hotel | 8 | 32 | 82 → 0 | 0.1 |
| b017 | hotel | 6 | 24 | 12 → 0 | 0.0 |
| b018 | shopflat | 2 | 8 | 100 → 0 | 0.0 |
| b019 | apartments | 5 | 20 | 141 → 0 | 0.2 |
| b020 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b021 | cafe | 3 | 12 | 53 → 0 | 0.1 |
| b022 | shopflat | 2 | 8 | 105 → 0 | 0.0 |
| b023 | shopflat | 2 | 8 | 18 → 0 | 0.0 |
| b024 | apartments | 6 | 24 | 251 → 0 | 0.0 |
| b025 | small_office | 3 | 12 | 209 → 0 | 0.0 |
| b026 | small_office | 4 | 16 | 144 → 0 | 0.0 |
| b027 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b028 | shopflat | 2 | 8 | 19 → 0 | 0.0 |
| b029 | shopflat | 3 | 12 | 100 → 0 | 0.0 |
| b030 | apartments | 6 | 24 | 144 → 0 | 0.0 |
| b031 | apartments | 8 | 32 | 221 → 0 | 0.1 |
| b032 | apartments | 5 | 20 | 216 → 0 | 0.0 |
| b033 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b034 | townhouses | 3 | 12 | 43 → 0 | 0.0 |
| b035 | apartments | 6 | 24 | 135 → 0 | 0.2 |
| b036 | apartments | 6 | 24 | 127 → 0 | 0.0 |
| b037 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b038 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b039 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b040 | townhouses | 3 | 12 | 44 → 0 | 0.0 |
| b041 | townhouses | 2 | 8 | 35 → 0 | 0.0 |
| b042 | townhouses | 2 | 8 | 35 → 0 | 0.0 |
| b043 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b044 | townhouses | 3 | 12 | 45 → 0 | 0.0 |
| b045 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b046 | townhouses | 2 | 8 | 45 → 0 | 0.0 |

Specials:

- S1 Lilycove Museum (custom): placeholder: meadow
- S2 Lilycove Department Store (custom): dept_mart (7 floors, 10 merchants)
- S3 Move Deleter's house (lowrise): placeholder: fountain
- S4 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S5 Trainer Fan Club (lowrise): kit:cafe (1 floors)
- S6 Contest Hall (custom): placeholder: lawn
- S7 Cove Lily Motel (lowrise): kit:hotel (7 floors)
- S8 Harbour terminal (custom): placeholder: fountain
- S9 Ferry pier (custom): placeholder: boardwalk

Fixes applied:

- b001 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b002 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b003 apartments: palette conformance bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b004 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b005 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b006 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b007 townhouses: palette conformance bricks->calcite
- b008 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b009 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b010 apartments: palette conformance bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b011 hotel: palette conformance orange_wool->orange_terracotta, white_concrete->calcite, white_wool->smooth_quartz
- b012 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b013 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b014 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, brown_wool->orange_terracotta, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b015 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b016 hotel: palette conformance orange_wool->orange_terracotta, white_concrete->calcite, white_wool->smooth_quartz
- b017 hotel: palette conformance white_concrete->calcite
- b018 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b019 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b020 townhouses: palette conformance bricks->calcite
- b021 cafe: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b022 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b023 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b024 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, green_wool->orange_terracotta, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b025 small_office: palette conformance black_concrete->calcite, gray_concrete->calcite, white_concrete->calcite, yellow_concrete->orange_terracotta
- b026 small_office: palette conformance black_concrete->calcite, gray_concrete->calcite, white_concrete->calcite
- b027 townhouses: palette conformance bricks->calcite
- b028 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b029 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b030 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b031 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b032 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, green_wool->orange_terracotta, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b033 townhouses: palette conformance bricks->calcite
- b034 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b035 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b036 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b037 townhouses: palette conformance bricks->calcite
- b038 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b039 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b040 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b041 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b042 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b043 townhouses: palette conformance bricks->calcite
- b044 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b045 townhouses: palette conformance bricks->calcite
- b046 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab

## Mauville

Guide heights: ordinary buildings up to 30; landmarks: Complex 30, Gym 20.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 73 → 0 | 0.6 |
| b002 | shopflat | 2 | 8 | 85 → 0 | 0.8 |
| b003 | shopflat | 3 | 12 | 157 → 0 | 0.5 |
| b004 | shopflat | 3 | 12 | 77 → 0 | 0.5 |
| b005 | townhouses | 3 | 12 | 73 → 0 | 0.0 |
| b006 | hotel | 6 | 24 | 139 → 0 | 0.6 |
| b007 | hotel | 6 | 24 | 159 → 0 | 0.7 |
| b008 | townhouses | 2 | 8 | 100 → 0 | 0.0 |
| b009 | cafe | 3 | 12 | 100 → 0 | 1.1 |
| b010 | townhouses | 2 | 8 | 76 → 0 | 0.0 |
| b011 | townhouses | 3 | 12 | 66 → 0 | 0.0 |
| b012 | hotel | 6 | 24 | 84 → 0 | 0.3 |

Specials:

- S1 Mauville City complex (custom): placeholder: park: maze_small+dogrun
- S2 Mauville Gym (cobbleverse:walter): placeholder: lawn (gym base)
- S3 Pokemon Center (in complex) (cobbleregions:pokecenter): ccs:pokecenter
- S4 Poke Mart (in complex) (cobbleregions:pokemart): ccs:pokemart

Fixes applied:

- b001 shopflat: palette conformance polished_andesite->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b002 shopflat: palette conformance polished_andesite->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b003 shopflat: palette conformance polished_andesite->smooth_quartz, spruce_planks->smooth_quartz, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b004 shopflat: palette conformance polished_andesite->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b005 townhouses: palette conformance deepslate_tile_slab->smooth_quartz_slab, polished_andesite->smooth_quartz
- b006 hotel: palette conformance polished_andesite->smooth_quartz, white_concrete->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b007 hotel: palette conformance polished_andesite->smooth_quartz, white_concrete->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b008 townhouses: palette conformance deepslate_tile_slab->smooth_quartz_slab, polished_andesite->smooth_quartz
- b009 cafe: palette conformance polished_andesite->smooth_quartz, white_wool->cut_copper, yellow_wool->yellow_concrete
- b010 townhouses: palette conformance deepslate_tile_slab->smooth_quartz_slab, polished_andesite->smooth_quartz
- b011 townhouses: palette conformance polished_andesite->smooth_quartz
- b012 hotel: palette conformance polished_andesite->smooth_quartz, white_concrete->smooth_quartz

## Nimbasa

Guide heights: ordinary buildings up to 40; landmarks: Ferris wheel 48, Musical Theater 36.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | apartments | 5 | 20 | 619 → 0 | 0.1 |
| b002 | townhouses | 3 | 12 | 31 → 0 | 0.0 |
| b003 | apartments | 7 | 28 | 537 → 0 | 0.1 |
| b004 | apartments | 9 | 36 | 673 → 0 | 0.1 |
| b005 | apartments | 8 | 32 | 818 → 0 | 0.0 |
| b006 | civic | 3 | 15 | 343 → 0 | 0.0 |
| b007 | townhouses | 3 | 12 | 53 → 0 | 0.0 |
| b008 | townhouses | 3 | 12 | 65 → 0 | 0.0 |
| b009 | townhouses | 3 | 12 | 63 → 0 | 0.0 |
| b010 | shopflat | 3 | 12 | 372 → 0 | 0.0 |
| b011 | apartments | 5 | 20 | 680 → 0 | 0.1 |
| b012 | apartments | 9 | 36 | 818 → 0 | 0.1 |
| b013 | small_office | 5 | 20 | 476 → 0 | 0.0 |
| b014 | shopflat | 3 | 12 | 262 → 0 | 0.0 |
| b015 | cafe | 2 | 8 | 444 → 0 | 0.2 |
| b016 | shopflat | 3 | 12 | 340 → 0 | 0.0 |
| b017 | apartments | 6 | 24 | 538 → 0 | 0.1 |
| b018 | shopflat | 3 | 12 | 317 → 0 | 0.0 |
| b019 | cafe | 3 | 12 | 418 → 0 | 0.2 |
| b020 | civic | 3 | 15 | 423 → 0 | 0.0 |

Specials:

- S1 Big Stadium (custom): placeholder: park: amphitheatre
- S2 Small Court (custom): placeholder: park: playground
- S3 Musical Theater (custom): placeholder: park: pond
- S4 Gear Station (custom): placeholder: park: formal
- S5 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S6 Battle Institute (lowrise): kit:civic (3 floors)
- S7 Nimbasa Gym (custom): placeholder: court
- S8 Ferris Wheel (custom): placeholder: court
- S9 Coaster loop (custom): designed park
- S10 Amusement park (custom): designed park

Fixes applied:

- b001 apartments: palette conformance brown_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b002 townhouses: palette conformance smooth_stone->cut_sandstone
- b003 apartments: palette conformance brown_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b004 apartments: palette conformance brown_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b005 apartments: palette conformance brown_wool->smooth_sandstone, green_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b006 civic: palette conformance smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab
- b007 townhouses: palette conformance deepslate_tile_slab->smooth_sandstone_slab, smooth_stone->cut_sandstone
- b008 townhouses: palette conformance deepslate_tile_slab->smooth_sandstone_slab, smooth_stone->cut_sandstone
- b009 townhouses: palette conformance deepslate_tile_slab->smooth_sandstone_slab, smooth_stone->cut_sandstone
- b010 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b011 apartments: palette conformance brown_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b012 apartments: palette conformance green_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b013 small_office: palette conformance gray_concrete->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone
- b014 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b015 cafe: palette conformance polished_diorite->cut_sandstone, red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b016 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b017 apartments: palette conformance blue_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b018 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b019 cafe: palette conformance polished_diorite->cut_sandstone, red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b020 civic: palette conformance smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab

## Opelucid

Guide heights: ordinary buildings up to 35; landmarks: Gym 30.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b002 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b003 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b004 | townhouses | 3 | 12 | 15 → 0 | 0.0 |
| b005 | small_office | 5 | 20 | 131 → 0 | 0.0 |
| b006 | apartments | 5 | 20 | 76 → 0 | 0.3 |
| b007 | apartments | 7 | 28 | 51 → 0 | 0.2 |
| b008 | apartments | 8 | 32 | 53 → 0 | 0.2 |
| b009 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b010 | shopflat | 3 | 12 | 18 → 0 | 0.6 |
| b011 | small_office | 5 | 20 | 123 → 0 | 0.0 |
| b012 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b013 | shopflat | 3 | 12 | 19 → 0 | 0.5 |
| b014 | small_office | 5 | 20 | 157 → 0 | 0.0 |
| b015 | small_office | 5 | 20 | 165 → 0 | 0.0 |
| b016 | small_office | 5 | 20 | 140 → 0 | 0.0 |
| b017 | shopflat | 2 | 8 | 23 → 0 | 0.8 |
| b018 | small_office | 5 | 20 | 157 → 0 | 0.0 |
| b019 | apartments | 8 | 32 | 63 → 0 | 0.2 |
| b020 | small_office | 5 | 20 | 148 → 0 | 0.0 |
| b021 | apartments | 7 | 28 | 47 → 0 | 0.2 |
| b022 | shopflat | 2 | 8 | 45 → 0 | 0.6 |
| b023 | small_office | 5 | 20 | 156 → 0 | 0.0 |
| b024 | small_office | 5 | 20 | 156 → 0 | 0.0 |
| b025 | small_office | 5 | 20 | 132 → 0 | 0.0 |
| b026 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b027 | small_office | 5 | 20 | 123 → 0 | 0.0 |
| b028 | apartments | 8 | 32 | 51 → 0 | 0.2 |
| b029 | small_office | 5 | 20 | 115 → 0 | 0.0 |
| b030 | small_office | 5 | 20 | 157 → 0 | 0.0 |
| b031 | small_office | 3 | 12 | 107 → 0 | 0.0 |
| b032 | apartments | 8 | 32 | 82 → 0 | 0.2 |
| b033 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b034 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b035 | apartments | 4 | 16 | 74 → 0 | 0.3 |
| b036 | small_office | 5 | 20 | 116 → 0 | 0.0 |
| b037 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b038 | apartments | 6 | 24 | 50 → 0 | 0.2 |
| b039 | small_office | 5 | 20 | 123 → 0 | 0.0 |
| b040 | apartments | 8 | 32 | 92 → 0 | 0.2 |
| b041 | small_office | 5 | 20 | 140 → 0 | 0.0 |
| b042 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b043 | apartments | 5 | 20 | 57 → 0 | 0.3 |
| b044 | small_office | 5 | 20 | 132 → 0 | 0.0 |
| b045 | small_office | 5 | 20 | 198 → 0 | 0.6 |
| b046 | cafe | 3 | 12 | 104 → 0 | 1.2 |
| b047 | shopflat | 3 | 12 | 22 → 0 | 0.7 |
| b048 | apartments | 5 | 20 | 79 → 0 | 0.3 |
| b049 | shopflat | 3 | 12 | 20 → 0 | 0.6 |
| b050 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b051 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b052 | small_office | 5 | 20 | 180 → 0 | 0.8 |
| b053 | apartments | 7 | 28 | 76 → 0 | 0.2 |
| b054 | small_office | 5 | 20 | 156 → 0 | 0.0 |
| b055 | cafe | 2 | 8 | 152 → 0 | 1.5 |
| b056 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b057 | apartments | 5 | 20 | 86 → 0 | 0.3 |
| b058 | shopflat | 2 | 8 | 19 → 0 | 0.7 |
| b059 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b060 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b061 | hotel | 8 | 32 | 53 → 0 | 0.2 |
| b062 | shopflat | 3 | 12 | 48 → 0 | 0.6 |
| b063 | shopflat | 3 | 12 | 47 → 0 | 0.6 |
| b064 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b065 | apartments | 5 | 20 | 56 → 0 | 0.3 |
| b066 | shopflat | 3 | 12 | 21 → 0 | 0.6 |

Specials:

- S1 Opelucid Gym (custom): placeholder: pond
- S2 Drayden's house (custom): placeholder: meadow
- S3 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S4 Battle House (lowrise): kit:civic (3 floors)
- S5 North gate (custom): placeholder: meadow

Fixes applied:

- b001 townhouses: palette conformance bricks->white_concrete
- b002 townhouses: palette conformance bricks->white_concrete
- b003 townhouses: palette conformance bricks->white_concrete
- b004 townhouses: palette conformance bricks->white_concrete
- b005 small_office: palette conformance gray_concrete->white_concrete
- b006 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b007 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, white_wool->calcite
- b008 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, white_wool->calcite
- b009 townhouses: palette conformance bricks->white_concrete
- b010 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b011 small_office: palette conformance gray_concrete->white_concrete
- b013 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b014 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b015 small_office: palette conformance gray_concrete->white_concrete
- b016 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b017 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b018 small_office: palette conformance gray_concrete->white_concrete
- b019 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, white_wool->calcite
- b020 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b021 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, white_wool->calcite
- b022 shopflat: palette conformance cyan_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b023 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b024 small_office: palette conformance gray_concrete->white_concrete
- b025 small_office: palette conformance gray_concrete->white_concrete
- b026 townhouses: palette conformance bricks->white_concrete
- b027 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b028 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, white_wool->calcite
- b029 small_office: palette conformance gray_concrete->white_concrete
- b030 small_office: palette conformance gray_concrete->white_concrete
- b031 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b032 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b033 townhouses: palette conformance bricks->white_concrete
- b034 townhouses: palette conformance bricks->white_concrete
- b035 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b036 small_office: palette conformance gray_concrete->white_concrete
- b037 townhouses: palette conformance bricks->white_concrete
- b038 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, brown_wool->cyan_concrete, white_wool->calcite
- b039 small_office: palette conformance gray_concrete->white_concrete
- b040 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, brown_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b041 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b042 townhouses: palette conformance bricks->white_concrete
- b043 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, white_wool->calcite
- b044 small_office: palette conformance gray_concrete->white_concrete
- b045 small_office: palette conformance gray_concrete->white_concrete, yellow_concrete->cyan_concrete
- b046 cafe: palette conformance orange_wool->cyan_concrete, polished_diorite->calcite, white_wool->calcite
- b047 shopflat: palette conformance orange_wool->cyan_concrete, white_wool->calcite
- b048 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b049 shopflat: palette conformance orange_wool->cyan_concrete, white_wool->calcite
- b050 townhouses: palette conformance bricks->white_concrete
- b051 townhouses: palette conformance bricks->white_concrete
- b052 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete, yellow_concrete->cyan_concrete
- b053 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b054 small_office: palette conformance black_concrete->white_concrete, gray_concrete->white_concrete
- b055 cafe: palette conformance orange_wool->cyan_concrete, polished_diorite->calcite, white_wool->calcite
- b056 townhouses: palette conformance bricks->white_concrete
- b057 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b058 shopflat: palette conformance cyan_wool->cyan_concrete, white_wool->calcite
- b059 townhouses: palette conformance bricks->white_concrete
- b061 hotel: palette conformance orange_wool->cyan_concrete, white_wool->calcite
- b062 shopflat: palette conformance cyan_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b063 shopflat: palette conformance orange_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b064 townhouses: palette conformance bricks->white_concrete
- b065 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, white_wool->calcite
- b066 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite

## Rustboro

Guide heights: ordinary buildings up to 55; landmarks: Devon 70.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 21 → 0 | 0.0 |
| b002 | hotel | 9 | 36 | 11 → 0 | 0.0 |
| b003 | office | 9 | 45 | 153 → 0 | 0.0 |
| b004 | small_office | 5 | 20 | 233 → 0 | 0.0 |
| b005 | small_office | 5 | 20 | 176 → 0 | 0.0 |
| b006 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b007 | cafe | 2 | 8 | 104 → 0 | 0.2 |
| b008 | cafe | 2 | 8 | 111 → 0 | 0.1 |
| b009 | office | 7 | 35 | 155 → 0 | 0.0 |
| b010 | shopflat | 3 | 12 | 21 → 0 | 0.0 |
| b011 | cafe | 2 | 8 | 185 → 0 | 0.2 |
| b012 | hotel | 8 | 32 | 84 → 0 | 0.0 |
| b013 | small_office | 5 | 20 | 257 → 0 | 0.0 |
| b014 | small_office | 3 | 12 | 152 → 0 | 0.0 |
| b015 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b016 | office | 10 | 50 | 74 → 0 | 0.0 |
| b017 | office | 8 | 40 | 145 → 0 | 0.0 |
| b018 | small_office | 3 | 12 | 144 → 0 | 0.0 |
| b019 | shopflat | 3 | 12 | 21 → 0 | 0.0 |
| b020 | office | 8 | 40 | 137 → 0 | 0.0 |
| b021 | office | 8 | 40 | 74 → 0 | 0.0 |
| b022 | office | 9 | 45 | 72 → 0 | 0.0 |
| b023 | hotel | 6 | 24 | 85 → 0 | 0.0 |
| b024 | small_office | 4 | 16 | 233 → 0 | 0.0 |
| b025 | shopflat | 2 | 8 | 24 → 0 | 0.0 |

Specials:

- S1 Devon Corporation (custom): placeholder: community
- S2 Rustboro Gym (cobbleverse:petra): placeholder: lawn (gym base)
- S3 Trainers' School (lowrise): kit:civic (2 floors)
- S4 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S5 Cutter's house (lowrise): placeholder: fountain
- S6 Poke Mart (cobbleregions:pokemart): ccs:pokemart

Fixes applied:

- b001 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b002 hotel: palette conformance white_concrete->smooth_sandstone
- b003 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b004 small_office: palette conformance gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b005 small_office: palette conformance black_concrete->smooth_sandstone, gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone
- b006 townhouses: palette conformance bricks->smooth_sandstone
- b007 cafe: palette conformance polished_diorite->cut_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b008 cafe: palette conformance polished_diorite->cut_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b009 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b010 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b011 cafe: palette conformance polished_diorite->cut_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b012 hotel: palette conformance gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b013 small_office: palette conformance gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b014 small_office: palette conformance black_concrete->smooth_sandstone, gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone
- b016 office: palette conformance quartz_pillar->cut_sandstone
- b017 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b018 small_office: palette conformance black_concrete->smooth_sandstone, gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone
- b019 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b020 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b021 office: palette conformance quartz_pillar->cut_sandstone
- b022 office: palette conformance quartz_pillar->cut_sandstone
- b023 hotel: palette conformance gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b024 small_office: palette conformance gray_concrete->smooth_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b025 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta

## Saffron

Guide heights: ordinary buildings up to 70; landmarks: Silph 80.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | office | 9 | 45 | 879 → 0 | 1.4 |
| b002 | small_office | 5 | 20 | 203 → 0 | 0.0 |
| b003 | hotel | 7 | 28 | 630 → 0 | 0.9 |
| b004 | apartments | 9 | 36 | 283 → 0 | 0.2 |
| b005 | office | 11 | 55 | 1062 → 0 | 2.4 |
| b006 | office | 9 | 45 | 937 → 0 | 1.5 |
| b007 | cafe | 3 | 12 | 206 → 0 | 1.2 |
| b008 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b009 | hotel | 9 | 36 | 701 → 0 | 0.4 |
| b010 | office | 11 | 55 | 1042 → 0 | 2.0 |
| b011 | apartments | 15 | 60 | 384 → 0 | 0.1 |
| b012 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b013 | apartments | 7 | 28 | 174 → 0 | 0.2 |
| b014 | shopflat | 3 | 12 | 283 → 0 | 0.6 |
| b015 | townhouses | 2 | 8 | 44 → 0 | 0.0 |
| b016 | galactic | 6 | 36 | 498 → 0 | 8.0 |
| b017 | galactic | 8 | 48 | 663 → 0 | 0.0 |
| b018 | townhouses | 2 | 8 | 56 → 0 | 0.0 |
| b019 | hotel | 5 | 20 | 533 → 0 | 0.7 |
| b020 | office | 8 | 40 | 730 → 0 | 1.2 |
| b021 | townhouses | 2 | 8 | 57 → 0 | 0.0 |
| b022 | apartments | 10 | 40 | 301 → 0 | 0.2 |
| b023 | cafe | 2 | 8 | 166 → 0 | 1.4 |
| b024 | cafe | 2 | 8 | 149 → 0 | 1.6 |
| b025 | hotel | 9 | 36 | 767 → 0 | 0.6 |
| b026 | office | 13 | 65 | 1137 → 0 | 1.8 |
| b027 | apartments | 13 | 52 | 285 → 0 | 0.2 |
| b028 | shopflat | 3 | 12 | 275 → 0 | 0.6 |
| b029 | shopflat | 3 | 12 | 278 → 0 | 0.6 |
| b030 | small_office | 5 | 20 | 211 → 0 | 0.0 |
| b031 | office | 10 | 50 | 882 → 0 | 2.6 |

Specials:

- S1 Silph Co. (custom): placeholder: park: court
- S2 Saffron Gym (cobbleverse:sabrina): placeholder: lawn (gym base)
- S3 Fighting Dojo (custom): placeholder: fountain
- S4 Magnet Train Station (custom): placeholder: court
- S5 Copycat's house (lowrise): placeholder: playground
- S6 Poke Mart (cobbleregions:pokemart): ccs:pokemart
- S7 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S8 Mr. Psychic's house (lowrise): placeholder: playground

Fixes applied:

- b001 office: palette conformance cyan_terracotta->purple_concrete, gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b002 small_office: palette conformance gray_concrete->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone
- b003 hotel: palette conformance gray_concrete->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b004 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b005 office: palette conformance cyan_terracotta->purple_concrete, gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b006 office: palette conformance cyan_terracotta->purple_concrete, gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b007 cafe: palette conformance polished_diorite->brown_terracotta, purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b008 townhouses: palette conformance bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab
- b009 hotel: palette conformance smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone
- b010 office: palette conformance cyan_terracotta->purple_concrete, gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b011 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b012 townhouses: palette conformance bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab
- b013 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b014 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b015 townhouses: palette conformance bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab
- b016 galactic: palette conformance cyan_terracotta->purple_concrete, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, yellow_concrete->purple_concrete
- galactic_stepped_hq: bright 10.2 % -> purple_concrete replaced by brown_terracotta
- b017 galactic: palette conformance cyan_terracotta->purple_concrete, purple_concrete->brown_terracotta, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, yellow_concrete->purple_concrete
- b018 townhouses: palette conformance bricks->smooth_sandstone, deepslate_tile_slab->mossy_stone_brick_slab, smooth_quartz_slab->smooth_sandstone_slab
- b019 hotel: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b020 office: palette conformance cyan_terracotta->purple_concrete, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b021 townhouses: palette conformance bricks->smooth_sandstone, deepslate_tile_slab->mossy_stone_brick_slab, smooth_quartz_slab->smooth_sandstone_slab
- b022 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b023 cafe: palette conformance polished_diorite->brown_terracotta, purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b024 cafe: palette conformance polished_diorite->brown_terracotta, purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b025 hotel: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b026 office: palette conformance cyan_terracotta->purple_concrete, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b027 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b028 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b029 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b030 small_office: palette conformance gray_concrete->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone
- b031 office: palette conformance cyan_terracotta->purple_concrete, gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete

## Slateport

Guide heights: ordinary buildings up to 18; landmarks: Museum 20.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | cafe | 1 | 4 | 76 → 0 | 5.6 |
| b002 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b003 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b004 | shopflat | 3 | 12 | 0 → 0 | 1.1 |
| b005 | cafe | 3 | 12 | 89 → 0 | 4.8 |
| b006 | shopflat | 2 | 8 | 24 → 0 | 1.3 |
| b007 | cafe | 1 | 4 | 91 → 0 | 6.7 |
| b008 | small_office | 3 | 12 | 217 → 0 | 1.1 |
| b009 | shopflat | 2 | 8 | 0 → 0 | 1.4 |
| b010 | shopflat | 3 | 12 | 0 → 0 | 1.2 |
| b011 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b012 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b013 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b014 | cafe | 3 | 12 | 54 → 0 | 4.4 |
| b015 | small_office | 3 | 12 | 144 → 0 | 0.0 |
| b016 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b017 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b018 | shopflat | 2 | 8 | 24 → 0 | 1.3 |
| b019 | shopflat | 2 | 8 | 0 → 0 | 1.3 |
| b020 | shopflat | 3 | 12 | 0 → 0 | 1.1 |
| b021 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b022 | cafe | 2 | 8 | 60 → 0 | 5.1 |

Specials:

- S1 Contest Hall (custom): placeholder: community
- S2 Name Rater (lowrise): placeholder: pond
- S3 Pokemon Fan Club (lowrise): kit:cafe (1 floors)
- S4 Slateport Market (custom): placeholder: park: dogrun+pond
- S5 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S6 Poke Mart (cobbleregions:pokemart): ccs:pokemart
- S7 Oceanic Museum (custom): placeholder: meadow
- S8 Stern's Shipyard (custom): placeholder: lawn
- S9 Harbour terminal (custom): placeholder: community
- S10 Ferry pier (custom): placeholder: boardwalk
- S11 Statue pier (custom): placeholder: boardwalk

Fixes applied:

- b001 cafe: palette conformance polished_diorite->spruce_planks
- b002 townhouses: palette conformance bricks->white_terracotta
- b003 townhouses: palette conformance bricks->white_terracotta
- b005 cafe: palette conformance polished_diorite->spruce_planks
- b006 shopflat: palette conformance stripped_spruce_wood->white_terracotta
- b007 cafe: palette conformance polished_diorite->spruce_planks
- b008 small_office: palette conformance gray_concrete->white_terracotta, white_concrete->white_terracotta, yellow_concrete->red_concrete
- b011 townhouses: palette conformance bricks->white_terracotta
- b012 townhouses: palette conformance bricks->white_terracotta
- b013 townhouses: palette conformance bricks->white_terracotta
- b014 cafe: palette conformance polished_diorite->spruce_planks
- b015 small_office: palette conformance gray_concrete->white_terracotta, white_concrete->white_terracotta
- b016 townhouses: palette conformance bricks->white_terracotta
- b017 townhouses: palette conformance bricks->white_terracotta
- b018 shopflat: palette conformance stripped_spruce_wood->white_terracotta
- b021 townhouses: palette conformance bricks->white_terracotta
- b022 cafe: palette conformance polished_diorite->spruce_planks

## Veilstone

Guide heights: ordinary buildings up to 20; landmarks: Galactic HQ 53, Department Store 48.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | townhouses | 2 | 8 | 20 → 0 | 0.0 |
| b002 | cafe | 2 | 8 | 138 → 0 | 1.5 |
| b003 | small_office | 4 | 16 | 44 → 0 | 0.0 |
| b004 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b005 | shopflat | 3 | 12 | 21 → 0 | 0.6 |
| b006 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b007 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b008 | shopflat | 3 | 12 | 22 → 0 | 0.6 |
| b009 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b010 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b011 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b012 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b013 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b014 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b015 | shopflat | 2 | 8 | 25 → 0 | 0.7 |
| b016 | small_office | 3 | 12 | 29 → 0 | 0.0 |
| b017 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b018 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b019 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b020 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b021 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b022 | shopflat | 3 | 12 | 20 → 0 | 0.5 |
| b023 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b024 | cafe | 2 | 8 | 128 → 0 | 1.6 |
| b025 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b026 | shopflat | 3 | 12 | 19 → 0 | 0.6 |
| b027 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b028 | small_office | 3 | 12 | 36 → 0 | 0.0 |
| b029 | cafe | 3 | 12 | 151 → 0 | 1.3 |
| b030 | shopflat | 3 | 12 | 23 → 0 | 0.6 |
| b031 | shopflat | 2 | 8 | 105 → 0 | 0.6 |
| b032 | shopflat | 2 | 8 | 25 → 0 | 0.7 |
| b033 | shopflat | 3 | 12 | 20 → 0 | 0.5 |

Specials:

- S1 Team Galactic HQ (cobbleverse:team_galactic_hq): placeholder: park: fountain_wall+zen
- S2 Galactic Warehouse (custom): placeholder: park: zen
- S3 Veilstone Gym (cobbleverse:marzia): placeholder: lawn (gym base)
- S4 Veilstone Department Store (custom): dept_mart (6 floors, 10 merchants)
- S5 Pokemon Center (cobbleregions:pokecenter): ccs:pokecenter
- S6 Game Corner (custom): placeholder: lawn
- S7 Prize Exchange (lowrise): placeholder: fountain
- S8 Massage Girl's house (lowrise): placeholder: fountain
- S9 Meteorite garden (custom): designed park

Fixes applied:

- b001 townhouses: palette conformance bricks->stone
- b002 cafe: palette conformance polished_diorite->cobblestone, white_wool->cobblestone, yellow_wool->blue_concrete
- b003 small_office: palette conformance white_concrete->stone
- b004 townhouses: palette conformance bricks->stone
- b005 shopflat: palette conformance white_wool->cobblestone, yellow_wool->blue_concrete
- b006 townhouses: palette conformance bricks->stone
- b007 townhouses: palette conformance bricks->stone
- b008 shopflat: palette conformance blue_wool->blue_concrete, white_wool->cobblestone
- b009 townhouses: palette conformance bricks->stone
- b010 townhouses: palette conformance bricks->stone
- b011 townhouses: palette conformance bricks->stone
- b012 townhouses: palette conformance bricks->stone
- b013 townhouses: palette conformance bricks->stone
- b014 townhouses: palette conformance bricks->stone
- b015 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
- b016 small_office: palette conformance white_concrete->stone
- b017 townhouses: palette conformance bricks->stone
- b018 townhouses: palette conformance bricks->stone
- b019 townhouses: palette conformance bricks->stone
- b020 townhouses: palette conformance bricks->stone
- b021 townhouses: palette conformance bricks->stone
- b022 shopflat: palette conformance blue_wool->blue_concrete, white_wool->cobblestone
- b023 townhouses: palette conformance bricks->stone
- b024 cafe: palette conformance blue_wool->blue_concrete, polished_diorite->cobblestone, white_wool->cobblestone
- b025 townhouses: palette conformance bricks->stone
- b026 shopflat: palette conformance white_wool->cobblestone, yellow_wool->blue_concrete
- b027 townhouses: palette conformance bricks->stone
- b028 small_office: palette conformance white_concrete->stone
- b029 cafe: palette conformance polished_diorite->cobblestone, red_wool->blue_concrete, white_wool->cobblestone
- b030 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
- b031 shopflat: palette conformance red_wool->blue_concrete, spruce_planks->stone, spruce_slab->stone_slab, stripped_spruce_wood->stone, white_wool->cobblestone
- b032 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
- b033 shopflat: palette conformance white_wool->cobblestone, yellow_wool->blue_concrete
