package me.tuanzi.client.gui.screens.scavenger;

import me.tuanzi.network.scavenger.ScavengerGridActionC2SPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ScavengerDragControllerTest {

    @BeforeAll
    static void bootStrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        net.minecraft.core.HolderLookup.Provider registryLookup = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
        if (!Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()) {
            net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registryLookup)
                    .forEach(net.minecraft.core.component.DataComponentInitializers.PendingComponents::apply);
        }
    }

    @Test
    @DisplayName("测试基础拖拽控制器初始化与清空")
    void testBasicControllerFlow() {
        ScavengerDragController controller = new ScavengerDragController();
        Assertions.assertFalse(controller.isDragging());

        ItemStack stack = new ItemStack(Items.DIAMOND, 1);
        controller.startDragging(
                100,
                stack,
                ScavengerGridActionC2SPacket.GridSource.BACKPACK,
                2, 3, // 原始 2 宽 3 高
                false,
                true,
                1, 1, // 点击在物品中间 (1, 1)
                150.0, 100.0
        );

        Assertions.assertTrue(controller.isDragging());
        Assertions.assertEquals(100, controller.getEntryId());
        Assertions.assertEquals(2, controller.effectiveWidth());
        Assertions.assertEquals(3, controller.effectiveHeight());
        Assertions.assertFalse(controller.isRotated());
        Assertions.assertFalse(controller.isDragMoved());

        // 测试目标落点逆推
        // 如果鼠标在网格的 (4, 5) 单元格，那么物品左上角目标锚点应为 (4-1, 5-1) = (3, 4)
        Assertions.assertEquals(3, controller.calculateTargetCol(4));
        Assertions.assertEquals(4, controller.calculateTargetRow(5));

        // 清空
        controller.clear();
        Assertions.assertFalse(controller.isDragging());
        Assertions.assertEquals(-1, controller.getEntryId());
    }

    @Test
    @DisplayName("测试旋转与抓取偏移变换")
    void testRotationAndGrabOffset() {
        ScavengerDragController controller = new ScavengerDragController();
        ItemStack stack = new ItemStack(Items.IRON_SWORD, 1);
        controller.startDragging(
                101,
                stack,
                ScavengerGridActionC2SPacket.GridSource.BACKPACK,
                1, 2, // 1 宽 2 高
                false,
                true,
                0, 1, // 抓在下方单元格
                100.0, 100.0
        );

        Assertions.assertEquals(1, controller.effectiveWidth());
        Assertions.assertEquals(2, controller.effectiveHeight());
        Assertions.assertEquals(0, controller.getGrabOffsetX());
        Assertions.assertEquals(1, controller.getGrabOffsetY());

        // 旋转 90 度
        boolean rotated = controller.rotate();
        Assertions.assertTrue(rotated);
        Assertions.assertTrue(controller.isRotated());
        Assertions.assertEquals(2, controller.effectiveWidth());
        Assertions.assertEquals(1, controller.effectiveHeight());
        // 抓取偏移自动对调为 (1, 0)
        Assertions.assertEquals(1, controller.getGrabOffsetX());
        Assertions.assertEquals(0, controller.getGrabOffsetY());

        // 再次旋转复原
        controller.rotate();
        Assertions.assertFalse(controller.isRotated());
        Assertions.assertEquals(1, controller.effectiveWidth());
        Assertions.assertEquals(2, controller.effectiveHeight());
        Assertions.assertEquals(0, controller.getGrabOffsetX());
        Assertions.assertEquals(1, controller.getGrabOffsetY());
    }

    @Test
    @DisplayName("测试短按点击(Click)与按住拖拽(Drag)位移阈值识别")
    void testDragMoveThreshold() {
        ScavengerDragController controller = new ScavengerDragController();
        ItemStack stack = new ItemStack(Items.GOLDEN_APPLE, 1);
        controller.startDragging(
                102,
                stack,
                ScavengerGridActionC2SPacket.GridSource.HOTBAR,
                1, 1,
                false,
                false,
                0, 0,
                50.0, 50.0
        );

        Assertions.assertFalse(controller.isDragMoved());

        // 轻微抖动 (小于 4 像素)
        controller.onMouseMovedOrDragged(52.0, 51.0);
        Assertions.assertFalse(controller.isDragMoved(), "轻微抖动不应触发拖拽标记，应保持单次点击拾取状态");

        // 显著移动 (大于 4 像素)
        controller.onMouseMovedOrDragged(56.0, 50.0);
        Assertions.assertTrue(controller.isDragMoved(), "超过位移阈值应标记为拖拽状态");
    }

    @Test
    @DisplayName("测试Minecraft 26.3 SDL按键映射识别")
    void testMouseButtonRecognition() {
        // 在 26.3 中，InputConstants.MOUSE_BUTTON_LEFT 为 1，MOUSE_BUTTON_RIGHT 为 3
        Assertions.assertTrue(ScavengerDragController.isLeftButton(1));
        Assertions.assertTrue(ScavengerDragController.isLeftButton(0)); // 兼容旧环境
        Assertions.assertFalse(ScavengerDragController.isLeftButton(3));

        Assertions.assertTrue(ScavengerDragController.isRightButton(3));
        Assertions.assertFalse(ScavengerDragController.isRightButton(1));
        Assertions.assertFalse(ScavengerDragController.isRightButton(0));
    }

    @Test
    @DisplayName("测试网格放置碰撞检测与红绿框合法性判定")
    void testGridCollisionAndPlacementValidation() {
        // 1. 测试基于 RedactedGridEntryView（直接携带尺寸）的碰撞判定
        // 条目 1 (id=1)：在 (1, 1)，1x2 (占 (1,1) 和 (1,2))
        // 条目 2 (id=2)：在 (3, 0)，2x2 (占 (3,0), (4,0), (3,1), (4,1))
        me.tuanzi.world.scavenger.loot.search.RedactedGridEntryView view1 =
                new me.tuanzi.world.scavenger.loot.search.RedactedGridEntryView(
                        1, 1, 1, 1, 2, false,
                        me.tuanzi.world.scavenger.loot.search.SearchEntryPhase.REVEALED,
                        20, 20, new ItemStack(Items.IRON_SWORD)
                );
        me.tuanzi.world.scavenger.loot.search.RedactedGridEntryView view2 =
                new me.tuanzi.world.scavenger.loot.search.RedactedGridEntryView(
                        2, 3, 0, 2, 2, false,
                        me.tuanzi.world.scavenger.loot.search.SearchEntryPhase.REVEALED,
                        20, 20, new ItemStack(Items.CHEST)
                );
        java.util.List<me.tuanzi.world.scavenger.loot.search.RedactedGridEntryView> views = java.util.List.of(view1, view2);

        int totalCols = 6;
        int totalRows = 5;

        // 1. 空位放置 (0, 0, 1x1) -> 应合法 (绿框)
        Assertions.assertTrue(ScavengerGridRenderer.isRedactedPlacementValid(0, 0, 1, 1, totalCols, totalRows, -1, views));

        // 2. 与条目 1 头部 (1, 1) 碰撞 -> 应非法 (红框)
        Assertions.assertFalse(ScavengerGridRenderer.isRedactedPlacementValid(1, 1, 1, 1, totalCols, totalRows, -1, views));

        // 3. 与条目 1 尾部 (1, 2) 碰撞 -> 应非法 (红框)
        Assertions.assertFalse(ScavengerGridRenderer.isRedactedPlacementValid(1, 2, 1, 1, totalCols, totalRows, -1, views));

        // 4. 与条目 2 碰撞 ((2, 0) 放置 2x2，占 (2,0)..(3,1)，与 (3,0) 重叠) -> 应非法 (红框)
        Assertions.assertFalse(ScavengerGridRenderer.isRedactedPlacementValid(2, 0, 2, 2, totalCols, totalRows, -1, views));

        // 5. 越界非法性 ((5, 0) 放置 2x1，超出列 5) -> 应非法 (红框)
        Assertions.assertFalse(ScavengerGridRenderer.isRedactedPlacementValid(5, 0, 2, 1, totalCols, totalRows, -1, views));

        // 6. 自身排除 (当正在拖拽条目 1 时，拖回原位 (1, 1) 允许放下)
        Assertions.assertTrue(ScavengerGridRenderer.isRedactedPlacementValid(1, 1, 1, 2, totalCols, totalRows, 1, views));

        // 2. 测试 GridItemEntry（默认 1x1）的碰撞判定
        me.tuanzi.world.scavenger.loot.grid.GridItemEntry entry =
                new me.tuanzi.world.scavenger.loot.grid.GridItemEntry(10, 2, 2, false, new ItemStack(Items.DIAMOND), 20);
        Assertions.assertTrue(ScavengerGridRenderer.isPlacementValid(0, 0, 1, 1, totalCols, totalRows, -1, java.util.List.of(entry)));
        Assertions.assertFalse(ScavengerGridRenderer.isPlacementValid(2, 2, 1, 1, totalCols, totalRows, -1, java.util.List.of(entry)));
        Assertions.assertTrue(ScavengerGridRenderer.isPlacementValid(2, 2, 1, 1, totalCols, totalRows, 10, java.util.List.of(entry)));
    }
}
