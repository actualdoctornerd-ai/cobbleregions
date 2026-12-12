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
    final StateBiomes biomeWork = new StateBiomes(this);
    final StreetRecords streetWork = new StreetRecords(this);
    final RoutePads routePadWork = new RoutePads(this);

    static volatile CobbleRegionsState current;

    /** Set while CobbleRegions itself places a forced structure, so deny rules don't block it. */
    public static final ThreadLocal<Boolean> FORCING = ThreadLocal.withInitial(() -> false);

    public final WorldMask mask;
    public final StructureRules structureRules;
    public final ChunkGenerator overworldGenerator;
    public final BiomeSource overworldBiomeSource;
    public final BlockPos spawn; // y is ignored
    public final SkyIslands sky; // null when sky islands are off
    public final NoiseGeneratorSettings overworldNoiseSettings; // null if the overworld isn't noise-based
    final List<Holder<Biome>> skyBiomes = new ArrayList<>();
    final Map<String, Holder<Biome>> biomes = new HashMap<>();
    final List<Predicate<Holder<Biome>>> keepNatural = new ArrayList<>();
    final Long2ObjectMap<List<Request>> forced = new Long2ObjectOpenHashMap<>();
    /**
     * How a landmark's structure is set after it is generated (see Landmark): keyed by request identity, filled
     * in the constructor and only read afterwards.
     */
    /** rotation: the turn (Rotation ordinal) the structure's first piece must have, re-rolled until it does; -1 any. */
    /** padY: the pad/street's first air block. For "pad", the bottom goes `depth` below it; for "entrance",
     * the solid entrance floor goes one plus `depth` blocks below it. */
    public record Placement(String anchor, int depth, List<String> without, boolean centre, int x, int z, int rotation, java.util.function.IntSupplier padY) {
        public Placement(String anchor, int depth, List<String> without, boolean centre, int x, int z, int rotation) { this(anchor, depth, without, centre, x, z, rotation, null); }
        public Placement(String anchor, int depth, List<String> without, boolean centre, int x, int z) { this(anchor, depth, without, centre, x, z, -1, null); }
    }
    final Map<Request, Placement> placements = new java.util.IdentityHashMap<>();
    public Placement placementOf(Request rq) { return placements.get(rq); }

    /** A route's Pokemon Center (gen/Centers): its entrance faces the road; its waystone is keyed waystoneKey. */
    public record CenterRequest(net.minecraft.core.Direction facing, String waystoneKey, int roadX, int roadZ, boolean red) {}
    final Map<Request, CenterRequest> centerRequests = new java.util.IdentityHashMap<>();
    public CenterRequest centerOf(Request rq) { return centerRequests.get(rq); }
    // kept from the constructor for the route Center requests, which are added once the terrain is known
    CobbleRegionsConfig requestCfg;
    Registry<?> requestStructs, requestSets;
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
    final Set<ResourceLocation> placedLegendaries = new java.util.HashSet<>();
    /** Every structure id the maps place (sites, gyms, story buildings...): left out of the extra small-structure rolls. */
    final Set<ResourceLocation> mapPlaced = new java.util.HashSet<>();
    /** Members of every structure set, for "set:" patterns. */
    final Map<ResourceLocation, Set<ResourceLocation>> setMembers = new HashMap<>();
    /** Every structure in the world's village structure set (minecraft:villages). */
    final Set<ResourceLocation> villageIds = new java.util.HashSet<>();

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
                "cold_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean", "river", "frozen_river", "beach", "snowy_beach"}) {
            var holder = biomeReg.getHolder(ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(id)));
            if (holder.isPresent() && possible.contains(holder.get())) oceans.put(id, holder.get());
        }
        // Terralith's deep warm sea, warm river (Hoenn's tropical water) and gravel beach (cool coasts), when the world has them; otherwise the
        // vanilla water biome is used (no fallback entry needed: the vanilla one is picked where these are missing).
        for (String id : new String[]{"deep_warm_ocean", "warm_river", "gravel_beach"}) {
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
        requestCfg = cfg; requestStructs = structReg; requestSets = setReg;
        for (Landmass lm : mask.landmasses) {
            for (var e : lm.forcedCells().entrySet()) {
                long[] p = e.getKey();
                for (List<String> options : e.getValue()) addRequest(new Request(lm.name + " cell", options, List.of()), p[0], p[1], cfg, structReg, setReg);
            }
            if (lm.places != null) {
                places.add(lm.places);
                List<dev.cobbleregions.gen.Cities.Plan> cityPlans = dev.cobbleregions.gen.Cities.planAll(lm.places);
                cities.addAll(cityPlans);
                for (Town t : lm.places.towns) {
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
                            cityOf.put(rq, t);
                            addRequest(rq, b.x, b.z, cfg, structReg, setReg);
                        }
                        continue;
                    }
                    addRequest(new Request(t.name, t.village, t.inserts, null, t.maxBuildings, t.require), (long) t.cx, (long) t.cz, cfg, structReg, setReg);
                }
                for (Landmark l : lm.places.landmarks) {
                    Request rq = new Request(l.name(), l.structure(), List.of());
                    Places lp = lm.places;
                    boolean guardianLake = l.anchor() == null && l.structure().stream().anyMatch(CobbleRegionsState::isGuardianLake);
                    String anchor = guardianLake ? "lake" : l.anchor() != null ? l.anchor() : "level";
                    Lake gl = guardianLake ? lp.guardianLake(l.x(), l.z()) : null;
                    java.util.function.IntSupplier referenceY = guardianLake
                            ? (gl != null && gl.radius > 0 ? () -> lp.lakeSurfaceAt(gl.cx, gl.cz) : () -> lp.lakeSurfaceAt(l.x(), l.z()))
                            : l.pad() == null ? null : () -> lp.landPadHeight(l.pad());
                    if (gl != null)   // the lake cleanup opens up the structure's own shore
                        gl.guardian = l.structure().stream().filter(CobbleRegionsState::isGuardianLake).findFirst().orElse(null);
                    if (guardianLake && gl == null)
                        CobbleRegions.LOG.warn("[Cobble Regions] {} is a lake guardian structure but no planned lake is near its atlas point; leaving its own height", l.name());
                    // No anchor: "level" keeps the structure's own depth but measures the ground over its whole footprint
                    // (Anchoring), so it no longer hangs off or digs into a slope from the one spot its own placement used.
                    // A lake guardian's pond is centred on its planned lake (round lakes), so its shore band lies inside the lake.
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
                for (Cavern cv : lm.places.caverns) {
                    if (cv.structure.isEmpty()) continue;
                    Places p = lm.places;
                    addRequest(new Request(cv.name, cv.structure, List.of(), () -> (int) Math.floor(p.cavernFloor(cv)) - cv.sink), (long) cv.cx, (long) cv.cz, cfg, structReg, setReg);
                }
                for (SideCavern sc : lm.places.sideCaverns) {   // the ruins on each side cavern's floor (C-04)
                    Places p = lm.places;
                    for (int i = 0; i < sc.ruins.size(); i++) {
                        double[] r = sc.ruins.get(i);
                        addRequest(new Request(sc.label + " ruin " + (i + 1), sc.ruinIds.get(i), List.of(), () -> (int) Math.floor(p.sideFloor(sc))),
                                (long) r[0], (long) r[1], cfg, structReg, setReg);
                    }
                }
                for (GridCave gc : lm.places.grids) for (int i = 0; i < gc.ruins.size(); i++) {   // a map-drawn cave's ruins (C-31)
                    GridCave.Ruin r = gc.ruins.get(i);
                    if (r.what().startsWith("template=")) continue;   // gen/GridCaves builds it
                    // its bottom layer is the ground it stands on
                    String[] what = r.what().split("@");   // id@sink: a dungeon dug that far under the floor
                    int sink = what.length > 1 ? Integer.parseInt(what[1]) : 0;
                    Request rq = new Request(gc.name + " ruin " + (i + 1), List.of(what[0]), List.of(), () -> gc.ruinY(r) - 1 - sink);
                    placements.put(rq, new Placement(null, 0, List.of(), true, (int) Math.floor(r.x()), (int) Math.floor(r.z()), r.wide() >= r.deep() ? 0 : 1));
                    addRequest(rq, (long) r.x(), (long) r.z(), cfg, structReg, setReg);
                }
                for (Trail tr : lm.places.trails) {   // a ruin in each natural cave's grottos (C-04)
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
        streetWork.loadStreets();
    }

    static boolean isGuardianLake(String id) {
        String s = id.toLowerCase(java.util.Locale.ROOT);
        return s.equals("legendarymonuments:lake_verity") || s.equals("legendarymonuments:lake_valor")
                || s.equals("legendarymonuments:lake_acuity");
    }

    public static CobbleRegionsState get() { return current; }
    public static void set(CobbleRegionsState s) { current = s; }

    static final TagKey<Biome> CAVE = TagKey.create(Registries.BIOME, ResourceLocation.parse("c:is_cave"));

    public static boolean isOverworld(Object generatorOrSource) {
        CobbleRegionsState s = current;
        return s != null && (generatorOrSource == s.overworldGenerator || generatorOrSource == s.overworldBiomeSource);
    }

    void addRequest(Request rq, long x, long z, CobbleRegionsConfig cfg, Registry<?> structReg, Registry<?> setReg) {
        boolean any = Availability.any(rq.options(), structReg, setReg);
        markPlaced(rq.options(), cfg, structReg);
        for (List<String> ins : rq.inserts()) markPlaced(ins, cfg, structReg);
        // buildings swapped into a town (gym, story buildings) whose mod/datapack isn't installed: the town goes without
        for (List<String> ins : rq.inserts()) if (!Availability.any(ins, structReg, setReg)) Availability.skip(rq.label() + " " + ins.get(0), ins);
        if (!any) Availability.skip(rq.label(), rq.options()); // its mod or datapack isn't installed: nothing is placed there
        else forced.computeIfAbsent(ChunkPos.asLong((int) Math.floorDiv(x, 16), (int) Math.floorDiv(z, 16)), k -> new ArrayList<>()).add(rq);
    }

    void markPlaced(List<String> options, CobbleRegionsConfig cfg, Registry<?> structReg) {
        for (String o : options) {
            if (o.startsWith("set:")) continue;
            ResourceLocation id = ResourceLocation.parse(o);
            if (!structReg.containsKey(id)) continue;
            mapPlaced.add(id);
            if (isLegendary(o, cfg.legendaryPatterns)) placedLegendaries.add(id);
        }
    }

    /** A city building's request -> its city. */
    private final Map<Request, Town> cityOf = new HashMap<>();
    public Town cityOf(Request rq) { return cityOf.get(rq); }

    /** Every chunk CobbleRegions places something in, with what it places there. */
    public Long2ObjectMap<List<Request>> allRequests() { return it.unimi.dsi.fastutil.longs.Long2ObjectMaps.unmodifiable(forced); }

    /**
     * T-13: where this mod places a structure, for explorer maps and /locate. Our gyms and landmarks stand where the
     * map puts them, not on their structure's random-spread grid, so the vanilla search never finds them and reads
     * chunks from disk out to its whole radius (a gym map froze the game for two minutes). Returns the placed chunk's
     * middle nearest `from` among the requests naming `id` (as a structure or a building swapped into a town), or null.
     * The league on the league link's sky island is found at the league its teleporter stands in.
     */
    public net.minecraft.core.BlockPos placedNear(ResourceLocation id, net.minecraft.core.BlockPos from) {
        String s = id.toString();
        var link = mask.cfg.leagueLink;
        if (link != null && link.has("remote") && link.has("local") && s.equals(link.getAsJsonObject("remote").get("template").getAsString()))
            s = link.getAsJsonObject("local").get("structure").getAsString();
        long best = Long.MAX_VALUE;
        net.minecraft.core.BlockPos at = null;
        for (var e : forced.long2ObjectEntrySet()) for (Request rq : e.getValue()) {
            boolean named = rq.options().contains(s);
            for (List<String> ins : rq.inserts()) named |= ins.contains(s);
            if (!named) continue;
            ChunkPos cp = new ChunkPos(e.getLongKey());
            long dx = cp.getMiddleBlockX() - from.getX(), dz = cp.getMiddleBlockZ() - from.getZ(), d = dx * dx + dz * dz;
            if (d < best) { best = d; at = new net.minecraft.core.BlockPos(cp.getMiddleBlockX(), from.getY(), cp.getMiddleBlockZ()); }
        }
        return at;
    }

    public List<Request> forcedAt(ChunkPos pos) {
        List<Request> l = forced.get(pos.toLong());
        return l == null ? List.of() : l;
    }

    // ---------------------------------------------------------------- towns, roads, caves

    // ---------------------------------------------------------------- village streets

    /** The world's cobbleregions folder (street layouts are saved there so connectors survive a restart). */
    public static volatile java.nio.file.Path dataDir;
    final Map<String, List<int[]>> streets = new java.util.concurrent.ConcurrentHashMap<>();
    static volatile int epoch; // bumped when streets arrive, so cached columns are recomputed

    Town townNamed(String name, Places[] owner) {
        for (Places p : places) for (Town t : p.towns) if (t.name.equals(name)) { owner[0] = p; return t; }
        return null;
    }

    /** The town with this name and the places file it belongs to ({town, places}), or null. */
    public Object[] town(String name) {
        Places[] owner = new Places[1];
        Town t = townNamed(name, owner);
        return t == null ? null : new Object[]{t, owner[0]};
    }

    public void recordStreets(String label, net.minecraft.world.level.levelgen.structure.StructureStart start, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates) { streetWork.recordStreets(label, start, templates); }

    public List<int[]> townBoxes(String town) { return streetWork.townBoxes(town); }
    public List<int[]> townStreets(String town) { return streetWork.townStreets(town); }

    /**
     * Town -> the boxes its village built (its pieces and the buildings swapped in), saved so they survive a restart. They
     * never change the ground (the town's plate does that, Places.townWeight); trees, piers and set pieces keep clear of them.
     */
    final Map<String, List<int[]>> layouts = new java.util.concurrent.ConcurrentHashMap<>();

    public void recordTownLayout(Town t, net.minecraft.world.level.levelgen.structure.StructureStart village, List<net.minecraft.world.level.levelgen.structure.StructureStart> inserted) { streetWork.recordTownLayout(t, village, inserted); }

    /** Buildings CobbleRegions swaps into towns: no tree may start under or right beside one. */
    final List<int[]> treeFree = new java.util.concurrent.CopyOnWriteArrayList<>();
    public void addTreeFree(int minX, int minZ, int maxX, int maxZ) { treeFree.add(new int[]{minX, minZ, maxX, maxZ}); }

    /**
     * Where no tree, huge mushroom, boulder or bamboo may start (FeatureGuard.denyStart): on or right beside a road; in a
     * city or its lane; under or beside a building swapped into a town; in a village's streets, plots or houses (a pale
     * oak with its creaking heart round Lavender, a cherry in Eterna) plus 3 blocks; on a landmark's level pad and inner
     * blend ring (the Mossdeep rocket's, the Lavaridge hot spring's); in or before a cave mouth (a canopy reaches ~4
     * blocks); on a cave route's floor open to the sky (a spruce stood 41 blocks into Underground Path 5-6's open cut,
     * C-02); in a route Pokemon Center's yard (about 5 blocks) or on a gatehouse's lot.
     */
    public boolean noTreeZone(int x, int z) {
        Column c = column(x, z);
        if (c.road() != null && c.roadEdge() <= 3.0) return true;
        if (!cities.isEmpty() && dev.cobbleregions.gen.Cities.blocksTree(this, x, z)) return true;
        for (int[] b : treeFree) if (x >= b[0] - 4 && x <= b[2] + 4 && z >= b[1] - 4 && z <= b[3] + 4) return true;
        if (c.town() != null) {
            var boxes = townBoxes(c.town().name);
            if (boxes != null) for (int[] b : boxes) if (x >= b[0] - 3 && x <= b[2] + 3 && z >= b[1] - 3 && z <= b[3] + 3) return true;
        }
        Places pl = placesAt(x, z);
        if (pl == null) return false;
        if (pl.nearLandPad(x, z, 12) || pl.nearCaveMouth(x, z, 4)) return true;
        for (var pad : pl.pads) if (Math.hypot(x - pad.x, z - pad.z) <= (pad.center() ? 13 : pad.radius)) return true;
        return false;
    }

    /** Whether a box has a corner or its middle in a map lake (L-02: nothing stands in a lake). */
    public boolean boxInLake(int minX, int minZ, int maxX, int maxZ) {
        int[][] pts = {{(minX + maxX) / 2, (minZ + maxZ) / 2}, {minX, minZ}, {maxX, minZ}, {minX, maxZ}, {maxX, maxZ}};
        for (int[] q : pts) {
            Places pl = placesAt(q[0], q[1]);
            if (pl != null && !pl.lakes.isEmpty() && pl.lakeInside(q[0], q[1]) > -4) return true;
        }
        return false;
    }

    /** The cave-route part of {@link #noTreeZone}, which needs the feature's height. */
    public boolean treeOnCaveRoute(net.minecraft.core.BlockPos origin) {
        Places pl = placesAt(origin.getX(), origin.getZ());
        return pl != null && pl.nearCaveRoute(origin, 4, 3, 12);
    }

    /**
     * Pieces of structures CobbleRegions places itself (buildings swapped into towns, landmarks set on the ground) whose
     * structure has no terrain adaptation of its own: vanilla's beard fits the ground to them (BeardifierMixin), raised
     * up to and cut back to their ground level, as round a village house. Piece box -> ground level (the entrance floor's
     * top, or the box bottom). Saved, since chunks generated after a restart still need it.
     */
    final Map<String, Integer> beards = new java.util.concurrent.ConcurrentHashMap<>();

    static String boxKey(net.minecraft.world.level.levelgen.structure.BoundingBox b) {
        return b.minX() + "," + b.minY() + "," + b.minZ() + "," + b.maxX() + "," + b.maxY() + "," + b.maxZ();
    }

    /** Give every piece of a placed start a beard to the ground level `groundY` (the first air block over the ground). */
    public void addBeard(net.minecraft.world.level.levelgen.structure.StructureStart start, int groundY) {
        for (var p : start.getPieces()) beards.put(boxKey(p.getBoundingBox()), groundY);
        streetWork.saveStreets();
    }

    public boolean anyBeards() { return !beards.isEmpty(); }

    /** The ground level a piece's beard fits to, or null if CobbleRegions gave it none. */
    public Integer beardGround(net.minecraft.world.level.levelgen.structure.BoundingBox b) { return beards.get(boxKey(b)); }

    final Set<String> waystones = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public boolean hasWaystone(String town) { return waystones.contains(town); }

    /** Claims the town's single waystone; false if another chunk already placed it. */
    public boolean claimWaystone(String town) {
        if (!waystones.add(town)) return false;
        streetWork.saveStreets();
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
    final Map<String, int[]> centerKeep = new java.util.concurrent.ConcurrentHashMap<>();
    /** Town -> spots beside its Pokemon Center entrance (the Center has no waystone; CobbleRegions places one there). */
    final Map<String, int[][]> centerSpots = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The town's Pokemon Center was found: either its own waystone is the town's (keepBox), or CobbleRegions places one at
     * the first workable spot beside its entrance (spots).
     */
    public void setCenter(String town, int[] keepBox, int[][] spots) {
        Places[] owner = new Places[1];
        Town t = townNamed(town, owner);
        if (t == null) return;
        if (keepBox != null) {
            centerKeep.put(town, keepBox);
            waystones.add(town); // the Center brings it
        } else if (spots != null && spots.length > 0) {
            centerSpots.put(town, spots);
            t.centerSpots = spots;
        }
        streetWork.saveStreets();
    }

    /** A route Center's waystone spots beside its entrance (key "route:<route>"), saved with the town ones. */
    public void setCenterSpots(String key, int[][] spots) {
        if (spots == null || spots.length == 0) return;
        centerSpots.put(key, spots);
        streetWork.saveStreets();
    }

    /** Route Centers' waystone spots, by key. */
    public Map<String, int[][]> routeCenterSpots() {
        Map<String, int[][]> out = new HashMap<>();
        for (var e : centerSpots.entrySet()) if (e.getKey().startsWith("route:")) out.put(e.getKey(), e.getValue());
        return out;
    }

    /** Town -> indices of its waystone candidate spots already tried (this session), for the last-resort base. */
    final Map<String, Set<Integer>> triedSpots = new java.util.concurrent.ConcurrentHashMap<>();
    public void triedWaystoneSpot(String town, int i) { triedSpots.computeIfAbsent(town, k -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(i); }
    public boolean triedAllWaystoneSpots(String town, int n) { Set<Integer> t = triedSpots.get(town); return t != null && t.size() >= n; }

    /** Floating towns: deck platforms {minX, minZ, maxX, maxZ, deck y} under the buildings CobbleRegions set on the water. */
    final Map<String, List<int[]>> decks = new java.util.concurrent.ConcurrentHashMap<>();
    public void addDeck(String town, int minX, int minZ, int maxX, int maxZ, int y) {
        decks.computeIfAbsent(town, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(new int[]{minX, minZ, maxX, maxZ, y});
        streetWork.saveStreets();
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
     * Town waystones that came in a structure template (e.g. a Center's own): the template carries a
     * fixed waystone UUID, the same in every copy, so Waystones saw them all as one waystone and most towns had none of
     * their own. Their UUID is stripped as they are placed and each is registered as a new waystone at the end of its
     * chunk's features (Waystones.place).
     */
    final Set<Long> templateWaystones = java.util.concurrent.ConcurrentHashMap.newKeySet();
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
        for (Town t : p.towns) {
            if (Math.hypot(x - t.cx, z - t.cz) > t.radius + 48) continue; // the reach Waystones.nameFor gives a town
            int[] k = centerKeep.get(t.name);
            // Only x, z: a terrain-matching waystone piece is placed at the ground under it, not at its
            // box's y, so a y test dropped the town's own waystone (Viridian had none).
            return k == null || x < k[0] - 2 || z < k[2] - 2 || x > k[3] + 2 || z > k[5] + 2;
        }
        return false;
    }



    boolean routePadsPlanned;

    public synchronized void planRoutePads() { routePadWork.planRoutePads(); }

    private volatile dev.cobbleregions.gen.HeightEstimator heights;

    /** Every road's heights, worked out in the background from the start: a chunk that needed one first waited for it (the
     *  server fell 36 and 68 seconds behind after the spawn, 2026-12-09). Roads nearest the origin first. */
    public void profileRoadsAhead(dev.cobbleregions.gen.HeightEstimator estimator) {
        heights = estimator;
        record Job(Places places, Road road, double far) {}
        List<Job> jobs = new ArrayList<>();
        for (Places p : places) for (Road r : p.roads) jobs.add(new Job(p, r, Math.hypot((r.minX + r.maxX) / 2, (r.minZ + r.maxZ) / 2)));
        jobs.sort(java.util.Comparator.comparingDouble(Job::far));
        var next = new java.util.concurrent.atomic.AtomicInteger();
        int n = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 3));
        var left = new java.util.concurrent.atomic.AtomicInteger(n);
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            Thread t = new Thread(() -> {
                for (int k; (k = next.getAndIncrement()) < jobs.size() && current == this; ) {
                    Job j = jobs.get(k);
                    try { j.places().profileWork.profile(j.road()); }
                    catch (RuntimeException e) { CobbleRegions.LOG.warn("[Cobble Regions] {}: not planned ahead", j.road().name, e); }
                }
                if (left.decrementAndGet() > 0) return;
                estimator.save();
                CobbleRegions.LOG.info("[Cobble Regions] {} roads planned in the background in {} ms", jobs.size(), (System.nanoTime() - t0) / 1_000_000);
            }, "Cobble Regions roads " + i);
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
    }

    /** Keeps the ground heights worked out so far with the world. */
    public void saveHeights() { dev.cobbleregions.gen.HeightEstimator e = heights; if (e != null) e.save(); }




    final java.util.concurrent.atomic.AtomicLong padCheckNs = new java.util.concurrent.atomic.AtomicLong(), padScoreNs = new java.util.concurrent.atomic.AtomicLong();



    /** Whether a structure's box touches a road or a roadside pad. */
    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ) { return touchesRoad(minX, minZ, maxX, maxZ, true); }

    /** touchesRoad; `pads`: whether a route Center's pad counts as road (not for the Center standing on it). */
    public boolean touchesRoad(int minX, int minZ, int maxX, int maxZ, boolean pads) {
        for (Places p : places)
            if (maxX >= p.lm.originX && maxZ >= p.lm.originZ && minX < p.lm.originX + (long) p.lm.cols * p.lm.cell && minZ < p.lm.originZ + (long) p.lm.rows * p.lm.cell
                    && p.touchesRoad(minX, minZ, maxX, maxZ, 2, pads)) return true;
        return false;
    }

    /** The middle {x, z} of the round cave of this name (its structure stands there), or null. */
    public int[] roundCaveMiddle(String name) {
        for (Places pl : places) for (Cavern cv : pl.caverns) if (cv.round > 0 && cv.name.equals(name)) return new int[]{(int) Math.floor(cv.cx), (int) Math.floor(cv.cz)};
        return null;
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

    static final int CACHE = 1024;
    final ThreadLocal<int[]> colEpoch = ThreadLocal.withInitial(() -> new int[]{-1});
    final ThreadLocal<long[]> colKeys = ThreadLocal.withInitial(() -> { long[] a = new long[CACHE]; java.util.Arrays.fill(a, Long.MIN_VALUE); return a; });
    final ThreadLocal<Column[]> colVals = ThreadLocal.withInitial(() -> new Column[CACHE]);
    final ThreadLocal<int[]> fColEpoch = ThreadLocal.withInitial(() -> new int[]{-1});
    final ThreadLocal<long[]> fColKeys = ThreadLocal.withInitial(() -> { long[] a = new long[CACHE]; java.util.Arrays.fill(a, Long.MIN_VALUE); return a; });
    final ThreadLocal<Column[]> fColVals = ThreadLocal.withInitial(() -> new Column[CACHE]);

    /** Town/road/tunnel info for a block column, cached per thread (it's asked once per block during noise). */
    public Column column(int x, int z) {
        if (places.isEmpty()) return Column.NONE;
        // A village being laid out sees its town's tiles flat: those columns live in a cache of their own (never mixed with
        // the normal one). Bypassing the cache instead made layouts take minutes (Olivine, Cianwood).
        boolean forcing = FORCING.get();
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        int slot = (int) ((x * 31L + z) & (CACHE - 1));
        long[] keys = (forcing ? fColKeys : colKeys).get();
        Column[] vals = (forcing ? fColVals : colVals).get();
        int[] ep = (forcing ? fColEpoch : colEpoch).get();
        if (ep[0] != epoch) { java.util.Arrays.fill(keys, Long.MIN_VALUE); ep[0] = epoch; }
        if (keys[slot] == key) return vals[slot];
        Column c = Column.NONE;
        for (Places p : places) if (p.covers(x, z)) { c = p.column(x, z); break; }
        keys[slot] = key;
        vals[slot] = c;
        return c;
    }

    public static double tunnelHalfWidth(Tunnel t) { return t.halfWidth; }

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
        List<String> allow = owner instanceof Town t ? t.allow : owner instanceof Landmark l ? l.allow() : List.of();
        return !StructureRules.matchesAny(allow, h, id);
    }

    /** Whether a structure may spawn at random (before area rules): no random villages, no copies of placed legendaries. */
    /** A legendary/story/gym/league structure CobbleRegions places on the map (so random copies are banned). */
    public boolean isPlacedOnMap(ResourceLocation id) { return placedLegendaries.contains(id); }

    /** Whether a map places this structure itself; its natural copies still spawn, but the extra rolls
     *  (gen/TownAssembly, gen/UndergroundPois) never add more of it. */
    public boolean placesOnMap(ResourceLocation id) { return mapPlaced.contains(id); }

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
    final Map<Town, java.util.Optional<Holder<Biome>>> townBiomes = new java.util.concurrent.ConcurrentHashMap<>();



    final Map<String, Holder<Biome>> oceans = new HashMap<>();
    record CaveArea(CobbleRegionsConfig.CaveBiome def, Holder<Biome> biome) {}
    final List<CaveArea> caveAreas = new ArrayList<>();

    final Map<Long, float[]> coastTemps = new java.util.concurrent.ConcurrentHashMap<>();








    public Holder<Biome> overrideBiome(int blockX, int blockY, int blockZ, Holder<Biome> natural) { return biomeWork.overrideBiome(blockX, blockY, blockZ, natural); }
}
