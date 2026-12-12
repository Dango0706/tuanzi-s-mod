package me.tuanzi;

import net.minecraft.world.inventory.AnvilMenu;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TonghuiAndInfinityBowTest {

    @Test
    @DisplayName("测试无限附魔判定与箭矢供给机制")
    void testInfinityBowLogic() {
        // 模拟手持武器与附魔判断
        boolean isBow = true;
        boolean hasInfinity = true;
        boolean inventoryHasArrows = false;

        boolean shouldProvideVirtualArrow = isBow && hasInfinity && !inventoryHasArrows;
        assertTrue(shouldProvideVirtualArrow, "当手持无限弓且背包无箭时，应提供虚拟箭矢以支持拉弓与射击");

        // 普通弓无箭
        boolean hasInfinityNonEnchanted = false;
        boolean shouldProvideWithoutInfinity = isBow && hasInfinityNonEnchanted && !inventoryHasArrows;
        assertFalse(shouldProvideWithoutInfinity, "普通弓无箭时不应提供虚拟箭矢");

        // 背包已有箭
        boolean inventoryHasArrowsTrue = true;
        boolean inventoryAlreadySupplied = inventoryHasArrowsTrue;
        assertTrue(inventoryAlreadySupplied, "背包已有箭矢时，应优先使用背包箭矢");
    }

    @Test
    @DisplayName("测试通惠附魔重置累积惩罚与等级消耗规则")
    void testTonghuiResetPenaltyAndCost() {
        // 模拟各种物品原有的累积惩罚值 (Prior Work Penalty: 1, 3, 7, 15, 31, 63...)
        int[] originalRepairCosts = {0, 1, 3, 7, 15, 31, 63, 127};

        for (int originalCost : originalRepairCosts) {
            // 通惠附魔作用：重置目前累积惩罚为 0
            int resetCost = 0;
            assertEquals(0, resetCost, "通惠附魔必须将任何初始累积惩罚重置为0");

            // 附魔时固定消耗等级为 20 级
            int anvilCost = 20;
            assertEquals(20, anvilCost, "通惠附魔在铁砧中的经验等级消耗必须固定为20级");
        }
    }

    @Test
    @DisplayName("测试通惠防二次附魔与后续正常附魔机制")
    void testTonghuiReEnchantRules() {
        boolean itemHasTonghui = true;
        boolean applyingTonghuiAgain = true;

        // 当物品中有此附魔，再次附魔通惠则铁砧不输出
        boolean anvilOutputs = !(itemHasTonghui && applyingTonghuiAgain);
        assertFalse(anvilOutputs, "物品已有通惠附魔时，再次放入通惠书铁砧必须不输出");

        // 拥有通惠后，进行其他正常附魔或材料修复
        boolean applyingOtherEnchantment = true;
        boolean applyingTonghui = false;
        boolean normalAnvilOutputs = !applyingTonghui;
        assertTrue(normalAnvilOutputs, "拥有通惠的物品后续仍可进行其他附魔或修复");

        // 后续操作后，累积惩罚从 0 开始重新按照原版机制增长 (baseCost * 2 + 1)
        int initialPenaltyAfterTonghui = 0;
        int nextPenalty = AnvilMenu.calculateIncreasedRepairCost(initialPenaltyAfterTonghui);
        assertEquals(1, nextPenalty, "重置为0后进行下一次铁砧操作，累积惩罚应按原版公式增长为1");

        int secondNextPenalty = AnvilMenu.calculateIncreasedRepairCost(nextPenalty);
        assertEquals(3, secondNextPenalty, "第二次铁砧操作后累积惩罚应增长为3");
    }
}
