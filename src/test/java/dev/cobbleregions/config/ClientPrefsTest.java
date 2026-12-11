package dev.cobbleregions.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ClientPrefsTest {
    @Test
    void onUntilTurnedOff(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("config/cobbleregions-client.properties");
        assertTrue(ClientPrefs.startOnCobbleRegions(f));
        assertTrue(Files.exists(f));
        assertTrue(ClientPrefs.startOnCobbleRegions(f));
        Files.writeString(f, "startOnCobbleRegions = False ");
        assertFalse(ClientPrefs.startOnCobbleRegions(f));
    }
}
