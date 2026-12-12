// 暂时注释：等待 Voxy 更新至 Minecraft 26.4
/*
package me.tuanzi.integration.voxy;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import me.tuanzi.init.ModBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class VoxyColorCompatTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModBlocks.initialize();
    }

    @Test
    @DisplayName("测试彩色方块系列状态识别与颜色规范化打包")
    void testNormalizeColors() {
        assertTrue(VoxyColorSupport.isColorBlockState(ModBlocks.COLOR_BLOCK.defaultBlockState()));
        assertTrue(VoxyColorSupport.isColorBlockState(ModBlocks.COLOR_SLAB.defaultBlockState()));
        assertTrue(VoxyColorSupport.isColorBlockState(ModBlocks.COLOR_STAIRS.defaultBlockState()));
        assertFalse(VoxyColorSupport.isColorBlockState(Blocks.STONE.defaultBlockState()));
        assertFalse(VoxyColorSupport.isColorBlockState(null));

        long blockPacked = VoxyColorSupport.normalizeColors(ModBlocks.COLOR_BLOCK.defaultBlockState(), 0x12AB34, 0x999999);
        assertEquals(0x12AB34, VoxyColorSupport.unpackPrimary(blockPacked));
        assertEquals(VoxyColorSupport.NO_COLOR, VoxyColorSupport.unpackTop(blockPacked));

        long stairsPacked = VoxyColorSupport.normalizeColors(ModBlocks.COLOR_STAIRS.defaultBlockState(), 0xF9801D, 0xFFFFFF);
        assertEquals(0xF9801D, VoxyColorSupport.unpackPrimary(stairsPacked));
        assertEquals(VoxyColorSupport.NO_COLOR, VoxyColorSupport.unpackTop(stairsPacked));

        BlockState bottomSlab = ModBlocks.COLOR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        long bottomPacked = VoxyColorSupport.normalizeColors(bottomSlab, 0x00FFFF, 0xFF00FF);
        assertEquals(0x00FFFF, VoxyColorSupport.unpackPrimary(bottomPacked));
        assertEquals(VoxyColorSupport.NO_COLOR, VoxyColorSupport.unpackTop(bottomPacked));

        BlockState topSlab = ModBlocks.COLOR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        long topPacked = VoxyColorSupport.normalizeColors(topSlab, 0x00FFFF, 0xFF00FF);
        assertEquals(0xFF00FF, VoxyColorSupport.unpackPrimary(topPacked));
        assertEquals(VoxyColorSupport.NO_COLOR, VoxyColorSupport.unpackTop(topPacked));

        BlockState doubleSlab = ModBlocks.COLOR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        long sameDouble = VoxyColorSupport.normalizeColors(doubleSlab, 0xFF8000, 0xFF8000);
        assertEquals(0xFF8000, VoxyColorSupport.unpackPrimary(sameDouble));
        assertEquals(VoxyColorSupport.NO_COLOR, VoxyColorSupport.unpackTop(sameDouble));

        long dualDouble = VoxyColorSupport.normalizeColors(doubleSlab, 0xFF0000, 0x0000FF);
        assertEquals(0xFF0000, VoxyColorSupport.unpackPrimary(dualDouble));
        assertEquals(0x0000FF, VoxyColorSupport.unpackTop(dualDouble));
    }

    @Test
    @DisplayName("测试 RGB444 降级量化精度与边界值")
    void testQuantizeRgb444() {
        assertEquals(0x000000, VoxyColorSupport.quantizeRgb444(0x000000));
        assertEquals(0xFFFFFF, VoxyColorSupport.quantizeRgb444(0xFFFFFF));

        int[] samples = {0x123456, 0xFED83D, 0x808080, 0x01FE7F, 0xA55A09};
        for (int rgb : samples) {
            int q = VoxyColorSupport.quantizeRgb444(rgb);
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            int qr = (q >> 16) & 0xFF;
            int qg = (q >> 8) & 0xFF;
            int qb = q & 0xFF;

            assertEquals(0, qr % 17);
            assertEquals(0, qg % 17);
            assertEquals(0, qb % 17);
            assertTrue(Math.abs(r - qr) <= 8);
            assertTrue(Math.abs(g - qg) <= 8);
            assertTrue(Math.abs(b - qb) <= 8);
        }
    }

    @Test
    @DisplayName("测试 ABGR 像素预乘与异色双半砖六面颜色分割")
    void testDualSlabAbgrFaceSplitting() {
        // 像素 0xAA_BB_GG_RR：白底全不透明 (0xFFFFFFFF)，半透明白 (0x80FFFFFF)，全透明白 (0x00FFFFFF)
        assertEquals(0xFF_33_22_11, VoxyColorSupport.multiplyAbgrPixelByRgb(0xFFFFFFFF, 0x112233));
        assertEquals(0x80_00_00_FF, VoxyColorSupport.multiplyAbgrPixelByRgb(0x80FFFFFF, 0xFF0000));
        assertEquals(0x00_00_00_FF, VoxyColorSupport.multiplyAbgrPixelByRgb(0x00FFFFFF, 0xFF0000));

        int[] white4x4 = new int[16];
        Arrays.fill(white4x4, 0xFFFFFFFF);

        int bottomRgb = 0xFF0000; // ABGR: 0xFF0000FF
        int topRgb = 0x0000FF;    // ABGR: 0xFFFF0000
        int bottomAbgr = 0xFF0000FF;
        int topAbgr = 0xFFFF0000;

        // face 0 (DOWN): 整面 bottom
        int[] down = VoxyColorSupport.applyDualSlabColorsToFace(0, white4x4, 4, 4, bottomRgb, topRgb);
        for (int px : down) {
            assertEquals(bottomAbgr, px);
        }

        // face 1 (UP): 整面 top
        int[] up = VoxyColorSupport.applyDualSlabColorsToFace(1, white4x4, 4, 4, bottomRgb, topRgb);
        for (int px : up) {
            assertEquals(topAbgr, px);
        }

        // face 2/3 (NORTH/SOUTH): py < 2 为 bottom，py >= 2 为 top
        for (int face : new int[]{2, 3}) {
            int[] side = VoxyColorSupport.applyDualSlabColorsToFace(face, white4x4, 4, 4, bottomRgb, topRgb);
            for (int py = 0; py < 4; py++) {
                for (int px = 0; px < 4; px++) {
                    int expected = (py < 2) ? bottomAbgr : topAbgr;
                    assertEquals(expected, side[px + py * 4], "face=" + face + " px=" + px + " py=" + py);
                }
            }
        }

        // face 4/5 (WEST/EAST): px < 2 为 bottom，px >= 2 为 top
        for (int face : new int[]{4, 5}) {
            int[] side = VoxyColorSupport.applyDualSlabColorsToFace(face, white4x4, 4, 4, bottomRgb, topRgb);
            for (int py = 0; py < 4; py++) {
                for (int px = 0; px < 4; px++) {
                    int expected = (px < 2) ? bottomAbgr : topAbgr;
                    assertEquals(expected, side[px + py * 4], "face=" + face + " px=" + px + " py=" + py);
                }
            }
        }
    }

    @Test
    @DisplayName("测试离线区块 NBT 方块实体颜色提取与安全桥接")
    void testChunkNbtSnapshotAndHooks() {
        CompoundTag chunkTag = new CompoundTag();
        ListTag beList = new ListTag();

        CompoundTag cbTag = new CompoundTag();
        cbTag.putString("id", "tuanzis_mod:color_block_be");
        cbTag.putInt("x", 1);
        cbTag.putInt("y", -60);
        cbTag.putInt("z", 2);
        cbTag.putInt("Color", 0xAB12CD);
        beList.add(cbTag);

        CompoundTag slabTag = new CompoundTag();
        slabTag.putString("id", "tuanzis_mod:color_slab_be");
        slabTag.putInt("x", 17);
        slabTag.putInt("y", 20);
        slabTag.putInt("z", 31);
        slabTag.putInt("BottomColor", 0x112233);
        slabTag.putInt("TopColor", 0x445566);
        beList.add(slabTag);

        CompoundTag chestTag = new CompoundTag();
        chestTag.putString("id", "minecraft:chest");
        chestTag.putInt("x", 0);
        chestTag.putInt("y", 64);
        chestTag.putInt("z", 0);
        beList.add(chestTag);

        chunkTag.put("block_entities", beList);

        Int2ObjectMap<VoxyColorSectionSnapshot> snapshots = VoxyColorSectionSnapshot.fromChunkNbtBlockEntities(chunkTag);
        assertNotNull(snapshots);
        assertEquals(2, snapshots.size());

        VoxyColorSectionSnapshot secNeg4 = snapshots.get(-4);
        assertNotNull(secNeg4);
        int idxCb = VoxyColorSectionSnapshot.toLocalIndex(1, -60, 2); // ly = 4, lz = 2, lx = 1
        assertEquals(0xAB12CD, VoxyColorSupport.unpackPrimary(secNeg4.getPacked(idxCb)));
        assertEquals(VoxyColorSupport.NO_COLOR, VoxyColorSupport.unpackTop(secNeg4.getPacked(idxCb)));

        VoxyColorSectionSnapshot sec1 = snapshots.get(1);
        assertNotNull(sec1);
        int idxSlab = VoxyColorSectionSnapshot.toLocalIndex(17, 20, 31); // lx=1, ly=4, lz=15
        assertEquals(0x112233, VoxyColorSupport.unpackPrimary(sec1.getPacked(idxSlab)));
        assertEquals(0x445566, VoxyColorSupport.unpackTop(sec1.getPacked(idxSlab)));

        assertNull(VoxyColorSectionSnapshot.fromChunkNbtBlockEntities(new CompoundTag()));
        assertDoesNotThrow(() -> VoxyColorSupport.notifyClientColorChanged(null, null));
        assertNull(VoxyColorSupport.extractSectionSnapshot(0, 0, 0));
    }
}
*/
