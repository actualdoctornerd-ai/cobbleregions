package dev.cobbleregions.world;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/**
 * What a village piece is, from words in its template name (PieceNames): the one place these word lists live.
 * Words match anywhere in the lower-case name, e.g. "cobblemon:villages/oak/pokecenter".
 */
public final class PieceKinds {
    private PieceKinds() {}

    /** Streets, decorations, NPC spots and other pieces that are not buildings. */
    private static final String[] STREET = {"street", "road", "path", "decor", "lamp", "terminator", "villager", "worker",
            "shopkeeper", "empty", "fallback", "animal", "bench", "well", "foundation", "tree", "berry", "city_npc"};
    /** Open lots that are not houses: farms, plazas, ponds, camps... (a town's building count leaves them out). */
    private static final String[] OPEN = {"town_center", "waystone", "farm", "field", "plot", "crop", "pasture", "garden",
            "pen_", "_pen", "pond", "fountain", "statue", "plaza", "meeting", "camp", "tent"};
    /** Further small things the grounding check leaves out (flowers, signs, fences...). */
    private static final String[] SMALL = {"flower", "_npc", "npc/", "light", "sign", "fence", "wall"};
    /** Pieces never replaced or cut: centres, Pokemon Centers, marts, stores and other landmarks. */
    private static final String[] PROTECTED = {"pokecenter", "poke_center", "pokemart", "poke_mart", "mart", "store", "shop", "market",
            "department", "battle", "academy", "lodge", "church", "tavern", "center", "centre", "meeting", "gym", "temple", "library"};
    private static final String[] CENTER = {"pokecenter", "poke_center", "pokemon_center"};
    private static final String[] MART = {"pokemart", "poke_mart", "department_store"};
    private static final String[] FARM = {"farm", "/wheat", "/potato", "/carrot", "/sugarcane", "/beetroot", "/crop", "/field"};

    public static String name(StructurePiece p) { return PieceNames.of(p); }

    private static boolean has(String n, String[] words) {
        for (String w : words) if (n.contains(w)) return true;
        return false;
    }

    /** A jigsaw piece at least 6x6 that is not a street or decoration. */
    public static boolean isBuilding(StructurePiece p) {
        if (!(p instanceof PoolElementStructurePiece)) return false;
        BoundingBox b = p.getBoundingBox();
        return b.getXSpan() * b.getZSpan() >= 36 && !has(name(p), STREET);
    }

    /** A building that counts as a house of the town (not a farm, plaza or the like). */
    public static boolean isHouse(StructurePiece p) { return isBuilding(p) && !has(name(p), OPEN); }

    /** Not a building for the grounding check: streets, open lots and small things. */
    public static boolean isGroundDetail(String n) { return has(n, STREET) || has(n, OPEN) || has(n, SMALL); }

    public static boolean isProtected(StructurePiece p) { return p instanceof PoolElementStructurePiece && has(name(p), PROTECTED); }

    /** A Poke Mart or department store, by its template name. */
    public static boolean isMart(StructurePiece p) { return p instanceof PoolElementStructurePiece && has(name(p), MART); }

    /** A department store (it stands in for a town's Poke Mart). */
    public static boolean isStore(StructurePiece p) { return isMart(p) && name(p).contains("department_store"); }

    public static boolean isCenter(String n) { return has(n, CENTER); }

    /** The red Pokemon Center (BCA's), not a village style's own. */
    public static boolean isRedCenter(String n) { return isCenter(n) && n.contains("bca:"); }

    /** A fenced crop plot. */
    public static boolean isFarm(StructurePiece p) { return p instanceof PoolElementStructurePiece && has(name(p), FARM); }
}
