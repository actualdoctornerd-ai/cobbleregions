# Points-of-interest audit (November 2026)

Research and proposal only: no code, converter table or `regions/` file was changed. For each town and the main sites
outside towns in Kanto, Johto, Hoenn, Sinnoh and Unova, this lists the features the games give it, what Cobble Regions has
there now, and a proposed structure and placement mechanism.

Earlier work is not repeated: legendary sites, ruins and cave dressing (`docs/research/ruins-and-landmarks-proposal.md`), ports,
piers and lighthouses (`docs/research/ports-and-coastal-towns.md`), town looks (`docs/research/city-styles-proposal.md`) and big-city plots
(`docs/research/city-layouts.md`) are taken as settled and only referenced.

**Sources for Cobble Regions' state:** `tools/convert_atlas.py` tables (`GYMS`, `TOWN_BUILDINGS`, `STORY_BUILDINGS`,
`STORY_LANDMARKS`, `RUINS`, `LEGENDARY`, `LEGENDARY_MOVES`, `CAVERN_STRUCTURES`, `CAVERN_REPLACED`, `PORT_TOWNS`,
`LANDMARK_PADS`, `VILLAGE_STYLE`, `BIG_CITIES`, the dead-end destinations), `regions/atlas/*.places.json`,
`regions/atlas/conversion-report.md`, the packaged city builds in `src/main/resources/data/cobbleregions/cities/*.json`,
`world/CobbleRegionsState.java` and `mixin/ChunkGeneratorMixin.java`.

**Sources for the pack:** every `data/*/worldgen/structure/*.json`, `worldgen/template_pool/*.json` and `.nbt` size
header in the COBBLEVERSE instance's `mods/*.jar`, `datapacks/*.zip` and `datapacks/extra/*.zip` (411 structure ids,
read only).

**Sources for the games:** Bulbapedia town, route and building pages and Serebii's Pokéarth maps (links in each region
section). Bulbapedia refused automated page fetches (HTTP 403), so the game facts come from search-result summaries
(Driftveil's Cold Storage and PWT, Route 212's Pokémon Mansion) and from my own knowledge of the games. Everything is
checked against the remakes where they differ (FRLG/LGPE, HGSS, ORAS, Platinum/BDSP, B2W2).

## 1. Status key and counts

- **placed**: a structure or Cobble Regions build that matches the feature (an exact pack structure, a CCS town piece that is
  always generated, a Cobble Regions pier or lighthouse, or a city-build plot that is built, such as the department store).
- **stand-in**: something placed there that only approximates the feature (a ruin for a mansion, a habitat cluster for
  a Safari Zone, a biome, a lowrise kit building with the right name).
- **missing**: nothing there. This includes city-build plots that are still `placeholder` parks, and CCS pieces that
  are only *allowed* in the town's jigsaw pool (`limit 1`), not forced.

Priority: **A** = iconic, makes a town or region recognisable, clearly missing; **B** = good to have; **C** = minor.

| Region | Features checked | placed | stand-in | missing | A | B | C |
|---|---|---|---|---|---|---|---|
| Kanto | 43 | 23 | 6 | 14 | 3 | 7 | 9 |
| Johto | 37 | 11 | 12 | 14 | 2 | 6 | 7 |
| Hoenn | 55 | 17 | 15 | 23 | 7 | 10 | 6 |
| Sinnoh | 50 | 16 | 10 | 24 | 6 | 11 | 8 |
| Unova | 54 | 3 | 18 | 33 | 10 | 15 | 10 |
| **Total** | **239** | **70** | **61** | **108** | **28** | **49** | **40** |

Counted by script from the region tables below (one row per feature or grouped site; a row marked
"placed / stand-in" counts by its first status). Priorities count every row that proposes a change, including a few
placed or stand-in rows that need protection or an upgrade; 28 A rows = the 23 lines of section 9 with the six A-priority
Unova gyms counted separately.

## 2. Findings that cut across regions

1. **City builds drop their story buildings.** `CobbleRegionsState` places only the gym (and a Mart if the build has none)
   for a town with a city build ("landmark placeholder plots stay plots for now"). The other `inserts` are marked placed,
   so their random copies are banned, but are never generated. So **Goldenrod's Radio Tower
   (`cobbleverse:rocket_radio_tower`), Saffron's Silph Co. (`cobbleverse:team_rocket_tower`) and Veilstone's Team Galactic
   HQ (`cobbleverse:team_galactic_hq`) are currently in no world.** The conversion report still says "swapped into the
   village". This is the single biggest gap and needs mechanism **M1** below.
2. **Professor labs.** Only Oak's (forced in `ccs:pallet`) exists. Elm (New Bark), Birch (Littleroot), Rowan (Sandgem)
   and Juniper (Nuvema) are missing. CCS has two lab templates that can stand in (mechanism **M2**).
3. **Museums.** Pewter's (`ccs:houses/pewter/2x2/museum`) is only *allowed* in `ccs:pewter` (`limit 1`, weight 100 out of
   five 2x2 pieces), so many worlds have none. Slateport's Oceanic Museum, Lilycove's Museum, Oreburgh's Mining Museum,
   Canalave's Library and Nacrene's Museum are all missing. One wrapped CCS museum can stand in for all (reuse is fine:
   not legendary or story).
4. **Unova has no gyms and no League.** The pack has no Unova gym or League structures, and copies of other regions'
   gyms or leagues are not allowed. Eight gym towns and the League are the largest block of A gaps. The pack has no
   arena building; `cobblemon:ruins/meteor_battleground_ruins` (33 x 15 x 33 lower floor, three tiers) is the only
   "battle ground" and reads as a ruin.
5. **Contest halls, Game Corners, Day Cares, Battle Frontiers.** None exists as a structure id. CCS has a Game Corner
   (`celadon/2x2/game_center`) and a Day Care (`cerulean/2x2/day_care`) template; contest halls and battle facilities
   need Cobble Regions-built or city-kit buildings.
6. **Many CCS Kanto landmarks are already in the CCS towns**, which earlier docs did not credit: Oak's Lab (Pallet,
   forced), the Pokémon Tower and a graveyard (Lavender, both forced), Cinnabar Lab (forced), the Cerulean Cave mouth
   (Cerulean, forced 33 x 48 x 22 piece), Celadon Department Store and Silph Co. (forced, but only in the `ccs:celadon` /
   `ccs:saffron` towns, which Cobble Regions no longer uses because both are city builds). Note: `PROTECTED` in
   `ChunkGeneratorMixin` covers `/lab`, `museum` and `game_center` but not `tower`, `graveyard`, `cave` or `day_care`, so
   `clipToTown` can cut the Pokémon Tower or the Cerulean Cave piece when it reaches past the town edge.

## 3. Placement mechanisms

Existing (no code needed, only table entries):

| Mechanism | What it does | Notes |
|---|---|---|
| `TOWN_BUILDINGS[town]` | Swapped into the town's village like a gym | Any structure id, including Cobble Regions wrappers (M2). Not honoured for city builds (M1). |
| `STORY_LANDMARKS[id] = (town, name, (dx, dy))` | Beside a town, on a levelled pad | Banned from random spawning (story ids). |
| `RUINS` entry | `at`: `point`, `landmark`, `legendary`, `town` (dx, dy), `structure`, `route_end`; `mode`: land, island, water; `cluster`; anchor `ground`, `buried`, `seabed`, `sea`, `pad` | Non-legendary stand-ins, reusable. |
| `CAVERN_STRUCTURES` / `CAVERN_REPLACED` | Structure on a cavern floor / buried in its place | Roof grows with `STRUCTURE_HEIGHT`. |
| `PORT_TOWNS` | Pier, harbour basin, moored boat, Cobble Regions lighthouse | `gen/PortDecorator`. |
| City layout `specials[]` plot | A named plot in the packaged city build | Only the gym plot and Mart/department-store plots are built; others are placeholder parks. |
| `LEAGUES[(region, landmark)]` | League on a pad, turned to its approach | |

