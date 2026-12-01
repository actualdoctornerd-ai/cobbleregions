# Skyscrapers proposal: high-rise pieces for the big Pokémon cities

Status: design prototype (Nov 2026). Five structure templates have been generated and rendered. **Nothing is wired into world generation**: the files live in `prototypes/skyscrapers/`, outside `src/`, and no structure JSON, template pool or Cobble Regions code refers to them.

This fills the gap noted in `city-styles-proposal.md`: no Fabric 1.21.1 pack provides skyscrapers, so the HIR (high-rise) cities need a Cobble Regions-owned high-rise pool (section 4.4 there).

![Lineup](../../prototypes/skyscrapers/lineup_all_designs.png)

(A side-by-side render with COBBLEVERSE's buildings, `lineup_with_cobbleverse.png`, is kept out of the repository because those builds are all rights reserved.)

*Front elevations at the same scale: the COBBLEVERSE Radio Tower and Team Galactic HQ on the left, then the five prototypes.*

## 1. What the COBBLEVERSE buildings are made of

I read the block data of four COBBLEVERSE templates directly from the pack zips.

| Building | Template size (x × z × y) | Massing | Floor height | Main / accent / glass / trim |
|---|---|---|---|---|
| Radio Tower `cobbleverse:rocket_radio_tower` (Johto DP) | 41 × 42 × 60 | 37×37 three-storey podium, a 25×25 step, a 7×7 orange shaft, a saucer observation deck that widens 15→27, and an iron-bar lattice mast to y≈55 | about 7 (slabs at y≈2, 9, 16) | gray concrete (≈5000) and cyan terracotta (≈4200) / yellow concrete and terracotta, orange terracotta shaft / light-blue stained glass / polished tuff pilasters, an obsidian band, sea lanterns |
| Team Galactic HQ `cobbleverse:team_galactic_hq` (Sinnoh DP) | 112 × 80 × 53 | long, low, symmetric slab: blue wings, a grey ribbed centre dome, a yellow arch reaching y≈48 | about 6 per band | Rechiseled quartz pillars (≈17k), cyan terracotta, blue concrete / yellow concrete / light-blue and tinted glass / smooth quartz, iron block, end rods |
| Team Rocket tower `cobbleverse:team_rocket_tower` | 30 × 22 × 60 | 26×18 base to y≈20, a 12×13 tower to y≈45, then an iron-bar antenna to y≈57 | about 3, so dense and cramped | deepslate tiles / cyan and light-blue terracotta, black concrete / light-blue glass behind iron-bar grilles / stone slabs, polished tuff |
| BCA department store `bca:default/centers/center_department_store` | 40 × 72 × 41 (plot) | a 31×31 building at the back of a deep garden forecourt, with a hipped red roof and glass lantern | 7–10 (shop jigsaws at y 0, 7, 17) | dark prismarine pillars, smooth quartz with quartz-stair cornices / black concrete, waxed oxidised copper / glass panes / a red-nether-brick roof |

The BCA store is the model for jigsaw use. It has about 30 jigsaws: paths and decoration on its edges at y=0, plus shopkeeper NPC jigsaws (`bca:stores/store_workers`) on each floor.

I read the Cobblemon Cities & Structures page and gallery on Modrinth. The text gives no palettes or heights, and its gallery has a Silph Co and a Celadon image but no Saffron or department store image, so I matched the COBBLEVERSE blocks rather than CCS's.

### Why these read as "Pokémon city" and not generic Minecraft

1. **Flat, saturated colour fields.** The walls are concrete and terracotta in two or three colours (grey + cyan, blue + white, prismarine + quartz), not textured stone or wood.
2. **One loud accent colour**, almost always yellow, on parapets, crowns and arches.
3. **A strong horizontal band at every floor**, and simple repeated window bays.
4. **Light-blue stained glass** as the default glass, with sea lanterns as the default light.
5. **Chunky, symmetric massing with one crowning element**: a mast, saucer, dome, spire or arch. You can read the silhouette from far away, like the in-game sprites.
6. **Pokémon interiors at street level**: CobbleFurnies poké-wool carpets, porcelain floors, PCs and shopkeepers. Upper floors are sparse.
7. **A plaza in front** of the entrance (the forecourt garden, the Radio Tower's yard).

The prototypes follow all seven.

## 2. The five variants

All five stay within the current **80-block height cap**, masts and spires included.

| Variant | Plot (x × z) | Floors × floor height | Roof y | Template height |
|---|---|---|---|---|
| A Castelia Glass Office | 29 × 31 | 14 × 5 | 70 | 80 |
| B Galactic Stepped HQ | 35 × 37 | 9 × 6 | 54 | 77 |
| C Broadcast Tower | 29 × 31 | 11 × 5 | 55 | 80 |
| D Saffron Apartments | 29 × 29 | 12 × 4 | 48 | 58 |
| E Department Store | 35 × 37 | 8 × 6 | 48 | 57 |

Shared conventions:
- Front = **north** edge (z = 0), with a 3–4 block sidewalk strip in the template.
- y = 0 is street level. The entrance is double doors at y = 1–2 under a canopy.
- One `minecraft:jigsaw` sits at the centre of the front edge at y = 0, facing north (`north_up`). It has `name cobbleregions:building_front`, `target cobbleregions:street`, `pool cobbleregions:city/streets` and `final_state` = the sidewalk block. All three ids are placeholders.
- **Core:** every building has a two-lane switchback staircase that reaches every floor, plus a ladder shaft (a stand-in for an elevator) that serves the floors.
- **Roof access:** a small stair/elevator housing in the corner of the top roof. A ladder from the top floor rises into it, and a door opens onto the roof. Helipads, spires, masts and tanks are placed away from it, so no ladder lands inside a feature. A flood-fill check confirmed you can walk from the street to the top floor by stairs and out onto the roof.
- Floors have sea lanterns set in the slab every 5–6 blocks, so the interiors stay lit and mob-free.
- Interior volume is written as air, which clears terrain. Everything outside the building is structure void.
- **Blocks:** outside walls are vanilla. Interiors and street props use furniture from the pack's mods (CobbleFurnies, Handcrafted, Cobblemon), the same kinds COBBLEVERSE and CCS use. `validate.py` checks every block id against the vanilla 1.21.1 server jar and the mod jars.
- **Exterior detail** (`details.py`):
  - facade: projecting pilasters, per-floor ledges, stair cornices, window sills, iron-bar balcony railings, AC units, downpipes, a fire escape on the apartments
  - entrances: glass vestibules (the revolving-door feel), canopies, banners
  - ground floor: shopfronts with display windows, striped awnings and colour sign bands (Poké Mart blue, café, florist, boutique)
  - frontage: planters, benches, bins, bike racks, bollards, vending machines
  - roofs: AC boxes, vents, satellite dishes, solar rows, skylights, terrace planters
- **Interiors:** furnished lobbies (reception desks with monitors, sofas, plants, PCs), office floors with desk clusters (every third floor adds a meeting table and a lounge), furnished flats (kitchen, bed, sofa + TV, dining table), store floors with display-case aisles and cashier counters, and an observation-deck café.

### A. Castelia Glass Office — `castelia_glass_office.nbt`

![A](../../prototypes/skyscrapers/castelia_glass_office_iso.png)

- **Size:** plot 29 × 31; tower 27×27 (9 floors) → 21×21 (3 floors) → 15×15 glass crown (2 floors); 14 floors × 5 blocks; roof at y 70; a short mast with its tip at y 79 (template **80** tall).
- **Palette:** light-blue stained glass curtain wall; light-gray concrete corner piers and mullions; smooth-quartz floor bands, with a cyan-terracotta band every fourth floor; a crown of glass with a sea-lantern band and a cyan cap; a yellow helipad "H" on the roof; an iron-bar mast with a lamp, end rod and lightning rod.
- **Interior:** the lobby has a quartz/diorite checker floor, a red poké-wool runner, a reception desk, benches and plants. The upper floors are open plates. The setback terraces are reached through a door on the front.
- **Suits:** **Castelia** (its headline), Saffron (around Silph Co), Jubilife, Lumiose's outer ring and Black City.

### B. Galactic Stepped HQ — `galactic_stepped_hq.nbt`

![B](../../prototypes/skyscrapers/galactic_stepped_hq_iso.png)

- **Size:** plot 35 × 37; a ziggurat of 33 → 27 → 21 → 15 tiers (3 + 2 + 2 + 2 floors); 9 floors × 6 blocks; roof at y 54; a stepped yellow/blue spire to y 76 (template **77** tall).
- **Palette:** taken directly from the Galactic HQ. Blue concrete spandrels and piers, light-blue and blue glass in two-high ribbons, smooth-quartz bands and corners, a yellow-concrete parapet on every terrace, and cyan terracotta and glass in the lobby.
- **Interior:** the lobby has a yellow "security" counter and a blue poké-wool runner. Each tier has a walk-out terrace.
- **Suits:** **Veilstone** (as a Galactic HQ annex), Jubilife, Sunyshore, Hearthome. It can also serve as a generic "corporate HQ" anywhere the Silph/Devon/Galactic look fits: Silph Co in Saffron, Devon Corp in Rustboro.

### C. Broadcast Tower — `goldenrod_broadcast_tower.nbt`

![C](../../prototypes/skyscrapers/goldenrod_broadcast_tower_iso.png)

- **Size:** plot 29 × 31. A 27×27 three-storey studio podium, a 13×13 shaft (5 floors), a 19×19 glass observation deck (2 floors) with a saucer rim, a 13×13 plant floor (roof at y 55), and a tapering iron-bar lattice mast with orange collars to y 79 (template **80** tall). It has 11 floors × 5 blocks.
- **Palette:** follows the Radio Tower. Gray concrete, cyan terracotta, polished-tuff pilasters, an orange-terracotta and gray shaft with yellow bands every third floor, light-blue glass, and an obsidian deck floor band.
- **Interior:** the lobby has bookshelves, a studio desk and a red runner. The shaft floors are small rooms with slit windows. The deck has glass on all sides, and its roof is a walkable terrace.
- **Suits:** **Goldenrod** (a taller sibling of the Radio Tower), Jubilife (Jubilife TV), Lumiose (as a stand-in for Prism Tower until a bespoke one exists), Castelia. Use one per city at most; it's a landmark.

### D. Saffron Apartments — `saffron_apartments.nbt`

![D](../../prototypes/skyscrapers/saffron_apartments_iso.png)

- **Size:** plot 27 × 29; building 25 × 23; 12 floors × 4 blocks; roof at y 48; a wooden water tank on legs to **57**.
- **Palette:** white-terracotta walls, orange-terracotta corners and floor bands on alternate floors, glass windows in pairs, quartz-slab balconies with white glass-pane railings in a staggered pattern on the front and back, and a brick and glass ground floor.
- **Interior:** each floor has a double-loaded corridor with four flats per side behind doorways. The lobby has barrel "mailboxes" and a gray runner. The roof has AC boxes and the water tank.
- **Suits:** filler in **Saffron**, **Celadon** (Celadon Mansion), Jubilife, Castelia, Goldenrod, Lilycove, Hearthome. This is the most repeatable piece, and it needs colour variants (see section 4).

### E. Department Store — `celadon_department_store.nbt`

![E](../../prototypes/skyscrapers/celadon_department_store_iso.png)

- **Size:** plot 35 × 37; building 33 × 33; 8 floors × 6 blocks; roof at y 48; a pavilion roof to **56**.
- **Palette:** follows the BCA store. Dark-prismarine piers, smooth-quartz bands, black-concrete spandrels, glass bays, a red-nether-brick awning over the display windows, and a "Mart" sign band on the top floor in red concrete with sea-lantern and white panels.
- **Interior:** every floor has two counters, shelving (alternating barrels and bookshelves) and potted azaleas. The lobby has a black-and-quartz floor and a red runner. The roof garden, as in Celadon's rooftop, has moss and azalea planters, benches, and a glass pavilion with a hipped red roof and "vending machines" (cyan terracotta under sea lanterns).
- **Suits:** **Celadon**, **Goldenrod**, **Lilycove**, Veilstone, Castelia. The BCA store already appears in `default_large`. This is the taller big-city version.

## 2b. General-purpose kit (low and mid-rise)

The city layouts flagged 96 of 163 lots as `needs`: most streets want 2–5-floor buildings, below the original kit's minimums. The kit now has ten more general-purpose designs, and the original five go lower. None of these is a named landmark; those come later.

![All designs](../../prototypes/skyscrapers/lineup_all_designs.png)

*Every design at the same scale: the original five, their new low variants (office 5 floors, Galactic 3, apartments 3, department store 3), then the new kit.*

| | Design | Template | Size range (w × d × h) | Floors | What it is |
|---|---|---|---|---|---|
| F | Shops + flats | `kit_shopflat.nbt` | 26–34 × 25–33 × 13–17 | 2–3 | 2–3 shopfronts (Poké Mart, café, florist, bakery, boutique) with awnings and sign bands; flats above with their own street door and stair; fenced back yard |
| G | Corner café | `kit_cafe.nbt` | 24–32 × 23–27 × 7–17 | 1–3 | small café with wrap-around awnings, counter and tables, outdoor terrace with parasol tables and planters; flat above |
| H | Small office | `kit_small_office.nbt` | 20–28 × 28–32 × 17–25 | 3–5 | ribbon windows, glass lobby with canopy, core, desk floors, rear parking with cars |
| I | Townhouse row | `kit_townhouses.nbt` | 26–35 × 22–25 × 16–22 | 2–3 | 3–5 terraced houses in alternating colours, varied doors, bay windows, pitched roof with chimneys, own stairs and rooms, fenced gardens |
| J | Small hotel | `kit_hotel.nbt` | 22–30 × 24–28 × 21–41 | 4–9 | porte-cochère, flags, blade sign, lobby with reception and lounge, double-loaded room floors, roof-terrace tables |
| K | Warehouse | `kit_warehouse.nbt` | 35 × 24–28 × 12 | 1 tall storey | loading docks, pallet racks, mezzanine office, skylight strips, caged roof ladder at the wall, container yard |
| L | Civic block | `kit_civic.nbt` | 26–34 × 25–29 × 15–20 | 2–3 | portico with columns and pediment, flagpoles; fitted out as a library, school or clinic by seed |
| M | Plaza lot | `kit_plaza_lot.nbt` | 32–36 × 32–36 | – | ring paving, fountain, tree planters, benches, lamps, kiosk |
| N | Park lot | `kit_park_lot.nbt` | 32–36 × 32–36 | – | loop path, pond with lily pads, trees, flower beds, sandpit and slide, benches, lamps |
| O | Promenade lot | `kit_promenade_lot.nbt` | 32–36 × 32–36 | – | waterfront filler: paved promenade, boardwalk and railing on the sea side, benches facing the water, mooring posts, ice-cream kiosk |

Lower ranges for the original designs: office 5–14 floors (low offices get one setback floor and the glass crown), Galactic 3–9 (tiers spread over the floors), apartments 3–16, department store 3–10.

Same quality bar as the towers:
- **Exterior detail first:** cornices, ledges, pilasters, shopfronts, awnings, bay windows, chimneys, frontage props.
- **Furnished interiors** from the same kit: shops, flats, offices, hotel rooms, library, school or clinic.
- **Roof access:** a housing in the roof corner on every flat roof. The warehouse and the one-storey café use a ladder on the outside wall.
- **Stairs stay clear:** stair cores and doors are kept clear of furniture by reserved cells and doormats.
- **Height and colour:** everything stays under the 80-block cap, with muted palettes.

### City palettes

`Variant(palette='city:<name>')` reads that city's `style.palette` from `prototypes/city-layouts/<name>.json` and assigns its blocks to roles:
- wall, second wall, trim, roof, glass, accent, awning wool, paving
- each design's placeholder blocks are swapped for the chosen role blocks, including the matching stairs and slabs
- walls, trims and roofs refuse bright blocks, so bright colours only reach the small accent roles

Any design can be built in any of the 13 city palettes.

### Kit-to-lot mapping

`prototypes/city-layouts/kit_mapping.json` (made by `gen_kit_mapping.py`) assigns every `needs` lot a design, floor count and seeded variant in the city's palette and scheme:

| Layout asked for | Kit design |
|---|---|
| low-rise, 2 floors | townhouses, shops + flats, or a café |
| low-rise, 3 floors | shops + flats, townhouses, café, or a civic block |
| low-rise, 4+ floors | apartments, small office or hotel |
| short apartments, 2 floors | townhouses or shops + flats |
| short apartments, 3–5 floors | apartments at that height |
| short office, 3–4 floors | small office |
| short office, 5–9 floors | office at that height |
| short Galactic | Galactic at 3–6 floors |

Every entry was built and checked against its 36 × 36 lot: **96 of 96 `needs` lots are covered.** The mix is 27 offices, 21 apartments, 14 small offices, 13 townhouse rows, 10 shops + flats, 5 cafés, 3 Galactic, 2 civic and 1 hotel.

### Department-store mart

`celadon_department_mart.nbt` (base `dept_mart`, 6–10 floors) is the department store fitted out as a multi-seller mart:
- **Merchants:** floors 1–5 each have two counters, and each counter has one of COBBLEVERSE's own department-store merchants.
  - They are the `cobbledollars:cobble_merchant` entities from `bca:stores/store_workers`, copied with their full NBT (shop offers, villager data, name, invulnerable, persistent).
  - The template stores them in its `entities` list, facing the customers, with NoAI set so they stay behind the counter.

  | Floor | Merchants |
  |---|---|
  | 1 | Poké Trader, Potions Salesman |
  | 2 | Pokeball Specialist, Pokemon Pharmacist |
  | 3 | X-Item Merchant, Battle Master |
  | 4 | TM Archivist, Pokémon Tech Specialist |
  | 5 | Master of Stones, Evolution Specialist |
- **Fittings:** every counter has a name sign with the floor number, coloured plaques and display cases.
- **Escalators:** 2-wide quartz stair runs with glass balustrades link floors 1–5, alternating sides. The core stairs serve the rest.
- **Where it's used:** only in the four cities whose games have a department store: Celadon, Goldenrod, Lilycove and Veilstone.

## 3. How they would be used

**a) Single landmark towers.** Use one structure JSON per tower, copying how COBBLEVERSE ships the Radio Tower: `type: minecraft:jigsaw`, `size: 1`, a one-element start pool, `terrain_adaptation: beard_thin`, `project_start_to_heightmap: WORLD_SURFACE_WG`. Cobble Regions would then place it as one of a city's swapped-in buildings, the way the gym and Ecruteak's towers are handled now. The Broadcast Tower and the Galactic HQ fit this role best.

**b) Pieces in a jigsaw city.** This is the main goal for HIR cities.
- A street pool (`cobbleregions:city/streets`: straights, crossings and plazas) has side jigsaws with `pool = cobbleregions:city/highrise_lots` and `target = cobbleregions:building_front`.
- The high-rise lot pool lists these templates, weighted. Apartments would be common, offices medium, and the store or broadcast tower rare or one-off.
- Each template's own jigsaw is the `cobbleregions:building_front` connector. Its target and pool point back at the street, so a tower can also be the start piece and grow its own frontage.
- This fits the CCS-kit plan in `city-styles-proposal.md`: our HIR lots can be aliased into a `lithostitched:jigsaw` CCS-style city through `pool_aliases`.
- Plots are 27–35 wide, so 2–3 lots fit along one side of an 80-block tile. Big cities are about 320 blocks across, which leaves room for a dense core plus districts.

