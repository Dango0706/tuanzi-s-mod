package me.tuanzi.client.canvas;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import me.tuanzi.block.ColorBlock;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 纯函数式 6 向 2D 贪婪合批（Greedy Meshing）算法，仅用于表面为纯色均匀白底贴图的 {@link ColorBlock} 满方体素。
 * <p>
 * 非 ColorBlock 方块保留原版 BakedQuad 独立面片以保证贴图 UV 1:1 映射不发生拉伸。
 */
public final class ColorBlockGreedyMesher {

    /**
     * 贪婪合并后生成的单个面片描述（模型本地体素网格坐标）。
     */
    public record GreedyQuad(
            Direction face,
            int sliceCoord,
            int minU,
            int minV,
            int sizeU,
            int sizeV,
            int colorRgb,
            boolean emissive
    ) {
    }

    /**
     * 单个参与合并/遮挡判定的抽象体素信息（用于将网格算法与客户端渲染环境解耦，便于单元测试）。
     */
    public record VoxelCell(
            int x,
            int y,
            int z,
            boolean colorBlock,
            boolean opaqueOccluding,
            int colorRgb,
            boolean emissive
    ) {
    }

    private ColorBlockGreedyMesher() {
    }

    /**
     * 从 {@link CanvasVoxelData} 的指定区域计算经过 6 向 2D 贪婪合批后的面片列表。
     * 遮挡检查始终参考 {@code voxelData} 中的全部实心不透明体素，确保跨子块或混合材质交界处仍能正确剔除内面。
     */
    public static List<GreedyQuad> buildFromCanvasVoxels(
            CanvasVoxelData voxelData,
            BlockState[] resolvedPalette,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ
    ) {
        if (voxelData == null || voxelData.getNonEmptyCount() == 0) {
            return List.of();
        }
        List<CanvasPaletteEntry> palette = voxelData.getPalette();
        int entryCount = palette.size();
        boolean[] isColorBlock = new boolean[entryCount];
        boolean[] isOpaque = new boolean[entryCount];
        int[] colors = new int[entryCount];
        boolean[] emissives = new boolean[entryCount];
        for (int i = 0; i < entryCount; i++) {
            CanvasPaletteEntry entry = palette.get(i);
            BlockState state = (resolvedPalette != null && i < resolvedPalette.length && resolvedPalette[i] != null)
                    ? resolvedPalette[i]
                    : entry.resolveBlockState();
            isColorBlock[i] = state != null && state.getBlock() instanceof ColorBlock;
            isOpaque[i] = isColorBlock[i] || (state != null && state.isSolidRender());
            int rawColor = entry.colorRgb();
            colors[i] = (rawColor == CanvasPaletteEntry.NO_COLOR ? 0xFFFFFF : rawColor) & 0xFFFFFF;
            emissives[i] = state != null && state.getLightEmission() > 0;
        }

        List<VoxelCell> allCells = new ArrayList<>(voxelData.getNonEmptyCount());
        for (Int2IntMap.Entry entry : voxelData.getVoxelMap().int2IntEntrySet()) {
            int coord = entry.getIntKey();
            int paletteIdx = entry.getIntValue();
            if (paletteIdx < 0 || paletteIdx >= entryCount) {
                continue;
            }
            int x = CanvasVoxelData.unpackX(coord);
            int y = CanvasVoxelData.unpackY(coord);
            int z = CanvasVoxelData.unpackZ(coord);
            boolean cb = isColorBlock[paletteIdx];
            boolean inRegion = x >= minX && x < maxX && y >= minY && y < maxY && z >= minZ && z < maxZ;
            allCells.add(new VoxelCell(
                    x, y, z,
                    cb && inRegion,
                    isOpaque[paletteIdx],
                    colors[paletteIdx],
                    emissives[paletteIdx]
            ));
        }
        return merge(allCells);
    }

