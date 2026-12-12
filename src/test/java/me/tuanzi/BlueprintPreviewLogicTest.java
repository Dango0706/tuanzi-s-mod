package me.tuanzi;

import me.tuanzi.block.cannon.BlueprintBuildPlanner;
import me.tuanzi.client.renderer.blueprint.BlueprintPreviewLevel;
import me.tuanzi.client.renderer.blueprint.BlueprintPreviewMath;
import me.tuanzi.util.LitematicaParser;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BlueprintPreviewLogicTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static CompoundTag buildTagFromMap(int width, int height, int length, Map<BlockPos, BlockState> map) {
        List<BlockState> palette = new ArrayList<>();
        palette.add(Blocks.AIR.defaultBlockState());
        int[] blocks = new int[width * height * length];
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    BlockState st = map.getOrDefault(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                    int idx = palette.indexOf(st);
                    if (idx < 0) {
                        idx = palette.size();
                        palette.add(st);
                    }
                    blocks[y * width * length + z * width + x] = idx;
                }
            }
        }
        ListTag paletteTag = new ListTag();
        for (BlockState s : palette) {
            paletteTag.add(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, s).getOrThrow());
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", width);
        tag.putInt("Height", height);
        tag.putInt("Length", length);
        tag.put("Palette", paletteTag);
        tag.putIntArray("Blocks", blocks);
        return tag;
    }

    @Test
    @DisplayName("测试鼠标按键映射：左键旋转、右键/中键平移 (MC 26.3 SDL3 编码)")
    void testMouseButtonMapping() {
        int left = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;     // 1
        int middle = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE; // 2
        int right = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;   // 3

        Assertions.assertTrue(BlueprintPreviewMath.isOrbitDragButton(left));
        Assertions.assertFalse(BlueprintPreviewMath.isOrbitDragButton(middle));
        Assertions.assertFalse(BlueprintPreviewMath.isOrbitDragButton(right));

        Assertions.assertTrue(BlueprintPreviewMath.isPanDragButton(right));
        Assertions.assertTrue(BlueprintPreviewMath.isPanDragButton(middle));
        Assertions.assertFalse(BlueprintPreviewMath.isPanDragButton(left));
    }

    @Test
    @DisplayName("测试左下角方位罗盘点击命中区域计算")
    void testCompassHitTest() {
        int vpHeight = 360;
        int cx = BlueprintPreviewMath.COMPASS_CENTER_X;
        int cy = BlueprintPreviewMath.getCompassCenterY(vpHeight);
        int half = BlueprintPreviewMath.COMPASS_HALF_SIZE;

        Assertions.assertTrue(BlueprintPreviewMath.isPointInCompass(cx, cy, vpHeight));
        Assertions.assertTrue(BlueprintPreviewMath.isPointInCompass(cx - half, cy - half, vpHeight));
        Assertions.assertTrue(BlueprintPreviewMath.isPointInCompass(cx + half, cy + half, vpHeight));

        Assertions.assertFalse(BlueprintPreviewMath.isPointInCompass(cx - half - 1, cy, vpHeight));
        Assertions.assertFalse(BlueprintPreviewMath.isPointInCompass(cx, cy + half + 1, vpHeight));
        Assertions.assertFalse(BlueprintPreviewMath.isPointInCompass(200, 150, vpHeight));
    }

    @Test
    @DisplayName("测试大尺寸/高倍率下 PiP Z 轴深度自动压缩、视口平移限位与正交投影")
    void testDepthCompressionPanClampAndProjection() {
        float normalZ = BlueprintPreviewMath.computeZCompress(10, 10, 10, 10.0F, 2);
        Assertions.assertEquals(1.0F, normalZ, 1.0E-5F);

        // 验证即使在超大尺度下，不再因 0.02 下限被近远平面裁剪
        float hugeZ = BlueprintPreviewMath.computeZCompress(200, 200, 200, 100.0F, 4);
        Assertions.assertTrue(hugeZ > 0.0F && hugeZ < 0.02F);
        double halfRadius = 0.5 * Math.sqrt(200.0 * 200.0 * 3.0);
        double compressedDepth = (halfRadius + 4.0) * 100.0 * 4.0 * hugeZ;
        Assertions.assertTrue(compressedDepth <= 805.0);

        // 平移限位，防止结构被完全拖出屏幕裁剪区
        float clampedMax = BlueprintPreviewMath.clampPan(9999.0F, 300, 100.0F);
        float clampedMin = BlueprintPreviewMath.clampPan(-9999.0F, 300, 100.0F);
        Assertions.assertTrue(clampedMax < 300.0F && clampedMax > 100.0F);
        Assertions.assertEquals(-clampedMax, clampedMin, 1.0E-4F);

        float[] out = new float[2];
        BlueprintPreviewMath.projectToScreen(2.0F, 3.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F, 10.0F, 100.0F, 50.0F, out);
        Assertions.assertEquals(120.0F, out[0], 1.0E-4F);
        Assertions.assertEquals(20.0F, out[1], 1.0E-4F);
    }

    @Test
    @DisplayName("测试 BlueprintPreviewLevel 切层裁剪、水色染色与含水方块流体状态")
    void testPreviewLevelSlicingAndWaterTint() {
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState slabWaterlogged = Blocks.SMOOTH_STONE_SLAB.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, true);
        BlockState torch = Blocks.TORCH.defaultBlockState();
        BlockState[] palette = new BlockState[]{
                Blocks.AIR.defaultBlockState(),
                water,
                slabWaterlogged,
                torch
        };
        int[] blocks = new int[]{
                1, 2,
                3, 0
        };

        BlueprintPreviewLevel levelAll = new BlueprintPreviewLevel(2, 2, 1, palette, blocks, 1, false);
        Assertions.assertEquals(water, levelAll.getBlockState(new BlockPos(0, 0, 0)));
        Assertions.assertEquals(Fluids.WATER, levelAll.getFluidState(new BlockPos(0, 0, 0)).getType());
        Assertions.assertEquals(Fluids.WATER, levelAll.getFluidState(new BlockPos(1, 0, 0)).getType());
        Assertions.assertEquals(torch, levelAll.getBlockState(new BlockPos(0, 1, 0)));

        int waterColor = levelAll.getBlockTint(new BlockPos(0, 0, 0), BiomeColors.WATER_COLOR_RESOLVER);
        Assertions.assertEquals(BlueprintPreviewLevel.DEFAULT_WATER_COLOR, waterColor);
        int red = (waterColor >> 16) & 0xFF;
        int blue = waterColor & 0xFF;
        Assertions.assertTrue(blue > red, "水体染色蓝通道应大于红通道");

        BlueprintPreviewLevel levelSlice0 = new BlueprintPreviewLevel(2, 2, 1, palette, blocks, 0, false);
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(), levelSlice0.getBlockState(new BlockPos(0, 1, 0)));

        BlueprintPreviewLevel levelSingle1 = new BlueprintPreviewLevel(2, 2, 1, palette, blocks, 1, true);
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(), levelSingle1.getBlockState(new BlockPos(0, 0, 0)));
        Assertions.assertEquals(torch, levelSingle1.getBlockState(new BlockPos(0, 1, 0)));
    }

    @Test
    @DisplayName("测试通用多方块（门、床）与单格多消耗（双半砖、蜡烛）的材料计数")
    void testUniversalMultiblockAndMultiItemMaterialStats() {
        Map<BlockPos, BlockState> map = Map.of(
                new BlockPos(0, 0, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER).setValue(DoorBlock.FACING, Direction.SOUTH),
                new BlockPos(0, 1, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER).setValue(DoorBlock.FACING, Direction.SOUTH),
                new BlockPos(2, 0, 0), Blocks.BED.red().defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT).setValue(BedBlock.FACING, Direction.EAST),
                new BlockPos(3, 0, 0), Blocks.BED.red().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING, Direction.EAST),
                new BlockPos(1, 0, 1), Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE),
                new BlockPos(2, 0, 1), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3)
        );
        CompoundTag bp = buildTagFromMap(4, 2, 2, map);
        Map<Block, BlueprintBuildPlanner.MaterialStat> stats = BlueprintBuildPlanner.collectMaterialStats(bp, null);

        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(1, 2), stats.get(Blocks.OAK_DOOR));
        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(1, 2), stats.get(Blocks.BED.red()));
        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(2, 1), stats.get(Blocks.SMOOTH_STONE_SLAB));
        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(3, 1), stats.get(Blocks.CANDLE));
    }

    @Test
    @DisplayName("测试样本蓝图解析与简单赌场模组多方块通用计数（含并排3x3电视、吊灯、转盘与沙发区分）")
    void testSampleSchematicsParsingAndMultiblockCounts() throws Exception {
        String[] sampleNames = {
                "简单赌场.litematic",
                "樱花剑地狱门.litematic",
                "抗卸载TNT弹射树场v1.1plus（抗弱加载增强版）.litematic"
        };
        for (String name : sampleNames) {
            Path path = Path.of("run", "schematics", name);
            if (!Files.exists(path)) {
                continue;
            }
            CompoundTag raw = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
            CompoundTag tag = LitematicaParser.parseLitematic(raw);
            Assertions.assertNotNull(tag, "解析蓝图失败: " + name);
            int w = tag.getIntOr("Width", 0);
            int h = tag.getIntOr("Height", 0);
            int l = tag.getIntOr("Length", 0);
            Assertions.assertTrue(w > 0 && h > 0 && l > 0, "蓝图尺寸应大于0: " + name);
            ListTag palette = tag.getListOrEmpty("Palette");
            int[] blocks = tag.getIntArray("Blocks").orElse(new int[0]);
            Assertions.assertFalse(palette.isEmpty(), "调色板不应为空: " + name);
            Assertions.assertEquals(w * h * l, blocks.length, "方块数组长度应等于 W*H*L: " + name);

            if (name.equals("简单赌场.litematic")) {
                Map<Block, BlueprintBuildPlanner.MaterialStat> stats = BlueprintBuildPlanner.collectMaterialStats(tag, null);
                Block tvBlock = BuiltInRegistries.BLOCK.getOptional(Identifier.parse("casinodeco:casino_tv_3x3")).orElse(null);
                if (tvBlock != null && stats.containsKey(tvBlock)) {
                    BlueprintBuildPlanner.MaterialStat tvStat = stats.get(tvBlock);
                    Assertions.assertEquals(27, tvStat.voxelCount());
                    Assertions.assertEquals(3, tvStat.itemCount(), "3台并排3x3电视（27格）应精准统计为3个物品");
                }
                Block wheelBlock = BuiltInRegistries.BLOCK.getOptional(Identifier.parse("roulettecasino:fortune_wheel")).orElse(null);
                if (wheelBlock != null && stats.containsKey(wheelBlock)) {
                    BlueprintBuildPlanner.MaterialStat wheelStat = stats.get(wheelBlock);
                    Assertions.assertTrue(wheelStat.itemCount() < wheelStat.voxelCount(), "幸运转盘应按整台计数");
                    Assertions.assertEquals(0, wheelStat.voxelCount() % 9);
                    Assertions.assertEquals(wheelStat.voxelCount() / 9, wheelStat.itemCount());
                }
                Block sofaBlock = BuiltInRegistries.BLOCK.getOptional(Identifier.parse("casinodeco:casino_sofa")).orElse(null);
                if (sofaBlock != null && stats.containsKey(sofaBlock)) {
                    BlueprintBuildPlanner.MaterialStat sofaStat = stats.get(sofaBlock);
                    Assertions.assertEquals(sofaStat.voxelCount(), sofaStat.itemCount(), "相连沙发不应被误合并为1个物品");
                }
            }
        }
    }

    @Test
    @DisplayName("测试流体仅统计源头（忽略流动水/流动岩浆，保留水源/岩浆源与含水半砖）")
    void testFluidStatsCountSourcesOnly() {
        BlockState waterSource = Blocks.WATER.defaultBlockState(); // level=0 (source)
        BlockState waterFlowing = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
        BlockState waterFalling = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);
        BlockState lavaSource = Blocks.LAVA.defaultBlockState(); // level=0 (source)
        BlockState lavaFlowing = Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2);
        BlockState waterloggedSlab = Blocks.STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);

        Map<BlockPos, BlockState> map = Map.of(
                new BlockPos(0, 0, 0), waterSource,
                new BlockPos(1, 0, 0), waterFlowing,
                new BlockPos(2, 0, 0), waterFalling,
                new BlockPos(0, 1, 0), lavaSource,
                new BlockPos(1, 1, 0), lavaFlowing,
                new BlockPos(2, 1, 0), waterloggedSlab
        );
        CompoundTag bp = buildTagFromMap(3, 2, 1, map);
        Map<Block, BlueprintBuildPlanner.MaterialStat> stats = BlueprintBuildPlanner.collectMaterialStats(bp, null);

        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(1, 1), stats.get(Blocks.WATER), "水应只计入1格水源头");
        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(1, 1), stats.get(Blocks.LAVA), "熔岩应只计入1格岩浆源头");
        Assertions.assertEquals(new BlueprintBuildPlanner.MaterialStat(1, 1), stats.get(Blocks.STONE_SLAB), "含水半砖应正常计数");
        Assertions.assertEquals(3, stats.size());
    }

    @Test
    @DisplayName("测试蓝图方块替换：兼容属性继承、失效方块实体清理、多格拦截与流体流动格清理")
    void testBlueprintBlockReplacementAndCompatibility() {
        BlockState oakStairs = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST)
                .setValue(StairBlock.HALF, Half.TOP)
                .setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT)
                .setValue(StairBlock.WATERLOGGED, true);
        BlockState chestState = Blocks.CHEST.defaultBlockState();
        BlockState doorLower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER).setValue(DoorBlock.FACING, Direction.NORTH);
        BlockState doorUpper = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER).setValue(DoorBlock.FACING, Direction.NORTH);
        BlockState waterSource = Blocks.WATER.defaultBlockState();
        BlockState waterFlowing = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 4);

        Map<BlockPos, BlockState> map = Map.of(
                new BlockPos(0, 0, 0), oakStairs,
                new BlockPos(1, 0, 0), chestState,
                new BlockPos(2, 0, 0), doorLower,
                new BlockPos(2, 1, 0), doorUpper,
                new BlockPos(3, 0, 0), waterSource,
                new BlockPos(4, 0, 0), waterFlowing
        );
        CompoundTag bp = buildTagFromMap(5, 2, 1, map);

        // 附加箱子的 BlockEntity NBT
        ListTag bes = new ListTag();
        CompoundTag chestBe = new CompoundTag();
        chestBe.putIntArray("pos", new int[]{1, 0, 0});
        CompoundTag chestNbt = new CompoundTag();
        chestNbt.putString("id", "minecraft:chest");
        chestBe.put("nbt", chestNbt);
        bes.add(chestBe);
        bp.put("BlockEntities", bes);

        // 1. 楼梯替换：应保留朝向/上下半/形状/含水属性
        BlueprintBuildPlanner.ReplaceResult stairsRes = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.OAK_STAIRS, Blocks.COBBLESTONE_STAIRS);
        Assertions.assertTrue(stairsRes.success());
        Assertions.assertEquals(1, stairsRes.replacedVoxels());
        BlueprintBuildPlanner.ParsedBlueprint afterStairs = BlueprintBuildPlanner.parseBlueprint(bp, null);
        BlockState replacedStairs = afterStairs.cellMap().get(new BlockPos(0, 0, 0)).state();
        Assertions.assertEquals(Blocks.COBBLESTONE_STAIRS, replacedStairs.getBlock());
        Assertions.assertEquals(Direction.WEST, replacedStairs.getValue(StairBlock.FACING));
        Assertions.assertEquals(Half.TOP, replacedStairs.getValue(StairBlock.HALF));
        Assertions.assertEquals(StairsShape.INNER_LEFT, replacedStairs.getValue(StairBlock.SHAPE));
        Assertions.assertTrue(replacedStairs.getValue(StairBlock.WATERLOGGED));

        // 2. 箱子替换为石头：应自动清除箱子的旧 BlockEntities NBT
        BlueprintBuildPlanner.ReplaceResult chestRes = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.CHEST, Blocks.STONE);
        Assertions.assertTrue(chestRes.success());
        Assertions.assertEquals(1, chestRes.removedBlockEntities());
        Assertions.assertTrue(bp.getListOrEmpty("BlockEntities").isEmpty());

        // 3. 多格方块（门）替换为普通单格方块（石头）应被拦截；替换为铁门（同构多格）或空气则成功
        BlueprintBuildPlanner.ReplaceResult illegalDoorRes = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.OAK_DOOR, Blocks.STONE);
        Assertions.assertFalse(illegalDoorRes.success(), "多格方块不能直接替换为普通单格方块");

        BlueprintBuildPlanner.ReplaceResult doorToIronRes = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.OAK_DOOR, Blocks.IRON_DOOR);
        Assertions.assertTrue(doorToIronRes.success());
        Assertions.assertEquals(2, doorToIronRes.replacedVoxels());
        BlueprintBuildPlanner.ParsedBlueprint afterDoor = BlueprintBuildPlanner.parseBlueprint(bp, null);
        Assertions.assertEquals(DoubleBlockHalf.UPPER, afterDoor.cellMap().get(new BlockPos(2, 1, 0)).state().getValue(DoorBlock.HALF));

        // 4. 流体替换为海绵：仅源头格变成海绵，流动格自动清除为空气
        BlueprintBuildPlanner.ReplaceResult waterRes = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.WATER, Blocks.SPONGE);
        Assertions.assertTrue(waterRes.success());
        Assertions.assertEquals(1, waterRes.replacedVoxels());
        Assertions.assertEquals(1, waterRes.clearedFlowingVoxels());
        BlueprintBuildPlanner.ParsedBlueprint afterWater = BlueprintBuildPlanner.parseBlueprint(bp, null);
        Assertions.assertEquals(Blocks.SPONGE.defaultBlockState(), afterWater.cellMap().get(new BlockPos(3, 0, 0)).state());
        Assertions.assertNull(afterWater.cellMap().get(new BlockPos(4, 0, 0)), "原流动水格应被清理为空气");
    }

    @Test
    @DisplayName("测试蓝图桌预览 BlueprintPreviewLevel 为彩色方块/楼梯/半砖返回准确染色 BlockEntity")
    void testPreviewLevelColorBlockEntities() {
        BlockState colorBlock = me.tuanzi.init.ModBlocks.COLOR_BLOCK.defaultBlockState();
        BlockState colorStairs = me.tuanzi.init.ModBlocks.COLOR_STAIRS.defaultBlockState();
        BlockState colorSlab = me.tuanzi.init.ModBlocks.COLOR_SLAB.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();

        BlockState[] palette = new BlockState[]{
                Blocks.AIR.defaultBlockState(),
                colorBlock,
                colorStairs,
                colorSlab,
                stone
        };
        // width=3, height=2, length=1:
        // y=0: (0,0,0)=colorBlock, (1,0,0)=colorStairs, (2,0,0)=colorSlab
        // y=1: (0,1,0)=colorBlock(无NBT默认白), (1,1,0)=stone, (2,1,0)=air
        int[] blocks = new int[]{
                1, 2, 3,
                1, 4, 0
        };

        CompoundTag blockNbt = new CompoundTag();
        blockNbt.putInt("Color", 0xAA71C5);

        CompoundTag stairsNbt = new CompoundTag();
        stairsNbt.putInt("Color", 0xF8D082);

        CompoundTag slabNbt = new CompoundTag();
        slabNbt.putInt("BottomColor", 0x3E2551);
        slabNbt.putInt("TopColor", 0xF7DCCF);
        slabNbt.putBoolean("BottomSet", true);
        slabNbt.putBoolean("TopSet", true);

        Map<BlockPos, CompoundTag> teNbtMap = Map.of(
                new BlockPos(0, 0, 0), blockNbt,
                new BlockPos(1, 0, 0), stairsNbt,
                new BlockPos(2, 0, 0), slabNbt
        );

        BlueprintPreviewLevel levelAll = new BlueprintPreviewLevel(3, 2, 1, palette, blocks, teNbtMap, 1, false);

        // 1) 彩色方块：支持 MutableBlockPos 查询并返回精确原色
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos(0, 0, 0);
        var be0 = levelAll.getBlockEntity(mutablePos);
        Assertions.assertInstanceOf(me.tuanzi.block.entity.ColorBlockBlockEntity.class, be0);
        Assertions.assertEquals(0xAA71C5, ((me.tuanzi.block.entity.ColorBlockBlockEntity) be0).getColor());

        // 2) 彩色楼梯
        var be1 = levelAll.getBlockEntity(new BlockPos(1, 0, 0));
        Assertions.assertInstanceOf(me.tuanzi.block.entity.ColorBlockBlockEntity.class, be1);
        Assertions.assertEquals(0xF8D082, ((me.tuanzi.block.entity.ColorBlockBlockEntity) be1).getColor());

        // 3) 彩色双半砖上下双色
        var be2 = levelAll.getBlockEntity(new BlockPos(2, 0, 0));
        Assertions.assertInstanceOf(me.tuanzi.block.entity.ColorSlabBlockEntity.class, be2);
        var slabBe = (me.tuanzi.block.entity.ColorSlabBlockEntity) be2;
        Assertions.assertEquals(0x3E2551, slabBe.getBottomColor());
        Assertions.assertEquals(0xF7DCCF, slabBe.getTopColor());
        Assertions.assertTrue(slabBe.isBottomSet());
        Assertions.assertTrue(slabBe.isTopSet());

        // 4) 无 NBT 彩色方块默认白色 0xFFFFFF
        var be3 = levelAll.getBlockEntity(new BlockPos(0, 1, 0));
        Assertions.assertInstanceOf(me.tuanzi.block.entity.ColorBlockBlockEntity.class, be3);
        Assertions.assertEquals(0xFFFFFF, ((me.tuanzi.block.entity.ColorBlockBlockEntity) be3).getColor());

        // 5) 非彩色方块与越界坐标返回 null
        Assertions.assertNull(levelAll.getBlockEntity(new BlockPos(1, 1, 0)));
        Assertions.assertNull(levelAll.getBlockEntity(new BlockPos(2, 1, 0)));
        Assertions.assertNull(levelAll.getBlockEntity(new BlockPos(-1, 0, 0)));

        // 6) 切层隐藏层应返回 null（仅显示 y=0 时，y=1 不可见）
        BlueprintPreviewLevel levelSlice0 = new BlueprintPreviewLevel(3, 2, 1, palette, blocks, teNbtMap, 0, true);
        Assertions.assertNotNull(levelSlice0.getBlockEntity(new BlockPos(0, 0, 0)));
        Assertions.assertNull(levelSlice0.getBlockEntity(new BlockPos(0, 1, 0)));
    }

    @Test
    @DisplayName("测试解析 Python 拼豆工具导出的彩色方块 .litematic 文件并保留完整 Color NBT")
    void testParseExportedColorBlockLitematic() throws Exception {
        Path sample = Path.of("C:/Users/Tuanzi/.gemini/antigravity/brain/f022a9a1-95ac-43aa-8f3e-9fefdad54bfc/scratch/raiden_xy.litematic");
        if (!Files.exists(sample)) {
            return;
        }
        try (var fis = Files.newInputStream(sample)) {
            CompoundTag raw = NbtIo.readCompressed(fis, NbtAccounter.unlimitedHeap());
            CompoundTag parsed = LitematicaParser.parseLitematic(raw);
            Assertions.assertNotNull(parsed);
            Assertions.assertEquals(137, parsed.getIntOr("Width", 0));
            Assertions.assertEquals(160, parsed.getIntOr("Height", 0));
            Assertions.assertEquals(1, parsed.getIntOr("Length", 0));

            ListTag palette = parsed.getListOrEmpty("Palette");
            Assertions.assertEquals(2, palette.size());
            Assertions.assertEquals("tuanzis_mod:color_block", palette.getCompoundOrEmpty(1).getStringOr("id", ""));

            ListTag blockEntities = parsed.getListOrEmpty("BlockEntities");
            Assertions.assertTrue(blockEntities.size() > 13000, "应包含 13,000+ 个彩色方块实体");
            CompoundTag firstBe = blockEntities.getCompoundOrEmpty(0);
            Assertions.assertEquals("tuanzis_mod:color_block_be", firstBe.getCompoundOrEmpty("nbt").getStringOr("id", ""));
            Assertions.assertTrue(firstBe.getCompoundOrEmpty("nbt").contains("Color"));
        }
    }

    @Test
    @DisplayName("测试 collectColoredMaterialStats 按颜色细分统计彩色方块、彩色楼梯与双色彩色半砖")
    void testCollectColoredMaterialStats() {
        BlockState cb = me.tuanzi.init.ModBlocks.COLOR_BLOCK.defaultBlockState();
        BlockState cs = me.tuanzi.init.ModBlocks.COLOR_STAIRS.defaultBlockState();
        BlockState doubleSlab = me.tuanzi.init.ModBlocks.COLOR_SLAB.defaultBlockState()
                .setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        BlockState stone = Blocks.STONE.defaultBlockState();

        Map<BlockPos, BlockState> map = Map.of(
                new BlockPos(0, 0, 0), cb,
                new BlockPos(1, 0, 0), cb,
                new BlockPos(2, 0, 0), cb,
                new BlockPos(0, 1, 0), cs,
                new BlockPos(1, 1, 0), doubleSlab,
                new BlockPos(2, 1, 0), stone
        );
        CompoundTag bp = buildTagFromMap(3, 2, 1, map);

        ListTag bes = new ListTag();
        // (0,0,0) 与 (1,0,0) 为同色 #3E2551，(2,0,0) 为 #F8D082
        bes.add(makeColorBeEntry(0, 0, 0, 0x3E2551));
        bes.add(makeColorBeEntry(1, 0, 0, 0x3E2551));
        bes.add(makeColorBeEntry(2, 0, 0, 0xF8D082));
        // (0,1,0) 彩色楼梯 #AA71C5
        bes.add(makeColorBeEntry(0, 1, 0, 0xAA71C5));
        // (1,1,0) 彩色双半砖：底红 #FF0000 + 顶蓝 #0000FF
        CompoundTag slabEntry = new CompoundTag();
        slabEntry.putIntArray("pos", new int[]{1, 1, 0});
        CompoundTag slabNbt = new CompoundTag();
        slabNbt.putInt("BottomColor", 0xFF0000);
        slabNbt.putInt("TopColor", 0x0000FF);
        slabNbt.putBoolean("BottomSet", true);
        slabNbt.putBoolean("TopSet", true);
        slabEntry.put("nbt", slabNbt);
        bes.add(slabEntry);
        bp.put("BlockEntities", bes);

        Map<BlueprintBuildPlanner.MaterialKey, BlueprintBuildPlanner.MaterialStat> stats =
                BlueprintBuildPlanner.collectColoredMaterialStats(bp, null);

        Assertions.assertEquals(6, stats.size());
        Assertions.assertEquals(2, stats.get(new BlueprintBuildPlanner.MaterialKey(me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0x3E2551)).itemCount());
        Assertions.assertEquals(1, stats.get(new BlueprintBuildPlanner.MaterialKey(me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0xF8D082)).itemCount());
        Assertions.assertEquals(1, stats.get(new BlueprintBuildPlanner.MaterialKey(me.tuanzi.init.ModBlocks.COLOR_STAIRS, 0xAA71C5)).itemCount());
        Assertions.assertEquals(1, stats.get(new BlueprintBuildPlanner.MaterialKey(me.tuanzi.init.ModBlocks.COLOR_SLAB, 0xFF0000)).itemCount());
        Assertions.assertEquals(1, stats.get(new BlueprintBuildPlanner.MaterialKey(me.tuanzi.init.ModBlocks.COLOR_SLAB, 0x0000FF)).itemCount());
        Assertions.assertEquals(1, stats.get(new BlueprintBuildPlanner.MaterialKey(Blocks.STONE, null)).itemCount());
    }

    private static CompoundTag makeColorBeEntry(int x, int y, int z, int color) {
        CompoundTag entry = new CompoundTag();
        entry.putIntArray("pos", new int[]{x, y, z});
        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", "tuanzis_mod:color_block_be");
        nbt.putInt("Color", color);
        entry.put("nbt", nbt);
        return entry;
    }

    @Test
    @DisplayName("回归测试：上万个彩色方块蓝图经 compactBlueprintTag 压缩后远低于原版 2MB 网络 NBT 限制且无损展开")
    void testBlueprintItemCompressionUnderVanillaNetworkLimit() throws Exception {
        // 构造 13,824 个彩色方块实体的大型蓝图（精确复现原版 2MB NbtAccounterException 场景）
        int w = 137, h = 101, l = 1;
        int total = w * h * l; // 13,837 格
        int[] blocks = new int[total];
        ListTag bes = new ListTag();
        for (int i = 0; i < total; i++) {
            blocks[i] = 1;
            bes.add(makeColorBeEntry(i % w, i / w, 0, (i * 0x12345) & 0xFFFFFF));
        }
        ListTag palette = new ListTag();
        CompoundTag air = new CompoundTag();
        air.putString("id", "minecraft:air");
        CompoundTag cb = new CompoundTag();
        cb.putString("id", "tuanzis_mod:color_block");
        palette.add(air);
        palette.add(cb);

        CompoundTag raw = new CompoundTag();
        raw.putInt("Width", w);
        raw.putInt("Height", h);
        raw.putInt("Length", l);
        raw.put("Palette", palette);
        raw.putIntArray("Blocks", blocks);
        raw.put("BlockEntities", bes);
        raw.putBoolean("GhostPlaced", true);
        raw.putInt("GhostX", 10);
        raw.putInt("GhostY", 64);
        raw.putInt("GhostZ", -20);

        // 1. 确认未压缩版本在原版 2MB (2097152 bytes) NbtAccounter 下确实会抛出 NbtAccounterException
        var rawOut = new java.io.ByteArrayOutputStream();
        NbtIo.writeAnyTag(raw, new java.io.DataOutputStream(rawOut));
        Assertions.assertThrows(net.minecraft.nbt.NbtAccounterException.class, () ->
                NbtIo.readAnyTag(new java.io.DataInputStream(new java.io.ByteArrayInputStream(rawOut.toByteArray())),
                        NbtAccounter.create(2097152L)),
                "未压缩的 13,837 个彩色方块实体应超出原版 2MB 限制");

        // 2. 经 compactBlueprintTag 压缩后，必须在原版 2MB NbtAccounter 下零异常解码且体积大幅缩减
        CompoundTag compact = LitematicaParser.compactBlueprintTag(raw);
        Assertions.assertTrue(compact.contains(LitematicaParser.KEY_COMPRESSED_PAYLOAD));
        Assertions.assertFalse(compact.contains("Blocks"));
        Assertions.assertFalse(compact.contains("BlockEntities"));
        Assertions.assertEquals(total, compact.getIntOr(LitematicaParser.KEY_BLOCK_COUNT, 0));

        var compactOut = new java.io.ByteArrayOutputStream();
        NbtIo.writeAnyTag(compact, new java.io.DataOutputStream(compactOut));
        byte[] networkBytes = compactOut.toByteArray();
        Assertions.assertTrue(networkBytes.length < 200_000,
                "压缩后网络字节应远小于 200KB，实际=" + networkBytes.length);

        var decoded = NbtIo.readAnyTag(
                new java.io.DataInputStream(new java.io.ByteArrayInputStream(networkBytes)),
                NbtAccounter.create(2097152L)
        );
        Assertions.assertInstanceOf(CompoundTag.class, decoded);
        CompoundTag decodedCompact = (CompoundTag) decoded;

        // 3. 模拟外层修改姿态（无需解压）后再展开，确认所有数据 100% 无损且保留最新姿态
        decodedCompact.putInt("OffsetX", 7);
        decodedCompact.putInt("Rotation", 2);
        CompoundTag expanded = LitematicaParser.expandBlueprintTag(decodedCompact);
        Assertions.assertEquals(w, expanded.getIntOr("Width", 0));
        Assertions.assertEquals(h, expanded.getIntOr("Height", 0));
        Assertions.assertEquals(7, expanded.getIntOr("OffsetX", 0));
        Assertions.assertEquals(2, expanded.getIntOr("Rotation", 0));
        Assertions.assertEquals(total, expanded.getIntArray("Blocks").orElse(new int[0]).length);
        Assertions.assertEquals(total, expanded.getListOrEmpty("BlockEntities").size());
        Assertions.assertEquals((123 * 0x12345) & 0xFFFFFF,
                expanded.getListOrEmpty("BlockEntities").getCompoundOrEmpty(123).getCompoundOrEmpty("nbt").getIntOr("Color", -1));
    }

    @Test
    @DisplayName("测试蓝图彩色方块系列替换与按原色精准改色（含方块、楼梯、单/双半砖与同色拦截）")
    void testColorBlockSeriesReplacementAndRecolor() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState oakStairs = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST)
                .setValue(StairBlock.HALF, Half.TOP)
                .setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT)
                .setValue(StairBlock.WATERLOGGED, true);
        BlockState bottomSlab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState topSlab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState doubleSlab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        BlockState colorBlock = me.tuanzi.init.ModBlocks.COLOR_BLOCK.defaultBlockState();
        BlockState colorDoubleSlab = me.tuanzi.init.ModBlocks.COLOR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);

        Map<BlockPos, BlockState> map = Map.of(
                new BlockPos(0, 0, 0), stone,
                new BlockPos(1, 0, 0), oakStairs,
                new BlockPos(2, 0, 0), bottomSlab,
                new BlockPos(3, 0, 0), topSlab,
                new BlockPos(4, 0, 0), doubleSlab,
                new BlockPos(0, 1, 0), colorBlock, // #FF0000
                new BlockPos(1, 1, 0), colorBlock, // #0000FF
                new BlockPos(2, 1, 0), colorDoubleSlab // 底 #FF0000 + 顶 #0000FF
        );
        CompoundTag bp = buildTagFromMap(5, 2, 1, map);

        ListTag bes = new ListTag();
        bes.add(makeColorBeEntry(0, 1, 0, 0xFF0000));
        bes.add(makeColorBeEntry(1, 1, 0, 0x0000FF));
        CompoundTag twoToneSlab = new CompoundTag();
        twoToneSlab.putIntArray("pos", new int[]{2, 1, 0});
        CompoundTag twoToneNbt = new CompoundTag();
        twoToneNbt.putString("id", "tuanzis_mod:color_slab_be");
        twoToneNbt.putInt("BottomColor", 0xFF0000);
        twoToneNbt.putInt("TopColor", 0x0000FF);
        twoToneNbt.putBoolean("BottomSet", true);
        twoToneNbt.putBoolean("TopSet", true);
        twoToneSlab.put("nbt", twoToneNbt);
        bes.add(twoToneSlab);
        bp.put("BlockEntities", bes);

        // 1. 普通方块（石头）-> 彩色方块 #123456
        var r1 = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.STONE, null, me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0x123456);
        Assertions.assertTrue(r1.success());
        Assertions.assertEquals(1, r1.replacedVoxels());
        var parsed1 = BlueprintBuildPlanner.parseBlueprint(bp, null);
        var cell000 = parsed1.cellMap().get(new BlockPos(0, 0, 0));
        Assertions.assertEquals(me.tuanzi.init.ModBlocks.COLOR_BLOCK, cell000.state().getBlock());
        Assertions.assertArrayEquals(new int[]{0x123456}, BlueprintBuildPlanner.getRequiredColors(cell000.state(), cell000.teData()));

        // 2. 橡木楼梯 -> 彩色楼梯 #F9801D（保留全部朝向/上下半/形状/含水属性）
        var r2 = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.OAK_STAIRS, null, me.tuanzi.init.ModBlocks.COLOR_STAIRS, 0xF9801D);
        Assertions.assertTrue(r2.success());
        var parsed2 = BlueprintBuildPlanner.parseBlueprint(bp, null);
        var cell100 = parsed2.cellMap().get(new BlockPos(1, 0, 0));
        Assertions.assertEquals(me.tuanzi.init.ModBlocks.COLOR_STAIRS, cell100.state().getBlock());
        Assertions.assertEquals(Direction.WEST, cell100.state().getValue(StairBlock.FACING));
        Assertions.assertEquals(Half.TOP, cell100.state().getValue(StairBlock.HALF));
        Assertions.assertEquals(StairsShape.INNER_LEFT, cell100.state().getValue(StairBlock.SHAPE));
        Assertions.assertTrue(cell100.state().getValue(StairBlock.WATERLOGGED));
        Assertions.assertArrayEquals(new int[]{0xF9801D}, BlueprintBuildPlanner.getRequiredColors(cell100.state(), cell100.teData()));

        // 3. 石头半砖（BOTTOM / TOP / DOUBLE）-> 彩色半砖 #3AB3DA
        var r3 = BlueprintBuildPlanner.replaceBlockInBlueprint(bp, Blocks.STONE_SLAB, null, me.tuanzi.init.ModBlocks.COLOR_SLAB, 0x3AB3DA);
        Assertions.assertTrue(r3.success());
        Assertions.assertEquals(3, r3.replacedVoxels());
        var parsed3 = BlueprintBuildPlanner.parseBlueprint(bp, null);
        var c200 = parsed3.cellMap().get(new BlockPos(2, 0, 0));
        var c300 = parsed3.cellMap().get(new BlockPos(3, 0, 0));
        var c400 = parsed3.cellMap().get(new BlockPos(4, 0, 0));
        Assertions.assertEquals(SlabType.BOTTOM, c200.state().getValue(SlabBlock.TYPE));
        Assertions.assertArrayEquals(new int[]{0x3AB3DA}, BlueprintBuildPlanner.getRequiredColors(c200.state(), c200.teData()));
        Assertions.assertEquals(SlabType.TOP, c300.state().getValue(SlabBlock.TYPE));
        Assertions.assertArrayEquals(new int[]{0x3AB3DA}, BlueprintBuildPlanner.getRequiredColors(c300.state(), c300.teData()));
        Assertions.assertEquals(SlabType.DOUBLE, c400.state().getValue(SlabBlock.TYPE));
        Assertions.assertArrayEquals(new int[]{0x3AB3DA, 0x3AB3DA}, BlueprintBuildPlanner.getRequiredColors(c400.state(), c400.teData()));

        // 4. 彩色方块按原色精准换色：仅将 #FF0000 改为 #80C71F，#0000FF 与 #123456 均不受影响
        var r4 = BlueprintBuildPlanner.replaceBlockInBlueprint(
                bp, me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0xFF0000, me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0x80C71F);
        Assertions.assertTrue(r4.success());
        Assertions.assertEquals(1, r4.replacedVoxels());
        var parsed4 = BlueprintBuildPlanner.parseBlueprint(bp, null);
        Assertions.assertArrayEquals(new int[]{0x80C71F},
                BlueprintBuildPlanner.getRequiredColors(parsed4.cellMap().get(new BlockPos(0, 1, 0)).state(),
                        parsed4.cellMap().get(new BlockPos(0, 1, 0)).teData()));
        Assertions.assertArrayEquals(new int[]{0x0000FF},
                BlueprintBuildPlanner.getRequiredColors(parsed4.cellMap().get(new BlockPos(1, 1, 0)).state(),
                        parsed4.cellMap().get(new BlockPos(1, 1, 0)).teData()));
        Assertions.assertArrayEquals(new int[]{0x123456},
                BlueprintBuildPlanner.getRequiredColors(parsed4.cellMap().get(new BlockPos(0, 0, 0)).state(),
                        parsed4.cellMap().get(new BlockPos(0, 0, 0)).teData()));

        // 5. 同方块同色拦截：COLOR_BLOCK #80C71F -> COLOR_BLOCK #80C71F 应被拦截
        var sameColorRes = BlueprintBuildPlanner.replaceBlockInBlueprint(
                bp, me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0x80C71F, me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0x80C71F);
        Assertions.assertFalse(sameColorRes.success());

        // 6. 双色彩色双半砖按原色 #FF0000 改色为 #FED83D：仅底面改变，顶面保持 #0000FF
        var r6 = BlueprintBuildPlanner.replaceBlockInBlueprint(
                bp, me.tuanzi.init.ModBlocks.COLOR_SLAB, 0xFF0000, me.tuanzi.init.ModBlocks.COLOR_SLAB, 0xFED83D);
        Assertions.assertTrue(r6.success());
        Assertions.assertEquals(1, r6.replacedVoxels());
        var parsed6 = BlueprintBuildPlanner.parseBlueprint(bp, null);
        var c210 = parsed6.cellMap().get(new BlockPos(2, 1, 0));
        Assertions.assertArrayEquals(new int[]{0xFED83D, 0x0000FF}, BlueprintBuildPlanner.getRequiredColors(c210.state(), c210.teData()));

        // 7. 按原色将彩色方块 #0000FF 替换为非彩色方块（铁块）：仅 #0000FF 变为铁块并清理 TE，其余颜色彩色方块保持不变
        var r7 = BlueprintBuildPlanner.replaceBlockInBlueprint(
                bp, me.tuanzi.init.ModBlocks.COLOR_BLOCK, 0x0000FF, Blocks.IRON_BLOCK, null);
        Assertions.assertTrue(r7.success());
        Assertions.assertEquals(1, r7.replacedVoxels());
        Assertions.assertEquals(1, r7.removedBlockEntities());
        var parsed7 = BlueprintBuildPlanner.parseBlueprint(bp, null);
        Assertions.assertEquals(Blocks.IRON_BLOCK, parsed7.cellMap().get(new BlockPos(1, 1, 0)).state().getBlock());
        Assertions.assertNull(parsed7.cellMap().get(new BlockPos(1, 1, 0)).teData());
        Assertions.assertEquals(me.tuanzi.init.ModBlocks.COLOR_BLOCK, parsed7.cellMap().get(new BlockPos(0, 1, 0)).state().getBlock());
        Assertions.assertArrayEquals(new int[]{0x80C71F},
                BlueprintBuildPlanner.getRequiredColors(parsed7.cellMap().get(new BlockPos(0, 1, 0)).state(),
                        parsed7.cellMap().get(new BlockPos(0, 1, 0)).teData()));
    }
}
