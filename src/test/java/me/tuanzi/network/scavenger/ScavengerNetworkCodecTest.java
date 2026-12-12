package me.tuanzi.network.scavenger;

import io.netty.buffer.Unpooled;
import me.tuanzi.world.scavenger.loot.grid.GridItemEntry;
import me.tuanzi.world.scavenger.loot.meta.ScavengerRarity;
import me.tuanzi.world.scavenger.loot.meta.ScavengerSortOrder;
import me.tuanzi.world.scavenger.loot.search.RedactedGridEntryView;
import me.tuanzi.world.scavenger.loot.search.SearchEntryPhase;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 模块 M6 单元测试：验证拾荒回廊全套 C2S 与 S2C 战术网络包在 RegistryFriendlyByteBuf 上的编解码正确性。
 */
class ScavengerNetworkCodecTest {

    private static RegistryAccess registryAccess;

    @BeforeAll
    static void initMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        if (!Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
    }

    @Test
    void testGridActionC2SPacketCodec() {
        ScavengerGridActionC2SPacket packet = new ScavengerGridActionC2SPacket(
                ScavengerGridActionC2SPacket.ActionType.MOVE_OR_ROTATE,
                ScavengerGridActionC2SPacket.GridSource.CONTAINER,
                ScavengerGridActionC2SPacket.GridSource.BACKPACK,
                101,
                3,
                2,
                true,
                ScavengerSortOrder.BY_VALUE_DENSITY
        );

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerGridActionC2SPacket.CODEC.encode(buf, packet);
        ScavengerGridActionC2SPacket decoded = ScavengerGridActionC2SPacket.CODEC.decode(buf);

        assertEquals(packet.actionType(), decoded.actionType());
        assertEquals(packet.source(), decoded.source());
        assertEquals(packet.destination(), decoded.destination());
        assertEquals(packet.entryId(), decoded.entryId());
        assertEquals(packet.targetX(), decoded.targetX());
        assertEquals(packet.targetY(), decoded.targetY());
        assertEquals(packet.rotated(), decoded.rotated());
        assertEquals(packet.sortOrder(), decoded.sortOrder());
    }

    @Test
    void testPrioritizeAndUpgradeC2SPacketsCodec() {
        // 1. Prioritize Search
        ScavengerPrioritizeSearchC2SPacket prio = new ScavengerPrioritizeSearchC2SPacket(new BlockPos(12, 64, -8), 42);
        RegistryFriendlyByteBuf buf1 = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerPrioritizeSearchC2SPacket.CODEC.encode(buf1, prio);
        ScavengerPrioritizeSearchC2SPacket decodedPrio = ScavengerPrioritizeSearchC2SPacket.CODEC.decode(buf1);
        assertEquals(prio.containerPos(), decodedPrio.containerPos());
        assertEquals(prio.entryId(), decodedPrio.entryId());

        // 2. Base Upgrade
        ScavengerBaseUpgradeC2SPacket upg = new ScavengerBaseUpgradeC2SPacket(
                new BlockPos(10050, 64, 10050),
                ScavengerBaseUpgradeC2SPacket.UpgradeTarget.WEIGHT_SYSTEM
        );
        RegistryFriendlyByteBuf buf2 = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerBaseUpgradeC2SPacket.CODEC.encode(buf2, upg);
        ScavengerBaseUpgradeC2SPacket decodedUpg = ScavengerBaseUpgradeC2SPacket.CODEC.decode(buf2);
        assertEquals(upg.stationPos(), decodedUpg.stationPos());
        assertEquals(upg.target(), decodedUpg.target());

        // 3. Open Loadout
        OpenCorridorLoadoutC2SPacket openLoadout = new OpenCorridorLoadoutC2SPacket();
        RegistryFriendlyByteBuf buf3 = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        OpenCorridorLoadoutC2SPacket.CODEC.encode(buf3, openLoadout);
        OpenCorridorLoadoutC2SPacket decodedOpen = OpenCorridorLoadoutC2SPacket.CODEC.decode(buf3);
        assertEquals(OpenCorridorLoadoutC2SPacket.TYPE, decodedOpen.type());
    }

