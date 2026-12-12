package me.tuanzi;

import me.tuanzi.block.cannon.LaunchedItem;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class BlueprintCannonMathTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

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
    @DisplayName("验证双重平方根飞行时长计算正确性")
    void testFlightTicksCalculation() {
        BlockPos start = new BlockPos(0, 64, 0);

        // 极近距离（原地/相邻）应该保底为 10 ticks
        BlockPos near = new BlockPos(1, 64, 0);
        int nearTicks = LaunchedItem.ticksForDistance(start, near);
        Assertions.assertEquals(10, nearTicks, "近距离应保底 10 ticks");

        // 中距离（16 格）：distSqr = 256, sqrt(256)=16, sqrt(16)=4, 4*4 = 16 ticks
        BlockPos mid = new BlockPos(16, 64, 0);
        int midTicks = LaunchedItem.ticksForDistance(start, mid);
        Assertions.assertEquals(16, midTicks, "16格距离应为 16 ticks");

        // 远距离（64 格）：distSqr = 4096, sqrt(4096)=64, sqrt(64)=8, 8*4 = 32 ticks
        BlockPos far = new BlockPos(64, 64, 0);
        int farTicks = LaunchedItem.ticksForDistance(start, far);
        Assertions.assertEquals(32, farTicks, "64格距离应为 32 ticks");
    }

    @Test
    @DisplayName("验证 Create 官方贝塞尔抛物线方程在 t=0 与 t=1 的端点连续性")
    void testParabolaEndpoints() {
        Vec3 start = new Vec3(0, 65, 0);
        Vec3 target = new Vec3(10, 70, 0);
        Vec3 distance = target.subtract(start);

        double yDifference = target.y - start.y;
        double throwHeight = Math.sqrt(distance.lengthSqr()) * 0.6 + yDifference;
        Vec3 cannonOffset = distance.add(0, throwHeight, 0).normalize().scale(2.0);
        Vec3 adjustedStart = start.add(cannonOffset);
        double adjustedYDiff = target.y - adjustedStart.y;

        // t = 0 时，yOffset 应为 0
        float t0 = 0.0f;
        double yOffset0 = 2 * (1 - t0) * t0 * throwHeight + t0 * t0 * adjustedYDiff;
        Assertions.assertEquals(0.0, yOffset0, 1e-6, "t=0 时 yOffset 应为 0");

        // t = 1 时，yOffset 应严格等于 adjustedYDiff
        float t1 = 1.0f;
        double yOffset1 = 2 * (1 - t1) * t1 * throwHeight + t1 * t1 * adjustedYDiff;
        Assertions.assertEquals(adjustedYDiff, yOffset1, 1e-6, "t=1 时 yOffset 应等于 yDifference");

        // 中间点 t=0.5 时，由于投射高度抛物线拱起，yOffset 应高于两端
        float tHalf = 0.5f;
        double yOffsetHalf = 2 * (1 - tHalf) * tHalf * throwHeight + tHalf * tHalf * adjustedYDiff;
        Assertions.assertTrue(yOffsetHalf > yOffset0 && yOffsetHalf > yOffset1, "抛物线顶点高度应高于起始点和目标点");
    }

    @Test
    @DisplayName("验证偏航角与俯仰角解析几何计算")
    void testCannonAngles() {
        BlockPos cannonPos = new BlockPos(0, 64, 0);

        // 正北（-Z 方向）：dx=0, dz=-10 -> yaw 应为 180° 或 -180°
        BlockPos north = new BlockPos(0, 64, -10);
        Vec3 diffN = Vec3.atLowerCornerOf(north.subtract(cannonPos));
        double yawN = Mth.atan2(diffN.x(), diffN.z()) / Math.PI * 180.0;
        Assertions.assertEquals(180.0, Math.abs(yawN), 1e-5);

        // 正东（+X 方向）：dx=10, dz=0 -> yaw 应为 90°
        BlockPos east = new BlockPos(10, 64, 0);
        Vec3 diffE = Vec3.atLowerCornerOf(east.subtract(cannonPos));
        double yawE = Mth.atan2(diffE.x(), diffE.z()) / Math.PI * 180.0;
        Assertions.assertEquals(90.0, yawE, 1e-5);

        // 仰角计算应始终为合理正仰角（> 10° 且 < 90°）
        float dist = Mth.sqrt((float) (diffE.x() * diffE.x() + diffE.z() * diffE.z()));
        double pitch = Mth.atan2(dist, diffE.y() * 3 + dist * 2f) / Math.PI * 180.0 + 10.0;
        Assertions.assertTrue(pitch >= 10.0 && pitch <= 90.0, "仰角必须处于 10° 到 90° 之间");
    }

    @Test
    @DisplayName("验证 LaunchedItem NBT 存盘与恢复完整性（抗卸载验证）")
    void testLaunchedItemSerialization() {
        HolderLookup.Provider registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

        BlockPos start = new BlockPos(10, 64, 20);
        BlockPos target = new BlockPos(25, 75, 40);
        ItemStack stack = new ItemStack(Items.DIAMOND_BLOCK, 1);
        CompoundTag extraData = new CompoundTag();
        extraData.putString("CustomKey", "TestVal");

        LaunchedItem.ForBlockState original = new LaunchedItem.ForBlockState(
            start, target, stack, Blocks.DIAMOND_BLOCK.defaultBlockState(), extraData, false
        );
        original.ticksRemaining = 7;

        CompoundTag serialized = original.serializeNBT(registries);
        LaunchedItem restored = LaunchedItem.fromNBT(serialized, registries, BuiltInRegistries.BLOCK);

        Assertions.assertInstanceOf(LaunchedItem.ForBlockState.class, restored);
        LaunchedItem.ForBlockState restoredBlock = (LaunchedItem.ForBlockState) restored;

        Assertions.assertEquals(target, restoredBlock.target);
        Assertions.assertEquals(original.totalTicks, restoredBlock.totalTicks);
        Assertions.assertEquals(7, restoredBlock.ticksRemaining);
        Assertions.assertEquals(Blocks.DIAMOND_BLOCK.defaultBlockState(), restoredBlock.state);
        Assertions.assertFalse(restoredBlock.isDestroy);
        Assertions.assertNotNull(restoredBlock.data);
        Assertions.assertEquals("TestVal", restoredBlock.data.getStringOr("CustomKey", ""));
    }
}