## 4. Next steps

1. **Look at them in-game.** No server run is needed to inspect them.
   - Copy an `.nbt` to `<world>/generated/cobbleregions/structure/<name>.nbt` (1.21 uses the singular `structure` folder).
   - Load it with a **structure block** (Load mode, name `cobbleregions:castelia_glass_office`), or run `/place template cobbleregions:castelia_glass_office ~ ~ ~`.
   - Vanilla structure blocks stop at 48 blocks per axis. The pack already has *Huge Structure Blocks*, which lifts that limit; otherwise use `/place template`.
2. **Iterate on the look.** Edit `gen_skyscrapers.py` and run `python gen_skyscrapers.py`, then `python validate.py` (format, jigsaw, palette and walkability checks). Re-render with the Pillow-equipped runtime: `python render_previews.py`.
3. **Variants.** Each type should get two or three palettes chosen per city, either through a processor list or as separate templates:
   - Castelia: glass and grey
   - Saffron: tan and brown
   - Jubilife: white and teal
   - Goldenrod: gold and grey
   - Lilycove: white and sea-blue

   Also add 24-wide lots for tight blocks and a corner-lot version with two street faces.
4. **Interiors.** Add NPC jigsaws on the store floors. BCA does this with `bca:stores/store_workers`, which is ARR, so we would reference the pool, not copy it. Add RCT trainer spawners to offices, and a real elevator if a COBBLEVERSE mod provides one; otherwise a bubble column.
5. **Wiring (later, separate change).**
   - Structure JSON and template pools under `src/main/resources/data/cobbleregions/`.
   - The street pool.
   - Cobble Regions' per-city choice of HIR pool for Castelia, Saffron, Goldenrod, Jubilife, Lumiose, Celadon and Lilycove.
   - Then test placement on the ocean-world terrain, especially `beard_thin` on sloped coastal tiles.

