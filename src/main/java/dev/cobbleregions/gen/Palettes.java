package dev.cobbleregions.gen;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Block mixes for road surfaces and tunnel floors, chosen from a route's "surface"/"style" words or its biome. */
public final class Palettes {

    /**
     * core/edge: the road and its ragged shoulders. patch: occasional small patches where the road is worn
     * through to stone or gravel (null = none). Repeating a block in a list makes it more common.
     */
    public record Palette(BlockState[] core, BlockState[] edge, BlockState[] patch) {
        public Palette(BlockState[] core, BlockState[] edge) { this(core, edge, null); }
        public BlockState core(long h) { return core[(int) Long.remainderUnsigned(h >>> 17, core.length)]; }
        public BlockState edge(long h) { return edge[(int) Long.remainderUnsigned(h >>> 23, edge.length)]; }
        /** Core block with worn patches: draws from `patch` inside roughly one in seven 4x4 squares. */
        public BlockState core(long h, int x, int z) {
            if (patch != null) {
                long cell = (x >> 2) * 0x9E3779B97F4A7C15L ^ (z >> 2) * 0xC2B2AE3D27D4EB4FL;
                cell ^= cell >>> 29;
                if (Long.remainderUnsigned(cell, 7) == 0 && ((h >>> 40) & 3) != 0) return patch[(int) Long.remainderUnsigned(h >>> 31, patch.length)];
            }
            return core(h);
        }
    }

    private static final Map<String, Palette> CACHE = new ConcurrentHashMap<>();

