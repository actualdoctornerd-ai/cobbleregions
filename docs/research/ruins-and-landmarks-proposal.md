# Ruins and landmarks: what they look like, and what can stand in for them

Research notes for the non-city sites of Kanto, Johto, Hoenn, Sinnoh and Unova: what each site looks like in the games, which structure ids in the COBBLEVERSE test pack fit it, and placement specs Cobble Regions could use. Nothing here has been tested in game.

Sources: `regions/atlas/conversion-report.md`, `tools/convert_atlas.py`, the atlas `region-plans.json`, the generated `config/cobbleregions/*.places.json` on the test server, and every `data/*/worldgen/structure/*.json` in `cobbleverse-test-server/mods/*.jar`, `datapacks/*.zip` and `datapacks/extra/*.zip` (318 ids, plus vanilla). Template sizes were read from the `.nbt` files and are given as W×H×D blocks.

## 1. Limits that shape the proposals

- **A cavern holds one structure, at its centre, and its roof is 12 blocks high.** Every cavern in the places files has `height: 12`. Anything taller than about 10 blocks cuts the roof, or gets dropped if the clash check covers Cobble Regions' own pieces (`StructureMixin` exempts them, so it would cut the roof). Section 6 proposes letting the cavern height grow with its structure.
- **A landmark is one structure at one point.** There's no cluster mode, so the "field of ruins" ideas below need a small new feature (section 6). Until then, a cluster can be written as several landmarks with their own atlas points.
- **Forced placement ignores biome.** The README says forced structures go to the cell centre even where the biome wouldn't allow them, so a Cobblemon ruin tagged `#cobblemon:is_jungle` can still stand in Johto plains.
- **Each legendary or story structure is placed once, and its random copies are banned.** Re-using `cobbleverse:legendary/regirock` and its siblings for Sinnoh's regi ruins would need that rule relaxed for them.

## 2. Unused structures in the pack worth knowing

| Id | Size | What it is | Natural spawn |
|---|---|---|---|
| `cobbleverse:secret_garden` (Hoenn DP) | 126×84×59 | Cherry and petal garden island with dragon and psychic gems, so a Latios/Latias site, i.e. **Southern Island** | deep lukewarm ocean, raw_generation |
| `cobbleverse:split_decision_temple` (Sinnoh DP) | 48×20×35 | Sandstone and red-sandstone regi-style temple (Regieleki/Regidrago, Galar) | hot shrubland |
| `cobbleverse:crown_cemetery` (main DP) | 45×24×47 | Deepslate graveyard with cobwebs, lecterns and ghost gems | old-growth pine taiga |
| `cobbleverse:crown_spire` (main DP) | 41×38×49 | Icy prismarine/sky-tumblestone spire (Crown Tundra) | snowy plains |
| `cobbleverse:dawn_tower`, `dusk_tower` | 46×90×45 | Purpur/End-stone towers with command blocks (End) | end highlands; don't move to the overworld |
| `cobbleverse:dyna_tree` | 48×59×50 | Galar Dyna Tree (cherry) | sakura grove |
| `cobbleverse:mythical/mew` | 37×25×39 | Mossy jungle ruin with ancient Poké Balls | jungle |
| `cobbleverse:mythical/jirachi`, `mythical/deoxys`, `mythical/manaphy` | — | Mythical sites | random spawns now |
| `legendarymonuments:distortion_portal` | 5×2×5 | Giratina portal pad | — |
| `legendarymonuments:giratina_island` | 43×43×38 tiles | Distortion World island | — |
| `legendarymonuments:*_shrine` (4), `outskirt_stand`, `eternatus_cocoon` | ~21×18×27 | Paldea and Galar sites | — |
| `mega_showdown:archaeological_site` | 15×11×15 | Dig site with brushable blocks | — |
| `mega_showdown:observatory` | 16×23×16 | Domed observatory | — |
| `mega_showdown:megaroid`, `mega_site` | 13×14×13 | Meteorite / Mega Stone site | — |
| `mega_showdown:wishing_weald` | 28×12×28 | Forest glade | — |
| `cobblemon:ruins/*` (30 ids) | 7×6×7 jigsaw rooms up to 33×15×33 | Henges, crypts, Gimmighoul towers, sand towns, forge, bunker | per biome tag |
| `cobblemon:habitats/*` (29 ids) | ~8–30 wide | Berry patch, ponds, meteorite impact, natural lightning rod, thermal vents, icebergs… | per biome |
| `terralith:mage_tower_*` (5), `terralith:spire` | 24×58×24; spire 107 wide and over 100 tall | Stone and wood wizard towers (with illager mobs); the frozen blackstone Spire | per biome |
| `terralith:underground/*` | small | Old refinery, mining outpost, frosted dungeon, sunken tower, cabins | underground |
| `repurposed_structures:*` (107) | vanilla sizes | Themed mansions (desert, oak, birch, taiga, snowy, savanna, jungle, mangrove), pyramids, mineshafts, land ruins, ocean temple… | per biome |
| `minecraft:*` (vanilla) | — | `trail_ruins`, `trial_chambers`, `stronghold`, `mansion`, `desert_pyramid`, `ocean_ruin_warm`, `shipwreck`, `mineshaft`, `ancient_city` | — |

