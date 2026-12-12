package me.tuanzi;

import me.tuanzi.block.BlockBreakerBlock;
import me.tuanzi.block.entity.BlockBreakerBlockEntity;
import me.tuanzi.block.entity.BlockBreakerPistonManager;
import me.tuanzi.init.ModBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * FIX-05 防回归单元测试：覆盖目标格双实例重建时序、一次性迁移消费、原位推离防掉落与正常破坏掉落。
 */
public class BlockBreakerPistonRegressionTest {

    private static RegistryAccess registryAccess;
    private static Unsafe unsafe;

    @BeforeAll
    static void init() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.DIAMOND_PICKAXE.builtInRegistryHolder().areComponentsBound()) {
            HolderLookup.Provider lookup = VanillaRegistries.createWorldLookup();
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (Unsafe) f.get(null);
    }

    @AfterEach
    void cleanup() {
        BlockBreakerPistonManager.clear();
    }

    private static final class RecordingLevel {
        final Level level;
        final List<ItemStack> droppedStacks = new ArrayList<>();
        final RandomSource random = RandomSource.create(42L);

        RecordingLevel() throws Exception {
            this.level = (Level) unsafe.allocateInstance(TestLevelImpl.class);
            TestLevelImpl impl = (TestLevelImpl) this.level;
            impl.droppedStacks = this.droppedStacks;
            impl.random = this.random;
        }
    }

    public static final class TestLevelImpl extends Level {
        List<ItemStack> droppedStacks;
        RandomSource random;

        private TestLevelImpl() {
            super(null, null, null, null, false, 0);
        }

        @Override
        public boolean isClientSide() {
            return false;
        }

        @Override
        public ResourceKey<Level> dimension() {
            return Level.OVERWORLD;
        }

        @Override
        public RegistryAccess registryAccess() {
            return registryAccess;
        }

        @Override
        public RandomSource getRandom() {
            return this.random;
        }

        @Override
        public void blockEntityChanged(BlockPos pos) {
        }

        @Override
        public void updateNeighbourForOutputSignal(BlockPos pos, Block block) {
        }

        @Override
        public boolean addFreshEntity(Entity entity) {
            if (entity instanceof ItemEntity itemEntity) {
                this.droppedStacks.add(itemEntity.getItem().copy());
            }
            return true;
        }

        @Override
        public void sendBlockUpdated(BlockPos pos, BlockState old, BlockState current, int updateFlags) {
        }

        @Override
        public net.minecraft.world.entity.player.Player getNearestPlayer(double x, double y, double z, double maxDistance, java.util.function.Predicate<Entity> filter) {
            return null;
        }

        @Override
        public java.util.List<? extends net.minecraft.world.entity.player.Player> players() {
            return List.of();
        }

        @Override
        public net.minecraft.world.level.chunk.ChunkSource getChunkSource() {
            return null;
        }

        @Override
        public net.minecraft.world.ticks.LevelTickAccess<Block> getBlockTicks() {
            return null;
        }

        @Override
        public net.minecraft.world.ticks.LevelTickAccess<net.minecraft.world.level.material.Fluid> getFluidTicks() {
            return null;
        }

        @Override
        public net.minecraft.world.TickRateManager tickRateManager() {
            return null;
        }

        @Override
        public void levelEvent(Entity source, int type, BlockPos pos, int data) {
        }

        @Override
        public void gameEvent(net.minecraft.core.Holder<net.minecraft.world.level.gameevent.GameEvent> event, net.minecraft.world.phys.Vec3 pos, net.minecraft.world.level.gameevent.GameEvent.Context context) {
        }

        @Override
        public void playSeededSound(Entity except, double x, double y, double z, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, net.minecraft.sounds.SoundSource source, float volume, float pitch, long seed) {
        }

        @Override
        public void playSeededSound(Entity except, Entity sourceEntity, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, net.minecraft.sounds.SoundSource source, float volume, float pitch, long seed) {
        }

        @Override
        public Entity getEntity(int id) {
            return null;
        }

        @Override
        public net.minecraft.world.level.entity.LevelEntityGetter<Entity> getEntities() {
            return null;
        }

        @Override
        public net.minecraft.world.level.saveddata.maps.MapItemSavedData getMapData(net.minecraft.world.level.saveddata.maps.MapId id) {
            return null;
        }

        @Override
        public void destroyBlockProgress(int id, BlockPos pos, int progress) {
        }

        @Override
        public net.minecraft.world.scores.Scoreboard getScoreboard() {
            return null;
        }

        @Override
        public net.minecraft.world.item.crafting.RecipeAccess recipeAccess() {
            return null;
        }

        @Override
        public net.minecraft.world.flag.FeatureFlagSet enabledFeatures() {
            return net.minecraft.world.flag.FeatureFlags.VANILLA_SET;
        }

        @Override
        public net.minecraft.world.clock.ClockManager clockManager() {
            return null;
        }

        @Override
        public net.minecraft.world.attribute.EnvironmentAttributeSystem environmentAttributes() {
            return null;
        }

        @Override
        public net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getUncachedBiome(int quartX, int quartY, int quartZ) {
            return null;
        }

        @Override
        public java.util.Collection<net.minecraft.world.entity.boss.enderdragon.EnderDragonPart> dragonParts() {
            return List.of();
        }

        @Override
        public net.minecraft.world.level.border.WorldBorder getWorldBorder() {
            return null;
        }

        @Override
        public void setRespawnData(net.minecraft.world.level.storage.LevelData.RespawnData respawnData) {
        }

        @Override
        public int getSeaLevel() {
            return 63;
        }

        @Override
        public net.minecraft.world.level.storage.LevelData.RespawnData getRespawnData() {
            return null;
        }

        @Override
        public void explode(
                Entity source,
                net.minecraft.world.damagesource.DamageSource damageSource,
                net.minecraft.world.level.ExplosionDamageCalculator damageCalculator,
                double x, double y, double z, float r, boolean fire,
                ExplosionInteraction blockInteraction,
                net.minecraft.core.particles.ParticleOptions smallExplosionParticles,
                net.minecraft.core.particles.ParticleOptions largeExplosionParticles,
                net.minecraft.util.random.WeightedList<net.minecraft.core.particles.ExplosionParticleInfo> blockParticles,
                net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> explosionSound
        ) {
        }
    }

    @Test
    @DisplayName("FIX-05: 模拟目标格首实例 setLevel -> preRemoveSideEffects(MOVING_PISTON) -> setRemoved -> 次实例 setLevel 真实时序，0 掉落且次实例完整恢复")
    void testTargetGhostFirstInstanceThenSecondInstanceLifecycle() throws Exception {
        RecordingLevel rec = new RecordingLevel();
        BlockPos sourcePos = new BlockPos(12, -60, 0);
        BlockPos targetPos = new BlockPos(13, -60, 0);
        BlockState breakerState = ModBlocks.BLOCK_BREAKER.defaultBlockState().setValue(BlockBreakerBlock.FACING, Direction.NORTH);

        // 1. 源位置破坏器装入工具与缓冲物品，并触发活塞开始移动
        BlockBreakerBlockEntity sourceBe = new BlockBreakerBlockEntity(sourcePos, breakerState);
        sourceBe.setLevel(rec.level);
        sourceBe.setItem(BlockBreakerBlockEntity.TOOL_SLOT, new ItemStack(Items.DIAMOND_PICKAXE));
        sourceBe.setItem(BlockBreakerBlockEntity.BUFFER_START, new ItemStack(Items.EMERALD_BLOCK, 16));
        sourceBe.onPistonMoveStart();
        CompoundTag savedTag = sourceBe.saveToTag();
        BlockBreakerPistonManager.recordMigration(Level.OVERWORLD, targetPos, savedTag);

        // 源位置被清除，因 isMovingByPiston == true 应 0 掉落
        sourceBe.preRemoveSideEffects(sourcePos, breakerState);
        sourceBe.setRemoved();
        Assertions.assertTrue(rec.droppedStacks.isEmpty(), "源位置推离时不应掉落任何物品");

        // 2. 模拟原版 LevelChunk.setBlockState 在目标格误创建首实例（oldState = MOVING_PISTON）
        BlockBreakerBlockEntity firstInstance = new BlockBreakerBlockEntity(targetPos, breakerState);
        firstInstance.setLevel(rec.level);
        firstInstance.preRemoveSideEffects(targetPos, Blocks.MOVING_PISTON.defaultBlockState());
        firstInstance.setRemoved();
        Assertions.assertTrue(rec.droppedStacks.isEmpty(), "目标格首实例被 MOVING_PISTON 副作用清理时绝不应掉落物品");

        // 3. 紧接着创建第二个实例，必须能准确接管并完整恢复物品，且消费后管理器清空
        BlockBreakerBlockEntity secondInstance = new BlockBreakerBlockEntity(targetPos, breakerState);
        secondInstance.setLevel(rec.level);
        Assertions.assertTrue(secondInstance.getItem(0).is(Items.DIAMOND_PICKAXE));
        Assertions.assertEquals(16, secondInstance.getItem(1).getCount());
        Assertions.assertTrue(secondInstance.getItem(1).is(Items.EMERALD_BLOCK));
        Assertions.assertFalse(BlockBreakerPistonManager.hasPendingMigration(Level.OVERWORLD, targetPos),
                "次实例恢复后迁移数据必须被一次性消费并清理");

        // 4. 若再出现第三个实例，不得重复恢复物品
        BlockBreakerBlockEntity spuriousThird = new BlockBreakerBlockEntity(targetPos, breakerState);
        spuriousThird.setLevel(rec.level);
        Assertions.assertTrue(spuriousThird.isEmpty(), "迁移数据已消费后，后续实例不得重复加载");
    }

    @Test
    @DisplayName("FIX-05: 单实例落位后立即消费迁移数据并支持同 tick 连续再次被活塞推动")
    void testSingleInstanceConsumptionAndImmediateRePushReadiness() throws Exception {
        RecordingLevel rec = new RecordingLevel();
        BlockPos posB = new BlockPos(20, 64, 20);
        BlockPos posC = new BlockPos(21, 64, 20);
        BlockState breakerState = ModBlocks.BLOCK_BREAKER.defaultBlockState();

        BlockBreakerBlockEntity prep = new BlockBreakerBlockEntity(posB, breakerState);
        prep.setLevel(rec.level);
        prep.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
        prep.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
        BlockBreakerPistonManager.recordMigration(Level.OVERWORLD, posB, prep.saveToTag());

        // 1. 目标格唯一实例落位，立即消费 posB 迁移记录
        BlockBreakerBlockEntity landedAtB = new BlockBreakerBlockEntity(posB, breakerState);
        landedAtB.setLevel(rec.level);
        Assertions.assertFalse(BlockBreakerPistonManager.hasPendingMigration(Level.OVERWORLD, posB));
        Assertions.assertFalse(landedAtB.isMovingByPiston());
        Assertions.assertTrue(landedAtB.getItem(0).is(Items.DIAMOND_PICKAXE));
        Assertions.assertEquals(64, landedAtB.getItem(1).getCount());

        // 2. 同 tick 立即再次被第二只活塞推往 posC，必须无残留干扰并完整迁移全部物品
        landedAtB.onPistonMoveStart();
        BlockBreakerPistonManager.recordMigration(Level.OVERWORLD, posC, landedAtB.saveToTag());
        landedAtB.preRemoveSideEffects(posB, breakerState);
        landedAtB.setRemoved();
        Assertions.assertTrue(rec.droppedStacks.isEmpty(), "连续推离时原位绝不应掉落物品");

        BlockBreakerBlockEntity landedAtC = new BlockBreakerBlockEntity(posC, breakerState);
        landedAtC.setLevel(rec.level);
        Assertions.assertTrue(landedAtC.getItem(0).is(Items.DIAMOND_PICKAXE));
        Assertions.assertEquals(64, landedAtC.getItem(1).getCount());
        Assertions.assertFalse(BlockBreakerPistonManager.hasPendingMigration(Level.OVERWORLD, posC));
    }

    @Test
    @DisplayName("FIX-05: BlockBreakerPistonManager.consumeMigration 具有严格原子一次性消费与 clear 清理语义")
    void testMigrationManagerAtomicConsumptionAndClear() {
        BlockPos pos = new BlockPos(100, 64, -100);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("ContinuousMode", true);

        BlockBreakerPistonManager.recordMigration(Level.OVERWORLD, pos, tag);
        Assertions.assertTrue(BlockBreakerPistonManager.hasPendingMigration(Level.OVERWORLD, pos));

        CompoundTag first = BlockBreakerPistonManager.consumeMigration(Level.OVERWORLD, pos);
        Assertions.assertNotNull(first);
        Assertions.assertTrue(first.getBooleanOr("ContinuousMode", false));
        Assertions.assertFalse(BlockBreakerPistonManager.hasPendingMigration(Level.OVERWORLD, pos));
        Assertions.assertNull(BlockBreakerPistonManager.consumeMigration(Level.OVERWORLD, pos));

        BlockBreakerPistonManager.recordMigration(Level.NETHER, pos, tag);
        BlockBreakerPistonManager.clear();
        Assertions.assertFalse(BlockBreakerPistonManager.hasPendingMigration(Level.NETHER, pos));
    }
}
