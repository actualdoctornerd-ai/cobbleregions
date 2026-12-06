package dev.cobbleregions.gen;

import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

/**
 * Finishes roads after Minecraft has placed trees and plants (end of the features stage):
 * <ul>
 *   <li>clears plants, snow and overhanging leaves/branches off the road, also in the ring around the chunk
 *       (a neighbour's trees can reach in after this chunk was done);</li>
 *   <li>half steps (slabs, or half snow) where a paved road climbs one block;</li>
 *   <li>fence rails along bridge decks, with a lantern every 8 blocks;</li>
 *   <li>a signpost where each route leaves a town ("Route 29 / to Cherrygrove"), lamp posts for the first
 *       stretch out of town, and a campfire rest stop every ~600 blocks on long routes.</li>
 * </ul>
 * Everything is placed from the road's own geometry and name, so each chunk agrees with its neighbours.
 */
public final class RoadDecorator {

    private static final int HEADROOM = 5;
    public static final int NONE = Integer.MIN_VALUE;

    private RoadDecorator() {}

    public static void decorate(WorldGenLevel level, ChunkAccess chunk) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return;
        ChunkPos cp = chunk.getPos();
        WaterDecks.place(s, level, cp); // before the waystones: a Center on the water gets its deck first
        Waystones.place(s, level, cp);
        Waystones.placeCaves(s, level, cp);
        RouteCenters.place(s, level, cp);
        PortDecorator.place(s, level, cp);
        SetPieces.decorate(s, level, cp);   // cable car, solar walkway (the Glitter Lighthouse is built with Olivine's pier)
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        boolean any = false;
        for (Places p : s.places) for (Places.Road r : p.roads) if (r.near(x0, z0, x0 + 15, z0 + 15, r.halfWidth() + 24)) { any = true; break; }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        joinStreets(s, level, m, x0, z0);   // (a connector can lie far from its route's own line)
        if (!any) return;

