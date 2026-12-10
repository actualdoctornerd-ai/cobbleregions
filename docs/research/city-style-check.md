# City style check

Automated check of the city templates built by `prototypes/skyscrapers/build_cities.py` from `prototypes/city-layouts/<city>.json`. Regenerate with `python build_cities.py`.

What is checked for every building (exterior blocks only, i.e. blocks with a face to the outside):
- **Palette:** each block is in the city's `style.palette` (main + accent, including their stairs and slabs) or a neutral fitting (glass, lights, doors, ladders, rails, fences, signs and banners, furniture, plants, soil, water, street and roof equipment). Blocks outside both are violations; the builder replaces them with the matching palette role (wall, trim, roof, glass, accent) and checks again.
- **Bright accents:** bright blocks (saturated concrete, wool, gold, glazed) are at most 10 % of the facade.
- **Heights:** the roof of an ordinary building is at or below the highest height the guide gives for ordinary buildings (landmark heights excluded). Taller buildings lose floors until they fit.
- **Specials:** Pokemon Centers and Marts are empty lots (the mod fills them), the game department stores use the mart variant, generic `lowrise` specials get a fitting kit design, every other landmark is a fenced, signed placeholder plot.

## Summary

| City | Size (x × y × z) | Buildings | Specials (placeholders) | Guide max | Tallest roof | Palette violations before → after | Max bright % | Result |
|---|---|---|---|---|---|---|---|---|
| Castelia | 308 × 80 × 294 | 26 | 17 (14) | 80 | 70 | 2329 → 0 | 0.7 | pass |
| Celadon | 314 × 57 × 304 | 26 | 8 (4) | 40 | 36 | 1721 → 0 | 1.6 | pass |
| Goldenrod | 306 × 77 × 300 | 28 | 14 (11) | 65 | 60 | 10552 → 0 | 1.1 | pass |
| Hearthome | 308 × 34 × 310 | 29 | 10 (4) | 28 | 24 | 7960 → 0 | 1.2 | pass |
| Jubilife | 306 × 80 × 308 | 45 | 7 (3) | 70 | 65 | 4208 → 0 | 0.1 | pass |
| Lilycove | 308 × 57 × 308 | 45 | 9 (5) | 35 | 32 | 3122 → 0 | 0.2 | pass |
| Mauville | 236 × 30 × 232 | 12 | 4 (2) | 30 | 24 | 1181 → 0 | 1.3 | pass |
| Nimbasa | 316 × 52 × 302 | 22 | 10 (6) | 40 | 36 | 8670 → 0 | 0.2 | pass |
| Opelucid | 304 × 42 × 304 | 67 | 5 (3) | 35 | 32 | 1812 → 0 | 1.0 | pass |
| Rustboro | 230 × 67 × 228 | 23 | 6 (3) | 55 | 50 | 1150 → 0 | 0.4 | pass |
| Saffron | 300 × 80 × 300 | 30 | 8 (6) | 70 | 65 | 10961 → 0 | 1.7 | pass |
| Slateport | 316 × 23 × 220 | 20 | 11 (8) | 18 | 12 | 507 → 0 | 6.7 | pass |
| Veilstone | 314 × 51 × 302 | 33 | 9 (6) | 20 | 16 | 1510 → 0 | 1.7 | pass |

## Density (dense pass)

Land = everything but streets and water. "Built" = kit buildings, built specials, parks and plazas; every other land cell is a designed pocket (paved courtyard or pocket park), so no land is bare.

| City | Size before → after | Buildings before → after | Built share of land before → after | Placeholders | Pocket parks |
|---|---|---|---|---|---|
| Castelia | 320 × 320 → 308 × 294 | 13 → 26 | 18.4 % → 98.7 % | 14 | 8 |
| Celadon | 320 × 320 → 314 × 304 | 6 → 26 | 52.2 % → 98.7 % | 4 | 6 |
| Goldenrod | 320 × 320 → 306 × 300 | 11 → 28 | 32.1 % → 98.1 % | 11 | 7 |
| Hearthome | 320 × 320 → 308 × 310 | 10 → 29 | 23.7 % → 98.7 % | 4 | 4 |
| Jubilife | 320 × 320 → 306 × 308 | 17 → 45 | 29.5 % → 99.1 % | 3 | 7 |
| Lilycove | 320 × 320 → 308 × 308 | 14 → 45 | 26.7 % → 97.8 % | 5 | 5 |
| Mauville | 240 × 240 → 236 × 232 | 9 → 12 | 30.4 % → 97.9 % | 2 | 7 |
| Nimbasa | 320 × 320 → 316 × 302 | 8 → 22 | 30.7 % → 99.1 % | 6 | 5 |
| Opelucid | 320 × 320 → 304 × 304 | 33 → 67 | 31.8 % → 97.7 % | 3 | 4 |
| Rustboro | 240 × 240 → 230 × 228 | 3 → 23 | 18.5 % → 97.6 % | 3 | 6 |
| Saffron | 320 × 320 → 300 × 300 | 20 → 30 | 41.0 % → 100.0 % | 6 | 9 |
| Slateport | 320 × 240 → 316 × 220 | 6 → 20 | 18.9 % → 99.3 % | 8 | 4 |
| Veilstone | 320 × 320 → 314 × 302 | 13 → 33 | 15.5 % → 99.5 % | 6 | 2 |

## Castelia

Guide heights: ordinary buildings up to 80; landmarks: Battle Company and Game Freak 80.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 103 → 0 | 0.6 |
| b002 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b003 | office | 14 | 70 | 88 → 0 | 0.3 |
| b004 | apartments | 16 | 64 | 445 → 0 | 0.1 |
| b005 | office | 14 | 70 | 72 → 0 | 0.0 |
| b006 | office | 13 | 65 | 88 → 0 | 0.0 |
| b007 | shopflat | 3 | 12 | 25 → 0 | 0.6 |
| b008 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b009 | apartments | 16 | 64 | 377 → 0 | 0.1 |
| b010 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b011 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b012 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b013 | hotel | 9 | 36 | 62 → 0 | 0.2 |
| b014 | shopflat | 2 | 8 | 18 → 0 | 0.7 |
| b015 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b016 | office | 10 | 50 | 72 → 0 | 0.0 |
| b017 | apartments | 16 | 64 | 323 → 0 | 0.1 |
| b018 | office | 9 | 45 | 64 → 0 | 0.0 |
| b019 | townhouses | 2 | 8 | 47 → 0 | 0.0 |
| b020 | office | 12 | 60 | 72 → 0 | 0.0 |
| b021 | townhouses | 2 | 8 | 34 → 0 | 0.0 |
| b022 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b023 | hotel | 9 | 36 | 51 → 0 | 0.5 |
| b024 | office | 14 | 70 | 104 → 0 | 0.2 |
| b025 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b026 | apartments | 5 | 20 | 235 → 0 | 0.3 |

Specials:

- S1 Central Plaza (custom): placeholder: park: rose+fountain_wall
- S2 Pokemon Center (cobbleregions:pokecenter): lot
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
- b003 office: palette conformance quartz_pillar->polished_andesite, white_concrete->light_gray_concrete
- b004 apartments: palette conformance bricks->light_gray_concrete, brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b005 office: palette conformance quartz_pillar->polished_andesite
- b006 office: palette conformance quartz_pillar->polished_andesite
- b007 shopflat: palette conformance red_wool->yellow_concrete, white_wool->polished_andesite
- b009 apartments: palette conformance blue_wool->yellow_concrete, bricks->light_gray_concrete, brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b011 townhouses: palette conformance bricks->light_gray_concrete
- b013 hotel: palette conformance orange_wool->yellow_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b014 shopflat: palette conformance orange_wool->yellow_concrete, white_wool->polished_andesite
- b015 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->polished_andesite_slab
- b016 office: palette conformance quartz_pillar->polished_andesite
- b017 apartments: palette conformance bricks->light_gray_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b018 office: palette conformance quartz_pillar->polished_andesite
- b019 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->polished_andesite_slab
- b020 office: palette conformance quartz_pillar->polished_andesite
- b021 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->polished_andesite_slab
- b023 hotel: palette conformance red_wool->yellow_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b024 office: palette conformance quartz_pillar->polished_andesite, white_concrete->light_gray_concrete
- b026 apartments: palette conformance bricks->light_gray_concrete, brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite

