package me.tuanzi;

import me.tuanzi.config.CasinoRecipeControl;
import me.tuanzi.config.ModConfig;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ModConfigCasinoTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ModConfig 应自动创建默认配置并支持读写与异常回退")
    void testModConfigLoadSaveAndFallback(@TempDir Path tempDir) throws IOException {
        Path configPath = tempDir.resolve("tuanzis_mod").resolve("config.json");

        ModConfig.load(configPath);
        assertTrue(Files.exists(configPath), "首次加载应自动创建配置文件");
        assertTrue(ModConfig.isCasinoRecipesEnabled(), "enableCasinoRecipes 默认应为 true");

        ModConfig.setCasinoRecipesEnabled(false, configPath);
        assertFalse(ModConfig.isCasinoRecipesEnabled());

        // 重新从磁盘加载应持久化为 false
        ModConfig.setCasinoRecipesEnabled(true, tempDir.resolve("other.json"));
        ModConfig.load(configPath);
        assertFalse(ModConfig.isCasinoRecipesEnabled(), "磁盘中的 false 应被正确加载");

        // 缺少字段的 JSON 应默认回退为 true 并补写字段
        Path partialPath = tempDir.resolve("partial.json");
        Files.writeString(partialPath, "{}", StandardCharsets.UTF_8);
        ModConfig.load(partialPath);
        assertTrue(ModConfig.isCasinoRecipesEnabled(), "缺失字段应默认开启");
        assertTrue(Files.readString(partialPath, StandardCharsets.UTF_8).contains("enableCasinoRecipes"));

        // 损坏的 JSON 应安全回退为默认 true，不抛出异常
        Path brokenPath = tempDir.resolve("broken.json");
        Files.writeString(brokenPath, "{ invalid json", StandardCharsets.UTF_8);
        ModConfig.load(brokenPath);
        assertTrue(ModConfig.isCasinoRecipesEnabled(), "损坏 JSON 应回退为默认开启");
    }

    @Test
    @DisplayName("CasinoRecipeControl 应精确区分赌场核心玩法配方与不受影响的装饰/通用配方")
    void testCoreCasinoRecipeClassification(@TempDir Path tempDir) throws IOException {
        Path configPath = tempDir.resolve("config.json");

        List<String> expectedCorePaths = List.of(
                "roulette_table",
                "roulette_mechanism",
                "blackjack_table",
                "poker_table",
                "duck_derby",
                "duck_derby_mechanism",
                "derby_duck_red",
                "derby_duck_yellow",
                "derby_duck_black",
                "derby_duck_white",
                "slot_machine",
                "slot_machine_mechanism",
                "slot_machine_reel",
                "fortune_wheel",
                "plinko",
                "dealer_station",
                "casino_guide"
        );

        // 验证开启状态：所有配方均不被拦截
        ModConfig.setCasinoRecipesEnabled(true, configPath);
        for (String path : expectedCorePaths) {
            Identifier id = Identifier.fromNamespaceAndPath("roulettecasino", path);
            assertTrue(CasinoRecipeControl.isCoreCasinoRecipe(id), "应识别为核心赌场配方: " + id);
            assertFalse(CasinoRecipeControl.isRecipeBlocked(id), "开启状态下不应拦截配方: " + id);
        }

        // 验证关闭状态：核心配方全部被拦截（含 23 个 duck_derby_mechanism_order_* 变体）
        ModConfig.setCasinoRecipesEnabled(false, configPath);
        for (String path : expectedCorePaths) {
            Identifier id = Identifier.fromNamespaceAndPath("roulettecasino", path);
            assertTrue(CasinoRecipeControl.isRecipeBlocked(id), "关闭状态下应拦截核心赌场配方: " + id);
        }
        for (int i = 1; i <= 23; i++) {
            String suffix = String.format("%02d", i);
            Identifier id = Identifier.fromNamespaceAndPath("roulettecasino", "duck_derby_mechanism_order_" + suffix);
            assertTrue(CasinoRecipeControl.isCoreCasinoRecipe(id));
            assertTrue(CasinoRecipeControl.isRecipeBlocked(id), "关闭状态下应拦截鸭子赛跑机械变体配方: " + id);
        }

        // 校验资源目录中所有 roulettecasino 配方文件的覆盖情况
        Path recipeDir = Path.of("src/main/resources/data/roulettecasino/recipe");
        assertTrue(Files.isDirectory(recipeDir));
        List<String> unaffectedRouletteCasino = List.of(
                "casino_chair",
                "casino_stool",
                "casino_tv",
                "casino_tv_large",
                "casino_tv_3x3"
        );
        try (Stream<Path> files = Files.list(recipeDir)) {
            List<Path> jsonFiles = files.filter(p -> p.toString().endsWith(".json")).toList();
            assertFalse(jsonFiles.isEmpty());
            for (Path jsonFile : jsonFiles) {
                String name = jsonFile.getFileName().toString().replace(".json", "");
                Identifier id = Identifier.fromNamespaceAndPath("roulettecasino", name);
                if (unaffectedRouletteCasino.contains(name)) {
                    assertFalse(CasinoRecipeControl.isCoreCasinoRecipe(id), "座椅与电视不应受影响: " + id);
                    assertFalse(CasinoRecipeControl.isRecipeBlocked(id), "座椅与电视不应被拦截: " + id);
                } else {
                    assertTrue(CasinoRecipeControl.isCoreCasinoRecipe(id), "未归类为核心配方的文件: " + id);
                    assertTrue(CasinoRecipeControl.isRecipeBlocked(id), "关闭时应被拦截: " + id);
                }
            }
        }

        // 验证装饰方块、音箱与本模组筹码均不受影响
        List<Identifier> unaffectedOthers = List.of(
                Identifier.fromNamespaceAndPath("casinosound", "casino_speaker"),
                Identifier.fromNamespaceAndPath("casinodeco", "casino_sofa"),
                Identifier.fromNamespaceAndPath("casinodeco", "walnut_bar"),
                Identifier.fromNamespaceAndPath("casinodeco", "emerald_velvet"),
                Identifier.fromNamespaceAndPath("casinodeco", "casino_chandelier"),
                Identifier.fromNamespaceAndPath("casinodeco", "chip_case"),
                Identifier.fromNamespaceAndPath("tuanzis_mod", "chip_50_from_coin"),
                Identifier.fromNamespaceAndPath("tuanzis_mod", "coin_50_yuan_from_chip"),
                Identifier.fromNamespaceAndPath("tuanzis_mod", "echo_breaker")
        );
        for (Identifier id : unaffectedOthers) {
            assertFalse(CasinoRecipeControl.isCoreCasinoRecipe(id), "装饰或通用配方不应归类为赌场核心: " + id);
            assertFalse(CasinoRecipeControl.isRecipeBlocked(id), "装饰或通用配方不应被拦截: " + id);
        }

        // 恢复默认开启状态
        ModConfig.setCasinoRecipesEnabled(true, configPath);
    }

    @Test
    @DisplayName("验证 ModMenuIntegration 类存在且实现 ModMenuApi")
    void testModMenuIntegrationRegistered() throws Exception {
        Class<?> clazz = Class.forName("me.tuanzi.integration.ModMenuIntegration");
        assertTrue(com.terraformersmc.modmenu.api.ModMenuApi.class.isAssignableFrom(clazz));
    }
}
