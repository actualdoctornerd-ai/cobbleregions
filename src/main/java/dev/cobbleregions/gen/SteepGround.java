package dev.cobbleregions.gen;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * G-11: random structures stay off jagged slopes. Structures are planned before the terrain's blocks exist, but from the
 * same density functions (our land, towns and routes included), so their heights are right; what goes wrong on a steep slope
 * is that a piece takes one height, the ground's at its middle, and hangs out of the hill on one side and is buried on the
 * other. Where many of its pieces would, the structure isn't placed there.
 */
public final class SteepGround {
    private SteepGround() {}

    /** The fall allowed under a piece: this, plus a share of its narrower side. */
    private static final double FALL = 5, FALL_SHARE = 0.3;
    /** Pieces narrower than this (paths, posts) don't count; at most this many pieces are measured. */
    private static final int MIN_SPAN = 6, MAX_PIECES = 16;
    /** Only pieces whose bottom stands within this many blocks of the ground: not those in the sky or deep under it. */
    private static final int NEAR = 24;

    public static boolean tooSteep(StructureStart start, ChunkGenerator gen, RandomState rs, LevelHeightAccessor height) {
        int sea = gen.getSeaLevel(), seen = 0, bad = 0;
        for (StructurePiece p : start.getPieces()) {
            var b = p.getBoundingBox();
            int span = Math.min(b.getXSpan(), b.getZSpan());
            if (span < MIN_SPAN) continue;
            if (seen >= MAX_PIECES) break;
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, sum = 0;
            int mx = (b.minX() + b.maxX()) / 2, mz = (b.minZ() + b.maxZ()) / 2;
            int[][] at = {{mx, mz}, {b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()}};
            for (int[] q : at) {
                int g = gen.getBaseHeight(q[0], q[1], Heightmap.Types.OCEAN_FLOOR_WG, height, rs);
                lo = Math.min(lo, g); hi = Math.max(hi, g); sum += g;
            }
            if (hi < sea || Math.abs(b.minY() - sum / at.length) > NEAR) continue;   // on the seabed, in the sky, or underground
            seen++;
            if (hi - lo > FALL + FALL_SHARE * span) bad++;
        }
        return bad > 0 && bad * 3 >= seen;
    }
}
