# Documentation

## Start here

- [../README.md](../README.md): what Cobble Regions is and how to install it.
- [../CONTRIBUTING.md](../CONTRIBUTING.md): setup, how work is organised, and the rules every change follows.
- [../AGENTS.md](../AGENTS.md): the short version for AI coding agents.
- [ARCHITECTURE.md](ARCHITECTURE.md): how a world gets generated, a map of every class, and "where do I look for…".

## Plans and problems

- [ROADMAP.md](ROADMAP.md): the phases to a finished release, each ending in a sign-off.
- [TASKS.md](TASKS.md): every known problem and planned piece of work, as bite-sized tasks with IDs, status,
  size, files and a suggested check. New problems go here once triaged.

## Guides

- [guides/testing.md](guides/testing.md): build, validate, preview, COBBLEVERSE test server, review renders.
- [guides/map-format.md](guides/map-format.md): the matrix, features and places files; how the map shapes terrain.
- [guides/config-reference.md](guides/config-reference.md): every key of `cobbleregions.json`.
- [guides/converter.md](guides/converter.md): turning the researched region atlas into `regions/atlas`.
- [guides/region-plans.md](guides/region-plans.md): the structure of the atlas source, `regions/source/region-plans.json`.
- [guides/structures.md](guides/structures.md): designing, checking and packaging our own city, kit and set-piece builds.
- [guides/compatibility.md](guides/compatibility.md): Terralith, COBBLEVERSE and performance mods.

## Research and design history

[research/](research/) holds the dated proposals, audits and reports behind the current design. They describe
the state when written (each has a status line at the top); the code and the guides above win where they disagree.

| Document | About |
|---|---|
| [biome-audit.md](research/biome-audit.md) | Do the regions' biomes look like the games? Before/after crops. |
| [biome-review-2026-11.md](research/biome-review-2026-11.md) | Biome and topography review; source of `BIOME_FIXES` and `ELEVATION_FIXES`. |
| [biome-smoothing.md](research/biome-smoothing.md) | Larger, less broken-up biomes (`SMOOTHING`). |
| [biome-climate-table.md](research/biome-climate-table.md) | Where each biome sits in Minecraft's climate (temperature, humidity, terrain) and how common it is. |
| [proposals/biomes-2026-12](proposals/biomes-2026-12/README.md) | The 2026-12-08 biome maps for Kanto–Johto, Hoenn and Sinnoh: proposals, the maintainer's answers, renders. |
| [lakes-rivers-oceans.md](research/lakes-rivers-oceans.md) | Lake, river and sea fixes from the test-scale playtest. |
| [scale.md](research/scale.md) | Normal and test scales: what changes size and what doesn't. |
| [ports-and-coastal-towns.md](research/ports-and-coastal-towns.md) | Port towns, piers, lighthouses and boats (`PORT_TOWNS`). |
| [poi-audit-2026-11.md](research/poi-audit-2026-11.md) | Points of interest per town and site: games vs. Cobble Regions. |
| [ruins-and-landmarks-proposal.md](research/ruins-and-landmarks-proposal.md) | Stand-ins for ruins, towers and caves (`RUINS`). |
| [city-styles-proposal.md](research/city-styles-proposal.md) | Making towns look like their game counterparts. |
| [city-layouts.md](research/city-layouts.md) | Big-city layouts and style guides (generated). |
| [city-style-check.md](research/city-style-check.md) | Automated style check of the city builds (generated). |
| [skyscrapers-proposal.md](research/skyscrapers-proposal.md) | High-rise pieces for the big cities. |
| [mockup-map-spec.md](research/mockup-map-spec.md) | File format for region mock-ups. |
| [region-maps-agent-prompt.md](research/region-maps-agent-prompt.md) | The prompt used to research the region maps. |

## Other

- [examples/example_island/](examples/example_island/): a small hand-written map.
