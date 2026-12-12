package me.tuanzi.world.scavenger.loot.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import me.tuanzi.world.scavenger.loot.meta.EquipmentGridSpec;
import me.tuanzi.world.scavenger.loot.meta.ScavengerCategory;
import me.tuanzi.world.scavenger.loot.meta.ScavengerContainerDef;
import me.tuanzi.world.scavenger.loot.meta.ScavengerItemMeta;
import me.tuanzi.world.scavenger.loot.meta.ScavengerProgressionConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileReader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("【M8 数据驱动与数据包集成】真实 JSON 资源完备性与解码校验")
public class ScavengerDataPackIntegrationTest {

    private static final String DATA_DIR = "src/main/resources/data/tuanzis_mod";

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
    @DisplayName("校验所有 13 种拾荒回廊物品 JSON 文件均完整且符合 Codec 规范")
    void testAllItemJsonsValid() throws Exception {
        File itemsDir = new File(DATA_DIR, "scavenger_items");
        assertTrue(itemsDir.exists() && itemsDir.isDirectory(), "scavenger_items 目录必须存在");

        List<String> expectedItems = List.of(
                "scavenger_bandage_roll.json",
                "stasis_gel_injector.json",
                "phase_relay_chip.json",
                "hydraulic_servo_arm.json",
                "sector_07_cipher_card.json",
                "abyssal_prism_core.json",
                "field_sling_pack.json",
                "tactical_assault_pack.json",
                "expedition_heavy_rig.json",
                "proto_lockbox_1x2.json",
                "reinforced_safebox_2x2.json",
                "cipher_safebox_2x3.json",
                "aegis_core_vault_3x3.json"
        );

        for (String filename : expectedItems) {
            File file = new File(itemsDir, filename);
            assertTrue(file.exists(), "物品 JSON 文件必须存在: " + filename);

            try (FileReader reader = new FileReader(file)) {
                JsonElement json = JsonParser.parseReader(reader);
                var result = ScavengerItemMeta.CODEC.parse(JsonOps.INSTANCE, json);
                assertTrue(result.result().isPresent(), "Codec 解码失败: " + filename + " -> " + result.error());

                ScavengerItemMeta meta = result.result().get();
                assertNotNull(meta.itemId(), "物品 ID 不能为空: " + filename);
                assertNotNull(meta.category(), "类别不能为空: " + filename);
                assertNotNull(meta.rarity(), "品质不能为空: " + filename);
                assertTrue(meta.gridSize().width() >= 1 && meta.gridSize().height() >= 1, "网格尺寸必须 >= 1x1: " + filename);
                assertTrue(meta.weightKg() > 0.0f, "重量必须大于 0: " + filename);
                assertTrue(meta.baseValue() >= 0, "基础价值必须非负: " + filename);

                // 校验背包
                if (meta.category() == ScavengerCategory.BACKPACK) {
                    assertTrue(meta.equipmentGrid().isPresent(), "战术背包必须携带内部网格规格: " + filename);
                    assertEquals(EquipmentGridSpec.SlotType.BACKPACK, meta.equipmentGrid().get().slotType());
                    assertTrue(meta.equipmentGrid().get().columns() >= 4);
                    assertTrue(meta.equipmentGrid().get().rows() >= 4);
                }

                // 校验保险舱
                if (meta.category() == ScavengerCategory.SAFEBOX) {
                    assertTrue(meta.equipmentGrid().isPresent(), "黑匣保险舱必须携带内部网格规格: " + filename);
                    assertEquals(EquipmentGridSpec.SlotType.SAFEBOX, meta.equipmentGrid().get().slotType());
                    assertTrue(meta.equipmentGrid().get().columns() >= 1);
                    assertTrue(meta.equipmentGrid().get().rows() >= 2);
                }
            }
        }
    }

    @Test
    @DisplayName("校验黑匣数据核心箱容器 JSON 文件完备性")
    void testContainerJsonValid() throws Exception {
        File containersDir = new File(DATA_DIR, "scavenger_containers");
        File file = new File(containersDir, "blackbox_core_case.json");
        assertTrue(file.exists(), "黑匣数据核心箱容器 JSON 必须存在");

        try (FileReader reader = new FileReader(file)) {
            JsonElement json = JsonParser.parseReader(reader);
            var result = ScavengerContainerDef.CODEC.parse(JsonOps.INSTANCE, json);
            assertTrue(result.result().isPresent(), "容器 Codec 解码失败: " + result.error());

            ScavengerContainerDef def = result.result().get();
            assertEquals("tuanzis_mod:blackbox_core_case", def.containerId().toString());
            assertEquals(6, def.columns(), "必须为 6 列");
            assertEquals(6, def.rows(), "必须为 6 行");
            assertTrue(def.requiresSearch(), "回廊容器必须开启迷雾搜索");
            assertNotNull(def.lootGeneration(), "战利品生成规则不能为空");
            assertTrue(def.lootGeneration().minRolls() >= 1);
            assertTrue(def.lootGeneration().maxRolls() >= def.lootGeneration().minRolls());
        }
    }

    @Test
    @DisplayName("校验全局成长公式 progression.json 完备性")
    void testProgressionJsonValid() throws Exception {
        File file = new File(DATA_DIR, "scavenger_system/progression.json");
        assertTrue(file.exists(), "progression.json 必须存在");

        try (FileReader reader = new FileReader(file)) {
            JsonElement json = JsonParser.parseReader(reader);
            var result = ScavengerProgressionConfig.CODEC.parse(JsonOps.INSTANCE, json);
            assertTrue(result.result().isPresent(), "成长配置 Codec 解码失败: " + result.error());

            ScavengerProgressionConfig config = result.result().get();
            assertEquals(8, config.weightProgression().maxLevel());
            assertEquals(30.0f, config.weightProgression().baseOverweightKg());
            assertEquals(40.0f, config.weightProgression().baseOverloadedKg());
            assertEquals(5.0f, config.weightProgression().perLevelBonusKg());

            for (int lv = 2; lv <= 8; lv++) {
                List<ScavengerProgressionConfig.UpgradeCostEntry> costs = config.weightProgression().levelCosts().get(String.valueOf(lv));
                assertNotNull(costs, "负重等级 " + lv + " 必须配置升级消耗材料");
                assertFalse(costs.isEmpty(), "负重等级 " + lv + " 消耗材料列表不能为空");
            }

            assertEquals(10, config.stashProgression().maxLevel());
            assertEquals(9, config.stashProgression().columns());
            assertEquals(10, config.stashProgression().baseRows());
            assertEquals(5, config.stashProgression().perLevelBonusRows());

            for (int lv = 2; lv <= 10; lv++) {
                List<ScavengerProgressionConfig.UpgradeCostEntry> costs = config.stashProgression().levelCosts().get(String.valueOf(lv));
                assertNotNull(costs, "仓库等级 " + lv + " 必须配置升级消耗材料");
                assertFalse(costs.isEmpty(), "仓库等级 " + lv + " 消耗材料列表不能为空");
            }
        }
    }
}
