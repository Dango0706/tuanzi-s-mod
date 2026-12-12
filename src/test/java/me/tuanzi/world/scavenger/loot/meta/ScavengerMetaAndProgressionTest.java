package me.tuanzi.world.scavenger.loot.meta;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 模块 M1 单元测试：验证物品元数据、快捷栏准入、搜索时长固化公式、8级负重与10级仓库扩容计算及Codec编解码。
 */
class ScavengerMetaAndProgressionTest {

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

    @Test
    void testRotationAndHotbarRules() {
        ScavengerItemMeta prism = new ScavengerItemMeta(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "abyssal_prism_core"),
                ScavengerCategory.RELIC,
                ScavengerRarity.MYTHIC,
                new ScavengerItemMeta.GridSize(2, 3),
                6.5f,
                320000,
                1.5f,
                List.of("#tuanzis_mod:blackbox"),
                Optional.empty(),
                ScavengerSoundProfile.ABYSSAL_RESONANCE,
                Optional.empty()
        );

        assertTrue(prism.canRotate());
        assertEquals(2, prism.effectiveWidth(false));
        assertEquals(3, prism.effectiveHeight(false));
        assertEquals(3, prism.effectiveWidth(true));
        assertEquals(2, prism.effectiveHeight(true));
        assertEquals(6, prism.cellCount());
        assertEquals(320000, prism.baseValue(), "总价值直取基础价值，不受品质或面积倍率影响");

        // >1x1 大件禁止放入快捷栏
        assertFalse(prism.isAllowedInHotbar(new ItemStack(Items.AMETHYST_SHARD)));

        // 1x1 医疗品允许放入快捷栏
        ScavengerItemMeta bandage = ScavengerItemMeta.fallback(Identifier.fromNamespaceAndPath("tuanzis_mod", "bandage"));
        assertFalse(bandage.canRotate(), "1x1 正方形禁止无效旋转");
        assertTrue(bandage.isAllowedInHotbar(new ItemStack(Items.PAPER)));

        // 原版近战武器即使元数据尺寸较大也允许放入快捷栏，而背包/安全箱哪怕 1x2 也严禁放入快捷栏
        assertTrue(prism.isAllowedInHotbar(new ItemStack(Items.IRON_SWORD)), "近战武器允许放入快捷栏");

