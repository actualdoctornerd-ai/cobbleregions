package dev.cobbleregions.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The level a surface building meets the ground. A structure's bounding-box bottom is not necessarily its floor:
 * Pokemon Centers, Game Corners and other pack buildings can have basements. The entrance is found from the installed
 * template itself, the way the pack's own villages place it: a village building's {@code building_entrance} jigsaw is
 * set on the street's ground (vanilla's jigsaw placement), so the block under it is the floor that meets the ground.
 * Doors come only after that (H-04: a Mart whose only exterior door is on its second floor, over an open walk-in, sank
 * a storey; many builds have their door a block or so above the ground). Results are deterministic and cached per
 * template id.
 */
public final class StructureReference {
    private StructureReference() {}

    public record Floor(int y, String source) {}
    /** front: the side of the unrotated template its entrance faces, or null when no exterior door shows it. */
    private record Signal(int offset, String source, int rank, Direction front) {
        Signal(int offset, String source, int rank) { this(offset, source, rank, null); }
    }
    private record SurfaceSignal(int offset, int blocks, String source) {}
    private static final Signal NONE = new Signal(Integer.MIN_VALUE, "box bottom", 0);
    private static final SurfaceSignal NO_SURFACE = new SurfaceSignal(Integer.MIN_VALUE, 0, "box bottom");
    private static final Map<ResourceLocation, Signal> CACHE = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, SurfaceSignal> WATER_CACHE = new ConcurrentHashMap<>();
    private static volatile List<Block> doors;

    /** The solid entrance-floor block in world coordinates; falls back to the structure box's bottom. */
    public static Floor floor(List<? extends StructurePiece> pieces, StructureTemplateManager templates) {
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElse(null);
        Floor best = null;
        long bestScore = Long.MIN_VALUE;
        if (templates != null) for (StructurePiece piece : pieces) {
            if (!(piece instanceof PoolElementStructurePiece pe)) continue;
            ResourceLocation id = templateId(pe);
            if (id == null) continue;
            Signal signal = CACHE.computeIfAbsent(id, key -> signal(key, templates));
            if (signal == NONE) continue;
            BoundingBox box = piece.getBoundingBox();
            long area = (long) box.getXSpan() * box.getZSpan();
            long score = (long) signal.rank() * 1_000_000_000L + area;
            if (score > bestScore) {
                bestScore = score;
                best = new Floor(pe.getPosition().getY() + signal.offset(), signal.source() + " in " + id);
            }
        }
        return best != null ? best : new Floor(all == null ? 0 : all.minY(), "box bottom");
    }

    /**
     * floor(pieces), and where no door or connector in the templates shows it, the depth the structure's own file sinks it
     * under the ground. Cerulean's gym (COBBLEVERSE) is a template with 21 layers of round earth under it and no door;
     * set down by its bottom it stood over the town like a floating island.
     */
    public static Floor floor(List<? extends StructurePiece> pieces, StructureTemplateManager templates, net.minecraft.world.level.levelgen.structure.Structure structure) {
        Floor f = floor(pieces, templates);
        if (!f.source().equals("box bottom") || !(structure instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure js)) return f;
        var own = (dev.cobbleregions.mixin.JigsawStructureAccessor) (Object) js;
        if (own.cobbleregions$projectStartToHeightmap().isEmpty()
                || !(own.cobbleregions$startHeight() instanceof net.minecraft.world.level.levelgen.heightproviders.ConstantHeight ch)
                || !(ch.getValue() instanceof net.minecraft.world.level.levelgen.VerticalAnchor.Absolute a) || a.y() >= 0) return f;
        return new Floor(pieces.get(0).getBoundingBox().minY() - a.y() - 1, "sunk " + -a.y() + " blocks by its own file");
    }

