package me.tuanzi;

import me.tuanzi.util.LitematicaParser;
import me.tuanzi.util.TempBlockManager;
import me.tuanzi.world.inventory.BlockBreakerMenu;
import me.tuanzi.world.inventory.BlockPlacerMenu;
import me.tuanzi.world.inventory.BlueprintCannonMenu;
import me.tuanzi.world.inventory.scavenger.BaseStashMenu;
import me.tuanzi.world.inventory.scavenger.BaseUpgradeStationMenu;
import me.tuanzi.world.inventory.scavenger.ScavengerTacticalMenu;
import me.tuanzi.world.teleport.TeleportManager;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

public class M3FixesTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static SimpleContainerData simulateWireTruncation(int... serverValues) {
        SimpleContainerData clientData = new SimpleContainerData(serverValues.length);
        for (int i = 0; i < serverValues.length; i++) {
            short wireVal = (short) serverValues[i];
            clientData.set(i, wireVal);
        }
        return clientData;
    }

    @Test
    @DisplayName("FIX-27: 6 组 ContainerData 经 short 截断与符号扩展后完整还原 32 位坐标与进度")
    void testSixGroupsContainerData32BitSync() {
        BlockPos[] testPositions = {
                new BlockPos(-40000, 64, 40000),
                new BlockPos(Integer.MAX_VALUE, 319, Integer.MIN_VALUE),
                new BlockPos(-123456, -64, 987654)
        };

        for (BlockPos expected : testPositions) {
            int xLow = expected.getX() & 0xFFFF;
            int xHigh = expected.getX() >>> 16;
            int y = expected.getY();
            int zLow = expected.getZ() & 0xFFFF;
            int zHigh = expected.getZ() >>> 16;

            // (A) BlueprintCannon: 14 slots
            int currentIdx = 123456;
            int totalBlocks = 524288;
            SimpleContainerData cannonWire = simulateWireTruncation(
                    1,
                    currentIdx & 0xFFFF, currentIdx >>> 16,
                    totalBlocks & 0xFFFF, totalBlocks >>> 16,
                    1, 1, 42,
                    xLow, xHigh, y, zLow, zHigh,
                    2
            );
            Assertions.assertEquals(expected, new BlockPos(
                    BlueprintCannonMenu.reconstructInt(cannonWire.get(8), cannonWire.get(9)),
                    cannonWire.get(10),
                    BlueprintCannonMenu.reconstructInt(cannonWire.get(11), cannonWire.get(12))
            ));
            Assertions.assertEquals(currentIdx, BlueprintCannonMenu.reconstructInt(cannonWire.get(1), cannonWire.get(2)));
            Assertions.assertEquals(totalBlocks, BlueprintCannonMenu.reconstructInt(cannonWire.get(3), cannonWire.get(4)));

            // (B) BlockBreaker: 9 slots
            SimpleContainerData breakerWire = simulateWireTruncation(1, 50, 10, 1, xLow, xHigh, y, zLow, zHigh);
            Assertions.assertEquals(expected, new BlockPos(
                    BlueprintCannonMenu.reconstructInt(breakerWire.get(4), breakerWire.get(5)),
                    breakerWire.get(6),
                    BlueprintCannonMenu.reconstructInt(breakerWire.get(7), breakerWire.get(8))
            ));

            // (C) BlockPlacer: 10 slots
            SimpleContainerData placerWire = simulateWireTruncation(2, 10, 1, 1, 0, xLow, xHigh, y, zLow, zHigh);
            Assertions.assertEquals(expected, new BlockPos(
                    BlueprintCannonMenu.reconstructInt(placerWire.get(5), placerWire.get(6)),
                    placerWire.get(7),
                    BlueprintCannonMenu.reconstructInt(placerWire.get(8), placerWire.get(9))
            ));

            // (D) BaseUpgradeStation: 7 slots
            SimpleContainerData upgradeWire = simulateWireTruncation(xLow, xHigh, y, zLow, zHigh, 5, 8);
            Assertions.assertEquals(expected, new BlockPos(
                    BlueprintCannonMenu.reconstructInt(upgradeWire.get(0), upgradeWire.get(1)),
                    upgradeWire.get(2),
                    BlueprintCannonMenu.reconstructInt(upgradeWire.get(3), upgradeWire.get(4))
            ));

            // (E) BaseStash: 6 slots
            SimpleContainerData stashWire = simulateWireTruncation(xLow, xHigh, y, zLow, zHigh, 10);
            Assertions.assertEquals(expected, new BlockPos(
                    BlueprintCannonMenu.reconstructInt(stashWire.get(0), stashWire.get(1)),
                    stashWire.get(2),
                    BlueprintCannonMenu.reconstructInt(stashWire.get(3), stashWire.get(4))
            ));

            // (F) ScavengerTactical: 7 slots
            SimpleContainerData tacticalWire = simulateWireTruncation(xLow, xHigh, y, zLow, zHigh, 6, 6);
            Assertions.assertEquals(expected, new BlockPos(
                    BlueprintCannonMenu.reconstructInt(tacticalWire.get(0), tacticalWire.get(1)),
                    tacticalWire.get(2),
                    BlueprintCannonMenu.reconstructInt(tacticalWire.get(3), tacticalWire.get(4))
            ));
        }
    }

    @Test
    @DisplayName("FIX-27 & FIX-34: Menu checkContainerDataCount 校验、真实 Menu getter 还原与 BlockBreakerMenu.getContainer 引用一致")
    void testMenuDataCountValidationAndBreakerContainer() {
        Inventory dummyInv = new Inventory(null, null);
        // 验证不足槽位时 checkContainerDataCount 抛 IllegalArgumentException
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                new BlueprintCannonMenu(0, dummyInv, new SimpleContainer(3), new SimpleContainerData(11)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                new BlockBreakerMenu(0, dummyInv, new SimpleContainer(10), new SimpleContainerData(7)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                new BlockPlacerMenu(0, dummyInv, new SimpleContainer(10), new SimpleContainerData(8)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                new BaseUpgradeStationMenu(0, dummyInv, new SimpleContainerData(5)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                new BaseStashMenu(0, dummyInv, new SimpleContainerData(4)));
        Assertions.assertThrows(IllegalArgumentException.class, () ->
                new ScavengerTacticalMenu(0, dummyInv, null, new SimpleContainerData(5)));

        // 验证真实 Menu 实例在经 short 截断后对大坐标/大蓝图进度的还原及 getContainer() 引用一致
        BlockPos farPos = new BlockPos(-40000, 100, 40000);
        SimpleContainerData cannonWire = simulateWireTruncation(
                1,
                123456 & 0xFFFF, 123456 >>> 16,
                524288 & 0xFFFF, 524288 >>> 16,
                1, 0, 32,
                farPos.getX() & 0xFFFF, farPos.getX() >>> 16,
                farPos.getY(),
                farPos.getZ() & 0xFFFF, farPos.getZ() >>> 16,
                2
        );
        BlueprintCannonMenu cannonMenu = new BlueprintCannonMenu(0, dummyInv, new SimpleContainer(3), cannonWire);
        Assertions.assertEquals(farPos, cannonMenu.getCannonPos());
        Assertions.assertEquals(123456, cannonMenu.getCurrentIndex());
        Assertions.assertEquals(524288, cannonMenu.getTotalBlocks());
        Assertions.assertTrue(cannonMenu.isDestroyMode());
        Assertions.assertFalse(cannonMenu.isExactMatch());
        Assertions.assertEquals(32, cannonMenu.getSlurryDurability());
        Assertions.assertEquals(2, cannonMenu.getPauseReason());

        Container breakerContainer = new SimpleContainer(10);
        SimpleContainerData breakerWire = simulateWireTruncation(
                1, 50, 10, 1,
                farPos.getX() & 0xFFFF, farPos.getX() >>> 16,
                farPos.getY(),
                farPos.getZ() & 0xFFFF, farPos.getZ() >>> 16
        );
        BlockBreakerMenu breakerMenu = new BlockBreakerMenu(0, dummyInv, breakerContainer, breakerWire);
        Assertions.assertEquals(farPos, breakerMenu.getBlockPos());
        Assertions.assertSame(breakerContainer, breakerMenu.getContainer());

        SimpleContainerData placerWire = simulateWireTruncation(
                2, 10, 1, 1, 0,
                farPos.getX() & 0xFFFF, farPos.getX() >>> 16,
                farPos.getY(),
                farPos.getZ() & 0xFFFF, farPos.getZ() >>> 16
        );
        BlockPlacerMenu placerMenu = new BlockPlacerMenu(0, dummyInv, new SimpleContainer(10), placerWire);
        Assertions.assertEquals(farPos, placerMenu.getBlockPos());
    }

    @Test
    @DisplayName("FIX-36: LitematicaParser 拦截非法尺寸/超大体积与畸形方块状态字符串")
    void testLitematicaParserValidationAndMalformedBlockState() {
        // 1. 畸形方块状态字符串不抛 StringIndexOutOfBoundsException
        String[] malformedStates = {
                "minecraft:stone[",
                "minecraft:oak_stairs[facing=north",
                "minecraft:stone[]",
                "[",
                "minecraft:oak_stairs[=]"
        };
        for (String raw : malformedStates) {
            BlockState state = LitematicaParser.parseBlockStateFromTag(StringTag.valueOf(raw));
            Assertions.assertNotNull(state);
        }
        Assertions.assertEquals(Blocks.STONE.defaultBlockState(), LitematicaParser.parseBlockStateFromTag(StringTag.valueOf("minecraft:stone[")));
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(), LitematicaParser.parseBlockStateFromTag(StringTag.valueOf("[")));

        // 2. .schem 零尺寸 / 负尺寸 / 超大体积 / 非法调色板索引
        CompoundTag zeroSchem = new CompoundTag();
        zeroSchem.putShort("Width", (short) 0);
        zeroSchem.putShort("Height", (short) 10);
        zeroSchem.putShort("Length", (short) 10);
        Assertions.assertThrows(IllegalArgumentException.class, () -> LitematicaParser.parseSchematic(zeroSchem));

        CompoundTag negSchem = new CompoundTag();
        negSchem.putShort("Width", (short) -5);
        negSchem.putShort("Height", (short) 10);
        negSchem.putShort("Length", (short) 10);
        Assertions.assertThrows(IllegalArgumentException.class, () -> LitematicaParser.parseSchematic(negSchem));

        CompoundTag hugeSchem = new CompoundTag();
        hugeSchem.putShort("Width", (short) 32767);
        hugeSchem.putShort("Height", (short) 32767);
        hugeSchem.putShort("Length", (short) 32767);
        Assertions.assertThrows(IllegalArgumentException.class, () -> LitematicaParser.parseSchematic(hugeSchem));

        // 3. .litematic Integer.MIN_VALUE / 溢出尺寸
        CompoundTag badLitematic = new CompoundTag();
        CompoundTag regions = new CompoundTag();
        CompoundTag region = new CompoundTag();
        CompoundTag size = new CompoundTag();
        size.putInt("x", Integer.MIN_VALUE);
        size.putInt("y", 4);
        size.putInt("z", 4);
        region.put("Size", size);
        regions.put("R", region);
        badLitematic.put("Regions", regions);
        Assertions.assertThrows(IllegalArgumentException.class, () -> LitematicaParser.parseLitematic(badLitematic));

        // 4. packLitematic 非法尺寸
        CompoundTag badPack = new CompoundTag();
        badPack.putInt("Width", 4096);
        badPack.putInt("Height", 4096);
        badPack.putInt("Length", 4096);
        Assertions.assertThrows(IllegalArgumentException.class, () -> LitematicaParser.packLitematic(badPack, "bad"));
    }

    @Test
    @DisplayName("FIX-31: TempBlockManager 与 TeleportManager 清理方法可安全调用")
    void testManagersClearSafety() {
        Assertions.assertDoesNotThrow(() -> {
            TempBlockManager.clear();
            TeleportManager.onPlayerDisconnect(UUID.randomUUID());
            TeleportManager.clear();
        });
    }
}
