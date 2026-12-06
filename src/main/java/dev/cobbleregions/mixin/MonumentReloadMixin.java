package dev.cobbleregions.mixin;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla saves only a monument's outer piece and rebuilds its rooms when the start is loaded again, at the fixed
 * height (Y 39). A monument moved down onto the deep seabed (StructureMixin.toSeabed) then had its rooms built back at
 * Y 39 in every chunk decorated after a reload: a slab of it floated 40 blocks over the rest. The rebuilt pieces are
 * moved to the saved piece's height.
 */
@Mixin(OceanMonumentStructure.class)
public abstract class MonumentReloadMixin {
    @Inject(method = "regeneratePiecesAfterLoad", at = @At("RETURN"))
    private static void cobbleregions$keepHeight(ChunkPos pos, long seed, PiecesContainer saved, CallbackInfoReturnable<PiecesContainer> cir) {
        PiecesContainer rebuilt = cir.getReturnValue();
        if (rebuilt == null || rebuilt == saved || saved.isEmpty() || rebuilt.isEmpty()) return;
        int dy = saved.pieces().get(0).getBoundingBox().minY() - rebuilt.pieces().get(0).getBoundingBox().minY();
        if (dy == 0) return;
        for (StructurePiece p : rebuilt.pieces()) dev.cobbleregions.gen.SeabedMounds.moveWithRooms(p, dy);
    }
}
