package dev.cobbleregions.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;

/**
 * The overworld generator of a Cobble Regions world (the "Cobble Regions" world type, worldgen/world_preset/
 * cobble_regions.json). It is vanilla's noise generator, unchanged: its own type only marks the world, in level.dat, as
 * one the mod shapes, so the map is opt-in when a world is made instead of on in every world while the mod is installed
 * (maintainer, 2026-12-08). Everything else, and every mod that hooks the noise generator, works on it as on vanilla's.
 */
public final class RegionsChunkGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<RegionsChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings)
    ).apply(i, i.stable(RegionsChunkGenerator::new)));

    public RegionsChunkGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) { super(biomes, settings); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    /**
     * The world's dimensions as baked (WorldDimensionsMixin), with the overworld kept on this generator type when the
     * world was made as a Cobble Regions world (mine: the world type's or level.dat's overworld). A datapack's own
     * dimension/overworld.json wins over the world type's when Minecraft bakes them: Terralith ships one, so every world
     * came out as vanilla's generator and lost the mark (2026-12-08). The datapack's biomes and noise settings stay.
     */
    public static WorldDimensions.Complete keepType(LevelStem mine, WorldDimensions.Complete out) {
        if (mine == null || !(mine.generator() instanceof RegionsChunkGenerator)) return out;
        Registry<LevelStem> baked = out.dimensions();
        LevelStem over = baked.get(LevelStem.OVERWORLD);
        if (over == null || over.generator() instanceof RegionsChunkGenerator || !(over.generator() instanceof NoiseBasedChunkGenerator g)) return out;
        MappedRegistry<LevelStem> reg = new MappedRegistry<>(Registries.LEVEL_STEM, baked.registryLifecycle());
        for (LevelStem stem : baked) {
            ResourceKey<LevelStem> key = baked.getResourceKey(stem).orElseThrow();
            LevelStem v = key.equals(LevelStem.OVERWORLD) ? new LevelStem(over.type(), new RegionsChunkGenerator(g.getBiomeSource(), g.generatorSettings())) : stem;
            reg.register(key, v, baked.registrationInfo(key).orElse(RegistrationInfo.BUILT_IN));
        }
        return new WorldDimensions.Complete(reg.freeze(), out.specialWorldProperty());
    }
}
