# Brief: biome map proposals, 2026-12-08

The maintainer asked for a proposed biome map for each of the first four regions (Kanto, Johto, Hoenn, Sinnoh).
These are **proposals for review**: nothing goes into the real map until the maintainer approves.

## The maintainer's rules (2026-12-08, verbatim)

> * Small biomes should be uncommon
> * The games themselves + additional maps made about them are ground truth. In particular, biomes that are very clear
>   in the game (the great marsh for example) should stay very obviously like that biome. This includes height as well -
>   the marsh is lowlands.
> * If possible all biomes should be represented. Different biomes make sense at different elevations/locations (eg -
>   cold in the north of Sinnoh). Make sure to look into where those biomes typically appear in minecraft for use as a
>   guide.
> * Some biomes from the games may need to be expanded, as they are simply underrepresented in the games compared to
>   how they are lore wise. For example, the desert in Hoenn is quite small in game, but should be a moderate size in
>   this world

## Earlier decisions that still stand (unless a rule above clearly overrides one; then say so)

- In this world the north of each region is cold and the south warm.
- Kanto's mountains have bare rock peaks, without snow caps. Mt. Silver's summit is frozen; Articuno is there.
- Mountains keep their current scale and height (the maintainer likes them). Other land sits lower and smoother.
- A mushroom-fields islet in Kanto's southern sea is fine.
- Every change in `docs/research/biome-review-2026-11.md` was approved on 2026-11-30. If you undo one, say which and why.
- Big cities use the `cobbleregions:city` biome and towns keep their own tile biome: don't fight those.
- Rough terrain among cliffs is fine; don't over-smooth.

## Inputs

- `docs/research/biome-climate-table.md`: where each biome sits in Minecraft (temperature, humidity, how far inland,
  terrain) and roughly how common it is in a normal world (Share %). Rows marked "replaced" can't be used
  (COBBLEVERSE's biome_replacer). Use it to decide which biomes belong at which elevation and climate, and which are
  "small" biomes (low share) that should cover little ground. The Minecraft Wiki and Terralith's wiki
  (https://github.com/Stardust-Labs-MC/Terralith/wiki) help with what each biome looks like.
- `regions/source/region-plans.json`: each map's `biomeFixes`, `elevationFixes`, `smoothingProtect`, its towns, routes,
  landmarks, `sources`, `regional_guide`, `surface_diversity`. Atlas units: x = column, y = row of the region map.
- `tools/atlas/tables.py` (comments before BIOME_FIXES and ELEVATION_FIXES: the entry formats and options),
  `tools/atlas/biomes.py` (smoothing, altitude rule `HIGH_BIOMES`), `tools/atlas/terrain.py` (elevation fixes).
- `docs/research/biome-audit.md`, `docs/research/biome-review-2026-11.md`, `docs/research/biome-smoothing.md`.
- The games and maps of them: Bulbapedia location pages and region maps, the games' own town maps, Serebii, and good
  fan maps. Cite what you used.

## Method

1. Work on a **private copy**: `cp regions/source/region-plans.json build/biome-proposals/<region>/plans.json`. Never
   edit `regions/source/region-plans.json`, `regions/atlas*/`, `tools/` or `src/`.
2. Change only your map(s)' `biomeFixes` and `elevationFixes` in the copy (add, edit or remove entries; each entry's
   `note` says why, with the game source). Elevation changes are for places the games make clearly low or high (the
   marsh); keep towns, routes and caves working.
3. Convert and render (both quick, Python only):
   `python tools/convert_atlas.py build/biome-proposals/<region>/plans.json build/biome-proposals/<region>/out`
   `python tools/render_biome_audit.py build/biome-proposals/<region>/plans.json build/biome-proposals/<region>/out build/biome-proposals/<region>/png --prefix proposed --full`
   The current map renders are in `C:\Users\theca\Pictures\Cobble Regions\views\biomes-2026-12-08\` (prefix `now`).
   Read the conversion report in `out/conversion-report.md`: no new warnings (G1 specks etc.).
4. Iterate until the proposal follows the rules. Count each biome's land share in your region (the matrix and the
   legend in `out/cobbleregions.json`), and list which available biomes your region does **not** use.
5. At the end run `./gradlew.bat validateRegions -Pdir=build/biome-proposals/<region>/out` once (it must pass).

Don't start Minecraft servers or test worlds. Don't commit. Don't edit anything outside
`build/biome-proposals/<region>/` and `docs/proposals/biomes-2026-12/<region>/`.

## Deliverables in `docs/proposals/biomes-2026-12/<region>/`

- `proposal.md`, written for the maintainer, plain and short:
  - a table of the region's places and what biome they get (game place, game look, proposed biome, elevation), with
    what changed and why, and the source;
  - which places were expanded beyond their game size, and why;
  - biome shares before and after, and the small biomes and where they are;
  - biomes this region doesn't use but could host (for the cross-region coverage check);
  - anything you were unsure about, as a question.
- `fixes.json`: `{"<map name>": {"biomeFixes": [...], "elevationFixes": [...]}}`, the full lists for your map(s), ready
  to replace the ones in region-plans.json.
- `proposed-full-<landmass>.png` and the relevant crops copied from your `png/` folder.
