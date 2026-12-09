package dev.cobbleregions.world;

import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Readable names of jigsaw pieces, e.g. "single[left[minecraft:village/plains/houses/plains_small_house_1]]".
 */
public final class PieceNames {
    private PieceNames() {}

    private static final Map<StructurePoolElement, String> CACHE = new ConcurrentHashMap<>();

    /** Lower-case name of the piece's pool element ("" for pieces that aren't jigsaw pieces). */
    public static String of(StructurePiece p) {
        return p instanceof PoolElementStructurePiece pe ? of(pe.getElement()) : "";
    }

    public static String of(StructurePoolElement e) {
        return CACHE.computeIfAbsent(e, k -> k.toString().toLowerCase(Locale.ROOT));
    }
}