## Celadon

Guide heights: ordinary buildings up to 40; landmarks: Department Store 56.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | cafe | 3 | 12 | 72 → 0 | 1.1 |
| b002 | shopflat | 3 | 12 | 25 → 0 | 0.6 |
| b003 | small_office | 5 | 20 | 73 → 0 | 0.8 |
| b004 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b005 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b006 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b007 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b008 | shopflat | 3 | 12 | 22 → 0 | 0.6 |
| b009 | shopflat | 3 | 12 | 106 → 0 | 0.6 |
| b010 | small_office | 4 | 16 | 73 → 0 | 1.0 |
| b011 | apartments | 7 | 28 | 143 → 0 | 0.2 |
| b012 | apartments | 7 | 28 | 251 → 0 | 0.2 |
| b013 | shopflat | 3 | 12 | 22 → 0 | 0.5 |
| b014 | shopflat | 3 | 12 | 100 → 0 | 0.5 |
| b015 | office | 7 | 35 | 97 → 0 | 0.0 |
| b016 | townhouses | 2 | 8 | 15 → 0 | 0.0 |
| b017 | townhouses | 3 | 12 | 15 → 0 | 0.0 |
| b018 | shopflat | 3 | 12 | 18 → 0 | 0.6 |
| b019 | townhouses | 2 | 8 | 47 → 0 | 0.0 |
| b020 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b021 | apartments | 6 | 24 | 137 → 0 | 0.2 |
| b022 | apartments | 9 | 36 | 242 → 0 | 0.2 |
| b023 | shopflat | 3 | 12 | 102 → 0 | 0.5 |
| b024 | cafe | 2 | 8 | 49 → 0 | 1.6 |
| b025 | hotel | 8 | 32 | 12 → 0 | 0.4 |
| b026 | shopflat | 2 | 8 | 18 → 0 | 0.8 |

Specials:

- S1 Celadon Department Store (custom): dept_mart (7 floors, 10 merchants)
- S2 Celadon Condominiums (custom): placeholder: park: fountain_tiered
- S3 Pokemon Center (cobbleregions:pokecenter): lot
- S4 Game Corner (custom): placeholder: meadow
- S5 Prize Exchange (lowrise): placeholder: pond
- S6 Celadon Gym (cobbleverse:erika): placeholder: lawn (gym base)
- S7 Celadon Hotel (lowrise): kit:hotel (6 floors)
- S8 Restaurant (lowrise): kit:cafe (2 floors)

Fixes applied:

- b001 cafe: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b002 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b003 small_office: palette conformance gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete, yellow_concrete->magenta_concrete
- b004 townhouses: palette conformance bricks->light_gray_concrete
- b005 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->oxidized_cut_copper_slab
- b006 townhouses: palette conformance bricks->light_gray_concrete
- b007 townhouses: palette conformance bricks->light_gray_concrete
- b008 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b009 shopflat: palette conformance magenta_wool->magenta_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_wool->smooth_quartz
- b010 small_office: palette conformance gray_concrete->light_gray_concrete, white_concrete->light_gray_concrete, yellow_concrete->magenta_concrete
- b011 apartments: palette conformance bricks->light_gray_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b012 apartments: palette conformance bricks->light_gray_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b013 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b014 shopflat: palette conformance magenta_wool->magenta_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_wool->smooth_quartz
- b015 office: palette conformance polished_andesite->light_gray_concrete, quartz_pillar->smooth_quartz
- b016 townhouses: palette conformance bricks->light_gray_concrete
- b017 townhouses: palette conformance bricks->light_gray_concrete
- b018 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b019 townhouses: palette conformance bricks->light_gray_concrete, deepslate_tile_slab->oxidized_cut_copper_slab
- b020 townhouses: palette conformance bricks->light_gray_concrete
- b021 apartments: palette conformance bricks->light_gray_concrete, brown_wool->magenta_concrete, green_wool->magenta_concrete, polished_andesite->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b022 apartments: palette conformance bricks->light_gray_concrete, brown_wool->magenta_concrete, polished_andesite->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->smooth_quartz
- b023 shopflat: palette conformance magenta_wool->magenta_concrete, spruce_planks->light_gray_concrete, spruce_slab->smooth_stone_slab, stripped_spruce_wood->light_gray_concrete, white_wool->smooth_quartz
- b024 cafe: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz
- b025 hotel: palette conformance white_concrete->light_gray_concrete
- b026 shopflat: palette conformance magenta_wool->magenta_concrete, white_wool->smooth_quartz

## Goldenrod

Guide heights: ordinary buildings up to 65; landmarks: Radio Tower 60, Department Store 56.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | office | 12 | 60 | 265 → 0 | 0.0 |
| b002 | office | 9 | 45 | 340 → 0 | 0.0 |
| b003 | small_office | 5 | 20 | 331 → 0 | 0.0 |
| b004 | hotel | 7 | 28 | 427 → 0 | 0.7 |
| b005 | hotel | 9 | 36 | 391 → 0 | 0.2 |
| b006 | office | 10 | 50 | 380 → 0 | 0.3 |
| b007 | hotel | 6 | 24 | 367 → 0 | 0.3 |
| b008 | apartments | 6 | 24 | 506 → 0 | 0.3 |
| b009 | office | 8 | 40 | 317 → 0 | 0.0 |
| b010 | hotel | 9 | 36 | 428 → 0 | 0.6 |
| b011 | townhouses | 3 | 12 | 61 → 0 | 0.0 |
| b012 | hotel | 9 | 36 | 305 → 0 | 0.5 |
| b013 | townhouses | 3 | 12 | 32 → 0 | 0.0 |
| b014 | townhouses | 3 | 12 | 26 → 0 | 0.0 |
| b015 | office | 12 | 60 | 225 → 0 | 0.0 |
| b016 | apartments | 12 | 48 | 857 → 0 | 0.2 |
| b017 | apartments | 7 | 28 | 701 → 0 | 0.3 |
| b018 | apartments | 6 | 24 | 498 → 0 | 0.3 |
| b019 | office | 12 | 60 | 339 → 0 | 0.0 |
| b020 | apartments | 10 | 40 | 717 → 0 | 0.2 |
| b021 | small_office | 5 | 20 | 240 → 0 | 0.8 |
| b022 | townhouses | 3 | 12 | 35 → 0 | 0.0 |
| b023 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b024 | office | 10 | 50 | 230 → 0 | 0.0 |
| b025 | apartments | 13 | 52 | 690 → 0 | 0.1 |
| b026 | hotel | 6 | 24 | 289 → 0 | 1.1 |
| b027 | apartments | 7 | 28 | 658 → 0 | 0.2 |
| b028 | apartments | 11 | 44 | 863 → 0 | 0.2 |

Specials:

- S1 Radio Tower (cobbleverse:rocket_radio_tower): placeholder: playground
- S2 Global Terminal (custom): placeholder: court
- S3 Magnet Train Station (custom): placeholder: fountain
- S4 Magnet Train viaduct (custom): placeholder: boardwalk
- S5 Goldenrod Gym (cobbleverse:chiara): placeholder: lawn (gym base)
- S6 Flower Shop (lowrise): placeholder: fountain
- S7 Name Rater (lowrise): placeholder: pond
- S8 Game Corner (custom): placeholder: pond
- S9 Pokemon Center (cobbleregions:pokecenter): lot
- S10 Department Store (custom): dept_mart (9 floors, 10 merchants)
- S11 Bike Shop (lowrise): kit:cafe (3 floors)
- S12 Bill's family house (lowrise): placeholder: fountain
- S13 Underground entrance (north) (custom): placeholder: meadow
- S14 Underground entrance (south) (custom): placeholder: meadow