    private static BlockState[] mix(Block... blocks) {
        BlockState[] s = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) s[i] = blocks[i].defaultBlockState();
        return s;
    }

    /** Road surface. */
    public static Palette road(String surface, Holder<Biome> biome, boolean cold) {
        String k = surface == null || surface.isBlank() ? fromBiome(biome, cold) : surface.toLowerCase(Locale.ROOT);
        return CACHE.computeIfAbsent("road:" + k, key -> {
            if (has(k, "board", "plank", "wood", "bridge")) return new Palette(mix(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD), mix(Blocks.MUD, Blocks.COARSE_DIRT, Blocks.MUDDY_MANGROVE_ROOTS), mix(Blocks.MUD, Blocks.PACKED_MUD));
            if (has(k, "asphalt")) return new Palette(mix(Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE_POWDER), mix(Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE), mix(Blocks.GRAY_CONCRETE_POWDER, Blocks.LIGHT_GRAY_CONCRETE));
            if (has(k, "paved", "city")) return new Palette(mix(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.ANDESITE), mix(Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.COARSE_DIRT), mix(Blocks.MOSSY_STONE_BRICKS, Blocks.COBBLESTONE, Blocks.GRAVEL));
            if (has(k, "brick")) return new Palette(mix(Blocks.BRICKS, Blocks.BRICKS, Blocks.STONE_BRICKS), mix(Blocks.GRAVEL, Blocks.COARSE_DIRT));
            if (has(k, "red sand", "red_sand", "terracotta")) return new Palette(mix(Blocks.SMOOTH_RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.RED_SAND, Blocks.CUT_RED_SANDSTONE), mix(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA), mix(Blocks.TERRACOTTA, Blocks.GRAVEL));
            if (has(k, "sand")) return new Palette(mix(Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SAND), mix(Blocks.SAND, Blocks.SANDSTONE, Blocks.SAND), mix(Blocks.SAND, Blocks.GRAVEL, Blocks.SAND));
            if (has(k, "snow", "ice")) return new Palette(mix(Blocks.SNOW_BLOCK, Blocks.SNOW_BLOCK, Blocks.SNOW_BLOCK, Blocks.GRAVEL, Blocks.PACKED_ICE), mix(Blocks.GRAVEL, Blocks.SNOW_BLOCK, Blocks.COARSE_DIRT), mix(Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.STONE));
            if (has(k, "mud")) return new Palette(mix(Blocks.PACKED_MUD, Blocks.PACKED_MUD, Blocks.MUD_BRICKS, Blocks.MUD), mix(Blocks.MUD, Blocks.COARSE_DIRT), mix(Blocks.MUD, Blocks.ROOTED_DIRT));
            if (has(k, "cobble", "stone", "rock")) return new Palette(mix(Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.GRAVEL, Blocks.STONE, Blocks.TUFF), mix(Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.STONE), mix(Blocks.MOSSY_COBBLESTONE, Blocks.GRAVEL, Blocks.ANDESITE));
            if (has(k, "gravel")) return new Palette(mix(Blocks.GRAVEL, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.DIRT_PATH), mix(Blocks.GRAVEL, Blocks.COARSE_DIRT), mix(Blocks.COBBLESTONE, Blocks.ANDESITE));
            if (has(k, "moss")) return new Palette(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.ROOTED_DIRT, Blocks.MOSS_BLOCK), mix(Blocks.MOSS_BLOCK, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT), mix(Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK, Blocks.MUD));
            if (has(k, "forest")) return new Palette(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT), mix(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.DIRT_PATH, Blocks.ROOTED_DIRT), mix(Blocks.MOSSY_COBBLESTONE, Blocks.GRAVEL, Blocks.COARSE_DIRT));
            return new Palette(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.PACKED_MUD),
                    mix(Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.GRAVEL), mix(Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.COARSE_DIRT));
        });
    }

    private static final Map<Block, BlockState> SLABS = new java.util.HashMap<>();
    static {
        Block[][] m = {
            {Blocks.COBBLESTONE, Blocks.COBBLESTONE_SLAB}, {Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_SLAB},
            {Blocks.ANDESITE, Blocks.ANDESITE_SLAB}, {Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_SLAB},
            {Blocks.STONE, Blocks.STONE_SLAB}, {Blocks.TUFF, Blocks.TUFF_SLAB},
            {Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB}, {Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICK_SLAB},
            {Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_SLAB}, {Blocks.BRICKS, Blocks.BRICK_SLAB},
            {Blocks.SANDSTONE, Blocks.SANDSTONE_SLAB}, {Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_SLAB}, {Blocks.CUT_SANDSTONE, Blocks.CUT_SANDSTONE_SLAB},
            {Blocks.RED_SANDSTONE, Blocks.RED_SANDSTONE_SLAB}, {Blocks.SMOOTH_RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE_SLAB}, {Blocks.CUT_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE_SLAB},
            {Blocks.MUD_BRICKS, Blocks.MUD_BRICK_SLAB}, {Blocks.PACKED_MUD, Blocks.MUD_BRICK_SLAB},
            {Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB}, {Blocks.STRIPPED_SPRUCE_WOOD, Blocks.SPRUCE_SLAB},
            // Loose road blocks get the nearest-looking slab, so every 1-block step on a road has a half step (P1).
            {Blocks.DIRT_PATH, Blocks.MUD_BRICK_SLAB}, {Blocks.COARSE_DIRT, Blocks.MUD_BRICK_SLAB}, {Blocks.ROOTED_DIRT, Blocks.MUD_BRICK_SLAB},
            {Blocks.PODZOL, Blocks.MUD_BRICK_SLAB}, {Blocks.MUD, Blocks.MUD_BRICK_SLAB}, {Blocks.MUDDY_MANGROVE_ROOTS, Blocks.MUD_BRICK_SLAB},
            {Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE_SLAB}, {Blocks.GRAVEL, Blocks.COBBLESTONE_SLAB},
            {Blocks.SAND, Blocks.SMOOTH_SANDSTONE_SLAB}, {Blocks.RED_SAND, Blocks.SMOOTH_RED_SANDSTONE_SLAB},
            {Blocks.TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE_SLAB}, {Blocks.ORANGE_TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE_SLAB},
            {Blocks.GRAY_CONCRETE, Blocks.SMOOTH_STONE_SLAB}, {Blocks.GRAY_CONCRETE_POWDER, Blocks.SMOOTH_STONE_SLAB},
            {Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE_SLAB}, {Blocks.SMOOTH_STONE, Blocks.SMOOTH_STONE_SLAB},
        };
        for (Block[] e : m) SLABS.put(e[0], e[1].defaultBlockState());
        BlockState halfSnow = Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 4);
        SLABS.put(Blocks.SNOW_BLOCK, halfSnow);
        SLABS.put(Blocks.PACKED_ICE, halfSnow);
    }

    /** A half-height step to put on this road block where the road climbs one block, or null (not a road block). */
    public static BlockState slabFor(BlockState road) { return SLABS.get(road.getBlock()); }

    /** Tunnel floor. */
    public static Palette tunnel(String style) {
        String k = style == null ? "stone" : style.toLowerCase(Locale.ROOT);
        return CACHE.computeIfAbsent("tunnel:" + k, key -> {
            if (has(k, "ice", "frozen", "snow")) return new Palette(mix(Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK), mix(Blocks.PACKED_ICE));
            if (has(k, "crystal", "amethyst", "moon")) return new Palette(mix(Blocks.CALCITE, Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.AMETHYST_BLOCK), mix(Blocks.CALCITE));
            if (has(k, "dark", "deep")) return new Palette(mix(Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE, Blocks.TUFF), mix(Blocks.TUFF));
            if (has(k, "sand", "desert")) return new Palette(mix(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SAND), mix(Blocks.SANDSTONE));
            if (has(k, "lava", "volcan", "magma", "fire")) return new Palette(mix(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.BASALT), mix(Blocks.BASALT));
            return new Palette(mix(Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.STONE), mix(Blocks.STONE));
        });
    }

    /** A side trail's path through a natural cave (C-04), by the cave's style. */
    public static Palette trail(String style) {
        String k = style == null ? "stone" : style.toLowerCase(Locale.ROOT);
        return CACHE.computeIfAbsent("trail:" + k, key -> {
            if (has(k, "ice", "frozen", "snow")) return new Palette(mix(Blocks.SNOW_BLOCK, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE), mix(Blocks.SNOW_BLOCK));
            if (has(k, "dark", "deep")) return new Palette(mix(Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF), mix(Blocks.TUFF));
            if (has(k, "sand", "desert")) return new Palette(mix(Blocks.SAND, Blocks.SANDSTONE), mix(Blocks.SAND));
            if (has(k, "lava", "volcan", "magma", "fire")) return new Palette(mix(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.BLACKSTONE), mix(Blocks.BLACKSTONE));
            return new Palette(mix(Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.PACKED_MUD), mix(Blocks.COARSE_DIRT));
        });
    }

    /** The rock a natural cave's exposed walls are turned into (C-04), or null for a plain stone cave (left as it is). */
    public static BlockState[] caveWall(String style) {
        String k = style == null ? "stone" : style.toLowerCase(Locale.ROOT);
        if (has(k, "ice", "frozen", "snow")) return WALL_ICE;
        if (has(k, "dark", "deep")) return WALL_DARK;
        if (has(k, "lava", "volcan", "magma", "fire")) return WALL_VOLCANIC;
        if (has(k, "crystal", "amethyst", "moon")) return WALL_CRYSTAL;
        if (has(k, "sand", "desert")) return WALL_SAND;
        return null;
    }
    private static final BlockState[] WALL_ICE = mix(Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK);
    private static final BlockState[] WALL_DARK = mix(Blocks.DEEPSLATE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE);
    private static final BlockState[] WALL_VOLCANIC = mix(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK);
    private static final BlockState[] WALL_CRYSTAL = mix(Blocks.CALCITE, Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.AMETHYST_BLOCK);
    private static final BlockState[] WALL_SAND = mix(Blocks.SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE);

    /** Route surface from the biome name, so it works for vanilla and Terralith biomes alike. */
    static String fromBiome(Holder<Biome> biome, boolean cold) {
        String id = biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (has(id, "swamp", "marsh", "bog", "mangrove")) return "boardwalk";
        if (has(id, "badlands", "mesa", "bryce", "red_oasis")) return "red sand";
        if (has(id, "desert", "sand", "dune", "oasis", "beach")) return "sand";
        if (cold || has(id, "snow", "frozen", "ice", "wintry", "glacial", "siberian")) return "snow";
        if (has(id, "peak", "mountain", "cliff", "highland", "slope", "alpine", "rocky", "volcanic", "stony", "crater", "caldera", "spires")) return "cobble";
        if (has(id, "jungle", "rainforest", "cloud_forest", "lush")) return "moss path";
        if (has(id, "forest", "taiga", "grove", "woods", "birch", "pine", "redwood", "orchard")) return "forest path";
        return "dirt path";
    }

    private static boolean has(String s, String... words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }
}
