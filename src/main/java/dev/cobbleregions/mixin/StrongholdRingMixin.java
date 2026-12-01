package dev.cobbleregions.mixin;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Strongholds: the map can ask for one under a landmass (config "strongholds"). The nearest stronghold ring position
 * moves to that spot, so the stronghold always generates there and Eyes of Ender lead to it. Other ring positions
 * (usually out at sea in an ocean world) stay as they are.
 */
@Mixin(ChunkGeneratorStructureState.class)
public abstract class StrongholdRingMixin {
    private static final ResourceLocation STRONGHOLDS = ResourceLocation.withDefaultNamespace("strongholds");

    @Inject(method = "generateRingPositions", at = @At("RETURN"), cancellable = true)
    private void cobbleregions$strongholdUnderLand(Holder<StructureSet> set, ConcentricRingsStructurePlacement placement,
                                              CallbackInfoReturnable<CompletableFuture<List<ChunkPos>>> cir) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.mask.cfg.strongholds.isEmpty()) return;
        if (set.unwrapKey().map(k -> !k.location().equals(STRONGHOLDS)).orElse(true)) return;
        List<int[]> wanted = s.mask.cfg.strongholds;
        cir.setReturnValue(cir.getReturnValue().thenApply(list -> {
            List<ChunkPos> out = new ArrayList<>(list);
            for (int[] w : wanted) {
                ChunkPos target = new ChunkPos(w[0] >> 4, w[1] >> 4);
                if (out.contains(target)) continue;
                int best = -1;
                double bestD = Double.MAX_VALUE;
                for (int i = 0; i < out.size(); i++) {
                    ChunkPos p = out.get(i);
                    double d = Math.hypot(p.x - target.x, p.z - target.z);
                    if (d < bestD) { bestD = d; best = i; }
                }
                if (best < 0) out.add(target);
                else {
                    CobbleRegions.LOG.info("[Cobble Regions] Stronghold moved from chunk {} to {} (under the land at x={}, z={})", out.get(best), target, w[0], w[1]);
                    out.set(best, target);
                }
            }
            return out;
        }));
    }
}
