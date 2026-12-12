package me.tuanzi.canvas;

import me.tuanzi.client.renderer.PrintedModelBlockEntityRenderer;
import me.tuanzi.client.renderer.PrintedModelBlockEntityRenderer.ShadowDecision;
import me.tuanzi.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrintedModelCullingAndShadowPolicyTest {

    @Test
    @DisplayName("模型世界空间 AABB 包围盒按主方块坐标与世界维度精确展开")
    void worldBoundsMatchMasterAndDimensions() {
        AABB bounds = PrintedModelBlockEntityRenderer.computeWorldBounds(
                new BlockPos(10, -60, -5),
                new int[]{16, 1, 16}
        );
        assertEquals(10.0, bounds.minX);
        assertEquals(-60.0, bounds.minY);
        assertEquals(-5.0, bounds.minZ);
        assertEquals(26.0, bounds.maxX);
        assertEquals(-59.0, bounds.maxY);
        assertEquals(11.0, bounds.maxZ);
    }

    @Test
    @DisplayName("到 AABB 表面最近平方距离在盒内为 0，在盒外精确计算")
    void distanceToBoundsSqrIsExact() {
        AABB bounds = new AABB(0, 0, 0, 16, 1, 16);
        assertEquals(0.0, PrintedModelBlockEntityRenderer.computeDistanceToBoundsSqr(new Vec3(8, 0.5, 8), bounds));
        assertEquals(25.0, PrintedModelBlockEntityRenderer.computeDistanceToBoundsSqr(new Vec3(19, 0.5, 20), bounds), 1e-6);
    }

    @Test
    @DisplayName("Iris Shadow Pass 策略判定覆盖 OFF / LOD / FULL 与距离/视锥裁剪")
    void shadowPolicyDecisions() {
        assertEquals(ShadowDecision.SKIP, PrintedModelBlockEntityRenderer.evaluateShadowDecision(
                ModConfig.PrintedModelShadowMode.OFF, 10.0, 48, true));
        assertEquals(ShadowDecision.SKIP, PrintedModelBlockEntityRenderer.evaluateShadowDecision(
                ModConfig.PrintedModelShadowMode.LOD, 10.0, 48, false));
        assertEquals(ShadowDecision.SKIP, PrintedModelBlockEntityRenderer.evaluateShadowDecision(
                ModConfig.PrintedModelShadowMode.FULL, 49.0 * 49.0, 48, true));
        assertEquals(ShadowDecision.LOD_ONLY, PrintedModelBlockEntityRenderer.evaluateShadowDecision(
                ModConfig.PrintedModelShadowMode.LOD, 48.0 * 48.0, 48, true));
        assertEquals(ShadowDecision.ALLOW_FULL, PrintedModelBlockEntityRenderer.evaluateShadowDecision(
                ModConfig.PrintedModelShadowMode.FULL, 20.0 * 20.0, 48, true));
    }
}
