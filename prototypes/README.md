# Prototypes

Where Cobble Regions' own builds are designed: Python generators that write structure templates (`.nbt`), with
renders and validators. Nothing here loads in game until it's packaged into `src/main/resources`.

- `city-layouts/`: game-accurate layout and style specs per big city.
- `skyscrapers/`: the building kit, the city and suburb builders, kit pieces, renders and `validate.py`.
- `setpieces/`: the cable car, Sunyshore walkway, hot spring, rocket gantry and Glitter Lighthouse.

How to change a build and package it: [docs/guides/structures.md](../docs/guides/structures.md). Some scripts read
a COBBLEVERSE server folder set in the `COBBLEVERSE_SERVER` environment variable (read only; nothing from it is
copied here).