        ScavengerItemMeta safebox = new ScavengerItemMeta(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "proto_lockbox_1x2"),
                ScavengerCategory.SAFEBOX,
                ScavengerRarity.COMMON,
                new ScavengerItemMeta.GridSize(1, 1),
                0.5f,
                0,
                0.4f,
                List.of("*"),
                Optional.of(new EquipmentGridSpec(EquipmentGridSpec.SlotType.SAFEBOX, 1, 2)),
                ScavengerSoundProfile.HEAVY_METAL,
                Optional.empty()
        );
        assertFalse(safebox.isAllowedInHotbar(new ItemStack(Items.CHEST)), "安全箱/背包装备禁止放入快捷栏");
    }

    @Test
    void testWeightProgressionThresholdsAndSpeedCurve() {
        ScavengerProgressionConfig cfg = ScavengerProgressionConfig.createDefault();

        // Lv.1 -> 30kg / 40kg; Lv.8 -> 65kg / 75kg
        assertEquals(30.0f, cfg.getOverweightThresholdKg(1), 1e-4f);
        assertEquals(40.0f, cfg.getOverloadedThresholdKg(1), 1e-4f);
        assertEquals(35.0f, cfg.getOverweightThresholdKg(2), 1e-4f);
        assertEquals(45.0f, cfg.getOverloadedThresholdKg(2), 1e-4f);
        assertEquals(65.0f, cfg.getOverweightThresholdKg(8), 1e-4f);
        assertEquals(75.0f, cfg.getOverloadedThresholdKg(8), 1e-4f);
        assertEquals(65.0f, cfg.getOverweightThresholdKg(99), 1e-4f, "超出上限自动钳制为8级");

        // Lv.1 下移速分段测试 (W1=30, W2=40)
        assertEquals(0.0f, cfg.computeMovementSpeedMultiplier(29.9f, 1), 1e-4f);
        assertTrue(cfg.isSprintAllowed(30.0f, 1));

        // 35kg (处于 30~40 正中间) -> 线性减速 -10% 且允许疾跑
        assertEquals(-0.10f, cfg.computeMovementSpeedMultiplier(35.0f, 1), 1e-4f);
        assertTrue(cfg.isSprintAllowed(35.0f, 1));
        assertEquals(-0.20f, cfg.computeMovementSpeedMultiplier(40.0f, 1), 1e-4f);
        assertTrue(cfg.isSprintAllowed(40.0f, 1));

        // 45kg (>40 超负荷 5kg) -> 禁止疾跑，减速 -(0.25 + 0.02*5) = -0.35
        assertFalse(cfg.isSprintAllowed(40.1f, 1));
        assertEquals(-0.35f, cfg.computeMovementSpeedMultiplier(45.0f, 1), 1e-4f);

        // 100kg 极端超负荷 -> 封顶 -0.65，不出现 -100% 死锁
        assertEquals(-0.65f, cfg.computeMovementSpeedMultiplier(100.0f, 1), 1e-4f);
    }

    @Test
    void testStashProgressionRows() {
        ScavengerProgressionConfig cfg = ScavengerProgressionConfig.createDefault();
        assertEquals(9, cfg.getStashColumns());
        assertEquals(10, cfg.getStashRows(1));  // 10x9 = 90
        assertEquals(15, cfg.getStashRows(2));  // 15x9 = 135
        assertEquals(55, cfg.getStashRows(10)); // 55x9 = 495
        assertEquals(55, cfg.getStashRows(15)); // 钳制在10级
    }

    @Test
    void testDynamicSearchDurationFormulaAndJitter() {
        ScavengerProgressionConfig cfg = ScavengerProgressionConfig.createDefault();
        ScavengerItemMeta mythic2x3 = new ScavengerItemMeta(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "abyssal_prism_core"),
                ScavengerCategory.RELIC,
                ScavengerRarity.MYTHIC,
                new ScavengerItemMeta.GridSize(2, 3),
                6.5f,
                320000,
                1.5f,
                List.of("*"),
                Optional.empty(),
                ScavengerSoundProfile.ABYSSAL_RESONANCE,
                Optional.empty()
        );

        // 理论秒数 = 1.5(base) + 3.2(MYTHIC) + 6*0.2(grid) + [0.05, 0.65] = 5.95s ~ 6.55s => [119, 131] ticks
        RandomSource rng = RandomSource.create(42L);
        boolean hasDifference = false;
        int firstTicks = cfg.computeSolidifiedSearchTicks(mythic2x3, rng);
        for (int i = 0; i < 20; i++) {
            int ticks = cfg.computeSolidifiedSearchTicks(mythic2x3, rng);
            assertTrue(ticks >= 119 && ticks <= 131, "搜索刻数必须在预期公式区间内: " + ticks);
            if (ticks != firstTicks) {
                hasDifference = true;
            }
        }
        assertTrue(hasDifference, "随机抖动应使不同实例的固化搜索时长产生差异");
    }

    @Test
    void testJsonCodecAndStreamCodecRoundTrip() {
        String jsonStr = """
                {
                  "item": "tuanzis_mod:tactical_assault_pack",
                  "category": "BACKPACK",
                  "rarity": "RARE",
                  "grid_size": { "width": 3, "height": 3 },
                  "weight_kg": 2.5,
                  "base_value": 15000,
                  "base_search_seconds": 0.9,
                  "allowed_container_tags": ["#tuanzis_mod:general"],
                  "equipment_grid": { "slot_type": "BACKPACK", "columns": 6, "rows": 5 },
                  "sound_profile": "FABRIC_RUSTLE"
                }
                """;
        JsonElement json = JsonParser.parseString(jsonStr);
        ScavengerItemMeta parsed = ScavengerItemMeta.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();

        assertEquals(ScavengerCategory.BACKPACK, parsed.category());
        assertEquals(ScavengerRarity.RARE, parsed.rarity());
        assertTrue(parsed.equipmentGrid().isPresent());
        assertEquals(6, parsed.equipmentGrid().get().columns());
        assertEquals(5, parsed.equipmentGrid().get().rows());

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ScavengerItemMeta.STREAM_CODEC.encode(buf, parsed);
        ScavengerItemMeta decoded = ScavengerItemMeta.STREAM_CODEC.decode(buf);
        assertEquals(parsed, decoded, "网络流编解码往返必须完全一致");
    }

    @Test
    void testSortOrders() {
        ScavengerItemMeta commonCheap = ScavengerItemMeta.fallback(Identifier.fromNamespaceAndPath("tuanzis_mod", "a_cheap"));
        ScavengerItemMeta rareDense = new ScavengerItemMeta(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "b_chip"),
                ScavengerCategory.ELECTRONICS, ScavengerRarity.RARE,
                new ScavengerItemMeta.GridSize(1, 1), 0.2f, 10000, 0.8f,
                List.of("*"), Optional.empty(), ScavengerSoundProfile.TECH_BEEP, Optional.empty()
        );
        ScavengerItemMeta epicBulky = new ScavengerItemMeta(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "c_servo"),
                ScavengerCategory.INDUSTRIAL, ScavengerRarity.EPIC,
                new ScavengerItemMeta.GridSize(2, 2), 4.0f, 16000, 1.0f,
                List.of("*"), Optional.empty(), ScavengerSoundProfile.HEAVY_METAL, Optional.empty()
        );

        List<ScavengerItemMeta> list = new ArrayList<>(List.of(commonCheap, rareDense, epicBulky));

        list.sort(ScavengerSortOrder.BY_RARITY.comparator());
        assertEquals(epicBulky, list.get(0));
        assertEquals(rareDense, list.get(1));

        // 单格密度：rareDense = 10000/1 = 10000 > epicBulky = 16000/4 = 4000
        list.sort(ScavengerSortOrder.BY_VALUE_DENSITY.comparator());
        assertEquals(rareDense, list.get(0));
        assertEquals(epicBulky, list.get(1));
    }
}
