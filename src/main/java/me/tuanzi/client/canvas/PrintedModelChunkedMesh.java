package me.tuanzi.client.canvas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import me.tuanzi.block.ColorBlock;
import me.tuanzi.block.PrintedModelMountMode;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 打印模型 16³ 分块静态烘焙网格与远距 4× 降采样 LOD 网格：
 * - 对 ColorBlock 满方纯色体素执行 6 向 2D 贪婪合批，其余方块保留原版 BakedQuad 1:1 映射
 * - 预计算各图层（全细节 / LOD）非空标记，避免提交空图层 DrawCall
 * - 按姿态（scale / facing / mountMode / roll / useLod）LRU 缓存预变换顶点与法线，逐帧仅做平移动态偏移
 */
@Environment(EnvType.CLIENT)
public final class PrintedModelChunkedMesh {
    public static final int SUBCHUNK_SIZE = 16;
    private static final int MAX_TRANSFORM_CACHE_ENTRIES = 8;

    public final int sizeX;
    public final int sizeY;
    public final int sizeZ;
    public final CanvasType canvasType;

    public final List<SubChunkMesh> subChunks = new ArrayList<>();
    public final SubChunkMesh lodMesh = new SubChunkMesh();

    private boolean hasSolidFull;
    private boolean hasCutoutFull;
    private boolean hasTranslucentFull;
    private boolean hasSolidLod;
    private boolean hasCutoutLod;
    private boolean hasTranslucentLod;