Fixes applied:

- b001 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b002 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b003 small_office: palette conformance smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b004 hotel: palette conformance red_wool->yellow_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b005 hotel: palette conformance orange_wool->yellow_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b006 office: palette conformance gray_concrete->light_gray_concrete, quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b007 hotel: palette conformance smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b008 apartments: palette conformance brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b009 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b010 hotel: palette conformance smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite, yellow_wool->yellow_concrete
- b011 townhouses: palette conformance deepslate_tile_slab->polished_deepslate_slab, smooth_stone->polished_andesite
- b012 hotel: palette conformance gray_concrete->light_gray_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b013 townhouses: palette conformance smooth_stone->polished_andesite
- b014 townhouses: palette conformance smooth_stone->polished_andesite
- b015 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b016 apartments: palette conformance brown_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b017 apartments: palette conformance blue_wool->yellow_concrete, brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b018 apartments: palette conformance brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b019 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b020 apartments: palette conformance green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b021 small_office: palette conformance gray_concrete->light_gray_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b022 townhouses: palette conformance smooth_stone->polished_andesite
- b023 townhouses: palette conformance smooth_stone->polished_andesite
- b024 office: palette conformance quartz_pillar->polished_andesite, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab
- b025 apartments: palette conformance blue_wool->yellow_concrete, green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b026 hotel: palette conformance gray_concrete->light_gray_concrete, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete
- b027 apartments: palette conformance green_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, white_concrete->light_gray_concrete, white_wool->polished_andesite
- b028 apartments: palette conformance brown_wool->yellow_concrete, smooth_quartz_slab->polished_andesite_slab, smooth_stone->polished_andesite, smooth_stone_slab->polished_andesite_slab, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_concrete->light_gray_concrete, white_wool->polished_andesite

## Hearthome

Guide heights: ordinary buildings up to 28; landmarks: Contest Hall 30.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | apartments | 6 | 24 | 590 → 0 | 0.1 |
| b002 | shopflat | 2 | 8 | 192 → 0 | 0.8 |
| b003 | shopflat | 2 | 8 | 234 → 0 | 0.7 |
| b004 | shopflat | 3 | 12 | 263 → 0 | 0.7 |
| b005 | shopflat | 3 | 12 | 292 → 0 | 0.6 |
| b006 | apartments | 5 | 20 | 792 → 0 | 0.2 |
| b007 | shopflat | 3 | 12 | 247 → 0 | 0.6 |
| b008 | cafe | 3 | 12 | 345 → 0 | 1.2 |
| b009 | townhouses | 2 | 8 | 28 → 0 | 0.0 |
| b010 | townhouses | 3 | 12 | 26 → 0 | 0.0 |
| b011 | apartments | 5 | 20 | 626 → 0 | 0.0 |
| b012 | apartments | 5 | 20 | 670 → 0 | 0.0 |
| b013 | shopflat | 3 | 12 | 315 → 0 | 0.6 |
| b014 | townhouses | 3 | 12 | 28 → 0 | 0.0 |
| b015 | shopflat | 2 | 8 | 435 → 0 | 0.7 |
| b016 | shopflat | 2 | 8 | 363 → 0 | 0.6 |
| b017 | shopflat | 3 | 12 | 220 → 0 | 0.6 |
| b018 | hotel | 4 | 16 | 362 → 0 | 0.0 |
| b019 | townhouses | 2 | 8 | 27 → 0 | 0.0 |
| b020 | townhouses | 2 | 8 | 33 → 0 | 0.0 |
| b021 | townhouses | 2 | 8 | 29 → 0 | 0.0 |
| b022 | townhouses | 3 | 12 | 31 → 0 | 0.0 |
| b023 | shopflat | 3 | 12 | 314 → 0 | 0.6 |
| b024 | shopflat | 3 | 12 | 258 → 0 | 0.7 |
| b025 | apartments | 5 | 20 | 641 → 0 | 0.2 |
| b026 | shopflat | 2 | 8 | 268 → 0 | 0.6 |
| b027 | small_office | 3 | 12 | 270 → 0 | 0.0 |
| b028 | townhouses | 2 | 8 | 29 → 0 | 0.0 |
| b029 | townhouses | 2 | 8 | 32 → 0 | 0.0 |

Specials:

- S1 Amity Square (custom): designed park
- S2 Super Contest Hall (custom): placeholder: park: pond
- S3 Pokemon Center (cobbleregions:pokecenter): lot
- S4 Bebe's house (lowrise): placeholder: pond
- S5 Hearthome Gym (cobbleverse:fannie): placeholder: lawn (gym base)
- S6 Foreign Building (custom): placeholder: pond
- S7 Poke Mart (cobbleregions:pokemart): lot
- S8 Poffin House (lowrise): kit:cafe (2 floors)
- S9 Pokemon Fan Club (lowrise): kit:cafe (2 floors)
- S10 Pokemon Hotel (lowrise): kit:hotel (6 floors)

Fixes applied:

- b001 apartments: palette conformance green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_concrete->bricks, white_wool->spruce_planks
- b002 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b003 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b004 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b005 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_wool->spruce_planks
- b006 apartments: palette conformance blue_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_concrete->bricks, white_wool->spruce_planks
- b007 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_wool->spruce_planks
- b008 cafe: palette conformance polished_diorite->spruce_planks, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b009 townhouses: palette conformance smooth_stone->spruce_planks
- b010 townhouses: palette conformance smooth_stone->spruce_planks
- b011 apartments: palette conformance blue_wool->light_gray_concrete, green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, stripped_spruce_wood->bricks, white_concrete->bricks, white_wool->spruce_planks
- b012 apartments: palette conformance blue_wool->light_gray_concrete, green_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b013 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b014 townhouses: palette conformance smooth_stone->spruce_planks
- b015 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b016 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b017 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b018 hotel: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks
- b019 townhouses: palette conformance smooth_stone->spruce_planks
- b020 townhouses: palette conformance smooth_stone->spruce_planks
- b021 townhouses: palette conformance smooth_stone->spruce_planks
- b022 townhouses: palette conformance smooth_stone->spruce_planks
- b023 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b024 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b025 apartments: palette conformance blue_wool->light_gray_concrete, polished_andesite->bricks, smooth_quartz_slab->spruce_slab, smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_concrete->bricks, white_wool->spruce_planks
- b026 shopflat: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab, white_wool->spruce_planks
- b027 small_office: palette conformance smooth_stone->spruce_planks, smooth_stone_slab->spruce_slab
- b028 townhouses: palette conformance smooth_stone->spruce_planks
- b029 townhouses: palette conformance smooth_stone->spruce_planks

## Jubilife

