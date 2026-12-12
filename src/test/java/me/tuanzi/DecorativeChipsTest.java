package me.tuanzi;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.tuanzi.block.ChipBlock;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModItems;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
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

class DecorativeChipsTest {

    private static final List<String> EXPECTED_CHIP_IDS = List.of(
            "chip_50",
            "chip_100",
            "chip_500",
            "chip_1000",
            "chip_5000",
            "chip_10000",
            "chip_50000",
            "chip_100000"
    );

    private static final List<String> EXPECTED_DENOMS = List.of(
            "50", "100", "500", "1000", "5000", "10000", "50000", "100000"
    );

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModBlocks.initialize();
        ModItems.initialize();

        DataComponentMap defaultMap = DataComponentMap.builder()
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
    @DisplayName("验证 8 种筹码作为独立方块与独立物品正确注册且最大堆叠为 64")
    void testChipBlocksAndItemsRegisteredIndependently() {
        assertEquals(8, ModBlocks.CHIPS.size(), "筹码总数应为 8 种");

        Set<Block> uniqueBlocks = new HashSet<>(ModBlocks.CHIPS);
        Set<Item> uniqueItems = new HashSet<>();
        assertEquals(8, uniqueBlocks.size(), "8 种筹码必须是各自独立的 Block 实例");

        for (int i = 0; i < EXPECTED_CHIP_IDS.size(); i++) {
            String path = EXPECTED_CHIP_IDS.get(i);
            Block expectedBlock = ModBlocks.CHIPS.get(i);
            assertInstanceOf(ChipBlock.class, expectedBlock, path + " 应为 ChipBlock 实例");

            Identifier id = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, path);
            assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "应已注册方块: " + id);
            assertTrue(BuiltInRegistries.ITEM.containsKey(id), "应已注册物品: " + id);
            assertSame(expectedBlock, BuiltInRegistries.BLOCK.getValue(id), "注册表方块应匹配 ModBlocks.CHIPS[" + i + "]");

