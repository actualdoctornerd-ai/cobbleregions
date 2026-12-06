# Roadmap to a finished release

Three phases, in order: **1. Polish generation**, **2. Lock the geography**, **3. Final quality check**. Each phase
ends with a gate: the maintainer plays or reviews and signs off before the next phase starts. Unova stays on hold
throughout.

This page is the big picture (written 2026-12-01). The work itself is in [TASKS.md](TASKS.md): every step below
is broken into bite-sized tasks there, with IDs, status, the files involved and a suggested check. Playtest
groups A-J from 2026-12-01 are mapped to those tasks.

## Working rules (all phases)

- **Fix the algorithm, not one world.** A fix must hold on any seed: no hand edits to generated files, no values
  tuned to one test world.
- **Fix causes, not sightings.** Every fix applies to all regions and gets an audit check (command/Grounding.java,
  StructureCheck, validateRegions) so it can't silently come back.
- **Verify in fresh test worlds** on at least two random seeds before calling anything done. The maintainer dislikes
  reviewing intermediate states.
- **One worker per area of code at a time.** Several LLMs/agents work in this folder. Before starting, say which
  files you'll touch; never edit files someone else is working on; don't revert changes you find on disk.
- **User review gates** for anything visual or design-heavy: render it (top-down and oblique views) and get an OK
  before it goes into a full regeneration.
- Standing rules: games are ground truth; nothing floats or is buried; no COBBLEVERSE files shipped; at most 2
  test servers at a time.

## Phase 1: Polish generation

Goal: everything the generator builds looks right and works, on any seed. Order matters: the foundation fixes
first, because later steps build on them.

### 1.0 Foundations (do first)
- **Water vs everything** (playtest group A): lakes, aquifers and rivers removing roads, flooding gatehouses,
  breaking lake structures. Investigate first; likely fixes several later items at once.
- **Placement reference level** (group B): buildings placed by their lowest block instead of their entrance
  floor (Centers, Game Corners, Day Care, gyms). One fix for all templates with basements.

### 1.1 Routes
- **Land routes** (groups D, F, G): continuous surface, no gaps, jumps or style swaps; routes join town streets;
  bridges only over real gaps and joined at both ends; road cuts smooth and blended; roadside Centers on flat
  ground without artificial mounds.
- **Cave routes** (group E): mouths reach the surface at gentle grades; tunnel floors continuous (bridge natural
  voids); lanterns only along the path; dripstone off the corridor; caverns built as several natural chambers
  joined by short passages, with surface entrances (may spiral down); short tunnels instead of steep climbs
  over ridges (route cost: steep grade vs capped tunnel length).
- **Water routes** (group D): sea routes reach the shore at a pier or the coast; no orphan segments; sea
  structures keep clear of route lines.
- Exit check: route-continuity, bridge-end, mouth-walkability and orphan-segment audits all pass on two seeds.

### 1.2 Large features
- **Mountains:** raise and widen Mt. Coronet; rebuild Mt. Chimney as a huge volcano with a lava crater and
  Groudon's cone rising from it (maintainer review render). The deferred ridged-mountains idea
  (task M-03) can be tried here or left for later; ask the maintainer.
- **Lakes:** one water level shared by Cobble Regions' lakes and COBBLEVERSE lake structures (Acuity frozen evenly,
  Valor, Verity); no inner rings; no route bridges into lakes unless the games have one.
- **Rivers:** switch to vanilla-style river generation steered by the map.