Guide heights: ordinary buildings up to 70; landmarks: GTS 78, TV 40.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | apartments | 16 | 64 | 62 → 0 | 0.0 |
| b002 | office | 11 | 55 | 72 → 0 | 0.0 |
| b003 | hotel | 9 | 36 | 17 → 0 | 0.0 |
| b004 | office | 8 | 40 | 80 → 0 | 0.0 |
| b005 | apartments | 11 | 44 | 139 → 0 | 0.0 |
| b006 | apartments | 14 | 56 | 60 → 0 | 0.0 |
| b007 | office | 13 | 65 | 99 → 0 | 0.0 |
| b008 | apartments | 15 | 60 | 52 → 0 | 0.1 |
| b009 | hotel | 9 | 36 | 17 → 0 | 0.0 |
| b010 | office | 8 | 40 | 72 → 0 | 0.0 |
| b011 | office | 13 | 65 | 82 → 0 | 0.0 |
| b012 | apartments | 12 | 48 | 152 → 0 | 0.0 |
| b013 | office | 11 | 55 | 64 → 0 | 0.0 |
| b014 | apartments | 16 | 64 | 146 → 0 | 0.0 |
| b015 | apartments | 14 | 56 | 60 → 0 | 0.0 |
| b016 | office | 9 | 45 | 99 → 0 | 0.0 |
| b017 | apartments | 13 | 52 | 129 → 0 | 0.1 |
| b018 | apartments | 15 | 60 | 144 → 0 | 0.0 |
| b019 | apartments | 11 | 44 | 135 → 0 | 0.1 |
| b020 | apartments | 13 | 52 | 149 → 0 | 0.0 |
| b021 | office | 13 | 65 | 81 → 0 | 0.0 |
| b022 | office | 13 | 65 | 72 → 0 | 0.0 |
| b023 | office | 13 | 65 | 72 → 0 | 0.0 |
| b024 | apartments | 16 | 64 | 144 → 0 | 0.1 |
| b025 | apartments | 13 | 52 | 50 → 0 | 0.1 |
| b026 | apartments | 16 | 64 | 47 → 0 | 0.1 |
| b027 | office | 9 | 45 | 99 → 0 | 0.0 |
| b028 | galactic | 7 | 42 | 520 → 0 | 0.0 |
| b029 | apartments | 15 | 60 | 67 → 0 | 0.0 |
| b030 | office | 9 | 45 | 74 → 0 | 0.0 |
| b031 | apartments | 11 | 44 | 152 → 0 | 0.0 |
| b032 | apartments | 13 | 52 | 56 → 0 | 0.1 |
| b033 | office | 12 | 60 | 80 → 0 | 0.0 |
| b034 | office | 12 | 60 | 64 → 0 | 0.0 |
| b035 | apartments | 12 | 48 | 62 → 0 | 0.0 |
| b036 | office | 8 | 40 | 74 → 0 | 0.0 |
| b037 | hotel | 9 | 36 | 17 → 0 | 0.0 |
| b038 | office | 12 | 60 | 99 → 0 | 0.0 |
| b039 | office | 13 | 65 | 82 → 0 | 0.0 |
| b040 | apartments | 14 | 56 | 73 → 0 | 0.0 |
| b041 | office | 8 | 40 | 80 → 0 | 0.0 |
| b042 | office | 9 | 45 | 74 → 0 | 0.0 |
| b043 | apartments | 14 | 56 | 62 → 0 | 0.0 |
| b044 | office | 13 | 65 | 97 → 0 | 0.0 |
| b045 | office | 10 | 50 | 80 → 0 | 0.0 |

Specials:

- S1 Jubilife TV (custom): placeholder: park: playground
- S2 Poketch Company (custom): placeholder: playground
- S3 Jubilife Condominiums (lowrise): kit:apartments (14 floors)
- S4 Poke Mart (cobbleregions:pokemart): lot
- S5 Pokemon Center (cobbleregions:pokecenter): lot
- S6 Trainers' School (lowrise): kit:civic (3 floors)
- S7 Global Trade Station (custom): placeholder: playground

Fixes applied:

- b001 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, green_wool->orange_terracotta, white_wool->white_concrete
- b002 office: palette conformance quartz_pillar->white_concrete
- b003 hotel: palette conformance yellow_concrete->orange_terracotta
- b004 office: palette conformance quartz_pillar->white_concrete
- b005 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, brown_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b006 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, white_wool->white_concrete
- b007 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b008 apartments: palette conformance bricks->light_gray_concrete, green_wool->orange_terracotta, white_wool->white_concrete
- b009 hotel: palette conformance yellow_concrete->orange_terracotta
- b010 office: palette conformance quartz_pillar->white_concrete
- b011 office: palette conformance quartz_pillar->white_concrete
- b012 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b013 office: palette conformance quartz_pillar->white_concrete
- b014 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b015 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, green_wool->orange_terracotta, white_wool->white_concrete
- b016 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b017 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b018 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b019 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b020 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b021 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b022 office: palette conformance quartz_pillar->white_concrete
- b023 office: palette conformance quartz_pillar->white_concrete
- b024 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b025 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, white_wool->white_concrete
- b026 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, white_wool->white_concrete
- b027 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b028 galactic: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b029 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, white_wool->white_concrete
- b030 office: palette conformance quartz_pillar->white_concrete
- b031 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, spruce_planks->light_gray_concrete, spruce_slab->polished_andesite_slab, stripped_spruce_wood->light_gray_concrete, white_wool->white_concrete
- b032 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, white_wool->white_concrete
- b033 office: palette conformance quartz_pillar->white_concrete
- b034 office: palette conformance quartz_pillar->white_concrete
- b035 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, white_wool->white_concrete
- b036 office: palette conformance quartz_pillar->white_concrete
- b037 hotel: palette conformance yellow_concrete->orange_terracotta
- b038 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b039 office: palette conformance quartz_pillar->white_concrete
- b040 apartments: palette conformance blue_wool->orange_terracotta, bricks->light_gray_concrete, brown_wool->orange_terracotta, white_wool->white_concrete
- b041 office: palette conformance quartz_pillar->white_concrete
- b042 office: palette conformance quartz_pillar->white_concrete
- b043 apartments: palette conformance bricks->light_gray_concrete, brown_wool->orange_terracotta, green_wool->orange_terracotta, white_wool->white_concrete
- b044 office: palette conformance quartz_pillar->white_concrete, yellow_concrete->orange_terracotta
- b045 office: palette conformance quartz_pillar->white_concrete

## Lilycove

Guide heights: ordinary buildings up to 35; landmarks: Department Store 56, Museum 20, Contest Hall 24.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b002 | hotel | 7 | 28 | 67 → 0 | 0.0 |
| b003 | apartments | 7 | 28 | 158 → 0 | 0.0 |
| b004 | apartments | 6 | 24 | 128 → 0 | 0.1 |
| b005 | hotel | 6 | 24 | 85 → 0 | 0.0 |
| b006 | townhouses | 3 | 12 | 45 → 0 | 0.0 |
| b007 | apartments | 6 | 24 | 149 → 0 | 0.2 |
| b008 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b009 | shopflat | 3 | 12 | 104 → 0 | 0.0 |
| b010 | hotel | 6 | 24 | 83 → 0 | 0.0 |
| b011 | apartments | 8 | 32 | 125 → 0 | 0.0 |
| b012 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b013 | hotel | 8 | 32 | 85 → 0 | 0.1 |
| b014 | apartments | 7 | 28 | 145 → 0 | 0.0 |
| b015 | townhouses | 3 | 12 | 38 → 0 | 0.0 |
| b016 | apartments | 5 | 20 | 172 → 0 | 0.0 |
| b017 | shopflat | 3 | 12 | 21 → 0 | 0.0 |
| b018 | apartments | 7 | 28 | 237 → 0 | 0.1 |
| b019 | shopflat | 3 | 12 | 19 → 0 | 0.0 |
| b020 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b021 | cafe | 2 | 8 | 52 → 0 | 0.2 |
| b022 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b023 | apartments | 6 | 24 | 144 → 0 | 0.0 |
| b024 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b025 | small_office | 3 | 12 | 73 → 0 | 0.0 |
| b026 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b027 | apartments | 7 | 28 | 139 → 0 | 0.0 |
| b028 | shopflat | 3 | 12 | 105 → 0 | 0.0 |
| b029 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b030 | hotel | 6 | 24 | 62 → 0 | 0.2 |
| b031 | hotel | 7 | 28 | 12 → 0 | 0.0 |
| b032 | apartments | 5 | 20 | 157 → 0 | 0.0 |
| b033 | townhouses | 3 | 12 | 34 → 0 | 0.0 |
| b034 | shopflat | 2 | 8 | 19 → 0 | 0.0 |
| b035 | apartments | 5 | 20 | 235 → 0 | 0.0 |
| b036 | hotel | 8 | 32 | 12 → 0 | 0.0 |
| b037 | townhouses | 3 | 12 | 45 → 0 | 0.0 |
| b038 | townhouses | 3 | 12 | 43 → 0 | 0.0 |
| b039 | townhouses | 2 | 8 | 36 → 0 | 0.0 |
| b040 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b041 | townhouses | 3 | 12 | 42 → 0 | 0.0 |
| b042 | townhouses | 3 | 12 | 35 → 0 | 0.0 |
| b043 | townhouses | 3 | 12 | 36 → 0 | 0.0 |
| b044 | townhouses | 3 | 12 | 43 → 0 | 0.0 |
| b045 | townhouses | 2 | 8 | 46 → 0 | 0.0 |

