# Region maps against the games' maps

Checked 2026-12-05. This compares our corrected map (the source maps in `regions/source/region-plans.json` plus the
converter tables `ROUTE_FIXES`, `ROUTE_CAVES`, `CAVERN_ACCESS`, `ROUTE_FROM_CAVERN`, `ISLAND_BOATS` and
`ATLAS_COAST_FIXES`, as converted into `regions/atlas/*.places.json`) with the games' region maps and the Bulbapedia
page of each route and cave. Nothing the converter tables already fix is listed. This pass only reports: the fixes
are described as map changes for task K-10 or later.

Tile positions are `[row, col]` in the converted places files (80-block tiles). Source positions are `(x, y)` in
planning units.

## Summary

| Region | Items | Verified | Likely | Unsure |
|---|---|---|---|---|
| Kanto | 5 | 3 | 2 | 0 |
| Johto | 5 | 5 | 0 | 0 |
| Hoenn | 12 | 9 | 2 | 1 |
| Sinnoh | 11 | 9 | 2 | 0 |
| Unova | 7 | 4 | 2 | 1 |

The 10 most visible problems:

1. **S1 (Sinnoh): Victory Road opens in the Battle Zone.** Its only passage runs under the sea from the League island to
   the Resort Area. In the games you enter it at the top of Route 223 and come out at the League.
2. **S6 (Sinnoh): Routes 207 and 208 are one tunnel** from Oreburgh to Hearthome. The games have land, then Mt. Coronet,
   then land.
3. **S7 (Sinnoh): Route 211 is one tunnel** from Eterna to Celestic. The games have land on both sides of Mt. Coronet.
4. **H1 (Hoenn): Routes 119 and 120 run on top of each other.** For about 5 tiles they share one corridor and cross.
   In the games they are two parallel north–south routes with Fortree between their north ends.
5. **J1 (Johto): Route 36 is missing.** Violet City has no road west to the National Park, Route 35 or Route 37.
6. **S4 and S5 (Sinnoh): Stark Mountain and Routes 226–229.**
   - Stark Mountain opens by the Resort Area, not at the end of Route 227.
   - Route 228 starts at Stark Mountain and doubles back over Route 227, instead of branching from Route 226.
7. **H3 (Hoenn): Mt. Pyre is on the mainland**, about 10 tiles south-west of where it should be. In the games it is an
   island in the middle of Route 122, by Lilycove.
8. **J2 (Johto): Route 44 has no land stretch.** All of it is the Ice Path tunnel, from Mahogany to Blackthorn.
9. **H4 (Hoenn): Meteor Falls is a side cave by Rustboro.** In the games it is the cave you walk through between
   Route 114 and Route 115.
10. **K1 and K2 (Kanto): Cycling Road runs over land, and Vermilion's bay is small.** In HeartGold/SoulSilver, Cycling
    Road is a raised road over the sea. The bay south of Vermilion reaches Fuchsia's north shore and the Cycling Road.

Also notable: S8 (all of Route 203 is a cave), H5 (Fiery Path has one mouth instead of two), H8 (Sky Pillar is on the
wrong side of Route 131) and U1 (Seaside Cave opens inside Humilau).

## Comparison sheets

Each sheet shows our converted map on the left, with numbered red circles for the items below, and the game map on the
right. The game maps are screenshots of Bulbapedia's file pages, taken in the browser. Nothing from the games is in
the repository.

- `C:\Users\theca\Pictures\Cobble Regions\views\map-compare\kanto-compare.png` (HeartGold/SoulSilver Kanto map, `HGSS_Kanto.png`)
- `C:\Users\theca\Pictures\Cobble Regions\views\map-compare\johto-compare.png` (HeartGold/SoulSilver Johto map, `JohtoMap.png`)
- `C:\Users\theca\Pictures\Cobble Regions\views\map-compare\hoenn-compare.png` (Omega Ruby/Alpha Sapphire town map, `Hoenn_ORAS_Map.png`)
- `C:\Users\theca\Pictures\Cobble Regions\views\map-compare\sinnoh-compare.png` (Platinum region map, `Pt_Sinnoh.png`)
- `C:\Users\theca\Pictures\Cobble Regions\views\map-compare\unova-compare.png` (Black 2/White 2 town map, `Unova_2.png`)

