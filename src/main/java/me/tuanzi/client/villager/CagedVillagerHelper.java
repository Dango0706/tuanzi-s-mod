package me.tuanzi.client.villager;

import me.tuanzi.client.compat.RenderModCompat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;

/**
 * 灵笼贸易站（笼内缩微村民）客户端裁剪与优化辅助工具。
 */
@Environment(EnvType.CLIENT)
public final class CagedVillagerHelper {

    public static final float MAX_CAGED_SCALE = 0.35f;
    public static final double BASE_MAX_RENDER_DISTANCE = 32.0;
    public static final double VOXY_OR_SHADER_MAX_RENDER_DISTANCE = 28.0;
    public static final double MIN_EFFECTIVE_RENDER_DISTANCE = 16.0;
    public static final double MAX_EFFECTIVE_RENDER_DISTANCE = 40.0;

    private CagedVillagerHelper() {
    }

    public static boolean isCagedVillager(Villager villager) {
        return villager instanceof CagedVillagerEntityAccess access && access.tuanzis_mod$isCagedInStation();
    }

    /**
     * 计算紧致笼内空间 AABB（严格落于贸易站单个方块内部，防止原版 inflate(0.5) 跨区块段溢出）。
     */
    public static AABB getCageInteriorBounds(BlockPos pos) {
        return new AABB(
                pos.getX() + 0.15,
                pos.getY() + 0.15,
                pos.getZ() + 0.15,
                pos.getX() + 0.85,
                pos.getY() + 0.85,
                pos.getZ() + 0.85
        );
    }

    /**
     * 结合实体渲染距离缩放、Voxy 启用状态与 Iris 光影状态计算笼内村民有效剔除距离。
     */
    public static double computeEffectiveMaxRenderDistance(
            double entityDistanceScaling,
            boolean voxyRenderingEnabled,
            boolean shaderPackInUse
    ) {
        double base = (voxyRenderingEnabled || shaderPackInUse)
                ? VOXY_OR_SHADER_MAX_RENDER_DISTANCE
                : BASE_MAX_RENDER_DISTANCE;
        double scaled = base * Math.max(0.25, entityDistanceScaling);
        return Math.max(MIN_EFFECTIVE_RENDER_DISTANCE, Math.min(MAX_EFFECTIVE_RENDER_DISTANCE, scaled));
    }

    /**
     * 笼内村民统一裁剪决策（供客户端渲染分发与 JUnit 单元测试直接验证）。
     */
    public static boolean evaluateCullDecision(
            boolean inShadowPass,
            double distSqr,
            double maxRenderDistance,
            boolean frustumVisible,
            boolean sodiumSectionReady,
            boolean sodiumBoxVisible
    ) {
        if (inShadowPass) {
            return false;
        }
        double clampedDist = Math.max(1.0, maxRenderDistance);
        if (distSqr > clampedDist * clampedDist) {
            return false;
        }
        if (!frustumVisible) {
            return false;
        }
        return sodiumSectionReady && sodiumBoxVisible;
    }

    /**
     * 在客户端判断笼内村民当前帧是否应当参与渲染。
     */
    public static boolean shouldRenderCagedVillager(
            Villager villager,
            Frustum culler,
            double camX,
            double camY,
            double camZ
    ) {
        boolean inShadowPass = RenderModCompat.isRenderingShadowPass();
        if (inShadowPass) {
            return false;
        }

        BlockPos pos = villager.blockPosition();
        double dx = (pos.getX() + 0.5) - camX;
        double dy = (pos.getY() + 0.5) - camY;
        double dz = (pos.getZ() + 0.5) - camZ;
        double distSqr = dx * dx + dy * dy + dz * dz;

        double entityDistScale = Minecraft.getInstance().options.entityDistanceScaling().get();
        double maxDist = computeEffectiveMaxRenderDistance(
                entityDistScale,
                RenderModCompat.isVoxyRenderingEnabled(),
                RenderModCompat.isShaderPackInUse()
        );

        AABB bounds = getCageInteriorBounds(pos);
        boolean frustumVisible = culler == null || culler.isVisible(bounds);
        boolean sectionReady = RenderModCompat.isSectionReadyInSodium(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
        boolean boxVisible = frustumVisible && sectionReady && RenderModCompat.isBoxVisibleInSodium(bounds);

        return evaluateCullDecision(false, distSqr, maxDist, frustumVisible, sectionReady, boxVisible);
    }
}
