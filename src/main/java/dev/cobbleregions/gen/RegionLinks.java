package dev.cobbleregions.gen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Landmark;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.Town;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Behind each League's champion, a teleporter (as {@link LeagueLink}'s) to the starting town of the next region. Built
 * the first time a player comes near the League, so a world made before this has them too; the ones built are kept in
 * the world's "region-links.json".
 */
public final class RegionLinks {
    private RegionLinks() {}

    /** button: in the League template's coordinates, on the champion's floor behind the champion. */
    private record Link(String structure, String town, int[] button) {}

    private static final String JOHTO = "cobbleverse:johto_league";
    private static final List<Link> LINKS = List.of(
            new Link("cobbleverse:kanto_league", "New Bark", new int[]{73, 84, 63}),
            new Link(JOHTO, "Littleroot", new int[]{38, 84, 63}),
            new Link("cobbleverse:hoenn_league", "Twinleaf", new int[]{64, 38, 88}),
            new Link("cobbleverse:sinnoh_league", "Nuvema", new int[]{18, 46, 37}));

    private static final int NEAR = 112; // blocks from the League, sideways
    private static final Set<String> done = new HashSet<>(); // built, or can't be in this world
    private static boolean loaded;

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { done.clear(); loaded = false; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 40 == 0) tick(s); });
    }

    private static void tick(MinecraftServer server) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || CobbleRegionsState.dataDir == null) return;
        Path file = CobbleRegionsState.dataDir.resolve("region-links.json");
        if (!loaded) {
            loaded = true;
            try {
                if (Files.exists(file)) JsonParser.parseString(Files.readString(file)).getAsJsonArray().forEach(e -> done.add(e.getAsString()));
            } catch (Exception e) { CobbleRegions.LOG.warn("[Cobble Regions] Could not read {}", file, e); }
        }
        if (done.size() >= LINKS.size()) return;
        ServerLevel level = server.overworld();
        for (Link k : LINKS) {
            if (done.contains(k.structure)) continue;
            BlockPos at = leagueAt(s, k);
            Town town = at == null ? null : town(s, k.town);
            if (town == null) { done.add(k.structure); continue; } // this map has no such League or town
            if (level.players().stream().noneMatch(p -> Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) < NEAR)) continue;
            done.add(k.structure); // once a session, whether it works or not
            try {
                if (build(level, s, k, at, town)) save(file, k.structure);
            } catch (Exception e) {
                CobbleRegions.LOG.error("[Cobble Regions] Teleporter to {} failed", k.town, e);
            }
        }
    }

    private static boolean build(ServerLevel level, CobbleRegionsState s, Link k, BlockPos at, Town town) {
        LeagueLink.Placed league;
        if (k.structure.equals(JOHTO)) { // on its sky island (LeagueLink)
            JsonObject r = s.mask.cfg.leagueLink.getAsJsonObject("remote");
            var t = level.getStructureManager().get(net.minecraft.resources.ResourceLocation.parse(k.structure)).orElse(null);
            league = t == null ? null : new LeagueLink.Placed(new BlockPos(r.get("x").getAsInt(), r.get("y").getAsInt(), r.get("z").getAsInt()), Rotation.NONE, t.getSize());
        } else {
            JsonObject o = new JsonObject();
            o.addProperty("structure", k.structure);
            JsonArray a = new JsonArray();
            a.add(at.getX());
            a.add(at.getZ());
            o.add("at", a);
            league = LeagueLink.findLocal(level, o);
        }
        if (league == null) { CobbleRegions.LOG.warn("[Cobble Regions] No teleporter to {}: {} not found near {}", k.town, k.structure, at.toShortString()); return false; }
        BlockPos dest = arrival(level, s, town);
        if (dest == null) { CobbleRegions.LOG.warn("[Cobble Regions] No teleporter to {}: no open ground found in it", k.town); return false; }
        LeagueLink.teleporter(level, league.at(k.button), league.centre(), dest,
                new BlockPos((int) town.cx, dest.getY(), (int) town.cz), k.town);
        return true;
    }

    /** Open ground at the town's level, near its waystone or its middle. */
    private static BlockPos arrival(ServerLevel level, CobbleRegionsState s, Town t) {
        level.getChunk((int) t.cx >> 4, (int) t.cz >> 4); // lays the town out
        int[][] spots = t.centerSpots != null && t.centerSpots.length > 0 ? t.centerSpots : t.waystoneSpots();
        int x0 = (int) t.cx, z0 = (int) t.cz;
        if (spots != null && spots.length > 0) { x0 = spots[0][0]; z0 = spots[0][1]; }
        int ground = 0;
        for (Places p : s.places) if (p.towns.contains(t)) ground = p.townHeight(t);
        for (int r = 1; r <= 48; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            BlockPos p = open(level, x0 + dx, z0 + dz, ground);
            if (p != null) return p;
        }
        return null;
    }

    /** The spot to stand at x, z if it is dry, level 3x3 open ground within 3 blocks of the town's level. */
    private static BlockPos open(ServerLevel level, int x, int z, int ground) {
        int y = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            LevelChunk c = level.getChunk((x + dx) >> 4, (z + dz) >> 4);
            int h = c.getHeight(Heightmap.Types.MOTION_BLOCKING, (x + dx) & 15, (z + dz) & 15) + 1;
            if (y == Integer.MIN_VALUE) y = h;
            if (h != y || Math.abs(h - ground) > 3) return null;
            BlockPos floor = new BlockPos(x + dx, h - 1, z + dz);
            if (!level.getFluidState(floor).isEmpty() || !level.getBlockState(floor).isFaceSturdy(level, floor, net.minecraft.core.Direction.UP)) return null;
        }
        return new BlockPos(x, y, z);
    }

    private static BlockPos leagueAt(CobbleRegionsState s, Link k) {
        if (k.structure.equals(JOHTO)) {
            JsonObject cfg = s.mask.cfg.leagueLink;
            if (cfg == null || !cfg.has("remote")) return null;
            JsonObject r = cfg.getAsJsonObject("remote");
            return new BlockPos(r.get("x").getAsInt() + 56, 0, r.get("z").getAsInt() + 60);
        }
        for (Places p : s.places) for (Landmark l : p.landmarks) if (l.structure().contains(k.structure)) return new BlockPos((int) l.x(), 0, (int) l.z());
        return null;
    }

    private static Town town(CobbleRegionsState s, String name) {
        for (Places p : s.places) for (Town t : p.towns) if (t.name.equals(name)) return t;
        return null;
    }

    private static void save(Path file, String structure) throws java.io.IOException {
        JsonArray a = Files.exists(file) ? JsonParser.parseString(Files.readString(file)).getAsJsonArray() : new JsonArray();
        a.add(structure);
        Files.createDirectories(file.getParent());
        Files.writeString(file, a.toString());
    }
}