## Method and limits

- **Game maps.** The two HeartGold/SoulSilver maps are Bulbapedia's illustrated region maps, not the Pokégear town map.
  The Hoenn, Sinnoh and Unova maps are the in-game town or region maps.
  - Town positions were compared by eye against these maps, so only gross differences are listed.
  - The Black/White Unova map was not checked separately. Only its Route 10 page was read.
- **Route and cave facts** come from each Bulbapedia page's opening paragraphs, read in the browser. The *Game* column
  names the page.
- **Verified** means a page or map states it directly. **Likely** means the page supports it but leaves the exact
  geometry open. **Unsure** means not settled. Nothing here is filled in from memory.
- **Not checked:**
  - Coastline detail beyond gross shape.
  - FireRed/LeafGreen Kanto, except where noted.
  - Fullmoon and Newmoon Islands. Bulbapedia puts Fullmoon west of Newmoon and Iron Island south of it; ours roughly
    agrees, so it is not listed.
  - Sinnoh's coast, these islets included, was later redrawn from the game's town map (K-10, 2026-12-05).
  - The Grand Underground sectors, which are our own invention.

## Kanto

| # | Item | Ours | Games (source) | Confidence | Suggested map change |
|---|---|---|---|---|---|
| K1 | Route 17 (Cycling Road) | Bridge-mode road on land. `ATLAS_COAST_FIXES` "Route 17 coast" filled the sea between the road and Route 1/Pallet with land (tiles about `[25–45, 69–73]`). | The HGSS map shows Cycling Road as a raised road over open water from Route 16 to Route 18, with sea on both sides (HGSS_Kanto.png). The Bulbapedia *Kanto Route 17* page describes the Gen I/III layout: land with water channels. | verified (HGSS map) | **Done 2026-12-05:** the maintainer chose HGSS; the land fill is gone and Kanto's map has sea on both sides of the road (TASKS G-09). Was: when the coast fix moves into the biome map, keep the sea between Route 1/Pallet and the Cycling Road instead of filling it. Keep Route 17 a bridge. The fix's comment ("on land along Kanto's west coast") matches FireRed/LeafGreen, not HGSS, so the maintainer should pick the reference game. |
| K2 | Vermilion's bay | Sea only in a strip south of Vermilion (about rows 31–33). Land from there to Fuchsia, and between the Cycling Road and Route 12. | In HGSS, Vermilion's harbour opens south onto a large bay. The bay is bounded by the Cycling Road (west), Fuchsia's north shore (south) and Route 12 (east). Fuchsia sits on a peninsula south of it (HGSS_Kanto.png). | verified (map) | Biome map: extend the sea of the "Vermilion harbour bay" south to Fuchsia's north shore and west to the Cycling Road. Route 18 and Routes 13–15 stay on the land south and east of it. |
| K3 | Fuchsia's east–west position | Fuchsia (source x 3.6) is almost under Vermilion (x 4.0). | In HGSS, Fuchsia is roughly under Celadon, well west of Vermilion: Route 18 is short and Routes 13–15 long (HGSS_Kanto.png). | likely | Places map: move Fuchsia west, about midway between Celadon (x 2.8) and its current spot. Lengthen Routes 13–15 to match. |
| K4 | Cerulean Cave mouth | Surfaces on Cerulean's north-east side, at `[13,86]`, the same tile where Route 9 starts. | "Located in the northwest corner of Cerulean City", reached over the water by Route 24 (*Cerulean Cave*). | verified | Caves map: put the access on Cerulean's north-west edge, toward the Route 24 water, not the Route 9 side. |
| K5 | Route 10, north of Rock Tunnel | Route 9 ends at Rock Tunnel's north mouth; all of Route 10 is the tunnel. | Route 10 has a northern stretch with a Pokémon Center at Rock Tunnel's north portal. A river leads by Surf to the Power Plant (*Kanto Route 10*). | likely (minor) | Routes map: add a short land stretch of Route 10 between Route 9 and Rock Tunnel's north mouth. Optionally add a Surf stretch from it to the Power Plant. |

