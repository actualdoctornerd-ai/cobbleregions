# Ports and coastal towns

Which towns in Kanto, Johto, Hoenn, Sinnoh and Unova are ports or sit on the sea in the games, what Cobble Regions does
about it, and what the pack has to build it with. The converter's `PORT_TOWNS` table (tools/convert_atlas.py) and
`gen/PortDecorator.java` implement it; the "Ports" table in `regions/atlas/conversion-report.md` lists the result of
each conversion.

## Research: every town

Port = ferry, ship, harbour or dock in the games. "Coast" = on the shore without a port. Uncertain points are marked (?).

### Kanto
| Town | Port / coast | Features in the games |
|---|---|---|
| Pallet | coast | Route 21 sea to the south (Surf to Cinnabar); no dock |
| Viridian, Pewter, Celadon, Saffron, Lavender | inland | — |
| Cerulean | inland (cape north) | Cerulean Cape / Bill's Sea Cottage on Route 24-25, no port |
| **Vermilion** | **port** | Vermilion Harbor, S.S. Anne (Gen 1/3/7), S.S. Aqua to Olivine (Gen 2/4); no lighthouse |
| Fuchsia | coast | Route 19 beach and sea to the south; no port |
| **Cinnabar** | **port** (FRLG) | island; Seagallop Ferry dock to the Sevii Islands (FRLG); Pokémon Mansion, Lab |

### Johto
| Town | Port / coast | Features |
|---|---|---|
| New Bark | coast | Route 27 sea to the east; no port |
| Cherrygrove | coast | beach and sea to the south/west; no port |
| Violet, Azalea, Goldenrod, Ecruteak, Mahogany, Blackthorn | inland | (Goldenrod has a Magnet Train, no harbour) |
| **Olivine** | **port** | Olivine Harbor, S.S. Aqua to Vermilion, **Glitter Lighthouse**, beach (Route 40) |
| Cianwood | coast (user list) | seaside city across the strait (Routes 40-41) from Olivine; beach; reached by Surf, no ferry |

### Hoenn
| Town | Port / coast | Features |
|---|---|---|
| Littleroot, Oldale, Verdanturf, Lavaridge, Fallarbor, Fortree, Mauville | inland | — |
| Petalburg | near coast | Mr. Briney's cottage and boat dock are on Route 104, not in the city |
| Rustboro | near coast | sea on Route 104/105 side; no port |
| **Slateport** | **port** | Slateport Harbor, S.S. Tidal, Stern's Shipyard, Oceanic Museum, beach (Route 109) |
| **Dewford** | **port** (small) | island town; Mr. Briney's boat lands here; fishing; no lighthouse in the games |
| **Lilycove** | **port** | Lilycove Harbor, S.S. Tidal and ferry to the Battle Frontier (Emerald), beach |
| **Mossdeep** | coast / small harbour | island city, Space Center, Steven's house; no ferry in the games (?) |
| Sootopolis | crater lake | city inside a flooded crater; no sea port (reached by Dive/Surf) |
| Pacifidlog | floating | floating town on the sea (handled with the other town work) |
| Ever Grande | coast | island with the League and waterfall; no port |

