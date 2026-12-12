package me.tuanzi;

import me.tuanzi.util.DamageCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EarthPileHammerTest {

    @Test
    @DisplayName("测试地脉定桩锤直击伤害：冷却>=80% 造成100%伤害，冷却<80% 造成65%伤害")
    void testEarthPileHammerDirectDamage() {
        float baseDmg = 16.0f;

        // 冷却 >= 80%：造成 100% 攻击力
        assertEquals(16.0f, DamageCalculator.calcEarthPileHammerDirectDamage(baseDmg, 0.80f), 1e-6);
        assertEquals(16.0f, DamageCalculator.calcEarthPileHammerDirectDamage(baseDmg, 0.95f), 1e-6);
        assertEquals(16.0f, DamageCalculator.calcEarthPileHammerDirectDamage(baseDmg, 1.00f), 1e-6);

        // 冷却 < 80%：造成 65% 攻击力
        assertEquals(10.4f, DamageCalculator.calcEarthPileHammerDirectDamage(baseDmg, 0.79f), 1e-6);
        assertEquals(10.4f, DamageCalculator.calcEarthPileHammerDirectDamage(baseDmg, 0.50f), 1e-6);
        assertEquals(10.4f, DamageCalculator.calcEarthPileHammerDirectDamage(baseDmg, 0.00f), 1e-6);
    }

    @Test
    @DisplayName("测试定桩重击震荡波伤害（35% 物理伤害）")
    void testEarthPileShockwaveDamage() {
        // 未附魔基础面板 16.0 点时，震荡波单体物理伤害为 16.0 * 0.35 = 5.6 点
        assertEquals(5.6f, DamageCalculator.calcEarthPileShockwaveDamage(16.0f), 1e-6);

        // 附魔 5 级贯震满层首击 22.0 点时，震荡波单体物理伤害为 22.0 * 0.35 = 7.7 点
        assertEquals(7.7f, DamageCalculator.calcEarthPileShockwaveDamage(22.0f), 1e-6);
    }

    @Test
    @DisplayName("测试贯震铭刻 - 低攻速武器 (攻速 <= 1.0，如地脉定桩锤 0.8 攻速) 不触发降效")
    void testPervadingVibrationNormalSpeed() {
        float hammerSpeed = 0.8f;

        // 附魔 5 级，5 层满层：5 * (0.24 * 5) * 1.0 = 6.0 点
        assertEquals(6.0f, DamageCalculator.calcPervadingVibrationBonus(5, 5, hammerSpeed), 1e-6);

        // 附魔 5 级，1 层：1 * (0.24 * 5) * 1.0 = 1.2 点
        assertEquals(1.2f, DamageCalculator.calcPervadingVibrationBonus(5, 1, hammerSpeed), 1e-6);

        // 附魔 1 级，1 层：1 * (0.24 * 1) * 1.0 = 0.24 点
        assertEquals(0.24f, DamageCalculator.calcPervadingVibrationBonus(1, 1, hammerSpeed), 1e-6);

        // 附魔 1 级，5 层：5 * (0.24 * 1) * 1.0 = 1.2 点
        assertEquals(1.2f, DamageCalculator.calcPervadingVibrationBonus(1, 5, hammerSpeed), 1e-6);

        // 超过 5 层时自动截断为 5 层
        assertEquals(6.0f, DamageCalculator.calcPervadingVibrationBonus(5, 8, hammerSpeed), 1e-6);

        // 等级 <= 0 或 层数 <= 0 时为 0
        assertEquals(0.0f, DamageCalculator.calcPervadingVibrationBonus(0, 5, hammerSpeed), 1e-6);
        assertEquals(0.0f, DamageCalculator.calcPervadingVibrationBonus(5, 0, hammerSpeed), 1e-6);
    }

    @Test
    @DisplayName("测试贯震铭刻 - 高攻速武器 (攻速 > 1.0) 仅生效 17.5%")
    void testPervadingVibrationHighSpeed() {
        float swordSpeed = 1.6f;

        // 附魔 5 级，5 层满层：5 * (0.24 * 5) * 0.175 = 6.0 * 0.175 = 1.05 点
        assertEquals(1.05f, DamageCalculator.calcPervadingVibrationBonus(5, 5, swordSpeed), 1e-6);

        // 附魔 5 级，1 层：1 * (0.24 * 5) * 0.175 = 1.2 * 0.175 = 0.21 点
        assertEquals(0.21f, DamageCalculator.calcPervadingVibrationBonus(5, 1, swordSpeed), 1e-6);

        // 附魔 1 级，1 层：1 * (0.24 * 1) * 0.175 = 0.24 * 0.175 = 0.042 点
        assertEquals(0.042f, DamageCalculator.calcPervadingVibrationBonus(1, 1, swordSpeed), 1e-6);
    }
}
