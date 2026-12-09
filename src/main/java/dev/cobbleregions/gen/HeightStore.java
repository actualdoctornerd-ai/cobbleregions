package dev.cobbleregions.gen;

import dev.cobbleregions.CobbleRegions;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The natural ground heights a world's planning has worked out (HeightEstimator), kept in its cobbleregions folder, so a
 * restart doesn't work them out again: nearly all of the start-up time is those estimates. A file is used only for the
 * same seed, mod file and map files, and only if recomputed samples agree with it (a data pack that changes the terrain).
 */
public final class HeightStore {
    public static final String FILE = "ground-heights.bin";
    private static final int VERSION = 1, SHARDS = 64, MISSING = Integer.MIN_VALUE, SAMPLES = 200;
    private static final double AGREE = 0.85;   // of the samples; a river's valley may shift a few while it is planned

    private final Path file;
    private final String fingerprint;
    private final Long2IntOpenHashMap[] shards = new Long2IntOpenHashMap[SHARDS];
    private volatile boolean dirty;

    public HeightStore(Path file, String fingerprint) {
        this.file = file;
        this.fingerprint = fingerprint;
        clear();
    }

    private void clear() {
        for (int i = 0; i < SHARDS; i++) { shards[i] = new Long2IntOpenHashMap(); shards[i].defaultReturnValue(MISSING); }
    }

    /** slot: 0 for a full scan, else which nearby height the scan started from. -1 for a column too far out to keep. */
    static long key(int x, int z, int slot) {
        int half = 1 << 24;
        if (x < -half || x >= half || z < -half || z >= half || slot < 0 || slot > 1023) return -1;
        return ((long) (x + half) << 35) | ((long) (z + half) << 10) | slot;
    }

    private Long2IntOpenHashMap shard(long key) { return shards[(int) ((key * 0x9E3779B97F4A7C15L) >>> 58)]; }

    /** The kept height, or Integer.MIN_VALUE. */
    int get(long key) {
        Long2IntOpenHashMap m = shard(key);
        synchronized (m) { return m.get(key); }
    }

    void put(long key, int h) {
        Long2IntOpenHashMap m = shard(key);
        synchronized (m) { m.put(key, h); }
        dirty = true;
    }

    /** Reads the file, if it is this world's and the terrain still agrees with it. */
    public void load(HeightEstimator e) {
        if (!Files.exists(file)) return;
        int n = 0;
        java.util.List<int[]> sample = new java.util.ArrayList<>();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file)), 1 << 16))) {
            if (in.readInt() != VERSION || !in.readUTF().equals(fingerprint)) return;
            n = in.readInt();
            int every = Math.max(1, n / (SAMPLES * 4));
            for (int i = 0; i < n; i++) {
                long k = in.readLong();
                int h = in.readInt();
                shard(k).put(k, h);
                if (i % every == 0 && (k & 1023) == 0 && sample.size() < SAMPLES)
                    sample.add(new int[]{(int) (k >>> 35) - (1 << 24), (int) (k >>> 10 & 0x1FFFFFF) - (1 << 24), h});
            }
        } catch (Exception ex) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not read {}, working the ground heights out again: {}", FILE, ex.toString());
            clear();
            return;
        }
        long same = sample.parallelStream().filter(q -> e.scan(q[0], q[1]) == q[2]).count();
        if (sample.isEmpty() || same < AGREE * sample.size()) {
            CobbleRegions.LOG.info("[Cobble Regions] {} no longer matches the terrain ({} of {} samples); working it out again", FILE, same, sample.size());
            clear();
            return;
        }
        CobbleRegions.LOG.info("[Cobble Regions] {} ground heights kept from the last time", n);
    }

    public synchronized void save() {
        if (!dirty) return;
        dirty = false;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(FILE + ".tmp");
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp)), 1 << 16))) {
                Long2IntOpenHashMap[] copy = new Long2IntOpenHashMap[SHARDS];
                int n = 0;
                for (int i = 0; i < SHARDS; i++) { synchronized (shards[i]) { copy[i] = shards[i].clone(); } n += copy[i].size(); }
                out.writeInt(VERSION);
                out.writeUTF(fingerprint);
                out.writeInt(n);
                for (Long2IntOpenHashMap m : copy) for (var en : m.long2IntEntrySet()) { out.writeLong(en.getLongKey()); out.writeInt(en.getIntValue()); }
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception ex) {
            CobbleRegions.LOG.warn("[Cobble Regions] Could not save {}: {}", FILE, ex.toString());
        }
    }

    /** What a world's heights depend on: its seed, the mod file and the world's copy of the map. */
    public static String fingerprint(long seed, Path dir) {
        StringBuilder sb = new StringBuilder().append(seed);
        try {
            var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(CobbleRegions.MOD_ID);
            if (mod.isPresent() && mod.get().getOrigin().getKind() == net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH)
                for (Path p : mod.get().getOrigin().getPaths()) if (Files.isRegularFile(p)) sb.append('|').append(Files.size(p)).append('@').append(Files.getLastModifiedTime(p).toMillis());
            try (var files = Files.list(dir)) {
                for (Path p : files.sorted().toList()) {
                    String n = p.getFileName().toString();
                    if (n.endsWith(".txt") || n.endsWith(".places.json") || n.equals("cobbleregions.json"))
                        sb.append('|').append(n).append(':').append(Files.size(p)).append('@').append(Files.getLastModifiedTime(p).toMillis());
                }
            }
        } catch (Exception ex) {
            sb.append("|?").append(System.nanoTime());   // can't tell: never matches
        }
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
