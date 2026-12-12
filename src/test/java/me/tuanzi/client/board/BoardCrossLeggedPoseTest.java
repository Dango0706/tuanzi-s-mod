package me.tuanzi.client.board;

import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.server.Bootstrap;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BoardCrossLeggedPoseTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Vector3f computeFootPosition(ModelPart leg) {
        Vector3f localFoot = new Vector3f(0.0F, 12.0F * leg.yScale, 0.0F);
        Quaternionf rot = new Quaternionf().rotationZYX(leg.zRot, leg.yRot, leg.xRot);
        rot.transform(localFoot);
        localFoot.add(leg.x, leg.y, leg.z);
        return localFoot;
    }

    @Test
    @DisplayName("棋盘盘腿姿势应左右镜像交叉、缩短前伸距离、保持分层错位并支持完整复原")
    void testCrossLeggedPoseGeometryAndReset() {
        ModelPart leftLeg = new ModelPart(List.of(), Map.of());
        leftLeg.setInitialPose(PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.resetPose();

        ModelPart rightLeg = new ModelPart(List.of(), Map.of());
        rightLeg.setInitialPose(PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.resetPose();

        BoardCrossLeggedPose.apply(leftLeg, rightLeg);

        Vector3f leftFoot = computeFootPosition(leftLeg);
        Vector3f rightFoot = computeFootPosition(rightLeg);

        // 1. 右腿从 x<0 交叉至中线右侧 x>0，左腿从 x>0 交叉至中线左侧 x<0，且左右镜像对称
        assertTrue(rightFoot.x > 0.0F, "Right foot should cross over to positive X, got " + rightFoot.x);
        assertTrue(leftFoot.x < 0.0F, "Left foot should cross over to negative X, got " + leftFoot.x);
        assertEquals(-leftFoot.x, rightFoot.x, 1e-4F);

        // 2. 最大前伸距离 (-z / 16) < 0.30 格，显著小于原版坐姿 (> 0.70 格)
        float rightReachBlocks = -rightFoot.z / 16.0F;
        float leftReachBlocks = -leftFoot.z / 16.0F;
        assertTrue(rightReachBlocks < 0.30F, "Right leg forward reach should be < 0.30 blocks, got " + rightReachBlocks);
        assertTrue(leftReachBlocks < 0.30F, "Left leg forward reach should be < 0.30 blocks, got " + leftReachBlocks);

        // 3. 左右腿在 Y 与 Z 方向有明显分层错位，避免交叉面 Z-fighting
        assertTrue(Math.abs(leftLeg.y - rightLeg.y) >= 0.5F, "Legs should be vertically offset to prevent Z-fighting");
        assertTrue(Math.abs(leftLeg.z - rightLeg.z) >= 0.5F, "Legs should be depth offset to prevent Z-fighting");

        // 4. resetPose 后完整还原默认缩放与初始位置角度
        leftLeg.resetPose();
        rightLeg.resetPose();
        assertEquals(1.0F, leftLeg.yScale, 1e-6F);
        assertEquals(1.0F, rightLeg.yScale, 1e-6F);
        assertEquals(1.9F, leftLeg.x, 1e-6F);
        assertEquals(-1.9F, rightLeg.x, 1e-6F);
        assertEquals(0.0F, leftLeg.xRot, 1e-6F);
        assertEquals(0.0F, rightLeg.xRot, 1e-6F);
    }
}