## Johto

| # | Item | Ours | Games (source) | Confidence | Suggested map change |
|---|---|---|---|---|---|
| J1 | Route 36 | Missing. Route 35–37 turns from the National Park straight north to Ecruteak (source `(3.3,3.4)→(3.9,3.4)→(3.9,2.1)`). Violet `(4.8,3.4)` has no route west. | Route 36 "connects Route 37, Violet City, National Park, and Route 35" and "leads west from Violet City". The Ruins of Alph's north entrance is at its east end (*Johto Route 36*). | verified | Routes map: add Route 36 as land from Violet `(4.8,3.4)` west to the Route 35/37 junction `(3.9,3.4)` and on to the National Park. |
| J2 | Route 44 / Ice Path | All of "44 / Ice Path" is one tunnel from Mahogany to Blackthorn (cave `[18,39]→[18,45]`, no road). | Route 44 is a land route east of Mahogany, forked around two ponds. The Ice Path "connects Route 44 with Blackthorn City" (*Johto Route 44*, *Ice Path*). | verified | Routes map: split it. Route 44 is land from Mahogany east to the Ice Path's west mouth, then the Ice Path tunnel into Blackthorn. |
| J3 | Dark Cave openings | Two passages: Route 30–31 (Violet side) and Route 45–46, whose mouth is at `[34,44]` near the south end of Route 46. | Three openings: Route 45 at its north end "just south of Blackthorn City", Route 31 (west), and Route 46 at the cave's southernmost point (*Dark Cave*, *Johto Route 45*, *Johto Route 46*). | verified | Caves map: keep the Route 31 and Route 46 openings. Add a third opening on Route 45 just south of Blackthorn. |
| J4 | Cliff Cave (HGSS) | Missing. Route 47–48 is one road. | On Route 47. Its upper path leads to Route 48 and the Safari Zone; its lower path leads to the sea and Embedded Tower (*Cliff Cave*, *Johto Route 47*). | verified | Routes and caves maps: make a short stretch of Route 47–48, where Route 47 turns north into Route 48, a cave (Cliff Cave). |
| J5 | Route 42 water | All land. | "Divided twice over by small lakes": walkers need Surf or go through Mt. Mortar (*Johto Route 42*). | verified (minor) | Routes map: optionally add two short Surf stretches on Route 42, so Mt. Mortar is the way round them. |

## Hoenn

