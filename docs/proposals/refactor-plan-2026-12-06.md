# Refactor plan, 2026-12-06

Goal: make the code last, and make it easy to change.

Inputs:
- [the code audit](code-audit-2026-12-06.md). "T1 row 3" means table 1, row 3 of that report.
- [the Kanto + Johto playtest](../agent-notes/playtest-2026-12-06.md). "P3" means its item 3.

Order: the biggest sources of bugs come first. Shared helpers are built inside the step that first needs them, not
as a step of their own. A step deletes the old code it replaces.

## How the work runs

- **One agent, one step at a time.** One Opus agent does the steps in order. No other agent edits code while a step
  runs. Playtest fixes wait until the step is done.
- **One branch and one commit per step.** Behaviour changes only where the step says so.
- **Design first for visible changes.** Steps 1 and 2 change what the world looks like. Each starts with a one-page
  design and renders, and no code is written until the maintainer approves them.
- **Every step ends with:**
  - a before/after check (step 0);
  - a short report: what was deleted, line counts before and after, and what to check in game, with coordinates.

## Steps

**0. Baseline and a before/after check** (S–M). *In progress.*
- The current work is committed (42ef37d).
- One command records a snapshot and compares it with the last one. The snapshot holds:
  - the converter output for both atlases;
  - the `validateRegions` counts and route diagnostics;
  - map renders, plus headless preview renders if they're cheap.
- This is the base for K-06 (unit tests).

**1. Towns and buildings** (L). This is the source of most town and Center bugs.
- **Ground before layout.** Fix each town's flat area and level from the map before the village is laid out. Stop
  narrowing the flattened area afterwards (`recordTownMask`). Town ground then doesn't depend on the order chunks
  generate in.
- **Take villages as COBBLEVERSE builds them,** or give a town a pool of its own. Delete clip, trim, farm cap, copied
  houses and the 48 re-rolls wherever the new ground makes them unnecessary.
- **Vanilla's beard** on the wrapper structures and landmarks. Delete foundations, aprons, cuts, `levelStrays`,
  `levelCcs`, `fillStreetPits` and `TownGround`.
- **One `CenterPlacer`** for town, roadside and city Centers, reusing `ccs:pokecenter` and the Cobblemon village
  Centers. A roadside spot that would deform the terrain much is rejected (P3). This closes H-01 and T-01.
- **Built here because towns need them first:**
  - `PieceKinds`, one answer to "what is this piece" (T1 row 8);
  - `Ground.footprint` and `GroundScan`;
  - the `#cobbleregions:natural_ground` tag (T1 rows 2–5);
  - biome tags for template choice (T4 row 3).
- **Then:** roadside Centers, set pieces and city tiles become real structures through the forced-request path
  (T4 row 2).

**2. Routes, roads and caves** (L)
- **One owner for route shape.** The converter owns the line: meander, valley-seeking and switchbacks. The mod only
  grades and builds it. Delete the Java wobble and the duplicate switchback and valley code (T1 row 11), and use
  one `Polyline` (T1 row 10).
- **No forks.** A route goes where it's meant to, with no branches unless it serves several places. Delete the side
  branches (P5, P3).
- **Ends:**
  - Routes end at the pad's rim, with pads sized from the structure's footprint. Delete `offRoads`.
  - Cave-route ends meet the cave at its height. Victory Road comes out at the League's level, even if that means
    underground (P4, P12).
  - Sea routes reach land (P9).
- **Cave mouths need far less space.** Shrink the 96-block level approach to a small apron, with no floating bits
  (P7). Remove the route-ground imprint inside large caves (P11).
- **Surfaces:** rips and jagged grades (P1, P2), and floating wooden bridges (P10).

**3. Terrain repair passes and the chunk rule** (M)
- **Out-of-chunk writes:** `HoleCover.coverAround` and `RoadDecorator`'s road clearing write only inside their own
  chunk.
- **Bare stone:** shape `initialDensityWithoutJaggedness` the same way as the final density, then delete `resurface`
  if the bare stone is gone (T2 row 5).
- **Lakes:** lake water goes in at the aquifer stage, as roads already do. Delete the lake clean-up (T2 row 6).
- **Cave roofs:** a minimum rock roof over cave routes and halls in `ShapeFunctions`. Delete the hole covers
  (T2 row 4).
- Renders of the affected areas before and after.

**4. Remaining clean-up** (S–M)
- Whatever steps 1–3 didn't already absorb:
  - the shared noise and hash helpers, `Reach.clamp`, `boxInLake` and the no-tree zone (T1 rows 12–15);
  - the biome-name matching that's left (T1 row 9).
- Delete the unused members and old before/after switches (T6).
- Delete the suburbs: `SuburbBand`'s homes, shops and fields, and the `suburbs` switch. Maintainer, 2026-12-06:
  "Delete them".

**5. Split the big files** (M–L)
- Rewrite K-02 to K-05 with the line counts after steps 1–4, then split:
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
- Lavender's whole biome becomes a pale garden, with pale leaves and pale wood (P6).
- Data moves must give byte-identical converter output. Grid bakes are checked with renders.

**After the refactor:** content work from the playtest, as normal tasks:
- the Cinnabar sulfur hot spring (P8);
- Mt. Silver's pillars and spawns (P11);
- a Lake of Rage biome with Gyarados at levels 40–55;
- the first floor of Olivine Lighthouse.

## Maintainer decisions

1. Approve the step 1 design and renders.
2. Approve the step 2 design and renders.
