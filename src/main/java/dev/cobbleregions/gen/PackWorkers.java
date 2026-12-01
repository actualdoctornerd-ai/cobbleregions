package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.mixin.StructureTemplateAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * COBBLEVERSE's shopkeepers in CobbleRegions's city builds. The COBBLEVERSE datapack is all rights reserved, so CobbleRegions ships
 * no copy of its merchants: the city templates hold a placeholder instead,
 * {@code minecraft:marker} with {@code data: {cobbleregions_worker: "<name>"}} (tools/strip_pack_entities.py). When the
 * template is placed, the placeholder becomes the merchant in the INSTALLED pack's
 * {@code bca:stores/store_workers/<name>} template, at the placeholder's spot and turn. Without COBBLEVERSE (or
 * CobbleDollars) nothing is placed there.
 */
public final class PackWorkers {
    private PackWorkers() {}

    public static final String KEY = "cobbleregions_worker";
    private static final Map<String, Optional<CompoundTag>> CACHE = new ConcurrentHashMap<>();
    private static volatile MinecraftServer cachedFor;
    private static volatile boolean reportedMissing;

    /** Whether this entity tag is a CobbleRegions worker placeholder. */
    public static boolean isPlaceholder(CompoundTag tag) {
        return "minecraft:marker".equals(tag.getString("id")) && tag.getCompound("data").contains(KEY, Tag.TAG_STRING);
    }

    /** The merchant to place for a placeholder (Pos/Rotation taken from it), or null: place nothing. */
    public static CompoundTag resolve(ServerLevelAccessor level, CompoundTag placeholder) {
        String name = placeholder.getCompound("data").getString(KEY);
        MinecraftServer server = level.getLevel().getServer();
        if (cachedFor != server) { CACHE.clear(); cachedFor = server; }
        CompoundTag merchant = CACHE.computeIfAbsent(name, n -> find(server, n)).orElse(null);
        if (merchant == null) {
            if (!reportedMissing) {
                reportedMissing = true;
                CobbleRegions.LOG.info("[Cobble Regions] COBBLEVERSE store workers aren't installed: department-store counters stay unstaffed");
            }
            return null;
        }
        CompoundTag m = merchant.copy();
        m.remove("UUID");
        if (placeholder.contains("Pos")) m.put("Pos", placeholder.get("Pos").copy());
        if (placeholder.contains("Rotation")) m.put("Rotation", placeholder.get("Rotation").copy());
        m.putBoolean("NoAI", true);
        m.putBoolean("PersistenceRequired", true);
        m.putBoolean("Invulnerable", true);
        return m;
    }

    /**
     * The installed pack's worker `name` exactly as COBBLEVERSE places it (no NoAI added), standing where `at` stands
     * and facing its way, or null when the pack (or its worker) isn't installed. Used for CCS staff (CcsNpcs).
     */
    public static CompoundTag copyAt(ServerLevelAccessor level, String name, CompoundTag at) {
        MinecraftServer server = level.getLevel().getServer();
        if (cachedFor != server) { CACHE.clear(); cachedFor = server; }
        CompoundTag w = CACHE.computeIfAbsent(name, n -> find(server, n)).orElse(null);
        if (w == null) return null;
        CompoundTag m = w.copy();
        m.remove("UUID");
        m.remove("AABB");
        if (at.contains("Pos")) m.put("Pos", at.get("Pos").copy());
        if (at.contains("Rotation")) m.put("Rotation", at.get("Rotation").copy());
        return m;
    }

    /** The worker entity of bca:stores/store_workers/<name>: a CobbleDollars merchant, or Nurse Joy (a villager). */
    private static Optional<CompoundTag> find(MinecraftServer server, String name) {
        if (!FabricLoader.getInstance().isModLoaded("cobbledollars")) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse("bca:stores/store_workers/" + name);
        if (id == null) return Optional.empty();
        StructureTemplate t = server.getStructureManager().get(id).orElse(null);
        if (t == null) return Optional.empty();
        for (StructureTemplate.StructureEntityInfo e : ((StructureTemplateAccessor) (Object) t).cobbleregions$entities()) {
            String eid = e.nbt.getString("id");
            if ("cobbledollars:cobble_merchant".equals(eid) || ("nurse_joy".equals(name) && "minecraft:villager".equals(eid)))
                return Optional.of(e.nbt.copy());
        }
        return Optional.empty();
    }
}