    /**
     * The world side the entrance door of a placed structure faces (from its biggest piece with an exterior door, turned
     * with that piece), or null when no template shows one.
     */
    public static Direction entranceSide(List<? extends StructurePiece> pieces, StructureTemplateManager templates) {
        if (templates == null) return null;
        Direction best = null;
        long bestArea = -1;
        for (StructurePiece piece : pieces) {
            if (!(piece instanceof PoolElementStructurePiece pe)) continue;
            ResourceLocation id = templateId(pe);
            if (id == null) continue;
            Signal signal = CACHE.computeIfAbsent(id, key -> signal(key, templates));
            if (signal.front() == null) continue;
            long area = (long) piece.getBoundingBox().getXSpan() * piece.getBoundingBox().getZSpan();
            if (area > bestArea) { bestArea = area; best = pe.getRotation().rotate(signal.front()); }
        }
        return best;
    }

    public static Floor floor(StructurePiece piece, StructureTemplateManager templates) {
        return floor(List.of(piece), templates);
    }

    /** A template's entrance floor (template y of the solid block under the entrance), or null when nothing identifies it. */
    public static Floor templateFloor(ResourceLocation id, StructureTemplateManager templates) {
        Signal signal = CACHE.computeIfAbsent(id, key -> signal(key, templates));
        return signal == NONE ? null : new Floor(signal.offset(), signal.source() + " in " + id);
    }

    /**
     * The broad water/ice surface built into a structure, in world coordinates. Legendary Monuments' Sinnoh lakes
     * start at an absolute Y and carry their own lake surface several blocks above the template bottom; aligning the
     * bounding-box bottom therefore leaves the inner and outer lakes at different levels.
     */
    public static Floor waterSurface(List<? extends StructurePiece> pieces, StructureTemplateManager templates) {
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElse(null);
        Floor best = null;
        long bestScore = Long.MIN_VALUE;
        if (templates != null) for (StructurePiece piece : pieces) {
            if (!(piece instanceof PoolElementStructurePiece pe)) continue;
            ResourceLocation id = templateId(pe);
            if (id == null) continue;
            SurfaceSignal signal = WATER_CACHE.computeIfAbsent(id, key -> waterSignal(key, templates));
            if (signal == NO_SURFACE) continue;
            long area = (long) piece.getBoundingBox().getXSpan() * piece.getBoundingBox().getZSpan();
            long score = (long) signal.blocks() * 1_000_000L + area;
            if (score > bestScore) {
                bestScore = score;
                best = new Floor(pe.getPosition().getY() + signal.offset(), signal.source() + " in " + id);
            }
        }
        return best != null ? best : new Floor(all == null ? 0 : all.minY(), "box bottom (no water surface found)");
    }

    /**
     * The box of the pieces that carry a broad water/ice surface (a lake guardian's pond, without its entrance
     * building or other side pieces), or null when none does. Its middle is the middle of the structure's own lake.
     */
    public static BoundingBox waterBox(List<? extends StructurePiece> pieces, StructureTemplateManager templates) {
        if (templates == null) return null;
        List<BoundingBox> boxes = new ArrayList<>();
        for (StructurePiece piece : pieces) {
            if (!(piece instanceof PoolElementStructurePiece pe)) continue;
            ResourceLocation id = templateId(pe);
            if (id == null) continue;
            if (WATER_CACHE.computeIfAbsent(id, key -> waterSignal(key, templates)) != NO_SURFACE) boxes.add(piece.getBoundingBox());
        }
        return BoundingBox.encapsulatingBoxes(boxes).orElse(null);
    }

    /** Extracts the installed template id from a single pool element's stable readable form. */
    public static ResourceLocation templateId(PoolElementStructurePiece pe) {
        String n = PieceNames.of(pe.getElement());
        int a = n.lastIndexOf('['), b = n.indexOf(']', a);
        return a >= 0 && b > a ? ResourceLocation.tryParse(n.substring(a + 1, b)) : null;
    }

    private static Signal signal(ResourceLocation id, StructureTemplateManager templates) {
        StructureTemplate template = templates.get(id).orElse(null);
        if (template == null || template.getSize().getX() == 0) return NONE;
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.NONE);
        BoundingBox box = template.getBoundingBox(settings, BlockPos.ZERO);

