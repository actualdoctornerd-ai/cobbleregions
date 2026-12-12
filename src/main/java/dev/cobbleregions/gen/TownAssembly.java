package dev.cobbleregions.gen;

import dev.cobbleregions.world.Town;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.StructureReference;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import dev.cobbleregions.mixin.StructurePlacementAccessor;

/**
 * Places what the maps ask for at the chunk in the centre of a cell, town or landmark: matrix
 * CODE&STRUCT cells, towns (a village plus its gym and special buildings) and landmarks.
 *
 * <p>Every request is a fallback list: the first option that exists in this world wins. An option
 * "set:<structure_set>" lets the pack pick from that set the way it normally would for this biome
 * (set:minecraft:villages gives COBBLEVERSE villages in COBBLEVERSE, vanilla ones in vanilla).
 *
 * <p>A town's gym is generated as its own structure, then moved onto the village's largest building,
 * which is removed together with any other village buildings the gym would overlap. Streets stay.
 *
 * <p>Called from ChunkGeneratorMixin's createStructures hooks.
 */
public final class TownAssembly {
    private TownAssembly() {}

    /**
     * Roadside bias: chunks 6-48 blocks from a route get one extra roll per small surface structure set,
     * worth 25% of that set's normal density, so wayside structures turn up a little more often along routes
     * (never on them - StructureMixin drops any that touch the road). Elsewhere nothing changes. Only sets that
     * spread structures fairly densely (spacing up to 48 chunks) and only layouts up to 48 blocks across count.
     */
    public static void roadside(ChunkGenerator self, RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structureManager,
                                ChunkAccess chunk, StructureTemplateManager templates) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !CobbleRegionsState.isOverworld(self)) return;
        var cp = chunk.getPos();
        int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
        var places = s.placesAt(x, z);
        if (places == null) return;
        double d = places.roadDistance(x, z, 64);
        if (d < 6 || d > 48 || !chunk.getAllStarts().isEmpty()) return;
        if (s.column(x, z).town() != null) return;
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement rsp)) continue;
            if (rsp.spacing() > 48 || set.value().structures().isEmpty()) continue;
            float freq = ((StructurePlacementAccessor) rsp).cobbleregions$frequency();
            double p = 0.25 * freq / ((double) rsp.spacing() * rsp.spacing());
            long key = set.unwrapKey().map(k -> (long) k.location().hashCode()).orElse(0L);
            RandomSource rnd = RandomSource.create(state.getLevelSeed() ^ cp.toLong() * 0x9E3779B97F4A7C15L ^ key * 0xC2B2AE3D27D4EB4FL);
            if (rnd.nextDouble() >= p) continue;
            int total = 0;
            for (var e : set.value().structures()) total += e.weight();
            int pick = rnd.nextInt(Math.max(1, total));
            Holder<Structure> chosen = null;
            for (var e : set.value().structures()) { pick -= e.weight(); if (pick < 0) { chosen = e.structure(); break; } }
            if (chosen == null) continue;
            Structure structure = chosen.value();
            if (structure.step() != net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES) continue;
            if (dev.cobbleregions.gen.UndergroundPois.isUnderground(structure, self, chunk)) continue; // gets the underground roll below
            ResourceLocation id = structures.getKey(structure);
            if (id == null || !s.randomAllowed(chosen, id) || s.placesOnMap(id) || chosen.is(net.minecraft.tags.StructureTags.VILLAGE)) continue;
            if (chunk.getStartForStructure(structure) != null) continue;
            StructureStart start = structure.generate(access, self, self.getBiomeSource(), state.randomState(), templates, rnd.nextLong(),
                    cp, 0, chunk, structure.biomes()::contains);
            if (!start.isValid()) continue;
            BoundingBox b = start.getBoundingBox();
            if (b.getXSpan() > 48 || b.getZSpan() > 48) continue;
            structureManager.setStartForStructure(SectionPos.bottomOf(chunk), structure, start, chunk);
            CobbleRegions.LOG.debug("[Cobble Regions] Roadside {} at chunk {}", id, cp);
            break;
        }
    }

    /** A floating town's Center: the same one with the raft's planks for its lawn (worldgen/processor_list/raft.json, T-34). */
    private static final java.util.Map<String, String> RAFT_CENTER = java.util.Map.of("cobbleregions:pokecenter", "cobbleregions:pokecenter_raft");

    /** Forced structures of this chunk: map cells, towns (village, gym, inserted buildings) and landmarks. */
    public static void forced(ChunkGenerator self, RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structureManager,
                                ChunkAccess chunk, StructureTemplateManager templates) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || !CobbleRegionsState.isOverworld(self)) return;
        var requests = s.forcedAt(chunk.getPos());
        if (requests.isEmpty()) return;
        RandomSource random = RandomSource.create(state.getLevelSeed() ^ chunk.getPos().toLong() * 0x9E3779B97F4A7C15L);
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        for (CobbleRegionsState.Request rq : requests) {
            Structure structure = resolve(rq.options(), access, self, state, chunk, random);
            Object[] floating = s.town(rq.label());
            if (floating != null && ((Town) floating[0]).onWater && RAFT_CENTER.get(keyOf(structures, structure)) instanceof String raft
                    && dev.cobbleregions.world.Availability.structure(structures, ResourceLocation.parse(raft))) structure = structures.get(ResourceLocation.parse(raft));
            if (structure == null || chunk.getStartForStructure(structure) != null) continue;
            CobbleRegionsState.FORCING.set(true);
            long t0 = System.nanoTime();
            try {
                var turn = s.placementOf(rq);
                // a route's Center (a city's Center plot keeps its own structure)
                boolean center = s.centerOf(rq) != null;
                StructureStart start = center ? centerStart(rq, structure, s, self, state, chunk, templates)
                        : turn != null && turn.rotation() >= 0 ? generateTurned(rq, structure, access, self, state, templates, chunk, turn.rotation())
                        : rq.require().isEmpty() ? generate(structure, access, self, state, templates, chunk)
                        : generateWith(rq, structure, access, self, state, templates, chunk);
                // Its own placement checks failed: try the later options of the fallback list (e.g. the BCA village).
                for (int i = rq.options().indexOf(keyOf(structures, structure)) + 1; !start.isValid() && i > 0 && i < rq.options().size(); i++) {
                    CobbleRegions.LOG.warn("[Cobble Regions] {}: {} could not be placed at chunk {}; trying {}", rq.label(), structures.getKey(structure), chunk.getPos(), rq.options().get(i));
                    Structure next = resolve(rq.options().subList(i, i + 1), access, self, state, chunk, random);
                    if (next == null || chunk.getStartForStructure(next) != null) continue;
                    structure = next;
                    start = rq.require().isEmpty() ? generate(structure, access, self, state, templates, chunk)
                            : generateWith(rq, structure, access, self, state, templates, chunk);
                }
                if (!start.isValid()) {
                    CobbleRegions.LOG.warn("[Cobble Regions] {}: {} could not be placed at chunk {} (its own placement checks failed)", rq.label(), structures.getKey(structure), chunk.getPos());
                    continue;
                }
                if (rq.floorY() != null) { // e.g. a legendary site on a cavern floor
                    List<StructurePiece> ps = new ArrayList<>(start.getPieces());
                    // The pieces' own bottom: the start's box is grown by 12 for terrain adaptation (beard), which left
                    // beard structures 12 blocks over the cavern floor (Cerulean Cave, Seafoam icebergs, Dragon's Den).
                    int dy = rq.floorY().getAsInt() - ps.stream().mapToInt(p -> p.getBoundingBox().minY()).min().orElse(start.getBoundingBox().minY());
                    int[] mid = s.roundCaveMiddle(rq.label());
                    int dx = 0, dz = 0;
                    if (mid != null) {   // on a round cave's middle island: its largest piece over the island's middle (C-28)
                        var big = ps.stream().map(StructurePiece::getBoundingBox).max(java.util.Comparator.comparingInt(b -> b.getXSpan() * b.getZSpan())).orElseThrow();
                        dx = mid[0] - (big.minX() + big.maxX()) / 2;
                        dz = mid[1] - (big.minZ() + big.maxZ()) / 2;
                    }
                    for (StructurePiece p : ps) p.move(dx, dy, dz);
                    // A piece that would stand on or over the seabed (its bottom at or above the sea floor, under the sea) is
                    // the structure's surface shaft: in open sea its water stood as a free column 20 blocks over the waves
                    // (Seafloor Cavern's shipwreck cove, S-04). Everything on a cavern floor belongs under the ground.
                    int seaTop = self.getSeaLevel() - 1;
                    List<StructurePiece> kept = new ArrayList<>(ps);
                    kept.removeIf(p -> {
                        var b = p.getBoundingBox();
                        int g = self.getBaseHeight((b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2,
                                net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, chunk, state.randomState());
                        return g <= seaTop && b.minY() >= g && b.maxY() > seaTop;
                    });
                    if (!kept.isEmpty() && kept.size() < ps.size()) {
                        CobbleRegions.LOG.info("[Cobble Regions] {}: left out {} piece(s) rising from the seabed above the sea", rq.label(), ps.size() - kept.size());
                        ps = kept;
                    }
                    start = new StructureStart(structure, chunk.getPos(), start.getReferences(), new PiecesContainer(ps));
                }
                var placement = s.placementOf(rq); // landmark anchor (ground / seabed / buried), dropped pieces, centring
                if (placement != null) start = dev.cobbleregions.world.Anchoring.apply(rq.label(), start, structure, placement, self, state.randomState(), chunk, templates);
                if (placement != null && rq.floorY() == null && s.town(rq.label()) == null) start = offRoads(rq, start, placement, s);
                if ("cobbleregions:pokecenter".equals(keyOf(structures, structure))) { // a city's Center, on its plot: its waystone is the city's
                    Town city = s.cityOf(rq);
                    if (city != null) dev.cobbleregions.gen.Waystones.recordCenter(s, city.name, city, start, List.of(), templates);
                }
                CobbleRegionsState.CenterRequest cr = center ? s.centerOf(rq) : null;
                if (cr != null) { // a route's Center: vanilla's beard to its entrance floor, no trees on it, its waystone at the door
                    BoundingBox cb = BoundingBox.encapsulatingBoxes(start.getPieces().stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
                    s.addBeard(start, StructureReference.floor(start.getPieces(), templates).y() + 1);
                    s.addTreeFree(cb.minX(), cb.minZ(), cb.maxX(), cb.maxZ());
                    dev.cobbleregions.gen.Waystones.recordRouteCenter(s, cr.waystoneKey(), start, templates, cr.roadX(), cr.roadZ());
                }
                // A town's village: keep it inside the town's tiles, then add a Pokemon Center / mart if the
                // village style has none (e.g. vanilla-style or floating villages).
                Object[] tw = s.town(rq.label());
                Town town = tw != null && ((Town) tw[0]).village == rq.options() ? (Town) tw[0] : null;
                Places townPlaces = town != null ? (Places) tw[1] : null;
                List<List<String>> inserts = new ArrayList<>(rq.inserts());
                if (town != null) {
                    start = clipToTown(start, rq, town, townPlaces, s, PortDecorator.reserved(town, self, chunk, state.randomState()));
                    if (town.onWater) start = onRaft(start, town, s, templates, self, state, chunk);
                    if (town.noMart) start = withoutMart(start, rq);
                    else start = storeForMart(start, rq);
                    inserts.addAll(missingBasics(start, rq, town));
                }
                int inserted = 0;
                List<StructureStart> insertedStarts = new ArrayList<>();
                if (!inserts.isEmpty() || town != null) {
                    int before = countStarts(chunk);
                    start = insertBuildings(start, rq, inserts, town, townPlaces, access, self, state, structureManager, templates, chunk, random, insertedStarts);
                    inserted = countStarts(chunk) - before;
                }
                if (town != null) start = withoutWrongCenter(start, rq, town, insertedStarts);
                if (rq.maxBuildings() > 0) start = trimVillage(start, rq, inserted);
                if (town != null) start = limitFarms(start, rq);
                if (town != null) checkBasics(start, rq, town, insertedStarts);
                structureManager.setStartForStructure(SectionPos.bottomOf(chunk), structure, start, chunk);
                if (town != null) dev.cobbleregions.gen.Waystones.recordCenter(s, rq.label(), town, start, insertedStarts, templates); // the town waystone, at its Pokemon Center
                if (town != null && !town.onWater) s.recordTownLayout(town, start, insertedStarts); // what it built (trees, piers keep clear)
                if (town != null || rq.options().stream().anyMatch(o -> o.contains("village")) || !rq.inserts().isEmpty()) s.recordStreets(rq.label(), start, templates);
                if (town != null) TreeHouses.laidOut(s, townPlaces, town);
                CobbleRegions.LOG.info("[Cobble Regions] {}: placed {} at chunk {} ({} ms)", rq.label(), structures.getKey(structure), chunk.getPos(), (System.nanoTime() - t0) / 1_000_000);
            } finally {
                CobbleRegionsState.FORCING.set(false);
            }
        }
    }

    /**
     * Re-roll the layout (different seeds) until the village contains every required piece, e.g. a Pokemon
     * Center and a mart. Keeps the attempt that satisfies the most requirements if none satisfies all.
     */
    private static StructureStart generateWith(CobbleRegionsState.Request rq, Structure structure, RegistryAccess access, ChunkGenerator gen,
                                               ChunkGeneratorStructureState state, StructureTemplateManager templates, ChunkAccess chunk) {
        // MIN_TOWN_BUILDINGS, when set, also asks for that many buildings inside the town (Center, mart and gym included).
        CobbleRegionsState ts = CobbleRegionsState.get();
        Object[] tw = ts == null ? null : ts.town(rq.label());
        Town town = tw != null ? (Town) tw[0] : null;
        Places townPlaces = tw != null ? (Places) tw[1] : null;
        // Only re-roll for pieces an installed mod or datapack can provide (vanilla villages: none; Cobblemon alone: no marts).
        List<String> require = dev.cobbleregions.world.Availability.satisfiable(rq.require());
        StructureStart best = null;
        int bestScore = -1, bestCount = -1, tries = 0;
        int stale = 0;
        for (int attempt = 0; attempt < MAX_LAYOUTS && stale < STALE_LAYOUTS; attempt++, stale++) {
            long seed = state.getLevelSeed() + attempt * 0x9E3779B97F4A7C15L;
            StructureStart st = forcedGenerate(structure, access, gen, state, templates, seed, chunk);
            tries++;
            if (!st.isValid()) continue;
            StringBuilder names = new StringBuilder();
            for (StructurePiece p : st.getPieces()) if (p instanceof PoolElementStructurePiece pe) names.append(dev.cobbleregions.world.PieceNames.of(pe.getElement())).append(' ');
            int score = 0;
            for (String req : require) {
                for (String alt : req.toLowerCase(Locale.ROOT).split("\\|")) if (names.indexOf(alt) >= 0) { score++; break; }
            }
            int count = town == null ? MIN_TOWN_BUILDINGS : Math.min(MIN_TOWN_BUILDINGS, townBuildings(st, town, townPlaces));
            if (score > bestScore || (score == bestScore && count > bestCount)) { best = st; bestScore = score; bestCount = count; stale = -1; }
            if (score == require.size() && count >= MIN_TOWN_BUILDINGS) break;
            if (attempt >= 3 && bestScore == 0 && bestCount >= MIN_TOWN_BUILDINGS) break; // this style has none of them; CobbleRegions adds them
        }
        if (best == null) return StructureStart.INVALID_START;
        if (bestScore < require.size())
            CobbleRegions.LOG.warn("[Cobble Regions] {}: no layout in {} tries had all of {}; using the closest ({} of {})", rq.label(), tries, require, bestScore, require.size());
        else if (tries > 1)
            CobbleRegions.LOG.info("[Cobble Regions] {}: layout re-rolled {} time(s) to include {}", rq.label(), tries - 1, require);
        if (town != null) {
            int n = townBuildings(best, town, townPlaces);
            if (n < MIN_TOWN_BUILDINGS) CobbleRegions.LOG.warn("[Cobble Regions] {}: best layout in {} tries has only {} buildings in the town (want {})", rq.label(), tries, n, MIN_TOWN_BUILDINGS);
            else CobbleRegions.LOG.info("[Cobble Regions] {}: village has {} buildings in the town", rq.label(), n);
        }
        return best;
    }

    /**
     * T-16: layouts tried for a town, and how many in a row without a better one before it makes do. A layout takes a second
     * or two, and a village style that can't have one of the buildings asked for was laid out 48 times for it (Lavaridge 89
     * seconds, Oreburgh 56: the freezes on the way into a town); what is missing is added beside the village anyway.
     */
    private static final int MAX_LAYOUTS = 10, STALE_LAYOUTS = 4;

    /** Minimum buildings a town's village should have (-Dcobbleregions.minTownBuildings; none by default). */
    private static final int MIN_TOWN_BUILDINGS = Integer.getInteger("cobbleregions.minTownBuildings", 0);


    /**
     * Buildings of a village (not streets, decorations, NPC spots, farms or its plaza) that stand inside the town. A BCA
     * village's centre piece (academy, lodge, department store) is a building and counts.
     */
    private static int townBuildings(StructureStart village, Town town, Places places) {
        int n = 0;
        for (StructurePiece p : village.getPieces()) {
            if (!dev.cobbleregions.world.PieceKinds.isHouse(p)) continue; // not streets, decorations, NPC spots, plazas or farms
            BoundingBox b = p.getBoundingBox();
            if (places.boxOutsideTown(town, b.minX(), b.minZ(), b.maxX(), b.maxZ()) <= TOWN_EDGE_MARGIN) n++;
        }
        return n;
    }

    /**
     * Re-roll the layout until its first piece has the wanted turn (a city's gym, turned with the city so its front faces
     * the street). Keeps the first valid layout if no seed gives that turn.
     */
    private static StructureStart generateTurned(CobbleRegionsState.Request rq, Structure structure, RegistryAccess access, ChunkGenerator gen,
                                                 ChunkGeneratorStructureState state, StructureTemplateManager templates, ChunkAccess chunk, int rotation) {
        StructureStart first = null;
        for (int attempt = 0; attempt < 32; attempt++) {
            long seed = state.getLevelSeed() + attempt * 0x9E3779B97F4A7C15L;
            StructureStart st = forcedGenerate(structure, access, gen, state, templates, seed, chunk);
            if (!st.isValid()) continue;
            if (first == null) first = st;
            StructurePiece p0 = st.getPieces().get(0);
            if (p0 instanceof PoolElementStructurePiece pe && pe.getRotation().ordinal() == rotation) {
                if (attempt > 0) CobbleRegions.LOG.info("[Cobble Regions] {}: layout re-rolled {} time(s) for its turn ({})", rq.label(), attempt, pe.getRotation());
                return st;
            }
            if (!(p0 instanceof PoolElementStructurePiece)) return st; // not a jigsaw piece: its turn can't be chosen
        }
        if (first != null) CobbleRegions.LOG.warn("[Cobble Regions] {}: no layout had turn {}; using another", rq.label(), net.minecraft.world.level.block.Rotation.values()[rotation]);
        return first == null ? StructureStart.INVALID_START : first;
    }

    /**
     * Structure.generate without other mods' filters on its result. CobbleRegions sets a forced structure's height itself
     * (cavern floor, pad, anchor), but Cobblemon rejects starts whose pieces carry its height_range processor outside
     * sea level + its range (e.g. thermal_crevices or ancient_dais_ruins on a mountain or a deep cavern floor), so those
     * never placed. Same steps as vanilla's generate: generation point (any biome), pieces, start.
     */
    private static StructureStart forcedGenerate(Structure structure, RegistryAccess access, ChunkGenerator gen, ChunkGeneratorStructureState state,
                                                 StructureTemplateManager templates, long seed, ChunkAccess chunk) {
        Structure.GenerationContext ctx = new Structure.GenerationContext(access, gen, gen.getBiomeSource(), state.randomState(), templates, seed, chunk.getPos(), chunk, b -> true);
        var stub = structure.findValidGenerationPoint(ctx);
        if (stub.isEmpty()) return StructureStart.INVALID_START;
        StructureStart start = new StructureStart(structure, chunk.getPos(), 0, stub.get().getPiecesBuilder().build());
        return start.isValid() ? start : StructureStart.INVALID_START;
    }

    private static StructureStart generate(Structure structure, RegistryAccess access, ChunkGenerator gen, ChunkGeneratorStructureState state,
                                           StructureTemplateManager templates, ChunkAccess chunk) {
        return forcedGenerate(structure, access, gen, state, templates, state.getLevelSeed(), chunk);
    }



    /** How far (blocks) a town's village pieces may reach past its plate: only onto its flat rim, never the blend. */
    private static final double TOWN_EDGE_MARGIN = dev.cobbleregions.world.Places.MASK_MARGIN;

    /**
     * Keep a town's village on its plate: pieces reaching more than TOWN_EDGE_MARGIN past it are removed
     * (with the small pieces inside them, e.g. their NPCs), and so are buildings that would stand on a route.
     */
    private static StructureStart clipToTown(StructureStart village, CobbleRegionsState.Request rq, Town town, Places places, CobbleRegionsState s, List<int[]> pier) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        StructurePiece centre = pieces.get(0);
        List<StructurePiece> victims = new ArrayList<>();
        for (StructurePiece p : pieces) {
            if (p == centre) continue;
            BoundingBox b = p.getBoundingBox();
            if ((places.boxOutsideTown(town, b.minX(), b.minZ(), b.maxX(), b.maxZ()) > TOWN_EDGE_MARGIN)
                    || (dev.cobbleregions.world.PieceKinds.isBuilding(p) && (s.touchesRoad(b.minX(), b.minZ(), b.maxX(), b.maxZ()) || meets(pier, b)))) victims.add(p);
        }
        if (victims.isEmpty()) return village;
        int before = pieces.size();
        removeWithContents(pieces, victims, centre);
        CobbleRegions.LOG.info("[Cobble Regions] {}: {} village pieces cut at the town edge", rq.label(), before - pieces.size());
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    /** Whether a box meets any of these {minX, minZ, maxX, maxZ} areas (PortDecorator.reserved: a town's pier). */
    private static boolean meets(List<int[]> areas, BoundingBox b) {
        for (int[] a : areas) if (b.intersects(a[0], a[1], a[2], a[3])) return true;
        return false;
    }

    /** A floating town's own building (Pacifidlog's Center until the village is built): the floor round its door level with the sea, on and in the middle raft (gen/WaterDecks). */
    private static StructureStart onRaft(StructureStart village, Town town, CobbleRegionsState s, StructureTemplateManager templates,
                                          ChunkGenerator gen, ChunkGeneratorStructureState state, ChunkAccess chunk) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        BoundingBox b = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElse(village.getBoundingBox());
        int floor = gen.getBaseHeight((b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2, Heightmap.Types.WORLD_SURFACE_WG, chunk, state.randomState()) - 1;   // the sea's top block, the raft's planks
        int dy = floor - StructureReference.floor(pieces, templates).y();
        int dx = (int) town.cx - (b.minX() + b.maxX()) / 2, dz = (int) town.cz - (b.minZ() + b.maxZ()) / 2;   // the middle raft
        for (StructurePiece p : pieces) p.move(dx, dy, dz);
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    /** A town the games give no Poke Mart (Town.noMart): the one its village rolled is left out. */
    private static StructureStart withoutMart(StructureStart village, CobbleRegionsState.Request rq) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        StructurePiece centre = pieces.get(0);
        List<StructurePiece> marts = new ArrayList<>(pieces.stream().filter(p -> p != centre && dev.cobbleregions.world.PieceKinds.isMart(p)).toList());
        if (marts.isEmpty()) return village;
        removeWithContents(pieces, marts, centre);
        CobbleRegions.LOG.info("[Cobble Regions] {}: left out {} Poke Mart(s) its village rolled", rq.label(), marts.size());
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    /** A village with a department store (COBBLEVERSE's large village) has it in place of a Poke Mart: one it rolled too is left out. */
    private static StructureStart storeForMart(StructureStart village, CobbleRegionsState.Request rq) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        if (pieces.stream().noneMatch(dev.cobbleregions.world.PieceKinds::isStore)) return village;
        StructurePiece centre = pieces.get(0);
        List<StructurePiece> marts = new ArrayList<>(pieces.stream().filter(p -> p != centre && dev.cobbleregions.world.PieceKinds.isMart(p)
                && !dev.cobbleregions.world.PieceKinds.isStore(p)).toList());
        if (marts.isEmpty()) return village;
        removeWithContents(pieces, marts, centre);
        CobbleRegions.LOG.info("[Cobble Regions] {}: left out {} Poke Mart(s); its department store stands in for one", rq.label(), marts.size());
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    /** T-04: what the finished town really has, against what the games give it; a Center or Mart missing or doubled is logged. */
    private static void checkBasics(StructureStart village, CobbleRegionsState.Request rq, Town town, List<StructureStart> inserted) {
        List<StructurePiece> all = new ArrayList<>(village.getPieces());
        for (StructureStart st : inserted) all.addAll(st.getPieces());
        long centers = all.stream().filter(p -> dev.cobbleregions.world.PieceKinds.isCenter(dev.cobbleregions.world.PieceNames.of(p))).count();
        long marts = all.stream().filter(dev.cobbleregions.world.PieceKinds::isMart).count();
        List<String> can = dev.cobbleregions.world.Availability.satisfiable(rq.require());
        boolean wantsCenter = can.stream().anyMatch(dev.cobbleregions.world.PieceKinds::isCenter);
        boolean wantsMart = !town.noMart && can.stream().anyMatch(q -> q.contains("pokemart"));
        if (wantsCenter && centers != 1 || wantsMart && marts == 0 || town.noMart && marts > 0)
            CobbleRegions.LOG.warn("[Cobble Regions] {}: has {} Pokemon Center(s) and {} Mart(s); should have one Center and {} (T-04)", rq.label(), centers, marts,
                    town.noMart ? "no Mart" : "a Mart");
    }

    /** The Pokemon Centers a village rolled that aren't the kind its town has (Town.noCenter): insertBuildings puts the right one there. */
    private static List<StructurePiece> wrongCenters(List<StructurePiece> pieces, Town town) {
        if (town == null || town.onWater) return List.of();
        return pieces.stream().filter(p -> p != pieces.get(0) && dev.cobbleregions.world.PieceKinds.isBuilding(p)
                && dev.cobbleregions.world.PieceKinds.isCenter(dev.cobbleregions.world.PieceNames.of(p))
                && dev.cobbleregions.world.PieceKinds.isRedCenter(dev.cobbleregions.world.PieceNames.of(p)) == town.noCenter).toList();
    }

    /** Takes out the Centers of the wrong kind, and everything inside them, once the town has its right one. */
    private static StructureStart withoutWrongCenter(StructureStart village, CobbleRegionsState.Request rq, Town town, List<StructureStart> inserted) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        List<StructurePiece> wrong = wrongCenters(pieces, town);
        if (wrong.isEmpty()) return village;
        java.util.stream.Stream<StructurePiece> all = java.util.stream.Stream.concat(pieces.stream(), inserted.stream().flatMap(st -> st.getPieces().stream()));
        if (all.noneMatch(p -> !wrong.contains(p) && dev.cobbleregions.world.PieceKinds.isCenter(dev.cobbleregions.world.PieceNames.of(p)))) return village; // the right one isn't installed
        StructurePiece centre = pieces.get(0);
        List<StructurePiece> victims = new ArrayList<>(wrong);
        for (StructurePiece p : pieces) { // its rooms and furniture pieces
            BoundingBox b = p.getBoundingBox();
            if (!wrong.contains(p) && wrong.stream().anyMatch(w -> w.getBoundingBox().minX() <= b.minX() && w.getBoundingBox().maxX() >= b.maxX()
                    && w.getBoundingBox().minZ() <= b.minZ() && w.getBoundingBox().maxZ() >= b.maxZ())) victims.add(p);
        }
        removeWithContents(pieces, victims, centre);
        CobbleRegions.LOG.info("[Cobble Regions] {}: left out {} Pokemon Center(s) of the other kind its village rolled", rq.label(), wrong.size());
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    /**
     * B-04: a map landmark (ruins, an observatory, a berry patch...) never stands on a road or a bridge. A route ends at
     * a landmark pad's rim (Places.snapToLandPads), so this is only a guard for a structure wider than its pad (logged:
     * the map's pad radius should grow); before, routes ran 3 blocks into the pad and such structures stood on the road's
     * end and on the bridge leaving it (Route 222's ruins at its junction with Route 213; the old
     * garden ruins on Route 213's bridge at Lake Valor in the 2026-12-01 playtest). The whole structure moves the shortest
     * way off every road (up to OFF_ROAD_SHIFT blocks, never into a lake); if no move clears all its pieces, the shortest
     * move that clears its start piece is taken and the pieces still on a road are left out. Landmarks entered from the
     * road (anchor "entrance"), buried, seabed and cavern-floor ones stay where they are.
     */
    private static StructureStart offRoads(CobbleRegionsState.Request rq, StructureStart start, CobbleRegionsState.Placement placement, CobbleRegionsState s) {
        final int maxShift = 24;   // OFF_ROAD_SHIFT: within the pad's blend ring, and well inside the 8-chunk reference reach
        String anchor = placement.anchor();
        if (anchor != null && !anchor.equals("pad") && !anchor.equals("ground")) return start;
        List<StructurePiece> pieces = new ArrayList<>(start.getPieces());
        // A route's Center stands on its own pad, which touchesRoad counts as road to keep everything else off it: every
        // Center was pushed 20-22 blocks off its pad onto the slope beside it (R-10). Centers check the roads only.
        boolean pads = s.centerOf(rq) == null;
        if (pieces.isEmpty() || roadPieces(s, pieces, 0, 0, pads) == 0) return start;
        StructurePiece centre = pieces.get(0);
        int[] all = null, first = null;
        for (int d = 2; d <= maxShift && all == null; d += 2)
            for (int i = 0; i < 16 && all == null; i++) {
                double ang = i * Math.PI / 8;
                int dx = (int) Math.round(Math.cos(ang) * d), dz = (int) Math.round(Math.sin(ang) * d);
                if (inLake(s, centre.getBoundingBox(), dx, dz)) continue;
                if (roadPieces(s, pieces, dx, dz, pads) == 0) all = new int[]{dx, dz};
                else if (first == null && roadPieces(s, List.of(centre), dx, dz, pads) == 0) first = new int[]{dx, dz};
            }
        if (all == null && first == null && roadPieces(s, List.of(centre), 0, 0, pads) == 0) first = new int[]{0, 0};
        int[] mv = all != null ? all : first;
        if (mv != null && (mv[0] != 0 || mv[1] != 0)) for (StructurePiece p : pieces) p.move(mv[0], 0, mv[1]);
        int cut = 0;
        if (all == null) {
            List<StructurePiece> victims = new ArrayList<>();
            for (StructurePiece p : pieces) if (p != centre && roadPieces(s, List.of(p), 0, 0, pads) > 0) victims.add(p);
            int before = pieces.size();
            removeWithContents(pieces, victims, centre);
            cut = before - pieces.size();
        }
        if (mv == null) CobbleRegions.LOG.warn("[Cobble Regions] {}: stands on a road and no move of up to {} blocks clears it; {} piece(s) on the road left out",
                rq.label(), maxShift, cut);
        else CobbleRegions.LOG.warn("[Cobble Regions] {}: wider than its pad, moved {} {} off the road{}; give it a bigger pad in the map", rq.label(), mv[0], mv[1], cut > 0 ? " and " + cut + " piece(s) on it left out" : "");
        return new StructureStart(start.getStructure(), start.getChunkPos(), start.getReferences(), new PiecesContainer(pieces));
    }

    /** How many of these pieces, moved by (dx, dz), touch a road or a roadside pad (CobbleRegionsState.touchesRoad). */
    private static int roadPieces(CobbleRegionsState s, List<StructurePiece> pieces, int dx, int dz, boolean pads) {
        int n = 0;
        for (StructurePiece p : pieces) {
            BoundingBox b = p.getBoundingBox();
            if (s.touchesRoad(b.minX() + dx, b.minZ() + dz, b.maxX() + dx, b.maxZ() + dz, pads)) n++;
        }
        return n;
    }

    /** Whether a box moved by (dx, dz) has a corner or its middle in a map lake (L-02: nothing stands in a lake). */
    private static boolean inLake(CobbleRegionsState s, BoundingBox b, int dx, int dz) {
        return s.boxInLake(b.minX() + dx, b.minZ() + dz, b.maxX() + dx, b.maxZ() + dz);
    }

    /** Remove pieces and every small piece (NPC spots, decorations) lying inside one of them. */
    private static void removeWithContents(List<StructurePiece> pieces, List<StructurePiece> victims, StructurePiece centre) {
        Set<StructurePiece> gone = new HashSet<>(victims);
        for (StructurePiece p : pieces) {
            if (p == centre || gone.contains(p)) continue;
            BoundingBox b = p.getBoundingBox();
            if (b.getXSpan() * b.getZSpan() > 16) continue;
            for (StructurePiece v : victims) if (v.getBoundingBox().isInside(b.getCenter())) { gone.add(p); break; }
        }
        gone.remove(centre);
        pieces.removeIf(gone::contains);
    }

    /**
     * What a town's village lacks of its required pieces (rq.require, "a|b" = either): a Pokemon Center of its town's kind
     * (the red one, or its village style's from gen/Centers: Town.noCenter), a mart from COBBLEVERSE's Poke Mart.
     */
    private static List<List<String>> missingBasics(StructureStart village, CobbleRegionsState.Request rq, Town town) {
        StringBuilder names = new StringBuilder();
        for (StructurePiece p : village.getPieces()) if (p instanceof PoolElementStructurePiece pe) names.append(dev.cobbleregions.world.PieceNames.of(pe.getElement())).append(' ');
        List<List<String>> out = new ArrayList<>();
        for (String req : rq.require()) {
            boolean has = false;
            if (dev.cobbleregions.world.PieceKinds.isCenter(req)) // of the town's kind
                has = village.getPieces().stream().map(dev.cobbleregions.world.PieceNames::of).anyMatch(n -> dev.cobbleregions.world.PieceKinds.isCenter(n)
                        && dev.cobbleregions.world.PieceKinds.isRedCenter(n) != town.noCenter);
            else for (String alt : req.toLowerCase(Locale.ROOT).split("\\|")) if (names.indexOf(alt) >= 0) { has = true; break; }
            if (has) continue;
            if (dev.cobbleregions.world.PieceKinds.isCenter(req)) out.add(List.of(dev.cobbleregions.gen.Centers.STRUCTURE.toString()));
            else if (req.contains("pokemart") && dev.cobbleregions.world.Availability.structure("cobbleregions:pokemart")) out.add(List.of("cobbleregions:pokemart"));
        }
        if (!out.isEmpty()) CobbleRegions.LOG.info("[Cobble Regions] {}: village has no {}; adding {}", rq.label(), rq.require(), out);
        return out;
    }


    /** Buildings whose front (door side, unturned template) is known; they turn to face the town centre when swapped in. */
    private static final java.util.Map<String, net.minecraft.core.Direction> FRONTS = java.util.Map.of(
            "cobbleverse:ash", net.minecraft.core.Direction.NORTH,    // Ash's house: ground-floor door on the north side
            // City-build kit buildings swapped into a town (Sunyshore): shop front on the north side, garden behind
            "cobbleregions:kit_shopflat", net.minecraft.core.Direction.NORTH, "cobbleregions:kit_shopflat_b", net.minecraft.core.Direction.NORTH,
            "cobbleregions:kit_cafe", net.minecraft.core.Direction.NORTH, "cobbleregions:kit_cafe_b", net.minecraft.core.Direction.NORTH);

    private static net.minecraft.core.Direction front(String id) {
        return id.startsWith("cobbleregions:infill_") && !id.contains("cherry") ? net.minecraft.core.Direction.NORTH : FRONTS.get(id);
    }

    private static StructureStart insertBuildings(StructureStart village, CobbleRegionsState.Request rq, List<List<String>> inserts, Town town, Places places,
                                                  RegistryAccess access, ChunkGenerator gen,
                                                  ChunkGeneratorStructureState state, StructureManager structureManager,
                                                  StructureTemplateManager templates, ChunkAccess chunk, RandomSource random,
                                                  List<StructureStart> placedOut) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        StructurePiece centre = pieces.get(0);
        Set<StructurePiece> taken = new HashSet<>();
        List<BoundingBox> placedFootprints = new ArrayList<>();
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        boolean water = town != null && town.onWater;
        List<int[]> pier = town == null ? List.of() : PortDecorator.reserved(town, gen, chunk, state.randomState());
        // A town built from the city kits keeps none of its village's cottages (T-07, T-08): they go once the kits have
        // taken their lots, and the infill buildings (below) stand on the ground that frees.
        boolean kitTown = inserts.stream().filter(o -> o.get(0).startsWith("cobbleregions:kit_")).count() >= 2;
        for (int idx = 0; idx < inserts.size(); idx++) {
            List<String> options = inserts.get(idx);
            Structure b = resolve(options, access, gen, state, chunk, random);
            if (b == null) { CobbleRegions.LOG.debug("[Cobble Regions] {}: none of {} is installed; skipping that building", rq.label(), options); continue; }
            boolean anyCenter = dev.cobbleregions.gen.Centers.STRUCTURE.equals(structures.getKey(b));
            boolean isCenter = anyCenter && (town == null || town.noCenter); // its village style's Center; otherwise the red one, the structure itself
            List<StructurePiece> swapped = anyCenter ? wrongCenters(pieces, town) : List.of(); // the Center it takes the place of
            Holder<Biome> biome = isCenter ? biomeAt(gen, state, chunk, chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ()) : null;
            StructureStart bs = isCenter ? centerOrInvalid(b, chunk, biome, null, templates) : generate(b, access, gen, state, templates, chunk);
            if (!bs.isValid()) { CobbleRegions.LOG.warn("[Cobble Regions] {}: {} could not be generated here; skipping it", rq.label(), structures.getKey(b)); continue; }
            // the pieces themselves: a start's own box grows 12 blocks each way for terrain adaptation (beard), which floated gyms by 11
            BoundingBox bb = BoundingBox.encapsulatingBoxes(bs.getPieces().stream().map(StructurePiece::getBoundingBox).toList()).orElse(bs.getBoundingBox());
            BoundingBox vb = new PiecesContainer(pieces).calculateBoundingBox();
            // Things the new building must not overlap: protected village pieces and buildings already inserted.
            List<BoundingBox> blocked = new ArrayList<>(placedFootprints);
            for (StructurePiece p : pieces) if ((p == centre || dev.cobbleregions.world.PieceKinds.isProtected(p)) && !swapped.contains(p)) blocked.add(p.getBoundingBox());

            StructurePiece host = null;
            int tx = 0, tz = 0, ty = 0;
            double overhang = 0;
            // It may still turn to face the town centre, so what it must not overlap is checked with room for either way round.
            int wide = Math.max(bb.getXSpan(), bb.getZSpan());
            BoundingBox room = new BoundingBox(0, bb.minY(), 0, wide - 1, bb.maxY(), wide - 1);
            boolean infill = town != null && options.get(0).startsWith("cobbleregions:infill_");
            if (infill && kitTown) pieces.removeIf(p -> p != centre && !taken.contains(p) && dev.cobbleregions.world.PieceKinds.isHouse(p) && !dev.cobbleregions.world.PieceKinds.isProtected(p));
            int[] gap = infill ? infillSpot(pieces, placedFootprints, pier, vb, wide, town, places, chunk) : null;
            if (infill && gap == null) { CobbleRegions.LOG.info("[Cobble Regions] {}: no room left for {}", rq.label(), structures.getKey(b)); continue; }
            boolean tooBig = bb.getXSpan() > vb.getXSpan() * 0.8 && bb.getZSpan() > vb.getZSpan() * 0.8;
            if (!tooBig && !infill) {
                List<StructurePiece> cands = new ArrayList<>(swapped);
                cands.addAll(hostCandidates(pieces, centre, taken, bb));
                for (StructurePiece cand : cands) {
                    BoundingBox hb = cand.getBoundingBox();
                    int cx = (hb.minX() + hb.maxX()) / 2, cz = (hb.minZ() + hb.maxZ()) / 2;
                    BoundingBox f = at(room, cx, hb.minY(), cz);
                    if (CobbleRegionsState.get() != null && CobbleRegionsState.get().touchesRoad(f.minX(), f.minZ(), f.maxX(), f.maxZ())) continue;
                    if (meets(pier, f)) continue;   // the town's pier comes ashore here
                    if (blocked.stream().noneMatch(x -> x.intersects(f.inflatedBy(2)))) { host = cand; tx = cx; tz = cz; ty = hb.minY(); break; }
                }
            }
            if (infill) {
                tx = gap[0]; tz = gap[1];
            } else if (host == null) { // nowhere inside fits: stand it just outside the village, on the first clear side
                // Each side's midpoint first, then slid along that side (up to past the village's corners), so a town
                // that grew on one side (TOWN_GROWTH in the converter) gets the building there.
                List<int[]> sideList = new ArrayList<>();
                int vmx = (vb.minX() + vb.maxX()) / 2, vmz = (vb.minZ() + vb.maxZ()) / 2;
                int slideX = (vb.getXSpan() + bb.getXSpan()) / 2, slideZ = (vb.getZSpan() + bb.getZSpan()) / 2;
                for (int out : new int[]{6, 18, 30}) for (double f : new double[]{0, -0.5, 0.5, -1, 1}) {
                    int sz = vmz + (int) Math.round(f * slideZ), sx = vmx + (int) Math.round(f * slideX);
                    sideList.add(new int[]{vb.maxX() + wide / 2 + out, sz});
                    sideList.add(new int[]{vb.minX() - wide / 2 - out, sz});
                    sideList.add(new int[]{sx, vb.maxZ() + wide / 2 + out});
                    sideList.add(new int[]{sx, vb.minZ() - wide / 2 - out});
                }
                int[][] sides = sideList.toArray(new int[0][]);
                // In a town, the side that keeps the building inside the town's tiles wins (least overhang first).
                double bestOut = Double.MAX_VALUE;
                boolean first = true;
                CobbleRegionsState ts = CobbleRegionsState.get();
                for (int[] sd : sides) {
                    BoundingBox f0 = at(room, sd[0], bb.minY(), sd[1]);
                    if (blocked.stream().anyMatch(x -> x.intersects(f0.inflatedBy(2)))) continue;
                    // chunks reference starts at most 8 chunks away: a building reaching past that is never built there
                    // (a Sunyshore kit 9-10 chunks out was missing); the turn to face the centre can swap its spans, so check both
                    int reach = Math.max(f0.getXSpan(), f0.getZSpan()) / 2 + 1;
                    if (!dev.cobbleregions.world.Reach.fits(chunk.getPos(), sd[0] - reach, sd[1] - reach, sd[0] + reach, sd[1] + reach)) continue;
                    // never on a route (or right beside it): another side or position instead
                    if (ts != null && ts.touchesRoad(f0.minX() - 2, f0.minZ() - 2, f0.maxX() + 2, f0.maxZ() + 2)) continue;
                    if (meets(pier, f0)) continue;
                    double out = town == null ? 0 : places.boxOutsideTown(town, f0.minX(), f0.minZ(), f0.maxX(), f0.maxZ());
                    if (first || out < bestOut - 0.5) {
                        bestOut = out; first = false;
                        tx = sd[0]; tz = sd[1];
                    }
                    if (town == null || out <= TOWN_EDGE_MARGIN) break;
                }
                if (first) { tx = sides[0][0]; tz = sides[0][1]; }
                overhang = first ? -1 : bestOut;
                ty = gen.getBaseHeight(tx, tz, Heightmap.Types.WORLD_SURFACE_WG, chunk, state.randomState());
            } else {
                taken.add(host);
            }
            if (water) ty = gen.getBaseHeight(tx, tz, Heightmap.Types.WORLD_SURFACE_WG, chunk, state.randomState()); // on the sea surface
            // On land, every building swapped in stands with its entrance floor at street level: the town's plate is level
            // at the town height (Places.townWeight), and a beard (below) fits the ground to it where the plate runs out.
            else if (town != null) ty = places.townHeight(town) - 1;
            // Its entrance turns to face the middle of the town: the side from its exterior door (StructureReference), or a
            // known front (FRONTS) where the template's doors mislead.
            if (town != null) {
                net.minecraft.core.Direction toward = net.minecraft.core.Direction.getNearest(town.cx - tx, 0, town.cz - tz);
                net.minecraft.world.level.block.Rotation r0 = bs.getPieces().get(0) instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pe0
                        ? pe0.getRotation() : net.minecraft.world.level.block.Rotation.NONE;
                net.minecraft.core.Direction known = front(String.valueOf(structures.getKey(b)));
                net.minecraft.core.Direction side = known != null ? r0.rotate(known) : StructureReference.entranceSide(bs.getPieces(), templates);
                if (side != null && side != toward) for (net.minecraft.world.level.block.Rotation r : net.minecraft.world.level.block.Rotation.values()) {
                    if (r.rotate(side) != toward) continue;
                    StructureStart turned = isCenter ? centerOrInvalid(b, chunk, biome, toward, templates)
                            : generateTurned(rq, b, access, gen, state, templates, chunk, r0.getRotated(r).ordinal());
                    if (turned.isValid()) {
                        bs = turned;
                        bb = BoundingBox.encapsulatingBoxes(bs.getPieces().stream().map(StructurePiece::getBoundingBox).toList()).orElse(bs.getBoundingBox());
                        CobbleRegions.LOG.info("[Cobble Regions] {}: {} turned to face the town centre ({})", rq.label(), structures.getKey(b), toward);
                    }
                    break;
                }
            }
            // `ty` is the conventional template's solid ground-floor layer. A basement makes bb.minY() unrelated to the
            // street, so align the installed template's entrance floor instead while preserving ordinary buildings.
            StructureReference.Floor reference = StructureReference.floor(bs.getPieces(), templates, b);
            int targetFloor = ty;
            int dx = tx - (bb.minX() + bb.maxX()) / 2, dz = tz - (bb.minZ() + bb.maxZ()) / 2,
                    dy = targetFloor - reference.y();
            for (StructurePiece p : bs.getPieces()) p.move(dx, dy, dz);
            BoundingBox footprint = bb.moved(dx, dy, dz);
            if (water && CobbleRegionsState.get() != null) // a raft deck under it (gen/WaterDecks), like the floating village's own
                CobbleRegionsState.get().addDeck(town.name, footprint.minX(), footprint.minZ(), footprint.maxX(), footprint.maxZ(), targetFloor - 1);
            BoundingBox clear = footprint.inflatedBy(2);
            final StructurePiece h = host;
            // Remove the replaced house and any unprotected house, street or decoration under the new building.
            pieces.removeIf(p -> p != centre && !dev.cobbleregions.world.PieceKinds.isProtected(p) && (p == h || p.getBoundingBox().intersects(clear)));
            placedFootprints.add(footprint);
            StructureStart placed = new StructureStart(b, chunk.getPos(), 0, new PiecesContainer(new ArrayList<>(bs.getPieces())));
            if (!water && town != null && CobbleRegionsState.get() != null) { // vanilla's beard: the ground meets its entrance floor
                CobbleRegionsState.get().addBeard(placed, targetFloor + 1);
                CobbleRegionsState.get().addTreeFree(footprint.minX(), footprint.minZ(), footprint.maxX(), footprint.maxZ());
            }
            structureManager.setStartForStructure(SectionPos.bottomOf(chunk), b, placed, chunk);
            placedOut.add(placed);
            CobbleRegions.LOG.info("[Cobble Regions] {}: {} placed {} ({}x{}){}; entrance floor {} -> {} ({})", rq.label(), structures.getKey(b),
                    infill ? "between the village's buildings" : host != null ? "in place of a village house" : tooBig ? "beside the village (bigger than the village)" : "beside the village (no house fits)",
                    bb.getXSpan(), bb.getZSpan(), host != null || infill ? "" : String.format(" at %d %d, %.0f blocks past the town edge", tx, tz, overhang),
                    reference.y(), targetFloor, reference.source());
        }
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    /**
     * The free ground nearest the town's middle for a building up to `wide` blocks across: three blocks clear of the
     * village's streets and houses and of the buildings already added, inside the town, off its routes and lakes. Null: none.
     */
    private static int[] infillSpot(List<StructurePiece> pieces, List<BoundingBox> placed, List<int[]> pier, BoundingBox village, int wide, Town town, Places places, ChunkAccess chunk) {
        CobbleRegionsState s = CobbleRegionsState.get();
        int half = wide / 2 + 1;
        int[] best = null;
        double bestD = Double.MAX_VALUE;
        for (int x = village.minX() - half - 8; x <= village.maxX() + half + 8; x += 3) next:
            for (int z = village.minZ() - half - 8; z <= village.maxZ() + half + 8; z += 3) {
                double d = Math.hypot(x - town.cx, z - town.cz);
                if (d >= bestD) continue;
                int x0 = x - half - 3, z0 = z - half - 3, x1 = x + half + 3, z1 = z + half + 3;
                if (!dev.cobbleregions.world.Reach.fits(chunk.getPos(), x0, z0, x1, z1)) continue;
                for (StructurePiece p : pieces) {
                    BoundingBox b = p.getBoundingBox();
                    if (b.getXSpan() * b.getZSpan() > 16 && b.intersects(x0, z0, x1, z1)) continue next;
                }
                for (BoundingBox b : placed) if (b.intersects(x0, z0, x1, z1)) continue next;
                if (places.boxOutsideTown(town, x0, z0, x1, z1) > 0 || meets(pier, new BoundingBox(x0, 0, z0, x1, 0, z1))) continue;
                if (s != null && (s.touchesRoad(x0, z0, x1, z1) || s.boxInLake(x0, z0, x1, z1))) continue;
                best = new int[]{x, z};
                bestD = d;
            }
        return best;
    }

    private static int countStarts(ChunkAccess chunk) { return chunk.getAllStarts().size(); }

    /** A Pokemon Center from the shared placer (gen/Centers), or an invalid start when no Center template is installed. */
    private static StructureStart centerOrInvalid(Structure b, ChunkAccess chunk, Holder<Biome> biome, net.minecraft.core.Direction facing, StructureTemplateManager templates) {
        StructureStart st = dev.cobbleregions.gen.Centers.start(b, chunk.getPos(), biome, false, facing, chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ(), 0, templates);
        return st == null ? StructureStart.INVALID_START : st;
    }

    /** A route's Pokemon Center on its pad: entrance floor on the pad's ground, entrance facing the road. */
    private static StructureStart centerStart(CobbleRegionsState.Request rq, Structure structure, CobbleRegionsState s, ChunkGenerator gen,
                                              ChunkGeneratorStructureState state, ChunkAccess chunk, StructureTemplateManager templates) {
        var pl = s.placementOf(rq);
        var cr = s.centerOf(rq);
        int x = pl != null ? pl.x() : chunk.getPos().getMiddleBlockX(), z = pl != null ? pl.z() : chunk.getPos().getMiddleBlockZ();
        int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, chunk, state.randomState()) - 1;
        StructureStart st = dev.cobbleregions.gen.Centers.start(structure, chunk.getPos(), biomeAt(gen, state, chunk, x, z),
                cr != null && cr.red(), cr == null ? null : cr.facing(), x, z, floor, templates);
        if (st == null) return StructureStart.INVALID_START;
        CobbleRegions.LOG.info("[Cobble Regions] {}: {} at {} {} {} facing {}", rq.label(), dev.cobbleregions.world.PieceNames.of(st.getPieces().get(0)),
                x, floor, z, cr == null ? "-" : cr.facing().getName());
        return st;
    }

    /** The biome at the surface of x, z, the way a structure checks it. */
    private static Holder<Biome> biomeAt(ChunkGenerator gen, ChunkGeneratorStructureState state, ChunkAccess chunk, int x, int z) {
        int y = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, chunk, state.randomState());
        return gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), state.randomState().sampler());
    }

    private static String keyOf(net.minecraft.core.Registry<Structure> structures, Structure s) {
        ResourceLocation id = structures.getKey(s);
        return id == null ? "" : id.toString();
    }

    /**
     * Cap a village's buildings: Pokemon Centers, marts, stores and other protected buildings always stay;
     * buildings swapped in count toward the cap; then ordinary houses nearest the centre are kept. Streets
     * and decorations beyond the kept buildings are removed so roads don't lead nowhere.
     */
    private static StructureStart trimVillage(StructureStart village, CobbleRegionsState.Request rq, int inserted) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        StructurePiece centre = pieces.get(0);
        BoundingBox cb = centre.getBoundingBox();
        double ccx = (cb.minX() + cb.maxX()) / 2.0, ccz = (cb.minZ() + cb.maxZ()) / 2.0;
        java.util.function.ToDoubleFunction<StructurePiece> dist = p -> {
            BoundingBox b = p.getBoundingBox();
            return Math.hypot((b.minX() + b.maxX()) / 2.0 - ccx, (b.minZ() + b.maxZ()) / 2.0 - ccz);
        };
        List<StructurePiece> keep = new ArrayList<>(), houses = new ArrayList<>();
        for (StructurePiece p : pieces) {
            if (p == centre || !dev.cobbleregions.world.PieceKinds.isBuilding(p)) continue;
            if (dev.cobbleregions.world.PieceKinds.isProtected(p)) keep.add(p); else houses.add(p);
        }
        int room = Math.max(0, rq.maxBuildings() - inserted - keep.size());
        houses.sort(java.util.Comparator.comparingDouble(dist));
        List<StructurePiece> dropped = houses.size() > room ? new ArrayList<>(houses.subList(room, houses.size())) : List.of();
        if (dropped.isEmpty()) return village;
        keep.addAll(houses.subList(0, Math.min(room, houses.size())));
        double reach = 20 + keep.stream().mapToDouble(dist).max().orElse(16);
        int before = pieces.size();
        pieces.removeIf(p -> p != centre && !dev.cobbleregions.world.PieceKinds.isProtected(p) && (dropped.contains(p) || (!dev.cobbleregions.world.PieceKinds.isBuilding(p) && dist.applyAsDouble(p) > reach)));
        CobbleRegions.LOG.info("[Cobble Regions] {}: village trimmed to {} buildings ({} kept + {} swapped in), {} pieces removed",
                rq.label(), keep.size() + inserted, keep.size(), inserted, before - pieces.size());
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }

    private static BoundingBox at(BoundingBox bb, int cx, int y, int cz) {
        return bb.moved(cx - (bb.minX() + bb.maxX()) / 2, y - bb.minY(), cz - (bb.minZ() + bb.maxZ()) / 2);
    }

    /** Ordinary village houses, best first: closest in size to the incoming building, then nearer the village centre. */
    private static List<StructurePiece> hostCandidates(List<StructurePiece> pieces, StructurePiece centre, Set<StructurePiece> taken, BoundingBox want) {
        long wantArea = (long) want.getXSpan() * want.getZSpan();
        BoundingBox cb = centre.getBoundingBox();
        int ccx = (cb.minX() + cb.maxX()) / 2, ccz = (cb.minZ() + cb.maxZ()) / 2;
        List<StructurePiece> out = new ArrayList<>();
        for (StructurePiece p : pieces) if (p != centre && !taken.contains(p) && dev.cobbleregions.world.PieceKinds.isBuilding(p) && !dev.cobbleregions.world.PieceKinds.isProtected(p)) out.add(p);
        out.sort(java.util.Comparator.comparingDouble(p -> {
            BoundingBox b = p.getBoundingBox();
            double area = (double) b.getXSpan() * b.getZSpan();
            double size = Math.abs(area - wantArea) / Math.max(1, wantArea);
            double dist = Math.hypot((b.minX() + b.maxX()) / 2.0 - ccx, (b.minZ() + b.maxZ()) / 2.0 - ccz) / 64.0;
            return size + 0.15 * dist;
        }));
        return out;
    }


    /** Crop plots a town keeps at most (a layout can roll up to 8 fenced fields). */
    private static final int MAX_FARMS = 2;


    /** A town keeps MAX_FARMS crop plots, those farthest from its centre (farms belong on the edge); the others' lots stay grass. */
    private static StructureStart limitFarms(StructureStart village, CobbleRegionsState.Request rq) {
        List<StructurePiece> pieces = new ArrayList<>(village.getPieces());
        StructurePiece centre = pieces.get(0);
        BoundingBox cb = centre.getBoundingBox();
        List<StructurePiece> farms = new ArrayList<>();
        for (StructurePiece p : pieces) if (p != centre && dev.cobbleregions.world.PieceKinds.isFarm(p)) farms.add(p);
        if (farms.size() <= MAX_FARMS) return village;
        farms.sort(java.util.Comparator.comparingDouble(p -> -Math.hypot(p.getBoundingBox().getCenter().getX() - cb.getCenter().getX(),
                p.getBoundingBox().getCenter().getZ() - cb.getCenter().getZ())));
        List<StructurePiece> victims = new ArrayList<>(farms.subList(MAX_FARMS, farms.size()));
        removeWithContents(pieces, victims, centre);
        CobbleRegions.LOG.info("[Cobble Regions] {}: {} crop plots, kept {}", rq.label(), farms.size(), MAX_FARMS);
        return new StructureStart(village.getStructure(), village.getChunkPos(), village.getReferences(), new PiecesContainer(pieces));
    }


    private static Structure resolve(List<String> options, RegistryAccess access, ChunkGenerator gen, ChunkGeneratorStructureState state,
                                     ChunkAccess chunk, RandomSource random) {
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        for (String o : options) {
            if (!o.startsWith("set:")) {
                ResourceLocation id = ResourceLocation.parse(o);
                if (!dev.cobbleregions.world.Availability.structure(structures, id)) continue; // not installed
                return structures.get(id);
            }
            StructureSet set = access.registryOrThrow(Registries.STRUCTURE_SET).get(ResourceLocation.parse(o.substring(4)));
            if (set == null || set.structures().isEmpty()) continue;
            // Biome at the surface of the chunk centre, the way the structure itself would check it.
            int x = chunk.getPos().getMiddleBlockX(), z = chunk.getPos().getMiddleBlockZ();
            int y = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, chunk, state.randomState());
            Holder<Biome> biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), state.randomState().sampler());
            List<StructureSet.StructureSelectionEntry> fits = new ArrayList<>();
            for (var e : set.structures()) if (e.structure().value().biomes().contains(biome)) fits.add(e);
            if (fits.isEmpty()) { // nothing suits this biome: prefer a plains-type entry, else any
                for (var e : set.structures()) if (e.structure().unwrapKey().map(k -> k.location().getPath().contains("plains")).orElse(false)) fits.add(e);
                if (fits.isEmpty()) fits = set.structures();
            }
            int total = fits.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
            int roll = random.nextInt(Math.max(1, total));
            for (var e : fits) {
                roll -= e.weight();
                if (roll < 0) return e.structure().value();
            }
            return fits.get(fits.size() - 1).structure().value();
        }
        return null;
    }
}
