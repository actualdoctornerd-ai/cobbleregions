package dev.cobbleregions.gen;

import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Landmark;
import dev.cobbleregions.world.Port;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.command.Grounding;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static dev.cobbleregions.gen.SetPieces.*;

/**
 * Part of {@link SetPieces}: Olivine's Glitter Lighthouse, standing in for the harbour's generic lighthouse
 * (gen/PortDecorator) out in the harbour mouth on its own breakwater, with a causeway back to the shore.
 */
final class GlitterLighthouse {

    private GlitterLighthouse() {}

    // ------------------------------------------------------------------------------------ Olivine Glitter Lighthouse

    /** Port -> {minX, y, minZ, rotation ordinal, causeway length} of the Glitter Lighthouse standing in for its generic lighthouse. */
    static final Map<Port, int[]> GLITTERS = new ConcurrentHashMap<>();

    /** True for the ports whose lighthouse is the Glitter Lighthouse (Olivine). */
    public static boolean glitter(Port port) { return "Olivine".equals(port.town); }

    static final int GLITTER_OUT = 12;      // plinth centre: blocks seaward of the first water at the shore spot
    static final int CAUSEWAY_HALF = 2;     // causeway: 5 wide
    static final int CAUSEWAY_MAX = 40;

    /**
     * Plans the Glitter Lighthouse from PortDecorator's shore spot (light = {x, z, base y, toward-town dx, dz}): out in the
     * harbour mouth on its own stone-brick breakwater, the 23 x 23 plinth wholly over the water with its floor one block
     * above the sea, door toward the town, and a stone causeway at the plinth's level back to the shore, where the bank is
     * cut down to it in steps. It used to be pulled inland onto the shore, which left it with sea on one side and the
     * rising bank 5 blocks up its landward wall.
     */
    public static synchronized int[] planGlitter(WorldGenLevel level, Port port, int[] light) {
        int[] g = GLITTERS.get(port);
        if (g != null) return g;
        ServerLevel sl = level.getLevel();
        var gen = sl.getChunkSource().getGenerator();
        var rs = sl.getChunkSource().randomState();
        int ix = light[3], iz = light[4];
        int cx = light[0] - ix * GLITTER_OUT, cz = light[1] - iz * GLITTER_OUT;
        int y = gen.getSeaLevel() + 1;
        // the causeway: from the plinth's landward edge to the first ground at its level
        int len = CAUSEWAY_MAX;
        for (int t = 1; t <= CAUSEWAY_MAX; t++) {
            int x = cx + ix * (11 + t), z = cz + iz * (11 + t);
            if (gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1 >= y) { len = t; break; }
        }
        Direction toTown = Direction.getNearest(ix, 0, iz);
        Rotation rot = Rotation.NONE;
        for (Rotation r : Rotation.values()) if (r.rotate(Direction.NORTH) == toTown) { rot = r; break; }
        g = new int[]{cx - 11, y, cz - 11, rot.ordinal(), len, ix, iz};
        GLITTERS.put(port, g);
        CobbleRegions.LOG.info("[Cobble Regions] {}: Glitter Lighthouse at {} {} {} on a breakwater, door {}, causeway {} blocks", port.name, cx, y, cz, toTown.getName(), len);
        return g;
    }

    /**
     * Builds the Glitter Lighthouse's part in this chunk: a stone-brick foundation down to the seabed under the plinth, the
     * template, any bank within 6 blocks of the plinth cut down to a 1-in-1 slope from its floor (nothing rises against its
     * walls), and the causeway.
     */
    public static void buildGlitter(WorldGenLevel level, Port port, int[] light, ChunkPos cp) {
        int[] g = planGlitter(level, port, light);
        Rotation rot = Rotation.values()[g[3]];
        BoundingBox b = boxAt(GLITTER, rot, g[0], g[1], g[2]);
        BoundingBox cb = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        if (!b.inflatedBy(CAUSEWAY_MAX + 16).intersects(cb)) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int floor = b.minY();
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = Math.max(b.minX(), cb.minX()); x <= Math.min(b.maxX(), cb.maxX()); x++)
            for (int z = Math.max(b.minZ(), cb.minZ()); z <= Math.min(b.maxZ(), cb.maxZ()); z++) {
                clearPlants(level, m, x, z, b.minY(), b.maxY());
                fillDown(level, m, x, floor - 1, z, brick, 48);
            }
        // the bank round the plinth: never above floor + (distance - 1)
        for (int x = Math.max(b.minX() - 6, cb.minX()); x <= Math.min(b.maxX() + 6, cb.maxX()); x++)
            for (int z = Math.max(b.minZ() - 6, cb.minZ()); z <= Math.min(b.maxZ() + 6, cb.maxZ()); z++) {
                int d = Math.max(Math.max(b.minX() - x, x - b.maxX()), Math.max(b.minZ() - z, z - b.maxZ()));
                if (d <= 0) continue;
                cutTo(level, m, x, z, floor + d - 1);
            }
        // the causeway, centred on the plinth's door axis
        int ix = g[5], iz = g[6], cx = g[0] + 11, cz = g[2] + 11, len = g[4];
        for (int t = 1; t <= len + 12; t++) for (int l = -CAUSEWAY_HALF - 1; l <= CAUSEWAY_HALF + 1; l++) {
            int x = cx + ix * (11 + t) - iz * l, z = cz + iz * (11 + t) + ix * l;
            if (x < cb.minX() || x > cb.maxX() || z < cb.minZ() || z > cb.maxZ()) continue;
            boolean edge = Math.abs(l) > CAUSEWAY_HALF;
            if (t < len) {   // over the water: a stone-brick causeway, walls along its sides
                if (edge) continue;
                clearPlants(level, m, x, z, floor, floor + 6);
                for (int y = floor + 1; y <= floor + 4; y++) { m.set(x, y, z); if (Ground.solid(level.getBlockState(m))) level.setBlock(m, air, 2); }
                m.set(x, floor, z);
                level.setBlock(m, brick, 2);
                if (Math.abs(l) == CAUSEWAY_HALF && t % 6 == 3) { m.set(x, floor + 1, z); level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2); }
                fillDown(level, m, x, floor - 1, z, brick, 48);
            } else {         // on land: the bank cut down in steps to the causeway
                int allowed = floor + (t - len) + (edge ? 1 : 0);
                cutTo(level, m, x, z, allowed);
            }
        }
        place(level, GLITTER, rot, b, cb);
    }

    /** Lowers the ground in a column so its top solid block is at most `top` (dirt left on top becomes grass). */
    private static void cutTo(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int top) {
        boolean cut = false;
        for (int y = top + 24; y > top; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || !st.getFluidState().isEmpty() && !st.blocksMotion()) continue;
            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
            cut = true;
        }
        if (!cut) return;
        m.set(x, top, z);
        BlockState st = level.getBlockState(m);
        if (st.is(Blocks.DIRT) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.STONE)) level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
    }
}
