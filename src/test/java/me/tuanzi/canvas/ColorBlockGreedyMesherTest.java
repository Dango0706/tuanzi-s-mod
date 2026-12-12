package me.tuanzi.canvas;

import me.tuanzi.client.canvas.ColorBlockGreedyMesher;
import me.tuanzi.client.canvas.ColorBlockGreedyMesher.GreedyQuad;
import me.tuanzi.client.canvas.ColorBlockGreedyMesher.VoxelCell;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ColorBlockGreedyMesherTest {

    @Test
    @DisplayName("空输入返回空面片列表")
    void emptyInputReturnsEmpty() {
        assertTrue(ColorBlockGreedyMesher.merge(List.of()).isEmpty());
        assertTrue(ColorBlockGreedyMesher.merge(null).isEmpty());
    }

    @Test
    @DisplayName("同色 4x1x4 满 ColorBlock 平铺合并为每向 1 个大面片（共 6 个面片）")
    void uniformColorSlabMergesIntoSixQuads() {
        List<VoxelCell> cells = new ArrayList<>();
        for (int z = 0; z < 4; z++) {
            for (int x = 0; x < 4; x++) {
                cells.add(new VoxelCell(x, 0, z, true, true, 0x336699, false));
            }
        }
        List<GreedyQuad> quads = ColorBlockGreedyMesher.merge(cells);
        assertEquals(6, quads.size());

        GreedyQuad up = quads.stream().filter(q -> q.face() == Direction.UP).findFirst().orElseThrow();
        assertEquals(0, up.minU());
        assertEquals(0, up.minV());
        assertEquals(4, up.sizeU());
        assertEquals(4, up.sizeV());
        assertEquals(0x336699, up.colorRgb());
        assertFalse(up.emissive());
    }

    @Test
    @DisplayName("异色与自发光差异阻止越界合批")
    void differentColorOrEmissiveSplitsQuads() {
        List<VoxelCell> cells = List.of(
                new VoxelCell(0, 0, 0, true, true, 0xFF0000, false),
                new VoxelCell(1, 0, 0, true, true, 0x00FF00, false),
                new VoxelCell(2, 0, 0, true, true, 0x00FF00, true)
        );
        List<GreedyQuad> quads = ColorBlockGreedyMesher.merge(cells);
        long upCount = quads.stream().filter(q -> q.face() == Direction.UP).count();
        assertEquals(3, upCount, "红/绿/自发光绿三块顶面应各自独立，不得错误合并");
    }

    @Test
    @DisplayName("非 ColorBlock 实心邻接方块正确剔除内面且自身不输出贪婪面片；非实心邻块不错误剔除")
    void solidNeighborCullsWithoutEmittingAndNonSolidDoesNotCull() {
        List<VoxelCell> cells = List.of(
                new VoxelCell(0, 0, 0, true, true, 0xABCDEF, false),
                // +X 侧贴一个实心石块（不输出 greedy 面，但遮挡 EAST 面）
                new VoxelCell(1, 0, 0, false, true, 0, false),
                // -X 侧贴一个半透明玻璃（不遮挡 WEST 面）
                new VoxelCell(-1, 0, 0, false, false, 0, false)
        );
        List<GreedyQuad> quads = ColorBlockGreedyMesher.merge(cells);
        assertEquals(5, quads.size(), "仅 EAST 面应被实心邻块剔除，其余 5 个面全部保留");
        assertTrue(quads.stream().noneMatch(q -> q.face() == Direction.EAST));
        assertTrue(quads.stream().anyMatch(q -> q.face() == Direction.WEST));
    }
}
