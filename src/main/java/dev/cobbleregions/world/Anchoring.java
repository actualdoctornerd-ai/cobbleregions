package dev.cobbleregions.world;

import dev.cobbleregions.CobbleRegions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Applies a landmark's {@link CobbleRegionsState.Placement} to a freshly generated structure: drop pieces, centre, set its height. */
public final class Anchoring {
    private Anchoring() {}

    public static StructureStart apply(String label, StructureStart start, Structure structure, CobbleRegionsState.Placement pl,
                                       ChunkGenerator gen, RandomState rs, ChunkAccess chunk, StructureTemplateManager templates) {
        List<StructurePiece> ps = new ArrayList<>(start.getPieces());
        if (!pl.without().isEmpty()) {
            int before = ps.size();
            ps.removeIf(p -> matches(p, pl.without()));
            if (ps.isEmpty()) { CobbleRegions.LOG.warn("[Cobble Regions] {}: 'without' would remove every piece; keeping them all", label); ps = new ArrayList<>(start.getPieces()); }
            else if (ps.size() < before) CobbleRegions.LOG.info("[Cobble Regions] {}: left out {} piece(s) matching {}", label, before - ps.size(), pl.without());
        }
        BoundingBox bb = BoundingBox.encapsulatingBoxes(ps.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        int dx = 0, dz = 0;
        if (pl.centre()) {
            // A lake guardian centres its own pond (not its entrance building) on the planned lake's centre.
            BoundingBox mid = "lake".equals(pl.anchor()) ? StructureReference.waterBox(ps, templates) : null;
            if (mid == null) mid = bb;
            dx = pl.x() - (mid.minX() + mid.maxX()) / 2;
            dz = pl.z() - (mid.minZ() + mid.maxZ()) / 2;
            if ("lake".equals(pl.anchor())) {
                // Every piece must stay within the 8 chunks around the start chunk that look for this start's pieces.
                int reach = 8 * 16, x0 = chunk.getPos().getMinBlockX() - reach, x1 = chunk.getPos().getMaxBlockX() + reach;
                int z0 = chunk.getPos().getMinBlockZ() - reach, z1 = chunk.getPos().getMaxBlockZ() + reach;
                dx = Math.max(x0 - bb.minX(), Math.min(x1 - bb.maxX(), dx));
                dz = Math.max(z0 - bb.minZ(), Math.min(z1 - bb.maxZ(), dz));
            } else {
                dx = Math.max(-96, Math.min(96, dx)); // stay within the chunks that look for this start's pieces
                dz = Math.max(-96, Math.min(96, dz));
            }
            if ("lake".equals(pl.anchor()))
                CobbleRegions.LOG.info("[Cobble Regions] {}: pond centre moved by {}, {} onto the lake centre {}, {}", label, dx, dz, pl.x(), pl.z());
        }
        int dy = 0;
        if ("level".equals(pl.anchor())) {
            // Its own placement set it by the ground at the chunk's corner (jigsaw start); move it by how much the median ground
            // under its footprint differs from that.
            int own = gen.getBaseHeight(chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ(), Heightmap.Types.OCEAN_FLOOR_WG, chunk, rs);
            dy = footprintGround(bb.moved(dx, 0, dz), gen, rs, chunk) - own;
            if (Math.abs(dy) > 24) dy = 0; // not a surface structure (or a cliff edge): leave it
        } else if (pl.anchor() != null) {
            int cx = (bb.minX() + bb.maxX()) / 2 + dx, cz = (bb.minZ() + bb.maxZ()) / 2 + dz;
            int ground = ("pad".equals(pl.anchor()) || "entrance".equals(pl.anchor()) || "lake".equals(pl.anchor())) && pl.padY() != null ? pl.padY().getAsInt() // the levelled pad / lake under it
                    : "ground".equals(pl.anchor()) ? footprintGround(bb.moved(dx, 0, dz), gen, rs, chunk) // the median over its footprint
                    : gen.getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, chunk, rs); // first free block above solid ground or seabed
            StructureReference.Floor reference = "lake".equals(pl.anchor())
                    ? StructureReference.waterSurface(ps, templates) : StructureReference.floor(ps, templates);
            dy = switch (pl.anchor()) {
                case "buried" -> ground - 1 - pl.depth() - bb.maxY();
                // A sea structure that must stay under water (Manaphy's Sea Temple): seabed, sunk further in shallow water.
                case "sea" -> gen.getSeaLevel() - pl.depth() - bb.minY(); // a sky island set into the sea (Southern Island)
                case "underwater" -> Math.min(ground - pl.depth() - bb.minY(), gen.getSeaLevel() - 4 - bb.maxY());
                // A building on a city plot meets the terrain at its entrance, not at a basement's bottom.
                case "entrance" -> ground - 1 - pl.depth() - reference.y();
                // Lake guardian structures bring their own water/ice layer; make that layer one body with the atlas lake.
                case "lake" -> ground - reference.y();
                default -> ground - pl.depth() - bb.minY(); // ground, pad, seabed and other bottom-anchored structures
            };
            if ("entrance".equals(pl.anchor()) && reference.y() != bb.minY())
                CobbleRegions.LOG.info("[Cobble Regions] {}: entrance floor {} anchored at {} ({})", label, reference.y(), ground - 1 - pl.depth(), reference.source());
            if ("lake".equals(pl.anchor()))
                CobbleRegions.LOG.info("[Cobble Regions] {}: structure water surface {} anchored at lake surface {} ({})", label, reference.y(), ground, reference.source());
            int lo = chunk.getMinBuildHeight() + 1, hi = chunk.getMaxBuildHeight() - 1;
            if (bb.minY() + dy < lo) dy = lo - bb.minY();
            if (bb.maxY() + dy > hi) dy = hi - bb.maxY();
        }
        // A structure set on the ground: a foundation under any part of its bottom that overhangs a slope (CobbleRegionsState fills it).
        if (("ground".equals(pl.anchor()) || "level".equals(pl.anchor())) && CobbleRegionsState.get() != null) {
            BoundingBox f = bb.moved(dx, dy, dz);
            CobbleRegionsState.get().addLandmarkFoundation(f.minX(), f.minZ(), f.maxX(), f.maxZ(), f.minY());
        }
        if (dx == 0 && dy == 0 && dz == 0 && ps.size() == start.getPieces().size()) return start;
        for (StructurePiece p : ps) p.move(dx, dy, dz);
        return new StructureStart(structure, chunk.getPos(), start.getReferences(), new PiecesContainer(ps));
    }

