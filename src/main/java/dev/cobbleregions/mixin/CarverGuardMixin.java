package dev.cobbleregions.mixin;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps ravines and caves (carvers run after the terrain is shaped and painted) out of what the map built: roads, cave
 * routes and their shells, caverns, cave pools, lakes and rivers. For a road:
 * before the carvers run, the blocks of the road corridor near its surface are marked as already carved in the
 * chunk's carving mask, and carvers skip marked blocks. Cave routes (tunnels) are left alone, but the rock shell over a
 * cave route's arch or a natural chamber's roof is marked too (a carver opened a skylight into Mt. Moon).
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class CarverGuardMixin {

    private static final double CORRIDOR = 3;   // blocks beyond the road edge
    private static final int BELOW = 10, ABOVE = 6;
    /** Blocks under a cavern pool's line kept from the carvers (its deepest bed, CavePaint.POOL_HOLE, and 2). */
    private static final int POOL_GUARD = 18;
    /** Blocks under a lake's or river's bed kept from the carvers too (so none opens under the bed either). */
    private static final int WATER_GUARD = 3;

    @Inject(method = "applyCarvers", at = @At("HEAD"))
    private void cobbleregions$protectRoads(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomes, StructureManager structures,
                                       ChunkAccess chunk, GenerationStep.Carving step, CallbackInfo ci) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !(chunk instanceof ProtoChunk proto) || !CobbleRegionsState.isOverworld(this)) return;
        ChunkPos cp = chunk.getPos();
        CarvingMask mask = null;
        int minY = chunk.getMinBuildHeight(), maxY = chunk.getMaxBuildHeight() - 1;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            Column c = s.column(x, z);
            // the rock shell over a cave route's arch or a natural chamber's roof: no carver cuts a skylight through it
            // and a cave route's whole cross-section, floor to shell: a carver crossing Mt. Moon's route cut away the plug
            // over a shallow stretch
            if (c.grid() != null && c.grid().known()) for (int y = minY; y <= maxY; y++) {   // a map-drawn cave and the rock round it
                if (c.gridAt(x, y, z) == dev.cobbleregions.world.GridCave.NATURAL && c.grid().solid(x, y, z) < dev.cobbleregions.world.GridCave.NO_CARVER) continue;
                if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                mask.set(x, y, z);
            }
            boolean route = c.tunnel() != null && c.tunnel().isCave() && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 2;
            if (c.hallStyle() != null || route) {
                int lo = route ? (int) Math.floor(c.tunnelFloor()) - 2 : (int) Math.floor(c.hallTop()) - 1;
                int hi = Math.max(route ? (int) Math.floor(c.tunnelFloor()) + 20 : Integer.MIN_VALUE,
                        c.hallStyle() != null ? (int) Math.ceil(c.hallTop()) + dev.cobbleregions.gen.ShapeFunctions.ROOF_SHELL + 1 : Integer.MIN_VALUE);
                if (c.hallStyle() != null && route) lo = Math.min(lo, (int) Math.floor(c.hallTop()) - 1);
                for (int y = Math.max(minY, lo); y <= Math.min(maxY, hi); y++) {
                    if (!route && !dev.cobbleregions.gen.ShapeFunctions.roofShell(c, y)) continue;
                    if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                    mask.set(x, y, z);
                }
            }
            // a second cave route crossing here (Column.tunnel2): its cross-section too
            if (c.tunnel2() != null && c.tunnel2D() < CobbleRegionsState.tunnelHalfWidth(c.tunnel2()) + 2) {
                int f2 = (int) Math.floor(c.tunnel2Floor());
                for (int y = Math.max(minY, f2 - 2); y <= Math.min(maxY, f2 + 20); y++) {
                    if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                    mask.set(x, y, z);
                }
            }
            // and the rock under a cavern's floor (ShapeFunctions.cavernShell): a carver under it left the floor hanging;
            // and the shell over its roof
            if (c.cavern() != null) {
                for (int y = Math.max(minY, (int) Math.ceil(c.cavernTop())); y < Math.min(maxY + 1, c.cavernTop() + dev.cobbleregions.gen.ShapeFunctions.cavernRoof(c)); y++) {
                    if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                    mask.set(x, y, z);
                }
                int f = (int) Math.floor(c.cavernFloor());
                for (int y = Math.max(minY, f - dev.cobbleregions.gen.ShapeFunctions.cavernBed(c)); y < Math.min(maxY + 1, f); y++) {
                    if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                    mask.set(x, y, z);
                }
            }
            // a cavern's pool and its rim (CavePaint.fillPool, painted before the carvers): a carver through it cut
            // open tunnels in the water, leaving faces of it standing on air
            double pool = c.poolTop();
            if (c.hallStyle() != null) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                double np = s.column(x + d[0], z + d[1]).poolTop();
                if (!Double.isNaN(np) && !(np <= pool)) pool = np;
            }
            if (!Double.isNaN(pool)) {
                for (int y = Math.max(minY, (int) pool - POOL_GUARD); y <= Math.min(maxY, (int) pool + 1); y++) {
                    if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                    mask.set(x, y, z);
                }
            }
            // a map lake's or river's water (painted before the carvers) and the bed under it: carvers cut winding
            // troughs 1-5 blocks deep into Lake of Rage's surface, air standing over the water there (L-07)
            if (c.hasWater()) {
                int top = (int) Math.floor(c.waterLevel()), bed = (int) Math.floor(Math.min(c.flatH(), c.waterLevel())) - WATER_GUARD;
                for (int y = Math.max(minY, bed); y <= Math.min(maxY, top + 1); y++) {
                    if (mask == null) mask = proto.getOrCreateCarvingMask(step);
                    mask.set(x, y, z);
                }
            }
            if (c.road() == null || c.roadEdge() > CORRIDOR) continue;
            if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 2) continue;
            int grade = c.onBridge() ? (int) c.deck() : Places.surfaceY(c.flatH());
            int y0 = Math.max(minY, grade - (c.onBridge() ? 1 : BELOW)), y1 = Math.min(maxY, grade + ABOVE);
            if (mask == null) mask = proto.getOrCreateCarvingMask(step);
            for (int y = y0; y <= y1; y++) mask.set(x, y, z);
        }
    }

}
