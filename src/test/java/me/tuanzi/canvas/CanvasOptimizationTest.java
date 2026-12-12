package me.tuanzi.canvas;

import me.tuanzi.init.ModDimensions;
import me.tuanzi.world.canvas.CanvasFileStorage;
import me.tuanzi.world.canvas.CanvasMetadata;
import me.tuanzi.world.canvas.CanvasPermission;
import me.tuanzi.world.canvas.CanvasShredderHelper;
import me.tuanzi.world.canvas.CanvasSpaceManager;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CanvasOptimizationTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("碎纸机返还材料计算应精确对应各尺寸画布累计合成与扩容消耗")
    void testCalculateRefundMaterialsAllSizes() {
        int[] sizes = {16, 32, 64, 128, 256};
        int[] expectedPapers = {1, 9, 17, 25, 33};
        for (int i = 0; i < sizes.length; i++) {
            CanvasMetadata meta = new CanvasMetadata(
                    UUID.randomUUID(), 1, sizes[i], CanvasType.FLAT_2D, UUID.randomUUID(), "Owner",
                    CanvasPermission.PRIVATE, 0, 0L, "", false, 1, null, 0
            );
            List<ItemStack> refunds = CanvasShredderHelper.calculateRefundMaterials(meta);
            assertEquals(3, refunds.size());
            assertTrue(refunds.get(0).is(Items.PAPER));
            assertEquals(expectedPapers[i], refunds.get(0).getCount());
            assertTrue(refunds.get(1).is(Items.DYE.white()));
            assertEquals(1, refunds.get(1).getCount());
            assertTrue(refunds.get(2).is(Items.STRING));
            assertEquals(1, refunds.get(2).getCount());
        }
    }

    @Test
    @DisplayName("碎纸机权限校验：严格仅画布本人可损毁，无主空白画布放行")
    void testCanPlayerShredStrictOwnership() {
        UUID owner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();

        CanvasMetadata unowned = CanvasMetadata.createDefaultBlank();
        assertTrue(CanvasShredderHelper.canPlayerShred(unowned, owner));
        assertTrue(CanvasShredderHelper.canPlayerShred(unowned, stranger));

        CanvasMetadata owned = unowned.withTypeAndOwner(CanvasType.FLAT_2D, owner, "Owner");
        assertTrue(CanvasShredderHelper.canPlayerShred(owned, owner));
        assertFalse(CanvasShredderHelper.canPlayerShred(owned, stranger));
        assertFalse(CanvasShredderHelper.canPlayerShred(owned, null));
    }

    @Test
    @DisplayName("独立画布动态维度 Key 应互异且能被 isCanvasSpaceDimension 精确识别")
    void testCanvasInstanceDimensionKeyAndMatching() {
        UUID uuidA = UUID.fromString("11111111-2222-3333-4444-555555555555");
        UUID uuidB = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

        ResourceKey<Level> dimA = ModDimensions.createCanvasInstanceDimension(uuidA);
        ResourceKey<Level> dimB = ModDimensions.createCanvasInstanceDimension(uuidB);

        assertNotEquals(dimA, dimB);
        assertEquals("tuanzis_mod:canvas_space_11111111222233334444555555555555", dimA.identifier().toString());
        assertTrue(ModDimensions.isCanvasSpaceDimension(dimA));
        assertTrue(ModDimensions.isCanvasSpaceDimension(dimB));
        assertTrue(ModDimensions.isCanvasSpaceDimension(ModDimensions.CANVAS_SPACE_LEVEL));
        assertFalse(ModDimensions.isCanvasSpaceDimension(Level.OVERWORLD));
        assertFalse(ModDimensions.isCanvasSpaceDimension(ModDimensions.SCAVENGER_CORRIDOR_LEVEL));
        assertFalse(ModDimensions.isCanvasSpaceDimension(null));
    }

    @Test
    @DisplayName("archiveToBak 应将 .painted 与 .tmp.painted 改名为 .bak 而非删除文件")
    void testArchiveToBakRenamesWithoutDeleting(@TempDir Path tempDir) throws Exception {
        CanvasFileStorage.setOverrideBaseDirForTest(tempDir);
        try {
            UUID uuid = UUID.randomUUID();
            CanvasVoxelData data = CanvasVoxelData.createEmpty(16, CanvasType.FLAT_2D);
            CanvasFileStorage.writeSaved(uuid, data);
            CanvasFileStorage.writeDraft(uuid, data);

            Path saved = CanvasFileStorage.getSavedFile(uuid);
            Path draft = CanvasFileStorage.getDraftFile(uuid);
            assertTrue(Files.isRegularFile(saved));
            assertTrue(Files.isRegularFile(draft));

            CanvasFileStorage.archiveToBak(uuid);

            assertFalse(Files.exists(saved));
            assertFalse(Files.exists(draft));
            assertTrue(Files.isRegularFile(tempDir.resolve(uuid + ".painted.bak")));
            assertTrue(Files.isRegularFile(tempDir.resolve(uuid + ".tmp.painted.bak")));
        } finally {
            CanvasFileStorage.setOverrideBaseDirForTest(null);
        }
    }

    @Test
    @DisplayName("画布施工工具外围 8 格缓冲边界判定应准确（含 Y=-1，外围第 9 格与 Y=-2 越界）")
    void testUtilityBufferBoundsBoundaries() {
        BlockPos origin = CanvasSpaceManager.STANDARD_ORIGIN;
        int sizeX = 16;
        int sizeY = 16;
        int sizeZ = 16;

        // 编辑区与 8 格缓冲临界点应返回 true
        assertTrue(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(0, 0, 0)));
        assertTrue(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(-8, -1, -8)));
        assertTrue(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(23, 23, 23)));
        assertTrue(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(-1, 0, 5)));

        // 超出 8 格缓冲或低于 Y=-1 应返回 false
        assertFalse(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(-9, 0, 0)));
        assertFalse(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(24, 0, 0)));
        assertFalse(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(0, -2, 0)));
        assertFalse(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(0, 24, 0)));
        assertFalse(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(0, 0, -9)));
        assertFalse(CanvasSpaceManager.CanvasEditSession.isInsideUtilityBounds(origin, sizeX, sizeY, sizeZ, new BlockPos(0, 0, 24)));
    }
}