## 3. Site by site

Status key: **placed** = already in the conversion; **fit** = my verdict on the current choice; **proposal** = what to add or change.

### Kanto

| Site (atlas) | What it is in the games | Status / fit | Proposal |
|---|---|---|---|
| Mt. Moon (LM B, cavern C1) | Rocky multi-level cave; Moon Stones, a meteorite crater, fossils | Cavern, empty | Cavern floor: `cobblemon:habitats/meteorite_impact` (16×8×16, fits under 12). Alternative: `mega_showdown:megaroid` (14 tall, needs height 18). |
| Rock Tunnel (LM D, C2) | Pitch-dark cave route | Cavern, empty | Leave empty; darkness is the point. |
| Power Plant (LM E, K2) | Abandoned power station by a river; Zapdos inside | Placed: `cobbleverse:legendary/zapdos` (31×66×29 sandstone/copper tower) | Good enough (the legendary site matters more). Optional neighbour: `terralith:underground/old_refinery` as the plant ruin. |
| Seafoam Islands (G, K1, C5) | Twin islets over ice caves with currents | Placed: `legendary/articuno` on a raised island; ice cavern C5 empty | Fit good. Cavern floor: `cobblemon:habitats/drifting_icebergs` or `carved_ice_spikes` (≤11 tall). |
| Cerulean Cave (K4, C4) | Late-game flooded cave; Mewtwo in the deepest room | Cavern, empty; **no Mewtwo structure in the pack** | Stopgap: `cobblemon:ruins/crumbling_arch_ruins` (30×23×27, natively a cave ruin) on the floor, cavern height 26. Real gap. |
| Victory Road (C6, K3) | Boulder-puzzle cave to Indigo | Placed: `legendary/moltres` as a surface landmark | Moltres tower is fine; cavern C6 can stay empty. |
| Indigo Plateau (A) | League | Placed: kanto_league and johto_league | Fine. |
| Pokémon Mansion (K5, Cinnabar) | Burned-out research mansion | Not placed | `repurposed_structures:mansion_savanna` (acacia, looks warm and weathered) as a STORY_LANDMARK next to Cinnabar, or `minecraft:mansion`. Island space is tight: check footprint. |
| Pokémon Tower (Lavender, town) | Grave tower | Not placed | `cobbleverse:crown_cemetery` as a TOWN_BUILDING/STORY_LANDMARK for Lavender. A tower add-on: `cobblemon:ruins/temperate_gimmi_tower` beside it. |
| Safari Zone (F) | Fenced reserve of ponds and grassland; rest houses | Biome only | Cluster (section 6): `cobblemon:habitats/freshwater_pond`, `berry_patch`, `lush_peat_bog`, plus `minecraft:abandoned_camp_swamp` (VanillaBackport) as the rest house, N=4, R=160. |
| Diglett's Cave (C3) | Long tunnel | Tunnel | Nothing needed. |
| Tohjo Falls (H, K7) | Waterfall cave | Cavern | Nothing needed. |

