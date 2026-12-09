package dev.cobbleregions.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import dev.cobbleregions.CobbleRegions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Where the config lives:
 * <ul>
 *   <li>The jar's built-in map ({@code cobbleregions_defaults/}: the Pokemon regions from regions/atlas, packed at build time).</li>
 *   <li>{@code config/cobbleregions/} - optional: your own template for NEW worlds (cobbleregions.json + matrix files). When it has a
 *       cobbleregions.json, it is used instead of the built-in map.</li>
 *   <li>{@code <world>/cobbleregions/} - the copy a world actually uses, made the first time the world starts.</li>
 * </ul>
 * Copying keeps old worlds stable when the template or the mod changes: changing the map under
 * already-generated chunks would leave hard seams. Worlds that already have terrain but no
 * CobbleRegions folder (created before the mod was installed) are left alone.
 */
public final class ConfigLoader {

    public static final String FILE = "cobbleregions.json";
    private static final String BUILT_IN = "/cobbleregions_defaults/";

    /**
     * SHA-256 of the example cobbleregions.json that earlier versions wrote into config/cobbleregions on first start. A config
     * folder still holding exactly that file was never the player's choice, so the built-in map is used instead.
     */
    private static final String OLD_EXAMPLE_SHA = "86fb0ad72cba530efef0a79bf938f3142c9fce588f68b5ab0c3295f3272c4ddb";

    /** newWorld: the config was just copied from the template, i.e. this world is being created now. */
    public record Loaded(CobbleRegionsConfig config, Path dir, boolean newWorld) {}

    /** The template's settings, for decisions made before a world exists (datapack selection). Never throws. */
    public static CobbleRegionsConfig template() {
        try {
            if (hasUserTemplate()) return CobbleRegionsConfig.parse(readJson(globalDir().resolve(FILE)).getAsJsonObject());
            try (InputStream in = builtIn(FILE)) {
                if (in == null) throw new IOException("the jar has no built-in " + FILE);
                return CobbleRegionsConfig.parse(readJson(in).getAsJsonObject());
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read the map template: {}", e.toString());
            return new CobbleRegionsConfig();
        }
    }

    public static Path globalDir() { return FabricLoader.getInstance().getConfigDir().resolve("cobbleregions"); }

    public static Path worldDir(MinecraftServer server) { return server.getWorldPath(LevelResource.ROOT).resolve("cobbleregions"); }

    /**
     * The world's map, or null where the mod leaves the world alone. regionsType: the world was made with the Cobble Regions
     * world type. A world of another type gets no map unless it already has a cobbleregions/ folder (made before the world
     * type existed, 2026-12-08).
     */
    public static Loaded load(MinecraftServer server, boolean regionsType) throws IOException {
        Path worldDir = worldDir(server);
        Path worldFile = worldDir.resolve(FILE);
        boolean newWorld = false;
        if (!Files.exists(worldFile) && !regionsType) {
            CobbleRegions.LOG.info("[Cobble Regions] Not a Cobble Regions world (pick the \"Cobble Regions\" world type when making one); leaving its generation alone.");
            return null;
        }
        if (!Files.exists(worldFile)) {
            if (hasTerrain(server)) {
                CobbleRegions.LOG.info("[Cobble Regions] This world already has terrain and no cobbleregions/ folder; leaving its generation alone.");
                return null;
            }
            if (hasUserTemplate()) {
                copyDir(globalDir(), worldDir);
                CobbleRegions.LOG.info("[Cobble Regions] New world: copied config/cobbleregions into {}", worldDir);
            } else {
                copyBuiltIn(worldDir);
                CobbleRegions.LOG.info("[Cobble Regions] New world: copied the built-in Pokemon regions map into {}", worldDir);
            }
            newWorld = true;
        }
        CobbleRegionsConfig cfg = CobbleRegionsConfig.parse(readJson(worldFile).getAsJsonObject());
        return cfg.enabled ? new Loaded(cfg, worldDir, newWorld) : null;
    }

    public static com.google.gson.JsonObject readPlaces(Path dir, String name) throws IOException {
        Path p = dir.resolve(name).normalize();
        if (!p.startsWith(dir.normalize())) throw new IOException("places path escapes the cobbleregions folder: " + name);
        return readJson(p).getAsJsonObject();
    }

    public static List<String> readMatrix(Path dir, String name) throws IOException {
        Path p = dir.resolve(name).normalize();
        if (!p.startsWith(dir.normalize())) throw new IOException("matrix path escapes the cobbleregions folder: " + name);
        return Files.readAllLines(p, StandardCharsets.UTF_8);
    }

    private static boolean hasTerrain(MinecraftServer server) throws IOException {
        Path region = server.getWorldPath(LevelResource.ROOT).resolve("region");
        if (!Files.isDirectory(region)) return false;
        try (Stream<Path> s = Files.list(region)) {
            return s.anyMatch(p -> p.toString().endsWith(".mca"));
        }
    }

    /**
     * Whether config/cobbleregions holds the player's own map (a cobbleregions.json that isn't the old auto-written example).
     * Nothing is written there any more: the built-in map is read from the jar, so it updates with the mod.
     */
    private static volatile boolean oldExampleLogged;

    public static boolean hasUserTemplate() {
        Path f = globalDir().resolve(FILE);
        if (!Files.isRegularFile(f)) return false;
        try {
            var md = java.security.MessageDigest.getInstance("SHA-256");
            String sha = java.util.HexFormat.of().formatHex(md.digest(Files.readAllBytes(f)));
            if (OLD_EXAMPLE_SHA.equals(sha)) {
                if (!oldExampleLogged) { oldExampleLogged = true; CobbleRegions.LOG.info("[Cobble Regions] {} is the old example map an earlier version wrote; using the built-in Pokemon regions instead"
                        + " (put your own cobbleregions.json there to override them)", f); }
                return false;
            }
        } catch (Exception e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not check {}: {}", f, e.toString());
        }
        return true;
    }

    /** Names of the built-in map's files (cobbleregions_defaults/index.txt, written at build time). */
    static List<String> builtInFiles() throws IOException {
        List<String> out = new ArrayList<>();
        try (InputStream in = builtIn("index.txt")) {
            if (in == null) throw new IOException("the jar has no built-in map index (cobbleregions_defaults/index.txt)");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String n = line.trim();
                // plain file names only
                if (!n.isEmpty() && !n.contains("/") && !n.contains("\\") && !n.contains("..")) out.add(n);
            }
        }
        return out;
    }

    private static InputStream builtIn(String name) { return ConfigLoader.class.getResourceAsStream(BUILT_IN + name); }

    private static void copyBuiltIn(Path to) throws IOException {
        Files.createDirectories(to);
        for (String f : builtInFiles()) {
            try (InputStream in = builtIn(f)) {
                if (in == null) throw new IOException("built-in map file missing from the jar: " + f);
                Files.copy(in, to.resolve(f), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static void copyDir(Path from, Path to) throws IOException {
        Files.createDirectories(to);
        try (Stream<Path> s = Files.list(from)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                if (Files.isRegularFile(p)) Files.copy(p, to.resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /** Lenient JSON: allows // and # comments and trailing commas. */
    private static JsonElement readJson(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            return readJson(r);
        }
    }

    private static JsonElement readJson(InputStream in) throws IOException {
        try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return readJson(r);
        }
    }

    private static JsonElement readJson(Reader r) {
        JsonReader jr = new JsonReader(r);
        jr.setLenient(true);
        return JsonParser.parseReader(jr);
    }
}
