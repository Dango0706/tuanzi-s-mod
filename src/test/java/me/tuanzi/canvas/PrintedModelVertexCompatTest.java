package me.tuanzi.canvas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.tuanzi.client.canvas.PrintedModelChunkedMesh;
import me.tuanzi.client.renderer.blueprint.BlueprintPreviewMesh;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 校验打印模型网格与蓝图预览网格向光影/Iris 扩展顶点格式写入时，每个顶点均完整填充
 * Position / Color / UV0 / Overlay(UV1) / Light(UV2) / Normal，避免 BufferBuilder.endLastVertex 报错。
 */
class PrintedModelVertexCompatTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class StrictIrisLikeVertexConsumer implements VertexConsumer {
        int completedVertices = 0;
        private boolean building = false;
        private boolean hasColor;
        private boolean hasUv0;
        private boolean hasUv1;
        private boolean hasUv2;
        private boolean hasNormal;
        private float lastNx, lastNy, lastNz;

        private void finishPendingVertex() {
            if (!building) return;
            assertTrue(hasColor, "Missing Color element");
            assertTrue(hasUv0, "Missing UV0 element");
            assertTrue(hasUv1, "Missing UV1(Overlay) element");
            assertTrue(hasUv2, "Missing UV2(Light) element");
            assertTrue(hasNormal, "Missing Normal element");
            float lenSq = lastNx * lastNx + lastNy * lastNy + lastNz * lastNz;
            assertTrue(lenSq > 0.9f && lenSq < 1.1f, "Normal should be normalized, got lenSq=" + lenSq);
            completedVertices++;
            building = false;
        }

        void finishAll() {
            finishPendingVertex();
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            finishPendingVertex();
            building = true;
            hasColor = false;
            hasUv0 = false;
            hasUv1 = false;
            hasUv2 = false;
            hasNormal = false;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            hasColor = true;
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            hasColor = true;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            hasUv0 = true;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            hasUv1 = true;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            hasUv2 = true;
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            hasNormal = true;
            lastNx = x;
            lastNy = y;
            lastNz = z;
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }

    private static BakedQuad makeDummyQuad(Direction dir) {
        var matInfo = new BakedQuad.MaterialInfo(null, ChunkSectionLayer.SOLID, null, null, null, -1, null, 0);
        return new BakedQuad(
                new Vector3f(0, 0, 0),
                new Vector3f(1, 0, 0),
                new Vector3f(1, 1, 0),
                new Vector3f(0, 1, 0),
                0L, 0L, 0L, 0L,
                dir,
                matInfo
        );
    }

    @Test
    @DisplayName("PrintedModelChunkedMesh.QuadBatch.writeTo 必须对每个顶点完整写入 Normal 与 Overlay")
    void testPrintedModelQuadBatchWritesAllIrisRequiredElements() throws Exception {
        PrintedModelChunkedMesh.QuadBatch batch = new PrintedModelChunkedMesh.QuadBatch();

        Method addBaked = PrintedModelChunkedMesh.QuadBatch.class.getDeclaredMethod(
                "addScaledBakedQuad", float.class, float.class, float.class, float.class,
                BakedQuad.class, QuadInstance.class, int.class);
        addBaked.setAccessible(true);
        addBaked.invoke(batch, 0f, 0f, 0f, 1f, makeDummyQuad(Direction.UP), new QuadInstance(), 0);

        Method addFluid = PrintedModelChunkedMesh.QuadBatch.class.getDeclaredMethod(
                "addFluidQuad", float[].class, float[].class, float[].class, float[].class, float[].class,
                int[].class, float.class, float.class, float.class, boolean.class);
        addFluid.setAccessible(true);
        float[] ones = {0f, 1f, 1f, 0f};
        int[] cols = {-1, -1, -1, -1};
        addFluid.invoke(batch, ones, ones, ones, ones, ones, cols, 0f, 1f, 0f, false);

        PoseStack poseStack = new PoseStack();
        StrictIrisLikeVertexConsumer vc = new StrictIrisLikeVertexConsumer();
        batch.writeTo(poseStack.last(), vc, 0x00F000F0);
        vc.finishAll();

        assertEquals(8, vc.completedVertices);
    }

    @Test
    @DisplayName("BlueprintPreviewMesh.LayerBatch.writeTo 必须对每个顶点完整写入 Normal 与 Overlay")
    void testBlueprintPreviewLayerBatchWritesAllIrisRequiredElements() throws Exception {
        BlueprintPreviewMesh.LayerBatch batch = new BlueprintPreviewMesh.LayerBatch();

        Method addBaked = BlueprintPreviewMesh.LayerBatch.class.getDeclaredMethod(
                "addBakedQuad", float.class, float.class, float.class,
                BakedQuad.class, QuadInstance.class, net.minecraft.world.level.block.Block.class, int.class, int.class);
        addBaked.setAccessible(true);
        addBaked.invoke(batch, 0f, 0f, 0f, makeDummyQuad(Direction.NORTH), new QuadInstance(), Blocks.STONE, -1, -1);

        Method addFluid = BlueprintPreviewMesh.LayerBatch.class.getDeclaredMethod(
                "addFluidQuad", float[].class, float[].class, float[].class, float[].class, float[].class,
                int[].class, int[].class, float.class, float.class, float.class, net.minecraft.world.level.block.Block.class);
        addFluid.setAccessible(true);
        float[] ones = {0f, 1f, 1f, 0f};
        int[] cols = {-1, -1, -1, -1};
        int[] lights = {0x00F000F0, 0x00F000F0, 0x00F000F0, 0x00F000F0};
        addFluid.invoke(batch, ones, ones, ones, ones, ones, cols, lights, 0f, 0f, 1f, Blocks.WATER);

        PoseStack poseStack = new PoseStack();
        StrictIrisLikeVertexConsumer vc = new StrictIrisLikeVertexConsumer();
        batch.writeTo(poseStack.last(), vc, null, null, true, false);
        vc.finishAll();

        assertEquals(8, vc.completedVertices);
    }
}
