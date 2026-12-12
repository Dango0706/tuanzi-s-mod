package me.tuanzi;

import me.tuanzi.util.DamageCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StarRiftBladeTest {

    @Test
    @DisplayName("测试星隙裁刃对带有星隙目标的额外物理伤害（基础攻击力的 20%）")
    void testStarRiftBladeBonusDamage() {
        // 基础攻击力 7.0 时，20% 额外物理伤害为 1.4
        assertEquals(1.4f, DamageCalculator.calcStarRiftBladeBonusDamage(7.0f), 1e-6);
        assertEquals(1.0f, DamageCalculator.calcStarRiftBladeBonusDamage(5.0f), 1e-6);
        assertEquals(0.0f, DamageCalculator.calcStarRiftBladeBonusDamage(0.0f), 1e-6);
    }

    @Test
    @DisplayName("测试隙间裁决 - 本武器自身施加星隙加成（攻速+5%*lvl，伤害+2%*lvl）")
    void testGapVerdictBonusFromWeaponSelf() {
        for (int level = 1; level <= 4; level++) {
            DamageCalculator.GapVerdictBonus bonus = DamageCalculator.calcGapVerdictBonus(
                    level, true, 1.6f, 7.0f
            );
            assertEquals(0.05f * level, bonus.speedBonusRate(), 1e-6);
            assertEquals(0.02f * level, bonus.damageBonusRate(), 1e-6);
        }
    }

    @Test
    @DisplayName("测试隙间裁决 - 其他来源施加星隙加成（攻速+0.75%*lvl，伤害+0.75%*lvl）")
    void testGapVerdictBonusFromOtherSource() {
        for (int level = 1; level <= 4; level++) {
            DamageCalculator.GapVerdictBonus bonus = DamageCalculator.calcGapVerdictBonus(
                    level, false, 1.6f, 7.0f
            );
            assertEquals(0.0075f * level, bonus.speedBonusRate(), 1e-6);
            assertEquals(0.0075f * level, bonus.damageBonusRate(), 1e-6);
        }
    }

    @Test
    @DisplayName("测试隙间裁决 - 武器攻速高于 1.6 时攻速加成减半")
    void testGapVerdictSpeedPenalty() {
        // 攻速 2.0 > 1.6
        DamageCalculator.GapVerdictBonus bonusWeapon = DamageCalculator.calcGapVerdictBonus(
                2, true, 2.0f, 7.0f
        );
        // 本武器原本 5% * 2 = 10%，减半为 5%
        assertEquals(0.05f, bonusWeapon.speedBonusRate(), 1e-6);
        assertEquals(0.04f, bonusWeapon.damageBonusRate(), 1e-6);

        DamageCalculator.GapVerdictBonus bonusOther = DamageCalculator.calcGapVerdictBonus(
                2, false, 2.0f, 7.0f
        );
        // 其他来源原本 0.75% * 2 = 1.5%，减半为 0.75%
        assertEquals(0.0075f, bonusOther.speedBonusRate(), 1e-6);
        assertEquals(0.015f, bonusOther.damageBonusRate(), 1e-6);
    }

    @Test
    @DisplayName("测试隙间裁决 - 武器基础攻击力高于 7.0 时伤害加成减半")
    void testGapVerdictDamagePenalty() {
        // 基础攻击力 8.0 > 7.0 (例如狱髓剑)
        DamageCalculator.GapVerdictBonus bonusWeapon = DamageCalculator.calcGapVerdictBonus(
                3, true, 1.6f, 8.0f
        );
        // 本武器原本 2% * 3 = 6%，减半为 3%
        assertEquals(0.15f, bonusWeapon.speedBonusRate(), 1e-6);
        assertEquals(0.03f, bonusWeapon.damageBonusRate(), 1e-6);

        DamageCalculator.GapVerdictBonus bonusOther = DamageCalculator.calcGapVerdictBonus(
                3, false, 1.6f, 8.0f
        );
        // 其他来源原本 0.75% * 3 = 2.25%，减半为 1.125%
        assertEquals(0.0225f, bonusOther.speedBonusRate(), 1e-6);
        assertEquals(0.01125f, bonusOther.damageBonusRate(), 1e-6);
    }
}
