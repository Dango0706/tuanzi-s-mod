package me.tuanzi.client;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.LevelTickAccess;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class EcholocationClientTrackerTest {

    private static Unsafe unsafe;
    private static RegistryAccess registryAccess;
    private static Field entityLevelField;
    private static Field entityUuidField;

    @BeforeAll
    static void init() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (Unsafe) f.get(null);
        entityLevelField = Entity.class.getDeclaredField("level");
        entityLevelField.setAccessible(true);
        entityUuidField = Entity.class.getDeclaredField("uuid");
        entityUuidField.setAccessible(true);
    }

    @AfterEach
    void cleanup() {
        EcholocationClientTracker.clear();
    }

    private static TestLevelImpl createLevel(long gameTime) throws Exception {
        TestLevelImpl level = (TestLevelImpl) unsafe.allocateInstance(TestLevelImpl.class);
        level.gameTime = gameTime;
        return level;
    }

    private static DummyEntity createUnassignedIdEntity(Level level, UUID uuid) throws Exception {
        DummyEntity entity = (DummyEntity) unsafe.allocateInstance(DummyEntity.class);
        entityLevelField.set(entity, level);
        entityUuidField.set(entity, uuid);
        return entity;
    }

    public static final class DummyEntity extends Entity {
        private DummyEntity() {
            super(EntityTypes.PIG, null);
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            return false;
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
        }
    }

    public static final class TestLevelImpl extends Level {
        long gameTime;

        private TestLevelImpl() {
            super(null, null, null, null, false, 0);
        }

        @Override
        public long getGameTime() {
            return this.gameTime;
        }

        @Override
        public boolean isClientSide() {
            return true;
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
        public void blockEntityChanged(BlockPos pos) {
        }

        @Override
        public void updateNeighbourForOutputSignal(BlockPos pos, Block block) {
        }

        @Override
        public void sendBlockUpdated(BlockPos pos, BlockState old, BlockState current, int updateFlags) {
        }

        @Override
        public Player getNearestPlayer(double x, double y, double z, double maxDistance, Predicate<Entity> filter) {
            return null;
        }

        @Override
        public List<? extends Player> players() {
            return List.of();
        }

        @Override
        public ChunkSource getChunkSource() {
            return null;
        }

        @Override
        public LevelTickAccess<Block> getBlockTicks() {
            return null;
        }

        @Override
        public LevelTickAccess<Fluid> getFluidTicks() {
            return null;
        }

        @Override
        public TickRateManager tickRateManager() {
            return null;
        }

        @Override
        public void levelEvent(Entity source, int type, BlockPos pos, int data) {
        }

        @Override
        public void gameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {
        }

        @Override
        public void playSeededSound(Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
        }

        @Override
        public void playSeededSound(Entity except, Entity sourceEntity, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
        }

        @Override
        public Entity getEntity(int id) {
            return null;
        }

        @Override
        public LevelEntityGetter<Entity> getEntities() {
            return null;
        }

        @Override
        public MapItemSavedData getMapData(MapId id) {
            return null;
        }

        @Override
        public void destroyBlockProgress(int id, BlockPos pos, int progress) {
        }

        @Override
        public Scoreboard getScoreboard() {
            return null;
        }

        @Override
        public RecipeAccess recipeAccess() {
            return null;
        }

        @Override
        public FeatureFlagSet enabledFeatures() {
            return FeatureFlags.VANILLA_SET;
        }

        @Override
        public ClockManager clockManager() {
            return null;
        }

        @Override
        public EnvironmentAttributeSystem environmentAttributes() {
            return null;
        }

        @Override
        public Holder<Biome> getUncachedBiome(int quartX, int quartY, int quartZ) {
            return null;
        }

        @Override
        public Collection<net.minecraft.world.entity.boss.enderdragon.EnderDragonPart> dragonParts() {
            return List.of();
        }

        @Override
        public WorldBorder getWorldBorder() {
            return null;
        }

        @Override
        public void setRespawnData(LevelData.RespawnData respawnData) {
        }

        @Override
        public int getSeaLevel() {
            return 63;
        }

        @Override
        public LevelData.RespawnData getRespawnData() {
            return null;
        }

        @Override
        public void explode(
                Entity source,
                DamageSource damageSource,
                ExplosionDamageCalculator damageCalculator,
                double x, double y, double z, float r, boolean fire,
                ExplosionInteraction blockInteraction,
                ParticleOptions smallExplosionParticles,
                ParticleOptions largeExplosionParticles,
                WeightedList<ExplosionParticleInfo> blockParticles,
                Holder<SoundEvent> explosionSound
        ) {
        }

        @Override
        public String toString() {
            return "TestLevelImpl";
        }
    }

    @Test
    @DisplayName("未分配实体 ID (id == 0) 调用 getId() 确实抛异常，但 isGlowing 在空集合与非空集合下均安全返回 false")
    void testUnassignedEntityIdDoesNotThrowInIsGlowing() throws Exception {
        TestLevelImpl level = createLevel(100L);
        DummyEntity unassignedEntity = createUnassignedIdEntity(level, UUID.randomUUID());

        // 确认真实复现 MC 26.3 id == 0 触发 IllegalStateException 的前置条件
        assertThrows(IllegalStateException.class, unassignedEntity::getId);

        // 1. 空集合快路径场景
        assertFalse(EcholocationClientTracker.isGlowing(unassignedEntity));

        // 2. 非空集合场景（激活回声定位脉冲后存在其他高亮实体时）
        EcholocationClientTracker.markGlowing(UUID.randomUUID(), 200L);
        assertFalse(EcholocationClientTracker.isGlowing(unassignedEntity));
    }

    @Test
    @DisplayName("基于 UUID 的回声定位高亮命中与过期清理校验")
    void testUuidGlowHitAndExpirationCleanup() throws Exception {
        TestLevelImpl level = createLevel(100L);
        UUID targetUuid = UUID.randomUUID();
        DummyEntity targetEntity = createUnassignedIdEntity(level, targetUuid);

        EcholocationClientTracker.markGlowing(targetUuid, 150L);
        assertTrue(EcholocationClientTracker.isGlowing(targetEntity));

        level.gameTime = 150L;
        assertTrue(EcholocationClientTracker.isGlowing(targetEntity));

        // 过期后返回 false 并清除记录
        level.gameTime = 151L;
        assertFalse(EcholocationClientTracker.isGlowing(targetEntity));

        // 确认已从 Map 中移除，即使将时间回调也不再命中
        level.gameTime = 100L;
        assertFalse(EcholocationClientTracker.isGlowing(targetEntity));
    }

    @Test
    @DisplayName("null 实体、null level 与 null uuid 边界保护")
    void testNullSafety() throws Exception {
        EcholocationClientTracker.markGlowing(UUID.randomUUID(), 500L);
        assertFalse(EcholocationClientTracker.isGlowing(null));

        DummyEntity nullLevelEntity = createUnassignedIdEntity(null, UUID.randomUUID());
        assertFalse(EcholocationClientTracker.isGlowing(nullLevelEntity));

        TestLevelImpl level = createLevel(100L);
        DummyEntity nullUuidEntity = createUnassignedIdEntity(level, null);
        assertFalse(EcholocationClientTracker.isGlowing(nullUuidEntity));
    }
}
