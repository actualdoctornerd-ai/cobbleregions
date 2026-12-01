package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.io.Reader;
import java.io.StringWriter;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cobblemon Cities &amp; Structures (CCS) NPCs in the CCS buildings a CobbleRegions world places (Kanto towns, Silph Co,
 * the S.S. Anne, Indigo...), made to match the rest of COBBLEVERSE:
 * <ul>
 * <li>townsfolk ({@code NPCClass ccs:npc} with a generic name - Lass, Gentleman, Scientist... - whose dialogue only
 * talks) and the chatter Pokemon (Chansey at the counter, Psyduck, Clefairy...) are left out;</li>
 * <li>Nurse Joy (her dialogue heals) becomes COBBLEVERSE's {@code bca:stores/store_workers/nurse_joy} villager;</li>
 * <li>shop clerks (their dialogue opens a CobbleDollars shop) become the matching COBBLEVERSE merchant
 * ({@link #workerForShop}): Poke Mart staff the {@code pokemart_shopkeeper}, special shops a {@code shopkeeper_ds_*}.</li>
 * </ul>
 * Replacements stand where the CCS NPC stood, facing the same way, and are copied from the INSTALLED datapack
 * ({@link PackWorkers}); without COBBLEVERSE the CCS staff stay. Everything that does something is kept: trainers and
 * gym leaders (their dialogue battles), trades, gifts, guides, named story NPCs, teleport pads, slot machines, item
 * balls. Only CobbleRegions worlds are touched; -Dcobbleregions.ccsNpcs=false turns this off. One summary line is logged per
 * CCS template the first time it is placed.
 */
public final class CcsNpcs {
    private CcsNpcs() {}

    /** Names CCS gives its generic townsfolk; a talk-only NPC with any other name (Fuji, Day-Care Man...) is a story NPC. */
    private static final Set<String> GENERIC = Set.of("gentleman", "lass", "youngster", "breeder", "camper", "rich boy",
            "bug catcher", "hiker", "swimmer", "psychic", "scientist", "fishing guru", "fishing guru's brother", "guitarist",
            "chef", "sailor", "medium", "channeler", "black belt", "farmer", "employee", "cashier", "team rocket grunt");
    private static final Pattern SHOP = Pattern.compile("cobblemerchant open shop ([a-z0-9_.-]+:[a-z0-9_./-]+)");

    private static volatile Boolean enabled;
    private static volatile Map<String, Dialogue> dialogues;
    private static volatile ResourceManager dialoguesFrom;
    private static volatile boolean reportedMissing;
    private static final Map<StructureTemplate, ResourceLocation> IDS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<ResourceLocation> REPORTED = Collections.synchronizedSet(new java.util.HashSet<>());
    private static final ThreadLocal<Map<String, Integer>> COUNTS = new ThreadLocal<>();

    /** What a CCS dialogue does: heals (Nurse Joy), opens a shop, does anything else (battle, trade, gift...), or only talks. */
    record Dialogue(boolean heals, String shop, boolean acts) {}

    static boolean enabled() {
        Boolean e = enabled;
        if (e == null) enabled = e = !"false".equalsIgnoreCase(System.getProperty("cobbleregions.ccsNpcs"));
        return e;
    }

    /** Called when a template is loaded, so placement can name it in the log. */
    public static void remember(StructureTemplate t, ResourceLocation id) { IDS.put(t, id); }

    /** placeEntities begins / ends (per thread): counts what happened to the template's CCS NPCs. */
    public static void begin() { COUNTS.remove(); }

    public static void end(StructureTemplate t) {
        Map<String, Integer> c = COUNTS.get();
        COUNTS.remove();
        if (c == null || c.isEmpty()) return;
        ResourceLocation id = IDS.getOrDefault(t, ResourceLocation.fromNamespaceAndPath("ccs", "unknown"));
        if (!REPORTED.add(id)) return;
        CobbleRegions.LOG.info("[Cobble Regions] CCS NPCs in {}: {}", id, new TreeMap<>(c));
    }

    private static void count(String what) {
        Map<String, Integer> c = COUNTS.get();
        if (c == null) COUNTS.set(c = new HashMap<>());
        c.merge(what, 1, Integer::sum);
    }

    /**
     * The entity tag to place instead of a CCS NPC's: `tag` itself (kept), a COBBLEVERSE worker, or null (left out).
     * Tags that aren't CCS NPCs come back unchanged.
     */
    public static CompoundTag rewrite(ServerLevelAccessor level, CompoundTag tag) {
        if (!enabled() || !"cobblemon:npc".equals(tag.getString("id"))) return tag;
        String cls = tag.getString("NPCClass");
        if (!cls.startsWith("ccs:")) return tag;
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.places.isEmpty()) return tag; // not a CobbleRegions world
        if (!cls.equals("ccs:npc")) { count("kept " + cls.substring(4)); return tag; } // teleport pads, slot machines, item balls, trainers
        CompoundTag inter = tag.getCompound("Interaction");
        if (!"dialogue".equals(inter.getString("Type"))) { count("chatter left out"); return null; } // Chansey, Psyduck...
        Dialogue d;
        try { d = dialogues(level.getLevel().getServer().getResourceManager()).get(inter.getString("Dialogue")); }
        catch (Exception ex) { return tag; }
        if (d == null) { count("kept (unknown dialogue)"); return tag; }
        String worker = d.heals ? "nurse_joy" : d.shop != null ? workerForShop(d.shop) : null;
        if (worker != null) {
            CompoundTag w = PackWorkers.copyAt(level, worker, tag);
            if (w != null) { count((d.heals ? "nurse -> " : "clerk -> ") + worker); return w; }
            if (!reportedMissing) {
                reportedMissing = true;
                CobbleRegions.LOG.info("[Cobble Regions] COBBLEVERSE store workers aren't installed: CCS nurses and clerks stay as they are");
            }
            count("staff kept"); return tag;
        }
        if (d.heals || d.shop != null || d.acts) { count("kept"); return tag; }
        String name = displayName(tag.getString("CustomName"));
        if (!GENERIC.contains(name)) { count("kept story NPC"); return tag; }
        count("townsfolk left out");
        return null;
    }

    /** The COBBLEVERSE merchant for a CCS shop, or null: the CCS clerk stays (e.g. the game center's coin seller). */
    static String workerForShop(String shop) {
        String p = shop.substring(shop.indexOf(':') + 1);
        return switch (p) {
            case "pokemart_1", "pokemart_remote", "celadon/2f" -> "pokemart_shopkeeper";
            case "pokemart_2" -> "shopkeeper_ds_special_balls";
            case "celadon/3f" -> "shopkeeper_ds_general";
            case "celadon/4f" -> "shopkeeper_ds_ev-stone";
            case "celadon/5f" -> "shopkeeper_ds_battle_items";
            case "celadon/flower" -> "shopkeeper_ds_mulch";
            case "cerulean/icecream", "cinnabar/lava_cookie", "fuchsia/ponigiri", "pewter/pewter_fries",
                 "viridian/farmer_1", "viridian/farmer_2" -> "shopkeeper_ds_food";
            default -> p.endsWith("/pokemart") ? "shopkeeper_ds_special_balls" : null; // town marts sell special balls
        };
    }

    /** {"translate":"Rich Boy"} / "Rich Boy" -> rich boy */
    static String displayName(String json) {
        Matcher m = Pattern.compile("\"(?:translate|text)\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        String n = m.find() ? m.group(1) : json.replace("\"", "");
        return n.trim().toLowerCase(Locale.ROOT);
    }

    /** Dialogue id (namespace:file name) -> what it does, for every CCS dialogue. */
    private static Map<String, Dialogue> dialogues(ResourceManager rm) {
        if (dialogues != null && dialoguesFrom == rm) return dialogues;
        synchronized (CcsNpcs.class) {
            if (dialogues != null && dialoguesFrom == rm) return dialogues;
            Map<String, Dialogue> out = new HashMap<>();
            for (var e : rm.listResources("dialogues", id -> id.getNamespace().equals("ccs") && id.getPath().endsWith(".json")).entrySet()) {
                String text;
                try (Reader r = e.getValue().openAsReader()) {
                    StringWriter w = new StringWriter();
                    r.transferTo(w);
                    text = w.toString();
                } catch (Exception ex) { continue; }
                Matcher m = SHOP.matcher(text);
                String shop = m.find() ? m.group(1) : null;
                boolean heals = text.contains("can_heal_at_healer");
                boolean acts = text.contains("run_script(") || text.contains("run_command(");
                String path = e.getKey().getPath();
                out.put("ccs:" + path.substring(path.lastIndexOf('/') + 1).replace(".json", ""), new Dialogue(heals, shop, acts));
            }
            dialogues = out;
            dialoguesFrom = rm;
            return out;
        }
    }
}
