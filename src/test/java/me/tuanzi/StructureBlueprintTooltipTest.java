package me.tuanzi;

import me.tuanzi.item.StructureBlueprintItem;
import me.tuanzi.util.LitematicaParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

public class StructureBlueprintTooltipTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static CompoundTag makeEntityNbt(String id, double x, double y, double z) {
        CompoundTag entity = new CompoundTag();
        entity.putString("id", id);
        ListTag pos = new ListTag();
        pos.add(DoubleTag.valueOf(x));
        pos.add(DoubleTag.valueOf(y));
        pos.add(DoubleTag.valueOf(z));
        entity.put("Pos", pos);
        return entity;
    }

    private static CompoundTag makeBlueprintTag(int entityCount) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", 8);
        tag.putInt("Height", 4);
        tag.putInt("Length", 8);

        ListTag palette = new ListTag();
        CompoundTag air = new CompoundTag();
        air.putString("id", "minecraft:air");
        palette.add(air);
        tag.put("Palette", palette);
        tag.putIntArray("Blocks", new int[8 * 4 * 8]);
        tag.put("BlockEntities", new ListTag());

        ListTag entities = new ListTag();
        for (int i = 0; i < entityCount; i++) {
            entities.add(makeEntityNbt("minecraft:armor_stand", 0.5 + i, 1.0, 2.5));
        }
        tag.put("Entities", entities);
        return tag;
    }

    private static List<String> extractTranslationKeys(List<Component> lines) {
        List<String> keys = new ArrayList<>();
        for (Component c : lines) {
            if (c.getContents() instanceof TranslatableContents tc) {
                keys.add(tc.getKey());
            } else {
                keys.add(c.getString());
            }
        }
        return keys;
    }

    @Test
    @DisplayName("实体数量不超过4行时默认直接显示全部且无折叠提示")
    void testEntityTooltipUnderOrEqualLimit() {
        CompoundTag tag = makeBlueprintTag(4);

        List<Component> normalLines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(tag, false, normalLines::add);
        Assertions.assertEquals(5, normalLines.size(), "1行标题 + 4行实体 = 5行");
        Assertions.assertFalse(extractTranslationKeys(normalLines).contains("tooltip.tuanzis_mod.blueprint.entities_more"));

        List<Component> shiftLines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(tag, true, shiftLines::add);
        Assertions.assertEquals(5, shiftLines.size());
    }

    @Test
    @DisplayName("实体数量超过4行时默认仅显示4行，按住Shift后全部显示")
    void testEntityTooltipTruncatedWithoutShiftAndExpandedWithShift() {
        CompoundTag tag = makeBlueprintTag(7);

        List<Component> normalLines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(tag, false, normalLines::add);
        List<String> normalKeys = extractTranslationKeys(normalLines);
        Assertions.assertEquals(6, normalLines.size(), "未按Shift应显示: 1标题 + 4实体 + 1折叠提示 = 6行");
        Assertions.assertEquals("tooltip.tuanzis_mod.blueprint.entities", normalKeys.get(0));
        for (int i = 1; i <= 4; i++) {
            Assertions.assertEquals("tooltip.tuanzis_mod.blueprint.entity_entry", normalKeys.get(i));
        }
        Assertions.assertEquals("tooltip.tuanzis_mod.blueprint.entities_more", normalKeys.get(5));
        TranslatableContents moreContents = (TranslatableContents) normalLines.get(5).getContents();
        Assertions.assertEquals(3, moreContents.getArgs()[0], "剩余隐藏实体数量应为 7 - 4 = 3");

        List<Component> shiftLines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(tag, true, shiftLines::add);
        List<String> shiftKeys = extractTranslationKeys(shiftLines);
        Assertions.assertEquals(8, shiftLines.size(), "按住Shift应显示: 1标题 + 7实体 = 8行");
        Assertions.assertEquals("tooltip.tuanzis_mod.blueprint.entities", shiftKeys.get(0));
        for (int i = 1; i <= 7; i++) {
            Assertions.assertEquals("tooltip.tuanzis_mod.blueprint.entity_entry", shiftKeys.get(i));
        }
        Assertions.assertFalse(shiftKeys.contains("tooltip.tuanzis_mod.blueprint.entities_more"));
    }

    @Test
    @DisplayName("压缩格式蓝图同样支持默认4行折叠与Shift展开")
    void testCompressedBlueprintEntityTooltip() {
        CompoundTag raw = makeBlueprintTag(6);
        CompoundTag compact = LitematicaParser.compactBlueprintTag(raw);
        Assertions.assertFalse(compact.contains("Entities"));
        Assertions.assertEquals(6, compact.getIntOr("EntityCount", 0));

        List<Component> normalLines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(compact, false, normalLines::add);
        Assertions.assertEquals(6, normalLines.size(), "压缩蓝图未按Shift应显示: 1标题 + 4实体 + 1折叠提示 = 6行");
        TranslatableContents moreContents = (TranslatableContents) normalLines.get(5).getContents();
        Assertions.assertEquals(2, moreContents.getArgs()[0]);

        List<Component> shiftLines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(compact, true, shiftLines::add);
        Assertions.assertEquals(7, shiftLines.size(), "压缩蓝图按住Shift应显示: 1标题 + 6实体 = 7行");
    }

    @Test
    @DisplayName("0实体压缩蓝图不输出任何实体提示")
    void testZeroEntityCompressedBlueprintDoesNotEmitEntitySection() {
        CompoundTag compact = LitematicaParser.compactBlueprintTag(makeBlueprintTag(0));
        Assertions.assertEquals(0, compact.getIntOr("EntityCount", 0));

        List<Component> lines = new ArrayList<>();
        StructureBlueprintItem.appendEntityTooltip(compact, false, lines::add);
        Assertions.assertTrue(lines.isEmpty());
    }
}
