# City styles proposal: making Cobble Regions towns look like their game counterparts

Status: research proposal (Nov 2026). Nothing has been installed or changed. Version, license and dependency facts come from the Modrinth API/pages and the projects' GitHub sources, read on 2026-11-28. Structure ids marked *(confirm)* could not be checked without downloading the jar.

## 0. Where things stand

- Every town uses one `bca:village/*` (Brocraft Cobblemon Additions **4.1.6**, the version COBBLEVERSE ships) plus `set:minecraft:villages` as a fallback. `BIG_CITIES` get `default_large` (department store). `THEMED_VILLAGE` gives six towns `fighting_*`/`dark_*`. Every other city gets `default_mid` and every town `default_small`.
- So 80 of 86 towns look the same: BCA's "default" palette. Only the gyms, Pokémon Centers and story buildings differ.
- Cobble Regions' limits that matter here:
  - An explicit structure id is generated with `b -> true`, so its own biome list is ignored.
  - The fallback list uses the first id that exists, so ids from packs that aren't installed are skipped safely.
  - The gym and buildings are swapped in for the village's largest houses.
  - `maxBuildings` trims ordinary houses.
  - Tiles are 80 blocks. A town is 4 tiles (about 160×160 blocks), a city 8–13 tiles (about 240×240) and a big city 14–16 tiles (about 320×320).

## 1. What each town looks like in the games, grouped into style families

Families, with a short code used in the tables below:

| Code | Family | Look |
|---|---|---|
| RUR | Rural starter town | a few detached houses, fences, fields, a lab |
| FLW | Flower / pastoral | meadows, flower beds, cottages, gentle and colourful |
| PRT | Coastal / port | harbour, piers, warehouses, lighthouse, fishing huts |
| RES | Seaside resort | villas, beach, promenade, white walls |
| EAS | Traditional East Asian | wooden houses, tiled roofs, temples, pagodas, shrines |
| STN | Stone / mountain / mining | grey stone, cliffs, mines, rocky streets |
| MOD | Modern city | apartment blocks, offices, plazas, a department store |
| HIR | High-rise metropolis | dense skyscrapers, grid streets |
| FUT | Futuristic / tech | white and glass, solar panels, space centre |
| SNW | Snowy | snow roofs, lodges, ice |
| DRY | Dry / volcanic / ash | sandstone, ash, hot springs, sparse |
| TRE | Treehouse / forest | houses in and among trees, rope bridges |
| WAT | Floating / stilts / canals | houses on rafts or stilts, boardwalks, canals |
| ANC | Ancient / walled / ruins | old stone, ruins, walls |

Towns marked † have strong unique landmarks that a village pack won't supply. Those need a one-off building, as Ecruteak's towers do today.

### Kanto

| Town | Size | Game look | Family |
|---|---|---|---|
| Pallet | town | tiny rural town, Oak's lab, flowers | RUR |
| Viridian | city | quiet small city at the forest edge | RUR |
| Pewter | city | grey stone city, museum† | STN |
| Cerulean | city | waterside city, river, bike shop | PRT/WAT (light) |
| Vermilion | city | harbour city, S.S. Anne† | PRT |
| Lavender | town | small, spooky, Pokémon Tower† | EAS (dark) |
| Celadon | big | department store†, game corner†, gardens | MOD |
| Saffron | big | metropolis, Silph Co.† | HIR |
| Fuchsia | city | Safari Zone gate, ninja gym, zoo | EAS / RUR |
| Cinnabar | town | volcanic island, lab† | DRY / PRT |

### Johto

| Town | Size | Game look | Family |
|---|---|---|---|
| New Bark | town | windy rural town, Elm's lab | RUR |
| Cherrygrove | city | small seaside town | PRT (small) |
| Violet | city | old town, Sprout Tower† (pagoda), academy | EAS |
| Azalea | town | Slowpoke Well, charcoal kiln, by Ilex Forest | EAS / TRE (light) |
| Goldenrod | big | big modern city, Radio Tower†, department store, magnet train | MOD/HIR |
| Ecruteak | city | Kyoto: Bell and Burned Towers†, dance theatre, wooden houses | EAS (strongest) |
| Olivine | city | port, lighthouse† | PRT |
| Cianwood | city | island cliffside town, pharmacy | PRT |
| Mahogany | town | ninja village near the Lake of Rage, cold | EAS / SNW (light) |
| Blackthorn | city | mountain town of the dragon clan, Dragon's Den | STN / EAS |

