package me.tuanzi.entity;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.LevelTickAccess;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class GlassItemFrameEntityIdSafetyTest {

    private static Unsafe unsafe;
    private static RegistryAccess registryAccess;
    private static Field blockAttachedPosField;

    @BeforeAll
    static void init() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.DIAMOND.builtInRegistryHolder().areComponentsBound()) {
            HolderLookup.Provider lookup = VanillaRegistries.createWorldLookup();
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (Unsafe) f.get(null);
        blockAttachedPosField = BlockAttachedEntity.class.getDeclaredField("pos");
        blockAttachedPosField.setAccessible(true);
    }

    private static TestLevelImpl createClientLevel() throws Exception {
        return (TestLevelImpl) unsafe.allocateInstance(TestLevelImpl.class);
    }

    public static final class TestLevelImpl extends Level {
        private TestLevelImpl() {
            super(null, null, null, null, false, 0);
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
        public void playSound(Entity except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
            // 无头测试桩：Level#soundSeedGenerator 由字段初始化器赋值，
            // Unsafe.allocateInstance 不会执行初始化器，故此处直接吞掉音效，
            // 与下方 playSeededSound 的空实现保持一致。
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
    @DisplayName("未分配实体 ID (id == 0) 的 GlassItemFrameEntity 调用 setItem 时不抛出 IllegalStateException")
    void testSetItemWithoutAssignedEntityId() throws Exception {
        TestLevelImpl level = createClientLevel();
        ResourceKey<EntityType<?>> testKey = ResourceKey.create(
                Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath("tuanzis_mod", "test_glass_item_frame")
        );
        EntityType<GlassItemFrameEntity> testType = EntityType.Builder.<GlassItemFrameEntity>of(
                GlassItemFrameEntity::new, MobCategory.MISC
        ).sized(0.5F, 0.5F).noLootTable().build(testKey);

        GlassItemFrameEntity frame = new GlassItemFrameEntity(testType, level);
        blockAttachedPosField.set(frame, BlockPos.ZERO);

        assertThrows(IllegalStateException.class, frame::getId);

        assertDoesNotThrow(() -> frame.setItem(new ItemStack(Items.DIAMOND), false));
        assertTrue(frame.getItem().is(Items.DIAMOND));
        assertTrue(frame.isInvisible());

        assertDoesNotThrow(() -> frame.setItem(ItemStack.EMPTY, false));
        assertTrue(frame.getItem().isEmpty());
        assertFalse(frame.isInvisible());
    }
}
