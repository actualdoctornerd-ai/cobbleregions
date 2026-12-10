package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Tunnel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/**
 * C-25: a sign with the cave's name on the wall just inside each surface mouth of a cave route (maintainer, 2026-12-09:
 * signs at the entrances, "on the walls preferably", instead of waystones).
 */
final class CaveSigns {
    private CaveSigns() {}

    /** How far in from the mouth the sign may hang (the first that works), and how high over the floor. */
    private static final int[] IN = {5, 7, 9, 4, 11, 13}, UP = {2, 1, 3};

    static void place(CobbleRegionsState s, WorldGenLevel level, ChunkPos cp) {
        for (Places pl : s.places) for (Tunnel t : pl.tunnels) {
            if (!t.isCave()) continue;
            for (boolean a : new boolean[]{true, false}) {
                if (!t.surfaceEnd(a) || t.length() < 32) continue;
                // one chunk hangs it: the one the first spot's middle is in (the others lie within a chunk of it)
                double[] m = t.pointAt(a ? IN[0] : t.length() - IN[0]);
                if (((int) Math.floor(m[0]) >> 4) != cp.x || ((int) Math.floor(m[1]) >> 4) != cp.z) continue;
                try { hang(s, level, t, a); }
                catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] {}: no cave sign: {}", t.name, e.toString()); }
            }
        }
    }

    private static void hang(CobbleRegionsState s, WorldGenLevel level, Tunnel t, boolean a) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int in : IN) {
            double[] q = t.pointAt(a ? in : t.length() - in);
            int cx = (int) Math.floor(q[0]), cz = (int) Math.floor(q[1]);
            int floor = (int) Math.floor(s.column(cx, cz).tunnelFloor());
            double dx = a ? q[2] : -q[2], dz = a ? q[3] : -q[3];   // into the cave
            // straight out to the side (the compass direction nearest to it): the right-hand wall first
            Direction right = Math.abs(dz) >= Math.abs(dx) ? (dz > 0 ? Direction.WEST : Direction.EAST) : (dx > 0 ? Direction.SOUTH : Direction.NORTH);
            for (Direction out : new Direction[]{right, right.getOpposite()}) for (int up : UP) {
                int y = floor + up, reach = (int) Math.ceil(t.halfWidth() * 1.45) + 3;
                for (int k = 1; k <= reach; k++) {
                    m.set(cx + out.getStepX() * k, y, cz + out.getStepZ() * k);
                    BlockState wall = level.getBlockState(m);
                    if (wall.isAir()) continue;
                    BlockPos at = m.immutable().relative(out.getOpposite());
                    if (k < 3 || !wall.isFaceSturdy(level, m, out.getOpposite()) || !level.getBlockState(at).isAir()) break;
                    write(level, at, out.getOpposite(), t.name);
                    return;
                }
            }
        }
        CobbleRegions.LOG.debug("[Cobble Regions] {}: no wall for a sign at mouth {}", t.name, a ? "A" : "B");
    }

    /** C-29: a torch on the wall over the sign, so it is seen in the dark. */
    private static void torch(WorldGenLevel level, BlockPos sign, Direction facing) {
        BlockPos up = sign.above(), wall = up.relative(facing.getOpposite());
        if (!level.getBlockState(up).isAir()) return;
        if (!level.getBlockState(wall).isFaceSturdy(level, wall, facing)) {
            if (!level.getBlockState(wall).isAir()) return;
            level.setBlock(wall, level.getBlockState(wall.below()), 2);   // the rock the sign hangs on, one block higher
        }
        level.setBlock(up, Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, facing), 2);
    }

    private static void write(WorldGenLevel level, BlockPos at, Direction facing, String label) {
        torch(level, at, facing);
        level.setBlock(at, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), 2);
        if (!(level.getBlockEntity(at) instanceof SignBlockEntity sign)) return;
        List<String> lines = lines(caveName(label));
        SignText text = new SignText();
        int first = lines.size() > 2 ? 0 : 1;
        for (int i = 0; i < lines.size() && first + i < 4; i++) text = text.setMessage(first + i, Component.literal(lines.get(i)));
        // Load the text like a saved sign: setText() would try to notify a world the chunk doesn't have yet.
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        CompoundTag tag = new CompoundTag();
        tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(ops, text).getOrThrow());
        tag.putBoolean("is_waxed", true);
        sign.loadCustomOnly(tag, level.registryAccess());
    }

    /** "3-4 / Mt. Moon" to "Mt. Moon": the label's first part that isn't route numbers ("Route 207/208 Cave" if none). */
    static String caveName(String label) {
        String n = label.replaceFirst(" entrance( \\(\\d+\\))?$", "");
        for (String part : n.split(" / ")) if (part.chars().anyMatch(Character::isLetter)) return part.trim();
        return "Route " + n.trim() + " Cave";
    }

    /** The name on lines of at most 15 characters (a sign's width). */
    static List<String> lines(String name) {
        List<String> out = new ArrayList<>();
        for (String w : name.split(" ")) {
            int last = out.size() - 1;
            if (last >= 0 && out.get(last).length() + 1 + w.length() <= 15) out.set(last, out.get(last) + " " + w);
            else out.add(w);
        }
        return out;
    }
}