## 5. Demo city

A demo downtown built from seeded variants of the five designs, for viewing in BlueMap. Nothing is wired into world generation.

![City plan](../../prototypes/skyscrapers/city_demo_plan.png)

![City iso](../../prototypes/skyscrapers/city_demo_iso.png)

### What it is

- **File:** `prototypes/skyscrapers/city_demo.nbt`. It's one structure template (DataVersion 3955), **260 × 80 × 260**, about 0.98 M blocks, 3.0 MB.
- **Ground:** y = 0 is a complete base layer. Street level is y = 1.
- **Streets:** a 3 × 3 grid of 72-block city blocks.
  - Streets are 7 wide with 2-wide sidewalks and curbs, a dashed centre line, zebra crossings and stop lines.
  - Along them: lamp posts every 12 blocks, street trees in planters, bollards at the crossings, six bus shelters, about 100 parked cars, and a two-sided street-name sign at every intersection.
- **Square:** the middle block is the centrepiece.
  - The pack's real **Cobblemon Cities & Structures Pokémon Center and Poké Mart** (MIT; NPCs and jigsaws left out) face the square from the north, with vending machines between them.
  - A raised stone platform with steps on all four sides holds a second, quartz-edged terrace.
  - On the terrace: a two-tier fountain with a Pikachu statue, and Bulbasaur, Charmander and Squirtle statues on plinths at the corners.
  - Paving in concentric rings, tree planters at the corners, flower planters between the steps, benches, bins and lamps.
