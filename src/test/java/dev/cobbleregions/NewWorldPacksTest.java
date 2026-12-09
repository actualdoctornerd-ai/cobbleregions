package dev.cobbleregions;

import dev.cobbleregions.CobbleRegions.NewWorldPacks;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Which datapacks a new Cobble Regions world switches on (CobbleRegions.NewWorldPacks, K-13). */
class NewWorldPacksTest {
    static final List<String> WORDS = List.of("johto", "hoenn", "sinnoh");
    static final List<String> AVAILABLE = List.of("vanilla", "fabric", "file/COBBLEVERSE-DP", "file/Terralith.zip",
            "file/COBBLEVERSE-Johto", "file/COBBLEVERSE-Hoenn", "file/COBBLEVERSE-Sinnoh", "file/other");

    @Test
    void levelTypeMatchesOnlyOurPreset() {
        assertTrue(NewWorldPacks.isRegionsLevelType("cobbleregions:cobble_regions"));
        assertTrue(NewWorldPacks.isRegionsLevelType(" CobbleRegions:Cobble_Regions "));
        assertFalse(NewWorldPacks.isRegionsLevelType("minecraft:normal"));
        assertFalse(NewWorldPacks.isRegionsLevelType("cobble_regions")); // vanilla reads this as minecraft:cobble_regions
        assertFalse(NewWorldPacks.isRegionsLevelType(null));
    }

    @Test
    void regionsWorldAddsRegionPacksAndPutsTerralithLast() {
        List<String> before = List.of("vanilla", "fabric", "file/COBBLEVERSE-DP");
        assertEquals(List.of("vanilla", "fabric", "file/COBBLEVERSE-DP", "file/COBBLEVERSE-Johto", "file/COBBLEVERSE-Hoenn",
                "file/COBBLEVERSE-Sinnoh", "file/Terralith.zip"), NewWorldPacks.withRegions(before, AVAILABLE, WORDS, true));
    }

    @Test
    void terralithAlreadyOnIsMovedAfterCobbleverse() {
        List<String> before = List.of("vanilla", "file/Terralith.zip", "file/COBBLEVERSE-DP");
        assertEquals(List.of("vanilla", "file/COBBLEVERSE-DP", "file/Terralith.zip"),
                NewWorldPacks.withRegions(before, AVAILABLE, List.of(), true));
    }

    @Test
    void terralithLeftAloneWhenNotRequired() {
        List<String> before = List.of("vanilla");
        assertEquals(List.of("vanilla", "file/COBBLEVERSE-Johto"), NewWorldPacks.withRegions(before, AVAILABLE, List.of("johto"), false));
    }

    @Test
    void nothingToAddKeepsTheSelection() {
        List<String> before = List.of("vanilla", "fabric");
        assertEquals(before, NewWorldPacks.withRegions(before, List.of("vanilla", "fabric"), WORDS, true));
    }

    @Test
    void changingBackRemovesOnlyWhatWasAdded() {
        List<String> before = List.of("vanilla", "file/other");
        List<String> on = NewWorldPacks.withRegions(before, AVAILABLE, WORDS, true);
        List<String> added = NewWorldPacks.added(before, on);
        assertEquals(List.of("file/COBBLEVERSE-Johto", "file/COBBLEVERSE-Hoenn", "file/COBBLEVERSE-Sinnoh", "file/Terralith.zip"), added);
        assertEquals(before, NewWorldPacks.withoutRegions(on, added));
    }

    @Test
    void serverMarkIsReadOnce() {
        NewWorldPacks.setServerRegionsWorld(true);
        assertTrue(NewWorldPacks.takeServerRegionsWorld());
        assertFalse(NewWorldPacks.takeServerRegionsWorld());
    }

    @Test
    void oursFindsRegionPacksAndTerralithInASelection() {
        List<String> enabled = List.of("vanilla", "file/COBBLEVERSE-DP", "file/COBBLEVERSE-Hoenn", "file/Terralith.zip");
        assertEquals(List.of("file/COBBLEVERSE-Hoenn", "file/Terralith.zip"), NewWorldPacks.ours(enabled, WORDS, true));
        assertEquals(List.of(), NewWorldPacks.ours(enabled, List.of(" "), false));
    }
}
