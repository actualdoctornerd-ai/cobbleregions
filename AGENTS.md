# Guide for coding agents

You're working on Cobble Regions, a Fabric 1.21.1 world-generation mod that builds the Pokémon regions as islands
in an ocean world. Humans and several AI agents work in this repository at the same time. This page is the short
version; [CONTRIBUTING.md](CONTRIBUTING.md) has the full rules.

## Principles

These come first. Where anything below or in other docs disagrees, these win.

1. **One agent per area.** Only one agent works in an area at a time, and it takes all of that area's open tasks.
   Areas, by task series in [docs/TASKS.md](docs/TASKS.md):
   - routes, roads, bridges and sea routes: R, B, S
   - caves: C
   - terrain and water: L, M, W
   - towns and buildings: T, H
   - points of interest: P
   - maps and converter: G, K
2. **Fix the cause everywhere, not the spot.** A fix works for every region and seed. Spot fixes are only for things
   that exist in one place (a legendary site, a League, a gym). Fix the step that went wrong. Don't add a later pass
   that moves or repairs its output.
3. **Reuse before writing.** Use code already in this repo, vanilla Minecraft's mechanisms, or other mods' code. For
   example, COBBLEVERSE villages already place their own Pokémon Centers. Write a new implementation only when none
   of these can do the job, and say why in the task.
4. **Humans test in game.** Agents check offline: `./gradlew build` and `validateRegions` on both atlases, plus
   renders when they're cheap and the change shows from above. Don't start test servers or test worlds unless the
   task or the maintainer asks. Instead, give the maintainer coordinates to check.

## Read first

1. [docs/WORLDGEN_PITFALLS.md](docs/WORLDGEN_PITFALLS.md): read before changing any terrain, structure, road, cave
   or water code: the mistakes this project keeps making and how Minecraft's generation actually works.
2. [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): how a world gets generated, every class, and "where do I look
   for…".
3. [docs/TASKS.md](docs/TASKS.md): the work list. Every task has an ID, status, files and a suggested check.
4. [docs/guides/testing.md](docs/guides/testing.md): how to build, validate and test.

## How to work

- **Work from a task.** Pick one marked `todo` (earlier roadmap steps first), or the one you were given. If what
  you're asked to do has no task, add one to `docs/TASKS.md` first.
- **Claim it before editing.** Set its status to `in progress (<agent or person>)` and list the files you'll touch.
  If another task in progress lists the same files, stop and ask: two workers must never edit the same files.
- **Use a branch per task** (`task/R-03-short-name`) and open a pull request. Don't commit to `main` directly.
- **Never revert changes you didn't make.** Others work in the same checkout. If a file changed under you, work
  with the new content.
- **Fix the algorithm, not one world.** A fix has to hold for every seed, not just the seed or spot where the
  problem was seen. Don't hand-edit generated files (`regions/atlas*`, packaged templates), hard-code a coordinate,
  height or Y level that only suits one seed, or tune a value until one test world looks right. If a value depends
  on the terrain, compute it from the terrain. Hand edits to generated files also vanish on the next conversion.
- **Fix the cause, for every region**, not just the reported spot. Add or extend an audit (`command/Grounding`,
  `command/StructureCheck`, `validateRegions`) so the problem can't silently return.
- **Verify before saying it's done:** `./gradlew build` and `./gradlew validateRegions` on both `regions/atlas` and
  `regions/atlas-test`. In-game checks are the maintainer's (Principle 4). If one is requested, use a **fresh** world:
  a world keeps the map it was created with.
- **Visible design changes** (set pieces, mountains, town styles) need a render and the maintainer's OK before
  they go into a full regeneration.
- **Report** per task: the cause, what changed, what the offline checks showed, what to check in game (with
  coordinates), and anything still open.

## Hard rules

- **Never commit COBBLEVERSE content.** Its datapacks are all rights reserved: no templates, JSON, merchant data or
  renders of its builds. Refer to its structures by id and load them from the installed pack at runtime; change
  them only with placement-time processors.
- **No third-party jars** in the repo (`libs-test/`, `libs-pack/` stay local).
- **No personal data**: no local user paths, names or emails in files, commits or messages.
- **Generated files:** `regions/atlas*` comes from `tools/convert_atlas.py`. Change the converter, then regenerate;
  hand edits are lost on the next conversion.
- **Region facts live in the region maps** (`regions/source/region-plans.json`: biome, elevation, routes + cities +
  POI, caves), not in converter tables. The code stays generic; only significant structures (legendary sites,
  Leagues, gyms) get spot changes in code. See [docs/guides/region-maps.md](docs/guides/region-maps.md). City and kit templates come from `prototypes/` via
  `./gradlew packageCities`.
- **Determinism:** plan from the map, seed and terrain noise; each chunk places only its own blocks. Never depend on
  chunk generation order or shared mutable state (C2ME runs worldgen on many threads).
- **Optional mods stay optional:** reach them by reflection or class name, never by import.
- **Machine load:** run at most two Minecraft servers at once, and only stop processes you started.

## Useful facts

- Mod id, namespace, commands and per-world folder: `cobbleregions`. Package `dev.cobbleregions`. Logs start with
  `[Cobble Regions]`.
- Region origins (block coordinates): Kanto+Johto `-6400,-2320`; Hoenn `-6080,2720`; Sinnoh `-9760,8160`.
  A places-file cell `[row, col]` is at `x = originX + col*80`, `z = originZ + row*80`. Pallet Town is about
  `-945, 580`.
- The games are ground truth for geography, route types, town layouts and features.