Specials:

- S1 Lilycove Museum (custom): placeholder: pond
- S2 Lilycove Department Store (custom): dept_mart (7 floors, 10 merchants)
- S3 Move Deleter's house (lowrise): placeholder: fountain
- S4 Pokemon Center (cobbleregions:pokecenter): lot
- S5 Trainer Fan Club (lowrise): kit:cafe (1 floors)
- S6 Contest Hall (custom): placeholder: lawn
- S7 Cove Lily Motel (lowrise): kit:hotel (7 floors)
- S8 Harbour terminal (custom): placeholder: fountain
- S9 Ferry pier (custom): placeholder: boardwalk

Fixes applied:

- b001 townhouses: palette conformance bricks->calcite
- b002 hotel: palette conformance orange_wool->orange_terracotta, white_concrete->calcite, white_wool->smooth_quartz
- b003 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b004 apartments: palette conformance bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b005 hotel: palette conformance gray_concrete->calcite, white_concrete->calcite, yellow_concrete->orange_terracotta
- b006 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b007 apartments: palette conformance bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b008 townhouses: palette conformance bricks->calcite
- b009 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b010 hotel: palette conformance gray_concrete->calcite, white_concrete->calcite, yellow_concrete->orange_terracotta
- b011 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b013 hotel: palette conformance orange_wool->orange_terracotta, white_concrete->calcite, white_wool->smooth_quartz
- b014 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b015 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b016 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b017 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b018 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b019 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b021 cafe: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b022 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b023 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, green_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b025 small_office: palette conformance gray_concrete->calcite, white_concrete->calcite, yellow_concrete->orange_terracotta
- b027 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, brown_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b028 shopflat: palette conformance orange_wool->orange_terracotta, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_wool->smooth_quartz
- b029 townhouses: palette conformance bricks->calcite
- b030 hotel: palette conformance orange_wool->orange_terracotta, white_concrete->calcite, white_wool->smooth_quartz
- b031 hotel: palette conformance white_concrete->calcite
- b032 apartments: palette conformance blue_wool->orange_terracotta, bricks->calcite, brown_wool->orange_terracotta, polished_andesite->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b033 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b034 shopflat: palette conformance orange_wool->orange_terracotta, white_wool->smooth_quartz
- b035 apartments: palette conformance bricks->calcite, brown_wool->orange_terracotta, green_wool->orange_terracotta, polished_andesite->calcite, spruce_planks->calcite, spruce_slab->smooth_quartz_slab, stripped_spruce_wood->calcite, white_concrete->calcite, white_wool->smooth_quartz
- b036 hotel: palette conformance white_concrete->calcite
- b037 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b038 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b039 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b040 townhouses: palette conformance bricks->calcite
- b041 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b042 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b043 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b044 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab
- b045 townhouses: palette conformance bricks->calcite, deepslate_tile_slab->warped_slab

## Mauville

Guide heights: ordinary buildings up to 30; landmarks: Complex 30, Gym 20.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 73 → 0 | 0.6 |
| b002 | shopflat | 2 | 8 | 79 → 0 | 0.8 |
| b003 | shopflat | 3 | 12 | 154 → 0 | 0.5 |
| b004 | shopflat | 3 | 12 | 79 → 0 | 0.5 |
| b005 | townhouses | 3 | 12 | 73 → 0 | 0.0 |
| b006 | hotel | 6 | 24 | 140 → 0 | 0.6 |
| b007 | hotel | 6 | 24 | 157 → 0 | 0.7 |
| b008 | townhouses | 2 | 8 | 100 → 0 | 0.0 |
| b009 | cafe | 3 | 12 | 100 → 0 | 1.3 |
| b010 | townhouses | 2 | 8 | 76 → 0 | 0.0 |
| b011 | townhouses | 3 | 12 | 66 → 0 | 0.0 |
| b012 | hotel | 6 | 24 | 84 → 0 | 0.3 |

Specials:

- S1 Mauville City complex (custom): placeholder: park: maze_small+dogrun
- S2 Mauville Gym (cobbleverse:walter): placeholder: lawn (gym base)
- S3 Pokemon Center (in complex) (cobbleregions:pokecenter): lot
- S4 Poke Mart (in complex) (cobbleregions:pokemart): lot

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
| b001 | hotel | 9 | 36 | 321 → 0 | 0.0 |
| b002 | office | 7 | 35 | 225 → 0 | 0.0 |
| b003 | small_office | 5 | 20 | 262 → 0 | 0.0 |
| b004 | apartments | 5 | 20 | 647 → 0 | 0.1 |
| b005 | shopflat | 3 | 12 | 454 → 0 | 0.0 |
| b006 | office | 7 | 35 | 313 → 0 | 0.0 |
| b007 | apartments | 9 | 36 | 732 → 0 | 0.0 |
| b008 | townhouses | 3 | 12 | 61 → 0 | 0.0 |
| b009 | townhouses | 3 | 12 | 51 → 0 | 0.0 |
| b010 | apartments | 5 | 20 | 619 → 0 | 0.1 |
| b011 | apartments | 9 | 36 | 744 → 0 | 0.0 |
| b012 | apartments | 6 | 24 | 645 → 0 | 0.0 |
| b013 | shopflat | 2 | 8 | 530 → 0 | 0.0 |
| b014 | small_office | 3 | 12 | 219 → 0 | 0.0 |
| b015 | apartments | 5 | 20 | 616 → 0 | 0.1 |
| b016 | small_office | 5 | 20 | 362 → 0 | 0.0 |
| b017 | office | 7 | 35 | 417 → 0 | 0.0 |
| b018 | cafe | 3 | 12 | 410 → 0 | 0.2 |
| b019 | townhouses | 3 | 12 | 53 → 0 | 0.0 |
| b020 | shopflat | 2 | 8 | 246 → 0 | 0.0 |
| b021 | shopflat | 3 | 12 | 265 → 0 | 0.0 |
| b022 | shopflat | 3 | 12 | 478 → 0 | 0.0 |

Specials:

- S1 Big Stadium (custom): placeholder: park: amphitheatre
- S2 Small Court (custom): placeholder: park: playground
- S3 Musical Theater (custom): placeholder: park: pond
- S4 Gear Station (custom): placeholder: park: formal
- S5 Pokemon Center (cobbleregions:pokecenter): lot
- S6 Battle Institute (lowrise): kit:civic (3 floors)
- S7 Nimbasa Gym (custom): placeholder: court
- S8 Ferris Wheel (custom): placeholder: court
- S9 Coaster loop (custom): designed park
- S10 Amusement park (custom): designed park

Fixes applied:

- b001 hotel: palette conformance gray_concrete->smooth_sandstone, red_terracotta->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->smooth_sandstone
- b002 office: palette conformance quartz_pillar->cut_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab
- b003 small_office: palette conformance smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab
- b004 apartments: palette conformance blue_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b005 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b006 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->smooth_sandstone
- b007 apartments: palette conformance blue_wool->smooth_sandstone, brown_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b008 townhouses: palette conformance deepslate_tile_slab->smooth_sandstone_slab, smooth_stone->cut_sandstone
- b009 townhouses: palette conformance deepslate_tile_slab->smooth_sandstone_slab, smooth_stone->cut_sandstone
- b010 apartments: palette conformance green_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b011 apartments: palette conformance blue_wool->smooth_sandstone, brown_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b012 apartments: palette conformance brown_wool->smooth_sandstone, green_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b013 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_wool->cut_sandstone
- b014 small_office: palette conformance smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab
- b015 apartments: palette conformance green_wool->smooth_sandstone, smooth_quartz_slab->cut_sandstone_slab, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->cut_sandstone
- b016 small_office: palette conformance gray_concrete->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->smooth_sandstone
- b017 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->smooth_sandstone
- b018 cafe: palette conformance polished_diorite->cut_sandstone, red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b019 townhouses: palette conformance deepslate_tile_slab->smooth_sandstone_slab, smooth_stone->cut_sandstone
- b020 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b021 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, white_wool->cut_sandstone
- b022 shopflat: palette conformance red_wool->smooth_sandstone, smooth_stone->cut_sandstone, smooth_stone_slab->cut_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_wool->cut_sandstone

## Opelucid

Guide heights: ordinary buildings up to 35; landmarks: Gym 30.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b002 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b003 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b004 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b005 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b006 | hotel | 4 | 16 | 49 → 0 | 1.0 |
| b007 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b008 | apartments | 8 | 32 | 58 → 0 | 0.2 |
| b009 | apartments | 6 | 24 | 93 → 0 | 0.3 |
| b010 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b011 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b012 | apartments | 6 | 24 | 51 → 0 | 0.3 |
| b013 | shopflat | 3 | 12 | 20 → 0 | 0.6 |
| b014 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b015 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b016 | apartments | 5 | 20 | 69 → 0 | 0.3 |
| b017 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b018 | shopflat | 3 | 12 | 45 → 0 | 0.5 |
| b019 | small_office | 5 | 20 | 49 → 0 | 0.8 |
| b020 | small_office | 5 | 20 | 49 → 0 | 0.8 |
| b021 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b022 | apartments | 5 | 20 | 74 → 0 | 0.3 |
| b023 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b024 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b025 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b026 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b027 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b028 | small_office | 4 | 16 | 0 → 0 | 0.0 |
| b029 | small_office | 5 | 20 | 49 → 0 | 0.7 |
| b030 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b031 | apartments | 7 | 28 | 90 → 0 | 0.2 |
| b032 | apartments | 6 | 24 | 58 → 0 | 0.3 |
| b033 | shopflat | 3 | 12 | 19 → 0 | 0.5 |
| b034 | apartments | 5 | 20 | 83 → 0 | 0.4 |
| b035 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b036 | shopflat | 3 | 12 | 20 → 0 | 0.5 |
| b037 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b038 | apartments | 4 | 16 | 55 → 0 | 0.3 |
| b039 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b040 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b041 | hotel | 8 | 32 | 50 → 0 | 0.2 |
| b042 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b043 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b044 | shopflat | 3 | 12 | 48 → 0 | 0.5 |
| b045 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b046 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b047 | shopflat | 3 | 12 | 45 → 0 | 0.6 |
| b048 | apartments | 6 | 24 | 77 → 0 | 0.3 |
| b049 | shopflat | 3 | 12 | 22 → 0 | 0.6 |
| b050 | shopflat | 2 | 8 | 46 → 0 | 0.7 |
| b051 | shopflat | 3 | 12 | 22 → 0 | 0.6 |
| b052 | apartments | 8 | 32 | 62 → 0 | 0.2 |
| b053 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b054 | apartments | 5 | 20 | 80 → 0 | 0.3 |
| b055 | shopflat | 2 | 8 | 25 → 0 | 0.7 |
| b056 | shopflat | 3 | 12 | 18 → 0 | 0.6 |
| b057 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b058 | apartments | 7 | 28 | 47 → 0 | 0.2 |
| b059 | shopflat | 3 | 12 | 22 → 0 | 0.7 |
| b060 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b061 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b062 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b063 | apartments | 6 | 24 | 77 → 0 | 0.3 |
| b064 | shopflat | 3 | 12 | 43 → 0 | 0.6 |
| b065 | shopflat | 2 | 8 | 21 → 0 | 0.8 |
| b066 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b067 | shopflat | 3 | 12 | 22 → 0 | 0.6 |

Specials:

- S1 Opelucid Gym (custom): placeholder: pond
- S2 Drayden's house (custom): placeholder: lawn
- S3 Pokemon Center (cobbleregions:pokecenter): lot
- S4 Battle House (lowrise): kit:civic (3 floors)
- S5 North gate (custom): placeholder: meadow

Fixes applied:

- b001 townhouses: palette conformance bricks->white_concrete
- b002 townhouses: palette conformance bricks->white_concrete
- b003 townhouses: palette conformance bricks->white_concrete
- b004 townhouses: palette conformance bricks->white_concrete
- b005 townhouses: palette conformance bricks->white_concrete
- b006 hotel: palette conformance gray_concrete->white_concrete, yellow_concrete->cyan_concrete
- b008 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, white_wool->calcite
- b009 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b012 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, white_wool->calcite
- b013 shopflat: palette conformance cyan_wool->cyan_concrete, white_wool->calcite
- b014 townhouses: palette conformance bricks->white_concrete
- b016 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, green_wool->cyan_concrete, white_wool->calcite
- b017 townhouses: palette conformance bricks->white_concrete
- b018 shopflat: palette conformance orange_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b019 small_office: palette conformance gray_concrete->white_concrete, yellow_concrete->cyan_concrete
- b020 small_office: palette conformance gray_concrete->white_concrete, yellow_concrete->cyan_concrete
- b021 townhouses: palette conformance bricks->white_concrete
- b022 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b029 small_office: palette conformance gray_concrete->white_concrete, yellow_concrete->cyan_concrete
- b031 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b032 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, white_wool->calcite
- b033 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b034 apartments: palette conformance bricks->white_concrete, green_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b036 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b038 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, green_wool->cyan_concrete, white_wool->calcite
- b039 townhouses: palette conformance bricks->white_concrete
- b041 hotel: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b043 townhouses: palette conformance bricks->white_concrete
- b044 shopflat: palette conformance orange_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b047 shopflat: palette conformance cyan_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b048 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b049 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b050 shopflat: palette conformance orange_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b051 shopflat: palette conformance cyan_wool->cyan_concrete, white_wool->calcite
- b052 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, green_wool->cyan_concrete, white_wool->calcite
- b054 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, brown_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b055 shopflat: palette conformance cyan_wool->cyan_concrete, white_wool->calcite
- b056 shopflat: palette conformance cyan_wool->cyan_concrete, white_wool->calcite
- b058 apartments: palette conformance blue_wool->cyan_concrete, bricks->white_concrete, white_wool->calcite
- b059 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite
- b060 townhouses: palette conformance bricks->white_concrete
- b061 townhouses: palette conformance bricks->white_concrete
- b063 apartments: palette conformance bricks->white_concrete, brown_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b064 shopflat: palette conformance cyan_wool->cyan_concrete, stripped_spruce_wood->white_concrete, white_wool->calcite
- b065 shopflat: palette conformance orange_wool->cyan_concrete, white_wool->calcite
- b066 townhouses: palette conformance bricks->white_concrete
- b067 shopflat: palette conformance red_wool->cyan_concrete, white_wool->calcite