### Hoenn

| Town | Size | Game look | Family |
|---|---|---|---|
| Littleroot | town | small rural town, Birch's lab | RUR |
| Oldale | town | small rural town | RUR |
| Petalburg | city | quiet seaside suburb | RUR / PRT |
| Rustboro | city | stone city, Devon Corporation† (modern office) | STN / MOD |
| Dewford | town | small fishing island | PRT |
| Slateport | big | port market, shipyard, museum, beach | PRT / MOD |
| Mauville | city | covered modern city (one big complex in ORAS) | MOD |
| Verdanturf | town | pastoral, clean air, flowers | FLW |
| Lavaridge | town | hot spring mountain town | DRY / STN |
| Fallarbor | town | ash-covered farming town | DRY |
| Fortree | city | treehouses in a rainforest | TRE (strongest) |
| Lilycove | big | seaside resort, department store†, museum, contest hall | RES / MOD |
| Mossdeep | city | white island town, Space Center† | FUT / RES |
| Sootopolis | city | white stone town ringing a crater lake | ANC / WAT |
| Ever Grande | city | Pokémon League, waterfalls | (League) |
| *Pacifidlog* | — | floating log houses | WAT. **Not in the Hoenn atlas today.** Add it if it should exist. |

### Sinnoh

| Town | Size | Game look | Family |
|---|---|---|---|
| Twinleaf | town | small rural town by a lake | RUR |
| Sandgem | town | small seaside town, Rowan's lab | RUR / PRT |
| Jubilife | big | modern city, TV station, trainer school | MOD/HIR |
| Oreburgh | city | coal-mining town, pits and conveyors | STN |
| Floaroma | town | flower fields, honey | FLW (strongest) |
| Eterna | city | old historic town by the forest, Galactic building | EAS / ANC (light) |
| Hearthome | big | romantic old European style, contest hall, church, Amity Square | MOD (European) |
| Solaceon | town | pastoral, ruins, day care | FLW / ANC |
| Celestic | town | ancient village, shrine, ruins | ANC / EAS |
| Veilstone | big | city carved into rock, department store, Galactic HQ | STN / MOD |
| Pastoria | city | marsh town, Great Marsh | WAT (stilts) |
| Sunyshore | city | solar-panel walkways, lighthouse, beach | FUT / PRT |
| Canalave | city | port with canals, drawbridge, library | PRT / WAT (canals) |
| Snowpoint | city | snowy town, Snowpoint Temple | SNW |
| Fight Area | town | Battle Frontier island town | PRT / MOD |
| Survival Area | town | rugged island hamlet | STN / RUR |
| Resort Area | town | luxury villas, resort | RES |

### Unova

| Town | Size | Game look | Family |
|---|---|---|---|
| Nuvema | town | seaside rural town | RUR |
| Accumula | town | hillside town, plaza | RUR |
| Striaton | city | elegant town, restaurant-gym, school | MOD (low-rise, European) |
| Nacrene | city | red-brick warehouses turned studios, museum | MOD (brick, industrial) |
| Castelia | big | Manhattan: dense skyscrapers, piers | HIR (strongest) |
| Nimbasa | big | amusement park, Ferris wheel, stadiums | MOD + theme park |
| Driftveil | city | harbour market, cold storage, industry | PRT |
| Mistralton | city | rural airport, cargo, farmland | RUR + airport |
| Icirrus | city | snowy wetland town | SNW / WAT |
| Opelucid | big | futuristic (Black) or traditional (White) | FUT / EAS |
| Lacunosa | town | walled ancient village | ANC |
| Undella | town | beach resort with villas | RES |
| Black City / White Forest | site | dense dark towers, or forest | HIR / TRE |
| Anville | town | rail yard on a hill | RUR + rail |
| Aspertia | city | hilltop town with a lookout | RUR / STN |
| Floccesy | town | ranch and farm | RUR / FLW |
| Virbank | city | industrial port, Pokéstar Studios | PRT (industrial) |
| Lentimas | town | dry volcanic outpost, airstrip | DRY |
| Humilau | city | houses on stilts over the sea, resort | WAT / RES |