### Johto

| Site | What it is in the games | Status / fit | Proposal |
|---|---|---|---|
| **Ruins of Alph** (LM C, J7, cavern C9 "chambers", depth 64) | Grass field by a river with four small square stone chambers (sliding-tile puzzles, Unown walls), a research centre, and inner chambers below | Cavern, empty; surface nothing | **Surface cluster** around LM C: `cobblemon:ruins/stonjourner_henge_ruins`, `sol_henge_ruins`, `luna_henge_ruins` (rings of 7×6×7 stone rooms) and `toppled_pillars_ruins`, N=4 at R≈120. Centre: `minecraft:trail_ruins` (buried, archaeology), which reads as an excavation. **Cavern floor:** `mega_showdown:archaeological_site` (15×11×15, fits height 12). |
| Bell Tower / Burned Tower (J1, J2) | Tall pagoda; burned-out tower with basement | Placed in Ecruteak | Good. |
| Sprout Tower (Violet, town) | Tall wooden pagoda | Not placed | `terralith:mage_tower_autumn` (24×58×24, mangrove/spruce wood) as a Violet TOWN_BUILDING. It spawns illager mobs, so test or strip them. |
| Ilex Forest shrine (J4) | Small wooden shrine in a dark forest | Placed: `celebi_shrine` | Good. |
| Whirl Islands (I, J3, C8) | Four rocky islets, waterfall basement with Lugia | Placed: `whirl_island` on open water | Good. |
| Slowpoke Well (C3) | Shallow well cave | Cavern | Nothing. |
| Union / Dark Cave, Ice Path, Mt. Mortar, Mt. Silver | Caves | Caverns, empty | Ice Path: `cobblemon:habitats/carved_ice_spikes`; Mt. Silver: optional `cobblemon:habitats/thermal_crevices`. |
| Dragon's Den (C6) | Cave lake with a small dragon shrine on an islet | Cavern, empty | `cobblemon:ruins/ancient_dais_ruins` (21×15×21, braziers, dais) on the floor, height 18. Closest shrine-like piece. |
| Team Rocket Hideout (Mahogany) | Secret base under a shop | Not placed | `cobblemon:ruins/hidden_bunker_ruins` (11×19×9, natively buried at −15) as a STORY_LANDMARK beside Mahogany. |
| Embedded Tower (J6, HGSS) | Stone tower on Route 47 cliffs | Not placed | `terralith:mage_tower_winter` or `cobblemon:ruins/temperate_gimmi_tower`. Low priority. |
| Safari Zone (H) | Reserve | Biome only | Same habitat cluster as Kanto's. |
| Lake of Rage, National Park | Lake; flower park | Biome | National Park: `cobblemon:habitats/flowerbed_clearing` as a centrepiece (optional). |
| Olivine Lighthouse, Battle Tower / Frontier | Lighthouse; battle complex | — | **Gap** (no lighthouse or arena in the pack). |

### Hoenn