- **Buildings:** the other 8 blocks hold **26 buildings** and 6 pocket parks.
  - Each lot is 36 × 36 and every building faces a street (the north row of a block faces north, the south row is rotated 180°).
  - Taller towers stand next to the square, lower apartments and stores at the edges. No building shares its base design with its row or back-to-back neighbour.
  - Mix: 7 offices, 4 Galactic, 1 broadcast tower, 7 apartments, 7 department stores. Heights run from 35 to 80.

### Colour schemes

The city draws its colours from two muted schemes, one per district, so neighbouring buildings read as one place:

| Scheme | Where | Cladding | Glass | Accents |
|---|---|---|---|---|
| **cool** | the four blocks next to the square (14 buildings) | grey, white, quartz; dark prismarine / deepslate stores | light blue, smoke | teal or navy bands, Galactic gold |
| **warm** | the four corner quarters (12 buildings) | sandstone, cream, muted brick; prismarine / green / navy stores | smoke, clear | brown, terracotta, red sign bands |

Bright colours appear only as small accents: sign bands, awnings, trims, the Galactic gold parapets and spire tip, the red-and-white Pokémon Center. Sampling only ever picks from these scheme lists, so **no seed can produce a full bright-orange, cyan or purple building**. The five base templates keep their original look; the city uses only the scheme variants.

