package dev.cobbleregions.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.cobbleregions.config.CobbleRegionsConfig.LegendEntry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** cobbleregions.json parsing (CobbleRegionsConfig.parse) and its regions (Region). */
class ConfigParsingTest {

    static CobbleRegionsConfig parse(String json) {
        return CobbleRegionsConfig.parse(JsonParser.parseString(json).getAsJsonObject());
    }

    static IllegalArgumentException fails(String json) {
        return assertThrows(IllegalArgumentException.class, () -> parse(json));
    }

    @Test
    void emptyConfigKeepsTheDefaults() {
        CobbleRegionsConfig d = new CobbleRegionsConfig(), c = parse("{}");
        assertTrue(c.enabled);
        assertEquals(d.oceanMin, c.oceanMin);
        assertEquals(d.coastWidth, c.coastWidth);
        assertTrue(c.landmasses.isEmpty());
        assertTrue(c.legend.isEmpty());
        assertTrue(c.structureRules.isEmpty());
    }

    @Test
    void landmassDefaultsAndFiles() {
        CobbleRegionsConfig c = parse("""
                {"landmasses": [
                  {"name": "kanto", "matrix": "kanto.txt", "originX": -6400, "originZ": -2320, "cellSize": 80, "spawn": true,
                   "features": "kanto.features.txt", "places": "kanto.places.json", "elevation": "kanto.elevation.txt"},
                  {"matrix": "b.txt"}
                ]}""");
        assertEquals(2, c.landmasses.size());
        var a = c.landmasses.get(0);
        assertEquals(new CobbleRegionsConfig.LandmassDef("kanto", "kanto.txt", -6400, -2320, 80, true,
                "kanto.features.txt", "kanto.places.json", "kanto.elevation.txt"), a);
        var b = c.landmasses.get(1);
        assertEquals("landmass1", b.name());   // unnamed: numbered by position
        assertEquals(64, b.cellSize());
        assertEquals(0, b.originX());
        assertFalse(b.spawn());
        assertNull(b.features());
        assertNull(b.elevation());
    }

    @Test
    void landmassNeedsAMatrixAndASaneCellSize() {
        assertTrue(fails("{\"landmasses\": [{\"name\": \"x\"}]}").getMessage().contains("matrix"));
        assertTrue(fails("{\"landmasses\": [{\"matrix\": \"m.txt\", \"cellSize\": 3}]}").getMessage().contains("cellSize"));
    }

    @Test
    void legendWordsAndObjects() {
        CobbleRegionsConfig c = parse("""
                {"legend": {
                  ".": "ocean", "~": "natural", "_": "vanilla",
                  "G": "minecraft:plains",
                  "M": {"biome": "minecraft:stony_peaks", "height": 0.9},
                  "H": {"biome": "minecraft:meadow", "height": 0.5},
                  "E": {"biome": "minecraft:jagged_peaks", "height": 0.95, "erosion": -0.3}
                }}""");
        assertSame(LegendEntry.OCEAN, c.legend.get("."));
        assertSame(LegendEntry.VANILLA, c.legend.get("_"));
        assertEquals(LegendEntry.Kind.NATURAL, c.legend.get("~").kind());
        LegendEntry g = c.legend.get("G");
        assertEquals(LegendEntry.Kind.BIOME, g.kind());
        assertEquals("minecraft:plains", g.biome());
        assertTrue(Double.isNaN(g.height()));
        assertTrue(Double.isNaN(g.erosion()));
        // a code at height 0.75 or more with no erosion of its own gets mountain erosion
        assertEquals(0.9, c.legend.get("M").height());
        assertEquals(-0.7, c.legend.get("M").erosion());
        assertTrue(Double.isNaN(c.legend.get("H").erosion()));
        assertEquals(-0.3, c.legend.get("E").erosion());
    }

