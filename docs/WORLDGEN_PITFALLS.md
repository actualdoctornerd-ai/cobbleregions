# World generation pitfalls

Read this before you change any terrain, structure, road, cave or water code. It explains how Minecraft's generation
actually runs, the mistakes this project keeps making, and how to check a change properly. Written 2026-12-04 from
`docs/TASKS.md`, the git history, the fix notes in the code, and the 2026-12-04 playtest.

## 1. Why this exists

Too many fixes in this repo fixed one sighting and then broke again, or broke something next to it. Most of them
weren't hard problems. They came from not knowing which generation step a pass runs in, what that step can see,
and which other passes write the same blocks. A lot of the code also writes blocks after the fact to cover up an
earlier planning mistake. Spend ten minutes here before you spend a day on a fix.

## 2. How Minecraft generation runs (the parts that matter here)

### Chunk statuses, in order

Each chunk goes through these statuses. Different chunks are at different statuses at the same time, on many threads.

| Status | What happens | What this means for us |
|---|---|---|
| `structure_starts` | Each structure set decides whether a start falls in this chunk. If it does, the whole start is laid out (every jigsaw piece's box) and saved. No blocks yet. | `StructureMixin` (deny rules, `toSeabed`, off-road check) and `ChunkGeneratorMixin.createStructures` (forced towns and landmarks, `Anchoring`) run here. Heights come from `getBaseHeight`, which evaluates the noise. The real terrain doesn't exist yet. |
| `structure_references` | The chunk records every start within 8 chunks whose pieces reach it. | A start's pieces must stay within 8 chunks of its start chunk, or the far pieces are never built. This is why `Anchoring` clamps its moves. |
| `biomes` | Biomes are sampled (one per 4x4x4). | `MultiNoiseBiomeSourceMixin`, `CityBiome`, cave biomes. |
| `noise` | The final density fills the chunk with stone, air, water and lava. Aquifers decide the fluid. The Beardifier adds or removes ground round nearby structure pieces. | `MaskedContinents/Erosion/Ridges` and `ShapeFunctions` (Keep, Target, Carve, Bias) live here. `RoadAquiferMixin` keeps cuts dry. |
| `surface` | Surface rules paint grass, dirt, sand and so on, by depth below the surface. | `SurfacePaintMixin` paints roads, decks and tunnel floors at its TAIL (`gen/SurfacePaint`). |
| `carvers` | Old-style caves and ravines are cut, and they're flooded below the fluid level. | They run after our painting. `CarverGuardMixin` marks the road corridor in the carving mask so carvers skip it. |
| `features` | Structure pieces and features are placed, step by step (see below). The worldgen heightmaps are replaced by the final ones. | Foundations, aprons, cuts, cities, road finishing (`ChunkGeneratorMixin` at `applyBiomeDecoration` TAIL) run here. |
| `initialize_light`, `light`, `spawn`, `full` | Light, initial mobs, conversion to a normal chunk. | Rarely matters, except that blocks placed with the wrong update flags can leave lighting or fluid glitches. |

The exact neighbour radius each status waits for is set in vanilla's `ChunkPyramid` (1.21). The 8-chunk reach for
structure references and the 3x3 region for features are certain; the rest were not checked line by line.

### What each step can see

- **Noise and surface** see only their own column and the noise. They can't read blocks from other chunks.
- **Features** run in a `WorldGenRegion` of 3x3 chunks. A feature that starts in this chunk may write into its 8
  neighbours. So **a neighbour's tree, lake or boulder can write into a chunk after that chunk's own
  end-of-features hook has run.** This is why `FeatureStartMixin` / `FeatureGuard.denyStart` stops features from *starting* near roads, and
  `FeatureGuard` refuses a feature's writes into a road's headroom or a cave's rock roof, instead of cleaning up afterwards.
- **Structure pieces** are placed one chunk at a time. Each chunk builds only the part of each piece inside its own
  box. Nothing in a structure can react to blocks placed later by the next chunk.

### Decoration steps

Inside `features`, the 11 steps run in this order: `raw_generation`, `lakes`, `local_modifications`,
`underground_structures`, `surface_structures`, `strongholds`, `underground_ores`, `underground_decoration`,
`fluid_springs`, `vegetal_decoration`, `top_layer_modification`. In each step the structure pieces go first, then
the features. That means lakes come before villages, while springs, trees and snow come after every structure. A
tree can grow in the hollow under a building's overhang (`buildFoundations` notes this). Features don't respect
structures unless something stops them.

### The noise router and final density

- The ground is wherever `final_density > 0`. Vanilla works it out on cells 4 wide, 8 tall and 4 deep and
  interpolates between their corners. So anything inside `interpolated(...)` can't make a step smaller than a
  cell. Our `ShapeFunctions` sit outside the interpolation and run on every block: they're exact but cost more.
- Vanilla's overworld final density is roughly `min(squeeze(0.64 * interpolated(blend(... + beardifier ...))),
  noodle caves)`. Cheese caves, spaghetti caves and the cave entrances that open at the surface are all part of that
  density. Noodle caves are applied after the squeeze.
- Ours wraps the result: `min((final + Bias) * Keep + Target, Carve)` (`RandomStateMixin`). Keep = 0 in a town or
  road core throws away *everything* vanilla had there: hills, caves, aquifer shape, and the beard of any structure.
- **Aquifers** decide whether open space below the local fluid level is water, lava or air. Sea level is 63. Local
  fluid levels vary, and lava is used deep down. A cut or carved void below the water table floods unless
  `RoadAquiferMixin` keeps it dry.
- **The Beardifier** is a marker inside vanilla's final density. During real chunk generation it raises ground under
  structure pieces that use `beard_thin`/`beard_box` (up to about 12 blocks round them) and clears ground inside them.
  `bury`/`encapsulate` bury the piece. **Outside a real chunk (our `HeightEstimator`, `SinglePointContext`) the marker
  gives 0**, so the estimator never sees beards. (Read from vanilla's design; check the decompiled
  `DensityFunctions.BeardifierMarker` before you rely on it.)

### Heightmaps

- Until `features` finishes, only `WORLD_SURFACE_WG` and `OCEAN_FLOOR_WG` exist. The final heightmaps
  (`MOTION_BLOCKING` and others) come after.
- `ChunkGenerator.getBaseHeight(x, z, type, ...)` doesn't read blocks. It **evaluates the noise column**. That
  includes our shaping, but not surface paint, carvers, features or structures. Chunk mods may not have primed the
  `_WG` heightmaps (`Ground.topBlock` scans for the real top block for this reason).

### Structures

- **Placement:** a structure set's `random_spread` (`spacing`, `separation`, `salt`) or `concentric_rings`, plus
  `frequency` and `exclusion_zone`. The biome is checked at the start position. A modded structure can be in **its
  own set**, with no vanilla tag.
- **Jigsaw:** `start_height` is absolute, or an offset from `project_start_to_heightmap`. `size` is the depth (0-20).
  `max_distance_from_center` is at most 128 horizontally (the wiki says 116 when `terrain_adaptation` isn't `none`;
  this wasn't checked for 1.21.1). **Rigid** pieces keep the height chosen at layout time. **Terrain-matching**
  pieces (paths, streets) follow `WORLD_SURFACE_WG` column by column when they're placed. So a rigid village house
  is set on the ground as the noise looked when the village was laid out (`levelStrays` exists for this reason).
- **Fixed heights:** some structures ignore the ground. The ocean monument is built at a fixed Y (39, according to
  the fix note in `StructureMixin`) and fills pillars down to the floor under it. Ours are buried or sea-anchored
  landmarks. Shipwrecks and ocean ruins find the ocean floor from the heightmap when their pieces are placed.
- **Structures bring their own terrain:** beards, their own ponds, shore rings, plinths, fill-down pillars,
  air-filled template blocks that cut rock. All of that is designed for vanilla terrain, not ours.

### Determinism and threads

Vanilla already generates chunks on worker threads, and C2ME runs more of them in parallel. Any chunk may generate
first, or years later after a restart. Every value must come from the map, the seed and the noise, never from blocks
already in the world or from which chunk happened to ask first. Shared caches must give the same answer whichever
thread fills them.

## 3. Mistakes this project keeps making

### 3.1 One surface, two height sources

**Pattern:** two pieces of code each decide the height of the same ground, and they meet in a wall.
**Examples:** the cave-mouth approach and the road grade were separate height fields: a trench beside Hearthome and
an embankment 6-8 blocks high at Ravaged Path (`Places.profile`, "Level across a cave mouth's approach"). A road in a
town's blend ring held its own grade while the ring sloped away: walls at every hillside city exit (`Places.column`,
Saffron Route 7 ran 15 blocks above the ring). Two bridge spans on either side of one valley: each deck took its
height from its own segment while the road blended the segments, so the ends were 4-5 blocks off (Route 216-217).
**Rule:** each surface has one owner. If two shapers overlap, blend them as one field, either in `Places.column` or
by pinning one profile to the other. Never let two passes each "fix" the same blocks.

### 3.2 Several passes, different reference heights

**Pattern:** several passes reshape the same ground, and each has its own idea of the level the ground should meet.
**Examples:** buildings placed by their box bottom instead of the entrance floor (H-01: every Center, Game Corner and
Day Care stood high). Today a Pokémon Center was sunk 4 blocks so its door met the ground, but its box bottom was
recorded as the level for the cut pass, which dug a stepped pit round it (`addInsertFoundation`). The guardian pond
floor was shallower than the planned lake bed: a ring under the water.
**Rule:** name the reference in the code. There are three kinds of height. Natural ground is `HeightEstimator`,
before shaping, with no beards. Shaped ground is `getBaseHeight` or the final density. Actual blocks are what you
see after surface, carvers, structures and features. For buildings, use the entrance floor
(`StructureReference`). Every pass that touches the same thing (foundation, apron, cut, audit) must use the same
value.

### 3.3 A fix applied at one boundary only

**Pattern:** a rule is enforced on the common path and skipped on a special case.
**Examples:** switchbacks were only added between route tiles, never on the town-to-route link, so a road climbed
about 110 blocks in about 60 out of a town. The grade limit was then undone by the "lift out of a deep cut" step,
which re-ran only the downhill limit passes (`Places.profile`, `if (lifted)`). Cave floors were grade-limited only
near the mouths at first (C-01, fixed 2026-12-03).
**Rule:** list every way into the code you're changing: town links, connectors, bridge routes, sea gaps, cavern ends,
city exits. After any step that changes heights, run *all* the limits again, or assert them at the end.

### 3.4 Third-party and vanilla structures assume vanilla terrain

**Pattern:** a structure with fixed heights or its own terrain conflicts with ground the mod planned.
**Examples:** the mod deepens the ocean, so the ocean monument (fixed Y) and Mega Showdown sites floated on pillars
(`StructureMixin.toSeabed`). Lake guardians (Legendary Monuments) brought their own water at a fixed template
height (L-01), their own shore ring stood as land inside the planned lake, and their pond floor didn't match the
lake bed. A beard sealed a cave-route mouth under a ruin's plinth (`BEARD_CLEARANCE`). A ruin spawned on a route
bridge (B-04).
**Rule:** for any structure that can appear in shaped terrain, ask what height it uses, what terrain it brings
(beard, pond, shore, pillars, air blocks) and what it expects round it. Fix it at the start (move pieces, drop pieces,
anchor) and then look at its blocks.

### 3.5 Replacing vanilla generation instead of shaping it

**Pattern:** the mod carves its own smooth shape where vanilla already makes good terrain.
**Examples:** hand-carved parabolic rivers looked artificial (L-04: now vanilla's valley, steered with
`MaskedRidges`). Caverns were one flat room (C-04). Cave chambers were one smooth per-block void that replaced
vanilla's cave texture, with the route floor left as a 2-block deck floating over a lower cave floor
(`ShapeFunctions.Bias` and the "embedded into the floor" fix in `Places.column`).
**Rule:** steer vanilla's inputs (continents, erosion, ridges, cave noise bias) and let vanilla make the shape.
Carve only what must be exact (a road bed, a tunnel corridor). Then check that the new shape and the old one
(route floor, deck) still meet.

### 3.6 Fallbacks that hide a planning failure

**Pattern:** a late pass "fixes" the blocks, so a broken plan looks fine in logs and half-fine in game.
**Examples:** roads in a waterside town's blend ring were pulled under the water and painted as planks on the water
(`RoadPaint`, then `SurfacePaintMixin.paintRoad`, Floaroma Route 205). Foundations filled 24 blocks of stone under a harbour, leaving
a square slab in the deep ocean (`Cities`, "nothing is filled under it"). A cave mouth sat below the river beside
it, leaving an unsupported water wall (Wayward Cave, `mouthFloor`).
**Rule:** if the fallback fires, the plan was wrong. Fix the plan (the grade, the level, the footprint). Make the
fallback log once with coordinates, so the audits catch it.

### 3.7 Allow and deny lists that miss modded content

**Pattern:** a list matches vanilla ids or tags, and modded content slips through.
**Examples:** Terralith fortified villages and COBBLEVERSE special villages still spawned, because the ban only knew
`minecraft:villages` and `#village` (`randomAllowed` now matches the set's members, the tag and the name). Lakes
and springs from packs cut roads (W-01).
**Rule:** match by behaviour (structure type, step, terrain adaptation, set membership, feature class) and by tag
and by name. Test with the full COBBLEVERSE pack plus Terralith, not vanilla alone.