    private final Map<TransformKey, TransformedSet> transformedCache = new LinkedHashMap<>(
            MAX_TRANSFORM_CACHE_ENTRIES, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<TransformKey, TransformedSet> eldest) {
            return size() > MAX_TRANSFORM_CACHE_ENTRIES;
        }
    };

    private PrintedModelChunkedMesh(int sizeX, int sizeY, int sizeZ, CanvasType canvasType) {
        this.sizeX = Math.max(1, sizeX);
        this.sizeY = Math.max(1, sizeY);
        this.sizeZ = Math.max(1, sizeZ);
        this.canvasType = canvasType != null ? canvasType : CanvasType.FLAT_2D;
    }

    public static PrintedModelChunkedMesh build(Minecraft mc, CanvasVoxelData data) {
        if (data == null || data.getNonEmptyCount() == 0) {
            return new PrintedModelChunkedMesh(16, 1, 16, CanvasType.FLAT_2D);
        }
        PrintedModelChunkedMesh result = new PrintedModelChunkedMesh(
                data.getSizeX(),
                data.getSizeY(),
                data.getSizeZ(),
                data.getType()
        );

        List<CanvasPaletteEntry> paletteEntries = data.getPalette();
        BlockState[] resolvedPalette = new BlockState[paletteEntries.size()];
        BlockState firstColorBlockState = null;
        for (int i = 0; i < paletteEntries.size(); i++) {
            BlockState resolved = paletteEntries.get(i).resolveBlockState();
            resolvedPalette[i] = resolved;
            if (firstColorBlockState == null && resolved != null && resolved.getBlock() instanceof ColorBlock) {
                firstColorBlockState = resolved;
            }
        }

        CanvasVoxelRenderLevel renderLevel = new CanvasVoxelRenderLevel(data, resolvedPalette);
        ModelBlockRenderer blockRenderer = new ModelBlockRenderer(false, true, mc.getBlockColors());
        FluidRenderer fluidRenderer = new FluidRenderer(mc.getModelManager().getFluidStateModelSet());
        var stateModelSet = mc.getModelManager().getBlockStateModelSet();

        Map<Long, SubChunkMesh> chunkMap = new HashMap<>();
        SubChunkMesh[] activeSubChunk = new SubChunkMesh[1];
        int[] currentLightEmission = new int[1];

        BlockQuadOutput quadOutput = (qx, qy, qz, quad, instance) -> {
            SubChunkMesh chunk = activeSubChunk[0];
            if (chunk == null) return;
            QuadBatch batch = chunk.batchFor(quad.materialInfo().layer());
            batch.addBakedQuad(qx, qy, qz, quad, instance, currentLightEmission[0]);
        };

        FluidCollector fluidCollector = new FluidCollector(activeSubChunk);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        for (Int2IntMap.Entry entry : data.getVoxelMap().int2IntEntrySet()) {
            int packed = entry.getIntKey();
            int pIdx = entry.getIntValue();
            if (pIdx < 0 || pIdx >= resolvedPalette.length) {
                continue;
            }
            BlockState state = resolvedPalette[pIdx];
            if (state == null || state.isAir() || state.getBlock() instanceof ColorBlock) {
                continue;
            }
            int x = CanvasVoxelData.unpackX(packed);
            int y = CanvasVoxelData.unpackY(packed);
            int z = CanvasVoxelData.unpackZ(packed);
            mpos.set(x, y, z);

            long chunkKey = (((long) (x >> 4) & 0xFFL) << 16)
                    | (((long) (y >> 4) & 0xFFL) << 8)
                    | ((long) (z >> 4) & 0xFFL);
            SubChunkMesh chunk = chunkMap.computeIfAbsent(chunkKey, k -> new SubChunkMesh());
            activeSubChunk[0] = chunk;
            currentLightEmission[0] = state.getLightEmission();

            FluidState fluidState = state.getFluidState();
            if (!fluidState.isEmpty()) {
                fluidCollector.beginBlock(x, y, z);
                fluidRenderer.tesselate(renderLevel, mpos, fluidCollector, state, fluidState);
            }
            if (!(state.getBlock() instanceof LiquidBlock)) {
                BlockStateModel model = stateModelSet.get(state);
                blockRenderer.tesselateBlock(
                        quadOutput,
                        (float) x,
                        (float) y,
                        (float) z,
                        renderLevel,
                        mpos,
                        state,
                        model,
                        state.getSeed(mpos)
                );
            }
        }

        if (firstColorBlockState != null) {
            TextureAtlasSprite colorSprite = stateModelSet.get(firstColorBlockState).particleMaterial().sprite();
            float u0 = colorSprite.getU0();
            float u1 = colorSprite.getU1();
            float v0 = colorSprite.getV0();
            float v1 = colorSprite.getV1();
            List<ColorBlockGreedyMesher.GreedyQuad> greedyQuads = ColorBlockGreedyMesher.buildFromCanvasVoxels(
                    data, resolvedPalette, 0, 0, 0, data.getSizeX(), data.getSizeY(), data.getSizeZ());
            if (!greedyQuads.isEmpty()) {
                SubChunkMesh greedyChunk = chunkMap.computeIfAbsent(0L, k -> new SubChunkMesh());
                for (ColorBlockGreedyMesher.GreedyQuad q : greedyQuads) {
                    greedyChunk.solid.addGreedyColorQuad(q, 1.0f, 1.0f, 1.0f, u0, u1, v0, v1);
                }
            }
        }

        result.subChunks.addAll(chunkMap.values());
        buildLodMesh(mc, data, firstColorBlockState, result.lodMesh);
        result.computeLayerFlags();
        return result;
    }

    private static void buildLodMesh(
            Minecraft mc,
            CanvasVoxelData data,
            @Nullable BlockState firstColorBlockState,
            SubChunkMesh lodTarget
    ) {
        int step = (Math.max(data.getSizeX(), data.getSizeZ()) <= 16) ? 2 : 4;
        int lx = Math.max(1, (data.getSizeX() + step - 1) / step);
        int ly = data.getType() == CanvasType.FLAT_2D ? 1 : Math.max(1, (data.getSizeY() + step - 1) / step);
        int lz = Math.max(1, (data.getSizeZ() + step - 1) / step);

        CanvasVoxelData lodData = new CanvasVoxelData(lx, ly, lz, data.getType());
        for (Int2IntMap.Entry entry : data.getVoxelMap().int2IntEntrySet()) {
            int packed = entry.getIntKey();
            int pIdx = entry.getIntValue();
            if (pIdx < 0 || pIdx >= data.getPalette().size()) continue;
            int dx = CanvasVoxelData.unpackX(packed) / step;
            int dy = data.getType() == CanvasType.FLAT_2D ? 0 : (CanvasVoxelData.unpackY(packed) / step);
            int dz = CanvasVoxelData.unpackZ(packed) / step;
            if (lodData.getPaletteIndex(dx, dy, dz) < 0) {
                lodData.setVoxel(dx, dy, dz, data.getPalette().get(pIdx));
            }
        }

        BlockState[] lodPalette = new BlockState[lodData.getPalette().size()];
        for (int i = 0; i < lodPalette.length; i++) {
            BlockState resolved = lodData.getPalette().get(i).resolveBlockState();
            lodPalette[i] = resolved;
            if (firstColorBlockState == null && resolved != null && resolved.getBlock() instanceof ColorBlock) {
                firstColorBlockState = resolved;
            }
        }
        CanvasVoxelRenderLevel lodLevel = new CanvasVoxelRenderLevel(lodData, lodPalette);
        ModelBlockRenderer blockRenderer = new ModelBlockRenderer(false, true, mc.getBlockColors());
        var stateModelSet = mc.getModelManager().getBlockStateModelSet();

        int[] curEmit = new int[1];
        BlockQuadOutput lodOut = (qx, qy, qz, quad, instance) -> {
            QuadBatch batch = lodTarget.batchFor(quad.materialInfo().layer());
            batch.addScaledBakedQuad(qx * step, qy * step, qz * step, step, quad, instance, curEmit[0]);
        };

        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (Int2IntMap.Entry entry : lodData.getVoxelMap().int2IntEntrySet()) {
            int packed = entry.getIntKey();
            int pIdx = entry.getIntValue();
            if (pIdx < 0 || pIdx >= lodPalette.length) continue;
            BlockState state = lodPalette[pIdx];
            if (state == null || state.isAir() || state.getBlock() instanceof ColorBlock) continue;
            int x = CanvasVoxelData.unpackX(packed);
            int y = CanvasVoxelData.unpackY(packed);
            int z = CanvasVoxelData.unpackZ(packed);
            mpos.set(x, y, z);
            curEmit[0] = state.getLightEmission();
            BlockStateModel model = stateModelSet.get(state);
            blockRenderer.tesselateBlock(lodOut, (float) x, (float) y, (float) z, lodLevel, mpos, state, model, state.getSeed(mpos));
        }

        if (firstColorBlockState != null) {
            TextureAtlasSprite colorSprite = stateModelSet.get(firstColorBlockState).particleMaterial().sprite();
            float u0 = colorSprite.getU0();
            float u1 = colorSprite.getU1();
            float v0 = colorSprite.getV0();
            float v1 = colorSprite.getV1();
            float scaleY = data.getType() == CanvasType.FLAT_2D ? 1.0f : (float) step;
            List<ColorBlockGreedyMesher.GreedyQuad> greedyQuads = ColorBlockGreedyMesher.buildFromCanvasVoxels(
                    lodData, lodPalette, 0, 0, 0, lx, ly, lz);
            for (ColorBlockGreedyMesher.GreedyQuad q : greedyQuads) {
                lodTarget.solid.addGreedyColorQuad(q, (float) step, scaleY, (float) step, u0, u1, v0, v1);
            }
        }
    }

    private void computeLayerFlags() {
        hasSolidFull = false;
        hasCutoutFull = false;
        hasTranslucentFull = false;
        for (SubChunkMesh c : subChunks) {
            if (c.solid.quadCount > 0) hasSolidFull = true;
            if (c.cutout.quadCount > 0) hasCutoutFull = true;
            if (c.translucent.quadCount > 0) hasTranslucentFull = true;
        }
        hasSolidLod = lodMesh.solid.quadCount > 0;
        hasCutoutLod = lodMesh.cutout.quadCount > 0;
        hasTranslucentLod = lodMesh.translucent.quadCount > 0;
    }

    public boolean hasSolid() {
        return hasSolidFull;
    }

    public boolean hasCutout() {
        return hasCutoutFull;
    }

    public boolean hasTranslucent() {
        return hasTranslucentFull;
    }

    public boolean hasLayer(ChunkSectionLayer layer, boolean useLod) {
        return switch (layer) {
            case SOLID -> useLod ? hasSolidLod : hasSolidFull;
            case CUTOUT -> useLod ? hasCutoutLod : hasCutoutFull;
            case TRANSLUCENT -> useLod ? hasTranslucentLod : hasTranslucentFull;
        };
    }

    public void emitLayer(ChunkSectionLayer layer, PoseStack.Pose pose, VertexConsumer vc, int worldLight, boolean useLod) {
        if (useLod) {
            lodMesh.batchFor(layer).writeTo(pose, vc, worldLight);
            return;
        }
        for (SubChunkMesh chunk : subChunks) {
            chunk.batchFor(layer).writeTo(pose, vc, worldLight);
        }
    }

    /**
     * 使用按模型本地变换预烘焙的 {@link TransformedSet} 直接输出顶点，在主渲染通道下避免逐帧逐面矩阵乘法。
     */
    public void emitTransformedLayer(
            TransformKey key,
            ChunkSectionLayer layer,
            PoseStack.Pose pose,
            VertexConsumer vc,
            int worldLight
    ) {
        TransformedSet set = getOrCreateTransformedSet(key);
        TransformedLayer tLayer = set.layerFor(layer);
        if (tLayer != null) {
            tLayer.writeTo(pose, vc, worldLight);
        }
    }

    private TransformedSet getOrCreateTransformedSet(TransformKey key) {
        synchronized (transformedCache) {
            TransformedSet existing = transformedCache.get(key);
            if (existing != null) {
                return existing;
            }
        }
        PoseStack localPose = new PoseStack();
        applyModelTransform(localPose, sizeX, sizeY, sizeZ, key.printScale(), canvasType,
                key.facing(), key.mountMode(), key.roll());
        PoseStack.Pose pose = localPose.last();

        TransformedLayer solid = buildTransformedLayer(ChunkSectionLayer.SOLID, key.useLod(), pose);
        TransformedLayer cutout = buildTransformedLayer(ChunkSectionLayer.CUTOUT, key.useLod(), pose);
        TransformedLayer translucent = buildTransformedLayer(ChunkSectionLayer.TRANSLUCENT, key.useLod(), pose);
        TransformedSet built = new TransformedSet(solid, cutout, translucent);

        synchronized (transformedCache) {
            TransformedSet raced = transformedCache.get(key);
            if (raced != null) {
                return raced;
            }
            transformedCache.put(key, built);
        }
        return built;
    }

    private @Nullable TransformedLayer buildTransformedLayer(ChunkSectionLayer layer, boolean useLod, PoseStack.Pose localPose) {
        if (!hasLayer(layer, useLod)) {
            return null;
        }
        if (useLod) {
            QuadBatch batch = lodMesh.batchFor(layer);
            if (batch.quadCount == 0) {
                return null;
            }
            return TransformedLayer.fromBatches(List.of(batch), batch.quadCount, localPose);
        }
        int totalQuads = 0;
        List<QuadBatch> nonEmpty = new ArrayList<>(subChunks.size());
        for (SubChunkMesh chunk : subChunks) {
            QuadBatch batch = chunk.batchFor(layer);
            if (batch.quadCount > 0) {
                nonEmpty.add(batch);
                totalQuads += batch.quadCount;
            }
        }
        if (totalQuads == 0) {
            return null;
        }
        return TransformedLayer.fromBatches(nonEmpty, totalQuads, localPose);
    }

    public static void applyModelTransform(
            PoseStack poseStack,
            int sizeX,
            int sizeY,
            int sizeZ,
            int printScale,
            CanvasType canvasType,
            Direction facing,
            PrintedModelMountMode mountMode,
            int roll
    ) {
        float scale = Math.max(1, printScale);
        boolean is2d = canvasType != CanvasType.VOXEL_3D;
        float sx = scale / Math.max(1, sizeX);
        float sy = is2d ? (1.0f / 16.0f) : (scale / Math.max(1, sizeY));
        float sz = scale / Math.max(1, sizeZ);

        if (is2d && mountMode == PrintedModelMountMode.WALL) {
            switch (facing) {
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
                }
            }
            int normRoll = roll & 3;
            if (normRoll != 0) {
                float half = scale * 0.5f;
                poseStack.translate(half, half, 0.0f);
                poseStack.rotate(Axis.ZP.rotationDegrees(-90.0f * normRoll));
                poseStack.translate(-half, -half, 0.0f);
            }
            poseStack.rotate(Axis.ZP.rotationDegrees(90.0f));
            poseStack.rotate(Axis.XP.rotationDegrees(90.0f));
            poseStack.scale(sx, sy, sz);
            return;
        }

        switch (facing) {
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
            }
        }
        if (is2d && mountMode == PrintedModelMountMode.CEILING) {
            poseStack.translate(0.0f, 15.0f / 16.0f, 0.0f);
        }
        poseStack.scale(sx, sy, sz);
    }

    public record TransformKey(
            int printScale,
            Direction facing,
            PrintedModelMountMode mountMode,
            int roll,
            boolean useLod
    ) {
    }

    private record TransformedSet(
            @Nullable TransformedLayer solid,
            @Nullable TransformedLayer cutout,
            @Nullable TransformedLayer translucent
    ) {
        private @Nullable TransformedLayer layerFor(ChunkSectionLayer layer) {
            return switch (layer) {
                case SOLID -> solid;
                case CUTOUT -> cutout;
                case TRANSLUCENT -> translucent;
            };
        }
    }

    private static final class TransformedLayer {
        private final int quadCount;
        private final float[] tx;
        private final float[] tNormals;
        private final float[] uv;
        private final int[] colors;
        private final boolean[] emissive;

        private TransformedLayer(int quadCount, float[] tx, float[] tNormals, float[] uv, int[] colors, boolean[] emissive) {
            this.quadCount = quadCount;
            this.tx = tx;
            this.tNormals = tNormals;
            this.uv = uv;
            this.colors = colors;
            this.emissive = emissive;
        }

        private static TransformedLayer fromBatches(List<QuadBatch> batches, int totalQuads, PoseStack.Pose localPose) {
            float[] tx = new float[totalQuads * 12];
            float[] tNormals = new float[totalQuads * 3];
            float[] uv = new float[totalQuads * 8];
            int[] colors = new int[totalQuads * 4];
            boolean[] emissive = new boolean[totalQuads];

            Matrix4f mat = localPose.pose();
            Vector3f posTmp = new Vector3f();
            Vector3f normTmp = new Vector3f();

            int qOffset = 0;
            for (QuadBatch batch : batches) {
                int count = batch.quadCount;
                System.arraycopy(batch.uv, 0, uv, qOffset * 8, count * 8);
                System.arraycopy(batch.colors, 0, colors, qOffset * 4, count * 4);
                System.arraycopy(batch.emissive, 0, emissive, qOffset, count);

                for (int i = 0; i < count; i++) {
                    int dstQuad = qOffset + i;
                    localPose.transformNormal(batch.normals[i * 3], batch.normals[i * 3 + 1], batch.normals[i * 3 + 2], normTmp);
                    if (normTmp.lengthSquared() > 1e-6f) {
                        normTmp.normalize();
                    } else {
                        normTmp.set(0.0f, 1.0f, 0.0f);
                    }
                    tNormals[dstQuad * 3] = normTmp.x;
                    tNormals[dstQuad * 3 + 1] = normTmp.y;
                    tNormals[dstQuad * 3 + 2] = normTmp.z;

                    int srcBasePos = i * 12;
                    int dstBasePos = dstQuad * 12;
                    for (int v = 0; v < 4; v++) {
                        mat.transformPosition(
                                batch.xyz[srcBasePos + v * 3],
                                batch.xyz[srcBasePos + v * 3 + 1],
                                batch.xyz[srcBasePos + v * 3 + 2],
                                posTmp
                        );
                        tx[dstBasePos + v * 3] = posTmp.x;
                        tx[dstBasePos + v * 3 + 1] = posTmp.y;
                        tx[dstBasePos + v * 3 + 2] = posTmp.z;
                    }
                }
                qOffset += count;
            }
            return new TransformedLayer(totalQuads, tx, tNormals, uv, colors, emissive);
        }

        private void writeTo(PoseStack.Pose pose, VertexConsumer vc, int worldLight) {
            Matrix4f mat = pose.pose();
            if (isPureTranslation(mat)) {
                float ox = mat.m30();
                float oy = mat.m31();
                float oz = mat.m32();
                for (int i = 0; i < quadCount; i++) {
                    int basePos = i * 12;
                    int baseUv = i * 8;
                    int baseCol = i * 4;
                    int light = emissive[i] ? LightCoordsUtil.FULL_BRIGHT : worldLight;
                    float nx = tNormals[i * 3];
                    float ny = tNormals[i * 3 + 1];
                    float nz = tNormals[i * 3 + 2];
                    for (int v = 0; v < 4; v++) {
                        vc.addVertex(
                                tx[basePos + v * 3] + ox,
                                tx[basePos + v * 3 + 1] + oy,
                                tx[basePos + v * 3 + 2] + oz,
                                colors[baseCol + v],
                                uv[baseUv + v * 2],
                                uv[baseUv + v * 2 + 1],
                                OverlayTexture.NO_OVERLAY,
                                light,
                                nx,
                                ny,
                                nz
                        );
                    }
                }
                return;
            }

            Vector3f posTmp = new Vector3f();
            Vector3f normTmp = new Vector3f();
            for (int i = 0; i < quadCount; i++) {
                int basePos = i * 12;
                int baseUv = i * 8;
                int baseCol = i * 4;
                int light = emissive[i] ? LightCoordsUtil.FULL_BRIGHT : worldLight;
                pose.transformNormal(tNormals[i * 3], tNormals[i * 3 + 1], tNormals[i * 3 + 2], normTmp);
                if (normTmp.lengthSquared() > 1e-6f) {
                    normTmp.normalize();
                } else {
                    normTmp.set(0.0f, 1.0f, 0.0f);
                }
                for (int v = 0; v < 4; v++) {
                    mat.transformPosition(
                            tx[basePos + v * 3],
                            tx[basePos + v * 3 + 1],
                            tx[basePos + v * 3 + 2],
                            posTmp
                    );
                    vc.addVertex(
                            posTmp.x,
                            posTmp.y,
                            posTmp.z,
                            colors[baseCol + v],
                            uv[baseUv + v * 2],
                            uv[baseUv + v * 2 + 1],
                            OverlayTexture.NO_OVERLAY,
                            light,
                            normTmp.x,
                            normTmp.y,
                            normTmp.z
                    );
                }
            }
        }

        private static boolean isPureTranslation(Matrix4f m) {
            return Math.abs(m.m00() - 1.0f) < 1e-6f
                    && Math.abs(m.m11() - 1.0f) < 1e-6f
                    && Math.abs(m.m22() - 1.0f) < 1e-6f
                    && Math.abs(m.m33() - 1.0f) < 1e-6f
                    && Math.abs(m.m01()) < 1e-6f && Math.abs(m.m02()) < 1e-6f && Math.abs(m.m03()) < 1e-6f
                    && Math.abs(m.m10()) < 1e-6f && Math.abs(m.m12()) < 1e-6f && Math.abs(m.m13()) < 1e-6f
                    && Math.abs(m.m20()) < 1e-6f && Math.abs(m.m21()) < 1e-6f && Math.abs(m.m23()) < 1e-6f;
        }
    }

    public static final class SubChunkMesh {
        public final QuadBatch solid = new QuadBatch();
        public final QuadBatch cutout = new QuadBatch();
        public final QuadBatch translucent = new QuadBatch();

        public QuadBatch batchFor(ChunkSectionLayer layer) {
            return switch (layer) {
                case SOLID -> solid;
                case CUTOUT -> cutout;
                case TRANSLUCENT -> translucent;
            };
        }
    }

    public static final class QuadBatch {
        private static final int INITIAL_QUADS = 32;
        private float[] xyz = new float[INITIAL_QUADS * 12];
        private float[] uv = new float[INITIAL_QUADS * 8];
        private float[] normals = new float[INITIAL_QUADS * 3];
        private int[] colors = new int[INITIAL_QUADS * 4];
        private boolean[] emissive = new boolean[INITIAL_QUADS];
        public int quadCount = 0;

        private void ensureCapacity() {
            if (quadCount < emissive.length) return;
            int newCap = emissive.length * 2;
            xyz = Arrays.copyOf(xyz, newCap * 12);
            uv = Arrays.copyOf(uv, newCap * 8);
            normals = Arrays.copyOf(normals, newCap * 3);
            colors = Arrays.copyOf(colors, newCap * 4);
            emissive = Arrays.copyOf(emissive, newCap);
        }

        void addBakedQuad(float ox, float oy, float oz, BakedQuad quad, QuadInstance instance, int blockEmission) {
            addScaledBakedQuad(ox, oy, oz, 1.0f, quad, instance, blockEmission);
        }

        void addScaledBakedQuad(float ox, float oy, float oz, float scale, BakedQuad quad, QuadInstance instance, int blockEmission) {
            ensureCapacity();
            int qi = quadCount++;
            emissive[qi] = blockEmission > 0 || quad.materialInfo().lightEmission() > 0;
            Vector3fc n = quad.direction().getUnitVec3f();
            normals[qi * 3] = n.x();
            normals[qi * 3 + 1] = n.y();
            normals[qi * 3 + 2] = n.z();
            int basePos = qi * 12;
            int baseUv = qi * 8;
            int baseCol = qi * 4;
            for (int v = 0; v < 4; v++) {
                Vector3fc p = quad.position(v);
                long packedUv = quad.packedUV(v);
                xyz[basePos + v * 3] = p.x() * scale + ox;
                xyz[basePos + v * 3 + 1] = p.y() * scale + oy;
                xyz[basePos + v * 3 + 2] = p.z() * scale + oz;
                uv[baseUv + v * 2] = UVPair.unpackU(packedUv);
                uv[baseUv + v * 2 + 1] = UVPair.unpackV(packedUv);
                int rawColor = instance.getColor(v);
                colors[baseCol + v] = (quad.materialInfo().layer() == ChunkSectionLayer.TRANSLUCENT)
                        ? rawColor
                        : ARGB.opaque(rawColor);
            }
        }

        void addGreedyColorQuad(
                ColorBlockGreedyMesher.GreedyQuad q,
                float scaleX, float scaleY, float scaleZ,
                float u0, float u1, float v0, float v1
        ) {
            ensureCapacity();
            int qi = quadCount++;
            emissive[qi] = q.emissive();
            Direction face = q.face();
            Vector3fc n = face.getUnitVec3f();
            normals[qi * 3] = n.x();
            normals[qi * 3 + 1] = n.y();
            normals[qi * 3 + 2] = n.z();

            float shade = q.emissive() ? 1.0f : CardinalLighting.DEFAULT.byFace(face);
            int rgb = q.colorRgb();
            int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * shade));
            int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * shade));
            int b = Math.min(255, Math.round((rgb & 0xFF) * shade));
            int argb = ARGB.color(255, r, g, b);

            int basePos = qi * 12;
            int baseUv = qi * 8;
            int baseCol = qi * 4;

            float x0, x1, y0, y1, z0, z1;
            switch (face) {
                case UP -> {
                    x0 = q.minU() * scaleX; x1 = (q.minU() + q.sizeU()) * scaleX;
                    y1 = (q.sliceCoord() + 1) * scaleY;
                    z0 = q.minV() * scaleZ; z1 = (q.minV() + q.sizeV()) * scaleZ;
                    setQuadCorner(xyz, basePos, 0, x0, y1, z0);
                    setQuadCorner(xyz, basePos, 1, x0, y1, z1);
                    setQuadCorner(xyz, basePos, 2, x1, y1, z1);
                    setQuadCorner(xyz, basePos, 3, x1, y1, z0);
                }
                case DOWN -> {
                    x0 = q.minU() * scaleX; x1 = (q.minU() + q.sizeU()) * scaleX;
                    y0 = q.sliceCoord() * scaleY;
                    z0 = q.minV() * scaleZ; z1 = (q.minV() + q.sizeV()) * scaleZ;
                    setQuadCorner(xyz, basePos, 0, x0, y0, z1);
                    setQuadCorner(xyz, basePos, 1, x0, y0, z0);
                    setQuadCorner(xyz, basePos, 2, x1, y0, z0);
                    setQuadCorner(xyz, basePos, 3, x1, y0, z1);
                }
                case NORTH -> {
                    x0 = q.minU() * scaleX; x1 = (q.minU() + q.sizeU()) * scaleX;
                    y0 = q.minV() * scaleY; y1 = (q.minV() + q.sizeV()) * scaleY;
                    z0 = q.sliceCoord() * scaleZ;
                    setQuadCorner(xyz, basePos, 0, x1, y1, z0);
                    setQuadCorner(xyz, basePos, 1, x1, y0, z0);
                    setQuadCorner(xyz, basePos, 2, x0, y0, z0);
                    setQuadCorner(xyz, basePos, 3, x0, y1, z0);
                }
                case SOUTH -> {
                    x0 = q.minU() * scaleX; x1 = (q.minU() + q.sizeU()) * scaleX;
                    y0 = q.minV() * scaleY; y1 = (q.minV() + q.sizeV()) * scaleY;
                    z1 = (q.sliceCoord() + 1) * scaleZ;
                    setQuadCorner(xyz, basePos, 0, x0, y1, z1);
                    setQuadCorner(xyz, basePos, 1, x0, y0, z1);
                    setQuadCorner(xyz, basePos, 2, x1, y0, z1);
                    setQuadCorner(xyz, basePos, 3, x1, y1, z1);
                }
                case WEST -> {
                    x0 = q.sliceCoord() * scaleX;
                    y0 = q.minV() * scaleY; y1 = (q.minV() + q.sizeV()) * scaleY;
                    z0 = q.minU() * scaleZ; z1 = (q.minU() + q.sizeU()) * scaleZ;
                    setQuadCorner(xyz, basePos, 0, x0, y1, z0);
                    setQuadCorner(xyz, basePos, 1, x0, y0, z0);
                    setQuadCorner(xyz, basePos, 2, x0, y0, z1);
                    setQuadCorner(xyz, basePos, 3, x0, y1, z1);
                }
                case EAST -> {
                    x1 = (q.sliceCoord() + 1) * scaleX;
                    y0 = q.minV() * scaleY; y1 = (q.minV() + q.sizeV()) * scaleY;
                    z0 = q.minU() * scaleZ; z1 = (q.minU() + q.sizeU()) * scaleZ;
                    setQuadCorner(xyz, basePos, 0, x1, y1, z1);
                    setQuadCorner(xyz, basePos, 1, x1, y0, z1);
                    setQuadCorner(xyz, basePos, 2, x1, y0, z0);
                    setQuadCorner(xyz, basePos, 3, x1, y1, z0);
                }
            }
            for (int v = 0; v < 4; v++) {
                colors[baseCol + v] = argb;
            }
            uv[baseUv] = u0;     uv[baseUv + 1] = v0;
            uv[baseUv + 2] = u0; uv[baseUv + 3] = v1;
            uv[baseUv + 4] = u1; uv[baseUv + 5] = v1;
            uv[baseUv + 6] = u1; uv[baseUv + 7] = v0;
        }

        private static void setQuadCorner(float[] xyz, int basePos, int v, float x, float y, float z) {
            xyz[basePos + v * 3] = x;
            xyz[basePos + v * 3 + 1] = y;
            xyz[basePos + v * 3 + 2] = z;
        }

        void addFluidQuad(float[] qX, float[] qY, float[] qZ, float[] qU, float[] qV, int[] qCol, float nx, float ny, float nz, boolean isEmissive) {
            ensureCapacity();
            int qi = quadCount++;
            emissive[qi] = isEmissive;
            float lenSq = nx * nx + ny * ny + nz * nz;
            if (lenSq < 1e-6f) {
                normals[qi * 3] = 0.0f;
                normals[qi * 3 + 1] = 1.0f;
                normals[qi * 3 + 2] = 0.0f;
            } else {
                float invLen = (float) (1.0 / Math.sqrt(lenSq));
                normals[qi * 3] = nx * invLen;
                normals[qi * 3 + 1] = ny * invLen;
                normals[qi * 3 + 2] = nz * invLen;
            }
            int basePos = qi * 12;
            int baseUv = qi * 8;
            int baseCol = qi * 4;
            for (int v = 0; v < 4; v++) {
                xyz[basePos + v * 3] = qX[v];
                xyz[basePos + v * 3 + 1] = qY[v];
                xyz[basePos + v * 3 + 2] = qZ[v];
                uv[baseUv + v * 2] = qU[v];
                uv[baseUv + v * 2 + 1] = qV[v];
                colors[baseCol + v] = qCol[v];
            }
        }

        public void writeTo(PoseStack.Pose pose, VertexConsumer vc, int worldLight) {
            Matrix4f mat = pose.pose();
            Vector3f posTmp = new Vector3f();
            Vector3f normTmp = new Vector3f();
            for (int i = 0; i < quadCount; i++) {
                int basePos = i * 12;
                int baseUv = i * 8;
                int baseCol = i * 4;
                int light = emissive[i] ? LightCoordsUtil.FULL_BRIGHT : worldLight;
                pose.transformNormal(normals[i * 3], normals[i * 3 + 1], normals[i * 3 + 2], normTmp);
                if (normTmp.lengthSquared() > 1e-6f) {
                    normTmp.normalize();
                } else {
                    normTmp.set(0.0f, 1.0f, 0.0f);
                }
                for (int v = 0; v < 4; v++) {
                    mat.transformPosition(
                            xyz[basePos + v * 3],
                            xyz[basePos + v * 3 + 1],
                            xyz[basePos + v * 3 + 2],
                            posTmp
                    );
                    vc.addVertex(
                            posTmp.x,
                            posTmp.y,
                            posTmp.z,
                            colors[baseCol + v],
                            uv[baseUv + v * 2],
                            uv[baseUv + v * 2 + 1],
                            OverlayTexture.NO_OVERLAY,
                            light,
                            normTmp.x,
                            normTmp.y,
                            normTmp.z
                    );
                }
            }
        }
    }

    private static final class FluidCollector implements FluidRenderer.Output {
        private final SubChunkMesh[] activeSubChunk;
        private int chunkBaseX;
        private int chunkBaseY;
        private int chunkBaseZ;
        private final float[] qX = new float[4];
        private final float[] qY = new float[4];
        private final float[] qZ = new float[4];
        private final float[] qU = new float[4];
        private final float[] qV = new float[4];
        private final int[] qCol = new int[4];
        private int vertexIndex = 0;
        private QuadBatch activeBatch;

        private final VertexConsumer consumer = new VertexConsumer() {
            private float vx, vy, vz;
            private int vCol = -1;
            private float vu, vv;
            private float qNx = 0.0f, qNy = 1.0f, qNz = 0.0f;

            @Override
            public void addVertex(
                    float x, float y, float z,
                    int color, float u, float v,
                    int overlayCoords, int lightCoords,
                    float nx, float ny, float nz
            ) {
                int i = vertexIndex++;
                qX[i] = x + chunkBaseX;
                qY[i] = y + chunkBaseY;
                qZ[i] = z + chunkBaseZ;
                qU[i] = u;
                qV[i] = v;
                qCol[i] = color;
                qNx = nx;
                qNy = ny;
                qNz = nz;
                if (vertexIndex == 4) {
                    activeBatch.addFluidQuad(qX, qY, qZ, qU, qV, qCol, qNx, qNy, qNz, false);
                    vertexIndex = 0;
                }
            }

            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                vx = x;
                vy = y;
                vz = z;
                return this;
            }

            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                vCol = ARGB.color(a, r, g, b);
                return this;
            }

            @Override
            public VertexConsumer setColor(int color) {
                vCol = color;
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                vu = u;
                vv = v;
                return this;
            }

            @Override
            public VertexConsumer setUv1(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer setUv2(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer setUv3(float u, float v) {
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                int i = vertexIndex++;
                qX[i] = vx + chunkBaseX;
                qY[i] = vy + chunkBaseY;
                qZ[i] = vz + chunkBaseZ;
                qU[i] = vu;
                qV[i] = vv;
                qCol[i] = vCol;
                qNx = x;
                qNy = y;
                qNz = z;
                if (vertexIndex == 4) {
                    activeBatch.addFluidQuad(qX, qY, qZ, qU, qV, qCol, qNx, qNy, qNz, false);
                    vertexIndex = 0;
                }
                return this;
            }

            @Override
            public VertexConsumer setLineWidth(float width) {
                return this;
            }
        };

        FluidCollector(SubChunkMesh[] activeSubChunk) {
            this.activeSubChunk = activeSubChunk;
        }

        void beginBlock(int x, int y, int z) {
            this.chunkBaseX = x & ~15;
            this.chunkBaseY = y & ~15;
            this.chunkBaseZ = z & ~15;
            this.vertexIndex = 0;
        }

        @Override
        public VertexConsumer getBuilder(ChunkSectionLayer layer) {
            SubChunkMesh chunk = activeSubChunk[0];
            this.activeBatch = chunk != null ? chunk.batchFor(layer) : new QuadBatch();
            this.vertexIndex = 0;
            return consumer;
        }
    }
}