## Rustboro

Guide heights: ordinary buildings up to 55; landmarks: Devon 70.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | shopflat | 3 | 12 | 105 → 0 | 0.0 |
| b002 | office | 9 | 45 | 72 → 0 | 0.0 |
| b003 | office | 8 | 40 | 137 → 0 | 0.0 |
| b004 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b005 | shopflat | 2 | 8 | 22 → 0 | 0.0 |
| b006 | shopflat | 2 | 8 | 22 → 0 | 0.0 |
| b007 | small_office | 5 | 20 | 0 → 0 | 0.0 |
| b008 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b009 | hotel | 9 | 36 | 84 → 0 | 0.1 |
| b010 | shopflat | 3 | 12 | 24 → 0 | 0.0 |
| b011 | cafe | 2 | 8 | 131 → 0 | 0.1 |
| b012 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b013 | office | 10 | 50 | 64 → 0 | 0.0 |
| b014 | shopflat | 3 | 12 | 20 → 0 | 0.0 |
| b015 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b016 | cafe | 2 | 8 | 182 → 0 | 0.4 |
| b017 | office | 7 | 35 | 64 → 0 | 0.0 |
| b018 | office | 10 | 50 | 88 → 0 | 0.0 |
| b019 | office | 9 | 45 | 82 → 0 | 0.0 |
| b020 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b021 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b022 | civic | 3 | 15 | 0 → 0 | 0.0 |
| b023 | townhouses | 2 | 8 | 9 → 0 | 0.0 |

Specials:

- S1 Devon Corporation (custom): placeholder: community
- S2 Rustboro Gym (cobbleverse:petra): placeholder: lawn (gym base)
- S3 Trainers' School (lowrise): kit:civic (2 floors)
- S4 Pokemon Center (cobbleregions:pokecenter): lot
- S5 Cutter's house (lowrise): placeholder: pond
- S6 Poke Mart (cobbleregions:pokemart): lot

Fixes applied:

- b001 shopflat: palette conformance spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b002 office: palette conformance quartz_pillar->cut_sandstone
- b003 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->cut_sandstone, white_concrete->smooth_sandstone, yellow_concrete->yellow_terracotta
- b005 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b006 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b009 hotel: palette conformance white_concrete->smooth_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b010 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b011 cafe: palette conformance polished_diorite->cut_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b012 townhouses: palette conformance bricks->smooth_sandstone
- b013 office: palette conformance quartz_pillar->cut_sandstone
- b014 shopflat: palette conformance white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b015 townhouses: palette conformance bricks->smooth_sandstone
- b016 cafe: palette conformance polished_diorite->cut_sandstone, white_wool->cut_sandstone, yellow_wool->yellow_terracotta
- b017 office: palette conformance quartz_pillar->cut_sandstone
- b018 office: palette conformance quartz_pillar->cut_sandstone
- b019 office: palette conformance quartz_pillar->cut_sandstone
- b021 townhouses: palette conformance bricks->smooth_sandstone
- b023 townhouses: palette conformance bricks->smooth_sandstone

## Saffron

Guide heights: ordinary buildings up to 70; landmarks: Silph 80.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | office | 9 | 45 | 827 → 0 | 0.3 |
| b002 | office | 8 | 40 | 656 → 0 | 0.0 |
| b003 | office | 12 | 60 | 1066 → 0 | 0.0 |
| b004 | apartments | 16 | 64 | 315 → 0 | 0.1 |
| b005 | shopflat | 3 | 12 | 278 → 0 | 0.5 |
| b006 | townhouses | 2 | 8 | 71 → 0 | 0.0 |
| b007 | cafe | 3 | 12 | 183 → 0 | 1.3 |
| b008 | apartments | 12 | 48 | 351 → 0 | 0.2 |
| b009 | apartments | 13 | 52 | 357 → 0 | 0.1 |
| b010 | office | 8 | 40 | 675 → 0 | 0.0 |
| b011 | townhouses | 3 | 12 | 77 → 0 | 0.0 |
| b012 | shopflat | 2 | 8 | 285 → 0 | 0.7 |
| b013 | shopflat | 2 | 8 | 279 → 0 | 0.6 |
| b014 | office | 10 | 50 | 843 → 0 | 0.3 |
| b015 | small_office | 5 | 20 | 19 → 0 | 0.0 |
| b016 | townhouses | 2 | 8 | 78 → 0 | 0.0 |
| b017 | townhouses | 2 | 8 | 48 → 0 | 0.0 |
| b018 | office | 13 | 65 | 1082 → 0 | 0.0 |
| b019 | apartments | 6 | 24 | 167 → 0 | 0.3 |
| b020 | apartments | 13 | 52 | 265 → 0 | 0.1 |
| b021 | shopflat | 3 | 12 | 261 → 0 | 0.5 |
| b022 | cafe | 2 | 8 | 183 → 0 | 1.7 |
| b023 | small_office | 5 | 20 | 11 → 0 | 0.0 |
| b024 | shopflat | 3 | 12 | 231 → 0 | 0.6 |
| b025 | apartments | 12 | 48 | 246 → 0 | 0.1 |
| b026 | apartments | 16 | 64 | 286 → 0 | 0.1 |
| b027 | office | 13 | 65 | 985 → 0 | 0.0 |
| b028 | apartments | 6 | 24 | 142 → 0 | 0.2 |
| b029 | apartments | 16 | 64 | 408 → 0 | 0.1 |
| b030 | apartments | 7 | 28 | 286 → 0 | 0.3 |

Specials:

- S1 Silph Co. (custom): placeholder: park: court
- S2 Saffron Gym (cobbleverse:sabrina): placeholder: lawn (gym base)
- S3 Fighting Dojo (custom): placeholder: fountain
- S4 Magnet Train Station (custom): placeholder: court
- S5 Copycat's house (lowrise): placeholder: playground
- S6 Poke Mart (cobbleregions:pokemart): lot
- S7 Pokemon Center (cobbleregions:pokecenter): lot
- S8 Mr. Psychic's house (lowrise): placeholder: playground

Fixes applied:

- b001 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b002 office: palette conformance quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b003 office: palette conformance quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b004 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, green_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b005 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b006 townhouses: palette conformance bricks->smooth_sandstone, deepslate_tile_slab->mossy_stone_brick_slab, smooth_quartz_slab->smooth_sandstone_slab
- b007 cafe: palette conformance polished_diorite->brown_terracotta, purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b008 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b009 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b010 office: palette conformance quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b011 townhouses: palette conformance bricks->smooth_sandstone, deepslate_tile_slab->mossy_stone_brick_slab, smooth_quartz_slab->smooth_sandstone_slab
- b012 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_wool->brown_terracotta
- b013 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_wool->brown_terracotta
- b014 office: palette conformance gray_concrete->smooth_sandstone, quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, yellow_concrete->purple_concrete
- b015 small_office: palette conformance smooth_quartz_slab->smooth_sandstone_slab
- b016 townhouses: palette conformance bricks->smooth_sandstone, deepslate_tile_slab->mossy_stone_brick_slab, smooth_quartz_slab->smooth_sandstone_slab
- b017 townhouses: palette conformance bricks->smooth_sandstone, smooth_quartz_slab->smooth_sandstone_slab
- b018 office: palette conformance quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b019 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, green_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b020 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, green_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b021 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b022 cafe: palette conformance polished_diorite->brown_terracotta, purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b023 small_office: palette conformance smooth_quartz_slab->smooth_sandstone_slab
- b024 shopflat: palette conformance purple_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_wool->brown_terracotta
- b025 apartments: palette conformance bricks->smooth_sandstone, green_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b026 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b027 office: palette conformance quartz_pillar->brown_terracotta, smooth_quartz_slab->smooth_sandstone_slab
- b028 apartments: palette conformance bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b029 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, green_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta
- b030 apartments: palette conformance blue_wool->purple_concrete, bricks->smooth_sandstone, brown_wool->purple_concrete, smooth_quartz_slab->smooth_sandstone_slab, spruce_planks->smooth_sandstone, spruce_slab->smooth_sandstone_slab, stripped_spruce_wood->smooth_sandstone, white_concrete->smooth_sandstone, white_wool->brown_terracotta

