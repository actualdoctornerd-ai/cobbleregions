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

## 2026-12-10 playtest

Fresh world `Test World 2`, on the jar of 2026-12-09 (before P-03, P-04, P-10 and P-13). Confirmed good: the Surf route to the Sinnoh League, Centers and
Marts, the cities, small towns' ground, the ports, Routes 22-23, 26-27, 28 and 45-46, Spear Pillar, the Lake of Rage, biome names on the Pokénav.

### P-20 Sinnoh League behind a waterfall
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): Route 223 ends in a cove under a 30-block waterfall; at the top a red Center and Victory Road's entrance, and the League stands higher.
- **Size:** M
- **Where:** Sinnoh map, `world/RouteNetwork`, `world/Columns`, `gen/`
- **Problem:** Route 223 should end at a large waterfall, about 30 blocks tall, that a player climbs; at the top a red Pokémon Center and Victory Road's entrance, then Victory Road (a cave route) to the League, which stands higher than it did. No long land stretch at the end of the sea route. The land may grow a little to the south.

### P-22 Hoenn League behind a waterfall
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): Route 127-128 ends under a 30-block waterfall; Ever Grande and its Center stand level with its top, Victory Road climbs from there through the hill, and the League stands on a cliff north of it.
- **Size:** M
- **Where:** Hoenn map, `world/TownShape` (a town's `overSea`)
- **Problem:** The Hoenn League's island should stand higher, set up like Sinnoh's: a waterfall on the south, a Pokémon Center, Victory Road, then the League.

### P-23 Sootopolis in a crater
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): walls about 60 blocks high round the town, open sea all round them, a pool about 150 across on its south side, and a lit underwater passage (with a pocket of air halfway) from it to Route 126, outside the south wall.
- **Size:** L
- **Where:** `world/Crater`, `gen/CraterDensity`, `gen/Craters`, Hoenn map (`craters`)
- **Problem:** Sootopolis should stand inside an ancient volcano: a crater with highish walls, and an underwater route under them into a largish pool on the south side. Water entirely surrounds the crater.

### T-27 Cinnabar stands above its own shore
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): a village with a pier stands at most 3 over the sea; the landing starts at the pier's root and is an open cutting.
- **Size:** S
- **Where:** `world/Places` (town height), `gen/PortDecorator`
- **Problem:** The town plate is raised, with a sheer bank to the sea, so the dock and its steps stand oddly: a hole in the plate by the steps (-905, 94, 1281).

### T-28 Olivine's dock cuts into its gym; lighthouse too far
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the pier's strip is reserved before the town is laid out, and the lighthouse stands nearer the town's middle. The town itself is not moved.
- **Size:** M
- **Where:** `gen/PortDecorator`, Johto map
- **Problem:** The pier's steps cut a corner out of the gym (-4831, 80, -94). The lighthouse is too far from the town; perhaps move the town nearer the shore.

### T-29 Furniture that stands wrong
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): frames stand on furniture, stalls face away from buildings, screens face their chair, no fridges outdoors, furniture kept out of doorways and one-wide passages.
- **Size:** M
- **Where:** `prototypes/skyscrapers` (`details.py`, `interiors.py`, `street_life.py`)
- **Problem:** Pictures float with nothing behind them (Saffron 279, 93, -493); stalls and other random things all face one way (maybe away from the nearest building); computers face away from their chair; fridges stand outdoors; a plant blocks a doorway (Jubilife -8371, 72, 12271).

### T-30 Stalls that work
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): each stall has a job block in its counter and a villager behind it, only small things on top; no cauldrons in the cities.
- **Size:** S
- **Where:** `prototypes/skyscrapers/street_life.py`
- **Problem:** A villager job block built into each stall, so a villager mans it by day; no full blocks on the counter, only small things. Fewer cauldrons: villagers take them as jobs.

### T-31 Battle courts and stage seating in cities
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): a battle court replaces each caged court, at least 3 in every city; stages have steps, open floor and benches in front.
- **Size:** S
- **Where:** `prototypes/skyscrapers`
- **Problem:** A few Pokémon battle courts, as other towns have; an open area in front of each stage for the audience.

### T-32 Buildings villagers can walk
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): stairs and doorways two wide (a few shallow cafes keep a one-wide stair doorway); villagers reach every indoor floor in the offline check.
- **Size:** M
- **Where:** `prototypes/skyscrapers`
- **Problem:** Stairs and doorways two blocks wide wherever possible.

### T-37 No carpet at city doors
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world). Unova's cities are left as they were until they are next built.
- **Size:** S
- **Where:** `prototypes/skyscrapers/door_carpets.py`
- **Problem:** Carpet immediately in front of a door upsets villagers' pathfinding.

### T-33 Fortree has no tree houses
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the street test refused every spot; platforms are joined by bridges and most carry a small house.
- **Size:** S
- **Where:** `gen/TreeHouses`
- **Problem:** No tree house or bridge: the log says 0 tree platforms.

### T-39 Stand-in story buildings
- **Status:** built (claude, 2026-12-11), in-game check owed (new world). Drawn after the games' pictures (Bulbapedia): the professors' labs in Pallet, New Bark, Littleroot, Sandgem and Nuvema (each in its game's colours, with Cobblemon's lab machines and three display cases); Pokémon Tower in Lavender (seven stepped floors, graves, stairs, Mr. Fuji's altar; the ruined tower north of town is gone, the cemetery stays); Game Corners on their city plots in Celadon, Goldenrod, Veilstone and Mauville (slot machine rows, coin counter); Devon Corporation on its Rustboro plot; Day Cares with two pastures on Routes 5, 34 and 117 (beside the route, facing it) and in Solaceon. Silph Co. is COBBLEVERSE's Rocket tower, as before.
- **Size:** M
- **Where:** `prototypes/landmarks/gen_landmarks.py`, `tools/atlas/tables.py` (TOWN_BUILDINGS, STORY_BUILDINGS, STORY_LANDMARKS), `tools/package_cities.py` (PLOT_STRUCTURES), `tools/atlas/ports.py` (roadside landmarks)
- **Problem:** Places players look for had nothing (docs/BUILDINGS.md). Stand-ins until the hand-built ones arrive.

### T-40 A department store in place of the Poke Mart
- **Status:** fixed in code (claude, 2026-12-11), in-game check owed (new world). COBBLEVERSE's large village (Cerulean, Fuchsia, Olivine, Petalburg, Canalave) has its department store at the middle and could roll a Poke Mart as well; the Mart is now left out there.
- **Size:** S
- **Where:** `gen/TownAssembly.storeForMart`
- **Problem:** The department store should replace the town's Mart, not stand beside one.


### T-38 Stand-in houses in Pacifidlog and Fortree
- **Status:** built (claude, 2026-12-11), in-game check owed (new world). Pacifidlog: bamboo huts on six house rafts (two left empty), barrels and a bamboo raft boat at each; Fortree: a house on every platform in three widths and four styles; a villager in each house. Each can be turned off under `stopgaps` in the config.
- **Size:** S
- **Where:** `gen/Huts`, `gen/WaterDecks`, `gen/TreeHouses`
- **Problem:** Both towns were mostly empty lots until their houses are built by hand (docs/BUILDINGS.md).

### T-34 Pacifidlog's rafts
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): no posts; smaller rafts, closer together; the Center's lawn is bamboo.
- **Size:** S
- **Where:** `gen/WaterDecks`
- **Problem:** No posts under the rafts (they float), no grass under the Center, rafts a bit smaller.

### T-35 A raised lip under the sea at a port's edge
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the dredging skipped anything deeper than 2 under the sea.
- **Size:** S
- **Where:** `world/Columns`
- **Problem:** On the outer edge of the flattened ground, under water (Slateport -3755, 72, 5868).

### C-26 Oreburgh Gate goes under flat land
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): Oreburgh is two tiles further east and the gap is one ridge (level 5), so the Gate is four tiles long and runs under it.
- **Size:** S
- **Where:** Sinnoh map
- **Problem:** The hills stand beside the tunnel. Make it longer and run it through the mountains, about level with Jubilife and Oreburgh.

### C-27 Cave mouths not joined to anything
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the mouths were pits because a passage shortened by C-23 couldn't climb to its mouth (Caves.floorProfile, slideMouth). Dragon's Den opens on Route 45-46; Spear Pillar's mouth has a path to the site.
- **Size:** M
- **Where:** `world/Caves` (`slideMouth`), `world/RouteNetwork`
- **Problem:** Routes should lead to the mouth at its height: Dragon's Den from Route 45-46 (-2751, 151, -663); Spear Pillar's mouth to the pillar (-7229, 228, 11259); Mt. Silver's mouth is covered by the end of Route 28 (-1977, 104, -156).

### C-28 Dragon's Den inside
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the ruins are centred on the island, the cave's walls have a thick shell (no loose slabs), and the small islands carry small ruins (gen/IsleRuins).
- **Size:** S
- **Where:** `world/Caves` (`roundCave`)
- **Problem:** The ruins stand off the middle of their island (-2551, 53, -956); floating stone in the lake (-2508, 53, -974); more, smaller ruins on the small islands.

### C-29 A torch over cave signs
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): a wall torch over each cave sign.
- **Size:** S
- **Where:** `gen/CaveSigns`
- **Problem:** So they are easier to see.

### C-30 Fiery Path opens in a lake
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): it opens on the higher ground north of the lagoon, on Route 112.
- **Size:** S
- **Where:** Hoenn map, `world/Caves`

### C-31 Caves drawn as maps
- **Status:** in progress (claude, 2026-12-10): 28 caves traced floor by floor, basements included, from the games' maps (`tracing.py`, `traced.py`) and the Maniac Tunnel drawn by hand, with bridges, waterfalls and high ground to climb; a mouth no longer dips its route; water keeps to its shores. In-game check owed (new world). 2026-12-11: drawn caves with one or two ways in are placed by their mouths (`PlaceParser.placeDrawn`); Mt. Coronet is half as big again, longer north to south, its Route 216 door at Route 216 and its top floor joined to Spear Pillar. Left as they were: Dragon's Den, Unova's, Stark Mountain, Seafloor Cavern, Turnback Cave, Diglett's Cave, Cave of Origin
- **Size:** L
- **Where:** `world/GridCave`, `gen/GridCaves`, `prototypes/caves`, `data/cobbleregions/caves`
- **What:** named caves become floors of rooms, tunnels, stairs and pools drawn on a grid, loosely after the games' own maps, between their cave route's mouths.

### M-06 Mt. Chimney high all the way round
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the crater rim is level 9 all round; Lavaridge is two tiles further south, and the volcano one tile east.
- **Size:** M
- **Where:** Hoenn map
- **Problem:** The thin sides of the crater should be as thick as the thick side (which is right); it is a short walk from Lavaridge to the crater. Things may have to move a few chunks.

### G-14 A lookout's pad digs a pit
- **Status:** fixed in code (claude, 2026-12-11), in-game check owed (new world): the pad took the natural ground's height, under the lake's raised bank.
- **Size:** S
- **Where:** `world/Places`
- **Problem:** By the Lake of Rage (-3199, 119, -1624). Not a priority.

### G-15 Micro biomes
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): only land tiles vote for land biomes, and patches under 25 chunks merge into their neighbour (world/GroundBiomes).
- **Size:** M
- **Where:** `world/StateBiomes`, `world/Landmass`
- **Problem:** A few chunks of one biome inside another, mostly at its edge.

### P-25 League teleporters to the next region
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (any world): built when a player first comes near the League.
- **Size:** S
- **Where:** `gen/RegionLinks`
- **What:** behind each champion, a button to the next region's starting town: Kanto to New Bark, Johto to Littleroot, Hoenn to Twinleaf, Sinnoh to Nuvema.

### P-24 Drawn caves' spawns
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed: all 29 drawn caves, each within a 20-level band; pseudo-legendaries rare where the games have them; any last stage of the table as an alpha.
- **Size:** S
- **Where:** `tools/gen_cave_biomes.py` (BANDS, EXACT)
- **Problem:** Levels within a 20-level band near where the games have you find the cave; its game spawns first, then fitting ones of the region's generation; something in every bucket.

### P-21 Spawn tables
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): an evolution tree shares one tier, later stages rarer; very rare only for pseudo-legendaries and the like; no duplicates (tools/gen_cave_biomes.py --check). Unova's cave tables are left as they were (Unova on hold).
- **Size:** M
- **Where:** `tools/gen_cave_biomes.py`, `tools/gen_lake_biomes.py`
- **Problem:** A whole evolution tree spawns in one tier unless said otherwise, its later stages rarer within it. Very rare is for pseudo-legendaries, the rarest Pokémon, and lesser legendaries with no structure of their own. The Lake of Rage table has duplicates.

### T-36 Infill houses not built
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world): the infill structures had jigsaw depth 0.
- **Size:** S
- **Where:** `data/cobbleregions/worldgen/structure/infill_*`
- **Problem:** Found in the log: none of Ecruteak's cherry houses nor Sunyshore's infill "could be generated here".

## 2026-12-09 playtest

Fresh world `Test World 1` (jar of `3387ac4`), not pregenerated. Confirmed good: Pallet, Viridian, gym map, Route 22-23's ground, Cerulean's gym,
Cerulean Cave, Route 5-6, the Seafoam Islands, Goldenrod (for now), Rusturf, Mt. Chimney's crater, Spear Pillar, Ice Path, start-up time.

### C-23 Cave mouths on hilltops, with a ridge of rock behind them
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A mouth whose passage would stand out of the ground opens further along it, and its road runs on to there; the mound over a mouth reaches only as far as the arch shows, and is grass where the ground is. Roads meet a mouth from in front and at its height. Inside a cavern the route has no walls or roof of its own.
- **Size:** M
- **Where:** `world/Caves` (`slideMouth`, `rampLength`), `world/RouteNetwork` (`mouthLeads`), `world/Columns` (`weighSays`), `gen/ShapeFunctions` (`inChamber`)
- **Problem:** Victory Road (-1640, -920), Rock Tunnel (760, -1240), Spear Pillar path (-7004, 11552); Mt. Silver entrance (-1960, -120) and inside (-2181, 22, -242); 2-block steps at mouths and at Route 2's tunnel (-998, -958).

### C-24 Dragon's Den
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A round cave of radius 120 (about half as wide), domed, a lake 22 deep, an island with the ruins in the middle and nine small ones.
- **Size:** M
- **Where:** `world/Caves` (`roundCave`), `tools/atlas/tables.py`
- **Problem:** Too large; gashes and rock formations in its lake.

### C-25 Signs at cave entrances
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A wall sign just inside each mouth; no more cave waystones.
- **Size:** S
- **Where:** `gen/CaveSigns`
- **Problem:** Too many waystones.

### R-13 Routes 22-23, 26-27 and 28 don't meet; grass strips in stony peaks
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A free end joins a route that runs past sooner than another end. Rocky biomes keep bare rock beside a road. The stony peaks are raised.
- **Size:** S
- **Where:** `world/RouteNetwork` (`passingRoute`), `gen/SurfacePaint` (`rocky`), `regions/source/region-plans.json`
- **Problem:** (-1371, 101, -248).

### R-14 Cave mouths beside a town with no road
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A short road to the town's edge; the ridge at Oreburgh Gate is raised out of the water.
- **Size:** S
- **Where:** `world/RouteNetwork` (`townSpurs`), `regions/source/region-plans.json`
- **Problem:** Oreburgh Gate.

### R-15 Route 45-46 up, down and up again
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A hill too high to climb from a town close by is bored through, not climbed and cut back down.
- **Size:** S
- **Where:** `world/RoadProfile` (`liftBreaksPins`)
- **Problem:** (-2736, 147, -779).

### G-11 Random structures on jagged slopes
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). They are not placed where the ground under a third or more of their pieces is too steep.
- **Size:** S
- **Where:** `gen/SteepGround`

### G-12 Sand right beside Mt. Chimney's crater
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Two to three tiles of ash savanna between them.
- **Size:** S
- **Where:** `regions/source/region-plans.json`

### L-09 Drops at the Lake of Rage's edge
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Where the land falls away below the water, the bank stays level 18 blocks out before it slopes down.
- **Size:** S
- **Where:** `world/Columns` (`lake`)

### M-05 Spear Pillar's flat area 30% too large
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Radius 64, was 92.
- **Size:** S
- **Where:** `tools/atlas/places.py`

### P-19 Dragon's Den and Lake of Rage spawns
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Den: Dratini common and uncommon, Dragonite uncommon at 50-70, other dragons rare and ultra-rare, with Dreepy and Bagon. Lake: only Magikarp and Gyarados common, with an alpha Gyarados; Slowpoke and Lapras rare, Dratini ultra-rare.
- **Size:** S
- **Where:** `tools/gen_cave_biomes.py` (`EXACT`), `tools/gen_lake_biomes.py`

### T-16 Freezes entering a town
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). At most 10 village layouts are tried, was 48 (Lavaridge took 89 s).
- **Size:** S
- **Where:** `gen/TownAssembly`

### T-17 Port cities stand at the waterline
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). A city build with a harbour on the coast has its streets 3 blocks over the sea, so its harbour is the sea's water over natural seabed, open to it. Goldenrod, Slateport, Lilycove, Rustboro.
- **Size:** M
- **Where:** `world/TownShape` (`townHeight`), `gen/CityPlanner` (`nearSea`), `tools/package_cities.py` (`harbour`)
- **Problem:** Goldenrod's port: the water above the sea, the harbour boxed in, its ground not natural. Its streets stood ten blocks up.

### T-18 Street trees cut off
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). They stand at the kerb, clear of the buildings that cut off half of each crown.
- **Size:** S
- **Where:** `prototypes/skyscrapers/build_cities_dense.py` (`draw_street`), `move_street_trees.py`

### T-19 Pacifidlog's plank bases
- **Status:** built (claude, 2026-12-09), in-game check owed (new world). Bamboo rafts: one for the Center and eight empty house lots, 17 to 25 blocks across, joined by walkways.
- **Size:** S
- **Where:** `gen/WaterDecks`

### T-20 Fortree in the trees
- **Status:** built (claude, 2026-12-09), in-game check owed (new world). Jungle in and round the town; its village keeps only the Center, Mart and gym; up to 12 platforms between giant jungle trees, 15 to 19 blocks across, with ladders and bridges, empty for houses.
- **Size:** M
- **Where:** `gen/TreeHouses`, `treehouses` in `regions/source/region-plans.json`

### T-21 COBBLEVERSE's department store in the largest towns
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Cerulean, Fuchsia, Olivine, Petalburg and Canalave.
- **Size:** S
- **Where:** `themedVillage` in `regions/source/region-plans.json`

### T-22 Cities feel empty
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Windows run up to the ceiling and are wider; floors have their own furniture (offices with glazed rooms, themed shop floors, pictures, shelves, plants); streets have benches, stands, flower beds and market stalls; villagers walk them and stand in the buildings; half as many empty spawn rolls in a city (more Pokémon). `prototypes/skyscrapers/interiors.py`, `street_life.py`
- **Size:** L
- **Where:** the city builds (`prototypes/skyscrapers`)
- **Problem:** the cities feel empty of life; the windows are a bit too short; the interiors are a bit boring.

### T-23 Goldenrod's department store is hard to spot
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Two floors taller, DEPT STORE in lit letters, Poké Balls on the roof and both sides, striped awning, paved forecourt to the avenue. Celadon, Lilycove and Veilstone get the same front
- **Size:** S
- **Where:** Goldenrod's special plot S10 (`prototypes/city-layouts`)
- **Problem:** the department store needs to be clearer.

---

## 2026-12-08 playtest

World `Cobble Regions 1208`, seed 2845565809 (Kanto–Johto only; cave mouths regenerated with C-13's fix). Times name
that session's screenshots (`2026-12-08_HH.MM.SS.png`, not in the repo).

### T-13 Gym map NPCs freeze the game
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed: `ChunkGeneratorMixin` answers the map search with
  the nearest structure the mod placed (`/locate cobbleverse:brock` 1 ms on a test world). Cause: the NPC runs `/loot` on COBBLEVERSE's `cobbleverse:gym_map` (an `exploration_map`
  for the `cobbleverse:kanto_brock_gym` tag, `search_radius` 30). Explorer maps skip structures in chunks that already
  exist, so on a pregenerated world the search walks every candidate out to the radius on the server thread (game log
  12:24–12:25: one tick of 40+ s, 124 s behind; it then dropped a map named "Pewter City").