New mechanisms proposed:

| Id | Mechanism | Needed for | Size of change |
|---|---|---|---|
| **M1** | **City special plot → structure.** In `Cities`/`CobbleRegionsState`, place a special's `structure` (a pack id or a wrapper) on its plot, turned with the city, exactly as the gym plot is placed now; fall back to standing it beside the city like `outsideGym` when the plot is too small. Also route a city town's non-gym `inserts` (story buildings) to the special whose `structure` matches. | Radio Tower, Silph Co. (Rocket tower), Galactic HQ; then Celadon/Goldenrod/Veilstone Game Corners, Saffron Dojo, Slateport/Lilycove museums, Jubilife/Hearthome/Lilycove/Slateport contest-hall or TV stand-ins | Small: the gym path already does it |
| **M2** | **Wrapper structures for single CCS templates**, in Cobble Regions' own datapack, the way `cobbleregions:pokecenter` wraps `bca:default/one_off/pokecenter` (a one-element `template_pool` + a `minecraft:jigsaw` structure of size 1). Use `pool_aliases` to empty the CCS NPC jigsaws where a named NPC would be wrong (the Pallet lab spawns Professor Oak through `ccs:npc` jigsaws). | Labs, museums, Day Care, Game Corner, Dojo, Fan Club, containers | Data files only |
| **M3** | **Standalone Cobble Regions lighthouse** (`PortDecorator`'s tower) at a landmark or island, without a pier | Liberty Garden (Unova) | Small |
| **M4** | **Protect more CCS landmark pieces** from `clipToTown`: add `tower`, `graveyard`, `cave`, `day_care`, `fan_club`, `dojo`, `silph` to `PROTECTED` | Lavender's Pokémon Tower, Cerulean Cave mouth | One line |
| **M5** | **Cobble Regions-built set pieces** (no pack equivalent): Ferris wheel, rocket gantry, cable car, hot-spring pool, solar walkway, airport runway, drawbridge/canal | Nimbasa, Mossdeep, Mt. Chimney, Lavaridge, Sunyshore, Mistralton, Canalave | Larger; one at a time |

Proposed wrappers (M2). Each template was found in `Cobblemon Cities & Structures-1.0.19.jar`; sizes from the `.nbt`
header (W x H x D). The wrapper ids themselves do not exist yet.

| Proposed wrapper | Template | Size | Stands in for |
|---|---|---|---|
| `cobbleregions:lab` | `ccs:houses/pallet/2x2/lab` (alias its Oak NPC jigsaw to empty) | 22 x 33 x 22 | Elm, Birch, Rowan, Juniper labs |
| `cobbleregions:lab_small` | `ccs:houses/cinnabar/2x2/lab` | 22 x 15 x 22 | Alternative lab; Devon/Space Center annex, P2-style labs |
| `cobbleregions:museum` | `ccs:houses/pewter/2x2/museum` | 22 x 22 x 22 | Pewter (forced), Oceanic, Lilycove, Oreburgh Mining, Nacrene museums, Canalave Library |
| `cobbleregions:day_care` | `ccs:houses/cerulean/2x2/day_care` | 22 x 22 x 22 | Route 5, Route 34, Route 117, Solaceon, Route 3 (B2W2) Day Cares |
| `cobbleregions:game_corner` | `ccs:houses/celadon/2x2/game_center` | 22 x 25 x 22 | Celadon, Goldenrod, Mauville (RSE), Veilstone Game Corners |
| `cobbleregions:dojo` | `ccs:houses/saffron/2x2/dojo` | 22 x 15 x 22 | Saffron Fighting Dojo |
| `cobbleregions:fan_club` | `ccs:houses/vermilion/2x1/fan_club` | 22 x 15 x 11 | Pokémon Fan Clubs (Vermilion, Slateport, Hearthome, Icirrus) |
| `cobbleregions:dept_store` | `ccs:houses/celadon/3x2/department_store` | 33 x 33 x 22 | Celadon (the kit dept_mart already stands there) |
| `cobbleregions:silph_co` | `ccs:houses/saffron/3x2/silph_co` | 33 x 22 x 44 | Silph Co. if the Rocket tower is too tall or kept for the story |
| `cobbleregions:containers` | `ccs:houses/vermilion/2x2/containers` | 22 x 20 x 22 | Driftveil Cold Storage, Virbank Complex, Slateport docks |
| `cobbleregions:pokemon_tower` | `ccs:houses/lavender/2x2/tower` | 22 x 48 x 22 | Lost Tower (Route 209), Celestial Tower |

Other pack structures proposed below, all confirmed present as structure ids: `terralith:valley_lodge` (29 x 19 x 19
wooden lodge: manors, motels, villas), `repurposed_structures:mansion_oak`, `mansion_birch`, `mansion_taiga`,
`mansion_jungle` (unused so far), `repurposed_structures:mineshaft_stone`, `terralith:underground/mining_outpost`,
`terralith:desert_outpost` (25 x 16 x 27), `cobblemon:ruins/meteor_battleground_ruins`,
`cobblemon:habitats/{flowerbed_clearing, pinkflowerbed_clearing, sunflowerbed_clearing, berry_patch, zen_garden,
snowy_thermal_vents, thermal_crevices, freshwater_pond, desert_oasis}`, `cobblemon:ruins/submerged_forge_ruins`,
`repurposed_structures:temple_ocean`, `minecraft:ocean_ruin_warm` (vanilla), `mega_showdown:observatory`,
`ccs:indigo_plateau`.

## 4. Kanto

Sources: [Pallet Town](https://bulbapedia.bulbagarden.net/wiki/Pallet_Town), [Viridian City](https://bulbapedia.bulbagarden.net/wiki/Viridian_City),
[Pewter City](https://bulbapedia.bulbagarden.net/wiki/Pewter_City), [Cerulean City](https://bulbapedia.bulbagarden.net/wiki/Cerulean_City),
[Vermilion City](https://bulbapedia.bulbagarden.net/wiki/Vermilion_City), [Lavender Town](https://bulbapedia.bulbagarden.net/wiki/Lavender_Town),
[Celadon City](https://bulbapedia.bulbagarden.net/wiki/Celadon_City), [Saffron City](https://bulbapedia.bulbagarden.net/wiki/Saffron_City),
[Fuchsia City](https://bulbapedia.bulbagarden.net/wiki/Fuchsia_City), [Cinnabar Island](https://bulbapedia.bulbagarden.net/wiki/Cinnabar_Island),
[Kanto Route 5 / Day Care](https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_5), [Cycling Road](https://bulbapedia.bulbagarden.net/wiki/Cycling_Road),
[Serebii Pokéarth Kanto](https://www.serebii.net/pokearth/kanto/).

| Town / area | Feature | In the games | Cobble Regions now | Proposal (structure id; mechanism) | Pri |
|---|---|---|---|---|---|
| Pallet | Oak's Lab | Professor Oak's lab, the town's biggest building | **placed**: `ccs:houses/pallet/2x2/lab`, forced in `ccs:pallet` | Keep | — |
| Pallet | Player's / rival's houses | Two houses | **placed**: `cobbleverse:ash` (TOWN_BUILDINGS) + CCS `mom`/`daisy` houses | Keep | — |
| Viridian | Gym | Giovanni's gym | **placed**: `cobbleverse:giovanni` | Keep | — |
| Viridian | Trainer House (HGSS) / school | Battle house by the Center | **missing** | `ccs:houses/2x1/battlepad` already in the pool; nothing more | C |
| Viridian | Viridian Forest | Dense forest maze north | **stand-in**: route biome | Keep | — |
| Pewter | Museum of Science | Fossils, space shuttle annex | **missing** (CCS piece only allowed, `limit 1`) | `cobbleregions:museum` (M2); TOWN_BUILDINGS | A |
| Pewter | Gym | Brock | **placed**: `cobbleverse:brock` | Keep | — |
| Cerulean | Gym | Misty's pool gym | **placed**: `cobbleverse:misty` | Keep | — |
| Cerulean | Bike Shop | Famous bike shop | **missing** | Leave to village houses | C |
| Cerulean | Cerulean Cave mouth | Cave beside town | **placed**: `ccs:houses/cerulean/3x2/cave` (forced) + cavern with `mossy_oubliette_ruins` | Protect the piece from clipping (M4) | B |
| Route 5 | Day Care | Day-Care Man's house (FRLG Route 5; CCS puts it in Cerulean) | **missing** (CCS piece only allowed) | `cobbleregions:day_care` (M2); RUINS `('town', 'Cerulean', (0, 1))` | B |
| Route 24-25 | Nugget Bridge | Bridge over water | **placed**: bridge route | Keep | — |
| Route 25 | Bill's Sea Cottage | Cottage at the cape | **stand-in**: `terralith:witch_hut` (route end) | Keep, or `terralith:valley_lodge` (29 x 19 x 19) for a real cottage | C |
| Vermilion | Harbor + S.S. Anne | Port, cruise ship | **placed**: pier + `ccs:ss_anne` | Keep | — |
| Vermilion | Gym | Lt. Surge | **placed**: `cobbleverse:ltsurge` | Keep | — |
| Vermilion | Pokémon Fan Club | Chairman's club | **missing** (CCS piece only allowed) | `cobbleregions:fan_club` (M2); TOWN_BUILDINGS | B |
| Route 11/Diglett's | Diglett's Cave | Long tunnel | **placed**: cave tunnel | Keep | — |
| Route 10 | Power Plant | Abandoned plant, Zapdos | **stand-in**: `cobbleverse:legendary/zapdos` | Keep (legendary matters more) | — |
| Route 10 | Rock Tunnel + Pokémon Center | Dark cave with a Center at its mouth | **placed**: cave | Optional `cobbleregions:pokecenter` at the cave mouth (RUINS `point`) | C |
| Lavender | Pokémon Tower | Graveyard tower | **placed**: `ccs:houses/lavender/2x2/tower` (forced) + **stand-in** `crown_cemetery` beside | Protect the tower piece (M4); keep the cemetery as the graves | B |
| Lavender | Volunteer House | Mr. Fuji's house | **missing** (CCS piece only allowed) | Leave | C |
| Lavender | Kanto Radio Tower (HGSS) | Tall radio mast | **missing** | City-kit tower is overkill for a 4-tile town; skip | C |
| Celadon | Department Store | 6-storey store | **placed**: city dept_mart plot (7 floors, 10 merchants) | Keep | — |
| Celadon | Game Corner + Rocket Hideout | Slot hall with 4-floor hideout under it | **missing**: placeholder plot (meadow) | `cobbleregions:game_corner` (M2) on special S4 (M1) | A |
| Celadon | Gym (garden) | Erika's greenhouse gym | **placed**: `cobbleverse:erika` | Keep | — |
| Celadon | Celadon Mansion | Condominiums | **missing**: placeholder park | City kit apartments on S2 (M1 + kit) | C |
| Celadon | Hotel, restaurant | | **stand-in**: kit hotel and cafe lowrise | Keep | — |
| Saffron | Silph Co. | 11-floor HQ in the centre | **missing**: placeholder court; `cobbleverse:team_rocket_tower` dropped by the city build | `cobbleverse:team_rocket_tower` (30 x 22, 60 tall) on S1 (M1) | A |
| Saffron | Fighting Dojo | Dojo beside the gym | **missing**: placeholder fountain | `cobbleregions:dojo` (M2) on S3 (M1) | B |
| Saffron | Gym | Sabrina | **placed**: `cobbleverse:sabrina` on the gym plot | Keep | — |
| Saffron | Magnet Train station (HGSS) | Station NW | **missing**: placeholder court | Cobble Regions-built station (M5) | C |
| Fuchsia | Safari Zone | Fenced reserve, rest houses | **stand-in**: habitat cluster | Keep | — |
| Fuchsia | Safari Zone gate / Warden's house | Gate building on the town's north edge | **missing** | `ccs:houses/fuchsia/2x1/torii` is already in the town pool; nothing more | C |
| Fuchsia | Gym | Koga | **placed** | Keep | — |
| Routes 16-18 | Cycling Road + gates | Long downhill road, gatehouses | **placed**: route along the coast; **missing** gatehouses | Cobble Regions gatehouse (city gate piece) at each end (M5) | B |
| Route 12 | Silence Bridge | Boardwalk over the sea | **placed**: bridge route | Keep | — |
| Cinnabar | Pokémon Lab | Fossil revival lab | **placed**: `ccs:houses/cinnabar/2x2/lab` (forced) | Keep | — |
| Cinnabar | Pokémon Mansion | Burnt research mansion | **stand-in**: `cobblemon:ruins/deserted_town_center_ruins` | Keep (island too small for a mansion) | — |
| Cinnabar | Gym, Seagallop dock | Volcano gym; ferry | **placed** | Keep | — |
| Seafoam | Seafoam Islands | Ice caves | **placed**: cavern + `snowy_grotto` | Keep | — |
| Indigo | Indigo Plateau | League | **placed**: `cobbleverse:kanto_league` (+ Johto League link) | Keep | — |
| South sea | Mt. Ember, Birth Island | Sevii volcano, Deoxys islet | **placed** | Keep | — |
| Viridian / Route 22 | Pokémon League Gate | Badge-check gatehouse before Victory Road | **missing** | Cobble Regions gatehouse (M5) | B |

## 5. Johto

Sources: [New Bark Town](https://bulbapedia.bulbagarden.net/wiki/New_Bark_Town), [Violet City](https://bulbapedia.bulbagarden.net/wiki/Violet_City),
[Azalea Town](https://bulbapedia.bulbagarden.net/wiki/Azalea_Town), [Goldenrod City](https://bulbapedia.bulbagarden.net/wiki/Goldenrod_City),
[Ecruteak City](https://bulbapedia.bulbagarden.net/wiki/Ecruteak_City), [Olivine City](https://bulbapedia.bulbagarden.net/wiki/Olivine_City),
[Cianwood City](https://bulbapedia.bulbagarden.net/wiki/Cianwood_City), [Mahogany Town](https://bulbapedia.bulbagarden.net/wiki/Mahogany_Town),
[Blackthorn City](https://bulbapedia.bulbagarden.net/wiki/Blackthorn_City), [Battle Frontier (Generation IV)](https://bulbapedia.bulbagarden.net/wiki/Battle_Frontier_(Generation_IV)),
[Pokéathlon Dome](https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9athlon_Dome), [Moomoo Farm](https://bulbapedia.bulbagarden.net/wiki/Moomoo_Farm),
[Mr. Pokémon's house](https://bulbapedia.bulbagarden.net/wiki/Johto_Route_30), [Serebii Pokéarth Johto](https://www.serebii.net/pokearth/johto/).

| Town / area | Feature | In the games | Cobble Regions now | Proposal (structure id; mechanism) | Pri |
|---|---|---|---|---|---|
| New Bark | Elm's Lab | Professor Elm's lab, start of the game | **missing** | `cobbleregions:lab` (M2); TOWN_BUILDINGS `New Bark` | A |
| New Bark | Player's house, windmills | Windy seaside town | **stand-in**: BCA village | Keep | — |
| Cherrygrove | Guide Gent's house, beach | Small coastal town | **stand-in**: CTOV beach village | Keep | — |
| Route 30 | Mr. Pokémon's house | Cottage at the north end of Route 30 (egg errand) | **missing** | `terralith:valley_lodge`; RUINS `('town', 'Cherrygrove', (0, -2))` or a `point` on Route 30 | B |
| Violet | Sprout Tower | Wooden pagoda | **stand-in**: `terralith:mage_tower_autumn` | Keep | — |
| Violet | Earl's Pokémon Academy | School | **missing** | Leave to the village (no school template) | C |
| Route 32/36 | Ruins of Alph | Chambers, research centre | **stand-in**: trail ruins + henge cluster + cavern dig site | Keep | — |
| Azalea | Slowpoke Well | Well cave | **placed**: cavern | Keep | — |
| Azalea | Kurt's house, charcoal kiln | Apricorn ball maker | **stand-in**: bamboo village | Keep | — |
| Ilex Forest | Shrine | Celebi shrine | **placed**: `cobbleverse:celebi_shrine` | Keep | — |
| Goldenrod | Radio Tower | Tower taken over by Rocket | **missing**: dropped by the city build (special S1 is a placeholder playground) | `cobbleverse:rocket_radio_tower` on S1 (M1) | A |
| Goldenrod | Department Store | 6-floor store | **placed**: dept_mart plot | Keep | — |
| Goldenrod | Game Corner | Slot hall | **missing**: placeholder pond | `cobbleregions:game_corner` on S8 (M2 + M1) | B |
| Goldenrod | Magnet Train station | Station to Saffron | **missing**: placeholder | Cobble Regions station (M5) | C |
| Goldenrod | Global Terminal (HGSS) | GTS building | **missing**: placeholder court | City kit civic/glass building on S2 | C |
| Goldenrod | Underground | Shops under the city | **missing**: placeholder meadows | Stair huts (M5); low value | C |
| Goldenrod | Bike Shop, Flower Shop, Name Rater | Small shops | **stand-in**: lowrise kit / placeholders | Keep | — |
| Route 34 | Day Care | Day-Care couple's house and yard | **missing** | `cobbleregions:day_care`; RUINS `('town', 'Goldenrod', (0, 1))` | B |
| Route 35 | National Park | Large flower park, Bug-Catching Contest | **stand-in**: `flowerbed_clearing` | Add a cluster: `pinkflowerbed_clearing`, `sunflowerbed_clearing`, `freshwater_pond` (RUINS `cluster`) | B |
| Route 35 | Pokéathlon Dome (HGSS) | Big domed stadium | **missing** | Stand-in `cobblemon:ruins/meteor_battleground_ruins` reads as a ruin; better a Cobble Regions dome (M5) | C |
| Ecruteak | Bell Tower, Burned Tower | Pagoda; burnt tower | **placed**: `cobbleverse:bell_tower`, `burned_tower` | Keep | — |
| Ecruteak | Dance Theater | Kimono Girls' theatre | **missing** | No template; leave | C |
| Route 39 | Moomoo Farm | Barn and Miltank pasture | **missing** | RUINS `('town', 'Olivine', (0, -1))`: `terralith:valley_lodge` + cluster `cobblemon:habitats/berry_patch` | B |
| Olivine | Glitter Lighthouse | Tall lighthouse, sick Ampharos | **placed**: Glitter Lighthouse set piece (`setpieces/olivine_glitter_lighthouse`, gen/SetPieces via PortDecorator, shore W end) | Keep | — |
| Olivine | Harbor, S.S. Aqua | Ferry to Vermilion | **placed**: pier + moored boat | Keep | — |
| Route 40 | Battle Frontier (HGSS) / Battle Tower | Battle complex west of Olivine | **missing** | `cobblemon:ruins/meteor_battleground_ruins` on an island off Route 40 (RUINS `point`, `island`) as a stand-in, or Cobble Regions-built (M5) | B |
| Cianwood | Pharmacy, beach, Cliff Edge Gate | Seaside city | **stand-in**: beach village + pier | Keep | — |
| Whirl Islands | Lugia's islands | | **placed**: `cobbleverse:whirl_island` | Keep | — |
| Route 47-48 | Safari Zone + gate, Embedded Tower | HGSS | **stand-in**: habitat cluster, `old_garden_ruins` gate, `mage_tower_winter` | Keep | — |
| Mahogany | Rocket Hideout | Base under a shop | **stand-in**: `hidden_bunker_ruins` beside the town | Keep | — |
| Lake of Rage | Lake, Lance, Gyarados | | **placed**: lake + lookout | Keep | — |
| Route 42 | Mt. Mortar | Cave | **placed**: cavern | Keep | — |
| Blackthorn | Dragon's Den + shrine | Cave lake shrine | **stand-in**: cavern + `ancient_dais_ruins` | Keep | — |
| Route 44-45 | Ice Path | Ice cave | **placed**: cave | Keep | — |
| Mt. Silver | Summit, Pokémon Center | Red's summit | **stand-in**: Articuno site at the summit | Keep | — |
| Mt. Silver | Pokémon Center at the foot | Center by Route 28 | **missing** | `cobbleregions:pokecenter`; RUINS `route_end` of Route 28 (the other end) | C |
| Tohjo Falls | Falls cave | | **placed**: cavern + shrine | Keep | — |

## 6. Hoenn

Sources: [Littleroot Town](https://bulbapedia.bulbagarden.net/wiki/Littleroot_Town), [Rustboro City](https://bulbapedia.bulbagarden.net/wiki/Rustboro_City),
[Slateport City](https://bulbapedia.bulbagarden.net/wiki/Slateport_City), [Mauville City](https://bulbapedia.bulbagarden.net/wiki/Mauville_City),
[Lavaridge Town](https://bulbapedia.bulbagarden.net/wiki/Lavaridge_Town), [Fallarbor Town](https://bulbapedia.bulbagarden.net/wiki/Fallarbor_Town),
[Lilycove City](https://bulbapedia.bulbagarden.net/wiki/Lilycove_City), [Mossdeep City](https://bulbapedia.bulbagarden.net/wiki/Mossdeep_City),
[Mossdeep Space Center](https://bulbapedia.bulbagarden.net/wiki/Mossdeep_Space_Center), [Trick House](https://bulbapedia.bulbagarden.net/wiki/Trick_House),
[Hoenn Safari Zone](https://bulbapedia.bulbagarden.net/wiki/Safari_Zone_(Hoenn)), [Battle Frontier (Generation III)](https://bulbapedia.bulbagarden.net/wiki/Battle_Frontier_(Generation_III)),
[Team Aqua Hideout](https://bulbapedia.bulbagarden.net/wiki/Team_Aqua_Hideout), [Magma Hideout](https://bulbapedia.bulbagarden.net/wiki/Magma_Hideout),
[Mt. Chimney](https://bulbapedia.bulbagarden.net/wiki/Mt._Chimney), [Serebii Pokéarth Hoenn](https://www.serebii.net/pokearth/hoenn/).

| Town / area | Feature | In the games | Cobble Regions now | Proposal (structure id; mechanism) | Pri |
|---|---|---|---|---|---|
| Littleroot | Birch's Lab | Professor Birch's lab | **missing** | `cobbleregions:lab` (M2); TOWN_BUILDINGS `Littleroot` | A |
| Littleroot | Player's / rival's houses | | **stand-in**: BCA village | Keep | — |
| Oldale | Small town | | **stand-in**: BCA village | Keep | — |
| Petalburg | Gym | Norman | **placed** | Keep | — |
| Petalburg Woods | Forest | | **stand-in**: biome | Keep | — |
| Route 104 | Mr. Briney's cottage + Pretty Petal flower shop | Seaside cottage with a boat; flower shop | **missing** | `terralith:witch_hut` or `terralith:valley_lodge`; RUINS `('town', 'Petalburg', (-1, 0))`; flower shop: `cobblemon:habitats/flowerbed_clearing` in the same cluster | C |
| Rustboro | Devon Corporation | Glass HQ tower, the city's landmark | **missing**: placeholder (community park) | City kit office tower (kit B restyled) on S1 (M1 + kit) | A |
| Rustboro | Trainers' School, Cutter's house | | **stand-in**: lowrise kit | Keep | — |
| Rustboro | Gym | Roxanne | **placed**: `cobbleverse:petra` on the gym plot | Keep | — |
| Route 116 | Rusturf Tunnel | | **placed**: cave | Keep | — |
| Dewford | Gym, Granite Cave, Briney's dock | | **placed** | Keep | — |
| Slateport | Oceanic Museum | Two-floor sea museum | **missing**: placeholder meadow | `cobbleregions:museum` on S7 (M2 + M1) | A |
| Slateport | Stern's Shipyard | Shipyard building, S.S. Tidal | **missing**: placeholder lawn | `cobbleregions:containers` on S8 as dockside stand-in, or Cobble Regions slipway (M5) | B |
| Slateport | Contest Hall (ORAS) / Battle Tent (E) | | **missing**: placeholder | City kit civic building on S1 (M1) | B |
| Slateport | Market | Open-air stalls | **missing**: placeholder park | Market stalls (M5); low value | C |
| Slateport | Harbor | | **placed**: pier + boat | Keep | — |
| Slateport | Fan Club, Name Rater | | **stand-in**: lowrise | Keep | — |
| Route 110 | Trick House | Puzzle house | **missing** | `terralith:valley_lodge`; RUINS `('town', 'Slateport', (0, -1))` (Route 110 runs north from Slateport) | C |
| Route 110 | Seaside Cycling Road | Raised bike road over the sea | **missing** (route 110 is ordinary) | Make Route 110 a `bridge` route in ROUTE_FIXES along the shore | B |
| Mauville | Mauville City complex (ORAS) / Game Corner, Bike Shop (RSE) | Covered city | **missing**: placeholder park | Kit complex (M5); meanwhile `cobbleregions:game_corner` on S1 (M1) | B |
| Mauville | Gym | Wattson | **placed** | Keep | — |
| Route 110 | New Mauville | Abandoned generator | **stand-in**: cavern + `old_refinery` | Keep | — |
| Route 117 | Day Care | Hoenn Day Care | **missing** | `cobbleregions:day_care`; RUINS `('town', 'Verdanturf', (-1, 0))` | B |
| Verdanturf | Contest Hall (RSE) / tunnel | | **missing** | Skip (Lilycove gets the hall) | C |
| Lavaridge | Hot springs / sand bath | The town's identity | **placed**: `cobbleregions:hot_spring` set piece on a pad (RUINS `('town', 'Lavaridge', (0, 1))`) + `thermal_crevices` beside it | Keep | — |
| Lavaridge | Gym | Flannery | **placed** | Keep | — |
| Mt. Chimney | Groudon volcano | | **placed**: `cobbleverse:legendary/groudon` crater | Keep | — |
| Mt. Chimney | Cable car | Ropeway from Route 112 to the summit | **placed**: gen/SetPieces cable car (base station beside Route 112, summit station on the crater rim, pylons, two chain lines, two gondolas) | Keep | — |
| Jagged Pass | Magma Hideout | Base in the volcano | **missing** | `cobblemon:ruins/hidden_bunker_ruins` (reuse) BURIED beside the crater, RUINS `('landmark', 'A')` cluster | B |
| Route 111 | Desert, Desert Ruins, Winstrate house | | **placed**: regirock + ruins; house missing | Keep | — |
| Fallarbor | Contest Hall (RSE), Cozmo's house | Ash-covered farming town | **stand-in**: CTOV desert village | Keep | — |
| Meteor Falls | Cave + Jirachi site | | **placed** | Keep | — |
| Fortree | Treehouses | Town in the trees | **stand-in**: CTOV jungle-tree village | Keep | — |
| Route 119 | Weather Institute | Research building | **stand-in**: `mega_showdown:observatory` | Keep | — |
| Route 120 | Ancient Tomb, Scorched Slab | | **placed** | Keep | — |
| Lilycove | Contest Hall | Hoenn's main Contest Hall (Contest Spectacular in ORAS) | **missing**: placeholder lawn | City kit civic building, styled as a hall, on S6 (M1 + kit) | A |
| Lilycove | Department Store | Rooftop sale | **placed**: dept_mart plot | Keep | — |
| Lilycove | Lilycove Museum | Art museum | **missing**: placeholder meadow | `cobbleregions:museum` on S1 (M2 + M1) | B |
| Lilycove | Cove Lily Motel | Motel | **stand-in**: kit hotel (7 floors) | Keep | — |
| Lilycove | Team Aqua Hideout | Sea cave base north of the city | **missing** | `cobblemon:shipwreck_coves/lush_shipwreck_cove` or `hidden_bunker_ruins` in a coastal RUINS `('town', 'Lilycove', (0, -1))` | B |
| Lilycove | Harbor, ferry | | **placed** | Keep | — |
| Route 121 | Safari Zone | Reserve with areas by Pokéblock | **missing** | Habitat cluster as Kanto: RUINS `('town', 'Lilycove', (-2, 0))`, `HABITATS` | B |
| Route 122 | Mt. Pyre | Graveyard mountain | **stand-in**: `cobbleverse:crown_cemetery` | Keep | — |
| Route 123 | Berry Master's house | | **stand-in**: `old_garden_ruins` | Keep | — |
| Mossdeep | Space Center | Rocket launch site, the city's landmark | **placed**: `cobbleregions:rocket_gantry` set piece on a pad at the island's north-east (RUINS `('town', 'Mossdeep', (1, -1))`), `mega_showdown:observatory` beside it as the Space Center | Keep | — |
| Mossdeep | Steven's house | | **missing** | Leave to the village | C |
| Shoal Cave | Tidal ice cave | | **placed**: cavern | Keep | — |
| Sootopolis | Crater city, Cave of Origin | | **stand-in**: fortified village; Kyogre at sea | Keep | — |
| Sky Pillar | Tower | | **placed** | Keep | — |
| Pacifidlog | Floating town | | **placed**: `joshie:village_ocean` | Keep | — |
| Ever Grande | League | | **placed**: `cobbleverse:hoenn_league` | Keep | — |
| South sea | Southern Island, Faraway Island, Abandoned Ship, Sealed Chamber | | **stand-in**: secret garden, Mew, shipwreck, ocean temple | Keep | — |
| Route 124-128 | Battle Frontier (Emerald) / Battle Resort (ORAS) | Island of battle facilities | **missing** | Island at a new `point` east of Route 131 or near Slateport's ferry line: `cobblemon:ruins/meteor_battleground_ruins` + `terralith:valley_lodge` cluster (RUINS `island`) until custom arenas exist | A |
| Route 111 | Mirage Tower | Sand tower (RSE) | **missing** | `cobblemon:ruins/sunscorched_gimmi_tower`; RUINS `('structure', 'cobbleverse:legendary/regirock')` cluster | C |
| Route 113 | Glass Workshop, ash | | **stand-in**: ash ruins | Keep | — |

## 7. Sinnoh

Sources: [Sandgem Town](https://bulbapedia.bulbagarden.net/wiki/Sandgem_Town), [Jubilife City](https://bulbapedia.bulbagarden.net/wiki/Jubilife_City),
[Oreburgh City](https://bulbapedia.bulbagarden.net/wiki/Oreburgh_City), [Oreburgh Mine](https://bulbapedia.bulbagarden.net/wiki/Oreburgh_Mine),
[Floaroma Town](https://bulbapedia.bulbagarden.net/wiki/Floaroma_Town), [Fuego Ironworks](https://bulbapedia.bulbagarden.net/wiki/Fuego_Ironworks),
[Eterna City](https://bulbapedia.bulbagarden.net/wiki/Eterna_City), [Hearthome City](https://bulbapedia.bulbagarden.net/wiki/Hearthome_City),
[Lost Tower](https://bulbapedia.bulbagarden.net/wiki/Lost_Tower), [Solaceon Town](https://bulbapedia.bulbagarden.net/wiki/Solaceon_Town),
[Veilstone City](https://bulbapedia.bulbagarden.net/wiki/Veilstone_City), [Pastoria City](https://bulbapedia.bulbagarden.net/wiki/Pastoria_City),
[Pokémon Mansion (Sinnoh)](https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_Mansion_(Sinnoh)), [Serebii: Pokémon Mansion](https://serebii.net/pokearth/sinnoh/4th/pokemonmansion.shtml),
[Canalave City](https://bulbapedia.bulbagarden.net/wiki/Canalave_City), [Sunyshore City](https://bulbapedia.bulbagarden.net/wiki/Sunyshore_City),
[Battle Zone](https://bulbapedia.bulbagarden.net/wiki/Battle_Zone), [Underground (Sinnoh)](https://bulbapedia.bulbagarden.net/wiki/Underground_(Sinnoh)),
[Serebii Pokéarth Sinnoh](https://www.serebii.net/pokearth/sinnoh/).

| Town / area | Feature | In the games | Cobble Regions now | Proposal (structure id; mechanism) | Pri |
|---|---|---|---|---|---|
| Twinleaf | Player's / rival's houses, Lake Verity | | **placed**: village + lake cavern | Keep | — |
| Sandgem | Rowan's Lab | Professor Rowan's lab | **missing** | `cobbleregions:lab` (M2); TOWN_BUILDINGS `Sandgem` | A |
| Sandgem | Beach | | **stand-in**: CTOV beach village | Keep | — |
| Jubilife | Jubilife TV | TV station tower | **missing**: placeholder playground | City kit office tower on S1 (M1 + kit) | B |
| Jubilife | Pokétch Company, GTS | | **missing**: placeholders | City kit buildings (M1) | C |
| Jubilife | Trainers' School, Condominiums | | **stand-in**: kit lowrise / apartments | Keep | — |
| Oreburgh | Oreburgh Mine | Open coal mine beside the city | **missing** | RUINS `('town', 'Oreburgh', (0, 1))`: `terralith:underground/mining_outpost` (surface) + BURIED `repurposed_structures:mineshaft_stone` (cluster) | A |
| Oreburgh | Mining Museum | | **missing** | `cobbleregions:museum` (M2); TOWN_BUILDINGS `Oreburgh` | B |
| Oreburgh | Gym, Oreburgh Gate | | **placed** | Keep | — |
| Floaroma | Flower meadow | Floaroma Meadow, honey tree | **stand-in**: biome ellipse "Floaroma meadows" | Add RUINS cluster: `pinkflowerbed_clearing`, `sunflowerbed_clearing`, `flowerbed_clearing` at `('town', 'Floaroma', (0, -1))` | B |
| Route 205 | Valley Windworks | Wind farm | **placed**: `cobbleverse:wind_plant` | Keep | — |
| Route 205 | Fuego Ironworks | Ironworks on a cove | **missing** | GROUND `terralith:underground/old_refinery` (reuse) RUINS `('town', 'Floaroma', (1, 1))`, coastal | B |
| Eterna Forest | Old Chateau | Haunted mansion | **stand-in**: `minecraft:mansion` | Keep | — |
| Eterna | Galactic Building, statue, gym | | **placed** | Keep | — |
| Eterna | Cycle shop, Underground Man's house | Rad Rickshaw's; Underground entrance | **missing** | Leave to the village | C |
| Route 206 | Cycling Road | Raised bike road | **placed**: route | Keep | — |
| Hearthome | Amity Square | Walk-with-Pokémon park | **placed**: designed park plot | Keep | — |
| Hearthome | Super Contest Hall | Sinnoh's contest hall | **missing**: placeholder rose park | City kit civic hall on S2 (M1 + kit) | A |
| Hearthome | Foreign Building (church) | | **missing**: placeholder pond | Kit church (M1); no pack template | B |
| Hearthome | Fan Club, Poffin House, Gym | | **placed**/**stand-in**: kit lowrise; `cobbleverse:fannie` | Keep | — |
| Route 209 | Lost Tower | Grave tower | **missing** | `cobbleregions:pokemon_tower` (M2) or `cobblemon:ruins/temperate_gimmi_tower` + `crown_cemetery` cluster; RUINS `('town', 'Hearthome', (1, 0))` | B |
| Solaceon | Day Care | Sinnoh's Day Care | **missing** | `cobbleregions:day_care`; TOWN_BUILDINGS `Solaceon` | B |
| Solaceon | Ruins | Unown maze | **stand-in**: buried stronghold | Keep | — |
| Celestic | Shrine, Elder's house | | **stand-in**: `ancient_dais_ruins` | Keep | — |
| Veilstone | Team Galactic HQ | Villain HQ | **missing**: dropped by the city build | `cobbleverse:team_galactic_hq` on S1 (M1) | A |
| Veilstone | Department Store | | **placed**: dept_mart plot | Keep | — |
| Veilstone | Game Corner | | **missing**: placeholder lawn | `cobbleregions:game_corner` on S6 (M2 + M1) | B |
| Veilstone | Galactic Warehouse | | **missing**: placeholder | `cobbleregions:containers` on S2 (M1) | C |
| Veilstone | Meteorites, Gym | | **placed**: designed park; `cobbleverse:marzia` | Keep | — |
| Pastoria | Great Marsh | Marsh Safari | **stand-in**: habitat cluster + pools | Keep | — |
| Pastoria | Great Marsh observatory / gate | Building with binoculars | **missing** | `mega_showdown:observatory`; RUINS `('town', 'Pastoria', (0, 1))` | C |
| Route 212 | Pokémon Mansion + Trophy Garden | Mr. Backlot's manor; garden behind it | **missing** | `repurposed_structures:mansion_oak` (unused) + cluster `cobblemon:habitats/flowerbed_clearing`; RUINS `point` on Route 212 north (between Hearthome and Pastoria) | B |
| Route 213 | Hotel Grand Lake, Valor Lakefront | Resort | **stand-in**: `old_garden_ruins` | Add `terralith:valley_lodge` to that entry's cluster | C |
| Lake Valor / Verity / Acuity | Lake caverns | | **placed** | Keep | — |
| Mt. Coronet / Spear Pillar | | | **placed** | Keep | — |
| Spear Pillar | Hall of Origin | | **missing** | None in the pack; leave | — |
| Sunyshore | Vista Lighthouse | Lighthouse | **placed**: Cobble Regions lighthouse (N end) | Keep | — |
| Sunyshore | Solar-panel walkways | Raised walkways | **placed**: gen/SetPieces walkway beside the route into town (straight modules, a stair at each end, pillars to the ground) | Keep | — |
| Canalave | Canalave Library | Three-floor library, myth books | **missing** | `cobbleregions:museum` (M2); TOWN_BUILDINGS `Canalave` | A |
| Canalave | Canal + drawbridge | City split by a canal | **missing** (deliberately not built) | Cobble Regions canal (M5) | B |
| Canalave | Harbor, Iron Island | | **placed** | Keep | — |
| Snowpoint | Temple, harbor, gym | | **placed** | Keep | — |
| Route 216 | Snowbound Lodge | Mountain lodge | **missing** | `terralith:valley_lodge`; RUINS `point` on Route 216 | C |
| Route 217-228 | Iceberg, Rock Peak ruins | | **stand-in** | Keep | — |
| Route 221 | Pal Park | Migration park (DP) | **missing** | `cobblemon:ruins/old_garden_ruins` + habitat cluster; RUINS `route_end` of Route 221 | C |
| Fight Area | Battle Frontier (Pt) / Battle Park (BDSP) | Battle complex | **missing** | `cobblemon:ruins/meteor_battleground_ruins`; RUINS `('town', 'Fight Area', (0, 1))` | A |
| Resort Area | Villa, Ribbon Syndicate | Private villa | **missing** | `terralith:valley_lodge`; TOWN_BUILDINGS `Resort Area` | C |
| Stark Mountain | Heatran volcano | | **placed** | Keep | — |
| Grand Underground | Tunnels | | **stand-in**: six caverns with habitats | Keep | — |
| Fullmoon / Newmoon, Ramanas Park, Sea Temple, Flower Paradise | | | **placed** / **stand-in** | Keep | — |

## 8. Unova

Sources: [Nuvema Town](https://bulbapedia.bulbagarden.net/wiki/Nuvema_Town), [Striaton City](https://bulbapedia.bulbagarden.net/wiki/Striaton_City),
[Nacrene City](https://bulbapedia.bulbagarden.net/wiki/Nacrene_City), [Castelia City](https://bulbapedia.bulbagarden.net/wiki/Castelia_City),
[Castelia Sewers](https://bulbapedia.bulbagarden.net/wiki/Castelia_Sewers), [Royal Unova](https://bulbapedia.bulbagarden.net/wiki/Royal_Unova),
[Liberty Garden](https://bulbapedia.bulbagarden.net/wiki/Liberty_Garden), [Nimbasa City](https://bulbapedia.bulbagarden.net/wiki/Nimbasa_City),
[Battle Subway](https://bulbapedia.bulbagarden.net/wiki/Battle_Subway), [Driftveil City](https://bulbapedia.bulbagarden.net/wiki/Driftveil_City),
[Cold Storage](https://bulbapedia.bulbagarden.net/wiki/Cold_Storage), [Pokémon World Tournament](https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_World_Tournament),
[Serebii: Cold Storage](https://serebii.net/pokearth/unova/coldstorage.shtml), [Mistralton City](https://bulbapedia.bulbagarden.net/wiki/Mistralton_City),
[Undella Town](https://bulbapedia.bulbagarden.net/wiki/Undella_Town), [Abyssal Ruins](https://bulbapedia.bulbagarden.net/wiki/Abyssal_Ruins),
[Virbank City](https://bulbapedia.bulbagarden.net/wiki/Virbank_City), [Pokéstar Studios](https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9star_Studios),
[Aspertia City](https://bulbapedia.bulbagarden.net/wiki/Aspertia_City), [Pokémon League (Unova)](https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_League_(Unova)),
[Serebii Pokéarth Unova](https://www.serebii.net/pokearth/unova/).

Region-wide: the pack has **no Unova gym and no Unova League** (gyms checked: none of the 411 ids is a Unova leader;
`GYMS` has no Unova entry). Copies of other regions' gyms are not allowed, so each gym needs a custom template; until
then the gym rows below propose an interim marker only.

| Town / area | Feature | In the games | Cobble Regions now | Proposal (structure id; mechanism) | Pri |
|---|---|---|---|---|---|
| Nuvema | Juniper's Lab | Professor Juniper's lab | **missing** | `cobbleregions:lab` (M2); TOWN_BUILDINGS `Nuvema` | A |
| Nuvema | Player's house | | **stand-in**: BCA village | Keep | — |
| Accumula | Plasma speech plaza, music house | | **stand-in**: BCA village | Keep | — |
| Striaton | Gym (restaurant) | Cilan/Chili/Cress | **missing** | Custom; interim nothing (no copies) | A |
| Striaton | Trainers' School | | **missing** | Leave to village | C |
| Striaton | Dreamyard | Ruined lab | **stand-in**: `old_refinery` | Keep | — |
| Nacrene | Nacrene Museum | Museum, dragon skeleton | **missing** | `cobbleregions:museum` (M2); TOWN_BUILDINGS `Nacrene` | A |
| Nacrene | Gym (in the museum library) | Lenora | **missing** | Covered by the museum; gym custom | B |
| Nacrene | Warehouse lofts, Café Warehouse | Converted warehouses | **missing** | `cobbleregions:containers` TOWN_BUILDINGS | C |
| Pinwheel Forest | Rumination Field | | **stand-in** | Keep | — |
| Castelia | Gym | Burgh | **missing**: placeholder S9 | Custom (M1 once a template exists) | A |
| Castelia | Piers (Thumb, Prime, Unity, Liberty) | Four piers with gate arches | **stand-in**: one Cobble Regions pier + placeholder boardwalk plots | Keep; arches via M5 | C |
| Castelia | Royal Unova | Cruise ship | **missing**: placeholder lawn | Cobble Regions moored boat at a larger size (PortDecorator) or reuse `ccs:ss_anne` (not allowed: story NPCs; see ports doc) | B |
| Castelia | Battle Company tower | Skyscraper | **missing**: placeholder | City kit office tower (M1 + kit) | B |
| Castelia | Castelia Sewers (B2W2) | Sewer tunnels under the city | **missing** | New cavern under the city (CAVERN_STRUCTURES, `terralith:underground/sunken_tower` floor) | C |
| Liberty Garden | Lighthouse (Victini) | Island lighthouse | **missing** | Cobble Regions lighthouse on an islet (M3); RUINS `point`, `island` south-east of Castelia | B |
| Route 4 | Join Avenue (B2W2) | Shopping street | **missing** | Skip | — |
| Nimbasa | Ferris wheel | Big wheel in the amusement park | **missing**: placeholder | Cobble Regions Ferris wheel (M5) | A |
| Nimbasa | Gym | Elesa | **missing**: placeholder court | Custom | A |
| Nimbasa | Gear Station / Battle Subway | Subway hub | **missing**: placeholder | Cobble Regions station (M5) | B |
| Nimbasa | Musical Theater, Big Stadium, Small Court | | **missing**: placeholder parks | City kit civic buildings (M1 + kit) | B |
| Route 5 | Driftveil Drawbridge | Drawbridge over the bay | **placed**: bridge route | Keep | — |
| Driftveil | Cold Storage (BW) / PWT (B2W2) | Warehouse docks south of the city; the PWT stadium on the same site | **missing** | `cobbleregions:containers` cluster (Cold Storage), RUINS `('town', 'Driftveil', (0, 1))`; PWT as a custom stadium later | B |
| Driftveil | Gym, market | Clay; market | **missing** (gym) / **stand-in** (beach village) | Gym custom | A |
| Chargestone Cave | Crystal cave | | **stand-in**: natural lightning rod | Keep | — |
| Mistralton | Cargo airport | Runway and hangar | **missing** | Cobble Regions runway (M5); hangar `cobbleregions:containers` | B |
| Mistralton | Gym (airport hangar) | Skyla | **missing** | Custom | B |
| Route 7 | Celestial Tower | | **stand-in**: `temperate_gimmi_tower` | Optionally `cobbleregions:pokemon_tower` (taller, grave tower) | C |
| Twist Mountain | Mine | | **stand-in**: buried icy mineshaft | Keep | — |
| Icirrus | Gym, Pokémon Fan Club, wetlands | | **missing** (gym); **stand-in** swamp village | `cobbleregions:fan_club` TOWN_BUILDINGS | C |
| Dragonspiral | Tower | | **stand-in**: mage tower | Keep | — |
| Opelucid | Gym (dragon) | Drayden/Iris | **missing**: placeholder | Custom | A |
| Opelucid | Drayden's house | | **missing**: placeholder | Kit lowrise | C |
| Route 10 / Badge Check | Badge-check gates | Gates before Victory Road | **missing** | Cobble Regions gatehouse (M5) | B |
| Victory Road | Unova Pokémon League | Four towers round a plaza, N's Castle rising behind | **missing** | Interim `ccs:indigo_plateau` (CCS Indigo Plateau, 47 x 33 x 36 front + 3 halls; not the map-placed `cobbleverse:kanto_league`) via `LEAGUES` if the atlas has a League point, else RUINS `point` beside N's Castle; custom later | A |
| Victory Road | N's Castle | | **stand-in**: `mansion_snowy` | Keep | — |
| Lacunosa | Town wall | | **stand-in**: fortified village | Keep | — |
| Giant Chasm | | | **stand-in**: crown spire cavern | Keep | — |
| Undella | Cynthia's villa | Seaside villa | **missing** | `terralith:valley_lodge`; TOWN_BUILDINGS `Undella` | B |
| Undella Bay | Abyssal Ruins | Sunken ruins in the bay | **missing** | `cobblemon:ruins/submerged_forge_ruins` or `minecraft:ocean_ruin_warm`; RUINS `('town', 'Undella', (1, 0))`, mode `('water', 2)`, anchor `seabed` | B |
| Route 21 | Seaside Cave | | **placed**: cavern (under the sea) | Keep | — |
| Humilau | Decks over the sea | | **stand-in**: swamp village + pier | Keep | — |
| Humilau / Undella | Marine Tube | Glass tunnel under the sea | **missing** | Skip | C |
| Anville | Train turntable | Rail yard, Battle Subway end | **missing** | Cobble Regions turntable (M5) | B |
| Black City / White Forest | Version sites | | **stand-in**: BCA village | Keep | — |
| Aspertia | Gym, Trainer School, lookout | Cheren; hill lookout | **missing** (gym); lookout missing | Gym custom; lookout `mega_showdown:observatory` RUINS `('town', 'Aspertia', (0, -1))` | A |
| Floccesy | Floccesy Ranch, Alder's house | | **stand-in**: `old_garden_ruins` | Keep | — |
| Virbank | Virbank Complex | Industrial docks | **missing** | `cobbleregions:containers` + GROUND `terralith:underground/old_refinery` cluster; RUINS `('town', 'Virbank', (0, 1))` | B |
| Virbank | Pokéstar Studios | Film studio | **missing** | Custom; skip for now | C |
| Virbank | Gym (club) | Roxie | **missing** | Custom | B |
| Lentimas | Strange House, Reversal Mountain, airstrip | | **placed**/**stand-in**: witch hut, cave | Keep | — |
| Route 15 / Route 18 | P2 Laboratory | Island lab | **stand-in**: observatory | Keep, or `cobbleregions:lab_small` | C |
| Route 14 | Abundant Shrine | | **stand-in** | Keep | — |
| Entralink, Relic Castle | | | **stand-in** | Keep | — |

## 9. A-priority list

| # | Region | Site | Structure | Mechanism |
|---|---|---|---|---|
| 1 | Johto | Goldenrod Radio Tower | `cobbleverse:rocket_radio_tower` | M1 (city special S1) |
| 2 | Kanto | Saffron Silph Co. | `cobbleverse:team_rocket_tower` | M1 (S1) |
| 3 | Sinnoh | Veilstone Team Galactic HQ | `cobbleverse:team_galactic_hq` | M1 (S1) |
| 4 | Johto | New Bark: Elm's Lab | `cobbleregions:lab` ← `ccs:houses/pallet/2x2/lab` | M2 + TOWN_BUILDINGS |
| 5 | Hoenn | Littleroot: Birch's Lab | `cobbleregions:lab` | M2 + TOWN_BUILDINGS |
| 6 | Sinnoh | Sandgem: Rowan's Lab | `cobbleregions:lab` | M2 + TOWN_BUILDINGS |
| 7 | Unova | Nuvema: Juniper's Lab | `cobbleregions:lab` | M2 + TOWN_BUILDINGS |
| 8 | Kanto | Pewter Museum (force it) | `cobbleregions:museum` ← `ccs:houses/pewter/2x2/museum` | M2 + TOWN_BUILDINGS |
| 9 | Hoenn | Slateport Oceanic Museum | `cobbleregions:museum` | M2 + M1 (S7) |
| 10 | Sinnoh | Canalave Library | `cobbleregions:museum` | M2 + TOWN_BUILDINGS |
| 11 | Unova | Nacrene Museum | `cobbleregions:museum` | M2 + TOWN_BUILDINGS |
| 12 | Kanto | Celadon Game Corner | `cobbleregions:game_corner` ← `ccs:houses/celadon/2x2/game_center` | M2 + M1 (S4) |
| 13 | Sinnoh | Oreburgh Mine | `terralith:underground/mining_outpost` + BURIED `repurposed_structures:mineshaft_stone` | RUINS `town` + `cluster` |
| 14 | Hoenn | Lavaridge hot springs | `cobbleregions:hot_spring` (M5 set piece) | RUINS `town` |
| 15 | Hoenn | Mossdeep Space Center | `cobbleregions:rocket_gantry` + `mega_showdown:observatory` (M5 set piece) | RUINS `town` |
| 16 | Hoenn | Rustboro Devon Corporation | city kit office tower | M1 + kit |
| 17 | Hoenn | Lilycove Contest Hall | city kit civic hall | M1 + kit |
| 18 | Sinnoh | Hearthome Super Contest Hall | city kit civic hall | M1 + kit |
| 19 | Hoenn | Battle Frontier / Battle Resort | `cobblemon:ruins/meteor_battleground_ruins` + `terralith:valley_lodge` | RUINS `point`, `island`, `cluster` |
| 20 | Sinnoh | Fight Area Battle Frontier | `cobblemon:ruins/meteor_battleground_ruins` | RUINS `town` |
| 21 | Unova | Pokémon League | interim `ccs:indigo_plateau` | LEAGUES or RUINS `point` |
| 22 | Unova | Nimbasa Ferris wheel | Cobble Regions-built | M5 |
| 23 | Unova | Gyms (Striaton, Castelia, Nimbasa, Driftveil, Opelucid, Aspertia; plus B: Nacrene, Mistralton, Virbank) | none in the pack: custom templates | M1 (city gym plots exist for Castelia, Nimbasa, Opelucid) / TOWN_BUILDINGS via GYMS |

Fast wins (data and table entries only, after M2's wrapper files): items 4-11, 13-15, 19-21. M1 is the one code change
that unlocks items 1-3, 9, 12 and 16-18.

## 10. Structure ids not verified

- `cobbleregions:lab`, `cobbleregions:lab_small`, `cobbleregions:museum`, `cobbleregions:day_care`, `cobbleregions:game_corner`,
  `cobbleregions:dojo`, `cobbleregions:fan_club`, `cobbleregions:dept_store`, `cobbleregions:silph_co`, `cobbleregions:containers`,
  `cobbleregions:pokemon_tower`: **proposed wrappers, they do not exist yet.** Their templates were all found in the CCS jar.
- The CCS templates carry `ccs:npc` / `cobblemon:npc` jigsaws (the Pallet lab names a professor; the Lavender tower a
  medium and a miko; the Dojo a black belt). Whether their NPCs are Kanto-specific must be checked in game before reuse;
  the wrappers can alias the NPC pools to empty.
- `minecraft:ocean_ruin_warm`, `minecraft:mansion`, `minecraft:shipwreck` are vanilla (not in the jars, so not in the
  411-id list), as already used by Cobble Regions.
- `ccs:indigo_plateau` exists, but its `ccs:indigo_start` pool may rely on CCS's Indigo NPCs and Kanto signage; check in
  game. It is banned from random spawning by `PACK_BANS` (`ccs:*`), which doesn't stop Cobble Regions placing it.
- Sizes of `repurposed_structures:mansion_oak` and `terralith:underground/mining_outpost` were not read; check pads.
- Nothing from the packs listed in `ruins-and-landmarks-proposal.md` section 4 (Dungeons and Taverns, When Dungeons
  Arise, Structory) is in the instance, so none of their ids are proposed.

## 11. Open questions

1. Is a CCS Kanto lab acceptable as Elm/Birch/Rowan/Juniper's lab (reuse of a non-legendary, non-story building)?
2. M1: put the three story buildings on their city plots (they are 30-112 blocks wide; Galactic HQ at 112 x 80 needs the
   `outsideGym`-style fallback beside the city), or keep them beside the city as STORY_LANDMARKS?
3. Unova gyms and League: interim markers (meteor battleground, CCS Indigo Plateau) or leave empty until custom builds?
4. Which M5 set pieces are worth building first? Suggested order: Nimbasa Ferris wheel, Mossdeep rocket, Lavaridge hot
   spring, Mt. Chimney cable car, Sunyshore walkways.
