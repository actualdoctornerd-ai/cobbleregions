package dev.cobbleregions.gen;

import dev.cobbleregions.world.Town;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Locale;

/**
 * Named Cobblemon Cities &amp; Structures NPCs that belong to some towns only. CobbleRegions reuses single CCS buildings
 * elsewhere (cobbleregions:lab, cobbleregions:museum, cobbleregions:game_corner ... wrappers): their NPCs are entities saved in the
 * template, not jigsaw pieces, so the wrapper's pool aliases can't remove them. Professor Oak ("oak") and Team Rocket
 * (grunts, Archer, Giovanni: "rocket") stay only in the towns whose `npcs` list them (from the region maps: Pallet for
 * Oak, the Kanto towns for Rocket). Every other NPC (scientists, the Day-Care Man, slot machines, black belts...) is kept.
 */
public final class NpcFilter {
    private NpcFilter() {}

    /** Whether the entity a template is about to place (its Pos already in the world) is left out. */
    public static boolean drop(CompoundTag tag) {
        if (tag == null || !"cobblemon:npc".equals(tag.getString("id"))) return false;
        String who = (tag.getString("CustomName") + " " + tag.getString("ForcedResourceIdentifier")).toLowerCase(Locale.ROOT);
        boolean oak = who.contains("professor oak") || who.contains("prof_oak");
        boolean rocket = who.contains("rocket") || who.contains("giovanni") || who.contains("archer");
        if (!oak && !rocket) return false;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty() || !tag.contains("Pos", Tag.TAG_LIST)) return false; // not a CobbleRegions world
        Town town = nearestTown(s, tag);
        return town == null || !town.npcs.contains(oak ? "oak" : "rocket");
    }

    /** The nearest town within 1,500 blocks, or null if none. */
    private static Town nearestTown(CobbleRegionsState s, CompoundTag tag) {
        var pos = tag.getList("Pos", Tag.TAG_DOUBLE);
        double x = pos.getDouble(0), z = pos.getDouble(2);
        Town best = null;
        double bd = Double.MAX_VALUE;
        for (Places p : s.places) for (Town t : p.towns) {
            double d = Math.hypot(t.cx - x, t.cz - z);
            if (d < bd) { bd = d; best = t; }
        }
        return bd < 1500 ? best : null;
    }
}
