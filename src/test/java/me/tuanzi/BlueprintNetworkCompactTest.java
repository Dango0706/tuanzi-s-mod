package me.tuanzi;

import io.netty.buffer.Unpooled;
import me.tuanzi.util.LitematicaParser;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtAccounterException;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class BlueprintNetworkCompactTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static CompoundTag createLargeUncompressedColorBlueprintTag(int blockEntityCount) {
        int width = 32;
        int height = 16;
        int length = 32;
        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", width);
        tag.putInt("Height", height);
        tag.putInt("Length", length);

        ListTag palette = new ListTag();
        palette.add(StringTag.valueOf("minecraft:air"));
        palette.add(StringTag.valueOf("tuanzis_mod:color_block"));
        tag.put("Palette", palette);

        int[] blocks = new int[width * height * length];
        tag.putIntArray("Blocks", blocks);

        ListTag blockEntities = new ListTag();
        for (int i = 0; i < blockEntityCount; i++) {
            CompoundTag entry = new CompoundTag();
            entry.putIntArray("pos", new int[]{i & 31, (i >> 5) & 15, (i >> 9) & 31});
            CompoundTag inner = new CompoundTag();
            inner.putString("id", "tuanzis_mod:color_block");
            inner.putInt("Color", 0xFF000000 | (int) (i * 2654435761L & 0xFFFFFFL));
            entry.put("nbt", inner);
            blockEntities.add(entry);
        }
        tag.put("BlockEntities", blockEntities);
        return tag;
    }

    @Test
    @DisplayName("未压缩万格彩色方块蓝图会触发原版 2MB NbtAccounterException")
    void testUncompressedLargeColorBlueprintExceedsVanillaQuota() {
        CompoundTag raw = createLargeUncompressedColorBlueprintTag(15_000);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            FriendlyByteBuf.writeNbt(buf, raw);
            Assertions.assertThrows(
                    NbtAccounterException.class,
                    () -> FriendlyByteBuf.readNbt(buf, NbtAccounter.defaultQuota()),
                    "未压缩的 15,000 个彩色方块蓝图应超过原版 2MB NbtAccounter 限制"
            );
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("压缩后的万格彩色方块蓝图可在原版 2MB 限额下无损往返")
    void testCompactedBlueprintRoundTripsUnderVanillaQuota() {
        CompoundTag raw = createLargeUncompressedColorBlueprintTag(15_000);
        CompoundTag compact = LitematicaParser.compactBlueprintTag(raw);

        Assertions.assertTrue(compact.contains(LitematicaParser.KEY_COMPRESSED_PAYLOAD));
        Assertions.assertFalse(compact.contains("Palette"));
        Assertions.assertFalse(compact.contains("Blocks"));
        Assertions.assertFalse(compact.contains("BlockEntities"));
        Assertions.assertFalse(compact.contains("Entities"));

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            FriendlyByteBuf.writeNbt(buf, compact);
            int wireBytes = buf.readableBytes();
            Assertions.assertTrue(wireBytes < 512 * 1024, "压缩后网络字节数应远小于 512KB，实际=" + wireBytes);

            CompoundTag decoded = (CompoundTag) FriendlyByteBuf.readNbt(buf, NbtAccounter.defaultQuota());
            Assertions.assertNotNull(decoded);

            CompoundTag expanded = LitematicaParser.expandBlueprintTag(decoded);
            Assertions.assertEquals(32, expanded.getIntOr("Width", 0));
            Assertions.assertEquals(15_000, expanded.getListOrEmpty("BlockEntities").size());
            Assertions.assertEquals(32 * 16 * 32, expanded.getIntArray("Blocks").orElse(new int[0]).length);
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("外层意外残留 Entities 或 Palette 时 compactBlueprintTag 仍会重新收拢")
    void testCompactRecompactsPartialUncompressedFields() {
        CompoundTag raw = createLargeUncompressedColorBlueprintTag(100);
        CompoundTag compact = LitematicaParser.compactBlueprintTag(raw);

        ListTag extraEntities = new ListTag();
        CompoundTag e = new CompoundTag();
        e.putString("id", "minecraft:armor_stand");
        ListTag pos = new ListTag();
        pos.add(DoubleTag.valueOf(1.0));
        pos.add(DoubleTag.valueOf(2.0));
        pos.add(DoubleTag.valueOf(3.0));
        e.put("Pos", pos);
        extraEntities.add(e);
        compact.put("Entities", extraEntities);

        CompoundTag recompacted = LitematicaParser.compactBlueprintTag(compact);
        Assertions.assertFalse(recompacted.contains("Entities"));
        Assertions.assertEquals(1, recompacted.getIntOr("EntityCount", 0));

        CompoundTag expanded = LitematicaParser.expandBlueprintTag(recompacted);
        Assertions.assertEquals(1, expanded.getListOrEmpty("Entities").size());
        Assertions.assertEquals(100, expanded.getListOrEmpty("BlockEntities").size());
    }
}
