package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;

import java.util.function.Consumer;

/**
 * Spawn rates by place, without despawning anything another mod made:
 * - wild Pokémon: Cobblemon's own spawn event is cancelled for POKEMON_SKIP of the spawns inside ordinary towns, before
 *   the Pokémon exists (reached by reflection, so CobbleRegions has no Cobblemon dependency). The big cities are left out:
 *   their biome (gen/CityBiome) has its own spawn pool with "empty" entries that already thin the spawns there;
 * - trainers (Radical Cobblemon Trainers): its random spawner asks for a spawn spot; in open wilderness (not in a town,
 *   not within ROUTE_REACH of a route) TRAINER_SKIP of those spots are refused, which RCT treats as a failed attempt
 *   (mixin/RctSpawnRateMixin). Trainer spawner blocks, persistent and key trainers aren't affected.
 */
public final class TownSpawns {
    private TownSpawns() {}

    /** Share of wild Pokémon spawns cancelled inside towns (not the big cities, see CityBiome). */
    static final double POKEMON_SKIP = 0.25;
    /** Share of random trainer spawn spots refused in open wilderness. */
    static final double TRAINER_SKIP = 0.6;
    /** Blocks from a route within which a spot counts as on the route. */
    static final int ROUTE_REACH = 40;

    public static void init() {
        if (!FabricLoader.getInstance().isModLoaded("cobblemon")) return;
        try {
            Class<?> events = Class.forName("com.cobblemon.mod.common.api.events.CobblemonEvents");
            Object observable = events.getField("POKEMON_ENTITY_SPAWN").get(null);
            Consumer<Object> handler = TownSpawns::onPokemonSpawn;
            observable.getClass().getMethod("subscribe", Consumer.class).invoke(observable, handler);
            CobbleRegions.LOG.info("[Cobble Regions] Fewer wild Pokémon in towns ({}% of spawns skipped there; cities use their biome's pool)", (int) (POKEMON_SKIP * 100));
        } catch (ReflectiveOperationException | RuntimeException e) {
            CobbleRegions.LOG.warn("[Cobble Regions] Town Pokémon spawn rate not applied (Cobblemon API not as expected): {}", e.toString());
        }
    }

    private static void onPokemonSpawn(Object event) {
        try {
            Object sp = event.getClass().getMethod("getSpawnablePosition").invoke(event);
            BlockPos p = (BlockPos) sp.getClass().getMethod("getPosition").invoke(sp);
            if (!inTown(p.getX(), p.getZ()) || CityBiome.inCity(p.getX(), p.getZ())) return;
            if (chance(p.getX(), p.getZ(), System.nanoTime()) < POKEMON_SKIP) event.getClass().getMethod("cancel").invoke(event);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // never break Cobblemon's spawning
        }
    }

    /** RCT: should this random trainer spawn spot be refused? */
    public static boolean refuseTrainerSpot(BlockPos p) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || p == null) return false;
        int x = p.getX(), z = p.getZ();
        if (inTown(x, z) || s.touchesRoad(x - ROUTE_REACH, z - ROUTE_REACH, x + ROUTE_REACH, z + ROUTE_REACH)) return false;
        return chance(x, z, System.nanoTime()) < TRAINER_SKIP;
    }

    static boolean inTown(int x, int z) {
        CobbleRegionsState s = CobbleRegionsState.get();
        return s != null && s.column(x, z).town() != null;
    }

    private static double chance(int x, int z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return (h >>> 11) * 0x1.0p-53;
    }
}
