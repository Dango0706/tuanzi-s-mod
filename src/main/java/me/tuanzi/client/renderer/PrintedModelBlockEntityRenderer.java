package me.tuanzi.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import me.tuanzi.block.PrintedModelBlock;
import me.tuanzi.block.PrintedModelMountMode;
import me.tuanzi.block.entity.PrintedModelBlockEntity;
import me.tuanzi.client.canvas.ClientCanvasDataCache;
import me.tuanzi.client.canvas.PrintedModelChunkedMesh;
import me.tuanzi.client.compat.RenderModCompat;
import me.tuanzi.client.renderer.state.PrintedModelRenderState;
import me.tuanzi.config.ModConfig;
import me.tuanzi.world.canvas.CanvasMetadata;
import me.tuanzi.world.canvas.CanvasType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.WeakHashMap;

/**
 * 3D/2D 打印模型方块实体渲染器。
 * 结合视锥体 / Sodium 遮挡剔除、LOD 迟滞切换、Iris Shadow Pass 策略以及 Sheets 半透明管线修复。
 */
@Environment(EnvType.CLIENT)
public class PrintedModelBlockEntityRenderer implements BlockEntityRenderer<PrintedModelBlockEntity, PrintedModelRenderState> {

    private static final double LOD_HYSTERESIS_BLOCKS = 4.0;
    private final WeakHashMap<PrintedModelBlockEntity, Boolean> lodStateCache = new WeakHashMap<>();

    public PrintedModelBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public PrintedModelRenderState createRenderState() {
        return new PrintedModelRenderState();
    }

    @Override
    public void extractRenderState(
            PrintedModelBlockEntity blockEntity,
            PrintedModelRenderState state,
            float partialTicks,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        CanvasMetadata meta = blockEntity.getMetadata();
        state.mesh = null;
        state.skipRender = true;
        state.inShadowPass = RenderModCompat.isRenderingShadowPass();
        state.skipTranslucent = false;
        if (meta.uuid() == null) {
            return;
        }

        BlockState blockState = blockEntity.getBlockState();
        int[] dims = blockEntity.getWorldDimensions(blockState);
        AABB bounds = computeWorldBounds(blockEntity.getBlockPos(), dims);
        state.worldBounds = bounds;

        ModConfig.PrintedModelShadowMode shadowMode = ModConfig.getPrintedModelShadowMode();
        if (state.inShadowPass && shadowMode == ModConfig.PrintedModelShadowMode.OFF) {
            return;
        }

        double distSqr = computeDistanceToBoundsSqr(cameraPosition, bounds);
        int maxDist = ModConfig.getPrintedModelMaxRenderDistance();
        if (state.inShadowPass) {
            int shadowMax = Math.min(ModConfig.getPrintedModelShadowMaxDistance(),
                    RenderModCompat.getShadowRenderDistanceBlocks());
            maxDist = Math.min(maxDist, shadowMax);
            if (distSqr > (double) maxDist * maxDist) {
                return;
            }
            Frustum shadowFrustum = RenderModCompat.getActiveShadowFrustum();
            if (shadowFrustum != null && !shadowFrustum.isVisible(bounds)) {
                return;
            }
        } else {
            if (distSqr > (double) maxDist * maxDist) {
                return;
            }
            if (!RenderModCompat.isBoxVisibleInSodium(bounds)) {
                return;
            }
        }

        PrintedModelChunkedMesh mesh = ClientCanvasDataCache.getOrBuildMesh(
                Minecraft.getInstance(), meta.uuid(), meta.dataHash());
        if (mesh == null) {
            return;
        }

        int lodDist = ModConfig.getPrintedModelLodDistance();
        boolean prevLod = lodStateCache.getOrDefault(blockEntity, false);
        double enterDist = lodDist + LOD_HYSTERESIS_BLOCKS;
        double exitDist = Math.max(0.0, lodDist - LOD_HYSTERESIS_BLOCKS);
        boolean useLod = prevLod ? (distSqr > exitDist * exitDist) : (distSqr > enterDist * enterDist);
        if (!state.inShadowPass) {
            lodStateCache.put(blockEntity, useLod);
        }

        if (state.inShadowPass && shadowMode == ModConfig.PrintedModelShadowMode.LOD) {
            useLod = true;
            state.skipTranslucent = true;
        }

        state.mesh = mesh;
        state.sizeX = meta.size();
        state.sizeZ = meta.size();
        state.sizeY = meta.type().getHeightForSize(meta.size());
        state.printScale = Math.max(1, meta.printScale());
        state.canvasType = meta.type();
        state.facing = blockState.hasProperty(PrintedModelBlock.FACING) ? blockState.getValue(PrintedModelBlock.FACING) : Direction.NORTH;
        state.mountMode = blockState.hasProperty(PrintedModelBlock.MOUNT_MODE) ? blockState.getValue(PrintedModelBlock.MOUNT_MODE) : PrintedModelMountMode.FLOOR;
        state.roll = blockState.hasProperty(PrintedModelBlock.ROLL) ? blockState.getValue(PrintedModelBlock.ROLL) : 0;
        state.useLod = useLod;
        state.skipRender = false;
    }

