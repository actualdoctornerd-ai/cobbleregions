package dev.cobbleregions.mixin;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Lake;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.gen.LakeGuardians;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * After decoration: the lake guardians' lakes ({@link LakeGuardians}). Their shore band is opened into lake water, their
 * island is left alone, and an icy guardian freezes its lake evenly. (Cave clutter in lakes no longer needs clearing:
 * the voids under a lake bed hold water from the start, {@link RoadAquiferMixin}.)
 */
@Mixin(ChunkGenerator.class)
public abstract class GuardianLakeMixin {

    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void cobbleregions$guardianLakes(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager, CallbackInfo ci) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !CobbleRegionsState.isOverworld(this)) return;
        List<LakeGuardians.Guardian> guardians = LakeGuardians.find(level, chunk, structureManager);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int cx = chunk.getPos().getMinBlockX(), cz = chunk.getPos().getMinBlockZ();
        try {
            if (!guardians.isEmpty()) LakeGuardians.openShores(s, level, chunk, guardians);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = cx + lx, z = cz + lz;
                Places pl = s.placesAt(x, z);
                if (pl == null || pl.lakes.isEmpty()) continue;
                Lake lk = pl.lakeAt(x, z);
                if (lk == null || lk.crater || lk.guardian == null || !LakeGuardians.frozen(lk, level)) continue;
                Column c = s.column(x, z);
                int top;
                if (!c.hasWater() && c.river() == null) top = LakeGuardians.surface(pl, c, x, z);   // over a cavern: no lake water in the column, the ice still forms
                else if (c.hasWater() && c.river() == null) top = (int) Math.floor(c.waterLevel());
                else continue;
                if (top == Integer.MIN_VALUE) continue;
                m.set(x, top, z);
                if (chunk.getBlockState(m).is(Blocks.WATER)) chunk.setBlockState(m, Blocks.ICE.defaultBlockState(), false);
            }
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Guardian lake failed in chunk {}", chunk.getPos(), e);
        }
    }
}
