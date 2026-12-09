package dev.cobbleregions.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Test support for the K-12 top-ground scan check: a bootstrapped block registry with the vanilla block tags bound (read
 * from the game jar's data/minecraft/tags/block), a one-column fake level, and random columns built from the blocks the
 * scans treat specially.
 */
public final class ScanWorld {
    private ScanWorld() {}

    public static final int MIN = -8, HEIGHT = 56, MAX = MIN + HEIGHT - 1;

    private static boolean ready;

    /** Bootstraps the registries once and binds the vanilla block tags. */
    public static synchronized void init() {
        if (ready) return;
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<String, List<Holder<Block>>> resolved = new HashMap<>();
        for (String t : new String[]{"leaves", "logs", "flowers", "saplings", "slabs", "fences", "walls", "standing_signs", "dirt", "sand",
                "base_stone_overworld", "replaceable", "replaceable_by_trees"}) resolve(t, resolved, new LinkedHashSet<>());
        Map<TagKey<Block>, List<Holder<Block>>> bind = new HashMap<>();
        resolved.forEach((k, v) -> bind.put(TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace(k)), v));
        ((MappedRegistry<Block>) BuiltInRegistries.BLOCK).bindTags(bind);
        if (!Blocks.OAK_LEAVES.defaultBlockState().is(BlockTags.LEAVES) || !Blocks.OAK_LOG.defaultBlockState().is(BlockTags.LOGS)
                || !Blocks.STONE.defaultBlockState().is(BlockTags.BASE_STONE_OVERWORLD) || !Blocks.DANDELION.defaultBlockState().is(BlockTags.FLOWERS))
            throw new IllegalStateException("vanilla block tags not bound");
        ready = true;
    }

    private static List<Holder<Block>> resolve(String tag, Map<String, List<Holder<Block>>> done, Set<String> path) {
        List<Holder<Block>> have = done.get(tag);
        if (have != null) return have;
        if (!path.add(tag)) throw new IllegalStateException("tag cycle at " + tag);
        String res = "data/minecraft/tags/block/" + tag + ".json";
        List<Holder<Block>> out = new ArrayList<>();
        try (InputStream in = Blocks.class.getClassLoader().getResourceAsStream(res)) {
            if (in == null) throw new IllegalStateException("missing " + res);
            for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("values")) {
                String id = e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString();
                if (id.startsWith("#")) {
                    ResourceLocation t = ResourceLocation.parse(id.substring(1));
                    if (t.getNamespace().equals("minecraft")) for (Holder<Block> h : resolve(t.getPath(), done, path)) if (!out.contains(h)) out.add(h);
                } else {
                    ResourceLocation b = ResourceLocation.parse(id);
                    if (BuiltInRegistries.BLOCK.containsKey(b)) {
                        Holder<Block> h = BuiltInRegistries.BLOCK.get(b).builtInRegistryHolder();
                        if (!out.contains(h)) out.add(h);
                    }
                }
            }
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
        path.remove(tag);
        done.put(tag, out);
        return out;
    }

    /** The blocks the scans treat specially, and plain ground and built blocks between them. */
    public static List<BlockState> palette() {
        List<BlockState> p = new ArrayList<>();
        Block[] plain = {Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR, Blocks.WATER, Blocks.LAVA, Blocks.KELP, Blocks.KELP_PLANT, Blocks.SEAGRASS,
                Blocks.TALL_SEAGRASS, Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.DEAD_BUSH, Blocks.DANDELION,
                Blocks.POPPY, Blocks.SUNFLOWER, Blocks.OAK_SAPLING, Blocks.SWEET_BERRY_BUSH, Blocks.CACTUS, Blocks.SUGAR_CANE, Blocks.BAMBOO,
                Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM_BLOCK, Blocks.RED_MUSHROOM_BLOCK, Blocks.MUSHROOM_STEM,
                Blocks.MOSS_CARPET, Blocks.PINK_PETALS, Blocks.COCOA, Blocks.BEE_NEST, Blocks.VINE, Blocks.GLOW_LICHEN, Blocks.HANGING_ROOTS,
                Blocks.OAK_LEAVES, Blocks.SPRUCE_LEAVES, Blocks.AZALEA_LEAVES, Blocks.MANGROVE_ROOTS, Blocks.OAK_LOG, Blocks.SPRUCE_LOG,
                Blocks.STRIPPED_SPRUCE_LOG, Blocks.OAK_WOOD, Blocks.CRIMSON_STEM, Blocks.OAK_FENCE, Blocks.SPRUCE_FENCE, Blocks.COBBLESTONE_WALL,
                Blocks.OAK_SIGN, Blocks.SPRUCE_WALL_SIGN, Blocks.LANTERN, Blocks.CAMPFIRE, Blocks.TORCH, Blocks.LADDER, Blocks.RAIL, Blocks.SNOW_BLOCK,
                Blocks.POWDER_SNOW, Blocks.ICE, Blocks.PACKED_ICE, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL,
                Blocks.MYCELIUM, Blocks.DIRT_PATH, Blocks.MUD, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.STONE,
                Blocks.DEEPSLATE, Blocks.GRANITE, Blocks.TUFF, Blocks.SANDSTONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS,
                Blocks.SPRUCE_PLANKS, Blocks.GLASS, Blocks.GLASS_PANE, Blocks.BEDROCK, Blocks.BASALT, Blocks.MAGMA_BLOCK, Blocks.CHEST,
                Blocks.WHITE_CARPET, Blocks.FARMLAND, Blocks.HAY_BLOCK};
        for (Block b : plain) p.add(b.defaultBlockState());
        for (int l = 1; l <= 8; l++) p.add(Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, l));
        for (Block b : new Block[]{Blocks.OAK_SLAB, Blocks.STONE_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.SPRUCE_SLAB})
            for (SlabType t : SlabType.values()) for (boolean w : new boolean[]{false, true})
                p.add(b.defaultBlockState().setValue(SlabBlock.TYPE, t).setValue(BlockStateProperties.WATERLOGGED, w));
        p.add(Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
        p.add(Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        p.add(Blocks.OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        p.add(Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        p.add(Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        p.add(Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 3));
        p.add(Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        return p;
    }

    /**
     * A random column (index y - MIN): half layered (ground, then a cover of water, plants, snow, road steps, trees and
     * road dressing in random order, then air with stray blocks), half every block random.
     */
    public static BlockState[] column(Random r, List<BlockState> pal) {
        BlockState[] c = new BlockState[HEIGHT];
        if (r.nextBoolean()) {
            for (int i = 0; i < HEIGHT; i++) c[i] = r.nextInt(3) == 0 ? Blocks.AIR.defaultBlockState() : pal.get(r.nextInt(pal.size()));
            return c;
        }
        int ground = r.nextInt(HEIGHT);
        int cover = ground + r.nextInt(12);
        for (int i = 0; i < HEIGHT; i++) {
            if (i < ground) c[i] = r.nextInt(6) == 0 ? pal.get(r.nextInt(pal.size())) : groundBlock(r);
            else if (i < cover) c[i] = pal.get(r.nextInt(pal.size()));
            else c[i] = r.nextInt(10) == 0 ? pal.get(r.nextInt(pal.size())) : Blocks.AIR.defaultBlockState();
        }
        return c;
    }

    private static BlockState groundBlock(Random r) {
        Block[] g = {Blocks.STONE, Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.GRAVEL, Blocks.DIRT_PATH, Blocks.COBBLESTONE, Blocks.DEEPSLATE};
        return g[r.nextInt(g.length)].defaultBlockState();
    }

    /** The WORLD_SURFACE_WG value of a column: one over its top non-air block (MIN if all air). */
    public static int surface(BlockState[] c) {
        for (int i = HEIGHT - 1; i >= 0; i--) if (!c[i].isAir()) return MIN + i + 1;
        return MIN;
    }

    /**
     * A level holding one column (every x, z reads it; void air outside the build height). surfaceHeight is what the
     * WORLD_SURFACE_WG heightmap answers (the real value or a stale one).
     */
    public static WorldGenLevel level(BlockState[] c, int surfaceHeight) {
        return (WorldGenLevel) Proxy.newProxyInstance(ScanWorld.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getBlockState": {
                    int y = ((BlockPos) args[0]).getY();
                    return y < MIN || y > MAX ? Blocks.VOID_AIR.defaultBlockState() : c[y - MIN];
                }
                case "getFluidState": {
                    int y = ((BlockPos) args[0]).getY();
                    return (y < MIN || y > MAX ? Blocks.VOID_AIR.defaultBlockState() : c[y - MIN]).getFluidState();
                }
                case "getMinBuildHeight": return MIN;
                case "getMaxBuildHeight": return MIN + HEIGHT;
                case "getHeight":
                    if (args == null || args.length == 0) return HEIGHT;
                    if (args.length == 3 && args[0] == Heightmap.Types.WORLD_SURFACE_WG) return surfaceHeight;
                    break;
                case "hashCode": return System.identityHashCode(proxy);
                case "equals": return proxy == args[0];
                case "toString": return "ScanWorld.level";
                default: break;
            }
            throw new UnsupportedOperationException(method.toString());
        });
    }
}
