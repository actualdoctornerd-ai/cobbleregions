package dev.cobbleregions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.GravityProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Terrain-matching pieces (village streets) in a town follow the town's ground, not what stands on it (R-04, R-08, gen/TownGround). */
@Mixin(GravityProcessor.class)
public abstract class GravityProcessorMixin {
    @WrapOperation(method = "processBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int cobbleregions$townGround(LevelReader level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        int h = original.call(level, type, x, z);
        if (type != Heightmap.Types.WORLD_SURFACE_WG && type != Heightmap.Types.WORLD_SURFACE) return h;
        return dev.cobbleregions.gen.TownGround.streetHeight(level, x, z, h);
    }
}
