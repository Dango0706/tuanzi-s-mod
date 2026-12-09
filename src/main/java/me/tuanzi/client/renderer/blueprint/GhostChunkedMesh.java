package me.tuanzi.client.renderer.blueprint;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import me.tuanzi.block.ColorBlock;
import me.tuanzi.client.canvas.ColorBlockGreedyMesher;
import me.tuanzi.client.compat.RenderModCompat;
import me.tuanzi.client.renderer.GhostSubmitNodeCollector;
import me.tuanzi.client.renderer.PrintedModelBlockEntityRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 世界蓝图虚影 16³ 分块网格管理器：
 * 1) 使用不开启逐帧排序（无 .sortOnUpload()）的 ITEM_TRANSLUCENT RenderType，兼容 Iris 光影与 Sodium；
 * 2) 事件驱动按需标脏（仅在激活/切层/变换/世界方块变化时重建受影响子块）；
 * 3) 对子块内 ColorBlock 联同跨子块邻居壳执行贪婪合批与邻接剔除，大幅降低半透明 Overdraw；
 * 4) 按距离、视锥与 Sodium 遮挡剔除后，将全部可见虚影面与错位红框各自合批提交。
 */
@Environment(EnvType.CLIENT)
public final class GhostChunkedMesh {

    public static final int SUBCHUNK_SIZE = 16;
    public static final double GHOST_MAX_RENDER_DISTANCE = 96.0;
    private static final double DIRTY_REBUILD_MARGIN_DISTANCE = 112.0;
    private static final float GHOST_ALPHA = 0.4F;
    private static final int GHOST_ALPHA_BYTE = Math.round(255.0f * GHOST_ALPHA);
    private static final int MISMATCH_LINE_COLOR = 0xFFFF3333;
    private static final float MISMATCH_LINE_WIDTH = 2.5F;
    private static final int MIN_DIRTY_REBUILDS_PER_FRAME = 4;
    private static final long REBUILD_TIME_BUDGET_NANOS = 4_000_000L;
    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

    private static volatile @Nullable RenderType ghostTranslucentNoSortType;

    public record GhostCell(int rx, int ry, int rz, BlockState state) {
    }

    private record SpecialModelEntry(int rx, int ry, int rz, BlockModelRenderState renderState) {
    }

    private final int width;
    private final int height;
    private final int length;
    private final Long2ObjectMap<BlockState> targetStates;
    private final Long2ObjectMap<CompoundTag> teNbtMap;
    private final Long2ObjectMap<SubChunkBucket> buckets = new Long2ObjectOpenHashMap<>();
    private final LongSet dirtyBucketKeys = new LongOpenHashSet();
    private final Map<BlockState, BlockModelRenderState> specialStateCache = new HashMap<>();

    public GhostChunkedMesh(
            int width,
            int height,
            int length,
            List<GhostCell> cells,
            Long2ObjectMap<CompoundTag> teNbtMap
    ) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.length = Math.max(1, length);
        this.targetStates = new Long2ObjectOpenHashMap<>(cells != null ? cells.size() : 0);
        this.teNbtMap = teNbtMap != null ? teNbtMap : new Long2ObjectOpenHashMap<>();

