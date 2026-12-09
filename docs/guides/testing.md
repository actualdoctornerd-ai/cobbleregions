# Building and testing

How to build the mod, check the map without Minecraft, generate test worlds, and review the result. What the
commands and audits do internally is in [ARCHITECTURE.md](../ARCHITECTURE.md#7-commands-audits-and-checks).

## Build

Needs JDK 21. Gradle downloads everything else.

```sh
./gradlew build            # jar in build/libs/cobbleregions-<version>.jar
./gradlew validateRegions  # parse regions/atlas with the mod's own parsers; fails on a bad file
./gradlew validateRegions -Pdir=regions/atlas-test
```

Run `validateRegions` on both atlases after any converter or map change. It prints per-landmass counts (towns,
roads, cave routes, caverns, rivers, lakes, landmarks) and route diagnostics such as switchbacks; compare them with
the previous run. Extra outputs: `-Pjunctions=<dir>`, `-ProadMaps=<dir>`, `-Pstraightness=true`.

`./gradlew build` packs the current `regions/atlas` into the jar, so rebuild after converting.

## Before and after snapshot

For changes that must not change behaviour (refactors), run `python tools/snapshot.py` before and after the change.
It converts both atlases into `build/snapshots/` (never into `regions/atlas*`), renders their maps, runs
`validateRegions` with all extra outputs, and renders terrain previews of Pallet, Goldenrod, Route 110 and the
Oreburgh Gate on seed `20261127` (a headless server, vanilla + Fabric API only, previews from noise, no
pre-generation). The second run compares with the first and writes `build/snapshots/compare/report.txt` plus a diff
image per changed PNG. It takes about 8 minutes at low priority (5 of them the server); `--no-preview` skips the
server. `python tools/snapshot.py compare A B` compares any two snapshots. The server needs `build/snapshot-run/eula.txt`; it's copied from `run-preview/` if you have one.

## Quick check: headless preview (no modpack)

```sh
./gradlew runPreviewServer
./gradlew runPreviewServer -PcobbleregionsTestCommands="cobbleregions checkstructures"
```

Creates a fresh world in `run-preview/`, renders a preview map to `run-preview/world/cobbleregions/`, and exits.
This runs vanilla + Fabric API only (plus any jars you drop into `libs-test/`, and datapacks in
`run-preview/world/datapacks/`). It's the fastest check for terrain, map shape, roads and towns. Delete
`run-preview/world` before the next run if the map changed.

## Full check: a COBBLEVERSE test server

Most playtest problems involve COBBLEVERSE's buildings, so real verification happens on a dedicated server with the
COBBLEVERSE modpack. COBBLEVERSE is all rights reserved and isn't in this repo; set up the server yourself:

1. Install the COBBLEVERSE server pack (Minecraft 1.21.1, Fabric) into a folder of your own, for example
   `cobbleverse-test-server/`, outside this repo.
2. Copy `build/libs/cobbleregions-<version>.jar` into its `mods/`.
3. Start a **new world** with a pre-generation box and the structure check, then let it stop by itself:

```sh
java -Xms2G -Xmx6G "-Dcobbleregions.pregen=-1400,200,-500,1300" -Dcobbleregions.checkStructures=special \
     -jar fabric-server-launch.jar nogui --world test-$(date +%H%M) --port 25570
```

- `-Dcobbleregions.pregen=x0,z0,x1,z1` generates that box (several boxes separated by `;`), logs progress, saves,
  and stops.
- `-Dcobbleregions.checkStructures=special` generates every site with a gym or swapped-in buildings plus every
  landmark, and runs the grounding audit on each. `roads` audits the roads. `-Dcobbleregions.checkLandmass=kanto_johto`
  limits the check to one landmass.
- The report and a map per site are written to `<world>/cobbleregions/structure-check/`.

Rules for test worlds:
- **The world type.** Only worlds of the "Cobble Regions" type get the map: the server needs
  `level-type=cobbleregions\:cobble_regions` in `server.properties` (so does `run-preview/server.properties`;
  `tools/snapshot.py` writes it itself). A world made with `minecraft:normal` stays plain.
- **Always a new world name.** A world keeps the map it was created with, so an old world won't show your change.
- **Test on random seeds**, at least two, and on the fixed seed `20261127` when comparing before/after.
  The map has to work on any seed.
- Keep machine load sane: one or two servers at a time.

Useful places (block coordinates, normal scale): Pallet Town is about `-945, 580`. Region origins: Kanto+Johto
`-6400, -2320`, Hoenn `-6080, 2720`, Sinnoh `-9760, 8160`. A places-file cell `[row, col]` is at
`x = originX + col * 80`, `z = originZ + row * 80`.

## Review renders

For anything you can see from above (roads, towns, lakes, coasts), render the generated area and compare before
and after. The scripts in `tools/worldmap/` read a world's region files directly (Python 3 with numpy and Pillow):

```sh
python tools/worldmap/topmap.py <world folder> tiles/          # one .npz per region file: colour, height, depth
python tools/worldmap/compose.py tiles/ -1400 200 -500 1300 regions/atlas/kanto_johto.places.json -6400 -2320 80 kanto.png labels
python tools/worldmap/oblique.py tiles/ -945 580 300 pallet.png "Pallet Town"   # 2.5D view looking north
```

`/cobbleregions preview` in game, and `tools/render_cobbleregions_maps.py` on the converter output, give
map-level views without generating chunks.

Design changes (a new set piece, a reshaped mountain, a restyled town) need a render shown to the maintainer before
they go into a full regeneration.

## Playtests

The maintainer playtests at each roadmap gate in their own client. Issues are logged with the F3 coordinates and a
screenshot, then grouped by cause into [TASKS.md](../TASKS.md). If you playtest, do the same: coordinates, seed,
screenshot, and what you expected instead.

## Before you open a pull request

- `./gradlew build` and `validateRegions` (both atlases) pass.
- The report lists what the maintainer should check in game, with coordinates. Test worlds and the structure check
  run only when the task or the maintainer asks ([AGENTS.md principle 4](../../AGENTS.md#principles)).
- No new errors in the log (COBBLEVERSE's known `Tried to load invalid item` template noise is expected).