| # | Item | Ours | Games (source) | Confidence | Suggested map change |
|---|---|---|---|---|---|
| H1 | Routes 119 and 120 | Route 119 goes north from the Route 118 junction, then west along row 20 into Fortree. Route 120–121 leaves Fortree south and runs east along rows 20–21. They overlap for about 5 tiles and cross (source: 119 `(5.6,3.4)→(5.6,2.5)→(4.5,2.5)→(4.5,1.7)`; 120 `(4.5,1.7)→(4.5,2.5)→(6.5,2.5)`). | Route 119 runs straight north from Route 118 to Fortree; the Weather Institute is on it. Route 120 "begins as an east-west route, carrying on the alignment of Fortree City to its west", then turns south to Route 121. Route 119 is west of Route 120 (*Hoenn Route 119*, *Hoenn Route 120*; ORAS town map). | verified | Routes map: move the Route 118/119 junction west, to below Fortree. Draw 119 straight north into Fortree's south side. Draw 120 east from Fortree, then south to Route 121, then east to Lilycove. The two must not share tiles. |
| H2 | Route 123 shape | Goes east from the 118/119 junction, then turns back west along row 29, ending 4 tiles west of where it started. | Route 123 "begins in the north on a long pier leading from Route 122", "curves to the west" and runs to Route 118 (*Hoenn Route 123*). | likely | Routes map: run Route 123 from Route 122's south end (the pier) west to the Route 118/119 junction. Drop the return leg west of the junction. |
| H3 | Mt. Pyre | A landmark on the mainland at `[35,35]` (source `(5.0,5.0)`), south of Route 123 and about 10 tiles from Route 122. | "Mt. Pyre lies on an island in the center of" Route 122, which runs between Route 121 and Route 123 by Lilycove (*Hoenn Route 122*, *Mt. Pyre*). | verified | Places and biome maps: move Mt. Pyre onto an island in the middle of the Route 122 water, between Route 121 and Route 123, just west of Lilycove. |
| H4 | Meteor Falls | Route 114–115 is one land road from Fallarbor to Rustboro. Meteor Falls is a side cavern whose mouth is near Rustboro (`[24,12]`). | Route 114 "connect[s] Fallarbor Town and Meteor Falls". Route 115 connects "Rustboro City to Meteor Falls", and most of it is reached only through Meteor Falls (*Hoenn Route 114*, *Hoenn Route 115*). | verified | Routes map: split it. Route 114 is land west from Fallarbor to Meteor Falls' east mouth. Meteor Falls is a tunnel. Route 115 is land south from its west mouth to Rustboro. |
| H5 | Fiery Path | A cavern with one mouth, toward Route 111 (`[23,28]`). | Route 112 "is divided into two segments by Mt. Chimney. The Fiery Path ... connect[s] the two segments" (*Hoenn Route 112*, *Fiery Path*). | verified | Routes and caves maps: make Fiery Path part of Route 112, as a tunnel between its south segment (from Route 111 and Lavaridge) and its north segment (toward Route 111 north and Route 113). |
| H6 | Scorched Slab mouth | Surfaces at the Lilycove end of Route 120–121 (`[21,42]`). `CAVERN_ACCESS` targets "Route 120–121" and picked the wrong end. | "Accessed by surfing in an indented lake on Route 120 near Fortree City" (*Scorched Slab*). | verified | Caves map: put its access on Route 120 near Fortree, in a small lake reached by Surf. |
| H7 | Shoal Cave mouth | `CAVERN_ACCESS` targets the town, so it opens on Mossdeep's edge with a road. | On Route 125, a water route: Surf north-west past two islands to a shallow area (*Shoal Cave*, *Hoenn Route 125*). | verified | Caves map: access from the Route 125 sea route, on its own islet north-west of Mossdeep, with no road. |
| H8 | Sky Pillar | The structure stands at `[41,52]`, south of Route 129–131, but its approach route goes north from the route. | "Located on the northern edge of Route 131" (*Sky Pillar*, *Hoenn Route 131*). | verified | Places map: give Sky Pillar a spot north of Route 131 at the end of its approach, with enough open water for `SEA_STRUCTURES` clearance. |
| H9 | Granite Cave mouth | On Dewford's north edge (`CAVERN_ACCESS` target is the town). | "Northwest of Dewford Town, with its only entrance on Route 106" (*Granite Cave*). | verified (minor) | Caves map: access from the Route 106 beach on Dewford Island, west of town. |
| H10 | New Mauville | Entrance passage with a road from Route 110. | "Can only be reached by Surfing east from Route 110 under the Seaside Cycling Road to a small island" (*New Mauville*). | verified (minor) | Caves map: access from the water east of Route 110, with no road. |
| H11 | Route 110 Seaside Cycling Road | Plain land road. | Route 110 is "home to the Seaside Cycling Road" (*Hoenn Route 110*). | likely (minor) | Routes map: optionally make a bridge stretch along Route 110 for the Cycling Road. |
| H12 | Eastern Hoenn spacing | Mossdeep, Sootopolis and Ever Grande sit about 1–2 units further east than the ORAS town map's proportions suggest. | ORAS town map (schematic). | unsure | None until checked against the RSE map. |

## Sinnoh

