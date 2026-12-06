# K-11 step 1: towns and buildings, design

One page for the maintainer's OK before any code. Part of the [refactor plan](refactor-plan-2026-12-06.md).

## What happens now

1. While a village is being laid out, its whole town area is flattened.
2. Once the layout exists, the flattening shrinks to the buildings' boxes plus a margin (`recordTownMask`, saved per
   world).
3. Buildings that were placed on ground that has since moved are then moved, filled under, or cut around:
   `levelStrays`, `levelCcs`, `fillStreetPits`, `TownGround`, foundations, aprons and cuts.
4. Centers, Marts and gyms that the village lacks are added by separate code with its own height rule (`BASICS`,
   `insertBuildings`), and so are roadside Centers (`RouteCenters`).

The result is ground that disagrees with the buildings and depends on the order chunks generate in. In the current
world this shows as Pallet's straight cliff walls and the floating or sunken Centers.

**Cities already work the right way.** A city build's ground is fixed from its plan before anything is placed
(`fixedMask`), and Goldenrod comes out clean.

## The change: every town works like a city

1. **One town plate, fixed from the map before layout.**
   - **Shape:** the town's tiles with rounded corners, sized from the town's planned size (its building cap). It is
     not the full tile rectangle, so small villages don't sit on a huge lawn.
   - **Level:** the current town level.
   - **Edge:** blended into the terrain with the existing relief-based slope, so a town against a hill gets a slope,
     not a wall.
   - **Water:** the plate is kept dry the same way roads already are (`RoadAquiferMixin`).
   - It is the same plate before and after the village is laid out, so the narrowing step and `masks.json` go.
2. **Villages and CCS towns are laid out on that plate as COBBLEVERSE builds them.** Their streets and houses land on
   the final ground, so nothing needs moving afterwards. Two filters stay: pieces outside the plate are left out, and
   the building cap still applies. Both only drop pieces; they never move them.
3. **One `BuildingPlacer`** for every building we add ourselves: a missing Center or Mart, gyms, story buildings,
   roadside Centers and city Centers.
   - It puts the entrance floor (`StructureReference`) at street or plate level and faces the door to the nearest
     street (T-01).
   - It is a structure with vanilla's beard (`terrain_adaptation`), so Minecraft fills the edges.
   - Center templates are reused, not copied: Cobblemon's village Centers by biome tag, then `ccs:pokecenter`, then
     BCA's.
4. **Roadside Centers only where the ground is nearly flat** (playtest item 3). A spot is rejected if the pad needs
   more than a few blocks of cut or fill, and a route with no good spot gets no Center. Each rejection is logged.
5. **Shared pieces built here:**
   - `PieceKinds`: what a piece is (building, street, farm, Center, gym, terraced). It replaces ten name lists.
   - `Ground.footprint` and `GroundScan`.
   - A `#cobbleregions:natural_ground` block tag.

**Deleted:**
- `recordTownMask` narrowing, `masks.json` and the "shaped before layout" path in `Places.townWeight`;
- `levelStrays`, `levelCcs` and `fillStreetPits`;
- `TownGround` and `GravityProcessorMixin`;
- foundations, aprons and cuts (`buildFoundations`, `buildCuts`, `buildAprons`, `addInsertFoundation`);
- `BASICS` and `missingBasics`, replaced by the placer;
- `fillTown`'s copied houses;
- the Center height code in `RouteCenters` and `Cities`.

This is about 750 lines before the new placer is added. It closes H-01 and T-01.

## What you'll see in game

- **Towns sit on one level, rounded area.** The ground between buildings is flat lawn where today it dips and rises
  around each building. There are no straight cliff walls at the town edge.
- **Centers, Marts and gyms stand with their door at street level.** There are no dirt aprons or filled hollows round
  them.
- **Some small towns have fewer buildings** now that the copied filler houses are gone. Towns get their overhaul
  later anyway.
- **Some routes lose their mid-route Center** where no flat spot exists.
- **Cities don't change.**

## Checks

- Before and after: build, `validateRegions` and the snapshot.
- Renders of Pallet, Violet and Goldenrod from a small pre-generated area, before and after.
- An in-game list for you: every town, and each roadside Center kept or dropped.
