package me.tuanzi;

import me.tuanzi.entity.CinderSovereignEntity;
import me.tuanzi.util.DoubleJumpHandler;
import me.tuanzi.world.canvas.CanvasPermissionHelper;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BugfixBatchRegressionTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("3D 打印机权限校验对空元数据应安全拒绝")
    void testCanPrintCanvasRejectsNullMeta() {
        assertFalse(CanvasPermissionHelper.canPrintCanvas(null, null, null));
    }

    @Test
    @DisplayName("炽核坠碾第二段火焰魔法伤害延迟常数应为 10 ticks")
    void testCinderSovereignSlamDelayConstant() {
        assertEquals(10, CinderSovereignEntity.SLAM_MAGIC_DELAY_TICKS);
    }

    @Test
    @DisplayName("二段跳服务端状态与冷却常量及空清理应安全工作")
    void testDoubleJumpConstantsAndCleanupSafety() {
        assertEquals(5, DoubleJumpHandler.DOUBLE_JUMP_COOLDOWN_TICKS);
        assertDoesNotThrow(() -> DoubleJumpHandler.onPlayerDisconnect(null));
        assertDoesNotThrow(() -> DoubleJumpHandler.handleServerDoubleJump(null));
        assertDoesNotThrow(DoubleJumpHandler::clearAll);
    }
}
