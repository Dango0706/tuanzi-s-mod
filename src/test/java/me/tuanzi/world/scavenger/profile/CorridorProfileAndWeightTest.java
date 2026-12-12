package me.tuanzi.world.scavenger.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import me.tuanzi.world.scavenger.loot.data.ScavengerDataRegistry;
import me.tuanzi.world.scavenger.loot.grid.GridInventory;
import me.tuanzi.world.scavenger.loot.meta.ScavengerProgressionConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 模块 M4 单元测试：验证玩家回廊装备档案、非空禁卸、8 级动态负重与禁奔跑、
 * 10 级基地仓库扩容、地面拾取路由、原版 9..35 槽封锁及回廊死亡拆解爆落机制。
 */
class CorridorProfileAndWeightTest {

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
    void setupTestMetadata() {
        Map<Identifier, JsonElement> rawItems = new LinkedHashMap<>();

        // 1x1 钥匙卡 (0.2kg)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "card_1x1"), JsonParser.parseString("""
                {
                  "item": "minecraft:amethyst_shard",
                  "category": "keycard",
                  "rarity": "legendary",
                  "grid_size": { "width": 1, "height": 1 },
                  "weight_kg": 0.2,
                  "base_value": 50000,
                  "base_search_seconds": 0.5
                }
                """));

        // 2x2 重型电控箱 (12.0kg)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "ecu_2x2"), JsonParser.parseString("""
                {
                  "item": "minecraft:redstone_block",
                  "category": "electronics",
                  "rarity": "epic",
                  "grid_size": { "width": 2, "height": 2 },
                  "weight_kg": 12.0,
                  "base_value": 8500,
                  "base_search_seconds": 2.0
                }
                """));

        // 战术铁剑 (近战武器，占格 1x3 但允许放入快捷栏，重量 2.5kg)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "iron_sword"), JsonParser.parseString("""
                {
                  "item": "minecraft:iron_sword",
                  "category": "tool",
                  "rarity": "common",
                  "grid_size": { "width": 1, "height": 3 },
                  "weight_kg": 2.5,
                  "base_value": 1500,
                  "base_search_seconds": 1.0
                }
                """));

        // 4x4 战术背包 (本体重 2.0kg)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "pack_4x4"), JsonParser.parseString("""
                {
                  "item": "minecraft:chest",
                  "category": "backpack",
                  "rarity": "rare",
                  "grid_size": { "width": 2, "height": 2 },
                  "weight_kg": 2.0,
                  "base_value": 4500,
                  "base_search_seconds": 1.5,
                  "equipment_grid": { "slot_type": "backpack", "columns": 4, "rows": 4 }
                }
                """));

        // 1x2 初始安全箱 (本体重 1.0kg)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "starter_safebox_1x2"), JsonParser.parseString("""
                {
                  "item": "minecraft:ender_chest",
                  "category": "safebox",
                  "rarity": "common",
                  "grid_size": { "width": 1, "height": 2 },
                  "weight_kg": 1.0,
                  "base_value": 0,
                  "base_search_seconds": 1.0,
                  "equipment_grid": { "slot_type": "safebox", "columns": 1, "rows": 2 }
                }
                """));

        ScavengerDataRegistry.loadServerDataFromJsonMaps(rawItems, Map.of(), Optional.empty());
    }

    @AfterEach
    void tearDown() {
        ScavengerDataRegistry.resetAllForTest();
    }

    @Test
    void testNonEmptyBackpackAndSafeboxCannotBeUnequipped() {
        PlayerCorridorProfile profile = new PlayerCorridorProfile();

        // 发放并穿戴 1x2 初始安全箱（幂等）
        assertTrue(profile.grantStarterSafeboxWithStack(new ItemStack(Items.ENDER_CHEST), registryLookup));
        assertFalse(profile.grantStarterSafeboxWithStack(new ItemStack(Items.ENDER_CHEST), registryLookup));
        assertTrue(profile.hasSafebox());
        assertEquals(1, profile.safeboxGrid().columns());
        assertEquals(2, profile.safeboxGrid().rows());

        // 安全箱塞入 1 张钥匙卡后，严禁卸下！
        assertTrue(profile.safeboxGrid().quickInsertFirstFit(new ItemStack(Items.AMETHYST_SHARD), 20).isSuccess());
        assertTrue(profile.unequipSafebox(registryLookup).isEmpty(), "非空安全箱严禁卸下");

        // 穿戴 4x4 战术背包并装入 2x2 电控箱 -> 严禁卸下；取出后可正常卸下
        assertTrue(profile.equipBackpack(new ItemStack(Items.CHEST), registryLookup));
        var placed = profile.backpackGrid().quickInsertFirstFit(new ItemStack(Items.REDSTONE_BLOCK), 40);
        assertTrue(placed.isSuccess());
        assertTrue(profile.unequipBackpack(registryLookup).isEmpty(), "非空战术背包严禁卸下");

        profile.backpackGrid().removeEntry(placed.placedEntry().entryId());
        Optional<ItemStack> unequipped = profile.unequipBackpack(registryLookup);
        assertTrue(unequipped.isPresent());
        assertFalse(GridInventory.hasNestedGridItems(unequipped.get()));
        assertFalse(profile.hasBackpack());
        assertNull(profile.backpackGrid());
    }

    @Test
    void testEightLevelWeightCurveAndBodyWeightAggregation() {
        ScavengerProgressionConfig cfg = ScavengerDataRegistry.getProgression();

        // Lv.1: 30kg 超重, 40kg 超负荷
        var normal = CorridorWeightController.evaluate(30.0f, 1, cfg);
        assertEquals(CorridorWeightController.WeightState.NORMAL, normal.state());
        assertEquals(0.0f, normal.speedMultiplier(), 1e-4f);
        assertTrue(normal.sprintAllowed());

        // 35kg -> (30, 40] 正中间 -> -10% 减速，允许疾跑
        var halfOverweight = CorridorWeightController.evaluate(35.0f, 1, cfg);
        assertEquals(CorridorWeightController.WeightState.OVERWEIGHT, halfOverweight.state());
        assertEquals(-0.10f, halfOverweight.speedMultiplier(), 1e-4f);
        assertTrue(halfOverweight.sprintAllowed());

        // 40kg -> 临界点 -> -20% 减速，仍允许疾跑
        var maxOverweight = CorridorWeightController.evaluate(40.0f, 1, cfg);
        assertEquals(-0.20f, maxOverweight.speedMultiplier(), 1e-4f);
        assertTrue(maxOverweight.sprintAllowed());

        // 50kg (> 40kg 超出 10kg) -> 禁止疾跑，-25% - 10 * 2% = -45%
        var overloaded50 = CorridorWeightController.evaluate(50.0f, 1, cfg);
        assertEquals(CorridorWeightController.WeightState.OVERLOADED, overloaded50.state());
        assertEquals(-0.45f, overloaded50.speedMultiplier(), 1e-4f);
        assertFalse(overloaded50.sprintAllowed());

        // 75kg -> 触达减速上限封顶 -65%
        var overloadedCap = CorridorWeightController.evaluate(75.0f, 1, cfg);
        assertEquals(-0.65f, overloadedCap.speedMultiplier(), 1e-4f);
        assertFalse(overloadedCap.sprintAllowed());

        // 连续升级负重至满级 Lv.8 (65kg 超重 / 75kg 超负荷)，50kg 直接变为无惩罚 NORMAL！
        PlayerCorridorProfile profile = new PlayerCorridorProfile();
        for (int i = 1; i < 8; i++) {
            assertTrue(profile.upgradeWeightLevel());
        }
        assertEquals(8, profile.weightLevel());
        assertFalse(profile.upgradeWeightLevel(), "超过 8 级上限不得继续升级");

        var lv8At50Kg = CorridorWeightController.evaluate(50.0f, profile.weightLevel(), cfg);
        assertEquals(65.0f, lv8At50Kg.overweightThresholdKg(), 1e-4f);
        assertEquals(75.0f, lv8At50Kg.overloadedThresholdKg(), 1e-4f);
        assertEquals(0.0f, lv8At50Kg.speedMultiplier(), 1e-4f);
        assertTrue(lv8At50Kg.sprintAllowed());

        // 验证全身汇总计重：铁剑(2.5) + 背包本体(2.0) + 背包内2个电控箱(24.0) + 安全箱本体(1.0) + 安全箱内钥匙卡(0.2) = 29.7kg
        profile.equipBackpack(new ItemStack(Items.CHEST), registryLookup);
        profile.backpackGrid().quickInsertFirstFit(new ItemStack(Items.REDSTONE_BLOCK), 40);
        profile.backpackGrid().quickInsertFirstFit(new ItemStack(Items.REDSTONE_BLOCK), 40);
        profile.equipSafebox(new ItemStack(Items.ENDER_CHEST), registryLookup);
        profile.safeboxGrid().quickInsertFirstFit(new ItemStack(Items.AMETHYST_SHARD), 20);

        float totalBodyKg = CorridorWeightController.computeTotalBodyWeightKg(
                List.of(new ItemStack(Items.IRON_SWORD)),
                profile
        );
        assertEquals(29.7f, totalBodyKg, 1e-3f);
    }

    @Test
    void testTenLevelBaseStashProgressionPreservesItems() {
        PlayerCorridorProfile profile = new PlayerCorridorProfile();
        assertEquals(9, profile.baseStashGrid().columns());
        assertEquals(10, profile.baseStashGrid().rows());

        // 在 Lv.1 仓库 (4, 8) 存入 1 个 2x2 电控箱
        var placed = profile.baseStashGrid().placeAt(new ItemStack(Items.REDSTONE_BLOCK), 4, 8, false, 40, false);
        assertTrue(placed.isSuccess());

        // 一路升级到满级 Lv.10 -> 9列 x 55行 (495格)
        for (int expectedLv = 2; expectedLv <= 10; expectedLv++) {
            assertTrue(profile.upgradeStashLevel());
            assertEquals(expectedLv, profile.stashLevel());
            assertEquals(10 + (expectedLv - 1) * 5, profile.baseStashGrid().rows());
        }
        assertFalse(profile.upgradeStashLevel(), "满级 Lv.10 后不可继续升级");
        assertEquals(55, profile.baseStashGrid().rows());

        // 验证原 (4, 8) 位置的电控箱毫发无损
        var kept = profile.baseStashGrid().getEntry(placed.placedEntry().entryId()).orElseThrow();
        assertEquals(4, kept.anchorX());
        assertEquals(8, kept.anchorY());
    }

    @Test
    void testGroundPickupRoutingAndDeathBackpackUnpack() {
        NonNullList<ItemStack> hotbar = NonNullList.withSize(9, ItemStack.EMPTY);
        PlayerCorridorProfile profile = new PlayerCorridorProfile();
        profile.grantStarterSafeboxWithStack(new ItemStack(Items.ENDER_CHEST), registryLookup);
        profile.safeboxGrid().quickInsertFirstFit(new ItemStack(Items.AMETHYST_SHARD), 20);
        profile.baseStashGrid().quickInsertFirstFit(new ItemStack(Items.REDSTONE_BLOCK), 40);
        profile.upgradeWeightLevel(); // Lv.2

        RandomSource random = RandomSource.create(20261104L);

        // 1. 显式写入原版隐藏槽 9..35 必须被硬性拒绝
        ItemStack blockedAttempt = new ItemStack(Items.AMETHYST_SHARD, 1);
        assertFalse(CorridorInventoryRules.routeItemAddition(
                15, blockedAttempt, hotbar::get, hotbar::set, profile, registryLookup, random
        ));
        assertEquals(1, blockedAttempt.getCount());

        // 2. 未装备战术背包时，地面拾取 2x2 电控箱必须拒绝拾取（既不进快捷栏也不进隐藏槽）
        ItemStack groundEcu = new ItemStack(Items.REDSTONE_BLOCK, 1);
        assertFalse(CorridorInventoryRules.routeItemAddition(
                -1, groundEcu, hotbar::get, hotbar::set, profile, registryLookup, random
        ));
        assertEquals(1, groundEcu.getCount());

        // 3. 未装备战术背包时，地面拾取空 4x4 战术背包 -> 自动穿戴至战术背包槽！
        ItemStack groundBackpack = new ItemStack(Items.CHEST, 1);
        assertTrue(CorridorInventoryRules.routeItemAddition(
                -1, groundBackpack, hotbar::get, hotbar::set, profile, registryLookup, random
        ));
        assertTrue(groundBackpack.isEmpty());
        assertTrue(profile.hasBackpack());

        // 4. 穿戴战术背包后，再次拾取 2x2 电控箱 -> 自动装入战术背包二维网格！
        assertTrue(CorridorInventoryRules.routeItemAddition(
                -1, groundEcu, hotbar::get, hotbar::set, profile, registryLookup, random
        ));
        assertTrue(groundEcu.isEmpty());
        assertEquals(1, profile.backpackGrid().entryCount());

        // 5. 拾取近战铁剑(1x3 工具类) -> 允许直接进入快捷栏槽位 0
        ItemStack groundSword = new ItemStack(Items.IRON_SWORD, 1);
        assertTrue(CorridorInventoryRules.routeItemAddition(
                -1, groundSword, hotbar::get, hotbar::set, profile, registryLookup, random
        ));
        assertEquals(Items.IRON_SWORD, hotbar.get(0).getItem());

        // 6. 模拟玩家在拾荒回廊死亡：拆解背包并复活拷贝至新玩家档案
        List<ItemStack> deathDrops = profile.unpackAndClearBackpackForDeath(registryLookup);
        assertEquals(2, deathDrops.size(), "必须拆解爆出 1 件电控箱 + 1 件空战术背包本体");
        assertEquals(Items.REDSTONE_BLOCK, deathDrops.get(0).getItem());
        assertEquals(Items.CHEST, deathDrops.get(1).getItem());
        assertFalse(GridInventory.hasNestedGridItems(deathDrops.get(1)), "掉落的背包本体必须已清空内部嵌套数据");
        assertFalse(profile.hasBackpack());

        // 模拟 ServerPlayer#restoreFrom 复活继承
        PlayerCorridorProfile respawnedProfile = new PlayerCorridorProfile();
        respawnedProfile.copyFrom(profile, registryLookup);
        assertFalse(respawnedProfile.hasBackpack(), "复活后背包槽应为空");
        assertTrue(respawnedProfile.hasSafebox(), "复活后安全箱槽必须无损保留");
        assertNotNull(respawnedProfile.safeboxGrid());
        assertEquals(1, respawnedProfile.safeboxGrid().entryCount(), "安全箱内的高价值钥匙卡必须无损保留");
        assertEquals(1, respawnedProfile.baseStashGrid().entryCount(), "基地独立仓库物资必须无损保留");
        assertEquals(2, respawnedProfile.weightLevel(), "负重成长等级必须无损保留");
    }
}
