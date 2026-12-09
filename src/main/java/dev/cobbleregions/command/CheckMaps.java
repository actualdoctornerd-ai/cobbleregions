package dev.cobbleregions.command;

import dev.cobbleregions.world.Road;
import dev.cobbleregions.world.Town;
import dev.cobbleregions.CobbleRegions;
import dev.cobbleregions.config.ConfigLoader;
import dev.cobbleregions.world.CobbleRegionsState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import static dev.cobbleregions.command.StructureCheck.*;

/**
 * Part of {@link StructureCheck}: the top-down site maps. Minecraft map colours shaded by height, {@link #SCALE} pixels
 * per block, with structure outlines and labels drawn on top; a city's map is painted a strip of rows at a time.
 */
final class CheckMaps {

    private CheckMaps() {}

    static final int SCALE = 3;   // pixels per block

    static void render(ServerLevel level, BoundingBox area, List<Object[]> boxes, Path out) throws Exception {
        int w = area.getXSpan(), h = area.getZSpan();
        BufferedImage img = new BufferedImage(w * SCALE, h * SCALE, BufferedImage.TYPE_INT_RGB);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] prev = new int[w];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int x = area.minX() + i, z = area.minZ() + j;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                int col = st.getMapColor(level, m).col;
                if (col == 0) col = 0x7f7f7f;
                double shade = j == 0 ? 1 : y > prev[i] ? 1.12 : y < prev[i] ? 0.82 : 1.0;
                prev[i] = y;
                int rgb = (clamp(((col >> 16) & 255) * shade) << 16) | (clamp(((col >> 8) & 255) * shade) << 8) | clamp((col & 255) * shade);
                for (int a = 0; a < SCALE; a++) for (int b = 0; b < SCALE; b++) img.setRGB(i * SCALE + a, j * SCALE + b, rgb);
            }
        }
        Graphics2D g = img.createGraphics();
        g.setStroke(new BasicStroke(2));
        Color[] palette = {Color.RED, Color.WHITE, Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.ORANGE};
        int k = 0;
        for (Object[] o : boxes) {
            BoundingBox b = (BoundingBox) o[1];
            g.setColor(palette[k++ % palette.length]);
            g.drawRect((b.minX() - area.minX()) * SCALE, (b.minZ() - area.minZ()) * SCALE, b.getXSpan() * SCALE, b.getZSpan() * SCALE);
            g.drawString(o[0].toString(), (b.minX() - area.minX()) * SCALE + 4, (b.minZ() - area.minZ()) * SCALE + 14 + 14 * (k - 1));
        }
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    /** Paints map rows zFrom..zTo of the area (shaded against the row before, passed in as prev); returns the last row's heights. */
    static int[] paintRows(ServerLevel level, BoundingBox area, BufferedImage img, int zFrom, int zTo, int[] prev) {
        int w = area.getXSpan();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] row = prev == null ? new int[w] : prev.clone();
        boolean first = prev == null;
        for (int z = zFrom; z <= zTo; z++) {
            int jj = z - area.minZ();
            for (int i = 0; i < w; i++) {
                int x = area.minX() + i;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                int col = st.getMapColor(level, m).col;
                if (col == 0) col = 0x7f7f7f;
                double shade = first ? 1 : y > row[i] ? 1.12 : y < row[i] ? 0.82 : 1.0;
                row[i] = y;
                int rgb = (clamp(((col >> 16) & 255) * shade) << 16) | (clamp(((col >> 8) & 255) * shade) << 8) | clamp((col & 255) * shade);
                for (int a = 0; a < SCALE; a++) for (int b = 0; b < SCALE; b++) img.setRGB(i * SCALE + a, jj * SCALE + b, rgb);
            }
            first = false;
        }
        return row;
    }

    static void drawBoxes(BufferedImage img, BoundingBox area, List<Object[]> boxes) {
        Graphics2D g = img.createGraphics();
        g.setStroke(new BasicStroke(2));
        Color[] palette = {Color.RED, Color.WHITE, Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.ORANGE};
        int k = 0;
        for (Object[] o : boxes) {
            BoundingBox b = (BoundingBox) o[1];
            g.setColor(palette[k++ % palette.length]);
            g.drawRect((b.minX() - area.minX()) * SCALE, (b.minZ() - area.minZ()) * SCALE, b.getXSpan() * SCALE, b.getZSpan() * SCALE);
            g.drawString(o[0].toString(), (b.minX() - area.minX()) * SCALE + 4, (b.minZ() - area.minZ()) * SCALE + 14);
        }
        g.dispose();
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
