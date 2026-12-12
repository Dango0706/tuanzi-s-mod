package me.tuanzi;

import me.tuanzi.util.LeaderZombieHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeaderZombieXpTest {

    @Test
    @DisplayName("验证领队僵尸经验计算公式：maxHealth / (2.5~4.5)，幼年翻倍")
    void testLeaderZombieXpCalculation() {
        // 成年领队僵尸 40 HP：40 / 2.5 = 16, 40 / 4.5 ≈ 8.89 -> 9
        assertEquals(16, LeaderZombieHelper.calculateExperience(40.0D, false, 0.0D));
        assertEquals(11, LeaderZombieHelper.calculateExperience(40.0D, false, 0.5D)); // 40 / 3.5 ≈ 11.43 -> 11
        assertEquals(9, LeaderZombieHelper.calculateExperience(40.0D, false, 1.0D));

        // 幼年领队僵尸 40 HP：翻倍 => 32, 23, 18
        assertEquals(32, LeaderZombieHelper.calculateExperience(40.0D, true, 0.0D));
        assertEquals(23, LeaderZombieHelper.calculateExperience(40.0D, true, 0.5D)); // 40 / 3.5 * 2 ≈ 22.86 -> 23
        assertEquals(18, LeaderZombieHelper.calculateExperience(40.0D, true, 1.0D));

        // 成年与幼年领队僵尸 100 HP：40 ~ 22 / 80 ~ 44
        assertEquals(40, LeaderZombieHelper.calculateExperience(100.0D, false, 0.0D));
        assertEquals(22, LeaderZombieHelper.calculateExperience(100.0D, false, 1.0D));
        assertEquals(80, LeaderZombieHelper.calculateExperience(100.0D, true, 0.0D));
        assertEquals(44, LeaderZombieHelper.calculateExperience(100.0D, true, 1.0D));

        // 极小生命值至少保底 1 点经验
        assertEquals(1, LeaderZombieHelper.calculateExperience(0.5D, false, 1.0D));
    }
}
