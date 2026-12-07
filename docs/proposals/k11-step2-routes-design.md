# K-11 step 2: routes, roads and caves, design

One page for the maintainer's OK before any code. Part of the [refactor plan](refactor-plan-2026-12-06.md). Playtest
items are from [playtest-2026-12-06.md](../agent-notes/playtest-2026-12-06.md) ("P5" = item 5).

## What happens now

1. **A route's line is shaped twice.** The converter rounds and meanders the atlas line and bends it into valleys,
   then rounds it back to 80-block tiles. The mod then shapes those tile centres again: its own meander (`wobble`),
   its own switchbacks into towns (`townDescent`), and the converter's switchback turns. Two owners, so a fix in one is
   undone by the other. Render: Route 28 by Mt. Silver crosses itself several times (P3).
2. **Every cave mouth gets a road.** The converter adds an "entrance road" to every mouth no route reaches (50 of
   them). These are the side branches (P5). Victory Road's second one runs on the surface right beside the cave the
   whole way (render; P4), and Mt. Silver's is the thin dirt path from Route 28 (P12).
3. **Cave mouths level a big area.** In front of each mouth, the ground is levelled to the mouth's floor for up to 96
   blocks, 28+ blocks wide, until the natural ground drops below the floor. On a hillside that is a long trench; on
   low ground a raised block (P7).
4. **Cave ends ignore where they lead.** A mouth's floor comes from the hillside. Victory Road's League end is about 30
   blocks above the League (P4).
5. **Sea routes stop short.** An end at sea is led to the nearest town, road or landmark within 320 blocks; with none,
   it just stops in the water (P9).
6. **Landmarks are pushed off roads after placement** (`offRoads`), because a route runs 3 blocks into the landmark's
   pad.

## The change

1. **The converter owns the line; the mod owns the heights.**
   - The converter writes each route's finished line (meander, valley seeking, switchback turns) in block
     coordinates, as well as the tiles it crosses.
   - The mod builds that line as given and only grades it: cuts, lifts, bridges, tunnels.
   - Deleted from the mod: `wobble` for roads, `townDescent`, the switchback turn insertion. Switchbacks into towns
     come from the converter's `add_switchbacks`, extended to town ends.
   - One `Polyline` type (project, distance, box test) for roads, cave routes and sea routes, replacing the eleven
     distance-to-line copies.
   - Rivers keep their own valley seeking for now (terrain area, not routes).
2. **No forks.** The converter stops adding entrance roads. A route goes where the map says. Mt. Silver's dirt path
   goes; the cave is entered from Route 28's mouth. Eight caves have no road or town at either mouth: Whirl Islands,
   Tohjo Falls, Iron Island, Mistralton Cave (reached by water in the games), the Spear Pillar path (from inside Mt.
   Coronet), Clay Tunnel, Relic Passage's second mouth, and the Grand Underground's northern entrance (made up).
   Whether they keep a road is the maintainer's call, below.
3. **Small cave mouths.** The level area in front of a mouth is a short apron: 12 blocks ahead, the cave's width plus
   3 blocks each side, blended over 8. The road's own grade brings the route down to it, as it already does (it cuts
   into the hill at the normal road grade). No more trench or raised block. Inside a large cavern, the route through it
   leaves no paved strip on the cavern floor (P11).
4. **Cave ends meet what they lead to.** A cave route whose mouth opens onto a town or a route end takes that town's
   or road's height at the mouth. The passage grades between its two ends underground, so Victory Road comes out at
   the League's level even if that end is underground (P4, P12).
5. **Sea routes reach land.** An end at sea that meets no place runs on to the nearest shore, and the seabed path runs
   up onto the beach (P9).
6. **Route ends stop at the pad's rim.** A landmark's pad is sized from its structure's footprint (read from the
   installed template at world start), and the route ends at the rim, so nothing lands on the road and `offRoads`
   goes.
7. **Surfaces.** P1 (jagged), P2 (rips) and P10 (floating wooden bridge) need their spots: the screenshots have no
   coordinates. I'll find them with the road-walk check (`StructureCheck`) on the playtest seed, then fix the cause
   inside this step. If it is the grade, slabs on every 1-block step, as you suggested.

**Deleted:** the entrance roads, `wobble` for roads, `townDescent`, the switchback insertion, the 96-block mouth
approach, `offRoads` and nine of the eleven line-distance copies. Rough size: 600-900 lines.

## What you'll see in game

- Routes keep about the same paths, but their curves come from the converter only. Each route's shape changes a
  little, so a new world is needed.
- No side branches to cave mouths. Victory Road has no surface road over it, and its League end is at the League's
  level.
- Cave mouths sit in the hillside with a small flat step in front, with no trench and no raised block.
- Sea routes run up onto the beach.

## Maintainer decisions

1. **The eight caves no road or town reaches:** keep one full road to each, or no road at all?
2. Approve the design and the renders.