        List<int[]> jigsaws = new ArrayList<>(); // {y, edge distance, outward 0/1, building entrance 0/1, facing}
        for (var info : template.filterBlocks(BlockPos.ZERO, settings, Blocks.JIGSAW)) {
            if (!info.state().hasProperty(JigsawBlock.ORIENTATION)) continue;
            Direction front = info.state().getValue(JigsawBlock.ORIENTATION).front();
            if (front.getAxis().isVertical()) continue;
            BlockPos p = info.pos();
            int edge = edgeDistance(box, p);
            boolean outward = switch (front) {
                case NORTH -> p.getZ() <= box.minZ() + 1;
                case SOUTH -> p.getZ() >= box.maxZ() - 1;
                case WEST -> p.getX() <= box.minX() + 1;
                case EAST -> p.getX() >= box.maxX() - 1;
                default -> false;
            };
            boolean entrance = info.nbt() != null && info.nbt().getString("name").endsWith("building_entrance");
            jigsaws.add(new int[]{p.getY(), edge, outward ? 1 : 0, entrance ? 1 : 0, front.ordinal()});
        }
        jigsaws.sort(Comparator.<int[]>comparingInt(a -> -a[3]).thenComparingInt(a -> -a[2]).thenComparingInt(a -> a[1]).thenComparingInt(a -> a[0]));
        Integer connectorY = jigsaws.isEmpty() ? null : jigsaws.get(0)[0];
        // The building's own connector to its street or path (a building_entrance jigsaw, else one on the box's edge facing
        // out: BCA's Mart joins its path with "bca:pokemart"): the pack's placement puts it on that ground, at feet level.
        if (!jigsaws.isEmpty() && (jigsaws.get(0)[3] == 1 || jigsaws.get(0)[2] == 1))
            return new Signal(connectorY - 1, "street-facing jigsaw", 3, Direction.values()[jigsaws.get(0)[4]]);

        List<int[]> doorFloors = new ArrayList<>(); // {floor y, edge distance, gap from connector, x, z}
        for (Block door : doorBlocks()) for (var info : template.filterBlocks(BlockPos.ZERO, settings, door)) {
            if (!info.state().hasProperty(DoorBlock.HALF) || info.state().getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
            int edge = edgeDistance(box, info.pos());
            if (edge > 4) continue; // an interior door cannot define the terrain reference
            int floor = info.pos().getY() - 1;
            doorFloors.add(new int[]{floor, edge, connectorY == null ? 0 : Math.abs(floor - connectorY), info.pos().getX(), info.pos().getZ()});
        }
        doorFloors.sort(Comparator.<int[]>comparingInt(a -> a[2]).thenComparingInt(a -> a[1]).thenComparingInt(a -> a[0]));
        if (!doorFloors.isEmpty()) {
            int[] d = doorFloors.get(0);
            return new Signal(d[0], "exterior entrance door", 2, nearestSide(box, d[3], d[4]));
        }
        // Doors and horizontal jigsaws occupy the first free block where a player's feet stand; the floor is below them.
        if (connectorY != null) return new Signal(connectorY - 1, "inner jigsaw", 1);
        return NONE;
    }

    private static final Map<String, Boolean> FROZEN_CACHE = new ConcurrentHashMap<>();

