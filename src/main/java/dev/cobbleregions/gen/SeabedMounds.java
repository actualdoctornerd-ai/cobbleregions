package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ocean structures that StructureMixin moved down from their fixed height onto the deep seabed. The deep ocean floor
 * varies by 20-30 blocks under a monument's footprint, so a structure set at one height still stood on vanilla's
 * prismarine pillars or over open water on part of it. These starts get a beard ({@code BeardifierMixin}): the seabed
 * builds up under their pieces in a smooth mound, as vanilla does under a village, and is cleared inside their boxes.
 *
 * <p>Kept in {@code seabed.json} in the world's cobbleregions folder: a start is moved when it is created, and the chunks
 * round it may be shaped after a restart, which must still give them the mound.
 */
public final class SeabedMounds {
    private SeabedMounds() {}

    private static final Set<String> MOVED = ConcurrentHashMap.newKeySet();
    private static volatile Path loadedFrom;

    private static String key(Structure s, ChunkPos pos) {
        return BuiltInRegistries.STRUCTURE_TYPE.getKey(s.type()) + "@" + pos.x + "," + pos.z;
    }

    /** Records a start moved onto the seabed. */
    public static void add(Structure s, ChunkPos pos) {
        load();
        if (MOVED.add(key(s, pos))) save();
    }

    /** Whether any start has been moved in this world (so the beard needs to look at structures without terrain adaptation). */
    public static boolean any() {
        load();
        return !MOVED.isEmpty();
    }

    /** Whether this start was moved onto the seabed. */
    public static boolean moved(StructureStart start) {
        load();
        return !MOVED.isEmpty() && MOVED.contains(key(start.getStructure(), start.getChunkPos()));
    }

    /** Moves a piece up or down, and a monument building's rooms with it (they live inside the building piece). */
    public static void moveWithRooms(net.minecraft.world.level.levelgen.structure.StructurePiece p, int dy) {
        p.move(0, dy, 0);
        if (p instanceof dev.cobbleregions.mixin.MonumentBuildingAccessor a)
            for (net.minecraft.world.level.levelgen.structure.StructurePiece c : a.cobbleregions$children()) c.move(0, dy, 0);
    }

    private static void load() {
        Path dir = CobbleRegionsState.dataDir;
        if (dir == null || dir.equals(loadedFrom)) return;
        synchronized (SeabedMounds.class) {
            if (dir.equals(loadedFrom)) return;
            MOVED.clear();
            try {
                Path f = dir.resolve("seabed.json");
                if (Files.exists(f))
                    for (var e : com.google.gson.JsonParser.parseString(Files.readString(f)).getAsJsonArray()) MOVED.add(e.getAsString());
            } catch (Exception e) {
                CobbleRegions.LOG.warn("[Cobble Regions] Could not read seabed.json: {}", e.toString());
            }
            loadedFrom = dir;
        }
    }

    private static synchronized void save() {
        Path dir = CobbleRegionsState.dataDir;
        if (dir == null) return;
        try {
            Files.writeString(dir.resolve("seabed.json"), new com.google.gson.Gson().toJson(new TreeSet<>(MOVED)));
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not save seabed.json: {}", e.toString());
        }
    }
}
