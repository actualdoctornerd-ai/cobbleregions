# Routes and caves against the games' maps

The user's ask (2026-12-05): "revisit the maps compared to the actual Pokemon maps … if a route is supposed to go
under Mount Coronet, it should. Or if a cave is right off of a route, rather than part of a route, then that should be
reflected as well."

This compares each region's routes, cave routes and caverns (`regions/atlas/*.places.json`) with the games' route
layout. The game facts here come from the main-series maps. Bulbapedia refused automated reads, so the items marked
*unverified* still need checking against a page.

## How the converter places caves

- **Cave routes** (`mode: tunnel` in `region-plans.json`, plus routes with `throughCave`) are part of a route: the road
  goes through them.
- **Caverns** are the other named caves. A cavern no cave route crosses gets an *entrance passage* (`cave_connectors`).
  Until now its mouth went to whichever road or town was nearest, so many caverns opened at the wrong place.
- **New: `caveSystems[].access`** (in the Caves map; first a converter table, `CAVERN_ACCESS`) pins each cavern's way in to the route or town the games use:
  - It allows one passage per target (Dark Cave has two: Route 31 and Route 45–46).
  - Sea routes count as targets for island caves; those mouths get no road.
  - When the cavern lies under its target, the passage climbs through the cavern's own edge.
  - If the target is out of reach, the old nearest-road rule is used, with a warning.
- **New: `routes[].fromCave`** (first the `ROUTE_FROM_CAVERN` table) starts a route inside a cavern. Route 216 now leaves Mt. Coronet by a cave mouth instead
  of running overland out of Celestic Town.

## Fixed by the converter change

Distances are in tiles (80 blocks) from the new mouth to its target.

| Region | Cave | Before | Now | Games |
|---|---|---|---|---|
| Kanto | Cerulean Cave | no entrance | by Cerulean (1) | beside Cerulean, Route 24 water |
| Kanto | Seafoam Islands | by Cycling Road | by the Route 19–20 sea route, Cinnabar side | islands on Route 20 |
| Kanto | Tohjo Falls | one mouth, Route 26–27 side | a mouth on each side: Route 26 (0) and Route 27 (7, nearest free land) | on Route 27, between its two halves |
| Kanto | Underground Path 5–6 | no entrance | Route 5 (2) and Route 6 (3) | Route 5 to Route 6, past Saffron |
| Kanto | Underground Path 7–8 | no entrance | Route 7 (3) and Route 8 part (3) | Route 7 to Route 8, past Saffron |
| Johto | Dark Cave | Route 45–46 only | Route 30–31 (0) and Route 45–46 (0) | Route 31 by Violet, and Route 45 |
| Johto | Slowpoke Well | no entrance | Azalea (2) | in Azalea Town |
| Johto | Mt. Mortar | Route 38–39 | Route 42 (1) | entrances on Route 42 |
| Johto | Dragon's Den | at Mahogany | Blackthorn (1) | behind Blackthorn Gym |
| Johto | Mt. Silver | near Route 29 | Route 28 (2) | at the end of Route 28 |
| Johto | Whirl Islands | by Cianwood | by the Route 40–41 sea route | islands in Route 41 |
| Hoenn | Granite Cave | Littleroot | Dewford (1) | on Dewford Island |
| Hoenn | Meteor Falls | Route 104 by Rustboro | Route 114–115 (3), the Rustboro side | between Routes 114 and 115 |
| Hoenn | Fiery Path | near Route 118 | Route 112 (1) | on Route 112 |
| Hoenn | Shoal Cave | Sootopolis | Mossdeep (1) | off Mossdeep's Route 125 |
| Hoenn | Seafloor Cavern | by Ever Grande | by the Route 127–128 sea route | under Route 128 |
| Hoenn | New Mauville | Route 118 | Route 110 (1) | off Route 110 |
| Hoenn | Scorched Slab | Mauville | Route 120–121 (1) | off Route 120 |
| Sinnoh | Route 216 | overland from Celestic | leaves Mt. Coronet by a mouth 7 tiles north of Celestic; Celestic keeps only Routes 210 and 211 | Mt. Coronet's north exit |
| Sinnoh | Wayward Cave | Floaroma | Route 206 (1) | under Cycling Road, Route 206 |
| Sinnoh | Maniac Tunnel | Route 209 by Solaceon | Route 214 (2) | Route 214 |
| Sinnoh | Turnback Cave | Veilstone | Route 214 (1) | Sendoff Spring, off Route 214 |
| Unova | Relic Castle | Route 5 bridge | Route 4 (2) | Route 4 desert |
| Unova | Relic Passage | no entrance | Castelia (1) and Driftveil (3) | Castelia sewers ↔ Driftveil Drawbridge |
| Unova | Clay Tunnel | no entrance | Driftveil (5) | north of Driftveil (*unverified*) |
| Unova | Mistralton Cave | Mistralton | Route 6 (3) | Route 6 |
| Unova | Giant Chasm | Lacunosa | Route 12–13 (1) | Route 13 |

## Still to do (needs more than an entrance)

- **Unova Route 7 / Twist Mountain: done** (`routes[].stretches`).
  - Route 7 is now a road from Mistralton to Twist Mountain's south-west end (4 tiles).
  - Twist Mountain is the tunnel from there into Icirrus (8 tiles; before, it was one 19-tile tunnel).
  - At test scale the road is under a tile long and drops out, so only the tunnel remains.
- **Iron Island: done.**
  - The cavern was already on its island, north of Canalave. Its passage had crossed the strait to Route 204–205 by Eterna.
  - Its mouth is now on the island (`access` target `'island'`), with no road.
  - A new boat route (`caveSystems[].boatFrom`) runs over open water from Canalave to the mouth: 16 sea tiles, about 1,900 blocks.
- **Cave of Origin: done.** Its mouth is now at Sootopolis's north edge.
  - Both caves are about 100 blocks deep, so a passage needs 5 tiles to climb out, and neither island is that wide.
  - Their passages now loop out under the sea and back to a mouth on the island (`detour_passage`, 6 tiles).
  - At test scale, Cave of Origin still falls back to Mossdeep, and the Iron Island boat lands about 50 blocks from the mouth.
- **Underground Path 7–8, east end:** the mouth is 3 tiles from the Route 8 part, on Saffron's north-east side. The games put it east of Saffron toward Lavender.
- **Sinnoh Victory Road and Stark Mountain** (*unverified*):
  - The back exit of Victory Road (Platinum).
  - Whether Stark Mountain sits at the very end of Route 227.
  - Both are left as they are.
- **Hoenn Route 116: done** (`routes[].stretches`).
  - Route 116 is now a road east from Rustboro (5 tiles), then Rusturf Tunnel (3 tiles) into Verdanturf. Before, it was one 9-tile tunnel.
  - The tunnel still runs under low ground (level 2–4); the atlas's higher ridge lies just north of it.
  - Raising a rock ridge over it would be a terrain change, so it needs the maintainer's OK first.
- **Johto Route 44:** a minimal stretch before Ice Path.
- **Mt. Coronet from Route 211** (*unchecked in a world*): Route 216's passage starts inside the Coronet cavern, so the player gets there through the Route 211 tunnel. A world check should confirm that the 211 tunnel opens into the cavern.

## Renders

`C:\Users\theca\Pictures\Cobble Regions\views\map-fidelity\caves_<landmass>.png`:
- Green o: new mouths.
- Red x: old mouths that moved.
- Green: entrance passages and their roads.
- Purple: caverns.
