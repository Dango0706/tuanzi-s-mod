package me.tuanzi.client.board;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelPart;

/**
 * 棋盘对局专用盘腿坐姿参数与姿态应用工具。
 * 右腿压在上方略靠前、左腿收在下方略靠后，消除交叉面 Z-fighting 并大幅减少前伸，避免遮挡棋盘。
 */
@Environment(EnvType.CLIENT)
public final class BoardCrossLeggedPose {
    public static final float LEG_Y_SCALE = 0.82F;
    public static final float LEG_X_ROT = -1.52F;
    public static final float LEG_Y_ROT_ABS = 1.12F;
    public static final float LEG_Z_ROT_ABS = 0.10F;

    public static final float RIGHT_LEG_X = -2.2F;
    public static final float RIGHT_LEG_Y = 11.7F;
    public static final float RIGHT_LEG_Z = 0.2F;

    public static final float LEFT_LEG_X = 2.2F;
    public static final float LEFT_LEG_Y = 12.5F;
    public static final float LEFT_LEG_Z = 1.0F;

    private BoardCrossLeggedPose() {
    }

    public static void apply(ModelPart leftLeg, ModelPart rightLeg) {
        rightLeg.x = RIGHT_LEG_X;
        rightLeg.y = RIGHT_LEG_Y;
        rightLeg.z = RIGHT_LEG_Z;
        rightLeg.xRot = LEG_X_ROT;
        rightLeg.yRot = -LEG_Y_ROT_ABS;
        rightLeg.zRot = -LEG_Z_ROT_ABS;
        rightLeg.yScale = LEG_Y_SCALE;

        leftLeg.x = LEFT_LEG_X;
        leftLeg.y = LEFT_LEG_Y;
        leftLeg.z = LEFT_LEG_Z;
        leftLeg.xRot = LEG_X_ROT;
        leftLeg.yRot = LEG_Y_ROT_ABS;
        leftLeg.zRot = LEG_Z_ROT_ABS;
        leftLeg.yScale = LEG_Y_SCALE;
    }
}
