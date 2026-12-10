package dev.cobbleregions.gen;

import dev.cobbleregions.world.StructureReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;

/**
 * The one Pokemon Center placer, for a town without a Center of its own and for a route's Center. It reuses the
 * installed Center templates (Cobblemon's village Center for the biome, else Cobblemon's plains one, else COBBLEVERSE's)
 * and builds a one-piece start of the {@code cobbleregions:pokecenter} structure: it is then placed like any other
 * structure, with its entrance floor at street or pad level (StructureReference) and vanilla's beard round it.
 */
public final class Centers {
    private Centers() {}

    /** The fallback-list entry that asks for a Center (a town without one, a route's pad). */
    public static final String CENTER = "cobbleregions:center";
    /** The structure a Center start belongs to (no terrain adaptation of its own: CobbleRegions gives it a beard). */
    public static final ResourceLocation STRUCTURE = ResourceLocation.fromNamespaceAndPath("cobbleregions", "pokecenter");

    /** Cobblemon village Center per biome kind: biome tags first, then words in the biome id (biomes without tags). */
    private record Kind(String template, List<String> tags, String... words) {}
    private static final Kind[] KINDS = {
            new Kind("villages/badlands/pokecenter", List.of("minecraft:is_badlands"), "badlands", "mesa", "bryce"),
            new Kind("villages/bamboo/pokecenter", List.of(), "bamboo"),
            new Kind("villages/cherry/pokecenter", List.of(), "cherry", "sakura", "blossom"),
            new Kind("villages/dark_forest/pokecenter", List.of(), "dark_forest", "dark"),
            new Kind("villages/mushroom/pokecenter", List.of("c:is_mushroom"), "mushroom"),
            new Kind("villages/swamp/pokecenter", List.of("c:is_swamp"), "swamp", "mangrove", "marsh", "bog"),
            new Kind("villages/jungle/pokecenter", List.of("minecraft:is_jungle"), "jungle", "rainforest", "tropic"),
            new Kind("village_desert/village_desert_pokecenter", List.of("c:is_desert"), "desert", "dune", "sand", "oasis"),
            new Kind("village_savanna/village_savanna_pokecenter", List.of("minecraft:is_savanna"), "savanna", "shrub", "steppe"),
            new Kind("village_snowy/village_snowy_pokecenter", List.of("c:is_snowy"), "snow", "frozen", "ice", "glacial", "tundra", "wintry"),
            new Kind("villages/giant_taiga/pokecenter", List.of(), "old_growth", "giant", "redwood"),
            new Kind("village_taiga/village_taiga_pokecenter", List.of("minecraft:is_taiga"), "taiga", "spruce", "pine", "boreal"),
            new Kind("villages/mountains/pokecenter", List.of("minecraft:is_mountain"), "peak", "mountain", "slope", "alpine", "highland", "stony", "crag", "cliff"),
            new Kind("villages/birch/pokecenter", List.of("c:is_birch_forest"), "birch"),
            new Kind("villages/oak/pokecenter", List.of("minecraft:is_forest"), "forest", "wood", "grove", "orchard"),
    };
    private static final ResourceLocation PLAINS = ResourceLocation.fromNamespaceAndPath("cobblemon", "village_plains/village_plains_pokecenter");
    private static final ResourceLocation BCA = ResourceLocation.fromNamespaceAndPath("bca", "default/one_off/pokecenter");

    /** The installed Center template for a biome, or null when none is installed. */
    public static ResourceLocation template(Holder<Biome> biome, boolean red, StructureTemplateManager templates) {
        List<ResourceLocation> order = new ArrayList<>();
        if (red) order.add(BCA);
        String b = biome == null ? "" : biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        for (Kind k : KINDS) if (matches(biome, b, k)) { order.add(ResourceLocation.fromNamespaceAndPath("cobblemon", k.template())); break; }
        order.add(PLAINS);
        order.add(BCA);
        for (ResourceLocation id : order) {
            var t = templates.get(id);
            if (t.isPresent() && t.get().getSize().getX() > 0) return id;
        }
        return null;
    }

    private static boolean matches(Holder<Biome> biome, String path, Kind k) {
        if (biome != null) for (String tag : k.tags())
            if (biome.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(tag)))) return true;
        for (String w : k.words()) if (path.contains(w)) return true;
        return false;
    }

    /**
     * A one-piece Center start, its entrance facing `facing` (null: as the template stands), its box centred on x, z and
     * its entrance floor (the solid block under the door) at floorY. Null when no Center template is installed.
     */
    public static StructureStart start(Structure structure, ChunkPos chunk, Holder<Biome> biome, boolean red, Direction facing,
                                       int x, int z, int floorY, StructureTemplateManager templates) {
        ResourceLocation id = template(biome, red, templates);
        if (id == null) return null;
        SinglePoolElement el = StructurePoolElement.single(id.toString(), LiquidSettings.IGNORE_WATERLOGGING).apply(StructureTemplatePool.Projection.RIGID);
        Rotation rot = Rotation.NONE;
        Direction side = StructureReference.entranceSide(List.of(piece(el, Rotation.NONE, BlockPos.ZERO, templates)), templates);
        if (facing != null && side != null) for (Rotation r : Rotation.values()) if (r.rotate(side) == facing) { rot = r; break; }
        PoolElementStructurePiece p = piece(el, rot, BlockPos.ZERO, templates);
        StructureReference.Floor floor = StructureReference.floor(p, templates);
        BoundingBox b = p.getBoundingBox();
        p.move(x - (b.minX() + b.maxX()) / 2, floorY - floor.y(), z - (b.minZ() + b.maxZ()) / 2);
        return new StructureStart(structure, chunk, 0, new PiecesContainer(List.of(p)));
    }

    private static PoolElementStructurePiece piece(SinglePoolElement el, Rotation rot, BlockPos at, StructureTemplateManager templates) {
        return new PoolElementStructurePiece(templates, el, at, 0, rot, el.getBoundingBox(templates, at, rot), LiquidSettings.IGNORE_WATERLOGGING);
    }
}
