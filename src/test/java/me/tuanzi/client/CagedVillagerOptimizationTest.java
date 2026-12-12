package me.tuanzi.client;

import me.tuanzi.client.villager.CagedVillagerCompositeTextureCache;
import me.tuanzi.client.villager.CagedVillagerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CagedVillagerOptimizationTest {

    @Test
    @DisplayName("笼内紧致 AABB 严格落于贸易站单个方块内，不跨区块段溢出")
    void cageInteriorBoundsStayInsideSingleBlock() {
        BlockPos pos = new BlockPos(16, 64, -1);
        AABB bounds = CagedVillagerHelper.getCageInteriorBounds(pos);
        assertTrue(bounds.minX > pos.getX() && bounds.maxX < pos.getX() + 1);
        assertTrue(bounds.minY > pos.getY() && bounds.maxY < pos.getY() + 1);
        assertTrue(bounds.minZ > pos.getZ() && bounds.maxZ < pos.getZ() + 1);
        assertEquals(0.7, bounds.maxX - bounds.minX, 1e-6);
        assertEquals(0.7, bounds.maxY - bounds.minY, 1e-6);
        assertEquals(0.7, bounds.maxZ - bounds.minZ, 1e-6);
    }

    @Test
    @DisplayName("笼内村民有效剔除距离结合 Voxy/Iris 状态与 entityDistanceScaling 正确钳制")
    void effectiveRenderDistanceRespectsModsAndClamp() {
        assertEquals(32.0, CagedVillagerHelper.computeEffectiveMaxRenderDistance(1.0, false, false), 1e-6);
        assertEquals(28.0, CagedVillagerHelper.computeEffectiveMaxRenderDistance(1.0, true, false), 1e-6);
        assertEquals(28.0, CagedVillagerHelper.computeEffectiveMaxRenderDistance(1.0, false, true), 1e-6);
        assertEquals(16.0, CagedVillagerHelper.computeEffectiveMaxRenderDistance(0.25, true, true), 1e-6);
        assertEquals(40.0, CagedVillagerHelper.computeEffectiveMaxRenderDistance(5.0, false, false), 1e-6);
    }

    @Test
    @DisplayName("统一裁剪决策覆盖 Iris Shadow Pass、超距、视锥外、Sodium 区块段未就绪及遮挡剔除")
    void cullDecisionCoversShadowDistanceFrustumSodiumAndVoxyBoundary() {
        assertFalse(CagedVillagerHelper.evaluateCullDecision(true, 4.0, 32.0, true, true, true));
        assertFalse(CagedVillagerHelper.evaluateCullDecision(false, 33.0 * 33.0, 32.0, true, true, true));
        assertFalse(CagedVillagerHelper.evaluateCullDecision(false, 100.0, 32.0, false, true, true));
        assertFalse(CagedVillagerHelper.evaluateCullDecision(false, 100.0, 32.0, true, false, true));
        assertFalse(CagedVillagerHelper.evaluateCullDecision(false, 100.0, 32.0, true, true, false));
        assertTrue(CagedVillagerHelper.evaluateCullDecision(false, 28.0 * 28.0, 28.0, true, true, true));
    }

    @Test
    @DisplayName("成人村民头帽 UV 掩码精确覆盖头部与帽檐，且与身体、外套、手臂、腿部 UV 零重叠")
    void adultHeadAndHatUvMaskMatchesVanillaVillagerModel() {
        int w = 64;
        int h = 64;

        // 头部/帽子顶部区域 (y < 18) 与帽檐区域 (x >= 30 && y >= 47) 必须被遮罩
        assertTrue(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(0, 0, w, h));
        assertTrue(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(63, 17, w, h));
        assertTrue(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(30, 47, w, h));
        assertTrue(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(63, 63, w, h));

        // 高清 2x 材质包分辨率等比校验
        assertTrue(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(60, 94, 128, 128));
        assertFalse(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(59, 94, 128, 128));

        // 身体 (16..43, 20..37)、外套 (0..27, 38..63)、手臂 (40..63, 22..45)、腿部 (0..15, 22..37) 绝不能被遮罩
        for (int y = 20; y < 38; y++) {
            for (int x = 16; x < 44; x++) {
                assertFalse(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(x, y, w, h),
                        "body UV (" + x + "," + y + ") 不应被遮罩");
            }
        }
        for (int y = 38; y < 64; y++) {
            for (int x = 0; x < 28; x++) {
                assertFalse(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(x, y, w, h),
                        "jacket UV (" + x + "," + y + ") 不应被遮罩");
            }
        }
        for (int y = 22; y < 46; y++) {
            for (int x = 40; x < 64; x++) {
                assertFalse(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(x, y, w, h),
                        "arms UV (" + x + "," + y + ") 不应被遮罩");
            }
        }
        for (int y = 22; y < 38; y++) {
            for (int x = 0; x < 16; x++) {
                assertFalse(CagedVillagerCompositeTextureCache.isAdultHeadOrHatUv(x, y, w, h),
                        "legs UV (" + x + "," + y + ") 不应被遮罩");
            }
        }
    }

    @Test
    @DisplayName("ARGB Source-Over 混合与动态纹理路径规整符合预期")
    void blendArgbOverAndSanitizeId() {
        int dst = 0xFF204060;
        assertEquals(dst, CagedVillagerCompositeTextureCache.blendArgbOver(dst, 0x00FFFFFF));
        assertEquals(0xFF123456, CagedVillagerCompositeTextureCache.blendArgbOver(dst, 0xFF123456));

        int halfRed = 0x80FF0000;
        int blended = CagedVillagerCompositeTextureCache.blendArgbOver(0xFF000000, halfRed);
        assertEquals(0xFF, (blended >>> 24) & 0xFF);
        int r = (blended >>> 16) & 0xFF;
        assertTrue(r >= 127 && r <= 129, "半透明红叠纯黑通道 R 应约为 128，实际: " + r);

        Identifier sample = Identifier.fromNamespaceAndPath("minecraft", "villager/librarian");
        assertEquals("minecraft_villager_librarian", CagedVillagerCompositeTextureCache.sanitizeIdSegment(sample));
    }
}
