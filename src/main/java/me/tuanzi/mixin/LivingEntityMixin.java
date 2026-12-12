package me.tuanzi.mixin;

import me.tuanzi.init.ModStatusEffects;
import me.tuanzi.world.scavenger.team.ScavengerTeamManager;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements me.tuanzi.util.RhythmTracker, me.tuanzi.util.RangerReloadTracker {

    @org.spongepowered.asm.mixin.Unique
    private java.util.UUID tuanzis_mod$lastRhythmTargetUuid = null;
    @org.spongepowered.asm.mixin.Unique
    private int tuanzis_mod$rangerReloadWindowTicks = 0;
    @org.spongepowered.asm.mixin.Unique
    private int tuanzis_mod$tearingTicks = 0;
    @org.spongepowered.asm.mixin.Unique
    private double tuanzis_mod$tearingDistance = 0.0;
    @org.spongepowered.asm.mixin.Unique
    private double tuanzis_mod$persistentX = 0.0;
    @org.spongepowered.asm.mixin.Unique
    private double tuanzis_mod$persistentY = 0.0;
    @org.spongepowered.asm.mixin.Unique
    private double tuanzis_mod$persistentZ = 0.0;
    @org.spongepowered.asm.mixin.Unique
    private boolean tuanzis_mod$hasPersistentPos = false;
    @org.spongepowered.asm.mixin.Unique
    private boolean tuanzis_mod$pendingAdrenalineSideEffect = false;

    @org.spongepowered.asm.mixin.Unique
    private static ServerPlayer tuanzis_mod$resolveSourcePlayer(Entity source) {
        if (source == null) {
            return null;
        }
        if (source instanceof ServerPlayer player) {
            return player;
        }
        if (source instanceof TraceableEntity traceable) {
            Entity owner = traceable.getOwner();
            if (owner instanceof ServerPlayer player) {
                return player;
            }
            if (owner instanceof TraceableEntity nestedTraceable && nestedTraceable.getOwner() instanceof ServerPlayer player) {
                return player;
            }
        }
        if (source instanceof Projectile projectile) {
            Entity owner = projectile.getOwner();
            if (owner instanceof ServerPlayer player) {
                return player;
            }
        }
        return null;
    }

    @Shadow
    protected abstract void onEffectsRemoved(Collection<MobEffectInstance> effects);

    @Override
    public java.util.UUID tuanzis_mod$getLastRhythmTarget() {
        return this.tuanzis_mod$lastRhythmTargetUuid;
    }

    @Override
    public void tuanzis_mod$setLastRhythmTarget(java.util.UUID uuid) {
        this.tuanzis_mod$lastRhythmTargetUuid = uuid;
    }

    @Override
    public int tuanzis_mod$getRangerReloadWindowTicks() {
        return this.tuanzis_mod$rangerReloadWindowTicks;
    }

    @Override
    public void tuanzis_mod$setRangerReloadWindowTicks(int ticks) {
        this.tuanzis_mod$rangerReloadWindowTicks = ticks;
    }

    @Override
    public boolean tuanzis_mod$hasRangerReloadWindow() {
        return this.tuanzis_mod$rangerReloadWindowTicks > 0;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tuanzis_mod$tickRangerReloadWindow(CallbackInfo ci) {
        if (this.tuanzis_mod$rangerReloadWindowTicks > 0) {
            this.tuanzis_mod$rangerReloadWindowTicks--;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tuanzis_mod$tickTearingDamage(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide()) return;

        if (entity.hasEffect(me.tuanzi.init.ModStatusEffects.TEARING)) {
            tuanzis_mod$tearingTicks++;
            double dx = 0.0;
            double dy = 0.0;
            double dz = 0.0;
            if (tuanzis_mod$hasPersistentPos) {
                dx = entity.getX() - tuanzis_mod$persistentX;
                dy = entity.getY() - tuanzis_mod$persistentY;
                dz = entity.getZ() - tuanzis_mod$persistentZ;
            } else {
                dx = entity.getX() - entity.xo;
                dy = entity.getY() - entity.yo;
                dz = entity.getZ() - entity.zo;
            }
            tuanzis_mod$tearingDistance += Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (tuanzis_mod$tearingTicks >= 10) {
                if (tuanzis_mod$tearingDistance > 0.05) {
                    var effectInstance = entity.getEffect(me.tuanzi.init.ModStatusEffects.TEARING);
                    if (effectInstance != null) {
                        int level = effectInstance.getAmplifier() + 1;
                        float damageAmount = 0.5f * level;
                        entity.hurt(entity.damageSources().magic(), damageAmount);
                    }
                }
                tuanzis_mod$tearingTicks = 0;
                tuanzis_mod$tearingDistance = 0.0;
            }
        } else {
            tuanzis_mod$tearingTicks = 0;
            tuanzis_mod$tearingDistance = 0.0;
        }

        // 手里剑嵌入状态在身上产生小型手里剑（十字星）粒子符号
        if (entity.hasEffect(me.tuanzi.init.ModStatusEffects.SHURIKEN_STUCK)) {
            if (entity.tickCount % 4 == 0) {
                if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                    serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                            entity.getRandomX(0.5), entity.getRandomY(), entity.getRandomZ(0.5),
                            1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }

        // 无论是何种状态，在每一 tick 最终结算时，强制将当前最新坐标锁定为跨 tick 持久化对比坐标
        tuanzis_mod$persistentX = entity.getX();
        tuanzis_mod$persistentY = entity.getY();
        tuanzis_mod$persistentZ = entity.getZ();
        tuanzis_mod$hasPersistentPos = true;

        // 潮汐织靴水面足迹粒子效果
        if (!entity.level().isClientSide() && entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(me.tuanzi.init.ModItems.TIDAL_WEAVE_BOOTS)) {
            if (entity.level().getFluidState(entity.blockPosition()).is(net.minecraft.tags.FluidTags.WATER)
                    || entity.level().getFluidState(entity.blockPosition().below()).is(net.minecraft.tags.FluidTags.WATER)) {
                double horizontalSpeed = entity.getDeltaMovement().horizontalDistanceSqr();
                if (horizontalSpeed > 0.001 && entity.tickCount % 3 == 0) {
                    if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,
                                entity.getX(), entity.getY(), entity.getZ(),
                                2, 0.1, 0.0, 0.1, 0.02);
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE,
                                entity.getX(), entity.getY(), entity.getZ(),
                                3, 0.1, 0.0, 0.1, 0.01);
                    }
                }
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tuanzis_mod$tickAdrenalineSideEffect(CallbackInfo ci) {
        if (!this.tuanzis_mod$pendingAdrenalineSideEffect) {
            return;
        }
        this.tuanzis_mod$pendingAdrenalineSideEffect = false;

        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide() || !entity.isAlive() || entity.hasEffect(ModStatusEffects.ADRENALINE)) {
            return;
        }

        MobEffectInstance overdraw = entity.getEffect(ModStatusEffects.ADRENALINE_OVERDRAW);
        if (overdraw != null) {
            int level = overdraw.getAmplifier() + 1;
            int sideEffectTicks = level * 30 * 20;

            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, sideEffectTicks, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, sideEffectTicks, 0));

            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.AMBIENT_UNDERWATER_ENTER, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.5f);

            me.tuanzi.util.ModLog.debug(entity, null, "肾上腺素药水效果结束：透支副作用触发！已获得 " + (level * 30) + " 秒的虚弱 I 与挖掘疲劳 I（透支等级: " + level + " 级）。");

            entity.removeEffect(ModStatusEffects.ADRENALINE_OVERDRAW);
        }
    }

    /**
     * 当实体移除状态效果时（不管是到期自动移除，还是被其他逻辑清除），
     * 如果“肾上腺素”Buff被移除，且“肾上腺素透支”效果依然存在，就会在这里拦截并触发负面效果。
     */
    @Inject(method = "onEffectsRemoved", at = @At("HEAD"))
    private void tuanzis_mod$onEffectsRemoved(Collection<MobEffectInstance> effects, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide()) return;

        for (MobEffectInstance effect : effects) {
            if (effect.getEffect().equals(ModStatusEffects.SHURIKEN_STUCK)) {
                // 如果手里剑效果被彻底移除（不是被更新，更新时 entity.getEffect 还会存在新的实例）
                if (entity.getEffect(ModStatusEffects.SHURIKEN_STUCK) == null) {
                    int count = effect.getAmplifier() + 1;
                    if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        net.minecraft.world.entity.item.ItemEntity itemEntity = new net.minecraft.world.entity.item.ItemEntity(
                                serverLevel, entity.getX(), entity.getY(), entity.getZ(),
                                new net.minecraft.world.item.ItemStack(me.tuanzi.init.ModItems.SHURIKEN, count)
                        );
                        itemEntity.setDefaultPickUpDelay();
                        serverLevel.addFreshEntity(itemEntity);
                    }
                }
            }

            if (effect.getEffect().equals(ModStatusEffects.DESPERATE_STAND)) {
                if (entity instanceof me.tuanzi.util.DesperateStandTracker tracker
                        && entity.getEffect(ModStatusEffects.DESPERATE_STAND) == null
                        && tracker.tuanzis_mod$getDesperateStandTrauma() > 0.0f) {
                    tracker.tuanzis_mod$setDesperateStandSettleTicks(1);
                    me.tuanzi.util.ModLog.debug(entity, null, "【背水一战】状态移除，已预约 1 tick 后结算剩余创伤: "
                            + String.format(java.util.Locale.ROOT, "%.2f", tracker.tuanzis_mod$getDesperateStandTrauma()));
                }
            }

            if (effect.getEffect().equals(ModStatusEffects.ADRENALINE)) {
                if (entity.getEffect(ModStatusEffects.ADRENALINE_OVERDRAW) != null) {
                    this.tuanzis_mod$pendingAdrenalineSideEffect = true;
                }
            }
        }
    }

    /**
     * 拦截 removeAllEffects 中的 Map.clear() 逻辑。
     * 当喝牛奶清除所有状态效果时，主动把“肾上腺素透支”效果强行保留，不被清空。
     */
    @Redirect(method = "removeAllEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;clear()V"))
    private void tuanzis_mod$clearActiveEffects(Map<Holder<MobEffect>, MobEffectInstance> map) {
        MobEffectInstance overdrawInstance = map.get(ModStatusEffects.ADRENALINE_OVERDRAW);
        map.clear();
        if (overdrawInstance != null) {
            map.put(ModStatusEffects.ADRENALINE_OVERDRAW, overdrawInstance);
        }
    }

    /**
     * 拦截 removeAllEffects 中的 onEffectsRemoved 调用。
     * 把保留在 activeEffects 中的“肾上腺素透支”效果从已删除效果的 copy.values() 列表中过滤掉，
     * 这样系统就不会向客户端网络发送“该效果被移除”的包，在世界中完美维持它。
     */
    @Redirect(method = "removeAllEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onEffectsRemoved(Ljava/util/Collection;)V"))
    private void tuanzis_mod$onEffectsRemovedRedirect(LivingEntity entity, Collection<MobEffectInstance> effects) {
        List<MobEffectInstance> list = new ArrayList<>(effects);
        list.removeIf(instance -> instance.getEffect().equals(ModStatusEffects.ADRENALINE_OVERDRAW));
        this.onEffectsRemoved(list);
    }

    @org.spongepowered.asm.mixin.Unique
    private void tuanzis_mod$shakeOffShuriken() {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide()) return;

        MobEffectInstance currentEffect = entity.getEffect(me.tuanzi.init.ModStatusEffects.SHURIKEN_STUCK);
        if (currentEffect != null) {
            // 1. 在脚下生成 1 枚手里剑物品
            if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                net.minecraft.world.entity.item.ItemEntity itemEntity = new net.minecraft.world.entity.item.ItemEntity(
                        serverLevel, entity.getX(), entity.getY(), entity.getZ(),
                        new net.minecraft.world.item.ItemStack(me.tuanzi.init.ModItems.SHURIKEN, 1)
                );
                itemEntity.setDefaultPickUpDelay();
                serverLevel.addFreshEntity(itemEntity);
            }

            // 2. 扣除 1 级效果或者直接移除
            if (currentEffect.getAmplifier() > 0) {
                int newAmplifier = currentEffect.getAmplifier() - 1;
                int remainingDuration = currentEffect.getDuration();
                entity.addEffect(new MobEffectInstance(me.tuanzi.init.ModStatusEffects.SHURIKEN_STUCK, remainingDuration, newAmplifier, false, false, true));
            } else {
                entity.removeEffect(me.tuanzi.init.ModStatusEffects.SHURIKEN_STUCK);
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD")
    )
    private void tuanzis_mod$onHurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof net.minecraft.world.entity.player.Player player && !entity.level().isClientSide()) {
            if (entity.hasEffect(me.tuanzi.init.ModStatusEffects.SHURIKEN_STUCK)) {
                if (entity.getRandom().nextFloat() < 0.15f) {
                    tuanzis_mod$shakeOffShuriken();
                }
            }

        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "swing", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
    private void tuanzis_mod$onSwing(net.minecraft.world.InteractionHand hand, net.minecraft.world.item.component.SwingAnimation animation, boolean sendToSwingingEntity, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof net.minecraft.world.entity.player.Player && !entity.level().isClientSide()) {
            if (entity.hasEffect(me.tuanzi.init.ModStatusEffects.SHURIKEN_STUCK)) {
                if (entity.getRandom().nextFloat() < 0.10f) {
                    tuanzis_mod$shakeOffShuriken();
                }
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "canStandOnFluid(Lnet/minecraft/world/level/material/FluidState;)Z",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$canStandOnWater(net.minecraft.world.level.material.FluidState fluid, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (fluid.is(net.minecraft.tags.FluidTags.WATER)) {
            if (entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(me.tuanzi.init.ModItems.TIDAL_WEAVE_BOOTS)) {
                // 只有当没有按住潜行，且玩家的眼睛不在水中（即头部在水面上方）时，才允许站在水面上。
                // 这保证了在水面正常行走、疾跑或跳跃时绝对不会意外沉没，而在下潜至水底时能正常游动且恢复水的阻力。
                if (!entity.isDescending() && !entity.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)) {
                    cir.setReturnValue(true);
                }
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "getLiquidCollisionShape()Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$getLiquidCollisionShape(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.phys.shapes.VoxelShape> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(me.tuanzi.init.ModItems.TIDAL_WEAVE_BOOTS)) {
            if (!entity.isDescending() && !entity.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)) {
                cir.setReturnValue(net.minecraft.world.level.block.Block.column(16.0, 0.0, 8.0));
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "causeFallDamage(DFLnet/minecraft/world/damagesource/DamageSource;)Z",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$onCauseFallDamage(double fallDistance, float damageModifier, net.minecraft.world.damagesource.DamageSource damageSource, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(me.tuanzi.init.ModItems.TIDAL_WEAVE_BOOTS)) {
            if (entity.level().getFluidState(entity.blockPosition()).is(net.minecraft.tags.FluidTags.WATER)
                    || entity.level().getFluidState(entity.blockPosition().below()).is(net.minecraft.tags.FluidTags.WATER)) {

                if (fallDistance > 0.5) {
                    double bounceSpeed = Math.min(0.45, Math.max(0.18, Math.sqrt(fallDistance) * 0.12));
                    entity.setDeltaMovement(entity.getDeltaMovement().x, bounceSpeed, entity.getDeltaMovement().z);

                    if (!entity.level().isClientSide() && entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,
                                entity.getX(), entity.getY(), entity.getZ(),
                                18, 0.35, 0.1, 0.35, 0.1);
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE,
                                entity.getX(), entity.getY(), entity.getZ(),
                                12, 0.25, 0.1, 0.25, 0.05);
                        serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                                net.minecraft.sounds.SoundEvents.PLAYER_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f);
                    }

                    me.tuanzi.util.ModLog.debug(null, entity, "【潮汐织靴】落水判定！已从高度 " + String.format("%.2f", fallDistance) + " 弹起（弹起初速度: " + String.format("%.2f", bounceSpeed) + "）。");
                }
                cir.setReturnValue(false);
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "completeUsingItem",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD")
    )
    private void tuanzis_mod$onCompleteUsingItem(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof net.minecraft.server.level.ServerPlayer player && player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            net.minecraft.world.item.ItemStack stack = entity.getUseItem();
            if (stack.is(net.minecraft.world.item.Items.POTION)
                    || stack.has(net.minecraft.core.component.DataComponents.POTION_CONTENTS)
                    || stack.getItem() instanceof net.minecraft.world.item.PotionItem
                    || stack.is(net.minecraft.world.item.Items.MILK_BUCKET)
                    || stack.is(net.minecraft.world.item.Items.HONEY_BOTTLE)) {
                me.tuanzi.entity.CinderSovereignEntity.reducePlayerHeat(player, 30);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.GENERIC_EXTINGUISH_FIRE, net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1.4F);
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        player.getX(), player.getY() + 1.0, player.getZ(), 8, 0.2, 0.3, 0.2, 0.05);
                me.tuanzi.util.ModLog.debug(null, player, "【日冕过热缓解】玩家饮用药水/水瓶！降低 30 点过热值！");
            }
        }
    }

    @Inject(
            method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$cancelTeamHarmfulEffect(
            MobEffectInstance newEffect,
            Entity source,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof ServerPlayer targetPlayer && source != null && newEffect != null) {
            boolean isHarmful = newEffect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                    || newEffect.is(MobEffects.GLOWING);
            if (isHarmful) {
                ServerPlayer attackerPlayer = tuanzis_mod$resolveSourcePlayer(source);
                if (attackerPlayer != null && (ScavengerTeamManager.areTeammates(attackerPlayer, targetPlayer) || ScavengerTeamManager.isSameTeam(attackerPlayer, targetPlayer))) {
                    me.tuanzi.util.ModLog.debug(attackerPlayer, targetPlayer, "【拾荒回廊】队伍Debuff免疫：已拦截队友来源的有害药水效果: " + newEffect.getEffect().value().getDisplayName().getString());
                    cir.setReturnValue(false);
                }
            }
        }
    }

    @Inject(method = "doPush", at = @At("HEAD"), cancellable = true)
    private void tuanzis_mod$cancelTeammateDoPush(Entity entity, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (me.tuanzi.world.scavenger.team.ScavengerTeamCollisionHelper.areTeammates(self, entity)) {
            ci.cancel();
        }
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void tuanzis_mod$onAddEffect(MobEffectInstance newEffect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (newEffect != null && newEffect.is(MobEffects.POISON) && source instanceof net.minecraft.world.entity.animal.bee.Bee) {
            LivingEntity self = (LivingEntity) (Object) this;
            net.minecraft.world.item.ItemStack legsStack = self.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS);
            if (!legsStack.isEmpty()) {
                var enchRegistry = self.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                var wayfarerEnch = enchRegistry.getOrThrow(me.tuanzi.init.ModEnchantments.WAYFARER);
                int level = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(wayfarerEnch, legsStack);
                if (level > 2) {
                    me.tuanzi.util.ModLog.debug(source, self, "【旅者】附魔生效（等级: " + level + " > 2）！免疫蜜蜂攻击施加的中毒效果。");
                    cir.setReturnValue(false);
                }
            }
        }
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"),
            argsOnly = true
    )
    private MobEffectInstance tuanzis_mod$applyPurifyingPulseDurationReduction(MobEffectInstance newEffect) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.level().isClientSide()
                && newEffect != null
                && entity.hasEffect(ModStatusEffects.PURIFYING_PULSE)
                && me.tuanzi.effect.PurifyingPulseStatusEffect.isMilkClearableHarmful(newEffect)
                && !newEffect.getEffect().value().isInstantaneous()
                && !newEffect.isInfiniteDuration()
                && newEffect.getDuration() > 1) {
            int reduced = me.tuanzi.effect.PurifyingPulseStatusEffect.halveDuration(newEffect.getDuration());
            me.tuanzi.util.ModLog.debug(entity, null, "【净化脉冲】新获得可净化负面状态 "
                    + newEffect.getEffect().value().getDescriptionId()
                    + "，持续时间 -50%: " + newEffect.getDuration() + " -> " + reduced + " ticks");
            return new MobEffectInstance(
                    newEffect.getEffect(),
                    reduced,
                    newEffect.getAmplifier(),
                    newEffect.isAmbient(),
                    newEffect.isVisible(),
                    newEffect.showIcon()
            );
        }
        return newEffect;
    }

    @Inject(
            method = "applyItemBlocking(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Ljava/util/Optional;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$bypassShieldForDesperateStand(
            net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.damagesource.DamageSource source,
            float damage,
            CallbackInfoReturnable<java.util.Optional<Float>> cir
    ) {
        if (source instanceof me.tuanzi.util.DesperateStandDamageSource) {
            cir.setReturnValue(java.util.Optional.empty());
        }
    }
}