    @Test
    void testContainerSyncAndProgressS2CPacketsCodec() {
        RedactedGridEntryView unrevealed = new RedactedGridEntryView(
                1, 0, 0, 2, 2, false,
                SearchEntryPhase.SEARCHING, 15, 60, ItemStack.EMPTY
        );
        RedactedGridEntryView revealed = new RedactedGridEntryView(
                2, 2, 0, 1, 1, false,
                SearchEntryPhase.REVEALED, 20, 20, new ItemStack(Items.GOLDEN_APPLE)
        );

        ScavengerContainerSyncS2CPacket containerSync = new ScavengerContainerSyncS2CPacket(
                Identifier.fromNamespaceAndPath("tuanzis_mod", "blackbox_core_case"),
                new BlockPos(10, 65, 20),
                6,
                6,
                List.of(unrevealed, revealed)
        );

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerContainerSyncS2CPacket.CODEC.encode(buf, containerSync);
        ScavengerContainerSyncS2CPacket decoded = ScavengerContainerSyncS2CPacket.CODEC.decode(buf);

        assertEquals(containerSync.containerDefId(), decoded.containerDefId());
        assertEquals(containerSync.containerPos(), decoded.containerPos());
        assertEquals(6, decoded.columns());
        assertEquals(6, decoded.rows());
        assertEquals(2, decoded.entries().size());
        assertTrue(decoded.entries().get(0).stack().isEmpty(), "未揭示条目反序列化后必须保持为 EMPTY");
        assertEquals(Items.GOLDEN_APPLE, decoded.entries().get(1).stack().getItem());

        // 搜索进度包
        ScavengerSearchProgressS2CPacket prog = new ScavengerSearchProgressS2CPacket(
                new BlockPos(10, 65, 20),
                1,
                39,
                60,
                0.65f,
                ScavengerRarity.EPIC
        );
        RegistryFriendlyByteBuf bufProg = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerSearchProgressS2CPacket.CODEC.encode(bufProg, prog);
        ScavengerSearchProgressS2CPacket decodedProg = ScavengerSearchProgressS2CPacket.CODEC.decode(bufProg);
        assertEquals(prog.containerPos(), decodedProg.containerPos());
        assertEquals(1, decodedProg.entryId());
        assertEquals(39, decodedProg.progressTicks());
        assertEquals(60, decodedProg.totalTicks());
        assertEquals(0.65f, decodedProg.pulseThreshold(), 1e-4f);
        assertEquals(ScavengerRarity.EPIC, decodedProg.rarity());

        // 揭示包
        ScavengerItemRevealedS2CPacket rev = new ScavengerItemRevealedS2CPacket(
                new BlockPos(10, 65, 20),
                1,
                new ItemStack(Items.NETHER_STAR)
        );
        RegistryFriendlyByteBuf bufRev = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerItemRevealedS2CPacket.CODEC.encode(bufRev, rev);
        ScavengerItemRevealedS2CPacket decodedRev = ScavengerItemRevealedS2CPacket.CODEC.decode(bufRev);
        assertEquals(Items.NETHER_STAR, decodedRev.stack().getItem());
    }

    @Test
    void testProfileSyncS2CPacketCodec() {
        GridItemEntry bpEntry = new GridItemEntry(1, 0, 0, false, new ItemStack(Items.IRON_SWORD), 30);
        GridItemEntry sbEntry = new GridItemEntry(2, 0, 1, false, new ItemStack(Items.AMETHYST_SHARD), 20);

        ScavengerProfileSyncS2CPacket profilePacket = new ScavengerProfileSyncS2CPacket(
                new ItemStack(Items.CHEST),
                4,
                4,
                List.of(bpEntry),
                new ItemStack(Items.ENDER_CHEST),
                1,
                2,
                List.of(sbEntry),
                3,
                2,
                38.5f,
                false
        );

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        ScavengerProfileSyncS2CPacket.CODEC.encode(buf, profilePacket);
        ScavengerProfileSyncS2CPacket decoded = ScavengerProfileSyncS2CPacket.CODEC.decode(buf);

        assertEquals(Items.CHEST, decoded.equippedBackpack().getItem());
        assertEquals(4, decoded.backpackColumns());
        assertEquals(4, decoded.backpackRows());
        assertEquals(1, decoded.backpackEntries().size());
        assertEquals(Items.IRON_SWORD, decoded.backpackEntries().get(0).stack().getItem());

        assertEquals(Items.ENDER_CHEST, decoded.equippedSafebox().getItem());
        assertEquals(1, decoded.safeboxColumns());
        assertEquals(2, decoded.safeboxRows());
        assertEquals(1, decoded.safeboxEntries().size());
        assertEquals(Items.AMETHYST_SHARD, decoded.safeboxEntries().get(0).stack().getItem());

        assertEquals(3, decoded.weightLevel());
        assertEquals(2, decoded.stashLevel());
        assertEquals(38.5f, decoded.totalWeightKg(), 1e-4f);
        assertFalse(decoded.isOverloaded());
    }
}
