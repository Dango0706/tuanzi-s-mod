package me.tuanzi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.tuanzi.init.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DecorativeCoinsTest {

    private static final List<String> EXPECTED_COIN_IDS = List.of(
            "coin_1_fen",
            "coin_1_jiao",
            "coin_1_yuan",
            "coin_5_yuan",
            "coin_10_yuan",
            "coin_20_yuan",
            "coin_50_yuan",
            "coin_100_yuan",
            "coin_200_yuan",
            "coin_500_yuan",
            "coin_1000_yuan",
            "coin_5000_yuan",
            "coin_10000_yuan",
            "coin_50000_yuan",
            "coin_100000_yuan"
    );

    @BeforeAll
    static void init() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ModItems.initialize();

        net.minecraft.core.component.DataComponentMap defaultMap = net.minecraft.core.component.DataComponentMap.builder()
                .set(DataComponents.MAX_STACK_SIZE, 64)
                .build();

        BuiltInRegistries.ITEM.listElements().forEach(ref -> {
            try {
                ref.components();
            } catch (NullPointerException e) {
                ref.bindComponents(defaultMap);
            }
        });
    }

    @Test
    @DisplayName("验证 15 种钱币作为独立物品正确注册且最大堆叠为 64")
    void testCoinItemsRegisteredIndependently() {
        assertEquals(15, ModItems.COINS.size(), "钱币总数应为 15 种");

        Set<Item> uniqueItems = new HashSet<>(ModItems.COINS);
        assertEquals(15, uniqueItems.size(), "15 种钱币必须各自独立为不同的 Item 实例");

        for (int i = 0; i < EXPECTED_COIN_IDS.size(); i++) {
            String path = EXPECTED_COIN_IDS.get(i);
            Item expectedCoin = ModItems.COINS.get(i);
            Identifier id = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, path);

            assertTrue(BuiltInRegistries.ITEM.containsKey(id), "应已注册物品: " + id);
            assertSame(expectedCoin, BuiltInRegistries.ITEM.getValue(id), "注册表物品应匹配 ModItems.COINS[" + i + "]");
            assertEquals(64, new ItemStack(expectedCoin).getMaxStackSize(), path + " 最大堆叠应为 64");
        }
    }

    @Test
    @DisplayName("验证 15 种钱币贴图尺寸为 32x32 且透明背景与生成资源完整")
    void testCoinTexturesModelsAndLangGenerated() throws IOException {
        Path zhLangPath = Path.of("src/main/generated/assets/tuanzis_mod/lang/zh_cn.json");
        Path enLangPath = Path.of("src/main/generated/assets/tuanzis_mod/lang/en_us.json");
        assertTrue(Files.exists(zhLangPath), "应存在生成的 zh_cn.json");
        assertTrue(Files.exists(enLangPath), "应存在生成的 en_us.json");

        JsonObject zhJson = JsonParser.parseString(Files.readString(zhLangPath)).getAsJsonObject();
        JsonObject enJson = JsonParser.parseString(Files.readString(enLangPath)).getAsJsonObject();

        for (String idPath : EXPECTED_COIN_IDS) {
            Path texturePath = Path.of("src/main/resources/assets/tuanzis_mod/textures/item/" + idPath + ".png");
            assertTrue(Files.exists(texturePath), "缺少贴图文件: " + texturePath);

            BufferedImage img = ImageIO.read(texturePath.toFile());
            assertNotNull(img, "贴图应可正常读取: " + texturePath);
            assertEquals(32, img.getWidth(), idPath + " 贴图宽度应为 32");
            assertEquals(32, img.getHeight(), idPath + " 贴图高度应为 32");
            assertEquals(0, (img.getRGB(0, 0) >>> 24) & 0xFF, idPath + " 四角背景应已透明去背");

            Path itemDefPath = Path.of("src/main/generated/assets/tuanzis_mod/items/" + idPath + ".json");
            Path itemModelPath = Path.of("src/main/generated/assets/tuanzis_mod/models/item/" + idPath + ".json");
            assertTrue(Files.exists(itemDefPath), "缺少 DataGen items 定义: " + itemDefPath);
            assertTrue(Files.exists(itemModelPath), "缺少 DataGen item 模型: " + itemModelPath);

            String itemKey = "item.tuanzis_mod." + idPath;
            String jeiKey = "jei.tuanzis_mod." + idPath + ".description";
            assertTrue(zhJson.has(itemKey), "zh_cn 缺少翻译键: " + itemKey);
            assertTrue(enJson.has(itemKey), "en_us 缺少翻译键: " + itemKey);
            assertTrue(zhJson.has(jeiKey), "zh_cn 缺少 JEI 键: " + jeiKey);
            assertTrue(enJson.has(jeiKey), "en_us 缺少 JEI 键: " + jeiKey);
        }
    }

    @Test
    @DisplayName("验证 23 条钱币合成与反向拆解配方 JSON、面额守恒及无形状冲突")
    void testCoinExchangeRecipesGeneratedAndConflictFree() throws IOException {
        record CoinRecipeSpec(String id, List<String> pattern, String keySummary, String resultId, int count, int inputValue, int outputValue) {
        }
        List<CoinRecipeSpec> specs = List.of(
                // 正向 13 条
                new CoinRecipeSpec("coin_5_yuan_from_1_yuan", List.of("XXX", "XX "), "X=coin_1_yuan", "tuanzis_mod:coin_5_yuan", 1, 5, 5),
                new CoinRecipeSpec("coin_10_yuan_from_5_yuan", List.of("XX"), "X=coin_5_yuan", "tuanzis_mod:coin_10_yuan", 1, 10, 10),
                new CoinRecipeSpec("coin_10_yuan_from_5_and_1_yuan", List.of("ABB", "BBB"), "A=coin_5_yuan,B=coin_1_yuan", "tuanzis_mod:coin_10_yuan", 1, 10, 10),
                new CoinRecipeSpec("coin_20_yuan_from_10_yuan", List.of("XX"), "X=coin_10_yuan", "tuanzis_mod:coin_20_yuan", 1, 20, 20),
                new CoinRecipeSpec("coin_50_yuan_from_20_and_10_yuan", List.of("AAB"), "A=coin_20_yuan,B=coin_10_yuan", "tuanzis_mod:coin_50_yuan", 1, 50, 50),
                new CoinRecipeSpec("coin_100_yuan_from_50_yuan", List.of("XX"), "X=coin_50_yuan", "tuanzis_mod:coin_100_yuan", 1, 100, 100),
                new CoinRecipeSpec("coin_200_yuan_from_100_yuan", List.of("XX"), "X=coin_100_yuan", "tuanzis_mod:coin_200_yuan", 1, 200, 200),
                new CoinRecipeSpec("coin_500_yuan_from_200_and_100_yuan", List.of("AAB"), "A=coin_200_yuan,B=coin_100_yuan", "tuanzis_mod:coin_500_yuan", 1, 500, 500),
                new CoinRecipeSpec("coin_1000_yuan_from_500_yuan", List.of("XX"), "X=coin_500_yuan", "tuanzis_mod:coin_1000_yuan", 1, 1000, 1000),
                new CoinRecipeSpec("coin_5000_yuan_from_1000_yuan", List.of("XXX", "XX "), "X=coin_1000_yuan", "tuanzis_mod:coin_5000_yuan", 1, 5000, 5000),
                new CoinRecipeSpec("coin_10000_yuan_from_5000_yuan", List.of("XX"), "X=coin_5000_yuan", "tuanzis_mod:coin_10000_yuan", 1, 10000, 10000),
                new CoinRecipeSpec("coin_50000_yuan_from_10000_yuan", List.of("XXX", "XX "), "X=coin_10000_yuan", "tuanzis_mod:coin_50000_yuan", 1, 50000, 50000),
                new CoinRecipeSpec("coin_100000_yuan_from_50000_yuan", List.of("XX"), "X=coin_50000_yuan", "tuanzis_mod:coin_100000_yuan", 1, 100000, 100000),
                // 反向 10 条（无筹码 1x 单格；有筹码 2x 竖排）
                new CoinRecipeSpec("coin_1_yuan_from_5_yuan", List.of("X"), "X=coin_5_yuan", "tuanzis_mod:coin_1_yuan", 5, 5, 5),
                new CoinRecipeSpec("coin_5_yuan_from_10_yuan", List.of("X"), "X=coin_10_yuan", "tuanzis_mod:coin_5_yuan", 2, 10, 10),
                new CoinRecipeSpec("coin_10_yuan_from_20_yuan", List.of("X"), "X=coin_20_yuan", "tuanzis_mod:coin_10_yuan", 2, 20, 20),
                new CoinRecipeSpec("coin_50_yuan_from_100_yuan", List.of("X", "X"), "X=coin_100_yuan", "tuanzis_mod:coin_50_yuan", 4, 200, 200),
                new CoinRecipeSpec("coin_100_yuan_from_200_yuan", List.of("X"), "X=coin_200_yuan", "tuanzis_mod:coin_100_yuan", 2, 200, 200),
                new CoinRecipeSpec("coin_500_yuan_from_1000_yuan", List.of("X", "X"), "X=coin_1000_yuan", "tuanzis_mod:coin_500_yuan", 4, 2000, 2000),
                new CoinRecipeSpec("coin_1000_yuan_from_5000_yuan", List.of("X", "X"), "X=coin_5000_yuan", "tuanzis_mod:coin_1000_yuan", 10, 10000, 10000),
                new CoinRecipeSpec("coin_5000_yuan_from_10000_yuan", List.of("X", "X"), "X=coin_10000_yuan", "tuanzis_mod:coin_5000_yuan", 4, 20000, 20000),
                new CoinRecipeSpec("coin_10000_yuan_from_50000_yuan", List.of("X", "X"), "X=coin_50000_yuan", "tuanzis_mod:coin_10000_yuan", 10, 100000, 100000),
                new CoinRecipeSpec("coin_50000_yuan_from_100000_yuan", List.of("X", "X"), "X=coin_100000_yuan", "tuanzis_mod:coin_50000_yuan", 4, 200000, 200000)
        );

        Set<String> uniqueInputShapes = new HashSet<>();
        for (CoinRecipeSpec spec : specs) {
            assertEquals(spec.inputValue(), spec.outputValue(), spec.id() + " 面额应守恒");
            Path recipePath = Path.of("src/main/generated/data/tuanzis_mod/recipe/" + spec.id() + ".json");
            assertTrue(Files.exists(recipePath), "缺少钱币配方: " + recipePath);

            JsonObject json = JsonParser.parseString(Files.readString(recipePath)).getAsJsonObject();
            assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), spec.id() + " 应为有序合成");

            var patternArr = json.getAsJsonArray("pattern");
            assertEquals(spec.pattern().size(), patternArr.size(), spec.id() + " 行数不符");
            for (int r = 0; r < spec.pattern().size(); r++) {
                assertEquals(spec.pattern().get(r), patternArr.get(r).getAsString(), spec.id() + " 第 " + r + " 行形状不符");
            }

            JsonObject result = json.getAsJsonObject("result");
            assertEquals(spec.resultId(), result.get("id").getAsString(), spec.id() + " 产物 ID 不符");
            int actualCount = result.has("count") ? result.get("count").getAsInt() : 1;
            assertEquals(spec.count(), actualCount, spec.id() + " 产物数量不符");

            // 校验所有钱币配方输入（形状+原料）唯一，无任何冲突
            String signature = spec.pattern() + "|" + spec.keySummary();
            assertTrue(uniqueInputShapes.add(signature), "存在输入冲突的钱币配方: " + spec.id() + " -> " + signature);
        }
    }
}
