package me.tuanzi;

import io.netty.buffer.Unpooled;
import me.tuanzi.block.cannon.BlueprintBuildPlanner;
import me.tuanzi.network.GhostPlaceStructurePacket;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class BlueprintDirectPlaceTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("测试 GhostPlaceStructurePacket CODEC 编解码往返一致（手持蓝图与携带完整蓝图数据）")
    void testGhostPlacePacketCodecRoundtrip() {
        GhostPlaceStructurePacket heldPacket = new GhostPlaceStructurePacket(
                new BlockPos(10, 64, -20),
                new BlockPos(2, -1, 3),
                3,
                true,
                true,
                new CompoundTag()
        );

        FriendlyByteBuf buf1 = new FriendlyByteBuf(Unpooled.buffer());
        GhostPlaceStructurePacket.CODEC.encode(buf1, heldPacket);
        GhostPlaceStructurePacket decoded1 = GhostPlaceStructurePacket.CODEC.decode(buf1);

        Assertions.assertEquals(heldPacket.basePos(), decoded1.basePos());
        Assertions.assertEquals(heldPacket.offset(), decoded1.offset());
        Assertions.assertEquals(heldPacket.rotation(), decoded1.rotation());
        Assertions.assertEquals(heldPacket.mirrored(), decoded1.mirrored());
        Assertions.assertTrue(decoded1.useHeldBlueprint());
        Assertions.assertTrue(decoded1.blueprintData().isEmpty());

        CompoundTag bpTag = new CompoundTag();
        bpTag.putInt("Width", 2);
        bpTag.putInt("Height", 3);
        bpTag.putInt("Length", 4);
        bpTag.putIntArray("Blocks", new int[]{0, 1, 0, 1});

        GhostPlaceStructurePacket projectedPacket = new GhostPlaceStructurePacket(
                new BlockPos(-5, 70, 12),
                BlockPos.ZERO,
                1,
                false,
                false,
                bpTag
        );

        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        GhostPlaceStructurePacket.CODEC.encode(buf2, projectedPacket);
        GhostPlaceStructurePacket decoded2 = GhostPlaceStructurePacket.CODEC.decode(buf2);

        Assertions.assertEquals(projectedPacket.basePos(), decoded2.basePos());
        Assertions.assertEquals(projectedPacket.offset(), decoded2.offset());
        Assertions.assertEquals(1, decoded2.rotation());
        Assertions.assertFalse(decoded2.mirrored());
        Assertions.assertFalse(decoded2.useHeldBlueprint());
        Assertions.assertEquals(2, decoded2.blueprintData().getIntOr("Width", 0));
        Assertions.assertEquals(3, decoded2.blueprintData().getIntOr("Height", 0));
        Assertions.assertEquals(4, decoded2.blueprintData().getIntOr("Length", 0));
    }

    @Test
    @DisplayName("FIX-28: GhostPlaceStructurePacket 支持超过 2MiB 未压缩蓝图（压缩编解码往返）")
    void testGhostPlacePacketLargePayloadRoundtrip() {
        CompoundTag bigTag = new CompoundTag();
        bigTag.putInt("Width", 128);
        bigTag.putInt("Height", 64);
        bigTag.putInt("Length", 128);
        // 700,000 ints = 2.8 MB > default NbtAccounter 2 MiB quota
        int[] blocks = new int[700_000];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = i & 7;
        }
        bigTag.putIntArray("Blocks", blocks);

        GhostPlaceStructurePacket packet = new GhostPlaceStructurePacket(
                new BlockPos(45000, 80, -45000),
                new BlockPos(1, 0, -1),
                2,
                true,
                false,
                bigTag
        );

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        GhostPlaceStructurePacket.CODEC.encode(buf, packet);
        GhostPlaceStructurePacket decoded = GhostPlaceStructurePacket.CODEC.decode(buf);
        buf.release();

        Assertions.assertEquals(packet.basePos(), decoded.basePos());
        Assertions.assertArrayEquals(blocks, decoded.blueprintData().getIntArray("Blocks").orElse(new int[0]));
    }

    @Test
    @DisplayName("测试直接放置坐标变换支持负坐标基准与旋转镜像组合")
    void testDirectPlaceTransformConsistency() {
        BlockPos base = new BlockPos(100, 64, 200);
        BlockPos offset = new BlockPos(-2, 1, 3);
        // 3x2x4 结构中局部 (0, 1, 0) 顺时针旋转 90° 后 rx = 4 - 1 - 0 = 3, rz = 0, wRot = 4
        // 再镜像后 rx = 4 - 1 - 3 = 0, rz = 0
        BlockPos worldPos = BlueprintBuildPlanner.transformLocalPos(
                0, 1, 0, 3, 4, Rotation.CLOCKWISE_90, true, base, offset
        );
        Assertions.assertEquals(new BlockPos(98, 66, 203), worldPos);
    }
}
