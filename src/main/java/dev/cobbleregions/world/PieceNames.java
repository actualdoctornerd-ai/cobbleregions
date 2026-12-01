package dev.cobbleregions.world;

import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Readable names of jigsaw pieces, e.g. "single[left[ccs:houses/2x2/pokecenter]]". Wrapper elements from other mods
 * (Lithostitched's delegating / limited / guaranteed elements, used by CCS and CTOV) print only a class name, so the
 * element they wrap is looked up by reflection: any field holding a pool element, or a config record with delegate().
 */
public final class PieceNames {
    private PieceNames() {}

    private static final Map<StructurePoolElement, String> CACHE = new ConcurrentHashMap<>();

    /** Lower-case name of the piece's pool element ("" for pieces that aren't jigsaw pieces). */
    public static String of(StructurePiece p) {
        return p instanceof PoolElementStructurePiece pe ? of(pe.getElement()) : "";
    }

    public static String of(StructurePoolElement e) {
        return CACHE.computeIfAbsent(e, k -> unwrap(k, 0).toString().toLowerCase(Locale.ROOT));
    }

    private static StructurePoolElement unwrap(StructurePoolElement e, int depth) {
        if (depth > 6 || e.getClass().getName().startsWith("net.minecraft.")) return e;
        for (Class<?> c = e.getClass(); c != null && c != StructurePoolElement.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(e);
                    if (v instanceof StructurePoolElement inner && inner != e) return unwrap(inner, depth + 1);
                    if (v instanceof Record r) {
                        for (String m : new String[]{"delegate", "element"}) {
                            try {
                                Method mm = r.getClass().getMethod(m);
                                Object inner = mm.invoke(r);
                                if (inner instanceof StructurePoolElement ie) return unwrap(ie, depth + 1);
                            } catch (NoSuchMethodException ignored) {
                            }
                        }
                    }
                } catch (Exception | LinkageError ignored) {
                }
            }
        }
        return e;
    }
}
