package dev.cobbleregions.world;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.mixin.JigsawStructureAccessor;
import dev.cobbleregions.mixin.SinglePoolElementAccessor;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the installed mods and datapacks provide. CobbleRegions's map names structures from many optional sources
 * (COBBLEVERSE, CCS, Legendary Monuments, village packs...). A placement whose structures are all missing is skipped,
 * and so is a CobbleRegions wrapper structure (cobbleregions:pokecenter...) whose templates come from a pack that isn't installed.
 * Skips are collected and logged as one summary line per world load.
 */
public final class Availability {
    private Availability() {}

    private static volatile ResourceManager resources;
    private static volatile Registry<?> structureRegistry;
    private static final Map<ResourceLocation, Boolean> TEMPLATES_OK = new ConcurrentHashMap<>();
    private static final Set<String> skipped = java.util.Collections.synchronizedSet(new TreeSet<>());
    private static final Set<String> missingIds = java.util.Collections.synchronizedSet(new TreeSet<>());

    public static void init(MinecraftServer server) {
        resources = server.getResourceManager();
        structureRegistry = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        TEMPLATES_OK.clear();
        skipped.clear();
        missingIds.clear();
    }

    /** Whether a template (namespace:path, without structure/ and .nbt) is installed. Unknown: assumed yes. */
    public static boolean template(ResourceLocation id) {
        ResourceManager rm = resources;
        if (rm == null) return true;
        return rm.getResource(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "structure/" + id.getPath() + ".nbt")).isPresent();
    }

    /**
     * Whether this structure id can be placed: it is registered, and for CobbleRegions's own jigsaw wrappers, the start pool
     * has at least one element whose template is installed.
     */
    @SuppressWarnings("unchecked")
    public static boolean structure(Registry<?> reg, ResourceLocation id) {
        Structure st = ((Registry<Structure>) reg).get(id);
        if (st == null) return false;
        if (!id.getNamespace().equals(CobbleRegions.MOD_ID) || !(st instanceof JigsawStructure js)) return true;
        return TEMPLATES_OK.computeIfAbsent(id, k -> {
            try {
                var pool = ((JigsawStructureAccessor) (Object) js).cobbleregions$startPool().value();
                List<StructurePoolElement> els = pool.getShuffledTemplates(RandomSource.create(0));
                if (els.isEmpty()) return true;
                for (StructurePoolElement e : els) {
                    if (!(e instanceof SinglePoolElement se)) return true;
                    var t = ((SinglePoolElementAccessor) (Object) se).cobbleregions$template();
                    if (t.right().isPresent() || t.left().map(Availability::template).orElse(true)) return true;
                }
                return false;
            } catch (Exception ex) {
                return true;
            }
        });
    }

    /** {@link #structure(Registry, ResourceLocation)} against the current world's registry (true before a world loads). */
    public static boolean structure(String id) {
        Registry<?> reg = structureRegistry;
        return reg == null || structure(reg, ResourceLocation.parse(id));
    }

    /**
     * Whether towns can get a Pokemon Center and a mart at all: Cobblemon's own village pieces, Cobblemon Cities &amp;
     * Structures, or COBBLEVERSE's (BCA) buildings. With vanilla villages only, towns don't wait for them.
     */
    public static boolean basicsPossible() {
        var fl = net.fabricmc.loader.api.FabricLoader.getInstance();
        return fl.isModLoaded("cobblemon") || fl.isModLoaded("cobblemon_cities_structures")
                || structure("cobbleregions:pokecenter") || structure("cobbleregions:pokemart");
    }

    /**
     * A town's required piece patterns ("pokecenter|nurse_joy", "pokemart|department_store") without the ones no installed
     * source can provide: Cobblemon's villages have Centers but no marts; COBBLEVERSE (BCA) and CCS have both.
     */
    public static List<String> satisfiable(List<String> require) {
        if (require.isEmpty()) return require;
        var fl = net.fabricmc.loader.api.FabricLoader.getInstance();
        boolean ccs = fl.isModLoaded("cobblemon_cities_structures");
        boolean center = ccs || fl.isModLoaded("cobblemon") || structure("cobbleregions:pokecenter");
        boolean mart = ccs || structure("cobbleregions:pokemart");
        List<String> out = new java.util.ArrayList<>();
        for (String r : require) {
            if (r.contains("pokemart") && !mart) continue;
            if (r.contains("pokecenter") && !center) continue;
            out.add(r);
        }
        return out.size() == require.size() ? require : out;
    }

    /** Whether any option of a fallback list ("set:<id>" for a structure set) can be placed. */
    public static boolean any(List<String> options, Registry<?> structures, Registry<?> sets) {
        for (String o : options) {
            if (o.startsWith("set:")) { if (sets.containsKey(ResourceLocation.parse(o.substring(4)))) return true; }
            else if (structure(structures, ResourceLocation.parse(o))) return true;
        }
        return false;
    }

    /** Notes a placement that is skipped because none of its structures is installed. */
    public static void skip(String label, List<String> options) {
        skipped.add(label);
        for (String o : options) {
            String ns = o.startsWith("set:") ? o.substring(4) : o;
            int c = ns.indexOf(':');
            missingIds.add(c > 0 ? ns.substring(0, c) : ns);
        }
    }

    public static void logSummary() {
        if (skipped.isEmpty()) return;
        List<String> some = skipped.stream().limit(8).toList();
        CobbleRegions.LOG.info("[Cobble Regions] {} map placement(s) skipped because their structures aren't installed (sources: {}); e.g. {}",
                skipped.size(), missingIds, some);
    }
}
