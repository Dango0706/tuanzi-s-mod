package me.tuanzi.client.update;

import net.minecraft.SharedConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

class UpdateDownloadProgressTest {

    private static final long ONE_MB = 1024L * 1024L;

    @BeforeAll
    static void initMinecraftVersion() {
        SharedConstants.tryDetectVersion();
    }

    @Test
    @DisplayName("UT-01: 校验进度比例计算与边界钳位")
    void testCalculateProgress() {
        Assertions.assertEquals(0.0, UpdateChecker.calculateProgress(0L, 1000L), 1e-9);
        Assertions.assertEquals(0.5, UpdateChecker.calculateProgress(500L, 1000L), 1e-9);
        Assertions.assertEquals(1.0, UpdateChecker.calculateProgress(1000L, 1000L), 1e-9);
        Assertions.assertEquals(1.0, UpdateChecker.calculateProgress(1500L, 1000L), 1e-9);
        Assertions.assertEquals(0.0, UpdateChecker.calculateProgress(-50L, 1000L), 1e-9);
        Assertions.assertEquals(-1.0, UpdateChecker.calculateProgress(500L, 0L), 1e-9);
        Assertions.assertEquals(-1.0, UpdateChecker.calculateProgress(500L, -1L), 1e-9);
    }

    @Test
    @DisplayName("UT-02: 校验百分比数字格式化为 xx.xx%")
    void testFormatProgressPercent() {
        Assertions.assertEquals("0.00%", UpdateChecker.formatProgressPercent(0L, ONE_MB));
        Assertions.assertEquals("33.33%", UpdateChecker.formatProgressPercent(1L, 3L));
        Assertions.assertEquals("45.68%", UpdateChecker.formatProgressPercent(4568L, 10000L));
        Assertions.assertEquals("100.00%", UpdateChecker.formatProgressPercent(ONE_MB, ONE_MB));
        Assertions.assertEquals("100.00%", UpdateChecker.formatProgressPercent(ONE_MB * 2, ONE_MB));
        Assertions.assertEquals("--.--%", UpdateChecker.formatProgressPercent(512L, -1L));
        Assertions.assertEquals("--.--%", UpdateChecker.formatProgressPercent(0L, 0L));
    }

    @Test
    @DisplayName("UT-03: 校验下载大小格式化为 xx.xx / xx.xx MB")
    void testFormatProgressSizeMB() {
        Assertions.assertEquals("0.00 / 10.00 MB", UpdateChecker.formatProgressSizeMB(0L, 10L * ONE_MB));
        Assertions.assertEquals("5.25 / 10.50 MB", UpdateChecker.formatProgressSizeMB(
                Math.round(5.25 * ONE_MB),
                Math.round(10.50 * ONE_MB)
        ));
        Assertions.assertEquals("12.34 / 25.60 MB", UpdateChecker.formatProgressSizeMB(
                Math.round(12.34 * ONE_MB),
                Math.round(25.60 * ONE_MB)
        ));
        Assertions.assertEquals("2.50 / --.-- MB", UpdateChecker.formatProgressSizeMB(
                Math.round(2.50 * ONE_MB),
                -1L
        ));
    }

