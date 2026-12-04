# Tasks

Every known problem and every planned piece of work, as tasks someone can pick up. The big picture (phases and
sign-off gates) is in [ROADMAP.md](ROADMAP.md); this file is the work list under it.

## How to use this file

- **Pick a task** whose status is `todo`. Prefer the lowest-numbered step that isn't finished: 1.0 before 1.1,
  and so on. Later steps build on earlier ones.
- **Say you're on it** before you start: set its status to `in progress (<your name>)` and name the files you
  expect to touch. Two people never edit the same files at once.
- **Statuses:** `todo`, `in progress (<who>)`, `done`. A task is done when its problem is fixed in a
  fresh test world on at least two random seeds (see [guides/testing.md](guides/testing.md)).
- **Sizes:** `S` is about one sitting. `M` is a few sittings. `L` is too big to start as is: split it into S/M
  tasks here first.
- **GitHub issues** group the tasks by area (#37-#46), in the maintainer's own words; each task links its area issue.
- **Suggested checks** are proposals for how to verify a task, written by whoever filed it, not requirements from the maintainer. A task is done when its problem is fixed in fresh worlds on two seeds; agree any check with the maintainer if unsure.
- **New problems** are reported with the GitHub bug-report template (coordinates, seed, screenshot). Once triaged,
  they get an ID and a place in this file. Group them by cause: one task per cause, not per sighting.
- **IDs** never change or get reused. Prefixes: W water, H heights, R land routes, C caves, S sea routes,
  B bridges, M mountains and large features, L lakes and rivers, T towns, P points of interest, G geography lock,
  Q final QA, K housekeeping.

**Sightings** below come from the 2026-12-01 playtest (world made with a random seed). Times such as `09.18.19`
name that session's screenshots (`2026-12-01_HH.MM.SS.png`), which are not in the repo; coordinates are given
where known. Region origins for converting atlas cells: Kanto+Johto -6400,-2320; Hoenn -6080,2640;
Sinnoh -9760,8160 (cell [row, col] is at x = originX + col*80, z = originZ + row*80).

---

## 1.0 Foundations

These two causes are behind many sightings in later steps. Finish them first.

### W-01 Find how water breaks roads and buildings
- **Issue:** [#37](https://github.com/actualdoctornerd-ai/cobbleregions/issues/37)
- **Status:** in progress (codex). Lakes and surface springs no longer start on routes, towns or levelled ground
  (`RoadClearanceMixin`); a planned building pad now wins over a river or lake crossing it (`Places.column`).
- **Size:** M
- **Where:** `mixin/RoadClearanceMixin`, `mixin/RoadAquiferMixin`, `world/Places` (column shaping), `mixin/SurfacePaintMixin`
- **Problem:** lakes, aquifers, springs and rivers remove road blocks, cut into routes and flood buildings.
  First test case: 09.18.19, north of Saffron. Also 09.23.00 (Celadon approach road) and 09.32.52 (water gap at
  Cinnabar's edge, centre about -1001,1214).
- **Suggested check:** a road-surface audit (every road column has road blocks at the planned grade, no water on it)
  passes for every route and city approach on two seeds.

### W-02 Saffron's edge road and gatehouse
- **Issue:** [#37](https://github.com/actualdoctornerd-ai/cobbleregions/issues/37)
- **Status:** in progress (codex). Pad-over-water fix is in `Places`; not yet verified in a world.
- **Size:** S
- **Where:** `world/Places`, `gen/SuburbBand` (gatehouses)
- **Problem:** 09.20.34: at Saffron's edge the road surface is missing for a stretch (the straight grass strip
  between the inner and outer roads is intended). The gatehouse on the way out is underwater.
- **Suggested check:** every city gatehouse stands dry with its doors at road level, and Saffron's outer road is
  continuous, on two seeds.

### H-01 Place buildings by their entrance floor, not their lowest block
- **Issue:** [#38](https://github.com/actualdoctornerd-ai/cobbleregions/issues/38)
- **Status:** in progress (codex). New `world/StructureReference` finds a template's entrance floor; city plots
  and the Day Cares use the new `"entrance"` anchor; `Grounding` and `StructureCheck` measure against it.
  The Day Care `entrance` anchor is now written by the converter (`ENTRANCE_ANCHORED`), so regenerating keeps it.
- **Size:** M
- **Where:** `world/StructureReference`, `world/Anchoring`, `world/CobbleRegionsState`, `mixin/ChunkGeneratorMixin`
  (village swaps), `command/Grounding`, `command/StructureCheck`
- **Problem:** buildings with basements are placed by their lowest block, so they stand too high. COBBLEVERSE's
  Pokémon Center everywhere it's used (Pallet 08.49.06, 3 blocks; Cianwood 09.41.18; a Sinnoh town 10.00.34);
  the Game Corners in Celadon (09.24.29) and Goldenrod (09.38.45); the Day Care south of Goldenrod (09.54.58).
- **Suggested check:** the grounding audit (using the entrance floor) passes for every Center, Game Corner, Day Care and
  story building in all three regions on two seeds.

### H-02 Gyms stand on their town's ground
- **Issue:** [#38](https://github.com/actualdoctornerd-ai/cobbleregions/issues/38)
- **Status:** todo
- **Size:** S
- **Where:** `mixin/ChunkGeneratorMixin` (gym swap), `world/CobbleRegionsState`
- **Problem:** 09.16.35: Cerulean's gym floats on a ball of rock just outside the city.
- **Suggested check:** every gym in all regions is inside its town's levelled ground and passes the grounding audit.

### H-03 Pacifidlog's wooden Pokémon Center
- **Issue:** [#38](https://github.com/actualdoctornerd-ai/cobbleregions/issues/38)
- **Status:** done (`FLOATING_TOWN_CENTER`: Cobblemon's jungle-village Center via `cobbleregions:pokecenter_wooden`, on the raft deck; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `tools/convert_atlas.py` (Pacifidlog's buildings), `gen/WaterDecks`
- **Problem:** 10.24.07: Pacifidlog's Center is raised, with a stub foundation hanging above the raft. Use the
  most wooden village Center (CTOV or BCA beach style) to match the log rafts, set on the deck (y 62) with posts
  reaching the deck or sea floor.
- **Suggested check:** Pacifidlog's Center sits on the raft deck, grounded, in a wooden style.

---

## 1.1 Routes

### Land routes

### R-01 Route continuity: no gaps, jumps or shattered stretches
- **Issue:** [#39](https://github.com/actualdoctornerd-ai/cobbleregions/issues/39)
- **Status:** todo
- **Size:** M
- **Where:** `world/Places` (road geometry and grade), `mixin/SurfacePaintMixin`, `mixin/RoadCarverMixin`
- **Problem:** routes have gaps or shattered surface: 08.54.17 (Route 22 west of Viridian), 09.04.59 (north of
  Viridian), 09.06.19, 10.10.34 (a sudden step just north of Oreburgh). May share a cause with W-01.
- **Suggested check:** a route-continuity audit (walk each centreline; flag missing surface or steps over 1 block)
  passes on two seeds.

### R-02 No abrupt short surface swaps
- **Issue:** [#39](https://github.com/actualdoctornerd-ai/cobbleregions/issues/39)
- **Status:** todo
- **Size:** S
- **Where:** `gen/Palettes`, `mixin/SurfacePaintMixin`
- **Problem:** 09.18.42, north of Saffron: the route switches to a very different surface for a short stretch,
  then back. Gradual biome-based change is fine.
- **Suggested check:** the surface of a route only changes where its biome changes for a long stretch (a minimum run
  length), checked by the continuity audit.

### R-03 Routes join town and city streets
- **Issue:** [#39](https://github.com/actualdoctornerd-ai/cobbleregions/issues/39)
- **Status:** todo
- **Size:** M
- **Where:** `world/Places` (route ends), `gen/Cities` (exits), `gen/SuburbBand`
- **Problem:** routes stop short of the streets: 09.04.16 (Viridian), 09.18.42 (outskirts of Saffron). Likely in
  every town and city.
- **Suggested check:** an audit confirms each route end inside a town meets a street or city exit, for every town.

### R-04 Smooth ground in village towns
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** M
- **Where:** town levelling in `world/Places` and `gen/ShapeFunctions`; village street pieces
- **Problem:** jagged roads and ground in village-based towns, all regions: 08.52.46 (Viridian), 09.08.04
  (Pewter), 09.27.34 (Fuchsia), 09.33.15 (Cinnabar), 09.53.44 (Azalea), 10.00.34 (a Sinnoh town). Big cities
  don't have it, so compare city levelling with village levelling.
- **Suggested check:** a town-flatness audit (street blocks deviate at most 1 block from the town level, no single-block
  pits or spikes) passes for every village town on two seeds.

### R-05 Roadside Pokémon Centers on flat ground
- **Issue:** [#39](https://github.com/actualdoctornerd-ai/cobbleregions/issues/39)
- **Status:** todo
- **Size:** S
- **Where:** `gen/RouteCenters`
- **Problem:** roadside Centers are placed on steep ground and need big mounds (09.36.20, 08.57.14). Score spots
  along the route by local slope and pick the flattest in the allowed range.
- **Suggested check:** every roadside Center's pad needs at most a small height change from the natural ground (set a
  threshold in the audit).

### R-06 Short tunnels instead of steep climbs
- **Issue:** [#39](https://github.com/actualdoctornerd-ai/cobbleregions/issues/39)
- **Status:** todo
- **Size:** M
- **Where:** route planning in `world/Places`; cave route code
- **Problem:** routes climb steeply over ridges (09.14.41 near Mt. Moon's east exit, needing a stone bridge;
  09.35.06). Add a tunnel option to the route cost: tunnel cost grows with length, with a hard length cap, and
  steep surface steps get a penalty. Tunnels get gentle mouths (C-01).
- **Suggested check:** no route stretch exceeds the grade limit unless no capped tunnel could replace it; logged per
  route.

### Bridges

### B-01 Bridges join the road at both ends
- **Issue:** [#40](https://github.com/actualdoctornerd-ai/cobbleregions/issues/40)
- **Status:** todo
- **Size:** M
- **Where:** `gen/Bridges`, bridge spans in `world/Places`, `gen/RoadDecorator`
- **Problem:** stone route bridges connected at neither end: 08.55.17 (Route 22 by the roadside Center),
  08.57.48, 09.06.52, 09.26.42.
- **Suggested check:** a bridge-end audit (both deck ends meet the road surface at the same height) passes for every
  bridge on two seeds.

### B-02 Bridges only over real gaps; smooth road cuts
- **Issue:** [#40](https://github.com/actualdoctornerd-ai/cobbleregions/issues/40)
- **Status:** todo
- **Size:** M
- **Where:** `world/Places` (cut and fill, bridge detection)
- **Problem:** 09.07.13: a bridge spans a trench the road's own cut dug. Cuts must be smooth-sided and blended,
  and a bridge must never span a channel the road made.
- **Suggested check:** every bridge spans natural terrain lower than the planned grade (river, ravine), checked in the
  bridge audit.

### B-03 Simple park bridges
- **Issue:** [#40](https://github.com/actualdoctornerd-ai/cobbleregions/issues/40)
- **Status:** todo
- **Size:** S
- **Where:** city park pieces (`prototypes/skyscrapers/parks.py`, packaged by `tools/package_cities.py`)
- **Problem:** 09.25.17: a small park bridge has too many fence gates, and they don't connect.
- **Suggested check:** park bridges have no gates (or only where they meet a fence) and join the paths at both ends.

### B-04 Keep random structures off roads and bridges
- **Issue:** [#40](https://github.com/actualdoctornerd-ai/cobbleregions/issues/40)
- **Status:** todo
- **Size:** S
- **Where:** `mixin/StructureMixin`, `world/StructureRules`
- **Problem:** 10.14.35 (Lake Valor): a ruin generated on top of a route bridge.
- **Suggested check:** random structure starts are refused on road and bridge footprints; StructureCheck finds none.

### R-07 Artificial mounds blend into the terrain
- **Issue:** [#39](https://github.com/actualdoctornerd-ai/cobbleregions/issues/39)
- **Status:** todo
- **Size:** M
- **Where:** pads in `world/Places` (`landPadHeight`, pad blending), `gen/ShapeFunctions`
- **Problem:** levelled pads read as smooth, round grassy mounds: under a roadside Center (08.57.14) and over a
  cave mouth (09.10.05, also the Oreburgh Gate mouth). Pads should blend like town levelling: irregular edges,
  slopes matching the surroundings, rock showing on hillsides.
- **Suggested check:** pad edges follow the natural slope and surface material; reviewed on renders of 5 sample pads.

### Cave routes

### C-01 Cave mouths open at gentle ground
- **Issue:** [#41](https://github.com/actualdoctornerd-ai/cobbleregions/issues/41)
- **Status:** in progress. `Places`: every cave mouth gets a level approach in front (cut and filled to the mouth floor until the
  natural ground stays at or below it, up to 96 blocks), and its floor never rises or falls faster than 0.3 going in
  (longer, straighter ramps under the mouth mound). 2026-12-02: Mt. Moon west, Diglett west and both Spear Pillar path
  mouths open on the fixed and a random seed. Open: on one random seed Diglett's west mouth faced a stone hill 9 blocks
  out that the height estimate didn't see; not reproduced on a second random seed. 2026-12-03: the whole floor of
  every cave route is now held to that grade (`Places.floorProfile`: shaved, never raised, so the cover stays), which
  removed Diglett's 50-block drops and Mt. Moon's steep end; steepest stretch 0.37 on two seeds (was 1.45). Open: on
  a third random seed both Diglett mouths were blocked again, 9 blocks out: Route 2 and Route 11 arrive 16-20 blocks
  above the mouth floor (the mouth sits in a dip that the road's grade passes over), and the road wins over the apron.
  Cause found and fixed the same day: mouth floors (and tunnel ground, cavern floors, town heights) were cached the
  first time they were asked for, which could be before the terrain was known, so they kept the placeholder Y 64
  (Diglett's west mouth on a hillside at 97). They are now kept only once the terrain is known. Roads also come back
  down to a mouth's floor at their usual grade after being lifted over water or out of deep cuts, and every cave
  route's ends (and the town tiles at its ends) leave any cavern, so both ends are surface mouths as in the games.
  All 12 Kanto/Johto mouths open on two seeds. Open: 18 surface mouths have no road leading to them (Ice Path,
  Rusturf, Hoenn Victory Road, Oreburgh Gate, 207-208, 211, Twist Mountain, the Reversal passage, both ends each; the
  Spear Pillar path by design); Ice Path's east mouth on one seed has a 2-block lip and powder snow outside.
  Connectors (2026-12-03): every surface mouth no road reached gets a short road (converter `cave_connectors`,
  `connector` routes cut through the hillside instead of climbing over it), and a mouth beside a town opens at a height
  its road can reach from the town. On two seeds every checked mouth has a road and opens; open: trees (a mangrove root
  at the Whirl Islands entrance) can grow on the level ground in front of a mouth.
  Trees (2026-12-03): no tree grows on a cave mouth's level approach or in its open cut up to `MOUTH_CUT` (32) blocks
  inside (`Places.nearCaveMouth`, checked in `RoadClearanceMixin`); an oak stood ten blocks into the cut at the Dark
  Cave and Mt. Silver entrances.
- **Size:** M
- **Where:** cave routes in `world/Places`, `mixin/SurfacePaintMixin`
- **Problem:** mouths on steep ground don't reach the surface: the approach climbs to a crater above the tunnel
  (08.59.58 to 09.00.43; also south of Violet, and Oreburgh Gate). A correct mouth for reference: 09.09.27.
  Place mouths where the outside ground is gentle, or grade the approach from the real surface height.
- **Suggested check:** a mouth-walkability audit (walk from the route into the tunnel without steps over 1 block)
  passes for every cave mouth on two seeds.

### C-02 Continuous tunnel floors
- **Issue:** [#41](https://github.com/actualdoctornerd-ai/cobbleregions/issues/41)
- **Status:** todo
- **Size:** S
- **Where:** `mixin/SurfacePaintMixin` (tunnel finishing), `mixin/RoadCarverMixin`
- **Problem:** 09.11.02: a natural cave cut through the tunnel floor after the route was made. Bridge real voids,
  fill small drops.
- **Suggested check:** a floor-continuity audit along each tunnel passes on two seeds.

### C-03 Lanterns mark the path; dripstone off the corridor
- **Issue:** [#41](https://github.com/actualdoctornerd-ai/cobbleregions/issues/41)
- **Status:** todo
- **Size:** S
- **Where:** `mixin/SurfacePaintMixin`, `mixin/LakeCleanupMixin` (for the clutter pattern)
- **Problem:** caves have lanterns scattered over cavern floors and too many stalagmites and stalactites on the
  walkable corridor. Lanterns belong on the floor of the direct route only.
- **Suggested check:** no lantern lies off the route corridor and no dripstone sits in the corridor or its headroom.

### C-04 Caverns as several natural chambers
- **Issue:** [#41](https://github.com/actualdoctornerd-ai/cobbleregions/issues/41)
- **Status:** todo. Surface entrances done (2026-12-03): every cavern is reached by a cave route or an entrance
  passage (converter `cave_connectors`). The maintainer's ask for the rest: "really large natural caves, with
  lanterns in them and more structures", like the huge caves found in the wild; the cave route goes through, "with
  bridges/cave floor", with "some forks in the route going through the cave"; special ones get block replacement; not
  lake caverns like Dragon's Den. Proposal (not yet approved): carve them with vanilla's cave noise (the cheese caves)
  from `RandomStateMixin`, prototyped on Mt. Moon with renders first.
  Prototype (2026-12-03, dev switch `-Dcobbleregions.naturalCaves=<names>`, off by default): Mt. Moon is a cave route
  with no cavern, so chambers open round the route's middle stretch (`Places.hall`, carved in `ShapeFunctions.Carve`
  with vanilla's `cave_cheese` noise, kept dry in `RoadAquiferMixin`, floors and lanterns in `SurfacePaintMixin`). On
  the fixed seed: one chamber about 250 by 100 blocks, 15-24 high (the roof keeps CAVERN_COVER under shallow ground);
  the route's floor is unchanged and about 76% of the chamber floor is walkable from it. The route's skylight near
  x -430 (also without the prototype) was a vanilla noise-cave shaft coming down through the 2-7 blocks of rock over
  the arch: every cave route away from its mouths, and every natural chamber, now keeps a 4-block rock shell over its
  roof (`ShapeFunctions.roofShell`, also kept from carvers in `RoadCarverMixin`). That closed Ice Path's openings, but
  on the fixed seed Mt. Moon still opens at about x -432, z -1230: the real ground there is ~94 where the estimate
  allowed a roof at 93, and the shell doesn't show there (see the hole cover below).
  Forks, structures, bridges and block replacement (2026-12-04, same switch): `Places.buildTrails` adds side trails
  (a winding 5-wide path at its own floor, cut through any rock mass) - two off each natural route's middle, and in
  each natural cavern one from every passage end to the middle and two out to its farthest tiles. A trail away from
  the middle ends in a grotto (a domed room) holding a Cobblemon ruin chosen by style: frozen altar (ice), decaying
  crypt (dark), sunscorched ruins (volcanic), luna henge (Mt. Moon), else toppled pillars, fallen statue or unstable
  cave; the ruin's own air never cuts the rock (`StructureTemplateMixin`), which had opened a shaft to the sky in Ice
  Path. A route's chamber gets chasms across it (noise along the route, 22 blocks deep); the route crosses on a
  2-block deck with a wall railing. Exposed rock in ice, dark, volcanic, crystal and sand caves turns into that
  cave's rock (`Palettes.caveWall`); trails get a path palette and more lanterns. Tested on the fixed and a random
  seed: Mt. Moon, Ice Path, Dark Cave, Mt. Mortar, Cerulean Cave, Seafoam Islands; all four caverns open into large
  chambers (Dark Cave: 61-76% of its enclosed floor walkable from the passage).
  Tile caverns (2026-12-03, same switch, e.g. `Mt. Silver`; never a lake cavern): `Places.cavernHall` replaces the flat
  room. On the fixed seed Mt. Silver becomes chambers up to ~270 blocks across and 60-80 high, split by rock masses,
  walls wandering in from the tile edges, floor rolling about Y -25..0 (smoothed on a 16-block grid: the raw noise
  left 2-block steps that cut most of it off), level where the passage comes in and under its structure; nearly all of
  its floor is walkable from the entrance passage. A vanilla ancient city overlaps the cavern where the passage
  enters (also without the prototype); the way in stays open.
  Side caverns (2026-12-04, the maintainer's call: "turn off the natural chambers by default in long cave routes and
  replace them with a path that branches off and then leads to a natural cavern ... with substantially increased
  structure spawn rate"): natural caves are now on by default (`-Dcobbleregions.naturalCaves`, default `all`; `off`
  or a name list limits it) for tile caverns (not pool caverns) and side caverns. The old chambers along a route are
  off unless named in `-Dcobbleregions.routeChambers`. A cave route 400+ blocks long without a cavern gets a side
  passage (`Places.addSideCavern`: from the route's middle, 3.5 half-width, 12-20 blocks down) to a natural cavern
  ~64 blocks across (`Places.sideHall`, rock masses from cheese noise) holding 4 ruins of the cave's style, requested
  in `CobbleRegionsState`. Fixed seed: Mt. Moon's side cavern at -263, -1098 with 4 luna henge ruins, sealed from the
  sky. No room for one on 207-208, Mt. Coronet / Spear Pillar path, Chargestone and Twist Mountain.
  Hole cover (maintainer: "something that covers up holes ... We just don't want them to be there if we can easily
  prevent them"): roofs cap against the lowest ground within 8 blocks (`Places.coverGround`), the carver mask covers
  the whole cave-route cross-section, and `gen/HoleCover` plugs shafts from the surface into a cave (narrow ones up to
  the ground round them; wider ones with a 2-block lid level with the highest ground round them, where 4+ blocks of
  head room stay). It runs after the surface is painted and again after the features: on the fixed seed Mt. Moon's
  route had rock to Y 99 over x -432, z -1230 after the surface and the carvers, and a feature opened it afterwards.
- **Size:** L (split before starting: natural shape, the route through it, lanterns and structures, block replacement)
- **Where:** caverns in `world/Places`, `gen/ShapeFunctions`
- **Problem:** caverns are one huge, flat, regular room: 09.12.42 (east of Pewter), 09.29.20 (Seafoam Islands).
  Build them as several chambers of varied size with uneven floors and ceilings, joined by short route-like
  passages, each cave with a surface entrance (may spiral down).
- **Suggested check:** the user approves renders of two rebuilt caves, and every cavern is reachable from the surface.

### C-05 No lakes or water at cave mouths
- **Issue:** [#41](https://github.com/actualdoctornerd-ai/cobbleregions/issues/41)
- **Status:** done (2026-12-04). Lake and spring features don't start within 16 blocks of a cave mouth's cut and
  approach (`RoadClearanceMixin`), and a cave route plus 8 blocks either side stays dry from its floor to 16 above
  (`RoadAquiferMixin`): the aquifer had filled vanilla caves beside Mt. Moon's east ramp at sea level. Mouth audit:
  no water within 24 blocks of any generated mouth on the fixed seed (8 mouths)
- **Size:** S
- **Where:** `mixin/RoadClearanceMixin`, `mixin/RoadAquiferMixin`
- **Problem:** 09.14.41: a floating lake where a cave route should come out (east end of the cave east of
  Pewter).
- **Suggested check:** no water source lies within a set distance of any cave mouth, checked by the mouth audit.

### C-06 Oreburgh Gate between Oreburgh and Jubilife
- **Issue:** [#41](https://github.com/actualdoctornerd-ai/cobbleregions/issues/41)
- **Status:** todo
- **Size:** S
- **Where:** `tools/convert_atlas.py` (Route 203 cave), cave routes in `world/Places`
- **Problem:** the user didn't meet Oreburgh Gate on Route 203. Find out whether it generated, is too short, is
  bypassed, or has unreachable mouths. It should be a short tunnel the route passes through.
- **Suggested check:** walking Route 203 from Jubilife leads through the Gate into Oreburgh.

### C-07 Cave biomes with the games' spawn tables
- **Status:** in progress (2026-12-04). Maintainer: "make those locations custom biomes ... And then give them spawn
  tables"; "nothing on the in-game spawn tables should be anything more than rare ... their evolutions are allowed to
  be higher rarity"; "rarer categories are rarer"; "fill out caves a little bit more with newer generation Pokemon";
  "Cobblemon's usual levels ... Garchomp ... 55 to 65 ... Gibles ... 20 to 30"; named route caves too; Gible
  uncommon; Grand Underground "generally themed"; the Sinnoh lake caverns left out. Tables, rules and decisions in
  `docs/proposals/cave-biomes.md` (research in `docs/proposals/cave-encounters/`). `tools/gen_cave_biomes.py` writes
  one biome per cave (`cobbleregions:cave/<cave>`, a copy of a vanilla base biome), its Cobblemon spawn file and the
  place-name mapping; `gen/CaveBiomes` and `CobbleRegionsState.ownCaveBiome` set the biome inside the cave's own
  volume (cavern, cave route, chambers, side cavern, entrance passage), 6+ blocks under the ground.
- **Size:** M
- **Where:** `gen/CaveBiomes`, `world/CobbleRegionsState`, `tools/gen_cave_biomes.py`, `data/cobbleregions/worldgen/biome/cave`,
  `data/cobbleregions/spawn_pool_world/caves`
- **Suggested check:** in game, F3 shows the cave's biome inside each major cave and the surface biome above it; the
  cave's species spawn there (e.g. Gible in Wayward Cave) and nothing from outside its table.

### Sea routes

### S-01 Sea routes reach the shore
- **Issue:** [#42](https://github.com/actualdoctornerd-ai/cobbleregions/issues/42)
- **Status:** todo
- **Size:** M
- **Where:** `gen/SeaRoutes`, `gen/PortDecorator`
- **Problem:** sea routes stop short of land (Olivine's and others). Each must run to its town's pier or shore and
  meet the land route or street there.
- **Suggested check:** every sea route end is within a few blocks of a pier, shore road or street, in all regions.

### S-02 No orphan sea-route segments
- **Issue:** [#42](https://github.com/actualdoctornerd-ai/cobbleregions/issues/42)
- **Status:** todo
- **Size:** S
- **Where:** `gen/SeaRoutes` (chain building from `W` tiles), `tools/convert_atlas.py`
- **Problem:** 09.32.00, about -1726,461 (sea west of Pallet): a lone elbow of seabed path that joins nothing.
- **Suggested check:** an orphan-segment check (every chain connects places at both ends) passes in `validateRegions`.

### S-03 Sea structures keep clear of routes
- **Issue:** [#42](https://github.com/actualdoctornerd-ai/cobbleregions/issues/42)
- **Status:** done (`SEA_ROUTE_CLEAR`: every sea structure keeps 2+ tiles from any Surf route; Kyogre now 7 tiles; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `SEA_STRUCTURES` in `tools/convert_atlas.py`
- **Problem:** 10.27.02: Kyogre's site sits directly on Route 128. Keep a minimum distance from route
  centrelines; check Sky Pillar, Lugia and the other sea sites too.
- **Suggested check:** the converter reports the distance of each sea site from the nearest route, all above the
  minimum.

### S-04 Identify the water column near Kyogre
- **Issue:** [#42](https://github.com/actualdoctornerd-ai/cobbleregions/issues/42)
- **Status:** todo
- **Size:** S
- **Where:** use `/cobbleregions here` and the chunk's structure starts
- **Problem:** 10.26.20, about -1241,84,5320 (Hoenn sea east of Sootopolis): a twisting column of water standing
  above sea level, with a round feature just east of it on the minimap.
- **Suggested check:** the cause is known and fixed (grounded at sea level, or removed if it doesn't belong).

### Exit check for 1.1
Route-continuity, bridge-end, mouth-walkability and orphan-segment audits pass on two seeds.

---

## 1.2 Large features

### M-01 Raise and widen Mt. Coronet
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** todo
- **Size:** M
- **Where:** `ELEVATION_FIXES` in `tools/convert_atlas.py`, `regions/atlas/sinnoh.elevation.txt`
- **Problem:** Sinnoh's mountains should be unusually high and expansive, with a summit worthy of Spear Pillar
  (P-01). A deliberate exception to "keep mountain heights".
- **Suggested check:** the user approves an oblique render of Coronet.

### M-02 Mt. Chimney as a huge volcano with a lava crater
- **Issue:** [#44](https://github.com/actualdoctornerd-ai/cobbleregions/issues/44)
- **Status:** todo
- **Size:** L (split: elevation, lava crater lake, Groudon anchoring, rim path)
- **Where:** `tools/convert_atlas.py` (elevation, lake definition), lakes in `world/Places`, `world/Anchoring`
- **Problem:** 10.28.59: the summit is a green bowl with a water lake and Groudon's volcano sits low in it. Make a
  huge volcanic mountain, a lava crater well above today's lake (volcanic rock, magma, lava pools) and Groudon's
  cone rising out of it. Lava must not reach routes, the cable car or the Magma Hideout entrance.
- **Suggested check:** the user approves an oblique render, before it goes into a full regeneration.

### M-03 Decide on ridged mountains
- **Status:** todo
- **Size:** S (the decision); the work itself is deferred
- **Where:** see the Deferred section
- **Problem:** the ridged-mountains idea can be tried during 1.2 or left for later. Ask the project owner.
- **Suggested check:** the decision is recorded here.

### L-01 One water level for map lakes and lake structures
- **Issue:** [#45](https://github.com/actualdoctornerd-ai/cobbleregions/issues/45)
- **Status:** in progress (codex). Lake-guardian structures (Verity, Valor, Acuity) get a new `"lake"` anchor that
  sets their own water surface to the planned lake's surface (`CobbleRegionsState`, `Anchoring`,
  `Places.lakeSurfaceAt`).
- **Size:** M
- **Where:** `world/CobbleRegionsState`, `world/Anchoring`, lakes in `world/Places`
- **Problem:** Lake Acuity (10.03.08): the COBBLEVERSE lake sits at the bottom of the map's lake, half water and
  half ice, with floating stone and Uxie's island underwater. Lake Valor (10.14.35, about -5932,12248): the
  structure's lake stands raised inside the map's lake, held up by a grassy ring.
- **Suggested check:** each guardian site sits on its island above one shared water surface; Acuity freezes evenly and
  its island is reachable; no floating stone.

### L-02 No inner rings in lakes
- **Issue:** [#45](https://github.com/actualdoctornerd-ai/cobbleregions/issues/45)
- **Status:** todo (may be fixed by L-01; check first)
- **Size:** S
- **Where:** lakes in `world/Places`, `mixin/LakeCleanupMixin`
- **Problem:** 09.59.42: Sinnoh's lakes have a ring of land with trees inside them. Check Lake of Rage too.
- **Suggested check:** every map lake is one body of water out to its shore.

### L-03 No route bridges into lakes
- **Issue:** [#40](https://github.com/actualdoctornerd-ai/cobbleregions/issues/40)
- **Status:** todo
- **Size:** S
- **Where:** route planning in `world/Places`
- **Problem:** at Lake Valor a route bridge crosses the lake to the inner ring. Routes go round lake shores unless
  the games have a bridge.
- **Suggested check:** no bridge ends inside a lake that the games don't bridge.

### L-04 Rivers from the natural terrain
- **Issue:** [#45](https://github.com/actualdoctornerd-ai/cobbleregions/issues/45)
- **Status:** in progress (codex). New `gen/MaskedRidges` steers vanilla's ridge noise into a valley along atlas
  rivers; the old hand-carved parabolic channel and wide banks are replaced by a shallow bed clip
  (`Places`, `WorldMask`, `CobbleRegions`).
- **Size:** M
- **Where:** `gen/MaskedRidges`, `world/WorldMask`, rivers in `world/Places`, `gen/Bridges`
- **Problem:** south of Violet: an unnaturally carved river. Rivers should look like Minecraft's own.
- **Suggested check:** rivers follow the atlas line in natural valleys, with bridges and route crossings still working;
  the user approves renders of two rivers.

---

## 1.3 Cities and towns

### T-01 Service buildings face the town centre
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** S
- **Where:** building swaps in `mixin/ChunkGeneratorMixin`
- **Problem:** Pallet's Pokémon Center and Mart face away from the centre (Ash's house faces it correctly).
- **Suggested check:** a facing audit confirms every Center, Mart and gym door faces the town centre or its street.

### T-02 Story-building yards count as footprint
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** S
- **Where:** `mixin/ChunkGeneratorMixin` (overlap removal)
- **Problem:** 08.51.08: a house overlaps the outer fence of Ash's house.
- **Suggested check:** an overlap audit (boxes including fences and yards) passes for every story building.

### T-03 City gyms take a whole plot
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** S
- **Where:** `gen/Cities` (gym plot), city metadata from `tools/package_cities.py`
- **Problem:** 10.20.18 (or the next shot): Veilstone's gym cuts through another building.
- **Suggested check:** the overlap audit passes for city plots too.

### T-04 Every town has its minimum buildings, Center and Mart
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** M
- **Where:** `mixin/ChunkGeneratorMixin`, village caps in `tools/convert_atlas.py`, `command/StructureCheck`
- **Problem:** some Johto towns are too small and some lacked a Center. Rule: at least 10 buildings counting
  Center, Mart and gym, exactly one gym where the games have one.
- **Suggested check:** a town-completeness audit (from generated structures, not the plan) passes for every town.

### T-05 New Bark smallest in Johto, Cherrygrove just above it
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** done for New Bark (`SMALL_VILLAGE`: BCA's small village, no big centre piece; verified 2026-12-02 on the fixed seed and a random seed). Cherrygrove was done earlier
- **Size:** S
- **Where:** `VILLAGE_STYLE` and building caps in `tools/convert_atlas.py`
- **Problem:** New Bark (09.42.40) "should not have the huge structure in the middle. It should be the smallest
  one in that region." Cherrygrove "should be just a bit bigger than new bark town" (capped just above New Bark,
  done 2026-12-01). No other size ordering was asked for.
- **Suggested check:** New Bark has the fewest buildings in Johto and no large structure in its middle.

### T-06 Grow Ecruteak
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo. A higher minimum building count and a deeper copy of the same cherry village were tried and dropped (the village already counts 24 buildings; the copy came out smaller). Growing it needs a different village style: the maintainer's call
- **Size:** S
- **Where:** `tools/convert_atlas.py`
- **Problem:** Ecruteak is "Still too small though. None of the towns should be that small." (Both towers are correct.)
- **Suggested check:** Ecruteak has a larger village that the towers don't dwarf.

### T-07 Fill Eterna with small city buildings
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** M
- **Where:** `TOWN_BUILDINGS` in `tools/convert_atlas.py`, kit structures under `data/cobbleregions/worldgen`
- **Problem:** Eterna is too small. Fill it with Cobble Regions' low-rise city kit buildings so it reads as a
  small city around the Team Galactic building. Keep its gym, Center and Mart.
- **Suggested check:** Eterna generates with kit buildings and passes the completeness audit.

### T-08 Sunyshore built from matching city pieces
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo (partly done: 4 kit buildings added, beach style dropped)
- **Size:** M
- **Where:** `TOWN_BUILDINGS`, `TOWN_MAX_BUILDINGS` in `tools/convert_atlas.py`
- **Problem:** 10.13.17: clashing styles. 3 ordinary BCA cottages remain. Everything should match the walkways,
  Center, Mart and gym; the full fix is a small kit-built town like Eterna.
- **Suggested check:** no village cottage remains in Sunyshore.

### T-09 Big-city streets and car parks all connect
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** M
- **Where:** `prototypes/skyscrapers/build_cities_dense.py`, `gen/Cities`
- **Problem:** in the big cities, some streets and car parks are isolated. They may dead-end but must join the
  network.
- **Suggested check:** a flood-fill check from the main roads reaches every street and car park, for every city.

### T-10 Harbours open to the sea
- **Issue:** [#43](https://github.com/actualdoctornerd-ai/cobbleregions/issues/43)
- **Status:** todo
- **Size:** S
- **Where:** `gen/SuburbBand`, `gen/CityHarbour`
- **Problem:** 09.39.08: Goldenrod's outer band still cuts across part of the harbour. Check Slateport and
  Lilycove too.
- **Suggested check:** the outer band stops at every harbour and the basin is open to the sea.

### T-11 Pastoria in the marsh biome
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** done (`TOWN_BIOME`: Pastoria keeps the swamp biome; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `BIOME_FIXES` in `tools/convert_atlas.py`
- **Problem:** Pastoria sits in a different biome from the Great Marsh around it.
- **Suggested check:** the marsh biome covers the town with buildable ground.

---

## 1.4 Points of interest

### P-01 Spear Pillar on Coronet's summit
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** in progress. `SUMMIT_SITES` in the converter puts Spear Pillar on the highest broad ground near
  its atlas spot, 4+ tiles from any town, raises the 5x5 tiles around it to the top elevation level, and gives it a
  64-block levelled top (verified 2026-12-02 on the fixed seed and a random seed: grounded, away from Celestic).
  Open: on the random seed the flat top sits in a saddle below taller crags, because the top elevation level makes
  the most jagged terrain. A real summit plateau needs a per-tile erosion override (Java: `WorldMask`/`Landmass`).
  2026-12-04: plateau tiles added. The converter writes the summit's 5x5 block as `9p` in the elevation map; `Landmass`
  gives `p` tiles `plateauErosion` (-0.82) and `WorldMask.ridges` pins their ridge noise to a peaks value of 0.30 on the
  rim rising to 0.50 two tiles in (below vanilla's jaggedness band), so the top is one broad smooth plateau climbing
  toward the pillar (about y 198 -> 212 in vanilla splines). `validateRegions` checks Spear Pillar sits on full plateau
  at its crown. Needs a fresh world on two random seeds (Spear Pillar at -7240, 11160).
  Checked 2026-12-04: on the fixed seed the pad sits on a broad top at about Y 205 and the nearest taller crags are
  ~230 blocks away; on the random seed a ~235 hump stands inside the plateau ~120 blocks west of the pad (about 208).
  Summit cap (2026-12-04, the maintainer chose "approach A"): `Places.summitCap` caps the ground over every plateau pad
  at pad + 6, fading out as (1-w)^2 * 300 with the plateau weight w past the plateau's edge (`ShapeFunctions` Keep 0,
  Target -1 above the cap). Fixed seed: plateau tops out at 212 with the pad at ~205; random seed: the 235 hump is now
  ~215, level with the plateau. Awaiting an oblique render for approval.
- **Size:** M (after M-01)
- **Where:** Spear Pillar entry in `tools/convert_atlas.py`, `world/Anchoring`
- **Problem:** 10.07.14: Spear Pillar generated right next to a town. It must stand on one of Coronet's highest
  points, grounded.
- **Suggested check:** it is on the summit and passes the grounding audit.

### P-02 Cave route to Spear Pillar
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** in progress. 'Mt. Coronet / Spear Pillar path' (SUMMIT_SITES) runs from Spear Pillar's flat top south to
  beside Hearthome. 2026-12-02, fixed and random seed: both mouths open, no stretch steeper than 0.3 near either mouth,
  the steepest 20-block stretch 0.52 / 0.42 (mid-route, where it follows dips in the ground above). Open: on the random
  seed the flat top sits at the foot of a much higher peak (see P-01), so the route runs under that peak.
- **Size:** M (after P-01 and C-01)
- **Where:** `tools/convert_atlas.py` (caves), cave routes in `world/Places`
- **Problem:** a cave route through Coronet should rise to an exit at the summit beside the pillar.
- **Suggested check:** a player can walk from a Coronet route to Spear Pillar through the cave.

### P-03 Sinnoh League sequence
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** todo
- **Size:** M
- **Where:** League setup in `tools/convert_atlas.py`, `gen/RouteCenters`, cave routes
- **Problem:** Route 223 from Sunyshore is right. Where it lands there should be a Pokémon Center, then the
  Victory Road cave route, exiting at the League, whose front faces south.
- **Suggested check:** the sequence generates in order and the League is grounded and faces south.

### P-04 Sprout Tower north of Violet
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** todo
- **Size:** M
- **Where:** `tools/convert_atlas.py` (landmark "Sprout Tower"), a placement-time block processor
- **Problem:** the planned stand-in wasn't found or recognised. Reuse COBBLEVERSE's Bell Tower
  (`cobbleverse:bell_tower`) with the gold swapped out at placement time. Never copy or edit the COBBLEVERSE file.
  Keep any Ho-Oh spawner, NPC or loot out; map-placed only.
- **Suggested check:** the tower stands on Violet's north side, grounded, joined to the streets, with no gold.

### P-05 Valley Windworks due east of Floaroma
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** done (near-town landmarks keep to the hinted direction and prefer the town's surrounding biome; Windworks due east of Floaroma; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `tools/convert_atlas.py` (`cobbleverse:wind_plant`), `BIOME_FIXES`
- **Problem:** it generated off the line east of Floaroma and in a different biome.
- **Suggested check:** it stands due east of Floaroma on Route 205, inside Floaroma's flower biome.

### P-06 Dynamax tree grounded without snow
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** done (pad sink 1 instead of 15; `cobbleregions:dyna_tree` swaps the template's built-in snow for cherry leaves at placement; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** "Ramanas Park (2)" in `tools/convert_atlas.py` (pad, depth 15), surface painting
- **Problem:** 10.09.34, about -7868,12877: `cobbleverse:dyna_tree` stands in a square sunken pit with snow on
  top. The tree and its place are fine.
- **Suggested check:** it stands on blended ground with no pit and no snow.

### P-07 Mt. Chimney cable car that helps
- **Issue:** [#44](https://github.com/actualdoctornerd-ai/cobbleregions/issues/44)
- **Status:** todo
- **Size:** M (with M-02)
- **Where:** `gen/SetPieces`, `gen/LeagueLink` (teleport pattern)
- **Problem:** 10.31.14: base -4254,64,4307 and summit -4254,117,4247 are only 60 blocks apart, far below the
  rim (ground up to Y 189). The base should be low near Lavaridge, the top near the crater rim, with a teleport
  button between them.
- **Suggested check:** the user approves it in the M-02 render, and the teleport works both ways.

### P-08 Ilex Forest and an open Route 34
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** todo
- **Size:** S
- **Where:** `BIOME_FIXES` and the Ilex Forest area in `tools/convert_atlas.py`
- **Problem:** west of Azalea should be heavy forest with Route 34 running through it; north of it, around the
  Day Care south of Goldenrod, open lowland.
- **Suggested check:** the biome map shows dense forest round the route and open plains north of it.

### P-09 No tiny out-of-climate biomes
- **Issue:** [#46](https://github.com/actualdoctornerd-ai/cobbleregions/issues/46)
- **Status:** todo
- **Size:** S
- **Where:** biome placement and `SMOOTHING` in `tools/convert_atlas.py`
- **Problem:** 10.06.14: small patches of dappled forest and plains in Sinnoh's frozen north.
- **Suggested check:** the converter reports no biome patch below a minimum size or outside its climate band.

### Exit check for 1.4
Every map-placed site is grounded, reachable by a route, and in the right place against the games.

---

## Gate 1

Full regeneration on a fresh random seed; the project owner playtests all regions and logs new issues here.
Repeat 1.x until a playtest finds only small things.

---

## 2. Lock the geography

### G-01 Review pack: Kanto
- **Status:** todo
- **Size:** M
- **Where:** `tools/render_cobbleregions_maps.py`, render scripts
- **Problem:** top-down map and oblique views beside the game's map and key screenshots, plus an OK/change
  checklist for the owner.
- **Suggested check:** the owner has marked every item.

### G-02 Review pack: Johto
- **Status:** todo
- **Size:** M
- **Where:** as G-01
- **Problem:** as G-01, for Johto.
- **Suggested check:** the owner has marked every item.

### G-03 Review pack: Hoenn
- **Status:** todo
- **Size:** M
- **Where:** as G-01
- **Problem:** as G-01, for Hoenn.
- **Suggested check:** the owner has marked every item.

### G-04 Review pack: Sinnoh
- **Status:** todo
- **Size:** M
- **Where:** as G-01
- **Problem:** as G-01, for Sinnoh.
- **Suggested check:** the owner has marked every item.

### G-05 Cave checklist
- **Status:** todo
- **Size:** M
- **Where:** `tools/convert_atlas.py` (caves, caverns); `validateRegions` totals
- **Problem:** check every game cave exists with entrances on the right routes. The list per region is in
  ROADMAP.md 2.2 (Mt. Moon to Turnback Cave).
- **Suggested check:** each cave on the list is ticked or has its own task.

### G-06 Elevation tuning
- **Status:** todo
- **Size:** M
- **Where:** `ELEVATION_FIXES` in `tools/convert_atlas.py`
- **Problem:** mountain ranges where the games have them, at the right relative heights (Coronet and Silver the
  tallest; Kanto's lowlands gentle); lowlands lower than mountains everywhere.
- **Suggested check:** the owner approves oblique renders of each range.

### G-07 Biome tuning with the owner's feedback
- **Status:** todo
- **Size:** M per region
- **Where:** `BIOME_FIXES` in `tools/convert_atlas.py` (each change with the owner's reason)
- **Problem:** some biomes look wrong in game though right on paper. Render a biome map and in-game screenshots
  of each area beside the game's look.
- **Suggested check:** every area the owner marked is changed or explicitly kept.

### G-08 Geography freeze
- **Status:** todo
- **Size:** S
- **Where:** `regions/atlas`, converter settings
- **Problem:** once every region is signed off, copy the atlas and converter settings to a dated folder.
- **Suggested check:** the frozen copy exists; geography changes from then on need the owner's OK.

---

## 3. Final quality check

### Q-01 Three-seed regeneration with all audits
- **Status:** todo
- **Size:** M
- **Where:** `command/StructureCheck`, `command/Grounding`, all audits added in phase 1
- **Problem:** grounding, overlaps, facing, route continuity, bridge ends, cave floors and mouths, street
  connectivity and town completeness must all pass on 3 fresh seeds.
- **Suggested check:** all pass; logs show no new errors (known COBBLEVERSE template noise excepted).

### Q-02 Generation speed without pregeneration
- **Status:** todo
- **Size:** S
- **Problem:** players exploring a new world must not hit unacceptable chunk generation lag or memory use.
- **Suggested check:** timings and memory are measured and recorded, and agreed as acceptable.

### Q-03 Layer tests
- **Status:** todo
- **Size:** M
- **Problem:** new worlds with: Fabric API only; + Terralith; + Cobblemon; full COBBLEVERSE; COBBLEVERSE with the
  optional mods. Each must generate without errors and give what README promises.
- **Suggested check:** each layer has a test world and a short result note.

### Q-04 Multiplayer and install
- **Status:** todo
- **Size:** S
- **Problem:** dedicated server with a client joining: spawn in Pallet, teleporters (League link, cable car) work
  for several players. Install from the release files exactly as INSTALL.txt says.
- **Suggested check:** both pass.

### Q-05 Final playtest
- **Status:** todo
- **Size:** M
- **Problem:** the owner plays each region in the games' route order and signs off.
- **Suggested check:** signed off.

### Q-06 Release prep
- **Status:** todo
- **Size:** S
- **Where:** `share/`, `CREDITS.md`, `fabric.mod.json`
- **Problem:** release files, credits and licence check for every mod and datapack used (no COBBLEVERSE content
  shipped; Terralith credit), hear back from LUMYVERSE before posting publicly, listing text and screenshots.
- **Suggested check:** all done.

---

## Housekeeping

### K-01 Fix stale doc paths after the docs move
- **Status:** todo (wait until codex's batch lands)
- **Size:** S
- **Where:** `gen/SetPieces.java:31` and `mixin/ChunkGeneratorMixin.java:376` (mention `docs/poi-audit-2026-11.md`);
  `tools/convert_atlas.py` (mentions `docs/{scale,city-styles-proposal,ruins-and-landmarks-proposal,
  poi-audit-2026-11,ports-and-coastal-towns,biome-audit,biome-smoothing}.md`). The prototypes,
  `tools/package_cities.py` and `tools/render_biome_audit.py` are already updated.
- **Problem:** those docs moved to `docs/research/` with the same file names.
- **Suggested check:** `grep -rn "docs/" src tools` only finds paths that exist.

### K-02 Split Places.java
- **Status:** todo (after codex's batch lands)
- **Size:** L (plan the split first: towns, roads, caves and caverns, lakes and rivers, pads)
- **Where:** `world/Places.java` (2967 lines)
- **Problem:** one file holds every kind of place; hard to navigate and to work on in parallel.
- **Suggested check:** split into smaller classes with no behaviour change (same map renders and audit results on a
  fixed seed).

### K-03 Split CobbleRegionsState.java
- **Status:** todo (after codex's batch lands)
- **Size:** M
- **Where:** `world/CobbleRegionsState.java` (1087 lines)
- **Suggested check:** split with no behaviour change, as K-02.

### K-04 Split ChunkGeneratorMixin.java
- **Status:** todo (after codex's batch lands)
- **Size:** M
- **Where:** `mixin/ChunkGeneratorMixin.java` (821 lines): move the town and landmark logic into `gen/`, keep the
  mixin a thin hook.
- **Suggested check:** split with no behaviour change, as K-02.

### K-05 Split convert_atlas.py
- **Status:** todo (after codex's batch lands)
- **Size:** L (plan first: tables, biome passes, places, writers)
- **Where:** `tools/convert_atlas.py` (3896 lines)
- **Suggested check:** a package of modules; converting the atlas gives byte-identical output.

### K-06 Unit tests
- **Status:** todo
- **Size:** M
- **Where:** `src/test` (only holds the `ValidateRegions` tool today)
- **Problem:** add JUnit tests for the pure parts: config parsing, matrix parsing, structure rules matching,
  route geometry, landmass sampling.
- **Suggested check:** `./gradlew test` runs real tests and CI runs them.

### K-07 Archive the agent notes
- **Status:** todo (after the 2026-12-01 fixes land)
- **Size:** S
- **Where:** `docs/agent-notes/`
- **Problem:** session handoffs with local paths; their content now lives in this file.
- **Suggested check:** the folder is gone from the published repo.

### K-08 Git, GitHub repo and CI
- **Status:** done (github.com/actualdoctornerd-ai/cobbleregions; CI green on the first push)
- **Size:** S
- **Problem:** set up the repository. The CI workflow is written (`.github/workflows/build.yml`: build plus
  `validateRegions` on both atlases) but has never run.
- **Suggested check:** CI is green on the default branch.

### K-09 Contact links in fabric.mod.json
- **Status:** done
- **Size:** S
- **Where:** `src/main/resources/fabric.mod.json`
- **Suggested check:** homepage, sources and issues links point at the public repo.

---

## Done

- Rename from Tidemark to Cobble Regions (2026-12-01).
- Pillager outposts denied on the whole map (`OUTPOST_BANS`, 2026-12-01).
- Cherrygrove and Azalea switched to a standard village style; Cherrygrove capped just above New Bark
  (2026-12-01).

## Deferred

Not part of completion unless the owner asks.

- **Unova:** points of interest, gyms and League. Unova generates as land only today.
- **Ridged mountains:** a heightmap-based approach for realistic ridges, to be prototyped on Mt. Silver first
  (see M-03).
