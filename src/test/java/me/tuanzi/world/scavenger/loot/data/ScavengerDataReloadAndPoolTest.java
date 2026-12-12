package me.tuanzi.world.scavenger.loot.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import me.tuanzi.network.scavenger.ScavengerDataSyncS2CPacket;
import me.tuanzi.world.scavenger.loot.meta.ScavengerContainerDef;
import me.tuanzi.world.scavenger.loot.meta.ScavengerItemMeta;
import me.tuanzi.world.scavenger.loot.meta.ScavengerRarity;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 模块 M2 单元测试：验证容器定义、数据驱动热重载、未知物品容错跳过、S2C 快照同步、加权战利品抽取与双维度 Tooltip 过滤。
 */
class ScavengerDataReloadAndPoolTest {

    @BeforeAll
    static void setupMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()) {
            HolderLookup.Provider lookup = VanillaRegistries.createWorldLookup();
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
    }

    @AfterEach
    void tearDown() {
        ScavengerDataRegistry.resetAllForTest();
    }

    @Test
    void testHotReloadSkipsUnknownItemsAndUpdatesSnapshotAtomically() {
        Map<Identifier, JsonElement> itemMapV1 = new LinkedHashMap<>();
        itemMapV1.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/diamond_v1.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:diamond",
                          "category": "relic",
                          "rarity": "epic",
                          "grid_size": { "width": 1, "height": 2 },
                          "weight_kg": 1.25,
                          "base_value": 15000,
                          "base_search_seconds": 1.6,
                          "allowed_container_tags": ["vault", "high_tier"]
                        }
                        """)
        );
        // 故意混入一个未注册的不存在物品 ID，验证容错跳过不崩溃
        itemMapV1.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/ghost_item.json"),
                JsonParser.parseString("""
                        {
                          "item": "tuanzis_mod:non_existent_phantom_relic_999",
                          "category": "misc",
                          "rarity": "mythic",
                          "grid_size": { "width": 2, "height": 2 },
                          "weight_kg": 5.0,
                          "base_value": 99999,
                          "base_search_seconds": 3.0
                        }
                        """)
        );

        Map<Identifier, JsonElement> containerMap = new LinkedHashMap<>();
        containerMap.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_containers/blackbox_case.json"),
                JsonParser.parseString("""
                        {
                          "container_id": "tuanzis_mod:blackbox_core_case",
                          "title_key": "container.tuanzis_mod.blackbox_core_case",
                          "columns": 6,
                          "rows": 6,
                          "container_tags": ["high_tier", "electronics"],
                          "accepted_deposit_tags": ["*"],
                          "requires_search": true,
                          "loot_generation": {
                            "min_rolls": 2,
                            "max_rolls": 5,
                            "max_fill_ratio": 0.65,
                            "rarity_weight_modifiers": { "epic": 2.0 },
                            "pool_filter_tags": ["*"]
                          },
                          "sound_theme": "blackbox_heavy"
                        }
                        """)
        );

        ScavengerDataRegistry.RegistrySnapshot snap1 = ScavengerDataRegistry.loadServerDataFromJsonMaps(
                itemMapV1, containerMap, Optional.empty()
        );
        assertEquals(1, snap1.items().size(), "未知物品应被安全跳过，仅保留 1 个已注册有效物品");
        assertEquals(1, snap1.containers().size());

        ScavengerItemMeta diamondMetaV1 = ScavengerDataRegistry.resolveItemMeta(new ItemStack(Items.DIAMOND));
        assertEquals(15000, diamondMetaV1.baseValue());
        assertEquals(1, diamondMetaV1.width());
        assertEquals(2, diamondMetaV1.height());

        // 模拟在线执行 /reload 实时修改价值与网格尺寸
        Map<Identifier, JsonElement> itemMapV2 = new LinkedHashMap<>();
        itemMapV2.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/diamond_v2.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:diamond",
                          "category": "relic",
                          "rarity": "legendary",
                          "grid_size": { "width": 2, "height": 2 },
                          "weight_kg": 2.50,
                          "base_value": 42000,
                          "base_search_seconds": 2.2,
                          "allowed_container_tags": ["vault"]
                        }
                        """)
        );
        ScavengerDataRegistry.loadServerDataFromJsonMaps(itemMapV2, containerMap, Optional.empty());

        ScavengerItemMeta diamondMetaV2 = ScavengerDataRegistry.resolveItemMeta(new ItemStack(Items.DIAMOND));
        assertEquals(ScavengerRarity.LEGENDARY, diamondMetaV2.rarity());
        assertEquals(42000, diamondMetaV2.baseValue(), "热重载后应立即读取最新标定价值");
        assertEquals(2, diamondMetaV2.width());
        assertEquals(2, diamondMetaV2.height());
    }

    @Test
    void testS2CSyncPacketStreamCodecAndClientOverride() {
        Map<Identifier, JsonElement> serverItems = Map.of(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/emerald.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:emerald",
                          "category": "keycard",
                          "rarity": "rare",
                          "grid_size": { "width": 1, "height": 1 },
                          "weight_kg": 0.2,
                          "base_value": 8800,
                          "base_search_seconds": 0.8,
                          "allowed_container_tags": ["office"]
                        }
                        """)
        );
        Map<Identifier, JsonElement> serverContainers = Map.of(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_containers/desk.json"),
                JsonParser.parseString("""
                        {
                          "container_id": "tuanzis_mod:office_drawer",
                          "title_key": "container.tuanzis_mod.office_drawer",
                          "columns": 4,
                          "rows": 3,
                          "container_tags": ["office"],
                          "accepted_deposit_tags": ["keycard", "office"],
                          "requires_search": true
                        }
                        """)
        );
        ScavengerDataRegistry.loadServerDataFromJsonMaps(serverItems, serverContainers, Optional.empty());

        ScavengerDataSyncS2CPacket outgoing = ScavengerDataRegistry.createSyncPacket();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ScavengerDataSyncS2CPacket.CODEC.encode(buf, outgoing);
        ScavengerDataSyncS2CPacket decoded = ScavengerDataSyncS2CPacket.CODEC.decode(buf);

        // 清空本地服务端快照，模拟纯远端客户端仅接收 S2C 同步包
        ScavengerDataRegistry.resetAllForTest();
        assertTrue(ScavengerDataRegistry.getRegisteredItemMeta(Identifier.withDefaultNamespace("emerald")).isEmpty());

        ScavengerDataRegistry.applyClientSync(decoded);
        Optional<ScavengerItemMeta> syncedItem = ScavengerDataRegistry.getRegisteredItemMeta(Identifier.withDefaultNamespace("emerald"));
        assertTrue(syncedItem.isPresent());
        assertEquals(8800, syncedItem.get().baseValue());

        Optional<ScavengerContainerDef> syncedContainer = ScavengerDataRegistry.getContainerDef(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "office_drawer")
        );
        assertTrue(syncedContainer.isPresent());
        assertEquals(4, syncedContainer.get().columns());
        assertEquals(3, syncedContainer.get().rows());
        assertTrue(syncedContainer.get().acceptsDeposit(syncedItem.get()));

        ScavengerDataRegistry.clearClientSync();
        assertTrue(ScavengerDataRegistry.getRegisteredItemMeta(Identifier.withDefaultNamespace("emerald")).isEmpty());
    }

    @Test
    void testContainerGeometryRotationAndWeightedPoolRoll() {
        Map<Identifier, JsonElement> items = new LinkedHashMap<>();
        // 1. 1x3 细长电子条（旋转后 3x1 可装入 3x2 容器），COMMON 默认权重 500
        items.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/copper_ingot.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:copper_ingot",
                          "category": "electronics",
                          "rarity": "common",
                          "grid_size": { "width": 1, "height": 3 },
                          "weight_kg": 0.6,
                          "base_value": 1200,
                          "base_search_seconds": 1.0,
                          "allowed_container_tags": ["tech_box"]
                        }
                        """)
        );
        // 2. 1x1 稀有芯片，RARE 默认权重 140，容器倍率设为 5.0 -> 有效权重 700（高于铜锭的 500）
        items.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/amethyst_shard.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:amethyst_shard",
                          "category": "electronics",
                          "rarity": "rare",
                          "grid_size": { "width": 1, "height": 1 },
                          "weight_kg": 0.3,
                          "base_value": 6500,
                          "base_search_seconds": 1.5,
                          "allowed_container_tags": ["tech_box"]
                        }
                        """)
        );
        // 3. 3x3 过大物品（无法装入 3x2 容器，应被自动剔除）
        items.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/iron_block.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:iron_block",
                          "category": "industrial",
                          "rarity": "common",
                          "grid_size": { "width": 3, "height": 3 },
                          "weight_kg": 18.0,
                          "base_value": 3000,
                          "base_search_seconds": 2.5,
                          "allowed_container_tags": ["tech_box"]
                        }
                        """)
        );
        // 4. 标签不匹配的医疗包（仅允许 medical_box，不应进入 tech_box）
        items.put(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/golden_apple.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:golden_apple",
                          "category": "medical",
                          "rarity": "common",
                          "grid_size": { "width": 1, "height": 1 },
                          "weight_kg": 0.4,
                          "base_value": 2000,
                          "base_search_seconds": 1.0,
                          "allowed_container_tags": ["medical_box"]
                        }
                        """)
        );

        Map<Identifier, JsonElement> containers = Map.of(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_containers/small_tech_box.json"),
                JsonParser.parseString("""
                        {
                          "container_id": "tuanzis_mod:small_tech_box",
                          "title_key": "container.tuanzis_mod.small_tech_box",
                          "columns": 3,
                          "rows": 2,
                          "container_tags": ["tech_box"],
                          "requires_search": true,
                          "loot_generation": {
                            "min_rolls": 1,
                            "max_rolls": 3,
                            "max_fill_ratio": 0.8,
                            "rarity_weight_modifiers": {
                              "common": 1.0,
                              "rare": 5.0
                            },
                            "pool_filter_tags": ["*"]
                          }
                        }
                        """)
        );

        ScavengerDataRegistry.loadServerDataFromJsonMaps(items, containers, Optional.empty());
        ScavengerContainerDef techBox = ScavengerDataRegistry.getContainerDef(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "small_tech_box")
        ).orElseThrow();

        List<ScavengerItemMeta> candidates = ScavengerDataRegistry.getEligibleCandidates(techBox, null);
        assertEquals(2, candidates.size(), "仅 1x3 可旋转铜锭与 1x1 紫水晶应入选，3x3 铁块与医疗金苹果应被过滤");

        RandomSource random = RandomSource.create(20261104L);
        int copperHits = 0;
        int amethystHits = 0;
        for (int i = 0; i < 2400; i++) {
            ScavengerItemMeta hit = ScavengerDataRegistry.rollWeightedCandidate(techBox, random).orElseThrow();
            if (hit.itemId().equals(Identifier.withDefaultNamespace("copper_ingot"))) {
                copperHits++;
            } else if (hit.itemId().equals(Identifier.withDefaultNamespace("amethyst_shard"))) {
                amethystHits++;
            } else {
                fail("抽到了被过滤的非法物品: " + hit.itemId());
            }
        }
        // 理论权重：copper=500, amethyst=140*5=700，总计1200，2400次抽样期望 copper=1000, amethyst=1400
        assertTrue(amethystHits > copperHits, "5倍加权后的稀有紫水晶命中次数应高于普通铜锭");
        assertTrue(copperHits > 850 && copperHits < 1150, "铜锭抽样应落在合理统计区间内，实际=" + copperHits);
    }

    @Test
    void testDimensionScopedTooltipFiltering() {
        Map<Identifier, JsonElement> items = Map.of(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "scavenger_items/chest_pack.json"),
                JsonParser.parseString("""
                        {
                          "item": "minecraft:chest",
                          "category": "backpack",
                          "rarity": "uncommon",
                          "grid_size": { "width": 3, "height": 3 },
                          "weight_kg": 2.4,
                          "base_value": 5400,
                          "base_search_seconds": 1.5,
                          "equipment_grid": {
                            "slot_type": "backpack",
                            "columns": 6,
                            "rows": 5
                          },
                          "lore_translation_key": "lore.tuanzis_mod.test_pack"
                        }
                        """)
        );
        ScavengerDataRegistry.loadServerDataFromJsonMaps(items, Map.of(), Optional.empty());

        ItemStack vanillaApple = new ItemStack(Items.APPLE);
        ItemStack registeredPack = new ItemStack(Items.CHEST);

        // 主世界（非拾荒回廊）：普通苹果不附加任何拾荒 Tooltip，而显式注册的拾荒装备仍正常展示参数卡片
        assertTrue(ScavengerTooltipHelper.buildTooltipLines(vanillaApple, false).isEmpty());
        List<Component> packLinesOutside = ScavengerTooltipHelper.buildTooltipLines(registeredPack, false);
        assertEquals(5, packLinesOutside.size(), "含稀有度、占地重量、价值、背包容量、Lore 共 5 行");

        // 拾荒回廊维度内：普通苹果也自动显示 1x1 兜底搜刮属性
        List<Component> appleLinesInCorridor = ScavengerTooltipHelper.buildTooltipLines(vanillaApple, true);
        assertFalse(appleLinesInCorridor.isEmpty(), "回廊维度内未注册原版物品也应展示 1x1 搜刮属性");
    }
}
