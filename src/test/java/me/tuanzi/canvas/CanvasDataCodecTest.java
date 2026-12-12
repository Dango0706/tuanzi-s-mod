package me.tuanzi.canvas;

import me.tuanzi.world.canvas.CanvasDataCodec;
import me.tuanzi.world.canvas.CanvasFileStorage;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CanvasDataCodecTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void cleanupOverride() {
        CanvasFileStorage.setOverrideBaseDirForTest(null);
    }

    @Test
    @DisplayName("画布体素编解码应完整保留方块状态、ColorBlock 染色与坐标")
    void testEncodeDecodeRoundTripWithColors() throws Exception {
        CanvasVoxelData data = new CanvasVoxelData(32, 32, 32, CanvasType.VOXEL_3D);
        data.setVoxel(0, 0, 0, new CanvasPaletteEntry("minecraft:stone", -1, -1));
        data.setVoxel(15, 10, 20, new CanvasPaletteEntry("tuanzis_mod:color_block", 0xFF3366, -1));
        data.setVoxel(31, 31, 31, new CanvasPaletteEntry("tuanzis_mod:color_slab[type=double]", 0x112233, 0x445566));

        byte[] encoded = CanvasDataCodec.encode(data);
        CanvasDataCodec.DecodeResult res = CanvasDataCodec.decode(encoded);
        assertTrue(res.isOk());
        assertNotNull(res.data());
        assertEquals(3, res.data().getNonEmptyCount());

        CanvasPaletteEntry e1 = res.data().getEntry(15, 10, 20);
        assertNotNull(e1);
        assertEquals("tuanzis_mod:color_block", e1.blockStateStr());
        assertEquals(0xFF3366, e1.colorRgb());

        CanvasPaletteEntry e2 = res.data().getEntry(31, 31, 31);
        assertNotNull(e2);
        assertEquals(0x112233, e2.colorRgb());
        assertEquals(0x445566, e2.altColorRgb());
        assertEquals(data.computeSha256Hex(), res.data().computeSha256Hex());
    }

    @Test
    @DisplayName("画布升级居中扩容应精确保留旧体素坐标相对偏移")
    void testCenterExpandOnUpgrade() {
        CanvasVoxelData small2d = CanvasVoxelData.createEmpty(16, CanvasType.FLAT_2D);
        small2d.setVoxel(0, 0, 0, new CanvasPaletteEntry("minecraft:oak_planks", -1, -1));
        small2d.setVoxel(8, 0, 8, new CanvasPaletteEntry("minecraft:glass", -1, -1));

        CanvasVoxelData upgraded = small2d.centerExpand(32);
        assertEquals(32, upgraded.getSizeX());
        assertEquals(1, upgraded.getSizeY());
        assertEquals(2, upgraded.getNonEmptyCount());
        assertNotNull(upgraded.getEntry(8, 0, 8));
        assertNotNull(upgraded.getEntry(16, 0, 16));
    }

    @Test
    @DisplayName("损坏数据与不兼容版本应安全返回 corrupted=true 而不抛出异常")
    void testCorruptedAndVersionProtection() {
        CanvasDataCodec.DecodeResult garbage = CanvasDataCodec.decode(new byte[]{1, 2, 3, 4, 5});
        assertFalse(garbage.isOk());
        assertTrue(garbage.corrupted());
        assertNull(garbage.data());

        CanvasDataCodec.DecodeResult empty = CanvasDataCodec.decode(new byte[0]);
        assertTrue(empty.corrupted());
    }

    @Test
    @DisplayName("文件存储草稿写入与清除标记不应删除任何磁盘文件")
    void testStorageDraftLifecycleWithoutDeletion(@TempDir Path tempDir) throws Exception {
        CanvasFileStorage.setOverrideBaseDirForTest(tempDir);
        UUID id = UUID.randomUUID();
        CanvasVoxelData data = CanvasVoxelData.createEmpty(16, CanvasType.FLAT_2D);
        data.setVoxel(2, 0, 3, new CanvasPaletteEntry("minecraft:stone", -1, -1));

        CanvasFileStorage.writeDraft(id, data);
        assertTrue(CanvasFileStorage.hasActiveDraft(id));

        CanvasFileStorage.writeSaved(id, data);
        CanvasFileStorage.clearDraftMarker(id);
        assertFalse(CanvasFileStorage.hasActiveDraft(id));
        assertTrue(Files.exists(CanvasFileStorage.getDraftFile(id)));
        assertTrue(Files.exists(CanvasFileStorage.getSavedFile(id)));
    }
}
