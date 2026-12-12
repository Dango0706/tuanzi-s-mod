package me.tuanzi;

import me.tuanzi.util.ExperiencedEnchantmentHelper;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExperiencedEnchantmentTest {

    @Test
    @DisplayName("测试经验老辣提升率计算: 5% * level + max(0, level - 3) * 5%")
    void testBonusRate() {
        assertEquals(0.0f, ExperiencedEnchantmentHelper.getBonusRate(0), 1e-6);
        assertEquals(0.0f, ExperiencedEnchantmentHelper.getBonusRate(-1), 1e-6);

        // Level 1: 5% * 1 + max(0, -2) * 5% = 5%
        assertEquals(0.05f, ExperiencedEnchantmentHelper.getBonusRate(1), 1e-6);

        // Level 2: 5% * 2 + max(0, -1) * 5% = 10%
        assertEquals(0.10f, ExperiencedEnchantmentHelper.getBonusRate(2), 1e-6);

        // Level 3: 5% * 3 + max(0, 0) * 5% = 15%
        assertEquals(0.15f, ExperiencedEnchantmentHelper.getBonusRate(3), 1e-6);

        // Level 4: 5% * 4 + max(0, 1) * 5% = 20% + 5% = 25%
        assertEquals(0.25f, ExperiencedEnchantmentHelper.getBonusRate(4), 1e-6);
    }

    @Test
    @DisplayName("测试题目示例及理论经验值: 5 * (1 + 5% * level + max(0, level - 3) * 5%)")
    void testTheoreticalExperience() {
        // 5 点经验球
        assertEquals(5.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(5, 0), 1e-6);
        assertEquals(5.25, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(5, 1), 1e-6);
        assertEquals(5.50, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(5, 2), 1e-6);
        assertEquals(5.75, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(5, 3), 1e-6);
        assertEquals(6.25, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(5, 4), 1e-6);

        // 20 点经验球 (可整除)
        assertEquals(21.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(20, 1), 1e-6);
        assertEquals(22.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(20, 2), 1e-6);
        assertEquals(23.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(20, 3), 1e-6);
        assertEquals(25.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(20, 4), 1e-6);

        // 100 点经验球
        assertEquals(105.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(100, 1), 1e-6);
        assertEquals(110.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(100, 2), 1e-6);
        assertEquals(115.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(100, 3), 1e-6);
        assertEquals(125.0, ExperiencedEnchantmentHelper.calculateTheoreticalExperience(100, 4), 1e-6);
    }

    @Test
    @DisplayName("测试概率进位边界与数学期望守恒")
    void testStochasticRoundingExpectation() {
        // 固定随机数边界验证: 5点经验, 等级4, extra = 1.25, 整数部分 1, 小数部分 0.25
        RandomSource lowRandom = RandomSource.create(42);
        // 整除时必然等于理论值
        assertEquals(25, ExperiencedEnchantmentHelper.calculateBoostedExperience(20, 4, lowRandom));

        // 蒙特卡洛期望测试: 模拟 50,000 次汲取 5 点经验球 (等级 4, 理论期望 6.25)
        RandomSource simRandom = RandomSource.create(12345);
        long totalBoosted = 0;
        int trials = 50000;
        for (int i = 0; i < trials; i++) {
            int result = ExperiencedEnchantmentHelper.calculateBoostedExperience(5, 4, simRandom);
            // 结果只会在 6 或 7
            assertTrue(result == 6 || result == 7, "等级4下5点经验的结算结果应在6至7之间");
            totalBoosted += result;
        }
        double sampleMean = (double) totalBoosted / trials;
        // 期望值应在 6.25 附近 (允许极小的统计误差 ±0.01)
        assertEquals(6.25, sampleMean, 0.01);

        // 蒙特卡洛期望测试: 模拟 50,000 次汲取 1 点经验球 (等级 4, extra = 0.25, 理论期望 1.25)
        long totalSingle = 0;
        for (int i = 0; i < trials; i++) {
            int result = ExperiencedEnchantmentHelper.calculateBoostedExperience(1, 4, simRandom);
            assertTrue(result == 1 || result == 2, "等级4下1点经验的结算结果应在1至2之间");
            totalSingle += result;
        }
        double singleMean = (double) totalSingle / trials;
        assertEquals(1.25, singleMean, 0.01);
    }
}
