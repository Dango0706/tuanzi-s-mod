package me.tuanzi.block.entity;

import me.tuanzi.entity.StationVillager;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.mixin.VillagerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
import java.util.function.Predicate;

public class SoulMerchantStationBlockEntity extends BlockEntity {
    public static final int RESTOCK_INTERVAL = 8000;
    public static final int JOB_SITE_SYNC_INTERVAL = 20;

    private CompoundTag storedVillagerNbt = null;
    private Villager cachedVillager = null;
    private long lastRestockCheckDay = -1L;
    private int restockTimer = 0;
    private java.util.UUID villagerUuid = null;
    private float villagerYaw = 0.0f;

    public SoulMerchantStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SOUL_MERCHANT_STATION_BLOCK_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SoulMerchantStationBlockEntity be) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;

        if (be.hasVillager()) {
            Villager villager = null;
            if (be.villagerUuid != null) {
                net.minecraft.world.entity.Entity entity = serverLevel.getEntity(be.villagerUuid);
                if (entity instanceof Villager v) {
                    villager = v;
                }
            }

            // 1. 如果世界实体没找到（服务器重启、区块重载、意外被清理），我们重新在世界里 spawn 并绑定它！
            if (villager == null) {
                villager = new me.tuanzi.entity.StationVillager(net.minecraft.world.entity.EntityTypes.VILLAGER, serverLevel);
                if (be.storedVillagerNbt != null && !be.storedVillagerNbt.isEmpty()) {
                    net.minecraft.util.ProblemReporter reporter = net.minecraft.util.ProblemReporter.DISCARDING;
                    net.minecraft.world.level.storage.ValueInput tagValueInput =
                            net.minecraft.world.level.storage.TagValueInput.create(reporter, serverLevel.registryAccess(), be.storedVillagerNbt);
                    villager.load(tagValueInput);
                }

                // 设为 0.25 缩小比例，无 AI，无敌，静音，浮空于平台中央
                villager.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(0.25);
                villager.setNoAi(true);
                villager.setPermanentlyInvulnerable(true);
                villager.setSilent(true);
                villager.snapTo(pos.getX() + 0.5, pos.getY() + 0.33, pos.getZ() + 0.5, be.villagerYaw, 0.0f);
                villager.setYRot(be.villagerYaw);
                villager.setYHeadRot(be.villagerYaw);
                villager.setYBodyRot(be.villagerYaw);

                serverLevel.addFreshEntity(villager);
                be.villagerUuid = villager.getUUID();
                be.setChanged();
            }

            // 2. 稳态漂移守卫：仅当坐标、朝向、速度或属性发生偏离时才重设，避免每 tick 重复触发同步包与位置重算
            if (villager != null) {
                double targetX = pos.getX() + 0.5;
                double targetY = pos.getY() + 0.33;
                double targetZ = pos.getZ() + 0.5;
                if (Math.abs(villager.getX() - targetX) > 1.0e-4
                        || Math.abs(villager.getY() - targetY) > 1.0e-4
                        || Math.abs(villager.getZ() - targetZ) > 1.0e-4
                        || Math.abs(villager.getYRot() - be.villagerYaw) > 0.01f
                        || Math.abs(villager.getXRot()) > 0.01f) {
                    villager.snapTo(targetX, targetY, targetZ, be.villagerYaw, 0.0f);
                }
                if (Math.abs(villager.getYHeadRot() - be.villagerYaw) > 0.01f) {
                    villager.setYHeadRot(be.villagerYaw);
                }
                if (Math.abs(villager.yBodyRot - be.villagerYaw) > 0.01f) {
                    villager.setYBodyRot(be.villagerYaw);
                }
                if (villager.getDeltaMovement().lengthSqr() > 1.0e-8) {
                    villager.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                }
                if (!villager.isNoAi()) {
                    villager.setNoAi(true);
                }
                if (!villager.isPermanentlyInvulnerable()) {
                    villager.setPermanentlyInvulnerable(true);
                }
                if (!villager.isSilent()) {
                    villager.setSilent(true);
                }
                var scaleAttr = villager.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                if (scaleAttr != null && Math.abs(scaleAttr.getBaseValue() - 0.25) > 1.0e-4) {
                    scaleAttr.setBaseValue(0.25);
                }

                be.cachedVillager = villager; // 让 getOrCreateVillager 始终关联此活体实体，支持右键直接打开交易
            }

            // 3. 同步原本的交易升级和刷新逻辑
            if (villager != null) {
                // 同步玩家交互完成后的粒子效果和声望
                Player lastTraded = ((VillagerAccessor) villager).getLastTradedPlayer();
                if (lastTraded != null) {
                    serverLevel.onReputationEvent(net.minecraft.world.entity.ai.village.ReputationEventType.TRADE, lastTraded, villager);
                    serverLevel.broadcastEntityEvent(villager, (byte) 14); // 绿粒子效果
                    ((VillagerAccessor) villager).setLastTradedPlayer(null);
                    be.syncVillagerToNbt();
                    be.setChanged();
                }

                // 定期校验并主动独占相邻工作站，同时自愈存量 POTENTIAL_JOB_SITE
                if (be.restockTimer % JOB_SITE_SYNC_INTERVAL == 0) {
                    be.ensureBoundJobSite(serverLevel, villager);
                }

                // 方块实体自身 Tick 计时刷新交易锁定，每 8000 ticks (8小时游戏时间) 补货一次
                be.restockTimer++;
                if (be.restockTimer >= RESTOCK_INTERVAL) {
                    me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站已持续运行 8000 ticks (8小时游戏时间)，触发补货。");
                    be.restockTimer = 0;
                    be.tryRestock(serverLevel);
                    be.setChanged();
                }
            }
        } else {
            // 如果没有村民数据但是世界上还存留有实体，我们将其 discard 安全丢弃，防止遗落僵尸村民
            if (be.villagerUuid != null) {
                net.minecraft.world.entity.Entity entity = serverLevel.getEntity(be.villagerUuid);
                if (entity != null) {
                    entity.discard();
                }
                be.villagerUuid = null;
                be.setChanged();
            }
        }
    }

    public boolean hasVillager() {
        return this.storedVillagerNbt != null && !this.storedVillagerNbt.isEmpty();
    }

    public Villager getOrCreateVillager() {
        if ((this.cachedVillager == null || this.cachedVillager.isRemoved() || !this.cachedVillager.isAlive())
                && this.storedVillagerNbt != null && !this.storedVillagerNbt.isEmpty()) {
            if (this.level instanceof ServerLevel serverLevel) {
                recreateVillager(serverLevel);
            }
        }
        return this.cachedVillager;
    }

    private void recreateVillager(ServerLevel serverLevel) {
        if (this.villagerUuid != null) {
            net.minecraft.world.entity.Entity entity = serverLevel.getEntity(this.villagerUuid);
            if (entity instanceof Villager v) {
                this.cachedVillager = v;
                return;
            }
        }

        this.cachedVillager = new StationVillager(net.minecraft.world.entity.EntityTypes.VILLAGER, serverLevel);
        if (this.cachedVillager != null) {
            net.minecraft.util.ProblemReporter reporter = net.minecraft.util.ProblemReporter.DISCARDING;
            net.minecraft.world.level.storage.ValueInput tagValueInput =
                    net.minecraft.world.level.storage.TagValueInput.create(reporter, serverLevel.registryAccess(), this.storedVillagerNbt);
            this.cachedVillager.load(tagValueInput);

            // 确保属性
            this.cachedVillager.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(0.25);
            this.cachedVillager.setNoAi(true);
            this.cachedVillager.setPermanentlyInvulnerable(true);
            this.cachedVillager.setSilent(true);
            this.cachedVillager.snapTo(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.33, this.worldPosition.getZ() + 0.5, this.villagerYaw, 0.0f);
            this.cachedVillager.setYRot(this.villagerYaw);
            this.cachedVillager.setYHeadRot(this.villagerYaw);
            this.cachedVillager.setYBodyRot(this.villagerYaw);
        }
    }

    public void importVillager(CompoundTag villagerTag) {
        this.storedVillagerNbt = villagerTag.copy();
        this.cachedVillager = null;
        this.villagerUuid = null; // 触发在 serverTick 中自动 spawn 村民实体
        this.villagerYaw = 0.0f;
        this.setChanged();
    }

    public CompoundTag exportVillager() {
        if (this.level instanceof ServerLevel serverLevel && this.hasVillager()) {
            Villager villager = this.getOrCreateVillager();
            if (villager != null) {
                this.releaseBoundJobSite(serverLevel, villager);
            }
        }
        syncVillagerToNbt();
        CompoundTag result = this.storedVillagerNbt != null ? this.storedVillagerNbt.copy() : new CompoundTag();

        // 安全将缩小版世界实体移除
        if (this.villagerUuid != null && this.level instanceof ServerLevel serverLevel) {
            net.minecraft.world.entity.Entity entity = serverLevel.getEntity(this.villagerUuid);
            if (entity != null) {
                entity.discard();
            }
        }

        this.storedVillagerNbt = null;
        this.cachedVillager = null;
        this.villagerUuid = null;
        this.setChanged();
        return result;
    }

    public void renameVillager(Component name) {
        Villager villager = this.getOrCreateVillager();
        if (villager != null) {
            villager.setCustomName(name);
            syncVillagerToNbt();
            this.setChanged();
        }
    }

    public void syncVillagerToNbt() {
        if (this.cachedVillager != null && this.level instanceof ServerLevel serverLevel) {
            net.minecraft.util.ProblemReporter reporter = net.minecraft.util.ProblemReporter.DISCARDING;
            net.minecraft.world.level.storage.TagValueOutput tagValueOutput =
                    net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter, serverLevel.registryAccess());
            this.cachedVillager.save(tagValueOutput);
            this.storedVillagerNbt = tagValueOutput.buildResult();
        }
    }

    public void openTradingScreen(Player player) {
        Villager villager = this.getOrCreateVillager();
        if (villager != null) {
            // 折扣注入
            ((VillagerAccessor) villager).invokeUpdateSpecialPrices(player);
            // 绑定交互玩家并直接打开原生村民交易界面！
            villager.setTradingPlayer(player);
            villager.openTradingScreen(player, villager.getDisplayName(), villager.getVillagerData().level());
        }
    }

    public static boolean isAdjacentJobSite(BlockPos stationPos, ResourceKey<Level> stationDimension, GlobalPos jobSitePos) {
        if (stationPos == null || stationDimension == null || jobSitePos == null) {
            return false;
        }
        return stationDimension.equals(jobSitePos.dimension()) && stationPos.distManhattan(jobSitePos.pos()) == 1;
    }

    public int getRestockTimer() {
        return this.restockTimer;
    }

    public void setRestockTimer(int restockTimer) {
        this.restockTimer = Math.max(0, restockTimer);
        this.setChanged();
    }

    public boolean ensureBoundJobSite(ServerLevel serverLevel, Villager villager) {
        if (villager == null) {
            return false;
        }

        Holder<VillagerProfession> profession = villager.getVillagerData().profession();
        if (profession.is(VillagerProfession.NONE) || profession.is(VillagerProfession.NITWIT)) {
            releaseBoundJobSite(serverLevel, villager);
            return false;
        }

        Predicate<Holder<PoiType>> jobSitePredicate = profession.value().heldJobSite();
        PoiManager poiManager = serverLevel.getPoiManager();
        BlockPos pos = this.getBlockPos();
        ResourceKey<Level> dimension = serverLevel.dimension();

        // 1. 优先校验现有专属 JOB_SITE 是否仍位于相邻 6 面且匹配职业
        boolean hasValidJobSite = false;
        Optional<GlobalPos> existingJobSite = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (existingJobSite.isPresent()) {
            GlobalPos jobGlobalPos = existingJobSite.get();
            BlockPos jobPos = jobGlobalPos.pos();
            if (isAdjacentJobSite(pos, dimension, jobGlobalPos) && poiManager.exists(jobPos, jobSitePredicate)) {
                // 兜底：若 POI 票未处于占用状态，补占 1 票确保独占
                poiManager.take(jobSitePredicate, (poiType, poiPos) -> poiPos.equals(jobPos), jobPos, 0);
                hasValidJobSite = true;
            } else {
                villager.releasePoi(MemoryModuleType.JOB_SITE);
                villager.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
                syncVillagerToNbt();
                setChanged();
                me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站旧工作站已失效，已解绑并释放 POI: " + jobPos);
            }
        }

        // 2. 处理 POTENTIAL_JOB_SITE：若为相邻有效工作站则存量自愈接管为 JOB_SITE，否则释放并清除
        Optional<GlobalPos> potentialJobSite = villager.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
        if (potentialJobSite.isPresent()) {
            GlobalPos potentialGlobalPos = potentialJobSite.get();
            BlockPos potentialPos = potentialGlobalPos.pos();
            if (!hasValidJobSite
                    && isAdjacentJobSite(pos, dimension, potentialGlobalPos)
                    && poiManager.exists(potentialPos, jobSitePredicate)) {
                villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, potentialGlobalPos);
                // 若该 POI 仍有空余票则补占；若已由 POTENTIAL_JOB_SITE 占用则直接无缝接管票权
                poiManager.take(jobSitePredicate, (poiType, poiPos) -> poiPos.equals(potentialPos), potentialPos, 0);
                serverLevel.debugSynchronizers().updatePoi(potentialPos);
                syncVillagerToNbt();
                setChanged();
                me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站存量自愈：已将相邻潜在工作站接管为专属工作站 " + potentialPos);
                hasValidJobSite = true;
            } else {
                villager.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
                villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                syncVillagerToNbt();
                setChanged();
                me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站已清理无效或多余的潜在工作站记忆: " + potentialPos);
            }
        }

        if (hasValidJobSite) {
            return true;
        }

        // 3. 主动在相邻 6 面认领 1 个未被占用的匹配工作站，防止被外部自由村民抢占
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            Optional<BlockPos> taken = poiManager.take(
                    jobSitePredicate,
                    (poiType, poiPos) -> poiPos.equals(neighborPos),
                    neighborPos,
                    0
            );
            if (taken.isPresent()) {
                GlobalPos boundPos = GlobalPos.of(dimension, neighborPos);
                villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, boundPos);
                serverLevel.debugSynchronizers().updatePoi(neighborPos);
                syncVillagerToNbt();
                setChanged();
                me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站已独占绑定相邻工作站: " + neighborPos + "（职业: " + profession.getRegisteredName() + "）");
                return true;
            }
        }

        return false;
    }

    private void releaseBoundJobSite(ServerLevel serverLevel, Villager villager) {
        if (villager == null) {
            return;
        }
        boolean changed = false;
        Optional<GlobalPos> jobSite = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (jobSite.isPresent()) {
            BlockPos oldPos = jobSite.get().pos();
            villager.releasePoi(MemoryModuleType.JOB_SITE);
            villager.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
            changed = true;
            me.tuanzi.util.ModLog.debug(null, this.worldPosition.toString(), "灵笼贸易站已释放专属工作站 POI: " + oldPos);
        }
        Optional<GlobalPos> potentialJobSite = villager.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
        if (potentialJobSite.isPresent()) {
            BlockPos oldPos = potentialJobSite.get().pos();
            villager.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
            villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            changed = true;
            me.tuanzi.util.ModLog.debug(null, this.worldPosition.toString(), "灵笼贸易站已释放潜在工作站 POI: " + oldPos);
        }
        if (changed) {
            syncVillagerToNbt();
            setChanged();
        }
    }

    public void tryRestock(ServerLevel serverLevel) {
        Villager villager = this.getOrCreateVillager();
        if (villager == null) return;

        Holder<VillagerProfession> profession = villager.getVillagerData().profession();
        if (profession.is(VillagerProfession.NONE) || profession.is(VillagerProfession.NITWIT)) {
            me.tuanzi.util.ModLog.debug(null, this.worldPosition.toString(), "灵笼贸易站跳过补货：当前村民无可用职业（" + profession.getRegisteredName() + "）。");
            return;
        }

        BlockPos pos = this.getBlockPos();
        if (ensureBoundJobSite(serverLevel, villager)) {
            villager.restock();
            syncVillagerToNbt();
            serverLevel.playSound(null, pos, SoundEvents.VILLAGER_WORK_LIBRARIAN, SoundSource.BLOCKS, 1.0f, 1.0f);
            me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站检测到专属工作站，村民交易已自动刷新（村民: " + villager.getDisplayName().getString() + "）。");
        } else {
            me.tuanzi.util.ModLog.debug(null, pos.toString(), "灵笼贸易站补货失败：相邻 6 面未找到可用且未被占用的对应工作站（职业: " + profession.getRegisteredName() + "）。");
        }
    }

    public void rotateVillager() {
        this.villagerYaw = (this.villagerYaw + 90.0f) % 360.0f;
        if (this.villagerUuid != null && this.level instanceof ServerLevel serverLevel) {
            net.minecraft.world.entity.Entity entity = serverLevel.getEntity(this.villagerUuid);
            if (entity instanceof Villager v) {
                v.snapTo(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.33, this.worldPosition.getZ() + 0.5, this.villagerYaw, 0.0f);
                v.setYRot(this.villagerYaw);
                v.setYHeadRot(this.villagerYaw);
                v.setYBodyRot(this.villagerYaw);
            }
        }
        this.setChanged();
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundEvents.SPAWNER.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.7f, 1.2f);
        }
    }

    public void releaseVillagerOnBreak(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            Villager villager = null;
            if (this.villagerUuid != null) {
                net.minecraft.world.entity.Entity entity = serverLevel.getEntity(this.villagerUuid);
                if (entity instanceof Villager v) {
                    villager = v;
                }
            }

            if (villager == null) {
                villager = this.getOrCreateVillager();
            }

            if (villager != null) {
                // 释放并清除专属工作站 POI 绑定，防止 POI 票泄漏
                this.releaseBoundJobSite(serverLevel, villager);

                // 关闭无 AI、无敌与静音
                villager.setNoAi(false);
                villager.setPermanentlyInvulnerable(false);
                villager.setSilent(false);
                // 还原为 1.0 尺寸的正常人！
                villager.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(1.0);

                // 移动到破坏的方块中心，并在世界上保留它！
                villager.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, villager.getYRot(), villager.getXRot());

                // 确保它被正确加入世界里（如果先前未加入或已不在世界中）
                if (this.villagerUuid == null || serverLevel.getEntity(villager.getUUID()) == null) {
                    serverLevel.addFreshEntity(villager);
                }
            }
        }

        this.cachedVillager = null;
        this.storedVillagerNbt = null;
        this.villagerUuid = null;
        this.setChanged();
    }

    private void cleanupVillagerAndJobSite(ServerLevel serverLevel) {
        Villager villager = null;
        if (this.villagerUuid != null) {
            net.minecraft.world.entity.Entity entity = serverLevel.getEntity(this.villagerUuid);
            if (entity instanceof Villager v) {
                villager = v;
            }
        }
        if (villager == null) {
            villager = this.getOrCreateVillager();
        }
        if (villager != null) {
            this.releaseBoundJobSite(serverLevel, villager);
            if (serverLevel.getEntity(villager.getUUID()) != null) {
                villager.discard();
            }
        }
        this.cachedVillager = null;
        this.storedVillagerNbt = null;
        this.villagerUuid = null;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level instanceof ServerLevel serverLevel && this.hasVillager()) {
            cleanupVillagerAndJobSite(serverLevel);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public void setRemoved() {
        // 兼容 /setblock replace (flag 256) 等跳过 preRemoveSideEffects 的方块替换路径；
        // 使用 getChunkNow 避免在区块卸载或关服阶段触发区块同步加载死锁。
        if (this.level instanceof ServerLevel serverLevel
                && this.hasVillager()
                && serverLevel.getServer().isRunning()) {
            net.minecraft.world.level.chunk.LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(
                    this.worldPosition.getX() >> 4,
                    this.worldPosition.getZ() >> 4
            );
            if (chunk != null && !chunk.getBlockState(this.worldPosition).is(ModBlocks.SOUL_MERCHANT_STATION)) {
                cleanupVillagerAndJobSite(serverLevel);
            }
        }
        super.setRemoved();
    }

    public ItemStack getDropStack() {
        this.syncVillagerToNbt();
        ItemStack stack = new ItemStack(ModBlocks.SOUL_MERCHANT_STATION);
        if (this.level != null) {
            CompoundTag beTag = this.saveWithoutMetadata(this.level.registryAccess());
            CompoundTag blockEntityTag = new CompoundTag();
            blockEntityTag.put("BlockEntityTag", beTag);

            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.of(blockEntityTag));
        }
        return stack;
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        this.storedVillagerNbt = input.read("StoredVillager", CompoundTag.CODEC).orElse(null);
        this.lastRestockCheckDay = input.getLongOr("LastRestockCheckDay", -1L);
        this.restockTimer = input.getIntOr("RestockTimer", 0);
        this.villagerUuid = input.read("VillagerUuid", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        this.villagerYaw = input.getFloatOr("VillagerYaw", 0.0f);
        this.cachedVillager = null;
    }

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        this.syncVillagerToNbt();
        if (this.storedVillagerNbt != null && !this.storedVillagerNbt.isEmpty()) {
            output.store("StoredVillager", CompoundTag.CODEC, this.storedVillagerNbt);
        }
        output.putLong("LastRestockCheckDay", this.lastRestockCheckDay);
        output.putInt("RestockTimer", this.restockTimer);
        if (this.villagerUuid != null) {
            output.store("VillagerUuid", net.minecraft.core.UUIDUtil.CODEC, this.villagerUuid);
        }
        output.putFloat("VillagerYaw", this.villagerYaw);
    }
}
