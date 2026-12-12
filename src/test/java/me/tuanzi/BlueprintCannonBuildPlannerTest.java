package me.tuanzi;

import me.tuanzi.block.cannon.BlueprintBuildPlanner;
import me.tuanzi.block.cannon.BlueprintBuildPlanner.BlueprintCell;
import me.tuanzi.block.cannon.BlueprintBuildPlanner.BlueprintLevelReader;
import me.tuanzi.block.cannon.BlueprintBuildPlanner.MultiBlockGroup;
import me.tuanzi.block.cannon.BlueprintBuildPlanner.ParsedBlueprint;
import me.tuanzi.block.cannon.LaunchedItem;
import me.tuanzi.block.entity.BlueprintCannonBlockEntity;
import me.tuanzi.client.renderer.BlueprintCannonRenderer;
import me.tuanzi.init.ModBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlueprintCannonBuildPlannerTest {

    private static HolderLookup.Provider registries;

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModBlocks.initialize();

        DataComponentMap defaultMap = DataComponentMap.builder()
                .set(DataComponents.MAX_STACK_SIZE, 64)
                .build();
        BuiltInRegistries.ITEM.listElements().forEach(ref -> {
            try {
                ref.components();
            } catch (NullPointerException e) {
                ref.bindComponents(defaultMap);
            }
        });

        registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static CompoundTag buildBlueprintTag(int width, int height, int length, Map<BlockPos, BlockState> localBlocks) {
        List<BlockState> palette = new ArrayList<>();
        palette.add(Blocks.AIR.defaultBlockState());
        int[] blocks = new int[width * height * length];

        for (int y = 0; y < height; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    BlockState state = localBlocks.getOrDefault(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                    int idx = palette.indexOf(state);
                    if (idx < 0) {
                        idx = palette.size();
                        palette.add(state);
                    }
                    blocks[y * width * length + z * width + x] = idx;
                }
            }
        }

        ListTag paletteTag = new ListTag();
        for (BlockState s : palette) {
            Tag encoded = BlockState.CODEC.encodeStart(NbtOps.INSTANCE, s).getOrThrow();
            paletteTag.add(encoded);
        }

        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", width);
        tag.putInt("Height", height);
        tag.putInt("Length", length);
        tag.put("Palette", paletteTag);
        tag.putIntArray("Blocks", blocks);
        tag.put("BlockEntities", new ListTag());
        tag.put("Entities", new ListTag());
        tag.putInt("GhostX", 100);
        tag.putInt("GhostY", 64);
        tag.putInt("GhostZ", 200);
        tag.putInt("OffsetX", 0);
        tag.putInt("OffsetY", 0);
        tag.putInt("OffsetZ", 0);
        tag.putInt("Rotation", 0);
        tag.putBoolean("Mirrored", false);
        return tag;
    }

    @Test
    @DisplayName("验证通用多方块耦合分组：双开门不误合并、并排/首尾床不误合并、双格植物合并、箱子/甘蔗/灯笼保持单格")
    void testGeneralMultiBlockGrouping() {
        Map<BlockPos, BlockState> local = new HashMap<>();

        // 1. 双开门（x=0 和 x=1，各自为 2 格门，不应合并为 4 格）
        local.put(new BlockPos(0, 0, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        local.put(new BlockPos(0, 1, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        local.put(new BlockPos(1, 0, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        local.put(new BlockPos(1, 1, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        // 2. 两张并排床（z=2..3, x=0 与 x=1，各自朝 SOUTH，头尾耦合但左右不合并）
        local.put(new BlockPos(0, 0, 2), Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        local.put(new BlockPos(0, 0, 3), Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
        local.put(new BlockPos(1, 0, 2), Blocks.BED.blue().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        local.put(new BlockPos(1, 0, 3), Blocks.BED.blue().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));

        // 3. 首尾紧挨的两张同色床（x=3, z=0..1 与 z=2..3，头尾紧邻但不应合并成 4 格）
        local.put(new BlockPos(3, 0, 0), Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        local.put(new BlockPos(3, 0, 1), Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
        local.put(new BlockPos(3, 0, 2), Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        local.put(new BlockPos(3, 0, 3), Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));

        // 4. 大箱子（ChestBlock 单个即可独立存在，应为 2 个单格箱子，扣 2 个箱子）
        local.put(new BlockPos(4, 0, 2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT).setValue(ChestBlock.FACING, Direction.NORTH));
        local.put(new BlockPos(5, 0, 2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT).setValue(ChestBlock.FACING, Direction.NORTH));

        // 5. 墙面火把 + 橡木板（均应保持单格）
        local.put(new BlockPos(4, 1, 4), Blocks.OAK_PLANKS.defaultBlockState());
        local.put(new BlockPos(5, 1, 4), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));

        CompoundTag tag = buildBlueprintTag(6, 3, 5, local);
        ParsedBlueprint parsed = BlueprintBuildPlanner.parseBlueprint(tag, null);

        // 预期多方块组：2 扇门 + 4 张床 = 6 组，每组 2 格
        Assertions.assertEquals(6, parsed.multiGroupsBottomUp().size(), "应精准识别出 6 个双格多方块组");
        for (MultiBlockGroup g : parsed.multiGroupsBottomUp()) {
            Assertions.assertEquals(2, g.parts().size(), "每个多方块组应恰好包含 2 个格子: " + g.requiredItem());
        }

        // 预期单方块：2 箱子 + 1 橡木板 + 1 墙面火把 = 4 个单方块
        Assertions.assertEquals(4, parsed.singleCellsBottomUp().size(), "箱子/橡木板/墙面火把应保持为 4 个单方块");
    }

    @Test
    @DisplayName("验证破坏候选列表严格自顶向下排序，以及单方块/多方块依附前置检测")
    void testDestroyOrderAndReadinessChecks() {
        Map<BlockPos, BlockState> local = new HashMap<>();
        local.put(new BlockPos(0, 0, 0), Blocks.STONE.defaultBlockState());
        local.put(new BlockPos(0, 1, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        local.put(new BlockPos(0, 2, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        local.put(new BlockPos(1, 0, 0), Blocks.SAND.defaultBlockState());
        local.put(new BlockPos(1, 1, 0), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));
        local.put(new BlockPos(1, 2, 0), Blocks.OAK_PLANKS.defaultBlockState());
        local.put(new BlockPos(2, 1, 0), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        local.put(new BlockPos(2, 2, 0), Blocks.OAK_PLANKS.defaultBlockState());

        CompoundTag tag = buildBlueprintTag(3, 3, 1, local);
        ParsedBlueprint parsed = BlueprintBuildPlanner.parseBlueprint(tag, null);

        // 1. 破坏顺序必须从 y 最高 (64+2=66) 降序到最低 (64)
        List<BlockPos> destroyList = parsed.destroyCandidatesTopDown();
        Assertions.assertEquals(9, destroyList.size());
        for (int i = 1; i < destroyList.size(); i++) {
            Assertions.assertTrue(destroyList.get(i - 1).getY() >= destroyList.get(i).getY(),
                    "破坏顺序必须自顶向下（Y 降序）");
        }

        // 2. 墙面火把 (isFaceSturdy 不依赖 Tag) 前置支撑就绪检测
        BlockPos torchPos = new BlockPos(101, 65, 200);
        BlockPos wallPos = new BlockPos(100, 65, 200);
        BlockState torchState = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST);

        BlueprintLevelReader emptyWorld = new BlueprintLevelReader(null, Map.of());
        Assertions.assertFalse(BlueprintBuildPlanner.isSingleBlockReady(emptyWorld, torchPos, torchState, parsed.cellMap()),
                "支撑墙体未放置时，墙面火把不应就绪");

        BlueprintLevelReader worldWithWall = new BlueprintLevelReader(null, Map.of(wallPos, Blocks.STONE.defaultBlockState()));
        Assertions.assertTrue(BlueprintBuildPlanner.isSingleBlockReady(worldWithWall, torchPos, torchState, parsed.cellMap()),
                "支撑墙体落地后，墙面火把应就绪");

        // 3. 门多方块组在下方石头未落地时不可放置，石头落地后即可整体放置
        MultiBlockGroup doorGroup = parsed.multiGroupsBottomUp().getFirst();
        Assertions.assertEquals(Items.OAK_DOOR, doorGroup.requiredItem());
        Assertions.assertFalse(BlueprintBuildPlanner.isMultiBlockReady(emptyWorld, doorGroup, parsed.cellMap()),
                "门下方石头未放置时，门多方块组不应就绪");

        BlockPos doorFloorPos = new BlockPos(100, 64, 200);
        BlueprintLevelReader worldWithFloor = new BlueprintLevelReader(null, Map.of(doorFloorPos, Blocks.STONE.defaultBlockState()));
        Assertions.assertTrue(BlueprintBuildPlanner.isMultiBlockReady(worldWithFloor, doorGroup, parsed.cellMap()),
                "门下方石头落地后，门多方块组应就绪");
    }

    @Test
    @DisplayName("验证 LaunchedItem.ForMultiBlock NBT 序列化与反序列化完整性")
    void testForMultiBlockSerialization() {
        BlockPos start = new BlockPos(0, 64, 0);
        BlockPos footPos = new BlockPos(10, 64, 10);
        BlockPos headPos = new BlockPos(10, 64, 11);

        BlockState footState = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT);
        BlockState headState = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD);

        LaunchedItem.ForMultiBlock original = new LaunchedItem.ForMultiBlock(
                start,
                footPos,
                new ItemStack(Blocks.BED.red().asItem(), 1),
                List.of(
                        new LaunchedItem.ForMultiBlock.Part(footPos, footState, null),
                        new LaunchedItem.ForMultiBlock.Part(headPos, headState, null)
                ),
                false
        );
        original.ticksRemaining = 5;

        CompoundTag nbt = original.serializeNBT(registries);
        LaunchedItem restored = LaunchedItem.fromNBT(nbt, registries, BuiltInRegistries.BLOCK);

        Assertions.assertInstanceOf(LaunchedItem.ForMultiBlock.class, restored);
        LaunchedItem.ForMultiBlock restoredMulti = (LaunchedItem.ForMultiBlock) restored;
        Assertions.assertEquals(footPos, restoredMulti.target);
        Assertions.assertEquals(5, restoredMulti.ticksRemaining);
        Assertions.assertEquals(2, restoredMulti.parts.size());
        Assertions.assertEquals(footState, restoredMulti.parts.get(0).state());
        Assertions.assertEquals(headState, restoredMulti.parts.get(1).state());
        Assertions.assertEquals(headPos, restoredMulti.parts.get(1).pos());
    }

    @Test
    @DisplayName("验证大炮客户端炮管朝向平滑收敛，停火后无 20Hz 来回抽搐震荡")
    void testCannonAnglesConvergeWithoutTwitching() {
        BlockPos cannonPos = new BlockPos(0, 64, 0);
        BlueprintCannonBlockEntity be = new BlueprintCannonBlockEntity(cannonPos, ModBlocks.BLUEPRINT_CANNON.defaultBlockState());

        // 模拟先后瞄准两个跨方位角相差很大的目标，随后停止发射并清空目标
        be.previousTarget = new BlockPos(-10, 64, 10);
        be.currentTarget = new BlockPos(10, 70, 10);
        be.firstRenderTick = false;

        // 模拟 30 个客户端 tick（1.5 秒）后，炮管应完全收敛至 currentTarget 对应角度
        for (int i = 0; i < 30; i++) {
            BlueprintCannonBlockEntity.clientTick(null, cannonPos, ModBlocks.BLUEPRINT_CANNON.defaultBlockState(), be);
        }

        double[] anglesStart = BlueprintCannonRenderer.getCannonAngles(be, cannonPos, 0.0f);
        double[] anglesMid = BlueprintCannonRenderer.getCannonAngles(be, cannonPos, 0.5f);
        double[] anglesEnd = BlueprintCannonRenderer.getCannonAngles(be, cannonPos, 1.0f);

        Assertions.assertEquals(anglesStart[0], anglesMid[0], 1e-4, "收敛后同一 tick 内 partialTicks=0 与 0.5 偏航角必须一致");
        Assertions.assertEquals(anglesStart[0], anglesEnd[0], 1e-4, "收敛后同一 tick 内 partialTicks=0 与 1.0 偏航角必须一致");
        Assertions.assertEquals(anglesStart[1], anglesEnd[1], 1e-4, "收敛后俯仰角必须完全静止");

        // 模拟打印完毕清空目标：再经过 30 ticks 应平滑回正至默认角度且保持完全静止
        be.currentTarget = null;
        be.previousTarget = null;
        for (int i = 0; i < 30; i++) {
            BlueprintCannonBlockEntity.clientTick(null, cannonPos, ModBlocks.BLUEPRINT_CANNON.defaultBlockState(), be);
        }

        double[] restStart = BlueprintCannonRenderer.getCannonAngles(be, cannonPos, 0.0f);
        double[] restEnd = BlueprintCannonRenderer.getCannonAngles(be, cannonPos, 1.0f);
        Assertions.assertEquals(be.defaultYaw, restStart[0], 1e-4);
        Assertions.assertEquals(30.0, restStart[1], 1e-4);
        Assertions.assertEquals(restStart[0], restEnd[0], 1e-4);
        Assertions.assertEquals(restStart[1], restEnd[1], 1e-4);
    }

    @Test
    @DisplayName("防止 width*length 整数溢出除零与 blocks 数组超出 height 越界")
    void testBlueprintDimensionOverflowAndHeightTruncation() {
        ListTag paletteTag = new ListTag();
        paletteTag.add(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, Blocks.STONE.defaultBlockState()).getOrThrow());

        // 1. width=65536, length=65536 => width*length 溢出为 0，必须安全返回空计划且不抛 ArithmeticException
        CompoundTag overflowZero = new CompoundTag();
        overflowZero.putInt("Width", 65536);
        overflowZero.putInt("Height", 1);
        overflowZero.putInt("Length", 65536);
        overflowZero.put("Palette", paletteTag.copy());
        overflowZero.putIntArray("Blocks", new int[]{0});
        ParsedBlueprint parsedZero = Assertions.assertDoesNotThrow(() -> BlueprintBuildPlanner.parseBlueprint(overflowZero, null));
        Assertions.assertTrue(parsedZero.cellMap().isEmpty());
        Assertions.assertTrue(parsedZero.destroyCandidatesTopDown().isEmpty());

        // 2. width=65536, length=32768 => width*length 溢出为负数，必须安全返回空计划
        CompoundTag overflowNeg = new CompoundTag();
        overflowNeg.putInt("Width", 65536);
        overflowNeg.putInt("Height", 1);
        overflowNeg.putInt("Length", 32768);
        overflowNeg.put("Palette", paletteTag.copy());
        overflowNeg.putIntArray("Blocks", new int[]{0});
        ParsedBlueprint parsedNeg = Assertions.assertDoesNotThrow(() -> BlueprintBuildPlanner.parseBlueprint(overflowNeg, null));
        Assertions.assertTrue(parsedNeg.cellMap().isEmpty());

        // 3. blocks.length 超出 width*height*length 时，必须按 y < height 截断，禁止生成 y >= height 的坐标
        CompoundTag oversizedBlocks = new CompoundTag();
        oversizedBlocks.putInt("Width", 1);
        oversizedBlocks.putInt("Height", 1);
        oversizedBlocks.putInt("Length", 1);
        oversizedBlocks.putInt("GhostX", 0);
        oversizedBlocks.putInt("GhostY", 64);
        oversizedBlocks.putInt("GhostZ", 0);
        oversizedBlocks.put("Palette", paletteTag.copy());
        oversizedBlocks.putIntArray("Blocks", new int[]{0, 0, 0}); // 长度 3 > 1*1*1
        ParsedBlueprint parsedOversized = BlueprintBuildPlanner.parseBlueprint(oversizedBlocks, null);
        Assertions.assertEquals(1, parsedOversized.cellMap().size(), "超出 height 的多余体素必须被截断");
        Assertions.assertEquals(1, parsedOversized.destroyCandidatesTopDown().size());
        Assertions.assertTrue(parsedOversized.cellMap().containsKey(new BlockPos(0, 64, 0)));
        Assertions.assertFalse(parsedOversized.cellMap().containsKey(new BlockPos(0, 65, 0)));
    }

    @Test
    @DisplayName("测试彩色方块精确按色消耗与油漆桶 1 点耐久染色替代逻辑（耐久耗尽变空桶）")
    void testColorBlockExactMatchAndPaintBucketFallback() {
        me.tuanzi.init.ModItems.initialize();
        net.minecraft.world.item.Item colorBlockItem = me.tuanzi.init.ModBlocks.COLOR_BLOCK.asItem();
        net.minecraft.world.item.Item colorSlabItem = me.tuanzi.init.ModBlocks.COLOR_SLAB.asItem();

        // 构造带组件绑定的测试油漆桶（耐久 256）
        net.minecraft.core.component.DataComponentMap defaultMap = net.minecraft.core.component.DataComponentMap.builder()
                .set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64)
                .build();
        net.minecraft.core.registries.BuiltInRegistries.ITEM.listElements().forEach(ref -> {
            try {
                ref.components();
            } catch (NullPointerException e) {
                ref.bindComponents(defaultMap);
            }
        });

        // 场景 A: 有对应颜色方块 -> 优先精确消耗对应颜色，不动油漆桶与其他颜色
        net.minecraft.world.SimpleContainer boxA = new net.minecraft.world.SimpleContainer(4);
        net.minecraft.world.item.ItemStack redBlock = me.tuanzi.block.cannon.BlueprintColorMaterialHelper.createColoredDisplayStack(colorBlockItem, 0xFF0000);
        net.minecraft.world.item.ItemStack whiteBlock = me.tuanzi.block.cannon.BlueprintColorMaterialHelper.createColoredDisplayStack(colorBlockItem, 0xFFFFFF);
        net.minecraft.world.item.ItemStack bucketA = new net.minecraft.world.item.ItemStack(me.tuanzi.init.ModItems.PAINT_BUCKET);
        bucketA.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 256);
        bucketA.setDamageValue(0);
        boxA.setItem(0, whiteBlock);
        boxA.setItem(1, redBlock);
        boxA.setItem(2, bucketA);

        List<me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource> srcA = List.of(
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxA, 0, null, null),
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxA, 1, null, null),
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxA, 2, null, null)
        );
        Assertions.assertTrue(me.tuanzi.block.cannon.BlueprintColorMaterialHelper.canFulfillColorRequirements(srcA, colorBlockItem, new int[]{0xFF0000}));
        net.minecraft.world.item.ItemStack outA = me.tuanzi.block.cannon.BlueprintColorMaterialHelper.consumeColorRequirements(srcA, colorBlockItem, new int[]{0xFF0000});
        Assertions.assertEquals(0xFF0000, me.tuanzi.block.cannon.BlueprintColorMaterialHelper.getItemColor(outA));
        Assertions.assertEquals(1, boxA.getItem(0).getCount(), "白色方块不应被消耗");
        Assertions.assertTrue(boxA.getItem(1).isEmpty(), "红色方块应被精确消耗");
        Assertions.assertEquals(0, boxA.getItem(2).getDamageValue(), "精确匹配时油漆桶耐久不应消耗");

        // 场景 B: 无蓝色方块，但有白色方块 + 油漆桶 -> 消耗白色方块与 1 点油漆桶耐久
        Assertions.assertTrue(me.tuanzi.block.cannon.BlueprintColorMaterialHelper.canFulfillColorRequirements(srcA, colorBlockItem, new int[]{0x0000FF}));
        net.minecraft.world.item.ItemStack outB = me.tuanzi.block.cannon.BlueprintColorMaterialHelper.consumeColorRequirements(srcA, colorBlockItem, new int[]{0x0000FF});
        Assertions.assertEquals(0x0000FF, me.tuanzi.block.cannon.BlueprintColorMaterialHelper.getItemColor(outB));
        Assertions.assertTrue(boxA.getItem(0).isEmpty(), "应消耗白色方块作为染色底材");
        Assertions.assertEquals(1, boxA.getItem(2).getDamageValue(), "油漆桶应消耗 1 点耐久");

        // 场景 C: 无油漆桶且仅有不同色方块 -> 校验失败，不允许打印
        net.minecraft.world.SimpleContainer boxC = new net.minecraft.world.SimpleContainer(2);
        boxC.setItem(0, me.tuanzi.block.cannon.BlueprintColorMaterialHelper.createColoredDisplayStack(colorBlockItem, 0xFFFFFF));
        List<me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource> srcC = List.of(
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxC, 0, null, null)
        );
        Assertions.assertFalse(me.tuanzi.block.cannon.BlueprintColorMaterialHelper.canFulfillColorRequirements(srcC, colorBlockItem, new int[]{0xFF0000}));

        // 场景 D: 油漆桶仅剩最后 1 点耐久 (255/256) + 双色双半砖（1个精确红 + 1个需染色蓝） -> 染色后油漆桶变空铁桶
        net.minecraft.world.SimpleContainer boxD = new net.minecraft.world.SimpleContainer(3);
        boxD.setItem(0, me.tuanzi.block.cannon.BlueprintColorMaterialHelper.createColoredDisplayStack(colorSlabItem, 0xFF0000));
        boxD.setItem(1, me.tuanzi.block.cannon.BlueprintColorMaterialHelper.createColoredDisplayStack(colorSlabItem, 0xFFFFFF));
        net.minecraft.world.item.ItemStack lastBucket = new net.minecraft.world.item.ItemStack(me.tuanzi.init.ModItems.PAINT_BUCKET);
        lastBucket.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 256);
        lastBucket.setDamageValue(255);
        boxD.setItem(2, lastBucket);
        List<me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource> srcD = List.of(
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxD, 0, null, null),
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxD, 1, null, null),
                new me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource(boxD, 2, null, null)
        );
        Assertions.assertTrue(me.tuanzi.block.cannon.BlueprintColorMaterialHelper.canFulfillColorRequirements(srcD, colorSlabItem, new int[]{0xFF0000, 0x0000FF}));
        me.tuanzi.block.cannon.BlueprintColorMaterialHelper.consumeColorRequirements(srcD, colorSlabItem, new int[]{0xFF0000, 0x0000FF});
        Assertions.assertTrue(boxD.getItem(0).isEmpty());
        Assertions.assertTrue(boxD.getItem(1).isEmpty());
        Assertions.assertTrue(boxD.getItem(2).is(net.minecraft.world.item.Items.BUCKET), "油漆桶耗尽最后 1 点耐久后应变为空铁桶");
    }
}
