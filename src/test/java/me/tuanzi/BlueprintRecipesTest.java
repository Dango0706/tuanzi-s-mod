package me.tuanzi;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlueprintRecipesTest {

    @Test
    @DisplayName("验证压缩建造浆料与空白蓝图有序合成配方 JSON 结构、原料与产出数量")
    void testGeneratedRecipeJsonMatchesSpec() throws IOException {
        Path slurryRecipePath = Path.of("src/main/generated/data/tuanzis_mod/recipe/compressed_build_slurry.json");
        assertTrue(Files.exists(slurryRecipePath), "缺少压缩建造浆料配方 JSON");
        JsonObject slurryJson = JsonParser.parseString(Files.readString(slurryRecipePath)).getAsJsonObject();
        assertEquals("minecraft:crafting_shaped", slurryJson.get("type").getAsString());

        JsonArray slurryPattern = slurryJson.getAsJsonArray("pattern");
        assertEquals(List.of("GGG", "GLG", "LGL"), List.of(
                slurryPattern.get(0).getAsString(),
                slurryPattern.get(1).getAsString(),
                slurryPattern.get(2).getAsString()
        ));

        JsonObject slurryKey = slurryJson.getAsJsonObject("key");
        assertEquals("minecraft:gunpowder", slurryKey.get("G").getAsString());
        assertEquals("minecraft:lava_bucket", slurryKey.get("L").getAsString());

        JsonObject slurryResult = slurryJson.getAsJsonObject("result");
        assertEquals("tuanzis_mod:compressed_build_slurry", slurryResult.get("id").getAsString());
        assertEquals(3, slurryResult.get("count").getAsInt());

        Path blueprintRecipePath = Path.of("src/main/generated/data/tuanzis_mod/recipe/blank_blueprint.json");
        assertTrue(Files.exists(blueprintRecipePath), "缺少空白蓝图配方 JSON");
        JsonObject blueprintJson = JsonParser.parseString(Files.readString(blueprintRecipePath)).getAsJsonObject();
        assertEquals("minecraft:crafting_shaped", blueprintJson.get("type").getAsString());

        JsonArray blueprintPattern = blueprintJson.getAsJsonArray("pattern");
        assertEquals(List.of("PPP", "DPD", " S "), List.of(
                blueprintPattern.get(0).getAsString(),
                blueprintPattern.get(1).getAsString(),
                blueprintPattern.get(2).getAsString()
        ));

        JsonObject blueprintKey = blueprintJson.getAsJsonObject("key");
        assertEquals("minecraft:paper", blueprintKey.get("P").getAsString());
        assertEquals("minecraft:light_blue_dye", blueprintKey.get("D").getAsString());
        assertEquals("minecraft:stick", blueprintKey.get("S").getAsString());

        JsonObject blueprintResult = blueprintJson.getAsJsonObject("result");
        assertEquals("tuanzis_mod:blank_blueprint", blueprintResult.get("id").getAsString());
        int blueprintCount = blueprintResult.has("count") ? blueprintResult.get("count").getAsInt() : 1;
        assertEquals(1, blueprintCount);
    }

    @Test
    @DisplayName("验证配方解锁进度与中英文 JEI 说明书已同步更新")
    void testAdvancementsAndJeiDescriptionsUpdated() throws IOException {
        Path slurryAdv = Path.of("src/main/generated/data/tuanzis_mod/advancement/recipes/misc/compressed_build_slurry.json");
        Path blueprintAdv = Path.of("src/main/generated/data/tuanzis_mod/advancement/recipes/misc/blank_blueprint.json");
        assertTrue(Files.exists(slurryAdv), "缺少压缩建造浆料解锁进度");
        assertTrue(Files.exists(blueprintAdv), "缺少空白蓝图解锁进度");

        JsonObject zhJson = JsonParser.parseString(Files.readString(Path.of("src/main/generated/assets/tuanzis_mod/lang/zh_cn.json"))).getAsJsonObject();
        JsonObject enJson = JsonParser.parseString(Files.readString(Path.of("src/main/generated/assets/tuanzis_mod/lang/en_us.json"))).getAsJsonObject();

        String zhSlurryDesc = zhJson.get("jei.tuanzis_mod.compressed_build_slurry.description").getAsString();
        assertTrue(zhSlurryDesc.contains("火药") && zhSlurryDesc.contains("岩浆桶") && zhSlurryDesc.contains("3"),
                "中文浆料 JEI 说明应包含新配方");
        assertFalse(zhSlurryDesc.contains("烈焰粉"), "中文浆料 JEI 说明不应保留已废弃旧配方");

        String enSlurryDesc = enJson.get("jei.tuanzis_mod.compressed_build_slurry.description").getAsString();
        assertTrue(enSlurryDesc.contains("Gunpowder") && enSlurryDesc.contains("Lava Bucket") && enSlurryDesc.contains("3"),
                "英文浆料 JEI 说明应包含新配方");

        String zhBlueprintDesc = zhJson.get("jei.tuanzis_mod.blank_blueprint.description").getAsString();
        assertTrue(zhBlueprintDesc.contains("淡蓝色染料") && zhBlueprintDesc.contains("木棍"),
                "中文空白蓝图 JEI 说明应包含合成配方");

        String enBlueprintDesc = enJson.get("jei.tuanzis_mod.blank_blueprint.description").getAsString();
        assertTrue(enBlueprintDesc.contains("Light Blue Dye") && enBlueprintDesc.contains("Stick"),
                "英文空白蓝图 JEI 说明应包含合成配方");
    }
}