## 2. What the pack already has, per family

Pack contents (`cobbleverse-test-server`), village and town structures only:

| Source | Structure ids | Notes |
|---|---|---|
| BCA 4.1.6 (`cobblemon-additions-4.1.6.jar`) | `bca:village/default_{small,mid,large}`, `dark_{small,mid}`, `fighting_{small,mid,large}`, `witch_hut` | Pokémon-themed jigsaw villages: Pokémon Center, mart, department store, battlepad. Large is about 232 blocks across. BCA overrides `minecraft:villages`, so the set holds only bca villages. |
| Vanilla | `minecraft:village_plains`, `village_desert`, `village_savanna`, `village_snowy`, `village_taiga` | Still registered and placeable by id, though they're no longer in the set. |
| Repurposed Structures 7.5.22 | `repurposed_structures:village_{badlands,bamboo,birch,cherry,dark_forest,giant_taiga,jungle,mountains,mushroom,oak,swamp,ocean,crimson,warped}`, `city_overworld` | Vanilla-style villages in other wood and stone palettes. `village_ocean` sits on the ocean floor (prismarine) and is not floating. `city_overworld` is towers and bridges (fantasy), not a modern city. |
| Terralith | `terralith:fortified_village`, `fortified_desert_village`, `desert_outpost` | Walled villages. |
| Cobblemon | `cobblemon:ruins/deserted_town_center_ruins`, `deserted_house_ruins` | Small ruins. |
| COBBLEVERSE DPs, Legendary Monuments | gyms, towers, league, team HQs, temples | One-off buildings, already used. |

Coverage per family:

| Family | Already in pack | Gap |
|---|---|---|
| RUR | bca default_small/mid, vanilla plains, RS oak/birch | fine |
| FLW | RS cherry (light), vanilla plains in meadow | no real flower town |
| PRT | none (bca default has no harbour) | **missing** |
| RES | none | **missing** |
| EAS | RS `village_cherry` and `village_bamboo` (vanilla-style, cherry or bamboo wood, not real Japanese architecture), bca dark | weak |
| STN | RS `village_mountains`, bca fighting (stone and dojo look) | OK |
| MOD | bca default_large (department store centre) | partial: low-rise only |
| HIR | none | **missing** |
| FUT | none | **missing** |
| SNW | vanilla `village_snowy`, RS giant_taiga | OK but not Pokémon-themed |
| DRY | vanilla desert, RS badlands, Terralith fortified_desert_village | OK |
| TRE | RS jungle (not treehouses) | **missing** |
| WAT | none | **missing** |
| ANC | Terralith fortified_village, Cobblemon ruins | OK as a stand-in |

## 3. Candidate packs (Fabric 1.21.1)

All are structure-id based (jigsaw or single structures) unless noted. "Modpack" is the stated permission to include the project in a pack distributed by reference (a Modrinth or CurseForge pack manifest). It does not mean permission to re-upload the jar or edit its files.

