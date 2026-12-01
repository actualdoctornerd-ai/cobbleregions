package dev.cobbleregions.mixin;

import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** A template's entities, to copy a merchant out of the installed COBBLEVERSE pack (gen/PackWorkers). */
@Mixin(StructureTemplate.class)
public interface StructureTemplateAccessor {
    @Accessor("entityInfoList") List<StructureTemplate.StructureEntityInfo> cobbleregions$entities();
}