    @Override
    public void submit(
            PrintedModelRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        if (state.skipRender || state.mesh == null) {
            return;
        }
        if (state.worldBounds != null) {
            if (state.inShadowPass) {
                Frustum shadowFrustum = RenderModCompat.getActiveShadowFrustum();
                if (shadowFrustum != null && !shadowFrustum.isVisible(state.worldBounds)) {
                    return;
                }
            } else if (camera != null && camera.cullFrustum != null && !camera.cullFrustum.isVisible(state.worldBounds)) {
                return;
            }
        }

        PrintedModelChunkedMesh mesh = state.mesh;
        int worldLight = state.lightCoords;
        boolean useLod = state.useLod;
        PrintedModelChunkedMesh.TransformKey transformKey = new PrintedModelChunkedMesh.TransformKey(
                state.printScale,
                state.facing,
                state.mountMode,
                state.roll,
                useLod
        );

        if (mesh.hasLayer(ChunkSectionLayer.SOLID, useLod)) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.solidMovingBlock(),
                    (pose, vc) -> mesh.emitTransformedLayer(transformKey, ChunkSectionLayer.SOLID, pose, vc, worldLight));
        }
        if (mesh.hasLayer(ChunkSectionLayer.CUTOUT, useLod)) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.cutoutMovingBlock(),
                    (pose, vc) -> mesh.emitTransformedLayer(transformKey, ChunkSectionLayer.CUTOUT, pose, vc, worldLight));
        }
        if (!useLod && !state.skipTranslucent && mesh.hasLayer(ChunkSectionLayer.TRANSLUCENT, false)) {
            submitNodeCollector.submitCustomGeometry(poseStack, Sheets.translucentBlockItemSheet(),
                    (pose, vc) -> mesh.emitTransformedLayer(transformKey, ChunkSectionLayer.TRANSLUCENT, pose, vc, worldLight));
        }
    }

    /**
     * 计算打印模型占据的世界空间 AABB 包围盒（供单元测试与外置剔除直接调用）。
     */
    public static AABB computeWorldBounds(BlockPos masterPos, int[] worldDimensions) {
        int w = worldDimensions != null && worldDimensions.length >= 3 ? Math.max(1, worldDimensions[0]) : 1;
        int h = worldDimensions != null && worldDimensions.length >= 3 ? Math.max(1, worldDimensions[1]) : 1;
        int l = worldDimensions != null && worldDimensions.length >= 3 ? Math.max(1, worldDimensions[2]) : 1;
        return new AABB(
                masterPos.getX(),
                masterPos.getY(),
                masterPos.getZ(),
                masterPos.getX() + w,
                masterPos.getY() + h,
                masterPos.getZ() + l
        );
    }

    /**
     * 计算相机坐标到 AABB 表面的最小平方距离（纯数学计算，供测试及 LOD/最大距离裁切复用）。
     */
    public static double computeDistanceToBoundsSqr(Vec3 cam, AABB bounds) {
        double cx = Math.clamp(cam.x, bounds.minX, bounds.maxX);
        double cy = Math.clamp(cam.y, bounds.minY, bounds.maxY);
        double cz = Math.clamp(cam.z, bounds.minZ, bounds.maxZ);
        double dx = cam.x - cx;
        double dy = cam.y - cy;
        double dz = cam.z - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * 根据影子通道策略与配置阈值判定打印模型在给定条件下是否应当参与渲染及使用何种细节模式。
     */
    public static ShadowDecision evaluateShadowDecision(
            ModConfig.PrintedModelShadowMode mode,
            double distSqr,
            int maxDistBlocks,
            boolean frustumVisible
    ) {
        if (mode == ModConfig.PrintedModelShadowMode.OFF || !frustumVisible) {
            return ShadowDecision.SKIP;
        }
        int clampedDist = Math.max(1, maxDistBlocks);
        if (distSqr > (double) clampedDist * clampedDist) {
            return ShadowDecision.SKIP;
        }
        return mode == ModConfig.PrintedModelShadowMode.LOD ? ShadowDecision.LOD_ONLY : ShadowDecision.ALLOW_FULL;
    }

    public enum ShadowDecision {
        SKIP,
        LOD_ONLY,
        ALLOW_FULL
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return ModConfig.getPrintedModelMaxRenderDistance();
    }
}
