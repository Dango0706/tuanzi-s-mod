package me.tuanzi;

import me.tuanzi.util.DamageCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DamageCalculatorTest {

    @Test
    @DisplayName("测试弩附魔力量伤害加成计算")
    void testCrossbowPowerBonus() {
        assertEquals(0.0f, DamageCalculator.getCrossbowPowerBonus(0), 1e-6);
        assertEquals(0.0f, DamageCalculator.getCrossbowPowerBonus(-1), 1e-6);
        assertEquals(0.5f, DamageCalculator.getCrossbowPowerBonus(1), 1e-6);
        assertEquals(0.75f, DamageCalculator.getCrossbowPowerBonus(2), 1e-6);
        assertEquals(1.5f, DamageCalculator.getCrossbowPowerBonus(5), 1e-6);
    }

    @Test
    @DisplayName("测试古卷附魔-屹立不倒所需经验值公式计算与保底值")
    void testStandingFirmExperienceFormula() {
        // x = 0 时，原公式为 1，但存在保底值 minExp = 300 - 50 * level
        assertEquals(250L, DamageCalculator.calcStandingFirmExperience(0.0f, 1));
        assertEquals(200L, DamageCalculator.calcStandingFirmExperience(0.0f, 2));
        assertEquals(150L, DamageCalculator.calcStandingFirmExperience(0.0f, 3));
        assertEquals(100L, DamageCalculator.calcStandingFirmExperience(0.0f, 4));
        assertEquals(50L, DamageCalculator.calcStandingFirmExperience(0.0f, 5));

        // x 极小时仍受保底值约束
        assertEquals(250L, DamageCalculator.calcStandingFirmExperience(0.5f, 1));
        assertEquals(50L, DamageCalculator.calcStandingFirmExperience(0.1f, 5));

        // x = 2y 时 (t = 2/15 = t0)，低段上限处，E = floor(1 + 30969 * (4/225)) = 551，均大于保底值
        assertEquals(551L, DamageCalculator.calcStandingFirmExperience(2.0f, 1));
        assertEquals(551L, DamageCalculator.calcStandingFirmExperience(4.0f, 2));
        assertEquals(551L, DamageCalculator.calcStandingFirmExperience(10.0f, 5));

        // 题目示例: y = 1, x = 11 时，保留 1 血免疫 11 点，E 应为 21610
        assertEquals(21610L, DamageCalculator.calcStandingFirmExperience(11.0f, 1));

        // x = 15y 时 (t = 1)，达到基准 100 级总经验 30970
        assertEquals(30970L, DamageCalculator.calcStandingFirmExperience(15.0f, 1));
        assertEquals(30970L, DamageCalculator.calcStandingFirmExperience(75.0f, 5));

        // 无效等级
        assertEquals(Long.MAX_VALUE, DamageCalculator.calcStandingFirmExperience(10.0f, 0));
        assertEquals(Long.MAX_VALUE, DamageCalculator.calcStandingFirmExperience(10.0f, -1));
    }

    @Test
    @DisplayName("测试原版等级对应累计经验点数换算")
    void testExperienceForLevel() {
        assertEquals(0, DamageCalculator.getExperienceForLevel(0));
        assertEquals(7, DamageCalculator.getExperienceForLevel(1));
        assertEquals(352, DamageCalculator.getExperienceForLevel(16));
        assertEquals(1395, DamageCalculator.getExperienceForLevel(30));
        assertEquals(30970, DamageCalculator.getExperienceForLevel(100));
    }

    @Test
    @DisplayName("测试反解当前经验最多可抵挡致死伤害与保底门槛")
    void testCalcMaxBlockableDamage() {
        // 等级 1: 保底经验为 250，totalExp <= 250 时无法抵挡致死伤害
        assertEquals(0.0f, DamageCalculator.calcMaxBlockableDamage(0, 1), 1e-4);
        assertEquals(0.0f, DamageCalculator.calcMaxBlockableDamage(1, 1), 1e-4);
        assertEquals(0.0f, DamageCalculator.calcMaxBlockableDamage(250, 1), 1e-4);
        // totalExp = 251 (eCap = 250) 时，刚好跨过保底门槛，可抵挡 > 0 伤害
        float blockAt251 = DamageCalculator.calcMaxBlockableDamage(251, 1);
        org.junit.jupiter.api.Assertions.assertTrue(blockAt251 > 1.0f);

        // 等级 5: 保底经验为 50，totalExp <= 50 时返回 0.0f
        assertEquals(0.0f, DamageCalculator.calcMaxBlockableDamage(50, 5), 1e-4);
        float blockAt51 = DamageCalculator.calcMaxBlockableDamage(51, 5);
        org.junit.jupiter.api.Assertions.assertTrue(blockAt51 > 0.0f);

        // 临界低段 x = 2y 时，需要 E(2, 1) = 551，因此持有 552 点经验时可抵挡 2.0 点致死伤害
        assertEquals(2.0f, DamageCalculator.calcMaxBlockableDamage(552, 1), 1e-2);
        assertEquals(10.0f, DamageCalculator.calcMaxBlockableDamage(552, 5), 1e-2);

        // 100级基准 x = 15y 时，需要 E = 30970，持有 30971 点经验时正好可抵挡 15.0 点伤害
        assertEquals(15.0f, DamageCalculator.calcMaxBlockableDamage(30971, 1), 1e-2);
        assertEquals(75.0f, DamageCalculator.calcMaxBlockableDamage(30971, 5), 1e-2);

        // 题目示例 y = 1, x = 11 时对应 E = 21610，持有 21611 时可抵挡 11.0 点伤害
        assertEquals(11.0f, DamageCalculator.calcMaxBlockableDamage(21611, 1), 1e-2);
    }
}
