# Refactor plan, 2026-12-06

Goal: make the code last and make it easy to change. The findings come from
[code-audit-2026-12-06.md](code-audit-2026-12-06.md); "T1 row 3" means table 1, row 3 of that report.

## How the work runs

- **One agent (Opus) does the refactor, one step at a time.** While a step is open, no other agent edits code in the
  areas it touches. Steps 1, 2 and 5 touch every area, so no other agent edits code while they run. Playtest fixes
  are queued and done between steps.
- **One branch and one commit per step.** Behaviour stays the same unless the step says it changes.
- **Delete, don't move.** A step that adds code must remove more than it adds.
- **Each step ends with a report:**
  - what was deleted;
  - line counts before and after;
  - the before/after check result;
  - what the maintainer should check in game, with coordinates.

## Steps

**0. Baseline and a before/after check** (S–M)
- Commit the current uncommitted work, so each refactor step has a clean diff. This needs the maintainer's OK.
- Add one command that records a snapshot and compares it with the last one. The snapshot holds:
  - the converter output for both atlases;
  - the `validateRegions` counts and route diagnostics;
  - headless preview renders of a few fixed areas on seed 20261127: Pallet, Goldenrod, a Hoenn route and a Sinnoh
    cave mouth.
- Done when running the command twice on unchanged code shows no difference. This also starts K-06 (unit tests).

**1. Shared basics, no visible change** (M)
- **Ground:** one `Ground.footprint` and one `GroundScan` (top, isGround, isPlant), plus a
  `#cobbleregions:natural_ground` block tag. These replace about ten scans and four block lists (T1 rows 2–5).
- **`PieceKinds`:** one place that says what a piece is (building, street, farm, Center, gym, terraced). It replaces
  ten name lists (T1 row 8).
- **Small helpers:**
  - one `Polyline` (11 copies);
  - one noise and hash helper;
  - `Reach.clamp`;
  - `boxInLake`;
  - one no-tree-zone query (T1 rows 10–15).
- **Biome tags** instead of words matched in biome ids (T4 row 3). Check first that Terralith tags its biomes.
- **Delete** the unused members and the old before/after switches (T6).
- **Allowed difference:** ±1 block where today's scans disagree. The report lists each one.

**2. Chunk rule and terrain repair passes** (M)
- **Out-of-chunk writes:** `HoleCover.coverAround` and `RoadDecorator`'s road clearing write only inside their own
  chunk.
- **Resurface:** shape `initialDensityWithoutJaggedness` the same way as the final density. If that ends the bare
  stone, delete `resurface` (T2 row 5).
- **Lakes:** lake water goes in at the aquifer stage, as roads already do. Then delete the lake clean-up clear
  (T2 row 6).
- **Cave holes:** a minimum rock roof over cave routes and halls in `ShapeFunctions`. Then delete the hole covers
  (T2 row 4).
- This can be seen in game, so it needs renders of the before/after areas.

**3. Towns** (L): needs a one-page design and renders of three towns (a village, a CCS town and a city), approved by
the maintainer, before any code
- Fix each town's flat area and level from the map before the village is laid out. No more narrowing the flattened
  area afterwards (`recordTownMask`). Town ground then doesn't depend on the order chunks generate in.
- Take villages as COBBLEVERSE builds them, or give a town a pool of its own. Remove clip, trim, farm cap, copied
  houses and the 48 re-rolls wherever the new ground makes them unnecessary.
- Use vanilla's beard on the wrapper structures and landmarks. Delete foundations, aprons, cuts, `levelStrays`,
  `levelCcs`, `fillStreetPits` and `TownGround`.
- **One `CenterPlacer`** for town, roadside and city Centers, reusing `ccs:pokecenter` and the Cobblemon village
  Centers. This closes H-01 and T-01.
- **Then:** roadside Centers, set pieces and city tiles become real structures through the forced-request path
  (T4 row 2).

**4. Routes: one owner** (L): after the playtest's route issues are settled; renders of all regions and the
maintainer's OK
- The converter owns the route line: meander, valley-seeking and switchbacks.
- The mod only grades and builds it. Delete the Java wobble and the duplicate switchback and valley code.
- Size landmark pads from the structure's footprint and end routes at the pad's rim. Delete `offRoads`.

**5. Split the big files** (M–L)
- Rewrite K-02 to K-05 with the counts after steps 1–4, then split:
  - **Places:** RouteNetwork, RoadProfile, Caves, Water, TownShape and Pads, with `column()` split per part;
  - **CobbleRegionsState;**
  - **ChunkGeneratorMixin:** thin hooks plus TownAssembly;
  - **convert_atlas.py;**
  - **Cities, SeaRoutes, SetPieces and StructureCheck.**
- These are moves only, so the snapshot must come out identical.
- Target: no file over about 1,000 lines and no method over about 150.

**6. Region facts into the maps** (M): before Unova
- Finish K-10.
- Then move the rest out of code (T5):
  - the smoothing protect zones;
  - the region list and `WORLD_MAP`;
  - NpcFilter's towns;
  - a crater flag on lakes;
  - the Mt. Moon henge.
- Data moves must give byte-identical converter output. Grid bakes are checked with renders.

## Maintainer decisions

1. Commit the current work now (step 0)?
2. Suburbs, which are off by default: delete them, or make them a config option?
3. Step 3: approve its design and renders.
4. Step 4: when to start it.
