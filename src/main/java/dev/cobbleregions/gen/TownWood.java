package dev.cobbleregions.gen;

import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

/**
 * A town's own tree wood (places.json town "treeWood", e.g. "pale_oak" for Lavender in its pale garden): after
 * decoration, every leaf and log in the town's columns becomes that wood's (leaves keep their distance and persistence,
 * logs their axis; stripped logs stay stripped). Planks and other building blocks stay. A wood whose blocks aren't
 * installed (pale oak needs VanillaBackport on 1.21.1) changes nothing.
 */
public final class TownWood {
    private TownWood() {}

    /** How far below the highest block of a column the swap reaches (trees and building frames, not the ground). */
    private static final int DEPTH = 40;
    private static final Map<String, Block[]> WOODS = new HashMap<>();   // wood -> {leaves, log, wood, stripped log, stripped wood} or null

    public static void apply(WorldGenLevel level, ChunkAccess chunk, CobbleRegionsState s) {
        int cx = chunk.getPos().getMinBlockX(), cz = chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            Town t = s.column(cx + lx, cz + lz).town();
            if (t == null || t.treeWood == null) continue;
            Block[] w = blocks(t.treeWood);
            if (w == null) continue;
            int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
            for (int y = top; y >= Math.max(chunk.getMinBuildHeight(), top - DEPTH); y--) {
                p.set(cx + lx, y, cz + lz);
                BlockState st = chunk.getBlockState(p), to = swap(st, w);
                if (to != null) chunk.setBlockState(p, to, false);
            }
        }
    }

    private static BlockState swap(BlockState st, Block[] w) {
        if (st.is(BlockTags.LEAVES) && st.getBlock() != w[0] && st.hasProperty(LeavesBlock.DISTANCE)) {
            BlockState to = w[0].defaultBlockState();
            for (var prop : new net.minecraft.world.level.block.state.properties.Property<?>[]{LeavesBlock.DISTANCE, LeavesBlock.PERSISTENT, LeavesBlock.WATERLOGGED})
                if (to.hasProperty(prop) && st.hasProperty(prop)) to = copy(st, to, prop);
            return to;
        }
        if (st.is(BlockTags.LOGS) && st.hasProperty(RotatedPillarBlock.AXIS)) {
            String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
            boolean stripped = path.startsWith("stripped_"), wood = path.endsWith("_wood") || path.endsWith("_hyphae");
            Block b = w[(wood ? 2 : 1) + (stripped ? 2 : 0)];
            return b == st.getBlock() || b == Blocks.AIR ? null : b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, st.getValue(RotatedPillarBlock.AXIS));
        }
        return null;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, net.minecraft.world.level.block.state.properties.Property<T> prop) {
        return to.setValue(prop, from.getValue(prop));
    }

    /** {leaves, log, wood, stripped log, stripped wood} of a wood ("pale_oak"), or null if its leaves or log are missing. */
    private static synchronized Block[] blocks(String wood) {
        return WOODS.computeIfAbsent(wood, k -> {
            String[] ids = {k + "_leaves", k + "_log", k + "_wood", "stripped_" + k + "_log", "stripped_" + k + "_wood"};
            Block[] out = new Block[ids.length];
            for (int i = 0; i < ids.length; i++)
                out[i] = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(ids[i])).orElse(Blocks.AIR);
            return out[0] == Blocks.AIR || out[1] == Blocks.AIR ? new Block[0] : out;
        }).length == 0 ? null : WOODS.get(wood);
    }
}
