package dev.cobbleregions.world;

import dev.cobbleregions.config.Region;
import dev.cobbleregions.config.CobbleRegionsConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Ordered allow/deny rules. Rules are checked top to bottom and the last rule that has an
 * opinion wins. Inside one rule, "allow" beats "deny", so {"deny": ["*"], "allow": ["cobbleverse:*"]}
 * means "only COBBLEVERSE structures here". Matrix cells with {@code &!CODE} are applied last.
 *
 * <p>Patterns: {@code minecraft:village_plains}, {@code #minecraft:village}, {@code cobbleverse:*}, {@code *}.
 */
public final class StructureRules {

    private record Rule(Predicate<WorldMask.Sample> area, Region region, List<Matcher> allow, List<Matcher> deny) {}

    private record Matcher(String raw, ResourceLocation id, TagKey<Structure> tag, String namespace, boolean all, ResourceLocation set) {
        private static final java.util.Map<String, Matcher> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

        static Matcher of(String s) { return CACHE.computeIfAbsent(s, Matcher::parse); }

        private static Matcher parse(String s) {
            if (s.equals("*")) return new Matcher(s, null, null, null, true, null);
            if (s.startsWith("set:")) return new Matcher(s, null, null, null, false, ResourceLocation.parse(s.substring(4)));
            if (s.startsWith("#")) return new Matcher(s, null, TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(s.substring(1))), null, false, null);
            if (s.endsWith(":*")) return new Matcher(s, null, null, s.substring(0, s.length() - 2), false, null);
            if (s.contains("*")) return new Matcher(s, null, null, null, false, null); // a glob such as repurposed_structures:village_*
            return new Matcher(s, ResourceLocation.parse(s), null, null, false, null);
        }

        boolean test(Holder<Structure> h, ResourceLocation id) {
            if (all) return true;
            if (set != null) {
                CobbleRegionsState st = CobbleRegionsState.get();
                return st != null && st.setMembers(set).contains(id);
            }
            if (tag != null) return h.is(tag);
            if (namespace != null) return id.getNamespace().equals(namespace);
            if (this.id == null) return id.toString().matches(java.util.regex.Pattern.quote(raw).replace("*", "\\E.*\\Q"));
            return id.equals(this.id);
        }
    }

    private final List<Rule> rules = new ArrayList<>();

    public StructureRules(CobbleRegionsConfig cfg) {
        for (CobbleRegionsConfig.StructureRuleDef def : cfg.structureRules) {
            Predicate<WorldMask.Sample> area = s -> true;
            Region region = def.area().region();
            if (region == null) area = named(def.area().named());
            rules.add(new Rule(area, region, def.allow().stream().map(Matcher::of).toList(), def.deny().stream().map(Matcher::of).toList()));
        }
    }

    private static Predicate<WorldMask.Sample> named(String n) {
        return switch (n) {
            case "everywhere", "*" -> s -> true;
            case "ocean" -> WorldMask.Sample::isOcean;
            case "land" -> WorldMask.Sample::isLand;
            case "vanilla" -> WorldMask.Sample::isVanilla;
            default -> {
                if (n.startsWith("landmass:")) {
                    String name = n.substring("landmass:".length());
                    yield s -> s.isLand() && s.landmass() != null && s.landmass().name.equals(name);
                }
                throw new IllegalArgumentException("unknown structure rule area '" + n + "' (use ocean, land, vanilla, everywhere, landmass:NAME, or a region object)");
            }
        };
    }

    public static boolean matchesAny(List<String> patterns, Holder<Structure> h, ResourceLocation id) {
        for (String p : patterns) if (Matcher.of(p).test(h, id)) return true;
        return false;
    }

    /** baseline: the answer before any rule (false for random villages and copies of placed structures). */
    public boolean allowed(Holder<Structure> h, ResourceLocation id, int x, int z, WorldMask.Sample s, boolean baseline) {
        boolean ok = baseline;
        for (Rule r : rules) {
            boolean inArea = r.region != null ? r.region.contains(x, z) : r.area.test(s);
            if (!inArea) continue;
            if (r.allow.stream().anyMatch(m -> m.test(h, id))) ok = true;
            else if (r.deny.stream().anyMatch(m -> m.test(h, id))) ok = false;
        }
        if (s.cell() != null && s.vanilla() < 0.5) {
            for (String d : s.cell().deny()) if (Matcher.of(d).test(h, id)) return false;
        }
        return ok;
    }
}
