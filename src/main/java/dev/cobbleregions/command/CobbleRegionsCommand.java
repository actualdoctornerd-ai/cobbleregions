package dev.cobbleregions.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.world.Landmass;
import dev.cobbleregions.world.SkyIslands;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.WorldMask;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.stream.IntStream;
import java.util.function.Consumer;

public final class CobbleRegionsCommand {

    /** Previews still rendering (the headless dev run waits for all of them before exiting). */
    private static final java.util.concurrent.atomic.AtomicInteger RUNNING = new java.util.concurrent.atomic.AtomicInteger();

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("cobbleregions").requires(s -> s.hasPermission(2))
                .then(Commands.literal("here").executes(CobbleRegionsCommand::here))
                .then(Commands.literal("placetemplate")
                        .then(Commands.argument("id", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                        .executes(c -> placeTemplate(c.getSource(), net.minecraft.commands.arguments.ResourceLocationArgument.getId(c, "id"),
                                                net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "pos"))))))
                .then(Commands.literal("islands").executes(CobbleRegionsCommand::islands))
                .then(Commands.literal("checkstructures")
                        .executes(c -> checkStructures(c, false))
                        .then(Commands.literal("all").executes(c -> checkStructures(c, true))))
                .then(previewTree(Commands.literal("preview"), false)
                        .then(previewTree(Commands.literal("terrain"), true))));
    }

    /**
     * Dev/preview helper: generates the chunks under a structure template right away, lays a smooth-stone pad
     * (3 blocks wider than the template) at pos.y, places the template on it and saves. Used to set up
     * BlueMap previews of prototype buildings.
     */
    private static int placeTemplate(CommandSourceStack src, net.minecraft.resources.ResourceLocation id, BlockPos pos) {
        ServerLevel level = src.getLevel();
        var t = level.getStructureManager().get(id).orElse(null);
        if (t == null) { src.sendFailure(Component.literal("No template " + id)); return 0; }
        var size = t.getSize();
        for (int cx = (pos.getX() - 8) >> 4; cx <= (pos.getX() + size.getX() + 8) >> 4; cx++)
            for (int cz = (pos.getZ() - 8) >> 4; cz <= (pos.getZ() + size.getZ() + 8) >> 4; cz++) level.getChunk(cx, cz);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = pos.getX() - 3; x <= pos.getX() + size.getX() + 2; x++)
            for (int z = pos.getZ() - 3; z <= pos.getZ() + size.getZ() + 2; z++) {
                level.setBlock(m.set(x, pos.getY() - 1, z), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = pos.getY(); y < pos.getY() + size.getY() + 2; y++) {
                    m.set(x, y, z);
                    if (!level.getBlockState(m).isAir()) level.setBlock(m, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
            }
        t.placeInWorld(level, pos, pos, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor.INSTANCE).addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor.STRUCTURE_BLOCK), level.getRandom(), 2);
        // Relight the chunks we touched, so interiors behind glass aren't saved dark (previews render saved light).
        var light = level.getChunkSource().getLightEngine();
        for (int cx = (pos.getX() - 8) >> 4; cx <= (pos.getX() + size.getX() + 8) >> 4; cx++)
            for (int cz = (pos.getZ() - 8) >> 4; cz <= (pos.getZ() + size.getZ() + 8) >> 4; cz++) {
                var chunk = level.getChunk(cx, cz);
                try {
                    light.initializeLight(chunk, false).thenCompose(c -> light.lightChunk(c, false));
                    light.tryScheduleUpdate();
                } catch (Exception e) {
                    CobbleRegions.LOG.warn("[Cobble Regions] Relight failed at chunk {} {}: {}", cx, cz, e.toString());
                }
                chunk.setUnsaved(true);
            }
        level.save(null, true, false);
        CobbleRegions.LOG.info("[Cobble Regions] Placed template {} at {} {} {} ({}x{}x{})", id, pos.getX(), pos.getY(), pos.getZ(), size.getX(), size.getY(), size.getZ());
        src.sendSuccess(() -> Component.literal("Placed " + id), false);
        return 1;
    }

    /** preview [radius] [step]: fast biome map. preview terrain [radius] [step]: real heights (slow). */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> previewTree(
            com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> lit, boolean terrain) {
        return lit.executes(c -> preview(c, 1024, 0, terrain))
                .then(Commands.argument("radius", IntegerArgumentType.integer(64, 30000))
                        .executes(c -> preview(c, IntegerArgumentType.getInteger(c, "radius"), 0, terrain))
                        .then(Commands.argument("step", IntegerArgumentType.integer(1, 256))
                                .executes(c -> preview(c, IntegerArgumentType.getInteger(c, "radius"), IntegerArgumentType.getInteger(c, "step"), terrain))));
    }

    private static int here(CommandContext<CommandSourceStack> c) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null) { c.getSource().sendFailure(Component.literal("CobbleRegions is not active in this world.")); return 0; }
        BlockPos p = BlockPos.containing(c.getSource().getPosition());
        WorldMask.Sample m = s.mask.sample(p.getX(), p.getZ());
        String where = m.isVanilla() ? "vanilla (excluded)" : m.isLand() ? "land" : "ocean";
        StringBuilder sb = new StringBuilder("CobbleRegions: ").append(where)
                .append(String.format(" | land %.2f, vanilla %.2f, shelf %.2f, target %.2f", m.land(), m.vanilla(), m.shelf(), m.target()));
        if (m.landmass() != null) {
            Landmass lm = m.landmass();
            int[] rc = lm.rowCol(p.getX(), p.getZ());
            sb.append(" | ").append(lm.name).append(" row ").append(rc[0] + 1).append(" col ").append(rc[1] + 1);
            if (m.cell() != null) sb.append(" cell '").append(m.cell().token()).append("'");
        }
        var col = s.column(p.getX(), p.getZ());
        if (col.town() != null && col.flatW() > 0) sb.append(" | town ").append(col.town().name).append(String.format(" (level y=%d, weight %.2f)", s.placesAt(p.getX(), p.getZ()).townHeight(col.town()), col.flatW()));
        if (col.road() != null && col.roadEdge() < 10) sb.append(" | ").append(col.road().name).append(String.format(" (%.1f blocks %s the edge)", Math.abs(col.roadEdge()), col.roadEdge() <= 0 ? "inside" : "outside"));
        if (col.tunnel() != null && col.tunnelD() < 10) sb.append(" | cave ").append(col.tunnel().name).append(String.format(" (floor y=%.0f)", col.tunnelFloor()));
        ServerLevel level = c.getSource().getServer().overworld();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int surface = gen.getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
        sb.append(" | generated surface y=").append(surface).append(" biome ")
                .append(biomeName(gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(surface), QuartPos.fromBlock(p.getZ()), rs.sampler())));
        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    /** Headless pre-generation of several boxes one after the other, then save and stop. */
    /** Pregen boxes round both ends of every bridge span (one box for a short bridge), `half` blocks out. */
    private static String bridgeBoxes(CobbleRegionsState s, int half) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (var p : s.places) {
            p.profileAllRoads();
            for (var r : p.roads) for (double[] sp : r.spans()) {
                double[] a = r.at(sp[0]), b = r.at(sp[1]);
                if (Math.hypot(b[0] - a[0], b[1] - a[1]) < 80)
                    out.add((int) (Math.min(a[0], b[0]) - half) + "," + (int) (Math.min(a[1], b[1]) - half) + "," + (int) (Math.max(a[0], b[0]) + half) + "," + (int) (Math.max(a[1], b[1]) + half));
                else for (double[] q : new double[][]{a, b})
                    out.add((int) (q[0] - half) + "," + (int) (q[1] - half) + "," + (int) (q[0] + half) + "," + (int) (q[1] + half));
            }
        }
        CobbleRegions.LOG.info("[Cobble Regions] Pregen: {} boxes round the bridges", out.size());
        return out.isEmpty() ? "0,0,1,1" : String.join(";", out);
    }

    private static void pregenBoxes(net.minecraft.server.MinecraftServer server, String[] boxes, int i) {
        if (i >= boxes.length) {
            server.saveAllChunks(false, true, true);
            server.halt(false);
            return;
        }
        String[] p = boxes[i].split(",");
        CobbleRegions.LOG.info(Pregen.start(server, Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()),
                Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()), msg -> pregenBoxes(server, boxes, i + 1)));
    }

    private static int checkStructures(CommandContext<CommandSourceStack> c, boolean all) {
        CommandSourceStack src = c.getSource();
        String r = StructureCheck.start(src.getServer(), 3, all, summary -> src.sendSuccess(() -> Component.literal(summary), true));
        src.sendSuccess(() -> Component.literal(r), false);
        return 1;
    }

    private static int islands(CommandContext<CommandSourceStack> c) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null || s.sky == null) { c.getSource().sendFailure(Component.literal("CobbleRegions sky islands are off in this world.")); return 0; }
        var pos = c.getSource().getPosition();
        var list = s.sky.near(pos.x, pos.z, 2000);
        if (list.isEmpty()) { c.getSource().sendSuccess(() -> Component.literal("No sky islands within 2000 blocks."), false); return 1; }
        StringBuilder sb = new StringBuilder("Nearest sky islands:");
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            var is = list.get(i);
            sb.append(String.format("%n  %d ~%d %d  radius %d  (%s)", (int) is.cx(), (int) is.topY(), (int) is.cz(), (int) is.radius(), s.sky.biomeId(is)));
        }
        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    private static String biomeName(Holder<Biome> b) { return b.unwrapKey().map(k -> k.location().toString()).orElse("?"); }

    private static int preview(CommandContext<CommandSourceStack> c, int radius, int step, boolean terrain) {
        if (CobbleRegionsState.get() == null) { c.getSource().sendFailure(Component.literal("CobbleRegions is not active in this world.")); return 0; }
        if (step <= 0) step = Math.max(1, radius / (terrain ? 192 : 512));
        BlockPos p = BlockPos.containing(c.getSource().getPosition());
        CommandSourceStack src = c.getSource();
        MinecraftServer server = src.getServer();
        int st = step;
        src.sendSuccess(() -> Component.literal("CobbleRegions: rendering " + (2 * radius / st) + "px " + (terrain ? "terrain" : "biome") + " preview around " + p.getX() + ", " + p.getZ() + "..."), false);
        startPreview(server, p.getX(), p.getZ(), radius, st, terrain, msg -> server.execute(() -> src.sendSuccess(() -> Component.literal(msg), false)));
        return 1;
    }

    /**
     * Renders a map from the real generator without creating chunks, to {@code <world>/cobbleregions/preview_*.png}.
     * Biome mode samples biomes at sea level (fast; oceans and beaches come from the natural generator).
     * Terrain mode also computes the real surface height per pixel (accurate, much slower).
     */
    public static Thread startPreview(MinecraftServer server, int cx, int cz, int radius, int step, boolean terrain, Consumer<String> done) {
        ServerLevel level = server.overworld();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        Path out = ConfigLoader.worldDir(server).resolve("preview_" + (terrain ? "terrain" : "biomes") + "_" + cx + "_" + cz + "_r" + radius + ".png");
        RUNNING.incrementAndGet();
        Thread t = new Thread(() -> {
            try {
                long t0 = System.currentTimeMillis();
                int n = 2 * radius / step;
                int sea = gen.getSeaLevel();
                BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
                Map<String, Integer> legend = new ConcurrentSkipListMap<>();
                Map<String, java.util.concurrent.atomic.LongAdder> counts = new java.util.concurrent.ConcurrentHashMap<>();
                CobbleRegionsState st = CobbleRegionsState.get();
                int[] pixels = new int[n * n];
                // The generator's noise is thread-safe (C2ME relies on the same), so render rows in parallel.
                IntStream.range(0, n).parallel().forEach(j -> {
                    for (int i = 0; i < n; i++) {
                        int x = cx - radius + i * step, z = cz - radius + j * step;
                        int hgt = terrain ? gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) : sea;
                        Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(Math.max(hgt, sea)), QuartPos.fromBlock(z), rs.sampler());
                        int rgb;
                        counts.computeIfAbsent(biomeName(b), k -> new java.util.concurrent.atomic.LongAdder()).increment();
                        SkyIslands.Island island = !terrain && st != null && st.sky != null ? st.sky.at(x, z) : null;
                        if (island != null) {
                            Holder<Biome> ib = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock((int) island.topY()), QuartPos.fromBlock(z), rs.sampler());
                            int base = colorFor(biomeName(ib));
                            legend.put(biomeName(ib) + " (sky island)", base);
                            rgb = rgb(((base >> 16) & 255) * 0.6 + 100, ((base >> 8) & 255) * 0.6 + 100, (base & 255) * 0.6 + 100);
                        } else if (!terrain && (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_DEEP_OCEAN))) {
                            rgb = b.is(BiomeTags.IS_DEEP_OCEAN) ? 0x143C8C : 0x2462B4;
                        } else if (!terrain && b.is(BiomeTags.IS_RIVER)) {
                            rgb = 0x4A8CD8;
                        } else if (hgt < sea) {
                            double depth = Math.min(1, (sea - hgt) / 40.0);
                            rgb = rgb(30 - 20 * depth, 110 - 70 * depth, 200 - 90 * depth);
                        } else {
                            String id = b.unwrapKey().map(k -> k.location().toString()).orElse("?");
                            int base = b.is(BiomeTags.IS_BEACH) ? 0xE8D9A0 : colorFor(id);
                            legend.put(id, base);
                            double shade = 0.75 + 0.35 * Math.min(1, (hgt - sea) / 120.0);
                            rgb = rgb(((base >> 16) & 255) * shade, ((base >> 8) & 255) * shade, (base & 255) * shade);
                        }
                        if (st != null) { // towns, roads and tunnels on top
                            var col = st.column(x, z);
                            if (col.town() != null && col.flatW() > 0.9) rgb = 0x8A8A8A;
                            if (col.tunnel() != null && col.tunnelD() < 3) rgb = 0x222222;
                            else if (col.road() != null && col.roadEdge() <= Math.max(0, step / 2.0)) rgb = 0xF0D8A0;
                        }
                        pixels[j * n + i] = rgb;
                    }
                });
                img.setRGB(0, 0, n, n, pixels, 0, n);
                CobbleRegionsState s = CobbleRegionsState.get();
                if (s != null && s.spawn != null) dot(img, (s.spawn.getX() - cx + radius) / step, (s.spawn.getZ() - cz + radius) / step, 0xFF2020);
                Files.createDirectories(out.getParent());
                ImageIO.write(img, "png", out.toFile());
                StringBuilder sb = new StringBuilder();
                legend.forEach((id, col) -> sb.append(String.format("#%06X  %s%n", col, id)));
                sb.append(String.format("%nBiome share of the sampled %s (%d samples):%n", terrain ? "surface" : "sea-level layer", (long) n * n));
                counts.entrySet().stream().sorted((a, b2) -> Long.compare(b2.getValue().sum(), a.getValue().sum()))
                        .forEach(e -> sb.append(String.format("%6.2f%%  %s%n", 100.0 * e.getValue().sum() / ((double) n * n), e.getKey())));
                Files.writeString(out.resolveSibling(out.getFileName().toString().replace(".png", "_legend.txt")), sb.toString());
                String msg = "CobbleRegions: preview written to " + out + " in " + (System.currentTimeMillis() - t0) / 1000 + "s";
                CobbleRegions.LOG.info(msg);
                done.accept(msg);
            } catch (IOException | RuntimeException e) {
                CobbleRegions.LOG.error("[Cobble Regions] Preview failed", e);
                done.accept("CobbleRegions: preview failed: " + e);
            } finally {
                RUNNING.decrementAndGet();
            }
        }, "CobbleRegions preview");
        t.setDaemon(true);
        t.start();
        return t;
    }

    /** Checks the wrap really reached the world's noise router, then runs the optional headless preview. */
    public static void onServerStarted(MinecraftServer server) {
        CobbleRegionsState s = CobbleRegionsState.get();
        if (s == null) return;
        dev.cobbleregions.gen.LeagueLink.ensure(server, s);
        RandomState rs = server.overworld().getChunkSource().randomState();
        for (int[] p : new int[][]{{30011, 30011}, {-30011, 30011}, {30011, -30011}, {-30011, -30011}, {90011, 7}}) {
            WorldMask.Sample m = s.mask.sample(p[0], p[1]);
            if (m.land() > 0 || m.vanilla() > 0) continue;
            double v = rs.router().continents().compute(new DensityFunction.SinglePointContext(p[0], 0, p[1]));
            // Packs may remap continentalness afterwards (Terralith does), so only check that it reads as ocean.
            double hi = Math.max(s.mask.cfg.oceanMax, s.mask.cfg.shallowMax);
            if (v > Math.max(hi, -0.19) + 1e-6) {
                CobbleRegions.LOG.error("[Cobble Regions] The overworld noise router does not read minecraft:overworld/continents "
                        + "(got {} at {}, {}, outside the ocean range). Another mod or datapack replaced the router; terrain will not follow the matrix.", v, p[0], p[1]);
            } else {
                CobbleRegions.LOG.info("[Cobble Regions] Continents hook verified on the live noise router.");
            }
            break;
        }

        if (Boolean.getBoolean("cobbleregions.skyStats") && s.sky != null) { // dev: sky islands over land, old vs new rule
            double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
            for (Landmass lm : s.mask.landmasses) {
                x0 = Math.min(x0, lm.originX - 3000); z0 = Math.min(z0, lm.originZ - 3000);
                x1 = Math.max(x1, lm.originX + (double) lm.cols * lm.cell + 3000); z1 = Math.max(z1, lm.originZ + (double) lm.rows * lm.cell + 3000);
            }
            CobbleRegions.LOG.info("[Cobble Regions] " + s.sky.census(x0, z0, x1, z1));
        }
        if (Boolean.getBoolean("cobbleregions.tunnelLog")) for (var pl : s.places) for (String line : pl.describeTunnels(4)) CobbleRegions.LOG.info("[Cobble Regions] tunnel {}", line);
        String colLog = System.getProperty("cobbleregions.columnLog"); // dev: "x0,z0,x1,z1,step;..." logs the shaping columns there
        if (colLog != null) for (String part : colLog.split(";")) {
            String[] q = part.trim().split(",");
            if (q.length < 5) continue;
            int cx0 = Integer.parseInt(q[0].trim()), cz0 = Integer.parseInt(q[1].trim()), cx1 = Integer.parseInt(q[2].trim()), cz1 = Integer.parseInt(q[3].trim()), st = Integer.parseInt(q[4].trim());
            for (int zz = cz0; zz <= cz1; zz += st) for (int xx = cx0; xx <= cx1; xx += st) {
                var pl = s.placesAt(xx, zz);
                var c = s.column(xx, zz);
                CobbleRegions.LOG.info("[Cobble Regions] col {} {} nat {} w {} h {} road {} edge {} town {} water {} river {} deck {}", xx, zz,
                        pl == null ? -1 : pl.surfaceEstimate(xx, zz), String.format("%.2f", c.flatW()), String.format("%.1f", c.flatH()),
                        c.road() == null ? "-" : c.road().name, String.format("%.1f", Math.min(999, c.roadEdge())), c.town() == null ? "-" : c.town().name,
                        String.format("%.1f", c.waterLevel()), c.river() == null ? "-" : c.river().name, String.format("%.1f", c.deck()));
            }
        }
        String pregen = System.getProperty("cobbleregions.pregen"); // "x0,z0,x1,z1[;x0,z0,x1,z1...]" (blocks): generate each, save, stop
        if (pregen != null && !pregen.isBlank()) {
            // "bridges" or "bridges:<half>" (then more boxes after ';'): a box round both ends of every route bridge (the
            // bridge audit, B-01/B-02)
            if (pregen.startsWith("bridges")) {
                String head = pregen.split(";", 2)[0], rest = pregen.contains(";") ? pregen.substring(pregen.indexOf(';')) : "";
                pregen = bridgeBoxes(s, head.contains(":") ? Integer.parseInt(head.substring(head.indexOf(':') + 1).trim()) : 24) + rest;
            }
            pregenBoxes(server, pregen.split(";"), 0);
            return;
        }
        String check = System.getProperty("cobbleregions.checkStructures");
        if (check != null && !check.isBlank()) { // headless structure check: generate, render, save, stop
            CobbleRegions.LOG.info(check.equals("roads") || check.equals("roadgaps") ? StructureCheck.startRoads(server, check.equals("roads"), summary -> {
                CobbleRegions.LOG.info(summary);
                server.saveAllChunks(false, true, true);
                server.halt(false);
            }) : StructureCheck.start(server, 3, check.equals("all"), summary -> {
                CobbleRegions.LOG.info(summary);
                server.saveAllChunks(false, true, true);
                server.halt(false);
            }));
            return;
        }
        if (Boolean.getBoolean("cobbleregions.oceanStats")) { // dev: spread of the natural continent noise over open ocean
            java.util.List<Double> ns = new java.util.ArrayList<>();
            double min = s.mask.cfg.oceanMin, max = s.mask.cfg.oceanMax;
            for (int i = 0; i < 40000; i++) {
                int x = 5000 + (i % 200) * 97, z = 5000 + (i / 200) * 97;
                if (s.mask.sample(x, z).land() > 0) continue;
                double v = rs.router().continents().compute(new DensityFunction.SinglePointContext(x, 0, z));
                ns.add((v - min) / (max - min) * 2 - 1);
            }
            java.util.Collections.sort(ns);
            StringBuilder sb = new StringBuilder("[Cobble Regions] natural continents percentiles:");
            for (int q : new int[]{1, 5, 10, 25, 40, 50, 60, 75, 90, 95, 99}) sb.append(String.format(" p%d=%.3f", q, ns.get(ns.size() * q / 100)));
            CobbleRegions.LOG.info(sb.toString());
        }
        String prop = System.getProperty("cobbleregions.previewOnStart");
        if (prop != null) {
            int radius = Integer.parseInt(prop);
            boolean exit = Boolean.getBoolean("cobbleregions.exitAfterPreview");
            int cx = s.spawn != null ? s.spawn.getX() : 0, cz = s.spawn != null ? s.spawn.getZ() : 0;
            // Dev/test hook: generate the chunks of forced-structure cells so placement shows up in the log.
            if (Boolean.getBoolean("cobbleregions.generateForced")) {
                for (Landmass lm : s.mask.landmasses) for (long[] p : lm.forcedCells().keySet()) server.overworld().getChunk((int) (p[0] >> 4), (int) (p[1] >> 4));
            }
            String cmds = System.getProperty("cobbleregions.testCommands");
            String file = System.getProperty("cobbleregions.testCommandsFile");
            if (file != null && !file.isBlank()) {
                try { cmds = java.nio.file.Files.readString(java.nio.file.Path.of(file)); }
                catch (java.io.IOException e) { CobbleRegions.LOG.error("[Cobble Regions] Could not read test commands from {}", file, e); }
            }
            if (cmds != null) for (String c : cmds.split("[;\n]")) if (!c.isBlank()) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c.strip());
            startPreview(server, cx, cz, radius, Math.max(1, radius / 384), false, msg -> {
                if (!exit) return;
                Thread w = new Thread(() -> {
                    while (RUNNING.get() > 0) { try { Thread.sleep(500); } catch (InterruptedException ignored) { return; } }
                    server.execute(() -> server.halt(false));
                }, "CobbleRegions preview wait");
                w.setDaemon(true);
                w.start();
            });
        }
    }

    private static void dot(BufferedImage img, int x, int y, int rgb) {
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
            int px = x + dx, py = y + dy;
            if (px >= 0 && py >= 0 && px < img.getWidth() && py < img.getHeight()) img.setRGB(px, py, rgb);
        }
    }

    private static int colorFor(String id) {
        int h = id.hashCode();
        float hue = ((h & 0xFFFF) / 65535f) * 0.55f + 0.05f; // yellows, greens, teals, avoid ocean blue
        float sat = 0.45f + ((h >>> 16) & 0xFF) / 255f * 0.35f;
        return java.awt.Color.HSBtoRGB(hue, sat, 0.75f) & 0xFFFFFF;
    }

    private static int rgb(double r, double g, double b) {
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
