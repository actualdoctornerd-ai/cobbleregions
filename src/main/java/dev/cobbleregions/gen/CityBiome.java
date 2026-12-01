package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * The big cities' own biome, {@code cobbleregions:city} (data/cobbleregions/worldgen/biome/city.json): temperate, no vanilla mobs,
 * no features. It covers each packaged city build (gen/Cities) and the inner half of its suburb band, in a rounded,
 * slightly wobbly outline like the town biomes; caves deep below stay natural (CobbleRegionsState.overrideBiome).
 *
 * <p>The other mods do the rest through their own biome data:
 * <ul>
 * <li>Cobblemon: {@code #cobbleregions:is_city} carries the urban spawn pool (data/cobbleregions/spawn_pool_world/city.json),
 *   including "empty" entries so a part of the spawn attempts in a city spawn nothing. The biome is in no vanilla,
 *   {@code c:} or Cobblemon tag, so only that pool spawns there (no plains or generic overworld entries).</li>
 * <li>It is deliberately not in {@code #minecraft:is_overworld}: Cobblemon, Cobblemon Raid Dens and Repurposed
 *   Structures attach features to every biome in that tag (raid dens, apricorn trees, berry groves, geodes, ruins...),
 *   which would then generate in the streets. Forced city structures don't check biomes, and the town structure sets
 *   fall back to a plains entry (ChunkGeneratorMixin).</li>
 * <li>Radical Cobblemon Trainers matches its trainer types' biome whitelists by the tag's path in any namespace, so
 *   {@code #cobbleregions:is_overworld} gives cities the general trainer types (trainer, ace trainer, pokemaniac...) and
 *   {@code #cobbleregions:is_plains} the town types RCT puts on plains (gentleman, lady, lass, rich boy, beauty, police,
 *   school kid, poke fan...), without making Cobblemon or anything else treat the city as plains.</li>
 * </ul>
 *
 * <p>The biome joins the overworld biome source's possible biomes (mixin/BiomeSourceCityMixin) once CobbleRegions is active,
 * after Fabric's biome modifications have run, so mods adding features to "every overworld biome" don't reach it.
 */
public final class CityBiome {
    private CityBiome() {}

    public static final ResourceKey<Biome> KEY = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CobbleRegions.MOD_ID, "city"));
    public static final TagKey<Biome> TAG = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CobbleRegions.MOD_ID, "is_city"));

    private static volatile Holder<Biome> holder;

    /**
     * Some mods add features to every biome regardless of tags (Cobblemon's apricorn and saccharine trees, mints,
     * medicinal leeks). After all additions, strip whatever reached the city biome: cities are built from templates.
     */
    public static void registerFeatureCleanup() {
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.create(ResourceLocation.fromNamespaceAndPath(CobbleRegions.MOD_ID, "city_no_features"))
                .add(net.fabricmc.fabric.api.biome.v1.ModificationPhase.POST_PROCESSING,
                        net.fabricmc.fabric.api.biome.v1.BiomeSelectors.includeByKey(KEY), (sel, mod) -> {
                    var steps = sel.getBiome().getGenerationSettings().features();
                    var decos = net.minecraft.world.level.levelgen.GenerationStep.Decoration.values();
                    List<ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature>> keys = new java.util.ArrayList<>();
                    List<net.minecraft.world.level.levelgen.GenerationStep.Decoration> at = new java.util.ArrayList<>();
                    for (int i = 0; i < steps.size() && i < decos.length; i++)
                        for (var f : steps.get(i)) { var k = f.unwrapKey(); if (k.isPresent()) { keys.add(k.get()); at.add(decos[i]); } }
                    for (int j = 0; j < keys.size(); j++) mod.getGenerationSettings().removeFeature(at.get(j), keys.get(j));
                });
    }

    public static void init(MinecraftServer server) {
        holder = server.registryAccess().registryOrThrow(Registries.BIOME).getHolder(KEY).orElse(null);
        if (holder == null) { CobbleRegions.LOG.error("[Cobble Regions] Biome {} is missing; cities keep their town biome", KEY.location()); return; }
        // The biome ships with no features; report any another mod added to it (e.g. by #minecraft:is_overworld).
        java.util.List<String> added = new java.util.ArrayList<>();
        for (var step : holder.value().getGenerationSettings().features())
            for (var f : step) added.add(f.unwrapKey().map(k -> k.location().toString()).orElse("(inline)"));
        if (!added.isEmpty()) CobbleRegions.LOG.warn("[Cobble Regions] Other mods added {} feature(s) to {}: {}", added.size(), KEY.location(), added);
    }

    public static void clear() { holder = null; }

    /** The city biome, or null before the server started (or if a pack removed it). */
    public static Holder<Biome> holder() { return holder; }

    /** The city biome if (x, z) lies in a city's biome area, else null. */
    public static Holder<Biome> at(CobbleRegionsState s, int x, int z) {
        Holder<Biome> h = holder;
        if (h == null || s.cities.isEmpty()) return null;
        for (Cities.Plan p : s.cities) if (covers(p, x, z)) return h;
        return null;
    }

    /** Whether (x, z) is in a city's biome area (false without CobbleRegions). */
    public static boolean inCity(int x, int z) {
        CobbleRegionsState s = CobbleRegionsState.get();
        return s != null && at(s, x, z) != null;
    }

    /** The build plus the inner half of its band (or a small margin, suburbs off), with a wobbly edge so it doesn't read as a square. */
    static boolean covers(Cities.Plan p, int x, int z) {
        // With the suburbs off (SuburbBand.SUBURBS) only the build, its lane and a few blocks more (10 +- 4).
        boolean sub = SuburbBand.SUBURBS;
        int reach = sub ? p.band / 2 : 10;
        double w1 = sub ? 8 : 2.5, w2 = sub ? 5 : 1.5;
        if (!p.inTemplate(x, z, (int) Math.ceil(reach + w1 + w2))) return false;
        double d = p.edgeDistance(x + 0.5, z + 0.5);
        if (d == 0) return true;
        double cx = (p.minX + p.maxX + 1) / 2.0, cz = (p.minZ + p.maxZ + 1) / 2.0;
        double a = Math.atan2(z - cz, x - cx), ph = (p.town.name.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2;
        return d <= reach + w1 * Math.sin(3 * a + ph) + w2 * Math.sin(5 * a + ph * 2.3);
    }
}
