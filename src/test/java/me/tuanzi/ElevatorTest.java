package me.tuanzi;

import me.tuanzi.block.ElevatorBlock;
import me.tuanzi.block.entity.ElevatorBlockEntity;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.world.elevator.ElevatorManager;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ElevatorTest {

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
    @DisplayName("测试 16 种颜色电梯全部注册且硬度为 4、需镐子挖掘")
    void testAllSixteenColorsAndProperties() {
        assertEquals(16, ModBlocks.ELEVATORS.size());
        assertEquals(16, ModBlocks.ELEVATORS_BY_COLOR.size());

        for (DyeColor color : DyeColor.values()) {
            Block block = ModBlocks.ELEVATORS_BY_COLOR.get(color);
            assertNotNull(block, "缺少颜色电梯: " + color);
            assertInstanceOf(ElevatorBlock.class, block);
            ElevatorBlock elevator = (ElevatorBlock) block;
            assertEquals(color, elevator.getColor());
            assertEquals(4.0f, block.defaultDestroyTime(), 1e-5f, "电梯硬度应为 4.0");
            assertTrue(block.defaultBlockState().requiresCorrectToolForDrops(), "电梯应需要正确工具(镐子)挖掘掉落");
            assertFalse(block.defaultBlockState().getValue(ElevatorBlock.DISGUISED));
            assertEquals(RenderShape.MODEL, block.defaultBlockState().getRenderShape());
            assertEquals(RenderShape.INVISIBLE, block.defaultBlockState().setValue(ElevatorBlock.DISGUISED, true).getRenderShape());
        }
    }

    @Test
    @DisplayName("测试 1 秒（20 ticks）传送冷却边界判定")
    void testCooldownBoundary() {
        assertFalse(ElevatorManager.isCooldownActive(-1L, 0L));
        assertFalse(ElevatorManager.isCooldownActive(-1L, 100L));

        long lastTick = 100L;
        assertTrue(ElevatorManager.isCooldownActive(lastTick, 100L));
        assertTrue(ElevatorManager.isCooldownActive(lastTick, 101L));
        assertTrue(ElevatorManager.isCooldownActive(lastTick, 119L));
        assertFalse(ElevatorManager.isCooldownActive(lastTick, 120L));
        assertFalse(ElevatorManager.isCooldownActive(lastTick, 200L));
    }

    @Test
    @DisplayName("测试同色垂直搜寻、异色隔离与阻挡跳过逻辑")
    void testVerticalSearchSameColorAndObstructionSkipping() {
        StubBlockGetter world = new StubBlockGetter();
        Block white = ModBlocks.ELEVATORS_BY_COLOR.get(DyeColor.WHITE);
        Block red = ModBlocks.ELEVATORS_BY_COLOR.get(DyeColor.RED);

        // y=0: 白电梯（起点）
        // y=4: 红电梯（异色干扰）
        // y=8: 白电梯（上方 y=9 被石头阻挡 -> 应跳过）
        // y=12: 白电梯（上方 y=14 被石头阻挡，y=13 空 -> 2格头顶空间不足 -> 应跳过）
        // y=18: 白电梯（上方 y=19, y=20 均为空 -> 应命中）
        world.set(0, 0, 0, white.defaultBlockState());
        world.set(0, 4, 0, red.defaultBlockState());
        world.set(0, 8, 0, white.defaultBlockState());
        world.set(0, 9, 0, Blocks.STONE.defaultBlockState());
        world.set(0, 12, 0, white.defaultBlockState());
        world.set(0, 14, 0, Blocks.STONE.defaultBlockState());
        world.set(0, 18, 0, white.defaultBlockState());

        BlockPos origin = new BlockPos(0, 0, 0);
        BlockPos upHit = ElevatorManager.findTargetElevator(world, origin, DyeColor.WHITE, 1, -64, 319, CollisionContext.empty());
        assertEquals(new BlockPos(0, 18, 0), upHit, "向上搜寻应跳过异色及头顶不足2格的同色电梯");

        // 从 y=18 向下搜寻，应跳过 y=12 与 y=8 及红电梯，直达 y=0
        BlockPos downHit = ElevatorManager.findTargetElevator(world, new BlockPos(0, 18, 0), DyeColor.WHITE, -1, -64, 319, CollisionContext.empty());
        assertEquals(origin, downHit, "向下搜寻应跳过被阻挡与异色电梯直达底层");

        // 从 y=4 红电梯向上搜寻红色电梯，应找不到返回 null
        BlockPos redUp = ElevatorManager.findTargetElevator(world, new BlockPos(0, 4, 0), DyeColor.RED, 1, -64, 319, CollisionContext.empty());
        assertNull(redUp);
    }

    @Test
    @DisplayName("测试方块实体伪装过滤空气与电梯自身")
    void testBlockEntityDisguiseSanitization() {
        Block white = ModBlocks.WHITE_ELEVATOR;
        ElevatorBlockEntity be = new ElevatorBlockEntity(BlockPos.ZERO, white.defaultBlockState());
        assertFalse(be.hasDisguise());

        be.setDisguiseState(Blocks.STONE.defaultBlockState());
        assertTrue(be.hasDisguise());
        assertEquals(Blocks.STONE.defaultBlockState(), be.getDisguiseState());

        // 尝试设置电梯自身或空气应被拒绝（转为清除伪装）
        be.setDisguiseState(ModBlocks.ELEVATORS_BY_COLOR.get(DyeColor.RED).defaultBlockState());
        assertFalse(be.hasDisguise());
        assertNull(be.getDisguiseState());

        be.setDisguiseState(Blocks.OAK_STAIRS.defaultBlockState());
        assertTrue(be.hasDisguise());
        be.clearDisguise();
        assertFalse(be.hasDisguise());
    }

    private static final class StubBlockGetter implements BlockGetter {
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();

        void set(int x, int y, int z, BlockState state) {
            this.blocks.put(new BlockPos(x, y, z), state);
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }
}
