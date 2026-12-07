# Tools

Python 3 scripts. Render scripts need Pillow (and `worldmap/` needs numpy). Run them from the repo root.

| Script | What it does |
|---|---|
| `convert_atlas.py` | Converts `regions/source/region-plans.json` into `regions/atlas` (or `--scale test` into `regions/atlas-test`). Its modules are in `atlas/`; most map decisions are tables in `atlas/tables.py` (`BIOME_FIXES`, `VILLAGE_STYLE`, `PORT_TOWNS`, `RUINS`…). See [docs/guides/converter.md](../docs/guides/converter.md). |
| `render_cobbleregions_maps.py` | Draws a converted atlas folder (biomes, towns, roads, caves, lakes, landmarks) as PNGs, without Minecraft. |
| `render_biome_audit.py` | Biome crops of recognisable places, for the biome audits. |
| `package_cities.py` | Copies the prototype city builds and kit pieces into the mod and writes their placement metadata (`./gradlew packageCities`). See [docs/guides/structures.md](../docs/guides/structures.md). |
| `strip_pack_entities.py` | Replaces COBBLEVERSE merchants in our templates with placeholders, so no all-rights-reserved data ships. |
| `patch_ccs_npcs.py` | Offline fix-up of an already generated world's CCS NPCs, matching `gen/CcsNpcs` (server stopped). |
| `make_site_maps_pdf.py` | Collects a structure check's site maps into a PDF (output is not committed). |
| `make_test_maps_pdf.py` | Collects a preview world's terrain maps into a PDF (output is not committed). |
| `worldmap/` | Top-down and 2.5D renders of a generated world from its region files, for reviewing changes. See [docs/guides/testing.md](../docs/guides/testing.md#review-renders). |
