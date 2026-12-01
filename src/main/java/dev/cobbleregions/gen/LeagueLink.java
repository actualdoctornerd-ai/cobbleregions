package dev.cobbleregions.gen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Two buildings that act as one: the Kanto League stands at Indigo Plateau (placed by worldgen), and the Johto League
 * stands far away on a sky island sealed in barrier blocks. A button on a bedrock-set command block just inside each
 * entrance teleports the player to the other one. Built once per world, on the first server start (config "leagueLink").
 */
public final class LeagueLink {
    private LeagueLink() {}

    public static void ensure(MinecraftServer server, CobbleRegionsState s) {
        JsonObject cfg = s.mask.cfg.leagueLink;
        if (cfg == null) return;
        Path done = CobbleRegionsState.dataDir == null ? null : CobbleRegionsState.dataDir.resolve("league-link.json");
        if (done != null && Files.exists(done)) return;
        ServerLevel level = server.overworld();
        try {
            JsonObject local = cfg.getAsJsonObject("local"), remote = cfg.getAsJsonObject("remote");
            // Both leagues come from COBBLEVERSE: without it (or without either building) there is nothing to link.
            if (!dev.cobbleregions.world.Availability.structure(str(local, "structure"))
                    || !dev.cobbleregions.world.Availability.template(ResourceLocation.parse(str(remote, "template")))) {
                CobbleRegions.LOG.info("[Cobble Regions] League link: {} or {} isn't installed; no league link", str(local, "structure"), str(remote, "template"));
                return;
            }
            // 1. The local building, as worldgen placed it: its template's origin and turn.
            Placed here = findLocal(level, local);
            if (here == null) { CobbleRegions.LOG.warn("[Cobble Regions] League link: {} not found near {}; not linked", str(local, "structure"), local.get("at")); return; }
            // 2. The remote building on its sky island.
            Placed there = buildRemote(level, remote);
            if (there == null) return;
            // 3. Teleporters both ways.
            BlockPos hereArrive = here.at(arr(local, "arrive")), thereArrive = there.at(arr(remote, "arrive"));
            teleporter(level, here.at(arr(local, "button")), here.centre(), thereArrive, there.centre(), str(local, "label"));
            teleporter(level, there.at(arr(remote, "button")), there.centre(), hereArrive, here.centre(), str(remote, "label"));
            level.save(null, true, false);
            if (done != null) {
                Files.createDirectories(done.getParent());
                Files.writeString(done, String.format("{\"local\": [%d, %d, %d], \"remote\": [%d, %d, %d]}",
                        hereArrive.getX(), hereArrive.getY(), hereArrive.getZ(), thereArrive.getX(), thereArrive.getY(), thereArrive.getZ()));
            }
            CobbleRegions.LOG.info("[Cobble Regions] League link built: {} at {} <-> {} at {}", str(local, "structure"), hereArrive.toShortString(),
                    str(remote, "template"), thereArrive.toShortString());
        } catch (Exception e) {
            CobbleRegions.LOG.error("[Cobble Regions] League link failed", e);
        }
    }

    /** A placed template: its origin, turn and size (template coordinates map to the world through these). */
    record Placed(BlockPos origin, Rotation rot, Vec3i size) {
        BlockPos at(int[] p) {
            return StructureTemplate.transform(new BlockPos(p[0], p[1], p[2]), Mirror.NONE, rot, BlockPos.ZERO).offset(origin);
        }
        BlockPos centre() { return at(new int[]{size.getX() / 2, 2, size.getZ() / 2}); }
    }