| # | Item | Ours | Games (source) | Confidence | Suggested map change |
|---|---|---|---|---|---|
| S1 | Victory Road | A cavern under the League island (rows 33–41). Its only passage climbs north-west under the sea to a mouth at `[27,53]` in the Battle Zone's Resort Area, on another landmass. | Victory Road is entered at the top of the Route 223 waterfall, where there is a Pokémon Center; "at the back end is the Pokémon League". Its post-game back cavern opens east onto Route 224 (*Victory Road (Sinnoh)*, *Sinnoh Route 223*, *Sinnoh Route 224*). | verified | Caves map: pin Victory Road's front mouth to the south shore of the League island, where Route 223 lands, and a back mouth to Route 224. It must never leave the League island. |
| S2 | Route 223 to the League | `ROUTE_FIXES`: Surf, then a land stretch straight to the League. Victory Road is not on the route. | Route 223 → Pokémon Center and Victory Road entrance → through Victory Road → Pokémon League (*Sinnoh Route 223*, *Victory Road (Sinnoh)*). | verified | Routes map: Surf, then a short land stretch (Pokémon Center), then a Victory Road tunnel stretch ending at the League. |
| S3 | Route 224 | Missing. Only the "Route 224 white rock" landmark, in open sea at `[24,67]` north-east of the League island. | "A narrow peninsula on the same island as Victory Road, stretching to the east", reached from Victory Road's back cavern; the white rock is at its end (*Sinnoh Route 224*). | verified | Biome and routes maps: add an eastward peninsula on the League island, with Route 224 as land from Victory Road's back mouth to the white rock. Move the landmark there. |
| S4 | Stark Mountain mouth | The cavern lies north of the Battle Zone (rows 9–17). Its passage runs about 10 tiles south to a mouth at `[26,53]`, by the Resort Area. | "Located in the north of the Battle Zone ... at the end of Route 227"; Route 227 "connects Stark Mountain and Route 226" (*Stark Mountain*, *Sinnoh Route 227*). The earlier pass marked this unverified. | verified | Caves map: pin Stark Mountain's access to the north end of Route 227. |
| S5 | Routes 226–229 | One land line: Survival Area → east → north to Stark Mountain (227) → back south over the same tiles (228) → Resort Area. | Route 226 is a water route (Surf) that "connects the Survival Area, Route 227 and Route 228". Route 227 goes to Stark Mountain. Route 228 "connects Route 226 and Route 229". Route 229 leads to the Resort Area and Route 230 (*Sinnoh Route 226*–*229*). | verified | Routes map: Route 226 is Surf east from the Survival Area to a junction. From the junction, Route 227 is land north to Stark Mountain and Route 228 is land south (desert), then Route 229 to the Resort Area. No shared tiles. |
| S6 | Routes 207 and 208 | One 12-tile tunnel from Oreburgh's edge to Hearthome's edge. The Mt. Coronet cavern's footprint (columns 24–34) reaches Oreburgh (columns 23–26). | Route 207 runs from Route 206 and Oreburgh to Mt. Coronet: land, with a slope and tall grass. Route 208 "starts out from the west, by exiting Mount Coronet" and goes east over bridges to Hearthome (*Sinnoh Route 207*, *Sinnoh Route 208*). | verified | Routes map: Route 207 land from Oreburgh east to Coronet's west mouth; a Coronet tunnel stretch; Route 208 land into Hearthome. The caves map may need Coronet's south footprint narrowed so Route 207 has open ground. |
| S7 | Route 211 | All tunnel (`[33,28]→[33,32]`) from Eterna to Celestic. | "Divided into two different segments by Mount Coronet": the west part runs from Eterna through tall grass and over a long bridge to Coronet's entrance (*Sinnoh Route 211*). | verified | Routes map: Route 211 west is land from Eterna, then a Coronet tunnel, then Route 211 east is land into Celestic. This may need Eterna and Celestic further apart (source x 3.3 and 4.8). |
| S8 | Route 203 / Oreburgh Gate | All of Route 203 is the cave (3 tiles, `[52,20]→[52,22]`). Jubilife and Oreburgh are only 3 tiles apart. | Route 203 is a land route; the Oreburgh Gate is "a small cave ... on the west side of Oreburgh City, separating it from Route 203" (*Oreburgh Gate*). | verified | Places and routes maps: move Oreburgh east, or Jubilife west, so Route 203 has a land stretch, and keep Oreburgh Gate as only its last stretch. |
| S9 | Route 206's south end | Ends at Oreburgh's north edge. | Route 206 connects "Eterna City and Route 207" (*Sinnoh Route 206*). | verified (minor) | Routes map: end Route 206 on Route 207, east of Oreburgh. |
| S10 | Lake caverns (Verity, Valor, Acuity) | Entrance passages lead to shore roads. Acuity's is a 5-tile road out to Route 217 (`[16,33]`). | Each lake has a cave "at the center of the lake" (*Verity Cavern*, *Valor Cavern*, *Acuity Cavern*). | likely | Caves map: open each cavern on an islet in the middle of its lake, reached by Surf, with no road. |
| S11 | Route 215 junction | Route 215 branches at Solaceon's north edge. | Route 210 runs north from Solaceon through tall grass; the Café Cabin "stands near the Route 215 junction" (*Sinnoh Route 210*). | likely (minor) | Routes map: move the 210/215 junction a few tiles north of Solaceon. |

