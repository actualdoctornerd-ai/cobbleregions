# Roadmap to a finished release

The whole plan on one page. Each line names its tasks in [TASKS.md](TASKS.md), where the details, files and checks
are. Playtests feed this plan: 2026-12-01, 2026-12-06 (items P1-P12), 2026-12-07 and
2026-12-08; their items are in TASKS.md.

**Where we are:** phase 1 of 4, getting the generator to build everything right. Routes and terrain come first;
towns only where something is clearly broken (maintainer, 2026-12-06).

## Working rules

- Fix causes, for every region and any seed, with an audit so the bug can't come back. No hand edits to generated
  files.
- Agents check offline (audits, renders); the maintainer checks in game.
- Anything visual or design-heavy is rendered and approved before a full regeneration.
- One agent per area of code at a time. At most 2 test servers.
- Games are ground truth; nothing floats or is buried; no COBBLEVERSE files shipped.

## 1. Before the next playtest

1. **Finish the refactor** (K-11, [plan](proposals/refactor-plan-2026-12-06.md)): done in code 2026-12-06; biome
   names to tags (audit T1 row 9) left for step 5.
2. **Route and terrain work:** done in code 2026-12-06: short tunnels for steep climbs (R-06), Spear Pillar's
   summit (P-01), Ilex Forest and Route 34 (P-08), no tiny out-of-climate biomes (P-09).
3. **Gate 1: one fresh world, and the maintainer playtests it.** Fixed in code, waiting for that look:
   - **Routes:** no gaps, jumps or rips; one surface per stretch; joins to town streets; road slabs; no forks or
     loops; Centers only on flat spots; blended mounds (R-01, R-02, R-03, R-07; P1-P3, P5).
   - **Bridges:** joined at both ends, only over real gaps, none floating; structures off roads (B-01, B-02, B-04;
     P10).
   - **Caves:** gentle mouths, no floating bits; solid floors; lanterns on the path; natural chambers; Victory Road at
     the League's level; Oreburgh Gate; cave spawn tables; Mt. Silver's entrance (C-01 to C-04, C-06, C-07; P4, P7,
     P11, P12).
   - **Sea and water:** sea routes reach land; no water breaking roads or gatehouses; vanilla-style rivers; the water
     column near Kyogre (S-01, S-02, S-04, W-01, L-04; P9).
   - **Mountains, lakes and coasts:** Coronet raised, Chimney's crater, Spear Pillar's path; lakes level, ringless,
     off towns and without bridges into them; the redrawn coasts and the Cycling Road sea (M-01, M-02, P-02, L-01 to
     L-05, K-10, G-09).
   - **Towns:** flat town ground with no oversized flattening or cut walls; buildings on their entrance floor;
     services facing the centre; Lavender all pale garden; Oak only in Pallet, Rocket only in Kanto (R-04, H-01,
     H-02, T-01, K-11 steps 1 and 6; P6).
   - **New in this round:** no leaves or plants over roads at chunk edges, no holes into cave roofs, grass (not
     stone) in cuts, lakes without clutter, Saffron's edge lane (K-11 steps 3 and 4, W-02); Spear Pillar, Ilex and
     Route 34, the cold north's biomes (P-01, P-08, P-09).
   - **New 2026-12-08:** the 12-08 playtest fixes (T-13, R-10, C-13 to C-18, L-07); Cobble Regions as a world type
     on the Create World screen (K-13); beach kinds following the coast's climate (L-08); the redrawn biome maps of
     Kanto–Johto, Hoenn and Sinnoh (G-07). Needs a new world.

   Repeat 1 until a playtest finds only small things.

## 2. Content and towns

- **Towns:** minimum buildings plus Center and Mart (T-04); Ecruteak and Eterna filled out (T-06, T-07); Sunyshore
  from matching city pieces (T-08); city gyms on a whole plot and story-building yards counted (T-02, T-03); city
  streets and car parks all connected (T-09); harbours open to the sea (T-10); city footprints that fit (T-12).
- **Landmarks:** the Sinnoh League sequence (P-03); Sprout Tower north of Violet (P-04); a working Mt. Chimney
  cable car (P-07).
- **From the 12-06 playtest:** Cinnabar's hot spring with sulfur (P-10); Mt. Silver's pillars and fuller spawns
  (P-11); a Lake of Rage biome with Gyarados at 40-55 (P-12); a way up Olivine Lighthouse (P-13).

## 3. Lock the geography

Per region, the maintainer reviews the map beside the games: caves, mountain heights and biomes (G-01 to G-07;
the biomes of Kanto–Johto, Hoenn and Sinnoh were redrawn and approved 2026-12-08, G-07).
Then the map is frozen; changes after that need the maintainer's OK (G-08).

## 4. Final check and release

Three-seed regeneration with every audit passing (Q-01); generation speed (Q-02); install layers from vanilla to
the full pack (Q-03); multiplayer and install (Q-04); the maintainer's final playthrough (Q-05); release prep,
after hearing back from LUMYVERSE (Q-06).

**Alongside:** unit tests (K-06), stale doc paths (K-01), archive the agent notes (K-07).

## Notes for later

Not part of the release unless the maintainer asks. Details in [TASKS.md](TASKS.md#deferred).

- **Unova:** under way (its maps are redrawn, G-13 in TASKS; its gyms, League and hand-built cities are next).
- **Unbuilt regions** stay ocean for now; plan them later.
- **Kanto and Johto Leagues side by side,** the route splitting at a sign. Not to be built yet.
- **Sea-route markers:** maybe rocks or shallower water.
- **Ridged, realistic mountains:** try on Mt. Silver first (M-03).
- **Hand-made towns and cities.**
- **Rusturf Ridge:** no for now. **Grand Underground:** not a priority.
- **"For now" limits:** skyscrapers at most 80 blocks; pillager outposts off on the map.
- **Detail work** goes to the community once routes and terrain are solid.
- **Separate project, Living Cobblemon:** Pokémon using moves outside battle, harmless habits (eating berries,
  training on trees) and dodgeable attacks on players.
