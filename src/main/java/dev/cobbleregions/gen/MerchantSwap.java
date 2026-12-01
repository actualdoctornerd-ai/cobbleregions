package dev.cobbleregions.gen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.cobbleregions.CobbleRegions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.ServerLevelAccessor;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compatibility patch for Cobblemon Cities &amp; Structures (CCS) on CobbleDollars older than Beta-6.1 (COBBLEVERSE
 * ships Beta-5.1). CCS shopkeepers are Cobblemon NPCs whose dialogue runs {@code cobblemerchant open shop <id>}, which
 * needs the data-driven shops of Beta-6.1+. When such an NPC is placed from a structure template, it is swapped for a
 * COBBLEVERSE-style {@code cobbledollars:cobble_merchant} (the merchant BCA's Pokemarts use) that carries the same
 * offers, read from the pack's own {@code <ns>:cobbledollars/shop/<id>.json}. Nothing happens without CCS, or with a
 * CobbleDollars that has data-driven shops; -Dcobbleregions.swapMerchants=true/false forces it on or off.
 */
public final class MerchantSwap {
    private MerchantSwap() {}

    private static final Pattern SHOP = Pattern.compile("cobblemerchant open shop ([a-z0-9_.-]+:[a-z0-9_./-]+)");
    private static volatile Boolean enabled;
    private static volatile Map<String, ListTag> shops;
    private static volatile ResourceManager shopsFrom;

    public static boolean enabled() {
        Boolean e = enabled;
        if (e == null) {
            String forced = System.getProperty("cobbleregions.swapMerchants");
            if (forced != null) e = Boolean.parseBoolean(forced);
            else {
                var fl = FabricLoader.getInstance();
                e = false;
                var cd = fl.getModContainer("cobbledollars");
                if (cd.isPresent() && fl.isModLoaded("cobblemon_cities_structures")) {
                    Matcher m = Pattern.compile("(?i)beta-(\\d+)(?:\\.(\\d+))?").matcher(cd.get().getMetadata().getVersion().getFriendlyString());
                    if (m.find()) {
                        int major = Integer.parseInt(m.group(1)), minor = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
                        e = major < 6 || (major == 6 && minor < 1);
                    }
                }
            }
            enabled = e;
            if (e) CobbleRegions.LOG.info("[Cobble Regions] Cobblemon Cities & Structures shopkeepers will be placed as CobbleDollars merchants (this CobbleDollars has no data-driven shops)");
        }
        return e;
    }

    /** The entity tag to place instead of `tag` (usually `tag` itself). */
    public static CompoundTag rewrite(ServerLevelAccessor level, CompoundTag tag) {
        if (!enabled() || !"cobblemon:npc".equals(tag.getString("id"))) return tag;
        CompoundTag inter = tag.getCompound("Interaction");
        if (!"dialogue".equals(inter.getString("Type"))) return tag;
        try {
            ListTag shop = shops(level.getLevel().getServer().getResourceManager()).get(inter.getString("Dialogue"));
            if (shop == null) return tag;
            CompoundTag m = new CompoundTag();
            m.putString("id", "cobbledollars:cobble_merchant");
            for (String k : new String[]{"Pos", "Rotation", "CustomName", "Tags"}) if (tag.contains(k)) m.put(k, tag.get(k).copy());
            m.putBoolean("Invulnerable", true);
            m.putBoolean("PersistenceRequired", true);
            m.putBoolean("Silent", true);
            ListTag attrs = new ListTag();
            CompoundTag speed = new CompoundTag();
            speed.putString("id", "minecraft:generic.movement_speed");
            speed.putDouble("base", 0.0);
            attrs.add(speed);
            m.put("attributes", attrs);
            m.put("CobbleMerchantShop", shop.copy());
            return m;
        } catch (Exception ex) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not swap a CCS shopkeeper for a merchant: {}", ex.toString());
            return tag;
        }
    }

    /** Dialogue id (namespace:file name) -> merchant shop, for every dialogue that opens a data-driven shop. */
    private static Map<String, ListTag> shops(ResourceManager rm) {
        if (shops != null && shopsFrom == rm) return shops;
        synchronized (MerchantSwap.class) {
            if (shops != null && shopsFrom == rm) return shops;
            Map<String, ListTag> out = new HashMap<>();
            Map<ResourceLocation, ListTag> byShop = new HashMap<>();
            for (var e : rm.listResources("dialogues", id -> id.getPath().endsWith(".json")).entrySet()) {
                String text;
                try (Reader r = e.getValue().openAsReader()) {
                    java.io.StringWriter w = new java.io.StringWriter();
                    r.transferTo(w);
                    text = w.toString();
                } catch (Exception ex) { continue; }
                Matcher m = SHOP.matcher(text);
                ListTag merged = null;
                while (m.find()) {
                    ResourceLocation sid = ResourceLocation.tryParse(m.group(1));
                    if (sid == null) continue;
                    ListTag cats = byShop.computeIfAbsent(sid, k -> loadShop(rm, k));
                    if (cats == null || cats.isEmpty()) continue;
                    if (merged == null) merged = new ListTag();
                    merged.addAll(cats.copy());
                }
                if (merged == null) continue;
                ResourceLocation f = e.getKey();
                String base = f.getPath().substring(f.getPath().lastIndexOf('/') + 1).replace(".json", "");
                out.put(f.getNamespace() + ":" + base, merged);
            }
            CobbleRegions.LOG.info("[Cobble Regions] {} shopkeeper dialogues mapped to CobbleDollars merchant shops", out.size());
            shops = out;
            shopsFrom = rm;
            return out;
        }
    }

    /** <ns>:cobbledollars/shop/<path>.json -> [{Category, Offers: [{Item: {id, count, components}, Price}]}] */
    private static ListTag loadShop(ResourceManager rm, ResourceLocation sid) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(sid.getNamespace(), "cobbledollars/shop/" + sid.getPath() + ".json");
        var res = rm.getResource(file);
        if (res.isEmpty()) return null;
        try (Reader r = res.get().openAsReader()) {
            JsonElement root = JsonParser.parseReader(r);
            if (!root.isJsonArray()) return null;
            ListTag cats = new ListTag();
            for (JsonElement ce : root.getAsJsonArray()) {
                if (!ce.isJsonObject()) continue;
                JsonObject c = ce.getAsJsonObject();
                if (!c.has("offers")) continue;
                ListTag offers = new ListTag();
                for (JsonElement oe : c.getAsJsonArray("offers")) {
                    if (!oe.isJsonObject()) continue;
                    JsonObject o = oe.getAsJsonObject();
                    if (!o.has("item") || !o.get("item").isJsonPrimitive() || !o.has("price")) continue;
                    CompoundTag item = new CompoundTag();
                    item.putString("id", o.get("item").getAsString());
                    item.putInt("count", o.has("count") ? o.get("count").getAsInt() : 1);
                    if (o.has("components") && o.get("components").isJsonObject()) {
                        Tag comp = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, o.get("components"));
                        item.put("components", comp);
                    }
                    CompoundTag offer = new CompoundTag();
                    offer.put("Item", item);
                    offer.putString("Price", o.get("price").getAsString());
                    offers.add(offer);
                }
                if (offers.isEmpty()) continue;
                CompoundTag cat = new CompoundTag();
                cat.putString("Category", c.has("name") ? c.get("name").getAsString() : "Shop");
                cat.put("Offers", offers);
                cats.add(cat);
            }
            return cats;
        } catch (Exception ex) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read shop {}: {}", file, ex.toString());
            return null;
        }
    }
}
