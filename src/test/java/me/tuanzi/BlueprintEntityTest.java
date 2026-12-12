package me.tuanzi;

import me.tuanzi.block.cannon.BlueprintEntityHelper;
import me.tuanzi.block.cannon.BlueprintEntityHelper.EntityRequirement;
import me.tuanzi.block.cannon.BlueprintEntityHelper.TransformedEntity;
import me.tuanzi.block.entity.BlueprintCannonBlockEntity.ContainerSource;
import me.tuanzi.init.ModItems;
import me.tuanzi.util.ItemStackNbtHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

public class BlueprintEntityTest {

    private static HolderLookup.Provider registries;

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModItems.initialize();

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

    @Test
    @DisplayName("测试实体分类与过滤规则：临时实体与活体生物过滤")
    void testEntityClassification() {
        // 1. 临时/环境实体必须被忽略
        Assertions.assertTrue(BlueprintEntityHelper.isIgnoredEntity("minecraft:item"), "掉落物应被忽略");
        Assertions.assertTrue(BlueprintEntityHelper.isIgnoredEntity("minecraft:arrow"), "箭矢投射物应被忽略");
        Assertions.assertTrue(BlueprintEntityHelper.isIgnoredEntity("minecraft:experience_orb"), "经验球应被忽略");
        Assertions.assertTrue(BlueprintEntityHelper.isIgnoredEntity("minecraft:lightning_bolt"), "闪电应被忽略");
        Assertions.assertTrue(BlueprintEntityHelper.isIgnoredEntity("tuanzis_mod:seat"), "模组座椅虚拟实体应被忽略");

        // 2. 非活体建筑实体可直接打印
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:item_frame"), "展示框可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:glow_item_frame"), "发光展示框可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:painting"), "画可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:armor_stand"), "盔甲架可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:oak_boat"), "橡木船可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:chest_minecart"), "运输矿车可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:end_crystal"), "末影水晶可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:cushion"), "坐垫可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("tuanzis_mod:trial_dummy"), "试炼假人可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("tuanzis_mod:scarecrow"), "稻草人可打印");
        Assertions.assertTrue(BlueprintEntityHelper.isBuildableNonLivingEntity("tuanzis_mod:glass_item_frame"), "玻璃展示框可打印");

        // 3. 活体生物（如猪、村民）在无创造核心时不可按非活体方式直接打印
        Assertions.assertFalse(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:pig"), "普通活体生物不可在非活体白名单中");
        Assertions.assertFalse(BlueprintEntityHelper.isBuildableNonLivingEntity("minecraft:villager"), "村民不可在非活体白名单中");
    }

    @Test
    @DisplayName("测试物品展示框亚像素几何变换与锚点方块反推（包含垂直墙面与天花板模式）")
    void testItemFrameTransformAndBlockPos() {
        // 1. 垂直墙面展示框：SOUTH 挂在方块 (2, 64, 1) 的 SOUTH 面，精确坐标 (2.5, 64.5, 1.96875)
        CompoundTag wallTag = new CompoundTag();
        wallTag.putString("id", "minecraft:item_frame");
        wallTag.putByte("Facing", (byte) Direction.SOUTH.get3DDataValue());
        wallTag.putByte("ItemRotation", (byte) 2);

        ListTag wallPos = new ListTag();
        wallPos.add(DoubleTag.valueOf(2.5));
        wallPos.add(DoubleTag.valueOf(64.5));
        wallPos.add(DoubleTag.valueOf(1.96875));
        wallTag.put("Pos", wallPos);

        int width = 5;
        int height = 5;
        int length = 5;
        // 顺时针旋转 90 度 (rotationIdx=1)
        TransformedEntity wallTransformed = BlueprintEntityHelper.transformEntity(
                wallTag, width, height, length, BlockPos.ZERO, BlockPos.ZERO, 1, false, registries
        );

        // SOUTH 顺时针旋转 90 度为 WEST
        Assertions.assertEquals(Direction.WEST, wallTransformed.facing(), "SOUTH 顺时针旋转 90 度应为 WEST");
        // 垂直墙面上展示框朝向改变，物品相对于展示框的 ItemRotation 保持原样 (2)
        Assertions.assertEquals((byte) 2, wallTransformed.transformedNbt().getByteOr("ItemRotation", (byte) 0), "垂直墙面展示框 ItemRotation 保持原值");
        Assertions.assertNotNull(wallTransformed.targetBlockPos());
        Assertions.assertTrue(wallTransformed.exactPos().distanceToSqr(Vec3.atCenterOf(wallTransformed.targetBlockPos())) < 2.0, "锚点方块必须紧邻展示框");

        // 2. 天花板展示框 (UP 朝向)：旋转蓝图时内部物品的 ItemRotation 应该跟随顺时针旋转
        CompoundTag ceilingTag = new CompoundTag();
        ceilingTag.putString("id", "minecraft:item_frame");
        ceilingTag.putByte("Facing", (byte) Direction.UP.get3DDataValue());
        ceilingTag.putByte("ItemRotation", (byte) 2);

        ListTag ceilingPos = new ListTag();
        ceilingPos.add(DoubleTag.valueOf(2.5));
        ceilingPos.add(DoubleTag.valueOf(64.03125));
        ceilingPos.add(DoubleTag.valueOf(2.5));
        ceilingTag.put("Pos", ceilingPos);

        TransformedEntity ceilingTransformed = BlueprintEntityHelper.transformEntity(
                ceilingTag, width, height, length, BlockPos.ZERO, BlockPos.ZERO, 1, false, registries
        );

        Assertions.assertEquals(Direction.UP, ceilingTransformed.facing(), "天花板展示框朝向依然为 UP");
        // 旋转 90 度，ItemRotation 累加 2: (2 + 2) % 8 = 4
        Assertions.assertEquals((byte) 4, ceilingTransformed.transformedNbt().getByteOr("ItemRotation", (byte) 0), "天花板展示框 ItemRotation 随蓝图旋转");
    }

    @Test
    @DisplayName("测试奇偶尺寸画作的几何变换与锚点反推")
    void testPaintingTransformAndAnchor() {
        CompoundTag rawTag = new CompoundTag();
        rawTag.putString("id", "minecraft:painting");
        rawTag.putByte("facing", (byte) Direction.NORTH.get2DDataValue());
        rawTag.putString("variant", "minecraft:courbet"); // 2x1 尺寸

        // 原始 Pos 位于 (2.0, 64.5, 3.03125)
        ListTag posList = new ListTag();
        posList.add(DoubleTag.valueOf(2.0));
        posList.add(DoubleTag.valueOf(64.5));
        posList.add(DoubleTag.valueOf(3.03125));
        rawTag.put("Pos", posList);

        int width = 6;
        int height = 6;
        int length = 6;
        // 顺时针 180 度旋转 (rotationIdx=2)，叠加基准偏移 (10, 20, 30)
        TransformedEntity transformed = BlueprintEntityHelper.transformEntity(
                rawTag, width, height, length, new BlockPos(10, 20, 30), BlockPos.ZERO, 2, false, registries
        );

        // NORTH 旋转 180 度为 SOUTH
        Assertions.assertEquals(Direction.SOUTH, transformed.facing(), "NORTH 顺时针旋转 180 度应为 SOUTH");
        Assertions.assertNotNull(transformed.targetBlockPos(), "画作反推的 targetBlockPos 不得为空");
        // 验证坐标偏移是否已正确叠加大炮基准偏移 (10, 20, 30)
        Assertions.assertTrue(transformed.exactPos().y() >= 84.0 && transformed.exactPos().y() <= 85.0, "Y 坐标应正确加上基准偏移");
    }

    @Test
    @DisplayName("测试实体需求提取：展示框镶嵌物品、盔甲架装备与稻草人免扣规则")
    void testRequirementExtraction() {
        CompoundTag frameNbt = new CompoundTag();
        // 使用 ItemStackNbtHelper 写出标准格式的钻石剑 Tag
        ItemStack swordStack = new ItemStack(Items.DIAMOND_SWORD);
        frameNbt.put("Item", ItemStackNbtHelper.write(registries, swordStack));

        List<EntityRequirement> frameReqs = BlueprintEntityHelper.extractRequirements("minecraft:item_frame", frameNbt, registries);
        Assertions.assertEquals(2, frameReqs.size(), "展示框应需要本体和嵌物共2项需求");
        Assertions.assertEquals(Items.ITEM_FRAME, frameReqs.get(0).template().getItem(), "第1项为展示框");
        Assertions.assertEquals(Items.DIAMOND_SWORD, frameReqs.get(1).template().getItem(), "第2项为镶嵌的钻石剑");

        // 构造稻草人
        CompoundTag scarecrowNbt = new CompoundTag();
        CompoundTag equipment = new CompoundTag();
        // 稻草人头部为雕刻过的南瓜
        equipment.put("head", ItemStackNbtHelper.write(registries, new ItemStack(Items.CARVED_PUMPKIN)));
        // 稻草人胸甲为铁胸甲
        equipment.put("chest", ItemStackNbtHelper.write(registries, new ItemStack(Items.IRON_CHESTPLATE)));
        scarecrowNbt.put("equipment", equipment);

        List<EntityRequirement> scarecrowReqs = BlueprintEntityHelper.extractRequirements("tuanzis_mod:scarecrow", scarecrowNbt, registries);
        // 稻草人本体 + 铁胸甲 = 2项（头部南瓜天生自带，免扣）
        Assertions.assertEquals(2, scarecrowReqs.size(), "稻草人头部南瓜免扣，仅本体+胸甲共2项需求");
        boolean hasPumpkin = scarecrowReqs.stream().anyMatch(r -> r.template().is(Items.CARVED_PUMPKIN));
        Assertions.assertFalse(hasPumpkin, "稻草人需求中严禁出现免扣的头部南瓜");
    }

    @Test
    @DisplayName("测试原子化预留与扣除机制：材料全齐扣除、缺料回滚防刷、多槽位预占")
    void testAtomicReservationAndConsumption() {
        // 创建模拟容器：存放 1 个盔甲架、1 个铁胸甲（故意不放钻石剑）
        SimpleContainer container = new SimpleContainer(5);
        container.setItem(0, new ItemStack(Items.ARMOR_STAND, 1));
        container.setItem(1, new ItemStack(Items.IRON_CHESTPLATE, 1));

        List<ContainerSource> sources = new ArrayList<>();
        sources.add(new ContainerSource(container, 0, null, null));
        sources.add(new ContainerSource(container, 1, null, null));
        sources.add(new ContainerSource(container, 2, null, null));

        // 需求：盔甲架本体 + 铁胸甲 + 钻石剑
        List<EntityRequirement> reqs = new ArrayList<>();
        reqs.add(new EntityRequirement("BASE", new ItemStack(Items.ARMOR_STAND)));
        reqs.add(new EntityRequirement("EQ_chest", new ItemStack(Items.IRON_CHESTPLATE)));
        reqs.add(new EntityRequirement("EQ_mainhand", new ItemStack(Items.DIAMOND_SWORD))); // 箱内没有！

        Map<String, ItemStack> consumedItems = new HashMap<>();

        // 1. 尝试原子预留：因缺少钻石剑，应预留失败并返回 false，容器内物品丝毫不动
        boolean success = BlueprintEntityHelper.tryReserveAndConsume(sources, reqs, false, consumedItems);
        Assertions.assertFalse(success, "缺少武器时，原子扣料必须整体失败");
        Assertions.assertEquals(1, container.getItem(0).getCount(), "扣料失败后盔甲架数量不得减少");
        Assertions.assertEquals(1, container.getItem(1).getCount(), "扣料失败后铁胸甲数量不得减少");
        Assertions.assertTrue(consumedItems.isEmpty(), "扣料失败后输出 map 必须为空");

        // 2. 补齐钻石剑到容器第 2 槽位
        container.setItem(2, new ItemStack(Items.DIAMOND_SWORD, 1));

        // 再次原子扣除
        success = BlueprintEntityHelper.tryReserveAndConsume(sources, reqs, false, consumedItems);
        Assertions.assertTrue(success, "材料全齐时，原子扣料必须成功");
        Assertions.assertEquals(3, consumedItems.size(), "必须扣除本体、胸甲、武器共3件物品");

        // 验证容器扣除结果
        Assertions.assertTrue(container.getItem(0).isEmpty(), "盔甲架已被扣除");
        Assertions.assertTrue(container.getItem(1).isEmpty(), "胸甲已被扣除");
        Assertions.assertTrue(container.getItem(2).isEmpty(), "钻石剑已被扣除");

        // 3. 测试多手持相同物品时，不会重叠扣取同一个单件槽位
        SimpleContainer singleItemChest = new SimpleContainer(2);
        singleItemChest.setItem(0, new ItemStack(Items.STICK, 1)); // 仅有1根木棍

        List<ContainerSource> singleSource = new ArrayList<>();
        singleSource.add(new ContainerSource(singleItemChest, 0, null, null));
        singleSource.add(new ContainerSource(singleItemChest, 1, null, null));

        List<EntityRequirement> doubleStickReq = new ArrayList<>();
        doubleStickReq.add(new EntityRequirement("HAND1", new ItemStack(Items.STICK)));
        doubleStickReq.add(new EntityRequirement("HAND2", new ItemStack(Items.STICK))); // 需要2根

        Map<String, ItemStack> stickConsumed = new HashMap<>();
        boolean doubleStickSuccess = BlueprintEntityHelper.tryReserveAndConsume(singleSource, doubleStickReq, false, stickConsumed);
        Assertions.assertFalse(doubleStickSuccess, "箱内只有1根木棍但需求2根时，严禁超额扣料");
        Assertions.assertEquals(1, singleItemChest.getItem(0).getCount(), "单件木棍应完好无损保留");
        Assertions.assertTrue(stickConsumed.isEmpty(), "扣料失败后输出 map 必须为空");
    }

    @Test
    @DisplayName("测试安全 NBT 净化：车船内部物资清空与试炼假人耐久继承")
    void testSanitizedNbt() {
        CompoundTag chestBoatTag = new CompoundTag();
        chestBoatTag.putString("id", "minecraft:chest_boat");
        // 模拟蓝图录制时船体内装有大量金块
        ListTag itemsTag = new ListTag();
        CompoundTag goldStack = new CompoundTag();
        goldStack.putString("id", "minecraft:gold_block");
        goldStack.putInt("count", 64);
        itemsTag.add(goldStack);
        chestBoatTag.put("Items", itemsTag);
        chestBoatTag.put("UUID", new IntArrayTag(new int[]{1, 2, 3, 4}));

        // 1. 在非创造核心（isCreativeCore = false）下净化
        CompoundTag sanitized = BlueprintEntityHelper.buildSanitizedEntityNbt(chestBoatTag, "minecraft:chest_boat", Collections.emptyMap(), false, registries);
        Assertions.assertFalse(sanitized.contains("Items"), "生存模式打印车船必须清空内部掉落物容器，严禁刷物");
        Assertions.assertFalse(sanitized.contains("UUID"), "UUID 必须剥离，防止与蓝图原世界实体冲突");

        // 2. 在有创造核心（isCreativeCore = true）下净化
        CompoundTag creativeSanitized = BlueprintEntityHelper.buildSanitizedEntityNbt(chestBoatTag, "minecraft:chest_boat", Collections.emptyMap(), true, registries);
        Assertions.assertTrue(creativeSanitized.contains("Items"), "创造核心模式应完整保留容器内物资");
        Assertions.assertFalse(creativeSanitized.contains("UUID"), "即使创造核心模式下 UUID 也必须剥离");

        // 3. 试炼假人耐久继承
        ItemStack consumedDummy = new ItemStack(ModItems.TRIAL_DUMMY);
        consumedDummy.set(DataComponents.DAMAGE, 10); // 损耗 10 耐久，剩余 22
        Map<String, ItemStack> dummyConsumed = Collections.singletonMap("BASE", consumedDummy);

        CompoundTag dummyRawTag = new CompoundTag();
        dummyRawTag.putString("id", "tuanzis_mod:trial_dummy");

        CompoundTag dummySanitized = BlueprintEntityHelper.buildSanitizedEntityNbt(dummyRawTag, "tuanzis_mod:trial_dummy", dummyConsumed, false, registries);
        Assertions.assertEquals(22, dummySanitized.getIntOr("TrialDummyDurability", 0), "试炼假人必须精准继承扣除物品的真实耐久（32 - 10 = 22）");
    }
}
