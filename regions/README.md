# Regions

| Folder | What it is |
|---|---|
| `source/region-plans.json` | The researched region atlas: biomes, elevation, towns, routes, caves and legendary sites per region, traced from the games' maps (sources are cited inside). The input to the converter; structure in [docs/guides/region-plans.md](../docs/guides/region-plans.md). |
| `atlas/` | The converted map at normal scale. `./gradlew build` packs it into the jar as the built-in map. Generated: edit the converter, not these files. |
| `atlas-test/` | The same map at test scale (half the wilderness), for quick test worlds. |

Regenerate both after changing `tools/convert_atlas.py`:

```sh
python tools/convert_atlas.py regions/source/region-plans.json regions/atlas
python tools/convert_atlas.py regions/source/region-plans.json regions/atlas-test --scale test
./gradlew validateRegions
./gradlew validateRegions -Pdir=regions/atlas-test
```

Each atlas folder holds `cobbleregions.json` plus, per landmass, a matrix (`<region>.txt`), an elevation map, a
features overlay and a places file, and `conversion-report.md`, which lists every decision the converter made. The
formats are in [docs/guides/map-format.md](../docs/guides/map-format.md).
