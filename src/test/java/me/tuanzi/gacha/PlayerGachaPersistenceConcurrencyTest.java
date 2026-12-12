package me.tuanzi.gacha;

import com.google.gson.Gson;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerGachaPersistenceConcurrencyTest {

    @Test
    @DisplayName("抽卡主存档写盘失败时不得清除 dirty 标记，重试成功后应落盘并清除")
    void testFailedWritePreservesDirtyFlag(@TempDir Path tempDir) throws Exception {
        PlayerGachaManager.setPersistenceEnabledForTest(true);
        UUID uuid = UUID.randomUUID();
        PlayerGachaState state = new PlayerGachaState(uuid);
        state.addHistoryEntry(new GachaHistoryEntry("normal", "epic", "TestItem", "2026-12-09"));
        state.setNormalEpicCounter(5);
        assertTrue(state.isDirty());

        // 创建一个普通文件作为 playerDir，触发 Files.createDirectories / write 抛 IOException
        Path blockedFileAsDir = tempDir.resolve("not_a_directory");
        Files.writeString(blockedFileAsDir, "blocker");
        Path backupDir = tempDir.resolve("backups");

        boolean failedResult = PlayerGachaManager.flushStateAndBackupToDirs(state, blockedFileAsDir, backupDir);
        assertFalse(failedResult, "写盘失败时 flushStateAndBackupToDirs 应返回 false");
        assertTrue(state.isDirty(), "主存档写盘失败时必须保留 dirty 标记以便后续重试");

        // 使用正常目录重试后应写入成功并清除 dirty
        Path validDir = tempDir.resolve("players");
        boolean retryResult = PlayerGachaManager.flushStateAndBackupToDirs(state, validDir, backupDir);
        assertTrue(retryResult, "正常目录重试落盘应返回 true");
        assertFalse(state.isDirty(), "主存档写盘成功且期间无新改动时应清除 dirty 标记");

        Path savedFile = validDir.resolve(uuid + ".json");
        assertTrue(Files.isRegularFile(savedFile), "目标玩家抽卡存档 JSON 应存在");
        PlayerGachaState restored = new Gson().fromJson(Files.readString(savedFile), PlayerGachaState.class);
        assertNotNull(restored);
        assertEquals(1, restored.getHistory().size());
        assertEquals(5, restored.getNormalEpicCounter());
    }

    @Test
    @DisplayName("并发修改抽卡历史与异步快照落盘不得抛 CME，且最终数据完整落盘")
    void testConcurrentMutationDuringSaveDoesNotThrowOrLoseDirty(@TempDir Path tempDir) throws Exception {
        PlayerGachaManager.setPersistenceEnabledForTest(true);
        UUID uuid = UUID.randomUUID();
        PlayerGachaState state = new PlayerGachaState(uuid);
        Path playerDir = tempDir.resolve("players");
        Path backupDir = tempDir.resolve("backups");

        int totalEntries = 500;
        AtomicBoolean writingFinished = new AtomicBoolean(false);
        CountDownLatch startLatch = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<?> writerFuture = pool.submit(() -> {
                startLatch.await();
                for (int i = 0; i < totalEntries; i++) {
                    state.addHistoryEntry(new GachaHistoryEntry("sakura", "rare", "Item-" + i, "2026-12-09"));
                    state.setSakuraEpicCounter(i % 10);
                }
                writingFinished.set(true);
                return null;
            });

            Future<?> flusherFuture = pool.submit(() -> {
                startLatch.await();
                while (!writingFinished.get() || state.isDirty()) {
                    assertTrue(PlayerGachaManager.flushStateAndBackupToDirs(state, playerDir, backupDir));
                }
                return null;
            });

            startLatch.countDown();
            writerFuture.get();
            flusherFuture.get();
        }

        // 写线程结束后做一次兜底刷新校验
        assertTrue(PlayerGachaManager.flushStateAndBackupToDirs(state, playerDir, backupDir));
        assertFalse(state.isDirty());

        Path savedFile = playerDir.resolve(uuid + ".json");
        PlayerGachaState restored = new Gson().fromJson(Files.readString(savedFile), PlayerGachaState.class);
        assertNotNull(restored);
        assertEquals(totalEntries, restored.getHistory().size(), "并发保存后最终落盘的历史记录数必须完整保留");
    }

    @Test
    @DisplayName("拍快照之后至清 dirty 之前发生新修改时必须保留 dirty 标记")
    void testRevisionGuardKeepsDirtyWhenMutatedAfterSnapshot() {
        PlayerGachaState state = new PlayerGachaState(UUID.randomUUID());
        state.addHistoryEntry(new GachaHistoryEntry("normal", "common", "First", "2026-12-09"));
        long snapshotRevision = state.getDirtyRevision();

        // 模拟写盘期间主线程新抽了一次卡
        state.addHistoryEntry(new GachaHistoryEntry("normal", "epic", "Second", "2026-12-09"));

        assertFalse(state.clearDirtyIfRevisionMatches(snapshotRevision),
                "写盘期间发生新修改时，旧修订号不得清除 dirty 标记");
        assertTrue(state.isDirty(), "修订号不匹配时 isDirty 必须保持 true");
    }
}