### Variations

`sample_variant(base, seed, scheme=...)` draws a reproducible variant from `random.Random('<base>/<seed>')`. The knobs are:

- **Footprint:** width and depth ±4. The city limits these so every building fits its lot.
- **Floor count:** inside the 80-block cap.
- **Roof:** the design's own (helipad + mast, spire, lattice mast, water tank, Celadon garden), `helipad`, `mast`, `water_tank`, `roof_garden` or `antenna_cluster`. Rooftop clutter is added on top of any of them.
- **Palette:** glass, cladding and accent, from the scheme.
- **Mirroring** in x.

`variant_settings.json` holds the parameter space and the schemes. `city_demo_layout.json` lists every building with:
- id, base design, tier and scheme
- the seed and its resolved variant knobs
- position (template origin x, z at y 0), rotation (0 / 180) and mirror flag
- size and roof height

It also lists the parks, the square (Center, Mart, platform, fountain), the street names and the grid constants. That is enough to rebuild the city later as a jigsaw city or as Cobble Regions-placed structures.

### Checks

`python validate.py` checks the city and the five templates:
- correct format and DataVersion
- the base layer fills all 67,600 cells at y = 0
- no jigsaw blocks left
- max y = 79
- every block id exists in vanilla 1.21.1 or a pack mod jar
- a walk from the square enters **all 26 buildings and reaches every roof** through its access housing

