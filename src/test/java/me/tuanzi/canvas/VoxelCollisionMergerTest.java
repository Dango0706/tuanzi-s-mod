package me.tuanzi.canvas;

import me.tuanzi.block.PrintedModelMountMode;
import me.tuanzi.block.entity.PrintedModelBlockEntity;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import me.tuanzi.world.canvas.VoxelCollisionMerger;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VoxelCollisionMergerTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("连续实心体素块应贪婪合并为单一 AABB，而不是每个体素一个碰撞箱")
    void testGreedyMergeSolidRegion() {
        CanvasVoxelData data = CanvasVoxelData.createEmpty(16, CanvasType.VOXEL_3D);
        CanvasPaletteEntry stone = new CanvasPaletteEntry("minecraft:stone", -1, -1);
        for (int y = 0; y < 8; y++) {
            for (int z = 0; z < 8; z++) {
                for (int x = 0; x < 8; x++) {
                    data.setVoxel(x, y, z, stone);
                }
            }
        }
        List<VoxelCollisionMerger.Box16> boxes = VoxelCollisionMerger.computeCellBoxes(data, 1, 1, 1, 0, 0, 0);
        assertEquals(1, boxes.size());
        assertEquals(new VoxelCollisionMerger.Box16(0, 0, 0, 8, 8, 8), boxes.getFirst());
    }

    @Test
    @DisplayName("棋盘格极端稀疏体素应触发降采样以严格受限于单格碰撞盒上限")
    void testCheckerboardCapEnforcement() {
        CanvasVoxelData data = CanvasVoxelData.createEmpty(16, CanvasType.VOXEL_3D);
        CanvasPaletteEntry stone = new CanvasPaletteEntry("minecraft:stone", -1, -1);
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (((x + y + z) & 1) == 0) {
                        data.setVoxel(x, y, z, stone);
                    }
                }
            }
        }
        List<VoxelCollisionMerger.Box16> boxes = VoxelCollisionMerger.computeCellBoxes(data, 1, 1, 1, 0, 0, 0);
        assertFalse(boxes.isEmpty());
        assertTrue(boxes.size() <= VoxelCollisionMerger.MAX_BOXES_PER_CELL);
    }

    @Test
    @DisplayName("贴墙与天花板旋转变换应保持合法 [0..16] 区间")
    void testWallAndCeilingBoxTransform() {
        VoxelCollisionMerger.Box16 flat = new VoxelCollisionMerger.Box16(2, 0, 3, 6, 1, 7);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int roll = 0; roll < 4; roll++) {
                var wallBox = PrintedModelBlockEntity.transformBox16(flat, true, dir, PrintedModelMountMode.WALL, roll);
                assertTrue(wallBox.minX() >= 0 && wallBox.maxX() <= 16 && wallBox.minX() < wallBox.maxX());
                assertTrue(wallBox.minY() >= 0 && wallBox.maxY() <= 16 && wallBox.minY() < wallBox.maxY());
                assertTrue(wallBox.minZ() >= 0 && wallBox.maxZ() <= 16 && wallBox.minZ() < wallBox.maxZ());
            }
        }
        var ceilBox = PrintedModelBlockEntity.transformBox16(flat, true, Direction.NORTH, PrintedModelMountMode.CEILING);
        assertEquals(15, ceilBox.minY());
        assertEquals(16, ceilBox.maxY());
    }

    @Test
    @DisplayName("2D 贴墙原点应从左下 (0,0) 至右上 (15,15) 映射并支持 4 档 roll 旋转")
    void testWallBottomLeftToTopRightAndRoll() {
        // canvas (0, 0) 体素处于规范 [0..1, 0..1, 0..1]
        VoxelCollisionMerger.Box16 originBox = new VoxelCollisionMerger.Box16(0, 0, 0, 1, 1, 1);
        var south0 = PrintedModelBlockEntity.transformBox16(originBox, true, Direction.SOUTH, PrintedModelMountMode.WALL, 0);
        assertEquals(new VoxelCollisionMerger.Box16(0, 0, 0, 1, 1, 1), south0);

        // canvas 右上角 (15, 15) 处于规范 [15..16, 0..1, 15..16]
        VoxelCollisionMerger.Box16 topRightBox = new VoxelCollisionMerger.Box16(15, 0, 15, 16, 1, 16);
        var southTopRight = PrintedModelBlockEntity.transformBox16(topRightBox, true, Direction.SOUTH, PrintedModelMountMode.WALL, 0);
        assertEquals(new VoxelCollisionMerger.Box16(15, 15, 0, 16, 16, 1), southTopRight);

        // 顺时针旋转 90° (roll=1)：左下角(u=0..1, v=0..1) 应移至左上角(u=0..1, v=15..16)
        var south1 = PrintedModelBlockEntity.transformBox16(originBox, true, Direction.SOUTH, PrintedModelMountMode.WALL, 1);
        assertEquals(new VoxelCollisionMerger.Box16(0, 15, 0, 1, 16, 1), south1);
        // roll=2 移至右上角(u=15..16, v=15..16)
        var south2 = PrintedModelBlockEntity.transformBox16(originBox, true, Direction.SOUTH, PrintedModelMountMode.WALL, 2);
        assertEquals(new VoxelCollisionMerger.Box16(15, 15, 0, 16, 16, 1), south2);
        // roll=3 移至右下角(u=15..16, v=0..1)
        var south3 = PrintedModelBlockEntity.transformBox16(originBox, true, Direction.SOUTH, PrintedModelMountMode.WALL, 3);
        assertEquals(new VoxelCollisionMerger.Box16(15, 0, 0, 16, 1, 1), south3);
    }

    @Test
    @DisplayName("多格单元坐标映射应与四向及面内旋转一一对应")
    void testMultiCellMappingBijection() {
        int scale = 2;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int roll = 0; roll < 4; roll++) {
                boolean[][] seen = new boolean[scale][scale];
                for (int wy = 0; wy < scale; wy++) {
                    for (int wx = 0; wx < scale; wx++) {
                        int wz = 0;
                        int cx = (dir == Direction.EAST || dir == Direction.WEST) ? 0 : wx;
                        int cz = (dir == Direction.EAST || dir == Direction.WEST) ? wx : wz;
                        int[] c = PrintedModelBlockEntity.mapWorldCellToCanonical(cx, wy, cz, scale, true, dir, PrintedModelMountMode.WALL, roll);
                        assertEquals(0, c[1]);
                        assertFalse(seen[c[0]][c[2]], "重复映射到同一规范单元 dir=" + dir + " roll=" + roll);
                        seen[c[0]][c[2]] = true;
                    }
                }
            }
        }
    }
}
