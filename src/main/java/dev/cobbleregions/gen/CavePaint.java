package dev.cobbleregions.gen;

import dev.cobbleregions.util.Noise;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Ground;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Tunnel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Finishes our caves as the surface is painted: cave route floors, lanterns and rails, chamber walls and floors,
 *  caverns, cavern pools and their seals, and snow at cave mouths. Called from {@link SurfacePaint}. */
public final class CavePaint {
    private CavePaint() {}

    /**
     * C-01: powder snow (snowy slopes and groves paint patches of it) on a cave mouth's level approach or in its open cut
     * becomes snow blocks: outside Ice Path's east mouth a player sank into it on the way in.
     */
    static void mouthSnow(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, Places pl, int x, int z) {
        int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        Boolean near = null;
        for (int y = top + 1; y >= top - 3; y--) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).is(Blocks.POWDER_SNOW)) continue;
            if (near == null) {   // at a mouth, or on a cave route's floor where its cut lies open (C-02: powder snow on
                // Lake Acuity's walkway 45 blocks in, random seed)
                double[] r = pl.nearestCaveRoute(x, z, 12);
                near = pl.nearCaveMouth(x, z, 2) || r != null && r[0] < r[2] + 1 && y >= Math.floor(r[1]) - 3 && y <= Math.floor(r[1]) + 2;
            }
            if (!near) break;
            chunk.setBlockState(m, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        }
        // C-02: under a roofed corridor near the surface the surface rules still paint powder snow on the walkway and up
        // to ~5 under it (Lake Acuity's entrance, random seed: a 4-deep patch you sank through), so on a cave route's
        // own columns the band from 6 under its floor to 2 over it is checked whatever lies above
        if (c.tunnel() == null || !c.tunnel().isCave() || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 1 || Double.isNaN(c.tunnelFloor())) return;
        int f = (int) Math.floor(c.tunnelFloor());
        for (int y = Math.min(f + 2, top - 4); y >= f - 6; y--) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).is(Blocks.POWDER_SNOW)) chunk.setBlockState(m, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        }
    }

    /** The bare stone open to air in this column, from just under y f to just over y top, becomes the cave's own rock. */
    private static void paintWalls(ChunkAccess chunk, BlockPos.MutableBlockPos m, String style, int x, int z, int f, int top) {
        BlockState[] wall = Palettes.caveWall(style);
        if (wall != null) {
            int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
            for (int y = f - 1; y <= top + 2; y++) {
                m.set(x, y, z);
                if (!chunk.getBlockState(m).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) continue;
                boolean exposed = false;
                for (int[] d : new int[][]{{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int nx = x + d[0], nz = z + d[2];
                    if (nx < x0 || nx >= x0 + 16 || nz < z0 || nz >= z0 + 16) continue;
                    m.set(nx, y + d[1], nz);
                    if (chunk.getBlockState(m).isAir()) { exposed = true; break; }
                }
                if (exposed) { m.set(x, y, z); chunk.setBlockState(m, wall[(int) Long.remainderUnsigned(Noise.hash(x, y * 31 + z, 0), wall.length)], false); }
            }
        }
    }

    /**
     * A column in a natural cavern that is no part of its chamber: one of the rock masses it runs round, or its outer wall.
     * Their faces are the chamber's walls, so they take its rock too (a block of plain stone stood in the Seafoam ice cavern).
     */
    static void rockMass(ChunkAccess chunk, BlockPos.MutableBlockPos m, Places pl, int x, int z) {
        dev.cobbleregions.world.Cavern cv = pl.naturalCavern(x, z);
        if (cv == null || Palettes.caveWall(cv.style) == null) return;
        int[] y = pl.cavernWall(cv, x, z);
        paintWalls(chunk, m, cv.style, x, z, y[0], Math.min(y[1], chunk.getMaxBuildHeight() - 4));
    }

    /**
     * A natural chamber (C-04): in a cave of its own rock (ice, volcanic, dark...) the bare stone round the
     * open space turns into that rock; the floor gets the cave's own stone (a path on side trails and in grottos). No
     * lanterns here: they stand on the cave route itself only (finishTunnel; maintainer: "lets just remove the lanterns
     * not on the routes themselves"). In an open cavern (no trails) the level ground where a passage comes in or round its
     * structure keeps the cavern's own floor: a laid one read as a big dirt circle in Mt. Silver (C-10).
     */
    static void finishHall(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h, boolean laidFloor) {
        int f = (int) Math.floor(c.hallFloor()), top = (int) Math.ceil(c.hallTop());
        paintWalls(chunk, m, c.hallStyle(), x, z, f, top);
        boolean path = c.hallClear() > 0;
        // Vanilla-shaped caves keep their own floors (stone, gravel, their biome's blocks); only trails, grottos and the
        // level ground round structures get a laid floor.
        if (!path || !laidFloor) return;
        for (int y = f; y < f + 4; y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).isAir()) continue;
            m.set(x, y - 1, z);
            if (!chunk.getBlockState(m).isSolid()) return;   // over a natural cave below: leave it
            chunk.setBlockState(m, (path ? Palettes.trail(c.hallStyle()) : Palettes.tunnel(c.hallStyle())).core(h), false);
            return;
        }
    }

    /**
     * A pool in a natural cavern's floor (Columns: its dips under the cavern's level): water, or lava in a volcanic cave,
     * from the floor up to the pool's line. Where a neighbouring column is open lower down and no pool (a side trail, a
     * corridor), the water here stops under that floor. Where nothing solid lies within POOL_HOLE under the line (a
     * natural cave under the dip), a bed of the cave's rock is laid there.
     */
    static void fillPool(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, java.util.List<int[]> pools) {
        int w = poolSurface(s, c, x, z);
        BlockState rock = poolRock(c.hallStyle());
        int bottom = w - POOL_HOLE;
        for (int y = w; y > w - POOL_HOLE; y--) {
            m.set(x, y, z);
            BlockState st = chunk.getBlockState(m);
            if (!st.isAir() && st.getFluidState().isEmpty()) { bottom = y; break; }
        }
        m.set(x, bottom, z);
        if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, rock, false);
        BlockState fluid = "volcanic".equals(c.hallStyle()) ? Blocks.LAVA.defaultBlockState() : Blocks.WATER.defaultBlockState();
        boolean any = false;
        for (int y = bottom + 1; y <= w; y++) {
            m.set(x, y, z);
            if (chunk.getBlockState(m).isAir()) { chunk.setBlockState(m, fluid, false); any = true; }
        }
        if (any) pools.add(new int[]{x, z, bottom + 1, w, "volcanic".equals(c.hallStyle()) ? 1 : 0, rockIndex(c.hallStyle())});
    }

    /** The top of a pool column's fluid: its line, or under the floor of a neighbour open lower down that is no pool
     *  (from the planned columns only, so the chunk on either side of an edge works it out alike). */
    static int poolSurface(CobbleRegionsState s, Column c, int x, int z) {
        int w = (int) Math.floor(c.poolTop());
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            Column n = s.column(x + d[0], z + d[1]);
            if (!Double.isNaN(n.poolTop())) continue;
            double nf = Double.NaN;
            if (n.tunnel() != null && n.tunnelD() < CobbleRegionsState.tunnelHalfWidth(n.tunnel())) nf = n.tunnelFloor();
            else if (n.hallStyle() != null && !(n.pillarD() < n.pillarR())) nf = n.hallFloor();
            if (!Double.isNaN(nf) && nf <= w) w = Math.min(w, (int) Math.floor(nf) - 1);
        }
        return w;
    }

    /**
     * Across the chunk's edges: a column here beside a pool column in the next chunk gets the pool's rock in its air from
     * the pool's deepest bed (or, a pool column itself, from its own surface) up to that pool's surface: that chunk can't
     * seal this one, and faces of lava stood on air at chunk edges in Fiery Path. Never in a route's corridor.
     */
    static void sealEdges(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            if (lx != 0 && lx != 15 && lz != 0 && lz != 15) continue;
            int x = x0 + lx, z = z0 + lz;
            Column c = null;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], nz = z + d[1];
                if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) continue;
                Column n = s.column(nx, nz);
                if (Double.isNaN(n.poolTop())) continue;
                if (c == null) c = s.column(x, z);
                if (c.tunnel() != null && c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel()) + 1) break;
                int w = poolSurface(s, n, nx, nz);
                // a pool column here stands lower than the neighbour's where it was lowered under a dry floor beside it
                // (poolSurface): the step between them is sealed (Fiery Path, -4432,-15,4025)
                int from = Double.isNaN(c.poolTop()) ? w - POOL_HOLE + 1 : poolSurface(s, c, x, z) + 1;
                BlockState rock = poolRock(n.hallStyle());
                for (int y = from; y <= w; y++) {
                    m.set(x, y, z);
                    if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, rock, false);
                }
            }
        }
    }

    /** Blocks under a pool's line within which it finds its bed; deeper, a bed is laid. */
    static final int POOL_HOLE = 16;

    /**
     * After the chunk's pools are poured: air beside the pool's fluid in this chunk (a vanilla cave widened into the rim,
     * a pocket under an overhang) becomes the cave's rock, so no open face of water stands to spill once a block next to
     * it changes. Across the chunk's edge, sealEdges.
     */
    static void sealPools(CobbleRegionsState s, ChunkAccess chunk, BlockPos.MutableBlockPos m, java.util.List<int[]> pools) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int[] p : pools) {
            BlockState rock = POOL_ROCKS[p[5]];
            for (int y = p[2]; y <= p[3]; y++) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = p[0] + d[0], nz = p[1] + d[1];
                if (nx < x0 || nx >= x0 + 16 || nz < z0 || nz >= z0 + 16) continue;
                Column n = s.column(nx, nz);
                if (n.tunnel() != null && n.tunnelD() < CobbleRegionsState.tunnelHalfWidth(n.tunnel()) + 1) continue;   // never in a route's corridor
                m.set(nx, y, nz);
                if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, rock, false);
            }
        }
    }

    static final BlockState[] POOL_ROCKS = {Blocks.STONE.defaultBlockState(), Blocks.BASALT.defaultBlockState(),
            Blocks.DEEPSLATE.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState()};

    static int rockIndex(String style) {
        return "volcanic".equals(style) ? 1 : "dark".equals(style) ? 2 : "ice".equals(style) ? 3 : 0;
    }

    static BlockState poolRock(String style) { return POOL_ROCKS[rockIndex(style)]; }

    static void finishTunnel(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
        // C-10: past either end of the centre line every column projects onto the end point (tunnelS 0 or the length), so
        // the round cap there got the route's floor as a disc and a whole ring of lanterns: Mt. Silver's entrance passage
        // ended in its cavern in a big dirt circle full of lanterns. Inside a cavern the cap is the cavern's own floor.
        double len = c.tunnel().length();
        boolean cap = c.tunnelS() <= 0.5 || c.tunnelS() >= len - 0.5;
        if (cap && c.cavern() != null) return;
        double hw = CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        double r = c.tunnelD() / hw;
        int floor = (int) Math.floor(c.tunnelFloor());
        int top = (int) Math.ceil(c.tunnel().isCave() ? floor + 6 + 8 * Math.sqrt(1 - r * r) : floor + 3 + 4 * Math.sqrt(1 - r * r));
        // C-02/C-04: the walkway's outer column where the ground beside it falls away (a chamber, a cavern's room, a
        // crossing corridor below) gets a rock rail (deckLip), decided before the roof test: over a cavern's room or a
        // crossing the roof is far above too.
        boolean lip = c.tunnel().isCave() && c.tunnelD() >= hw - 1 && dropBeside(chunk, m, c.tunnel(), hw, floor, x, z);
        // Only where the tunnel really is underground (rock within a few blocks above the arch).
        boolean roofed = false;
        for (int y = top; y < top + 4 && !roofed; y++) { m.set(x, y, z); roofed = chunk.getBlockState(m).isSolid(); }
        // under the open sky (a passage that surfaces on its way) the rail would stand alone in the air over the land
        if (lip && chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15) <= floor) lip = false;
        if (!roofed && c.hallStyle() == null && !lip) return;   // (in a natural chamber the roof is far above)
        for (int y = floor; y < top; y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).getFluidState().isEmpty()) chunk.setBlockState(m, Blocks.CAVE_AIR.defaultBlockState(), false);
        }
        m.set(x, floor - 1, z);
        BlockState below = chunk.getBlockState(m);
        if (below.isSolid()) chunk.setBlockState(m, Palettes.tunnel(c.tunnel().style).core(h), false);
        else chunk.setBlockState(m, Palettes.tunnel(c.tunnel().style).edge(h), false); // bridge over a natural cave
        if (lip) { deckLip(chunk, m, c.tunnel().style, floor, x, z, h); return; }   // no lantern on the rail
        // A lantern every ~20 blocks, on alternating walls.
        int seg = (int) Math.floor(c.tunnelS() / 20);
        double along = c.tunnelS() - seg * 20;
        if (!cap && along < 1 && Math.abs(c.tunnelD() - (hw - 1.5)) < 0.6 && (seg & 1) == (h & 1)) {
            m.set(x, floor, z);
            chunk.setBlockState(m, Blocks.LANTERN.defaultBlockState(), false);
        }
    }

    /**
     * C-02/C-04 deck edges: where a cave route's walkway crosses open space on its 2-block deck (a natural chamber or
     * its chasm, a cavern's room, a second cave route's corridor below) the deck used to end at the corridor's half
     * width with a 5-45 block drop beside it and no railing. Generic rule: the walkway's outer column gets a rock rail
     * where the ground beside it falls more than 3 blocks: a neighbouring column in this chunk open from just under the
     * walkway's level to 4 below (the walkway itself and the corridor's rock walls are solid there; a vanilla cave under
     * an enclosed corridor gets no rail); a neighbour in another chunk is judged from its plan (a cavern room, chamber or
     * other corridor floor 4+ below the walkway).
     */
    static boolean dropBeside(ChunkAccess chunk, BlockPos.MutableBlockPos m, Tunnel t, double hw, int floor, int x, int z) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        CobbleRegionsState s = null;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + d[0], nz = z + d[1];
            if (nx >= x0 && nx < x0 + 16 && nz >= z0 && nz < z0 + 16) {
                boolean drop = true;
                for (int y = floor - 1; y >= floor - 4 && drop; y--) drop = open(chunk, m, nx, y, nz);
                if (drop) return true;
                continue;
            }
            if (s == null && (s = CobbleRegionsState.get()) == null) return false;
            Column n = s.column(nx, nz);
            if (n.tunnel() == t && n.tunnelD() < hw || n.tunnel2() == t && n.tunnel2D() < hw) continue;   // more walkway
            if (n.cavern() != null && Math.floor(n.cavernFloor()) <= floor - 4 && n.cavernTop() > floor) return true;
            if (n.hallStyle() != null && n.hallFloor() <= floor - 4 && n.hallTop() > floor && (n.hallClear() > 0 || n.hallOpen() > 0.5)) return true;
            if (lowerCorridor(n.tunnel(), n.tunnelD(), n.tunnelFloor(), t, floor) || lowerCorridor(n.tunnel2(), n.tunnel2D(), n.tunnel2Floor(), t, floor)) return true;
        }
        return false;
    }

    /** Another cave route's corridor at this column whose floor lies 4+ below the walkway and whose room reaches up to it. */
    static boolean lowerCorridor(Tunnel o, double d, double f, Tunnel t, int floor) {
        if (o == null || o == t || !o.isCave() || Double.isNaN(f) || d >= CobbleRegionsState.tunnelHalfWidth(o)) return false;
        return Math.floor(f) <= floor - 4 && Math.floor(f) + 6 >= floor;
    }

    static boolean open(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int y, int z) {
        m.set(x, y, z);
        BlockState b = chunk.getBlockState(m);
        return b.isAir() || !b.getFluidState().isEmpty();
    }

    /**
     * The rail itself: a low wall of the cave's own stone on the walkway's outer column (walls can't be jumped, and
     * connect to each other once the chunk is finished), with every fourth or so block a rough lump of the same rock so
     * it reads as a natural rock lip, not a fence.
     */
    static void deckLip(ChunkAccess chunk, BlockPos.MutableBlockPos m, String style, int floor, int x, int z, long h) {
        m.set(x, floor, z);
        if (!chunk.getBlockState(m).isAir()) return;
        String k = style == null ? "" : style.toLowerCase(java.util.Locale.ROOT);
        boolean lump = ((h >>> 24) & 3) == 0;
        boolean alt = ((h >>> 27) & 1) == 0;
        BlockState st;
        if (k.contains("ice") || k.contains("frozen") || k.contains("snow"))
            st = lump ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.DIORITE_WALL.defaultBlockState();
        else if (k.contains("dark") || k.contains("deep"))
            st = lump ? (alt ? Blocks.COBBLED_DEEPSLATE : Blocks.TUFF).defaultBlockState() : (alt ? Blocks.COBBLED_DEEPSLATE_WALL : Blocks.TUFF_WALL).defaultBlockState();
        else if (k.contains("lava") || k.contains("volcan") || k.contains("magma") || k.contains("fire"))
            st = lump ? (alt ? Blocks.BLACKSTONE : Blocks.BASALT).defaultBlockState() : Blocks.BLACKSTONE_WALL.defaultBlockState();
        else if (k.contains("crystal") || k.contains("amethyst") || k.contains("moon"))
            st = lump ? Blocks.CALCITE.defaultBlockState() : Blocks.DIORITE_WALL.defaultBlockState();
        else if (k.contains("sand") || k.contains("desert"))
            st = lump ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SANDSTONE_WALL.defaultBlockState();
        else
            st = lump ? (alt ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState() : (alt ? Blocks.COBBLESTONE_WALL : Blocks.MOSSY_COBBLESTONE_WALL).defaultBlockState();
        chunk.setBlockState(m, st, false);
        if (!lump) chunk.markPosForPostprocessing(m.immutable());
    }

    /**
     * The same rail for the second of two crossing cave routes (Column.tunnel2): where it is not the column's nearest
     * route finishTunnel never sees its walkway, so its outer column over the other corridor (the Diglett's Cave /
     * Underground Path 5-6 crossing) gets the rail here, where its deck is kept (ShapeFunctions.crossingDeck).
     */
    static void crossingLip(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
        Tunnel t2 = c.tunnel2();
        if (t2 == null || !t2.isCave() || Double.isNaN(c.tunnel2Floor()) || c.tunnel() == null) return;
        double hw2 = CobbleRegionsState.tunnelHalfWidth(t2);
        if (c.tunnel2D() < hw2 - 1 || c.tunnel2D() >= hw2) return;
        int f2 = (int) Math.floor(c.tunnel2Floor()), f1 = (int) Math.floor(c.tunnelFloor());
        boolean in1 = c.tunnelD() < CobbleRegionsState.tunnelHalfWidth(c.tunnel());
        if (in1 && f2 < f1 + dev.cobbleregions.gen.ShapeFunctions.CROSS_CLEAR) return;   // no deck kept: the corridors meet
        if (dropBeside(chunk, m, t2, hw2, f2, x, z)) deckLip(chunk, m, t2.style, f2, x, z, h);
    }

    /** Drain the cavern, give it a styled floor, and scatter a few lanterns. */
    static void finishCavern(ChunkAccess chunk, BlockPos.MutableBlockPos m, Column c, int x, int z, long h) {
        int floor = (int) Math.floor(c.cavernFloor());
        // Only under rock: a column open to the sky (or with the roof missing) is not painted, flooded or lit.
        int roof = (int) Math.ceil(c.cavernTop());
        // The rock over it may hold aquifer water first (Granite Cave near the sea was flooded to the roof and the water
        // pocket above it): the roof is the first solid block within 40, and water up to it is drained too. Under open sea
        // the water runs on up to the surface and no solid block comes, so a sea cavern stays as it is.
        boolean roofed = false;
        int lid = roof;
        for (int y = roof; y < roof + 40 && !roofed; y++) {
            m.set(x, y, z);
            BlockState st = chunk.getBlockState(m);
            roofed = st.isSolid();
            lid = y;
            if (!roofed && y >= roof + 6 && st.getFluidState().isEmpty()) break; // open air over the cavern: no roof
        }
        if (c.cavern().round > 0) lid = roof;   // deep under the ground all over (C-24): nothing left half drained or unflooded
        else if (!roofed || Ground.topBlock(chunk, m, x, z, chunk.getMaxBuildHeight() - 1) < roof) return;
        for (int y = floor; y < Math.max(c.cavernTop(), lid); y++) {
            m.set(x, y, z);
            if (!chunk.getBlockState(m).getFluidState().isEmpty()) chunk.setBlockState(m, Blocks.CAVE_AIR.defaultBlockState(), false);
        }
        m.set(x, floor - 1, z);
        Palettes.Palette p = Palettes.tunnel(c.cavern().style);
        chunk.setBlockState(m, chunk.getBlockState(m).isSolid() ? p.core(h) : p.edge(h), false);
        double base = c.cavern().baseFloor();
        if (c.cavern().pool > 0 && !Double.isNaN(base)) {   // underground lake: water up to one below the dry floor
            int top = (int) Math.floor(base) - 2;
            for (int y = floor; y <= top; y++) {
                m.set(x, y, z);
                if (chunk.getBlockState(m).isAir()) chunk.setBlockState(m, Blocks.WATER.defaultBlockState(), false);
            }
            if (floor <= top) return;
        }
    }
}
