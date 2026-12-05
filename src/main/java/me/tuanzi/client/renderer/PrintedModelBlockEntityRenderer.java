package me.tuanzi.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.tuanzi.block.PrintedModelBlock;
import me.tuanzi.block.PrintedModelMountMode;
import me.tuanzi.block.entity.PrintedModelBlockEntity;
import me.tuanzi.client.canvas.ClientCanvasDataCache;
import me.tuanzi.client.canvas.PrintedModelChunkedMesh;
import me.tuanzi.client.renderer.state.PrintedModelRenderState;
import me.tuanzi.config.ModConfig;
import me.tuanzi.world.canvas.CanvasMetadata;
import me.tuanzi.world.canvas.CanvasType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 打印模型方块实体渲染器：
 * 重放预烘焙的 16³ 静态网格并支持距离 LOD 与最大视距剔除，零逐帧重烘焙开销。
 */
@Environment(EnvType.CLIENT)
public class PrintedModelBlockEntityRenderer implements BlockEntityRenderer<PrintedModelBlockEntity, PrintedModelRenderState> {
    public PrintedModelBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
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
        if (meta.uuid() == null) {
            return;
        }

        double distSqr = cameraPosition.distanceToSqr(Vec3.atCenterOf(blockEntity.getBlockPos()));
        int maxDist = ModConfig.getPrintedModelMaxRenderDistance();
        if (distSqr > (double) maxDist * maxDist) {
            return;
        }

        PrintedModelChunkedMesh mesh = ClientCanvasDataCache.getOrBuildMesh(Minecraft.getInstance(), meta.uuid(), meta.dataHash());
        if (mesh == null) {
            return;
        }

        BlockState blockState = blockEntity.getBlockState();
        int lodDist = ModConfig.getPrintedModelLodDistance();
        state.mesh = mesh;
        state.sizeX = meta.size();
        state.sizeZ = meta.size();
        state.sizeY = meta.type().getHeightForSize(meta.size());
        state.printScale = Math.max(1, meta.printScale());
        state.canvasType = meta.type();
        state.facing = blockState.hasProperty(PrintedModelBlock.FACING) ? blockState.getValue(PrintedModelBlock.FACING) : Direction.NORTH;
        state.mountMode = blockState.hasProperty(PrintedModelBlock.MOUNT_MODE) ? blockState.getValue(PrintedModelBlock.MOUNT_MODE) : PrintedModelMountMode.FLOOR;
        state.roll = blockState.hasProperty(PrintedModelBlock.ROLL) ? blockState.getValue(PrintedModelBlock.ROLL) : 0;
        state.useLod = distSqr > (double) lodDist * lodDist;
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
        PrintedModelChunkedMesh mesh = state.mesh;
        int worldLight = state.lightCoords;
        boolean useLod = state.useLod;

        poseStack.pushPose();
        applyTransform(poseStack, state);

        if (useLod || mesh.hasSolid()) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.solidMovingBlock(),
                    (pose, vc) -> mesh.emitLayer(ChunkSectionLayer.SOLID, pose, vc, worldLight, useLod));
        }
        if (useLod || mesh.hasCutout()) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.cutoutMovingBlock(),
                    (pose, vc) -> mesh.emitLayer(ChunkSectionLayer.CUTOUT, pose, vc, worldLight, useLod));
        }
        if (!useLod && mesh.hasTranslucent()) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.translucentMovingBlock(),
                    (pose, vc) -> mesh.emitLayer(ChunkSectionLayer.TRANSLUCENT, pose, vc, worldLight, false));
        }

        poseStack.popPose();
    }

    private static void applyTransform(PoseStack poseStack, PrintedModelRenderState state) {
        float scale = state.printScale;
        boolean is2d = state.canvasType != CanvasType.VOXEL_3D;
        float sx = scale / Math.max(1, state.sizeX);
        float sy = is2d ? (1.0f / 16.0f) : (scale / Math.max(1, state.sizeY));
        float sz = scale / Math.max(1, state.sizeZ);

        if (is2d && state.mountMode == PrintedModelMountMode.WALL) {
            // 贴墙局部坐标：u(右)∈[0..scale], v(上)∈[0..scale], t(朝墙外)∈[0..1/16]
            switch (state.facing) {
                case NORTH -> {
                    poseStack.translate(scale, 0.0f, 1.0f);
                    poseStack.rotate(Axis.YP.rotationDegrees(180.0f));
                }
                case EAST -> {
                    poseStack.translate(0.0f, 0.0f, scale);
                    poseStack.rotate(Axis.YP.rotationDegrees(90.0f));
                }
                case WEST -> {
                    poseStack.translate(1.0f, 0.0f, 0.0f);
                    poseStack.rotate(Axis.YP.rotationDegrees(-90.0f));
                }
                default -> {
                    // SOUTH: 贴北墙朝南，恒等 (u->+X, v->+Y, t->+Z)
                }
            }
            int roll = state.roll & 3;
            if (roll != 0) {
                float half = scale * 0.5f;
                poseStack.translate(half, half, 0.0f);
                poseStack.rotate(Axis.ZP.rotationDegrees(-90.0f * roll));
                poseStack.translate(-half, -half, 0.0f);
            }
            // 原点左下->右上正交映射: (cx, cy, cz) -> (u=cz, v=cx, t=cy)
            poseStack.rotate(Axis.ZP.rotationDegrees(90.0f));
            poseStack.rotate(Axis.XP.rotationDegrees(90.0f));
            poseStack.scale(sx, sy, sz);
            return;
        }

        // FLOOR / CEILING / 3D：默认进入朝东(+X)使 (0,0) 在左下、(sizeX,sizeZ) 在右上，facing.getClockWise() 顺时针旋转 90°
        switch (state.facing) {
            case SOUTH -> {
                poseStack.translate(0.0f, 0.0f, scale);
                poseStack.rotate(Axis.YP.rotationDegrees(90.0f));
            }
            case NORTH -> {
                poseStack.translate(scale, 0.0f, 0.0f);
                poseStack.rotate(Axis.YP.rotationDegrees(-90.0f));
            }
            case EAST -> {
                poseStack.translate(scale, 0.0f, scale);
                poseStack.rotate(Axis.YP.rotationDegrees(180.0f));
            }
            default -> {
                // WEST: 面向东(+X)观察时，+X朝前(上)、+Z朝右，(0,0) 在近左(左下)
            }
        }
        if (is2d && state.mountMode == PrintedModelMountMode.CEILING) {
            poseStack.translate(0.0f, 15.0f / 16.0f, 0.0f);
        }
        poseStack.scale(sx, sy, sz);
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
