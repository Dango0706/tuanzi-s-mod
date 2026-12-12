package me.tuanzi;

import me.tuanzi.util.WitherKillManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WitherKillsCommandTest {

    @Test
    @DisplayName("测试凋灵击杀数剩余距离下一本附魔书的计算公式")
    void testRemainingKillsCalculation() {
        // 0 杀：剩余 1000
        int kills0 = 0;
        int mod0 = kills0 % 1000;
        int remaining0 = (mod0 == 0 && kills0 > 0) ? 1000 : (1000 - mod0);
        assertEquals(1000, remaining0);

        // 5 杀：剩余 995
        int kills5 = 5;
        int mod5 = kills5 % 1000;
        int remaining5 = (mod5 == 0 && kills5 > 0) ? 1000 : (1000 - mod5);
        assertEquals(995, remaining5);

        // 999 杀：剩余 1
        int kills999 = 999;
        int mod999 = kills999 % 1000;
        int remaining999 = (mod999 == 0 && kills999 > 0) ? 1000 : (1000 - mod999);
        assertEquals(1, remaining999);

        // 1000 杀（正好达成阶段）：剩余 1000
        int kills1000 = 1000;
        int mod1000 = kills1000 % 1000;
        int remaining1000 = (mod1000 == 0 && kills1000 > 0) ? 1000 : (1000 - mod1000);
        assertEquals(1000, remaining1000);
    }
}
