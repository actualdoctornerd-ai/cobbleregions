package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.mixin.JigsawStructureAccessor;
import dev.cobbleregions.mixin.StructurePlacementAccessor;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/**
 * Wayside bias underground: chunks near a route (a surface road, a cave-route tunnel or a cavern) get a little
 * more of the pack's own small underground points of interest - buried ruins, cave dens, dungeons, geodes,
 * fossils, mega_showdown's buried meteorite (megaroid) - about 25% more than elsewhere. Each extra is one more
 * independent roll of the structure set or placed feature the chunk's biome already has, using its own
 * placement, so heights, rarity and biomes stay natural; nothing is aligned to the route or evenly spaced.
 * Nothing is taken away anywhere.
 */
public final class UndergroundPois {
    private UndergroundPois() {}

    /** Extra density near routes, as a fraction of normal. */
    public static final double BOOST = 0.25;
    /** How far from a road edge, tunnel centreline or cavern (horizontally) counts as near a route. */
    public static final double NEAR = 48;
    /** Only fairly dense structure sets (spacing in chunks) and small layouts (blocks across) are boosted. */
    static final int MAX_SPACING = 48, MAX_SPAN = 48;
    /** Rock to keep between a random structure or extra feature and a tunnel/cavern. */
    public static final double TUNNEL_MARGIN = 2, FEATURE_MARGIN = 6;

    /**
     * Underground point-of-interest placed features (COBBLEVERSE pack + vanilla). "*" at the end matches a prefix.
     * Each only runs where the chunk's biomes normally have it, so ids missing from a pack are simply skipped.
     */
    static final List<String> FEATURES = List.of(
            "minecraft:monster_room", "minecraft:monster_room_deep", "minecraft:fossil_upper", "minecraft:fossil_lower",
            "minecraft:amethyst_geode",
            "terralith:cave/infested/dungeon_extra",
            "repurposed_structures:dungeons/*",
            "cobblemon:ruins/deep_crypt", "cobblemon:ruins/crumbling_arch", "cobblemon:ruins/rooted_arch",
            "cobblemon:habitats/exposed_geodes", "cobblemon:habitats/treasure_hoard", "cobblemon:habitats/ancient_wellsprings",
            "cobblemon:habitats/deep_roots", "cobblemon:habitats/earthen_hives", "cobblemon:habitats/lost_ruins",
            "cobblemon:fossils/prehistoric_dripstone_oasis", "cobblemon:fossils/prehistoric_enhydro_agate",
            "cobblemon:fossils/prehistoric_mossy_pond", "cobblemon:fossils/prehistoric_preserved_skeleton");

    // ------------------------------------------------------------------------------------ classification

