package dev.cobbleregions.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cobbleregions.world.RegionsChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Cobble Regions world keeps its overworld generator type when a datapack (Terralith) brings its own overworld. */
@Mixin(WorldDimensions.class)
public abstract class WorldDimensionsMixin {
    @ModifyReturnValue(method = "bake", at = @At("RETURN"))
    private WorldDimensions.Complete cobbleregions$keepType(WorldDimensions.Complete out) {
        return RegionsChunkGenerator.keepType(((WorldDimensions) (Object) this).dimensions().get(LevelStem.OVERWORLD), out);
    }
}
