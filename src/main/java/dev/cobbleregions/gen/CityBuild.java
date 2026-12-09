package dev.cobbleregions.gen;

import dev.cobbleregions.world.Pad;
import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.cobbleregions.gen.Cities.*;

/**
 * Part of {@link Cities}: building a planned city chunk by chunk. Loads the build's 16 x 16 tiles (softly cached), finds
 * its harbour water, and places the tiles, quays and level ground that fall in each chunk at the end of its features.
 */
final class CityBuild {

    private CityBuild() {}


    // ------------------------------------------------------------------------------------ templates

    /**
     * One 16 x 16 column tile of a city build (structure/cities/<city>/<i>_<j>.nbt, cut by tools/package_cities.py), loaded
     * when a chunk first needs it and softly cached: the garbage collector may drop tiles under memory pressure (a tile is
     * reloaded when needed), so a whole city (close to a million blocks) is never held at once.
     */
    private static final Map<String, java.lang.ref.SoftReference<java.util.Optional<StructureTemplate>>> TILES = new java.util.concurrent.ConcurrentHashMap<>();

    static StructureTemplate tile(MinecraftServer server, Meta m, int i, int j) {
        String key = m.city + "/" + i + "_" + j;
        var ref = TILES.get(key);
        java.util.Optional<StructureTemplate> t = ref == null ? null : ref.get();
        if (t == null) {
            t = java.util.Optional.ofNullable(loadTile(server, m, i, j));
            TILES.put(key, new java.lang.ref.SoftReference<>(t));
        }
        return t.orElse(null);
    }