    /**
     * First free block over the ground under a footprint: the median of its centre, corners and edge midpoints (the centre
     * alone set a structure on a slope by one spot: one side floated, the other was buried).
     */
    static int footprintGround(BoundingBox b, ChunkGenerator gen, RandomState rs, ChunkAccess chunk) {
        int mx = (b.minX() + b.maxX()) / 2, mz = (b.minZ() + b.maxZ()) / 2;
        int[][] pts = {{mx, mz}, {b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()},
                {mx, b.minZ()}, {mx, b.maxZ()}, {b.minX(), mz}, {b.maxX(), mz}};
        int[] hs = new int[pts.length];
        for (int i = 0; i < pts.length; i++) hs[i] = gen.getBaseHeight(pts[i][0], pts[i][1], Heightmap.Types.OCEAN_FLOOR_WG, chunk, rs);
        java.util.Arrays.sort(hs);
        return hs[hs.length / 2];
    }

    /** A piece matches by its piece type id (e.g. minecraft:shpr) or, for jigsaw pieces, its template name. */
    private static boolean matches(StructurePiece p, List<String> patterns) {
        ResourceLocation type = BuiltInRegistries.STRUCTURE_PIECE.getKey(p.getType());
        String t = type == null ? "" : type.toString();
        String el = p instanceof PoolElementStructurePiece pe ? pe.getElement().toString().toLowerCase(Locale.ROOT) : "";
        for (String s : patterns) {
            String q = s.toLowerCase(Locale.ROOT);
            if (t.equals(q) || (!el.isEmpty() && el.contains(q))) return true;
        }
        return false;
    }
}
