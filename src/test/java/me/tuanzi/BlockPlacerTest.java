package me.tuanzi;

import me.tuanzi.block.PlacerLampState;
import me.tuanzi.block.entity.BlockPlacerBlockEntity;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.network.BlockPlacerActionPacket;
import me.tuanzi.world.inventory.BlockPlacerMenu;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BlockPlacerTest {

    @BeforeAll
    static void initMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModBlocks.initialize();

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
    @DisplayName("测试方块放置器槽位常量与菜单布局")
    void testSlotConstants() {
        assertEquals(0, BlockPlacerMenu.FILTER_SLOT);
        assertEquals(1, BlockPlacerMenu.STORAGE_START);
        assertEquals(9, BlockPlacerMenu.STORAGE_COUNT);
        assertEquals(10, BlockPlacerMenu.TOTAL_CONTAINER_SLOTS);
        assertEquals(0, BlockPlacerBlockEntity.FILTER_SLOT);
        assertEquals(1, BlockPlacerBlockEntity.STORAGE_START);
        assertEquals(9, BlockPlacerBlockEntity.STORAGE_COUNT);
        assertEquals(10, BlockPlacerBlockEntity.TOTAL_SLOTS);
    }

    @Test
    @DisplayName("测试状态码到三色状态灯枚举映射")
    void testLampMapping() {
        assertEquals(PlacerLampState.GREEN, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_READY));
        assertEquals(PlacerLampState.GREEN, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_SUCCESS));
        assertEquals(PlacerLampState.YELLOW, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_NO_ITEM));
        assertEquals(PlacerLampState.YELLOW, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_FILTER_MISMATCH));
        assertEquals(PlacerLampState.YELLOW, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_COOLDOWN));
        assertEquals(PlacerLampState.RED, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_TARGET_BLOCKED));
        assertEquals(PlacerLampState.RED, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_COLLISION));
        assertEquals(PlacerLampState.RED, BlockPlacerBlockEntity.getLampForStatus(BlockPlacerBlockEntity.STATUS_PROTECTED));
    }

    @Test
    @DisplayName("测试红石模式合法化与连续间隔循环切换")
    void testModeAndIntervalHelpers() {
        assertEquals(BlockPlacerBlockEntity.MODE_SINGLE, BlockPlacerBlockEntity.clampMode(-1));
        assertEquals(BlockPlacerBlockEntity.MODE_SINGLE, BlockPlacerBlockEntity.clampMode(0));
        assertEquals(BlockPlacerBlockEntity.MODE_CONTINUOUS, BlockPlacerBlockEntity.clampMode(1));
        assertEquals(BlockPlacerBlockEntity.MODE_PULSE_LATCH, BlockPlacerBlockEntity.clampMode(2));
        assertEquals(BlockPlacerBlockEntity.MODE_SINGLE, BlockPlacerBlockEntity.clampMode(99));

        assertEquals(20, BlockPlacerBlockEntity.normalizeInterval(1));
        assertEquals(4, BlockPlacerBlockEntity.normalizeInterval(4));
        assertEquals(10, BlockPlacerBlockEntity.normalizeInterval(10));
        assertEquals(20, BlockPlacerBlockEntity.normalizeInterval(20));

        // 4 -> 10 -> 20 -> 4
        assertEquals(10, BlockPlacerBlockEntity.nextInterval(4));
        assertEquals(20, BlockPlacerBlockEntity.nextInterval(10));
        assertEquals(4, BlockPlacerBlockEntity.nextInterval(20));
    }

    @Test
    @DisplayName("测试比较器库存占用比例计算 (0~15)")
    void testComparatorSignal() {
        List<ItemStack> emptySlots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            emptySlots.add(ItemStack.EMPTY);
        }
        assertEquals(0, BlockPlacerBlockEntity.computeComparatorSignal(emptySlots));

        List<ItemStack> singleItemSlots = new ArrayList<>(emptySlots);
        singleItemSlots.set(0, new ItemStack(Items.COBBLESTONE, 1));
        assertEquals(1, BlockPlacerBlockEntity.computeComparatorSignal(singleItemSlots));

        List<ItemStack> halfSlots = new ArrayList<>(emptySlots);
        for (int i = 0; i < 4; i++) {
            halfSlots.set(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        halfSlots.set(4, new ItemStack(Items.COBBLESTONE, 32));
        int halfSignal = BlockPlacerBlockEntity.computeComparatorSignal(halfSlots);
        assertEquals(8, halfSignal);

        List<ItemStack> fullSlots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            fullSlots.add(new ItemStack(Items.COBBLESTONE, 64));
        }
        assertEquals(15, BlockPlacerBlockEntity.computeComparatorSignal(fullSlots));
    }

    @Test
    @DisplayName("测试安全方块物品校验与白名单过滤槽匹配")
    void testSafeBlockItemAndFilter() {
        // 普通 BlockItem 合法
        assertTrue(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.COBBLESTONE)));
        assertTrue(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.OAK_STAIRS)));
        assertTrue(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.OAK_LOG)));

        // 非 BlockItem（使用物品）禁止
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.BONE_MEAL)));
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.WATER_BUCKET)));
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.FLINT_AND_STEEL)));
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(ItemStack.EMPTY));

        // 硬度为 -1 的不可破坏方块禁止
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.BEDROCK)));
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.BARRIER)));
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.COMMAND_BLOCK)));
        assertFalse(BlockPlacerBlockEntity.isSafeBlockItem(new ItemStack(Items.STRUCTURE_BLOCK)));

        // 过滤槽为空：允许所有安全 BlockItem
        assertTrue(BlockPlacerBlockEntity.matchesFilter(new ItemStack(Items.STONE), ItemStack.EMPTY));
        assertFalse(BlockPlacerBlockEntity.matchesFilter(new ItemStack(Items.BONE_MEAL), ItemStack.EMPTY));

        // 过滤槽设为圆石：仅匹配圆石
        ItemStack filter = new ItemStack(Items.COBBLESTONE);
        assertTrue(BlockPlacerBlockEntity.matchesFilter(new ItemStack(Items.COBBLESTONE), filter));
        assertFalse(BlockPlacerBlockEntity.matchesFilter(new ItemStack(Items.STONE), filter));
        assertFalse(BlockPlacerBlockEntity.matchesFilter(new ItemStack(Items.BEDROCK), filter));
    }

    @Test
    @DisplayName("测试漏斗输入输出槽位暴露与底面抽出开关")
    void testWorldlyContainerRules() {
        BlockPlacerBlockEntity be = new BlockPlacerBlockEntity(BlockPos.ZERO, ModBlocks.BLOCK_PLACER.defaultBlockState());

        // 任何面只暴露 1~9 库存槽，绝不暴露过滤槽 0
        for (Direction dir : Direction.values()) {
            int[] slots = be.getSlotsForFace(dir);
            assertEquals(9, slots.length);
            for (int slot : slots) {
                assertTrue(slot >= 1 && slot <= 9);
            }
        }

        // 过滤槽 0 绝不允许漏斗输入或输出
        assertFalse(be.canPlaceItemThroughFace(0, new ItemStack(Items.COBBLESTONE), Direction.UP));
        assertFalse(be.canTakeItemThroughFace(0, new ItemStack(Items.COBBLESTONE), Direction.DOWN));

        // 顶面/侧面允许输入合法方块，底面不允许输入
        assertTrue(be.canPlaceItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.UP));
        assertTrue(be.canPlaceItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.NORTH));
        assertFalse(be.canPlaceItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.DOWN));
        assertFalse(be.canPlaceItemThroughFace(1, new ItemStack(Items.BONE_MEAL), Direction.UP));

        // 默认允许底面抽出，禁止顶面/侧面抽出
        assertTrue(be.canTakeItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.DOWN));
        assertFalse(be.canTakeItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.UP));
        assertFalse(be.canTakeItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.SOUTH));

        // 关闭底面抽出开关后，底面禁止抽出
        be.handleGuiAction(BlockPlacerActionPacket.ACTION_TOGGLE_EXTRACT);
        assertFalse(be.canTakeItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.DOWN));

        // 设置过滤槽后，漏斗也受过滤限制
        be.setItem(BlockPlacerBlockEntity.FILTER_SLOT, new ItemStack(Items.OAK_LOG));
        assertTrue(be.canPlaceItemThroughFace(1, new ItemStack(Items.OAK_LOG), Direction.UP));
        assertFalse(be.canPlaceItemThroughFace(1, new ItemStack(Items.COBBLESTONE), Direction.UP));
    }
}
