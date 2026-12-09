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
| Evolution that isn't on the game's table | one step rarer than what it evolves from, at least rare (e.g. Gible common → Gabite rare → Garchomp ultra-rare) |
| Newer-generation species added to fill the cave out (marked **+**) | rare; their evolutions ultra-rare |

- Nothing on a game's table is ever ultra-rare; only evolutions and the evolutions of added species are.
- The number after a species is its weight inside the bucket (its in-game rate; evolutions half of their
  pre-evolution's; `·` = a special slot with no rate). **↑** = evolution not on the game's table. **+** = newer
  generation addition.
- Rock Smash and Headbutt rates count a fifth (you have to smash or shake for them). The HeartGold/SoulSilver radio
  slots (Hoenn/Sinnoh Sound) and outdoor grass beside a cave are left out.
- One-off encounters (legendaries, gifts, trades, statics) aren't spawned; they're listed per cave.
- "Water" spawns appear in the cave's water (surf and fishing tables combined).

**Decided (2026-12-04):**
1. Only these tables spawn in a cave biome (no generic cave spawns).
2. Levels: Cobblemon's usual level range for the species, raised to at least 20; anything whose usual range reaches
   55+ spawns at 55-65 (Gible 20-30, Garchomp 55-65).
3. The named route caves become biomes too.
4. Gible is uncommon in Wayward Cave.

**Decided (2026-12-07, P-11):** no cave's spawns may be bland. The generator (`tools/gen_cave_biomes.py`) applies these
on top of the tables below:
1. Every species' whole evolution line spawns. A stage missing from a table is added, at least rare, at half its
   relative's weight: an earlier stage as rare as the one it evolves into, a later one a step rarer (Mt. Silver gets
   Zubat, Geodude, Wooper, Psyduck).
