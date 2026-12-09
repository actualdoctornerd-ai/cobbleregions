package dev.cobbleregions.world;

import com.google.gson.JsonParser;
import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Structure rule matching (StructureRules): patterns, rule order, areas and matrix-cell denials. No tags (they need a registry). */
class StructureRulesTest {

    static final Holder<Structure> H = Holder.direct(null);   // only read by tag patterns

    static ResourceLocation id(String s) { return ResourceLocation.parse(s); }

    static boolean any(List<String> patterns, String id) { return StructureRules.matchesAny(patterns, H, id(id)); }

    static StructureRules rules(String json) {
        return new StructureRules(CobbleRegionsConfig.parse(JsonParser.parseString(json).getAsJsonObject()));
    }

    static final WorldMask.Sample LAND = new WorldMask.Sample(1, 0, 0.3, 0, null, null);
    static final WorldMask.Sample OCEAN = new WorldMask.Sample(0, 0, -0.6, 0, null, null);
    static final WorldMask.Sample VANILLA = new WorldMask.Sample(0, 1, 0, 0, null, null);

    @Test
    void patterns() {
        assertTrue(any(List.of("*"), "anything:at_all"));
        assertTrue(any(List.of("minecraft:village_plains"), "minecraft:village_plains"));
        assertFalse(any(List.of("minecraft:village_plains"), "minecraft:village_desert"));
        assertTrue(any(List.of("cobbleverse:*"), "cobbleverse:gym_fire"));
        assertFalse(any(List.of("cobbleverse:*"), "minecraft:igloo"));
        assertTrue(any(List.of("repurposed_structures:village_*"), "repurposed_structures:village_badlands"));
        assertFalse(any(List.of("repurposed_structures:village_*"), "repurposed_structures:mansion_birch"));
        assertTrue(any(List.of("*:legendary/*"), "legendarymonuments:legendary/mew"));
        // a glob's other characters are literal, not regex
        assertFalse(any(List.of("a.b:*x"), "azb:yx"));
        assertTrue(any(List.of("minecraft:igloo", "cobbleverse:*"), "cobbleverse:center"));
        assertFalse(any(List.of(), "minecraft:igloo"));
    }

    @Test
    void lastRuleWithAnOpinionWinsAndAllowBeatsDenyInOneRule() {
        StructureRules r = rules("""
                {"structureRules": [
                  {"deny": ["*"], "allow": ["cobbleverse:*"]},
                  {"area": "ocean", "allow": ["minecraft:shipwreck"]},
                  {"area": "land", "deny": ["cobbleverse:ruin"]}
                ]}""");
        assertTrue(r.allowed(H, id("cobbleverse:gym"), 0, 0, LAND, false));
        assertFalse(r.allowed(H, id("minecraft:igloo"), 0, 0, LAND, true));       // denied by the first rule
        assertFalse(r.allowed(H, id("cobbleverse:ruin"), 0, 0, LAND, true));      // the land rule comes later
        assertTrue(r.allowed(H, id("cobbleverse:ruin"), 0, 0, OCEAN, false));     // not on land: the first rule's allow
        assertTrue(r.allowed(H, id("minecraft:shipwreck"), 0, 0, OCEAN, false));
        assertFalse(r.allowed(H, id("minecraft:shipwreck"), 0, 0, LAND, true));
    }

    @Test
    void baselineWhenNoRuleHasAnOpinion() {
        StructureRules r = rules("{\"structureRules\": [{\"area\": \"vanilla\", \"deny\": [\"minecraft:igloo\"]}]}");
        assertTrue(r.allowed(H, id("minecraft:igloo"), 0, 0, LAND, true));
        assertFalse(r.allowed(H, id("minecraft:igloo"), 0, 0, LAND, false));
        assertFalse(r.allowed(H, id("minecraft:igloo"), 0, 0, VANILLA, true));
    }

    @Test
    void regionAreas() {
        StructureRules r = rules("{\"structureRules\": [{\"area\": {\"x\": 0, \"z\": 0, \"radius\": 100}, \"deny\": [\"*\"]}]}");
        assertFalse(r.allowed(H, id("minecraft:igloo"), 50, 50, LAND, true));
        assertTrue(r.allowed(H, id("minecraft:igloo"), 500, 0, LAND, true));
    }

    @Test
    void unknownNamedAreaFails() {
        assertThrows(IllegalArgumentException.class, () -> rules("{\"structureRules\": [{\"area\": \"mountains\", \"deny\": [\"*\"]}]}"));
    }

    @Test
    void matrixCellDenialsComeLast() {
        CobbleRegionsConfig cfg = CobbleRegionsConfig.parse(JsonParser.parseString(
                "{\"legend\": {\"G\": \"minecraft:plains\"}, \"structureCodes\": {\"R\": [\"minecraft:ruined_portal\"]},"
                        + " \"structureRules\": [{\"allow\": [\"*\"]}]}").getAsJsonObject());
        Landmass lm = Landmass.parse(new CobbleRegionsConfig.LandmassDef("t", "t.txt", 0, 0, 16, false, null, null, null), List.of("G&!R G"), cfg);
        StructureRules r = new StructureRules(cfg);
        WorldMask.Sample denied = new WorldMask.Sample(1, 0, 0.3, 0, lm, lm.cellAtRC(0, 0));
        WorldMask.Sample plain = new WorldMask.Sample(1, 0, 0.3, 0, lm, lm.cellAtRC(0, 1));
        WorldMask.Sample nearVanilla = new WorldMask.Sample(1, 0.7, 0.3, 0, lm, lm.cellAtRC(0, 0));
        assertFalse(r.allowed(H, id("minecraft:ruined_portal"), 0, 0, denied, true));
        assertTrue(r.allowed(H, id("minecraft:ruined_portal"), 0, 0, plain, true));
        assertTrue(r.allowed(H, id("minecraft:ruined_portal"), 0, 0, nearVanilla, true));   // mostly vanilla here: the cell's denial is off
        assertTrue(r.allowed(H, id("minecraft:igloo"), 0, 0, denied, false));
    }
}
