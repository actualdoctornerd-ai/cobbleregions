package dev.cobbleregions.gen;

import dev.cobbleregions.util.Noise;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.GridCave;
import dev.cobbleregions.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockRotProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Finishes the caves drawn as maps ({@link GridCave}, C-31): floors, stairs and lanterns as the surface is
 *  painted; small ruins once features have run. Their other ruins are placed structures (CobbleRegionsState). */
final class GridCaves {
    private GridCaves() {}

    static void paint(ChunkAccess chunk, BlockPos.MutableBlockPos m, GridCave g, int x, int z, long h) {
        GridCave.Span[] spans = g.spans(x, z);
        if (!g.known()) return;
        if (!g.style.equals("stone")) coat(chunk, m, g, x, z, h);
        for (GridCave.Span s : spans) {
            int y = g.floorY(0) + s.lo();
            boolean wet = s.water() > s.lo();
            BlockState[] top = ground(g, s, wet, x, y, z, h);
            m.set(x, y - 1, z);
            if (s.bridge() > 0) {
                chunk.setBlockState(m, Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
                m.setY(y);
                if (s.bridge() == 2) chunk.setBlockState(m, rail(g, s, x, z), false);
                continue;
            }
            if (chunk.getBlockState(m).isSolid()) chunk.setBlockState(m, top[0], false);
            if (wet) {   // a waterfall
                int low = s.water();
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (GridCave.Span n : g.spans(x + dx, z + dz)) if (n.floor() == s.floor() && n.water() > n.lo()) low = Math.min(low, n.water());
                if (s.water() - low >= 3) for (int wy = low; wy < s.water(); wy++) chunk.setBlockState(m.set(x, g.floorY(0) + wy, z), Blocks.WATER.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8), false);
                continue;
            }
            m.set(x, y, z);
            if (s.ramp()) {
                Direction up = null;
                for (Direction d : Direction.Plane.HORIZONTAL) for (GridCave.Span n : g.spans(x + d.getStepX(), z + d.getStepZ())) if (n.ramp() && n.lo() == s.lo() + 1) up = d;
                if (up != null) chunk.setBlockState(m, Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up), false);
                continue;
            }
            if (!chunk.getBlockState(m).isAir()) continue;
            m.setY(y - 1);
            if (!chunk.getBlockState(m).isSolid()) continue;   // a passage cut the ground away here
            m.setY(y);
            boolean lamp = false;
            for (GridCave.Spot l : g.lamps) lamp |= l.x() == x && l.z() == z && l.floor() == s.floor();
            if (lamp) chunk.setBlockState(m, Blocks.LANTERN.defaultBlockState(), false);
            else if (s.half() && top[1] != null) chunk.setBlockState(m, top[1], false);
        }
    }

    /** A cave of its own rock: its walls and roofs (snow and ice, basalt and blackstone, deepslate) over much of the stone. */
    private static void coat(ChunkAccess chunk, BlockPos.MutableBlockPos m, GridCave g, int x, int z, long h) {
        double n = Noise.value2(x / 9.0, z / 9.0, 0x64);
        int base = g.floorY(0);
        for (GridCave.Span s : g.spans(x, z)) if (s.bridge() == 0 && n > -0.2) coat(chunk, m.set(x, base + s.hi(), z), g.style, h);
        for (Direction d : Direction.Plane.HORIZONTAL) for (GridCave.Span s : g.spans(x + d.getStepX(), z + d.getStepZ()))
            for (int y = base + s.lo(); y < base + s.hi(); y++) if (g.at(x, y, z) == GridCave.ROCK && Noise.value2((x + z) / 7.0, y / 5.0, 0x65) > -0.15) coat(chunk, m.set(x, y, z), g.style, h + y * 31L);
    }
    private static void coat(ChunkAccess chunk, BlockPos.MutableBlockPos m, String style, long h) {
        boolean odd = (h >>> 9) % 3 == 0;
        var block = switch (style) {
            case "ice" -> odd ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE;
            case "volcanic" -> odd ? Blocks.BLACKSTONE : Blocks.BASALT;
            case "dark" -> odd ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE;
            default -> null;
        };
        if (block != null && chunk.getBlockState(m).isSolid()) chunk.setBlockState(m, block.defaultBlockState(), false);
    }

    /** A bridge's rail, joined to the rails beside it. */
    private static BlockState rail(GridCave g, GridCave.Span s, int x, int z) {
        BlockState b = Blocks.SPRUCE_FENCE.defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) for (GridCave.Span n : g.spans(x + d.getStepX(), z + d.getStepZ()))
            if (n.bridge() == 2 && n.lo() == s.lo()) b = b.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
        return b;
    }

    /** A column's floor: {its top block, the half block on it (null where the ground is loose)}: earth and gravel in
     *  patches over the open floor, the cave's rock on slopes, boulders and rock masses. */
    private static BlockState[] ground(GridCave g, GridCave.Span s, boolean wet, int x, int y, int z, long h) {
        if (wet) return new BlockState[]{(Noise.value2(x / 6.0, z / 6.0, 0x61) > 0.3 ? Blocks.CLAY : Blocks.GRAVEL).defaultBlockState(), null};
        boolean steep = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            boolean level = false;
            for (GridCave.Span n : g.spans(x + d.getStepX(), z + d.getStepZ())) level |= Math.abs(n.lo() - s.lo()) <= 1;
            steep |= !level;
        }
        double n = Noise.value2(x / 8.0, z / 8.0, 0x62) + 0.5 * Noise.value2(x / 3.0, z / 3.0, 0x63);
        if (g.style.equals("ice")) {
            if (n > 0.35 && !s.rock()) return new BlockState[]{Blocks.PACKED_ICE.defaultBlockState(), null};
            return (h >>> 13 & 3) != 0 ? new BlockState[]{Blocks.SNOW_BLOCK.defaultBlockState(), null} : new BlockState[]{Blocks.STONE.defaultBlockState(), Blocks.STONE_SLAB.defaultBlockState()};
        }
        if (!s.rock() && !steep) {
            if (n > 0.45) return new BlockState[]{Blocks.COARSE_DIRT.defaultBlockState(), null};
            if (n < -0.55) return new BlockState[]{Blocks.GRAVEL.defaultBlockState(), null};
        }
        if (g.style.equals("volcanic")) return (h >>> 13 & 31) == 0 && !s.rock() && !steep ? new BlockState[]{Blocks.MAGMA_BLOCK.defaultBlockState(), null}
                : (h >>> 13 & 3) == 0 ? new BlockState[]{Blocks.SMOOTH_BASALT.defaultBlockState(), null} : new BlockState[]{Blocks.BLACKSTONE.defaultBlockState(), Blocks.BLACKSTONE_SLAB.defaultBlockState()};
        if (g.style.equals("dark")) return (h >>> 13 & 3) == 0 ? new BlockState[]{Blocks.TUFF.defaultBlockState(), Blocks.TUFF_SLAB.defaultBlockState()}
                : new BlockState[]{Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.COBBLED_DEEPSLATE_SLAB.defaultBlockState()};
        return switch ((int) Long.remainderUnsigned(h >>> 13, 5)) {
            case 0 -> new BlockState[]{Blocks.COBBLESTONE.defaultBlockState(), Blocks.COBBLESTONE_SLAB.defaultBlockState()};
            case 1 -> new BlockState[]{Blocks.ANDESITE.defaultBlockState(), Blocks.ANDESITE_SLAB.defaultBlockState()};
            default -> new BlockState[]{Blocks.STONE.defaultBlockState(), n > 0 ? Blocks.STONE_SLAB.defaultBlockState() : Blocks.ANDESITE_SLAB.defaultBlockState()};
        };
    }

    static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (Places p : s.places) for (GridCave g : p.grids) {
            if (!g.known() || cp.getMaxBlockX() < g.x0 || cp.getMaxBlockZ() < g.z0 || cp.getMinBlockX() > g.x0 + g.width() || cp.getMinBlockZ() > g.z0 + g.depth()) continue;
            for (GridCave.Ruin r : g.ruins) if (r.what().startsWith("template=")) ruin(level, cp, g, r);
            bare(level, cp, g);
        }
    }

    /** No grass grows in a cave: what the ruins brought of it becomes dirt. */
    private static void bare(WorldGenLevel level, ChunkPos cp, GridCave g) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) for (GridCave.Span s : g.spans(x, z)) {
            for (int y = g.floorY(0) + s.hi(); y >= g.floorY(0) + s.lo() - 4; y--) {
                BlockState b = level.getBlockState(m.set(x, y, z));
                if (b.is(Blocks.SHORT_GRASS) || b.is(Blocks.TALL_GRASS) || b.is(Blocks.FERN) || b.is(Blocks.LARGE_FERN)) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                else if (b.is(Blocks.GRASS_BLOCK)) level.setBlock(m, Blocks.DIRT.defaultBlockState(), 2);
            }
        }
    }

    /** A small ruin: one structure template, its bottom layer the ground it stands on. */
    private static void ruin(WorldGenLevel level, ChunkPos cp, GridCave g, GridCave.Ruin r) {
        var server = level.getServer();
        if (server == null) return;
        StructureTemplate t = server.getStructureManager().getOrCreate(ResourceLocation.parse(r.what().substring("template=".length())));
        BlockPos at = new BlockPos((int) Math.floor(r.x()) - t.getSize().getX() / 2, g.ruinY(r) - 1, (int) Math.floor(r.z()) - t.getSize().getZ() / 2);
        BoundingBox box = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        t.placeInWorld(level, at, at, new StructurePlaceSettings().setBoundingBox(box).addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR).addProcessor(new BlockRotProcessor(0.9f)), RandomSource.create(at.asLong()), 2);
        for (var b : t.filterBlocks(at, new StructurePlaceSettings(), Blocks.STRUCTURE_BLOCK)) {   // where the ruin has its chest
            if (b.nbt() == null || !b.nbt().getString("metadata").equals("chest") || !box.isInside(b.pos())) continue;
            level.setBlock(b.pos(), Blocks.CHEST.defaultBlockState(), 2);
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(b.pos().asLong()), b.pos(), BuiltInLootTables.SIMPLE_DUNGEON);
        }
    }
}
