# Where biomes sit in Minecraft (Terralith 2.5 + vanilla)

Generated from Terralith's `data/minecraft/dimension/overworld.json` (the biome list COBBLEVERSE worlds use), surface
entries only. **Share** is the share of land a biome gets when random climates (normal, sd 0.45) take the nearest biome
as the game does: a proxy for how common it is in a normal world (under 0.5% is a small, uncommon biome; 0 means it
only wins in rare corners). The bands are the widest ranges it is listed for:
temperature, humidity, how far inland (continentalness) and terrain (erosion: low = mountainous, high = flat).
"replaced": COBBLEVERSE's biome_replacer swaps it out, so the map cannot use it.

| Biome | Share % | Temperature | Humidity | Inland | Terrain | |
|---|---|---|---|---|---|---|
| minecraft:plains | 3.02 | cold–temperate | arid–dry | sea–far inland | peaks–flat/wet |  |
| terralith:steppe | 2.87 | cold–temperate | arid–dry | mid inland–far inland | rolling |  |
| terralith:temperate_highlands | 2.74 | cold–temperate | arid–wet | sea–far inland | peaks–rolling |  |
| terralith:yellowstone | 2.56 | cold | medium–humid | near inland–far inland | peaks–hills | replaced |
| minecraft:forest | 2.52 | cold–warm | medium | sea–far inland | peaks–flat/wet |  |
| terralith:forested_highlands | 2.51 | cold–temperate | arid–wet | sea–far inland | peaks–rolling |  |
| terralith:glacial_chasm | 2.36 | frozen | arid–wet | mid inland–far inland | rolling–flat/wet |  |
| terralith:highlands | 2.26 | cold–temperate | dry–medium | mid inland–far inland | rolling | replaced |
| minecraft:desert | 2.26 | hot | arid–wet | sea–far inland | high hills–flat/wet |  |
| terralith:arid_highlands | 2.22 | warm | arid–medium | mid inland–far inland | rolling |  |
| minecraft:dark_forest | 2.21 | cold–temperate | wet | sea–far inland | peaks–flat/wet |  |
| terralith:alpine_highlands | 2.15 | cold–temperate | arid–humid | sea–far inland | peaks–rolling |  |
| terralith:brushland | 2.11 | warm | medium–humid | sea–far inland | peaks–flat/wet |  |
| terralith:siberian_taiga | 2.08 | frozen–cold | wet | sea–far inland | peaks–flat/wet |  |
| minecraft:swamp | 1.83 | cold–temperate | medium–wet | sea–far inland | hills–flat/wet |  |
| minecraft:badlands | 1.80 | hot | arid–wet | sea–far inland | peaks–hills |  |
| minecraft:taiga | 1.77 | cold–temperate | humid–wet | sea–far inland | peaks–flat/wet |  |
| terralith:shrubland | 1.61 | cold–warm | arid–humid | sea–far inland | peaks–flat/wet |  |
| terralith:sakura_grove | 1.61 | cold–temperate | wet | sea–far inland | peaks–flat/wet |  |
| minecraft:savanna | 1.61 | warm | arid–dry | sea–far inland | peaks–flat/wet |  |
| terralith:snowy_badlands | 1.61 | frozen | arid–dry | sea–far inland | peaks–flat/wet |  |
| minecraft:snowy_taiga | 1.60 | frozen | medium–wet | sea–far inland | peaks–flat/wet |  |
| terralith:hot_shrubland | 1.58 | warm | arid–humid | sea–far inland | peaks–flat/wet |  |
| minecraft:savanna_plateau | 1.52 | warm | arid–dry | sea–far inland | peaks–hills |  |
| minecraft:snowy_plains | 1.49 | frozen | arid–medium | sea–far inland | peaks–flat/wet |  |
| terralith:savanna_badlands | 1.32 | warm | arid–medium | sea–far inland | peaks–flat/wet | replaced |
| terralith:rocky_jungle | 1.31 | warm | humid–wet | near inland–far inland | peaks–rolling |  |
| minecraft:sparse_jungle | 1.30 | warm | humid–wet | sea–far inland | peaks–flat/wet |  |
| terralith:rocky_mountains | 1.30 | cold–temperate | arid–wet | near inland–far inland | peaks–mountains |  |
| terralith:bryce_canyon | 1.24 | hot | wet | sea–far inland | peaks–hills |  |
| terralith:sandstone_valley | 1.24 | hot | arid–wet | mid inland–far inland | rolling–flat/wet |  |
| minecraft:snowy_slopes | 1.24 | frozen–temperate | arid–medium | sea–far inland | peaks–mountains |  |
| terralith:orchid_swamp | 1.18 | cold–temperate | arid–dry | sea–far inland | hills–flat/wet |  |
| minecraft:mangrove_swamp | 1.16 | warm | arid–wet | sea–far inland | hills–flat/wet |  |
| terralith:ice_marsh | 1.15 | frozen | arid–wet | sea–far inland | high hills–flat/wet |  |
| terralith:fractured_savanna | 1.13 | cold–warm | arid–dry | mid inland–far inland | flat/wet | replaced |
| terralith:jungle_mountains | 1.02 | cold–warm | medium–wet | mid inland–far inland | flat/wet | replaced |
| terralith:amethyst_rainforest | 1.02 | warm | wet | sea–far inland | peaks–flat/wet |  |
| minecraft:windswept_savanna | 1.01 | cold–hot | arid–humid | sea–far inland | rolling–flat/wet |  |
| minecraft:old_growth_pine_taiga | 1.01 | cold–temperate | humid–wet | sea–far inland | peaks–flat/wet |  |
| minecraft:cherry_grove | 1.00 | cold–temperate | arid–dry | mid inland–far inland | mountains–hills |  |
| minecraft:old_growth_spruce_taiga | 0.99 | cold–temperate | humid–wet | sea–far inland | peaks–flat/wet |  |
| minecraft:jungle | 0.99 | warm | humid–wet | sea–far inland | peaks–flat/wet |  |
| minecraft:eroded_badlands | 0.97 | hot | arid–dry | sea–far inland | peaks–hills |  |
| terralith:shield | 0.94 | cold | dry | sea–far inland | peaks–hills |  |
| terralith:moonlight_grove | 0.94 | cold | wet | sea–far inland | peaks–flat/wet |  |
| terralith:wintry_forest | 0.90 | frozen | medium–wet | sea–far inland | peaks–flat/wet |  |
| minecraft:meadow | 0.90 | cold–temperate | arid–dry | mid inland–far inland | mountains–hills |  |
| terralith:stony_spires | 0.86 | cold–warm | medium–wet | mid inland–far inland | peaks–flat/wet | replaced |
| minecraft:wooded_badlands | 0.84 | hot | humid–wet | sea–far inland | peaks–hills |  |
| terralith:cold_shrubland | 0.83 | frozen–cold | arid–dry | sea–far inland | peaks–flat/wet |  |
| minecraft:grove | 0.77 | frozen–temperate | medium–wet | sea–far inland | peaks–mountains |  |
| minecraft:ice_spikes | 0.72 | frozen | arid | sea–far inland | high hills–rolling |  |
| terralith:gravel_desert | 0.71 | frozen | arid–medium | sea–far inland | peaks–flat/wet | replaced |
| terralith:desert_oasis | 0.71 | hot | medium–wet | sea–far inland | rolling–flat/wet |  |
| terralith:moonlight_valley | 0.69 | cold | dry | mid inland–far inland | rolling–flat/wet |  |
| terralith:wintry_lowlands | 0.66 | frozen | medium–wet | mid inland–far inland | rolling |  |
| minecraft:frozen_peaks | 0.66 | frozen–temperate | arid–wet | near inland–far inland | peaks–mountains |  |
| minecraft:old_growth_birch_forest | 0.65 | cold–temperate | medium–humid | sea–far inland | peaks–flat/wet |  |
| terralith:haze_mountain | 0.65 | cold–warm | medium–wet | far inland | flat/wet | replaced |
| terralith:windswept_spires | 0.64 | cold | arid–wet | mid inland | flat/wet | replaced |
| terralith:birch_taiga | 0.56 | cold–temperate | medium–humid | sea–far inland | peaks–mountains |  |
| minecraft:jagged_peaks | 0.55 | cold–temperate | arid–wet | near inland–far inland | peaks–mountains |  |
| minecraft:bamboo_jungle | 0.55 | warm | wet | sea–far inland | peaks–flat/wet |  |
| terralith:blooming_plateau | 0.55 | cold–temperate | dry–medium | mid inland–far inland | rolling–flat/wet |  |
| minecraft:windswept_hills | 0.52 | frozen–cold | arid–humid | sea–far inland | rolling–flat/wet |  |
| terralith:sakura_valley | 0.52 | cold–warm | wet | mid inland–far inland | rolling–flat/wet |  |
| terralith:lavender_valley | 0.49 | cold–temperate | humid–wet | mid inland–far inland | rolling–flat/wet |  |
| terralith:ancient_sands | 0.49 | hot | arid | mid inland–far inland | rolling |  |
| terralith:tropical_jungle | 0.47 | warm | humid–wet | sea–far inland | peaks–hills | replaced |
| terralith:volcanic_peaks | 0.46 | warm | arid–wet | near inland–far inland | peaks–mountains |  |
| terralith:alpine_grove | 0.44 | frozen–temperate | arid–wet | near inland–far inland | peaks–mountains |  |
| terralith:desert_spires | 0.44 | hot | arid–wet | mid inland | flat/wet | replaced |
| minecraft:windswept_forest | 0.43 | frozen–hot | medium–wet | sea–far inland | rolling–flat/wet |  |
| terralith:yosemite_cliffs | 0.42 | cold–temperate | arid | mid inland–far inland | rolling–flat/wet |  |
| terralith:cloud_forest | 0.41 | cold | humid–wet | far inland | flat/wet |  |
| minecraft:stony_peaks | 0.40 | warm | arid–wet | near inland–far inland | peaks–mountains |  |
| terralith:blooming_valley | 0.39 | cold–temperate | dry–medium | mid inland–far inland | rolling–flat/wet |  |
| terralith:red_oasis | 0.35 | hot | arid–wet | far inland | hills |  |
| terralith:lush_desert | 0.34 | hot | medium–wet | mid inland–far inland | rolling |  |
| minecraft:windswept_gravelly_hills | 0.33 | frozen–cold | arid–medium | sea–far inland | rolling–flat/wet |  |
| minecraft:sunflower_plains | 0.32 | cold–temperate | arid–dry | sea–far inland | peaks–flat/wet |  |
| terralith:white_mesa | 0.31 | warm | arid–dry | near inland–far inland | peaks–flat/wet | replaced |
| minecraft:birch_forest | 0.30 | cold–temperate | humid | sea–near inland | high hills–flat/wet |  |
| terralith:yosemite_lowlands | 0.28 | cold–temperate | arid | mid inland–far inland | rolling–flat/wet |  |
| terralith:scarlet_mountains | 0.26 | frozen | arid–wet | near inland–far inland | peaks–mountains | replaced |
| minecraft:flower_forest | 0.23 | cold–temperate | arid | sea–near inland | high hills–flat/wet |  |
| terralith:painted_mountains | 0.23 | hot | arid–dry | near inland–far inland | peaks–mountains | replaced |
| terralith:desert_canyon | 0.23 | hot | dry–wet | mid inland–far inland | rolling |  |
| terralith:volcanic_crater | 0.22 | warm | arid–wet | near inland–far inland | peaks–mountains |  |
| terralith:valley_clearing | 0.21 | cold–temperate | arid–humid | mid inland–far inland | peaks–mountains |  |
| terralith:amethyst_canyon | 0.21 | warm | wet | mid inland–far inland | rolling–flat/wet |  |
| terralith:caldera | 0.20 | cold | arid–humid | near inland–far inland | peaks–mountains |  |
| terralith:lush_valley | 0.20 | cold | humid | mid inland–far inland | rolling–flat/wet |  |
| terralith:snowy_cherry_grove | 0.20 | frozen | arid–dry | mid inland–far inland | mountains–hills |  |
| terralith:savanna_slopes | 0.17 | warm | arid–dry | near inland–far inland | peaks–mountains |  |
| terralith:lavender_forest | 0.15 | cold | wet | sea–near inland | high hills–flat/wet |  |
| terralith:ashen_savanna | 0.14 | warm | dry–medium | near inland–far inland | peaks–mountains |  |
| terralith:snowy_shield | 0.10 | cold | dry | near inland–far inland | peaks–mountains |  |
| terralith:emerald_peaks | 0.09 | frozen | humid–wet | near inland–far inland | peaks–mountains | replaced |
| terralith:rocky_shrubland | 0.09 | frozen | arid | mid inland–far inland | rolling | replaced |
| terralith:shield_clearing | 0.05 | cold | dry | mid inland–far inland | peaks–mountains | replaced |
| terralith:snowy_maple_forest | 0.05 | cold | arid | near inland–far inland | peaks–mountains | replaced |
| terralith:siberian_grove | 0.05 | cold | wet | near inland–far inland | peaks–mountains |  |
| terralith:mirage_isles | 0.00 | frozen–temperate | arid–wet | sea | mountains–high hills |  |
| terralith:warped_mesa | 0.00 | warm–hot | arid–wet | sea | mountains–high hills | replaced |
| minecraft:mushroom_fields | 0.00 | frozen–hot | arid–wet | sea | rolling |  |
| terralith:alpha_islands_winter | 0.00 | frozen | arid–wet | sea | flat/wet | replaced |
| terralith:alpha_islands | 0.00 | cold–hot | arid–wet | sea | flat/wet | replaced |
| terralith:frozen_cliffs | 0.00 | frozen | arid–wet | sea–coast | peaks–mountains | replaced |
| terralith:white_cliffs | 0.00 | cold | arid–wet | sea–coast | peaks–mountains |  |
| minecraft:stony_shore | 0.00 | frozen–warm | arid–wet | sea–coast | peaks–high hills |  |
| terralith:basalt_cliffs | 0.00 | warm | arid–wet | sea–coast | peaks–mountains | replaced |
| terralith:granite_cliffs | 0.00 | warm–hot | arid–wet | sea–coast | peaks–high hills | replaced |
| minecraft:snowy_beach | 0.00 | frozen | arid–wet | sea–coast | high hills–flat/wet |  |
| minecraft:beach | 0.00 | cold–warm | arid–wet | sea–coast | high hills–flat/wet |  |
| terralith:gravel_beach | 0.00 | cold–warm | arid–wet | sea–coast | high hills–hills |  |
| terralith:skylands_winter | 0.00 | cold | medium | sea | hills |  |
| terralith:skylands_autumn | 0.00 | cold–temperate | dry | sea | hills |  |
| terralith:skylands_spring | 0.00 | cold–temperate | humid | sea | hills |  |
| terralith:skylands_summer | 0.00 | warm | medium | sea | hills |  |
