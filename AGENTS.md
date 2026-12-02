# Guide for coding agents

You're working on Cobble Regions, a Fabric 1.21.1 world-generation mod that builds the Pokémon regions as islands
in an ocean world. Humans and several AI agents work in this repository at the same time. This page is the short
version; [CONTRIBUTING.md](CONTRIBUTING.md) has the full rules.

## Read first

1. [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): how a world gets generated, every class, and "where do I look
   for…".
2. [docs/TASKS.md](docs/TASKS.md): the work list. Every task has an ID, status, files and a suggested check.
3. [docs/guides/testing.md](docs/guides/testing.md): how to build, validate and test.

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
- **Verify before saying it's done:** `./gradlew build`, `./gradlew validateRegions` on both `regions/atlas` and
  `regions/atlas-test`, then a **fresh** test world on at least two random seeds. A world keeps the map it was
  created with, so an old world never shows your change.
- **Visible design changes** (set pieces, mountains, town styles) need a render and the maintainer's OK before
  they go into a full regeneration.
- **Report** per task: the cause, what changed, what the test world showed, and anything still open.

## Hard rules

- **Never commit COBBLEVERSE content.** Its datapacks are all rights reserved: no templates, JSON, merchant data or
  renders of its builds. Refer to its structures by id and load them from the installed pack at runtime; change
  them only with placement-time processors.
- **No third-party jars** in the repo (`libs-test/`, `libs-pack/` stay local).
- **No personal data**: no local user paths, names or emails in files, commits or messages.
- **Generated files:** `regions/atlas*` comes from `tools/convert_atlas.py`. Change the converter, then regenerate;
  hand edits are lost on the next conversion. City and kit templates come from `prototypes/` via
  `./gradlew packageCities`.
- **Determinism:** plan from the map, seed and terrain noise; each chunk places only its own blocks. Never depend on
  chunk generation order or shared mutable state (C2ME runs worldgen on many threads).
- **Optional mods stay optional:** reach them by reflection or class name, never by import.
- **Machine load:** run at most two Minecraft servers at once, and only stop processes you started.

## Useful facts

- Mod id, namespace, commands and per-world folder: `cobbleregions`. Package `dev.cobbleregions`. Logs start with
  `[Cobble Regions]`.
- Region origins (block coordinates): Kanto+Johto `-6400,-2320`; Hoenn `-6080,2640`; Sinnoh `-9760,8160`.
  A places-file cell `[row, col]` is at `x = originX + col*80`, `z = originZ + row*80`. Pallet Town is about
  `-945, 580`.
- The games are ground truth for geography, route types, town layouts and features.
