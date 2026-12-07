package dev.cobbleregions.gen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.cobbleregions.CobbleRegions;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The major caves' own biomes, {@code cobbleregions:cave/<cave>} (tools/gen_cave_biomes.py from
 * docs/proposals/cave-biomes.md): each a copy of a vanilla base biome (stony peaks, dripstone caves, lush caves,
 * frozen peaks, deep dark) so the cave keeps that decoration, with its own Cobblemon spawn table
 * (data/cobbleregions/spawn_pool_world/caves). The biomes are in no vanilla or Cobblemon tag, so only that table spawns
 * there. CobbleRegionsState.overrideBiome sets them inside a cave's own volume (its cavern, cave route, chambers, side
 * cavern and entrance passage), deep under the ground; the surface keeps its biome. Like the city biome, they join the
 * overworld's possible biomes once CobbleRegions is active (mixin/BiomeSourceCityMixin).
 * <p>Named lakes get theirs the same way ({@code cobbleregions:lake/<slug>}, data/cobbleregions/lake_biomes.json,
 * tools/gen_lake_biomes.py), set in the lake's water and just over it: Lake of Rage (P-12) and Mt. Chimney's lava crater.
 */
public final class CaveBiomes {
    private CaveBiomes() {}

    private static volatile Map<String, Holder<Biome>> byPlace = Map.of(), byLake = Map.of();
    private static volatile Set<Holder<Biome>> all = Set.of();

    /** A place name in the mapping's form: ASCII, lower case, runs of anything else as one underscore. */
    public static String norm(String name) {
        String s = Normalizer.normalize(name, Normalizer.Form.NFKD).replaceAll("[^\\p{ASCII}]", "").toLowerCase();
        return s.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    public static void init(MinecraftServer server) {
        Set<Holder<Biome>> set = new LinkedHashSet<>();
        Map<String, Holder<Biome>> caves = load(server, "cave_biomes.json", "cave/", set), lakes = load(server, "lake_biomes.json", "lake/", set);
        byPlace = caves; byLake = lakes; all = set;
        CobbleRegions.LOG.info("[Cobble Regions] {} cave and lake biomes for {} caves and {} lakes", set.size(), caves.size(), lakes.size());
    }

    /** One mapping file: place name (normalised) -> biome slug under `prefix`; each biome found also goes into `set`. */
    private static Map<String, Holder<Biome>> load(MinecraftServer server, String file, String prefix, Set<Holder<Biome>> set) {
        var reg = server.registryAccess().registryOrThrow(Registries.BIOME);
        Map<String, Holder<Biome>> map = new HashMap<>();
        try (var in = CaveBiomes.class.getResourceAsStream("/data/cobbleregions/" + file)) {
            if (in == null) { CobbleRegions.LOG.error("[Cobble Regions] {} is missing; those places keep their natural biomes", file); return Map.of(); }
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, Holder<Biome>> bySlug = new HashMap<>();
            for (var e : o.entrySet()) {
                String slug = e.getValue().getAsString();
                Holder<Biome> h = bySlug.computeIfAbsent(slug, k -> reg.getHolder(ResourceKey.create(Registries.BIOME,
                        ResourceLocation.fromNamespaceAndPath(CobbleRegions.MOD_ID, prefix + k))).orElse(null));
                if (h == null) { CobbleRegions.LOG.warn("[Cobble Regions] Biome {}{} is missing", prefix, slug); continue; }
                map.put(e.getKey(), h); set.add(h);
            }
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Reading {} failed", file, e);
            return Map.of();
        }
        return map;
    }

    public static void clear() { byPlace = Map.of(); byLake = Map.of(); all = Set.of(); }

    /** A named lake's own biome (lake_biomes.json), or null. */
    public static Holder<Biome> forLake(String name) {
        return name == null || byLake.isEmpty() ? null : byLake.get(norm(name));
    }

    /** Every cave and lake biome (empty before the server started). */
    public static Collection<Holder<Biome>> all() { return all; }

    /** The biome of a cavern or cave route by its place name (an entrance passage "X entrance" counts as X), or null. */
    public static Holder<Biome> forPlace(String name) {
        if (name == null || byPlace.isEmpty()) return null;
        String n = norm(name);
        Holder<Biome> h = byPlace.get(n);
        if (h == null && n.endsWith("_entrance")) h = byPlace.get(n.substring(0, n.length() - "_entrance".length()));
        return h;
    }
}