        if (cells != null) {
            for (GhostCell cell : cells) {
                if (cell.state() == null || cell.state().isAir()) {
                    continue;
                }
                this.targetStates.put(packLocalPos(cell.rx(), cell.ry(), cell.rz()), cell.state());
                long scKey = packSubChunk(cell.rx() >> 4, cell.ry() >> 4, cell.rz() >> 4);
                SubChunkBucket bucket = this.buckets.get(scKey);
                if (bucket == null) {
                    bucket = new SubChunkBucket(cell.rx() >> 4, cell.ry() >> 4, cell.rz() >> 4);
                    this.buckets.put(scKey, bucket);
                }
                bucket.cells.add(cell);
            }
        }
        markAllDirty();
    }

    public static RenderType getGhostTranslucentNoSortType() {
        RenderType type = ghostTranslucentNoSortType;
        if (type == null) {
            RenderSetup setup = RenderSetup.builder(RenderPipelines.ITEM_TRANSLUCENT)
                    .setOitPipelines(RenderPipelines.OIT_ITEM)
                    .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                    .useLightmap()
                    .useOverlay()
                    .createRenderSetup();
            type = RenderType.create("tuanzis_mod_ghost_translucent", setup);
            ghostTranslucentNoSortType = type;
        }
        return type;
    }

    public int getTotalBlockCount() {
        return targetStates.size();
    }

    public boolean isEmpty() {
        return targetStates.isEmpty();
    }

    public void markAllDirty() {
        dirtyBucketKeys.clear();
        for (Long2ObjectMap.Entry<SubChunkBucket> entry : buckets.long2ObjectEntrySet()) {
            entry.getValue().dirty = true;
            dirtyBucketKeys.add(entry.getLongKey());
        }
    }

    public void markWorldBlockDirty(int worldX, int worldY, int worldZ, int rootX, int rootY, int rootZ) {
        int rx = worldX - rootX;
        int ry = worldY - rootY;
        int rz = worldZ - rootZ;
        List<Long> affected = computeAffectedSubChunksForLocalBlock(rx, ry, rz, width, height, length);
        for (long key : affected) {
            SubChunkBucket bucket = buckets.get(key);
            if (bucket != null) {
                bucket.dirty = true;
                dirtyBucketKeys.add(key);
            }
        }
    }

    public void markWorldChunkDirty(int chunkMinX, int chunkMinZ, int rootX, int rootY, int rootZ) {
        int localMinX = chunkMinX - rootX - 1;
        int localMaxX = chunkMinX + 16 - rootX;
        int localMinZ = chunkMinZ - rootZ - 1;
        int localMaxZ = chunkMinZ + 16 - rootZ;
        if (localMaxX < 0 || localMinX >= width || localMaxZ < 0 || localMinZ >= length) {
            return;
        }
        int minScx = Math.max(0, localMinX >> 4);
        int maxScx = Math.min((width - 1) >> 4, localMaxX >> 4);
        int minScz = Math.max(0, localMinZ >> 4);
        int maxScz = Math.min((length - 1) >> 4, localMaxZ >> 4);
        int maxScy = (height - 1) >> 4;
        for (int scy = 0; scy <= maxScy; scy++) {
            for (int scz = minScz; scz <= maxScz; scz++) {
                for (int scx = minScx; scx <= maxScx; scx++) {
                    long key = packSubChunk(scx, scy, scz);
                    SubChunkBucket bucket = buckets.get(key);
                    if (bucket != null) {
                        bucket.dirty = true;
                        dirtyBucketKeys.add(key);
                    }
                }
            }
        }
    }

    /**
     * 更新与渲染全部可见的蓝图子块（先在时间预算内重建最近脏子块，再批量绘制所有可见几何体与红框）。
     */
    public void render(
            Minecraft mc,
            ClientLevel level,
            Vec3 camPos,
            @Nullable Frustum frustum,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int rootX, int rootY, int rootZ,
            int maxLayer, boolean singleLayerMode, boolean smartAssistance
    ) {
        if (buckets.isEmpty()) {
            return;
        }

        // 1. 若有脏子块，在距离边限与视锥范围内按距相机最近优先重建（受 4ms 时间预算与最低 4 块数量保障）
        if (!dirtyBucketKeys.isEmpty()) {
            rebuildVisibleDirtySubChunks(
                    mc, level, camPos, frustum,
                    rootX, rootY, rootZ,
                    maxLayer, singleLayerMode, smartAssistance
            );
        }

        // 2. 收集全部当前可见的非空子块
        List<SubChunkBucket> visibleBuckets = new ArrayList<>();
        boolean hasSpecialModels = false;
        boolean hasAnyQuads = false;
        boolean hasAnyMismatches = false;

        for (SubChunkBucket bucket : buckets.values()) {
            AABB worldBounds = bucket.worldBounds(rootX, rootY, rootZ);
            if (!isSubChunkWithinRenderDistance(worldBounds, camPos, GHOST_MAX_RENDER_DISTANCE)) {
                continue;
            }
            if (frustum != null && !frustum.isVisible(worldBounds)) {
                continue;
            }
            if (!RenderModCompat.isBoxVisibleInSodium(worldBounds)) {
                continue;
            }
            if (bucket.ghostQuads.quadCount > 0) {
                hasAnyQuads = true;
            }
            if (!bucket.mismatchLocalPositions.isEmpty()) {
                hasAnyMismatches = true;
            }
            if (!bucket.specialModels.isEmpty()) {
                hasSpecialModels = true;
            }
            if (bucket.ghostQuads.quadCount > 0 || !bucket.mismatchLocalPositions.isEmpty() || !bucket.specialModels.isEmpty()) {
                visibleBuckets.add(bucket);
            }
        }

        if (visibleBuckets.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(rootX - camPos.x, rootY - camPos.y, rootZ - camPos.z);

        if (hasAnyQuads) {
            collector.submitCustomGeometry(poseStack, getGhostTranslucentNoSortType(), (pose, vc) -> {
                for (SubChunkBucket bucket : visibleBuckets) {
                    if (bucket.ghostQuads.quadCount > 0) {
                        bucket.ghostQuads.writeTo(pose, vc);
                    }
                }
            });
        }

        if (hasAnyMismatches) {
            collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, vc) -> {
                for (SubChunkBucket bucket : visibleBuckets) {
                    if (!bucket.mismatchLocalPositions.isEmpty()) {
                        emitMismatchOutlines(pose, vc, bucket.mismatchLocalPositions);
                    }
                }
            });
        }

        if (hasSpecialModels) {
            GhostSubmitNodeCollector ghostCollector = new GhostSubmitNodeCollector(collector, GHOST_ALPHA);
            for (SubChunkBucket bucket : visibleBuckets) {
                for (SpecialModelEntry special : bucket.specialModels) {
                    poseStack.pushPose();
                    poseStack.translate(special.rx(), special.ry(), special.rz());
                    special.renderState().submit(poseStack, ghostCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
                    poseStack.popPose();
                }
            }
        }

        poseStack.popPose();
    }

    private void rebuildVisibleDirtySubChunks(
            Minecraft mc,
            ClientLevel level,
            Vec3 camPos,
            @Nullable Frustum frustum,
            int rootX, int rootY, int rootZ,
            int maxLayer, boolean singleLayerMode, boolean smartAssistance
    ) {
        record DirtyCandidate(long key, SubChunkBucket bucket, double distSqr) {
        }

        List<DirtyCandidate> candidates = new ArrayList<>();
        for (long key : dirtyBucketKeys) {
            SubChunkBucket bucket = buckets.get(key);
            if (bucket == null || !bucket.dirty) {
                continue;
            }
            AABB worldBounds = bucket.worldBounds(rootX, rootY, rootZ);
            double distSqr = PrintedModelBlockEntityRenderer.computeDistanceToBoundsSqr(camPos, worldBounds);
            if (distSqr > DIRTY_REBUILD_MARGIN_DISTANCE * DIRTY_REBUILD_MARGIN_DISTANCE) {
                continue;
            }
            if (frustum != null && !frustum.isVisible(worldBounds)) {
                continue;
            }
            candidates.add(new DirtyCandidate(key, bucket, distSqr));
        }

        if (candidates.isEmpty()) {
            return;
        }

        candidates.sort(Comparator.comparingDouble(DirtyCandidate::distSqr));

        GhostRenderLevel ghostLevel = new GhostRenderLevel(width, height, length, targetStates, teNbtMap, level);
        ghostLevel.configureFrameContext(rootX, rootY, rootZ, maxLayer, singleLayerMode, smartAssistance);
        ModelBlockRenderer blockRenderer = new ModelBlockRenderer(false, true, mc.getBlockColors());
        FluidRenderer fluidRenderer = new FluidRenderer(mc.getModelManager().getFluidStateModelSet());
        var modelManager = mc.getModelManager();

        long startNanos = System.nanoTime();
        int rebuilt = 0;
        for (DirtyCandidate cand : candidates) {
            if (rebuilt >= MIN_DIRTY_REBUILDS_PER_FRAME
                    && (System.nanoTime() - startNanos) >= REBUILD_TIME_BUDGET_NANOS) {
                break;
            }
            rebuildSingleSubChunk(
                    cand.bucket(),
                    ghostLevel,
                    level,
                    blockRenderer,
                    fluidRenderer,
                    modelManager,
                    rootX, rootY, rootZ,
                    maxLayer, singleLayerMode, smartAssistance
            );
            cand.bucket().dirty = false;
            dirtyBucketKeys.remove(cand.key());
            rebuilt++;
        }
    }

    private void rebuildSingleSubChunk(
            SubChunkBucket bucket,
            GhostRenderLevel ghostLevel,
            ClientLevel level,
            ModelBlockRenderer blockRenderer,
            FluidRenderer fluidRenderer,
            net.minecraft.client.resources.model.ModelManager modelManager,
            int rootX, int rootY, int rootZ,
            int maxLayer, boolean singleLayerMode, boolean smartAssistance
    ) {
        var stateModelSet = modelManager.getBlockStateModelSet();
        var blockModelSet = modelManager.getBlockModelSet();
        bucket.ghostQuads.clear();
        bucket.mismatchLocalPositions.clear();
        bucket.specialModels.clear();

        List<GhostCell> pendingNonColor = new ArrayList<>();
        List<ColorBlockGreedyMesher.VoxelCell> greedyCells = new ArrayList<>();
        BlockState firstColorBlockState = null;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (GhostCell cell : bucket.cells) {
            int rx = cell.rx();
            int ry = cell.ry();
            int rz = cell.rz();
            if (!shouldRenderLayer(ry, maxLayer, singleLayerMode)) {
                continue;
            }
            if (smartAssistance) {
                mpos.set(rootX + rx, rootY + ry, rootZ + rz);
                BlockState worldState = level.getBlockState(mpos);
                if (worldState.equals(cell.state())) {
                    continue;
                }
                if (!worldState.isAir()) {
                    bucket.mismatchLocalPositions.add(packLocalPos(rx, ry, rz));
                    continue;
                }
            }

            BlockState state = cell.state();
            if (state.getBlock() instanceof ColorBlock) {
                if (firstColorBlockState == null) {
                    firstColorBlockState = state;
                }
                CompoundTag teNbt = teNbtMap.get(packLocalPos(rx, ry, rz));
                int rgb = teNbt != null ? (teNbt.getIntOr("Color", 0xFFFFFF) & 0xFFFFFF) : 0xFFFFFF;
                greedyCells.add(new ColorBlockGreedyMesher.VoxelCell(rx, ry, rz, true, true, rgb, false));
                if (rx < minX) minX = rx;
                if (ry < minY) minY = ry;
                if (rz < minZ) minZ = rz;
                if (rx > maxX) maxX = rx;
                if (ry > maxY) maxY = ry;
                if (rz > maxZ) maxZ = rz;
            } else {
                pendingNonColor.add(cell);
                if (state.isSolidRender()) {
                    greedyCells.add(new ColorBlockGreedyMesher.VoxelCell(rx, ry, rz, false, true, 0, false));
                }
            }
        }

        // 若本子块含 ColorBlock，收集跨子块邻接边界上的 PENDING_GHOST 实心块以消除子块交界内面
        if (firstColorBlockState != null && minX <= maxX) {
            LongSet alreadyInList = new LongOpenHashSet(greedyCells.size());
            for (ColorBlockGreedyMesher.VoxelCell vc : greedyCells) {
                alreadyInList.add(packLocalPos(vc.x(), vc.y(), vc.z()));
            }
            for (int y = Math.max(0, minY - 1); y <= Math.min(height - 1, maxY + 1); y++) {
                for (int z = Math.max(0, minZ - 1); z <= Math.min(length - 1, maxZ + 1); z++) {
                    for (int x = Math.max(0, minX - 1); x <= Math.min(width - 1, maxX + 1); x++) {
                        boolean onShell = x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ;
                        if (!onShell) continue;
                        long key = packLocalPos(x, y, z);
                        if (alreadyInList.contains(key)) continue;
                        BlockState neighbor = ghostLevel.getPendingGhostState(x, y, z);
                        if (neighbor != null && (neighbor.getBlock() instanceof ColorBlock || neighbor.isSolidRender())) {
                            greedyCells.add(new ColorBlockGreedyMesher.VoxelCell(x, y, z, false, true, 0, false));
                        }
                    }
                }
            }
            TextureAtlasSprite sprite = stateModelSet.get(firstColorBlockState).particleMaterial().sprite();
            float u0 = sprite.getU0();
            float u1 = sprite.getU1();
            float v0 = sprite.getV0();
            float v1 = sprite.getV1();
            List<ColorBlockGreedyMesher.GreedyQuad> merged = ColorBlockGreedyMesher.merge(greedyCells);
            for (ColorBlockGreedyMesher.GreedyQuad q : merged) {
                bucket.ghostQuads.addGreedyColorQuad(q, u0, u1, v0, v1);
            }
        }

        if (!pendingNonColor.isEmpty()) {
            int[] emittedCounter = new int[1];
            BlockQuadOutput quadOutput = (qx, qy, qz, quad, instance) -> {
                emittedCounter[0]++;
                bucket.ghostQuads.addBakedQuad(qx, qy, qz, quad, instance);
            };
            FluidCollector fluidCollector = new FluidCollector(bucket.ghostQuads);

            for (GhostCell cell : pendingNonColor) {
                int rx = cell.rx();
                int ry = cell.ry();
                int rz = cell.rz();
                BlockState state = cell.state();
                mpos.set(rx, ry, rz);
                emittedCounter[0] = 0;

                FluidState fluidState = state.getFluidState();
                if (!fluidState.isEmpty()) {
                    fluidCollector.beginBlock(rx, ry, rz);
                    fluidRenderer.tesselate(ghostLevel, mpos, fluidCollector, state, fluidState);
                    emittedCounter[0]++;
                }
                if (!(state.getBlock() instanceof LiquidBlock)) {
                    BlockStateModel model = stateModelSet.get(state);
                    blockRenderer.tesselateBlock(
                            quadOutput,
                            (float) rx,
                            (float) ry,
                            (float) rz,
                            ghostLevel,
                            mpos,
                            state,
                            model,
                            state.getSeed(mpos)
                    );
                }
                if (emittedCounter[0] == 0 && !(state.getBlock() instanceof LiquidBlock)) {
                    BlockModelRenderState specialRs = specialStateCache.computeIfAbsent(state, st -> {
                        BlockModelRenderState rs = new BlockModelRenderState();
                        blockModelSet.get(st).update(rs, st, DISPLAY_CONTEXT, 42L);
                        rs.blockLightCoords = LightCoordsUtil.FULL_BRIGHT;
                        return rs;
                    });
                    if (!specialRs.isEmpty()) {
                        bucket.specialModels.add(new SpecialModelEntry(rx, ry, rz, specialRs));
                    }
                }
            }
        }
    }

    private static void emitMismatchOutlines(PoseStack.Pose pose, VertexConsumer vc, LongList packedCoords) {
        for (int i = 0; i < packedCoords.size(); i++) {
            long packed = packedCoords.getLong(i);
            float x0 = unpackLocalX(packed);
            float y0 = unpackLocalY(packed);
            float z0 = unpackLocalZ(packed);
            float x1 = x0 + 1.0f;
            float y1 = y0 + 1.0f;
            float z1 = z0 + 1.0f;

            // 底面 4 条边
            emitLineEdge(pose, vc, x0, y0, z0, x1, y0, z0, 1.0f, 0.0f, 0.0f);
            emitLineEdge(pose, vc, x1, y0, z0, x1, y0, z1, 0.0f, 0.0f, 1.0f);
            emitLineEdge(pose, vc, x1, y0, z1, x0, y0, z1, -1.0f, 0.0f, 0.0f);
            emitLineEdge(pose, vc, x0, y0, z1, x0, y0, z0, 0.0f, 0.0f, -1.0f);
            // 顶面 4 条边
            emitLineEdge(pose, vc, x0, y1, z0, x1, y1, z0, 1.0f, 0.0f, 0.0f);
            emitLineEdge(pose, vc, x1, y1, z0, x1, y1, z1, 0.0f, 0.0f, 1.0f);
            emitLineEdge(pose, vc, x1, y1, z1, x0, y1, z1, -1.0f, 0.0f, 0.0f);
            emitLineEdge(pose, vc, x0, y1, z1, x0, y1, z0, 0.0f, 0.0f, -1.0f);
            // 4 条竖边
            emitLineEdge(pose, vc, x0, y0, z0, x0, y1, z0, 0.0f, 1.0f, 0.0f);
            emitLineEdge(pose, vc, x1, y0, z0, x1, y1, z0, 0.0f, 1.0f, 0.0f);
            emitLineEdge(pose, vc, x1, y0, z1, x1, y1, z1, 0.0f, 1.0f, 0.0f);
            emitLineEdge(pose, vc, x0, y0, z1, x0, y1, z1, 0.0f, 1.0f, 0.0f);
        }
    }

    private static void emitLineEdge(
            PoseStack.Pose pose, VertexConsumer vc,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float nx, float ny, float nz
    ) {
        vc.addVertex(pose, x1, y1, z1).setColor(MISMATCH_LINE_COLOR).setNormal(pose, nx, ny, nz).setLineWidth(MISMATCH_LINE_WIDTH);
        vc.addVertex(pose, x2, y2, z2).setColor(MISMATCH_LINE_COLOR).setNormal(pose, nx, ny, nz).setLineWidth(MISMATCH_LINE_WIDTH);
    }

    // ---------- 静态纯逻辑辅助函数（含单元测试直接验证接口） ----------

    public static boolean shouldRenderLayer(int y, int maxLayer, boolean singleLayerMode) {
        return singleLayerMode ? (y == maxLayer) : (y <= maxLayer);
    }

    public static boolean isSubChunkWithinRenderDistance(AABB worldBounds, Vec3 camPos, double maxDist) {
        return PrintedModelBlockEntityRenderer.computeDistanceToBoundsSqr(camPos, worldBounds) <= maxDist * maxDist;
    }

    /**
     * 计算当蓝图局部坐标系下某一方块发生变更时，所有受影响的子块 key（含 0/15 跨子块邻接扩散）。
     */
    public static List<Long> computeAffectedSubChunksForLocalBlock(
            int rx, int ry, int rz,
            int width, int height, int length
    ) {
        if (rx < -1 || ry < -1 || rz < -1 || rx > width || ry > height || rz > length) {
            return List.of();
        }
        int scx = Math.floorDiv(rx, SUBCHUNK_SIZE);
        int scy = Math.floorDiv(ry, SUBCHUNK_SIZE);
        int scz = Math.floorDiv(rz, SUBCHUNK_SIZE);
        int maxScx = (Math.max(1, width) - 1) >> 4;
        int maxScy = (Math.max(1, height) - 1) >> 4;
        int maxScz = (Math.max(1, length) - 1) >> 4;

        List<Long> result = new ArrayList<>(4);
        if (scx >= 0 && scx <= maxScx && scy >= 0 && scy <= maxScy && scz >= 0 && scz <= maxScz) {
            result.add(packSubChunk(scx, scy, scz));
        }

        int lx = Math.floorMod(rx, SUBCHUNK_SIZE);
        int ly = Math.floorMod(ry, SUBCHUNK_SIZE);
        int lz = Math.floorMod(rz, SUBCHUNK_SIZE);

        if (lx == 0 && scx - 1 >= 0 && scy >= 0 && scy <= maxScy && scz >= 0 && scz <= maxScz) {
            result.add(packSubChunk(scx - 1, scy, scz));
        } else if (lx == 15 && scx + 1 <= maxScx && scy >= 0 && scy <= maxScy && scz >= 0 && scz <= maxScz) {
            result.add(packSubChunk(scx + 1, scy, scz));
        }

        if (ly == 0 && scy - 1 >= 0 && scx >= 0 && scx <= maxScx && scz >= 0 && scz <= maxScz) {
            result.add(packSubChunk(scx, scy - 1, scz));
        } else if (ly == 15 && scy + 1 <= maxScy && scx >= 0 && scx <= maxScx && scz >= 0 && scz <= maxScz) {
            result.add(packSubChunk(scx, scy + 1, scz));
        }

        if (lz == 0 && scz - 1 >= 0 && scx >= 0 && scx <= maxScx && scy >= 0 && scy <= maxScy) {
            result.add(packSubChunk(scx, scy, scz - 1));
        } else if (lz == 15 && scz + 1 <= maxScz && scx >= 0 && scx <= maxScx && scy >= 0 && scy <= maxScy) {
            result.add(packSubChunk(scx, scy, scz + 1));
        }

        return result;
    }

    public static long packLocalPos(int x, int y, int z) {
        return (((long) y & 0xFFFFFL) << 40) | (((long) z & 0xFFFFFL) << 20) | ((long) x & 0xFFFFFL);
    }

    public static int unpackLocalX(long packed) {
        return (int) (packed & 0xFFFFFL);
    }

    public static int unpackLocalY(long packed) {
        return (int) ((packed >>> 40) & 0xFFFFFL);
    }

    public static int unpackLocalZ(long packed) {
        return (int) ((packed >>> 20) & 0xFFFFFL);
    }

    public static long packSubChunk(int scx, int scy, int scz) {
        return (((long) scy & 0xFFFFFL) << 40) | (((long) scz & 0xFFFFFL) << 20) | ((long) scx & 0xFFFFFL);
    }

    private static final class SubChunkBucket {
        final int scx;
        final int scy;
        final int scz;
        final AABB localBounds;
        final List<GhostCell> cells = new ArrayList<>();
        final GhostQuadBatch ghostQuads = new GhostQuadBatch();
        final LongList mismatchLocalPositions = new LongArrayList();
        final List<SpecialModelEntry> specialModels = new ArrayList<>();
        boolean dirty = true;

        SubChunkBucket(int scx, int scy, int scz) {
            this.scx = scx;
            this.scy = scy;
            this.scz = scz;
            int x0 = scx << 4;
            int y0 = scy << 4;
            int z0 = scz << 4;
            this.localBounds = new AABB(x0, y0, z0, x0 + SUBCHUNK_SIZE, y0 + SUBCHUNK_SIZE, z0 + SUBCHUNK_SIZE);
        }

        AABB worldBounds(int rootX, int rootY, int rootZ) {
            return localBounds.move(rootX, rootY, rootZ);
        }
    }

    private static final class GhostQuadBatch {
        private static final int INITIAL_QUADS = 32;
        private float[] xyz = new float[INITIAL_QUADS * 12];
        private float[] uv = new float[INITIAL_QUADS * 8];
        private float[] normals = new float[INITIAL_QUADS * 3];
        private int[] colors = new int[INITIAL_QUADS * 4];
        int quadCount = 0;

        void clear() {
            quadCount = 0;
        }

        private void ensureCapacity() {
            if (quadCount < normals.length / 3) return;
            int newCap = (normals.length / 3) * 2;
            xyz = Arrays.copyOf(xyz, newCap * 12);
            uv = Arrays.copyOf(uv, newCap * 8);
            normals = Arrays.copyOf(normals, newCap * 3);
            colors = Arrays.copyOf(colors, newCap * 4);
        }

        void addGreedyColorQuad(ColorBlockGreedyMesher.GreedyQuad q, float u0, float u1, float v0, float v1) {
            ensureCapacity();
            int qi = quadCount++;
            Direction face = q.face();
            Vector3fc n = face.getUnitVec3f();
            normals[qi * 3] = n.x();
            normals[qi * 3 + 1] = n.y();
            normals[qi * 3 + 2] = n.z();

            float shade = CardinalLighting.DEFAULT.byFace(face);
            int rgb = q.colorRgb();
            int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * shade));
            int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * shade));
            int b = Math.min(255, Math.round((rgb & 0xFF) * shade));
            int argb = ARGB.color(GHOST_ALPHA_BYTE, r, g, b);

            int basePos = qi * 12;
            int baseUv = qi * 8;
            int baseCol = qi * 4;
            float x0, x1, y0, y1, z0, z1;
            switch (face) {
                case UP -> {
                    x0 = q.minU(); x1 = q.minU() + q.sizeU();
                    y1 = q.sliceCoord() + 1.0f;
                    z0 = q.minV(); z1 = q.minV() + q.sizeV();
                    setPos(basePos, 0, x0, y1, z0);
                    setPos(basePos, 1, x0, y1, z1);
                    setPos(basePos, 2, x1, y1, z1);
                    setPos(basePos, 3, x1, y1, z0);
                }
                case DOWN -> {
                    x0 = q.minU(); x1 = q.minU() + q.sizeU();
                    y0 = q.sliceCoord();
                    z0 = q.minV(); z1 = q.minV() + q.sizeV();
                    setPos(basePos, 0, x0, y0, z1);
                    setPos(basePos, 1, x0, y0, z0);
                    setPos(basePos, 2, x1, y0, z0);
                    setPos(basePos, 3, x1, y0, z1);
                }
                case NORTH -> {
                    x0 = q.minU(); x1 = q.minU() + q.sizeU();
                    y0 = q.minV(); y1 = q.minV() + q.sizeV();
                    z0 = q.sliceCoord();
                    setPos(basePos, 0, x1, y1, z0);
                    setPos(basePos, 1, x1, y0, z0);
                    setPos(basePos, 2, x0, y0, z0);
                    setPos(basePos, 3, x0, y1, z0);
                }
                case SOUTH -> {
                    x0 = q.minU(); x1 = q.minU() + q.sizeU();
                    y0 = q.minV(); y1 = q.minV() + q.sizeV();
                    z1 = q.sliceCoord() + 1.0f;
                    setPos(basePos, 0, x0, y1, z1);
                    setPos(basePos, 1, x0, y0, z1);
                    setPos(basePos, 2, x1, y0, z1);
                    setPos(basePos, 3, x1, y1, z1);
                }
                case WEST -> {
                    x0 = q.sliceCoord();
                    y0 = q.minV(); y1 = q.minV() + q.sizeV();
                    z0 = q.minU(); z1 = q.minU() + q.sizeU();
                    setPos(basePos, 0, x0, y1, z0);
                    setPos(basePos, 1, x0, y0, z0);
                    setPos(basePos, 2, x0, y0, z1);
                    setPos(basePos, 3, x0, y1, z1);
                }
                case EAST -> {
                    x1 = q.sliceCoord() + 1.0f;
                    y0 = q.minV(); y1 = q.minV() + q.sizeV();
                    z0 = q.minU(); z1 = q.minU() + q.sizeU();
                    setPos(basePos, 0, x1, y1, z1);
                    setPos(basePos, 1, x1, y0, z1);
                    setPos(basePos, 2, x1, y0, z0);
                    setPos(basePos, 3, x1, y1, z0);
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

        private void setPos(int basePos, int v, float x, float y, float z) {
            xyz[basePos + v * 3] = x;
            xyz[basePos + v * 3 + 1] = y;
            xyz[basePos + v * 3 + 2] = z;
        }

        void addBakedQuad(float ox, float oy, float oz, BakedQuad quad, QuadInstance instance) {
            ensureCapacity();
            int qi = quadCount++;
            Vector3fc n = quad.direction().getUnitVec3f();
            normals[qi * 3] = n.x();
            normals[qi * 3 + 1] = n.y();
            normals[qi * 3 + 2] = n.z();

            int basePos = qi * 12;
            int baseUv = qi * 8;
            int baseCol = qi * 4;
            boolean sourceTranslucent = quad.materialInfo().layer() == ChunkSectionLayer.TRANSLUCENT;
            for (int v = 0; v < 4; v++) {
                Vector3fc p = quad.position(v);
                long packedUv = quad.packedUV(v);
                xyz[basePos + v * 3] = p.x() + ox;
                xyz[basePos + v * 3 + 1] = p.y() + oy;
                xyz[basePos + v * 3 + 2] = p.z() + oz;
                uv[baseUv + v * 2] = UVPair.unpackU(packedUv);
                uv[baseUv + v * 2 + 1] = UVPair.unpackV(packedUv);

                int rawColor = instance.getColor(v);
                int origAlpha = sourceTranslucent ? ARGB.alpha(rawColor) : 255;
                int a = Math.clamp(Math.round(origAlpha * GHOST_ALPHA), 1, 255);
                colors[baseCol + v] = ARGB.color(a, ARGB.red(rawColor), ARGB.green(rawColor), ARGB.blue(rawColor));
            }
        }

        void addFluidQuad(float[] qX, float[] qY, float[] qZ, float[] qU, float[] qV, int[] qCol, float nx, float ny, float nz) {
            ensureCapacity();
            int qi = quadCount++;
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
                int raw = qCol[v];
                int a = Math.clamp(Math.round(ARGB.alpha(raw) * GHOST_ALPHA), 1, 255);
                colors[baseCol + v] = ARGB.color(a, ARGB.red(raw), ARGB.green(raw), ARGB.blue(raw));
            }
        }

        void writeTo(PoseStack.Pose pose, VertexConsumer vc) {
            Matrix4f mat = pose.pose();
            if (isPureTranslation(mat)) {
                float ox = mat.m30();
                float oy = mat.m31();
                float oz = mat.m32();
                for (int i = 0; i < quadCount; i++) {
                    int basePos = i * 12;
                    int baseUv = i * 8;
                    int baseCol = i * 4;
                    float nx = normals[i * 3];
                    float ny = normals[i * 3 + 1];
                    float nz = normals[i * 3 + 2];
                    for (int v = 0; v < 4; v++) {
                        vc.addVertex(
                                xyz[basePos + v * 3] + ox,
                                xyz[basePos + v * 3 + 1] + oy,
                                xyz[basePos + v * 3 + 2] + oz,
                                colors[baseCol + v],
                                uv[baseUv + v * 2],
                                uv[baseUv + v * 2 + 1],
                                OverlayTexture.NO_OVERLAY,
                                LightCoordsUtil.FULL_BRIGHT,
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
                            LightCoordsUtil.FULL_BRIGHT,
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

    private static final class FluidCollector implements FluidRenderer.Output {
        private final GhostQuadBatch targetBatch;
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
                    targetBatch.addFluidQuad(qX, qY, qZ, qU, qV, qCol, qNx, qNy, qNz);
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
                    targetBatch.addFluidQuad(qX, qY, qZ, qU, qV, qCol, qNx, qNy, qNz);
                    vertexIndex = 0;
                }
                return this;
            }

            @Override
            public VertexConsumer setLineWidth(float width) {
                return this;
            }
        };

        FluidCollector(GhostQuadBatch targetBatch) {
            this.targetBatch = targetBatch;
        }

        void beginBlock(int x, int y, int z) {
            this.chunkBaseX = x & ~15;
            this.chunkBaseY = y & ~15;
            this.chunkBaseZ = z & ~15;
            this.vertexIndex = 0;
        }

        @Override
        public VertexConsumer getBuilder(ChunkSectionLayer layer) {
            this.vertexIndex = 0;
            return consumer;
        }
    }
}