## Slateport

Guide heights: ordinary buildings up to 18; landmarks: Museum 20.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b002 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b003 | cafe | 3 | 12 | 89 → 0 | 4.5 |
| b004 | townhouses | 3 | 12 | 16 → 0 | 0.0 |
| b005 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b006 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b007 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b008 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b009 | shopflat | 3 | 12 | 24 → 0 | 1.1 |
| b010 | small_office | 3 | 12 | 73 → 0 | 1.1 |
| b011 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b012 | townhouses | 2 | 8 | 9 → 0 | 0.0 |
| b013 | cafe | 1 | 4 | 91 → 0 | 6.7 |
| b014 | townhouses | 2 | 8 | 15 → 0 | 0.0 |
| b015 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b016 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b017 | townhouses | 2 | 8 | 16 → 0 | 0.0 |
| b018 | shopflat | 3 | 12 | 0 → 0 | 1.0 |
| b019 | cafe | 3 | 12 | 91 → 0 | 5.0 |
| b020 | townhouses | 2 | 8 | 12 → 0 | 0.0 |

Specials:

- S1 Contest Hall (custom): placeholder: community
- S2 Name Rater (lowrise): placeholder: pond
- S3 Pokemon Fan Club (lowrise): kit:cafe (1 floors)
- S4 Slateport Market (custom): placeholder: park: rose+dogrun
- S5 Pokemon Center (cobbleregions:pokecenter): lot
- S6 Poke Mart (cobbleregions:pokemart): lot
- S7 Oceanic Museum (custom): placeholder: pond
- S8 Stern's Shipyard (custom): placeholder: meadow
- S9 Harbour terminal (custom): placeholder: community
- S10 Ferry pier (custom): placeholder: boardwalk
- S11 Statue pier (custom): placeholder: boardwalk

Fixes applied:

- b002 townhouses: palette conformance bricks->white_terracotta
- b003 cafe: palette conformance polished_diorite->spruce_planks
- b004 townhouses: palette conformance bricks->white_terracotta
- b005 townhouses: palette conformance bricks->white_terracotta
- b007 townhouses: palette conformance bricks->white_terracotta
- b009 shopflat: palette conformance stripped_spruce_wood->white_terracotta
- b010 small_office: palette conformance gray_concrete->white_terracotta, white_concrete->white_terracotta, yellow_concrete->red_concrete
- b011 townhouses: palette conformance bricks->white_terracotta
- b012 townhouses: palette conformance bricks->white_terracotta
- b013 cafe: palette conformance polished_diorite->spruce_planks
- b014 townhouses: palette conformance bricks->white_terracotta
- b015 townhouses: palette conformance bricks->white_terracotta
- b016 townhouses: palette conformance bricks->white_terracotta
- b017 townhouses: palette conformance bricks->white_terracotta
- b019 cafe: palette conformance polished_diorite->spruce_planks
- b020 townhouses: palette conformance bricks->white_terracotta

## Veilstone

Guide heights: ordinary buildings up to 20; landmarks: Galactic HQ 53, Department Store 48.

| Lot | Design | Floors | Roof y | Violations before → after | Bright % |
|---|---|---|---|---|---|
| b001 | townhouses | 2 | 8 | 20 → 0 | 0.0 |
| b002 | cafe | 2 | 8 | 136 → 0 | 1.4 |
| b003 | small_office | 4 | 16 | 0 → 0 | 0.0 |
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
| b015 | townhouses | 2 | 8 | 12 → 0 | 0.0 |
| b016 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b017 | cafe | 3 | 12 | 176 → 0 | 1.1 |
| b018 | cafe | 3 | 12 | 117 → 0 | 1.2 |
| b019 | shopflat | 2 | 8 | 25 → 0 | 0.7 |
| b020 | townhouses | 3 | 12 | 12 → 0 | 0.0 |
| b021 | shopflat | 3 | 12 | 101 → 0 | 0.6 |
| b022 | shopflat | 3 | 12 | 24 → 0 | 0.5 |
| b023 | apartments | 4 | 16 | 254 → 0 | 0.3 |
| b024 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b025 | cafe | 2 | 8 | 158 → 0 | 1.6 |
| b026 | townhouses | 3 | 12 | 9 → 0 | 0.0 |
| b027 | shopflat | 3 | 12 | 20 → 0 | 0.6 |
| b028 | small_office | 3 | 12 | 0 → 0 | 0.0 |
| b029 | shopflat | 3 | 12 | 22 → 0 | 0.5 |
| b030 | shopflat | 3 | 12 | 22 → 0 | 0.6 |
| b031 | cafe | 2 | 8 | 193 → 0 | 1.7 |
| b032 | shopflat | 2 | 8 | 21 → 0 | 0.6 |
| b033 | shopflat | 3 | 12 | 22 → 0 | 0.6 |

Specials:

- S1 Team Galactic HQ (cobbleverse:team_galactic_hq): placeholder: park: fountain_wall+zen
- S2 Galactic Warehouse (custom): placeholder: park: zen
- S3 Veilstone Gym (cobbleverse:marzia): placeholder: lawn (gym base)
- S4 Veilstone Department Store (custom): dept_mart (6 floors, 10 merchants)
- S5 Pokemon Center (cobbleregions:pokecenter): lot
- S6 Game Corner (custom): placeholder: lawn
- S7 Prize Exchange (lowrise): placeholder: fountain
- S8 Massage Girl's house (lowrise): placeholder: fountain
- S9 Meteorite garden (custom): designed park

Fixes applied:

- b001 townhouses: palette conformance bricks->stone
- b002 cafe: palette conformance polished_diorite->cobblestone, white_wool->cobblestone, yellow_wool->blue_concrete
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
- b015 townhouses: palette conformance bricks->stone
- b017 cafe: palette conformance polished_diorite->cobblestone, red_wool->blue_concrete, white_wool->cobblestone
- b018 cafe: palette conformance polished_diorite->cobblestone, red_wool->blue_concrete, white_wool->cobblestone
- b019 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
- b020 townhouses: palette conformance bricks->stone
- b021 shopflat: palette conformance red_wool->blue_concrete, spruce_planks->stone, spruce_slab->stone_slab, stripped_spruce_wood->stone, white_wool->cobblestone
- b022 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
- b023 apartments: palette conformance bricks->stone, green_wool->blue_concrete, polished_andesite->stone, smooth_quartz_slab->cobblestone_slab, spruce_planks->stone, spruce_slab->stone_slab, stripped_spruce_wood->stone, white_concrete->stone, white_wool->cobblestone
- b024 townhouses: palette conformance bricks->stone
- b025 cafe: palette conformance blue_wool->blue_concrete, polished_diorite->cobblestone, white_wool->cobblestone
- b026 townhouses: palette conformance bricks->stone
- b027 shopflat: palette conformance blue_wool->blue_concrete, white_wool->cobblestone
- b029 shopflat: palette conformance white_wool->cobblestone, yellow_wool->blue_concrete
- b030 shopflat: palette conformance blue_wool->blue_concrete, white_wool->cobblestone
- b031 cafe: palette conformance polished_diorite->cobblestone, red_wool->blue_concrete, white_wool->cobblestone
- b032 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
- b033 shopflat: palette conformance red_wool->blue_concrete, white_wool->cobblestone
