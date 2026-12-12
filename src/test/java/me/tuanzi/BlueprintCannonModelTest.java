package me.tuanzi;

import me.tuanzi.client.renderer.BlueprintCannonRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BlueprintCannonModelTest {

    @Test
    @DisplayName("验证偏航角与俯仰角旋转矩阵正向朝向")
    public void testYawAndPitchRotationDirections() {
        Vector3f initialMuzzle = new Vector3f(0, 0, 1);

        // 1. 偏航角 Yaw: +90度朝东 (+X)
        float yawRad = (float) Math.toRadians(90.0);
        Vector3f rotatedYaw = new Matrix4f().rotationY(yawRad).transformPosition(new Vector3f(initialMuzzle));
        assertEquals(1.0f, rotatedYaw.x(), 1e-5f, "Yaw +90度应朝向正东 +X");
        assertEquals(0.0f, rotatedYaw.z(), 1e-5f, "Yaw +90度 Z 轴应为 0");

        // 2. 俯仰角 Pitch: 仰角 30 度向天空扬起 (+Y)
        float pitchRad = (float) Math.toRadians(30.0);
        // 在炮管局部坐标系中，绕 X 轴旋转 -pitchRad 抬起炮口向 +Y
        Vector3f rotatedPitch = new Matrix4f().rotationX(-pitchRad).transformPosition(new Vector3f(initialMuzzle));
        assertTrue(rotatedPitch.y() > 0, "Pitch 扬角应使炮口朝向 +Y 天空");
        assertEquals(0.5f, rotatedPitch.y(), 1e-5f, "sin(30°) 抬升分量应为 0.5");
        assertTrue(rotatedPitch.z() > 0, "炮口依然保持向前延伸");
    }

    @Test
    @DisplayName("验证炮口出膛截面正中心世界坐标")
    public void testMuzzlePositionCalculation() {
        BlockPos pos = new BlockPos(10, 64, 20);

        // 1. 水平朝南 (yaw=0, pitch=0, recoil=0)
        Vec3 muzzleSouth = BlueprintCannonRenderer.getMuzzlePosition(pos, 0.0, 0.0, 0.0);
        assertEquals(10.5, muzzleSouth.x, 1e-4, "水平中心 X 应对齐 10.5");
        assertEquals(64.71875, muzzleSouth.y, 1e-4, "炮轴高度 Y=11.5 像素 (0.71875 格)");
        assertEquals(20.5 + 0.875, muzzleSouth.z, 1e-4, "炮口长度 14 像素 (0.875 格)");

        // 2. 朝东仰角 30 度 (yaw=90, pitch=30, recoil=0)
        Vec3 muzzleEastUp = BlueprintCannonRenderer.getMuzzlePosition(pos, 90.0, 30.0, 0.0);
        double expectedX = 10.5 + 0.875 * Math.cos(Math.toRadians(30.0));
        double expectedY = 64.71875 + 0.875 * Math.sin(Math.toRadians(30.0));
        double expectedZ = 20.5;
        assertEquals(expectedX, muzzleEastUp.x, 1e-4);
        assertEquals(expectedY, muzzleEastUp.y, 1e-4);
        assertEquals(expectedZ, muzzleEastUp.z, 1e-4);
    }
}
