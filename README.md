# Cobble Regions

*by Doctor Nerd. COBBLEVERSE Compatible.*

A Fabric mod for Minecraft 1.21.1 that generates an ocean world with the Pokémon regions as islands: **Kanto + Johto, Hoenn and Sinnoh**, with their routes, towns, cities, caves and landmarks where the games put them. You spawn in Pallet Town. Unova has its towns, routes and caves too, but no gyms or League yet.

Everything between the map's features (terrain detail, caves, ores, trees, beaches) still comes from Minecraft's own generator and whichever terrain datapacks you have, so the world looks natural rather than built.

<p align="center"><img src="docs/images/world-map.jpg" width="520" alt="Top-down map of a generated world: Sinnoh in the north, Kanto and Johto in the middle, Hoenn in the south"></p>

> **Status: in development.** The generator works end to end, but the 2026-12-01 playtest found a list of problems (floating buildings, road gaps, cave entrances and more) that are being fixed. See the [roadmap](docs/ROADMAP.md) and the [task list](docs/TASKS.md).

## How the regions are made

Each region starts as four hand-researched maps, traced from the games' region maps and checked place by place:

- **Biome:** what grows where: forests, snowfields, deserts, swamps, beaches and sea.
- **Elevation:** how high the ground is: mountains such as Mt. Coronet, plateaus, valleys and sea depth.
- **Routes, cities and points of interest:**
  - every town and city;
  - every route, and how you travel it: on foot, over a bridge, by Surf, through a tunnel or by boat;
  - landmarks and legendary sites.
- **Caves:** the underground map: each cave, how far it reaches, and which route or town it opens onto.

<p align="center"><img src="docs/images/region-maps-sinnoh.jpg" width="720" alt="Sinnoh's four maps: biomes, elevation, routes with towns and landmarks, and the caves under the region"></p>

The mod turns those maps into the world with one set of rules shared by every region:
- Roads follow the ground and zig-zag up steep climbs.
- Tunnels run under the mountains.
- Cave passages climb to their entrances.
- Rivers run downhill to the sea.
- Minecraft's own generator fills in everything between.

On top of that come a few hand-placed set pieces for the places that matter most: legendary sites, the Pokémon League, gyms and story buildings.

Because the rules are shared, what you see on the four maps is what the world will be. Adding a region means drawing its four maps and placing its set pieces. The maps live in [`regions/source/region-plans.json`](regions/source/region-plans.json), and `python tools/render_region_maps.py regions/source/region-plans.json <folder>` draws them. The [region maps guide](docs/guides/region-maps.md) has the details.

## What you need

Cobble Regions works in layers. Each layer adds to the one before; only the first is required.

1. **Minecraft 1.21.1 + Fabric Loader + Fabric API** (required): the regions' shapes and biomes, routes, towns and big cities. Towns are vanilla villages; cities are Cobble Regions' own builds, with vanilla stand-ins for any furniture blocks from mods you don't have.
2. **+ [Terralith](https://modrinth.com/datapack/terralith)** (mod or datapack): the full biome set and richer terrain. Without it, the map's Terralith biomes use vanilla stand-ins.
3. **+ [Cobblemon](https://modrinth.com/mod/cobblemon)**: Pokémon spawns, the city spawn pool, and fewer wild Pokémon in towns.
4. **+ [COBBLEVERSE](https://modrinth.com/modpack/cobbleverse)** (the intended experience): gyms, the Pokémon League at Indigo Plateau, Ash's house, story buildings, Pokémon Centers, Marts and shopkeepers. Cobble Regions ships none of COBBLEVERSE's content: it uses the copy you have installed.
5. **+ other optional mods**, each adding its content where the map asks for it: Radical Cobblemon Trainers, Repurposed Structures, Legendary Monuments, Mega Showdown, Handcrafted, Cobble Furnies, Vanilla Backport, Waystones.

Anything a missing mod would have placed is skipped (or replaced with a vanilla stand-in), and the log gets one summary line instead of an error per spot. [CREDITS.md](CREDITS.md) lists every project Cobble Regions uses.

## Install

1. Put `cobbleregions-<version>.jar` in your instance's `mods/` folder (for a server, the server's `mods/` folder).
2. **Create a new world with World Type "Cobble Regions"** (under More World Options; new worlds start on it, unless `config/cobbleregions-client.properties` says `startOnCobbleRegions=false`). Any seed works. Worlds of any other type stay as they are, and Cobble Regions never changes worlds that already exist. On a server, set `level-type=cobbleregions\:cobble_regions` in `server.properties` before the world is first made.
3. That's it. When a new Cobble Regions world is made, Cobble Regions switches on Terralith (if installed) and COBBLEVERSE's Johto, Hoenn and Sinnoh datapacks by itself, with Terralith loaded last. On the Create World screen this happens as the screen opens (setting another type switches them off again, with a short reload); on a server it follows `level-type`. Worlds of any other type get no extra datapacks, and existing worlds keep the datapacks they were made with.

New areas load a little slower than in a plain world because towns and cities are big. Pre-generating with a chunk pre-generator is optional.

To build the jar yourself: `./gradlew build` with JDK 21; the jar is `build/libs/cobbleregions-<version>.jar`.

## Your own map

The Pokémon regions are just the built-in map. You can draw your own: a text grid of biome codes, plus optional files for towns, routes, caves, landmarks, lakes and rivers. Put them in `config/cobbleregions/` before creating a world.

- [Map format](docs/guides/map-format.md): the matrix, features and places files, and how the map shapes the terrain.
- [Config reference](docs/guides/config-reference.md): every key of `cobbleregions.json`, including structure allow/deny rules.
- A small worked example: [`docs/examples/example_island/`](docs/examples/example_island/).

## Commands (op level 2)

- `/cobbleregions here`: where you are on the map (landmass, cell, town, route), with the generator's height and biome.
- `/cobbleregions islands`: the five nearest sky islands.
- `/cobbleregions preview [radius] [step]`: renders a biome map around you to `<world>/cobbleregions/`, without generating chunks. `preview terrain` uses real heights (slower).
- `/cobbleregions checkstructures [all]`: generates every placed site and writes a report with a map of each (a developer audit).

## Contributing

Contributions are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md), then the [docs index](docs/README.md): the [architecture guide](docs/ARCHITECTURE.md) explains how the code fits together, and the [task list](docs/TASKS.md) has bite-sized work to pick up.

## Notice

Cobble Regions is an unofficial fan project, not affiliated with or endorsed by Nintendo, Creatures Inc., GAME FREAK inc., The Pokémon Company, Mojang, Cobbled Studios, or LUMYVERSE / COBBLEVERSE. It is free and non-commercial. Pokémon and all related names are trademarks of their respective owners.

## Licence

Cobble Regions' code and its own builds are MIT-licensed ([LICENSE](LICENSE)). Third-party credits and licences are in [CREDITS.md](CREDITS.md).
