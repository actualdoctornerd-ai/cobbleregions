package dev.cobbleregions.mixin;

import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** A monument's rooms: kept inside its building piece, not in the start's piece list, so moving the start moves none of them. */
@Mixin(OceanMonumentPieces.MonumentBuilding.class)
public interface MonumentBuildingAccessor {
    @Accessor("childPieces")
    List<StructurePiece> cobbleregions$children();

}
