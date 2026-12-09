package me.tuanzi.util;

import me.tuanzi.init.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DoubleJumpHandler {

    public static final int DOUBLE_JUMP_COOLDOWN_TICKS = 5;
    private static final Set<UUID> CONSUMED_AIRBORNE = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_JUMP_GAME_TIME = new ConcurrentHashMap<>();

    /**
     * 判断生物是否穿戴具有“二段跳”附魔的靴子
     */
    public static boolean hasDoubleJumpEnchantment(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        ItemStack boots = entity.getItemBySlot(EquipmentSlot.FEET);
        if (boots.isEmpty()) {
            return false;
        }
        net.minecraft.world.item.enchantment.ItemEnchantments enchantments = boots.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        for (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder : enchantments.keySet()) {
            if (holder.is(ModEnchantments.DOUBLE_JUMP)) {
                return enchantments.getLevel(holder) > 0;
            }
        }
        return false;
    }

    /**
     * 计算玩家的跳跃初始冲量大小，完全对齐 LivingEntity#getJumpPower()。
     * 支持 Attributes.JUMP_STRENGTH 与 MobEffects.JUMP_BOOST 效果加成。
     */
    public static float calculateJumpPower(LivingEntity entity) {
        float jumpBoost = 0.0F;
        if (entity.hasEffect(MobEffects.JUMP_BOOST)) {
            jumpBoost = 0.1F * (entity.getEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1.0F);
        }
        double jumpStrength = entity.getAttributeValue(Attributes.JUMP_STRENGTH);
        // 空中二段跳方块系数恒为 1.0F
        return (float) jumpStrength + jumpBoost;
    }

    /**
     * 判断玩家是否处于可重置服务端二段跳消费态的状态（与客户端 LocalPlayerMixin 对齐）。
     */
    public static boolean canResetDoubleJump(ServerPlayer player) {
        return player.onGround()
                || player.isInWater()
                || player.isInLava()
                || player.onClimbable()
                || player.getVehicle() != null
                || player.getAbilities().flying
                || player.isFallFlying();
    }

    /**
     * 服务端每 tick 同步清理已着地或进入可重置状态玩家的二段跳已消费标记。
     */
    public static void tickServer(MinecraftServer server) {
        if (server == null || CONSUMED_AIRBORNE.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (canResetDoubleJump(player)) {
                CONSUMED_AIRBORNE.remove(player.getUUID());
            }
        }
    }

    public static void onPlayerDisconnect(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        CONSUMED_AIRBORNE.remove(playerUuid);
        LAST_JUMP_GAME_TIME.remove(playerUuid);
    }

    public static void clearAll() {
        CONSUMED_AIRBORNE.clear();
        LAST_JUMP_GAME_TIME.clear();
    }

    /**
     * 服务端响应二段跳数据包并同步校验（校验附魔、空中状态、单次腾空消费标记与冷却）。
     *
     * @return 是否通过校验并成功触发二段跳
     */
    public static boolean handleServerDoubleJump(ServerPlayer player) {
        if (player == null || !player.isAlive()) {
            return false;
        }

        // 校验靴子是否具有二段跳附魔
        if (!hasDoubleJumpEnchantment(player)) {
            ModLog.debug(String.format("服务端拒绝二段跳: 玩家 %s 靴子未附魔二段跳", player.getName().getString()));
            return false;
        }

        // 校验玩家是否处于空中且没有处于可重置/非法状态（如着地、水中、攀爬、鞘翅滑翔、创造飞行、骑乘等）
        if (canResetDoubleJump(player)) {
            ModLog.debug(String.format("服务端拒绝二段跳: 玩家 %s 状态不符 (onGround=%b, isFallFlying=%b, flying=%b)",
                    player.getName().getString(), player.onGround(), player.isFallFlying(), player.getAbilities().flying));
            return false;
        }

        UUID playerUuid = player.getUUID();
        if (CONSUMED_AIRBORNE.contains(playerUuid)) {
            ModLog.debug(String.format("服务端拒绝二段跳: 玩家 %s 本次腾空二段跳已消耗，落地前禁止重复触发",
                    player.getName().getString()));
            return false;
        }

        long gameTime = player.level().getGameTime();
        Long lastJumpTime = LAST_JUMP_GAME_TIME.get(playerUuid);
        if (lastJumpTime != null && gameTime >= lastJumpTime && (gameTime - lastJumpTime) < DOUBLE_JUMP_COOLDOWN_TICKS) {
            ModLog.debug(String.format("服务端拒绝二段跳: 玩家 %s 处于二段跳冷却中 (deltaTicks=%d < %d)",
                    player.getName().getString(), gameTime - lastJumpTime, DOUBLE_JUMP_COOLDOWN_TICKS));
            return false;
        }

        CONSUMED_AIRBORNE.add(playerUuid);
        LAST_JUMP_GAME_TIME.put(playerUuid, gameTime);

        // 重置摔落距离
        player.resetFallDistance();

        // 广播粒子与音效给周围其他玩家
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(
                    ParticleTypes.CLOUD,
                    player.getX(), player.getY(), player.getZ(),
                    8, 0.2, 0.05, 0.2, 0.05
            );
            level.playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS,
                    0.8F, 1.25F
            );
        }

        ModLog.debug(String.format("服务端确认玩家 %s 二段跳成功，重置摔落高度，当前位置: (%.2f, %.2f, %.2f)",
                player.getName().getString(), player.getX(), player.getY(), player.getZ()));
        return true;
    }
}