        // 1. Clear the road (this chunk plus an 8-block ring).
        for (int x = x0 - 8; x < x0 + 24; x++) for (int z = z0 - 8; z < z0 + 24; z++) {
            Places.Column c = s.column(x, z);
            if (!roadHere(c, 1.0)) continue;
            int top = ground(level, m, x, z, c.flatH());
            if (top == NONE) continue;
            for (int y = top + 1; y <= top + HEADROOM; y++) {
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (isClutter(st) || st.is(BlockTags.LOGS)) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        // 2. Half steps and 3. bridge rails (this chunk only).
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            Places.Column c = s.column(x, z);
            boolean deckRing = c.road() != null && c.onBridge() && c.town() == null && c.deckEdge() <= 1.0;
            if (!roadHere(c, 0) && !deckRing) continue;
            int top = ground(level, m, x, z, c.flatH());
            if (top == NONE) continue;
            if (isRail(s, level, m, x, z)) { rail(s, level, m, x, top, z); continue; }
            m.set(x, top, z);
            BlockState slab = Palettes.slabFor(level.getBlockState(m));
            if (slab == null) continue;
            m.set(x, top + 1, z);
            if (!level.getBlockState(m).isAir()) continue;
            // R-01: no half step where the road also falls a block on the other side onto a block that gets none (dirt
            // path, gravel): the slab turned two 1-block steps into a half step and a 1.5-block step (Route 22-23).
            boolean lowerBare = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                Places.Column nc = s.column(nx, nz);
                if (!roadHere(nc, 0.5)) continue;
                int ng = ground(level, m, nx, nz, nc.flatH());
                if (ng == top - 1) { m.set(nx, ng, nz); if (Palettes.slabFor(level.getBlockState(m)) == null) { lowerBare = true; break; } }
            }
            if (lowerBare) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                Places.Column nc = s.column(nx, nz);
                if (!roadHere(nc, 0.5)) continue;
                if (ground(level, m, nx, nz, nc.flatH()) == top + 1) {
                    m.set(x, top + 1, z);
                    level.setBlock(m, slab, 2);
                    break;
                }
            }
        }

        // 4. Signposts, lamp posts and rest stops; a signpost at each fork (e.g. the two Leagues at Indigo Plateau).
        for (Places p : s.places) for (Places.Fork f : p.forks) guard(null, "fork sign", () -> forkSign(s, level, m, cp, f));
        for (Places p : s.places) for (Places.Road r : p.roads) {
            if (!r.near(x0, z0, x0 + 15, z0 + 15, r.halfWidth() + 24)) continue;
            double L = r.length();
            if (L < 40) continue;
            Places.Town a = r.startTown(), b = r.endTown();
            final Places.Town ta = a, tb = b;
            guard(r, "signpost", () -> { if (ta != null) signpost(s, level, m, cp, r, 10, 1, tb); });
            guard(r, "signpost", () -> { if (tb != null) signpost(s, level, m, cp, r, L - 10, -1, ta); });
            for (int end = 0; end < 2; end++) {
                if ((end == 0 ? a : b) == null) continue;
                int i = 0;
                for (double d = 24; d <= 150 && d < L / 2; d += 32, i++) {
                    double sAt = end == 0 ? d : L - d;
                    final double at = sAt; final int side = (i % 2 == 0) ? 1 : -1;
                    guard(r, "lamp post", () -> lampPost(s, level, m, cp, r, at, side));
                }
            }
            double[][] stops = restStops(r);
            for (double[] st : stops) guard(r, "rest stop", () -> restStop(s, level, m, cp, r, st[0], (int) st[1]));
        }
    }

    private static void guard(Places.Road r, String what, Runnable job) {
        try {
            job.run();
        } catch (Exception e) {
            dev.cobbleregions.CobbleRegions.LOG.warn("[Cobble Regions] {}: {} failed: {}", r == null ? "fork" : r.name, what, e.toString());
        }
    }

    /** Rest stops on a long route: {arc length, side}. */
    public static double[][] restStops(Places.Road r) {
        double L = r.length();
        if (L <= 700) return new double[0][];
        java.util.List<double[]> out = new java.util.ArrayList<>();
        Random rnd = new Random(r.name.hashCode() * 0x5DEECE66DL + 11);
        for (double sAt = 300 + rnd.nextDouble() * 150; sAt < L - 250; sAt += 550 + rnd.nextDouble() * 200) {
            boolean side = rnd.nextBoolean();
            if (!Double.isNaN(r.padS) && Math.abs(sAt - r.padS) < 120) continue; // the Pokemon Center is the rest stop here
            out.add(new double[]{sAt, side ? 1 : -1});
        }
        return out.toArray(new double[0][]);
    }

    // ------------------------------------------------------------------------------------ pieces

    /**
     * R-03: in a town, the route's last stretch (and its connector to the streets) is painted before the village's
     * pieces are placed, and a street piece's grass verge went back over it: the road stopped 3-6 blocks short of the
     * paving (Viridian). Its core is re-laid as path where it is grass or dirt again (this chunk only).
     */
    private static void joinStreets(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, int x0, int z0) {
        boolean town = false;
        for (int[] q : new int[][]{{0, 0}, {15, 0}, {0, 15}, {15, 15}, {8, 8}}) if (s.column(x0 + q[0], z0 + q[1]).town() != null) { town = true; break; }
        if (!town) return;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            Places.Column c = s.column(x, z);
            if (c.road() == null || c.town() == null || c.roadEdge() > 0 || c.onBridge() || c.tunnel() != null) continue;
            int top = ground(level, m, x, z, c.flatH());
            if (top == NONE || Math.abs(top - Places.surfaceY(c.flatH())) > 2) continue;
            m.set(x, top, z);
            BlockState st = level.getBlockState(m);
            if (!st.is(Blocks.GRASS_BLOCK) && !st.is(Blocks.DIRT) && !st.is(Blocks.PODZOL)) continue;
            m.set(x, top + 1, z);
            if (!level.getBlockState(m).isAir() && !isClutter(level.getBlockState(m))) continue;
            if (isClutter(level.getBlockState(m))) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
            m.set(x, top, z);
            level.setBlock(m, Blocks.DIRT_PATH.defaultBlockState(), 2);
        }
    }

    private static boolean roadHere(Places.Column c, double maxEdge) {
        if (c.road() == null || c.roadEdge() > maxEdge) return false;
        if (c.town() != null) return false; // in a town the village's own streets rule: no clearing, half steps or rails on them
        return c.tunnel() == null || c.tunnelD() >= CobbleRegionsState.tunnelHalfWidth(c.tunnel());
    }

    /** A bridge deck block at the edge of the road: over water, or on a bridge span. */
    private static boolean isRail(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z) {
        Places.Column c = s.column(x, z);
        if (c.road() == null) return false;
        if (c.onBridge()) {
            if (c.deckEdge() > 1.0 || c.deckEdge() <= 0) return false; // rails on the deck's outer ring
            if (c.town() != null) return false;
            m.set(x, (int) c.deck(), z);
            return Bridges.isDeck(level.getBlockState(m));
        }
        if (c.roadEdge() > 0 || c.roadEdge() <= -1.0) return false;
        int top = ground(level, m, x, z, c.flatH());
        if (top == NONE) return false;
        m.set(x, top, z);
        if (!level.getBlockState(m).is(Blocks.SPRUCE_PLANKS)) return false;
        m.set(x, top - 1, z);
        return !level.getBlockState(m).getFluidState().isEmpty();
    }

    private static void rail(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int top, int z) {
        Places.Column here = s.column(x, z);
        if (here.onBridge()) top = (int) here.deck();
        boolean stone = here.bridge() == Bridges.STONE;
        boolean[] link = new boolean[4];
        int k = 0;
        for (Direction d : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST})
            link[k++] = isRail(s, level, new BlockPos.MutableBlockPos(), x + d.getStepX(), z + d.getStepZ());
        boolean alongX = link[1] && link[3], alongZ = link[0] && link[2];
        boolean post = (alongX && Math.floorMod(x, 8) == 0) || (alongZ && !alongX && Math.floorMod(z, 8) == 0);
        BlockState fence;
        if (stone) {
            net.minecraft.world.level.block.state.properties.WallSide on = net.minecraft.world.level.block.state.properties.WallSide.LOW,
                    off = net.minecraft.world.level.block.state.properties.WallSide.NONE;
            boolean straight = (alongX && !link[0] && !link[2]) || (alongZ && !link[1] && !link[3]);
            fence = Blocks.STONE_BRICK_WALL.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallBlock.NORTH_WALL, link[0] ? on : off).setValue(net.minecraft.world.level.block.WallBlock.EAST_WALL, link[1] ? on : off)
                    .setValue(net.minecraft.world.level.block.WallBlock.SOUTH_WALL, link[2] ? on : off).setValue(net.minecraft.world.level.block.WallBlock.WEST_WALL, link[3] ? on : off)
                    .setValue(net.minecraft.world.level.block.WallBlock.UP, post || !straight);
        } else {
            fence = Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, link[0]).setValue(CrossCollisionBlock.EAST, link[1])
                    .setValue(CrossCollisionBlock.SOUTH, link[2]).setValue(CrossCollisionBlock.WEST, link[3]);
        }
        m.set(x, top + 1, z);
        level.setBlock(m, fence, 2);
        if (post) {
            m.set(x, top + 2, z);
            level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2);
        }
    }

    /** {blockX, blockZ, ground y, centre x, centre z, tangent x, tangent z} beside the road, or null if not in this chunk / unsuitable. */
    private static int[] beside(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Places.Road r, double sAt, int side, double extra) {
        double[] q = r.at(sAt);
        double off = r.halfWidthAt(sAt) + extra;
        int bx = (int) Math.floor(q[0] - q[3] * side * off), bz = (int) Math.floor(q[1] + q[2] * side * off);
        if ((bx >> 4) != cp.x || (bz >> 4) != cp.z) return null;
        Places.Column c = s.column(bx, bz);
        if ((c.road() != null && c.roadEdge() <= 0.5) || c.hasWater() || c.cavern() != null) return null;
        Places.Column centre = s.column((int) Math.floor(q[0]), (int) Math.floor(q[1]));
        if (centre.onBridge() || c.onBridge()) return null; // nothing beside a bridge: the ground may be far below
        int g = ground(level, m, bx, bz, Math.max(c.flatH(), centre.flatH()));
        if (g == NONE) return null;
        m.set(bx, g, bz);
        BlockState st = level.getBlockState(m);
        if (!st.getFluidState().isEmpty() || !st.isSolid()) return null;
        return new int[]{bx, bz, g, (int) Math.floor(q[0]), (int) Math.floor(q[1])};
    }

    private static void clearFor(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int g, int z, int h) {
        for (int y = g + 1; y <= g + h; y++) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (isClutter(st) || st.is(BlockTags.LOGS)) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static void signpost(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Places.Road r, double sAt, int side, Places.Town other) {
        int[] p = beside(s, level, m, cp, r, sAt, side, 1.5);
        if (p == null) return;
        int x = p[0], z = p[1], g = p[2];
        clearFor(level, m, x, g, z, 3);
        m.set(x, g + 1, z);
        level.setBlock(m, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
        double dx = p[3] + 0.5 - (x + 0.5), dz = p[4] + 0.5 - (z + 0.5);
        int rot = Math.floorMod((int) Math.round(Math.atan2(-dx, dz) / (Math.PI * 2) * 16), 16);
        m.set(x, g + 2, z);
        level.setBlock(m, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), 2);
        if (level.getBlockEntity(m.immutable()) instanceof SignBlockEntity sign) {
            SignText text = new SignText().setMessage(1, Component.literal(r.name));
            if (other != null) text = text.setMessage(2, Component.literal("to " + other.name));
            // Load the text like a saved sign: setText() would try to notify a world the chunk doesn't have yet.
            var ops = level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(ops, text).getOrThrow());
            tag.putBoolean("is_waxed", true);
            sign.loadCustomOnly(tag, level.registryAccess());
        }
    }

    /** A signpost at a fork, just past the split between the branches, facing the arriving road: "< Johto League". */
    private static void forkSign(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Places.Fork f) {
        int x = (int) Math.floor(f.x() + f.ux() * 9), z = (int) Math.floor(f.z() + f.uz() * 9);
        if ((x >> 4) != cp.x || (z >> 4) != cp.z) return;
        Places.Column c = s.column(x, z);
        if (c.road() != null && c.roadEdge() <= 0.5) {   // a branch runs over the spot: step back to the split's side
            x = (int) Math.floor(f.x() + f.ux() * 4 + f.uz() * 6); z = (int) Math.floor(f.z() + f.uz() * 4 - f.ux() * 6);
            if ((x >> 4) != cp.x || (z >> 4) != cp.z) return;
        }
        int g = ground(level, m, x, z, s.column(x, z).flatH());
        if (g == NONE) return;
        clearFor(level, m, x, g, z, 3);
        m.set(x, g + 1, z);
        level.setBlock(m, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
        // face back down the arriving road
        int rot = Math.floorMod((int) Math.round(Math.atan2(f.ux(), -f.uz()) / (Math.PI * 2) * 16), 16);
        m.set(x, g + 2, z);
        level.setBlock(m, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), 2);
        if (level.getBlockEntity(m.immutable()) instanceof SignBlockEntity sign) {
            SignText text = new SignText().setMessage(0, Component.literal(f.name()));
            // left of a traveller heading (ux, uz) is (uz, -ux)
            int line = 1;
            for (int i = 0; i < f.labels().size() && line < 4; i++, line++) {
                double[] d = f.dirs().get(i);
                boolean left = d[0] * f.uz() - d[1] * f.ux() > 0;
                text = text.setMessage(line, Component.literal(left ? "< " + f.labels().get(i) : f.labels().get(i) + " >"));
            }
            var ops = level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(ops, text).getOrThrow());
            tag.putBoolean("is_waxed", true);
            sign.loadCustomOnly(tag, level.registryAccess());
        }
    }

    private static void lampPost(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Places.Road r, double sAt, int side) {
        int[] p = beside(s, level, m, cp, r, sAt, side, 1.5);
        if (p == null) return;
        int x = p[0], z = p[1], g = p[2];
        clearFor(level, m, x, g, z, 4);
        for (int y = g + 1; y <= g + 2; y++) { m.set(x, y, z); level.setBlock(m, Blocks.SPRUCE_FENCE.defaultBlockState(), 2); }
        m.set(x, g + 3, z);
        level.setBlock(m, Blocks.LANTERN.defaultBlockState(), 2);
    }

    private static void restStop(CobbleRegionsState s, WorldGenLevel level, BlockPos.MutableBlockPos m, ChunkPos cp, Places.Road r, double sAt, int side) {
        int[] p = beside(s, level, m, cp, r, sAt, side, 6);
        if (p == null) return;
        int x = p[0], z = p[1], g = p[2];
        double[] q = r.at(sAt);
        int tx = (int) Math.round(q[2] * 2), tz = (int) Math.round(q[3] * 2);
        if (tx == 0 && tz == 0) tx = 2;
        // Benches either side of the fire, along the road; skip the stop unless the ground is level enough.
        int[][] spots = {{x + tx, z + tz}, {x - tx, z - tz}};
        int[] gy = new int[2];
        for (int i = 0; i < 2; i++) {
            Places.Column c = s.column(spots[i][0], spots[i][1]);
            if ((c.road() != null && c.roadEdge() <= 1.5) || c.hasWater()) return;
            gy[i] = ground(level, m, spots[i][0], spots[i][1], g);
            if (gy[i] == NONE || Math.abs(gy[i] - g) > 1) return;
            m.set(spots[i][0], gy[i], spots[i][1]);
            if (!level.getBlockState(m).getFluidState().isEmpty()) return;
        }
        clearFor(level, m, x, g, z, 4);
        m.set(x, g + 1, z);
        level.setBlock(m, Blocks.CAMPFIRE.defaultBlockState(), 2);
        Direction.Axis axis = Math.abs(q[2]) > Math.abs(q[3]) ? Direction.Axis.Z : Direction.Axis.X; // bench across the road direction
        for (int i = 0; i < 2; i++) {
            clearFor(level, m, spots[i][0], gy[i], spots[i][1], 3);
            m.set(spots[i][0], gy[i] + 1, spots[i][1]);
            level.setBlock(m, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
        }
    }

    // ------------------------------------------------------------------------------------ helpers

    /** Top solid ground (skipping air, plants, leaves, branches and road steps), or NONE. */
    public static int ground(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, double hint) {
        int max = level.getMaxBuildHeight() - 1, min = level.getMinBuildHeight();
        int from = Math.max((int) hint + 30, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 1);
        for (int y = Math.min(max, from); y > min; y--) {
            m.set(x, y, z);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || isClutter(st) || isStep(st) || isDecor(st)) continue;
            return y;
        }
        return NONE;
    }

    /** Things that shouldn't stand on a road: plants, leaves, thin snow, mushrooms, cacti. */
    public static boolean isClutter(BlockState st) {
        if (st.isAir() || !st.getFluidState().isEmpty()) return false;
        if (st.is(Blocks.SNOW)) return st.getValue(SnowLayerBlock.LAYERS) < 4;
        return st.is(BlockTags.LEAVES) || st.canBeReplaced() || st.is(BlockTags.FLOWERS) || st.is(BlockTags.SAPLINGS)
                || st.is(Blocks.CACTUS) || st.is(Blocks.SUGAR_CANE) || st.is(Blocks.BAMBOO) || st.is(Blocks.SWEET_BERRY_BUSH)
                || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK) || st.is(Blocks.MUSHROOM_STEM)
                || st.is(Blocks.MOSS_CARPET) || st.is(Blocks.PINK_PETALS) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)
                || st.getBlock() instanceof net.minecraft.world.level.block.BushBlock || modPlant(st);
    }

    private static final java.util.Map<net.minecraft.world.level.block.Block, Boolean> MOD_PLANTS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Cobblemon berry trees, apricorns, mints and other mods' plants (by block id): clutter on a road like any plant. */
    private static boolean modPlant(BlockState st) {
        return MOD_PLANTS.computeIfAbsent(st.getBlock(), b -> {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b);
            if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("waystones")) return false;
            String n = id.getPath();
            return n.endsWith("_berry") || n.endsWith("_berries") || n.contains("berry_bush") || n.contains("apricorn") || n.endsWith("_mint")
                    || n.contains("flower") || n.contains("mushroom") && !n.contains("block") || n.endsWith("_sapling") || n.contains("revival_herb")
                    || n.contains("medicinal_leek") || n.contains("big_root") || n.contains("energy_root") || n.contains("vivichoke") || n.contains("pep_up");
        });
    }

    /** Logs and the posts, signs, lanterns and fires CobbleRegions puts beside roads: never "ground". */
    private static boolean isDecor(BlockState st) {
        return st.is(BlockTags.LOGS) || st.is(BlockTags.FENCES) || st.is(BlockTags.WALLS) || st.is(BlockTags.STANDING_SIGNS)
                || st.is(Blocks.LANTERN) || st.is(Blocks.CAMPFIRE);
    }

    /** Half steps CobbleRegions places on roads. */
    private static boolean isStep(BlockState st) {
        return st.is(BlockTags.SLABS) || (st.is(Blocks.SNOW) && st.getValue(SnowLayerBlock.LAYERS) >= 4);
    }
}