2. The common bucket (~90% of encounters) holds at least 5 evolution lines on the cave floor. The cave's most
   frequent uncommon game species move up first, then its additions (+); one per line, each at least half the weight
   of the lightest game common. Where that wasn't enough, additions were written in as common: Bagon and Jangmo-o
   (Dragon's Den), Aron (Rusturf Tunnel), Slugma (Scorched Slab), Spheal (Shoal Cave).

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
  - rare: Dudunsparce↑ 8, Woobat+ 5, Roggenrola+ 5, Noibat+ 5, Golem↑ 5, Golbat 2
  - ultra-rare: Swoobat+↑ 2, Noivern+↑ 2, Gigalith+↑ 2, Boldore+↑ 2, Crobat↑ 1
- **Water (surf / fishing):**
  - common: Magikarp 100, Goldeen 70
  - uncommon: Seaking 10
  - rare: Gyarados↑ 50

### Slowpoke Well
- **Cave floor:**
  - common: Zubat 82
  - uncommon: Slowpoke 15
  - rare: Slowking↑ 8, Wimpod+ 5, Tympole+ 5, Dewpider+ 5, Clobbopus+ 5, Golbat 2
  - ultra-rare: Seismitoad+↑ 2, Palpitoad+↑ 2, Grapploct+↑ 2, Golisopod+↑ 2, Araquanid+↑ 2, Crobat↑ 1
- **Water (surf / fishing):**
  - common: Slowpoke 95, Magikarp 85, Goldeen 70
  - uncommon: Seaking 10, Slowbro 5
  - rare: Slowking↑ 48, Gyarados↑ 42

### Mt. Mortar
- **Cave floor:**
  - common: Zubat 31, Geodude 20
  - uncommon: Machop 18, Rattata 11, Machoke 8, Graveler 8
  - rare: Timburr+ 5, Throh+ 5, Sawk+ 5, Roggenrola+ 5, Raticate 4, Machamp↑ 4, Golem↑ 4, Golbat 1, Marill ·
  - ultra-rare: Gurdurr+↑ 2, Gigalith+↑ 2, Conkeldurr+↑ 2, Boldore+↑ 2, Crobat↑ ·, Azumarill↑ ·
- **Water (surf / fishing):**
  - common: Goldeen 90, Magikarp 85
  - uncommon: Seaking 10
  - rare: Gyarados↑ 42
- one-offs, not spawned: Tyrogue

### Dragon's Den
- **Cave floor:**
  - (superseded 2026-12-09: the maintainer's own table, `EXACT` in tools/gen_cave_biomes.py)
  - common: Bagon+ 5, Jangmo-o+ 5
  - rare: Goomy+ 5, Dreepy+ 5, Axew+ 5
  - ultra-rare: Sliggoo+↑ 2, Haxorus+↑ 2, Goodra+↑ 2, Fraxure+↑ 2, Drakloak+↑ 2, Dragapult+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Dratini 32
  - rare: Gyarados↑ 50, Dragonair 3
  - ultra-rare: Dragonite↑ 2
- one-offs, not spawned: Dratini

### Mt. Silver
- **Cave floor:**
  - common: Ursaring 22, Donphan 22, Quagsire 21
  - uncommon: Golduck 14, Heracross 10, Sneasel 8, Teddiursa 6, Phanpy 6, Onix 6, Aipom 6, Larvitar 5, Golbat 5
  - rare: Ursaluna↑ 11, Frigibax+ 5, Druddigon+ 5, Deino+ 5, Cubchoo+ 5, Weavile↑ 4, Steelix 4, Natu 4, Misdreavus 4, Graveler 4, Ambipom↑ 3, Crobat↑ 2, Pupitar 1
  - ultra-rare: Zweilous+↑ 2, Hydreigon+↑ 2, Beartic+↑ 2, Baxcalibur+↑ 2, Arctibax+↑ 2, Xatu↑ 2, Mismagius↑ 2, Golem↑ 2, Tyranitar↑ ·
- **Water (surf / fishing):**
  - common: Magikarp 85, Seaking 46, Poliwhirl 46, Poliwag 40, Gyarados 30
  - uncommon: Goldeen 15
  - rare: Poliwrath↑ 23, Politoed↑ 23
- one-offs, not spawned: Moltres

### Whirl Islands
- **Cave floor:**
  - common: Krabby 50, Zubat 30
  - uncommon: Seel 15, Golbat 5
  - rare: Dewgong↑ 8, Frillish+ 5, Finizen+ 5, Dhelmise+ 5, Clauncher+ 5, Crobat↑ 2
  - ultra-rare: Palafin+↑ 2, Jellicent+↑ 2, Clawitzer+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 85, Krabby 50, Horsea 45, Tentacool 30, Tentacruel 20, Kingler 20
  - uncommon: Seadra 10
  - rare: Gyarados↑ 42, Kingdra↑ 5
- one-offs, not spawned: Lugia

### Ruins of Alph
- **Cave floor:**
  - common: Unown 100
  - rare: Yamask+ 5, Sigilyph+ 5, Golett+ 5, Elgyem+ 5
  - ultra-rare: Golurk+↑ 2, Cofagrigus+↑ 2, Beheeyem+↑ 2

### Cerulean Cave
- **Cave floor:**
  - common: Parasect 21
  - uncommon: Golbat 16, Geodude 16, Machoke 15, Kadabra 13, Magneton 12, Ditto 10, Wobbuffet 5, Electrode 5
  - rare: Crobat↑ 8, Machamp↑ 8, Alakazam↑ 6, Magnezone↑ 6, Hatenna+ 5, Elgyem+ 5, Drilbur+ 5, Carbink+ 5, Graveler 4, Primeape 4, Persian 4
  - ultra-rare: Hattrem+↑ 2, Hatterene+↑ 2, Excadrill+↑ 2, Beheeyem+↑ 2, Golem↑ 2, Annihilape↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Psyduck 90, Poliwag 45, Goldeen 40, Poliwhirl 30, Gyarados 30
  - uncommon: Golduck 10
  - rare: Seaking↑ 20, Poliwrath↑ 15, Politoed↑ 15
- one-offs, not spawned: Mewtwo

### Seafoam Islands
- **Cave floor:**
  - common: Golbat 30
  - uncommon: Psyduck 17, Seel 16, Golduck 13, Zubat 12, Dewgong 10
  - rare: Crobat↑ 15, Eiscue+ 5, Cryogonal+ 5, Cetoddle+ 5, Bergmite+ 5, Jynx 2
  - ultra-rare: Cetitan+↑ 2, Avalugg+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 85, Seel 60, Gyarados 40, Psyduck 30, Horsea 30, Krabby 20
  - uncommon: Seadra 15, Kingler 15, Slowbro 10
  - rare: Kingdra↑ 8
- one-offs, not spawned: Articuno

### Tohjo Falls
- **Cave floor:**
  - common: Zubat 30, Raticate 30, Golbat 20
  - uncommon: Slowpoke 15, Rattata 5
  - rare: Crobat↑ 10, Slowking↑ 8, Slowbro↑ 8, Tympole+ 5, Ducklett+ 5, Chewtle+ 5, Basculin+ 5
  - ultra-rare: Swanna+↑ 2, Seismitoad+↑ 2, Palpitoad+↑ 2, Drednaw+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 85, Goldeen 70, Slowpoke 30
  - uncommon: Seaking 10
  - rare: Gyarados↑ 42, Slowking↑ 15, Slowbro↑ 15


## Major caves: Hoenn

### Granite Cave
- **Cave floor:**
  - common: Zubat 33, Makuhita 30, Aron 30, Sableye 20, Mawile 20
  - uncommon: Abra 18, Geodude 5
  - rare: Golbat↑ 17, Lairon↑ 15, Hariyama↑ 15, Kadabra↑ 9, Woobat+ 5, Rolycoly+ 5, Roggenrola+ 5, Carbink+ 5, Graveler↑ 2, Timburr ·, Onix ·, Nosepass ·, Axew ·
  - ultra-rare: Crobat↑ 8, Aggron↑ 8, Alakazam↑ 5, Swoobat+↑ 2, Gigalith+↑ 2, Coalossal+↑ 2, Carkol+↑ 2, Boldore+↑ 2, Golem↑ 1, Steelix↑ ·, Probopass↑ ·, Haxorus↑ ·, Gurdurr↑ ·, Fraxure↑ ·, Conkeldurr↑ ·

### Meteor Falls
- **Cave floor:**
  - common: Zubat 75, Solrock 25, Lunatone 25
  - rare: Golbat↑ 38, Noibat+ 5, Minior+ 5, Frigibax+ 5, Druddigon ·, Deino ·, Clefairy ·
  - ultra-rare: Crobat↑ 19, Noivern+↑ 2, Baxcalibur+↑ 2, Arctibax+↑ 2, Zweilous↑ ·, Hydreigon↑ ·, Clefable↑ ·
- **Water (surf / fishing):**
  - common: Magikarp 65, Goldeen 35
  - uncommon: Whiscash 5, Barboach 5
  - rare: Gyarados↑ 32, Seaking↑ 18
- one-offs, not spawned: Bagon, Barboach, Golbat, Zubat

### Fiery Path / Mt. Chimney depths
- **Cave floor:**
  - common: Numel 40, Grimer 30
  - uncommon: Torkoal 10, Slugma 10, Machop 5, Koffing 5
  - rare: Camerupt↑ 20, Muk↑ 15, Sizzlipede+ 5, Salandit+ 5, Rolycoly+ 5, Magcargo↑ 5, Heatmor+ 5, Weezing↑ 2, Machoke↑ 2, Tyrogue ·, Roggenrola ·, Diglett ·
  - ultra-rare: Salazzle+↑ 2, Coalossal+↑ 2, Centiskorch+↑ 2, Carkol+↑ 2, Machamp↑ 1, Hitmontop↑ ·, Hitmonlee↑ ·, Hitmonchan↑ ·, Gigalith↑ ·, Dugtrio↑ ·, Boldore↑ ·

### Shoal Cave
- **Cave floor:**
  - common: Spheal+ 5
  - rare: Eiscue+ 5, Cetoddle+ 5, Binacle+ 5, Bergmite+ 5, Graveler ·, Geodude ·, Dewgong ·, Delibird ·, Cubchoo ·
  - ultra-rare: Cetitan+↑ 2, Barbaracle+↑ 2, Avalugg+↑ 2, Golem↑ ·, Beartic↑ ·
- **Water (surf / fishing):**
  - common: Wailmer 100, Magikarp 65, Tentacool 35
  - rare: Wailord↑ 50, Gyarados↑ 32, Tentacruel↑ 18
- one-offs, not spawned: Golbat, Sealeo, Snorunt, Spheal, Tentacool, Tentacruel

### Seafloor Cavern
- **Cave floor:**
  - common: Golbat 100
  - rare: Crobat↑ 50, Mareanie+ 5, Frillish+ 5, Dhelmise+ 5, Clauncher+ 5
  - ultra-rare: Toxapex+↑ 2, Jellicent+↑ 2, Clawitzer+↑ 2
- **Water (surf / fishing):**
  - common: Wailmer 100, Magikarp 65, Tentacool 35
  - rare: Wailord↑ 50, Gyarados↑ 32, Tentacruel↑ 18
- one-offs, not spawned: Golbat, Tentacruel

### Cave of Origin
- **Cave floor:**
  - common: Golbat 69, Sableye 31, Mawile 31
  - rare: Crobat↑ 34, Sigilyph+ 5, Litwick+ 5, Golett+ 5, Gimmighoul+ 5, Zubat ·
  - ultra-rare: Lampent+↑ 2, Golurk+↑ 2, Gholdengo+↑ 2, Chandelure+↑ 2
- one-offs, not spawned: Groudon, Kyogre

### New Mauville
- **Cave floor:**
  - common: Voltorb 50, Magnemite 50
  - rare: Magneton↑ 25, Electrode↑ 25, Tynamo+ 5, Klink+ 5, Joltik+ 5, Charjabug+ 5
  - ultra-rare: Magnezone↑ 12, Vikavolt+↑ 2, Klinklang+↑ 2, Klang+↑ 2, Galvantula+↑ 2, Eelektross+↑ 2, Eelektrik+↑ 2
- one-offs, not spawned: Electrode, Magneton, Voltorb

### Scorched Slab
- **Cave floor:**
  - common: Golbat 100, Slugma+ 50
  - rare: Crobat↑ 50, Turtonator+ 5, Larvesta+ 5, Charcadet+ 5
  - ultra-rare: Volcarona+↑ 2, Ceruledge+↑ 2, Armarouge+↑ 2
- **Water (surf / fishing):**
  - common: Barboach 100, Magikarp 65, Goldeen 35
  - rare: Whiscash↑ 50, Gyarados↑ 32, Seaking↑ 18
- one-offs, not spawned: Golbat, Heatran, Zubat


## Major caves: Sinnoh

### Mt. Coronet
- **Cave floor:**
  - common: Abomasnow 27, Graveler 21, Snover 20
  - uncommon: Medicham 17, Bronzong 12, Machoke 10, Chingling 10, Golbat 7, Bronzor 7, Meditite 6, Clefairy 6, Nosepass 5, Absol 5
  - rare: Golem↑ 10, Machamp↑ 5, Cryogonal+ 5, Carbink+ 5, Boldore+ 5, Geodude 4, Crobat↑ 4, Noctowl 3, Clefable↑ 3, Probopass↑ 2, Machop 2, Zubat 1, Cleffa 1, Chimecho 1, Solrock ·, Lunatone ·, Loudred ·
  - ultra-rare: Gigalith+↑ 2, Exploud↑ ·
- **Water (surf / fishing):**
  - common: Magikarp 100, Zubat 90, Gyarados 50, Feebas 50, Barboach 45, Whiscash 35
  - uncommon: Dratini 13, Golbat 10
  - rare: Milotic↑ 25, Crobat↑ 5, Dragonair 2
  - ultra-rare: Dragonite↑ 1

### Wayward Cave
- **Cave floor:**
  - common: Geodude 40, Bronzor 30
  - uncommon: Gible 20, Zubat 15, Onix 15
  - rare: Graveler↑ 20, Bronzong↑ 15, Gabite↑ 10, Steelix↑ 8, Golbat↑ 8, Noibat+ 5, Nacli+ 5, Drilbur+ 5, Axew+ 5, Sandshrew ·
  - ultra-rare: Golem↑ 10, Garchomp↑ 5, Crobat↑ 4, Noivern+↑ 2, Naclstack+↑ 2, Haxorus+↑ 2, Garganacl+↑ 2, Fraxure+↑ 2, Excadrill+↑ 2, Sandslash↑ ·

### Ruin Maniac Cave / Maniac Tunnel
- **Cave floor:**
  - common: Geodude 88
  - uncommon: Hippopotas 12
  - rare: Graveler↑ 44, Hippowdon↑ 6, Sandile+ 5, Rolycoly+ 5, Nacli+ 5, Drilbur+ 5
  - ultra-rare: Golem↑ 22, Naclstack+↑ 2, Krookodile+↑ 2, Krokorok+↑ 2, Garganacl+↑ 2, Excadrill+↑ 2, Coalossal+↑ 2, Carkol+↑ 2

### Turnback Cave
- **Cave floor:**
  - common: Golbat 25, Haunter 24
  - uncommon: Bronzor 13, Gastly 12, Bronzong 7, Chingling 6, Dusclops 5
  - rare: Crobat↑ 12, Gengar↑ 12, Sinistea+ 5, Litwick+ 5, Greavard+ 5, Golett+ 5, Chimecho 4, Duskull 3, Dusknoir↑ 2, Solrock ·, Lunatone ·
  - ultra-rare: Polteageist+↑ 2, Lampent+↑ 2, Houndstone+↑ 2, Golurk+↑ 2, Chandelure+↑ 2

### Pokémon League · Victory Road
- **Cave floor:**
  - common: Floatzel 22, Machoke 21
  - uncommon: Graveler 19, Medicham 15, Onix 12, Steelix 10, Azumarill 10, Golbat 8, Magneton 5, Gabite 5
  - rare: Machamp↑ 10, Golem↑ 10, Garganacl+ 5, Excadrill+ 5, Durant+ 5, Druddigon+ 5, Kadabra 4, Crobat↑ 4, Rhyhorn 3, Magnezone↑ 2, Garchomp↑ 2, Rhydon 2, Dewgong 2
  - ultra-rare: Alakazam↑ 2, Rhyperior↑ 1
- **Water (surf / fishing):**
  - common: Magikarp 100, Gyarados 100, Floatzel 75
  - uncommon: Dewgong 15, Lapras 5, Golbat 5
  - rare: Crobat↑ 2

### Stark Mountain
- **Cave floor:**
  - common: Magcargo 30
  - uncommon: Weezing 15, Rhydon 15, Graveler 15, Golbat 15, Machoke 10, Slugma 5, Onix 5, Geodude 5, Camerupt 5
  - rare: Rhyperior↑ 8, Golem↑ 8, Crobat↑ 8, Turtonator+ 5, Machamp↑ 5, Larvesta+ 5, Heatmor+ 5, Steelix↑ 2, Rhyhorn 2, Koffing 2, Magby ·
  - ultra-rare: Volcarona+↑ 2, Magmortar↑ ·, Magmar↑ ·

### Iron Island
- **Cave floor:**
  - common: Graveler 51
  - uncommon: Golbat 18, Onix 12, Steelix 10, Geodude 7
  - rare: Golem↑ 26, Crobat↑ 9, Tinkatink+ 5, Roggenrola+ 5, Klink+ 5, Durant+ 5, Zubat 2, Sableye ·, Mawile ·
  - ultra-rare: Tinkatuff+↑ 2, Tinkaton+↑ 2, Klinklang+↑ 2, Klang+↑ 2, Gigalith+↑ 2, Boldore+↑ 2


## Major caves: Unova

### Wellspring Cave
- **Cave floor:**
  - common: Woobat 50, Boldore 50
  - rare: Swoobat↑ 25, Gigalith↑ 25, Toedscool+ 5, Noibat+ 5, Nacli+ 5, Chewtle+ 5, Excadrill ·
  - ultra-rare: Toedscruel+↑ 2, Noivern+↑ 2, Naclstack+↑ 2, Garganacl+↑ 2, Drednaw+↑ 2
- **Water (surf / fishing):**
  - common: Basculin 100, Poliwag 70
  - rare: Poliwrath ·, Poliwhirl ·
  - ultra-rare: Politoed↑ ·

### Mistralton Cave
- **Cave floor:**
  - common: Woobat 30, Boldore 30, Axew 20, Aron 20
  - rare: Swoobat↑ 15, Gigalith↑ 15, Lairon↑ 10, Fraxure↑ 10, Varoom+ 5, Tinkatink+ 5, Carbink+ 5, Drilbur ·
  - ultra-rare: Haxorus↑ 5, Aggron↑ 5, Tinkatuff+↑ 2, Tinkaton+↑ 2, Revavroom+↑ 2, Excadrill↑ ·

### Giant Chasm
- **Cave floor:**
  - common: Piloswine 28, Sneasel 20
  - uncommon: Clefairy 17, Ditto 15, Vanillish 12, Solrock 10, Metang 10, Lunatone 10, Delibird 5
  - rare: Mamoswine↑ 14, Weavile↑ 10, Clefable↑ 8, Vanilluxe↑ 6, Morelull+ 5, Minior+ 5, Metagross↑ 5, Frigibax+ 5, Cetoddle+ 5, Excadrill ·
  - ultra-rare: Shiinotic+↑ 2, Cetitan+↑ 2, Baxcalibur+↑ 2, Arctibax+↑ 2
- **Water (surf / fishing):**
  - common: Poliwag 70, Basculin 70, Seel 30
  - rare: Poliwrath ·, Poliwhirl ·, Dewgong ·
  - ultra-rare: Politoed↑ ·

### Seaside Cave
- **Cave floor:**
  - common: Woobat 35, Golduck 28, Boldore 25
  - uncommon: Seel 10, Tynamo 5, Shuckle 5, Eelektrik 5
  - rare: Swoobat↑ 18, Gigalith↑ 12, Wiglett+ 5, Mareanie+ 5, Clobbopus+ 5, Binacle+ 5, Eelektross↑ 2, Excadrill ·
  - ultra-rare: Wugtrio+↑ 2, Toxapex+↑ 2, Grapploct+↑ 2, Barbaracle+↑ 2
- **Water (surf / fishing):**
  - common: Luvdisc 70, Frillish 70, Shellder 30, Seel 30
  - rare: Jellicent ·, Dewgong ·, Cloyster ·

### Clay Tunnel
- **Cave floor:**
  - common: Boldore 35, Durant 20
  - uncommon: Nosepass 15, Lairon 15, Woobat 10, Onix 5
  - rare: Gigalith↑ 18, Probopass↑ 8, Aggron↑ 8, Swoobat↑ 5, Rolycoly+ 5, Nacli+ 5, Glimmet+ 5, Carbink+ 5, Steelix ·, Excadrill ·
  - ultra-rare: Naclstack+↑ 2, Glimmora+↑ 2, Garganacl+↑ 2, Coalossal+↑ 2, Carkol+↑ 2
- **Water (surf / fishing):**
  - common: Basculin 100, Poliwag 70
  - rare: Poliwrath ·, Poliwhirl ·
  - ultra-rare: Politoed↑ ·

### Relic Passage
- **Cave floor:**
  - common: Boldore 36, Roggenrola 34, Woobat 34, Timburr 20, Gurdurr 20
  - uncommon: Rattata 10, Raticate 10, Onix 5
  - rare: Gigalith↑ 18, Swoobat↑ 17, Conkeldurr↑ 10, Rolycoly+ 5, Honedge+ 5, Steelix↑ 2, Drilbur ·
  - ultra-rare: Doublade+↑ 2, Coalossal+↑ 2, Carkol+↑ 2, Aegislash+↑ 2, Excadrill↑ ·
- **Water (surf / fishing):**
  - common: Poliwag 70, Basculin 70, Marill 30
  - rare: Poliwrath ·, Poliwhirl ·, Azumarill ·
  - ultra-rare: Politoed↑ ·

### Relic Castle
- **Cave floor:**
  - common: Baltoy 100, Yamask 40, Sandile 35, Sandslash 20, Sandshrew 20
  - uncommon: Krokorok 10
  - rare: Claydol↑ 50, Cofagrigus↑ 20, Silicobra+ 5, Sandygast+ 5, Orthworm+ 5, Krookodile↑ 5
  - ultra-rare: Sandaconda+↑ 2, Palossand+↑ 2

### Challenger's Cave
- **Cave floor:**
  - common: Woobat 20, Graveler 20, Boldore 20
  - uncommon: Lickitung 18, Sableye 10, Mawile 10, Riolu 5
  - rare: Swoobat↑ 10, Golem↑ 10, Gigalith↑ 10, Lickilicky↑ 9, Tinkatink+ 5, Hawlucha+ 5, Glimmet+ 5, Carbink+ 5, Lucario↑ 2, Excadrill ·
  - ultra-rare: Tinkatuff+↑ 2, Tinkaton+↑ 2, Glimmora+↑ 2
- **Water (surf / fishing):**
  - common: Basculin 100, Poliwag 65
  - uncommon: Poliwhirl 5
  - rare: Politoed↑ 2, Poliwrath ·


## Route caves

### Union Cave
- **Cave floor:**
  - common: Zubat 27, Geodude 23, Sandshrew 20
  - uncommon: Rattata 17, Raticate 10, Onix 7, Golbat 7
  - rare: Graveler↑ 12, Sandslash↑ 10, Woobat+ 5, Wimpod+ 5, Tirtouga+ 5, Roggenrola+ 5, Steelix↑ 3, Crobat↑ 3
  - ultra-rare: Golem↑ 6, Swoobat+↑ 2, Golisopod+↑ 2, Gigalith+↑ 2, Carracosta+↑ 2, Boldore+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 85, Goldeen 47, Wooper 40, Quagsire 37, Tentacool 20, Krabby 20
  - uncommon: Seaking 7, Corsola 7
  - rare: Gyarados↑ 42, Tentacruel 3, Staryu 3, Kingler 3
  - ultra-rare: Starmie↑ 2
- one-offs, not spawned: Lapras

### Ice Path
- **Cave floor:**
  - common: Swinub 40, Golbat 30, Delibird 20
  - uncommon: Zubat 13, Jynx 7
  - rare: Piloswine↑ 20, Crobat↑ 15, Vanillite+ 5, Snom+ 5, Frigibax+ 5, Cubchoo+ 5
  - ultra-rare: Mamoswine↑ 10, Vanilluxe+↑ 2, Vanillish+↑ 2, Frosmoth+↑ 2, Beartic+↑ 2, Baxcalibur+↑ 2, Arctibax+↑ 2

### Mt. Moon
- **Cave floor:**
  - common: Zubat 40, Geodude 32, Sandshrew 20
  - uncommon: Paras 10, Sandslash 5, Clefairy 5
  - rare: Golbat↑ 20, Graveler↑ 16, Roggenrola+ 5, Parasect↑ 5, Minior+ 5, Elgyem+ 5, Carbink+ 5, Clefable↑ 2
  - ultra-rare: Crobat↑ 10, Golem↑ 8, Gigalith+↑ 2, Boldore+↑ 2, Beheeyem+↑ 2

### Rock Tunnel
- **Cave floor:**
  - common: Cubone 32, Geodude 30
  - uncommon: Zubat 10, Onix 10, Machop 10
  - rare: Graveler↑ 15, Steelix↑ 5, Rolycoly+ 5, Roggenrola+ 5, Nacli+ 5, Golbat↑ 5, Drilbur+ 5, Marowak 2, Machoke 2, Kangaskhan 2
  - ultra-rare: Golem↑ 8, Naclstack+↑ 2, Gigalith+↑ 2, Garganacl+↑ 2, Excadrill+↑ 2, Crobat↑ 2, Coalossal+↑ 2, Carkol+↑ 2, Boldore+↑ 2, Machamp↑ 1

### Victory Road (Kanto / Johto)
- **Cave floor:**
  - common: Graveler 30, Golbat 30, Ursaring 20, Donphan 20
  - uncommon: Geodude 16, Onix 15, Rhyhorn 5
  - rare: Golem↑ 15, Crobat↑ 15, Ursaluna↑ 10, Steelix↑ 8, Glimmet+ 5, Excadrill+ 5, Druddigon+ 5, Boldore+ 5, Rhydon↑ 2
  - ultra-rare: Glimmora+↑ 2, Gigalith+↑ 2, Rhyperior↑ 1

### Diglett's Cave
- **Cave floor:**
  - common: Diglett 90
  - uncommon: Dugtrio 10
  - rare: Wiglett+ 5, Sandile+ 5, Mudbray+ 5, Drilbur+ 5
  - ultra-rare: Wugtrio+↑ 2, Mudsdale+↑ 2, Krookodile+↑ 2, Krokorok+↑ 2, Excadrill+↑ 2
- one-offs, not spawned: Rhyhorn

### Rusturf Tunnel
- **Cave floor:**
  - common: Whismur 100, Aron+ 50
  - rare: Loudred↑ 50, Woobat+ 5, Nacli+ 5, Drilbur+ 5
  - ultra-rare: Exploud↑ 25, Swoobat+↑ 2, Naclstack+↑ 2, Garganacl+↑ 2, Excadrill+↑ 2

### Victory Road (Hoenn)
- **Cave floor:**
  - common: Loudred 20, Lairon 20, Golbat 20
  - uncommon: Medicham 15, Hariyama 15, Sableye 10, Mawile 10
  - rare: Exploud↑ 10, Crobat↑ 10, Aggron↑ 10, Durant+ 5, Boldore+ 5
  - ultra-rare: Gigalith+↑ 2
- **Water (surf / fishing):**
  - common: Barboach 100, Magikarp 65, Luvdisc 60, Wailmer 40
  - rare: Whiscash↑ 50, Gyarados↑ 32, Wailord↑ 20
- one-offs, not spawned: Golbat, Tentacool, Tentacruel

### Oreburgh Gate
- **Cave floor:**
  - common: Zubat 48, Psyduck 35
  - uncommon: Geodude 15
  - rare: Graveler↑ 8, Woobat+ 5, Rolycoly+ 5, Roggenrola+ 5, Nacli+ 5, Golbat 2
  - ultra-rare: Golem↑ 4, Swoobat+↑ 2, Naclstack+↑ 2, Gigalith+↑ 2, Garganacl+↑ 2, Coalossal+↑ 2, Carkol+↑ 2, Boldore+↑ 2, Crobat↑ 1
- **Water (surf / fishing):**
  - common: Magikarp 100, Psyduck 60, Gyarados 55, Whiscash 45, Barboach 45, Zubat 30
  - uncommon: Golduck 5, Golbat 5
  - rare: Crobat↑ 2

### Ravaged Path
- **Cave floor:**
  - common: Zubat 65, Psyduck 35, Geodude 20
  - rare: Graveler↑ 10, Woobat+ 5, Tympole+ 5, Drilbur+ 5
  - ultra-rare: Golem↑ 5, Swoobat+↑ 2, Seismitoad+↑ 2, Palpitoad+↑ 2, Excadrill+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Psyduck 60, Gyarados 55, Whiscash 45, Barboach 45, Zubat 30
  - uncommon: Golduck 5, Golbat 5
  - rare: Crobat↑ 2

### Route 207-208 (Mt. Coronet south passage)
- **Cave floor:**
  - common: Geodude 23, Bronzor 20
  - uncommon: Meditite 17, Cleffa 12, Machop 10, Chingling 10, Zubat 8, Clefairy 7, Nosepass 5
  - rare: Graveler↑ 12, Bronzong↑ 10, Medicham↑ 8, Woobat+ 5, Roggenrola+ 5, Minior+ 5, Machoke↑ 5, Chimecho↑ 5, Carbink+ 5, Clefable↑ 4, Probopass↑ 2
  - ultra-rare: Golem↑ 6, Swoobat+↑ 2, Machamp↑ 2, Gigalith+↑ 2, Boldore+↑ 2
- **Water (surf / fishing):**
  - common: Magikarp 100, Zubat 90, Gyarados 55, Whiscash 45, Barboach 45
  - uncommon: Golbat 10
  - rare: Crobat↑ 5

### Route 211 (Mt. Coronet north passage)
- **Cave floor:**
  - common: Geodude 23, Bronzor 20
  - uncommon: Meditite 17, Machop 10, Chingling 10, Zubat 8, Cleffa 7, Nosepass 5
  - rare: Graveler↑ 12, Bronzong↑ 10, Medicham↑ 8, Mienfoo+ 5, Machoke↑ 5, Hawlucha+ 5, Chimecho↑ 5, Carbink+ 5, Bramblin+ 5, Golbat↑ 4, Clefairy↑ 4, Probopass↑ 2
  - ultra-rare: Golem↑ 6, Mienshao+↑ 2, Machamp↑ 2, Brambleghast+↑ 2, Crobat↑ 2, Clefable↑ 2

### Chargestone Cave
- **Cave floor:**
  - common: Joltik 38, Klink 22, Ferroseed 20
  - uncommon: Nosepass 10, Tynamo 5, Boldore 5
  - rare: Galvantula↑ 19, Klang↑ 11, Ferrothorn↑ 10, Togedemaru+ 5, Tadbulb+ 5, Probopass↑ 5, Dedenne+ 5, Gigalith↑ 2, Eelektrik↑ 2, Drilbur ·
  - ultra-rare: Klinklang↑ 6, Bellibolt+↑ 2, Eelektross↑ 1, Excadrill↑ ·

### Twist Mountain
- **Cave floor:**
  - common: Boldore 27
  - uncommon: Durant 15, Gurdurr 13, Beartic 12, Woobat 10, Heatmor 10, Cryogonal 8, Onix 5
  - rare: Gigalith↑ 13, Conkeldurr↑ 7, Swoobat↑ 5, Rolycoly+ 5, Nacli+ 5, Cetoddle+ 5, Bergmite+ 5, Steelix ·, Excadrill ·
  - ultra-rare: Naclstack+↑ 2, Garganacl+↑ 2, Coalossal+↑ 2, Cetitan+↑ 2, Carkol+↑ 2, Avalugg+↑ 2

### Victory Road (Unova)
- **Cave floor:**
  - common: Druddigon 80, Boldore 80, Banette 70, Golurk 30, Zweilous 20, Onix 20
  - rare: Gigalith↑ 40, Steelix↑ 10, Hydreigon↑ 10, Noibat+ 5, Hawlucha+ 5, Falinks+ 5, Excadrill ·
  - ultra-rare: Noivern+↑ 2
- **Water (surf / fishing):**
  - common: Poliwag 70, Basculin 70, Marill 30, Buizel 30
  - rare: Poliwrath ·, Poliwhirl ·, Politoed ·, Floatzel ·, Azumarill ·

## Grand Underground (themed)

Weights left out are 10.

### Grand Underground · southwest sector
- **Cave floor:**
  - common: Roselia, Budew, Combee, Cherubi, Hoppip, Sunkern
  - uncommon: Mareep, Tropius, Bulbasaur, Chikorita, Treecko, Turtwig
  - rare: Scyther, Pinsir, Absol, Gligar, Teddiursa, Skiploom↑, Flaaffy↑, Cherrim↑, Smoliv+, Petilil+
  - ultra-rare: Roserade↑, Vespiquen↑, Jumpluff↑, Ampharos↑, Sunflora↑, Scizor↑, Lilligant+↑, Arboliva+↑

### Grand Underground · southeast sector
- **Cave floor:**
  - common: Croagunk, Skorupi, Wooper, Barboach, Grimer
  - uncommon: Quagsire, Tangela, Paras, Venonat, Nidoran♀, Nidoran♂, Ekans, Seviper
  - rare: Lickitung, Gligar, Swinub, Toedscool+, Shroodle+, Parasect↑, Arbok↑, Muk↑
  - ultra-rare: Toxicroak↑, Drapion↑, Tangrowth↑, Venomoth↑, Nidoqueen↑, Nidoking↑, Lickilicky↑, Toedscruel+↑, Grafaiai+↑

### Grand Underground · central sector
- **Cave floor:**
  - common: Geodude, Onix, Bronzor, Hippopotas, Cubone
  - uncommon: Graveler, Rhyhorn, Aron, Lairon, Phanpy, Baltoy, Trapinch, Shuckle
  - rare: Larvitar, Beldum, Sandshrew, Gligar, Teddiursa, Roggenrola+, Nacli+, Rhydon↑, Marowak↑
  - ultra-rare: Golem↑, Steelix↑, Bronzong↑, Hippowdon↑, Aggron↑, Donphan↑, Claydol↑, Pupitar↑, Tyranitar↑, Metang↑, Metagross↑, Gigalith+↑, Garganacl+↑

### Grand Underground · northwest sector
- **Cave floor:**
  - common: Psyduck, Buizel, Croagunk, Barboach
  - uncommon: Corphish, Squirtle, Totodile, Mudkip, Piplup, Gible
  - rare: Lickitung, Scyther, Pinsir, Gabite, Wiglett+, Tympole+, Golduck↑, Floatzel↑
  - ultra-rare: Garchomp↑, Crawdaunt↑, Whiscash↑, Seismitoad+↑, Wugtrio+↑
- **Water (surf / fishing):**
  - common: Tentacool, Shellder, Horsea, Barboach
  - uncommon: Staryu, Corsola, Carvanha
  - rare: Tentacruel↑, Seadra↑, Sharpedo↑
  - ultra-rare: Cloyster↑, Starmie↑, Kingdra↑

### Grand Underground · northeast sector
- **Cave floor:**
  - common: Gastly, Meditite, Chingling, Bronzor, Natu
  - uncommon: Misdreavus, Kadabra, Girafarig, Drowzee, Ralts, Duskull, Sableye, Mawile, Lunatone, Solrock
  - rare: Togepi, Smoochum, Elekid, Absol, Bagon, Ditto, Kirlia↑, Dusclops↑, Haunter↑, Sinistea+, Hatenna+
  - ultra-rare: Gengar↑, Mismagius↑, Alakazam↑, Gardevoir↑, Gallade↑, Dusknoir↑, Bronzong↑, Salamence↑, Polteageist+↑, Hatterene+↑

### Grand Underground · northern sector
- **Cave floor:**
  - common: Snover, Sneasel, Snorunt, Swinub
  - uncommon: Delibird, Spheal, Seel, Beldum, Smoochum
  - rare: Magnemite, Swablu, Glalie, Sealeo↑, Piloswine↑, Cryogonal+, Frigibax+, Cubchoo+
  - ultra-rare: Abomasnow↑, Weavile↑, Froslass↑, Walrein↑, Mamoswine↑, Dewgong↑, Metang↑, Beartic+↑, Arctibax+↑, Baxcalibur+↑