    /**
     * Whether a jigsaw structure's own lake surface is ice rather than water (Legendary Monuments' Lake Acuity), from
     * its start pool's templates: on their broad water/ice layer, ice outnumbers water. False when it can't be read.
     */
    public static boolean frozenSurface(String structureId, net.minecraft.core.RegistryAccess access, StructureTemplateManager templates) {
        return FROZEN_CACHE.computeIfAbsent(structureId, id -> {
            try {
                var reg = access.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                var st = reg.get(ResourceLocation.tryParse(id));
                if (!(st instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure js)) return false;
                var pool = ((dev.cobbleregions.mixin.JigsawStructureAccessor) (Object) js).cobbleregions$startPool().value();
                long ice = 0, water = 0;
                for (var el : pool.getShuffledTemplates(net.minecraft.util.RandomSource.create(0))) {
                    if (!(el instanceof net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement sp)) continue;
                    ResourceLocation tid = ((dev.cobbleregions.mixin.SinglePoolElementAccessor) (Object) sp).cobbleregions$template().left().orElse(null);
                    if (tid == null) continue;
                    StructureTemplate t = templates.get(tid).orElse(null);
                    SurfaceSignal sig = WATER_CACHE.computeIfAbsent(tid, key -> waterSignal(key, templates));
                    if (t == null || sig == NO_SURFACE) continue;
                    StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.NONE);
                    for (Block b : List.of(Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.FROSTED_ICE))
                        for (var info : t.filterBlocks(BlockPos.ZERO, settings, b)) if (info.pos().getY() == sig.offset()) ice++;
                    for (var info : t.filterBlocks(BlockPos.ZERO, settings, Blocks.WATER)) if (info.pos().getY() == sig.offset()) water++;
                }
                dev.cobbleregions.CobbleRegions.LOG.info("[Cobble Regions] {}: lake surface {} (ice {}, water {})", id, ice > water ? "frozen" : "open", ice, water);
                return ice > water;
            } catch (Exception e) {
                dev.cobbleregions.CobbleRegions.LOG.warn("[Cobble Regions] {}: couldn't read its lake surface ({})", id, e.toString());
                return false;
            }
        });
    }

    private static SurfaceSignal waterSignal(ResourceLocation id, StructureTemplateManager templates) {
        StructureTemplate template = templates.get(id).orElse(null);
        if (template == null || template.getSize().getX() == 0) return NO_SURFACE;
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.NONE);
        Map<Integer, Integer> layers = new java.util.HashMap<>();
        for (Block block : List.of(Blocks.WATER, Blocks.ICE, Blocks.FROSTED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE))
            for (var info : template.filterBlocks(BlockPos.ZERO, settings, block)) layers.merge(info.pos().getY(), 1, Integer::sum);
        if (layers.isEmpty()) return NO_SURFACE;
        var best = layers.entrySet().stream().max(Comparator.<Map.Entry<Integer, Integer>>comparingInt(Map.Entry::getValue)
                .thenComparingInt(Map.Entry::getKey)).orElseThrow();
        int footprint = template.getSize().getX() * template.getSize().getZ();
        // A decorative pond is not a structure's reference waterline. The lake pieces cover most of a template layer.
        if (best.getValue() < Math.max(16, footprint / 8)) return NO_SURFACE;
        return new SurfaceSignal(best.getKey(), best.getValue(), "broad water/ice surface");
    }

    private static Direction nearestSide(BoundingBox box, int x, int z) {
        int n = z - box.minZ(), so = box.maxZ() - z, w = x - box.minX(), e = box.maxX() - x;
        int m = Math.min(Math.min(n, so), Math.min(w, e));
        return m == n ? Direction.NORTH : m == so ? Direction.SOUTH : m == w ? Direction.WEST : Direction.EAST;
    }

    private static int edgeDistance(BoundingBox box, BlockPos p) {
        return Math.min(Math.min(p.getX() - box.minX(), box.maxX() - p.getX()),
                Math.min(p.getZ() - box.minZ(), box.maxZ() - p.getZ()));
    }

    private static List<Block> doorBlocks() {
        List<Block> out = doors;
        if (out != null) return out;
        synchronized (StructureReference.class) {
            if (doors != null) return doors;
            out = BuiltInRegistries.BLOCK.entrySet().stream()
                    .sorted(Comparator.comparing(e -> e.getKey().location().toString()))
                    .map(Map.Entry::getValue).filter(b -> b instanceof DoorBlock).toList();
            doors = out;
            return out;
        }
    }
}