    @Test
    @DisplayName("UT-04: 校验流式下载写入的实时字节统计与文件完整性")
    void testCopyStreamWithProgressKnownSize(@TempDir Path tempDir) throws IOException {
        byte[] payload = new byte[40000];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i % 251);
        }
        Path dest = tempDir.resolve("tuanzis_mod-test.jar");
        try (InputStream is = new ByteArrayInputStream(payload)) {
            UpdateChecker.copyStreamWithProgress(is, dest, payload.length);
        }

        Assertions.assertArrayEquals(payload, Files.readAllBytes(dest));
        Assertions.assertEquals(payload.length, UpdateChecker.getDownloadedBytes());
        Assertions.assertEquals(payload.length, UpdateChecker.getTotalBytes());
        Assertions.assertEquals(1.0, UpdateChecker.getDownloadProgress(), 1e-9);
        Assertions.assertEquals("100.00%", UpdateChecker.formatProgressPercent(
                UpdateChecker.getDownloadedBytes(),
                UpdateChecker.getTotalBytes()
        ));
    }

    @Test
    @DisplayName("UT-05: 校验未知总大小流式下载完成后自动回填总字节数")
    void testCopyStreamWithProgressUnknownSize(@TempDir Path tempDir) throws IOException {
        byte[] payload = new byte[24576];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i & 0xFF);
        }
        Path dest = tempDir.resolve("tuanzis_mod-unknown-size.jar");
        try (InputStream is = new ByteArrayInputStream(payload)) {
            UpdateChecker.copyStreamWithProgress(is, dest, -1L);
        }

        Assertions.assertArrayEquals(payload, Files.readAllBytes(dest));
        Assertions.assertEquals(payload.length, UpdateChecker.getDownloadedBytes());
        Assertions.assertEquals(payload.length, UpdateChecker.getTotalBytes());
        Assertions.assertEquals("100.00%", UpdateChecker.formatProgressPercent(
                UpdateChecker.getDownloadedBytes(),
                UpdateChecker.getTotalBytes()
        ));
    }

    @Test
    @DisplayName("UT-06: 校验 gradle.properties 中的版本号已更新为 1.0.8")
    void testGradlePropertiesVersionUpdated() throws IOException {
        Path gradleProps = Path.of("gradle.properties");
        Assertions.assertTrue(Files.exists(gradleProps), "gradle.properties 应存在");
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(gradleProps)) {
            props.load(in);
        }
        Assertions.assertEquals("1.0.8", props.getProperty("mod_version"));
    }

    @Test
    @DisplayName("UT-07: 未触发自动更新时不应生成独立日志文件")
    void testNoLogFileCreatedBeforeAutoUpdate(@TempDir Path tempDir) {
        UpdateChecker.resetLogExportStateForTest();
        try {
            Path logFile = tempDir.resolve("logs").resolve("tuanzis_mod_auto_update.log");
            UpdateChecker.logUpdateInfo("[自动更新检测] 仅检测更新，不触发自动更新");
            Assertions.assertFalse(Files.exists(logFile), "未点击自动更新时不应创建日志文件");
        } finally {
            UpdateChecker.resetLogExportStateForTest();
        }
    }

    @Test
    @DisplayName("UT-08: 触发自动更新后导出环境头、前期检测缓冲与实时下载日志")
    void testAutoUpdateLogExportFlushesBufferAndAppendsLive(@TempDir Path tempDir) throws IOException {
        UpdateChecker.resetLogExportStateForTest();
        try {
            Path logFile = tempDir.resolve("logs").resolve("tuanzis_mod_auto_update.log");
            UpdateChecker.logUpdateInfo("[自动更新检测] 发现新版本候选 v1.0.8-beta6");

            UpdateChecker.beginAutoUpdateLogExport(logFile);
            UpdateChecker.logUpdateDebug("[自动更新下载] 下载进度: 50.00% (10.00 / 20.00 MB)");
            UpdateChecker.logUpdateInfo("[自动更新下载] 模组包自动升级准备就绪！");

            Assertions.assertTrue(Files.exists(logFile), "触发自动更新后应创建日志文件");
            String content = Files.readString(logFile);
            Assertions.assertTrue(content.contains("自动更新日志导出开始"), "应包含会话分隔头");
            Assertions.assertTrue(content.contains("[自动更新检测] 发现新版本候选 v1.0.8-beta6"), "应刷出前期检测日志");
            Assertions.assertTrue(content.contains("[DEBUG] [自动更新下载] 下载进度: 50.00% (10.00 / 20.00 MB)"), "应实时记录下载进度日志");
            Assertions.assertTrue(content.contains("[INFO] [自动更新下载] 模组包自动升级准备就绪！"), "应实时记录完成日志");
        } finally {
            UpdateChecker.resetLogExportStateForTest();
        }
    }

    @Test
    @DisplayName("UT-09: 自动更新异常日志应包含完整异常堆栈以便故障排查")
    void testAutoUpdateLogExportIncludesExceptionStackTrace(@TempDir Path tempDir) throws IOException {
        UpdateChecker.resetLogExportStateForTest();
        try {
            Path logFile = tempDir.resolve("logs").resolve("tuanzis_mod_auto_update.log");
            UpdateChecker.beginAutoUpdateLogExport(logFile);
            IOException simulated = new IOException("模拟网络连接中断");
            UpdateChecker.logUpdateError("[自动更新下载] 下载失败", simulated);

            String content = Files.readString(logFile);
            Assertions.assertTrue(content.contains("[ERROR] [自动更新下载] 下载失败"));
            Assertions.assertTrue(content.contains("java.io.IOException: 模拟网络连接中断"));
            Assertions.assertTrue(content.contains("testAutoUpdateLogExportIncludesExceptionStackTrace"));
        } finally {
            UpdateChecker.resetLogExportStateForTest();
        }
    }

    @Test
    @DisplayName("UT-10: 多次重试自动更新时追加新会话头且不重复刷出旧缓冲")
    void testAutoUpdateLogExportRetryDoesNotDuplicateOldBuffer(@TempDir Path tempDir) throws IOException {
        UpdateChecker.resetLogExportStateForTest();
        try {
            Path logFile = tempDir.resolve("logs").resolve("tuanzis_mod_auto_update.log");
            String marker = "[自动更新检测] 唯一检测标记-XYZ";
            UpdateChecker.logUpdateInfo(marker);

            UpdateChecker.beginAutoUpdateLogExport(logFile);
            UpdateChecker.beginAutoUpdateLogExport(logFile);

            String content = Files.readString(logFile);
            int firstIdx = content.indexOf(marker);
            int lastIdx = content.lastIndexOf(marker);
            Assertions.assertTrue(firstIdx >= 0, "应至少写入一次检测日志");
            Assertions.assertEquals(firstIdx, lastIdx, "重试时不应重复写入已刷出的检测日志");

            int headerFirst = content.indexOf("自动更新日志导出开始");
            int headerLast = content.lastIndexOf("自动更新日志导出开始");
            Assertions.assertNotEquals(headerFirst, headerLast, "两次触发应写入两个会话分隔头");
        } finally {
            UpdateChecker.resetLogExportStateForTest();
        }
    }
}
