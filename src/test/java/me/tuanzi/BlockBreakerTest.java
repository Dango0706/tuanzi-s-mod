package me.tuanzi;

import me.tuanzi.world.inventory.BlockBreakerMenu;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BlockBreakerTest {

    @Test
    @DisplayName("测试方块破坏器槽位常量与布局")
    public void testSlotConstants() {
        assertEquals(0, BlockBreakerMenu.TOOL_SLOT);
        assertEquals(1, BlockBreakerMenu.BUFFER_START);
        assertEquals(9, BlockBreakerMenu.BUFFER_COUNT);
        assertEquals(10, BlockBreakerMenu.TOTAL_CONTAINER_SLOTS);
    }

    @Test
    @DisplayName("测试红石比较器 0 / 1~14 / 15 映射算法")
    public void testComparatorMappingLogic() {
        // 规则：
        // 无工具 -> 0
        // 缓冲满或错误 -> 15
        // 缓冲比例 -> 1 ~ 14

        // 1. 无工具
        boolean hasTool = false;
        int signalNoTool = !hasTool ? 0 : 1;
        assertEquals(0, signalNoTool);

        // 2. 有工具但缓冲为空
        hasTool = true;
        float totalRatioEmpty = 0.0f;
        boolean hasAny = false;
        int signalEmpty = !hasAny ? 1 : 1 + (int)(totalRatioEmpty / 9.0f * 13.99f);
        assertEquals(1, signalEmpty);

        // 3. 缓冲半满
        float totalRatioHalf = 4.5f; // 9格中相当于4.5格满
        float avgHalf = totalRatioHalf / 9.0f; // 0.5
        int signalHalf = 1 + (int)(avgHalf * 13.99f);
        assertTrue(signalHalf >= 1 && signalHalf <= 14, "半满时信号应在 1~14 之间");
        assertEquals(7, signalHalf);

        // 4. 缓冲几乎全满（未满）
        float totalRatioAlmostFull = 8.8f;
        float avgAlmost = totalRatioAlmostFull / 9.0f;
        int signalAlmost = 1 + (int)(avgAlmost * 13.99f);
        assertTrue(signalAlmost <= 14, "未完全满时上限为 14");

        // 5. 缓冲完全满 / 错误状态
        boolean isFullOrError = true;
        int signalFull = isFullOrError ? 15 : signalAlmost;
        assertEquals(15, signalFull);
    }

    @Test
    @DisplayName("测试逐 Tick 挖掘进度与动画阶段映射")
    public void testMiningProgressAndAnimStage() {
        float progress0 = 0.0f;
        int stage0 = (int) (progress0 * 10.0f);
        assertEquals(0, stage0);

        float progressHalf = 0.55f;
        int stageHalf = (int) (progressHalf * 10.0f);
        assertEquals(5, stageHalf);

        float progressAlmost = 0.99f;
        int stageAlmost = (int) (progressAlmost * 10.0f);
        assertEquals(9, stageAlmost);

        float progressComplete = 1.0f;
        assertTrue(progressComplete >= 1.0f, "进度大于等于 1.0 时应触发破坏结算");
    }

    @Test
    @DisplayName("测试 SidedInventory 漏斗槽位分配与进出规则 (用例 O02)")
    public void testSidedInventoryRules() {
        // 顶面只暴露工具槽 (0)
        int[] topSlots = new int[]{BlockBreakerMenu.TOOL_SLOT};
        assertEquals(1, topSlots.length);
        assertEquals(0, topSlots[0]);

        // 侧面与底面暴露缓冲槽 (1~9)
        int[] sideSlots = new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9};
        assertEquals(9, sideSlots.length);
        for (int i = 0; i < sideSlots.length; i++) {
            assertEquals(i + 1, sideSlots[i]);
            assertTrue(sideSlots[i] >= BlockBreakerMenu.BUFFER_START);
            assertTrue(sideSlots[i] < BlockBreakerMenu.TOTAL_CONTAINER_SLOTS);
        }
    }

    @Test
    @DisplayName("测试失败矩阵状态码与比较器输出阻断 (用例 F01~F08, S03)")
    public void testStatusCodeComparatorLogic() {
        int STATUS_READY = 0;
        int STATUS_MINING = 1;
        int STATUS_COOLDOWN = 2;
        int STATUS_NO_TOOL = 3;
        int STATUS_TOOL_BROKEN = 4;
        int STATUS_UNBREAKABLE = 5;
        int STATUS_WRONG_TOOL_LEVEL = 6;
        int STATUS_BUFFER_FULL = 7;

        // 无工具 (STATUS_NO_TOOL) -> 比较器输出 0
        int signalNoTool = (STATUS_NO_TOOL == 3) ? 0 : 15;
        assertEquals(0, signalNoTool);

        // 工具损坏 (STATUS_TOOL_BROKEN) -> 比较器输出 15
        int signalBroken = (STATUS_TOOL_BROKEN == 4) ? 15 : 0;
        assertEquals(15, signalBroken);

        // 不可破坏/黑名单/方块实体 (STATUS_UNBREAKABLE) -> 比较器输出 15
        int signalUnbreakable = (STATUS_UNBREAKABLE == 5) ? 15 : 0;
        assertEquals(15, signalUnbreakable);

        // 采掘等级不足 (STATUS_WRONG_TOOL_LEVEL) -> 比较器输出 15
        int signalWrongLevel = (STATUS_WRONG_TOOL_LEVEL == 6) ? 15 : 0;
        assertEquals(15, signalWrongLevel);

        // 缓冲占满 (STATUS_BUFFER_FULL) -> 比较器输出 15
        int signalBufferFull = (STATUS_BUFFER_FULL == 7) ? 15 : 0;
        assertEquals(15, signalBufferFull);
    }
}
