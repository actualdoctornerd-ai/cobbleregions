package dev.cobbleregions.gen;

import dev.cobbleregions.world.Column;
import dev.cobbleregions.world.Lake;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.world.CobbleRegionsState;
import dev.cobbleregions.world.Places;
import dev.cobbleregions.world.StructureReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lake-guardian structures (Legendary Monuments' Verity, Valor, Acuity) in the planned lakes, finished after decoration
 * (called from {@code GuardianLakeMixin}). Each is a round pond with its own grass shore band; inside a planned lake that
 * band stood as a ring of land, with trees, in the middle of the water (L-02). Where the planned lake's water is, the
 * band and whatever grew on it are opened up into lake water; the guardian's island and islets in the middle are kept.
 * The pond's own floor is brought down to the lake's bed, so no circle shows through the water. A guardian whose own
 * surface is ice (Acuity) freezes its whole lake evenly.
 */
public final class LakeGuardians {
    private LakeGuardians() {}

    /** A lake-guardian structure start near a chunk: its id, whole box, pond centre and the radius where its shore band starts. */
    public record Guardian(String id, BoundingBox box, double cx, double cz, double ringR) {}

    /** Share of the pond's half-width inside which its island and islets lie; the shore band is outside it. */
    static final double GUARDIAN_SHORE = 0.8;
    /** How far outside the chunk trees on the shore band can reach with their leaves. */
    static final int LEAF_REACH = 4;
    private static final AtomicLong OPENED = new AtomicLong();
    private static final java.util.Set<String> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** The lake-guardian starts whose pieces reach this chunk. */
    public static List<Guardian> find(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        List<Guardian> out = new ArrayList<>();
        if (structures == null) return out;
        var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var section = SectionPos.bottomOf(chunk);
        for (var e : chunk.getAllReferences().entrySet()) {
            var key = reg.getKey(e.getKey());
            if (key == null || !key.getNamespace().equals("legendarymonuments") || !key.getPath().startsWith("lake_")) continue;
            for (var st : structures.startsForStructure(section, e.getKey())) {
                if (!st.isValid()) continue;
                BoundingBox b = StructureReference.waterBox(st.getPieces(), level.getLevel().getStructureManager());
                if (b == null) b = st.getBoundingBox();   // the pond's own pieces (not its entrance building) set the middle
                double half = Math.min(b.getXSpan(), b.getZSpan()) / 2.0;
                Guardian g = new Guardian(key.toString(), st.getBoundingBox(), (b.minX() + b.maxX() + 1) / 2.0, (b.minZ() + b.maxZ() + 1) / 2.0, half * GUARDIAN_SHORE);
                if (LOGGED.add(g.id() + g.box()))
                    CobbleRegions.LOG.info("[Cobble Regions] {}: pond centre {} {}, island radius {}, box {}", g.id(), g.cx(), g.cz(), g.ringR(), g.box());
                out.add(g);
            }
        }
        return out;
    }

    /** Whether this lake's guardian has an ice surface, so the whole lake freezes (worked out once per lake). */
    public static boolean frozen(Lake lk, WorldGenLevel level) {
        Boolean f = lk.frozen;
        if (f == null) {
            f = lk.guardian != null && StructureReference.frozenSurface(lk.guardian, level.registryAccess(), level.getLevel().getStructureManager());
            lk.frozen = f;
        }
        return f;
    }

    /** Whether (x, z) lies inside this lake's guardian's box within its island radius (its island, islets and open middle). */
    public static boolean onIsland(List<Guardian> gs, Lake lk, int x, int z) {
        for (Guardian g : gs) if (inBox(g, lk, x, z) && Math.hypot(x + 0.5 - g.cx(), z + 0.5 - g.cz()) < g.ringR()) return true;
        return false;
    }

    private static boolean onShore(List<Guardian> gs, Lake lk, int x, int z) {
        for (Guardian g : gs) if (inBox(g, lk, x, z) && Math.hypot(x + 0.5 - g.cx(), z + 0.5 - g.cz()) >= g.ringR()) return true;
        return false;
    }

    /**
     * The lake's top water block here: the column's, or the planned lake's own where a cavern under the lake takes the
     * column (Acuity's and Verity's caverns lie under their ponds: the band over them was left standing).
     */
    public static int surface(Places pl, Column c, int x, int z) {
        return c.hasWater() ? (int) Math.floor(c.waterLevel()) : pl.lakeSurfaceAt(x, z);
    }

    /** Open water a pond column needs from the surface down before its floor is deepened (the island's slopes have less). */
    static final int POND_OPEN = 5;

    /** The planned lake's bed block here: as deep as the lake's own basin (Water.basinDepth). */
    private static int bedY(Places pl, Lake lk, int x, int z, int top) {
        double e = Math.max(0, pl.lakeInside(x + 0.5, z + 0.5));
        return top - (int) Math.round(dev.cobbleregions.world.Water.basinDepth(lk, e, x + 0.5, z + 0.5));
    }

    /** A lake-bed block at `bed` if the column is open there (clay, like the lake bed); returns 1 if it placed one. */
    private static int floor(ChunkAccess chunk, BlockPos.MutableBlockPos m, int x, int bed, int z) {
        m.set(x, bed, z);
        BlockState b = chunk.getBlockState(m);
        if (!b.isAir() && b.getFluidState().isEmpty()) return 0;
        chunk.setBlockState(m, Blocks.CLAY.defaultBlockState(), false);
        return 1;
    }

    private static boolean inBox(Guardian g, Lake lk, int x, int z) {
        return g.id().equals(lk.guardian) && x >= g.box().minX() && x <= g.box().maxX() && z >= g.box().minZ() && z <= g.box().maxZ();
    }

    /**
     * Opens the guardians' shore bands into lake water: in this chunk (and, for trees' leaves, LEAF_REACH blocks around
     * it), on columns inside the planned lake's water and outside the guardian's island radius, anything above the water
     * goes and the band itself, from the surface down 4, becomes water (ice on a frozen lake). Roads and bridges stay.
     */
    public static long openShores(CobbleRegionsState s, WorldGenLevel level, ChunkAccess chunk, List<Guardian> gs) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int cx = chunk.getPos().getMinBlockX(), cz = chunk.getPos().getMinBlockZ();
        long n = 0;
        for (int x = cx - LEAF_REACH; x < cx + 16 + LEAF_REACH; x++) for (int z = cz - LEAF_REACH; z < cz + 16 + LEAF_REACH; z++) {
            boolean own = x >= cx && x < cx + 16 && z >= cz && z < cz + 16;
            Places pl = s.placesAt(x, z);
            if (pl == null || pl.lakes.isEmpty()) continue;
            Lake lk = pl.lakeAt(x, z);
            if (lk == null || lk.guardian == null || !onShore(gs, lk, x, z)) continue;
            Column c = s.column(x, z);
            int top = surface(pl, c, x, z);
            if (top == Integer.MIN_VALUE || c.river() != null || c.onBridge() || c.onRoad()) continue;   // road() is set for its whole shaping reach (~60 blocks)
            for (int y = top + 1; y <= top + 24; y++) {   // plants, trees and snow on the band
                m.set(x, y, z);
                BlockState b = own ? chunk.getBlockState(m) : level.getBlockState(m);
                if (b.isAir()) continue;
                if (!own && !(b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS))) continue;   // next door: only overhanging trees
                if (own) chunk.setBlockState(m, Blocks.AIR.defaultBlockState(), false); else level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                n++;
            }
            if (!own) continue;
            BlockState fill = frozen(lk, level) ? Blocks.ICE.defaultBlockState() : Blocks.WATER.defaultBlockState();
            int bed = bedY(pl, lk, x, z, top);
            for (int y = top; y > bed; y--) {   // the band itself, down to the lake's own bed
                m.set(x, y, z);
                BlockState b = chunk.getBlockState(m);
                if (b.is(Blocks.WATER) && y < top) continue;
                BlockState want = y == top ? fill : Blocks.WATER.defaultBlockState();
                if (b != want) { chunk.setBlockState(m, want, false); n++; }
            }
            n += floor(chunk, m, x, bed, z);
        }
        // The pond's own floor (shallower than the planned lake, and dirt where the lake bed is clay or sand) left a
        // circle on the lake bed: open-water columns inside the island radius are deepened to the lake's own bed. Only
        // columns with at least POND_OPEN blocks of open water: the island, islets and their underwater slopes stay.
        for (int x = cx; x < cx + 16; x++) for (int z = cz; z < cz + 16; z++) {
            Places pl = s.placesAt(x, z);
            if (pl == null || pl.lakes.isEmpty()) continue;
            Lake lk = pl.lakeAt(x, z);
            if (lk == null || lk.guardian == null || !onIsland(gs, lk, x, z)) continue;
            Column c = s.column(x, z);
            int top = surface(pl, c, x, z), y = top;
            if (top == Integer.MIN_VALUE || c.river() != null || c.onBridge() || c.onRoad()) continue;   // road() is set for its whole shaping reach (~60 blocks)
            boolean open = true;
            for (; y > top - POND_OPEN; y--) {
                m.set(x, y, z);
                BlockState b = chunk.getBlockState(m);
                if (!(b.is(Blocks.WATER) || y == top && b.is(Blocks.ICE))) { open = false; break; }
            }
            if (!open) continue;
            int bed = bedY(pl, lk, x, z, top);
            for (y = top - POND_OPEN; y > bed; y--) {
                m.set(x, y, z);
                if (!chunk.getBlockState(m).is(Blocks.WATER)) { chunk.setBlockState(m, Blocks.WATER.defaultBlockState(), false); n++; }
            }
            n += floor(chunk, m, x, bed, z);
        }
        if (n > 0) {
            long total = OPENED.addAndGet(n);
            if (total / 5000 != (total - n) / 5000) CobbleRegions.LOG.info("[Cobble Regions] Lake guardian shores: {} blocks opened into lake water so far", total);
        }
        return n;
    }
}
