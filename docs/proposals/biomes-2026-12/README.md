# Biome map proposals, 2026-12-08 (applied 2026-12-08)

One proposal per region, made to the maintainer's rules of 2026-12-08 ([BRIEF.md](BRIEF.md)). Each folder has
`proposal.md` (places, changes, shares, open questions), `fixes.json` (the full `biomeFixes` / `elevationFixes` lists
now in `regions/source/region-plans.json`) and renders. The open questions in each proposal still stand. Unova is unchanged.

| Region | Proposal | Headline |
|---|---|---|
| Kanto–Johto | [kanto_johto/proposal.md](kanto_johto/proposal.md) | forested-highlands blanket 23% → 8% (hills only); Johto's north is taiga, the Ice Path ridge snowy; Kanto's routes plains and forest; bigger Safari Zone savanna; lavender valley on Route 8 |
| Hoenn | [hoenn/proposal.md](hoenn/proposal.md) | Route 111 desert area 22 → 66 tiles (desert, canyon rims, lush edge); warm everywhere; amethyst rainforest at the Weather Institute; Route 118 mangrove mouth lowered to sea level |
| Sinnoh | [sinnoh/proposal.md](sinnoh/proposal.md) | Great Marsh swamp only at levels 0–2; small biomes off large areas; Veilstone rocky shield; Sunyshore beach; snowy beach at Snowpoint; Route 228 desert doubled |

## Checks

- `validateRegions` passes on each proposal; no new conversion warnings.
- **Coverage:** all 89 usable land biomes (from [biome-climate-table.md](../../research/biome-climate-table.md), less the
  ones COBBLEVERSE replaces and the skylands) appear somewhere in the world with the three proposals plus Unova. Each
  small biome is one patch of at least 16 tiles, apart from a few deliberate small spots listed in each proposal.
- **Shores** are no longer map work: the coast's climate picks sand, gravel or snowy beach at run time (TASKS L-08).

## Shared finding (converter)

Smoothing undoes or spills biome fixes: it regrows any biome with 8–15 tiles to 16 at the nearest free tiles, and folds
small fixes into their neighbours. The proposals work round it by applying many fixes after smoothing (`late`). The
cause-level fix is for smoothing to respect a fix's own area. That is TASKS K-14.

## The maintainer's answers (2026-12-08)

- Ice Path: snow along the whole ridge (kept). Kanto's north band: keep taiga.
- Hoenn: more plain sand in the Route 111 desert; Routes 101–103 and 110 plains; Mirage Island shrunk to a small islet.
- Sinnoh: Route 212 south back to wooded slope (marsh only at the Great Marsh and south of Pastoria); a raised rock rim
  round Veilstone's north and west; Route 228 plain desert (red oasis placed elsewhere).
- Lush desert in two places: Hoenn's Route 111 desert where it meets Route 119's jungle, and Unova's desert strip by
  Nimbasa at the Desert Resort's edge (Unova's only change; normal scale only). To keep Route 119 plain jungle (24
  tiles), the amethyst rainforest moved to the Weather Institute's north side and Fortree's hillside, and rocky jungle
  to Route 116's hills.
- Bamboo: a 16-tile grove inside the Route 119 jungle (jungle on its west and south; the coast and Lilycove on its east).
- All applied 2026-12-08; all 89 usable land biomes are on the map.