A separate stress test of 60 random variants found none over 80 blocks; stairs reached every top floor and every roof was reachable.

### How to load it

- `/place template` or a structure block: needs the Huge Structure Blocks mod, since vanilla stops at 48. Put the file in `<world>/generated/cobbleregions/structure/city_demo.nbt`. Place it on flat ground: only the buildings' interiors are cleared, not the air above the streets.
- BlueMap only shows it after it is placed in a world.

### Regenerate

- `python gen_city.py` writes the `.nbt` and the two JSON files. It reads the Pokémon Center and Mart from the CCS jar.
- `render_city.py`, run with the Pillow runtime, writes the plan and iso PNGs.
- Change `CITY_SEED` in `gen_city.py` for a different city.

## 6. Open questions

1. Is the **city mapping** in section 2 right? In particular: should Saffron get the Galactic-style HQ as its Silph Co stand-in, or keep the Rocket tower plus offices?
2. Should these be **landmarks** (one or two per city), **jigsaw lot pieces** (many per city), or both?
3. **Palette rule:** outer walls are still vanilla; furniture now uses CobbleFurnies, Handcrafted and Cobblemon. Should facades also use Rechiseled, the way the Galactic HQ does?
4. Is **ladder-only vertical access** fine above the stairs, or should we find an elevator block?
5. Should the **street kit** be ours, or should we wait on CCS, which needs the CobbleDollars bump?

## 7. The 13 cities

`build_cities_dense.py` (the dense pass below; `build_cities.py` holds the shared helpers and the first, sparse build) builds every layout in `prototypes/city-layouts/` into `prototypes/skyscrapers/cities/<city>.nbt`, together with `<city>_placements.json` (what went where) and `<city>_plan.png`. `cities/overview.png` shows all 13 plans.