    private static Placed findLocal(ServerLevel level, JsonObject local) {
        ResourceLocation id = ResourceLocation.parse(str(local, "structure"));
        int[] at = arr(local, "at");
        var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        int ccx = at[0] >> 4, ccz = at[1] >> 4;
        for (int r = 0; r <= 8; r++) for (int cx = ccx - r; cx <= ccx + r; cx++) for (int cz = ccz - r; cz <= ccz + r; cz++) {
            if (Math.max(Math.abs(cx - ccx), Math.abs(cz - ccz)) != r) continue;
            var chunk = level.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, true);
            for (var e : chunk.getAllStarts().entrySet()) {
                if (!id.equals(reg.getKey(e.getKey()))) continue;
                StructureStart st = e.getValue();
                if (!st.isValid()) continue;
                for (StructurePiece p : st.getPieces()) {
                    if (!(p instanceof PoolElementStructurePiece pe)) continue;
                    var b = pe.getBoundingBox();
                    for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) level.getChunk(x, z); // generate it fully
                    Vec3i size = new Vec3i(b.getXSpan(), b.getYSpan(), b.getZSpan());
                    // template size before the turn
                    if (pe.getRotation() == Rotation.CLOCKWISE_90 || pe.getRotation() == Rotation.COUNTERCLOCKWISE_90) size = new Vec3i(b.getZSpan(), b.getYSpan(), b.getXSpan());
                    return new Placed(pe.getPosition(), pe.getRotation(), size);
                }
            }
        }
        return null;
    }

    private static Placed buildRemote(ServerLevel level, JsonObject remote) {
        ResourceLocation id = ResourceLocation.parse(str(remote, "template"));
        var t = level.getStructureManager().get(id).orElse(null);
        if (t == null) { CobbleRegions.LOG.warn("[Cobble Regions] League link: no template {}", id); return null; }
        Vec3i size = t.getSize();
        BlockPos pos = new BlockPos(remote.get("x").getAsInt(), remote.get("y").getAsInt(), remote.get("z").getAsInt());
        int pad = 6, margin = 3 * 16;
        int x0 = pos.getX() - pad, x1 = pos.getX() + size.getX() + pad, z0 = pos.getZ() - pad, z1 = pos.getZ() + size.getZ() + pad;
        for (int cx = (x0 - margin) >> 4; cx <= (x1 + margin) >> 4; cx++)
            for (int cz = (z0 - margin) >> 4; cz <= (z1 + margin) >> 4; cz++) level.getChunk(cx, cz);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // Sky island: an upside-down dome of stone under the footprint, grass on top.
        double cx = (x0 + x1) / 2.0, cz = (z0 + z1) / 2.0, rx = (x1 - x0) / 2.0, rz = (z1 - z0) / 2.0;
        int top = pos.getY() - 1, deepest = 0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            double d = Math.pow((x - cx) / rx, 2) + Math.pow((z - cz) / rz, 2);
            if (d > 1.0) continue;
            int depth = (int) Math.round(3 + 26 * Math.sqrt(1 - d));
            deepest = Math.max(deepest, depth);
            for (int y = top - depth; y <= top; y++) {
                var st = y == top ? Blocks.GRASS_BLOCK.defaultBlockState() : y >= top - 3 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                level.setBlock(m.set(x, y, z), st, 2);
            }
        }
        t.placeInWorld(level, pos, pos, new StructurePlaceSettings().addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor.INSTANCE).addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor.STRUCTURE_BLOCK), level.getRandom(), 2);
        // The template's bottom layer (y 0) is empty: fill it with the island's grass so the building sits on the island
        // instead of floating a block above it.
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            double d = Math.pow((x - cx) / rx, 2) + Math.pow((z - cz) / rz, 2);
            if (d > 1.0) continue;
            m.set(x, pos.getY(), z);
            if (level.getBlockState(m).isAir()) {
                level.setBlock(m.set(x, top, z), Blocks.DIRT.defaultBlockState(), 2);
                level.setBlock(m.set(x, pos.getY(), z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
        }
        // Sealed: barrier walls, roof and floor round the whole island and building (only where there's air).
        int bx0 = x0 - 2, bx1 = x1 + 2, bz0 = z0 - 2, bz1 = z1 + 2;
        int by0 = Math.max(level.getMinBuildHeight(), top - deepest - 2), by1 = Math.min(level.getMaxBuildHeight() - 1, pos.getY() + size.getY() + 2);
        var barrier = Blocks.BARRIER.defaultBlockState();
        for (int x = bx0; x <= bx1; x++) for (int z = bz0; z <= bz1; z++) for (int y = by0; y <= by1; y++) {
            boolean shell = x == bx0 || x == bx1 || z == bz0 || z == bz1 || y == by0 || y == by1;
            if (!shell) continue;
            m.set(x, y, z);
            if (level.getBlockState(m).isAir()) level.setBlock(m, barrier, 2);
        }
        CobbleRegions.LOG.info("[Cobble Regions] League link: {} placed on a sealed sky island at {} ({}x{}x{})", id, pos.toShortString(), size.getX(), size.getY(), size.getZ());
        return new Placed(pos, Rotation.NONE, size);
    }

    /** Button on a command block set in bedrock (at floor level), and a sign naming where it goes. */
    private static void teleporter(ServerLevel level, BlockPos button, BlockPos localCentre, BlockPos dest, BlockPos destCentre, String label) {
        BlockPos cmd = button.below();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            level.setBlock(cmd.offset(dx, 0, dz), Blocks.BEDROCK.defaultBlockState(), 2);
            level.setBlock(cmd.offset(dx, -1, dz), Blocks.BEDROCK.defaultBlockState(), 2);
        }
        level.setBlock(cmd, Blocks.COMMAND_BLOCK.defaultBlockState(), 2);
        double dx = destCentre.getX() - dest.getX(), dz = destCentre.getZ() - dest.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        String command = String.format(java.util.Locale.ROOT, "tp @p[distance=..6] %.1f %d %.1f %.0f 0", dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, yaw);
        if (level.getBlockEntity(cmd) instanceof CommandBlockEntity cbe) {
            cbe.getCommandBlock().setCommand(command);
            cbe.getCommandBlock().setTrackOutput(false);
            cbe.setChanged();
        }
        for (int y = 0; y <= 2; y++) level.setBlock(button.above(y), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(button, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR), 3);
        // sign beside it, facing the room
        BlockPos sp = button.offset(1, 0, 0);
        level.setBlock(sp, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(sp.above(), Blocks.AIR.defaultBlockState(), 2);
        int rot = Math.floorMod((int) Math.round(Math.atan2(-(localCentre.getX() - sp.getX()), localCentre.getZ() - sp.getZ()) / (Math.PI * 2) * 16), 16);
        level.setBlock(sp, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), 3);
        if (level.getBlockEntity(sp) instanceof SignBlockEntity sign) {
            SignText text = new SignText().setMessage(1, Component.literal("Press to go to"))
                    .setMessage(2, Component.literal(label == null ? "the other League" : "the " + label));
            sign.setText(text, true);
            sign.setText(text, false);
            sign.setWaxed(true);
            sign.setChanged();
        }
        CobbleRegions.LOG.info("[Cobble Regions] League link: teleporter at {} -> {} (arrival: floor {}, feet {}, head {}; beside the button: {} / {} / {} / {})",
                button.toShortString(), dest.toShortString(), name(level, dest.below()), name(level, dest), name(level, dest.above()),
                name(level, button.north()), name(level, button.south()), name(level, button.east()), name(level, button.west()));
    }

    private static String name(ServerLevel l, BlockPos p) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(l.getBlockState(p).getBlock()).getPath(); }
    private static String str(JsonObject o, String k) { return o != null && o.has(k) ? o.get(k).getAsString() : null; }
    private static int[] arr(JsonObject o, String k) {
        JsonArray a = o.getAsJsonArray(k);
        int[] r = new int[a.size()];
        for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsInt();
        return r;
    }
}
