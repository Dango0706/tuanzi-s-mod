package me.tuanzi.client;

import me.tuanzi.client.renderer.blueprint.GhostChunkedMesh;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GhostChunkedLogicTest {

    @Test
    @DisplayName("切层模式过滤（累积层 vs 单层模式）准确")
    void layerSlicingFilterWorks() {
        assertTrue(GhostChunkedMesh.shouldRenderLayer(0, 3, false));
        assertTrue(GhostChunkedMesh.shouldRenderLayer(3, 3, false));
        assertFalse(GhostChunkedMesh.shouldRenderLayer(4, 3, false));

        assertFalse(GhostChunkedMesh.shouldRenderLayer(2, 3, true));
        assertTrue(GhostChunkedMesh.shouldRenderLayer(3, 3, true));
        assertFalse(GhostChunkedMesh.shouldRenderLayer(4, 3, true));
    }

    @Test
    @DisplayName("局部方块更新在子块内部仅标脏 1 个子块，在 0/15 边界自动扩散至邻子块且不越界")
    void dirtyPropagationAcrossSubChunkBoundaries() {
        // 内部方块：仅自身子块 (1, 0, 1)
        List<Long> interior = GhostChunkedMesh.computeAffectedSubChunksForLocalBlock(20, 5, 20, 64, 32, 64);
        assertEquals(List.of(GhostChunkedMesh.packSubChunk(1, 0, 1)), interior);

        // X=16 边界（lx=0）与 Z=31 边界（lz=15）：自身 (1,0,1) + 西邻 (0,0,1) + 南邻 (1,0,2)
        List<Long> border = GhostChunkedMesh.computeAffectedSubChunksForLocalBlock(16, 5, 31, 64, 32, 64);
        assertEquals(3, border.size());
        assertTrue(border.contains(GhostChunkedMesh.packSubChunk(1, 0, 1)));
        assertTrue(border.contains(GhostChunkedMesh.packSubChunk(0, 0, 1)));
        assertTrue(border.contains(GhostChunkedMesh.packSubChunk(1, 0, 2)));

        // 结构原点 (0,0,0) 不产生负数越界子块，仅返回 (0,0,0)
        List<Long> origin = GhostChunkedMesh.computeAffectedSubChunksForLocalBlock(0, 0, 0, 64, 32, 64);
        assertEquals(List.of(GhostChunkedMesh.packSubChunk(0, 0, 0)), origin);

        // 完全处于结构包络外的世界更新直接忽略
        List<Long> outside = GhostChunkedMesh.computeAffectedSubChunksForLocalBlock(-5, 0, 0, 64, 32, 64);
        assertTrue(outside.isEmpty());
    }

    @Test
    @DisplayName("子块 96 格渲染距离裁剪基于子块 AABB 表面最近距离")
    void subChunkDistanceCulling() {
        AABB chunkBounds = new AABB(0, 0, 0, 16, 16, 16);
        assertTrue(GhostChunkedMesh.isSubChunkWithinRenderDistance(chunkBounds, new Vec3(112.0, 8.0, 8.0), 96.0));
        assertFalse(GhostChunkedMesh.isSubChunkWithinRenderDistance(chunkBounds, new Vec3(112.5, 8.0, 8.0), 96.0));
    }
}
