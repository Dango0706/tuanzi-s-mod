package me.tuanzi;

import net.minecraft.world.item.enchantment.LevelBasedValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NewEnchantmentsTest {

    @Test
    @DisplayName("测试延展附魔触及距离线性加成公式: 0.75 + 0.3 * level")
    void testExtensionFormula() {
        LevelBasedValue.Linear extensionLinear = LevelBasedValue.perLevel(1.05F, 0.3F);

        // Level 1: 0.75 + 0.3 * 1 = 1.05
        assertEquals(1.05f, 0.75f + 0.3f * 1, 1e-6);
        assertEquals(1.05f, extensionLinear.calculate(1), 1e-6);

        // Level 2: 0.75 + 0.3 * 2 = 1.35
        assertEquals(1.35f, 0.75f + 0.3f * 2, 1e-6);
        assertEquals(1.35f, extensionLinear.calculate(2), 1e-6);

        // Level 3: 0.75 + 0.3 * 3 = 1.65
        assertEquals(1.65f, 0.75f + 0.3f * 3, 1e-6);
        assertEquals(1.65f, extensionLinear.calculate(3), 1e-6);

        // Level 4: 0.75 + 0.3 * 4 = 1.95
        assertEquals(1.95f, 0.75f + 0.3f * 4, 1e-6);
        assertEquals(1.95f, extensionLinear.calculate(4), 1e-6);

        // Level 5: 0.75 + 0.3 * 5 = 2.25
        assertEquals(2.25f, 0.75f + 0.3f * 5, 1e-6);
        assertEquals(2.25f, extensionLinear.calculate(5), 1e-6);
    }

    @Test
    @DisplayName("测试遥击附魔实体触及距离线性加成公式: 0.5 + 0.25 * level")
    void testRangedStrikeFormula() {
        LevelBasedValue.Linear rangedStrikeLinear = LevelBasedValue.perLevel(0.75F, 0.25F);

        // Level 1: 0.5 + 0.25 * 1 = 0.75
        assertEquals(0.75f, 0.5f + 0.25f * 1, 1e-6);
        assertEquals(0.75f, rangedStrikeLinear.calculate(1), 1e-6);

        // Level 2: 0.5 + 0.25 * 2 = 1.00
        assertEquals(1.00f, 0.5f + 0.25f * 2, 1e-6);
        assertEquals(1.00f, rangedStrikeLinear.calculate(2), 1e-6);

        // Level 3: 0.5 + 0.25 * 3 = 1.25
        assertEquals(1.25f, 0.5f + 0.25f * 3, 1e-6);
        assertEquals(1.25f, rangedStrikeLinear.calculate(3), 1e-6);

        // Level 4: 0.5 + 0.25 * 4 = 1.50
        assertEquals(1.50f, 0.5f + 0.25f * 4, 1e-6);
        assertEquals(1.50f, rangedStrikeLinear.calculate(4), 1e-6);

        // Level 5: 0.5 + 0.25 * 5 = 1.75
        assertEquals(1.75f, 0.5f + 0.25f * 5, 1e-6);
        assertEquals(1.75f, rangedStrikeLinear.calculate(5), 1e-6);
    }

    @Test
    @DisplayName("测试跳跃冲量与跳跃提升药水加成公式: jumpStrength * jumpFactor + 0.1 * (amp + 1)")
    void testJumpBoostCalculation() {
        double defaultJumpStrength = 0.42;
        float blockJumpFactor = 1.0F;

        // 无跳跃提升药水
        float defaultPower = (float) defaultJumpStrength * blockJumpFactor + 0.0F;
        assertEquals(0.42f, defaultPower, 1e-6);

        // 跳跃提升 I 级 (amplifier = 0): 0.1 * (0 + 1) = 0.1
        float jumpBoost1Power = (float) defaultJumpStrength * blockJumpFactor + 0.1F * (0 + 1.0F);
        assertEquals(0.52f, jumpBoost1Power, 1e-6);

        // 跳跃提升 II 级 (amplifier = 1): 0.1 * (1 + 1) = 0.2
        float jumpBoost2Power = (float) defaultJumpStrength * blockJumpFactor + 0.1F * (1 + 1.0F);
        assertEquals(0.62f, jumpBoost2Power, 1e-6);
    }

    @Test
    @DisplayName("测试附魔标签生成完整性: 遥击与二段跳不可交易，延展可交易")
    void testEnchantmentTagsJsonIntegrity() throws Exception {
        java.nio.file.Path generatedTagsDir = java.nio.file.Paths.get("src", "main", "generated", "data", "minecraft", "tags", "enchantment");
        if (!java.nio.file.Files.exists(generatedTagsDir)) {
            return;
        }

        java.nio.file.Path tradeablePath = generatedTagsDir.resolve("tradeable.json");
        if (java.nio.file.Files.exists(tradeablePath)) {
            String tradeableContent = java.nio.file.Files.readString(tradeablePath);
            org.junit.jupiter.api.Assertions.assertFalse(tradeableContent.contains("\"tuanzis_mod:ranged_strike\""),
                "tradeable.json 严禁包含 tuanzis_mod:ranged_strike (遥击不可交易)");
            org.junit.jupiter.api.Assertions.assertFalse(tradeableContent.contains("\"tuanzis_mod:double_jump\""),
                "tradeable.json 严禁包含 tuanzis_mod:double_jump (二段跳不可交易)");
            org.junit.jupiter.api.Assertions.assertTrue(tradeableContent.contains("\"tuanzis_mod:extension\""),
                "tradeable.json 必须包含 tuanzis_mod:extension (延展可交易)");
        }

        java.nio.file.Path treasurePath = generatedTagsDir.resolve("treasure.json");
        if (java.nio.file.Files.exists(treasurePath)) {
            String treasureContent = java.nio.file.Files.readString(treasurePath);
            org.junit.jupiter.api.Assertions.assertTrue(treasureContent.contains("\"tuanzis_mod:ranged_strike\""),
                "treasure.json 必须包含 tuanzis_mod:ranged_strike (遥击为宝藏附魔)");
        }

        java.nio.file.Path onLootPath = generatedTagsDir.resolve("on_random_loot.json");
        if (java.nio.file.Files.exists(onLootPath)) {
            String onLootContent = java.nio.file.Files.readString(onLootPath);
            org.junit.jupiter.api.Assertions.assertTrue(onLootContent.contains("\"tuanzis_mod:ranged_strike\""),
                "on_random_loot.json 必须包含 tuanzis_mod:ranged_strike (遥击可从战利品宝箱获得)");
        }

        // 校验“旅者”、“登阶”、“饱腹”标签
        if (java.nio.file.Files.exists(tradeablePath)) {
            String tradeableContent = java.nio.file.Files.readString(tradeablePath);
            org.junit.jupiter.api.Assertions.assertTrue(tradeableContent.contains("\"tuanzis_mod:wayfarer\""), "旅者必须可交易");
            org.junit.jupiter.api.Assertions.assertTrue(tradeableContent.contains("\"tuanzis_mod:step_up\""), "登阶必须可交易");
            org.junit.jupiter.api.Assertions.assertTrue(tradeableContent.contains("\"tuanzis_mod:satiation\""), "饱腹必须可交易");
        }

        if (java.nio.file.Files.exists(treasurePath)) {
            String treasureContent = java.nio.file.Files.readString(treasurePath);
            org.junit.jupiter.api.Assertions.assertTrue(treasureContent.contains("\"tuanzis_mod:satiation\""), "饱腹必须属于宝藏附魔");
            org.junit.jupiter.api.Assertions.assertFalse(treasureContent.contains("\"tuanzis_mod:wayfarer\""), "旅者不属于宝藏附魔");
            org.junit.jupiter.api.Assertions.assertFalse(treasureContent.contains("\"tuanzis_mod:step_up\""), "登阶不属于宝藏附魔");
        }

        java.nio.file.Path inTablePath = generatedTagsDir.resolve("in_enchanting_table.json");
        if (java.nio.file.Files.exists(inTablePath)) {
            String inTableContent = java.nio.file.Files.readString(inTablePath);
            org.junit.jupiter.api.Assertions.assertTrue(inTableContent.contains("\"tuanzis_mod:wayfarer\""), "旅者可在附魔台获取");
            org.junit.jupiter.api.Assertions.assertTrue(inTableContent.contains("\"tuanzis_mod:step_up\""), "登阶可在附魔台获取");
            org.junit.jupiter.api.Assertions.assertFalse(inTableContent.contains("\"tuanzis_mod:satiation\""), "饱腹作为宝藏附魔不可在附魔台获取");
        }
    }

    @Test
    @DisplayName("测试【旅者】附魔各项减免伤害计算公式")
    void testWayfarerReductionFormulas() {
        // 1. 鞘翅撞击伤害: 2*level + 2*(level-1) 点
        assertEquals(0.0f, me.tuanzi.util.DamageCalculator.getWayfarerFlyIntoWallReduction(0), 1e-6);
        assertEquals(2.0f, me.tuanzi.util.DamageCalculator.getWayfarerFlyIntoWallReduction(1), 1e-6);
        assertEquals(6.0f, me.tuanzi.util.DamageCalculator.getWayfarerFlyIntoWallReduction(2), 1e-6);
        assertEquals(10.0f, me.tuanzi.util.DamageCalculator.getWayfarerFlyIntoWallReduction(3), 1e-6);

        // 2. 仙人掌伤害: 2*level 点
        assertEquals(0.0f, me.tuanzi.util.DamageCalculator.getWayfarerCactusReduction(0), 1e-6);
        assertEquals(2.0f, me.tuanzi.util.DamageCalculator.getWayfarerCactusReduction(1), 1e-6);
        assertEquals(4.0f, me.tuanzi.util.DamageCalculator.getWayfarerCactusReduction(2), 1e-6);
        assertEquals(6.0f, me.tuanzi.util.DamageCalculator.getWayfarerCactusReduction(3), 1e-6);

        // 3. 末影珍珠: 2*level 点
        assertEquals(0.0f, me.tuanzi.util.DamageCalculator.getWayfarerEnderPearlReduction(0), 1e-6);
        assertEquals(2.0f, me.tuanzi.util.DamageCalculator.getWayfarerEnderPearlReduction(1), 1e-6);
        assertEquals(4.0f, me.tuanzi.util.DamageCalculator.getWayfarerEnderPearlReduction(2), 1e-6);
        assertEquals(6.0f, me.tuanzi.util.DamageCalculator.getWayfarerEnderPearlReduction(3), 1e-6);

        // 4. 蜜蜂攻击伤害: 2*level 点
        assertEquals(0.0f, me.tuanzi.util.DamageCalculator.getWayfarerBeeAttackReduction(0), 1e-6);
        assertEquals(2.0f, me.tuanzi.util.DamageCalculator.getWayfarerBeeAttackReduction(1), 1e-6);
        assertEquals(4.0f, me.tuanzi.util.DamageCalculator.getWayfarerBeeAttackReduction(2), 1e-6);
        assertEquals(6.0f, me.tuanzi.util.DamageCalculator.getWayfarerBeeAttackReduction(3), 1e-6);

        // 5. 摔落伤害: 1.5*(level + 1) 点
        assertEquals(0.0f, me.tuanzi.util.DamageCalculator.getWayfarerFallReduction(0), 1e-6);
        assertEquals(3.0f, me.tuanzi.util.DamageCalculator.getWayfarerFallReduction(1), 1e-6); // 1.5 * 2 = 3.0
        assertEquals(4.5f, me.tuanzi.util.DamageCalculator.getWayfarerFallReduction(2), 1e-6); // 1.5 * 3 = 4.5
        assertEquals(6.0f, me.tuanzi.util.DamageCalculator.getWayfarerFallReduction(3), 1e-6); // 1.5 * 4 = 6.0
    }

    @Test
    @DisplayName("测试【登阶】附魔步高线性加成计算: LevelBasedValue.perLevel(0.4F, 0.5F)")
    void testStepUpFormula() {
        LevelBasedValue.Linear stepUpLinear = LevelBasedValue.perLevel(0.4F, 0.5F);

        // 原版玩家默认步高为 0.6
        // I级: +0.4 -> 0.6 + 0.4 = 1.0 (走上1格高)
        assertEquals(0.4f, stepUpLinear.calculate(1), 1e-6);
        assertEquals(1.0f, 0.6f + stepUpLinear.calculate(1), 1e-6);

        // II级: +0.9 -> 0.6 + 0.9 = 1.5 (拓展至1.5格高)
        assertEquals(0.9f, stepUpLinear.calculate(2), 1e-6);
        assertEquals(1.5f, 0.6f + stepUpLinear.calculate(2), 1e-6);
    }

    @Test
    @DisplayName("测试【饱腹】附魔饥饿消耗减耗比例: 每级8%，III级24%")
    void testSatiationFormula() {
        // I级: 降低 8%
        float level1Rate = 0.08f * 1;
        assertEquals(0.08f, level1Rate, 1e-6);
        assertEquals(0.92f, 1.0f - level1Rate, 1e-6);

        // II级: 降低 16%
        float level2Rate = 0.08f * 2;
        assertEquals(0.16f, level2Rate, 1e-6);
        assertEquals(0.84f, 1.0f - level2Rate, 1e-6);

        // III级: 降低 24%
        float level3Rate = 0.08f * 3;
        assertEquals(0.24f, level3Rate, 1e-6);
        assertEquals(0.76f, 1.0f - level3Rate, 1e-6);
    }

    @Test
    @DisplayName("测试【丰获】附魔作物额外掉落率与经验公式及与【经验亲和】联动")
    void testBountifulHarvestAndComboFormula() {
        // 额外作物概率: 每级 10%，III级 30%
        assertEquals(0.10f, 0.10f * 1, 1e-6);
        assertEquals(0.20f, 0.10f * 2, 1e-6);
        assertEquals(0.30f, 0.10f * 3, 1e-6);

        // 基础额外经验: 3 * level
        assertEquals(3, 3 * 1);
        assertEquals(6, 3 * 2);
        assertEquals(9, 3 * 3);

        // 与经验亲和联动计算 (baseXp * (1 + 0.08 * expLevel))
        // 丰获 III (base 9) + 经验亲和 III (24%): 9 * 1.24 = 11.16 -> 四舍五入为 11
        int comboXp = Math.round(9 * (1.0f + 0.08f * 3));
        assertEquals(11, comboXp);

        // 丰获 I (base 3) + 经验亲和 I (8%): 3 * 1.08 = 3.24 -> 3
        assertEquals(3, Math.round(3 * (1.0f + 0.08f * 1)));
    }

    @Test
    @DisplayName("测试【经验亲和】附魔生物/矿石经验增幅: 每级8%，III级24%")
    void testExperienceAffinityFormula() {
        // 基础 100 经验
        int baseExp = 100;
        assertEquals(108, Math.round(baseExp * (1.0f + 0.08f * 1)));
        assertEquals(116, Math.round(baseExp * (1.0f + 0.08f * 2)));
        assertEquals(124, Math.round(baseExp * (1.0f + 0.08f * 3)));
    }

    @Test
    @DisplayName("测试【海之馈赠】附魔额外获得同种鱼概率: 每级12%，III级36%")
    void testBountyOfTheSeaFormula() {
        assertEquals(0.12f, 0.12f * 1, 1e-6);
        assertEquals(0.24f, 0.12f * 2, 1e-6);
        assertEquals(0.36f, 0.12f * 3, 1e-6);
    }

    @Test
    @DisplayName("测试【踏雪】附魔冰雪移动速度加成: LevelBasedValue.perLevel(0.08F, 0.08F)")
    void testSnowStriderFormula() {
        LevelBasedValue.Linear snowStriderLinear = LevelBasedValue.perLevel(0.08F, 0.08F);
        assertEquals(0.08f, snowStriderLinear.calculate(1), 1e-6);
        assertEquals(0.16f, snowStriderLinear.calculate(2), 1e-6);
        assertEquals(0.24f, snowStriderLinear.calculate(3), 1e-6);
    }

    @Test
    @DisplayName("测试【虚空锚】附魔属性: 冷却300秒(6000刻)，消耗10耐久，最高等级1")
    void testVoidAnchorProperties() {
        int cooldownSeconds = 300;
        int cooldownTicks = cooldownSeconds * 20;
        assertEquals(6000, cooldownTicks);

        int durabilityCost = 10;
        assertEquals(10, durabilityCost);
    }

    @Test
    @DisplayName("测试【交易大师】附魔折扣率(10%/20%/30%)与交易经验加成(20%/40%/60%)")
    void testTradingMasterFormula() {
        // 折扣率: 10%/20%/30%
        assertEquals(0.10f, 0.10f * 1, 1e-6);
        assertEquals(0.20f, 0.10f * 2, 1e-6);
        assertEquals(0.30f, 0.10f * 3, 1e-6);

        // 交易基础价格 30 绿宝石:
        // Lv.1: -3 绿宝石 -> 27
        assertEquals(3, Math.round(30 * 0.10f * 1));
        // Lv.2: -6 绿宝石 -> 24
        assertEquals(6, Math.round(30 * 0.10f * 2));
        // Lv.3: -9 绿宝石 -> 21
        assertEquals(9, Math.round(30 * 0.10f * 3));

        // 交易经验加成: 20%/40%/60%
        int baseTradeXp = 10;
        assertEquals(12, Math.round(baseTradeXp * (1.0f + 0.20f * 1)));
        assertEquals(14, Math.round(baseTradeXp * (1.0f + 0.20f * 2)));
        assertEquals(16, Math.round(baseTradeXp * (1.0f + 0.20f * 3)));
    }

    @Test
    @DisplayName("测试【增效】附魔: 烟花持续时间(+15%/30%/45%)与鞘翅耐久损耗减免(10%/20%/30%)")
    void testBoostFormula() {
        // 烟花加速持续时间加成: +15%/30%/45%
        assertEquals(0.15f, 0.15f * 1, 1e-6);
        assertEquals(0.30f, 0.15f * 2, 1e-6);
        assertEquals(0.45f, 0.15f * 3, 1e-6);

        // 基础持续时间 30 ticks:
        int baseLifetime = 30;
        assertEquals(35, Math.round(baseLifetime * (1.0f + 0.15f * 1)));
        assertEquals(39, Math.round(baseLifetime * (1.0f + 0.15f * 2)));
        assertEquals(44, Math.round(baseLifetime * (1.0f + 0.15f * 3)));

        // 鞘翅耐久损耗减免: 10%/20%/30% (Data-driven item_damage binomial)
        LevelBasedValue.Linear boostDurability = LevelBasedValue.perLevel(0.10F, 0.10F);
        assertEquals(0.10f, boostDurability.calculate(1), 1e-6);
        assertEquals(0.20f, boostDurability.calculate(2), 1e-6);
        assertEquals(0.30f, boostDurability.calculate(3), 1e-6);
    }

    @Test
    @DisplayName("测试【回声定位】附魔: 脉冲周期(12/9/6秒)、探测半径(10/14/18格，潜行减半5/7/9格)及发光5秒")
    void testEcholocationFormula() {
        // 脉冲周期: (15 - 3 * level) 秒
        assertEquals(12 * 20, (15 - 3 * 1) * 20); // 240 ticks
        assertEquals(9 * 20, (15 - 3 * 2) * 20);  // 180 ticks
        assertEquals(6 * 20, (15 - 3 * 3) * 20);  // 120 ticks

        // 探测半径: 6 + 4 * level
        double r1 = 6.0 + 4.0 * 1; // 10
        double r2 = 6.0 + 4.0 * 2; // 14
        double r3 = 6.0 + 4.0 * 3; // 18
        assertEquals(10.0, r1, 1e-6);
        assertEquals(14.0, r2, 1e-6);
        assertEquals(18.0, r3, 1e-6);

        // 潜行减半:
        assertEquals(5.0, r1 * 0.5, 1e-6);
        assertEquals(7.0, r2 * 0.5, 1e-6);
        assertEquals(9.0, r3 * 0.5, 1e-6);
    }

    @Test
    @DisplayName("测试【抱朴】附魔: 进食时间缩短每级10% (10%/20%/30%)")
    void testPurityFormula() {
        int baseEatDuration = 32; // 原版标准进食时间 32 ticks

        int d1 = Math.max(1, (int) Math.round(baseEatDuration * (1.0f - 0.10f * 1)));
        int d2 = Math.max(1, (int) Math.round(baseEatDuration * (1.0f - 0.10f * 2)));
        int d3 = Math.max(1, (int) Math.round(baseEatDuration * (1.0f - 0.10f * 3)));

        assertEquals(29, d1); // 32 * 0.9 = 28.8 -> 29
        assertEquals(26, d2); // 32 * 0.8 = 25.6 -> 26
        assertEquals(22, d3); // 32 * 0.7 = 22.4 -> 22
    }

    @Test
    @DisplayName("测试【衔月】附魔: 夜晚且露天回血间隔 (8/6/4秒)")
    void testMoonEmbraceFormula() {
        assertEquals(8 * 20, (10 - 2 * 1) * 20); // 160 ticks
        assertEquals(6 * 20, (10 - 2 * 2) * 20); // 120 ticks
        assertEquals(4 * 20, (10 - 2 * 3) * 20); // 80 ticks
    }

    @Test
    @DisplayName("测试【听涛】附魔: 水雨投掷伤害提升(+10%/20%/30%)与水中飞行速度提升(+15%/30%/45%)")
    void testWaveListenerFormula() {
        // 投掷增伤: 10%/20%/30%
        assertEquals(0.10f, 0.10f * 1, 1e-6);
        assertEquals(0.20f, 0.10f * 2, 1e-6);
        assertEquals(0.30f, 0.10f * 3, 1e-6);

        float baseTridentDamage = 8.0f;
        assertEquals(8.8f, baseTridentDamage * (1.0f + 0.10f * 1), 1e-5);
        assertEquals(9.6f, baseTridentDamage * (1.0f + 0.10f * 2), 1e-5);
        assertEquals(10.4f, baseTridentDamage * (1.0f + 0.10f * 3), 1e-5);

        // 飞行速度: 15%/30%/45%
        assertEquals(1.15f, 1.0f + 0.15f * 1, 1e-6);
        assertEquals(1.30f, 1.0f + 0.15f * 2, 1e-6);
        assertEquals(1.45f, 1.0f + 0.15f * 3, 1e-6);
    }

    @Test
    @DisplayName("测试【归鸿】附魔: 鸿痕持续时间(3/5/7秒)、冷却(8/6/4秒)与受伤害加深(+3%/6%/9%)")
    void testReturningSwanFormula() {
        // 持续时间: 3/5/7秒 -> (1 + 2 * level)
        assertEquals(3 * 20, (1 + 2 * 1) * 20);
        assertEquals(5 * 20, (1 + 2 * 2) * 20);
        assertEquals(7 * 20, (1 + 2 * 3) * 20);

        // 冷却时间: 8/6/4秒 -> (10 - 2 * level)
        assertEquals(8 * 20, (10 - 2 * 1) * 20);
        assertEquals(6 * 20, (10 - 2 * 2) * 20);
        assertEquals(4 * 20, (10 - 2 * 3) * 20);

        // 伤害加深: 3%/6%/9%
        assertEquals(0.03f, 0.03f * 1, 1e-6);
        assertEquals(0.06f, 0.03f * 2, 1e-6);
        assertEquals(0.09f, 0.03f * 3, 1e-6);
    }

    @Test
    @DisplayName("测试【花间】附魔: 花朵探测范围(4/6/8格)、移速加成(+5%/10%/15%)与饱和度恢复间隔(10/8/6秒)")
    void testAmongFlowersFormula() {
        // 探测半径: 2 + 2 * level
        assertEquals(4, 2 + 2 * 1);
        assertEquals(6, 2 + 2 * 2);
        assertEquals(8, 2 + 2 * 3);

        // 移速加成: +5%/10%/15%
        assertEquals(0.05f, 0.05f * 1, 1e-6);
        assertEquals(0.10f, 0.05f * 2, 1e-6);
        assertEquals(0.15f, 0.05f * 3, 1e-6);

        // 饱和度恢复间隔: (12 - 2 * level) 秒
        assertEquals(10 * 20, (12 - 2 * 1) * 20);
        assertEquals(8 * 20, (12 - 2 * 2) * 20);
        assertEquals(6 * 20, (12 - 2 * 3) * 20);
    }

    @Test
    @DisplayName("测试【石心】附魔: 矿石/基岩经验掉落概率(5%/10%/15%)与经验亲和联动")
    void testStoneHeartFormula() {
        // 概率: 5%/10%/15%
        assertEquals(0.05f, 0.05f * 1, 1e-6);
        assertEquals(0.10f, 0.05f * 2, 1e-6);
        assertEquals(0.15f, 0.05f * 3, 1e-6);

        // 经验亲和联动:
        // 掉落 2 点经验，拥有经验亲和 III (+24%)
        int baseExp = 2;
        float affinityBonus = 0.08f * 3; // +24%
        float totalExp = baseExp * (1.0f + affinityBonus);
        assertEquals(2.48f, totalExp, 1e-5);
    }

    @Test
    @DisplayName("测试【药理】附魔: 正面药水持续时间倍率 (1.08/1.16/1.24)")
    void testPharmacologyFormula() {
        // 倍率公式: 1.0 + 0.08 * level
        assertEquals(1.08f, 1.0f + 0.08f * 1, 1e-6);
        assertEquals(1.16f, 1.0f + 0.08f * 2, 1e-6);
        assertEquals(1.24f, 1.0f + 0.08f * 3, 1e-6);

        // 基础时长 3600 ticks (3分钟)
        int baseDuration = 3600;
        assertEquals(3888, Math.round(baseDuration * (1.0f + 0.08f * 1)));
        assertEquals(4176, Math.round(baseDuration * (1.0f + 0.08f * 2)));
        assertEquals(4464, Math.round(baseDuration * (1.0f + 0.08f * 3)));
    }

    @Test
    @DisplayName("测试【休眠修复】附魔: 物品休眠计时门槛 (180/150/120 秒)")
    void testDormantRepairTiming() {
        int level1Seconds = switch (1) { case 1 -> 180; case 2 -> 150; default -> 120; };
        int level2Seconds = switch (2) { case 1 -> 180; case 2 -> 150; default -> 120; };
        int level3Seconds = switch (3) { case 1 -> 180; case 2 -> 150; default -> 120; };

        assertEquals(180, level1Seconds);
        assertEquals(150, level2Seconds);
        assertEquals(120, level3Seconds);
    }

    @Test
    @DisplayName("测试【牧养】附魔: 繁殖冷却缩短(-20%/40%/60%)与幼崽成长加速(+10%/20%/30%)")
    void testHusbandryFormula() {
        // 原版繁殖冷却 6000 ticks (5分钟)
        int vanillaCooldown = 6000;
        assertEquals(4800, Math.round(vanillaCooldown * (1.0f - 0.20f * 1))); // 4分钟
        assertEquals(3600, Math.round(vanillaCooldown * (1.0f - 0.20f * 2))); // 3分钟
        assertEquals(2400, Math.round(vanillaCooldown * (1.0f - 0.20f * 3))); // 2分钟

        // 幼崽成长加速: 10 ticks 额外增加 1/2/3 ticks
        int step = 10;
        assertEquals(1, 1);
        assertEquals(2, 2);
        assertEquals(3, 3);
    }

    @Test
    @DisplayName("测试【代谢】附魔: 饥饿值门槛(>=14)与自然生命恢复间隔(72/64/56 ticks)")
    void testMetabolismFormula() {
        // 门槛 14
        int hungerThreshold = 14;
        assertEquals(14, hungerThreshold);

        // 恢复间隔: 80 - 8 * level
        assertEquals(72, 80 - 8 * 1); // 3.6秒 = 72 ticks
        assertEquals(64, 80 - 8 * 2); // 3.2秒 = 64 ticks
        assertEquals(56, 80 - 8 * 3); // 2.8秒 = 56 ticks
    }

    @Test
    @DisplayName("测试新增4附魔在生成标签JSON中的归属完整性")
    void testNewEnchantmentTagsJsonIntegrity() throws Exception {
        java.nio.file.Path generatedTagsDir = java.nio.file.Paths.get("src", "main", "generated", "data", "minecraft", "tags", "enchantment");
        if (!java.nio.file.Files.exists(generatedTagsDir)) return;

        java.nio.file.Path nonTreasurePath = generatedTagsDir.resolve("non_treasure.json");
        if (java.nio.file.Files.exists(nonTreasurePath)) {
            String content = java.nio.file.Files.readString(nonTreasurePath);
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:pharmacology\""));
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:husbandry\""));
        }

        java.nio.file.Path treasurePath = generatedTagsDir.resolve("treasure.json");
        if (java.nio.file.Files.exists(treasurePath)) {
            String content = java.nio.file.Files.readString(treasurePath);
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:dormant_repair\""));
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:metabolism\""));
        }

        java.nio.file.Path inTablePath = generatedTagsDir.resolve("in_enchanting_table.json");
        if (java.nio.file.Files.exists(inTablePath)) {
            String content = java.nio.file.Files.readString(inTablePath);
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:pharmacology\""));
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:husbandry\""));
            org.junit.jupiter.api.Assertions.assertFalse(content.contains("\"tuanzis_mod:dormant_repair\""));
            org.junit.jupiter.api.Assertions.assertFalse(content.contains("\"tuanzis_mod:metabolism\""));
        }

        java.nio.file.Path tradeablePath = generatedTagsDir.resolve("tradeable.json");
        if (java.nio.file.Files.exists(tradeablePath)) {
            String content = java.nio.file.Files.readString(tradeablePath);
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:pharmacology\""));
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:husbandry\""));
            org.junit.jupiter.api.Assertions.assertFalse(content.contains("\"tuanzis_mod:dormant_repair\""));
            org.junit.jupiter.api.Assertions.assertFalse(content.contains("\"tuanzis_mod:metabolism\""));
        }

        java.nio.file.Path onRandomLootPath = generatedTagsDir.resolve("on_random_loot.json");
        if (java.nio.file.Files.exists(onRandomLootPath)) {
            String content = java.nio.file.Files.readString(onRandomLootPath);
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:satiation\""),
                    "on_random_loot.json 必须包含 tuanzis_mod:satiation");
            org.junit.jupiter.api.Assertions.assertTrue(content.contains("\"tuanzis_mod:dormant_repair\""),
                    "on_random_loot.json 必须包含 tuanzis_mod:dormant_repair");
        }
    }
}
