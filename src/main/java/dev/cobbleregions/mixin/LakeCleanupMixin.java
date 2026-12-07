package dev.cobbleregions.mixin;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Lake;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.gen.LakeGuardians;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * After decoration: clears cave clutter left inside CobbleRegions lakes. Cave features (dripstone, moss, clay pools, lichen,
 * vines...) are placed in cave air that the lake basin later floods, so they float in the water. Every non-water block
 * between the lake bed and the water surface that is cave material becomes water, and lava there becomes water too;
 * dripstone sticking up out of the water is removed. Crater lakes (which hold a structure) are left alone.
 *
 * <p>Lake-guardian structures: their shore band is opened into lake water, their island is left alone, and an icy
 * guardian freezes its lake evenly ({@link LakeGuardians}).
 */
@Mixin(ChunkGenerator.class)
public abstract class LakeCleanupMixin {
    private static final AtomicLong CLEARED = new AtomicLong();

    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void cobbleregions$clearLakes(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager, CallbackInfo ci) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !CobbleRegionsState.isOverworld(this)) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int cx = chunk.getPos().getMinBlockX(), cz = chunk.getPos().getMinBlockZ();
        long n = 0;
        List<LakeGuardians.Guardian> guardians = LakeGuardians.find(level, chunk, structureManager);
        try {
            if (!guardians.isEmpty()) n += LakeGuardians.openShores(s, level, chunk, guardians);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = cx + lx, z = cz + lz;
                Places pl = s.placesAt(x, z);
                if (pl == null || pl.lakes.isEmpty()) continue;
                Lake lk = pl.lakeAt(x, z);
                if (lk == null || lk.name.contains("crater")) continue;
                Column c = s.column(x, z);
                if (!c.hasWater() && lk.guardian != null && c.river() == null && LakeGuardians.frozen(lk, level)) {
                    // over a cavern the column holds no lake water, but a frozen guardian lake still freezes there
                    int t = LakeGuardians.surface(pl, c, x, z);
                    m.set(x, t, z);
                    if (t != Integer.MIN_VALUE && chunk.getBlockState(m).is(Blocks.WATER)) { chunk.setBlockState(m, Blocks.ICE.defaultBlockState(), false); n++; }
                    continue;
                }
                if (!c.hasWater() || c.river() != null) continue;
                int top = (int) Math.floor(c.waterLevel());
                if (lk.guardian != null && LakeGuardians.onIsland(guardians, lk, x, z)) {   // the guardian's own island: keep its caves dry
                    if (LakeGuardians.frozen(lk, level)) { m.set(x, top, z); if (chunk.getBlockState(m).is(Blocks.WATER)) { chunk.setBlockState(m, Blocks.ICE.defaultBlockState(), false); n++; } }
                    continue;
                }
                int bottom = Math.max(chunk.getMinBuildHeight() + 1, top - (int) Math.ceil(lk.depth) - 24);
                // Down from the surface: air and lava in the water become water; a run of solid blocks shorter than 4
                // with water or air under it is floating clutter and becomes water; a longer run is the lake bed.
                int y = top;
                while (y > bottom) {
                    m.set(x, y, z);
                    BlockState b = chunk.getBlockState(m);
                    if (b.isAir() || b.is(Blocks.LAVA)) { chunk.setBlockState(m, Blocks.WATER.defaultBlockState(), false); n++; y--; continue; }
                    if (!b.getFluidState().isEmpty() || !b.isSolid() && !clutter(b)) { y--; continue; } // water, plants
                    int y2 = y;
                    while (y2 > bottom && y - y2 < 4) {
                        m.set(x, y2, z);
                        BlockState d = chunk.getBlockState(m);
                        if (d.isAir() || !d.getFluidState().isEmpty()) break;
                        y2--;
                    }
                    m.set(x, y2, z);
                    BlockState under = chunk.getBlockState(m);
                    if (y - y2 >= 4 || !(under.isAir() || !under.getFluidState().isEmpty())) break; // the bed
                    // A run at the surface with something standing on it (a tree on a shore shelf) stays: cleared, the
                    // tree hung over the water.
                    m.set(x, y + 1, z);
                    BlockState on = chunk.getBlockState(m);
                    if (y >= top && !on.isAir() && on.getFluidState().isEmpty()) { y = y2; continue; }
                    for (int k = y; k > y2; k--) {
                        m.set(x, k, z);
                        if (clutter(chunk.getBlockState(m))) { chunk.setBlockState(m, Blocks.WATER.defaultBlockState(), false); n++; }
                    }
                    y = y2;
                }
                if (lk.guardian != null && LakeGuardians.frozen(lk, level)) {   // freeze the whole lake evenly, like the guardian's own ice
                    m.set(x, top, z);
                    if (chunk.getBlockState(m).is(Blocks.WATER)) { chunk.setBlockState(m, Blocks.ICE.defaultBlockState(), false); n++; }
                }
                for (int ya = top + 1; ya <= top + 8; ya++) { // dripstone poking out of the water
                    m.set(x, ya, z);
                    BlockState b = chunk.getBlockState(m);
                    if (b.is(Blocks.POINTED_DRIPSTONE) || b.is(Blocks.DRIPSTONE_BLOCK)) { chunk.setBlockState(m, Blocks.AIR.defaultBlockState(), false); n++; }
                    else if (!b.isAir()) break;
                }
            }
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Lake cleanup failed in chunk {}", chunk.getPos(), e);
        }
        if (n > 0) {
            long total = CLEARED.addAndGet(n);
            if (total / 2000 != (total - n) / 2000) CobbleRegions.LOG.info("[Cobble Regions] Lake cleanup: {} floating cave blocks cleared so far", total);
        }
    }

    private static boolean clutter(BlockState b) {
        return b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(Blocks.POINTED_DRIPSTONE) || b.is(Blocks.DRIPSTONE_BLOCK)
                || b.is(Blocks.CALCITE) || b.is(Blocks.AMETHYST_BLOCK) || b.is(Blocks.BUDDING_AMETHYST) || b.is(BlockTags.CAVE_VINES)
                || b.is(Blocks.MOSS_BLOCK) || b.is(Blocks.MOSS_CARPET) || b.is(Blocks.GLOW_LICHEN) || b.is(Blocks.CLAY)
                || b.is(Blocks.HANGING_ROOTS) || b.is(Blocks.ROOTED_DIRT) || b.is(Blocks.SPORE_BLOSSOM) || b.is(Blocks.SMALL_DRIPLEAF)
                || b.is(Blocks.BIG_DRIPLEAF) || b.is(Blocks.BIG_DRIPLEAF_STEM) || b.is(Blocks.SCULK) || b.is(Blocks.COBBLESTONE)
                || b.is(Blocks.MOSSY_COBBLESTONE) || b.is(Blocks.SMOOTH_BASALT)
                // A thin skin of the old ground (dirt, mud, sand, gravel) over a flooded cave under the lake bed hung in
                // the water as a sheet (L-01): it is clutter too when it is under 4 thick with water under it.
                || b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(Blocks.GRAVEL) || b.is(Blocks.MUD)
                || b.is(BlockTags.COAL_ORES) || b.is(BlockTags.IRON_ORES) || b.is(BlockTags.COPPER_ORES) || b.is(BlockTags.GOLD_ORES)
                || b.is(BlockTags.REDSTONE_ORES) || b.is(BlockTags.LAPIS_ORES) || b.is(BlockTags.DIAMOND_ORES) || b.is(BlockTags.EMERALD_ORES);
    }
}
