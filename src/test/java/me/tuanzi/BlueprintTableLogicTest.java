package me.tuanzi;

import io.netty.buffer.Unpooled;
import me.tuanzi.block.entity.BlueprintTableBlockEntity;
import me.tuanzi.client.gui.screens.inventory.BlueprintTableScreen;
import me.tuanzi.network.BlueprintTableImportPacket;
import me.tuanzi.world.inventory.BlueprintTableMenu;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

public class BlueprintTableLogicTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("测试蓝图桌 ContainerData 32位坐标编解码（含超出 short 范围的正负大坐标）")
    void testBlueprintTablePosSyncWithoutShortTruncation() {
        BlockPos[] testPositions = {
                new BlockPos(0, 64, 0),
                new BlockPos(45000, 128, -98765),
                new BlockPos(-123456, -32, 300000),
                new BlockPos(Integer.MAX_VALUE, 319, Integer.MIN_VALUE)
        };

        for (BlockPos expected : testPositions) {
            ContainerData serverData = new ContainerData() {
                @Override
                public int get(int index) {
                    return switch (index) {
                        case 0 -> expected.getX() & 0xFFFF;
                        case 1 -> expected.getX() >>> 16;
                        case 2 -> expected.getY() & 0xFFFF;
                        case 3 -> expected.getY() >>> 16;
                        case 4 -> expected.getZ() & 0xFFFF;
                        case 5 -> expected.getZ() >>> 16;
                        default -> 0;
                    };
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return 6;
                }
            };

            // 模拟 ClientboundContainerSetDataPacket 的 writeShort -> readShort 截断符号扩展传输
            SimpleContainerData clientData = new SimpleContainerData(6);
            for (int i = 0; i < 6; i++) {
                short wireVal = (short) serverData.get(i);
                clientData.set(i, wireVal);
            }

            BlockPos reconstructed = new BlockPos(
                    BlueprintTableMenu.reconstructInt(clientData.get(0), clientData.get(1)),
                    BlueprintTableMenu.reconstructInt(clientData.get(2), clientData.get(3)),
                    BlueprintTableMenu.reconstructInt(clientData.get(4), clientData.get(5))
            );
            Assertions.assertEquals(expected, reconstructed, "坐标还原失败: " + expected);
        }
    }

    @Test
    @DisplayName("测试蓝图桌导入数据包 GZIP 压缩编解码往返与大蓝图容量")
    void testBlueprintTableImportPacketRoundTrip() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", 48);
        tag.putInt("Height", 32);
        tag.putInt("Length", 48);
        ListTag palette = new ListTag();
        palette.add(StringTag.valueOf("minecraft:air"));
        palette.add(StringTag.valueOf("minecraft:stone_bricks"));
        tag.put("Palette", palette);

        int[] blocks = new int[48 * 32 * 48];
        Arrays.fill(blocks, 1);
        tag.putIntArray("Blocks", blocks);

        BlockPos pos = new BlockPos(45000, 80, -45000);
        BlueprintTableImportPacket original = new BlueprintTableImportPacket(pos, tag);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        BlueprintTableImportPacket.CODEC.encode(buf, original);
        int compressedBytes = buf.readableBytes();
        // 48*32*48*4 = 294,912 字节原始 int[]，压缩后应远小于 32KB
        Assertions.assertTrue(compressedBytes < 16384, "期望压缩后体积远小于 16KB，实际=" + compressedBytes);

        BlueprintTableImportPacket decoded = BlueprintTableImportPacket.CODEC.decode(buf);
        Assertions.assertEquals(pos, decoded.tablePos());
        Assertions.assertFalse(decoded.updateExportSlot());
        Assertions.assertEquals(48, decoded.blueprintData().getIntOr("Width", 0));
        Assertions.assertEquals(32, decoded.blueprintData().getIntOr("Height", 0));
        Assertions.assertEquals(48, decoded.blueprintData().getIntOr("Length", 0));
        Assertions.assertArrayEquals(blocks, decoded.blueprintData().getIntArray("Blocks").orElse(new int[0]));
        buf.release();

        // 验证 updateExportSlot = true 分支编解码
        BlueprintTableImportPacket slotUpdatePkt = new BlueprintTableImportPacket(pos, tag, true);
        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        BlueprintTableImportPacket.CODEC.encode(buf2, slotUpdatePkt);
        BlueprintTableImportPacket decoded2 = BlueprintTableImportPacket.CODEC.decode(buf2);
        Assertions.assertTrue(decoded2.updateExportSlot());
        Assertions.assertEquals(pos, decoded2.tablePos());
        buf2.release();
    }

    @Test
    @DisplayName("测试蓝图桌界面在不同屏幕分辨率下的自适应居中与防越界布局")
    void testBlueprintTableAdaptiveLayout() {
        int[][] screenSizes = {
                {640, 360}, // 1080p GUI Scale 3
                {480, 270}, // 1080p GUI Scale 4
                {427, 240}, // 720p GUI Scale 3
                {320, 180}, // 720p GUI Scale 4（过去左侧面板会超出左边界）
                {256, 180}  // 极窄窗口
        };

        for (int[] size : screenSizes) {
            int sw = size[0];
            int sh = size[1];
            BlueprintTableScreen.TableLayout layout = BlueprintTableScreen.computeLayout(sw, sh, 176, 166);
            int leftPanelX = layout.leftPos() - layout.panelWidth();
            int rightEdge = layout.leftPos() + 176;

            Assertions.assertTrue(leftPanelX >= 0, "左侧面板不能溢出左边界: screenW=" + sw + ", leftPanelX=" + leftPanelX);
            Assertions.assertTrue(rightEdge <= sw, "主 GUI 不能溢出右边界: screenW=" + sw + ", rightEdge=" + rightEdge);
            Assertions.assertTrue(layout.panelWidth() >= 48 && layout.panelWidth() <= BlueprintTableScreen.DEFAULT_PANEL_WIDTH,
                    "面板宽度应在合理范围: " + layout.panelWidth());
        }
    }
}
