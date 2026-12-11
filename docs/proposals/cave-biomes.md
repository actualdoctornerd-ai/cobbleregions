# Proposal: cave biomes with their own spawn tables

Edit anything here: move species between rarities, strike them, add others, answer the **Your call** lines. I'll
implement what comes back.

## How it works

- Each major cave gets a custom biome (`cobbleregions:<cave>`), set only in its underground volume. Minecraft stores
  biomes in 4-block cubes, so the ground above the cave keeps its own biome and spawns. The F3 screen and map mods
  show the cave's name.
- Decorations (ores, dripstone, moss, ice...) come from the biome, so each cave biome copies the feature list of a
  base biome that fits it (stony cave, dripstone caves, frozen caves, lush caves, deep dark...).
- On top of that, each cave has a theme (`THEME_OF` in `tools/gen_cave_biomes.py`): lush, crystal, dark, volcanic, ice
  or stone. The theme adds floor and ceiling patches (`cave_decor/*` features: moss and vines, amethyst, sculk, magma
  and basalt, ice, rubble). None start near a cave route's walkway (`FeatureStartMixin`).
- A natural cavern's floor dips fill with water, or lava in volcanic caves, up to a line 8 blocks under its floor
  (`Columns` sets `Column.poolTop`, `CavePaint.fillPool` fills it, `CarverGuardMixin` keeps carvers out of
  it). Routes and trails that run below the line keep dry, with a shore beside them.
  Check spots (seed 5631482889): Mt. Silver (-2420, 52, 230), Dark Cave (-3380, 6, -580).
- Spawns are ours: a Cobblemon spawn file per cave lists the species below, each only in that cave's biome. Nothing
  from COBBLEVERSE is shipped.
