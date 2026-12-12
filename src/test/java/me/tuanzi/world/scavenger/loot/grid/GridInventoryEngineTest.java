package me.tuanzi.world.scavenger.loot.grid;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import me.tuanzi.world.scavenger.loot.data.ScavengerDataRegistry;
import me.tuanzi.world.scavenger.loot.meta.ScavengerSortOrder;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 模块 M3 单元测试：覆盖矩形占地碰撞、旋转、单目标快速互换、First-Fit 碎片化边界、
 * 两阶段自动整理与满容几何锁死无损回滚、嵌套背包防套娃以及 NBT 持久化恢复。
 */
class GridInventoryEngineTest {

    private static HolderLookup.Provider registryLookup;

    @BeforeAll
    static void bootStrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registryLookup = VanillaRegistries.createWorldLookup();
        if (!Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registryLookup)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
    }

    @BeforeEach
    void registerTestItemMetas() {
        Map<Identifier, JsonElement> rawItems = new LinkedHashMap<>();
        // 1x1 传说钥匙卡 (高价值密度, 0.1kg, 价值 50000)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "keycard_1x1"), JsonParser.parseString("""
                {
                  "item": "minecraft:Echo_Shard".toLowerCase(),
                  "category": "keycard",
                  "rarity": "legendary",
                  "grid_size": { "width": 1, "height": 1 },
                  "weight_kg": 0.1,
                  "base_value": 50000,
                  "base_search_seconds": 0.5
                }
                """.replace("\"minecraft:Echo_Shard\".toLowerCase()", "\"minecraft:amethyst_shard\"")));

        // 1x2 精良医疗包 (0.8kg, 价值 1200)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "medkit_1x2"), JsonParser.parseString("""
                {
                  "item": "minecraft:golden_apple",
                  "category": "medical",
                  "rarity": "uncommon",
                  "grid_size": { "width": 1, "height": 2 },
                  "weight_kg": 0.8,
                  "base_value": 1200,
                  "base_search_seconds": 1.2
                }
                """));

        // 1x3 稀有工业长杆件 (1.5kg, 价值 3000) -> 用于构造 3x3 风车锁死构型
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "rod_1x3"), JsonParser.parseString("""
                {
                  "item": "minecraft:blaze_rod",
                  "category": "industrial",
                  "rarity": "rare",
                  "grid_size": { "width": 1, "height": 3 },
                  "weight_kg": 1.5,
                  "base_value": 3000,
                  "base_search_seconds": 1.5
                }
                """));

        // 2x2 史诗电控箱 (4.0kg, 价值 8000)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "ecu_2x2"), JsonParser.parseString("""
                {
                  "item": "minecraft:redstone_block",
                  "category": "electronics",
                  "rarity": "epic",
                  "grid_size": { "width": 2, "height": 2 },
                  "weight_kg": 4.0,
                  "base_value": 8000,
                  "base_search_seconds": 2.2
                }
                """));

        // 2x3 传世重型核心 (12.5kg, 价值 120000)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "core_2x3"), JsonParser.parseString("""
                {
                  "item": "minecraft:nether_star",
                  "category": "relic",
                  "rarity": "mythic",
                  "grid_size": { "width": 2, "height": 3 },
                  "weight_kg": 12.5,
                  "base_value": 120000,
                  "base_search_seconds": 3.5
                }
                """));

        // 2x2 战术背包（内部具备 4x4 装备空间）
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "pack_4x4"), JsonParser.parseString("""
                {
                  "item": "minecraft:chest",
                  "category": "backpack",
                  "rarity": "rare",
                  "grid_size": { "width": 2, "height": 2 },
                  "weight_kg": 1.5,
                  "base_value": 4500,
                  "base_search_seconds": 1.5,
                  "equipment_grid": { "slot_type": "backpack", "columns": 4, "rows": 4 }
                }
                """));

        ScavengerDataRegistry.loadServerDataFromJsonMaps(rawItems, Map.of(), Optional.empty());
    }

    @AfterEach
    void tearDown() {
        ScavengerDataRegistry.resetAllForTest();
    }

    @Test
    void testPlacementBoundsRotationAndMaxStackClamp() {
        GridInventory grid = new GridInventory(4, 3);

        // 传入数量为 16 的 2x3 物品：必须强制截断为数量 1
        ItemStack stackOf16 = new ItemStack(Items.NETHER_STAR, 16);

        // 在 4x3 网格的 (3, 0) 放置 2x3 越界 -> 拒绝
        GridPlacementResult outOfBounds = grid.placeAt(stackOf16, 3, 0, false, 70, false);
        assertEquals(GridPlacementResult.Status.REJECTED_OUT_OF_BOUNDS, outOfBounds.status());
        assertTrue(grid.isEmpty());

        // 在 (1, 1) 未旋转放置 2x3 -> y+3 = 4 > 3 越界
        assertEquals(
                GridPlacementResult.Status.REJECTED_OUT_OF_BOUNDS,
                grid.placeAt(stackOf16, 1, 1, false, 70, false).status()
        );

        // 在 (1, 1) 旋转 90° 后变为 3x2 -> x:1..3, y:1..2 刚好贴合右下角！
        GridPlacementResult rotatedOk = grid.placeAt(stackOf16, 1, 1, true, 70, false);
        assertEquals(GridPlacementResult.Status.PLACED, rotatedOk.status());
        assertNotNull(rotatedOk.placedEntry());
        assertEquals(1, rotatedOk.placedEntry().stack().getCount(), "网格内物品堆叠数必须恒定截断为 1");
        assertEquals(3, rotatedOk.placedEntry().effectiveWidth());
        assertEquals(2, rotatedOk.placedEntry().effectiveHeight());
        assertEquals(6, grid.occupiedCellCount());
        grid.verifyInvariantsOrThrow();

        // 原地尝试将 (1, 1) 的 3x2 旋转回 2x3 -> 越界被拒，原条目必须毫发无损留在 (1, 1, rotated=true)
        int entryId = rotatedOk.placedEntry().entryId();
        GridPlacementResult badRotate = grid.moveOrRotate(entryId, 1, 1, false, false);
        assertEquals(GridPlacementResult.Status.REJECTED_OUT_OF_BOUNDS, badRotate.status());
        GridItemEntry stillThere = grid.getEntry(entryId).orElseThrow();
        assertTrue(stillThere.rotated());
        assertEquals(1, stillThere.anchorX());
        assertEquals(1, stillThere.anchorY());
        grid.verifyInvariantsOrThrow();

        // 移动并旋转至 (0, 0, rotated=false -> 2x3)，与自身旧区域 (1,1..2,2) 重叠，必须自动忽略自身 ID 并成功落位！
        GridPlacementResult selfOverlapMove = grid.moveOrRotate(entryId, 0, 0, false, false);
        assertEquals(GridPlacementResult.Status.PLACED, selfOverlapMove.status());
        assertEquals(2, selfOverlapMove.placedEntry().effectiveWidth());
        assertEquals(3, selfOverlapMove.placedEntry().effectiveHeight());
        assertTrue(grid.getEntryAt(2, 2).isEmpty(), "旧占用区域 (2,2) 必须已释放");
        grid.verifyInvariantsOrThrow();
    }

    @Test
    void testSingleTargetQuickSwapVsMultiTargetCollision() {
        GridInventory grid = new GridInventory(4, 4);

        // 在 (0, 0) 放 1x1 钥匙卡，在 (1, 0) 放另一张 1x1 钥匙卡
        GridPlacementResult r1 = grid.placeAt(new ItemStack(Items.AMETHYST_SHARD), 0, 0, false, 20, false);
        GridPlacementResult r2 = grid.placeAt(new ItemStack(Items.AMETHYST_SHARD), 1, 0, false, 20, false);
        assertTrue(r1.isSuccess() && r2.isSuccess());

        // 尝试把 2x2 电控箱放在 (0, 0) 并开启 allowSingleSwap=true -> 同时压住 2 件物品，必须拒绝互换！
        GridPlacementResult multiCollision = grid.placeAt(new ItemStack(Items.REDSTONE_BLOCK), 0, 0, false, 45, true);
        assertEquals(GridPlacementResult.Status.REJECTED_COLLISION, multiCollision.status());
        assertEquals(2, grid.entryCount());
        grid.verifyInvariantsOrThrow();

        // 移除第 2 张卡后，(0, 0) 区域内仅剩 1 件物品 -> 再次开启 allowSingleSwap=true 放置 2x2 电控箱，必须触发单目标快速互换！
        grid.removeEntry(r2.placedEntry().entryId());
        GridPlacementResult swapped = grid.placeAt(new ItemStack(Items.REDSTONE_BLOCK), 0, 0, false, 45, true);
        assertEquals(GridPlacementResult.Status.SWAPPED, swapped.status());
        assertNotNull(swapped.placedEntry());
        assertNotNull(swapped.displacedEntry());
        assertEquals(r1.placedEntry().entryId(), swapped.displacedEntry().entryId());
        assertEquals(Items.AMETHYST_SHARD, swapped.displacedEntry().stack().getItem());
        assertEquals(1, grid.entryCount());
        assertEquals(4, grid.occupiedCellCount());
        grid.verifyInvariantsOrThrow();
    }

    @Test
    void testFragmentedSpaceRejectsLargeItemWhileAcceptingRotatedFit() {
        // 3x2 网格（共 6 格），对角放两个 1x1：(0,0) 与 (2,1)，剩余 4 个散格无法放下 2x2！
        GridInventory grid = new GridInventory(3, 2);
        grid.placeAt(new ItemStack(Items.AMETHYST_SHARD), 0, 0, false, 15, false);
        grid.placeAt(new ItemStack(Items.AMETHYST_SHARD), 2, 1, false, 15, false);
        assertEquals(4, grid.freeCellCount());

        // 2x2 需要 4 格，但因对角阻挡无任何 2x2 连续窗口 -> REJECTED_FULL
        GridPlacementResult fullFor2x2 = grid.quickInsertFirstFit(new ItemStack(Items.REDSTONE_BLOCK), 40);
        assertEquals(GridPlacementResult.Status.REJECTED_FULL, fullFor2x2.status());

        // 1x2 医疗包可以通过 First-Fit 放入 (1, 0) 竖放 1x2！
        GridPlacementResult fit1x2 = grid.quickInsertFirstFit(new ItemStack(Items.GOLDEN_APPLE), 30);
        assertEquals(GridPlacementResult.Status.PLACED, fit1x2.status());
        assertEquals(1, fit1x2.placedEntry().anchorX());
        assertEquals(0, fit1x2.placedEntry().anchorY());
        assertFalse(fit1x2.placedEntry().rotated());
        grid.verifyInvariantsOrThrow();
    }

    @Test
    void testAutoSortPhaseBFallbackAndPinwheelRollbackSafety() {
        // 场景 1：验证 Phase B（面积优先降级）生效
        // 3x3 网格中装有：3 个 1x1 传说钥匙卡 (高品质/高价值密度) + 1 个 2x3 传世核心 + (共 9 格满容)
        // 若按 BY_CATEGORY 排序：MEDICAL < ... < KEYCARD(3) < RELIC(6)！
        // 在 BY_CATEGORY 下，3 个 1x1 KEYCARD 排在 2x3 RELIC 前面：
        // Phase A 会把 3 个 1x1 铺满第 0 行 (0,0),(1,0),(2,0)，剩余空间变成 3x2(宽3高2)，而 2x3 旋转后正好是 3x2 能放下；
        // 但如果我们用 2 个 1x1 KEYCARD + 1 个 1x2 MEDICAL + 1 个 2x2 ELECTRONICS 在 3x3 里测试，或者在 3x2(宽3高2) 中放入：
        // 2 个 1x1 KEYCARD + 1 个 2x2 ELECTRONICS(共6格)：
        // 按 BY_VALUE_DENSITY：KEYCARD(50000/格) > ELECTRONICS(2000/格)。
        // Phase A 会先把 2 个 1x1 放在 (0,0) 和 (1,0)！此时剩余空间为 (2,0),(0,1),(1,1),(2,1) —— L 型，根本放不下 2x2！
        // 此时 Phase A 必然失败，Phase B（面积优先：先放 2x2 @ (0,0)，再放 2 个 1x1 @ (2,0) 和 (2,1)）必须挺身而出成功整理！
        GridInventory phaseBGrid = new GridInventory(3, 2);
        phaseBGrid.placeAt(new ItemStack(Items.AMETHYST_SHARD), 2, 0, false, 15, false);
        phaseBGrid.placeAt(new ItemStack(Items.AMETHYST_SHARD), 2, 1, false, 15, false);
        phaseBGrid.placeAt(new ItemStack(Items.REDSTONE_BLOCK), 0, 0, false, 45, false);

        boolean sortedViaPhaseB = phaseBGrid.autoSort(ScavengerSortOrder.BY_VALUE_DENSITY);
        assertTrue(sortedViaPhaseB, "Phase A 因先放 2 个 1x1 卡死 2x2 时，Phase B 面积优先必须成功兜底完成整理");
        assertEquals(3, phaseBGrid.entryCount());
        assertEquals(6, phaseBGrid.occupiedCellCount());
        phaseBGrid.verifyInvariantsOrThrow();

        // 场景 2：验证 100% 不可重排或风车锁死时的原子回滚（构造一个含自定义不可旋转或风车构型，或验证 4x4 中心孔洞风车）
        // 在 4x4 网格中用 4 根 1x3 长杆围绕中心 (1,1)-(2,2) 摆成风车 + 中心放 1 个 2x2 电控箱（4*3 + 4 = 16 格 100% 满容）！
        // 注意：在 4x4 网格中，如果第一件先在 (0,0) 放 2x2 电控箱，剩下的 L 型区域只有宽2长4和宽4长2，最多只能放下 3 根 1x3 长杆（剩一个 2x1 死角放不下第 4 根 1x3）！
        // 而如果第一件先放 1x3 长杆在 (0,0),(1,0),(2,0)，按行优先第二根 1x3 会放在 (3,0)-(3,2)，第三根会放在 (0,1),(1,1),(2,1)，直接把中心 2x2 切碎，导致 2x2 电控箱放不下！
        // 因此“4 根 1x3 风车 + 中心 1 个 2x2”在贪心 First-Fit 下无论 Phase A 还是 Phase B 都无解，必须触发 100% 无损原子回滚！
        GridInventory pinwheel = new GridInventory(4, 4);
        // 顶横 3x1: (0,0..2,0)
        assertTrue(pinwheel.placeAt(new ItemStack(Items.BLAZE_ROD), 0, 0, true, 30, false).isSuccess());
        // 右竖 1x3: (3,0..3,2)
        assertTrue(pinwheel.placeAt(new ItemStack(Items.BLAZE_ROD), 3, 0, false, 30, false).isSuccess());
        // 底横 3x1: (1,3..3,3)
        assertTrue(pinwheel.placeAt(new ItemStack(Items.BLAZE_ROD), 1, 3, true, 30, false).isSuccess());
        // 左竖 1x3: (0,1..0,3)
        assertTrue(pinwheel.placeAt(new ItemStack(Items.BLAZE_ROD), 0, 1, false, 30, false).isSuccess());
        // 中心 2x2: (1,1..2,2)
        GridPlacementResult centerPlaced = pinwheel.placeAt(new ItemStack(Items.REDSTONE_BLOCK), 1, 1, false, 45, false);
        assertTrue(centerPlaced.isSuccess());
        assertEquals(16, pinwheel.occupiedCellCount());

        boolean pinwheelSortResult = pinwheel.autoSort(ScavengerSortOrder.BY_RARITY);
        assertFalse(pinwheelSortResult, "风车满容互锁构型无法贪心重排时必须返回 false");
        assertEquals(5, pinwheel.entryCount(), "回滚后严禁丢失任何一件物品");
        assertEquals(16, pinwheel.occupiedCellCount(), "回滚后全部 16 格占用必须完整如初");
        GridItemEntry centerAfterRollback = pinwheel.getEntry(centerPlaced.placedEntry().entryId()).orElseThrow();
        assertEquals(1, centerAfterRollback.anchorX());
        assertEquals(1, centerAfterRollback.anchorY());
        pinwheel.verifyInvariantsOrThrow();
    }

    @Test
    void testNonEmptyBackpackNestingBlockedAndPersistenceResize() {
        GridInventory outerGrid = new GridInventory(6, 5);

        // 空背包（内部无任何网格物品）允许作为战利品折起放入外层网格
        ItemStack emptyBackpack = new ItemStack(Items.CHEST);
        assertFalse(GridInventory.hasNestedGridItems(emptyBackpack));
        GridPlacementResult emptyPackResult = outerGrid.quickInsertFirstFit(emptyBackpack, 35);
        assertEquals(GridPlacementResult.Status.PLACED, emptyPackResult.status());

        // 装有 1 件钥匙卡的非空背包 -> 严禁套娃放入外层网格！
        ItemStack loadedBackpack = new ItemStack(Items.CHEST);
        GridInventory innerGrid = new GridInventory(4, 4);
        innerGrid.quickInsertFirstFit(new ItemStack(Items.AMETHYST_SHARD), 20);
        GridInventory.writeToContainerStack(loadedBackpack, innerGrid, registryLookup);
        assertTrue(GridInventory.hasNestedGridItems(loadedBackpack));

        GridPlacementResult nestedAttempt = outerGrid.quickInsertFirstFit(loadedBackpack, 35);
        assertEquals(GridPlacementResult.Status.REJECTED_POLICY, nestedAttempt.status());

        // 清空内部背包写回后，再次允许正常放入
        innerGrid.clearAll();
        GridInventory.writeToContainerStack(loadedBackpack, innerGrid, registryLookup);
        assertFalse(GridInventory.hasNestedGridItems(loadedBackpack));
        assertEquals(GridPlacementResult.Status.PLACED, outerGrid.quickInsertFirstFit(loadedBackpack, 35).status());

        // 验证重量与标定总价值累加（2 个空背包：1.5kg * 2 = 3.0kg, 4500 * 2 = 9000）
        assertEquals(3.0f, outerGrid.calculateTotalWeightKg(), 1e-4f);
        assertEquals(9000L, outerGrid.calculateTotalBaseValue());

        // 验证扩容保序（模拟基地仓库从 9x10 升级至 9x15）與 NBT 序列化往返
        CompoundTag savedTag = outerGrid.saveToTag(registryLookup);
        GridInventory restored = new GridInventory(6, 5);
        restored.loadFromTag(registryLookup, savedTag);
        assertEquals(2, restored.entryCount());
        assertTrue(restored.drainLoadOverflow().isEmpty());
        restored.verifyInvariantsOrThrow();

        assertTrue(restored.resizePreservingItems(9, 15));
        assertEquals(9, restored.columns());
        assertEquals(15, restored.rows());
        assertEquals(2, restored.entryCount());
        restored.verifyInvariantsOrThrow();
    }
}
