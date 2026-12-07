package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Pad;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.world.Tunnel;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import dev.cobbleregions.world.PieceNames;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Waystones (Blay09's mod, part of COBBLEVERSE) in every town, named after the town.
 * <ul>
 *   <li>Placement: one waystone per town, at its Pokemon Center. COBBLEVERSE's (BCA) Center has a waystone of its
 *       own, and that one is the town's; a Center without one (Cobblemon, CTOV, Cities &amp; Structures) gets a
 *       CobbleRegions waystone right beside its entrance, at the end of the features stage. A town without a Center gets
 *       one beside the street nearest its centre. Other waystones villages bring are dropped (filterTemplate).</li>
 *   <li>Naming: listens to Waystones' GenerateWaystoneNameEvent. A waystone inside a town takes the town's
 *       name; a wild one near a route takes the route's name ("Route 29"); others keep their generated name.</li>
 * </ul>
 * Everything is by reflection, so CobbleRegions works without Waystones installed.
 */
public final class Waystones {

    private static final ResourceLocation BLOCK = ResourceLocation.fromNamespaceAndPath("waystones", "waystone");

    private Waystones() {}

    /** Registers the naming hook if Waystones (and Balm) are present. */
    private static boolean hooked;

    private static volatile net.minecraft.server.MinecraftServer server;

    public static synchronized void init(net.minecraft.server.MinecraftServer srv) {
        server = srv;
        if (hooked) return;
        hooked = true;
        hookInitialized();
        try {
            Class<?> event = Class.forName("net.blay09.mods.waystones.api.event.GenerateWaystoneNameEvent");
            Object events = Class.forName("net.blay09.mods.balm.api.Balm").getMethod("getEvents").invoke(null);
            Method getWaystone = event.getMethod("getWaystone");
            Method setName = event.getMethod("setName", Component.class);
            Method onEvent = events.getClass().getMethod("onEvent", Class.class, Consumer.class);
            Consumer<Object> handler = e -> {
                try {
                    Object w = getWaystone.invoke(e);
                    Object pos = w.getClass().getMethod("getPos").invoke(w);
                    if (!(pos instanceof BlockPos p)) return;
                    String name = nameFor(p);
                    if (name != null) setName.invoke(e, Component.literal(name));
                } catch (Exception ex) {
                    CobbleRegions.LOG.debug("[Cobble Regions] Waystone naming failed: {}", ex.toString());
                }
            };
            onEvent.invoke(events, event, handler);
            CobbleRegions.LOG.info("[Cobble Regions] Waystones found: town waystones will be named after their towns");
        } catch (ClassNotFoundException e) {
            // Waystones not installed
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not hook Waystones naming: {}", e.toString());
        }
    }

    /**
     * Names a waystone as soon as Waystones creates it (village waystones and CobbleRegions's own), so it is labelled
     * before anyone activates it. Waystones itself only picks a name on first activation.
     */
    private static void hookInitialized() {
        try {
            Class<?> event = Class.forName("net.blay09.mods.waystones.api.event.WaystoneInitializedEvent");
            Object events = Class.forName("net.blay09.mods.balm.api.Balm").getMethod("getEvents").invoke(null);
            Method getWaystone = event.getMethod("getWaystone");
            Method onEvent = events.getClass().getMethod("onEvent", Class.class, Consumer.class);
            Class<?> mutable = Class.forName("net.blay09.mods.waystones.api.MutableWaystone");
            Method setName = mutable.getMethod("setName", Component.class);
            Consumer<Object> handler = e -> {
                try {
                    Object w = getWaystone.invoke(e);
                    if (!mutable.isInstance(w)) return;
                    Object pos = w.getClass().getMethod("getPos").invoke(w);
                    if (!(pos instanceof BlockPos p)) return;
                    String name = nameFor(p);
                    if (name == null) return;
                    setName.invoke(w, Component.literal(name));
                    markDirty();
                } catch (Exception ex) {
                    CobbleRegions.LOG.debug("[Cobble Regions] Waystone naming on creation failed: {}", ex.toString());
                }
            };
            onEvent.invoke(events, event, handler);
        } catch (ClassNotFoundException e) {
            // Waystones not installed
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not hook Waystones creation: {}", e.toString());
        }
    }

    private static void markDirty() {
        try {
            if (server == null) return;
            Object mgr = Class.forName("net.blay09.mods.waystones.core.WaystoneManagerImpl")
                    .getMethod("get", net.minecraft.server.MinecraftServer.class).invoke(null, server);
            if (mgr instanceof net.minecraft.world.level.saveddata.SavedData sd) sd.setDirty();
        } catch (Exception ignored) {
        }
    }

    /** Town name if the position is in a town, route name if it's near a route, else null (keep Waystones' name). */
    public static String nameFor(BlockPos p) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null) return null;
        String cave = CAVE_NAMES.get(p.asLong());
        if (cave != null) return cave;
        Places pl = s.placesAt(p.getX(), p.getZ());
        if (pl == null) return null;
        for (Pad pad : pl.pads)
            if (!pad.gate && Math.hypot(p.getX() - pad.x, p.getZ() - pad.z) <= pad.radius + 24) return pad.road.name + " Pok\u00e9mon Center";
        Town best = null;
        double bestD = Double.MAX_VALUE;
        for (Town t : pl.towns) {
            double d = Math.hypot(p.getX() - t.cx, p.getZ() - t.cz) - t.radius;
            if (d < bestD) { bestD = d; best = t; }
        }
        if (best != null && bestD <= 48) return best.name;
        // Anything else (waystones that come with other structures out in the country): never a random
        // Pokemon city name - use the nearest route, else "<nearest town> Outskirts".
        Road r = pl.nearestRoad(p.getX(), p.getZ(), 400);
        if (r != null) return r.name;
        return best != null ? best.name + " Outskirts" : null;
    }

    /**
     * Places the town waystones whose spot falls in this chunk: beside the Pokemon Center's entrance when the Center has
     * no waystone of its own, else (a town without a Center) beside the street nearest the town centre.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object prop(BlockState st, String name) {
        Property p = st.getBlock().getStateDefinition().getProperty(name);
        return p == null ? null : st.getValue(p);
    }

    public static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        // Town waystones placed by a structure template in this chunk: registered as waystones of their own (and named).
        for (BlockPos p : s.takeTemplateWaystones(cp)) {
            Block b = level.getBlockState(p).getBlock();
            if (!isWaystone(BuiltInRegistries.BLOCK.getKey(b))) continue;
            register(level, p);
            CobbleRegions.LOG.info("[Cobble Regions] Town waystone from a template at {} {} {} registered as its own waystone ({})", p.getX(), p.getY(), p.getZ(), nameFor(p));
        }
        placeRouteCenters(s, level, cp);
        for (Places pl : s.places) for (Town t : pl.towns) {
            if (s.hasWaystone(t.name)) continue;
            int[][] centre = t.centerSpots;
            boolean beside = centre != null;
            int[][] spots = beside ? centre : t.waystoneSpots();
            if (spots == null) continue;
            int[] firstHere = null;
            for (int i = 0; i < spots.length; i++) {
                int[] sp = spots[i];
                if ((sp[0] >> 4) != cp.x || (sp[1] >> 4) != cp.z) continue;
                if (firstHere == null) firstHere = sp;
                s.triedWaystoneSpot(t.name, i);
                if (beside ? placeBeside(s, level, sp[0], sp[1], sp[3], facing(sp[2]), t.name)
                           : placeAt(s, level, sp[0], sp[1], facing(sp[2]), t.name)) break;
            }
            // Every candidate spot has now been tried and none worked (odd ground, a building in the way): the town
            // still gets its waystone, on a small stone base at the first spot in this chunk.
            if (firstHere != null && !s.hasWaystone(t.name) && s.triedAllWaystoneSpots(t.name, spots.length))
                placeOnBase(s, level, firstHere[0], firstHere[1], facing(firstHere[2]), t.name);
        }
    }

    /** Route Centers' waystones, beside their entrance (same rules as a town's, keyed "route:<route>"). */
    private static void placeRouteCenters(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (var e : s.routeCenterSpots().entrySet()) {
            String key = e.getKey();
            if (s.hasWaystone(key)) continue;
            int[][] spots = e.getValue();
            int[] firstHere = null;
            for (int i = 0; i < spots.length; i++) {
                int[] sp = spots[i];
                if ((sp[0] >> 4) != cp.x || (sp[1] >> 4) != cp.z) continue;
                if (firstHere == null) firstHere = sp;
                s.triedWaystoneSpot(key, i);
                if (placeBeside(s, level, sp[0], sp[1], sp[3], facing(sp[2]), key)) break;
            }
            if (firstHere != null && !s.hasWaystone(key) && s.triedAllWaystoneSpots(key, spots.length))
                placeOnBase(s, level, firstHere[0], firstHere[1], facing(firstHere[2]), key);
        }
    }

    /** Last resort: a stone-brick block on the surface at x, z with the waystone on top. */
    static boolean placeOnBase(CobbleRegionsState s, WorldGenLevel level, int x, int z, String facing, String key) {
        Block block = BuiltInRegistries.BLOCK.getOptional(BLOCK).orElse(null);
        if (block == null || !s.claimWaystone(key)) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int g = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        m.set(x, g, z);
        while (g > level.getMinBuildHeight() && (level.getBlockState(m).isAir() || RoadDecorator.isClutter(level.getBlockState(m)))) m.set(x, --g, z);
        m.set(x, g + 1, z);
        level.setBlock(m, Blocks.STONE_BRICKS.defaultBlockState(), 2);
        for (int k = 2; k <= 4; k++) {
            m.set(x, g + k, z);
            BlockState st = level.getBlockState(m);
            if (!st.isAir() && (RoadDecorator.isClutter(st) || st.is(BlockTags.LOGS))) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
        }
        put(level, block, x, g + 1, z, facing);
        CobbleRegions.LOG.info("[Cobble Regions] {}: waystone at {} {} {} (on a stone base: no other spot worked)", key, x, g + 2, z);
        return true;
    }

    /**
     * A waystone just outside a building's entrance whose doorstep is at about y: on the first solid, dry block from
     * y+1 down to y-4 with two free blocks above (paving, a deck or the street all count).
     */
    static boolean placeBeside(CobbleRegionsState s, WorldGenLevel level, int x, int z, int y, String facing, String key) {
        Block block = BuiltInRegistries.BLOCK.getOptional(BLOCK).orElse(null);
        if (block == null || s.hasWaystone(key)) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // The doorstep's level first; then the surface there (terrain-matched villages shift pieces up or down), if it is
        // within a few blocks of the doorstep.
        int surface = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        for (int g0 : new int[]{y + 1, surface}) {
            for (int g = g0; g >= g0 - 5; g--) {
                m.set(x, g, z);
                BlockState ground = level.getBlockState(m);
                if (ground.isAir() || RoadDecorator.isClutter(ground)) continue;
                if (!ground.getFluidState().isEmpty() || ground.getCollisionShape(level, m).isEmpty() || Math.abs(g - (y - 1)) > 6) break;
                boolean free = true;
                for (int k = 1; k <= 2; k++) {
                    m.set(x, g + k, z);
                    BlockState st = level.getBlockState(m);
                    if (!(st.isAir() || RoadDecorator.isClutter(st))) { free = false; break; }
                }
                if (!free) break;
                if (!s.claimWaystone(key)) return false;
                put(level, block, x, g, z, facing);
                CobbleRegions.LOG.info("[Cobble Regions] {}: waystone at {} {} {} (beside the Pokemon Center)", key, x, g + 1, z);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------- cave entrances

    /** Names of the cave-entrance waystones placed this run, by the lower block's position (read by nameFor). */
    private static final Map<Long, String> CAVE_NAMES = new ConcurrentHashMap<>();
    /** How far in from a cave mouth its waystone stands, and how far off the route's centreline. */
    private static final double CAVE_IN = 8, CAVE_SIDE = 2;

    /**
     * A waystone just inside each surface mouth of a cave route, beside the path: a route straight through a cave gets
     * one at each entrance, a cave with one entrance one (owner's ask, 2026-12-04). Named after the cave; with two
     * entrances, "<cave> North/South/East/West Entrance" by which side of the cave the mouth is on.
     */
    public static void placeCaves(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        Block block = BuiltInRegistries.BLOCK.getOptional(BLOCK).orElse(null);
        if (block == null) return;
        for (Places pl : s.places) for (Tunnel t : pl.tunnels) {
            if (!t.isCave() || t.length() < 3 * CAVE_IN) continue;
            boolean both = t.surfaceEnd(true) && t.surfaceEnd(false);
            for (boolean a : new boolean[]{true, false}) {
                if (!t.surfaceEnd(a)) continue;
                double[] in = t.pointAt(a ? CAVE_IN : t.length() - CAVE_IN);
                double dx = a ? in[2] : -in[2], dz = a ? in[3] : -in[3];   // into the cave
                double side = Math.min(CAVE_SIDE, Math.max(0, t.halfWidth() - 1.5));
                int x = (int) Math.floor(in[0] - dz * side), z = (int) Math.floor(in[1] + dx * side);
                if ((x >> 4) != cp.x || (z >> 4) != cp.z) continue;
                String key = "cave:" + t.name + (a ? ":a" : ":b");
                if (s.hasWaystone(key)) continue;
                Column c = s.column(x, z);
                if (c.tunnel() != t) continue;
                String cave = caveName(t.name);
                String name = both ? cave + " " + compass(-dx, -dz) + " Entrance" : cave;
                // facing the path: towards the centreline
                String facing = Math.abs(dz) > Math.abs(dx) ? (dz > 0 ? "west" : "east") : (dx > 0 ? "north" : "south");
                if (side == 0) facing = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "west" : "east") : (dz > 0 ? "north" : "south");
                placeOnFloor(s, level, block, x, z, (int) Math.floor(c.tunnelFloor()), facing, key, name);
            }
        }
    }

    /** "3–4 / Mt. Moon" → "Mt. Moon": the label's first part that isn't route numbers ("Route 207/208 Cave" if none). */
    static String caveName(String label) {
        String n = label.endsWith(" entrance") ? label.substring(0, label.length() - " entrance".length()) : label;
        for (String part : n.split(" / ")) if (part.chars().anyMatch(Character::isLetter)) return part.trim();
        return "Route " + n.trim() + " Cave";
    }

    private static String compass(double dx, double dz) {
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "East" : "West") : (dz > 0 ? "South" : "North");
    }

    /** On the route's floor near y: the first solid dry block from y+2 down to y-3 with two clear blocks above. */
    private static void placeOnFloor(CobbleRegionsState s, WorldGenLevel level, Block block, int x, int z, int y,
                                     String facing, String key, String name) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int g = y + 2; g >= y - 3; g--) {
            m.set(x, g, z);
            BlockState ground = level.getBlockState(m);
            if (ground.isAir() || RoadDecorator.isClutter(ground)) continue;
            if (!ground.getFluidState().isEmpty() || ground.getCollisionShape(level, m).isEmpty()) break;
            boolean free = true;
            for (int k = 1; k <= 2; k++) {
                m.set(x, g + k, z);
                BlockState st = level.getBlockState(m);
                if (!(st.isAir() || RoadDecorator.isClutter(st))) { free = false; break; }
            }
            if (!free) break;
            if (!s.claimWaystone(key)) return;
            CAVE_NAMES.put(BlockPos.asLong(x, g + 1, z), name);
            put(level, block, x, g, z, facing);
            CobbleRegions.LOG.info("[Cobble Regions] {}: waystone at {} {} {} ({})", key, x, g + 1, z, name);
            return;
        }
        CobbleRegions.LOG.warn("[Cobble Regions] {}: no floor for the cave waystone at {} ~{} {}", key, x, y, z);
    }

    private static void put(WorldGenLevel level, Block block, int x, int g, int z, String facing) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState lower = with(with(block.defaultBlockState(), "half", "lower"), "facing", facing);
        m.set(x, g + 1, z);
        level.setBlock(m, lower, 2);
        m.set(x, g + 2, z);
        level.setBlock(m, with(lower, "half", "upper"), 2);
        register(level, new BlockPos(x, g + 1, z));
    }

    /**
     * Registers a waystone set as a plain block the way Waystones' own worldgen does (initializeWaystone on the lower
     * half, initializeFromBase on the upper), so it is in the waystone list (and on BlueMap) at once rather than only
     * after its chunk is first loaded. Fires WaystoneInitializedEvent, which names it.
     */
    private static void register(WorldGenLevel level, BlockPos lowerPos) {
        try {
            Class<?> base = Class.forName("net.blay09.mods.waystones.block.entity.WaystoneBlockEntityBase");
            Class<?> origin = Class.forName("net.blay09.mods.waystones.api.WaystoneOrigin");
            Object lowerBe = level.getBlockEntity(lowerPos), upperBe = level.getBlockEntity(lowerPos.above());
            if (!base.isInstance(lowerBe)) {
                CobbleRegions.LOG.warn("[Cobble Regions] No waystone block entity at {}; it registers when first loaded", lowerPos);
                return;
            }
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object village = Enum.valueOf((Class) origin, "VILLAGE");
            base.getMethod("initializeWaystone", ServerLevelAccessor.class, net.minecraft.world.entity.LivingEntity.class, origin).invoke(lowerBe, level, null, village);
            if (base.isInstance(upperBe)) base.getMethod("initializeFromBase", base).invoke(upperBe, lowerBe);
        } catch (ClassNotFoundException e) {
            // Waystones not installed
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not register the waystone at {}: {}", lowerPos, e.toString());
        }
    }

    // ------------------------------------------------------------------------------------ the town's Pokemon Center


    private static final Map<ResourceLocation, Boolean> TEMPLATE_HAS_WAYSTONE = new ConcurrentHashMap<>();
    private static volatile List<Block> stones, doors;

    private static List<Block> blocks(java.util.function.BiPredicate<ResourceLocation, Block> want) {
        List<Block> out = new ArrayList<>();
        for (var e : BuiltInRegistries.BLOCK.entrySet()) if (want.test(e.getKey().location(), e.getValue())) out.add(e.getValue());
        return out;
    }

    private static boolean isWaystone(ResourceLocation k) {
        return k.getNamespace().equals("waystones") && k.getPath().endsWith("waystone");
    }

    /** Whether this template contains a waystone block (waystones:*waystone). */
    private static boolean hasWaystone(ResourceLocation id, StructureTemplateManager templates) {
        if (id == null || templates == null) return false;
        if (stones == null) stones = blocks((k, b) -> isWaystone(k));
        return TEMPLATE_HAS_WAYSTONE.computeIfAbsent(id, k -> {
            StructureTemplate t = templates.get(k).orElse(null);
            if (t == null) return false;
            for (Block b : stones) if (!t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), b).isEmpty()) return true;
            return false;
        });
    }

    /**
     * A town's village is final: find its Pokemon Center (a village piece, or a Center CobbleRegions inserted). If the Center
     * template has a waystone, that is the town's waystone; otherwise CobbleRegions places one right beside its entrance.
     * Without a Center the old street spot is used (Places.connectTown).
     */
    public static void recordCenter(CobbleRegionsState s, String label, Town town, StructureStart village, List<StructureStart> inserted,
                                    StructureTemplateManager templates) {
        record Cand(BoundingBox box, List<PoolElementStructurePiece> pieces) {}
        List<Cand> cands = new ArrayList<>();
        for (StructurePiece p : village.getPieces()) {
            if (!(p instanceof PoolElementStructurePiece pe)) continue;
            BoundingBox b = p.getBoundingBox();
            if (b.getXSpan() * b.getZSpan() >= 36 && dev.cobbleregions.world.PieceKinds.isCenter(PieceNames.of(pe.getElement()))) cands.add(new Cand(b, List.of(pe)));
        }
        for (StructureStart st : inserted) {
            List<PoolElementStructurePiece> ps = new ArrayList<>();
            boolean centre = false;
            for (StructurePiece p : st.getPieces()) if (p instanceof PoolElementStructurePiece pe) { ps.add(pe); centre |= dev.cobbleregions.world.PieceKinds.isCenter(PieceNames.of(pe.getElement())); }
            if (centre) cands.add(new Cand(st.getBoundingBox(), ps));
        }
        if (cands.isEmpty()) { // BCA villages: the Center is the building Nurse Joy stands in
            for (StructurePiece p : village.getPieces()) {
                if (!(p instanceof PoolElementStructurePiece pe) || !PieceNames.of(pe.getElement()).contains("nurse_joy")) continue;
                BlockPos joy = p.getBoundingBox().getCenter();
                StructurePiece home = null;
                for (StructurePiece q : village.getPieces()) {
                    BoundingBox b = q.getBoundingBox();
                    if (q == p || !(q instanceof PoolElementStructurePiece) || b.getXSpan() * b.getZSpan() < 36 || !b.isInside(joy)) continue;
                    if (home == null || b.getXSpan() * b.getZSpan() < home.getBoundingBox().getXSpan() * home.getBoundingBox().getZSpan()) home = q;
                }
                if (home != null) cands.add(new Cand(home.getBoundingBox(), List.of((PoolElementStructurePiece) home)));
            }
        }
        if (cands.isEmpty()) {
            // expected with vanilla villages (no Cobblemon / COBBLEVERSE / CCS): only worth a warning when Centers exist
            if (dev.cobbleregions.world.Availability.basicsPossible()) CobbleRegions.LOG.warn("[Cobble Regions] {}: no Pokemon Center found; the waystone goes beside a street", label);
            else CobbleRegions.LOG.debug("[Cobble Regions] {}: no Pokemon Center (vanilla village); the waystone goes beside a street", label);
            return;
        }
        cands.sort(java.util.Comparator.comparingDouble(c -> Math.hypot(c.box().getCenter().getX() - town.cx, c.box().getCenter().getZ() - town.cz)));
        // Waystone pieces of the village (a CCS Center's ccs:waystone, a Waystones / CTOV pedestal, ...).
        List<PoolElementStructurePiece> stonePieces = new ArrayList<>();
        for (StructurePiece p : village.getPieces())
            if (p instanceof PoolElementStructurePiece pe && hasWaystone(dev.cobbleregions.world.StructureReference.templateId(pe), templates)) stonePieces.add(pe);
        for (StructureStart st : inserted) for (StructurePiece p : st.getPieces())
            if (p instanceof PoolElementStructurePiece pe && hasWaystone(dev.cobbleregions.world.StructureReference.templateId(pe), templates)) stonePieces.add(pe);
        // The Center's waystone: in the Center's own template, else a waystone piece set in or against it (its pylon).
        for (Cand c : cands) {
            BoundingBox b = c.box();
            for (PoolElementStructurePiece pe : c.pieces()) {
                if (!hasWaystone(dev.cobbleregions.world.StructureReference.templateId(pe), templates)) continue;
                s.setCenter(label, new int[]{b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()}, null);
                CobbleRegions.LOG.info("[Cobble Regions] {}: the Pokemon Center's own waystone ({}) is the town waystone", label, dev.cobbleregions.world.StructureReference.templateId(pe));
                return;
            }
            for (PoolElementStructurePiece pe : stonePieces) {
                BoundingBox w = pe.getBoundingBox();
                if (c.pieces().contains(pe) || !w.intersects(b.inflatedBy(4))) continue;
                s.setCenter(label, new int[]{w.minX(), w.minY(), w.minZ(), w.maxX(), w.maxY(), w.maxZ()}, null);
                CobbleRegions.LOG.info("[Cobble Regions] {}: the Pokemon Center's waystone piece ({}) is the town waystone", label, dev.cobbleregions.world.StructureReference.templateId(pe));
                return;
            }
        }
        Cand c = cands.get(0);
        int[][] spots = entranceSpots(c.box(), c.pieces(), templates, CobbleRegionsState.streetBoxes(village), town.cx, town.cz);
        s.setCenter(label, null, spots);
        CobbleRegions.LOG.info("[Cobble Regions] {}: Pokemon Center {} has no waystone; CobbleRegions places one beside its entrance near {} {}", label,
                dev.cobbleregions.world.StructureReference.templateId(c.pieces().get(0)), spots[0][0], spots[0][1]);
    }

    /** {x, z, facing, doorstep y} spots just outside the Center's entrance, beside the doorway, best first. */
    /** A route's Center (gen/Centers): its waystone goes beside its entrance (the side nearest the road if it has no door). */
    public static void recordRouteCenter(CobbleRegionsState s, String key, StructureStart center, StructureTemplateManager templates, int roadX, int roadZ) {
        List<PoolElementStructurePiece> ps = new ArrayList<>();
        for (StructurePiece p : center.getPieces()) if (p instanceof PoolElementStructurePiece pe) ps.add(pe);
        if (ps.isEmpty()) return;
        BoundingBox box = BoundingBox.encapsulatingBoxes(ps.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        s.setCenterSpots(key, entranceSpots(box, ps, templates, List.of(), roadX, roadZ));
    }

    /** fx, fz: where an entrance without a door faces when there is no street (the town centre, the road). */
    private static int[][] entranceSpots(BoundingBox box, List<PoolElementStructurePiece> pieces, StructureTemplateManager templates, List<int[]> streets, double fx, double fz) {
        if (doors == null) doors = blocks((k, b) -> b instanceof DoorBlock);
        BlockPos door = null;
        double best = Double.MAX_VALUE;
        for (PoolElementStructurePiece pe : pieces) {
            ResourceLocation id = dev.cobbleregions.world.StructureReference.templateId(pe);
            StructureTemplate t = id == null || templates == null ? null : templates.get(id).orElse(null);
            if (t == null) continue;
            StructurePlaceSettings st = new StructurePlaceSettings().setRotation(pe.getRotation());
            for (Block d : doors) for (var info : t.filterBlocks(pe.getPosition(), st, d)) {
                if (info.state().hasProperty(DoorBlock.HALF) && info.state().getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
                BlockPos p = info.pos();
                double score = (p.getY() - box.minY()) * 4.0 + edgeDistance(box, p.getX(), p.getZ());
                if (score < best) { best = score; door = p; }
            }
        }
        int dir, along, y;
        if (door != null) {
            dir = nearestSide(box, door.getX(), door.getZ());
            along = dir == 0 || dir == 2 ? door.getX() : door.getZ();
            y = door.getY();
        } else { // no door (an open entrance): the side facing the nearest street, else the town centre
            dir = 0;
            double bd = Double.MAX_VALUE;
            for (int d = 0; d < 4; d++) {
                int[] mid = sideMid(box, d);
                double dd = Math.hypot(mid[0] - fx, mid[1] - fz) + 1e6;
                for (int[] sb : streets) {
                    double qx = Math.max(sb[0], Math.min(sb[2], mid[0])), qz = Math.max(sb[1], Math.min(sb[3], mid[1]));
                    double inside = qx >= box.minX() && qx <= box.maxX() && qz >= box.minZ() && qz <= box.maxZ() ? 1e5 : 0;
                    dd = Math.min(dd, Math.hypot(qx - mid[0], qz - mid[1]) + inside);
                }
                if (dd < bd) { bd = dd; dir = d; }
            }
            int[] mid = sideMid(box, dir);
            along = dir == 0 || dir == 2 ? mid[0] : mid[1];
            y = box.minY() + 1;
        }
        int lo = dir == 0 || dir == 2 ? box.minX() : box.minZ(), hi = dir == 0 || dir == 2 ? box.maxX() : box.maxZ();
        List<int[]> out = new ArrayList<>();
        for (int o : new int[]{1, 2, 3}) for (int sd : new int[]{2, -2, 3, -3, 4, -4}) {
            int a = Math.max(lo - 1, Math.min(hi + 1, along + sd));
            int x, z;
            switch (dir) {
                case 0 -> { x = a; z = box.minZ() - o; }
                case 1 -> { x = box.maxX() + o; z = a; }
                case 2 -> { x = a; z = box.maxZ() + o; }
                default -> { x = box.minX() - o; z = a; }
            }
            out.add(new int[]{x, z, dir, y});
        }
        return out.toArray(new int[0][]);
    }

    private static double edgeDistance(BoundingBox b, int x, int z) {
        return Math.min(Math.min(x - b.minX(), b.maxX() - x), Math.min(z - b.minZ(), b.maxZ() - z));
    }

    /** 0 = north (-Z), 1 = east, 2 = south, 3 = west: the box side nearest to x, z. */
    private static int nearestSide(BoundingBox b, int x, int z) {
        int[] d = {z - b.minZ(), b.maxX() - x, b.maxZ() - z, x - b.minX()};
        int best = 0;
        for (int i = 1; i < 4; i++) if (d[i] < d[best]) best = i;
        return best;
    }

    private static int[] sideMid(BoundingBox b, int dir) {
        int mx = (b.minX() + b.maxX()) / 2, mz = (b.minZ() + b.maxZ()) / 2;
        return switch (dir) { case 0 -> new int[]{mx, b.minZ()}; case 1 -> new int[]{b.maxX(), mz}; case 2 -> new int[]{mx, b.maxZ()}; default -> new int[]{b.minX(), mz}; };
    }

    /**
     * Structure template blocks about to be placed: a waystone in a town that isn't its Pokemon Center's is left out. The
     * decision is made once per placed piece, so both halves of a waystone go together; a small waystone piece (a
     * pedestal or pylon) is left out whole rather than standing empty, while a building keeps everything but the stone.
     */
    public static List<StructureTemplate.StructureBlockInfo> filterTemplate(ServerLevelAccessor level, List<StructureTemplate.StructureBlockInfo> infos) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || infos.isEmpty()) return infos;
        StructureTemplate.StructureBlockInfo stone = null;
        for (var info : infos) if (isWaystone(BuiltInRegistries.BLOCK.getKey(info.state().getBlock()))) { stone = info; break; }
        if (stone == null || level.getLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD) return infos;
        BlockPos at = stone.pos();
        if (!s.dropTemplateWaystone(at.getX(), at.getY(), at.getZ())) {
            // Kept: give it an identity of its own (the template's UUID is shared by every copy of the template).
            List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(infos.size());
            for (var info : infos) {
                if (isWaystone(BuiltInRegistries.BLOCK.getKey(info.state().getBlock())) && info.nbt() != null && info.nbt().contains("UUID")) {
                    var tag = info.nbt().copy();
                    tag.remove("UUID");
                    out.add(new StructureTemplate.StructureBlockInfo(info.pos(), info.state(), tag));
                    if ("lower".equals(String.valueOf(prop(info.state(), "half"))))
                        s.addTemplateWaystone(info.pos());
                } else out.add(info);
            }
            return out;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (var info : infos) {
            BlockPos p = info.pos();
            minX = Math.min(minX, p.getX()); minY = Math.min(minY, p.getY()); minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX()); maxY = Math.max(maxY, p.getY()); maxZ = Math.max(maxZ, p.getZ());
        }
        boolean pedestal = maxX - minX < 8 && maxY - minY < 8 && maxZ - minZ < 8;
        CobbleRegions.LOG.info("[Cobble Regions] Left out a village waystone {}at {} (the town's waystone is at its Pokemon Center)", pedestal ? "piece " : "", at);
        if (pedestal) return List.of();
        List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(infos.size());
        for (var info : infos) if (!isWaystone(BuiltInRegistries.BLOCK.getKey(info.state().getBlock()))) out.add(info);
        return out;
    }

    /**
     * Puts a waystone on natural open ground at x, z (facing "north"/"east"/...), once per key.
     * Returns true if it was placed.
     */
    public static boolean placeAt(CobbleRegionsState s, WorldGenLevel level, int x, int z, String facing, String key) {
        Block block = BuiltInRegistries.BLOCK.getOptional(BLOCK).orElse(null);
        if (block == null || s.hasWaystone(key)) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int g = RoadDecorator.ground(level, m, x, z, s.column(x, z).flatH());
        if (g == RoadDecorator.NONE) return false;
        m.set(x, g, z);
        BlockState ground = level.getBlockState(m);
        boolean natural = ground.is(dev.cobbleregions.world.Ground.NATURAL);
        if (!natural || !ground.getFluidState().isEmpty()) return false;
        for (int y = g + 1; y <= g + 2; y++) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (!(st.isAir() || RoadDecorator.isClutter(st))) return false;
        }
        if (!s.claimWaystone(key)) return false;
        put(level, block, x, g, z, facing);
        CobbleRegions.LOG.info("[Cobble Regions] {}: waystone at {} {} {}", key, x, g + 1, z);
        return true;
    }

    private static String facing(int dir) { return switch (dir) { case 0 -> "north"; case 1 -> "east"; case 2 -> "south"; default -> "west"; }; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState with(BlockState st, String prop, String value) {
        Property p = st.getBlock().getStateDefinition().getProperty(prop);
        if (p == null) return st;
        var v = p.getValue(value);
        return v.isPresent() ? st.setValue(p, (Comparable) v.get()) : st;
    }
}
