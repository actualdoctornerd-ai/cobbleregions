package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.SeabedMounds;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Seabed mounds under ocean structures moved down onto the deep seabed (gen/SeabedMounds): vanilla's beard, as under a
 * village or an ancient city, so the seabed rises to meet them instead of leaving open water or pillars under them.
 * The two targets are the lambdas in {@code Beardifier.forStructuresInChunk}: its filter on structures with terrain
 * adaptation and its collector of piece boxes.
 */
@Mixin(Beardifier.class)
public abstract class BeardifierMixin {

    /** Structures without terrain adaptation pass the filter too once any start has been moved (the collector decides). */
    @Inject(method = "method_42696", at = @At("HEAD"), cancellable = true)
    private static void cobbleregions$seabedFilter(Structure structure, CallbackInfoReturnable<Boolean> cir) {
        if (structure.terrainAdaptation() == TerrainAdjustment.NONE && SeabedMounds.any()) cir.setReturnValue(true);
    }

    /** A structure without terrain adaptation adds its pieces as beard boxes only if it was moved onto the seabed. */
    @Inject(method = "method_42694", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void cobbleregions$seabedMound(ChunkPos pos, ObjectList rigids, int minX, int minZ, ObjectList junctions,
                                                  StructureStart start, CallbackInfo ci) {
        if (start.getStructure().terrainAdaptation() != TerrainAdjustment.NONE) return;
        ci.cancel();
        if (!SeabedMounds.moved(start)) return;
        for (StructurePiece p : start.getPieces())
            if (p.isCloseToChunk(pos, 12)) rigids.add(new Beardifier.Rigid(p.getBoundingBox(), TerrainAdjustment.BEARD_BOX, 0));
    }
}
