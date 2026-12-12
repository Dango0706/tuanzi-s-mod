package me.tuanzi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.tuanzi.init.ModBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BlueprintBlocksMiningAndDropsTest {

    @BeforeAll
    static void initMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModBlocks.initialize();
    }

    private static Set<String> readBlockTagValues(String relativePath) throws IOException {
        Path path = Path.of(relativePath);
        assertTrue(Files.exists(path), "缺少生成的方块标签文件: " + relativePath);
        JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        JsonArray values = json.getAsJsonArray("values");
        Set<String> result = new HashSet<>();
        for (JsonElement element : values) {
            result.add(element.getAsString());
        }
        return result;
    }

    @Test
    @DisplayName("验证蓝图桌使用斧子挖掘标签，蓝图大炮使用镐子挖掘标签")
    void testGeneratedMiningTags() throws IOException {
        Set<String> axeBlocks = readBlockTagValues("src/main/generated/data/minecraft/tags/block/mineable/axe.json");
        Set<String> pickaxeBlocks = readBlockTagValues("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json");
        Set<String> needsIronToolBlocks = readBlockTagValues("src/main/generated/data/minecraft/tags/block/needs_iron_tool.json");

        assertTrue(axeBlocks.contains("tuanzis_mod:blueprint_table"), "蓝图桌应属于 mineable/axe 标签");
        assertFalse(pickaxeBlocks.contains("tuanzis_mod:blueprint_table"), "蓝图桌不应属于 mineable/pickaxe 标签");
        assertFalse(needsIronToolBlocks.contains("tuanzis_mod:blueprint_table"), "木质合成的蓝图桌不应属于 needs_iron_tool 标签");

        assertTrue(pickaxeBlocks.contains("tuanzis_mod:blueprint_cannon"), "蓝图大炮应属于 mineable/pickaxe 标签");
        assertFalse(axeBlocks.contains("tuanzis_mod:blueprint_cannon"), "蓝图大炮不应属于 mineable/axe 标签");
    }

    @Test
    @DisplayName("验证蓝图桌与蓝图大炮基础方块属性已注册且不锁死工具掉落门槛")
    void testBlueprintBlocksBaseProperties() {
        assertEquals(2.5f, ModBlocks.BLUEPRINT_TABLE.defaultDestroyTime(), 1e-5f);
        assertEquals(3.0f, ModBlocks.BLUEPRINT_CANNON.defaultDestroyTime(), 1e-5f);
        assertFalse(ModBlocks.BLUEPRINT_TABLE.defaultBlockState().requiresCorrectToolForDrops());
        assertFalse(ModBlocks.BLUEPRINT_CANNON.defaultBlockState().requiresCorrectToolForDrops());
    }
}
