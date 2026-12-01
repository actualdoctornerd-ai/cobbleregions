package dev.cobbleregions.mixin;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

/** Where a jigsaw structure starts, to tell buried/cave structures from surface ones. */
@Mixin(JigsawStructure.class)
public interface JigsawStructureAccessor {
    @Accessor("startHeight") HeightProvider cobbleregions$startHeight();
    @Accessor("projectStartToHeightmap") Optional<Heightmap.Types> cobbleregions$projectStartToHeightmap();
    @Accessor("startPool") net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool> cobbleregions$startPool();
}
