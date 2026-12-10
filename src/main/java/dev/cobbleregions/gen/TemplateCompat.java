package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * CobbleRegions's own templates (city builds, kits, set pieces) use furniture from optional mods (Cobblemon, Cobble Furnies,
 * Handcrafted). Without those mods Minecraft would load each such block as air: holes in shop counters, missing beds
 * and floors. Before a CobbleRegions template is read, each palette entry whose block isn't registered is swapped for a
 * vanilla look-alike from {@link #FALLBACKS} (keeping its facing, half and similar properties where the stand-in has
 * them); block entity data of swapped blocks and entities of missing mods are dropped. With every mod installed the
 * template is untouched. One summary line per missing mod is logged.
 */
public final class TemplateCompat {
    private TemplateCompat() {}

    /**
     * Missing block -> vanilla stand-in "id[prop=value,...]". A key may name one state ("id[half=upper]"), tried before
     * the plain id. "{color}" in a stand-in is the original's color property. A leading "^" turns the facing round
     * (chairs and sofas face the sitter, stairs face their back). "minecraft:air" leaves wall decorations out.
     */
    static final Map<String, String> FALLBACKS = new LinkedHashMap<>();
    static {
        // VanillaBackport (Cinnabar's sulfur spring)
        put("minecraft:sulfur", "minecraft:yellow_terracotta");
        put("minecraft:polished_sulfur", "minecraft:smooth_sandstone");
        put("minecraft:sulfur_bricks", "minecraft:cut_sandstone");
        put("minecraft:sulfur_brick_stairs", "minecraft:sandstone_stairs");
        put("minecraft:sulfur_brick_wall", "minecraft:sandstone_wall");
        put("minecraft:sulfur_slab", "minecraft:sandstone_slab");
        put("minecraft:sulfur_spike", "minecraft:air");
        put("minecraft:cinnabar", "minecraft:red_terracotta");
        // Cobblemon
        put("cobblemon:healing_machine", "minecraft:lodestone");
        put("cobblemon:pc[part=bottom]", "minecraft:smooth_stone");
        put("cobblemon:pc[part=top]", "minecraft:smooth_stone_slab[type=bottom]");
        put("cobblemon:monitor", "minecraft:black_concrete");
        put("cobblemon:display_case", "minecraft:glass");
        put("cobblemon:disc_shelf", "minecraft:chiseled_bookshelf");
        for (String m : new String[]{"potion", "super_potion", "hyper_potion", "max_potion", "full_restore", "antidote",
                "awakening", "burn_heal", "ice_heal", "paralyze_heal", "full_heal", "revive", "max_revive"})
            put("cobblemon:" + m, "minecraft:brewing_stand");
        for (String c : new String[]{"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray",
                "cyan", "purple", "blue", "brown", "green", "red", "black"}) {
            put("cobblemon:" + c + "_plaque", "minecraft:air");
            put("cobblefurnies:" + c + "_poke_wool", "minecraft:" + c + "_wool");
            put("cobblefurnies:" + c + "_poke_wool_carpet", "minecraft:" + c + "_carpet");
        }
        // Cobble Furnies
        put("cobblefurnies:oak_chair", "^minecraft:oak_stairs");
        put("cobblefurnies:birch_chair", "^minecraft:birch_stairs");
        put("cobblefurnies:white_chair", "^minecraft:smooth_quartz_stairs");
        put("cobblefurnies:gray_chair", "^minecraft:polished_andesite_stairs");
        put("cobblefurnies:black_chair", "^minecraft:polished_blackstone_stairs");
        put("cobblefurnies:white_sofa", "^minecraft:smooth_quartz_stairs");
        put("cobblefurnies:light_gray_sofa", "^minecraft:polished_diorite_stairs");
        put("cobblefurnies:gray_sofa", "^minecraft:polished_andesite_stairs");
        put("cobblefurnies:black_sofa", "^minecraft:polished_blackstone_stairs");
        put("cobblefurnies:brown_sofa", "^minecraft:dark_oak_stairs");
        put("cobblefurnies:blue_sofa", "^minecraft:dark_prismarine_stairs");
        put("cobblefurnies:cyan_sofa", "^minecraft:warped_stairs");
        put("cobblefurnies:yellow_sofa", "^minecraft:bamboo_stairs");
        put("cobblefurnies:oak_table", "minecraft:oak_slab[type=top]");
        put("cobblefurnies:birch_table", "minecraft:birch_slab[type=top]");
        put("cobblefurnies:white_dark_table", "minecraft:smooth_quartz_slab[type=top]");
        put("cobblefurnies:white_cabinetry", "minecraft:smooth_quartz");
        put("cobblefurnies:brown_cabinetry", "minecraft:spruce_planks");
        put("cobblefurnies:blue_cabinetry", "minecraft:light_blue_terracotta");
        put("cobblefurnies:red_cabinetry", "minecraft:red_terracotta");
        put("cobblefurnies:blue_drawer", "minecraft:barrel");
        put("cobblefurnies:red_drawer", "minecraft:barrel");
        put("cobblefurnies:light_fridge", "minecraft:white_concrete");
        put("cobblefurnies:light_freezer", "minecraft:white_concrete");
        put("cobblefurnies:dark_fridge", "minecraft:gray_concrete");
        put("cobblefurnies:dark_freezer", "minecraft:gray_concrete");
        put("cobblefurnies:white_sink", "minecraft:cauldron");
        put("cobblefurnies:white_stove", "minecraft:smoker");
        put("cobblefurnies:tv", "minecraft:black_concrete");
        put("cobblefurnies:white_lamp", "minecraft:lantern");
        put("cobblefurnies:potted_pothos", "minecraft:potted_fern");
        put("cobblefurnies:bonsai_plant[half=lower]", "minecraft:potted_azalea_bush");
        put("cobblefurnies:bonsai_plant[half=upper]", "minecraft:air");
        put("cobblefurnies:mini_topiary", "minecraft:azalea_leaves[persistent=true]");
        put("cobblefurnies:lab_floor", "minecraft:white_concrete");
        for (String p : new String[]{"bulbasaur", "charmander", "squirtle", "pikachu"}) put("cobblefurnies:statue_" + p, "minecraft:decorated_pot");
        // Handcrafted
        put("handcrafted:bench", "^minecraft:spruce_stairs");
        for (String w : new String[]{"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"}) {
            put("handcrafted:" + w + "_fancy_bed", "minecraft:{color}_bed");
            put("handcrafted:" + w + "_desk", "minecraft:" + w + "_slab[type=top]");
            put("handcrafted:" + w + "_nightstand", "minecraft:barrel[facing=up]");
            put("handcrafted:" + w + "_chair", "^minecraft:" + w + "_stairs");
            put("handcrafted:" + w + "_table", "minecraft:" + w + "_slab[type=top]");
        }
    }

