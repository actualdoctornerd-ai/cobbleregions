package dev.cobbleregions;

import dev.cobbleregions.command.CobbleRegionsCommand;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.config.CobbleRegionsConfig;
import dev.cobbleregions.gen.MaskedContinents;
import dev.cobbleregions.mixin.HolderReferenceAccessor;
import dev.cobbleregions.world.Landmass;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class CobbleRegions implements ModInitializer {

    public static final String MOD_ID = "cobbleregions";
    public static final Logger LOG = LoggerFactory.getLogger("CobbleRegions");

    /** Continentalness functions we wrap. Every overworld noise router we know of reads one of these. */
    private static final List<String> CONTINENTS_KEYS = List.of("overworld/continents", "overworld_large_biomes/continents");

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "masked_continents"), MaskedContinents.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "sky_islands"), dev.cobbleregions.gen.SkyIslandDensity.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "flatten_keep"), dev.cobbleregions.gen.ShapeFunctions.Keep.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "flatten_target"), dev.cobbleregions.gen.ShapeFunctions.Target.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "tunnel_carve"), dev.cobbleregions.gen.ShapeFunctions.Carve.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "cave_bias"), dev.cobbleregions.gen.ShapeFunctions.Bias.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "masked_erosion"), dev.cobbleregions.gen.MaskedErosion.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "craters"), dev.cobbleregions.gen.CraterDensity.MAP_CODEC);
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "masked_ridges"), dev.cobbleregions.gen.MaskedRidges.MAP_CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, ResourceLocation.fromNamespaceAndPath(MOD_ID, "regions"), dev.cobbleregions.world.RegionsChunkGenerator.CODEC);
        dev.cobbleregions.gen.CityBiome.registerFeatureCleanup();
        ServerLifecycleEvents.SERVER_STARTING.register(dev.cobbleregions.gen.CityBiome::init);
        ServerLifecycleEvents.SERVER_STARTING.register(dev.cobbleregions.gen.CaveBiomes::init);
        ServerLifecycleEvents.SERVER_STARTING.register(CobbleRegions::setup);
        ServerLifecycleEvents.SERVER_STARTED.register(CobbleRegionsCommand::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { CobbleRegionsState st = CobbleRegionsState.get(); CobbleRegionsState.set(null); if (st != null) st.saveHeights(); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> dev.cobbleregions.gen.CityBiome.clear());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> dev.cobbleregions.gen.CaveBiomes.clear());
        ServerLifecycleEvents.SERVER_STARTING.register(s -> dev.cobbleregions.gen.Waystones.init(s)); // after Balm is up
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> CobbleRegionsCommand.register(d));
        dev.cobbleregions.gen.RegionLinks.init(); // the Leagues' teleporters to the next region
        dev.cobbleregions.gen.TownSpawns.init(); // fewer wild Pokémon in towns
    }

    /** Runs before the overworld (and its RandomState) is created, so the wrap is in place for chunk 0. */
    private static void setup(MinecraftServer server) {
        CobbleRegionsState.set(null);
        dev.cobbleregions.gen.Cities.server = server;
        // Only a Cobble Regions world (its world type, RegionsChunkGenerator) or one made before the world type existed,
        // which already has its cobbleregions/ folder, gets the map. Any other world stays plain.
        LevelStem stem = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        boolean regionsType = stem != null && stem.generator() instanceof dev.cobbleregions.world.RegionsChunkGenerator;
        ConfigLoader.Loaded loaded;
        List<Landmass> landmasses = new ArrayList<>();
        try {
            loaded = ConfigLoader.load(server, regionsType);
            if (loaded == null) return;
            for (CobbleRegionsConfig.LandmassDef def : loaded.config().landmasses) {
                Landmass lm = Landmass.parse(def, ConfigLoader.readMatrix(loaded.dir(), def.matrix()), loaded.config(),
                        def.elevation() == null ? null : ConfigLoader.readMatrix(loaded.dir(), def.elevation()));
                if (def.features() != null || def.places() != null) {
                    lm.places = new dev.cobbleregions.world.Places(lm,
                            def.features() == null ? null : ConfigLoader.readMatrix(loaded.dir(), def.features()),
                            def.places() == null ? null : ConfigLoader.readPlaces(loaded.dir(), def.places()),
                            def.features(), def.places());
                }
                landmasses.add(lm);
            }
        } catch (Exception e) {
            // Fail loudly: silently generating a vanilla world would be worse than not starting.
            throw new IllegalStateException("[Cobble Regions] Bad config in " + ConfigLoader.worldDir(server) + ": " + e.getMessage(), e);
        }

        RegistryAccess access = server.registryAccess();
        LevelStem overworld = access.registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        if (overworld == null) { LOG.error("[Cobble Regions] No overworld dimension; doing nothing."); return; }

        // Terralith is optional: without it the map's Terralith biomes use vanilla stand-ins (world/BiomeFallbacks).
        if (access.registryOrThrow(Registries.BIOME).keySet().stream().noneMatch(id -> id.getNamespace().equals("terralith")))
            LOG.info("[Cobble Regions] Terralith is not installed: using vanilla terrain and biome stand-ins (install Terralith for the full biome set)");
        dev.cobbleregions.world.Availability.init(server);

        long seed = server.getWorldData().worldGenOptions().seed();
        WorldMask mask = new WorldMask(loaded.config(), landmasses, seed);
        CobbleRegionsState.dataDir = loaded.dir();
        CobbleRegionsState.set(new CobbleRegionsState(mask, access, overworld.generator()));

        Registry<DensityFunction> dfs = access.registryOrThrow(Registries.DENSITY_FUNCTION);
        int wrapped = 0;
        for (String k : CONTINENTS_KEYS) {
            var ref = dfs.getHolder(ResourceKey.create(Registries.DENSITY_FUNCTION, ResourceLocation.withDefaultNamespace(k)));
            if (ref.isEmpty()) continue;
            Holder.Reference<DensityFunction> h = ref.get();
            DensityFunction wrappedFn = DensityFunctions.flatCache(new MaskedContinents(h.value(), mask));
            ((HolderReferenceAccessor) (Object) h).cobbleregions$bindValue(wrappedFn);
            wrapped++;
        }
        boolean anyErosion = loaded.config().legend.values().stream().anyMatch(e -> !Double.isNaN(e.erosion()))
                || loaded.config().landmasses.stream().anyMatch(d -> d.elevation() != null);
        for (String k : List.of("overworld/erosion", "overworld_large_biomes/erosion")) {
            if (!anyErosion) break;
            var ref = dfs.getHolder(ResourceKey.create(Registries.DENSITY_FUNCTION, ResourceLocation.withDefaultNamespace(k)));
            if (ref.isEmpty()) continue;
            Holder.Reference<DensityFunction> h = ref.get();
            ((HolderReferenceAccessor) (Object) h).cobbleregions$bindValue(DensityFunctions.flatCache(new dev.cobbleregions.gen.MaskedErosion(h.value(), mask)));
        }
        // Ridge noise is steered for atlas rivers (valleys) and plateau tiles (even high ground).
        boolean anyRivers = landmasses.stream().anyMatch(lm -> (lm.places != null && !lm.places.rivers.isEmpty()) || lm.hasPlateau());
        for (String k : List.of("overworld/ridges", "overworld_large_biomes/ridges")) {
            if (!anyRivers) break;
            var ref = dfs.getHolder(ResourceKey.create(Registries.DENSITY_FUNCTION, ResourceLocation.withDefaultNamespace(k)));
            if (ref.isEmpty()) continue;
            Holder.Reference<DensityFunction> h = ref.get();
            ((HolderReferenceAccessor) (Object) h).cobbleregions$bindValue(DensityFunctions.flatCache(new dev.cobbleregions.gen.MaskedRidges(h.value(), mask)));
        }
        LOG.info("[Cobble Regions] Active: {} landmass(es), {} exclusion zone(s), {} forced structure(s), sky islands {}, wrapped {} continents function(s)",
                landmasses.size(), loaded.config().exclusions.size(), CobbleRegionsState.get().forcedCount(),
                CobbleRegionsState.get().sky != null ? "on" : "off", wrapped);
    }

    /**
     * The datapacks a new Cobble Regions world switches on (K-13): the config's {@code enableDatapacks} (COBBLEVERSE's
     * Johto, Hoenn and Sinnoh packs) and Terralith, which loads after every other pack so its terrain beats COBBLEVERSE's
     * trimmed copy. Only worlds of that type get them: a dedicated server reads {@code level-type} before it picks the
     * packs (mixin/ServerMainMixin, mixin/PackOrderMixin), and the client's Create World screen switches them when World
     * Type changes to or from Cobble Regions (mixin/CreateWorldScreenMixin). Existing worlds keep the packs in level.dat.
     * The list logic is pure and unit-tested.
     */
    public static final class NewWorldPacks {
        /** The world preset of the "Cobble Regions" world type. */
        public static final String PRESET = MOD_ID + ":cobble_regions";

        /** Set for a new dedicated-server world of our type (ServerMainMixin) or a Create World screen starting on it (CreateWorldScreenMixin); read once by PackOrderMixin. */
        private static volatile boolean newRegionsWorld;

        /** The packs PackOrderMixin last switched on, for the Create World screen to switch off with another world type. */
        private static volatile List<String> lastAdded = List.of();

        public static void setLastAdded(List<String> ids) { lastAdded = ids; }

        public static List<String> takeLastAdded() {
            List<String> v = lastAdded;
            lastAdded = List.of();
            return v;
        }

        private NewWorldPacks() {}

        public static void setNewRegionsWorld(boolean regions) { newRegionsWorld = regions; }

        /** Whether the packs now being picked are for a new Cobble Regions world; clears the mark. */
        public static boolean takeNewRegionsWorld() {
            boolean v = newRegionsWorld;
            newRegionsWorld = false;
            return v;
        }

        /** server.properties' {@code level-type} (lower-cased like vanilla does) names our world type. */
        public static boolean isRegionsLevelType(String levelType) {
            return levelType != null && levelType.trim().toLowerCase(Locale.ROOT).equals(PRESET);
        }

        /** The ids among {@code ids} that this mod switches on: names containing one of {@code words}, then Terralith. */
        public static List<String> ours(Collection<String> ids, List<String> words, boolean requireTerralith) {
            List<String> out = new ArrayList<>(extras(ids, words));
            for (String id : terralith(ids, requireTerralith)) if (!out.contains(id)) out.add(id);
            return out;
        }

        static List<String> extras(Collection<String> ids, List<String> words) {
            return ids.stream().filter(id -> words.stream().anyMatch(w -> !w.isBlank()
                    && id.toLowerCase(Locale.ROOT).contains(w.toLowerCase(Locale.ROOT)))).toList();
        }

        static List<String> terralith(Collection<String> ids, boolean requireTerralith) {
            return !requireTerralith ? List.of() : ids.stream().filter(id -> id.toLowerCase(Locale.ROOT).contains("terralith")).toList();
        }

        /**
         * The pack selection of a Cobble Regions world: {@code selected}, plus the {@code available} packs that
         * {@code words} name, with every available Terralith pack moved to the end (switched on if it was off).
         */
        public static List<String> withRegions(List<String> selected, Collection<String> available, List<String> words, boolean requireTerralith) {
            List<String> terralith = terralith(available, requireTerralith);
            List<String> order = new ArrayList<>(selected);
            for (String id : extras(available, words)) if (!order.contains(id)) order.add(id);
            order.removeAll(terralith);
            order.addAll(terralith);
            return order;
        }

        /** The selection again without the packs {@code added} for a Cobble Regions world (when the world type changes back). */
        public static List<String> withoutRegions(List<String> selected, Collection<String> added) {
            List<String> out = new ArrayList<>(selected);
            out.removeAll(added);
            return out;
        }

        /** The ids in {@code after} that are not in {@code before}. */
        public static List<String> added(List<String> before, List<String> after) {
            return after.stream().filter(id -> !before.contains(id)).toList();
        }
    }
}
