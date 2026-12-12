package me.tuanzi;

import me.tuanzi.util.EternalEnchantmentHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EternalEnchantmentTest {

    @Test
    @DisplayName("测试永恒附魔铁砧经验计算公式：原有附魔数 × 8，最低 8 级")
    void testEternalAnvilCostFormula() {
        assertEquals(8, EternalEnchantmentHelper.calculateAnvilCost(0), "0 个原有附魔时应最低消耗 8 级");
        assertEquals(8, EternalEnchantmentHelper.calculateAnvilCost(1), "1 个原有附魔时应消耗 8 级");
        assertEquals(16, EternalEnchantmentHelper.calculateAnvilCost(2), "2 个原有附魔时应消耗 16 级");
        assertEquals(24, EternalEnchantmentHelper.calculateAnvilCost(3), "3 个原有附魔时应消耗 24 级");
        assertEquals(40, EternalEnchantmentHelper.calculateAnvilCost(5), "5 个原有附魔时应消耗 40 级");
        assertEquals(64, EternalEnchantmentHelper.calculateAnvilCost(8), "8 个原有附魔时应消耗 64 级");
    }

    @Test
    @DisplayName("测试永恒附魔基础常量与空值安全防御")
    void testEternalHelperNullSafety() {
        assertFalse(EternalEnchantmentHelper.hasEternal(null), "null ItemStack 不应判定为拥有永恒附魔");
        assertFalse(EternalEnchantmentHelper.containsEternal(null), "null 附魔集合不应判定为包含永恒附魔");
        assertDoesNotThrow(() -> EternalEnchantmentHelper.applyUnbreakable(null), "对 null 调用 applyUnbreakable 不应抛出异常");
    }
}