### 1.3 Cities and towns
- Ground: smooth town ground (the jagged-ground bug is in ordinary village towns, not big cities).
- Layout (group C): service buildings face the centre; story buildings' yards count as footprint; no overlaps
  (Ash's fence, Veilstone gym).
- Size and style (group I): minimum 10 buildings; New Bark Johto's smallest with Cherrygrove just above it, no town as
  small as Ecruteak was; Ecruteak and Eterna filled out; Sunyshore built from matching city pieces (3 cottages left);
  Pacifidlog's wooden Center.
- Big cities: every street and car park joins the network; harbours open to the sea (Goldenrod outer band);
  edges and gatehouses dry and grounded.

### 1.4 Points of interest
- Legendary and story sites (group J): Spear Pillar on Coronet's summit with a cave route to it; Sinnoh League
  sequence (sea route, Center, Victory Road, League facing south); Sprout Tower (Bell Tower reused, gold
  swapped at placement); Valley Windworks due east of Floaroma; Kyogre off the sea route; the Dynamax tree
  grounded without snow; the mysterious water column near Kyogre identified.
- The Mt. Chimney cable car: low station near Lavaridge, top station at the crater rim, teleport between them.
- Exit check: every map-placed site grounded, reachable by route, and in the right place against the games.

### Gate 1
Full regeneration on a fresh random seed. User playtests all three regions (like 2026-12-01) and logs issues.
Repeat 1.x fixes until a playtest turns up only small things.

## Phase 2: Lock the geography

Goal: the map's shape, caves, heights and biomes match the games closely enough that the maintainer is happy to freeze
them. After this phase, geography changes only with the maintainer's say-so.

### 2.1 Game comparison, region by region
For each region (Kanto, Johto, Hoenn, Sinnoh), prepare a review pack: the region's top-down map and oblique
views, beside the game's region map and key screenshots, plus a checklist. The maintainer goes through it and marks
each item OK or with a change.

### 2.2 Caves where caves belong
Check every game cave exists as a cave route or landmark, with its entrances on the right routes:
- **Kanto:** Mt. Moon, Rock Tunnel, Diglett's Cave, Seafoam Islands, Victory Road, Cerulean Cave, Power Plant
  area.
- **Johto:** Union Cave, Ruins of Alph chambers, Slowpoke Well, Dark Cave, Ice Path, Mt. Mortar, Whirl Islands,
  Mt. Silver cave, Victory Road (Johto side).
- **Hoenn:** Rusturf Tunnel, Granite Cave, Meteor Falls, Fiery Path, Shoal Cave, Cave of Origin, Seafloor Cavern,
  Victory Road, Sky Pillar.
- **Sinnoh:** Oreburgh Gate, Oreburgh Mine, Ravaged Path, Wayward Cave, Mt. Coronet (with its routes through),
  Iron Island, Lost Tower, Victory Road, Stark Mountain, Turnback Cave.
- Cross-check against the converter's cave routes and caverns (validateRegions prints the totals).

### 2.3 Elevation tuning
- Per region: mountain ranges where the games have them, with the right relative heights (Coronet and Silver
  the tallest; Chimney a volcano; Kanto's lowlands gentle).
- Lowlands lower than mountains everywhere; coasts and towns at sensible heights; routes walkable.
- User reviews oblique renders of each range.

### 2.4 Biome tuning (with the maintainer's feedback)
- Some biomes sound right on paper but look wrong in game. For each region, render a biome map plus in-game
  screenshots of each area, beside the game's look for that area.
- The maintainer marks areas to change; changes go into the converter's `BIOME_FIXES` with a note of the maintainer's reason.
- Keep the standing biome rules: every pack biome appears somewhere, in a fitting climate (north cold, south
  warm) and big enough to read as an area (no tiny out-of-place patches).

### Gate 2: geography freeze
The maintainer signs off each region. Then record the frozen atlas (copy `regions/atlas` and the converter settings
to a dated folder), and from then on treat geography changes as needing the maintainer's OK.

## Phase 3: Final quality check

### 3.1 Automated
- Full regeneration on 3 fresh random seeds. Every audit passes: grounding, overlaps, facing, route continuity,
  bridge ends, cave floors and mouths, street connectivity, town completeness (size, Center, Mart, gym).
- Generation speed and memory are acceptable for players exploring without pregeneration.
- Logs free of new errors (known COBBLEVERSE template noise excepted).

### 3.2 Layer tests (the publishing promise)
New worlds with: vanilla + Fabric API only; + Terralith; + Cobblemon; full COBBLEVERSE; and COBBLEVERSE with the
optional mods. Each must generate without errors and give what README promises for that layer.

### 3.3 Multiplayer and install
- Dedicated server plus a client joining; spawn in Pallet; teleporters (League link, cable car) work for
  several players.
- Install from the share folder exactly as INSTALL.txt says, in a clean COBBLEVERSE instance.

### 3.4 Final playtest
The maintainer plays through each region along the games' route order (gyms, League, key landmarks) and signs off.

### 3.5 Release prep
- Share folder: jar, INSTALL.txt, CREDITS.md, licence. Fill in the contact links in fabric.mod.json.
- Credits and licence check for every mod and datapack used (no COBBLEVERSE content shipped; Terralith credit
  and its anti-AI clause noted).
- Hear back from LUMYVERSE (the courtesy ticket) before posting publicly.
- Listing text and screenshots/maps for the release page.

## Deferred (not part of completion unless the maintainer asks)
- Unova points of interest, gyms and League.
- Ridged realistic mountains (unless picked up in 1.2).
- Hand-made towns and cities.
