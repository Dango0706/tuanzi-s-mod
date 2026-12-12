package me.tuanzi;

import io.netty.buffer.Unpooled;
import me.tuanzi.init.ModItems;
import me.tuanzi.item.CreativeCoreItem;
import me.tuanzi.block.entity.BlueprintCannonBlockEntity;
import me.tuanzi.network.CreativeCoreConfigPacket;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class CreativeCoreTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModItems.initialize();

        net.minecraft.core.component.DataComponentMap defaultMap = net.minecraft.core.component.DataComponentMap.builder()
            .set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64)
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
    @DisplayName("测试创造核心物品注册有效性与属性")
    void testCreativeCoreItem() {
        Assertions.assertNotNull(ModItems.CREATIVE_CORE, "创造核心必须已注册");
        Identifier id = BuiltInRegistries.ITEM.getKey(ModItems.CREATIVE_CORE);
        Assertions.assertEquals("tuanzis_mod", id.getNamespace());
        Assertions.assertEquals("creative_core", id.getPath());
    }

    @Test
    @DisplayName("测试容器源中创造核心判定逻辑")
    void testCreativeCoreDetectionInSources() {
        // 构建模拟容器
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(0, new ItemStack(Items.STONE, 64));
        chest.setItem(1, new ItemStack(ModItems.CREATIVE_CORE, 1));

        // 验证普通容器中包含创造核心
        boolean found = false;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty() && stack.is(ModItems.CREATIVE_CORE)) {
                found = true;
                break;
            }
        }
        Assertions.assertTrue(found, "应能在箱子容器中识别到创造核心");
    }

    @Test
    @DisplayName("测试蓝图大炮识别并扣除箱子内黄金口袋中的材料")
    void testGoldenPocketInChest() {
        // 1. 创建黄金口袋，内部装有 32 个橡木原木
        net.minecraft.core.NonNullList<ItemStack> pocketItems = net.minecraft.core.NonNullList.withSize(me.tuanzi.world.inventory.GoldenPocketMenu.CONTAINER_SIZE, ItemStack.EMPTY);
        pocketItems.set(5, new ItemStack(Items.OAK_LOG, 32));
        ItemStack goldenPocket = new ItemStack(ModItems.GOLDEN_POCKET);
        goldenPocket.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(pocketItems));

        // 2. 创建普通箱子，放入黄金口袋
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(0, goldenPocket);

        // 3. 构建 ContainerSource 层次结构
        BlueprintCannonBlockEntity.ContainerSource pocketSource = new BlueprintCannonBlockEntity.ContainerSource(chest, 0, goldenPocket, null);

        SimpleContainer virtualContainer = new SimpleContainer(me.tuanzi.world.inventory.GoldenPocketMenu.CONTAINER_SIZE);
        net.minecraft.world.item.component.ItemContainerContents contents = goldenPocket.get(net.minecraft.core.component.DataComponents.CONTAINER);
        Assertions.assertNotNull(contents);
        contents.copyInto(virtualContainer.getItems());

        BlueprintCannonBlockEntity.ContainerSource itemSource = new BlueprintCannonBlockEntity.ContainerSource(virtualContainer, 5, null, pocketSource);

        // 4. 验证能读取到材料
        ItemStack foundStack = itemSource.container.getItem(itemSource.slot);
        Assertions.assertEquals(Items.OAK_LOG, foundStack.getItem());
        Assertions.assertEquals(32, foundStack.getCount());

        // 5. 模拟大炮建造扣除 1 个物品并 markChanged()
        foundStack.shrink(1);
        itemSource.markChanged();

        // 6. 验证已成功序列化回箱子里的黄金口袋组件中
        net.minecraft.world.item.component.ItemContainerContents updatedContents = goldenPocket.get(net.minecraft.core.component.DataComponents.CONTAINER);
        Assertions.assertNotNull(updatedContents);
        net.minecraft.core.NonNullList<ItemStack> updatedList = net.minecraft.core.NonNullList.withSize(me.tuanzi.world.inventory.GoldenPocketMenu.CONTAINER_SIZE, ItemStack.EMPTY);
        updatedContents.copyInto(updatedList);
        Assertions.assertEquals(31, updatedList.get(5).getCount(), "扣料后黄金口袋内的原木数量应变为 31");
    }

    @Test
    @DisplayName("测试创造核心默认射速、NBT写入读取与边界Clamp")
    void testCreativeCoreSpeedConfigAndClamp() {
        ItemStack stack = new ItemStack(ModItems.CREATIVE_CORE);
        Assertions.assertEquals(CreativeCoreItem.DEFAULT_INTERVAL_TICKS, CreativeCoreItem.getIntervalTicks(stack));
        Assertions.assertEquals(CreativeCoreItem.DEFAULT_SHOTS_PER_CYCLE, CreativeCoreItem.getShotsPerCycle(stack));

        CreativeCoreItem.setCannonSpeed(stack, 2, 8);
        Assertions.assertEquals(2, CreativeCoreItem.getIntervalTicks(stack));
        Assertions.assertEquals(8, CreativeCoreItem.getShotsPerCycle(stack));

        // 越界下限与上限测试
        CreativeCoreItem.setCannonSpeed(stack, 0, -5);
        Assertions.assertEquals(CreativeCoreItem.MIN_INTERVAL_TICKS, CreativeCoreItem.getIntervalTicks(stack));
        Assertions.assertEquals(CreativeCoreItem.MIN_SHOTS_PER_CYCLE, CreativeCoreItem.getShotsPerCycle(stack));

        CreativeCoreItem.setCannonSpeed(stack, 9999, 100);
        Assertions.assertEquals(CreativeCoreItem.MAX_INTERVAL_TICKS, CreativeCoreItem.getIntervalTicks(stack));
        Assertions.assertEquals(CreativeCoreItem.MAX_SHOTS_PER_CYCLE, CreativeCoreItem.getShotsPerCycle(stack));
    }

    @Test
    @DisplayName("测试创造核心射速配置网络包编解码")
    void testCreativeCoreConfigPacketCodec() {
        CreativeCoreConfigPacket original = new CreativeCoreConfigPacket(12, 16, false);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CreativeCoreConfigPacket.CODEC.encode(buf, original);
        CreativeCoreConfigPacket decoded = CreativeCoreConfigPacket.CODEC.decode(buf);

        Assertions.assertEquals(12, decoded.intervalTicks());
        Assertions.assertEquals(16, decoded.shotsPerCycle());
        Assertions.assertFalse(decoded.isMainHand());
    }
}
