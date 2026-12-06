package dev.cobbleregions.world;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.CobbleRegionsConfig;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Everything CobbleRegions knows about the world currently being generated. Immutable once built. */
public final class CobbleRegionsState {

    private static volatile CobbleRegionsState current;

    /** Set while CobbleRegions itself places a forced structure, so deny rules don't block it. */
    public static final ThreadLocal<Boolean> FORCING = ThreadLocal.withInitial(() -> false);

    public final WorldMask mask;
    public final StructureRules structureRules;
    public final ChunkGenerator overworldGenerator;
    public final BiomeSource overworldBiomeSource;
    public final BlockPos spawn; // y is ignored
    public final SkyIslands sky; // null when sky islands are off
    public final NoiseGeneratorSettings overworldNoiseSettings; // null if the overworld isn't noise-based
    private final List<Holder<Biome>> skyBiomes = new ArrayList<>();
    private final Map<String, Holder<Biome>> biomes = new HashMap<>();
    private final List<Predicate<Holder<Biome>>> keepNatural = new ArrayList<>();
    private final Long2ObjectMap<List<Request>> forced = new Long2ObjectOpenHashMap<>();
    /**
     * How a landmark's structure is set after it is generated (see Places.Landmark): keyed by request identity, filled
     * in the constructor and only read afterwards.
     */
    /** rotation: the turn (Rotation ordinal) the structure's first piece must have, re-rolled until it does; -1 any. */
    /** padY: the pad/street's first air block. For "pad", the bottom goes `depth` below it; for "entrance",
     * the solid entrance floor goes one plus `depth` blocks below it. */
    public record Placement(String anchor, int depth, List<String> without, boolean centre, int x, int z, int rotation, java.util.function.IntSupplier padY) {
        public Placement(String anchor, int depth, List<String> without, boolean centre, int x, int z, int rotation) { this(anchor, depth, without, centre, x, z, rotation, null); }
        public Placement(String anchor, int depth, List<String> without, boolean centre, int x, int z) { this(anchor, depth, without, centre, x, z, -1, null); }
    }
    private final Map<Request, Placement> placements = new java.util.IdentityHashMap<>();
    public Placement placementOf(Request rq) { return placements.get(rq); }
    public final List<Places> places = new ArrayList<>();
    /** Big cities built from packaged city templates instead of villages (gen/Cities). */
    public final List<dev.cobbleregions.gen.Cities.Plan> cities = new ArrayList<>();

    /**
     * Something to place at a chunk: options is a fallback list (first that exists wins; "set:<id>" lets the
     * pack pick from a structure set). inserts are buildings swapped into it in place of its own buildings
     * (a town's gym and special buildings), each also a fallback list.
     */
    /** maxBuildings: cap on the village's buildings, counting everything swapped in (0 = no cap). */
    /**
     * require: piece-name patterns the village must contain ("a|b" = either), e.g. a Pokemon Center and a
     * mart; the layout is re-rolled until it has them.
     */
    public record Request(String label, List<String> options, List<List<String>> inserts, java.util.function.IntSupplier floorY, int maxBuildings, List<String> require) {
        public Request(String label, List<String> options, List<List<String>> inserts) { this(label, options, inserts, null, 0, List.of()); }
        public Request(String label, List<String> options, List<List<String>> inserts, java.util.function.IntSupplier floorY) { this(label, options, inserts, floorY, 0, List.of()); }
    }
    /** Legendary structure ids the maps place; random copies of these are denied. */
    private final Set<ResourceLocation> placedLegendaries = new java.util.HashSet<>();
    /** Members of every structure set, for "set:" patterns. */
    private final Map<ResourceLocation, Set<ResourceLocation>> setMembers = new HashMap<>();
    /** Every structure in the world's village structure set (minecraft:villages). */
    private final Set<ResourceLocation> villageIds = new java.util.HashSet<>();