### 3.8 Values cached before the terrain is known

**Pattern:** a value is worked out once, too early, and kept forever.
**Examples:** mouth floors, tunnel ground, cavern floors and town heights were cached the first time something asked
for them. Sometimes that was before the `HeightEstimator` existed, so they kept the placeholder Y 64 (Diglett's west
mouth on a hillside at 97). Villages were laid out before their town mask flattened the ground. Throwaway
`RandomState`s with other seeds would set heights (`RandomStateMixin` checks the seed).
**Rule:** cache only once `estimator != null`, and only from the world's real seed. Ask what happens if this runs
first, on any thread, before anything else is known.

### 3.9 Tuned on one spot, verified by log lines

**Pattern:** a fix is "verified" by a log line or by a single location.
**Examples:** the guardian lakes were logged as "Y62 -> Y63", but in game the shore ring and the shallow pond floor
were still there. Diglett's mouth was fixed on one seed and blocked again on the third. Spear Pillar's plateau was
fine on the fixed seed and had a hump rising to Y 235 on a random one.
**Rule:** a log line proves that code ran, not that the blocks are right. Look at the blocks on at least two random
seeds. Never tune a constant until one world looks right.

## 4. Before you change terrain, structure, road, cave or water code

Answer these in your task notes first:

1. **Which status and hook** runs this code? What has already happened to these blocks, and what runs afterwards
   (carvers, structures, features in later steps, the neighbours' features)?
2. **What can it see?** Its own column (noise), its own chunk, a 3x3 region (features), or only the plan? Does the
   answer depend on chunk order or thread?
3. **Who else writes these blocks or this height?** Search `Places.column`, `ShapeFunctions`, `gen/SurfacePaint` (with `RoadPaint` and `CavePaint`),
   `buildFoundations` (aprons, cuts), `Cities`, `RoadDecorator`, `FeatureGuard`, `RoadAquiferMixin`, beards, and
   vanilla features.
4. **Which height reference** (natural, shaped or actual; box bottom or entrance floor)? Is it the same one the other
   passes and the audit use?
5. **Every case:** over water, over deep ocean, in a lake, beside a river, on a cliff, at a cave mouth, over a
   tunnel or cavern, in a town core, a blend ring, a city band, at a town link, on a bridge, on a sky island.
6. **Modded content:** COBBLEVERSE, Terralith, Legendary Monuments, CTOV, BCA, CCS. Do their structures and
   features obey your rule? Do they come in through sets or tags you didn't list?
7. **Every seed:** is every value computed from the map, the seed and the noise? No hard-coded Y. No constant tuned
   on one spot.
8. **Is this a fallback?** If so, what plan failure does it hide, and where should the fix really go?

## 5. How to verify

- Build, then `./gradlew validateRegions` on `regions/atlas` and `regions/atlas-test`.
- In-game checks are the maintainer's ([AGENTS.md principle 4](../AGENTS.md#principles)). When one is requested,
  use a **fresh** world (a new name): an old world never shows the change. See [guides/testing.md](guides/testing.md).
- **Look at the blocks.** Use top-down and oblique renders (`tools/worldmap/topmap.py`, `compose.py`,
  `oblique.py`). Also make **side cuts**: a vertical slice across the road, mouth, lake shore or building edge,
  showing the actual blocks. No script exists for that yet. Adding one to `tools/worldmap/` (it reads the same
  region files) is worth it.
- **Read the plan before guessing.** `-Dcobbleregions.probe=x,z;x,z` logs the planned column at each point (road,
  tunnel and river names, floors, `flatH`, water) and, for a road, its fixed points and grade every 5 blocks, as
  soon as the world's terrain is known. Use it to find which step put a height wrong before changing code: it showed
  that a town's blend ring, not the road profile, lifted the road into the Hearthome cave mouth.
- **Run the audits:** `-Dcobbleregions.checkStructures=special` (grounding, entrance floors), `checkStructures=roads`
  or `roadgaps`, `/cobbleregions checkstructures`, `/cobbleregions here`, and the dev logs `columnLog` and
  `tunnelLog` (`command/CobbleRegionsCommand`, `command/StructureCheck`, `command/Grounding`). If no audit covers
  your problem, extend one.
- In the report, say what the blocks showed, where (coordinates and seed), and what is still open.