            Item item = expectedBlock.asItem();
            assertInstanceOf(BlockItem.class, item, path + " 对应物品应为 BlockItem");
            assertSame(item, BuiltInRegistries.ITEM.getValue(id), "注册表物品应与方块关联一致");
            assertTrue(uniqueItems.add(item), path + " 必须是独立 Item 实例");
            assertEquals(64, new ItemStack(item).getMaxStackSize(), path + " 最大堆叠应为 64");
        }
    }

    @Test
    @DisplayName("验证 ChipBlock 状态属性（1~8 枚堆叠、水平朝向、含水）与高度包围盒")
    void testChipBlockStateAndShapes() {
        ChipBlock chip50 = (ChipBlock) ModBlocks.CHIP_50;
        BlockState def = chip50.defaultBlockState();
        assertEquals(1, def.getValue(ChipBlock.CHIPS), "默认堆叠数应为 1");
        assertEquals(Direction.NORTH, def.getValue(ChipBlock.FACING), "默认朝向应为 NORTH");
        assertFalse(def.getValue(ChipBlock.WATERLOGGED), "默认应为非含水");

        // 1~8 枚有效取值及高度校验
        for (int count = 1; count <= 8; count++) {
            BlockState state = def.setValue(ChipBlock.CHIPS, count);
            assertEquals(count, state.getValue(ChipBlock.CHIPS));
            VoxelShape shape = state.getShape(null, null);
            assertFalse(shape.isEmpty(), "堆叠数 " + count + " 的形状不应为空");
            double expectedMaxY = (count <= 4) ? (count * 2.0 / 16.0) : (8.0 / 16.0);
            assertEquals(expectedMaxY, shape.bounds().maxY, 1e-6, "堆叠数 " + count + " 顶面高度不符");
        }

        // 水平旋转检验
        BlockState rotated = def.setValue(ChipBlock.CHIPS, 6).rotate(Rotation.CLOCKWISE_90);
        assertEquals(Direction.EAST, rotated.getValue(ChipBlock.FACING), "顺时针旋转 90 度应变为 EAST");
    }

    @Test
    @DisplayName("验证 8 种筹码贴图尺寸 32x32、去背、颜色区分及 Blockbench 模板完整")
    void testChipTexturesAndBlockbenchModels() throws IOException {
        Set<Integer> centerColors = new HashSet<>();

        for (String idPath : EXPECTED_CHIP_IDS) {
            Path itemTexPath = Path.of("src/main/resources/assets/tuanzis_mod/textures/item/" + idPath + ".png");
            Path topTexPath = Path.of("src/main/resources/assets/tuanzis_mod/textures/block/" + idPath + "_top.png");
            Path sideTexPath = Path.of("src/main/resources/assets/tuanzis_mod/textures/block/" + idPath + "_side.png");

            assertTrue(Files.exists(itemTexPath), "缺少物品贴图: " + itemTexPath);
            assertTrue(Files.exists(topTexPath), "缺少方块顶面贴图: " + topTexPath);
            assertTrue(Files.exists(sideTexPath), "缺少方块侧面贴图: " + sideTexPath);

            BufferedImage itemImg = ImageIO.read(itemTexPath.toFile());
            BufferedImage topImg = ImageIO.read(topTexPath.toFile());
            BufferedImage sideImg = ImageIO.read(sideTexPath.toFile());

            assertEquals(32, itemImg.getWidth(), idPath + " 物品贴图宽度应为 32");
            assertEquals(32, itemImg.getHeight(), idPath + " 物品贴图高度应为 32");
            assertEquals(0, (itemImg.getRGB(0, 0) >>> 24) & 0xFF, idPath + " 物品贴图四角应已透明去背");

            assertEquals(32, topImg.getWidth(), idPath + " 顶面贴图宽度应为 32");
            assertEquals(32, topImg.getHeight(), idPath + " 顶面贴图高度应为 32");
            assertEquals(32, sideImg.getWidth(), idPath + " 侧面贴图宽度应为 32");
            assertEquals(32, sideImg.getHeight(), idPath + " 侧面贴图高度应为 32");

            // 采样外圈主体色像素 (x=10, y=5) 校验 8 种颜色互不相同
            centerColors.add(itemImg.getRGB(10, 5));
        }
        assertEquals(8, centerColors.size(), "8 种筹码的主体颜色应各不相同");

        // Blockbench .bbmodel 与 1..8 枚堆叠父模型校验
        assertTrue(Files.exists(Path.of("src/main/resources/assets/tuanzis_mod/models/block/chip_stack_single.bbmodel")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/tuanzis_mod/models/block/chip_stack_dual.bbmodel")));
        for (int count = 1; count <= 8; count++) {
            Path stackModel = Path.of("src/main/resources/assets/tuanzis_mod/models/block/chip_stack_" + count + ".json");
            assertTrue(Files.exists(stackModel), "缺少堆叠模型模板: " + stackModel);
            JsonObject obj = JsonParser.parseString(Files.readString(stackModel)).getAsJsonObject();
            JsonArray elements = obj.getAsJsonArray("elements");
            assertEquals(count * 3, elements.size(), "chip_stack_" + count + " 应包含 " + (count * 3) + " 个阶梯立方体");
        }
    }

    @Test
    @DisplayName("验证 DataGen 生成的 BlockState、模型、双语本地化、JEI 描述与双向互换配方")
    void testChipDataGenOutputs() throws IOException {
        Path zhLangPath = Path.of("src/main/generated/assets/tuanzis_mod/lang/zh_cn.json");
        Path enLangPath = Path.of("src/main/generated/assets/tuanzis_mod/lang/en_us.json");
        assertTrue(Files.exists(zhLangPath), "应存在 zh_cn.json");
        assertTrue(Files.exists(enLangPath), "应存在 en_us.json");

        JsonObject zhJson = JsonParser.parseString(Files.readString(zhLangPath)).getAsJsonObject();
        JsonObject enJson = JsonParser.parseString(Files.readString(enLangPath)).getAsJsonObject();

        for (int i = 0; i < EXPECTED_CHIP_IDS.size(); i++) {
            String idPath = EXPECTED_CHIP_IDS.get(i);
            String denom = EXPECTED_DENOMS.get(i);

            Path blockStatePath = Path.of("src/main/generated/assets/tuanzis_mod/blockstates/" + idPath + ".json");
            Path itemDefPath = Path.of("src/main/generated/assets/tuanzis_mod/items/" + idPath + ".json");
            Path itemModelPath = Path.of("src/main/generated/assets/tuanzis_mod/models/item/" + idPath + ".json");
            assertTrue(Files.exists(blockStatePath), "缺少 blockstate: " + blockStatePath);
            assertTrue(Files.exists(itemDefPath), "缺少 items 定义: " + itemDefPath);
            assertTrue(Files.exists(itemModelPath), "缺少 item 模型: " + itemModelPath);

            JsonObject bsJson = JsonParser.parseString(Files.readString(blockStatePath)).getAsJsonObject();
            assertEquals(32, bsJson.getAsJsonObject("variants").size(), idPath + " blockstate 应有 8x4=32 个变体");

            for (int count = 1; count <= 8; count++) {
                Path variantModel = Path.of("src/main/generated/assets/tuanzis_mod/models/block/" + idPath + "_" + count + ".json");
                assertTrue(Files.exists(variantModel), "缺少堆叠方块变体模型: " + variantModel);
            }

            // 中英文名称与 JEI 键
            String blockKey = "block.tuanzis_mod." + idPath;
            String itemKey = "item.tuanzis_mod." + idPath;
            String jeiKey = "jei.tuanzis_mod." + idPath + ".description";
            assertTrue(zhJson.has(blockKey), "zh_cn 缺少: " + blockKey);
            assertTrue(zhJson.has(itemKey), "zh_cn 缺少: " + itemKey);
            assertTrue(zhJson.has(jeiKey), "zh_cn 缺少: " + jeiKey);
            assertTrue(enJson.has(blockKey), "en_us 缺少: " + blockKey);
            assertTrue(enJson.has(itemKey), "en_us 缺少: " + itemKey);
            assertTrue(enJson.has(jeiKey), "en_us 缺少: " + jeiKey);

            // 双向 1:1 互换配方
            Path toChipRecipe = Path.of("src/main/generated/data/tuanzis_mod/recipe/chip_" + denom + "_from_coin.json");
            Path toCoinRecipe = Path.of("src/main/generated/data/tuanzis_mod/recipe/coin_" + denom + "_yuan_from_chip.json");
            assertTrue(Files.exists(toChipRecipe), "缺少钱币转筹码配方: " + toChipRecipe);
            assertTrue(Files.exists(toCoinRecipe), "缺少筹码转钱币配方: " + toCoinRecipe);
        }
    }
}