    private static void put(String k, String v) { FALLBACKS.put(k, v); }

    private static final Set<String> UNMAPPED = java.util.Collections.synchronizedSet(new HashSet<>());
    private static final Set<String> reportedMods = java.util.Collections.synchronizedSet(new HashSet<>());

    /** Swaps missing blocks and drops missing entities in a template's NBT (in place). Cheap when nothing is missing. */
    public static void prepare(CompoundTag root, String templateName) {
        Map<String, Integer> swapped = new HashMap<>();
        Set<Integer> swappedStates = new HashSet<>();
        boolean multi = root.contains("palettes", Tag.TAG_LIST);
        ListTag palettes = multi ? root.getList("palettes", Tag.TAG_LIST) : null;
        int n = multi ? palettes.size() : 1;
        for (int k = 0; k < n; k++) {
            ListTag pal = multi ? palettes.getList(k) : root.getList("palette", Tag.TAG_COMPOUND);
            for (int i = 0; i < pal.size(); i++) {
                CompoundTag st = pal.getCompound(i);
                ResourceLocation id = ResourceLocation.tryParse(st.getString("Name"));
                if (id == null || BuiltInRegistries.BLOCK.containsKey(id)) continue;
                pal.set(i, standIn(st));
                swappedStates.add(i);
                swapped.merge(id.toString(), 1, Integer::sum);
            }
        }
        if (!swappedStates.isEmpty() && root.contains("blocks", Tag.TAG_LIST)) {
            ListTag blocks = root.getList("blocks", Tag.TAG_LIST);
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag b = blocks.getCompound(i);
                if (b.contains("nbt") && swappedStates.contains(b.getInt("state"))) b.remove("nbt");
            }
        }
        if (root.contains("entities", Tag.TAG_LIST)) {
            ListTag ents = root.getList("entities", Tag.TAG_COMPOUND);
            for (int i = ents.size() - 1; i >= 0; i--) {
                ResourceLocation eid = ResourceLocation.tryParse(ents.getCompound(i).getCompound("nbt").getString("id"));
                if (eid != null && !BuiltInRegistries.ENTITY_TYPE.containsKey(eid)) { ents.remove(i); swapped.merge(eid + " (entity)", 1, Integer::sum); }
            }
        }
        if (!swapped.isEmpty()) report(swapped.keySet());
    }

    /** One line per missing mod, the first time one of its blocks turns up in a CobbleRegions template. */
    private static void report(Set<String> ids) {
        Map<String, Set<String>> byMod = new HashMap<>();
        for (String id : ids) byMod.computeIfAbsent(id.substring(0, id.indexOf(':')), k -> new TreeSet<>()).add(id);
        for (var e : byMod.entrySet()) {
            if (!reportedMods.add(e.getKey())) continue;
            CobbleRegions.LOG.info("[Cobble Regions] {} is not installed: its blocks in CobbleRegions's city builds use vanilla stand-ins (e.g. {})",
                    e.getKey(), e.getValue().stream().limit(4).toList());
        }
    }

    /** The vanilla palette entry that stands in for a missing block's entry. */
    static CompoundTag standIn(CompoundTag st) {
        String name = st.getString("Name");
        CompoundTag props = st.getCompound("Properties");
        String spec = null;
        for (String key : props.getAllKeys()) {
            spec = FALLBACKS.get(name + "[" + key + "=" + props.getString(key) + "]");
            if (spec != null) break;
        }
        if (spec == null) spec = FALLBACKS.get(name);
        if (spec == null) { // not in the table: left out (said once per block)
            spec = "minecraft:air";
            if (UNMAPPED.add(name)) CobbleRegions.LOG.info("[Cobble Regions] No vanilla stand-in for {} (its mod isn't installed); left out of CobbleRegions's builds", name);
        }
        boolean flip = spec.startsWith("^");
        if (flip) spec = spec.substring(1);
        if (spec.contains("{color}")) spec = spec.replace("{color}", props.contains("color") ? props.getString("color") : "white");
        String blockId = spec, fixed = "";
        int br = spec.indexOf('[');
        if (br > 0) { blockId = spec.substring(0, br); fixed = spec.substring(br + 1, spec.length() - 1); }
        Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(blockId)).orElse(null);
        if (block == null) { block = net.minecraft.world.level.block.Blocks.AIR; blockId = "minecraft:air"; fixed = ""; }
        CompoundTag out = new CompoundTag();
        out.putString("Name", blockId);
        CompoundTag op = new CompoundTag();
        var def = block.getStateDefinition();
        // the original's properties the stand-in also has, with a value it accepts (facing turned round for seats)
        for (String key : props.getAllKeys()) {
            Property<?> p = def.getProperty(key);
            if (p == null) continue;
            String v = props.getString(key);
            if (flip && key.equals("facing")) v = switch (v) { case "north" -> "south"; case "south" -> "north"; case "east" -> "west"; case "west" -> "east"; default -> v; };
            if (p.getValue(v).isPresent()) op.putString(key, v);
        }
        if (!fixed.isEmpty()) for (String kv : fixed.split(",")) {
            String[] a = kv.split("=", 2);
            Property<?> p = def.getProperty(a[0]);
            if (p != null && a.length == 2 && p.getValue(a[1]).isPresent()) op.putString(a[0], a[1]);
        }
        if (!op.isEmpty()) out.put("Properties", op);
        return out;
    }
}
