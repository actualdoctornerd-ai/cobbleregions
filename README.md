# Cobble Regions

*by Doctor Nerd. COBBLEVERSE Compatible.*

A Fabric mod for Minecraft 1.21.1 that generates an ocean world with the Pokémon regions as islands: **Kanto + Johto, Hoenn and Sinnoh**, with their routes, towns, cities, caves and landmarks where the games put them. You spawn in Pallet Town. (Unova generates as land only for now.)

Everything between the map's features (terrain detail, caves, ores, trees, beaches) still comes from Minecraft's own generator and whichever terrain datapacks you have, so the world looks natural rather than built.

<p align="center"><img src="docs/images/world-map.jpg" width="520" alt="Top-down map of a generated world: Sinnoh in the north, Kanto and Johto in the middle, Hoenn in the south"></p>

> **Status: in development.** The generator works end to end, but the 2026-12-01 playtest found a list of problems (floating buildings, road gaps, cave entrances and more) that are being fixed. See the [roadmap](docs/ROADMAP.md) and the [task list](docs/TASKS.md).

## What you need

Cobble Regions works in layers. Each layer adds to the one before; only the first is required.

1. **Minecraft 1.21.1 + Fabric Loader + Fabric API** (required): the regions' shapes and biomes, routes, towns and big cities. Towns are vanilla villages; cities are Cobble Regions' own builds, with vanilla stand-ins for any furniture blocks from mods you don't have.
2. **+ [Terralith](https://modrinth.com/datapack/terralith)** (mod or datapack): the full biome set and richer terrain. Without it, the map's Terralith biomes use vanilla stand-ins.
3. **+ [Cobblemon](https://modrinth.com/mod/cobblemon)**: Pokémon spawns, the city spawn pool, and fewer wild Pokémon in towns.
4. **+ [COBBLEVERSE](https://modrinth.com/modpack/cobbleverse)** (the intended experience): gyms, the Pokémon League at Indigo Plateau, Ash's house, story buildings, Pokémon Centers, Marts and shopkeepers. Cobble Regions ships none of COBBLEVERSE's content: it uses the copy you have installed.
5. **+ other optional mods**, each adding its content where the map asks for it: Cobblemon Cities & Structures, Radical Cobblemon Trainers, ChoiceTheorem's Overhauled Village, Repurposed Structures, Legendary Monuments, Mega Showdown, Handcrafted, Cobble Furnies, Vanilla Backport, Waystones, Tidal Towns.

Anything a missing mod would have placed is skipped (or replaced with a vanilla stand-in), and the log gets one summary line instead of an error per spot. [CREDITS.md](CREDITS.md) lists every project Cobble Regions uses.

## Install

1. Put `cobbleregions-<version>.jar` in your instance's `mods/` folder (for a server, the server's `mods/` folder).
2. **Create a new world.** Any seed works. Cobble Regions never changes worlds that already exist.
3. That's it. For a new world, Cobble Regions switches on Terralith (if installed) and COBBLEVERSE's Johto, Hoenn and Sinnoh datapacks by itself.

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
