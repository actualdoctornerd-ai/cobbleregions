package dev.cobbleregions.world;

import com.google.gson.JsonParser;
import dev.cobbleregions.config.CobbleRegionsConfig;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Sampling a parsed landmass (coast distance, cells, frame) and parsing the shipped atlases at both scales. */
class LandmassSamplingTest {

    static final CobbleRegionsConfig CFG = CobbleRegionsConfig.parse(JsonParser.parseString(
            "{\"legend\": {\"G\": \"minecraft:plains\", \"M\": {\"biome\": \"minecraft:stony_peaks\", \"height\": 0.9}}}").getAsJsonObject());

    /** A 3 x 3 island in a 7 x 7 matrix of 16-block cells, its corner at (100, 200). */
    static Landmass island() {
        return Landmass.parse(new CobbleRegionsConfig.LandmassDef("isle", "isle.txt", 100, 200, 16, true, null, null, null),
                List.of(".......", ".......", "..GGG..", "..GMG..", "..GGG..", ".......", "......."), CFG);
    }

    @Test
    void cellsByBlockPosition() {
        Landmass lm = island();
        assertNull(lm.cellAt(99, 250));                     // west of the matrix
        assertEquals("M", lm.cellAt(100 + 3 * 16 + 5, 200 + 3 * 16).token());
        assertEquals("G", lm.cellAt(100 + 2 * 16, 200 + 4 * 16 + 15).token());
        assertArrayEquals(new int[]{3, 2}, lm.rowCol(100 + 2 * 16 + 1, 200 + 3 * 16 + 1));
        assertArrayEquals(new int[]{-1, -1}, lm.rowCol(99, 199));
    }

    @Test
    void coastDistanceIsSignedAndGrowsInland() {
        Landmass lm = island();
        double centre = lm.sdfBlocks(lm.gu(100 + 3.5 * 16), lm.gv(200 + 3.5 * 16));
        double edge = lm.sdfBlocks(lm.gu(100 + 2.5 * 16), lm.gv(200 + 3.5 * 16));
        double sea = lm.sdfBlocks(lm.gu(100 + 0.5 * 16), lm.gv(200 + 0.5 * 16));
        assertTrue(centre > 0, "centre of the island is land: " + centre);
        assertTrue(centre > edge, "deeper inland than its edge tile: " + centre + " vs " + edge);
        assertTrue(sea < 0, "the matrix corner is sea: " + sea);
        // the middle cell's own coast distance: 2 tiles to the nearest sea tile, less half a tile, in blocks
        assertEquals(1.5 * 16, centre, 1e-9);
    }

    @Test
    void frameAndSpawn() {
        Landmass lm = island();
        assertTrue(lm.near(150, 250));
        assertEquals(0, lm.frameDistance(150, 250));
        assertTrue(lm.frameDistance(100000, 250) > 90000);
        // the spawn is the centre of the most inland land tile
        assertArrayEquals(new long[]{100 + 3 * 16 + 8, 200 + 3 * 16 + 8}, lm.spawnPoint());
    }

    @Test
    void smoothedCellsKeepStraightBordersAndTheMiddle() {
        Landmass lm = island();
        assertEquals("M", lm.cellSmoothed(100 + 3.5 * 16, 200 + 3.5 * 16, 6).token());
        assertSame(lm.cellAt(130, 230), lm.cellSmoothed(130, 230, 0));   // radius under 1: the plain cell
    }

    // ------------------------------------------------------------------------------------ the shipped atlases

    static List<Landmass> atlas(String dir) throws Exception {
        Path d = Path.of(dir);
        CobbleRegionsConfig cfg = CobbleRegionsConfig.parse(JsonParser.parseString(Files.readString(d.resolve("cobbleregions.json"), StandardCharsets.UTF_8)).getAsJsonObject());
        List<Landmass> out = new java.util.ArrayList<>();
        for (CobbleRegionsConfig.LandmassDef def : cfg.landmasses) {
            List<String> matrix = Files.readAllLines(d.resolve(def.matrix()), StandardCharsets.UTF_8);
            List<String> elevation = def.elevation() == null ? null : Files.readAllLines(d.resolve(def.elevation()), StandardCharsets.UTF_8);
            Landmass lm = Landmass.parse(def, matrix, cfg, elevation);
            long rows = matrix.stream().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#")).count();
            assertEquals(rows, lm.rows, def.name() + " rows");
            out.add(lm);
        }
        return out;
    }

    @Test
    void shippedAtlasesParseWithOneSpawn() throws Exception {
        for (String dir : new String[]{"regions/atlas", "regions/atlas-test"}) {
            List<Landmass> all = atlas(dir);
            assertFalse(all.isEmpty(), dir);
            assertEquals(1, all.stream().filter(l -> l.spawn).count(), dir + ": exactly one spawn landmass");
            for (Landmass lm : all) assertNotNull(lm.spawnPoint(), dir + " " + lm.name + " has land");
        }
    }

    /** Tile sizes as validateRegions reports them (tools/snapshot.py's validate.log, 2026-12-08). */
    @Test
    void normalAtlasSizesAndPalletTown() throws Exception {
        var byName = new java.util.HashMap<String, Landmass>();
        for (Landmass lm : atlas("regions/atlas")) byName.put(lm.name, lm);
        int[][] sizes = {{106, 58}, {82, 58}, {70, 70}, {76, 70}};
        String[] names = {"kanto_johto", "hoenn", "sinnoh", "unova"};
        for (int i = 0; i < names.length; i++) {
            Landmass lm = byName.get(names[i]);
            assertNotNull(lm, names[i]);
            assertEquals(sizes[i][0], lm.cols, names[i] + " cols");
            assertEquals(sizes[i][1], lm.rows, names[i] + " rows");
        }
        Landmass kj = byName.get("kanto_johto");
        assertEquals(-6400, kj.originX);
        assertEquals(-2320, kj.originZ);
        assertTrue(kj.spawn, "new worlds spawn on Kanto-Johto (Pallet Town)");
        Landmass.Cell pallet = kj.cellAt(-945, 580);   // AGENTS.md: Pallet Town is about -945, 580
        assertNotNull(pallet);
        assertTrue(pallet.isLand());
        assertTrue(kj.sdfBlocks(kj.gu(-945), kj.gv(580)) > 0);
    }
}
