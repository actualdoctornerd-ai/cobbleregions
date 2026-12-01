# Prompt: find Pokémon region maps and turn them into Cobble Regions matrices

Copy everything below the line into a new agent session (one that can browse the web and edit files in the Cobble Regions project folder).

---

## Goal

I'm building a Minecraft world (Fabric 1.21.1, the COBBLEVERSE Cobblemon modpack, with **Terralith** generating the terrain) where an endless ocean surrounds landmasses shaped like the Pokémon regions. Each landmass comes from a text matrix of biome codes, read by my mod **Cobble Regions** (in the Cobble Regions project folder; read its `README.md` first).

The shape of the world:
- **Each region is one big island, about 10,000 × 10,000 blocks**, separated from the others by **at least 2,000 blocks of open ocean**.
- Small islands and floating sky islands in the open ocean are handled by Cobble Regions; you only draw each region's own islands (Sevii, Whirl Islands, etc.).
- Each region's biomes follow the region. **Terralith** (required) generates the actual terrain, so Terralith's biomes are available and encouraged.
- Towns and cities sit on flat, cleared ground. Each one is a village from **the pack's own village generation** (in COBBLEVERSE these are often custom Cobblemon villages), sized to the town, with its gym building in place of one of the houses. Big cities get the large village with the department-store Pokémart. Without COBBLEVERSE they're plain vanilla villages.
- Routes run between towns as **roads about 10+ blocks wide** that blend into the land and suit the biome. Cave routes tunnel through the mountains they cross in the games.
- Legendary and special structures are **near** their town (not inside it unless the games put them inside), or exactly where the map shows them.
- **Structures:**
  - The only villages are the towns you place; random villages are switched off everywhere.
  - Everything else (ruins, temples, legendary shrines, other mods' buildings) generates normally under the pack's usual rules, **except**:
    - **legendary** structures your maps place (a legendary site on your map won't also spawn at random elsewhere; gyms and other placed buildings can still also appear at random);
    - nothing random lands on a road or inside a town.
  - Cobble Regions enforces all of this automatically from your files; you don't write ban rules.

Your job has two parts:

1. **Research.** For at least the first five regions (**Kanto, Johto, Hoenn, Sinnoh, Unova**), find a *variety* of maps. Kalos, Alola, Galar, Paldea and Hisui are welcome extras once the five are done.
2. **Conversion.** For each of the five regions, pick the map best suited to terrain and draft:
   - a **biome matrix**: the land shape and biomes;
   - a **features overlay**: where the towns/cities, routes, cave routes and landmarks are;
   - a **places file**: each town's village type and gym, each route's path and surface, each cave route's path and entrances.

Cobble Regions already reads all of these formats and builds the world from them, so follow them precisely:
- it flattens towns and places their villages, with the gym swapped in for a building;
- it grades and paints roads to suit the biome;
- it carves cave tunnels;
- it places landmarks and applies the structure bans.

You produce the **data**; don't try to solve the Minecraft-side mechanics. See `docs/examples/example_island/example_island*` for a small worked example of all three files.

## Part 1: research

For each region, find **at least 4 maps of different kinds**, for example:

- official in-game maps, and how they differ between versions (e.g. Kanto in Red/Blue vs FireRed/LeafGreen vs Let's Go; Hoenn in R/S/E vs ORAS; Sinnoh in DPPt vs BDSP; Johto in GSC vs HGSS);
- official artwork or guidebook maps;
- anime or manga (Pokémon Adventures) maps;
- fan-made "realistic", geographic, topographic or satellite-style maps that show coastlines, mountains, forests and rivers;
- the real-world geography each region is based on (Kantō, Kansai, Kyūshū, Hokkaidō, New York City area), useful for proportions and for terrain the game maps leave out.

Route-by-route maps or walkthrough pages are useful too: they show which towns connect, which routes are caves, and what each route looks like.

For each map, record:

| Field | What to write |
|---|---|
| URL | Direct link to the page (and to the image if separate) |
| Source / creator | Site, artist or game, with a link to the creator's page for fan art |
| Kind | in-game / official art / anime / fan realistic / real-world |
| Coverage | Whole region? Includes islands (Sevii, Battle Frontier, Whirl Islands, Fight Area...)? |
| Orientation | Is north up? Any skew or perspective? |
| Detail for terrain | Can you tell sea vs land, mountains, forests, deserts, snow, lakes, rivers, routes, caves? |
| Resolution | Approximate pixel size |
| Usage notes | License or terms if stated. Fan art: note if the artist forbids reuse. |

Rules:
- **Link, don't rehost.** Don't save other people's images into the project. Viewing them to draw a matrix is fine; the matrix is my own derived layout for a private world. Never copy long text passages.
- The matrices are big (about 125 × 125 cells), so you may download the map you picked into a temporary folder **outside the project** (e.g. `%TEMP%\region-maps\`) and write a script that samples it into a first-draft grid. Then correct the grid by hand. Delete the downloads when you're done.
- Prefer sources that clearly credit the artist. Skip obviously reposted or stolen art.
- If a site is down or blocks you, note it and move on.

Write the research to `regions/<region>/sources.md` in the project folder (one file per region, lowercase folder names). End each with a short **pick**: which map you'll convert and why.

## Part 2: conversion

### Biome matrix format (summary, the README has the full spec)

- Plain text, one row per line, cells separated by spaces. **Row 1 = north, column 1 = west.**
- One cell = `cellSize` blocks. Use **80** (5 × 5 chunks; see Size and scale).
- Built-in codes: `.` ocean, `~` land with natural biomes, `_` leave to vanilla.
- Every other code goes in the `legend`: `"P": "minecraft:plains"`, or with a height, `"M": {"biome": "minecraft:jagged_peaks", "height": 0.9}`. Height is continentalness: about -0.1 low coast, 0.1 lowland, 0.4 hills, 0.8+ mountains.
- **Mountains need low erosion as well as height** to actually rise. Codes with `height` ≥ 0.75 get mountain erosion automatically. You can set it yourself with `"erosion"` (about -0.8 sharp peaks, -0.4 rugged hills, 0.5 flat), e.g. `{"biome": "terralith:rocky_mountains", "height": 0.85, "erosion": -0.8}`.
- A **cave route needs a real mountain over it**: make the mountain cells it runs under `height` ≥ 0.75, and the mountain at least 3 cells wide across the tunnel. Otherwise the tunnel ends up in open air and only shows as a gap.
- `#` starts a comment line.
- Don't use the `&STRUCTURE` cell syntax for gyms, villages or landmarks; those go in the places file.

### Size and scale

- **cellSize 80** (one tile = 5 × 5 chunks). Each region's island is about **10,000 blocks across its longest side**, so the land spans about **125 cells**. Keep the region's proportions: a tall, narrow region is ~125 cells tall and narrower.
- Add **3 rows/columns of `.` ocean** around the land so the coast is smooth.
- Towns and cities need room: **a small town is 2×2 cells (160 blocks), a city 3×3 (240), a big city (Celadon, Goldenrod, Lilycove, Jubilife, Castelia...) 4×4 (320).**
- Keep at least 2 route cells between neighbouring towns so they don't merge, even where the games put them right next to each other.
- A route is drawn **1 cell wide** in the matrix. That cell is the corridor (80 blocks); Cobble Regions lays the actual road, about 10–16 blocks wide, along the corridor's centre line.
- Water routes (e.g. Kanto Routes 19–21, Hoenn's sea routes) are `.` ocean cells.
- Lakes and inland seas: use `.` cells inside the land.
- Rivers come from natural generation, so don't draw them. If a river is a feature of a route in the games, mention it in the notes.
- Small islands should be at least 2×2 cells, or they may vanish under coast smoothing.

### Biomes you may use

Terralith generates the terrain. COBBLEVERSE's biome_replacer config swaps some Terralith biomes for vanilla ones, so use **only** these, which survive in the pack. Cobble Regions logs an error and keeps the natural biome for anything else.

- **Terralith** (`terralith:`): alpine_grove, alpine_highlands, amethyst_canyon, amethyst_rainforest, ancient_sands, arid_highlands, ashen_savanna, birch_taiga, blooming_plateau, blooming_valley, brushland, bryce_canyon, caldera, cloud_forest, cold_shrubland, desert_canyon, desert_oasis, forested_highlands, glacial_chasm, gravel_beach, hot_shrubland, ice_marsh, lavender_forest, lavender_valley, lush_desert, lush_valley, mirage_isles, moonlight_grove, moonlight_valley, orchid_swamp, red_oasis, rocky_jungle, rocky_mountains, sakura_grove, sakura_valley, sandstone_valley, savanna_slopes, shield, shrubland, siberian_grove, siberian_taiga, snowy_badlands, snowy_cherry_grove, snowy_shield, steppe, temperate_highlands, valley_clearing, volcanic_crater, volcanic_peaks, white_cliffs, wintry_forest, wintry_lowlands, yosemite_cliffs, yosemite_lowlands.
- **Vanilla** (`minecraft:`): badlands, bamboo_jungle, birch_forest, cherry_grove, dark_forest, desert, eroded_badlands, flower_forest, forest, frozen_peaks, grove, ice_spikes, jagged_peaks, jungle, mangrove_swamp, meadow, mushroom_fields, old_growth_birch_forest, old_growth_pine_taiga, old_growth_spruce_taiga, plains, savanna, savanna_plateau, snowy_plains, snowy_slopes, snowy_taiga, sparse_jungle, stony_peaks, sunflower_plains, swamp, taiga, windswept_forest, windswept_gravelly_hills, windswept_hills, windswept_savanna, wooded_badlands.
- **Not available** (replaced by the pack): Terralith's alpha_islands, basalt_cliffs, desert_spires, emerald_peaks, fractured_savanna, frozen_cliffs, granite_cliffs, gravel_desert, haze_mountain, highlands, jungle_mountains, painted_mountains, rocky_shrubland, savanna_badlands, scarlet_mountains, shield_clearing, skylands_*, snowy_maple_forest, stony_spires, tropical_jungle, warped_mesa, white_mesa, windswept_spires, yellowstone.
- Look up what a Terralith biome looks like on the Terralith wiki before using it; say which ones you chose and why.

Suggested feel (use your judgement from the maps):
- **Kanto:** temperate. Plains and forest, mountains for Mt. Moon and Victory Road (e.g. rocky_mountains, alpine_highlands), Cinnabar volcanic (volcanic_peaks / volcanic_crater).
- **Johto:** temperate with cherry and forest (sakura_grove, sakura_valley). Ilex Forest = dark_forest or moonlight_grove; Ice Path and Mt. Silver = snowy peaks.
- **Hoenn:** tropical, lots of sea. Jungle and rocky_jungle; desert/ancient_sands for Route 111; volcanic_peaks / ashen_savanna for Mt. Chimney and Route 113.
- **Sinnoh:** cold north. Mt. Coronet as a jagged_peaks / rocky_mountains spine, with siberian_taiga / wintry_forest / snowy_plains north of it.
- **Unova:** mixed. Desert for the Desert Resort, swamp around Routes 13/14, a city cluster for Castelia.

### Town ground

- Town and city cells must be **flat and open**. Give their legend code a low, fixed height (about `0.05`–`0.15`) and a flat biome a village can stand in, e.g. plains, meadow, sunflower_plains, desert, savanna, snowy_plains, taiga, or Terralith's valley_clearing, lush_valley, blooming_valley, shrubland, steppe.
- If the game puts a town in a forest or the mountains (e.g. Fortree, Eterna, Snowpoint), make the town cells a clearing biome and surround them with the forest or mountain biome.
- Use separate legend codes for town ground (e.g. `t` = flat plains town ground, `td` = flat desert town ground), so it's clear which cells are towns.

### Features overlay (`<region>.features.txt`)

The same size as the biome matrix (same rows and columns), one token per cell, separated by spaces:

| Token | Meaning |
|---|---|
| `.` | nothing special |
| `T` | town or city footprint. Flattened, gets the town's village; random structures banned. |
| `R` | land route / road. Random structures banned. |
| `C` | cave route: the tunnel runs under this cell. Use it for the mountain cells the tunnel passes through. |
| `E` | cave route entrance, where the tunnel opens onto a route or town |
| `W` | water route (optional, on `.` ocean cells), for future buoys or docks |
| `L` | landmark site (legendary shrine, tower, special building). Only that landmark's structure spawns there. |

### Places file (`<region>.places.json`)

```json
{
  "towns": [
    {
      "name": "Pewter City",
      "kind": "city",
      "cells": [[12, 8], [12, 9], [13, 8], [13, 9]],
      "center": [12, 8],
      "village": ["set:minecraft:villages"],
      "gym": "cobbleverse:brock",
      "gymLeader": "Brock (Rock)",
      "buildings": [],
      "nearby": [],
      "allow": [],
      "notes": "Museum on the north side in the games"
    }
  ],
  "routes": [
    {
      "name": "Route 3",
      "kind": "road",
      "path": [[12, 10], [12, 11], [11, 12], [11, 13]],
      "from": "Pewter City",
      "to": "Mt. Moon (west entrance)",
      "biome": "minecraft:windswept_hills",
      "surface": "gravel and dirt path",
      "width": 12,
      "notes": "rocky, trainers on ledges"
    }
  ],
  "caves": [
    {
      "name": "Mt. Moon",
      "entrances": [[11, 14], [11, 18]],
      "path": [[11, 14], [11, 15], [11, 16], [11, 17], [11, 18]],
      "connects": ["Route 3", "Route 4"],
      "style": "stone, moon-stone themed",
      "notes": ""
    }
  ],
  "landmarks": [
    {
      "name": "Seafoam Islands",
      "cells": [[30, 20]],
      "structure": "cobbleverse:legendary/articuno",
      "nearTown": null,
      "placement": "map",
      "allow": [],
      "notes": "shown on the map between Fuchsia and Cinnabar"
    }
  ]
}
```

- Coordinates are `[row, column]`, 1-based, the same as the matrix.
- Town fields:
  - `village`: a list tried in order; Cobble Regions uses the first that exists. End it with `"set:minecraft:villages"`.
  - `buildings`: special structures that belong **inside** the town in the games (e.g. Bell Tower and Burned Tower in Ecruteak).
  - `nearby`: names of landmarks (from `landmarks`) that sit next to this town.
- Landmark fields:
  - `placement`: `"map"` if the map shows where it is (place it exactly there), or `"near"` if it belongs next to a town.
  - `nearTown`: that town's name, when `placement` is `"near"`.
  - `structure`: an id, or a fallback list like `village`.
- `path` is an **ordered** list of cells from one end to the other, each next to the previous one (diagonals count). It must match the `R` / `C` / `E` cells in the overlay.
- Routes should follow the games' layout (which town connects to which) even where you simplify the shape.

### Routes must fit their biome

- The biome cells under a route should match what the route is like in the games, e.g.:
  - Route 111's desert;
  - Route 113's ash (badlands);
  - Sinnoh Routes 216/217 snow;
  - Routes 119/120 rainforest (jungle);
  - Kanto Routes 12/13 coastal plains.
- Give every route a `width` in blocks: **at least 10**; 12–16 for main roads between big cities; narrower only where the games make it a narrow trail (and say why).
- Roads should look like they belong: follow the terrain, curve gently, and fade at their edges into the ground around them. You don't build this, but note any route whose look matters, e.g. "raised wooden boardwalk over the swamp".
- Give every route a `surface` that suits its biome. Defaults to work from:
  - plains/forest: dirt path;
  - desert/beach: sand or sandstone;
  - snow: packed snow or gravel;
  - swamp: mud or a wooden boardwalk;
  - badlands/mountain: gravel or cobblestone;
  - jungle: dirt path with mossy edges;
  - town streets: stone or brick.
- Use something different if the games suggest it (e.g. Cycling Road is a raised paved bridge).
- **Cave routes** run through **mountain cells** (high-`height` biome codes):
  - Examples: Mt. Moon, Rock Tunnel, Diglett's Cave, Union Cave, Dark Cave, Ice Path, Granite Cave, Rusturf Tunnel, Meteor Falls, Oreburgh Gate, Wayward Cave, the Mt. Coronet passages, Wellspring Cave, Chargestone Cave, Twist Mountain, the Victory Roads.
  - Put an `E` entrance at each end, on a route or in a town.
  - Give each cave a `style` (stone, ice, crystal, dark...).

### Structure bans

- **Random villages are off everywhere**; your towns are the only villages.
- **Legendary structures you place** (ids like `cobbleverse:legendary/...`, `cobbleverse:mythical/...`, `legendarymonuments:...`) are automatically banned from also spawning at random. Everything else, including gyms and legendaries you don't place, spawns normally under the pack's usual rules.
- Nothing random may spawn on `T`, `R`, `C`, `E` or `L` cells. The only exceptions:
  - the town's own village and gym;
  - the landmark's own structure;
  - anything in that place's `allow` list (e.g. a Pokémon Center building if the pack has one; tell me if you find one).
- Off the routes, natural structures are fine (ruins in a forest, etc.).
- Just mark the cells in the overlay. Cobble Regions turns the overlay and places file into the bans; don't write ban rules yourself.

### Towns, villages and gyms

Every town or city becomes a **village**. If the town has a gym, **one of the village's buildings is replaced with that gym**.

Towns use **the pack's own village generation**. In COBBLEVERSE, villages are often custom: Cobblemon-modified vanilla villages with Pokémon Centers, plus Cobblemon Additions villages.

- The entry `"set:minecraft:villages"` means "let the pack pick, the way it normally would for this biome". Cobble Regions picks from the pack's village list for that biome, so COBBLEVERSE gives COBBLEVERSE towns and vanilla gives vanilla ones. **Use it as the default and as the last entry of every list.**
- Only name a specific village when the town needs one, for example the department store in big cities.

Village ids you can name before the fallback:

- **COBBLEVERSE (Cobblemon Additions) villages:**
  - `bca:village/default_large` is built around a **department store**: the big Pokémart. Use it for big cities (Celadon, Goldenrod, Lilycove, Veilstone, Castelia...).
  - `bca:village/default_mid` and `default_small` have a Pokémon Center and a Pokémart. Use mid for ordinary cities, small for towns.
  - `fighting_small` / `fighting_mid` / `fighting_large` are fighting-themed; they could suit dojo or battle towns (Saffron, Cianwood...).
  - `dark_small` / `dark_mid` are spooky; they could suit Lavender, Ecruteak...
  - Look for screenshots of these and say if you couldn't find any.
- **Vanilla:** `minecraft:village_plains`, `village_desert`, `village_savanna`, `village_snowy`, `village_taiga`. Cobblemon adds a Pokémon Center to these.
- Examples:
  - a big city: `["bca:village/default_large", "set:minecraft:villages"]`;
  - an ordinary town: `["set:minecraft:villages"]`.

### Legendary and special structures

- If the map shows where a legendary site is (Seafoam Islands, Mt. Silver, Sky Pillar, Spear Pillar...), put it there: `"placement": "map"`.
- If it belongs **beside** a town, place it on its own `L` cell 1–3 cells outside the town's `T` cells, toward where the games put it, and list it in the town's `nearby`: `"placement": "near"`. For example, the Celebi shrine in Ilex Forest beside Azalea, or the Sinnoh lakes beside their towns.
- Only put a structure **inside** a town (in the town's `buildings`) if the games put it inside, like Ecruteak's towers or Goldenrod's Radio Tower.

What I already know about the pack's gyms, so you don't need to research it:
- **Gyms are not village buildings.** Each gym is its own one-piece structure with its own spawn chance (one per 40×40 chunks) and **one allowed biome**:
  - Brock's only spawns in plains, Misty's in lukewarm ocean, Koga's in swamp;
  - Giovanni's only spawns where ancient cities can;
  - Blaine's is a Nether structure, and the Kanto League spawns in the End.

  That's why they rarely end up inside villages. Cobble Regions will place each gym in its town and ban its random copies; you only need to say which gym goes where.
- Still useful from you:
  - each gym's rough size in blocks (from COBBLEVERSE screenshots, wikis or videos), so I can choose which village building it replaces;
  - any other COBBLEVERSE landmark that belongs in a town, e.g. Team Rocket's tower in Celadon, the Radio Tower in Goldenrod, Galactic HQ in Veilstone.

### Gym and landmark ids in the pack

The Johto, Hoenn and Sinnoh ones only exist if those optional datapacks are enabled when the world is created. Note that in your output.

- **Kanto** (main COBBLEVERSE datapack, always on): `cobbleverse:brock`, `misty`, `ltsurge`, `erika`, `koga`, `sabrina`, `blaine`, `giovanni`, `kanto_league`, `team_rocket_tower`, `legendary/articuno`, `legendary/moltres`, `legendary/zapdos`, `mythical/mew`, `ash`, `crown_spire`, `crown_cemetery`, `dawn_tower`, `dusk_tower`.
- **Johto** (optional pack): `cobbleverse:valerio`, `raffaello`, `chiara`, `angelo`, `furio`, `jasmine`, `alfredo`, `sandra`, `johto_league`, `bell_tower`, `burned_tower`, `rocket_radio_tower`, `whirl_island`, `celebi_shrine`.
- **Hoenn** (optional pack): `cobbleverse:petra`, `rudi`, `walter`, `fiammetta`, `norman`, `alice`, `tell_pat`, `adriano`, `hoenn_league`, `sky_pillar`, `secret_garden`, `dyna_tree`, `legendary/groudon`, `legendary/kyogre`, `legendary/regice`, `legendary/regirock`, `legendary/registeel`, `mythical/deoxys`, `mythical/jirachi`.
- **Sinnoh** (optional pack): `cobbleverse:pedro`, `gardenia`, `marzia`, `omar`, `fannie`, `ferruccio`, `bianca`, `corrado`, `sinnoh_league`, `spear_pillar`, `snowpoint_temple`, `team_galactic_hq`, `eterna_building`, `wind_plant`, `crescent_isle`, `fullmoon_island`, `flower_paradise`, `split_decision_temple`, `mythical/manaphy`. Also `legendarymonuments:lake_verity`, `lake_valor`, `lake_acuity`, `stark_mountain`, `turnback_cave`, `giratina_island`.
- **Unova:** no region pack, so no gyms exist. Still mark the towns and villages; leave `gym` as `null` and put the leader's name in `notes` for later.

Many gym ids use the **Italian names** of the leaders (e.g. `pedro` = Roark, `fiammetta` = Flannery, `chiara` = Whitney). Work out which leader each id is (e.g. from the Italian Pokémon wiki or Bulbapedia's name lists), and put the mapping in your notes so the right gym lands in the right town. If you can't confirm an id, say so rather than guess.

### Deliverables per region (`regions/<region>/`)

1. `sources.md`: the research table and your pick.
2. `<region>.txt`: the biome matrix, with a header comment saying which map it's based on, the cellSize, and that row 1 is north.
3. `<region>.features.txt`: the overlay, same size as the matrix.
4. `<region>.places.json`: towns, routes, caves and landmarks as above.
5. `notes.md`:
   - the legend entries this region uses, as a JSON snippet;
   - the gym-name mapping (id → leader → town);
   - anything you approximated or left out.

### Combined config

Also write `regions/cobbleregions.regions.json`: a full Cobble Regions config (start from `src/main/resources/cobbleregions_defaults/cobbleregions.json`) with all five landmasses in one ocean.

- Each region is its own island, with **at least 2,000 blocks of open ocean between any two coastlines**. Use each landmass's `originX`/`originZ` (north-west corner) and its matrix size × 80 to work this out, and put the arithmetic in a comment.
- Arrange them roughly like the games' geography: Johto just west of Kanto (in the games they share a land border; here the border becomes a 2,000-block sea crossing), Hoenn and Sinnoh separate, Unova farther away.
- Mark Kanto with `"spawn": true`.
- Merge the legends; if two regions use the same code for different things, rename codes so they don't clash.

### Check your work

- Write a small script (Python is fine; put it in `regions/check_matrices.py`) that checks, per region:
  - every cell code is in the merged legend or is `.`, `~`, `_`;
  - the features overlay has the same size as the matrix and only valid tokens;
  - every `T` cell belongs to exactly one town, and every town cell is a `T` on flat town ground;
  - every route and cave `path` is connected (each step next to the previous one) and matches the overlay;
  - every `C` cell is on a mountain code, every cave has an `E` at each end, and no `R`, `T` or `E` cell is ocean;
  - every gym id is from the list above;
  - every route `width` is at least 10 (or has a reason in `notes`);
  - every town's `village` list ends with `"set:minecraft:villages"`;
  - every biome is in the allowed list above;
  - every `"near"` landmark is 1–3 cells from its town and not on a `T` cell;
  - in the combined config, every pair of landmasses has at least 2,000 blocks of ocean between their land (measure from the outermost land cells, not the matrix edges).

  Run it and fix what it finds.
- **Optional but valuable:** render the result with the mod's headless preview.
  1. Copy `regions/cobbleregions.regions.json` to `run-preview/config/cobbleregions/cobbleregions.json`, and all the region files (matrices, overlays, places files) next to it. In the config, give each landmass `"features": "<region>.features.txt"` and `"places": "<region>.places.json"`.
  2. Put `Terralith-DP.zip` (from the COBBLEVERSE instance's `datapacks/extra/`) into `run-preview/world/datapacks/`. Delete `run-preview/world/level.dat*`, `run-preview/world/region/` and `run-preview/world/cobbleregions/`.
  3. From the project folder in PowerShell, run:

     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"; .\gradlew.bat runPreviewServer "-PcobbleregionsTestCommands=cobbleregions preview 6000"
     ```

  4. The PNG lands in `run-preview/world/cobbleregions/`. Compare it to the source map and adjust. Check the server log for `[Cobble Regions]` errors (unknown biome, missing structure).

  - `cobbleregions preview` (fast) shows land shape, biomes, towns (grey), roads (tan) and cave routes (black).
  - `cobbleregions preview terrain <radius> <step>` also shows real heights, but is slow; use it on one region at a time.
  - The log reports each region's town/road/cave counts and any problems: cells not marked in the overlay, path jumps, missing structures.

### Don't

- Don't edit the mod's Java code, the user's Modrinth/COBBLEVERSE instance, or anything outside `regions/` (and `run-preview/` for the optional check).
- Don't commit or push anything.
- Don't save map images into the repo.
- Don't invent new syntax beyond what's described here. If you need something the formats can't express, write it in `notes.md`.

### Final report

Summarise, per region:
- the maps you found (one line each) and which one you converted;
- the matrix size, and the number of towns, routes and cave routes;
- which gyms and landmarks you placed;
- anything uncertain: unconfirmed gym ids, guessed terrain, village types you couldn't check.
