# Compatibility notes

How Cobble Regions works with Terralith, COBBLEVERSE and performance mods. The mod layers are listed in the [README](../../README.md#what-you-need).

## Terralith

Terralith is optional. When it is installed (mod or datapack), Cobble Regions switches it on for new worlds and loads it **after** every other datapack. That matters in COBBLEVERSE: its main datapack contains a trimmed copy of Terralith's terrain files, which would otherwise replace Terralith's.

- Without Terralith, each Terralith biome on the map uses the vanilla stand-in from `biomeFallbacks` in `cobbleregions.json` (written by the converter's `BIOME_FALLBACKS`), e.g. `terralith:volcanic_peaks` becomes `minecraft:stony_peaks`. The same goes for other modded biomes (Vanilla Backport's pale garden becomes a dark forest).
- Existing worlds keep their saved pack order.
- COBBLEVERSE's `config/biome_replacer.properties` still swaps 33 Terralith biomes for vanilla ones. Edit that file if you want them back.
- Set `"requireTerralith": false` to stop Cobble Regions from switching Terralith on and reordering it.

## COBBLEVERSE

- **Tested with:** COBBLEVERSE's terrain datapack, Terralith, C2ME 0.4.0-alpha.0.30 (including its density-function compiler) and Lithium. All produced the same map, and the hook verified itself on the live noise router. Not tested yet: the full COBBLEVERSE modpack in the client.
- **biome_replacer:** COBBLEVERSE swaps some Terralith biomes for vanilla ones. A legend biome that isn't in the world's final biome list uses its `biomeFallbacks` stand-in, or keeps the natural biome; one summary line is logged at startup.
- **Slow `/locate`:** `/locate` for a structure that barely exists, such as villages when your only land is one island with villages denied, walks a huge area of region files. Vanilla does the same. Cobble Regions skips structures early in open ocean where no sampled height has a valid biome, which helps but can't make an absent structure quick to find.
- **Ocean structures (tested):** vanilla monuments, warm and cold ocean ruins and shipwrecks, and Repurposed Structures' ocean mineshaft, temple, pyramid, outpost and village were all found with `/locate` in a COBBLEVERSE-terrain test world. Buried treasure and beached shipwrecks need beach biome, so they only appear on landmass coasts.
- **Region gyms:** COBBLEVERSE's Johto, Hoenn and Sinnoh datapacks (in `datapacks/extra/`) are off by default. The atlas's `enableDatapacks` switches them on for new worlds, so their gyms and sites can be placed. Worlds created before that keep their pack list.
- **Startup check:** if another mod replaces the overworld noise router so it no longer reads `minecraft:overworld/continents`, Cobble Regions logs an error at startup saying terrain won't follow the matrix.