## Unova

| # | Item | Ours | Games (source) | Confidence | Suggested map change |
|---|---|---|---|---|---|
| U1 | Seaside Cave mouth | No `CAVERN_ACCESS` entry, so the mouth fell back to Humilau (`[16,66]`, with a road). | "Located between Route 21 and Undella Bay", reached by Surf (*Seaside Cave*, *Unova Route 21*). | verified | Caves map: access from the south end of the Route 21 sea and from Undella Bay, with no road. |
| U2 | Clay Tunnel | One mouth, by Driftveil. | "Connects Driftveil City with Twist Mountain and also provides access to Mistralton Cave and Underground Ruins" (*Clay Tunnel*). The B2W2 town map draws it as a dotted line north from Driftveil. The earlier pass marked this unverified. | verified | Caves map: keep the Driftveil access. Join the Clay Tunnel cavern to Twist Mountain at its north end, and to Mistralton Cave at its west end. |
| U3 | Giant Chasm access | One mouth, on Route 12–13. | Route 22 "connect[s] Humilau City to the Giant Chasm"; Route 23 connects it to Victory Road. Route 13 "also gives access to the Giant Chasm" (*Unova Route 22*, *Unova Route 23*, *Unova Route 13*). | likely | Caves map: add a second access on the Route 22–23 line. |
| U4 | Route 10 (Black/White) | Missing. The League is reached only by Route 22–23. | Route 10 connects "Opelucid City to Victory Road" in Black/White and is sealed in Black 2/White 2 (*Unova Route 10*). | unsure (which game) | If the map follows Black/White here too, add Route 10 as land from Opelucid north-east to Victory Road. Otherwise leave it. |
| U5 | Route 18 | Route 17–18 is all Surf. | Route 17 is a water route from Route 1, with the P2 Laboratory on its north part. Route 18 is a land route of plateaus (*Unova Route 17*, *Unova Route 18*). | verified (minor) | Routes map: add Route 18 as a land stretch at the end of the Route 17 sea. |
| U6 | Tubeline, Village and Driftveil bridges | Routes 8–9, 11 and 5 are each one bridge-mode road. | Route 8 (marsh) → Tubeline Bridge → Route 9. Route 11 → Village Bridge → Route 12. Route 5 → Driftveil Drawbridge → Driftveil (*Tubeline Bridge*, *Village Bridge*, *Driftveil Drawbridge*). | likely (minor) | Routes map: split each into land, bridge, land. Also, "Route 12–13" starts at Lacunosa, so its Route 12 part is actually Route 13; Route 12 lies west of Lacunosa. |
| U7 | Mistralton Cave | Entrance passage with a road from Route 6. | "Accessed by using Surf from Route 6" (*Mistralton Cave*). | verified (minor) | Caves map: access by water from Route 6, with no road. |

