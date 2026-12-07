package dev.cobbleregions.gen;

import dev.cobbleregions.world.Town;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Locale;
import java.util.Set;

/**
 * Named Cobblemon Cities &amp; Structures NPCs that belong to one Kanto town. CobbleRegions reuses single CCS buildings
 * elsewhere (cobbleregions:lab, cobbleregions:museum, cobbleregions:game_corner ... wrappers): their NPCs are entities saved in the
 * template, not jigsaw pieces, so the wrapper's pool aliases can't remove them. Professor Oak stays only in Pallet's lab;
 * Team Rocket (grunts, Archer, Giovanni) only in the Kanto towns. Every other NPC (scientists, the Day-Care Man, slot
 * machines, black belts...) is kept.
 */
public final class NpcFilter {
    private NpcFilter() {}

    private static final Set<String> KANTO = Set.of("Pallet", "Viridian", "Pewter", "Cerulean", "Vermilion", "Lavender", "Celadon",
            "Saffron", "Fuchsia", "Cinnabar");

    /** Whether the entity a template is about to place (its Pos already in the world) is left out. */
    public static boolean drop(CompoundTag tag) {
        if (tag == null || !"cobblemon:npc".equals(tag.getString("id"))) return false;
        String who = (tag.getString("CustomName") + " " + tag.getString("ForcedResourceIdentifier")).toLowerCase(Locale.ROOT);
        boolean oak = who.contains("professor oak") || who.contains("prof_oak");
        boolean rocket = who.contains("rocket") || who.contains("giovanni") || who.contains("archer");
        if (!oak && !rocket) return false;
        String town = nearestTown(tag);
        if (town == null) return false; // not a CobbleRegions world
        return oak ? !town.equals("Pallet") : !KANTO.contains(town);
    }

    private static String nearestTown(CompoundTag tag) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !tag.contains("Pos", Tag.TAG_LIST)) return null;
        var pos = tag.getList("Pos", Tag.TAG_DOUBLE);
        double x = pos.getDouble(0), z = pos.getDouble(2);
        String best = null;
        double bd = Double.MAX_VALUE;
        for (Places p : s.places) for (Town t : p.towns) {
            double d = Math.hypot(t.cx - x, t.cz - z);
            if (d < bd) { bd = d; best = t.name; }
        }
        return bd < 1500 ? best : "";
    }
}
