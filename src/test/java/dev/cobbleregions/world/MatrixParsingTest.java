package dev.cobbleregions.world;

import com.google.gson.JsonParser;
import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.config.CobbleRegionsConfig.LegendEntry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Biome matrix and elevation map parsing (Landmass.parse). */
class MatrixParsingTest {

    static final CobbleRegionsConfig CFG = CobbleRegionsConfig.parse(JsonParser.parseString("""
            {"legend": {"G": "minecraft:plains", "F": "minecraft:forest", "🌲": "minecraft:taiga"},
             "structureCodes": {"V": ["minecraft:village_plains", "set:minecraft:villages"], "R": ["minecraft:ruined_portal"],
                                "T": ["#minecraft:village"], "W": ["cobbleverse:*"]}}""").getAsJsonObject());

    static CobbleRegionsConfig.LandmassDef def(int cell) {
        return new CobbleRegionsConfig.LandmassDef("test", "test.txt", 0, 0, cell, false, null, null, "test.elevation.txt");
    }

    static Landmass parse(List<String> matrix, List<String> elevation) {
        return Landmass.parse(def(16), matrix, CFG, elevation);
    }

    @Test
    void compactRowsAreOneCharacterPerCell() {
        Landmass lm = parse(List.of("# a comment", "", "G.F", "~_G"), null);
        assertEquals(2, lm.rows);
        assertEquals(3, lm.cols);
        assertEquals("G", lm.cellAtRC(0, 0).token());
        assertSame(LegendEntry.OCEAN, lm.cellAtRC(0, 1).base());
        assertEquals("minecraft:forest", lm.cellAtRC(0, 2).base().biome());
        assertEquals(LegendEntry.Kind.NATURAL, lm.cellAtRC(1, 0).base().kind());
        assertEquals(LegendEntry.Kind.VANILLA, lm.cellAtRC(1, 1).base().kind());
        assertNull(lm.cellAtRC(2, 0));
    }

    @Test
    void compactRowsReadWholeCodePoints() {
        Landmass lm = parse(List.of("G🌲G"), null);
        assertEquals(3, lm.cols);
        assertEquals("minecraft:taiga", lm.cellAtRC(0, 1).base().biome());
    }

    @Test
    void whitespaceRowsAndShortRowsPaddedWithOcean() {
        Landmass lm = parse(List.of("G  F G", "F"), null);
        assertEquals(3, lm.cols);
        assertEquals("F", lm.cellAtRC(1, 0).token());
        assertSame(LegendEntry.OCEAN, lm.cellAtRC(1, 2).base());
        assertTrue(lm.cellAtRC(0, 0).isLand());
        assertFalse(lm.cellAtRC(1, 1).isLand());
    }

    @Test
    void structureCodesForceAndDeny() {
        Landmass lm = parse(List.of("G&V&!R F&R"), null);
        Landmass.Cell c = lm.cellAtRC(0, 0);
        assertEquals("G&V&!R", c.token());
        assertSame(CFG.legend.get("G"), c.base());
        assertEquals(List.of(List.of("minecraft:village_plains", "set:minecraft:villages")), c.force());
        assertEquals(List.of("minecraft:ruined_portal"), c.deny());
        assertEquals(List.of(List.of("minecraft:ruined_portal")), lm.cellAtRC(0, 1).force());
        // forced cells are listed at their centres
        var forced = lm.forcedCells();
        assertEquals(2, forced.size());
        long[] first = forced.keySet().iterator().next();
        assertArrayEquals(new long[]{8, 8}, first);
    }

    @Test
    void unknownCodesAndWildcardPlacementsFail() {
        var e = assertThrows(IllegalArgumentException.class, () -> parse(List.of("GX"), null));
        assertTrue(e.getMessage().contains("unknown code 'X'"), e.getMessage());
        assertTrue(e.getMessage().contains("row 1 col 2"), e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> parse(List.of("G&Q G"), null));
        assertTrue(e.getMessage().contains("unknown structure code 'Q'"), e.getMessage());
        // (structure codes need the whitespace form: a compact row reads '&' as a cell of its own)
        // a tag or wildcard can be denied but not placed
        assertThrows(IllegalArgumentException.class, () -> parse(List.of("G&T G"), null));
        assertThrows(IllegalArgumentException.class, () -> parse(List.of("G&W G"), null));
        assertDoesNotThrow(() -> parse(List.of("G&!T G&!W"), null));
        assertThrows(IllegalArgumentException.class, () -> parse(List.of("# only a comment"), null));
    }

    @Test
    void elevationMapLevelsAndPlateaus() {
        // the elevation map wins over the legend: level 9 is CobbleRegionsConfig.elevationLevels[9]
        Landmass lm = parse(List.of("G G G G G", "G G G G G", "G G G G G"), List.of(". . . . .", ". 9p 9p 9p .", ". . . . ."));
        assertTrue(lm.hasPlateau());
        double[] p = lm.plateau(lm.gu(2 * 16 + 8), lm.gv(16 + 8));
        assertNotNull(p);
        assertEquals(1, p[0], 1e-9);
        double[] off = lm.plateau(lm.gu(2 * 16 + 8), lm.gv(-200));
        assertTrue(off == null || off[0] < 1e-9);
        Landmass flat = parse(List.of("GG", "GG"), List.of("12", "34"));
        assertFalse(flat.hasPlateau());
    }

    @Test
    void badElevationTokensFail() {
        var e = assertThrows(IllegalArgumentException.class, () -> parse(List.of("G G"), List.of("1 x")));
        assertTrue(e.getMessage().contains("'x'"), e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> parse(List.of("G G"), List.of("1 10")));
    }
}