    private static final Map<Structure, Boolean> UNDERGROUND = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Whether a structure lives in the rock: an underground/stronghold generation step, or a jigsaw that starts at
     * a fixed depth well below sea level (e.g. Terralith's underground cabins, which use the surface step).
     */
    public static boolean isUnderground(Structure st, ChunkGenerator gen, LevelHeightAccessor height) {
        GenerationStep.Decoration step = st.step();
        if (step == GenerationStep.Decoration.UNDERGROUND_STRUCTURES || step == GenerationStep.Decoration.UNDERGROUND_DECORATION
                || step == GenerationStep.Decoration.STRONGHOLDS) return true;
        if (!(st instanceof JigsawStructure j)) return false;
        Boolean known = UNDERGROUND.get(st);
        if (known != null) return known;
        boolean ug = false;
        try {
            JigsawStructureAccessor a = (JigsawStructureAccessor) (Object) j;
            if (a.cobbleregions$projectStartToHeightmap().isEmpty()) {
                WorldGenerationContext ctx = new WorldGenerationContext(gen, height);
                RandomSource r = RandomSource.create(0x5EEDL);
                int max = Integer.MIN_VALUE;
                for (int i = 0; i < 32; i++) max = Math.max(max, a.cobbleregions$startHeight().sample(r, ctx));
                ug = max < gen.getSeaLevel() - 10;
            }
        } catch (Exception e) {
            ug = false;
        }
        UNDERGROUND.put(st, ug);
        return ug;
    }

    /** Whether a block column is near a route: within NEAR of a road edge, cave-route centreline or cavern; never in a town. */
    public static boolean nearRoute(CobbleRegionsState s, int x, int z) {
        Places places = s.placesAt(x, z);
        if (places == null || s.column(x, z).town() != null) return false;
        return places.roadDistance(x, z, NEAR + 16) <= NEAR || s.caveRouteDistance(x, z, NEAR + 16) <= NEAR;
    }

    // ------------------------------------------------------------------------------------ structures

    /**
     * One extra roll per dense structure set for chunks near a route, worth BOOST of the set's normal density
     * (frequency / spacing^2 per chunk). Only underground members count (surface ones get the roadside roll in
     * ChunkGeneratorMixin). Biome, area rules, bans and the tunnel check all apply as for any random structure.
     */
    public static void boostStructures(ChunkGenerator self, RegistryAccess access, ChunkGeneratorStructureState state,
                                       StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager templates) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return;
        var cp = chunk.getPos();
        int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
        if (!s.forcedAt(cp).isEmpty() || !nearRoute(s, x, z)) return;
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement rsp)) continue;
            if (rsp.spacing() > MAX_SPACING || set.value().structures().isEmpty()) continue;
            float freq = ((StructurePlacementAccessor) rsp).cobbleregions$frequency();
            double p = BOOST * freq / ((double) rsp.spacing() * rsp.spacing());
            long key = set.unwrapKey().map(k -> (long) k.location().hashCode()).orElse(0L);
            RandomSource rnd = RandomSource.create(state.getLevelSeed() ^ cp.toLong() * 0x9E3779B97F4A7C15L ^ key * 0xC2B2AE3D27D4EB4FL ^ 0x55A9D3B1C1E5F00DL);
            if (rnd.nextDouble() >= p) continue;
            int total = 0;
            for (var e : set.value().structures()) total += e.weight();
            int pick = rnd.nextInt(Math.max(1, total));
            Holder<Structure> chosen = null;
            for (var e : set.value().structures()) { pick -= e.weight(); if (pick < 0) { chosen = e.structure(); break; } }
            if (chosen == null) continue;
            Structure structure = chosen.value();
            if (!isUnderground(structure, self, chunk)) continue;
            ResourceLocation id = structures.getKey(structure);
            if (id == null || !s.randomAllowed(chosen, id) || s.placesOnMap(id) || chosen.is(net.minecraft.tags.StructureTags.VILLAGE)) continue;
            if (chunk.getStartForStructure(structure) != null) continue;
            StructureStart start = structure.generate(access, self, self.getBiomeSource(), state.randomState(), templates, rnd.nextLong(),
                    cp, 0, chunk, structure.biomes()::contains);
            if (!start.isValid()) continue;
            BoundingBox b = start.getBoundingBox();
            if (b.getXSpan() > MAX_SPAN || b.getZSpan() > MAX_SPAN) continue;
            structureManager.setStartForStructure(SectionPos.bottomOf(chunk), structure, start, chunk);
            CobbleRegions.LOG.debug("[Cobble Regions] Route-side underground {} at chunk {}", id, cp);
            break;
        }
    }

    // ------------------------------------------------------------------------------------ features

    private static volatile Registry<PlacedFeature> cachedReg;
    private static volatile List<Holder.Reference<PlacedFeature>> cachedFeatures = List.of();
    private static final Set<ResourceLocation> FAILED = Collections.synchronizedSet(new HashSet<>());

    private static List<Holder.Reference<PlacedFeature>> features(Registry<PlacedFeature> reg) {
        if (cachedReg == reg) return cachedFeatures;
        List<Holder.Reference<PlacedFeature>> out = new ArrayList<>();
        reg.holders().forEach(h -> {
            String id = h.key().location().toString();
            for (String f : FEATURES) {
                if (f.endsWith("*") ? id.startsWith(f.substring(0, f.length() - 1)) : id.equals(f)) { out.add(h); break; }
            }
        });
        cachedFeatures = List.copyOf(out);
        cachedReg = reg;
        CobbleRegions.LOG.info("[Cobble Regions] Route-side underground features: {} of the listed ones exist", out.size());
        return cachedFeatures;
    }

    /**
     * After the normal decoration pass: in chunks near a route, each listed feature the chunk's biomes normally have
     * gets a BOOST chance of one more run of its own placement (count, rarity, height, scans, biome filter), seeded
     * from the world seed, chunk and feature id. Positions that would cut into a tunnel or cavern are skipped.
     */
    public static void decorate(WorldGenLevel level, ChunkAccess chunk, ChunkGenerator gen) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return;
        var cp = chunk.getPos();
        if (!nearRoute(s, cp.getMiddleBlockX(), cp.getMiddleBlockZ())) return;
        List<Holder.Reference<PlacedFeature>> feats = features(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE));
        if (feats.isEmpty()) return;
        Set<Holder<Biome>> biomes = new HashSet<>();
        for (LevelChunkSection sec : chunk.getSections()) sec.getBiomes().getAll(biomes::add);
        BlockPos origin = new BlockPos(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ());
        for (Holder.Reference<PlacedFeature> h : feats) {
            PlacedFeature pf = h.value();
            boolean has = false;
            for (Holder<Biome> b : biomes) if (b.value().getGenerationSettings().hasFeature(pf)) { has = true; break; }
            if (!has) continue;
            ResourceLocation id = h.key().location();
            RandomSource roll = RandomSource.create(level.getSeed() ^ cp.toLong() * 0x9E3779B97F4A7C15L ^ (long) id.hashCode() * 0xC2B2AE3D27D4EB4FL ^ 0x2545F4914F6CDD1DL);
            if (roll.nextDouble() >= BOOST) continue;
            WorldgenRandom rnd = new WorldgenRandom(new XoroshiroRandomSource(roll.nextLong()));
            try {
                PlacementContext ctx = new PlacementContext(level, gen, Optional.of(pf));
                Stream<BlockPos> positions = Stream.of(origin);
                for (PlacementModifier m : pf.placement()) positions = positions.flatMap(p -> m.getPositions(ctx, rnd, p));
                ConfiguredFeature<?, ?> cf = pf.feature().value();
                int m = (int) FEATURE_MARGIN;
                positions.forEach(p -> {
                    if (s.touchesTunnel(p.getX() - m, p.getY() - m, p.getZ() - m, p.getX() + m, p.getY() + m, p.getZ() + m, 0)) return;
                    if (cf.place(level, gen, rnd, p)) CobbleRegions.LOG.debug("[Cobble Regions] Route-side underground feature {} at {}", id, p);
                });
            } catch (Exception e) {
                if (FAILED.add(id)) CobbleRegions.LOG.warn("[Cobble Regions] Route-side feature {} failed in chunk {}: {}", id, cp, e.toString());
            }
        }
    }
}
