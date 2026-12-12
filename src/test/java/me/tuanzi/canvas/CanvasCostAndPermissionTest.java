package me.tuanzi.canvas;

import me.tuanzi.config.ModConfig;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasPrintCalculator;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CanvasCostAndPermissionTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("画布尺寸升级规则：2D 最高 256，3D 最高 128")
    void testSizeAndUpgradeRules() {
        assertTrue(CanvasType.canUpgrade(16, CanvasType.FLAT_2D));
        assertEquals(32, CanvasType.nextSize(16, CanvasType.FLAT_2D));
        assertEquals(256, CanvasType.nextSize(128, CanvasType.FLAT_2D));
        assertFalse(CanvasType.canUpgrade(256, CanvasType.FLAT_2D));

        assertTrue(CanvasType.canUpgrade(64, CanvasType.VOXEL_3D));
        assertEquals(128, CanvasType.nextSize(64, CanvasType.VOXEL_3D));
        assertFalse(CanvasType.canUpgrade(128, CanvasType.VOXEL_3D));
        assertFalse(CanvasType.isValidSize(256, CanvasType.VOXEL_3D));
    }

    @Test
    @DisplayName("打印消耗应按非空体素每 256 个消耗 1 个原料并随缩放倍率线性放大")
    void testPrintCostFormula(@TempDir Path tempDir) {
        ModConfig.load(tempDir.resolve("config.json"));

        CanvasVoxelData data = CanvasVoxelData.createEmpty(64, CanvasType.VOXEL_3D);
        // 放置 257 个普通体素 -> ceil(257 / 256) = 2 个原料（1x 倍率）
        CanvasPaletteEntry stone = new CanvasPaletteEntry("minecraft:stone", -1, -1);
        int placed = 0;
        for (int y = 0; y < 8 && placed < 257; y++) {
            for (int z = 0; z < 8 && placed < 257; z++) {
                for (int x = 0; x < 8 && placed < 257; x++) {
                    data.setVoxel(x, y, z, stone);
                    placed++;
                }
            }
        }

        var report1x = CanvasPrintCalculator.calculate(data, 1);
        assertEquals(257, report1x.nonEmptyVoxels());
        assertEquals(2, report1x.materialCost());
        assertFalse(report1x.exceedsLimit());

        var report4x = CanvasPrintCalculator.calculate(data, 4);
        assertEquals(4, report4x.scaleMultiplier());
        assertEquals(8, report4x.materialCost());

        List<Integer> scales3d = CanvasPrintCalculator.getAllowedScales(64, CanvasType.VOXEL_3D);
        assertEquals(List.of(1, 2, 4), scales3d);
        List<Integer> scales2d = CanvasPrintCalculator.getAllowedScales(256, CanvasType.FLAT_2D);
        assertEquals(List.of(1, 2, 4, 8, 16), scales2d);
    }

    @Test
    @DisplayName("ModConfig 应支持画布系统热更新字段加载与安全范围钳制")
    void testCanvasModConfigFields(@TempDir Path tempDir) {
        Path cfg = tempDir.resolve("config.json");
        ModConfig.load(cfg);
        assertFalse(ModConfig.isCanvasCreativeMode());
        assertTrue(ModConfig.isAllowPublicCanvas());
        assertTrue(ModConfig.isAllowCanvasCopying());
        assertEquals(256, ModConfig.getVoxelsPerPrintMaterial());

        ModConfig.setCanvasCreativeMode(true, cfg);
        ModConfig.load(cfg);
        assertTrue(ModConfig.isCanvasCreativeMode());
    }
}