    public CobbleRegionsState(WorldMask mask, RegistryAccess access, ChunkGenerator overworld) {
        this.mask = mask;
        this.overworldGenerator = overworld;
        this.overworldBiomeSource = overworld.getBiomeSource();
        this.overworldNoiseSettings = overworld instanceof NoiseBasedChunkGenerator n ? n.generatorSettings().value() : null;
        this.structureRules = new StructureRules(mask.cfg);
        CobbleRegionsConfig cfg = mask.cfg;

        // Biomes: only ones the overworld biome source can produce, otherwise feature placement crashes.
        Registry<Biome> biomeReg = access.registryOrThrow(Registries.BIOME);
        Set<Holder<Biome>> possible = overworldBiomeSource.possibleBiomes();
        BiomeFallbacks bf = new BiomeFallbacks(biomeReg, possible, cfg.biomeFallbacks);
        for (CobbleRegionsConfig.LegendEntry e : cfg.legend.values()) {
            if (e.kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME || biomes.containsKey(e.biome())) continue;
            Holder<Biome> h = bf.resolve(e.biome());
            if (h != null) biomes.put(e.biome(), h); // otherwise cells using it keep their natural biome
        }
        for (String id : new String[]{"warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "ocean", "deep_ocean",
                "cold_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean", "river", "frozen_river"}) {
            var holder = biomeReg.getHolder(ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(id)));
            if (holder.isPresent() && possible.contains(holder.get())) oceans.put(id, holder.get());
        }
        // Terralith's deep warm sea and warm river (Hoenn's tropical water), when the world has them; otherwise the
        // vanilla water biome is used (no fallback entry needed: the vanilla one is picked where these are missing).
        for (String id : new String[]{"deep_warm_ocean", "warm_river"}) {
            var holder = biomeReg.getHolder(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("terralith", id)));
            if (holder.isPresent() && possible.contains(holder.get())) oceans.put(id, holder.get());
            else bf.note("terralith:" + id, "vanilla water");
        }
        // Cave biomes under game caves (deep dark under Turnback Cave...): only ids the overworld can produce.
        for (CobbleRegionsConfig.CaveBiome cb : cfg.caveBiomes) {
            Holder<Biome> h = bf.resolve(cb.biome());
            if (h != null) caveAreas.add(new CaveArea(cb, h));
        }
        if (cfg.skyIslands.enabled) {
            for (String id : cfg.skyIslands.biomes) {
                Holder<Biome> h = bf.resolve(id);
                if (h != null && !skyBiomes.contains(h)) skyBiomes.add(h);
            }
        }
        bf.logSummary();
        this.sky = cfg.skyIslands.enabled && !skyBiomes.isEmpty() && overworldNoiseSettings != null
                ? new SkyIslands(cfg.skyIslands, mask, mask.seed) : null;

        for (String s : cfg.keepNaturalBiomes) {
            if (s.startsWith("#")) {
                TagKey<Biome> tag = TagKey.create(Registries.BIOME, ResourceLocation.parse(s.substring(1)));
                keepNatural.add(h -> h.is(tag));
            } else {
                ResourceLocation id = ResourceLocation.parse(s);
                keepNatural.add(h -> h.is(id));
            }
        }

        // Placed structures, keyed by the chunk at each cell's centre. Each is a fallback list.
        Registry<?> structReg = access.registryOrThrow(Registries.STRUCTURE);
        var setReg = access.registryOrThrow(Registries.STRUCTURE_SET);
        for (Landmass lm : mask.landmasses) {
            for (var e : lm.forcedCells().entrySet()) {
                long[] p = e.getKey();
                for (List<String> options : e.getValue()) addRequest(new Request(lm.name + " cell", options, List.of()), p[0], p[1], cfg, structReg, setReg);
            }
            if (lm.places != null) {
                places.add(lm.places);
                List<dev.cobbleregions.gen.Cities.Plan> cityPlans = dev.cobbleregions.gen.Cities.planAll(lm.places);
                cities.addAll(cityPlans);
                for (Places.Town t : lm.places.towns) {
                    for (List<String> ins : t.inserts) markPlaced(ins, cfg, structReg);
                    dev.cobbleregions.gen.Cities.Plan cp = cityPlans.stream().filter(c -> c.town == t).findFirst().orElse(null);
                    if (cp != null) {
                        // A city build instead of the village: the town's COBBLEVERSE gym is placed as a structure on the
                        // city's gym plot, turned with the city; its other buildings on their special plots (below).
                        if (t.hasGym && cp.gymX != Integer.MIN_VALUE) {
                            Request rq = new Request(t.name, t.inserts.get(0), List.of());
                            placements.put(rq, new Placement("entrance", 0, List.of(), true, cp.gymX, cp.gymZ, cp.gymRotation.ordinal(), cp::streetY));
                            addRequest(rq, cp.gymX, cp.gymZ, cfg, structReg, setReg);
                        } else if (t.hasGym && cp.outsideGym != null) {
                            CobbleRegions.LOG.info("[Cobble Regions] {}: the city build has no gym plot; the gym {} stands beside it at {} {}", t.name, t.inserts.get(0), cp.outsideGym[0], cp.outsideGym[1]);
                            Request rq = new Request(t.name, t.inserts.get(0), List.of());
                            placements.put(rq, new Placement("entrance", 0, List.of(), true, cp.outsideGym[0], cp.outsideGym[1], -1, cp::streetY));
                            addRequest(rq, cp.outsideGym[0], cp.outsideGym[1], cfg, structReg, setReg);
                        }
                        if (cp.outsideMart != null) { // no Mart in the build: a COBBLEVERSE Poke Mart beside the city
                            Request rq = new Request(t.name + " Mart", List.of("cobbleregions:pokemart"), List.of());
                            placements.put(rq, new Placement("entrance", 0, List.of(), true, cp.outsideMart[0], cp.outsideMart[1], -1, cp::streetY));
                            addRequest(rq, cp.outsideMart[0], cp.outsideMart[1], cfg, structReg, setReg);
                        }
                        // Story buildings and TOWN_BUILDINGS: on their special plot or beside the city (Cities.planBuildings),
                        // with the installed template's entrance floor on the city's solid street layer. This also sinks basements.
                        for (dev.cobbleregions.gen.Cities.Building b : cp.buildings) {
                            Request rq = new Request(b.label, b.options, List.of());
                            placements.put(rq, new Placement("entrance", 0, List.of(), true, b.x, b.z, b.rotation, cp::streetY));
                            addRequest(rq, b.x, b.z, cfg, structReg, setReg);
                        }
                        continue;
                    }
                    addRequest(new Request(t.name, t.village, t.inserts, null, t.maxBuildings, t.require), (long) t.cx, (long) t.cz, cfg, structReg, setReg);
                }
                for (Places.Landmark l : lm.places.landmarks) {
                    Request rq = new Request(l.name(), l.structure(), List.of());
                    Places lp = lm.places;
                    boolean guardianLake = l.anchor() == null && l.structure().stream().anyMatch(CobbleRegionsState::isGuardianLake);
                    String anchor = guardianLake ? "lake" : l.anchor() != null ? l.anchor() : "level";
                    java.util.function.IntSupplier referenceY = guardianLake
                            ? () -> lp.lakeSurfaceAt(l.x(), l.z())
                            : l.pad() == null ? null : () -> lp.landPadHeight(l.pad());
                    if (guardianLake && lp.lakeAt(l.x(), l.z()) != null)   // the lake cleanup opens up the structure's own shore
                        lp.lakeAt(l.x(), l.z()).guardian = l.structure().stream().filter(CobbleRegionsState::isGuardianLake).findFirst().orElse(null);
                    if (guardianLake && lp.lakeAt(l.x(), l.z()) == null)
                        CobbleRegions.LOG.warn("[Cobble Regions] {} is a lake guardian structure but its atlas point is outside every planned lake; leaving its own height", l.name());
                    // No anchor: "level" keeps the structure's own depth but measures the ground over its whole footprint
                    // (Anchoring), so it no longer hangs off or digs into a slope from the one spot its own placement used.
                    // A lake guardian's pond is centred on its planned lake (round lakes), so its shore band lies inside the lake.
                    Places.Lake gl = guardianLake ? lp.lakeAt(l.x(), l.z()) : null;
                    boolean roundLake = gl != null && gl.radius > 0;
                    // Only the middle of a guardian's 5x5 piece grid (island, islets, open water) is built in a round lake:
                    // the outer row holds its own grass shore, which stood as a ring inside the bigger lake (L-02).
                    List<String> without = l.without();
                    if (roundLake) {
                        String path = l.structure().stream().filter(CobbleRegionsState::isGuardianLake).findFirst().orElse("").replace("legendarymonuments:", "");
                        without = new java.util.ArrayList<>(without);
                        without.add(path + "/1x"); without.add(path + "/5x");   // first and last row...
                        for (int k = 2; k <= 4; k++) { without.add(path + "/" + k + "x1]"); without.add(path + "/" + k + "x5]"); }   // ...and column
                    }
                    placements.put(rq, new Placement(guardianLake && gl == null ? "level" : anchor, l.depth(), without, l.centre() || roundLake,
                            (int) Math.floor(roundLake ? gl.cx : l.x()), (int) Math.floor(roundLake ? gl.cz : l.z()), l.rotation(), referenceY));
                    // ...and starts in the chunk at the lake's centre: its pieces may reach only 8 chunks from the start
                    // chunk, which capped the move when the atlas point lay off-centre (Acuity: 63 of 87 blocks).
                    addRequest(rq, (long) (roundLake ? gl.cx : l.x()), (long) (roundLake ? gl.cz : l.z()), cfg, structReg, setReg);
                }
                for (Places.Cavern cv : lm.places.caverns) {
                    if (cv.structure.isEmpty()) continue;
                    Places p = lm.places;
                    addRequest(new Request(cv.name, cv.structure, List.of(), () -> (int) Math.floor(p.cavernFloor(cv)) - cv.sink), (long) cv.cx, (long) cv.cz, cfg, structReg, setReg);
                }
                for (Places.SideCavern sc : lm.places.sideCaverns) {   // the ruins on each side cavern's floor (C-04)
                    Places p = lm.places;
                    for (int i = 0; i < sc.ruins.size(); i++) {
                        double[] r = sc.ruins.get(i);
                        addRequest(new Request(sc.label + " ruin " + (i + 1), sc.ruinIds.get(i), List.of(), () -> (int) Math.floor(p.sideFloor(sc))),
                                (long) r[0], (long) r[1], cfg, structReg, setReg);
                    }
                }
                for (Places.Trail tr : lm.places.trails) {   // a ruin in each natural cave's grottos (C-04)
                    if (!tr.grotto || tr.ruin.isEmpty()) continue;
                    Places p = lm.places;
                    addRequest(new Request(tr.label, tr.ruin, List.of(), () -> (int) Math.floor(p.grottoFloor(tr))), (long) tr.gx, (long) tr.gz, cfg, structReg, setReg);
                }
            }
        }
        setReg.entrySet().forEach(en -> {
            Set<ResourceLocation> members = new java.util.HashSet<>();
            en.getValue().structures().forEach(se -> se.structure().unwrapKey().ifPresent(k -> members.add(k.location())));
            setMembers.put(en.getKey().location(), members);
        });
        villageIds.addAll(setMembers.getOrDefault(ResourceLocation.withDefaultNamespace("villages"), Set.of()));
        if (!placedLegendaries.isEmpty()) CobbleRegions.LOG.info("[Cobble Regions] Placed legendary structures (no random copies): {}", placedLegendaries);
        Availability.logSummary();

        BlockPos sp = null;
        if (cfg.spawnX != null) sp = new BlockPos(cfg.spawnX, 0, cfg.spawnZ);
        else for (Landmass lm : mask.landmasses) {
            if (lm.spawn && lm.spawnPoint() != null) { long[] p = lm.spawnPoint(); sp = new BlockPos((int) p[0], 0, (int) p[1]); break; }
        }
        this.spawn = sp;
        // route Pokemon Center pads are planned once the terrain is known (planRoutePads, from RandomStateMixin), so
        // the flattest site can be picked
        loadStreets();
    }

    private static boolean isGuardianLake(String id) {
        String s = id.toLowerCase(java.util.Locale.ROOT);
        return s.equals("legendarymonuments:lake_verity") || s.equals("legendarymonuments:lake_valor")
                || s.equals("legendarymonuments:lake_acuity");
    }

    public static CobbleRegionsState get() { return current; }
    public static void set(CobbleRegionsState s) { current = s; }

    private static final TagKey<Biome> CAVE = TagKey.create(Registries.BIOME, ResourceLocation.parse("c:is_cave"));

    public static boolean isOverworld(Object generatorOrSource) {
        CobbleRegionsState s = current;
        return s != null && (generatorOrSource == s.overworldGenerator || generatorOrSource == s.overworldBiomeSource);
    }

    private void addRequest(Request rq, long x, long z, CobbleRegionsConfig cfg, Registry<?> structReg, Registry<?> setReg) {
        boolean any = Availability.any(rq.options(), structReg, setReg);
        markPlaced(rq.options(), cfg, structReg);
        // buildings swapped into a town (gym, story buildings) whose mod/datapack isn't installed: the town goes without
        for (List<String> ins : rq.inserts()) if (!Availability.any(ins, structReg, setReg)) Availability.skip(rq.label() + " " + ins.get(0), ins);
        if (!any) Availability.skip(rq.label(), rq.options()); // its mod or datapack isn't installed: nothing is placed there
        else forced.computeIfAbsent(ChunkPos.asLong((int) Math.floorDiv(x, 16), (int) Math.floorDiv(z, 16)), k -> new ArrayList<>()).add(rq);
    }

    private void markPlaced(List<String> options, CobbleRegionsConfig cfg, Registry<?> structReg) {
        for (String o : options) {
            if (o.startsWith("set:")) continue;
            ResourceLocation id = ResourceLocation.parse(o);
            if (structReg.containsKey(id) && isLegendary(o, cfg.legendaryPatterns)) placedLegendaries.add(id);
        }
    }

    /** Every chunk CobbleRegions places something in, with what it places there. */
    public Long2ObjectMap<List<Request>> allRequests() { return it.unimi.dsi.fastutil.longs.Long2ObjectMaps.unmodifiable(forced); }

    public List<Request> forcedAt(ChunkPos pos) {
        List<Request> l = forced.get(pos.toLong());
        return l == null ? List.of() : l;
    }

    // ---------------------------------------------------------------- towns, roads, caves

    // ---------------------------------------------------------------- village streets

    /** The world's cobbleregions folder (street layouts are saved there so connectors survive a restart). */
    public static volatile java.nio.file.Path dataDir;
    private final Map<String, List<int[]>> streets = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile int epoch; // bumped when streets arrive, so cached columns are recomputed

    private Places.Town townNamed(String name, Places[] owner) {
        for (Places p : places) for (Places.Town t : p.towns) if (t.name.equals(name)) { owner[0] = p; return t; }
        return null;
    }

    /** The town with this name and the places file it belongs to ({town, places}), or null. */
    public Object[] town(String name) {
        Places[] owner = new Places[1];
        Places.Town t = townNamed(name, owner);
        return t == null ? null : new Object[]{t, owner[0]};
    }

    /** A town's village was just generated: remember its street pieces and join the routes to them. */
    public void recordStreets(String label, net.minecraft.world.level.levelgen.structure.StructureStart start,
                              net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates) {
        Places[] owner = new Places[1];
        Places.Town t = townNamed(label, owner);
        if (t == null) return;
        List<int[]> boxes = streetBoxes(start);
        if (boxes.isEmpty()) return;
        owner[0].connectTown(t, boxes);
        epoch++;
        streets.put(label, boxes);
        saveStreets();
    }

    /** The boxes a town's village built on (pieces and inserted buildings), or null before it is laid out. */
    public List<int[]> townBoxes(String town) { return masks.get(town); }
    /** A town's village street pieces, or an empty list. */
    public List<int[]> townStreets(String town) { return streets.getOrDefault(town, List.of()); }

    /** Town -> the boxes it actually built on (see Places.townWeight), saved so the flattening survives a restart. */
    private final Map<String, List<int[]>> masks = new java.util.concurrent.ConcurrentHashMap<>();

    /** A town's village is final: from now on only its pieces and inserted buildings (plus a margin) are flattened. */
    public void recordTownMask(Places.Town t, Places p, net.minecraft.world.level.levelgen.structure.StructureStart village,
                               List<net.minecraft.world.level.levelgen.structure.StructureStart> inserted) {
        List<int[]> boxes = new ArrayList<>();
        java.util.function.Consumer<net.minecraft.world.level.levelgen.structure.StructureStart> add = st -> {
            for (var pc : st.getPieces()) {
                var b = pc.getBoundingBox();
                if (b.getXSpan() * b.getZSpan() < 9) continue; // NPC spots and other markers
                boxes.add(new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ()});
                // No hollow under any building. Terrain-matching pieces (streets, paths) follow the ground block by block, so
                // their box y says nothing about where they lie: an apron raised to it put dirt steps along every street.
                if (pc instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pe
                        && pe.getElement().getProjection() == net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.TERRAIN_MATCHING) continue;
                // Only buildings: a hand-made (CCS) village's lamps, benches, flower beds and plots have no ground layer, so
                // their box bottom is a block above the ground; an apron raised to it left lone sand / red sand / dirt bumps
                // and trenches all over Cinnabar's and Vermilion's streets.
                if (!foundationWorthy(pc)) continue;
                // Terraced (mountain) villages stand their pieces at their own heights on the slope: the bank above each is cut back.
                boolean terraced = pc instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pe2 && PieceNames.of(pe2.getElement()).contains("mountain");
                foundations.add(new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ(), b.minY(), terraced ? 2 : 0});
            }
        };
        add.accept(village);
        for (var st : inserted) add.accept(st);
        if (boxes.isEmpty()) return;
        p.setTownMask(t, boxes, false);
        masks.put(t.name, boxes);
        epoch++;
        saveStreets();
        CobbleRegions.LOG.info("[Cobble Regions] {}: flattening follows the village ({} boxes, blended over {} blocks)", t.name, boxes.size(), (int) t.maskBlend);
    }

    private static final String[] NOT_FOUNDATIONS = {"street", "road", "path", "decor", "lamp", "terminator", "villager", "worker",
            "shopkeeper", "empty", "fallback", "animal", "bench", "well", "foundation", "tree", "berry", "city_npc", "flower", "garden",
            "farm", "field", "plot", "crop", "pasture", "wheat", "potato", "carrot", "sugarcane", "beetroot", "pond", "fountain", "plaza", "statue",
            "pool", "lake", "/park", "habitat"};   // sunk into the ground by design

    public static boolean foundationWorthyPiece(net.minecraft.world.level.levelgen.structure.StructurePiece pc) { return foundationWorthy(pc); }

    /** A village piece that is a building (at least 6 x 6, not a street, decoration, plot or NPC spot): it gets a foundation and apron. */
    static boolean foundationWorthy(net.minecraft.world.level.levelgen.structure.StructurePiece pc) {
        var b = pc.getBoundingBox();
        if (b.getXSpan() * b.getZSpan() < 36) return false;
        if (!(pc instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pe)) return true;
        String n = PieceNames.of(pe.getElement());
        for (String w : NOT_FOUNDATIONS) if (n.contains(w)) return false;
        return true;
    }

    /** Buildings swapped into towns: {minX, minZ, maxX, maxZ, bottom y}; any overhang gets ground filled under it. */
    private final List<int[]> foundations = new java.util.concurrent.CopyOnWriteArrayList<>();
    public void addFoundation(int minX, int minZ, int maxX, int maxZ, int y) { foundations.add(new int[]{minX, minZ, maxX, maxZ, y, 0}); }
    /** A swapped-in building (its box bottom is its floor, no cellar): a foundation, an apron and the bank above it cut back. */
    /**
     * A swapped-in building: `floor` is its entrance floor, the level the ground around it meets; `bottom` and `top` its box.
     * A template with a plinth under its door (the Center and mart: 4 layers) is sunk so the door is at ground level, and
     * its box bottom then lies under the ground: the ground round it is cut and raised to the door, never to the box
     * bottom (that dug a pit round Pallet's Center), and its yard is filled up to the door.
     */
    public void addInsertFoundation(int minX, int minZ, int maxX, int maxZ, int floor, int bottom, int top) {
        foundations.add(new int[]{minX, minZ, maxX, maxZ, floor, 2, Math.min(bottom, floor), top});
        treeFree.add(new int[]{minX, minZ, maxX, maxZ});
    }
    /** Swapped-in buildings' boxes: no tree may start under or right beside one (it would grow in the hollow under an overhang). */
    private final List<int[]> treeFree = new java.util.concurrent.CopyOnWriteArrayList<>();
    public boolean blocksTree(int x, int z) {
        for (int[] b : treeFree) if (x >= b[0] - 4 && x <= b[2] + 4 && z >= b[1] - 4 && z <= b[3] + 4) return true;
        return false;
    }
    /**
     * A landmark's foundation: like a building's, but under water too (a sea structure's island base hung 5 blocks over the
     * seabed: the Whirl Islands chamber), and only under columns where the structure has a block in its bottom 3 layers, so a
     * round base gets no square plinth.
     */
    public void addLandmarkFoundation(int minX, int minZ, int maxX, int maxZ, int y) { foundations.add(new int[]{minX, minZ, maxX, maxZ, y, 1}); }

    /** End of a chunk's features: fill the hollow under any swapped-in building in it (up to 24 blocks), dirt over stone. */
    public void buildFoundations(net.minecraft.world.level.WorldGenLevel level, net.minecraft.world.level.chunk.ChunkAccess chunk) {
        if (foundations.isEmpty()) return;
        var cp = chunk.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        var m = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int[] f : foundations) {
            if (f[2] < x0 || f[0] > x0 + 15 || f[3] < z0 || f[1] > z0 + 15) continue;
            for (int x = Math.max(x0, f[0]); x <= Math.min(x0 + 15, f[2]); x++) for (int z = Math.max(z0, f[1]); z <= Math.min(z0 + 15, f[3]); z++) {
                // Never fill a cave route: a tunnel (and its open mouth) or a cavern under the building stays open.
                Places.Column cc = column(x, z);
                if (cc.tunnel() != null && cc.tunnelD() < tunnelHalfWidth(cc.tunnel()) + 3) continue;
                int stop = cc.cavern() != null ? (int) Math.ceil(cc.cavernTop()) + 1 : Integer.MIN_VALUE;
                boolean wet = f[5] == 1;
                int from = f[4];
                // A building sunk below its box bottom: under its walls and floor the hollow is filled from the box bottom
                // (a cellar's floor); in its open yard (nothing over the door level) the ground comes up to the door level.
                boolean yard = false;
                if (f.length >= 8 && f[6] < f[4]) {
                    yard = true;
                    for (int y = f[4] + 1; y <= f[7] && yard; y++) {
                        m.set(x, y, z);
                        var st = level.getBlockState(m);
                        if (!st.isAir() && st.canOcclude() && !st.is(net.minecraft.tags.BlockTags.LEAVES)) yard = false;
                    }
                    m.set(x, f[4], z);
                    var atFloor = level.getBlockState(m);
                    if (!(atFloor.isAir() || atFloor.canBeReplaced() && atFloor.getFluidState().isEmpty())) yard = false;
                    if (!yard) from = f[6];
                }
                if (wet) {   // the lowest block the structure has here (bottom 3 layers), or nothing to stand on
                    from = Integer.MIN_VALUE;
                    for (int y = f[4]; y <= f[4] + 2; y++) {
                        m.set(x, y, z);
                        var st = level.getBlockState(m);
                        if (st.blocksMotion() && !st.is(net.minecraft.tags.BlockTags.LEAVES)) { from = y; break; }
                    }
                    if (from == Integer.MIN_VALUE) continue;
                }
                m.set(x, from, z);
                var top = level.getBlockState(m);
                boolean under = !top.isAir();
                var sea = wet && from < level.getSeaLevel();
                for (int y = from - (under ? 1 : 0); y >= Math.max(from - 24, stop); y--) {
                    m.set(x, y, z);
                    var st = level.getBlockState(m);
                    // Only air and plants are filled: water (a waterlogged slab in a farm's irrigation row, a fountain, a
                    // pond) is the building's own and stays. Filling it turned every CCS farm's water rows into dirt.
                    // A landmark's base under the sea is filled through the water to the seabed.
                    boolean water = st.is(net.minecraft.world.level.block.Blocks.WATER) || st.is(net.minecraft.world.level.block.Blocks.KELP_PLANT)
                            || st.is(net.minecraft.world.level.block.Blocks.KELP) || st.is(net.minecraft.world.level.block.Blocks.SEAGRASS) || st.is(net.minecraft.world.level.block.Blocks.TALL_SEAGRASS);
                    // A tree that grew in the hollow under an overhang (trees come after the structures) is filled through:
                    // its leaves stopped the fill at once and Eterna's gym hung 14 blocks over a cherry grove.
                    boolean tree = st.is(net.minecraft.tags.BlockTags.LEAVES) || st.is(net.minecraft.tags.BlockTags.LOGS);
                    if (!(sea && water) && !tree && !st.isAir() && !(st.canBeReplaced() && st.getFluidState().isEmpty())) break;
                    level.setBlock(m, (yard && y == from - (under ? 1 : 0) ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : sea ? net.minecraft.world.level.block.Blocks.STONE : y >= from - 3 ? net.minecraft.world.level.block.Blocks.DIRT : net.minecraft.world.level.block.Blocks.STONE).defaultBlockState(), 2);
                }
            }
        }
        buildAprons(level, x0, z0, m);
        buildCuts(level, x0, z0, m);
    }

    /** Deepest street pit filled (blocks under the street layer); deeper is a cave or a basin, left open. */
    static final int PIT_MAX = 8;

    /**
     * R-04: pits in a village town's streets. On the town's levelled ground the street layer is the block under the town
     * level; where a street piece (or what it carved with its own air) left that layer open over a hole, or a slab over
     * one (Viridian, 5-7 deep; Oreburgh's Route 206 end, birch slabs over pits), the hole is filled with dirt up to the
     * street layer, and an open street layer takes the block found at the bottom of the pit (the street block that fell
     * into it). Only in a town's street boxes on its levelled core, open to the sky (nothing within 2 over the level), at
     * most PIT_MAX deep, never over water (a pond, a fountain's basin) or a cave route. Runs at the end of a chunk's
     * features, inside the chunk.
     */
    public void fillStreetPits(net.minecraft.world.level.WorldGenLevel level, net.minecraft.world.level.chunk.ChunkAccess chunk) {
        if (streets.isEmpty()) return;
        var cp = chunk.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        var m = new net.minecraft.core.BlockPos.MutableBlockPos();
        var dirt = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        int filled = 0;
        for (var e : streets.entrySet()) {
            Places[] owner = new Places[1];
            Places.Town t = null;
            for (int[] b : e.getValue()) {
                if (b[2] < x0 || b[0] > x0 + 15 || b[3] < z0 || b[1] > z0 + 15) continue;
                if (t == null && (t = townNamed(e.getKey(), owner)) == null) break;
                if (t.onWater || t.city != null) break;
                int lvl = owner[0].townHeight(t);
                int g = lvl - 1;   // the street layer
                for (int x = Math.max(x0, b[0]); x <= Math.min(x0 + 15, b[2]); x++) for (int z = Math.max(z0, b[1]); z <= Math.min(z0 + 15, b[3]); z++) {
                    Places.Column c = column(x, z);
                    if (c.town() != t || c.flatW() < 0.999 || Math.abs(c.flatH() - lvl) >= 0.01 || c.hasWater()) continue;
                    if (c.tunnel() != null && c.tunnelD() < tunnelHalfWidth(c.tunnel()) + 3 || c.cavern() != null) continue;
                    boolean sky = true;
                    for (int y = lvl; y <= lvl + 2 && sky; y++) sky = open(level, m.set(x, y, z));
                    if (!sky) continue;
                    m.set(x, g, z);
                    var layer = level.getBlockState(m);
                    if (!layer.getFluidState().isEmpty()) continue;
                    boolean openLayer = open(level, m);
                    // the bottom of the hole under the street layer
                    int bottom = Integer.MIN_VALUE;
                    for (int y = g - 1; y >= g - PIT_MAX - 1; y--) {
                        m.set(x, y, z);
                        if (!open(level, m)) { bottom = y; break; }
                    }
                    if (bottom == Integer.MIN_VALUE || bottom == g - 1) continue;   // too deep, or no hole
                    m.set(x, bottom, z);
                    var floor = level.getBlockState(m);
                    if (!floor.getFluidState().isEmpty()) continue;
                    for (int y = bottom + 1; y < g; y++) level.setBlock(m.set(x, y, z), dirt, 2);
                    if (openLayer) level.setBlock(m.set(x, g, z), floor.canOcclude() ? floor : dirt, 2);
                    filled++;
                }
            }
        }
        if (filled > 0) CobbleRegions.LOG.debug("[Cobble Regions] chunk {}: {} street pit column(s) filled", cp, filled);
    }

    /** Air or a plant (nothing to stand on), never a fluid. */
    private static boolean open(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos p) {
        var st = level.getBlockState(p);
        return st.getFluidState().isEmpty() && (st.isAir() || st.canBeReplaced());
    }

    /** How far (blocks) round a building natural ground standing above its base is cut back, sloping 1 in 1 up from it. */
    static final int CUT = 4, CUT_MAX = 8;

    static boolean natural(net.minecraft.world.level.block.state.BlockState st) {
        return st.is(net.minecraft.tags.BlockTags.DIRT) || st.is(net.minecraft.tags.BlockTags.SAND) || st.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || st.is(net.minecraft.world.level.block.Blocks.GRAVEL) || st.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.SNOW)
                || st.is(net.minecraft.world.level.block.Blocks.CLAY) || st.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW);
    }

    /**
     * The other half of the aprons: natural ground that stands above a building's base just outside it is cut back, so no
     * bank covers its walls (a hillside village piece had the slope 3-8 blocks up its uphill wall): at distance d past its
     * edge the ground may reach base + d - 1. Only natural ground (and the plants on it) is removed, at most CUT_MAX blocks
     * deep (a cliff stays a cliff); never inside another piece, on a street, a road or water.
     */
    private void buildCuts(net.minecraft.world.level.WorldGenLevel level, int x0, int z0, net.minecraft.core.BlockPos.MutableBlockPos m) {
        List<int[]> near = new ArrayList<>();
        for (int[] f : foundations)   // pieces whose box bottom may be a cellar (most village houses) are left out
            if (!(f[2] < x0 - CUT || f[0] > x0 + 15 + CUT || f[3] < z0 - CUT || f[1] > z0 + 15 + CUT)) near.add(f);
        if (near.isEmpty()) return;
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        for (int x = x0; x <= x0 + 15; x++) for (int z = z0; z <= z0 + 15; z++) {
            int allowed = Integer.MAX_VALUE;
            boolean inside = false;
            for (int[] f : near) {
                int dx = Math.max(0, Math.max(f[0] - x, x - f[2])), dz = Math.max(0, Math.max(f[1] - z, z - f[3]));
                if (dx == 0 && dz == 0) { inside = true; break; }
                int d = Math.max(dx, dz);
                if (d > CUT || f[5] != 2) continue;
                allowed = Math.min(allowed, f[4] + d - 1);
            }
            if (inside || allowed == Integer.MAX_VALUE) continue;
            if (inStreets(x, z)) continue;
            Places.Column c = column(x, z);
            if (c.hasWater() || (c.road() != null && c.roadEdge() <= 1.5) || c.tunnel() != null && c.tunnelD() < tunnelHalfWidth(c.tunnel()) + 6) continue;
            // the ground top above the allowed level, natural all the way down to it
            int g = Integer.MIN_VALUE;
            boolean ok = true;
            for (int y = allowed + CUT_MAX + 1; y > allowed; y--) {
                m.set(x, y, z);
                var st = level.getBlockState(m);
                if (st.isAir() || (st.canBeReplaced() && st.getFluidState().isEmpty())) continue;
                if (st.is(net.minecraft.tags.BlockTags.LEAVES) || st.is(net.minecraft.tags.BlockTags.LOGS)) continue;
                if (!natural(st)) { ok = false; break; }
                if (g == Integer.MIN_VALUE) g = y;
            }
            if (!ok || g == Integer.MIN_VALUE) continue;
            m.set(x, allowed + CUT_MAX + 1, z);
            if (natural(level.getBlockState(m))) continue; // deeper than CUT_MAX: a cliff, left alone
            boolean grass = false;
            for (int y = g; y > allowed; y--) {
                m.set(x, y, z);
                var st = level.getBlockState(m);
                if (st.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) grass = true;
                if (natural(st) || (st.canBeReplaced() && st.getFluidState().isEmpty())) level.setBlock(m, air, 2);
            }
            m.set(x, allowed + 1, z);   // plants left floating on the old ground
            for (int y = allowed + 1; y <= g + 2; y++) { m.set(x, y, z); var st = level.getBlockState(m); if (st.canBeReplaced() && st.getFluidState().isEmpty() && !st.isAir()) level.setBlock(m, air, 2); }
            m.set(x, allowed, z);
            var top = level.getBlockState(m);
            if (top.is(net.minecraft.world.level.block.Blocks.DIRT) || (grass && top.is(net.minecraft.world.level.block.Blocks.STONE))) level.setBlock(m, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
    }

    /** How far (blocks) the ground round a building is raised to meet its base, sloping 1 in 2 back down. */
    static final int APRON = 10;

    /**
     * Ground round each building / village piece raised to its base, so the grass is flush with it instead of the building
     * standing on a dirt plinth: at distance d past its edge the ground rises to (base - (d - 1) / 2). Only air and plants
     * over natural ground are filled; never inside another piece, on a road, or over water.
     */
    private void buildAprons(net.minecraft.world.level.WorldGenLevel level, int x0, int z0, net.minecraft.core.BlockPos.MutableBlockPos m) {
        List<int[]> near = new ArrayList<>();
        for (int[] f : foundations)
            if (!(f[2] < x0 - APRON || f[0] > x0 + 15 + APRON || f[3] < z0 - APRON || f[1] > z0 + 15 + APRON)) near.add(f);
        if (near.isEmpty()) return;
        for (int x = x0; x <= x0 + 15; x++) for (int z = z0; z <= z0 + 15; z++) {
            int target = Integer.MIN_VALUE, insideBase = Integer.MIN_VALUE;
            for (int[] f : near) {
                int dx = Math.max(0, Math.max(f[0] - x, x - f[2])), dz = Math.max(0, Math.max(f[1] - z, z - f[3]));
                if (dx == 0 && dz == 0) { insideBase = Math.max(insideBase, f[4]); continue; }
                int d = Math.max(dx, dz);
                if (d > APRON) continue;
                target = Math.max(target, f[4] - (d - 1) / 2);
            }
            // Inside another building's box only if that building stands lower than this apron (a hand-made village's
            // boxes overlap a lot: skipping every covered column left Pallet's Center on a bare dirt plinth). Its own
            // blocks are never covered: the fill stops at anything that isn't natural ground.
            if (target == Integer.MIN_VALUE || target <= insideBase) continue;
            if (inStreets(x, z)) continue; // a village street keeps its own level
            Places.Column c = column(x, z);
            if (c.hasWater() || (c.road() != null && c.roadEdge() <= 1.5) || c.tunnel() != null && c.tunnelD() < tunnelHalfWidth(c.tunnel()) + 6) continue;
            // the natural ground top: first solid block down from above the target (plants and air skipped)
            int g = Integer.MIN_VALUE;
            net.minecraft.world.level.block.state.BlockState gs = null;
            for (int y = target + 4; y >= target - 24; y--) {
                m.set(x, y, z);
                var st = level.getBlockState(m);
                if (st.isAir() || st.canBeReplaced() || st.is(net.minecraft.tags.BlockTags.LEAVES) || st.is(net.minecraft.tags.BlockTags.FLOWERS)) continue;
                g = y; gs = st; break;
            }
            if (g == Integer.MIN_VALUE || g >= target || !gs.getFluidState().isEmpty()) continue;
            if (!(gs.is(net.minecraft.tags.BlockTags.DIRT) || gs.is(net.minecraft.tags.BlockTags.SAND) || gs.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                    || gs.is(net.minecraft.world.level.block.Blocks.GRAVEL) || gs.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK))) continue; // not natural ground
            var fill = gs.is(net.minecraft.tags.BlockTags.SAND) ? gs : net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
            var top = gs.is(net.minecraft.tags.BlockTags.SAND) ? gs : gs.is(net.minecraft.tags.BlockTags.DIRT) && !gs.is(net.minecraft.world.level.block.Blocks.DIRT) ? gs
                    : net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
            m.set(x, g, z);
            if (gs.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) level.setBlock(m, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
            for (int y = g + 1; y <= target; y++) {
                m.set(x, y, z);
                level.setBlock(m, y == target ? top : fill, 2);
            }
            m.set(x, target + 1, z);   // a plant that stood on the old ground is now buried; clear what's left above
            if (level.getBlockState(m).canBeReplaced() && !level.getBlockState(m).isAir()) level.setBlock(m, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Whether (x, z) lies on a recorded village street piece. */
    private boolean inStreets(int x, int z) {
        for (List<int[]> l : streets.values()) for (int[] b : l) if (x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3]) return true;
        return false;
    }

    private final Set<String> waystones = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public boolean hasWaystone(String town) { return waystones.contains(town); }

    /** Claims the town's single waystone; false if another chunk already placed it. */
    public boolean claimWaystone(String town) {
        if (!waystones.add(town)) return false;
        saveStreets();
        return true;
    }

    /** Street pieces of a village, as {minX, minZ, maxX, maxZ}. */
    public static List<int[]> streetBoxes(net.minecraft.world.level.levelgen.structure.StructureStart start) {
        List<int[]> boxes = new ArrayList<>();
        for (var pc : start.getPieces()) {
            if (!(pc instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pe)) continue;
            String n = PieceNames.of(pe.getElement());
            if (n.contains("/paths") || n.contains("/streets") || n.contains("/centers") || n.contains("street") || n.contains("town_center") || n.contains(":roads/") || n.contains("/roads/")) {
                var b = pc.getBoundingBox();
                boxes.add(new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ()});
            }
        }
        return boxes;
    }

    // ---------------------------------------------------------------- the town waystone at the Pokemon Center

    /** Town -> box {minX, minY, minZ, maxX, maxY, maxZ} of the Pokemon Center whose own waystone is the town's. */
    private final Map<String, int[]> centerKeep = new java.util.concurrent.ConcurrentHashMap<>();
    /** Town -> spots beside its Pokemon Center entrance (the Center has no waystone; CobbleRegions places one there). */
    private final Map<String, int[][]> centerSpots = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The town's Pokemon Center was found: either its own waystone is the town's (keepBox), or CobbleRegions places one at
     * the first workable spot beside its entrance (spots).
     */
    public void setCenter(String town, int[] keepBox, int[][] spots) {
        Places[] owner = new Places[1];
        Places.Town t = townNamed(town, owner);
        if (t == null) return;
        if (keepBox != null) {
            centerKeep.put(town, keepBox);
            waystones.add(town); // the Center brings it
        } else if (spots != null && spots.length > 0) {
            centerSpots.put(town, spots);
            t.centerSpots = spots;
        }
        saveStreets();
    }

    /** Town -> indices of its waystone candidate spots already tried (this session), for the last-resort base. */
    private final Map<String, Set<Integer>> triedSpots = new java.util.concurrent.ConcurrentHashMap<>();
    public void triedWaystoneSpot(String town, int i) { triedSpots.computeIfAbsent(town, k -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(i); }
    public boolean triedAllWaystoneSpots(String town, int n) { Set<Integer> t = triedSpots.get(town); return t != null && t.size() >= n; }

    /** Floating towns: deck platforms {minX, minZ, maxX, maxZ, deck y} under the buildings CobbleRegions set on the water. */
    private final Map<String, List<int[]>> decks = new java.util.concurrent.ConcurrentHashMap<>();
    public void addDeck(String town, int minX, int minZ, int maxX, int maxZ, int y) {
        decks.computeIfAbsent(town, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(new int[]{minX, minZ, maxX, maxZ, y});
        saveStreets();
    }
    public List<int[]> decks() {
        List<int[]> out = new ArrayList<>();
        for (List<int[]> l : decks.values()) out.addAll(l);
        return out;
    }

    /**
     * A structure template is about to place a waystone here: drop it if it stands in a town but not in that town's
     * Pokemon Center, so each town has one waystone, at its Center.
     */
    /**
     * Town waystones that came in a structure template (e.g. CCS's ccs:waystone pedestal at a Center): the template carries a
     * fixed waystone UUID, the same in every CCS town, so Waystones saw them all as one waystone and most towns had none of
     * their own. Their UUID is stripped as they are placed and each is registered as a new waystone at the end of its
     * chunk's features (Waystones.place).
     */
    private final Set<Long> templateWaystones = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public void addTemplateWaystone(net.minecraft.core.BlockPos p) { templateWaystones.add(p.asLong()); }
    public List<net.minecraft.core.BlockPos> takeTemplateWaystones(net.minecraft.world.level.ChunkPos cp) {
        List<net.minecraft.core.BlockPos> out = new ArrayList<>();
        for (Long l : templateWaystones) {
            net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.of(l);
            if ((p.getX() >> 4) == cp.x && (p.getZ() >> 4) == cp.z && templateWaystones.remove(l)) out.add(p);
        }
        return out;
    }

    public boolean dropTemplateWaystone(int x, int y, int z) {
        Places p = placesAt(x, z);
        if (p == null) return false;
        for (Places.Town t : p.towns) {
            if (Math.hypot(x - t.cx, z - t.cz) > t.radius + 48) continue; // the reach Waystones.nameFor gives a town
            int[] k = centerKeep.get(t.name);
            // Only x, z: a terrain-matching waystone piece (e.g. CCS's ccs:waystone) is placed at the ground under it, not at its
            // box's y, so a y test dropped the town's own waystone (Viridian had none).
            return k == null || x < k[0] - 2 || z < k[2] - 2 || x > k[3] + 2 || z > k[5] + 2;
        }
        return false;
    }

    private synchronized void saveStreets() {
        if (dataDir == null) return;
        try {
            java.nio.file.Files.writeString(dataDir.resolve("streets.json"), new com.google.gson.Gson().toJson(streets));
            java.nio.file.Files.writeString(dataDir.resolve("waystones.json"), new com.google.gson.Gson().toJson(new java.util.TreeSet<>(waystones)));
            java.nio.file.Files.writeString(dataDir.resolve("masks.json"), new com.google.gson.Gson().toJson(masks));
            java.nio.file.Files.writeString(dataDir.resolve("foundations.json"), new com.google.gson.Gson().toJson(foundations));
            java.nio.file.Files.writeString(dataDir.resolve("centers.json"), new com.google.gson.Gson().toJson(Map.of("keep", centerKeep, "spots", centerSpots, "decks", decks)));
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not save village streets: {}", e.toString());
        }
    }

    private final Map<Places.Town, Object[]> pendingMasks = new java.util.concurrent.ConcurrentHashMap<>();

    /** Masks read back from masks.json, applied once the terrain estimator exists (called when it is set). */
    @SuppressWarnings("unchecked")
    public void applyPendingMasks() {
        for (var e : pendingMasks.entrySet()) ((Places) e.getValue()[0]).setTownMask(e.getKey(), (List<int[]>) e.getValue()[1], false);
        if (!pendingMasks.isEmpty()) epoch++;
        pendingMasks.clear();
    }

    private void loadStreets() {
        if (dataDir == null) return;
        try {
            java.nio.file.Path w = dataDir.resolve("waystones.json");
            if (java.nio.file.Files.exists(w))
                for (var e : com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(w)).getAsJsonArray()) waystones.add(e.getAsString());
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read placed waystones: {}", e.toString());
        }
        try {
            java.nio.file.Path c = dataDir.resolve("centers.json");
            if (java.nio.file.Files.exists(c)) {
                var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(c)).getAsJsonObject();
                var g = new com.google.gson.Gson();
                if (o.has("keep")) for (var e : o.getAsJsonObject("keep").entrySet()) centerKeep.put(e.getKey(), g.fromJson(e.getValue(), int[].class));
                if (o.has("decks")) for (var e : o.getAsJsonObject("decks").entrySet())
                    decks.put(e.getKey(), new java.util.concurrent.CopyOnWriteArrayList<>(java.util.Arrays.asList(g.fromJson(e.getValue(), int[][].class))));
                if (o.has("spots")) for (var e : o.getAsJsonObject("spots").entrySet()) {
                    int[][] sp = g.fromJson(e.getValue(), int[][].class);
                    centerSpots.put(e.getKey(), sp);
                    Places.Town t = townNamed(e.getKey(), new Places[1]);
                    if (t != null) t.centerSpots = sp;
                }
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read Pokemon Center waystones: {}", e.toString());
        }
        try {
            java.nio.file.Path mf = dataDir.resolve("masks.json");
            if (java.nio.file.Files.exists(mf)) {
                var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(mf)).getAsJsonObject();
                var g = new com.google.gson.Gson();
                for (var e : o.entrySet()) {
                    Places[] owner = new Places[1];
                    Places.Town t = townNamed(e.getKey(), owner);
                    if (t == null || t.fixedMask) continue;
                    List<int[]> boxes = new ArrayList<>(java.util.Arrays.asList(g.fromJson(e.getValue(), int[][].class)));
                    masks.put(e.getKey(), boxes);
                    pendingMasks.put(t, new Object[]{owner[0], boxes}); // relief needs the terrain: applied when the estimator is set
                }
                epoch++;
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read town flattening masks: {}", e.toString());
        }
        try {
            java.nio.file.Path ff = dataDir.resolve("foundations.json");
            if (java.nio.file.Files.exists(ff))
                foundations.addAll(java.util.Arrays.asList(new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(ff), int[][].class)));
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read building foundations: {}", e.toString());
        }
        java.nio.file.Path f = dataDir.resolve("streets.json");
        if (!java.nio.file.Files.exists(f)) return;
        try {
            var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
            for (var e : o.entrySet()) {
                List<int[]> boxes = new ArrayList<>();
                for (var b : e.getValue().getAsJsonArray()) {
                    var a = b.getAsJsonArray();
                    boxes.add(new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()});
                }
                Places[] owner = new Places[1];
                Places.Town t = townNamed(e.getKey(), owner);
                if (t == null) continue;
                owner[0].connectTown(t, boxes);
                streets.put(e.getKey(), boxes);
            }
            epoch++;
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read village streets: {}", e.toString());
        }
    }

    /** Relief (blocks of cut or fill between the road's grade and the natural ground under the pad) that counts as flat. */
    public static final double PAD_FLAT = 3;
    /** The audit threshold: a route Center pad needing more than this is logged as steep. */
    public static final double PAD_RELIEF_MAX = 8;
    private boolean routePadsPlanned;

    /**
     * A levelled pad (for a Pokemon Center) near the middle of each land route of 400+ blocks, on dry land beside it.
     * Called once the terrain is known: the sites within 150 blocks of the middle (every 25 blocks, both sides) are scored
     * by how far the natural ground under the pad lies from the road's grade ({@link Places#padRelief}), and the flattest
     * is taken (the first one, from the middle outwards, within PAD_FLAT), so a Center doesn't stand on a big mound (R-05).
     */
    public synchronized void planRoutePads() {
        if (routePadsPlanned) return;
        routePadsPlanned = true;
        long t0 = System.nanoTime();
        int n = 0, steep = 0, fresh = 0;
        double worst = 0;
        // The picks are saved with the world (route-pads.json) the first time, so a restart reuses them instead of scoring
        // the sites again. A saved pick is used only while its route keeps the same length (the map unchanged).
        Map<String, double[]> saved = loadRoutePads();
        // every route's sites are scored in parallel (natural-height estimates are the cost), then the pads are added in
        // the routes' own order, so the result doesn't depend on the threads
        List<Object[]> jobs = new ArrayList<>();
        for (int pi = 0; pi < places.size(); pi++) {
            Places p = places.get(pi);
            for (int ri = 0; ri < p.roads.size(); ri++) {
                Places.Road r = p.roads.get(ri);
                if (r.length() < 400) continue;
                String key = pi + "/" + ri + "/" + r.name;
                double[] old = saved.get(key);
                boolean ok = old != null && old.length == 5 && Math.abs(old[4] - r.length()) < 0.5;
                jobs.add(new Object[]{p, r, ok ? java.util.Arrays.copyOf(old, 4) : null, key, ok});
            }
        }
        jobs.parallelStream().filter(j -> !(Boolean) j[4]).forEach(j -> j[2] = pickPadSite((Places) j[0], (Places.Road) j[1]));
        Map<String, double[]> out = new java.util.LinkedHashMap<>();
        for (Object[] j : jobs) {
            Places p = (Places) j[0];
            Places.Road r = (Places.Road) j[1];
            double[] pick = (double[]) j[2];   // s, side, relief, the old rule's site relief
            if (!(Boolean) j[4]) fresh++;
            if (pick == null) { out.put((String) j[3], new double[]{Double.NaN, 0, 0, 0, r.length()}); continue; }
            out.put((String) j[3], new double[]{pick[0], pick[1], pick[2], pick[3], r.length()});
            if (Double.isNaN(pick[0])) continue;   // saved: no valid site on this route
            double L = r.length();
            Places.Pad pad = p.addPad(r, pick[0], (int) pick[1]);
            r.padS = pick[0];
            double rel = pick[2];
            n++;
            worst = Math.max(worst, rel);
            if (rel > PAD_RELIEF_MAX) steep++;
            CobbleRegions.LOG.info("[Cobble Regions] {}: Pokemon Center pad at {} {} (s {} of {}; {} blocks of relief, the old rule's site {})", r.name,
                    (int) pad.x, (int) pad.z, (int) pick[0], (int) L, String.format("%.0f", rel), Double.isNaN(pick[3]) ? "not reached" : String.format("%.0f", pick[3]));
        }
        epoch++;
        if (fresh > 0) saveRoutePads(out);
        if (fresh > 0) CobbleRegions.LOG.info("[Cobble Regions] Center site checks {} ms, quick scores {} ms (thread time)", padCheckNs.get() / 1_000_000, padScoreNs.get() / 1_000_000);
        CobbleRegions.LOG.info("[Cobble Regions] Route Pokemon Center pads: {} placed ({} routes scored, {} from route-pads.json) in {} ms, worst relief {} blocks, {} over {}",
                n, fresh, jobs.size() - fresh, (System.nanoTime() - t0) / 1_000_000, String.format("%.0f", worst), steep, (int) PAD_RELIEF_MAX);
    }

    private Map<String, double[]> loadRoutePads() {
        Map<String, double[]> m = new HashMap<>();
        if (dataDir == null) return m;
        java.nio.file.Path f = dataDir.resolve("route-pads.json");
        if (!java.nio.file.Files.exists(f)) return m;
        try {
            var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
            for (var e : o.entrySet()) {
                var a = e.getValue().getAsJsonArray();
                double[] v = new double[a.size()];
                for (int i = 0; i < v.length; i++) v[i] = a.get(i).isJsonNull() ? Double.NaN : a.get(i).getAsDouble();
                m.put(e.getKey(), v);
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read route-pads.json, scoring the Center sites again: {}", e.toString());
            m.clear();
        }
        return m;
    }

    private void saveRoutePads(Map<String, double[]> picks) {
        if (dataDir == null) return;
        var o = new com.google.gson.JsonObject();
        for (var e : picks.entrySet()) {
            var a = new com.google.gson.JsonArray();
            for (double v : e.getValue()) { if (Double.isNaN(v)) a.add(com.google.gson.JsonNull.INSTANCE); else a.add(v); }
            o.add(e.getKey(), a);
        }
        try {
            java.nio.file.Files.createDirectories(dataDir);
            java.nio.file.Path f = dataDir.resolve("route-pads.json"), tmp = dataDir.resolve("route-pads.json.tmp");
            java.nio.file.Files.writeString(tmp, o.toString());
            java.nio.file.Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not save route-pads.json: {}", e.toString());
        }
    }

    /**
     * The flattest valid pad site on route r (see planRoutePads): {s, side, relief, relief at the old rule's site}, or null.
     * Sites go from the middle outwards. Each gets a quick look (centre and four rim points); one that looks flat gets the
     * full look at once and, if it is flat, wins (most routes stop at the first site or two). Otherwise the PAD_FULL best
     * quick scores get the full look and the flattest wins.
     */
    private double[] pickPadSite(Places p, Places.Road r) {
        double L = r.length();
        int first = (r.name.hashCode() & 1) == 0 ? 1 : -1;
        List<double[]> sites = new ArrayList<>();   // {s, side, quick score, ds}
        double midS = Double.NaN; int midSide = 0;
        double bestS = Double.NaN, best = Double.MAX_VALUE;
        int bestSide = 0;
        java.util.Set<Integer> fullDone = new java.util.HashSet<>();
        done:
        for (double ds : new double[]{0, 25, -25, 50, -50, 75, -75, 100, -100, 125, -125, 150, -150}) {
            double sAt = L / 2 + ds;
            for (int side : new int[]{first, -first}) {
                long t1 = System.nanoTime();
                boolean okSite = padSiteOk(p, r, sAt, side);
                padCheckNs.addAndGet(System.nanoTime() - t1);
                if (!okSite) continue;
                if (Double.isNaN(midS) && ds % 50 == 0) { midS = sAt; midSide = side; }   // the site the old rule took
                t1 = System.nanoTime();
                double q = p.padRelief(r, sAt, side, true);
                padScoreNs.addAndGet(System.nanoTime() - t1);
                if (Double.isNaN(q)) return new double[]{sAt, side, 0, Double.NaN};   // terrain unknown: the first good site, as before
                sites.add(new double[]{sAt, side, q + Math.abs(ds) / 100, ds});
                if (q <= PAD_FLAT) {
                    fullDone.add(sites.size() - 1);
                    double rel = p.padRelief(r, sAt, side, false);
                    if (rel + Math.abs(ds) / 100 < best) { best = rel + Math.abs(ds) / 100; bestS = sAt; bestSide = side; }
                    if (rel <= PAD_FLAT) break done;
                }
            }
        }
        if (sites.isEmpty()) return null;
        if (best - Math.abs(bestS - L / 2) / 100 > PAD_FLAT || Double.isNaN(bestS)) {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < sites.size(); i++) if (!fullDone.contains(i)) order.add(i);
            order.sort(java.util.Comparator.comparingDouble(i -> sites.get(i)[2]));
            for (int k = 0; k < Math.min(PAD_FULL, order.size()); k++) {
                double[] v = sites.get(order.get(k));
                double score = p.padRelief(r, v[0], (int) v[1], false) + Math.abs(v[3]) / 100;
                if (score < best) { best = score; bestS = v[0]; bestSide = (int) v[1]; }
            }
        }
        double mid = Double.isNaN(midS) ? Double.NaN : p.padRelief(r, midS, midSide, false);
        return new double[]{bestS, bestSide, best - Math.abs(bestS - L / 2) / 100, mid};
    }

    private final java.util.concurrent.atomic.AtomicLong padCheckNs = new java.util.concurrent.atomic.AtomicLong(), padScoreNs = new java.util.concurrent.atomic.AtomicLong();

    /** How many of a route's sites, best quick score first, get the full relief look. */
    private static final int PAD_FULL = 4;

    private boolean padSiteOk(Places p, Places.Road r, double sAt, int side) {
        double[] q = r.at(sAt);
        double off = r.halfWidthAt(sAt) + Places.PAD_OFFSET;
        double cx = q[0] - q[3] * side * off, cz = q[1] + q[2] * side * off;
        // the cheap tests (land mask, map token) for every point first: a full planned column costs milliseconds
        for (int k = -1; k < 8; k++) {
            double a = k * Math.PI / 4, rad = k < 0 ? 0 : Places.PAD_RADIUS + 4;
            double x = cx + Math.cos(a) * rad, z = cz + Math.sin(a) * rad;
            if (!mask.sample(x, z).isLand()) return false;
            if (!".".equals(p.token(x, z)) && !"R".equals(p.token(x, z))) return false;
        }
        Places.Column mid = p.column((int) q[0], (int) q[1]);
        if (mid.tunnel() != null || mid.hasWater()) return false;
        for (int k = -1; k < 8; k++) {
            double a = k * Math.PI / 4, rad = k < 0 ? 0 : Places.PAD_RADIUS + 4;
            double x = cx + Math.cos(a) * rad, z = cz + Math.sin(a) * rad;
            Places.Column c = p.column((int) x, (int) z);
            if (c.hasWater() || c.town() != null || c.tunnel() != null || c.cavern() != null) return false;
            if (c.road() != null && c.road() != r && c.roadEdge() < 4) return false;
        }
        return true;
    }

    /** Whether a structure's box touches a road or a roadside pad. */
    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ) {
        for (Places p : places)
            if (maxX >= p.lm.originX && maxZ >= p.lm.originZ && minX < p.lm.originX + (long) p.lm.cols * p.lm.cell && minZ < p.lm.originZ + (long) p.lm.rows * p.lm.cell
                    && p.touchesRoad(minX, minZ, maxX, maxZ, 2)) return true;
        return false;
    }

    /** Whether a structure's box (inclusive block coords) cuts into a cave-route tunnel or cavern, with `margin` blocks to spare. */
    public boolean touchesTunnel(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, double margin) {
        for (Places p : places)
            if (maxX >= p.lm.originX - margin && maxZ >= p.lm.originZ - margin && minX < p.lm.originX + (long) p.lm.cols * p.lm.cell + margin
                    && minZ < p.lm.originZ + (long) p.lm.rows * p.lm.cell + margin
                    && p.touchesTunnel(minX, minY, minZ, maxX, maxY, maxZ, margin)) return true;
        return false;
    }

    /** Horizontal distance to the nearest cave-route centreline or cavern (up to `max`). */
    public double caveRouteDistance(double x, double z, double max) {
        Places p = placesAt(x, z);
        return p == null ? max : p.caveRouteDistance(x, z, max);
    }

    private static final int CACHE = 1024;
    private final ThreadLocal<int[]> colEpoch = ThreadLocal.withInitial(() -> new int[]{-1});
    private final ThreadLocal<long[]> colKeys = ThreadLocal.withInitial(() -> { long[] a = new long[CACHE]; java.util.Arrays.fill(a, Long.MIN_VALUE); return a; });
    private final ThreadLocal<Places.Column[]> colVals = ThreadLocal.withInitial(() -> new Places.Column[CACHE]);
    private final ThreadLocal<int[]> fColEpoch = ThreadLocal.withInitial(() -> new int[]{-1});
    private final ThreadLocal<long[]> fColKeys = ThreadLocal.withInitial(() -> { long[] a = new long[CACHE]; java.util.Arrays.fill(a, Long.MIN_VALUE); return a; });
    private final ThreadLocal<Places.Column[]> fColVals = ThreadLocal.withInitial(() -> new Places.Column[CACHE]);

    /** Town/road/tunnel info for a block column, cached per thread (it's asked once per block during noise). */
    public Places.Column column(int x, int z) {
        if (places.isEmpty()) return Places.Column.NONE;
        // A village being laid out sees its town's tiles flat: those columns live in a cache of their own (never mixed with
        // the normal one). Bypassing the cache instead made layouts take minutes (Olivine, Cianwood).
        boolean forcing = FORCING.get();
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        int slot = (int) ((x * 31L + z) & (CACHE - 1));
        long[] keys = (forcing ? fColKeys : colKeys).get();
        Places.Column[] vals = (forcing ? fColVals : colVals).get();
        int[] ep = (forcing ? fColEpoch : colEpoch).get();
        if (ep[0] != epoch) { java.util.Arrays.fill(keys, Long.MIN_VALUE); ep[0] = epoch; }
        if (keys[slot] == key) return vals[slot];
        Places.Column c = Places.Column.NONE;
        for (Places p : places) if (p.covers(x, z)) { c = p.column(x, z); break; }
        keys[slot] = key;
        vals[slot] = c;
        return c;
    }

    public static double tunnelHalfWidth(Places.Tunnel t) { return t.halfWidth; }

    /** The places file covering a block position, or null. */
    public Places placesAt(double x, double z) {
        for (Places p : places) if (p.covers(x, z)) return p;
        return null;
    }

    /**
     * Random structures may not start on town, route, cave or landmark cells, except what that place's
     * "allow" list names. CobbleRegions's own placements bypass this.
     */
    public boolean bannedOnFeature(Holder<net.minecraft.world.level.levelgen.structure.Structure> h, ResourceLocation id, int x, int z) {
        return bannedOnFeature(h, id, x, z, false);
    }

    /**
     * As above; `underground` says the structure lives in the rock (see UndergroundPois.isUnderground). Those may
     * start on cave-route (C) and cave-entrance (E) tiles too: StructureMixin drops any whose pieces would cut
     * into the tunnel or a cavern. Town (T) and landmark (L) tiles stay fully banned.
     */
    public boolean bannedOnFeature(Holder<net.minecraft.world.level.levelgen.structure.Structure> h, ResourceLocation id, int x, int z, boolean underground) {
        if (!cities.isEmpty() && dev.cobbleregions.gen.Cities.at(this, x, z, 8) != null) return true; // a city and its suburb band: nothing random
        Places p = placesAt(x, z);
        if (p == null) return false;
        String tok = p.token(x, z);
        // Route tiles aren't banned as a whole: structures there are only refused if they touch the road
        // itself (see StructureMixin), so the countryside along a route stays as full as anywhere else.
        if (".".equals(tok) || "W".equals(tok) || "R".equals(tok)) return false;
        if (underground && ("C".equals(tok) || "E".equals(tok))) return false;
        Object owner = p.ownerAt(x, z);
        List<String> allow = owner instanceof Places.Town t ? t.allow : owner instanceof Places.Landmark l ? l.allow() : List.of();
        return !StructureRules.matchesAny(allow, h, id);
    }

    /** Whether a structure may spawn at random (before area rules): no random villages, no copies of placed legendaries. */
    /** A legendary/story/gym/league structure CobbleRegions places on the map (so random copies are banned). */
    public boolean isPlacedOnMap(ResourceLocation id) { return placedLegendaries.contains(id); }

        public boolean randomAllowed(Holder<net.minecraft.world.level.levelgen.structure.Structure> h, ResourceLocation id) {
        // A village in another set or untagged (Terralith's fortified_village, packs' own villages) is a village too:
        // the maintainer still saw "the special villages associated with cobbleverse spawn randomly around the world".
        if (!mask.cfg.randomVillages && (villageIds.contains(id) || h.is(net.minecraft.tags.StructureTags.VILLAGE)
                || id.getPath().substring(id.getPath().lastIndexOf('/') + 1).contains("village"))) return false;
        return !placedLegendaries.contains(id);
    }

    public Set<ResourceLocation> setMembers(ResourceLocation set) { return setMembers.getOrDefault(set, Set.of()); }

    static boolean isLegendary(String id, List<String> patterns) {
        for (String p : patterns) {
            String regex = java.util.regex.Pattern.quote(p).replace("*", "\\E.*\\Q");
            if (id.matches(regex)) return true;
        }
        return false;
    }

    public int forcedCount() { return forced.values().stream().mapToInt(List::size).sum(); }

    /** Pick the matrix biome for a column, unless the natural biome is one we keep (ocean, beach, river, cave...). */
    private final Map<Places.Town, java.util.Optional<Holder<Biome>>> townBiomes = new java.util.concurrent.ConcurrentHashMap<>();

    private Holder<Biome> townBiomeAt(int x, int z) {
        Places p = placesAt(x, z);
        if (p == null) return null;
        for (Places.Town t : p.towns) {
            double dx = x - t.cx, dz = z - t.cz, d = Math.hypot(dx, dz);
            if (d > t.radius + 70) continue;
            double a = Math.atan2(dz, dx), ph = (t.name.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2;
            double reach = t.radius + 40 + 10 * Math.sin(3 * a + ph) + 6 * Math.sin(5 * a + ph * 2.3);
            if (d > reach) continue;
            var h = townBiomes.computeIfAbsent(t, k -> java.util.Optional.ofNullable(townBiome(p, k)));
            if (h.isPresent()) return h.get();
        }
        return null;
    }

    /** The most common land biome among a town's tiles. */
    private Holder<Biome> townBiome(Places p, Places.Town t) {
        Map<String, Integer> count = new HashMap<>();
        for (int[] rc : t.cells) {
            var cell = p.lm.cellAtRC(rc[0], rc[1]);
            if (cell == null || cell.base().kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME) continue;
            count.merge(cell.base().biome(), 1, Integer::sum);
        }
        String best = null;
        int n = -1;
        for (var e : count.entrySet()) if (e.getValue() > n || (e.getValue() == n && e.getKey().compareTo(best) < 0)) { best = e.getKey(); n = e.getValue(); }
        return best == null ? null : biomes.get(best);
    }

    private final Map<String, Holder<Biome>> oceans = new HashMap<>();
    private record CaveArea(CobbleRegionsConfig.CaveBiome def, Holder<Biome> biome) {}
    private final List<CaveArea> caveAreas = new ArrayList<>();

    /** A CAVE_BIOMES biome here: inside its circle, between its minY and maxY and deep under the shaped ground; else null. */
    private Holder<Biome> caveBiomeAt(int x, int y, int z) {
        for (CaveArea a : caveAreas) {
            CobbleRegionsConfig.CaveBiome d = a.def();
            if (y < d.minY() || y > d.maxY()) continue;
            long dx = x - d.x(), dz = z - d.z();
            if (dx * dx + dz * dz > (long) d.radius() * d.radius()) continue;
            return deepUnderground(x, y, z) ? a.biome() : null;
        }
        return null;
    }
    private final Map<Long, float[]> coastTemps = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Every sea takes the climate of its nearest land: a warm sea off tropical Hoenn, a frozen one only next to genuinely
     * snowy land (Snowpoint's coast). Minecraft's own ocean temperature noise is random and can put icebergs and ice
     * beside a temperate or tropical coast, so it is replaced everywhere, between the regions too (blended between the
     * two nearest regions by distance). Temperatures are averaged over a wide radius so one cold tile can't flip a patch,
     * and change gradually: warm, lukewarm, ocean, cold; frozen only where most of the land nearby is snowy.
     */
    private Holder<Biome> climateOcean(WorldMask.Sample s, int x, int z, Holder<Biome> natural) {
        if (oceans.isEmpty() || places.isEmpty() || !natural.is(net.minecraft.tags.BiomeTags.IS_OCEAN)) return null;
        // Smooth: the sea climate on a 64-block grid, bilinear between grid points, read at a position moved by the same
        // warp and dither as land biome borders, so the borders between sea temperatures are natural curves.
        double[] w = mask.borderWarp(x, z);
        double gx = w[0] / 64 - 0.5, gz = w[1] / 64 - 0.5;
        int ix = (int) Math.floor(gx), iz = (int) Math.floor(gz);
        double fx = gx - ix, fz = gz - iz, t = 0, snowy = 0, wsum = 0;
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
            int nx = ix + a, nz = iz + b;
            long key = ((long) nx << 32) ^ (nz & 0xFFFFFFFFL);
            float[] tf = coastTemps.computeIfAbsent(key, k -> seaClimate(nx * 64 + 32, nz * 64 + 32));
            if (Float.isNaN(tf[0])) continue;
            double wt = (a == 0 ? 1 - fx : fx) * (b == 0 ? 1 - fz : fz);
            t += wt * tf[0]; snowy += wt * tf[1]; wsum += wt;
        }
        if (wsum <= 0) return null;
        t /= wsum; snowy /= wsum;
        boolean deep = natural.unwrapKey().map(kk -> kk.location().getPath().startsWith("deep_")).orElse(false);
        String id = t >= 0.95 ? (deep ? (oceans.containsKey("deep_warm_ocean") ? "deep_warm_ocean" : "deep_lukewarm_ocean") : "warm_ocean")
                : t >= 0.7 ? (deep ? "deep_lukewarm_ocean" : "lukewarm_ocean")
                : t >= 0.3 || snowy < 0.6 ? (deep ? "deep_ocean" : "ocean")
                : t >= 0.12 || snowy < 0.8 ? (deep ? "deep_cold_ocean" : "cold_ocean")
                : (deep ? "deep_frozen_ocean" : "frozen_ocean");
        return oceans.get(id);
    }

    /** {temperature, share of snowy land} of the sea at (x, z): every region's coastal land, weighted by distance. */
    private float[] seaClimate(int x, int z) {
        double wsum = 0, tsum = 0, ssum = 0;
        for (Places p : places) {
            Landmass lm = p.lm;
            double x0 = lm.originX, z0 = lm.originZ, x1 = x0 + (double) lm.cols * lm.cell, z1 = z0 + (double) lm.rows * lm.cell;
            double cx = Math.max(x0, Math.min(x1 - 1, x)), cz = Math.max(z0, Math.min(z1 - 1, z));
            float[] c = landClimate(lm, cx, cz);
            if (Float.isNaN(c[0])) continue;
            double w = 1 / Math.pow(Math.hypot(x - cx, z - cz) + 400, 2);
            wsum += w; tsum += w * c[0]; ssum += w * c[1];
        }
        return wsum == 0 ? new float[]{Float.NaN, 0} : new float[]{(float) (tsum / wsum), (float) (ssum / wsum)};
    }

    /** Average temperature and snowy share of the land within ~14 tiles of (x, z) (nearer tiles count more). */
    private float[] landClimate(Landmass lm, double x, double z) {
        int[] rc = lm.rowCol(x, z);
        double fr = (z - lm.originZ) / lm.cell - 0.5, fc = (x - lm.originX) / lm.cell - 0.5;   // exact position in tiles
        double sum = 0, snow = 0, n = 0;
        for (int R = 14, st = 1; R <= 56 && n == 0; R *= 2, st *= 2)   // widen until there is land (open sea far out)
        for (int dr = -R - st; dr <= R + st; dr += st) for (int dc = -R - st; dc <= R + st; dc += st) {
            int r = rc[0] + dr, c = rc[1] + dc;
            double dist = Math.hypot(r - fr, c - fc);
            if (dist > R) continue;
            Landmass.Cell cl = lm.cellAtRC(r, c);
            if (cl == null || cl.base().kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME) continue;
            Holder<Biome> b = biomes.get(cl.base().biome());
            if (b == null) continue;
            // nearer tiles count more, fading smoothly to nothing at the edge of the window (no jumps as it moves)
            double edge = 1 - dist / R, w = edge * edge / (1 + dist / 4);
            float bt = b.value().getBaseTemperature();
            sum += w * bt; snow += w * (bt <= 0.15f ? 1 : 0); n += w;
        }
        return n == 0 ? new float[]{Float.NaN, 0} : new float[]{(float) (sum / n), (float) (snow / n)};
    }

    /**
     * Cave biomes (lush caves, dripstone, deep dark) are chosen by depth below the ORIGINAL terrain. Where CobbleRegions
     * levels a town or cuts terrain down, the new surface can sit at a "cave" depth, so a cave biome would show on
     * the surface. They only count well below the actual (shaped) ground.
     */
    /**
     * The cave biome of the cave whose space this is (gen/CaveBiomes): in a chamber, side cavern, trail or grotto (by the
     * cave it belongs to), a cavern, or a cave route (and its entrance passage), from just under its floor to just over
     * its roof, and 6+ blocks under the ground so the surface keeps its own biome; else null.
     */
    private Holder<Biome> ownCaveBiome(int x, int y, int z) {
        if (dev.cobbleregions.gen.CaveBiomes.all().isEmpty()) return null;
        Places.Column c = column(x, z);
        if (c == Places.Column.NONE) return null;
        String name = null;
        if (c.hallOwner() != null && y >= c.hallFloor() - 6 && y <= c.hallTop() + 4) name = c.hallOwner();
        else if (c.cavern() != null && y >= c.cavernFloor() - 6 && y <= c.cavernTop() + 4) name = c.cavern().name;
        else if (c.tunnel() != null && c.tunnel().isCave() && c.tunnelD() < tunnelHalfWidth(c.tunnel()) + 4
                && y >= c.tunnelFloor() - 6 && y <= c.tunnelFloor() + 20) name = c.tunnel().name;
        Holder<Biome> h = dev.cobbleregions.gen.CaveBiomes.forPlace(name);
        return h != null && y < surfaceAt(x, z, c) - 6 ? h : null;
    }

    private double surfaceAt(int x, int z, Places.Column col) {
        if (col.flatW() >= 0.3) return col.flatH();
        Places p = placesAt(x, z);
        return p == null ? 63 : p.surfaceEstimate(x, z);
    }

    private boolean deepUnderground(int x, int y, int z) {
        Places.Column col = column(x, z);
        double surface;
        if (col.flatW() >= 0.3) surface = col.flatH();
        else {
            Places p = placesAt(x, z);
            surface = p == null ? 63 : p.surfaceEstimate(x, z);
        }
        return y < surface - 12;
    }

    /** The natural biome, except a natural sea takes its coast's climate (no stray cold or frozen ocean by the shore). */
    private Holder<Biome> seaOr(WorldMask.Sample s, int x, int z, Holder<Biome> natural) {
        if (!natural.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || s.vanilla() >= 0.5) return natural;
        Holder<Biome> sea = climateOcean(s, x, z, natural);
        return sea != null ? sea : natural;
    }

    public Holder<Biome> overrideBiome(int blockX, int blockY, int blockZ, Holder<Biome> natural) {
        if (sky != null && blockY >= sky.minY()) {
            SkyIslands.Island is = sky.at(blockX, blockZ);
            if (is != null && blockY >= is.lowestY() - 4) return skyBiomes.get(is.biome() % skyBiomes.size());
        }
        Holder<Biome> cave = ownCaveBiome(blockX, blockY, blockZ);   // a major cave's own biome (gen/CaveBiomes)
        if (cave != null) return cave;
        WorldMask.Sample s = mask.sample(blockX, blockZ);
        if (s.vanilla() < 0.5 && s.land() < 0.5) {
            Holder<Biome> sea = climateOcean(s, blockX, blockZ, natural);
            if (sea != null) return sea;
        }
        if (s.cell() == null || s.land() <= 0 || s.vanilla() >= 0.5) return seaOr(s, blockX, blockZ, natural);
        if (!caveAreas.isEmpty()) {   // cave biomes under game caves, deep underground only (the surface keeps its own)
            Holder<Biome> cb = caveBiomeAt(blockX, blockY, blockZ);
            if (cb != null) return cb;
        }
        // Around a town, one consistent biome (the town tiles' own), in a rounded, slightly wobbly area
        // reaching ~40 blocks past the town. The sea next to a town stays sea (handled above).
        Holder<Biome> cityB = dev.cobbleregions.gen.CityBiome.at(this, blockX, blockZ); // big cities: cobbleregions:city (gen/CityBiome)
        if (cityB != null) return natural.is(CAVE) && deepUnderground(blockX, blockY, blockZ) ? natural : cityB;
        Holder<Biome> tb = townBiomeAt(blockX, blockZ);
        if (tb != null) return natural.is(CAVE) && deepUnderground(blockX, blockY, blockZ) ? natural : tb;
        if (s.cell().base().kind() != CobbleRegionsConfig.LegendEntry.Kind.BIOME) return seaOr(s, blockX, blockZ, natural);
        // Inside a town the town's own ground biome always wins (no river or beach running through it),
        // so its village matches the town; only cave biomes underneath stay natural.
        Places.Column col = column(blockX, blockZ);
        boolean inTown = col.town() != null && col.flatW() >= 0.5;
        boolean deepCave = natural.is(CAVE) && deepUnderground(blockX, blockY, blockZ);
        if (inTown) {
            if (deepCave) return natural;
        } else if (col.river() != null && col.hasWater() && !deepCave) {
            // A CobbleRegions river's channel is river (frozen where its land is snowy); the land biome runs right up to it.
            Holder<Biome> land = biomes.get(s.cell().base().biome());
            float lt = land != null ? land.value().getBaseTemperature() : 0.5f;
            boolean snowy = land != null && lt <= 0.15f;
            // a warm river through tropical land (Terralith's warm river, where the world has it): the land round it on
            // average, not one tile (a hot steppe in cold northern Unova is not tropical)
            boolean warm = false;
            if (!snowy && lt >= 0.95f && oceans.containsKey("warm_river")) {
                int nx = Math.floorDiv(blockX, 64), nz = Math.floorDiv(blockZ, 64);
                float[] tf = coastTemps.computeIfAbsent(((long) nx << 32) ^ (nz & 0xFFFFFFFFL), k -> seaClimate(nx * 64 + 32, nz * 64 + 32));
                warm = !Float.isNaN(tf[0]) && tf[0] >= 0.95f;
            }
            Holder<Biome> rb = oceans.get(snowy ? "frozen_river" : warm ? "warm_river" : "river");
            if (rb != null) return rb;
        } else {
            for (Predicate<Holder<Biome>> k : keepNatural)
                if (k.test(natural) && (!natural.is(CAVE) || deepCave)) {
                    // natural sea along the shore takes the coast's climate too (no stray cold or frozen ocean)
                    if (natural.is(net.minecraft.tags.BiomeTags.IS_OCEAN)) { Holder<Biome> sea = climateOcean(s, blockX, blockZ, natural); if (sea != null) return sea; }
                    return natural;
                }
        }
        Holder<Biome> h = biomes.get(s.cell().base().biome());
        return h == null ? natural : h;
    }
}