| Pack | Link | 1.21.1 Fabric | License / modpack | Styles | Ids (verified) | Scale | Deps / notes | Maintained |
|---|---|---|---|---|---|---|---|---|
| **Cobblemon Cities & Structures (CCS)** | https://modrinth.com/mod/cobblemon-cities-structures | yes, 1.0.19 (2026-11-24) | **MIT** (fabric.mod.json says MPL-2.0, LICENSE file says MIT). Free to include and modify. | Hand-themed **Kanto towns** with "modern" clean roads: gym, Center and Mart per town, Pewter Museum, Celadon Game Center, S.S. Anne | `ccs:pallet`, `viridian`, `pewter`, `cerulean`, `vermilion`, `lavender`, `celadon`, `saffron`, `fuchsia`, `cinnabar`, `indigo_plateau`, `ss_anne`, `pokecenter` | `lithostitched:jigsaw` on a grid. Radius 61 (about 122 blocks) for cities, 39 (about 78) for Pallet. Pools are shared via `pool_aliases`, so one kit is re-themed per town. | Needs **Lithostitched**, CobbleFurnies (in pack), **CobbleDollars ≥ 2.0.0-Beta-6.1** (pack has Beta-5.1), Cobblemon ≥ 1.8.0. Has its own gyms and NPCs. Author says "still in development". | very active (26 versions in 2 months) |
| **ChoiceTheorem's Overhauled Village (CTOV)** | https://modrinth.com/mod/ct-overhaul-village | yes, 3.6.4 (2026-11-04) | CC-BY-NC-ND-4.0. Modpack OK with credit. **No derivatives**, so no edited copies of its NBTs. | 23 biome villages: **beach**, **jungle_tree (treehouses)**, **swamp (stilts)**, desert, desert_oasis, mesa, mountain, mountain_alpine, snowy_igloo, christmas, dark_forest, plains, savanna, taiga, underground, plus fortified variants | `ctov:{small,medium,large}/village_<type>`, e.g. `ctov:large/village_beach`, `ctov:medium/village_jungle_tree`, `ctov:large/village_swamp`, `ctov:large/village_mountain_alpine`, `ctov:large/village_desert_oasis` | `lithostitched:jigsaw`, size 6, radius 80 (about 160 blocks): one town or a small city | Needs **Lithostitched ≥ 1.6**. States compatibility with Terralith, RS and T&T. Vanilla villagers, not Pokémon. | very active |
| **Tidal Towns** | https://modrinth.com/mod/tidal-towns | yes, 2.0 (datapack covers 1.20–26.3) | ARR. "More than welcome" in modpacks. | **Floating driftwood village** on the sea surface | `joshie:ocean_village` | single village, medium | no deps, vanilla blocks | active (2026-09) |
| **Ocean Lily Pad Village** | https://modrinth.com/mod/ocean-lily-pad-village | yes, 1.0.0 (2026-11-24) | ARR. "Free to include in modpacks." | Floating lily-pad village (several pads) | not listed *(confirm)* | medium | no deps; brand new | new |
| **Towns and Towers (T&T)** | https://modrinth.com/mod/towns-and-towers | yes, 1.13.11 (jar) and a 1.21.1 datapack | CC-BY-NC-SA-4.0. Modpack OK with credit, unmodified. | Detailed vanilla-plus villages per biome: beach, swamp, jungle, meadow, flower_forest, grove, snowy_slopes, badlands. Terralith-only "exclusives": **mediterranean**, iberian, nilotic, swedish, tudor, rustic, classic. **Ship villages** at sea (`village_ocean`). | `towns_and_towers:village_<biome>`, `towns_and_towers:exclusives/village_mediterranean` and others | vanilla jigsaw, radius 116 | Needs **Cristel Lib**. The old `village_oriental` no longer exists. | active |
| **qrafty's Japanese Villages** | https://modrinth.com/datapack/qraftys-japanese-villages | 2.2 is 1.21-compatible (2024-06) | ARR; modpack terms not stated (**ask**) | Japanese post-town ("Tsumago") with teahouse, gateway, bridge, treehouse | `qrafty:tsumago` | small–medium village | none | quiet since 2024 |
| **Chinese Village** | https://modrinth.com/datapack/chinese-village | datapack for 1.21.1 (2026-05) | ARR; terms not stated | Ming/Qing village: pagodas, temples, paifang | *(confirm)* | medium | few downloads (1.9k) | low activity |
| **Jungle Treehouse Village** | https://modrinth.com/mod/jungle-treehouse-village | yes, 1.0.0 | ARR. "Feel free to use in modpacks." | One large jungle treehouse village | *(confirm)* | large single build | none | 2026 |
| **CobbleTowns: Continued** | https://modrinth.com/mod/cobbletowns-continued | datapack for **Cobblemon 1.6.1** (last update 2025-04) | MIT | Game towns: **Pallet, Lavender, Cherrygrove, Pacifidlog, Twinleaf, Floaroma, Lentimas** | *(confirm)*, probably `cobbletowns:*` | jigsaw villages | Built for Cobblemon 1.6. The pack runs 1.8.4, so NPC/profession/loot data may break. Unofficial port; original author inactive. | **stale** |
| **BCA 4.2–5.0** (upgrade of the pack's own mod) | https://modrinth.com/mod/cobblemon-additions | 5.0.0-RC4 (2026-11-23), needs Cobblemon ≥ 1.8.0 | ARR (since 4.3.0) | **Ice villages** (S/M/L, Igloo Pokécenter, skating rink), **Fairy village**, **Water villages** (`water_mid`, `water_large`, ocean one-offs: Marine Pokécenter, Lapras Supply Wharf) | ids *(confirm)*: probably `bca:village/ice_*`, `bca:village/fairy_*`, `bca:village/water_{mid,large}`. One-offs moved to `bca:one_off/...`. | same scale as current bca | Pack ships 4.1.6 because COBBLEVERSE pins it. 5.0 is a release candidate. | very active |
| kogtyv Towny and Village | https://modrinth.com/mod/kogtyv-tav | yes, 1.5.1 | MIT | Jigsaw "cities": Soviet panel blocks, medieval Europe, Greek village | `kogtyv:*` *(confirm)* | dense small cities | Off-theme for Pokémon, but the Soviet blocks are the only jigsaw "apartment block" set found | 2025 |
| Integrated Villages | https://modrinth.com/mod/integrated-villages | **no 1.21.1 Fabric build** (NeoForge only) | ARR | Minka (Japanese), Mediterranean, Oasis, Pirate | — | — | Needs Create and Supplementaries | — |
| Lost Cities, Endless City | — | — | — | — | Rejected: they generate whole worlds or dimensions as a city, not structure ids | — | — | — |

Not found: any Fabric 1.21.1 jigsaw pack of **modern skyscrapers or high-rise** buildings, or of **futuristic/sci-fi towns**. Modrinth searches for skyscraper, modern city, metropolis and futuristic returned only decoration-block mods and abandoned-city packs.

## 4. Recommendation

### 4.1 Packs to add (minimal set)

1. **Lithostitched**, a library needed by both of the next two. MIT.
2. **Cobblemon Cities & Structures**. Gives all ten Kanto towns a bespoke look in one pack, and it's MIT, so its city kit (roads, foundations, house pools) can be re-used and re-themed for MOD/HIR cities in other regions with our own structure JSON and `pool_aliases`. Blockers to clear first: CobbleDollars must go up to ≥ Beta-6.1, and it must be tested against COBBLEVERSE's gyms, NPCs and RCT.
3. **CTOV**. One pack covers four of the missing families: beach (PRT), jungle_tree (TRE), swamp (WAT stilts) and mountain_alpine/snowy (SNW). It also gives desert_oasis and mesa for DRY.
4. **Tidal Towns** for floating towns: Pacifidlog and Humilau. Small, no deps, permissive about modpacks.

Optional:

5. **BCA upgrade to 5.x**, if COBBLEVERSE moves to it or the user accepts running a newer BCA than the pack pins. Ice, fairy and water villages keep the Pokémon flavour (Pokécenters, NPCs) for SNW, FLW and WAT. This is the best long-term source, but 5.0 is still an RC.
6. **qrafty's Japanese Villages** for a real Japanese village (EAS), if the author confirms it may be used in a pack. Otherwise use RS cherry/bamboo, which are already in the pack.

Skip: T&T (overlaps CTOV, adds Cristel Lib, and its oriental set is gone; consider it only for Terralith Mediterranean towns), CobbleTowns Continued (stale, built for Cobblemon 1.6), Integrated Villages (no Fabric 1.21.1), city generators.

### 4.2 Family → source mapping

| Family | First choice | Fallback in pack |
|---|---|---|
| RUR | bca default_small/mid (Kanto: CCS town) | vanilla plains |
| FLW | bca fairy *(5.x)* | RS `village_cherry` → bca default_small |
| PRT | `ctov:{medium,large}/village_beach` (Kanto: `ccs:vermilion`, `ccs:cinnabar`) | bca default_mid |
| RES | `ctov:large/village_beach` plus a custom villa/hotel one-off | bca default_large |
| EAS | `repurposed_structures:village_cherry` / `village_bamboo` (or `qrafty:tsumago`), plus landmarks (Bell/Burned/Sprout towers) | bca dark_mid |
| STN | `repurposed_structures:village_mountains`, `ctov:large/village_mountain` (Kanto: `ccs:pewter`) | bca fighting_mid |
| MOD | `ccs:celadon` kit (Kanto) / bca default_large (department store) | bca default_large |
| HIR | **custom**: CCS kit with a Cobble Regions-owned high-rise house pool (see 4.4) | `ccs:saffron` → bca default_large |
| FUT | **custom**: bca default or CCS kit with a white/quartz/glass processor | bca default_mid |
| SNW | bca ice *(5.x)* → `ctov:large/village_mountain_alpine` or `ctov:medium/village_snowy_igloo` | `minecraft:village_snowy` |
| DRY | `ctov:medium/village_desert_oasis`, `ctov:medium/village_mesa` | `minecraft:village_desert`, RS badlands |
| TRE | `ctov:{medium,large}/village_jungle_tree` | RS jungle |
| WAT (floating) | `joshie:ocean_village`, bca water *(5.x)* | — |
| WAT (stilts/marsh) | `ctov:large/village_swamp` | RS swamp |
| ANC | `terralith:fortified_village` (Lacunosa), Cobblemon ruins swapped in | bca dark_small |

### 4.3 Per-town village lists

Each list is a proposed `village` fallback. The current bca entry and `set:minecraft:villages` stay at the end, so a town still works if a pack is missing. *(5.x)* marks ids that need the BCA upgrade.

**Kanto.** Use CCS for every town. Set `maxBuildings: 0` (no cap) so the hand-made layouts aren't trimmed.
- Pallet `ccs:pallet` (keep `cobbleverse:ash` swapped in) · Viridian `ccs:viridian` · Pewter `ccs:pewter` · Cerulean `ccs:cerulean` · Vermilion `ccs:vermilion`, plus `ccs:ss_anne` as a building at the dock · Lavender `ccs:lavender` · Celadon `ccs:celadon` · Saffron `ccs:saffron` (keep the Rocket tower) · Fuchsia `ccs:fuchsia` · Cinnabar `ccs:cinnabar` · Indigo Plateau (league site) `ccs:indigo_plateau`, if it's wanted instead of `cobbleverse:kanto_league`.

**Johto**
- New Bark: bca default_small
- Cherrygrove: `ctov:small/village_beach`
- Violet: `repurposed_structures:village_cherry` (needs a Sprout Tower one-off; none found)
- Azalea: `repurposed_structures:village_bamboo`
- Goldenrod: CCS-kit city "goldenrod" (custom JSON aliasing the `ccs:saffron`/`celadon` pools) → bca default_large
- Ecruteak: `qrafty:tsumago` → `repurposed_structures:village_cherry` → bca dark_mid
- Olivine: `ctov:large/village_beach`
- Cianwood: `ctov:medium/village_beach` → bca fighting_mid
- Mahogany: `repurposed_structures:village_bamboo` → bca dark_small
- Blackthorn: `repurposed_structures:village_mountains`

**Hoenn**
- Littleroot, Oldale: bca default_small
- Petalburg: bca default_mid
- Rustboro: `repurposed_structures:village_mountains`, plus a Devon one-off if one turns up
- Dewford: `ctov:small/village_beach` → bca fighting_small
- Slateport: `ctov:large/village_beach` → bca default_large. Slateport is big but has no department store in the games, so a harbour look beats the store.
- Mauville: CCS kit → bca default_large
- Verdanturf: bca fairy *(5.x)* → RS cherry
- Lavaridge: `ctov:medium/village_mesa` (hot-spring look needs a custom piece)
- Fallarbor: `ctov:small/village_desert`, re-themed with an ash processor if wanted
- Fortree: `ctov:large/village_jungle_tree` (its biome is forced to jungle by the id; the trees come with it)
- Lilycove: bca default_large, with `ctov:large/village_beach` pieces nearby. Both can't be one village, so see 4.4 districts.
- Mossdeep: FUT custom → `ctov:medium/village_beach`
- Sootopolis: `terralith:fortified_village` → bca default_mid
- Ever Grande: keep `cobbleverse:hoenn_league`
- Pacifidlog: add the town to the atlas, then `joshie:ocean_village` / bca water *(5.x)*

**Sinnoh**
- Twinleaf: bca default_small
- Sandgem: `ctov:small/village_beach`
- Jubilife: HIR custom → `ccs:saffron`-kit → bca default_large
- Oreburgh: `ctov:large/village_mountain` → RS mountains
- Floaroma: bca fairy *(5.x)* → RS cherry
- Eterna: `repurposed_structures:village_cherry` → bca dark_mid
- Hearthome: CCS kit with European houses → bca default_large
- Solaceon: bca default_small, with Cobblemon ruins swapped in
- Celestic: `terralith:fortified_village` → RS cherry → bca dark_small
- Veilstone: bca fighting_large (current; already fits)
- Pastoria: `ctov:large/village_swamp`
- Sunyshore: FUT custom → `ctov:large/village_beach`
- Canalave: `ctov:large/village_beach`
- Snowpoint: bca ice *(5.x)* → `ctov:large/village_mountain_alpine` → `minecraft:village_snowy`
- Fight Area: `ctov:small/village_beach`
- Survival Area: RS mountains
- Resort Area: `ctov:small/village_beach`

**Unova**
- Nuvema, Accumula, Floccesy, Anville: bca default_small
- Striaton, Nacrene: CCS kit, Nacrene with a brick palette → bca default_mid
- Castelia, Black City: HIR custom → `ccs:saffron` → bca default_large
- Nimbasa: bca default_large, plus a Ferris wheel one-off later
- Driftveil, Virbank: `ctov:large/village_beach`
- Mistralton, Aspertia: bca default_mid
- Icirrus: `ctov:medium/village_swamp` with snow, or bca ice *(5.x)*
- Opelucid: FUT custom → bca default_large
- Lacunosa: `terralith:fortified_village`
- Undella: `ctov:small/village_beach`
- Lentimas: `ctov:small/village_desert_oasis` → `minecraft:village_desert`
- Humilau: `joshie:ocean_village` → `ctov:large/village_swamp` (stilts)

### 4.4 Custom work

1. **A Cobble Regions-owned "pokecity" datapack**, our own files only.
   - New `lithostitched:jigsaw` structures that reuse CCS's pools through `pool_aliases`. That's exactly how CCS themes its own towns, and MIT allows it.
   - Add our own high-rise and futuristic house pools: Castelia, Jubilife and Goldenrod towers, Mossdeep and Sunyshore white/glass.
   - This is the only route to HIR and FUT, because no pack provides them.
2. **Palette re-themes through processor lists** (block replacement) rather than edited NBTs: ash for Fallarbor, brick for Nacrene, white quartz for Mossdeep and Sootopolis, snow for Icirrus.
   - Safe for bca (ARR) and CTOV (ND) because their files are never copied. A runtime processor in our own structure JSON pointing at their pools is the grey-zone minimum. Ask the authors before shipping publicly.
   - MIT CCS pieces can be copied freely.
3. **Districts for big cities.** A 16-tile big city is about 320 blocks across. CCS cities are about 122 and bca large about 232, so one village fills the middle and the rest is empty. Cobble Regions could place 2–4 villages per big city: a core plus a harbour or residential district, for example Lilycove's store plus a beach district, or Castelia's towers plus a pier. That needs a small Cobble Regions feature: a list of `(village, cell offset)` per town.
4. **Missing landmarks**, as buildings to source or build: Sprout Tower, Pokémon Tower (Lavender has CCS's), Lighthouse (Olivine, Sunyshore), Space Center, Devon Corp, Radio Tower (exists), Ferris wheel, Snowpoint Temple (exists, `cobbleverse:snowpoint_temple`), Canalave library, Celestic shrine.
5. **Converter change.** Replace `THEMED_VILLAGE` and the `BIG_CITIES` rule with a per-town `VILLAGE_STYLE` table: town → ordered id list, as in 4.3. Also make `maxBuildings` default to 0 for hand-designed sets such as CCS.

### 4.5 Risks

- **Dependencies and versions.** CCS needs CobbleDollars ≥ Beta-6.1 (the pack has Beta-5.1). Changing a COBBLEVERSE-pinned mod may break other pack datapacks. CCS is labelled in development and changes weekly, so pin a version. BCA 5.x is an RC with breaking id moves (`one_off/`).
- **Duplicated content.** CCS adds its own gyms, Pokémon Centers, NPCs and trainers. Cobble Regions swaps COBBLEVERSE gyms onto the largest building, which may or may not be the CCS gym, so two gyms per town is possible. Either drop the COBBLEVERSE gym for CCS towns or blacklist CCS gym pieces. CCS also has its own `ccs:towns` structure set (spacing 30). Random CCS towns must be banned outside Cobble Regions towns, the way random villages are. CTOV, T&T and Tidal Towns also add their own structure sets and biome-driven spawns, so check that `randomVillages: false` covers them (they may not all be tagged `#minecraft:village`).
- **Biome-locked placement checks.** RS `generic_jigsaw_structure` has terrain-height checks and Tidal Towns expects `deep_ocean`. With Cobble Regions' `b -> true` the biome check is skipped, but height and liquid checks may still fail. Floating villages need a water tile, not a flattened town tile, which may need a "water town" mode in Cobble Regions.
- **Size against tiles.** CTOV large is about 160 blocks and fits a 4-tile town. CCS cities are about 122 and look sparse in 9–16 tile cities; see districts above. Pallet (about 78) fits easily.
- **Performance.** CTOV is 8 MB, and size-20 Lithostitched grids (CCS) generate many pieces. One per town is fine. Avoid enabling all their random spawns worldwide.
- **Licensing.** Distribution by reference (manifest) is fine for all the recommended packs. Bundling jars or datapacks in a zip needs per-author permission for ARR projects (BCA, Tidal Towns, qrafty, Lily Pad). CTOV (ND) forbids modified copies. CCS (MIT) is unrestricted.
- **Terralith.** Every recommended pack is stated or tested as Terralith-compatible, except Moog's Missing Villages, which is explicitly incompatible and is not recommended.

## 5. Later regions (brief)

- Kalos: Lumiose = Paris HIR/MOD; Shalour, Cyllage = coastal; Laverre = TRE (giant tree); Snowbelle = SNW.
- Alola: tropical RES/PRT; Po Town = ANC (walled, dark).
- Galar: British: Hammerlocke = castle city, Motostoke = industrial brick, Circhester = SNW stone.
- Paldea: Spanish/Mediterranean, where T&T's `exclusives/village_mediterranean` and `village_iberian` fit well.
- Hisui: Jubilife Village = Meiji-era Japanese EAS.

## 6. Open questions for the user

1. May the pack's pinned versions change? (CobbleDollars Beta-5.1 → ≥ 6.1 for CCS; BCA 4.1.6 → 5.x for ice, fairy and water villages.)
2. In Kanto, should CCS replace the bca villages fully, and which gym wins: COBBLEVERSE's or CCS's?
3. Is the world/pack only for private use, or distributed? That decides how strict the ARR/ND rules are and whether palette re-themes of bca or CTOV are acceptable.
4. Should Pacifidlog be added to the Hoenn atlas as a water town? And do floating towns need a Cobble Regions "town on water" mode?
5. Is a "districts" feature (several villages per big city) worth building, or is one bigger village enough?
6. How much custom building is acceptable for HIR and FUT (Castelia, Jubilife, Mossdeep, Sunyshore, Opelucid), given no pack provides skyscrapers?