## The earlier pass ([route-map-fidelity.md](route-map-fidelity.md)), rechecked

| Claim | Check |
|---|---|
| Cerulean Cave: "beside Cerulean, Route 24 water" | Partly right. The page says the north-west corner of Cerulean City; our mouth is on the north-east side (K4). |
| Seafoam Islands on Route 20 | Verified (*Seafoam Islands*, *Kanto Route 20*). |
| Tohjo Falls between Johto and Kanto on Route 27 | Verified (*Tohjo Falls*). |
| Underground Paths 5–6 and 7–8 | Not rechecked here. Route 7–8's east end is still open, as the earlier pass noted. |
| Dark Cave: "Route 31 by Violet, and Route 45" | Partly right. There are three openings (Route 31, north Route 45, south Route 46), and our second mouth is on Route 46 (J3). |
| Slowpoke Well in Azalea | Verified: "at the edge of Azalea Town" (*Slowpoke Well*). |
| Mt. Mortar on Route 42 | Verified: three entrances on Route 42 (*Mt. Mortar*). |
| Dragon's Den behind Blackthorn Gym | Verified: in Blackthorn City (*Dragon's Den*). |
| Mt. Silver at the end of Route 28 | Verified (*Johto Route 28* / *Route 28*). |
| Whirl Islands in Route 41 | Verified (*Whirl Islands*, *Johto Route 41*). |
| Granite Cave on Dewford Island | Verified, but its entrance is on Route 106, not in the town (H9). |
| Meteor Falls between Routes 114 and 115 | Verified, but it is the through-cave, not a side cave (H4). |
| Fiery Path on Route 112 | Verified, but it connects Route 112's two segments (H5). |
| Shoal Cave "off Mossdeep's Route 125" | On Route 125 by Surf, not at Mossdeep's edge (H7). |
| Seafloor Cavern under Route 128 | Verified (*Seafloor Cavern*). |
| New Mauville off Route 110 | Verified, by Surf (H10). |
| Scorched Slab off Route 120 | Verified, but our mouth is at the Lilycove end (H6). |
| Route 216 leaves Mt. Coronet's north exit | Verified: "connecting Mount Coronet and Route 217" (*Sinnoh Route 216*). |
| Wayward Cave under Cycling Road, Route 206 | Verified (*Wayward Cave*). |
| Maniac Tunnel on Route 214 | Verified (*Maniac Tunnel*, *Sinnoh Route 214*). |
| Turnback Cave at Sendoff Spring, off Route 214 | Verified (*Sendoff Spring*). |
| Iron Island by boat from Canalave | Verified: "only accessible via ship from Canalave City" (*Iron Island*). |
| Cave of Origin at Sootopolis's north end | Verified (*Cave of Origin*). |
| Relic Castle on Route 4 | Verified: in the Desert Resort, which connects to Route 4 (*Relic Castle*, *Desert Resort*). |
| Relic Passage: Castelia ↔ Driftveil | Verified (*Relic Passage*). |
| Mistralton Cave on Route 6 | Verified, by Surf (U7). |
| Giant Chasm on Route 13 | Verified; also on Route 22–23 in Black 2/White 2 (U3). |
| Twist Mountain between Route 7 and Icirrus | Verified (*Twist Mountain*, *Unova Route 7*). |
| Route 116 overland, then Rusturf Tunnel | Consistent with *Hoenn Route 116* and *Rusturf Tunnel*. |
| *Unverified:* Sinnoh Victory Road's back exit | Now verified: the back cavern leads east to Route 224 on the League island. We have no Route 224, and the front mouth is wrong (S1–S3). |
| *Unverified:* Stark Mountain at the end of Route 227 | Now verified: it is, and our mouth is not (S4, S5). |
| *Unverified:* Clay Tunnel north of Driftveil | Now verified: it runs from Driftveil to Twist Mountain (U2). |
| Route 44: "minimal stretch before Ice Path" | Ours has no land stretch at all (J2). |