- **2026-12-09:** froze again in the playtest; cause not proven. That session's log shows no long server tick, but
  Windows ran out of memory (C: full, so the page file couldn't grow). Fixed in code (claude), in-game check owed:
  maps to the Johto League now find ours; a map's
  coastline comes from the region map instead of 16,384 biome lookups (`MapItemMixin`); every map search is logged.
- **Size:** S
- **Where:** a hook on `ServerLevel.findNearestMapStructure` for gym/town tags, or the map function
- **Problem:** NPCs in Kanto freeze the player for a long time while giving an item; both seen were maps (the
  maintainer's guess: they look for a gym or Pewter beyond the generated area). The map must point at our own gym.

### T-14 No Poké Mart in Pallet Town
- **Status:** fixed in code (claude, 2026-12-09), shows in new worlds: `"noMart": true` on Pallet in the region maps.
  Pallet's village has no mart of its own, so the mod added one (which also stood 1 block too high).
  A mart the village itself rolls is taken out too (`Town.noMart`).
- **Size:** S
- **Where:** `tools/atlas/places.py`, `regions/source/region-plans.json`

### T-15 Centers and Marts as in the games
- **Status:** fixed in code (claude, 2026-12-09), shows in new worlds, in-game check owed. A town has a Mart only where the
  games have one (`noMart`). It has the red Center (BCA's), or its village style's Center where the games have none
  (`noCenter`). Every town has a Center and a waystone. Unova is on hold.
- **Size:** S
- **Where:** `regions/source/region-plans.json`, `tools/atlas/places.py`, `gen/TownAssembly`

### K-16 Only COBBLEVERSE's assets
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. Three add-on mods' buildings, village styles and NPC
  code are gone. Their Centers and Marts in the 13 city builds are out, and COBBLEVERSE's stand on those plots.
  Styled towns use COBBLEVERSE's villages. Dated notes in `docs/research` and `docs/proposals` still mention the old mods.
- **Size:** M
- **Where:** `gen/CityPlanner`, `gen/TownAssembly`, `tools/package_cities.py`, `regions/source/region-plans.json`

### P-18 Buildings to build by hand
- **Status:** todo. The list: [BUILDINGS.md](BUILDINGS.md).
- **Size:** L

### B-05 Bridge over a sea inlet left a gap
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. A road's gap over open sea was always left to Surf; one of 96 blocks or less with the road's own land at both ends is now bridged.
- **Size:** S
- **Where:** `world/RoadProfile` (`crossSea`)
- **Problem:** Route 27 outside Tohjo Falls, (-2052, 492) to (-2007, 474).

### C-19 Mt. Silver entrance: no way in, mounds, tangled routes
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. New maps only. The passage ran 1 km under Route 22–23. `caveSystems[].entrance` now sets a passage's own line: Mt. Silver's is short and opens at (-1960, -120), where Route 28 ends. Routes 28 and 26–27 are marked `straight` (no valley seeking, no switchbacks) and meet at a gentle grade; no bridges (offline road probe). Tohjo Falls' entrance moved to match.
- **Size:** M
- **Where:** `tools/atlas/caves.py`, `places.py`, `terrain.py`, `regions/source/region-plans.json`, `world/RouteNetwork` (`wobble`: routes of 3–4 points kinked)

### C-20 Step at a sloping tunnel mouth
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. The tunnel's floor now counts in the road's height at its mouth.
- **Size:** S
- **Where:** `world/Columns` (`settleRoads`)

### C-21 Cerulean Cave's rails over Route 9
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. A cavern's passage that can't help surfacing on its way opens there instead (`Caves.openFirst`); no rail on a walkway under the open sky. The mouth is now at (450, -1262), beside Route 9.
- **Size:** S
- **Where:** `world/Caves`, `gen/CavePaint`

### C-22 Plain stone block in the Seafoam ice cavern
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. The rock masses in a natural cavern are painted as its walls.
- **Size:** S
- **Where:** `gen/CavePaint` (`rockMass`)
- **Problem:** about (-495, 1245).

### R-12 Straight walls beside a bridge
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. The road's fill past a bridge end slopes out over 12 blocks.
- **Size:** S
- **Where:** `world/Columns` (`deckRoad`)
- **Problem:** Route 5–6 south of Cerulean, (203, -880).

### G-10 Snow and ice in a meadow by the League
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. Minecraft's own frozen river is now a plain river where the map's land isn't snowy.
- **Size:** S
- **Where:** `world/StateBiomes`
- **Problem:** (-1770, -1559).

### H-05 Cerulean's gym floats over the town
- **Status:** fixed in code (claude, 2026-12-09), confirmed in game (maintainer, 2026-12-09). COBBLEVERSE's gym template is a whole round island with no door; it was set down by its bottom. A template with no entrance now uses the depth in its own structure file.
- **Size:** S
- **Where:** `world/StructureReference`, `gen/TownAssembly`

### P-17 Articuno's tower on the Seafoam Islands
- **Status:** fixed in code (claude, 2026-12-09), confirmed in game (maintainer, 2026-12-09). New maps only: on the eastern islet, about (-200, 1400).
- **Size:** S
- **Where:** `regions/source/region-plans.json`

### K-15 World start-up time
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed. Measured before: 104 s of planning, then 36 s and 68 s stalls after the spawn. Now the regions are planned at once, ground heights are kept in the world folder (`ground-heights.bin`) and roads are planned in the background. The new times aren't measured yet; the log prints them ("Regions planned in").
- **Size:** M
- **Where:** `gen/HeightStore`, `gen/HeightEstimator`, `mixin/RandomStateMixin`, `world/CobbleRegionsState`

### R-10 Roadside Centers off their pad, pads as pillars
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed. Causes: the Center counted its own pad as road
  and was pushed 20–22 blocks off it; relief was measured from the quick grade, not the road's profile; a site beside
  its road's other switchback leg passed. Picks file renamed (`route-pads-v3.json`), so worlds score sites again.
- **Size:** S
- **Where:** `CobbleRegionsState.planRoutePads`, `gen/RouteCenters`, pad ground in `world/Places`
- **Problem:** 12.29.09 (-1667,136,-81, Route 26–27 Center): a tall cylinder of ground pushed up out of the slope, the
  Center not centred on it. 12.33.42 (-1948,122,-118): a Center beside its flat pad, not on it. Maintainer: if no
  flat ground can be found, no route Pokémon Center is placed.

### C-14 Mt. Silver's entrance not on a route; the route to it stops short
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed: a cave whose map names the road it heads
  `toward` gets a side road from its free mouth to that road (`RouteNetwork.caveSpurs`, up to 200 blocks); Mt. Silver
  entrance gets 113 blocks to Route 28. Cause: no road anchored to mouth B (-1562,127,-202).
- **Size:** S
- **Where:** road anchoring to cave mouths (`world/RouteNetwork`), `world/Caves`
- **Problem:** 12.30.10 (-1540,155,-199): the entrance is carved into the mountainside (better than before) but no
  route reaches it. 12.32.11 (-1685,177,-138): under R-10's cylinder a route heads for this entrance and ends
  suddenly; another route passes over where it seems to be going.

### C-15 Cave mouths flare out in wings
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed. Cause: a mound's flanks stood full height to
  its face, ~30 blocks out each side; now they fall `MOUND_NOSE` faster near it. In rocky land (`Caves.mouthRock`:
  48 blocks round the mouth, the natural ground varies 35-60+ blocks) mounds are bare rock, fall away sooner and are
  lumpier so the crags show; elsewhere they keep grass (maintainer: grass suits some mounds, not rocky terrain).
- **Size:** S
- **Where:** `Caves.mouthApron` (APRON_SIDE), `Caves.mouthMound`
- **Problem:** 12.36.27 (-1653,104,-1418, Victory Road by the League): the exit flares out, with "wings" cut into
  the slope either side of the level step. Seen at cave exits in general.

### C-16 Mt. Silver as one large cavern
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed: Mt. Silver's cavern is `open` in the map (one
  hall, no rock masses or grotto trails; it drops under a valley instead of splitting). C-10 reopened with it.
- **Size:** M
- **Where:** `Caves.cavernHall`, cave routes through caverns, C-10's end caps
- **Problem:** 12.41.39 (-2326,131,-11): paths inside Mt. Silver are broken (fine: Mt. Silver should have no paths
  in it); the cavern is split into several pieces, partly by a big valley near it; a big dirt circle where the
  entrance route ends. Maintainer: the entrance route goes straight into the main cavern, which is one large cavern
  with no paths through it. The proper cave parts "look great".

### C-17 Rock Tunnel's north mouth high on a peak, ground fanned out under it
- **Status:** fixed in the map (claude, 2026-12-08), in-game check owed: the north mouth moved three tiles west
  (map point 5.0, 1.47), to the ridge's foot at about Y 127 (~760,-1240); Route 9 ends there without its switchback.
  Cause: the Rock Tunnel ridge's summit sat on the mouth (1000,219,-1240).
- **Size:** S
- **Where:** `Caves.mouthFloor`, the road pin at a mouth, `Caves.mouthMound`
- **Problem:** 12.49.52 (987,253,-1310): the entrance comes out very high, then fans the ground out massively under
  it, unlike the terrain round it.

### C-18 Roofed cave route through a cavern
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed: a cave route is no longer extended through a natural
  cavern to its middle (P-11's extension in `CaveTrails`), which left the tube
- **Size:** S
- **Where:** cave route vs cavern in `world/Caves` / `gen/Columns`
- **Problem:** 12.52.29 (-403,12,1223): the route into the big frozen cavern keeps its roof inside it, a worm-like
  tube through most of the cavern.

### L-07 Lake of Rage too flat and shallow; gashes in the water
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed: a bowl-shaped bed (`Water.basinDepth`) and
  the water kept from the carvers (`RoadCarverMixin`), which cut the gashes
- **Size:** S
- **Where:** lake beds in `world/Water`
- **Problem:** 12.46.03 (-3380,109,-1612): the floor is too flat and should be deeper; the water surface has gashes.

G-07 sighting: 12.44.48 (-1758,147,-1592): a frozen river at the League (maintainer: for the biome cleanup pass).

---

## 2026-12-07 playtest

World `Cobble Regions 1206b`, seed 5631482889, built from 9c90ad5. Times name that session's screenshots
(`2026-12-07_HH.MM.SS.png`, not in the repo). Liked: the short tunnels; Groudon's crater ("looking fantastic").

### H-04 Village Centers and Marts sunk into the ground
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. Cause: a swapped-in building's floor came from an
  exterior door first, its street connector only second. Pallet's Center (`cobblemon:village_plains/village_plains_pokecenter`)
  has its door floor one block above the floor under its `building_entrance` jigsaw, so it sat a block low; BCA's Mart
  (`bca:default/one_off/structure_pokemart`) has its only doors at template Y 6, over the open walk-in, while its path
  connector (`bca:pokemart`, on the box edge) is at Y 0, so it sank into a pit. Fix (`world/StructureReference`): the
  block under the building's street connector (a `building_entrance` jigsaw, else one on the box edge facing out) is
  its floor, which is where the pack's own village placement puts it; doors only for templates without one. **Check in
  game:** Pallet's Center and Mart; any other swapped-in Center, Mart, Game Corner or Day Care on a fresh world.
- **Size:** M
- **Where:** `world/StructureReference`, `world/Anchoring`, village swaps in `mixin/ChunkGeneratorMixin`
- **Problem:** Pallet: the Pokémon Center (village building, 08.44.04, -929,71,585) and the Mart (08.44.21,
  -901,73,579) are set into the ground, the Mart in a pit with dirt walls. The Mart has a door on its second floor and an
  open walk-in on the ground floor. Maintainer: see if COBBLEVERSE's own placement code can be used; doors are not a
  safe reference, since many buildings have their door a block or so above the ground at their intended height.

### R-08 Viridian's roads still broken up and jagged
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. Cause: K-11 step 1 deleted `TownGround` and
  `GravityProcessorMixin` (R-04's fix), assuming the town plate made it unnecessary; but village street blocks still go
  on the WORLD_SURFACE_WG heightmap, which counts grass, flowers and leaves spilled from a neighbouring chunk. The
  playtest world's ground under Viridian is a flat plate at Y 86. Fix: both restored, simplified: on the plate a street
  block goes at the plate's level, elsewhere in the town on the ground under plants and leaves. **Check in game:**
  Viridian (-961,-106 and -995,-75), Pewter, Azalea streets flat.
- **Size:** M
- **Where:** roads and town plates in `world/Places`, `gen/RoadDecorator`
- **Problem:** 08.47.04 (-961,91,-106) and 08.47.11 (-995,93,-75): Viridian's roads are broken up and jagged; they
  seem to follow the terrain generated there, as a dip or as bumps.

### R-09 Shattered stone route on Victory Road
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. Cause: features took the road's painted top block
  after the surface was done: an inline simple-block feature set air in it, Terralith's rocky-mountain snow set powder
  snow, leaving bare dirt in patches. Fix: `FeatureGuard` refuses any feature write into a road's own top block. Test
  world on the playtest seed: bare-dirt road tops 150 -> 0 and 37 -> 0 in the two reported spots. **Check in game:**
  -1714,-275 and -1698,-333 on a fresh world.
- **Size:** S
- **Where:** `world/Places`, `mixin/SurfacePaintMixin`
- **Problem:** 08.55.11 (-1714,187,-275) and 08.55.18 (-1698,162,-333): parts of the stone route are "shattered".

### M-04 Sheer grass mound west of Viridian
- **Status:** gone with the current code (claude, 2026-12-07), in-game check owed on a fresh world. In the 1206b world
  the wall is the edge of a block of high ground (Y ~150) with straight sides on chunk borders, x -1360 and z -160,
  dropping 60-70 blocks to the Route 22-23 corridor. The same area made with the current jar on the same seed has
  no such block: at z -200 the ground runs Y 86 to 81 across x -1372..-1360 where 1206b drops from 150 to 81. The cell-edge blend proposed earlier is not needed (the edges were chunk
  borders, not map cells). Which change removed it is not pinned down; the likeliest is C-09 (shells round Mt.
  Silver's entrance passage, which runs here, no longer forced solid above the ground). **Check in game:**
  -1313,-153 and -1400,-175.
- **Size:** M
- **Where:** set pieces and pads (`gen/SetPieces`, `world/Places`)
- **Problem:** 08.49.27 (-1313,117,-153): a very sheer wall with a cave cut into it beside a route; looks bad on the
  map and in person. Mt. Silver's entrance is at the top of this mound (08.56.59, -1464,241,-251).

### C-08 Two short cave routes through one mountain from one spot
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. Cause: two R-06 road tunnels, not cave routes.
  Route 28 and Route 26–27 both end where the other passes (-1640,-120); `snapToLandPads` pulled both ends 143 blocks
  on to the Tohjo Falls shrine pad, side by side through one ridge, and each bored its own tunnel. Fix: an end lying on
  another route stays a junction unless the pad is nearer (the startup log names each, "(C-08)"); also Routes
  111/112/113, 118/119 and 214/222. Test world: no tunnels there now. **Check in game:** -1646,24 and -1640,-120.
- **Size:** S
- **Where:** cave routes in `world/Caves`, `tools/convert_atlas.py` (caves)
- **Problem:** 08.52.52 (-1646,80,24): two tiny cave routes go through the same mountain from the same spot. One is a
  dead end (a route passes above its end); the other joins the route the player is on with a jagged connection.

### C-09 Cave routes' roof rock above the ground
- **Status:** fixed in code again (claude, 2026-12-07), in-game check owed. After the first fix both spots lay open to
  the sky (test world on the playtest seed): both are road crossings, and a passage's depth ignored the roads over it.
  Fix: a road over a passage or cavern counts as its ground (`Caves.roadsOver`), so it dips under with cover
  (Underground Path 5–6's floor under Route 5–6: Y 68 → 46). Mt. Silver's entrance passage still couldn't dip: 360
  blocks short of a mouth 120 blocks up the mountain, the 0.3 climb held it at Y 119 over the road's Y 101. Now the
  climb into an end steepens (up to 0.5) where the floor would otherwise lose its cover (`Caves.floorProfile`); floor
  there Y 48. Test world: 0 columns open to the sky in both boxes (were 643 and 496). Earlier: Causes: (1) the rock shells round our caves (roof,
  floor deck, cavern floor) were forced solid whatever the ground above, so where a route ran shallow they stood out of
  the ground; (2) a cave route's depth came from the ground over its centre line only, so along a valley's flank (Mt.
  Silver's entrance passage) the side and roof lay in the open air. Fix: `Column.shellTop` caps every shell at the
  lowest ground nearby (`coverGround`) and under a road or town level; the route's ground (`Caves.groundAt`) is the
  lowest ground across and beside it. **Check in game:** -1707,-504 (Mt. Silver's passage under Route 22–23, and its steeper climb east to the
  mouth) and 204,-922 (Underground Path 5–6 under Route 5–6) on a fresh world.
- **Size:** S
- **Where:** `gen/ShapeFunctions.roofShell`
- **Problem:** 08.58.08 (-1706,127,-544): a cave route crosses over another route with an odd built roof over it,
  visible on the surface, its sides open to the air. 09.28.49 (189,101,-907): a cave route comes above ground and brings
  a lid of earth with it that covers and blocks an overland route.

### C-10 Mt. Silver's cave route ending
- **Status:** fixed in code again (claude, 2026-12-08), in-game check owed: the circle was the laid floor on the level
  ground round the passage's end and the cavern's structure; an open cavern keeps its own floor there. Earlier: fixed in code (claude, 2026-12-07), in-game check owed. Cause: past either end of a cave route's centre
  line every column projects onto the end point, so the round end cap got the route's floor as a disc and a whole ring
  of lanterns (`SurfacePaintMixin.finishTunnel`). Fix: inside a cavern the cap is left to the cavern's floor, and no
  lantern stands on a cap. The three "spokes" are the passages coming in; they now end in the cavern's own floor.
  **Check in game:** Mt. Silver's cavern where the entrance passage comes in (-2052,-345).
- **Size:** S
- **Where:** `mixin/SurfacePaintMixin` (lanterns), cavern joins in `world/Caves`
- **Problem:** 09.00.27 (-2052,63,-345): the cave route ending at Mt. Silver proper ends in a mass of lanterns. The
  paths into Mt. Silver look bad: a big dirt circle with three spokes, one joining the lantern blob. "This should not be
  so."

### C-11 Victory Road's League exit under a mountain
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. Cause: Victory Road's north mouth is where the
  map puts it, about 30 blocks past the League pad's edge and under the mountain beside it; P4 gives it the pad's
  height, so it came out ~100 blocks under the ground and its level step cut a square shaft down to it with no way out.
  Fix (`RouteNetwork.mouthsToLandPads`): a cave route's surface mouth within 96 blocks of a plateau pad (a landmark
  circle of radius 48 or more), with no road anchored to that end, runs on underground to just inside the pad's edge
  and opens there. The startup log names each mouth moved: on the playtest seed, Kanto's and Hoenn's Victory Road only. **Check in game:** Victory Road's exit by the League (-1651,-1422).
- **Size:** S
- **Where:** cave mouths in `world/Caves`, the League pad
- **Problem:** 09.03.31 (-1651,167,-1422): the cave route exiting by the Pokémon League ends deep under a mountain and
  cuts a huge square hole in it. Looks bad and blocks access to the League.

### C-12 Smaller caverns; no lake guardian caverns
- **Status:** done in code (claude, 2026-12-07, 9d81628), in-game check owed. Caverns are the atlas cave's shape
  shrunk about its centre to 70% of its area (`CAVERN_AREA` in `tools/atlas/tables.py`); Lake Verity, Valor and
  Acuity have no caverns or entrance passages (`CAVERN_DROPPED`). Route 216–217's passage into Mt. Coronet is a tile
  longer, and the Grand Underground's central and northwest sectors got their own entrance passages. **Check in
  game:** cave sizes in general; Route 216–217's start in Mt. Coronet; the two new Grand Underground entrances.
- **Size:** S
- **Where:** `tools/atlas/places.py` (`place_caverns`, `shrunk`), `tools/atlas/caves.py` (`from_cave_routes`), `regions/atlas`
- **Problem:** maintainer, 2026-12-07: "the 3 lakes should not have caverns. Those are already built onto the
  lakes"; the caves "are a bit too large ... tone them all down by about 30%".

### C-13 Cave mouths buried by a town or pad level, or raised over the ground
- **Status:** fixed in code (claude, 2026-12-08), in-game check owed; Kanto–Johto regenerated round the changed
  routes in Cobble Regions 1208. Cause: the town/pad level clamp (`Caves.mouthFloor`) reached 96 blocks from a town's
  map cells, but a town levels only its plate, so mouths near Cerulean, Blackthorn, Lavender and the League came out
  20–115 blocks under the ground. Fix: the clamp measures from the level plate (`TownShape.plateDistance`); a mouth
  more than `MOUTH_SLACK` (4) under the plate-blended ground runs on underground toward the nearest plate point until
  the ground matches (`Caves.placeMouths`); no mouth sits more than 4 above its natural ground. `tunnelLog` explains
  each mouth's floor. **Check in game:** Cerulean Cave 440,155,-1083; Underground Path 5–6 439,150,-999; Dragon's Den
  -2837,112,-757; Ice Path -2805,88,-913. Rock Tunnel B (1002,64,-673): the 10-block ridge 16–24 blocks out is gone on a
  2026-12-08 test world (ground 63–64 for 30 blocks); `placeMouths` also checks the way out (`wayOut`), and C-15's
  steeper mound front likely removed it. **Still open:** outside Kanto–Johto, Oreburgh Gate B (16 under),
  Unova Victory Road A (46 under, floor grade) and Seaside Cave B (32 under, held by its road).
- **Size:** M
- **Where:** `world/Caves` (`mouthFloor`, `placeMouths`), `world/TownShape`, `world/Places.setEstimator`
- **Problem:** maintainer 2026-12-08: clean up cave entrances, especially odd cases where they "come out well above
  the ground near them, like out the side of a cave or a cliff, or where they come out far below ground", most of all
  where a city or the Pokémon League cuts out a lot of space.

### P-14 Mt. Coronet's north entrance at Spear Pillar
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. Causes: (1) the summit's plateau cap (pad + 6)
  cut the mouth's mound flat, so the passage lay roofless as a straight-walled trench for ~50 blocks; (2) in front of a
  mouth only the mouth's own segment let the mound fall away, the next segment held it near full height, so the
  approach ran in a walled cut behind a rim. Fix: the cap stands above a mouth's mound (`Columns`); the fall-off in
  front of a mouth counts for every segment (`Caves.mouthMound`). Test world: the plateau runs level into the mouth,
  with rock over the passage from the mouth on. **Check in game:** -7240,211,11230 looking south. **Still open
  (minor, seen offline):** a grass patch on the snowy plateau beside the mouth; the mound's flanks beside the approach
  climb about a block per block (Y 211 to 226 in 6-8 blocks), which may look harsh.
- **Size:** S
- **Where:** `gen/SetPieces` (Spear Pillar), the summit path's mouth
- **Problem:** 09.33.49 (-7223,231,11241): the north entrance looks a bit weird, not natural enough. The rest of the
  site looks great.

### P-16 Mt. Chimney's crater spawns
- **Status:** done in code (claude, 2026-12-07), in-game check owed: Pokémon on the crater's lava (-4360,4040).
  The lava lake gets its own biome, `cobbleregions:lake/mt_chimney_crater` (P-12's mechanism), in
  `#cobblemon:is_volcanic` (so Cobblemon's own lava Slugma spawn there) with a lava-surface table: Slugma, Magby;
  Magcargo, Magmar; rare Magmortar, Heatmor.
- **Size:** S
- **Problem:** the crater's biome should spawn Slugma and the like in the lava (maintainer 2026-12-07).

### P-15 Lavaridge in ashen savanna
- **Status:** done in the map (claude, 2026-12-07), in-game check owed: Lavaridge's town biome and the Yellowstone and
  shrubland cells round it are ashen savanna (`region-plans.json`, Hoenn); `terralith:ashen_savanna` is now a flat town
  biome (`tools/atlas/tables.py`), so the town's own tiles are ashen savanna too.
- **Size:** S
- **Where:** `regions/source/region-plans.json` (Hoenn biomes)
- **Problem:** Lavaridge should be in, or surrounded by, ashen savanna.

L-02 (lake rings) is reopened: 09.36.24 (-8942,83,12784), one Sinnoh lake still has its ring; the frozen one has a
slightly conspicuous square under the ice (minor). The ring is fixed in code 2026-12-07 (see L-02); the square is L-06.

### L-06 Square under a frozen lake's ice
- **Status:** dropped (maintainer, 2026-12-07: reported once, probably an older version, presumably fixed since).
  Earlier: not reproduced. 09.36.24's spot (-8942,12784) is in Sinnoh's unnamed "Lake at Y 80" (centre
  about -8925,12721, beside Lake Verity's cavern entrance). On seed 5631482889 (world l06_a, 2026-12-07) that lake is
  open water at Y 62, no ice, and its floor (dirt, gravel, clay, sand) shows no square. Needs the playtest world's seed
  or a screenshot of the square.
- **Size:** S
- **Where:** lakes in `world/Places`, guardian shores in `world/LakeGuardians`
- **Problem:** 2026-12-07 playtest, with 09.36.24: the frozen Sinnoh lake has a slightly conspicuous square under the
  ice (minor).

### In-game checks owed from the 2026-12-07 fixes
On a fresh world (seed 5631482889 shows the reported spots): H-04 Pallet's Center and Mart, R-08 Viridian's
streets (-961,-106), R-09 (-1714,-275 and -1698,-333), M-04 (-1313,-153), C-08 (-1646,24 and -1640,-120), C-10
(-2052,-345), C-11 (-1651,-1422), P-14 (-7240,11230), L-02 (-8966,12680) and P-15 Lavaridge. Cave decor and pools:
Dark Cave (-3380,16,-580), Mt. Silver (-2420,19,230) and Fiery Path's lava pools (-4425,-15,4070); Mt. Chimney's
crater lava down to its bed, no water layer under it (-4352,3997). C-12's smaller caverns.

---

## 1.0 Foundations

These two causes are behind many sightings in later steps. Finish them first.

### W-01 Find how water breaks roads and buildings
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: in progress (claude agent). Lakes and surface springs no longer start on routes, towns or levelled ground
  (`RoadClearanceMixin`); a planned building pad now wins over a river or lake crossing it (`Places.column`).
  Main cause north of Saffron found and fixed 2026-12-05: `Places.seaSide` treated any natural ground under sea level
  as sea and dredged a city's ring and lane margin to sea level - 6, which the aquifer then flooded (Route 5 planned
  at Y 56, painted as planks on the water). Now only ground within `INLAND_FROM_COAST` of the coastline counts as
  sea. Road audit (planned road columns vs blocks, every 2 blocks): water on 0 road columns round Saffron and Celadon
  on seed 20261127 and round Saffron on seed 884213377. Still open: Cinnabar's edge (09.32.52) not re-checked, and
  the second random seed. 2026-12-06: no new code; in-game checks moved to the maintainer (**check in game**, fresh
  world, random seed: Cinnabar's edge about -1001,1214 (no water gap at the town edge); Saffron's ring and Route 5
  north of it, box 80,-800 to 560,-320; Celadon's approach road). Lake water reaching under towns (Twinleaf, Canalave)
  is split out as L-05.
- **Size:** M
- **Where:** `mixin/FeatureStartMixin`, `mixin/RoadAquiferMixin`, `world/Places` (column shaping), `mixin/SurfacePaintMixin`
- **Problem:** lakes, aquifers, springs and rivers remove road blocks, cut into routes and flood buildings.
  First test case: 09.18.19, north of Saffron. Also 09.23.00 (Celadon approach road) and 09.32.52 (water gap at
  Cinnabar's edge, centre about -1001,1214).
- **Suggested check:** a road-surface audit (every road column has road blocks at the planned grade, no water on it)
  passes for every route and city approach on two seeds.

### W-02 Saffron's edge road and gatehouse
- **Status:** **Sorted 2026-12-06:** fixed in code; recheck after K-11 step 4, which deletes `SuburbBand` (the lane fix lives there). Earlier: in progress (claude agent); fixed, verified on seed 20261127 and random seed 884213377, needs one more
  random seed. Two causes: the inland-basin dredging (see W-01), and `SuburbBand.lane` skipped every column with water
  at sea level anywhere under it, so a city raised over low ground (a buried pool under its fill) lost its lane. The
  lane now stops only where its own top is water. Saffron lane columns without road surface: 731-793 before, 2-3
  after (a vanilla cave hole, leaf litter); all four gatehouses dry, floors at the road beside them. 2026-12-06: the
  second random seed is unverified (in-game checks moved to the maintainer): **check in game** that Saffron's four
  gatehouses (city edges, box 80,-800 to 560,-320) stand dry with doors at road level and the outer road is unbroken.
- **Size:** S
- **Where:** `world/Places`, `gen/SuburbBand` (gatehouses)
- **Problem:** 09.20.34: at Saffron's edge the road surface is missing for a stretch (the straight grass strip
  between the inner and outer roads is intended). The gatehouse on the way out is underwater.
- **Suggested check:** every city gatehouse stands dry with its doors at road level, and Saffron's outer road is
  continuous, on two seeds.

### H-01 Place buildings by their entrance floor, not their lowest block
- **Status:** done in code, to check in game (K-11 step 1: every placed building uses `StructureReference`'s entrance floor). Earlier notes: New `world/StructureReference` finds a template's entrance floor; city plots
  and the Day Cares use the new `"entrance"` anchor; `Grounding` and `StructureCheck` measure against it.
  The Day Care `entrance` anchor is now written by the converter (`ENTRANCE_ANCHORED`), so regenerating keeps it.
  2026-12-05: village towns' own COBBLEVERSE Centers were lifted 3-4 blocks by `levelStrays` (it compared box bottoms,
  so the basement looked like a sunk stray); it and `fillTown` now use the entrance floor, and `RouteCenters` uses it
  instead of the lowest door. Fixed seed: Twinleaf's Center floor 86 -> 82 (street 81); Pallet, Cianwood, both Game
  Corners and the three Day Cares at their ground or street. `Grounding` now ignores a basement's own rooms under the
  floor and inside doors; that audit change and a second seed are still to be run.
- **Size:** M
- **Where:** `world/StructureReference`, `world/Anchoring`, `world/CobbleRegionsState`, `mixin/ChunkGeneratorMixin`
  (village swaps), `command/Grounding`, `command/StructureCheck`
- **Problem:** buildings with basements are placed by their lowest block, so they stand too high. COBBLEVERSE's
  Pokémon Center everywhere it's used (Pallet 08.49.06, 3 blocks; Cianwood 09.41.18; a Sinnoh town 10.00.34);
  the Game Corners in Celadon (09.24.29) and Goldenrod (09.38.45); the Day Care south of Goldenrod (09.54.58).
- **Suggested check:** the grounding audit (using the entrance floor) passes for every Center, Game Corner, Day Care and
  story building in all three regions on two seeds.

### H-02 Gyms stand on their town's ground
- **Status:** **Sorted 2026-12-06:** probably fixed by K-11 step 1 (town plate before layout; swapped-in buildings get a beard). Check in game: Cerulean's gym.
- **Size:** S
- **Where:** `mixin/ChunkGeneratorMixin` (gym swap), `world/CobbleRegionsState`
- **Problem:** 09.16.35: Cerulean's gym floats on a ball of rock just outside the city.
- **Suggested check:** every gym in all regions is inside its town's levelled ground and passes the grounding audit.

### H-03 Pacifidlog's wooden Pokémon Center
- **Status:** done (`FLOATING_TOWN_CENTER`: Cobblemon's jungle-village Center via `cobbleregions:pokecenter_wooden`, on the raft deck; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `tools/convert_atlas.py` (Pacifidlog's buildings), `gen/WaterDecks`
- **Problem:** 10.24.07: Pacifidlog's Center is raised, with a stub foundation hanging above the raft. Use the
  most wooden village Center to match the log rafts, set on the deck (y 62) with posts
  reaching the deck or sea floor.
- **Suggested check:** Pacifidlog's Center sits on the raft deck, grounded, in a wooden style.

---

## 1.1 Routes

### Land routes

### R-01 Route continuity: no gaps, jumps or shattered stretches
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: fixed (claude agent, 2026-12-05). Audit: `tools/worldmap/routeaudit.py <world> <roads.csv
  from -Dcobbleregions.dumpRoads> [boxes]` walks each centreline per block (GAP no road surface, STEP >1, JUMP >=4, OFF >2
  from the plan, SWAP surface run <24; town columns counted apart) and walks each route end to its street (JOIN).
  `Places.profile()` also logs `<road>: grade steps N blocks in 8` for any step over MAX_GRADE that survives. Causes:
  (1) only cave mouths had a grade cone; a town level, junction or pad pin next to a dry-valley drop or crest cut left
  walls (Route 22-23 left Viridian at Y 70 against ground at 102: 27-block wall); (2) later passes (valley drops, crest
  lift, smoothing) broke the grade limit again; (3) a cave route under a surface road counted as a road bore, so the road
  was not painted over it (Route 5-6 north of Saffron: 30 blocks of bare grass over the Underground Path's entrance).
  Fix: grade cones round every pinned height, a max pass after the valley drops and a final pass so nothing falls more
  than MAX_GRADE per step from a neighbour (`world/Places` profile); `mixin/SurfacePaintMixin` paints the road over a
  cave route whose roof leaves the road's ground on top. Seed 20261127, startup dump: routes with a step over 5.8 in 8
  blocks 41 -> 3 (the 3 are name-shared entrance roads, not real steps), no `grade steps` log lines; Viridian west: wall
  gone, smooth descent (renders `views/roads/r01_viridian_west_base1.png` / `_fix1.png`); Route 5-6 GAP 32 -> 2 (the 3
  blocks of OFF left there are the cave mouth's mound, no step). Random seed 418877305 (an earlier build, before the
  final grade pass): Route 45-46, Route 26-27 Johto (2) and Route 112 still logged 7-13 block steps; the final pass that
  should remove them was not checked in game on that seed (maintainer: no more in-game checks by agents).
  Open: 10.10.34 north of Oreburgh (random seed: one 2-block step at -7863,12215 where Oreburgh's blend ring pulls the
  road below its profile); Scorched Slab and Giant Chasm entrance roads log 7/13-block steps on seed 20261127 (pinned
  at both ends by their landmark pads, a pin conflict).
- **Check in game (maintainer):** seed 20261127: Route 22-23 leaving Viridian west (-1056,-102 to -1130,-110, was a
  27-block wall); Route 5-6 north of Saffron (205,-945 to 203,-905, over the Underground Path's entrance); the step north
  of Oreburgh (around -7863,12215; 10.10.34); any route on a new seed: the startup log should have no `grade steps`
  lines except the two entrance roads above.
- **Size:** M
- **Where:** `world/Places` (road geometry and grade), `mixin/SurfacePaintMixin`, `mixin/CarverGuardMixin`
- **Problem:** routes have gaps or shattered surface: 08.54.17 (Route 22 west of Viridian), 09.04.59 (north of
  Viridian), 09.06.19, 10.10.34 (a sudden step just north of Oreburgh). May share a cause with W-01.
- **Suggested check:** a route-continuity audit (walk each centreline; flag missing surface or steps over 1 block)
  passes on two seeds.

### R-02 No abrupt short surface swaps
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: fixed (claude agent, 2026-12-05). Cause: the surface came from the biome at each block, so a
  small biome patch or the snow line touching the road swapped it for a few blocks. Fix: `gen/RoadSurfaces` plans each
  route's surface once (biome every 8 blocks at the planned road height, runs shorter than 64 blocks merged into the
  longer neighbour); `mixin/SurfacePaintMixin` uses it where the route has no fixed surface (cities and paved city
  approaches unchanged). Audit SWAP (runs under 24 blocks): none on Viridian, Oreburgh, Celestic and north of Saffron
  (seed 20261127, and Celestic on 418877305).
- **Check in game (maintainer):** north of Saffron (09.18.42, Route 5-6 around 205,-1000 to 203,-880).
- **Size:** S
- **Where:** `gen/Palettes`, `mixin/SurfacePaintMixin`
- **Problem:** 09.18.42, north of Saffron: the route switches to a very different surface for a short stretch,
  then back. Gradual biome-based change is fine.
- **Suggested check:** the surface of a route only changes where its biome changes for a long stretch (a minimum run
  length), checked by the continuity audit.

### R-03 Routes join town and city streets
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. K-11 step 1 (town plates) changed the ground the joins meet, so check them on a fresh world. Earlier: fixed for village towns (claude agent, 2026-12-05). Causes: (1) connectors were shaped out to
  127 blocks from the village start, past what a chunk can know when it is shaped, so they were cut off at chunk-order
  dependent places; (2) `connectTown` aimed at a street box's corner, not its centre line; (3) the route end is painted
  before the village pieces are placed and a street piece's grass verge went back over the last 3-6 blocks. Fix
  (`world/Places` connectors, `connectTown`; `gen/RoadDecorator` joinStreets): connector shaping fades out between 72 and
  127 blocks from the start chunk, joins aim at the street's centre line, and the road core in a town is re-laid as path
  where it is grass/dirt again (also in chunks only a connector reaches). JOIN audit, seed 20261127 Viridian: 3 of 4 bad
  (connectors 81-117 blocks) -> all ok (53-57 blocks); random seed 418877305: Celestic ok. Seed 20261127, Oreburgh: Route
  206's end meets the street but crosses 5-deep pits with birch slabs at -7861,12235 to -7864,12246 (a village piece
  laid below the town level: R-04, not a join gap). Not checked: big cities (`gen/Cities` exits); the last re-lay fix
  (chunks only a connector reaches) was checked on seed 20261127 Viridian only. Also seen (R-04, not changed): Viridian
  street pits of 5-7 blocks at about -957,-90 and -969,-109.
- **Check in game (maintainer):** seed 20261127 Viridian: Route 22-23 at -1004,-102 and Route 2 joins; Oreburgh
  -7861,12235; Celestic and any other village town on a new seed.
- **Size:** M
- **Where:** `world/Places` (route ends), `gen/Cities` (exits), `gen/SuburbBand`
- **Problem:** routes stop short of the streets: 09.04.16 (Viridian), 09.18.42 (outskirts of Saffron). Likely in
  every town and city.
- **Suggested check:** an audit confirms each route end inside a town meets a street or city exit, for every town.

### R-04 Smooth ground in village towns
- **Maintainer (2026-12-05):** towns and cities get a big overhaul later; for now only their kinks are fixed, and
  jagged paths and roads in towns are one of them (not acceptable).
- **Status:** **Sorted 2026-12-06:** superseded by K-11 step 1: `TownGround`, and `levelStrays` are deleted, and each town gets a fixed plate before layout. Check in game that Viridian, Pewter and Azalea streets are flat. Earlier: street spikes fixed (2026-12-05). Cause: terrain-matching street pieces sit on the
  WORLD_SURFACE_WG heightmap, which counts grass, flowers and leaves a neighbouring chunk's decoration spilled over the
  border first, so street blocks landed 1-2 up in bands along chunk borders. Fix: `gen/TownGround` +
  `mixin/GravityProcessorMixin` set them on the real ground, at the town level on its levelled ground; the structure
  check reports street spikes and pits. Test worlds (Viridian, Pewter, Fuchsia, two seeds): spikes 19/7/22 and 34/9/22
  before, 0 after. Open: rigid pieces laid out off the final level (Azalea's +1/+3 terraces) and small lake/carver
  holes in town ground (Pewter, 2 deep); visible change, needs the maintainer's look before a full regeneration.
  Light patch (claude agent, 2026-12-06, the maintainer's chosen approach; offline checks only, needs an in-game check):
  rigid pieces of hand-made towns (houses, foundations, plazas, flower beds, rigid street pieces) were set on the
  ground the jigsaw found before the town was levelled: Azalea's +1/+3 terraces and raised grass rows, and street pieces
  laid below the level cut pits 5-7 deep with their own air (Viridian; Oreburgh's Route 206 end, slabs over pits).
  `ChunkGeneratorMixin.levelStrays` no longer skips hand-made towns: it moves every rigid piece whose entrance floor
  or street-facing connector is 1-10 off the town level onto it (a piece with neither moves with the piece it touches;
  further off, landmarks kept whole such as Pokemon Tower, and towns whose buildings stand more than 4 off the level
  by their median are left alone). Street pits: `CobbleRegionsState.fillStreetPits` (end of each chunk's features)
  fills holes up to 8 deep under the street layer on a town's levelled ground with dirt, an open street layer taking
  the block at the bottom of the pit; never over water or a cave route, only open to the sky. Town levelling
  (`Places.townWeight`) unchanged. Check in game (seed 20261127): Azalea (about -4120, 1080), Viridian streets at
  -957, -90 and -969, -109, Oreburgh's Route 206 end -7861, 12235 to -7864, 12246; also a few other towns (Pewter,
  Fuchsia, Cinnabar) for pieces now standing on the level instead of on their old ground.
- **Size:** M
- **Where:** town levelling in `world/Places` and `gen/ShapeFunctions`; village street pieces
- **Problem:** jagged roads and ground in village-based towns, all regions: 08.52.46 (Viridian), 09.08.04
  (Pewter), 09.27.34 (Fuchsia), 09.33.15 (Cinnabar), 09.53.44 (Azalea), 10.00.34 (a Sinnoh town). Big cities
  don't have it, so compare city levelling with village levelling.
- **Suggested check:** a town-flatness audit (street blocks deviate at most 1 block from the town level, no single-block
  pits or spikes) passes for every village town on two seeds.

### R-05 Roadside Pokémon Centers on flat ground
- **Status:** done, needs a two-seed check (claude agent, 2026-12-05). The site is picked in `CobbleRegionsState.planRoutePads` (it is chosen there, not in `gen/RouteCenters`), now once the terrain is known (called from `RandomStateMixin`): sites every 25 blocks within 150 of the route's middle, both sides, scored by `Places.padRelief` (largest gap between the ground at the road and the natural ground over the pad's disc); the first within 3 blocks wins, else the flattest. Audit: a startup log line per pad plus `Route Pokemon Center pads: N planned, worst relief, M over 8`. Seed 20261127: median planned relief 12 -> 3 blocks, pads over 8 blocks 42 -> 7 of 63 (left: Route 206 30, Route 14 26, Tohjo Falls road 27: no flat site within 150 blocks). Startup cost (2026-12-05, maintainer: no re-planning on a reboot): the picks are saved in the world's `cobbleregions/route-pads.json` and reused while a route keeps its length (restart: 30 ms); sites are scored with a quick 5-point look first, full look only for the best few, heights scanned from 40 blocks above the road. A new world's first start: ~76 s (was ~95-105); the planned-column site checks are ~97% of it (log line `Center site checks … ms`). Seed 20261127 with the new scoring: 64 pads, median relief 3, 4 over 8.
- **Size:** S
- **Where:** `gen/RouteCenters`
- **Problem:** roadside Centers are placed on steep ground and need big mounds (09.36.20, 08.57.14). Score spots
  along the route by local slope and pick the flattest in the allowed range.
- **Suggested check:** every roadside Center's pad needs at most a small height change from the natural ground (set a
  threshold in the audit).

### R-06 Short tunnels instead of steep climbs
- **Status:** done in code (claude, 2026-12-06): a ridge too long to tunnel at the grade line is climbed part-way and tunnelled
  through the rest (`RoadProfile.partLift`) when that saves 16+ blocks of climb and the tunnel is 48-240 blocks, off the
  road's ends and out of towns. Short tunnels (16-48 blocks) are allowed under a real mountain, 30+ blocks of rock at
  the crest (maintainer, 2026-12-06: "Allow short tunnels"). On seed 20261127 that adds a 23-block tunnel on Route 212
  (-6891, 12545) and a 31-block one on Route 216-217 (-7679, 9842), beside the existing 55-block one on Route 215
  (-6161, 11207). Still climbing over: knolls under 30 blocks deep, Route 215's other thin crest (too little rock at its
  edges for an arch), and three ridges whose tunnel would open at a road's end or in a town (Routes 45-46, 112, 3-4).
  In-game check owed at the two new tunnels. Earlier: Celestic
  switchbacks done (below). Earlier: Found 2026-12-05: Route 216-217 into Celestic drops ~55 blocks over ~38 down Celestic's blend
  ring (the town sits at Y 98 in a vanilla valley, the mountain at its edge at Y 170-227); the planned grade fell 115
  blocks in its last 10. Its switchback runs alongside the town, inside the ring, so a ridge tunnel can't open outside
  the town. Needs a design decision (switchbacks cut into the ring wall, a spiral tunnel, or a higher town level).
  Maintainer (2026-12-05): "For celestic town, use switchbacks". Done in `Places` (claude): a town end whose climb is
  over DESCENT_STEEP (2.5x) its distance gets `townDescent`, long legs over up to ~290 blocks with DESCENT_GAP of wall
  between them, anchored "descent"; in `profile()` the grade on them only climbs away from the town (DESCENT_GRADE,
  level landings), cutting ridges and filling dips, with no ridge lift or bridges there. Celestic box cel_sb2: the
  grade climbs from Y 99 at the edge to Y 182, with landings at 113 and 144 and no dips. Render
  `Pictures/Cobble Regions/views/celestic_switchbacks.png`. Applies to Route 216-217's two ends at Celestic; Route
  45-46 has no room and keeps its ordinary switchback. The general ridge-tunnel option below is still todo (not
  started by the roads agent, 2026-12-05; R-01's grade cones now keep any climb within MAX_GRADE, so an over-steep
  climb shows up as a long cut or fill, not as a step).
- **Size:** M
- **Where:** route planning in `world/Places`; cave route code
- **Problem:** routes climb steeply over ridges (09.14.41 near Mt. Moon's east exit, needing a stone bridge;
  09.35.06). Add a tunnel option to the route cost: tunnel cost grows with length, with a hard length cap, and
  steep surface steps get a penalty. Tunnels get gentle mouths (C-01).
- **Suggested check:** no route stretch exceeds the grade limit unless no capped tunnel could replace it; logged per
  route.

### Bridges

### B-01 Bridges join the road at both ends
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: fixed in code, last fix unverified in game (claude agent, 2026-12-06): `world/Places` (column), `tools/worldmap/bridgeaudit.py`
- **Fix (claude, 2026-12-06):** (1) Sea bridges: past a span's end over the open sea (`offshore` columns) the road stopped, a
  4-block drop off the deck into the sea (Route 12-15 at 924,310, Skyarrow Bridge at 9018,3863). The road now runs on over
  the sea on a deck at its grade until it reaches land (`OFFSHORE_DECK_STYLE`: the nearest span's style within 48 blocks).
  (2) A road crossing a river or lake at a low grade gets a deck unless it is in a cave route's passage; before, *any*
  cave route counted, even 80 blocks away (`tunnel != null`), so the road crossed as planks on the water, 2-16 blocks
  under the deck's end (Route 24-25 at 228,-1448 on seed 20261127, a 16-block drop; Route 24-25 at 308,-1582 to
  330,-1601 on seed 7302915546, ~30 blocks of road on the water). Found with `-Dcobbleregions.probe`; this last fix
  compiles but no world was generated with it (runs stopped at the maintainer's request).
- **Checks:** `tools/worldmap/bridgeaudit.py <world> <roads.csv>` (roads.csv from `-Dcobbleregions.dumpRoads`; worlds from
  `-Dcobbleregions.pregen=bridges`, a box round every bridge): for every span end, the step between the deck and the
  road's top blocks within 2 blocks of the joint (END), spans with no deck (NODECK), decks never more than 4 over the
  ground (LOW, B-02) and decks in a trench (TRENCH, B-02). Seed 20261127: before 76 spans, END 10, NODECK 4, LOW 23,
  TRENCH 10; after (other agents' road changes included) 82 spans, END 6, NODECK 0, LOW 1, TRENCH 2; the joints: 69
  ends step 0, 93 step 1, one 2 (Grand Underground northern entrance, -7993,9385, a cave apron), one 16 (Route 24-25,
  fix (2) above). Seed 7302915546 (before fix 2): 81 spans, END 7, NODECK 1, LOW 2, TRENCH 2. The remaining 1.5
  "steps" are slabs on roads at a 0.5-0.6 grade (1-block steps, R-06), not joints. Renders: `Pictures/Cobble Regions/views/bridges/`
  (`route12-15_seaend_before/after`, `route24-25_end_fix1`, `rnd_*`).
- **Check in game:** seed 20261127: Route 24-25 south end of its bridge, 228 ~78 -1448 (road on land, no water strip);
  Route 12-15 sea end 926 ~67 326; Skyarrow Bridge end 9018 ~ 3863. Seed 7302915546: Route 24-25 river crossing
  298..330, -1569..-1601 (deck, not planks on water).
- **Open:** seed 7302915546 Scorched Slab entrance road leaves Route 120-121 in a town ring at grade 102-111 while that
  route is at ~84, so its bridge (-2664,4263) starts 27 blocks over the road (render `rnd_scorchedslab_start.png`): the
  branch isn't pinned to its parent route's height (R-01). Seed 7302915546 Route 22-23 -1725,-507: the joint is right
  but an overhang stands 4-5 blocks over the road cut past the end (road cuts, R-0x). Grand Underground's 2-block step
  is the cave apron (caves).
- **Size:** M
- **Where:** `gen/Bridges`, bridge spans in `world/Places`, `gen/RoadDecorator`
- **Progress (claude, 2026-12-05):** near a bridge's end a town ring no longer pulls the road off its grade
  (`BRIDGE_RING_EASE`), and the road's core is held at its grade over the last 8-16 blocks (`BRIDGE_END_HOLD`).
  Route 209 at Hearthome went from an 8-block step to 1. A block-level end audit exists as a scratch script
  (deck top vs road 3 and 6 blocks past each end, for every bridge `-Dcobbleregions.logBridges=true` lists); not yet in
  the repo or run on two seeds.
- **Problem:** stone route bridges connected at neither end: 08.55.17 (Route 22 by the roadside Center),
  08.57.48, 09.06.52, 09.26.42.
- **Suggested check:** a bridge-end audit (both deck ends meet the road surface at the same height) passes for every
  bridge on two seeds.

### B-02 Bridges only over real gaps; smooth road cuts
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: fixed (claude agent, 2026-12-06): `world/Places` (span detection, column), `tools/worldmap/bridgeaudit.py`
- **Fix (claude, 2026-12-06):** cause of most low bridges: in `Places.column` the corridor of the road's own next
  (non-span) segment reached radially under short decks (`project()` clamps to the segment's end) and filled the gap
  the bridge was planned over, so a quarter of all bridges stood 1-3 blocks over solid ground or in a trench of their
  own fill. Now a column whose nearest road point is on a span gets no corridor from that road (`deckRoad`; past the
  deck's end the fill stops in an abutment face). No span on a landmark pad's disc (`padK` in `profile`).
- **Checks:** bridge audit, seed 20261127: LOW 23 -> 1 (Route 26-27 / Johto (2) at -1698,34), TRENCH 10 -> 2 (Route
  22-23 at -1653,-834, Route 214 at -5732,11921), NODECK 4 -> 0. Seed 7302915546: LOW 2, TRENCH 2, NODECK 1, all on
  cave entrance roads (Meteor Falls -5228,4356, Maniac Tunnel -5740,11888) and Route 22-23 -1723,-475. Renders:
  `route26-27_before/after.png` in `Pictures/Cobble Regions/views/bridges/`.
- **Check in game:** seed 20261127 the Route 26-27 bridge -1652..-1631, -90 (now over a gap); Route 22-23 -1653,-834.
- **Size:** M
- **Where:** `world/Places` (cut and fill, bridge detection)
- **Progress (claude, 2026-12-05):** two spans either side of a crest the grade was lifted over are no longer merged
  into one bridge over the hilltop, and a span running up to such a crest is dropped (Route 214 south of Veilstone).
  No span on a cave mouth's levelled approach unless it crosses water (Turnback Cave). Across a river the road holds
  its lower bank's height (`RIVER_BANK_REACH`), so the deck isn't on the waterline. In a town ring the road is never
  pulled below both the town's level and its own grade (it dropped into a 14-block trench between Veilstone and
  Turnback Cave's mouth).
- **Problem:** 09.07.13: a bridge spans a trench the road's own cut dug. Cuts must be smooth-sided and blended,
  and a bridge must never span a channel the road made.
- **Suggested check:** every bridge spans natural terrain lower than the planned grade (river, ravine), checked in the
  bridge audit.

### B-03 Simple park bridges
- **Status:** done for Celadon (where 09.25.17 is), other cities waiting (claude agent, 2026-12-05). `parks.f_pond`: a plain 2-wide plank deck reaching one block onto both banks, no fence rails (the rail of loose fences read as gates); `parks._link_bridges` joins both ends to the nearest trail, run last so the rest of the park and the city stay the same. Audit `validate.park_bridges` (in the park report): Celadon 2 bridges, 110 fences -> 0, 4 unjoined ends -> 0; rebuilt Celadon differs from the old template in 107 blocks, all at the two ponds; packaged. The other ten pond cities pass the audit when rebuilt, but their committed templates are older than today's builders (a rebuild changes 8k-480k blocks besides the bridges), so they need a full `build_cities_dense.py` + packageCities decided by the maintainer.
- **Size:** S
- **Where:** city park pieces (`prototypes/skyscrapers/parks.py`, packaged by `tools/package_cities.py`)
- **Problem:** 09.25.17: a small park bridge has too many fence gates, and they don't connect.
- **Suggested check:** park bridges have no gates (or only where they meet a fence) and join the paths at both ends.

### B-04 Keep random structures off roads and bridges
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: fixed (claude agent, 2026-12-06): `mixin/ChunkGeneratorMixin`, `tools/worldmap/structroads.py`
- **Cause:** random structures were already kept off roads (0 of 586 starts on seed 20261127). The ones on roads are
  map landmarks: they are forced placements and skip the off-road check, and Lake Valor's ruin
  (`cobblemon:ruins/old_garden_ruins`, 37 pieces, 50 wide) sat on Route 213's bridge. Before: 5 landmarks on roads
  (Route 222 ruins on the 213/222 junction bridge, a berry patch on Route 214, an observatory on Route 28, a witch hut on
  Route 24-25, a temple on Route 226-229).
- **Fix:** `ChunkGeneratorMixin.offRoads`: a landmark without a fixed floor or town (anchor none, pad or ground) is
  moved 2-24 blocks in 16 directions (never into a lake) to the first spot where no piece touches a road; failing that,
  the first spot that clears its centre piece, with the remaining pieces on a road left out. Logged as `moved dx dz off
  the road`.
- **Checks:** `tools/worldmap/structroads.py <world> <roads.csv>`: structure starts whose pieces cover a road sample.
  Seed 20261127: 0 of 677 and 0 of 629 (two runs); seed 7302915546: 0 of 674. Moved: Route 26 lookout, Bill's Sea
  Cottage, Desert Ruins (Route 111), Route 118 garden, Berry Master's garden, Route 119 lookout, Route 222 ruins, Rock
  Peak Ruins (2-16 blocks each). validateRegions passes on both atlases.
- **Check in game:** Lake Valor ruin on the playtest world (it needs those chunks regenerated); Route 222 ruins by the
  213/222 junction on seed 20261127 (moved 6,2).
- **Size:** S
- **Where:** `mixin/StructureMixin`, `world/StructureRules`
- **Problem:** 10.14.35 (Lake Valor): a ruin generated on top of a route bridge.
- **Suggested check:** random structure starts are refused on road and bridge footprints; StructureCheck finds none.

### R-07 Artificial mounds blend into the terrain
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: on by default (maintainer 2026-12-06: "ragged edges, we want them to look like real terrain"); needs an in-game check. `-Dcobbleregions.padBlend=false` switches it off (`Places.PAD_NATURAL`). Route and landmark pads: ragged blend edges (`edgeNoise`), natural density mixed over the outer two thirds of the ring; cave-mouth mounds: ragged, lumpy flanks (apron untouched); steep parts of pad rings and mound flanks stay rock (`SurfacePaintMixin.padRock`, `Places.artificialSlope`). Renders (before / R-05 / R-05+R-07): `Pictures/Cobble Regions/views/r07_pad_*.png` (Route 22-23 and 216-217 Centers, the 09.10.05 mound, both Oreburgh Gate mouths). Rock share round the Oreburgh mouths 12/8% -> 24/18%.
  Check in game (fresh world, seed 20261127; spots are map-cell centres, approximate): the Route 22-23 Center (route
  middle about -1640, -280), the Route 216-217 Center (about -7800, 9720), both Oreburgh Gate mouths (about -8040, 12360
  and -7960, 12360), the Mt. Moon mouths (about -520, -1160 and -40, -1160): pad and mound edges ragged, steep parts rock.
- **Size:** M
- **Where:** pads in `world/Places` (`landPadHeight`, pad blending), `gen/ShapeFunctions`
- **Problem:** levelled pads read as smooth, round grassy mounds: under a roadside Center (08.57.14) and over a
  cave mouth (09.10.05, also the Oreburgh Gate mouth). Pads should blend like town levelling: irregular edges,
  slopes matching the surroundings, rock showing on hillsides.
- **Suggested check:** pad edges follow the natural slope and surface material; reviewed on renders of 5 sample pads.

### Cave routes

### C-01 Cave mouths open at gentle ground
- **Status:** **Sorted 2026-12-06:** superseded by K-11 step 2: the 96-block level approach is now a 12-block apron, and a mouth within 96 blocks of a town or pad takes its height. Check in game. Earlier: in progress (claude agent, cave-route audit 2026-12-05: `mixin/RoadClearanceMixin`, `world/Places` cave parts, `gen/ShapeFunctions`, `mixin/SurfacePaintMixin`). `Places`: every cave mouth gets a level approach in front (cut and filled to the mouth floor until the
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
  2026-12-05 (claude agent): powder snow at a mouth's surface turns to snow block (`SurfacePaintMixin.mouthSnow`; not
  exercised, the fixed seed has none at Ice Path). Mouth audit in fresh worlds: every checked surface mouth opens on a
  random seed; on the fixed seed all open except Grand Underground central B, flagged as a 5-block step that a side
  cut shows is a walkable 1-in-2 climb. Ice Path's 2-block lip not reproduced.
  2026-12-05 audit (claude agent): every surface mouth of every cave route opens (walk-out from the mouth floor gets
  32+ blocks out) on the fixed seed (78 mouths) and the random seed below; Spear Pillar path both mouths open.
- **Size:** M
- **Where:** cave routes in `world/Places`, `mixin/SurfacePaintMixin`
- **Problem:** mouths on steep ground don't reach the surface: the approach climbs to a crater above the tunnel
  (08.59.58 to 09.00.43; also south of Violet, and Oreburgh Gate). A correct mouth for reference: 09.09.27.
  Place mouths where the outside ground is gentle, or grade the approach from the real surface height.
- **Suggested check:** a mouth-walkability audit (walk from the route into the tunnel without steps over 1 block)
  passes for every cave mouth on two seeds.

### C-02 Continuous tunnel floors
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: fixes in, audit passes on two seeds (claude agent, 2026-12-06; see the audit below); needs an in-game
  check, and the deck-edge item below is open. The 2 blocks under every cave-route floor are held solid
  (`ShapeFunctions.floorShell`, like the roof shell); lakes, springs, geodes and monster rooms stay out of the
  corridor (`RoadClearanceMixin.nearCaveRoute`). Floor holes with a drop of 3+ along Mt. Moon: 53 (Mt. Moon dripstone
  cave 28 deep) to 0 on two seeds; Oreburgh Gate 0. Renders: `views/caves/c02_mtmoon_floor_before.png`,
  `c02_mtmoon_floor_after.png`. The 7-8 deep calcite/amethyst-lined void at the Lake Acuity entrance: cause found
  and fixed, see the audit below.
  2026-12-05 cave-route audit (claude agent; fresh worlds, every cave route on the map: 65 routes, 32,410 centre-line
  blocks, 78 surface mouths). Causes found and fixed, all generic: (1) Lake Acuity's calcite/amethyst pit was Cobblemon's
  "exposed geode" habitat (`cobblemon:structure` feature): it looks for a cave floor, sinks 3 and pastes a cut-open geode,
  so it picked the route's own floor. `RoadClearanceMixin` keeps every template-pasting feature (fossils, Cobblemon
  habitats/ruins/fossils, modded geodes and dungeons, matched by class) out of the corridor, and lush caves' clay pools
  12 blocks clear of it (standing water in Acuity's corridor). (2) Diglett's Cave under Celadon was filled solid by the
  city's foundations: its arch stood above the city's level. A cave route's cover ground now takes a town's level where
  it runs under one (`Places.groundAt`). (3) Dragon's Den's entrance stepped into a cavern with 25 blocks of air under
  its floor: the 2 blocks under a cavern floor are held like a route's floor (`ShapeFunctions.cavernShell`, kept from
  carvers in `RoadCarverMixin`), and a route's deck survives through a cavern it crosses. (4) Ruins in Tohjo Falls' and
  Seaside Cave's entrance passages (sand blobs and pits across the walkway, also in Dark Cave, Seafoam, Giant Chasm, the
  Ruins of Alph and the League's Victory Road entrances) were the mod's own natural-cavern grottos: their tiles are
  picked farthest from the cavern's middle, which is where entrance passages come in. Grotto tiles now keep
  `GROTTO_R + GROTTO_CLEAR` clear of every cave route (`Places.nearRouteLine`). (5) A spruce on Underground Path 5-6's
  walkway 41 blocks into its open cut: no tree starts on a cave route's floor (`RoadClearanceMixin`). (6) Converter:
  entrance passages no longer run through another cave's tiles or cut diagonally between two of them
  (`cave_connectors`): Victory Road and the Grand Underground's NE entrance shared a tile 28 blocks apart in height,
  Relic Passage and Relic Castle likewise; `regions/atlas` and `regions/atlas-test` regenerated.
  Fixed seed 20261127 (world c02b, before fixes 4-5): every surface mouth opens, dripstone 0; Diglett NOFLOOR 61 -> 0,
  VOID 20 -> 3, WATER 31 -> 5 (left: banks and water sealed under the floor); Acuity VOID 32 -> 0, WATER 20 -> 0;
  Dragon's Den and Oreburgh Gate clean. Render: `views/caves/c02_diglett_under_celadon_before_after.png`.
  Random seed 5294817736 (world c02r2, with fixes 1-6): every surface mouth opens (77), dripstone 0, no structure in any
  corridor (grotto ruins gone), NOFLOOR 1. Found there and fixed after it, generic (verification runs below):
  (7) Lake Verity's entrance passage and the Grand Underground southwest entrance ran just under "Lake at Y 80" with
  their arches through its bed, and the lake fill flooded the corridor 15 deep (WATER 478 and 231); Lake Verity's cavern,
  49 under the natural ground, lay inside the lake. A cave route's cover and a cavern's depth now count from a water
  lake's bed (`Places.lakeBed`, its level + 1 - depth, out to its bank; lava craters unchanged). (8) Where two cave routes
  cross (Diglett's Cave over Underground Path 5-6's entrance passage, 8 blocks apart) each column carved only its nearest
  route: the lower arch cut away the upper floor (VOID 68/74) and the aquifer filled the other route's band (WATER 103).
  Columns now know the second route (`Places.Column.tunnel2`): its corridor is carved, its 2-block deck kept where it
  stands `CROSS_CLEAR` (5) above the other floor (`ShapeFunctions.crossingDeck`), kept dry (`RoadAquiferMixin`) and
  masked from carvers. (9) Powder snow on Lake Acuity's walkway, in its open cut and under its roof (a patch 4 deep over a
  6-deep pocket): powder snow on a cave route's floor and up to 6 under it turns to snow block
  (`SurfacePaintMixin.mouthSnow`; was mouths only).
  Verification, random seed (worlds c02v, c02w; Lake Verity, Valor, Acuity, Grand Underground SW, Diglett's Cave,
  Underground Paths 5-6 and 7-8, Tohjo, Seaside: 12 routes, 6,803 centre-line blocks): NOFLOOR 0, DRIP 0, no structure
  in a corridor, every mouth opens; Lake Verity and the GU SW entrance WATER 478 and 231 -> 0, Valor clean, Acuity VOID
  0 and WATER 0 (powder snow left only off the corridor); the Diglett/UP 5-6 crossing VOID 68 + 74 -> 27, WATER 103 -> 8:
  each floor runs on, what is left is the side drop where the two corridors meet 7-8 apart in height, with water sealed
  2 under the lower floor (same class as the chamber deck edges below); Seaside 3 edge columns over a chamber. Fixed
  seed after fixes 7-9 (world c02x, same routes): no regression, NOFLOOR 0, DRIP 0, no structure in a corridor; Diglett
  VOID 3, WATER 5 as before (banks, sealed water), Verity, GU SW, Tohjo, Seaside, Underground Paths clean, Acuity one
  2-block step, Valor two 3-deep pockets at the edge.
  Deck edges (claude agent, 2026-12-06, maintainer's decision; offline checks only, needs an in-game check): where a
  route crosses a natural chamber on its deck (Twist Mountain, Reversal passage, Relic Passage, Giant Chasm, Relic
  Castle, Seaside) or a second cave route's corridor (the Diglett's Cave / Underground Path 5-6 crossing), the deck
  ended at the half width with a drop of 5-45 beside the walkway and no railing (the old C-04 railing needed a natural
  chamber's column and a void right under the deck edge). Generic rule now (`SurfacePaintMixin.dropBeside`,
  `deckLip`): the walkway's outer column gets a rock rail wherever the ground beside it falls more than 3 blocks (a
  neighbouring column in the chunk open from just under the walkway to 4 below; across a chunk border, judged from the
  neighbour's plan: a cavern room, chamber or other corridor floor 4+ below). The rail is a low wall of the cave's own
  stone (cobblestone/mossy, cobbled deepslate/tuff, blackstone, sandstone, diorite for ice and crystal caves) with
  about every fourth block a rough lump of the same rock; walls connect once the chunk is finished. It also runs
  through non-natural cavern rooms and, for the upper of two crossing routes, where it is the column's second route
  (`crossingLip`). No lantern on a rail column; lanterns stay on the route only. Check in game (seed 20261127; map-cell
  centres, approximate): Twist Mountain (about 6840, 2040), Reversal passage (about 9880, 2360), Giant Chasm entrance
  (about 9880, 2120), Relic Passage (cavern about 7960, 3640), Relic Castle (about 8120, 3640), Seaside Cave entrance
  (about 10360, 1320), Diglett's Cave over Underground Path 5-6 (Diglett's Cave runs -920, -920 to 520, 40): a rail
  beside every walkway stretch over a drop, none in ordinary enclosed corridors. Still open: single sculk catalysts
  make 2-block bumps on deep-dark floors (Acuity, Turnback), walkable round.
- **Size:** S
- **Where:** `mixin/SurfacePaintMixin` (tunnel finishing), `mixin/CarverGuardMixin`
- **Problem:** 09.11.02: a natural cave cut through the tunnel floor after the route was made. Bridge real voids,
  fill small drops.
- **Suggested check:** a floor-continuity audit along each tunnel passes on two seeds.

### C-03 Lanterns mark the path; dripstone off the corridor
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: lanterns done, dripstone needs an in-game check. Maintainer (2026-12-05): drop every cave lantern not on
  the path. `SurfacePaintMixin` already places them only along cave routes (`finishTunnel`, one every ~20 blocks on
  alternating walls); halls and caverns get none. Earlier (2026-12-04): "Reduce the number of lanterns in custom caves a little bit. Have
  them focused around the route itself, with the sporadic lanterns out and about." `SurfacePaintMixin`: lanterns at
  1 in 60 floor spots beside the cave route, 1 in 80 along trails and side passages, 1 in 350 elsewhere. The cave
  biomes (`tools/gen_cave_biomes.py`, `DROP`) no longer place large dripstone, dripstone clusters or pointed
  dripstone; the stalactites left are in vanilla's natural pockets (1,451, was 3,019). Needs an in-game check.
  2026-12-05 (claude agent): `RoadClearanceMixin` keeps pointed dripstone, clusters and large dripstone out of a cave
  route's corridor and headroom (`nearCaveRoute`). Dripstone in the corridor: 997 on the old play world (Lake Acuity
  652, Grand Underground 241), 0 on two seeds. Lanterns: only along the route (`finishTunnel`, about one per 20
  blocks; Mt. Moon 15, Oreburgh Gate 3, Lake Acuity 6-8), 0 within 24 blocks beside it. The 1-in-60/80/350 code above
  no longer exists: a later maintainer note in `finishHall` removed lanterns off the routes, so there are no sporadic
  ones. Needs the maintainer's call on whether to bring some back.
  2026-12-05 audit (claude agent), every cave route on the fixed and a random seed: no pointed dripstone in any
  corridor or its headroom (0 of 32,410 centre-line blocks, 14 blocks up).
- **Size:** S
- **Where:** `mixin/SurfacePaintMixin`, `mixin/LakeCleanupMixin` (for the clutter pattern)
- **Problem:** caves have lanterns scattered over cavern floors and too many stalagmites and stalactites on the
  walkable corridor. Lanterns belong on the floor of the direct route only.
- **Suggested check:** no lantern lies off the route corridor and no dripstone sits in the corridor or its headroom.

### C-04 Caverns as several natural chambers
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: natural chambers are the normal behaviour (maintainer 2026-12-06: "just go for it"; prototype wording
  dropped from the code): tile caverns (not pool caverns) and side caverns are natural unless
  `-Dcobbleregions.naturalCaves=off` or a name list limits them; chambers along a route's own middle stay replaced by
  side caverns (`-Dcobbleregions.routeChambers`, the maintainer's 2026-12-04 call). Walkways over chambers now get rock
  rails (C-02 deck edges). Needs an in-game look. Earlier: before/after renders for review 2026-12-04,
  `Pictures/Cobble Regions/views/caves`. Square roof drops of about 20 blocks in Dark Cave's chambers (`Places.coverGround` took the plain lowest 8-block grid estimate) fixed 2026-12-04: a low reading now fades with distance, making a rounded bulge. Cave waystones (replaced by signs, C-25). Surface entrances done (2026-12-03): every cavern is reached by a cave route or an entrance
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
  the whole cave-route cross-section, and (since K-11 step 3) the rock shell over cave routes and caverns is forced solid and no feature may open it
  (`gen/FeatureGuard`); the old `gen/HoleCover` plugging pass is gone. On the fixed seed Mt. Moon's route had rock to
  Y 99 over x -432, z -1230 after the surface and the carvers, and a feature opened it afterwards.
- **Size:** L (split before starting: natural shape, the route through it, lanterns and structures, block replacement)
- **Where:** caverns in `world/Places`, `gen/ShapeFunctions`
- **Problem:** caverns are one huge, flat, regular room: 09.12.42 (east of Pewter), 09.29.20 (Seafoam Islands).
  Build them as several chambers of varied size with uneven floors and ceilings, joined by short route-like
  passages, each cave with a surface entrance (may spiral down).
- **Suggested check:** the user approves renders of two rebuilt caves, and every cavern is reachable from the surface.

### C-05 No lakes or water at cave mouths
- **Status:** done (2026-12-04). Lake and spring features don't start within 16 blocks of a cave mouth's cut and
  approach (`RoadClearanceMixin`), and a cave route plus 8 blocks either side stays dry from its floor to 16 above
  (`RoadAquiferMixin`): the aquifer had filled vanilla caves beside Mt. Moon's east ramp at sea level. Mouth audit:
  no water within 24 blocks of any generated mouth on the fixed seed (8 mouths)
- **Size:** S
- **Where:** `mixin/FeatureStartMixin`, `mixin/RoadAquiferMixin`
- **Problem:** 09.14.41: a floating lake where a cave route should come out (east end of the cave east of
  Pewter).
- **Suggested check:** no water source lies within a set distance of any cave mouth, checked by the mouth audit.

### C-06 Oreburgh Gate between Oreburgh and Jubilife
- **Status:** **Sorted 2026-12-06:** walkable on two seeds; the last 10-15 block grass gap to Oreburgh's first street may be closed by K-11 step 1's town plate. Check in game. Earlier: in progress (claude agent, 2026-12-05). Cause: before the 12-03 cave connectors no road reached either
  Gate mouth (Route 203 in the atlas is only the cave route, so the user walked overland). It now generates and is
  walkable on the fixed and a random seed. Its east mouth is 40 blocks from Oreburgh and 9 above it, and the mouth's
  level approach made a 7-block wall (fixed seed) or an 8-deep pit (random seed) at the exit; `Places.apronLength` now
  stops a mouth's approach `APRON_FADE` short of a town its road reaches. Walk test reaches the far mouth on both
  seeds, continuous climb. Open (road/town code): the connector ends at the town cell edge while the village ground
  starts about 16 blocks in; whether the town ring covers that gap depends on whether the village was laid out before
  those chunks (town mask null at the probe).
  2026-12-05 (claude agent): the connector's town end is pulled to within `END_REACH` (104) of the village's
  start chunk (`Places.edgePoint`; Oreburgh's west edge lay ~170 from it, outside what is laid out before those
  chunks). Fixed seed: the Gate is clean (no holes, water or steps), both mouths open, and the road from the east
  mouth runs level at y 68 to -7904, 12312; flat grass at the same height carries on 10-15 blocks to the first village
  street (render `views/caves/c06_oreburgh_east_mouth_road_c02b.png`). Open (village layout/road): that last grass gap.
- **Size:** S
- **Where:** `tools/convert_atlas.py` (Route 203 cave), cave routes in `world/Places`
- **Problem:** the user didn't meet Oreburgh Gate on Route 203. Find out whether it generated, is too short, is
  bypassed, or has unreachable mouths. It should be a short tunnel the route passes through.
- **Suggested check:** walking Route 203 from Jubilife leads through the Gate into Oreburgh.

### C-07 Cave biomes with the games' spawn tables
- **Status:** **Sorted 2026-12-06:** built (biomes and spawn tables generated); in-game check owed. Earlier: in progress (2026-12-04). Maintainer: "make those locations custom biomes ... And then give them spawn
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
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. K-11 step 2 also runs sea-route ends with no place near to the nearest shore (P9). Earlier: in progress (claude agent): code done (SeaRoutes landings run the path to the shore; pier towns approached along the pier line). 2026-12-05: the five far landings fixed: ROUTE_FIXES for Hoenn 122 (lands on Route 123's loop), Sinnoh 223 (Surf to the League island's south shore + a short Route 223 road to the League pad) and Unova 17–18 (to P2 Laboratory's islet); `Places.snapToLandPads` no longer runs a Surf-landing road end back to a pad behind it (fixed Routes 221 and 226–229, also Route 103 west and Route 27/Tohjo Falls). The audit now FAILS a landing over 120 blocks from anything built; validateRegions passes on atlas and atlas-test (worst landing 100 blocks). World check 2026-12-05, seed 20261127 (world sea_s1): Olivine's path runs to the end of its pier; the Seafloor cove box has no water above y 63. Second seed still to do. 2026-12-06: random-seed check unverified (in-game checks moved to the maintainer): **check in game** that Olivine's Surf path reaches its pier end (Olivine about -5040,-320 to -4720,0, pier on the west side) and that other landings (Hoenn Route 122, Sinnoh Route 223 to the League island) meet a road or shore
- **Size:** M
- **Where:** `gen/SeaRoutes`, `gen/PortDecorator`
- **Problem:** sea routes stop short of land (Olivine's and others). Each must run to its town's pier or shore and
  meet the land route or street there.
- **Suggested check:** every sea route end is within a few blocks of a pier, shore road or street, in all regions.

### S-02 No orphan sea-route segments
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: in progress (claude agent): code done (chains joined at sea, Ts snapped, loose sea ends led to the nearest place; orphan-segment check in validateRegions passes on both atlases). World check 2026-12-05, seed 20261127 (world sea_s1): the elbow west of Pallet (-1726,461) is now part of a continuous path that lands on the shore at both ends, by the roads it joins (about -1865,440 and -1700,295). Second seed still to do. 2026-12-06: random-seed check unverified (in-game checks moved to the maintainer): **check in game** that the seabed path west of Pallet (about -1726,461) runs on to the shore at both ends
- **Size:** S
- **Where:** `gen/SeaRoutes` (chain building from `W` tiles), `tools/convert_atlas.py`
- **Problem:** 09.32.00, about -1726,461 (sea west of Pallet): a lone elbow of seabed path that joins nothing.
- **Suggested check:** an orphan-segment check (every chain connects places at both ends) passes in `validateRegions`.

### S-03 Sea structures keep clear of routes
- **Status:** done (`SEA_ROUTE_CLEAR`: every sea structure keeps 2+ tiles from any Surf route; Kyogre now 7 tiles; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `SEA_STRUCTURES` in `tools/convert_atlas.py`
- **Problem:** 10.27.02: Kyogre's site sits directly on Route 128. Keep a minimum distance from route
  centrelines; check Sky Pillar, Lugia and the other sea sites too.
- **Suggested check:** the converter reports the distance of each sea site from the nearest route, all above the
  minimum.

### S-04 Identify the water column near Kyogre
- **Status:** **Sorted 2026-12-06:** fixed in code; the test-world check is owed (in game). Earlier: in progress (claude agent): cause found: Seafloor Cavern's shipwreck cove (cavern structure) has a surface shaft piece (cove1/cave, y 44-83) that stood over the sea; ChunkGeneratorMixin now drops cavern-structure pieces rising from the seabed above the sea; test-world check still to do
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
- **Status:** **Sorted 2026-12-06:** option A applied; in-game check owed. Earlier: option A applied (claude agent, 2026-12-06), world check to do. The maintainer chose A (high crest).
  `edit_mountains.py coronetA` raised `elevation.bedY` on 330 Sinnoh cells along one continuous level-9 spine (map
  only, no converter change). Knock-ons after regeneration: the Spear Pillar cave path now comes out at tile [43, 35]
  (level 6, toward Route 209; was [44, 32], level 8) with a switchback on its entrance road; it crosses the Grand
  Underground central sector, so that cavern's own entrance (Battle Frontier side, mouths [34, 40] and [28, 45]) and
  its road are dropped (14 cavern passages, was 15); Route 216–217 (2) gets 11 switchbacks (was 5) and Route 209 one;
  the Great Marsh wetland lowers 79 tiles (was 93) and pools 5-9 move; Spear Pillar stays on its summit at [38, 32]
  (mean level 8.9 round it, was 8.7). validateRegions passes on both atlases.
  Check **in game**: the crest from Spear Pillar (about -7240,11160) north along the range; the Spear Pillar path mouth
  (about -6960,11600); Route 216–217 switchbacks (about -7840,9840); the Grand Underground central sector (about
  -6765,11258) still reachable through the Spear Pillar path.
- **Proposal (2026-12-05):** rendered, waiting for the maintainer. Two map-only options (`elevation.bedY`), both validate on both scales: A high crest (continuous level-9 spine, same footprint) and B broad massif (wider, flanks out to the roads round it). Renders `Pictures/Cobble Regions/views/mountains/coronet_*_options.png`.
- **Size:** M
- **Where:** `ELEVATION_FIXES` in `tools/convert_atlas.py`, `regions/atlas/sinnoh.elevation.txt`
- **Problem:** Sinnoh's mountains should be unusually high and expansive, with a summit worthy of Spear Pillar
  (P-01). A deliberate exception to "keep mountain heights".
- **Suggested check:** the user approves an oblique render of Coronet.

### M-02 Mt. Chimney as a huge volcano with a lava crater
- **Status:** **Sorted 2026-12-06:** done as decided (maintainer 2026-12-06: no western shoulder, crater placement kept); in-game check owed. Earlier: in progress (claude). Lava crater prototype: lakes take `"fluid": "lava"` (converter `crater.fluid`),
  the crater fills with lava, its banks turn to basalt, blackstone, tuff and magma for 40 blocks
  (`SurfacePaintMixin.volcanicShore`). Render sent 2026-12-05 for approval. Elevation (a huge mountain) not started.
  Maintainer: "Mount chiminey should be volcanic all around the crater, like the biome". Done: Terralith paints its
  volcanic biomes only above its first guess of the surface, so the dug-down crater bowl came out as stone and grass.
  `SurfacePaintMixin.volcanicGround` now paints reshaped columns in volcanic biomes with the biome's own mix (basalt,
  smooth basalt, blackstone, gravel, magma seams in the crater). Box volc_t5: 0 grass tops in the volcanic crater
  biome (was 195). Render `Pictures/Cobble Regions/views/mt_chimney_volcanic_ground.png`.
  Crater placement (2026-12-05): the converter's `crater_spot` puts the crater on the free land tile within 4 tiles
  whose lava disc (radius + 16 blocks) covers the fewest road and town tiles, never on a town or road tile. Normal
  scale: one tile from the atlas spot, disc clear. Test scale: next to the summit, one road tile still under the
  rim (reported as a warning). The "Routes 111-113 end in a lake" warnings are gone; validateRegions passes on both.
- **Maintainer (2026-12-06):** no western shoulder (option B) and no crater code change; the crater placement is good.
  Nothing applied from the elevation proposal. Known: at test scale only, after the Hoenn coast redraw (K-10) the crater
  sits 2 tiles from the atlas spot (was 4) and validateRegions warns "town Lavaridge has lake water under 2 of its 36
  quarter-tiles"; the normal scale is unchanged (crater at [17, 22], no warning).
- **Proposal (2026-12-05):** elevation rendered, waiting for the maintainer. The atlas core is already level 9 and boxed in by Routes 111-113 and Lavaridge, so an in-place map edit changes 3 tiles (A); B adds a level 7-8 shoulder west toward Meteor Falls. Crater, Magma Hideout and the cable car keep their spots in both. Renders `Pictures/Cobble Regions/views/mountains/chimney_*_options.png`.
- **Size:** L (split: elevation, lava crater lake, Groudon anchoring, rim path)
- **Where:** `tools/convert_atlas.py` (elevation, lake definition), lakes in `world/Places`, `world/Anchoring`
- **Problem:** 10.28.59: the summit is a green bowl with a water lake and Groudon's volcano sits low in it. Make a
  huge volcanic mountain, a lava crater well above today's lake (volcanic rock, magma, lava pools) and Groudon's
  cone rising out of it. Lava must not reach routes, the cable car or the Magma Hideout entrance.
- **Suggested check:** the user approves an oblique render, before it goes into a full regeneration.

### M-03 Decide on ridged mountains
- **Status:** **Sorted 2026-12-06:** deferred (maintainer 2026-11-30: "hold off, note it as something to try later"); a Mt. Silver prototype comes first when it returns.
- **Size:** S (the decision); the work itself is deferred
- **Where:** see the Deferred section
- **Problem:** the ridged-mountains idea can be tried during 1.2 or left for later. Ask the project owner.
- **Suggested check:** the decision is recorded here.

### L-01 One water level for map lakes and lake structures
- **Maintainer approved (2026-12-05):** lakes held at sea level sit at Y 62 (one below the old 63, level with the sea), and Route 218 goes round the Y 72 lake.
  Maintainer decided (2026-12-05): Y 62 is a minimum; a lake whose rim is higher keeps its higher level (what `Places.lakeLevel` already does).
- **Status:** done, awaiting playtest (claude agent; started by codex). Lake-guardian structures get a `"lake"` anchor
  (their water on the planned lake's surface, pond centred on the lake, outer piece ring left out) and
  `gen/LakeGuardians` opens their shore band into lake water and freezes an icy guardian's lake evenly. Fixed on
  top: the band was skipped wherever a road's shaping reach (~60 blocks) covered it (`onRoad()` now); thin skins of
  dirt/mud/sand/ore over flooded caves under the bed are cleared (`LakeCleanupMixin`); a lake held at sea level sits
  on the sea's top water block, Y 62 (`Places.lakeLevel`: at 63 it stood 1 over the sea beside Lake Verity); a lake
  whose rim is higher keeps its rim level. Test worlds lakeL1..L7 (seed 20261127): one surface per lake, island
  above it, Acuity all ice, no band remnants. Y 62 recheck (block reads): seed 20261127 (lakeL8): Valor is one
  water body at Y 62 (66,948 columns, no water at any other level, no step against shore or sea), island above it;
  Lake of Rage is one body at its rim level Y 73 (not sea-held), with one 13-column dip of 1-2 blocks on its
  north-west shore near -3583,-1470 (already in lakeL5, not from this change). Second seed 507161831 (lakeL9): Valor's
  rim puts it at Y 63, one enclosed body (62,852 columns), and its only step is a 3-column, 1-block dip at
  -5842,12317; Lake of Rage is one body at Y 85 with dips of 1-4 blocks on 26 shore columns near -3383,-1486. Still
  open: those small shore dips, and 306 thin shore overhangs on Valor's outer band (217 at Y 63). 2026-12-06: the
  random-seed block read was not done (in-game checks moved to the maintainer): **check in game** Lake Valor (about
  -5969,12226) and Lake of Rage (about -3452,-1653): one water surface, guardian island above it, Acuity (about
  -7800,8880) evenly frozen.
- **Size:** M
- **Where:** `world/CobbleRegionsState`, `world/Anchoring`, lakes in `world/Places`
- **Problem:** Lake Acuity (10.03.08): the COBBLEVERSE lake sits at the bottom of the map's lake, half water and
  half ice, with floating stone and Uxie's island underwater. Lake Valor (10.14.35, about -5932,12248): the
  structure's lake stands raised inside the map's lake, held up by a grassy ring.
- **Suggested check:** each guardian site sits on its island above one shared water surface; Acuity freezes evenly and
  its island is reachable; no floating stone.

### L-02 No inner rings in lakes
- **Status:** fixed in code (claude, 2026-12-07), in-game check owed. The ring was Lake Verity's: Verity Cavern's map
  point lies ~65 blocks outside the lake, so the lake got no guardian and its shore band stayed. Fix:
  `Places.guardianLake` takes the nearest lake within 160 blocks. Test world: Verity is one body of water at Y 62.
  **Check in game:** -8966,12680. Reopened 2026-12-07 (one lake still had its ring). Earlier: done, awaiting playtest (claude agent). The Sinnoh rings were the guardian structures' own shore band
  (L-01). Lake of Rage had no ring but an island pad with a bridge (its lookout landmark, now moved to the shore by
  `Places.landmarkShore`). Random surface structures no longer start in a map lake (`StructureMixin`: a taiga
  pyramid stood as a square island in Lake Verity, a witch hut sank in the Lake of Rage).
- **Size:** S
- **Where:** lakes in `world/Places`, `mixin/LakeCleanupMixin`
- **Problem:** 09.59.42: Sinnoh's lakes have a ring of land with trees inside them. Check Lake of Rage too.
- **Suggested check:** every map lake is one body of water out to its shore.

### L-03 No route bridges into lakes
- **Status:** done, awaiting playtest (claude agent). The Valor bridge led to the Hotel Grand Lake garden pad, which
  the scaled-up lake covered: land landmarks in a lake move to the nearest shore (`Places.landmarkShore`, codex). On
  top: `RouteSpec.build` keeps every non-bridge route out of lakes on its finished curve (nodes changed later by pad
  snapping or joins, or pulled in by corner rounding, put Route 218 straight across the lake at Y 72 and Route 217
  16 blocks into Lake Acuity), and `validateRegions` now fails on any non-bridge route whose road reaches lake water.
  Route 218 going round the Y 72 lake was approved by the maintainer (2026-12-05). Rechecked on seed 20261127 (lakeL8)
  and seed 507161831 (lakeL9): Valor and Lake of Rage are open water with no bridge or road across them.
  2026-12-06: the remaining validateRegions warnings ("route ends in a lake", "town has lake water under it") are
  all town edges inside a round lake, or the Canalave canal misread as a lake: see L-05.
- **Size:** S
- **Where:** route planning in `world/Places`
- **Problem:** at Lake Valor a route bridge crosses the lake to the inner ring. Routes go round lake shores unless
  the games have a bridge.
- **Suggested check:** no bridge ends inside a lake that the games don't bridge.

### L-04 Rivers from the natural terrain
- **Status:** **Sorted 2026-12-06:** fixed in code, committed (42ef37d); in-game check owed. Earlier: in progress (claude agent). Maintainer approved the narrow-valley renders (2026-12-05); a second-seed check is still owed. `gen/MaskedRidges` steers
  vanilla's ridge noise along atlas rivers; `Places.riverRidges` (used by `WorldMask.ridges`) now holds |weirdness| to
  a narrow V (0.05 at the river's edge, rising steeply up the banks, back to natural by 70 blocks out) instead of
  scaling it down over ~50 blocks, which had made 60-150 block lakes. Vanilla then makes the valley, river biome and
  sea-level water; the hand-carved channel is gone (shallow bed clip only where an elevated river needs it). Test
  world `riv_c2` (seed 20261127): Violet river 12-30 wide, Route 10 river a vanilla gorge, Route 32 bridge intact.
  2026-12-06: the second-seed check is unverified (in-game checks moved to the maintainer): **check in game** on a
  random seed the river south of Violet (about -3880,-120 to -3640,600), the Route 10 river (about 1160,-1160 to
  1240,-280) and the Route 32 bridge: natural valleys, water at sea level, bridges joined at both ends.
- **Size:** M
- **Where:** `gen/MaskedRidges`, `world/WorldMask`, rivers in `world/Places`, `gen/Bridges`
- **Problem:** south of Violet: an unnaturally carved river. Rivers should look like Minecraft's own.
- **Suggested check:** rivers follow the atlas line in natural valleys, with bridges and route crossings still working;
  the user approves renders of two rivers.

### L-05 Round lakes keep off towns; canals are not lakes
- **Status:** done (claude agent, 2026-12-06), world check to do. Maintainer: "keep them a bit away from towns". The
  patch below is applied to `tools/convert_atlas.py` as proposed (canal strips, no far-lake area, `keep_lake_off_towns`).
  Result after regeneration: normal Sinnoh canal lake gone (13 lakes to 12), Verity moved 68 blocks and radius 135 to 81,
  Acuity moved 44; test Kanto Y 82 lake left out (Cerulean), Verity moved 24 (r 67 to 56), Acuity 56, Valor 44 (r 71 to
  53), Unova Y 104 moved 20. Only `sinnoh.places.json` (normal) and the test `kanto_johto`, `sinnoh`, `unova` places
  files changed. validateRegions passes on both atlases with no "lake water under town" or "ends in a lake" warning.
  (Later the same day the Hoenn coast redraw moved the test-scale Mt. Chimney crater 2 tiles, and it now warns "town
  Lavaridge has lake water under 2 of its 36 quarter-tiles" at test scale only; see M-02.)
- **Size:** S
- **Where:** `tools/convert_atlas.py` (`build_grids` raised water, the round-lake step in `build_places`)
- **Problem:** validateRegions warns: normal scale Twinleaf (lake water under 4 of 36 quarter-tiles) and Canalave (1
  of 64); test scale Cerulean 9/64, Twinleaf, Hearthome, Snowpoint, and route ends in lakes (normal Route 218 at
  -9156,12211 earlier; test Route 213 (2), Route 216–217 (2), Route 3–4 (2)).
- **Causes:** (1) Round lakes are wilderness and grow with the map (area x S^2, centred on the atlas centroid) while
  towns keep their size, so the water reaches under towns: Lake Verity (Lake at Y 80, -8966,12749, r 135) reaches 101
  blocks into Twinleaf; Acuity 22 into Snowpoint; at test scale the Kanto Y 82 lake sits inside Cerulean, Valor in
  Hearthome. The converter only warned (T-12), and for Kanto not even that: lakes are made in Johto's pass, before
  Kanto's towns are in `town_tiles`. Every "route ends in a lake" warning is a route end pinned at such a town edge.
  (2) "Lake at Y 72" (-9160,12320, r 95, by Canalave's south-west corner) is not a lake: it is Canalave's canal, a
  one-tile strip of river tiles (Sinnoh grid rows 59-63, col 3, waterY 68-73) beside the sea, which the map already has
  as the "Canalave channel" river line. Not the Route 218 strait. The games have no lake there.
- **Proposed fix:** (a) raised water in strips at most two atlas cells across (along a row or column) is a stream or
  canal, not a lake (only Sinnoh's canal is such a group with a level range a lake could take); original-scale lakes
  more than an atlas unit from any water no longer add their area to the nearest lake (a 2-tile one far inland had
  been added to the canal lake, and with it gone would have grown Verity). (b) `keep_lake_off_towns`: a round lake
  keeps 24 blocks of shore from every town footprint (all towns' planned footprints); it moves (at most 240 blocks)
  and shrinks if needed (to no less than 0.6 of its radius), cheapest first, never with more of it over the sea; a
  lake whose middle is under a town is left out. Uses the mod's own lake wobble, so the check is exact.
  Result: normal: canal lake gone; Verity moved 68 blocks north-west and radius 135 to 81; Acuity moved 44 blocks.
  Test: Kanto Y 82 lake left out (it sat in Cerulean); Verity moved 24, r 67 to 56; Acuity moved 56; Valor moved 44, r
  71 to 53; Unova Y 104 moved 20. Only the `lakes` lists change. validateRegions on the proposed atlases: OK on both,
  no lake warnings left. Renders (red = lake now, blue = proposed):
  `Pictures/Cobble Regions/views/water/lakes_off_towns_*.png` (Twinleaf+Canalave and Snowpoint at normal scale;
  Twinleaf, Hearthome, Snowpoint, Cerulean at test scale).
- **Still open after it:** normal-scale Route 218's land stretch runs from Canalave to Canalave along the city's south
  edge (path [52,10]-[52,8], both ends at Canalave) and goes nowhere; the Route 218 lookout hangs on its end. Map or
  route-continuity question, not water.
- **Suggested check:** **in game** (fresh world): Twinleaf (about -8960,12800 to -8720,13040) and Canalave (about
  -9200,11920 to -8880,12240) dry, no lake at Canalave's south-west corner (-9160,12320); Lake Verity whole beside
  Twinleaf (centre about -8966,12681) with its guardian island; Lake Acuity (about -7844,8880) clear of Snowpoint
  (-7480,8920).

---

## 1.3 Cities and towns


### G-13 Unova: the region's maps
- **Status:** maps redrawn (claude, 2026-12-09); the owner's look owed, in game and on the render
- **Size:** L
- **Where:** `maps[]` Unova in `regions/source/region-plans.json`
- **Problem:** Unova was a mosaic of random biomes. The owner, 2026-12-09: "build the Unova Region maps, don't worry
  about city/town details aside from size/location. Custom making those."
- **Done:** biomes, heights, routes and cave entrances redrawn from the Black 2/White 2 world map: the two estuaries,
  the desert from Nimbasa to Castelia, Twist Mountain's snow, the western range, the volcano. Routes 5, 8-11, 15-16 and
  Skyarrow are land with a bridge only over the water; Route 10 and Route 22-23 each have their own Victory Road; new
  paths to Celestial Tower and Dragonspiral Tower. Cities are 4 tiles across, Black City 5, the big three 6 (or their build).
- **Left:** gyms, the League, city detail (hand-built). Anville has no road (a train in the games).

### T-24 Less flattened ground round small towns
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world)
- **Size:** S
- **Where:** `Places.SMALL_PLATE_SCALE`, `PLATE_BLEND_*`; `world/PlaceParser`, `world/TownShape`
- **Problem:** the owner, 2026-12-09: "reduce the size of the flattened area around smaller towns in all regions."
- **Done:** a town of 9 tiles or fewer levels 72 blocks round its middle (84 with a gym), not 90; every village then
  blends out over 16-48 blocks, not 28-64. A town's reach falls from 122-158 blocks to 92-124.

### T-25 Our biomes on the Pokénav
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (no new world needed)
- **Size:** S
- **Where:** `tools/gen_biome_names.py`, `assets/cobbleregions/lang/en_us.json`
- **Problem:** the Pokénav says "Unknown Biome" for a biome with no display name, and our caves and lakes had none.

### T-26 Streets for walking, no cars
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world)
- **Size:** M
- **Where:** `street_life.PAVING`, `build_cities_dense.draw_street`; `gen/Cities.Meta.paving`, `gen/CityBuild`, `gen/SuburbBand`
- **Problem:** the maintainer, 2026-12-09: "Make the streets walkable, not car streets, and drop the cars - barely any cars in pokemon."
- **Done:** every street is the city's own paving from side to side, with flower beds and benches down the wide ones; no
  cars, lane lines, crossings or car parks. The lane round a city and the roads out of it are paved to match.

### L-08 Shore kinds follow the coast's climate
- **Status:** done in code (claude, 2026-12-08), in-game check owed.
- **Asked by:** the maintainer, 2026-12-08: "fill in the missing shore types".
- **Cause:** coast tiles keep Minecraft's own beach (`keepNaturalBiomes`), whose kind comes from Minecraft's temperature
  noise, which doesn't know a region's climate: snowy beaches stood on Kanto's warm south coast, sand on cold ones. The
  map had no shore kinds of its own, so the audit counted snowy beach, stony shore and gravel beach as missing.
- **Fix:** `StateBiomes.climateShore`: where Minecraft lays a beach, its kind follows the coast's climate (the same
  smooth sample as the sea beside it, `coastClimate`): snowy beach on a snowy coast, Terralith's gravel beach on a cool
  one, sand elsewhere. Minecraft's stony shores on steep coasts stay.
- **Checked (test boxes, seed 2845565809, against 1208b):** the south coast at (-500, 1900): 101 snowy-beach chunks
  became sand; under Mt. Silver (-2200, 500): sand became snowy beach (58), gravel beach (11) and stony shore (17) kept;
  Johto's north coast (-3200, -2150), mapped as forest, went from snowy to sand.
### T-01 Service buildings face the town centre
- **Status:** done in code, to check in game (K-11 step 1): a swapped-in building turns its exterior door to the town centre
- **Size:** S
- **Where:** building swaps in `mixin/ChunkGeneratorMixin`
- **Problem:** Pallet's Pokémon Center and Mart face away from the centre (Ash's house faces it correctly).
- **Suggested check:** a facing audit confirms every Center, Mart and gym door faces the town centre or its street.

### T-02 Story-building yards count as footprint
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). What a swapped-in building must not overlap is checked with room to turn either way, two blocks clear
- **Size:** S
- **Where:** `mixin/ChunkGeneratorMixin` (overlap removal)
- **Problem:** 08.51.08: a house overlaps the outer fence of Ash's house.
- **Suggested check:** an overlap audit (boxes including fences and yards) passes for every story building.

### T-03 City gyms take a whole plot
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Nothing is built on a gym's plot (Celadon, Rustboro and Veilstone had a building on theirs)
- **Size:** S
- **Where:** `gen/Cities` (gym plot), city metadata from `tools/package_cities.py`
- **Problem:** 10.20.18 (or the next shot): Veilstone's gym cuts through another building.
- **Suggested check:** the overlap audit passes for city plots too.

### T-04 Every town has its Center and Mart
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world). Every Kanto, Johto, Hoenn and Sinnoh town's map flags match the table in [BUILDINGS.md](BUILDINGS.md), each with one gym where the games have one; a town built with no Center, two, or the wrong Marts is now logged (`TownAssembly.checkBasics`)
- **Size:** M
- **Where:** `mixin/ChunkGeneratorMixin`, village caps in `tools/convert_atlas.py`, `command/StructureCheck`
- **Problem:** some Johto towns are too small and some lacked a Center. Exactly one gym where the games have one.
  (No minimum of 10 buildings any more: maintainer, 2026-12-09.)
- **Suggested check:** a town-completeness audit (from generated structures, not the plan) passes for every town.

### T-05 New Bark smallest in Johto, Cherrygrove just above it
- **Status:** done for New Bark (`SMALL_VILLAGE`: BCA's small village, no big centre piece; verified 2026-12-02 on the fixed seed and a random seed). Cherrygrove was done earlier
- **Size:** S
- **Where:** `VILLAGE_STYLE` and building caps in `tools/convert_atlas.py`
- **Problem:** New Bark (09.42.40) "should not have the huge structure in the middle. It should be the smallest
  one in that region." Cherrygrove "should be just a bit bigger than new bark town" (capped just above New Bark,
  done 2026-12-01). No other size ordering was asked for.
- **Suggested check:** New Bark has the fewest buildings in Johto and no large structure in its middle.

### T-06 Grow Ecruteak
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Ten more houses of its cherry village on the free ground between the others (`infill_cherry_*`, `gen/TownAssembly.infillSpot`)
- **Size:** S
- **Where:** `tools/convert_atlas.py`
- **Problem:** Ecruteak is "Still too small though. None of the towns should be that small." (Both towers are correct.)
- **Suggested check:** Ecruteak has a larger village that the towers don't dwarf.

### T-07 Fill Eterna with small city buildings
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Low-rise kit buildings in place of its cottages: 4 on village lots, up to 8 on the ground that frees
- **Size:** M
- **Where:** `TOWN_BUILDINGS` in `tools/convert_atlas.py`, kit structures under `data/cobbleregions/worldgen`
- **Problem:** Eterna is too small. Fill it with Cobble Regions' low-rise city kit buildings so it reads as a
  small city around the Team Galactic building. Keep its gym, Center and Mart.
- **Suggested check:** Eterna generates with kit buildings and passes the completeness audit.

### T-08 Sunyshore built from matching city pieces
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Its cottages go; 4 kit buildings on village lots, up to 3 on the ground that frees
- **Size:** M
- **Where:** `TOWN_BUILDINGS`, `TOWN_MAX_BUILDINGS` in `tools/convert_atlas.py`
- **Problem:** 10.13.17: clashing styles. 3 ordinary BCA cottages remain. Everything should match the walkways,
  Center, Mart and gym; the full fix is a small kit-built town like Eterna.
- **Suggested check:** no village cottage remains in Sunyshore.

### T-09 Big-city streets and car parks all connect
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). Streets run through every crossing and join up; there are no car parks left (T-26)
- **Size:** M
- **Where:** `prototypes/skyscrapers/build_cities_dense.py`, `gen/Cities`
- **Problem:** in the big cities, some streets and car parks are isolated. They may dead-end but must join the
  network.
- **Suggested check:** a flood-fill check from the main roads reaches every street and car park, for every city.

### T-10 Harbours open to the sea
- **Status:** done in code (claude, 2026-12-07), in-game check owed. Causes were in the ground shaping, not the
  band: the ring kept natural land in front of Goldenrod's mouth (a 2-wide stone ridge the lane then ran on), a
  1-wide land wall stood along every build's east and south edges (`<= max + 1`, Lilycove, Slateport), and each basin
  was land dug out to a flat sand floor at sea level - 6 (the "big tile"). Now `TownShape.seaSide` shapes a coastal
  build's harbour as seabed (5-9 deep, rolling, the biome's own floor) and cuts a channel through the ring in front
  of its mouth (`Cities.Plan.harbourDistance`); the lane stops at the water. Offline (seed 5631482889): no land across
  any of the three mouths, basin floors natural (dirt, sand, clay, gravel). Check Goldenrod -4560,400, Slateport
  -3920,5835, Lilycove -2480,4240: open water out of each basin, no square floor under it.
- **Size:** S
- **Where:** `world/TownShape.seaSide`, `gen/Cities` (harbour, placeCity 2b)
- **Problem:** 09.39.08: Goldenrod's outer band still cuts across part of the harbour. Check Slateport and
  Lilycove too. 2026-12-07: port cities must work as ports: no land blocking them in, no big tile under the
  water of their port.
- **Suggested check:** the outer band stops at every harbour and the basin is open to the sea.

### T-11 Pastoria in the marsh biome
- **Status:** done (`TOWN_BIOME`: Pastoria keeps the swamp biome; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `BIOME_FIXES` in `tools/convert_atlas.py`
- **Problem:** Pastoria sits in a different biome from the Great Marsh around it.
- **Suggested check:** the marsh biome covers the town with buildable ground.

### T-12 City footprints fit their city builds
- **Status:** in review (claude agent, 2026-12-05). Approved by the maintainer 2026-12-05 ("Go ahead, step 1 and the converter fixes first"); the city builds themselves stay as they are.
  Applied 2026-12-05: 12 build cities grew (Celadon, Saffron, Jubilife, Hearthome, Veilstone, Nimbasa, Opelucid 6x6;
  Mauville 5x5; Goldenrod and Lilycove 6x4 and Slateport 3x4 with the harbour side cut back; Rustboro 5x3); Castelia
  stays at 16 tiles, cut back on both axes for its harbour. Veilstone's `TOWN_GROWTH` dropped (Galactic HQ is on the build's plot).
  The 2-tile road rule is now on at the normal scale too (9 one-tile nudges there). validateRegions passes on both
  atlases; all 17 ports keep pier and open water (Vermilion at the test scale gains its pier). Open: Castelia's build
  harbour faces north once turned (atlas sea side S). Fixed 2026-12-05: Hoenn Routes 111-113 no longer meet inside
  the Mt. Chimney crater (see M-02)
- **Size:** M
- **Where:** `town_size`, `plan_towns`, `build_places` (lakes) in `tools/convert_atlas.py`; `regions/atlas*` regenerated
- **Problem:** "cities should not be the size shown on the in game maps ... Cities should be significantly larger than
  places not labeled as cities". Step 1: a place with a city build gets a square footprint sized from the build and its
  band, `ceil((max(size x, size z) + 2 * band) / 80)` tiles, read from `data/cobbleregions/cities/<city>.json`. Village
  cities and towns keep their size for now. Converter fixes: an elevated lake wholly under towns no longer crashes the
  converter; a footprint over a map lake is a warning (and a town is nudged off a lake); a city with a build keeps its whole
  square on the coast (sea under it becomes low land) except where its port needs the harbour water.
- **Suggested check:** validateRegions passes on both atlases; every port keeps its pier and open water; renders in
  `Pictures/Cobble Regions/views/city-size/*-applied.png`.

---

## 1.4 Points of interest

### P-01 Spear Pillar on Coronet's summit
- **Status:** **Sorted 2026-12-06:** summit cap in, checked again 2026-12-06 (the cap covers the whole 5x5 plateau at pad + 6; no change needed); in-game check on two random seeds owed (the random-seed hump west of the pad). Earlier: in progress. `SUMMIT_SITES` in the converter puts Spear Pillar on the highest broad ground near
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
- **Status:** **Sorted 2026-12-06:** fixed in code; in-game check owed with P-01. Earlier: in progress. 'Mt. Coronet / Spear Pillar path' (SUMMIT_SITES) runs from Spear Pillar's flat top south to
  beside Hearthome. 2026-12-02, fixed and random seed: both mouths open, no stretch steeper than 0.3 near either mouth,
  the steepest 20-block stretch 0.52 / 0.42 (mid-route, where it follows dips in the ground above). Open: on the random
  seed the flat top sits at the foot of a much higher peak (see P-01), so the route runs under that peak.
- **Size:** M (after P-01 and C-01)
- **Where:** `tools/convert_atlas.py` (caves), cave routes in `world/Places`
- **Problem:** a cave route through Coronet should rise to an exit at the summit beside the pillar.
- **Suggested check:** a player can walk from a Coronet route to Spear Pillar through the cave.

### P-03 Sinnoh League sequence
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world). Route 223 lands on a wider shore with a Center (the map's `center` on a route gives it one however short), Victory Road runs from there through the hill to the cliff top, and the League stands there with its front south (`FACES`)
- **Size:** M
- **Where:** League setup in `tools/convert_atlas.py`, `gen/RouteCenters`, cave routes
- **Problem:** Route 223 from Sunyshore is right. Where it lands there should be a Pokémon Center, then the
  Victory Road cave route, exiting at the League, whose front faces south.
- **Suggested check:** the sequence generates in order and the League is grounded and faces south.

### P-04 Sprout Tower north of Violet
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world). `cobbleregions:sprout_tower` places COBBLEVERSE's Bell Tower with its gold, altar, loot and command block swapped out and its red walls in wood, due north of Violet at the end of a short path, door to the town
- **Size:** M
- **Where:** `tools/convert_atlas.py` (landmark "Sprout Tower"), a placement-time block processor
- **Problem:** the planned stand-in wasn't found or recognised. Reuse COBBLEVERSE's Bell Tower
  (`cobbleverse:bell_tower`) with the gold swapped out at placement time. Never copy or edit the COBBLEVERSE file.
  Keep any Ho-Oh spawner, NPC or loot out; map-placed only.
- **Suggested check:** the tower stands on Violet's north side, grounded, joined to the streets, with no gold.

### P-05 Valley Windworks due east of Floaroma
- **Status:** done (near-town landmarks keep to the hinted direction and prefer the town's surrounding biome; Windworks due east of Floaroma; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** `tools/convert_atlas.py` (`cobbleverse:wind_plant`), `BIOME_FIXES`
- **Problem:** it generated off the line east of Floaroma and in a different biome.
- **Suggested check:** it stands due east of Floaroma on Route 205, inside Floaroma's flower biome.

### P-06 Dynamax tree grounded without snow
- **Status:** done (pad sink 1 instead of 15; `cobbleregions:dyna_tree` swaps the template's built-in snow for cherry leaves at placement; verified 2026-12-02 on the fixed seed and a random seed)
- **Size:** S
- **Where:** "Ramanas Park (2)" in `tools/convert_atlas.py` (pad, depth 15), surface painting
- **Problem:** 10.09.34, about -7868,12877: `cobbleverse:dyna_tree` stands in a square sunken pit with snow on
  top. The tree and its place are fine.
- **Suggested check:** it stands on blended ground with no pit and no snow.

### P-07 Mt. Chimney cable car that helps
- **Status:** fixed in code (claude, 2026-12-09), in-game check owed (new world). The base station stands at Lavaridge's edge, level with its streets; the summit station is at the spot within 150 blocks of the crater that climbs the most along a straight line from there. The car in each station teleports to the other (pressure plate and command block); on a server that needs `enable-command-block=true`.
- **Size:** M (with M-02)
- **Where:** `gen/SetPieces`, `gen/LeagueLink` (teleport pattern)
- **Problem:** 10.31.14: base -4254,64,4307 and summit -4254,117,4247 are only 60 blocks apart, far below the
  rim (ground up to Y 189). The base should be low near Lavaridge, the top near the crater rim, with a teleport
  button between them.
- **Suggested check:** the user approves it in the M-02 render, and the teleport works both ways.

### P-08 Ilex Forest and an open Route 34
- **Status:** done in the Johto map (claude, 2026-12-06): Ilex stays dark forest; the forest strip north of it is
  plains, so Route 34 runs open (dark forest 10% to 8% of the Ilex crop). In-game check owed.
- **Size:** S
- **Where:** `BIOME_FIXES` and the Ilex Forest area in `tools/convert_atlas.py`
- **Problem:** west of Azalea should be heavy forest with Route 34 running through it; north of it, around the
  Day Care south of Goldenrod, open lowland.
- **Suggested check:** the biome map shows dense forest round the route and open plains north of it.

### P-09 No tiny out-of-climate biomes
- **Status:** done in the converter (claude, 2026-12-06): the cause was the altitude rule, which swapped a high cold
  biome on low ground for the most common neighbour, often a warm one. Cold high biomes now become the nearest cold
  lowland biome (`COLD_HIGH`, `tools/atlas/biomes.py`). In-game check owed (Sinnoh's north).
- **Size:** S
- **Where:** biome placement and `SMOOTHING` in `tools/convert_atlas.py`
- **Problem:** 10.06.14: small patches of dappled forest and plains in Sinnoh's frozen north.
- **Suggested check:** the converter reports no biome patch below a minimum size or outside its climate band.

### P-10 Cinnabar hot spring with sulfur
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world). The magma spring came from an add-on mod the pack no longer has (K-16); Cinnabar has our own, two terraces of VanillaBackport's sulfur (`cinnabar_sulfur_spring`)
- **Size:** S
- **Problem:** Cinnabar's hot spring uses magma and campfires. Maintainer: "should use sulfer, not magma and campfires".
- **Suggested check:** the spring is built from sulfur blocks (from the pack) with no magma or campfires.

### P-11 Large named caves: pillars and spawns
- **Status:** done in code (claude, 2026-12-07), in-game check owed: Mt. Silver's cavern (-2287,-247).
  Spawns: every species' whole evolution line, and at least 5 lines in each cave's common bucket (~90% of
  encounters), chosen 2026-12-07; rules in [cave-biomes.md](proposals/cave-biomes.md). Pillars (maintainer OK on
  renders, "twice as many"): in natural caverns of 20+ tiles, a 30-block grid's sites (60%), radius 4-8, flaring at
  floor and roof, clear of walls, routes, structure, trails and grottos (`Caves.pillarAt`, `ShapeFunctions.Bias`).
  Each cave route into a natural cavern now runs on to its middle itself (`CaveTrails.buildTrails`,
  `Tunnel.extendAlong`); the 5-wide trail that took over at the cavern's edge made a jarring join. The two grotto side
  trails from the middle stay trails. The route-ground imprint is fixed by K-11 step 2.
- **Size:** M
- **Problem:** the big cave is too bland and its spawn pool too limited. Maintainer: maybe large pillars in all caves
  like this one. 2026-12-07: large named caves get pillars and more interesting spawns, and no named cave biome's spawns
  may be bland: each is the games' spawns for that cave, plus their full evolution lines, plus some fitting Pokémon.
- **Suggested check:** renders of the cave with pillars; its spawn table matches the games' late-game list.

### P-12 Lake of Rage biome
- **Status:** done in code (claude, 2026-12-07), in-game check owed: F3 on Lake of Rage's water (-3452,-1653) shows
  `cobbleregions:lake/lake_of_rage`. Named lakes get their own biome in their water and 4 blocks over it
  (`StateBiomes.ownLakeBiome`, `lake_biomes.json`, `tools/gen_lake_biomes.py`). Spawns on, in and under the water and
  on a rod: Magikarp 70% of common (with Goldeen, Psyduck, Poliwag, Wooper), Gyarados 60% of uncommon at 40-55 (with
  Seaking, Golduck, Poliwhirl, Quagsire), rare Marill, Azumarill, Poliwrath, Politoed.
- **Size:** S
- **Problem:** the lake needs its own biome. 2026-12-07: Magikarp the common spawn and Gyarados the uncommon one, the
  two taking up most of their spawn pools; the rest filled with reasonable lake spawns.
- **Suggested check:** F3 shows the biome on the lake; its spawn file lists those species and levels.

### P-13 Olivine Lighthouse's first floor
- **Status:** fixed in code (claude, 2026-12-10), in-game check owed (new world). The tower's ladder starts at the ground floor, and the lantern room opens onto its gallery
- **Size:** S
- **Problem:** the first floor is empty while the floors above have ladders, so there is no way up.
- **Suggested check:** a player can climb from the ground floor to the top.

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
  this list:
  - **Kanto:** Mt. Moon, Rock Tunnel, Diglett's Cave, Seafoam Islands, Victory Road, Cerulean Cave, Power Plant area.
  - **Johto:** Union Cave, Ruins of Alph chambers, Slowpoke Well, Dark Cave, Ice Path, Mt. Mortar, Whirl Islands,
    Mt. Silver cave, Victory Road (Johto side).
  - **Hoenn:** Rusturf Tunnel, Granite Cave, Meteor Falls, Fiery Path, Shoal Cave, Cave of Origin, Seafloor Cavern,
    Victory Road, Sky Pillar.
  - **Sinnoh:** Oreburgh Gate, Oreburgh Mine, Ravaged Path, Wayward Cave, Mt. Coronet (with its routes through), Iron
    Island, Lost Tower, Victory Road, Stark Mountain, Turnback Cave.
- **Suggested check:** each cave on the list is ticked or has its own task.

### G-06 Elevation tuning
- **Status:** todo
- **Size:** M
- **Where:** `ELEVATION_FIXES` in `tools/convert_atlas.py`
- **Problem:** mountain ranges where the games have them, at the right relative heights (Coronet and Silver the
  tallest; Kanto's lowlands gentle); lowlands lower than mountains everywhere.
- **Suggested check:** the owner approves oblique renders of each range.

### G-07 Biome tuning with the owner's feedback
- **Status:** maps for Kanto–Johto, Hoenn and Sinnoh redrawn and applied (claude, 2026-12-08, the owner's OK); in-game look owed. Unova unchanged.
- **2026-12-08 round:** the owner's rules (small biomes uncommon; the games are ground truth, height included; every
  biome somewhere, placed where Minecraft would; under-sized game biomes like Hoenn's desert expanded). Proposals,
  open questions and renders: [docs/proposals/biomes-2026-12](proposals/biomes-2026-12/README.md); all 89 usable land
  biomes are now on the map. Applied to `maps[].biomeFixes` / `elevationFixes`; atlas and atlas-test regenerated.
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

### G-09 Cycling Road over the sea (HeartGold/SoulSilver)
- **Status:** done (claude agent, 2026-12-05); world check still to do (both test servers were busy)
- **Size:** S
- **Where:** `regions/source/region-plans.json` (Kanto `grid`, `elevation.bedY`, `elevation.waterY`), `tools/convert_atlas.py`
- **Problem:** the maintainer chose HeartGold/SoulSilver for Kanto's Cycling Road on 2026-12-05: a raised road over the
  sea from Route 16 to Route 18, not the FireRed/LeafGreen road on land ([research K1](research/region-map-comparison.md)).
  The converter's `ATLAS_COAST_FIXES` 'Route 17 coast' entry filled the sea under the road with land.
- **Done:** the land fill is gone. Kanto's map has open sea west of the road too (20 cells baked into `grid`, seabed
  49-54 in `bedY`, `waterY` 62), between it and the Pallet/Route 1 peninsula, from a new beach at the bay's north shore
  (where Route 16 comes down) to Route 18's beach. `16–18 / Cycling Road` stays one `bridge` route: over open sea the
  mod already holds a bridge route on a deck (stone, piers every 8 blocks, rails and lanterns), with no length limit;
  on land it is an ordinary road. The converter's land-gap check (`min_gap`) now measures every coast tile instead of
  every third: the sample changed with the Kanto edit and moved Hoenn 80 blocks south (origin now `-6080, 2720`; the
  exact check gives the same place). Both atlases regenerated and pass `validateRegions`; renders beside the HGSS map in
  `views/cycling-road/`.
- **Vermilion bay (research K2, 2026-12-06):** applied. After the Kanto coast redraw (K-10) the bay south of Vermilion
  reached only row 33; 102 Kanto cells are now baked as sea (`grid` W/O, `bedY` 54/50, `waterY` 62) so the bay runs from
  Vermilion's harbour south to Fuchsia's north shore and west to the water beside the Cycling Road, bounded east by
  Route 12–15. Kept: Route 11 with two rows of shore south of it, Route 12–15 on land except its Silence Bridge stretch
  (3 tiles over open water again, as before the redraw), Route 18 on its beach, Vermilion's harbour (now opens on
  the bay), Fuchsia's footprint, and a 3-tile strip of land from Fuchsia's north shore up to the Safari Zone landmark. Maintainer (2026-12-06): keep the land strip.
  The S.S. Anne moved to tile [34, 85] in the bay. validateRegions passes on both atlases.
- **Left:** a fresh test world: a block cut of the deck over the sea; **in game** the bay from Vermilion (about 280,40)
  south to Fuchsia's north shore (about 120,720), the S.S. Anne (about 400,400), Silence Bridge (about 1040,160 to
  1040,320) and the Safari Zone strip (about 160,560).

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
  shipped; Terralith credit), LUMYVERSE is fine with it (2026-12-10), listing text and screenshots.
- **Suggested check:** all done.

---

## Housekeeping

### K-11 Refactor for longevity (2026-12-06)
- **Status:** steps 0 to 6 done in code (claude, 2026-12-06); in-game check owed for steps 3 and 4 (W-02 with
  them). One Opus agent, one step at a time; no other code agents in the areas a step touches.
- **Plan:** [proposals/refactor-plan-2026-12-06.md](proposals/refactor-plan-2026-12-06.md), from the
  [code audit](proposals/code-audit-2026-12-06.md). Steps:
  - 0: baseline commit and before/after check;
  - 1: towns and buildings (ground before layout, beards, one Center placer, `PieceKinds`, ground scan; closes H-01
    and T-01);
  - 2: routes, roads and caves (one owner for route shape, no forks, route ends, small cave mouths);
  - 3: terrain repair passes and the chunk rule;
  - 4: remaining clean-up (helpers, dead code, switches);
  - 5: file splits (K-02 to K-05);
  - 6: region facts into the maps (K-10).
- **Step 3 done in code (2026-12-06):** a feature (tree, lake, geode...) may no longer write leaves, logs or plants
  into a road's headroom, nor holes into the rock roof over our caves, from whichever chunk it starts in
  (`gen/FeatureGuard`); roads are cleared in their own chunk only. Cavern roofs get the same rock shell as cave
  routes; `gen/HoleCover` is gone. Lake water goes in at the aquifer stage (`RoadAquiferMixin`); the lake clean-up is
  gone (`GuardianLakeMixin` keeps only the guardians' shores and frozen tops). Vanilla's first guess of the surface is
  shaped like the final terrain, so cuts get the biome's ground: 8925 columns still needed `resurface` against 20525
  before, in three test areas (Mahogany, Viridian, Celestic), so `resurface` stays for the rest.
- **Step 4 done in code (2026-12-06):** suburbs deleted (homes, shops, fields and the `suburbs` switch; the lane and
  gatehouses stay); old switches gone (`padBlend`, `caveShape`, `caveBias`, `naturalCaves`, `routeChambers` with the
  route-chamber code, `oceanStats`, `skyStats`) and unused members; one `util/Noise`,
  `CobbleRegionsState.boxInLake` and `noTreeZone`, `world/Reach`. Not done: biome names to tags (audit T1 row 9),
  which would change ground in Terralith biomes without a check of their tags; left for step 5's file splits.
- The 2026-12-06 playtest items (P1-P12) are folded into steps 1, 2 and 6.
- **Step 0 done (2026-12-06):** baseline committed (42ef37d); `python tools/snapshot.py` records and compares a
  snapshot ([testing guide](guides/testing.md#before-and-after-snapshot)).
- **Step 1 done in code (claude, 2026-12-06), to check in game:** [design](proposals/k11-step1-towns-design.md).
  Each town has a fixed plate before layout; swapped-in buildings and ground landmarks get vanilla's beard and face
  the town by their door; the ground-repair passes and `TownGround` are gone. One Center placer (`gen/Centers`):
  towns without a Center and route pads get the installed Center for the biome as a structure with a beard;
  `RouteCenters` is gone and a route gets no Center unless a site needs 4 blocks or less of relief. Piece name lists
  are in `world/PieceKinds`; shared `world/Ground` and the `natural_ground` tag. City Center plots are unchanged.
- **Step 2 done in code (claude, 2026-12-06), to check in game:**
  [design](proposals/k11-step2-routes-design.md). The converter no longer meanders roads (the mod's `wobble` is the
  one curve) and adds no entrance roads to cave mouths. Cave mouths get a 12-block apron. A mouth within 96 blocks of
  a town or landmark pad takes that place's height, graded. Sea route ends with no place near run to the nearest
  shore. Routes end at a landmark pad's rim. `offRoads` stays as a logged guard. Roads leave no strip on cavern
  floors. P1 and P10 fixed later (1f12ae6, 552f695); P2 was gone with step 2.
- **Step 5 done (claude, 2026-12-06):** moves only; the snapshot and both converter scales are identical to before.
  `Places` (782 lines) and `CobbleRegionsState` (631) are split into subject helpers, and the place types are
  top-level classes. `ChunkGeneratorMixin` is thin hooks: the work is in `gen/TownAssembly`. `convert_atlas.py`
  became the `tools/atlas/` package, with its long functions split by section. No file is over ~1,000 lines. Still
  long: `Columns.column` (~490 lines) and `RoadProfile.profile` (~350). Their 40-50 shared locals need a per-call
  state object, which is not a move. Seven methods are 151-176 lines.
- **Step 6 done (claude, 2026-12-06):** K-10's tables are in the maps (see K-10). Pallet's Oak, Kanto's Rocket NPCs
  the Mt. Chimney crater lake (`crater`) and the Mt. Moon henge (`caveSystems[].ruin`) are map fields the mod
  reads; the region list and `WORLD_MAP` are the maps' `world` section. Lavender's town tiles are pale garden, and
  `gen/TownWood` turns every leaf and log in its columns into pale oak (P6; planks stay). Converter output is
  byte-identical except those new keys and Lavender's tiles.
- **Size:** L (each step S to L)

### K-12 Code audit, 2026-12-08
- **Status:** done (claude, 2026-12-08). Last item: one top-ground scan, `Ground.scanDown`, with named skip presets
  (`Ground.Skip`: AIR, WATER_AND_PLANTS, ROAD_DRESSING, STANDING, HOLLOW, NOT_SOLID, NOT_TERRAIN), used by
  `Ground.topBlock`, `RoadDecorator.ground`, `PortDecorator.groundTop`/`landFoot`, `TownGround` and `Grounding`.
  Checked against the old code over 20,000 random columns per caller (`GroundScanTest`, `GroundScanCallersTest`,
  `GroundingScanTest`). Kept apart on purpose: scans that count, scan upward or write as they go.
- **Done (second pass, 2026-12-08):** `Columns.column` runs as named steps on a per-column `Scan` (gather,
  settleRoads, keepWaterOutOfCities, shapeGround, holdBridgeEnds, coverCaverns, mound, apron, halls, trails,
  summitCap, shells, pools); `RoadProfile.profile` as steps on a per-road `Plan`. Files over 900 lines split: `Cities`
  into `CityPlanner` (planning) and `CityBuild` (tiles, harbour, placement); `SeaRoutes` into `SeaRoutePlanner`
  (route geometry, landing audit); `StructureCheck` into `RoadCheck` and `CheckMaps`; `SetPieces` into `CableCar`,
  `SolarWalkway` and `GlitterLighthouse`. Outside callers keep the old names (thin delegates). Checked:
  `tools/snapshot.py --no-preview` identical (89 files); old and new `Columns`/`RoadProfile` compared on all four
  regions over a synthetic terrain: 89 road profiles and about 5.4M columns (with and without surfaceOnly) identical.
- **Done:** the crater lake test uses `Lake.crater`, not the name; one smoothstep (`Noise.smoothstep`); the solid,
  plant and vegetation checks are in `world/Ground` (`solid`, `clutter`, `vegetation`, `topBlock`);
  `SurfacePaintMixin` is a thin hook into `gen/SurfacePaint` (ground and water), `gen/RoadPaint` and `gen/CavePaint`.
  Code moved unchanged.
- **Left:**
  - `Columns.column` (515 lines): one pass for roads, bridges, towns, water, caves and shells. Split it into steps,
    checked by comparing many sample columns before and after.
  - `RoadProfile.profile` (362 lines), the same.
  - Done 2026-12-08 (claude): `RoadCarverMixin` is `CarverGuardMixin`; `RoadClearanceMixin` is `FeatureStartMixin`, a
    thin hook whose rules are `FeatureGuard.denyStart`, beside the write rules. Code moved unchanged.
  - Files over 900 lines: `Cities`, `SeaRoutes`, `StructureCheck`, `SetPieces` (one class per set piece).
  - The four top-ground scans (`RoadDecorator.ground`, `PortDecorator.groundTop`, `Ground.topBlock`, `TownGround`)
    skip different blocks on purpose; merge only with a check that nothing moves.

### K-01 Fix stale doc paths after the docs move
- **Status:** done (claude, 2026-12-08): the converter and atlas scripts point at `docs/research/`; SetPieces' comment
  with the K-12 split.
- **Size:** S
- **Where:** `gen/SetPieces.java:31` and `mixin/ChunkGeneratorMixin.java:376` (mention `docs/poi-audit-2026-11.md`);
  `tools/convert_atlas.py` (mentions `docs/{scale,city-styles-proposal,ruins-and-landmarks-proposal,
  poi-audit-2026-11,ports-and-coastal-towns,biome-audit,biome-smoothing}.md`). The prototypes,
  `tools/package_cities.py` and `tools/render_biome_audit.py` are already updated.
- **Problem:** those docs moved to `docs/research/` with the same file names.
- **Suggested check:** `grep -rn "docs/" src tools` only finds paths that exist.

### K-02 Split Places.java
- **Status:** done (K-11 step 5, 2026-12-06)
- **Size:** L (plan the split first: towns, roads, caves and caverns, lakes and rivers, pads)
- **Where:** `world/Places.java` (2967 lines)
- **Problem:** one file holds every kind of place; hard to navigate and to work on in parallel.
- **Suggested check:** split into smaller classes with no behaviour change (same map renders and audit results on a
  fixed seed).

### K-03 Split CobbleRegionsState.java
- **Status:** done (K-11 step 5, 2026-12-06)
- **Size:** M
- **Where:** `world/CobbleRegionsState.java` (1087 lines)
- **Suggested check:** split with no behaviour change, as K-02.

### K-04 Split ChunkGeneratorMixin.java
- **Status:** done (K-11 step 5, 2026-12-06)
- **Size:** M
- **Where:** `mixin/ChunkGeneratorMixin.java` (821 lines): move the town and landmark logic into `gen/`, keep the
  mixin a thin hook.
- **Suggested check:** split with no behaviour change, as K-02.

### K-05 Split convert_atlas.py
- **Status:** done (K-11 step 5, 2026-12-06)
- **Size:** L (plan first: tables, biome passes, places, writers)
- **Where:** `tools/convert_atlas.py` (3896 lines)
- **Suggested check:** a package of modules; converting the atlas gives byte-identical output.

### K-06 Unit tests
- **Status:** done (claude, 2026-12-08): 39 JUnit 5 tests in `src/test` (`ConfigParsingTest`, `MatrixParsingTest`,
  `StructureRulesTest`, `RouteGeometryTest`, `LandmassSamplingTest`, which parses both shipped atlases and pins the
  normal atlas sizes from validateRegions). `./gradlew test` runs them, and so do `build` and CI.
- **Found while writing them (not fixed):** a compact matrix row with `&` (a structure code) fails with an
  ArrayIndexOutOfBoundsException instead of a clear message; structure codes only work in the whitespace form.
- **Size:** M
- **Where:** `src/test` (only holds the `ValidateRegions` tool today)
- **Problem:** add JUnit tests for the pure parts: config parsing, matrix parsing, structure rules matching,
  route geometry, landmass sampling.
- **Suggested check:** `./gradlew test` runs real tests and CI runs them.
- **Note:** can build on `tools/snapshot.py` (K-11 step 0): its validateRegions output and converter hashes are
  ready-made expected values.

### K-07 Archive the agent notes
- **Status:** done (claude, 2026-12-08): the notes moved out of the repo (the maintainer keeps them beside it, in
  `tidemark-notes-archive/`); the links to them in README, ROADMAP, TASKS and the proposals are gone.
- **Size:** S
- **Where:** `docs/agent-notes/`
- **Problem:** session handoffs with local paths; their content now lives in this file.
- **Suggested check:** the folder is gone from the published repo.

### R-11 Route 42's profile recurses on the test atlas
- **Status:** done (claude, 2026-12-08). Cause: a cavern's floor reads the roads over its centre (`roadsOver`), but a
  road whose cave route ends in that cavern takes its height from the floor, so each read the other. The new test
  found a second case on the test atlas, Sinnoh's Route 206 over Wayward Cave. Fix: `Caves.restingOn(cavern)` lists the
  roads whose height rests on the cavern (worked out once from the map's links) and `cavernFloor` leaves them out: the
  floor settles first, they follow. Checked: `RoadProfileAtlasTest` profiles every road and cavern of both atlases;
  the normal atlas is unchanged (all profiles, floors and ~528k columns compared before and after).
- **Where:** `RoadProfile` and `Caves.endFloor` / `cavernFloor` / `roadsOver`
- **Problem:** on `regions/atlas-test` kanto_johto, profiling Route 42 never ends (StackOverflowError): profile →
  rawNode → Caves.endFloor → cavernFloor (Mt. Mortar) → roadsOver → profile of Route 42 again. The normal atlas
  doesn't hit it, but any map where a road passes over the cavern its own cave route ends in can.
- **Suggested check:** a unit test that profiles every road on both atlases.

### K-13 Cobble Regions as a world type
- **Status:** done in code (claude, 2026-12-08), in-game check owed: in the client's Create World screen, World Type
  should offer "Cobble Regions"; a world of that type gets the map, a Default world stays plain.
- **Asked by:** the maintainer, 2026-12-08: "a world generation type that can be selected when making the world,
  rather than always on if installed".
- **How:** the world preset `cobbleregions:cobble_regions` (in `#minecraft:normal`, so it is listed) gives the overworld
  `world/RegionsChunkGenerator`: vanilla's noise generator under its own type `cobbleregions:regions` (made extendable
  by `cobbleregions.accesswidener`), which marks the world in level.dat. `CobbleRegions.setup` builds the state only for
  that generator, or for a world that already has its `cobbleregions/` folder (worlds made before this). Terralith's
  datapack ships its own `dimension/overworld.json`, which wins over a world type's overworld when Minecraft bakes
  them, so `WorldDimensionsMixin` puts its biomes and noise settings back on our generator type. Servers:
  `level-type=cobbleregions\:cobble_regions`.
- **Checked (test server, seed 2845565809):** a Cobble Regions world saved `cobbleregions:regions` with Terralith's
  biomes and got the map, kept both after a restart; a `minecraft:normal` world logged "Not a Cobble Regions world"
  and wrote no `cobbleregions/` folder.
- **Datapacks (done 2026-12-08, claude):** Terralith and COBBLEVERSE's region packs are switched on only for a Cobble
  Regions world. Server: `ServerMainMixin` reads `level-type` before the packs are set up, and `PackOrderMixin` acts only
  for a new world of our type. Client: `CreateWorldScreenMixin` adds the packs when World Type becomes Cobble Regions
  and removes only those when it changes away (through vanilla's data pack reload). Packs unticked by hand stay off;
  existing worlds keep theirs. Logic tested in `NewWorldPacksTest`. In-game checks owed: Create World on Default (no
  packs, plain world); switch to Cobble Regions (short reload, packs selected, Terralith last); switch back (packs off).
  Server checked (test server, 2026-12-08): a new Cobble Regions world logged the switch and has the packs with
  Terralith last; a new Default world logged "Not a Cobble Regions world" and our code switched nothing on. It still
  has the packs, because COBBLEVERSE's own Global Packs config (`config/global_packs.toml`, `datapacks/extra/` as
  optional packs) turns them on for every world, with or without Cobble Regions.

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

### K-14 Smoothing respects biome fixes
- **Status:** deferred until after the beta (maintainer, 2026-12-08). Built and parked on branch
  `worktree-agent-ad40f3c512fe6478a` (commit 4b95e41): fix tiles are no longer consolidated or merged away, small
  fix-placed biomes regrow only inside their fixes, and removed biomes don't regrow in the fix that removed them. It
  changes 335 tiles of the approved 2026-12-08 maps (Desert Resort shrinks and loses the lush edge by Nimbasa;
  Bellchime keeps its autumn woods; snow belts tidier) and lets only 2 of 31 `late` flags go. Today's maps work with
  their `late` flags, so they stay. If taken up: restore the Desert Resort and lush patch, render every changed spot
  for the maintainer, then regenerate.
- **Where:** `tools/atlas/biomes.py` (smoothing, patch merge and regrowth)
- **Problem:** found by all three biome-proposal agents (2026-12-08): smoothing regrows any biome with 8–15 tiles to
  16 at the nearest free tiles (moonlight valley spilled onto the Snowpoint plateau) and folds small fixes into their
  neighbours, so the proposals mark many fixes `late`. Cause-level fix: regrowth stays inside the fix's own area, and
  a fix's tiles are not merged away.
- **Suggested check:** the 2026-12-08 fixes give the same map with fewer `late` flags.

### K-10 Move region facts into the region maps
- **Status:** done 2026-12-06 (K-11 step 6) as per-region data: towns (`towns[]` fields), `RUINS` (`maps[].sites`),
  the region list and `WORLD_MAP` (`world`), and the corrections (`biomeFixes`, `coastFixes`, `elevationFixes`,
  `landExtensions`, `lakeTweaks`, `caveBiomes`, `smoothingProtect`), with the renderer drawing each. Output
  byte-identical at both scales. Not baked into the grids: some fixes depend on elevation or run after smoothing,
  the protect zones are smoothing rules, and some land extensions reach past the frame, so baking would change the
  world. Baking one later is optional and checked with renders. Step 1 (routes and caves) done 2026-12-05: `ROUTE_FIXES`, `ROUTE_CAVES`,
  `ROUTE_FROM_CAVERN`, `CAVERN_ACCESS` and `ISLAND_BOATS` moved into the maps (`routes[].stretches`, `throughCave`,
  `fromCave`; `caveSystems[].access`, `boatFrom`); output byte-identical at both scales, both atlases pass
  `validateRegions`, renderer draws the new fields. Left: towns; grid bakes for coast, biome and elevation
  (`CAVE_BIOMES`, `ATLAS_COAST_FIXES`, `LAND_EXTENSIONS`, `BIOME_FIXES`, `ELEVATION_FIXES`, `LAKE_TWEAKS`); `RUINS`
  - Sinnoh coast baked into the map 2026-12-05 (maintainer approved): redrawn from the game's town map, with each
    port's harbour water kept. Its five `ATLAS_COAST_FIXES` entries are dropped (now in `grid` and `elevation.bedY`);
    `LAND_EXTENSIONS` Iron Island and Fullmoon Island are resized to the redrawn islets. Unova keeps its current coast.
    The maintainer then asked for Route 218 to be Surf again: the old strait shape (once the converter's 'Route 218
    strait' fix) is baked into the map's `grid` as sea, so Route 218 is land, Surf, land as in the games.
  - Kanto, Johto and Hoenn coasts baked into the maps 2026-12-06 (maintainer approved the renders
    `views/coast-redraw/{kanto,johto,hoenn}-coast.png`), the same way as Sinnoh. Kept: Kanto's Cycling Road sea (G-09,
    66 cells changed since the proposal keep the current map), towns, landmarks and cave entrances on land, and the old
    water along sea routes Route 27 / Kanto (Surf), Route 26–27 / Johto (Surf), Route 122, Route 126 (Sootopolis landing)
    and the Sky Pillar approach; Route 118's Surf crossing keeps its old water body out to the sea (the redraw drew it as
    1-2 tile channels, which the converter turns into a river). Cells changed: Johto 71 to sea / 112 to land, Kanto 101 /
    204, Hoenn 322 / 317. All Kanto and Hoenn `ATLAS_COAST_FIXES` are dropped (Vermilion harbour bay, Dewford island
    trimmed, Route 118 water, Route 103 water: now in `grid` and `elevation.bedY`). `LAND_EXTENSIONS` Mt. Pyre (now
    4.67, 4.5, 0.6 x 0.6, with its two biome fixes) and Ever Grande cliffs (11.37, 5.52, 0.24 x 0.2) are fitted to the
    redrawn islands; Seafoam Islands, Mushroom isle and Mirage Island are kept as they were (the redraw has no islet
    where Seafoam's cavern and Mirage Island are; the maintainer may want them resized or dropped). Hoenn Route
    105–106 now starts at x 0.9 (was 0.624): the redrawn coast west of Petalburg left its landing 130-140 blocks from
    any road, so it now comes ashore at Petalburg's south shore. Knock-ons: Route 26–27 / Johto's Surf is one stretch
    from the New Bark side to the Tohjo Falls entrance road (the short land piece between the two Surf stretches is
    gone); Meteor Falls' entrance road is gone (its mouth now sits by Route 114–115); at test scale only, the Ruins of
    Alph chambers get no entrance passage (Violet's footprint grew a column and no land is left within reach) and Route
    110 gets a Surf stretch. No region origin moved. Unova's coast is unchanged.
    Check **in game**: Dewford (about -4880,6480) whole on its island; Route 118's Surf crossing east of Mauville
    (about -3730,4754 to -3460,4760); Route 27's water east of New Bark (about -1880,440 to -1560,40); Sootopolis
    (about -1800,5160) reached by Route 126; Mt. Pyre's island (about -3280,5520); Ever Grande's east cliffs (about
    -480,5520); Petalburg's south shore where Route 105 starts (about -4950,5500).
- **Size:** L (split by table group: routes and caves; towns; grid bakes for coast, biome and elevation; the four-map renderer)
- **Where:** `regions/source/region-plans.json`, `tools/convert_atlas.py`, new `tools/render_region_maps.py`,
  `docs/guides/region-plans.md`
- **Problem:** many per-region facts live in converter tables instead of the region maps. The maintainer wants each
  region to be four maps (biome, elevation, routes + cities + POI, caves) that show what the world will look like,
  with generic code and spot changes only for significant structures. The process, and where each table goes, is
  in [guides/region-maps.md](guides/region-maps.md).
- **Suggested check:**
  - Data moves give byte-identical `regions/atlas*` output.
  - Grid bakes are compared with before/after renders.
  - Both atlases pass `validateRegions`.
  - The four maps render for every region.

---

## Done

- Rename from Tidemark to Cobble Regions (2026-12-01).
- Pillager outposts denied on the whole map (`OUTPOST_BANS`, 2026-12-01).
- Cherrygrove and Azalea switched to a standard village style; Cherrygrove capped just above New Bark
  (2026-12-01).

## Deferred

Not part of completion unless the owner asks.

- **Unova:** towns (a village each, with its Center and Mart; Castelia, Nimbasa and Opelucid as city builds), routes, caves and landmarks generate (owner, 2026-12-11: "just put a village at every location where a town would be"). Left: gyms and League (none in COBBLEVERSE yet), drawn caves, the owner's look at the maps (G-13).
- **Ridged mountains:** a heightmap-based approach for realistic ridges, to be prototyped on Mt. Silver first
  (see M-03).
- **Hand-made towns and cities.**
- **Sea-route markers:** maybe rocks or shallower water along Surf routes. Surf routes stay open sea otherwise.
- **Unbuilt regions** stay ocean for now; plan them later.
- **Rusturf Ridge** (no for now) and the **Grand Underground** (not a priority).
- **"For now" limits:** skyscrapers at most 80 blocks tall; pillager outposts off on the map.
