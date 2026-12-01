package dev.cobbleregions.world;

import dev.cobbleregions.CobbleRegions;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Resolves the map's biome ids against the world at load time. A biome the world can't produce (its mod or datapack,
 * e.g. Terralith or Vanilla Backport, isn't installed) is replaced by the first usable stand-in from the config's
 * "biomeFallbacks" table (tools/convert_atlas.py BIOME_FALLBACKS), e.g. terralith:volcanic_peaks -> minecraft:stony_peaks.
 * With no usable stand-in the cells keep the natural biome. One summary line is logged, not one per id or tile.
 */
public final class BiomeFallbacks {
    private final Registry<Biome> reg;
    private final Set<Holder<Biome>> possible;
    private final Map<String, List<String>> table;
    private final Map<String, String> substituted = new TreeMap<>();
    private final Map<String, String> natural = new TreeMap<>();

    public BiomeFallbacks(Registry<Biome> reg, Set<Holder<Biome>> possible, Map<String, List<String>> table) {
        this.reg = reg;
        this.possible = possible;
        this.table = table;
    }

    private Holder<Biome> usable(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        var h = reg.getHolder(ResourceKey.create(Registries.BIOME, rl));
        return h.isPresent() && possible.contains(h.get()) ? h.get() : null;
    }

    /** The biome to use for this id (itself or a stand-in), or null: keep the natural biome. */
    public Holder<Biome> resolve(String id) {
        Holder<Biome> h = usable(id);
        if (h != null) return h;
        for (String f : table.getOrDefault(id, List.of())) {
            h = usable(f);
            if (h != null) { substituted.put(id, f); return h; }
        }
        natural.put(id, reg.containsKey(ResourceLocation.tryParse(id)) ? "not in this world's overworld biome list" : "not installed");
        return null;
    }

    /** Records a substitution made elsewhere (for the summary). */
    public void note(String id, String standIn) { substituted.put(id, standIn); }

    public void logSummary() {
        if (substituted.isEmpty() && natural.isEmpty()) return;
        long mods = substituted.keySet().stream().map(s -> s.substring(0, Math.max(0, s.indexOf(':')))).distinct().count();
        StringBuilder sb = new StringBuilder("[Cobble Regions] Biomes: ").append(substituted.size()).append(" map biome(s) from ")
                .append(mods).append(" missing source(s) use vanilla stand-ins");
        if (!natural.isEmpty()) sb.append("; ").append(natural.size()).append(" keep the natural biome ").append(natural.keySet());
        CobbleRegions.LOG.info(sb.toString());
        if (!substituted.isEmpty()) CobbleRegions.LOG.debug("[Cobble Regions] Biome stand-ins: {}", substituted);
    }
}
