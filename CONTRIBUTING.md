# Contributing to Cobble Regions

Thanks for helping. This page covers how to get set up, how work is organised, and the rules every change has to follow.

## Where things are

| You want to… | Read |
|---|---|
| Understand how the code fits together | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| Find something to work on | [docs/TASKS.md](docs/TASKS.md) (bite-sized tasks), under [docs/ROADMAP.md](docs/ROADMAP.md) (phases) |
| Build, run and test | [docs/guides/testing.md](docs/guides/testing.md) |
| Change the region map | [docs/guides/converter.md](docs/guides/converter.md) and [docs/guides/map-format.md](docs/guides/map-format.md) |
| Change a city, kit or set-piece build | [docs/guides/structures.md](docs/guides/structures.md) |
| Look up a config key | [docs/guides/config-reference.md](docs/guides/config-reference.md) |
| See why something was designed a certain way | [docs/research/](docs/research/) (dated proposals and audits) |

The full index is [docs/README.md](docs/README.md).

## Getting set up

- **JDK 21** and **Python 3** (the converter and the build scripts; Pillow for the render scripts).
- `./gradlew build` builds the jar into `build/libs/`. `./gradlew validateRegions` checks the region map without starting Minecraft.
- For in-game testing you need a Fabric 1.21.1 server or client with the COBBLEVERSE modpack. COBBLEVERSE is all rights reserved, so it isn't in this repo: install it yourself (see the testing guide).

## How work is organised

1. **Problems** are reported as GitHub issues with the bug-report template: what's wrong, the coordinates (F3), the seed, and a screenshot.
2. Once triaged, each problem becomes a **task** in [docs/TASKS.md](docs/TASKS.md), grouped by cause (one task per cause, not per sighting), under a step of the [roadmap](docs/ROADMAP.md).
3. **Pick a task** marked `todo`, preferring the earliest roadmap step. Mark it `in progress (<your name>)` and say which files you'll touch, so two people never edit the same files at once. A task sized `L` gets split into smaller ones first.
4. **Fix the algorithm, for every seed and every region,** not just the spot in the screenshot or the seed it was seen on. Never hand-edit generated files (`regions/atlas*`, packaged templates) or hard-code values that only suit one world; change the converter or the generator so the fix holds everywhere. Where the task names an audit, add or extend it so the problem can't silently come back (see the testing guide).
5. **Verify offline** before calling it done: `./gradlew build`, `validateRegions` on both atlases, and a render if the change shows from above. In-game testing is done by the maintainer; agents run test worlds only when asked, and then always in a fresh world. See the principles in [AGENTS.md](AGENTS.md#principles).
6. Open a pull request that says what the cause was, what changed, and what the test world showed. Mark the task `done` in the same PR.

Anything visual or design-heavy (a new set piece, a reshaped mountain, a town restyle) needs a render and the maintainer's OK before it goes into a full regeneration.

## Rules every change follows

**Licensing.**
- Never commit COBBLEVERSE files or data. Its datapacks are all rights reserved. Refer to its structures, blocks and entities by id, and load them from the installed pack at runtime. To change one of its buildings (say, swap blocks), do it with a processor at placement time, never by copying the file. COBBLEVERSE merchants in our builds are placeholders, filled in from the installed pack (`gen/PackWorkers`, `tools/strip_pack_entities.py`).
- Other mods' files may only be included when their licence allows it, with credit and licence text in [CREDITS.md](CREDITS.md). Today that's only the two Cobblemon Cities & Structures builds (MIT).
- Don't commit third-party jars (`libs-test/` and `libs-pack/` stay local) or renders of other packs' builds.

**Design** (the maintainer's standing decisions):
- **The games are ground truth** for geography, route types (Surf, land or bridge), town layouts and features. When the map disagrees with the games, fix the map.
- **Nothing floats or is buried.** Every placed structure has to meet the ground properly; the grounding audit checks this.
- **Roads:** gentle grades and cuts into the terrain beat bridges. Bridge only real gaps (rivers, ravines). A route reads as one continuous curve. Surf routes have no land or trail over the water; land routes never cross the ocean.
- **Towns:** at least 10 buildings (counting the Pokémon Center, Mart and gym), a Center and a Mart, and the gym where the games have one. Sizes follow the games' order (starting towns smallest). Big cities have an 80-block height cap and their own style guides ([docs/research/city-layouts.md](docs/research/city-layouts.md)).
- **Map-placed legendaries, gyms, leagues and story buildings** exist once: their random copies are banned.
- **Any seed must work.** Everything is planned from the map, the seed and the terrain noise, so every chunk agrees with its neighbours (see the architecture guide).
- **Optional mods stay optional.** Code that touches another mod goes through reflection or class-name checks and does nothing when that mod is missing.

**Code style.**
- Java 21, 4-space indent, lines up to 120 characters ([.editorconfig](.editorconfig)). Every class starts with a short doc comment saying what it does and where it hooks in; keep it current when you change the class.
- Log lines start with `[Cobble Regions]`. Prefer one summary line over one line per spot.
- Comments explain why, not what. Plain English.
- Mixins stay thin: the logic lives in `gen/` or `world/`, the mixin only calls it.

## Reporting a problem without fixing it

Open an issue with the bug-report template. Coordinates and the seed matter most: with those, anyone can regenerate the same spot. If several sightings look like one cause, say so in one issue.