    /**
     * 对一组抽象体素执行邻接面剔除与 6 向 2D 贪婪矩形合并。
     * <p>
     * 仅 {@code cell.colorBlock()} 为 true 的体素会输出面片；所有 {@code cell.opaqueOccluding()}
     * 为 true 的体素都会遮挡相邻 {@code colorBlock} 面片。
     */
    public static List<GreedyQuad> merge(List<VoxelCell> cells) {
        if (cells == null || cells.isEmpty()) {
            return List.of();
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        Long2ObjectMap<VoxelCell> cellMap = new Long2ObjectOpenHashMap<>(cells.size());
        int mergeableCount = 0;
        for (VoxelCell cell : cells) {
            long key = packPos(cell.x(), cell.y(), cell.z());
            cellMap.put(key, cell);
            if (cell.colorBlock()) {
                mergeableCount++;
                if (cell.x() < minX) minX = cell.x();
                if (cell.y() < minY) minY = cell.y();
                if (cell.z() < minZ) minZ = cell.z();
                if (cell.x() > maxX) maxX = cell.x();
                if (cell.y() > maxY) maxY = cell.y();
                if (cell.z() > maxZ) maxZ = cell.z();
            }
        }
        if (mergeableCount == 0) {
            return List.of();
        }

        List<GreedyQuad> result = new ArrayList<>();
        for (Direction face : Direction.values()) {
            mergeDirection(face, cellMap, minX, minY, minZ, maxX, maxY, maxZ, result);
        }
        return result;
    }

    private static void mergeDirection(
            Direction face,
            Long2ObjectMap<VoxelCell> cellMap,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ,
            List<GreedyQuad> out
    ) {
        int sliceMin, sliceMax, uMin, uMax, vMin, vMax;
        switch (face) {
            case UP, DOWN -> {
                sliceMin = minY; sliceMax = maxY;
                uMin = minX; uMax = maxX;
                vMin = minZ; vMax = maxZ;
            }
            case NORTH, SOUTH -> {
                sliceMin = minZ; sliceMax = maxZ;
                uMin = minX; uMax = maxX;
                vMin = minY; vMax = maxY;
            }
            case WEST, EAST -> {
                sliceMin = minX; sliceMax = maxX;
                uMin = minZ; uMax = maxZ;
                vMin = minY; vMax = maxY;
            }
            default -> {
                return;
            }
        }

        int uLen = uMax - uMin + 1;
        int vLen = vMax - vMin + 1;
        int nx = face.getStepX();
        int ny = face.getStepY();
        int nz = face.getStepZ();

        int[] maskRgb = new int[uLen * vLen];
        boolean[] maskPresent = new boolean[uLen * vLen];
        boolean[] maskEmissive = new boolean[uLen * vLen];

        for (int slice = sliceMin; slice <= sliceMax; slice++) {
            Arrays.fill(maskPresent, false);
            boolean anyPresent = false;

            for (int v = 0; v < vLen; v++) {
                int vCoord = vMin + v;
                for (int u = 0; u < uLen; u++) {
                    int uCoord = uMin + u;
                    int x, y, z;
                    switch (face) {
                        case UP, DOWN -> { x = uCoord; y = slice; z = vCoord; }
                        case NORTH, SOUTH -> { x = uCoord; y = vCoord; z = slice; }
                        case WEST, EAST -> { x = slice; y = vCoord; z = uCoord; }
                        default -> { continue; }
                    }
                    VoxelCell cell = cellMap.get(packPos(x, y, z));
                    if (cell == null || !cell.colorBlock()) {
                        continue;
                    }
                    VoxelCell neighbor = cellMap.get(packPos(x + nx, y + ny, z + nz));
                    if (neighbor != null && neighbor.opaqueOccluding()) {
                        continue;
                    }
                    int idx = v * uLen + u;
                    maskPresent[idx] = true;
                    maskRgb[idx] = cell.colorRgb() & 0xFFFFFF;
                    maskEmissive[idx] = cell.emissive();
                    anyPresent = true;
                }
            }

            if (!anyPresent) {
                continue;
            }

            for (int v = 0; v < vLen; v++) {
                for (int u = 0; u < uLen; ) {
                    int idx = v * uLen + u;
                    if (!maskPresent[idx]) {
                        u++;
                        continue;
                    }
                    int rgb = maskRgb[idx];
                    boolean emissive = maskEmissive[idx];

                    int w = 1;
                    while (u + w < uLen) {
                        int nIdx = v * uLen + (u + w);
                        if (!maskPresent[nIdx] || maskRgb[nIdx] != rgb || maskEmissive[nIdx] != emissive) {
                            break;
                        }
                        w++;
                    }

                    int h = 1;
                    outer:
                    while (v + h < vLen) {
                        int rowOffset = (v + h) * uLen + u;
                        for (int du = 0; du < w; du++) {
                            int nIdx = rowOffset + du;
                            if (!maskPresent[nIdx] || maskRgb[nIdx] != rgb || maskEmissive[nIdx] != emissive) {
                                break outer;
                            }
                        }
                        h++;
                    }

                    for (int dv = 0; dv < h; dv++) {
                        int rowOffset = (v + dv) * uLen + u;
                        for (int du = 0; du < w; du++) {
                            maskPresent[rowOffset + du] = false;
                        }
                    }

                    out.add(new GreedyQuad(face, slice, uMin + u, vMin + v, w, h, rgb, emissive));
                    u += w;
                }
            }
        }
    }

    public static long packPos(int x, int y, int z) {
        return (((long) x & 0x1FFFFFL) << 42) | (((long) y & 0xFFFFFL) << 22) | ((long) z & 0x3FFFFFL);
    }
}