    @Test
    void legendRejectsWhatIsNotABiome() {
        assertTrue(fails("{\"legend\": {\"G\": \"plains\"}}").getMessage().contains("not a biome id"));
        assertTrue(fails("{\"legend\": {\"G\": {\"height\": 0.3}}}").getMessage().contains("needs a \"biome\""));
    }

    @Test
    void oceanLimitsAreChecked() {
        CobbleRegionsConfig c = parse("{\"ocean\": {\"continentalness\": -0.5}}");
        assertEquals(-0.5, c.oceanMin);
        assertEquals(-0.5, c.oceanMax);
        assertEquals(-0.5, c.shallowMin);
        assertEquals(-0.5, c.shallowMax);
        assertTrue(fails("{\"ocean\": {\"min\": 0.1, \"max\": -0.1}}").getMessage().contains("ocean.min"));
        assertEquals(1, parse("{\"ocean\": {\"slopeWidth\": -5}}").slopeWidth);   // clamped to at least 1
    }

    @Test
    void structureCodesAndRules() {
        CobbleRegionsConfig c = parse("""
                {"structureCodes": {"V": "minecraft:village_plains", "P": ["cobbleverse:a", "cobbleverse:b"]},
                 "structureRules": [
                   {"deny": ["*"], "allow": "cobbleverse:*"},
                   {"area": "ocean", "deny": ["minecraft:ocean_ruin_cold"]},
                   {"area": {"minX": 0, "minZ": 0, "maxX": 100, "maxZ": 50}, "allow": ["minecraft:igloo"]}
                 ]}""");
        assertEquals(List.of("minecraft:village_plains"), c.structureCodes.get("V"));
        assertEquals(List.of("cobbleverse:a", "cobbleverse:b"), c.structureCodes.get("P"));
        assertEquals(3, c.structureRules.size());
        var r0 = c.structureRules.get(0);
        assertEquals("everywhere", r0.area().named());   // no area: everywhere
        assertEquals(List.of("cobbleverse:*"), r0.allow());
        assertEquals(List.of("*"), r0.deny());
        assertEquals("ocean", c.structureRules.get(1).area().named());
        assertEquals(List.of(), c.structureRules.get(1).allow());
        Region box = c.structureRules.get(2).area().region();
        assertNotNull(box);
        assertTrue(box.contains(50, 25));
        assertFalse(box.contains(50, 60));
    }

    @Test
    void lenientTrailingCommasAreSkipped() {
        JsonObject o = JsonParser.parseString("{\"keepNaturalBiomes\": [\"minecraft:river\", \"minecraft:beach\",]}").getAsJsonObject();
        CobbleRegionsConfig c = CobbleRegionsConfig.parse(o);
        assertEquals(List.of("minecraft:river", "minecraft:beach"), c.keepNaturalBiomes);
    }

    @Test
    void regionRectangleIsNormalisedAndBlends() {
        Region r = Region.parse(JsonParser.parseString("{\"minX\": 100, \"maxX\": 0, \"minZ\": 10, \"maxZ\": -10, \"blend\": 20}").getAsJsonObject());
        assertFalse(r.circle());
        assertEquals(0, r.minX());
        assertEquals(100, r.maxX());
        assertEquals(-10, r.minZ());
        assertEquals(1, r.weight(50, 0));
        assertEquals(0.5, r.weight(110, 0), 1e-9);   // halfway through the blend: smoothstep(0.5)
        assertEquals(0, r.weight(120, 0));
        assertEquals(5, r.outsideDistance(105, 0), 1e-9);
    }

    @Test
    void regionCircleByRadius() {
        Region r = Region.parse(JsonParser.parseString("{\"x\": 10, \"z\": 10, \"radius\": 5}").getAsJsonObject());
        assertTrue(r.circle());
        assertEquals(32, r.blend());   // the default soft edge
        assertTrue(r.contains(13, 14));
        assertFalse(r.contains(16, 10));
        assertEquals(5, r.outsideDistance(20, 10), 1e-9);
    }
}
