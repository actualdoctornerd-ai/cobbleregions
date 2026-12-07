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

import static dev.cobbleregions.world.CobbleRegionsState.*;

/** Part of {@link CobbleRegionsState}: see the class comment there. */
public final class StreetRecords {
    private final CobbleRegionsState host;

    StreetRecords(CobbleRegionsState host) { this.host = host; }

    /** A town's village was just generated: remember its street pieces and join the routes to them. */
    public void recordStreets(String label, net.minecraft.world.level.levelgen.structure.StructureStart start,
                              net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates) {
        Places[] owner = new Places[1];
        Town t = host.townNamed(label, owner);
        if (t == null) return;
        List<int[]> boxes = streetBoxes(start);
        if (boxes.isEmpty()) return;
        owner[0].connectTown(t, boxes);
        epoch++;
        host.streets.put(label, boxes);
        saveStreets();
    }

    /** The boxes a town's village built on (pieces and inserted buildings), or null before it is laid out. */
    public List<int[]> townBoxes(String town) { return host.layouts.get(town); }

    /** A town's village street pieces, or an empty list. */
    public List<int[]> townStreets(String town) { return host.streets.getOrDefault(town, List.of()); }

    /** A town's village is final: remember what it built. */
    public void recordTownLayout(Town t, net.minecraft.world.level.levelgen.structure.StructureStart village,
                                 List<net.minecraft.world.level.levelgen.structure.StructureStart> inserted) {
        List<int[]> boxes = new ArrayList<>();
        List<net.minecraft.world.level.levelgen.structure.StructureStart> all = new ArrayList<>(inserted);
        all.add(0, village);
        for (var st : all) for (var pc : st.getPieces()) {
            var b = pc.getBoundingBox();
            if (b.getXSpan() * b.getZSpan() < 9) continue; // NPC spots and other markers
            boxes.add(new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ()});
        }
        if (boxes.isEmpty()) return;
        host.layouts.put(t.name, boxes);
        saveStreets();
    }

    synchronized void saveStreets() {
        if (dataDir == null) return;
        try {
            java.nio.file.Files.writeString(dataDir.resolve("streets.json"), new com.google.gson.Gson().toJson(host.streets));
            java.nio.file.Files.writeString(dataDir.resolve("waystones.json"), new com.google.gson.Gson().toJson(new java.util.TreeSet<>(host.waystones)));
            java.nio.file.Files.writeString(dataDir.resolve("town-layouts.json"), new com.google.gson.Gson().toJson(host.layouts));
            java.nio.file.Files.writeString(dataDir.resolve("beards.json"), new com.google.gson.Gson().toJson(host.beards));
            java.nio.file.Files.writeString(dataDir.resolve("tree-free.json"), new com.google.gson.Gson().toJson(host.treeFree));
            java.nio.file.Files.writeString(dataDir.resolve("centers.json"), new com.google.gson.Gson().toJson(Map.of("keep", host.centerKeep, "spots", host.centerSpots, "decks", host.decks)));
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not save village streets: {}", e.toString());
        }
    }

    void loadStreets() {
        if (dataDir == null) return;
        try {
            java.nio.file.Path w = dataDir.resolve("waystones.json");
            if (java.nio.file.Files.exists(w))
                for (var e : com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(w)).getAsJsonArray()) host.waystones.add(e.getAsString());
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read placed waystones: {}", e.toString());
        }
        try {
            java.nio.file.Path c = dataDir.resolve("centers.json");
            if (java.nio.file.Files.exists(c)) {
                var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(c)).getAsJsonObject();
                var g = new com.google.gson.Gson();
                if (o.has("keep")) for (var e : o.getAsJsonObject("keep").entrySet()) host.centerKeep.put(e.getKey(), g.fromJson(e.getValue(), int[].class));
                if (o.has("decks")) for (var e : o.getAsJsonObject("decks").entrySet())
                    host.decks.put(e.getKey(), new java.util.concurrent.CopyOnWriteArrayList<>(java.util.Arrays.asList(g.fromJson(e.getValue(), int[][].class))));
                if (o.has("spots")) for (var e : o.getAsJsonObject("spots").entrySet()) {
                    int[][] sp = g.fromJson(e.getValue(), int[][].class);
                    host.centerSpots.put(e.getKey(), sp);
                    Town t = host.townNamed(e.getKey(), new Places[1]);
                    if (t != null) t.centerSpots = sp;
                }
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read Pokemon Center waystones: {}", e.toString());
        }
        try {
            var g = new com.google.gson.Gson();
            java.nio.file.Path lf = dataDir.resolve("town-layouts.json");
            if (java.nio.file.Files.exists(lf))
                for (var e : com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(lf)).getAsJsonObject().entrySet())
                    host.layouts.put(e.getKey(), new ArrayList<>(java.util.Arrays.asList(g.fromJson(e.getValue(), int[][].class))));
            java.nio.file.Path bf = dataDir.resolve("beards.json");
            if (java.nio.file.Files.exists(bf))
                for (var e : com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(bf)).getAsJsonObject().entrySet())
                    host.beards.put(e.getKey(), e.getValue().getAsInt());
            java.nio.file.Path tf = dataDir.resolve("tree-free.json");
            if (java.nio.file.Files.exists(tf)) host.treeFree.addAll(java.util.Arrays.asList(g.fromJson(java.nio.file.Files.readString(tf), int[][].class)));
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read town layouts or beards: {}", e.toString());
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
                Town t = host.townNamed(e.getKey(), owner);
                if (t == null) continue;
                owner[0].connectTown(t, boxes);
                host.streets.put(e.getKey(), boxes);
            }
            epoch++;
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read village streets: {}", e.toString());
        }
    }
}
