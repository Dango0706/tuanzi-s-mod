package me.tuanzi;

import me.tuanzi.config.ModConfig;
import me.tuanzi.config.ModConfigWatcher;
import me.tuanzi.config.OverworldBuildHeightControl;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.dimension.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class OverworldBuildHeightConfigTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ModConfig 应支持 overworldMaxBuildHeight 默认值、320~2032 范围钳制与缺失补写")
    void testOverworldMaxBuildHeightConfigAndClamping(@TempDir Path tempDir) throws Exception {
        Path configPath = tempDir.resolve("config.json");

        // 1. 首次创建默认配置应为 2032 (maxY = 2031)
        ModConfig.load(configPath);
        assertEquals(ModConfig.DEFAULT_OVERWORLD_MAX_BUILD_HEIGHT, ModConfig.getOverworldMaxBuildHeight());
        assertEquals(2032, ModConfig.getOverworldMaxBuildHeight());
        assertEquals(2031, ModConfig.getOverworldMaxPlaceableY());
        assertTrue(Files.readString(configPath, StandardCharsets.UTF_8).contains("overworldMaxBuildHeight"));

        // 2. 低于 320 的值应钳制为 320，高于 2032 的值应钳制为 2032
        ModConfig.setOverworldMaxBuildHeight(100, configPath);
        assertEquals(320, ModConfig.getOverworldMaxBuildHeight());
        assertEquals(319, ModConfig.getOverworldMaxPlaceableY());

        ModConfig.setOverworldMaxBuildHeight(Integer.MAX_VALUE, configPath);
        assertEquals(2032, ModConfig.getOverworldMaxBuildHeight());
        assertEquals(2031, ModConfig.getOverworldMaxPlaceableY());

        // 3. 外部写入超范围 JSON 时加载应自动钳制并回写
        Files.writeString(configPath, "{\"enableCasinoRecipes\": true, \"overworldMaxBuildHeight\": 99999}", StandardCharsets.UTF_8);
        ModConfig.load(configPath);
        assertEquals(2032, ModConfig.getOverworldMaxBuildHeight());

        Files.writeString(configPath, "{\"enableCasinoRecipes\": true, \"overworldMaxBuildHeight\": 256}", StandardCharsets.UTF_8);
        ModConfig.load(configPath);
        assertEquals(320, ModConfig.getOverworldMaxBuildHeight());

        // 4. 缺失字段的旧配置应补写默认 2032
        Files.writeString(configPath, "{\"enableCasinoRecipes\": false}", StandardCharsets.UTF_8);
        ModConfig.load(configPath);
        assertEquals(2032, ModConfig.getOverworldMaxBuildHeight());
        assertFalse(ModConfig.isCasinoRecipesEnabled());
        assertTrue(Files.readString(configPath, StandardCharsets.UTF_8).contains("\"overworldMaxBuildHeight\": 2032"));
    }

    @Test
    @DisplayName("OverworldBuildHeightControl 应正确扩展主世界 DimensionType 物理高度且满足原版约束")
    void testExpandOverworldDimensionType() {
        DimensionType vanilla = new DimensionType(
                false,
                true,
                false,
                false,
                1.0,
                -64,
                384,
                384,
                null,
                0.0F,
                null,
                DimensionType.Skybox.OVERWORLD,
                null,
                null,
                null,
                Optional.empty()
        );

        DimensionType expanded = OverworldBuildHeightControl.expandOverworldDimensionType(vanilla);
        assertNotNull(expanded);
        assertEquals(-64, expanded.minY());
        assertEquals(2096, expanded.height());
        assertEquals(2031, expanded.minY() + expanded.height() - 1);
        assertEquals(384, expanded.logicalHeight());
        assertEquals(0, expanded.height() % 16);

        // 再次扩展应幂等返回同一对象
        assertSame(expanded, OverworldBuildHeightControl.expandOverworldDimensionType(expanded));
    }

    @Test
    @DisplayName("OverworldBuildHeightControl 客户端远端同步与断线清理应正确工作")
    void testClientSyncOverrideAndClear() {
        try {
            OverworldBuildHeightControl.clearClientSync();
            assertNull(OverworldBuildHeightControl.getClientSyncedOverworldMaxBuildHeight());

            OverworldBuildHeightControl.applyClientSync(512);
            assertEquals(512, OverworldBuildHeightControl.getClientSyncedOverworldMaxBuildHeight());

            // 远端同步同样遵守 [320, 2032] 范围钳制
            OverworldBuildHeightControl.applyClientSync(50);
            assertEquals(320, OverworldBuildHeightControl.getClientSyncedOverworldMaxBuildHeight());

            OverworldBuildHeightControl.applyClientSync(9999);
            assertEquals(2032, OverworldBuildHeightControl.getClientSyncedOverworldMaxBuildHeight());

            OverworldBuildHeightControl.clearClientSync();
            assertNull(OverworldBuildHeightControl.getClientSyncedOverworldMaxBuildHeight());
        } finally {
            OverworldBuildHeightControl.clearClientSync();
        }
    }

    @Test
    @DisplayName("ModConfigWatcher 应在后台自动检测 config.json 外部修改并触发热加载")
    void testBackgroundFileWatcherAutoHotReload(@TempDir Path tempDir) throws Exception {
        Path configPath = tempDir.resolve("tuanzis_mod").resolve("config.json");
        ModConfig.load(configPath);
        ModConfig.setOverworldMaxBuildHeight(320, configPath);
        assertEquals(320, ModConfig.getOverworldMaxBuildHeight());

        CountDownLatch reloadLatch = new CountDownLatch(1);
        AtomicInteger reloadedHeight = new AtomicInteger(-1);

        try (ModConfigWatcher watcher = new ModConfigWatcher(configPath, path -> {
            ModConfig.load(path);
            reloadedHeight.set(ModConfig.getOverworldMaxBuildHeight());
            if (reloadedHeight.get() == 640) {
                reloadLatch.countDown();
            }
        })) {
            watcher.start();
            // 留出时间让 WatchService 完成注册并跳过初始自写窗口
            Thread.sleep(600L);

            String updatedJson = """
                    {
                      "enableCasinoRecipes": true,
                      "traumaHudConflictMode": "ABOVE_CONFLICT",
                      "overworldMaxBuildHeight": 640
                    }
                    """;
            Files.writeString(configPath, updatedJson, StandardCharsets.UTF_8);

            boolean triggered = reloadLatch.await(5, TimeUnit.SECONDS);
            assertTrue(triggered, "后台文件监听器应在 5 秒内自动检测外部修改并热加载");
            assertEquals(640, reloadedHeight.get());
            assertEquals(640, ModConfig.getOverworldMaxBuildHeight());
        }
    }
}
