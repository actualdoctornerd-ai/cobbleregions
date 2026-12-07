package dev.cobbleregions.mixin;

import dev.cobbleregions.gen.SeabedMounds;
import dev.cobbleregions.world.CobbleRegionsState;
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
 * Vanilla's beard (the ground raised to and cut back round a structure, as under a village house) for structures without
 * terrain adaptation of their own that CobbleRegions placed itself:
 * <ul>
 *   <li>buildings swapped into towns and landmarks set on the ground (CobbleRegionsState.addBeard): a thin beard to their
 *       ground level, so the ground meets their door;</li>
 *   <li>ocean structures moved down onto the deep seabed (gen/SeabedMounds): a box beard, a mound under them.</li>
 * </ul>
 * The two targets are the lambdas in {@code Beardifier.forStructuresInChunk}: its filter on structures with terrain
 * adaptation and its collector of piece boxes.
 */
@Mixin(Beardifier.class)
public abstract class BeardifierMixin {

    /** Structures without terrain adaptation pass the filter too once any start has a beard of ours (the collector decides). */
    @Inject(method = "method_42696", at = @At("HEAD"), cancellable = true)
    private static void cobbleregions$filter(Structure structure, CallbackInfoReturnable<Boolean> cir) {
        if (structure.terrainAdaptation() != TerrainAdjustment.NONE) return;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (SeabedMounds.any() || (s != null && s.anyBeards())) cir.setReturnValue(true);
    }

    /** A structure without terrain adaptation adds its pieces as beard boxes only if CobbleRegions gave it a beard. */
    @Inject(method = "method_42694", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void cobbleregions$collect(ChunkPos pos, ObjectList rigids, int minX, int minZ, ObjectList junctions,
                                              StructureStart start, CallbackInfo ci) {
        if (start.getStructure().terrainAdaptation() != TerrainAdjustment.NONE) return;
        ci.cancel();
        if (SeabedMounds.moved(start)) {
            for (StructurePiece p : start.getPieces())
                if (p.isCloseToChunk(pos, 12)) rigids.add(new Beardifier.Rigid(p.getBoundingBox(), TerrainAdjustment.BEARD_BOX, 0));
            return;
        }
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || !s.anyBeards()) return;
        for (StructurePiece p : start.getPieces()) {
            if (!p.isCloseToChunk(pos, 12)) continue;
            Integer ground = s.beardGround(p.getBoundingBox());
            // ground level delta: how far above the box bottom the ground meets the piece (its entrance floor's top)
            if (ground != null) rigids.add(new Beardifier.Rigid(p.getBoundingBox(), TerrainAdjustment.BEARD_THIN, ground - p.getBoundingBox().minY()));
        }
    }
}
