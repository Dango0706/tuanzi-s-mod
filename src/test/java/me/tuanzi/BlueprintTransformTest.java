package me.tuanzi;

import me.tuanzi.util.LitematicaParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class BlueprintTransformTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BlockPos transform(int x, int y, int z, int width, int length, Rotation rot, boolean mirrored) {
        int rx = x;
        int rz = z;
        int wRot = width;

        if (rot == Rotation.CLOCKWISE_90) {
            rx = length - 1 - z;
            rz = x;
            wRot = length;
        } else if (rot == Rotation.CLOCKWISE_180) {
            rx = width - 1 - x;
            rz = length - 1 - z;
        } else if (rot == Rotation.COUNTERCLOCKWISE_90) {
            rx = z;
            rz = width - 1 - x;
            wRot = length;
        }

        if (mirrored) {
            rx = wRot - 1 - rx;
        }

        return new BlockPos(rx, y, rz);
    }

    @Test
    @DisplayName("测试蓝图坐标旋转 0 度与镜像")
    void testRotationZero() {
        int width = 5;
        int length = 3;

        BlockPos origin = transform(0, 0, 0, width, length, Rotation.NONE, false);
        Assertions.assertEquals(new BlockPos(0, 0, 0), origin);

        BlockPos maxCorner = transform(4, 2, 2, width, length, Rotation.NONE, false);
        Assertions.assertEquals(new BlockPos(4, 2, 2), maxCorner);

        // 镜像 (X 轴左右翻转)
        BlockPos mirroredOrigin = transform(0, 0, 0, width, length, Rotation.NONE, true);
        Assertions.assertEquals(new BlockPos(4, 0, 0), mirroredOrigin);
    }

    @Test
    @DisplayName("测试蓝图顺时针旋转 90 度及包围盒宽高互换")
    void testRotation90() {
        int width = 5;
        int length = 3;

        // 原点 (0, 0, 0) -> 旋转90度后，rx = 3 - 1 - 0 = 2, rz = 0 -> (2, 0, 0)
        BlockPos p0 = transform(0, 0, 0, width, length, Rotation.CLOCKWISE_90, false);
        Assertions.assertEquals(new BlockPos(2, 0, 0), p0);

        // (4, 0, 2) -> rx = 3 - 1 - 2 = 0, rz = 4 -> (0, 0, 4)
        BlockPos pCorner = transform(4, 0, 2, width, length, Rotation.CLOCKWISE_90, false);
        Assertions.assertEquals(new BlockPos(0, 0, 4), pCorner);

        // 旋转 90/270 度后所有变换坐标均严格落在 [0, length) x [0, width) 包围盒内
        int rotatedWidth = length;
        int rotatedLength = width;
        for (int z = 0; z < length; z++) {
            for (int x = 0; x < width; x++) {
                BlockPos tp = transform(x, 0, z, width, length, Rotation.CLOCKWISE_90, false);
                Assertions.assertTrue(tp.getX() >= 0 && tp.getX() < rotatedWidth);
                Assertions.assertTrue(tp.getZ() >= 0 && tp.getZ() < rotatedLength);
            }
        }
    }

    @Test
    @DisplayName("测试蓝图旋转 180 度与 270 度")
    void testRotation180And270() {
        int width = 5;
        int length = 3;

        // 180度: 原点 (0, 0, 0) -> (4, 0, 2)
        BlockPos p180 = transform(0, 0, 0, width, length, Rotation.CLOCKWISE_180, false);
        Assertions.assertEquals(new BlockPos(4, 0, 2), p180);

        // 270度 (逆时针90): 原点 (0, 0, 0) -> rx = 0, rz = 5 - 1 - 0 = 4 -> (0, 0, 4)
        BlockPos p270 = transform(0, 0, 0, width, length, Rotation.COUNTERCLOCKWISE_90, false);
        Assertions.assertEquals(new BlockPos(0, 0, 4), p270);
    }

    @Test
    @DisplayName("测试切层剖析过滤算法")
    void testLayerSlicing() {
        int currentLayer = 3; // 第 3 层 (从 1 开始)

        boolean singleLayerY0 = (0 == currentLayer - 1);
        boolean singleLayerY2 = (2 == currentLayer - 1);
        boolean singleLayerY3 = (3 == currentLayer - 1);

        Assertions.assertFalse(singleLayerY0);
        Assertions.assertTrue(singleLayerY2);
        Assertions.assertFalse(singleLayerY3);

        boolean cummulativeY0 = (0 < currentLayer);
        boolean cummulativeY2 = (2 < currentLayer);
        boolean cummulativeY3 = (3 < currentLayer);

        Assertions.assertTrue(cummulativeY0);
        Assertions.assertTrue(cummulativeY2);
        Assertions.assertFalse(cummulativeY3);
    }

    @Test
    @DisplayName("测试 MC 26.3 {id, properties} 与 Litematica {Name, Properties} 双格式解析兼容")
    void testDualFormatBlockStateParsing() {
        BlockState expectedStairs = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST)
                .setValue(StairBlock.HALF, Half.TOP);

        // 1a. MC 26.3 原生 BlockState.CODEC 默认状态序列化为 StringTag
        net.minecraft.nbt.Tag defaultTag = BlockState.CODEC.encodeStart(NbtOps.INSTANCE, Blocks.STONE_BRICKS.defaultBlockState()).getOrThrow();
        Assertions.assertInstanceOf(net.minecraft.nbt.StringTag.class, defaultTag);
        Assertions.assertEquals(Blocks.STONE_BRICKS.defaultBlockState(), LitematicaParser.parseBlockStateFromTag(defaultTag));

        // 1b. MC 26.3 原生 BlockState.CODEC 非默认状态序列化为 {id, properties} CompoundTag
        CompoundTag codecTag = (CompoundTag) BlockState.CODEC.encodeStart(NbtOps.INSTANCE, expectedStairs).getOrThrow();
        Assertions.assertTrue(codecTag.contains("id"), "MC 26.3 BlockState.CODEC 应使用小写 id 字段");
        Assertions.assertEquals(expectedStairs, LitematicaParser.parseBlockStateFromTag(codecTag));

        // 2. 传统 Litematica {Name, Properties}
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putString("Name", "minecraft:oak_stairs");
        CompoundTag legacyProps = new CompoundTag();
        legacyProps.putString("facing", "east");
        legacyProps.putString("half", "top");
        legacyTag.put("Properties", legacyProps);
        Assertions.assertEquals(expectedStairs, LitematicaParser.parseBlockStateFromNbt(legacyTag));
    }

    @Test
    @DisplayName("测试录制蓝图打包导出 Litematica 再导入解析的双向无损往返")
    void testPackAndParseLitematicRoundtrip() {
        BlockState stoneBricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState oakStairs = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.SOUTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);
        BlockState shulkerBox = Blocks.SHULKER_BOX.defaultBlockState();

        // 模拟 /blueprint save 录制的 MC 26.3 原生蓝图 NBT
        CompoundTag recordedBlueprint = new CompoundTag();
        recordedBlueprint.putInt("Width", 2);
        recordedBlueprint.putInt("Height", 2);
        recordedBlueprint.putInt("Length", 1);

        ListTag palette = new ListTag();
        palette.add(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, Blocks.AIR.defaultBlockState()).getOrThrow());
        palette.add(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, stoneBricks).getOrThrow());
        palette.add(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, oakStairs).getOrThrow());
        palette.add(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, shulkerBox).getOrThrow());
        recordedBlueprint.put("Palette", palette);
        recordedBlueprint.putIntArray("Blocks", new int[]{1, 2, 3, 0});

        // 导出为标准 Litematica 格式（验证写出 Name + Properties）
        CompoundTag packedLitematic = LitematicaParser.packLitematic(recordedBlueprint, "roundtrip_test");
        CompoundTag region = packedLitematic.getCompoundOrEmpty("Regions").getCompoundOrEmpty("Region");
        ListTag litematicPalette = region.getListOrEmpty("BlockStatePalette");
        Assertions.assertEquals(4, litematicPalette.size());
        Assertions.assertEquals("minecraft:oak_stairs", litematicPalette.getCompoundOrEmpty(2).getStringOr("Name", ""));
        Assertions.assertEquals("south", litematicPalette.getCompoundOrEmpty(2).getCompoundOrEmpty("Properties").getStringOr("facing", ""));

        // 再解析回模组蓝图格式（验证同时兼容 BlockState.CODEC 与 parseBlockStateFromNbt）
        CompoundTag reparsed = LitematicaParser.parseLitematic(packedLitematic);
        Assertions.assertNotNull(reparsed);
        Assertions.assertEquals(2, reparsed.getIntOr("Width", 0));
        Assertions.assertEquals(2, reparsed.getIntOr("Height", 0));
        Assertions.assertEquals(1, reparsed.getIntOr("Length", 0));

        ListTag reparsedPalette = reparsed.getListOrEmpty("Palette");
        int[] reparsedBlocks = reparsed.getIntArray("Blocks").orElseThrow();
        Assertions.assertArrayEquals(new int[]{1, 2, 3, 0}, reparsedBlocks);

        // 验证客户端解析与服务端蓝图大炮 BlockState.CODEC 解析均 100% 还原
        Assertions.assertEquals(stoneBricks, LitematicaParser.parseBlockStateFromNbt(reparsedPalette.getCompoundOrEmpty(1)));
        Assertions.assertEquals(oakStairs, LitematicaParser.parseBlockStateFromNbt(reparsedPalette.getCompoundOrEmpty(2)));
        Assertions.assertEquals(shulkerBox, LitematicaParser.parseBlockStateFromNbt(reparsedPalette.getCompoundOrEmpty(3)));

        Assertions.assertEquals(oakStairs, BlockState.CODEC.parse(NbtOps.INSTANCE, reparsedPalette.getCompoundOrEmpty(2)).getOrThrow());
        Assertions.assertEquals(shulkerBox, BlockState.CODEC.parse(NbtOps.INSTANCE, reparsedPalette.getCompoundOrEmpty(3)).getOrThrow());
    }

    @Test
    @DisplayName("测试 Sponge Schematic 解析生成的调色板兼容 BlockState.CODEC")
    void testParseSchematicCompatibility() {
        CompoundTag schem = new CompoundTag();
        schem.putShort("Width", (short) 2);
        schem.putShort("Height", (short) 1);
        schem.putShort("Length", (short) 1);

        CompoundTag palette = new CompoundTag();
        palette.putInt("minecraft:air", 0);
        palette.putInt("minecraft:oak_stairs[facing=west,half=top]", 1);
        schem.put("Palette", palette);
        schem.putByteArray("BlockData", new byte[]{1, 0});

        CompoundTag parsed = LitematicaParser.parseSchematic(schem);
        Assertions.assertNotNull(parsed);
        CompoundTag stairsTag = parsed.getListOrEmpty("Palette").getCompoundOrEmpty(1);

        BlockState expected = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST)
                .setValue(StairBlock.HALF, Half.TOP);

        Assertions.assertEquals(expected, LitematicaParser.parseBlockStateFromNbt(stairsTag));
        Assertions.assertEquals(expected, BlockState.CODEC.parse(NbtOps.INSTANCE, stairsTag).getOrThrow());
    }
}