    private static StructureTemplate loadTile(MinecraftServer server, Meta m, int i, int j) {
        ResourceLocation id = ResourceLocation.parse(m.template);
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "structure/" + id.getPath() + "/" + i + "_" + j + ".nbt");
        try {
            var res = server.getResourceManager().getResource(file);
            if (res.isEmpty()) return null; // nothing in this tile
            CompoundTag root;
            try (InputStream in = res.get().open()) { root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()); }
            TemplateCompat.prepare(root, file.toString()); // vanilla stand-ins for blocks of mods that aren't installed
            int version = NbtUtils.getDataVersion(root, 500);
            if (version < net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion())
                root = DataFixTypes.STRUCTURE.updateToCurrentVersion(server.getFixerUpper(), root, version);
            StructureTemplate st = new StructureTemplate();
            st.load(server.registryAccess().lookupOrThrow(Registries.BLOCK), root);
            return st;
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] Could not load the city tile {}", file, e);
            return null;
        }
    }


    private static final Map<String, boolean[][]> HARBOURS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The build's harbour: the base-layer water (template y = 0) joined to the template's edge through water, in template
     * (x, z). That water is the sea's (a basin, an inlet, the sea edge) and sits at sea level in the world; water away
     * from the edge (fountains, pools, canals inside the blocks) stays where the build has it.
     */
    static boolean[][] harbour(MinecraftServer server, Meta m) {
        return HARBOURS.computeIfAbsent(m.city, k -> {
            boolean[][] w = new boolean[m.sx][m.sz];
            int nx = (m.sx + 15) / 16, nz = (m.sz + 15) / 16;
            for (int i = 0; i < nx; i++) for (int j = 0; j < nz; j++) {
                StructureTemplate t = tile(server, m, i, j);
                if (t == null) continue;
                for (var info : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.WATER)) {
                    BlockPos q = info.pos();
                    int x = i * 16 + q.getX(), z = j * 16 + q.getZ();
                    if (q.getY() == 0 && x >= 0 && z >= 0 && x < m.sx && z < m.sz) w[x][z] = true;
                }
            }
            boolean[][] h = new boolean[m.sx][m.sz];
            java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
            for (int x = 0; x < m.sx; x++) for (int z = 0; z < m.sz; z++)
                if (w[x][z] && (x == 0 || z == 0 || x == m.sx - 1 || z == m.sz - 1)) { h[x][z] = true; q.add(new int[]{x, z}); }
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = c[0] + d[0], z = c[1] + d[1];
                    if (x < 0 || z < 0 || x >= m.sx || z >= m.sz || h[x][z] || !w[x][z]) continue;
                    h[x][z] = true; q.add(new int[]{x, z});
                }
            }
            int n = 0;
            for (boolean[] r : h) for (boolean b : r) if (b) n++;
            // a little water reaching the edge (a stream, a pond in a corner park) is no harbour: it stays at the build's level
            if (n < HARBOUR_MIN) h = new boolean[m.sx][m.sz];
            CobbleRegions.LOG.info("[Cobble Regions] city {}: harbour water {} columns{}", m.city, n, n < HARBOUR_MIN ? " (too little for a harbour: left as built)" : "");
            return h;
        });
    }

    // ------------------------------------------------------------------------------------ placement

    /** Leaves the plots CobbleRegions fills itself (the gym) to their own structure. */
    static final class Reserve extends StructureProcessor {
        final List<int[]> boxes;
        Reserve(List<int[]> boxes) { this.boxes = boxes; }
        @Override
        public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pivot, StructureTemplate.StructureBlockInfo raw,
                                                                StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
            BlockPos p = info.pos();
            for (int[] b : boxes) if (p.getX() >= b[0] && p.getX() <= b[2] && p.getZ() >= b[1] && p.getZ() <= b[3]) return null;
            return info;
        }
        @Override protected StructureProcessorType<?> getType() { return StructureProcessorType.NOP; }
    }

    private static boolean inBoxes(List<int[]> boxes, int x, int z) {
        for (int[] b : boxes) if (x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3]) return true;
        return false;
    }

    /** Builds the parts of every city (and its suburb band) that fall in this chunk. Called at the end of its features. */
    public static void place(CobbleRegionsState s, WorldGenLevel level, net.minecraft.world.level.chunk.ChunkAccess chunk, net.minecraft.world.level.StructureManager structures) {
        if (s == null || s.cities.isEmpty()) return;
        ChunkPos cp = chunk.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        for (Plan p : s.cities) {
            if (x1 < p.minX - p.band - 16 || x0 > p.maxX + p.band + 16 || z1 < p.minZ - p.band - 16 || z0 > p.maxZ + p.band + 16) continue;
            fillCenterSpots(p);
            try {
                if (x1 >= p.minX && x0 <= p.maxX && z1 >= p.minZ && z0 <= p.maxZ) placeCity(s, level, cp, p, standing(chunk, structures));
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] {}: placing the city failed in chunk {}", p.town.name, cp, e);
            }
            try {
                SuburbBand.place(s, level, cp, p);
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] {}: the suburb band failed in chunk {}", p.town.name, cp, e);
            }
        }
    }

    /** Boxes {minX, minZ, maxX, maxZ} of the structure pieces already standing in this chunk (the gym): the city leaves them be. */
    private static List<int[]> standing(net.minecraft.world.level.chunk.ChunkAccess chunk, net.minecraft.world.level.StructureManager structures) {
        List<int[]> out = new ArrayList<>();
        if (structures == null) return out;
        var section = net.minecraft.core.SectionPos.bottomOf(chunk);
        for (var e : chunk.getAllReferences().entrySet()) {
            for (var st : structures.startsForStructure(section, e.getKey())) {
                if (!st.isValid()) continue;
                for (var pc : st.getPieces()) {
                    BoundingBox b = pc.getBoundingBox();
                    out.add(new int[]{b.minX() - 1, b.minZ() - 1, b.maxX() + 1, b.maxZ() + 1});
                }
            }
        }
        return out;
    }

    /**
     * Edge and corner tiles of the build left out where a smooth noise says "outside", so the city's outline isn't a
     * square: never a tile holding the Pokemon Center, a Mart, the gym plot, a reserved plot, a merchant, or a route exit
     * corridor. Worked out once per city (deterministic) and logged.
     */
    /**
     * Off: the builds' edge tiles carry the ring road and street ends, and a dropped tile's land (no longer levelled) rose
     * over the road beside it (Saffron). The outline stays the build's; the suburb band gives the organic edge.
     */
    static final boolean DROP_EDGE_TILES = false;

    static boolean[][] droppedTiles(Plan p) {
        if (p.dropped != null) return p.dropped;
        synchronized (p) {
            if (p.dropped != null) return p.dropped;
            int nx = (p.meta.sx + 15) / 16, nz = (p.meta.sz + 15) / 16;
            boolean[][] d = new boolean[nx][nz];
            if (!DROP_EDGE_TILES) { p.dropped = d; return d; }
            long seed = p.town.name.hashCode() * 0x9E3779B97F4A7C15L;
            List<String> names = new ArrayList<>();
            for (int i = 0; i < nx; i++) for (int j = 0; j < nz; j++) {
                int edge = Math.min(Math.min(i, j), Math.min(nx - 1 - i, nz - 1 - j));
                if (edge > 0 || nx < 6 || nz < 6) continue;
                boolean corner = (i == 0 || i == nx - 1) && (j == 0 || j == nz - 1);
                // smooth noise along the perimeter, so dropped tiles come in runs, not a checkerboard
                double t = (i == 0 || i == nx - 1) ? j + (i == 0 ? 0 : 100) : i + (j == 0 ? 200 : 300);
                double n = 0.5 + 0.5 * dev.cobbleregions.util.Noise.value1(seed, t / 3.0);
                if (n >= (corner ? 0.65 : 0.4)) continue;
                int[] b = p.box(i * 16, j * 16, Math.min(16, p.meta.sx - i * 16), Math.min(16, p.meta.sz - j * 16));
                if (protectedTile(p, b)) continue;
                d[i][j] = true;
                names.add(i + "_" + j);
            }
            if (!names.isEmpty()) CobbleRegions.LOG.info("[Cobble Regions] {}: city outline: edge tiles left as parkland {}", p.town.name, names);
            p.dropped = d;
            return d;
        }
    }

    private static boolean protectedTile(Plan p, int[] b) {
        java.util.function.Predicate<int[]> hit = o -> o != null && o.length >= 4 && o[0] <= b[2] + 2 && o[2] >= b[0] - 2 && o[1] <= b[3] + 2 && o[3] >= b[1] - 2;
        if (hit.test(p.gymBox) || hit.test(p.centerBox)) return true;
        for (int[] o : p.reserved) if (hit.test(o)) return true;
        for (int[] o : p.martBoxes) if (hit.test(o)) return true;
        for (Exit e : p.exits) {
            if (hit.test(e.corridor)) return true;
            if (e.mouthX >= b[0] - 16 && e.mouthX <= b[2] + 16 && e.mouthZ >= b[1] - 16 && e.mouthZ <= b[3] + 16) return true;
        }
        for (int[] mc : p.merchants) if (mc[0] >= b[0] - 2 && mc[0] <= b[2] + 2 && mc[1] >= b[1] - 2 && mc[1] <= b[3] + 2) return true;
        return false;
    }

    private static void placeCity(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp, Plan p, List<int[]> standing) {
        List<int[]> keep = new ArrayList<>(p.reserved);
        keep.addAll(standing);
        int S = p.streetY();
        int base = S - 1;
        int sea = level.getSeaLevel();   // first air above the sea
        int x0 = Math.max(cp.getMinBlockX(), p.minX), x1 = Math.min(cp.getMaxBlockX(), p.maxX);
        int z0 = Math.max(cp.getMinBlockZ(), p.minZ), z1 = Math.min(cp.getMaxBlockZ(), p.maxZ);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState(), stone = Blocks.STONE.defaultBlockState();
        // 1. Level ground: clear everything above the base layer, fill any hollow below it (not on tiles left out of the outline).
        boolean[][] drop0 = droppedTiles(p);
        boolean[][] harbour = harbour(level.getServer(), p.meta);
        boolean coastal = base <= sea + 5;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (inBoxes(keep, x, z)) continue;
            int[] lt = p.local(x, z);
            if (lt != null && lt[0] >= 0 && lt[1] >= 0 && lt[0] / 16 < drop0.length && lt[1] / 16 < drop0[0].length && drop0[lt[0] / 16][lt[1] / 16]) continue;
            boolean port = coastal && lt != null && lt[0] >= 0 && lt[1] >= 0 && lt[0] < p.meta.sx && lt[1] < p.meta.sz && harbour[lt[0]][lt[1]];
            int top = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), S + 8);
            for (int y = S; y <= top; y++) { m.set(x, y, z); if (!level.getBlockState(m).isAir()) level.setBlock(m, air, 2); }
            // The harbour's water is the sea's: nothing is filled under it (a stone-brick block 24 deep stood under every
            // port, square to the build, ending in a cliff where the deep ocean began). Its floor is set in 2b.
            if (port) continue;
            for (int y = base - 1; y >= base - 24 && y > level.getMinBuildHeight(); y--) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (!st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced()) break;
                // Built out over the sea: a stone-brick quay wall (its face shows at the build's sea edge and round the harbour).
                boolean wet = !st.getFluidState().isEmpty();
                level.setBlock(m, wet ? quay(x, y, z) : y >= base - 3 ? dirt : stone, 2);
            }
        }
        // 2. The template tiles over this chunk.
        BoundingBox chunkBox = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(p.rotation).setBoundingBox(chunkBox)
                .addProcessor(new Reserve(keep))
                // jigsaw blocks left in the packaged tiles (cobbleregions:building_front...) become their final state
                .addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor.INSTANCE).addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor.STRUCTURE_BLOCK);
        int nx = (p.meta.sx + 15) / 16, nz = (p.meta.sz + 15) / 16;
        boolean[][] dropped = droppedTiles(p);
        for (int i = 0; i < nx; i++) for (int j = 0; j < nz; j++) {
            int[] b = p.box(i * 16, j * 16, Math.min(16, p.meta.sx - i * 16), Math.min(16, p.meta.sz - j * 16));
            if (b[2] < cp.getMinBlockX() || b[0] > cp.getMaxBlockX() || b[3] < cp.getMinBlockZ() || b[1] > cp.getMaxBlockZ()) continue;
            if (dropped[i][j]) continue; // an edge tile left out of the outline: its land blends back into the terrain
            StructureTemplate t = tile(level.getServer(), p.meta, i, j);
            if (t == null) continue;
            int[] o = p.block(i * 16, j * 16);
            BlockPos at = new BlockPos(o[0], base, o[1]);
            t.placeInWorld(level, at, at, settings, RandomSource.create(at.asLong() ^ 0x5DEECE66DL), 2);
        }
        // 2b. Water in the base layer is one block deep in the build: deepen it. The harbour (water joined to the build's edge)
        //     is the sea's: at a coastal city its surface drops to sea level, so the basin meets the sea outside at one
        //     level over a continuous seabed, with the stone-brick quays standing above it; other water (pools, canals)
        //     stays at the build's level.
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            m.set(x, base, z);
            if (!level.getBlockState(m).is(Blocks.WATER)) continue;
            int[] lt = p.local(x, z);
            boolean sea0 = coastal && lt[0] >= 0 && lt[1] >= 0 && lt[0] < p.meta.sx && lt[1] < p.meta.sz && harbour[lt[0]][lt[1]];
            int top = sea0 ? Math.min(base, sea - 1) : base;
            for (int y = base; y > top; y--) { m.set(x, y, z); level.setBlock(m, air, 2); }
            int bed = sea0 ? Math.min(top - 5, sea - 6) : top - 5;
            if (sea0) {   // the seabed under the harbour is the terrain's own (TownShape.seaSide): the water goes down to it
                int y = top;
                while (y > level.getMinBuildHeight() + 1) { m.set(x, y, z); if (level.getBlockState(m).blocksMotion()) break; y--; }
                if (y < top - 3) {
                    for (int k = top; k > y; k--) { m.set(x, k, z); if (!level.getBlockState(m).is(Blocks.WATER)) level.setBlock(m, water, 2); }
                    continue;
                }
            }
            for (int y = top; y > bed; y--) { m.set(x, y, z); level.setBlock(m, water, 2); }
            m.set(x, bed, z);
            level.setBlock(m, ((x * 31 + z * 17) & 3) == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState(), 2);
            if (sea0) for (int y = bed - 1; y >= bed - 6; y--) {   // nothing hollow under the basin floor
                m.set(x, y, z);
                if (level.getBlockState(m).blocksMotion()) break;
                level.setBlock(m, Blocks.SAND.defaultBlockState(), 2);
            }
        }
        // 2c. Quays: the land round the harbour is faced with stone bricks from under the street down past the seabed.
        if (coastal) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int[] lt = p.local(x, z);
            if (lt[0] < 0 || lt[1] < 0 || lt[0] >= p.meta.sx || lt[1] >= p.meta.sz || harbour[lt[0]][lt[1]]) continue;
            boolean edge = false;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = lt[0] + d[0], b = lt[1] + d[1];
                if (a >= 0 && b >= 0 && a < p.meta.sx && b < p.meta.sz && harbour[a][b]) { edge = true; break; }
            }
            if (!edge) continue;
            for (int y = base - 1; y >= sea - 10; y--) { m.set(x, y, z); level.setBlock(m, quay(x, y, z), 2); }
        }
        // ... and where the harbour meets the build's edge, the land just outside it (the bank beside the basin's mouth)
        if (coastal) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int[] lt = p.local(x, z);
            if (lt[0] < 0 || lt[1] < 0 || lt[0] >= p.meta.sx || lt[1] >= p.meta.sz || !harbour[lt[0]][lt[1]]) continue;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int ox = x + d[0], oz = z + d[1];
                if (ox < cp.getMinBlockX() || ox > cp.getMaxBlockX() || oz < cp.getMinBlockZ() || oz > cp.getMaxBlockZ()) continue;
                if (p.inTemplate(ox, oz, 0)) continue;
                m.set(ox, sea - 1, oz);
                if (!level.getBlockState(m).blocksMotion()) continue;   // water or open: nothing to face
                // a bank is land that goes on: a speck of natural ground (an islet's edge, a sandbar) in front of an open mouth
                // is cut down to the basin floor instead of faced, so no lone quay post stands in the harbour mouth
                boolean bank = true;
                for (int k = 1; k <= 4 && bank; k++) { m.set(ox + d[0] * k, sea - 1, oz + d[1] * k); bank = level.getBlockState(m).blocksMotion(); }
                if (!bank) {
                    for (int y = Math.max(base + 8, sea + 4); y >= sea - 6; y--) { m.set(ox, y, oz); level.setBlock(m, y >= sea ? air : water, 2); }
                    m.set(ox, sea - 7, oz);
                    if (!level.getBlockState(m).blocksMotion()) level.setBlock(m, Blocks.SAND.defaultBlockState(), 2);
                    continue;
                }
                for (int y = base - 1; y >= sea - 8; y--) {
                    m.set(ox, y, oz);
                    if (level.getBlockState(m).blocksMotion()) level.setBlock(m, quay(ox, y, oz), 2);
                }
            }
        }
        // 2d. A working port in the harbour: wharves, jetties with boats, quay furniture, a breakwater with a lighthouse.
        if (coastal) try { CityHarbour.place(level, cp, p, harbour, sea, base); } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] {}: harbour dressing failed in chunk {}: {}", p.town.name, cp, e.toString()); }
        // 3. Exit corridors: pave from the city edge to the first through street (sidewalk at the sides).
        for (Exit e : p.exits) {
            int[] c = e.corridor;
            if (c == null) continue;
            boolean alongX = e.out.getAxis() == Direction.Axis.Z; // the corridor runs north-south: across is x
            int w = alongX ? c[2] - c[0] + 1 : c[3] - c[1] + 1;
            for (int x = Math.max(x0, c[0]); x <= Math.min(x1, c[2]); x++) for (int z = Math.max(z0, c[1]); z <= Math.min(z1, c[3]); z++) {
                int a = alongX ? x - c[0] : z - c[1];
                boolean walk = w >= 5 && (a == 0 || a == w - 1);
                m.set(x, base, z);
                level.setBlock(m, (walk ? Blocks.SMOOTH_STONE : Blocks.GRAY_CONCRETE).defaultBlockState(), 2);
                for (int y = S; y <= S + 10; y++) { m.set(x, y, z); if (!level.getBlockState(m).isAir()) level.setBlock(m, air, 2); }
            }
        }
        // 4. Shopkeepers: a COBBLEVERSE merchant in each Poke Mart (the build has the counter, not the NPC), Nurse Joy.
        for (int[] mc : p.merchants) {
            if (mc[0] < x0 || mc[0] > x1 || mc[1] < z0 || mc[1] > z1) continue;
            String worker = mc[3] == 0 ? "pokemart_shopkeeper" : "nurse_joy";
            StructureTemplate t = level.getServer().getStructureManager().get(ResourceLocation.fromNamespaceAndPath("bca", "stores/store_workers/" + worker)).orElse(null);
            if (t == null) { // COBBLEVERSE isn't installed: the counter stays unstaffed (said once)
                if (!noWorkersSaid) { noWorkersSaid = true; CobbleRegions.LOG.info("[Cobble Regions] COBBLEVERSE store workers (bca:stores/store_workers) aren't installed: city Marts and Centers stay unstaffed"); }
                continue;
            }
            BlockPos at = new BlockPos(mc[0], base + mc[2] - 1, mc[1]);
            StructurePlaceSettings ws = new StructurePlaceSettings().setBoundingBox(chunkBox)
                    .addProcessor(new BlockIgnoreProcessor(List.of(Blocks.JIGSAW, Blocks.AIR, Blocks.STRUCTURE_VOID)));
            t.placeInWorld(level, at, at, ws, RandomSource.create(at.asLong()), 2);
            CobbleRegions.LOG.info("[Cobble Regions] {}: {} at {} {} {}", p.town.name, worker, mc[0], base + mc[2], mc[1]);
        }
    }

    private static volatile boolean noWorkersSaid;
}
