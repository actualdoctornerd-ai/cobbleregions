# Converting the Pokémon region atlas

`tools/convert_atlas.py` turns the region atlas (`regions/source/region-plans.json`, researched from the games' maps; its structure is in [region-plans.md](region-plans.md)) into a complete Cobble Regions config folder:

```powershell
python tools/convert_atlas.py regions/source/region-plans.json regions/atlas
```

**Output:** `cobbleregions.json` plus four files per landmass (matrix, elevation, features, places), and `conversion-report.md`, which lists every decision, substitution and anything left out. `python tools/render_cobbleregions_maps.py regions/atlas regions/source/region-plans.json` draws a preview PNG of each landmass.

**Scale and layout:**
- Normal scale: 480 blocks per atlas unit, 80-block tiles. Sinnoh is 4,800 × 4,800 blocks of map (5,600 with its ocean margin). This is the default and writes `regions/atlas`.
- Test scale for quick test worlds: `--scale test` (240 blocks per unit, Sinnoh 2,400 × 2,400), written to `regions/atlas-test`. Validate it with `./gradlew validateRegions -Pdir=regions/atlas-test`.
- The scale only changes the wilderness. Towns and cities keep their footprints exactly, and spread apart where they would crowd. Roads, tunnels and rivers keep their widths. Caverns, lakes, marsh pools, harbours, landmarks and elevation heights keep their sizes. See [`docs/research/scale.md`](../research/scale.md).
- Kanto and Johto are one landmass, joined at Route 27. Sinnoh lies north, Hoenn south and Unova east, each with at least 2,000 blocks of ocean to its neighbours at every scale.
- World spawn is Pallet Town.

**Blending:**
- Where atlas land runs off its frame, it continues for a noisy distance and ends in a ragged coast.
- Single-tile biome specks are smoothed away.
- Narrow (1–2 tile) water strips become land plus a meandering river.
- Inland beach tiles take their neighbours' biome.
- Cobble Regions' own border wobble and smooth heights do the rest.

**Content:**
- **Biomes:** the 24 surface biomes COBBLEVERSE replaces get stand-ins (`--keep-replaced` keeps them).
- **Elevation:** ground Y maps to elevation levels 0–9.
- **Towns:** village fallback lists (themed or big-city villages first, then the pack's own set) and the pack's gym per town. Ecruteak's towers, Goldenrod's Radio Tower and similar buildings go inside their towns.
- **Routes:** land and bridge routes become roads, split at towns. A route's `stretches` in the region maps correct routes the atlas draws differently from the games (Route 218 and 118 are Surf crossings, not bridges; 219–220 is sea and 221 land; 104, 114–115, 123 and 13–15 run on land), with matching `ATLAS_COAST_FIXES` for the water.
- **Town size** (`town_size`): a place with a city build (`src/main/resources/data/cobbleregions/cities/<city>.json`) gets a square footprint of `ceil((max(size x, size z) + 2 × band) / 80)` tiles (6×6 for the 300-block builds, 5×5 for Mauville), the same at every scale (T-12). On the coast the city keeps its whole square (sea under it becomes low land), except on its harbour side: a port city, or a coastal city whose build has a harbour, is cut back on that side to the build's own depth so the harbour water and pier stay open (`port_shape`; Goldenrod, Lilycove, Slateport, Rustboro and Castelia). Village cities and towns keep their atlas size. A city-build footprint moves up to 2 tiles to keep off a lake's water; any town footprint still over a lake is a report warning, and `validateRegions` prints it.
- **Town growth:** `TOWN_GROWTH` adds a few tiles on the side where the games put a town's big story building (Pallet, Cinnabar), so it stays on the town's flat ground. Veilstone needs none now: Galactic HQ stands on its city build's own plot. Tunnel routes become cave tunnels; other named caves become caverns at the atlas depth.
- **Water:** rivers get water levels that fall with the ground. Elevated water becomes lakes (at the atlas level at 960 blocks per unit; at smaller scales, round lakes of the original area a few blocks under their rim). `ELEVATION_FIXES` lowers the Great Marsh and Icirrus to sea level with shallow pools.
- **Legendary sites:** they map to the pack's structures, each placed once.
- **Ports** (`PORT_TOWNS` in the converter; see [`docs/research/ports-and-coastal-towns.md`](../research/ports-and-coastal-towns.md)): each port town's sea side gets open sea (a rounded harbour basin, plus at most a 3-tile inlet; where the atlas put a port town inland, `ATLAS_COAST_FIXES` corrects the coast to the games' layout first), a `ports` entry for its pier and lighthouse, and its ship as a landmark on the water beside the pier (only the S.S. Anne exists in the pack, at Vermilion); the other ferry ports get Cobble Regions' moored boat.
- **Ruins and landmarks** (`RUINS`, `CAVERN_STRUCTURES` in the converter; see [`docs/research/ruins-and-landmarks-proposal.md`](../research/ruins-and-landmarks-proposal.md)): non-legendary stand-ins from the pack for ruins, towers, caves and other sites. They may repeat and aren't banned. A cavern with a structure gets a roof of the structure's height + 4 and is deepened to keep that roof underground. A *cluster* places several structures on free land within a radius of a site (one per tile, spread apart). Mt. Chimney's summit is a round crater lake with Groudon's volcano in it. Big surface landmarks (`LANDMARK_PADS`) stand on levelled pads covering their whole template box. Both leagues at Indigo Plateau form one complex: side by side on one pad height, turned to face a shared plaza toward the route that arrives there; other landmarks inside it move out.

The next `./gradlew build` packs `regions/atlas` into the jar as the built-in map. To try a different conversion (e.g. `regions/atlas-test`) without rebuilding, copy its atlas files (`cobbleregions.json`, `*.txt`, `*.places.json`) into `config/cobbleregions/` **before creating the world**. The atlas switches on COBBLEVERSE's Johto, Hoenn and Sinnoh datapacks for new worlds (`enableDatapacks`).

