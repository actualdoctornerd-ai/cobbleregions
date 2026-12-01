package dev.cobbleregions.command;

import dev.cobbleregions.CobbleRegions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Pre-generates a rectangle of overworld chunks (for Distant Horizons / map viewing), Chunky-style:
 * each chunk is held by its own ticket until it has reached FULL, then released so it saves and unloads.
 * A bounded number are in flight at a time, so worldgen runs on the worker threads. Logs progress with an ETA.
 */
public final class Pregen {

    private static final int IN_FLIGHT = 64;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("cobbleregions_pregen", Comparator.comparingLong(ChunkPos::toLong));
    private static final java.util.concurrent.ExecutorService SUBMIT = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "CobbleRegions pregen submit");
        t.setDaemon(true);
        return t;
    });
    private static volatile Job job;
    private static boolean registered;

    private static final class Job {
        final MinecraftServer server;
        final int cx0, cz0, cx1, cz1;
        final long total;
        long next;            // index into the rectangle, row by row
        final AtomicInteger inFlight = new AtomicInteger(), done = new AtomicInteger(), failed = new AtomicInteger();
        final ConcurrentLinkedQueue<ChunkPos> release = new ConcurrentLinkedQueue<>();
        final long start = System.currentTimeMillis();
        long lastLog;
        final Consumer<String> finished;
        Job(MinecraftServer server, int x0, int z0, int x1, int z1, Consumer<String> finished) {
            this.server = server;
            this.cx0 = Math.min(x0, x1) >> 4; this.cz0 = Math.min(z0, z1) >> 4;
            this.cx1 = Math.max(x0, x1) >> 4; this.cz1 = Math.max(z0, z1) >> 4;
            this.total = (long) (cx1 - cx0 + 1) * (cz1 - cz0 + 1);
            this.finished = finished;
        }
    }

    public static String start(MinecraftServer server, int x0, int z0, int x1, int z1, Consumer<String> finished) {
        if (job != null) return "A pre-generation is already running.";
        if (!registered) {
            registered = true;
            ServerTickEvents.END_SERVER_TICK.register(srv -> { Job j = job; if (j != null && j.server == srv) tick(j); });
        }
        Job j = new Job(server, x0, z0, x1, z1, finished);
        job = j;
        return "CobbleRegions pregen: " + j.total + " chunks from chunk " + j.cx0 + "," + j.cz0 + " to " + j.cx1 + "," + j.cz1;
    }

    private static void tick(Job j) {
        ServerLevel level = j.server.overworld();
        var source = level.getChunkSource();
        // Release finished chunks (on the server thread, where tickets are managed).
        for (ChunkPos p; (p = j.release.poll()) != null; ) source.removeRegionTicket(TICKET, p, 0, p);
        int width = j.cx1 - j.cx0 + 1;
        while (j.inFlight.get() < IN_FLIGHT && j.next < j.total) {
            long i = j.next++;
            ChunkPos pos = new ChunkPos(j.cx0 + (int) (i % width), j.cz0 + (int) (i / width));
            j.inFlight.incrementAndGet();
            source.addRegionTicket(TICKET, pos, 0, pos); // holds the chunk at FULL until we release it
            // Request from a helper thread: on the server thread getChunkFuture blocks until done.
            CompletableFuture.supplyAsync(() -> source.getChunkFuture(pos.x, pos.z, ChunkStatus.FULL, true), SUBMIT)
                    .thenCompose(x -> x)
                    .whenComplete((r, ex) -> {
                        if (ex == null && r != null && r.isSuccess()) j.done.incrementAndGet(); else j.failed.incrementAndGet();
                        j.release.add(pos);
                        j.inFlight.decrementAndGet();
                    });
        }
        long now = System.currentTimeMillis();
        int done = j.done.get() + j.failed.get();
        if (now - j.lastLog > 30_000) {
            j.lastLog = now;
            double secs = (now - j.start) / 1000.0, rate = done / Math.max(1, secs);
            long left = (long) ((j.total - done) / Math.max(0.1, rate));
            CobbleRegions.LOG.info("[Cobble Regions] Pregen: {}/{} chunks ({}%), {} chunks/s, ETA {}h{}m, {} failed",
                    done, j.total, String.format("%.1f", 100.0 * done / j.total), String.format("%.1f", rate),
                    left / 3600, (left % 3600) / 60, j.failed.get());
        }
        if (j.next >= j.total && j.inFlight.get() == 0 && j.release.isEmpty()) {
            job = null;
            String msg = "CobbleRegions pregen finished: " + j.done.get() + " chunks, " + j.failed.get() + " failed, in "
                    + (now - j.start) / 60000 + " min";
            CobbleRegions.LOG.info("[Cobble Regions] {}", msg);
            j.finished.accept(msg);
        }
    }
}
