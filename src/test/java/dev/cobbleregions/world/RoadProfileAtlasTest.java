package dev.cobbleregions.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.gen.HeightEstimator;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Every road's profile on the shipped atlases, over a synthetic terrain (no Minecraft world). */
class RoadProfileAtlasTest {

    /** DensityFunction's class setup reads Minecraft's registries. */
    @BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Rolling hills between about Y 66 and Y 124, the same everywhere: enough relief for spans, cuts and cave cover. */
    static final class Hills implements DensityFunction.SimpleFunction {
        static double height(int x, int z) {
            return 66 + 50 * (0.5 + 0.5 * Math.sin(x / 410.0) * Math.cos(z / 330.0)) + 8 * Math.sin(x / 53.0 + z / 71.0);
        }
        @Override public double compute(FunctionContext c) { return height(c.blockX(), c.blockZ()) - c.blockY(); }
        @Override public double minValue() { return -400; }
        @Override public double maxValue() { return 400; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return null; }
    }

    /** Every landmass of an atlas folder with its places, the terrain set to Hills. */
    static List<Places> load(String dir) throws Exception {
        Path d = Path.of(dir);
        CobbleRegionsConfig cfg = CobbleRegionsConfig.parse(json(d.resolve("cobbleregions.json")));
        List<Places> out = new ArrayList<>();
        for (CobbleRegionsConfig.LandmassDef def : cfg.landmasses) {
            List<String> matrix = Files.readAllLines(d.resolve(def.matrix()), StandardCharsets.UTF_8);
            List<String> elevation = def.elevation() == null ? null : Files.readAllLines(d.resolve(def.elevation()), StandardCharsets.UTF_8);
            Landmass lm = Landmass.parse(def, matrix, cfg, elevation);
            Places p = new Places(lm, Files.readAllLines(d.resolve(def.features()), StandardCharsets.UTF_8), json(d.resolve(def.places())), def.features(), def.places());
            lm.places = p;
            p.setEstimator(new HeightEstimator(new Hills(), 63, -64, 320));
            out.add(p);
        }
        return out;
    }

    static JsonObject json(Path p) throws Exception {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            JsonReader jr = new JsonReader(r);
            jr.setLenient(true);
            return JsonParser.parseReader(jr).getAsJsonObject();
        }
    }

    /**
     * R-11: profiling a road never loops back into itself. On the test atlas Route 42 passes over Mt. Mortar's cavern,
     * where its own cave route ends: its profile read the cavern's floor, which read the roads over the cavern, Route 42
     * among them (StackOverflowError). Sinnoh's Route 206 / Cycling Road over Wayward Cave looped the same way.
     */
    @Test
    void everyRoadProfilesOnBothAtlases() throws Exception {
        for (String dir : new String[]{"regions/atlas", "regions/atlas-test"}) {
            for (Places p : load(dir)) {
                assertFalse(p.roads.isEmpty(), dir + " " + p.lm.name + " has roads");
                for (Road r : p.roads) {
                    double[] prof = assertDoesNotThrow(() -> p.profileWork.profile(r), dir + " " + p.lm.name + " " + r.name);
                    for (double h : prof) assertTrue(Double.isFinite(h), dir + " " + p.lm.name + " " + r.name + " has a finite grade");
                }
                for (Cavern cv : p.caverns) assertTrue(Double.isFinite(p.caveWork.cavernFloor(cv)), dir + " " + p.lm.name + " cavern floor");
            }
        }
    }
}
