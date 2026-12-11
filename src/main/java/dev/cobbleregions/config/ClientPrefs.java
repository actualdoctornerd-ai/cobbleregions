package dev.cobbleregions.config;

import dev.cobbleregions.CobbleRegions;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** The player's own settings, apart from the map's: config/cobbleregions-client.properties, written the first time it is read. */
public final class ClientPrefs {
    private static final String KEY = "startOnCobbleRegions";

    private ClientPrefs() {}

    /** Whether the Create World screen starts with World Type on Cobble Regions. */
    public static boolean startOnCobbleRegions() { return startOnCobbleRegions(FabricLoader.getInstance().getConfigDir().resolve("cobbleregions-client.properties")); }

    static boolean startOnCobbleRegions(Path file) {
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "# Start the Create World screen with World Type on Cobble Regions, so its datapacks load only once.\n" + KEY + "=true\n");
                return true;
            }
            Properties p = new Properties();
            try (Reader in = Files.newBufferedReader(file)) { p.load(in); }
            return !p.getProperty(KEY, "true").trim().equalsIgnoreCase("false");
        } catch (IOException | IllegalArgumentException e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read {}: {}", file, e.toString());
            return true;
        }
    }
}