- All encounter tables were looked up on Bulbapedia and Serebii (HeartGold/SoulSilver, Omega Ruby/Alpha Sapphire,
  Platinum, Black 2/White 2; older games where a cave isn't in those). The full research, with levels, methods,
  floors and version exclusives, is in `docs/proposals/cave-encounters/`.

## Rarity rules used for the draft

The pack's spawn buckets are common 90.5, uncommon 8, rare 1 and ultra-rare 0.2 (out of ~100). Cobblemon picks a bucket
first, then a species in it by weight, so the buckets keep the games' order (rarer slots stay rarer) without copying
their exact percentages.

| Species | Bucket |
|---|---|
| On the game's table at 20%+ | common |
| On the game's table at 5-19% | uncommon |
| On the game's table under 5%, or only from a special slot (Rock Smash, DexNav, dust cloud, rustling grass, swarm, Poké Radar, ripples) | rare |
| Newer-generation species added to fill the cave out (marked **+**) | rare |

- A whole evolution tree spawns in **one** bucket (P-21): the bucket its commonest game species has above. The tables
  below list only the games' own species and the additions; the generator adds every missing stage, earlier and later.
- Inside the bucket each stage weighs a bit under half (0.45) of the one it evolves from, shared among branches.
- **Ultra-rare** is for pseudo-legendary lines (on a cave's own game table they are rare instead) and the rarest Pokémon
  (the Larvesta and Gimmighoul lines here). No legendaries: those with a structure in the pack are met there, and none
  without one has been added.
- The number after a species is its weight inside the bucket (its in-game rate; `·` = a special slot with no rate).
  **+** = newer generation addition.
- Rock Smash and Headbutt rates count a fifth (you have to smash or shake for them). The HeartGold/SoulSilver radio
  slots (Hoenn/Sinnoh Sound) and outdoor grass beside a cave are left out.
- One-off encounters (legendaries, gifts, trades, statics) aren't spawned; they're listed per cave.
- "Water" spawns appear in the cave's water (surf and fishing tables combined).

**Decided (2026-12-04):**
1. Only these tables spawn in a cave biome (no generic cave spawns).
2. Levels: Cobblemon's usual level range for the species, raised to at least 20; a last stage whose usual range reaches
   55+ spawns at 55-65 (Gible 20-30, Garchomp 55-65).
3. The named route caves become biomes too.
4. Gible is uncommon in Wayward Cave.

**Decided (2026-12-07, P-11):** no cave's spawns may be bland. The generator (`tools/gen_cave_biomes.py`) applies these
on top of the tables below:
1. Every species' whole evolution line spawns (how, now: P-21).
2. The common bucket (~90% of encounters) holds at least 5 evolution lines on the cave floor. The cave's most
   frequent uncommon game species move up first, then its additions (+); one per line, each at least half the weight
   of the lightest game common. Where that wasn't enough, additions were written in as common: Bagon and Jangmo-o
   (Dragon's Den), Aron (Rusturf Tunnel), Slugma (Scorched Slab), Spheal (Shoal Cave).

**Decided (2026-12-10, P-21):** "an entire evolution tree should be present at the same tier, unless otherwise specified,
with the higher evo's being rarer in that tier. Very rare is reserved for pseudo legendaries, otherwise extremely rare
pokemon, or lower tier legendaries without a structure associated with them." Kept from before: Gible uncommon in Wayward
Cave, Dragon's Den's own table, the Lake of Rage's Magikarp and Gyarados, at least five common lines. Each species is
listed once per biome: one entry on the cave floor, or one in the water and one for the rod (the Pokénav lists every
spawn entry, which is why the Lake of Rage showed its Pokémon two to four times). `gen_cave_biomes.py --check` fails on
anything else.

## Caves with no wild Pokémon in the games

- **Underground Path (Routes 5-6, 7-8):** none. Proposal: no biome.
- **Lake Verity, Valor and Acuity caverns:** small chambers holding only the lake guardians: left out (no biome).
- **Mt. Chimney:** no wild Pokémon; its depths are merged with Fiery Path below.

## Grand Underground (BDSP hideaways)

The games have no rates here: each hideaway has a themed pool. Decided: generally themed, one hideaway theme per
sector (full lists in the research file; the spawn tables are under "Spawn tables" below):

| Sector | Hideaway theme | A few of its species |
|---|---|---|
| southwest | Grassland Cave / Sunlit Cavern | Roselia, Budew, Combee, Cherubi, Hoppip, Sunkern, Mareep, Tropius |
| southeast | Swampy Cave / Bogsunk Cavern | Croagunk, Skorupi, Wooper, Quagsire, Grimer, Tangela, Paras, Venonat |
| central | Rocky Cave / Big Bluff Cavern | Geodude, Onix, Bronzor, Hippopotas, Cubone, Rhyhorn, Aron, Larvitar, Beldum |
| northwest | Riverbank Cave / Still-Water Cavern | Psyduck, Buizel, Barboach, Gible, Tentacool, Shellder, Horsea, Corphish |
| northeast | Dazzling Cave / Stargleam Cavern | Gastly, Misdreavus, Meditite, Chingling, Bronzor, Ralts, Duskull, Sableye, Mawile |
| northern | Icy Cave / Glacial Cavern | Snover, Sneasel, Snorunt, Swinub, Delibird, Spheal, Seel, Beldum |

Newer-generation additions: Roggenrola (rocky, dazzling), Cryogonal (icy), Toedscool (swampy).

## Spawn tables

## Major caves: Kanto / Johto

### Dark Cave
- **Cave floor:**
  - common: Geodude 45, Zubat 34
  - uncommon: Dunsparce 16, Graveler 10, Wobbuffet 8
  - rare: Woobat+ 5, Roggenrola+ 5, Noibat+ 5, Golbat 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Goldeen 70
  - uncommon: Seaking 10

### Slowpoke Well
- **Cave floor:**
  - common: Zubat 82
  - uncommon: Slowpoke 15
  - rare: Wimpod+ 5, Tympole+ 5, Dewpider+ 5, Clobbopus+ 5, Golbat 2
- **Water (surf / fishing):**
  - common: Slowpoke 95, Magikarp 85, Goldeen 70
  - uncommon: Seaking 10, Slowbro 5

### Mt. Mortar
- **Cave floor:**
  - common: Zubat 31, Geodude 20
  - uncommon: Machop 18, Rattata 11, Machoke 8, Graveler 8
  - rare: Timburr+ 5, Throh+ 5, Sawk+ 5, Roggenrola+ 5, Raticate 4, Golbat 1, Marill ·
- **Water (surf / fishing):**
  - common: Goldeen 90, Magikarp 85
  - uncommon: Seaking 10
- one-offs, not spawned: Tyrogue

### Dragon's Den
- **Cave floor:**
  - (superseded 2026-12-09: the maintainer's own table, `EXACT` in tools/gen_cave_biomes.py)
  - common: Bagon+ 5, Jangmo-o+ 5
  - rare: Goomy+ 5, Dreepy+ 5, Axew+ 5
- **Water (surf / fishing):**
  - common: Magikarp 100, Dratini 32
  - rare: Dragonair 3
- one-offs, not spawned: Dratini

### Mt. Silver
- **Cave floor:**
  - common: Ursaring 22, Donphan 22, Quagsire 21
  - uncommon: Golduck 14, Heracross 10, Sneasel 8, Teddiursa 6, Phanpy 6, Onix 6, Aipom 6, Larvitar 5, Golbat 5
  - rare: Frigibax+ 5, Druddigon+ 5, Deino+ 5, Cubchoo+ 5, Steelix 4, Natu 4, Misdreavus 4, Graveler 4, Pupitar 1
- **Water (surf / fishing):**
  - common: Magikarp 85, Seaking 46, Poliwhirl 46, Poliwag 40, Gyarados 30
  - uncommon: Goldeen 15
- one-offs, not spawned: Moltres

### Whirl Islands
- **Cave floor:**
  - common: Krabby 50, Zubat 30
  - uncommon: Seel 15, Golbat 5
  - rare: Frillish+ 5, Finizen+ 5, Dhelmise+ 5, Clauncher+ 5
- **Water (surf / fishing):**
  - common: Magikarp 85, Krabby 50, Horsea 45, Tentacool 30, Tentacruel 20, Kingler 20
  - uncommon: Seadra 10
- one-offs, not spawned: Lugia

### Ruins of Alph
- **Cave floor:**
  - common: Unown 100
  - rare: Yamask+ 5, Sigilyph+ 5, Golett+ 5, Elgyem+ 5

### Cerulean Cave
- **Cave floor:**
  - common: Parasect 21
  - uncommon: Golbat 16, Geodude 16, Machoke 15, Kadabra 13, Magneton 12, Ditto 10, Wobbuffet 5, Electrode 5
  - rare: Hatenna+ 5, Elgyem+ 5, Drilbur+ 5, Carbink+ 5, Graveler 4, Primeape 4, Persian 4
- **Water (surf / fishing):**
  - common: Magikarp 100, Psyduck 90, Poliwag 45, Goldeen 40, Poliwhirl 30, Gyarados 30
  - uncommon: Golduck 10
- one-offs, not spawned: Mewtwo

### Seafoam Islands
- **Cave floor:**
  - common: Golbat 30
  - uncommon: Psyduck 17, Seel 16, Golduck 13, Zubat 12, Dewgong 10
  - rare: Eiscue+ 5, Cryogonal+ 5, Cetoddle+ 5, Bergmite+ 5, Jynx 2
- **Water (surf / fishing):**
  - common: Magikarp 85, Seel 60, Gyarados 40, Psyduck 30, Horsea 30, Krabby 20
  - uncommon: Seadra 15, Kingler 15, Slowbro 10
- one-offs, not spawned: Articuno

### Tohjo Falls
- **Cave floor:**
  - common: Zubat 30, Raticate 30, Golbat 20
  - uncommon: Slowpoke 15, Rattata 5
  - rare: Tympole+ 5, Ducklett+ 5, Chewtle+ 5, Basculin+ 5
- **Water (surf / fishing):**
  - common: Magikarp 85, Goldeen 70, Slowpoke 30
  - uncommon: Seaking 10


## Major caves: Hoenn

### Granite Cave
- **Cave floor:**
  - common: Zubat 33, Makuhita 30, Aron 30, Sableye 20, Mawile 20
  - uncommon: Abra 18, Geodude 5
  - rare: Woobat+ 5, Rolycoly+ 5, Roggenrola+ 5, Carbink+ 5, Timburr ·, Onix ·, Nosepass ·, Axew ·

### Meteor Falls
- **Cave floor:**
  - common: Zubat 75, Solrock 25, Lunatone 25
  - rare: Noibat+ 5, Minior+ 5, Frigibax+ 5, Druddigon ·, Deino ·, Clefairy ·
- **Water (surf / fishing):**
  - common: Magikarp 65, Goldeen 35
  - uncommon: Whiscash 5, Barboach 5
- one-offs, not spawned: Bagon, Barboach, Golbat, Zubat

### Fiery Path / Mt. Chimney depths
- **Cave floor:**
  - common: Numel 40, Grimer 30
  - uncommon: Torkoal 10, Slugma 10, Machop 5, Koffing 5
  - rare: Sizzlipede+ 5, Salandit+ 5, Rolycoly+ 5, Heatmor+ 5, Tyrogue ·, Roggenrola ·, Diglett ·

### Shoal Cave
- **Cave floor:**
  - common: Spheal+ 5
  - rare: Eiscue+ 5, Cetoddle+ 5, Binacle+ 5, Bergmite+ 5, Graveler ·, Geodude ·, Dewgong ·, Delibird ·, Cubchoo ·
- **Water (surf / fishing):**
  - common: Wailmer 100, Magikarp 65, Tentacool 35
- one-offs, not spawned: Golbat, Sealeo, Snorunt, Spheal, Tentacool, Tentacruel

### Seafloor Cavern
- **Cave floor:**
  - common: Golbat 100
  - rare: Mareanie+ 5, Frillish+ 5, Dhelmise+ 5, Clauncher+ 5
- **Water (surf / fishing):**
  - common: Wailmer 100, Magikarp 65, Tentacool 35
- one-offs, not spawned: Golbat, Tentacruel

### Cave of Origin
- **Cave floor:**
  - common: Golbat 69, Sableye 31, Mawile 31
  - rare: Sigilyph+ 5, Litwick+ 5, Golett+ 5, Gimmighoul+ 5, Zubat ·
- one-offs, not spawned: Groudon, Kyogre

### New Mauville
- **Cave floor:**
  - common: Voltorb 50, Magnemite 50
  - rare: Tynamo+ 5, Klink+ 5, Joltik+ 5, Charjabug+ 5
- one-offs, not spawned: Electrode, Magneton, Voltorb

### Scorched Slab
- **Cave floor:**
  - common: Golbat 100, Slugma+ 50, Numel+ 30
  - rare: Turtonator+ 5, Larvesta+ 5, Charcadet+ 5
- **Water (surf / fishing):**
  - common: Barboach 100, Magikarp 65, Goldeen 35
- one-offs, not spawned: Golbat, Heatran, Zubat


## Major caves: Sinnoh

### Mt. Coronet
- **Cave floor:**
  - common: Abomasnow 27, Graveler 21, Snover 20
  - uncommon: Medicham 17, Bronzong 12, Machoke 10, Chingling 10, Golbat 7, Bronzor 7, Meditite 6, Clefairy 6, Nosepass 5, Absol 5
  - rare: Cryogonal+ 5, Carbink+ 5, Boldore+ 5, Geodude 4, Noctowl 3, Machop 2, Zubat 1, Cleffa 1, Chimecho 1, Solrock ·, Lunatone ·, Loudred ·
- **Water (surf / fishing):**
  - common: Magikarp 100, Zubat 90, Gyarados 50, Feebas 50, Barboach 45, Whiscash 35
  - uncommon: Dratini 13, Golbat 10
  - rare: Dragonair 2

### Wayward Cave
- **Cave floor:**
  - common: Geodude 40, Bronzor 30
  - uncommon: Gible 20, Zubat 15, Onix 15
  - rare: Noibat+ 5, Nacli+ 5, Drilbur+ 5, Axew+ 5, Sandshrew ·

### Ruin Maniac Cave / Maniac Tunnel
- **Cave floor:**
  - common: Geodude 88
  - uncommon: Hippopotas 12
  - rare: Sandile+ 5, Rolycoly+ 5, Nacli+ 5, Drilbur+ 5

### Turnback Cave
- **Cave floor:**
  - common: Golbat 25, Haunter 24
  - uncommon: Bronzor 13, Gastly 12, Bronzong 7, Chingling 6, Dusclops 5
  - rare: Sinistea+ 5, Litwick+ 5, Greavard+ 5, Golett+ 5, Chimecho 4, Duskull 3, Solrock ·, Lunatone ·

### Pokémon League · Victory Road
- **Cave floor:**
  - common: Floatzel 22, Machoke 21
  - uncommon: Graveler 19, Medicham 15, Onix 12, Steelix 10, Azumarill 10, Golbat 8, Magneton 5, Gabite 5
  - rare: Garganacl+ 5, Excadrill+ 5, Durant+ 5, Druddigon+ 5, Kadabra 4, Rhyhorn 3, Rhydon 2, Dewgong 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Gyarados 100, Floatzel 75
  - uncommon: Dewgong 15, Lapras 5, Golbat 5

### Stark Mountain
- **Cave floor:**
  - common: Magcargo 30
  - uncommon: Weezing 15, Rhydon 15, Graveler 15, Golbat 15, Machoke 10, Slugma 5, Onix 5, Geodude 5, Camerupt 5
  - rare: Turtonator+ 5, Larvesta+ 5, Heatmor+ 5, Rhyhorn 2, Koffing 2, Magby ·

### Iron Island
- **Cave floor:**
  - common: Graveler 51
  - uncommon: Golbat 18, Onix 12, Steelix 10, Geodude 7
  - rare: Tinkatink+ 5, Roggenrola+ 5, Klink+ 5, Durant+ 5, Zubat 2, Sableye ·, Mawile ·


## Major caves: Unova

### Wellspring Cave
- **Cave floor:**
  - common: Woobat 50, Boldore 50
  - rare: Toedscool+ 5, Noibat+ 5, Nacli+ 5, Chewtle+ 5, Excadrill ·
- **Water (surf / fishing):**
  - common: Basculin 100, Poliwag 70
  - rare: Poliwrath ·, Poliwhirl ·

### Mistralton Cave
- **Cave floor:**
  - common: Woobat 30, Boldore 30, Axew 20, Aron 20
  - rare: Varoom+ 5, Tinkatink+ 5, Carbink+ 5, Drilbur ·

### Giant Chasm
- **Cave floor:**
  - common: Piloswine 28, Sneasel 20
  - uncommon: Clefairy 17, Ditto 15, Vanillish 12, Solrock 10, Metang 10, Lunatone 10, Delibird 5
  - rare: Morelull+ 5, Minior+ 5, Frigibax+ 5, Cetoddle+ 5, Excadrill ·
- **Water (surf / fishing):**
  - common: Poliwag 70, Basculin 70, Seel 30
  - rare: Poliwrath ·, Poliwhirl ·, Dewgong ·

### Seaside Cave
- **Cave floor:**
  - common: Woobat 35, Golduck 28, Boldore 25
  - uncommon: Seel 10, Tynamo 5, Shuckle 5, Eelektrik 5
  - rare: Wiglett+ 5, Mareanie+ 5, Clobbopus+ 5, Binacle+ 5, Excadrill ·
- **Water (surf / fishing):**
  - common: Luvdisc 70, Frillish 70, Shellder 30, Seel 30
  - rare: Jellicent ·, Dewgong ·, Cloyster ·

### Clay Tunnel
- **Cave floor:**
  - common: Boldore 35, Durant 20
  - uncommon: Nosepass 15, Lairon 15, Woobat 10, Onix 5
  - rare: Rolycoly+ 5, Nacli+ 5, Glimmet+ 5, Carbink+ 5, Steelix ·, Excadrill ·
- **Water (surf / fishing):**
  - common: Basculin 100, Poliwag 70
  - rare: Poliwrath ·, Poliwhirl ·

### Relic Passage
- **Cave floor:**
  - common: Boldore 36, Roggenrola 34, Woobat 34, Timburr 20, Gurdurr 20
  - uncommon: Rattata 10, Raticate 10, Onix 5
  - rare: Rolycoly+ 5, Honedge+ 5, Drilbur ·
- **Water (surf / fishing):**
  - common: Poliwag 70, Basculin 70, Marill 30
  - rare: Poliwrath ·, Poliwhirl ·, Azumarill ·

### Relic Castle
- **Cave floor:**
  - common: Baltoy 100, Yamask 40, Sandile 35, Sandslash 20, Sandshrew 20
  - uncommon: Krokorok 10
  - rare: Silicobra+ 5, Sandygast+ 5, Orthworm+ 5

### Challenger's Cave
- **Cave floor:**
  - common: Woobat 20, Graveler 20, Boldore 20
  - uncommon: Lickitung 18, Sableye 10, Mawile 10, Riolu 5
  - rare: Tinkatink+ 5, Hawlucha+ 5, Glimmet+ 5, Carbink+ 5, Excadrill ·
- **Water (surf / fishing):**
  - common: Basculin 100, Poliwag 65
  - uncommon: Poliwhirl 5
  - rare: Poliwrath ·


## Route caves

### Union Cave
- **Cave floor:**
  - common: Zubat 27, Geodude 23, Sandshrew 20
  - uncommon: Rattata 17, Raticate 10, Onix 7, Golbat 7
  - rare: Woobat+ 5, Wimpod+ 5, Tirtouga+ 5, Roggenrola+ 5
- **Water (surf / fishing):**
  - common: Magikarp 85, Goldeen 47, Wooper 40, Quagsire 37, Tentacool 20, Krabby 20
  - uncommon: Seaking 7, Corsola 7
  - rare: Tentacruel 3, Staryu 3, Kingler 3
- one-offs, not spawned: Lapras

### Ice Path
- **Cave floor:**
  - common: Swinub 40, Golbat 30, Delibird 20
  - uncommon: Zubat 13, Jynx 7
  - rare: Vanillite+ 5, Snom+ 5, Frigibax+ 5, Cubchoo+ 5

### Mt. Moon
(Replaced by the table in `tools/gen_cave_biomes.py`, `EXACT`: P-24.)
- **Cave floor:**
  - common: Zubat 40, Geodude 32, Sandshrew 20
  - uncommon: Paras 10, Sandslash 5, Clefairy 5
  - rare: Roggenrola+ 5, Minior+ 5, Elgyem+ 5, Carbink+ 5

### Rock Tunnel
- **Cave floor:**
  - common: Cubone 32, Geodude 30
  - uncommon: Zubat 10, Onix 10, Machop 10
  - rare: Rolycoly+ 5, Roggenrola+ 5, Nacli+ 5, Drilbur+ 5, Marowak 2, Machoke 2, Kangaskhan 2

### Victory Road (Kanto / Johto)
- **Cave floor:**
  - common: Graveler 30, Golbat 30, Ursaring 20, Donphan 20
  - uncommon: Geodude 16, Onix 15, Rhyhorn 5
  - rare: Glimmet+ 5, Excadrill+ 5, Druddigon+ 5, Boldore+ 5

### Diglett's Cave
- **Cave floor:**
  - common: Diglett 90
  - uncommon: Dugtrio 10
  - rare: Wiglett+ 5, Sandile+ 5, Mudbray+ 5, Drilbur+ 5
- one-offs, not spawned: Rhyhorn

### Rusturf Tunnel
- **Cave floor:**
  - common: Whismur 100, Aron+ 50
  - rare: Woobat+ 5, Nacli+ 5, Drilbur+ 5

### Victory Road (Hoenn)
- **Cave floor:**
  - common: Loudred 20, Lairon 20, Golbat 20
  - uncommon: Medicham 15, Hariyama 15, Sableye 10, Mawile 10
  - rare: Durant+ 5, Boldore+ 5
- **Water (surf / fishing):**
  - common: Barboach 100, Magikarp 65, Luvdisc 60, Wailmer 40
- one-offs, not spawned: Golbat, Tentacool, Tentacruel

### Oreburgh Gate
(Replaced by the table in `tools/gen_cave_biomes.py`, `EXACT`: P-24.)
- **Cave floor:**
  - common: Zubat 48, Psyduck 35
  - uncommon: Geodude 15
  - rare: Woobat+ 5, Rolycoly+ 5, Roggenrola+ 5, Nacli+ 5, Golbat 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Psyduck 60, Gyarados 55, Whiscash 45, Barboach 45, Zubat 30
  - uncommon: Golduck 5, Golbat 5

### Ravaged Path
- **Cave floor:**
  - common: Zubat 65, Psyduck 35, Geodude 20
  - rare: Woobat+ 5, Tympole+ 5, Drilbur+ 5
- **Water (surf / fishing):**
  - common: Magikarp 100, Psyduck 60, Gyarados 55, Whiscash 45, Barboach 45, Zubat 30
  - uncommon: Golduck 5, Golbat 5

### Route 207-208 (Mt. Coronet south passage)
- **Cave floor:**
  - common: Geodude 23, Bronzor 20
  - uncommon: Meditite 17, Cleffa 12, Machop 10, Chingling 10, Zubat 8, Clefairy 7, Nosepass 5
  - rare: Woobat+ 5, Roggenrola+ 5, Minior+ 5, Carbink+ 5
- **Water (surf / fishing):**
  - common: Magikarp 100, Zubat 90, Gyarados 55, Whiscash 45, Barboach 45
  - uncommon: Golbat 10

### Route 211 (Mt. Coronet north passage)
- **Cave floor:**
  - common: Geodude 23, Bronzor 20
  - uncommon: Meditite 17, Machop 10, Chingling 10, Zubat 8, Cleffa 7, Nosepass 5
  - rare: Mienfoo+ 5, Hawlucha+ 5, Carbink+ 5, Bramblin+ 5

### Chargestone Cave
- **Cave floor:**
  - common: Joltik 38, Klink 22, Ferroseed 20
  - uncommon: Nosepass 10, Tynamo 5, Boldore 5
  - rare: Togedemaru+ 5, Tadbulb+ 5, Dedenne+ 5, Drilbur ·

### Twist Mountain
- **Cave floor:**
  - common: Boldore 27
  - uncommon: Durant 15, Gurdurr 13, Beartic 12, Woobat 10, Heatmor 10, Cryogonal 8, Onix 5
  - rare: Rolycoly+ 5, Nacli+ 5, Cetoddle+ 5, Bergmite+ 5, Steelix ·, Excadrill ·

### Victory Road (Unova)
- **Cave floor:**
  - common: Druddigon 80, Boldore 80, Banette 70, Golurk 30, Zweilous 20, Onix 20
  - rare: Noibat+ 5, Hawlucha+ 5, Falinks+ 5, Excadrill ·
- **Water (surf / fishing):**
  - common: Poliwag 70, Basculin 70, Marill 30, Buizel 30
  - rare: Poliwrath ·, Poliwhirl ·, Politoed ·, Floatzel ·, Azumarill ·

## Grand Underground (themed)

Weights left out are 10.

### Grand Underground · southwest sector
- **Cave floor:**
  - common: Roselia, Budew, Combee, Cherubi, Hoppip, Sunkern
  - uncommon: Mareep, Tropius, Bulbasaur, Chikorita, Treecko, Turtwig
  - rare: Scyther, Pinsir, Absol, Gligar, Teddiursa, Smoliv+, Petilil+

### Grand Underground · southeast sector
- **Cave floor:**
  - common: Croagunk, Skorupi, Wooper, Barboach, Grimer
  - uncommon: Quagsire, Tangela, Paras, Venonat, Nidoran♀, Nidoran♂, Ekans, Seviper
  - rare: Lickitung, Gligar, Swinub, Toedscool+, Shroodle+

### Grand Underground · central sector
- **Cave floor:**
  - common: Geodude, Onix, Bronzor, Hippopotas, Cubone
  - uncommon: Graveler, Rhyhorn, Aron, Lairon, Phanpy, Baltoy, Trapinch, Shuckle
  - rare: Larvitar, Beldum, Sandshrew, Gligar, Teddiursa, Roggenrola+, Nacli+

### Grand Underground · northwest sector
- **Cave floor:**
  - common: Psyduck, Buizel, Croagunk, Barboach
  - uncommon: Corphish, Squirtle, Totodile, Mudkip, Piplup, Gible
  - rare: Lickitung, Scyther, Pinsir, Gabite, Wiglett+, Tympole+
- **Water (surf / fishing):**
  - common: Tentacool, Shellder, Horsea, Barboach
  - uncommon: Staryu, Corsola, Carvanha

### Grand Underground · northeast sector
- **Cave floor:**
  - common: Gastly, Meditite, Chingling, Bronzor, Natu
  - uncommon: Misdreavus, Kadabra, Girafarig, Drowzee, Ralts, Duskull, Sableye, Mawile, Lunatone, Solrock
  - rare: Togepi, Smoochum, Elekid, Absol, Bagon, Ditto, Sinistea+, Hatenna+

### Grand Underground · northern sector
- **Cave floor:**
  - common: Snover, Sneasel, Snorunt, Swinub
  - uncommon: Delibird, Spheal, Seel, Beldum, Smoochum
  - rare: Magnemite, Swablu, Glalie, Cryogonal+, Frigibax+, Cubchoo+