- **Streets:** roads with centre dashes, sidewalks in the city's paving, lamps every 12 blocks, and street trees where the guide asks for greenery.
- **Ground:** parks, plazas and water come from the layout.
- **Buildings:** every building lot uses the kit in the city's palette, from `kit_mapping.json` for the `needs` lots and from the layout's own variant otherwise.
- **Specials:**
  - Pokémon Centers and Marts use the pack's CCS templates.
  - The four game department stores use the mart.
  - Generic `lowrise` specials get a fitting kit design (hotel, school, café and so on).
  - Every other landmark is a fenced, signed placeholder plot.
- **Style check:** the build runs a style check per city and fixes what fails. Results are in `docs/research/city-style-check.md`; all 13 cities pass.
- **Validation:** `python validate.py cities` checks the city files.

### Dense pass

`build_cities_dense.py` replaces the first build. It reads the same layouts, palettes, guide heights and checks, and packs each city into a downtown:

- **Tighter grid:** long side streets narrow to 5 wide (3-wide road), avenues and boulevards to 11 (7-wide road). The removed columns and rows are cut out of the city, so every block, park, water area and landmark keeps its order and relative position.
- **Packed blocks:** every block is filled with kit buildings in rows along its street fronts, back to back where the block is deep. Terraces and shop rows share party walls, and other buildings stand 1 block apart.
- **Height variation:** heights vary along each block inside the guide's range, using a slow wave plus jitter, with the taller fronts on the main avenues.
- **Smaller placeholders:** landmark placeholder plots shrink to the landmark's real footprint (the template hint, the COBBLEVERSE structure size, or 3/4 of the plot for custom landmarks). Park landmarks become designed parks.
- **No bare land:** every leftover cell becomes a designed pocket. Large ones become pocket parks with lawn, paths, trees, flower beds, benches, lamps and a fountain; small ones become paved courtyards with planters.
- **Kept from before:** Pokémon Centers, Marts, the department-store mart in the four department-store cities, the style check and the walk check.

New sizes and the before/after density are in `docs/research/city-style-check.md`.

### Route gatehouse and suburb mockups

**Gatehouse (`kit_gatehouse.nbt`, base `gatehouse`)**
- A small building of 15 × 13 (11–15 × 9–13 by seed), 1–2 floors, with a hipped roof.
- It stands beside the road with its door facing it. Inside: a guard counter with a monitor and chair, a bench, plants and a runner; the second floor is a small lounge.
- It is styled with the city's palette.
- Rule: a gatehouse goes only where the games put one, and only at cities with developed streets.
  - **Saffron:** all four exits have gates in the games (Routes 5, 6, 7 and 8).
  - **Rustboro:** its exits (Routes 104, 115, 116) have none in R/S/E or OR/AS.
  - I couldn't confirm Hearthome's exits online, so it isn't used for a mockup yet.

**Suburb mockups (`build_suburb.py`)** put the densified city plus a transition band into one template:
- `cities/suburb_mockup_saffron.nbt`: an 80-block band.
- `cities/suburb_mockup_rustboro.nbt`: a 36-block band.

From the city edge outwards, the band has:
1. a 5-wide perimeter lane with lamps
2. townhouse rows with fenced gardens and hedges facing the lane, with small shops and cafés near the route roads
3. a park strip (big city only)
4. a feather zone of natural grass, flowers, bushes and trees that thicken outwards, with no hard edge

**Outer half of the band (farm pass):**
- Fenced fields of different sizes and orientations: wheat, carrots, potatoes, beetroot, and the occasional sweet-berry patch, with irrigation channels every fifth row.
- Hedgerows and tree lines along one or two sides of each field.
- Barns and sheds beside some fields (`kit_barn.nbt`, `kit_shed.nbt`).
- Detached houses (`kit_house.nbt`, 1–2 floors, gable roof, front garden with a hedge, fenced back yard). Near a route road they are set back at least 6 blocks and face it; farther out they become the odd farmhouse.
- Houses thin out towards the edge and fields take over.
- Whatever is left feathers into natural grass, flowers, bushes and trees.
- The Rustboro band is 44 blocks wide, so the farm half fits beside the townhouse ring.

Each route road leaves the city at its layout exit and changes as it goes:
- **Surface:** asphalt with lines, then plain asphalt, then stone brick and cobble, then gravel, then a dirt path that fades into grass.
- **Width:** it narrows to the route width of 3.
- **Along it:** lamps get sparser, street trees thin out, and a route signpost stands near the end.
- **Gatehouse:** one sits beside the road where the games have a gate.

### Park kit

`parks.py` designs every park, plaza and pocket-park lot. This covers the layout parks and plazas, the park landmarks, every leftover pocket of 300+ cells, and the suburb park strip, which is cut into 40–70-block lots.

