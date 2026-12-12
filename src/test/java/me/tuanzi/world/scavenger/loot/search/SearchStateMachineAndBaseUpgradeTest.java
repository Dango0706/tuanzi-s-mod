package me.tuanzi.world.scavenger.loot.search;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import me.tuanzi.world.scavenger.base.BaseFacilityService;
import me.tuanzi.world.scavenger.loot.container.IScavengerLootContainer;
import me.tuanzi.world.scavenger.loot.container.ScavengerLootContainerState;
import me.tuanzi.world.scavenger.loot.data.ScavengerDataRegistry;
import me.tuanzi.world.scavenger.loot.meta.ScavengerRarity;
import me.tuanzi.world.scavenger.profile.PlayerCorridorProfile;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 模块 M5 单元测试：验证防透视脱敏网络视图、搜索会话逐刻推进、阶段脉冲触发、
 * 移动旋转不重骰固化时长、小队迷雾共享、受击打断与跨三处容器升级材料扣除。
 */
class SearchStateMachineAndBaseUpgradeTest {

    private static HolderLookup.Provider registryLookup;
    private static net.minecraft.core.RegistryAccess registryAccess;

    @BeforeAll
    static void bootStrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registryLookup = VanillaRegistries.createWorldLookup();
        registryAccess = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        if (!Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registryLookup)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
    }

    @BeforeEach
    void setupTestData() {
        Map<Identifier, JsonElement> rawItems = new LinkedHashMap<>();

        // 1x1 钥匙卡 (传说，固化时长基准较长)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "card_1x1"), JsonParser.parseString("""
                {
                  "item": "minecraft:amethyst_shard",
                  "category": "keycard",
                  "rarity": "legendary",
                  "grid_size": { "width": 1, "height": 1 },
                  "weight_kg": 0.2,
                  "base_value": 50000,
                  "base_search_seconds": 1.0
                }
                """));

        // 2x2 电控箱 (史诗)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "ecu_2x2"), JsonParser.parseString("""
                {
                  "item": "minecraft:redstone_block",
                  "category": "electronics",
                  "rarity": "epic",
                  "grid_size": { "width": 2, "height": 2 },
                  "weight_kg": 4.0,
                  "base_value": 8500,
                  "base_search_seconds": 1.5
                }
                """));

        // 升级材料：铁锭 (1x1 普通)
        rawItems.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "mat_iron"), JsonParser.parseString("""
                {
                  "item": "minecraft:iron_ingot",
                  "category": "industrial",
                  "rarity": "common",
                  "grid_size": { "width": 1, "height": 1 },
                  "weight_kg": 1.0,
                  "base_value": 200,
                  "base_search_seconds": 0.2
                }
                """));

        // 战术背包 (4x4)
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

        // 容器定义：blackbox_core_case
        Map<Identifier, JsonElement> rawContainers = new LinkedHashMap<>();
        rawContainers.put(Identifier.fromNamespaceAndPath("tuanzis_mod", "blackbox_core_case"), JsonParser.parseString("""
                {
                  "container_id": "tuanzis_mod:blackbox_core_case",
                  "display_name_key": "container.tuanzis_mod.blackbox_core_case",
                  "columns": 6,
                  "rows": 6,
                  "loot_generation": {
                    "min_item_rolls": 2,
                    "max_item_rolls": 3,
                    "rarity_weight_modifiers": {
                      "legendary": 2.0
                    }
                  }
                }
                """));

        // 全局配置：成长等级材料配置（Lv.2 负重需 2 个铁锭）
        Optional<JsonElement> rawProgression = Optional.of(JsonParser.parseString("""
                {
                  "weight_progression": {
                    "max_level": 8,
                    "base_overweight_kg": 30.0,
                    "base_overloaded_kg": 40.0,
                    "per_level_bonus_kg": 5.0,
                    "level_costs": {
                      "2": [
                        { "item": "minecraft:iron_ingot", "count": 2 }
                      ]
                    }
                  },
                  "stash_progression": {
                    "max_level": 10,
                    "columns": 9,
                    "base_rows": 10,
                    "per_level_bonus_rows": 5,
                    "level_costs": {
                      "2": [
                        { "item": "minecraft:iron_ingot", "count": 3 }
                      ]
                    }
                  }
                }
                """));

        ScavengerDataRegistry.loadServerDataFromJsonMaps(rawItems, rawContainers, rawProgression);
    }

    @AfterEach
    void tearDown() {
        ScavengerDataRegistry.resetAllForTest();
    }

    private static final class TestMockContainer implements IScavengerLootContainer {
        private final ScavengerLootContainerState state;
        private final BlockPos pos;
        private boolean removed = false;

        public TestMockContainer(BlockPos pos) {
            this.pos = pos;
            this.state = new ScavengerLootContainerState(Identifier.fromNamespaceAndPath("tuanzis_mod", "blackbox_core_case"), 6, 6);
        }

        @Override public Identifier scavengerContainerDefId() { return this.state.containerDefId(); }
        @Override public ScavengerLootContainerState scavengerLootState() { return this.state; }
        @Override public BlockPos containerWorldPos() { return this.pos; }
        @Override public void markContainerChanged() {}
        @Override public boolean isContainerRemoved() { return this.removed; }
    }

    @Test
    void testAntiEspRedactedViewAndTeamReveal() {
        TestMockContainer container = new TestMockContainer(new BlockPos(100, 64, 100));
        var state = container.scavengerLootState();
        var placed = state.grid().placeAt(new ItemStack(Items.AMETHYST_SHARD), 0, 0, false, 40, false);
        assertTrue(placed.isSuccess());
        int entryId = placed.placedEntry().entryId();

        UUID playerA = UUID.randomUUID();
        UUID playerBTeammate = UUID.randomUUID();
        UUID playerCStranger = UUID.randomUUID();

        // 1. 玩家 A 未搜索前：构建脱敏视图 -> 必须剥离真实 ItemStack
        List<RedactedGridEntryView> unrevealedViews = state.buildRedactedViews(playerA, null, entryId, 10);
        assertEquals(1, unrevealedViews.size());
        RedactedGridEntryView v1 = unrevealedViews.get(0);
        assertEquals(SearchEntryPhase.SEARCHING, v1.phase());
        assertEquals(10, v1.searchProgressTicks());
        assertTrue(v1.stack().isEmpty(), "未揭示条目在脱敏视图中严禁携带非空 ItemStack！");

        // 验证 RegistryFriendlyByteBuf 编码往返时同样被强制抹除
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        RedactedGridEntryView.STREAM_CODEC.encode(buf, v1);
        RedactedGridEntryView decoded = RedactedGridEntryView.STREAM_CODEC.decode(buf);
        assertTrue(decoded.stack().isEmpty(), "反序列化后的未揭示条目在线缆上传输时必须恒为 EMPTY");

        // 2. 玩家 A 搜完并标记揭示
        state.markRevealedFor(entryId, playerA);

        // 3. 队友 B 通过小队谓词查看：必须能够共享看到已揭示的真实物品！
        List<RedactedGridEntryView> teammateViews = state.buildRedactedViews(
                playerBTeammate,
                uuid -> uuid.equals(playerA), // A 是 B 的队友
                -1,
                0
        );
        assertEquals(1, teammateViews.size());
        RedactedGridEntryView vTeammate = teammateViews.get(0);
        assertEquals(SearchEntryPhase.REVEALED, vTeammate.phase());
        assertEquals(Items.AMETHYST_SHARD, vTeammate.stack().getItem(), "同队队友必须能共享迷雾揭示状态并查看到真实物品");

        // 4. 非同队路人 C 查看：依然处于迷雾中
        List<RedactedGridEntryView> strangerViews = state.buildRedactedViews(
                playerCStranger,
                uuid -> false, // 无队友关系
                -1,
                0
        );
        assertEquals(SearchEntryPhase.IDLE, strangerViews.get(0).phase());
        assertTrue(strangerViews.get(0).stack().isEmpty(), "非同队玩家依然保持独立迷雾");
    }

    @Test
    void testStagePulseCalculationAndSolidifiedTicksPersistence() {
        TestMockContainer container = new TestMockContainer(new BlockPos(0, 64, 0));
        var state = container.scavengerLootState();

        // 放入一个史诗级物品，固化时长设为 100 ticks
        var placed = state.grid().placeAt(new ItemStack(Items.REDSTONE_BLOCK), 0, 0, false, 100, false);
        assertTrue(placed.isSuccess());
        var entry = placed.placedEntry();

        // 史诗级品质阶段脉冲阈值：0.65f (单个高潮脉冲)
        float[] thresholds = entry.resolveMeta().rarity().stagePulseThresholds();
        assertEquals(1, thresholds.length);
        assertEquals(0.65f, thresholds[0], 1e-4f);

        // 验证插队不会重新掷骰固化搜索耗时
        int originalTicks = entry.solidifiedSearchTicks();
        assertEquals(100, originalTicks);

        // 移动/旋转后
        var moved = state.grid().moveOrRotate(entry.entryId(), 1, 1, true, false);
        assertTrue(moved.isSuccess());
        assertEquals(originalTicks, moved.placedEntry().solidifiedSearchTicks(), "平移或旋转必须保留固化搜索时长不变");
    }

    @Test
    void testBaseFacilityCrossContainerMaterialDeduction() {
        PlayerCorridorProfile profile = new PlayerCorridorProfile();
        NonNullList<ItemStack> hotbar = NonNullList.withSize(9, ItemStack.EMPTY);

        // 构造升级需求：Lv.1 -> Lv.2 负重需要 2 个铁锭
        // 分散放置：
        // 快捷栏槽位 0：1 个铁锭
        hotbar.set(0, new ItemStack(Items.IRON_INGOT, 1));

        // 战术背包网格内：1 个铁锭
        profile.equipBackpack(new ItemStack(Items.CHEST), registryLookup);
        profile.backpackGrid().quickInsertFirstFit(new ItemStack(Items.IRON_INGOT), 20);

        // 基地独立仓库网格内：1 个铁锭
        profile.baseStashGrid().quickInsertFirstFit(new ItemStack(Items.IRON_INGOT), 20);

        // 当前可用铁锭总数：1(快捷栏) + 1(背包) + 1(仓库) = 3 个
        assertEquals(3, BaseFacilityService.countAvailableMaterial(
                profile, hotbar, Identifier.fromNamespaceAndPath("minecraft", "iron_ingot")
        ));

        // 第一次升级（需求 2 个铁锭）：必须成功！
        var res1 = BaseFacilityService.tryExecuteWeightUpgrade(profile, hotbar);
        assertEquals(BaseFacilityService.UpgradeResult.SUCCESS, res1);
        assertEquals(2, profile.weightLevel(), "负重等级应提升至 Lv.2");

        // 检查扣除顺序：优先扣除快捷栏(扣完变空)，接着扣除战术背包(扣完被移除)，基地仓库剩余 1 个
        assertTrue(hotbar.get(0).isEmpty(), "快捷栏铁锭应已被扣除完毕");
        assertTrue(profile.backpackGrid().isEmpty(), "战术背包内铁锭应已被扣除完毕");
        assertEquals(1, profile.baseStashGrid().entryCount(), "基地仓库内铁锭应仍保留 1 个");

        // 再次尝试升级仓库（配置中 Lv.2 仓库需要 3 个铁锭）：当前仅剩 1 个，必须原子拒绝且分文不扣！
        var res2 = BaseFacilityService.tryExecuteStashUpgrade(profile, hotbar);
        assertEquals(BaseFacilityService.UpgradeResult.INSUFFICIENT_MATERIALS, res2);
        assertEquals(1, profile.stashLevel(), "材料不足时等级不得发生变动");
        assertEquals(1, profile.baseStashGrid().entryCount(), "材料不足时原子保护不得扣除任何物品");
    }
}
