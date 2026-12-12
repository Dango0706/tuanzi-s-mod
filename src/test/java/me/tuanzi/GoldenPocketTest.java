package me.tuanzi;

import me.tuanzi.init.ModItems;
import me.tuanzi.item.GoldenPocketItem;
import me.tuanzi.world.inventory.GoldenPocketMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoldenPocketTest {

    @BeforeAll
    static void init() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        me.tuanzi.init.ModItems.initialize();

        net.minecraft.core.component.DataComponentMap defaultMap = net.minecraft.core.component.DataComponentMap.builder()
            .set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64)
            .build();

        net.minecraft.core.registries.BuiltInRegistries.ITEM.listElements().forEach(ref -> {
            try {
                ref.components();
            } catch (NullPointerException e) {
                ref.bindComponents(defaultMap);
            }
        });
    }

    @Test
    @DisplayName("测试黄金口袋与潜影盒防套娃判定规则")
    void testForbiddenItems() {
        // 1. 黄金口袋本体必须被禁止存入
        ItemStack pocket = new ItemStack(ModItems.GOLDEN_POCKET);
        assertTrue(GoldenPocketItem.isForbiddenInPocket(pocket), "黄金口袋自身应该禁止放入黄金口袋内部");

        // 2. 原版潜影盒及各种染色潜影盒必须被禁止存入
        assertTrue(GoldenPocketItem.isForbiddenInPocket(new ItemStack(Items.SHULKER_BOX)), "普通潜影盒应禁止放入");
        assertTrue(GoldenPocketItem.isForbiddenInPocket(new ItemStack(Items.DYED_SHULKER_BOX.white())), "白色潜影盒应禁止放入");
        assertTrue(GoldenPocketItem.isForbiddenInPocket(new ItemStack(Items.DYED_SHULKER_BOX.black())), "黑色潜影盒应禁止放入");

        // 3. 空白蓝图与结构蓝图必须禁止放入黄金口袋与潜影盒
        ItemStack blankBp = new ItemStack(ModItems.BLANK_BLUEPRINT);
        ItemStack structBp = new ItemStack(ModItems.STRUCTURE_BLUEPRINT);
        assertTrue(GoldenPocketItem.isForbiddenInPocket(blankBp), "空白蓝图应禁止放入黄金口袋");
        assertTrue(GoldenPocketItem.isForbiddenInPocket(structBp), "结构蓝图应禁止放入黄金口袋");
        assertFalse(ModItems.BLANK_BLUEPRINT.canFitInsideContainerItems(), "空白蓝图应禁止放入容器物品（潜影盒等）");
        assertFalse(ModItems.STRUCTURE_BLUEPRINT.canFitInsideContainerItems(), "结构蓝图应禁止放入容器物品（潜影盒等）");

        net.minecraft.world.inventory.ShulkerBoxSlot shulkerSlot =
                new net.minecraft.world.inventory.ShulkerBoxSlot(new SimpleContainer(27), 0, 0, 0);
        assertFalse(shulkerSlot.mayPlace(blankBp), "潜影盒槽位应拒绝空白蓝图");
        assertFalse(shulkerSlot.mayPlace(structBp), "潜影盒槽位应拒绝结构蓝图");
        assertTrue(shulkerSlot.mayPlace(new ItemStack(Items.DIAMOND)), "潜影盒槽位应允许普通物品");

        // 4. 普通物品与方块应该被允许存入
        assertFalse(GoldenPocketItem.isForbiddenInPocket(new ItemStack(Items.DIAMOND)), "钻石应被允许放入");
        assertFalse(GoldenPocketItem.isForbiddenInPocket(new ItemStack(Items.CHEST)), "普通箱子应被允许放入");
        assertFalse(GoldenPocketItem.isForbiddenInPocket(new ItemStack(Items.GOLD_INGOT)), "金锭应被允许放入");
        assertFalse(GoldenPocketItem.isForbiddenInPocket(ItemStack.EMPTY), "空物品栈应返回 false");
    }

    @Test
    @DisplayName("测试黄金口袋54格数据组件存取与还原")
    void testContainerComponentStorage() {
        ItemStack pocket = new ItemStack(ModItems.GOLDEN_POCKET);
        ItemContainerContents initialContents = pocket.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        assertNotNull(initialContents);

        // 构造一个 54 格的 SimpleContainer，模拟放入物品
        SimpleContainer container = new SimpleContainer(GoldenPocketMenu.CONTAINER_SIZE);
        assertEquals(54, container.getContainerSize(), "黄金口袋容量应为 54 格");

        container.setItem(0, new ItemStack(Items.DIAMOND, 64));
        container.setItem(53, new ItemStack(Items.NETHERITE_INGOT, 16));

        // 序列化回 ItemStack 组件
        List<ItemStack> items = new ArrayList<>(54);
        for (int i = 0; i < 54; i++) {
            items.add(container.getItem(i));
        }
        pocket.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));

        // 验证从组件中重新读出
        ItemContainerContents savedContents = pocket.get(DataComponents.CONTAINER);
        assertNotNull(savedContents);

        SimpleContainer loadedContainer = new SimpleContainer(GoldenPocketMenu.CONTAINER_SIZE);
        savedContents.copyInto(loadedContainer.getItems());

        assertEquals(Items.DIAMOND, loadedContainer.getItem(0).getItem());
        assertEquals(64, loadedContainer.getItem(0).getCount());

        assertEquals(Items.NETHERITE_INGOT, loadedContainer.getItem(53).getItem());
        assertEquals(16, loadedContainer.getItem(53).getCount());

        assertTrue(loadedContainer.getItem(1).isEmpty(), "未放置物品的槽位应为空");
    }
}