| Site | What it is in the games | Status / fit | Proposal |
|---|---|---|---|
| Desert Ruins (H4) | Small sandstone ruin rising from the Route 111 desert; Braille chamber with Regirock | Placed: `legendary/regirock` | Good. Add dressing around it: `cobblemon:ruins/deserted_monument_ruins` and `deserted_gimmi_tower` within R=100. |
| Island Cave (H5) | Cave on a Route 105 islet; Regice | Placed on a raised island | Good. |
| Ancient Tomb (H6) | Small tomb on Route 120; Registeel | Placed | Good. |
| Sealed Chamber (H3) | **Underwater** stone chamber off Route 134 with Braille walls; opens the regi tombs | Not placed | `repurposed_structures:temple_ocean`, or `minecraft:ocean_ruin_warm`, on the seabed (needs a "seabed" mode or open-water placement that keeps OCEAN_FLOOR). Alternative: `cobblemon:ruins/submerged_forge_ruins` (27×48×25, deep ocean floor). |
| Mt. Pyre (E) | Island mountain: tomb hall at the base, graveyard summit with an orb shrine | Not placed | `cobbleverse:crown_cemetery` at LM E (surface, summit if the atlas puts it there). Strong match. |
| Weather Institute (D) | Research building on Route 119 | Not placed | `mega_showdown:observatory` (16×23×16). |
| Meteor Falls (C, C3) | Waterfall caves where a meteor fell | Cavern, empty | Cavern floor: `mega_showdown:megaroid` (13×14×13, height 18) or `cobblemon:habitats/meteorite_impact` (fits now). |
| Granite Cave (C1) | Cave with Steven in the back room | Cavern, empty | Optional `mega_showdown:mega_site`. |
| New Mauville (C9) | Abandoned underground generator | Cavern, empty | `terralith:underground/old_refinery` on the floor (check its height). |
| Scorched Slab (C10) | Cave below a lake | Cavern | Nothing. |
| Shoal Cave (F, C5) | Tidal ice cave | Cavern | `cobblemon:habitats/snowy_grotto` (optional). |
| Seafloor Cavern (H, H15, C6) | Sub-seabed dungeon; Kyogre's awakening chamber | Cavern, empty | `cobblemon:shipwreck_coves/submerged_shipwreck_cove` or `ruins/submerged_forge_ruins`. |
| Cave of Origin (H1) | Cave under Sootopolis | Placed: `legendary/kyogre` on open water, 7 tiles off | OK, given Kyogre's structure is a sea build. |
| Magma Hideout (H16) | Volcano-side base on Jagged Pass | Placed: `legendary/groudon` (93×64×95 sea build), **17 tiles (~1,360 blocks) off** | Poor positional fit. Either relabel it "Groudon island" and anchor it in the nearest sea, or accept it. Magma/Aqua hideouts themselves are a **gap**. |
| Sky Pillar (G, H2) | Tall ruined tower on a sea island | Placed | Good. |
| Southern Island (not in the atlas) | Small island with a tree and the Eon Ticket Latios/Latias | — | **Add an atlas point** in the southern sea (e.g. south of Route 131) and place `cobbleverse:secret_garden` as a SEA_STRUCTURE (needs ~4 tiles of open water; it's 126 wide). Highest-value unused piece. |
| Abandoned Ship (Route 108, not in the atlas) | Half-sunk liner | — | `minecraft:shipwreck` on open water; optional new atlas point. |
| Battle Frontier, Trick House, Mirage Island | — | — | **Gap.** |

### Sinnoh

| Site | What it is in the games | Status / fit | Proposal |
|---|---|---|---|
| **Solaceon Ruins** (cavern C7, depth 64) | Underground maze of many small square stone rooms joined by stairs and passages, Unown on the walls | Cavern, empty | Best match: `minecraft:stronghold` (stone-brick maze of corridors and small rooms) placed **buried** at the cavern depth instead of the cavern (section 6, "buried" mode). Second choice: `minecraft:trial_chambers` (a maze of rooms, but copper/tuff and modern-looking). If it has to stay a cavern: `cobblemon:ruins/deserted_monument_ruins` (≤10 tall pieces) on the floor. Turnback Cave's room maze is already used for Turnback. |
| Old Chateau (in Eterna Forest, LM E) | Haunted two-storey mansion in a dark forest | Not placed | `minecraft:mansion` (dark oak; fits the forest; evokers fit the haunting) at a new atlas point in Eterna Forest. Smaller alternative: `repurposed_structures:mansion_birch`. |
| Iron Island (C11) | Mining island: mine shafts, elevator, Iron Ruins (Registeel, Platinum) | Cavern, empty | Cavern floor: `cobblemon:ruins/hidden_bunker_ruins` as Iron Ruins (height 22), or a `repurposed_structures:mineshaft_stone` buried next to the cavern. |
| Rock Peak Ruins (S13, Route 228) | Small desert-side ruin; Regirock | Not placed (Hoenn's copy is used) | `cobbleverse:split_decision_temple` (sandstone regi temple, 48×20×35). Good fit. |
| Iceberg Ruins (S14, Route 217) | Snow-buried ruin; Regice | Not placed | `cobblemon:ruins/frozen_altar_ruins` (30×28×19). |
| Iron Ruins (S15) | Inside Iron Island | Not placed | See Iron Island. |
| Snowpoint Temple (S12) | Ancient temple, descending floors, Regigigas | Placed | Good. |
| Spear Pillar (S1) | Ruined colonnade on Mt. Coronet's summit | Placed | Good. |
| Lakes Verity/Valor/Acuity (S3–S5) | Lake caverns | Placed (Legendary Monuments) | Good. |
| Turnback Cave (S2) | Maze of rooms; Giratina | Placed | Good. Optional `legendarymonuments:distortion_portal` already fits its portal room. |
| Stark Mountain (S11) | Volcano with Heatran's chamber | Placed | Good. |
| Fullmoon / Newmoon (S6, S7) | Forest islets | Fullmoon placed; Newmoon (Darkrai) not | Newmoon is a **gap**. Stopgap: a Cobble Regions island with `cobblemon:ruins/old_garden_ruins`. |
| Celestic Town shrine (S20) | Small cave shrine with a mural | Not placed | `cobblemon:ruins/ancient_dais_ruins` as a Celestic TOWN_BUILDING. |
| Eterna dragon statue (S19) | Dialga/Palkia statue in the town | Not placed | `cobblemon:ruins/fallen_statue_ruins` (19×15×13) as an Eterna TOWN_BUILDING. |
| Ramanas Park (I, S17) | Walled garden of legendary slates | Not placed | `cobblemon:ruins/old_garden_ruins` (walled garden; 21×48×21 because its walls run deep), optionally plus `cobbleverse:dyna_tree`. |
| Fuego Ironworks, Valley Windworks | Industrial sites | Windworks placed | Ironworks: `terralith:underground/old_refinery` (optional). |
| Grand Underground (C15–C20) | Tunnels and hideaways | Caverns, empty | `cobblemon:habitats/*` matched to sector themes (thermal_crevices NE, snowy_grotto N, lush_cenote SE). Low priority. |
| Great Marsh | Marsh reserve | Biome | Same habitat cluster as the Safari Zones (`lush_peat_bog`, `freshwater_pond`). |
| Battle Zone / Fight Area, Battle Frontier | — | — | **Gap.** |

### Unova (nothing placed yet)

| Site | What it is in the games | Proposal |
|---|---|---|
| **Relic Castle** (cavern C12, depth 69; Desert Resort LM E) | Sandstone palace swallowed by the desert: a small entrance at the surface, quicksand floors that drop you down several basement levels, Volcarona in the deepest room | Three layers. **Surface** at LM E: cluster `cobblemon:ruins/deserted_town_center_ruins`, `deserted_monument_ruins`, `sunscorched_shaded_ruins` (sand ruins poking out). **Shaft:** `cobblemon:ruins/deserted_tower_ruins` (11×29×11, natively buried 22 deep), which reads as a sunken tower going down. **Cavern floor:** `repurposed_structures:mansion_desert` (a sandstone mansion, multi-floor) with cavern height ~36, or the cheaper `minecraft:desert_pyramid` (height 16). |
| **Dragonspiral Tower** (LM C, U8) | Very tall, old, cylindrical stone tower in Icirrus's wetlands, crumbling, with Reshiram/Zekrom at the top | `terralith:mage_tower_summer` (24×58×24, mossy cobblestone/stone brick with cave vines) on the surface. Bigger, snowy option: `terralith:spire`. Both spawn illager mobs. |
| Celestial Tower (U13) | Stone tower of graves on Route 7, with a bell at the top | `cobblemon:ruins/temperate_gimmi_tower` (stacked stone tower), and `cobbleverse:crown_cemetery` at its foot if Lavender doesn't get it. |
| Abundant Shrine (U6) | Small shrine with a pond and trees on Route 14 | `cobblemon:ruins/ancient_dais_ruins` plus `cobblemon:habitats/freshwater_pond` (cluster N=2, R=40). |
| Giant Chasm (F, U9, C6) | Crater with a forest and a frozen cave; Kyurem | Ice cavern floor: `cobblemon:ruins/frozen_altar_ruins` (30×28×19, height 32), or `cobbleverse:crown_spire` (icy, 38 tall). |
| Chargestone Cave (C2) | Cave of floating electric crystals | Cavern floor: `cobblemon:habitats/natural_lightningrod` (6×16×7, height 20). Real crystals would need a custom feature. |
| Mistralton Cave, Guidance Chamber (C3, U3) | Side cave; Cobalion's chamber | `cobblemon:ruins/crumbling_arch_ruins` (natively a cave ruin, 30×23×27, height 26). |
| Victory Road Trial Chamber (U4) | Terrakion's chamber | `minecraft:trial_chambers`, buried nearby; the name matches too. |
| Rumination Field (U5, Pinwheel Forest) | Clearing; Virizion | `cobblemon:ruins/rooted_arch_ruins` or `toppled_pillars_ruins`. |
| Twist Mountain (B, U15, C4) | Icy mine mountain | `repurposed_structures:mineshaft_icy`, buried next to the cavern. |
| Underground Ruins (U14, beneath Clay Tunnel) | Three regi chambers | Clay Tunnel cavern floor: `cobblemon:ruins/deserted_monument_ruins` (fits now). A second `split_decision_temple` isn't possible if Sinnoh uses it. |
| Entralink (D) | Water-ringed forest grove | `mega_showdown:wishing_weald` (28×12×28). Good fit. |
| N's Castle (U7) | Castle rising up behind the League | `repurposed_structures:mansion_snowy` as a stopgap; a real castle is a **gap**. |
| Strange House (U17) | Haunted house | `terralith:witch_hut` or `repurposed_structures:witch_hut_dark_forest`. |
| Dreamyard (U10) | Ruined research lab | `terralith:underground/old_refinery` or `cobblemon:ruins/deserted_house_ruins`. |
| P2 Laboratory (I, U22) | Island laboratory | `mega_showdown:observatory` (if Hoenn's Weather Institute doesn't take it). |
| Liberty Garden lighthouse (U2) | Island lighthouse; Victini | **Gap** (no lighthouse). |
| Reversal Mountain, Relic Passage, Seaside Cave, Cave of Being, Wellspring, Challenger's Cave | Caves | Leave empty, or add `cobblemon:habitats/thermal_crevices` in Reversal Mountain. |
| Battle Subway, PWT | — | Town buildings; **gap**. |

## 4. Gaps, and packs that could fill them

| Missing kind | Sites | Candidate pack | Notes |
|---|---|---|---|
| Castle / palace | N's Castle, Relic Castle | [Dungeons and Taverns](https://modrinth.com/datapack/dungeons-and-taverns): Lone Citadel, Illager Manor, Desert Ruins, Shrines, Shrine Tower, Undead Crypt | 1.21.x, datapack or Fabric, **ARR**; ordinary structure ids (`nova_structures:*`), so it fits Cobble Regions' id-based placement |
| | | [When Dungeons Arise](https://modrinth.com/mod/when-dungeons-arise): 30+ big structures (palaces, castles, towers) | 1.21–1.21.1 Fabric, **ARR**, needs Cloth Config |
| Towers | Dragonspiral, Celestial, Sprout, lighthouses | [Structory: Towers](https://modrinth.com/datapack/structory-towers): biome-themed towers (outposts, fire towers…) | 1.21.x, datapack/Fabric, Stardust Labs License |
| Many small ruins | Ruins of Alph field, Solaceon dressing | [Philip's Ruins](https://modrinth.com/datapack/philips-ruins): 190+ ruin variants | 1.21–1.21.1 Fabric, **ARR** |
| | | [Explorify](https://modrinth.com/datapack/explorify) | 1.21.x, **ARR**; I couldn't see the structure list |
| Better buried desert temple | Relic Castle | [YUNG's Better Desert Temples](https://modrinth.com/mod/yungs-better-desert-temples) | LGPL-3.0; it **replaces** `minecraft:desert_pyramid` and adds no new id. With it, a forced `desert_pyramid` becomes a puzzle temple. |
| Lighthouse, battle arena (Battle Tower/Frontier/Trainer Tower), Mewtwo lair, Darkrai island, villain hideouts | — | None found that is clearly id-based for 1.21.1 | Probably a custom datapack of our own templates |

I didn't download or open any of these, so their actual ids and sizes need checking before relying on them. Most are ARR, which is fine for a private pack but not for redistributing their files.

## 5. Placement specs (ready to drop into the converter tables)

Modes: `surface` = normal landmark; `cavern` = the cavern's `structure` field; `water` = SEA_STRUCTURES; `island` = raised islet; `town` = TOWN_BUILDINGS; `beside` = STORY_LANDMARKS (dx, dy); `cluster` / `buried` / `seabed` = new (section 6).

**Work with what Cobble Regions has today:**

```
# cavern floor (fits the current 12-block roof)
Kanto   Mt. Moon                 cavern  cobblemon:habitats/meteorite_impact
Kanto   Seafoam Islands          cavern  cobblemon:habitats/drifting_icebergs
Johto   Ruins of Alph · chambers cavern  mega_showdown:archaeological_site
Johto   Ice Path                 cavern  cobblemon:habitats/carved_ice_spikes
Hoenn   Meteor Falls             cavern  cobblemon:habitats/meteorite_impact
Unova   Clay Tunnel              cavern  cobblemon:ruins/deserted_monument_ruins

# surface landmarks at existing atlas points
Hoenn   Mt. Pyre (LM E)          surface cobbleverse:crown_cemetery
Hoenn   Weather Institute (LM D) surface mega_showdown:observatory
Sinnoh  Rock Peak Ruins (S13)    surface cobbleverse:split_decision_temple
Sinnoh  Iceberg Ruins (S14)      surface cobblemon:ruins/frozen_altar_ruins
Sinnoh  Ramanas Park (LM I)      surface cobblemon:ruins/old_garden_ruins
Unova   Dragonspiral Tower (U8)  surface terralith:mage_tower_summer
Unova   Celestial Tower (U13)    surface cobblemon:ruins/temperate_gimmi_tower
Unova   Abundant Shrine (U6)     surface cobblemon:ruins/ancient_dais_ruins
Unova   Entralink (LM D)         surface mega_showdown:wishing_weald
Unova   Strange House (U17)      surface terralith:witch_hut
Unova   P2 Laboratory (LM I)     island  mega_showdown:observatory   # if not used for Hoenn
Unova   Rumination Field (U5)    surface cobblemon:ruins/rooted_arch_ruins
Unova   Desert Resort (LM E)     surface cobblemon:ruins/deserted_town_center_ruins

# town buildings / beside town
Kanto   Lavender                 town    cobbleverse:crown_cemetery   # Pokémon Tower (instead of Mt. Pyre, or both if copies are allowed)
Kanto   Cinnabar                 beside  repurposed_structures:mansion_savanna (1, 0)   # Pokémon Mansion
Johto   Violet                   town    terralith:mage_tower_autumn  # Sprout Tower
Johto   Mahogany                 beside  cobblemon:ruins/hidden_bunker_ruins (0, 1)     # Rocket Hideout
Sinnoh  Eterna                   town    cobblemon:ruins/fallen_statue_ruins           # dragon statue
Sinnoh  Celestic                 town    cobblemon:ruins/ancient_dais_ruins            # only if Abundant Shrine doesn't use it

# sea
Hoenn   Southern Island (new atlas point, south sea)  water(4) cobbleverse:secret_garden
```

**Need a taller cavern roof** (height = structure height + 4):

```
Johto   Dragon's Den        cavern h18  cobblemon:ruins/ancient_dais_ruins
Kanto   Cerulean Cave       cavern h26  cobblemon:ruins/crumbling_arch_ruins
Sinnoh  Iron Island         cavern h22  cobblemon:ruins/hidden_bunker_ruins   # Iron Ruins (if not used at Mahogany)
Unova   Giant Chasm         cavern h32  cobblemon:ruins/frozen_altar_ruins    # if Iceberg Ruins doesn't take it; else cobbleverse:crown_spire h42
Unova   Mistralton Cave     cavern h26  cobblemon:ruins/crumbling_arch_ruins  # if Cerulean doesn't take it
Unova   Chargestone Cave    cavern h20  cobblemon:habitats/natural_lightningrod
Unova   Relic Castle        cavern h36  repurposed_structures:mansion_desert  # cheap option: minecraft:desert_pyramid h16
```

**Need the new modes:**

```
Johto   Ruins of Alph (LM C)  cluster N=4 R=120  centre minecraft:trail_ruins;
        ring cobblemon:ruins/stonjourner_henge_ruins, sol_henge_ruins, luna_henge_ruins, toppled_pillars_ruins
Kanto/Johto Safari Zone, Sinnoh Great Marsh  cluster N=4 R=160
        cobblemon:habitats/freshwater_pond, berry_patch, lush_peat_bog, minecraft:abandoned_camp_swamp
Hoenn   Desert Ruins (H4)     cluster N=2 R=100 around the regirock landmark
        cobblemon:ruins/deserted_monument_ruins, deserted_gimmi_tower
Sinnoh  Solaceon Ruins        buried at the C7 depth (64)  minecraft:stronghold   # replaces the empty cavern
Sinnoh  Old Chateau           surface, new atlas point in Eterna Forest  minecraft:mansion
Unova   Relic Castle shaft    buried  cobblemon:ruins/deserted_tower_ruins, at LM E, linking the surface ruins and the cavern
Unova   Victory Road (U4)     buried  minecraft:trial_chambers
Unova   Twist Mountain        buried  repurposed_structures:mineshaft_icy next to cavern C4
Hoenn   Sealed Chamber (H3)   seabed  repurposed_structures:temple_ocean
Hoenn   Seafloor Cavern       cavern or seabed  cobblemon:ruins/submerged_forge_ruins
```

**Atlas changes:**
- Add **Southern Island** (Hoenn, south sea) and optionally the **Abandoned Ship** (Route 108).
- Add an **Old Chateau** point inside Eterna Forest (LM E's description already says "Old Chateau build").
- Consider re-anchoring **H16** (Groudon) to sea near its story area, or relabel it; today it lands about 1,360 blocks from Mt. Chimney.
- Mark Sinnoh S13–S15 and Unova U14 as non-legendary-pattern sites, or allow the regi structures a second copy.

## 6. Small Cobble Regions features these specs assume

1. **Cavern height from structure:** when a cavern has a `structure`, use `max(height, structureHeight + 4)`. The converter already knows template sizes, or could look them up the way this report did.
2. **Cluster landmarks:** `structure: [...]`, `cluster: {count, radius}`, placing the first at the centre and the rest on free land within the radius, each taking its own spot like a landmark does now.
3. **Buried mode:** a landmark placed with its origin `depth` blocks below the natural ground and no cavern. The Request already takes a Y supplier (`CobbleRegionsState` line ~133), so this is mostly plumbing. Strongholds use concentric-rings placement, so forced placement of `minecraft:stronghold` needs a test.
4. **Seabed mode:** the open-water search, but with the structure's Y set to the ocean floor (OCEAN_FLOOR_WG).
5. **Mob cleanup (optional):** Terralith mage towers and vanilla mansions spawn illagers, which a Pokémon world may not want. Consider a processor or post-place pass, or accept them.

## 7. Open questions

- Is it OK to reuse a structure in two places (e.g. `crown_cemetery` for both Pokémon Tower and Mt. Pyre; the Hoenn regi temples again in Sinnoh)?
- Are illager mobs acceptable in towers and mansions (Dragonspiral, Sprout Tower, Old Chateau)?
- Should Solaceon Ruins become a buried stronghold (end portal included) or a trial chamber, or stay a cavern?
- Should anything be added for gaps (lighthouses, battle facilities, N's Castle, Mewtwo, Darkrai), via one of the packs above or our own templates?
- Is it worth moving Groudon's structure nearer Mt. Chimney?