### Sinnoh
| Town | Port / coast | Features |
|---|---|---|
| Twinleaf | lake | Lake Verity; not on the sea |
| Sandgem | coast | Route 219 beach and sea to the south; no port |
| Jubilife, Oreburgh, Floaroma, Eterna, Hearthome, Solaceon, Celestic, Veilstone | inland | (Jubilife faces Route 218's sea crossing to Canalave) |
| Pastoria | near coast | Great Marsh; Route 213 beach and Valor Lakefront nearby; no port |
| **Canalave** | **port** | harbour city split by a canal with a drawbridge; sailor Eldritch's boat to Iron Island, Fullmoon/Newmoon Island |
| **Snowpoint** | **port** | Snowpoint Harbor; the S.S. Spiral (Pt) / S.S. Sinnoh (BDSP) to the Fight Area |
| **Sunyshore** | **port / coast** | **Vista Lighthouse**, solar-panel walkways, seaside market, beach (Route 222/223) |
| **Fight Area** | **port** | Battle Zone arrival pier; ferry to Snowpoint |
| Survival Area | inland | — |
| Resort Area | coast | beach villa resort; no port |

### Unova
| Town | Port / coast | Features |
|---|---|---|
| Nuvema | coast | sea to the south; no port |
| Accumula, Striaton, Nacrene, Nimbasa, Mistralton, Icirrus, Opelucid, Lacunosa, Lentimas, Anville, Aspertia, Floccesy, Black City/White Forest | inland | (Mistralton has a cargo airport) |
| **Castelia** | **port** | Castelia piers (Liberty Pier ferry to Liberty Garden; Royal Unova cruise ship in B2W2) |
| **Driftveil** | **port** | port city, cold-storage docks, Driftveil Drawbridge over the bay to Castelia |
| **Virbank** | **port** | industrial port, Virbank Complex; ferry to Castelia (B2W2) |
| **Humilau** | **port / coast** | city of wooden decks built over the sea, beach |
| Undella | coast | beach resort on Undella Bay (Abyssal Ruins under the bay); no ferry |

Lighthouses in these games: only Olivine's Glitter Lighthouse and Sunyshore's Vista Lighthouse. Dewford has none.

## Game layouts and coast corrections

The first version cut long artificial inlets (Vermilion 12 tiles, Driftveil 14, Humilau 5, Undella 6...) because the
atlas put those towns inland. Where the games put the town on the open coast, the atlas coast is now corrected in the
converter (`ATLAS_COAST_FIXES`: polygons in atlas tiles turned to sea before conversion, edges jittered by noise, the
towns' own cells never touched). The atlas file itself is unchanged. Layouts follow the remakes where they differ
(FRLG/LGPE, HGSS, ORAS, BDSP/Platinum, B2W2).

| Town | Games (version followed) | Atlas before | Change |
|---|---|---|---|
| Vermilion | South coast; harbour and S.S. Anne dock open south/south-east onto the water Route 12's Silence Bridge crosses (FRLG/LGPE) | 14 atlas rows of land south of the city; 12-tile inlet cut west | **Coast fix** "Vermilion harbour bay": 73 cells to sea between Route 11 (north shore) and Route 13 (south), joining the east sea under the Route 12 bridge. No inlet. |
| Dewford | Small island; town on its south shore, Granite Cave to the north (ORAS) | 25 x 9 tile island, town in the middle | **Coast fix** "Dewford island trimmed": 61 cells (east and south of the town) to sea; Granite Cave cells kept |
| Canalave | West-coast harbour city with a north-south canal through it (Platinum/BDSP) | sea 5 tiles north, canal west of the town | **Coast fix** "Canalave west coast": 36 cells to sea along the west; side changed N to **W**. The canal through the town isn't built (it would split the village) |
| Sunyshore | On the sea east; Route 223 leaves north over water; Vista Lighthouse on the north-east shore (BDSP) | 3-4 rows of land east | **Coast fix** "Sunyshore seafront": 40 cells to sea north and east. Lighthouse moved from the pier head to the **shore at the north end** |
| Castelia | Southern tip of mainland Unova, piers facing south (B2W2) | peninsula ran 14 rows south; side was E | **Coast fix** "Castelia south shore": 179 cells to sea; side changed E to **S** |
| Driftveil | West shore of the bay the Drawbridge crosses (B2W2) | bay drawn as a 1-2 tile channel (became a river) | **Coast fix** "Driftveil bay": 50 cells widen the channel into a bay against the city's east edge; Route 5 stays a bridge |
| Virbank | Port with the ferry to Castelia (B2W2) | 2 atlas columns of land | **Coast fix** "Virbank waterfront": 6 cells; 1-tile inlet left |
| Humilau, Undella | Humilau over the sea with Route 21's water south; Undella on Undella Bay (B2W2) | a band of land between both towns and the east coast | **Coast fix** "Route 21 sea and Undella Bay": 136 cells to sea. Humilau keeps a one-tile strip of land on its east side (the town footprint) |
| Olivine | Harbour south, Glitter Lighthouse on the south-west shore (HGSS) | coastal | Lighthouse moved from the pier head to the **shore at the west end** |
| Cinnabar, Cianwood, Slateport, Lilycove, Mossdeep, Snowpoint, Fight Area | on the sea | coastal or 1-3 tiles off | harbour basin only (no inlet) |

No routes lost their road: the only routes over new sea are bridges already (Route 12-15, Route 5 / Driftveil Bridge).
No towns were moved. Seaside Cave and part of Relic Passage are now under the sea; their caverns are 50+ blocks below
the seabed.

## What the pack has

Searched every structure id and template in the COBBLEVERSE mods/datapacks and libs-pack for dock, pier, port,
harbour, boat, ship, ferry, lighthouse, wharf, jetty, quay:

- `ccs:ss_anne` (Cobblemon Cities & Structures): the S.S. Anne, two jigsaw pieces (24 + 35 long, 19 wide, 30 tall),
  set 5 blocks below the water surface, for lukewarm/temperate ocean. The only ship. It has its own NPCs and dialogue
  (including a rival battle), so copies elsewhere would repeat Kanto's story.
- `cobblemon:fishing_boat/*`: small boats (5-10 x 8-12) projected to the *ocean floor*: wrecks, not moored boats.
- Shipwrecks (`minecraft:shipwreck`, Repurposed Structures' nether/end variants, Cobblemon shipwreck coves): wrecks.
- CTOV beach village: no dock or pier piece (houses, jobsites incl. fishing hut, aquarium, a beached `deco/boat`).
  CTOV's swamp village has a small `deco/pier` piece, but only inside that village's own street pool.
- No lighthouse anywhere in the pack.

So Cobble Regions builds the piers and lighthouses itself (gen/PortDecorator), and places the S.S. Anne at Vermilion.

## What Cobble Regions does

Converter (`PORT_TOWNS`, `Landmass.make_ports`, called right after a region's towns are placed):
1. The town edge on the table's `side` gets a harbour basin: the row of tiles in front of the town, a second row
   (third for a ship) trimmed at its ends by noise, and a noisy tile past each end, so the shore is rounded.
2. If that water isn't part of the open sea (an ocean area of 400+ tiles), the cheapest inlet to it is cut
   (8-connected path; high ground costs more; never through towns, landmarks, cave entrances or elevated lakes; a road
   is crossed one tile wide so it bridges it). The inlet is smoothed and widens toward the sea. At most 3 land tiles:
   anything longer means the atlas coast is wrong, and it is corrected in `ATLAS_COAST_FIXES` instead (below).
3. A `ports` entry is written for the pier (from the edge tile nearest the middle whose front tile is open sea), and
   the ship as a landmark on open water a tile or more beside the pier line.

Java (`gen/PortDecorator`, called from RoadDecorator's decoration pass next to RouteCenters): walks from the town cell
out to sea on the terrain noise, finds the shore and the first point 5+ blocks deep, and builds a 5-wide spruce pier one
block above the water (log posts to the seabed every 4 blocks, fence rails, lanterns every 8 blocks and on the head
corners, a 9 x 6 head, a ladder into the water at the end). Lighthouse ports get a white tower with red bands
(18 blocks, inner ladder, glass lamp room with a sea lantern and glowstone, gallery) on a stone-brick plinth beside
the pier head. Ferry ports (`boat` in PORT_TOWNS: Cinnabar, Olivine, Slateport, Lilycove, Dewford, Canalave,
Snowpoint, Fight Area, Castelia, Virbank) get a small boat moored on the other side of the head, bow out to sea:
14-18 blocks long, 7 wide, plank hull with a terracotta trim stripe on the waterline, stripped-log sides, deck at sea
level (one below the pier deck) with a gangway plank, rails with lanterns, a cabin with windows and a barrel helm, and a
funnel with campfire smoke or a mast with a lantern. Length, woods, trim and cabin colours come from the port name.
The user chose this over reusing the S.S. Anne, which stays only at Vermilion.
Chunks build only their own blocks; the plan is made once per port.

## Not done / open

- Sunyshore's solar walkways, Humilau's decks, Slateport's shipyard, beaches and boardwalks: not built.
- Not checked in a running world yet (no server run from this task): pier length, water depth, lighthouse look.