Each lot gets a lawn or paved base and winding paths instead of straight crosses. It also gets mixed-species tree clusters (oak, birch, cherry, spruce, azalea, dark oak), flower borders, benches, lamps, bins and picnic tables, plus 1–3 feature pieces depending on size.

**Feature pieces:**
- **Gardens:** hedge maze (small or large, with a statue, fountain or cherry-tree centrepiece), formal garden (geometric box-edged beds, central basin, cone topiaries), rose garden with pergola arches.
- **Water:** four fountains (tiered, wall fountain, jet pool, Pokémon-statue), and a pond with lily pads, reeds and a bridge.
- **Structures and play:** gazebo / bandstand, playground (sandpit, slide, swings, see-saw), sports court, amphitheatre steps.
- **Mood pieces:** Zen rock garden (raked gravel, rock islands, bonsai, bamboo, stone lantern, cherry tree), community garden (raised crop beds), dog run.

**How the pieces are chosen:**
- By seed, weighted by the city's style guide. For example, Celadon gets formal and rose gardens and mazes, Castelia compact fountain plazas, Hearthome flowery gardens, gazebos and ponds, Opelucid, Veilstone and Rustboro Zen and rock gardens, Nimbasa and Mauville play pieces.
- A lot's main feature never repeats one used by a park within 70 blocks.

**Validation:** `python validate.py parks` finds every open-ground lot of 150+ cells in the cities and mockups. It flags lots where less than 55 % of the cells are dressed, and neighbouring lots (within 70 blocks) whose feature mix is nearly identical.

### Detail correctness checks

`python validate.py details` checks every template (kit, demo city, the 13 cities, the mockups). The Pokémon Center and Mart, which are the pack's own CCS templates, are skipped. It checks:
- **Support:** ladders and wall-mounted signs, banners and plaques need a solid block behind them. Lanterns need a block above (hanging) or below (standing). Standing signs, banners and potted plants need a block below.
- **Doors:** each door has a frame on both sides and its upper half.
- **Beds:** the head is against a wall or nightstand, and the foot is inside the room.
- **Facing furniture:** cabinetry, sofas, fridges, sinks, stoves, TVs, display cases, PCs, healing machines and chests must not face straight into a wall.
- **Monitors** face a chair or open floor, and **chairs** face a desk, table or counter.
- **Merchants** face their counter.
- **Containers:** every chest and barrel carries a `LootTable` that exists in the pack.

**Loot.** Containers now use the BCA loot tables that COBBLEVERSE's own houses use, a few per building:
- `bca:general/bedroom`: wardrobe chests in some flats and hotel rooms
- `bca:general/sittingroom`: office supply barrels and the gatehouse chest
- `bca:general/pokecenter`: store-room barrels on store floors and in Mart shops
- `bca:general/kitchen`: café and bakery
- `bca:general/gardening`: florists, garden and yard barrels, barns, sheds
- `bca:general/workshop`: warehouse chests
- `bca:general/attic` and `bca:general/potions`: library and clinic

Each container also has a fixed `LootTableSeed`. Decorative barrels became chiseled bookshelves (mailboxes, store shelving) or crates (hay, composters, wood).

## Files

- Templates: `prototypes/skyscrapers/{castelia_glass_office, galactic_stepped_hq, goldenrod_broadcast_tower, saffron_apartments, celadon_department_store}.nbt`
- Previews: `*_iso.png`, `*_front.png`, `lineup_with_cobbleverse.png`, `ref_radio_tower_iso.png`, `ref_galactic_hq_iso.png`
- Demo city: `city_demo.nbt`, `city_demo_layout.json`, `variant_settings.json`, `city_demo_plan.png`, `city_demo_iso.png`
- Kit: `kit_*.nbt` (F–O), `low_*.nbt` (low variants), `celadon_department_mart.nbt`, `lineup_all_designs.png`
- Suburb mockups: `cities/suburb_mockup_saffron.nbt`, `cities/suburb_mockup_rustboro.nbt` (+ plans); `kit_gatehouse.nbt`, `kit_house.nbt`, `kit_barn.nbt`, `kit_shed.nbt`
- Cities: `cities/<city>.nbt`, `cities/<city>_placements.json`, `cities/<city>_plan.png`, `cities/overview.png`; style check in `docs/research/city-style-check.md`
- Scripts: `parks.py` (park kit), `gen_skyscrapers.py` (generator + variants + schemes + city palettes), `gen_kit_mapping.py` (needs-lot mapping), `build_cities.py` (city builds + style check), `render_cities.py`, `details.py` (facade, roof, frontage and furniture kit), `gen_city.py` (demo city), `nbt_io.py` (NBT read/write), `validate.py` (re-read and checks), `render_previews.py` / `render_city.py` (voxel renderers, need Pillow)
